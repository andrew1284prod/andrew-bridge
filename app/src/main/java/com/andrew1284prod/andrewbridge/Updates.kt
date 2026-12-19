package com.andrew1284prod.andrewbridge

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

private const val GITHUB_REPO = "andrew1284prod/andrew-bridge"

data class ReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String,
    val publishedAt: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long
)

enum class UpdateKind {
    IDLE, CHECKING, SKIPPED_WIFI, UP_TO_DATE, AVAILABLE, DOWNLOADING, READY, INSTALLING, ERROR
}

data class UpdateUiState(
    val kind: UpdateKind,
    val release: ReleaseInfo? = null,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val file: File? = null,
    val error: String = ""
)

// "45-YOLO" / "v45-YOLO" -> 45. Unknown shapes -> 0.
fun buildNumberOf(raw: String): Int =
    Regex("""^v?(\d+)""").find(raw.trim())?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

fun currentAppVersionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "45-YOLO"
} catch (e: Exception) {
    "45-YOLO"
}

fun isOnMeteredNetwork(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
}

private fun httpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .build()

suspend fun fetchLatestRelease(): ReleaseInfo = withContext(Dispatchers.IO) {
    val request = Request.Builder()
        .url("https://api.github.com/repos/$GITHUB_REPO/releases/latest")
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "AndrewBridge-Android")
        .build()
    httpClient().newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
        val obj = JSONObject(response.body?.string() ?: "{}")
        val tag = obj.optString("tag_name", "")
        val assets = obj.optJSONArray("assets")
        var apkName = ""
        var apkUrl = ""
        var apkSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk")) {
                    apkName = name
                    apkUrl = asset.optString("browser_download_url", "")
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }
        if (apkUrl.isBlank()) throw IllegalStateException("APK asset not found in release $tag")
        ReleaseInfo(
            tagName = tag,
            name = obj.optString("name", tag),
            body = obj.optString("body", ""),
            publishedAt = obj.optString("published_at", ""),
            apkUrl = apkUrl,
            apkName = apkName,
            apkSize = apkSize
        )
    }
}

suspend fun downloadReleaseApk(
    context: Context,
    info: ReleaseInfo,
    onProgress: (Float, Long, Long) -> Unit
): File = withContext(Dispatchers.IO) {
    val out = File(context.cacheDir, "update-${info.tagName}.apk")
    if (out.exists()) out.delete()
    val request = Request.Builder()
        .url(info.apkUrl)
        .header("User-Agent", "AndrewBridge-Android")
        .build()
    httpClient().newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
        val body = response.body ?: throw IllegalStateException("Empty response body")
        val total = body.contentLength().coerceAtLeast(0L)
        var downloaded = 0L
        body.byteStream().use { input ->
            FileOutputStream(out).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    onProgress(if (total > 0) downloaded.toFloat() / total else -1f, downloaded, total)
                }
                output.flush()
            }
        }
    }
    out
}
