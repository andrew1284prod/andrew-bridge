package com.andrew1284prod.andrewbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

// Background transfer queue for phone<->PC files: uploads (and batch
// downloads) run sequentially in a process-level scope, kept alive by
// TransferService's foreground notification while the queue is non-empty,
// so they continue when the user leaves the Files screen or backgrounds
// the app. State is Compose snapshot state, readable from any screen.

internal enum class TransferKind { UPLOAD, DOWNLOAD }
internal enum class TransferStatus { QUEUED, RUNNING, DONE, ERROR, CANCELLED }

internal class TransferTask(
    val kind: TransferKind,
    val name: String,
    val baseUrl: String,
    val authHash: String,
    val source: String = "",
    val remotePath: String = "",
    val localFile: File? = null,
    val sizeBytes: Long = 0
) {
    var status by mutableStateOf(TransferStatus.QUEUED)
    var progress by mutableStateOf(-1f)
    var error by mutableStateOf<String?>(null)
    @Volatile var cancelled: Boolean = false
}

internal object TransferManager {
    val tasks = mutableStateListOf<TransferTask>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var workerJob: Job? = null
    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun hasActive(): Boolean = tasks.any {
        it.status == TransferStatus.QUEUED || it.status == TransferStatus.RUNNING
    }

    fun enqueueUploads(
        context: Context,
        files: List<File>,
        names: List<String>,
        subdir: String,
        baseUrl: String,
        authHash: String
    ) {
        init(context)
        files.forEachIndexed { index, file ->
            tasks += TransferTask(
                kind = TransferKind.UPLOAD,
                name = names.getOrElse(index) { file.name },
                baseUrl = baseUrl,
                authHash = authHash,
                remotePath = subdir,
                localFile = file,
                sizeBytes = file.length()
            )
        }
        TransferService.start(context.applicationContext)
        ensureWorker()
    }

    fun enqueueDownloads(
        context: Context,
        items: List<RemoteFile>,
        source: String,
        baseUrl: String,
        authHash: String
    ) {
        init(context)
        items.filter { !it.isDir }.forEach { item ->
            tasks += TransferTask(
                kind = TransferKind.DOWNLOAD,
                name = item.name,
                baseUrl = baseUrl,
                authHash = authHash,
                source = source,
                remotePath = item.path,
                sizeBytes = item.size
            )
        }
        TransferService.start(context.applicationContext)
        ensureWorker()
    }

    fun cancelTask(task: TransferTask) {
        task.cancelled = true
        if (task.status == TransferStatus.QUEUED) task.status = TransferStatus.CANCELLED
    }

    fun cancelQueued() {
        tasks.forEach { cancelTask(it) }
    }

    fun clearFinished() {
        tasks.removeAll {
            it.status == TransferStatus.DONE || it.status == TransferStatus.ERROR ||
                it.status == TransferStatus.CANCELLED
        }
    }

    fun summaryText(context: Context): String {
        val running = tasks.firstOrNull { it.status == TransferStatus.RUNNING }
        if (running != null) {
            val pct = (running.progress * 100).toInt()
            return if (running.progress >= 0f) "${running.name} · $pct%" else running.name
        }
        val queued = tasks.count { it.status == TransferStatus.QUEUED }
        if (queued > 0) return deviceTr("В очереди: $queued", "Queued: $queued")
        return deviceTr("Нет активных передач", "No active transfers")
    }

    private fun ensureWorker() {
        synchronized(this) {
            if (workerJob?.isActive == true) return
            workerJob = scope.launch { processLoop() }
        }
    }

    private suspend fun processLoop() {
        var doneCount = 0
        var errorCount = 0
        try {
            while (true) {
                val task = tasks.firstOrNull { it.status == TransferStatus.QUEUED } ?: break
                when (runTask(task)) {
                    TransferStatus.DONE -> doneCount++
                    TransferStatus.ERROR -> errorCount++
                    else -> {}
                }
                appContext?.let { TransferService.update(it) }
            }
        } finally {
            val ctx = appContext
            if (ctx != null && (doneCount > 0 || errorCount > 0)) {
                showLocalNotification(
                    ctx,
                    deviceTr("Andrew's Bridge — передачи", "Andrew's Bridge — transfers"),
                    deviceTr(
                        "Готово: $doneCount, ошибок: $errorCount",
                        "Done: $doneCount, errors: $errorCount"
                    )
                )
            }
            if (ctx != null) TransferService.stop(ctx)
        }
    }

