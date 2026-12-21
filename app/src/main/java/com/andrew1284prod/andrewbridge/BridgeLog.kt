package com.andrew1284prod.andrewbridge

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

internal object BridgeLog {
    private const val TAG = "AndrewsBridge"
    private const val PREFS = "bridge_prefs"
    private const val KEY_ENABLED = "debug_logging_enabled"
    private const val DIR_NAME = "andrew's bridge"

    @Volatile
    private var enabled: Boolean = false

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var installedCrashHandler: Boolean = false

    private val queue = LinkedBlockingQueue<String>(4096)
    @Volatile
    private var writerStarted: Boolean = false

    private val tsFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    }
    private val dayFmt: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        enabled = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
        startWriter()
        installCrashHandler()
        i("BridgeLog", "init: loggingEnabled=$enabled pkg=${app.packageName} sdk=${Build.VERSION.SDK_INT}")
    }

    fun isEnabled(): Boolean = enabled

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, value).apply()
        // Always record the toggle itself.
        logInternal("I", "BridgeLog", "debug logging ${if (value) "ENABLED" else "DISABLED"}", null, force = true)
    }

    fun d(tag: String, msg: String, tr: Throwable? = null) = logInternal("D", tag, msg, tr, force = false)
    fun i(tag: String, msg: String, tr: Throwable? = null) = logInternal("I", tag, msg, tr, force = false)
    fun w(tag: String, msg: String, tr: Throwable? = null) = logInternal("W", tag, msg, tr, force = false)
    fun e(tag: String, msg: String, tr: Throwable? = null) = logInternal("E", tag, msg, tr, force = false)

    /** Always written, even when debug logging is off (used for crashes/toggles). */
    fun force(tag: String, msg: String, tr: Throwable? = null) = logInternal("F", tag, msg, tr, force = true)

    private fun logInternal(level: String, tag: String, msg: String, tr: Throwable?, force: Boolean) {
        val text = buildString {
            append(tsFmt.get()!!.format(Date()))
            append(' ')
            append(level)
            append('/')
            append(tag)
            append(": ")
            append(msg)
            if (tr != null) {
                append('\n')
                append(tr.stackTraceToString())
            }
        }

        // Logcat: debug lines only when enabled, warnings/errors/crashes always.
        val shouldLogcat = force || enabled || level == "W" || level == "E" || level == "F"
        if (shouldLogcat) {
            when (level) {
                "D" -> if (tr != null) Log.d(TAG, "[$tag] $msg", tr) else Log.d(TAG, "[$tag] $msg")
                "I" -> if (tr != null) Log.i(TAG, "[$tag] $msg", tr) else Log.i(TAG, "[$tag] $msg")
                "W" -> if (tr != null) Log.w(TAG, "[$tag] $msg", tr) else Log.w(TAG, "[$tag] $msg")
                else -> if (tr != null) Log.e(TAG, "[$tag] $msg", tr) else Log.e(TAG, "[$tag] $msg")
            }
        }

        if (!force && !enabled) return
        if (!writerStarted) startWriter()
        // Drop oldest when overloaded rather than blocking the UI thread.
        if (!queue.offer(text)) {
            queue.poll()
            queue.offer(text)
        }
    }

    private fun startWriter() {
        if (writerStarted) return
        synchronized(this) {
            if (writerStarted) return
            writerStarted = true
            thread(name = "bridge-log-writer", isDaemon = true) {
                while (true) {
                    try {
                        val first = queue.poll(2, TimeUnit.SECONDS) ?: continue
                        val batch = ArrayList<String>(32)
                        batch.add(first)
                        queue.drainTo(batch, 63)
                        val ctx = appContext ?: continue
                        appendBatch(ctx, batch)
                    } catch (_: InterruptedException) {
                        return@thread
                    } catch (t: Throwable) {
                        try { Log.e(TAG, "[BridgeLog] writer failed", t) } catch (_: Throwable) {}
                    }
                }
            }
        }
    }

    private fun appendBatch(context: Context, lines: List<String>) {
        val day = dayFmt.get()!!.format(Date())
        val fileName = "$day.log"
        val body = buildString {
            for (line in lines) {
                append(line)
                append('\n')
            }
        }
        // Prefer direct file in public Downloads/andrew's bridge/ (exact path user asked for).
        try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DIR_NAME)
            if (!dir.exists()) dir.mkdirs()
            File(dir, fileName).appendText(body)
            return
        } catch (_: Throwable) {
            // Fall through to MediaStore / app-private fallback.
        }

        try {
            appendToDownloadsMediaStore(context, fileName, body)
        } catch (t: Throwable) {
            // Last resort: app-private external files (always writable).
            try {
                val dir = File(context.getExternalFilesDir(null), "logs")
                dir.mkdirs()
                File(dir, fileName).appendText(body)
            } catch (_: Throwable) {
                try { Log.e(TAG, "[BridgeLog] failed to write log", t) } catch (_: Throwable) {}
            }
        }
    }

    @Volatile
    private var cachedUriDay: String? = null
    @Volatile
    private var cachedUri: android.net.Uri? = null

    private fun appendToDownloadsMediaStore(context: Context, fileName: String, body: String) {
        val resolver = context.contentResolver
        val relative = Environment.DIRECTORY_DOWNLOADS + "/$DIR_NAME/"
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        val cached = if (cachedUriDay == fileName) cachedUri else null
        val uri = cached ?: run {
            // Find existing file (match both slash/no-slash relative path variants).
            val existingId = resolver.query(
                collection,
                arrayOf(MediaStore.Downloads._ID),
                "${MediaStore.Downloads.DISPLAY_NAME}=? AND (${MediaStore.Downloads.RELATIVE_PATH}=? OR ${MediaStore.Downloads.RELATIVE_PATH}=?)",
                arrayOf(fileName, relative, relative.trimEnd('/')),
                "${MediaStore.Downloads.DATE_ADDED} ASC"
            )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }

            val found = if (existingId != null) {
                android.content.ContentUris.withAppendedId(collection, existingId)
            } else {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, relative)
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.insert(collection, values)
            } ?: throw IllegalStateException("MediaStore insert returned null")

            cachedUriDay = fileName
            cachedUri = found
            found
        }

        resolver.openOutputStream(uri, "wa")?.use { os ->
            os.write(body.toByteArray(Charsets.UTF_8))
            os.flush()
        } ?: throw IllegalStateException("MediaStore openOutputStream returned null")
    }

    private fun installCrashHandler() {
        if (installedCrashHandler) return
        synchronized(this) {
            if (installedCrashHandler) return
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    force("Crash", "Uncaught exception on thread ${thread.name}", throwable)
                    // Give the writer a moment to flush.
                    Thread.sleep(350)
                } catch (_: Throwable) {
                } finally {
                    previous?.uncaughtException(thread, throwable)
                }
            }
            installedCrashHandler = true
        }
    }
}
