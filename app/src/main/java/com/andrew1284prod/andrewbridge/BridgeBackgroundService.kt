package com.andrew1284prod.andrewbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Locale

private fun svcText(ru: String, en: String): String =
    if (Locale.getDefault().language.startsWith("ru")) ru else en

fun startBridgeService(context: Context) {
    try {
        ContextCompat.startForegroundService(
            context,
            Intent(context, BridgeBackgroundService::class.java)
        )
    } catch (e: Exception) {
        // best effort; user can retry from settings
    }
}

fun stopBridgeService(context: Context) {
    try {
        context.stopService(Intent(context, BridgeBackgroundService::class.java))
    } catch (e: Exception) {
        // ignore
    }
}

class BridgeBackgroundService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 4711
        private const val CHANNEL_ID = "bridge_background"
    }

    @Volatile
    private var running = false
    private var pollThread: Thread? = null
    private var notifThread: Thread? = null
    private var clipThread: Thread? = null
    private var clipListener: ClipboardManager.OnPrimaryClipChangedListener? = null
    private var discovery: PcDiscovery? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    @Volatile
    private var lastStatusText: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        acquireLocks()
        startDiscovery()
        startPolling()
        startNotifThread()
        startClipThread()
        registerClipboardListener()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val text = currentStatusText()
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(text),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, buildNotification(text))
            }
            lastStatusText = text
        } catch (e: Exception) {
            // typed foreground start may be rejected on some OEM builds; retry plain
            try {
                startForeground(NOTIFICATION_ID, buildNotification(text))
                lastStatusText = text
            } catch (e2: Exception) {
                // ignore
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        try {
            discovery?.stop()
        } catch (e: Exception) {
            // ignore
        }
        try {
            pollThread?.interrupt()
            notifThread?.interrupt()
            clipThread?.interrupt()
        } catch (e: Exception) {
            // ignore
        }
        unregisterClipboardListener()
        releaseLocks()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                svcText("Фоновая связь с ПК", "Background link to PC"),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Andrew's Bridge")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pending)
            .build()
    }

    private fun updateNotification(text: String) {
        if (text == lastStatusText) return
        lastStatusText = text
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(NOTIFICATION_ID, buildNotification(text))
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun prefs() = getSharedPreferences("pcbridge", MODE_PRIVATE) // prefs file name kept: renaming it would wipe saved PCs/presets

    private fun boundNick(prefs: android.content.SharedPreferences): String =
        (prefs.getString("saved_nick", "") ?: "").ifBlank { prefs.getString("saved_name", "") ?: "" }.trim()

    private fun authHashFor(prefs: android.content.SharedPreferences, nick: String): String =
        (prefs.getString("pc_hash:$nick", "") ?: "").ifBlank { prefs.getString("pc_password_hash", "") ?: "" }

    private fun currentStatusText(): String {
        val boundName = boundNick(prefs()).takeIf { it.isNotBlank() }
        val base = prefs().getString("saved_base", "")?.takeIf { it.isNotBlank() }
        return when {
            boundName != null && base != null -> svcText("Связь с ПК $boundName (${base.removePrefix("http://")})", "Link to PC $boundName (${base.removePrefix("http://")})")
            boundName != null -> svcText("Ищу ПК $boundName в сети…", "Looking for PC $boundName on the network…")
            else -> svcText("Фоновая служба работает, ПК ещё не привязан", "Background service is running, no PC bound yet")
        }
    }

    private fun acquireLocks() {
        try {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            // Normal (not LOW_LATENCY) lock: quieter radio behaviour, polling is
            // deliberately slow in the background, so latency does not matter.
            val wl = wifi?.createWifiLock(WifiManager.WIFI_MODE_FULL, "andrewbridge:background")
            wl?.setReferenceCounted(false)
            wl?.acquire()
            wifiLock = wl
        } catch (e: Exception) {
            // wifi lock is best-effort
        }
        try {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val ml = wifi?.createMulticastLock("andrewbridge:discovery")
            ml?.setReferenceCounted(false)
            ml?.acquire()
            multicastLock = ml
        } catch (e: Exception) {
            // multicast lock is best-effort
        }
    }

    private fun releaseLocks() {
        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (e: Exception) {
            // ignore
        }
        try {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        } catch (e: Exception) {
            // ignore
        }
        wifiLock = null
        multicastLock = null
    }

    private fun startDiscovery() {
        val disc = PcDiscovery { pc ->
            try {
                val boundName = boundNick(prefs())
                if (boundName.isBlank()) return@PcDiscovery
                if (!isPcAutoconnectEnabled(prefs(), boundName, pc.baseUrl)) return@PcDiscovery
                val nick = pc.nick.ifBlank { pc.name }
                if (!nick.equals(boundName, ignoreCase = true)) return@PcDiscovery
                val base = pc.baseUrl
                val current = prefs().getString("saved_base", "")
                if (current != base) {
                    prefs().edit()
                        .putString("saved_base", base)
                        .putString("saved_address", pc.label)
                        .apply()
                }
                updateNotification(svcText("Связь с ПК ${pc.nick.ifBlank { pc.name }} (${pc.label})", "Link to PC ${pc.nick.ifBlank { pc.name }} (${pc.label})"))
            } catch (e: Exception) {
                // ignore discovery packet issues
            }
        }
        discovery = disc
        disc.start()
    }

    private fun startPolling() {
        if (pollThread?.isAlive == true) return
        running = true
        pollThread = Thread {
            // Quiet background polling by design: every 15s while the PC answers,
            // backing off to 30s/60s while it is unreachable.
            var failures = 0
            while (running) {
                val online = try {
                    pollOnce()
                } catch (e: Exception) {
                    // transient network errors are ignored
                    false
                }
                val sleepMs = if (online) {
                    failures = 0
                    15000L
                } else {
                    failures = (failures + 1).coerceAtMost(2)
                    15000L * (1L shl failures)
                }
                try {
                    Thread.sleep(sleepMs.coerceAtMost(60000L))
                } catch (e: InterruptedException) {
                    if (!running) break
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    private fun pollOnce(): Boolean {
        val prefs = prefs()
        if (!prefs.getBoolean("background_mode", false)) return false
        val base = prefs.getString("saved_base", "")?.takeIf { it.isNotBlank() } ?: return false
        val nickForAuth = boundNick(prefs)
        val boundName = nickForAuth.takeIf { it.isNotBlank() } ?: svcText("ПК", "PC")
        val client = PcClient(base, authHashFor(prefs, nickForAuth))

        val online = client.ping()
        updateNotification(
            if (online) {
                svcText("Связь с ПК $boundName (${base.removePrefix("http://")})", "Link to PC $boundName (${base.removePrefix("http://")})")
            } else {
                svcText("Ищу ПК $boundName в сети…", "Looking for PC $boundName on the network…")
            }
        )
        if (!online) return false

        return true
    }

    private fun startNotifThread() {
        if (notifThread?.isAlive == true) return
        notifThread = Thread {
            while (running) {
                try {
                    val prefs = prefs()
                    if (!prefs.getBoolean("background_mode", false) || !prefs.getBoolean("notif_from_pc", true)) {
                        Thread.sleep(1000)
                        continue
                    }
                    val base = prefs.getString("saved_base", "")?.takeIf { it.isNotBlank() }
                    if (base == null) {
                        Thread.sleep(1000)
                        continue
                    }
                    val client = PcClient(base, authHashFor(prefs, boundNick(prefs)))
                    val lastId = prefs.getInt("last_outbox_id", 0)
                    val messages = client.fetchOutbox(lastId, waitSec = 25)
                    for (message in messages) {
                        showLocalNotification(applicationContext, message.title, message.text)
                        prefs.edit().putInt("last_outbox_id", message.id).apply()
                    }
                } catch (e: Exception) {
                    try {
                        Thread.sleep(1000)
                    } catch (e2: Exception) {
                        if (!running) break
                    }
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    private fun startClipThread() {
        if (clipThread?.isAlive == true) return
        clipThread = Thread {
            while (running) {
                try {
                    val prefs = prefs()
                    val modeName = prefs.getString("clipboard_sync_mode", null)
                        ?: if (prefs.getBoolean("clipboard_sync", false)) "ON" else "OFF"
                    val mode = runCatching { ClipboardSyncMode.valueOf(modeName) }.getOrDefault(ClipboardSyncMode.OFF)
                    if (!prefs.getBoolean("background_mode", false) || mode == ClipboardSyncMode.OFF) {
                        Thread.sleep(1000)
                        continue
                    }
                    val base = prefs.getString("saved_base", "")?.takeIf { it.isNotBlank() }
                    if (base == null) {
                        Thread.sleep(1000)
                        continue
                    }
                    val client = PcClient(base, authHashFor(prefs, boundNick(prefs)))
                    val since = prefs.getLong("last_clip_version", 0L)
                    val remote = client.clipboardWait(since, timeoutSec = 25)
                    prefs.edit().putLong("last_clip_version", remote.version).apply()
                    if (remote.changed && remote.text.isNotBlank()) {
                        val localNow = readPhoneClipboard(applicationContext)
                        when (mode) {
                            ClipboardSyncMode.ON -> {
                                if (remote.text != localNow) {
                                    writePhoneClipboard(applicationContext, remote.text)
                                    prefs.edit().putString("last_clip_text", remote.text).apply()
                                    BridgeLog.i("Clipboard", "service pc->phone applied ${remote.text.length} chars")
                                }
                            }
                            ClipboardSyncMode.ASK -> {
                                val pending = prefs.getString("pending_pc_clipboard", "") ?: ""
                                if (remote.text != localNow && remote.text != pending) {
                                    prefs.edit().putString("pending_pc_clipboard", remote.text).apply()
                                    BridgeLog.i("Clipboard", "service pc->phone pending ask ${remote.text.length} chars")
                                    showClipboardAskNotification(applicationContext, remote.text)
                                }
                            }
                            ClipboardSyncMode.OFF -> {}
                        }
                    }
                } catch (e: Exception) {
                    try {
                        Thread.sleep(1000)
                    } catch (e2: Exception) {
                        if (!running) break
                    }
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    private fun registerClipboardListener() {
        try {
            val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val listener = ClipboardManager.OnPrimaryClipChangedListener { pushLocalClipboard() }
            clipListener = listener
            manager.addPrimaryClipChangedListener(listener)
        } catch (e: Exception) {
            // best effort; clipThread push-check still covers foreground reads
        }
    }

    private fun unregisterClipboardListener() {
        try {
            val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipListener?.let { manager?.removePrimaryClipChangedListener(it) }
        } catch (e: Exception) {
            // ignore
        }
        clipListener = null
    }

    private fun pushLocalClipboard() {
        // Auto phone->PC sync is intentionally disabled (Android blocks background clipboard reads;
        // sync is one-way PC->phone by design). Manual send is available in the Clipboard section.
    }
}
