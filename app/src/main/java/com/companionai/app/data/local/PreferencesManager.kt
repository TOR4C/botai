package com.companionai.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.companionai.app.core.model.AppSettings
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.core.model.SubtitlePosition
import com.companionai.app.core.model.TtsMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "companion_settings")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val TTS_MODE = stringPreferencesKey("tts_mode")
        val PROVIDER_ORDER = stringPreferencesKey("provider_order")
        val COOLDOWN_MS = longPreferencesKey("cooldown_ms")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val SHADOWS_ENABLED = booleanPreferencesKey("shadows_enabled")
        val LIP_SYNC_GAIN = floatPreferencesKey("lip_sync_gain")
        val LIP_SYNC_THRESHOLD = floatPreferencesKey("lip_sync_threshold")
        val ACTIVE_PERSONA_ID = stringPreferencesKey("active_persona_id")
        val STAGE_BG_MODE = stringPreferencesKey("stage_bg_mode")
        val SUBTITLE_POSITION = stringPreferencesKey("subtitle_position")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val ttsMode = runCatching {
            TtsMode.valueOf(prefs[Keys.TTS_MODE] ?: TtsMode.HYBRID_AUTO.name)
        }.getOrDefault(TtsMode.HYBRID_AUTO)

        val orderRaw = prefs[Keys.PROVIDER_ORDER]
        val order = if (orderRaw.isNullOrBlank()) {
            listOf(
                LlmProviderType.CEREBRAS,
                LlmProviderType.GEMINI,
                LlmProviderType.OPENROUTER,
                LlmProviderType.GROQ
            )
        } else {
            orderRaw.split(",")
                .mapNotNull { name -> runCatching { LlmProviderType.valueOf(name) }.getOrNull() }
                .ifEmpty { LlmProviderType.entries }
        }

        val bgMode = runCatching {
            StageBgMode.valueOf(prefs[Keys.STAGE_BG_MODE] ?: StageBgMode.DEFAULT.name)
        }.getOrDefault(StageBgMode.DEFAULT)

        val subtitlePos = runCatching {
            SubtitlePosition.valueOf(prefs[Keys.SUBTITLE_POSITION] ?: SubtitlePosition.BOTTOM.name)
        }.getOrDefault(SubtitlePosition.BOTTOM)

        AppSettings(
            ttsMode = ttsMode,
            providerOrder = order,
            responseCooldownMs = prefs[Keys.COOLDOWN_MS] ?: 800L,
            targetFps = prefs[Keys.TARGET_FPS] ?: 30,
            shadowsEnabled = prefs[Keys.SHADOWS_ENABLED] ?: false,
            lipSyncGain = prefs[Keys.LIP_SYNC_GAIN] ?: 1.6f,
            lipSyncThreshold = prefs[Keys.LIP_SYNC_THRESHOLD] ?: 0.03f,
            activePersonaId = prefs[Keys.ACTIVE_PERSONA_ID] ?: "rina_jutek",
            stageBgMode = bgMode,
            subtitlePosition = subtitlePos
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = AppSettings(
                ttsMode = runCatching {
                    TtsMode.valueOf(prefs[Keys.TTS_MODE] ?: TtsMode.HYBRID_AUTO.name)
                }.getOrDefault(TtsMode.HYBRID_AUTO),
                providerOrder = prefs[Keys.PROVIDER_ORDER]
                    ?.split(",")
                    ?.mapNotNull { runCatching { LlmProviderType.valueOf(it) }.getOrNull() }
                    ?.ifEmpty { LlmProviderType.entries }
                    ?: listOf(
                        LlmProviderType.CEREBRAS,
                        LlmProviderType.GEMINI,
                        LlmProviderType.OPENROUTER,
                        LlmProviderType.GROQ
                    ),
                responseCooldownMs = prefs[Keys.COOLDOWN_MS] ?: 800L,
                targetFps = prefs[Keys.TARGET_FPS] ?: 30,
                shadowsEnabled = prefs[Keys.SHADOWS_ENABLED] ?: false,
                lipSyncGain = prefs[Keys.LIP_SYNC_GAIN] ?: 1.6f,
                lipSyncThreshold = prefs[Keys.LIP_SYNC_THRESHOLD] ?: 0.03f,
                activePersonaId = prefs[Keys.ACTIVE_PERSONA_ID] ?: "rina_jutek",
                stageBgMode = runCatching {
                    StageBgMode.valueOf(prefs[Keys.STAGE_BG_MODE] ?: StageBgMode.DEFAULT.name)
                }.getOrDefault(StageBgMode.DEFAULT),
                subtitlePosition = runCatching {
                    SubtitlePosition.valueOf(prefs[Keys.SUBTITLE_POSITION] ?: SubtitlePosition.BOTTOM.name)
                }.getOrDefault(SubtitlePosition.BOTTOM)
            )
            val next = transform(current)
            prefs[Keys.TTS_MODE] = next.ttsMode.name
            prefs[Keys.PROVIDER_ORDER] = next.providerOrder.joinToString(",") { it.name }
            prefs[Keys.COOLDOWN_MS] = next.responseCooldownMs
            prefs[Keys.TARGET_FPS] = next.targetFps
            prefs[Keys.SHADOWS_ENABLED] = next.shadowsEnabled
            prefs[Keys.LIP_SYNC_GAIN] = next.lipSyncGain
            prefs[Keys.LIP_SYNC_THRESHOLD] = next.lipSyncThreshold
            prefs[Keys.ACTIVE_PERSONA_ID] = next.activePersonaId
            prefs[Keys.STAGE_BG_MODE] = next.stageBgMode.name
            prefs[Keys.SUBTITLE_POSITION] = next.subtitlePosition.name
        }
    }
}
