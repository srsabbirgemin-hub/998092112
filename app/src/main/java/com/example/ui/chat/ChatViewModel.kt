package com.example.ui.chat

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agent.AuthorizedReplyBridge
import com.example.agent.AutoReplyEngine
import com.example.agent.ConnectionTestReport
import com.example.agent.VoiceCallSessionManager
import com.example.data.ai.AiEngineRepository
import com.example.data.ai.ImageProcessor
import com.example.data.ai.ProcessedImage
import com.example.data.local.ApiKeyStore
import com.example.data.model.AgentAutomationConfig
import com.example.data.model.AgentMemory
import com.example.data.model.AgentSkillId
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
import com.example.data.model.PendingFollowApproval
import com.example.data.model.VoiceCallHistory
import com.example.data.model.SocialDashboardTab
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialProfileResult
import com.example.data.model.SocialVideoResult
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.repository.ChatRepository
import com.example.skills.AttachedDocument
import com.example.skills.CaspianSkill
import com.example.skills.ChatwootConfig
import com.example.skills.ChatwootConversation
import com.example.skills.ChatwootSkill
import com.example.skills.ComposioConnectedAccount
import com.example.skills.ComposioSkill
import com.example.skills.CurrencyCryptoSkill
import com.example.skills.DocumentReaderSkill
import com.example.skills.GitHubRepoSnapshot
import com.example.skills.LiveKitVoiceSkill
import com.example.skills.LiveVoiceAgentPhase
import com.example.skills.MathSandboxSkill
import com.example.skills.OmniRouteSkill
import com.example.skills.ReplicaSubSkill
import com.example.skills.SocialMediaSearchSkill
import com.example.skills.StagehandObservation
import com.example.skills.StagehandSkill
import com.example.skills.WeatherSkill
import com.example.skills.WebBrowserSkill
import com.example.skills.WebPageSnapshot
import com.example.skills.WikipediaLiveSkill
import com.example.ui.strings.getStrings
import com.example.voice.VoiceAssistantManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ChatViewModel"

