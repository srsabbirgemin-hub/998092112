package com.example.skills

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

enum class LiveVoiceAgentPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

/**
 * Inspired by livekit/agents:
 * Coordinates a continuous hands-free duplex voice agent turn loop
 * (Listen -> Think -> Speak -> Auto-Listen with barge-in interruption)
 * plus optional LiveKit Server endpoint validation.
 */
object LiveKitVoiceSkill {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    suspend fun verifyServerEndpoint(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("LiveKit Server URL is empty."))
        }
        val httpCheckUrl = when {
            trimmed.startsWith("wss://", true) -> "https://" + trimmed.removePrefix("wss://").removePrefix("WSS://")
            trimmed.startsWith("ws://", true) -> "http://" + trimmed.removePrefix("ws://").removePrefix("WS://")
            trimmed.startsWith("https://", true) || trimmed.startsWith("http://", true) -> trimmed
            else -> "https://$trimmed"
        }
        try {
            val uri = URI(httpCheckUrl)
            val host = uri.host.orEmpty()
            if (host.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Invalid LiveKit host."))
            }
            val req = Request.Builder().url(httpCheckUrl).get().build()
            client.newCall(req).execute().use { resp ->
                Result.success("Reachable ($host, HTTP ${resp.code})")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
