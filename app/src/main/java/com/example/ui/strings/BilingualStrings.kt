package com.example.ui.strings

import com.example.data.model.AgentSkillId
import com.example.data.model.AiPersonality
import com.example.data.model.AppLanguage
import com.example.data.model.MemoryCategory
import com.example.data.model.ThemePreference

data class QuickPrompt(
    val title: String,
    val subtitle: String,
    val prompt: String
)

data class AppStrings(
    val appName: String,
    val newChat: String,
    val chatHistory: String,
    val searchChats: String,
    val noChatsYet: String,
    val renameChat: String,
    val deleteChat: String,
    val renameTitlePrompt: String,
    val deleteConfirmTitle: String,
    val deleteConfirmMessage: String,
    val cancel: String,
    val save: String,
    val delete: String,
    val settings: String,
    val exportChat: String,
    val messageHint: String,
    val listeningHint: String,
    val thinkingLabel: String,
    val copyResponse: String,
    val copiedToast: String,
    val regenerate: String,
    val speakResponse: String,
    val stopSpeaking: String,
    val uploadImageDesc: String,
    val attachDocDesc: String,
    val removeDocDesc: String,
    val voiceInputDesc: String,
    val sendMessageDesc: String,
    val stopGenerationDesc: String,
    val removeImageDesc: String,
    val welcomeTitlePrefix: String,
    val welcomeSubtitle: String,
    val quickPrompts: List<QuickPrompt>,
    val providerSection: String,
    val providerLabel: String,
    val modelLabel: String,
    val customModelHint: String,
    val customEndpointHint: String,
    val apiKeyLabel: String,
    val builtInGeminiNote: String,
    val apiKeyPrivacyNote: String,
    val personalitySection: String,
    val assistantNameLabel: String,
    val personalityLabel: String,
    val customSystemPromptLabel: String,
    val customSystemPromptHint: String,
    val preferencesSection: String,
    val languageLabel: String,
    val themeLabel: String,
    val autoSpeakLabel: String,
    val mobileGuideTitle: String,
    val mobileGuideBody: String,
    val micPermissionDenied: String,
    val speechUnavailable: String,
    val emptyInputError: String,
    val rateLimitError: String,
    val missingApiKeyError: String,
    val invalidEndpointError: String,
    val emptyChatExportError: String,
    val chatDeletedMsg: String,
    val chatRenamedMsg: String,
    val settingsSavedMsg: String,
    val userLabel: String,
    val copyCode: String,
    val codeCopied: String,
    val previewHtmlCode: String,
    val livePreviewTitle: String,
    val closePreview: String,
    val skillsAndMemoryTitle: String,
    val skillsSectionTitle: String,
    val skillsSubtitle: String,
    val memoryVaultTitle: String,
    val memoryVaultEmpty: String,
    val addMemory: String,
    val memoryTitleLabel: String,
    val memoryContentLabel: String,
    val memoryCategoryLabel: String,
    val memorySavedMsg: String,
    val memoryDeletedMsg: String,
    val browserRunnerTitle: String,
    val browserUrlHint: String,
    val browseInChat: String,
    val openLiveBrowser: String,
    val browsingUrlStatus: String,
    val browserFetchFailed: String,
    val stagehandObserveBtn: String,
    val stagehandStatus: String,
    val stagehandAskAiWithDom: String,
    val composioSectionTitle: String,
    val composioApiKeyLabel: String,
    val composioSyncBtn: String,
    val composioStatusFetching: String,
    val composioActionEmail: String,
    val composioActionCalendar: String,
    val composioActionShare: String,
    val composioActionOpenUrl: String,
    val liveVoiceTitle: String,
    val liveVoiceChipLabel: String,
    val liveVoiceListening: String,
    val liveVoiceThinking: String,
    val liveVoiceSpeaking: String,
    val liveVoiceInterrupt: String,
    val liveVoiceEnd: String,
    val liveVoiceTapHint: String,
    val liveKitServerUrlLabel: String,
    val liveKitVerifyBtn: String,
    val liveKitLaunchBtn: String,
    val chatwootSectionTitle: String,
    val chatwootUrlLabel: String,
    val chatwootAccountIdLabel: String,
    val chatwootTokenLabel: String,
    val chatwootSyncBtn: String,
    val chatwootDraftReplyBtn: String,
    val chatwootSendReplyBtn: String,
    val chatwootRepliedMsg: String,
    val chatwootEmptyInboxMsg: String,
    val caspianSectionTitle: String,
    val caspianPasteHint: String,
    val caspianAnalyzeInChatBtn: String,
    val caspianInvalidDataMsg: String,
    val wikiSectionTitle: String,
    val wikiQueryHint: String,
    val wikiSearchInChatBtn: String,
    val wikiStatusFetching: String,
    val weatherSectionTitle: String,
    val weatherCityHint: String,
    val weatherCheckInChatBtn: String,
    val weatherStatusFetching: String,
    val financeSectionTitle: String,
    val financePairHint: String,
    val financeCheckInChatBtn: String,
    val financeRatesStatusFetching: String,
    val translatorSectionTitle: String,
    val translatorTextHint: String,
    val translatorTargetLabel: String,
    val translatorToneLabel: String,
    val translatorRunBtn: String,
    val omniRouteEndpointHint: String,
    val omniRouteSectionTitle: String,
    val omniRouteUrlLabel: String,
    val omniRouteKeyLabel: String,
    val omniRouteVerifyBtn: String,
    val omniRouteActivateBtn: String,
    val omniRouteActivatedMsg: String,
    val replicaSectionTitle: String,
    val replicaSubtitle: String,
    val replicaTargetHint: String,
    val replicaRunBtn: String,
    val browserTaskHint: String,
    val browserAutomateBtn: String,
    val socialDashboardTitle: String,
    val socialDashboardSubtitle: String,
    val socialComplianceBanner: String,
    val socialSearchHint: String,
    val socialSearchBtn: String,
    val socialTabVideos: String,
    val socialTabProfiles: String,
    val socialTabFavorites: String,
    val socialPreviewBtn: String,
    val socialShareBtn: String,
    val socialSummarizeBtn: String,
    val socialBrowserAutoBtn: String,
    val socialSaveFavBtn: String,
    val socialSavedFavLabel: String,
    val socialFollowOrRequestBtn: String,
    val socialStatusSearching: String,
    val socialApprovalTitle: String,
    val socialApprovalWarning: String,
    val socialApprovalConfirmBtn: String,
    val socialApprovalDeclineBtn: String,
    val socialApprovalApprovedMsg: String,
    val socialApprovalCancelledMsg: String,
    val socialFavSavedMsg: String,
    val socialFavRemovedMsg: String,
    val socialNoVideosYet: String,
    val socialNoProfilesYet: String,
    val socialNoFavoritesYet: String,
    val socialExampleCommandsTitle: String,
    val autoAgentDashboardTitle: String,
    val autoAgentDashboardSubtitle: String,
    val agentTabControl: String,
    val agentTabApprovals: String,
    val agentTabMemoryCalls: String,
    val agentTabApiConfig: String,
    val agentMasterToggle: String,
    val autoReplyToggle: String,
    val voiceCallToggle: String,
    val permissionChecklistTitle: String,
    val connectedPlatformsTitle: String,
    val pipelineTestTitle: String,
    val evaluateAndRouteBtn: String,
    val pendingApprovalsTitle: String,
    val approveAndSendBtn: String,
    val startVoiceCallBtn: String,
    val recentConversationsTitle: String,
    val callHistoryTitle: String,
    val memorySearchHint: String,
    val editMemoryTitle: String,
    val contactRulesTitle: String,
    val addContactRuleBtn: String,
    val apiConfigTitle: String,
    val testConnectionsBtn: String,
    val saveApiConfigBtn: String,
    val configSavedMsg: String,
    val personalityName: (AiPersonality) -> String,
    val themeName: (ThemePreference) -> String,
    val skillName: (AgentSkillId) -> String,
    val skillDesc: (AgentSkillId) -> String,
    val memoryCategoryName: (MemoryCategory) -> String
)

