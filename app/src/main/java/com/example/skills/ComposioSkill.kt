package com.example.skills

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface ComposioAction {
    data class Email(val to: String, val subject: String, val body: String) : ComposioAction
    data class Calendar(val title: String, val location: String, val description: String) : ComposioAction
    data class Share(val title: String, val text: String) : ComposioAction
    data class OpenUrl(val label: String, val url: String) : ComposioAction
}

data class GitHubRepoSnapshot(
    val fullName: String,
    val description: String,
    val stars: Int,
    val forks: Int,
    val language: String,
    val htmlUrl: String,
    val topics: List<String>
)

data class ComposioConnectedAccount(
    val id: String,
    val appName: String,
    val status: String
)

/**
 * Inspired by ComposioHQ/composio:
 * Connects SRS AI to external toolkits and real Android action connectors:
 * - Public GitHub Repo Inspector (REST API)
 * - Gmail / Email Compose Connector (ACTION_SENDTO)
 * - Google Calendar Event Connector (CalendarContract ACTION_INSERT)
 * - System Share & URL Connectors
 * - Optional Composio Cloud API Account Sync (x-api-key)
 */
object ComposioSkill {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val githubUrlRegex = Regex("""https?://github\.com/([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+)""")

    fun extractGitHubRepoSlugs(text: String): List<Pair<String, String>> {
        return githubUrlRegex.findAll(text)
            .map { match ->
                val owner = match.groupValues[1]
                val repo = match.groupValues[2].removeSuffix(".git").trimEnd('/', '.', ',', '!', '?')
                owner to repo
            }
            .distinct()
            .take(2)
            .toList()
    }

    suspend fun fetchGitHubRepo(owner: String, repo: String): Result<GitHubRepoSnapshot> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$owner/$repo")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "SRS-AI-Android")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("GitHub API returned HTTP ${resp.code}"))
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val topicsArr = json.optJSONArray("topics") ?: JSONArray()
                val topics = (0 until topicsArr.length()).mapNotNull { topicsArr.optString(it).takeIf(String::isNotBlank) }
                Result.success(
                    GitHubRepoSnapshot(
                        fullName = json.optString("full_name", "$owner/$repo"),
                        description = json.optString("description", "").ifBlank { "No description." },
                        stars = json.optInt("stargazers_count", 0),
                        forks = json.optInt("forks_count", 0),
                        language = json.optString("language", "Unknown").ifBlank { "Mixed" },
                        htmlUrl = json.optString("html_url", "https://github.com/$owner/$repo"),
                        topics = topics.take(8)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchGitHubRepos(query: String): Result<List<GitHubRepoSnapshot>> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim().take(120), "UTF-8")
            val req = Request.Builder()
                .url("https://api.github.com/search/repositories?q=$encoded&per_page=3")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "SRS-AI-Android")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("GitHub search failed: HTTP ${resp.code}"))
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                val items = root.optJSONArray("items") ?: JSONArray()
                val out = mutableListOf<GitHubRepoSnapshot>()
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    out.add(
                        GitHubRepoSnapshot(
                            fullName = item.optString("full_name"),
                            description = item.optString("description", ""),
                            stars = item.optInt("stargazers_count", 0),
                            forks = item.optInt("forks_count", 0),
                            language = item.optString("language", "Unknown"),
                            htmlUrl = item.optString("html_url"),
                            topics = emptyList()
                        )
                    )
                }
                Result.success(out)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchComposioConnectedAccounts(apiKey: String): Result<List<ComposioConnectedAccount>> =
        withContext(Dispatchers.IO) {
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Composio API key is empty."))
            }
            try {
                val req = Request.Builder()
                    .url("https://backend.composio.dev/api/v1/connectedAccounts")
                    .header("x-api-key", trimmed)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Composio API returned HTTP ${resp.code}")
                        )
                    }
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val arr = root.optJSONArray("items") ?: JSONArray()
                    val accounts = mutableListOf<ComposioConnectedAccount>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        accounts.add(
                            ComposioConnectedAccount(
                                id = obj.optString("id"),
                                appName = obj.optString("appName", obj.optString("appUniqueId", "App")),
                                status = obj.optString("status", "ACTIVE")
                            )
                        )
                    }
                    Result.success(accounts)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun parseActions(content: String): List<ComposioAction> {
        val regex = Regex("""\[\[COMPOSIO_ACTION:\s*([^|\]]+)\|([^\]]+)\]\]""")
        return regex.findAll(content).mapNotNull { match ->
            val type = match.groupValues[1].trim().uppercase()
            val rawParams = match.groupValues[2]
            val params = parseKeyValues(rawParams)
            when (type) {
                "EMAIL", "GMAIL" -> ComposioAction.Email(
                    to = params["to"].orEmpty(),
                    subject = params["subject"].orEmpty(),
                    body = params["body"].orEmpty()
                )
                "CALENDAR" -> ComposioAction.Calendar(
                    title = params["title"].orEmpty().ifBlank { "Meeting" },
                    location = params["location"].orEmpty(),
                    description = params["description"].orEmpty()
                )
                "SHARE" -> ComposioAction.Share(
                    title = params["title"].orEmpty().ifBlank { "SRS AI Note" },
                    text = params["text"].orEmpty()
                )
                "OPEN_URL", "URL" -> {
                    val url = params["url"].orEmpty()
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        ComposioAction.OpenUrl(
                            label = params["label"].orEmpty().ifBlank { url },
                            url = url
                        )
                    } else null
                }
                else -> null
            }
        }.toList()
    }

    fun stripActionTags(content: String): String {
        return content.replace(Regex("""\[\[COMPOSIO_ACTION:[^\]]*\]\]"""), "").trimEnd()
    }

    fun executeAction(
        context: Context,
        action: ComposioAction,
        onOpenUrl: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            when (action) {
                is ComposioAction.Email -> {
                    val uri = Uri.parse(
                        "mailto:${Uri.encode(action.to)}?subject=${Uri.encode(action.subject)}&body=${Uri.encode(action.body)}"
                    )
                    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(Intent.createChooser(intent, "Send Email"))
                }
                is ComposioAction.Calendar -> {
                    val intent = Intent(Intent.ACTION_INSERT).apply {
                        data = CalendarContract.Events.CONTENT_URI
                        putExtra(CalendarContract.Events.TITLE, action.title)
                        putExtra(CalendarContract.Events.EVENT_LOCATION, action.location)
                        putExtra(CalendarContract.Events.DESCRIPTION, action.description)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
                is ComposioAction.Share -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, action.title)
                        putExtra(Intent.EXTRA_TEXT, action.text)
                    }
                    context.startActivity(Intent.createChooser(intent, action.title))
                }
                is ComposioAction.OpenUrl -> {
                    onOpenUrl(action.url)
                }
            }
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "No compatible app found for this action.")
        }
    }

    private fun parseKeyValues(raw: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        raw.split("|").forEach { segment ->
            val idx = segment.indexOf('=')
            if (idx > 0) {
                val key = segment.substring(0, idx).trim().lowercase()
                val value = segment.substring(idx + 1).trim()
                map[key] = value
            }
        }
        return map
    }
}
