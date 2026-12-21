package com.andrew1284prod.andrewbridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationManager

class ClipboardActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(CLIPBOARD_ASK_NOTIFICATION_ID)
        when (intent?.action) {
            ACTION_CLIPBOARD_APPLY -> {
                val text = intent.getStringExtra(EXTRA_CLIPBOARD_TEXT).orEmpty()
                if (text.isNotBlank()) {
                    // May fail on modern Android when app is in background, but worth trying.
                    writePhoneClipboard(context, text)
                    val prefs = context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("last_clip_text", text)
                        .putString("pending_pc_clipboard", "")
                        .apply()
                    BridgeLog.i("Clipboard", "ask notification: applied ${text.length} chars")
                }
            }
            ACTION_CLIPBOARD_DISMISS -> {
                val prefs = context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE)
                prefs.edit().putString("pending_pc_clipboard", "").apply()
                BridgeLog.i("Clipboard", "ask notification: dismissed")
            }
        }
    }
}
