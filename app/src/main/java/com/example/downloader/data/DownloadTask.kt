package com.example.downloader.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object DownloadStatus {
    const val PENDING = "PENDING"
    const val RUNNING = "RUNNING"
    const val PAUSED = "PAUSED"
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}

@Entity(tableName = "download_task")
data class DownloadTask(
    @PrimaryKey val id: String,
    val url: String,
    val filePath: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: String,
    val headersJson: String,
    val error: String?,
    val createdAt: Long,
    val updatedAt: Long
)
