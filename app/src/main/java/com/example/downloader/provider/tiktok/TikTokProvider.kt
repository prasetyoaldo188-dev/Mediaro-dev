package com.example.downloader.provider.tiktok

import com.example.downloader.domain.Platform
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.MediaResponseParser
import com.example.downloader.provider.Provider
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.ScraperEngine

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
        return MediaResponseParser.parse(json)
    }
}
