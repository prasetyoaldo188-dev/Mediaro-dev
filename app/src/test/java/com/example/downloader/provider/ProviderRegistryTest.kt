package com.example.downloader.provider

import com.example.downloader.domain.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderRegistryTest {

    private class FakeProvider(
        override val id: String,
        override val platform: Platform,
        override val isAutoFallbackAllowed: Boolean
    ) : Provider {
        override suspend fun scrape(url: String): MediaResponse =
            MediaResponse.Failure("stub")
    }

    private val tiktokFallback = FakeProvider("tiktok_fallback", Platform.TIKTOK, true)
    private val tiktokPrimary = FakeProvider("tiktok_primary", Platform.TIKTOK, false)
    private val instagramPrimary = FakeProvider("instagram_primary", Platform.INSTAGRAM, false)

    private val registry = ProviderRegistry(
        listOf(tiktokFallback, tiktokPrimary, instagramPrimary)
    )

    @Test
    fun forPlatform_allowFallbackTrue_tiktok_returnsBothProviders() {
        val result = registry.forPlatform(Platform.TIKTOK, allowFallback = true)
        assertEquals(2, result.size)
        assertTrue(result.contains(tiktokFallback))
        assertTrue(result.contains(tiktokPrimary))
    }

    @Test
    fun forPlatform_allowFallbackFalse_tiktok_returnsPrimaryOnly() {
        val result = registry.forPlatform(Platform.TIKTOK, allowFallback = false)
        assertEquals(1, result.size)
        assertEquals(tiktokPrimary, result[0])
    }

    @Test
    fun forPlatform_allowFallbackTrue_instagram_returnsOne() {
        val result = registry.forPlatform(Platform.INSTAGRAM, allowFallback = true)
        assertEquals(1, result.size)
        assertEquals(instagramPrimary, result[0])
    }

    @Test
    fun forPlatform_noProvidersForPlatform_returnsEmpty() {
        val result = registry.forPlatform(Platform.REDDIT, allowFallback = true)
        assertTrue(result.isEmpty())
    }

    @Test
    fun byId_existingId_returnsProvider() {
        val result = registry.byId("tiktok_fallback")
        assertEquals(tiktokFallback, result)
    }

    @Test
    fun byId_unknownId_returnsNull() {
        val result = registry.byId("does_not_exist")
        assertNull(result)
    }

    @Test
    fun all_returnsAllProviders() {
        val result = registry.all()
        assertEquals(3, result.size)
        assertTrue(result.contains(tiktokFallback))
        assertTrue(result.contains(tiktokPrimary))
        assertTrue(result.contains(instagramPrimary))
    }
}
