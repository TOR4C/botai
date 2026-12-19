package com.companionai.app.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

class AndroidTtsFallback(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var initDeferred: CompletableDeferred<Boolean>? = null

    private suspend fun ensureInitialized(): Boolean {
        if (tts != null && initDeferred?.isCompleted == true) {
            return initDeferred?.await() ?: false
        }
        val deferred = CompletableDeferred<Boolean>()
        initDeferred = deferred
        tts = TextToSpeech(context) { status ->
            val ok = status == TextToSpeech.SUCCESS
            if (ok) {
                val idLocale = Locale("id", "ID")
                val res = tts?.setLanguage(idLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.getDefault()
                }
            }
            deferred.complete(ok)
        }
        return deferred.await()
    }

    suspend fun synthesizeToFile(
        text: String,
        pitch: Float,
        speechRate: Float
    ): Result<File> = runCatching {
        val ready = ensureInitialized()
        check(ready) { "Android TextToSpeech gagal diinisialisasi" }
        val engine = tts ?: error("TTS null")
        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))

        val outFile = File(context.cacheDir, "tts_local_${System.currentTimeMillis()}.wav")
        val utteranceId = UUID.randomUUID().toString()

        suspendCancellableCoroutine<File> { cont ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) {
                        cont.resume(outFile)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) {
                        cont.cancel(IllegalStateException("Android TTS synthesize error"))
                    }
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) {
                        cont.cancel(IllegalStateException("Android TTS error code $errorCode"))
                    }
                }
            })

            val result = engine.synthesizeToFile(text, Bundle(), outFile, utteranceId)
            if (result != TextToSpeech.SUCCESS && cont.isActive) {
                cont.cancel(IllegalStateException("synthesizeToFile returned $result"))
            }
        }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        initDeferred = null
    }
}
