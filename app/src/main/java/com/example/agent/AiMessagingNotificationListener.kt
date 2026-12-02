package com.example.agent

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.example.data.model.MessagingPlatform
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "AiNotifListener"

class AiMessagingNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: ChatRepository

    override fun onCreate() {
        super.onCreate()
        repository = ChatRepository(applicationContext)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotif = sbn ?: return
        val pkg = statusBarNotif.packageName ?: return
        if (pkg == applicationContext.packageName) return

        val notification = statusBarNotif.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val platform = MessagingPlatform.fromPackageName(pkg) ?: return
        val extras = notification.extras ?: return

        val sender = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val messageText = extractMessageText(notification)

        if (sender.isBlank() || messageText.isBlank()) return

        val senderKey = "${platform.name}:${sender.lowercase().trim()}"

        // Capture user-authorized Android inline reply RemoteInput if present
        extractInlineReplyPair(notification)?.let { (pendingIntent, remoteInput) ->
            AuthorizedReplyBridge.registerNotificationReplyToken(
                NotificationReplyToken(
                    senderKey = senderKey,
                    platform = platform,
                    pendingIntent = pendingIntent,
                    remoteInput = remoteInput
                )
            )
        }

        scope.launch {
            try {
                val config = repository.observeAgentConfig().first()
                if (!config.agentEnabled) return@launch
                if (platform.name !in config.authorizedPlatforms) return@launch

                val settings = repository.observeSettings().first()
                val keys = repository.observeProviderKeys().first()
                val memories = repository.observeMemories().first()

                AutoReplyEngine.handleIncomingMessage(
                    context = applicationContext,
                    repository = repository,
                    platform = platform,
                    senderName = sender,
                    senderKey = senderKey,
                    messageText = messageText,
                    memories = memories,
                    settings = settings,
                    keys = keys,
                    config = config
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error handling notification from ${platform.displayName}", e)
            }
        }
    }

    private fun extractMessageText(notification: Notification): String {
        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        val lastStyledMsg = messagingStyle?.messages?.lastOrNull()?.text?.toString()?.trim()
        if (!lastStyledMsg.isNullOrBlank()) return lastStyledMsg

        val extras = notification.extras ?: return ""
        return extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
    }

    private fun extractInlineReplyPair(notification: Notification): Pair<android.app.PendingIntent, android.app.RemoteInput>? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            val textInput = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                remoteInputs.firstOrNull { !it.isDataOnly } ?: remoteInputs.firstOrNull()
            } else {
                remoteInputs.firstOrNull()
            }
            if (textInput != null && action.actionIntent != null) {
                return action.actionIntent to textInput
            }
        }
        val wearableActions = NotificationCompat.WearableExtender(notification).actions
        for (action in wearableActions) {
            val remoteInputs: Array<RemoteInput> = action.remoteInputs ?: continue
            val firstRemote = remoteInputs.firstOrNull() ?: continue
            val intent = action.actionIntent ?: continue
            val frameworkInput = android.app.RemoteInput.Builder(firstRemote.resultKey)
                .setLabel(firstRemote.label)
                .build()
            return intent to frameworkInput
        }
        return null
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val expected = ComponentName(context, AiMessagingNotificationListener::class.java).flattenToString()
            return flat.split(":").any { it.equals(expected, ignoreCase = true) || it.contains(context.packageName) }
        }

        fun openNotificationAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
