package com.andrew1284prod.andrewbridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BridgeLog.init(applicationContext)
        BridgeLog.i("MainActivity", "onCreate savedInstanceState=${savedInstanceState != null}")
        BridgeWidgets.updateAll(applicationContext)
        if (BridgeWidgets.hasAnyWidget(applicationContext)) {
            BridgeWidgetTickerService.start(applicationContext)
        }
        handleShareIntent(intent)
        val initialScreen = intent.getStringExtra("bridge_screen")?.let {
            runCatching { BridgeScreen.valueOf(it) }.getOrNull()
        } ?: BridgeScreen.HOME
        setContent {
            AndrewBridgeApp(initialScreen = initialScreen)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action == android.content.Intent.ACTION_SEND) {
            val uri = intent.getParcelableExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
            if (uri != null) SharedIncoming.add(uri)
        } else if (action == android.content.Intent.ACTION_SEND_MULTIPLE) {
            val uris = intent.getParcelableArrayListExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
            if (!uris.isNullOrEmpty()) uris.forEach { SharedIncoming.add(it) }
        }
    }
}

object SharedIncoming {
    private val _items = mutableListOf<android.net.Uri>()
    fun add(uri: android.net.Uri) { synchronized(_items) { if (!_items.contains(uri)) _items.add(uri) } }
    fun drain(): List<android.net.Uri> { synchronized(_items) { val copy = _items.toList(); _items.clear(); return copy } }
}
