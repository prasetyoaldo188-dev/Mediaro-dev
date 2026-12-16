package com.example.downloader.scraper

/**
 * Contract for the JS engine that runs scraper bundles.
 *
 * A concrete implementation (QuickJS / Rhino / etc.) comes in a later phase.
 *
 * Bundles must define a global `scrape(url)` function that takes a URL and
 * returns a JSON string matching the MediaResponse schema:
 *   {"status":"ok", "title":..., "thumbnail":..., "downloads":[...]}
 * or
 *   {"status":"error", "reason":"..."}
 *
 * The engine must expose a global `nativeFetch(url, headersJson)` function that
 * calls [NativeFetch] and returns a JSON string:
 *   {"status":200, "body":"...", "headers":{...}}
 */
interface ScraperEngine {
    suspend fun runBundle(bundleJs: String, url: String): String
}
