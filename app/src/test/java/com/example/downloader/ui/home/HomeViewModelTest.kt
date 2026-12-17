package com.example.downloader.ui.home

import com.example.downloader.domain.Platform
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.MediaItem
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.MediaType
import com.example.downloader.provider.Provider
import com.example.downloader.provider.ProviderRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private class FakeScheduler : DownloadScheduler {
        val scheduledUrls = mutableListOf<String>()
        val scheduledFileNames = mutableListOf<String>()
        override suspend fun schedule(url: String, fileName: String): String {
            scheduledUrls.add(url)
            scheduledFileNames.add(fileName)
            return "task-${scheduledUrls.size}"
        }
    }

    private class FakeProvider(
        override val id: String,
        override val platform: Platform,
        override val isAutoFallbackAllowed: Boolean,
        private val response: MediaResponse
    ) : Provider {
        override suspend fun scrape(url: String): MediaResponse = response
    }

    private fun emptyRegistry() = ProviderRegistry(emptyList())

    private fun registryWith(provider: Provider) = ProviderRegistry(listOf(provider))

    @Test
    fun onUrlChange_empty_staysIdle() {
        val vm = HomeViewModel(emptyRegistry(), FakeScheduler())
        vm.onUrlChange("")
        assertEquals(HomeUiState.Idle, vm.state.value)
    }

    @Test
    fun onUrlChange_validTiktok_isUrlEnteredWithPlatform() {
        val vm = HomeViewModel(emptyRegistry(), FakeScheduler())
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        val state = vm.state.value
        assertTrue(state is HomeUiState.UrlEntered)
        assertEquals(Platform.TIKTOK, (state as HomeUiState.UrlEntered).platform)
    }

    @Test
    fun onUrlChange_invalidUrl_isInvalidUrl() {
        val vm = HomeViewModel(emptyRegistry(), FakeScheduler())
        vm.onUrlChange("not a url")
        assertTrue(vm.state.value is HomeUiState.InvalidUrl)
    }

    @Test
    fun onDownloadClick_noProvider_isError() = runTest {
        val scheduler = FakeScheduler()
        val vm = HomeViewModel(emptyRegistry(), scheduler)
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        vm.onDownloadClick()
        advanceUntilIdle()
        assertTrue(vm.state.value is HomeUiState.Error)
        assertEquals(0, scheduler.scheduledUrls.size)
    }

    @Test
    fun onDownloadClick_providerSuccess_isSuccessAndSchedulesAllItems() = runTest {
        val scheduler = FakeScheduler()
        val provider = FakeProvider(
            id = "tiktok_v1",
            platform = Platform.TIKTOK,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Success(
                title = "Test Video",
                thumbnailUrl = null,
                items = listOf(
                    MediaItem("https://x/v.mp4", MediaType.VIDEO, "hd", "video/mp4"),
                    MediaItem("https://x/a.mp3", MediaType.AUDIO, "128kbps", "audio/mpeg")
                )
            )
        )
        val vm = HomeViewModel(registryWith(provider), scheduler)
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        vm.onDownloadClick()
        advanceUntilIdle()
        val state = vm.state.value
        assertTrue(state is HomeUiState.Success)
        assertEquals("Test Video", (state as HomeUiState.Success).title)
        assertEquals(2, state.itemCount)
        assertEquals(2, scheduler.scheduledUrls.size)
        assertEquals("https://x/v.mp4", scheduler.scheduledUrls[0])
        assertEquals("https://x/a.mp3", scheduler.scheduledUrls[1])
    }

    @Test
    fun onDownloadClick_providerFailure_isErrorAndDoesNotSchedule() = runTest {
        val scheduler = FakeScheduler()
        val provider = FakeProvider(
            id = "tiktok_v1",
            platform = Platform.TIKTOK,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Failure("not implemented")
        )
        val vm = HomeViewModel(registryWith(provider), scheduler)
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        vm.onDownloadClick()
        advanceUntilIdle()
        val state = vm.state.value
        assertTrue(state is HomeUiState.Error)
        assertEquals("not implemented", (state as HomeUiState.Error).reason)
        assertEquals(0, scheduler.scheduledUrls.size)
    }

    @Test
    fun onPlatformSelect_setsSelectedPlatform() = runTest {
        val vm = HomeViewModel(emptyRegistry(), FakeScheduler())
        vm.onPlatformSelect(Platform.REDDIT)
        assertEquals(Platform.REDDIT, vm.selectedPlatform.value)
    }

    @Test
    fun onDownloadClick_usesSelectedPlatformWhenSet() = runTest {
        val scheduler = FakeScheduler()
        val provider = FakeProvider(
            id = "reddit_v1",
            platform = Platform.REDDIT,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Success(
                title = "Reddit Post",
                thumbnailUrl = null,
                items = listOf(
                    MediaItem("https://x/img.jpg", MediaType.IMAGE, "hd", "image/jpeg")
                )
            )
        )
        val vm = HomeViewModel(registryWith(provider), scheduler)
        vm.onPlatformSelect(Platform.REDDIT)
        vm.onUrlChange("https://www.reddit.com/r/test/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()
        val state = vm.state.value
        assertTrue(state is HomeUiState.Success)
        assertEquals("Reddit Post", (state as HomeUiState.Success).title)
        assertEquals(1, scheduler.scheduledUrls.size)
    }
}
