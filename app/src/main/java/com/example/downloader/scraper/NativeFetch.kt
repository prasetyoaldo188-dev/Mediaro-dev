package com.example.downloader.scraper

data class FetchResult(
    val status: Int,
    val body: String,
    val headers: Map<String, String>,
    val finalUrl: String = ""
)

interface NativeFetch {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): FetchResult
    suspend fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): FetchResult
}
