package com.andrew1284prod.andrewbridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BridgeBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE)
            if (prefs.getBoolean("background_mode", false)) {
                startBridgeService(context)
            }
        }
    }
}
