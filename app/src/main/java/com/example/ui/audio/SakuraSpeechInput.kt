package com.example.ui.audio

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.model.AppLanguage

@Stable
class SakuraSpeechController(
    private val context: Context,
    private val onPartialOrFinalText: (String) -> Unit,
    private val onFinalText: ((String) -> Unit)? = null
) {
    var isListening by mutableStateOf(false)
        private set
    var speechError by mutableStateOf<String?>(null)
        private set

    private var recognizer: SpeechRecognizer? = null

    fun clearError() {
        speechError = null
    }

    fun startListening(language: AppLanguage) {
        speechError = null
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            speechError = if (language == AppLanguage.UK) {
                "Голосове розпізнавання недоступне на цьому пристрої."
            } else {
                "Speech recognition is unavailable on this device."
            }
            return
        }

        if (isListening) {
            stopListening()
            return
        }

        val sr = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { created ->
            recognizer = created
            created.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        speechError = if (language == AppLanguage.UK) {
                            "Не вдалося розпізнати голос. Спробуй ще раз."
                        } else {
                            "Could not recognize speech. Please try again."
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!text.isNullOrBlank()) {
                        onPartialOrFinalText(text)
                        onFinalText?.invoke(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        onPartialOrFinalText(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        isListening = true
        sr.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
        isListening = false
    }

    fun cancelListening() {
        recognizer?.cancel()
        isListening = false
    }

    fun setPermissionDeniedMessage(language: AppLanguage) {
        speechError = if (language == AppLanguage.UK) {
            "Щоб говорити англійською, надай доступ до мікрофона."
        } else {
            "Microphone permission is needed for English voice input."
        }
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
        isListening = false
    }
}

@Composable
fun rememberSakuraSpeechInput(
    language: AppLanguage,
    onResult: (String) -> Unit,
    onFinalResult: ((String) -> Unit)? = null
): Pair<SakuraSpeechController, () -> Unit> {
    val context = LocalContext.current
    val currentLanguage by rememberUpdatedState(language)
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnFinalResult by rememberUpdatedState(onFinalResult)

    val controller = remember(context) {
        SakuraSpeechController(
            context = context,
            onPartialOrFinalText = { recognized -> currentOnResult(recognized) },
            onFinalText = { finalText -> currentOnFinalResult?.invoke(finalText) }
        )
    }

    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            controller.startListening(currentLanguage)
        } else {
            controller.setPermissionDeniedMessage(currentLanguage)
        }
    }

    val onMicClick: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            controller.startListening(currentLanguage)
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    return controller to onMicClick
}
