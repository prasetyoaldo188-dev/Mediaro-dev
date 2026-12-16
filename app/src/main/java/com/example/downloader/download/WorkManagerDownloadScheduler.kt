package com.example.downloader.download

import androidx.work.WorkManager

class WorkManagerDownloadScheduler(
    private val engine: DownloadEngine,
    private val workManager: WorkManager
) : DownloadScheduler {

    override suspend fun schedule(url: String, fileName: String): String {
        val taskId = engine.enqueue(url, fileName)
        val request = DownloadActionReceiver.buildWorkRequest(taskId)
        workManager.enqueue(request)
        return taskId
    }
}
