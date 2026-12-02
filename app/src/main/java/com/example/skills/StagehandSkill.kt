package com.example.skills

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

data class StagehandElement(
    val tag: String,
    val role: String,
    val label: String,
    val selectorHint: String
)

data class StagehandObservation(
    val url: String,
    val title: String,
    val metaDescription: String,
    val headings: List<String>,
    val interactiveElements: List<StagehandElement>,
    val extractedText: String
)

/**
 * Inspired by browserbase/stagehand:
 * Provides structured AI-ready web page observation (`observe`), DOM schema extraction (`extract`),
 * and live in-WebView interactive element inspection (`act`).
 */
object StagehandSkill {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun isStagehandRequested(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return lower.contains("stagehand") ||
            lower.contains("observe") ||
            lower.contains("extract") ||
            lower.contains("dom") ||
            lower.contains("buttons") ||
            lower.contains("forms") ||
            lower.contains("selector") ||
            lower.contains("বাটন") ||
            lower.contains("ফর্ম")
    }

    suspend fun observeUrl(rawUrl: String): Result<StagehandObservation> = withContext(Dispatchers.IO) {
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
                .header("Accept", "text/html,application/xhtml+xml")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Stagehand fetch failed: HTTP ${response.code}"))
                }
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty HTML document."))
                }
                Result.success(parseHtmlObservation(normalizedUrl, host, html))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseHtmlObservation(url: String, fallbackTitle: String, html: String): StagehandObservation {
        val title = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.let(::stripTagsAndEntities)?.trim()
            .orEmpty().ifEmpty { fallbackTitle }

        val metaDesc = Regex(
            """<meta[^>]+name=["']description["'][^>]+content=["']([^"']*)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1)?.let(::decodeEntities)?.trim().orEmpty()

        val headings = Regex("""<h[1-3][^>]*>([\s\S]*?)</h[1-3]>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { stripTagsAndEntities(it.groupValues[1]).trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
            .toList()

        val elements = mutableListOf<StagehandElement>()

        // Buttons
        Regex("""<button([^>]*)>([\s\S]*?)</button>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .take(10)
            .forEach { m ->
                val attrs = m.groupValues[1]
                val label = stripTagsAndEntities(m.groupValues[2]).ifBlank {
                    extractAttr(attrs, "aria-label").ifBlank { "Button" }
                }
                val id = extractAttr(attrs, "id")
                val hint = if (id.isNotEmpty()) "#$id" else "button"
                elements.add(StagehandElement("button", "clickable", label.take(60), hint))
            }

        // Inputs & Forms
        Regex("""<input([^>]*)>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .take(10)
            .forEach { m ->
                val attrs = m.groupValues[1]
                val type = extractAttr(attrs, "type").ifBlank { "text" }
                if (type.equals("hidden", true)) return@forEach
                val label = extractAttr(attrs, "placeholder")
                    .ifBlank { extractAttr(attrs, "aria-label") }
                    .ifBlank { extractAttr(attrs, "name") }
                    .ifBlank { type }
                val id = extractAttr(attrs, "id")
                val name = extractAttr(attrs, "name")
                val hint = when {
                    id.isNotEmpty() -> "#$id"
                    name.isNotEmpty() -> "input[name='$name']"
                    else -> "input[type='$type']"
                }
                elements.add(StagehandElement("input", type, label.take(60), hint))
            }

        // Primary Links
        Regex("""<a([^>]+href=["'][^"']+["'][^>]*)>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .take(12)
            .forEach { m ->
                val attrs = m.groupValues[1]
                val label = stripTagsAndEntities(m.groupValues[2]).trim()
                val href = extractAttr(attrs, "href")
                if (label.isNotBlank() && href.isNotBlank() && !href.startsWith("javascript:", true)) {
                    elements.add(StagehandElement("a", "navigation", label.take(60), href.take(120)))
                }
            }

        val cleanedText = html
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<noscript[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<svg[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<(br|p|div|li|h[1-6]|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .let(::stripTagsAndEntities)
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .take(4500)

        return StagehandObservation(
            url = url,
            title = title,
            metaDescription = metaDesc,
            headings = headings,
            interactiveElements = elements.take(25),
            extractedText = cleanedText
        )
    }

    /**
     * Live DOM observation script executed inside WebAndCodePreviewDialog's WebView
     * to extract live interactive buttons, inputs, forms, and links (Stagehand `observe()`).
     */
    fun buildDomObserverScript(): String = """
        (function() {
            var els = Array.prototype.slice.call(
                document.querySelectorAll('a[href], button, input:not([type="hidden"]), select, textarea')
            );
            var seen = {};
            var items = [];
            for (var i = 0; i < els.length && items.length < 18; i++) {
                var el = els[i];
                var text = (el.innerText || el.value || el.getAttribute('placeholder') || el.getAttribute('aria-label') || el.getAttribute('name') || el.tagName).trim().replace(/\s+/g, ' ');
                if (!text) continue;
                var key = el.tagName + ':' + text.slice(0, 40);
                if (seen[key]) continue;
                seen[key] = true;
                var hint = el.id ? ('#' + el.id) : (el.tagName.toLowerCase() + (el.getAttribute('name') ? '[name="' + el.getAttribute('name') + '"]' : ''));
                items.push({
                    tag: el.tagName.toLowerCase(),
                    label: text.slice(0, 55),
                    hint: hint,
                    href: el.getAttribute('href') || ''
                });
            }
            return JSON.stringify({
                title: document.title || '',
                url: location.href,
                headings: Array.prototype.slice.call(document.querySelectorAll('h1,h2')).slice(0, 6).map(function(h){ return h.innerText.trim(); }).filter(Boolean),
                elements: items
            });
        })();
    """.trimIndent()

    private fun extractAttr(attrs: String, name: String): String {
        val r = Regex("""$name=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        return r.find(attrs)?.groupValues?.get(1)?.let(::decodeEntities)?.trim().orEmpty()
    }

    private fun stripTagsAndEntities(input: String): String {
        return decodeEntities(input.replace(Regex("<[^>]+>"), " "))
            .replace(Regex("[ \\t]+"), " ")
            .trim()
    }

    private fun decodeEntities(input: String): String {
        return input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
    }

    private fun isPrivateOrLocalHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return true
        }
        return try {
            InetAddress.getAllByName(host).any { addr ->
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
}
