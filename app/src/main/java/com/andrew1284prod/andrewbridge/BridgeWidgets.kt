package com.andrew1284prod.andrewbridge

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import android.view.View
import android.widget.RemoteViews

// Home-screen widgets (Material 3 surfaces in res/layout/widget_*): media
// transport, now-playing, PC monitor, clipboard both ways and a resizable
// Custom widget whose four blocks are assigned in the configure activity.
// Everything is driven from the saved PC connection (same prefs as the
// background service), so widgets work without opening the app. Tapping a
// title opens the app; info blocks show the last fetched values from cache
// (fetching happens only on background threads, never in onUpdate).

internal object BridgeWidgetActions {
    const val PREV = "com.andrew1284prod.andrewbridge.WIDGET_PREV"
    const val PLAY = "com.andrew1284prod.andrewbridge.WIDGET_PLAY"
    const val NEXT = "com.andrew1284prod.andrewbridge.WIDGET_NEXT"
    const val CLIPBOARD = "com.andrew1284prod.andrewbridge.WIDGET_CLIPBOARD"
    const val CLIP_PHONE = "com.andrew1284prod.andrewbridge.WIDGET_CLIP_PHONE"
    const val REFRESH = "com.andrew1284prod.andrewbridge.WIDGET_REFRESH"
    const val SLEEP = "com.andrew1284prod.andrewbridge.WIDGET_SLEEP"
    val ALL = setOf(PREV, PLAY, NEXT, CLIPBOARD, CLIP_PHONE, REFRESH, SLEEP)
}

internal enum class WidgetFeatureKind { NONE, OPEN, ACTION, INFO }

internal data class WidgetFeature(
    val key: String,
    val titleRes: Int,
    val kind: WidgetFeatureKind,
    val openScreen: String? = null,
    val action: String? = null,
    val infoKey: String? = null
)

internal object WidgetFeatures {
    const val KEY_NONE = "none"

    val ALL: List<WidgetFeature> = listOf(
        WidgetFeature(KEY_NONE, R.string.feat_none, WidgetFeatureKind.NONE),
        WidgetFeature("open_home", R.string.feat_open_home, WidgetFeatureKind.OPEN, openScreen = "HOME"),
        WidgetFeature("open_files", R.string.feat_open_files, WidgetFeatureKind.OPEN, openScreen = "FILES"),
        WidgetFeature("open_control", R.string.feat_open_control, WidgetFeatureKind.OPEN, openScreen = "CONTROL"),
        WidgetFeature("open_screen", R.string.feat_open_screen, WidgetFeatureKind.OPEN, openScreen = "SCREEN"),
        WidgetFeature("open_notes", R.string.feat_open_notes, WidgetFeatureKind.OPEN, openScreen = "NOTES"),
        WidgetFeature("open_terminal", R.string.feat_open_terminal, WidgetFeatureKind.OPEN, openScreen = "TERMINAL"),
        WidgetFeature("open_clipboard", R.string.feat_open_clipboard, WidgetFeatureKind.OPEN, openScreen = "CLIPBOARD"),
        WidgetFeature("open_settings", R.string.feat_open_settings, WidgetFeatureKind.OPEN, openScreen = "SETTINGS"),
        WidgetFeature("open_monitor", R.string.feat_open_monitor, WidgetFeatureKind.OPEN, openScreen = "MONITOR"),
        WidgetFeature("play_pause", R.string.feat_play_pause, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.PLAY),
        WidgetFeature("next", R.string.feat_next, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.NEXT),
        WidgetFeature("prev", R.string.feat_prev, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.PREV),
        WidgetFeature("clip_pc_phone", R.string.feat_clip_pc_phone, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.CLIPBOARD),
        WidgetFeature("clip_phone_pc", R.string.feat_clip_phone_pc, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.CLIP_PHONE),
        WidgetFeature("sleep_pc", R.string.feat_sleep_pc, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.SLEEP),
        WidgetFeature("now_playing", R.string.feat_now_playing, WidgetFeatureKind.INFO, infoKey = "now_playing"),
        WidgetFeature("monitor", R.string.feat_monitor, WidgetFeatureKind.INFO, infoKey = "monitor"),
        WidgetFeature("disk_free", R.string.feat_disk_free, WidgetFeatureKind.INFO, infoKey = "disk"),
        WidgetFeature("pc_status", R.string.feat_pc_status, WidgetFeatureKind.INFO, infoKey = "status"),
        WidgetFeature("refresh", R.string.feat_refresh, WidgetFeatureKind.ACTION, action = BridgeWidgetActions.REFRESH)
    )

