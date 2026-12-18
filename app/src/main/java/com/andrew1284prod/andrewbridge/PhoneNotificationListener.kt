package com.andrew1284prod.andrewbridge

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class PhoneNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            val prefs = getSharedPreferences("pcbridge", MODE_PRIVATE)
            if (!prefs.getBoolean("notif_to_pc", true)) return
            if (sbn.packageName == packageName) return
            val base = prefs.getString("saved_base", "")?.takeIf { it.isNotBlank() } ?: return

            val extras = sbn.notification.extras
            var title = extras?.getString(Notification.EXTRA_TITLE).orEmpty()
            var text = extras?.getString(Notification.EXTRA_TEXT).orEmpty()
            if (text.isBlank()) {
                text = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
            }
            if (title.isBlank()) title = appLabel(sbn.packageName)
            if (title.isBlank() && text.isBlank()) return

            val signature = "$title|${sbn.packageName}|$text"
            synchronized(seen) {
                if (seen[sbn.key] == signature) return
                seen[sbn.key] = signature
            }

            val appName = appLabel(sbn.packageName)
            Thread {
                try {
                    PcClient(base).sendNotification(appName, title, text)
                } catch (e: Exception) {
                    // best-effort forwarding; ignore transient network failures
                }
            }.start()
        } catch (e: Exception) {
            // never crash the listener service
        }
    }

    private fun appLabel(pkg: String): String {
        synchronized(appNames) {
            appNames[pkg]?.let { return it }
        }
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
        synchronized(appNames) {
            appNames[pkg] = label
        }
        return label
    }

    companion object {
        private val seen = mutableMapOf<String, String>()
        private val appNames = mutableMapOf<String, String>()
    }
}
