package com.example.ui.call

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agent.VoiceCallSessionManager
import com.example.ui.theme.SrsAiTheme

class IncomingAiCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenBehavior()

        setContent {
            val activeCall by VoiceCallSessionManager.activeCall.collectAsStateWithLifecycle()
            val micLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    VoiceCallSessionManager.startVoiceCommandListening(this)
                }
            }

            LaunchedEffect(activeCall) {
                if (activeCall == null) {
                    finish()
                }
            }

            SrsAiTheme(darkTheme = true) {
                activeCall?.let { call ->
                    AiVoiceCallScreen(
                        call = call,
                        onAnswer = { VoiceCallSessionManager.answerCall(this) },
                        onReject = {
                            VoiceCallSessionManager.rejectCall(this)
                            finish()
                        },
                        onEndCall = {
                            VoiceCallSessionManager.endCall(this)
                            finish()
                        },
                        onToggleMute = { VoiceCallSessionManager.toggleMute() },
                        onToggleSpeaker = { VoiceCallSessionManager.toggleSpeaker() },
                        onConsentChanged = { VoiceCallSessionManager.setRecordingConsent(this, it) },
                        onLanguageChanged = { VoiceCallSessionManager.switchRecognitionLanguage(it) },
                        onDraftChanged = { VoiceCallSessionManager.updateProposedReply(it) },
                        onSpeakCommand = {
                            val hasMic = ContextCompat.checkSelfPermission(
                                this,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                VoiceCallSessionManager.startVoiceCommandListening(this)
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onApproveAndSend = { VoiceCallSessionManager.approveAndSendCurrentDraft(this) }
                    )
                }
            }
        }
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}
