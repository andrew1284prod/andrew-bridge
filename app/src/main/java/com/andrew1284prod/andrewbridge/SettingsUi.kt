package com.andrew1284prod.andrewbridge

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun SettingsSection(
    conn: PcConnection?,
    themeMode: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    hasBackground: Boolean,
    onPickBackground: () -> Unit,
    onClearBackground: () -> Unit,
    notifToPc: Boolean,
    onNotifToPc: (Boolean) -> Unit,
    notifFromPc: Boolean,
    onNotifFromPc: (Boolean) -> Unit,
    listenerGranted: Boolean,
    onOpenListenerSettings: () -> Unit,
    onRefreshPermissions: () -> Unit,
    notifPermGranted: Boolean,
    onRequestNotifPermission: () -> Unit,
    clipboardEnabled: Boolean,
    onClipboardEnabled: (Boolean) -> Unit,
    clipboardNote: String,
    onTestNotifyToPc: () -> Unit,
    onTestNotifyToPhone: () -> Unit,
    onSendClipboardNow: () -> Unit,
    backgroundEnabled: Boolean,
    onBackgroundEnabled: (Boolean) -> Unit,
    boundName: String,
    boundNick: String = boundName,
    autoconnectEnabled: Boolean = true,
    onAutoconnect: (Boolean) -> Unit = {},
    appLang: AppLang = AppLang.RU,
    interactionPreset: InteractionPreset = InteractionPreset.DEFAULT,
    onPreset: (InteractionPreset) -> Unit = {},
    updateCheckEnabled: Boolean = true,
    onUpdateCheckEnabled: (Boolean) -> Unit = {},
    updateWifiOnly: Boolean = false,
    onUpdateWifiOnly: (Boolean) -> Unit = {},
    startMenuEnabled: Boolean = true,
    onStartMenuEnabled: (Boolean) -> Unit = {},
    showUpdateBadge: Boolean = true,
    onShowUpdateBadge: (Boolean) -> Unit = {},
    onOpenUpdates: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(tr(appLang, "Настройки", "Settings"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr(appLang, "Пресеты взаимодействия с ПК", "PC interaction presets"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                tr(appLang, "Наборы тумблеров ниже применяются сразу и сохраняются.", "Bundles of the toggles below — applied and saved right away."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = interactionPreset == InteractionPreset.DEFAULT, onClick = { onPreset(InteractionPreset.DEFAULT) }, label = { Text(tr(appLang, "По умолчанию", "Default")) })
                FilterChip(selected = interactionPreset == InteractionPreset.BATTERY, onClick = { onPreset(InteractionPreset.BATTERY) }, label = { Text(tr(appLang, "Берегу батарею", "Battery saver")) })
                FilterChip(selected = interactionPreset == InteractionPreset.FULL, onClick = { onPreset(InteractionPreset.FULL) }, label = { Text(tr(appLang, "Всё включено", "Everything on")) })
                FilterChip(selected = interactionPreset == InteractionPreset.QUIET, onClick = { onPreset(InteractionPreset.QUIET) }, label = { Text(tr(appLang, "Тихий режим", "Quiet")) })
            }
        }

        ThemePicker(themeMode = themeMode, onSelect = onTheme, lang = appLang)
        BackgroundSettings(hasBackground = hasBackground, onPick = onPickBackground, onClear = onClearBackground, lang = appLang)

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(appLang, "Обновления приложения", "App updates"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = tr(appLang, "Проверять обновления при запуске", "Check for updates on launch"),
                    subtitle = tr(appLang, "Сверяется с последним релизом на GitHub (andrew1284prod/andrew-bridge). Без этого приложение никуда не ходит.", "Compares against the latest GitHub release (andrew1284prod/andrew-bridge). With this off the app contacts nothing."),
                    checked = updateCheckEnabled,
                    onCheckedChange = onUpdateCheckEnabled
                )
                SwitchRow(
                    title = tr(appLang, "Автопроверка только по Wi-Fi", "Auto-check only on Wi-Fi"),
                    subtitle = tr(appLang, "Ручная проверка из раздела «Обновления» работает в любой сети.", "Manual checks from the Updates section work on any network."),
                    checked = updateWifiOnly,
                    onCheckedChange = onUpdateWifiOnly
                )
                SwitchRow(
                    title = tr(appLang, "Значок «!» у раздела обновлений", "Badge on the Updates section"),
                    subtitle = tr(appLang, "Показывать восклицательный знак, когда доступен новый билд.", "Show the exclamation badge when a newer build is available."),
                    checked = showUpdateBadge,
                    onCheckedChange = onShowUpdateBadge
                )
                SwitchRow(
                    title = tr(appLang, "Стартовое меню без подключения", "Start menu before connecting"),
                    subtitle = tr(appLang, "Когда телефон ещё не зашёл на ПК: карточки «Подключение», «Настройки», «Обновления», «Credits», «Выход» вместо сразу открытого списка поиска ПК.", "While not connected yet: Connect / Settings / Updates / Credits / Exit cards instead of the bare PC search list."),
                    checked = startMenuEnabled,
                    onCheckedChange = onStartMenuEnabled
                )
                OutlinedButton(onClick = onOpenUpdates, shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Открыть раздел обновлений", "Open the Updates section"))
                }
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(appLang, "Уведомления", "Notifications"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = tr(appLang, "Телефон → ПК", "Phone → PC"),
                    subtitle = tr(appLang, "Уведомления с телефона всплывают на рабочем столе ПК", "Phone notifications pop up on the PC desktop"),
                    checked = notifToPc,
                    onCheckedChange = onNotifToPc
                )
                if (!listenerGranted) {
                    Text(
                        tr(appLang, "Нужен доступ к уведомлениям телефона.", "Notification access is required."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(onClick = onOpenListenerSettings, shape = RoundedCornerShape(14.dp)) {
                        Text(tr(appLang, "Разрешить доступ к уведомлениям", "Allow notification access"))
                    }
                } else {
                    Text(
                        tr(appLang, "Доступ к уведомлениям разрешён ✓", "Notification access granted ✓"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SwitchRow(
                    title = tr(appLang, "ПК → телефон", "PC → phone"),
                    subtitle = tr(appLang, "Сообщения с ПК приходят уведомлениями телефона (фоновая служба или опрос при открытом приложении)", "Messages from the PC arrive as phone notifications (background service, or polling while the app is open)"),
                    checked = notifFromPc,
                    onCheckedChange = onNotifFromPc
                )
                if (Build.VERSION.SDK_INT >= 33 && !notifPermGranted) {
                    OutlinedButton(onClick = onRequestNotifPermission, shape = RoundedCornerShape(14.dp)) {
                        Text(tr(appLang, "Разрешить уведомления телефона", "Allow phone notifications"))
                    }
                }
                TextButton(onClick = onRefreshPermissions) {
                    Text(tr(appLang, "Обновить статус доступов", "Refresh permission status"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onTestNotifyToPc, enabled = conn != null, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(tr(appLang, "Тест: на ПК", "Test: to PC"))
                    }
                    Button(onClick = onTestNotifyToPhone, enabled = conn != null, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(tr(appLang, "Тест: на телефон", "Test: to phone"))
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(appLang, "Буфер обмена", "Clipboard"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = tr(appLang, "Синхронизация буфера", "Clipboard sync"),
                    subtitle = tr(appLang, "Телефон ↔ ПК. Работает при открытом приложении; в фоне Android может ограничивать доступ к буферу. На ПК нужен wl-copy/wl-paste или xclip.", "Phone ↔ PC. Works while the app is open; Android may limit clipboard access in the background. The PC needs wl-copy/wl-paste or xclip."),
                    checked = clipboardEnabled,
                    onCheckedChange = onClipboardEnabled
                )
                Text(tr(appLang, "Фоновая работа и автоподключение", "Background work and autoconnect"), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = tr(appLang, "Фоновая служба", "Background service"),
                    subtitle = if (boundName.isNotBlank()) {
                        tr(appLang, "Держит связь с ПК по имени «$boundName»: найдёт его в сети, даже если сменился IP", "Keeps the link to the PC named '$boundName': finds it on the network even if the IP changed")
                    } else {
                        tr(appLang, "Сначала подключись к ПК один раз — имя запомнится для автоподключения", "Connect to a PC once first — the name will be remembered for autoconnect")
                    },
                    checked = backgroundEnabled,
                    onCheckedChange = onBackgroundEnabled
                )
                SwitchRow(
                    title = tr(appLang, "Автоподключение по нику", "Autoconnect by nickname"),
                    subtitle = when {
                        boundNick.isBlank() -> tr(appLang, "Сначала подключись к ПК один раз — ник запомнится", "Connect to a PC once first — the nickname will be remembered")
                        autoconnectEnabled -> tr(appLang, "Включено: телефон сам зайдёт на «$boundNick», даже если сменился IP", "On: the phone will sign in to '$boundNick' by itself, even if the IP changed")
                        else -> tr(appLang, "Выключено: на «$boundNick» — только вручную", "Off: '$boundNick' is manual only")
                    },
                    checked = autoconnectEnabled,
                    onCheckedChange = onAutoconnect
                )
                if (boundNick.isNotBlank()) {
                    Text(
                        tr(appLang, "Автоподключение: ${if (autoconnectEnabled) "вкл" else "выкл"} · ник сервера: $boundNick", "Autoconnect: ${if (autoconnectEnabled) "on" else "off"} · server nick: $boundNick"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (boundName.isNotBlank()) {
                    Text(
                        tr(appLang, "Привязка по имени: $boundName", "Bound by name: $boundName"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (conn != null) {
                    Text(
                        tr(appLang, "Инструмент буфера на сервере: ${conn.info.clipboardTool.ifBlank { "не найден" }}", "Clipboard tool on the server: ${conn.info.clipboardTool.ifBlank { "not found" }}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (clipboardNote.isNotBlank()) {
                    Text(
                        clipboardNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                }
                OutlinedButton(onClick = onSendClipboardNow, enabled = conn != null, shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Отправить буфер телефона на ПК сейчас", "Send phone clipboard to PC now"))
                }
            }
        }
    }
}

@Composable
internal fun BackgroundSettings(hasBackground: Boolean, onPick: () -> Unit, onClear: () -> Unit, lang: AppLang = AppLang.RU) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr(lang, "Фон приложения", "App background"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                tr(lang, "Картинка из галереи станет подложкой всего приложения.", "A gallery image will become the backdrop of the whole app."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onPick, shape = RoundedCornerShape(14.dp)) {
                    Text(tr(lang, "Выбрать из галереи", "Pick from gallery"))
                }
                if (hasBackground) {
                    TextButton(onClick = onClear) {
                        Text(tr(lang, "Убрать фон", "Remove background"))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ThemePicker(themeMode: ThemeMode, onSelect: (ThemeMode) -> Unit, lang: AppLang = AppLang.RU) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr(lang, "Тема оформления", "Theme"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = themeMode == ThemeMode.SYSTEM, onClick = { onSelect(ThemeMode.SYSTEM) }, label = { Text(tr(lang, "Системная", "System")) })
            FilterChip(selected = themeMode == ThemeMode.LIGHT, onClick = { onSelect(ThemeMode.LIGHT) }, label = { Text(tr(lang, "Светлая", "Light")) })
            FilterChip(selected = themeMode == ThemeMode.DARK, onClick = { onSelect(ThemeMode.DARK) }, label = { Text(tr(lang, "Тёмная", "Dark")) })
        }
    }
}
