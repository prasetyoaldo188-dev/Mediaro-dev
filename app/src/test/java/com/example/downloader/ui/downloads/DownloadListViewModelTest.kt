package com.example.downloader.ui.downloads

import com.example.downloader.data.DownloadStatus
import com.example.downloader.data.DownloadTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun task(
        id: String,
        status: String = DownloadStatus.PENDING,
        downloaded: Long = 0,
        total: Long = -1
    ) = DownloadTask(
        id = id,
        url = "https://example.com/$id",
        filePath = "/tmp/$id",
        bytesDownloaded = downloaded,
        totalBytes = total,
        status = status,
        headersJson = "{}",
        error = null,
        createdAt = 1000,
        updatedAt = 1000
    )

    @Test
    fun tasks_initiallyEmpty() = runTest {
        val vm = DownloadListViewModel(flowOf(emptyList()))
        val job = launch { vm.tasks.collect {} }
        advanceUntilIdle()
        assertTrue(vm.tasks.value.isEmpty())
        job.cancel()
    }

    @Test
    fun tasks_emitsFromFlow() = runTest {
        val tasks = listOf(
            task("1", DownloadStatus.RUNNING, 100, 1000),
            task("2", DownloadStatus.DONE, 500, 500)
        )
        val vm = DownloadListViewModel(flowOf(tasks))
        val job = launch { vm.tasks.collect {} }
        advanceUntilIdle()
        assertEquals(2, vm.tasks.value.size)
        assertEquals("1", vm.tasks.value[0].id)
        assertEquals("2", vm.tasks.value[1].id)
        job.cancel()
    }

    @Test
    fun tasks_updatesWhenFlowEmits() = runTest {
        val flow = MutableStateFlow<List<DownloadTask>>(emptyList())
        val vm = DownloadListViewModel(flow)
        val job = launch { vm.tasks.collect {} }
        advanceUntilIdle()
        assertTrue(vm.tasks.value.isEmpty())

        flow.value = listOf(task("1", DownloadStatus.RUNNING, 50, 100))
        advanceUntilIdle()
        assertEquals(1, vm.tasks.value.size)
        assertEquals(50L, vm.tasks.value[0].bytesDownloaded)
        job.cancel()
    }
}
