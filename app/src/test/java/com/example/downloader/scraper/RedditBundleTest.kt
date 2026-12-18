package com.example.downloader.scraper

import com.google.gson.JsonParser
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RedditBundleTest {

    private val bundle: String by lazy {
        val file = File("src/main/assets/scraper/reddit.js")
        if (!file.exists()) {
            throw IllegalStateException(
                "Bundle file not found at ${file.absolutePath}. Ensure test runs from project root."
            )
        }
        file.readText()
    }

    private class FakeNativeFetch(private val response: FetchResult) : NativeFetch {
        var lastUrl: String? = null
        override suspend fun get(url: String, headers: Map<String, String>): FetchResult {
            lastUrl = url
            return response
        }
        override suspend fun post(url: String, body: String, headers: Map<String, String>): FetchResult =
            get(url, headers)
    }

    @Test
    fun imagePost_extractsImageUrl() = runTest {
        val fixture = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Test Image Post",
                        "url": "https://i.redd.it/test123.jpg",
                        "post_hint": "image",
                        "is_video": false,
                        "is_gallery": false,
                        "thumbnail": "https://b.thumbs.redditmedia.com/thumb.jpg"
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = FakeNativeFetch(FetchResult(200, fixture, emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/comments/abc123")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("ok", json.get("status").asString)
        assertEquals("Test Image Post", json.get("title").asString)
        assertEquals("https://b.thumbs.redditmedia.com/thumb.jpg", json.get("thumbnail").asString)

        val downloads = json.getAsJsonArray("downloads")
        assertEquals(1, downloads.size())
        val item = downloads[0].asJsonObject
        assertEquals("https://i.redd.it/test123.jpg", item.get("url").asString)
        assertEquals("image", item.get("type").asString)

        // Verify .json was appended to URL
        assertEquals("https://www.reddit.com/r/test/comments/abc123.json", fetch.lastUrl)
    }

    @Test
    fun videoPost_extractsVideoUrl() = runTest {
        val fixture = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Test Video",
                        "url": "https://v.redd.it/xyz",
                        "post_hint": "hosted:video",
                        "is_video": true,
                        "is_gallery": false,
                        "media": {
                          "reddit_video": {
                            "fallback_url": "https://v.redd.it/xyz/DASH_720.mp4",
                            "height": 720
                          }
                        }
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = FakeNativeFetch(FetchResult(200, fixture, emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/comments/vid1")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("ok", json.get("status").asString)
        assertEquals("Test Video", json.get("title").asString)

        val downloads = json.getAsJsonArray("downloads")
        assertEquals(1, downloads.size())
        val item = downloads[0].asJsonObject
        assertEquals("https://v.redd.it/xyz/DASH_720.mp4", item.get("url").asString)
        assertEquals("video", item.get("type").asString)
        assertEquals("720p", item.get("quality").asString)
    }

    @Test
    fun galleryPost_extractsAllImages() = runTest {
        val fixture = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Test Gallery",
                        "is_video": false,
                        "is_gallery": true,
                        "media_metadata": {
                          "img1": {
                            "status": "valid",
                            "m": "image/jpg",
                            "s": {"u": "https://preview.redd.it/img1.jpg?width=1080"}
                          },
                          "img2": {
                            "status": "valid",
                            "m": "image/png",
                            "s": {"u": "https://preview.redd.it/img2.png"}
                          }
                        }
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = FakeNativeFetch(FetchResult(200, fixture, emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/comments/gal1")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("ok", json.get("status").asString)

        val downloads = json.getAsJsonArray("downloads")
        assertEquals(2, downloads.size())
        assertTrue(downloads.any { it.asJsonObject.get("url").asString.contains("img1.jpg") })
        assertTrue(downloads.any { it.asJsonObject.get("url").asString.contains("img2.png") })
    }

    @Test
    fun httpError_returnsError() = runTest {
        val fetch = FakeNativeFetch(FetchResult(404, "not found", emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/comments/bad")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("error", json.get("status").asString)
        assertTrue(json.get("reason").asString.contains("404"))
    }

    @Test
    fun postWithNoMedia_returnsError() = runTest {
        val fixture = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Text Only Post",
                        "selftext": "just a text post",
                        "is_video": false,
                        "is_gallery": false
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = FakeNativeFetch(FetchResult(200, fixture, emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/comments/txt")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("error", json.get("status").asString)
        assertTrue(json.get("reason").asString.contains("no media"))
    }

    private class QueueFetch(
        private val responses: List<FetchResult>
    ) : NativeFetch {
        var callCount = 0
        override suspend fun get(url: String, headers: Map<String, String>): FetchResult {
            val idx = callCount.coerceAtMost(responses.lastIndex)
            callCount++
            return responses[idx]
        }
        override suspend fun post(url: String, body: String, headers: Map<String, String>): FetchResult =
            get(url, headers)
    }

    @Test
    fun shortlink_sFollowsCanonicalAndFetchesJson() = runTest {
        val htmlWithCanonical = """
            <html><head>
            <link rel="canonical" href="https://www.reddit.com/r/test/comments/abc123/my_post/" />
            </head><body></body></html>
        """.trimIndent()

        val jsonBody = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Shortlink Post",
                        "url": "https://i.redd.it/short.jpg",
                        "post_hint": "image",
                        "is_video": false,
                        "is_gallery": false
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = QueueFetch(
            listOf(
                FetchResult(200, htmlWithCanonical, emptyMap()),
                FetchResult(200, jsonBody, emptyMap())
            )
        )
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/s/xyz123")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("ok", json.get("status").asString)
        assertEquals("Shortlink Post", json.get("title").asString)
        assertEquals(2, fetch.callCount)
    }

    @Test
    fun htmlResponseInsteadOfJson_returnsFriendlyError() = runTest {
        val htmlBody = "<!DOCTYPE html><html><body>Blocked</body></html>"
        val fetch = FakeNativeFetch(FetchResult(200, htmlBody, emptyMap()))
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/comments/xyz")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("error", json.get("status").asString)
        assertTrue(json.get("reason").asString.contains("HTML"))
    }

    @Test
    fun shortlink_usesFinalUrlAfterRedirect() = runTest {
        val jsonBody = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Redirect Resolved Post",
                        "url": "https://i.redd.it/final.jpg",
                        "post_hint": "image",
                        "is_video": false,
                        "is_gallery": false
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = QueueFetch(
            listOf(
                FetchResult(
                    status = 200,
                    body = "<html>some html</html>",
                    headers = emptyMap(),
                    finalUrl = "https://www.reddit.com/r/test/comments/abc123/final/"
                ),
                FetchResult(
                    status = 200,
                    body = jsonBody,
                    headers = emptyMap(),
                    finalUrl = "https://www.reddit.com/r/test/comments/abc123/final/.json"
                )
            )
        )
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/s/xyz")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("ok", json.get("status").asString)
        assertEquals("Redirect Resolved Post", json.get("title").asString)
    }

    @Test
    fun shortlink_fallsBackToDirectJson() = runTest {
        val jsonBody = """
            [
              {
                "data": {
                  "children": [
                    {
                      "data": {
                        "title": "Direct JSON Works",
                        "url": "https://i.redd.it/direct.jpg",
                        "post_hint": "image",
                        "is_video": false,
                        "is_gallery": false
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val fetch = QueueFetch(
            listOf(
                FetchResult(200, "<html>no canonical</html>", emptyMap(), ""),
                FetchResult(404, "", emptyMap(), ""),
                FetchResult(200, jsonBody, emptyMap(), "")
            )
        )
        val engine = RhinoScraperEngine(fetch)
        val result = engine.runBundle(bundle, "https://www.reddit.com/r/test/s/xyz")

        val json = JsonParser.parseString(result).asJsonObject
        assertEquals("ok", json.get("status").asString)
    }
}
