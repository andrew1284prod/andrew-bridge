package com.andrew1284prod.andrewbridge

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class BridgeScreen {
    HOME,
    APKS,
    FILES,
    CONTROL,
    SCREEN,
    NOTES,
    TERMINAL,
    MONITOR,
    CLIPBOARD,
    SETTINGS,
    UPDATES,
    CREDITS
}

// One-tap bundles of interaction toggles (see applyPreset in AndrewBridgeApp).
enum class InteractionPreset {
    DEFAULT,
    BATTERY,
    FULL,
    QUIET
}

enum class ClipboardSyncMode {
    OFF,
    ASK,
    ON
}

// Drawer sections the user can reorder/hide in Settings. Credits is NOT in
// this list: it is pinned last in the drawer and cannot be hidden. Updates
// is also NOT here: it is pinned second-to-last and cannot be moved, but
// unlike Credits it can be hidden (see readMenuHidden below).
val MENU_SECTIONS: List<BridgeScreen> = listOf(
    BridgeScreen.HOME,
    BridgeScreen.FILES,
    BridgeScreen.CONTROL,
    BridgeScreen.NOTES,
    BridgeScreen.MONITOR,
    BridgeScreen.APKS,
    BridgeScreen.TERMINAL,
    BridgeScreen.CLIPBOARD,
    BridgeScreen.SETTINGS
)

// Developer-oriented sections: hidden by default on a fresh install.
val DEV_MENU_SECTIONS: Set<BridgeScreen> = setOf(BridgeScreen.APKS, BridgeScreen.TERMINAL)

fun readMenuOrder(prefs: SharedPreferences): List<BridgeScreen> {
    val saved = prefs.getString("menu_order", null)
    if (saved.isNullOrBlank()) return MENU_SECTIONS
    val parsed = saved.split(",").mapNotNull { token ->
        runCatching { BridgeScreen.valueOf(token.trim()) }.getOrNull()
    }.filter { it in MENU_SECTIONS }
    val merged = parsed.toMutableList()
    for (s in MENU_SECTIONS) {
        if (s !in merged) merged.add(s)
    }
    return merged
}

fun readMenuHidden(prefs: SharedPreferences): Set<BridgeScreen> {
    if (!prefs.contains("menu_hidden")) return DEV_MENU_SECTIONS
    val saved = prefs.getStringSet("menu_hidden", null) ?: return DEV_MENU_SECTIONS
    return saved.mapNotNull { runCatching { BridgeScreen.valueOf(it) }.getOrNull() }
        .filter { it in MENU_SECTIONS || it == BridgeScreen.UPDATES }
        .toSet()
}

enum class AppLang {
    RU,
    EN
}

// pref: "auto" (device locale), "ru" or "en".
fun resolveAppLang(pref: String, deviceLanguage: String): AppLang = when (pref) {
    "en" -> AppLang.EN
    "ru" -> AppLang.RU
    else -> if (deviceLanguage.lowercase().startsWith("ru")) AppLang.RU else AppLang.EN
}

data class DiscoveredPc(
    val name: String,
    val address: String,
    val port: Int,
    val nick: String = "",
    val platform: String = ""
) {
    val baseUrl: String
        get() = "http://$address:$port"
    val label: String
        get() = "$address:$port"
}

data class PcInfo(
    val name: String,
    val hostname: String,
    val user: String,
    val port: Int,
    val version: Int,
    val apkDir: String,
    val shareDir: String,
    val inboxDir: String,
    val apkCount: Int,
    val shareCount: Int,
    val inboxCount: Int = 0,
    val diskFree: Long,
    val primaryIp: String,
    val clipboardTool: String = "",
    val notifyTool: String = "",
    val nick: String = "",
    val build: Int = 0,
    val buildName: String = "",
    val platform: String = "",
    val authRequired: Boolean = false
) {
    val isWindows: Boolean
        get() = platform.equals("windows", ignoreCase = true)
}

data class InboxMessage(
    val id: Int,
    val title: String,
    val text: String,
    val time: Long
)

data class PcClipboard(
    val text: String,
    val origin: String,
    val updatedAt: Long,
    val version: Long = 0,
    val changed: Boolean = false
)

data class RemoteApp(
    val id: String,
    val name: String,
    val available: Boolean = true,
    val command: String = "",
    val icon: String = ""
)

