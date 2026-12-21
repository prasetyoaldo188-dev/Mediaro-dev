package com.example.downloader.download

import com.example.downloader.data.DownloadDao
import com.example.downloader.data.DownloadStatus
import com.example.downloader.data.DownloadTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DownloadEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var dao: FakeDownloadDao
    private lateinit var engine: DownloadEngine

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        dao = FakeDownloadDao()
        engine = DownloadEngine(dao, tempFolder.newFolder("downloads"))
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun enqueue_persistsTaskWithPendingStatus() = runTest {
        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        val task = dao.getById(id)
        assertNotNull(task)
        assertEquals(DownloadStatus.PENDING, task!!.status)
        assertEquals(0L, task.bytesDownloaded)
    }

    @Test
    fun run_successfulDownload_writesFileAndMarksDone() = runTest {
        val content = "hello world ".repeat(100)
        server.enqueue(MockResponse().setResponseCode(200).setBody(content))

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        engine.run(id)

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.DONE, task.status)
        assertEquals(content.length.toLong(), task.bytesDownloaded)

        val savedFile = File(task.filePath)
        assertTrue(savedFile.exists())
        assertEquals(content, savedFile.readText())
    }

    @Test
    fun run_resumeFromExistingFile_sendsRangeHeader() = runTest {
        val part1 = "hello "
        val part2 = "world"
        val full = part1 + part2
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setBody(part2)
                .setHeader("Content-Range", "bytes ${part1.length}-${full.length - 1}/$full")
        )

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        val task = dao.getById(id)!!
        val file = File(task.filePath)
        file.parentFile?.mkdirs()
        file.writeText(part1)

        engine.run(id)

        val recorded = server.takeRequest()
        assertEquals("bytes=${part1.length}-", recorded.getHeader("Range"))

        val finalTask = dao.getById(id)!!
        assertEquals(DownloadStatus.DONE, finalTask.status)
        assertEquals(full, file.readText())
    }

    @Test
    fun run_http500_marksFailed() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("server error"))

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        engine.run(id)

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.FAILED, task.status)
        assertNotNull(task.error)
        assertTrue(task.error!!.contains("500"))
    }

    @Test
    fun cancel_deletesFileAndMarksFailed() = runTest {
        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        val task = dao.getById(id)!!
        val file = File(task.filePath)
        file.parentFile?.mkdirs()
        file.writeText("partial content")

        engine.cancel(id)

        assertFalse(file.exists())
        val updated = dao.getById(id)!!
        assertEquals(DownloadStatus.FAILED, updated.status)
        assertEquals("cancelled", updated.error)
    }

    @Test
    fun pause_marksStatusPaused() = runTest {
        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        engine.pause(id)

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.PAUSED, task.status)
    }

    @Test
    fun run_truncatedDownload_marksFailedWithTruncatedError() = runTest {
        val largeBody = ByteArray(10_000) { 'a'.code.toByte() }
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(Buffer().write(largeBody))
                .throttleBody(100, 100, TimeUnit.MILLISECONDS)
                .setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)
        )

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        engine.run(id)

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.FAILED, task.status)
        assertNotNull(task.error)
        val errorLower = (task.error ?: "").lowercase()
        assertTrue(
            "Expected truncated or protocol error, got: ${task.error}",
            errorLower.contains("truncated") ||
                errorLower.contains("unexpected end") ||
                errorLower.contains("protocol") ||
                errorLower.contains("connection")
        )
    }

    @Test
    fun run_chunkedUnknownContentLength_marksDone() = runTest {
        val content = "chunked content ".repeat(50)
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setChunkedBody(content, 16)
        )

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        engine.run(id)

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.DONE, task.status)
        assertEquals(content.length.toLong(), task.bytesDownloaded)
    }

    @Test
    fun run_truncatedAbort_doesNotMarkDone() = runTest {
        val largeBody = ByteArray(10_000) { 'a'.code.toByte() }
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(Buffer().write(largeBody))
                .throttleBody(100, 100, TimeUnit.MILLISECONDS)
                .setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)
        )

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        engine.run(id)

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.FAILED, task.status)
        assertNotEquals(DownloadStatus.DONE, task.status)
        assertNotNull(task.error)
    }

    @Test
    fun pauseDuringDownload_abortsTransfer() = runBlocking {
        val content = "a".repeat(32 * 1024)
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(content)
                .throttleBody(4096, 300, TimeUnit.MILLISECONDS)
        )

        val id = engine.enqueue(server.url("/file").toString(), "test.bin")
        val job = launch(Dispatchers.IO) {
            engine.run(id)
        }
        delay(800)
        engine.pause(id)
        job.join()

        val task = dao.getById(id)!!
        assertEquals(DownloadStatus.PAUSED, task.status)
        assertTrue(task.bytesDownloaded < task.totalBytes)
    }

    private class FakeDownloadDao : DownloadDao {
        private val store = ConcurrentHashMap<String, DownloadTask>()
        private val _all = MutableStateFlow<List<DownloadTask>>(emptyList())

        override suspend fun insert(task: DownloadTask) {
            store[task.id] = task
            refresh()
        }

        override suspend fun update(task: DownloadTask) {
            store[task.id] = task
            refresh()
        }

        override suspend fun getById(id: String): DownloadTask? = store[id]

        override fun observeAll(): Flow<List<DownloadTask>> = _all

        override suspend fun delete(id: String) {
            store.remove(id)
            refresh()
        }

        private fun refresh() {
            _all.value = store.values.sortedByDescending { it.createdAt }
        }
    }
}
