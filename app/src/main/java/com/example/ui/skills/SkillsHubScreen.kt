package com.example.ui.skills

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentMemory
import com.example.data.model.AgentSkillId
import com.example.data.model.AppLanguage
import com.example.data.model.MemoryCategory
import com.example.data.model.UiState
import com.example.skills.ChatwootConversation
import com.example.skills.ComposioConnectedAccount
import com.example.skills.ReplicaSubSkill
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkillsHubScreen(
    language: AppLanguage,
    enabledSkillsRaw: List<String>,
    memoriesState: UiState<List<AgentMemory>>,
    composioApiKey: String,
    composioAccounts: List<ComposioConnectedAccount>,
    composioSyncError: String?,
    liveKitServerUrl: String,
    liveKitStatus: String?,
    chatwootBaseUrl: String,
    chatwootAccountId: String,
    chatwootApiToken: String,
    chatwootConversations: List<ChatwootConversation>,
    chatwootError: String?,
    isChatwootSyncing: Boolean,
    omniRouteUrl: String,
    omniRouteKey: String,
    omniRouteStatus: String?,
    omniRouteModels: List<String>,
    strings: AppStrings,
    onBack: () -> Unit,
    onToggleSkill: (AgentSkillId, Boolean) -> Unit,
    onAddMemory: (title: String, content: String, category: MemoryCategory) -> Unit,
    onToggleMemory: (AgentMemory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onBrowseInChat: (String) -> Unit,
    onAutomateBrowserTask: (url: String, goal: String) -> Unit,
    onStagehandObserve: (String) -> Unit,
    onOpenLiveBrowser: (String) -> Unit,
    onInspectGitHubRepo: (String) -> Unit,
    onSaveAndSyncComposioKey: (String) -> Unit,
    onVerifyLiveKitServer: (String) -> Unit,
    onLaunchLiveVoice: () -> Unit,
    onSaveAndSyncChatwoot: (baseUrl: String, accountId: String, token: String) -> Unit,
    onDraftChatwootReply: (ChatwootConversation) -> Unit,
    onPostChatwootReply: (Long, String) -> Unit,
    onAnalyzeCaspianData: (String) -> Boolean,
    onLookupWikipedia: (String) -> Unit,
    onCheckWeather: (String) -> Unit,
    onCheckMarketRates: (String) -> Unit,
    onTranslateText: (text: String, targetLang: String, tone: String) -> Unit,
    onVerifyOmniRoute: (url: String, key: String) -> Unit,
    onActivateOmniRoute: (url: String, key: String, model: String) -> Unit,
    onRunReplicaSkill: (ReplicaSubSkill, String) -> Unit,
    onOpenSocialDashboard: () -> Unit
) {
    BackHandler(onBack = onBack)

    val enabledSkills = remember(enabledSkillsRaw) { AgentSkillId.parseSet(enabledSkillsRaw) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var browserUrlInput by remember { mutableStateOf("https://en.wikipedia.org/wiki/Artificial_intelligence") }
    var browserTaskInput by remember { mutableStateOf("") }
    var githubRepoInput by remember { mutableStateOf("ComposioHQ/composio") }
    var localComposioKey by remember(composioApiKey) { mutableStateOf(composioApiKey) }
    var localLiveKitUrl by remember(liveKitServerUrl) { mutableStateOf(liveKitServerUrl) }
    var localChatwootUrl by remember(chatwootBaseUrl) { mutableStateOf(chatwootBaseUrl.ifBlank { "https://app.chatwoot.com" }) }
    var localChatwootAccountId by remember(chatwootAccountId) { mutableStateOf(chatwootAccountId) }
    var localChatwootToken by remember(chatwootApiToken) { mutableStateOf(chatwootApiToken) }
    var replyTargetConversation by remember { mutableStateOf<ChatwootConversation?>(null) }
    var chatwootReplyDraft by remember { mutableStateOf("") }
    var caspianDataInput by remember {
        mutableStateOf("product,units,revenue\nLaptop,4,4800\nHeadphones,12,960\nKeyboard,8,640")
    }

    if (showAddMemoryDialog) {
        AddMemoryDialog(
            strings = strings,
            onDismiss = { showAddMemoryDialog = false },
            onConfirm = { title, content, cat ->
                onAddMemory(title, content, cat)
                showAddMemoryDialog = false
            }
        )
    }

    replyTargetConversation?.let { conv ->
        AlertDialog(
            onDismissRequest = { replyTargetConversation = null },
            title = { Text("${strings.chatwootSendReplyBtn} • #${conv.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${conv.contactName}: ${conv.lastMessage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = chatwootReplyDraft,
                        onValueChange = { chatwootReplyDraft = it },
                        label = { Text(strings.chatwootSendReplyBtn) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (chatwootReplyDraft.isNotBlank()) {
                            onPostChatwootReply(conv.id, chatwootReplyDraft)
                            chatwootReplyDraft = ""
                            replyTargetConversation = null
                        }
                    }
                ) {
                    Text(strings.chatwootSendReplyBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { replyTargetConversation = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("skills_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.skillsAndMemoryTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.skillsSectionTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.skillsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(AgentSkillId.entries, key = { it.name }) { skill ->
                    val isEnabled = skill in enabledSkills
                    SkillToggleCard(
                        skill = skill,
                        isEnabled = isEnabled,
                        strings = strings,
                        onToggle = { onToggleSkill(skill, it) }
                    )
                }

                // Universal Social Media Dashboard Launcher Card
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ManageSearch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.socialDashboardTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = strings.socialDashboardSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenSocialDashboard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("skills_open_social_dashboard_button")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ManageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.socialDashboardTitle)
                            }
                        }
                    }
                }

                // browser-use + Stagehand Web Runner Card
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${strings.browserRunnerTitle} & Stagehand",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            OutlinedTextField(
                                value = browserUrlInput,
                                onValueChange = { browserUrlInput = it },
                                placeholder = { Text(strings.browserUrlHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("browser_use_url_input")
                            )

                            OutlinedTextField(
                                value = browserTaskInput,
                                onValueChange = { browserTaskInput = it },
                                placeholder = { Text(strings.browserTaskHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("browser_use_task_input")
                            )

                            Button(
                                onClick = {
                                    if (browserUrlInput.isNotBlank()) {
                                        onAutomateBrowserTask(browserUrlInput, browserTaskInput)
                                        onBack()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("browser_automate_button")
                            ) {
                                Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.browserAutomateBtn)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (browserUrlInput.isNotBlank()) {
                                            onBrowseInChat(browserUrlInput)
                                            onBack()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("browse_in_chat_button")
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.browseInChat, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                Button(
                                    onClick = {
                                        if (browserUrlInput.isNotBlank()) {
                                            onStagehandObserve(browserUrlInput)
                                            onBack()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("stagehand_observe_button")
                                ) {
                                    Icon(Icons.Outlined.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.stagehandObserveBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (browserUrlInput.isNotBlank()) {
                                        onOpenLiveBrowser(browserUrlInput)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_live_browser_button")
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.openLiveBrowser, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Composio Toolkits & Connectors Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Hub,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.composioSectionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("GitHub API", "Gmail / Email", "Calendar", "System Share").forEach { tool ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    ) {
                                        Text(
                                            text = "✓ $tool",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = githubRepoInput,
                                    onValueChange = { githubRepoInput = it },
                                    label = { Text("GitHub owner/repo") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("composio_github_input")
                                )
                                Button(
                                    onClick = {
                                        if (githubRepoInput.isNotBlank()) {
                                            onInspectGitHubRepo(githubRepoInput)
                                            onBack()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("composio_github_inspect_button")
                                ) {
                                    Text("Inspect")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = localComposioKey,
                                    onValueChange = { localComposioKey = it },
                                    label = { Text(strings.composioApiKeyLabel) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("composio_api_key_input")
                                )
                                OutlinedButton(
                                    onClick = { onSaveAndSyncComposioKey(localComposioKey) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("composio_sync_button")
                                ) {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.composioSyncBtn, maxLines = 1)
                                }
                            }

                            if (!composioSyncError.isNullOrBlank()) {
                                Text(
                                    text = composioSyncError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            if (composioAccounts.isNotEmpty()) {
                                Text(
                                    text = composioAccounts.joinToString(" • ") { "${it.appName} (${it.status})" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // LiveKit Agents Realtime Voice Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.liveVoiceTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = localLiveKitUrl,
                                    onValueChange = { localLiveKitUrl = it },
                                    label = { Text(strings.liveKitServerUrlLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("livekit_server_input")
                                )
                                OutlinedButton(
                                    onClick = { onVerifyLiveKitServer(localLiveKitUrl) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("livekit_verify_button")
                                ) {
                                    Text(strings.liveKitVerifyBtn, maxLines = 1)
                                }
                            }

                            if (!liveKitStatus.isNullOrBlank()) {
                                Text(
                                    text = liveKitStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Button(
                                onClick = {
                                    onBack()
                                    onLaunchLiveVoice()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("livekit_launch_button")
                            ) {
                                Icon(Icons.Outlined.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.liveKitLaunchBtn)
                            }
                        }
                    }
                }

                // Chatwoot Support Desk Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.SupportAgent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.chatwootSectionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            OutlinedTextField(
                                value = localChatwootUrl,
                                onValueChange = { localChatwootUrl = it },
                                label = { Text(strings.chatwootUrlLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chatwoot_url_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = localChatwootAccountId,
                                    onValueChange = { localChatwootAccountId = it },
                                    label = { Text(strings.chatwootAccountIdLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .testTag("chatwoot_account_input")
                                )
                                OutlinedTextField(
                                    value = localChatwootToken,
                                    onValueChange = { localChatwootToken = it },
                                    label = { Text(strings.chatwootTokenLabel) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .testTag("chatwoot_token_input")
                                )
                            }

                            Button(
                                onClick = {
                                    onSaveAndSyncChatwoot(localChatwootUrl, localChatwootAccountId, localChatwootToken)
                                },
                                enabled = !isChatwootSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("chatwoot_sync_button")
                            ) {
                                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isChatwootSyncing) "..." else strings.chatwootSyncBtn)
                            }

                            if (!chatwootError.isNullOrBlank()) {
                                Text(
                                    text = chatwootError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            chatwootConversations.take(6).forEach { conv ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "#${conv.id} • ${conv.contactName} (${conv.inboxName})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (conv.lastMessage.isNotBlank()) {
                                            Text(
                                                text = conv.lastMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    onDraftChatwootReply(conv)
                                                    onBack()
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(strings.chatwootDraftReplyBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Button(
                                                onClick = {
                                                    chatwootReplyDraft = ""
                                                    replyTargetConversation = conv
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(strings.chatwootSendReplyBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Caspian Structured Data Analytics Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Analytics,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.caspianSectionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            OutlinedTextField(
                                value = caspianDataInput,
                                onValueChange = { caspianDataInput = it },
                                placeholder = { Text(strings.caspianPasteHint) },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("caspian_data_input")
                            )

                            Button(
                                onClick = {
                                    if (onAnalyzeCaspianData(caspianDataInput)) {
                                        onBack()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("caspian_analyze_button")
                            ) {
                                Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.caspianAnalyzeInChatBtn)
                            }
                        }
                    }
                }

                // OmniRoute Free LLM Gateway Card
                item {
                    OmniRouteSkillCard(
                        initialUrl = omniRouteUrl,
                        initialKey = omniRouteKey,
                        statusText = omniRouteStatus,
                        discoveredModels = omniRouteModels,
                        strings = strings,
                        onVerify = onVerifyOmniRoute,
                        onActivate = onActivateOmniRoute
                    )
                }

                // Replica Skill (11 Claude Skills Suite) Card
                item {
                    ReplicaSkillSuiteCard(
                        language = language,
                        strings = strings,
                        onRunSkill = { subSkill, target ->
                            onRunReplicaSkill(subSkill, target)
                            onBack()
                        }
                    )
                }

                // Wikipedia Live Knowledge Card
                item {
                    WikipediaSkillCard(
                        strings = strings,
                        onLookup = { query ->
                            onLookupWikipedia(query)
                            onBack()
                        }
                    )
                }

                // Live Weather & Forecast Card
                item {
                    WeatherSkillCard(
                        strings = strings,
                        onCheckWeather = { city ->
                            onCheckWeather(city)
                            onBack()
                        }
                    )
                }

                // Live Currency & Crypto Rates Card
                item {
                    FinanceRatesSkillCard(
                        strings = strings,
                        onCheckRates = { query ->
                            onCheckMarketRates(query)
                            onBack()
                        }
                    )
                }

                // Pro Translator & Grammar Coach Card
                item {
                    TranslatorSkillCard(
                        strings = strings,
                        onTranslate = { txt, targetLang, tone ->
                            onTranslateText(txt, targetLang, tone)
                            onBack()
                        }
                    )
                }

                // agentmemory Persistent Vault Header
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.memoryVaultTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { showAddMemoryDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_memory_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addMemory, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                when (memoriesState) {
                    is UiState.Loading -> {
                        item {
                            Text(
                                text = "...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = memoriesState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    is UiState.Success -> {
                        val memories = memoriesState.data
                        if (memories.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.memoryVaultEmpty,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(memories, key = { it.id }) { mem ->
                                MemoryVaultCard(
                                    memory = mem,
                                    strings = strings,
                                    onToggle = { onToggleMemory(mem) },
                                    onDelete = { onDeleteMemory(mem.id) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SkillToggleCard(
    skill: AgentSkillId,
    isEnabled: Boolean,
    strings: AppStrings,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isEnabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!isEnabled) }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = skillIcon(skill),
                contentDescription = null,
                tint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.skillName(skill),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.skillDesc(skill),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("skill_toggle_${skill.name}")
            )
        }
    }
}

@Composable
private fun MemoryVaultCard(
    memory: AgentMemory,
    strings: AppStrings,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val category = MemoryCategory.fromRaw(memory.category)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_card_${memory.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = strings.memoryCategoryName(category),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = memory.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = memory.enabled,
                    onCheckedChange = { onToggle() }
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = memory.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMemoryDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (title: String, content: String, category: MemoryCategory) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MemoryCategory.FACT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addMemory) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.memoryTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(strings.memoryContentLabel) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.memoryCategoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(strings.memoryCategoryName(cat)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        onConfirm(
                            title.ifBlank { content.trim().take(40) },
                            content.trim(),
                            selectedCategory
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

private fun skillIcon(skill: AgentSkillId): ImageVector = when (skill) {
    AgentSkillId.AGENT_MEMORY -> Icons.Outlined.Memory
    AgentSkillId.BROWSER_USE -> Icons.Outlined.Public
    AgentSkillId.STAGEHAND -> Icons.Outlined.TravelExplore
    AgentSkillId.COMPOSIO -> Icons.Outlined.Hub
    AgentSkillId.LIVEKIT_VOICE -> Icons.Outlined.GraphicEq
    AgentSkillId.CHATWOOT_DESK -> Icons.Outlined.SupportAgent
    AgentSkillId.CASPIAN_DATA -> Icons.Outlined.Analytics
    AgentSkillId.OMNIROUTE_GATEWAY -> Icons.Outlined.Router
    AgentSkillId.REPLICA_SUITE -> Icons.Outlined.AutoFixHigh
    AgentSkillId.WIKI_KNOWLEDGE -> Icons.AutoMirrored.Outlined.MenuBook
    AgentSkillId.WEATHER_RADAR -> Icons.Outlined.WbSunny
    AgentSkillId.FINANCE_FX -> Icons.Outlined.CurrencyExchange
    AgentSkillId.TRANSLATOR_PRO -> Icons.Outlined.Translate
    AgentSkillId.CODE_SANDBOX -> Icons.Outlined.Code
    AgentSkillId.DOC_READER -> Icons.Outlined.Description
    AgentSkillId.DEEP_RESEARCH -> Icons.Outlined.Psychology
    AgentSkillId.SOCIAL_HUB -> Icons.AutoMirrored.Outlined.ManageSearch
}