data class QuickAction(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val type: String, // "app", "keys", "command"
    val value: String, // app id / key combo text / shell command
    val appName: String = ""
)

data class ExecResult(
    val code: Int,
    val output: String
)

data class RemoteFile(
    val name: String,
    val path: String,
    val size: Long,
    val modified: Long,
    val isDir: Boolean,
    val duration: Long = 0L,
    val packageName: String = "",
    val versionCode: Long = 0L,
    val versionName: String = ""
) {
    private fun extension(): String = name.substringAfterLast('.', "").lowercase()

    val isImage: Boolean
        get() = extension() in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")

    val isVideo: Boolean
        get() = extension() in setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v")

    val isText: Boolean
        get() = extension() in setOf("txt", "md", "log", "json", "csv", "xml", "html", "htm")
}

data class PcConnection(
    val baseUrl: String,
    val info: PcInfo,
    val authHash: String = ""
) {
    val isWindows: Boolean
        get() = info.isWindows
}

data class NoteAttachment(
    val id: String,
    val name: String,
    val size: Long,
    val contentType: String
)

data class BridgeNote(
    val id: String,
    val title: String,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val tags: List<String> = emptyList(),
    val attachments: List<NoteAttachment> = emptyList()
)

data class MediaPlayerInfo(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val status: String,
    val positionUs: Long,
    val lengthUs: Long,
    val url: String = "",
    val isYouTube: Boolean = false,
    val rate: Float = 1f
)

data class MediaStateInfo(
    val players: List<MediaPlayerInfo>,
    val volume: Float,
    val muted: Boolean
)

data class TempReading(
    val name: String,
    val celsius: Float
)

data class GpuReading(
    val vendor: String = "",
    val name: String = "",
    val usagePercent: Float? = null,
    val tempC: Float? = null,
    val memUsedMb: Int? = null,
    val memTotalMb: Int? = null,
    val memPercent: Float? = null
)

data class PcMonitor(
    val cpuPercent: Float = 0f,
    val load1: Double = 0.0,
    val load5: Double = 0.0,
    val load15: Double = 0.0,
    val memPercent: Float = 0f,
    val memTotalKb: Long = 0L,
    val memUsedKb: Long = 0L,
    val swapPercent: Float = 0f,
    val diskPercent: Float = 0f,
    val diskFree: Long = 0L,
    val uptimeSec: Long = 0L,
    val processCount: Int = 0,
    val temps: List<TempReading> = emptyList(),
    val gpus: List<GpuReading> = emptyList(),
    val netIface: String = "",
    val netRxBps: Long = 0L,
    val netTxBps: Long = 0L
)

data class RumbleEvent(
    val seq: Long,
    val strong: Int,
    val weak: Int,
    val durationMs: Int,
    val action: String,
    val effectId: Int = 0,
    // Full ff_effect as uploaded by the game (0x50 rumble, 0x51 periodic,
    // 0x52 constant, 0x53 ramp); absent on old servers.
    val effectType: Int = 0x50,
    val waveform: Int = 0,
    val periodMs: Int = 0,
    val magnitude: Int = 0,
    val offset: Int = 0,
    val phase: Int = 0,
    val level: Int = 0,
    val startLevel: Int = 0,
    val endLevel: Int = 0,
    val attackMs: Int = 0,
    val attackLevel: Int = 0,
    val fadeMs: Int = 0,
    val fadeLevel: Int = 0,
    val delayMs: Int = 0,
    val direction: Int = 0
)

// One currently playing FF effect on the phone side, mixed by effect id.
data class ActiveRumble(
    val event: RumbleEvent,
    val expiresAtMs: Long
)

data class RumblePoll(
    val events: List<RumbleEvent>,
    val seq: Long
)

data class TerminalSessionInfo(
    val id: String,
    val alive: Boolean,
    val createdAt: Long,
    val shell: String,
    val pid: Int
)

data class TerminalOutput(
    val text: String,
    val cursor: Long,
    val reset: Boolean,
    val alive: Boolean
)

// Physical on-screen controls that can be remapped to gamepad actions.
val gamepadPhysicalButtons = listOf(
    "A", "B", "X", "Y", "LB", "RB", "LT", "RT",
    "BACK", "START", "L3", "R3", "UP", "DOWN", "LEFT", "RIGHT"
)

// Gamepad actions a physical button can trigger (NONE = does nothing).
val gamepadButtonTargets = gamepadPhysicalButtons + listOf("GUIDE", "NONE")