sealed interface PreviewPayload {
    data class HtmlCode(val html: String, val title: String = "HTML Sandbox") : PreviewPayload
    data class WebUrl(val url: String) : PreviewPayload
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val aiEngine: AiEngineRepository,
    private val apiKeyStore: ApiKeyStore,
    private val voiceManager: VoiceAssistantManager
) : ViewModel() {

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _attachedImage = MutableStateFlow<ProcessedImage?>(null)
    val attachedImage: StateFlow<ProcessedImage?> = _attachedImage.asStateFlow()

    private val _attachedDocument = MutableStateFlow<AttachedDocument?>(null)
    val attachedDocument: StateFlow<AttachedDocument?> = _attachedDocument.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _skillStatusText = MutableStateFlow<String?>(null)
    val skillStatusText: StateFlow<String?> = _skillStatusText.asStateFlow()

    private val _activePreviewPayload = MutableStateFlow<PreviewPayload?>(null)
    val activePreviewPayload: StateFlow<PreviewPayload?> = _activePreviewPayload.asStateFlow()

    private val _composioAccounts = MutableStateFlow<List<ComposioConnectedAccount>>(emptyList())
    val composioAccounts: StateFlow<List<ComposioConnectedAccount>> = _composioAccounts.asStateFlow()

    private val _composioSyncError = MutableStateFlow<String?>(null)
    val composioSyncError: StateFlow<String?> = _composioSyncError.asStateFlow()

    private val _liveVoiceSessionActive = MutableStateFlow(false)
    val liveVoiceSessionActive: StateFlow<Boolean> = _liveVoiceSessionActive.asStateFlow()

    private val _liveVoicePhase = MutableStateFlow(LiveVoiceAgentPhase.IDLE)
    val liveVoicePhase: StateFlow<LiveVoiceAgentPhase> = _liveVoicePhase.asStateFlow()

    private val _liveKitStatus = MutableStateFlow<String?>(null)
    val liveKitStatus: StateFlow<String?> = _liveKitStatus.asStateFlow()

    private val _chatwootConversations = MutableStateFlow<List<ChatwootConversation>>(emptyList())
    val chatwootConversations: StateFlow<List<ChatwootConversation>> = _chatwootConversations.asStateFlow()

    private val _chatwootError = MutableStateFlow<String?>(null)
    val chatwootError: StateFlow<String?> = _chatwootError.asStateFlow()

    private val _isChatwootSyncing = MutableStateFlow(false)
    val isChatwootSyncing: StateFlow<Boolean> = _isChatwootSyncing.asStateFlow()

    private val _omniRouteStatus = MutableStateFlow<String?>(null)
    val omniRouteStatus: StateFlow<String?> = _omniRouteStatus.asStateFlow()

    private val _omniRouteModels = MutableStateFlow<List<String>>(emptyList())
    val omniRouteModels: StateFlow<List<String>> = _omniRouteModels.asStateFlow()

    private val _socialSearchQuery = MutableStateFlow("")
    val socialSearchQuery: StateFlow<String> = _socialSearchQuery.asStateFlow()

    private val _selectedSocialPlatforms = MutableStateFlow<Set<SocialPlatform>>(SocialPlatform.entries.toSet())
    val selectedSocialPlatforms: StateFlow<Set<SocialPlatform>> = _selectedSocialPlatforms.asStateFlow()

    private val _socialActiveTab = MutableStateFlow(SocialDashboardTab.VIDEOS)
    val socialActiveTab: StateFlow<SocialDashboardTab> = _socialActiveTab.asStateFlow()

    private val _isSocialSearching = MutableStateFlow(false)
    val isSocialSearching: StateFlow<Boolean> = _isSocialSearching.asStateFlow()

    private val _socialVideoResults = MutableStateFlow<List<SocialVideoResult>>(emptyList())
    val socialVideoResults: StateFlow<List<SocialVideoResult>> = _socialVideoResults.asStateFlow()

    private val _socialProfileResults = MutableStateFlow<List<SocialProfileResult>>(emptyList())
    val socialProfileResults: StateFlow<List<SocialProfileResult>> = _socialProfileResults.asStateFlow()

    private val _pendingFollowApproval = MutableStateFlow<PendingFollowApproval?>(null)
    val pendingFollowApproval: StateFlow<PendingFollowApproval?> = _pendingFollowApproval.asStateFlow()

    private val _chatSearchQuery = MutableStateFlow("")
    val chatSearchQuery: StateFlow<String> = _chatSearchQuery.asStateFlow()

    private val _memorySearchQuery = MutableStateFlow("")
    val memorySearchQuery: StateFlow<String> = _memorySearchQuery.asStateFlow()

    private val _connectionReport = MutableStateFlow<ConnectionTestReport?>(null)
    val connectionReport: StateFlow<ConnectionTestReport?> = _connectionReport.asStateFlow()

    private val _isTestingConnections = MutableStateFlow(false)
    val isTestingConnections: StateFlow<Boolean> = _isTestingConnections.asStateFlow()

    private val _isEvaluatingTestMessage = MutableStateFlow(false)
    val isEvaluatingTestMessage: StateFlow<Boolean> = _isEvaluatingTestMessage.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val speakingMessageId: StateFlow<String?> = voiceManager.speakingMessageId
    val voiceLevel: StateFlow<Float> = voiceManager.voiceLevel

    private var activeGenerationJob: Job? = null

    init {
        viewModelScope.launch {
            voiceManager.utteranceCompleted.collect { utteranceId ->
                if (utteranceId.startsWith("livekit_") && _liveVoiceSessionActive.value) {
                    beginLiveVoiceTurn()
                }
            }
        }
    }

    val settings: StateFlow<AssistantSettings> = chatRepository.observeSettings()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", error)
            emit(ChatRepository.defaultSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ChatRepository.defaultSettings()
        )

    val localKeys: StateFlow<LocalProviderKeys> = apiKeyStore.providerKeys
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalProviderKeys()
        )

    val chatsState: StateFlow<UiState<List<ChatSession>>> = chatRepository.observeChats()
        .map<List<ChatSession>, UiState<List<ChatSession>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing chats", error)
            emit(UiState.Error(error.message ?: "Failed to load chat history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                chatRepository.observeMessages(chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Error observing messages", error)
                        emit(UiState.Error(error.message ?: "Failed to load messages."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    val memoriesState: StateFlow<UiState<List<AgentMemory>>> = chatRepository.observeMemories()
        .map<List<AgentMemory>, UiState<List<AgentMemory>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing memories", error)
            emit(UiState.Error(error.message ?: "Failed to load memories."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val favoriteAccounts: StateFlow<List<FavoriteAccount>> = chatRepository.observeFavoriteAccounts()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing favorite accounts", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val agentConfig: StateFlow<AgentAutomationConfig> = chatRepository.observeAgentConfig()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(AgentAutomationConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AgentAutomationConfig()
        )

    val conversations: StateFlow<List<ConversationRecord>> = chatRepository.observeConversations()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val pendingApprovals: StateFlow<List<PendingApproval>> = chatRepository.observePendingApprovals()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val callHistory: StateFlow<List<VoiceCallHistory>> = chatRepository.observeVoiceCallHistory()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val contactRules: StateFlow<List<ContactMemoryRule>> = chatRepository.observeContactMemoryRules()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val filteredMemories: StateFlow<List<AgentMemory>> = _memorySearchQuery
        .flatMapLatest { q -> chatRepository.searchMemories(q) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun updateSearchQuery(query: String) {
        _chatSearchQuery.value = query
    }

    fun selectChat(chatId: String) {
        stopGeneration()
        voiceManager.stopSpeaking()
        _activeChatId.value = chatId
    }

    fun startNewChat() {
        stopGeneration()
        voiceManager.stopSpeaking()
        _activeChatId.value = null
        _attachedImage.value = null
        _attachedDocument.value = null
        _composerText.value = ""
    }

    fun applyQuickPrompt(prompt: String) {
        _composerText.value = prompt
        sendMessage()
    }

    fun attachImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val processed = ImageProcessor.processUri(context, uri)
                _attachedImage.value = processed
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process image", e)
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to attach image.")
            }
        }
    }

    fun clearAttachedImage() {
        _attachedImage.value = null
    }

    fun attachDocument(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = DocumentReaderSkill.readDocument(context, uri)
            result.onSuccess { doc ->
                _attachedDocument.value = doc
            }.onFailure { err ->
                Log.e(TAG, "Failed to read document", err)
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to read selected file.")
            }
        }
    }

    fun clearAttachedDocument() {
        _attachedDocument.value = null
    }

    fun openHtmlPreview(html: String, title: String = "HTML Sandbox") {
        _activePreviewPayload.value = PreviewPayload.HtmlCode(html = html, title = title)
    }

    fun openUrlPreview(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        _activePreviewPayload.value = PreviewPayload.WebUrl(normalized)
    }

    fun closePreview() {
        _activePreviewPayload.value = null
    }

    fun browseAndSummarizeUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "$normalized এই ওয়েবপেজটি পড়ে সহজ বাংলায় বিস্তারিত সারাংশ দাও।"
        } else {
            "Browse $normalized and summarize the key points clearly."
        }
        sendMessage()
    }

    fun stagehandObserveUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "Stagehand observe & extract করো: $normalized এর বাটন, ফর্ম, সিলেক্টর এবং মূল ডেটা বিশ্লেষণ করো।"
        } else {
            "Stagehand observe and extract structured data, buttons, forms, and selectors from $normalized"
        }
        sendMessage()
    }

    fun askAiWithDomSnapshot(url: String, domJson: String) {
        closePreview()
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "Stagehand লাইভ DOM ($url) বিশ্লেষণ করো ও প্রধান অ্যাকশনগুলো দেখাও:\n```json\n${domJson.take(3500)}\n```"
        } else {
            "Analyze this live Stagehand DOM observation for $url and outline extractable fields and actions:\n```json\n${domJson.take(3500)}\n```"
        }
        sendMessage()
    }

    fun saveAndSyncComposioKey(apiKey: String) {
        viewModelScope.launch {
            apiKeyStore.saveComposioKey(apiKey)
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                _composioAccounts.value = emptyList()
                _composioSyncError.value = null
                return@launch
            }
            _composioSyncError.value = null
            ComposioSkill.fetchComposioConnectedAccounts(trimmed)
                .onSuccess { accounts ->
                    _composioAccounts.value = accounts
                }
                .onFailure { err ->
                    _composioSyncError.value = err.localizedMessage ?: "Composio sync failed"
                }
        }
    }

    fun inspectGitHubRepoInChat(repoSlugOrUrl: String) {
        val cleaned = repoSlugOrUrl.trim()
        if (cleaned.isEmpty()) return
        val url = if (cleaned.startsWith("http", true)) cleaned else "https://github.com/$cleaned"
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "Composio GitHub টুল দিয়ে $url রিপোজিটরি বিশ্লেষণ করে এর কাজের ধরন ও মূল ফিচার বলো।"
        } else {
            "Use the Composio GitHub connector to inspect $url and summarize its purpose, tech stack, and key features."
        }
        sendMessage()
    }

    fun startLiveVoiceSession() {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        if (!voiceManager.isSpeechRecognitionAvailable()) {
            _snackbarEvents.tryEmit(strings.speechUnavailable)
            return
        }
        stopGeneration()
        voiceManager.stopSpeaking()
        _liveVoiceSessionActive.value = true
        beginLiveVoiceTurn()
    }

    fun interruptAndListenLiveVoice() {
        if (!_liveVoiceSessionActive.value) return
        stopGeneration()
        voiceManager.stopSpeaking()
        beginLiveVoiceTurn()
    }

    fun stopLiveVoiceSession() {
        _liveVoiceSessionActive.value = false
        _liveVoicePhase.value = LiveVoiceAgentPhase.IDLE
        stopGeneration()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
    }

    private fun beginLiveVoiceTurn() {
        if (!_liveVoiceSessionActive.value) return
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _liveVoicePhase.value = LiveVoiceAgentPhase.LISTENING
        voiceManager.startListening(
            language = lang,
            onPartialResult = { partial ->
                _composerText.value = partial
            },
            onFinalResult = { finalText ->
                if (_liveVoiceSessionActive.value && finalText.isNotBlank()) {
                    sendMessageInternal(overridePrompt = finalText, liveVoiceTurn = true)
                }
            },
            onError = { errMsg ->
                if (_liveVoiceSessionActive.value) {
                    _liveVoicePhase.value = LiveVoiceAgentPhase.IDLE
                    _snackbarEvents.tryEmit(errMsg)
                }
            }
        )
    }

    fun verifyLiveKitServer(rawUrl: String) {
        viewModelScope.launch {
            val trimmed = rawUrl.trim()
            apiKeyStore.saveLiveKitServerUrl(trimmed)
            if (trimmed.isEmpty()) {
                _liveKitStatus.value = null
                return@launch
            }
            _liveKitStatus.value = "..."
            LiveKitVoiceSkill.verifyServerEndpoint(trimmed)
                .onSuccess { status -> _liveKitStatus.value = status }
                .onFailure { err -> _liveKitStatus.value = err.localizedMessage ?: "Connection failed" }
        }
    }

    fun saveAndSyncChatwoot(baseUrl: String, accountId: String, apiToken: String) {
        viewModelScope.launch {
            val normalizedUrl = ChatwootSkill.normalizeBaseUrl(baseUrl)
            val cleanAccount = accountId.trim()
            val cleanToken = apiToken.trim()
            apiKeyStore.saveChatwootConfig(normalizedUrl, cleanAccount, cleanToken)
            if (normalizedUrl.isEmpty() || cleanAccount.isEmpty() || cleanToken.isEmpty()) {
                _chatwootConversations.value = emptyList()
                _chatwootError.value = null
                return@launch
            }
            _isChatwootSyncing.value = true
            _chatwootError.value = null
            ChatwootSkill.fetchOpenConversations(
                ChatwootConfig(normalizedUrl, cleanAccount, cleanToken)
            ).onSuccess { list ->
                _chatwootConversations.value = list
                if (list.isEmpty()) {
                    val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
                    _chatwootError.value = strings.chatwootEmptyInboxMsg
                }
            }.onFailure { err ->
                _chatwootError.value = err.localizedMessage ?: "Chatwoot sync failed"
            }
            _isChatwootSyncing.value = false
        }
    }

    fun draftChatwootReplyInChat(conv: ChatwootConversation) {
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "Chatwoot সাপোর্ট টিকেট #${conv.id} (${conv.contactName}, ইনবক্স: ${conv.inboxName}):\nগ্রাহকের মেসেজ: \"${conv.lastMessage}\"\nএই গ্রাহকের জন্য একটি বিনয়ী ও কার্যকর সমাধান-ভিত্তিক উত্তর ড্রাফট করো।"
        } else {
            "Chatwoot Support Ticket #${conv.id} (${conv.contactName}, Inbox: ${conv.inboxName}):\nCustomer message: \"${conv.lastMessage}\"\nDraft a polite, empathetic, and clear support reply."
        }
        sendMessage()
    }

    fun postChatwootReply(conversationId: Long, replyText: String) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        val keys = localKeys.value
        viewModelScope.launch {
            _chatwootError.value = null
            ChatwootSkill.postReply(
                config = ChatwootConfig(keys.chatwootBaseUrl, keys.chatwootAccountId, keys.chatwootApiToken),
                conversationId = conversationId,
                message = replyText
            ).onSuccess {
                _snackbarEvents.tryEmit(strings.chatwootRepliedMsg)
                ChatwootSkill.fetchOpenConversations(
                    ChatwootConfig(keys.chatwootBaseUrl, keys.chatwootAccountId, keys.chatwootApiToken)
                ).onSuccess { _chatwootConversations.value = it }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to post Chatwoot reply"
                _chatwootError.value = msg
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun analyzeCaspianDataInChat(rawData: String): Boolean {
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        val strings = getStrings(lang)
        val report = CaspianSkill.analyzeRawData(rawData)
        if (report == null) {
            _snackbarEvents.tryEmit(strings.caspianInvalidDataMsg)
            return false
        }
        _composerText.value = if (lang == AppLanguage.BN) {
            "Caspian ডেটা অ্যানালিটিক্স ব্যবহার করে নিচের ${report.format} ডেটা বিশ্লেষণ করো এবং মূল KPI ও সারাংশ দেখাও:\n```\n${rawData.trim().take(3500)}\n```"
        } else {
            "Use Caspian structured data analytics to analyze this ${report.format} dataset and summarize the KPIs and anomalies:\n```\n${rawData.trim().take(3500)}\n```"
        }
        sendMessage()
        return true
    }

    fun lookupWikipediaInChat(rawQuery: String) {
        val cleaned = rawQuery.trim()
        if (cleaned.isEmpty()) return
        _composerText.value = "wiki: $cleaned"
        sendMessage()
    }

    fun checkWeatherInChat(rawCity: String) {
        val cleaned = rawCity.trim()
        if (cleaned.isEmpty()) return
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "$cleaned এর বর্তমান আবহাওয়া ও আগামী ৩ দিনের পূর্বাভাস জানাও।"
        } else {
            "Check live weather and 3-day forecast in $cleaned."
        }
        sendMessage()
    }

    fun checkMarketRatesInChat(rawQuery: String) {
        val cleaned = rawQuery.trim().ifEmpty { "USD to BDT and Bitcoin" }
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "লাইভ রেট অনুযায়ী হিসাব ও বিশ্লেষণ দাও: $cleaned"
        } else {
            "Using live exchange & crypto rates, calculate and explain: $cleaned"
        }
        sendMessage()
    }

    fun translateInChat(sourceText: String, targetLanguage: String, tone: String) {
        val cleaned = sourceText.trim()
        if (cleaned.isEmpty()) return
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "নিচের লেখাটি \"$targetLanguage\" ভাষায় ($tone টোনে) প্রাকৃতিকভাবে অনুবাদ করো এবং কোনো গ্রামার ভুল থাকলে ঠিক করে সংক্ষেপে ব্যাখ্যা দাও:\n\n\"$cleaned\""
        } else {
            "Translate the following text into $targetLanguage with a $tone tone, fix any grammar issues, and briefly highlight key phrasing:\n\n\"$cleaned\""
        }
        sendMessage()
    }

    fun automateBrowserTaskInChat(rawUrl: String, goal: String) {
        val trimmedUrl = rawUrl.trim()
        if (trimmedUrl.isEmpty()) return
        val normalized = if (trimmedUrl.startsWith("http://", true) || trimmedUrl.startsWith("https://", true)) {
            trimmedUrl
        } else {
            "https://$trimmedUrl"
        }
        val safeGoal = goal.trim().ifEmpty { "Extract key sections, links, and interactive controls" }
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "browser-use অটোমেশন চালাও: $normalized\nলক্ষ্য: $safeGoal\nপৃষ্ঠার ইন্টারেক্টিভ এলিমেন্ট [0], [1], ... বিশ্লেষণ করে ধাপে ধাপে অ্যাকশন ও ফলাফল দাও।"
        } else {
            "Run browser-use automation on $normalized\nGoal: $safeGoal\nUse the extracted text and indexed interactive elements to return extracted data and step-by-step actions."
        }
        sendMessage()
    }

    fun runReplicaSkillInChat(subSkill: ReplicaSubSkill, targetInput: String) {
        val cleaned = targetInput.trim()
        if (cleaned.isEmpty()) return
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "/${subSkill.commandId} (${subSkill.titleBn}) চালাও:\nটার্গেট: $cleaned\nস্পষ্ট, কাঠামোবদ্ধ ও ব্যবহারযোগ্য আউটপুট দাও।"
        } else {
            "/${subSkill.commandId} (${subSkill.titleEn}):\nTarget: $cleaned\nDeliver a thorough, structured, production-ready output."
        }
        sendMessage()
    }

    fun verifyAndSaveOmniRoute(rawUrl: String, apiKey: String) {
        viewModelScope.launch {
            val cleanUrl = rawUrl.trim().ifEmpty { OmniRouteSkill.DEFAULT_BASE_URL }
            apiKeyStore.saveOmniRouteConfig(cleanUrl, apiKey)
            _omniRouteStatus.value = "..."
            OmniRouteSkill.verifyGateway(cleanUrl, apiKey)
                .onSuccess { status ->
                    _omniRouteModels.value = status.discoveredModels
                    val count = status.discoveredModels.size
                    _omniRouteStatus.value = if (count > 0) {
                        "Connected (${status.normalizedChatUrl}) • $count models"
                    } else {
                        "Ready (${status.normalizedChatUrl})"
                    }
                }
                .onFailure { err ->
                    _omniRouteModels.value = emptyList()
                    _omniRouteStatus.value = "Saved URL (${OmniRouteSkill.normalizeChatCompletionsUrl(cleanUrl)}): ${err.localizedMessage ?: "Unreachable from device"}"
                }
        }
    }

    fun activateOmniRouteProvider(rawUrl: String, apiKey: String, model: String) {
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        val strings = getStrings(lang)
        viewModelScope.launch {
            val cleanUrl = rawUrl.trim().ifEmpty { OmniRouteSkill.DEFAULT_BASE_URL }
            apiKeyStore.saveOmniRouteConfig(cleanUrl, apiKey)
            val chosenModel = model.trim().ifEmpty { AiProvider.OMNIROUTE.defaultModel }
            val updated = settings.value.copy(
                provider = AiProvider.OMNIROUTE.name,
                modelName = chosenModel,
                customEndpointUrl = OmniRouteSkill.normalizeChatCompletionsUrl(cleanUrl)
            )
            chatRepository.saveSettings(updated)
            _snackbarEvents.tryEmit(strings.omniRouteActivatedMsg)
        }
    }

    fun updateSocialSearchQuery(query: String) {
        _socialSearchQuery.value = query
    }

    fun setSocialTab(tab: SocialDashboardTab) {
        _socialActiveTab.value = tab
    }

    fun toggleSocialPlatform(platform: SocialPlatform) {
        val current = _selectedSocialPlatforms.value.toMutableSet()
        if (platform in current && current.size > 1) {
            current.remove(platform)
        } else {
            current.add(platform)
        }
        _selectedSocialPlatforms.value = current
    }

    fun selectAllSocialPlatforms() {
        _selectedSocialPlatforms.value = SocialPlatform.entries.toSet()
    }

    fun searchSocialDashboard(
        overrideQuery: String? = null,
        targetTab: SocialDashboardTab? = null,
        platformsOverride: Set<SocialPlatform>? = null
    ) {
        val rawInput = (overrideQuery ?: _socialSearchQuery.value).trim()
        if (rawInput.isEmpty()) return

        val commandIntent = SocialMediaSearchSkill.detectSocialCommand(rawInput)
        val effectiveQuery = commandIntent?.cleanedQuery ?: rawInput
        val effectivePlatforms = (platformsOverride ?: commandIntent?.platforms?.toSet() ?: _selectedSocialPlatforms.value)
            .ifEmpty { SocialPlatform.entries.toSet() }

        _socialSearchQuery.value = rawInput
        _selectedSocialPlatforms.value = effectivePlatforms
        if (targetTab != null) {
            _socialActiveTab.value = targetTab
        } else if (commandIntent != null) {
            _socialActiveTab.value = if (commandIntent.searchProfiles && !commandIntent.searchVideos) {
                SocialDashboardTab.PROFILES
            } else {
                SocialDashboardTab.VIDEOS
            }
        }

        viewModelScope.launch {
            _isSocialSearching.value = true
            try {
                coroutineScope {
                    val orderedPlatforms = SocialPlatform.entries.filter { it in effectivePlatforms }
                    val videosDeferred = async {
                        SocialMediaSearchSkill.searchVideosSimultaneously(effectiveQuery, orderedPlatforms)
                    }
                    val profilesDeferred = async {
                        SocialMediaSearchSkill.searchProfilesSimultaneously(effectiveQuery, orderedPlatforms)
                    }
                    val videos = videosDeferred.await()
                    val profiles = profilesDeferred.await()
                    _socialVideoResults.value = videos
                    _socialProfileResults.value = profiles

                    if (commandIntent?.prepareFollowApproval == true && profiles.isNotEmpty()) {
                        val targetProfile = profiles.first()
                        _pendingFollowApproval.value = SocialMediaSearchSkill.prepareFollowApproval(
                            profile = targetProfile,
                            requestedAction = if (targetProfile.platform == SocialPlatform.FACEBOOK) {
                                "Friend Request"
                            } else {
                                targetProfile.actionTypeLabel
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Social dashboard search failed", e)
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Social search failed")
            } finally {
                _isSocialSearching.value = false
            }
        }
    }

    fun saveFavoriteFromProfile(profile: SocialProfileResult) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.saveFavoriteAccount(
                platform = profile.platform,
                handle = profile.handle,
                displayName = profile.displayName,
                profileUrl = profile.profileUrl,
                bio = profile.bio
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.socialFavSavedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save favorite")
            }
        }
    }

    fun saveFavoriteManual(
        platform: SocialPlatform,
        handleOrName: String,
        notes: String = ""
    ) {
        val clean = handleOrName.trim()
        if (clean.isEmpty()) return
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val slug = SocialPlatform.normalizeHandleSlug(clean)
            val res = chatRepository.saveFavoriteAccount(
                platform = platform,
                handle = "@$slug",
                displayName = clean,
                profileUrl = platform.directProfileUrl(slug),
                bio = notes.trim(),
                notes = notes.trim()
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.socialFavSavedMsg)
            }
        }
    }

    fun removeFavoriteAccount(accountId: String) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.removeFavoriteAccount(accountId)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.socialFavRemovedMsg)
            }
        }
    }

    fun requestFollowApproval(
        profile: SocialProfileResult,
        actionType: String = profile.actionTypeLabel
    ) {
        _pendingFollowApproval.value = SocialMediaSearchSkill.prepareFollowApproval(
            profile = profile,
            requestedAction = actionType
        )
    }

    fun requestFollowApprovalForFavorite(favorite: FavoriteAccount) {
        val platform = SocialPlatform.fromRaw(favorite.platform)
        _pendingFollowApproval.value = PendingFollowApproval(
            platform = platform,
            displayName = favorite.displayName,
            handle = favorite.handle,
            profileUrl = favorite.profileUrl,
            actionType = platform.defaultActionLabel,
            bioSummary = favorite.bio
        )
    }

    fun confirmFollowApproval() {
        val approval = _pendingFollowApproval.value ?: return
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        _pendingFollowApproval.value = null
        openUrlPreview(approval.profileUrl)
        _snackbarEvents.tryEmit(strings.socialApprovalApprovedMsg)
    }

    fun dismissFollowApproval() {
        if (_pendingFollowApproval.value != null) {
            val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
            _pendingFollowApproval.value = null
            _snackbarEvents.tryEmit(strings.socialApprovalCancelledMsg)
        }
    }

    fun summarizeSocialVideoInChat(video: SocialVideoResult) {
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        _composerText.value = if (lang == AppLanguage.BN) {
            "${video.platform.displayName} ভিডিওর শিরোনাম, চ্যানেল ও লিংক অনুযায়ী সংক্ষিপ্ত বিবরণ দাও:\nশিরোনাম: ${video.title}\nচ্যানেল: ${video.channelName}\nলিংক: ${video.videoUrl}"
        } else {
            "Summarize key context and shareable highlights for this ${video.platform.displayName} video:\nTitle: ${video.title}\nCreator: ${video.channelName}\nURL: ${video.videoUrl}"
        }
        sendMessage()
    }

    fun toggleSkill(skill: AgentSkillId, enabled: Boolean) {
        val current = settings.value
        val currentSet = AgentSkillId.parseSet(current.enabledSkills).toMutableSet()
        if (enabled) currentSet.add(skill) else currentSet.remove(skill)
        val orderedList = AgentSkillId.entries.filter { it in currentSet }.map { it.name }
        viewModelScope.launch {
            chatRepository.saveSettings(current.copy(enabledSkills = orderedList))
        }
    }

    fun addMemory(title: String, content: String, category: MemoryCategory) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.addMemory(title, content, category)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.memorySavedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save memory.")
            }
        }
    }

    fun toggleMemory(memory: AgentMemory) {
        viewModelScope.launch {
            chatRepository.toggleMemoryEnabled(memory.id, !memory.enabled)
        }
    }

    fun updateMemorySearchQuery(query: String) {
        _memorySearchQuery.value = query
    }

    fun updateMemory(memoryId: String, title: String, content: String, category: MemoryCategory) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.updateMemory(memoryId, title, content, category)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.memorySavedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update memory.")
            }
        }
    }

    fun upsertContactRule(rule: ContactMemoryRule) {
        viewModelScope.launch {
            val res = chatRepository.upsertContactMemoryRule(rule)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save contact rule.")
            }
        }
    }

    fun deleteContactRule(contactKey: String) {
        viewModelScope.launch {
            chatRepository.deleteContactMemoryRule(contactKey)
        }
    }

    fun saveAgentConfig(updatedConfig: AgentAutomationConfig) {
        viewModelScope.launch {
            chatRepository.saveAgentConfig(updatedConfig)
        }
    }

    fun saveAgentIntegrationKeys(
        geminiDirectKey: String,
        groqKey: String,
        backendBaseUrl: String,
        backendAuthToken: String,
        liveKitServerUrl: String,
        telegramBotToken: String,
        discordBotToken: String,
        discordChannelId: String
    ) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.saveAgentIntegrationKeys(
                geminiDirectKey = geminiDirectKey,
                groqKey = groqKey,
                backendBaseUrl = backendBaseUrl,
                backendAuthToken = backendAuthToken,
                liveKitServerUrl = liveKitServerUrl,
                telegramBotToken = telegramBotToken,
                discordBotToken = discordBotToken,
                discordChannelId = discordChannelId
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.configSavedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save API configuration.")
            }
        }
    }

    fun testAgentConnections() {
        viewModelScope.launch {
            _isTestingConnections.value = true
            try {
                _connectionReport.value = AutoReplyEngine.testAllConnections(localKeys.value, settings.value)
            } finally {
                _isTestingConnections.value = false
            }
        }
    }

    fun evaluateTestIncomingMessage(
        context: Context,
        platform: MessagingPlatform,
        senderName: String,
        messageText: String
    ) {
        if (_isEvaluatingTestMessage.value) return
        viewModelScope.launch {
            _isEvaluatingTestMessage.value = true
            try {
                val activeMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
                val senderKey = "${platform.name}:${senderName.trim().lowercase()}"
                val outcome = AutoReplyEngine.handleIncomingMessage(
                    context = context.applicationContext,
                    repository = chatRepository,
                    platform = platform,
                    senderName = senderName.trim(),
                    senderKey = senderKey,
                    messageText = messageText.trim(),
                    memories = activeMemories,
                    settings = settings.value,
                    keys = localKeys.value,
                    config = agentConfig.value,
                    skipDedupe = true
                )
                _snackbarEvents.tryEmit("${outcome.status.name}: ${outcome.detail.take(100)}")
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Evaluation error")
            } finally {
                _isEvaluatingTestMessage.value = false
            }
        }
    }

    fun approveAndSendPending(context: Context, approval: PendingApproval, replyText: String) {
        viewModelScope.launch {
            val platform = MessagingPlatform.fromRaw(approval.platform)
            val result = AuthorizedReplyBridge.dispatchAuthorizedReply(
                context = context.applicationContext,
                platform = platform,
                senderKey = approval.senderKey,
                replyText = replyText,
                keys = localKeys.value
            )
            if (result.isSuccess) {
                chatRepository.updatePendingApprovalStatus(
                    id = approval.id,
                    proposedReply = replyText,
                    status = MessageDeliveryStatus.SENT_APPROVED,
                    retryCount = approval.retryCount
                )
                chatRepository.logConversation(
                    platform = platform,
                    senderName = approval.senderName,
                    senderKey = approval.senderKey,
                    incomingMessage = approval.originalMessage,
                    replyMessage = replyText,
                    confidence = approval.confidence,
                    deliveryStatus = MessageDeliveryStatus.SENT_APPROVED
                )
                _snackbarEvents.tryEmit(result.getOrDefault("Reply sent."))
            } else {
                val err = result.exceptionOrNull()?.message ?: "Delivery failed."
                chatRepository.updatePendingApprovalStatus(
                    id = approval.id,
                    proposedReply = replyText,
                    status = MessageDeliveryStatus.FAILED,
                    retryCount = approval.retryCount
                )
                chatRepository.logConversation(
                    platform = platform,
                    senderName = approval.senderName,
                    senderKey = approval.senderKey,
                    incomingMessage = approval.originalMessage,
                    replyMessage = replyText,
                    confidence = approval.confidence,
                    deliveryStatus = MessageDeliveryStatus.FAILED,
                    errorDetail = err
                )
                _snackbarEvents.tryEmit("Failed: $err")
            }
        }
    }

    fun dismissPendingApproval(approval: PendingApproval) {
        viewModelScope.launch {
            chatRepository.deletePendingApproval(approval.id)
        }
    }

    fun startVoiceCallForPending(context: Context, approval: PendingApproval) {
        val started = VoiceCallSessionManager.startIncomingCall(
            context = context.applicationContext,
            approvalId = approval.id,
            conversationId = "",
            platform = MessagingPlatform.fromRaw(approval.platform),
            senderName = approval.senderName,
            senderKey = approval.senderKey,
            originalMessage = approval.originalMessage,
            reasonForHelp = approval.reasonForHelp,
            initialDraft = approval.proposedReply
        )
        if (!started) {
            _snackbarEvents.tryEmit("Another AI call is already active.")
        }
    }

    fun deleteMemory(memoryId: String) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.deleteMemory(memoryId)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.memoryDeletedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete memory.")
            }
        }
    }

    fun sendMessage() {
        sendMessageInternal(overridePrompt = null, liveVoiceTurn = false)
    }

    private fun sendMessageInternal(
        overridePrompt: String?,
        liveVoiceTurn: Boolean
    ) {
        if (_isGenerating.value) return
        val currentSettings = settings.value
        val lang = AppLanguage.fromCode(currentSettings.languageCode)
        val strings = getStrings(lang)
        val promptText = (overridePrompt ?: _composerText.value).trim()
        val imageToAttach = if (liveVoiceTurn) null else _attachedImage.value
        val docToAttach = if (liveVoiceTurn) null else _attachedDocument.value

        if (promptText.isEmpty() && imageToAttach == null && docToAttach == null) {
            _snackbarEvents.tryEmit(strings.emptyInputError)
            return
        }

        val provider = AiProvider.fromRaw(currentSettings.provider)
        val rawModel = currentSettings.modelName.trim().ifEmpty { provider.defaultModel }
        val modelName = if (provider == AiProvider.GEMINI && rawModel !in AiProvider.GEMINI.availableModels) {
            AiProvider.GEMINI.defaultModel
        } else {
            rawModel
        }
        val existingHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val activeMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
        val enabledSkills = AgentSkillId.parseSet(currentSettings.enabledSkills)

        // Clear composer and previous error immediately for responsive UX
        _composerText.value = ""
        if (!liveVoiceTurn) {
            _attachedImage.value = null
            _attachedDocument.value = null
        }
        _lastError.value = null
        voiceManager.stopListening()
        if (liveVoiceTurn) {
            _liveVoicePhase.value = LiveVoiceAgentPhase.THINKING
        }

        activeGenerationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingReply.value = ""
            _skillStatusText.value = null
            try {
                val targetChatId = _activeChatId.value ?: run {
                    val autoTitle = promptText.ifEmpty {
                        docToAttach?.fileName ?: if (lang == AppLanguage.BN) "ছবি বিশ্লেষণ" else "Image Analysis"
                    }.take(48)
                    val createdResult = chatRepository.createChat(
                        title = autoTitle,
                        preview = autoTitle,
                        provider = provider,
                        modelName = modelName
                    )
                    val newId = createdResult.getOrElse { err ->
                        _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to create chat.")
                        return@launch
                    }
                    _activeChatId.value = newId
                    newId
                }

                val savedUserContent = buildString {
                    if (docToAttach != null) {
                        append("[📄 ${docToAttach.fileName}]\n")
                    }
                    if (promptText.isNotEmpty()) {
                        append(promptText)
                    } else if (docToAttach == null) {
                        append(if (lang == AppLanguage.BN) "[ছবি পাঠানো হয়েছে]" else "[Image attached]")
                    }
                }

                val userSaveRes = chatRepository.addMessage(
                    chatId = targetChatId,
                    role = MessageRole.USER,
                    content = savedUserContent,
                    hasImage = imageToAttach != null,
                    imageThumbBase64 = imageToAttach?.firestoreThumbBase64,
                    provider = provider,
                    modelName = modelName
                )
                if (userSaveRes.isFailure) {
                    _snackbarEvents.tryEmit(
                        userSaveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save message."
                    )
                    return@launch
                }

                // 1. Explicit agentmemory command check ("remember: ..." / "মনে রাখো: ...")
                if (AgentSkillId.AGENT_MEMORY in enabledSkills) {
                    val explicitMemory = parseExplicitRememberCommand(promptText)
                    if (explicitMemory != null) {
                        chatRepository.addMemory(
                            title = explicitMemory.first,
                            content = explicitMemory.second,
                            category = MemoryCategory.PREFERENCE
                        )
                    }
                }

                // 2. Composio GitHub Connector if GitHub repo URLs appear
                val githubRepos = mutableListOf<GitHubRepoSnapshot>()
                if (AgentSkillId.COMPOSIO in enabledSkills) {
                    val slugs = ComposioSkill.extractGitHubRepoSlugs(promptText)
                    if (slugs.isNotEmpty()) {
                        _skillStatusText.value = strings.composioStatusFetching
                        for ((owner, repo) in slugs) {
                            ComposioSkill.fetchGitHubRepo(owner, repo)
                                .onSuccess { githubRepos.add(it) }
                                .onFailure { Log.w(TAG, "GitHub fetch failed for $owner/$repo: ${it.message}") }
                        }
                        _skillStatusText.value = null
                    }
                }

                // 3. Stagehand Observe & Extract + browser-use live webpage extraction
                val browsedPages = mutableListOf<WebPageSnapshot>()
                val stagehandObservations = mutableListOf<StagehandObservation>()
                val urls = WebBrowserSkill.extractUrls(promptText)
                if (urls.isNotEmpty()) {
                    val useStagehand = AgentSkillId.STAGEHAND in enabledSkills &&
                        (StagehandSkill.isStagehandRequested(promptText) || AgentSkillId.BROWSER_USE !in enabledSkills)
                    if (useStagehand) {
                        _skillStatusText.value = strings.stagehandStatus
                        for (url in urls) {
                            StagehandSkill.observeUrl(url)
                                .onSuccess { stagehandObservations.add(it) }
                                .onFailure { Log.w(TAG, "Stagehand failed for $url: ${it.message}") }
                        }
                        _skillStatusText.value = null
                    }
                    if (AgentSkillId.BROWSER_USE in enabledSkills && stagehandObservations.isEmpty()) {
                        _skillStatusText.value = strings.browsingUrlStatus
                        for (url in urls) {
                            WebBrowserSkill.fetchPage(url)
                                .onSuccess { page -> browsedPages.add(page) }
                                .onFailure { err ->
                                    Log.w(TAG, "browser-use failed for $url: ${err.message}")
                                }
                        }
                        if (browsedPages.isEmpty() && githubRepos.isEmpty()) {
                            _snackbarEvents.tryEmit(strings.browserFetchFailed)
                        }
                        _skillStatusText.value = null
                    }
                }

                // 4. Deterministic math sandbox check
                val mathResult = if (AgentSkillId.CODE_SANDBOX in enabledSkills) {
                    MathSandboxSkill.tryEvaluateExpression(promptText)
                } else null

                // 5. Caspian deterministic CSV/JSON analytics check
                val caspianReport = if (AgentSkillId.CASPIAN_DATA in enabledSkills) {
                    CaspianSkill.analyzeRawData(docToAttach?.content ?: promptText)
                } else null

                // 6. Wikipedia Live Knowledge check ("wiki: ..." / "উইকি: ...")
                val wikiQuery = if (AgentSkillId.WIKI_KNOWLEDGE in enabledSkills) {
                    WikipediaLiveSkill.extractExplicitQuery(promptText)
                } else null
                val wikiSnapshot = if (wikiQuery != null) {
                    _skillStatusText.value = strings.wikiStatusFetching
                    WikipediaLiveSkill.searchAndFetchSummary(
                        query = wikiQuery,
                        preferBengali = lang == AppLanguage.BN
                    ).getOrNull().also { _skillStatusText.value = null }
                } else null

                // 7. Live Weather Radar check (Open-Meteo keyless API)
                val weatherCity = if (AgentSkillId.WEATHER_RADAR in enabledSkills) {
                    WeatherSkill.extractCityFromPrompt(promptText)
                } else null
                val weatherSnapshot = if (weatherCity != null) {
                    _skillStatusText.value = strings.weatherStatusFetching
                    WeatherSkill.fetchLiveWeather(weatherCity).getOrNull().also {
                        _skillStatusText.value = null
                    }
                } else null

                // 8. Live Currency & Crypto Market Rates check
                val marketRates = if (AgentSkillId.FINANCE_FX in enabledSkills && CurrencyCryptoSkill.isFinanceQuery(promptText)) {
                    _skillStatusText.value = strings.financeRatesStatusFetching
                    CurrencyCryptoSkill.fetchLiveRates().getOrNull().also {
                        _skillStatusText.value = null
                    }
                } else null

                // 9. Universal Social Media Search & Assistant check
                val socialIntent = if (AgentSkillId.SOCIAL_HUB in enabledSkills) {
                    SocialMediaSearchSkill.detectSocialCommand(promptText)
                } else null
                val socialSearchBundle = if (socialIntent != null) {
                    _skillStatusText.value = strings.socialStatusSearching
                    SocialMediaSearchSkill.executeCommandIntent(socialIntent).also { bundle ->
                        _skillStatusText.value = null
                        if (bundle.videos.isNotEmpty()) _socialVideoResults.value = bundle.videos
                        if (bundle.profiles.isNotEmpty()) _socialProfileResults.value = bundle.profiles
                        _socialSearchQuery.value = bundle.query
                        bundle.friendOrFollowApprovalCandidate?.let { candidate ->
                            _pendingFollowApproval.value = candidate
                        }
                    }
                } else null

                var finalReply = ""
                aiEngine.streamReply(
                    prompt = promptText,
                    history = existingHistory,
                    attachedImage = imageToAttach,
                    settings = currentSettings,
                    localKeys = localKeys.value,
                    rateLimitMsg = strings.rateLimitError,
                    missingApiKeyMsg = strings.missingApiKeyError,
                    invalidEndpointMsg = strings.invalidEndpointError,
                    memories = activeMemories,
                    enabledSkills = enabledSkills,
                    browsedPages = browsedPages,
                    stagehandObservations = stagehandObservations,
                    githubRepos = githubRepos,
                    attachedDocument = docToAttach,
                    mathResult = mathResult,
                    caspianReport = caspianReport,
                    wikiSnapshot = wikiSnapshot,
                    weatherSnapshot = weatherSnapshot,
                    marketRates = marketRates,
                    socialSearchBundle = socialSearchBundle,
                    liveVoiceMode = liveVoiceTurn
                ).collect { chunkAccumulated ->
                    finalReply = chunkAccumulated
                    _streamingReply.value = ComposioSkill.stripActionTags(stripMemoryTags(chunkAccumulated))
                }

                if (finalReply.isNotBlank()) {
                    if (AgentSkillId.AGENT_MEMORY in enabledSkills) {
                        val extracted = extractMemoryTags(finalReply)
                        for ((memTitle, memContent) in extracted) {
                            chatRepository.addMemory(
                                title = memTitle,
                                content = memContent,
                                category = MemoryCategory.FACT
                            )
                        }
                    }
                    val cleanedReply = stripMemoryTags(finalReply).ifBlank { finalReply }
                    val aiMsgRes = chatRepository.addMessage(
                        chatId = targetChatId,
                        role = MessageRole.ASSISTANT,
                        content = cleanedReply,
                        hasImage = false,
                        imageThumbBase64 = null,
                        provider = provider,
                        modelName = modelName
                    )
                    if (aiMsgRes.isFailure) {
                        _snackbarEvents.tryEmit(
                            aiMsgRes.exceptionOrNull()?.localizedMessage ?: "Failed to save response."
                        )
                    }
                    chatRepository.updateChatSummary(
                        chatId = targetChatId,
                        preview = cleanedReply.replace("\n", " ").take(120),
                        provider = provider,
                        modelName = modelName
                    )
                    val msgId = aiMsgRes.getOrNull() ?: System.currentTimeMillis().toString()
                    if (liveVoiceTurn && _liveVoiceSessionActive.value) {
                        val started = voiceManager.speak("livekit_$msgId", cleanedReply, lang)
                        _liveVoicePhase.value = if (started) {
                            LiveVoiceAgentPhase.SPEAKING
                        } else {
                            LiveVoiceAgentPhase.IDLE
                        }
                    } else if (currentSettings.autoSpeakReplies) {
                        voiceManager.speak(msgId, cleanedReply, lang)
                    }
                } else if (liveVoiceTurn && _liveVoiceSessionActive.value) {
                    _liveVoicePhase.value = LiveVoiceAgentPhase.IDLE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation error", e)
                val readable = AiEngineRepository.readableError(e, lang == AppLanguage.BN)
                _lastError.value = readable
                _snackbarEvents.tryEmit(readable)
                if (liveVoiceTurn && _liveVoiceSessionActive.value) {
                    _liveVoicePhase.value = LiveVoiceAgentPhase.IDLE
                }
            } finally {
                _skillStatusText.value = null
                _isGenerating.value = false
                _streamingReply.value = null
                if (liveVoiceTurn && _liveVoicePhase.value == LiveVoiceAgentPhase.THINKING) {
                    _liveVoicePhase.value = LiveVoiceAgentPhase.IDLE
                }
            }
        }
    }

    fun regenerateResponse(assistantMessage: ChatMessage) {
        if (_isGenerating.value) return
        val chatId = _activeChatId.value ?: return
        val currentMessages = (messagesState.value as? UiState.Success)?.data ?: return
        val targetIndex = currentMessages.indexOfFirst { it.id == assistantMessage.id }
        if (targetIndex < 0) return

        val precedingMessages = currentMessages.take(targetIndex)
        val userMsg = precedingMessages.lastOrNull {
            MessageRole.fromRaw(it.role) == MessageRole.USER
        } ?: return
        val historyBeforeUser = precedingMessages.dropLastWhile { it.id != userMsg.id }.dropLast(1)

        val currentSettings = settings.value
        val lang = AppLanguage.fromCode(currentSettings.languageCode)
        val strings = getStrings(lang)
        val provider = AiProvider.fromRaw(currentSettings.provider)
        val modelName = currentSettings.modelName.trim().ifEmpty { provider.defaultModel }

        val rehydratedImage = if (userMsg.hasImage && !userMsg.imageThumbBase64.isNullOrBlank()) {
            ImageProcessor.decodeBase64ToBitmap(userMsg.imageThumbBase64)?.let { bmp ->
                ProcessedImage(
                    inferenceBitmap = bmp,
                    inferenceBase64Jpeg = userMsg.imageThumbBase64,
                    firestoreThumbBase64 = userMsg.imageThumbBase64
                )
            }
        } else null

        val activeMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
        val enabledSkills = AgentSkillId.parseSet(currentSettings.enabledSkills)

        activeGenerationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingReply.value = ""
            try {
                val githubRepos = if (AgentSkillId.COMPOSIO in enabledSkills) {
                    ComposioSkill.extractGitHubRepoSlugs(userMsg.content).mapNotNull { (owner, repo) ->
                        ComposioSkill.fetchGitHubRepo(owner, repo).getOrNull()
                    }
                } else emptyList()

                val urls = WebBrowserSkill.extractUrls(userMsg.content)
                val stagehandObservations = if (AgentSkillId.STAGEHAND in enabledSkills && StagehandSkill.isStagehandRequested(userMsg.content)) {
                    urls.mapNotNull { url -> StagehandSkill.observeUrl(url).getOrNull() }
                } else emptyList()

                val browsedPages = if (AgentSkillId.BROWSER_USE in enabledSkills && stagehandObservations.isEmpty()) {
                    urls.mapNotNull { url -> WebBrowserSkill.fetchPage(url).getOrNull() }
                } else emptyList()

                val mathResult = if (AgentSkillId.CODE_SANDBOX in enabledSkills) {
                    MathSandboxSkill.tryEvaluateExpression(userMsg.content)
                } else null

                val caspianReport = if (AgentSkillId.CASPIAN_DATA in enabledSkills) {
                    CaspianSkill.analyzeRawData(userMsg.content)
                } else null

                val wikiSnapshot = if (AgentSkillId.WIKI_KNOWLEDGE in enabledSkills) {
                    WikipediaLiveSkill.extractExplicitQuery(userMsg.content)?.let { q ->
                        WikipediaLiveSkill.searchAndFetchSummary(q, lang == AppLanguage.BN).getOrNull()
                    }
                } else null

                val weatherSnapshot = if (AgentSkillId.WEATHER_RADAR in enabledSkills) {
                    WeatherSkill.extractCityFromPrompt(userMsg.content)?.let { city ->
                        WeatherSkill.fetchLiveWeather(city).getOrNull()
                    }
                } else null

                val marketRates = if (AgentSkillId.FINANCE_FX in enabledSkills && CurrencyCryptoSkill.isFinanceQuery(userMsg.content)) {
                    CurrencyCryptoSkill.fetchLiveRates().getOrNull()
                } else null

                val socialSearchBundle = if (AgentSkillId.SOCIAL_HUB in enabledSkills) {
                    SocialMediaSearchSkill.detectSocialCommand(userMsg.content)?.let {
                        SocialMediaSearchSkill.executeCommandIntent(it)
                    }
                } else null

                var newReply = ""
                aiEngine.streamReply(
                    prompt = userMsg.content,
                    history = historyBeforeUser,
                    attachedImage = rehydratedImage,
                    settings = currentSettings,
                    localKeys = localKeys.value,
                    rateLimitMsg = strings.rateLimitError,
                    missingApiKeyMsg = strings.missingApiKeyError,
                    invalidEndpointMsg = strings.invalidEndpointError,
                    memories = activeMemories,
                    enabledSkills = enabledSkills,
                    browsedPages = browsedPages,
                    stagehandObservations = stagehandObservations,
                    githubRepos = githubRepos,
                    mathResult = mathResult,
                    caspianReport = caspianReport,
                    wikiSnapshot = wikiSnapshot,
                    weatherSnapshot = weatherSnapshot,
                    marketRates = marketRates,
                    socialSearchBundle = socialSearchBundle
                ).collect { chunk ->
                    newReply = chunk
                    _streamingReply.value = ComposioSkill.stripActionTags(stripMemoryTags(chunk))
                }

                if (newReply.isNotBlank()) {
                    val cleaned = stripMemoryTags(newReply).ifBlank { newReply }
                    val updateRes = chatRepository.updateMessageContent(
                        messageId = assistantMessage.id,
                        content = cleaned,
                        provider = provider,
                        modelName = modelName
                    )
                    if (updateRes.isFailure) {
                        _snackbarEvents.tryEmit(
                            updateRes.exceptionOrNull()?.localizedMessage ?: "Failed to update response."
                        )
                    }
                    chatRepository.updateChatSummary(
                        chatId = chatId,
                        preview = cleaned.replace("\n", " ").take(120),
                        provider = provider,
                        modelName = modelName
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate failed", e)
                _snackbarEvents.tryEmit(AiEngineRepository.readableError(e, lang == AppLanguage.BN))
            } finally {
                _skillStatusText.value = null
                _isGenerating.value = false
                _streamingReply.value = null
            }
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _skillStatusText.value = null
        _isGenerating.value = false
        _streamingReply.value = null
    }

    fun renameChat(chatId: String, newTitle: String) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            val res = chatRepository.renameChat(chatId, newTitle)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.chatRenamedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Rename failed.")
            }
        }
    }

    fun deleteChat(chatId: String) {
        val strings = getStrings(AppLanguage.fromCode(settings.value.languageCode))
        viewModelScope.launch {
            if (_activeChatId.value == chatId) {
                startNewChat()
            }
            val res = chatRepository.deleteChat(chatId)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.chatDeletedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Delete failed.")
            }
        }
    }

    fun toggleVoiceInput() {
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        val strings = getStrings(lang)
        if (voiceManager.isListening.value) {
            voiceManager.stopListening()
            return
        }
        if (!voiceManager.isSpeechRecognitionAvailable()) {
            _snackbarEvents.tryEmit(strings.speechUnavailable)
            return
        }
        val baseText = _composerText.value.trim()
        voiceManager.startListening(
            language = lang,
            onPartialResult = { partial ->
                _composerText.value = if (baseText.isEmpty()) partial else "$baseText $partial"
            },
            onFinalResult = { final ->
                _composerText.value = if (baseText.isEmpty()) final else "$baseText $final"
            },
            onError = { errMsg ->
                _snackbarEvents.tryEmit(errMsg)
            }
        )
    }

    fun toggleSpeakMessage(messageId: String, content: String) {
        val lang = AppLanguage.fromCode(settings.value.languageCode)
        voiceManager.speak(messageId, content, lang)
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun saveSettings(
        updated: AssistantSettings,
        groqKey: String,
        openAiKey: String,
        customKey: String,
        omniRouteUrl: String = localKeys.value.omniRouteUrl,
        omniRouteKey: String = localKeys.value.omniRouteKey
    ) {
        val strings = getStrings(AppLanguage.fromCode(updated.languageCode))
        viewModelScope.launch {
            apiKeyStore.saveProviderKeys(groqKey, openAiKey, customKey)
            apiKeyStore.saveOmniRouteConfig(omniRouteUrl, omniRouteKey)
            val res = chatRepository.saveSettings(updated)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(strings.settingsSavedMsg)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save settings.")
            }
        }
    }

    fun quickToggleLanguage() {
        val current = settings.value
        val nextLang = if (AppLanguage.fromCode(current.languageCode) == AppLanguage.BN) {
            AppLanguage.EN
        } else {
            AppLanguage.BN
        }
        viewModelScope.launch {
            chatRepository.saveSettings(current.copy(languageCode = nextLang.code))
        }
    }

    fun quickToggleTheme(isCurrentlyDark: Boolean) {
        val current = settings.value
        val nextTheme = if (isCurrentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        viewModelScope.launch {
            chatRepository.saveSettings(current.copy(themeMode = nextTheme.name))
        }
    }

    fun buildExportMarkdown(): String? {
        val messages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        if (messages.isEmpty()) return null
        val assistantName = settings.value.assistantName.ifBlank { "SRS AI" }
        val activeChat = (chatsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == _activeChatId.value }
        return buildString {
            appendLine("# ${activeChat?.title ?: assistantName}")
            appendLine()
            messages.forEach { msg ->
                val author = if (MessageRole.fromRaw(msg.role) == MessageRole.USER) "User" else assistantName
                appendLine("### $author (${msg.modelName})")
                appendLine(msg.content)
                appendLine()
            }
        }
    }

    fun dismissError() {
        _lastError.value = null
    }

    fun showToast(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        _liveVoiceSessionActive.value = false
        activeGenerationJob?.cancel()
        voiceManager.release()
    }

    private fun parseExplicitRememberCommand(input: String): Pair<String, String>? {
        val prefixes = listOf("remember:", "remember that", "মনে রাখো:", "মনে রেখো:", "মনে রাখুন:")
        val lower = input.lowercase().trim()
        val matched = prefixes.firstOrNull { lower.startsWith(it) } ?: return null
        val fact = input.trim().drop(matched.length).trim()
        if (fact.length < 3) return null
        val title = fact.split(" ", "\n").take(5).joinToString(" ").take(60)
        return title to fact.take(900)
    }

    private fun extractMemoryTags(reply: String): List<Pair<String, String>> {
        val regex = Regex("""\[\[MEMORY:\s*([^|\]]+)\|\s*([^\]]+)\]\]""")
        return regex.findAll(reply).mapNotNull { match ->
            val t = match.groupValues[1].trim().take(80)
            val c = match.groupValues[2].trim().take(900)
            if (t.isNotEmpty() && c.isNotEmpty()) t to c else null
        }.toList()
    }

    private fun stripMemoryTags(reply: String): String {
        return reply.replace(Regex("""\[\[MEMORY:[^\]]*\]\]"""), "").trimEnd()
    }
}
