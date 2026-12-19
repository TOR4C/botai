package com.companionai.app.voice

import android.content.Context
import android.util.Base64
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GeminiTtsClient(
    private val context: Context,
    private val httpClient: HttpClient
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun synthesizeToWav(
        apiKey: String,
        text: String,
        styleInstruction: String,
        voiceName: String
    ): Result<File> = runCatching {
        require(apiKey.isNotBlank()) { "Gemini API key kosong" }

        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-tts:generateContent?key=$apiKey"

        val promptText = if (styleInstruction.isNotBlank()) {
            "Bacakan kalimat berikut dengan gaya: $styleInstruction.\nTeks: $text"
        } else {
            text
        }

        val payload = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(buildJsonObject {
                        put(
                            "parts",
                            buildJsonArray {
                                add(buildJsonObject { put("text", promptText) })
                            }
                        )
                    })
                }
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put(
                        "responseModalities",
                        buildJsonArray {
                            add(kotlinx.serialization.json.JsonPrimitive("AUDIO"))
                        }
                    )
                    put(
                        "speechConfig",
                        buildJsonObject {
                            put(
                                "voiceConfig",
                                buildJsonObject {
                                    put(
                                        "prebuiltVoiceConfig",
                                        buildJsonObject {
                                            put("voiceName", resolveGeminiVoice(voiceName))
                                        }
                                    )
                                }
                            )
                        }
                    )
                }
            )
        }

        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            setBody(payload.toString())
        }

        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            error("Gemini TTS HTTP ${response.status.value}: ${body.take(120)}")
        }

        val root = json.parseToJsonElement(body).jsonObject
        val inlineData = root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("inlineData")?.jsonObject
            ?: error("Gemini TTS tidak mengembalikan audio inline")

        val base64Audio = inlineData["data"]?.jsonPrimitive?.content
            ?: error("Data audio kosong")
        val pcmBytes = Base64.decode(base64Audio, Base64.DEFAULT)

        val outFile = File(context.cacheDir, "tts_gemini_${System.currentTimeMillis()}.wav")
        writePcm16AsWav(outFile, pcmBytes, sampleRate = 24000, channels = 1)
        outFile
    }

    private fun writePcm16AsWav(file: File, pcmData: ByteArray, sampleRate: Int, channels: Int) {
        val byteRate = sampleRate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + pcmData.size)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * 2).toShort())
        header.putShort(16)
        header.put("data".toByteArray())
        header.putInt(pcmData.size)

        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmData)
        }
    }

    companion object {
        fun resolveGeminiVoice(voiceHint: String): String =
            when (voiceHint.trim().lowercase()) {
                "id-id-gadisneural" -> "Kore"
                "id-id-ardineural" -> "Puck"
                else -> voiceHint.trim().ifBlank { "Kore" }
            }
    }
}
