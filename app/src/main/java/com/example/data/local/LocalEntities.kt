package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AgentMemory
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ContactMemoryRule
import com.example.data.model.ConversationRecord
import com.example.data.model.FavoriteAccount
import com.example.data.model.PendingApproval
import com.example.data.model.VoiceCallHistory

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val lastMessagePreview: String,
    val provider: String,
    val modelName: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): ChatSession = ChatSession(
        id = id,
        title = title,
        lastMessagePreview = lastMessagePreview,
        provider = provider,
        modelName = modelName,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["chatId"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val role: String,
    val content: String,
    val hasImage: Boolean,
    val imageThumbBase64: String?,
    val provider: String,
    val modelName: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): ChatMessage = ChatMessage(
        id = id,
        chatId = chatId,
        role = role,
        content = content,
        hasImage = hasImage,
        imageThumbBase64 = imageThumbBase64,
        provider = provider,
        modelName = modelName,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "agent_memories")
data class AgentMemoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): AgentMemory = AgentMemory(
        id = id,
        title = title,
        content = content,
        category = category,
        enabled = enabled,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "favorite_accounts")
data class FavoriteAccountEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val handle: String,
    val displayName: String,
    val profileUrl: String,
    val bio: String,
    val notes: String,
    val createdAt: Long
) {
    fun toDomain(): FavoriteAccount = FavoriteAccount(
        id = id,
        platform = platform,
        handle = handle,
        displayName = displayName,
        profileUrl = profileUrl,
        bio = bio,
        notes = notes,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "conversation_records",
    indices = [Index(value = ["timestamp"]), Index(value = ["senderKey"])]
)
data class ConversationRecordEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val senderName: String,
    val senderKey: String,
    val incomingMessage: String,
    val replyMessage: String,
    val confidence: Float,
    val deliveryStatus: String,
    val errorDetail: String,
    val timestamp: Long
) {
    fun toDomain(): ConversationRecord = ConversationRecord(
        id = id,
        platform = platform,
        senderName = senderName,
        senderKey = senderKey,
        incomingMessage = incomingMessage,
        replyMessage = replyMessage,
        confidence = confidence,
        deliveryStatus = deliveryStatus,
        errorDetail = errorDetail,
        timestamp = timestamp
    )
}

@Entity(
    tableName = "pending_approvals",
    indices = [Index(value = ["dedupeHash"]), Index(value = ["updatedAt"])]
)
data class PendingApprovalEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val senderName: String,
    val senderKey: String,
    val dedupeHash: String,
    val originalMessage: String,
    val reasonForHelp: String,
    val proposedReply: String,
    val confidence: Float,
    val status: String,
    val retryCount: Int,
    val updatedAt: Long
) {
    fun toDomain(): PendingApproval = PendingApproval(
        id = id,
        platform = platform,
        senderName = senderName,
        senderKey = senderKey,
        dedupeHash = dedupeHash,
        originalMessage = originalMessage,
        reasonForHelp = reasonForHelp,
        proposedReply = proposedReply,
        confidence = confidence,
        status = status,
        retryCount = retryCount,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "voice_call_history",
    indices = [Index(value = ["timestamp"])]
)
data class VoiceCallHistoryEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val senderName: String,
    val outcome: String,
    val durationSec: Int,
    val summary: String,
    val recordedWithConsent: Boolean,
    val timestamp: Long
) {
    fun toDomain(): VoiceCallHistory = VoiceCallHistory(
        id = id,
        platform = platform,
        senderName = senderName,
        outcome = outcome,
        durationSec = durationSec,
        summary = summary,
        recordedWithConsent = recordedWithConsent,
        timestamp = timestamp
    )
}

@Entity(tableName = "contact_memory_rules")
data class ContactMemoryRuleEntity(
    @PrimaryKey val contactKey: String,
    val displayName: String,
    val platform: String,
    val allowMemory: Boolean,
    val allowAutoSend: Boolean,
    val preferredLanguage: String,
    val notes: String,
    val updatedAt: Long
) {
    fun toDomain(): ContactMemoryRule = ContactMemoryRule(
        contactKey = contactKey,
        displayName = displayName,
        platform = platform,
        allowMemory = allowMemory,
        allowAutoSend = allowAutoSend,
        preferredLanguage = preferredLanguage,
        notes = notes,
        updatedAt = updatedAt
    )
}
