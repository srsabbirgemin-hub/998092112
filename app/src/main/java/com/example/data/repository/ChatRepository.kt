package com.example.data.repository

import android.content.Context
import com.example.data.local.AgentMemoryEntity
import com.example.data.local.ApiKeyStore
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.ContactMemoryRuleEntity
import com.example.data.local.ConversationRecordEntity
import com.example.data.local.FavoriteAccountEntity
import com.example.data.local.PendingApprovalEntity
import com.example.data.local.SrsDatabase
import com.example.data.local.VoiceCallHistoryEntity
import com.example.data.model.AgentAutomationConfig
import com.example.data.model.AgentMemory
import com.example.data.model.AgentSkillId
import com.example.data.model.AiPersonality
import com.example.data.model.AiProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ContactMemoryRule
import com.example.data.model.ConversationRecord
import com.example.data.model.FavoriteAccount
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageRole
import com.example.data.model.MessagingPlatform
import com.example.data.model.PendingApproval
import com.example.data.model.SocialPlatform
import com.example.data.model.ThemePreference
import com.example.data.model.VoiceCallHistory
import com.example.data.model.VoiceCallOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ChatRepository(
    private val chatDao: ChatDao,
    private val apiKeyStore: ApiKeyStore
) {
    constructor(context: Context) : this(
        chatDao = SrsDatabase.getInstance(context).chatDao(),
        apiKeyStore = ApiKeyStore(context.applicationContext)
    )

    fun observeChats(): Flow<List<ChatSession>> =
        chatDao.observeChats().map { list -> list.map { it.toDomain() } }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> {
        require(chatId.isNotBlank()) { "chatId must not be blank" }
        return chatDao.observeMessages(chatId).map { list -> list.map { it.toDomain() } }
    }

    fun observeSettings(): Flow<AssistantSettings> = apiKeyStore.assistantSettings

    suspend fun createChat(
        title: String,
        preview: String,
        provider: AiProvider,
        modelName: String
    ): Result<String> {
        return try {
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val safeTitle = title.trim().ifEmpty { "New Chat" }.take(120)
            val safePreview = preview.trim().take(300)
            val safeModel = modelName.trim().ifEmpty { provider.defaultModel }.take(100)

            chatDao.insertChat(
                ChatSessionEntity(
                    id = id,
                    title = safeTitle,
                    lastMessagePreview = safePreview,
                    provider = provider.name,
                    modelName = safeModel,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameChat(chatId: String, newTitle: String): Result<Unit> {
        return try {
            val safeTitle = newTitle.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Chat title cannot be empty." }
            chatDao.renameChat(
                chatId = chatId,
                title = safeTitle,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateChatSummary(
        chatId: String,
        preview: String,
        provider: AiProvider,
        modelName: String
    ): Result<Unit> {
        return try {
            val safePreview = preview.trim().take(300)
            val safeModel = modelName.trim().ifEmpty { provider.defaultModel }.take(100)
            chatDao.updateChatSummary(
                chatId = chatId,
                preview = safePreview,
                provider = provider.name,
                modelName = safeModel,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteChat(chatId: String): Result<Unit> {
        return try {
            chatDao.deleteChat(chatId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        chatId: String,
        role: MessageRole,
        content: String,
        hasImage: Boolean,
        imageThumbBase64: String?,
        provider: AiProvider,
        modelName: String
    ): Result<String> {
        return try {
            val safeContent = content.take(50_000)
            require(hasImage || safeContent.isNotEmpty()) { "Message content cannot be empty." }
            val safeModel = modelName.trim().ifEmpty { provider.defaultModel }.take(100)
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()

            chatDao.insertMessage(
                ChatMessageEntity(
                    id = id,
                    chatId = chatId,
                    role = role.name,
                    content = safeContent,
                    hasImage = hasImage,
                    imageThumbBase64 = imageThumbBase64?.take(200_000),
                    provider = provider.name,
                    modelName = safeModel,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMessageContent(
        messageId: String,
        content: String,
        provider: AiProvider,
        modelName: String
    ): Result<Unit> {
        return try {
            val safeContent = content.take(50_000)
            require(safeContent.isNotEmpty()) { "Content cannot be empty." }
            val safeModel = modelName.trim().ifEmpty { provider.defaultModel }.take(100)
            chatDao.updateMessageContent(
                messageId = messageId,
                content = safeContent,
                provider = provider.name,
                modelName = safeModel,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveSettings(settings: AssistantSettings): Result<Unit> {
        return try {
            apiKeyStore.saveAssistantSettings(settings)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeMemories(): Flow<List<AgentMemory>> =
        chatDao.observeMemories().map { list -> list.map { it.toDomain() } }

    fun searchMemories(query: String): Flow<List<AgentMemory>> {
        val clean = query.trim()
        return if (clean.isEmpty()) {
            observeMemories()
        } else {
            chatDao.searchMemories(clean).map { list -> list.map { it.toDomain() } }
        }
    }

    suspend fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        enabled: Boolean = true
    ): Result<String> {
        return try {
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val safeTitle = title.trim().ifEmpty { "Memory" }.take(80)
            val safeContent = content.trim().take(1000)
            require(safeContent.isNotEmpty()) { "Memory content cannot be empty." }

            chatDao.insertMemory(
                AgentMemoryEntity(
                    id = id,
                    title = safeTitle,
                    content = safeContent,
                    category = category.name,
                    enabled = enabled,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        title: String,
        content: String,
        category: MemoryCategory
    ): Result<Unit> {
        return try {
            val safeTitle = title.trim().ifEmpty { "Memory" }.take(80)
            val safeContent = content.trim().take(1000)
            require(safeContent.isNotEmpty()) { "Memory content cannot be empty." }
            chatDao.updateMemory(
                memoryId = memoryId,
                title = safeTitle,
                content = safeContent,
                category = category.name,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryEnabled(memoryId: String, enabled: Boolean): Result<Unit> {
        return try {
            chatDao.toggleMemoryEnabled(
                memoryId = memoryId,
                enabled = enabled,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        return try {
            chatDao.deleteMemory(memoryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAgentConfig(): Flow<AgentAutomationConfig> = apiKeyStore.agentConfig

    fun observeProviderKeys(): Flow<LocalProviderKeys> = apiKeyStore.providerKeys

    suspend fun saveAgentConfig(config: AgentAutomationConfig): Result<Unit> {
        return try {
            apiKeyStore.saveAgentConfig(config)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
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
    ): Result<Unit> {
        return try {
            apiKeyStore.saveAgentIntegrationKeys(
                geminiDirectKey = geminiDirectKey,
                groqKey = groqKey,
                backendBaseUrl = backendBaseUrl,
                backendAuthToken = backendAuthToken,
                liveKitServerUrl = liveKitServerUrl,
                telegramBotToken = telegramBotToken,
                discordBotToken = discordBotToken,
                discordChannelId = discordChannelId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeConversations(): Flow<List<ConversationRecord>> =
        chatDao.observeConversations().map { list -> list.map { it.toDomain() } }

    suspend fun logConversation(
        platform: MessagingPlatform,
        senderName: String,
        senderKey: String,
        incomingMessage: String,
        replyMessage: String,
        confidence: Float,
        deliveryStatus: MessageDeliveryStatus,
        errorDetail: String = ""
    ): Result<String> {
        return try {
            val id = UUID.randomUUID().toString()
            chatDao.insertConversation(
                ConversationRecordEntity(
                    id = id,
                    platform = platform.name,
                    senderName = senderName.trim().take(120),
                    senderKey = senderKey.trim().take(160),
                    incomingMessage = incomingMessage.trim().take(4000),
                    replyMessage = replyMessage.trim().take(4000),
                    confidence = confidence.coerceIn(0f, 1f),
                    deliveryStatus = deliveryStatus.name,
                    errorDetail = errorDetail.take(500),
                    timestamp = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateConversationDelivery(
        id: String,
        replyMessage: String,
        deliveryStatus: MessageDeliveryStatus,
        errorDetail: String = ""
    ): Result<Unit> {
        return try {
            chatDao.updateConversationDelivery(
                id = id,
                replyMessage = replyMessage.trim().take(4000),
                deliveryStatus = deliveryStatus.name,
                errorDetail = errorDetail.take(500)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePendingApprovals(): Flow<List<PendingApproval>> =
        chatDao.observePendingApprovals().map { list -> list.map { it.toDomain() } }

    suspend fun findPendingByDedupeHash(hash: String): PendingApproval? =
        chatDao.findPendingByDedupeHash(hash)?.toDomain()

    suspend fun upsertPendingApproval(approval: PendingApproval): Result<String> {
        return try {
            val id = approval.id.ifBlank { UUID.randomUUID().toString() }
            chatDao.upsertPendingApproval(
                PendingApprovalEntity(
                    id = id,
                    platform = approval.platform,
                    senderName = approval.senderName.trim().take(120),
                    senderKey = approval.senderKey.trim().take(160),
                    dedupeHash = approval.dedupeHash.take(128),
                    originalMessage = approval.originalMessage.take(4000),
                    reasonForHelp = approval.reasonForHelp.take(1000),
                    proposedReply = approval.proposedReply.take(4000),
                    confidence = approval.confidence.coerceIn(0f, 1f),
                    status = approval.status,
                    retryCount = approval.retryCount.coerceAtLeast(0),
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePendingApprovalStatus(
        id: String,
        proposedReply: String,
        status: MessageDeliveryStatus,
        retryCount: Int
    ): Result<Unit> {
        return try {
            chatDao.updatePendingApproval(
                id = id,
                proposedReply = proposedReply.take(4000),
                status = status.name,
                retryCount = retryCount.coerceAtLeast(0),
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePendingApproval(id: String): Result<Unit> {
        return try {
            chatDao.deletePendingApproval(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeVoiceCallHistory(): Flow<List<VoiceCallHistory>> =
        chatDao.observeVoiceCallHistory().map { list -> list.map { it.toDomain() } }

    suspend fun recordVoiceCall(
        platform: MessagingPlatform,
        senderName: String,
        outcome: VoiceCallOutcome,
        durationSec: Int,
        summary: String,
        recordedWithConsent: Boolean
    ): Result<String> {
        return try {
            val id = UUID.randomUUID().toString()
            chatDao.insertVoiceCallHistory(
                VoiceCallHistoryEntity(
                    id = id,
                    platform = platform.name,
                    senderName = senderName.trim().take(120),
                    outcome = outcome.name,
                    durationSec = durationSec.coerceAtLeast(0),
                    summary = summary.trim().take(1500),
                    recordedWithConsent = recordedWithConsent,
                    timestamp = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeContactMemoryRules(): Flow<List<ContactMemoryRule>> =
        chatDao.observeContactMemoryRules().map { list -> list.map { it.toDomain() } }

    suspend fun getContactMemoryRule(contactKey: String): ContactMemoryRule? =
        chatDao.getContactMemoryRule(contactKey)?.toDomain()

    suspend fun upsertContactMemoryRule(rule: ContactMemoryRule): Result<Unit> {
        return try {
            val cleanKey = rule.contactKey.trim().take(160)
            require(cleanKey.isNotEmpty()) { "Contact key cannot be empty." }
            chatDao.upsertContactMemoryRule(
                ContactMemoryRuleEntity(
                    contactKey = cleanKey,
                    displayName = rule.displayName.trim().ifEmpty { cleanKey }.take(120),
                    platform = rule.platform,
                    allowMemory = rule.allowMemory,
                    allowAutoSend = rule.allowAutoSend,
                    preferredLanguage = rule.preferredLanguage.ifBlank { "auto" },
                    notes = rule.notes.trim().take(500),
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteContactMemoryRule(contactKey: String): Result<Unit> {
        return try {
            chatDao.deleteContactMemoryRule(contactKey)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeFavoriteAccounts(): Flow<List<FavoriteAccount>> =
        chatDao.observeFavoriteAccounts().map { list -> list.map { it.toDomain() } }

    suspend fun saveFavoriteAccount(
        platform: SocialPlatform,
        handle: String,
        displayName: String,
        profileUrl: String,
        bio: String = "",
        notes: String = ""
    ): Result<String> {
        return try {
            val cleanHandle = handle.trim().ifEmpty { displayName.trim() }.take(80)
            val cleanName = displayName.trim().ifEmpty { cleanHandle }.take(120)
            val cleanUrl = profileUrl.trim().take(500)
            require(cleanName.isNotEmpty() && cleanUrl.isNotEmpty()) {
                "Account name and URL cannot be empty."
            }
            val stableId = "${platform.name}:${cleanHandle.lowercase()}"
            chatDao.insertFavoriteAccount(
                FavoriteAccountEntity(
                    id = stableId,
                    platform = platform.name,
                    handle = cleanHandle,
                    displayName = cleanName,
                    profileUrl = cleanUrl,
                    bio = bio.trim().take(400),
                    notes = notes.trim().take(300),
                    createdAt = System.currentTimeMillis()
                )
            )
            Result.success(stableId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeFavoriteAccount(accountId: String): Result<Unit> {
        return try {
            chatDao.deleteFavoriteAccount(accountId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun defaultSettings(): AssistantSettings = AssistantSettings(
            assistantName = "SRS AI",
            personality = AiPersonality.FRIENDLY.name,
            customSystemPrompt = "",
            languageCode = AppLanguage.BN.code,
            themeMode = ThemePreference.DARK.name,
            provider = AiProvider.GEMINI.name,
            modelName = AiProvider.GEMINI.defaultModel,
            customEndpointUrl = "",
            autoSpeakReplies = false,
            enabledSkills = AgentSkillId.defaultIds()
        )
    }
}
