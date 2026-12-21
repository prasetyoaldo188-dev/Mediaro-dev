package com.example.downloader.ui.home

import com.example.downloader.data.DownloadDao
import com.example.downloader.data.DownloadTask
import com.example.downloader.domain.Platform
import com.example.downloader.domain.UrlValidationResult
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.MediaItem
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.MediaType
import com.example.downloader.provider.Provider
import com.example.downloader.provider.ProviderRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    private class FakeDownloadDao : DownloadDao {
        private val flow = MutableStateFlow<List<DownloadTask>>(emptyList())
        override suspend fun insert(task: DownloadTask) = Unit
        override suspend fun update(task: DownloadTask) = Unit
        override suspend fun getById(id: String): DownloadTask? = null
        override fun observeAll(): Flow<List<DownloadTask>> = flow
        override suspend fun delete(id: String) = Unit
    }

    private class FakeScheduler : DownloadScheduler {
        val scheduledUrls = mutableListOf<String>()
        val scheduledNames = mutableListOf<String>()
        override suspend fun schedule(url: String, fileName: String): String {
            scheduledUrls.add(url)
            scheduledNames.add(fileName)
            return "id-${scheduledUrls.size}"
        }
    }

    private class FakeProvider(
        override val id: String = "fake",
        override val platform: Platform = Platform.REDDIT,
        override val isAutoFallbackAllowed: Boolean = false,
        private val response: MediaResponse
    ) : Provider {
        override suspend fun scrape(url: String): MediaResponse = response
    }

    private fun mediaItem(url: String) = MediaItem(
        url = url,
        type = MediaType.VIDEO,
        quality = "hd",
        mimeType = "video/mp4"
    )

    private fun viewModel(
        registry: ProviderRegistry = ProviderRegistry(emptyList()),
        scheduler: DownloadScheduler = FakeScheduler()
    ) = HomeViewModel(registry, scheduler, FakeDownloadDao())

    @Test
    fun initialState_allNull() = runTest {
        val vm = viewModel()
        assertNull(vm.selectedPlatform.value)
        assertNull(vm.validation.value)
        assertNull(vm.detectedPlatform.value)
        assertEquals("", vm.url.value)
        assertEquals(ScrapeState.Idle, vm.scrapeState.value)
    }

    @Test
    fun onPlatformSelect_setsSelected() = runTest {
        val vm = viewModel()
        vm.onPlatformSelect(Platform.REDDIT)
        assertEquals(Platform.REDDIT, vm.selectedPlatform.value)
    }

    @Test
    fun clearPlatform_setsNull() = runTest {
        val vm = viewModel()
        vm.onPlatformSelect(Platform.REDDIT)
        vm.clearPlatform()
        assertNull(vm.selectedPlatform.value)
    }

    @Test
    fun onUrlChange_valid_detectsPlatform() = runTest {
        val vm = viewModel()
        val url = "https://www.reddit.com/r/x/comments/abc"
        vm.onUrlChange(url)
        assertTrue(vm.validation.value is UrlValidationResult.Valid)
        assertEquals(Platform.REDDIT, vm.detectedPlatform.value)
        assertEquals(url, vm.url.value)
    }

    @Test
    fun onUrlChange_invalid_setsInvalid() = runTest {
        val vm = viewModel()
        vm.onUrlChange("not a url")
        assertTrue(vm.validation.value is UrlValidationResult.Invalid)
        assertNull(vm.detectedPlatform.value)
    }

    @Test
    fun onDownloadClick_noProvider_isError() = runTest {
        val vm = viewModel()
        vm.onUrlChange("https://www.reddit.com/r/x/comments/abc")
        vm.onDownloadClick()
        val state = vm.scrapeState.value
        assertTrue(state is ScrapeState.Error)
        assertEquals("platform belum tersedia", (state as ScrapeState.Error).reason)
    }

    @Test
    fun onDownloadClick_providerSuccess_schedulesAndSuccess() = runTest {
        val scheduler = FakeScheduler()
        val provider = FakeProvider(
            response = MediaResponse.Success(
                title = "Reddit post",
                thumbnailUrl = null,
                items = listOf(
                    mediaItem("https://cdn.example.com/a.mp4"),
                    mediaItem("https://cdn.example.com/b.mp4")
                )
            )
        )
        val vm = viewModel(
            registry = ProviderRegistry(listOf(provider)),
            scheduler = scheduler
        )
        vm.onUrlChange("https://www.reddit.com/r/x/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()

        assertEquals(ScrapeState.Success("Reddit post", 2), vm.scrapeState.value)
        assertEquals(
            listOf("https://cdn.example.com/a.mp4", "https://cdn.example.com/b.mp4"),
            scheduler.scheduledUrls
        )
        assertEquals(2, scheduler.scheduledNames.size)
        assertTrue(scheduler.scheduledNames[0].startsWith("download_"))
    }

    @Test
    fun onDownloadClick_providerFailure_isError() = runTest {
        val provider = FakeProvider(response = MediaResponse.Failure("boom"))
        val vm = viewModel(registry = ProviderRegistry(listOf(provider)))
        vm.onUrlChange("https://www.reddit.com/r/x/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()

        assertEquals(ScrapeState.Error("boom"), vm.scrapeState.value)
    }

    @Test
    fun onDownloadClick_conflict_returnsError() = runTest {
        val provider = FakeProvider(
            platform = Platform.REDDIT,
            response = MediaResponse.Success("unused", null, emptyList())
        )
        val vm = viewModel(registry = ProviderRegistry(listOf(provider)))
        vm.onPlatformSelect(Platform.REDDIT)
        vm.onUrlChange("https://www.tiktok.com/@u/video/1")
        assertEquals(Platform.TIKTOK, vm.detectedPlatform.value)

        vm.onDownloadClick()
        val state = vm.scrapeState.value
        assertTrue(state is ScrapeState.Error)
        val reason = (state as ScrapeState.Error).reason
        assertTrue(
            "Expected conflict message, got: $reason",
            reason.contains("TikTok") ||
                reason.contains("conflict") ||
                reason.contains("bukan")
        )
    }

    @Test
    fun onDownloadClick_unsupportedPlatform_returnsError() = runTest {
        val provider = FakeProvider(
            platform = Platform.TIKTOK,
            response = MediaResponse.Success("unused", null, emptyList())
        )
        val vm = viewModel(registry = ProviderRegistry(listOf(provider)))
        vm.onPlatformSelect(Platform.TIKTOK)
        vm.onUrlChange("https://www.tiktok.com/@user/video/123")
        assertTrue(vm.validation.value is UrlValidationResult.Valid)
        assertEquals(Platform.TIKTOK, vm.detectedPlatform.value)

        vm.onDownloadClick()
        val state = vm.scrapeState.value
        assertTrue(state is ScrapeState.Error)
        val reason = (state as ScrapeState.Error).reason
        assertTrue(
            "Expected unsupported platform message, got: $reason",
            reason.contains("belum tersedia")
        )
    }

    @Test
    fun onUrlChange_afterSuccess_resetsState() = runTest {
        val provider = FakeProvider(
            response = MediaResponse.Success(
                title = "Reddit post",
                thumbnailUrl = null,
                items = listOf(mediaItem("https://cdn.example.com/a.mp4"))
            )
        )
        val vm = viewModel(registry = ProviderRegistry(listOf(provider)))
        vm.onUrlChange("https://www.reddit.com/r/x/comments/abc")
        vm.onDownloadClick()
        advanceUntilIdle()
        assertTrue(vm.scrapeState.value is ScrapeState.Success)

        vm.onUrlChange("https://www.reddit.com/r/x/comments/def")
        assertEquals(ScrapeState.Idle, vm.scrapeState.value)
    }
}
