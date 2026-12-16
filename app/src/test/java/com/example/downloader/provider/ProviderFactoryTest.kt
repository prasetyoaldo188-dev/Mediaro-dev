package com.example.downloader.provider

import com.example.downloader.domain.Platform
import com.example.downloader.scraper.BundleLoader
import com.example.downloader.scraper.ScraperEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ProviderFactoryTest {

    private val fakeLoader = object : BundleLoader {
        override suspend fun load(providerId: String): String? = null
    }

    private val fakeEngine = object : ScraperEngine {
        override suspend fun runBundle(bundleJs: String, url: String): String =
            """{"status":"error","reason":"stub"}"""
    }

    @Test
    fun createDefault_registryContainsTiktokProvider() {
        val registry = ProviderFactory.createDefault(fakeLoader, fakeEngine)
        val tiktok = registry.byId("tiktok_v1")
        assertNotNull(tiktok)
    }

    @Test
    fun createDefault_tiktokProviderPlatformIsTiktok() {
        val registry = ProviderFactory.createDefault(fakeLoader, fakeEngine)
        val tiktok = registry.byId("tiktok_v1")
        assertNotNull(tiktok)
        assertEquals(Platform.TIKTOK, tiktok!!.platform)
    }
}
