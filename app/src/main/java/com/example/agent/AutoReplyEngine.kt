package com.example.agent

import android.content.Context
import android.util.Log
import com.example.data.model.AgentAutomationConfig
import com.example.data.model.AgentMemory
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantSettings
import com.example.data.model.ContactMemoryRule
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessagingPlatform
import com.example.data.model.PendingApproval
import com.example.data.repository.ChatRepository
import com.example.skills.LiveKitVoiceSkill
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "AutoReplyEngine"
private const val DEDUPE_WINDOW_MS = 90_000L

data class RawReliabilityPayload(
    @Json(name = "is_reliable") val isReliable: Boolean? = null,
    val confidence: Float? = null,
    @Json(name = "proposed_reply") val proposedReply: String? = null,
    @Json(name = "reason_for_help") val reasonForHelp: String? = null,
    val language: String? = null
)

data class ReliabilityDecision(
    val isReliable: Boolean,
    val confidence: Float,
    val proposedReply: String,
    val reasonForHelp: String,
    val suggestedLanguage: String,
    val providerUsed: String
)

enum class OwnerVoiceAction {
    SEND_APPROVED,
    REWRITE_REPLY,
    REPLY_IN_BENGALI,
    DO_NOT_SEND,
    REMEMBER_INFO,
    END_CALL
}

data class OwnerVoiceCommand(
    val action: OwnerVoiceAction,
    val updatedReplyText: String = "",
    val memoryFactToSave: String = "",
    val spokenFeedback: String = ""
)

data class ConnectionTestReport(
    val geminiStatus: String,
    val groqStatus: String,
    val backendStatus: String,
    val liveKitStatus: String,
    val telegramStatus: String,
    val discordStatus: String
)

data class IncomingProcessingOutcome(
    val conversationId: String,
    val status: MessageDeliveryStatus,
    val decision: ReliabilityDecision,
    val triggeredVoiceCall: Boolean,
    val detail: String
)

object AutoReplyEngine {

