package com.andrew1284prod.andrewbridge

import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun RemoteThumbnail(baseUrl: String, source: String, item: RemoteFile, modifier: Modifier = Modifier, authHash: String = "") {
    var bitmap by remember(item.path, source, baseUrl, authHash) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.path, source, baseUrl, authHash) {
        try {
            bitmap = withContext(Dispatchers.IO) {
                val bytes = PcClient(baseUrl, authHash).thumbnailBytes(source, item.path)
                decodeSampledBytes(bytes, 480)
            }
        } catch (e: Exception) {
            bitmap = null
        }
    }
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                painter = painterResource(if (item.isVideo) R.drawable.ic_videocam else R.drawable.ic_image),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun HeroImage(
    bitmap: Bitmap,
    sourceRect: Rect,
    targetBoxRect: Rect,
    progress: Float,
    modifier: Modifier = Modifier
) {
    if (progress >= 1f) return
    val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
    val boxSize = targetBoxRect.size
    val endSize = if (boxSize.width / boxSize.height > aspect) {
        Size(boxSize.height * aspect, boxSize.height)
    } else {
        Size(boxSize.width, boxSize.width / aspect)
    }
    val endTopLeft = targetBoxRect.topLeft + Offset(
        (boxSize.width - endSize.width) / 2f,
        (boxSize.height - endSize.height) / 2f
    )
    val t = progress.coerceIn(0f, 1f)
    val curLeft = sourceRect.left + (endTopLeft.x - sourceRect.left) * t
    val curTop = sourceRect.top + (endTopLeft.y - sourceRect.top) * t
    val curWidth = sourceRect.width + (endSize.width - sourceRect.width) * t
    val curHeight = sourceRect.height + (endSize.height - sourceRect.height) * t
    val localLeft = curLeft - targetBoxRect.left
    val localTop = curTop - targetBoxRect.top
    val density = LocalDensity.current
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier = modifier
            .offset { IntOffset(localLeft.roundToInt(), localTop.roundToInt()) }
            .size(with(density) { curWidth.toDp() }, with(density) { curHeight.toDp() }),
        contentScale = ContentScale.Crop
    )
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}


@Composable
internal fun Sparkline(values: List<Float>, color: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
        if (values.size < 2) return@Canvas
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
        fun pointAt(index: Int): Offset {
            val v = values[index].coerceIn(0f, 100f)
            return Offset(index * stepX, size.height - (v / 100f) * size.height)
        }
        val fill = Path().apply {
            moveTo(0f, size.height)
            for (i in values.indices) {
                val p = pointAt(i)
                lineTo(p.x, p.y)
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(fill, color.copy(alpha = 0.18f))
        for (i in 0 until values.size - 1) {
            drawLine(color, pointAt(i), pointAt(i + 1), strokeWidth = 4f)
        }
    }
}

@Composable
internal fun SectionIcon(section: BridgeScreen, modifier: Modifier = Modifier, tint: Color = androidx.compose.material3.LocalContentColor.current) {
    when (section) {
        BridgeScreen.HOME -> Icon(Icons.Filled.Home, contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.APKS -> Icon(painterResource(R.drawable.ic_inventory), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.FILES -> Icon(painterResource(R.drawable.ic_folder), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.CONTROL -> Icon(painterResource(R.drawable.ic_gamepad), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.SCREEN -> Icon(painterResource(R.drawable.ic_videocam), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.NOTES -> Icon(painterResource(R.drawable.ic_description), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.TERMINAL -> Icon(painterResource(R.drawable.ic_terminal), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.MONITOR -> Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.CLIPBOARD -> Icon(painterResource(R.drawable.ic_clipboard), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.SETTINGS -> Icon(Icons.Filled.Settings, contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.UPDATES -> Icon(Icons.Filled.Refresh, contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.CREDITS -> Icon(Icons.Filled.Info, contentDescription = null, modifier = modifier, tint = tint)
    }
}

internal fun sectionLabel(section: BridgeScreen, appLang: AppLang): String = when (section) {
    BridgeScreen.HOME -> tr(appLang, "Главная", "Home")
    BridgeScreen.APKS -> tr(appLang, "Управление APK (Для разработчиков)", "APK Management (For developers)")
    BridgeScreen.FILES -> tr(appLang, "Файлы", "Files")
    BridgeScreen.CONTROL -> tr(appLang, "Управление", "Control")
    BridgeScreen.SCREEN -> tr(appLang, "Экран ПК", "PC Screen")
    BridgeScreen.NOTES -> tr(appLang, "Заметки", "Notes")
    BridgeScreen.TERMINAL -> tr(appLang, "Терминал", "Terminal")
    BridgeScreen.MONITOR -> tr(appLang, "Мониторинг", "Monitoring")
    BridgeScreen.CLIPBOARD -> tr(appLang, "Буфер обмена", "Clipboard")
    BridgeScreen.SETTINGS -> tr(appLang, "Настройки", "Settings")
    BridgeScreen.UPDATES -> tr(appLang, "Обновления приложения", "App updates")
    BridgeScreen.CREDITS -> "Credits"
}

@Composable
internal fun HomeStatCard(modifier: Modifier, value: String, label: String) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun CreditRow(role: String, name: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(role, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

// Red "!" badge marking the Updates section when a newer build exists.
@Composable
internal fun UpdateBadge() {
    Box(
        modifier = Modifier.size(22.dp).background(Color(0xFFE5484D), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text("!", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

// Mini language switch for the top bar (next to the theme button). The label
// flips letter by letter: each letter fades/slides in with a small stagger.
@Composable
internal fun LanguageMiniButton(lang: AppLang, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.18f),
        modifier = Modifier.padding(end = 4.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
            lang.name.forEachIndexed { index, ch ->
                var shown by remember(lang) { mutableStateOf(false) }
                LaunchedEffect(lang) {
                    delay(index * 70L)
                    shown = true
                }
                val alpha by animateFloatAsState(if (shown) 1f else 0f, animationSpec = tween(220), label = "langLetter")
                Text(
                    ch.toString(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer {
                        this.alpha = alpha
                        translationY = (1f - alpha) * 10f
                    }
                )
            }
        }
    }
}

// Big tappable row used by the pre-connection start menu.
@Composable
internal fun StartMenuCard(
    title: String,
    subtitle: String,
    badge: Boolean = false,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badge) {
                UpdateBadge()
                Spacer(Modifier.width(8.dp))
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SwitchRow(title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
