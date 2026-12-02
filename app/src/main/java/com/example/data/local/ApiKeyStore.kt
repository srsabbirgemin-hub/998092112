package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AgentAutomationConfig
import com.example.data.model.AgentSkillId
import com.example.data.model.AiPersonality
import com.example.data.model.AiProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantSettings
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MessagingPlatform
import com.example.data.model.ThemePreference
import com.example.security.SecureKeystoreCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.srsDataStore: DataStore<Preferences> by preferencesDataStore(name = "srs_ai_secure_prefs")

class ApiKeyStore(private val context: Context) {

    private object Keys {
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val GEMINI_DIRECT_API_KEY = stringPreferencesKey("gemini_direct_api_key")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val BACKEND_AUTH_TOKEN = stringPreferencesKey("backend_auth_token")
        val TELEGRAM_BOT_TOKEN = stringPreferencesKey("telegram_bot_token")
        val DISCORD_BOT_TOKEN = stringPreferencesKey("discord_bot_token")
        val DISCORD_CHANNEL_ID = stringPreferencesKey("discord_channel_id")
        val OMNIROUTE_URL = stringPreferencesKey("omniroute_url")
        val OMNIROUTE_API_KEY = stringPreferencesKey("omniroute_api_key")
        val COMPOSIO_API_KEY = stringPreferencesKey("composio_api_key")
        val CHATWOOT_BASE_URL = stringPreferencesKey("chatwoot_base_url")
        val CHATWOOT_ACCOUNT_ID = stringPreferencesKey("chatwoot_account_id")
        val CHATWOOT_API_TOKEN = stringPreferencesKey("chatwoot_api_token")
        val LIVEKIT_SERVER_URL = stringPreferencesKey("livekit_server_url")
        val LOCAL_LANGUAGE = stringPreferencesKey("local_language")
        val LOCAL_THEME = stringPreferencesKey("local_theme")

        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val PERSONALITY = stringPreferencesKey("personality")
        val CUSTOM_SYSTEM_PROMPT = stringPreferencesKey("custom_system_prompt")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val CUSTOM_ENDPOINT_URL = stringPreferencesKey("custom_endpoint_url")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val ENABLED_SKILLS = stringPreferencesKey("enabled_skills")

        val AGENT_ENABLED = booleanPreferencesKey("agent_enabled")
        val AUTO_REPLY_ENABLED = booleanPreferencesKey("auto_reply_enabled")
        val VOICE_CALL_ENABLED = booleanPreferencesKey("voice_call_enabled")
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val MAX_CALL_RETRIES = intPreferencesKey("max_call_retries")
        val CONSENT_CALL_RECORDING = booleanPreferencesKey("consent_call_recording")
        val AUTHORIZED_PLATFORMS = stringPreferencesKey("authorized_platforms")
    }

