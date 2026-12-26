package com.example.data.security

import com.example.data.ai.ChatTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ConnectionTestOutcome(
    val status: ApiHealthStatus,
    val message: String,
    val latencyMs: Long = 0L
)

/**
 * Real HTTPS client for optional user-configured third-party providers.
 * Enforces HTTPS-only validated URLs, disables redirects, enforces sliding-window rate limits,
 * and never logs API keys or simulates fake success responses.
 */
class ExternalApiClient(
    private val keyStore: ApiKeyStore,
    private val rateLimiter: ProviderRateLimiter = ProviderRateLimiter()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun testConnection(type: ApiProviderType): ConnectionTestOutcome = withContext(Dispatchers.IO) {
        if (type == ApiProviderType.GEMINI) {
            return@withContext ConnectionTestOutcome(
                ApiHealthStatus.SDK_MANAGED,
                "Gemini is connected through Firebase AI Logic + App Check (zero APK key)."
            )
        }
        if (type == ApiProviderType.FIREBASE) {
            return@withContext ConnectionTestOutcome(
                ApiHealthStatus.SDK_MANAGED,
                "Firebase Auth, Firestore, and App Check are configured in this project."
            )
        }
        if (!type.supportsDirectHttpTest) {
            val hasKey = keyStore.getConfig(type).hasKey
            return@withContext ConnectionTestOutcome(
                if (hasKey) ApiHealthStatus.NOT_CONFIGURED else ApiHealthStatus.NOT_CONFIGURED,
                if (hasKey) "Key encrypted locally. Live SDK handshake requires native integration."
                else type.setupNote
            )
        }

        val apiKey = keyStore.getDecryptedKey(type)
            ?: return@withContext ConnectionTestOutcome(
                ApiHealthStatus.NOT_CONFIGURED,
                "No API key saved yet. Add a key first to test live connection."
            )

        if (!rateLimiter.allow(type.id)) {
            return@withContext ConnectionTestOutcome(
                ApiHealthStatus.ERROR,
                "Rate limit reached (20 checks/min). Please wait briefly."
            )
        }

        val config = keyStore.getConfig(type)
        val endpoint = config.customEndpoint.ifBlank { type.defaultEndpoint }
        val validated = EndpointValidator.validateHttpsEndpoint(endpoint)
        if (validated.isFailure) {
            return@withContext ConnectionTestOutcome(
                ApiHealthStatus.ERROR,
                validated.exceptionOrNull()?.message ?: "Invalid HTTPS endpoint."
            )
        }

        val start = System.currentTimeMillis()
        try {
            val request = buildHealthRequest(type, endpoint, apiKey, config.selectedModel)
            httpClient.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                when (response.code) {
                    in 200..299 -> {
                        keyStore.recordUsage(type, true)
                        ConnectionTestOutcome(
                            ApiHealthStatus.CONNECTED,
                            "Live HTTP ${response.code} OK (${latency}ms).",
                            latency
                        )
                    }
                    401, 403 -> {
                        val msg = "Authentication rejected (HTTP ${response.code}). Check your key."
                        keyStore.recordUsage(type, false, msg)
                        ConnectionTestOutcome(ApiHealthStatus.ERROR, msg, latency)
                    }
                    429 -> {
                        val msg = "Quota or rate limit reached (HTTP 429)."
                        keyStore.recordUsage(type, false, msg)
                        ConnectionTestOutcome(ApiHealthStatus.ERROR, msg, latency)
                    }
                    in 300..399 -> {
                        val msg = "Blocked redirect (HTTP ${response.code}) for endpoint security."
                        keyStore.recordUsage(type, false, msg)
                        ConnectionTestOutcome(ApiHealthStatus.ERROR, msg, latency)
                    }
                    else -> {
                        val msg = "Provider returned HTTP ${response.code}."
                        keyStore.recordUsage(type, false, msg)
                        ConnectionTestOutcome(ApiHealthStatus.ERROR, msg, latency)
                    }
                }
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            val msg = "Network error: ${e.javaClass.simpleName}. Verify connection and HTTPS host."
            keyStore.recordUsage(type, false, msg)
            ConnectionTestOutcome(ApiHealthStatus.ERROR, msg, latency)
        }
    }

    suspend fun chatCompletion(
        type: ApiProviderType,
        systemInstruction: String,
        history: List<ChatTurn>,
        userMessage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!type.supportsChatRouting || type == ApiProviderType.GEMINI) {
            return@withContext Result.failure(IllegalArgumentException("${type.displayName} is not an external chat route."))
        }
        val config = keyStore.getConfig(type)
        if (!config.enabled) {
            return@withContext Result.failure(IllegalStateException("${type.displayName} is disabled."))
        }
        val apiKey = keyStore.getDecryptedKey(type)
            ?: return@withContext Result.failure(IllegalStateException("No API key saved for ${type.displayName}."))
        if (!rateLimiter.allow(type.id)) {
            return@withContext Result.failure(IllegalStateException("Rate limit reached for ${type.displayName}."))
        }

        val endpoint = config.customEndpoint.ifBlank { type.defaultEndpoint }
        val validated = EndpointValidator.validateHttpsEndpoint(endpoint)
        if (validated.isFailure) {
            return@withContext Result.failure(validated.exceptionOrNull()!!)
        }

        val request = if (type == ApiProviderType.ANTHROPIC) {
            val msgs = JSONArray().apply {
                history.takeLast(10).forEach { turn ->
                    put(
                        JSONObject()
                            .put("role", if (turn.isUser) "user" else "assistant")
                            .put("content", turn.text.take(4000))
                    )
                }
                put(JSONObject().put("role", "user").put("content", userMessage.take(4000)))
            }
            val payload = JSONObject()
                .put("model", config.selectedModel)
                .put("max_tokens", 1024)
                .put("system", systemInstruction.take(4000))
                .put("messages", msgs)
            Request.Builder()
                .url(endpoint)
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("content-type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
        } else {
            val msgs = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemInstruction.take(4000)))
                history.takeLast(10).forEach { turn ->
                    put(
                        JSONObject()
                            .put("role", if (turn.isUser) "user" else "assistant")
                            .put("content", turn.text.take(4000))
                    )
                }
                put(JSONObject().put("role", "user").put("content", userMessage.take(4000)))
            }
            val payload = JSONObject()
                .put("model", config.selectedModel)
                .put("messages", msgs)
                .put("max_tokens", 1024)
            Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("content-type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
        }

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = "${type.displayName} returned HTTP ${response.code}."
                    keyStore.recordUsage(type, false, msg)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val text = if (type == ApiProviderType.ANTHROPIC) {
                    JSONObject(rawBody).optJSONArray("content")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        .orEmpty()
                } else {
                    JSONObject(rawBody).optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                }
                if (text.isBlank()) {
                    keyStore.recordUsage(type, false, "Empty response body.")
                    Result.failure(IllegalStateException("${type.displayName} returned an empty response."))
                } else {
                    keyStore.recordUsage(type, true)
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            val msg = "${type.displayName} error: ${e.javaClass.simpleName}."
            keyStore.recordUsage(type, false, msg)
            Result.failure(IllegalStateException(msg))
        }
    }

    private fun buildHealthRequest(
        type: ApiProviderType,
        endpoint: String,
        apiKey: String,
        model: String
    ): Request = when (type) {
        ApiProviderType.OPENAI -> {
            val url = if (endpoint.contains("/chat/completions")) {
                endpoint.replace("/chat/completions", "/models")
            } else endpoint
            Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .get()
                .build()
        }
        ApiProviderType.GROQ -> {
            val url = if (endpoint.contains("/chat/completions")) {
                endpoint.replace("/chat/completions", "/models")
            } else endpoint
            Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .get()
                .build()
        }
        ApiProviderType.ANTHROPIC -> {
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", 16)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "ping")))
            Request.Builder()
                .url(endpoint)
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
        }
        ApiProviderType.ELEVENLABS -> Request.Builder()
            .url(endpoint)
            .addHeader("xi-api-key", apiKey)
            .get()
            .build()
        ApiProviderType.BRAVE_SEARCH -> Request.Builder()
            .url("$endpoint?q=health&count=1")
            .addHeader("X-Subscription-Token", apiKey)
            .addHeader("Accept", "application/json")
            .get()
            .build()
        ApiProviderType.TAVILY -> {
            val body = JSONObject()
                .put("api_key", apiKey)
                .put("query", "android")
                .put("max_results", 1)
            Request.Builder()
                .url(endpoint)
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
        }
        ApiProviderType.HUGGING_FACE -> Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .get()
            .build()
        ApiProviderType.OPENWEATHER -> {
            val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
            Request.Builder()
                .url("$endpoint?q=Mumbai&appid=$encodedKey&units=metric")
                .get()
                .build()
        }
        ApiProviderType.STABILITY_AI -> Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .get()
            .build()
        else -> {
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", 16)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "ping")))
            Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
        }
    }
}
