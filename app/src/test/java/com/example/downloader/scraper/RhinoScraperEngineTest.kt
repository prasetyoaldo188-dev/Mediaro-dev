package com.example.downloader.scraper

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoScraperEngineTest {

    private class FakeNativeFetch(
        private val response: FetchResult
    ) : NativeFetch {
        var lastUrl: String? = null
        var lastHeaders: Map<String, String>? = null
        var callCount = 0

        override suspend fun get(url: String, headers: Map<String, String>): FetchResult {
            lastUrl = url
            lastHeaders = headers
            callCount++
            return response
        }

        override suspend fun post(url: String, body: String, headers: Map<String, String>): FetchResult {
            return get(url, headers)
        }
    }

    @Test
    fun runBundle_simpleScrape_returnsJsonString() = runTest {
        val fetch = FakeNativeFetch(FetchResult(200, "", emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val bundle = """
            function scrape(url) {
                return JSON.stringify({status: "ok", title: "test", url: url});
            }
        """.trimIndent()
        val result = engine.runBundle(bundle, "https://example.com/x")
        assertTrue(result.contains("\"status\":\"ok\""))
        assertTrue(result.contains("\"url\":\"https://example.com/x\""))
    }

    @Test
    fun runBundle_callsNativeFetch_returnsResponse() = runTest {
        val fetch = FakeNativeFetch(FetchResult(200, "hello body", mapOf("X-Test" to "value")))
        val engine = RhinoScraperEngine(fetch)
        val bundle = """
            function scrape(url) {
                var resp = nativeFetch("https://api.example.com/data", {});
                return JSON.stringify({
                    status: "ok",
                    body: resp.body,
                    code: resp.status
                });
            }
        """.trimIndent()
        val result = engine.runBundle(bundle, "https://example.com/x")
        assertTrue(result.contains("\"body\":\"hello body\""))
        assertTrue(result.contains("\"code\":200"))
        assertEquals("https://api.example.com/data", fetch.lastUrl)
        assertEquals(1, fetch.callCount)
    }

    @Test
    fun runBundle_withHeaders_passesHeadersToNativeFetch() = runTest {
        val fetch = FakeNativeFetch(FetchResult(200, "ok", emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val bundle = """
            function scrape(url) {
                nativeFetch("https://api.example.com/x", {Referer: "https://example.com"});
                return JSON.stringify({status: "ok"});
            }
        """.trimIndent()
        engine.runBundle(bundle, "https://example.com/x")
        assertEquals(mapOf("Referer" to "https://example.com"), fetch.lastHeaders)
    }

    @Test
    fun runBundle_syntaxError_returnsErrorJson() = runTest {
        val fetch = FakeNativeFetch(FetchResult(200, "", emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val bundle = "function scrape(url) { return broken syntax ??? }"
        val result = engine.runBundle(bundle, "https://example.com/x")
        assertTrue(result.contains("\"status\":\"error\""))
    }

    @Test
    fun runBundle_missingScrapeFunction_returnsErrorJson() = runTest {
        val fetch = FakeNativeFetch(FetchResult(200, "", emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val bundle = "// nothing here"
        val result = engine.runBundle(bundle, "https://example.com/x")
        assertTrue(result.contains("\"status\":\"error\""))
        assertTrue(result.contains("scrape"))
    }

    @Test
    fun runBundle_scrapeThrowsException_returnsErrorJson() = runTest {
        val fetch = FakeNativeFetch(FetchResult(200, "", emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val bundle = """
            function scrape(url) {
                throw new Error("boom");
            }
        """.trimIndent()
        val result = engine.runBundle(bundle, "https://example.com/x")
        assertTrue(result.contains("\"status\":\"error\""))
        assertTrue(result.contains("boom"))
    }
}