// Elements with individual opacity/visibility in the layout editor:
// every button plus the two sticks.
val gamepadStyleElements = gamepadPhysicalButtons + listOf("LSTICK", "RSTICK")

// Fullscreen gamepad layout. Element centers are fractions (0..1) of the play area.
// Element ids: lstick, dpad, triggers, l3, rstick, r3, abxy.
data class GamepadLayout(
    val id: String,
    val name: String,
    val custom: Boolean = false,
    val scale: Float = 1f,
    val opacity: Float = 1f,
    val deadzone: Float = 0.12f,
    val dpadAsStick: Boolean = true,
    val contentMirrored: Boolean = false,
    // Physical button id -> gamepad action id. Missing = identity mapping.
    // Several physical buttons may map to the same action.
    val buttonMap: Map<String, String> = emptyMap(),
    // Per-element styling/positions. Missing entries fall back to the
    // cluster-derived defaults (split buttons sit where the cluster put them).
    val buttonOpacity: Map<String, Float> = emptyMap(),
    val hiddenButtons: Set<String> = emptySet(),
    val buttonPositions: Map<String, Pair<Float, Float>> = emptyMap(),
    // Per-button size multiplier on top of the global scale. Missing = 1.0.
    val buttonScale: Map<String, Float> = emptyMap(),
    val leftStickX: Float = 0.10f,
    val leftStickY: Float = 0.30f,
    val dpadX: Float = 0.10f,
    val dpadY: Float = 0.72f,
    val triggersX: Float = 0.50f,
    val triggersY: Float = 0.30f,
    val l3X: Float = 0.20f,
    val l3Y: Float = 0.30f,
    val rightStickX: Float = 0.50f,
    val rightStickY: Float = 0.78f,
    val r3X: Float = 0.40f,
    val r3Y: Float = 0.78f,
    val abxyX: Float = 0.90f,
    val abxyY: Float = 0.50f
) {
    fun targetFor(physical: String): String = buttonMap[physical] ?: physical

    fun withButtonAssignment(physical: String, target: String): GamepadLayout {
        val base = gamepadPhysicalButtons.associateWith { targetFor(it) }.toMutableMap()
        base[physical] = target
        return copy(buttonMap = base)
    }

    fun opacityFor(id: String): Float = (buttonOpacity[id] ?: opacity).coerceIn(0f, 1f)

    fun isHidden(id: String): Boolean = id in hiddenButtons

    fun withButtonOpacity(id: String, value: Float): GamepadLayout =
        copy(buttonOpacity = buttonOpacity + (id to value.coerceIn(0f, 1f)))

    fun withButtonHidden(id: String, hidden: Boolean): GamepadLayout =
        copy(hiddenButtons = if (hidden) hiddenButtons + id else hiddenButtons - id)

    fun withButtonPosition(id: String, x: Float, y: Float): GamepadLayout =
        copy(buttonPositions = buttonPositions + (id to (x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f))))

    fun scaleFor(id: String): Float = (buttonScale[id] ?: 1f).coerceIn(0.5f, 2f)

    fun withButtonScale(id: String, value: Float): GamepadLayout =
        copy(buttonScale = buttonScale + (id to value.coerceIn(0.5f, 2f)))

    fun resetButtonStyle(id: String): GamepadLayout = copy(
        buttonMap = buttonMap - id,
        buttonOpacity = buttonOpacity - id,
        hiddenButtons = hiddenButtons - id,
        buttonPositions = buttonPositions - id,
        buttonScale = buttonScale - id
    )

    fun positionOf(element: String): Pair<Float, Float> = when (element) {
        "dpad" -> dpadX to dpadY
        "triggers" -> triggersX to triggersY
        "l3" -> l3X to l3Y
        "rstick" -> rightStickX to rightStickY
        "r3" -> r3X to r3Y
        "abxy" -> abxyX to abxyY
        else -> leftStickX to leftStickY
    }

    fun moved(element: String, x: Float, y: Float): GamepadLayout {
        val cx = x.coerceIn(0f, 1f)
        val cy = y.coerceIn(0f, 1f)
        return when (element) {
            "dpad" -> copy(dpadX = cx, dpadY = cy)
            "triggers" -> copy(triggersX = cx, triggersY = cy)
            "l3" -> copy(l3X = cx, l3Y = cy)
            "rstick" -> copy(rightStickX = cx, rightStickY = cy)
            "r3" -> copy(r3X = cx, r3Y = cy)
            "abxy" -> copy(abxyX = cx, abxyY = cy)
            else -> copy(leftStickX = cx, leftStickY = cy)
        }
    }

    fun resetPositions(): GamepadLayout {
        val defaults = GamepadLayout(id = id, name = name)
        return copy(
            buttonPositions = emptyMap(),
            leftStickX = defaults.leftStickX, leftStickY = defaults.leftStickY,
            dpadX = defaults.dpadX, dpadY = defaults.dpadY,
            triggersX = defaults.triggersX, triggersY = defaults.triggersY,
            l3X = defaults.l3X, l3Y = defaults.l3Y,
            rightStickX = defaults.rightStickX, rightStickY = defaults.rightStickY,
            r3X = defaults.r3X, r3Y = defaults.r3Y,
            abxyX = defaults.abxyX, abxyY = defaults.abxyY
        )
    }

    fun mirrored(): GamepadLayout = copy(
        contentMirrored = !contentMirrored,
        buttonPositions = buttonPositions.mapValues { (_, pos) -> (1f - pos.first) to pos.second },
        leftStickX = 1f - leftStickX,
        dpadX = 1f - dpadX,
        triggersX = 1f - triggersX,
        l3X = 1f - l3X,
        rightStickX = 1f - rightStickX,
        r3X = 1f - r3X,
        abxyX = 1f - abxyX
    )

    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("name", name)
        obj.put("scale", scale.toDouble())
        obj.put("opacity", opacity.toDouble())
        obj.put("deadzone", deadzone.toDouble())
        obj.put("dpadAsStick", dpadAsStick)
        obj.put("contentMirrored", contentMirrored)
        val mapObj = JSONObject()
        buttonMap.forEach { (physical, target) -> mapObj.put(physical, target) }
        obj.put("buttonMap", mapObj)
        val opacityObj = JSONObject()
        buttonOpacity.forEach { (id, value) -> opacityObj.put(id, value.toDouble()) }
        obj.put("buttonOpacity", opacityObj)
        val hiddenArr = JSONArray()
        hiddenButtons.forEach { hiddenArr.put(it) }
        obj.put("hiddenButtons", hiddenArr)
        val positionsObj = JSONObject()
        buttonPositions.forEach { (id, pos) ->
            val arr = JSONArray()
            arr.put(pos.first.toDouble())
            arr.put(pos.second.toDouble())
            positionsObj.put(id, arr)
        }
        obj.put("buttonPositions", positionsObj)
        val scaleObj = JSONObject()
        buttonScale.forEach { (id, value) -> scaleObj.put(id, value.toDouble()) }
        obj.put("buttonScale", scaleObj)
        obj.put("leftStickX", leftStickX.toDouble()); obj.put("leftStickY", leftStickY.toDouble())
        obj.put("dpadX", dpadX.toDouble()); obj.put("dpadY", dpadY.toDouble())
        obj.put("triggersX", triggersX.toDouble()); obj.put("triggersY", triggersY.toDouble())
        obj.put("l3X", l3X.toDouble()); obj.put("l3Y", l3Y.toDouble())
        obj.put("rightStickX", rightStickX.toDouble()); obj.put("rightStickY", rightStickY.toDouble())
        obj.put("r3X", r3X.toDouble()); obj.put("r3Y", r3Y.toDouble())
        obj.put("abxyX", abxyX.toDouble()); obj.put("abxyY", abxyY.toDouble())
        return obj
    }
}

