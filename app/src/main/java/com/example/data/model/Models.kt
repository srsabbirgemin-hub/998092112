package com.example.data.model

import java.net.URLEncoder

enum class AiProvider(
    val displayName: String,
    val defaultModel: String,
    val availableModels: List<String>
) {
    GEMINI(
        displayName = "Gemini (Free)",
        defaultModel = "gemini-3.8-flash",
        availableModels = listOf(
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite"
        )
    ),
    GROQ(
        displayName = "Groq API",
        defaultModel = "llama-3.3-70b-versatile",
        availableModels = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "meta-llama/llama-4-scout-17b-16e-instruct"
        )
    ),
    OPENAI(
        displayName = "OpenAI API",
        defaultModel = "gpt-4o-mini",
        availableModels = listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "o3-mini"
        )
    ),
    CUSTOM(
        displayName = "Custom Endpoint",
        defaultModel = "gpt-4o-mini",
        availableModels = listOf(
            "gpt-4o-mini",
            "deepseek-chat",
            "qwen2.5-coder-32b-instruct"
        )
    ),
    OMNIROUTE(
        displayName = "OmniRoute Gateway",
        defaultModel = "auto",
        availableModels = listOf(
            "auto",
            "openai/gpt-4o-mini",
            "anthropic/claude-3.5-sonnet",
            "deepseek/deepseek-chat",
            "groq/llama-3.3-70b-versatile"
        )
    );

    companion object {
        fun fromRaw(raw: String?): AiProvider =
            entries.firstOrNull { it.name == raw } ?: GEMINI
    }
}

enum class AiPersonality(
    val promptInstruction: String
) {
    FRIENDLY(
        "Be warm, helpful, encouraging, and conversational like Lia AI, while staying accurate and clear."
    ),
    PROFESSIONAL(
        "Be formal, structured, objective, and executive-ready with well-organized headings and bullet points."
    ),
    CODER(
        "Be an expert full-stack software engineer and computer scientist. Provide clean, production-ready code in HTML, CSS, JavaScript, PHP, Python, Kotlin, etc. with clear explanations."
    ),
    TEACHER(
        "Be a patient educator and math/science tutor. Break down math problems step by step and explain concepts clearly for students."
    ),
    CONCISE(
        "Be direct, minimal, and concise. Give the exact answer immediately without filler."
    );

    companion object {
        fun fromRaw(raw: String?): AiPersonality =
            entries.firstOrNull { it.name == raw } ?: FRIENDLY
    }
}

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val speechLocaleTag: String
) {
    BN("bn", "বাংলা", "bn-BD"),
    EN("en", "English", "en-US");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BN
    }
}

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT;

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

enum class MessageRole {
    USER,
    ASSISTANT;

