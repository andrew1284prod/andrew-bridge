package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

internal fun physicalButtonName(physical: String, lang: AppLang = AppLang.RU): String = when (physical) {
    "A" -> tr(lang, "A — кнопка снизу", "A — bottom button")
    "B" -> tr(lang, "B — кнопка справа", "B — right button")
    "X" -> tr(lang, "X — кнопка слева", "X — left button")
    "Y" -> tr(lang, "Y — кнопка сверху", "Y — top button")
    "UP" -> tr(lang, "D-Pad вверх", "D-Pad up")
    "DOWN" -> tr(lang, "D-Pad вниз", "D-Pad down")
    "LEFT" -> tr(lang, "D-Pad влево", "D-Pad left")
    "RIGHT" -> tr(lang, "D-Pad вправо", "D-Pad right")
    "LSTICK" -> tr(lang, "Левый стик", "Left stick")
    "RSTICK" -> tr(lang, "Правый стик", "Right stick")
    else -> physical
}

@Composable
internal fun ButtonMappingDialog(
    layout: GamepadLayout,
    onLayoutChange: (GamepadLayout) -> Unit,
    onDismiss: () -> Unit,
    lang: AppLang = AppLang.RU
) {
    var expandedPhysical by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Настройка кнопок", "Button settings")) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    tr(lang, "Каждой кнопке на экране — своё действие в игре, своя прозрачность, размер и видимость. Размер задаётся от глобального масштаба пресета (100% = глобальный). Одно действие можно назначить нескольким кнопкам, «Нет» отключает кнопку. Скрытые кнопки в редакторе видны бледно, чтобы их можно было найти и перетащить.", "Every on-screen button gets its own game action, opacity, size and visibility. Size is relative to the preset's global scale (100% = global). One action can be assigned to several buttons; 'None' disables a button. Hidden buttons stay visible as ghosts in the editor so you can find and drag them."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                gamepadStyleElements.forEach { id ->
                    val isButton = id in gamepadPhysicalButtons
                    val target = if (isButton) layout.targetFor(id) else id
                    val hidden = layout.isHidden(id)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(physicalButtonName(id, lang), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { expandedPhysical = if (expandedPhysical == id) null else id }) {
                            Text(
                                when {
                                    hidden -> tr(lang, "скрыта", "hidden")
                                    isButton -> if (target == "NONE") tr(lang, "Нет", "None") else target
                                    else -> tr(lang, "стик", "stick")
                                }
                            )
                        }
                    }
                    if (expandedPhysical == id) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (isButton) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    gamepadButtonTargets.forEach { option ->
                                        FilterChip(
                                            selected = target == option,
                                            onClick = {
                                                onLayoutChange(layout.withButtonAssignment(id, option))
                                                expandedPhysical = null
                                            },
                                            label = { Text(if (option == "NONE") tr(lang, "Нет", "None") else option) }
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    tr(lang, "Прозрачность ${kotlin.math.round(layout.opacityFor(id) * 100)}%", "Opacity ${kotlin.math.round(layout.opacityFor(id) * 100)}%"),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = layout.opacityFor(id),
                                    onValueChange = { v -> onLayoutChange(layout.withButtonOpacity(id, v)) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.width(150.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    tr(lang, "Размер ${kotlin.math.round(layout.scaleFor(id) * 100)}%", "Size ${kotlin.math.round(layout.scaleFor(id) * 100)}%"),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = layout.scaleFor(id),
                                    onValueChange = { v -> onLayoutChange(layout.withButtonScale(id, v)) },
                                    valueRange = 0.5f..2f,
                                    steps = 29,
                                    modifier = Modifier.width(150.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = hidden,
                                    onCheckedChange = { v -> onLayoutChange(layout.withButtonHidden(id, v)) }
                                )
                                Text(tr(lang, "Скрыта в игре", "Hidden in game"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onLayoutChange(layout.resetButtonStyle(id)) }) {
                                    Text(tr(lang, "Сбросить кнопку", "Reset button"))
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = { onLayoutChange(layout.copy(buttonMap = emptyMap())) }) {
                    Text(tr(lang, "Сбросить все назначения", "Reset all assignments"))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Готово", "Done")) }
        }
    )
}

@Composable
internal fun PadButton(
    label: String,
    pressed: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    enabled: Boolean = true,
    onPressedChange: (Boolean) -> Unit
) {
    Box(
        modifier = modifier
            .background(if (pressed) color else color.copy(alpha = 0.45f), CircleShape)
            .then(
                if (enabled) Modifier.pointerInput(label) {
                    detectTapGestures(
                        onPress = {
                            onPressedChange(true)
                            try {
                                tryAwaitRelease()
                            } catch (e: Exception) {
                                // gesture cancelled (second finger, slide-off): still release below
                            } finally {
                                onPressedChange(false)
                            }
                        }
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val displayFontSize = if (label.length > 2) fontSize * (2.5f / label.length) else fontSize
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = displayFontSize, maxLines = 1)
    }
}

// Absolute stick: the axis follows the finger position relative to the stick
// center (clamped to the travel radius), not accumulated drag deltas. With
// deltas, overshooting the stick and circling back lost the overshoot to
// clamping, so the stick sat at an edge unrelated to where the finger was.
@Composable
internal fun AnalogStick(
    offsetX: Float,
    offsetY: Float,
    onChange: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    deadzone: Float = 0.12f,
    enabled: Boolean = true,
    controlSize: Dp = 124.dp,
    knobSize: Dp = 52.dp
) {
    val travel = (controlSize - knobSize) / 2
    val innerDot = (knobSize * 0.27f).coerceAtLeast(8.dp)
    Box(
        modifier = modifier
            .size(controlSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (enabled) Modifier.pointerInput(deadzone, travel) {
                    val travelPx = travel.toPx()
                    fun axisFromFinger(pos: Offset): Pair<Float, Float> {
                        var dx = pos.x - size.width / 2f
                        var dy = pos.y - size.height / 2f
                        val len = hypot(dx, dy)
                        if (len > travelPx && len > 0f) {
                            dx = dx / len * travelPx
                            dy = dy / len * travelPx
                        }
                        var nx = if (travelPx > 0f) dx / travelPx else 0f
                        var ny = if (travelPx > 0f) dy / travelPx else 0f
                        val mag = hypot(nx, ny).coerceIn(0f, 1f)
                        if (mag < deadzone || mag == 0f) {
                            nx = 0f; ny = 0f
                        } else {
                            val scaled = (mag - deadzone) / (1f - deadzone)
                            val k = scaled / mag
                            nx *= k; ny *= k
                        }
                        return nx.coerceIn(-1f, 1f) to ny.coerceIn(-1f, 1f)
                    }
                    detectDragGestures(
                        onDragStart = { start ->
                            val (x, y) = axisFromFinger(start)
                            onChange(x, y)
                        },
                        onDragEnd = { onRelease() },
                        onDragCancel = { onRelease() }
                    ) { change, _ ->
                        val (x, y) = axisFromFinger(change.position)
                        onChange(x, y)
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset(x = travel * offsetX, y = travel * offsetY)
                .size(knobSize)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(innerDot)
                    .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
            )
        }
    }
}

// Center of an individual button: its saved split position if set, else the
// spot its old parent cluster geometry used to put it in (dp offsets from
// the cluster center, converted to play-area fractions).
internal fun buttonCenterFraction(
    layout: GamepadLayout,
    id: String,
    playWidthDp: Float,
    playHeightDp: Float,
    u: Float
): Pair<Float, Float> {
    layout.buttonPositions[id]?.let { return it }
    fun off(dxDp: Float, dyDp: Float, cx: Float, cy: Float): Pair<Float, Float> {
        val fx = if (playWidthDp > 0f) cx + dxDp * u / playWidthDp else cx
        val fy = if (playHeightDp > 0f) cy + dyDp * u / playHeightDp else cy
        return fx to fy
    }
    return when (id) {
        "LT" -> off(if (layout.contentMirrored) 36f else -36f, -59f, layout.triggersX, layout.triggersY)
        "RT" -> off(if (layout.contentMirrored) -36f else 36f, -59f, layout.triggersX, layout.triggersY)
        "LB" -> off(if (layout.contentMirrored) 36f else -36f, -7f, layout.triggersX, layout.triggersY)
        "RB" -> off(if (layout.contentMirrored) -36f else 36f, -7f, layout.triggersX, layout.triggersY)
        "BACK" -> off(if (layout.contentMirrored) 33f else -33f, 52f, layout.triggersX, layout.triggersY)
        "START" -> off(if (layout.contentMirrored) -33f else 33f, 52f, layout.triggersX, layout.triggersY)
        "Y" -> off(0f, -54f, layout.abxyX, layout.abxyY)
        "A" -> off(0f, 54f, layout.abxyX, layout.abxyY)
        "X" -> off(if (layout.contentMirrored) 54f else -54f, 0f, layout.abxyX, layout.abxyY)
        "B" -> off(if (layout.contentMirrored) -54f else 54f, 0f, layout.abxyX, layout.abxyY)
        "UP" -> off(0f, -52f, layout.dpadX, layout.dpadY)
        "DOWN" -> off(0f, 52f, layout.dpadX, layout.dpadY)
        "LEFT" -> off(-52f, 0f, layout.dpadX, layout.dpadY)
        "RIGHT" -> off(52f, 0f, layout.dpadX, layout.dpadY)
        "L3" -> layout.l3X to layout.l3Y
        "R3" -> layout.r3X to layout.r3Y
        else -> 0.5f to 0.5f
    }
}

// Positions one gamepad cluster inside the play area by its center fraction.
// In editing mode the cluster is draggable as a whole; centers stay valid
// under pointerInput restarts via rememberUpdatedState.
@Composable
internal fun PlacedGamepadCluster(
    playWidth: Dp,
    playHeight: Dp,
    centerX: Float,
    centerY: Float,
    width: Dp,
    height: Dp,
    editing: Boolean,
    alphaValue: Float,
    onMove: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    val currentX by rememberUpdatedState(centerX)
    val currentY by rememberUpdatedState(centerY)
    val currentOnMove by rememberUpdatedState(onMove)
    // Keep the whole cluster on screen even on narrow play areas.
    val halfWFrac = if (playWidth.value > 0f) ((width / 2) / playWidth).coerceIn(0f, 0.5f) else 0.5f
    val halfHFrac = if (playHeight.value > 0f) ((height / 2) / playHeight).coerceIn(0f, 0.5f) else 0.5f
    val renderX = centerX.coerceIn(halfWFrac, 1f - halfWFrac)
    val renderY = centerY.coerceIn(halfHFrac, 1f - halfHFrac)
    Box(
        modifier = Modifier
            .offset(x = playWidth * renderX - width / 2, y = playHeight * renderY - height / 2)
            .size(width, height)
            .alpha(alphaValue)
            .then(
                if (editing) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                else Modifier
            )
            .then(
                if (editing) Modifier.pointerInput(playWidth, playHeight) {
                    val playWPx = playWidth.toPx().coerceAtLeast(1f)
                    val playHPx = playHeight.toPx().coerceAtLeast(1f)
                    val minX = ((width / 2) / playWidth).coerceIn(0f, 0.5f)
                    val minY = ((height / 2) / playHeight).coerceIn(0f, 0.5f)
                    detectDragGestures { _, dragAmount ->
                        val nextX = (currentX + dragAmount.x / playWPx).coerceIn(minX, 1f - minX)
                        val nextY = (currentY + dragAmount.y / playHPx).coerceIn(minY, 1f - minY)
                        currentOnMove(nextX, nextY)
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
