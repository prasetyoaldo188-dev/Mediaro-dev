package com.example.downloader.provider

enum class MediaType { VIDEO, IMAGE, AUDIO }

data class MediaItem(
    val url: String,
    val type: MediaType,
    val quality: String?,
    val mimeType: String?,
    val headers: Map<String, String> = emptyMap()
)
