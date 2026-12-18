package com.andrew1284prod.andrewbridge

import android.os.VibrationEffect
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// Builds a phone waveform from the uploaded ff_effect itself: periodic
// waveform shape, constant/ramp levels and the attack/fade envelope are
// sampled into segments instead of chopping strong/weak motors on/off.
// durationMs <= 0 means "until stopped" (looping waveform).
internal fun rumbleAmplitude(level01: Float): Int {
    val level = level01.coerceIn(0f, 1f)
    return (255f * level.pow(0.75f)).roundToInt().coerceIn(0, 255)
}

internal fun combinedRumbleLevel(strong: Int, weak: Int): Float {
    val s = strong.coerceIn(0, 65535) / 65535f
    val w = weak.coerceIn(0, 65535) / 65535f
    return maxOf(s, w) * 0.72f + minOf(s, w) * 0.28f
}

internal fun rumblePrimaryScore(event: RumbleEvent): Float = when (event.effectType) {
    0x51 -> ((abs(event.magnitude) + abs(event.offset)) / 32767f).coerceIn(0f, 1f)
    0x52 -> (abs(event.level) / 32767f).coerceIn(0f, 1f)
    0x53 -> (maxOf(abs(event.startLevel), abs(event.endLevel)) / 32767f).coerceIn(0f, 1f)
    else -> combinedRumbleLevel(event.strong, event.weak)
}

internal fun periodicWaveValue(waveform: Int, frac: Float): Float {
    val f = frac.coerceIn(0f, 1f)
    return when (waveform) {
        0x58 -> if (f < 0.5f) 1f else -1f // FF_SQUARE
        0x59 -> if (f < 0.5f) -1f + 4f * f else 3f - 4f * f // FF_TRIANGLE
        0x5b -> -1f + 2f * f // FF_SAW_UP
        0x5c -> 1f - 2f * f // FF_SAW_DOWN
        else -> sin(2.0 * PI * f).toFloat() // FF_SINE / FF_CUSTOM
    }
}

