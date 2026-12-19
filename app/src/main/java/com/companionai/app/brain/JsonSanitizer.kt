package com.companionai.app.brain

import com.companionai.app.core.model.LlmResponse
import kotlinx.serialization.json.Json

object JsonSanitizer {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseOrFallback(raw: String, fallbackPersonaId: String): LlmResponse {
        val trimmed = stripThinkingBlocks(raw.trim())
        if (trimmed.isEmpty()) {
            return LlmResponse(
                personaId = fallbackPersonaId,
                emotion = "neutral",
                emotionIntensity = 0.5f,
                gesture = "none",
                replyText = "Sebentar, aku agak blank nih.",
                ttsStyle = "santai"
            )
        }

        val candidates = buildList {
            add(trimmed)
            stripCodeFences(trimmed)?.let { add(it) }
            extractFirstJsonObject(trimmed)?.let { add(it) }
        }

        for (candidate in candidates) {
            val parsed = runCatching { json.decodeFromString<LlmResponse>(candidate) }.getOrNull()
            if (parsed != null && parsed.replyText.isNotBlank()) {
                return parsed.copy(
                    personaId = parsed.personaId.ifBlank { fallbackPersonaId },
                    emotionIntensity = parsed.emotionIntensity.coerceIn(0f, 1f),
                    replyText = cleanSpeechText(parsed.replyText)
                )
            }
        }

        val plainFallback = cleanSpeechText(
            trimmed
                .replace(Regex("```[a-zA-Z]*"), "")
                .replace("```", "")
                .replace(Regex("\\{.*\\}", RegexOption.DOT_MATCHES_ALL), "")
                .ifBlank { trimmed }
        ).take(240)

        return LlmResponse(
            personaId = fallbackPersonaId,
            emotion = "neutral",
            emotionIntensity = 0.5f,
            gesture = "none",
            replyText = plainFallback.ifBlank { "Oke, aku denger kok." },
            ttsStyle = "santai dan natural"
        )
    }

    private fun stripCodeFences(text: String): String? {
        val match = Regex("```(?:json)?\\s*([\\s\\S]*?)\\s*```", RegexOption.IGNORE_CASE).find(text)
        return match?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractFirstJsonObject(text: String): String? {
        val start = text.indexOf('{')
        if (start == -1) return null
        var depth = 0
        var inString = false
        var escape = false
        for (i in start until text.length) {
            val ch = text[i]
            if (escape) {
                escape = false
                continue
            }
            if (ch == '\\') {
                escape = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') depth++
                if (ch == '}') {
                    depth--
                    if (depth == 0) {
                        return text.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun cleanSpeechText(input: String): String {
        return stripThinkingBlocks(input)
            .replace(Regex("[*_`~#]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun stripThinkingBlocks(text: String): String =
        text
            .replace(Regex("<think\\b[^>]*>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("</?think\\b[^>]*>", RegexOption.IGNORE_CASE), "")
}
