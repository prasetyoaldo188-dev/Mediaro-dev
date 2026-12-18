package com.example.downloader.scraper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.mozilla.javascript.BaseFunction
import org.mozilla.javascript.Context
import org.mozilla.javascript.Function
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject

class RhinoScraperEngine(
    private val nativeFetch: NativeFetch
) : ScraperEngine {

    override suspend fun runBundle(bundleJs: String, url: String): String =
        withContext(Dispatchers.IO) {
            val cx = Context.enter()
            try {
                // Wajib untuk Android: Android ART tidak mendukung bytecode generation Rhino
                cx.optimizationLevel = -1
                cx.languageVersion = Context.VERSION_ES6

                val scope = cx.initStandardObjects()
                scope.put("nativeFetch", scope, buildNativeFetch(cx, scope))

                cx.evaluateString(scope, bundleJs, "bundle", 1, null)

                val scrape = scope.get("scrape", scope)
                if (scrape !is Function) {
                    return@withContext errorJson("bundle does not define scrape(url)")
                }

                val result = scrape.call(cx, scope, scope, arrayOf(url))
                Context.toString(result)
            } catch (e: Exception) {
                errorJson(e.message ?: "unknown error")
            } finally {
                Context.exit()
            }
        }

    private fun buildNativeFetch(cx: Context, scope: Scriptable): BaseFunction {
        return object : BaseFunction() {
            override fun call(
                cx: Context,
                scope: Scriptable,
                thisObj: Scriptable,
                args: Array<Any>
            ): Any {
                val url = Context.toString(args.getOrNull(0))
                val headers = extractHeaders(args.getOrNull(1))
                val result = runBlocking { nativeFetch.get(url, headers) }

                val obj = cx.newObject(scope)
                ScriptableObject.putProperty(obj, "status", result.status)
                ScriptableObject.putProperty(obj, "body", result.body)
                val headersObj = cx.newObject(scope)
                result.headers.forEach { (k, v) ->
                    ScriptableObject.putProperty(headersObj, k, v)
                }
                ScriptableObject.putProperty(obj, "headers", headersObj)
                ScriptableObject.putProperty(obj, "finalUrl", result.finalUrl)

                return obj
            }
        }
    }

    private fun extractHeaders(arg: Any?): Map<String, String> {
        if (arg !is Scriptable) return emptyMap()
        val map = mutableMapOf<String, String>()
        for (id in arg.ids) {
            val key = Context.toString(id)
            val value = arg.get(key, arg)
            map[key] = Context.toString(value)
        }
        return map
    }

    private fun errorJson(reason: String): String {
        val escaped = reason
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
        return """{"status":"error","reason":"$escaped"}"""
    }
}
