package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun ApksScreen(
    conn: PcConnection,
    appLang: AppLang,
    apks: List<RemoteFile>,
    apkSearch: String,
    onApkSearchChange: (String) -> Unit,
    apkInstalledTick: Int,
    busyMessage: String?,
    onRefresh: () -> Unit,
    onDownloadAndInstall: (RemoteFile) -> Unit,
) {
    val context = LocalContext.current
    val filtered = if (apkSearch.isBlank()) apks else apks.filter {
        it.name.contains(apkSearch, ignoreCase = true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = apkSearch,
                    onValueChange = onApkSearchChange,
                    label = { Text(tr(appLang, "Поиск APK", "Search APKs")) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить", "Update"), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr(appLang, "APK пока не видно", "No APKs visible yet"), fontWeight = FontWeight.SemiBold)
                        Text(tr(appLang, "Положи .apk файлы в папку на ПК:\n${conn.info.apkDir}\nи нажми кнопку обновления рядом с поиском.", "Put .apk files into the folder on the PC:\n${conn.info.apkDir}\nand tap the refresh button next to search."), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
        items(filtered, key = { it.path }) { item ->
            val installedVc = remember(item.path, item.packageName, apkInstalledTick) {
                installedVersionCode(context, item.packageName)
            }
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_inventory), contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(
                                when {
                                    item.versionName.isNotBlank() -> tr(appLang, "Версия ${item.versionName} (build ${item.versionCode})", "Version ${item.versionName} (build ${item.versionCode})")
                                    item.versionCode > 0L -> "Build ${item.versionCode}"
                                    else -> tr(appLang, "Версия не прочитана (перезапусти сервер)", "Version unreadable (restart the server)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${formatSize(item.size, appLang)} • ${formatDate(item.modified)}" +
                                    when {
                                        installedVc == null -> tr(appLang, " • не установлено", " • not installed")
                                        item.versionCode > installedVc -> tr(appLang, " • на телефоне build $installedVc, доступно обновление", " • phone has build $installedVc, update available")
                                        installedVc > item.versionCode && item.versionCode > 0L -> tr(appLang, " • на телефоне новее (build $installedVc)", " • phone is newer (build $installedVc)")
                                        else -> tr(appLang, " • уже установлена эта версия", " • this version is already installed")
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        when {
                            installedVc == null -> {
                                Button(
                                    onClick = { onDownloadAndInstall(item) },
                                    enabled = busyMessage == null,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(tr(appLang, "Установить", "Install"))
                                }
                            }
                            item.versionCode > installedVc -> {
                                Button(
                                    onClick = { onDownloadAndInstall(item) },
                                    enabled = busyMessage == null,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(tr(appLang, "Обновить", "Update"))
                                }
                                OutlinedButton(
                                    onClick = { uninstallPackage(context, item.packageName) },
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { onDownloadAndInstall(item) },
                                    enabled = busyMessage == null,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(tr(appLang, "Переустановить", "Reinstall"))
                                }
                                OutlinedButton(
                                    onClick = { uninstallPackage(context, item.packageName) },
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
