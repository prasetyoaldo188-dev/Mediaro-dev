package com.example.downloader.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun valid_https_tiktok() {
        val r = UrlValidator.validate("https://www.tiktok.com/@user/video/123")
        assertTrue(r is UrlValidationResult.Valid)
    }

    @Test
    fun valid_https_instagram() {
        val r = UrlValidator.validate("https://www.instagram.com/p/abc")
        assertTrue(r is UrlValidationResult.Valid)
    }

    @Test
    fun valid_https_youtube() {
        val r = UrlValidator.validate("https://youtu.be/xyz")
        assertTrue(r is UrlValidationResult.Valid)
    }

    @Test
    fun valid_uppercase_scheme() {
        val r = UrlValidator.validate("HTTPS://example.com/path")
        assertTrue(r is UrlValidationResult.Valid)
    }

    @Test
    fun valid_public_host_starting_with_10() {
        val r = UrlValidator.validate("https://10.example.com/path")
        assertTrue(r is UrlValidationResult.Valid)
    }

    @Test
    fun invalid_http_scheme() {
        val r = UrlValidator.validate("http://example.com")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ftp_scheme() {
        val r = UrlValidator.validate("ftp://example.com")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_empty() {
        val r = UrlValidator.validate("")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_too_long() {
        val r = UrlValidator.validate("https://example.com/" + "a".repeat(2050))
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv4_10_range() {
        val r = UrlValidator.validate("https://10.0.0.1/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv4_192_168_range() {
        val r = UrlValidator.validate("https://192.168.1.1/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv4_172_16_range() {
        val r = UrlValidator.validate("https://172.16.0.1/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv4_loopback() {
        val r = UrlValidator.validate("https://127.0.0.1/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv4_link_local() {
        val r = UrlValidator.validate("https://169.254.1.1/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv4_unspecified() {
        val r = UrlValidator.validate("https://0.0.0.0/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_localhost() {
        val r = UrlValidator.validate("https://localhost/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_localhost_with_trailing_dot() {
        val r = UrlValidator.validate("https://localhost./x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_dot_local() {
        val r = UrlValidator.validate("https://foo.local/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv6_loopback() {
        val r = UrlValidator.validate("https://[::1]/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }

    @Test
    fun invalid_ipv6_unspecified() {
        val r = UrlValidator.validate("https://[::]/x")
        assertTrue(r is UrlValidationResult.Invalid)
    }
}
