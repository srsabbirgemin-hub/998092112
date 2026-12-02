package com.example.ui.skills

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.skills.OmniRouteSkill
import com.example.skills.ReplicaSubSkill
import com.example.ui.strings.AppStrings

@Composable
fun WikipediaSkillCard(
    strings: AppStrings,
    onLookup: (String) -> Unit
) {
    var query by remember { mutableStateOf("Quantum computing") }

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
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.wikiSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.wikiQueryHint) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wiki_query_input")
            )

            Button(
                onClick = {
                    if (query.isNotBlank()) onLookup(query)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wiki_lookup_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.wikiSearchInChatBtn)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherSkillCard(
    strings: AppStrings,
    onCheckWeather: (String) -> Unit
) {
    var city by remember { mutableStateOf("Dhaka") }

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
                    imageVector = Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.weatherSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Dhaka", "Chattogram", "Sylhet", "London", "Tokyo").forEach { preset ->
                    FilterChip(
                        selected = city.equals(preset, ignoreCase = true),
                        onClick = { city = preset },
                        label = { Text(preset) }
                    )
                }
            }

            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                placeholder = { Text(strings.weatherCityHint) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_city_input")
            )

            Button(
                onClick = {
                    if (city.isNotBlank()) onCheckWeather(city)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("weather_check_button")
            ) {
                Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.weatherCheckInChatBtn)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceRatesSkillCard(
    strings: AppStrings,
    onCheckRates: (String) -> Unit
) {
    var query by remember { mutableStateOf("100 USD to BDT & Bitcoin price") }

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
                    imageVector = Icons.Outlined.CurrencyExchange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.financeSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("USD to BDT", "EUR to BDT", "SAR to BDT", "Bitcoin & ETH").forEach { preset ->
                    FilterChip(
                        selected = query.contains(preset, ignoreCase = true),
                        onClick = { query = preset },
                        label = { Text(preset) }
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.financePairHint) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("finance_query_input")
            )

            Button(
                onClick = { onCheckRates(query) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("finance_check_button")
            ) {
                Icon(Icons.Outlined.CurrencyExchange, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.financeCheckInChatBtn)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslatorSkillCard(
    strings: AppStrings,
    onTranslate: (text: String, targetLang: String, tone: String) -> Unit
) {
    var sourceText by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("English") }
    var tone by remember { mutableStateOf("Natural") }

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
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.translatorSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Text(
                text = strings.translatorTargetLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("English", "Bengali", "Arabic", "Hindi", "Japanese", "Spanish").forEach { lang ->
                    FilterChip(
                        selected = targetLanguage == lang,
                        onClick = { targetLanguage = lang },
                        label = { Text(lang) }
                    )
                }
            }

            Text(
                text = strings.translatorToneLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Natural", "Formal", "Business", "Academic", "Concise").forEach { toneOption ->
                    FilterChip(
                        selected = tone == toneOption,
                        onClick = { tone = toneOption },
                        label = { Text(toneOption) }
                    )
                }
            }

            OutlinedTextField(
                value = sourceText,
                onValueChange = { sourceText = it },
                placeholder = { Text(strings.translatorTextHint) },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translator_text_input")
            )

            Button(
                onClick = {
                    if (sourceText.isNotBlank()) {
                        onTranslate(sourceText, targetLanguage, tone)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("translator_run_button")
            ) {
                Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.translatorRunBtn)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OmniRouteSkillCard(
    initialUrl: String,
    initialKey: String,
    statusText: String?,
    discoveredModels: List<String>,
    strings: AppStrings,
    onVerify: (url: String, key: String) -> Unit,
    onActivate: (url: String, key: String, model: String) -> Unit
) {
    var localUrl by remember(initialUrl) {
        mutableStateOf(initialUrl.ifBlank { OmniRouteSkill.DEFAULT_BASE_URL })
    }
    var localKey by remember(initialKey) { mutableStateOf(initialKey) }
    var selectedModel by remember { mutableStateOf("auto") }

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
                    imageVector = Icons.Outlined.Router,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.omniRouteSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedTextField(
                value = localUrl,
                onValueChange = { localUrl = it },
                label = { Text(strings.omniRouteUrlLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("omniroute_url_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = localKey,
                    onValueChange = { localKey = it },
                    label = { Text(strings.omniRouteKeyLabel) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("omniroute_key_input")
                )
                OutlinedButton(
                    onClick = { onVerify(localUrl, localKey) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("omniroute_verify_button")
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.omniRouteVerifyBtn, maxLines = 1)
                }
            }

            val modelsToShow = if (discoveredModels.isNotEmpty()) {
                discoveredModels.take(8)
            } else {
                listOf("auto", "openai/gpt-4o-mini", "deepseek/deepseek-chat", "groq/llama-3.3-70b-versatile")
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modelsToShow.forEach { modelId ->
                    FilterChip(
                        selected = selectedModel == modelId,
                        onClick = { selectedModel = modelId },
                        label = { Text(modelId, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            if (!statusText.isNullOrBlank()) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = { onActivate(localUrl, localKey, selectedModel) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("omniroute_activate_button")
            ) {
                Icon(Icons.Outlined.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.omniRouteActivateBtn)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplicaSkillSuiteCard(
    language: AppLanguage,
    strings: AppStrings,
    onRunSkill: (ReplicaSubSkill, String) -> Unit
) {
    var selectedSkill by remember { mutableStateOf(ReplicaSubSkill.RECON) }
    var targetInput by remember { mutableStateOf("") }
    val isBn = language == AppLanguage.BN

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
                    imageVector = Icons.Outlined.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.replicaSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Text(
                text = strings.replicaSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReplicaSubSkill.entries.forEach { subSkill ->
                    FilterChip(
                        selected = selectedSkill == subSkill,
                        onClick = { selectedSkill = subSkill },
                        label = {
                            Text(if (isBn) subSkill.titleBn else subSkill.titleEn)
                        },
                        modifier = Modifier.testTag("replica_chip_${subSkill.name}")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "/${selectedSkill.commandId} — ${if (isBn) selectedSkill.summaryBn else selectedSkill.summaryEn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }

            OutlinedTextField(
                value = targetInput,
                onValueChange = { targetInput = it },
                placeholder = { Text(strings.replicaTargetHint) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replica_target_input")
            )

            Button(
                onClick = {
                    if (targetInput.isNotBlank()) {
                        onRunSkill(selectedSkill, targetInput)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("replica_run_button")
            ) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.replicaRunBtn)
            }
        }
    }
}

