package com.example.skills

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WikipediaSnapshot(
    val title: String,
    val description: String,
    val extract: String,
    val url: String,
    val languageCode: String
)

object WikipediaLiveSkill {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val mapAdapter by lazy {
        moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
    }
    private val listAdapter by lazy {
        moshi.adapter<List<Any?>>(
            Types.newParameterizedType(List::class.java, Any::class.java)
        )
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val explicitPrefixRegex = Regex(
        pattern = """^(?:wiki|wikipedia|উইকি|উইকিপিডিয়া|উইকিপিডিয়া)\s*[:\-–]\s*(.+)$""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun extractExplicitQuery(prompt: String): String? {
        val match = explicitPrefixRegex.find(prompt.trim()) ?: return null
        return match.groupValues.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    suspend fun searchAndFetchSummary(
        query: String,
        preferBengali: Boolean
    ): Result<WikipediaSnapshot> = withContext(Dispatchers.IO) {
        val cleaned = query.trim().take(120)
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Empty Wikipedia query"))
        }

        val hasBengaliChars = cleaned.any { it in '\u0980'..'\u09FF' }
        val langOrder = if (hasBengaliChars || preferBengali) listOf("bn", "en") else listOf("en", "bn")

        var lastError: Throwable? = null
        for (lang in langOrder) {
            val res = fetchForLanguage(cleaned, lang)
            if (res.isSuccess) return@withContext res
            lastError = res.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("No Wikipedia summary found"))
    }

    private fun fetchForLanguage(query: String, lang: String): Result<WikipediaSnapshot> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=1&namespace=0&format=json"
            val searchReq = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "SRSAiAndroidApp/1.0")
                .build()

            val bestTitle = client.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Wikipedia search HTTP ${resp.code}"))
                }
                val body = resp.body?.string().orEmpty()
                parseOpenSearchTopTitle(body)
            } ?: query

            val slug = URLEncoder.encode(bestTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug"
            val summaryReq = Request.Builder()
                .url(summaryUrl)
                .header("User-Agent", "SRSAiAndroidApp/1.0")
                .header("Accept", "application/json")
                .build()

            client.newCall(summaryReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Wikipedia summary HTTP ${resp.code}"))
                }
                val body = resp.body?.string().orEmpty()
                val snapshot = parseSummaryJson(body, lang)
                    ?: return Result.failure(IllegalStateException("Empty Wikipedia extract"))
                Result.success(snapshot)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseOpenSearchTopTitle(rawJson: String): String? {
        return try {
            val arr = listAdapter.fromJson(rawJson) ?: return null
            val titles = arr.getOrNull(1) as? List<*> ?: return null
            (titles.firstOrNull() as? String)?.trim()?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun parseSummaryJson(rawJson: String, lang: String): WikipediaSnapshot? {
        return try {
            val obj = mapAdapter.fromJson(rawJson) ?: return null
            val title = (obj["title"] as? String)?.trim().orEmpty()
            val extract = (obj["extract"] as? String)?.trim().orEmpty()
            if (title.isEmpty() || extract.isEmpty()) return null
            val description = (obj["description"] as? String)?.trim().orEmpty()
            val contentUrls = obj["content_urls"] as? Map<*, *>
            val desktop = contentUrls?.get("desktop") as? Map<*, *>
            val pageUrl = (desktop?.get("page") as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: "https://$lang.wikipedia.org"
            WikipediaSnapshot(
                title = title,
                description = description,
                extract = extract.take(2500),
                url = pageUrl,
                languageCode = lang
            )
        } catch (_: Exception) {
            null
        }
    }
}
