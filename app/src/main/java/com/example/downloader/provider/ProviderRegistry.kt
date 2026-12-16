package com.example.downloader.provider

import com.example.downloader.domain.Platform

class ProviderRegistry(private val providers: List<Provider>) {

    fun forPlatform(platform: Platform, allowFallback: Boolean): List<Provider> =
        providers.filter {
            it.platform == platform && (allowFallback || !it.isAutoFallbackAllowed)
        }

    fun byId(id: String): Provider? = providers.find { it.id == id }

    fun all(): List<Provider> = providers
}
