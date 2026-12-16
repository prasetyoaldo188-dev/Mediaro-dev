package com.example.downloader.provider

import android.content.Context
import com.example.downloader.provider.tiktok.TikTokProvider
import com.example.downloader.scraper.AssetsBundleLoader
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.OkHttpNativeFetch
import com.example.downloader.scraper.RhinoScraperEngine
import com.example.downloader.scraper.ScraperEngine

object ProviderFactory {

    /**
     * Konstruktor produksi: wiring default semua dependency.
     * Dipanggil dari Application/Activity.
     */
    fun createDefault(context: Context): ProviderRegistry {
        val fetch = OkHttpNativeFetch()
        val engine = RhinoScraperEngine(fetch)
        val loader = AssetsBundleLoader(context)
        return createDefault(loader, engine)
    }

    /**
     * Konstruktor testable: injeksi dependency.
     */
    fun createDefault(
        bundleLoader: BundleLoader,
        scraperEngine: ScraperEngine
    ): ProviderRegistry {
        return ProviderRegistry(
            listOf(TikTokProvider(bundleLoader, scraperEngine))
        )
    }
}