fun getStrings(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.BN -> BengaliStrings
    AppLanguage.EN -> EnglishStrings
}

private val BengaliStrings = AppStrings(
    appName = "SRS AI",
    newChat = "নতুন চ্যাট",
    chatHistory = "চ্যাট হিস্ট্রি",
    searchChats = "চ্যাট খুঁজুন...",
    noChatsYet = "এখনো কোনো চ্যাট নেই। নতুন কথোপকথন শুরু করুন!",
    renameChat = "নাম পরিবর্তন",
    deleteChat = "মুছে ফেলুন",
    renameTitlePrompt = "চ্যাটের নতুন নাম লিখুন",
    deleteConfirmTitle = "চ্যাট মুছে ফেলবেন?",
    deleteConfirmMessage = "এই চ্যাট এবং এর সমস্ত মেসেজ স্থায়ীভাবে মুছে যাবে।",
    cancel = "বাতিল",
    save = "সংরক্ষণ",
    delete = "মুছুন",
    settings = "সেটিংস",
    exportChat = "চ্যাট এক্সপোর্ট",
    messageHint = "প্রশ্ন লিখুন, লিংক দিন বা ফাইল যোগ করুন...",
    listeningHint = "শুনছি... বাংলা বা ইংরেজিতে বলুন",
    thinkingLabel = "চিন্তা করছে...",
    copyResponse = "কপি করুন",
    copiedToast = "ক্লিপবোর্ডে কপি হয়েছে",
    regenerate = "পুনরায় তৈরি",
    speakResponse = "শুনুন",
    stopSpeaking = "থামান",
    uploadImageDesc = "ছবি আপলোড করুন",
    attachDocDesc = "ডকুমেন্ট/কোড ফাইল সংযুক্ত করুন",
    removeDocDesc = "ডকুমেন্ট সরান",
    voiceInputDesc = "ভয়েস ইনপুট",
    sendMessageDesc = "মেসেজ পাঠান",
    stopGenerationDesc = "জেনারেশন থামান",
    removeImageDesc = "ছবি সরান",
    welcomeTitlePrefix = "হ্যালো! আমি",
    welcomeSubtitle = "কোডিং, গণিত, ছবি ও ফাইল বিশ্লেষণ, ওয়েব ব্রাউজিং এবং স্থায়ী মেমোরি স্কিলসহ আপনার পাশে আছি।",
    quickPrompts = listOf(
        QuickPrompt(
            title = "কোড ও লাইভ প্রিভিউ",
            subtitle = "HTML/CSS/JS তৈরি ও সাথে সাথে রান করুন",
            prompt = "একটি আধুনিক ডার্ক-মোড পোর্টফোলিও প্রোফাইল কার্ডের সম্পূর্ণ HTML (inline CSS সহ) লিখে দাও।"
        ),
        QuickPrompt(
            title = "গণিত সমাধান",
            subtitle = "ধাপে ধাপে সমাধান ও ব্যাখ্যা",
            prompt = "সমীকরণটি ধাপে ধাপে সমাধান করো: 2x² - 7x + 3 = 0 এবং মূলগুলো যাচাই করে দেখাও।"
        ),
        QuickPrompt(
            title = "ওয়েব পেজ রিডার",
            subtitle = "browser-use স্কিল দিয়ে লাইভ সারাংশ",
            prompt = "https://en.wikipedia.org/wiki/Artificial_intelligence এই পেজটি পড়ে সহজ বাংলায় ৫টি মূল পয়েন্ট বলো।"
        ),
        QuickPrompt(
            title = "মেমোরি সেভ করুন",
            subtitle = "agentmemory স্কিলে তথ্য মনে রাখুন",
            prompt = "মনে রাখো: আমি Kotlin ও Python শিখছি এবং সবসময় বাংলায় ক্লিন কোড উদাহরণ পছন্দ করি।"
        )
    ),
    providerSection = "AI মডেল ও প্রোভাইডার",
    providerLabel = "API প্রোভাইডার",
    modelLabel = "মডেল নির্বাচন",
    customModelHint = "কাস্টম মডেলের নাম লিখুন (যেমন gpt-4o)",
    customEndpointHint = "https://your-api.com/v1/chat/completions",
    apiKeyLabel = "API Key (শুধুমাত্র ডিভাইসে সংরক্ষিত)",
    builtInGeminiNote = "ফ্রি বিল্ট-ইন Gemini (3.8 Flash / 3.5 Flash-Lite) কোনো API Key বা বিলিং ছাড়াই সরাসরি কাজ করে।",
    apiKeyPrivacyNote = "নিরাপত্তা: আপনার Groq, OpenAI বা Custom API Key শুধুমাত্র আপনার ডিভাইসের প্রাইভেট স্টোরেজে সংরক্ষিত থাকে।",
    personalitySection = "AI ব্যক্তিত্ব ও কাস্টমাইজেশন",
    assistantNameLabel = "AI-এর নাম",
    personalityLabel = "AI পার্সোনালিটি",
    customSystemPromptLabel = "কাস্টম সিস্টেম প্রম্পট",
    customSystemPromptHint = "যেমন: সব সময় সংক্ষেপে এবং উদাহরণসহ উত্তর দাও...",
    preferencesSection = "ভাষা, থিম ও ভয়েস",
    languageLabel = "ভাষা (Language)",
    themeLabel = "থিম মোড",
    autoSpeakLabel = "AI উত্তর স্বয়ংক্রিয়ভাবে পড়ে শোনাও (TTS)",
    mobileGuideTitle = "ব্যবহার ও স্কিল নির্দেশিকা",
    mobileGuideBody = "• ভয়েস সহায়তার জন্য মাইক্রোফোন বাটনে ট্যাপ করে বাংলা বা ইংরেজিতে কথা বলুন।\n• ছবি বা কোড/টেক্সট ডকুমেন্ট সংযুক্ত করে সরাসরি প্রশ্ন করুন।\n• Skills & Memory থেকে Agent Memory, Browser-Use ও Live HTML Sandbox নিয়ন্ত্রণ করুন।",
    micPermissionDenied = "ভয়েস ইনপুটের জন্য মাইক্রোফোন পারমিশন প্রয়োজন।",
    speechUnavailable = "এই ডিভাইসে স্পিচ রিকগনিশন সেবা পাওয়া যায়নি।",
    emptyInputError = "দয়া করে একটি প্রশ্ন লিখুন অথবা ছবি/ফাইল সংযুক্ত করুন।",
    rateLimitError = "অনুগ্রহ করে একটু অপেক্ষা করুন — রেট লিমিট সুরক্ষা সক্রিয় হয়েছে।",
    missingApiKeyError = "এই প্রোভাইডার ব্যবহার করতে Settings থেকে বৈধ API Key দিন অথবা Built-in Gemini নির্বাচন করুন।",
    invalidEndpointError = "সঠিক https:// Custom API Endpoint URL দিন।",
    emptyChatExportError = "এক্সপোর্ট করার জন্য এখনো কোনো মেসেজ নেই।",
    chatDeletedMsg = "চ্যাট মুছে ফেলা হয়েছে",
    chatRenamedMsg = "চ্যাটের নাম আপডেট হয়েছে",
    settingsSavedMsg = "সেটিংস সংরক্ষিত হয়েছে",
    userLabel = "আপনি",
    copyCode = "কপি",
    codeCopied = "কপি হয়েছে",
    previewHtmlCode = "প্রিভিউ",
    livePreviewTitle = "লাইভ স্যান্ডবক্স ও ব্রাউজার",
    closePreview = "বন্ধ করুন",
    skillsAndMemoryTitle = "AI স্কিলস ও মেমোরি",
    skillsSectionTitle = "সক্রিয় AI স্কিলসমূহ",
    skillsSubtitle = "Lia/Agent স্টাইলে স্মার্ট মেমোরি, লাইভ ওয়েব ব্রাউজিং ও স্যান্ডবক্স টুল নিয়ন্ত্রণ করুন।",
    memoryVaultTitle = "এজেন্ট মেমোরি ভল্ট (agentmemory)",
    memoryVaultEmpty = "এখনো কোনো দীর্ঘমেয়াদী মেমোরি নেই। '+' বাটনে চাপুন অথবা চ্যাটে 'মনে রাখো: ...' লিখুন।",
    addMemory = "নতুন মেমোরি",
    memoryTitleLabel = "মেমোরির শিরোনাম",
    memoryContentLabel = "কী মনে রাখতে হবে?",
    memoryCategoryLabel = "ক্যাটাগরি",
    memorySavedMsg = "এজেন্ট মেমোরি সংরক্ষিত হয়েছে",
    memoryDeletedMsg = "মেমোরি মুছে ফেলা হয়েছে",
    browserRunnerTitle = "লাইভ ওয়েব ব্রাউজার (browser-use)",
    browserUrlHint = "https://example.com",
    browseInChat = "চ্যাটে সারাংশ",
    openLiveBrowser = "ব্রাউজার খুলুন",
    browsingUrlStatus = "browser-use দিয়ে ওয়েবপেজ পড়া হচ্ছে...",
    browserFetchFailed = "ওয়েবপেজটি পড়া যায়নি; সাধারণ উত্তর তৈরি করা হচ্ছে।",
    stagehandObserveBtn = "Stagehand স্ক্যান",
    stagehandStatus = "Stagehand দিয়ে DOM ও অ্যাকশন বিশ্লেষণ চলছে...",
    stagehandAskAiWithDom = "DOM-সহ AI-কে জিজ্ঞাসা করুন",
    composioSectionTitle = "Composio টুলকিট ও ইন্টিগ্রেশন",
    composioApiKeyLabel = "Composio API Key (ঐচ্ছিক - ডিভাইসে সংরক্ষিত)",
    composioSyncBtn = "অ্যাকাউন্ট সিঙ্ক",
    composioStatusFetching = "Composio / GitHub টুল ডেটা আনা হচ্ছে...",
    composioActionEmail = "ইমেইল ড্রাফট করুন",
    composioActionCalendar = "ক্যালেন্ডার ইভেন্ট যোগ করুন",
    composioActionShare = "শেয়ার করুন",
    composioActionOpenUrl = "লিংক খুলুন",
    liveVoiceTitle = "LiveKit রিয়েলটাইম ভয়েস এজেন্ট",
    liveVoiceChipLabel = "ভয়েস এজেন্ট",
    liveVoiceListening = "শুনছি... কথা বলুন",
    liveVoiceThinking = "উত্তর তৈরি হচ্ছে...",
    liveVoiceSpeaking = "কথা বলছে...",
    liveVoiceInterrupt = "থামান / আবার বলুন",
    liveVoiceEnd = "কল শেষ করুন",
    liveVoiceTapHint = "কথা বলা থামিয়ে নতুন প্রশ্ন করতে নিচের বাটনে চাপুন",
    liveKitServerUrlLabel = "LiveKit Server URL (ঐচ্ছিক wss://...)",
    liveKitVerifyBtn = "যাচাই ও সেভ",
    liveKitLaunchBtn = "ভয়েস এজেন্ট চালু করুন",
    chatwootSectionTitle = "Chatwoot সাপোর্ট ডেস্ক কানেক্টর",
    chatwootUrlLabel = "Chatwoot Base URL (https://app.chatwoot.com)",
    chatwootAccountIdLabel = "Account ID",
    chatwootTokenLabel = "API Access Token",
    chatwootSyncBtn = "ইনবক্স সিঙ্ক",
    chatwootDraftReplyBtn = "AI উত্তর লিখুন",
    chatwootSendReplyBtn = "রিপ্লাই পাঠান",
    chatwootRepliedMsg = "Chatwoot-এ রিপ্লাই পাঠানো হয়েছে",
    chatwootEmptyInboxMsg = "কোনো ওপেন কথোপকথন পাওয়া যায়নি",
    caspianSectionTitle = "Caspian স্ট্রাকচার্ড ডেটা অ্যানালিটিক্স",
    caspianPasteHint = "JSON বা CSV ডেটা এখানে পেস্ট করুন (যেমন: product,sales,price...)",
    caspianAnalyzeInChatBtn = "Caspian দিয়ে বিশ্লেষণ করুন",
    caspianInvalidDataMsg = "বৈধ CSV বা JSON টেবিল ডেটা পাওয়া যায়নি।",
    wikiSectionTitle = "Wikipedia লাইভ জ্ঞানকোষ",
    wikiQueryHint = "যেকোনো বিষয় লিখুন (যেমন: Quantum computing বা বাংলাদেশ)",
    wikiSearchInChatBtn = "Wikipedia থেকে খুঁজুন",
    wikiStatusFetching = "Wikipedia থেকে তথ্য আনা হচ্ছে...",
    weatherSectionTitle = "লাইভ আবহাওয়া ও পূর্বাভাস",
    weatherCityHint = "শহরের নাম (যেমন: Dhaka, London, Tokyo)",
    weatherCheckInChatBtn = "লাইভ আবহাওয়া দেখুন",
    weatherStatusFetching = "Open-Meteo থেকে লাইভ আবহাওয়া আনা হচ্ছে...",
    financeSectionTitle = "লাইভ কারেন্সি ও ক্রিপ্টো রেট",
    financePairHint = "উদাহরণ: 100 USD to BDT বা Bitcoin",
    financeCheckInChatBtn = "লাইভ মার্কেট রেট দেখুন",
    financeRatesStatusFetching = "লাইভ কারেন্সি ও ক্রিপ্টো রেট আনা হচ্ছে...",
    translatorSectionTitle = "স্মার্ট অনুবাদক ও গ্রামার কোচ",
    translatorTextHint = "অনুবাদ বা গ্রামার সংশোধনের জন্য টেক্সট লিখুন...",
    translatorTargetLabel = "টার্গেট ভাষা",
    translatorToneLabel = "ধরন (Tone)",
    translatorRunBtn = "চ্যাটে অনুবাদ করুন",
    omniRouteEndpointHint = "OmniRoute Base URL (যেমন http://localhost:20128/v1 বা https://...)",
    omniRouteSectionTitle = "OmniRoute – ফ্রি LLM API গেটওয়ে",
    omniRouteUrlLabel = "OmniRoute Gateway URL (http://localhost:20128/v1)",
    omniRouteKeyLabel = "OmniRoute Key (ঐচ্ছিক)",
    omniRouteVerifyBtn = "টেস্ট ও সেভ",
    omniRouteActivateBtn = "OmniRoute মডেল সক্রিয় করুন",
    omniRouteActivatedMsg = "OmniRoute গেটওয়ে প্রোভাইডার হিসেবে সেট হয়েছে",
    replicaSectionTitle = "Replica Skill – ১১টি Claude স্কিলস",
    replicaSubtitle = "Recon → Architect → Backend → Build → Design → Brand → Diff → Entrepreneur → Test → Launch → Deploy",
    replicaTargetHint = "টার্গেট অ্যাপ, URL বা আইডিয়া লিখুন (যেমন: SaaS invoice tracker)",
    replicaRunBtn = "সিলেক্টেড Replica স্কিল চালান",
    browserTaskHint = "অটোমেশন কাজ (যেমন: প্রাইসিং ও সাইনআপ বাটন বের করো)",
    browserAutomateBtn = "AI ব্রাউজার অটোমেশন",
    socialDashboardTitle = "সোশ্যাল মিডিয়া ড্যাশবোর্ড",
    socialDashboardSubtitle = "YouTube, Facebook, TikTok, Instagram, Telegram ও Messenger একসাথে সার্চ করুন",
    socialComplianceBanner = "প্ল্যাটফর্ম নীতিমালা অনুসরণ: শুধুমাত্র পাবলিক ডেটা ও অনুমোদিত Browser Automation ব্যবহৃত হয়। কোনো ফলো/ফ্রেন্ড রিকোয়েস্ট আপনার অনুমতি ছাড়া পাঠানো হয় না।",
    socialSearchHint = "ভিডিও, নাম, @ইউজারনেম বা কীওয়ার্ড লিখুন...",
    socialSearchBtn = "সার্চ করুন",
    socialTabVideos = "ভিডিও",
    socialTabProfiles = "পাবলিক প্রোফাইল",
    socialTabFavorites = "পছন্দের তালিকা",
    socialPreviewBtn = "প্রিভিউ",
    socialShareBtn = "শেয়ার",
    socialSummarizeBtn = "AI সারাংশ",
    socialBrowserAutoBtn = "ব্রাউজার অটোমেশন",
    socialSaveFavBtn = "পছন্দে রাখুন",
    socialSavedFavLabel = "সেভ করা আছে",
    socialFollowOrRequestBtn = "অনুমতি নিয়ে ফলো / রিকোয়েস্ট",
    socialStatusSearching = "সব সমর্থিত সোশ্যাল প্ল্যাটফর্মে একসঙ্গে খোঁজা হচ্ছে...",
    socialApprovalTitle = "ব্যবহারকারীর অনুমতি প্রয়োজন",
    socialApprovalWarning = "নিরাপত্তা ও নীতিমালা সুরক্ষা: কোনো বট অটোমেশন চালানো হবে না। আপনি অনুমোদন করলেই কেবল অনুমোদিত প্রোফাইল পেজ খোলা হবে যাতে আপনি নিজে নিশ্চিত করতে পারেন।",
    socialApprovalConfirmBtn = "অনুমোদন ও প্রোফাইল খুলুন",
    socialApprovalDeclineBtn = "বাতিল করুন",
    socialApprovalApprovedMsg = "অনুমোদিত: প্রোফাইলটি লাইভ প্রিভিউতে খোলা হয়েছে",
    socialApprovalCancelledMsg = "ফলো/ফ্রেন্ড রিকোয়েস্ট বাতিল করা হয়েছে",
    socialFavSavedMsg = "পছন্দের অ্যাকাউন্ট তালিকায় যুক্ত হয়েছে",
    socialFavRemovedMsg = "পছন্দের তালিকা থেকে সরানো হয়েছে",
    socialNoVideosYet = "একটি টপিক লিখে সার্চ করুন বা উপরের উদাহরণ কমান্ডে ট্যাপ করুন — সব প্ল্যাটফর্মের ভিডিও লিংক ও প্রিভিউ এখানে দেখাবে।",
    socialNoProfilesYet = "নাম, @ইউজারনেম বা পেইজ কীওয়ার্ড লিখে পাবলিক প্রোফাইল খুঁজুন।",
    socialNoFavoritesYet = "এখনো কোনো পছন্দের অ্যাকাউন্ট সংরক্ষিত নেই। পাবলিক প্রোফাইল থেকে ★ বাটনে চাপুন।",
    socialExampleCommandsTitle = "দ্রুত কমান্ড",
    autoAgentDashboardTitle = "AI অটো-রিপ্লাই ও ভয়েস কল এজেন্ট",
    autoAgentDashboardSubtitle = "WhatsApp, Messenger, Telegram, Instagram ও Discord নিয়ন্ত্রণ ড্যাশবোর্ড",
    agentTabControl = "কন্ট্রোল",
    agentTabApprovals = "অনুমোদন ও চ্যাট",
    agentTabMemoryCalls = "কল ও মেমোরি",
    agentTabApiConfig = "API ও সেটিংস",
    agentMasterToggle = "AI এজেন্ট চালু/বন্ধ",
    autoReplyToggle = "অটো-রিপ্লাই (অনুমোদিত কনট্যাক্ট)",
    voiceCallToggle = "ইন-অ্যাপ ইন্টারনেট ভয়েস কল",
    permissionChecklistTitle = "অ্যান্ড্রয়েড পারমিশন স্ট্যাটাস",
    connectedPlatformsTitle = "সংযুক্ত মেসেজিং প্ল্যাটফর্মসমূহ",
    pipelineTestTitle = "লাইভ অটো-রিপ্লাই ও কল টেস্ট",
    evaluateAndRouteBtn = "AI দিয়ে যাচাই ও রাউট করুন",
    pendingApprovalsTitle = "অপেক্ষমাণ অনুমোদন (পাঠানোর আগে নিশ্চিত করুন)",
    approveAndSendBtn = "অনুমোদন ও পাঠান",
    startVoiceCallBtn = "ভয়েস কল শুরু করুন",
    recentConversationsTitle = "সাম্প্রতিক কথোপকথন ও ডেলিভারি",
    callHistoryTitle = "AI ভয়েস কল হিস্ট্রি",
    memorySearchHint = "মেমোরি খুঁজুন...",
    editMemoryTitle = "মেমোরি এডিট করুন",
    contactRulesTitle = "কনট্যাক্ট ভিত্তিক মেমোরি ও অটো-সেন্ড অনুমতি",
    addContactRuleBtn = "কনট্যাক্ট নিয়ম যোগ করুন",
    apiConfigTitle = "নিরাপদ API ও সার্ভিস কনফিগারেশন",
    testConnectionsBtn = "সব কানেকশন টেস্ট করুন",
    saveApiConfigBtn = "কনফিগারেশন সেভ করুন",
    configSavedMsg = "এজেন্ট কনফিগারেশন নিরাপদে সংরক্ষিত হয়েছে",
    personalityName = { p ->
        when (p) {
            AiPersonality.FRIENDLY -> "বন্ধুত্বপূর্ণ (Lia স্টাইল)"
            AiPersonality.PROFESSIONAL -> "প্রফেশনাল"
            AiPersonality.CODER -> "কোডিং এক্সপার্ট"
            AiPersonality.TEACHER -> "শিক্ষক ও গণিত গুরু"
            AiPersonality.CONCISE -> "সংক্ষিপ্ত ও দ্রুত"
        }
    },
    themeName = { t ->
        when (t) {
            ThemePreference.SYSTEM -> "সিস্টেম"
            ThemePreference.DARK -> "ডার্ক মোড"
            ThemePreference.LIGHT -> "লাইট মোড"
        }
    },
    skillName = { s ->
        when (s) {
            AgentSkillId.AGENT_MEMORY -> "Agent Memory (agentmemory)"
            AgentSkillId.BROWSER_USE -> "Live Web Browser (browser-use)"
            AgentSkillId.STAGEHAND -> "Stagehand Browser Agent"
            AgentSkillId.COMPOSIO -> "Composio Toolkits & Actions"
            AgentSkillId.LIVEKIT_VOICE -> "LiveKit Agents (Realtime Voice)"
            AgentSkillId.CHATWOOT_DESK -> "Chatwoot Helpdesk AI"
            AgentSkillId.CASPIAN_DATA -> "Caspian SDK Data Analytics"
            AgentSkillId.OMNIROUTE_GATEWAY -> "OmniRoute Free LLM Gateway"
            AgentSkillId.REPLICA_SUITE -> "Replica Skill (11 Claude Skills)"
            AgentSkillId.WIKI_KNOWLEDGE -> "Wikipedia Live Knowledge"
            AgentSkillId.WEATHER_RADAR -> "Live Weather & Forecast"
            AgentSkillId.FINANCE_FX -> "Currency & Crypto Live Rates"
            AgentSkillId.TRANSLATOR_PRO -> "Pro Translator & Grammar Coach"
            AgentSkillId.CODE_SANDBOX -> "Code & Math Sandbox"
            AgentSkillId.DOC_READER -> "Document & Code Reader"
            AgentSkillId.DEEP_RESEARCH -> "Deep Research Mode"
            AgentSkillId.SOCIAL_HUB -> "Universal Social Media Assistant"
        }
    },
    skillDesc = { s ->
        when (s) {
            AgentSkillId.AGENT_MEMORY -> "সব চ্যাট জুড়ে আপনার পছন্দ, লক্ষ্য ও গুরুত্বপূর্ণ তথ্য স্থায়ীভাবে মনে রাখে।"
            AgentSkillId.BROWSER_USE -> "AI ব্রাউজার অটোমেশন: যেকোনো https:// পেজের টেক্সট, লিংক ও ইন্টারেক্টিভ DOM বাটন/ফর্ম পড়ে।"
            AgentSkillId.STAGEHAND -> "ওয়েবপেজের বাটন, ফর্ম, সিলেক্টর ও স্ট্রাকচার্ড ডেটা observe ও extract করে।"
            AgentSkillId.COMPOSIO -> "GitHub রিপো, ইমেইল ড্রাফট, ক্যালেন্ডার ইভেন্ট ও এক্সটার্নাল টুল কানেক্ট করে।"
            AgentSkillId.LIVEKIT_VOICE -> "হ্যান্ডস-ফ্রি রিয়েলটাইম ভয়েস কথোপকথন (Listen → Think → Speak) এবং ইন্টারাপ্ট সাপোর্ট।"
            AgentSkillId.CHATWOOT_DESK -> "Chatwoot ইনবক্সের ওপেন টিকেট সিঙ্ক করে, AI উত্তর ড্রাফট করে ও রিপ্লাই পাঠায়।"
            AgentSkillId.CASPIAN_DATA -> "CSV ও JSON ডেটার স্কিমা, যোগফল, গড়, মিনিমাম/ম্যাক্সিমাম নির্ভুলভাবে হিসাব করে।"
            AgentSkillId.OMNIROUTE_GATEWAY -> "OmniRoute OpenAI-কম্প্যাটিবল গেটওয়ে দিয়ে বহু ফ্রি/লোকাল LLM রাউট ও টোকেন কম্প্রেশন করে।"
            AgentSkillId.REPLICA_SUITE -> "১১টি স্পেশালাইজড স্কিল (Recon, Architect, Backend, Build, Design, Brand, Diff, Entrepreneur, Test, Launch, Deploy)।"
            AgentSkillId.WIKI_KNOWLEDGE -> "'wiki: ...' বা 'উইকি: ...' লিখলে বাংলা/ইংরেজি Wikipedia থেকে লাইভ তথ্য এনে উত্তর দেয়।"
            AgentSkillId.WEATHER_RADAR -> "শহরের নাম উল্লেখ করলে Open-Meteo থেকে রিয়েল-টাইম তাপমাত্রা ও ৩ দিনের পূর্বাভাস দেয়।"
            AgentSkillId.FINANCE_FX -> "USD/BDT, EUR সহ লাইভ কারেন্সি ও Bitcoin/ETH/SOL ক্রিপ্টো রেট সরাসরি এনে হিসাব করে।"
            AgentSkillId.TRANSLATOR_PRO -> "বাংলা, ইংরেজি, আরবি সহ বহু ভাষায় প্রাকৃতিক অনুবাদ, টোন পরিবর্তন ও গ্রামার ঠিক করে দেয়।"
            AgentSkillId.CODE_SANDBOX -> "HTML/CSS/JS কোড সাথে সাথে প্রিভিউ করে এবং জটিল গণিত নির্ভুলভাবে হিসাব করে।"
            AgentSkillId.DOC_READER -> "ডিভাইস থেকে কোড, JSON, Markdown বা টেক্সট ফাইল পড়ে ব্যাখ্যা করে।"
            AgentSkillId.DEEP_RESEARCH -> "জটিল বিষয়ে গভীর, ধাপে ধাপে ও প্রমাণ-ভিত্তিক বিশ্লেষণ দেয়।"
            AgentSkillId.SOCIAL_HUB -> "YouTube, Facebook, TikTok, Instagram, Telegram ও Messenger-এ ভিডিও/প্রোফাইল সার্চ, শেয়ার, ফেভারিট ও অনুমতি-ভিত্তিক ফলো ড্যাশবোর্ড।"
        }
    },
    memoryCategoryName = { c ->
        when (c) {
            MemoryCategory.PREFERENCE -> "পছন্দ"
            MemoryCategory.FACT -> "তথ্য"
            MemoryCategory.WORKFLOW -> "কাজের ধারা"
            MemoryCategory.PROJECT -> "প্রজেক্ট"
        }
    }
)

