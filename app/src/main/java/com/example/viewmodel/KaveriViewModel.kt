package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agent.CommandExecutionResult
import com.example.agent.CommandRouter
import com.example.agent.DeviceTelemetry
import com.example.agent.LaunchableApp
import com.example.data.ai.AIModelOption
import com.example.data.ai.AIProviderInfo
import com.example.data.ai.AvatarEmotion
import com.example.data.ai.AvatarEnvironment
import com.example.data.ai.AvatarQuality
import com.example.data.ai.AvatarStyle
import com.example.data.ai.ChatTurn
import com.example.data.ai.CompanionLanguage
import com.example.data.ai.EmotionClassifier
import com.example.data.ai.KaveriMode
import com.example.data.ai.KaveriPersonality
import com.example.data.ai.QuizQuestion
import com.example.data.ai.VoiceState
import com.example.data.local.AgentLogEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.KaveriPreferences
import com.example.data.local.LocalAutomationEntity
import com.example.data.local.LocalHabitEntity
import com.example.data.local.LocalMemoryEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.security.ApiProviderConfig
import com.example.data.security.ApiProviderType
import com.example.repository.KaveriRepository
import com.example.voice.VoiceManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "KaveriViewModel"

sealed interface ToolResultState {
    data object Idle : ToolResultState
    data object Loading : ToolResultState
    data class Streaming(val text: String) : ToolResultState
    data class Success(val text: String) : ToolResultState
    data class Error(val message: String) : ToolResultState
}

sealed interface QuizState {
    data object Idle : QuizState
    data object Loading : QuizState
    data class Ready(val topic: String, val questions: List<QuizQuestion>) : QuizState
    data class Error(val message: String) : QuizState
}

data class AgentStepItem(
    val index: Int,
    val text: String,
    val done: Boolean = false
)

sealed interface AgentPlanState {
    data object Idle : AgentPlanState
    data class Planning(val goal: String, val partial: String) : AgentPlanState
    data class Ready(val goal: String, val steps: List<AgentStepItem>, val summary: String) : AgentPlanState
    data class Cancelled(val goal: String) : AgentPlanState
    data class Error(val message: String) : AgentPlanState
}

