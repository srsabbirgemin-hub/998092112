package com.example.ui.chat

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.ImageProcessor
import com.example.data.ai.ProcessedImage
import com.example.data.model.AgentSkillId
import com.example.data.model.AiProvider
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.MessageRole
import com.example.data.model.UiState
import com.example.skills.AttachedDocument
import com.example.skills.ComposioAction
import com.example.skills.ComposioSkill
import com.example.ui.components.AiThinkingIndicator
import com.example.ui.components.LiveVoiceAgentDialog
import com.example.ui.components.MarkdownMessageView
import com.example.ui.components.WebAndCodePreviewDialog
import com.example.ui.dashboard.AgentDashboardScreen
import com.example.ui.skills.SkillsHubScreen
import com.example.ui.social.FollowApprovalDialog
import com.example.ui.social.SocialDashboardScreen
import com.example.ui.strings.AppStrings
import com.example.ui.strings.QuickPrompt
import com.example.ui.strings.getStrings
import kotlinx.coroutines.launch

@Composable
fun ChatWorkspaceScreen(
    viewModel: ChatViewModel,
    isDarkTheme: Boolean
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val localKeys by viewModel.localKeys.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val attachedImage by viewModel.attachedImage.collectAsStateWithLifecycle()
    val attachedDocument by viewModel.attachedDocument.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val skillStatusText by viewModel.skillStatusText.collectAsStateWithLifecycle()
    val activePreviewPayload by viewModel.activePreviewPayload.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val composioAccounts by viewModel.composioAccounts.collectAsStateWithLifecycle()
    val composioSyncError by viewModel.composioSyncError.collectAsStateWithLifecycle()
    val liveVoiceSessionActive by viewModel.liveVoiceSessionActive.collectAsStateWithLifecycle()
    val liveVoicePhase by viewModel.liveVoicePhase.collectAsStateWithLifecycle()
    val voiceLevel by viewModel.voiceLevel.collectAsStateWithLifecycle()
    val liveKitStatus by viewModel.liveKitStatus.collectAsStateWithLifecycle()
    val chatwootConversations by viewModel.chatwootConversations.collectAsStateWithLifecycle()
    val chatwootError by viewModel.chatwootError.collectAsStateWithLifecycle()
    val isChatwootSyncing by viewModel.isChatwootSyncing.collectAsStateWithLifecycle()
    val omniRouteStatus by viewModel.omniRouteStatus.collectAsStateWithLifecycle()
    val omniRouteModels by viewModel.omniRouteModels.collectAsStateWithLifecycle()
    val searchQuery by viewModel.chatSearchQuery.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val lastError by viewModel.lastError.collectAsStateWithLifecycle()
    val socialSearchQuery by viewModel.socialSearchQuery.collectAsStateWithLifecycle()
    val selectedSocialPlatforms by viewModel.selectedSocialPlatforms.collectAsStateWithLifecycle()
    val socialActiveTab by viewModel.socialActiveTab.collectAsStateWithLifecycle()
    val isSocialSearching by viewModel.isSocialSearching.collectAsStateWithLifecycle()
    val socialVideoResults by viewModel.socialVideoResults.collectAsStateWithLifecycle()
    val socialProfileResults by viewModel.socialProfileResults.collectAsStateWithLifecycle()
    val favoriteAccounts by viewModel.favoriteAccounts.collectAsStateWithLifecycle()
    val pendingFollowApproval by viewModel.pendingFollowApproval.collectAsStateWithLifecycle()
    val agentConfig by viewModel.agentConfig.collectAsStateWithLifecycle()
    val agentConversations by viewModel.conversations.collectAsStateWithLifecycle()
    val pendingApprovals by viewModel.pendingApprovals.collectAsStateWithLifecycle()
    val callHistory by viewModel.callHistory.collectAsStateWithLifecycle()
    val filteredMemories by viewModel.filteredMemories.collectAsStateWithLifecycle()
    val memorySearchQuery by viewModel.memorySearchQuery.collectAsStateWithLifecycle()
    val contactRules by viewModel.contactRules.collectAsStateWithLifecycle()
    val connectionReport by viewModel.connectionReport.collectAsStateWithLifecycle()
    val isTestingConnections by viewModel.isTestingConnections.collectAsStateWithLifecycle()
    val isEvaluatingTestMessage by viewModel.isEvaluatingTestMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val language = AppLanguage.fromCode(settings.languageCode)
    val strings = getStrings(language)

    val liveVoicePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startLiveVoiceSession()
        } else {
            viewModel.showToast(strings.micPermissionDenied)
        }
    }

    val launchLiveVoiceWithPermissionCheck: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.startLiveVoiceSession()
        } else {
            liveVoicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var showSettings by remember { mutableStateOf(false) }
    var showSkillsHub by remember { mutableStateOf(false) }
    var showSocialDashboard by remember { mutableStateOf(false) }
    var showAgentDashboard by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ChatSession?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatSession?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (liveVoiceSessionActive) {
        LiveVoiceAgentDialog(
            assistantName = settings.assistantName.ifBlank { "SRS AI" },
            phase = liveVoicePhase,
            voiceLevel = voiceLevel,
            liveTranscript = composerText,
            streamingReply = streamingReply,
            strings = strings,
            onInterruptAndSpeak = viewModel::interruptAndListenLiveVoice,
            onEndSession = viewModel::stopLiveVoiceSession
        )
    }

    pendingFollowApproval?.let { approval ->
        FollowApprovalDialog(
            approval = approval,
            strings = strings,
            onApprove = viewModel::confirmFollowApproval,
            onDecline = viewModel::dismissFollowApproval
        )
    }

    activePreviewPayload?.let { payload ->
        WebAndCodePreviewDialog(
            payload = payload,
            strings = strings,
            onAskAiWithDom = viewModel::askAiWithDomSnapshot,
            onDismiss = viewModel::closePreview
        )
    }

    if (showSettings) {
        SettingsScreen(
            initialSettings = settings,
            initialKeys = localKeys,
            onBack = { showSettings = false },
            onSave = { updated, groqKey, openAiKey, customKey, omniRouteUrl, omniRouteKey ->
                viewModel.saveSettings(updated, groqKey, openAiKey, customKey, omniRouteUrl, omniRouteKey)
            }
        )
        return
    }

    if (showAgentDashboard) {
        AgentDashboardScreen(
            config = agentConfig,
            keys = localKeys,
            conversations = agentConversations,
            pendingApprovals = pendingApprovals,
            callHistory = callHistory,
            memories = filteredMemories,
            memorySearchQuery = memorySearchQuery,
            contactRules = contactRules,
            connectionReport = connectionReport,
            isTestingConnections = isTestingConnections,
            isEvaluatingTestMessage = isEvaluatingTestMessage,
            strings = strings,
            onBack = { showAgentDashboard = false },
            onOpenSettings = {
                showAgentDashboard = false
                showSettings = true
            },
            onSaveAgentConfig = viewModel::saveAgentConfig,
            onSaveApiConfig = viewModel::saveAgentIntegrationKeys,
            onTestConnections = viewModel::testAgentConnections,
            onEvaluateIncomingMessage = { platform, sender, message ->
                viewModel.evaluateTestIncomingMessage(context, platform, sender, message)
            },
            onApproveAndSend = { approval, replyText ->
                viewModel.approveAndSendPending(context, approval, replyText)
            },
            onDismissApproval = viewModel::dismissPendingApproval,
            onStartVoiceCallForApproval = { approval ->
                viewModel.startVoiceCallForPending(context, approval)
            },
            onMemorySearchChange = viewModel::updateMemorySearchQuery,
            onAddMemory = viewModel::addMemory,
            onUpdateMemory = viewModel::updateMemory,
            onToggleMemory = viewModel::toggleMemory,
            onDeleteMemory = viewModel::deleteMemory,
            onUpsertContactRule = viewModel::upsertContactRule,
            onDeleteContactRule = viewModel::deleteContactRule
        )
        return
    }

    if (showSocialDashboard) {
        SocialDashboardScreen(
            query = socialSearchQuery,
            selectedPlatforms = selectedSocialPlatforms,
            activeTab = socialActiveTab,
            isSearching = isSocialSearching,
            videos = socialVideoResults,
            profiles = socialProfileResults,
            favorites = favoriteAccounts,
            strings = strings,
            onBack = { showSocialDashboard = false },
            onQueryChange = viewModel::updateSocialSearchQuery,
            onSelectTab = viewModel::setSocialTab,
            onTogglePlatform = viewModel::toggleSocialPlatform,
            onSelectAllPlatforms = viewModel::selectAllSocialPlatforms,
            onSearch = { overrideQuery, targetTab ->
                viewModel.searchSocialDashboard(overrideQuery, targetTab)
            },
            onPreviewUrl = viewModel::openUrlPreview,
            onSummarizeVideo = viewModel::summarizeSocialVideoInChat,
            onSaveFavoriteFromProfile = viewModel::saveFavoriteFromProfile,
            onSaveFavoriteManual = viewModel::saveFavoriteManual,
            onRemoveFavorite = viewModel::removeFavoriteAccount,
            onRequestFollowApproval = { profile -> viewModel.requestFollowApproval(profile) },
            onRequestFollowForFavorite = { fav -> viewModel.requestFollowApprovalForFavorite(fav) }
        )
        return
    }

    if (showSkillsHub) {
        SkillsHubScreen(
            language = language,
            enabledSkillsRaw = settings.enabledSkills,
            memoriesState = memoriesState,
            composioApiKey = localKeys.composioKey,
            composioAccounts = composioAccounts,
            composioSyncError = composioSyncError,
            liveKitServerUrl = localKeys.liveKitServerUrl,
            liveKitStatus = liveKitStatus,
            chatwootBaseUrl = localKeys.chatwootBaseUrl,
            chatwootAccountId = localKeys.chatwootAccountId,
            chatwootApiToken = localKeys.chatwootApiToken,
            chatwootConversations = chatwootConversations,
            chatwootError = chatwootError,
            isChatwootSyncing = isChatwootSyncing,
            omniRouteUrl = localKeys.omniRouteUrl,
            omniRouteKey = localKeys.omniRouteKey,
            omniRouteStatus = omniRouteStatus,
            omniRouteModels = omniRouteModels,
            strings = strings,
            onBack = { showSkillsHub = false },
            onToggleSkill = viewModel::toggleSkill,
            onAddMemory = viewModel::addMemory,
            onToggleMemory = viewModel::toggleMemory,
            onDeleteMemory = viewModel::deleteMemory,
            onBrowseInChat = viewModel::browseAndSummarizeUrl,
            onAutomateBrowserTask = viewModel::automateBrowserTaskInChat,
            onStagehandObserve = viewModel::stagehandObserveUrl,
            onOpenLiveBrowser = viewModel::openUrlPreview,
            onInspectGitHubRepo = viewModel::inspectGitHubRepoInChat,
            onSaveAndSyncComposioKey = viewModel::saveAndSyncComposioKey,
            onVerifyLiveKitServer = viewModel::verifyLiveKitServer,
            onLaunchLiveVoice = launchLiveVoiceWithPermissionCheck,
            onSaveAndSyncChatwoot = viewModel::saveAndSyncChatwoot,
            onDraftChatwootReply = viewModel::draftChatwootReplyInChat,
            onPostChatwootReply = viewModel::postChatwootReply,
            onAnalyzeCaspianData = viewModel::analyzeCaspianDataInChat,
            onLookupWikipedia = viewModel::lookupWikipediaInChat,
            onCheckWeather = viewModel::checkWeatherInChat,
            onCheckMarketRates = viewModel::checkMarketRatesInChat,
            onTranslateText = viewModel::translateInChat,
            onVerifyOmniRoute = viewModel::verifyAndSaveOmniRoute,
            onActivateOmniRoute = viewModel::activateOmniRouteProvider,
            onRunReplicaSkill = viewModel::runReplicaSkillInChat,
            onOpenSocialDashboard = {
                showSkillsHub = false
                showSocialDashboard = true
            }
        )
        return
    }

    renameTarget?.let { session ->
        RenameChatDialog(
            session = session,
            strings = strings,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                viewModel.renameChat(session.id, newTitle)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { session ->
        DeleteChatDialog(
            session = session,
            strings = strings,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteChat(session.id)
                deleteTarget = null
            }
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val assistantName = settings.assistantName.ifBlank { "SRS AI" }

    val activeSkillsCount = remember(settings.enabledSkills) {
        AgentSkillId.parseSet(settings.enabledSkills).size
    }
    val memoriesCount = (memoriesState as? UiState.Success)?.data?.count { it.enabled } ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp

        val sidebar: @Composable () -> Unit = {
            ChatSidebarContent(
                assistantName = assistantName,
                chatsState = chatsState,
                activeChatId = activeChatId,
                searchQuery = searchQuery,
                language = language,
                isDarkTheme = isDarkTheme,
                strings = strings,
                onSearchChange = viewModel::updateSearchQuery,
                onNewChat = {
                    viewModel.startNewChat()
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onSelectChat = { chatId ->
                    viewModel.selectChat(chatId)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onRenameChat = { session -> renameTarget = session },
                onDeleteChat = { session -> deleteTarget = session },
                onOpenSkills = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    showSkillsHub = true
                },
                onOpenSocialDashboard = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    showSocialDashboard = true
                },
                onOpenAgentDashboard = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    showAgentDashboard = true
                },
                activeSkillsCount = activeSkillsCount,
                memoriesCount = memoriesCount,
                favoritesCount = favoriteAccounts.size,
                pendingApprovalsCount = pendingApprovals.size,
                onOpenSettings = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    showSettings = true
                },
                onToggleLanguage = viewModel::quickToggleLanguage,
                onToggleTheme = { viewModel.quickToggleTheme(isDarkTheme) }
            )
        }

        val mainPane: @Composable () -> Unit = {
            ChatMainPane(
                assistantName = assistantName,
                provider = AiProvider.fromRaw(settings.provider),
                modelName = settings.modelName.ifBlank { AiProvider.fromRaw(settings.provider).defaultModel },
                messagesState = messagesState,
                composerText = composerText,
                attachedImage = attachedImage,
                attachedDocument = attachedDocument,
                isGenerating = isGenerating,
                streamingReply = streamingReply,
                skillStatusText = skillStatusText,
                isListening = isListening,
                speakingMessageId = speakingMessageId,
                lastError = lastError,
                activeSkillsCount = activeSkillsCount,
                memoriesCount = memoriesCount,
                showDrawerMenuButton = !isExpandedWidth,
                strings = strings,
                snackbarHostState = snackbarHostState,
                onOpenDrawer = { scope.launch { drawerState.open() } },
                onNewChat = viewModel::startNewChat,
                onOpenSkills = { showSkillsHub = true },
                onOpenSocialDashboard = { showSocialDashboard = true },
                onOpenAgentDashboard = { showAgentDashboard = true },
                onOpenSettings = { showSettings = true },
                onComposerChange = viewModel::updateComposerText,
                onSendMessage = viewModel::sendMessage,
                onStopGeneration = viewModel::stopGeneration,
                onQuickPrompt = viewModel::applyQuickPrompt,
                onAttachImage = viewModel::attachImage,
                onClearImage = viewModel::clearAttachedImage,
                onAttachDocument = viewModel::attachDocument,
                onClearDocument = viewModel::clearAttachedDocument,
                onPreviewHtml = { html -> viewModel.openHtmlPreview(html) },
                onPreviewUrl = viewModel::openUrlPreview,
                onToggleVoice = viewModel::toggleVoiceInput,
                onLaunchLiveVoice = launchLiveVoiceWithPermissionCheck,
                onRegenerate = viewModel::regenerateResponse,
                onToggleSpeak = viewModel::toggleSpeakMessage,
                onExportChat = { viewModel.buildExportMarkdown() },
                onDismissError = viewModel::dismissError,
                onShowMessage = viewModel::showToast
            )
        }

        if (isExpandedWidth) {
            PermanentNavigationDrawer(
                drawerContent = sidebar,
                content = mainPane
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = sidebar,
                content = mainPane
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatMainPane(
    assistantName: String,
    provider: AiProvider,
    modelName: String,
    messagesState: UiState<List<ChatMessage>>,
    composerText: String,
    attachedImage: ProcessedImage?,
    attachedDocument: AttachedDocument?,
    isGenerating: Boolean,
    streamingReply: String?,
    skillStatusText: String?,
    isListening: Boolean,
    speakingMessageId: String?,
    lastError: String?,
    activeSkillsCount: Int,
    memoriesCount: Int,
    showDrawerMenuButton: Boolean,
    strings: AppStrings,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenSocialDashboard: () -> Unit,
    onOpenAgentDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onComposerChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onStopGeneration: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onAttachImage: (android.content.Context, android.net.Uri) -> Unit,
    onClearImage: () -> Unit,
    onAttachDocument: (android.content.Context, android.net.Uri) -> Unit,
    onClearDocument: () -> Unit,
    onPreviewHtml: (String) -> Unit,
    onPreviewUrl: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onLaunchLiveVoice: () -> Unit,
    onRegenerate: (ChatMessage) -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onExportChat: () -> String?,
    onDismissError: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImage(context, uri)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAttachDocument(context, uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleVoice()
        } else {
            onShowMessage(strings.micPermissionDenied)
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    val streamScrollBucket = streamingReply?.length?.div(60)
    LaunchedEffect(messages.size, streamScrollBucket, streamingReply != null) {
        val total = messages.size + (if (streamingReply != null) 1 else 0)
        if (total > 0) {
            if (streamingReply != null) {
                listState.scrollToItem(total - 1)
            } else {
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                navigationIcon = {
                    if (showDrawerMenuButton) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_sidebar_button")
                        ) {
                            Icon(Icons.Outlined.Menu, contentDescription = strings.chatHistory)
                        }
                    }
                },
                title = {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = assistantName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${provider.displayName} • $modelName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenAgentDashboard,
                        modifier = Modifier.testTag("topbar_agent_dashboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneInTalk,
                            contentDescription = strings.autoAgentDashboardTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenSocialDashboard,
                        modifier = Modifier.testTag("topbar_social_dashboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ManageSearch,
                            contentDescription = strings.socialDashboardTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenSkills,
                        modifier = Modifier.testTag("topbar_skills_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = strings.skillsAndMemoryTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("topbar_new_chat_button")
                    ) {
                        Icon(Icons.Outlined.EditNote, contentDescription = strings.newChat)
                    }
                    IconButton(
                        onClick = {
                            val exported = onExportChat()
                            if (exported == null) {
                                onShowMessage(strings.emptyChatExportError)
                            } else {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "$assistantName Chat Export")
                                    putExtra(Intent.EXTRA_TEXT, exported)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, strings.exportChat)
                                )
                            }
                        },
                        modifier = Modifier.testTag("topbar_export_button")
                    ) {
                        Icon(Icons.Outlined.IosShare, contentDescription = strings.exportChat)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("topbar_settings_button")
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = strings.settings)
                    }
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(visible = lastError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = lastError.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissError,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.cancel,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = skillStatusText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = skillStatusText.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                ChatComposerBar(
                    composerText = composerText,
                    attachedImage = attachedImage,
                    attachedDocument = attachedDocument,
                    isGenerating = isGenerating,
                    isListening = isListening,
                    activeSkillsCount = activeSkillsCount,
                    memoriesCount = memoriesCount,
                    strings = strings,
                    onComposerChange = onComposerChange,
                    onSend = onSendMessage,
                    onStop = onStopGeneration,
                    onPickImage = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearImage = onClearImage,
                    onPickDocument = {
                        documentPickerLauncher.launch(
                            arrayOf("text/*", "application/json", "application/xml", "*/*")
                        )
                    },
                    onClearDocument = onClearDocument,
                    onOpenSkills = onOpenSkills,
                    onLaunchLiveVoice = onLaunchLiveVoice,
                    onMicClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            onToggleVoice()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AiThinkingIndicator(label = strings.thinkingLabel)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    if (messages.isEmpty() && streamingReply == null) {
                        WelcomeEmptyState(
                            assistantName = assistantName,
                            strings = strings,
                            onQuickPrompt = onQuickPrompt,
                            onOpenSocialDashboard = onOpenSocialDashboard,
                            onOpenAgentDashboard = onOpenAgentDashboard,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 820.dp)
                                .align(Alignment.Center)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatBubbleItem(
                                    message = msg,
                                    assistantName = assistantName,
                                    isSpeaking = speakingMessageId == msg.id,
                                    strings = strings,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(msg.content))
                                        onShowMessage(strings.copiedToast)
                                    },
                                    onRegenerate = { onRegenerate(msg) },
                                    onToggleSpeak = { onToggleSpeak(msg.id, msg.content) },
                                    onPreviewHtml = onPreviewHtml,
                                    onExecuteComposioAction = { action ->
                                        ComposioSkill.executeAction(
                                            context = context,
                                            action = action,
                                            onOpenUrl = onPreviewUrl,
                                            onError = onShowMessage
                                        )
                                    }
                                )
                            }

                            if (streamingReply != null) {
                                item(key = "streaming_bubble") {
                                    if (streamingReply.isEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            AssistantMiniAvatar()
                                            Spacer(modifier = Modifier.width(10.dp))
                                            AiThinkingIndicator(label = strings.thinkingLabel)
                                        }
                                    } else {
                                        StreamingAssistantBubble(
                                            assistantName = assistantName,
                                            content = streamingReply,
                                            strings = strings,
                                            onPreviewHtml = onPreviewHtml
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeEmptyState(
    assistantName: String,
    strings: AppStrings,
    onQuickPrompt: (String) -> Unit,
    onOpenSocialDashboard: () -> Unit,
    onOpenAgentDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            border = BorderStroke(
                2.dp,
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                )
            ),
            shadowElevation = 10.dp,
            modifier = Modifier.size(88.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_srs_avatar),
                contentDescription = assistantName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "${strings.welcomeTitlePrefix} $assistantName",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = strings.welcomeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 460.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenSocialDashboard)
                .testTag("welcome_social_dashboard_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ManageSearch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.socialDashboardTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.socialDashboardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenAgentDashboard)
                .testTag("welcome_agent_dashboard_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhoneInTalk,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.autoAgentDashboardTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.autoAgentDashboardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            strings.quickPrompts.chunked(2).forEach { rowPrompts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPrompts.forEach { qp ->
                        QuickPromptCard(
                            quickPrompt = qp,
                            onClick = { onQuickPrompt(qp.prompt) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPromptCard(
    quickPrompt: QuickPrompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = quickPrompt.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = quickPrompt.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    assistantName: String,
    isSpeaking: Boolean,
    strings: AppStrings,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onToggleSpeak: () -> Unit,
    onPreviewHtml: (String) -> Unit,
    onExecuteComposioAction: (ComposioAction) -> Unit
) {
    val isUser = MessageRole.fromRaw(message.role) == MessageRole.USER
    val imageBitmap = remember(message.imageThumbBase64) {
        ImageProcessor.decodeBase64ToBitmap(message.imageThumbBase64)
    }
    val composioActions = remember(message.content, isUser) {
        if (isUser) emptyList() else ComposioSkill.parseActions(message.content)
    }
    val renderedText = remember(message.content, isUser) {
        if (isUser) message.content else ComposioSkill.stripActionTags(message.content)
    }

    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 6.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.widthIn(max = 340.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap.asImageBitmap(),
                            contentDescription = "Uploaded image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .padding(bottom = 8.dp)
                        )
                    }
                    Text(
                        text = renderedText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            AssistantMiniAvatar()
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = assistantName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = message.modelName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(
                        topStart = 6.dp,
                        topEnd = 20.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    ),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MarkdownMessageView(
                        content = renderedText,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        copyLabel = strings.copyCode,
                        copiedLabel = strings.codeCopied,
                        previewLabel = strings.previewHtmlCode,
                        onPreviewHtml = onPreviewHtml,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                if (composioActions.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        composioActions.forEach { action ->
                            ComposioActionCard(
                                action = action,
                                strings = strings,
                                onClick = { onExecuteComposioAction(action) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_response_${message.id}")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.copyResponse, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onToggleSpeak,
                        modifier = Modifier.testTag("speak_response_${message.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSpeaking) strings.stopSpeaking else strings.speakResponse,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = onRegenerate,
                        modifier = Modifier.testTag("regenerate_response_${message.id}")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.regenerate, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposioActionCard(
    action: ComposioAction,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val (icon, title, subtitle) = when (action) {
        is ComposioAction.Email -> Triple(
            Icons.Outlined.Email,
            strings.composioActionEmail,
            action.subject.ifBlank { action.to }
        )
        is ComposioAction.Calendar -> Triple(
            Icons.Outlined.Event,
            strings.composioActionCalendar,
            action.title
        )
        is ComposioAction.Share -> Triple(
            Icons.Outlined.Share,
            strings.composioActionShare,
            action.title
        )
        is ComposioAction.OpenUrl -> Triple(
            Icons.AutoMirrored.Outlined.OpenInNew,
            strings.composioActionOpenUrl,
            action.label
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("composio_action_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantBubble(
    assistantName: String,
    content: String,
    strings: AppStrings,
    onPreviewHtml: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        AssistantMiniAvatar()
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = assistantName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                MarkdownMessageView(
                    content = content,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    copyLabel = strings.copyCode,
                    copiedLabel = strings.codeCopied,
                    previewLabel = strings.previewHtmlCode,
                    onPreviewHtml = onPreviewHtml,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun AssistantMiniAvatar() {
    Image(
        painter = painterResource(id = R.drawable.img_srs_avatar),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
    )
}

@Composable
private fun ChatComposerBar(
    composerText: String,
    attachedImage: ProcessedImage?,
    attachedDocument: AttachedDocument?,
    isGenerating: Boolean,
    isListening: Boolean,
    activeSkillsCount: Int,
    memoriesCount: Int,
    strings: AppStrings,
    onComposerChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onPickDocument: () -> Unit,
    onClearDocument: () -> Unit,
    onOpenSkills: () -> Unit,
    onLaunchLiveVoice: () -> Unit,
    onMicClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 4.dp)
            ) {
                AssistChip(
                    onClick = onPickDocument,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (attachedDocument != null) attachedDocument.fileName else strings.attachDocDesc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("attach_doc_button")
                )

                if (attachedDocument != null) {
                    IconButton(
                        onClick = onClearDocument,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("clear_doc_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.removeDocDesc,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                AssistChip(
                    onClick = onLaunchLiveVoice,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = strings.liveVoiceChipLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("composer_live_voice_button")
                )

                AssistChip(
                    onClick = onOpenSkills,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "${strings.skillsAndMemoryTitle} ($activeSkillsCount•$memoriesCount)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("composer_skills_button")
                )
            }

            AnimatedVisibility(visible = attachedImage != null) {
                attachedImage?.let { img ->
                    Box(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .size(76.dp)
                    ) {
                        Image(
                            bitmap = img.inferenceBitmap.asImageBitmap(),
                            contentDescription = "Selected attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.7f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(24.dp)
                                .clickable(onClick = onClearImage)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.removeImageDesc,
                                tint = Color.White,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onPickImage,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("upload_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = strings.uploadImageDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("microphone_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Outlined.StopCircle else Icons.Outlined.Mic,
                        contentDescription = strings.voiceInputDesc,
                        tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedTextField(
                    value = composerText,
                    onValueChange = onComposerChange,
                    placeholder = {
                        Text(
                            text = if (isListening) strings.listeningHint else strings.messageHint,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("message_input_field")
                )

                Surface(
                    shape = CircleShape,
                    color = if (isGenerating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (isGenerating) onStop() else onSend()
                        }
                        .testTag("send_message_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isGenerating) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.Send,
                            contentDescription = if (isGenerating) strings.stopGenerationDesc else strings.sendMessageDesc,
                            tint = if (isGenerating) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