private val EnglishStrings = AppStrings(
    appName = "SRS AI",
    newChat = "New Chat",
    chatHistory = "Chat History",
    searchChats = "Search chats...",
    noChatsYet = "No conversations yet. Start a new chat!",
    renameChat = "Rename",
    deleteChat = "Delete",
    renameTitlePrompt = "Enter a new chat title",
    deleteConfirmTitle = "Delete conversation?",
    deleteConfirmMessage = "This chat and all its messages will be permanently removed.",
    cancel = "Cancel",
    save = "Save",
    delete = "Delete",
    settings = "Settings",
    exportChat = "Export Chat",
    messageHint = "Ask anything, paste URL, or attach file...",
    listeningHint = "Listening... speak in English or Bengali",
    thinkingLabel = "Thinking...",
    copyResponse = "Copy",
    copiedToast = "Copied to clipboard",
    regenerate = "Regenerate",
    speakResponse = "Listen",
    stopSpeaking = "Stop",
    uploadImageDesc = "Upload image",
    attachDocDesc = "Attach document or code file",
    removeDocDesc = "Remove document",
    voiceInputDesc = "Voice input",
    sendMessageDesc = "Send message",
    stopGenerationDesc = "Stop generation",
    removeImageDesc = "Remove image",
    welcomeTitlePrefix = "Hello! I'm",
    welcomeSubtitle = "Write & preview live web code, browse live URLs, read files, remember facts across sessions, and solve math.",
    quickPrompts = listOf(
        QuickPrompt(
            title = "Live HTML Sandbox",
            subtitle = "Generate & preview UI directly in-app",
            prompt = "Create a sleek dark-mode analytics dashboard card in a single self-contained HTML block with inline CSS."
        ),
        QuickPrompt(
            title = "Solve Math Problem",
            subtitle = "Step-by-step algebra & calculus",
            prompt = "Solve step by step: 2x² - 7x + 3 = 0 and verify both roots."
        ),
        QuickPrompt(
            title = "Browse Live Webpage",
            subtitle = "Summarize any URL via browser-use",
            prompt = "Read https://en.wikipedia.org/wiki/Artificial_intelligence and summarize the 5 biggest takeaways."
        ),
        QuickPrompt(
            title = "Save Agent Memory",
            subtitle = "Persist facts via agentmemory",
            prompt = "Remember: I am building Android apps in Kotlin & Jetpack Compose and prefer clean modular code."
        )
    ),
    providerSection = "AI Models & Provider",
    providerLabel = "API Provider",
    modelLabel = "Model",
    customModelHint = "Enter model name (e.g. gpt-4o)",
    customEndpointHint = "https://your-api.com/v1/chat/completions",
    apiKeyLabel = "API Key (stored locally on device)",
    builtInGeminiNote = "Free Built-in Gemini (3.8 Flash / 3.5 Flash-Lite) works out of the box with no API key or billing.",
    apiKeyPrivacyNote = "Security: Third-party API keys (Groq, OpenAI, Custom) stay strictly in private on-device storage.",
    personalitySection = "AI Personality & Prompt",
    assistantNameLabel = "Assistant Name",
    personalityLabel = "Personality Preset",
    customSystemPromptLabel = "Custom System Prompt",
    customSystemPromptHint = "e.g., Always include code examples and concise explanations...",
    preferencesSection = "Language, Theme & Voice",
    languageLabel = "Language",
    themeLabel = "Appearance",
    autoSpeakLabel = "Auto-read AI replies aloud (TTS)",
    mobileGuideTitle = "Quick Usage & Skills Guide",
    mobileGuideBody = "• Tap the microphone button to speak in English or Bengali.\n• Attach photos or code/text files from the composer.\n• Open Skills & Memory to manage Agent Memory, Browser-Use, Document Reader, and Live Sandbox.",
    micPermissionDenied = "Microphone permission is needed for voice input.",
    speechUnavailable = "Speech recognition service is unavailable on this device.",
    emptyInputError = "Please type a message or attach an image/file.",
    rateLimitError = "Please wait a moment — rate limit protection is active.",
    missingApiKeyError = "Please add a valid API key in Settings for this provider, or switch to Built-in Gemini.",
    invalidEndpointError = "Please enter a valid https:// Custom API Endpoint URL.",
    emptyChatExportError = "No messages to export in this chat yet.",
    chatDeletedMsg = "Chat deleted",
    chatRenamedMsg = "Chat renamed",
    settingsSavedMsg = "Settings saved",
    userLabel = "You",
    copyCode = "Copy",
    codeCopied = "Copied",
    previewHtmlCode = "Preview",
    livePreviewTitle = "Live Sandbox & Browser",
    closePreview = "Close",
    skillsAndMemoryTitle = "Skills & Memory",
    skillsSectionTitle = "Active Agent Skills",
    skillsSubtitle = "Enable autonomous cross-session memory, live webpage reading, code sandbox, and research skills.",
    memoryVaultTitle = "Agent Memory Vault (agentmemory)",
    memoryVaultEmpty = "No persistent memories saved yet. Tap '+' or say 'Remember: ...' in chat.",
    addMemory = "Add Memory",
    memoryTitleLabel = "Memory Title",
    memoryContentLabel = "What should SRS AI remember?",
    memoryCategoryLabel = "Category",
    memorySavedMsg = "Agent memory saved",
    memoryDeletedMsg = "Memory deleted",
    browserRunnerTitle = "Live Web Browser (browser-use)",
    browserUrlHint = "https://example.com",
    browseInChat = "Summarize in Chat",
    openLiveBrowser = "Open Browser",
    browsingUrlStatus = "Reading live webpage via browser-use...",
    browserFetchFailed = "Could not fetch that webpage; answering without live web context.",
    stagehandObserveBtn = "Stagehand Observe",
    stagehandStatus = "Observing page DOM & interactive elements via Stagehand...",
    stagehandAskAiWithDom = "Ask AI with DOM",
    composioSectionTitle = "Composio Toolkits & Connectors",
    composioApiKeyLabel = "Composio API Key (optional, stored on device)",
    composioSyncBtn = "Sync Accounts",
    composioStatusFetching = "Running Composio / GitHub toolkit connector...",
    composioActionEmail = "Draft Email",
    composioActionCalendar = "Add Calendar Event",
    composioActionShare = "Share Note",
    composioActionOpenUrl = "Open Link",
    liveVoiceTitle = "LiveKit Realtime Voice Agent",
    liveVoiceChipLabel = "Voice Agent",
    liveVoiceListening = "Listening... speak naturally",
    liveVoiceThinking = "Thinking & streaming...",
    liveVoiceSpeaking = "Speaking aloud...",
    liveVoiceInterrupt = "Interrupt / Speak",
    liveVoiceEnd = "End Voice Call",
    liveVoiceTapHint = "Tap Interrupt anytime to jump in with a new question",
    liveKitServerUrlLabel = "LiveKit Server URL (optional wss://...)",
    liveKitVerifyBtn = "Verify & Save",
    liveKitLaunchBtn = "Launch Voice Agent",
    chatwootSectionTitle = "Chatwoot Support Desk Connector",
    chatwootUrlLabel = "Chatwoot Base URL (https://app.chatwoot.com)",
    chatwootAccountIdLabel = "Account ID",
    chatwootTokenLabel = "API Access Token",
    chatwootSyncBtn = "Sync Inbox",
    chatwootDraftReplyBtn = "Draft AI Reply",
    chatwootSendReplyBtn = "Send Reply",
    chatwootRepliedMsg = "Reply posted to Chatwoot",
    chatwootEmptyInboxMsg = "No open conversations found",
    caspianSectionTitle = "Caspian Structured Data Analytics",
    caspianPasteHint = "Paste CSV or JSON rows here (e.g. item,qty,price...)",
    caspianAnalyzeInChatBtn = "Analyze with Caspian",
    caspianInvalidDataMsg = "Please provide valid CSV or JSON table data.",
    wikiSectionTitle = "Wikipedia Live Knowledge",
    wikiQueryHint = "Enter any topic (e.g. Quantum computing, Dhaka)",
    wikiSearchInChatBtn = "Lookup on Wikipedia",
    wikiStatusFetching = "Fetching verified summary from Wikipedia...",
    weatherSectionTitle = "Live Weather & Forecast",
    weatherCityHint = "City name (e.g. Dhaka, London, Tokyo)",
    weatherCheckInChatBtn = "Check Live Weather",
    weatherStatusFetching = "Fetching live weather via Open-Meteo...",
    financeSectionTitle = "Live Currency & Crypto Rates",
    financePairHint = "e.g. 100 USD to BDT or Bitcoin price",
    financeCheckInChatBtn = "Check Live Market Rates",
    financeRatesStatusFetching = "Fetching live FX & crypto rates...",
    translatorSectionTitle = "Pro Translator & Grammar Coach",
    translatorTextHint = "Paste text to translate or polish grammar...",
    translatorTargetLabel = "Target Language",
    translatorToneLabel = "Tone",
    translatorRunBtn = "Translate in Chat",
    omniRouteEndpointHint = "OmniRoute Base URL (e.g. http://localhost:20128/v1 or https://...)",
    omniRouteSectionTitle = "OmniRoute – Free LLM API Gateway",
    omniRouteUrlLabel = "OmniRoute Gateway URL (http://localhost:20128/v1)",
    omniRouteKeyLabel = "OmniRoute Key (optional)",
    omniRouteVerifyBtn = "Test & Save",
    omniRouteActivateBtn = "Switch Chat to OmniRoute",
    omniRouteActivatedMsg = "Switched active provider to OmniRoute Gateway",
    replicaSectionTitle = "Replica Skill – 11 Claude Skills",
    replicaSubtitle = "Recon → Architect → Backend → Build → Design → Brand → Diff → Entrepreneur → Test → Launch → Deploy",
    replicaTargetHint = "Target app, URL, or product idea (e.g. Invoice tracker SaaS)",
    replicaRunBtn = "Run Selected Replica Skill",
    browserTaskHint = "Automation goal (e.g. Extract pricing & signup controls)",
    browserAutomateBtn = "Run AI Browser Automation",
    socialDashboardTitle = "Social Media Hub",
    socialDashboardSubtitle = "Search videos & public profiles across YouTube, Facebook, TikTok, Instagram, Telegram & Messenger",
    socialComplianceBanner = "Platform Policy Compliance: Uses only public metadata & authorized Browser Automation. No Follow or Friend Request ever runs without your explicit approval.",
    socialSearchHint = "Search videos, @username, page, or keyword...",
    socialSearchBtn = "Search",
    socialTabVideos = "Videos",
    socialTabProfiles = "Public Profiles",
    socialTabFavorites = "Favorites",
    socialPreviewBtn = "Preview",
    socialShareBtn = "Share",
    socialSummarizeBtn = "AI Summary",
    socialBrowserAutoBtn = "Browser Auto",
    socialSaveFavBtn = "Favorite",
    socialSavedFavLabel = "Saved",
    socialFollowOrRequestBtn = "Prepare Follow / Request",
    socialStatusSearching = "Searching across supported social platforms...",
    socialApprovalTitle = "Explicit User Approval Required",
    socialApprovalWarning = "Strict Policy Compliance: SRS AI never auto-follows or bypasses platform rules. Approving opens the authorized profile page for you to confirm manually.",
    socialApprovalConfirmBtn = "Approve & Open Profile",
    socialApprovalDeclineBtn = "Decline",
    socialApprovalApprovedMsg = "Approved: opened profile in authorized preview",
    socialApprovalCancelledMsg = "Follow / Friend Request cancelled",
    socialFavSavedMsg = "Added to Favorite Accounts",
    socialFavRemovedMsg = "Removed from Favorite Accounts",
    socialNoVideosYet = "Enter a topic or tap an example command above to search videos simultaneously across all platforms.",
    socialNoProfilesYet = "Search any name, @username, or keyword to inspect public profiles.",
    socialNoFavoritesYet = "No favorite accounts saved yet. Tap the star on any public profile to save it here.",
    socialExampleCommandsTitle = "Example Commands",
    autoAgentDashboardTitle = "AI Auto-Reply & Voice Agent",
    autoAgentDashboardSubtitle = "WhatsApp, Messenger, Telegram, Instagram & Discord Control Center",
    agentTabControl = "Control",
    agentTabApprovals = "Approvals",
    agentTabMemoryCalls = "Calls & Memory",
    agentTabApiConfig = "API & Setup",
    agentMasterToggle = "AI Agent Master Switch",
    autoReplyToggle = "Auto-Reply (Authorized Contacts)",
    voiceCallToggle = "In-App Internet Voice Call",
    permissionChecklistTitle = "Android Permissions & Listeners",
    connectedPlatformsTitle = "Connected Messaging Platforms",
    pipelineTestTitle = "Live Auto-Reply & Call Evaluator",
    evaluateAndRouteBtn = "Evaluate & Route Message",
    pendingApprovalsTitle = "Pending Approvals (Mandatory Review)",
    approveAndSendBtn = "Approve & Send",
    startVoiceCallBtn = "Call Me Now",
    recentConversationsTitle = "Recent Conversations & Delivery",
    callHistoryTitle = "AI Voice Call History",
    memorySearchHint = "Search memories...",
    editMemoryTitle = "Edit Memory",
    contactRulesTitle = "Per-Contact Memory & Auto-Send Rules",
    addContactRuleBtn = "Add Contact Rule",
    apiConfigTitle = "Secure API & Backend Configuration",
    testConnectionsBtn = "Test All Connections",
    saveApiConfigBtn = "Save Configuration",
    configSavedMsg = "Agent configuration encrypted and saved",
    personalityName = { p ->
        when (p) {
            AiPersonality.FRIENDLY -> "Friendly (Lia Style)"
            AiPersonality.PROFESSIONAL -> "Professional"
            AiPersonality.CODER -> "Code Architect"
            AiPersonality.TEACHER -> "Tutor & Math Guide"
            AiPersonality.CONCISE -> "Concise"
        }
    },
    themeName = { t ->
        when (t) {
            ThemePreference.SYSTEM -> "System"
            ThemePreference.DARK -> "Dark"
            ThemePreference.LIGHT -> "Light"
        }
    },
    skillName = { s ->
        when (s) {
            AgentSkillId.AGENT_MEMORY -> "Agent Memory (agentmemory)"
            AgentSkillId.BROWSER_USE -> "Live Web Browser (browser-use)"
            AgentSkillId.STAGEHAND -> "Stagehand Browser Agent"
            AgentSkillId.COMPOSIO -> "Composio Toolkits & Actions"
            AgentSkillId.LIVEKIT_VOICE -> "LiveKit Agents (Realtime Voice)"
            AgentSkillId.CHATWOOT_DESK -> "Chatwoot Helpdesk AI"
            AgentSkillId.CASPIAN_DATA -> "Caspian SDK Data Analytics"
            AgentSkillId.OMNIROUTE_GATEWAY -> "OmniRoute Free LLM Gateway"
            AgentSkillId.REPLICA_SUITE -> "Replica Skill (11 Claude Skills)"
            AgentSkillId.WIKI_KNOWLEDGE -> "Wikipedia Live Knowledge"
            AgentSkillId.WEATHER_RADAR -> "Live Weather & Forecast"
            AgentSkillId.FINANCE_FX -> "Currency & Crypto Live Rates"
            AgentSkillId.TRANSLATOR_PRO -> "Pro Translator & Grammar Coach"
            AgentSkillId.CODE_SANDBOX -> "Code & Math Sandbox"
            AgentSkillId.DOC_READER -> "Document & Code Reader"
            AgentSkillId.DEEP_RESEARCH -> "Deep Research Mode"
            AgentSkillId.SOCIAL_HUB -> "Universal Social Media Assistant"
        }
    },
    skillDesc = { s ->
        when (s) {
            AgentSkillId.AGENT_MEMORY -> "Persists your preferences, project context, and facts across all conversations."
            AgentSkillId.BROWSER_USE -> "AI browser automation: fetches https:// pages and indexes interactive buttons, inputs & links."
            AgentSkillId.STAGEHAND -> "Observes interactive DOM elements, forms, selectors, and extracts structured web schemas."
            AgentSkillId.COMPOSIO -> "Connects live GitHub repos plus one-tap Gmail/Email, Calendar, Share, and Composio API tools."
            AgentSkillId.LIVEKIT_VOICE -> "Hands-free duplex voice agent (Listen → Think → Speak) with instant barge-in support."
            AgentSkillId.CHATWOOT_DESK -> "Syncs open Chatwoot inbox tickets, drafts bilingual AI replies, and posts responses."
            AgentSkillId.CASPIAN_DATA -> "Deterministically computes CSV/JSON schema, sum, avg, min, and max KPIs for AI analysis."
            AgentSkillId.OMNIROUTE_GATEWAY -> "Routes requests through OmniRoute OpenAI-compatible gateway with token compression."
            AgentSkillId.REPLICA_SUITE -> "Includes all 11 Claude workflow skills: Recon, Architect, Backend, Build, Design, Brand, Diff, Entrepreneur, Test, Launch, Deploy."
            AgentSkillId.WIKI_KNOWLEDGE -> "Fetches live verified Bengali/English Wikipedia summaries for 'wiki: ...' queries."
            AgentSkillId.WEATHER_RADAR -> "Pulls real-time Open-Meteo temperature, humidity, wind, and 3-day city forecasts."
            AgentSkillId.FINANCE_FX -> "Fetches live USD/BDT/EUR exchange rates and Bitcoin/ETH/SOL prices with zero API key."
            AgentSkillId.TRANSLATOR_PRO -> "Translates across Bengali, English, Arabic, Hindi, Japanese, and Spanish with tone control."
            AgentSkillId.CODE_SANDBOX -> "Pre-verifies math expressions and adds live HTML/CSS/JS WebView preview cards."
            AgentSkillId.DOC_READER -> "Reads attached source code, JSON, Markdown, or text documents with zero extra permissions."
            AgentSkillId.DEEP_RESEARCH -> "Enforces structured multi-angle analysis, trade-off evaluation, and edge-case checks."
            AgentSkillId.SOCIAL_HUB -> "Unified dashboard for YouTube, Facebook, TikTok, Instagram, Telegram & Messenger video/profile search, sharing, favorites & approval-gated follow."
        }
    },
    memoryCategoryName = { c ->
        when (c) {
            MemoryCategory.PREFERENCE -> "Preference"
            MemoryCategory.FACT -> "Fact"
            MemoryCategory.WORKFLOW -> "Workflow"
            MemoryCategory.PROJECT -> "Project"
        }
    }
)
