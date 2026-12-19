package com.companionai.app

import com.companionai.app.brain.LlmRouter
import com.companionai.app.core.interfaces.LlmClient
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.data.local.PersonaEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmRouterFallbackTest {

    private val testPersona = PersonaEntity(
        id = "rina_jutek",
        displayName = "Rina",
        roleLabel = "Host",
        systemPrompt = "Kamu Rina."
    )

    private class FakeLlmClient(
        override val provider: LlmProviderType,
        private val responder: suspend () -> Result<String>
    ) : LlmClient {
        var callCount = 0

        override suspend fun generate(
            apiKey: String,
            systemPrompt: String,
            conversationContext: String,
            userMessage: String
        ): Result<String> {
            callCount++
            return responder()
        }

        override suspend fun testConnection(apiKey: String): Result<String> = responder()
    }

    @Test
    fun fallsBackToGeminiWhenCerebrasReturns429() = runBlocking {
        val cerebras = FakeLlmClient(LlmProviderType.CEREBRAS) {
            Result.failure(IllegalStateException("HTTP 429: Rate limit exceeded"))
        }
        val gemini = FakeLlmClient(LlmProviderType.GEMINI) {
            Result.success("""{"persona_id":"rina_jutek","emotion":"happy","emotion_intensity":0.8,"gesture":"wave","reply_text":"Halo dari Gemini!","tts_style":"ceria"}""")
        }
        val logs = mutableListOf<String>()

        val router = LlmRouter(
            clients = listOf(cerebras, gemini),
            apiKeyLookup = { "dummy-key" },
            diagnosticLogger = { src, msg, _ -> logs.add("$src:$msg") }
        )

        val outcome = router.route(
            persona = testPersona,
            providerOrder = listOf(LlmProviderType.CEREBRAS, LlmProviderType.GEMINI),
            conversationContext = "",
            userMessage = "Halo"
        )

        assertEquals(LlmProviderType.GEMINI, outcome.usedProvider)
        assertTrue(outcome.fallbackUsed)
        assertEquals("Halo dari Gemini!", outcome.response.replyText)
        assertEquals(1, cerebras.callCount)
        assertEquals(1, gemini.callCount)
        assertTrue(logs.any { it.contains("429") })
    }

    @Test
    fun fallsBackWhenPrimaryProviderTimesOut() = runBlocking {
        val slowPrimary = FakeLlmClient(LlmProviderType.CEREBRAS) {
            delay(7000L)
            Result.success("""{"reply_text":"terlambat"}""")
        }
        val fastBackup = FakeLlmClient(LlmProviderType.GROQ) {
            Result.success("""{"persona_id":"rina_jutek","emotion":"neutral","emotion_intensity":0.5,"gesture":"none","reply_text":"Balasan cepat dari Groq.","tts_style":"santai"}""")
        }

        val router = LlmRouter(
            clients = listOf(slowPrimary, fastBackup),
            apiKeyLookup = { "dummy-key" },
            diagnosticLogger = { _, _, _ -> },
            timeoutMs = 200L
        )

        val outcome = router.route(
            persona = testPersona,
            providerOrder = listOf(LlmProviderType.CEREBRAS, LlmProviderType.GROQ),
            conversationContext = "",
            userMessage = "Tes timeout"
        )

        assertEquals(LlmProviderType.GROQ, outcome.usedProvider)
        assertTrue(outcome.fallbackUsed)
        assertEquals("Balasan cepat dari Groq.", outcome.response.replyText)
    }

    @Test
    fun returnsSafeFailsafeWhenAllProvidersFail() = runBlocking {
        val c1 = FakeLlmClient(LlmProviderType.CEREBRAS) { Result.failure(RuntimeException("500")) }
        val c2 = FakeLlmClient(LlmProviderType.GEMINI) { Result.failure(RuntimeException("503")) }

        val router = LlmRouter(
            clients = listOf(c1, c2),
            apiKeyLookup = { "dummy-key" },
            diagnosticLogger = { _, _, _ -> }
        )

        val outcome = router.route(
            persona = testPersona,
            providerOrder = listOf(LlmProviderType.CEREBRAS, LlmProviderType.GEMINI),
            conversationContext = "",
            userMessage = "Halo"
        )

        assertNull(outcome.usedProvider)
        assertTrue(outcome.fallbackUsed)
        assertEquals("surprised", outcome.response.emotion)
        assertTrue(outcome.response.replyText.isNotBlank())
    }

    @Test
    fun skipsProviderWithBlankApiKey() = runBlocking {
        val cerebras = FakeLlmClient(LlmProviderType.CEREBRAS) {
            Result.success("""{"reply_text":"seharusnya dilewati"}""")
        }
        val gemini = FakeLlmClient(LlmProviderType.GEMINI) {
            Result.success("""{"persona_id":"rina_jutek","emotion":"happy","emotion_intensity":0.6,"gesture":"nod","reply_text":"Pakai Gemini.","tts_style":"santai"}""")
        }

        val router = LlmRouter(
            clients = listOf(cerebras, gemini),
            apiKeyLookup = { provider -> if (provider == LlmProviderType.GEMINI) "valid-key" else "" },
            diagnosticLogger = { _, _, _ -> }
        )

        val outcome = router.route(
            persona = testPersona,
            providerOrder = listOf(LlmProviderType.CEREBRAS, LlmProviderType.GEMINI),
            conversationContext = "",
            userMessage = "Halo"
        )

        assertEquals(0, cerebras.callCount)
        assertEquals(1, gemini.callCount)
        assertEquals(LlmProviderType.GEMINI, outcome.usedProvider)
        assertFalse(outcome.response.replyText.isBlank())
    }
}
