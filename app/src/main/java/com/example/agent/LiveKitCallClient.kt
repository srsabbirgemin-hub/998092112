package com.example.agent

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

private const val TAG = "LiveKitCallClient"

enum class LiveKitConnectionState {
    LOCAL_WEBRTC_READY,
    CONNECTING_ROOM,
    CONNECTED_ROOM,
    FALLBACK_LOCAL_DUPLEX
}

/**
 * Coordinates In-App Internet Voice Call media transport & signaling:
 * - Connects to FastAPI /api/voice/token + LiveKit WebSocket (/rtc) when configured.
 * - Falls back seamlessly to local full-duplex Android SpeechRecognizer + TTS over Internet
 *   when offline or no LiveKit relay is configured.
 * - Routes Android AudioManager in MODE_IN_COMMUNICATION (never SIM cellular telephony).
 */
class LiveKitCallClient(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var webSocket: WebSocket? = null
    private var focusRequest: AudioFocusRequest? = null

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    fun configureAudioSession(speakerOn: Boolean, muted: Boolean) {
        try {
            audioManager?.let { am ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(attrs)
                        .build()
                    focusRequest = req
                    am.requestAudioFocus(req)
                }
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                setSpeakerRoute(am, speakerOn)
                am.isMicrophoneMute = muted
            }
        } catch (e: Exception) {
            Log.w(TAG, "AudioManager setup warning: ${e.message}")
        }
    }

    fun updateSpeakerAndMute(speakerOn: Boolean, muted: Boolean) {
        try {
            audioManager?.let { am ->
                setSpeakerRoute(am, speakerOn)
                am.isMicrophoneMute = muted
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio toggle warning: ${e.message}")
        }
    }

    @Suppress("DEPRECATION")
    private fun setSpeakerRoute(am: AudioManager, speakerOn: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (speakerOn) {
                val speaker = am.availableCommunicationDevices.firstOrNull {
                    it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                }
                if (speaker != null) {
                    am.setCommunicationDevice(speaker)
                } else {
                    am.isSpeakerphoneOn = true
                }
            } else {
                am.clearCommunicationDevice()
                val earpiece = am.availableCommunicationDevices.firstOrNull {
                    it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                }
                if (earpiece != null) {
                    am.setCommunicationDevice(earpiece)
                }
            }
        } else {
            am.isSpeakerphoneOn = speakerOn
        }
    }

    suspend fun connectRoomIfConfigured(
        backendBaseUrl: String,
        backendAuthToken: String,
        explicitLiveKitUrl: String,
        roomName: String,
        onStateChanged: (LiveKitConnectionState, String) -> Unit
    ) {
        val hasBackend = backendBaseUrl.isNotBlank()
        val hasDirectLk = explicitLiveKitUrl.isNotBlank()
        if (!hasBackend && !hasDirectLk) {
            onStateChanged(LiveKitConnectionState.LOCAL_WEBRTC_READY, "In-App Internet AI Duplex Voice")
            return
        }

        onStateChanged(LiveKitConnectionState.CONNECTING_ROOM, "Authenticating voice session...")
        val tokenInfo = if (hasBackend) {
            AuthorizedReplyBridge.fetchLiveKitToken(
                backendBaseUrl = backendBaseUrl,
                authToken = backendAuthToken,
                roomName = roomName,
                identity = "owner-android"
            ).getOrNull()
        } else {
            null
        }

        val targetServerUrl = tokenInfo?.serverUrl?.ifBlank { explicitLiveKitUrl } ?: explicitLiveKitUrl
        if (targetServerUrl.isBlank()) {
            onStateChanged(
                LiveKitConnectionState.FALLBACK_LOCAL_DUPLEX,
                if (tokenInfo != null) "Backend Voice Session Ready" else "Local In-App Internet Voice Mode"
            )
            return
        }

        val wsUrl = toLiveKitRtcWsUrl(targetServerUrl, tokenInfo?.token.orEmpty())
        try {
            val request = Request.Builder().url(wsUrl).build()
            webSocket?.close(1000, "Reconnecting")
            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    onStateChanged(LiveKitConnectionState.CONNECTED_ROOM, "LiveKit WebRTC Connected ($roomName)")
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.w(TAG, "LiveKit signaling fallback to local AI duplex: ${t.message}")
                    onStateChanged(
                        LiveKitConnectionState.FALLBACK_LOCAL_DUPLEX,
                        "In-App AI Voice (LiveKit bridge unavailable)"
                    )
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "WebSocket open failed", e)
            onStateChanged(LiveKitConnectionState.FALLBACK_LOCAL_DUPLEX, "In-App AI Voice Active")
        }
    }

    fun releaseAudioSession() {
        try {
            webSocket?.close(1000, "Call ended")
        } catch (_: Exception) {
        } finally {
            webSocket = null
        }
        try {
            audioManager?.let { am ->
                am.isMicrophoneMute = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    am.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    am.isSpeakerphoneOn = false
                }
                am.mode = AudioManager.MODE_NORMAL
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest?.let { am.abandonAudioFocusRequest(it) }
                }
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        fun toLiveKitRtcWsUrl(rawUrl: String, token: String): String {
            val base = rawUrl.trim().removeSuffix("/")
                .replaceFirst("https://", "wss://")
                .replaceFirst("http://", "ws://")
            val normalized = if (base.startsWith("ws://") || base.startsWith("wss://")) base else "wss://$base"
            val rtcPath = if (normalized.endsWith("/rtc")) normalized else "$normalized/rtc"
            return if (token.isNotBlank()) "$rtcPath?access_token=$token&auto_subscribe=1" else rtcPath
        }
    }
}
