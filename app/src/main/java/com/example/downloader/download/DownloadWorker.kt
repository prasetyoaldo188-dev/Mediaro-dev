package com.example.downloader.download

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.example.downloader.data.AppDatabase
import com.example.downloader.data.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch

class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString("taskId") ?: return Result.failure()
        val ctx = applicationContext
        DownloadNotification.ensureChannel(ctx)

        val db = AppDatabase.get(ctx)
        val dao = db.downloadDao()
        val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return Result.failure()
        val engine = DownloadEngine(dao, dir)

        val initialTask = dao.getById(taskId) ?: return Result.failure()
        setForeground(createForegroundInfo(taskId, DownloadNotification.buildProgress(ctx, initialTask)))

        val foregroundId = taskId.hashCode()
        val finalId = taskId.hashCode() + 1_000_000

        val scope = CoroutineScope(coroutineContext)
        val observeJob = scope.launch {
            dao.observeAll().collect { tasks ->
                val updated = tasks.find { it.id == taskId } ?: return@collect
                if (updated.status == DownloadStatus.RUNNING || updated.status == DownloadStatus.PENDING) {
                    NotificationManagerCompat.from(ctx).notify(
                        foregroundId,
                        DownloadNotification.buildProgress(ctx, updated)
                    )
                }
            }
        }

        try {
            engine.run(taskId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // engine.run sudah menangani error dan update status
        } finally {
            observeJob.cancelAndJoin()
            dao.getById(taskId)?.let { finalTask ->
                if (finalTask.status == DownloadStatus.PAUSED ||
                    finalTask.status == DownloadStatus.DONE ||
                    finalTask.status == DownloadStatus.FAILED
                ) {
                    DownloadNotification.notifyFinal(ctx, finalTask, finalId)
                }
            }
        }

        return Result.success()
    }

    private fun createForegroundInfo(taskId: String, notification: Notification): ForegroundInfo {
        val id = taskId.hashCode()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }
}
