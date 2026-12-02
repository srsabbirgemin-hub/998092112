package com.example

import com.example.agent.AuthorizedReplyBridge
import com.example.agent.AutoReplyEngine
import com.example.agent.LiveKitCallClient
import com.example.agent.OwnerVoiceAction
import com.example.data.ai.AiEngineRepository
import com.example.data.model.AgentMemory
import com.example.data.model.AgentSkillId
import com.example.data.model.AiProvider
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageRole
import com.example.data.model.MessagingPlatform
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialProfileResult
import com.example.skills.AgentMemorySkill
import com.example.skills.CaspianSkill
import com.example.skills.ChatwootSkill
import com.example.skills.ComposioAction
import com.example.skills.ComposioSkill
import com.example.skills.CurrencyCryptoSkill
import com.example.skills.MathSandboxSkill
import com.example.skills.OmniRouteSkill
import com.example.skills.ReplicaSubSkill
import com.example.skills.SocialMediaSearchSkill
import com.example.skills.StagehandSkill
import com.example.skills.WeatherSkill
import com.example.skills.WebBrowserSkill
import com.example.skills.WikipediaLiveSkill
import com.example.ui.strings.getStrings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun free_gemini_models_are_configured_without_paid_only_models() {
        assertEquals("gemini-3.8-flash", AiProvider.GEMINI.defaultModel)
        assertTrue(AiProvider.GEMINI.availableModels.contains("gemini-3.8-flash"))
        assertTrue(AiProvider.GEMINI.availableModels.contains("gemini-3.5-flash-lite"))
        assertFalse(AiProvider.GEMINI.availableModels.contains("gemini-4-argon"))
    }

    @Test
    fun normalize_alternating_history_enforces_user_model_order() {
        val raw = listOf(
            ChatMessage(id = "0", role = MessageRole.ASSISTANT.name, content = "Leading model"),
            ChatMessage(id = "1", role = MessageRole.USER.name, content = "Hi"),
            ChatMessage(id = "2", role = MessageRole.USER.name, content = "Are you there?"),
            ChatMessage(id = "3", role = MessageRole.ASSISTANT.name, content = "Yes!"),
            ChatMessage(id = "4", role = MessageRole.USER.name, content = "Trailing user")
        )
        val normalized = AiEngineRepository.normalizeAlternatingHistory(raw)
        assertEquals(2, normalized.size)
        assertTrue(normalized[0].isUser)
        assertEquals("Hi\nAre you there?", normalized[0].text)
        assertFalse(normalized[1].isUser)
        assertEquals("Yes!", normalized[1].text)
    }

    @Test
    fun bilingual_strings_are_non_empty_in_bengali_and_english() {
        val bn = getStrings(AppLanguage.BN)
        val en = getStrings(AppLanguage.EN)
        assertEquals("SRS AI", bn.appName)
        assertEquals("SRS AI", en.appName)
        assertTrue(bn.quickPrompts.size == 4)
        assertTrue(en.quickPrompts.size == 4)
        assertEquals(17, AgentSkillId.entries.size)
        AgentSkillId.entries.forEach { skill ->
            assertTrue(bn.skillName(skill).isNotBlank())
            assertTrue(en.skillName(skill).isNotBlank())
            assertTrue(bn.skillDesc(skill).isNotBlank())
            assertTrue(en.skillDesc(skill).isNotBlank())
        }
    }

    @Test
    fun math_sandbox_evaluates_arithmetic_and_rejects_prose() {
        assertEquals("17", MathSandboxSkill.tryEvaluateExpression("2 + 3 * 5"))
        assertEquals("12", MathSandboxSkill.tryEvaluateExpression("sqrt(144)"))
        assertEquals("1024", MathSandboxSkill.tryEvaluateExpression("2^10"))
        assertNull(MathSandboxSkill.tryEvaluateExpression("Hello how are you 2day?"))
    }

    @Test
    fun web_browser_skill_extracts_clean_urls() {
        val urls = WebBrowserSkill.extractUrls(
            "Check https://example.com/docs, and also http://kotlinlang.org!"
        )
        assertEquals(listOf("https://example.com/docs", "http://kotlinlang.org"), urls)
    }

    @Test
    fun stagehand_parses_interactive_dom_elements() {
        val html = """
            <html><head><title>Demo</title></head>
            <body>
                <h1>Welcome</h1>
                <input id="email" type="email" placeholder="Your Email">
                <button id="submit-btn">Continue</button>
                <a href="https://example.com/docs">Read Docs</a>
            </body></html>
        """.trimIndent()
        val obs = StagehandSkill.parseHtmlObservation("https://example.com", "Demo", html)
        assertEquals("Demo", obs.title)
        assertEquals(listOf("Welcome"), obs.headings)
        assertTrue(obs.interactiveElements.any { it.tag == "button" && it.selectorHint == "#submit-btn" })
        assertTrue(obs.interactiveElements.any { it.tag == "input" && it.selectorHint == "#email" })
    }

    @Test
    fun composio_parses_actions_and_github_slugs() {
        val slugs = ComposioSkill.extractGitHubRepoSlugs(
            "Check https://github.com/browserbase/stagehand.git and https://github.com/ComposioHQ/composio.git"
        )
        assertEquals(listOf("browserbase" to "stagehand", "ComposioHQ" to "composio"), slugs)

        val msg = "Done! [[COMPOSIO_ACTION: EMAIL | to=test@example.com | subject=Hello | body=Hi there]]"
        val actions = ComposioSkill.parseActions(msg)
        assertEquals(1, actions.size)
        val email = actions.first() as ComposioAction.Email
        assertEquals("test@example.com", email.to)
        assertEquals("Done!", ComposioSkill.stripActionTags(msg))
    }

    @Test
    fun caspian_computes_deterministic_csv_and_json_metrics() {
        val csv = """
            item,qty,revenue
            Laptop,2,2400
            Mouse,8,160
        """.trimIndent()
        val csvReport = CaspianSkill.analyzeRawData(csv)
        assertEquals("CSV", csvReport?.format)
        assertEquals(2, csvReport?.rowCount)
        assertEquals(listOf("item", "qty", "revenue"), csvReport?.columns)
        assertTrue(csvReport?.numericSummaries?.any { it.contains("revenue (n=2): sum=2560, avg=1280, min=160, max=2400") } == true)

        val json = """[{"sku":"A1","price":10.5},{"sku":"A2","price":19.5}]"""
        val jsonReport = CaspianSkill.analyzeRawData(json)
        assertEquals("JSON", jsonReport?.format)
        assertEquals(2, jsonReport?.rowCount)
        assertTrue(jsonReport?.numericSummaries?.any { it.contains("price (n=2): sum=30, avg=15, min=10.5, max=19.5") } == true)
    }

    @Test
    fun chatwoot_parses_open_conversations_payload() {
        val sampleJson = """
            {
              "data": {
                "payload": [
                  {
                    "id": 42,
                    "status": "open",
                    "unread_count": 2,
                    "meta": {
                      "channel": "Channel::WebWidget",
                      "sender": { "name": "Nadia Rahman" }
                    },
                    "messages": [
                      { "content": "Order #1092 hasn't arrived yet." }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val convs = ChatwootSkill.parseConversationsResponse(sampleJson)
        assertEquals(1, convs.size)
        assertEquals(42L, convs[0].id)
        assertEquals("Nadia Rahman", convs[0].contactName)
        assertEquals("WebWidget", convs[0].inboxName)
        assertEquals("Order #1092 hasn't arrived yet.", convs[0].lastMessage)
    }

    @Test
    fun wikipedia_skill_extracts_queries_and_parses_summary() {
        assertEquals("Quantum computing", WikipediaLiveSkill.extractExplicitQuery("wiki: Quantum computing"))
        assertEquals("বাংলাদেশ", WikipediaLiveSkill.extractExplicitQuery("উইকি: বাংলাদেশ"))
        assertNull(WikipediaLiveSkill.extractExplicitQuery("Just a regular chat message"))

        val searchJson = """["kotlin",["Kotlin (programming language)"],[""],["https://en.wikipedia.org/wiki/Kotlin"]]"""
        assertEquals("Kotlin (programming language)", WikipediaLiveSkill.parseOpenSearchTopTitle(searchJson))

        val summaryJson = """
            {
              "title": "Kotlin",
              "description": "Cross-platform programming language",
              "extract": "Kotlin is a cross-platform, statically typed language.",
              "content_urls": { "desktop": { "page": "https://en.wikipedia.org/wiki/Kotlin_(programming_language)" } }
            }
        """.trimIndent()
        val snap = WikipediaLiveSkill.parseSummaryJson(summaryJson, "en")
        assertEquals("Kotlin", snap?.title)
        assertTrue(snap?.extract?.contains("statically typed") == true)
    }

    @Test
    fun weather_skill_detects_cities_and_parses_open_meteo_payload() {
        assertEquals("Tokyo", WeatherSkill.extractCityFromPrompt("What is the weather in Tokyo right now?"))
        assertEquals("Dhaka", WeatherSkill.extractCityFromPrompt("আজকের ঢাকার আবহাওয়া কেমন?"))
        assertNull(WeatherSkill.extractCityFromPrompt("Write a poem about rain"))

        val forecastJson = """
            {
              "current": {
                "temperature_2m": 29.5,
                "apparent_temperature": 32.0,
                "relative_humidity_2m": 74,
                "weather_code": 2,
                "wind_speed_10m": 12.4
              },
              "daily": {
                "time": ["2026-12-02"],
                "temperature_2m_max": [31.0],
                "temperature_2m_min": [22.0],
                "weather_code": [0]
              }
            }
        """.trimIndent()
        val snap = WeatherSkill.parseForecastJson(forecastJson, "Dhaka, Bangladesh", 23.81, 90.41)
        assertEquals(29.5, snap?.temperatureC ?: 0.0, 0.01)
        assertEquals("Partly cloudy", snap?.conditionLabel)
        assertEquals(1, snap?.dailySummary?.size)
    }

    @Test
    fun currency_crypto_skill_detects_queries_and_parses_rates() {
        assertTrue(CurrencyCryptoSkill.isFinanceQuery("Convert 100 USD to BDT"))
        assertTrue(CurrencyCryptoSkill.isFinanceQuery("আজকে বিটকয়েন এর দাম কত?"))
        assertFalse(CurrencyCryptoSkill.isFinanceQuery("Explain Compose LazyColumn"))

        val fxJson = """{"rates":{"BDT":119.5,"EUR":0.92}}"""
        val fx = CurrencyCryptoSkill.parseFiatRatesJson(fxJson)
        assertEquals(119.5, fx["BDT"] ?: 0.0, 0.01)

        val cryptoJson = """{"bitcoin":{"usd":95000},"ethereum":{"usd":3400}}"""
        val crypto = CurrencyCryptoSkill.parseCryptoJson(cryptoJson)
        assertEquals(95000.0, crypto["Bitcoin (BTC)"] ?: 0.0, 0.01)
    }

    @Test
    fun replica_skill_pack_has_all_11_claude_skills_and_detects_commands() {
        assertEquals(11, ReplicaSubSkill.entries.size)
        assertEquals(ReplicaSubSkill.ENTREPRENEUR, ReplicaSubSkill.detectInPrompt("Run /replica-entrepreneur on Notion"))
        assertEquals(ReplicaSubSkill.ARCHITECT, ReplicaSubSkill.detectInPrompt("/replica-architect invoice app"))
        assertNull(ReplicaSubSkill.detectInPrompt("hello world"))
        ReplicaSubSkill.entries.forEach { s ->
            assertTrue(s.titleBn.isNotBlank())
            assertTrue(s.titleEn.isNotBlank())
            assertTrue(s.systemRole.isNotBlank())
        }
    }

    @Test
    fun omniroute_skill_normalizes_urls_and_parses_models() {
        assertEquals(
            "http://localhost:20128/v1/chat/completions",
            OmniRouteSkill.normalizeChatCompletionsUrl("http://localhost:20128/v1/")
        )
        assertEquals(
            "https://gateway.example.com/v1/models",
            OmniRouteSkill.normalizeModelsUrl("https://gateway.example.com")
        )
        val modelsJson = """{"data":[{"id":"auto"},{"id":"deepseek/deepseek-chat"}]}"""
        assertEquals(listOf("auto", "deepseek/deepseek-chat"), OmniRouteSkill.parseModelsResponse(modelsJson))
    }

    @Test
    fun agentmemory_skill_ranks_relevant_memories_first() {
        val m1 = AgentMemory(id = "1", title = "Food", content = "Likes tea", category = MemoryCategory.PREFERENCE.name, updatedAt = 2000L)
        val m2 = AgentMemory(id = "2", title = "Android Stack", content = "Builds apps in Kotlin and Jetpack Compose", category = MemoryCategory.PROJECT.name, updatedAt = 1000L)
        val ranked = AgentMemorySkill.rankRelevantMemories("Help me write Jetpack Compose UI in Kotlin", listOf(m1, m2))
        assertEquals("2", ranked.first().id)
    }

    @Test
    fun browser_use_extracts_indexed_interactive_elements() {
        val html = """
            <html><head><title>Store</title></head>
            <body>
                <button>Buy Now</button>
                <input type="email" placeholder="Enter email">
                <a href="https://example.com/pricing">Pricing</a>
            </body></html>
        """.trimIndent()
        val snap = WebBrowserSkill.parseHtmlToSnapshot("https://example.com", "example.com", html)
        assertEquals("Store", snap.title)
        assertEquals(3, snap.interactiveElements.size)
        assertEquals(0, snap.interactiveElements[0].index)
        assertEquals("Buy Now", snap.interactiveElements[0].label)
    }

    @Test
    fun social_media_skill_detects_all_6_platforms_and_example_commands() {
        assertEquals(6, SocialPlatform.entries.size)

        val funnyCmd = SocialMediaSearchSkill.detectSocialCommand("Search funny videos on YouTube and TikTok.")
        assertTrue(funnyCmd != null && funnyCmd.searchVideos)
        assertEquals(listOf(SocialPlatform.YOUTUBE, SocialPlatform.TIKTOK), funnyCmd?.platforms)

        val fbCmd = SocialMediaSearchSkill.detectSocialCommand("Find public Facebook pages about technology.")
        assertTrue(fbCmd != null && fbCmd.searchProfiles)
        assertEquals(listOf(SocialPlatform.FACEBOOK), fbCmd?.platforms)
        assertTrue(fbCmd?.cleanedQuery?.contains("technology", ignoreCase = true) == true)

        val usernameCmd = SocialMediaSearchSkill.detectSocialCommand("Search a username across supported platforms.")
        assertTrue(usernameCmd != null && usernameCmd.searchProfiles)
        assertEquals(6, usernameCmd?.platforms?.size)

        val aiVideosCmd = SocialMediaSearchSkill.detectSocialCommand("Show me the latest public videos about AI.")
        assertTrue(aiVideosCmd != null && aiVideosCmd.searchVideos)
        assertEquals(6, aiVideosCmd?.platforms?.size)

        val friendCmd = SocialMediaSearchSkill.detectSocialCommand("Prepare a friend request for my approval.")
        assertTrue(friendCmd != null && friendCmd.prepareFollowApproval)
    }

    @Test
    fun social_media_skill_parses_youtube_initial_data_and_telegram_opengraph() {
        val sampleYtJson = """
            {
              "contents": {
                "twoColumnSearchResultsRenderer": {
                  "primaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "itemSectionRenderer": {
                            "contents": [
                              {
                                "videoRenderer": {
                                  "videoId": "dQw4w9WgXcQ",
                                  "title": { "runs": [ { "text": "AI Agents Demo 2026" } ] },
                                  "ownerText": { "runs": [ { "text": "Tech Lab" } ] },
                                  "shortViewCountText": { "simpleText": "120K views" },
                                  "publishedTimeText": { "simpleText": "2 days ago" },
                                  "lengthText": { "simpleText": "08:15" }
                                }
                              },
                              {
                                "channelRenderer": {
                                  "channelId": "UC12345",
                                  "title": { "simpleText": "Tech Lab Official" },
                                  "subscriberCountText": { "simpleText": "450K subscribers" },
                                  "descriptionSnippet": { "runs": [ { "text": "Public AI tutorials" } ] },
                                  "navigationEndpoint": {
                                    "browseEndpoint": { "canonicalBaseUrl": "/@techlab" }
                                  }
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val videos = SocialMediaSearchSkill.parseYouTubeInitialDataVideos(sampleYtJson)
        assertEquals(1, videos.size)
        assertEquals("AI Agents Demo 2026", videos[0].title)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", videos[0].videoUrl)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", videos[0].thumbnailUrl)

        val channels = SocialMediaSearchSkill.parseYouTubeInitialDataChannels(sampleYtJson)
        assertEquals(1, channels.size)
        assertEquals("@techlab", channels[0].handle)
        assertEquals("https://www.youtube.com/@techlab", channels[0].profileUrl)

        val tgHtml = """
            <html>
              <head>
                <meta property="og:title" content="Telegram News" />
                <meta property="og:description" content="Official announcements channel" />
                <meta property="og:image" content="https://cdn.example.com/tg.jpg" />
              </head>
              <body>
                <div class="tgme_page_extra">42 100 subscribers</div>
              </body>
            </html>
        """.trimIndent()
        val tgMeta = SocialMediaSearchSkill.parseOpenGraphMeta(tgHtml)
        assertEquals("Telegram News", tgMeta.title)
        assertEquals("42 100 subscribers", tgMeta.extraText)
        assertFalse(tgMeta.isLoginWall)

        val profile = SocialProfileResult(
            id = "fb_1",
            platform = SocialPlatform.FACEBOOK,
            displayName = "Tech Page",
            handle = "@techpage",
            profileUrl = SocialPlatform.FACEBOOK.directProfileUrl("techpage")
        )
        val approval = SocialMediaSearchSkill.prepareFollowApproval(profile, "Friend Request")
        assertEquals("Friend Request", approval.actionType)
        assertEquals("https://www.facebook.com/techpage", approval.profileUrl)
    }

    @Test
    fun messaging_platforms_map_packages_and_official_apis_correctly() {
        assertEquals(5, MessagingPlatform.entries.size)
        assertEquals(MessagingPlatform.WHATSAPP, MessagingPlatform.fromPackageName("com.whatsapp"))
        assertEquals(MessagingPlatform.MESSENGER, MessagingPlatform.fromPackageName("com.facebook.orca"))
        assertEquals(MessagingPlatform.TELEGRAM, MessagingPlatform.fromPackageName("org.telegram.messenger"))
        assertEquals(MessagingPlatform.INSTAGRAM, MessagingPlatform.fromPackageName("com.instagram.android"))
        assertEquals(MessagingPlatform.DISCORD, MessagingPlatform.fromPackageName("com.discord"))
        assertNull(MessagingPlatform.fromPackageName("com.unknown.app"))
        assertTrue(MessagingPlatform.TELEGRAM.supportsOfficialApi)
        assertTrue(MessagingPlatform.DISCORD.supportsOfficialApi)
        assertFalse(MessagingPlatform.WHATSAPP.supportsOfficialApi)
    }

    @Test
    fun autoreply_engine_parses_reliability_json_and_deduplicates() {
        val reliableJson = """
            ```json
            {
              "is_reliable": true,
              "confidence": 0.92,
              "proposed_reply": "হ্যাঁ, আমি বিকেল ৫টায় ফ্রি আছি।",
              "reason_for_help": "Matched office schedule memory.",
              "language": "bn"
            }
            ```
        """.trimIndent()
        val parsed = AutoReplyEngine.parseReliabilityDecisionJson(reliableJson, "Gemini")
        assertNotNull(parsed)
        assertTrue(parsed!!.isReliable)
        assertEquals(0.92f, parsed.confidence, 0.001f)
        assertEquals("bn", parsed.suggestedLanguage)

        val uncertainJson = """{"is_reliable":false,"confidence":1.4,"proposed_reply":"","reason_for_help":"Unknown plan"}"""
        val uncertain = AutoReplyEngine.parseReliabilityDecisionJson(uncertainJson, "Groq")
        assertNotNull(uncertain)
        assertFalse(uncertain!!.isReliable)
        assertEquals(1.0f, uncertain.confidence, 0.001f)

        AutoReplyEngine.clearDedupeCacheForTests()
        val hash = AutoReplyEngine.buildDedupeHash(MessagingPlatform.WHATSAPP, "WHATSAPP:arif", "Asba?")
        assertFalse(AutoReplyEngine.isDuplicateRecentlyProcessed(hash, now = 1000L))
        assertTrue(AutoReplyEngine.isDuplicateRecentlyProcessed(hash, now = 5000L))
    }

    @Test
    fun voice_command_interpreter_handles_all_required_english_and_bengali_intents() = runTest {
        val keys = LocalProviderKeys()

        val endCmd = AutoReplyEngine.interpretOwnerVoiceCommand(
            spokenText = "End the call",
            originalMessage = "Are you coming?",
            currentDraft = "Yes",
            preferredLanguage = AppLanguage.EN,
            keys = keys
        )
        assertEquals(OwnerVoiceAction.END_CALL, endCmd.action)

        val endBn = AutoReplyEngine.interpretOwnerVoiceCommand(
            spokenText = "কল কাটো",
            originalMessage = "কখন আসবে?",
            currentDraft = "আসছি",
            preferredLanguage = AppLanguage.BN,
            keys = keys
        )
        assertEquals(OwnerVoiceAction.END_CALL, endBn.action)

        val cancelCmd = AutoReplyEngine.interpretOwnerVoiceCommand(
            spokenText = "Don't send this message.",
            originalMessage = "Loan me money",
            currentDraft = "Sure",
            preferredLanguage = AppLanguage.EN,
            keys = keys
        )
        assertEquals(OwnerVoiceAction.DO_NOT_SEND, cancelCmd.action)

        val memCmd = AutoReplyEngine.interpretOwnerVoiceCommand(
            spokenText = "Remember this information: My office ends at 6 PM.",
            originalMessage = "When are you free?",
            currentDraft = "",
            preferredLanguage = AppLanguage.EN,
            keys = keys
        )
        assertEquals(OwnerVoiceAction.REMEMBER_INFO, memCmd.action)
        assertTrue(memCmd.memoryFactToSave.contains("office ends at 6 PM", ignoreCase = true))

        val bnCmd = AutoReplyEngine.interpretOwnerVoiceCommand(
            spokenText = "Reply in Bengali.",
            originalMessage = "Are you coming?",
            currentDraft = "হ্যাঁ আসব",
            preferredLanguage = AppLanguage.EN,
            keys = keys
        )
        assertEquals(OwnerVoiceAction.REPLY_IN_BENGALI, bnCmd.action)

        val rewriteCmd = AutoReplyEngine.interpretOwnerVoiceCommand(
            spokenText = "Tell him I will come tomorrow.",
            originalMessage = "When will you visit?",
            currentDraft = "",
            preferredLanguage = AppLanguage.EN,
            keys = keys
        )
        assertEquals(OwnerVoiceAction.REWRITE_REPLY, rewriteCmd.action)
        assertEquals("I will come tomorrow.", rewriteCmd.updatedReplyText)
    }

    @Test
    fun livekit_ws_url_and_reply_bridge_validation_are_honest() = runTest {
        assertEquals(
            "wss://lk.example.com/rtc?access_token=abc123&auto_subscribe=1",
            LiveKitCallClient.toLiveKitRtcWsUrl("https://lk.example.com/", "abc123")
        )
        val tgRes = AuthorizedReplyBridge.sendViaTelegramBotApi("", "123456", "Hi")
        assertTrue(tgRes.isFailure)
        val dcRes = AuthorizedReplyBridge.sendViaDiscordApi("", "", "Hi")
        assertTrue(dcRes.isFailure)
    }
}
