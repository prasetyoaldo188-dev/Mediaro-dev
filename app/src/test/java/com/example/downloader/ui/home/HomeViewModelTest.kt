package com.example.downloader.ui.home

import com.example.downloader.domain.Platform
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
        val vm = HomeViewModel(emptyRegistry())
        vm.onUrlChange("")
        assertEquals(HomeUiState.Idle, vm.state.value)
    }

    @Test
    fun onUrlChange_validTiktok_isUrlEnteredWithPlatform() {
        val vm = HomeViewModel(emptyRegistry())
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        val state = vm.state.value
        assertTrue(state is HomeUiState.UrlEntered)
        assertEquals(Platform.TIKTOK, (state as HomeUiState.UrlEntered).platform)
    }

    @Test
    fun onUrlChange_invalidUrl_isInvalidUrl() {
        val vm = HomeViewModel(emptyRegistry())
        vm.onUrlChange("not a url")
        assertTrue(vm.state.value is HomeUiState.InvalidUrl)
    }

    @Test
    fun onDownloadClick_noProvider_isError() = runTest {
        val vm = HomeViewModel(emptyRegistry())
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        vm.onDownloadClick()
        advanceUntilIdle()
        assertTrue(vm.state.value is HomeUiState.Error)
    }

    @Test
    fun onDownloadClick_providerSuccess_isSuccess() = runTest {
        val provider = FakeProvider(
            id = "tiktok_v1",
            platform = Platform.TIKTOK,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Success(
                title = "Test Video",
                thumbnailUrl = null,
                items = listOf(
                    MediaItem("https://x/v.mp4", MediaType.VIDEO, "hd", "video/mp4")
                )
            )
        )
        val vm = HomeViewModel(registryWith(provider))
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        vm.onDownloadClick()
        advanceUntilIdle()
        val state = vm.state.value
        assertTrue(state is HomeUiState.Success)
        assertEquals("Test Video", (state as HomeUiState.Success).title)
        assertEquals(1, state.itemCount)
    }

    @Test
    fun onDownloadClick_providerFailure_isError() = runTest {
        val provider = FakeProvider(
            id = "tiktok_v1",
            platform = Platform.TIKTOK,
            isAutoFallbackAllowed = false,
            response = MediaResponse.Failure("not implemented")
        )
        val vm = HomeViewModel(registryWith(provider))
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        vm.onDownloadClick()
        advanceUntilIdle()
        val state = vm.state.value
        assertTrue(state is HomeUiState.Error)
        assertEquals("not implemented", (state as HomeUiState.Error).reason)
    }
}
