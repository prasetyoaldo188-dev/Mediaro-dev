package com.example.downloader.scraper

/**
 * Kontrak untuk memuat bundle JavaScript per provider.
 * Implementasi default: [AssetsBundleLoader] (baca dari assets/scraper/<id>.js).
 * Implementasi lanjutan: cache/OTA update bisa ditambahkan tanpa mengubah provider.
 */
interface BundleLoader {
    /**
     * @param providerId nama provider tanpa suffix, mis. "tiktok"
     * @return isi bundle JS, atau null jika bundle tidak ditemukan
     */
    suspend fun load(providerId: String): String?
}
