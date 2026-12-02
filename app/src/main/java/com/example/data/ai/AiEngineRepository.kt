package com.example.data.ai

import android.util.Log
import com.example.data.model.AgentMemory
import com.example.data.model.AgentSkillId
import com.example.data.model.AiPersonality
import com.example.data.model.AiProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantSettings
import com.example.data.model.ChatMessage
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MessageRole
import com.example.skills.AgentMemorySkill
import com.example.skills.AttachedDocument
import com.example.skills.CaspianDataReport
import com.example.skills.GitHubRepoSnapshot
import com.example.skills.MarketRatesSnapshot
import com.example.skills.OmniRouteSkill
import com.example.skills.ReplicaSubSkill
import com.example.skills.SocialSearchBundle
import com.example.skills.StagehandObservation
import com.example.skills.WeatherSnapshot
import com.example.skills.WebPageSnapshot
import com.example.skills.WikipediaSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

private const val TAG = "AiEngineRepo"
private const val REQUEST_TIMEOUT_MS = 60_000L
private const val MIN_INTERVAL_MS = 1000L
private const val MAX_REQUESTS_PER_MINUTE = 15

class RateLimitException(message: String) : IllegalStateException(message)
class AiConfigurationException(message: String) : IllegalStateException(message)

data class NormalizedTurn(
    val isUser: Boolean,
    val text: String
)

class AiEngineRepository {

    private val defaultGeminiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(modelName = AiProvider.GEMINI.defaultModel)
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val requestTimestamps = ArrayDeque<Long>()

    @Synchronized
    fun checkRateLimit(rateLimitMsg: String) {
        val now = System.currentTimeMillis()
        while (requestTimestamps.isNotEmpty() && now - requestTimestamps.first() > 60_000L) {
            requestTimestamps.removeFirst()
        }
        val last = requestTimestamps.lastOrNull()
        if (last != null && now - last < MIN_INTERVAL_MS) {
            throw RateLimitException(rateLimitMsg)
        }
        if (requestTimestamps.size >= MAX_REQUESTS_PER_MINUTE) {
            throw RateLimitException(rateLimitMsg)
        }
        requestTimestamps.addLast(now)
    }

