package com.example.ui.dashboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.agent.AiMessagingNotificationListener
import com.example.agent.ConnectionTestReport
import com.example.data.model.AgentAutomationConfig
import com.example.data.model.AgentMemory
import com.example.data.model.ContactMemoryRule
import com.example.data.model.ConversationRecord
import com.example.data.model.LocalProviderKeys
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessagingPlatform
import com.example.data.model.PendingApproval
import com.example.data.model.VoiceCallHistory
import com.example.ui.strings.AppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AgentDashboardScreen(
    config: AgentAutomationConfig,
    keys: LocalProviderKeys,
    conversations: List<ConversationRecord>,
    pendingApprovals: List<PendingApproval>,
    callHistory: List<VoiceCallHistory>,
    memories: List<AgentMemory>,
    memorySearchQuery: String,
    contactRules: List<ContactMemoryRule>,
    connectionReport: ConnectionTestReport?,
    isTestingConnections: Boolean,
    isEvaluatingTestMessage: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveAgentConfig: (AgentAutomationConfig) -> Unit,
    onSaveApiConfig: (
        geminiDirectKey: String,
        groqKey: String,
        backendBaseUrl: String,
        backendAuthToken: String,
        liveKitServerUrl: String,
        telegramBotToken: String,
        discordBotToken: String,
        discordChannelId: String
    ) -> Unit,
    onTestConnections: () -> Unit,
    onEvaluateIncomingMessage: (MessagingPlatform, String, String) -> Unit,
    onApproveAndSend: (PendingApproval, String) -> Unit,
    onDismissApproval: (PendingApproval) -> Unit,
    onStartVoiceCallForApproval: (PendingApproval) -> Unit,
    onMemorySearchChange: (String) -> Unit,
    onAddMemory: (String, String, MemoryCategory) -> Unit,
    onUpdateMemory: (String, String, String, MemoryCategory) -> Unit,
    onToggleMemory: (AgentMemory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onUpsertContactRule: (ContactMemoryRule) -> Unit,
    onDeleteContactRule: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var notifListenerEnabled by remember {
        mutableStateOf(AiMessagingNotificationListener.isNotificationAccessEnabled(context))
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
    }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotificationPermission = granted
    }

    // Add/Edit memory dialog state
    var showMemoryDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<AgentMemory?>(null) }
    var showContactRuleDialog by remember { mutableStateOf(false) }

    if (showMemoryDialog) {
        MemoryEditorDialog(
            initial = editingMemory,
            strings = strings,
            onDismiss = { showMemoryDialog = false },
            onConfirm = { title, content, category ->
                val existing = editingMemory
                if (existing == null) {
                    onAddMemory(title, content, category)
                } else {
                    onUpdateMemory(existing.id, title, content, category)
                }
                showMemoryDialog = false
            }
        )
    }

    if (showContactRuleDialog) {
        ContactRuleDialog(
            strings = strings,
            onDismiss = { showContactRuleDialog = false },
            onConfirm = { rule ->
                onUpsertContactRule(rule)
                showContactRuleDialog = false
            }
        )
    }

    val tabs = listOf(
        strings.agentTabControl,
        "${strings.agentTabApprovals} (${pendingApprovals.size})",
        strings.agentTabMemoryCalls,
        strings.agentTabApiConfig
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.autoAgentDashboardTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.autoAgentDashboardSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("agent_dashboard_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("agent_dashboard_settings_button")
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = strings.settings)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("agent_dashboard_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> ControlCenterTab(
                    config = config,
                    notifListenerEnabled = notifListenerEnabled,
                    hasMicPermission = hasMicPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    isEvaluating = isEvaluatingTestMessage,
                    strings = strings,
                    onSaveAgentConfig = onSaveAgentConfig,
                    onRefreshNotificationAccess = {
                        notifListenerEnabled = AiMessagingNotificationListener.isNotificationAccessEnabled(context)
                    },
                    onOpenNotificationListenerSettings = {
                        AiMessagingNotificationListener.openNotificationAccessSettings(context)
                    },
                    onRequestMic = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onRequestPostNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenAppSettings = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    },
                    onEvaluateIncomingMessage = onEvaluateIncomingMessage
                )

                1 -> ApprovalsAndConversationsTab(
                    pendingApprovals = pendingApprovals,
                    conversations = conversations,
                    strings = strings,
                    onApproveAndSend = onApproveAndSend,
                    onDismissApproval = onDismissApproval,
                    onStartVoiceCall = onStartVoiceCallForApproval
                )

                2 -> CallsAndMemoryTab(
                    callHistory = callHistory,
                    memories = memories,
                    memorySearchQuery = memorySearchQuery,
                    contactRules = contactRules,
                    strings = strings,
                    onMemorySearchChange = onMemorySearchChange,
                    onAddMemoryClick = {
                        editingMemory = null
                        showMemoryDialog = true
                    },
                    onEditMemoryClick = { mem ->
                        editingMemory = mem
                        showMemoryDialog = true
                    },
                    onToggleMemory = onToggleMemory,
                    onDeleteMemory = onDeleteMemory,
                    onAddContactRuleClick = { showContactRuleDialog = true },
                    onToggleContactMemory = { rule ->
                        onUpsertContactRule(rule.copy(allowMemory = !rule.allowMemory))
                    },
                    onToggleContactAutoSend = { rule ->
                        onUpsertContactRule(rule.copy(allowAutoSend = !rule.allowAutoSend))
                    },
                    onDeleteContactRule = onDeleteContactRule
                )

                3 -> ApiConfigurationTab(
                    config = config,
                    keys = keys,
                    connectionReport = connectionReport,
                    isTesting = isTestingConnections,
                    strings = strings,
                    onSaveAgentConfig = onSaveAgentConfig,
                    onSaveApiConfig = onSaveApiConfig,
                    onTestConnections = onTestConnections
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlCenterTab(
    config: AgentAutomationConfig,
    notifListenerEnabled: Boolean,
    hasMicPermission: Boolean,
    hasNotificationPermission: Boolean,
    isEvaluating: Boolean,
    strings: AppStrings,
    onSaveAgentConfig: (AgentAutomationConfig) -> Unit,
    onRefreshNotificationAccess: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestMic: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onEvaluateIncomingMessage: (MessagingPlatform, String, String) -> Unit
) {
    var testPlatform by remember { mutableStateOf(MessagingPlatform.WHATSAPP) }
    var testSender by remember { mutableStateOf("Arif") }
    var testMessage by remember { mutableStateOf("Kal ki amader meeting 4 tay? Tumi asba?") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master Controls Card
        item {
            DashboardCard(title = strings.agentMasterToggle) {
                SwitchRow(
                    label = strings.agentMasterToggle,
                    checked = config.agentEnabled,
                    testTag = "dashboard_master_agent_switch",
                    onCheckedChange = { onSaveAgentConfig(config.copy(agentEnabled = it)) }
                )
                SwitchRow(
                    label = strings.autoReplyToggle,
                    checked = config.autoReplyEnabled,
                    testTag = "dashboard_auto_reply_switch",
                    onCheckedChange = { onSaveAgentConfig(config.copy(autoReplyEnabled = it)) }
                )
                SwitchRow(
                    label = strings.voiceCallToggle,
                    checked = config.voiceCallEnabled,
                    testTag = "dashboard_voice_call_switch",
                    onCheckedChange = { onSaveAgentConfig(config.copy(voiceCallEnabled = it)) }
                )
            }
        }

        // Permissions Card
        item {
            DashboardCard(title = strings.permissionChecklistTitle) {
                PermissionRow(
                    title = "Notification Listener (Authorized Chats Only)",
                    granted = notifListenerEnabled,
                    actionLabel = if (notifListenerEnabled) "Refresh" else "Enable Access",
                    onAction = {
                        onOpenNotificationListenerSettings()
                        onRefreshNotificationAccess()
                    }
                )
                PermissionRow(
                    title = "Microphone (In-App Internet Voice Call)",
                    granted = hasMicPermission,
                    actionLabel = "Grant Mic",
                    onAction = onRequestMic
                )
                PermissionRow(
                    title = "Incoming Call Alert (CallStyle / FullScreen)",
                    granted = hasNotificationPermission,
                    actionLabel = "Grant Alert",
                    onAction = onRequestPostNotifications
                )
                TextButton(onClick = onOpenAppSettings) {
                    Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Android App Permissions / Full-Screen Intent")
                }
            }
        }

        // Connected Platforms Card
        item {
            DashboardCard(title = strings.connectedPlatformsTitle) {
                MessagingPlatform.entries.forEach { platform ->
                    val enabled = platform.name in config.authorizedPlatforms
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                val next = config.authorizedPlatforms.toMutableSet()
                                if (checked) next.add(platform.name) else next.remove(platform.name)
                                onSaveAgentConfig(config.copy(authorizedPlatforms = next.toList()))
                            },
                            modifier = Modifier.testTag("platform_checkbox_${platform.name}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(platform.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (platform.supportsOfficialApi) {
                                    "Official API + Authorized Notification Reply"
                                } else {
                                    "User-Authorized NotificationListenerService (No bypass)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Live Evaluator & Voice Call Trigger Card
        item {
            DashboardCard(title = strings.pipelineTestTitle) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MessagingPlatform.entries.forEach { p ->
                        FilterChip(
                            selected = testPlatform == p,
                            onClick = { testPlatform = p },
                            label = { Text(p.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = testSender,
                    onValueChange = { testSender = it },
                    label = { Text("Sender Name / Chat ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = testMessage,
                    onValueChange = { testMessage = it },
                    label = { Text("Incoming Message") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onEvaluateIncomingMessage(testPlatform, testSender, testMessage) },
                    enabled = !isEvaluating && testSender.isNotBlank() && testMessage.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("evaluate_incoming_message_button")
                ) {
                    Icon(Icons.Outlined.PhoneInTalk, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEvaluating) "Analyzing with Gemini / Groq..." else strings.evaluateAndRouteBtn)
                }
            }
        }
    }
}

@Composable
private fun ApprovalsAndConversationsTab(
    pendingApprovals: List<PendingApproval>,
    conversations: List<ConversationRecord>,
    strings: AppStrings,
    onApproveAndSend: (PendingApproval, String) -> Unit,
    onDismissApproval: (PendingApproval) -> Unit,
    onStartVoiceCall: (PendingApproval) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.pendingApprovalsTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        if (pendingApprovals.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No pending messages waiting for approval.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(pendingApprovals, key = { it.id }) { item ->
                PendingApprovalCard(
                    item = item,
                    strings = strings,
                    onApproveAndSend = onApproveAndSend,
                    onDismiss = { onDismissApproval(item) },
                    onStartVoiceCall = { onStartVoiceCall(item) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.recentConversationsTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (conversations.isEmpty()) {
            item {
                Text(
                    text = "No processed incoming messages logged yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(conversations, key = { it.id }) { conv ->
                ConversationRecordCard(conv)
            }
        }
    }
}

@Composable
private fun PendingApprovalCard(
    item: PendingApproval,
    strings: AppStrings,
    onApproveAndSend: (PendingApproval, String) -> Unit,
    onDismiss: () -> Unit,
    onStartVoiceCall: () -> Unit
) {
    var draftText by remember(item.id, item.proposedReply) { mutableStateOf(item.proposedReply) }
    DashboardCard(title = "${item.senderName} • ${item.platform} (${item.status})") {
        Text(
            text = "Message: ${item.originalMessage}",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Why AI paused: ${item.reasonForHelp} (Confidence: ${(item.confidence * 100).toInt()}%)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it },
            label = { Text("Proposed Reply") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onApproveAndSend(item, draftText) },
                enabled = draftText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B9C6B)),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.approveAndSendBtn, maxLines = 1)
            }
            OutlinedButton(onClick = onStartVoiceCall) {
                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.startVoiceCallBtn, maxLines = 1)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = "Dismiss")
            }
        }
    }
}

@Composable
private fun ConversationRecordCard(conv: ConversationRecord) {
    val status = MessageDeliveryStatus.fromRaw(conv.deliveryStatus)
    val badgeColor = when (status) {
        MessageDeliveryStatus.SENT_AUTO, MessageDeliveryStatus.SENT_APPROVED -> Color(0xFF1B9C6B)
        MessageDeliveryStatus.FAILED, MessageDeliveryStatus.CANCELLED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${conv.senderName} • ${conv.platform}", fontWeight = FontWeight.Bold)
                Text(status.name, color = badgeColor, style = MaterialTheme.typography.labelSmall)
            }
            Text("In: ${conv.incomingMessage}", style = MaterialTheme.typography.bodySmall)
            if (conv.replyMessage.isNotBlank()) {
                Text("Reply: ${conv.replyMessage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (conv.errorDetail.isNotBlank()) {
                Text("Detail: ${conv.errorDetail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            Text(formatTimestamp(conv.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CallsAndMemoryTab(
    callHistory: List<VoiceCallHistory>,
    memories: List<AgentMemory>,
    memorySearchQuery: String,
    contactRules: List<ContactMemoryRule>,
    strings: AppStrings,
    onMemorySearchChange: (String) -> Unit,
    onAddMemoryClick: () -> Unit,
    onEditMemoryClick: (AgentMemory) -> Unit,
    onToggleMemory: (AgentMemory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onAddContactRuleClick: () -> Unit,
    onToggleContactMemory: (ContactMemoryRule) -> Unit,
    onToggleContactAutoSend: (ContactMemoryRule) -> Unit,
    onDeleteContactRule: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Long-term memory header + search
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.memoryVaultTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = onAddMemoryClick, modifier = Modifier.testTag("dashboard_add_memory_btn")) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addMemory)
                }
            }
        }
        item {
            OutlinedTextField(
                value = memorySearchQuery,
                onValueChange = onMemorySearchChange,
                placeholder = { Text(strings.memorySearchHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_memory_search_input")
            )
        }
        items(memories, key = { it.id }) { mem ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = mem.enabled, onCheckedChange = { onToggleMemory(mem) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mem.title, fontWeight = FontWeight.SemiBold)
                        Text(mem.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onEditMemoryClick(mem) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.editMemoryTitle)
                    }
                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Per-Contact Memory & Auto-Send Rules
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.contactRulesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onAddContactRuleClick) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addContactRuleBtn)
                }
            }
        }
        items(contactRules, key = { it.contactKey }) { rule ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${rule.displayName} (${rule.platform} • ${rule.preferredLanguage})", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onDeleteContactRule(rule.contactKey) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove contact rule", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = rule.allowMemory, onCheckedChange = { onToggleContactMemory(rule) })
                            Text("Memory", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = rule.allowAutoSend, onCheckedChange = { onToggleContactAutoSend(rule) })
                            Text("Auto-Send", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Call History
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(strings.callHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (callHistory.isEmpty()) {
            item {
                Text(
                    text = "No in-app AI voice calls recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(callHistory, key = { it.id }) { call ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${call.senderName} • ${call.platform}", fontWeight = FontWeight.Bold)
                            Text("${call.outcome} (${call.durationSec}s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(call.summary, style = MaterialTheme.typography.bodySmall)
                        Text(formatTimestamp(call.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiConfigurationTab(
    config: AgentAutomationConfig,
    keys: LocalProviderKeys,
    connectionReport: ConnectionTestReport?,
    isTesting: Boolean,
    strings: AppStrings,
    onSaveAgentConfig: (AgentAutomationConfig) -> Unit,
    onSaveApiConfig: (String, String, String, String, String, String, String, String) -> Unit,
    onTestConnections: () -> Unit
) {
    var geminiKey by remember(keys) { mutableStateOf(keys.geminiDirectKey) }
    var groqKey by remember(keys) { mutableStateOf(keys.groqKey) }
    var backendUrl by remember(keys) { mutableStateOf(keys.backendBaseUrl) }
    var backendToken by remember(keys) { mutableStateOf(keys.backendAuthToken) }
    var liveKitUrl by remember(keys) { mutableStateOf(keys.liveKitServerUrl) }
    var telegramToken by remember(keys) { mutableStateOf(keys.telegramBotToken) }
    var discordToken by remember(keys) { mutableStateOf(keys.discordBotToken) }
    var discordChannel by remember(keys) { mutableStateOf(keys.discordChannelId) }
    var threshold by remember(config) { mutableFloatStateOf(config.confidenceThreshold) }
    var maxRetries by remember(config) { mutableIntStateOf(config.maxCallRetries) }
    var showSecrets by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DashboardCard(title = strings.apiConfigTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Keys are encrypted using Android Keystore AES-256-GCM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showSecrets = !showSecrets }) {
                        Icon(
                            imageVector = if (showSecrets) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Toggle API key visibility"
                        )
                    }
                }

                SecretField("Gemini Direct API Key (Optional beyond Firebase AI)", geminiKey, showSecrets) { geminiKey = it }
                SecretField("Groq API Key (Fast Backup & Automatic Fallback)", groqKey, showSecrets) { groqKey = it }
                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    label = { Text("FastAPI Backend URL (e.g. https://agent.example.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SecretField("Backend Bearer Auth Token", backendToken, showSecrets) { backendToken = it }
                OutlinedTextField(
                    value = liveKitUrl,
                    onValueChange = { liveKitUrl = it },
                    label = { Text("LiveKit WebRTC Server URL (wss://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SecretField("Telegram Bot Token", telegramToken, showSecrets) { telegramToken = it }
                SecretField("Discord Bot Token", discordToken, showSecrets) { discordToken = it }
                OutlinedTextField(
                    value = discordChannel,
                    onValueChange = { discordChannel = it },
                    label = { Text("Discord Channel ID or Webhook URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Reliability Confidence Threshold: ${(threshold * 100).toInt()}% (Below this triggers Voice Call)",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = threshold,
                    onValueChange = { threshold = it },
                    valueRange = 0.45f..0.95f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Max Unanswered Call Retries: $maxRetries", style = MaterialTheme.typography.labelLarge)
                    Row {
                        OutlinedButton(onClick = { if (maxRetries > 0) maxRetries-- }) { Text("-") }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = { if (maxRetries < 5) maxRetries++ }) { Text("+") }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveApiConfig(
                                geminiKey,
                                groqKey,
                                backendUrl,
                                backendToken,
                                liveKitUrl,
                                telegramToken,
                                discordToken,
                                discordChannel
                            )
                            onSaveAgentConfig(
                                config.copy(
                                    confidenceThreshold = threshold,
                                    maxCallRetries = maxRetries
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_save_api_config_btn")
                    ) {
                        Text(strings.saveApiConfigBtn)
                    }
                    OutlinedButton(
                        onClick = onTestConnections,
                        enabled = !isTesting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_test_connections_btn")
                    ) {
                        Text(if (isTesting) "Testing..." else strings.testConnectionsBtn)
                    }
                }
            }
        }

        if (connectionReport != null) {
            item {
                DashboardCard(title = "Connection Diagnostics") {
                    Text("Gemini: ${connectionReport.geminiStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Groq: ${connectionReport.groqStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("FastAPI Backend: ${connectionReport.backendStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("LiveKit WebRTC: ${connectionReport.liveKitStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Telegram API: ${connectionReport.telegramStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Discord API: ${connectionReport.discordStatus}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SecretField(
    label: String,
    value: String,
    show: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (granted) Color(0xFF1B9C6B) else Color(0xFFF29900),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onAction) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(actionLabel)
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryEditorDialog(
    initial: AgentMemory?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (String, String, MemoryCategory) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var category by remember {
        mutableStateOf(
            if (initial != null) MemoryCategory.fromRaw(initial.category) else MemoryCategory.PREFERENCE
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addMemory else strings.editMemoryTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.memoryTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(strings.memoryContentLabel) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.memoryCategoryName(cat)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, content, category) },
                enabled = content.trim().isNotEmpty()
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactRuleDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (ContactMemoryRule) -> Unit
) {
    var platform by remember { mutableStateOf(MessagingPlatform.WHATSAPP) }
    var name by remember { mutableStateOf("") }
    var preferredLang by remember { mutableStateOf("bn") }
    var allowMemory by remember { mutableStateOf(true) }
    var allowAutoSend by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addContactRuleBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MessagingPlatform.entries.forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p.displayName) })
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Friend Name / Telegram Chat ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("auto", "bn", "en").forEach { code ->
                        FilterChip(
                            selected = preferredLang == code,
                            onClick = { preferredLang = code },
                            label = { Text(code.uppercase()) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowMemory, onCheckedChange = { allowMemory = it })
                    Text("Allow Long-Term Memory")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowAutoSend, onCheckedChange = { allowAutoSend = it })
                    Text("Allow Auto-Send when High Confidence")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val clean = name.trim()
                    onConfirm(
                        ContactMemoryRule(
                            contactKey = "${platform.name}:${clean.lowercase()}",
                            displayName = clean,
                            platform = platform.name,
                            allowMemory = allowMemory,
                            allowAutoSend = allowAutoSend,
                            preferredLanguage = preferredLang
                        )
                    )
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

private fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ms))
}
