package com.companionai.app.brain

import com.companionai.app.core.interfaces.MessageSource
import com.companionai.app.core.interfaces.VoiceEngine
import com.companionai.app.core.model.AvatarLifecycleState
import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.LlmProviderType
import com.companionai.app.core.model.MessageType
import com.companionai.app.data.local.PersonaEntity
import com.companionai.app.data.local.PreferencesManager
import com.companionai.app.data.repository.CompanionRepository
import com.companionai.app.data.security.SecureKeyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.util.PriorityQueue

data class StageOutputState(
    val lifecycleState: AvatarLifecycleState = AvatarLifecycleState.IDLE,
    val subtitle: String = "",
    val activePersona: PersonaEntity? = null,
    val emotion: EmotionType = EmotionType.NEUTRAL,
    val emotionIntensity: Float = 0.5f,
    val lastGesture: GestureType = GestureType.NONE,
    val lastProviderLabel: String = "Siap",
    val queueSize: Int = 0
)

class Orchestrator(
    private val sources: List<MessageSource>,
    private val router: LlmRouter,
    private val voiceEngine: VoiceEngine,
    private val repository: CompanionRepository,
    private val preferencesManager: PreferencesManager,
    private val keyStore: SecureKeyStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val queueLock = Any()
    private val messageQueue = PriorityQueue<IncomingMessage>(
        compareByDescending<IncomingMessage> { it.priority }
            .thenBy { it.timestamp }
    )

    private var workerJob: Job? = null
    private var collectorJobs: List<Job> = emptyList()
    private var idleDecayJob: Job? = null
    private var lastProcessedAt = 0L

    private val _state = MutableStateFlow(StageOutputState())
    val state: StateFlow<StageOutputState> = _state.asStateFlow()

    fun start() {
        if (collectorJobs.isNotEmpty()) return
        scope.launch {
            repository.ensureSeeded()
            val settings = preferencesManager.settingsFlow.first()
            val active = repository.getPersona(settings.activePersonaId)
                ?: repository.getAllPersonas().firstOrNull()
            _state.value = _state.value.copy(activePersona = active)
        }

        collectorJobs = sources.map { source ->
            scope.launch {
                source.messages.collect { msg -> enqueue(msg) }
            }
        }
    }

    fun selectPersona(persona: PersonaEntity) {
        _state.value = _state.value.copy(
            activePersona = persona,
            emotion = EmotionType.HAPPY,
            emotionIntensity = 0.45f,
            lastGesture = GestureType.NOD
        )
        scope.launch {
            preferencesManager.updateSettings { it.copy(activePersonaId = persona.id) }
        }
    }

    fun setListening(listening: Boolean) {
        if (listening) {
            idleDecayJob?.cancel()
            _state.value = _state.value.copy(
                lifecycleState = AvatarLifecycleState.LISTENING,
                emotion = EmotionType.NEUTRAL,
                emotionIntensity = 0.5f
            )
        } else if (_state.value.lifecycleState == AvatarLifecycleState.LISTENING) {
            _state.value = _state.value.copy(lifecycleState = AvatarLifecycleState.IDLE)
        }
    }

    fun enqueue(message: IncomingMessage) {
        synchronized(queueLock) {
            messageQueue.offer(message)
            _state.value = _state.value.copy(queueSize = messageQueue.size)
        }
        ensureWorkerRunning()
    }

    private fun ensureWorkerRunning() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch {
            while (true) {
                val next = synchronized(queueLock) {
                    val item = messageQueue.poll()
                    _state.value = _state.value.copy(queueSize = messageQueue.size)
                    item
                } ?: break

                val settings = preferencesManager.settingsFlow.first()
                val elapsed = System.currentTimeMillis() - lastProcessedAt
                if (elapsed < settings.responseCooldownMs && next.priority < 5) {
                    delay(settings.responseCooldownMs - elapsed)
                }
                processMessage(next)
                lastProcessedAt = System.currentTimeMillis()
            }
        }
    }

    private suspend fun processMessage(message: IncomingMessage) {
        idleDecayJob?.cancel()
        val settings = preferencesManager.settingsFlow.first()
        val allPersonas = repository.getAllPersonas()
        if (allPersonas.isEmpty()) return

        // Auto-route by mention (@name or displayName) or fallback to currently active persona
        val routedPersona = allPersonas.firstOrNull { persona ->
            message.content.contains(persona.displayName, ignoreCase = true)
        } ?: repository.getPersona(settings.activePersonaId)
            ?: allPersonas.first()

        _state.value = _state.value.copy(
            activePersona = routedPersona,
            lifecycleState = AvatarLifecycleState.THINKING,
            emotion = EmotionType.THINKING,
            emotionIntensity = 0.55f
        )

        repository.appendMessage(
            senderName = message.senderName,
            content = message.content,
            isUser = true,
            personaId = routedPersona.id,
            personaName = routedPersona.displayName
        )

        // L1 Local Audio Cache Check (0 API quota for join / gift events)
        val cacheTrigger = when (message.type) {
            MessageType.SIMULATED_JOIN -> "JOIN"
            MessageType.SIMULATED_GIFT -> "GIFT"
            else -> null
        }
        if (cacheTrigger != null) {
            val cached = repository.getRandomCache(routedPersona.id, cacheTrigger)
            if (cached != null && File(cached.filePath).exists()) {
                val emotion = EmotionType.fromRaw(cached.emotion)
                _state.value = _state.value.copy(
                    lifecycleState = AvatarLifecycleState.SPEAKING,
                    subtitle = cached.transcript,
                    emotion = emotion,
                    emotionIntensity = 0.8f,
                    lastGesture = if (cacheTrigger == "GIFT") GestureType.WAVE else GestureType.NOD,
                    lastProviderLabel = "Cache Lokal"
                )
                repository.appendMessage(
                    senderName = routedPersona.displayName,
                    content = cached.transcript,
                    isUser = false,
                    personaId = routedPersona.id,
                    personaName = routedPersona.displayName,
                    emotion = emotion
                )
                voiceEngine.playLocalCache(cached.filePath)
                scheduleIdleDecay()
                return
            }
        }

        // Build shared memory context (last 8 turns, excluding duplicate current message)
        val recentHistory = repository.getSharedMemoryWindow(8)
        val contextText = PersonaPromptBuilder.formatMemoryWindow(
            recentHistory = recentHistory,
            currentMessageContent = message.content,
            currentSenderName = message.senderName
        )
        val otherPersonas = allPersonas.filter { it.id != routedPersona.id }
        val enrichedInput = PersonaPromptBuilder.buildUserInput(message, routedPersona)

        val outcome = router.route(
            persona = routedPersona,
            providerOrder = settings.providerOrder,
            conversationContext = contextText,
            userMessage = enrichedInput,
            otherPersonas = otherPersonas
        )

        if (outcome.usedProvider == null) {
            val emergency = repository.getRandomCache(routedPersona.id, "EMERGENCY")
            if (emergency != null && (emergency.filePath.startsWith("content://") || File(emergency.filePath).exists())) {
                val emEmotion = EmotionType.fromRaw(emergency.emotion).let {
                    if (it == EmotionType.NEUTRAL) EmotionType.SURPRISED else it
                }
                _state.value = _state.value.copy(
                    lifecycleState = AvatarLifecycleState.SPEAKING,
                    subtitle = emergency.transcript,
                    emotion = emEmotion,
                    emotionIntensity = 0.75f,
                    lastGesture = GestureType.TILT_HEAD,
                    lastProviderLabel = "Cache Darurat"
                )
                repository.appendMessage(
                    senderName = routedPersona.displayName,
                    content = emergency.transcript,
                    isUser = false,
                    personaId = routedPersona.id,
                    personaName = routedPersona.displayName,
                    emotion = emEmotion
                )
                voiceEngine.playLocalCache(emergency.filePath)
                scheduleIdleDecay()
                return
            }
        }

        val response = outcome.response
        val emotion = EmotionType.fromRaw(response.emotion)
        val gesture = GestureType.fromRaw(response.gesture)

        _state.value = _state.value.copy(
            lifecycleState = AvatarLifecycleState.SPEAKING,
            subtitle = response.replyText,
            emotion = emotion,
            emotionIntensity = response.emotionIntensity,
            lastGesture = gesture,
            lastProviderLabel = outcome.usedProvider?.displayName ?: "Fallback Lokal"
        )

        repository.appendMessage(
            senderName = routedPersona.displayName,
            content = response.replyText,
            isUser = false,
            personaId = routedPersona.id,
            personaName = routedPersona.displayName,
            emotion = emotion
        )

        val geminiKey = keyStore.getApiKey(LlmProviderType.GEMINI)
        val speakResult = voiceEngine.speak(
            text = response.replyText,
            style = response.ttsStyle.ifBlank { routedPersona.defaultSpeechStyle },
            persona = routedPersona,
            ttsMode = settings.ttsMode,
            geminiApiKey = geminiKey
        )
        if (speakResult.isFailure) {
            repository.logDiagnostic(
                source = "VoiceEngine",
                message = speakResult.exceptionOrNull()?.message ?: "TTS gagal",
                isError = true
            )
            // Last-resort emergency audio cache if TTS also fails
            val emergency = repository.getRandomCache(routedPersona.id, "EMERGENCY")
            if (emergency != null) {
                voiceEngine.playLocalCache(emergency.filePath)
            }
        }
        scheduleIdleDecay()
    }

    private fun scheduleIdleDecay() {
        _state.value = _state.value.copy(lifecycleState = AvatarLifecycleState.IDLE)
        idleDecayJob?.cancel()
        idleDecayJob = scope.launch {
            delay(5000L)
            if (_state.value.lifecycleState == AvatarLifecycleState.IDLE) {
                _state.value = _state.value.copy(
                    emotion = EmotionType.NEUTRAL,
                    emotionIntensity = 0.35f,
                    lastGesture = GestureType.NONE
                )
            }
        }
    }

    fun release() {
        collectorJobs.forEach { it.cancel() }
        collectorJobs = emptyList()
        workerJob?.cancel()
        idleDecayJob?.cancel()
    }
}
