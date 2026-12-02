package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeChats(): Flow<List<ChatSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatSessionEntity)

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :chatId")
    suspend fun renameChat(chatId: String, title: String, updatedAt: Long)

    @Query(
        "UPDATE chat_sessions SET lastMessagePreview = :preview, provider = :provider, " +
            "modelName = :modelName, updatedAt = :updatedAt WHERE id = :chatId"
    )
    suspend fun updateChatSummary(
        chatId: String,
        preview: String,
        provider: String,
        modelName: String,
        updatedAt: Long
    )

    @Query("DELETE FROM chat_sessions WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeMessages(chatId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query(
        "UPDATE chat_messages SET content = :content, provider = :provider, " +
            "modelName = :modelName, updatedAt = :updatedAt WHERE id = :messageId"
    )
    suspend fun updateMessageContent(
        messageId: String,
        content: String,
        provider: String,
        modelName: String,
        updatedAt: Long
    )

    @Query("SELECT * FROM agent_memories ORDER BY updatedAt DESC")
    fun observeMemories(): Flow<List<AgentMemoryEntity>>

    @Query(
        "SELECT * FROM agent_memories " +
            "WHERE LOWER(title) LIKE '%' || LOWER(:query) || '%' " +
            "OR LOWER(content) LIKE '%' || LOWER(:query) || '%' " +
            "OR LOWER(category) LIKE '%' || LOWER(:query) || '%' " +
            "ORDER BY updatedAt DESC"
    )
    fun searchMemories(query: String): Flow<List<AgentMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: AgentMemoryEntity)

    @Query(
        "UPDATE agent_memories SET title = :title, content = :content, " +
            "category = :category, updatedAt = :updatedAt WHERE id = :memoryId"
    )
    suspend fun updateMemory(
        memoryId: String,
        title: String,
        content: String,
        category: String,
        updatedAt: Long
    )

    @Query("UPDATE agent_memories SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :memoryId")
    suspend fun toggleMemoryEnabled(memoryId: String, enabled: Boolean, updatedAt: Long)

    @Query("DELETE FROM agent_memories WHERE id = :memoryId")
    suspend fun deleteMemory(memoryId: String)

    @Query("SELECT * FROM favorite_accounts ORDER BY createdAt DESC")
    fun observeFavoriteAccounts(): Flow<List<FavoriteAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteAccount(account: FavoriteAccountEntity)

    @Query("DELETE FROM favorite_accounts WHERE id = :accountId")
    suspend fun deleteFavoriteAccount(accountId: String)

    @Query("SELECT * FROM conversation_records ORDER BY timestamp DESC LIMIT 200")
    fun observeConversations(): Flow<List<ConversationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(record: ConversationRecordEntity)

    @Query(
        "UPDATE conversation_records SET replyMessage = :replyMessage, " +
            "deliveryStatus = :deliveryStatus, errorDetail = :errorDetail WHERE id = :id"
    )
    suspend fun updateConversationDelivery(
        id: String,
        replyMessage: String,
        deliveryStatus: String,
        errorDetail: String
    )

    @Query("SELECT * FROM pending_approvals ORDER BY updatedAt DESC")
    fun observePendingApprovals(): Flow<List<PendingApprovalEntity>>

    @Query("SELECT * FROM pending_approvals WHERE dedupeHash = :hash LIMIT 1")
    suspend fun findPendingByDedupeHash(hash: String): PendingApprovalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingApproval(approval: PendingApprovalEntity)

    @Query(
        "UPDATE pending_approvals SET proposedReply = :proposedReply, status = :status, " +
            "retryCount = :retryCount, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updatePendingApproval(
        id: String,
        proposedReply: String,
        status: String,
        retryCount: Int,
        updatedAt: Long
    )

    @Query("DELETE FROM pending_approvals WHERE id = :id")
    suspend fun deletePendingApproval(id: String)

    @Query("SELECT * FROM voice_call_history ORDER BY timestamp DESC LIMIT 100")
    fun observeVoiceCallHistory(): Flow<List<VoiceCallHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoiceCallHistory(entry: VoiceCallHistoryEntity)

    @Query("SELECT * FROM contact_memory_rules ORDER BY updatedAt DESC")
    fun observeContactMemoryRules(): Flow<List<ContactMemoryRuleEntity>>

    @Query("SELECT * FROM contact_memory_rules WHERE contactKey = :contactKey LIMIT 1")
    suspend fun getContactMemoryRule(contactKey: String): ContactMemoryRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContactMemoryRule(rule: ContactMemoryRuleEntity)

    @Query("DELETE FROM contact_memory_rules WHERE contactKey = :contactKey")
    suspend fun deleteContactMemoryRule(contactKey: String)
}
