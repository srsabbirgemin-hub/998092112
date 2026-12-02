package com.example.agent

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.call.IncomingAiCallActivity

class AiCallForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureCallNotificationChannel()
        val call = VoiceCallSessionManager.activeCall.value

        when (intent?.action) {
            ACTION_ANSWER -> {
                VoiceCallSessionManager.answerCall(applicationContext)
                launchCallActivity()
                startCallForeground(buildCallNotification(call, ongoing = true))
            }

            ACTION_DECLINE -> {
                VoiceCallSessionManager.rejectCall(applicationContext)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            ACTION_HANGUP -> {
                VoiceCallSessionManager.endCall(applicationContext)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            ACTION_SWITCH_ONGOING -> {
                startCallForeground(buildCallNotification(call, ongoing = true))
            }

            else -> {
                startCallForeground(buildCallNotification(call, ongoing = false))
                launchCallActivity()
            }
        }
        return START_NOT_STICKY
    }

    private fun startCallForeground(notification: Notification) {
        try {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val fgsType = if (hasMicPermission) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                }
                startForeground(CALL_NOTIFICATION_ID, notification, fgsType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    CALL_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(CALL_NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to enter foreground for AI voice call", e)
            stopSelf()
        }
    }

    private fun launchCallActivity() {
        val activityIntent = Intent(this, IncomingAiCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(activityIntent) }
    }

    private fun ensureCallNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "AI In-App Voice Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Incoming internet AI voice calls when owner assistance is required"
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildCallNotification(
        call: ActiveVoiceCallState?,
        ongoing: Boolean
    ): Notification {
        val fullScreenIntent = Intent(this, IncomingAiCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            100,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val answerPending = PendingIntent.getService(
            this,
            101,
            Intent(this, AiCallForegroundService::class.java).setAction(ACTION_ANSWER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val declinePending = PendingIntent.getService(
            this,
            102,
            Intent(this, AiCallForegroundService::class.java).setAction(ACTION_DECLINE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hangupPending = PendingIntent.getService(
            this,
            103,
            Intent(this, AiCallForegroundService::class.java).setAction(ACTION_HANGUP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callerLabel = if (call != null) {
            "SRS AI • ${call.senderName} (${call.platform.displayName})"
        } else {
            "SRS AI Voice Call"
        }
        val person = Person.Builder().setName(callerLabel).setImportant(true).build()
        val style = if (ongoing) {
            NotificationCompat.CallStyle.forOngoingCall(person, hangupPending)
        } else {
            NotificationCompat.CallStyle.forIncomingCall(person, declinePending, answerPending)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ai_call)
            .setContentTitle(callerLabel)
            .setContentText(call?.reasonForHelp?.take(90) ?: "AI needs owner approval")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .setStyle(style)
            .build()
    }

    companion object {
        private const val TAG = "AiCallForegroundSvc"
        const val CHANNEL_ID = "ai_voice_calls"
        const val CALL_NOTIFICATION_ID = 7071
        const val ACTION_START_INCOMING = "com.example.agent.ACTION_START_INCOMING"
        const val ACTION_SWITCH_ONGOING = "com.example.agent.ACTION_SWITCH_ONGOING"
        const val ACTION_ANSWER = "com.example.agent.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.example.agent.ACTION_DECLINE"
        const val ACTION_HANGUP = "com.example.agent.ACTION_HANGUP"
    }
}
