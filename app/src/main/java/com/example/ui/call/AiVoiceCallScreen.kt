package com.example.ui.call

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.agent.ActiveCallPhase
import com.example.agent.ActiveVoiceCallState
import com.example.data.model.AppLanguage

@Composable
fun AiVoiceCallScreen(
    call: ActiveVoiceCallState,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onConsentChanged: (Boolean) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onDraftChanged: (String) -> Unit,
    onSpeakCommand: () -> Unit,
    onApproveAndSend: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "callPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (call.phase == ActiveCallPhase.RINGING || call.phase == ActiveCallPhase.LISTENING_OWNER) 1.14f else 1.03f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "scale"
    )

    val isBn = call.recognitionLanguage == AppLanguage.BN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1224),
                        Color(0xFF10203B),
                        Color(0xFF090D18)
                    )
                )
            )
            .systemBarsPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = call.transportLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .scale(pulseScale)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = "AI Voice Agent",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${call.senderName} • ${call.platform.displayName}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (call.phase == ActiveCallPhase.RINGING) {
                        if (isBn) "ইন-অ্যাপ ইন্টারনেট AI ভয়েস কল আসছে..." else "Incoming In-App Internet AI Call..."
                    } else {
                        formatCallTimer(call.durationSec)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFA7C7FF),
                    modifier = Modifier.testTag("call_timer_text")
                )
            }

            // Original message + Reason + Draft Approval Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isBn) "বন্ধুর মেসেজ:" else "Friend's Message:",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF9FB8E6)
                        )
                        Text(
                            text = call.originalMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = call.reasonForHelp,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFD48A)
                        )
                    }
                }

                if (call.phase != ActiveCallPhase.RINGING) {
                    // Language selector & Live Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = call.recognitionLanguage == lang,
                                onClick = { onLanguageChanged(lang) },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("call_lang_${lang.code}")
                            )
                        }
                    }

                    if (call.aiStatusMessage.isNotBlank() || call.lastSpokenTranscript.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (call.lastSpokenTranscript.isNotBlank()) {
                                    Text(
                                        text = "You: \"${call.lastSpokenTranscript}\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF9FFFCB)
                                    )
                                }
                                if (call.aiStatusMessage.isNotBlank()) {
                                    Text(
                                        text = call.aiStatusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Proposed reply box (Mandatory approval before sending)
                    OutlinedTextField(
                        value = call.proposedReply,
                        onValueChange = onDraftChanged,
                        label = { Text(if (isBn) "প্রস্তাবিত উত্তর (পাঠানোর আগে যাচাই করুন)" else "Proposed Reply (Requires Your Approval)") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("call_proposed_reply_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = call.consentToRecord,
                            onCheckedChange = onConsentChanged,
                            modifier = Modifier.testTag("call_recording_consent_checkbox")
                        )
                        Icon(
                            imageVector = Icons.Outlined.RadioButtonChecked,
                            contentDescription = null,
                            tint = if (call.consentToRecord) Color(0xFFFF6B6B) else Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "কল সারাংশ সংরক্ষণ/রেকর্ড সম্মতি (ডিফল্ট OFF)" else "Consent to save/record call notes (OFF by default)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSpeakCommand,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("call_speak_button")
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = "Speak voice instruction")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "ভয়েস নির্দেশনা" else "Speak Command")
                        }
                        Button(
                            onClick = onApproveAndSend,
                            enabled = call.proposedReply.isNotBlank() && call.phase != ActiveCallPhase.DELIVERING,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B9C6B)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("call_approve_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Approve and send")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "অনুমোদন ও পাঠান" else "Approve & Send")
                        }
                    }

                    call.deliveryResultBanner?.let { banner ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Call Controls
            if (call.phase == ActiveCallPhase.RINGING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onReject,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFD93025)),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("call_reject_button")
                        ) {
                            Icon(Icons.Outlined.CallEnd, contentDescription = "Reject Call", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(if (isBn) "বাতিল" else "Reject", color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onAnswer,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF188038)),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("call_answer_button")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = "Answer Call", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(if (isBn) "রিসিভ করুন" else "Answer", color = Color.White)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("call_mute_button")
                    ) {
                        Icon(
                            imageVector = if (call.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                            contentDescription = "Toggle Mute"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (call.isMuted) (if (isBn) "আনমিউট" else "Unmute") else (if (isBn) "মিউট" else "Mute"))
                    }
                    OutlinedButton(
                        onClick = onToggleSpeaker,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("call_speaker_button")
                    ) {
                        Icon(
                            imageVector = if (call.isSpeakerOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = "Toggle Speaker"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBn) "স্পিকার" else "Speaker")
                    }
                    FilledIconButton(
                        onClick = onEndCall,
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFD93025)),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("call_end_button")
                    ) {
                        Icon(Icons.Outlined.CallEnd, contentDescription = "End Call", tint = Color.White)
                    }
                }
            }
        }
    }
}

private fun formatCallTimer(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
