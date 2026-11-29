package com.soulbrowser.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class ReaderArticle(val title: String, val host: String, val paragraphs: List<String>)

internal object SafeHttpFetcher {
    private const val UA = "Mozilla/5.0 (Android 15; Mobile; rv:150.0) Gecko/150.0 Firefox/150.0"

    fun fetchHtml(startUrl: String, maxBytes: Int = 2_000_000, timeoutMs: Int = 6000): String? {
        var currentUrl = startUrl
        repeat(6) {
            val parsed = runCatching { URI(currentUrl) }.getOrNull() ?: return null
            val scheme = parsed.scheme?.lowercase()
            if ((scheme != "http" && scheme != "https") || parsed.host.isNullOrBlank()) return null

            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotBlank() }
                        ?: return null
                    currentUrl = runCatching { URI(currentUrl).resolve(location).toString() }.getOrNull()
                        ?: return null
                    return@repeat
                }
                if (code !in 200..299) return null
                return conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.readText().take(maxBytes)
                }
            } finally {
                conn.disconnect()
            }
        }
        return null
    }
}

object ReaderModeExtractor {
    private fun unescapeHtml(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")

    fun extractFromHtml(sourceLabel: String, html: String): ReaderArticle? {
        val rawTitle = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim()
        val host = extractDisplayHost(sourceLabel).ifBlank { sourceLabel }
        val title = rawTitle?.let(::unescapeHtml)?.ifBlank { null } ?: host
        val cleaned = html.replace(
            Regex("<(script|style|nav|footer|header|aside|noscript)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
            ""
        )
        val paragraphs = Regex("<p[^>]*>(.*?)</p>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(cleaned)
            .map {
                unescapeHtml(
                    it.groupValues[1].replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ").trim()
                )
            }
            .filter { it.length >= 40 }
            .toList()
        return if (paragraphs.isEmpty()) null else ReaderArticle(title, host, paragraphs)
    }

    suspend fun fetchAndExtract(url: String): ReaderArticle? = withContext(Dispatchers.IO) {
        runCatching {
            val html = SafeHttpFetcher.fetchHtml(url, maxBytes = 2_000_000, timeoutMs = 6000)
                ?: return@withContext null
            extractFromHtml(url, html)
        }.getOrNull()
    }
}
