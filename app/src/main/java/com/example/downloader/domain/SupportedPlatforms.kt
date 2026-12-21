package com.example.downloader.domain

object SupportedPlatforms {
    val SET: Set<Platform> = setOf(Platform.REDDIT)

    fun isSupported(platform: Platform): Boolean = platform in SET
}
