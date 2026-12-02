package com.example.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AiPersonality
import com.example.data.model.AiProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AssistantSettings
import com.example.data.model.LocalProviderKeys
import com.example.data.model.ThemePreference
import com.example.skills.OmniRouteSkill
import com.example.ui.strings.getStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    initialSettings: AssistantSettings,
    initialKeys: LocalProviderKeys,
    onBack: () -> Unit,
    onSave: (
        AssistantSettings,
        groqKey: String,
        openAiKey: String,
        customKey: String,
        omniRouteUrl: String,
        omniRouteKey: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var provider by remember(initialSettings) {
        mutableStateOf(AiProvider.fromRaw(initialSettings.provider))
    }
    var modelName by remember(initialSettings) {
        mutableStateOf(initialSettings.modelName.ifBlank { provider.defaultModel })
    }
    var customEndpointUrl by remember(initialSettings) {
        mutableStateOf(initialSettings.customEndpointUrl)
    }
    var assistantName by remember(initialSettings) {
        mutableStateOf(initialSettings.assistantName.ifBlank { "SRS AI" })
    }
    var personality by remember(initialSettings) {
        mutableStateOf(AiPersonality.fromRaw(initialSettings.personality))
    }
    var customSystemPrompt by remember(initialSettings) {
        mutableStateOf(initialSettings.customSystemPrompt)
    }
    var language by remember(initialSettings) {
        mutableStateOf(AppLanguage.fromCode(initialSettings.languageCode))
    }
    var themeMode by remember(initialSettings) {
        mutableStateOf(ThemePreference.fromRaw(initialSettings.themeMode))
    }
    var autoSpeak by remember(initialSettings) {
        mutableStateOf(initialSettings.autoSpeakReplies)
    }

    var groqKey by remember(initialKeys) { mutableStateOf(initialKeys.groqKey) }
    var openAiKey by remember(initialKeys) { mutableStateOf(initialKeys.openAiKey) }
    var customKey by remember(initialKeys) { mutableStateOf(initialKeys.customKey) }
    var omniRouteUrl by remember(initialKeys) {
        mutableStateOf(initialKeys.omniRouteUrl.ifBlank { OmniRouteSkill.DEFAULT_BASE_URL })
    }
    var omniRouteKey by remember(initialKeys) { mutableStateOf(initialKeys.omniRouteKey) }
    var showKey by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }

    val strings = getStrings(language)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settings, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. AI Model & Provider Section
                SettingsCard(title = strings.providerSection) {
                    Text(
                        text = strings.providerLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiProvider.entries.forEach { item ->
                            FilterChip(
                                selected = provider == item,
                                onClick = {
                                    provider = item
                                    modelName = item.defaultModel
                                },
                                label = { Text(item.displayName) },
                                modifier = Modifier.testTag("provider_chip_${item.name}")
                            )
                        }
                    }

                    Text(
                        text = strings.modelLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        provider.availableModels.forEach { presetModel ->
                            FilterChip(
                                selected = modelName == presetModel,
                                onClick = { modelName = presetModel },
                                label = { Text(presetModel) },
                                modifier = Modifier.testTag("model_chip_$presetModel")
                            )
                        }
                    }

                    if (provider != AiProvider.GEMINI) {
                        OutlinedTextField(
                            value = modelName,
                            onValueChange = { if (it.length <= 100) modelName = it },
                            label = { Text(strings.customModelHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (provider == AiProvider.CUSTOM) {
                        OutlinedTextField(
                            value = customEndpointUrl,
                            onValueChange = { if (it.length <= 300) customEndpointUrl = it },
                            label = { Text(strings.customEndpointHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_endpoint_input")
                        )
                    } else if (provider == AiProvider.OMNIROUTE) {
                        OutlinedTextField(
                            value = omniRouteUrl,
                            onValueChange = { if (it.length <= 300) omniRouteUrl = it },
                            label = { Text(strings.omniRouteEndpointHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("omniroute_settings_url_input")
                        )
                    }

                    if (provider == AiProvider.GEMINI) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.builtInGeminiNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        val activeKey = when (provider) {
                            AiProvider.GROQ -> groqKey
                            AiProvider.OPENAI -> openAiKey
                            AiProvider.CUSTOM -> customKey
                            AiProvider.OMNIROUTE -> omniRouteKey
                            AiProvider.GEMINI -> ""
                        }
                        OutlinedTextField(
                            value = activeKey,
                            onValueChange = { updatedKey ->
                                when (provider) {
                                    AiProvider.GROQ -> groqKey = updatedKey
                                    AiProvider.OPENAI -> openAiKey = updatedKey
                                    AiProvider.CUSTOM -> customKey = updatedKey
                                    AiProvider.OMNIROUTE -> omniRouteKey = updatedKey
                                    AiProvider.GEMINI -> {}
                                }
                            },
                            label = { Text(strings.apiKeyLabel) },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("provider_api_key_input")
                        )
                        Text(
                            text = strings.apiKeyPrivacyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 2. AI Personality & Prompt Section
                SettingsCard(title = strings.personalitySection) {
                    OutlinedTextField(
                        value = assistantName,
                        onValueChange = { if (it.length <= 40) assistantName = it },
                        label = { Text(strings.assistantNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assistant_name_input")
                    )

                    Text(
                        text = strings.personalityLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiPersonality.entries.forEach { preset ->
                            FilterChip(
                                selected = personality == preset,
                                onClick = { personality = preset },
                                label = { Text(strings.personalityName(preset)) },
                                modifier = Modifier.testTag("personality_chip_${preset.name}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customSystemPrompt,
                        onValueChange = { if (it.length <= 2000) customSystemPrompt = it },
                        label = { Text(strings.customSystemPromptLabel) },
                        placeholder = { Text(strings.customSystemPromptHint) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_system_prompt_input")
                    )
                }

                // 3. Language, Theme & Voice
                SettingsCard(title = strings.preferencesSection) {
                    Text(text = strings.languageLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { language = lang },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("settings_lang_${lang.code}")
                            )
                        }
                    }

                    Text(text = strings.themeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { themeMode = mode },
                                label = { Text(strings.themeName(mode)) },
                                modifier = Modifier.testTag("settings_theme_${mode.name}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.autoSpeakLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = autoSpeak,
                            onCheckedChange = { autoSpeak = it },
                            modifier = Modifier.testTag("settings_auto_speak_switch")
                        )
                    }
                }

                // 4. Mobile Usage Guide
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showGuide = !showGuide }
                        ) {
                            Text(
                                text = strings.mobileGuideTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showGuide) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null
                            )
                        }
                        AnimatedVisibility(visible = showGuide) {
                            Text(
                                text = strings.mobileGuideBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            initialSettings.copy(
                                assistantName = assistantName.trim().ifEmpty { "SRS AI" },
                                personality = personality.name,
                                customSystemPrompt = customSystemPrompt.trim(),
                                languageCode = language.code,
                                themeMode = themeMode.name,
                                provider = provider.name,
                                modelName = modelName.trim().ifEmpty { provider.defaultModel },
                                customEndpointUrl = customEndpointUrl.trim(),
                                autoSpeakReplies = autoSpeak
                            ),
                            groqKey,
                            openAiKey,
                            customKey,
                            omniRouteUrl,
                            omniRouteKey
                        )
                        onBack()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_settings_button")
                ) {
                    Text(strings.save, style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