class KaveriViewModel(
    appContext: Context,
    private val userId: String
) : ViewModel() {
    val repository = KaveriRepository(appContext)
    val voiceManager = VoiceManager(appContext)
    val commandRouter = CommandRouter(appContext)

    val preferences: StateFlow<KaveriPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), KaveriPreferences())

    val messages: StateFlow<List<ChatMessageEntity>> = repository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val agentLogs: StateFlow<List<AgentLogEntity>> = repository.agentLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val memories: StateFlow<List<LocalMemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasks: StateFlow<List<LocalTaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notes: StateFlow<List<LocalNoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val habits: StateFlow<List<LocalHabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val automations: StateFlow<List<LocalAutomationEntity>> = repository.automations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val providers: List<AIProviderInfo> = repository.providers

    val voiceState: StateFlow<VoiceState> = voiceManager.voiceState
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val audioLevel: StateFlow<Float> = voiceManager.audioLevel
    val voiceError: StateFlow<String?> = voiceManager.lastError

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _avatarEmotion = MutableStateFlow(AvatarEmotion.CARING)
    val avatarEmotion: StateFlow<AvatarEmotion> = _avatarEmotion.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _cloudStatus = MutableStateFlow("Connected")
    val cloudStatus: StateFlow<String> = _cloudStatus.asStateFlow()

    private val _lastAgentResult = MutableStateFlow<CommandExecutionResult?>(null)
    val lastAgentResult: StateFlow<CommandExecutionResult?> = _lastAgentResult.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _telemetry = MutableStateFlow(commandRouter.getTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    val installedApps: StateFlow<List<LaunchableApp>> = _installedApps.asStateFlow()

    private val _visionState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val visionState: StateFlow<ToolResultState> = _visionState.asStateFlow()

    private val _documentState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val documentState: StateFlow<ToolResultState> = _documentState.asStateFlow()

    private val _tutorState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val tutorState: StateFlow<ToolResultState> = _tutorState.asStateFlow()

    private val _quizState = MutableStateFlow<QuizState>(QuizState.Idle)
    val quizState: StateFlow<QuizState> = _quizState.asStateFlow()

    private val _codingState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val codingState: StateFlow<ToolResultState> = _codingState.asStateFlow()

    private val _researchState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val researchState: StateFlow<ToolResultState> = _researchState.asStateFlow()

    private val _entertainmentState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val entertainmentState: StateFlow<ToolResultState> = _entertainmentState.asStateFlow()

    private val _travelState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val travelState: StateFlow<ToolResultState> = _travelState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _mediaVolume = MutableStateFlow(50)
    val mediaVolume: StateFlow<Int> = _mediaVolume.asStateFlow()

    private val _ringVolume = MutableStateFlow(50)
    val ringVolume: StateFlow<Int> = _ringVolume.asStateFlow()

    private val _alarmVolume = MutableStateFlow(50)
    val alarmVolume: StateFlow<Int> = _alarmVolume.asStateFlow()

    private val _termuxInstalled = MutableStateFlow(false)
    val termuxInstalled: StateFlow<Boolean> = _termuxInstalled.asStateFlow()

    private val _agentPlanState = MutableStateFlow<AgentPlanState>(AgentPlanState.Idle)
    val agentPlanState: StateFlow<AgentPlanState> = _agentPlanState.asStateFlow()

    private var agentPlanJob: Job? = null

    val apiConfigs: StateFlow<List<ApiProviderConfig>> = repository.apiKeyStore.configs
    val primaryProviderId: StateFlow<String> = repository.apiKeyStore.primaryProviderId
    val secondaryProviderId: StateFlow<String> = repository.apiKeyStore.secondaryProviderId
    val autoFallbackEnabled: StateFlow<Boolean> = repository.apiKeyStore.autoFallbackEnabled
    val isKeystoreReady: Boolean get() = repository.apiKeyStore.isHardwareKeystoreReady

    private val _testingProviderId = MutableStateFlow<String?>(null)
    val testingProviderId: StateFlow<String?> = _testingProviderId.asStateFlow()

    private val _hackingState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val hackingState: StateFlow<ToolResultState> = _hackingState.asStateFlow()

    init {
        refreshDeviceInfo()
        startCloudObservers()
    }

    private fun startCloudObservers() {
        if (userId.isBlank() || Firebase.auth.currentUser?.uid != userId) return

        viewModelScope.launch {
            repository.firestoreRepo.observeMemories()
                .catch { error -> handleCloudFlowError("memories", error) }
                .collectLatest { list ->
                    if (list.isNotEmpty()) {
                        repository.cacheCloudMemories(
                            list.map {
                                LocalMemoryEntity(
                                    id = it.id,
                                    title = it.title,
                                    content = it.content,
                                    category = it.category,
                                    pinned = it.pinned,
                                    updatedAtMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    }
                    _cloudStatus.value = "Synced"
                }
        }

        viewModelScope.launch {
            repository.firestoreRepo.observeTasks()
                .catch { error -> handleCloudFlowError("tasks", error) }
                .collectLatest { list ->
                    if (list.isNotEmpty()) {
                        repository.cacheCloudTasks(
                            list.map {
                                LocalTaskEntity(
                                    id = it.id,
                                    title = it.title,
                                    notes = it.notes,
                                    priority = it.priority,
                                    dueLabel = it.dueLabel,
                                    completed = it.completed,
                                    updatedAtMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    }
                }
        }

        viewModelScope.launch {
            repository.firestoreRepo.observeNotes()
                .catch { error -> handleCloudFlowError("notes", error) }
                .collectLatest { list ->
                    if (list.isNotEmpty()) {
                        repository.cacheCloudNotes(
                            list.map {
                                LocalNoteEntity(
                                    id = it.id,
                                    title = it.title,
                                    body = it.body,
                                    sourceType = it.sourceType,
                                    pinned = it.pinned,
                                    updatedAtMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    }
                }
        }

        viewModelScope.launch {
            repository.firestoreRepo.observeHabits()
                .catch { error -> handleCloudFlowError("habits", error) }
                .collectLatest { list ->
                    if (list.isNotEmpty()) {
                        repository.cacheCloudHabits(
                            list.map {
                                LocalHabitEntity(
                                    id = it.id,
                                    title = it.title,
                                    streak = it.streak,
                                    completedToday = it.completedToday,
                                    targetLabel = it.targetLabel,
                                    updatedAtMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    }
                }
        }

        viewModelScope.launch {
            repository.firestoreRepo.observeAutomations()
                .catch { error -> handleCloudFlowError("automations", error) }
                .collectLatest { list ->
                    if (list.isNotEmpty()) {
                        repository.cacheCloudAutomations(
                            list.map {
                                LocalAutomationEntity(
                                    id = it.id,
                                    title = it.title,
                                    triggerLabel = it.triggerLabel,
                                    actionCommand = it.actionCommand,
                                    enabled = it.enabled,
                                    updatedAtMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    }
                }
        }
    }

    private fun handleCloudFlowError(source: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "Cloud sync stream error on $source: ${root.message}")
        _cloudStatus.value = "Local Only"
        _syncError.value = root.message ?: "Cloud sync unavailable; using offline cache."
    }

    fun refreshDeviceInfo() {
        _telemetry.value = commandRouter.getTelemetry()
        _flashlightOn.value = commandRouter.isFlashlightOn
        _installedApps.value = commandRouter.getLaunchableApps()
        _mediaVolume.value = commandRouter.getVolumePercent(AudioManager.STREAM_MUSIC)
        _ringVolume.value = commandRouter.getVolumePercent(AudioManager.STREAM_RING)
        _alarmVolume.value = commandRouter.getVolumePercent(AudioManager.STREAM_ALARM)
        _termuxInstalled.value = commandRouter.isTermuxInstalled()
    }

    fun sendChatMessage(rawText: String, speakReply: Boolean? = null) {
        val text = rawText.trim()
        if (text.isBlank() || _isGenerating.value) return
        val prefs = preferences.value

        _chatError.value = null
        _isGenerating.value = true
        _streamingReply.value = ""
        _avatarEmotion.value = AvatarEmotion.CURIOUS
        voiceManager.setProcessing()

        viewModelScope.launch {
            val userEntity = ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = text,
                emotion = AvatarEmotion.NEUTRAL.name,
                modeName = prefs.activeMode.label,
                modelLabel = "You",
                timestampMs = System.currentTimeMillis()
            )
            if (!prefs.privacyMode) {
                repository.saveMessage(userEntity)
            }

            // Check offline mode or network availability
            val online = commandRouter.getTelemetry().isOnline
            if (prefs.offlineMode || !online) {
                val localMatches = memories.value.filter {
                    it.title.contains(text, ignoreCase = true) || it.content.contains(text, ignoreCase = true)
                } + emptyList()
                val noteMatches = notes.value.filter {
                    it.title.contains(text, ignoreCase = true) || it.body.contains(text, ignoreCase = true)
                }
                val offlineReply = buildString {
                    appendLine("Offline Mode active — I can't reach Gemini cloud right now, so here's what I found locally:")
                    if (localMatches.isNotEmpty()) {
                        appendLine("\nMemories:")
                        localMatches.take(3).forEach { appendLine("• ${it.title}: ${it.content}") }
                    }
                    if (noteMatches.isNotEmpty()) {
                        appendLine("\nNotes:")
                        noteMatches.take(3).forEach { appendLine("• ${it.title}: ${it.body.take(120)}") }
                    }
                    if (localMatches.isEmpty() && noteMatches.isEmpty()) {
                        appendLine("• No saved notes or memories matched '$text'. You can still use Phone Control, Flashlight, Alarms, Planner, and saved Notes offline.")
                    }
                }
                finishReply(offlineReply, prefs, "Local Offline", speakReply ?: prefs.autoSpeakReplies)
                return@launch
            }

            // Route direct agent commands when in AGENT mode or obvious device prefix
            if (prefs.activeMode == KaveriMode.AGENT || text.lowercase().startsWith("hey kaveri,")) {
                val cleanedCmd = text.replaceFirst(Regex("(?i)^hey kaveri,?\\s*"), "")
                val cmdResult = commandRouter.routeNaturalCommand(cleanedCmd)
                if (cmdResult.handledLocally) {
                    repository.logAgentAction(text, if (cmdResult.succeeded) "SUCCESS" else "FAILED", cmdResult.detail)
                    _lastAgentResult.value = cmdResult
                    _flashlightOn.value = commandRouter.isFlashlightOn
                    val reply = if (cmdResult.succeeded) {
                        "Done! ${cmdResult.detail}"
                    } else {
                        "I couldn't complete that: ${cmdResult.detail}"
                    }
                    finishReply(reply, prefs, "CommandRouter", speakReply ?: prefs.autoSpeakReplies)
                    return@launch
                }
            }

            val history = messages.value.takeLast(14).map {
                ChatTurn(isUser = it.isUser, text = it.text)
            }
            val result = repository.askChatWithRouting(
                userMessage = text,
                history = history,
                prefs = prefs,
                savedMemories = memories.value,
                onChunk = { accumulated -> _streamingReply.value = accumulated }
            )

            result.fold(
                onSuccess = { (reply, usedProvider) ->
                    finishReply(reply, prefs, usedProvider, speakReply ?: prefs.autoSpeakReplies)
                },
                onFailure = { err ->
                    _chatError.value = err.message ?: "Failed to generate reply."
                    _avatarEmotion.value = AvatarEmotion.SAD
                    _isGenerating.value = false
                    _streamingReply.value = ""
                    voiceManager.setIdle()
                }
            )
        }
    }

    private suspend fun finishReply(
        reply: String,
        prefs: KaveriPreferences,
        sourceLabel: String,
        shouldSpeak: Boolean
    ) {
        val emotion = EmotionClassifier.classify(reply)
        _avatarEmotion.value = emotion
        if (!prefs.privacyMode) {
            repository.saveMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply,
                    emotion = emotion.name,
                    modeName = prefs.activeMode.label,
                    modelLabel = sourceLabel,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }
        _streamingReply.value = ""
        _isGenerating.value = false
        if (shouldSpeak && !prefs.quietHoursEnabled) {
            val followUp: (() -> Unit)? = if (prefs.continuousConversation) {
                { startVoiceTurn() }
            } else {
                null
            }
            voiceManager.speak(reply, prefs.language, prefs.voiceSpeed, prefs.voicePitch, onFinished = followUp)
        } else {
            voiceManager.setIdle()
        }
    }

    fun startVoiceTurn() {
        _avatarEmotion.value = AvatarEmotion.CARING
        voiceManager.startListening(preferences.value.language) { transcript ->
            sendChatMessage(transcript, speakReply = true)
        }
    }

    fun stopVoiceOrSpeech() {
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
    }

    fun speakText(text: String) {
        val prefs = preferences.value
        voiceManager.speak(text, prefs.language, prefs.voiceSpeed, prefs.voicePitch)
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearMessages()
            showBanner("Chat history cleared.")
        }
    }

    // --- Agent & Phone Control ---
    fun runAgentCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isBlank()) return
        viewModelScope.launch {
            val result = commandRouter.routeNaturalCommand(cmd)
            _lastAgentResult.value = result
            _flashlightOn.value = commandRouter.isFlashlightOn
            repository.logAgentAction(
                cmd,
                if (result.succeeded) "SUCCESS" else if (!result.handledLocally) "AI_ROUTED" else "FAILED",
                result.detail
            )
            if (!result.handledLocally) {
                sendChatMessage(cmd, speakReply = false)
                showBanner("Forwarded to Kaveri AI Chat.")
            } else {
                showBanner(result.detail)
            }
            refreshDeviceInfo()
        }
    }

    fun toggleFlashlight() {
        val res = commandRouter.toggleFlashlight()
        _flashlightOn.value = commandRouter.isFlashlightOn
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Toggle Flashlight", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
        showBanner(res.detail)
    }

    fun launchSystemSetting(action: String, label: String) {
        val res = commandRouter.openSettingsScreen(action, label)
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Open $label", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
    }

    fun launchApp(app: LaunchableApp) {
        val res = commandRouter.openAppByPackage(app.packageName, app.label)
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Open ${app.label}", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
    }

    fun setQuickAlarm(hour: Int, minute: Int, label: String) {
        val res = commandRouter.setAlarm(hour, minute, label)
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Set Alarm $hour:$minute", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
    }

    fun shareText(title: String, body: String) {
        commandRouter.shareText(title, body)
    }

    fun openExternalUrl(url: String, label: String = "Open Link") {
        commandRouter.openUrl(url, label)
    }

    fun setStreamVolume(streamType: Int, percent: Int, label: String) {
        val res = commandRouter.setVolumePercent(streamType, percent, label)
        _lastAgentResult.value = res
        when (streamType) {
            AudioManager.STREAM_MUSIC -> _mediaVolume.value = commandRouter.getVolumePercent(streamType)
            AudioManager.STREAM_RING -> _ringVolume.value = commandRouter.getVolumePercent(streamType)
            AudioManager.STREAM_ALARM -> _alarmVolume.value = commandRouter.getVolumePercent(streamType)
        }
        viewModelScope.launch {
            repository.logAgentAction("Set $label Volume $percent%", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
        if (!res.succeeded) showBanner(res.detail)
    }

    fun openTermux() {
        val res = commandRouter.openTermux()
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Open Termux", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
        showBanner(res.detail)
    }

    fun startAgentPlan(goal: String) {
        val trimmed = goal.trim()
        if (trimmed.isBlank()) return
        agentPlanJob?.cancel()
        agentPlanJob = viewModelScope.launch {
            _agentPlanState.value = AgentPlanState.Planning(trimmed, "")
            val prompt = "You are Kaveri AI Agent Mode. Create a clear, concise multi-step action plan for this goal:\n\"$trimmed\"\n" +
                "Format each step on its own line starting with 'STEP: '. Keep 3 to 6 concrete, safe steps respecting Android permissions."
            val res = repository.generateQuick(prompt, KaveriMode.AGENT, preferences.value) { partial ->
                _agentPlanState.value = AgentPlanState.Planning(trimmed, partial)
            }
            res.fold(
                onSuccess = { text ->
                    val parsed = text.lines()
                        .map { it.trim() }
                        .filter { it.startsWith("STEP:", ignoreCase = true) || it.matches(Regex("^\\d+[.)]\\s+.*")) }
                        .mapIndexed { idx, line ->
                            val clean = line
                                .replaceFirst(Regex("(?i)^STEP:\\s*"), "")
                                .replaceFirst(Regex("^\\d+[.)]\\s*"), "")
                                .trim()
                            AgentStepItem(index = idx + 1, text = clean, done = false)
                        }
                        .ifEmpty {
                            text.lines().map { it.trim() }.filter { it.isNotBlank() }.take(5)
                                .mapIndexed { idx, line -> AgentStepItem(idx + 1, line) }
                        }
                    _agentPlanState.value = AgentPlanState.Ready(trimmed, parsed, text)
                    repository.logAgentAction("Agent Plan: $trimmed", "SUCCESS", "${parsed.size} steps prepared.")
                },
                onFailure = { err ->
                    if (err is CancellationException) {
                        _agentPlanState.value = AgentPlanState.Cancelled(trimmed)
                        throw err
                    }
                    _agentPlanState.value = AgentPlanState.Error(err.message ?: "Failed to build task plan.")
                    repository.logAgentAction("Agent Plan: $trimmed", "FAILED", err.message ?: "Error")
                }
            )
        }
    }

    fun toggleAgentStepDone(stepIndex: Int) {
        val current = _agentPlanState.value
        if (current is AgentPlanState.Ready) {
            _agentPlanState.value = current.copy(
                steps = current.steps.map {
                    if (it.index == stepIndex) it.copy(done = !it.done) else it
                }
            )
        }
    }

    fun cancelAgentPlan() {
        val current = _agentPlanState.value
        agentPlanJob?.cancel()
        agentPlanJob = null
        val goal = when (current) {
            is AgentPlanState.Planning -> current.goal
            is AgentPlanState.Ready -> current.goal
            else -> ""
        }
        _agentPlanState.value = if (goal.isNotBlank()) AgentPlanState.Cancelled(goal) else AgentPlanState.Idle
        showBanner("Agent task cancelled.")
    }

    fun applyMasterPrompt(promptText: String) {
        updatePreferences {
            it.copy(
                personality = KaveriPersonality.CARING,
                customInstructions = promptText.take(1000)
            )
        }
        showBanner("Master Prompt applied to Kaveri AI!")
    }

    fun clearAgentLogs() {
        viewModelScope.launch { repository.clearAgentLogs() }
    }

    // --- Vision & Document AI ---
    fun analyzeImage(bitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _visionState.value = ToolResultState.Loading
            val res = repository.analyzeVision(
                bitmap,
                question.ifBlank { "Describe this image clearly, extract any visible text (OCR), and note helpful details." },
                preferences.value.language
            )
            _visionState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Vision analysis failed.") }
            )
        }
    }

    fun resetVision() {
        _visionState.value = ToolResultState.Idle
    }

    fun analyzeDocumentText(fileName: String, content: String, userQuestion: String) {
        if (content.isBlank()) {
            _documentState.value = ToolResultState.Error("Document appears empty or unreadable as text.")
            return
        }
        viewModelScope.launch {
            _documentState.value = ToolResultState.Loading
            val clipped = content.take(18_000)
            val task = userQuestion.ifBlank { "Summarize key points, action items, and important details." }
            val prompt = "File: $fileName\nTask: $task\n\nDocument text:\n$clipped"
            val res = repository.generateQuick(prompt, KaveriMode.RESEARCH, preferences.value) { partial ->
                _documentState.value = ToolResultState.Streaming(partial)
            }
            _documentState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Document analysis failed.") }
            )
        }
    }

    // --- Education & Coding Lab ---
    fun askTutor(subject: String, topic: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _tutorState.value = ToolResultState.Loading
            val prompt = "Teach me '$topic' under subject '$subject' step by step. Include a clear intuition, one concrete example, and 2 quick practice prompts."
            val res = repository.generateQuick(prompt, KaveriMode.EDUCATION, preferences.value) { partial ->
                _tutorState.value = ToolResultState.Streaming(partial)
            }
            _tutorState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Tutor request failed.") }
            )
        }
    }

    fun generateQuiz(topic: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _quizState.value = QuizState.Loading
            val res = repository.generateQuiz(topic, preferences.value.language)
            _quizState.value = res.fold(
                onSuccess = { QuizState.Ready(topic, it) },
                onFailure = { QuizState.Error(it.message ?: "Quiz generation failed.") }
            )
        }
    }

    fun runCodingLab(action: String, language: String, codeOrPrompt: String) {
        if (codeOrPrompt.isBlank()) return
        viewModelScope.launch {
            _codingState.value = ToolResultState.Loading
            val prompt = "Task: $action\nLanguage/Stack: $language\nDo not claim to have compiled or executed code.\n\nInput:\n$codeOrPrompt"
            val res = repository.generateQuick(prompt, KaveriMode.CODING, preferences.value) { partial ->
                _codingState.value = ToolResultState.Streaming(partial)
            }
            _codingState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Coding Lab request failed.") }
            )
        }
    }

    fun runHackingLab(topic: String, detail: String) {
        if (detail.isBlank()) return
        viewModelScope.launch {
            _hackingState.value = ToolResultState.Loading
            val prompt = "Ethical Cybersecurity & Defensive Education Only.\nModule: $topic\n" +
                "Focus strictly on authorized testing, defensive hardening, Linux/Kali concepts, networking basics, OWASP Top 10, and safe lab learning. " +
                "Refuse unauthorized exploitation or malware.\n\nQuery:\n$detail"
            val res = repository.generateQuick(prompt, KaveriMode.SECURITY, preferences.value) { partial ->
                _hackingState.value = ToolResultState.Streaming(partial)
            }
            _hackingState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Cybersecurity lab request failed.") }
            )
        }
    }

    // --- API Key Manager (Android Keystore encrypted) ---
    fun saveApiKey(type: ApiProviderType, rawKey: String) {
        val res = repository.apiKeyStore.saveKey(type, rawKey)
        showBanner(
            res.fold(
                onSuccess = { "${type.displayName} key encrypted in Android Keystore." },
                onFailure = { it.message ?: "Could not save API key." }
            )
        )
    }

    fun revealApiKey(type: ApiProviderType): String? = repository.apiKeyStore.getDecryptedKey(type)

    fun deleteApiKey(type: ApiProviderType) {
        repository.apiKeyStore.deleteKey(type)
        showBanner("Removed local key for ${type.displayName}.")
    }

    fun deleteAllApiKeys() {
        repository.apiKeyStore.deleteAllKeys()
        showBanner("All local encrypted API keys deleted.")
    }

    fun setProviderEnabled(type: ApiProviderType, enabled: Boolean) {
        repository.apiKeyStore.setEnabled(type, enabled)
    }

    fun updateProviderConfig(type: ApiProviderType, model: String, endpoint: String) {
        val res = repository.apiKeyStore.updateProviderSettings(type, model, endpoint)
        showBanner(
            res.fold(
                onSuccess = { "Updated settings for ${type.displayName}." },
                onFailure = { it.message ?: "Invalid endpoint URL." }
            )
        )
    }

    fun setPrimaryProvider(providerId: String) {
        repository.apiKeyStore.setPrimaryProvider(providerId)
        val name = ApiProviderType.byId(providerId)?.displayName ?: providerId
        showBanner("Primary AI set to $name.")
    }

    fun setSecondaryProvider(providerId: String) {
        repository.apiKeyStore.setSecondaryProvider(providerId)
        val name = ApiProviderType.byId(providerId)?.displayName ?: providerId
        showBanner("Secondary fallback set to $name.")
    }

    fun setAutoFallback(enabled: Boolean) {
        repository.apiKeyStore.setAutoFallback(enabled)
    }

    fun testApiConnection(type: ApiProviderType) {
        if (_testingProviderId.value != null) return
        viewModelScope.launch {
            _testingProviderId.value = type.id
            val outcome = repository.externalApiClient.testConnection(type)
            repository.apiKeyStore.recordHealthResult(type, outcome.status, outcome.message)
            _testingProviderId.value = null
            showBanner("${type.displayName}: ${outcome.message}")
        }
    }

    fun openBrightnessSettings() {
        val res = commandRouter.openBrightnessSettings()
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Display & Brightness Settings", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
    }

    fun openNotificationSettings() {
        val res = commandRouter.openNotificationSettings()
        _lastAgentResult.value = res
        viewModelScope.launch {
            repository.logAgentAction("Notification Settings", if (res.succeeded) "SUCCESS" else "FAILED", res.detail)
        }
    }

    fun openWriteSettingsPermission() {
        commandRouter.openWriteSettingsPermission()
    }

    // --- Research, Entertainment, Travel ---
    fun runResearchBrief(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _researchState.value = ToolResultState.Loading
            val prompt = "Provide a structured, well-reasoned research brief on: '$query'. " +
                "Important: Do NOT invent URLs, fake live news timestamps, or fabricated citations. Clearly state what requires live web verification and suggest exact search terms."
            val res = repository.generateQuick(prompt, KaveriMode.RESEARCH, preferences.value) { partial ->
                _researchState.value = ToolResultState.Streaming(partial)
            }
            _researchState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Research failed.") }
            )
        }
    }

    fun runEntertainment(prompt: String) {
        viewModelScope.launch {
            _entertainmentState.value = ToolResultState.Loading
            val res = repository.generateQuick(prompt, KaveriMode.CREATIVE, preferences.value) { partial ->
                _entertainmentState.value = ToolResultState.Streaming(partial)
            }
            _entertainmentState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Creative generation failed.") }
            )
        }
    }

    fun runTravelPlan(destination: String, days: String) {
        if (destination.isBlank()) return
        viewModelScope.launch {
            _travelState.value = ToolResultState.Loading
            val prompt = "Create a practical $days itinerary for $destination with morning/afternoon/evening suggestions, packing tips, and safety notes. Do not claim real-time live weather."
            val res = repository.generateQuick(prompt, KaveriMode.PRODUCTIVITY, preferences.value) { partial ->
                _travelState.value = ToolResultState.Streaming(partial)
            }
            _travelState.value = res.fold(
                onSuccess = { ToolResultState.Success(it) },
                onFailure = { ToolResultState.Error(it.message ?: "Travel plan failed.") }
            )
        }
    }

    // --- Memory, Planner, Notes, Habits, Automations ---
    fun saveMemory(id: String? = null, title: String, content: String, category: String, pinned: Boolean = false) {
        viewModelScope.launch {
            val res = repository.addOrUpdateMemory(id, title, content, category, pinned)
            showBanner(if (res.isSuccess) "Memory saved." else "Saved locally; cloud sync pending.")
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
            showBanner("All memories cleared.")
        }
    }

    fun exportMemoriesAsText(): String = buildString {
        appendLine("Kaveri AI Memory Export")
        appendLine("=======================")
        memories.value.forEach {
            appendLine("[${it.category}] ${it.title}")
            appendLine(it.content)
            appendLine()
        }
    }

    fun saveTask(
        id: String? = null,
        title: String,
        notes: String = "",
        priority: String = "MEDIUM",
        dueLabel: String = "Today",
        completed: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addOrUpdateTask(id, title, notes, priority, dueLabel, completed)
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun saveNote(
        id: String? = null,
        title: String,
        body: String,
        sourceType: String = "TEXT",
        pinned: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addOrUpdateNote(id, title, body, sourceType, pinned)
            showBanner("Note saved.")
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun saveHabit(id: String? = null, title: String, streak: Long, completedToday: Boolean, targetLabel: String) {
        viewModelScope.launch {
            repository.addOrUpdateHabit(id, title, streak, completedToday, targetLabel)
        }
    }

    fun deleteHabit(id: String) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    fun saveAutomation(id: String? = null, title: String, triggerLabel: String, actionCommand: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.addOrUpdateAutomation(id, title, triggerLabel, actionCommand, enabled)
        }
    }

    fun deleteAutomation(id: String) {
        viewModelScope.launch { repository.deleteAutomation(id) }
    }

    // --- Preferences & Customization ---
    fun updatePreferences(transform: (KaveriPreferences) -> KaveriPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(transform)
            val latest = repository.preferences.stateIn(viewModelScope).value
            repository.syncProfileToCloud(latest)
        }
    }

    fun setMode(mode: KaveriMode) = updatePreferences { it.copy(activeMode = mode) }
    fun setPersonality(p: KaveriPersonality) = updatePreferences { it.copy(personality = p) }
    fun setLanguage(l: CompanionLanguage) = updatePreferences { it.copy(language = l) }
    fun setModel(m: AIModelOption) = updatePreferences { it.copy(preferredModel = m) }
    fun setAvatarStyle(s: AvatarStyle) = updatePreferences { it.copy(avatarStyle = s) }
    fun setAvatarEnvironment(e: AvatarEnvironment) = updatePreferences { it.copy(avatarEnvironment = e) }
    fun setAvatarQuality(q: AvatarQuality) = updatePreferences { it.copy(avatarQuality = q) }
    fun setEmotion(e: AvatarEmotion) { _avatarEmotion.value = e }

    fun dismissBanner() { _statusBanner.value = null }
    fun dismissChatError() { _chatError.value = null }
    fun dismissVoiceError() { voiceManager.clearError() }

    private fun showBanner(message: String) {
        _statusBanner.value = message
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
