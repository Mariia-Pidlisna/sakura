package com.example.ui.audio

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Stable
class SakuraTtsController(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    var speakingKey by mutableStateOf<String?>(null)
        private set
    var isReady by mutableStateOf(false)
        private set
    var speechRate by mutableFloatStateOf(0.95f)
        private set

    private var tts: TextToSpeech? = null
    private var activeOnDoneKey: String? = null
    private var activeOnDone: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val langResult = engine.setLanguage(Locale.US)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.ENGLISH)
                }
                engine.setSpeechRate(speechRate)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { speakingKey = utteranceId }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (speakingKey == utteranceId) {
                                speakingKey = null
                            }
                            if (activeOnDoneKey == utteranceId) {
                                val callback = activeOnDone
                                activeOnDoneKey = null
                                activeOnDone = null
                                callback?.invoke()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            if (speakingKey == utteranceId) speakingKey = null
                            if (activeOnDoneKey == utteranceId) {
                                activeOnDoneKey = null
                                activeOnDone = null
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post {
                            if (speakingKey == utteranceId) speakingKey = null
                            if (activeOnDoneKey == utteranceId) {
                                activeOnDoneKey = null
                                activeOnDone = null
                            }
                        }
                    }
                })
                mainHandler.post { isReady = true }
            }
        }
    }

    fun setRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.4f)
        speechRate = clamped
        tts?.setSpeechRate(clamped)
    }

    fun speak(
        key: String,
        text: String,
        allowToggleStop: Boolean = true,
        onDone: (() -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val engine = tts ?: return
        if (allowToggleStop && speakingKey == key) {
            stop()
            return
        }
        activeOnDoneKey = key
        activeOnDone = onDone
        speakingKey = key
        engine.setSpeechRate(speechRate)
        val params = Bundle()
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, params, key)
    }

    fun stop() {
        activeOnDoneKey = null
        activeOnDone = null
        tts?.stop()
        speakingKey = null
    }

    fun release() {
        activeOnDoneKey = null
        activeOnDone = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        speakingKey = null
        isReady = false
    }
}

@Composable
fun rememberSakuraTtsController(): SakuraTtsController {
    val context = LocalContext.current
    val controller = remember(context) { SakuraTtsController(context) }
    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }
    return controller
}
