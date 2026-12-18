package com.example.downloader.ui.platform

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
class PlatformViewModelTest {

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
        override suspend fun schedule(url: String, fileName: String): String {
            scheduledUrls.add(url)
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

    private fun registryWith(provider: Provider) = ProviderRegistry(listOf(provider))

    @Test
    fun onUrlChange_empty_staysIdle() {
        val vm = PlatformViewModel(Platform.REDDIT, ProviderRegistry(emptyList()), FakeScheduler())
        vm.onUrlChange("")
        assertEquals(PlatformUiState.Idle, vm.state.value)
    }

    @Test
    fun onUrlChange_validUrl_isUrlEntered() {
        val vm = PlatformViewModel(Platform.REDDIT, ProviderRegistry(emptyList()), FakeScheduler())
        vm.onUrlChange("https://www.reddit.com/r/test/comments/abc")
        assertTrue(vm.state.value is PlatformUiState.UrlEntered)
    }

    @Test
    fun onUrlChange_invalidUrl_isInvalidUrl() {
        val vm = PlatformViewModel(Platform.REDDIT, ProviderRegistry(emptyList()), FakeScheduler())
        vm.onUrlChange("not a url")
        assertTrue(vm.state.value is PlatformUiState.InvalidUrl)
    }

    @Test
    fun onDownloadClick_noProvider_isError() = runTest {
        val vm = PlatformViewModel(Platform.REDDIT, ProviderRegistry(emptyList()), FakeScheduler())
        vm.onUrlChange("https://www.reddit.com/r/test/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()
        assertTrue(vm.state.value is PlatformUiState.Error)
    }

    @Test
    fun onDownloadClick_providerSuccess_isSuccessAndSchedules() = runTest {
        val scheduler = FakeScheduler()
        val provider = FakeProvider(
            id = "reddit_v1",
            platform = Platform.REDDIT,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Success(
                title = "Test Post",
                thumbnailUrl = null,
                items = listOf(
                    MediaItem("https://x/img.jpg", MediaType.IMAGE, "hd", "image/jpeg"),
                    MediaItem("https://x/img2.jpg", MediaType.IMAGE, "hd", "image/jpeg")
                )
            )
        )
        val vm = PlatformViewModel(Platform.REDDIT, registryWith(provider), scheduler)
        vm.onUrlChange("https://www.reddit.com/r/test/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()
        val state = vm.state.value
        assertTrue(state is PlatformUiState.Success)
        assertEquals("Test Post", (state as PlatformUiState.Success).title)
        assertEquals(2, state.itemCount)
        assertEquals(2, scheduler.scheduledUrls.size)
    }

    @Test
    fun onDownloadClick_providerFailure_isError() = runTest {
        val scheduler = FakeScheduler()
        val provider = FakeProvider(
            id = "reddit_v1",
            platform = Platform.REDDIT,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Failure("not implemented")
        )
        val vm = PlatformViewModel(Platform.REDDIT, registryWith(provider), scheduler)
        vm.onUrlChange("https://www.reddit.com/r/test/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()
        assertTrue(vm.state.value is PlatformUiState.Error)
        assertEquals(0, scheduler.scheduledUrls.size)
    }
}
