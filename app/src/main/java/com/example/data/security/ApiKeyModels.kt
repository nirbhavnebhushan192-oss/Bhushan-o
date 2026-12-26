package com.example.data.security

import java.net.URI
import java.util.concurrent.ConcurrentHashMap

enum class ApiProviderCategory(val label: String) {
    LLM("AI Brain"),
    VOICE("Voice & Audio"),
    SEARCH("Web Search"),
    UTILITY("Tools & Data"),
    IMAGE("Image Gen"),
    INFRA("Platform")
}

enum class ApiHealthStatus(val label: String) {
    CONNECTED("Connected"),
    NOT_CONFIGURED("Not Configured"),
    DISABLED("Disabled"),
    ERROR("Error"),
    TESTING("Testing..."),
    SDK_MANAGED("Managed by SDK")
}

enum class ApiProviderType(
    val id: String,
    val displayName: String,
    val category: ApiProviderCategory,
    val defaultEndpoint: String,
    val defaultModel: String,
    val availableModels: List<String>,
    val supportsChatRouting: Boolean,
    val supportsDirectHttpTest: Boolean,
    val setupNote: String
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini API",
        category = ApiProviderCategory.LLM,
        defaultEndpoint = "https://generativelanguage.googleapis.com",
        defaultModel = "gemini-4-hydrogen",
        availableModels = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash"),
        supportsChatRouting = true,
        supportsDirectHttpTest = false,
        setupNote = "Primary Gemini is already connected via Firebase AI Logic + App Check (no API key needed in APK)."
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI API",
        category = ApiProviderCategory.LLM,
        defaultEndpoint = "https://api.openai.com/v1/chat/completions",
        defaultModel = "gpt-4o-mini",
        availableModels = listOf("gpt-4o-mini", "gpt-4o", "o3-mini"),
        supportsChatRouting = true,
        supportsDirectHttpTest = true,
        setupNote = "Enter your OpenAI key for optional client-side testing or prefer a backend proxy in production."
    ),
    GROQ(
        id = "groq",
        displayName = "Groq API",
        category = ApiProviderCategory.LLM,
        defaultEndpoint = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.3-70b-versatile",
        availableModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "mixtral-8x7b-32768"),
        supportsChatRouting = true,
        supportsDirectHttpTest = true,
        setupNote = "Fast OpenAI-compatible inference. Tested directly over HTTPS when a key is saved."
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude API",
        category = ApiProviderCategory.LLM,
        defaultEndpoint = "https://api.anthropic.com/v1/messages",
        defaultModel = "claude-3-5-sonnet-latest",
        availableModels = listOf("claude-3-5-sonnet-latest", "claude-3-5-haiku-latest"),
        supportsChatRouting = true,
        supportsDirectHttpTest = true,
        setupNote = "Uses Anthropic Messages API over HTTPS with x-api-key header."
    ),
    ELEVENLABS(
        id = "elevenlabs",
        displayName = "ElevenLabs API",
        category = ApiProviderCategory.VOICE,
        defaultEndpoint = "https://api.elevenlabs.io/v1/user",
        defaultModel = "eleven_multilingual_v2",
        availableModels = listOf("eleven_multilingual_v2", "eleven_turbo_v2_5"),
        supportsChatRouting = false,
        supportsDirectHttpTest = true,
        setupNote = "Used for optional neural female voice synthesis; default TTS runs locally via Android TextToSpeech."
    ),
    BRAVE_SEARCH(
        id = "brave_search",
        displayName = "Brave Search API",
        category = ApiProviderCategory.SEARCH,
        defaultEndpoint = "https://api.search.brave.com/res/v1/web/search",
        defaultModel = "web-search-v1",
        availableModels = listOf("web-search-v1"),
        supportsChatRouting = false,
        supportsDirectHttpTest = true,
        setupNote = "Enables live web search verification when configured."
    ),
    TAVILY(
        id = "tavily",
        displayName = "Tavily API",
        category = ApiProviderCategory.SEARCH,
        defaultEndpoint = "https://api.tavily.com/search",
        defaultModel = "basic",
        availableModels = listOf("basic", "advanced"),
        supportsChatRouting = false,
        supportsDirectHttpTest = true,
        setupNote = "AI-focused web search API for research briefs."
    ),
    HUGGING_FACE(
        id = "hugging_face",
        displayName = "Hugging Face API",
        category = ApiProviderCategory.LLM,
        defaultEndpoint = "https://huggingface.co/api/whoami-v2",
        defaultModel = "meta-llama/Llama-3.2-3B-Instruct",
        availableModels = listOf("meta-llama/Llama-3.2-3B-Instruct", "mistralai/Mistral-7B-Instruct-v0.3"),
        supportsChatRouting = false,
        supportsDirectHttpTest = true,
        setupNote = "Verify HF access tokens for open-model endpoints."
    ),
    PICOVOICE(
        id = "picovoice",
        displayName = "Picovoice Access Key",
        category = ApiProviderCategory.VOICE,
        defaultEndpoint = "https://console.picovoice.ai",
        defaultModel = "porcupine-custom",
        availableModels = listOf("porcupine-custom"),
        supportsChatRouting = false,
        supportsDirectHttpTest = false,
        setupNote = "Key stored securely for future Porcupine wake-word SDK integration (native .ppn model required)."
    ),
    OPENWEATHER(
        id = "openweather",
        displayName = "OpenWeather API",
        category = ApiProviderCategory.UTILITY,
        defaultEndpoint = "https://api.openweathermap.org/data/2.5/weather",
        defaultModel = "metric",
        availableModels = listOf("metric", "imperial"),
        supportsChatRouting = false,
        supportsDirectHttpTest = true,
        setupNote = "Verifies key against live OpenWeather API over HTTPS."
    ),
    GOOGLE_MAPS(
        id = "google_maps",
        displayName = "Google Maps API",
        category = ApiProviderCategory.UTILITY,
        defaultEndpoint = "https://maps.googleapis.com/maps/api/geocode/json",
        defaultModel = "geocoding-v1",
        availableModels = listOf("geocoding-v1"),
        supportsChatRouting = false,
        supportsDirectHttpTest = false,
        setupNote = "Navigation currently uses zero-key geo: intents. Store a restricted Maps key here if adding embedded SDK maps."
    ),
    STABILITY_AI(
        id = "stability_ai",
        displayName = "Stability AI API",
        category = ApiProviderCategory.IMAGE,
        defaultEndpoint = "https://api.stability.ai/v1/user/account",
        defaultModel = "stable-image-core",
        availableModels = listOf("stable-image-core", "sd3-medium"),
        supportsChatRouting = false,
        supportsDirectHttpTest = true,
        setupNote = "Verifies account status over HTTPS for optional image generation."
    ),
    FIREBASE(
        id = "firebase",
        displayName = "Firebase Configuration",
        category = ApiProviderCategory.INFRA,
        defaultEndpoint = "https://firebase.googleapis.com",
        defaultModel = "firebase-ai-logic",
        availableModels = listOf("firebase-ai-logic"),
        supportsChatRouting = false,
        supportsDirectHttpTest = false,
        setupNote = "Provisioned automatically via google-services.json + App Check + Firestore per-user security rules."
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom API Provider",
        category = ApiProviderCategory.LLM,
        defaultEndpoint = "",
        defaultModel = "custom-model",
        availableModels = listOf("custom-model"),
        supportsChatRouting = true,
        supportsDirectHttpTest = true,
        setupNote = "OpenAI-compatible HTTPS endpoint (private/localhost addresses are blocked for security)."
    );

    companion object {
        fun byId(id: String): ApiProviderType? = entries.firstOrNull { it.id == id }
    }
}

