package com.companionai.app.voice

import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Lightweight Edge-TTS WebSocket client using OkHttp (zero extra dependencies).
 * Synthesizes Indonesian neural voices (e.g. id-ID-GadisNeural / id-ID-ArdiNeural)
 * to a cached MP3 file so it flows straight through ExoPlayer + LipSyncAudioProcessor.
 */
class EdgeTtsClient(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .readTimeout(12, TimeUnit.SECONDS)
        .connectTimeout(6, TimeUnit.SECONDS)
        .build()
) {
    private val trustedToken = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
    private val wsUrl =
        "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken=$trustedToken"

    suspend fun synthesizeToMp3(
        text: String,
        voiceId: String,
        pitch: Float = 1.0f,
        speechRate: Float = 1.0f
    ): Result<File> = runCatching {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Teks Edge-TTS kosong" }

        val resolvedVoice = resolveEdgeVoice(voiceId)
        val ratePercent = (((speechRate.coerceIn(0.6f, 1.5f)) - 1.0f) * 100f).toInt()
        val rateAttr = if (ratePercent >= 0) "+${ratePercent}%" else "${ratePercent}%"
        val pitchHz = (((pitch.coerceIn(0.6f, 1.5f)) - 1.0f) * 20f).toInt()
        val pitchAttr = if (pitchHz >= 0) "+${pitchHz}Hz" else "${pitchHz}Hz"

        val requestId = UUID.randomUUID().toString().replace("-", "")
        val connectionId = UUID.randomUUID().toString().replace("-", "")
        val done = CompletableDeferred<ByteArray>()
        val audioStream = ByteArrayOutputStream()

        val url = "$wsUrl&ConnectionId=$connectionId&Sec-MS-GEC=${createSecMsGec()}&Sec-MS-GEC-Version=1-130.0.2849.68"
        val request = Request.Builder()
            .url(url)
            .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
            .build()

        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val configMsg = buildString {
                    append("Content-Type:application/json; charset=utf-8\r\n")
                    append("Path:speech.config\r\n\r\n")
                    append("""{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}""")
                }
                webSocket.send(configMsg)

                val escapedText = escapeXml(cleaned)
                val ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='id-ID'>" +
                    "<voice name='$resolvedVoice'>" +
                    "<prosody pitch='$pitchAttr' rate='$rateAttr'>$escapedText</prosody>" +
                    "</voice></speak>"

                val ssmlMsg = buildString {
                    append("X-RequestId:$requestId\r\n")
                    append("Content-Type:application/ssml+xml\r\n")
                    append("Path:ssml\r\n\r\n")
                    append(ssml)
                }
                webSocket.send(ssmlMsg)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("Path:turn.end")) {
                    webSocket.close(1000, "done")
                    if (!done.isCompleted) done.complete(audioStream.toByteArray())
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val raw = bytes.toByteArray()
                if (raw.size < 2) return
                val headerLen = ((raw[0].toInt() and 0xFF) shl 8) or (raw[1].toInt() and 0xFF)
                val audioOffset = 2 + headerLen
                if (audioOffset < raw.size) {
                    val headerStr = String(raw, 2, headerLen.coerceAtMost(raw.size - 2), Charsets.UTF_8)
                    if (headerStr.contains("Path:audio")) {
                        audioStream.write(raw, audioOffset, raw.size - audioOffset)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!done.isCompleted) done.completeExceptionally(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!done.isCompleted) {
                    val data = audioStream.toByteArray()
                    if (data.isNotEmpty()) {
                        done.complete(data)
                    } else {
                        done.completeExceptionally(IllegalStateException("Edge-TTS ditutup tanpa audio ($code)"))
                    }
                }
            }
        })

        val mp3Bytes = try {
            withTimeout(9000L) { done.await() }
        } catch (t: Throwable) {
            ws.cancel()
            throw t
        }

        check(mp3Bytes.isNotEmpty()) { "Audio MP3 dari Edge-TTS kosong" }
        val outFile = File(context.cacheDir, "tts_edge_${System.currentTimeMillis()}.mp3")
        FileOutputStream(outFile).use { it.write(mp3Bytes) }
        outFile
    }

    private fun resolveEdgeVoice(voiceHint: String): String = Companion.resolveEdgeVoice(voiceHint)

    private fun createSecMsGec(): String {
        val windowsEpochSeconds = System.currentTimeMillis() / 1000L + 11_644_473_600L
        val roundedTicks = (windowsEpochSeconds / 300L) * 300L * 10_000_000L
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$roundedTicks$trustedToken".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02X".format(it) }
    }

    private fun escapeXml(input: String): String =
        input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    companion object {
        fun resolveEdgeVoice(voiceHint: String): String {
            val lower = voiceHint.trim().lowercase()
            return when {
                lower.startsWith("id-id-") -> voiceHint.trim()
                lower in listOf("puck", "charon", "fenrir", "orus", "ardi") -> "id-ID-ArdiNeural"
                else -> "id-ID-GadisNeural"
            }
        }
    }
}
