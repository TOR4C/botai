package com.companionai.app.core.interfaces

import com.companionai.app.core.model.AudioFrameMetrics
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.core.model.LlmResponse
import com.companionai.app.core.model.TtsMode
import com.companionai.app.data.local.PersonaEntity
import kotlinx.coroutines.flow.Flow

interface LlmClient {
    val provider: LlmProviderType
    suspend fun generate(
        apiKey: String,
        systemPrompt: String,
        conversationContext: String,
        userMessage: String
    ): Result<String>

    suspend fun testConnection(apiKey: String): Result<String>
}

interface VoiceEngine {
    val isSpeaking: Flow<Boolean>
    val lipSyncFrames: Flow<AudioFrameMetrics>
    suspend fun speak(
        text: String,
        style: String,
        persona: PersonaEntity,
        ttsMode: TtsMode,
        geminiApiKey: String
    ): Result<Unit>

    suspend fun playLocalCache(filePath: String): Result<Unit>
    fun stop()
    fun release()
}

data class RouterOutcome(
    val response: LlmResponse,
    val usedProvider: LlmProviderType?,
    val fallbackUsed: Boolean
)
