package com.example.downloader.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.downloader.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class DownloadActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val action = intent.action ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.get(context)
                val dao = db.downloadDao()
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return@launch
                val engine = DownloadEngine(dao, dir)
                val wm = WorkManager.getInstance(context)
                val finalId = taskId.hashCode() + 1_000_000

                when (action) {
                    ACTION_PAUSE -> {
                        engine.pause(taskId)
                        wm.cancelAllWorkByTag(tagFor(taskId))
                        dao.getById(taskId)?.let { task ->
                            DownloadNotification.notifyFinal(context, task, finalId)
                        }
                    }
                    ACTION_RESUME -> {
                        engine.resume(taskId)
                        DownloadNotification.cancelFinal(context, finalId)
                        wm.enqueueUniqueWork(
                            tagFor(taskId),
                            ExistingWorkPolicy.KEEP,
                            buildWorkRequest(taskId)
                        )
                    }
                    ACTION_CANCEL -> {
                        engine.cancel(taskId)
                        wm.cancelAllWorkByTag(tagFor(taskId))
                        dao.getById(taskId)?.let { task ->
                            DownloadNotification.notifyFinal(context, task, finalId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.example.downloader.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.downloader.ACTION_RESUME"
        const val ACTION_CANCEL = "com.example.downloader.ACTION_CANCEL"
        const val EXTRA_TASK_ID = "taskId"

        fun tagFor(taskId: String): String = "download:$taskId"

        fun buildWorkRequest(taskId: String) =
            OneTimeWorkRequestBuilder<DownloadWorker>()
                .setInputData(workDataOf("taskId" to taskId))
                .addTag(tagFor(taskId))
                .build()
    }
}
