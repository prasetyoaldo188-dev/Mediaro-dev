package com.example.downloader.domain

sealed class UrlValidationResult {
    data class Valid(val url: String) : UrlValidationResult()
    data class Invalid(val reason: String) : UrlValidationResult()
}

object UrlValidator {
    private const val MAX_LEN = 2048

    fun validate(url: String): UrlValidationResult {
        if (url.isBlank()) return UrlValidationResult.Invalid("empty")
        if (url.length > MAX_LEN) return UrlValidationResult.Invalid("too long")

        val parsed = try {
            java.net.URI(url)
        } catch (e: Exception) {
            return UrlValidationResult.Invalid("malformed")
        }

        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https") return UrlValidationResult.Invalid("scheme not https")

        val rawHost = parsed.host?.lowercase() ?: return UrlValidationResult.Invalid("no host")

        // IPv6: URI.host mengembalikan bentuk ber-kurung seperti "[::1]"
        val host = rawHost.removePrefix("[").removeSuffix("]")

        // Buang trailing dot FQDN (localhost. == localhost)
        val normalized = host.trimEnd('.')
        if (normalized.isEmpty()) return UrlValidationResult.Invalid("empty host")

        if (normalized == "localhost" || normalized.endsWith(".local")) {
            return UrlValidationResult.Invalid("local host")
        }

        if (isPrivateOrLocalIpv6(normalized)) {
            return UrlValidationResult.Invalid("private ipv6")
        }

        if (isPrivateIpv4Literal(normalized)) {
            return UrlValidationResult.Invalid("private ipv4")
        }

        return UrlValidationResult.Valid(url)
    }

    private fun isPrivateOrLocalIpv6(host: String): Boolean {
        // Bentuk IPv6 selalu mengandung ":", ini heuristik yang cukup aman
        if (!host.contains(':')) return false
        val lower = host.lowercase()
        // ::1 loopback, :: unspecified
        if (lower == "::1" || lower == "::") return true
        // fc00::/7 (unique local) -> prefix fc atau fd
        if (lower.startsWith("fc") || lower.startsWith("fd")) return true
        // fe80::/10 (link local)
        if (lower.startsWith("fe80")) return true
        return false
    }

    private fun isPrivateIpv4Literal(host: String): Boolean {
        // Hanya proses jika host berbentuk IPv4 literal (4 angka dipisah titik)
        val parts = host.split(".")
        if (parts.size != 4) return false
        val nums = parts.map { it.toIntOrNull() ?: return false }
        if (nums.any { it !in 0..255 }) return false

        val (a, b, _, _) = nums
        // 10.0.0.0/8
        if (a == 10) return true
        // 172.16.0.0/12
        if (a == 172 && b in 16..31) return true
        // 192.168.0.0/16
        if (a == 192 && b == 168) return true
        // 127.0.0.0/8 loopback
        if (a == 127) return true
        // 169.254.0.0/16 link local
        if (a == 169 && b == 254) return true
        // 0.0.0.0/8 unspecified
        if (a == 0) return true
        return false
    }
}