fun builtinGamepadLayouts(): List<GamepadLayout> {
    val standard = GamepadLayout(id = "standard", name = "Стандарт")
    return listOf(
        standard,
        standard.copy(id = "big", name = "Большой", scale = 1.18f),
        standard.copy(id = "compact", name = "Компакт", scale = 0.82f),
        standard.mirrored().copy(id = "mirror", name = "Зеркальный")
    )
}

fun parseButtonMap(obj: JSONObject?): Map<String, String> {
    if (obj == null) return emptyMap()
    val result = mutableMapOf<String, String>()
    for (physical in gamepadPhysicalButtons) {
        val target = obj.optString(physical, "")
        if (target.isNotBlank() && target in gamepadButtonTargets) {
            result[physical] = target
        }
    }
    return result
}

fun parseButtonOpacity(obj: JSONObject?): Map<String, Float> {
    if (obj == null) return emptyMap()
    val result = mutableMapOf<String, Float>()
    for (id in gamepadStyleElements) {
        if (obj.has(id)) {
            result[id] = obj.optDouble(id, 1.0).toFloat().coerceIn(0f, 1f)
        }
    }
    return result
}

fun parseHiddenButtons(arr: JSONArray?): Set<String> {
    if (arr == null) return emptySet()
    val result = mutableSetOf<String>()
    for (i in 0 until arr.length()) {
        val id = arr.optString(i, "")
        if (id in gamepadStyleElements) result.add(id)
    }
    return result
}

