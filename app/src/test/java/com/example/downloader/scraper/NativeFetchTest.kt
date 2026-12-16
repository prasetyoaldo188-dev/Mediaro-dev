package com.example.downloader.scraper

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NativeFetchTest {

    private lateinit var server: MockWebServer
    private lateinit var fetcher: OkHttpNativeFetch

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        fetcher = OkHttpNativeFetch()
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun get_200_returnsBodyAndStatus() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("hello"))
        val result = fetcher.get(server.url("/test").toString())
        assertEquals(200, result.status)
        assertEquals("hello", result.body)
    }

    @Test
    fun get_404_returnsStatus404() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setBody("not found"))
        val result = fetcher.get(server.url("/test").toString())
        assertEquals(404, result.status)
        assertEquals("not found", result.body)
    }

    @Test
    fun get_customHeader_isSentInRequest() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))
        fetcher.get(
            server.url("/test").toString(),
            mapOf("X-Custom" to "value")
        )
        val recorded = server.takeRequest()
        assertEquals("value", recorded.getHeader("X-Custom"))
    }

    @Test
    fun get_defaultUserAgent_isSent() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))
        fetcher.get(server.url("/test").toString())
        val recorded = server.takeRequest()
        val ua = recorded.getHeader("User-Agent") ?: ""
        assertTrue(ua.contains("UniversalDownloader"))
    }

    @Test
    fun get_customUserAgent_overridesDefault() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))
        fetcher.get(
            server.url("/test").toString(),
            mapOf("User-Agent" to "MyCustomUA/1.0")
        )
        val recorded = server.takeRequest()
        assertEquals("MyCustomUA/1.0", recorded.getHeader("User-Agent"))
    }

    @Test
    fun post_200_sendsBodyAndReturnsResponse() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("response"))
        val result = fetcher.post(
            server.url("/test").toString(),
            body = """{"key":"value"}"""
        )
        assertEquals(200, result.status)
        assertEquals("response", result.body)
        val recorded = server.takeRequest()
        assertEquals("""{"key":"value"}""", recorded.body.readUtf8())
    }

    @Test
    fun get_responseHeaders_areReturned() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("ok")
                .setHeader("X-Response", "foo")
        )
        val result = fetcher.get(server.url("/test").toString())
        assertEquals("foo", result.headers["X-Response"])
    }
}
