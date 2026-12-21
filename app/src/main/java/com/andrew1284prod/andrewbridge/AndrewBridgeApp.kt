package com.andrew1284prod.andrewbridge

import android.Manifest
import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.graphics.Bitmap
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun AndrewBridgeApp(initialScreen: BridgeScreen = BridgeScreen.HOME) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE) }
    var themeMode by remember {
        mutableStateOf(
            try {
                ThemeMode.valueOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
            } catch (e: Exception) {
                ThemeMode.SYSTEM
            }
        )
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val revealAnim = remember { Animatable(0f) }
    var revealBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var revealMaxRadius by remember { mutableStateOf(0f) }
    var revealJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var motionBlurEnabled by remember { mutableStateOf(prefs.getBoolean("motion_blur_enabled", true)) }
    fun setMotionBlurEnabled(value: Boolean) {
        motionBlurEnabled = value
        prefs.edit().putBoolean("motion_blur_enabled", value).apply()
    }
    var themeButtonCenter by remember { mutableStateOf(Offset.Zero) }

    val staticScheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFFB7A6FF),
            onPrimary = Color(0xFF1D1038),
            secondary = Color(0xFF7DE8C3),
            background = Color(0xFF121218),
            surface = Color(0xFF1D1D28),
            surfaceVariant = Color(0xFF2B2B3D),
            onSurface = Color(0xFFEDEDF5),
            onSurfaceVariant = Color(0xFFB9B9CC)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF5B3DF5),
            onPrimary = Color.White,
            secondary = Color(0xFF00796B),
            background = Color(0xFFF7F5FF),
            surface = Color.White,
            surfaceVariant = Color(0xFFF0EBFF),
            onSurface = Color(0xFF1B1B26),
            onSurfaceVariant = Color(0xFF5A5A6E)
        )
    }
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        staticScheme
    }

    var connection by remember { mutableStateOf<PcConnection?>(null) }
    val discovered = remember { mutableStateListOf<DiscoveredPc>() }
    var manualAddress by remember { mutableStateOf(prefs.getString("saved_address", "") ?: "") }
    var savedName by remember { mutableStateOf(prefs.getString("saved_name", "") ?: "") }
    var savedBase by remember { mutableStateOf(prefs.getString("saved_base", "") ?: "") }
    var savedNick by remember {
        mutableStateOf(
            (prefs.getString("saved_nick", "") ?: "").ifBlank { prefs.getString("saved_name", "") ?: "" }
        )
    }
    var mediaPollSec by remember { mutableStateOf(prefs.getFloat("media_poll_sec", 1f)) }
    var monitorPollSec by remember { mutableStateOf(prefs.getFloat("monitor_poll_sec", 2f)) }
    var foregroundPollSec by remember { mutableStateOf(prefs.getFloat("foreground_poll_sec", 25f)) }
    var terminalPollSec by remember { mutableStateOf(prefs.getFloat("terminal_poll_sec", 20f)) }
    var pcAutoconnect by remember { mutableStateOf(false) }
    var connectPassword by remember { mutableStateOf("") }
    var langPref by remember { mutableStateOf(prefs.getString("app_lang", "auto") ?: "auto") }
    val deviceLanguage = remember { Locale.getDefault().language }
    val appLang = resolveAppLang(langPref, deviceLanguage)
    var screen by rememberSaveable { mutableStateOf(initialScreen) }
    LaunchedEffect(screen) { BridgeLog.d("Nav", "screen=$screen") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var menuOrder by remember { mutableStateOf(readMenuOrder(prefs)) }
    var menuHidden by remember { mutableStateOf(readMenuHidden(prefs)) }

    // --- App updates (GitHub releases) and pre-connection start menu ---
    var updateCheckEnabled by remember { mutableStateOf(prefs.getBoolean("update_check_enabled", true)) }
    var updateWifiOnly by remember { mutableStateOf(prefs.getBoolean("update_wifi_only", false)) }
    var showUpdateBadge by remember { mutableStateOf(prefs.getBoolean("update_badge", true)) }
    var startMenuEnabled by remember { mutableStateOf(prefs.getBoolean("start_menu_enabled", true)) }
    var debugLoggingEnabled by remember { mutableStateOf(BridgeLog.isEnabled()) }
    fun setDebugLoggingEnabled(value: Boolean) {
        debugLoggingEnabled = value
        BridgeLog.setEnabled(context, value)
    }
    var interactionPreset by remember {
        mutableStateOf(
            runCatching { InteractionPreset.valueOf(prefs.getString("interaction_preset", "DEFAULT") ?: "DEFAULT") }
                .getOrDefault(InteractionPreset.DEFAULT)
        )
    }
    var latestRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateState by remember { mutableStateOf(UpdateUiState(UpdateKind.IDLE)) }
    var updatesServerInfo by remember { mutableStateOf<PcInfo?>(null) }
    val currentVersionName = remember { currentAppVersionName(context) }
    val currentBuild = remember(currentVersionName) { buildNumberOf(currentVersionName) }
    val updateAvailable = latestRelease?.let { buildNumberOf(it.tagName) > currentBuild } == true
    var showConnectPanel by rememberSaveable { mutableStateOf(false) }
    var showSettingsPanel by rememberSaveable { mutableStateOf(false) }
    var showUpdatesPanel by rememberSaveable { mutableStateOf(false) }
    var showCreditsPanel by rememberSaveable { mutableStateOf(false) }
    fun persistMenuPrefs() {
        prefs.edit()
            .putString("menu_order", menuOrder.joinToString(",") { it.name })
            .putStringSet("menu_hidden", menuHidden.map { it.name }.toSet())
            .apply()
    }
    var apks by remember { mutableStateOf<List<RemoteFile>>(emptyList()) }
    var apkInstalledTick by remember { mutableIntStateOf(0) }
    var apkSearch by remember { mutableStateOf("") }
    var files by remember { mutableStateOf<List<RemoteFile>>(emptyList()) }
    var currentPath by remember { mutableStateOf("") }
    var filesRoot by remember { mutableStateOf<String?>(null) }
    var viewerFile by remember { mutableStateOf<RemoteFile?>(null) }
    var viewerSource by remember { mutableStateOf("shared") }
    var viewerImage by remember { mutableStateOf<Bitmap?>(null) }
    var heroBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var thumbnailRects by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var editText by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<RemoteFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<RemoteFile?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showMoveDialog by remember { mutableStateOf(false) }
    var moveTargets by remember { mutableStateOf<List<RemoteFile>>(emptyList()) }
    var movePickerPath by remember { mutableStateOf("") }
    var moveFolderItems by remember { mutableStateOf<List<RemoteFile>>(emptyList()) }
    val haptic = LocalHapticFeedback.current
    val filesGridState = rememberLazyGridState()
    val filesNavKey = if (filesRoot == null) "root" else "$filesRoot:$currentPath"
    val viewerZoom = remember { Animatable(0f) }
    var viewerSourceRect by remember { mutableStateOf<Rect?>(null) }
    var viewerTargetRect by remember { mutableStateOf<Rect?>(null) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableFloatStateOf(-1f) }
    val bgFile = remember { File(context.filesDir, "background/bg.img") }
    var backgroundVersion by remember { mutableIntStateOf(0) }
    var hasBackground by remember { mutableStateOf(bgFile.exists()) }
    val bgBitmap = remember(backgroundVersion) { loadSampledBitmap(bgFile) }
    var notifToPc by remember { mutableStateOf(prefs.getBoolean("notif_to_pc", true)) }
    var notifFromPc by remember { mutableStateOf(prefs.getBoolean("notif_from_pc", true)) }
    var clipboardSyncMode by remember {
        mutableStateOf(
            runCatching {
                ClipboardSyncMode.valueOf(
                    prefs.getString("clipboard_sync_mode", null)
                        ?: if (prefs.getBoolean("clipboard_sync", false)) "ON" else "OFF"
                )
            }.getOrDefault(ClipboardSyncMode.OFF)
        )
    }
    val clipboardEnabled = clipboardSyncMode != ClipboardSyncMode.OFF
    var pendingPcClipboard by remember { mutableStateOf("") }
    var pcClipboardPreview by remember { mutableStateOf("") }
    var phoneClipboardPreview by remember { mutableStateOf(readPhoneClipboard(context).orEmpty()) }
    var backgroundEnabled by remember { mutableStateOf(prefs.getBoolean("background_mode", false)) }
    var lastOutboxId by remember { mutableIntStateOf(prefs.getInt("last_outbox_id", 0)) }
    var lastClipText by remember { mutableStateOf(prefs.getString("last_clip_text", "") ?: "") }
    var lastClipVersion by remember { mutableStateOf(prefs.getLong("last_clip_version", 0L)) }
    var listenerGranted by remember { mutableStateOf(isListenerGranted(context)) }
    var notifPermGranted by remember { mutableStateOf(hasPostNotificationsPermission(context)) }
    var lastClipboardNote by remember { mutableStateOf("") }
    var appsList by remember { mutableStateOf<List<RemoteApp>>(emptyList()) }
    var execCommandText by remember { mutableStateOf("") }
    var execOutput by remember { mutableStateOf("") }
    fun parseQuickActions(raw: String?): List<QuickAction> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                QuickAction(
                    id = o.optString("id", java.util.UUID.randomUUID().toString()),
                    title = o.optString("title"),
                    type = o.optString("type"),
                    value = o.optString("value"),
                    appName = o.optString("appName")
                )
            }.filter { it.title.isNotBlank() && it.type.isNotBlank() }
        } catch (_: Exception) { emptyList() }
    }
    fun saveQuickActions(list: List<QuickAction>) {
        val arr = org.json.JSONArray()
        list.forEach { a ->
            val o = org.json.JSONObject()
            o.put("id", a.id); o.put("title", a.title); o.put("type", a.type); o.put("value", a.value); o.put("appName", a.appName)
            arr.put(o)
        }
        prefs.edit().putString("quick_actions_v1", arr.toString()).apply()
    }
    var quickActions by remember { mutableStateOf(parseQuickActions(prefs.getString("quick_actions_v1", null))) }
    var quickActionsHidden by remember { mutableStateOf(prefs.getBoolean("quick_actions_hidden", false)) }
    var showAddQuickAction by remember { mutableStateOf(false) }
    var newQaTitle by remember { mutableStateOf("") }
    var newQaType by remember { mutableStateOf("app") }
    var newQaValue by remember { mutableStateOf("") }
    var newQaAppName by remember { mutableStateOf("") }
    var allAppsForPicker by remember { mutableStateOf<List<RemoteApp>>(emptyList()) }
    var powerConfirm by remember { mutableStateOf<String?>(null) }
    var mediaState by remember { mutableStateOf(MediaStateInfo(emptyList(), 0f, false)) }
    var volumeDragValue by remember { mutableStateOf<Float?>(null) }
    var seekDragSeconds by remember { mutableStateOf<Float?>(null) }
    var mediaStateAtMs by remember { mutableStateOf(0L) }
    var mediaNowMs by remember { mutableStateOf(0L) }
    var lastVolumeSendAt by remember { mutableStateOf(0L) }
    val volumeDispatcher = remember { Executors.newSingleThreadExecutor().asCoroutineDispatcher() }
    var monitorData by remember { mutableStateOf(PcMonitor()) }
    val cpuHistory = remember { mutableStateListOf<Float>() }
    val memHistory = remember { mutableStateListOf<Float>() }
    var terminalSessions by remember { mutableStateOf<List<TerminalSessionInfo>>(emptyList()) }
    var selectedTerminalId by remember { mutableStateOf<String?>(null) }
    var terminalOutput by remember { mutableStateOf("") }
    var terminalCursor by remember { mutableStateOf(0L) }
    var terminalInput by remember { mutableStateOf("") }
    var terminalEndNotified by remember { mutableStateOf(false) }
    var gamepadFullscreen by rememberSaveable { mutableStateOf(false) }
    var gpLX by remember { mutableStateOf(0f) }
    var gpLY by remember { mutableStateOf(0f) }
    var gpRX by remember { mutableStateOf(0f) }
    var gpRY by remember { mutableStateOf(0f) }
    var gpDup by remember { mutableStateOf(false) }
    var gpDdown by remember { mutableStateOf(false) }
    var gpDleft by remember { mutableStateOf(false) }
    var gpDright by remember { mutableStateOf(false) }
    var gpA by remember { mutableStateOf(false) }
    var gpB by remember { mutableStateOf(false) }
    var gpX by remember { mutableStateOf(false) }
    var gpY by remember { mutableStateOf(false) }
    var gpLB by remember { mutableStateOf(false) }
    var gpRB by remember { mutableStateOf(false) }
    var gpLT by remember { mutableStateOf(false) }
    var gpRT by remember { mutableStateOf(false) }
    var gpBack by remember { mutableStateOf(false) }
    var gpStart by remember { mutableStateOf(false) }
    var gpL3 by remember { mutableStateOf(false) }
    var gpR3 by remember { mutableStateOf(false) }
    var lastGamepadSendAt by remember { mutableStateOf(0L) }
    var gamepadPresetId by rememberSaveable { mutableStateOf(prefs.getString("gamepad_preset_id", "standard") ?: "standard") }
    var customGamepadLayouts by remember { mutableStateOf(parseGamepadLayouts(prefs.getString("gamepad_custom_presets_v1", null))) }
    var gamepadEditing by remember { mutableStateOf(false) }
    var gamepadPanelCollapsed by remember { mutableStateOf(false) }
    val activeRumbles = remember { mutableMapOf<Int, ActiveRumble>() }
    var lastRumbleSignature by remember { mutableStateOf<String?>(null) }
    var lastRumbleUntilMs by remember { mutableStateOf(0L) }
    var lastRumbleLevel by remember { mutableStateOf(0f) }
    var draftGamepadLayout by remember { mutableStateOf<GamepadLayout?>(null) }
    var draftSourceCustomId by remember { mutableStateOf<String?>(null) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showButtonMapDialog by remember { mutableStateOf(false) }
    var presetNameDraft by remember { mutableStateOf("") }
    var deletePresetTarget by remember { mutableStateOf<GamepadLayout?>(null) }
    val gamepadDispatcher = remember { Executors.newSingleThreadExecutor().asCoroutineDispatcher() }
    val pendingGamepadSnapshot = remember { AtomicReference<GamepadSnapshot?>(null) }
    var gamepadFlushScheduled by remember { mutableStateOf(false) }
    val builtinLayouts = remember { builtinGamepadLayouts() }
    val selectedGamepadLayout = (builtinLayouts + customGamepadLayouts)
        .firstOrNull { it.id == gamepadPresetId } ?: builtinLayouts.first()
    val activeGamepadLayout = if (gamepadEditing) draftGamepadLayout ?: selectedGamepadLayout else selectedGamepadLayout
    var rumbleCursor by remember { mutableStateOf(0L) }
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    var notes by remember { mutableStateOf<List<BridgeNote>>(emptyList()) }
    var notesSearch by remember { mutableStateOf("") }
    var notesEditing by remember { mutableStateOf(false) }
    var selectedNoteId by remember { mutableStateOf<String?>(null) }
    var noteTitle by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var noteDeleteConfirm by remember { mutableStateOf(false) }
    var noteDiscardConfirm by remember { mutableStateOf(false) }
    var notePinned by remember { mutableStateOf(false) }
    var noteArchived by remember { mutableStateOf(false) }
    var noteTagsText by remember { mutableStateOf("") }
    var showArchivedNotes by remember { mutableStateOf(false) }
    var noteAttachmentDeleteTarget by remember { mutableStateOf<NoteAttachment?>(null) }
    var viewingAttachment by remember { mutableStateOf<NoteAttachment?>(null) }
    var viewingNoteId by remember { mutableStateOf<String?>(null) }
    var viewingBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val scope = rememberCoroutineScope()
    val handler = remember { Handler(Looper.getMainLooper()) }

    LaunchedEffect(screen, connection?.baseUrl) {
        if (screen == BridgeScreen.CONTROL && connection != null && appsList.isEmpty()) {
            val c = connection ?: return@LaunchedEffect
            val list = withContext(Dispatchers.IO) { runCatching { PcClient(c.baseUrl, c.authHash).listApps() }.getOrDefault(emptyList()) }
            if (list.isNotEmpty()) appsList = list
        }
    }
    LaunchedEffect(connection?.baseUrl) {
        val conn = connection ?: return@LaunchedEffect
        while (true) {
            val incoming = SharedIncoming.drain()
            if (incoming.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    for (uri in incoming) {
                        try {
                            val name = run {
                                var n: String? = null
                                try {
                                    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                                        val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                        if (idx >= 0 && c.moveToFirst()) n = c.getString(idx)
                                    }
                                } catch (_: Exception) {}
                                (n ?: uri.lastPathSegment ?: "shared_${System.currentTimeMillis()}").take(120)
                            }
                            val tmp = java.io.File(context.cacheDir, "share_" + System.currentTimeMillis() + "_" + name.replace('/', '_'))
                            context.contentResolver.openInputStream(uri)?.use { ins -> tmp.outputStream().use { outs -> ins.copyTo(outs) } }
                            PcClient(conn.baseUrl, conn.authHash).upload(tmp, name, "", { _ -> })
                            runCatching { tmp.delete() }
                            BridgeLog.i("Share", "uploaded $name")
                        } catch (e: Exception) {
                            BridgeLog.e("Share", "upload failed for $uri", e)
                        }
                    }
                }
                withContext(Dispatchers.Main) { android.widget.Toast.makeText(context, tr(appLang, "Файлы отправлены на ПК", "Files sent to PC"), android.widget.Toast.LENGTH_LONG).show() }
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun startVisualTransition(applyChange: () -> Unit) {
        val activeJob = revealJob
        if (activeJob?.isActive == true) {
            activeJob.cancel()
            revealJob = null
            // don't reverse; fall through and start a fresh transition on top of current frame
        }
        if (revealBitmap != null) {
            revealBitmap?.recycle()
            revealBitmap = null
        }
        val window = (context as? Activity)?.window
        if (window == null) {
            applyChange()
            return
        }
        try {
            val w = window.decorView.width
            val h = window.decorView.height
            if (w <= 0 || h <= 0) {
                applyChange()
                return
            }
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            revealMaxRadius = hypot(w.toFloat(), h.toFloat()) * 1.05f
            val duration = if (motionBlurEnabled) 900 else 650
            PixelCopy.request(window, bmp, { result ->
                if (result == PixelCopy.SUCCESS) {
                    revealBitmap = bmp
                    applyChange()
                    revealJob = scope.launch {
                        revealAnim.snapTo(0f)
                        try {
                            revealAnim.animateTo(
                                revealMaxRadius,
                                tween(durationMillis = duration, easing = FastOutSlowInEasing)
                            )
                        } finally {
                            if (revealAnim.value >= revealMaxRadius - 1f) {
                                revealBitmap?.recycle()
                                revealBitmap = null
                            }
                            revealJob = null
                        }
                    }
                } else {
                    bmp.recycle()
                    applyChange()
                }
            }, handler)
        } catch (e: Exception) {
            applyChange()
        }
    }

    fun startThemeTransition(targetDark: Boolean) {
        val newMode = if (targetDark) ThemeMode.DARK else ThemeMode.LIGHT
        startVisualTransition { setTheme(newMode) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifPermGranted = granted
        if (!granted) {
            toast(tr(appLang, "Без разрешения уведомления с ПК не покажутся", "Without permission, PC notifications will not show"))
        }
    }

    fun refreshPermissions() {
        listenerGranted = isListenerGranted(context)
        notifPermGranted = hasPostNotificationsPermission(context)
    }

    fun setNotifToPc(value: Boolean) {
        notifToPc = value
        prefs.edit().putBoolean("notif_to_pc", value).apply()
        if (value && !isListenerGranted(context)) {
            listenerGranted = false
            toast(tr(appLang, "Ещё нужно разрешить доступ к уведомлениям кнопкой ниже", "Notification access still needs to be allowed with the button below"))
        }
    }

    fun setNotifFromPc(value: Boolean) {
        notifFromPc = value
        prefs.edit().putBoolean("notif_from_pc", value).apply()
        if (value && Build.VERSION.SDK_INT >= 33 && !hasPostNotificationsPermission(context)) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun setClipboardSyncMode(mode: ClipboardSyncMode) {
        clipboardSyncMode = mode
        prefs.edit()
            .putString("clipboard_sync_mode", mode.name)
            .putBoolean("clipboard_sync", mode != ClipboardSyncMode.OFF)
            .apply()
        if (mode == ClipboardSyncMode.OFF) pendingPcClipboard = ""
    }

    fun setBackgroundEnabled(value: Boolean) {
        backgroundEnabled = value
        prefs.edit().putBoolean("background_mode", value).apply()
        if (value) {
            startBridgeService(context)
            toast(tr(appLang, "Фоновая служба запущена", "Background service started"))
        } else {
            stopBridgeService(context)
            toast(tr(appLang, "Фоновая служба остановлена", "Background service stopped"))
        }
    }

    fun setMediaPollSec(value: Float) {
        mediaPollSec = value
        prefs.edit().putFloat("media_poll_sec", value).apply()
    }

    fun setMonitorPollSec(value: Float) {
        monitorPollSec = value
        prefs.edit().putFloat("monitor_poll_sec", value).apply()
    }

    fun setForegroundPollSec(value: Float) {
        foregroundPollSec = value
        prefs.edit().putFloat("foreground_poll_sec", value).apply()
    }

    fun setTerminalPollSec(value: Float) {
        terminalPollSec = value
        prefs.edit().putFloat("terminal_poll_sec", value).apply()
    }

    fun setPcAutoconnectForCurrent(value: Boolean) {
        val c = connection ?: return
        pcAutoconnect = value
        setPcAutoconnectEnabled(prefs, c.info.nick.ifBlank { c.info.name }, c.baseUrl, value)
    }

    fun disconnectCurrentPc() {
        connection = null
        updatesServerInfo = null
        pcAutoconnect = false
        screen = BridgeScreen.HOME
    }

    LaunchedEffect(connection?.baseUrl, connection?.info?.nick, connection?.info?.name) {
        val c = connection
        pcAutoconnect = if (c == null) false else isPcAutoconnectEnabled(prefs, c.info.nick.ifBlank { c.info.name }, c.baseUrl)
    }

    fun setLangPref(value: String) {
        langPref = value
        prefs.edit().putString("app_lang", value).apply()
    }

    fun setUpdateWifiOnly(value: Boolean) {
        updateWifiOnly = value
        prefs.edit().putBoolean("update_wifi_only", value).apply()
    }

    fun setShowUpdateBadge(value: Boolean) {
        showUpdateBadge = value
        prefs.edit().putBoolean("update_badge", value).apply()
    }

    fun setStartMenuEnabled(value: Boolean) {
        startMenuEnabled = value
        prefs.edit().putBoolean("start_menu_enabled", value).apply()
    }

    fun applyPreset(preset: InteractionPreset) {
        interactionPreset = preset
        prefs.edit().putString("interaction_preset", preset.name).apply()
        when (preset) {
            InteractionPreset.DEFAULT -> {
                setNotifToPc(true); setNotifFromPc(true); setClipboardSyncMode(ClipboardSyncMode.OFF)
                setBackgroundEnabled(false); setUpdateWifiOnly(false)
            }
            InteractionPreset.BATTERY -> {
                setNotifToPc(false); setNotifFromPc(true); setClipboardSyncMode(ClipboardSyncMode.OFF)
                setBackgroundEnabled(false); setUpdateWifiOnly(true)
            }
            InteractionPreset.FULL -> {
                setNotifToPc(true); setNotifFromPc(true); setClipboardSyncMode(ClipboardSyncMode.ON)
                setBackgroundEnabled(true); setUpdateWifiOnly(false)
            }
            InteractionPreset.QUIET -> {
                setNotifToPc(false); setNotifFromPc(false); setClipboardSyncMode(ClipboardSyncMode.OFF)
                setBackgroundEnabled(false); setUpdateWifiOnly(false)
            }
        }
    }

    fun checkForUpdates(force: Boolean) {
        if (!updateCheckEnabled && !force) {
            updateState = UpdateUiState(UpdateKind.IDLE, release = latestRelease)
            return
        }
        if (!force && updateWifiOnly && isOnMeteredNetwork(context)) {
            updateState = UpdateUiState(UpdateKind.SKIPPED_WIFI, release = latestRelease)
            return
        }
        BridgeLog.i("Updates", "checkForUpdates force=$force currentBuild=$currentBuild")
        updateState = UpdateUiState(UpdateKind.CHECKING, release = latestRelease)
        scope.launch(Dispatchers.IO) {
            try {
                val info = fetchLatestRelease()
                latestRelease = info
                prefs.edit().putLong("last_update_check", System.currentTimeMillis()).apply()
                val kind = if (buildNumberOf(info.tagName) > currentBuild) UpdateKind.AVAILABLE else UpdateKind.UP_TO_DATE
                BridgeLog.i("Updates", "latest=${info.tagName} kind=$kind")
                updateState = UpdateUiState(kind, release = info)
            } catch (e: Exception) {
                BridgeLog.w("Updates", "checkForUpdates failed", e)
                updateState = UpdateUiState(UpdateKind.ERROR, release = latestRelease, error = e.message ?: e.toString())
            }
        }
    }

    fun setUpdateCheckEnabled(value: Boolean) {
        updateCheckEnabled = value
        prefs.edit().putBoolean("update_check_enabled", value).apply()
        if (value) {
            checkForUpdates(false)
        } else {
            updateState = UpdateUiState(UpdateKind.IDLE, release = latestRelease)
        }
    }

    fun downloadUpdate() {
        val info = latestRelease ?: return
        updateState = UpdateUiState(UpdateKind.DOWNLOADING, release = info)
        scope.launch(Dispatchers.IO) {
            try {
                val file = downloadReleaseApk(context, info) { progress, downloaded, total ->
                    updateState = UpdateUiState(UpdateKind.DOWNLOADING, release = info, downloadedBytes = downloaded, totalBytes = total)
                }
                updateState = UpdateUiState(UpdateKind.READY, release = info, file = file)
            } catch (e: Exception) {
                updateState = UpdateUiState(UpdateKind.ERROR, release = info, error = e.message ?: e.toString())
            }
        }
    }

    fun installDownloadedUpdate() {
        val file = updateState.file ?: return
        val info = updateState.release
        updateState = UpdateUiState(UpdateKind.INSTALLING, release = info, file = file)
        openInstaller(context, file)
        scope.launch {
            delay(1500)
            updateState = UpdateUiState(UpdateKind.READY, release = info, file = file)
        }
    }

    LaunchedEffect(Unit) {
        if (updateCheckEnabled) checkForUpdates(false)
    }

    LaunchedEffect(screen, showUpdatesPanel, connection?.baseUrl) {
        val c = connection
        updatesServerInfo = c?.info
        if (c != null && (screen == BridgeScreen.UPDATES || showUpdatesPanel)) {
            try {
                updatesServerInfo = withContext(Dispatchers.IO) { PcClient(c.baseUrl, c.authHash).info() }
            } catch (e: Exception) {
                // keep the connect-time info
            }
        }
    }

    fun openListenerSettings() {
        try {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            handler.postDelayed({ refreshPermissions() }, 1500)
        } catch (e: Exception) {
            toast(tr(appLang, "Не удалось открыть настройки уведомлений", "Could not open notification settings"))
        }
    }

    fun testNotifyToPc() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).sendNotification("Andrew's Bridge", tr(appLang, "Тест", "Test"), tr(appLang, "Это уведомление с телефона на ПК", "This is a notification from the phone to the PC"))
                withContext(Dispatchers.Main) { toast(tr(appLang, "Отправлено на ПК", "Sent to PC")) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun testNotifyToPhone() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).pushNotification(tr(appLang, "Тест с ПК", "Test from PC"), tr(appLang, "Это сообщение пришло с ПК через очередь уведомлений", "This message came from the PC through the notification queue"))
                withContext(Dispatchers.Main) { toast(tr(appLang, "Отправлено в очередь ПК, жди уведомления", "Sent to the PC queue, wait for the notification")) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun refreshClipboardPreviews() {
        phoneClipboardPreview = readPhoneClipboard(context).orEmpty().take(100)
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val remote = PcClient(conn.baseUrl, conn.authHash).getClipboard()
                withContext(Dispatchers.Main) {
                    pcClipboardPreview = remote.text.take(100)
                }
            } catch (e: Exception) {
                BridgeLog.w("Clipboard", "refreshClipboardPreviews failed", e)
            }
        }
    }

    fun sendClipboardNow() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            val text = readPhoneClipboard(context)
            if (text.isNullOrBlank()) {
                BridgeLog.w("Clipboard", "sendClipboardNow: phone clipboard is empty or unavailable")
                withContext(Dispatchers.Main) { toast(tr(appLang, "Буфер телефона пустой или недоступен (Android может блокировать чтение вне фокуса)", "Phone clipboard is empty or unavailable (Android may block reading when not focused)")) }
                return@launch
            }
            try {
                val applied = PcClient(conn.baseUrl, conn.authHash).setClipboard(text)
                BridgeLog.i("Clipboard", "sendClipboardNow: sent ${text.length} chars applied=$applied")
                withContext(Dispatchers.Main) {
                    lastClipText = text
                    phoneClipboardPreview = text.take(100)
                    prefs.edit().putString("last_clip_text", text).apply()
                    toast(if (applied) tr(appLang, "Буфер отправлен на ПК", "Clipboard sent to PC") else tr(appLang, "Буфер сохранён на сервере, на ПК не применился", "Clipboard saved on the server, but not applied on the PC"))
                }
            } catch (e: Exception) {
                BridgeLog.w("Clipboard", "sendClipboardNow failed", e)
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun sendPcClipboardToPhone() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                val remote = PcClient(conn.baseUrl, conn.authHash).getClipboard()
                if (remote.text.isBlank()) {
                    withContext(Dispatchers.Main) { toast(tr(appLang, "Буфер ПК пустой", "PC clipboard is empty")) }
                    return@launch
                }
                withContext(Dispatchers.Main) {
                    writePhoneClipboard(context, remote.text)
                    pcClipboardPreview = remote.text.take(100)
                    phoneClipboardPreview = remote.text.take(100)
                    lastClipText = remote.text
                    prefs.edit().putString("last_clip_text", remote.text).apply()
                    toast(tr(appLang, "Буфер ПК скопирован на телефон", "PC clipboard copied to phone"))
                }
            } catch (e: Exception) {
                BridgeLog.w("Clipboard", "sendPcClipboardToPhone failed", e)
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun applyPendingPcClipboard() {
        val text = pendingPcClipboard
        if (text.isBlank()) return
        writePhoneClipboard(context, text)
        phoneClipboardPreview = text.take(100)
        lastClipText = text
        pendingPcClipboard = ""
        prefs.edit().putString("last_clip_text", text).putString("pending_pc_clipboard", "").apply()
        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        nm?.cancel(CLIPBOARD_ASK_NOTIFICATION_ID)
        toast(tr(appLang, "Буфер с ПК применён", "PC clipboard applied"))
    }

    fun dismissPendingPcClipboard() {
        pendingPcClipboard = ""
        prefs.edit().putString("pending_pc_clipboard", "").apply()
        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        nm?.cancel(CLIPBOARD_ASK_NOTIFICATION_ID)
    }

    fun loadApks() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listApks()
                withContext(Dispatchers.Main) {
                    apks = list
                    apkInstalledTick++
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось получить список APK: ${e.message}", "Could not get the APK list: ${e.message}")) }
            }
        }
    }

    fun currentSource(): String = if (filesRoot == "phone") "inbox" else "shared"

    fun loadFiles(source: String, path: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listFiles(source, path)
                withContext(Dispatchers.Main) { files = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось открыть папку: ${e.message}", "Could not open folder: ${e.message}")) }
            }
        }
    }

    fun reloadCurrentFiles() {
        if (filesRoot != null) {
            loadFiles(currentSource(), currentPath)
        }
    }

    // Re-fetch /api/info so folder file counts and other header data on the
    // root cards reflect uploads/deletes/downloads instead of connect-time
    // values. Silent on failure (counts just stay stale).
    fun refreshConnectionInfo() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val info = PcClient(conn.baseUrl, conn.authHash).info()
                withContext(Dispatchers.Main) {
                    if (connection?.baseUrl == conn.baseUrl) {
                        connection = PcConnection(conn.baseUrl, info, conn.authHash)
                    }
                }
            } catch (e: Exception) {
                BridgeLog.w("Files", "info refresh failed", e)
            }
        }
    }

    fun createFolderRemote(nameRaw: String) {
        val conn = connection ?: return
        val name = nameRaw.trim()
        if (name.isBlank()) return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Создаю папку на ПК…", "Creating folder on PC…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).createFolder("inbox", currentPath, name)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Папка создана: $name", "Folder created: $name"))
                    reloadCurrentFiles()
                    refreshConnectionInfo()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка создания папки: ${e.message}", "Folder creation error: ${e.message}"))
                }
            }
        }
    }

    fun openMoveDialog(targets: List<RemoteFile>) {
        if (targets.isEmpty()) return
        moveTargets = targets
        movePickerPath = ""
        moveFolderItems = emptyList()
        showMoveDialog = true
    }

    fun loadMoveFolders(path: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listFiles("inbox", path).filter { it.isDir }
                withContext(Dispatchers.Main) { moveFolderItems = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    moveFolderItems = emptyList()
                    toast(tr(appLang, "Не удалось открыть папку: ${e.message}", "Could not open folder: ${e.message}"))
                }
            }
        }
    }

    fun moveTargetsTo(destDir: String) {
        val conn = connection ?: return
        val targets = moveTargets
        if (targets.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Перемещаю на ПК…", "Moving on PC…")
                progress = -1f
            }
            var ok = 0
            var fail = 0
            var skipped = 0
            for (item in targets) {
                val parent = item.path.substringBeforeLast('/', "")
                if (parent == destDir) {
                    skipped++
                    continue
                }
                try {
                    PcClient(conn.baseUrl, conn.authHash).moveRemote("inbox", item.path, destDir)
                    ok++
                } catch (e: Exception) {
                    fail++
                    BridgeLog.w("Files", "move failed ${item.path} -> $destDir", e)
                }
            }
            withContext(Dispatchers.Main) {
                busyMessage = null
                progress = -1f
                showMoveDialog = false
                if (viewerFile != null && targets.any { it.path == viewerFile?.path }) {
                    viewerFile = null
                }
                selectionMode = false
                selectedPaths = emptySet()
                toast(tr(appLang, "Перемещено: $ok, уже там: $skipped, ошибок: $fail", "Moved: $ok, already there: $skipped, errors: $fail"))
                reloadCurrentFiles()
                refreshConnectionInfo()
            }
        }
    }

    fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun hashForNick(nick: String): String {
        if (nick.isNotBlank()) {
            val byNick = prefs.getString("pc_hash:$nick", "") ?: ""
            if (byNick.isNotBlank()) return byNick
        }
        return prefs.getString("pc_password_hash", "") ?: ""
    }

    fun connectTo(raw: String, authHashOverride: String? = null, expectedNick: String? = null, silent: Boolean = false) {
        val base = normalizeBaseUrl(raw)
        BridgeLog.i("Connect", "connectTo raw=$raw base=$base silent=$silent expectedNick=${expectedNick ?: ""} hasAuthOverride=${!authHashOverride.isNullOrBlank()}")
        if (base.isBlank()) {
            if (!silent) toast(tr(appLang, "Введи адрес ПК", "Enter the PC address"))
            return
        }
        if (!silent) {
            busyMessage = tr(appLang, "Подключаюсь к $base…", "Connecting to $base…")
            progress = -1f
        }
        scope.launch(Dispatchers.IO) {
            // Password candidates: freshly typed one first, then the saved
            // SHA256 for this nick (auto-login), then the legacy single hash.
            val candidates = listOfNotNull(
                authHashOverride?.takeIf { it.isNotBlank() },
                expectedNick?.takeIf { it.isNotBlank() }?.let { hashForNick(it) }?.takeIf { it.isNotBlank() },
                hashForNick(savedNick).takeIf { it.isNotBlank() }
            ).distinct()
            val attempts = if (candidates.isEmpty()) listOf("") else candidates
            var connectedInfo: PcInfo? = null
            var usedHash = ""
            var lastError: Exception? = null
            for (candidate in attempts) {
                try {
                    connectedInfo = PcClient(base, candidate).info()
                    usedHash = candidate
                    break
                } catch (e: Exception) {
                    lastError = e
                    if (!e.message.orEmpty().contains("401")) break
                }
            }
            val info = connectedInfo
            if (info == null) {
                val unauthorized = lastError?.message.orEmpty().contains("401")
                withContext(Dispatchers.Main) {
                    if (!silent) {
                        busyMessage = null
                        toast(
                            if (unauthorized) tr(appLang, "Нужен пароль от ПК. Введи его в поле пароля на экране подключения.", "PC password required. Enter it in the password field on the connect screen.")
                            else tr(appLang, "Нет связи с ПК по адресу $base. Сервер на ПК запущен?", "No connection to the PC at $base. Is the server running on the PC?")
                        )
                    }
                }
                return@launch
            }
            withContext(Dispatchers.Main) {
                val nick = info.nick.ifBlank { info.name }
                connection = PcConnection(base, info, usedHash)
                manualAddress = base.removePrefix("http://")
                savedBase = base
                savedName = info.name
                savedNick = nick
                val editor = prefs.edit()
                    .putString("saved_base", base)
                    .putString("saved_name", info.name)
                    .putString("saved_nick", nick)
                    .putString("saved_address", manualAddress)
                if (usedHash.isNotBlank()) {
                    editor.putString("pc_hash:$nick", usedHash)
                    editor.putString("pc_password_hash", usedHash)
                }
                editor.apply()
                if (backgroundEnabled) {
                    startBridgeService(context)
                }
                busyMessage = null
                progress = 0f
                currentPath = ""
                filesRoot = null
                files = emptyList()
                viewerFile = null
                notes = emptyList()
                notesEditing = false
                selectedNoteId = null
                noteTitle = ""
                noteText = ""
                screen = BridgeScreen.HOME
                if (!silent) toast(tr(appLang, "Подключено: $nick", "Connected: $nick"))
                loadApks()
            }
        }
    }

    fun downloadAndInstall(item: RemoteFile) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю ${item.name}…", "Downloading ${item.name}…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "apks/${item.name}")
                PcClient(conn.baseUrl, conn.authHash).download("apks", item.path, dest) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                        toast(tr(appLang, "Сначала разреши установку приложений от Andrew's Bridge", "First allow app installs from Andrew's Bridge"))
                        try {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        } catch (e: Exception) {
                            toast(tr(appLang, "Открой настройки приложения и разреши установку", "Open the app settings and allow installs"))
                        }
                    } else {
                        openInstaller(context, dest)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun downloadGeneric(item: RemoteFile, source: String = "shared") {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю ${item.name}…", "Downloading ${item.name}…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "downloads/${item.name}")
                PcClient(conn.baseUrl, conn.authHash).download(source, item.path, dest) { p ->
                    handler.post { progress = p }
                }
                val saved = saveToDownloads(context, dest, item.name)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(if (saved) tr(appLang, "Сохранено в Загрузки телефона: ${item.name}", "Saved to phone Downloads: ${item.name}") else tr(appLang, "Файл скачан, но не удалось сохранить в Загрузки", "File downloaded, but could not save to Downloads"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun openViewer(item: RemoteFile) {
        viewerSource = currentSource()
        viewerSourceRect = thumbnailRects[item.path]
        viewerTargetRect = null
        heroBitmap = null
        viewerFile = item
        viewerImage = null
        if (item.isText) {
            editText = ""
        }
    }

    fun closeViewer() {
        if (viewerSourceRect == null || heroBitmap == null) {
            viewerFile = null
            return
        }
        scope.launch {
            viewerZoom.animateTo(0f, tween(240))
            viewerFile = null
        }
    }

    fun saveViewerText() {
        val item = viewerFile ?: return
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Сохраняю текст на ПК…", "Saving text on PC…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).writeText(viewerSource, item.path, editText)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Текст сохранён на ПК", "Text saved on PC"))
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка сохранения: ${e.message}", "Save error: ${e.message}"))
                }
            }
        }
    }

    fun saveViewerFile() {
        val item = viewerFile ?: return
        if (item.isText && viewerSource == "inbox") {
            saveViewerText()
            return
        }
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю ${item.name}…", "Downloading ${item.name}…")
                progress = -1f
            }
            try {
                val saved = if (item.isImage) {
                    val bytes = PcClient(conn.baseUrl, conn.authHash).downloadBytes(viewerSource, item.path)
                    saveBytesToGallery(context, bytes, item.name, mimeFor(item.name))
                } else {
                    val dest = File(context.cacheDir, "viewer/${item.path}")
                    PcClient(conn.baseUrl, conn.authHash).download(viewerSource, item.path, dest) { p ->
                        handler.post { progress = p }
                    }
                    saveFileToGallery(context, dest, item.name, mimeFor(item.name))
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(if (saved) tr(appLang, "Сохранено в галерею телефона", "Saved to phone gallery") else tr(appLang, "Не удалось сохранить", "Could not save"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun openViewerVideo() {
        val item = viewerFile ?: return
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю видео…", "Downloading video…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "viewer/${item.path}")
                PcClient(conn.baseUrl, conn.authHash).download(viewerSource, item.path, dest) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    openFileIntent(context, dest, mimeFor(item.name))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun shareViewerFile() {
        val item = viewerFile ?: return
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Готовлю файл к отправке…", "Preparing file to send…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "viewer/${item.path}")
                PcClient(conn.baseUrl, conn.authHash).download(viewerSource, item.path, dest) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    shareCacheFile(context, dest, mimeFor(item.name))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun deleteRemoteItem(item: RemoteFile) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Удаляю на ПК…", "Deleting on PC…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).deleteRemote("inbox", item.path)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    if (viewerFile?.path == item.path) {
                        viewerFile = null
                    }
                    toast(tr(appLang, "Удалено: ${item.name}", "Deleted: ${item.name}"))
                    refreshConnectionInfo()
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка удаления: ${e.message}", "Delete error: ${e.message}"))
                }
            }
        }
    }

    fun toggleSelection(item: RemoteFile) {
        selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
    }

    fun exitSelection() {
        selectionMode = false
        selectedPaths = emptySet()
    }

    fun selectedItems(): List<RemoteFile> = files.filter { it.path in selectedPaths }

    fun deleteSelectedRemote() {
        val conn = connection ?: return
        val targets = selectedItems()
        if (targets.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Удаляю выбранное: ${targets.size}…", "Deleting selected: ${targets.size}…")
                progress = -1f
            }
            var ok = 0
            var fail = 0
            for (item in targets) {
                try {
                    PcClient(conn.baseUrl, conn.authHash).deleteRemote("inbox", item.path)
                    ok++
                } catch (e: Exception) {
                    fail++
                    BridgeLog.w("Files", "batch delete failed ${item.path}", e)
                }
            }
            withContext(Dispatchers.Main) {
                busyMessage = null
                progress = -1f
                exitSelection()
                refreshConnectionInfo()
                toast(
                    if (fail == 0) {
                        tr(appLang, "Удалено файлов: $ok", "Deleted files: $ok")
                    } else {
                        tr(appLang, "Удалено: $ok, ошибок: $fail", "Deleted: $ok, errors: $fail")
                    }
                )
                reloadCurrentFiles()
            }
        }
    }

    fun downloadSelectedRemote() {
        val conn = connection ?: return
        val targets = selectedItems().filter { !it.isDir }
        if (targets.isEmpty()) {
            toast(tr(appLang, "Нет файлов для скачивания (папки пропускаются)", "No files to download (folders are skipped)"))
            return
        }
        TransferManager.enqueueDownloads(context, targets, currentSource(), conn.baseUrl, conn.authHash)
        exitSelection()
        toast(tr(appLang, "Скачивание в фоновую очередь: ${targets.size} файл(ов)", "Downloads queued in background: ${targets.size} file(s)"))
    }

    fun renameRemoteItem(item: RemoteFile, newName: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Переименовываю на ПК…", "Renaming on PC…")
                progress = -1f
            }
            try {
                val newPath = PcClient(conn.baseUrl, conn.authHash).renameRemote("inbox", item.path, newName)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    if (viewerFile?.path == item.path) {
                        viewerFile = viewerFile?.copy(name = newName, path = newPath)
                    }
                    toast(tr(appLang, "Переименовано в $newName", "Renamed to $newName"))
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка переименования: ${e.message}", "Rename error: ${e.message}"))
                }
            }
        }
    }

    fun loadMediaState() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val state = PcClient(conn.baseUrl, conn.authHash).mediaState()
                withContext(Dispatchers.Main) {
                    // Some players drop length/position right after a seek until
                    // the next play/pause event; keep the last known length for
                    // the same track so the seek slider does not disappear.
                    val mergedPlayers = state.players.map { pl ->
                        val prev = mediaState.players.firstOrNull { it.id == pl.id }
                        if (pl.lengthUs == 0L && prev != null && prev.lengthUs > 0L && prev.title == pl.title) {
                            pl.copy(lengthUs = prev.lengthUs)
                        } else {
                            pl
                        }
                    }
                    mediaState = state.copy(players = mergedPlayers)
                    mediaStateAtMs = System.currentTimeMillis()
                }
            } catch (e: Exception) {
                // keep the last known state; next poll retries
            }
        }
    }

    fun setVolumeNow(value: Float, notify: Boolean = true) {
        val conn = connection ?: return
        // Single-thread dispatcher: live drag sends stay FIFO-ordered.
        scope.launch(volumeDispatcher) {
            try {
                PcClient(conn.baseUrl, conn.authHash).setVolume(value)
                withContext(Dispatchers.Main) {
                    mediaState = mediaState.copy(volume = value, muted = false)
                }
            } catch (e: Exception) {
                if (notify) {
                    withContext(Dispatchers.Main) { toast(tr(appLang, "Громкость не применилась: ${e.message}", "Volume did not apply: ${e.message}")) }
                }
            }
        }
    }

    fun seekNow(seconds: Float) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).mediaSeek(seconds.toDouble())
                withContext(Dispatchers.Main) { loadMediaState() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Перемотка не применилась: ${e.message}", "Seek did not apply: ${e.message}")) }
            }
        }
    }

    fun setMutedNow(muted: Boolean) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).setMuted(muted)
                withContext(Dispatchers.Main) {
                    mediaState = mediaState.copy(muted = muted)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Мьют не применился: ${e.message}", "Mute did not apply: ${e.message}")) }
            }
        }
    }

    fun loadMonitor() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val data = PcClient(conn.baseUrl, conn.authHash).monitor()
                withContext(Dispatchers.Main) {
                    monitorData = data
                    cpuHistory.add(data.cpuPercent)
                    while (cpuHistory.size > 90) cpuHistory.removeAt(0)
                    memHistory.add(data.memPercent)
                    while (memHistory.size > 90) memHistory.removeAt(0)
                }
            } catch (e: Exception) {
                // keep last snapshot; next poll retries
            }
        }
    }

    fun loadTerminalSessions() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listTerminalSessions()
                withContext(Dispatchers.Main) {
                    terminalSessions = list
                    if (selectedTerminalId == null) {
                        val firstAlive = list.firstOrNull { it.alive } ?: list.firstOrNull()
                        if (firstAlive != null) {
                            selectedTerminalId = firstAlive.id
                            terminalOutput = ""
                            terminalCursor = 0L
                            terminalEndNotified = false
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Сессии терминала не загрузились: ${e.message}", "Terminal sessions failed to load: ${e.message}")) }
            }
        }
    }

    suspend fun pollTerminalOutputOnce(waitSec: Int) {
        val conn = connection ?: return
        val sessionId = selectedTerminalId ?: return
        try {
            val out = withContext(Dispatchers.IO) {
                PcClient(conn.baseUrl, conn.authHash).terminalOutput(sessionId, terminalCursor, waitSec)
            }
            withContext(Dispatchers.Main) {
                if (selectedTerminalId != sessionId) return@withContext
                terminalOutput = if (out.reset) {
                    out.text
                } else {
                    (terminalOutput + out.text).takeLast(120000)
                }
                terminalCursor = out.cursor
                if (!out.alive && !terminalEndNotified) {
                    terminalEndNotified = true
                    toast(tr(appLang, "Терминальная сессия завершена", "Terminal session ended"))
                    loadTerminalSessions()
                }
            }
        } catch (e: Exception) {
            // transient; next poll retries, 404 means the session is gone
            if (e.message?.contains("404") == true) {
                withContext(Dispatchers.Main) {
                    if (selectedTerminalId == sessionId && !terminalEndNotified) {
                        terminalEndNotified = true
                        toast(tr(appLang, "Терминальная сессия завершена", "Terminal session ended"))
                        loadTerminalSessions()
                    }
                }
            }
        }
    }

    fun pollTerminalOutput() {
        scope.launch { pollTerminalOutputOnce(0) }
    }

    fun createTerminalSession() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Создаю терминал на ПК…", "Creating terminal on PC…")
                progress = -1f
            }
            try {
                val session = PcClient(conn.baseUrl, conn.authHash).createTerminalSession()
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedTerminalId = session.id
                    terminalOutput = ""
                    terminalCursor = 0L
                    terminalEndNotified = false
                    loadTerminalSessions()
                    pollTerminalOutput()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Не удалось создать терминал: ${e.message}", "Could not create terminal: ${e.message}"))
                }
            }
        }
    }

    fun selectTerminalSession(sessionId: String) {
        if (sessionId == selectedTerminalId) return
        selectedTerminalId = sessionId
        terminalOutput = ""
        terminalCursor = 0L
        terminalEndNotified = false
        pollTerminalOutput()
    }

    fun closeSelectedTerminal() {
        val conn = connection ?: return
        val sessionId = selectedTerminalId ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).closeTerminalSession(sessionId)
                withContext(Dispatchers.Main) {
                    if (selectedTerminalId == sessionId) {
                        selectedTerminalId = null
                        terminalOutput = ""
                        terminalCursor = 0L
                    }
                    loadTerminalSessions()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось закрыть терминал: ${e.message}", "Could not close terminal: ${e.message}")) }
            }
        }
    }

    fun sendTerminalData(data: String) {
        val conn = connection ?: return
        val sessionId = selectedTerminalId ?: return
        if (data.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).terminalInput(sessionId, data)
                withContext(Dispatchers.Main) { pollTerminalOutput() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Команда не ушла в терминал: ${e.message}", "Command did not reach the terminal: ${e.message}")) }
            }
        }
    }

    fun flushGamepadSnapshot() {
        // Single-thread dispatcher + latest-only pending snapshot: drag sends
        // can neither arrive out of order nor pile up stale states.
        scope.launch(gamepadDispatcher) {
            val snap = pendingGamepadSnapshot.getAndSet(null) ?: return@launch
            try {
                PcClient(snap.baseUrl, snap.authHash).gamepadState(snap.axes, snap.buttons)
            } catch (e: Exception) {
                // silent on purpose: drag sends would spam toasts
            }
        }
    }

    fun sendGamepadState(force: Boolean = false) {
        val conn = connection ?: return
        val nowMs = System.currentTimeMillis()
        // Read layout from state vars at call time: gesture lambdas captured
        // in pointerInput blocks can outlive the composition that made them.
        val layoutNow = (builtinLayouts + customGamepadLayouts)
            .firstOrNull { it.id == gamepadPresetId } ?: builtinLayouts.first()
        val layoutForButtons = if (gamepadEditing) draftGamepadLayout ?: layoutNow else layoutNow
        val dpadToStick = layoutForButtons.dpadAsStick
        // Physical presses -> logical gamepad actions through the preset's
        // button map. Many-to-one is allowed; NONE drops the press.
        val physicalPressed = mapOf(
            "A" to gpA, "B" to gpB, "X" to gpX, "Y" to gpY,
            "LB" to gpLB, "RB" to gpRB, "LT" to gpLT, "RT" to gpRT,
            "BACK" to gpBack, "START" to gpStart, "L3" to gpL3, "R3" to gpR3,
            "UP" to gpDup, "DOWN" to gpDdown, "LEFT" to gpDleft, "RIGHT" to gpDright
        )
        val logicalPressed = mutableMapOf<String, Boolean>()
        for ((physical, pressed) in physicalPressed) {
            if (!pressed) continue
            val target = layoutForButtons.targetFor(physical)
            if (target != "NONE") logicalPressed[target] = true
        }
        fun logical(name: String): Boolean = logicalPressed[name] == true
        val axes = mapOf(
            "lx" to (gpLX + if (dpadToStick) (if (gpDright) 1f else 0f) - (if (gpDleft) 1f else 0f) else 0f).coerceIn(-1f, 1f),
            "ly" to (gpLY + if (dpadToStick) (if (gpDdown) 1f else 0f) - (if (gpDup) 1f else 0f) else 0f).coerceIn(-1f, 1f),
            "rx" to gpRX.coerceIn(-1f, 1f),
            "ry" to gpRY.coerceIn(-1f, 1f),
            "lt" to if (logical("LT")) 1f else 0f,
            "rt" to if (logical("RT")) 1f else 0f
        )
        val buttons = mapOf(
            "a" to logical("A"), "b" to logical("B"), "x" to logical("X"), "y" to logical("Y"),
            "lb" to logical("LB"), "rb" to logical("RB"), "lt" to logical("LT"), "rt" to logical("RT"),
            "back" to logical("BACK"), "start" to logical("START"), "guide" to logical("GUIDE"),
            "l3" to logical("L3"), "r3" to logical("R3"),
            "dup" to logical("UP"), "ddown" to logical("DOWN"),
            "dleft" to logical("LEFT"), "dright" to logical("RIGHT")
        )
        pendingGamepadSnapshot.set(GamepadSnapshot(conn.baseUrl, axes, buttons, conn.authHash))
        val minIntervalMs = 33L
        if (force || nowMs - lastGamepadSendAt >= minIntervalMs) {
            lastGamepadSendAt = nowMs
            flushGamepadSnapshot()
        } else if (!gamepadFlushScheduled) {
            // Trailing send: the last throttled update must still reach the PC,
            // otherwise a held stick stays at the previous position.
            gamepadFlushScheduled = true
            handler.postDelayed({
                gamepadFlushScheduled = false
                lastGamepadSendAt = System.currentTimeMillis()
                flushGamepadSnapshot()
            }, (minIntervalMs - (nowMs - lastGamepadSendAt)).coerceAtLeast(0L))
        }
    }

    fun setPadButton(label: String, pressed: Boolean) {
        when (label) {
            "A" -> gpA = pressed
            "B" -> gpB = pressed
            "X" -> gpX = pressed
            "Y" -> gpY = pressed
            "LB" -> gpLB = pressed
            "RB" -> gpRB = pressed
            "LT" -> gpLT = pressed
            "RT" -> gpRT = pressed
            "BACK" -> gpBack = pressed
            "START" -> gpStart = pressed
            "L3" -> gpL3 = pressed
            "R3" -> gpR3 = pressed
            "UP" -> gpDup = pressed
            "DOWN" -> gpDdown = pressed
            "LEFT" -> gpDleft = pressed
            "RIGHT" -> gpDright = pressed
        }
        sendGamepadState(force = true)
    }

    fun padButtonState(label: String): Boolean = when (label) {
        "A" -> gpA
        "B" -> gpB
        "X" -> gpX
        "Y" -> gpY
        "LB" -> gpLB
        "RB" -> gpRB
        "LT" -> gpLT
        "RT" -> gpRT
        "BACK" -> gpBack
        "START" -> gpStart
        "L3" -> gpL3
        "R3" -> gpR3
        "UP" -> gpDup
        "DOWN" -> gpDdown
        "LEFT" -> gpDleft
        "RIGHT" -> gpDright
        else -> false
    }

    fun buttonDisplayLabel(physical: String): String {
        val target = activeGamepadLayout.targetFor(physical)
        return if (target == "NONE") "—" else target
    }

    fun persistCustomGamepadLayouts(list: List<GamepadLayout>) {
        customGamepadLayouts = list
        prefs.edit().putString("gamepad_custom_presets_v1", gamepadLayoutsToJson(list)).apply()
    }

    fun selectGamepadLayout(id: String) {
        gamepadPresetId = id
        prefs.edit().putString("gamepad_preset_id", id).apply()
    }

    fun resetGamepadState() {
        gpLX = 0f; gpLY = 0f; gpRX = 0f; gpRY = 0f
        gpDup = false; gpDdown = false; gpDleft = false; gpDright = false
        gpA = false; gpB = false; gpX = false; gpY = false
        gpLB = false; gpRB = false; gpLT = false; gpRT = false
        gpBack = false; gpStart = false; gpL3 = false; gpR3 = false
        sendGamepadState(force = true)
    }

    fun startGamepadEdit() {
        resetGamepadState()
        val current = selectedGamepadLayout
        draftSourceCustomId = current.id.takeIf { current.custom }
        draftGamepadLayout = current
        presetNameDraft = if (current.custom) current.name else tr(appLang, "Мой пресет", "My preset")
        gamepadPanelCollapsed = false
        gamepadEditing = true
    }

    fun cancelGamepadEdit() {
        gamepadEditing = false
        draftGamepadLayout = null
        draftSourceCustomId = null
        showButtonMapDialog = false
        resetGamepadState()
    }

    fun saveDraftGamepadLayout() {
        val draft = draftGamepadLayout ?: return
        val name = presetNameDraft.trim().ifBlank { tr(appLang, "Мой пресет", "My preset") }
        val sourceId = draftSourceCustomId
        val saved = if (sourceId != null) {
            draft.copy(id = sourceId, name = name, custom = true)
        } else {
            draft.copy(id = "custom-" + System.currentTimeMillis(), name = name, custom = true)
        }
        val updated = if (sourceId != null) {
            customGamepadLayouts.map { if (it.id == sourceId) saved else it }
        } else {
            customGamepadLayouts + saved
        }
        persistCustomGamepadLayouts(updated)
        selectGamepadLayout(saved.id)
        gamepadEditing = false
        draftGamepadLayout = null
        draftSourceCustomId = null
        showSavePresetDialog = false
        resetGamepadState()
        toast(tr(appLang, "Пресет «$name» сохранён", "Preset '$name' saved"))
    }

    fun vibrateForRumble(event: RumbleEvent) {
        val vib = vibrator ?: return
        try {
            val nowMs = System.currentTimeMillis()
            val iter = activeRumbles.entries.iterator()
            while (iter.hasNext()) {
                if (iter.next().value.expiresAtMs <= nowMs) iter.remove()
            }
            if (event.action == "stop") {
                activeRumbles.remove(event.effectId)
            } else {
                val expiresAtMs = if (event.durationMs <= 0) Long.MAX_VALUE
                else nowMs + event.durationMs.coerceAtMost(5000).toLong() + event.delayMs.coerceAtMost(5000)
                activeRumbles[event.effectId] = ActiveRumble(event, expiresAtMs)
            }
            if (activeRumbles.isEmpty()) {
                vib.cancel()
                lastRumbleSignature = null
                lastRumbleUntilMs = 0L
                lastRumbleLevel = 0f
                return
            }
            var combinedStrong = 0
            var combinedWeak = 0
            var latestExpiryMs = 0L
            var primary: RumbleEvent? = null
            var primaryScore = -1f
            for (active in activeRumbles.values) {
                combinedStrong = maxOf(combinedStrong, active.event.strong)
                combinedWeak = maxOf(combinedWeak, active.event.weak)
                latestExpiryMs = maxOf(latestExpiryMs, active.expiresAtMs)
                val score = rumblePrimaryScore(active.event)
                if (score > primaryScore) {
                    primaryScore = score
                    primary = active.event
                }
            }
            val remainingMs = if (latestExpiryMs == Long.MAX_VALUE) 0L
            else (latestExpiryMs - nowMs).coerceAtLeast(1L)
            val newUntilMs = if (remainingMs <= 0L) Long.MAX_VALUE else nowMs + remainingMs
            val baseLevel = primaryScore.coerceIn(0f, 1f)
            val signature = listOf(
                primary?.effectId, primary?.effectType, combinedStrong / 2048, combinedWeak / 2048,
                primary?.waveform, primary?.periodMs, primary?.magnitude, primary?.offset,
                primary?.level, primary?.startLevel, primary?.endLevel,
                primary?.attackMs, primary?.fadeMs
            ).joinToString(",")
            val stillPlaying = nowMs < lastRumbleUntilMs - 25L
            val sameSignature = signature == lastRumbleSignature
            if (sameSignature && stillPlaying && newUntilMs <= lastRumbleUntilMs + 40L) {
                // Same effect retriggered by the game while our waveform is
                // still running: restarting it would chop the sustain into
                // pulses, so just keep it playing.
                return
            }
            val useAttackRamp = !(sameSignature && stillPlaying)
            val fromFactor = if (stillPlaying && baseLevel > 0f) {
                (lastRumbleLevel / baseLevel).coerceIn(0f, 1f)
            } else {
                0f
            }
            val effect = buildRumbleEffect(
                primary = primary,
                combinedStrong = combinedStrong,
                combinedWeak = combinedWeak,
                durationMs = remainingMs,
                hasAmplitudeControl = vib.hasAmplitudeControl(),
                fromFactor = fromFactor,
                useAttackRamp = useAttackRamp
            )
            if (effect == null) {
                vib.cancel()
                lastRumbleSignature = null
                lastRumbleUntilMs = 0L
                lastRumbleLevel = 0f
                return
            }
            vib.vibrate(effect)
            lastRumbleSignature = signature
            lastRumbleUntilMs = newUntilMs
            lastRumbleLevel = baseLevel
        } catch (e: Exception) {
            // haptics are best-effort
        }
    }

    fun loadApps() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listApps()
                withContext(Dispatchers.Main) { appsList = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось получить список программ: ${e.message}", "Could not get the apps list: ${e.message}")) }
            }
        }
    }

    fun mediaAction(action: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val result = PcClient(conn.baseUrl, conn.authHash).mediaControl(action)
                withContext(Dispatchers.Main) {
                    loadMediaState()
                    if (result.optBoolean("ok", false)) {
                        toast(tr(appLang, "Готово", "Done"))
                    } else {
                        toast(tr(appLang, "Медиа не применилось: ${result.optString("error", "нет плеера на ПК")}", "Media did not apply: ${result.optString("error", "no player on PC")}"))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка медиа: ${e.message}", "Media error: ${e.message}")) }
            }
        }
    }

    fun launchApp(app: RemoteApp) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val ok = PcClient(conn.baseUrl, conn.authHash).launchApp(app.id)
                withContext(Dispatchers.Main) {
                    toast(if (ok) tr(appLang, "Запускаю: ${app.name}", "Launching: ${app.name}") else tr(appLang, "Не удалось запустить ${app.name}", "Could not launch ${app.name}"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка запуска: ${e.message}", "Launch error: ${e.message}")) }
            }
        }
    }

    fun powerAction(action: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).powerControl(action)
                withContext(Dispatchers.Main) {
                    toast(
                        when (action) {
                            "shutdown" -> tr(appLang, "Команда отправлена: ПК выключается…", "Command sent: PC is shutting down…")
                            "reboot" -> tr(appLang, "Команда отправлена: ПК перезагружается…", "Command sent: PC is rebooting…")
                            else -> tr(appLang, "Команда отправлена: ПК уходит в сон", "Command sent: PC is going to sleep")
                        }
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка питания: ${e.message}", "Power error: ${e.message}")) }
            }
        }
    }

    fun runExecCommand(command: String) {
        val conn = connection ?: return
        val cmd = command.trim()
        if (cmd.isBlank()) return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Выполняю команду на ПК…", "Running command on PC…")
                progress = -1f
            }
            try {
                val result = PcClient(conn.baseUrl, conn.authHash).execCommand(cmd)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    execOutput = tr(appLang, "Код ${result.code}\n${result.output.ifBlank { "(пустой вывод)" }}", "Code ${result.code}\n${result.output.ifBlank { "(no output)" }}")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    execOutput = tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")
                }
            }
        }
    }

    fun loadNotes() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listNotes()
                withContext(Dispatchers.Main) { notes = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось получить заметки: ${e.message}", "Could not get notes: ${e.message}")) }
            }
        }
    }

    fun parseNoteTags(): List<String> = noteTagsText
        .split(",")
        .map { it.trim().take(40) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(10)

    fun noteIsDirty(): Boolean {
        val selected = notes.firstOrNull { it.id == selectedNoteId }
        return if (selected != null) {
            noteTitle != selected.title || noteText != selected.text ||
                notePinned != selected.pinned || noteArchived != selected.archived ||
                parseNoteTags() != selected.tags
        } else {
            noteTitle.isNotBlank() || noteText.isNotBlank() ||
                notePinned || noteArchived || parseNoteTags().isNotEmpty()
        }
    }

    fun openNoteEditor(note: BridgeNote) {
        selectedNoteId = note.id
        noteTitle = note.title
        noteText = note.text
        notePinned = note.pinned
        noteArchived = note.archived
        noteTagsText = note.tags.joinToString(", ")
        notesEditing = true
    }

    fun startNewNote() {
        selectedNoteId = null
        noteTitle = ""
        noteText = ""
        notePinned = false
        noteArchived = false
        noteTagsText = ""
        notesEditing = true
    }

    fun requestExitNoteEditor() {
        if (noteIsDirty()) {
            noteDiscardConfirm = true
        } else {
            notesEditing = false
        }
    }

    fun saveCurrentNote() {
        val conn = connection ?: return
        val title = noteTitle.trim().ifBlank {
            noteText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        }
        if (title.isBlank() && noteText.isBlank()) {
            toast(tr(appLang, "Заметка пустая — писать нечего", "The note is empty — nothing to write"))
            return
        }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Сохраняю заметку…", "Saving note…")
                progress = -1f
            }
            try {
                val saved = PcClient(conn.baseUrl, conn.authHash).saveNote(
                    selectedNoteId, title, noteText,
                    pinned = notePinned, archived = noteArchived, tags = parseNoteTags()
                )
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedNoteId = saved.id
                    noteTitle = saved.title
                    noteText = saved.text
                    notePinned = saved.pinned
                    noteArchived = saved.archived
                    noteTagsText = saved.tags.joinToString(", ")
                    notesEditing = false
                    toast(tr(appLang, "Сохранено — на ПК открывается по адресу ${conn.baseUrl}/notes", "Saved — open it on the PC at ${conn.baseUrl}/notes"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка сохранения заметки: ${e.message}", "Note save error: ${e.message}"))
                }
            }
        }
    }

    fun deleteCurrentNote() {
        val conn = connection ?: return
        val id = selectedNoteId
        noteDeleteConfirm = false
        if (id == null) {
            selectedNoteId = null
            noteTitle = ""
            noteText = ""
            notePinned = false
            noteArchived = false
            noteTagsText = ""
            notesEditing = false
            return
        }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Удаляю заметку…", "Deleting note…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).deleteNote(id)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedNoteId = null
                    noteTitle = ""
                    noteText = ""
                    notesEditing = false
                    toast(tr(appLang, "Заметка удалена", "Note deleted"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка удаления заметки: ${e.message}", "Note delete error: ${e.message}"))
                }
            }
        }
    }

    fun duplicateCurrentNote() {
        val conn = connection ?: return
        val id = selectedNoteId ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Дублирую заметку…", "Duplicating note…")
                progress = -1f
            }
            try {
                val copied = PcClient(conn.baseUrl, conn.authHash).duplicateNote(id)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedNoteId = copied.id
                    noteTitle = copied.title
                    noteText = copied.text
                    notePinned = copied.pinned
                    noteArchived = copied.archived
                    noteTagsText = copied.tags.joinToString(", ")
                    notesEditing = false
                    toast(tr(appLang, "Копия создана", "Copy created"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Не удалось дублировать: ${e.message}", "Could not duplicate: ${e.message}"))
                }
            }
        }
    }

    fun uploadAttachmentFile(file: File, fileName: String, contentType: String) {
        val conn = connection ?: return
        val noteId = selectedNoteId
        if (noteId == null) {
            toast(tr(appLang, "Сначала сохрани заметку — потом прикрепляй файлы", "Save the note first — then attach files"))
            return
        }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Загружаю вложение…", "Uploading attachment…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).uploadNoteAttachment(noteId, file, fileName, contentType)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Вложение добавлено", "Attachment added"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Не удалось прикрепить: ${e.message}", "Could not attach: ${e.message}"))
                }
            }
        }
    }

    fun deleteAttachment(att: NoteAttachment) {
        val conn = connection ?: return
        val noteId = selectedNoteId ?: return
        noteAttachmentDeleteTarget = null
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).deleteNoteAttachment(noteId, att.id)
                withContext(Dispatchers.Main) {
                    toast(tr(appLang, "Вложение удалено", "Attachment deleted"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось удалить вложение: ${e.message}", "Could not delete attachment: ${e.message}")) }
            }
        }
    }

    fun openAttachmentForView(noteId: String, att: NoteAttachment) {
        viewingNoteId = noteId
        viewingAttachment = att
        viewingBitmap = null
    }

    fun openAttachmentFile(noteId: String, att: NoteAttachment) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val bytes = PcClient(conn.baseUrl, conn.authHash).noteAttachmentBytes(noteId, att.id)
                val dir = File(context.cacheDir, "attachments").apply { mkdirs() }
                val safeName = att.name.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "file.bin" }
                val dest = File(dir, "${att.id}_$safeName")
                dest.writeBytes(bytes)
                withContext(Dispatchers.Main) {
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, att.contentType.ifBlank { "application/octet-stream" })
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        toast(tr(appLang, "Нет приложения для открытия файла: ${e.message}", "No app to open the file: ${e.message}"))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось скачать вложение: ${e.message}", "Could not download attachment: ${e.message}")) }
            }
        }
    }

    fun checkConnection() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val info = PcClient(conn.baseUrl, conn.authHash).info()
                withContext(Dispatchers.Main) {
                    connection = PcConnection(conn.baseUrl, info)
                    toast(tr(appLang, "ПК онлайн: ${info.name}", "PC online: ${info.name}"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "ПК не отвечает", "PC is not responding")) }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                try {
                    val copiedFiles = mutableListOf<File>()
                    val copiedNames = mutableListOf<String>()
                    for (uri in uris) {
                        var name = "file.bin"
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                            }
                        }
                        val safe = name.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "file.bin" }
                        val dir = File(context.cacheDir, "uploads").apply { mkdirs() }
                        val dest = File(dir, "${System.currentTimeMillis()}_$safe")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { input.copyTo(it) }
                        } ?: throw IllegalStateException(deviceTr("пустой файл", "empty file"))
                        copiedFiles += dest
                        copiedNames += name
                    }
                    val conn = connection
                    withContext(Dispatchers.Main) {
                        if (conn != null && copiedFiles.isNotEmpty()) {
                            TransferManager.enqueueUploads(
                                context, copiedFiles, copiedNames,
                                if (filesRoot == "phone") currentPath else "",
                                conn.baseUrl, conn.authHash
                            )
                            toast(tr(appLang, "В фоновую очередь загрузки: ${copiedFiles.size} файл(ов)", "Queued for background upload: ${copiedFiles.size} file(s)"))
                        } else {
                            copiedFiles.forEach { runCatching { it.delete() } }
                            toast(tr(appLang, "Сначала подключись к ПК", "Connect to the PC first"))
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { toast(deviceTr("Не удалось открыть файл: ${e.message}", "Could not open file: ${e.message}")) }
                }
            }
        }
    }

    fun clearBackground() {
        scope.launch(Dispatchers.IO) {
            bgFile.delete()
            withContext(Dispatchers.Main) {
                hasBackground = false
                backgroundVersion++
            }
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    bgFile.parentFile?.mkdirs()
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        bgFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException(deviceTr("пустая картинка", "empty image"))
                    withContext(Dispatchers.Main) {
                        hasBackground = true
                        backgroundVersion++
                        toast(tr(appLang, "Фон установлен", "Background set"))
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось поставить фон: ${e.message}", "Could not set background: ${e.message}")) }
                }
            }
        }
    }

    fun copyAttachmentUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            try {
                var name = "file.bin"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx) ?: name
                    }
                }
                val dir = File(context.cacheDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "${System.currentTimeMillis()}_att.bin")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException(deviceTr("пустой файл", "empty file"))
                val type = context.contentResolver.getType(uri)
                    ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase(Locale.ROOT))
                    ?: "application/octet-stream"
                withContext(Dispatchers.Main) {
                    uploadAttachmentFile(dest, name, type)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось прикрепить файл: ${e.message}", "Could not attach file: ${e.message}")) }
            }
        }
    }

    val notePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) copyAttachmentUri(uri)
    }

    val noteFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) copyAttachmentUri(uri)
    }

    LaunchedEffect(viewerFile?.path, viewerSource) {
        val item = viewerFile ?: return@LaunchedEffect
        val conn = connection ?: return@LaunchedEffect
        if (item.isImage || item.isVideo) {
            try {
                heroBitmap = withContext(Dispatchers.IO) {
                    decodeSampledBytes(PcClient(conn.baseUrl, conn.authHash).thumbnailBytes(viewerSource, item.path), 720)
                }
            } catch (e: Exception) {
                heroBitmap = null
            }
            if (heroBitmap == null || viewerSourceRect == null) {
                viewerZoom.snapTo(1f)
            } else {
                viewerZoom.snapTo(0f)
                viewerZoom.animateTo(1f, tween(380))
            }
            if (item.isImage) {
                try {
                    viewerImage = withContext(Dispatchers.IO) {
                        decodeSampledBytes(PcClient(conn.baseUrl, conn.authHash).downloadBytes(viewerSource, item.path), 2048)
                    }
                } catch (e: Exception) {
                    viewerImage = null
                }
            }
        } else if (item.isText) {
            // Header/footer rows are alpha-gated on viewerZoom>0.92 (hero
            // transition for media); non-media files must snap it to 1 or
            // the whole viewer chrome stays invisible.
            viewerZoom.snapTo(1f)
            try {
                val bytes = withContext(Dispatchers.IO) {
                    PcClient(conn.baseUrl, conn.authHash).downloadBytes(viewerSource, item.path)
                }
                editText = bytes.decodeToString()
            } catch (e: Exception) {
                editText = ""
            }
        } else {
            viewerZoom.snapTo(1f)
        }
    }

    // Selection is per-folder: changing root/path drops it.
    LaunchedEffect(filesRoot, currentPath) {
        exitSelection()
    }

    LaunchedEffect(showMoveDialog, movePickerPath) {
        if (showMoveDialog) {
            loadMoveFolders(movePickerPath)
        }
    }

    // Refresh the listing and folder counts when background uploads finish
    // while Files is open.
    LaunchedEffect(TransferManager.tasks.map { it.status }) {
        if (screen == BridgeScreen.FILES && filesRoot == "phone" &&
            TransferManager.tasks.any { it.status == TransferStatus.DONE }
        ) {
            reloadCurrentFiles()
            refreshConnectionInfo()
        }
    }

    // Entering Files (or returning to the root folder cards) re-fetches the
    // listing and /api/info, so the counts on the root cards are never the
    // connect-time snapshot again.
    LaunchedEffect(screen, filesRoot) {
        if (screen == BridgeScreen.FILES) {
            refreshConnectionInfo()
            if (filesRoot != null && viewerFile == null) {
                reloadCurrentFiles()
            }
        }
    }

    LaunchedEffect(screen, connection?.baseUrl) {
        if (screen == BridgeScreen.NOTES) {
            loadNotes()
        }
    }

    LaunchedEffect(screen) {
        if (screen == BridgeScreen.CONTROL) {
            while (true) {
                mediaNowMs = System.currentTimeMillis()
                delay(50)
            }
        }
    }

    LaunchedEffect(screen, connection?.baseUrl, mediaPollSec, monitorPollSec) {
        if (screen == BridgeScreen.CONTROL) {
            loadMediaState()
            while (true) {
                delay((mediaPollSec * 1000).toLong().coerceAtLeast(100L))
                loadMediaState()
            }
        }
        if (screen == BridgeScreen.MONITOR) {
            loadMonitor()
            while (true) {
                delay((monitorPollSec * 1000).toLong().coerceAtLeast(100L))
                loadMonitor()
            }
        }
    }

    LaunchedEffect(screen, connection?.baseUrl, selectedTerminalId, terminalPollSec) {
        if (screen == BridgeScreen.TERMINAL) {
            loadTerminalSessions()
            while (true) {
                if (selectedTerminalId != null) {
                    pollTerminalOutputOnce(waitSec = terminalPollSec.toInt().coerceIn(1, 20))
                } else {
                    delay(200)
                }
            }
        }
    }

    DisposableEffect(gamepadFullscreen) {
        val enteredFullscreen = gamepadFullscreen
        val activity = context as? Activity
        val controller = activity?.let { WindowInsetsControllerCompat(it.window, it.window.decorView) }
        if (gamepadFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (enteredFullscreen) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller?.show(WindowInsetsCompat.Type.systemBars())
                activeRumbles.clear()
                lastRumbleSignature = null
                lastRumbleUntilMs = 0L
                lastRumbleLevel = 0f
                try {
                    vibrator?.cancel()
                } catch (e: Exception) {
                    // best effort; a missing VIBRATE permission must never crash disposal
                }
                resetGamepadState()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (backgroundEnabled) {
            startBridgeService(context)
            val base = prefs.getString("saved_base", "") ?: ""
            if (base.isNotBlank() && connection == null && isPcAutoconnectEnabled(prefs, savedNick.ifBlank { savedName }, base)) {
                connectTo(base, expectedNick = savedNick.ifBlank { null }, silent = true)
            }
        }
    }

    LaunchedEffect(connection?.baseUrl, notifFromPc, clipboardEnabled, backgroundEnabled, foregroundPollSec) {
        val conn = connection ?: return@LaunchedEffect
        if (backgroundEnabled) return@LaunchedEffect
        while (true) {
            try {
                withContext(Dispatchers.IO) {
                    val client = PcClient(conn.baseUrl, conn.authHash)
                    // If clipboard sync is on, use clipboard long-poll as the loop tick and poll outbox without wait.
                    // If only notifications are on, long-poll outbox. This avoids two sequential 25s waits.
                    val outboxWait = if (notifFromPc && !clipboardEnabled) foregroundPollSec.toInt().coerceIn(1, 25) else 0
                    if (notifFromPc) {
                        val messages = client.fetchOutbox(lastOutboxId, waitSec = outboxWait)
                        for (message in messages) {
                            showLocalNotification(context, message.title, message.text)
                            lastOutboxId = message.id
                            prefs.edit().putInt("last_outbox_id", message.id).apply()
                        }
                    }
                    if (clipboardEnabled) {
                        val remote = client.clipboardWait(lastClipVersion, timeoutSec = foregroundPollSec.toInt().coerceIn(1, 25))
                        lastClipVersion = remote.version
                        prefs.edit().putLong("last_clip_version", remote.version).apply()
                        if (remote.text.isNotBlank()) {
                            pcClipboardPreview = remote.text.take(100)
                        }
                        if (remote.changed && remote.text.isNotBlank()) {
                            val localNow = readPhoneClipboard(context)
                            when (clipboardSyncMode) {
                                ClipboardSyncMode.ON -> {
                                    if (remote.text != localNow) {
                                        writePhoneClipboard(context, remote.text)
                                        lastClipText = remote.text
                                        prefs.edit().putString("last_clip_text", remote.text).apply()
                                        phoneClipboardPreview = remote.text.take(100)
                                        lastClipboardNote = tr(appLang, "С ПК пришло: ${remote.text.take(90)}", "From PC: ${remote.text.take(90)}")
                                        BridgeLog.i("Clipboard", "pc->phone applied ${remote.text.length} chars")
                                    }
                                }
                                ClipboardSyncMode.ASK -> {
                                    if (remote.text != localNow && remote.text != pendingPcClipboard) {
                                        pendingPcClipboard = remote.text
                                        prefs.edit().putString("pending_pc_clipboard", remote.text).apply()
                                        BridgeLog.i("Clipboard", "pc->phone pending ask ${remote.text.length} chars")
                                        showClipboardAskNotification(context, remote.text)
                                    }
                                }
                                ClipboardSyncMode.OFF -> {}
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                BridgeLog.w("SyncLoop", "poll iteration failed", e)
            }
            if (!notifFromPc && !clipboardEnabled) {
                delay((foregroundPollSec * 1000).toLong().coerceAtLeast(250L))
            }
        }
    }

    DisposableEffect(clipboardEnabled, connection?.baseUrl) {
        if (!clipboardEnabled) {
            onDispose { }
        } else {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val listener = ClipboardManager.OnPrimaryClipChangedListener {
                val conn = connection
                val text = readPhoneClipboard(context)?.takeIf { it.isNotBlank() }
                if (conn != null && text != null && text != lastClipText) {
                    scope.launch(Dispatchers.IO) {
                        try {
                            PcClient(conn.baseUrl, conn.authHash).setClipboard(text)
                            lastClipText = text
                            prefs.edit().putString("last_clip_text", text).apply()
                        } catch (e: Exception) {
                            // transient; the loop push-check retries
                        }
                    }
                }
            }
            manager?.addPrimaryClipChangedListener(listener)
            onDispose { manager?.removePrimaryClipChangedListener(listener) }
        }
    }

    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, clipboardEnabled, connection?.baseUrl) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && clipboardEnabled) {
                val conn = connection ?: return@LifecycleEventObserver
                val text = readPhoneClipboard(context)?.takeIf { it.isNotBlank() } ?: return@LifecycleEventObserver
                if (text != lastClipText) {
                    scope.launch(Dispatchers.IO) {
                        try {
                            val applied = PcClient(conn.baseUrl, conn.authHash).setClipboard(text)
                            lastClipText = text
                            prefs.edit().putString("last_clip_text", text).apply()
                            BridgeLog.i("Clipboard", "resume sync sent ${text.length} chars applied=$applied")
                        } catch (e: Exception) {
                            BridgeLog.w("Clipboard", "resume sync failed", e)
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(gamepadFullscreen, connection?.baseUrl) {
        if (gamepadFullscreen) {
            val conn = connection ?: return@LaunchedEffect
            try {
                // Sync to the server's latest seq first: no replay of stale rumbles.
                val latest = withContext(Dispatchers.IO) {
                    PcClient(conn.baseUrl, conn.authHash).rumbleEvents(Long.MAX_VALUE / 4)
                }
                rumbleCursor = latest.seq
            } catch (e: Exception) {
                // keep cursor; polling below retries
            }
            while (true) {
                try {
                    val poll = withContext(Dispatchers.IO) {
                        PcClient(conn.baseUrl, conn.authHash).rumbleEvents(rumbleCursor, waitSec = 20)
                    }
                    rumbleCursor = poll.seq
                    poll.events.forEach { vibrateForRumble(it) }
                } catch (e: Exception) {
                    delay(100)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifi?.createMulticastLock("andrewbridge-discovery")?.apply { setReferenceCounted(false) }
        try {
            lock?.acquire()
        } catch (e: Exception) {
            // multicast lock is best-effort
        }
        val discovery = PcDiscovery { pc ->
            handler.post {
                val idx = discovered.indexOfFirst { it.address == pc.address && it.port == pc.port }
                if (idx < 0) {
                    discovered.add(pc)
                } else if (discovered[idx].name != pc.name || discovered[idx].nick != pc.nick) {
                    discovered[idx] = pc
                }
                // Autoconnect by saved server nick: walk in as soon as the
                // bound PC shows up in beacons, whatever its current IP is.
                val nick = pc.nick.ifBlank { pc.name }
                if (savedNick.isNotBlank() && nick.equals(savedNick, ignoreCase = true) && isPcAutoconnectEnabled(prefs, nick, pc.baseUrl)) {
                    val current = connection
                    val alreadyThere = current != null && current.baseUrl == pc.baseUrl
                    val samePc = current == null ||
                        current.info.nick.equals(nick, ignoreCase = true) ||
                        current.info.name.equals(nick, ignoreCase = true)
                    if (!alreadyThere && samePc) {
                        connectTo(pc.baseUrl, expectedNick = nick, silent = true)
                    }
                }
            }
        }
        discovery.start()
        onDispose {
            discovery.stop()
            try {
                if (lock?.isHeld == true) lock.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    MaterialTheme(colorScheme = scheme) {
      Box(modifier = Modifier.fillMaxSize()) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (dark) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f))
            )
        }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !gamepadFullscreen && connection != null,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Andrew's Bridge", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        tr(appLang, "Разделы приложения", "App sections"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (section in menuOrder) {
                        if (section in menuHidden) continue
                        val needsConnection = section != BridgeScreen.HOME && section != BridgeScreen.SETTINGS && section != BridgeScreen.CLIPBOARD
                        if (needsConnection && connection == null) continue
                        NavigationDrawerItem(
                            selected = screen == section,
                            onClick = {
                                if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) {
                                    toast(tr(appLang, "Недоступно, эксклюзив для Linux.", "Unavailable, Linux exclusive."))
                                } else {
                                    screen = section
                                    if (section == BridgeScreen.SETTINGS) refreshPermissions()
                                    if (section == BridgeScreen.CLIPBOARD) refreshClipboardPreviews()
                                    scope.launch { drawerState.close() }
                                }
                            },
                            icon = {
                                if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) {
                                    Box(Modifier.alpha(0.45f)) { SectionIcon(section) }
                                } else {
                                    SectionIcon(section)
                                }
                            },
                            label = {
                                Column(modifier = if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) Modifier.alpha(0.55f) else Modifier) {
                                    Text(sectionLabel(section, appLang))
                                    if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) {
                                        Text(
                                            tr(appLang, "Недоступно, эксклюзив для Linux.", "Unavailable, Linux exclusive."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (BridgeScreen.UPDATES !in menuHidden) {
                        NavigationDrawerItem(
                            selected = screen == BridgeScreen.UPDATES,
                            onClick = {
                                if (connection == null) {
                                    showUpdatesPanel = true
                                    showConnectPanel = false
                                    showSettingsPanel = false
                                    showCreditsPanel = false
                                    screen = BridgeScreen.HOME
                                } else {
                                    screen = BridgeScreen.UPDATES
                                }
                                scope.launch { drawerState.close() }
                            },
                            icon = { SectionIcon(BridgeScreen.UPDATES) },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(sectionLabel(BridgeScreen.UPDATES, appLang), modifier = Modifier.weight(1f))
                                    if (showUpdateBadge && updateAvailable) UpdateBadge()
                                }
                            }
                        )
                    }
                    NavigationDrawerItem(
                        selected = screen == BridgeScreen.CREDITS,
                        onClick = {
                            if (connection == null) {
                                showCreditsPanel = true
                                showConnectPanel = false
                                showSettingsPanel = false
                                showUpdatesPanel = false
                                screen = BridgeScreen.HOME
                            } else {
                                screen = BridgeScreen.CREDITS
                            }
                            scope.launch { drawerState.close() }
                        },
                        icon = { SectionIcon(BridgeScreen.CREDITS) },
                        label = { Text("Credits") }
                    )
                    Text(
                        tr(appLang, "Меню также открывается свайпом от левого края экрана.", "The menu also opens with a swipe from the left edge."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = if (bgBitmap != null) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                if (!gamepadFullscreen) TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (connection == null) "Andrew's Bridge" else "Andrew's Bridge • ${connection!!.info.name}",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                "By andrew1284prod",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                    },
                    navigationIcon = {
                        if (connection != null) {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = tr(appLang, "Меню", "Menu"), tint = Color.White)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = lerp(MaterialTheme.colorScheme.primary, Color.Black, if (dark) 0.6f else 0.35f),
                        titleContentColor = Color.White
                    ),
                    actions = {
                        LanguageMiniButton(appLang) {
                            val nextLang = if (appLang == AppLang.RU) "en" else "ru"
                            startVisualTransition { setLangPref(nextLang) }
                        }
                        IconButton(
                            onClick = { startThemeTransition(!dark) },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                themeButtonCenter = coords.localToRoot(
                                    Offset(coords.size.width / 2f, coords.size.height / 2f)
                                )
                            }
                        ) {
                            Icon(
                                painter = painterResource(if (dark) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
                                contentDescription = tr(appLang, "Тема", "Theme"),
                                tint = Color.White
                            )
                        }
                    }
                )
            },
        ) { padding ->
            val conn = connection
            if (conn == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (startMenuEnabled) {
                        Text("Andrew's Bridge", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "$currentVersionName · build $currentBuild",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StartMenuCard(
                            title = tr(appLang, "Настройки", "Settings"),
                            subtitle = tr(appLang, "Пресеты, тема, фон, язык и обновления — применяются сразу", "Presets, theme, background, language & updates — apply instantly"),
                            icon = { SectionIcon(BridgeScreen.SETTINGS, Modifier.size(24.dp)) },
                            onClick = {
                                showSettingsPanel = !showSettingsPanel
                                if (showSettingsPanel) { showConnectPanel = false; showUpdatesPanel = false; showCreditsPanel = false }
                            }
                        )
                        StartMenuCard(
                            title = tr(appLang, "Обновления приложения", "App updates"),
                            subtitle = when {
                                !updateCheckEnabled -> tr(appLang, "Проверка отключена в настройках", "Checks are off in Settings")
                                updateAvailable -> tr(appLang, "Доступна версия ${latestRelease?.tagName ?: ""} — нажми, чтобы обновить", "Version ${latestRelease?.tagName ?: ""} is available — tap to update")
                                latestRelease != null -> tr(appLang, "Установлена самая новая версия (${latestRelease?.tagName ?: ""})", "You're on the latest version (${latestRelease?.tagName ?: ""})")
                                updateState.kind == UpdateKind.ERROR -> tr(appLang, "Не удалось проверить обновления", "Could not check for updates")
                                else -> tr(appLang, "Сверить версию с релизами на GitHub", "Compare against GitHub releases")
                            },
                            badge = showUpdateBadge && updateAvailable,
                            icon = { SectionIcon(BridgeScreen.UPDATES, Modifier.size(24.dp)) },
                            onClick = {
                                showUpdatesPanel = !showUpdatesPanel
                                if (showUpdatesPanel) { showConnectPanel = false; showSettingsPanel = false; showCreditsPanel = false; if (updateCheckEnabled && latestRelease == null) checkForUpdates(false) }
                            }
                        )
                        StartMenuCard(
                            title = tr(appLang, "Подключения к ПК", "PC connections"),
                            subtitle = tr(appLang, "Тот же поиск серверов и вход по паролю", "The same server search and password sign-in"),
                            icon = { Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showConnectPanel = !showConnectPanel
                                if (showConnectPanel) { showSettingsPanel = false; showUpdatesPanel = false; showCreditsPanel = false }
                            }
                        )
                        StartMenuCard(
                            title = "Credits",
                            subtitle = tr(appLang, "Кто сделал этот проект", "Who made this project"),
                            icon = { SectionIcon(BridgeScreen.CREDITS, Modifier.size(24.dp)) },
                            onClick = {
                                showCreditsPanel = !showCreditsPanel
                                if (showCreditsPanel) { showConnectPanel = false; showSettingsPanel = false; showUpdatesPanel = false }
                            }
                        )
                        StartMenuCard(
                            title = tr(appLang, "Выход", "Exit"),
                            subtitle = tr(appLang, "Закрыть приложение", "Close the app"),
                            icon = { Icon(Icons.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary) },
                            onClick = { (context as? Activity)?.finish() }
                        )
                    }

                    if (!startMenuEnabled || showConnectPanel) {
                    Text(tr(appLang, "Найти мой компьютер", "Find my computer"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        tr(appLang, "Запусти на ПК сервер AndrewBridge, и телефон найдёт его в сети сам. Либо введи адрес вручную.", "Launch the AndrewBridge server on your PC and the phone will find it on the network itself. Or enter the address manually."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = connectPassword,
                        onValueChange = { connectPassword = it },
                        label = { Text(tr(appLang, "Пароль от ПК (если задан на сервере)", "PC password (if set on the server)")) },
                        placeholder = { Text(tr(appLang, "необязательно", "optional")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    Text(
                        tr(appLang, "Пароль введётся один раз: телефон сохранит его SHA256-хэш и дальше будет заходить сам (автовход).", "The password is entered once: the phone saves its SHA256 hash and signs in by itself from then on (auto-login)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (busyMessage != null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(busyMessage ?: "")
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    if (savedBase.isNotBlank()) {
                        Surface(
                            onClick = {
                                connectTo(
                                    savedBase,
                                    authHashOverride = if (connectPassword.isNotBlank()) sha256Hex(connectPassword) else null,
                                    expectedNick = savedNick.ifBlank { null }
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.size(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(savedNick.ifBlank { savedName }.ifBlank { tr(appLang, "Сохранённый ПК", "Saved PC") }, fontWeight = FontWeight.Bold)
                                    Text(savedBase.removePrefix("http://"), style = MaterialTheme.typography.bodySmall)
                                    if (isPcAutoconnectEnabled(prefs, savedNick.ifBlank { savedName }, savedBase)) {
                                        Text(
                                            tr(appLang, "Автоподключение включено", "Autoconnect on"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(tr(appLang, "Подключить", "Connect"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text(tr(appLang, "ПК в сети", "PCs on the network"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (discovered.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(tr(appLang, "Ищем компьютеры с AndrewBridge Server…", "Searching for AndrewBridge Server computers…"), style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        discovered.forEach { pc ->
                            val pcNick = pc.nick.ifBlank { pc.name }
                            Surface(
                                onClick = {
                                    connectTo(
                                        pc.baseUrl,
                                        authHashOverride = if (connectPassword.isNotBlank()) sha256Hex(connectPassword) else null,
                                        expectedNick = pcNick
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.size(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pcNick, fontWeight = FontWeight.Bold)
                                        Text(pc.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (savedNick.isNotBlank() && pcNick.equals(savedNick, ignoreCase = true) && isPcAutoconnectEnabled(prefs, pcNick, pc.baseUrl)) {
                                            Text(
                                                tr(appLang, "Автоподключение включено", "Autoconnect on"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(tr(appLang, "Подключить", "Connect"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text(tr(appLang, "Вручную", "Manually"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = manualAddress,
                        onValueChange = { manualAddress = it },
                        label = { Text(tr(appLang, "IP:порт ПК", "PC IP:port")) },
                        placeholder = { Text("10.112.107.188:8787") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, capitalization = KeyboardCapitalization.None)
                    )
                    Button(
                        onClick = {
                            connectTo(
                                manualAddress,
                                authHashOverride = if (connectPassword.isNotBlank()) sha256Hex(connectPassword) else null
                            )
                        },
                        enabled = manualAddress.isNotBlank() && busyMessage == null,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(tr(appLang, "Подключиться вручную", "Connect manually"), fontWeight = FontWeight.Bold)
                    }

                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr(appLang, "На компьютере запусти:", "On the computer launch:"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(tr(appLang, "Приложение Andrew's Bridge (TUI)", "The Andrew's Bridge app (TUI)"), style = MaterialTheme.typography.bodyMedium)
                            Text("andrew-bridge", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                tr(appLang, "Телефон и ПК должны быть в одной сети: один Wi-Fi роутер или хотспот телефона подходят.", "Phone and PC must be on the same network: one Wi-Fi router or the phone hotspot works."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    } // end of connect panel

                    if (showUpdatesPanel) {
                        UpdatesSection(
                            appLang = appLang,
                            currentVersion = currentVersionName,
                            currentBuild = currentBuild,
                            state = updateState,
                            serverInfo = updatesServerInfo,
                            checkEnabled = updateCheckEnabled,
                            onRecheck = { checkForUpdates(true) },
                            onDownload = { downloadUpdate() },
                            onInstall = { installDownloadedUpdate() },
                            onOpenSettings = {
                                showUpdatesPanel = false
                                showSettingsPanel = true
                            }
                        )
                    }

                    if (showCreditsPanel) {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(tr(appLang, "Авторы", "Credits"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                CreditRow(role = tr(appLang, "Тестер", "Tester"), name = "Andrew1284prod")
                                CreditRow(role = tr(appLang, "Двигатель прогресса", "Engine of progress"), name = "Andrew1284prod")
                                CreditRow(role = tr(appLang, "Разработчик идей", "Idea developer"), name = "Andrew1284prod")
                                CreditRow(role = tr(appLang, "Кодер", "Coder"), name = "AI")
                                Text(
                                    tr(appLang, "Andrew's Bridge — телефон, ПК и одна локальная сеть. By andrew1284prod", "Andrew's Bridge — phone, PC and one local network. By andrew1284prod"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "$currentVersionName · build $currentBuild",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    if (!startMenuEnabled || showSettingsPanel) {
                    SettingsSection(
                        conn = null,
                        themeMode = themeMode,
                        onTheme = { setTheme(it) },
                        hasBackground = hasBackground,
                        onPickBackground = { backgroundPicker.launch(arrayOf("image/*")) },
                        onClearBackground = { clearBackground() },
                        notifToPc = notifToPc,
                        onNotifToPc = { setNotifToPc(it) },
                        notifFromPc = notifFromPc,
                        onNotifFromPc = { setNotifFromPc(it) },
                        listenerGranted = listenerGranted,
                        onOpenListenerSettings = { openListenerSettings() },
                        onRefreshPermissions = { refreshPermissions() },
                        notifPermGranted = notifPermGranted,
                        onRequestNotifPermission = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onTestNotifyToPc = { testNotifyToPc() },
                        onTestNotifyToPhone = { testNotifyToPhone() },
                        onOpenClipboardSection = { screen = BridgeScreen.CLIPBOARD; refreshClipboardPreviews() },
                        backgroundEnabled = backgroundEnabled,
                        onBackgroundEnabled = { setBackgroundEnabled(it) },
                        boundName = savedName,
                        boundNick = savedNick.ifBlank { savedName },
                        appLang = appLang,
                        mediaPollSec = mediaPollSec,
                        onMediaPollSec = { setMediaPollSec(it) },
                        monitorPollSec = monitorPollSec,
                        onMonitorPollSec = { setMonitorPollSec(it) },
                        foregroundPollSec = foregroundPollSec,
                        onForegroundPollSec = { setForegroundPollSec(it) },
                        terminalPollSec = terminalPollSec,
                        onTerminalPollSec = { setTerminalPollSec(it) },
                        interactionPreset = interactionPreset,
                        onPreset = { applyPreset(it) },
                        updateCheckEnabled = updateCheckEnabled,
                        onUpdateCheckEnabled = { setUpdateCheckEnabled(it) },
                        updateWifiOnly = updateWifiOnly,
                        onUpdateWifiOnly = { setUpdateWifiOnly(it) },
                        startMenuEnabled = startMenuEnabled,
                        onStartMenuEnabled = { setStartMenuEnabled(it) },
                        showUpdateBadge = showUpdateBadge,
                        onShowUpdateBadge = { setShowUpdateBadge(it) },
                        onOpenUpdates = {
                            showSettingsPanel = false
                            showUpdatesPanel = true
                            if (updateCheckEnabled && latestRelease == null) checkForUpdates(false)
                        },
                        debugLoggingEnabled = debugLoggingEnabled,
                        onDebugLoggingEnabled = { setDebugLoggingEnabled(it) },
                        motionBlurEnabled = motionBlurEnabled,
                        onMotionBlurEnabled = { setMotionBlurEnabled(it) }
                    )
                    } // end of settings panel
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    if (busyMessage != null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(busyMessage ?: "", style = MaterialTheme.typography.bodyMedium)
                                if (progress >= 0f) {
                                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }

                    BackHandler(enabled = screen != BridgeScreen.HOME) {
                        screen = BridgeScreen.HOME
                    }

                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(animationSpec = tween(320)) +
                                slideInHorizontally(animationSpec = tween(320)) { offset -> offset / 4 * direction }) togetherWith
                                (fadeOut(animationSpec = tween(220)) +
                                    slideOutHorizontally(animationSpec = tween(220)) { offset -> -offset / 4 * direction })
                        },
                        label = "bridgeScreen"
                    ) { targetScreen ->
                    when (targetScreen) {
                        BridgeScreen.HOME -> {
                            HomeScreen(
                                conn = conn,
                                appLang = appLang,
                                dark = dark,
                                pcAutoconnect = pcAutoconnect,
                                onPcAutoconnectChange = { setPcAutoconnectForCurrent(it) },
                                onDisconnect = { disconnectCurrentPc() },
                                onNavigate = { screen = it },
                                updateCheckEnabled = updateCheckEnabled,
                                updateAvailable = updateAvailable,
                                latestRelease = latestRelease,
                                updateState = updateState,
                                showUpdateBadge = showUpdateBadge,
                                menuHidden = menuHidden
                            )
                        }
                        BridgeScreen.APKS -> {
                            ApksScreen(
                                conn = conn,
                                appLang = appLang,
                                apks = apks,
                                apkSearch = apkSearch,
                                onApkSearchChange = { apkSearch = it },
                                apkInstalledTick = apkInstalledTick,
                                busyMessage = busyMessage,
                                onRefresh = { loadApks() },
                                onDownloadAndInstall = { downloadAndInstall(it) }
                            )
                        }
                        BridgeScreen.FILES -> {
                            BackHandler(enabled = selectionMode) {
                                exitSelection()
                            }
                            BackHandler(enabled = viewerFile != null) {
                                closeViewer()
                            }
                            BackHandler(enabled = viewerFile == null && filesRoot != null) {
                                if (currentPath.isNotEmpty()) {
                                    val parent = currentPath.substringBeforeLast('/', "")
                                    currentPath = parent
                                    files = emptyList()
                                    loadFiles(currentSource(), parent)
                                } else {
                                    filesRoot = null
                                    files = emptyList()
                                }
                            }
                            AnimatedVisibility(
                                visible = viewerFile != null,
                                enter = fadeIn(animationSpec = tween(220)),
                                exit = fadeOut(animationSpec = tween(160))
                            ) {
                            viewerFile?.let { vf ->
                                Column(
                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(onClick = { closeViewer() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(tr(appLang, "Назад", "Back")) }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vf.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Text(
                                                "${formatSize(vf.size, appLang)} • ${formatDate(vf.modified)} • ${if (viewerSource == "inbox") tr(appLang, "С телефона", "From phone") else tr(appLang, "С ПК", "From PC")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    when {
                                        vf.isVideo -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(Color.Black)
                                                    .onGloballyPositioned { viewerTargetRect = it.boundsInRoot() }
                                                    .clickable { openViewerVideo() }
                                            ) {
                                                if (viewerZoom.value >= 1f || heroBitmap == null) {
                                                    RemoteThumbnail(conn.baseUrl, viewerSource, vf, Modifier.fillMaxSize(), conn.authHash)
                                                }
                                                val heroImg = heroBitmap
                                                val heroSrc = viewerSourceRect
                                                val heroTgt = viewerTargetRect
                                                if (heroImg != null && heroSrc != null && heroTgt != null && viewerZoom.value < 1f) {
                                                    HeroImage(heroImg, heroSrc, heroTgt, viewerZoom.value, Modifier.align(Alignment.TopStart))
                                                }
                                                Box(modifier = Modifier.align(Alignment.Center).alpha(if (viewerZoom.value > 0.92f) 1f else 0f)) {
                                                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                                        Icon(Icons.Filled.PlayArrow, contentDescription = tr(appLang, "Открыть видео", "Open video"), tint = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp).size(40.dp))
                                                    }
                                                }
                                                if (vf.duration > 0) {
                                                    Surface(
                                                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color.Black.copy(alpha = 0.6f)
                                                    ) {
                                                        Text(formatDuration(vf.duration), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                    }
                                                }
                                            }
                                        }
                                        vf.isImage -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .onGloballyPositioned { viewerTargetRect = it.boundsInRoot() },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val img = viewerImage ?: heroBitmap
                                                if (img != null && viewerZoom.value >= 1f) {
                                                    Image(
                                                        bitmap = img.asImageBitmap(),
                                                        contentDescription = vf.name,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                } else if (img == null) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        CircularProgressIndicator()
                                                        Text(tr(appLang, "Загружаю картинку…", "Loading image…"), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                                val heroSrc = viewerSourceRect
                                                val heroTgt = viewerTargetRect
                                                val heroBmp = heroBitmap
                                                if (heroBmp != null && heroSrc != null && heroTgt != null && viewerZoom.value < 1f) {
                                                    HeroImage(heroBmp, heroSrc, heroTgt, viewerZoom.value, Modifier.align(Alignment.TopStart))
                                                }
                                            }
                                        }
                                        vf.isText -> {
                                            OutlinedTextField(
                                                value = editText,
                                                onValueChange = { editText = it },
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                label = { Text(if (viewerSource == "inbox") tr(appLang, "Текст файла — можно править", "File text — editable") else tr(appLang, "Текст (только чтение)", "Text (read-only)")) },
                                                enabled = viewerSource == "inbox",
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                            )
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(if (vf.isDir) R.drawable.ic_folder else R.drawable.ic_description),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(72.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { saveViewerFile() },
                                            enabled = busyMessage == null,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(if (vf.isText && viewerSource == "inbox") tr(appLang, "Сохранить текст", "Save text") else tr(appLang, "Сохранить", "Save"))
                                        }
                                        if (vf.isVideo) {
                                            Button(
                                                onClick = { openViewerVideo() },
                                                enabled = busyMessage == null,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(tr(appLang, "Открыть видео", "Open video"))
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { shareViewerFile() },
                                            enabled = busyMessage == null,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(tr(appLang, "Поделиться", "Share"))
                                        }
                                    }
                                    if (viewerSource == "inbox") {
                                        Row(
                                            modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    renameTarget = vf
                                                    renameText = vf.name
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(tr(appLang, "Переименовать", "Rename"))
                                            }
                                            OutlinedButton(
                                                onClick = { openMoveDialog(listOf(vf)) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(tr(appLang, "Переместить", "Move"))
                                            }
                                            OutlinedButton(
                                                onClick = { deleteTarget = vf },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                            ) {
                                                Text(tr(appLang, "Удалить", "Delete"))
                                            }
                                        }
                                    } else {
                                        Text(
                                            modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                            text = tr(appLang, "Папка «С ПК» только для чтения: можно смотреть, открывать и скачивать.", "The 'From PC' folder is read-only: you can view, open and download."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                }
                            }
                            if (viewerFile == null) {
                            AnimatedContent(
                                targetState = filesNavKey,
                                transitionSpec = {
                                    val direction = if (navigationDepth(targetState) >= navigationDepth(initialState)) 1 else -1
                                    (fadeIn(animationSpec = tween(320)) +
                                        slideInHorizontally(animationSpec = tween(320)) { offset -> offset / 4 * direction }) togetherWith
                                        (fadeOut(animationSpec = tween(220)) +
                                            slideOutHorizontally(animationSpec = tween(220)) { offset -> -offset / 4 * direction })
                                },
                                label = "filesNav"
                            ) { targetKey ->
                                val targetRoot: String? = if (targetKey == "root") null else targetKey.substringBefore(":")
                                val targetPath: String = if (targetKey == "root") "" else targetKey.substringAfter(":", "")
                                val targetSource: String = if (targetRoot == "phone") "inbox" else "shared"
                                if (targetRoot == null) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(tr(appLang, "Файлы", "Files"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                tr(appLang, "Две папки: что ты сам прислал с телефона — и что лежит на ПК. В телефонной можно добавлять, переименовывать, удалять и править файлы.", "Two folders: what you sent from the phone yourself — and what is on the PC. In the phone folder you can add, rename, delete and edit files."),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                filesRoot = "phone"
                                                currentPath = ""
                                                loadFiles("inbox", "")
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(painterResource(R.drawable.ic_smartphone), contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.size(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tr(appLang, "С телефона", "From phone"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        tr(appLang, "Присланное с этого телефона: можно добавлять, переименовывать, удалять и править", "Sent from this phone: you can add, rename, delete and edit"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(tr(appLang, "Файлов: ${conn.info.inboxCount}", "Files: ${conn.info.inboxCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                }
                                                Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                filesRoot = "pc"
                                                currentPath = ""
                                                loadFiles("shared", "")
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.size(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tr(appLang, "С ПК", "From PC"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        tr(appLang, "Что лежит на компьютере: смотреть, открывать и скачивать", "What is on the computer: view, open and download"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(tr(appLang, "Файлов: ${conn.info.shareCount}", "Files: ${conn.info.shareCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                }
                                                Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val source = targetSource
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(onClick = {
                                            if (selectionMode) {
                                                exitSelection()
                                            } else if (targetPath.isNotEmpty()) {
                                                val parent = targetPath.substringBeforeLast('/', "")
                                                currentPath = parent
                                                files = emptyList()
                                                loadFiles(source, parent)
                                            } else {
                                                filesRoot = null
                                                files = emptyList()
                                            }
                                        }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(tr(appLang, "Назад", "Back"))
                                        }
                                        Text(
                                            if (selectionMode) {
                                                tr(appLang, "Выбрано: ${selectedPaths.size}", "Selected: ${selectedPaths.size}")
                                            } else {
                                                tr(appLang, "Файлы", "Files") + " / " + if (targetRoot == "phone") tr(appLang, "С телефона", "From phone") else tr(appLang, "С ПК", "From PC") + if (targetPath.isEmpty()) "" else "/$targetPath"
                                            },
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                        if (targetRoot == "phone" && !selectionMode) {
                                            Button(onClick = { picker.launch(arrayOf("*/*")) }, shape = RoundedCornerShape(14.dp)) {
                                                Icon(Icons.Filled.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text(tr(appLang, "Файл", "File"))
                                            }
                                            OutlinedButton(
                                                onClick = { newFolderName = ""; showCreateFolder = true },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Icon(painterResource(R.drawable.ic_folder), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(appLang, "Папка", "Folder"))
                                            }
                                        }
                                        IconButton(onClick = { loadFiles(source, targetPath) }) {
                                            Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить", "Update"), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    if (selectionMode) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp).horizontalScroll(rememberScrollState()),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TextButton(onClick = { selectedPaths = files.map { it.path }.toSet() }) {
                                                    Text(tr(appLang, "Все", "All"))
                                                }
                                                Button(
                                                    onClick = { downloadSelectedRemote() },
                                                    enabled = selectedPaths.isNotEmpty(),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Text(tr(appLang, "Скачать (${selectedPaths.size})", "Download (${selectedPaths.size})"))
                                                }
                                                if (targetRoot == "phone") {
                                                    OutlinedButton(
                                                        onClick = { openMoveDialog(selectedItems()) },
                                                        enabled = selectedPaths.isNotEmpty(),
                                                        shape = RoundedCornerShape(14.dp)
                                                    ) {
                                                        Text(tr(appLang, "Переместить (${selectedPaths.size})", "Move (${selectedPaths.size})"))
                                                    }
                                                    OutlinedButton(
                                                        onClick = { showBatchDeleteConfirm = true },
                                                        enabled = selectedPaths.isNotEmpty(),
                                                        shape = RoundedCornerShape(14.dp)
                                                    ) {
                                                        Text(tr(appLang, "Удалить (${selectedPaths.size})", "Delete (${selectedPaths.size})"), color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                                IconButton(onClick = { exitSelection() }) {
                                                    Icon(Icons.Filled.Close, contentDescription = tr(appLang, "Снять выбор", "Clear selection"))
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        if (targetRoot == "phone") {
                                            tr(appLang, "Папка телефона на ПК: ${conn.info.inboxDir}\nМожно добавлять, переименовывать, удалять и править файлы.", "Phone folder on PC: ${conn.info.inboxDir}\nYou can add, rename, delete and edit files.")
                                        } else {
                                            tr(appLang, "Общая папка на ПК: ${conn.info.shareDir}\nТолько чтение: смотреть и скачивать.", "Shared folder on PC: ${conn.info.shareDir}\nRead-only: view and download.")
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (TransferManager.tasks.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    tr(appLang, "Передачи (фон)", "Transfers (background)"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (TransferManager.hasActive()) {
                                                    TextButton(onClick = { TransferManager.cancelQueued() }) {
                                                        Text(tr(appLang, "Отменить очередь", "Cancel queue"))
                                                    }
                                                }
                                                TextButton(onClick = { TransferManager.clearFinished() }) {
                                                    Text(tr(appLang, "Очистить", "Clear"))
                                                }
                                            }
                                            TransferManager.tasks.reversed().take(8).forEach { task ->
                                                Column {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            "${if (task.kind == TransferKind.UPLOAD) "↑" else "↓"} ${task.name}",
                                                            modifier = Modifier.weight(1f),
                                                            maxLines = 1,
                                                            style = MaterialTheme.typography.bodySmall
                                                        )
                                                        when (task.status) {
                                                            TransferStatus.QUEUED -> Text(tr(appLang, "в очереди", "queued"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            TransferStatus.RUNNING -> Text(
                                                                if (task.progress >= 0f) "${(task.progress * 100).toInt()}%" else tr(appLang, "идёт…", "running…"),
                                                                style = MaterialTheme.typography.bodySmall
                                                            )
                                                            TransferStatus.DONE -> Text(tr(appLang, "готово", "done"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                            TransferStatus.ERROR -> Text(tr(appLang, "ошибка", "error"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                                            TransferStatus.CANCELLED -> Text(tr(appLang, "отменено", "cancelled"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                        if (task.status == TransferStatus.QUEUED) {
                                                            TextButton(onClick = { TransferManager.cancelTask(task) }) {
                                                                Text(tr(appLang, "Отмена", "Cancel"))
                                                            }
                                                        }
                                                    }
                                                    if (task.status == TransferStatus.RUNNING) {
                                                        if (task.progress >= 0f) {
                                                            LinearProgressIndicator(progress = { task.progress }, modifier = Modifier.fillMaxWidth())
                                                        } else {
                                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                                        }
                                                    }
                                                    if (task.status == TransferStatus.ERROR && !task.error.isNullOrBlank()) {
                                                        Text(task.error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (files.isEmpty()) {
                                        Text(
                                            if (targetRoot == "phone") tr(appLang, "Здесь пусто. Нажми «+ Файл», чтобы отправить что-нибудь с телефона.", "Empty here. Tap '+ File' to send something from the phone.") else tr(appLang, "Здесь пусто. Положи файлы в общую папку на ПК.", "Empty here. Put files into the shared folder on the PC."),
                                            modifier = Modifier.padding(16.dp),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            state = filesGridState,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            gridItems(files, key = { it.path }) { item ->
                                                val isSelected = item.path in selectedPaths
                                                Surface(
                                                    modifier = Modifier.combinedClickable(
                                                        onClick = {
                                                            if (selectionMode) {
                                                                toggleSelection(item)
                                                            } else if (item.isDir) {
                                                                currentPath = item.path
                                                                files = emptyList()
                                                                loadFiles(source, item.path)
                                                            } else {
                                                                openViewer(item)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            if (!selectionMode) {
                                                                selectionMode = true
                                                                selectedPaths = setOf(item.path)
                                                            } else {
                                                                toggleSelection(item)
                                                            }
                                                        }
                                                    ),
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    tonalElevation = 1.dp,
                                                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                                                ) {
                                                    Column {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(1f)
                                                                .onGloballyPositioned { coords ->
                                                                    if (item.isImage || item.isVideo) {
                                                                        thumbnailRects = thumbnailRects + (item.path to coords.boundsInRoot())
                                                                    }
                                                                }
                                                        ) {
                                                            when {
                                                                item.isDir -> Box(
                                                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(painterResource(R.drawable.ic_folder), contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                }
                                                                item.isImage || item.isVideo -> RemoteThumbnail(conn.baseUrl, source, item, Modifier.fillMaxSize(), conn.authHash)
                                                                else -> Box(
                                                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(painterResource(R.drawable.ic_description), contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                }
                                                            }
                                                            if (item.isVideo) {
                                                                Surface(
                                                                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    color = Color.Black.copy(alpha = 0.6f)
                                                                ) {
                                                                    Text(
                                                                        formatDuration(item.duration),
                                                                        color = Color.White,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                                    )
                                                                }
                                                            }
                                                            if (selectionMode) {
                                                                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                                                                    Surface(
                                                                        shape = CircleShape,
                                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.55f),
                                                                        modifier = Modifier.size(36.dp)
                                                                    ) {
                                                                        Box(contentAlignment = Alignment.Center) {
                                                                            if (isSelected) {
                                                                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            if (targetRoot == "phone" && !selectionMode) {
                                                                Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                                                                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f), modifier = Modifier.size(36.dp)) {
                                                                        IconButton(onClick = { deleteTarget = item }, modifier = Modifier.size(36.dp)) {
                                                                            Icon(Icons.Filled.Delete, contentDescription = tr(appLang, "Удалить", "Delete"), tint = Color.White, modifier = Modifier.size(18.dp))
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(Color.Black.copy(alpha = 0.55f))
                                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                        ) {
                                                            Column {
                                                                Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                                                Text(
                                                                    if (item.isDir) formatDate(item.modified) else "${formatSize(item.size, appLang)} • ${formatDate(item.modified)}",
                                                                    color = Color.White.copy(alpha = 0.75f),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                        if (targetRoot == "phone" && item.isDir && !selectionMode) {
                                                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                                                TextButton(onClick = {
                                                                    renameTarget = item
                                                                    renameText = item.name
                                                                }) {
                                                                    Text(tr(appLang, "Переименовать", "Rename"))
                                                                }
                                                                TextButton(onClick = { openMoveDialog(listOf(item)) }) {
                                                                    Text(tr(appLang, "Переместить", "Move"))
                                                                }
                                                                TextButton(onClick = { deleteTarget = item }) {
                                                                    Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                            }
                            if (renameTarget != null) {
                                val target = renameTarget!!
                                AlertDialog(
                                    onDismissRequest = { renameTarget = null },
                                    title = { Text(tr(appLang, "Переименовать", "Rename")) },
                                    text = {
                                        OutlinedTextField(
                                            value = renameText,
                                            onValueChange = { renameText = it },
                                            label = { Text(tr(appLang, "Новое имя", "New name")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val newName = renameText.trim()
                                            if (newName.isNotBlank()) {
                                                renameRemoteItem(target, newName)
                                            }
                                            renameTarget = null
                                        }) {
                                            Text(tr(appLang, "Сохранить", "Save"))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { renameTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (deleteTarget != null) {
                                val target = deleteTarget!!
                                AlertDialog(
                                    onDismissRequest = { deleteTarget = null },
                                    title = { Text(tr(appLang, "Удалить файл?", "Delete file?")) },
                                    text = { Text(tr(appLang, "«${target.name}» будет удалён на ПК безвозвратно.", "'${target.name}' will be permanently deleted on the PC.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            deleteRemoteItem(target)
                                            deleteTarget = null
                                        }) {
                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { deleteTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (showBatchDeleteConfirm) {
                                val targets = selectedItems()
                                AlertDialog(
                                    onDismissRequest = { showBatchDeleteConfirm = false },
                                    title = { Text(tr(appLang, "Удалить выбранное?", "Delete selected?")) },
                                    text = { Text(tr(appLang, "Будет удалено объектов: ${targets.size}. На ПК — безвозвратно.", "Objects to delete: ${targets.size}. Permanently removed on the PC.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            showBatchDeleteConfirm = false
                                            deleteSelectedRemote()
                                        }) {
                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showBatchDeleteConfirm = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (showCreateFolder) {
                                AlertDialog(
                                    onDismissRequest = { showCreateFolder = false },
                                    title = { Text(tr(appLang, "Новая папка", "New folder")) },
                                    text = {
                                        OutlinedTextField(
                                            value = newFolderName,
                                            onValueChange = { newFolderName = it },
                                            label = { Text(tr(appLang, "Имя папки", "Folder name")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val name = newFolderName.trim()
                                            if (name.isNotBlank()) {
                                                createFolderRemote(name)
                                            }
                                            showCreateFolder = false
                                        }) {
                                            Text(tr(appLang, "Создать", "Create"))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showCreateFolder = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (showMoveDialog) {
                                AlertDialog(
                                    onDismissRequest = { showMoveDialog = false },
                                    title = { Text(tr(appLang, "Переместить в папку…", "Move to folder…")) },
                                    text = {
                                        Column(
                                            modifier = Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                if (movePickerPath.isEmpty()) {
                                                    tr(appLang, "Папка телефона (корень)", "Phone folder (root)")
                                                } else {
                                                    "/$movePickerPath"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            if (movePickerPath.isNotEmpty()) {
                                                TextButton(onClick = {
                                                    movePickerPath = movePickerPath.substringBeforeLast('/', "")
                                                }) {
                                                    Text(tr(appLang, "↑ Наверх", "↑ Up"))
                                                }
                                            }
                                            if (moveFolderItems.isEmpty()) {
                                                Text(
                                                    tr(appLang, "Подпапок нет — эту папку можно выбрать кнопкой ниже.", "No subfolders — pick this folder with the button below."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            moveFolderItems.forEach { folder ->
                                                TextButton(onClick = { movePickerPath = folder.path }) {
                                                    Text("${folder.name} ›")
                                                }
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { moveTargetsTo(movePickerPath) }) {
                                            Text(tr(appLang, "Сюда переместить", "Move here"))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showMoveDialog = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                        }
                        BridgeScreen.CONTROL -> {
                            if (gamepadFullscreen) {
                                BackHandler {
                                    if (gamepadEditing) {
                                        cancelGamepadEdit()
                                    } else {
                                        gamepadFullscreen = false
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            if (gamepadEditing) tr(appLang, "Настройка раскладки", "Layout setup") else tr(appLang, "Геймпад", "Gamepad"),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (gamepadEditing) {
                                            OutlinedButton(onClick = { cancelGamepadEdit() }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Отмена", "Cancel"))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(onClick = { showSavePresetDialog = true }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Сохранить", "Save"))
                                            }
                                        } else {
                                            OutlinedButton(onClick = { startGamepadEdit() }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Редактировать", "Edit"))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            OutlinedButton(onClick = { gamepadFullscreen = false }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Выход", "Exit"))
                                            }
                                        }
                                    }
                                    val layout = activeGamepadLayout
                                    val u = layout.scale
                                    val controlsEnabled = !gamepadEditing
                                    val clusterAlpha = if (gamepadEditing) layout.opacity.coerceAtLeast(0.45f) else layout.opacity
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        val playW = maxWidth
                                        val playH = maxHeight
                                        val alphaFor: (String) -> Float = { id ->
                                            when {
                                                layout.isHidden(id) && gamepadEditing -> 0.15f
                                                layout.isHidden(id) -> 0f
                                                gamepadEditing -> layout.opacityFor(id).coerceAtLeast(0.35f)
                                                else -> layout.opacityFor(id)
                                            }
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.leftStickX, centerY = layout.leftStickY,
                                            width = 124.dp * u * layout.scaleFor("LSTICK"), height = 124.dp * u * layout.scaleFor("LSTICK"),
                                            editing = gamepadEditing, alphaValue = alphaFor("LSTICK"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("lstick", x, y) }
                                        ) {
                                            AnalogStick(
                                                offsetX = gpLX,
                                                offsetY = gpLY,
                                                deadzone = layout.deadzone,
                                                enabled = controlsEnabled && !layout.isHidden("LSTICK"),
                                                controlSize = 124.dp * u * layout.scaleFor("LSTICK"),
                                                knobSize = 52.dp * u * layout.scaleFor("LSTICK"),
                                                onChange = { x, y ->
                                                    gpLX = x; gpLY = y
                                                    sendGamepadState()
                                                },
                                                onRelease = {
                                                    gpLX = 0f; gpLY = 0f
                                                    sendGamepadState(force = true)
                                                }
                                            )
                                        }
                                        val dpadAllHidden = listOf("UP", "DOWN", "LEFT", "RIGHT").all { layout.isHidden(it) }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.dpadX, centerY = layout.dpadY,
                                            width = 52.dp * u, height = 52.dp * u,
                                            editing = gamepadEditing,
                                            alphaValue = if (dpadAllHidden && !gamepadEditing) 0f else clusterAlpha,
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("dpad", x, y) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp * u)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                            )
                                        }
                                        listOf("UP" to gpDup, "DOWN" to gpDdown, "LEFT" to gpDleft, "RIGHT" to gpDright).forEach { (id, pressed) ->
                                            val bs = 52.dp * u * layout.scaleFor(id)
                                            val (bcx, bcy) = buttonCenterFraction(layout, id, playW.value, playH.value, u)
                                            PlacedGamepadCluster(
                                                playWidth = playW, playHeight = playH,
                                                centerX = bcx, centerY = bcy,
                                                width = bs, height = bs,
                                                editing = gamepadEditing, alphaValue = alphaFor(id),
                                                onMove = { x, y -> draftGamepadLayout = layout.withButtonPosition(id, x, y) }
                                            ) {
                                                PadButton(buttonDisplayLabel(id), pressed, MaterialTheme.colorScheme.primary, Modifier.size(bs), ((if (id == "UP") 11f else 10f) * u * layout.scaleFor(id)).sp, enabled = controlsEnabled && !layout.isHidden(id)) { p ->
                                                    setPadButton(id, p)
                                                }
                                            }
                                        }
                                        listOf("LT", "RT", "LB", "RB", "BACK", "START").forEach { id ->
                                            val isMiddlePair = id == "BACK" || id == "START"
                                            val bw = (if (isMiddlePair) 56.dp else 64.dp) * u * layout.scaleFor(id)
                                            val bh = (if (isMiddlePair) 56.dp else 42.dp) * u * layout.scaleFor(id)
                                            val (bcx, bcy) = buttonCenterFraction(layout, id, playW.value, playH.value, u)
                                            PlacedGamepadCluster(
                                                playWidth = playW, playHeight = playH,
                                                centerX = bcx, centerY = bcy,
                                                width = bw, height = bh,
                                                editing = gamepadEditing, alphaValue = alphaFor(id),
                                                onMove = { x, y -> draftGamepadLayout = layout.withButtonPosition(id, x, y) }
                                            ) {
                                                PadButton(
                                                    buttonDisplayLabel(id),
                                                    padButtonState(id),
                                                    if (isMiddlePair) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary,
                                                    Modifier.size(width = bw, height = bh),
                                                    ((if (isMiddlePair) 10f else 13f) * u * layout.scaleFor(id)).sp,
                                                    enabled = controlsEnabled && !layout.isHidden(id)
                                                ) { p ->
                                                    setPadButton(id, p)
                                                }
                                            }
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.l3X, centerY = layout.l3Y,
                                            width = 54.dp * u * layout.scaleFor("L3"), height = 36.dp * u * layout.scaleFor("L3"),
                                            editing = gamepadEditing, alphaValue = alphaFor("L3"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("l3", x, y) }
                                        ) {
                                            PadButton(buttonDisplayLabel("L3"), gpL3, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(width = 54.dp * u * layout.scaleFor("L3"), height = 36.dp * u * layout.scaleFor("L3")), (11f * u * layout.scaleFor("L3")).sp, enabled = controlsEnabled && !layout.isHidden("L3")) { pressed ->
                                                setPadButton("L3", pressed)
                                            }
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.rightStickX, centerY = layout.rightStickY,
                                            width = 124.dp * u * layout.scaleFor("RSTICK"), height = 124.dp * u * layout.scaleFor("RSTICK"),
                                            editing = gamepadEditing, alphaValue = alphaFor("RSTICK"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("rstick", x, y) }
                                        ) {
                                            AnalogStick(
                                                offsetX = gpRX,
                                                offsetY = gpRY,
                                                deadzone = layout.deadzone,
                                                enabled = controlsEnabled && !layout.isHidden("RSTICK"),
                                                controlSize = 124.dp * u * layout.scaleFor("RSTICK"),
                                                knobSize = 52.dp * u * layout.scaleFor("RSTICK"),
                                                onChange = { x, y ->
                                                    gpRX = x; gpRY = y
                                                    sendGamepadState()
                                                },
                                                onRelease = {
                                                    gpRX = 0f; gpRY = 0f
                                                    sendGamepadState(force = true)
                                                }
                                            )
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.r3X, centerY = layout.r3Y,
                                            width = 54.dp * u * layout.scaleFor("R3"), height = 36.dp * u * layout.scaleFor("R3"),
                                            editing = gamepadEditing, alphaValue = alphaFor("R3"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("r3", x, y) }
                                        ) {
                                            PadButton(buttonDisplayLabel("R3"), gpR3, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(width = 54.dp * u * layout.scaleFor("R3"), height = 36.dp * u * layout.scaleFor("R3")), (11f * u * layout.scaleFor("R3")).sp, enabled = controlsEnabled && !layout.isHidden("R3")) { pressed ->
                                                setPadButton("R3", pressed)
                                            }
                                        }
                                        val abxyColors = mapOf(
                                            "Y" to MaterialTheme.colorScheme.error,
                                            "X" to MaterialTheme.colorScheme.primary,
                                            "B" to MaterialTheme.colorScheme.tertiary,
                                            "A" to MaterialTheme.colorScheme.secondary
                                        )
                                        listOf("Y", "X", "B", "A").forEach { id ->
                                            val bs = 64.dp * u * layout.scaleFor(id)
                                            val (bcx, bcy) = buttonCenterFraction(layout, id, playW.value, playH.value, u)
                                            PlacedGamepadCluster(
                                                playWidth = playW, playHeight = playH,
                                                centerX = bcx, centerY = bcy,
                                                width = bs, height = bs,
                                                editing = gamepadEditing, alphaValue = alphaFor(id),
                                                onMove = { x, y -> draftGamepadLayout = layout.withButtonPosition(id, x, y) }
                                            ) {
                                                PadButton(buttonDisplayLabel(id), padButtonState(id), abxyColors[id] ?: MaterialTheme.colorScheme.primary, Modifier.size(bs), (16f * u * layout.scaleFor(id)).sp, enabled = controlsEnabled && !layout.isHidden(id)) { p ->
                                                    setPadButton(id, p)
                                                }
                                            }
                                        }
                                    }
                                    if (gamepadEditing) {
                                        if (gamepadPanelCollapsed) {
                                            OutlinedButton(
                                                onClick = { gamepadPanelCollapsed = false },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp)
                                            ) {
                                                Text(tr(appLang, "Панель редактора", "Editor panel"))
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                                tonalElevation = 1.dp,
                                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(tr(appLang, "Размер ${kotlin.math.round(u * 100)}%", "Size ${kotlin.math.round(u * 100)}%"), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                            Slider(value = u, onValueChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(scale = v) } }, valueRange = 0.6f..1.5f)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(tr(appLang, "Прозрачность ${kotlin.math.round(layout.opacity * 100)}%", "Opacity ${kotlin.math.round(layout.opacity * 100)}%"), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                            Slider(value = layout.opacity, onValueChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(opacity = v) } }, valueRange = 0.3f..1f)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text("Deadzone ${kotlin.math.round(layout.deadzone * 100)}%", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                            Slider(value = layout.deadzone, onValueChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(deadzone = v) } }, valueRange = 0f..0.4f)
                                                        }
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Switch(
                                                            checked = layout.dpadAsStick,
                                                            onCheckedChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(dpadAsStick = v) } }
                                                        )
                                                        Text(tr(appLang, "D-Pad также двигает левый стик", "D-Pad also moves the left stick"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                         TextButton(onClick = { showButtonMapDialog = true }) { Text(tr(appLang, "Настроить кнопки", "Customize buttons")) }
                                                        TextButton(onClick = { draftGamepadLayout = draftGamepadLayout?.resetPositions() }) {
                                                            Text(tr(appLang, "Сброс позиций", "Reset positions"))
                                                        }
                                                        TextButton(onClick = { gamepadPanelCollapsed = true }) {
                                                            Text(tr(appLang, "Свернуть", "Collapse"))
                                                        }
                                                    }
                                                    Text(
                                                        tr(appLang, "Тяни каждую кнопку и стик по отдельности. «Сохранить» — в появившемся диалоге задай имя пресета.", "Drag each button and stick separately. 'Save' asks for the preset name in the dialog that appears."),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    }
                                    if (!gamepadEditing) {
                                        Text(
                                            tr(appLang, "Виртуальный геймпад на ПК получает всё в реальном времени, вибрация из игр — обратно на телефон. Выход — кнопка выше или системный назад.", "The virtual gamepad on the PC receives everything in real time, game vibration comes back to the phone. Exit — the button above or system Back."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(tr(appLang, "Управление ПК", "PC control"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                        Text(conn.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(tr(appLang, "Питание", "Power"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Button(
                                                    onClick = { powerConfirm = "shutdown" },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(painterResource(R.drawable.ic_power), contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Выкл", "Off"))
                                                }
                                                OutlinedButton(
                                                    onClick = { powerConfirm = "reboot" },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Рестарт", "Restart"))
                                                }
                                                OutlinedButton(
                                                    onClick = { powerConfirm = "suspend" },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(painterResource(R.drawable.ic_dark_mode), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Сон", "Sleep"))
                                                }
                                            }
                                            Text(
                                                tr(appLang, "Команды идут через sudo-правила ПК (poweroff / reboot / zzz) с задержкой 1.5 секунды.", "Commands go through the PC's sudo rules (poweroff / reboot / zzz) with a 1.5 second delay."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(tr(appLang, "Быстрые действия", "Quick actions"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                TextButton(onClick = { quickActionsHidden = !quickActionsHidden; prefs.edit().putBoolean("quick_actions_hidden", quickActionsHidden).apply() }) {
                                                    Text(if (quickActionsHidden) tr(appLang, "Показать", "Show") else tr(appLang, "Скрыть шорткаты", "Hide shortcuts"))
                                                }
                                            }
                                            if (!quickActionsHidden) {
                                                if (quickActions.isEmpty()) {
                                                    Text(tr(appLang, "Нет быстрых действий.", "No quick actions yet."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                } else {
                                                    quickActions.forEach { qa ->
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            Button(onClick = {
                                                                scope.launch {
                                                                    val c = connection ?: return@launch
                                                                    withContext(Dispatchers.IO) {
                                                                        runCatching {
                                                                            when (qa.type) {
                                                                                "app" -> PcClient(c.baseUrl, c.authHash).launchApp(qa.value)
                                                                                "command" -> PcClient(c.baseUrl, c.authHash).execCommand(qa.value)
                                                                                "keys" -> {
                                                                                    val parts = qa.value.split("+").map { it.trim() }.filter { it.isNotBlank() }
                                                                                    if (parts.isNotEmpty()) {
                                                                                        val main = parts.last()
                                                                                        val mods = parts.dropLast(1)
                                                                                        PcClient(c.baseUrl, c.authHash).sendKey(main, mods, "press")
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                                                Text(qa.title, maxLines = 1)
                                                            }
                                                            OutlinedButton(onClick = {
                                                                val next = quickActions.filterNot { it.id == qa.id }
                                                                quickActions = next
                                                                saveQuickActions(next)
                                                            }, shape = RoundedCornerShape(12.dp)) { Text("X") }
                                                        }
                                                    }
                                                }
                                                OutlinedButton(onClick = { showAddQuickAction = true }, shape = RoundedCornerShape(12.dp)) {
                                                    Text(tr(appLang, "Добавить действие", "Add action"))
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(tr(appLang, "Приложения и экран", "Apps and screen"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = {
                                                    scope.launch {
                                                        val c = connection ?: return@launch
                                                        val list = withContext(Dispatchers.IO) { runCatching { PcClient(c.baseUrl, c.authHash).listApps() }.getOrDefault(emptyList()) }
                                                        appsList = list
                                                        if (list.isEmpty()) toast(tr(appLang, "Список приложений пуст/недоступен", "App list empty/unavailable"))
                                                    }
                                                }, shape = RoundedCornerShape(12.dp)) { Text(tr(appLang, "Обновить", "Refresh")) }
                                                Button(onClick = { screen = BridgeScreen.SCREEN }, shape = RoundedCornerShape(12.dp)) { Text("Remote-Screen") }
                                            }
                                            Text(tr(appLang, "Топ-10 часто используемых приложений на ПК за день", "Top 10 most used PC apps today"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (appsList.isNotEmpty()) {
                                                appsList.take(10).forEach { appItem ->
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Text(appItem.name, modifier = Modifier.weight(1f), maxLines = 1)
                                                        OutlinedButton(onClick = {
                                                            scope.launch {
                                                                val c = connection ?: return@launch
                                                                withContext(Dispatchers.IO) { runCatching { PcClient(c.baseUrl, c.authHash).launchApp(appItem.id) } }
                                                            }
                                                        }, shape = RoundedCornerShape(12.dp)) { Text(tr(appLang, "Открыть", "Open")) }
                                                    }
                                                }
                                            } else {
                                                Text(tr(appLang, "Нажми «Обновить список», чтобы выбрать приложение.", "Tap Refresh list to load apps."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(tr(appLang, "Медиа", "Media"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                IconButton(onClick = { loadMediaState() }) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить состояние", "Refresh state"), tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                            val currentPlayer = mediaState.players.firstOrNull { it.status == "Playing" }
                                                ?: mediaState.players.firstOrNull()
                                            if (currentPlayer == null) {
                                                Text(
                                                    tr(appLang, "На ПК сейчас ничего не играет. Запусти плеер (mpv, браузер, музыкальный плеер с MPRIS) — состояние появится здесь само.", "Nothing is playing on the PC right now. Launch a player (mpv, browser, an MPRIS music player) — the state will appear here by itself."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        currentPlayer.title.ifBlank { tr(appLang, "Без названия", "Untitled") },
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2
                                                    )
                                                    val artistAlbum = listOf(currentPlayer.artist, currentPlayer.album)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" — ")
                                                    if (artistAlbum.isNotBlank()) {
                                                        Text(
                                                            artistAlbum,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            when (currentPlayer.status) {
                                                                "Playing" -> tr(appLang, "Играет", "Playing")
                                                                "Paused" -> tr(appLang, "Пауза", "Paused")
                                                                "Stopped" -> tr(appLang, "Остановлено", "Stopped")
                                                                else -> currentPlayer.status
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (currentPlayer.status == "Playing") {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        if (mediaState.players.size > 1) {
                                                            Text(
                                                                tr(appLang, "плееров на ПК: ${mediaState.players.size}", "players on PC: ${mediaState.players.size}"),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    if (currentPlayer.lengthUs > 0L) {
                                                        val totalSec = (currentPlayer.lengthUs / 1_000_000f).coerceAtLeast(0f)
                                                        val positionSec = (currentPlayer.positionUs / 1_000_000f).coerceIn(0f, totalSec)
                                                        val rateSafe = if (currentPlayer.rate > 0f) currentPlayer.rate.coerceIn(0.25f, 4f) else 1f
                                                        val advanceSec = if (currentPlayer.status == "Playing") {
                                                            ((mediaNowMs - mediaStateAtMs).coerceAtLeast(0L) / 1000f) * rateSafe
                                                        } else {
                                                            0f
                                                        }
                                                        val effectiveSeek = (seekDragSeconds ?: (positionSec + advanceSec)).coerceIn(0f, totalSec)
                                                        Slider(
                                                            value = effectiveSeek,
                                                            onValueChange = { dragged -> seekDragSeconds = dragged },
                                                            onValueChangeFinished = {
                                                                val v = seekDragSeconds
                                                                seekDragSeconds = null
                                                                if (v != null) seekNow(v)
                                                            },
                                                            valueRange = 0f..totalSec,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                formatDurationUs((effectiveSeek * 1_000_000f).toLong()),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                formatDurationUs(currentPlayer.lengthUs),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                OutlinedButton(onClick = { mediaAction("play-pause") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Play/Pause", fontSize = 13.sp)
                                                }
                                                OutlinedButton(onClick = { mediaAction("previous") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Назад", "Back"))
                                                }
                                                OutlinedButton(onClick = { mediaAction("next") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Вперёд", "Next"))
                                                }
                                            }
                                            val effectiveVolume = (volumeDragValue ?: mediaState.volume).coerceIn(0f, 1f)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(
                                                    painterResource(R.drawable.ic_volume_down),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Slider(
                                                    value = effectiveVolume,
                                                    onValueChange = { dragged ->
                                                        volumeDragValue = dragged
                                                        val nowMs = System.currentTimeMillis()
                                                        if (nowMs - lastVolumeSendAt >= 120L) {
                                                            lastVolumeSendAt = nowMs
                                                            setVolumeNow(dragged.coerceIn(0f, 1f), notify = false)
                                                        }
                                                    },
                                                    onValueChangeFinished = {
                                                        val v = volumeDragValue
                                                        volumeDragValue = null
                                                        lastVolumeSendAt = 0L
                                                        if (v != null) {
                                                            setVolumeNow(v.coerceIn(0f, 1f))
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(onClick = { setMutedNow(!mediaState.muted) }) {
                                                    Icon(
                                                        painterResource(R.drawable.ic_volume_mute),
                                                        contentDescription = if (mediaState.muted) tr(appLang, "Включить звук", "Unmute") else tr(appLang, "Заглушить", "Mute"),
                                                        tint = if (mediaState.muted) {
                                                            MaterialTheme.colorScheme.error
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        }
                                                    )
                                                }
                                            }
                                            Text(
                                                tr(appLang, "Громкость: ${kotlin.math.round(effectiveVolume * 100f)}%", "Volume: ${kotlin.math.round(effectiveVolume * 100f)}%") + if (mediaState.muted) tr(appLang, " (заглушено)", " (muted)") else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                tr(appLang, "Состояние, позиция и громкость обновляются каждую секунду, пока открыт раздел. Громкость применяется на ПК прямо во время движения ползунка.", "State, position and volume refresh every second while this section is open. Volume is applied on the PC right while the slider moves."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(tr(appLang, "Геймпад", "Gamepad"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                tr(appLang, "Полноэкранный контроллер: два стика, D-Pad, кнопки ABXY, LT/RT/LB/RB, Select/Start. На ПК появляется как настоящий виртуальный геймпад и работает в играх в реальном времени. Вибрация из игр приходит обратно на телефон.", "Fullscreen controller: two sticks, D-Pad, ABXY buttons, LT/RT/LB/RB, Select/Start. On the PC it appears as a real virtual gamepad and works in games in real time. Game vibration comes back to the phone."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(tr(appLang, "Пресет раскладки", "Layout preset"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                (builtinLayouts + customGamepadLayouts).forEach { layoutItem ->
                                                    FilterChip(
                                                        selected = gamepadPresetId == layoutItem.id,
                                                        onClick = { selectGamepadLayout(layoutItem.id) },
                                                        label = { Text(presetDisplayName(layoutItem, appLang)) }
                                                    )
                                                }
                                            }
                                            if (selectedGamepadLayout.custom) {
                                                TextButton(onClick = { deletePresetTarget = selectedGamepadLayout }) {
                                                    Text(tr(appLang, "Удалить пресет «${selectedGamepadLayout.name}»", "Delete preset '${selectedGamepadLayout.name}'"), color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            Text(
                                                tr(appLang, "Свой пресет: открой геймпад, нажми «Редактировать», перетащи блоки кнопок и стики, настрой размер, прозрачность и мёртвую зону — и сохрани под своим именем.", "Your own preset: open the gamepad, tap Edit, drag the button blocks and sticks, set size, opacity and deadzone — and save it under your own name."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = {
                                                    resetGamepadState()
                                                    gamepadFullscreen = true
                                                },
                                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Icon(painterResource(R.drawable.ic_gamepad), contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(tr(appLang, "Во весь экран", "Fullscreen"), fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    gamepadFullscreen = true
                                                    startGamepadEdit()
                                                },
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Text(tr(appLang, "Настроить свой пресет", "Customize my preset"))
                                            }
                                        }
                                    }
                                }
                            }
                            if (powerConfirm != null) {
                                val action = powerConfirm!!
                                AlertDialog(
                                    onDismissRequest = { powerConfirm = null },
                                    title = {
                                        Text(
                                            when (action) {
                                                "shutdown" -> tr(appLang, "Выключить ПК?", "Turn off PC?")
                                                "reboot" -> tr(appLang, "Перезагрузить ПК?", "Restart PC?")
                                                else -> tr(appLang, "Усыпить ПК?", "Put PC to sleep?")
                                            }
                                        )
                                    },
                                    text = { Text(tr(appLang, "Действие выполнится через 1.5 секунды, соединение с ПК оборвётся.", "The action runs in 1.5 seconds; the connection to the PC will drop.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            powerConfirm = null
                                            powerAction(action)
                                        }) {
                                            Text(tr(appLang, "Подтвердить", "Confirm"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { powerConfirm = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            }
                            if (showAddQuickAction) {
                                LaunchedEffect(showAddQuickAction, newQaType) {
                                    if (showAddQuickAction && newQaType == "app" && allAppsForPicker.isEmpty()) {
                                        val c = connection ?: return@LaunchedEffect
                                        val list = withContext(Dispatchers.IO) { runCatching { PcClient(c.baseUrl, c.authHash).listApps(all = true) }.getOrDefault(emptyList()) }
                                        if (list.isNotEmpty()) allAppsForPicker = list
                                    }
                                }
                                AlertDialog(
                                    onDismissRequest = { showAddQuickAction = false },
                                    title = { Text(tr(appLang, "Новое быстрое действие", "New quick action")) },
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(value = newQaTitle, onValueChange = { newQaTitle = it }, label = { Text(tr(appLang, "Название", "Title")) }, singleLine = true)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FilterChip(selected = newQaType == "app", onClick = { newQaType = "app" }, label = { Text(tr(appLang, "Приложение", "App")) })
                                                FilterChip(selected = newQaType == "keys", onClick = { newQaType = "keys" }, label = { Text(tr(appLang, "Клавиши", "Keys")) })
                                                FilterChip(selected = newQaType == "command", onClick = { newQaType = "command" }, label = { Text(tr(appLang, "Команда", "Command")) })
                                            }
                                            if (newQaType == "app") {
                                                Text(tr(appLang, "Выбери приложение из списка ПК:", "Pick an app from PC list:"), style = MaterialTheme.typography.bodySmall)
                                                if (allAppsForPicker.isEmpty()) {
                                                    Text(tr(appLang, "Список пуст — обнови/подожди подключение.", "List empty — refresh/wait for connection."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                } else {
                                                    Column(modifier = Modifier.height(220.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        allAppsForPicker.forEach { appItem ->
                                                            val selected = newQaValue == appItem.id
                                                            FilterChip(
                                                                selected = selected,
                                                                onClick = {
                                                                    newQaValue = appItem.id
                                                                    newQaAppName = appItem.name
                                                                    if (newQaTitle.isBlank()) newQaTitle = appItem.name
                                                                },
                                                                label = { Text(appItem.name, maxLines = 1) }
                                                            )
                                                        }
                                                    }
                                                }
                                            } else if (newQaType == "keys") {
                                                OutlinedTextField(value = newQaValue, onValueChange = { newQaValue = it }, label = { Text(tr(appLang, "Комбо, напр. ctrl+alt+t", "Combo, e.g. ctrl+alt+t")) }, singleLine = true)
                                            } else {
                                                OutlinedTextField(value = newQaValue, onValueChange = { newQaValue = it }, label = { Text(tr(appLang, "Команда терминала", "Terminal command")) })
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val value = newQaValue.trim()
                                            val title = newQaTitle.trim().ifBlank { if (newQaType == "app") newQaAppName.trim().ifBlank { value.take(30) } else value.take(30) }
                                            if (title.isNotBlank() && value.isNotBlank()) {
                                                val next = quickActions + QuickAction(title = title, type = newQaType, value = value, appName = if (newQaType == "app") newQaAppName else "")
                                                quickActions = next
                                                saveQuickActions(next)
                                            }
                                            newQaTitle = ""; newQaValue = ""; newQaType = "app"; newQaAppName = ""; showAddQuickAction = false
                                        }) { Text(tr(appLang, "Сохранить", "Save")) }
                                    },
                                    dismissButton = { TextButton(onClick = { showAddQuickAction = false }) { Text(tr(appLang, "Отмена", "Cancel")) } }
                                )
                            }
                            if (showSavePresetDialog) {
                                AlertDialog(
                                    onDismissRequest = { showSavePresetDialog = false },
                                    title = { Text(tr(appLang, "Сохранить пресет", "Save preset")) },
                                    text = {
                                        OutlinedTextField(
                                            value = presetNameDraft,
                                            onValueChange = { presetNameDraft = it },
                                            label = { Text(tr(appLang, "Имя пресета", "Preset name")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { saveDraftGamepadLayout() }) { Text(tr(appLang, "Сохранить", "Save")) }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showSavePresetDialog = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (deletePresetTarget != null) {
                                val target = deletePresetTarget!!
                                AlertDialog(
                                    onDismissRequest = { deletePresetTarget = null },
                                    title = { Text(tr(appLang, "Удалить пресет?", "Delete preset?")) },
                                    text = { Text(tr(appLang, "Пресет «${target.name}» будет удалён.", "Preset '${target.name}' will be deleted.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            persistCustomGamepadLayouts(customGamepadLayouts.filter { it.id != target.id })
                                            if (gamepadPresetId == target.id) {
                                                selectGamepadLayout("standard")
                                            }
                                            deletePresetTarget = null
                                        }) {
                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { deletePresetTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (showButtonMapDialog && gamepadEditing) {
                                val draftLayout = draftGamepadLayout
                                if (draftLayout != null) {
                                    ButtonMappingDialog(
                                        layout = draftLayout,
                                        onLayoutChange = { draftGamepadLayout = it },
                                        onDismiss = { showButtonMapDialog = false },
                                        lang = appLang
                                    )
                                }
                            }
                        }
                        BridgeScreen.NOTES -> {
                            BackHandler(enabled = notesEditing && !noteDeleteConfirm && !noteDiscardConfirm && noteAttachmentDeleteTarget == null && viewingAttachment == null) {
                                requestExitNoteEditor()
                            }
                            LaunchedEffect(viewingAttachment?.id, viewingNoteId) {
                                val att = viewingAttachment
                                val nid = viewingNoteId
                                if (att != null && nid != null && att.contentType.startsWith("image/")) {
                                    try {
                                        viewingBitmap = withContext(Dispatchers.IO) {
                                            decodeSampledBytes(PcClient(conn.baseUrl, conn.authHash).noteAttachmentBytes(nid, att.id), 1080)
                                        }
                                    } catch (e: Exception) {
                                        viewingBitmap = null
                                    }
                                } else {
                                    viewingBitmap = null
                                }
                            }
                            if (notesEditing) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    item {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            IconButton(onClick = { requestExitNoteEditor() }) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(appLang, "Назад", "Back"))
                                            }
                                            Text(
                                                if (selectedNoteId == null) tr(appLang, "Новая заметка", "New note") else tr(appLang, "Заметка", "Note"),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    item {
                                        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                OutlinedTextField(
                                                    value = noteTitle,
                                                    onValueChange = { noteTitle = it },
                                                    label = { Text(tr(appLang, "Заголовок", "Title")) },
                                                    placeholder = { Text(tr(appLang, "Если пусто — возьмём первую строку текста", "If empty, the first line of text is used")) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    maxLines = 2,
                                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                                )
                                                OutlinedTextField(
                                                    value = noteText,
                                                    onValueChange = { noteText = it },
                                                    label = { Text(tr(appLang, "Текст", "Text")) },
                                                    placeholder = { Text(tr(appLang, "Текст заметки…", "Note text…")) },
                                                    modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp),
                                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                                )
                                                val wordCount = if (noteText.isBlank()) 0 else noteText.trim().split(Regex("\\s+")).size
                                                Text(
                                                    tr(appLang, "$wordCount слов • ${noteText.length} симв.", "$wordCount words • ${noteText.length} chars"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                OutlinedTextField(
                                                    value = noteTagsText,
                                                    onValueChange = { noteTagsText = it },
                                                    label = { Text(tr(appLang, "Теги через запятую", "Tags separated by commas")) },
                                                    placeholder = { Text(tr(appLang, "работа, дом, идея", "work, home, idea")) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                                                )
                                                SwitchRow(
                                                    title = tr(appLang, "Закреплённая", "Pinned"),
                                                    subtitle = tr(appLang, "Показывать первой в списке заметок", "Show first in the notes list"),
                                                    checked = notePinned,
                                                    onCheckedChange = { notePinned = it }
                                                )
                                                SwitchRow(
                                                    title = tr(appLang, "В архиве", "Archived"),
                                                    subtitle = tr(appLang, "Скрыта из обычного списка, найти можно через фильтр архива", "Hidden from the regular list; find it with the archive filter"),
                                                    checked = noteArchived,
                                                    onCheckedChange = { noteArchived = it }
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Button(
                                                        onClick = { saveCurrentNote() },
                                                        enabled = busyMessage == null && (noteTitle.isNotBlank() || noteText.isNotBlank()),
                                                        modifier = Modifier.weight(1f).height(52.dp),
                                                        shape = RoundedCornerShape(16.dp)
                                                    ) {
                                                        Text(tr(appLang, "Сохранить", "Save"), fontWeight = FontWeight.Bold)
                                                    }
                                                    if (selectedNoteId != null) {
                                                        OutlinedButton(
                                                            onClick = { noteDeleteConfirm = true },
                                                            modifier = Modifier.height(52.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            val stamp = "\n---\n" +
                                                                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date()) + "\n"
                                                            noteText += stamp
                                                        },
                                                        modifier = Modifier.weight(1f).height(48.dp),
                                                        shape = RoundedCornerShape(16.dp)
                                                    ) {
                                                        Text(tr(appLang, "Вставить время", "Insert time"))
                                                    }
                                                    if (selectedNoteId != null) {
                                                        OutlinedButton(
                                                            onClick = { duplicateCurrentNote() },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Text(tr(appLang, "Дублировать", "Duplicate"))
                                                        }
                                                    }
                                                }
                                                Text(tr(appLang, "Вложения", "Attachments"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                val currentNote = notes.firstOrNull { it.id == selectedNoteId }
                                                if (selectedNoteId == null) {
                                                    Text(
                                                        tr(appLang, "Сначала сохрани заметку — потом можно прикреплять фото и файлы.", "Save the note first — then you can attach photos and files."),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    if (currentNote?.attachments.isNullOrEmpty()) {
                                                        Text(
                                                            tr(appLang, "Нет вложений.", "No attachments."),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    } else {
                                                        currentNote!!.attachments.forEach { att ->
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                Icon(
                                                                    painterResource(
                                                                        if (att.contentType.startsWith("image/")) R.drawable.ic_image else R.drawable.ic_description
                                                                    ),
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(26.dp),
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(att.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                                    Text(
                                                                        formatSize(att.size, appLang),
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                                TextButton(onClick = { openAttachmentForView(selectedNoteId!!, att) }) {
                                                                    Text(tr(appLang, "Открыть", "Open"))
                                                                }
                                                                IconButton(onClick = { noteAttachmentDeleteTarget = att }) {
                                                                    Icon(Icons.Filled.Delete, contentDescription = tr(appLang, "Удалить вложение", "Delete attachment"), tint = MaterialTheme.colorScheme.error)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        OutlinedButton(
                                                            onClick = { notePhotoPicker.launch("image/*") },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Icon(painterResource(R.drawable.ic_image), contentDescription = null)
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(tr(appLang, "Фото", "Photo"))
                                                        }
                                                        OutlinedButton(
                                                            onClick = { noteFilePicker.launch("*/*") },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Icon(painterResource(R.drawable.ic_description), contentDescription = null)
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(tr(appLang, "Файл", "File"))
                                                        }
                                                    }
                                                }
                                                Text(
                                                    tr(appLang, "Хранится на ПК (${conn.baseUrl}/notes) — тот же адрес открой в браузере на компьютере, чтобы править заметку с ПК.", "Stored on PC (${conn.baseUrl}/notes) — open the same address in a browser on the computer to edit the note from the PC."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                if (noteDeleteConfirm) {
                                    AlertDialog(
                                        onDismissRequest = { noteDeleteConfirm = false },
                                        title = { Text(tr(appLang, "Удалить заметку?", "Delete note?")) },
                                        text = { Text(tr(appLang, "Заметка удалится и на телефоне, и на ПК.", "The note will be deleted on the phone and on the PC.")) },
                                        confirmButton = {
                                            TextButton(onClick = { deleteCurrentNote() }) {
                                                Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { noteDeleteConfirm = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                        }
                                    )
                                }
                                if (noteDiscardConfirm) {
                                    AlertDialog(
                                        onDismissRequest = { noteDiscardConfirm = false },
                                        title = { Text(tr(appLang, "Есть несохранённые изменения", "Unsaved changes")) },
                                        text = { Text(tr(appLang, "Выйти без сохранения? Изменения пропадут.", "Leave without saving? Changes will be lost.")) },
                                        confirmButton = {
                                            TextButton(onClick = {
                                                noteDiscardConfirm = false
                                                notesEditing = false
                                            }) {
                                                Text(tr(appLang, "Не сохранять", "Discard"), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { noteDiscardConfirm = false }) { Text(tr(appLang, "Продолжить править", "Keep editing")) }
                                        }
                                    )
                                }
                                if (noteAttachmentDeleteTarget != null) {
                                    val att = noteAttachmentDeleteTarget!!
                                    AlertDialog(
                                        onDismissRequest = { noteAttachmentDeleteTarget = null },
                                        title = { Text(tr(appLang, "Удалить вложение?", "Delete attachment?")) },
                                        text = { Text(tr(appLang, "${att.name} удалится из заметки на телефоне и на ПК.", "${att.name} will be removed from the note on the phone and on the PC.")) },
                                        confirmButton = {
                                            TextButton(onClick = { deleteAttachment(att) }) {
                                                Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { noteAttachmentDeleteTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                        }
                                    )
                                }
                                if (viewingAttachment != null) {
                                    val att = viewingAttachment!!
                                    val isImage = att.contentType.startsWith("image/")
                                    AlertDialog(
                                        onDismissRequest = {
                                            viewingAttachment = null
                                            viewingBitmap = null
                                        },
                                        title = { Text(att.name, maxLines = 2) },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                if (isImage) {
                                                    val bmp = viewingBitmap
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = att.name,
                                                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                                                            contentScale = ContentScale.Fit
                                                        )
                                                    } else {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                                            Text(tr(appLang, "Загружаю картинку с ПК…", "Loading image from PC…"))
                                                        }
                                                    }
                                                } else {
                                                    Text(tr(appLang, "Файл можно скачать и открыть системным приложением.", "The file can be downloaded and opened with the system app."))
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            if (isImage) {
                                                TextButton(onClick = {
                                                    viewingAttachment = null
                                                    viewingBitmap = null
                                                }) { Text(tr(appLang, "Закрыть", "Close")) }
                                            } else {
                                                TextButton(onClick = {
                                                    val nid = viewingNoteId
                                                    viewingAttachment = null
                                                    viewingBitmap = null
                                                    if (nid != null) openAttachmentFile(nid, att)
                                                }) { Text(tr(appLang, "Открыть файл", "Open file")) }
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = {
                                                viewingAttachment = null
                                                viewingBitmap = null
                                            }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                        }
                                    )
                                }
                            } else {
                                val filteredNotes = notes.filter { note ->
                                    if (!showArchivedNotes && note.archived) {
                                        false
                                    } else if (notesSearch.isBlank()) {
                                        true
                                    } else {
                                        note.title.contains(notesSearch, ignoreCase = true) ||
                                            note.text.contains(notesSearch, ignoreCase = true) ||
                                            note.tags.any { it.contains(notesSearch, ignoreCase = true) }
                                    }
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tr(appLang, "Заметки", "Notes"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                tr(appLang, "${conn.baseUrl}/notes — править с ПК в браузере", "${conn.baseUrl}/notes — edit from PC in a browser"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                    item {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = notesSearch,
                                                onValueChange = { notesSearch = it },
                                                label = { Text(tr(appLang, "Поиск по заметкам", "Search notes")) },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                            IconButton(onClick = { loadNotes() }) {
                                                Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить", "Update"), tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    item {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = showArchivedNotes,
                                                onClick = { showArchivedNotes = !showArchivedNotes },
                                                label = { Text(tr(appLang, "Показать архивные", "Show archived")) }
                                            )
                                        }
                                    }
                                    item {
                                        Button(
                                            onClick = { startNewNote() },
                                            modifier = Modifier.fillMaxWidth().height(52.dp),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text(tr(appLang, tr(appLang, "Новая заметка", "New note"), "New note"), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (filteredNotes.isEmpty()) {
                                        item {
                                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        if (notes.isEmpty()) tr(appLang, "Заметок пока нет", "No notes yet") else tr(appLang, "Ничего не найдено", "Nothing found"),
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        tr(appLang, "Создай первую кнопкой выше или напиши заметку на ПК: ${conn.baseUrl}/notes", "Create the first one with the button above, or write a note on the PC: ${conn.baseUrl}/notes"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    items(filteredNotes, key = { it.id }) { note ->
                                        Surface(
                                            onClick = { openNoteEditor(note) },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Icon(
                                                    painterResource(R.drawable.ic_description),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(30.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        note.title.ifBlank { tr(appLang, "Без названия", "Untitled") },
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2
                                                    )
                                                    val preview = note.text.replace('\n', ' ').trim()
                                                    if (preview.isNotBlank()) {
                                                        Text(
                                                            preview,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2
                                                        )
                                                    }
                                                    if (note.pinned) {
                                                        Text(
                                                            tr(appLang, "Закреплено", "Pinned"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    if (note.tags.isNotEmpty()) {
                                                        Text(
                                                            note.tags.joinToString(" ") { "#$it" },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    if (note.attachments.isNotEmpty()) {
                                                        Text(
                                                            tr(appLang, "Вложений: ${note.attachments.size}", "Attachments: ${note.attachments.size}"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (note.archived) {
                                                        Text(
                                                            tr(appLang, "В архиве", "Archived"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Text(
                                                    formatDate(note.updatedAt),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        BridgeScreen.TERMINAL -> {
                            TerminalScreen(
                                conn = conn,
                                appLang = appLang,
                                busyMessage = busyMessage,
                                terminalSessions = terminalSessions,
                                selectedTerminalId = selectedTerminalId,
                                terminalOutput = terminalOutput,
                                terminalInput = terminalInput,
                                onTerminalInputChange = { terminalInput = it },
                                onTerminalOutputClear = { terminalOutput = "" },
                                onCreateSession = { createTerminalSession() },
                                onCloseSession = { closeSelectedTerminal() },
                                onSelectSession = { selectTerminalSession(it) },
                                onSendData = { sendTerminalData(it) }
                            )
                        }
                        BridgeScreen.MONITOR -> {
                            MonitorScreenContent(
                                conn = conn,
                                monitorData = monitorData,
                                cpuHistory = cpuHistory.toList(),
                                memHistory = memHistory.toList(),
                                appLang = appLang
                            )
                        }
                        BridgeScreen.UPDATES -> {
                            UpdatesScreen(
                                appLang = appLang,
                                currentVersionName = currentVersionName,
                                currentBuild = currentBuild,
                                updateState = updateState,
                                updatesServerInfo = updatesServerInfo,
                                updateCheckEnabled = updateCheckEnabled,
                                onRecheck = { checkForUpdates(true) },
                                onDownload = { downloadUpdate() },
                                onInstall = { installDownloadedUpdate() },
                                onOpenSettings = { screen = BridgeScreen.SETTINGS }
                            )
                        }
                        BridgeScreen.CREDITS -> {
                            CreditsScreen(
                                appLang = appLang,
                                currentVersionName = currentVersionName,
                                currentBuild = currentBuild
                            )
                        }
                        BridgeScreen.SCREEN -> {
                            ScreenRemoteScreen(
                                conn = conn,
                                appLang = appLang,
                                onBackToControl = { screen = BridgeScreen.CONTROL }
                            )
                        }
                        BridgeScreen.CLIPBOARD -> {
                            ClipboardScreenContent(
                                conn = conn,
                                appLang = appLang,
                                clipboardSyncMode = clipboardSyncMode,
                                onModeChange = { setClipboardSyncMode(it) },
                                pcClipboardPreview = pcClipboardPreview,
                                phoneClipboardPreview = phoneClipboardPreview,
                                pendingPcClipboard = pendingPcClipboard,
                                onSendPhoneToPc = { sendClipboardNow() },
                                onSendPcToPhone = { sendPcClipboardToPhone() },
                                onRefresh = { refreshClipboardPreviews() },
                                onOpenSettings = { screen = BridgeScreen.SETTINGS },
                                onApplyPending = { applyPendingPcClipboard() },
                                onDismissPending = { dismissPendingPcClipboard() }
                            )
                        }
                        BridgeScreen.SETTINGS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    SettingsSection(
                                        conn = conn,
                                        themeMode = themeMode,
                                        onTheme = { setTheme(it) },
                                        hasBackground = hasBackground,
                                        onPickBackground = { backgroundPicker.launch(arrayOf("image/*")) },
                                        onClearBackground = { clearBackground() },
                                        notifToPc = notifToPc,
                                        onNotifToPc = { setNotifToPc(it) },
                                        notifFromPc = notifFromPc,
                                        onNotifFromPc = { setNotifFromPc(it) },
                                        listenerGranted = listenerGranted,
                                        onOpenListenerSettings = { openListenerSettings() },
                                        onRefreshPermissions = { refreshPermissions() },
                                        notifPermGranted = notifPermGranted,
                                        onRequestNotifPermission = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                        onTestNotifyToPc = { testNotifyToPc() },
                                        onTestNotifyToPhone = { testNotifyToPhone() },
                                        onOpenClipboardSection = { screen = BridgeScreen.CLIPBOARD; refreshClipboardPreviews() },
                        backgroundEnabled = backgroundEnabled,
                        onBackgroundEnabled = { setBackgroundEnabled(it) },
                        boundName = savedName,
                        boundNick = savedNick.ifBlank { savedName },
                        appLang = appLang,
                        mediaPollSec = mediaPollSec,
                        onMediaPollSec = { setMediaPollSec(it) },
                        monitorPollSec = monitorPollSec,
                        onMonitorPollSec = { setMonitorPollSec(it) },
                        foregroundPollSec = foregroundPollSec,
                        onForegroundPollSec = { setForegroundPollSec(it) },
                        terminalPollSec = terminalPollSec,
                        onTerminalPollSec = { setTerminalPollSec(it) },
                        interactionPreset = interactionPreset,
                        onPreset = { applyPreset(it) },
                        updateCheckEnabled = updateCheckEnabled,
                        onUpdateCheckEnabled = { setUpdateCheckEnabled(it) },
                        updateWifiOnly = updateWifiOnly,
                        onUpdateWifiOnly = { setUpdateWifiOnly(it) },
                        startMenuEnabled = startMenuEnabled,
                        onStartMenuEnabled = { setStartMenuEnabled(it) },
                        showUpdateBadge = showUpdateBadge,
                        onShowUpdateBadge = { setShowUpdateBadge(it) },
                        onOpenUpdates = { screen = BridgeScreen.UPDATES },
                        debugLoggingEnabled = debugLoggingEnabled,
                        onDebugLoggingEnabled = { setDebugLoggingEnabled(it) },
                        motionBlurEnabled = motionBlurEnabled,
                        onMotionBlurEnabled = { setMotionBlurEnabled(it) }
                                    )
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tr(appLang, "Разделы бокового меню", "Drawer sections"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                tr(appLang, "Порядок и видимость разделов. Credits всегда последний и не скрывается.", "Order and visibility of sections. Credits is always last and cannot be hidden."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            for (section in menuOrder) {
                                                val sectionIndex = menuOrder.indexOf(section)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                SectionIcon(section, Modifier.size(22.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                        Text(sectionLabel(section, appLang))
                                                        if (section in DEV_MENU_SECTIONS) {
                                                            Text(tr(appLang, "Для разработчиков", "For developers"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                        }
                                                }
                                                IconButton(
                                                onClick = {
                                                    if (sectionIndex > 0) {
                                                        menuOrder = menuOrder.toMutableList().also { val moved = it.removeAt(sectionIndex); it.add(sectionIndex - 1, moved) }
                                                        persistMenuPrefs()
                                                    }
                                                },
                                                enabled = sectionIndex > 0
                                            ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr(appLang, "Выше", "Up")) }
                                                IconButton(
                                                onClick = {
                                                    if (sectionIndex < menuOrder.lastIndex) {
                                                        menuOrder = menuOrder.toMutableList().also { val moved = it.removeAt(sectionIndex); it.add(sectionIndex + 1, moved) }
                                                        persistMenuPrefs()
                                                    }
                                                },
                                                enabled = sectionIndex < menuOrder.lastIndex
                                            ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr(appLang, "Ниже", "Down")) }
                                                Switch(
                                                checked = section !in menuHidden,
                                                onCheckedChange = { on ->
                                                    menuHidden = if (on) menuHidden - section else menuHidden + section
                                                    persistMenuPrefs()
                                                }
                                                )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                SectionIcon(BridgeScreen.UPDATES, Modifier.size(22.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                Text(sectionLabel(BridgeScreen.UPDATES, appLang))
                                                Text(tr(appLang, "Всегда предпоследний, перемещать нельзя", "Always second-to-last, cannot be moved"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Switch(
                                                checked = BridgeScreen.UPDATES !in menuHidden,
                                                onCheckedChange = { on ->
                                                    menuHidden = if (on) menuHidden - BridgeScreen.UPDATES else menuHidden + BridgeScreen.UPDATES
                                                    persistMenuPrefs()
                                                }
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                SectionIcon(BridgeScreen.CREDITS, Modifier.size(22.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                Text("Credits")
                                                Text(tr(appLang, "Всегда последний, скрыть нельзя", "Always last, cannot be hidden"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(tr(appLang, "Компьютер", "Computer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(6.dp))
                                            InfoRow(tr(appLang, "Имя", "Name"), conn.info.name)
                                            InfoRow(tr(appLang, "Адрес", "Address"), conn.baseUrl)
                                            InfoRow(tr(appLang, "Версия сервера", "Server version"), conn.info.version.toString())
                                            InfoRow(tr(appLang, "APK в папке", "APKs in folder"), conn.info.apkCount.toString())
                                            InfoRow(tr(appLang, "Файлов в общей папке", "Files in shared folder"), conn.info.shareCount.toString())
                                            InfoRow(tr(appLang, "Свободно на диске", "Free disk space"), formatSize(conn.info.diskFree, appLang))
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tr(appLang, "Папки на ПК", "Folders on PC"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("APK:      ${conn.info.apkDir}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                            Text(tr(appLang, "Файлы:    ${conn.info.shareDir}", "Files:    ${conn.info.shareDir}"), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                            Text(tr(appLang, "Входящие: ${conn.info.inboxDir}", "Incoming: ${conn.info.inboxDir}"), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                item {
                                    Button(onClick = { checkConnection() }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)) {
                                        Text(tr(appLang, "Проверить связь", "Check connection"), fontWeight = FontWeight.Bold)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            connection = null
                                            apks = emptyList()
                                            files = emptyList()
                                            currentPath = ""
                                            notes = emptyList()
                                            notesEditing = false
                                            selectedNoteId = null
                                            noteTitle = ""
                                            noteText = ""
                                            screen = BridgeScreen.HOME
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(tr(appLang, "Отключиться / сменить ПК", "Disconnect / switch PC"))
                                    }
                                }
                                item {
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            tr(appLang, "Andrew's Bridge работает только в твоей локальной сети. Не открывай порт 8787 в интернет.", "Andrew's Bridge works only on your local network. Never open port 8787 to the internet."),
                                            modifier = Modifier.padding(14.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
    if (revealBitmap != null) {
        val blurMod = if (motionBlurEnabled) Modifier.blur(10.dp) else Modifier
        Canvas(modifier = Modifier.fillMaxSize().then(blurMod)) {
            val bmp = revealBitmap!!
            val clip = Path().apply {
                addRect(Rect(Offset.Zero, size))
                addOval(Rect(center = themeButtonCenter, radius = revealAnim.value))
                fillType = PathFillType.EvenOdd
            }
            clipPath(clip) {
                drawImage(
                    bmp.asImageBitmap(),
                    topLeft = Offset(0f, -(bmp.height - size.height).coerceAtLeast(0f).toFloat())
                )
            }
        }
    }
      }
    }
}
