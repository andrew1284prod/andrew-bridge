package com.andrew1284prod.andrewbridge

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Configure activity for the resizable Custom widget: one feature per block,
// persisted per widget id in the bridge_widgets prefs.
class BridgeWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val prefs = getSharedPreferences("bridge_widgets", MODE_PRIVATE)
        val slotDefaults = BridgeWidgets.customConfigForWidget(this, widgetId)?.defaultKeys
            ?: WidgetFeatures.DEFAULT_SLOT_KEYS
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFB7A6FF),
                    onPrimary = Color(0xFF1D1038),
                    background = Color(0xFF121218),
                    surface = Color(0xFF1D1D28),
                    onSurface = Color(0xFFEDEDF5),
                    onSurfaceVariant = Color(0xFFB9B9CC)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BridgeWidgetConfigScreen(
                        initialKeys = slotDefaults.indices.map { slot ->
                            prefs.getString(
                                "custom_${widgetId}_slot$slot",
                                slotDefaults.getOrElse(slot) { WidgetFeatures.KEY_NONE }
                            ) ?: WidgetFeatures.KEY_NONE
                        },
                        onSave = { keys ->
                            val editor = prefs.edit()
                            keys.forEachIndexed { slot, key ->
                                editor.putString("custom_${widgetId}_slot$slot", key)
                            }
                            editor.apply()
                            BridgeWidgets.updateCustomWidget(this, widgetId)
                            BridgeWidgetTickerService.start(this)
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BridgeWidgetConfigScreen(initialKeys: List<String>, onSave: (List<String>) -> Unit) {
    val context = LocalContext.current
    val slots = remember { mutableStateListOf<String>().apply { addAll(initialKeys) } }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            context.getString(R.string.widget_config_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            context.getString(R.string.widget_custom_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        slots.forEachIndexed { index, selectedKey ->
            Text(
                context.getString(R.string.widget_slot, index + 1),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetFeatures.ALL.forEach { feature ->
                    FilterChip(
                        selected = selectedKey == feature.key,
                        onClick = { slots[index] = feature.key },
                        label = { Text(context.getString(feature.titleRes)) }
                    )
                }
            }
            HorizontalDivider()
        }
        Button(
            onClick = { onSave(slots.toList()) },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(context.getString(R.string.widget_config_save))
        }
        Spacer(Modifier.height(24.dp))
    }
}
