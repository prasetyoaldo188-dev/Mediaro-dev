package com.example.downloader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    private fun assertInvalid(expectedReason: String, url: String) {
        val result = UrlValidator.validate(url)
        assertTrue(result is UrlValidationResult.Invalid)
        assertEquals(expectedReason, (result as UrlValidationResult.Invalid).reason)
    }

    @Test
    fun valid_https_tiktok() {
        val result = UrlValidator.validate("https://www.tiktok.com/@user/video/123")
        assertTrue(result is UrlValidationResult.Valid)
    }

    @Test
    fun valid_https_instagram() {
        val result = UrlValidator.validate("https://www.instagram.com/p/abc")
        assertTrue(result is UrlValidationResult.Valid)
    }

    @Test
    fun valid_https_youtu_be() {
        val result = UrlValidator.validate("https://youtu.be/xyz")
        assertTrue(result is UrlValidationResult.Valid)
    }

    @Test
    fun invalid_http_scheme() {
        assertInvalid("scheme not https", "http://example.com")
    }

    @Test
    fun invalid_ftp_scheme() {
        assertInvalid("scheme not https", "ftp://example.com")
    }

    @Test
    fun invalid_private_ip_10() {
        assertInvalid("private ip", "https://10.0.0.1/x")
    }

    @Test
    fun invalid_private_ip_192_168() {
        assertInvalid("private ip", "https://192.168.1.1/x")
    }

    @Test
    fun invalid_link_local_ip_169_254() {
        assertInvalid("private ip", "https://169.254.1.1/x")
    }

    @Test
    fun invalid_localhost() {
        assertInvalid("local host", "https://localhost/x")
    }

    @Test
    fun invalid_dot_local_host() {
        assertInvalid("local host", "https://foo.local/x")
    }

    @Test
    fun invalid_too_long() {
        assertInvalid("too long", "https://example.com/" + "a".repeat(2050))
    }
}
