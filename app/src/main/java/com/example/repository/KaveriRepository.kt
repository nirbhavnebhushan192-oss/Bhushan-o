package com.example.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.data.ai.AIModelOption
import com.example.data.ai.AIProviderInfo
import com.example.data.ai.AIProviderManager
import com.example.data.ai.ChatTurn
import com.example.data.ai.CompanionLanguage
import com.example.data.ai.KaveriMode
import com.example.data.ai.KaveriPersonality
import com.example.data.ai.QuizQuestion
import com.example.data.cloud.FirestoreSyncRepository
import com.example.data.local.AgentLogEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.KaveriDatabase
import com.example.data.local.KaveriPreferences
import com.example.data.local.LocalAutomationEntity
import com.example.data.local.LocalHabitEntity
import com.example.data.local.LocalMemoryEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.local.PreferencesManager
import com.example.data.security.ApiKeyStore
import com.example.data.security.ApiProviderType
import com.example.data.security.ExternalApiClient
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class KaveriRepository(
    context: Context,
    val aiManager: AIProviderManager = AIProviderManager(),
    val preferencesManager: PreferencesManager = PreferencesManager(context.applicationContext),
    val firestoreRepo: FirestoreSyncRepository = FirestoreSyncRepository(context.applicationContext),
    val apiKeyStore: ApiKeyStore = ApiKeyStore(context.applicationContext),
    val externalApiClient: ExternalApiClient = ExternalApiClient(apiKeyStore)
) {
    private val dao = KaveriDatabase.getInstance(context.applicationContext).kaveriDao()

    val preferences: Flow<KaveriPreferences> = preferencesManager.preferencesFlow
    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val agentLogs: Flow<List<AgentLogEntity>> = dao.observeAgentLogs()
    val memories: Flow<List<LocalMemoryEntity>> = dao.observeMemories()
    val tasks: Flow<List<LocalTaskEntity>> = dao.observeTasks()
    val notes: Flow<List<LocalNoteEntity>> = dao.observeNotes()
    val habits: Flow<List<LocalHabitEntity>> = dao.observeHabits()
    val automations: Flow<List<LocalAutomationEntity>> = dao.observeAutomations()

    val providers: List<AIProviderInfo>
        get() = aiManager.availableProviders

    private fun isCloudEnabled(prefs: KaveriPreferences): Boolean =
        prefs.cloudSyncEnabled && !prefs.privacyMode && Firebase.auth.currentUser != null

    suspend fun saveMessage(message: ChatMessageEntity) {
        dao.insertMessage(message)
    }

    suspend fun clearMessages() {
        dao.clearMessages()
    }

    suspend fun logAgentAction(command: String, status: String, detail: String) {
        dao.insertAgentLog(
            AgentLogEntity(
                id = UUID.randomUUID().toString(),
                command = command,
                status = status,
                resultDetail = detail,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAgentLogs() {
        dao.clearAgentLogs()
    }

    suspend fun addOrUpdateMemory(
        id: String? = null,
        title: String,
        content: String,
        category: String,
        pinned: Boolean = false
    ): Result<Unit> {
        val prefs = preferences.first()
        val isUpdate = id != null
        val docId = id ?: UUID.randomUUID().toString()
        val entity = LocalMemoryEntity(
            id = docId,
            title = title.trim().take(120).ifBlank { "Memory" },
            content = content.trim().take(4000).ifBlank { title.trim() },
            category = category,
            pinned = pinned,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertMemory(entity)
        return if (isCloudEnabled(prefs)) {
            firestoreRepo.saveMemory(docId, entity.title, entity.content, entity.category, entity.pinned, isUpdate)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteMemory(id: String): Result<Unit> {
        val prefs = preferences.first()
        dao.deleteMemory(id)
        return if (isCloudEnabled(prefs)) {
            firestoreRepo.deleteDocument("memories", id)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun clearAllMemories(): Result<Unit> {
        val prefs = preferences.first()
        val existing = dao.observeMemories().first()
        dao.clearMemories()
        if (isCloudEnabled(prefs)) {
            existing.forEach { firestoreRepo.deleteDocument("memories", it.id) }
        }
        return Result.success(Unit)
    }

    suspend fun addOrUpdateTask(
        id: String? = null,
        title: String,
        notes: String,
        priority: String,
        dueLabel: String,
        completed: Boolean = false
    ): Result<Unit> {
        val prefs = preferences.first()
        val isUpdate = id != null
        val docId = id ?: UUID.randomUUID().toString()
        val entity = LocalTaskEntity(
            id = docId,
            title = title.trim().take(160).ifBlank { "Task" },
            notes = notes.trim().take(2000),
            priority = priority,
            dueLabel = dueLabel.trim().take(60).ifBlank { "Today" },
            completed = completed,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertTask(entity)
        return if (isCloudEnabled(prefs)) {
            firestoreRepo.saveTask(docId, entity.title, entity.notes, entity.priority, entity.dueLabel, entity.completed, isUpdate)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteTask(id: String): Result<Unit> {
        val prefs = preferences.first()
        dao.deleteTask(id)
        return if (isCloudEnabled(prefs)) firestoreRepo.deleteDocument("tasks", id) else Result.success(Unit)
    }

    suspend fun addOrUpdateNote(
        id: String? = null,
        title: String,
        body: String,
        sourceType: String,
        pinned: Boolean = false
    ): Result<Unit> {
        val prefs = preferences.first()
        val isUpdate = id != null
        val docId = id ?: UUID.randomUUID().toString()
        val entity = LocalNoteEntity(
            id = docId,
            title = title.trim().take(160).ifBlank { "Note" },
            body = body.trim().take(8000).ifBlank { title.trim() },
            sourceType = sourceType,
            pinned = pinned,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertNote(entity)
        return if (isCloudEnabled(prefs)) {
            firestoreRepo.saveNote(docId, entity.title, entity.body, entity.sourceType, entity.pinned, isUpdate)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteNote(id: String): Result<Unit> {
        val prefs = preferences.first()
        dao.deleteNote(id)
        return if (isCloudEnabled(prefs)) firestoreRepo.deleteDocument("notes", id) else Result.success(Unit)
    }

    suspend fun addOrUpdateHabit(
        id: String? = null,
        title: String,
        streak: Long,
        completedToday: Boolean,
        targetLabel: String
    ): Result<Unit> {
        val prefs = preferences.first()
        val isUpdate = id != null
        val docId = id ?: UUID.randomUUID().toString()
        val entity = LocalHabitEntity(
            id = docId,
            title = title.trim().take(120).ifBlank { "Habit" },
            streak = streak.coerceAtLeast(0L),
            completedToday = completedToday,
            targetLabel = targetLabel.trim().take(60).ifBlank { "Daily" },
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertHabit(entity)
        return if (isCloudEnabled(prefs)) {
            firestoreRepo.saveHabit(docId, entity.title, entity.streak, entity.completedToday, entity.targetLabel, isUpdate)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteHabit(id: String): Result<Unit> {
        val prefs = preferences.first()
        dao.deleteHabit(id)
        return if (isCloudEnabled(prefs)) firestoreRepo.deleteDocument("habits", id) else Result.success(Unit)
    }

    suspend fun addOrUpdateAutomation(
        id: String? = null,
        title: String,
        triggerLabel: String,
        actionCommand: String,
        enabled: Boolean = true
    ): Result<Unit> {
        val prefs = preferences.first()
        val isUpdate = id != null
        val docId = id ?: UUID.randomUUID().toString()
        val entity = LocalAutomationEntity(
            id = docId,
            title = title.trim().take(120).ifBlank { "Rule" },
            triggerLabel = triggerLabel.trim().take(80).ifBlank { "Manual" },
            actionCommand = actionCommand.trim().take(240),
            enabled = enabled,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertAutomation(entity)
        return if (isCloudEnabled(prefs)) {
            firestoreRepo.saveAutomation(docId, entity.title, entity.triggerLabel, entity.actionCommand, entity.enabled, isUpdate)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteAutomation(id: String): Result<Unit> {
        val prefs = preferences.first()
        dao.deleteAutomation(id)
        return if (isCloudEnabled(prefs)) firestoreRepo.deleteDocument("automations", id) else Result.success(Unit)
    }

    suspend fun syncProfileToCloud(prefs: KaveriPreferences): Result<Unit> {
        if (!isCloudEnabled(prefs)) return Result.success(Unit)
        return firestoreRepo.upsertUserProfile(
            nickname = prefs.nickname,
            personality = prefs.personality.name,
            preferredLanguage = prefs.language.name,
            activeMode = prefs.activeMode.name,
            customInstructions = prefs.customInstructions,
            memoryEnabled = prefs.memoryEnabled,
            cloudSyncEnabled = prefs.cloudSyncEnabled
        )
    }

    suspend fun cacheCloudMemories(items: List<LocalMemoryEntity>) = dao.upsertMemories(items)
    suspend fun cacheCloudTasks(items: List<LocalTaskEntity>) = dao.upsertTasks(items)
    suspend fun cacheCloudNotes(items: List<LocalNoteEntity>) = dao.upsertNotes(items)
    suspend fun cacheCloudHabits(items: List<LocalHabitEntity>) = dao.upsertHabits(items)
    suspend fun cacheCloudAutomations(items: List<LocalAutomationEntity>) = dao.upsertAutomations(items)

    suspend fun askChatWithRouting(
        userMessage: String,
        history: List<ChatTurn>,
        prefs: KaveriPreferences,
        savedMemories: List<LocalMemoryEntity>,
        onChunk: (String) -> Unit
    ): Result<Pair<String, String>> {
        val memoryContext = if (prefs.memoryEnabled && !prefs.privacyMode) {
            savedMemories.take(6).joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        } else {
            ""
        }
        val sys = aiManager.buildSystemInstruction(
            personality = prefs.personality,
            mode = prefs.activeMode,
            language = prefs.language,
            nickname = prefs.nickname,
            customInstructions = prefs.customInstructions,
            memoryContext = memoryContext
        )

        val chain = buildList {
            val primary = ApiProviderType.byId(apiKeyStore.primaryProviderId.value) ?: ApiProviderType.GEMINI
            add(primary)
            if (apiKeyStore.autoFallbackEnabled.value) {
                val secondary = ApiProviderType.byId(apiKeyStore.secondaryProviderId.value)
                if (secondary != null && secondary !in this) add(secondary)
                if (ApiProviderType.GEMINI !in this) add(ApiProviderType.GEMINI)
            }
        }

        var lastError: Throwable? = null
        for (provider in chain) {
            if (provider == ApiProviderType.GEMINI) {
                val res = aiManager.streamChat(userMessage, history, sys, prefs.preferredModel, onChunk)
                if (res.isSuccess) {
                    apiKeyStore.recordUsage(ApiProviderType.GEMINI, true)
                    return Result.success(res.getOrThrow() to prefs.preferredModel.label)
                } else {
                    lastError = res.exceptionOrNull()
                    apiKeyStore.recordUsage(ApiProviderType.GEMINI, false, lastError?.message)
                }
            } else if (provider.supportsChatRouting) {
                val cfg = apiKeyStore.getConfig(provider)
                if (cfg.enabled && cfg.hasKey) {
                    val res = externalApiClient.chatCompletion(provider, sys, history, userMessage)
                    if (res.isSuccess) {
                        val text = res.getOrThrow()
                        onChunk(text)
                        return Result.success(text to provider.displayName)
                    } else {
                        lastError = res.exceptionOrNull()
                    }
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("No enabled AI provider could fulfill the request."))
    }

    suspend fun askGeminiChat(
        userMessage: String,
        history: List<ChatTurn>,
        prefs: KaveriPreferences,
        savedMemories: List<LocalMemoryEntity>,
        onChunk: (String) -> Unit
    ): Result<String> = askChatWithRouting(userMessage, history, prefs, savedMemories, onChunk).map { it.first }

    suspend fun generateQuick(
        prompt: String,
        mode: KaveriMode,
        prefs: KaveriPreferences,
        onChunk: ((String) -> Unit)? = null
    ): Result<String> {
        val sys = aiManager.buildSystemInstruction(
            personality = prefs.personality,
            mode = mode,
            language = prefs.language,
            nickname = prefs.nickname,
            customInstructions = prefs.customInstructions,
            memoryContext = ""
        )
        return aiManager.generateSinglePrompt(prompt, sys, prefs.preferredModel, onChunk)
    }

    suspend fun analyzeVision(bitmap: Bitmap, prompt: String, language: CompanionLanguage): Result<String> =
        aiManager.analyzeImage(bitmap, prompt, language)

    suspend fun generateQuiz(topic: String, language: CompanionLanguage): Result<List<QuizQuestion>> =
        aiManager.generateQuiz(topic, language)

    suspend fun updatePreferences(transform: (KaveriPreferences) -> KaveriPreferences) {
        preferencesManager.update(transform)
    }
}
