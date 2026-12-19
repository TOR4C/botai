package com.companionai.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.companionai.app.brain.LlmRouter
import com.companionai.app.core.model.AppSettings
import com.companionai.app.core.model.DiagnosticEvent
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.core.model.TtsMode
import com.companionai.app.data.local.PreferencesManager
import com.companionai.app.data.repository.CompanionRepository
import com.companionai.app.data.security.SecureKeyStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val keyStore: SecureKeyStore,
    private val llmRouter: LlmRouter,
    private val repository: CompanionRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = preferencesManager.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    val diagnostics: StateFlow<List<DiagnosticEvent>> = repository.diagnostics

    private val _maskedKeys = MutableStateFlow(keyStore.getAllMasked())
    val maskedKeys: StateFlow<Map<LlmProviderType, String>> = _maskedKeys.asStateFlow()

    private val _testStatus = MutableStateFlow<Map<LlmProviderType, String>>(emptyMap())
    val testStatus: StateFlow<Map<LlmProviderType, String>> = _testStatus.asStateFlow()

    fun saveApiKey(provider: LlmProviderType, rawKey: String) {
        keyStore.saveApiKey(provider, rawKey)
        _maskedKeys.value = keyStore.getAllMasked()
        repository.logDiagnostic("KeyStore", "API Key ${provider.displayName} diperbarui")
    }

    fun testProvider(provider: LlmProviderType, rawInput: String) {
        val keyToUse = rawInput.trim().ifBlank { keyStore.getApiKey(provider) }
        if (keyToUse.isBlank()) {
            _testStatus.value = _testStatus.value + (provider to "Kunci belum diisi")
            return
        }
        _testStatus.value = _testStatus.value + (provider to "Menguji...")
        viewModelScope.launch {
            val result = llmRouter.testProvider(provider, keyToUse)
            val msg = result.getOrElse { "Gagal: ${it.message?.take(60)}" }
            _testStatus.value = _testStatus.value + (provider to msg)
            repository.logDiagnostic(provider.displayName, msg, isError = result.isFailure)
        }
    }

    fun setTtsMode(mode: TtsMode) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(ttsMode = mode) }
        }
    }

    fun setTargetFps(fps: Int) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(targetFps = fps) }
        }
    }

    fun setShadowsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(shadowsEnabled = enabled) }
        }
    }

    fun setLipSyncCalibration(gain: Float, threshold: Float) {
        viewModelScope.launch {
            preferencesManager.updateSettings {
                it.copy(lipSyncGain = gain, lipSyncThreshold = threshold)
            }
        }
    }

    fun setCooldownMs(cooldownMs: Long) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(responseCooldownMs = cooldownMs.coerceIn(0L, 5000L)) }
        }
    }

    fun setSubtitlePosition(position: com.companionai.app.core.model.SubtitlePosition) {
        viewModelScope.launch {
            preferencesManager.updateSettings { it.copy(subtitlePosition = position) }
        }
    }

    fun moveProviderUp(provider: LlmProviderType) {
        viewModelScope.launch {
            preferencesManager.updateSettings { cfg ->
                val list = cfg.providerOrder.toMutableList()
                val idx = list.indexOf(provider)
                if (idx > 0) {
                    val tmp = list[idx - 1]
                    list[idx - 1] = list[idx]
                    list[idx] = tmp
                }
                cfg.copy(providerOrder = list)
            }
        }
    }

    fun moveProviderDown(provider: LlmProviderType) {
        viewModelScope.launch {
            preferencesManager.updateSettings { cfg ->
                val list = cfg.providerOrder.toMutableList()
                val idx = list.indexOf(provider)
                if (idx >= 0 && idx < list.lastIndex) {
                    val tmp = list[idx + 1]
                    list[idx + 1] = list[idx]
                    list[idx] = tmp
                }
                cfg.copy(providerOrder = list)
            }
        }
    }

    fun clearDiagnostics() = repository.clearDiagnostics()
    fun clearChatHistory() {
        viewModelScope.launch { repository.clearChatHistory() }
    }
}
