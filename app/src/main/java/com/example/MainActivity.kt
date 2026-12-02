package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiEngineRepository
import com.example.data.local.ApiKeyStore
import com.example.data.model.AppLanguage
import com.example.data.model.ThemePreference
import com.example.data.repository.ChatRepository
import com.example.security.configureAppCheck
import com.example.ui.chat.ChatViewModel
import com.example.ui.chat.ChatWorkspaceScreen
import com.example.ui.theme.SrsAiTheme
import com.example.voice.VoiceAssistantManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge
        enableEdgeToEdge()

        // STEP 3: Render Compose UI directly into Chat Workspace (No login/signup required)
        setContent {
            SrsAiRootApp()
        }
    }
}

@Composable
fun SrsAiRootApp() {
    val chatViewModel: ChatViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                ChatViewModel(
                    chatRepository = ChatRepository(app),
                    aiEngine = AiEngineRepository(),
                    apiKeyStore = ApiKeyStore(app),
                    voiceManager = VoiceAssistantManager(app)
                )
            }
        }
    )

    val settings by chatViewModel.settings.collectAsStateWithLifecycle()
    val activeLang = AppLanguage.fromCode(settings.languageCode)
    val activeTheme = ThemePreference.fromRaw(settings.themeMode)
    val isDark = when (activeTheme) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }

    SrsAiTheme(darkTheme = isDark, isBengali = activeLang == AppLanguage.BN) {
        ChatWorkspaceScreen(
            viewModel = chatViewModel,
            isDarkTheme = isDark
        )
    }
}
