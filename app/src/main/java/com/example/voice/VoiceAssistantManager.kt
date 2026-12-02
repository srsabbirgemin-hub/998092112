package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "VoiceAssistant"

class VoiceAssistantManager(context: Context) {

    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _voiceLevel = MutableStateFlow(0f)
    val voiceLevel: StateFlow<Float> = _voiceLevel.asStateFlow()

    private val _utteranceCompleted = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val utteranceCompleted: SharedFlow<String> = _utteranceCompleted.asSharedFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            _speakingMessageId.value = null
                            if (!utteranceId.isNullOrBlank()) {
                                _utteranceCompleted.tryEmit(utteranceId)
                            }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _speakingMessageId.value = null
                            if (!utteranceId.isNullOrBlank()) {
                                _utteranceCompleted.tryEmit(utteranceId)
                            }
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _speakingMessageId.value = null
                            if (!utteranceId.isNullOrBlank()) {
                                _utteranceCompleted.tryEmit(utteranceId)
                            }
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(
        language: AppLanguage,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable()) {
            onError(
                if (language == AppLanguage.BN) {
                    "এই ডিভাইসে স্পিচ রিকগনিশন সেবা পাওয়া যায়নি।"
                } else {
                    "Speech recognition is not available on this device."
                }
            )
            return
        }

        stopListening()

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    _voiceLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _voiceLevel.value = 0f
                }
                override fun onError(error: Int) {
                    _isListening.value = false
                    _voiceLevel.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH ->
                            if (language == AppLanguage.BN) "কোনো কথা শনাক্ত করা যায়নি।" else "No speech detected."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            if (language == AppLanguage.BN) "সময় শেষ, আবার চেষ্টা করুন।" else "Listening timed out."
                        SpeechRecognizer.ERROR_AUDIO ->
                            if (language == AppLanguage.BN) "অডিও রেকর্ড করা যায়নি।" else "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            if (language == AppLanguage.BN) "মাইক্রোফোন পারমিশন নেই।" else "Microphone permission required."
                        else ->
                            if (language == AppLanguage.BN) "ভয়েস ইনপুটে সমস্যা হয়েছে ($error)।" else "Voice recognition error ($error)."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _voiceLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    if (text.isNotEmpty()) {
                        onFinalResult(text)
                    } else {
                        onError(if (language == AppLanguage.BN) "কোনো কথা শনাক্ত করা যায়নি।" else "No speech detected.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    if (text.isNotEmpty()) {
                        onPartialResult(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _isListening.value = true
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            Log.e(TAG, "SpeechRecognizer error", e)
            onError(e.localizedMessage ?: "Failed to start voice input.")
        }
    }

    fun stopListening() {
        _isListening.value = false
        _voiceLevel.value = 0f
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    fun speak(messageId: String, markdownText: String, preferredLanguage: AppLanguage): Boolean {
        if (!ttsReady || tts == null) return false
        if (_speakingMessageId.value == messageId) {
            stopSpeaking()
            return false
        }

        val cleanText = stripMarkdownForSpeech(markdownText)
        if (cleanText.isBlank()) return false

        // Detect Bengali characters if present, otherwise use preferred language
        val hasBengali = cleanText.any { it in '\u0980'..'\u09FF' }
        val locale = if (hasBengali || preferredLanguage == AppLanguage.BN) {
            Locale.forLanguageTag("bn-BD")
        } else {
            Locale.US
        }

        val langStatus = tts?.setLanguage(locale)
        if (langStatus == TextToSpeech.LANG_MISSING_DATA || langStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }

        _speakingMessageId.value = messageId
        val result = tts?.speak(cleanText.take(3500), TextToSpeech.QUEUE_FLUSH, null, messageId)
        if (result != TextToSpeech.SUCCESS) {
            _speakingMessageId.value = null
            return false
        }
        return true
    }

    fun stopSpeaking() {
        _speakingMessageId.value = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
        }
    }

    private fun stripMarkdownForSpeech(input: String): String {
        return input
            .replace(Regex("""\[\[(?:MEMORY|COMPOSIO_ACTION):[^\]]*\]\]"""), " ")
            .replace(Regex("```[\\s\\S]*?```"), " Code block omitted. ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("\\*\\*([^*]*)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]*)\\*"), "$1")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("^>\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
