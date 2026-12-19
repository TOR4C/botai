package com.companionai.app.input

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.companionai.app.core.interfaces.MessageSource
import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.MessageType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class SttMessageSource(private val context: Context) : MessageSource {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private val _messages = MutableSharedFlow<IncomingMessage>(extraBufferCapacity = 16)
    override val messages: Flow<IncomingMessage> = _messages.asSharedFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    override suspend fun start() {
        startListening()
    }

    override suspend fun stop() {
        stopListening()
    }

    fun startListening(senderName: String = "Host") {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _lastError.value = "SpeechRecognizer tidak tersedia di perangkat ini."
                return@post
            }
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            }
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _lastError.value = null
                    _partialText.value = ""
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _partialText.value = ""
                    _lastError.value = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Masalah rekaman audio"
                        SpeechRecognizer.ERROR_NO_MATCH -> "Suara tidak dikenali"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan"
                        else -> "STT error ($error)"
                    }
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    _partialText.value = ""
                    if (best.isNotEmpty()) {
                        _messages.tryEmit(
                            IncomingMessage(
                                id = UUID.randomUUID().toString(),
                                senderName = senderName,
                                content = best,
                                type = MessageType.VOICE,
                                priority = 5,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    _partialText.value = matches?.firstOrNull().orEmpty()
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer?.startListening(intent)
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            _isListening.value = false
        }
    }

    fun release() {
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
            _isListening.value = false
        }
    }
}
