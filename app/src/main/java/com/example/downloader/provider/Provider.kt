package com.example.downloader.provider

import com.example.downloader.domain.Platform

interface Provider {
    val id: String
    val platform: Platform

    /**
     * true  = provider ini hanya boleh dipakai sebagai fallback di mode auto
     * false = provider primary (boleh dipakai di mode manual, dan jadi first attempt di mode auto)
     */
    val isAutoFallbackAllowed: Boolean

    suspend fun scrape(url: String): MediaResponse
}
