package com.companionai.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.companionai.app.data.local.AudioCacheEntity
import com.companionai.app.data.local.PersonaEntity
import com.companionai.app.data.local.PreferencesManager
import com.companionai.app.data.repository.CompanionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PersonaViewModel(
    private val repository: CompanionRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val personas: StateFlow<List<PersonaEntity>> = repository.personas.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val activePersonaId: StateFlow<String> = preferencesManager.settingsFlow
        .map { it.activePersonaId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "rina_jutek")

    private val _selectedForEdit = MutableStateFlow<PersonaEntity?>(null)
    val selectedForEdit: StateFlow<PersonaEntity?> = _selectedForEdit.asStateFlow()

    val audioCaches: StateFlow<List<AudioCacheEntity>> = _selectedForEdit
        .flatMapLatest { persona ->
            if (persona == null) flowOf(emptyList()) else repository.observeAudioCache(persona.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun startEdit(persona: PersonaEntity) {
        _selectedForEdit.value = persona
    }

    fun startCreate() {
        _selectedForEdit.value = PersonaEntity(
            id = "persona_${System.currentTimeMillis()}",
            displayName = "Karakter Baru",
            roleLabel = "Host",
            systemPrompt = "Kamu karakter AI ramah yang bicara santai dalam bahasa Indonesia. Maksimal 2 kalimat utuh tanpa singkatan chat dan tanpa emoji.",
            ttsVoiceId = "id-ID-GadisNeural",
            defaultSpeechStyle = "santai dan natural",
            fallbackPitch = 1.0f,
            fallbackSpeed = 1.0f,
            avatarEngine = "VRM",
            avatarModelPath = "models/default_procedural",
            cameraFraming = "upper_body",
            accentColorHex = "#2BD4E0"
        )
    }

    fun closeEditor() {
        _selectedForEdit.value = null
    }

    fun savePersona(persona: PersonaEntity) {
        viewModelScope.launch {
            repository.savePersona(persona)
            _selectedForEdit.value = null
        }
    }

    fun activatePersona(id: String) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(activePersonaId = id) }
        }
    }

    fun deletePersona(id: String) {
        viewModelScope.launch {
            if (personas.value.size > 1) {
                repository.deletePersona(id)
                if (_selectedForEdit.value?.id == id) {
                    _selectedForEdit.value = null
                }
            }
        }
    }

    fun addCacheEntry(personaId: String, triggerType: String, transcript: String, filePath: String) {
        viewModelScope.launch {
            repository.addAudioCache(
                AudioCacheEntity(
                    personaId = personaId,
                    triggerType = triggerType,
                    transcript = transcript.ifBlank { "Terima kasih banyak ya!" },
                    filePath = filePath,
                    emotion = if (triggerType == "GIFT") "HAPPY" else "NEUTRAL"
                )
            )
        }
    }

    fun deleteCacheEntry(item: AudioCacheEntity) {
        viewModelScope.launch {
            repository.deleteAudioCache(item)
        }
    }
}
