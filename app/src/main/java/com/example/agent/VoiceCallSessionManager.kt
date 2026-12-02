package com.example.agent

import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessagingPlatform
import com.example.data.model.VoiceCallOutcome
import com.example.data.repository.ChatRepository
import com.example.voice.VoiceAssistantManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "VoiceCallSession"
private const val INCOMING_RING_TIMEOUT_SEC = 35

enum class ActiveCallPhase {
    RINGING,
    CONNECTING,
    SPEAKING_BRIEFING,
    LISTENING_OWNER,
    INTERPRETING,
    AWAITING_APPROVAL,
    DELIVERING,
    ENDED
}

data class ActiveVoiceCallState(
    val callId: String,
    val approvalId: String,
    val conversationId: String,
    val platform: MessagingPlatform,
    val senderName: String,
    val senderKey: String,
    val originalMessage: String,
    val reasonForHelp: String,
    val proposedReply: String,
    val phase: ActiveCallPhase = ActiveCallPhase.RINGING,
    val transportLabel: String = "In-App Internet Voice Call",
    val durationSec: Int = 0,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val consentToRecord: Boolean = false,
    val recognitionLanguage: AppLanguage = AppLanguage.BN,
    val lastSpokenTranscript: String = "",
    val aiStatusMessage: String = "",
    val deliveryResultBanner: String? = null
)

object VoiceCallSessionManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _activeCall = MutableStateFlow<ActiveVoiceCallState?>(null)
    val activeCall: StateFlow<ActiveVoiceCallState?> = _activeCall.asStateFlow()

    private var timerJob: Job? = null
    private var ringTimeoutJob: Job? = null
    private var ringtone: Ringtone? = null
    private var liveKitClient: LiveKitCallClient? = null
    private var voiceManager: VoiceAssistantManager? = null

    fun startIncomingCall(
        context: Context,
        approvalId: String,
        conversationId: String,
        platform: MessagingPlatform,
        senderName: String,
        senderKey: String,
        originalMessage: String,
        reasonForHelp: String,
        initialDraft: String
    ): Boolean {
        val current = _activeCall.value
        if (current != null && current.phase != ActiveCallPhase.ENDED) {
            Log.i(TAG, "An AI call is already active; queuing approval in dashboard.")
            return false
        }

        val appCtx = context.applicationContext
        val callId = "call-${System.currentTimeMillis()}"
        _activeCall.value = ActiveVoiceCallState(
            callId = callId,
            approvalId = approvalId,
            conversationId = conversationId,
            platform = platform,
            senderName = senderName,
            senderKey = senderKey,
            originalMessage = originalMessage,
            reasonForHelp = reasonForHelp,
            proposedReply = initialDraft,
            phase = ActiveCallPhase.RINGING,
            aiStatusMessage = "AI needs your help to answer $senderName on ${platform.displayName}."
        )

        startRingtone(appCtx)
        startRingTimeoutWatcher(appCtx, callId)

        val serviceIntent = Intent(appCtx, AiCallForegroundService::class.java).apply {
            action = AiCallForegroundService.ACTION_START_INCOMING
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appCtx.startForegroundService(serviceIntent)
            } else {
                appCtx.startService(serviceIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AiCallForegroundService", e)
        }
        return true
    }

    fun answerCall(context: Context) {
        val call = _activeCall.value ?: return
        if (call.phase != ActiveCallPhase.RINGING) return

        val appCtx = context.applicationContext
        stopRingtone()
        ringTimeoutJob?.cancel()

        val repository = ChatRepository(appCtx)
        liveKitClient = LiveKitCallClient(appCtx).also {
            it.configureAudioSession(speakerOn = call.isSpeakerOn, muted = call.isMuted)
        }
        voiceManager = VoiceAssistantManager(appCtx)

        _activeCall.value = call.copy(
            phase = ActiveCallPhase.CONNECTING,
            aiStatusMessage = "Connecting in-app AI voice session..."
        )
        startDurationTicker()

        scope.launch {
            val settings = repository.observeSettings().first()
            val keys = repository.observeProviderKeys().first()
            val config = repository.observeAgentConfig().first()
            val prefLang = AppLanguage.fromCode(settings.languageCode)

            _activeCall.value = _activeCall.value?.copy(
                consentToRecord = config.consentCallRecording,
                recognitionLanguage = prefLang
            )

            liveKitClient?.connectRoomIfConfigured(
                backendBaseUrl = keys.backendBaseUrl,
                backendAuthToken = keys.backendAuthToken,
                explicitLiveKitUrl = keys.liveKitServerUrl,
                roomName = call.callId,
                onStateChanged = { _, label ->
                    _activeCall.value = _activeCall.value?.copy(transportLabel = label)
                }
            )

            // Update foreground service to ongoing CallStyle notification
            runCatching {
                appCtx.startService(Intent(appCtx, AiCallForegroundService::class.java).apply {
                    action = AiCallForegroundService.ACTION_SWITCH_ONGOING
                })
            }

            // Step 7 & 8 of voice call workflow: read original message & explain why AI needs help
            val briefing = buildBriefingSpeech(_activeCall.value ?: call, prefLang)
            _activeCall.value = _activeCall.value?.copy(
                phase = ActiveCallPhase.SPEAKING_BRIEFING,
                aiStatusMessage = briefing
            )
            voiceManager?.speak("briefing_${call.callId}", briefing, prefLang)
            delay(1800)
            if (_activeCall.value?.phase == ActiveCallPhase.SPEAKING_BRIEFING) {
                _activeCall.value = _activeCall.value?.copy(
                    phase = ActiveCallPhase.AWAITING_APPROVAL
                )
            }
        }
    }

    fun startVoiceCommandListening(context: Context) {
        val call = _activeCall.value ?: return
        val vm = voiceManager ?: VoiceAssistantManager(context.applicationContext).also { voiceManager = it }
        if (call.isMuted) {
            toggleMute()
        }
        vm.stopSpeaking()

        _activeCall.value = call.copy(
            phase = ActiveCallPhase.LISTENING_OWNER,
            lastSpokenTranscript = "",
            aiStatusMessage = if (call.recognitionLanguage == AppLanguage.BN) {
                "বলুন... (যেমন: 'বাংলায় উত্তর দাও', 'কাল যাব বলো', 'পাঠাবে না', 'কল কাটো')"
            } else {
                "Listening... (e.g., 'Tell him I will come tomorrow', 'Reply in Bengali', 'End the call')"
            }
        )

        vm.startListening(
            language = call.recognitionLanguage,
            onPartialResult = { partial ->
                _activeCall.value = _activeCall.value?.copy(lastSpokenTranscript = partial)
            },
            onFinalResult = { finalText ->
                processOwnerSpokenCommand(context.applicationContext, finalText)
            },
            onError = { errMsg ->
                _activeCall.value = _activeCall.value?.copy(
                    phase = ActiveCallPhase.AWAITING_APPROVAL,
                    aiStatusMessage = errMsg
                )
            }
        )
    }

    fun processOwnerSpokenCommand(context: Context, spokenText: String) {
        val call = _activeCall.value ?: return
        _activeCall.value = call.copy(
            phase = ActiveCallPhase.INTERPRETING,
            lastSpokenTranscript = spokenText,
            aiStatusMessage = "Understanding instruction..."
        )

        scope.launch {
            val repository = ChatRepository(context.applicationContext)
            val keys = repository.observeProviderKeys().first()
            val command = AutoReplyEngine.interpretOwnerVoiceCommand(
                spokenText = spokenText,
                originalMessage = call.originalMessage,
                currentDraft = _activeCall.value?.proposedReply ?: call.proposedReply,
                preferredLanguage = _activeCall.value?.recognitionLanguage ?: AppLanguage.BN,
                keys = keys
            )

            when (command.action) {
                OwnerVoiceAction.END_CALL -> {
                    voiceManager?.speak("end_${System.currentTimeMillis()}", command.spokenFeedback, call.recognitionLanguage)
                    endCall(context, VoiceCallOutcome.ENDED, command.spokenFeedback)
                }

                OwnerVoiceAction.DO_NOT_SEND -> {
                    repository.updatePendingApprovalStatus(
                        id = call.approvalId,
                        proposedReply = _activeCall.value?.proposedReply ?: call.proposedReply,
                        status = MessageDeliveryStatus.CANCELLED,
                        retryCount = 0
                    )
                    if (call.conversationId.isNotBlank()) {
                        repository.updateConversationDelivery(
                            id = call.conversationId,
                            replyMessage = "",
                            deliveryStatus = MessageDeliveryStatus.CANCELLED,
                            errorDetail = "Cancelled by owner voice command."
                        )
                    }
                    _activeCall.value = _activeCall.value?.copy(
                        phase = ActiveCallPhase.AWAITING_APPROVAL,
                        aiStatusMessage = command.spokenFeedback,
                        deliveryResultBanner = command.spokenFeedback
                    )
                    voiceManager?.speak("cancel_${System.currentTimeMillis()}", command.spokenFeedback, call.recognitionLanguage)
                }

                OwnerVoiceAction.REMEMBER_INFO -> {
                    val fact = command.memoryFactToSave.ifBlank { spokenText }
                    repository.addMemory(
                        title = "${call.senderName} (${call.platform.displayName})",
                        content = fact,
                        category = MemoryCategory.PREFERENCE
                    )
                    _activeCall.value = _activeCall.value?.copy(
                        phase = ActiveCallPhase.AWAITING_APPROVAL,
                        aiStatusMessage = command.spokenFeedback
                    )
                    voiceManager?.speak("mem_${System.currentTimeMillis()}", command.spokenFeedback, call.recognitionLanguage)
                }

                OwnerVoiceAction.SEND_APPROVED -> {
                    approveAndSendCurrentDraft(context)
                }

                OwnerVoiceAction.REPLY_IN_BENGALI, OwnerVoiceAction.REWRITE_REPLY -> {
                    val newLang = if (command.action == OwnerVoiceAction.REPLY_IN_BENGALI) AppLanguage.BN else call.recognitionLanguage
                    val updatedDraft = command.updatedReplyText.ifBlank { _activeCall.value?.proposedReply.orEmpty() }
                    repository.updatePendingApprovalStatus(
                        id = call.approvalId,
                        proposedReply = updatedDraft,
                        status = MessageDeliveryStatus.READY_FOR_APPROVAL,
                        retryCount = 0
                    )
                    _activeCall.value = _activeCall.value?.copy(
                        proposedReply = updatedDraft,
                        recognitionLanguage = newLang,
                        phase = ActiveCallPhase.AWAITING_APPROVAL,
                        aiStatusMessage = command.spokenFeedback
                    )
                    voiceManager?.speak("draft_${System.currentTimeMillis()}", command.spokenFeedback, newLang)
                }
            }
        }
    }

    fun updateProposedReply(newDraft: String) {
        _activeCall.value = _activeCall.value?.copy(proposedReply = newDraft)
    }

    fun switchRecognitionLanguage(lang: AppLanguage) {
        _activeCall.value = _activeCall.value?.copy(recognitionLanguage = lang)
    }

    fun toggleMute() {
        val current = _activeCall.value ?: return
        val nextMuted = !current.isMuted
        _activeCall.value = current.copy(isMuted = nextMuted)
        liveKitClient?.updateSpeakerAndMute(speakerOn = current.isSpeakerOn, muted = nextMuted)
    }

    fun toggleSpeaker() {
        val current = _activeCall.value ?: return
        val nextSpeaker = !current.isSpeakerOn
        _activeCall.value = current.copy(isSpeakerOn = nextSpeaker)
        liveKitClient?.updateSpeakerAndMute(speakerOn = nextSpeaker, muted = current.isMuted)
    }

    fun setRecordingConsent(context: Context, granted: Boolean) {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(consentToRecord = granted)
        scope.launch {
            val repo = ChatRepository(context.applicationContext)
            val cfg = repo.observeAgentConfig().first()
            repo.saveAgentConfig(cfg.copy(consentCallRecording = granted))
        }
    }

    fun approveAndSendCurrentDraft(context: Context) {
        val call = _activeCall.value ?: return
        val reply = call.proposedReply.trim()
        if (reply.isEmpty()) return

        _activeCall.value = call.copy(
            phase = ActiveCallPhase.DELIVERING,
            aiStatusMessage = "Sending approved reply through ${call.platform.displayName}..."
        )

        scope.launch {
            val appCtx = context.applicationContext
            val repository = ChatRepository(appCtx)
            val keys = repository.observeProviderKeys().first()

            val result = AuthorizedReplyBridge.dispatchAuthorizedReply(
                context = appCtx,
                platform = call.platform,
                senderKey = call.senderKey,
                replyText = reply,
                keys = keys
            )

            if (result.isSuccess) {
                val successMsg = result.getOrDefault("Reply sent.")
                repository.updatePendingApprovalStatus(
                    id = call.approvalId,
                    proposedReply = reply,
                    status = MessageDeliveryStatus.SENT_APPROVED,
                    retryCount = 0
                )
                if (call.conversationId.isNotBlank()) {
                    repository.updateConversationDelivery(
                        id = call.conversationId,
                        replyMessage = reply,
                        deliveryStatus = MessageDeliveryStatus.SENT_APPROVED
                    )
                }
                _activeCall.value = _activeCall.value?.copy(
                    phase = ActiveCallPhase.AWAITING_APPROVAL,
                    aiStatusMessage = successMsg,
                    deliveryResultBanner = successMsg
                )
                voiceManager?.speak("sent_${System.currentTimeMillis()}", successMsg, call.recognitionLanguage)
                delay(1500)
                endCall(appCtx, VoiceCallOutcome.ANSWERED_APPROVED, "Approved & delivered: $reply")
            } else {
                // Never pretend delivery succeeded when failed!
                val errMsg = result.exceptionOrNull()?.message ?: "Delivery failed."
                repository.updatePendingApprovalStatus(
                    id = call.approvalId,
                    proposedReply = reply,
                    status = MessageDeliveryStatus.FAILED,
                    retryCount = 0
                )
                if (call.conversationId.isNotBlank()) {
                    repository.updateConversationDelivery(
                        id = call.conversationId,
                        replyMessage = reply,
                        deliveryStatus = MessageDeliveryStatus.FAILED,
                        errorDetail = errMsg
                    )
                }
                _activeCall.value = _activeCall.value?.copy(
                    phase = ActiveCallPhase.AWAITING_APPROVAL,
                    aiStatusMessage = errMsg,
                    deliveryResultBanner = "Delivery failed: $errMsg"
                )
                voiceManager?.speak("fail_${System.currentTimeMillis()}", errMsg, call.recognitionLanguage)
            }
        }
    }

    fun rejectCall(context: Context) {
        endCall(context, VoiceCallOutcome.REJECTED, "Owner rejected call. Saved for manual approval.")
    }

    fun endCall(
        context: Context,
        outcome: VoiceCallOutcome = VoiceCallOutcome.ENDED,
        summaryOverride: String? = null
    ) {
        val current = _activeCall.value ?: return
        stopRingtone()
        timerJob?.cancel()
        ringTimeoutJob?.cancel()
        voiceManager?.release()
        voiceManager = null
        liveKitClient?.releaseAudioSession()
        liveKitClient = null

        val summary = summaryOverride ?: if (current.proposedReply.isNotBlank()) {
            "Draft: ${current.proposedReply.take(160)}"
        } else {
            current.reasonForHelp
        }

        scope.launch {
            val appCtx = context.applicationContext
            val repository = ChatRepository(appCtx)
            repository.recordVoiceCall(
                platform = current.platform,
                senderName = current.senderName,
                outcome = outcome,
                durationSec = current.durationSec,
                summary = summary,
                recordedWithConsent = current.consentToRecord
            )
            if (outcome == VoiceCallOutcome.MISSED_NO_ANSWER || outcome == VoiceCallOutcome.REJECTED) {
                val pending = repository.observePendingApprovals().first().firstOrNull { it.id == current.approvalId }
                val nextRetry = (pending?.retryCount ?: 0) + 1
                repository.updatePendingApprovalStatus(
                    id = current.approvalId,
                    proposedReply = current.proposedReply,
                    status = MessageDeliveryStatus.UNANSWERED,
                    retryCount = nextRetry
                )
                if (current.conversationId.isNotBlank()) {
                    repository.updateConversationDelivery(
                        id = current.conversationId,
                        replyMessage = current.proposedReply,
                        deliveryStatus = MessageDeliveryStatus.UNANSWERED,
                        errorDetail = "Owner did not answer call. Saved safely without guessing."
                    )
                }
            }
        }

        _activeCall.value = null
        runCatching {
            context.applicationContext.stopService(Intent(context.applicationContext, AiCallForegroundService::class.java))
        }
    }

    private fun startDurationTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_activeCall.value != null) {
                delay(1000)
                val curr = _activeCall.value ?: break
                if (curr.phase != ActiveCallPhase.RINGING && curr.phase != ActiveCallPhase.ENDED) {
                    _activeCall.value = curr.copy(durationSec = curr.durationSec + 1)
                }
            }
        }
    }

    private fun startRingTimeoutWatcher(context: Context, callId: String) {
        ringTimeoutJob?.cancel()
        ringTimeoutJob = scope.launch {
            delay(INCOMING_RING_TIMEOUT_SEC * 1000L)
            val curr = _activeCall.value
            if (curr != null && curr.callId == callId && curr.phase == ActiveCallPhase.RINGING) {
                // Step: Owner did not answer -> do NOT send guessed answer; respect max retry limit
                val repo = ChatRepository(context.applicationContext)
                val cfg = repo.observeAgentConfig().first()
                val existing = repo.observePendingApprovals().first().firstOrNull { it.id == curr.approvalId }
                val retriesSoFar = existing?.retryCount ?: 0
                endCall(
                    context = context,
                    outcome = VoiceCallOutcome.MISSED_NO_ANSWER,
                    summaryOverride = if (retriesSoFar < cfg.maxCallRetries) {
                        "Missed call (retry ${retriesSoFar + 1}/${cfg.maxCallRetries} allowed). Saved without guessing."
                    } else {
                        "Missed call (max retries reached). Saved safely for dashboard review."
                    }
                )
            }
        }
    }

    private fun startRingtone(context: Context) {
        stopRingtone()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play call ringtone: ${e.message}")
        }
    }

    private fun stopRingtone() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        } finally {
            ringtone = null
        }
    }

    private fun buildBriefingSpeech(call: ActiveVoiceCallState, lang: AppLanguage): String {
        return if (lang == AppLanguage.BN) {
            "${call.platform.displayName} থেকে ${call.senderName} লিখেছেন: ${call.originalMessage}। " +
                "আমি আপনার সাহায্য চাই কারণ: ${call.reasonForHelp}। " +
                if (call.proposedReply.isNotBlank()) "প্রস্তাবিত উত্তর: ${call.proposedReply}।" else "দয়া করে মাইক চেপে আপনার নির্দেশনা দিন।"
        } else {
            "${call.senderName} on ${call.platform.displayName} says: ${call.originalMessage}. " +
                "I called you because: ${call.reasonForHelp}. " +
                if (call.proposedReply.isNotBlank()) "Proposed reply: ${call.proposedReply}." else "Tap speak to tell me how to reply."
        }
    }
}