fun parseButtonPositions(obj: JSONObject?): Map<String, Pair<Float, Float>> {
    if (obj == null) return emptyMap()
    val result = mutableMapOf<String, Pair<Float, Float>>()
    for (id in gamepadPhysicalButtons) {
        val arr = obj.optJSONArray(id) ?: continue
        if (arr.length() >= 2) {
            result[id] = arr.optDouble(0, 0.5).toFloat().coerceIn(0f, 1f) to
                arr.optDouble(1, 0.5).toFloat().coerceIn(0f, 1f)
        }
    }
    return result
}

fun parseButtonScale(obj: JSONObject?): Map<String, Float> {
    if (obj == null) return emptyMap()
    val result = mutableMapOf<String, Float>()
    for (id in gamepadStyleElements) {
        if (obj.has(id)) {
            result[id] = obj.optDouble(id, 1.0).toFloat().coerceIn(0.5f, 2f)
        }
    }
    return result
}

fun gamepadLayoutFromJson(obj: JSONObject): GamepadLayout {
    val fallback = GamepadLayout(id = "custom", name = "Мой пресет")
    fun pos(key: String, default: Float): Float =
        if (obj.has(key)) obj.optDouble(key, default.toDouble()).toFloat().coerceIn(0f, 1f) else default
    return GamepadLayout(
        id = obj.optString("id", fallback.id).ifBlank { fallback.id },
        name = obj.optString("name", fallback.name).ifBlank { fallback.name },
        custom = true,
        scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.5f, 1.6f),
        opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.25f, 1f),
        deadzone = obj.optDouble("deadzone", 0.12).toFloat().coerceIn(0f, 0.5f),
        dpadAsStick = obj.optBoolean("dpadAsStick", true),
        contentMirrored = obj.optBoolean("contentMirrored", false),
        buttonMap = parseButtonMap(obj.optJSONObject("buttonMap")),
        buttonOpacity = parseButtonOpacity(obj.optJSONObject("buttonOpacity")),
        hiddenButtons = parseHiddenButtons(obj.optJSONArray("hiddenButtons")),
        buttonPositions = parseButtonPositions(obj.optJSONObject("buttonPositions")),
        buttonScale = parseButtonScale(obj.optJSONObject("buttonScale")),
        leftStickX = pos("leftStickX", fallback.leftStickX), leftStickY = pos("leftStickY", fallback.leftStickY),
        dpadX = pos("dpadX", fallback.dpadX), dpadY = pos("dpadY", fallback.dpadY),
        triggersX = pos("triggersX", fallback.triggersX), triggersY = pos("triggersY", fallback.triggersY),
        l3X = pos("l3X", fallback.l3X), l3Y = pos("l3Y", fallback.l3Y),
        rightStickX = pos("rightStickX", fallback.rightStickX), rightStickY = pos("rightStickY", fallback.rightStickY),
        r3X = pos("r3X", fallback.r3X), r3Y = pos("r3Y", fallback.r3Y),
        abxyX = pos("abxyX", fallback.abxyX), abxyY = pos("abxyY", fallback.abxyY)
    )
}

fun gamepadLayoutsToJson(layouts: List<GamepadLayout>): String {
    val arr = JSONArray()
    layouts.forEach { arr.put(it.toJson()) }
    return arr.toString()
}

fun parseGamepadLayouts(json: String?): List<GamepadLayout> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        val result = mutableListOf<GamepadLayout>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(gamepadLayoutFromJson(obj))
        }
        result
    } catch (e: Exception) {
        emptyList()
    }
}

// One full gamepad snapshot queued for the serialized sender.
data class GamepadSnapshot(
    val baseUrl: String,
    val axes: Map<String, Float>,
    val buttons: Map<String, Boolean>,
    val authHash: String = "",
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
)
