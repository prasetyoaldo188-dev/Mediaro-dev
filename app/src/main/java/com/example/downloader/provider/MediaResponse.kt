package com.example.downloader.provider

sealed class MediaResponse {
    data class Success(
        val title: String,
        val thumbnailUrl: String?,
        val items: List<MediaItem>
    ) : MediaResponse()

    data class Failure(val reason: String) : MediaResponse()
}
