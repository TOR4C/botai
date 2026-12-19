package com.companionai.app.di

import androidx.room.Room
import com.companionai.app.avatar.VrmWebViewController
import com.companionai.app.brain.GeminiLlmClient
import com.companionai.app.brain.LlmRouter
import com.companionai.app.brain.OpenAiCompatibleLlmClient
import com.companionai.app.brain.Orchestrator
import com.companionai.app.core.interfaces.AvatarController
import com.companionai.app.core.interfaces.VoiceEngine
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.data.local.AppDatabase
import com.companionai.app.data.local.PreferencesManager
import com.companionai.app.data.repository.CompanionRepository
import com.companionai.app.data.security.SecureKeyStore
import com.companionai.app.input.ManualTextMessageSource
import com.companionai.app.input.SimulatorMessageSource
import com.companionai.app.input.SttMessageSource
import com.companionai.app.ui.screens.PersonaViewModel
import com.companionai.app.ui.screens.SettingsViewModel
import com.companionai.app.ui.screens.StageViewModel
import com.companionai.app.voice.AndroidTtsFallback
import com.companionai.app.voice.GeminiTtsClient
import com.companionai.app.voice.HybridVoiceEngine
import com.companionai.app.voice.LipSyncAudioProcessor
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "companion_ai.db"
        ).fallbackToDestructiveMigration().build()
    }
    single { get<AppDatabase>().personaDao() }
    single { get<AppDatabase>().chatMessageDao() }
    single { get<AppDatabase>().audioCacheDao() }

    single { PreferencesManager(androidContext()) }
    single { SecureKeyStore(androidContext()) }
    single { CompanionRepository(get(), get(), get()) }

    single {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true; isLenient = true })
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 15000L
                connectTimeoutMillis = 6000L
                socketTimeoutMillis = 15000L
            }
        }
    }

    single {
        listOf(
            OpenAiCompatibleLlmClient(
                httpClient = get(),
                provider = LlmProviderType.CEREBRAS,
                endpointUrl = "https://api.cerebras.ai/v1/chat/completions",
                modelId = "llama-3.3-70b"
            ),
            GeminiLlmClient(
                httpClient = get(),
                modelId = "gemini-2.0-flash-lite"
            ),
            OpenAiCompatibleLlmClient(
                httpClient = get(),
                provider = LlmProviderType.OPENROUTER,
                endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
                modelId = "nvidia/nemotron-3.5-lightning:free",
                extraHeaders = mapOf("HTTP-Referer" to "https://kalastudio.app", "X-Title" to "Kala Studio")
            ),
            OpenAiCompatibleLlmClient(
                httpClient = get(),
                provider = LlmProviderType.GROQ,
                endpointUrl = "https://api.groq.com/openai/v1/chat/completions",
                modelId = "llama-3.3-70b-versatile"
            )
        )
    }

    single { LlmRouter(get(), get<SecureKeyStore>(), get<CompanionRepository>()) }

    single { LipSyncAudioProcessor() }
    single { GeminiTtsClient(androidContext(), get()) }
    single { com.companionai.app.voice.EdgeTtsClient(androidContext()) }
    single { AndroidTtsFallback(androidContext()) }
    single { HybridVoiceEngine(androidContext(), get(), get(), get(), get()) }
    single<VoiceEngine> { get<HybridVoiceEngine>() }

    single { ManualTextMessageSource() }
    single { SimulatorMessageSource() }
    single { SttMessageSource(androidContext()) }

    single {
        Orchestrator(
            sources = listOf(
                get<ManualTextMessageSource>(),
                get<SimulatorMessageSource>(),
                get<SttMessageSource>()
            ),
            router = get(),
            voiceEngine = get(),
            repository = get(),
            preferencesManager = get(),
            keyStore = get()
        )
    }

    single { VrmWebViewController(androidContext()) }
    single<AvatarController> { get<VrmWebViewController>() }

    viewModel { StageViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { PersonaViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get()) }
}
