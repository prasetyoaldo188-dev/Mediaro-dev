package com.example.downloader.provider.tiktok

import com.example.downloader.domain.Platform
import com.example.downloader.provider.MediaItem
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.MediaType
import com.example.downloader.provider.Provider
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.ScraperEngine
import com.google.gson.JsonParser

class TikTokProvider(
    private val bundleLoader: BundleLoader,
    private val scraperEngine: ScraperEngine
) : Provider {

    override val id: String = "tiktok_v1"
    override val platform: Platform = Platform.TIKTOK
    override val isAutoFallbackAllowed: Boolean = false

    override suspend fun scrape(url: String): MediaResponse {
        val bundle = bundleLoader.load("tiktok")
            ?: return MediaResponse.Failure("bundle not found: tiktok")
        val json = scraperEngine.runBundle(bundle, url)
        return parseResponse(json)
    }

    private fun parseResponse(json: String): MediaResponse {
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            val status = root.get("status")?.asString
                ?: return MediaResponse.Failure("missing status field")

            if (status != "ok") {
                val reason = root.get("reason")?.asString ?: "unknown error"
                return MediaResponse.Failure(reason)
            }

            val title = root.get("title")?.asString ?: ""
            val thumbnailUrl = root.get("thumbnail")?.asString
            val downloadsArr = root.getAsJsonArray("downloads")
            val items = downloadsArr?.mapNotNull { el -> parseDownload(el) } ?: emptyList()

            MediaResponse.Success(
                title = title,
                thumbnailUrl = thumbnailUrl,
                items = items
            )
        } catch (e: Exception) {
            MediaResponse.Failure("parse error: ${e.message}")
        }
    }

    private fun parseDownload(el: com.google.gson.JsonElement): MediaItem? {
        return try {
            val d = el.asJsonObject
            val url = d.get("url")?.asString ?: return null
            val typeStr = d.get("type")?.asString?.lowercase() ?: "video"
            val type = when (typeStr) {
                "video" -> MediaType.VIDEO
                "image" -> MediaType.IMAGE
                "audio" -> MediaType.AUDIO
                else -> MediaType.VIDEO
            }
            val quality = d.get("quality")?.asString
            val mimeType = d.get("mimeType")?.asString
            val headersObj = d.getAsJsonObject("headers")
            val headers: Map<String, String> = headersObj?.entrySet()?.associate { entry ->
                entry.key to entry.value.asString
            } ?: emptyMap()
            MediaItem(url, type, quality, mimeType, headers)
        } catch (e: Exception) {
            null
        }
    }
}
