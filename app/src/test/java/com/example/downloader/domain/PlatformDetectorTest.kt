package com.example.downloader.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlatformDetectorTest {

    @Test
    fun detect_tiktok() {
        assertEquals(Platform.TIKTOK, PlatformDetector.detect("https://www.tiktok.com/@u/video/1"))
    }

    @Test
    fun detect_tiktok_short_domain() {
        assertEquals(Platform.TIKTOK, PlatformDetector.detect("https://vm.tiktok.com/abc"))
    }

    @Test
    fun detect_instagram() {
        assertEquals(Platform.INSTAGRAM, PlatformDetector.detect("https://www.instagram.com/p/x"))
    }

    @Test
    fun detect_youtube() {
        assertEquals(Platform.YOUTUBE, PlatformDetector.detect("https://youtu.be/x"))
    }

    @Test
    fun detect_facebook() {
        assertEquals(Platform.FACEBOOK, PlatformDetector.detect("https://www.facebook.com/watch?v=1"))
    }

    @Test
    fun detect_twitter() {
        assertEquals(Platform.TWITTER, PlatformDetector.detect("https://x.com/u/status/1"))
    }

    @Test
    fun detect_pinterest() {
        assertEquals(Platform.PINTEREST, PlatformDetector.detect("https://pin.it/abc"))
    }

    @Test
    fun detect_reddit() {
        assertEquals(Platform.REDDIT, PlatformDetector.detect("https://www.reddit.com/r/x/comments/1"))
    }

    @Test
    fun detect_soundcloud() {
        assertEquals(Platform.SOUNDCLOUD, PlatformDetector.detect("https://soundcloud.com/u/track"))
    }

    @Test
    fun detect_spotify() {
        assertEquals(Platform.SPOTIFY, PlatformDetector.detect("https://open.spotify.com/track/1"))
    }

    @Test
    fun unknown_example_domain() {
        assertEquals(Platform.UNKNOWN, PlatformDetector.detect("https://example.com/foo"))
    }

    @Test
    fun unknown_not_a_url() {
        assertEquals(Platform.UNKNOWN, PlatformDetector.detect("not-a-url"))
    }
}