    private suspend fun runTask(task: TransferTask): TransferStatus {
        val ctx = appContext
        if (ctx == null || task.cancelled) {
            task.status = TransferStatus.CANCELLED
            return task.status
        }
        task.status = TransferStatus.RUNNING
        task.progress = -1f
        val client = PcClient(task.baseUrl, task.authHash)
        try {
            when (task.kind) {
                TransferKind.UPLOAD -> {
                    val file = task.localFile
                    if (file == null || !file.exists()) throw IllegalStateException("missing local file")
                    val savedAs = client.upload(file, task.name, task.remotePath) { p ->
                        if (task.cancelled) throw CancellationException("cancelled")
                        task.progress = p
                    }
                    try { file.delete() } catch (_: Exception) {}
                    if (task.cancelled) {
                        task.status = TransferStatus.CANCELLED
                    } else {
                        task.status = TransferStatus.DONE
                        task.progress = 1f
                        BridgeLog.i("Transfers", "uploaded ${task.name} as $savedAs")
                    }
                }
                TransferKind.DOWNLOAD -> {
                    val dest = File(ctx.cacheDir, "downloads/${task.name}")
                    client.download(task.source, task.remotePath, dest) { p ->
                        if (task.cancelled) throw CancellationException("cancelled")
                        task.progress = p
                    }
                    if (task.cancelled) {
                        task.status = TransferStatus.CANCELLED
                    } else if (saveToDownloads(ctx, dest, task.name)) {
                        task.status = TransferStatus.DONE
                        task.progress = 1f
                        BridgeLog.i("Transfers", "downloaded ${task.name} to phone Downloads")
                    } else {
                        task.status = TransferStatus.ERROR
                        task.error = deviceTr("не удалось сохранить в Загрузки телефона", "could not save to phone Downloads")
                        BridgeLog.w("Transfers", "downloaded ${task.name} but saveToDownloads failed")
                    }
                }
            }
        } catch (e: CancellationException) {
            task.status = TransferStatus.CANCELLED
        } catch (e: Exception) {
            if (task.cancelled) {
                task.status = TransferStatus.CANCELLED
            } else {
                task.status = TransferStatus.ERROR
                task.error = e.message ?: e.javaClass.simpleName
                BridgeLog.w("Transfers", "${task.kind} ${task.name} failed", e)
            }
        }
        return task.status
    }
}

// Foreground keep-alive + progress notification for TransferManager.
// The worker scope lives in the singleton (not tied to this service);
// the service just keeps the process alive and shows progress while the
// queue is non-empty, then stops itself via the manager's finally block.
class TransferService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 4713
        private const val CHANNEL_ID = "bridge_transfers"

        fun start(context: Context) {
            TransferManager.init(context)
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, TransferService::class.java)
                )
            } catch (e: Exception) {
                BridgeLog.w("Transfers", "startForegroundService rejected", e)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, TransferService::class.java))
            } catch (e: Exception) {
                BridgeLog.w("Transfers", "stop failed", e)
            }
        }

        fun update(context: Context) {
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                manager.notify(NOTIFICATION_ID, buildNotification(context))
            } catch (e: Exception) {
                BridgeLog.w("Transfers", "notification update failed", e)
            }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    deviceTr("Загрузки файлов", "File transfers"),
                    NotificationManager.IMPORTANCE_LOW
                )
                manager?.createNotificationChannel(channel)
            }
        }

        private fun buildNotification(context: Context): Notification {
            ensureChannel(context)
            val pending = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val running = TransferManager.tasks.firstOrNull { it.status == TransferStatus.RUNNING }
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(deviceTr("Andrew's Bridge — передачи", "Andrew's Bridge — transfers"))
                .setContentText(TransferManager.summaryText(context))
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(pending)
            if (running != null && running.progress >= 0f) {
                builder.setProgress(100, (running.progress * 100).toInt(), false)
            } else {
                builder.setProgress(0, 0, true)
            }
            return builder.build()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        TransferManager.init(applicationContext)
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(applicationContext),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, buildNotification(applicationContext))
            }
        } catch (e: Exception) {
            try {
                startForeground(NOTIFICATION_ID, buildNotification(applicationContext))
            } catch (e2: Exception) {
                BridgeLog.w("Transfers", "startForeground failed", e2)
            }
        }
        return START_STICKY
    }
}
