package com.andrew1284prod.andrewbridge

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun TerminalScreen(
    conn: PcConnection,
    appLang: AppLang,
    busyMessage: String?,
    terminalSessions: List<TerminalSessionInfo>,
    selectedTerminalId: String?,
    terminalOutput: String,
    terminalInput: String,
    onTerminalInputChange: (String) -> Unit,
    onTerminalOutputClear: () -> Unit,
    onCreateSession: () -> Unit,
    onCloseSession: () -> Unit,
    onSelectSession: (String) -> Unit,
    onSendData: (String) -> Unit,
) {
    if (conn.isWindows) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(tr(appLang, "Терминал", "Terminal"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                tr(appLang, "Недоступно, эксклюзив для Linux.", "Unavailable, Linux exclusive."),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                tr(appLang, "Windows-сервер не поддерживает PTY-сессии терминала. Остальные функции — файлы, заметки, медиа, мониторинг и геймпад — работают как обычно.", "The Windows server does not support terminal PTY sessions. Everything else — files, notes, media, monitoring and gamepad — works as usual."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        val terminalScrollState = rememberScrollState()
        LaunchedEffect(terminalOutput) {
            terminalScrollState.animateScrollTo(terminalScrollState.maxValue)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr(appLang, "Терминал на ПК", "Terminal on PC"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        conn.baseUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onCreateSession,
                                enabled = busyMessage == null,
                                modifier = Modifier.weight(1f).height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(tr(appLang, "Новая сессия", "New session"), fontWeight = FontWeight.Bold)
                            }
                            if (selectedTerminalId != null) {
                                OutlinedButton(
                                    onClick = onCloseSession,
                                    modifier = Modifier.height(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(tr(appLang, "Закрыть", "Close"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        if (terminalSessions.isEmpty()) {
                            Text(
                                tr(appLang, "Сессий пока нет. Создай первую — shell запустится прямо на ПК.", "No sessions yet. Create the first one — a shell will start right on the PC."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                terminalSessions.forEach { session ->
                                    val label = "${session.shell.substringAfterLast('/')} #${session.pid}" + if (session.alive) "" else tr(appLang, " (завершена)", " (ended)")
                                    if (session.id == selectedTerminalId) {
                                        Button(
                                            onClick = { onSelectSession(session.id) },
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(label, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onSelectSession(session.id) },
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(label, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp)
                                    .verticalScroll(terminalScrollState)
                                    .padding(12.dp)
                            ) {
                                SelectionContainer {
                                    Text(
                                        terminalOutput.ifBlank { tr(appLang, "Вывод появится здесь после первой команды.", "Output will appear here after the first command.") },
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = terminalInput,
                                onValueChange = onTerminalInputChange,
                                label = { Text(tr(appLang, "Команда", "Command")) },
                                placeholder = { Text("ls -la ~/.local/share/andrew-bridge/andrewsbridgedata") },
                                modifier = Modifier.weight(1f),
                                maxLines = 3,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                            )
                            Button(
                                onClick = {
                                    onSendData(terminalInput + '\r')
                                    onTerminalInputChange("")
                                },
                                enabled = busyMessage == null && selectedTerminalId != null && terminalInput.isNotBlank(),
                                modifier = Modifier.height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(tr(appLang, "Ввод", "Send"), fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSendData(3.toChar().toString()) },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text("Ctrl+C", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = { onSendData(12.toChar().toString()) },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text("Ctrl+L", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = { onSendData("\t") },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text("Tab", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = { onSendData(27.toChar().toString() + "[A") },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text(tr(appLang, "Вверх", "Up"), style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = { onSendData(27.toChar().toString() + "[B") },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text(tr(appLang, "Вниз", "Down"), style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = { onSendData(27.toChar().toString() + "[D") },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text(tr(appLang, "Влево", "Left"), style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = { onSendData(27.toChar().toString() + "[C") },
                                enabled = selectedTerminalId != null,
                                shape = RoundedCornerShape(50)
                            ) { Text(tr(appLang, "Вправо", "Right"), style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(
                                onClick = onTerminalOutputClear,
                                shape = RoundedCornerShape(50)
                            ) { Text(tr(appLang, "Очистить вид", "Clear view"), style = MaterialTheme.typography.bodySmall) }
                        }
                        Text(
                            tr(appLang, "Настоящий PTY на ПК: сессия живёт на сервере, уход с экрана её не убивает. Сервер без авторизации — только своя сеть!", "A real PTY on the PC: the session lives on the server, leaving the screen does not kill it. Server without auth — your own network only!"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
