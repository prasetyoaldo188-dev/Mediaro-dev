package com.example.downloader.scraper

import android.content.Context

class AssetsBundleLoader(private val context: Context) : BundleLoader {
    override suspend fun load(providerId: String): String? {
        return try {
            context.assets.open("scraper/$providerId.js")
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        }
    }
}
