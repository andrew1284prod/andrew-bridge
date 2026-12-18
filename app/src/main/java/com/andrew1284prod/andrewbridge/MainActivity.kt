package com.andrew1284prod.andrewbridge

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ActivityInfo
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AndrewBridgeApp()
        }
    }
}

private fun tr(lang: AppLang, ru: String, en: String): String = if (lang == AppLang.EN) en else ru

// For top-level helpers without a composition scope: device locale only.
private fun deviceTr(ru: String, en: String): String =
    tr(resolveAppLang("auto", Locale.getDefault().language), ru, en)

private fun presetDisplayName(layout: GamepadLayout, lang: AppLang): String = when (layout.id) {
    "standard" -> tr(lang, "Стандарт", "Standard")
    "big" -> tr(lang, "Большой", "Big")
    "compact" -> tr(lang, "Компакт", "Compact")
    "mirror" -> tr(lang, "Зеркальный", "Mirrored")
    else -> layout.name
}

private fun formatSize(
    bytes: Long,
    lang: AppLang = resolveAppLang("auto", Locale.getDefault().language)
): String {
    val locale = if (lang == AppLang.EN) Locale.ENGLISH else Locale.getDefault()
    return when {
        bytes < 1024L -> "$bytes ${tr(lang, "Б", "B")}"
        bytes < 1024L * 1024L -> String.format(locale, "%.1f ${tr(lang, "КБ", "KB")}", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format(locale, "%.1f ${tr(lang, "МБ", "MB")}", bytes / (1024.0 * 1024.0))
        else -> String.format(locale, "%.2f ${tr(lang, "ГБ", "GB")}", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

private fun formatDurationUs(us: Long): String {
    if (us <= 0L) return "0:00"
    val totalSec = us / 1000000L
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}

private fun formatUptime(
    sec: Long,
    lang: AppLang = resolveAppLang("auto", Locale.getDefault().language)
): String {
    if (sec <= 0L) return "—"
    val days = sec / 86400
    val hours = (sec % 86400) / 3600
    val minutes = (sec % 3600) / 60
    return when {
        days > 0 -> tr(lang, "${days}д ${hours}ч", "${days}d ${hours}h")
        hours > 0 -> tr(lang, "${hours}ч ${minutes}мин", "${hours}h ${minutes}min")
        else -> tr(lang, "${minutes}мин", "${minutes}min")
    }
}

private fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(epochSeconds * 1000L))
}

private fun normalizeBaseUrl(raw: String): String {
    val trimmed = raw.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
    return if (trimmed.isBlank()) "" else "http://$trimmed"
}

private fun hasPostNotificationsPermission(context: Context): Boolean {
    return Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

private fun isListenerGranted(context: Context): Boolean {
    return try {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    } catch (e: Exception) {
        false
    }
}

fun readPhoneClipboard(context: Context): String? {
    return try {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = manager?.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        clip.getItemAt(0).coerceToText(context)?.toString()
    } catch (e: Exception) {
        null
    }
}

fun writePhoneClipboard(context: Context, text: String) {
    try {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        manager?.setPrimaryClip(ClipData.newPlainText("Andrew's Bridge", text))
    } catch (e: Exception) {
        // background clipboard writes may be restricted by Android
    }
}

fun showLocalNotification(context: Context, title: String, text: String) {
    try {
        if (!hasPostNotificationsPermission(context)) return
        val channelId = "pc_bridge_messages"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, deviceTr("Сообщения с ПК", "Messages from PC"), NotificationManager.IMPORTANCE_DEFAULT)
            manager.createNotificationChannel(channel)
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title.ifBlank { deviceTr("ПК", "PC") })
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
    } catch (e: Exception) {
        // best effort
    }
}

private fun mimeFor(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

private fun openInstaller(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, deviceTr("Не удалось открыть установщик: ${e.message}", "Could not open installer: ${e.message}"), Toast.LENGTH_LONG).show()
    }
}

private fun installedVersionCode(context: Context, packageName: String): Long? {
    if (packageName.isBlank()) return null
    return try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(packageName, 0).longVersionCode
    } catch (e: Exception) {
        null
    }
}

private fun uninstallPackage(context: Context, packageName: String) {
    if (packageName.isBlank()) return
    try {
        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))
    } catch (e: Exception) {
        Toast.makeText(context, deviceTr("Не удалось открыть удаление: ${e.message}", "Could not open uninstaller: ${e.message}"), Toast.LENGTH_LONG).show()
    }
}

private fun saveToDownloads(context: Context, file: File, displayName: String): Boolean {
    return try {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeFor(displayName))
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/AndrewBridge")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { input -> input.copyTo(out) }
        } ?: return false
        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        true
    } catch (e: Exception) {
        false
    }
}

private fun loadSampledBitmap(file: File, maxDimension: Int = 1080): Bitmap? {
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, options)
    } catch (e: Exception) {
        null
    }
}

private fun decodeSampledBytes(bytes: ByteArray, maxDimension: Int = 1080): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (e: Exception) {
        null
    }
}

private fun navigationDepth(key: String): Int {
    if (key == "root") return 0
    val path = key.substringAfter(":", "")
    return if (path.isEmpty()) 1 else 1 + path.count { it == '/' } + 1
}

private fun formatDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

private fun saveBytesToGallery(context: Context, bytes: ByteArray, displayName: String, mimeType: String): Boolean {
    return try {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/AndrewBridge")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        true
    } catch (e: Exception) {
        false
    }
}

private fun saveFileToGallery(context: Context, file: File, displayName: String, mimeType: String): Boolean {
    return try {
        val resolver = context.contentResolver
        val isVideo = mimeType.startsWith("video/")
        val isImage = mimeType.startsWith("image/")
        val collection = when {
            isVideo -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            isImage -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
        }
        val relativePath = when {
            isVideo -> "Movies/AndrewBridge"
            isImage -> "Pictures/AndrewBridge"
            else -> "Download/AndrewBridge"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { input -> input.copyTo(out) }
        } ?: return false
        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        true
    } catch (e: Exception) {
        false
    }
}

private fun openFileIntent(context: Context, file: File, mimeType: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, deviceTr("Не удалось открыть файл: ${e.message}", "Could not open file: ${e.message}"), Toast.LENGTH_LONG).show()
    }
}

