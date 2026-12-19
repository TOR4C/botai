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
    clients: List<LlmClient>,
    private val apiKeyLookup: (LlmProviderType) -> String,
    private val diagnosticLogger: (source: String, message: String, isError: Boolean) -> Unit,
    private val timeoutMs: Long = 5500L
) {
    constructor(
        clients: List<LlmClient>,
        keyStore: SecureKeyStore,
        repository: CompanionRepository
    ) : this(
        clients = clients,
        apiKeyLookup = { provider -> keyStore.getApiKey(provider) },
        diagnosticLogger = { src, msg, isErr -> repository.logDiagnostic(src, msg, isErr) },
        timeoutMs = 5500L
    )

    private val clientMap = clients.associateBy { it.provider }

    suspend fun route(
        persona: PersonaEntity,
        providerOrder: List<LlmProviderType>,
        conversationContext: String,
        userMessage: String,
        otherPersonas: List<PersonaEntity> = emptyList()
    ): RouterOutcome {
        val systemPrompt = PersonaPromptBuilder.buildSystemPrompt(persona, otherPersonas)
        val errors = mutableListOf<String>()

        for ((index, provider) in providerOrder.withIndex()) {
            val apiKey = apiKeyLookup(provider)
            if (apiKey.isBlank()) continue
            val client = clientMap[provider] ?: continue

            val attempt = runCatching {
                withTimeout(timeoutMs) {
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
                    diagnosticLogger("LlmRouter", "Fallback aktif ke ${provider.displayName}", false)
                }
                return RouterOutcome(
                    response = parsed,
                    usedProvider = provider,
                    fallbackUsed = index > 0
                )
            } else {
                val errMsg = attempt.exceptionOrNull()?.message ?: "unknown error"
                errors.add("${provider.displayName}: $errMsg")
                diagnosticLogger(provider.displayName, errMsg.take(120), true)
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
            withTimeout(12000L) {
                client.testConnection(apiKey).getOrThrow()
            }
        }
    }

}
