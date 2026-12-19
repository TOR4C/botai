package com.companionai.app

import com.companionai.app.brain.PersonaPromptBuilder
import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.MessageType
import com.companionai.app.data.local.ChatMessageEntity
import com.companionai.app.data.local.PersonaEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonaPromptBuilderTest {

    private val rina = PersonaEntity(
        id = "rina_jutek",
        displayName = "Rina",
        roleLabel = "Host Sarkas",
        systemPrompt = "Kamu Rina, karakter cewek sarkas tapi perhatian.",
        forbiddenWords = "kasar,toxic",
        maxSentences = 2,
        defaultSpeechStyle = "ketus hangat"
    )

    private val arka = PersonaEntity(
        id = "arka_santai",
        displayName = "Arka",
        roleLabel = "Co-Host Santai",
        systemPrompt = "Kamu Arka, co-host santai."
    )

    @Test
    fun systemPromptIncludesIdentityCoHostAndAntiOocRules() {
        val prompt = PersonaPromptBuilder.buildSystemPrompt(rina, listOf(arka))
        assertTrue(prompt.contains("Nama: Rina"))
        assertTrue(prompt.contains("Arka (Co-Host Santai)"))
        assertTrue(prompt.contains("kasar,toxic"))
        assertTrue(prompt.contains("Jangan pernah mengaku sebagai AI"))
        assertTrue(prompt.contains("\"persona_id\":\"rina_jutek\""))
        assertTrue(prompt.contains("Contoh format yang benar:"))
    }

    @Test
    fun formatMemoryWindowDropsDuplicateCurrentMessageAndTagsEmotion() {
        val history = listOf(
            ChatMessageEntity(id = 1, senderName = "Budi", personaId = "rina_jutek", personaName = "Rina", content = "Halo Rina", isUser = true),
            ChatMessageEntity(id = 2, senderName = "Rina", personaId = "rina_jutek", personaName = "Rina", content = "Baru muncul ya.", isUser = false, emotion = "ANNOYED"),
            ChatMessageEntity(id = 3, senderName = "Budi", personaId = "rina_jutek", personaName = "Rina", content = "Lagi sibuk nih", isUser = true)
        )

        val formatted = PersonaPromptBuilder.formatMemoryWindow(
            recentHistory = history,
            currentMessageContent = "Lagi sibuk nih",
            currentSenderName = "Budi"
        )

        assertTrue(formatted.contains("[Penonton Budi]: Halo Rina"))
        assertTrue(formatted.contains("[Rina | emosi:annoyed]: Baru muncul ya."))
        assertFalse(formatted.contains("Lagi sibuk nih"))
    }

    @Test
    fun buildUserInputAddsEventTypeCuesAndPersonaReminder() {
        val bigGift = IncomingMessage(
            id = "g1",
            senderName = "Sultan",
            content = "Sultan mengirim gift Singa Emas!",
            type = MessageType.SIMULATED_GIFT,
            priority = 10
        )

        val formatted = PersonaPromptBuilder.buildUserInput(bigGift, rina)
        assertTrue(formatted.contains("EVENT_GIFT_BESAR"))
        assertTrue(formatted.contains("PENGIRIM: Sultan"))
        assertTrue(formatted.contains("sebagai Rina"))
    }
}
