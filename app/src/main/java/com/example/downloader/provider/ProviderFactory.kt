package com.example.downloader.provider

import android.content.Context
import com.example.downloader.domain.Platform
import com.example.downloader.provider.tiktok.TikTokProvider
import com.example.downloader.scraper.AssetsBundleLoader
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.OkHttpNativeFetch
import com.example.downloader.scraper.RhinoScraperEngine
import com.example.downloader.scraper.ScraperEngine

object ProviderFactory {

    fun createDefault(context: Context): ProviderRegistry {
        val fetch = OkHttpNativeFetch()
        val engine = RhinoScraperEngine(fetch)
        val loader = AssetsBundleLoader(context)
        return createDefault(loader, engine)
    }

    fun createDefault(
        bundleLoader: BundleLoader,
        scraperEngine: ScraperEngine
    ): ProviderRegistry {
        val providers = listOf<Provider>(
            TikTokProvider(bundleLoader, scraperEngine),
            SimpleProvider(
                id = "instagram_v1",
                platform = Platform.INSTAGRAM,
                isAutoFallbackAllowed = false,
                bundleName = "instagram",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "youtube_v1",
                platform = Platform.YOUTUBE,
                isAutoFallbackAllowed = false,
                bundleName = "youtube",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "facebook_v1",
                platform = Platform.FACEBOOK,
                isAutoFallbackAllowed = false,
                bundleName = "facebook",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "twitter_v1",
                platform = Platform.TWITTER,
                isAutoFallbackAllowed = false,
                bundleName = "twitter",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "pinterest_v1",
                platform = Platform.PINTEREST,
                isAutoFallbackAllowed = false,
                bundleName = "pinterest",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "reddit_v1",
                platform = Platform.REDDIT,
                isAutoFallbackAllowed = false,
                bundleName = "reddit",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "soundcloud_v1",
                platform = Platform.SOUNDCLOUD,
                isAutoFallbackAllowed = false,
                bundleName = "soundcloud",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            ),
            SimpleProvider(
                id = "spotify_v1",
                platform = Platform.SPOTIFY,
                isAutoFallbackAllowed = false,
                bundleName = "spotify",
                bundleLoader = bundleLoader,
                scraperEngine = scraperEngine
            )
        )
        return ProviderRegistry(providers)
    }
}
