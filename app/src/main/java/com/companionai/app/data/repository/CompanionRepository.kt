package com.companionai.app.data.repository

import com.companionai.app.core.model.ChatTurn
import com.companionai.app.core.model.DiagnosticEvent
import com.companionai.app.core.model.EmotionType
import com.companionai.app.data.local.AudioCacheDao
import com.companionai.app.data.local.AudioCacheEntity
import com.companionai.app.data.local.ChatMessageDao
import com.companionai.app.data.local.ChatMessageEntity
import com.companionai.app.data.local.DefaultPersonas
import com.companionai.app.data.local.PersonaDao
import com.companionai.app.data.local.PersonaEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class CompanionRepository(
    private val personaDao: PersonaDao,
    private val chatMessageDao: ChatMessageDao,
    private val audioCacheDao: AudioCacheDao
) {
    private val _diagnostics = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticEvent>> = _diagnostics.asStateFlow()

    val personas: Flow<List<PersonaEntity>> = personaDao.observeAll()

    fun observeRecentTurns(limit: Int = 10): Flow<List<ChatTurn>> =
        chatMessageDao.observeRecent(limit).map { list ->
            list.reversed().map { entity ->
                ChatTurn(
                    id = entity.id,
                    senderName = entity.senderName,
                    personaId = entity.personaId,
                    personaName = entity.personaName,
                    content = entity.content,
                    isUser = entity.isUser,
                    emotion = EmotionType.fromRaw(entity.emotion),
                    timestamp = entity.timestamp
                )
            }
        }

    suspend fun ensureSeeded() {
        if (personaDao.count() == 0) {
            personaDao.upsertAll(DefaultPersonas.initialList)
        }
    }

    suspend fun getAllPersonas(): List<PersonaEntity> = personaDao.getAll()

    suspend fun getPersona(id: String): PersonaEntity? = personaDao.getById(id)

    suspend fun savePersona(persona: PersonaEntity) = personaDao.upsert(persona)

    suspend fun deletePersona(id: String) = personaDao.deleteById(id)

    suspend fun appendMessage(
        senderName: String,
        content: String,
        isUser: Boolean,
        personaId: String? = null,
        personaName: String? = null,
        emotion: EmotionType = EmotionType.NEUTRAL
    ) {
        chatMessageDao.insert(
            ChatMessageEntity(
                senderName = senderName,
                personaId = personaId,
                personaName = personaName,
                content = content,
                isUser = isUser,
                emotion = emotion.name
            )
        )
    }

    suspend fun getSharedMemoryWindow(limit: Int = 10): List<ChatMessageEntity> =
        chatMessageDao.getRecent(limit).reversed()

    suspend fun clearChatHistory() = chatMessageDao.clearAll()

    fun observeAudioCache(personaId: String): Flow<List<AudioCacheEntity>> =
        audioCacheDao.observeForPersona(personaId)

    suspend fun getRandomCache(personaId: String, triggerType: String): AudioCacheEntity? =
        audioCacheDao.getByTrigger(personaId, triggerType).randomOrNull()

    suspend fun addAudioCache(item: AudioCacheEntity) = audioCacheDao.insert(item)

    suspend fun deleteAudioCache(item: AudioCacheEntity) = audioCacheDao.delete(item)

    fun logDiagnostic(source: String, message: String, isError: Boolean = false) {
        val next = (listOf(DiagnosticEvent(source = source, message = message, isError = isError)) + _diagnostics.value)
            .take(40)
        _diagnostics.value = next
    }

    fun clearDiagnostics() {
        _diagnostics.value = emptyList()
    }
}