    companion object {
        fun fromRaw(raw: String?): MessageRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

data class ChatSession(
    val id: String = "",
    val title: String = "",
    val lastMessagePreview: String = "",
    val provider: String = AiProvider.GEMINI.name,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class ChatMessage(
    val id: String = "",
    val chatId: String = "",
    val role: String = MessageRole.USER.name,
    val content: String = "",
    val hasImage: Boolean = false,
    val imageThumbBase64: String? = null,
    val provider: String = AiProvider.GEMINI.name,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

enum class AgentSkillId {
    AGENT_MEMORY,
    BROWSER_USE,
    STAGEHAND,
    COMPOSIO,
    LIVEKIT_VOICE,
    CHATWOOT_DESK,
    CASPIAN_DATA,
    OMNIROUTE_GATEWAY,
    REPLICA_SUITE,
    WIKI_KNOWLEDGE,
    WEATHER_RADAR,
    FINANCE_FX,
    TRANSLATOR_PRO,
    CODE_SANDBOX,
    DOC_READER,
    DEEP_RESEARCH,
    SOCIAL_HUB;

    companion object {
        fun defaultIds(): List<String> = entries.map { it.name }

        fun parseSet(raw: List<String>?): Set<AgentSkillId> {
            if (raw == null) return entries.toSet()
            return raw.mapNotNull { name -> entries.firstOrNull { it.name == name } }.toSet()
        }
    }
}

enum class MemoryCategory {
    PREFERENCE,
    FACT,
    WORKFLOW,
    PROJECT;

    companion object {
        fun fromRaw(raw: String?): MemoryCategory =
            entries.firstOrNull { it.name == raw } ?: FACT
    }
}

data class AgentMemory(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = MemoryCategory.FACT.name,
    val enabled: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class AssistantSettings(
    val assistantName: String = "SRS AI",
    val personality: String = AiPersonality.FRIENDLY.name,
    val customSystemPrompt: String = "",
    val languageCode: String = AppLanguage.BN.code,
    val themeMode: String = ThemePreference.DARK.name,
    val provider: String = AiProvider.GEMINI.name,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val customEndpointUrl: String = "",
    val autoSpeakReplies: Boolean = false,
    val enabledSkills: List<String> = AgentSkillId.defaultIds()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LocalProviderKeys(
    val groqKey: String = "",
    val openAiKey: String = "",
    val customKey: String = "",
    val geminiDirectKey: String = "",
    val backendBaseUrl: String = "",
    val backendAuthToken: String = "",
    val telegramBotToken: String = "",
    val discordBotToken: String = "",
    val discordChannelId: String = "",
    val omniRouteUrl: String = "",
    val omniRouteKey: String = "",
    val composioKey: String = "",
    val chatwootBaseUrl: String = "",
    val chatwootAccountId: String = "",
    val chatwootApiToken: String = "",
    val liveKitServerUrl: String = ""
)

enum class MessagingPlatform(
    val displayName: String,
    val packageNames: Set<String>,
    val supportsOfficialApi: Boolean
) {
    WHATSAPP(
        displayName = "WhatsApp",
        packageNames = setOf("com.whatsapp", "com.whatsapp.w4b"),
        supportsOfficialApi = false
    ),
    MESSENGER(
        displayName = "Messenger",
        packageNames = setOf("com.facebook.orca", "com.facebook.mlite"),
        supportsOfficialApi = false
    ),
    TELEGRAM(
        displayName = "Telegram",
        packageNames = setOf("org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus"),
        supportsOfficialApi = true
    ),
    INSTAGRAM(
        displayName = "Instagram",
        packageNames = setOf("com.instagram.android"),
        supportsOfficialApi = false
    ),
    DISCORD(
        displayName = "Discord",
        packageNames = setOf("com.discord"),
        supportsOfficialApi = true
    );

    companion object {
        fun fromRaw(raw: String?): MessagingPlatform =
            entries.firstOrNull { it.name == raw } ?: WHATSAPP

        fun fromPackageName(pkg: String?): MessagingPlatform? {
            if (pkg.isNullOrBlank()) return null
            val lower = pkg.lowercase().trim()
            return entries.firstOrNull { lower in it.packageNames }
        }

        fun defaultIds(): List<String> = entries.map { it.name }

        fun parseSet(raw: List<String>?): Set<MessagingPlatform> {
            if (raw == null) return entries.toSet()
            return raw.mapNotNull { name -> entries.firstOrNull { it.name == name } }.toSet()
        }
    }
}

enum class MessageDeliveryStatus {
    ANALYZING,
    SENT_AUTO,
    SENT_APPROVED,
    WAITING_OWNER_CALL,
    READY_FOR_APPROVAL,
    UNANSWERED,
    CANCELLED,
    FAILED;

    companion object {
        fun fromRaw(raw: String?): MessageDeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: READY_FOR_APPROVAL
    }
}

enum class VoiceCallOutcome {
    ANSWERED_APPROVED,
    ANSWERED_CANCELLED,
    REJECTED,
    MISSED_NO_ANSWER,
    ENDED;

    companion object {
        fun fromRaw(raw: String?): VoiceCallOutcome =
            entries.firstOrNull { it.name == raw } ?: ENDED
    }
}

data class AgentAutomationConfig(
    val agentEnabled: Boolean = true,
    val autoReplyEnabled: Boolean = false,
    val voiceCallEnabled: Boolean = true,
    val confidenceThreshold: Float = 0.78f,
    val maxCallRetries: Int = 2,
    val consentCallRecording: Boolean = false,
    val authorizedPlatforms: List<String> = MessagingPlatform.defaultIds()
)

data class ConversationRecord(
    val id: String = "",
    val platform: String = MessagingPlatform.WHATSAPP.name,
    val senderName: String = "",
    val senderKey: String = "",
    val incomingMessage: String = "",
    val replyMessage: String = "",
    val confidence: Float = 0f,
    val deliveryStatus: String = MessageDeliveryStatus.ANALYZING.name,
    val errorDetail: String = "",
    val timestamp: Long = 0L
)

data class PendingApproval(
    val id: String = "",
    val platform: String = MessagingPlatform.WHATSAPP.name,
    val senderName: String = "",
    val senderKey: String = "",
    val dedupeHash: String = "",
    val originalMessage: String = "",
    val reasonForHelp: String = "",
    val proposedReply: String = "",
    val confidence: Float = 0f,
    val status: String = MessageDeliveryStatus.WAITING_OWNER_CALL.name,
    val retryCount: Int = 0,
    val updatedAt: Long = 0L
)

data class VoiceCallHistory(
    val id: String = "",
    val platform: String = MessagingPlatform.WHATSAPP.name,
    val senderName: String = "",
    val outcome: String = VoiceCallOutcome.ENDED.name,
    val durationSec: Int = 0,
    val summary: String = "",
    val recordedWithConsent: Boolean = false,
    val timestamp: Long = 0L
)

data class ContactMemoryRule(
    val contactKey: String = "",
    val displayName: String = "",
    val platform: String = MessagingPlatform.WHATSAPP.name,
    val allowMemory: Boolean = true,
    val allowAutoSend: Boolean = false,
    val preferredLanguage: String = "auto",
    val notes: String = "",
    val updatedAt: Long = 0L
)

enum class SocialPlatform(
    val displayName: String,
    val baseUrl: String,
    val defaultActionLabel: String
) {
    YOUTUBE("YouTube", "https://www.youtube.com", "Subscribe"),
    FACEBOOK("Facebook", "https://www.facebook.com", "Friend Request / Follow"),
    TIKTOK("TikTok", "https://www.tiktok.com", "Follow"),
    INSTAGRAM("Instagram", "https://www.instagram.com", "Follow"),
    TELEGRAM("Telegram", "https://t.me", "Join / Subscribe"),
    MESSENGER("Messenger", "https://www.messenger.com", "Connect / Message");

    fun videoSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return when (this) {
            YOUTUBE -> "https://www.youtube.com/results?search_query=$encoded"
            FACEBOOK -> "https://www.facebook.com/search/videos/?q=$encoded"
            TIKTOK -> "https://www.tiktok.com/search/video?q=$encoded"
            INSTAGRAM -> "https://www.instagram.com/explore/search/keyword/?q=$encoded"
            TELEGRAM -> "https://t.me/s/${normalizeHandleSlug(query)}"
            MESSENGER -> "https://www.messenger.com/t/${normalizeHandleSlug(query)}"
        }
    }

    fun profileSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val handle = normalizeHandleSlug(query)
        return when (this) {
            YOUTUBE -> "https://www.youtube.com/results?search_query=$encoded&sp=EgIQAg%253D%253D"
            FACEBOOK -> "https://www.facebook.com/search/pages/?q=$encoded"
            TIKTOK -> "https://www.tiktok.com/search/user?q=$encoded"
            INSTAGRAM -> "https://www.instagram.com/explore/search/keyword/?q=$encoded"
            TELEGRAM -> "https://t.me/$handle"
            MESSENGER -> "https://m.me/$handle"
        }
    }

    fun directProfileUrl(rawHandle: String): String {
        val slug = normalizeHandleSlug(rawHandle)
        return when (this) {
            YOUTUBE -> "https://www.youtube.com/@$slug"
            FACEBOOK -> "https://www.facebook.com/$slug"
            TIKTOK -> "https://www.tiktok.com/@$slug"
            INSTAGRAM -> "https://www.instagram.com/$slug/"
            TELEGRAM -> "https://t.me/$slug"
            MESSENGER -> "https://m.me/$slug"
        }
    }

    companion object {
        fun fromRaw(raw: String?): SocialPlatform =
            entries.firstOrNull { it.name == raw } ?: YOUTUBE

        fun normalizeHandleSlug(raw: String): String {
            return raw.trim()
                .removePrefix("@")
                .replace(Regex("[^a-zA-Z0-9._-]"), "")
                .ifEmpty { "search" }
        }
    }
}

enum class SocialSearchMode {
    VIDEOS,
    PROFILES
}

enum class SocialDashboardTab {
    VIDEOS,
    PROFILES,
    FAVORITES
}

data class SocialVideoResult(
    val id: String,
    val platform: SocialPlatform,
    val title: String,
    val channelName: String,
    val videoUrl: String,
    val thumbnailUrl: String? = null,
    val statsLabel: String = "",
    val publishedLabel: String = "",
    val isBrowserAutomationLaunch: Boolean = false
)

data class SocialProfileResult(
    val id: String,
    val platform: SocialPlatform,
    val displayName: String,
    val handle: String,
    val profileUrl: String,
    val avatarUrl: String? = null,
    val bio: String = "",
    val followerHint: String = "",
    val actionTypeLabel: String = platform.defaultActionLabel,
    val isBrowserAutomationLaunch: Boolean = false
)

data class FavoriteAccount(
    val id: String = "",
    val platform: String = SocialPlatform.YOUTUBE.name,
    val handle: String = "",
    val displayName: String = "",
    val profileUrl: String = "",
    val bio: String = "",
    val notes: String = "",
    val createdAt: Long = 0L
)

data class PendingFollowApproval(
    val platform: SocialPlatform,
    val displayName: String,
    val handle: String,
    val profileUrl: String,
    val actionType: String,
    val bioSummary: String = ""
)

