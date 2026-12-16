package com.example.downloader.provider

import com.example.downloader.domain.Platform
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.ScraperEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleProviderTest {

    private class FakeBundleLoader(
        private val content: String?,
        private val expectedId: String? = null
    ) : BundleLoader {
        var lastLoadedId: String? = null
        override suspend fun load(providerId: String): String? {
            lastLoadedId = providerId
            if (expectedId != null && expectedId != providerId) return null
            return content
        }
    }

    private class FakeScraperEngine(private val json: String) : ScraperEngine {
        override suspend fun runBundle(bundleJs: String, url: String): String = json
    }

    private fun makeProvider(
        loader: BundleLoader,
        engine: ScraperEngine
    ) = SimpleProvider(
        id = "instagram_v1",
        platform = Platform.INSTAGRAM,
        isAutoFallbackAllowed = false,
        bundleName = "instagram",
        bundleLoader = loader,
        scraperEngine = engine
    )

    @Test
    fun scrape_bundleNotFound_returnsFailure() = runTest {
        val provider = makeProvider(FakeBundleLoader(null), FakeScraperEngine("{}"))
        val result = provider.scrape("https://instagram.com/p/abc")
        assertTrue(result is MediaResponse.Failure)
        assertTrue((result as MediaResponse.Failure).reason.contains("bundle"))
    }

    @Test
    fun scrape_bundleNameIsPassedToLoader() = runTest {
        val loader = FakeBundleLoader("// bundle", expectedId = "instagram")
        val provider = makeProvider(loader, FakeScraperEngine("""{"status":"error","reason":"stub"}"""))
        provider.scrape("https://instagram.com/p/abc")
        assertEquals("instagram", loader.lastLoadedId)
    }

    @Test
    fun scrape_successResponse_returnsSuccess() = runTest {
        val json = """
            {
              "status": "ok",
              "title": "Instagram Post",
              "thumbnail": "https://example.com/thumb.jpg",
              "downloads": [
                {"url": "https://example.com/img1.jpg", "type": "image", "quality": "hd"}
              ]
            }
        """.trimIndent()
        val provider = makeProvider(FakeBundleLoader("// bundle"), FakeScraperEngine(json))
        val result = provider.scrape("https://instagram.com/p/abc")
        assertTrue(result is MediaResponse.Success)
        val success = result as MediaResponse.Success
        assertEquals("Instagram Post", success.title)
        assertEquals(1, success.items.size)
        assertEquals(MediaType.IMAGE, success.items[0].type)
    }

    @Test
    fun scrape_errorResponse_returnsFailure() = runTest {
        val json = """{"status":"error","reason":"post is private"}"""
        val provider = makeProvider(FakeBundleLoader("// bundle"), FakeScraperEngine(json))
        val result = provider.scrape("https://instagram.com/p/abc")
        assertTrue(result is MediaResponse.Failure)
        assertEquals("post is private", (result as MediaResponse.Failure).reason)
    }

    @Test
    fun scrape_malformedJson_returnsFailure() = runTest {
        val provider = makeProvider(FakeBundleLoader("// bundle"), FakeScraperEngine("not json"))
        val result = provider.scrape("https://instagram.com/p/abc")
        assertTrue(result is MediaResponse.Failure)
        assertTrue((result as MediaResponse.Failure).reason.contains("parse error"))
    }
}
