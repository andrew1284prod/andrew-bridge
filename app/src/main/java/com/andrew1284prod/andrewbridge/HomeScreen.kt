package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun HomeScreen(
    conn: PcConnection,
    appLang: AppLang,
    dark: Boolean,
    pcAutoconnect: Boolean,
    onPcAutoconnectChange: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onNavigate: (BridgeScreen) -> Unit,
    updateCheckEnabled: Boolean,
    updateAvailable: Boolean,
    latestRelease: ReleaseInfo?,
    updateState: UpdateUiState,
    showUpdateBadge: Boolean,
    menuHidden: Set<BridgeScreen>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF083344), Color(0xFF0E7490), Color(0xFF0F766E))))
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Andrew's Bridge", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("By andrew1284prod", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF7CFC9A)))
                        Text(conn.info.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Text(conn.baseUrl, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeStatCard(Modifier.weight(1f), conn.info.apkCount.toString(), tr(appLang, "APK", "APKs"))
                HomeStatCard(Modifier.weight(1f), (conn.info.shareCount + conn.info.inboxCount).toString(), tr(appLang, "Файлов", "Files"))
                HomeStatCard(Modifier.weight(1f), formatSize(conn.info.diskFree, appLang), tr(appLang, "Диск", "Disk"))
            }
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwitchRow(
                        title = tr(appLang, "Автоподключение к этому ПК", "Autoconnect to this PC"),
                        subtitle = tr(appLang, "Телефон сам зайдёт на ${conn.info.nick.ifBlank { conn.info.name }}, когда увидит его в сети, даже если сменился IP. Для других ПК — свой тумблер.", "The phone will sign in to ${conn.info.nick.ifBlank { conn.info.name }} by itself when it sees it on the network, even if the IP changed. Each PC has its own toggle."),
                        checked = pcAutoconnect,
                        onCheckedChange = onPcAutoconnectChange
                    )
                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tr(appLang, "Отключиться от этого ПК", "Disconnect from this PC"),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().clickable { onNavigate(BridgeScreen.UPDATES) }
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(if (dark) MaterialTheme.colorScheme.primaryContainer else Color.White)
                            .then(if (dark) Modifier else Modifier.border(1.dp, Color(0xFFE2E8F0), CircleShape)),
                        contentAlignment = Alignment.Center
                    ) {
                        SectionIcon(BridgeScreen.UPDATES, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sectionLabel(BridgeScreen.UPDATES, appLang), fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                !updateCheckEnabled -> tr(appLang, "Проверка обновлений отключена", "Update checks are off")
                                updateAvailable -> tr(appLang, "Доступна версия ${latestRelease?.tagName ?: ""} — нажми, чтобы обновить", "Version ${latestRelease?.tagName ?: ""} is available — tap to update")
                                latestRelease != null -> tr(appLang, "Установлена самая новая версия (${latestRelease?.tagName ?: ""})", "You're on the latest version (${latestRelease?.tagName ?: ""})")
                                updateState.kind == UpdateKind.ERROR -> tr(appLang, "Не удалось проверить обновления", "Could not check for updates")
                                updateState.kind == UpdateKind.SKIPPED_WIFI -> tr(appLang, "Автопроверка пропущена (только Wi-Fi)", "Auto-check skipped (Wi-Fi only)")
                                else -> tr(appLang, "Проверяем релизы на GitHub…", "Checking GitHub releases…")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showUpdateBadge && updateAvailable) {
                        UpdateBadge()
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Text(tr(appLang, "Быстрый доступ", "Quick access"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        val quickSections = listOf(BridgeScreen.FILES, BridgeScreen.CLIPBOARD, BridgeScreen.CONTROL, BridgeScreen.NOTES, BridgeScreen.MONITOR, BridgeScreen.SETTINGS).filter { it !in menuHidden }
        items(quickSections.chunked(2)) { rowSections ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                for (section in rowSections) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.weight(1f).clickable { onNavigate(section) }
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .background(if (dark) MaterialTheme.colorScheme.primaryContainer else Color.White)
                                    .then(if (dark) Modifier else Modifier.border(1.dp, Color(0xFFE2E8F0), CircleShape)),
                                contentAlignment = Alignment.Center
                            ) {
                                SectionIcon(section, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(sectionLabel(section, appLang), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (rowSections.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (DEV_MENU_SECTIONS.any { it in menuHidden }) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr(appLang, "Разделы для разработчиков скрыты — включи их в Настройки → Разделы меню.", "Developer sections are hidden — enable them in Settings → Drawer sections."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onNavigate(BridgeScreen.SETTINGS) }) { Text(tr(appLang, "Настройки", "Settings")) }
                    }
                }
            }
        }
        item {
            Text(
                "Andrew's Bridge · By andrew1284prod",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}
