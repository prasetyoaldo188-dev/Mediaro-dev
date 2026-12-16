package com.example.downloader.provider

import com.google.gson.JsonElement
import com.google.gson.JsonParser

object MediaResponseParser {

    fun parse(json: String): MediaResponse {
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            val status = root.get("status")?.asString
                ?: return MediaResponse.Failure("missing status field")

            if (status != "ok") {
                val reason = root.get("reason")?.asString ?: "unknown error"
                return MediaResponse.Failure(reason)
            }

            val title = root.get("title")?.asString ?: ""
            val thumbnailUrl = root.get("thumbnail")?.asString
            val downloadsArr = root.getAsJsonArray("downloads")
            val items = downloadsArr?.mapNotNull { el -> parseDownload(el) } ?: emptyList()

            MediaResponse.Success(
                title = title,
                thumbnailUrl = thumbnailUrl,
                items = items
            )
        } catch (e: Exception) {
            MediaResponse.Failure("parse error: ${e.message}")
        }
    }

    private fun parseDownload(el: JsonElement): MediaItem? {
        return try {
            val d = el.asJsonObject
            val url = d.get("url")?.asString ?: return null
            val typeStr = d.get("type")?.asString?.lowercase() ?: "video"
            val type = when (typeStr) {
                "video" -> MediaType.VIDEO
                "image" -> MediaType.IMAGE
                "audio" -> MediaType.AUDIO
                else -> MediaType.VIDEO
            }
            val quality = d.get("quality")?.asString
            val mimeType = d.get("mimeType")?.asString
            val headersObj = d.getAsJsonObject("headers")
            val headers: Map<String, String> = headersObj?.entrySet()?.associate { entry ->
                entry.key to entry.value.asString
            } ?: emptyMap()
            MediaItem(url, type, quality, mimeType, headers)
        } catch (e: Exception) {
            null
        }
    }
}