    val DEFAULT_SLOT_KEYS = listOf("now_playing", "monitor", "open_files", "play_pause")
    val SLOT_IDS = listOf(R.id.widget_slot0, R.id.widget_slot1, R.id.widget_slot2, R.id.widget_slot3)
    val DEFAULT6_SLOT_KEYS = listOf("open_files", "now_playing", "monitor", "play_pause", "disk_free", "open_screen")
    val SLOT6_IDS = listOf(
        R.id.widget_cslot0, R.id.widget_cslot1, R.id.widget_cslot2,
        R.id.widget_cslot3, R.id.widget_cslot4, R.id.widget_cslot5
    )

    fun byKey(key: String?): WidgetFeature = ALL.firstOrNull { it.key == key } ?: ALL[0]
}

internal data class WidgetProviderConfig(
    val layoutRes: Int,
    val buttons: Map<Int, String>,
    val infoViewId: Int? = null,
    val infoKey: String? = null
)

internal data class CustomWidgetConfig(
    val layoutRes: Int,
    val slotIds: List<Int>,
    val defaultKeys: List<String>
)

internal object BridgeWidgets {
    private val PROVIDERS: List<Pair<Class<*>, WidgetProviderConfig>> = listOf(
        BridgeWidgetProvider::class.java to WidgetProviderConfig(
            R.layout.widget_bridge,
            mapOf(
                R.id.widget_btn_prev to BridgeWidgetActions.PREV,
                R.id.widget_btn_play to BridgeWidgetActions.PLAY,
                R.id.widget_btn_next to BridgeWidgetActions.NEXT,
                R.id.widget_btn_clipboard to BridgeWidgetActions.CLIPBOARD
            )
        ),
        BridgeMiniWidgetProvider::class.java to WidgetProviderConfig(
            R.layout.widget_bridge_mini,
            mapOf(R.id.widget_btn_play to BridgeWidgetActions.PLAY)
        ),
        BridgeNowPlayingWidgetProvider::class.java to WidgetProviderConfig(
            R.layout.widget_now_playing,
            mapOf(
                R.id.widget_btn_prev to BridgeWidgetActions.PREV,
                R.id.widget_btn_play to BridgeWidgetActions.PLAY,
                R.id.widget_btn_next to BridgeWidgetActions.NEXT
            ),
            infoViewId = R.id.widget_now_playing,
            infoKey = "now_playing"
        ),
        BridgeMonitorWidgetProvider::class.java to WidgetProviderConfig(
            R.layout.widget_monitor,
            mapOf(R.id.widget_btn_refresh to BridgeWidgetActions.REFRESH),
            infoViewId = R.id.widget_monitor_info,
            infoKey = "monitor"
        ),
        BridgeClipboardWidgetProvider::class.java to WidgetProviderConfig(
            R.layout.widget_clipboard,
            mapOf(
                R.id.widget_btn_clipboard to BridgeWidgetActions.CLIPBOARD,
                R.id.widget_btn_clip_phone to BridgeWidgetActions.CLIP_PHONE
            )
        )
    )

    fun updateAll(context: Context, message: String? = null) {
        val manager = AppWidgetManager.getInstance(context)
        for ((providerClass, config) in PROVIDERS) {
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            if (ids.isEmpty()) continue
            val views = buildViews(context, providerClass, config, message)
            manager.updateAppWidget(ids, views)
        }
        for ((providerClass, config) in CUSTOM_PROVIDERS) {
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            for (id in ids) {
                manager.updateAppWidget(id, buildCustomViews(context, providerClass, config, id, message))
            }
        }
    }

