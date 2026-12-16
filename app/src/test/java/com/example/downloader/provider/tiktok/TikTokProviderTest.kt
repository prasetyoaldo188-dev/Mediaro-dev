package com.example.downloader.provider.tiktok

import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.MediaType
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.FetchResult
import com.example.downloader.scraper.NativeFetch
import com.example.downloader.scraper.RhinoScraperEngine
import com.example.downloader.scraper.ScraperEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokProviderTest {

    private class FakeBundleLoader(private val content: String?) : BundleLoader {
        override suspend fun load(providerId: String): String? = content
    }

    private class FakeScraperEngine(private val json: String) : ScraperEngine {
        override suspend fun runBundle(bundleJs: String, url: String): String = json
    }

    private val stubFetch = object : NativeFetch {
        override suspend fun get(url: String, headers: Map<String, String>): FetchResult {
            error("nativeFetch should not be called by placeholder bundle")
        }
        override suspend fun post(url: String, body: String, headers: Map<String, String>): FetchResult {
            error("nativeFetch should not be called by placeholder bundle")
        }
    }

    @Test
    fun scrape_bundleNotLoaded_returnsFailure() = runTest {
        val provider = TikTokProvider(FakeBundleLoader(null), FakeScraperEngine("{}"))
        val result = provider.scrape("https://www.tiktok.com/@u/video/1")
        assertTrue(result is MediaResponse.Failure)
        assertTrue((result as MediaResponse.Failure).reason.contains("bundle"))
    }

    @Test
    fun scrape_placeholderBundle_returnsNotImplemented() = runTest {
        val placeholder = """
            function scrape(url) {
                return JSON.stringify({status: "error", reason: "not implemented"});
            }
        """.trimIndent()
        val engine = RhinoScraperEngine(stubFetch)
        val provider = TikTokProvider(FakeBundleLoader(placeholder), engine)
        val result = provider.scrape("https://www.tiktok.com/@u/video/1")
        assertTrue(result is MediaResponse.Failure)
        assertEquals("not implemented", (result as MediaResponse.Failure).reason)
    }

    @Test
    fun scrape_successResponse_returnsSuccessWithItems() = runTest {
        val successJson = """
            {
              "status": "ok",
              "title": "Test Video",
              "thumbnail": "https://example.com/thumb.jpg",
              "downloads": [
                {"url": "https://example.com/video.mp4", "type": "video", "quality": "hd", "mimeType": "video/mp4"},
                {"url": "https://example.com/audio.mp3", "type": "audio", "quality": "128kbps"}
              ]
            }
        """.trimIndent()
        val provider = TikTokProvider(FakeBundleLoader("// stub"), FakeScraperEngine(successJson))
        val result = provider.scrape("https://www.tiktok.com/@u/video/1")
        assertTrue(result is MediaResponse.Success)
        val success = result as MediaResponse.Success
        assertEquals("Test Video", success.title)
        assertEquals("https://example.com/thumb.jpg", success.thumbnailUrl)
        assertEquals(2, success.items.size)
        assertEquals(MediaType.VIDEO, success.items[0].type)
        assertEquals(MediaType.AUDIO, success.items[1].type)
        assertEquals("https://example.com/video.mp4", success.items[0].url)
    }

    @Test
    fun scrape_errorResponse_returnsFailureWithReason() = runTest {
        val errorJson = """{"status":"error","reason":"video is private"}"""
        val provider = TikTokProvider(FakeBundleLoader("// stub"), FakeScraperEngine(errorJson))
        val result = provider.scrape("https://www.tiktok.com/@u/video/1")
        assertTrue(result is MediaResponse.Failure)
        assertEquals("video is private", (result as MediaResponse.Failure).reason)
    }

    @Test
    fun scrape_malformedJson_returnsFailure() = runTest {
        val provider = TikTokProvider(FakeBundleLoader("// stub"), FakeScraperEngine("not valid json at all"))
        val result = provider.scrape("https://www.tiktok.com/@u/video/1")
        assertTrue(result is MediaResponse.Failure)
        assertTrue((result as MediaResponse.Failure).reason.contains("parse error"))
    }
}
