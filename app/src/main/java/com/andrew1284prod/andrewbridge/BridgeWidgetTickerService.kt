package com.andrew1284prod.andrewbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

// Foreground ticker that refreshes every placed widget once a second while
// widgets exist on the home screen (started from the providers' onEnabled,
// stopped from onDisabled when the last widget is removed; Android has no
// precise "widget currently visible" signal, and updatePeriodMillis is
// capped at 30 minutes by the system). Each tick fetches fresh PC info into
// the widget cache (single-flight) and pushes RemoteViews only when the
// cached data actually changed, so a static screen doesn't flicker.
class BridgeWidgetTickerService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 4712
        private const val CHANNEL_ID = "bridge_widgets"
        private const val TICK_MS = 1000L

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, BridgeWidgetTickerService::class.java)
                )
            } catch (e: Exception) {
                // Background FGS starts are restricted on newer Android when
                // no foreground activity is around; the ticker also starts
                // from MainActivity/configure activity when the app is opened.
                BridgeLog.w("WidgetTicker", "startForegroundService rejected", e)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, BridgeWidgetTickerService::class.java))
            } catch (e: Exception) {
                BridgeLog.w("WidgetTicker", "stop failed", e)
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickerJob: Job? = null
    private val fetching = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, buildNotification())
            }
        } catch (e: Exception) {
            try {
                startForeground(NOTIFICATION_ID, buildNotification())
            } catch (e2: Exception) {
                BridgeLog.w("WidgetTicker", "startForeground failed", e2)
            }
        }
        if (tickerJob?.isActive != true) {
            tickerJob = scope.launch { tickLoop() }
            BridgeLog.i("WidgetTicker", "started (1s ticks)")
        }
        return START_STICKY
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        scope.cancel()
        BridgeLog.i("WidgetTicker", "stopped")
        super.onDestroy()
    }

    private suspend fun tickLoop() {
        var lastFingerprint: String? = null
        while (scope.isActive) {
            val startedNs = System.nanoTime()
            if (fetching.compareAndSet(false, true)) {
                try {
                    BridgeWidgets.refreshInfo(applicationContext)
                } finally {
                    fetching.set(false)
                }
            }
            val fingerprint = BridgeWidgets.infoFingerprint(applicationContext)
            if (fingerprint != lastFingerprint) {
                lastFingerprint = fingerprint
                BridgeWidgets.updateAll(applicationContext)
            }
            val elapsedMs = (System.nanoTime() - startedNs) / 1_000_000L
            delay((TICK_MS - elapsedMs).coerceAtLeast(0L))
        }
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.widget_ticker_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        createChannelIfNeeded()
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(getString(R.string.widget_title))
            .setContentText(getString(R.string.widget_ticker_text))
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pending)
            .build()
    }
}
