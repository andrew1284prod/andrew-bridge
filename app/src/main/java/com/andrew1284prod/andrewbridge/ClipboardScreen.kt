package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun ClipboardScreenContent(
    conn: PcConnection?,
    appLang: AppLang,
    clipboardSyncMode: ClipboardSyncMode,
    onModeChange: (ClipboardSyncMode) -> Unit,
    pcClipboardPreview: String,
    phoneClipboardPreview: String,
    pendingPcClipboard: String,
    onSendPhoneToPc: () -> Unit,
    onSendPcToPhone: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onApplyPending: () -> Unit,
    onDismissPending: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(tr(appLang, "Буфер обмена", "Clipboard"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            tr(
                appLang,
                "Ручная отправка работает в обе стороны. Автосинхронизация сейчас только одна: ПК → телефон (Android не даёт надёжно читать буфер телефона в фоне).",
                "Manual send works both ways. Auto-sync is currently one-way only: PC → phone (Android does not reliably allow reading the phone clipboard in background)."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (pendingPcClipboard.isNotBlank()) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(appLang, "Новый буфер с ПК ждёт подтверждения", "New PC clipboard is waiting for confirmation"), fontWeight = FontWeight.SemiBold)
                    Text(pendingPcClipboard.take(100), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onApplyPending, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                            Text(tr(appLang, "Применить", "Apply"))
                        }
                        OutlinedButton(onClick = onDismissPending, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                            Text(tr(appLang, "Пропустить", "Skip"))
                        }
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(appLang, "Содержимое", "Contents"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(tr(appLang, "Телефон (первые 100 символов):", "Phone (first 100 chars):"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    phoneClipboardPreview.ifBlank { tr(appLang, "— пусто или недоступно —", "— empty or unavailable —") },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.height(4.dp))
                Text(tr(appLang, "ПК (первые 100 символов):", "PC (first 100 chars):"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    pcClipboardPreview.ifBlank { tr(appLang, "— пусто или не загружено —", "— empty or not loaded —") },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                OutlinedButton(onClick = onRefresh, enabled = conn != null, shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Обновить содержимое", "Refresh contents"))
                }
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(appLang, "Действия", "Actions"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Button(onClick = onSendPhoneToPc, enabled = conn != null, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Отправить буфер телефона на ПК", "Send phone clipboard to PC"))
                }
                OutlinedButton(onClick = onSendPcToPhone, enabled = conn != null, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Отправить буфер ПК на телефон", "Send PC clipboard to phone"))
                }
                OutlinedButton(onClick = onOpenSettings, shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Открыть настройки буфера", "Open clipboard settings"))
                }
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(appLang, "Автосинхронизация ПК → телефон", "Auto-sync PC → phone"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    tr(
                        appLang,
                        "Работает только в одну сторону: когда буфер меняется на ПК, телефон может применить его. Обратное направление автоматически не работает из-за ограничений Android.",
                        "One-way only: when the PC clipboard changes, the phone can apply it. The opposite direction does not work automatically due to Android restrictions."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = clipboardSyncMode == ClipboardSyncMode.OFF, onClick = { onModeChange(ClipboardSyncMode.OFF) }, label = { Text(tr(appLang, "Выкл", "Off")) })
                    FilterChip(selected = clipboardSyncMode == ClipboardSyncMode.ASK, onClick = { onModeChange(ClipboardSyncMode.ASK) }, label = { Text(tr(appLang, "Спрашивать", "Ask")) })
                    FilterChip(selected = clipboardSyncMode == ClipboardSyncMode.ON, onClick = { onModeChange(ClipboardSyncMode.ON) }, label = { Text(tr(appLang, "Вкл", "On")) })
                }
                val modeHint = when (clipboardSyncMode) {
                    ClipboardSyncMode.OFF -> tr(appLang, "Автосинхронизация выключена.", "Auto-sync is off.")
                    ClipboardSyncMode.ASK -> tr(appLang, "При изменении буфера на ПК придёт тихое уведомление (без всплывающего окна) с кнопками «Применить» / «Пропустить».", "When the PC clipboard changes, you'll get a silent notification (no pop-up) with Apply / Skip actions.")
                    ClipboardSyncMode.ON -> tr(appLang, "Буфер с ПК будет сразу применяться на телефоне.", "PC clipboard will be applied on the phone immediately.")
                }
                Text(modeHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
