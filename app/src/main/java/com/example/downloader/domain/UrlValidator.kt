package com.example.downloader.domain

sealed class UrlValidationResult {
    data class Valid(val url: String) : UrlValidationResult()
    data class Invalid(val reason: String) : UrlValidationResult()
}

object UrlValidator {
    private const val MAX_LEN = 2048
    private val PRIVATE_IP = Regex("^(10\\.|172\\.(1[6-9]|2\\d|3[01])\\.|192\\.168\\.|127\\.|169\\.254\\.)")

    fun validate(url: String): UrlValidationResult {
        if (url.isBlank()) return UrlValidationResult.Invalid("empty")
        if (url.length > MAX_LEN) return UrlValidationResult.Invalid("too long")
        val parsed = try {
            java.net.URI(url)
        } catch (e: Exception) {
            return UrlValidationResult.Invalid("malformed")
        }
        if (parsed.scheme != "https") return UrlValidationResult.Invalid("scheme not https")
        val host = parsed.host?.lowercase() ?: return UrlValidationResult.Invalid("no host")
        if (host == "localhost" || host.endsWith(".local")) {
            return UrlValidationResult.Invalid("local host")
        }
        if (PRIVATE_IP.containsMatchIn(host)) {
            return UrlValidationResult.Invalid("private ip")
        }
        return UrlValidationResult.Valid(url)
    }
}
