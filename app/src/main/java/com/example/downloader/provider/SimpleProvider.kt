package com.example.downloader.provider

import com.example.downloader.domain.Platform
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.ScraperEngine

class SimpleProvider(
    override val id: String,
    override val platform: Platform,
    override val isAutoFallbackAllowed: Boolean,
    private val bundleName: String,
    private val bundleLoader: BundleLoader,
    private val scraperEngine: ScraperEngine
) : Provider {

    override suspend fun scrape(url: String): MediaResponse {
        val bundle = bundleLoader.load(bundleName)
            ?: return MediaResponse.Failure("bundle not found: $bundleName")
        val json = scraperEngine.runBundle(bundle, url)
        return MediaResponseParser.parse(json)
    }
}
