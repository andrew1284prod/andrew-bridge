package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun MonitorScreenContent(
    conn: PcConnection,
    monitorData: PcMonitor,
    cpuHistory: List<Float>,
    memHistory: List<Float>,
    appLang: AppLang
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr(appLang, "Мониторинг ПК", "PC monitoring"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    conn.baseUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        if (monitorData.uptimeSec == 0L && monitorData.processCount == 0) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(tr(appLang, "Загружаем данные с ПК…", "Loading data from PC…"), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(appLang, "Процессор", "CPU"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(
                            "${monitorData.cpuPercent}%".trimEnd('.','0').trimEnd('.'),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (cpuHistory.size >= 2) {
                        Sparkline(cpuHistory.toList(), MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { (monitorData.cpuPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        tr(appLang, "Load average: ${monitorData.load1} / ${monitorData.load5} / ${monitorData.load15} • процессов: ${monitorData.processCount} • аптайм: ${formatUptime(monitorData.uptimeSec, appLang)}", "Load average: ${monitorData.load1} / ${monitorData.load5} / ${monitorData.load15} • processes: ${monitorData.processCount} • uptime: ${formatUptime(monitorData.uptimeSec, appLang)}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(appLang, "Память", "Memory"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(
                            "${monitorData.memPercent}%",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (memHistory.size >= 2) {
                        Sparkline(memHistory.toList(), MaterialTheme.colorScheme.secondary)
                    }
                    LinearProgressIndicator(
                        progress = { (monitorData.memPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        tr(appLang, "${formatSize(monitorData.memUsedKb * 1024L, appLang)} из ${formatSize(monitorData.memTotalKb * 1024L, appLang)} • swap: ${monitorData.swapPercent}%", "${formatSize(monitorData.memUsedKb * 1024L, appLang)} of ${formatSize(monitorData.memTotalKb * 1024L, appLang)} • swap: ${monitorData.swapPercent}%"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (monitorData.gpus.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    monitorData.gpus.forEach { gpu ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        gpu.name.ifBlank { tr(appLang, "Видеокарта", "GPU") },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                    val temp = gpu.tempC
                                    if (temp != null) {
                                        Text(
                                            "$temp °C",
                                            fontWeight = FontWeight.Bold,
                                            color = if (temp >= 80f) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                val usage = gpu.usagePercent
                                if (usage != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            tr(appLang, "Загрузка GPU", "GPU usage"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "$usage%",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (usage / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                val memTotal = gpu.memTotalMb
                                val memUsed = gpu.memUsedMb
                                if (memTotal != null && memTotal > 0 && memUsed != null) {
                                    val memPct = gpu.memPercent ?: (100f * memUsed / memTotal)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            tr(appLang, "Видеопамять: $memUsed / $memTotal МБ", "VRAM: $memUsed / $memTotal MB"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${"%.1f".format(memPct)}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (memPct / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(appLang, "Диск и сеть", "Disk and network"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        tr(appLang, "Диск занят на ${monitorData.diskPercent}% • свободно ${formatSize(monitorData.diskFree, appLang)}", "Disk used ${monitorData.diskPercent}% • free ${formatSize(monitorData.diskFree, appLang)}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (monitorData.diskPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (monitorData.netIface.isNotBlank()) {
                        Text(
                            tr(appLang, "Сеть ${monitorData.netIface}: входящий ${formatSize(monitorData.netRxBps, appLang)}/с • исходящий ${formatSize(monitorData.netTxBps, appLang)}/с", "Network ${monitorData.netIface}: in ${formatSize(monitorData.netRxBps, appLang)}/s • out ${formatSize(monitorData.netTxBps, appLang)}/s"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
        if (monitorData.temps.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr(appLang, "Температуры", "Temperatures"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        monitorData.temps.forEach { temp ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    temp.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                Text(
                                    "${temp.celsius} °C",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (temp.celsius >= 80f) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                tr(appLang, "Данные обновляются каждые 2 секунды, пока открыт раздел.", "Data refreshes every 2 seconds while this section is open."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
