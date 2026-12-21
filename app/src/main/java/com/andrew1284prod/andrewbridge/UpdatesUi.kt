package com.andrew1284prod.andrewbridge

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

@Composable
private fun MarkdownBody(text: String, modifier: Modifier = Modifier) {
    val lines = text.replace("\r\n", "\n").lines()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (raw in lines) {
            val line = raw.trimEnd()
            if (line.isBlank()) {
                Spacer(Modifier.height(2.dp))
                continue
            }
            when {
                line.startsWith("### ") -> Text(
                    markdownInline(line.removePrefix("### ").trim()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                line.startsWith("## ") -> Text(
                    markdownInline(line.removePrefix("## ").trim()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                line.startsWith("# ") -> Text(
                    markdownInline(line.removePrefix("# ").trim()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                line.startsWith("- ") || line.startsWith("* ") -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("•", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        markdownInline(line.removePrefix("- ").removePrefix("* ").trim()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> Text(
                    markdownInline(line),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun markdownInline(text: String) = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            text.startsWith("`", i) -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('`')
                    i += 1
                }
            }
            text.startsWith("*", i) && !text.startsWith("**", i) -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('*')
                    i += 1
                }
            }
            else -> {
                append(text[i])
                i += 1
            }
        }
    }
}

// App updates screen content: animated gradient header, status card with the
// download/install flow, paired-server version card and release notes.
@Composable
internal fun UpdatesSection(
    appLang: AppLang,
    currentVersion: String,
    currentBuild: Int,
    state: UpdateUiState,
    serverInfo: PcInfo?,
    checkEnabled: Boolean,
    onRecheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val release = state.release

    // Fixed dark plate in every theme (same colors as the Home hero) —
    // never brightens with the theme.

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF083344), Color(0xFF0E7490), Color(0xFF0F766E)),
                            start = Offset(0f, 0f),
                            end = Offset(640f, 320f)
                        )
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    tr(appLang, "Обновления приложения", "App updates"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    tr(appLang, "Текущая версия: $currentVersion (билд $currentBuild)", "Current version: $currentVersion (build $currentBuild)"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                if (release != null) {
                    Text(
                        tr(appLang, "Последняя в релизах: ${release.tagName}", "Latest in releases: ${release.tagName}"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.22f)) {
                    Text(
                        when {
                            !checkEnabled -> tr(appLang, "Проверка отключена", "Checks off")
                            state.kind == UpdateKind.AVAILABLE || state.kind == UpdateKind.DOWNLOADING ||
                                state.kind == UpdateKind.READY || state.kind == UpdateKind.INSTALLING ->
                                tr(appLang, "Требуются действия", "Action required")
                            state.kind == UpdateKind.UP_TO_DATE -> tr(appLang, "Всё актуально", "Up to date")
                            state.kind == UpdateKind.ERROR -> tr(appLang, "Нет связи с репозиторием", "Repo unreachable")
                            state.kind == UpdateKind.CHECKING -> tr(appLang, "Проверяем…", "Checking…")
                            else -> tr(appLang, "Состояние неизвестно", "State unknown")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    !checkEnabled -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                tr(appLang, "Проверка обновлений отключена в настройках. Приложение не ходит на GitHub.", "Update checks are off in Settings. The app does not contact GitHub."),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(onClick = onOpenSettings, shape = RoundedCornerShape(14.dp)) {
                            Text(tr(appLang, "Открыть настройки", "Open Settings"))
                        }
                    }
                    state.kind == UpdateKind.CHECKING || state.kind == UpdateKind.IDLE -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(26.dp))
                            Text(tr(appLang, "Проверяем серверы репозитория GitHub…", "Checking the GitHub repository servers…"), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    state.kind == UpdateKind.SKIPPED_WIFI -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                tr(appLang, "Автопроверка пропущена: сеть мобильная, а включён режим «только Wi-Fi». Нажми «Проверить снова» — ручная проверка работает в любой сети.", "Auto-check skipped: the network is metered and Wi-Fi-only mode is on. Tap “Check again” — manual checks work on any network."),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    state.kind == UpdateKind.ERROR -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    tr(appLang, "Не удается подключиться к серверам репо, чтобы проверить актуальность версии.", "Could not reach the repo servers to check the version."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (state.error.isNotBlank()) {
                                    Text(state.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                        OutlinedButton(onClick = onRecheck, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(tr(appLang, "Повторить", "Retry"))
                        }
                    }
                    state.kind == UpdateKind.UP_TO_DATE -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                tr(appLang, "Установлена самая новая версия, действий не требуется.", "You are on the latest version — nothing to do."),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    state.kind == UpdateKind.AVAILABLE -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UpdateBadge()
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    tr(appLang, "Доступно обновление! Требуются действия.", "Update available! Action required."),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (release != null) {
                                    Text(
                                        "${release.name} · ${formatSize(release.apkSize, appLang)}" +
                                            if (release.publishedAt.isNotBlank()) " · ${release.publishedAt.take(10)}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = onDownload,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(tr(appLang, "Скачать обновление", "Download update"), fontWeight = FontWeight.Bold)
                        }
                    }
                    state.kind == UpdateKind.DOWNLOADING -> {
                        val total = state.totalBytes
                        val downloaded = state.downloadedBytes
                        val percent = if (total > 0) (downloaded * 100 / total) else -1L
                        Text(tr(appLang, "Скачиваем обновление…", "Downloading update…"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (percent >= 0) {
                            LinearProgressIndicator(progress = { downloaded.toFloat() / total.toFloat() }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "$percent% · ${formatSize(downloaded, appLang)} / ${formatSize(total, appLang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                tr(appLang, "Скачиваем… ${formatSize(downloaded, appLang)}", "Downloading… ${formatSize(downloaded, appLang)}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    state.kind == UpdateKind.READY -> {
                        val pulseTransition = rememberInfiniteTransition(label = "installPulse")
                        val pulse by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.045f,
                            animationSpec = infiniteRepeatable(tween(620, easing = LinearEasing), RepeatMode.Reverse),
                            label = "installPulseScale"
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                tr(appLang, "Загружено. Нажми «Установить» — Android откроет установщик.", "Downloaded. Tap “Install” — Android will open the installer."),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = onInstall,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                        ) {
                            Text(tr(appLang, "Установить обновление", "Install update"), fontWeight = FontWeight.Bold)
                        }
                    }
                    state.kind == UpdateKind.INSTALLING -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(26.dp))
                            Text(tr(appLang, "Открываем установщик Android…", "Opening the Android installer…"), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Paired PC server version and compatibility.
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(appLang, "Сервер на ПК", "PC server"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (serverInfo == null) {
                    Text(
                        tr(appLang, "Сервер не подключён — версия сервера сейчас недоступна. Подключись к ПК, и тут появится его версия.", "No server connected — its version is unavailable right now. Connect to a PC and its version will show here."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val serverName = serverInfo.nick.ifBlank { serverInfo.name }
                    InfoRow(tr(appLang, "Имя сервера", "Server name"), serverName)
                    if (serverInfo.build > 0) {
                        InfoRow(
                            tr(appLang, "Версия сервера", "Server version"),
                            serverInfo.buildName.ifBlank { "build ${serverInfo.build}" } + " (build ${serverInfo.build})"
                        )
                        Text(
                            when {
                                serverInfo.build == currentBuild -> tr(appLang, "Версии приложения и сервера совпадают.", "App and server versions match.")
                                serverInfo.build < currentBuild -> tr(appLang, "Сервер старше приложения: часть новых функций может не работать. Обнови сервер на ПК (AppImage из релиза).", "The server is older than the app: some new features may not work. Update the server on the PC (AppImage from releases).")
                                else -> tr(appLang, "Сервер новее приложения: доступно обновление приложения (см. карточку выше).", "The server is newer than the app: an app update is available (see the card above).")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        InfoRow(tr(appLang, "Версия сервера", "Server version"), tr(appLang, "старая (номер билда не передаёт)", "legacy (no build number reported)"))
                        Text(
                            tr(appLang, "Точную совместимость проверить нельзя: обнови сервер на ПК до актуального билда.", "Exact compatibility cannot be checked: update the PC server to a current build."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (release != null && release.body.isNotBlank()) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr(appLang, "Что нового в ${release.tagName}", "What's new in ${release.tagName}"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    MarkdownBody(
                        text = release.body,
                        modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onRecheck,
            enabled = checkEnabled && state.kind != UpdateKind.CHECKING && state.kind != UpdateKind.DOWNLOADING,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(tr(appLang, "Проверить обновления снова", "Check for updates again"))
        }
    }
}
