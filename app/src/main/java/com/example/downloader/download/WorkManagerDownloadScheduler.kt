package com.example.downloader.download

import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager

class WorkManagerDownloadScheduler(
    private val engine: DownloadEngine,
    private val workManager: WorkManager
) : DownloadScheduler {

    override suspend fun schedule(url: String, fileName: String): String {
        val taskId = engine.enqueue(url, fileName)
        val request = DownloadActionReceiver.buildWorkRequest(taskId)
        workManager.enqueueUniqueWork(
            DownloadActionReceiver.tagFor(taskId),
            ExistingWorkPolicy.KEEP,
            request
        )
        return taskId
    }
}
