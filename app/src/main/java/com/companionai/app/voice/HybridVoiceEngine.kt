package com.companionai.app.voice

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.companionai.app.core.interfaces.VoiceEngine
import com.companionai.app.core.model.AudioFrameMetrics
import com.companionai.app.core.model.TtsMode
import com.companionai.app.core.model.VisemeWeights
import com.companionai.app.data.local.PersonaEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

@OptIn(UnstableApi::class)
class HybridVoiceEngine(
    private val context: Context,
    private val geminiTtsClient: GeminiTtsClient,
    private val androidTtsFallback: AndroidTtsFallback,
    val lipSyncProcessor: LipSyncAudioProcessor,
    private val edgeTtsClient: EdgeTtsClient? = null
) : VoiceEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var exoPlayer: ExoPlayer? = null

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: Flow<Boolean> = _isSpeaking.asStateFlow()

    override val lipSyncFrames: Flow<AudioFrameMetrics> = lipSyncProcessor.frames

    private fun getOrCreatePlayer(): ExoPlayer {
        exoPlayer?.let { return it }

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                ctx: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(ctx)
                    .setAudioProcessors(arrayOf(lipSyncProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true
            )
            .build()
        exoPlayer = player
        return player
    }

    fun updateCalibration(gain: Float, threshold: Float) {
        lipSyncProcessor.gain = gain
        lipSyncProcessor.noiseThreshold = threshold
    }

    override suspend fun speak(
        text: String,
        style: String,
        persona: PersonaEntity,
        ttsMode: TtsMode,
        geminiApiKey: String
    ): Result<Unit> = runCatching {
        val audioFile: File = when (ttsMode) {
            TtsMode.GEMINI_ONLY -> {
                withTimeout(8000L) {
                    geminiTtsClient.synthesizeToWav(geminiApiKey, text, style, persona.ttsVoiceId)
                        .getOrThrow()
                }
            }

            TtsMode.EDGE_FREE -> {
                synthesizeFreeEdge(text, persona)
            }

            TtsMode.FALLBACK_ONLY -> {
                androidTtsFallback.synthesizeToFile(
                    text,
                    persona.fallbackPitch,
                    persona.fallbackSpeed
                ).getOrThrow()
            }

            TtsMode.HYBRID_AUTO -> {
                val edgeAttempt = runCatching {
                    synthesizeFreeEdge(text, persona)
                }
                if (edgeAttempt.isSuccess) {
                    edgeAttempt.getOrThrow()
                } else if (geminiApiKey.isNotBlank()) {
                    runCatching {
                        withTimeout(7500L) {
                            geminiTtsClient.synthesizeToWav(geminiApiKey, text, style, persona.ttsVoiceId)
                                .getOrThrow()
                        }
                    }.getOrElse {
                        androidTtsFallback.synthesizeToFile(
                            text,
                            persona.fallbackPitch,
                            persona.fallbackSpeed
                        ).getOrThrow()
                    }
                } else {
                    androidTtsFallback.synthesizeToFile(
                        text,
                        persona.fallbackPitch,
                        persona.fallbackSpeed
                    ).getOrThrow()
                }
            }
        }

        try {
            playFile(audioFile)
        } finally {
            if (audioFile.absolutePath.startsWith(context.cacheDir.absolutePath)) {
                runCatching { audioFile.delete() }
            }
        }
    }

    private suspend fun synthesizeFreeEdge(text: String, persona: PersonaEntity): File =
        edgeTtsClient?.synthesizeToMp3(
            text = text,
            voiceId = persona.ttsVoiceId,
            pitch = persona.fallbackPitch,
            speechRate = persona.fallbackSpeed
        )?.getOrThrow()
            ?: throw IllegalStateException("Edge-TTS tidak tersedia")

    override suspend fun playLocalCache(filePath: String): Result<Unit> = runCatching {
        val uri = if (filePath.startsWith("content://") || filePath.startsWith("file://")) {
            Uri.parse(filePath)
        } else {
            val file = File(filePath)
            require(file.exists()) { "File audio cache tidak ditemukan: $filePath" }
            Uri.fromFile(file)
        }
        playUri(uri)
    }

    private suspend fun playFile(file: File) = playUri(Uri.fromFile(file))

    private suspend fun playUri(uri: Uri) {
        val finished = CompletableDeferred<Unit>()
        withContext(Dispatchers.Main) {
            val player = getOrCreatePlayer()
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                        _isSpeaking.value = false
                        player.removeListener(this)
                        if (!finished.isCompleted) finished.complete(Unit)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    _isSpeaking.value = false
                    player.removeListener(this)
                    if (!finished.isCompleted) finished.completeExceptionally(error)
                }
            }
            player.addListener(listener)
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            _isSpeaking.value = true
            player.play()
        }
        finished.await()
    }

    override fun stop() {
        mainHandler.post {
            runCatching {
                exoPlayer?.stop()
                _isSpeaking.value = false
            }
        }
    }

    override fun release() {
        mainHandler.post {
            runCatching {
                exoPlayer?.release()
                exoPlayer = null
                _isSpeaking.value = false
            }
        }
        androidTtsFallback.release()
    }
}
