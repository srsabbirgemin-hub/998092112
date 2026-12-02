package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.agent.AutoReplyEngine
import com.example.data.local.ApiKeyStore
import com.example.data.local.SrsDatabase
import com.example.data.model.AgentAutomationConfig
import com.example.data.model.AiProvider
import com.example.data.model.ContactMemoryRule
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageRole
import com.example.data.model.MessagingPlatform
import com.example.data.model.SocialPlatform
import com.example.data.model.VoiceCallOutcome
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SRS AI", appName)
    }

    @Test
    fun `local room chat repository persists chats messages memories and settings without auth`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SrsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ChatRepository(db.chatDao(), ApiKeyStore(context))

            val chatId = repo.createChat(
                title = "Local Chat",
                preview = "Hello",
                provider = AiProvider.GEMINI,
                modelName = AiProvider.GEMINI.defaultModel
            ).getOrThrow()

            repo.addMessage(
                chatId = chatId,
                role = MessageRole.USER,
                content = "Hello SRS AI",
                hasImage = false,
                imageThumbBase64 = null,
                provider = AiProvider.GEMINI,
                modelName = AiProvider.GEMINI.defaultModel
            ).getOrThrow()

            val chats = repo.observeChats().first()
            assertEquals(1, chats.size)
            assertEquals("Local Chat", chats.first().title)

            val messages = repo.observeMessages(chatId).first()
            assertEquals(1, messages.size)
            assertEquals("Hello SRS AI", messages.first().content)

            repo.renameChat(chatId, "Renamed Chat").getOrThrow()
            assertEquals("Renamed Chat", repo.observeChats().first().first().title)

            val memId = repo.addMemory(
                title = "Preference",
                content = "Likes Kotlin",
                category = MemoryCategory.PREFERENCE
            ).getOrThrow()
            assertEquals(1, repo.observeMemories().first().size)

            repo.toggleMemoryEnabled(memId, false).getOrThrow()
            assertEquals(false, repo.observeMemories().first().first().enabled)

            repo.deleteChat(chatId).getOrThrow()
            assertTrue(repo.observeChats().first().isEmpty())
            assertTrue(repo.observeMessages(chatId).first().isEmpty())

            val customSettings = ChatRepository.defaultSettings().copy(
                provider = AiProvider.GROQ.name,
                modelName = AiProvider.GROQ.defaultModel
            )
            repo.saveSettings(customSettings).getOrThrow()
            val savedSettings = repo.observeSettings().first()
            assertEquals(AiProvider.GROQ.name, savedSettings.provider)

            val favId = repo.saveFavoriteAccount(
                platform = SocialPlatform.YOUTUBE,
                handle = "@androiddevelopers",
                displayName = "Android Developers",
                profileUrl = "https://www.youtube.com/@androiddevelopers",
                bio = "Official Android channel"
            ).getOrThrow()
            val favs = repo.observeFavoriteAccounts().first()
            assertEquals(1, favs.size)
            assertEquals("Android Developers", favs.first().displayName)

            repo.removeFavoriteAccount(favId).getOrThrow()
            assertTrue(repo.observeFavoriteAccounts().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `agent dashboard repository persists memory edits, contact rules, call history, and safe pending approvals`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SrsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = ApiKeyStore(context)
            val repo = ChatRepository(db.chatDao(), store)

            val defaultConfig = repo.observeAgentConfig().first()
            assertTrue(defaultConfig.agentEnabled)
            assertFalse(defaultConfig.autoReplyEnabled)
            assertFalse(defaultConfig.consentCallRecording)
            assertTrue(defaultConfig.voiceCallEnabled)

            val memId = repo.addMemory("Office Hours", "Busy 9-5", MemoryCategory.WORKFLOW).getOrThrow()
            repo.updateMemory(memId, "Office Timing", "Free after 6 PM", MemoryCategory.WORKFLOW).getOrThrow()
            val found = repo.searchMemories("6 PM").first()
            assertEquals(1, found.size)
            assertEquals("Office Timing", found.first().title)

            repo.upsertContactMemoryRule(
                ContactMemoryRule(
                    contactKey = "WHATSAPP:rahim",
                    displayName = "Rahim",
                    platform = MessagingPlatform.WHATSAPP.name,
                    allowMemory = true,
                    allowAutoSend = false,
                    preferredLanguage = "bn"
                )
            ).getOrThrow()
            val rules = repo.observeContactMemoryRules().first()
            assertEquals(1, rules.size)
            assertFalse(rules.first().allowAutoSend)

            // Disable voice service launch in this JVM test by setting voiceCallEnabled = false while verifying zero-guessing approval queue
            AutoReplyEngine.clearDedupeCacheForTests()
            val outcome = AutoReplyEngine.handleIncomingMessage(
                context = context,
                repository = repo,
                platform = MessagingPlatform.WHATSAPP,
                senderName = "Rahim",
                senderKey = "WHATSAPP:rahim",
                messageText = "Kal ki 10 tay meeting?",
                memories = found,
                settings = ChatRepository.defaultSettings(),
                keys = LocalProviderKeys(),
                config = AgentAutomationConfig(agentEnabled = true, autoReplyEnabled = false, voiceCallEnabled = false)
            )
            assertEquals(MessageDeliveryStatus.READY_FOR_APPROVAL, outcome.status)
            assertEquals(1, repo.observePendingApprovals().first().size)
            assertEquals(1, repo.observeConversations().first().size)

            repo.recordVoiceCall(
                platform = MessagingPlatform.WHATSAPP,
                senderName = "Rahim",
                outcome = VoiceCallOutcome.ANSWERED_APPROVED,
                durationSec = 42,
                summary = "Approved meeting reply",
                recordedWithConsent = false
            ).getOrThrow()
            val calls = repo.observeVoiceCallHistory().first()
            assertEquals(1, calls.size)
            assertEquals(42, calls.first().durationSec)
        } finally {
            db.close()
        }
    }

    @Test
    fun `manifest resolves incoming ai call activity and background services`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val activityIntent = android.content.Intent(
            context,
            com.example.ui.call.IncomingAiCallActivity::class.java
        )
        assertTrue(pm.resolveActivity(activityIntent, 0) != null)

        val fgIntent = android.content.Intent(
            context,
            com.example.agent.AiCallForegroundService::class.java
        )
        assertTrue(pm.resolveService(fgIntent, 0) != null)

        val listenerIntent = android.content.Intent(
            context,
            com.example.agent.AiMessagingNotificationListener::class.java
        )
        assertTrue(pm.resolveService(listenerIntent, 0) != null)
    }

    @Test
    fun `main activity launches directly into chat without auth or crash`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java)
            .create()
            .start()
            .resume()
        val activity = controller.get()
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }
}
