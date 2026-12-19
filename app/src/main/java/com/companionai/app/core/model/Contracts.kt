package com.companionai.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class MessageType {
    TEXT,
    VOICE,
    SIMULATED_JOIN,
    SIMULATED_GIFT
}

data class IncomingMessage(
    val id: String,
    val senderName: String,
    val content: String,
    val type: MessageType,
    val priority: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

enum class EmotionType {
    NEUTRAL,
    HAPPY,
    ANNOYED,
    SURPRISED,
    SAD,
    THINKING;

    companion object {
        fun fromRaw(raw: String?): EmotionType {
            return when (raw?.trim()?.lowercase()) {
                "happy", "excited", "cheerful", "joy" -> HAPPY
                "annoyed", "angry", "irritated", "sarcastic", "tsundere" -> ANNOYED
                "surprised", "shocked", "wow" -> SURPRISED
                "sad", "sorry", "disappointed" -> SAD
                "thinking", "curious", "confused" -> THINKING
                else -> NEUTRAL
            }
        }
    }
}

enum class GestureType {
    NONE,
    NOD,
    SHAKE_HEAD,
    TILT_HEAD,
    WAVE;

    companion object {
        fun fromRaw(raw: String?): GestureType {
            return when (raw?.trim()?.lowercase()) {
                "nod", "yes" -> NOD
                "shake_head", "shake", "no" -> SHAKE_HEAD
                "tilt_head", "tilt" -> TILT_HEAD
                "wave", "hi", "greet" -> WAVE
                else -> NONE
            }
        }
    }
}

enum class StageBgMode(val label: String, val hexColor: String) {
    DEFAULT("Studio Dark", "#0B0E14"),
    TRANSPARENT("Transparan", "transparent"),
    CHROMA_GREEN("Chroma Hijau", "#00B140"),
    CHROMA_BLUE("Chroma Biru", "#0047BB"),
    SOLID_DARK("Hitam Pekat", "#050608")
}

enum class AvatarEngineType(val label: String) {
    VRM("3D VRM"),
    RIVE("2D Rive")
}

enum class AvatarLifecycleState(val label: String) {
    IDLE("IDLE"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING")
}

enum class TtsMode(val label: String) {
    HYBRID_AUTO("Hybrid Otomatis"),
    EDGE_FREE("Edge Gratis"),
    GEMINI_ONLY("Gemini Saja"),
    FALLBACK_ONLY("Android Saja")
}

enum class LlmProviderType(val displayName: String) {
    CEREBRAS("Cerebras"),
    GEMINI("Gemini AI Studio"),
    OPENROUTER("OpenRouter"),
    GROQ("Groq")
}

data class VisemeWeights(
    val aa: Float = 0f,
    val ih: Float = 0f,
    val ou: Float = 0f,
    val ee: Float = 0f,
    val oh: Float = 0f
)

@Serializable
data class LlmResponse(
    @SerialName("persona_id") val personaId: String = "",
    val emotion: String = "neutral",
    @SerialName("emotion_intensity") val emotionIntensity: Float = 0.5f,
    val gesture: String = "none",
    @SerialName("reply_text") val replyText: String = "",
    @SerialName("tts_style") val ttsStyle: String = "santai dan natural"
)

data class DiagnosticEvent(
    val timestamp: Long = System.currentTimeMillis(),
    val source: String,
    val message: String,
    val isError: Boolean = false
)

data class AudioFrameMetrics(
    val openness: Float,
    val visemes: VisemeWeights
)

enum class SubtitlePosition(val label: String) {
    TOP("Atas"),
    CENTER("Tengah"),
    BOTTOM("Bawah")
}

data class AppSettings(
    val ttsMode: TtsMode = TtsMode.HYBRID_AUTO,
    val providerOrder: List<LlmProviderType> = listOf(
        LlmProviderType.CEREBRAS,
        LlmProviderType.GEMINI,
        LlmProviderType.OPENROUTER,
        LlmProviderType.GROQ
    ),
    val responseCooldownMs: Long = 800L,
    val targetFps: Int = 30,
    val shadowsEnabled: Boolean = false,
    val lipSyncGain: Float = 1.6f,
    val lipSyncThreshold: Float = 0.03f,
    val activePersonaId: String = "rina_jutek",
    val stageBgMode: StageBgMode = StageBgMode.DEFAULT,
    val subtitlePosition: SubtitlePosition = SubtitlePosition.BOTTOM
)

data class ChatTurn(
    val id: Long = 0,
    val senderName: String,
    val personaId: String?,
    val personaName: String?,
    val content: String,
    val isUser: Boolean,
    val emotion: EmotionType = EmotionType.NEUTRAL,
    val timestamp: Long = System.currentTimeMillis()
)