data class ApiProviderConfig(
    val type: ApiProviderType,
    val hasKey: Boolean = false,
    val maskedKeyPreview: String = "",
    val enabled: Boolean = true,
    val selectedModel: String = type.defaultModel,
    val customEndpoint: String = type.defaultEndpoint,
    val healthStatus: ApiHealthStatus = when (type) {
        ApiProviderType.GEMINI, ApiProviderType.FIREBASE -> ApiHealthStatus.SDK_MANAGED
        else -> ApiHealthStatus.NOT_CONFIGURED
    },
    val lastCheckedAtMs: Long? = null,
    val lastMessage: String = type.setupNote,
    val requestCount: Int = 0,
    val errorCount: Int = 0
)

/**
 * Validates custom HTTPS endpoints before any outbound request.
 * Blocks non-HTTPS schemes, loopback, RFC1918 private networks, link-local metadata hosts,
 * and credentials embedded in URLs.
 */
object EndpointValidator {
    fun validateHttpsEndpoint(rawUrl: String): Result<URI> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Endpoint URL cannot be empty."))
        }
        val uri = try {
            URI(trimmed)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Invalid URL syntax."))
        }
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "https") {
            return Result.failure(IllegalArgumentException("Only HTTPS endpoints are allowed."))
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("URLs must not embed credentials."))
        }
        val host = uri.host?.lowercase()?.trim().orEmpty()
        if (host.isBlank()) {
            return Result.failure(IllegalArgumentException("Endpoint must include a valid host name."))
        }
        if (isBlockedHost(host)) {
            return Result.failure(IllegalArgumentException("Private, loopback, or metadata hosts are blocked."))
        }
        return Result.success(uri)
    }

    private fun isBlockedHost(host: String): Boolean {
        if (host == "localhost" || host == "::1" || host == "[::1]" || host.endsWith(".local")) {
            return true
        }
        val ipv4Match = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(host)
        if (ipv4Match != null) {
            val a = ipv4Match.groupValues[1].toIntOrNull() ?: return true
            val b = ipv4Match.groupValues[2].toIntOrNull() ?: return true
            if (a == 0 || a == 10 || a == 127) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
        }
        return false
    }

    fun maskKey(rawKey: String): String {
        val clean = rawKey.trim()
        if (clean.isEmpty()) return ""
        return if (clean.length <= 8) {
            "••••${clean.takeLast(2)}"
        } else {
            "${clean.take(4)}••••${clean.takeLast(4)}"
        }
    }
}

/**
 * Simple in-memory sliding-window client rate limiter per provider.
 */
class ProviderRateLimiter(
    private val maxRequestsPerWindow: Int = 20,
    private val windowMs: Long = 60_000L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val timestamps = ConcurrentHashMap<String, ArrayDeque<Long>>()

    fun allow(providerId: String): Boolean {
        val now = clock()
        val queue = timestamps.getOrPut(providerId) { ArrayDeque() }
        synchronized(queue) {
            while (queue.isNotEmpty() && now - queue.first() >= windowMs) {
                queue.removeFirst()
            }
            if (queue.size >= maxRequestsPerWindow) return false
            queue.addLast(now)
            return true
        }
    }
}
