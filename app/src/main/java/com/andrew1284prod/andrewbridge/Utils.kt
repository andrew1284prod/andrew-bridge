package com.andrew1284prod.andrewbridge

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun tr(lang: AppLang, ru: String, en: String): String = if (lang == AppLang.EN) en else ru

// For top-level helpers without a composition scope: device locale only.
internal fun deviceTr(ru: String, en: String): String =
    tr(resolveAppLang("auto", Locale.getDefault().language), ru, en)

internal fun presetDisplayName(layout: GamepadLayout, lang: AppLang): String = when (layout.id) {
    "standard" -> tr(lang, "Стандарт", "Standard")
    "big" -> tr(lang, "Большой", "Big")
    "compact" -> tr(lang, "Компакт", "Compact")
    "mirror" -> tr(lang, "Зеркальный", "Mirrored")
    else -> layout.name
}

internal fun formatSize(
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

internal fun formatDurationUs(us: Long): String {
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

internal fun formatUptime(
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

internal fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(epochSeconds * 1000L))
}

internal fun normalizeBaseUrl(raw: String): String {
    val trimmed = raw.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
    return if (trimmed.isBlank()) "" else "http://$trimmed"
}

internal fun hasPostNotificationsPermission(context: Context): Boolean {
    return Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

internal fun isListenerGranted(context: Context): Boolean {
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
        if (!hasPostNotificationsPermission(context)) {
            BridgeLog.w("Notify", "showLocalNotification skipped: POST_NOTIFICATIONS not granted")
            return
        }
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
        BridgeLog.d("Notify", "showLocalNotification posted title=${title.take(60)}")
    } catch (e: Exception) {
        BridgeLog.w("Notify", "showLocalNotification failed", e)
    }
}

internal fun mimeFor(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

internal fun openInstaller(context: Context, file: File) {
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

internal fun installedVersionCode(context: Context, packageName: String): Long? {
    if (packageName.isBlank()) return null
    return try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(packageName, 0).longVersionCode
    } catch (e: Exception) {
        null
    }
}

internal fun uninstallPackage(context: Context, packageName: String) {
    if (packageName.isBlank()) return
    try {
        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))
    } catch (e: Exception) {
        Toast.makeText(context, deviceTr("Не удалось открыть удаление: ${e.message}", "Could not open uninstaller: ${e.message}"), Toast.LENGTH_LONG).show()
    }
}

internal fun saveToDownloads(context: Context, file: File, displayName: String): Boolean {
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

internal fun loadSampledBitmap(file: File, maxDimension: Int = 1080): Bitmap? {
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

internal fun decodeSampledBytes(bytes: ByteArray, maxDimension: Int = 1080): Bitmap? {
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

internal fun navigationDepth(key: String): Int {
    if (key == "root") return 0
    val path = key.substringAfter(":", "")
    return if (path.isEmpty()) 1 else 1 + path.count { it == '/' } + 1
}

internal fun formatDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

internal fun saveBytesToGallery(context: Context, bytes: ByteArray, displayName: String, mimeType: String): Boolean {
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

internal fun saveFileToGallery(context: Context, file: File, displayName: String, mimeType: String): Boolean {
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

internal fun openFileIntent(context: Context, file: File, mimeType: String) {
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

// Per-connection autoconnect (build 45+): the toggle lives on the Home
// screen for the currently connected PC, keyed by its nickname (or address
// when the server reports no nickname).
internal fun pcAutoconnectKey(nick: String, baseUrl: String): String {
    val id = nick.trim().ifBlank { baseUrl.removePrefix("http://").removePrefix("https://").substringBefore("/") }
    return "autoconnect_pc_" + id.lowercase()
}

internal fun isPcAutoconnectEnabled(prefs: SharedPreferences, nick: String, baseUrl: String): Boolean =
    prefs.getBoolean(pcAutoconnectKey(nick, baseUrl), false)

internal fun setPcAutoconnectEnabled(prefs: SharedPreferences, nick: String, baseUrl: String, value: Boolean) {
    prefs.edit().putBoolean(pcAutoconnectKey(nick, baseUrl), value).apply()
}

internal fun shareCacheFile(context: Context, file: File, mimeType: String) {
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

const val CLIPBOARD_ASK_CHANNEL_ID = "clipboard_ask"
const val CLIPBOARD_ASK_NOTIFICATION_ID = 4720
const val ACTION_CLIPBOARD_APPLY = "com.andrew1284prod.andrewbridge.CLIPBOARD_APPLY"
const val ACTION_CLIPBOARD_DISMISS = "com.andrew1284prod.andrewbridge.CLIPBOARD_DISMISS"
const val EXTRA_CLIPBOARD_TEXT = "clipboard_text"

fun showClipboardAskNotification(context: Context, text: String) {
    try {
        if (!hasPostNotificationsPermission(context)) {
            BridgeLog.w("Clipboard", "ask notification skipped: no POST_NOTIFICATIONS permission")
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CLIPBOARD_ASK_CHANNEL_ID,
                deviceTr("Буфер обмена (подтверждение)", "Clipboard (confirmation)"),
                NotificationManager.IMPORTANCE_LOW
            )
            channel.setSound(null, null)
            channel.enableVibration(false)
            manager.createNotificationChannel(channel)
        }

        val preview = text.take(100)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_screen", "clipboard")
        }
        val openPending = PendingIntent.getActivity(
            context, 4721, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val applyIntent = Intent(context, ClipboardActionReceiver::class.java).apply {
            action = ACTION_CLIPBOARD_APPLY
            putExtra(EXTRA_CLIPBOARD_TEXT, text)
        }
        val applyPending = PendingIntent.getBroadcast(
            context, 4722, applyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, ClipboardActionReceiver::class.java).apply {
            action = ACTION_CLIPBOARD_DISMISS
        }
        val dismissPending = PendingIntent.getBroadcast(
            context, 4723, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CLIPBOARD_ASK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(deviceTr("Буфер ПК обновился", "PC clipboard updated"))
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setSilent(true)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, deviceTr("Применить", "Apply"), applyPending)
            .addAction(0, deviceTr("Пропустить", "Skip"), dismissPending)
            .build()
        manager.notify(CLIPBOARD_ASK_NOTIFICATION_ID, notification)
    } catch (e: Exception) {
        BridgeLog.w("Clipboard", "showClipboardAskNotification failed", e)
    }
}
