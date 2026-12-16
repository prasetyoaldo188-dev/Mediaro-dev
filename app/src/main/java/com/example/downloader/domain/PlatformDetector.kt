package com.example.downloader.domain

enum class Platform {
    TIKTOK, INSTAGRAM, YOUTUBE, FACEBOOK, TWITTER,
    PINTEREST, REDDIT, SOUNDCLOUD, SPOTIFY, UNKNOWN
}

object PlatformDetector {
    private val MAP = mapOf(
        "tiktok.com" to Platform.TIKTOK,
        "vm.tiktok.com" to Platform.TIKTOK,
        "vt.tiktok.com" to Platform.TIKTOK,
        "instagram.com" to Platform.INSTAGRAM,
        "instagr.am" to Platform.INSTAGRAM,
        "youtube.com" to Platform.YOUTUBE,
        "youtu.be" to Platform.YOUTUBE,
        "m.youtube.com" to Platform.YOUTUBE,
        "facebook.com" to Platform.FACEBOOK,
        "fb.watch" to Platform.FACEBOOK,
        "m.facebook.com" to Platform.FACEBOOK,
        "twitter.com" to Platform.TWITTER,
        "x.com" to Platform.TWITTER,
        "t.co" to Platform.TWITTER,
        "pinterest.com" to Platform.PINTEREST,
        "pin.it" to Platform.PINTEREST,
        "reddit.com" to Platform.REDDIT,
        "redd.it" to Platform.REDDIT,
        "soundcloud.com" to Platform.SOUNDCLOUD,
        "spotify.com" to Platform.SPOTIFY,
        "open.spotify.com" to Platform.SPOTIFY
    )

    fun detect(url: String): Platform {
        val host = try {
            java.net.URI(url).host?.lowercase() ?: return Platform.UNKNOWN
        } catch (e: Exception) {
            return Platform.UNKNOWN
        }
        MAP[host]?.let { return it }
        for ((domain, platform) in MAP) {
            if (host.endsWith(".$domain")) return platform
        }
        return Platform.UNKNOWN
    }
}