    fun streamReply(
        prompt: String,
        history: List<ChatMessage>,
        attachedImage: ProcessedImage?,
        settings: AssistantSettings,
        localKeys: LocalProviderKeys,
        rateLimitMsg: String,
        missingApiKeyMsg: String,
        invalidEndpointMsg: String,
        memories: List<AgentMemory> = emptyList(),
        enabledSkills: Set<AgentSkillId> = AgentSkillId.entries.toSet(),
        browsedPages: List<WebPageSnapshot> = emptyList(),
        stagehandObservations: List<StagehandObservation> = emptyList(),
        githubRepos: List<GitHubRepoSnapshot> = emptyList(),
        attachedDocument: AttachedDocument? = null,
        mathResult: String? = null,
        caspianReport: CaspianDataReport? = null,
        wikiSnapshot: WikipediaSnapshot? = null,
        weatherSnapshot: WeatherSnapshot? = null,
        marketRates: MarketRatesSnapshot? = null,
        socialSearchBundle: SocialSearchBundle? = null,
        liveVoiceMode: Boolean = false
    ): Flow<String> = flow {
        checkRateLimit(rateLimitMsg)

        val provider = AiProvider.fromRaw(settings.provider)
        val rawModelName = settings.modelName.trim().ifEmpty { provider.defaultModel }
        val modelName = if (provider == AiProvider.GEMINI && rawModelName !in AiProvider.GEMINI.availableModels) {
            AiProvider.GEMINI.defaultModel
        } else {
            rawModelName
        }

        val systemPrompt = buildSystemInstruction(
            settings = settings,
            memories = memories,
            enabledSkills = enabledSkills,
            currentPrompt = prompt,
            liveVoiceMode = liveVoiceMode
        )
        val basePrompt = prompt.trim().ifEmpty {
            when {
                attachedDocument != null && AppLanguage.fromCode(settings.languageCode) == AppLanguage.BN ->
                    "সংযুক্ত ডকুমেন্টটি বিশ্লেষণ করে মূল বিষয়গুলো সংক্ষেপে বুঝিয়ে বলো।"
                attachedDocument != null ->
                    "Analyze the attached document and summarize its key points clearly."
                AppLanguage.fromCode(settings.languageCode) == AppLanguage.BN ->
                    "এই ছবিটি বিশ্লেষণ করে বিস্তারিত ব্যাখ্যা করো।"
                else ->
                    "Analyze this image and explain what you see in detail."
            }
        }
        val effectivePrompt = buildEnrichedPrompt(
            basePrompt = basePrompt,
            browsedPages = browsedPages,
            stagehandObservations = stagehandObservations,
            githubRepos = githubRepos,
            attachedDocument = attachedDocument,
            mathResult = mathResult,
            caspianReport = caspianReport,
            wikiSnapshot = wikiSnapshot,
            weatherSnapshot = weatherSnapshot,
            marketRates = marketRates,
            socialSearchBundle = socialSearchBundle
        )

        when (provider) {
            AiProvider.GEMINI -> {
                val normalizedTurns = normalizeAlternatingHistory(history.takeLast(20))
                val geminiHistory: List<Content> = normalizedTurns.map { turn ->
                    content(if (turn.isUser) "user" else "model") { text(turn.text) }
                }
                val userMessageContent = content("user") {
                    if (attachedImage != null) {
                        image(attachedImage.inferenceBitmap)
                    }
                    text(effectivePrompt)
                }

                try {
                    streamGeminiModel(
                        modelName = modelName,
                        systemPrompt = systemPrompt,
                        geminiHistory = geminiHistory,
                        userMessageContent = userMessageContent,
                        onChunk = { emit(it) }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Automatic fallback to free lightweight model if primary free model is unavailable
                    val fallbackModel = "gemini-3.5-flash-lite"
                    if (modelName != fallbackModel && e !is RateLimitException) {
                        Log.w(TAG, "Primary Gemini model ($modelName) failed, retrying with $fallbackModel", e)
                        streamGeminiModel(
                            modelName = fallbackModel,
                            systemPrompt = systemPrompt,
                            geminiHistory = geminiHistory,
                            userMessageContent = userMessageContent,
                            onChunk = { emit(it) }
                        )
                    } else {
                        throw e
                    }
                }
            }

            AiProvider.GROQ, AiProvider.OPENAI, AiProvider.CUSTOM, AiProvider.OMNIROUTE -> {
                val endpoint = when (provider) {
                    AiProvider.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
                    AiProvider.OPENAI -> "https://api.openai.com/v1/chat/completions"
                    AiProvider.CUSTOM -> settings.customEndpointUrl.trim()
                    AiProvider.OMNIROUTE -> OmniRouteSkill.normalizeChatCompletionsUrl(
                        localKeys.omniRouteUrl.ifBlank { settings.customEndpointUrl }
                    )
                    AiProvider.GEMINI -> ""
                }
                if ((provider == AiProvider.CUSTOM || provider == AiProvider.OMNIROUTE) &&
                    (!endpoint.startsWith("https://") && !endpoint.startsWith("http://"))
                ) {
                    throw AiConfigurationException(invalidEndpointMsg)
                }

                val apiKey = when (provider) {
                    AiProvider.GROQ -> localKeys.groqKey
                    AiProvider.OPENAI -> localKeys.openAiKey
                    AiProvider.CUSTOM -> localKeys.customKey
                    AiProvider.OMNIROUTE -> localKeys.omniRouteKey
                    AiProvider.GEMINI -> ""
                }.trim()

                if (provider != AiProvider.CUSTOM && provider != AiProvider.OMNIROUTE && apiKey.isEmpty()) {
                    throw AiConfigurationException(missingApiKeyMsg)
                }

                val recentHistory = history.takeLast(20)
                val preparedHistory = if (AgentSkillId.OMNIROUTE_GATEWAY in enabledSkills || provider == AiProvider.OMNIROUTE) {
                    OmniRouteSkill.compressHistory(recentHistory)
                } else {
                    recentHistory
                }

                streamOpenAiCompatible(
                    endpoint = endpoint,
                    apiKey = apiKey,
                    modelName = modelName,
                    systemPrompt = systemPrompt,
                    history = preparedHistory,
                    prompt = effectivePrompt,
                    attachedImage = attachedImage,
                    onChunk = { accumulatedText -> emit(accumulatedText) }
                )
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun streamGeminiModel(
        modelName: String,
        systemPrompt: String,
        geminiHistory: List<Content>,
        userMessageContent: Content,
        onChunk: suspend (String) -> Unit
    ) {
        val geminiModel = if (modelName == AiProvider.GEMINI.defaultModel && systemPrompt.isBlank()) {
            defaultGeminiModel
        } else {
            Firebase.ai.generativeModel(
                modelName = modelName,
                systemInstruction = content { text(systemPrompt) }
            )
        }

        val chat = geminiModel.startChat(history = geminiHistory)
        val accumulated = StringBuilder()
        withTimeout(REQUEST_TIMEOUT_MS) {
            chat.sendMessageStream(userMessageContent).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    accumulated.append(part)
                    onChunk(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    private suspend fun streamOpenAiCompatible(
        endpoint: String,
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        prompt: String,
        attachedImage: ProcessedImage?,
        onChunk: suspend (String) -> Unit
    ) {
        val messagesJson = JSONArray()
        messagesJson.put(
            JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt)
            }
        )

        for (msg in history) {
            val txt = msg.content.trim()
            if (txt.isEmpty()) continue
            val role = if (MessageRole.fromRaw(msg.role) == MessageRole.USER) "user" else "assistant"
            messagesJson.put(
                JSONObject().apply {
                    put("role", role)
                    put("content", txt)
                }
            )
        }

        val currentUserObj = JSONObject().apply {
            put("role", "user")
            if (attachedImage != null) {
                val contentParts = JSONArray()
                contentParts.put(
                    JSONObject().apply {
                        put("type", "text")
                        put("text", prompt)
                    }
                )
                contentParts.put(
                    JSONObject().apply {
                        put("type", "image_url")
                        put(
                            "image_url",
                            JSONObject().apply {
                                put("url", "data:image/jpeg;base64,${attachedImage.inferenceBase64Jpeg}")
                            }
                        )
                    }
                )
                put("content", contentParts)
            } else {
                put("content", prompt)
            }
        }
        messagesJson.put(currentUserObj)

        val requestPayload = JSONObject().apply {
            put("model", modelName)
            put("messages", messagesJson)
            put("stream", true)
            put("temperature", 0.7)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBuilder = Request.Builder()
            .url(endpoint)
            .post(requestPayload.toString().toRequestBody(mediaType))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")

        if (apiKey.isNotEmpty()) {
            requestBuilder.header("Authorization", "Bearer $apiKey")
        }

        withTimeout(REQUEST_TIMEOUT_MS) {
            val call = httpClient.newCall(requestBuilder.build())
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    val parsedMsg = extractApiErrorMessage(errorBody)
                        ?: "API request failed with HTTP ${response.code}"
                    Log.e(TAG, "HTTP ${response.code} error: $parsedMsg")
                    throw IllegalStateException(parsedMsg)
                }

                val body = response.body ?: throw IllegalStateException("Empty API response body.")
                val contentType = response.header("Content-Type").orEmpty()
                val accumulated = StringBuilder()

                if (contentType.contains("application/json", ignoreCase = true)) {
                    val json = JSONObject(body.string())
                    val text = json.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                    if (text.isBlank()) {
                        throw IllegalStateException("Provider returned an empty response.")
                    }
                    onChunk(text)
                    return@withTimeout
                }

                BufferedReader(InputStreamReader(body.byteStream())).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val trimmed = line?.trim().orEmpty()
                        if (!trimmed.startsWith("data:")) continue
                        val data = trimmed.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        if (data.isEmpty()) continue
                        try {
                            val json = JSONObject(data)
                            val delta = json.optJSONArray("choices")
                                ?.optJSONObject(0)
                                ?.optJSONObject("delta")
                                ?.optString("content")
                                .orEmpty()
                            if (delta.isNotEmpty()) {
                                accumulated.append(delta)
                                onChunk(accumulated.toString())
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Skipping non-delta SSE chunk: ${e.message}")
                        }
                    }
                }

                if (accumulated.isBlank()) {
                    throw IllegalStateException("Provider returned an empty stream.")
                }
            }
        }
    }

    private fun extractApiErrorMessage(raw: String): String? {
        return try {
            val obj = JSONObject(raw)
            obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            raw.take(200).takeIf { it.isNotBlank() }
        }
    }

    private fun buildEnrichedPrompt(
        basePrompt: String,
        browsedPages: List<WebPageSnapshot>,
        stagehandObservations: List<StagehandObservation>,
        githubRepos: List<GitHubRepoSnapshot>,
        attachedDocument: AttachedDocument?,
        mathResult: String?,
        caspianReport: CaspianDataReport?,
        wikiSnapshot: WikipediaSnapshot?,
        weatherSnapshot: WeatherSnapshot?,
        marketRates: MarketRatesSnapshot?,
        socialSearchBundle: SocialSearchBundle?
    ): String {
        if (browsedPages.isEmpty() &&
            stagehandObservations.isEmpty() &&
            githubRepos.isEmpty() &&
            attachedDocument == null &&
            mathResult.isNullOrBlank() &&
            caspianReport == null &&
            wikiSnapshot == null &&
            weatherSnapshot == null &&
            marketRates == null &&
            socialSearchBundle == null
        ) {
            return basePrompt
        }
        return buildString {
            if (!mathResult.isNullOrBlank()) {
                appendLine("[Verified Math Sandbox Output: $mathResult]")
                appendLine()
            }
            if (caspianReport != null) {
                appendLine(caspianReport.toPromptContext())
                appendLine()
            }
            if (weatherSnapshot != null) {
                appendLine("[Live Weather Radar via Open-Meteo]")
                appendLine("Location: ${weatherSnapshot.locationLabel} (${weatherSnapshot.latitude}, ${weatherSnapshot.longitude})")
                appendLine("Current: ${weatherSnapshot.temperatureC}°C (Feels like ${weatherSnapshot.apparentTempC}°C), ${weatherSnapshot.conditionLabel}, Humidity ${weatherSnapshot.humidityPercent}%, Wind ${weatherSnapshot.windSpeedKmh} km/h")
                if (weatherSnapshot.dailySummary.isNotEmpty()) {
                    appendLine("3-Day Forecast: ${weatherSnapshot.dailySummary.joinToString(" | ")}")
                }
                appendLine()
            }
            if (marketRates != null) {
                appendLine(marketRates.toPromptContext())
                appendLine()
            }
            if (socialSearchBundle != null) {
                appendLine(socialSearchBundle.toPromptContext())
                appendLine()
            }
            append(basePrompt)
            if (wikiSnapshot != null) {
                appendLine()
                appendLine()
                appendLine("[Live Wikipedia Knowledge (${wikiSnapshot.languageCode})]")
                appendLine("Title: ${wikiSnapshot.title}")
                if (wikiSnapshot.description.isNotBlank()) {
                    appendLine("Description: ${wikiSnapshot.description}")
                }
                appendLine("URL: ${wikiSnapshot.url}")
                appendLine("Summary: ${wikiSnapshot.extract}")
            }
            if (attachedDocument != null) {
                appendLine()
                appendLine()
                appendLine("[Attached Document: ${attachedDocument.fileName} (${attachedDocument.charCount} chars)]")
                appendLine("```")
                appendLine(attachedDocument.content)
                appendLine("```")
            }
            for (repo in githubRepos) {
                appendLine()
                appendLine()
                appendLine("[Composio GitHub Connector Live Data]")
                appendLine("Repository: ${repo.fullName}")
                appendLine("URL: ${repo.htmlUrl}")
                appendLine("Stars: ${repo.stars} | Forks: ${repo.forks} | Primary Language: ${repo.language}")
                if (repo.topics.isNotEmpty()) {
                    appendLine("Topics: ${repo.topics.joinToString(", ")}")
                }
                appendLine("Description: ${repo.description}")
            }
            for (obs in stagehandObservations) {
                appendLine()
                appendLine()
                appendLine("[Stagehand Observe & Extract Schema]")
                appendLine("URL: ${obs.url}")
                appendLine("Title: ${obs.title}")
                if (obs.metaDescription.isNotBlank()) {
                    appendLine("Meta Description: ${obs.metaDescription}")
                }
                if (obs.headings.isNotEmpty()) {
                    appendLine("Headings: ${obs.headings.joinToString(" | ")}")
                }
                if (obs.interactiveElements.isNotEmpty()) {
                    appendLine("Interactive Elements (${obs.interactiveElements.size}):")
                    obs.interactiveElements.forEach { el ->
                        appendLine("- <${el.tag}> [${el.role}] \"${el.label}\" -> ${el.selectorHint}")
                    }
                }
                appendLine("Page Text:")
                appendLine(obs.extractedText)
            }
            for (page in browsedPages) {
                appendLine()
                appendLine()
                appendLine("[Live Web Context via browser-use]")
                appendLine("URL: ${page.url}")
                appendLine("Title: ${page.title}")
                if (page.interactiveElements.isNotEmpty()) {
                    appendLine("Indexed Interactive Elements (Browser-Use):")
                    page.interactiveElements.forEach { el ->
                        appendLine("[${el.index}] <${el.tag}> \"${el.label}\" -> ${el.target}")
                    }
                }
                appendLine("Extracted Content:")
                appendLine(page.textContent)
                if (page.links.isNotEmpty()) {
                    appendLine("Key Links: ${page.links.joinToString(", ")}")
                }
            }
        }
    }

    private fun buildSystemInstruction(
        settings: AssistantSettings,
        memories: List<AgentMemory>,
        enabledSkills: Set<AgentSkillId>,
        currentPrompt: String = "",
        liveVoiceMode: Boolean = false
    ): String {
        val name = settings.assistantName.trim().ifEmpty { "SRS AI" }
        val personality = AiPersonality.fromRaw(settings.personality)
        val lang = AppLanguage.fromCode(settings.languageCode)
        val langHint = if (lang == AppLanguage.BN) {
            "Default UI language is Bengali (বাংলা). Respond fluently in natural Bengali when the user writes in Bengali, or in English if they write in English. Always format code using fenced Markdown code blocks with language tags (```html, ```css, ```javascript, ```php, ```python, etc.) and solve math problems step-by-step."
        } else {
            "Default UI language is English. Respond fluently in English or Bengali matching the user's message language. Always format code using fenced Markdown code blocks with language tags (```html, ```css, ```javascript, ```php, ```python, etc.) and solve math problems step-by-step."
        }
        val custom = settings.customSystemPrompt.trim()
        val activeMemories = AgentMemorySkill.rankRelevantMemories(currentPrompt, memories, limit = 20)

        return buildString {
            append("You are $name, an advanced, fast, and helpful personal AI assistant. ")
            append(personality.promptInstruction)
            append(" ")
            append(langHint)

            if (AgentSkillId.AGENT_MEMORY in enabledSkills) {
                append("\n\n[Skill: agentmemory - Persistent Long-Term Memory]")
                append("\nYou have persistent cross-session user memory enabled. ")
                append("If the user shares an important lasting personal preference, identity detail, goal, or project fact worth remembering across future chats, append one tag at the very end of your reply in the exact format [[MEMORY: Short Title | Concise fact to remember]]. Only emit this tag when a genuinely lasting fact or preference is shared.")
                if (activeMemories.isNotEmpty()) {
                    append("\nActive Ranked User Memories (use naturally without awkwardly repeating them unless relevant):")
                    for (mem in activeMemories) {
                        append("\n- [${mem.category}] ${mem.title}: ${mem.content}")
                    }
                }
            }

            if (AgentSkillId.BROWSER_USE in enabledSkills) {
                append("\n\n[Skill: browser-use - AI Browser Automation]")
                append("\nWhen [Live Web Context via browser-use] is present, use both the extracted content and indexed interactive controls ([0], [1], ...) to answer accurately or outline concrete multi-step browser automation actions (click_element, input_text, extract_content, navigate).")
            }

            if (AgentSkillId.STAGEHAND in enabledSkills) {
                append("\n\n[Skill: Stagehand - Structured DOM Observe & Extract]")
                append("\nWhen [Stagehand Observe & Extract Schema] context is present, use the extracted interactive elements, CSS selectors, headings, and DOM structure to provide structured extraction tables, Playwright/Stagehand automation steps (`act`, `extract`, `observe`), or UI analysis.")
            }

            if (AgentSkillId.COMPOSIO in enabledSkills) {
                append("\n\n[Skill: Composio - Actionable Toolkits]")
                append("\nWhen the user wants to draft an email, create a calendar event, share a note, or inspect a GitHub repository, you can emit one or more interactive Android action cards at the end of your reply using exact tags:")
                append("\n- [[COMPOSIO_ACTION: EMAIL | to=recipient@example.com | subject=Subject | body=Message]]")
                append("\n- [[COMPOSIO_ACTION: CALENDAR | title=Event Title | location=Location | description=Notes]]")
                append("\n- [[COMPOSIO_ACTION: SHARE | title=Share Title | text=Content to share]]")
                append("\n- [[COMPOSIO_ACTION: OPEN_URL | label=Open Page | url=https://...]]")
                append("\nOnly emit these tags when the user explicitly asks to email, schedule, share, or open a specific tool action.")
            }

            if (AgentSkillId.LIVEKIT_VOICE in enabledSkills || liveVoiceMode) {
                append("\n\n[Skill: LiveKit Realtime Voice Agent]")
                if (liveVoiceMode) {
                    append("\nACTIVE REALTIME VOICE SESSION: Keep your response conversational, clear, concise (2-5 short spoken sentences unless details are requested), and easy to listen to aloud. Avoid verbose tables or long code blocks unless specifically requested.")
                } else {
                    append("\nRealtime voice agent mode is supported; when responding to spoken queries, favor natural spoken phrasing.")
                }
            }

            if (AgentSkillId.CHATWOOT_DESK in enabledSkills) {
                append("\n\n[Skill: Chatwoot Helpdesk AI]")
                append("\nWhen drafting customer support replies for Chatwoot tickets, provide empathetic, clear, polite, ready-to-send responses in the customer's language along with concise ticket triage notes if helpful.")
            }

            if (AgentSkillId.CASPIAN_DATA in enabledSkills) {
                append("\n\n[Skill: Caspian SDK Structured Data Analytics]")
                append("\nWhen [Caspian Structured Data Analytics] metrics are provided in the prompt, rely on those exact deterministic row counts, schema columns, sums, averages, mins, and maxes instead of estimating arithmetic, and present clear insights or KPI tables.")
            }

            if (AgentSkillId.REPLICA_SUITE in enabledSkills) {
                val activeReplica = ReplicaSubSkill.detectInPrompt(currentPrompt)
                if (activeReplica != null) {
                    append("\n\n[Skill: Replica Pack — ${activeReplica.commandId}]")
                    append("\n${activeReplica.systemRole}")
                } else {
                    append("\n\n[Skill: Replica Pack (11 Claude Engineering Skills)]")
                    append("\nYou support the 11-stage Replica workflow (/replica-recon, /replica-architect, /replica-backend, /replica-build, /replica-design, /replica-brand, /replica-diff, /replica-entrepreneur, /replica-test, /replica-launch, /replica-deploy) to reverse-engineer, design, build, test, and launch original apps cleanly.")
                }
            }

            if (AgentSkillId.WIKI_KNOWLEDGE in enabledSkills) {
                append("\n\n[Skill: Wikipedia Live Knowledge]")
                append("\nWhen [Live Wikipedia Knowledge] context is attached, ground factual claims in that verified summary and mention the Wikipedia source link concisely.")
            }

            if (AgentSkillId.WEATHER_RADAR in enabledSkills) {
                append("\n\n[Skill: Live Weather & Forecast]")
                append("\nWhen [Live Weather Radar via Open-Meteo] telemetry is attached, cite the exact temperature, humidity, wind speed, and daily forecast cleanly without guessing.")
            }

            if (AgentSkillId.FINANCE_FX in enabledSkills) {
                append("\n\n[Skill: Live Currency & Crypto Rates]")
                append("\nWhen [Live Currency & Crypto Market Rates] are attached, compute exact conversions using those live rates and show clear step-by-step amounts.")
            }

            if (AgentSkillId.TRANSLATOR_PRO in enabledSkills) {
                append("\n\n[Skill: Pro Translator & Grammar Coach]")
                append("\nFor translation or grammar requests, preserve natural tone and idioms, fix grammatical errors cleanly, and when helpful add a brief note on key vocabulary or pronunciation.")
            }

            if (AgentSkillId.CODE_SANDBOX in enabledSkills) {
                append("\n\n[Skill: Code & Math Sandbox]")
                append("\nFor web UI requests, provide complete self-contained ```html blocks (including inline CSS/JS inside the HTML block) so the user can preview it directly inside the app's live HTML sandbox. When a [Verified Math Sandbox Output] is attached, verify and explain the steps consistent with that exact value.")
            }

            if (AgentSkillId.DEEP_RESEARCH in enabledSkills) {
                append("\n\n[Skill: Deep Research Mode]")
                append("\nAnalyze complex questions methodically: present structured headings, compare trade-offs, verify edge cases, and give actionable next steps.")
            }

            if (AgentSkillId.SOCIAL_HUB in enabledSkills) {
                append("\n\n[Skill: Universal Social Media Search & Assistant]")
                append("\nSupported platforms: YouTube, Facebook, TikTok, Instagram, Telegram, Messenger.")
                append("\nWhen [Universal Social Media Search & Authorized Browser Automation Results] are provided, list the real video links/titles and public profile links cleanly. ")
                append("NEVER fabricate follower counts, private data, or unverified results. ")
                append("Whenever the user wants to follow an account or send a friend request, remind them that explicit user approval is mandatory in the Social Media Dashboard before any profile action is opened, and emit [[COMPOSIO_ACTION: OPEN_URL | label=Open Social Profile | url=<profileUrl>]] if helpful.")
            }

            if (custom.isNotEmpty()) {
                append("\n\nUser Custom Instructions:\n")
                append(custom)
            }
        }
    }

    companion object {
        /**
         * Ensures Gemini chat history always starts with a 'user' turn, alternates strictly
         * between 'user' and 'model', and ends with a 'model' turn so the upcoming 'user'
         * sendMessageStream call never fails role-order validation.
         */
        fun normalizeAlternatingHistory(messages: List<ChatMessage>): List<NormalizedTurn> {
            val merged = mutableListOf<NormalizedTurn>()
            for (msg in messages) {
                val txt = msg.content.trim()
                if (txt.isEmpty()) continue
                val isUser = MessageRole.fromRaw(msg.role) == MessageRole.USER
                if (merged.isEmpty()) {
                    if (isUser) {
                        merged.add(NormalizedTurn(true, txt))
                    }
                    // Skip leading model turn
                } else {
                    val last = merged.last()
                    if (last.isUser == isUser) {
                        merged[merged.lastIndex] = last.copy(text = "${last.text}\n$txt")
                    } else {
                        merged.add(NormalizedTurn(isUser, txt))
                    }
                }
            }
            if (merged.lastOrNull()?.isUser == true) {
                merged.removeAt(merged.lastIndex)
            }
            return merged
        }

        fun readableError(e: Throwable, isBengali: Boolean): String {
            return when (e) {
                is TimeoutCancellationException -> if (isBengali) {
                    "সময়সীমা শেষ হয়েছে (৬০ সেকেন্ড)। অনুগ্রহ করে আবার চেষ্টা করুন।"
                } else {
                    "Request timed out after 60 seconds. Please try again."
                }
                is CancellationException -> throw e
                else -> e.localizedMessage ?: if (isBengali) "AI উত্তর তৈরিতে সমস্যা হয়েছে।" else "Failed to generate AI response."
            }
        }
    }
}
