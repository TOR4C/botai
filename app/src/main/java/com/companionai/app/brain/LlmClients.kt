package com.companionai.app.brain

import com.companionai.app.core.interfaces.LlmClient
import com.companionai.app.core.model.LlmProviderType
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class OpenAiCompatibleLlmClient(
    private val httpClient: HttpClient,
    override val provider: LlmProviderType,
    private val endpointUrl: String,
    private val modelId: String,
    private val extraHeaders: Map<String, String> = emptyMap()
) : LlmClient {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun generate(
        apiKey: String,
        systemPrompt: String,
        conversationContext: String,
        userMessage: String
    ): Result<String> = runCatching {
        require(apiKey.isNotBlank()) { "API key ${provider.displayName} belum diisi" }

        val payload = buildJsonObject {
            put("model", modelId)
            put("temperature", 0.7)
            put("max_tokens", 280)
            put(
                "messages",
                buildJsonArray {
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    if (conversationContext.isNotBlank()) {
                        add(buildJsonObject {
                            put("role", "system")
                            put("content", "Riwayat percakapan terakhir:\n$conversationContext")
                        })
                    }
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", userMessage)
                    })
                }
            )
        }

        val response = httpClient.post(endpointUrl) {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            extraHeaders.forEach { (k, v) -> header(k, v) }
            setBody(payload.toString())
        }

        val rawBody = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val apiError = runCatching {
                json.parseToJsonElement(rawBody).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
            }.getOrNull()
            error("HTTP ${response.status.value}: ${(apiError ?: rawBody).take(160)}")
        }

        val root = json.parseToJsonElement(rawBody).jsonObject
        val messageObj = root["choices"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")?.jsonObject
        val content = messageObj?.get("content")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: error("Respons kosong dari ${provider.displayName} ($modelId)")
        content
    }

    override suspend fun testConnection(apiKey: String): Result<String> =
        generate(
            apiKey = apiKey,
            systemPrompt = "Jawab singkat satu kata: OK",
            conversationContext = "",
            userMessage = "Tes koneksi"
        ).map { "${provider.displayName} terhubung ($modelId)" }
}

class GeminiLlmClient(
    private val httpClient: HttpClient,
    private val modelId: String = "gemini-2.0-flash-lite"
) : LlmClient {

    override val provider: LlmProviderType = LlmProviderType.GEMINI
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun generate(
        apiKey: String,
        systemPrompt: String,
        conversationContext: String,
        userMessage: String
    ): Result<String> = runCatching {
        require(apiKey.isNotBlank()) { "API key Gemini belum diisi" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"

        val fullPrompt = buildString {
            appendLine(systemPrompt)
            if (conversationContext.isNotBlank()) {
                appendLine("\nRiwayat percakapan terakhir:")
                appendLine(conversationContext)
            }
            appendLine("\nPesan masuk:")
            append(userMessage)
        }

        val payload = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(buildJsonObject {
                        put("role", "user")
                        put(
                            "parts",
                            buildJsonArray {
                                add(buildJsonObject { put("text", fullPrompt) })
                            }
                        )
                    })
                }
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 300)
                    put("responseMimeType", "application/json")
                }
            )
        }

        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            setBody(payload.toString())
        }

        val rawBody = response.bodyAsText()
        if (!response.status.isSuccess()) {
            error("HTTP ${response.status.value}: ${rawBody.take(140)}")
        }

        val root = json.parseToJsonElement(rawBody).jsonObject
        val parts = root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
        val text = parts?.firstNotNullOfOrNull { part ->
            val partObject = part.jsonObject
            if (partObject["thought"]?.jsonPrimitive?.content == "true") {
                null
            } else {
                partObject["text"]?.jsonPrimitive?.contentOrNull
            }
        }
            ?: error("Respons kosong dari Gemini")
        text
    }

    override suspend fun testConnection(apiKey: String): Result<String> =
        generate(
            apiKey = apiKey,
            systemPrompt = "Kembalikan JSON {\"ok\":true}",
            conversationContext = "",
            userMessage = "Tes koneksi"
        ).map { "Gemini terhubung ($modelId)" }
}
