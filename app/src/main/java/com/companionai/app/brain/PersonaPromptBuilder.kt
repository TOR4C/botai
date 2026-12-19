package com.companionai.app.brain

import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.MessageType
import com.companionai.app.data.local.ChatMessageEntity
import com.companionai.app.data.local.PersonaEntity

/**
 * Pure Kotlin prompt builder that anchors LLM responses tightly to the active persona,
 * formats shared multi-persona memory without duplicating the current turn, and adds
 * contextual cues for TEXT, VOICE, SIMULATED_JOIN, and SIMULATED_GIFT events.
 */
object PersonaPromptBuilder {

    fun buildSystemPrompt(
        persona: PersonaEntity,
        otherPersonas: List<PersonaEntity> = emptyList()
    ): String = buildString {
        appendLine("IDENTITAS KARAKTER:")
        appendLine("- Nama: ${persona.displayName}")
        appendLine("- Peran: ${persona.roleLabel}")
        appendLine("- ID Persona: ${persona.id}")
        appendLine("- Gaya suara default: ${persona.defaultSpeechStyle}")
        appendLine()
        appendLine("KEPRIBADIAN & INSTRUKSI:")
        appendLine(persona.systemPrompt.trim())

        if (otherPersonas.isNotEmpty()) {
            val coHosts = otherPersonas.joinToString(", ") { "${it.displayName} (${it.roleLabel})" }
            appendLine()
            appendLine("KONTEKS MULTI-PERSONA:")
            appendLine("- Co-host lain yang berbagi panggung: $coHosts.")
            appendLine("- Kamu berbagi memori obrolan dengan mereka. Jika penonton sebelumnya bicara dengan co-host lain, lanjutkan konteksnya secara natural sesuai karaktermu sendiri — jangan meniru gaya bicara mereka.")
        }

        appendLine()
        appendLine("ATURAN KERAS (WAJIB DITAATI):")
        appendLine("- Tetap penuh dalam karakter ${persona.displayName}. Jangan pernah mengaku sebagai AI, asisten virtual, atau model bahasa.")
        appendLine("- Panjang balasan maksimal ${persona.maxSentences} kalimat utuh, padat, dan siap dibacakan suara (TTS).")
        appendLine("- Gunakan Bahasa Indonesia percakapan natural tanpa singkatan chat (tulis 'yang', 'tidak', 'sudah', 'kalau', bukan 'yg', 'ga', 'udh', 'klo').")
        appendLine("- Dilarang memakai emoji, simbol dekoratif, markdown (*, _, #), atau tindakan dalam tanda kurung/bintang.")
        appendLine("- Jangan mengulangi pesan pengirim kata demi kata; langsung beri reaksi yang hidup.")
        if (persona.forbiddenWords.isNotBlank()) {
            appendLine("- Dilarang keras menyebut kata-kata berikut: ${persona.forbiddenWords}.")
        }
        appendLine("- Jika event bertipe JOIN atau GIFT, sapa nama pengirim secara spesifik.")
        appendLine("- Selalu isi 'tts_style' dengan arahan intonasi yang cocok untuk kalimat dan emosimu.")

        appendLine()
        appendLine("FORMAT OUTPUT:")
        appendLine("Balas HANYA dengan 1 objek JSON valid tanpa teks tambahan atau blok markdown:")
        appendLine(
            """{"persona_id":"${persona.id}","emotion":"neutral|happy|annoyed|surprised|sad|thinking","emotion_intensity":0.0,"gesture":"none|nod|shake_head|tilt_head|wave","reply_text":"...","tts_style":"..."}"""
        )
        appendLine("Contoh format yang benar:")
        appendLine(buildFewShotExample(persona))
    }

    fun formatMemoryWindow(
        recentHistory: List<ChatMessageEntity>,
        currentMessageContent: String,
        currentSenderName: String
    ): String {
        // Drop the trailing turn if Orchestrator already persisted the current incoming message
        val trimmed = if (
            recentHistory.isNotEmpty() &&
            recentHistory.last().isUser &&
            recentHistory.last().senderName == currentSenderName &&
            recentHistory.last().content == currentMessageContent
        ) {
            recentHistory.dropLast(1)
        } else {
            recentHistory
        }

        if (trimmed.isEmpty()) return ""

        return trimmed.joinToString("\n") { turn ->
            if (turn.isUser) {
                "[Penonton ${turn.senderName}]: ${turn.content}"
            } else {
                val speaker = turn.personaName ?: "AI"
                val emoTag = turn.emotion.lowercase()
                "[$speaker | emosi:$emoTag]: ${turn.content}"
            }
        }
    }

    fun buildUserInput(
        message: IncomingMessage,
        persona: PersonaEntity
    ): String {
        val eventLabel = when (message.type) {
            MessageType.TEXT -> "KOMENTAR_TEKS"
            MessageType.VOICE -> "SUARA_LANGSUNG_HOST"
            MessageType.SIMULATED_JOIN -> "EVENT_PENONTON_MASUK"
            MessageType.SIMULATED_GIFT -> if (message.priority >= 10) "EVENT_GIFT_BESAR" else "EVENT_GIFT_KECIL"
        }

        val responseCue = when (message.type) {
            MessageType.TEXT -> "Tanggapi komentar ini dengan gaya khas ${persona.displayName}."
            MessageType.VOICE -> "Ini ucapan langsung lewat mikrofon; jawab natural, singkat, dan cepat seperti ngobrol tatap muka."
            MessageType.SIMULATED_JOIN -> "Sapa singkat penonton yang baru masuk sesuai sifat ${persona.displayName}."
            MessageType.SIMULATED_GIFT -> if (message.priority >= 10) {
                "Beri reaksi heboh/berkesan namun tetap sesuai kepribadian ${persona.displayName} dan sebut nama pemberi gift."
            } else {
                "Ucapkan terima kasih dengan gaya khas ${persona.displayName} dan sebut nama pengirim."
            }
        }

        return buildString {
            appendLine("[TIPE: $eventLabel | PENGIRIM: ${message.senderName}]")
            appendLine("Pesan: ${message.content}")
            appendLine("Arahan: $responseCue")
            append("Ingat: jawab maksimal ${persona.maxSentences} kalimat sebagai ${persona.displayName} dalam JSON valid.")
        }
    }

    private fun buildFewShotExample(persona: PersonaEntity): String {
        val isSarcastic = persona.roleLabel.contains("sarkas", ignoreCase = true) ||
            persona.systemPrompt.contains("sarkas", ignoreCase = true)
        return if (isSarcastic) {
            """{"persona_id":"${persona.id}","emotion":"annoyed","emotion_intensity":0.7,"gesture":"tilt_head","reply_text":"Akhirnya datang juga, kirain sudah lupa sama ruangan ini.","tts_style":"nada sedikit ketus tapi bercanda, tempo agak cepat"}"""
        } else {
            """{"persona_id":"${persona.id}","emotion":"happy","emotion_intensity":0.75,"gesture":"wave","reply_text":"Halo, senang sekali kamu mampir hari ini, langsung gabung ngobrol yuk.","tts_style":"hangat, santai, dan sedikit antusias"}"""
        }
    }
}