    private val moshi: Moshi by lazy {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val recentMessageHashes = ConcurrentHashMap<String, Long>()

    fun buildDedupeHash(
        platform: MessagingPlatform,
        senderKey: String,
        messageText: String
    ): String {
        val normalized = "${platform.name}|${senderKey.trim().lowercase()}|${messageText.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isDuplicateRecentlyProcessed(hash: String, now: Long = System.currentTimeMillis()): Boolean {
        val iterator = recentMessageHashes.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value > DEDUPE_WINDOW_MS) {
                iterator.remove()
            }
        }
        val previous = recentMessageHashes.putIfAbsent(hash, now)
        return previous != null && (now - previous <= DEDUPE_WINDOW_MS)
    }

    fun clearDedupeCacheForTests() {
        recentMessageHashes.clear()
    }

    fun parseReliabilityDecisionJson(rawText: String, providerUsed: String): ReliabilityDecision? {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonSlice = extractJsonObjectSlice(cleaned) ?: return null
        return try {
            val adapter = moshi.adapter(RawReliabilityPayload::class.java)
            val parsed = adapter.fromJson(jsonSlice) ?: return null
            val clampedConfidence = (parsed.confidence ?: 0f).coerceIn(0f, 1f)
            val reply = parsed.proposedReply.orEmpty().trim()
            ReliabilityDecision(
                isReliable = (parsed.isReliable == true) && reply.isNotEmpty(),
                confidence = clampedConfidence,
                proposedReply = reply,
                reasonForHelp = parsed.reasonForHelp.orEmpty().ifBlank {
                    if (parsed.isReliable == true) "High confidence based on context." else "Needs owner confirmation."
                },
                suggestedLanguage = parsed.language.orEmpty().ifBlank { "auto" },
                providerUsed = providerUsed
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse JSON reliability output: ${e.message}")
            null
        }
    }

    private fun extractJsonObjectSlice(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return text.substring(start, end + 1)
    }

    suspend fun evaluateIncomingMessage(
        platform: MessagingPlatform,
        senderName: String,
        messageText: String,
        memories: List<AgentMemory>,
        contactRule: ContactMemoryRule?,
        settings: AssistantSettings,
        keys: LocalProviderKeys
    ): ReliabilityDecision = withContext(Dispatchers.IO) {
        val activeMemories = if (contactRule?.allowMemory != false) {
            memories.filter { it.enabled }.take(15)
        } else {
            emptyList()
        }
        val prompt = buildEvaluationPrompt(
            platform = platform,
            senderName = senderName,
            messageText = messageText,
            memories = activeMemories,
            contactRule = contactRule,
            settings = settings
        )

        // Primary: Gemini (Firebase AI Logic, or Gemini REST if direct key provided)
        val geminiResult = runCatching {
            val raw = callGeminiSingleTurn(prompt, keys.geminiDirectKey)
            parseReliabilityDecisionJson(raw, "Gemini")
                ?: throw IllegalStateException("Gemini returned unparseable reliability JSON.")
        }
        if (geminiResult.isSuccess) {
            return@withContext geminiResult.getOrThrow()
        }

        // Fast backup & automatic fallback: Groq
        if (keys.groqKey.isNotBlank()) {
            val groqResult = runCatching {
                val raw = callGroqSingleTurn(prompt, keys.groqKey)
                parseReliabilityDecisionJson(raw, "Groq (Fallback)")
                    ?: throw IllegalStateException("Groq returned unparseable reliability JSON.")
            }
            if (groqResult.isSuccess) {
                return@withContext groqResult.getOrThrow()
            }
        }

        // Backend relay fallback if owner configured FastAPI backend
        if (keys.backendBaseUrl.isNotBlank()) {
            val backendDecision = callBackendAnalyze(
                baseUrl = keys.backendBaseUrl,
                authToken = keys.backendAuthToken,
                platform = platform,
                senderName = senderName,
                messageText = messageText
            )
            if (backendDecision != null) {
                return@withContext backendDecision
            }
        }

        // Zero-guessing rule: if AI providers are unavailable/uncertain, escalate safely to owner call
        val isBn = AppLanguage.fromCode(settings.languageCode) == AppLanguage.BN
        ReliabilityDecision(
            isReliable = false,
            confidence = 0f,
            proposedReply = "",
            reasonForHelp = if (isBn) {
                "AI মডেল এই মুহূর্তে নিশ্চিত উত্তর তৈরি করতে পারেনি (অফলাইন বা API কী অনুপস্থিত)।"
            } else {
                "AI could not verify a confident answer (provider unavailable or requires owner judgment)."
            },
            suggestedLanguage = settings.languageCode,
            providerUsed = "Safe Fallback"
        )
    }

    suspend fun handleIncomingMessage(
        context: Context,
        repository: ChatRepository,
        platform: MessagingPlatform,
        senderName: String,
        senderKey: String,
        messageText: String,
        memories: List<AgentMemory>,
        settings: AssistantSettings,
        keys: LocalProviderKeys,
        config: AgentAutomationConfig,
        skipDedupe: Boolean = false
    ): IncomingProcessingOutcome {
        val cleanMessage = messageText.trim()
        val dedupeHash = buildDedupeHash(platform, senderKey, cleanMessage)

        if (!skipDedupe) {
            val alreadyPending = repository.findPendingByDedupeHash(dedupeHash)
            if (isDuplicateRecentlyProcessed(dedupeHash) || alreadyPending != null) {
                val unchangedDecision = ReliabilityDecision(
                    isReliable = false,
                    confidence = alreadyPending?.confidence ?: 0f,
                    proposedReply = alreadyPending?.proposedReply.orEmpty(),
                    reasonForHelp = "Duplicate incoming message ignored.",
                    suggestedLanguage = settings.languageCode,
                    providerUsed = "Deduplicator"
                )
                return IncomingProcessingOutcome(
                    conversationId = alreadyPending?.id.orEmpty(),
                    status = MessageDeliveryStatus.fromRaw(alreadyPending?.status),
                    decision = unchangedDecision,
                    triggeredVoiceCall = false,
                    detail = "Duplicate message skipped."
                )
            }
        }

        val contactRule = repository.getContactMemoryRule(senderKey)
        val decision = evaluateIncomingMessage(
            platform = platform,
            senderName = senderName,
            messageText = cleanMessage,
            memories = memories,
            contactRule = contactRule,
            settings = settings,
            keys = keys
        )

        val contactAllowsAutoSend = contactRule?.allowAutoSend ?: false
        val meetsConfidence = decision.isReliable && decision.confidence >= config.confidenceThreshold
        val shouldAutoSend = config.autoReplyEnabled && contactAllowsAutoSend && meetsConfidence && decision.proposedReply.isNotBlank()

        if (shouldAutoSend) {
            val dispatch = AuthorizedReplyBridge.dispatchAuthorizedReply(
                context = context,
                platform = platform,
                senderKey = senderKey,
                replyText = decision.proposedReply,
                keys = keys
            )
            if (dispatch.isSuccess) {
                val convId = repository.logConversation(
                    platform = platform,
                    senderName = senderName,
                    senderKey = senderKey,
                    incomingMessage = cleanMessage,
                    replyMessage = decision.proposedReply,
                    confidence = decision.confidence,
                    deliveryStatus = MessageDeliveryStatus.SENT_AUTO
                ).getOrDefault("")
                AuthorizedReplyBridge.syncTelemetryToBackend(
                    backendBaseUrl = keys.backendBaseUrl,
                    authToken = keys.backendAuthToken,
                    eventType = "AUTO_REPLY_SENT",
                    data = mapOf(
                        "platform" to platform.name,
                        "sender" to senderName,
                        "confidence" to decision.confidence,
                        "reply" to decision.proposedReply
                    )
                )
                return IncomingProcessingOutcome(
                    conversationId = convId,
                    status = MessageDeliveryStatus.SENT_AUTO,
                    decision = decision,
                    triggeredVoiceCall = false,
                    detail = dispatch.getOrDefault("Auto reply sent.")
                )
            } else {
                val err = dispatch.exceptionOrNull()?.message ?: "Delivery failed."
                val convId = repository.logConversation(
                    platform = platform,
                    senderName = senderName,
                    senderKey = senderKey,
                    incomingMessage = cleanMessage,
                    replyMessage = decision.proposedReply,
                    confidence = decision.confidence,
                    deliveryStatus = MessageDeliveryStatus.FAILED,
                    errorDetail = err
                ).getOrDefault("")
                val approvalId = repository.upsertPendingApproval(
                    PendingApproval(
                        platform = platform.name,
                        senderName = senderName,
                        senderKey = senderKey,
                        dedupeHash = dedupeHash,
                        originalMessage = cleanMessage,
                        reasonForHelp = "Auto-send failed ($err). Owner review needed.",
                        proposedReply = decision.proposedReply,
                        confidence = decision.confidence,
                        status = MessageDeliveryStatus.FAILED.name
                    )
                ).getOrDefault("")
                var called = false
                if (config.voiceCallEnabled) {
                    called = VoiceCallSessionManager.startIncomingCall(
                        context = context,
                        approvalId = approvalId,
                        conversationId = convId,
                        platform = platform,
                        senderName = senderName,
                        senderKey = senderKey,
                        originalMessage = cleanMessage,
                        reasonForHelp = "Auto-send delivery failed: $err",
                        initialDraft = decision.proposedReply
                    )
                }
                return IncomingProcessingOutcome(
                    conversationId = convId,
                    status = MessageDeliveryStatus.FAILED,
                    decision = decision,
                    triggeredVoiceCall = called,
                    detail = err
                )
            }
        }

        // Uncertain or owner approval required -> NEVER guess & send!
        val initialStatus = if (config.voiceCallEnabled) {
            MessageDeliveryStatus.WAITING_OWNER_CALL
        } else {
            MessageDeliveryStatus.READY_FOR_APPROVAL
        }

        val convId = repository.logConversation(
            platform = platform,
            senderName = senderName,
            senderKey = senderKey,
            incomingMessage = cleanMessage,
            replyMessage = decision.proposedReply,
            confidence = decision.confidence,
            deliveryStatus = initialStatus
        ).getOrDefault("")

        val approvalId = repository.upsertPendingApproval(
            PendingApproval(
                platform = platform.name,
                senderName = senderName,
                senderKey = senderKey,
                dedupeHash = dedupeHash,
                originalMessage = cleanMessage,
                reasonForHelp = decision.reasonForHelp,
                proposedReply = decision.proposedReply,
                confidence = decision.confidence,
                status = initialStatus.name
            )
        ).getOrDefault("")

        var startedCall = false
        if (config.voiceCallEnabled) {
            startedCall = VoiceCallSessionManager.startIncomingCall(
                context = context,
                approvalId = approvalId,
                conversationId = convId,
                platform = platform,
                senderName = senderName,
                senderKey = senderKey,
                originalMessage = cleanMessage,
                reasonForHelp = decision.reasonForHelp,
                initialDraft = decision.proposedReply
            )
        }

        AuthorizedReplyBridge.syncTelemetryToBackend(
            backendBaseUrl = keys.backendBaseUrl,
            authToken = keys.backendAuthToken,
            eventType = "APPROVAL_NEEDED",
            data = mapOf(
                "platform" to platform.name,
                "sender" to senderName,
                "reason" to decision.reasonForHelp,
                "voice_call_triggered" to startedCall
            )
        )

        return IncomingProcessingOutcome(
            conversationId = convId,
            status = initialStatus,
            decision = decision,
            triggeredVoiceCall = startedCall,
            detail = decision.reasonForHelp
        )
    }

    suspend fun interpretOwnerVoiceCommand(
        spokenText: String,
        originalMessage: String,
        currentDraft: String,
        preferredLanguage: AppLanguage,
        keys: LocalProviderKeys
    ): OwnerVoiceCommand {
        val text = spokenText.trim()
        val lower = text.lowercase()

        // 1. End call
        if (lower.contains("end the call") ||
            lower.contains("hang up") ||
            lower.contains("stop call") ||
            text.contains("কল কাটো") ||
            text.contains("কল শেষ") ||
            text.contains("কল বন্ধ")
        ) {
            return OwnerVoiceCommand(
                action = OwnerVoiceAction.END_CALL,
                spokenFeedback = if (preferredLanguage == AppLanguage.BN) "কল শেষ করছি।" else "Ending the call now."
            )
        }

        // 2. Do not send
        if (lower.contains("don't send") ||
            lower.contains("do not send") ||
            lower.contains("cancel message") ||
            text.contains("পাঠাবে না") ||
            text.contains("পাঠানোর দরকার নেই") ||
            text.contains("বাতিল")
        ) {
            return OwnerVoiceCommand(
                action = OwnerVoiceAction.DO_NOT_SEND,
                spokenFeedback = if (preferredLanguage == AppLanguage.BN) {
                    "ঠিক আছে, কোনো মেসেজ পাঠানো হবে না।"
                } else {
                    "Understood. I will not send this message."
                }
            )
        }

        // 3. Remember info
        if (lower.startsWith("remember ") ||
            lower.contains("remember this") ||
            text.contains("মনে রেখো") ||
            text.contains("সেভ করো")
        ) {
            val cleanFact = text
                .replace(Regex("^(remember that|remember this information|remember this|remember)\\s*[:,-]?\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("(এটা মনে রেখো|মনে রেখো|সেভ করো)"), "")
                .trim()
                .ifEmpty { text }
            return OwnerVoiceCommand(
                action = OwnerVoiceAction.REMEMBER_INFO,
                memoryFactToSave = cleanFact,
                spokenFeedback = if (preferredLanguage == AppLanguage.BN) {
                    "আমি মেমোরিতে সংরক্ষণ করেছি: $cleanFact"
                } else {
                    "Saved to long-term memory: $cleanFact"
                }
            )
        }

        // 4. Approve and send directly
        if (lower == "send" ||
            lower == "yes" ||
            lower.contains("send it") ||
            lower.contains("approve") ||
            text.contains("পাঠিয়ে দাও") ||
            text.contains("পাঠাও")
        ) {
            return OwnerVoiceCommand(
                action = OwnerVoiceAction.SEND_APPROVED,
                updatedReplyText = currentDraft,
                spokenFeedback = if (preferredLanguage == AppLanguage.BN) {
                    "মেসেজটি পাঠানোর জন্য অনুমোদন দেওয়া হয়েছে।"
                } else {
                    "Approved. Attempting authorized delivery."
                }
            )
        }

        // 5. Reply in Bengali or rewrite draft using owner instruction
        val forceBengali = lower.contains("reply in bengali") ||
            lower.contains("in bangla") ||
            text.contains("বাংলায়") ||
            text.contains("বাংলায়")

        val generatedDraft = generateReplyFromOwnerInstruction(
            instruction = text,
            originalMessage = originalMessage,
            currentDraft = currentDraft,
            forceBengali = forceBengali,
            keys = keys
        )

        val action = if (forceBengali) OwnerVoiceAction.REPLY_IN_BENGALI else OwnerVoiceAction.REWRITE_REPLY
        val feedback = if (forceBengali || generatedDraft.any { it in '\u0980'..'\u09FF' }) {
            "প্রস্তাবিত উত্তর: $generatedDraft। আমি কি এটি পাঠাব?"
        } else {
            "Proposed reply: $generatedDraft. Should I send it?"
        }
        return OwnerVoiceCommand(
            action = action,
            updatedReplyText = generatedDraft,
            spokenFeedback = feedback
        )
    }

    private suspend fun generateReplyFromOwnerInstruction(
        instruction: String,
        originalMessage: String,
        currentDraft: String,
        forceBengali: Boolean,
        keys: LocalProviderKeys
    ): String {
        val targetLang = if (forceBengali) "natural Bengali (বাংলা)" else "same language requested by the owner"
        val prompt = """
            Original friend message: "$originalMessage"
            Current draft reply: "$currentDraft"
            Owner voice instruction: "$instruction"

            Write ONLY the final ready-to-send message text in $targetLang.
            Do not add quotes, labels, or explanations. Keep it natural, polite, and concise.
        """.trimIndent()

        val aiText = withContext(Dispatchers.IO) {
            runCatching { callGeminiSingleTurn(prompt, keys.geminiDirectKey) }
                .recoverCatching {
                    if (keys.groqKey.isNotBlank()) callGroqSingleTurn(prompt, keys.groqKey) else throw it
                }
                .getOrNull()
        }?.trim()?.removeSurrounding("\"")

        if (!aiText.isNullOrBlank()) return aiText

        // Deterministic offline fallback for common voice instructions
        val lower = instruction.lowercase()
        return when {
            forceBengali && currentDraft.isNotBlank() -> currentDraft
            lower.contains("come tomorrow") -> if (forceBengali) "আমি আগামীকাল আসব।" else "I will come tomorrow."
            lower.contains("what he means") || lower.contains("what they mean") ->
                if (forceBengali) "তুমি ঠিক কী বোঝাতে চাইছো একটু স্পষ্ট করে বলবে?" else "Could you clarify what you mean?"
            else -> instruction
                .replace(Regex("^(tell him|tell her|tell them|reply|say)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
                .replaceFirstChar { it.uppercase() }
        }
    }

    suspend fun testAllConnections(
        keys: LocalProviderKeys,
        settings: AssistantSettings
    ): ConnectionTestReport = withContext(Dispatchers.IO) {
        val geminiStatus = runCatching {
            val reply = callGeminiSingleTurn("Respond with OK", keys.geminiDirectKey)
            "Connected (${reply.take(24).trim()})"
        }.getOrElse { "Error: ${it.message?.take(60) ?: "Unavailable"}" }

        val groqStatus = if (keys.groqKey.isBlank()) {
            "Not configured (add Groq API key)"
        } else {
            runCatching {
                val reply = callGroqSingleTurn("Respond with OK", keys.groqKey)
                "Connected (${reply.take(24).trim()})"
            }.getOrElse { "Error: ${it.message?.take(60) ?: "Failed"}" }
        }

        val backendStatus = if (keys.backendBaseUrl.isBlank()) {
            "Optional local-only mode (Backend URL empty)"
        } else {
            AuthorizedReplyBridge.pingBackendHealth(keys.backendBaseUrl, keys.backendAuthToken)
                .getOrElse { "Offline: ${it.message?.take(60)}" }
        }

        val liveKitStatus = if (keys.liveKitServerUrl.isBlank()) {
            "Local WebRTC/STT-TTS Ready (Add LiveKit URL for cloud relay)"
        } else {
            LiveKitVoiceSkill.verifyServerEndpoint(keys.liveKitServerUrl)
                .getOrElse { "Unreachable: ${it.message?.take(60)}" }
        }

        val telegramStatus = if (keys.telegramBotToken.isBlank()) {
            "Notification listener mode (add Bot Token for API)"
        } else {
            testTelegramBot(keys.telegramBotToken)
        }

        val discordStatus = if (keys.discordBotToken.isBlank() && keys.discordChannelId.isBlank()) {
            "Notification listener mode (add Bot Token/Webhook)"
        } else {
            testDiscordBot(keys.discordBotToken, keys.discordChannelId)
        }

        ConnectionTestReport(
            geminiStatus = geminiStatus,
            groqStatus = groqStatus,
            backendStatus = backendStatus,
            liveKitStatus = liveKitStatus,
            telegramStatus = telegramStatus,
            discordStatus = discordStatus
        )
    }

    private fun testTelegramBot(token: String): String {
        return runCatching {
            val req = Request.Builder().url("https://api.telegram.org/bot${token.trim()}/getMe").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "Telegram Bot Connected (HTTP ${resp.code})"
                else "Telegram HTTP ${resp.code}"
            }
        }.getOrElse { "Error: ${it.message?.take(50)}" }
    }

    private fun testDiscordBot(botToken: String, channelOrWebhook: String): String {
        if (channelOrWebhook.trim().startsWith("https://")) {
            return "Discord Webhook URL saved"
        }
        return runCatching {
            val req = Request.Builder()
                .url("https://discord.com/api/v10/users/@me")
                .header("Authorization", "Bot ${botToken.trim()}")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "Discord Bot Connected (HTTP ${resp.code})"
                else "Discord HTTP ${resp.code}"
            }
        }.getOrElse { "Error: ${it.message?.take(50)}" }
    }

    private suspend fun callGeminiSingleTurn(prompt: String, geminiDirectKey: String): String {
        // 1. Direct REST key if explicitly provided by owner in API Config
        if (geminiDirectKey.isNotBlank()) {
            val restBody = moshi.adapter(Map::class.java).toJson(
                mapOf(
                    "contents" to listOf(
                        mapOf("parts" to listOf(mapOf("text" to prompt)))
                    )
                )
            )
            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${geminiDirectKey.trim()}")
                .post(restBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Gemini REST HTTP ${resp.code}: ${raw.take(120)}")
                }
                val parsed = moshi.adapter(Map::class.java).fromJson(raw)
                val candidates = parsed?.get("candidates") as? List<*>
                val first = candidates?.firstOrNull() as? Map<*, *>
                val content = first?.get("content") as? Map<*, *>
                val parts = content?.get("parts") as? List<*>
                val text = (parts?.firstOrNull() as? Map<*, *>)?.get("text")?.toString().orEmpty()
                if (text.isNotBlank()) return text
            }
        }

        // 2. Built-in Firebase AI Logic SDK (no API key needed)
        val model = Firebase.ai.generativeModel(modelName = "gemini-2.5-flash")
        val response = model.generateContent(prompt)
        return response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Gemini returned empty text.")
    }

    private fun callGroqSingleTurn(prompt: String, groqKey: String): String {
        val payload = moshi.adapter(Map::class.java).toJson(
            mapOf(
                "model" to "llama-3.3-70b-versatile",
                "messages" to listOf(
                    mapOf("role" to "user", "content" to prompt)
                ),
                "temperature" to 0.2
            )
        )
        val req = Request.Builder()
            .url("https://api.groq.com/openai/v1/chat/completions")
            .header("Authorization", "Bearer ${groqKey.trim()}")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Groq HTTP ${resp.code}: ${raw.take(140)}")
            }
            val parsed = moshi.adapter(Map::class.java).fromJson(raw)
            val choices = parsed?.get("choices") as? List<*>
            val first = choices?.firstOrNull() as? Map<*, *>
            val message = first?.get("message") as? Map<*, *>
            val content = message?.get("content")?.toString().orEmpty()
            if (content.isBlank()) throw IllegalStateException("Groq returned empty content.")
            return content
        }
    }

    private fun callBackendAnalyze(
        baseUrl: String,
        authToken: String,
        platform: MessagingPlatform,
        senderName: String,
        messageText: String
    ): ReliabilityDecision? {
        val normalized = AuthorizedReplyBridge.normalizeBaseUrl(baseUrl) ?: return null
        return runCatching {
            val payload = moshi.adapter(Map::class.java).toJson(
                mapOf(
                    "platform" to platform.name,
                    "sender_name" to senderName,
                    "message_text" to messageText
                )
            )
            val req = Request.Builder()
                .url("$normalized/api/analyze-message")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .apply {
                    if (authToken.isNotBlank()) header("Authorization", "Bearer ${authToken.trim()}")
                }
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val raw = resp.body?.string().orEmpty()
                parseReliabilityDecisionJson(raw, "FastAPI Backend")
            }
        }.getOrNull()
    }

    private fun buildEvaluationPrompt(
        platform: MessagingPlatform,
        senderName: String,
        messageText: String,
        memories: List<AgentMemory>,
        contactRule: ContactMemoryRule?,
        settings: AssistantSettings
    ): String {
        val memBlock = if (memories.isEmpty()) {
            "None saved yet."
        } else {
            memories.joinToString("\n") { "- ${it.title}: ${it.content}" }
        }
        val preferredLang = contactRule?.preferredLanguage?.takeIf { it != "auto" } ?: settings.languageCode
        return """
            You are the owner's Personal AI Auto-Reply Evaluator (${settings.assistantName}).
            Platform: ${platform.displayName}
            Sender: $senderName
            Contact Preferred Language: $preferredLang
            Contact Notes: ${contactRule?.notes.orEmpty()}
            Approved Owner Memories:
            $memBlock

            Incoming Message:
            "$messageText"

            Strict Rules:
            1. Decide whether you know the answer with high factual reliability from Approved Owner Memories or clear conversational etiquette (simple greeting/thanks).
            2. If the message asks about personal commitments, schedules, money, unknown facts, ambiguous plans, or sensitive matters NOT in Approved Owner Memories, set "is_reliable": false and low confidence (< 0.55) so the AI calls the owner instead of guessing.
            3. Output ONLY strict JSON with these exact keys:
            {
              "is_reliable": true or false,
              "confidence": 0.0 to 1.0,
              "proposed_reply": "short natural reply in the appropriate language (Bengali or English)",
              "reason_for_help": "clear brief explanation in $preferredLang why owner input is or isn't needed",
              "language": "bn" or "en"
            }
        """.trimIndent()
    }
}
