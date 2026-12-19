package com.companionai.app.brain

import com.companionai.app.core.interfaces.LlmClient
import com.companionai.app.core.interfaces.RouterOutcome
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.core.model.LlmResponse
import com.companionai.app.data.local.PersonaEntity
import com.companionai.app.data.repository.CompanionRepository
import com.companionai.app.data.security.SecureKeyStore
import kotlinx.coroutines.withTimeout

class LlmRouter(
    private val clients: List<LlmClient>,
    private val keyStore: SecureKeyStore,
    private val repository: CompanionRepository
) {
    private val clientMap = clients.associateBy { it.provider }

    suspend fun route(
        persona: PersonaEntity,
        providerOrder: List<LlmProviderType>,
        conversationContext: String,
        userMessage: String
    ): RouterOutcome {
        val systemPrompt = buildPersonaSystemPrompt(persona)
        val errors = mutableListOf<String>()

        for ((index, provider) in providerOrder.withIndex()) {
            val apiKey = keyStore.getApiKey(provider)
            if (apiKey.isBlank()) continue
            val client = clientMap[provider] ?: continue

            val attempt = runCatching {
                withTimeout(5500L) {
                    client.generate(
                        apiKey = apiKey,
                        systemPrompt = systemPrompt,
                        conversationContext = conversationContext,
                        userMessage = userMessage
                    ).getOrThrow()
                }
            }

            if (attempt.isSuccess) {
                val rawText = attempt.getOrThrow()
                val parsed = JsonSanitizer.parseOrFallback(rawText, persona.id)
                if (index > 0) {
                    repository.logDiagnostic(
                        source = "LlmRouter",
                        message = "Fallback aktif ke ${provider.displayName}",
                        isError = false
                    )
                }
                return RouterOutcome(
                    response = parsed,
                    usedProvider = provider,
                    fallbackUsed = index > 0
                )
            } else {
                val errMsg = attempt.exceptionOrNull()?.message ?: "unknown error"
                errors.add("${provider.displayName}: $errMsg")
                repository.logDiagnostic(
                    source = provider.displayName,
                    message = errMsg.take(120),
                    isError = true
                )
            }
        }

        val fallbackText = if (errors.isEmpty()) {
            "API key belum diatur. Buka tab Setelan untuk memasukkan kunci gratis Cerebras atau Gemini."
        } else {
            "Koneksi LLM sedang penuh nih, coba sapa lagi sebentar lagi ya."
        }

        return RouterOutcome(
            response = LlmResponse(
                personaId = persona.id,
                emotion = if (errors.isEmpty()) "thinking" else "surprised",
                emotionIntensity = 0.65f,
                gesture = "tilt_head",
                replyText = fallbackText,
                ttsStyle = persona.defaultSpeechStyle
            ),
            usedProvider = null,
            fallbackUsed = true
        )
    }

    suspend fun testProvider(provider: LlmProviderType, apiKey: String): Result<String> {
        val client = clientMap[provider] ?: return Result.failure(IllegalStateException("Client tidak tersedia"))
        return runCatching {
            withTimeout(7000L) {
                client.testConnection(apiKey).getOrThrow()
            }
        }
    }

    private fun buildPersonaSystemPrompt(persona: PersonaEntity): String = buildString {
        appendLine(persona.systemPrompt)
        appendLine("Aturan keras:")
        appendLine("- Maksimal ${persona.maxSentences} kalimat utuh dalam bahasa Indonesia.")
        appendLine("- Dilarang memakai emoji atau singkatan chat.")
        if (persona.forbiddenWords.isNotBlank()) {
            appendLine("- Hindari kata-kata berikut: ${persona.forbiddenWords}.")
        }
        appendLine("- Wajib balas HANYA dalam format JSON valid dengan skema:")
        appendLine(
            """{"persona_id":"${persona.id}","emotion":"neutral|happy|annoyed|surprised|sad|thinking","emotion_intensity":0.0,"gesture":"none|nod|shake_head|tilt_head|wave","reply_text":"...","tts_style":"..."}"""
        )
    }
}
