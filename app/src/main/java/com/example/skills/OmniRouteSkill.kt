package com.example.skills

import com.example.data.model.ChatMessage
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class OmniRouteStatus(
    val normalizedChatUrl: String,
    val discoveredModels: List<String>
)

/**
 * Integration utilities for cheaper-inference/OmniRoute OpenAI-compatible AI Gateway.
 */
object OmniRouteSkill {

    const val DEFAULT_BASE_URL = "http://localhost:20128/v1"

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val mapAdapter by lazy {
        moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun normalizeChatCompletionsUrl(rawUrl: String): String {
        val base = rawUrl.trim().ifEmpty { DEFAULT_BASE_URL }.trimEnd('/')
        return when {
            base.endsWith("/chat/completions", ignoreCase = true) -> base
            base.endsWith("/v1", ignoreCase = true) -> "$base/chat/completions"
            else -> "$base/v1/chat/completions"
        }
    }

    fun normalizeModelsUrl(rawUrl: String): String {
        val chatUrl = normalizeChatCompletionsUrl(rawUrl)
        return chatUrl.removeSuffix("/chat/completions") + "/models"
    }

    fun parseModelsResponse(rawJson: String): List<String> {
        return try {
            val root = mapAdapter.fromJson(rawJson) ?: return emptyList()
            val data = root["data"] as? List<*> ?: return emptyList()
            data.mapNotNull { item ->
                val obj = item as? Map<*, *>
                (obj?.get("id") as? String)?.trim()?.takeIf { it.isNotEmpty() }
            }.distinct().take(40)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun verifyGateway(rawUrl: String, apiKey: String): Result<OmniRouteStatus> =
        withContext(Dispatchers.IO) {
            try {
                val chatUrl = normalizeChatCompletionsUrl(rawUrl)
                val modelsUrl = normalizeModelsUrl(rawUrl)
                val reqBuilder = Request.Builder()
                    .url(modelsUrl)
                    .header("Accept", "application/json")
                if (apiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("OmniRoute /models returned HTTP ${resp.code}")
                        )
                    }
                    val body = resp.body?.string().orEmpty()
                    val models = parseModelsResponse(body)
                    Result.success(
                        OmniRouteStatus(
                            normalizedChatUrl = chatUrl,
                            discoveredModels = models
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Lightweight token-saving compression inspired by OmniRoute context compression:
     * collapses excessive blank lines/whitespace in older history turns.
     */
    fun compressHistory(history: List<ChatMessage>): List<ChatMessage> {
        return history.mapIndexed { index, msg ->
            if (index >= history.size - 4) {
                msg
            } else {
                val compacted = msg.content
                    .replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                    .take(1200)
                msg.copy(content = compacted)
            }
        }
    }
}
