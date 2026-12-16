package com.example.downloader.scraper

/**
 * Kontrak untuk JS engine yang menjalankan bundle scraper.
 *
 * Implementasi konkret [RhinoScraperEngine] tersedia di paket ini.
 *
 * Bundle harus mendefinisikan fungsi global `scrape(url)` yang menerima URL
 * dan mengembalikan JSON string sesuai schema MediaResponse:
 *   {"status":"ok", "title":..., "thumbnail":..., "downloads":[...]}
 * atau
 *   {"status":"error", "reason":"..."}
 *
 * Engine wajib menyediakan fungsi global `nativeFetch(url, headers)` yang
 * memanggil [NativeFetch] dan mengembalikan objek JavaScript:
 *   { status: number, body: string, headers: { ... } }
 * Parameter `headers` bersifat opsional (objek JavaScript berisi key-value string).
 *
 * Contoh bundle:
 *   function scrape(url) {
 *     var resp = nativeFetch("https://api.example.com/data", {});
 *     var data = JSON.parse(resp.body);
 *     return JSON.stringify({ status: "ok", title: data.title });
 *   }
 */
interface ScraperEngine {
    suspend fun runBundle(bundleJs: String, url: String): String
}