    val providerKeys: Flow<LocalProviderKeys> = context.srsDataStore.data.map { prefs ->
        LocalProviderKeys(
            groqKey = SecureKeystoreCipher.decrypt(prefs[Keys.GROQ_API_KEY].orEmpty()),
            openAiKey = SecureKeystoreCipher.decrypt(prefs[Keys.OPENAI_API_KEY].orEmpty()),
            customKey = SecureKeystoreCipher.decrypt(prefs[Keys.CUSTOM_API_KEY].orEmpty()),
            geminiDirectKey = SecureKeystoreCipher.decrypt(prefs[Keys.GEMINI_DIRECT_API_KEY].orEmpty()),
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL].orEmpty(),
            backendAuthToken = SecureKeystoreCipher.decrypt(prefs[Keys.BACKEND_AUTH_TOKEN].orEmpty()),
            telegramBotToken = SecureKeystoreCipher.decrypt(prefs[Keys.TELEGRAM_BOT_TOKEN].orEmpty()),
            discordBotToken = SecureKeystoreCipher.decrypt(prefs[Keys.DISCORD_BOT_TOKEN].orEmpty()),
            discordChannelId = prefs[Keys.DISCORD_CHANNEL_ID].orEmpty(),
            omniRouteUrl = prefs[Keys.OMNIROUTE_URL].orEmpty(),
            omniRouteKey = SecureKeystoreCipher.decrypt(prefs[Keys.OMNIROUTE_API_KEY].orEmpty()),
            composioKey = SecureKeystoreCipher.decrypt(prefs[Keys.COMPOSIO_API_KEY].orEmpty()),
            chatwootBaseUrl = prefs[Keys.CHATWOOT_BASE_URL].orEmpty(),
            chatwootAccountId = prefs[Keys.CHATWOOT_ACCOUNT_ID].orEmpty(),
            chatwootApiToken = SecureKeystoreCipher.decrypt(prefs[Keys.CHATWOOT_API_TOKEN].orEmpty()),
            liveKitServerUrl = prefs[Keys.LIVEKIT_SERVER_URL].orEmpty()
        )
    }

    val agentConfig: Flow<AgentAutomationConfig> = context.srsDataStore.data.map { prefs ->
        val rawPlatforms = prefs[Keys.AUTHORIZED_PLATFORMS]
        val platforms = if (rawPlatforms == null) {
            MessagingPlatform.defaultIds()
        } else if (rawPlatforms.isBlank()) {
            emptyList()
        } else {
            val valid = MessagingPlatform.entries.map { it.name }.toSet()
            rawPlatforms.split(",").filter { it in valid }.distinct()
        }
        AgentAutomationConfig(
            agentEnabled = prefs[Keys.AGENT_ENABLED] ?: true,
            autoReplyEnabled = prefs[Keys.AUTO_REPLY_ENABLED] ?: false,
            voiceCallEnabled = prefs[Keys.VOICE_CALL_ENABLED] ?: true,
            confidenceThreshold = (prefs[Keys.CONFIDENCE_THRESHOLD] ?: 0.78f).coerceIn(0.4f, 0.95f),
            maxCallRetries = (prefs[Keys.MAX_CALL_RETRIES] ?: 2).coerceIn(0, 5),
            consentCallRecording = prefs[Keys.CONSENT_CALL_RECORDING] ?: false,
            authorizedPlatforms = platforms
        )
    }

    val assistantSettings: Flow<AssistantSettings> = context.srsDataStore.data.map { prefs ->
        val provider = AiProvider.fromRaw(prefs[Keys.AI_PROVIDER])
        val storedSkills = prefs[Keys.ENABLED_SKILLS]
        val skillsList = if (storedSkills == null) {
            AgentSkillId.defaultIds()
        } else if (storedSkills.isBlank()) {
            emptyList()
        } else {
            val validNames = AgentSkillId.entries.map { it.name }.toSet()
            storedSkills.split(",").filter { it in validNames }.distinct()
        }
        AssistantSettings(
            assistantName = prefs[Keys.ASSISTANT_NAME]?.ifBlank { "SRS AI" } ?: "SRS AI",
            personality = AiPersonality.fromRaw(prefs[Keys.PERSONALITY]).name,
            customSystemPrompt = prefs[Keys.CUSTOM_SYSTEM_PROMPT].orEmpty(),
            languageCode = AppLanguage.fromCode(prefs[Keys.LOCAL_LANGUAGE]).code,
            themeMode = ThemePreference.fromRaw(prefs[Keys.LOCAL_THEME]).name,
            provider = provider.name,
            modelName = prefs[Keys.MODEL_NAME]?.ifBlank { provider.defaultModel } ?: provider.defaultModel,
            customEndpointUrl = prefs[Keys.CUSTOM_ENDPOINT_URL].orEmpty(),
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: false,
            enabledSkills = skillsList
        )
    }

    suspend fun saveAssistantSettings(settings: AssistantSettings) {
        val provider = AiProvider.fromRaw(settings.provider)
        val safeName = settings.assistantName.trim().ifEmpty { "SRS AI" }.take(40)
        val safePrompt = settings.customSystemPrompt.trim().take(2000)
        val safeModel = settings.modelName.trim().ifEmpty { provider.defaultModel }.take(100)
        val safeEndpoint = settings.customEndpointUrl.trim().take(300)
        val validSkillNames = AgentSkillId.entries.map { it.name }.toSet()
        val safeSkills = settings.enabledSkills.filter { it in validSkillNames }.distinct().take(50)

        context.srsDataStore.edit { prefs ->
            prefs[Keys.ASSISTANT_NAME] = safeName
            prefs[Keys.PERSONALITY] = AiPersonality.fromRaw(settings.personality).name
            prefs[Keys.CUSTOM_SYSTEM_PROMPT] = safePrompt
            prefs[Keys.LOCAL_LANGUAGE] = AppLanguage.fromCode(settings.languageCode).code
            prefs[Keys.LOCAL_THEME] = ThemePreference.fromRaw(settings.themeMode).name
            prefs[Keys.AI_PROVIDER] = provider.name
            prefs[Keys.MODEL_NAME] = safeModel
            prefs[Keys.CUSTOM_ENDPOINT_URL] = safeEndpoint
            prefs[Keys.AUTO_SPEAK_REPLIES] = settings.autoSpeakReplies
            prefs[Keys.ENABLED_SKILLS] = safeSkills.joinToString(",")
        }
    }

    suspend fun saveAgentConfig(config: AgentAutomationConfig) {
        val valid = MessagingPlatform.entries.map { it.name }.toSet()
        val safePlatforms = config.authorizedPlatforms.filter { it in valid }.distinct()
        context.srsDataStore.edit { prefs ->
            prefs[Keys.AGENT_ENABLED] = config.agentEnabled
            prefs[Keys.AUTO_REPLY_ENABLED] = config.autoReplyEnabled
            prefs[Keys.VOICE_CALL_ENABLED] = config.voiceCallEnabled
            prefs[Keys.CONFIDENCE_THRESHOLD] = config.confidenceThreshold.coerceIn(0.4f, 0.95f)
            prefs[Keys.MAX_CALL_RETRIES] = config.maxCallRetries.coerceIn(0, 5)
            prefs[Keys.CONSENT_CALL_RECORDING] = config.consentCallRecording
            prefs[Keys.AUTHORIZED_PLATFORMS] = safePlatforms.joinToString(",")
        }
    }

    suspend fun saveAgentIntegrationKeys(
        geminiDirectKey: String,
        groqKey: String,
        backendBaseUrl: String,
        backendAuthToken: String,
        liveKitServerUrl: String,
        telegramBotToken: String,
        discordBotToken: String,
        discordChannelId: String
    ) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.GEMINI_DIRECT_API_KEY] = SecureKeystoreCipher.encrypt(geminiDirectKey)
            prefs[Keys.GROQ_API_KEY] = SecureKeystoreCipher.encrypt(groqKey)
            prefs[Keys.BACKEND_BASE_URL] = backendBaseUrl.trim().removeSuffix("/")
            prefs[Keys.BACKEND_AUTH_TOKEN] = SecureKeystoreCipher.encrypt(backendAuthToken)
            prefs[Keys.LIVEKIT_SERVER_URL] = liveKitServerUrl.trim()
            prefs[Keys.TELEGRAM_BOT_TOKEN] = SecureKeystoreCipher.encrypt(telegramBotToken)
            prefs[Keys.DISCORD_BOT_TOKEN] = SecureKeystoreCipher.encrypt(discordBotToken)
            prefs[Keys.DISCORD_CHANNEL_ID] = discordChannelId.trim()
        }
    }

    suspend fun saveProviderKeys(groqKey: String, openAiKey: String, customKey: String) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.GROQ_API_KEY] = SecureKeystoreCipher.encrypt(groqKey)
            prefs[Keys.OPENAI_API_KEY] = SecureKeystoreCipher.encrypt(openAiKey)
            prefs[Keys.CUSTOM_API_KEY] = SecureKeystoreCipher.encrypt(customKey)
        }
    }

    suspend fun saveOmniRouteConfig(url: String, apiKey: String) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.OMNIROUTE_URL] = url.trim()
            prefs[Keys.OMNIROUTE_API_KEY] = SecureKeystoreCipher.encrypt(apiKey)
        }
    }

    suspend fun saveComposioKey(composioKey: String) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.COMPOSIO_API_KEY] = SecureKeystoreCipher.encrypt(composioKey)
        }
    }

    suspend fun saveChatwootConfig(baseUrl: String, accountId: String, apiToken: String) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.CHATWOOT_BASE_URL] = baseUrl.trim()
            prefs[Keys.CHATWOOT_ACCOUNT_ID] = accountId.trim()
            prefs[Keys.CHATWOOT_API_TOKEN] = SecureKeystoreCipher.encrypt(apiToken)
        }
    }

    suspend fun saveLiveKitServerUrl(serverUrl: String) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.LIVEKIT_SERVER_URL] = serverUrl.trim()
        }
    }

    suspend fun saveLocalLanguage(language: AppLanguage) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.LOCAL_LANGUAGE] = language.code
        }
    }

    suspend fun saveLocalTheme(theme: ThemePreference) {
        context.srsDataStore.edit { prefs ->
            prefs[Keys.LOCAL_THEME] = theme.name
        }
    }
}
