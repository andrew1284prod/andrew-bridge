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
    onTestNotifyToPc: () -> Unit,
    onTestNotifyToPhone: () -> Unit,
    onOpenClipboardSection: () -> Unit,
    backgroundEnabled: Boolean,
    onBackgroundEnabled: (Boolean) -> Unit,
    boundName: String,
    boundNick: String = boundName,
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
    onOpenUpdates: () -> Unit = {},
    mediaPollSec: Float = 1f,
    onMediaPollSec: (Float) -> Unit = {},
    monitorPollSec: Float = 2f,
    onMonitorPollSec: (Float) -> Unit = {},
    foregroundPollSec: Float = 25f,
    onForegroundPollSec: (Float) -> Unit = {},
    terminalPollSec: Float = 20f,
    onTerminalPollSec: (Float) -> Unit = {},
    debugLoggingEnabled: Boolean = false,
    onDebugLoggingEnabled: (Boolean) -> Unit = {},
    motionBlurEnabled: Boolean = true,
    onMotionBlurEnabled: (Boolean) -> Unit = {}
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
                Text(
                    tr(
                        appLang,
                        "Управление буфером (содержимое, ручная отправка, режим синхронизации ПК → телефон) вынесено в отдельную секцию.",
                        "Clipboard controls (contents, manual send, PC → phone sync mode) are in a separate section."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenClipboardSection, shape = RoundedCornerShape(14.dp)) {
                    Text(tr(appLang, "Открыть секцию буфера", "Open clipboard section"))
                }

                Text(tr(appLang, "Фоновая работа", "Background work"), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = tr(appLang, "Фоновая служба", "Background service"),
                    subtitle = if (boundName.isNotBlank()) {
                        tr(appLang, "Держит связь с ПК по имени «$boundName»: найдёт его в сети, даже если сменился IP", "Keeps the link to the PC named '$boundName': finds it on the network even if the IP changed")
                    } else {
                        tr(appLang, "Сначала подключись к ПК один раз — имя запомнится для фоновой службы", "Connect to a PC once first — the name will be remembered for the background service")
                    },
                    checked = backgroundEnabled,
                    onCheckedChange = onBackgroundEnabled
                )
                if (boundNick.isNotBlank()) {
                    Text(
                        tr(appLang, "Ник сервера: $boundNick · автоподключение настраивается на главном экране для текущего ПК", "Server nick: $boundNick · autoconnect is set on the Home screen for the current PC"),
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
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(appLang, "Частота обновления разделов", "Section refresh rates"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    tr(appLang, "Как часто телефон опрашивает ПК, пока открыт соответствующий раздел. Меньше — отзывчивее, но больше трафика и нагрузки.", "How often the phone polls the PC while a section is open. Lower is snappier, higher is gentler on traffic and battery."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RefreshRateRow(
                    title = tr(appLang, "Управление: что играет и громкость", "Control: now playing & volume"),
                    subtitle = tr(appLang, "Опрос состояния медиа в разделе «Управление»", "Media-state polling in the Control section"),
                    options = listOf("0.5s" to 0.5f, "1s" to 1f, "2s" to 2f, "5s" to 5f),
                    selected = mediaPollSec,
                    onSelect = onMediaPollSec
                )
                RefreshRateRow(
                    title = tr(appLang, "Мониторинг системы", "System monitoring"),
                    subtitle = tr(appLang, "Опрос /api/monitor в разделе «Мониторинг»", "Polling /api/monitor in the Monitoring section"),
                    options = listOf("2s" to 2f, "5s" to 5f, "10s" to 10f),
                    selected = monitorPollSec,
                    onSelect = onMonitorPollSec
                )
                RefreshRateRow(
                    title = tr(appLang, "Уведомления и буфер при открытом приложении", "Notifications & clipboard while open"),
                    subtitle = tr(appLang, "Сервер держит запрос до следующего события или этого интервала", "The server holds each request until the next event or this interval"),
                    options = listOf("5s" to 5f, "15s" to 15f, "25s" to 25f),
                    selected = foregroundPollSec,
                    onSelect = onForegroundPollSec
                )
                RefreshRateRow(
                    title = tr(appLang, "Терминал: вывод", "Terminal: output"),
                    subtitle = tr(appLang, "Ожидание вывода сессии в разделе «Терминал»", "Session output wait in the Terminal section"),
                    options = listOf("2s" to 2f, "10s" to 10f, "20s" to 20f),
                    selected = terminalPollSec,
                    onSelect = onTerminalPollSec
                )
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(appLang, "Интерфейс", "Interface"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = tr(appLang, "Мягкий переход (motion blur)", "Smooth transition (motion blur)"),
                    subtitle = tr(appLang, "Более медленный и мягкий переход при смене темы/языка.", "Slower and softer transition when switching theme/language."),
                    checked = motionBlurEnabled,
                    onCheckedChange = onMotionBlurEnabled
                )
            }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(appLang, "Диагностика и логи", "Diagnostics & logs"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    tr(
                        appLang,
                        "Когда включено, приложение пишет подробный лог работы и ошибок в файл на телефоне. Крэши сохраняются даже если лог выключен.",
                        "When enabled, the app writes a detailed log of activity and errors to a file on the phone. Crashes are saved even when logging is off."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = debugLoggingEnabled,
                        onClick = { onDebugLoggingEnabled(!debugLoggingEnabled) },
                        label = { Text(if (debugLoggingEnabled) tr(appLang, "Логирование: ВКЛ", "Logging: ON") else tr(appLang, "Логирование: ВЫКЛ", "Logging: OFF")) }
                    )
                }
                Text(
                    tr(
                        appLang,
                        "Путь: Downloads/andrew's bridge/ГГГГ-ММ-ДД.log (например ${java.time.LocalDate.now()}.log). Старые записи дописываются в файл за этот день.",
                        "Path: Downloads/andrew's bridge/YYYY-MM-DD.log (e.g. ${java.time.LocalDate.now()}.log). New entries are appended to that day's file."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// One refresh-rate picker: a horizontally scrollable row of FilterChips.
@Composable
internal fun RefreshRateRow(
    title: String,
    subtitle: String,
    options: List<Pair<String, Float>>,
    selected: Float,
    onSelect: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (label, value) ->
                FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(label) })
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
