package com.example.skills

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

data class BrowserInteractiveElement(
    val index: Int,
    val tag: String,
    val label: String,
    val target: String
)

data class WebPageSnapshot(
    val url: String,
    val title: String,
    val textContent: String,
    val links: List<String>,
    val interactiveElements: List<BrowserInteractiveElement> = emptyList()
)

object WebBrowserSkill {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val urlRegex = Regex("""https?://[^\s<>"')\]]+""", RegexOption.IGNORE_CASE)

    fun extractUrls(text: String): List<String> {
        return urlRegex.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', '!', '?') }
            .distinct()
            .take(2)
            .toList()
    }

    suspend fun fetchPage(rawUrl: String): Result<WebPageSnapshot> = withContext(Dispatchers.IO) {
        try {
            val trimmed = rawUrl.trim()
            val normalizedUrl = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                trimmed
            } else {
                "https://$trimmed"
            }

            val uri = URI(normalizedUrl)
            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme != "http" && scheme != "https") {
                return@withContext Result.failure(IllegalArgumentException("Only http/https URLs are supported."))
            }

            val host = uri.host?.lowercase()?.trim().orEmpty()
            if (host.isEmpty() || isPrivateOrLocalHost(host)) {
                return@withContext Result.failure(IllegalArgumentException("Blocked private or invalid host: $host"))
            }

            val request = Request.Builder()
                .url(normalizedUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml,text/plain;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Web request failed with HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Webpage returned empty content."))
                }

                Result.success(parseHtmlToSnapshot(normalizedUrl, host, body))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Parses HTML into clean text, links, and Browser-Use indexed interactive controls ([0], [1], ...).
     */
    fun parseHtmlToSnapshot(url: String, fallbackHost: String, html: String): WebPageSnapshot {
        val title = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.let(::cleanHtmlEntities)?.trim().orEmpty()
            .ifEmpty { fallbackHost }

        val links = Regex("""href=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.groupValues[1] }
            .distinct()
            .take(10)
            .toList()

        val interactive = mutableListOf<BrowserInteractiveElement>()
        var idx = 0

        Regex("""<button[^>]*>([\s\S]*?)</button>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .take(10)
            .forEach { m ->
                val text = cleanHtmlEntities(m.groupValues[1].replace(Regex("<[^>]+>"), " ")).trim()
                if (text.isNotEmpty()) {
                    interactive.add(BrowserInteractiveElement(idx++, "button", text.take(60), "click_button"))
                }
            }

        Regex("""<input([^>]*)>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .take(10)
            .forEach { m ->
                val attrs = m.groupValues[1]
                val name = Regex("""(?:placeholder|name|aria-label|type)=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(attrs)?.groupValues?.get(1).orEmpty().ifBlank { "input" }
                interactive.add(BrowserInteractiveElement(idx++, "input", cleanHtmlEntities(name).take(60), "input_text"))
            }

        Regex("""<a[^>]*href=["']([^"']+)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .take(10)
            .forEach { m ->
                val href = m.groupValues[1].trim()
                val text = cleanHtmlEntities(m.groupValues[2].replace(Regex("<[^>]+>"), " ")).trim()
                if (text.isNotEmpty() && !href.startsWith("#")) {
                    interactive.add(BrowserInteractiveElement(idx++, "a", text.take(50), href.take(120)))
                }
            }

        val stripped = html
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<noscript[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<svg[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<(br|p|div|li|h[1-6]|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")

        val cleaned = cleanHtmlEntities(stripped)
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .take(6000)

        return WebPageSnapshot(
            url = url,
            title = title,
            textContent = cleaned,
            links = links,
            interactiveElements = interactive
        )
    }

    private fun isPrivateOrLocalHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return true
        }
        return try {
            val addresses = InetAddress.getAllByName(host)
            addresses.any { addr ->
                addr.isAnyLocalAddress ||
                    addr.isLoopbackAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isMulticastAddress
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun cleanHtmlEntities(input: String): String {
        return input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("[ \\t]+"), " ")
    }
}
