package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        AgentMemoryEntity::class,
        FavoriteAccountEntity::class,
        ConversationRecordEntity::class,
        PendingApprovalEntity::class,
        VoiceCallHistoryEntity::class,
        ContactMemoryRuleEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SrsDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: SrsDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_accounts` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `handle` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `profileUrl` TEXT NOT NULL,
                        `bio` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `conversation_records` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `senderKey` TEXT NOT NULL,
                        `incomingMessage` TEXT NOT NULL,
                        `replyMessage` TEXT NOT NULL,
                        `confidence` REAL NOT NULL,
                        `deliveryStatus` TEXT NOT NULL,
                        `errorDetail` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conversation_records_timestamp` ON `conversation_records` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conversation_records_senderKey` ON `conversation_records` (`senderKey`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_approvals` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `senderKey` TEXT NOT NULL,
                        `dedupeHash` TEXT NOT NULL,
                        `originalMessage` TEXT NOT NULL,
                        `reasonForHelp` TEXT NOT NULL,
                        `proposedReply` TEXT NOT NULL,
                        `confidence` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_approvals_dedupeHash` ON `pending_approvals` (`dedupeHash`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_approvals_updatedAt` ON `pending_approvals` (`updatedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `voice_call_history` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `outcome` TEXT NOT NULL,
                        `durationSec` INTEGER NOT NULL,
                        `summary` TEXT NOT NULL,
                        `recordedWithConsent` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_voice_call_history_timestamp` ON `voice_call_history` (`timestamp`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `contact_memory_rules` (
                        `contactKey` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `allowMemory` INTEGER NOT NULL,
                        `allowAutoSend` INTEGER NOT NULL,
                        `preferredLanguage` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`contactKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SrsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SrsDatabase::class.java,
                    "srs_ai_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