private fun shareCacheFile(context: Context, file: File, mimeType: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, deviceTr("Поделиться файлом", "Share file")))
    } catch (e: Exception) {
        Toast.makeText(context, deviceTr("Не удалось поделиться: ${e.message}", "Could not share: ${e.message}"), Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun RemoteThumbnail(baseUrl: String, source: String, item: RemoteFile, modifier: Modifier = Modifier, authHash: String = "") {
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
private fun HeroImage(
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
private fun InfoRow(label: String, value: String) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AndrewBridgeApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pcbridge", Context.MODE_PRIVATE) }
    var themeMode by remember {
        mutableStateOf(
            try {
                ThemeMode.valueOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
            } catch (e: Exception) {
                ThemeMode.SYSTEM
            }
        )
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val revealAnim = remember { Animatable(0f) }
    var revealBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var revealMaxRadius by remember { mutableStateOf(0f) }
    var themeButtonCenter by remember { mutableStateOf(Offset.Zero) }

    val staticScheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFFB7A6FF),
            onPrimary = Color(0xFF1D1038),
            secondary = Color(0xFF7DE8C3),
            background = Color(0xFF121218),
            surface = Color(0xFF1D1D28),
            surfaceVariant = Color(0xFF2B2B3D),
            onSurface = Color(0xFFEDEDF5),
            onSurfaceVariant = Color(0xFFB9B9CC)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF5B3DF5),
            onPrimary = Color.White,
            secondary = Color(0xFF00796B),
            background = Color(0xFFF7F5FF),
            surface = Color.White,
            surfaceVariant = Color(0xFFF0EBFF),
            onSurface = Color(0xFF1B1B26),
            onSurfaceVariant = Color(0xFF5A5A6E)
        )
    }
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        staticScheme
    }

    var connection by remember { mutableStateOf<PcConnection?>(null) }
    val discovered = remember { mutableStateListOf<DiscoveredPc>() }
    var manualAddress by remember { mutableStateOf(prefs.getString("saved_address", "") ?: "") }
    var savedName by remember { mutableStateOf(prefs.getString("saved_name", "") ?: "") }
    var savedBase by remember { mutableStateOf(prefs.getString("saved_base", "") ?: "") }
    var savedNick by remember {
        mutableStateOf(
            (prefs.getString("saved_nick", "") ?: "").ifBlank { prefs.getString("saved_name", "") ?: "" }
        )
    }
    var autoconnectEnabled by remember { mutableStateOf(prefs.getBoolean("autoconnect_enabled", true)) }
    var connectPassword by remember { mutableStateOf("") }
    var langPref by remember { mutableStateOf(prefs.getString("app_lang", "auto") ?: "auto") }
    val deviceLanguage = remember { Locale.getDefault().language }
    val appLang = resolveAppLang(langPref, deviceLanguage)
    var screen by rememberSaveable { mutableStateOf(BridgeScreen.HOME) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var menuOrder by remember { mutableStateOf(readMenuOrder(prefs)) }
    var menuHidden by remember { mutableStateOf(readMenuHidden(prefs)) }
    fun persistMenuPrefs() {
        prefs.edit()
            .putString("menu_order", menuOrder.joinToString(",") { it.name })
            .putStringSet("menu_hidden", menuHidden.map { it.name }.toSet())
            .apply()
    }
    var apks by remember { mutableStateOf<List<RemoteFile>>(emptyList()) }
    var apkInstalledTick by remember { mutableIntStateOf(0) }
    var apkSearch by remember { mutableStateOf("") }
    var files by remember { mutableStateOf<List<RemoteFile>>(emptyList()) }
    var currentPath by remember { mutableStateOf("") }
    var filesRoot by remember { mutableStateOf<String?>(null) }
    var viewerFile by remember { mutableStateOf<RemoteFile?>(null) }
    var viewerSource by remember { mutableStateOf("shared") }
    var viewerImage by remember { mutableStateOf<Bitmap?>(null) }
    var heroBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var thumbnailRects by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var editText by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<RemoteFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<RemoteFile?>(null) }
    val filesGridState = rememberLazyGridState()
    val filesNavKey = if (filesRoot == null) "root" else "$filesRoot:$currentPath"
    val viewerZoom = remember { Animatable(0f) }
    var viewerSourceRect by remember { mutableStateOf<Rect?>(null) }
    var viewerTargetRect by remember { mutableStateOf<Rect?>(null) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableFloatStateOf(-1f) }
    val bgFile = remember { File(context.filesDir, "background/bg.img") }
    var backgroundVersion by remember { mutableIntStateOf(0) }
    var hasBackground by remember { mutableStateOf(bgFile.exists()) }
    val bgBitmap = remember(backgroundVersion) { loadSampledBitmap(bgFile) }
    var pickedFile by remember { mutableStateOf<File?>(null) }
    var pickedName by remember { mutableStateOf("") }
    var pickedSize by remember { mutableStateOf(0L) }
    var lastUploaded by remember { mutableStateOf("") }
    var notifToPc by remember { mutableStateOf(prefs.getBoolean("notif_to_pc", true)) }
    var notifFromPc by remember { mutableStateOf(prefs.getBoolean("notif_from_pc", true)) }
    var clipboardEnabled by remember { mutableStateOf(prefs.getBoolean("clipboard_sync", false)) }
    var backgroundEnabled by remember { mutableStateOf(prefs.getBoolean("background_mode", false)) }
    var lastOutboxId by remember { mutableIntStateOf(prefs.getInt("last_outbox_id", 0)) }
    var lastClipText by remember { mutableStateOf(prefs.getString("last_clip_text", "") ?: "") }
    var lastClipVersion by remember { mutableStateOf(prefs.getLong("last_clip_version", 0L)) }
    var listenerGranted by remember { mutableStateOf(isListenerGranted(context)) }
    var notifPermGranted by remember { mutableStateOf(hasPostNotificationsPermission(context)) }
    var lastClipboardNote by remember { mutableStateOf("") }
    var appsList by remember { mutableStateOf<List<RemoteApp>>(emptyList()) }
    var execCommandText by remember { mutableStateOf("") }
    var execOutput by remember { mutableStateOf("") }
    var powerConfirm by remember { mutableStateOf<String?>(null) }
    var mediaState by remember { mutableStateOf(MediaStateInfo(emptyList(), 0f, false)) }
    var volumeDragValue by remember { mutableStateOf<Float?>(null) }
    var seekDragSeconds by remember { mutableStateOf<Float?>(null) }
    var mediaStateAtMs by remember { mutableStateOf(0L) }
    var mediaNowMs by remember { mutableStateOf(0L) }
    var lastVolumeSendAt by remember { mutableStateOf(0L) }
    val volumeDispatcher = remember { Executors.newSingleThreadExecutor().asCoroutineDispatcher() }
    var monitorData by remember { mutableStateOf(PcMonitor()) }
    val cpuHistory = remember { mutableStateListOf<Float>() }
    val memHistory = remember { mutableStateListOf<Float>() }
    var terminalSessions by remember { mutableStateOf<List<TerminalSessionInfo>>(emptyList()) }
    var selectedTerminalId by remember { mutableStateOf<String?>(null) }
    var terminalOutput by remember { mutableStateOf("") }
    var terminalCursor by remember { mutableStateOf(0L) }
    var terminalInput by remember { mutableStateOf("") }
    var terminalEndNotified by remember { mutableStateOf(false) }
    var gamepadFullscreen by rememberSaveable { mutableStateOf(false) }
    var gpLX by remember { mutableStateOf(0f) }
    var gpLY by remember { mutableStateOf(0f) }
    var gpRX by remember { mutableStateOf(0f) }
    var gpRY by remember { mutableStateOf(0f) }
    var gpDup by remember { mutableStateOf(false) }
    var gpDdown by remember { mutableStateOf(false) }
    var gpDleft by remember { mutableStateOf(false) }
    var gpDright by remember { mutableStateOf(false) }
    var gpA by remember { mutableStateOf(false) }
    var gpB by remember { mutableStateOf(false) }
    var gpX by remember { mutableStateOf(false) }
    var gpY by remember { mutableStateOf(false) }
    var gpLB by remember { mutableStateOf(false) }
    var gpRB by remember { mutableStateOf(false) }
    var gpLT by remember { mutableStateOf(false) }
    var gpRT by remember { mutableStateOf(false) }
    var gpBack by remember { mutableStateOf(false) }
    var gpStart by remember { mutableStateOf(false) }
    var gpL3 by remember { mutableStateOf(false) }
    var gpR3 by remember { mutableStateOf(false) }
    var lastGamepadSendAt by remember { mutableStateOf(0L) }
    var gamepadPresetId by rememberSaveable { mutableStateOf(prefs.getString("gamepad_preset_id", "standard") ?: "standard") }
    var customGamepadLayouts by remember { mutableStateOf(parseGamepadLayouts(prefs.getString("gamepad_custom_presets_v1", null))) }
    var gamepadEditing by remember { mutableStateOf(false) }
    var gamepadPanelCollapsed by remember { mutableStateOf(false) }
    val activeRumbles = remember { mutableMapOf<Int, ActiveRumble>() }
    var lastRumbleSignature by remember { mutableStateOf<String?>(null) }
    var lastRumbleUntilMs by remember { mutableStateOf(0L) }
    var lastRumbleLevel by remember { mutableStateOf(0f) }
    var draftGamepadLayout by remember { mutableStateOf<GamepadLayout?>(null) }
    var draftSourceCustomId by remember { mutableStateOf<String?>(null) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showButtonMapDialog by remember { mutableStateOf(false) }
    var presetNameDraft by remember { mutableStateOf("") }
    var deletePresetTarget by remember { mutableStateOf<GamepadLayout?>(null) }
    val gamepadDispatcher = remember { Executors.newSingleThreadExecutor().asCoroutineDispatcher() }
    val pendingGamepadSnapshot = remember { AtomicReference<GamepadSnapshot?>(null) }
    var gamepadFlushScheduled by remember { mutableStateOf(false) }
    val builtinLayouts = remember { builtinGamepadLayouts() }
    val selectedGamepadLayout = (builtinLayouts + customGamepadLayouts)
        .firstOrNull { it.id == gamepadPresetId } ?: builtinLayouts.first()
    val activeGamepadLayout = if (gamepadEditing) draftGamepadLayout ?: selectedGamepadLayout else selectedGamepadLayout
    var rumbleCursor by remember { mutableStateOf(0L) }
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    var notes by remember { mutableStateOf<List<BridgeNote>>(emptyList()) }
    var notesSearch by remember { mutableStateOf("") }
    var notesEditing by remember { mutableStateOf(false) }
    var selectedNoteId by remember { mutableStateOf<String?>(null) }
    var noteTitle by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var noteDeleteConfirm by remember { mutableStateOf(false) }
    var noteDiscardConfirm by remember { mutableStateOf(false) }
    var notePinned by remember { mutableStateOf(false) }
    var noteArchived by remember { mutableStateOf(false) }
    var noteTagsText by remember { mutableStateOf("") }
    var showArchivedNotes by remember { mutableStateOf(false) }
    var noteAttachmentDeleteTarget by remember { mutableStateOf<NoteAttachment?>(null) }
    var viewingAttachment by remember { mutableStateOf<NoteAttachment?>(null) }
    var viewingNoteId by remember { mutableStateOf<String?>(null) }
    var viewingBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val scope = rememberCoroutineScope()
    val handler = remember { Handler(Looper.getMainLooper()) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun startThemeTransition(targetDark: Boolean) {
        if (revealBitmap != null) return
        val newMode = if (targetDark) ThemeMode.DARK else ThemeMode.LIGHT
        val window = (context as? Activity)?.window
        if (window == null) {
            setTheme(newMode)
            return
        }
        try {
            val w = window.decorView.width
            val h = window.decorView.height
            if (w <= 0 || h <= 0) {
                setTheme(newMode)
                return
            }
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            revealMaxRadius = hypot(w.toFloat(), h.toFloat()) * 1.05f
            PixelCopy.request(window, bmp, { result ->
                if (result == PixelCopy.SUCCESS) {
                    revealBitmap = bmp
                    setTheme(newMode)
                    scope.launch {
                        revealAnim.snapTo(0f)
                        revealAnim.animateTo(
                            revealMaxRadius,
                            tween(durationMillis = 500, easing = FastOutSlowInEasing)
                        )
                        revealBitmap?.recycle()
                        revealBitmap = null
                    }
                } else {
                    bmp.recycle()
                    setTheme(newMode)
                }
            }, handler)
        } catch (e: Exception) {
            setTheme(newMode)
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifPermGranted = granted
        if (!granted) {
            toast(tr(appLang, "Без разрешения уведомления с ПК не покажутся", "Without permission, PC notifications will not show"))
        }
    }

    fun refreshPermissions() {
        listenerGranted = isListenerGranted(context)
        notifPermGranted = hasPostNotificationsPermission(context)
    }

    fun setNotifToPc(value: Boolean) {
        notifToPc = value
        prefs.edit().putBoolean("notif_to_pc", value).apply()
        if (value && !isListenerGranted(context)) {
            listenerGranted = false
            toast(tr(appLang, "Ещё нужно разрешить доступ к уведомлениям кнопкой ниже", "Notification access still needs to be allowed with the button below"))
        }
    }

    fun setNotifFromPc(value: Boolean) {
        notifFromPc = value
        prefs.edit().putBoolean("notif_from_pc", value).apply()
        if (value && Build.VERSION.SDK_INT >= 33 && !hasPostNotificationsPermission(context)) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun setClipboardEnabled(value: Boolean) {
        clipboardEnabled = value
        prefs.edit().putBoolean("clipboard_sync", value).apply()
    }

    fun setBackgroundEnabled(value: Boolean) {
        backgroundEnabled = value
        prefs.edit().putBoolean("background_mode", value).apply()
        if (value) {
            startBridgeService(context)
            toast(tr(appLang, "Фоновая служба запущена: автоподключение к ПК по имени", "Background service started: autoconnect to PC by nickname"))
        } else {
            stopBridgeService(context)
            toast(tr(appLang, "Фоновая служба остановлена", "Background service stopped"))
        }
    }

    fun setAutoconnectEnabled(value: Boolean) {
        autoconnectEnabled = value
        prefs.edit().putBoolean("autoconnect_enabled", value).apply()
    }

    fun setLangPref(value: String) {
        langPref = value
        prefs.edit().putString("app_lang", value).apply()
    }

    fun openListenerSettings() {
        try {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            handler.postDelayed({ refreshPermissions() }, 1500)
        } catch (e: Exception) {
            toast(tr(appLang, "Не удалось открыть настройки уведомлений", "Could not open notification settings"))
        }
    }

    fun testNotifyToPc() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).sendNotification("Andrew's Bridge", tr(appLang, "Тест", "Test"), tr(appLang, "Это уведомление с телефона на ПК", "This is a notification from the phone to the PC"))
                withContext(Dispatchers.Main) { toast(tr(appLang, "Отправлено на ПК", "Sent to PC")) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun testNotifyToPhone() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).pushNotification(tr(appLang, "Тест с ПК", "Test from PC"), tr(appLang, "Это сообщение пришло с ПК через очередь уведомлений", "This message came from the PC through the notification queue"))
                withContext(Dispatchers.Main) { toast(tr(appLang, "Отправлено в очередь ПК, жди уведомления", "Sent to the PC queue, wait for the notification")) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun sendClipboardNow() {
        val conn = connection ?: run {
            toast(tr(appLang, "Сначала подключись к ПК", "Connect to a PC first"))
            return
        }
        scope.launch(Dispatchers.IO) {
            val text = readPhoneClipboard(context)
            if (text.isNullOrBlank()) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Буфер телефона пустой или недоступен", "Phone clipboard is empty or unavailable")) }
                return@launch
            }
            try {
                val applied = PcClient(conn.baseUrl, conn.authHash).setClipboard(text)
                withContext(Dispatchers.Main) {
                    lastClipText = text
                    prefs.edit().putString("last_clip_text", text).apply()
                    toast(if (applied) tr(appLang, "Буфер отправлен на ПК", "Clipboard sent to PC") else tr(appLang, "Буфер сохранён на сервере, на ПК не применился", "Clipboard saved on the server, but not applied on the PC"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")) }
            }
        }
    }

    fun loadApks() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listApks()
                withContext(Dispatchers.Main) {
                    apks = list
                    apkInstalledTick++
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось получить список APK: ${e.message}", "Could not get the APK list: ${e.message}")) }
            }
        }
    }

    fun currentSource(): String = if (filesRoot == "phone") "inbox" else "shared"

    fun loadFiles(source: String, path: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listFiles(source, path)
                withContext(Dispatchers.Main) { files = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось открыть папку: ${e.message}", "Could not open folder: ${e.message}")) }
            }
        }
    }

    fun reloadCurrentFiles() {
        if (filesRoot != null) {
            loadFiles(currentSource(), currentPath)
        }
    }

    fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun hashForNick(nick: String): String {
        if (nick.isNotBlank()) {
            val byNick = prefs.getString("pc_hash:$nick", "") ?: ""
            if (byNick.isNotBlank()) return byNick
        }
        return prefs.getString("pc_password_hash", "") ?: ""
    }

    fun connectTo(raw: String, authHashOverride: String? = null, expectedNick: String? = null, silent: Boolean = false) {
        val base = normalizeBaseUrl(raw)
        if (base.isBlank()) {
            if (!silent) toast(tr(appLang, "Введи адрес ПК", "Enter the PC address"))
            return
        }
        if (!silent) {
            busyMessage = tr(appLang, "Подключаюсь к $base…", "Connecting to $base…")
            progress = -1f
        }
        scope.launch(Dispatchers.IO) {
            // Password candidates: freshly typed one first, then the saved
            // SHA256 for this nick (auto-login), then the legacy single hash.
            val candidates = listOfNotNull(
                authHashOverride?.takeIf { it.isNotBlank() },
                expectedNick?.takeIf { it.isNotBlank() }?.let { hashForNick(it) }?.takeIf { it.isNotBlank() },
                hashForNick(savedNick).takeIf { it.isNotBlank() }
            ).distinct()
            val attempts = if (candidates.isEmpty()) listOf("") else candidates
            var connectedInfo: PcInfo? = null
            var usedHash = ""
            var lastError: Exception? = null
            for (candidate in attempts) {
                try {
                    connectedInfo = PcClient(base, candidate).info()
                    usedHash = candidate
                    break
                } catch (e: Exception) {
                    lastError = e
                    if (!e.message.orEmpty().contains("401")) break
                }
            }
            val info = connectedInfo
            if (info == null) {
                val unauthorized = lastError?.message.orEmpty().contains("401")
                withContext(Dispatchers.Main) {
                    if (!silent) {
                        busyMessage = null
                        toast(
                            if (unauthorized) tr(appLang, "Нужен пароль от ПК. Введи его в поле пароля на экране подключения.", "PC password required. Enter it in the password field on the connect screen.")
                            else tr(appLang, "Нет связи с ПК по адресу $base. Сервер на ПК запущен?", "No connection to the PC at $base. Is the server running on the PC?")
                        )
                    }
                }
                return@launch
            }
            withContext(Dispatchers.Main) {
                val nick = info.nick.ifBlank { info.name }
                connection = PcConnection(base, info, usedHash)
                manualAddress = base.removePrefix("http://")
                savedBase = base
                savedName = info.name
                savedNick = nick
                val editor = prefs.edit()
                    .putString("saved_base", base)
                    .putString("saved_name", info.name)
                    .putString("saved_nick", nick)
                    .putString("saved_address", manualAddress)
                if (usedHash.isNotBlank()) {
                    editor.putString("pc_hash:$nick", usedHash)
                    editor.putString("pc_password_hash", usedHash)
                }
                editor.apply()
                if (backgroundEnabled) {
                    startBridgeService(context)
                }
                busyMessage = null
                progress = 0f
                currentPath = ""
                filesRoot = null
                files = emptyList()
                viewerFile = null
                notes = emptyList()
                notesEditing = false
                selectedNoteId = null
                noteTitle = ""
                noteText = ""
                screen = BridgeScreen.HOME
                if (!silent) toast(tr(appLang, "Подключено: $nick", "Connected: $nick"))
                loadApks()
            }
        }
    }

    fun downloadAndInstall(item: RemoteFile) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю ${item.name}…", "Downloading ${item.name}…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "apks/${item.name}")
                PcClient(conn.baseUrl, conn.authHash).download("apks", item.path, dest) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                        toast(tr(appLang, "Сначала разреши установку приложений от Andrew's Bridge", "First allow app installs from Andrew's Bridge"))
                        try {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        } catch (e: Exception) {
                            toast(tr(appLang, "Открой настройки приложения и разреши установку", "Open the app settings and allow installs"))
                        }
                    } else {
                        openInstaller(context, dest)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun downloadGeneric(item: RemoteFile, source: String = "shared") {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю ${item.name}…", "Downloading ${item.name}…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "downloads/${item.name}")
                PcClient(conn.baseUrl, conn.authHash).download(source, item.path, dest) { p ->
                    handler.post { progress = p }
                }
                val saved = saveToDownloads(context, dest, item.name)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(if (saved) tr(appLang, "Сохранено в Загрузки телефона: ${item.name}", "Saved to phone Downloads: ${item.name}") else tr(appLang, "Файл скачан, но не удалось сохранить в Загрузки", "File downloaded, but could not save to Downloads"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun uploadPicked() {
        val conn = connection ?: return
        val file = pickedFile ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Отправляю на ПК…", "Sending to PC…")
                progress = -1f
            }
            try {
                val subdir = if (filesRoot == "phone") currentPath else ""
                val savedAs = PcClient(conn.baseUrl, conn.authHash).upload(file, pickedName, subdir) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    lastUploaded = savedAs
                    pickedFile = null
                    pickedName = ""
                    pickedSize = 0L
                    toast(tr(appLang, "На ПК сохранено как $savedAs", "Saved on PC as $savedAs"))
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка отправки: ${e.message}", "Send error: ${e.message}"))
                }
            }
        }
    }

    fun openViewer(item: RemoteFile) {
        viewerSource = currentSource()
        viewerSourceRect = thumbnailRects[item.path]
        viewerTargetRect = null
        heroBitmap = null
        viewerFile = item
        viewerImage = null
        if (item.isText) {
            editText = ""
        }
    }

    fun closeViewer() {
        if (viewerSourceRect == null || heroBitmap == null) {
            viewerFile = null
            return
        }
        scope.launch {
            viewerZoom.animateTo(0f, tween(240))
            viewerFile = null
        }
    }

    fun saveViewerText() {
        val item = viewerFile ?: return
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Сохраняю текст на ПК…", "Saving text on PC…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).writeText(viewerSource, item.path, editText)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Текст сохранён на ПК", "Text saved on PC"))
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка сохранения: ${e.message}", "Save error: ${e.message}"))
                }
            }
        }
    }

    fun saveViewerFile() {
        val item = viewerFile ?: return
        if (item.isText && viewerSource == "inbox") {
            saveViewerText()
            return
        }
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю ${item.name}…", "Downloading ${item.name}…")
                progress = -1f
            }
            try {
                val saved = if (item.isImage) {
                    val bytes = PcClient(conn.baseUrl, conn.authHash).downloadBytes(viewerSource, item.path)
                    saveBytesToGallery(context, bytes, item.name, mimeFor(item.name))
                } else {
                    val dest = File(context.cacheDir, "viewer/${item.path}")
                    PcClient(conn.baseUrl, conn.authHash).download(viewerSource, item.path, dest) { p ->
                        handler.post { progress = p }
                    }
                    saveFileToGallery(context, dest, item.name, mimeFor(item.name))
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(if (saved) tr(appLang, "Сохранено в галерею телефона", "Saved to phone gallery") else tr(appLang, "Не удалось сохранить", "Could not save"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun openViewerVideo() {
        val item = viewerFile ?: return
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Скачиваю видео…", "Downloading video…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "viewer/${item.path}")
                PcClient(conn.baseUrl, conn.authHash).download(viewerSource, item.path, dest) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    openFileIntent(context, dest, mimeFor(item.name))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun shareViewerFile() {
        val item = viewerFile ?: return
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Готовлю файл к отправке…", "Preparing file to send…")
                progress = -1f
            }
            try {
                val dest = File(context.cacheDir, "viewer/${item.path}")
                PcClient(conn.baseUrl, conn.authHash).download(viewerSource, item.path, dest) { p ->
                    handler.post { progress = p }
                }
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    shareCacheFile(context, dest, mimeFor(item.name))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка скачивания: ${e.message}", "Download error: ${e.message}"))
                }
            }
        }
    }

    fun deleteRemoteItem(item: RemoteFile) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Удаляю на ПК…", "Deleting on PC…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).deleteRemote("inbox", item.path)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    if (viewerFile?.path == item.path) {
                        viewerFile = null
                    }
                    toast(tr(appLang, "Удалено: ${item.name}", "Deleted: ${item.name}"))
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка удаления: ${e.message}", "Delete error: ${e.message}"))
                }
            }
        }
    }

    fun renameRemoteItem(item: RemoteFile, newName: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Переименовываю на ПК…", "Renaming on PC…")
                progress = -1f
            }
            try {
                val newPath = PcClient(conn.baseUrl, conn.authHash).renameRemote("inbox", item.path, newName)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    if (viewerFile?.path == item.path) {
                        viewerFile = viewerFile?.copy(name = newName, path = newPath)
                    }
                    toast(tr(appLang, "Переименовано в $newName", "Renamed to $newName"))
                    reloadCurrentFiles()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка переименования: ${e.message}", "Rename error: ${e.message}"))
                }
            }
        }
    }

    fun loadMediaState() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val state = PcClient(conn.baseUrl, conn.authHash).mediaState()
                withContext(Dispatchers.Main) {
                    // Some players drop length/position right after a seek until
                    // the next play/pause event; keep the last known length for
                    // the same track so the seek slider does not disappear.
                    val mergedPlayers = state.players.map { pl ->
                        val prev = mediaState.players.firstOrNull { it.id == pl.id }
                        if (pl.lengthUs == 0L && prev != null && prev.lengthUs > 0L && prev.title == pl.title) {
                            pl.copy(lengthUs = prev.lengthUs)
                        } else {
                            pl
                        }
                    }
                    mediaState = state.copy(players = mergedPlayers)
                    mediaStateAtMs = System.currentTimeMillis()
                }
            } catch (e: Exception) {
                // keep the last known state; next poll retries
            }
        }
    }

    fun setVolumeNow(value: Float, notify: Boolean = true) {
        val conn = connection ?: return
        // Single-thread dispatcher: live drag sends stay FIFO-ordered.
        scope.launch(volumeDispatcher) {
            try {
                PcClient(conn.baseUrl, conn.authHash).setVolume(value)
                withContext(Dispatchers.Main) {
                    mediaState = mediaState.copy(volume = value, muted = false)
                }
            } catch (e: Exception) {
                if (notify) {
                    withContext(Dispatchers.Main) { toast(tr(appLang, "Громкость не применилась: ${e.message}", "Volume did not apply: ${e.message}")) }
                }
            }
        }
    }

    fun seekNow(seconds: Float) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).mediaSeek(seconds.toDouble())
                withContext(Dispatchers.Main) { loadMediaState() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Перемотка не применилась: ${e.message}", "Seek did not apply: ${e.message}")) }
            }
        }
    }

    fun setMutedNow(muted: Boolean) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).setMuted(muted)
                withContext(Dispatchers.Main) {
                    mediaState = mediaState.copy(muted = muted)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Мьют не применился: ${e.message}", "Mute did not apply: ${e.message}")) }
            }
        }
    }

    fun loadMonitor() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val data = PcClient(conn.baseUrl, conn.authHash).monitor()
                withContext(Dispatchers.Main) {
                    monitorData = data
                    cpuHistory.add(data.cpuPercent)
                    while (cpuHistory.size > 90) cpuHistory.removeAt(0)
                    memHistory.add(data.memPercent)
                    while (memHistory.size > 90) memHistory.removeAt(0)
                }
            } catch (e: Exception) {
                // keep last snapshot; next poll retries
            }
        }
    }

    fun loadTerminalSessions() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listTerminalSessions()
                withContext(Dispatchers.Main) {
                    terminalSessions = list
                    if (selectedTerminalId == null) {
                        val firstAlive = list.firstOrNull { it.alive } ?: list.firstOrNull()
                        if (firstAlive != null) {
                            selectedTerminalId = firstAlive.id
                            terminalOutput = ""
                            terminalCursor = 0L
                            terminalEndNotified = false
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Сессии терминала не загрузились: ${e.message}", "Terminal sessions failed to load: ${e.message}")) }
            }
        }
    }

    suspend fun pollTerminalOutputOnce(waitSec: Int) {
        val conn = connection ?: return
        val sessionId = selectedTerminalId ?: return
        try {
            val out = withContext(Dispatchers.IO) {
                PcClient(conn.baseUrl, conn.authHash).terminalOutput(sessionId, terminalCursor, waitSec)
            }
            withContext(Dispatchers.Main) {
                if (selectedTerminalId != sessionId) return@withContext
                terminalOutput = if (out.reset) {
                    out.text
                } else {
                    (terminalOutput + out.text).takeLast(120000)
                }
                terminalCursor = out.cursor
                if (!out.alive && !terminalEndNotified) {
                    terminalEndNotified = true
                    toast(tr(appLang, "Терминальная сессия завершена", "Terminal session ended"))
                    loadTerminalSessions()
                }
            }
        } catch (e: Exception) {
            // transient; next poll retries, 404 means the session is gone
            if (e.message?.contains("404") == true) {
                withContext(Dispatchers.Main) {
                    if (selectedTerminalId == sessionId && !terminalEndNotified) {
                        terminalEndNotified = true
                        toast(tr(appLang, "Терминальная сессия завершена", "Terminal session ended"))
                        loadTerminalSessions()
                    }
                }
            }
        }
    }

    fun pollTerminalOutput() {
        scope.launch { pollTerminalOutputOnce(0) }
    }

    fun createTerminalSession() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Создаю терминал на ПК…", "Creating terminal on PC…")
                progress = -1f
            }
            try {
                val session = PcClient(conn.baseUrl, conn.authHash).createTerminalSession()
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedTerminalId = session.id
                    terminalOutput = ""
                    terminalCursor = 0L
                    terminalEndNotified = false
                    loadTerminalSessions()
                    pollTerminalOutput()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Не удалось создать терминал: ${e.message}", "Could not create terminal: ${e.message}"))
                }
            }
        }
    }

    fun selectTerminalSession(sessionId: String) {
        if (sessionId == selectedTerminalId) return
        selectedTerminalId = sessionId
        terminalOutput = ""
        terminalCursor = 0L
        terminalEndNotified = false
        pollTerminalOutput()
    }

    fun closeSelectedTerminal() {
        val conn = connection ?: return
        val sessionId = selectedTerminalId ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).closeTerminalSession(sessionId)
                withContext(Dispatchers.Main) {
                    if (selectedTerminalId == sessionId) {
                        selectedTerminalId = null
                        terminalOutput = ""
                        terminalCursor = 0L
                    }
                    loadTerminalSessions()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось закрыть терминал: ${e.message}", "Could not close terminal: ${e.message}")) }
            }
        }
    }

    fun sendTerminalData(data: String) {
        val conn = connection ?: return
        val sessionId = selectedTerminalId ?: return
        if (data.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).terminalInput(sessionId, data)
                withContext(Dispatchers.Main) { pollTerminalOutput() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Команда не ушла в терминал: ${e.message}", "Command did not reach the terminal: ${e.message}")) }
            }
        }
    }

    fun flushGamepadSnapshot() {
        // Single-thread dispatcher + latest-only pending snapshot: drag sends
        // can neither arrive out of order nor pile up stale states.
        scope.launch(gamepadDispatcher) {
            val snap = pendingGamepadSnapshot.getAndSet(null) ?: return@launch
            try {
                PcClient(snap.baseUrl, snap.authHash).gamepadState(snap.axes, snap.buttons)
            } catch (e: Exception) {
                // silent on purpose: drag sends would spam toasts
            }
        }
    }

    fun sendGamepadState(force: Boolean = false) {
        val conn = connection ?: return
        val nowMs = System.currentTimeMillis()
        // Read layout from state vars at call time: gesture lambdas captured
        // in pointerInput blocks can outlive the composition that made them.
        val layoutNow = (builtinLayouts + customGamepadLayouts)
            .firstOrNull { it.id == gamepadPresetId } ?: builtinLayouts.first()
        val layoutForButtons = if (gamepadEditing) draftGamepadLayout ?: layoutNow else layoutNow
        val dpadToStick = layoutForButtons.dpadAsStick
        // Physical presses -> logical gamepad actions through the preset's
        // button map. Many-to-one is allowed; NONE drops the press.
        val physicalPressed = mapOf(
            "A" to gpA, "B" to gpB, "X" to gpX, "Y" to gpY,
            "LB" to gpLB, "RB" to gpRB, "LT" to gpLT, "RT" to gpRT,
            "BACK" to gpBack, "START" to gpStart, "L3" to gpL3, "R3" to gpR3,
            "UP" to gpDup, "DOWN" to gpDdown, "LEFT" to gpDleft, "RIGHT" to gpDright
        )
        val logicalPressed = mutableMapOf<String, Boolean>()
        for ((physical, pressed) in physicalPressed) {
            if (!pressed) continue
            val target = layoutForButtons.targetFor(physical)
            if (target != "NONE") logicalPressed[target] = true
        }
        fun logical(name: String): Boolean = logicalPressed[name] == true
        val axes = mapOf(
            "lx" to (gpLX + if (dpadToStick) (if (gpDright) 1f else 0f) - (if (gpDleft) 1f else 0f) else 0f).coerceIn(-1f, 1f),
            "ly" to (gpLY + if (dpadToStick) (if (gpDdown) 1f else 0f) - (if (gpDup) 1f else 0f) else 0f).coerceIn(-1f, 1f),
            "rx" to gpRX.coerceIn(-1f, 1f),
            "ry" to gpRY.coerceIn(-1f, 1f),
            "lt" to if (logical("LT")) 1f else 0f,
            "rt" to if (logical("RT")) 1f else 0f
        )
        val buttons = mapOf(
            "a" to logical("A"), "b" to logical("B"), "x" to logical("X"), "y" to logical("Y"),
            "lb" to logical("LB"), "rb" to logical("RB"), "lt" to logical("LT"), "rt" to logical("RT"),
            "back" to logical("BACK"), "start" to logical("START"), "guide" to logical("GUIDE"),
            "l3" to logical("L3"), "r3" to logical("R3"),
            "dup" to logical("UP"), "ddown" to logical("DOWN"),
            "dleft" to logical("LEFT"), "dright" to logical("RIGHT")
        )
        pendingGamepadSnapshot.set(GamepadSnapshot(conn.baseUrl, axes, buttons, conn.authHash))
        val minIntervalMs = 33L
        if (force || nowMs - lastGamepadSendAt >= minIntervalMs) {
            lastGamepadSendAt = nowMs
            flushGamepadSnapshot()
        } else if (!gamepadFlushScheduled) {
            // Trailing send: the last throttled update must still reach the PC,
            // otherwise a held stick stays at the previous position.
            gamepadFlushScheduled = true
            handler.postDelayed({
                gamepadFlushScheduled = false
                lastGamepadSendAt = System.currentTimeMillis()
                flushGamepadSnapshot()
            }, (minIntervalMs - (nowMs - lastGamepadSendAt)).coerceAtLeast(0L))
        }
    }

    fun setPadButton(label: String, pressed: Boolean) {
        when (label) {
            "A" -> gpA = pressed
            "B" -> gpB = pressed
            "X" -> gpX = pressed
            "Y" -> gpY = pressed
            "LB" -> gpLB = pressed
            "RB" -> gpRB = pressed
            "LT" -> gpLT = pressed
            "RT" -> gpRT = pressed
            "BACK" -> gpBack = pressed
            "START" -> gpStart = pressed
            "L3" -> gpL3 = pressed
            "R3" -> gpR3 = pressed
            "UP" -> gpDup = pressed
            "DOWN" -> gpDdown = pressed
            "LEFT" -> gpDleft = pressed
            "RIGHT" -> gpDright = pressed
        }
        sendGamepadState(force = true)
    }

    fun padButtonState(label: String): Boolean = when (label) {
        "A" -> gpA
        "B" -> gpB
        "X" -> gpX
        "Y" -> gpY
        "LB" -> gpLB
        "RB" -> gpRB
        "LT" -> gpLT
        "RT" -> gpRT
        "BACK" -> gpBack
        "START" -> gpStart
        "L3" -> gpL3
        "R3" -> gpR3
        "UP" -> gpDup
        "DOWN" -> gpDdown
        "LEFT" -> gpDleft
        "RIGHT" -> gpDright
        else -> false
    }

    fun buttonDisplayLabel(physical: String): String {
        val target = activeGamepadLayout.targetFor(physical)
        return if (target == "NONE") "—" else target
    }

    fun persistCustomGamepadLayouts(list: List<GamepadLayout>) {
        customGamepadLayouts = list
        prefs.edit().putString("gamepad_custom_presets_v1", gamepadLayoutsToJson(list)).apply()
    }

    fun selectGamepadLayout(id: String) {
        gamepadPresetId = id
        prefs.edit().putString("gamepad_preset_id", id).apply()
    }

    fun resetGamepadState() {
        gpLX = 0f; gpLY = 0f; gpRX = 0f; gpRY = 0f
        gpDup = false; gpDdown = false; gpDleft = false; gpDright = false
        gpA = false; gpB = false; gpX = false; gpY = false
        gpLB = false; gpRB = false; gpLT = false; gpRT = false
        gpBack = false; gpStart = false; gpL3 = false; gpR3 = false
        sendGamepadState(force = true)
    }

    fun startGamepadEdit() {
        resetGamepadState()
        val current = selectedGamepadLayout
        draftSourceCustomId = current.id.takeIf { current.custom }
        draftGamepadLayout = current
        presetNameDraft = if (current.custom) current.name else tr(appLang, "Мой пресет", "My preset")
        gamepadPanelCollapsed = false
        gamepadEditing = true
    }

    fun cancelGamepadEdit() {
        gamepadEditing = false
        draftGamepadLayout = null
        draftSourceCustomId = null
        showButtonMapDialog = false
        resetGamepadState()
    }

    fun saveDraftGamepadLayout() {
        val draft = draftGamepadLayout ?: return
        val name = presetNameDraft.trim().ifBlank { tr(appLang, "Мой пресет", "My preset") }
        val sourceId = draftSourceCustomId
        val saved = if (sourceId != null) {
            draft.copy(id = sourceId, name = name, custom = true)
        } else {
            draft.copy(id = "custom-" + System.currentTimeMillis(), name = name, custom = true)
        }
        val updated = if (sourceId != null) {
            customGamepadLayouts.map { if (it.id == sourceId) saved else it }
        } else {
            customGamepadLayouts + saved
        }
        persistCustomGamepadLayouts(updated)
        selectGamepadLayout(saved.id)
        gamepadEditing = false
        draftGamepadLayout = null
        draftSourceCustomId = null
        showSavePresetDialog = false
        resetGamepadState()
        toast(tr(appLang, "Пресет «$name» сохранён", "Preset '$name' saved"))
    }

    fun vibrateForRumble(event: RumbleEvent) {
        val vib = vibrator ?: return
        try {
            val nowMs = System.currentTimeMillis()
            val iter = activeRumbles.entries.iterator()
            while (iter.hasNext()) {
                if (iter.next().value.expiresAtMs <= nowMs) iter.remove()
            }
            if (event.action == "stop") {
                activeRumbles.remove(event.effectId)
            } else {
                val expiresAtMs = if (event.durationMs <= 0) Long.MAX_VALUE
                else nowMs + event.durationMs.coerceAtMost(5000).toLong() + event.delayMs.coerceAtMost(5000)
                activeRumbles[event.effectId] = ActiveRumble(event, expiresAtMs)
            }
            if (activeRumbles.isEmpty()) {
                vib.cancel()
                lastRumbleSignature = null
                lastRumbleUntilMs = 0L
                lastRumbleLevel = 0f
                return
            }
            var combinedStrong = 0
            var combinedWeak = 0
            var latestExpiryMs = 0L
            var primary: RumbleEvent? = null
            var primaryScore = -1f
            for (active in activeRumbles.values) {
                combinedStrong = maxOf(combinedStrong, active.event.strong)
                combinedWeak = maxOf(combinedWeak, active.event.weak)
                latestExpiryMs = maxOf(latestExpiryMs, active.expiresAtMs)
                val score = rumblePrimaryScore(active.event)
                if (score > primaryScore) {
                    primaryScore = score
                    primary = active.event
                }
            }
            val remainingMs = if (latestExpiryMs == Long.MAX_VALUE) 0L
            else (latestExpiryMs - nowMs).coerceAtLeast(1L)
            val newUntilMs = if (remainingMs <= 0L) Long.MAX_VALUE else nowMs + remainingMs
            val baseLevel = primaryScore.coerceIn(0f, 1f)
            val signature = listOf(
                primary?.effectId, primary?.effectType, combinedStrong / 2048, combinedWeak / 2048,
                primary?.waveform, primary?.periodMs, primary?.magnitude, primary?.offset,
                primary?.level, primary?.startLevel, primary?.endLevel,
                primary?.attackMs, primary?.fadeMs
            ).joinToString(",")
            val stillPlaying = nowMs < lastRumbleUntilMs - 25L
            val sameSignature = signature == lastRumbleSignature
            if (sameSignature && stillPlaying && newUntilMs <= lastRumbleUntilMs + 40L) {
                // Same effect retriggered by the game while our waveform is
                // still running: restarting it would chop the sustain into
                // pulses, so just keep it playing.
                return
            }
            val useAttackRamp = !(sameSignature && stillPlaying)
            val fromFactor = if (stillPlaying && baseLevel > 0f) {
                (lastRumbleLevel / baseLevel).coerceIn(0f, 1f)
            } else {
                0f
            }
            val effect = buildRumbleEffect(
                primary = primary,
                combinedStrong = combinedStrong,
                combinedWeak = combinedWeak,
                durationMs = remainingMs,
                hasAmplitudeControl = vib.hasAmplitudeControl(),
                fromFactor = fromFactor,
                useAttackRamp = useAttackRamp
            )
            if (effect == null) {
                vib.cancel()
                lastRumbleSignature = null
                lastRumbleUntilMs = 0L
                lastRumbleLevel = 0f
                return
            }
            vib.vibrate(effect)
            lastRumbleSignature = signature
            lastRumbleUntilMs = newUntilMs
            lastRumbleLevel = baseLevel
        } catch (e: Exception) {
            // haptics are best-effort
        }
    }

    fun loadApps() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listApps()
                withContext(Dispatchers.Main) { appsList = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось получить список программ: ${e.message}", "Could not get the apps list: ${e.message}")) }
            }
        }
    }

    fun mediaAction(action: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val result = PcClient(conn.baseUrl, conn.authHash).mediaControl(action)
                withContext(Dispatchers.Main) {
                    loadMediaState()
                    if (result.optBoolean("ok", false)) {
                        toast(tr(appLang, "Готово", "Done"))
                    } else {
                        toast(tr(appLang, "Медиа не применилось: ${result.optString("error", "нет плеера на ПК")}", "Media did not apply: ${result.optString("error", "no player on PC")}"))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка медиа: ${e.message}", "Media error: ${e.message}")) }
            }
        }
    }

    fun launchApp(app: RemoteApp) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val ok = PcClient(conn.baseUrl, conn.authHash).launchApp(app.id)
                withContext(Dispatchers.Main) {
                    toast(if (ok) tr(appLang, "Запускаю: ${app.name}", "Launching: ${app.name}") else tr(appLang, "Не удалось запустить ${app.name}", "Could not launch ${app.name}"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка запуска: ${e.message}", "Launch error: ${e.message}")) }
            }
        }
    }

    fun powerAction(action: String) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).powerControl(action)
                withContext(Dispatchers.Main) {
                    toast(
                        when (action) {
                            "shutdown" -> tr(appLang, "Команда отправлена: ПК выключается…", "Command sent: PC is shutting down…")
                            "reboot" -> tr(appLang, "Команда отправлена: ПК перезагружается…", "Command sent: PC is rebooting…")
                            else -> tr(appLang, "Команда отправлена: ПК уходит в сон", "Command sent: PC is going to sleep")
                        }
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Ошибка питания: ${e.message}", "Power error: ${e.message}")) }
            }
        }
    }

    fun runExecCommand(command: String) {
        val conn = connection ?: return
        val cmd = command.trim()
        if (cmd.isBlank()) return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Выполняю команду на ПК…", "Running command on PC…")
                progress = -1f
            }
            try {
                val result = PcClient(conn.baseUrl, conn.authHash).execCommand(cmd)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    execOutput = tr(appLang, "Код ${result.code}\n${result.output.ifBlank { "(пустой вывод)" }}", "Code ${result.code}\n${result.output.ifBlank { "(no output)" }}")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    execOutput = tr(appLang, "Ошибка: ${e.message}", "Error: ${e.message}")
                }
            }
        }
    }

    fun loadNotes() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val list = PcClient(conn.baseUrl, conn.authHash).listNotes()
                withContext(Dispatchers.Main) { notes = list }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось получить заметки: ${e.message}", "Could not get notes: ${e.message}")) }
            }
        }
    }

    fun parseNoteTags(): List<String> = noteTagsText
        .split(",")
        .map { it.trim().take(40) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(10)

    fun noteIsDirty(): Boolean {
        val selected = notes.firstOrNull { it.id == selectedNoteId }
        return if (selected != null) {
            noteTitle != selected.title || noteText != selected.text ||
                notePinned != selected.pinned || noteArchived != selected.archived ||
                parseNoteTags() != selected.tags
        } else {
            noteTitle.isNotBlank() || noteText.isNotBlank() ||
                notePinned || noteArchived || parseNoteTags().isNotEmpty()
        }
    }

    fun openNoteEditor(note: BridgeNote) {
        selectedNoteId = note.id
        noteTitle = note.title
        noteText = note.text
        notePinned = note.pinned
        noteArchived = note.archived
        noteTagsText = note.tags.joinToString(", ")
        notesEditing = true
    }

    fun startNewNote() {
        selectedNoteId = null
        noteTitle = ""
        noteText = ""
        notePinned = false
        noteArchived = false
        noteTagsText = ""
        notesEditing = true
    }

    fun requestExitNoteEditor() {
        if (noteIsDirty()) {
            noteDiscardConfirm = true
        } else {
            notesEditing = false
        }
    }

    fun saveCurrentNote() {
        val conn = connection ?: return
        val title = noteTitle.trim().ifBlank {
            noteText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        }
        if (title.isBlank() && noteText.isBlank()) {
            toast(tr(appLang, "Заметка пустая — писать нечего", "The note is empty — nothing to write"))
            return
        }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Сохраняю заметку…", "Saving note…")
                progress = -1f
            }
            try {
                val saved = PcClient(conn.baseUrl, conn.authHash).saveNote(
                    selectedNoteId, title, noteText,
                    pinned = notePinned, archived = noteArchived, tags = parseNoteTags()
                )
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedNoteId = saved.id
                    noteTitle = saved.title
                    noteText = saved.text
                    notePinned = saved.pinned
                    noteArchived = saved.archived
                    noteTagsText = saved.tags.joinToString(", ")
                    notesEditing = false
                    toast(tr(appLang, "Сохранено — на ПК открывается по адресу ${conn.baseUrl}/notes", "Saved — open it on the PC at ${conn.baseUrl}/notes"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка сохранения заметки: ${e.message}", "Note save error: ${e.message}"))
                }
            }
        }
    }

    fun deleteCurrentNote() {
        val conn = connection ?: return
        val id = selectedNoteId
        noteDeleteConfirm = false
        if (id == null) {
            selectedNoteId = null
            noteTitle = ""
            noteText = ""
            notePinned = false
            noteArchived = false
            noteTagsText = ""
            notesEditing = false
            return
        }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Удаляю заметку…", "Deleting note…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).deleteNote(id)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedNoteId = null
                    noteTitle = ""
                    noteText = ""
                    notesEditing = false
                    toast(tr(appLang, "Заметка удалена", "Note deleted"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Ошибка удаления заметки: ${e.message}", "Note delete error: ${e.message}"))
                }
            }
        }
    }

    fun duplicateCurrentNote() {
        val conn = connection ?: return
        val id = selectedNoteId ?: return
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Дублирую заметку…", "Duplicating note…")
                progress = -1f
            }
            try {
                val copied = PcClient(conn.baseUrl, conn.authHash).duplicateNote(id)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    selectedNoteId = copied.id
                    noteTitle = copied.title
                    noteText = copied.text
                    notePinned = copied.pinned
                    noteArchived = copied.archived
                    noteTagsText = copied.tags.joinToString(", ")
                    notesEditing = false
                    toast(tr(appLang, "Копия создана", "Copy created"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Не удалось дублировать: ${e.message}", "Could not duplicate: ${e.message}"))
                }
            }
        }
    }

    fun uploadAttachmentFile(file: File, fileName: String, contentType: String) {
        val conn = connection ?: return
        val noteId = selectedNoteId
        if (noteId == null) {
            toast(tr(appLang, "Сначала сохрани заметку — потом прикрепляй файлы", "Save the note first — then attach files"))
            return
        }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                busyMessage = tr(appLang, "Загружаю вложение…", "Uploading attachment…")
                progress = -1f
            }
            try {
                PcClient(conn.baseUrl, conn.authHash).uploadNoteAttachment(noteId, file, fileName, contentType)
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Вложение добавлено", "Attachment added"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    busyMessage = null
                    progress = -1f
                    toast(tr(appLang, "Не удалось прикрепить: ${e.message}", "Could not attach: ${e.message}"))
                }
            }
        }
    }

    fun deleteAttachment(att: NoteAttachment) {
        val conn = connection ?: return
        val noteId = selectedNoteId ?: return
        noteAttachmentDeleteTarget = null
        scope.launch(Dispatchers.IO) {
            try {
                PcClient(conn.baseUrl, conn.authHash).deleteNoteAttachment(noteId, att.id)
                withContext(Dispatchers.Main) {
                    toast(tr(appLang, "Вложение удалено", "Attachment deleted"))
                    loadNotes()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось удалить вложение: ${e.message}", "Could not delete attachment: ${e.message}")) }
            }
        }
    }

    fun openAttachmentForView(noteId: String, att: NoteAttachment) {
        viewingNoteId = noteId
        viewingAttachment = att
        viewingBitmap = null
    }

    fun openAttachmentFile(noteId: String, att: NoteAttachment) {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val bytes = PcClient(conn.baseUrl, conn.authHash).noteAttachmentBytes(noteId, att.id)
                val dir = File(context.cacheDir, "attachments").apply { mkdirs() }
                val safeName = att.name.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "file.bin" }
                val dest = File(dir, "${att.id}_$safeName")
                dest.writeBytes(bytes)
                withContext(Dispatchers.Main) {
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, att.contentType.ifBlank { "application/octet-stream" })
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        toast(tr(appLang, "Нет приложения для открытия файла: ${e.message}", "No app to open the file: ${e.message}"))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось скачать вложение: ${e.message}", "Could not download attachment: ${e.message}")) }
            }
        }
    }

    fun checkConnection() {
        val conn = connection ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val info = PcClient(conn.baseUrl, conn.authHash).info()
                withContext(Dispatchers.Main) {
                    connection = PcConnection(conn.baseUrl, info)
                    toast(tr(appLang, "ПК онлайн: ${info.name}", "PC online: ${info.name}"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "ПК не отвечает", "PC is not responding")) }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    var name = "file.bin"
                    var size = 0L
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                        }
                    }
                    if (size <= 0L) {
                        context.contentResolver.openFileDescriptor(uri, "r")?.use { size = it.statSize }
                    }
                    val safe = name.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "file.bin" }
                    val dir = File(context.cacheDir, "uploads").apply { mkdirs() }
                    val dest = File(dir, "${System.currentTimeMillis()}_$safe")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { input.copyTo(it) }
                    } ?: throw IllegalStateException(deviceTr("пустой файл", "empty file"))
                    val finalSize = if (size > 0L) size else dest.length()
                    withContext(Dispatchers.Main) {
                        pickedFile = dest
                        pickedName = name
                        pickedSize = finalSize
                    }
                    if (filesRoot == "phone") {
                        uploadPicked()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { toast(deviceTr("Не удалось открыть файл: ${e.message}", "Could not open file: ${e.message}")) }
                }
            }
        }
    }

    fun clearBackground() {
        scope.launch(Dispatchers.IO) {
            bgFile.delete()
            withContext(Dispatchers.Main) {
                hasBackground = false
                backgroundVersion++
            }
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    bgFile.parentFile?.mkdirs()
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        bgFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException(deviceTr("пустая картинка", "empty image"))
                    withContext(Dispatchers.Main) {
                        hasBackground = true
                        backgroundVersion++
                        toast(tr(appLang, "Фон установлен", "Background set"))
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось поставить фон: ${e.message}", "Could not set background: ${e.message}")) }
                }
            }
        }
    }

    fun copyAttachmentUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            try {
                var name = "file.bin"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx) ?: name
                    }
                }
                val dir = File(context.cacheDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "${System.currentTimeMillis()}_att.bin")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException(deviceTr("пустой файл", "empty file"))
                val type = context.contentResolver.getType(uri)
                    ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase(Locale.ROOT))
                    ?: "application/octet-stream"
                withContext(Dispatchers.Main) {
                    uploadAttachmentFile(dest, name, type)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(tr(appLang, "Не удалось прикрепить файл: ${e.message}", "Could not attach file: ${e.message}")) }
            }
        }
    }

    val notePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) copyAttachmentUri(uri)
    }

    val noteFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) copyAttachmentUri(uri)
    }

    LaunchedEffect(viewerFile?.path, viewerSource) {
        val item = viewerFile ?: return@LaunchedEffect
        val conn = connection ?: return@LaunchedEffect
        if (item.isImage || item.isVideo) {
            try {
                heroBitmap = withContext(Dispatchers.IO) {
                    decodeSampledBytes(PcClient(conn.baseUrl, conn.authHash).thumbnailBytes(viewerSource, item.path), 720)
                }
            } catch (e: Exception) {
                heroBitmap = null
            }
            if (heroBitmap == null || viewerSourceRect == null) {
                viewerZoom.snapTo(1f)
            } else {
                viewerZoom.snapTo(0f)
                viewerZoom.animateTo(1f, tween(380))
            }
            if (item.isImage) {
                try {
                    viewerImage = withContext(Dispatchers.IO) {
                        decodeSampledBytes(PcClient(conn.baseUrl, conn.authHash).downloadBytes(viewerSource, item.path), 2048)
                    }
                } catch (e: Exception) {
                    viewerImage = null
                }
            }
        } else if (item.isText) {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    PcClient(conn.baseUrl, conn.authHash).downloadBytes(viewerSource, item.path)
                }
                editText = bytes.decodeToString()
            } catch (e: Exception) {
                editText = ""
            }
        }
    }

    LaunchedEffect(screen, connection?.baseUrl) {
        if (screen == BridgeScreen.NOTES) {
            loadNotes()
        }
    }

    LaunchedEffect(screen) {
        if (screen == BridgeScreen.CONTROL) {
            while (true) {
                mediaNowMs = System.currentTimeMillis()
                delay(50)
            }
        }
    }

    LaunchedEffect(screen, connection?.baseUrl) {
        if (screen == BridgeScreen.CONTROL) {
            loadMediaState()
            while (true) {
                delay(1000)
                loadMediaState()
            }
        }
        if (screen == BridgeScreen.MONITOR) {
            loadMonitor()
            while (true) {
                delay(2000)
                loadMonitor()
            }
        }
    }

    LaunchedEffect(screen, connection?.baseUrl, selectedTerminalId) {
        if (screen == BridgeScreen.TERMINAL) {
            loadTerminalSessions()
            while (true) {
                if (selectedTerminalId != null) {
                    pollTerminalOutputOnce(waitSec = 20)
                } else {
                    delay(200)
                }
            }
        }
    }

    DisposableEffect(gamepadFullscreen) {
        val enteredFullscreen = gamepadFullscreen
        val activity = context as? Activity
        val controller = activity?.let { WindowInsetsControllerCompat(it.window, it.window.decorView) }
        if (gamepadFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (enteredFullscreen) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller?.show(WindowInsetsCompat.Type.systemBars())
                activeRumbles.clear()
                lastRumbleSignature = null
                lastRumbleUntilMs = 0L
                lastRumbleLevel = 0f
                try {
                    vibrator?.cancel()
                } catch (e: Exception) {
                    // best effort; a missing VIBRATE permission must never crash disposal
                }
                resetGamepadState()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (backgroundEnabled) {
            startBridgeService(context)
            val base = prefs.getString("saved_base", "") ?: ""
            if (base.isNotBlank() && connection == null) {
                connectTo(base, expectedNick = savedNick.ifBlank { null }, silent = true)
            }
        }
    }

    LaunchedEffect(connection?.baseUrl, notifFromPc, clipboardEnabled, backgroundEnabled) {
        val conn = connection ?: return@LaunchedEffect
        if (backgroundEnabled) return@LaunchedEffect
        while (true) {
            try {
                withContext(Dispatchers.IO) {
                    val client = PcClient(conn.baseUrl, conn.authHash)
                    if (notifFromPc) {
                        val messages = client.fetchOutbox(lastOutboxId, waitSec = 25)
                        for (message in messages) {
                            showLocalNotification(context, message.title, message.text)
                            lastOutboxId = message.id
                            prefs.edit().putInt("last_outbox_id", message.id).apply()
                        }
                    }
                    if (clipboardEnabled) {
                        val phoneText = readPhoneClipboard(context)?.takeIf { it.isNotBlank() }
                        if (phoneText != null && phoneText != lastClipText) {
                            client.setClipboard(phoneText)
                            lastClipText = phoneText
                            prefs.edit().putString("last_clip_text", phoneText).apply()
                        }
                        val remote = client.clipboardWait(lastClipVersion, timeoutSec = 25)
                        lastClipVersion = remote.version
                        prefs.edit().putLong("last_clip_version", remote.version).apply()
                        if (remote.changed && remote.text.isNotBlank()) {
                            val localNow = readPhoneClipboard(context)
                            if (remote.text != localNow) {
                                writePhoneClipboard(context, remote.text)
                                lastClipText = remote.text
                                prefs.edit().putString("last_clip_text", remote.text).apply()
                                lastClipboardNote = tr(appLang, "С ПК пришло: ${remote.text.take(90)}", "From PC: ${remote.text.take(90)}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // transient network errors are ignored; next loop retries
            }
            if (!notifFromPc && !clipboardEnabled) {
                delay(4000)
            }
        }
    }

    DisposableEffect(clipboardEnabled, connection?.baseUrl) {
        if (!clipboardEnabled) {
            onDispose { }
        } else {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val listener = ClipboardManager.OnPrimaryClipChangedListener {
                val conn = connection
                val text = readPhoneClipboard(context)?.takeIf { it.isNotBlank() }
                if (conn != null && text != null && text != lastClipText) {
                    scope.launch(Dispatchers.IO) {
                        try {
                            PcClient(conn.baseUrl, conn.authHash).setClipboard(text)
                            lastClipText = text
                            prefs.edit().putString("last_clip_text", text).apply()
                        } catch (e: Exception) {
                            // transient; the loop push-check retries
                        }
                    }
                }
            }
            manager?.addPrimaryClipChangedListener(listener)
            onDispose { manager?.removePrimaryClipChangedListener(listener) }
        }
    }

    LaunchedEffect(gamepadFullscreen, connection?.baseUrl) {
        if (gamepadFullscreen) {
            val conn = connection ?: return@LaunchedEffect
            try {
                // Sync to the server's latest seq first: no replay of stale rumbles.
                val latest = withContext(Dispatchers.IO) {
                    PcClient(conn.baseUrl, conn.authHash).rumbleEvents(Long.MAX_VALUE / 4)
                }
                rumbleCursor = latest.seq
            } catch (e: Exception) {
                // keep cursor; polling below retries
            }
            while (true) {
                try {
                    val poll = withContext(Dispatchers.IO) {
                        PcClient(conn.baseUrl, conn.authHash).rumbleEvents(rumbleCursor, waitSec = 20)
                    }
                    rumbleCursor = poll.seq
                    poll.events.forEach { vibrateForRumble(it) }
                } catch (e: Exception) {
                    delay(100)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifi?.createMulticastLock("andrewbridge-discovery")?.apply { setReferenceCounted(false) }
        try {
            lock?.acquire()
        } catch (e: Exception) {
            // multicast lock is best-effort
        }
        val discovery = PcDiscovery { pc ->
            handler.post {
                val idx = discovered.indexOfFirst { it.address == pc.address && it.port == pc.port }
                if (idx < 0) {
                    discovered.add(pc)
                } else if (discovered[idx].name != pc.name || discovered[idx].nick != pc.nick) {
                    discovered[idx] = pc
                }
                // Autoconnect by saved server nick: walk in as soon as the
                // bound PC shows up in beacons, whatever its current IP is.
                val nick = pc.nick.ifBlank { pc.name }
                if (autoconnectEnabled && savedNick.isNotBlank() && nick.equals(savedNick, ignoreCase = true)) {
                    val current = connection
                    val alreadyThere = current != null && current.baseUrl == pc.baseUrl
                    val samePc = current == null ||
                        current.info.nick.equals(nick, ignoreCase = true) ||
                        current.info.name.equals(nick, ignoreCase = true)
                    if (!alreadyThere && samePc) {
                        connectTo(pc.baseUrl, expectedNick = nick, silent = true)
                    }
                }
            }
        }
        discovery.start()
        onDispose {
            discovery.stop()
            try {
                if (lock?.isHeld == true) lock.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    MaterialTheme(colorScheme = scheme) {
      Box(modifier = Modifier.fillMaxSize()) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (dark) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f))
            )
        }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !gamepadFullscreen,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Andrew's Bridge", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        tr(appLang, "Разделы приложения", "App sections"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (section in menuOrder) {
                        if (section in menuHidden) continue
                        val needsConnection = section != BridgeScreen.HOME && section != BridgeScreen.SETTINGS
                        if (needsConnection && connection == null) continue
                        NavigationDrawerItem(
                            selected = screen == section,
                            onClick = {
                                if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) {
                                    toast(tr(appLang, "Недоступно, эксклюзив для Linux.", "Unavailable, Linux exclusive."))
                                } else {
                                    screen = section
                                    if (section == BridgeScreen.SETTINGS) refreshPermissions()
                                    scope.launch { drawerState.close() }
                                }
                            },
                            icon = {
                                if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) {
                                    Box(Modifier.alpha(0.45f)) { SectionIcon(section) }
                                } else {
                                    SectionIcon(section)
                                }
                            },
                            label = {
                                Column(modifier = if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) Modifier.alpha(0.55f) else Modifier) {
                                    Text(sectionLabel(section, appLang))
                                    if (section == BridgeScreen.TERMINAL && connection?.isWindows == true) {
                                        Text(
                                            tr(appLang, "Недоступно, эксклюзив для Linux.", "Unavailable, Linux exclusive."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    NavigationDrawerItem(
                        selected = screen == BridgeScreen.CREDITS,
                        onClick = {
                            screen = BridgeScreen.CREDITS
                            scope.launch { drawerState.close() }
                        },
                        icon = { SectionIcon(BridgeScreen.CREDITS) },
                        label = { Text("Credits") }
                    )
                    Text(
                        tr(appLang, "Меню также открывается свайпом от левого края экрана.", "The menu also opens with a swipe from the left edge."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = if (bgBitmap != null) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                if (!gamepadFullscreen) TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (connection == null) "Andrew's Bridge" else "Andrew's Bridge • ${connection!!.info.name}",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                "By andrew1284prod",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = tr(appLang, "Меню", "Menu"), tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = lerp(MaterialTheme.colorScheme.primary, Color.Black, if (dark) 0.6f else 0.35f),
                        titleContentColor = Color.White
                    ),
                    actions = {
                        IconButton(
                            onClick = { startThemeTransition(!dark) },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                themeButtonCenter = coords.localToRoot(
                                    Offset(coords.size.width / 2f, coords.size.height / 2f)
                                )
                            }
                        ) {
                            Icon(
                                painter = painterResource(if (dark) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
                                contentDescription = tr(appLang, "Тема", "Theme"),
                                tint = Color.White
                            )
                        }
                    }
                )
            },
        ) { padding ->
            val conn = connection
            if (conn == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(tr(appLang, "Найти мой компьютер", "Find my computer"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        tr(appLang, "Запусти на ПК сервер AndrewBridge, и телефон найдёт его в сети сам. Либо введи адрес вручную.", "Launch the AndrewBridge server on your PC and the phone will find it on the network itself. Or enter the address manually."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = connectPassword,
                        onValueChange = { connectPassword = it },
                        label = { Text(tr(appLang, "Пароль от ПК (если задан на сервере)", "PC password (if set on the server)")) },
                        placeholder = { Text(tr(appLang, "необязательно", "optional")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    Text(
                        tr(appLang, "Пароль введётся один раз: телефон сохранит его SHA256-хэш и дальше будет заходить сам (автовход).", "The password is entered once: the phone saves its SHA256 hash and signs in by itself from then on (auto-login)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (busyMessage != null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(busyMessage ?: "")
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    if (savedBase.isNotBlank()) {
                        Surface(
                            onClick = {
                                connectTo(
                                    savedBase,
                                    authHashOverride = if (connectPassword.isNotBlank()) sha256Hex(connectPassword) else null,
                                    expectedNick = savedNick.ifBlank { null }
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.size(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(savedNick.ifBlank { savedName }.ifBlank { tr(appLang, "Сохранённый ПК", "Saved PC") }, fontWeight = FontWeight.Bold)
                                    Text(savedBase.removePrefix("http://"), style = MaterialTheme.typography.bodySmall)
                                    if (autoconnectEnabled) {
                                        Text(
                                            tr(appLang, "Автоподключение включено", "Autoconnect on"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(tr(appLang, "Подключить", "Connect"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text(tr(appLang, "ПК в сети", "PCs on the network"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (discovered.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(tr(appLang, "Ищем компьютеры с AndrewBridge Server…", "Searching for AndrewBridge Server computers…"), style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        discovered.forEach { pc ->
                            val pcNick = pc.nick.ifBlank { pc.name }
                            Surface(
                                onClick = {
                                    connectTo(
                                        pc.baseUrl,
                                        authHashOverride = if (connectPassword.isNotBlank()) sha256Hex(connectPassword) else null,
                                        expectedNick = pcNick
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.size(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pcNick, fontWeight = FontWeight.Bold)
                                        Text(pc.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (autoconnectEnabled && savedNick.isNotBlank() && pcNick.equals(savedNick, ignoreCase = true)) {
                                            Text(
                                                tr(appLang, "Автоподключение включено", "Autoconnect on"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(tr(appLang, "Подключить", "Connect"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text(tr(appLang, "Вручную", "Manually"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = manualAddress,
                        onValueChange = { manualAddress = it },
                        label = { Text(tr(appLang, "IP:порт ПК", "PC IP:port")) },
                        placeholder = { Text("10.112.107.188:8787") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, capitalization = KeyboardCapitalization.None)
                    )
                    Button(
                        onClick = {
                            connectTo(
                                manualAddress,
                                authHashOverride = if (connectPassword.isNotBlank()) sha256Hex(connectPassword) else null
                            )
                        },
                        enabled = manualAddress.isNotBlank() && busyMessage == null,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(tr(appLang, "Подключиться вручную", "Connect manually"), fontWeight = FontWeight.Bold)
                    }

                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr(appLang, "На компьютере запусти:", "On the computer launch:"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(tr(appLang, "Приложение Andrew's Bridge (TUI)", "The Andrew's Bridge app (TUI)"), style = MaterialTheme.typography.bodyMedium)
                            Text("andrew-bridge", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                tr(appLang, "Телефон и ПК должны быть в одной сети: один Wi-Fi роутер или хотспот телефона подходят.", "Phone and PC must be on the same network: one Wi-Fi router or the phone hotspot works."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SettingsSection(
                        conn = null,
                        themeMode = themeMode,
                        onTheme = { setTheme(it) },
                        hasBackground = hasBackground,
                        onPickBackground = { backgroundPicker.launch(arrayOf("image/*")) },
                        onClearBackground = { clearBackground() },
                        notifToPc = notifToPc,
                        onNotifToPc = { setNotifToPc(it) },
                        notifFromPc = notifFromPc,
                        onNotifFromPc = { setNotifFromPc(it) },
                        listenerGranted = listenerGranted,
                        onOpenListenerSettings = { openListenerSettings() },
                        onRefreshPermissions = { refreshPermissions() },
                        notifPermGranted = notifPermGranted,
                        onRequestNotifPermission = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        clipboardEnabled = clipboardEnabled,
                        onClipboardEnabled = { setClipboardEnabled(it) },
                        clipboardNote = lastClipboardNote,
                        onTestNotifyToPc = { testNotifyToPc() },
                        onTestNotifyToPhone = { testNotifyToPhone() },
                        onSendClipboardNow = { sendClipboardNow() },
                        backgroundEnabled = backgroundEnabled,
                        onBackgroundEnabled = { setBackgroundEnabled(it) },
                        boundName = savedName,
                        boundNick = savedNick.ifBlank { savedName },
                        autoconnectEnabled = autoconnectEnabled,
                        onAutoconnect = { setAutoconnectEnabled(it) },
                        appLang = appLang,
                        langPref = langPref,
                        onLangPref = { setLangPref(it) }
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    if (busyMessage != null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(busyMessage ?: "", style = MaterialTheme.typography.bodyMedium)
                                if (progress >= 0f) {
                                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }

                    BackHandler(enabled = screen != BridgeScreen.HOME) {
                        screen = BridgeScreen.HOME
                    }

                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(animationSpec = tween(320)) +
                                slideInHorizontally(animationSpec = tween(320)) { offset -> offset / 4 * direction }) togetherWith
                                (fadeOut(animationSpec = tween(220)) +
                                    slideOutHorizontally(animationSpec = tween(220)) { offset -> -offset / 4 * direction })
                        },
                        label = "bridgeScreen"
                    ) { targetScreen ->
                    when (targetScreen) {
                        BridgeScreen.HOME -> {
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
                                    Text(tr(appLang, "Быстрый доступ", "Quick access"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                val quickSections = listOf(BridgeScreen.FILES, BridgeScreen.CONTROL, BridgeScreen.NOTES, BridgeScreen.MONITOR).filter { it !in menuHidden }
                                items(quickSections.chunked(2)) { rowSections ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        for (section in rowSections) {
                                            Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.weight(1f).clickable { screen = section }
                                            ) {
                                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Box(
                                                        Modifier.size(44.dp).clip(CircleShape)
                                                            .background(if (dark) MaterialTheme.colorScheme.primaryContainer else Color.White)
                                                            .then(if (dark) Modifier else Modifier.border(1.dp, Color(0xFFE2E8F0), CircleShape)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        SectionIcon(section, Modifier.size(22.dp), tint = if (dark) Color.Unspecified else Color(0xFF0E7490))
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
                                            TextButton(onClick = { screen = BridgeScreen.SETTINGS }) { Text(tr(appLang, "Настройки", "Settings")) }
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
                        BridgeScreen.APKS -> {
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
                                            onValueChange = { apkSearch = it },
                                            label = { Text(tr(appLang, "Поиск APK", "Search APKs")) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        IconButton(onClick = { loadApks() }) {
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
                                                            onClick = { downloadAndInstall(item) },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(14.dp)
                                                        ) {
                                                            Text(tr(appLang, "Установить", "Install"))
                                                        }
                                                    }
                                                    item.versionCode > installedVc -> {
                                                        Button(
                                                            onClick = { downloadAndInstall(item) },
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
                                                        OutlinedButton(
                                                            onClick = { uninstallPackage(context, item.packageName) },
                                                            modifier = Modifier.weight(1f).height(48.dp),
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
                        BridgeScreen.FILES -> {
                            BackHandler(enabled = viewerFile != null) {
                                closeViewer()
                            }
                            BackHandler(enabled = viewerFile == null && filesRoot != null) {
                                if (currentPath.isNotEmpty()) {
                                    val parent = currentPath.substringBeforeLast('/', "")
                                    currentPath = parent
                                    files = emptyList()
                                    loadFiles(currentSource(), parent)
                                } else {
                                    filesRoot = null
                                    files = emptyList()
                                }
                            }
                            AnimatedVisibility(
                                visible = viewerFile != null,
                                enter = fadeIn(animationSpec = tween(220)),
                                exit = fadeOut(animationSpec = tween(160))
                            ) {
                            viewerFile?.let { vf ->
                                Column(
                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(onClick = { closeViewer() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(tr(appLang, "Назад", "Back")) }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vf.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Text(
                                                "${formatSize(vf.size, appLang)} • ${formatDate(vf.modified)} • ${if (viewerSource == "inbox") tr(appLang, "С телефона", "From phone") else tr(appLang, "С ПК", "From PC")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    when {
                                        vf.isVideo -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(Color.Black)
                                                    .onGloballyPositioned { viewerTargetRect = it.boundsInRoot() }
                                                    .clickable { openViewerVideo() }
                                            ) {
                                                if (viewerZoom.value >= 1f || heroBitmap == null) {
                                                    RemoteThumbnail(conn.baseUrl, viewerSource, vf, Modifier.fillMaxSize(), conn.authHash)
                                                }
                                                val heroImg = heroBitmap
                                                val heroSrc = viewerSourceRect
                                                val heroTgt = viewerTargetRect
                                                if (heroImg != null && heroSrc != null && heroTgt != null && viewerZoom.value < 1f) {
                                                    HeroImage(heroImg, heroSrc, heroTgt, viewerZoom.value, Modifier.align(Alignment.TopStart))
                                                }
                                                Box(modifier = Modifier.align(Alignment.Center).alpha(if (viewerZoom.value > 0.92f) 1f else 0f)) {
                                                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                                        Icon(Icons.Filled.PlayArrow, contentDescription = tr(appLang, "Открыть видео", "Open video"), tint = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp).size(40.dp))
                                                    }
                                                }
                                                if (vf.duration > 0) {
                                                    Surface(
                                                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color.Black.copy(alpha = 0.6f)
                                                    ) {
                                                        Text(formatDuration(vf.duration), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                    }
                                                }
                                            }
                                        }
                                        vf.isImage -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .onGloballyPositioned { viewerTargetRect = it.boundsInRoot() },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val img = viewerImage ?: heroBitmap
                                                if (img != null && viewerZoom.value >= 1f) {
                                                    Image(
                                                        bitmap = img.asImageBitmap(),
                                                        contentDescription = vf.name,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                } else if (img == null) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        CircularProgressIndicator()
                                                        Text(tr(appLang, "Загружаю картинку…", "Loading image…"), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                                val heroSrc = viewerSourceRect
                                                val heroTgt = viewerTargetRect
                                                val heroBmp = heroBitmap
                                                if (heroBmp != null && heroSrc != null && heroTgt != null && viewerZoom.value < 1f) {
                                                    HeroImage(heroBmp, heroSrc, heroTgt, viewerZoom.value, Modifier.align(Alignment.TopStart))
                                                }
                                            }
                                        }
                                        vf.isText -> {
                                            OutlinedTextField(
                                                value = editText,
                                                onValueChange = { editText = it },
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                label = { Text(if (viewerSource == "inbox") tr(appLang, "Текст файла — можно править", "File text — editable") else tr(appLang, "Текст (только чтение)", "Text (read-only)")) },
                                                enabled = viewerSource == "inbox",
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                            )
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(if (vf.isDir) R.drawable.ic_folder else R.drawable.ic_description),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(72.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { saveViewerFile() },
                                            enabled = busyMessage == null,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(if (vf.isText && viewerSource == "inbox") tr(appLang, "Сохранить текст", "Save text") else tr(appLang, "Сохранить", "Save"))
                                        }
                                        if (vf.isVideo) {
                                            Button(
                                                onClick = { openViewerVideo() },
                                                enabled = busyMessage == null,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(tr(appLang, "Открыть видео", "Open video"))
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { shareViewerFile() },
                                            enabled = busyMessage == null,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(tr(appLang, "Поделиться", "Share"))
                                        }
                                    }
                                    if (viewerSource == "inbox") {
                                        Row(
                                            modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    renameTarget = vf
                                                    renameText = vf.name
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(tr(appLang, "Переименовать", "Rename"))
                                            }
                                            OutlinedButton(
                                                onClick = { deleteTarget = vf },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                            ) {
                                                Text(tr(appLang, "Удалить", "Delete"))
                                            }
                                        }
                                    } else {
                                        Text(
                                            modifier = Modifier.alpha(if (viewerZoom.value > 0.92f) 1f else 0f),
                                            text = tr(appLang, "Папка «С ПК» только для чтения: можно смотреть, открывать и скачивать.", "The 'From PC' folder is read-only: you can view, open and download."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                }
                            }
                            if (viewerFile == null) {
                            AnimatedContent(
                                targetState = filesNavKey,
                                transitionSpec = {
                                    val direction = if (navigationDepth(targetState) >= navigationDepth(initialState)) 1 else -1
                                    (fadeIn(animationSpec = tween(320)) +
                                        slideInHorizontally(animationSpec = tween(320)) { offset -> offset / 4 * direction }) togetherWith
                                        (fadeOut(animationSpec = tween(220)) +
                                            slideOutHorizontally(animationSpec = tween(220)) { offset -> -offset / 4 * direction })
                                },
                                label = "filesNav"
                            ) { targetKey ->
                                val targetRoot: String? = if (targetKey == "root") null else targetKey.substringBefore(":")
                                val targetPath: String = if (targetKey == "root") "" else targetKey.substringAfter(":", "")
                                val targetSource: String = if (targetRoot == "phone") "inbox" else "shared"
                                if (targetRoot == null) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(tr(appLang, "Файлы", "Files"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                tr(appLang, "Две папки: что ты сам прислал с телефона — и что лежит на ПК. В телефонной можно добавлять, переименовывать, удалять и править файлы.", "Two folders: what you sent from the phone yourself — and what is on the PC. In the phone folder you can add, rename, delete and edit files."),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                filesRoot = "phone"
                                                currentPath = ""
                                                loadFiles("inbox", "")
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(painterResource(R.drawable.ic_smartphone), contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.size(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tr(appLang, "С телефона", "From phone"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        tr(appLang, "Присланное с этого телефона: можно добавлять, переименовывать, удалять и править", "Sent from this phone: you can add, rename, delete and edit"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(tr(appLang, "Файлов: ${conn.info.inboxCount}", "Files: ${conn.info.inboxCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                }
                                                Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                filesRoot = "pc"
                                                currentPath = ""
                                                loadFiles("shared", "")
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.size(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tr(appLang, "С ПК", "From PC"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        tr(appLang, "Что лежит на компьютере: смотреть, открывать и скачивать", "What is on the computer: view, open and download"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(tr(appLang, "Файлов: ${conn.info.shareCount}", "Files: ${conn.info.shareCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                }
                                                Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val source = targetSource
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(onClick = {
                                            if (targetPath.isNotEmpty()) {
                                                val parent = targetPath.substringBeforeLast('/', "")
                                                currentPath = parent
                                                files = emptyList()
                                                loadFiles(source, parent)
                                            } else {
                                                filesRoot = null
                                                files = emptyList()
                                            }
                                        }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(tr(appLang, "Назад", "Back"))
                                        }
                                        Text(
                                            tr(appLang, "Файлы", "Files") + " / " + if (targetRoot == "phone") tr(appLang, "С телефона", "From phone") else tr(appLang, "С ПК", "From PC") + if (targetPath.isEmpty()) "" else "/$targetPath",
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                        if (targetRoot == "phone") {
                                            Button(onClick = { picker.launch(arrayOf("*/*")) }, shape = RoundedCornerShape(14.dp)) {
                                                Icon(Icons.Filled.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text(tr(appLang, "Файл", "File"))
                                            }
                                        }
                                        IconButton(onClick = { loadFiles(source, targetPath) }) {
                                            Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить", "Update"), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Text(
                                        if (targetRoot == "phone") {
                                            tr(appLang, "Папка телефона на ПК: ${conn.info.inboxDir}\nМожно добавлять, переименовывать, удалять и править файлы.", "Phone folder on PC: ${conn.info.inboxDir}\nYou can add, rename, delete and edit files.")
                                        } else {
                                            tr(appLang, "Общая папка на ПК: ${conn.info.shareDir}\nТолько чтение: смотреть и скачивать.", "Shared folder on PC: ${conn.info.shareDir}\nRead-only: view and download.")
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (files.isEmpty()) {
                                        Text(
                                            if (targetRoot == "phone") tr(appLang, "Здесь пусто. Нажми «+ Файл», чтобы отправить что-нибудь с телефона.", "Empty here. Tap '+ File' to send something from the phone.") else tr(appLang, "Здесь пусто. Положи файлы в общую папку на ПК.", "Empty here. Put files into the shared folder on the PC."),
                                            modifier = Modifier.padding(16.dp),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            state = filesGridState,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            gridItems(files, key = { it.path }) { item ->
                                                Surface(
                                                    onClick = {
                                                        if (item.isDir) {
                                                            currentPath = item.path
                                                            files = emptyList()
                                                            loadFiles(source, item.path)
                                                        } else {
                                                            openViewer(item)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    tonalElevation = 1.dp
                                                ) {
                                                    Column {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(1f)
                                                                .onGloballyPositioned { coords ->
                                                                    if (item.isImage || item.isVideo) {
                                                                        thumbnailRects = thumbnailRects + (item.path to coords.boundsInRoot())
                                                                    }
                                                                }
                                                        ) {
                                                            when {
                                                                item.isDir -> Box(
                                                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(painterResource(R.drawable.ic_folder), contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                }
                                                                item.isImage || item.isVideo -> RemoteThumbnail(conn.baseUrl, source, item, Modifier.fillMaxSize(), conn.authHash)
                                                                else -> Box(
                                                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(painterResource(R.drawable.ic_description), contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                }
                                                            }
                                                            if (item.isVideo) {
                                                                Surface(
                                                                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    color = Color.Black.copy(alpha = 0.6f)
                                                                ) {
                                                                    Text(
                                                                        formatDuration(item.duration),
                                                                        color = Color.White,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                                    )
                                                                }
                                                            }
                                                            if (targetRoot == "phone") {
                                                                Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                                                                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f), modifier = Modifier.size(36.dp)) {
                                                                        IconButton(onClick = { deleteTarget = item }, modifier = Modifier.size(36.dp)) {
                                                                            Icon(Icons.Filled.Delete, contentDescription = tr(appLang, "Удалить", "Delete"), tint = Color.White, modifier = Modifier.size(18.dp))
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(Color.Black.copy(alpha = 0.55f))
                                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                        ) {
                                                            Column {
                                                                Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                                                Text(
                                                                    if (item.isDir) formatDate(item.modified) else "${formatSize(item.size, appLang)} • ${formatDate(item.modified)}",
                                                                    color = Color.White.copy(alpha = 0.75f),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                        if (targetRoot == "phone" && item.isDir) {
                                                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                                                TextButton(onClick = {
                                                                    renameTarget = item
                                                                    renameText = item.name
                                                                }) {
                                                                    Text(tr(appLang, "Переименовать", "Rename"))
                                                                }
                                                                TextButton(onClick = { deleteTarget = item }) {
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
                            }
                            }
                            }
                            if (renameTarget != null) {
                                val target = renameTarget!!
                                AlertDialog(
                                    onDismissRequest = { renameTarget = null },
                                    title = { Text(tr(appLang, "Переименовать", "Rename")) },
                                    text = {
                                        OutlinedTextField(
                                            value = renameText,
                                            onValueChange = { renameText = it },
                                            label = { Text(tr(appLang, "Новое имя", "New name")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val newName = renameText.trim()
                                            if (newName.isNotBlank()) {
                                                renameRemoteItem(target, newName)
                                            }
                                            renameTarget = null
                                        }) {
                                            Text(tr(appLang, "Сохранить", "Save"))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { renameTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (deleteTarget != null) {
                                val target = deleteTarget!!
                                AlertDialog(
                                    onDismissRequest = { deleteTarget = null },
                                    title = { Text(tr(appLang, "Удалить файл?", "Delete file?")) },
                                    text = { Text(tr(appLang, "«${target.name}» будет удалён на ПК безвозвратно.", "'${target.name}' will be permanently deleted on the PC.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            deleteRemoteItem(target)
                                            deleteTarget = null
                                        }) {
                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { deleteTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                        }
                        BridgeScreen.CONTROL -> {
                            if (gamepadFullscreen) {
                                BackHandler {
                                    if (gamepadEditing) {
                                        cancelGamepadEdit()
                                    } else {
                                        gamepadFullscreen = false
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            if (gamepadEditing) tr(appLang, "Настройка раскладки", "Layout setup") else tr(appLang, "Геймпад", "Gamepad"),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (gamepadEditing) {
                                            OutlinedButton(onClick = { cancelGamepadEdit() }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Отмена", "Cancel"))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(onClick = { showSavePresetDialog = true }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Сохранить", "Save"))
                                            }
                                        } else {
                                            OutlinedButton(onClick = { startGamepadEdit() }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Редактировать", "Edit"))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            OutlinedButton(onClick = { gamepadFullscreen = false }, shape = RoundedCornerShape(14.dp)) {
                                                Text(tr(appLang, "Выход", "Exit"))
                                            }
                                        }
                                    }
                                    val layout = activeGamepadLayout
                                    val u = layout.scale
                                    val controlsEnabled = !gamepadEditing
                                    val clusterAlpha = if (gamepadEditing) layout.opacity.coerceAtLeast(0.45f) else layout.opacity
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        val playW = maxWidth
                                        val playH = maxHeight
                                        val alphaFor: (String) -> Float = { id ->
                                            when {
                                                layout.isHidden(id) && gamepadEditing -> 0.15f
                                                layout.isHidden(id) -> 0f
                                                gamepadEditing -> layout.opacityFor(id).coerceAtLeast(0.35f)
                                                else -> layout.opacityFor(id)
                                            }
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.leftStickX, centerY = layout.leftStickY,
                                            width = 124.dp * u * layout.scaleFor("LSTICK"), height = 124.dp * u * layout.scaleFor("LSTICK"),
                                            editing = gamepadEditing, alphaValue = alphaFor("LSTICK"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("lstick", x, y) }
                                        ) {
                                            AnalogStick(
                                                offsetX = gpLX,
                                                offsetY = gpLY,
                                                deadzone = layout.deadzone,
                                                enabled = controlsEnabled && !layout.isHidden("LSTICK"),
                                                controlSize = 124.dp * u * layout.scaleFor("LSTICK"),
                                                knobSize = 52.dp * u * layout.scaleFor("LSTICK"),
                                                onChange = { x, y ->
                                                    gpLX = x; gpLY = y
                                                    sendGamepadState()
                                                },
                                                onRelease = {
                                                    gpLX = 0f; gpLY = 0f
                                                    sendGamepadState(force = true)
                                                }
                                            )
                                        }
                                        val dpadAllHidden = listOf("UP", "DOWN", "LEFT", "RIGHT").all { layout.isHidden(it) }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.dpadX, centerY = layout.dpadY,
                                            width = 52.dp * u, height = 52.dp * u,
                                            editing = gamepadEditing,
                                            alphaValue = if (dpadAllHidden && !gamepadEditing) 0f else clusterAlpha,
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("dpad", x, y) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp * u)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                            )
                                        }
                                        listOf("UP" to gpDup, "DOWN" to gpDdown, "LEFT" to gpDleft, "RIGHT" to gpDright).forEach { (id, pressed) ->
                                            val bs = 52.dp * u * layout.scaleFor(id)
                                            val (bcx, bcy) = buttonCenterFraction(layout, id, playW.value, playH.value, u)
                                            PlacedGamepadCluster(
                                                playWidth = playW, playHeight = playH,
                                                centerX = bcx, centerY = bcy,
                                                width = bs, height = bs,
                                                editing = gamepadEditing, alphaValue = alphaFor(id),
                                                onMove = { x, y -> draftGamepadLayout = layout.withButtonPosition(id, x, y) }
                                            ) {
                                                PadButton(buttonDisplayLabel(id), pressed, MaterialTheme.colorScheme.primary, Modifier.size(bs), ((if (id == "UP") 11f else 10f) * u * layout.scaleFor(id)).sp, enabled = controlsEnabled && !layout.isHidden(id)) { p ->
                                                    setPadButton(id, p)
                                                }
                                            }
                                        }
                                        listOf("LT", "RT", "LB", "RB", "BACK", "START").forEach { id ->
                                            val isMiddlePair = id == "BACK" || id == "START"
                                            val bw = (if (isMiddlePair) 56.dp else 64.dp) * u * layout.scaleFor(id)
                                            val bh = (if (isMiddlePair) 56.dp else 42.dp) * u * layout.scaleFor(id)
                                            val (bcx, bcy) = buttonCenterFraction(layout, id, playW.value, playH.value, u)
                                            PlacedGamepadCluster(
                                                playWidth = playW, playHeight = playH,
                                                centerX = bcx, centerY = bcy,
                                                width = bw, height = bh,
                                                editing = gamepadEditing, alphaValue = alphaFor(id),
                                                onMove = { x, y -> draftGamepadLayout = layout.withButtonPosition(id, x, y) }
                                            ) {
                                                PadButton(
                                                    buttonDisplayLabel(id),
                                                    padButtonState(id),
                                                    if (isMiddlePair) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary,
                                                    Modifier.size(width = bw, height = bh),
                                                    ((if (isMiddlePair) 10f else 13f) * u * layout.scaleFor(id)).sp,
                                                    enabled = controlsEnabled && !layout.isHidden(id)
                                                ) { p ->
                                                    setPadButton(id, p)
                                                }
                                            }
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.l3X, centerY = layout.l3Y,
                                            width = 54.dp * u * layout.scaleFor("L3"), height = 36.dp * u * layout.scaleFor("L3"),
                                            editing = gamepadEditing, alphaValue = alphaFor("L3"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("l3", x, y) }
                                        ) {
                                            PadButton(buttonDisplayLabel("L3"), gpL3, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(width = 54.dp * u * layout.scaleFor("L3"), height = 36.dp * u * layout.scaleFor("L3")), (11f * u * layout.scaleFor("L3")).sp, enabled = controlsEnabled && !layout.isHidden("L3")) { pressed ->
                                                setPadButton("L3", pressed)
                                            }
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.rightStickX, centerY = layout.rightStickY,
                                            width = 124.dp * u * layout.scaleFor("RSTICK"), height = 124.dp * u * layout.scaleFor("RSTICK"),
                                            editing = gamepadEditing, alphaValue = alphaFor("RSTICK"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("rstick", x, y) }
                                        ) {
                                            AnalogStick(
                                                offsetX = gpRX,
                                                offsetY = gpRY,
                                                deadzone = layout.deadzone,
                                                enabled = controlsEnabled && !layout.isHidden("RSTICK"),
                                                controlSize = 124.dp * u * layout.scaleFor("RSTICK"),
                                                knobSize = 52.dp * u * layout.scaleFor("RSTICK"),
                                                onChange = { x, y ->
                                                    gpRX = x; gpRY = y
                                                    sendGamepadState()
                                                },
                                                onRelease = {
                                                    gpRX = 0f; gpRY = 0f
                                                    sendGamepadState(force = true)
                                                }
                                            )
                                        }
                                        PlacedGamepadCluster(
                                            playWidth = playW, playHeight = playH,
                                            centerX = layout.r3X, centerY = layout.r3Y,
                                            width = 54.dp * u * layout.scaleFor("R3"), height = 36.dp * u * layout.scaleFor("R3"),
                                            editing = gamepadEditing, alphaValue = alphaFor("R3"),
                                            onMove = { x, y -> draftGamepadLayout = layout.moved("r3", x, y) }
                                        ) {
                                            PadButton(buttonDisplayLabel("R3"), gpR3, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(width = 54.dp * u * layout.scaleFor("R3"), height = 36.dp * u * layout.scaleFor("R3")), (11f * u * layout.scaleFor("R3")).sp, enabled = controlsEnabled && !layout.isHidden("R3")) { pressed ->
                                                setPadButton("R3", pressed)
                                            }
                                        }
                                        val abxyColors = mapOf(
                                            "Y" to MaterialTheme.colorScheme.error,
                                            "X" to MaterialTheme.colorScheme.primary,
                                            "B" to MaterialTheme.colorScheme.tertiary,
                                            "A" to MaterialTheme.colorScheme.secondary
                                        )
                                        listOf("Y", "X", "B", "A").forEach { id ->
                                            val bs = 64.dp * u * layout.scaleFor(id)
                                            val (bcx, bcy) = buttonCenterFraction(layout, id, playW.value, playH.value, u)
                                            PlacedGamepadCluster(
                                                playWidth = playW, playHeight = playH,
                                                centerX = bcx, centerY = bcy,
                                                width = bs, height = bs,
                                                editing = gamepadEditing, alphaValue = alphaFor(id),
                                                onMove = { x, y -> draftGamepadLayout = layout.withButtonPosition(id, x, y) }
                                            ) {
                                                PadButton(buttonDisplayLabel(id), padButtonState(id), abxyColors[id] ?: MaterialTheme.colorScheme.primary, Modifier.size(bs), (16f * u * layout.scaleFor(id)).sp, enabled = controlsEnabled && !layout.isHidden(id)) { p ->
                                                    setPadButton(id, p)
                                                }
                                            }
                                        }
                                    }
                                    if (gamepadEditing) {
                                        if (gamepadPanelCollapsed) {
                                            OutlinedButton(
                                                onClick = { gamepadPanelCollapsed = false },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp)
                                            ) {
                                                Text(tr(appLang, "Панель редактора", "Editor panel"))
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                                tonalElevation = 1.dp,
                                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(tr(appLang, "Размер ${kotlin.math.round(u * 100)}%", "Size ${kotlin.math.round(u * 100)}%"), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                            Slider(value = u, onValueChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(scale = v) } }, valueRange = 0.6f..1.5f)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(tr(appLang, "Прозрачность ${kotlin.math.round(layout.opacity * 100)}%", "Opacity ${kotlin.math.round(layout.opacity * 100)}%"), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                            Slider(value = layout.opacity, onValueChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(opacity = v) } }, valueRange = 0.3f..1f)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text("Deadzone ${kotlin.math.round(layout.deadzone * 100)}%", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                            Slider(value = layout.deadzone, onValueChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(deadzone = v) } }, valueRange = 0f..0.4f)
                                                        }
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Switch(
                                                            checked = layout.dpadAsStick,
                                                            onCheckedChange = { v -> draftGamepadLayout?.let { draftGamepadLayout = it.copy(dpadAsStick = v) } }
                                                        )
                                                        Text(tr(appLang, "D-Pad также двигает левый стик", "D-Pad also moves the left stick"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                         TextButton(onClick = { showButtonMapDialog = true }) { Text(tr(appLang, "Настроить кнопки", "Customize buttons")) }
                                                        TextButton(onClick = { draftGamepadLayout = draftGamepadLayout?.resetPositions() }) {
                                                            Text(tr(appLang, "Сброс позиций", "Reset positions"))
                                                        }
                                                        TextButton(onClick = { gamepadPanelCollapsed = true }) {
                                                            Text(tr(appLang, "Свернуть", "Collapse"))
                                                        }
                                                    }
                                                    Text(
                                                        tr(appLang, "Тяни каждую кнопку и стик по отдельности. «Сохранить» — в появившемся диалоге задай имя пресета.", "Drag each button and stick separately. 'Save' asks for the preset name in the dialog that appears."),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    }
                                    if (!gamepadEditing) {
                                        Text(
                                            tr(appLang, "Виртуальный геймпад на ПК получает всё в реальном времени, вибрация из игр — обратно на телефон. Выход — кнопка выше или системный назад.", "The virtual gamepad on the PC receives everything in real time, game vibration comes back to the phone. Exit — the button above or system Back."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(tr(appLang, "Управление ПК", "PC control"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                        Text(conn.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(tr(appLang, "Питание", "Power"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Button(
                                                    onClick = { powerConfirm = "shutdown" },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(painterResource(R.drawable.ic_power), contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Выкл", "Off"))
                                                }
                                                OutlinedButton(
                                                    onClick = { powerConfirm = "reboot" },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Рестарт", "Restart"))
                                                }
                                                OutlinedButton(
                                                    onClick = { powerConfirm = "suspend" },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp)
                                                ) {
                                                    Icon(painterResource(R.drawable.ic_dark_mode), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Сон", "Sleep"))
                                                }
                                            }
                                            Text(
                                                tr(appLang, "Команды идут через sudo-правила ПК (poweroff / reboot / zzz) с задержкой 1.5 секунды.", "Commands go through the PC's sudo rules (poweroff / reboot / zzz) with a 1.5 second delay."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(tr(appLang, "Медиа", "Media"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                IconButton(onClick = { loadMediaState() }) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить состояние", "Refresh state"), tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                            val currentPlayer = mediaState.players.firstOrNull { it.status == "Playing" }
                                                ?: mediaState.players.firstOrNull()
                                            if (currentPlayer == null) {
                                                Text(
                                                    tr(appLang, "На ПК сейчас ничего не играет. Запусти плеер (mpv, браузер, музыкальный плеер с MPRIS) — состояние появится здесь само.", "Nothing is playing on the PC right now. Launch a player (mpv, browser, an MPRIS music player) — the state will appear here by itself."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        currentPlayer.title.ifBlank { tr(appLang, "Без названия", "Untitled") },
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2
                                                    )
                                                    val artistAlbum = listOf(currentPlayer.artist, currentPlayer.album)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" — ")
                                                    if (artistAlbum.isNotBlank()) {
                                                        Text(
                                                            artistAlbum,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            when (currentPlayer.status) {
                                                                "Playing" -> tr(appLang, "Играет", "Playing")
                                                                "Paused" -> tr(appLang, "Пауза", "Paused")
                                                                "Stopped" -> tr(appLang, "Остановлено", "Stopped")
                                                                else -> currentPlayer.status
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (currentPlayer.status == "Playing") {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        if (mediaState.players.size > 1) {
                                                            Text(
                                                                tr(appLang, "плееров на ПК: ${mediaState.players.size}", "players on PC: ${mediaState.players.size}"),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    if (currentPlayer.lengthUs > 0L) {
                                                        val totalSec = (currentPlayer.lengthUs / 1_000_000f).coerceAtLeast(0f)
                                                        val positionSec = (currentPlayer.positionUs / 1_000_000f).coerceIn(0f, totalSec)
                                                        val rateSafe = if (currentPlayer.rate > 0f) currentPlayer.rate.coerceIn(0.25f, 4f) else 1f
                                                        val advanceSec = if (currentPlayer.status == "Playing") {
                                                            ((mediaNowMs - mediaStateAtMs).coerceAtLeast(0L) / 1000f) * rateSafe
                                                        } else {
                                                            0f
                                                        }
                                                        val effectiveSeek = (seekDragSeconds ?: (positionSec + advanceSec)).coerceIn(0f, totalSec)
                                                        Slider(
                                                            value = effectiveSeek,
                                                            onValueChange = { dragged -> seekDragSeconds = dragged },
                                                            onValueChangeFinished = {
                                                                val v = seekDragSeconds
                                                                seekDragSeconds = null
                                                                if (v != null) seekNow(v)
                                                            },
                                                            valueRange = 0f..totalSec,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                formatDurationUs((effectiveSeek * 1_000_000f).toLong()),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                formatDurationUs(currentPlayer.lengthUs),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                OutlinedButton(onClick = { mediaAction("play-pause") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Play/Pause", fontSize = 13.sp)
                                                }
                                                OutlinedButton(onClick = { mediaAction("previous") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Назад", "Back"))
                                                }
                                                OutlinedButton(onClick = { mediaAction("next") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(tr(appLang, "Вперёд", "Next"))
                                                }
                                            }
                                            val effectiveVolume = (volumeDragValue ?: mediaState.volume).coerceIn(0f, 1f)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(
                                                    painterResource(R.drawable.ic_volume_down),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Slider(
                                                    value = effectiveVolume,
                                                    onValueChange = { dragged ->
                                                        volumeDragValue = dragged
                                                        val nowMs = System.currentTimeMillis()
                                                        if (nowMs - lastVolumeSendAt >= 120L) {
                                                            lastVolumeSendAt = nowMs
                                                            setVolumeNow(dragged.coerceIn(0f, 1f), notify = false)
                                                        }
                                                    },
                                                    onValueChangeFinished = {
                                                        val v = volumeDragValue
                                                        volumeDragValue = null
                                                        lastVolumeSendAt = 0L
                                                        if (v != null) {
                                                            setVolumeNow(v.coerceIn(0f, 1f))
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(onClick = { setMutedNow(!mediaState.muted) }) {
                                                    Icon(
                                                        painterResource(R.drawable.ic_volume_mute),
                                                        contentDescription = if (mediaState.muted) tr(appLang, "Включить звук", "Unmute") else tr(appLang, "Заглушить", "Mute"),
                                                        tint = if (mediaState.muted) {
                                                            MaterialTheme.colorScheme.error
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        }
                                                    )
                                                }
                                            }
                                            Text(
                                                tr(appLang, "Громкость: ${kotlin.math.round(effectiveVolume * 100f)}%", "Volume: ${kotlin.math.round(effectiveVolume * 100f)}%") + if (mediaState.muted) tr(appLang, " (заглушено)", " (muted)") else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                tr(appLang, "Состояние, позиция и громкость обновляются каждую секунду, пока открыт раздел. Громкость применяется на ПК прямо во время движения ползунка.", "State, position and volume refresh every second while this section is open. Volume is applied on the PC right while the slider moves."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(tr(appLang, "Геймпад", "Gamepad"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                tr(appLang, "Полноэкранный контроллер: два стика, D-Pad, кнопки ABXY, LT/RT/LB/RB, Select/Start. На ПК появляется как настоящий виртуальный геймпад и работает в играх в реальном времени. Вибрация из игр приходит обратно на телефон.", "Fullscreen controller: two sticks, D-Pad, ABXY buttons, LT/RT/LB/RB, Select/Start. On the PC it appears as a real virtual gamepad and works in games in real time. Game vibration comes back to the phone."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(tr(appLang, "Пресет раскладки", "Layout preset"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                (builtinLayouts + customGamepadLayouts).forEach { layoutItem ->
                                                    FilterChip(
                                                        selected = gamepadPresetId == layoutItem.id,
                                                        onClick = { selectGamepadLayout(layoutItem.id) },
                                                        label = { Text(presetDisplayName(layoutItem, appLang)) }
                                                    )
                                                }
                                            }
                                            if (selectedGamepadLayout.custom) {
                                                TextButton(onClick = { deletePresetTarget = selectedGamepadLayout }) {
                                                    Text(tr(appLang, "Удалить пресет «${selectedGamepadLayout.name}»", "Delete preset '${selectedGamepadLayout.name}'"), color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            Text(
                                                tr(appLang, "Свой пресет: открой геймпад, нажми «Редактировать», перетащи блоки кнопок и стики, настрой размер, прозрачность и мёртвую зону — и сохрани под своим именем.", "Your own preset: open the gamepad, tap Edit, drag the button blocks and sticks, set size, opacity and deadzone — and save it under your own name."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = {
                                                    resetGamepadState()
                                                    gamepadFullscreen = true
                                                },
                                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Icon(painterResource(R.drawable.ic_gamepad), contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(tr(appLang, "Во весь экран", "Fullscreen"), fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    gamepadFullscreen = true
                                                    startGamepadEdit()
                                                },
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Text(tr(appLang, "Настроить свой пресет", "Customize my preset"))
                                            }
                                        }
                                    }
                                }
                            }
                            if (powerConfirm != null) {
                                val action = powerConfirm!!
                                AlertDialog(
                                    onDismissRequest = { powerConfirm = null },
                                    title = {
                                        Text(
                                            when (action) {
                                                "shutdown" -> tr(appLang, "Выключить ПК?", "Turn off PC?")
                                                "reboot" -> tr(appLang, "Перезагрузить ПК?", "Restart PC?")
                                                else -> tr(appLang, "Усыпить ПК?", "Put PC to sleep?")
                                            }
                                        )
                                    },
                                    text = { Text(tr(appLang, "Действие выполнится через 1.5 секунды, соединение с ПК оборвётся.", "The action runs in 1.5 seconds; the connection to the PC will drop.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            powerConfirm = null
                                            powerAction(action)
                                        }) {
                                            Text(tr(appLang, "Подтвердить", "Confirm"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { powerConfirm = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            }
                            if (showSavePresetDialog) {
                                AlertDialog(
                                    onDismissRequest = { showSavePresetDialog = false },
                                    title = { Text(tr(appLang, "Сохранить пресет", "Save preset")) },
                                    text = {
                                        OutlinedTextField(
                                            value = presetNameDraft,
                                            onValueChange = { presetNameDraft = it },
                                            label = { Text(tr(appLang, "Имя пресета", "Preset name")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { saveDraftGamepadLayout() }) { Text(tr(appLang, "Сохранить", "Save")) }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showSavePresetDialog = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (deletePresetTarget != null) {
                                val target = deletePresetTarget!!
                                AlertDialog(
                                    onDismissRequest = { deletePresetTarget = null },
                                    title = { Text(tr(appLang, "Удалить пресет?", "Delete preset?")) },
                                    text = { Text(tr(appLang, "Пресет «${target.name}» будет удалён.", "Preset '${target.name}' will be deleted.")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            persistCustomGamepadLayouts(customGamepadLayouts.filter { it.id != target.id })
                                            if (gamepadPresetId == target.id) {
                                                selectGamepadLayout("standard")
                                            }
                                            deletePresetTarget = null
                                        }) {
                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { deletePresetTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                    }
                                )
                            }
                            if (showButtonMapDialog && gamepadEditing) {
                                val draftLayout = draftGamepadLayout
                                if (draftLayout != null) {
                                    ButtonMappingDialog(
                                        layout = draftLayout,
                                        onLayoutChange = { draftGamepadLayout = it },
                                        onDismiss = { showButtonMapDialog = false },
                                        lang = appLang
                                    )
                                }
                            }
                        }
                        BridgeScreen.NOTES -> {
                            BackHandler(enabled = notesEditing && !noteDeleteConfirm && !noteDiscardConfirm && noteAttachmentDeleteTarget == null && viewingAttachment == null) {
                                requestExitNoteEditor()
                            }
                            LaunchedEffect(viewingAttachment?.id, viewingNoteId) {
                                val att = viewingAttachment
                                val nid = viewingNoteId
                                if (att != null && nid != null && att.contentType.startsWith("image/")) {
                                    try {
                                        viewingBitmap = withContext(Dispatchers.IO) {
                                            decodeSampledBytes(PcClient(conn.baseUrl, conn.authHash).noteAttachmentBytes(nid, att.id), 1080)
                                        }
                                    } catch (e: Exception) {
                                        viewingBitmap = null
                                    }
                                } else {
                                    viewingBitmap = null
                                }
                            }
                            if (notesEditing) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    item {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            IconButton(onClick = { requestExitNoteEditor() }) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(appLang, "Назад", "Back"))
                                            }
                                            Text(
                                                if (selectedNoteId == null) tr(appLang, "Новая заметка", "New note") else tr(appLang, "Заметка", "Note"),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    item {
                                        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                OutlinedTextField(
                                                    value = noteTitle,
                                                    onValueChange = { noteTitle = it },
                                                    label = { Text(tr(appLang, "Заголовок", "Title")) },
                                                    placeholder = { Text(tr(appLang, "Если пусто — возьмём первую строку текста", "If empty, the first line of text is used")) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    maxLines = 2,
                                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                                )
                                                OutlinedTextField(
                                                    value = noteText,
                                                    onValueChange = { noteText = it },
                                                    label = { Text(tr(appLang, "Текст", "Text")) },
                                                    placeholder = { Text(tr(appLang, "Текст заметки…", "Note text…")) },
                                                    modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp),
                                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                                )
                                                val wordCount = if (noteText.isBlank()) 0 else noteText.trim().split(Regex("\\s+")).size
                                                Text(
                                                    tr(appLang, "$wordCount слов • ${noteText.length} симв.", "$wordCount words • ${noteText.length} chars"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                OutlinedTextField(
                                                    value = noteTagsText,
                                                    onValueChange = { noteTagsText = it },
                                                    label = { Text(tr(appLang, "Теги через запятую", "Tags separated by commas")) },
                                                    placeholder = { Text(tr(appLang, "работа, дом, идея", "work, home, idea")) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                                                )
                                                SwitchRow(
                                                    title = tr(appLang, "Закреплённая", "Pinned"),
                                                    subtitle = tr(appLang, "Показывать первой в списке заметок", "Show first in the notes list"),
                                                    checked = notePinned,
                                                    onCheckedChange = { notePinned = it }
                                                )
                                                SwitchRow(
                                                    title = tr(appLang, "В архиве", "Archived"),
                                                    subtitle = tr(appLang, "Скрыта из обычного списка, найти можно через фильтр архива", "Hidden from the regular list; find it with the archive filter"),
                                                    checked = noteArchived,
                                                    onCheckedChange = { noteArchived = it }
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Button(
                                                        onClick = { saveCurrentNote() },
                                                        enabled = busyMessage == null && (noteTitle.isNotBlank() || noteText.isNotBlank()),
                                                        modifier = Modifier.weight(1f).height(52.dp),
                                                        shape = RoundedCornerShape(16.dp)
                                                    ) {
                                                        Text(tr(appLang, "Сохранить", "Save"), fontWeight = FontWeight.Bold)
                                                    }
                                                    if (selectedNoteId != null) {
                                                        OutlinedButton(
                                                            onClick = { noteDeleteConfirm = true },
                                                            modifier = Modifier.height(52.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            val stamp = "\n---\n" +
                                                                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date()) + "\n"
                                                            noteText += stamp
                                                        },
                                                        modifier = Modifier.weight(1f).height(48.dp),
                                                        shape = RoundedCornerShape(16.dp)
                                                    ) {
                                                        Text(tr(appLang, "Вставить время", "Insert time"))
                                                    }
                                                    if (selectedNoteId != null) {
                                                        OutlinedButton(
                                                            onClick = { duplicateCurrentNote() },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Text(tr(appLang, "Дублировать", "Duplicate"))
                                                        }
                                                    }
                                                }
                                                Text(tr(appLang, "Вложения", "Attachments"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                val currentNote = notes.firstOrNull { it.id == selectedNoteId }
                                                if (selectedNoteId == null) {
                                                    Text(
                                                        tr(appLang, "Сначала сохрани заметку — потом можно прикреплять фото и файлы.", "Save the note first — then you can attach photos and files."),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    if (currentNote?.attachments.isNullOrEmpty()) {
                                                        Text(
                                                            tr(appLang, "Нет вложений.", "No attachments."),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    } else {
                                                        currentNote!!.attachments.forEach { att ->
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                Icon(
                                                                    painterResource(
                                                                        if (att.contentType.startsWith("image/")) R.drawable.ic_image else R.drawable.ic_description
                                                                    ),
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(26.dp),
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(att.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                                    Text(
                                                                        formatSize(att.size, appLang),
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                                TextButton(onClick = { openAttachmentForView(selectedNoteId!!, att) }) {
                                                                    Text(tr(appLang, "Открыть", "Open"))
                                                                }
                                                                IconButton(onClick = { noteAttachmentDeleteTarget = att }) {
                                                                    Icon(Icons.Filled.Delete, contentDescription = tr(appLang, "Удалить вложение", "Delete attachment"), tint = MaterialTheme.colorScheme.error)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        OutlinedButton(
                                                            onClick = { notePhotoPicker.launch("image/*") },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Icon(painterResource(R.drawable.ic_image), contentDescription = null)
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(tr(appLang, "Фото", "Photo"))
                                                        }
                                                        OutlinedButton(
                                                            onClick = { noteFilePicker.launch("*/*") },
                                                            enabled = busyMessage == null,
                                                            modifier = Modifier.weight(1f).height(48.dp),
                                                            shape = RoundedCornerShape(16.dp)
                                                        ) {
                                                            Icon(painterResource(R.drawable.ic_description), contentDescription = null)
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(tr(appLang, "Файл", "File"))
                                                        }
                                                    }
                                                }
                                                Text(
                                                    tr(appLang, "Хранится на ПК (${conn.baseUrl}/notes) — тот же адрес открой в браузере на компьютере, чтобы править заметку с ПК.", "Stored on PC (${conn.baseUrl}/notes) — open the same address in a browser on the computer to edit the note from the PC."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                if (noteDeleteConfirm) {
                                    AlertDialog(
                                        onDismissRequest = { noteDeleteConfirm = false },
                                        title = { Text(tr(appLang, "Удалить заметку?", "Delete note?")) },
                                        text = { Text(tr(appLang, "Заметка удалится и на телефоне, и на ПК.", "The note will be deleted on the phone and on the PC.")) },
                                        confirmButton = {
                                            TextButton(onClick = { deleteCurrentNote() }) {
                                                Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { noteDeleteConfirm = false }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                        }
                                    )
                                }
                                if (noteDiscardConfirm) {
                                    AlertDialog(
                                        onDismissRequest = { noteDiscardConfirm = false },
                                        title = { Text(tr(appLang, "Есть несохранённые изменения", "Unsaved changes")) },
                                        text = { Text(tr(appLang, "Выйти без сохранения? Изменения пропадут.", "Leave without saving? Changes will be lost.")) },
                                        confirmButton = {
                                            TextButton(onClick = {
                                                noteDiscardConfirm = false
                                                notesEditing = false
                                            }) {
                                                Text(tr(appLang, "Не сохранять", "Discard"), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { noteDiscardConfirm = false }) { Text(tr(appLang, "Продолжить править", "Keep editing")) }
                                        }
                                    )
                                }
                                if (noteAttachmentDeleteTarget != null) {
                                    val att = noteAttachmentDeleteTarget!!
                                    AlertDialog(
                                        onDismissRequest = { noteAttachmentDeleteTarget = null },
                                        title = { Text(tr(appLang, "Удалить вложение?", "Delete attachment?")) },
                                        text = { Text(tr(appLang, "${att.name} удалится из заметки на телефоне и на ПК.", "${att.name} will be removed from the note on the phone and on the PC.")) },
                                        confirmButton = {
                                            TextButton(onClick = { deleteAttachment(att) }) {
                                                Text(tr(appLang, "Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { noteAttachmentDeleteTarget = null }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                        }
                                    )
                                }
                                if (viewingAttachment != null) {
                                    val att = viewingAttachment!!
                                    val isImage = att.contentType.startsWith("image/")
                                    AlertDialog(
                                        onDismissRequest = {
                                            viewingAttachment = null
                                            viewingBitmap = null
                                        },
                                        title = { Text(att.name, maxLines = 2) },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                if (isImage) {
                                                    val bmp = viewingBitmap
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = att.name,
                                                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                                                            contentScale = ContentScale.Fit
                                                        )
                                                    } else {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                                            Text(tr(appLang, "Загружаю картинку с ПК…", "Loading image from PC…"))
                                                        }
                                                    }
                                                } else {
                                                    Text(tr(appLang, "Файл можно скачать и открыть системным приложением.", "The file can be downloaded and opened with the system app."))
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            if (isImage) {
                                                TextButton(onClick = {
                                                    viewingAttachment = null
                                                    viewingBitmap = null
                                                }) { Text(tr(appLang, "Закрыть", "Close")) }
                                            } else {
                                                TextButton(onClick = {
                                                    val nid = viewingNoteId
                                                    viewingAttachment = null
                                                    viewingBitmap = null
                                                    if (nid != null) openAttachmentFile(nid, att)
                                                }) { Text(tr(appLang, "Открыть файл", "Open file")) }
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = {
                                                viewingAttachment = null
                                                viewingBitmap = null
                                            }) { Text(tr(appLang, "Отмена", "Cancel")) }
                                        }
                                    )
                                }
                            } else {
                                val filteredNotes = notes.filter { note ->
                                    if (!showArchivedNotes && note.archived) {
                                        false
                                    } else if (notesSearch.isBlank()) {
                                        true
                                    } else {
                                        note.title.contains(notesSearch, ignoreCase = true) ||
                                            note.text.contains(notesSearch, ignoreCase = true) ||
                                            note.tags.any { it.contains(notesSearch, ignoreCase = true) }
                                    }
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tr(appLang, "Заметки", "Notes"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                tr(appLang, "${conn.baseUrl}/notes — править с ПК в браузере", "${conn.baseUrl}/notes — edit from PC in a browser"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                    item {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = notesSearch,
                                                onValueChange = { notesSearch = it },
                                                label = { Text(tr(appLang, "Поиск по заметкам", "Search notes")) },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                            IconButton(onClick = { loadNotes() }) {
                                                Icon(Icons.Filled.Refresh, contentDescription = tr(appLang, "Обновить", "Update"), tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    item {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = showArchivedNotes,
                                                onClick = { showArchivedNotes = !showArchivedNotes },
                                                label = { Text(tr(appLang, "Показать архивные", "Show archived")) }
                                            )
                                        }
                                    }
                                    item {
                                        Button(
                                            onClick = { startNewNote() },
                                            modifier = Modifier.fillMaxWidth().height(52.dp),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text(tr(appLang, tr(appLang, "Новая заметка", "New note"), "New note"), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (filteredNotes.isEmpty()) {
                                        item {
                                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        if (notes.isEmpty()) tr(appLang, "Заметок пока нет", "No notes yet") else tr(appLang, "Ничего не найдено", "Nothing found"),
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        tr(appLang, "Создай первую кнопкой выше или напиши заметку на ПК: ${conn.baseUrl}/notes", "Create the first one with the button above, or write a note on the PC: ${conn.baseUrl}/notes"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    items(filteredNotes, key = { it.id }) { note ->
                                        Surface(
                                            onClick = { openNoteEditor(note) },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Icon(
                                                    painterResource(R.drawable.ic_description),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(30.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        note.title.ifBlank { tr(appLang, "Без названия", "Untitled") },
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2
                                                    )
                                                    val preview = note.text.replace('\n', ' ').trim()
                                                    if (preview.isNotBlank()) {
                                                        Text(
                                                            preview,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2
                                                        )
                                                    }
                                                    if (note.pinned) {
                                                        Text(
                                                            tr(appLang, "Закреплено", "Pinned"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    if (note.tags.isNotEmpty()) {
                                                        Text(
                                                            note.tags.joinToString(" ") { "#$it" },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    if (note.attachments.isNotEmpty()) {
                                                        Text(
                                                            tr(appLang, "Вложений: ${note.attachments.size}", "Attachments: ${note.attachments.size}"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (note.archived) {
                                                        Text(
                                                            tr(appLang, "В архиве", "Archived"),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Text(
                                                    formatDate(note.updatedAt),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        BridgeScreen.TERMINAL -> {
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
                                                    onClick = { createTerminalSession() },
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
                                                        onClick = { closeSelectedTerminal() },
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
                                                                onClick = { selectTerminalSession(session.id) },
                                                                shape = RoundedCornerShape(50)
                                                            ) {
                                                                Text(label, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                                            }
                                                        } else {
                                                            OutlinedButton(
                                                                onClick = { selectTerminalSession(session.id) },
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
                                                    onValueChange = { terminalInput = it },
                                                    label = { Text(tr(appLang, "Команда", "Command")) },
                                                    placeholder = { Text("ls -la ~/.local/share/andrew-bridge/andrewsbridgedata") },
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 3,
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                                )
                                                Button(
                                                    onClick = {
                                                        sendTerminalData(terminalInput + '\r')
                                                        terminalInput = ""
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
                                                    onClick = { sendTerminalData(3.toChar().toString()) },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text("Ctrl+C", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { sendTerminalData(12.toChar().toString()) },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text("Ctrl+L", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { sendTerminalData("\t") },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text("Tab", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { sendTerminalData(27.toChar().toString() + "[A") },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text(tr(appLang, "Вверх", "Up"), style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { sendTerminalData(27.toChar().toString() + "[B") },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text(tr(appLang, "Вниз", "Down"), style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { sendTerminalData(27.toChar().toString() + "[D") },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text(tr(appLang, "Влево", "Left"), style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { sendTerminalData(27.toChar().toString() + "[C") },
                                                    enabled = selectedTerminalId != null,
                                                    shape = RoundedCornerShape(50)
                                                ) { Text(tr(appLang, "Вправо", "Right"), style = MaterialTheme.typography.bodySmall) }
                                                OutlinedButton(
                                                    onClick = { terminalOutput = "" },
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
                        BridgeScreen.MONITOR -> {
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
                        BridgeScreen.CREDITS -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(tr(appLang, "Авторы", "Credits"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    tr(appLang, "Люди, которые тащат этот проект", "The people behind this project"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        CreditRow(role = tr(appLang, "Тестер", "Tester"), name = "Andrew1284prod")
                                        CreditRow(role = tr(appLang, "Двигатель прогресса", "Engine of progress"), name = "Andrew1284prod")
                                        CreditRow(role = tr(appLang, "Разработчик идей", "Idea developer"), name = "Andrew1284prod")
                                        CreditRow(role = tr(appLang, "Кодер", "Coder"), name = "Muse Ember 1.1 Free (OpenCode)")
                                    }
                                }
                                Text(
                                    tr(appLang, "Andrew's Bridge — телефон, ПК и одна локальная сеть.", "Andrew's Bridge — phone, PC and one local network."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(tr(appLang, "Сборка 43 — Yolo", "Build 43 — Yolo"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(tr(appLang, "S — Stable: стабильный релиз", "S — Stable: a stable release"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(tr(appLang, "MRS — Maybe-Really-Stable: ну, почти стабильно", "MRS — Maybe-Really-Stable: well, almost stable"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(tr(appLang, "BF — Bug-Fix: фикс багов", "BF — Bug-Fix: bug fixes"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(tr(appLang, "HF — HotFix: срочный фикс", "HF — HotFix: urgent fix"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(tr(appLang, "NSIG — Not-Stable-I-Guess: нестабильно, наверное", "NSIG — Not-Stable-I-Guess: not stable, I guess"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(tr(appLang, "YOLO — Yolo: рискнули — улетело", "YOLO — Yolo: sent it anyway"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(tr(appLang, "WIP — Work-In-Progress: ещё делается", "WIP — Work-In-Progress: still in progress"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        BridgeScreen.SETTINGS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    SettingsSection(
                                        conn = conn,
                                        themeMode = themeMode,
                                        onTheme = { setTheme(it) },
                                        hasBackground = hasBackground,
                                        onPickBackground = { backgroundPicker.launch(arrayOf("image/*")) },
                                        onClearBackground = { clearBackground() },
                                        notifToPc = notifToPc,
                                        onNotifToPc = { setNotifToPc(it) },
                                        notifFromPc = notifFromPc,
                                        onNotifFromPc = { setNotifFromPc(it) },
                                        listenerGranted = listenerGranted,
                                        onOpenListenerSettings = { openListenerSettings() },
                                        onRefreshPermissions = { refreshPermissions() },
                                        notifPermGranted = notifPermGranted,
                                        onRequestNotifPermission = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                        clipboardEnabled = clipboardEnabled,
                                        onClipboardEnabled = { setClipboardEnabled(it) },
                                        clipboardNote = lastClipboardNote,
                                        onTestNotifyToPc = { testNotifyToPc() },
                                        onTestNotifyToPhone = { testNotifyToPhone() },
                                        onSendClipboardNow = { sendClipboardNow() },
                        backgroundEnabled = backgroundEnabled,
                        onBackgroundEnabled = { setBackgroundEnabled(it) },
                        boundName = savedName,
                        boundNick = savedNick.ifBlank { savedName },
                        autoconnectEnabled = autoconnectEnabled,
                        onAutoconnect = { setAutoconnectEnabled(it) },
                        appLang = appLang,
                        langPref = langPref,
                        onLangPref = { setLangPref(it) }
                                    )
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tr(appLang, "Разделы бокового меню", "Drawer sections"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                tr(appLang, "Порядок и видимость разделов. Credits всегда последний и не скрывается.", "Order and visibility of sections. Credits is always last and cannot be hidden."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            for (section in menuOrder) {
                                                val sectionIndex = menuOrder.indexOf(section)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                SectionIcon(section, Modifier.size(22.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                        Text(sectionLabel(section, appLang))
                                                        if (section in DEV_MENU_SECTIONS) {
                                                            Text(tr(appLang, "Для разработчиков", "For developers"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                        }
                                                }
                                                IconButton(
                                                onClick = {
                                                    if (sectionIndex > 0) {
                                                        menuOrder = menuOrder.toMutableList().also { val moved = it.removeAt(sectionIndex); it.add(sectionIndex - 1, moved) }
                                                        persistMenuPrefs()
                                                    }
                                                },
                                                enabled = sectionIndex > 0
                                            ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr(appLang, "Выше", "Up")) }
                                                IconButton(
                                                onClick = {
                                                    if (sectionIndex < menuOrder.lastIndex) {
                                                        menuOrder = menuOrder.toMutableList().also { val moved = it.removeAt(sectionIndex); it.add(sectionIndex + 1, moved) }
                                                        persistMenuPrefs()
                                                    }
                                                },
                                                enabled = sectionIndex < menuOrder.lastIndex
                                            ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr(appLang, "Ниже", "Down")) }
                                                Switch(
                                                checked = section !in menuHidden,
                                                onCheckedChange = { on ->
                                                    menuHidden = if (on) menuHidden - section else menuHidden + section
                                                    persistMenuPrefs()
                                                }
                                                )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                SectionIcon(BridgeScreen.CREDITS, Modifier.size(22.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                Text("Credits")
                                                Text(tr(appLang, "Всегда последний, скрыть нельзя", "Always last, cannot be hidden"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(tr(appLang, "Компьютер", "Computer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(6.dp))
                                            InfoRow(tr(appLang, "Имя", "Name"), conn.info.name)
                                            InfoRow(tr(appLang, "Адрес", "Address"), conn.baseUrl)
                                            InfoRow(tr(appLang, "Версия сервера", "Server version"), conn.info.version.toString())
                                            InfoRow(tr(appLang, "APK в папке", "APKs in folder"), conn.info.apkCount.toString())
                                            InfoRow(tr(appLang, "Файлов в общей папке", "Files in shared folder"), conn.info.shareCount.toString())
                                            InfoRow(tr(appLang, "Свободно на диске", "Free disk space"), formatSize(conn.info.diskFree, appLang))
                                        }
                                    }
                                }
                                item {
                                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tr(appLang, "Папки на ПК", "Folders on PC"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("APK:      ${conn.info.apkDir}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                            Text(tr(appLang, "Файлы:    ${conn.info.shareDir}", "Files:    ${conn.info.shareDir}"), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                            Text(tr(appLang, "Входящие: ${conn.info.inboxDir}", "Incoming: ${conn.info.inboxDir}"), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                item {
                                    Button(onClick = { checkConnection() }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)) {
                                        Text(tr(appLang, "Проверить связь", "Check connection"), fontWeight = FontWeight.Bold)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            connection = null
                                            apks = emptyList()
                                            files = emptyList()
                                            currentPath = ""
                                            notes = emptyList()
                                            notesEditing = false
                                            selectedNoteId = null
                                            noteTitle = ""
                                            noteText = ""
                                            screen = BridgeScreen.HOME
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(tr(appLang, "Отключиться / сменить ПК", "Disconnect / switch PC"))
                                    }
                                }
                                item {
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            tr(appLang, "Andrew's Bridge работает только в твоей локальной сети. Не открывай порт 8787 в интернет.", "Andrew's Bridge works only on your local network. Never open port 8787 to the internet."),
                                            modifier = Modifier.padding(14.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
    if (revealBitmap != null) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bmp = revealBitmap!!
            val clip = Path().apply {
                addRect(Rect(Offset.Zero, size))
                addOval(Rect(center = themeButtonCenter, radius = revealAnim.value))
                fillType = PathFillType.EvenOdd
            }
            clipPath(clip) {
                drawImage(
                    bmp.asImageBitmap(),
                    topLeft = Offset(0f, -(bmp.height - size.height).coerceAtLeast(0f).toFloat())
                )
            }
        }
    }
      }
    }
}

// Builds a phone waveform from the uploaded ff_effect itself: periodic
// waveform shape, constant/ramp levels and the attack/fade envelope are
// sampled into segments instead of chopping strong/weak motors on/off.
// durationMs <= 0 means "until stopped" (looping waveform).
private fun rumbleAmplitude(level01: Float): Int {
    val level = level01.coerceIn(0f, 1f)
    return (255f * level.pow(0.75f)).roundToInt().coerceIn(0, 255)
}

private fun combinedRumbleLevel(strong: Int, weak: Int): Float {
    val s = strong.coerceIn(0, 65535) / 65535f
    val w = weak.coerceIn(0, 65535) / 65535f
    return maxOf(s, w) * 0.72f + minOf(s, w) * 0.28f
}

private fun rumblePrimaryScore(event: RumbleEvent): Float = when (event.effectType) {
    0x51 -> ((abs(event.magnitude) + abs(event.offset)) / 32767f).coerceIn(0f, 1f)
    0x52 -> (abs(event.level) / 32767f).coerceIn(0f, 1f)
    0x53 -> (maxOf(abs(event.startLevel), abs(event.endLevel)) / 32767f).coerceIn(0f, 1f)
    else -> combinedRumbleLevel(event.strong, event.weak)
}

private fun periodicWaveValue(waveform: Int, frac: Float): Float {
    val f = frac.coerceIn(0f, 1f)
    return when (waveform) {
        0x58 -> if (f < 0.5f) 1f else -1f // FF_SQUARE
        0x59 -> if (f < 0.5f) -1f + 4f * f else 3f - 4f * f // FF_TRIANGLE
        0x5b -> -1f + 2f * f // FF_SAW_UP
        0x5c -> 1f - 2f * f // FF_SAW_DOWN
        else -> sin(2.0 * PI * f).toFloat() // FF_SINE / FF_CUSTOM
    }
}

// Instantaneous 0..1 level of the primary effect at tMs into playback,
// with envelope attack (game-provided or a short synthesized ramp from
// fromFactor) and fade-out applied.
private fun effectLevelAt(
    primary: RumbleEvent?,
    tMs: Long,
    durationMs: Long,
    combinedStrong: Int,
    combinedWeak: Int,
    fromFactor: Float,
    useAttackRamp: Boolean,
    applyEnvelopeAttack: Boolean = true
): Float {
    if (primary == null) return combinedRumbleLevel(combinedStrong, combinedWeak)
    var base = when (primary.effectType) {
        0x51 -> {
            val period = primary.periodMs.coerceAtLeast(1).toLong()
            val frac = (((tMs % period).toFloat() / period.toFloat()) + primary.phase / 36000f) % 1f
            val value = primary.offset / 32767f +
                (primary.magnitude / 32767f) * periodicWaveValue(primary.waveform, frac)
            abs(value)
        }
        0x52 -> abs(primary.level / 32767f)
        0x53 -> {
            val start = abs(primary.startLevel / 32767f)
            val end = abs(primary.endLevel / 32767f)
            if (durationMs > 0L) {
                val p = (tMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                start + (end - start) * p
            } else {
                end
            }
        }
        else -> combinedRumbleLevel(combinedStrong, combinedWeak)
    }
    base = base.coerceIn(0f, 1f)
    var factor = 1f
    if (primary.attackMs > 0 && applyEnvelopeAttack) {
        if (tMs < primary.attackMs) {
            val startLevel = (primary.attackLevel / 32767f).coerceIn(0f, 1f)
            val p = tMs.toFloat() / primary.attackMs.toFloat()
            factor = startLevel + (1f - startLevel) * p
        }
    } else if (useAttackRamp) {
        val attackMs = if (durationMs > 0L) minOf(60L, maxOf(15L, durationMs / 5L)) else 50L
        if (tMs < attackMs) {
            val p = tMs.toFloat() / attackMs.toFloat()
            factor = fromFactor.coerceIn(0f, 1f) + (1f - fromFactor.coerceIn(0f, 1f)) * p
        }
    }
    if (durationMs > 0L) {
        if (primary.fadeMs > 0) {
            val fadeStart = durationMs - primary.fadeMs
            if (tMs >= fadeStart) {
                val endLevel = (primary.fadeLevel / 32767f).coerceIn(0f, 1f)
                val p = ((tMs - fadeStart).toFloat() / primary.fadeMs.toFloat()).coerceIn(0f, 1f)
                factor *= (1f - p) + p * endLevel
            }
        } else {
            val fadeMs = minOf(80L, maxOf(15L, durationMs / 3L))
            val fadeStart = durationMs - fadeMs
            if (tMs >= fadeStart) {
                val p = ((tMs - fadeStart).toFloat() / fadeMs.toFloat()).coerceIn(0f, 1f)
                factor *= (1f - p)
            }
        }
    }
    return (base * factor).coerceIn(0f, 1f)
}

private fun buildRumbleEffect(
    primary: RumbleEvent?,
    combinedStrong: Int,
    combinedWeak: Int,
    durationMs: Long,
    hasAmplitudeControl: Boolean,
    fromFactor: Float,
    useAttackRamp: Boolean
): VibrationEffect? {
    val peak = maxOf(
        rumblePrimaryScore(primary ?: RumbleEvent(0, combinedStrong, combinedWeak, 0, "start")),
        0f
    )
    if (peak <= 0.01f && combinedRumbleLevel(combinedStrong, combinedWeak) <= 0.01f) return null
    if (!hasAmplitudeControl) {
        return if (durationMs <= 0L) {
            VibrationEffect.createWaveform(longArrayOf(0, 100), 1)
        } else {
            VibrationEffect.createOneShot(durationMs.coerceIn(10, 5000), VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }
    val timings = mutableListOf(0L)
    val amplitudes = mutableListOf(0)
    val delayMs = (primary?.delayMs ?: 0).coerceIn(0, 1000).toLong()
    if (delayMs > 0L) {
        timings.add(delayMs)
        amplitudes.add(0)
    }
    if (durationMs <= 0L) {
        // Until stopped: loop one period for periodic effects, otherwise a
        // single sustain segment (an optional attack ramp plays once before it).
        val isPeriodic = primary?.effectType == 0x51 && primary.periodMs > 0
        if (isPeriodic) {
            val firstLevel = effectLevelAt(primary, 0, 0, combinedStrong, combinedWeak, fromFactor, useAttackRamp, applyEnvelopeAttack = true)
            val firstSegMs = minOf(80L, primary.periodMs.toLong())
            timings.add(firstSegMs)
            amplitudes.add(rumbleAmplitude(firstLevel))
            val loopStartIndex = timings.size
            val period = primary.periodMs.toLong()
            val step = maxOf(10L, minOf(25L, period / 12L))
            var t = 0L
            while (t < period) {
                val seg = minOf(step, period - t)
                val level = effectLevelAt(primary, t + seg / 2, 0, combinedStrong, combinedWeak, fromFactor, false, applyEnvelopeAttack = false)
                timings.add(seg)
                amplitudes.add(rumbleAmplitude(level))
                t += seg
            }
            return VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), loopStartIndex)
        }
        val attackMs = if (primary != null && primary.attackMs > 0) primary.attackMs.toLong()
        else if (useAttackRamp) 50L else 0L
        if (attackMs > 0L) {
            val step = 25L
            var t = 0L
            while (t < attackMs) {
                val seg = minOf(step, attackMs - t)
                val level = effectLevelAt(primary, t + seg / 2, 0, combinedStrong, combinedWeak, fromFactor, useAttackRamp)
                timings.add(seg)
                amplitudes.add(rumbleAmplitude(level))
                t += seg
            }
        }
        val sustainIndex = timings.size
        val sustainLevel = effectLevelAt(primary, attackMs + 200L, 0, combinedStrong, combinedWeak, fromFactor, false, applyEnvelopeAttack = false)
        timings.add(100L)
        amplitudes.add(rumbleAmplitude(sustainLevel))
        return VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), sustainIndex)
    }
    val dur = durationMs.coerceIn(10, 5000)
    val step = maxOf(20L, dur / 160L)
    var elapsed = 0L
    while (elapsed < dur) {
        val seg = minOf(step, dur - elapsed)
        val level = effectLevelAt(primary, elapsed + seg / 2, dur, combinedStrong, combinedWeak, fromFactor, useAttackRamp)
        timings.add(seg)
        amplitudes.add(rumbleAmplitude(level))
        elapsed += seg
    }
    return VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), -1)
}

private fun physicalButtonName(physical: String, lang: AppLang = AppLang.RU): String = when (physical) {
    "A" -> tr(lang, "A — кнопка снизу", "A — bottom button")
    "B" -> tr(lang, "B — кнопка справа", "B — right button")
    "X" -> tr(lang, "X — кнопка слева", "X — left button")
    "Y" -> tr(lang, "Y — кнопка сверху", "Y — top button")
    "UP" -> tr(lang, "D-Pad вверх", "D-Pad up")
    "DOWN" -> tr(lang, "D-Pad вниз", "D-Pad down")
    "LEFT" -> tr(lang, "D-Pad влево", "D-Pad left")
    "RIGHT" -> tr(lang, "D-Pad вправо", "D-Pad right")
    "LSTICK" -> tr(lang, "Левый стик", "Left stick")
    "RSTICK" -> tr(lang, "Правый стик", "Right stick")
    else -> physical
}

@Composable
private fun ButtonMappingDialog(
    layout: GamepadLayout,
    onLayoutChange: (GamepadLayout) -> Unit,
    onDismiss: () -> Unit,
    lang: AppLang = AppLang.RU
) {
    var expandedPhysical by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Настройка кнопок", "Button settings")) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    tr(lang, "Каждой кнопке на экране — своё действие в игре, своя прозрачность, размер и видимость. Размер задаётся от глобального масштаба пресета (100% = глобальный). Одно действие можно назначить нескольким кнопкам, «Нет» отключает кнопку. Скрытые кнопки в редакторе видны бледно, чтобы их можно было найти и перетащить.", "Every on-screen button gets its own game action, opacity, size and visibility. Size is relative to the preset's global scale (100% = global). One action can be assigned to several buttons; 'None' disables a button. Hidden buttons stay visible as ghosts in the editor so you can find and drag them."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                gamepadStyleElements.forEach { id ->
                    val isButton = id in gamepadPhysicalButtons
                    val target = if (isButton) layout.targetFor(id) else id
                    val hidden = layout.isHidden(id)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(physicalButtonName(id, lang), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { expandedPhysical = if (expandedPhysical == id) null else id }) {
                            Text(
                                when {
                                    hidden -> tr(lang, "скрыта", "hidden")
                                    isButton -> if (target == "NONE") tr(lang, "Нет", "None") else target
                                    else -> tr(lang, "стик", "stick")
                                }
                            )
                        }
                    }
                    if (expandedPhysical == id) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (isButton) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    gamepadButtonTargets.forEach { option ->
                                        FilterChip(
                                            selected = target == option,
                                            onClick = {
                                                onLayoutChange(layout.withButtonAssignment(id, option))
                                                expandedPhysical = null
                                            },
                                            label = { Text(if (option == "NONE") tr(lang, "Нет", "None") else option) }
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    tr(lang, "Прозрачность ${kotlin.math.round(layout.opacityFor(id) * 100)}%", "Opacity ${kotlin.math.round(layout.opacityFor(id) * 100)}%"),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = layout.opacityFor(id),
                                    onValueChange = { v -> onLayoutChange(layout.withButtonOpacity(id, v)) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.width(150.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    tr(lang, "Размер ${kotlin.math.round(layout.scaleFor(id) * 100)}%", "Size ${kotlin.math.round(layout.scaleFor(id) * 100)}%"),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = layout.scaleFor(id),
                                    onValueChange = { v -> onLayoutChange(layout.withButtonScale(id, v)) },
                                    valueRange = 0.5f..2f,
                                    steps = 29,
                                    modifier = Modifier.width(150.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = hidden,
                                    onCheckedChange = { v -> onLayoutChange(layout.withButtonHidden(id, v)) }
                                )
                                Text(tr(lang, "Скрыта в игре", "Hidden in game"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onLayoutChange(layout.resetButtonStyle(id)) }) {
                                    Text(tr(lang, "Сбросить кнопку", "Reset button"))
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = { onLayoutChange(layout.copy(buttonMap = emptyMap())) }) {
                    Text(tr(lang, "Сбросить все назначения", "Reset all assignments"))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Готово", "Done")) }
        }
    )
}

@Composable
private fun PadButton(
    label: String,
    pressed: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    enabled: Boolean = true,
    onPressedChange: (Boolean) -> Unit
) {
    Box(
        modifier = modifier
            .background(if (pressed) color else color.copy(alpha = 0.45f), CircleShape)
            .then(
                if (enabled) Modifier.pointerInput(label) {
                    detectTapGestures(
                        onPress = {
                            onPressedChange(true)
                            try {
                                tryAwaitRelease()
                            } catch (e: Exception) {
                                // gesture cancelled (second finger, slide-off): still release below
                            } finally {
                                onPressedChange(false)
                            }
                        }
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val displayFontSize = if (label.length > 2) fontSize * (2.5f / label.length) else fontSize
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = displayFontSize, maxLines = 1)
    }
}

// Absolute stick: the axis follows the finger position relative to the stick
// center (clamped to the travel radius), not accumulated drag deltas. With
// deltas, overshooting the stick and circling back lost the overshoot to
// clamping, so the stick sat at an edge unrelated to where the finger was.
@Composable
private fun AnalogStick(
    offsetX: Float,
    offsetY: Float,
    onChange: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    deadzone: Float = 0.12f,
    enabled: Boolean = true,
    controlSize: Dp = 124.dp,
    knobSize: Dp = 52.dp
) {
    val travel = (controlSize - knobSize) / 2
    val innerDot = (knobSize * 0.27f).coerceAtLeast(8.dp)
    Box(
        modifier = modifier
            .size(controlSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (enabled) Modifier.pointerInput(deadzone, travel) {
                    val travelPx = travel.toPx()
                    fun axisFromFinger(pos: Offset): Pair<Float, Float> {
                        var dx = pos.x - size.width / 2f
                        var dy = pos.y - size.height / 2f
                        val len = hypot(dx, dy)
                        if (len > travelPx && len > 0f) {
                            dx = dx / len * travelPx
                            dy = dy / len * travelPx
                        }
                        var nx = if (travelPx > 0f) dx / travelPx else 0f
                        var ny = if (travelPx > 0f) dy / travelPx else 0f
                        val mag = hypot(nx, ny).coerceIn(0f, 1f)
                        if (mag < deadzone || mag == 0f) {
                            nx = 0f; ny = 0f
                        } else {
                            val scaled = (mag - deadzone) / (1f - deadzone)
                            val k = scaled / mag
                            nx *= k; ny *= k
                        }
                        return nx.coerceIn(-1f, 1f) to ny.coerceIn(-1f, 1f)
                    }
                    detectDragGestures(
                        onDragStart = { start ->
                            val (x, y) = axisFromFinger(start)
                            onChange(x, y)
                        },
                        onDragEnd = { onRelease() },
                        onDragCancel = { onRelease() }
                    ) { change, _ ->
                        val (x, y) = axisFromFinger(change.position)
                        onChange(x, y)
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset(x = travel * offsetX, y = travel * offsetY)
                .size(knobSize)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(innerDot)
                    .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
            )
        }
    }
}

// Center of an individual button: its saved split position if set, else the
// spot its old parent cluster geometry used to put it in (dp offsets from
// the cluster center, converted to play-area fractions).
private fun buttonCenterFraction(
    layout: GamepadLayout,
    id: String,
    playWidthDp: Float,
    playHeightDp: Float,
    u: Float
): Pair<Float, Float> {
    layout.buttonPositions[id]?.let { return it }
    fun off(dxDp: Float, dyDp: Float, cx: Float, cy: Float): Pair<Float, Float> {
        val fx = if (playWidthDp > 0f) cx + dxDp * u / playWidthDp else cx
        val fy = if (playHeightDp > 0f) cy + dyDp * u / playHeightDp else cy
        return fx to fy
    }
    return when (id) {
        "LT" -> off(if (layout.contentMirrored) 36f else -36f, -59f, layout.triggersX, layout.triggersY)
        "RT" -> off(if (layout.contentMirrored) -36f else 36f, -59f, layout.triggersX, layout.triggersY)
        "LB" -> off(if (layout.contentMirrored) 36f else -36f, -7f, layout.triggersX, layout.triggersY)
        "RB" -> off(if (layout.contentMirrored) -36f else 36f, -7f, layout.triggersX, layout.triggersY)
        "BACK" -> off(if (layout.contentMirrored) 33f else -33f, 52f, layout.triggersX, layout.triggersY)
        "START" -> off(if (layout.contentMirrored) -33f else 33f, 52f, layout.triggersX, layout.triggersY)
        "Y" -> off(0f, -54f, layout.abxyX, layout.abxyY)
        "A" -> off(0f, 54f, layout.abxyX, layout.abxyY)
        "X" -> off(if (layout.contentMirrored) 54f else -54f, 0f, layout.abxyX, layout.abxyY)
        "B" -> off(if (layout.contentMirrored) -54f else 54f, 0f, layout.abxyX, layout.abxyY)
        "UP" -> off(0f, -52f, layout.dpadX, layout.dpadY)
        "DOWN" -> off(0f, 52f, layout.dpadX, layout.dpadY)
        "LEFT" -> off(-52f, 0f, layout.dpadX, layout.dpadY)
        "RIGHT" -> off(52f, 0f, layout.dpadX, layout.dpadY)
        "L3" -> layout.l3X to layout.l3Y
        "R3" -> layout.r3X to layout.r3Y
        else -> 0.5f to 0.5f
    }
}

// Positions one gamepad cluster inside the play area by its center fraction.
// In editing mode the cluster is draggable as a whole; centers stay valid
// under pointerInput restarts via rememberUpdatedState.
@Composable
private fun PlacedGamepadCluster(
    playWidth: Dp,
    playHeight: Dp,
    centerX: Float,
    centerY: Float,
    width: Dp,
    height: Dp,
    editing: Boolean,
    alphaValue: Float,
    onMove: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    val currentX by rememberUpdatedState(centerX)
    val currentY by rememberUpdatedState(centerY)
    val currentOnMove by rememberUpdatedState(onMove)
    // Keep the whole cluster on screen even on narrow play areas.
    val halfWFrac = if (playWidth.value > 0f) ((width / 2) / playWidth).coerceIn(0f, 0.5f) else 0.5f
    val halfHFrac = if (playHeight.value > 0f) ((height / 2) / playHeight).coerceIn(0f, 0.5f) else 0.5f
    val renderX = centerX.coerceIn(halfWFrac, 1f - halfWFrac)
    val renderY = centerY.coerceIn(halfHFrac, 1f - halfHFrac)
    Box(
        modifier = Modifier
            .offset(x = playWidth * renderX - width / 2, y = playHeight * renderY - height / 2)
            .size(width, height)
            .alpha(alphaValue)
            .then(
                if (editing) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                else Modifier
            )
            .then(
                if (editing) Modifier.pointerInput(playWidth, playHeight) {
                    val playWPx = playWidth.toPx().coerceAtLeast(1f)
                    val playHPx = playHeight.toPx().coerceAtLeast(1f)
                    val minX = ((width / 2) / playWidth).coerceIn(0f, 0.5f)
                    val minY = ((height / 2) / playHeight).coerceIn(0f, 0.5f)
                    detectDragGestures { _, dragAmount ->
                        val nextX = (currentX + dragAmount.x / playWPx).coerceIn(minX, 1f - minX)
                        val nextY = (currentY + dragAmount.y / playHPx).coerceIn(minY, 1f - minY)
                        currentOnMove(nextX, nextY)
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun Sparkline(values: List<Float>, color: Color) {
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
private fun SectionIcon(section: BridgeScreen, modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    when (section) {
        BridgeScreen.HOME -> Icon(Icons.Filled.Home, contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.APKS -> Icon(painterResource(R.drawable.ic_inventory), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.FILES -> Icon(painterResource(R.drawable.ic_folder), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.CONTROL -> Icon(painterResource(R.drawable.ic_gamepad), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.NOTES -> Icon(painterResource(R.drawable.ic_description), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.TERMINAL -> Icon(painterResource(R.drawable.ic_terminal), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.MONITOR -> Icon(painterResource(R.drawable.ic_monitor), contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.SETTINGS -> Icon(Icons.Filled.Settings, contentDescription = null, modifier = modifier, tint = tint)
        BridgeScreen.CREDITS -> Icon(Icons.Filled.Info, contentDescription = null, modifier = modifier, tint = tint)
    }
}

private fun sectionLabel(section: BridgeScreen, appLang: AppLang): String = when (section) {
    BridgeScreen.HOME -> tr(appLang, "Главная", "Home")
    BridgeScreen.APKS -> tr(appLang, "Управление APK (Для разработчиков)", "APK Management (For developers)")
    BridgeScreen.FILES -> tr(appLang, "Файлы", "Files")
    BridgeScreen.CONTROL -> tr(appLang, "Управление", "Control")
    BridgeScreen.NOTES -> tr(appLang, "Заметки", "Notes")
    BridgeScreen.TERMINAL -> tr(appLang, "Терминал", "Terminal")
    BridgeScreen.MONITOR -> tr(appLang, "Мониторинг", "Monitoring")
    BridgeScreen.SETTINGS -> tr(appLang, "Настройки", "Settings")
    BridgeScreen.CREDITS -> "Credits"
}

@Composable
private fun HomeStatCard(modifier: Modifier, value: String, label: String) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CreditRow(role: String, name: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(role, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun SettingsSection(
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
    langPref: String = "auto",
    onLangPref: (String) -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(tr(appLang, "Настройки", "Settings"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr(appLang, "Язык интерфейса", "Interface language"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = langPref == "auto", onClick = { onLangPref("auto") }, label = { Text("Авто") })
                FilterChip(selected = langPref == "en", onClick = { onLangPref("en") }, label = { Text("English") })
                FilterChip(selected = langPref == "ru", onClick = { onLangPref("ru") }, label = { Text("Русский") })
            }
            if (langPref == "auto") {
                Text(
                    tr(appLang, "Сейчас: по языку телефона", "Currently: phone's own language"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ThemePicker(themeMode = themeMode, onSelect = onTheme, lang = appLang)
        BackgroundSettings(hasBackground = hasBackground, onPick = onPickBackground, onClear = onClearBackground, lang = appLang)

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
private fun BackgroundSettings(hasBackground: Boolean, onPick: () -> Unit, onClear: () -> Unit, lang: AppLang = AppLang.RU) {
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
private fun ThemePicker(themeMode: ThemeMode, onSelect: (ThemeMode) -> Unit, lang: AppLang = AppLang.RU) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr(lang, "Тема оформления", "Theme"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = themeMode == ThemeMode.SYSTEM, onClick = { onSelect(ThemeMode.SYSTEM) }, label = { Text(tr(lang, "Системная", "System")) })
            FilterChip(selected = themeMode == ThemeMode.LIGHT, onClick = { onSelect(ThemeMode.LIGHT) }, label = { Text(tr(lang, "Светлая", "Light")) })
            FilterChip(selected = themeMode == ThemeMode.DARK, onClick = { onSelect(ThemeMode.DARK) }, label = { Text(tr(lang, "Тёмная", "Dark")) })
        }
    }
}
