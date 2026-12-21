package com.example.downloader.download

import com.example.downloader.data.DownloadDao
import com.example.downloader.data.DownloadStatus
import com.example.downloader.data.DownloadTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.TimeUnit

class DownloadEngine(
    private val dao: DownloadDao,
    private val downloadDir: File,
    private val httpClient: OkHttpClient = defaultClient()
) {

    suspend fun enqueue(url: String, fileName: String): String {
        val id = UUID.randomUUID().toString()
        val filePath = File(downloadDir, fileName).absolutePath
        val task = DownloadTask(
            id = id,
            url = url,
            filePath = filePath,
            bytesDownloaded = 0L,
            totalBytes = -1L,
            status = DownloadStatus.PENDING,
            headersJson = "{}",
            error = null,
            createdAt = now(),
            updatedAt = now()
        )
        dao.insert(task)
        return id
    }

    suspend fun run(taskId: String) {
        val task = dao.getById(taskId) ?: return
        if (task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.FAILED) {
            return
        }
        try {
            downloadFile(task)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dao.update(
                task.copy(
                    status = DownloadStatus.FAILED,
                    error = e.message ?: "unknown error",
                    updatedAt = now()
                )
            )
        }
    }

    suspend fun pause(taskId: String) {
        val task = dao.getById(taskId) ?: return
        dao.update(task.copy(status = DownloadStatus.PAUSED, updatedAt = now()))
    }

    suspend fun resume(taskId: String) {
        val task = dao.getById(taskId) ?: return
        dao.update(task.copy(status = DownloadStatus.PENDING, updatedAt = now()))
    }

    suspend fun cancel(taskId: String) {
        val task = dao.getById(taskId) ?: return
        File(task.filePath).delete()
        dao.update(
            task.copy(
                status = DownloadStatus.FAILED,
                error = "cancelled",
                updatedAt = now()
            )
        )
    }

    fun observeAll(): Flow<List<DownloadTask>> = dao.observeAll()

    private suspend fun downloadFile(task: DownloadTask) {
        dao.update(task.copy(status = DownloadStatus.RUNNING, updatedAt = now()))

        val file = File(task.filePath)
        file.parentFile?.mkdirs()

        val existing = if (file.exists()) file.length() else 0L

        val requestBuilder = Request.Builder().url(task.url)
        if (existing > 0) {
            requestBuilder.header("Range", "bytes=$existing-")
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }

            val startOffset = if (response.code == 206) existing else 0L
            val contentLength = response.header("Content-Length")?.toLongOrNull()
            val totalBytes = contentLength?.let { it + startOffset } ?: -1L

            val body = response.body ?: throw IOException("empty response body")

            RandomAccessFile(file, "rw").use { raf ->
                if (startOffset == 0L) raf.setLength(0)
                raf.seek(startOffset)

                body.byteStream().use { input ->
                    val buffer = ByteArray(8192)
                    var lastUpdate = now()
                    var bytesRead: Int
                    var total = startOffset

                    while (input.read(buffer).also { bytesRead = it } > 0) {
                        raf.write(buffer, 0, bytesRead)
                        total += bytesRead

                        val nowMs = now()
                        if (nowMs - lastUpdate >= 500) {
                            val latest = dao.getById(task.id)
                            if (latest?.status == DownloadStatus.PAUSED ||
                                latest?.status == DownloadStatus.FAILED
                            ) {
                                return
                            }
                            dao.update(
                                task.copy(
                                    status = DownloadStatus.RUNNING,
                                    bytesDownloaded = total,
                                    totalBytes = totalBytes,
                                    updatedAt = nowMs
                                )
                            )
                            lastUpdate = nowMs
                        }
                    }

                    if (totalBytes > 0 && total < totalBytes) {
                        dao.update(
                            task.copy(
                                status = DownloadStatus.FAILED,
                                error = "download truncated: expected $totalBytes bytes, got $total",
                                bytesDownloaded = total,
                                totalBytes = totalBytes,
                                updatedAt = now()
                            )
                        )
                        return
                    }

                    dao.update(
                        task.copy(
                            status = DownloadStatus.DONE,
                            bytesDownloaded = total,
                            totalBytes = totalBytes,
                            updatedAt = now()
                        )
                    )
                }
            }
        }
    }

    companion object {
        private fun now() = System.currentTimeMillis()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
