package com.example.agent

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MessagingPlatform
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "ReplyBridge"
private const val TOKEN_TTL_MS = 4 * 60 * 60 * 1000L

data class NotificationReplyToken(
    val senderKey: String,
    val platform: MessagingPlatform,
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
    val capturedAt: Long = System.currentTimeMillis()
)

data class LiveKitTokenInfo(
    val serverUrl: String,
    val roomName: String,
    val token: String,
    val identity: String
)

object AuthorizedReplyBridge {

    private val moshi: Moshi by lazy {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val activeReplyTokens = ConcurrentHashMap<String, NotificationReplyToken>()

    fun registerNotificationReplyToken(token: NotificationReplyToken) {
        pruneExpiredTokens()
        activeReplyTokens[token.senderKey] = token
    }

    fun hasActiveReplyToken(senderKey: String): Boolean {
        val token = activeReplyTokens[senderKey] ?: return false
        val valid = System.currentTimeMillis() - token.capturedAt <= TOKEN_TTL_MS
        if (!valid) activeReplyTokens.remove(senderKey)
        return valid
    }

    fun pruneExpiredTokens(now: Long = System.currentTimeMillis()) {
        val iterator = activeReplyTokens.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value.capturedAt > TOKEN_TTL_MS) {
                iterator.remove()
            }
        }
    }

    /**
     * Dispatches a reply strictly through authorized platform channels or an active
     * Android notification RemoteInput captured with user permission.
     * Never fakes success when delivery fails or authorization is unavailable.
     */
    suspend fun dispatchAuthorizedReply(
        context: Context,
        platform: MessagingPlatform,
        senderKey: String,
        replyText: String,
        keys: LocalProviderKeys
    ): Result<String> {
        val cleanReply = replyText.trim()
        if (cleanReply.isEmpty()) {
            return Result.failure(IllegalArgumentException("Reply text cannot be empty."))
        }

        // 1. Prefer official APIs where configured and supported
        if (platform == MessagingPlatform.TELEGRAM && keys.telegramBotToken.isNotBlank()) {
            val chatId = extractTelegramChatId(senderKey)
            if (chatId != null) {
                val apiResult = sendViaTelegramBotApi(keys.telegramBotToken, chatId, cleanReply)
                if (apiResult.isSuccess) return apiResult
            }
        }

        if (platform == MessagingPlatform.DISCORD &&
            (keys.discordBotToken.isNotBlank() || keys.discordChannelId.startsWith("https://"))
        ) {
            val target = extractDiscordTarget(senderKey).ifBlank { keys.discordChannelId.trim() }
            if (target.isNotBlank()) {
                val apiResult = sendViaDiscordApi(keys.discordBotToken, target, cleanReply)
                if (apiResult.isSuccess) return apiResult
            }
        }

        // 2. Fallback to authorized RemoteInput action captured from NotificationListenerService
        val remoteResult = sendViaRemoteInput(context, senderKey, cleanReply)
        if (remoteResult.isSuccess) {
            return remoteResult
        }

        // 3. Optional backend relay if configured by owner
        if (keys.backendBaseUrl.isNotBlank()) {
            val relayResult = sendViaBackendRelay(
                baseUrl = keys.backendBaseUrl,
                authToken = keys.backendAuthToken,
                platform = platform,
                senderKey = senderKey,
                replyText = cleanReply
            )
            if (relayResult.isSuccess) return relayResult
        }

        val reason = remoteResult.exceptionOrNull()?.message
            ?: "No authorized reply session or API token available for ${platform.displayName}."
        return Result.failure(IllegalStateException(reason))
    }

    suspend fun sendViaRemoteInput(
        context: Context,
        senderKey: String,
        replyText: String
    ): Result<String> = withContext(Dispatchers.Main) {
        pruneExpiredTokens()
        val token = activeReplyTokens[senderKey]
            ?: return@withContext Result.failure(
                IllegalStateException("No active notification reply action found for this sender. Open the chat or configure the official API.")
            )
        try {
            val fillInIntent = Intent()
            val bundle = Bundle().apply {
                putCharSequence(token.remoteInput.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(arrayOf(token.remoteInput), fillInIntent, bundle)
            token.pendingIntent.send(context.applicationContext, 0, fillInIntent)
            Result.success("Delivered via ${token.platform.displayName} authorized notification reply.")
        } catch (e: PendingIntent.CanceledException) {
            activeReplyTokens.remove(senderKey)
            Result.failure(IllegalStateException("Reply action expired (PendingIntent cancelled)."))
        } catch (e: Exception) {
            Log.e(TAG, "RemoteInput send failed", e)
            Result.failure(e)
        }
    }

    suspend fun sendViaTelegramBotApi(
        botToken: String,
        chatId: String,
        replyText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val cleanChatId = chatId.trim()
        if (cleanToken.isEmpty() || cleanChatId.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Telegram Bot Token or Chat ID is missing."))
        }
        try {
            val payloadMap = mapOf(
                "chat_id" to cleanChatId,
                "text" to replyText
            )
            val json = moshi.adapter(Map::class.java).toJson(payloadMap)
            val req = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/sendMessage")
                .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Telegram API HTTP ${resp.code}: ${body.take(180)}"))
                }
                val parsed = moshi.adapter(Map::class.java).fromJson(body)
                if (parsed?.get("ok") == true) {
                    Result.success("Delivered via Telegram Bot API.")
                } else {
                    Result.failure(IllegalStateException("Telegram API rejected message: ${body.take(180)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendViaDiscordApi(
        botToken: String,
        channelIdOrWebhookUrl: String,
        replyText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val target = channelIdOrWebhookUrl.trim()
        if (target.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Discord channel ID or webhook URL is required."))
        }
        try {
            val payloadJson = moshi.adapter(Map::class.java).toJson(mapOf("content" to replyText.take(2000)))
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val reqBuilder = Request.Builder()
            if (target.startsWith("https://discord.com/api/webhooks/") || target.startsWith("https://discordapp.com/api/webhooks/")) {
                reqBuilder.url(target).post(payloadJson.toRequestBody(mediaType))
            } else {
                val cleanToken = botToken.trim()
                if (cleanToken.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("Discord Bot Token is required."))
                }
                reqBuilder
                    .url("https://discord.com/api/v10/channels/$target/messages")
                    .header("Authorization", "Bot $cleanToken")
                    .post(payloadJson.toRequestBody(mediaType))
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success("Delivered via Discord API.")
                } else {
                    Result.failure(IllegalStateException("Discord API HTTP ${resp.code}: ${body.take(180)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendViaBackendRelay(
        baseUrl: String,
        authToken: String,
        platform: MessagingPlatform,
        senderKey: String,
        replyText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val normalizedBase = normalizeBaseUrl(baseUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid backend URL."))
        try {
            val endpoint = when (platform) {
                MessagingPlatform.TELEGRAM -> "$normalizedBase/api/dispatch/telegram"
                MessagingPlatform.DISCORD -> "$normalizedBase/api/dispatch/discord"
                else -> "$normalizedBase/api/dispatch/event"
            }
            val payload = mapOf(
                "platform" to platform.name,
                "sender_key" to senderKey,
                "text" to replyText
            )
            val reqBuilder = Request.Builder()
                .url(endpoint)
                .post(moshi.adapter(Map::class.java).toJson(payload).toRequestBody("application/json; charset=utf-8".toMediaType()))
            if (authToken.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${authToken.trim()}")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success("Dispatched via Backend Server ($endpoint).")
                } else {
                    Result.failure(IllegalStateException("Backend relay HTTP ${resp.code}: ${body.take(160)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pingBackendHealth(baseUrl: String, authToken: String): Result<String> = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid http(s) Backend URL."))
        try {
            val req = Request.Builder().url("$normalized/health").apply {
                if (authToken.isNotBlank()) header("Authorization", "Bearer ${authToken.trim()}")
            }.get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success("Backend online (HTTP ${resp.code}): ${body.take(120)}")
                } else {
                    Result.failure(IllegalStateException("Backend HTTP ${resp.code}: ${body.take(120)}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLiveKitToken(
        backendBaseUrl: String,
        authToken: String,
        roomName: String,
        identity: String
    ): Result<LiveKitTokenInfo> = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(backendBaseUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("Backend URL not configured."))
        try {
            val payload = moshi.adapter(Map::class.java).toJson(
                mapOf("room_name" to roomName, "identity" to identity)
            )
            val req = Request.Builder()
                .url("$normalized/api/voice/token")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .apply {
                    if (authToken.isNotBlank()) header("Authorization", "Bearer ${authToken.trim()}")
                }
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("LiveKit token HTTP ${resp.code}: ${body.take(150)}"))
                }
                val parsed = moshi.adapter(Map::class.java).fromJson(body)
                val token = parsed?.get("token")?.toString().orEmpty()
                val serverUrl = parsed?.get("livekit_url")?.toString().orEmpty()
                if (token.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Backend returned an empty LiveKit token."))
                }
                Result.success(
                    LiveKitTokenInfo(
                        serverUrl = serverUrl,
                        roomName = roomName,
                        token = token,
                        identity = identity
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncTelemetryToBackend(
        backendBaseUrl: String,
        authToken: String,
        eventType: String,
        data: Map<String, Any?>
    ) = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(backendBaseUrl) ?: return@withContext
        try {
            val payload = moshi.adapter(Map::class.java).toJson(
                mapOf("event_type" to eventType, "payload" to data)
            )
            val req = Request.Builder()
                .url("$normalized/api/events")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .apply {
                    if (authToken.isNotBlank()) header("Authorization", "Bearer ${authToken.trim()}")
                }
                .build()
            httpClient.newCall(req).execute().close()
        } catch (_: Exception) {
            // Telemetry sync is best-effort; never crash or block local persistence.
        }
    }

    fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim().removeSuffix("/")
        return if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) trimmed else null
    }

    fun extractTelegramChatId(senderKey: String): String? {
        val raw = senderKey.substringAfter("TELEGRAM:", "").trim()
        return raw.takeIf { it.matches(Regex("-?\\d{5,20}")) }
    }

    fun extractDiscordTarget(senderKey: String): String {
        val raw = senderKey.substringAfter("DISCORD:", "").trim()
        return if (raw.matches(Regex("\\d{16,22}")) || raw.startsWith("https://")) raw else ""
    }
}
