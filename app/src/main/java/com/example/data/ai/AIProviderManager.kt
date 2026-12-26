package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AIProviderManager"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ChatTurn(
    val isUser: Boolean,
    val text: String
)

class AIProviderManager {

    val availableProviders: List<AIProviderInfo> = listOf(
        AIProviderInfo(
            id = "gemini",
            name = "Google Gemini (Firebase AI Logic)",
            status = ExternalProviderStatus.CONNECTED,
            summary = "Primary provider with App Check attestation, streaming, vision, and automatic failover to Flash-Lite.",
            isSelectable = true
        ),
        AIProviderInfo(
            id = "openai",
            name = "OpenAI",
            status = ExternalProviderStatus.NOT_CONFIGURED,
            summary = "Optional provider. Requires server-side Cloud Functions + Secret Manager setup (never bundled in APK).",
            isSelectable = false
        ),
        AIProviderInfo(
            id = "claude",
            name = "Anthropic Claude",
            status = ExternalProviderStatus.NOT_CONFIGURED,
            summary = "Optional provider. Requires server-side Cloud Functions + Secret Manager setup (never bundled in APK).",
            isSelectable = false
        )
    )

    private val quizSchema: Schema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(description = "Topic title"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear multiple choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index of correct option"),
                        "explanation" to Schema.string(description = "Concise explanation")
                    )
                ),
                description = "List of quiz questions"
            )
        )
    )

    private val defaultPrimaryModel by lazy {
        createTextModel(AIModelOption.GEMINI_HYDROGEN.id, ThinkingLevel.LOW, systemText = null)
    }

    private val defaultFallbackModel by lazy {
        createTextModel(AIModelOption.GEMINI_FLASH_LITE.id, ThinkingLevel.MINIMAL, systemText = null)
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AIModelOption.GEMINI_HYDROGEN.id,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AIModelOption.GEMINI_FLASH_LITE.id,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String?
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemText?.takeIf { it.isNotBlank() }?.let { content { text(it) } }
    )

    fun buildSystemInstruction(
        personality: KaveriPersonality,
        mode: KaveriMode,
        language: CompanionLanguage,
        nickname: String,
        customInstructions: String,
        memoryContext: String
    ): String = buildString {
        appendLine("You are Kaveri AI, an intelligent, caring, reliable personal Android AI companion.")
        if (nickname.isNotBlank()) {
            appendLine("Address the user warmly as $nickname when natural.")
        }
        appendLine("Personality: ${personality.label}. ${personality.instruction}")
        appendLine("Active mode: ${mode.label}. ${mode.instruction}")
        appendLine("Language preference: ${language.label}. ${language.instruction}")
        appendLine("Honesty rules: Never pretend to have human feelings. Never fabricate URLs, citations, device actions, or live web results you cannot actually fetch. Be transparent about uncertainty.")
        if (customInstructions.isNotBlank()) {
            appendLine("User custom instructions: ${customInstructions.trim()}")
        }
        if (memoryContext.isNotBlank()) {
            appendLine("Relevant user-saved memories (use respectfully, do not quote unprompted):")
            appendLine(memoryContext)
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to Flash-Lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChat(
        userMessage: String,
        history: List<ChatTurn>,
        systemInstruction: String,
        preferredModel: AIModelOption,
        onChunk: (String) -> Unit
    ): Result<String> = try {
        val primaryLevel = if (preferredModel == AIModelOption.GEMINI_FLASH_LITE) {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }
        val primary = createTextModel(preferredModel.id, primaryLevel, systemInstruction)
        val fallback = createTextModel(
            AIModelOption.GEMINI_FLASH_LITE.id,
            ThinkingLevel.MINIMAL,
            systemInstruction
        )

        val formattedHistory: List<Content> = history.takeLast(14).map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = formattedHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            Result.failure(IllegalStateException("Model returned an empty response."))
        } else {
            Result.success(fullText)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Chat timed out after fallback", e)
        Result.failure(IllegalStateException("Request timed out. Please check your connection and try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Chat generation failed", e)
        Result.failure(IllegalStateException(normalizeError(e)))
    }

    suspend fun generateSinglePrompt(
        prompt: String,
        systemInstruction: String? = null,
        preferredModel: AIModelOption = AIModelOption.GEMINI_HYDROGEN,
        onChunk: ((String) -> Unit)? = null
    ): Result<String> = try {
        val primary = if (systemInstruction == null && preferredModel == AIModelOption.GEMINI_HYDROGEN) {
            defaultPrimaryModel
        } else {
            val level = if (preferredModel == AIModelOption.GEMINI_FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
            createTextModel(preferredModel.id, level, systemInstruction)
        }
        val fallback = if (systemInstruction == null) {
            defaultFallbackModel
        } else {
            createTextModel(AIModelOption.GEMINI_FLASH_LITE.id, ThinkingLevel.MINIMAL, systemInstruction)
        }

        val text = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk?.invoke(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (text.isBlank()) {
            Result.failure(IllegalStateException("Model returned an empty response."))
        } else {
            Result.success(text)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Generation timed out", e)
        Result.failure(IllegalStateException("Generation timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Single prompt generation failed", e)
        Result.failure(IllegalStateException(normalizeError(e)))
    }

    suspend fun analyzeImage(
        bitmap: Bitmap,
        question: String,
        language: CompanionLanguage
    ): Result<String> = try {
        val prompt = content {
            image(bitmap)
            text(
                "${question.trim()}\n\nRespond clearly in ${language.label}. If text is visible (OCR), extract it accurately. If uncertain about details, state so honestly."
            )
        }
        val text = runWithFallback(defaultPrimaryModel, defaultFallbackModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
        if (text.isBlank()) {
            Result.failure(IllegalStateException("Vision model returned an empty analysis."))
        } else {
            Result.success(text)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Vision timed out", e)
        Result.failure(IllegalStateException("Image analysis timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Vision analysis failed", e)
        Result.failure(IllegalStateException(normalizeError(e)))
    }

    suspend fun generateQuiz(
        topic: String,
        language: CompanionLanguage,
        count: Int = 4
    ): Result<List<QuizQuestion>> = try {
        val prompt = "Generate $count accurate multiple-choice quiz questions on '$topic'. " +
            "Each question must have exactly 4 distinct options and a 0-based correctIndex (0..3). " +
            "Write in ${language.label}."

        val rawJson = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            return Result.failure(IllegalStateException("Quiz generator returned empty output."))
        }

        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("questions")
        val questions = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optsArr = obj.getJSONArray("options")
                val options = (0 until optsArr.length()).map { optsArr.getString(it) }
                val correct = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
                add(
                    QuizQuestion(
                        question = obj.getString("question"),
                        options = options,
                        correctIndex = correct,
                        explanation = obj.optString("explanation", "")
                    )
                )
            }
        }
        if (questions.isEmpty()) {
            Result.failure(IllegalStateException("No quiz questions were generated."))
        } else {
            Result.success(questions)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Quiz generation timed out", e)
        Result.failure(IllegalStateException("Quiz generation timed out. Please retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Quiz generation failed", e)
        Result.failure(IllegalStateException(normalizeError(e)))
    }

    private fun normalizeError(e: Exception): String {
        val msg = e.localizedMessage.orEmpty()
        return when {
            "app check" in msg.lowercase() || "403" in msg ->
                "AI verification failed (App Check / HTTP 403). Please relaunch the app from preview and retry."
            "429" in msg || "quota" in msg.lowercase() ->
                "AI usage quota reached for now. Please try again shortly."
            "network" in msg.lowercase() || "unable to resolve" in msg.lowercase() ->
                "No internet connection. Switch to Offline Mode or check your network."
            else -> msg.ifBlank { "AI request failed. Please try again." }
        }
    }
}
