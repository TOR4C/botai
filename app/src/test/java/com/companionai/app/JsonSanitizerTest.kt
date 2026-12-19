package com.companionai.app

import com.companionai.app.brain.JsonSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonSanitizerTest {

    @Test
    fun parsesValidJsonObject() {
        val raw = """
            {
              "persona_id": "rina_jutek",
              "emotion": "annoyed",
              "emotion_intensity": 0.75,
              "gesture": "shake_head",
              "reply_text": "Baru muncul udah banyak maunya.",
              "tts_style": "ketus santai"
            }
        """.trimIndent()

        val result = JsonSanitizer.parseOrFallback(raw, "fallback")
        assertEquals("rina_jutek", result.personaId)
        assertEquals("annoyed", result.emotion)
        assertEquals(0.75f, result.emotionIntensity, 0.001f)
        assertEquals("shake_head", result.gesture)
        assertEquals("Baru muncul udah banyak maunya.", result.replyText)
    }

    @Test
    fun stripsMarkdownCodeFence() {
        val raw = """
            Berikut jawabannya:
            ```json
            {"persona_id":"arka_santai","emotion":"happy","emotion_intensity":1.4,"gesture":"wave","reply_text":"Halo semua!","tts_style":"ceria"}
            ```
        """.trimIndent()

        val result = JsonSanitizer.parseOrFallback(raw, "fallback")
        assertEquals("arka_santai", result.personaId)
        assertEquals("happy", result.emotion)
        assertEquals(1.0f, result.emotionIntensity, 0.001f)
        assertEquals("Halo semua!", result.replyText)
    }

    @Test
    fun fallsBackToPlainTextWhenMalformed() {
        val raw = "Halo apa kabar **teman**!"
        val result = JsonSanitizer.parseOrFallback(raw, "rina_jutek")
        assertEquals("rina_jutek", result.personaId)
        assertEquals("neutral", result.emotion)
        assertEquals(0.5f, result.emotionIntensity, 0.001f)
        assertTrue(result.replyText.contains("Halo apa kabar"))
    }

    @Test
    fun fallsBackSafelyOnEmptyString() {
        val result = JsonSanitizer.parseOrFallback("   ", "rina_jutek")
        assertEquals("rina_jutek", result.personaId)
        assertEquals("neutral", result.emotion)
        assertTrue(result.replyText.isNotBlank())
    }

    @Test
    fun removesThinkingBlocksBeforeReturningPlainText() {
        val result = JsonSanitizer.parseOrFallback(
            "<think>Analyzing the request step by step.</think> Halo, apa kabar?",
            "rina_jutek"
        )

        assertEquals("Halo, apa kabar?", result.replyText)
        assertFalse(result.replyText.contains("Analyzing"))
    }

    @Test
    fun removesThinkingBlocksEmbeddedInReplyJson() {
        val raw = """{"reply_text":"<think>private reasoning</think>Halo!","tts_style":"santai"}"""

        val result = JsonSanitizer.parseOrFallback(raw, "rina_jutek")

        assertEquals("Halo!", result.replyText)
    }
}