    private val CUSTOM_PROVIDERS: List<Pair<Class<*>, CustomWidgetConfig>> = listOf(
        BridgeCustomWidgetProvider::class.java to CustomWidgetConfig(
            R.layout.widget_custom, WidgetFeatures.SLOT_IDS, WidgetFeatures.DEFAULT_SLOT_KEYS
        ),
        BridgeCustom6WidgetProvider::class.java to CustomWidgetConfig(
            R.layout.widget_custom6, WidgetFeatures.SLOT6_IDS, WidgetFeatures.DEFAULT6_SLOT_KEYS
        )
    )

    fun customConfigForWidget(context: Context, widgetId: Int): CustomWidgetConfig? {
        val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId) ?: return null
        val className = info.provider.className
        return CUSTOM_PROVIDERS.firstOrNull { it.first.name == className }?.second
    }

    fun hasAnyWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val classes = PROVIDERS.map { it.first } + CUSTOM_PROVIDERS.map { it.first }
        return classes.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    }

    // Background-only refresh used by the 1s widget ticker; false when no PC
    // is linked or the fetch failed (cached values stay as they were).
    fun refreshInfo(context: Context): Boolean {
        val client = clientOrNull(context) ?: return false
        return try {
            fetchAndCacheInfo(context, client)
            true
        } catch (e: Exception) {
            BridgeLog.w("WidgetTicker", "refresh failed", e)
            false
        }
    }

    fun infoFingerprint(context: Context): String {
        val prefs = context.getSharedPreferences("bridge_widgets", Context.MODE_PRIVATE)
        return listOf("now_playing", "monitor", "disk", "status").joinToString("\n") { key ->
            prefs.getString("info_$key", "") ?: ""
        }
    }

    fun updateCustomWidget(context: Context, widgetId: Int) {
        val manager = AppWidgetManager.getInstance(context)
        val info = manager.getAppWidgetInfo(widgetId) ?: return
        val entry = CUSTOM_PROVIDERS.firstOrNull { it.first.name == info.provider.className } ?: return
        manager.updateAppWidget(
            widgetId,
            buildCustomViews(context, entry.first, entry.second, widgetId, null)
        )
    }

    private fun buildViews(
        context: Context,
        providerClass: Class<*>,
        config: WidgetProviderConfig,
        message: String?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, config.layoutRes)
        views.setTextViewText(R.id.widget_status, message ?: statusText(context))
        if (config.infoViewId != null && config.infoKey != null) {
            val info = cachedInfo(context, config.infoKey)
                ?: context.getString(R.string.widget_info_no_data)
            views.setTextViewText(config.infoViewId, info)
        }
        views.setOnClickPendingIntent(R.id.widget_open_title, openAppPending(context, 0, null))
        for ((viewId, action) in config.buttons) {
            val intent = Intent(context, providerClass).setAction(action)
            val pending = PendingIntent.getBroadcast(
                context, viewId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(viewId, pending)
        }
        return views
    }

    private fun buildCustomViews(
        context: Context,
        providerClass: Class<*>,
        config: CustomWidgetConfig,
        widgetId: Int,
        message: String?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, config.layoutRes)
        views.setTextViewText(R.id.widget_status, message ?: statusText(context))
        views.setOnClickPendingIntent(R.id.widget_open_title, openAppPending(context, 0, null))
        val prefs = context.getSharedPreferences("bridge_widgets", Context.MODE_PRIVATE)
        for (slot in config.slotIds.indices) {
            val featureKey = prefs.getString(
                "custom_${widgetId}_slot$slot",
                config.defaultKeys.getOrElse(slot) { WidgetFeatures.KEY_NONE }
            )
            val feature = WidgetFeatures.byKey(featureKey)
            val viewId = config.slotIds[slot]
            if (feature.kind == WidgetFeatureKind.NONE) {
                views.setViewVisibility(viewId, View.GONE)
                continue
            }
            views.setViewVisibility(viewId, View.VISIBLE)
            val text = if (feature.kind == WidgetFeatureKind.INFO && feature.infoKey != null) {
                cachedInfo(context, feature.infoKey) ?: context.getString(feature.titleRes)
            } else {
                context.getString(feature.titleRes)
            }
            views.setTextViewText(viewId, text)
            val pending = when (feature.kind) {
                WidgetFeatureKind.OPEN -> openAppPending(context, 1000 + widgetId * 10 + slot, feature.openScreen)
                WidgetFeatureKind.ACTION -> broadcastPending(
                    context, providerClass,
                    2000 + widgetId * 10 + slot, feature.action ?: BridgeWidgetActions.REFRESH
                )
                else -> broadcastPending(
                    context, providerClass,
                    3000 + widgetId * 10 + slot, BridgeWidgetActions.REFRESH
                )
            }
            views.setOnClickPendingIntent(viewId, pending)
        }
        return views
    }

    private fun openAppPending(context: Context, requestCode: Int, screen: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (screen != null) putExtra("bridge_screen", screen)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun broadcastPending(context: Context, providerClass: Class<*>, requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, providerClass).setAction(action)
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun statusText(context: Context): String {
        val prefs = context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE)
        val base = prefs.getString("saved_base", "")?.takeIf { it.isNotBlank() }
            ?: return context.getString(R.string.widget_no_pc)
        val nick = (prefs.getString("saved_nick", "") ?: "")
            .ifBlank { prefs.getString("saved_name", "") ?: "" }.trim()
        return if (nick.isNotBlank()) {
            context.getString(R.string.widget_status_pc, nick)
        } else {
            base.removePrefix("http://")
        }
    }

    private fun cachedInfo(context: Context, key: String?): String? {
        if (key == null) return null
        val prefs = context.getSharedPreferences("bridge_widgets", Context.MODE_PRIVATE)
        return prefs.getString("info_$key", null)?.takeIf { it.isNotBlank() }
    }

    // Background-only: three small API calls, results cached for onUpdate.
    private fun fetchAndCacheInfo(context: Context, client: PcClient): String {
        val info = client.info()
        val monitor = client.monitor()
        val media = client.mediaState()
        val player = media.players.firstOrNull { it.status.contains("Play", ignoreCase = true) }
            ?: media.players.firstOrNull()
        val nowPlaying = when {
            player == null || player.title.isBlank() -> context.getString(R.string.widget_info_nothing_playing)
            player.artist.isBlank() -> player.title
            else -> "${player.title} · ${player.artist}"
        }
        val free = Formatter.formatShortFileSize(context, monitor.diskFree)
        val nick = info.nick.ifBlank { info.name }
        val prefs = context.getSharedPreferences("bridge_widgets", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("info_now_playing", nowPlaying)
            .putString(
                "info_monitor",
                context.getString(
                    R.string.widget_info_monitor,
                    monitor.cpuPercent.toInt(), monitor.memPercent.toInt(), free
                )
            )
            .putString("info_disk", context.getString(R.string.widget_info_disk, free))
            .putString("info_status", context.getString(R.string.widget_info_pc_online, nick))
            .putLong("info_updated_at", System.currentTimeMillis())
            .apply()
        BridgeLog.i("Widget", "info refreshed (cpu=${monitor.cpuPercent.toInt()} ram=${monitor.memPercent.toInt()})")
        return context.getString(R.string.widget_result_refreshed)
    }

    private fun clientOrNull(context: Context): PcClient? {
        val prefs = context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE)
        val base = prefs.getString("saved_base", "")?.takeIf { it.isNotBlank() } ?: return null
        val nick = (prefs.getString("saved_nick", "") ?: "")
            .ifBlank { prefs.getString("saved_name", "") ?: "" }.trim()
        val auth = (prefs.getString("pc_hash:$nick", "") ?: "")
            .ifBlank { prefs.getString("pc_password_hash", "") ?: "" }
        return PcClient(base, auth)
    }

    fun runAction(context: Context, action: String): String {
        val client = clientOrNull(context)
            ?: return context.getString(R.string.widget_no_pc)
        return try {
            when (action) {
                BridgeWidgetActions.PLAY -> mediaResult(context, client, "play-pause")
                BridgeWidgetActions.PREV -> mediaResult(context, client, "previous")
                BridgeWidgetActions.NEXT -> mediaResult(context, client, "next")
                BridgeWidgetActions.CLIPBOARD -> clipboardResult(context, client)
                BridgeWidgetActions.CLIP_PHONE -> clipboardPhoneResult(context, client)
                BridgeWidgetActions.REFRESH -> fetchAndCacheInfo(context, client)
                BridgeWidgetActions.SLEEP -> sleepResult(context, client)
                else -> context.getString(R.string.widget_result_failed)
            }
        } catch (e: Exception) {
            BridgeLog.w("Widget", "action $action failed", e)
            context.getString(R.string.widget_result_failed)
        }
    }

    private fun mediaResult(context: Context, client: PcClient, action: String): String {
        val ok = client.mediaControl(action).optBoolean("ok", false)
        BridgeLog.i("Widget", "media $action ok=$ok")
        // Media just changed: refresh the cached now-playing text too.
        if (ok) runCatching { fetchAndCacheInfo(context, client) }
        return context.getString(
            if (ok) R.string.widget_result_sent else R.string.widget_result_not_applied
        )
    }

    private fun clipboardResult(context: Context, client: PcClient): String {
        val text = client.getClipboard().text
        if (text.isEmpty()) return context.getString(R.string.widget_result_clipboard_empty)
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return context.getString(R.string.widget_result_failed)
        manager.setPrimaryClip(ClipData.newPlainText("Andrew's Bridge (PC)", text))
        BridgeLog.i("Widget", "clipboard pc->phone applied ${text.length} chars")
        return context.getString(R.string.widget_result_clipboard)
    }

    private fun clipboardPhoneResult(context: Context, client: PcClient): String {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return context.getString(R.string.widget_result_failed)
        val text = manager.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (text.isEmpty()) return context.getString(R.string.widget_result_clipboard_phone_empty)
        val applied = client.setClipboard(text)
        BridgeLog.i("Widget", "clipboard phone->pc applied=$applied ${text.length} chars")
        return context.getString(
            if (applied) R.string.widget_result_clipboard_sent else R.string.widget_result_failed
        )
    }

    private fun sleepResult(context: Context, client: PcClient): String {
        val ok = client.powerControl("suspend")
        BridgeLog.i("Widget", "sleep ok=$ok")
        return context.getString(
            if (ok) R.string.widget_result_sleep_sent else R.string.widget_result_failed
        )
    }
}

abstract class BaseBridgeWidgetProvider : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        BridgeWidgetTickerService.start(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!BridgeWidgets.hasAnyWidget(context)) {
            BridgeWidgetTickerService.stop(context)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        BridgeWidgets.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == null || action !in BridgeWidgetActions.ALL) {
            super.onReceive(context, intent)
            return
        }
        val pending = goAsync()
        Thread {
            try {
                val message = BridgeWidgets.runAction(context, action)
                BridgeWidgets.updateAll(context, message)
            } catch (e: Exception) {
                BridgeLog.w("Widget", "onReceive action failed", e)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

// Layouts, buttons and info slots live in BridgeWidgets (single source).
class BridgeWidgetProvider : BaseBridgeWidgetProvider()

class BridgeMiniWidgetProvider : BaseBridgeWidgetProvider()

class BridgeNowPlayingWidgetProvider : BaseBridgeWidgetProvider()

class BridgeMonitorWidgetProvider : BaseBridgeWidgetProvider()

class BridgeClipboardWidgetProvider : BaseBridgeWidgetProvider()

class BridgeCustomWidgetProvider : BaseBridgeWidgetProvider()

class BridgeCustom6WidgetProvider : BaseBridgeWidgetProvider()
