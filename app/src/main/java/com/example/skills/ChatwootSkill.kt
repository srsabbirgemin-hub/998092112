package com.example.skills

import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class ChatwootConfig(
    val baseUrl: String = "",
    val accountId: String = "",
    val apiToken: String = ""
)

data class ChatwootConversation(
    val id: Long,
    val contactName: String,
    val inboxName: String,
    val status: String,
    val lastMessage: String,
    val unreadCount: Int
)

/**
 * Inspired by chatwoot/chatwoot:
 * Connects SRS AI to real Chatwoot REST API v1 inboxes for fetching open customer
 * support conversations, drafting AI replies, and posting outgoing responses.
 */
object ChatwootSkill {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    suspend fun fetchOpenConversations(config: ChatwootConfig): Result<List<ChatwootConversation>> =
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(config.baseUrl)
            val accountId = config.accountId.trim()
            val token = config.apiToken.trim()
            if (base.isEmpty() || accountId.isEmpty() || token.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Chatwoot URL, Account ID, and API Token are required.")
                )
            }
            if (!base.startsWith("https://") && !base.startsWith("http://")) {
                return@withContext Result.failure(IllegalArgumentException("Invalid Chatwoot Base URL."))
            }

            try {
                val url = "$base/api/v1/accounts/$accountId/conversations?status=open"
                val request = Request.Builder()
                    .url(url)
                    .header("api_access_token", token)
                    .header("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Chatwoot API returned HTTP ${response.code}")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    Result.success(parseConversationsResponse(body))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun postReply(
        config: ChatwootConfig,
        conversationId: Long,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(config.baseUrl)
        val accountId = config.accountId.trim()
        val token = config.apiToken.trim()
        val content = message.trim()
        if (base.isEmpty() || accountId.isEmpty() || token.isEmpty() || content.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing Chatwoot credentials or empty reply."))
        }

        try {
            val url = "$base/api/v1/accounts/$accountId/conversations/$conversationId/messages"
            val payloadJson = moshi.adapter(Map::class.java).toJson(
                mapOf(
                    "content" to content,
                    "message_type" to "outgoing",
                    "private" to false
                )
            )
            val request = Request.Builder()
                .url(url)
                .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("api_access_token", token)
                .header("Content-Type", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Chatwoot reply failed: HTTP ${response.code}")
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseConversationsResponse(rawJson: String): List<ChatwootConversation> {
        val root = moshi.adapter(Any::class.java).fromJson(rawJson) as? Map<*, *> ?: return emptyList()
        val dataObj = (root["data"] as? Map<*, *>) ?: root
        val payloadArr = (dataObj["payload"] as? List<*>) ?: return emptyList()
        val out = mutableListOf<ChatwootConversation>()
        for (item in payloadArr) {
            val conv = item as? Map<*, *> ?: continue
            val id = (conv["id"] as? Number)?.toLong() ?: continue
            if (id <= 0L) continue
            val meta = conv["meta"] as? Map<*, *>
            val sender = meta?.get("sender") as? Map<*, *>
            val contactName = sender?.get("name")?.toString()?.takeIf { it.isNotBlank() } ?: "Customer #$id"
            val channel = meta?.get("channel")?.toString()?.removePrefix("Channel::")?.ifBlank { "Inbox" } ?: "Inbox"
            val status = conv["status"]?.toString() ?: "open"
            val unread = (conv["unread_count"] as? Number)?.toInt() ?: 0
            val messages = conv["messages"] as? List<*>
            val lastMsgObj = messages?.lastOrNull() as? Map<*, *>
            val lastMessage = lastMsgObj?.get("content")?.toString().orEmpty()
                .ifBlank { conv["last_non_activity_message"]?.toString().orEmpty() }

            out.add(
                ChatwootConversation(
                    id = id,
                    contactName = contactName,
                    inboxName = channel,
                    status = status,
                    lastMessage = lastMessage.take(240),
                    unreadCount = unread
                )
            )
        }
        return out
    }
}
