package com.example.downloader.scraper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class OkHttpNativeFetch(
    private val client: OkHttpClient = defaultClient()
) : NativeFetch {

    override suspend fun get(
        url: String,
        headers: Map<String, String>
    ): FetchResult = withContext(Dispatchers.IO) {
        val request = buildRequest(url, headers).get().build()
        execute(request)
    }

    override suspend fun post(
        url: String,
        body: String,
        headers: Map<String, String>
    ): FetchResult = withContext(Dispatchers.IO) {
        val request = buildRequest(url, headers)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        execute(request)
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request.Builder {
        val builder = Request.Builder().url(url)
        val ua = headers["User-Agent"] ?: DEFAULT_USER_AGENT
        builder.header("User-Agent", ua)
        headers.forEach { (key, value) ->
            if (key != "User-Agent") builder.header(key, value)
        }
        return builder
    }

    private fun execute(request: Request): FetchResult {
        client.newCall(request).execute().use { response ->
            return FetchResult(
                status = response.code,
                body = response.body?.string() ?: "",
                headers = response.headers.toMap(),
                finalUrl = response.request.url.toString()
            )
        }
    }

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) UniversalDownloader/1.0"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
