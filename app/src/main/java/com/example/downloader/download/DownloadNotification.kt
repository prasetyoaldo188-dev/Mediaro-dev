package com.example.downloader.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.downloader.data.DownloadStatus
import com.example.downloader.data.DownloadTask
import java.io.File

object DownloadNotification {

    const val CHANNEL_ID = "downloads"
    private const val CHANNEL_NAME = "Downloads"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW
                )
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun buildProgress(context: Context, task: DownloadTask): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(File(task.filePath).name)
            .setContentText("Downloading...")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Pause",
                broadcastIntent(context, DownloadActionReceiver.ACTION_PAUSE, task.id, 1)
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Cancel",
                broadcastIntent(context, DownloadActionReceiver.ACTION_CANCEL, task.id, 2)
            )

        if (task.totalBytes > 0) {
            val percent = ((task.bytesDownloaded * 100) / task.totalBytes).toInt().coerceIn(0, 100)
            builder.setProgress(100, percent, false)
        } else {
            builder.setProgress(0, 0, true)
        }

        return builder.build()
    }

    fun buildPaused(context: Context, task: DownloadTask): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(File(task.filePath).name)
            .setContentText("Paused")
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                android.R.drawable.ic_media_play,
                "Resume",
                broadcastIntent(context, DownloadActionReceiver.ACTION_RESUME, task.id, 3)
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Cancel",
                broadcastIntent(context, DownloadActionReceiver.ACTION_CANCEL, task.id, 2)
            )
            .build()
    }

    fun buildDone(context: Context, task: DownloadTask): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(File(task.filePath).name)
            .setContentText("Download complete")
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    fun buildFailed(context: Context, task: DownloadTask): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(File(task.filePath).name)
            .setContentText("Failed: ${task.error ?: "unknown"}")
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    fun buildFor(context: Context, task: DownloadTask): Notification {
        return when (task.status) {
            DownloadStatus.PENDING, DownloadStatus.RUNNING -> buildProgress(context, task)
            DownloadStatus.PAUSED -> buildPaused(context, task)
            DownloadStatus.DONE -> buildDone(context, task)
            DownloadStatus.FAILED -> buildFailed(context, task)
            else -> buildProgress(context, task)
        }
    }

    fun notifyFinal(context: Context, task: DownloadTask, notificationId: Int) {
        NotificationManagerCompat.from(context).notify(notificationId, buildFor(context, task))
    }

    fun cancelFinal(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    internal fun buildIntentData(taskId: String, action: String): String =
        "mediaro://task/$taskId/$action"

    private fun broadcastIntent(
        context: Context,
        action: String,
        taskId: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, DownloadActionReceiver::class.java).apply {
            this.action = action
            putExtra(DownloadActionReceiver.EXTRA_TASK_ID, taskId)
            data = Uri.parse(buildIntentData(taskId, action))
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
