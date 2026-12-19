package com.companionai.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.companionai.app.avatar.VrmWebViewController
import com.companionai.app.brain.Orchestrator
import com.companionai.app.brain.StageOutputState
import com.companionai.app.core.model.AppSettings
import com.companionai.app.core.model.ChatTurn
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.data.local.PersonaEntity
import com.companionai.app.data.local.PreferencesManager
import com.companionai.app.data.repository.CompanionRepository
import com.companionai.app.input.ManualTextMessageSource
import com.companionai.app.input.SimulatorMessageSource
import com.companionai.app.input.SttMessageSource
import com.companionai.app.voice.HybridVoiceEngine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StageViewModel(
    private val orchestrator: Orchestrator,
    private val repository: CompanionRepository,
    private val preferencesManager: PreferencesManager,
    private val manualSource: ManualTextMessageSource,
    private val simulatorSource: SimulatorMessageSource,
    private val sttSource: SttMessageSource,
    private val voiceEngine: HybridVoiceEngine,
    val avatarController: VrmWebViewController
) : ViewModel() {

    val stageState: StateFlow<StageOutputState> = orchestrator.state
    val personas: StateFlow<List<PersonaEntity>> = repository.personas.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    val recentTurns: StateFlow<List<ChatTurn>> = repository.observeRecentTurns(3).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    val settings: StateFlow<AppSettings> = preferencesManager.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )
    val isListening: StateFlow<Boolean> = sttSource.isListening
    val sttPartial: StateFlow<String> = sttSource.partialText

    init {
        orchestrator.start()

        viewModelScope.launch {
            orchestrator.state.collect { st ->
                avatarController.setEmotion(st.emotion, st.emotionIntensity)
                avatarController.triggerGesture(st.lastGesture)
                st.activePersona?.let { persona ->
                    avatarController.loadModelWithStyle(
                        path = persona.avatarModelPath,
                        framing = persona.cameraFraming,
                        accentHex = persona.accentColorHex,
                        personaName = persona.displayName,
                        scale = persona.avatarScale
                    )
                }
            }
        }

        viewModelScope.launch {
            voiceEngine.lipSyncFrames.collect { frame ->
                avatarController.updateLipSync(frame.openness, frame.visemes)
            }
        }

        viewModelScope.launch {
            preferencesManager.settingsFlow.collect { cfg ->
                avatarController.setTargetFps(cfg.targetFps)
                avatarController.setShadowsEnabled(cfg.shadowsEnabled)
                avatarController.setStageBackground(cfg.stageBgMode)
                voiceEngine.updateCalibration(cfg.lipSyncGain, cfg.lipSyncThreshold)
            }
        }

        viewModelScope.launch {
            sttSource.isListening.collect { listening ->
                orchestrator.setListening(listening)
            }
        }
    }

    fun sendMessage(text: String) {
        manualSource.submit(text)
    }

    fun selectPersona(persona: PersonaEntity) {
        orchestrator.selectPersona(persona)
    }

    fun toggleListening() {
        if (sttSource.isListening.value) {
            sttSource.stopListening()
        } else {
            sttSource.startListening()
        }
    }

    fun startListening() {
        if (!sttSource.isListening.value) sttSource.startListening()
    }

    fun stopListening() {
        if (sttSource.isListening.value) sttSource.stopListening()
    }

    fun previewEmotion(emotion: com.companionai.app.core.model.EmotionType, intensity: Float) {
        avatarController.setEmotion(emotion, intensity)
    }

    fun previewGesture(gesture: com.companionai.app.core.model.GestureType) {
        avatarController.triggerGesture(gesture)
    }

    fun playTestAudio(uriString: String) {
        viewModelScope.launch {
            val res = voiceEngine.playLocalCache(uriString)
            if (res.isFailure) {
                repository.logDiagnostic(
                    source = "RigTest",
                    message = res.exceptionOrNull()?.message ?: "Gagal memutar audio tes",
                    isError = true
                )
            }
        }
    }

    fun cycleBgMode() {
        viewModelScope.launch {
            val modes = StageBgMode.entries
            val current = settings.value.stageBgMode
            val next = modes[(modes.indexOf(current) + 1) % modes.size]
            preferencesManager.updateSettings { it.copy(stageBgMode = next) }
        }
    }

    fun setBgMode(mode: StageBgMode) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(stageBgMode = mode) }
        }
    }

    fun simulateJoin(viewerName: String) {
        simulatorSource.triggerJoin(viewerName)
    }

    fun simulateTapTap(viewerName: String) {
        simulatorSource.triggerTapTap(viewerName)
    }

    fun simulateGift(viewerName: String, big: Boolean) {
        val gift = if (big) "Singa Emas" else "Mawar"
        simulatorSource.triggerGift(viewerName, gift, big)
    }

    fun stopSpeaking() {
        voiceEngine.stop()
    }
}
