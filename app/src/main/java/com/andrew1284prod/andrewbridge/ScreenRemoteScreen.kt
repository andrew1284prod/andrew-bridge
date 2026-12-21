package com.andrew1284prod.andrewbridge

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
private fun KeyBtn(
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onTap: () -> Unit = {},
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
) {
    val bg = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .pointerInput(label, active, onHoldStart, onHoldEnd) {
                detectTapGestures(
                    onPress = {
                        if (onHoldStart != null && onHoldEnd != null) {
                            onHoldStart()
                            tryAwaitRelease()
                            onHoldEnd()
                        } else {
                            tryAwaitRelease()
                        }
                    },
                    onTap = { if (onHoldStart == null) onTap() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
internal fun ScreenRemoteScreen(
    conn: PcConnection,
    appLang: AppLang,
    onBackToControl: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val screenPrefs = remember { ctx.getSharedPreferences("screen_remote_prefs", android.content.Context.MODE_PRIVATE) }
    var frame by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var error by remember { mutableStateOf("") }
    var streaming by remember { mutableStateOf(true) }
    var fps by remember { mutableStateOf(screenPrefs.getFloat("fps", 2f).coerceIn(1f, 20f)) }
    var quality by remember { mutableStateOf(screenPrefs.getInt("quality", 55)) }
    var maxWidth by remember { mutableStateOf(screenPrefs.getInt("maxWidth", 1280)) }
    var imageSize by remember { mutableStateOf(IntSize.Zero) }
    var cursor by remember { mutableStateOf(Offset.Zero) }
    var cursorReady by remember { mutableStateOf(false) }

    // mouse holds
    var lmbHeld by remember { mutableStateOf(false) }
    var rmbHeld by remember { mutableStateOf(false) }
    val inputDispatcher = remember { Dispatchers.IO.limitedParallelism(1) }
    var heldKeys by remember { mutableStateOf(setOf<String>()) }
    // Mouse move throttling: accumulate deltas, send at most 10 times/sec.
    val mouseAccum = remember { object { var dx = 0; var dy = 0 } }
    val mouseLock = remember { kotlinx.coroutines.sync.Mutex() }
    LaunchedEffect(conn.baseUrl) {
        while (true) {
            delay(100) // 10 Hz
            var dx = 0
            var dy = 0
            mouseLock.lock()
            try { dx = mouseAccum.dx; dy = mouseAccum.dy; mouseAccum.dx = 0; mouseAccum.dy = 0 } finally { mouseLock.unlock() }
            if (dx != 0 || dy != 0) {
                withContext(Dispatchers.IO) {
                    runCatching { PcClient(conn.baseUrl, conn.authHash).mouseMove(dx.coerceIn(-400, 400), dy.coerceIn(-400, 400), smoothMs = 90) }
                }
            }
        }
    }
    fun queueMouseMove(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        scope.launch {
            mouseLock.lock()
            try { mouseAccum.dx += dx; mouseAccum.dy += dy } finally { mouseLock.unlock() }
        }
    }
    fun sendKeyTap(key: String) {
        scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).sendKey(key, emptyList(), "press") } }
    }
    fun sendKeyDown(key: String) {
        if (key in heldKeys) return
        heldKeys = heldKeys + key
        scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).sendKey(key, emptyList(), "down") } }
    }
    fun sendKeyUp(key: String) {
        if (key !in heldKeys) return
        heldKeys = heldKeys - key
        scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).sendKey(key, emptyList(), "up") } }
    }
    fun toggleHoldKey(key: String) {
        if (key in heldKeys) sendKeyUp(key) else sendKeyDown(key)
    }

    LaunchedEffect(conn.baseUrl, streaming, fps, quality, maxWidth) {
        while (streaming) {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    PcClient(conn.baseUrl, conn.authHash).screenSnapshot(quality = quality, maxWidth = maxWidth)
                }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    frame?.recycle()
                    frame = bmp
                    error = ""
                }
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            }
            delay((1000f / fps).toLong().coerceAtLeast(20L))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(tr(appLang, "Экран ПК", "PC Screen"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val bmp = frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = tr(appLang, "Экран ПК", "PC screen"),
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged {
                                    imageSize = it
                                    if (!cursorReady && it.width > 0 && it.height > 0) {
                                        cursor = Offset(it.width / 2f, it.height / 2f)
                                        cursorReady = true
                                    }
                                }
                                .pointerInput(conn.baseUrl, imageSize, lmbHeld, rmbHeld) {
                                    detectTapGestures { pos ->
                                        cursor = pos
                                        cursorReady = true
                                        scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).mouseClick("left") } }
                                    }
                                }
                                .pointerInput(conn.baseUrl, imageSize, lmbHeld, rmbHeld) {
                                    detectDragGestures(
                                        onDragStart = { pos -> cursor = pos; cursorReady = true },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            cursor = Offset(
                                                (cursor.x + dragAmount.x).coerceIn(0f, imageSize.width.toFloat().coerceAtLeast(1f)),
                                                (cursor.y + dragAmount.y).coerceIn(0f, imageSize.height.toFloat().coerceAtLeast(1f))
                                            )
                                            cursorReady = true
                                            val dx = (dragAmount.x * 1.8f).toInt()
                                                val dy = (dragAmount.y * 1.8f).toInt()
                                                queueMouseMove(dx, dy)
                                        }
                                    )
                                },
                            contentScale = ContentScale.Fit
                        )
                    }
                    if (cursorReady) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((cursor.x - with(density) { 7.dp.toPx() }).roundToInt(), (cursor.y - with(density) { 7.dp.toPx() }).roundToInt()) }
                                .size(14.dp)
                                .background(Color.White.copy(alpha = 0.9f), CircleShape)
                                .border(2.dp, Color.Black.copy(alpha = 0.8f), CircleShape)
                        )
                    }
                }
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Mouse controls
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { streaming = !streaming }, shape = RoundedCornerShape(14.dp)) {
                Text(if (streaming) tr(appLang, "Пауза", "Pause") else tr(appLang, "Старт", "Start"))
            }
            OutlinedButton(onClick = { scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).mouseClick("left") } } }, shape = RoundedCornerShape(14.dp)) { Text("ЛКМ") }
            OutlinedButton(onClick = { scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).mouseClick("right") } } }, shape = RoundedCornerShape(14.dp)) { Text("ПКМ") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = lmbHeld, onClick = {
                val next = !lmbHeld; lmbHeld = next
                scope.launch(inputDispatcher) { runCatching { if (next) PcClient(conn.baseUrl, conn.authHash).mouseDown("left") else PcClient(conn.baseUrl, conn.authHash).mouseUp("left") } }
            }, label = { Text(if (lmbHeld) "ЛКМ зажата" else "Зажать ЛКМ") })
            FilterChip(selected = rmbHeld, onClick = {
                val next = !rmbHeld; rmbHeld = next
                scope.launch(inputDispatcher) { runCatching { if (next) PcClient(conn.baseUrl, conn.authHash).mouseDown("right") else PcClient(conn.baseUrl, conn.authHash).mouseUp("right") } }
            }, label = { Text(if (rmbHeld) "ПКМ зажата" else "Зажать ПКМ") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).mouseScroll(3) } } }, shape = RoundedCornerShape(14.dp)) { Text("Scroll ↑") }
            OutlinedButton(onClick = { scope.launch(inputDispatcher) { runCatching { PcClient(conn.baseUrl, conn.authHash).mouseScroll(-3) } } }, shape = RoundedCornerShape(14.dp)) { Text("Scroll ↓") }
        }

        // Keyboard emulator
        Text(tr(appLang, "Клавиатура", "Keyboard"), fontWeight = FontWeight.SemiBold)
        Text(tr(appLang, "Ctrl/Alt/Shift/Super: тап = зажать/отпустить (для сочетаний). Остальные клавиши — реальное нажатие/удержание.", "Ctrl/Alt/Shift/Super: tap to hold/release (for combos). Other keys: real press/hold."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Esc" to "Escape", "Tab" to "Tab", "◀" to "Left", "▼" to "Down", "▲" to "Up", "▶" to "Right").forEach { (l, k) ->
                KeyBtn(l, Modifier.weight(1f), onTap = { sendKeyTap(k) }, onHoldStart = { sendKeyDown(k) }, onHoldEnd = { sendKeyUp(k) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("1","2","3","4","5","6","7","8","9","0").forEach { k ->
                KeyBtn(k, Modifier.weight(1f), onTap = { sendKeyTap(k) }, onHoldStart = { sendKeyDown(k) }, onHoldEnd = { sendKeyUp(k) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("q","w","e","r","t","y","u","i","o","p").forEach { k ->
                KeyBtn(k.uppercase(), Modifier.weight(1f), onTap = { sendKeyTap(k) }, onHoldStart = { sendKeyDown(k) }, onHoldEnd = { sendKeyUp(k) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("a","s","d","f","g","h","j","k","l").forEach { k ->
                KeyBtn(k.uppercase(), Modifier.weight(1f), onTap = { sendKeyTap(k) }, onHoldStart = { sendKeyDown(k) }, onHoldEnd = { sendKeyUp(k) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            KeyBtn("Shift", Modifier.weight(1.3f), active = heldKeys.contains("Shift_L"), onTap = { toggleHoldKey("Shift_L") })
            listOf("z","x","c","v","b","n","m").forEach { k ->
                KeyBtn(k.uppercase(), Modifier.weight(1f), onTap = { sendKeyTap(k) }, onHoldStart = { sendKeyDown(k) }, onHoldEnd = { sendKeyUp(k) })
            }
            KeyBtn("Bksp", Modifier.weight(1.3f), onTap = { sendKeyTap("BackSpace") }, onHoldStart = { sendKeyDown("BackSpace") }, onHoldEnd = { sendKeyUp("BackSpace") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            KeyBtn("Ctrl", Modifier.weight(1f), active = heldKeys.contains("Control_L"), onTap = { toggleHoldKey("Control_L") })
            KeyBtn("Super", Modifier.weight(1f), active = heldKeys.contains("Super_L"), onTap = { toggleHoldKey("Super_L") })
            KeyBtn("Alt", Modifier.weight(1f), active = heldKeys.contains("Alt_L"), onTap = { toggleHoldKey("Alt_L") })
            KeyBtn("Space", Modifier.weight(2.2f), onTap = { sendKeyTap("space") }, onHoldStart = { sendKeyDown("space") }, onHoldEnd = { sendKeyUp("space") })
            KeyBtn("-", Modifier.weight(0.8f), onTap = { sendKeyTap("minus") }, onHoldStart = { sendKeyDown("minus") }, onHoldEnd = { sendKeyUp("minus") })
            KeyBtn(".", Modifier.weight(0.8f), onTap = { sendKeyTap("period") }, onHoldStart = { sendKeyDown("period") }, onHoldEnd = { sendKeyUp("period") })
            KeyBtn("Enter", Modifier.weight(1.2f), onTap = { sendKeyTap("Return") }, onHoldStart = { sendKeyDown("Return") }, onHoldEnd = { sendKeyUp("Return") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("F1","F2","F3","F4","F5","F6","F7","F8","F9","F10","F11","F12").forEach { k ->
                KeyBtn(k, Modifier.weight(1f), onTap = { sendKeyTap(k) }, onHoldStart = { sendKeyDown(k) }, onHoldEnd = { sendKeyUp(k) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            KeyBtn("Home", Modifier.weight(1f), onTap = { sendKeyTap("Home") })
            KeyBtn("End", Modifier.weight(1f), onTap = { sendKeyTap("End") })
            KeyBtn("PgUp", Modifier.weight(1f), onTap = { sendKeyTap("Page_Up") })
            KeyBtn("PgDn", Modifier.weight(1f), onTap = { sendKeyTap("Page_Down") })
            KeyBtn("Del", Modifier.weight(1f), onTap = { sendKeyTap("Delete") })
            KeyBtn("Ins", Modifier.weight(1f), onTap = { sendKeyTap("Insert") })
        }

        // FPS/quality/width at bottom
        Text(tr(appLang, "FPS / качество / ширина", "FPS / quality / width"), fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1f, 2f, 4f, 8f, 10f, 15f, 20f).forEach { v -> FilterChip(selected = fps == v, onClick = { fps = v; screenPrefs.edit().putFloat("fps", v).apply() }, label = { Text("${v.toInt()} fps") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(35, 55, 75).forEach { v -> FilterChip(selected = quality == v, onClick = { quality = v; screenPrefs.edit().putInt("quality", v).apply() }, label = { Text("Q$v") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(854, 1280, 1600).forEach { v -> FilterChip(selected = maxWidth == v, onClick = { maxWidth = v; screenPrefs.edit().putInt("maxWidth", v).apply() }, label = { Text("${v}w") }) }
        }

        OutlinedButton(onClick = onBackToControl, shape = RoundedCornerShape(14.dp)) {
            Text(tr(appLang, "К управлению", "To control"))
        }
    }
}
