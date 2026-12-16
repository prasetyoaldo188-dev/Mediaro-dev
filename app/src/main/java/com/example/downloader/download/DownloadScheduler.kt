package com.example.downloader.download

interface DownloadScheduler {
    suspend fun schedule(url: String, fileName: String): String
}
