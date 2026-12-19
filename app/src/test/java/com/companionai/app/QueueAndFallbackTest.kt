package com.companionai.app

import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.core.model.MessageType
import com.companionai.app.voice.EdgeTtsClient
import com.companionai.app.voice.GeminiTtsClient
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.PriorityQueue

class QueueAndFallbackTest {

    @Test
    fun priorityQueueOrdersGiftBeforeVoiceBeforeJoinBeforeText() {
        val queue = PriorityQueue<IncomingMessage>(
            compareByDescending<IncomingMessage> { it.priority }
                .thenBy { it.timestamp }
        )

        queue.offer(IncomingMessage("1", "ViewerA", "halo", MessageType.TEXT, priority = 1, timestamp = 100L))
        queue.offer(IncomingMessage("2", "ViewerB", "join", MessageType.SIMULATED_JOIN, priority = 2, timestamp = 101L))
        queue.offer(IncomingMessage("3", "Host", "suara", MessageType.VOICE, priority = 5, timestamp = 102L))
        queue.offer(IncomingMessage("4", "Sultan", "gift besar", MessageType.SIMULATED_GIFT, priority = 10, timestamp = 103L))

        assertEquals("4", queue.poll()?.id)
        assertEquals("3", queue.poll()?.id)
        assertEquals("2", queue.poll()?.id)
        assertEquals("1", queue.poll()?.id)
    }

    @Test
    fun priorityQueueBreaksTiesByTimestamp() {
        val queue = PriorityQueue<IncomingMessage>(
            compareByDescending<IncomingMessage> { it.priority }
                .thenBy { it.timestamp }
        )

        queue.offer(IncomingMessage("late", "B", "kedua", MessageType.TEXT, priority = 1, timestamp = 500L))
        queue.offer(IncomingMessage("early", "A", "pertama", MessageType.TEXT, priority = 1, timestamp = 200L))

        assertEquals("early", queue.poll()?.id)
        assertEquals("late", queue.poll()?.id)
    }

    @Test
    fun emotionAndGestureRawMappingFallsBackSafely() {
        assertEquals(EmotionType.ANNOYED, EmotionType.fromRaw("tsundere"))
        assertEquals(EmotionType.HAPPY, EmotionType.fromRaw("EXCITED"))
        assertEquals(EmotionType.NEUTRAL, EmotionType.fromRaw("unknown_value"))

        assertEquals(GestureType.SHAKE_HEAD, GestureType.fromRaw("shake"))
        assertEquals(GestureType.WAVE, GestureType.fromRaw("greet"))
        assertEquals(GestureType.NONE, GestureType.fromRaw("invalid"))
    }

    @Test
    fun fallbackProviderOrderCanMoveUpAndDown() {
        val initial = mutableListOf(
            LlmProviderType.CEREBRAS,
            LlmProviderType.GEMINI,
            LlmProviderType.OPENROUTER,
            LlmProviderType.GROQ
        )

        // Move GEMINI down past OPENROUTER
        val idx = initial.indexOf(LlmProviderType.GEMINI)
        val tmp = initial[idx + 1]
        initial[idx + 1] = initial[idx]
        initial[idx] = tmp

        assertEquals(
            listOf(
                LlmProviderType.CEREBRAS,
                LlmProviderType.OPENROUTER,
                LlmProviderType.GEMINI,
                LlmProviderType.GROQ
            ),
            initial
        )
    }

    @Test
    fun edgeTtsMapsPersonaHintsToIndonesianNeuralVoices() {
        assertEquals(
            "id-ID-GadisNeural",
            EdgeTtsClient.resolveEdgeVoice("Kore")
        )
        assertEquals(
            "id-ID-ArdiNeural",
            EdgeTtsClient.resolveEdgeVoice("Puck")
        )
        assertEquals(
            "id-ID-ArdiNeural",
            EdgeTtsClient.resolveEdgeVoice("Ardi")
        )
        assertEquals(
            "id-ID-GadisNeural",
            EdgeTtsClient.resolveEdgeVoice("id-ID-GadisNeural")
        )
        assertEquals(
            "id-ID-ArdiNeural",
            EdgeTtsClient.resolveEdgeVoice("id-ID-ArdiNeural")
        )
    }

    @Test
    fun edgeVoiceIdsMapToSupportedGeminiVoices() {
        assertEquals("Kore", GeminiTtsClient.resolveGeminiVoice("id-ID-GadisNeural"))
        assertEquals("Puck", GeminiTtsClient.resolveGeminiVoice("id-ID-ArdiNeural"))
        assertEquals("Aoede", GeminiTtsClient.resolveGeminiVoice("Aoede"))
        assertEquals("Kore", GeminiTtsClient.resolveGeminiVoice(""))
    }
}