// Instantaneous 0..1 level of the primary effect at tMs into playback,
// with envelope attack (game-provided or a short synthesized ramp from
// fromFactor) and fade-out applied.
internal fun effectLevelAt(
    primary: RumbleEvent?,
    tMs: Long,
    durationMs: Long,
    combinedStrong: Int,
    combinedWeak: Int,
    fromFactor: Float,
    useAttackRamp: Boolean,
    applyEnvelopeAttack: Boolean = true
): Float {
    if (primary == null) return combinedRumbleLevel(combinedStrong, combinedWeak)
    var base = when (primary.effectType) {
        0x51 -> {
            val period = primary.periodMs.coerceAtLeast(1).toLong()
            val frac = (((tMs % period).toFloat() / period.toFloat()) + primary.phase / 36000f) % 1f
            val value = primary.offset / 32767f +
                (primary.magnitude / 32767f) * periodicWaveValue(primary.waveform, frac)
            abs(value)
        }
        0x52 -> abs(primary.level / 32767f)
        0x53 -> {
            val start = abs(primary.startLevel / 32767f)
            val end = abs(primary.endLevel / 32767f)
            if (durationMs > 0L) {
                val p = (tMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                start + (end - start) * p
            } else {
                end
            }
        }
        else -> combinedRumbleLevel(combinedStrong, combinedWeak)
    }
    base = base.coerceIn(0f, 1f)
    var factor = 1f
    if (primary.attackMs > 0 && applyEnvelopeAttack) {
        if (tMs < primary.attackMs) {
            val startLevel = (primary.attackLevel / 32767f).coerceIn(0f, 1f)
            val p = tMs.toFloat() / primary.attackMs.toFloat()
            factor = startLevel + (1f - startLevel) * p
        }
    } else if (useAttackRamp) {
        val attackMs = if (durationMs > 0L) minOf(60L, maxOf(15L, durationMs / 5L)) else 50L
        if (tMs < attackMs) {
            val p = tMs.toFloat() / attackMs.toFloat()
            factor = fromFactor.coerceIn(0f, 1f) + (1f - fromFactor.coerceIn(0f, 1f)) * p
        }
    }
    if (durationMs > 0L) {
        if (primary.fadeMs > 0) {
            val fadeStart = durationMs - primary.fadeMs
            if (tMs >= fadeStart) {
                val endLevel = (primary.fadeLevel / 32767f).coerceIn(0f, 1f)
                val p = ((tMs - fadeStart).toFloat() / primary.fadeMs.toFloat()).coerceIn(0f, 1f)
                factor *= (1f - p) + p * endLevel
            }
        } else {
            val fadeMs = minOf(80L, maxOf(15L, durationMs / 3L))
            val fadeStart = durationMs - fadeMs
            if (tMs >= fadeStart) {
                val p = ((tMs - fadeStart).toFloat() / fadeMs.toFloat()).coerceIn(0f, 1f)
                factor *= (1f - p)
            }
        }
    }
    return (base * factor).coerceIn(0f, 1f)
}

internal fun buildRumbleEffect(
    primary: RumbleEvent?,
    combinedStrong: Int,
    combinedWeak: Int,
    durationMs: Long,
    hasAmplitudeControl: Boolean,
    fromFactor: Float,
    useAttackRamp: Boolean
): VibrationEffect? {
    val peak = maxOf(
        rumblePrimaryScore(primary ?: RumbleEvent(0, combinedStrong, combinedWeak, 0, "start")),
        0f
    )
    if (peak <= 0.01f && combinedRumbleLevel(combinedStrong, combinedWeak) <= 0.01f) return null
    if (!hasAmplitudeControl) {
        return if (durationMs <= 0L) {
            VibrationEffect.createWaveform(longArrayOf(0, 100), 1)
        } else {
            VibrationEffect.createOneShot(durationMs.coerceIn(10, 5000), VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }
    val timings = mutableListOf(0L)
    val amplitudes = mutableListOf(0)
    val delayMs = (primary?.delayMs ?: 0).coerceIn(0, 1000).toLong()
    if (delayMs > 0L) {
        timings.add(delayMs)
        amplitudes.add(0)
    }
    if (durationMs <= 0L) {
        // Until stopped: loop one period for periodic effects, otherwise a
        // single sustain segment (an optional attack ramp plays once before it).
        val isPeriodic = primary?.effectType == 0x51 && primary.periodMs > 0
        if (isPeriodic) {
            val firstLevel = effectLevelAt(primary, 0, 0, combinedStrong, combinedWeak, fromFactor, useAttackRamp, applyEnvelopeAttack = true)
            val firstSegMs = minOf(80L, primary.periodMs.toLong())
            timings.add(firstSegMs)
            amplitudes.add(rumbleAmplitude(firstLevel))
            val loopStartIndex = timings.size
            val period = primary.periodMs.toLong()
            val step = maxOf(10L, minOf(25L, period / 12L))
            var t = 0L
            while (t < period) {
                val seg = minOf(step, period - t)
                val level = effectLevelAt(primary, t + seg / 2, 0, combinedStrong, combinedWeak, fromFactor, false, applyEnvelopeAttack = false)
                timings.add(seg)
                amplitudes.add(rumbleAmplitude(level))
                t += seg
            }
            return VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), loopStartIndex)
        }
        val attackMs = if (primary != null && primary.attackMs > 0) primary.attackMs.toLong()
        else if (useAttackRamp) 50L else 0L
        if (attackMs > 0L) {
            val step = 25L
            var t = 0L
            while (t < attackMs) {
                val seg = minOf(step, attackMs - t)
                val level = effectLevelAt(primary, t + seg / 2, 0, combinedStrong, combinedWeak, fromFactor, useAttackRamp)
                timings.add(seg)
                amplitudes.add(rumbleAmplitude(level))
                t += seg
            }
        }
        val sustainIndex = timings.size
        val sustainLevel = effectLevelAt(primary, attackMs + 200L, 0, combinedStrong, combinedWeak, fromFactor, false, applyEnvelopeAttack = false)
        timings.add(100L)
        amplitudes.add(rumbleAmplitude(sustainLevel))
        return VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), sustainIndex)
    }
    val dur = durationMs.coerceIn(10, 5000)
    val step = maxOf(20L, dur / 160L)
    var elapsed = 0L
    while (elapsed < dur) {
        val seg = minOf(step, dur - elapsed)
        val level = effectLevelAt(primary, elapsed + seg / 2, dur, combinedStrong, combinedWeak, fromFactor, useAttackRamp)
        timings.add(seg)
        amplitudes.add(rumbleAmplitude(level))
        elapsed += seg
    }
    return VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), -1)
}
