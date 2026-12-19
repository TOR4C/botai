package com.companionai.app.voice

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.companionai.app.core.model.AudioFrameMetrics
import com.companionai.app.core.model.VisemeWeights
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Custom Media3 BaseAudioProcessor that taps PCM16 samples in real-time
 * (no OS RECORD_AUDIO permission required) and computes RMS openness plus
 * lightweight 3-band spectral viseme weights for VRM/Rive lip-sync.
 */
@OptIn(UnstableApi::class)
class LipSyncAudioProcessor : BaseAudioProcessor() {

    private val _frames = MutableSharedFlow<AudioFrameMetrics>(extraBufferCapacity = 32)
    val frames: SharedFlow<AudioFrameMetrics> = _frames.asSharedFlow()

    @Volatile
    var gain: Float = 1.6f

    @Volatile
    var noiseThreshold: Float = 0.03f

    private var smoothedOpenness = 0f
    private var lastEmitNs = 0L
    private var channelCount = 1
    private val minEmitIntervalNs = 16_000_000L // ~60 Hz cap

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        analyzePcm16(inputBuffer)

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    private fun analyzePcm16(buffer: ByteBuffer) {
        val now = System.nanoTime()
        if (now - lastEmitNs < minEmitIntervalNs) return

        val origOrder = buffer.order()
        buffer.order(ByteOrder.LITTLE_ENDIAN)

        val start = buffer.position()
        val end = buffer.limit()
        val strideBytes = 2 * channelCount
        if (strideBytes <= 0 || end - start < strideBytes) {
            buffer.order(origOrder)
            return
        }

        var sumSq = 0.0
        var lowEnergy = 0.0
        var midEnergy = 0.0
        var highEnergy = 0.0
        var prev = 0f
        var prev2 = 0f
        var sampleCount = 0

        var i = start
        while (i + 1 < end) {
            val sample = buffer.getShort(i) / 32768f
            sumSq += sample * sample

            // Lightweight 3-band approximation via moving average & first/second difference
            val lp = (sample + prev + prev2) / 3f
            val hp = sample - prev
            val bp = sample - lp - hp * 0.5f

            lowEnergy += abs(lp)
            midEnergy += abs(bp)
            highEnergy += abs(hp)

            prev2 = prev
            prev = sample
            sampleCount++
            i += strideBytes
        }

        buffer.order(origOrder)
        if (sampleCount == 0) return

        val rms = sqrt(sumSq / sampleCount).toFloat()
        val gated = if (rms < noiseThreshold) 0f else ((rms - noiseThreshold) * gain * 2.2f).coerceIn(0f, 1f)
        smoothedOpenness = smoothedOpenness * 0.55f + gated * 0.45f

        val totalBand = (lowEnergy + midEnergy + highEnergy).toFloat().coerceAtLeast(1e-4f)
        val low = (lowEnergy / totalBand).toFloat()
        val mid = (midEnergy / totalBand).toFloat()
        val high = (highEnergy / totalBand).toFloat()

        val o = smoothedOpenness
        val visemes = if (o < 0.02f) {
            VisemeWeights()
        } else {
            VisemeWeights(
                aa = (o * (mid * 1.15f + low * 0.45f)).coerceIn(0f, 1f),
                ih = (o * (high * 1.10f)).coerceIn(0f, 1f),
                ou = (o * (low * 1.25f)).coerceIn(0f, 1f),
                ee = (o * (mid * 0.70f + high * 0.55f)).coerceIn(0f, 1f),
                oh = (o * (low * 0.90f + mid * 0.40f)).coerceIn(0f, 1f)
            )
        }

        lastEmitNs = now
        _frames.tryEmit(AudioFrameMetrics(openness = o, visemes = visemes))
    }

    override fun onReset() {
        smoothedOpenness = 0f
        _frames.tryEmit(AudioFrameMetrics(0f, VisemeWeights()))
    }
}
