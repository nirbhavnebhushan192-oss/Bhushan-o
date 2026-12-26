package com.example

import com.example.data.ai.KaveriMode
import com.example.data.ai.KaveriPersonality
import com.example.data.security.ApiProviderType
import com.example.data.security.EndpointValidator
import com.example.data.security.ProviderRateLimiter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KaveriUpgradeUnitTest {

    @Test
    fun `all 14 api providers are registered with unique ids`() {
        val entries = ApiProviderType.entries
        assertEquals(14, entries.size)
        assertEquals(14, entries.map { it.id }.toSet().size)
        assertTrue(entries.contains(ApiProviderType.GEMINI))
        assertTrue(entries.contains(ApiProviderType.OPENAI))
        assertTrue(entries.contains(ApiProviderType.GROQ))
        assertTrue(entries.contains(ApiProviderType.ANTHROPIC))
        assertTrue(entries.contains(ApiProviderType.ELEVENLABS))
        assertTrue(entries.contains(ApiProviderType.BRAVE_SEARCH))
        assertTrue(entries.contains(ApiProviderType.TAVILY))
        assertTrue(entries.contains(ApiProviderType.HUGGING_FACE))
        assertTrue(entries.contains(ApiProviderType.PICOVOICE))
        assertTrue(entries.contains(ApiProviderType.OPENWEATHER))
        assertTrue(entries.contains(ApiProviderType.GOOGLE_MAPS))
        assertTrue(entries.contains(ApiProviderType.STABILITY_AI))
        assertTrue(entries.contains(ApiProviderType.FIREBASE))
        assertTrue(entries.contains(ApiProviderType.CUSTOM))
    }

    @Test
    fun `endpoint validator accepts valid https hosts`() {
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://api.openai.com/v1/chat/completions").isSuccess)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://api.groq.com/openai/v1/chat/completions").isSuccess)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://api.anthropic.com/v1/messages").isSuccess)
    }

    @Test
    fun `endpoint validator blocks http, loopback, private ips, metadata, and embedded creds`() {
        assertTrue(EndpointValidator.validateHttpsEndpoint("http://api.openai.com/v1").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://localhost/v1").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://127.0.0.1/v1").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://169.254.169.254/latest/meta-data").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://10.0.0.1/api").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://192.168.1.5/api").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://172.16.0.10/api").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("https://user:pass@api.example.com").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("file:///etc/passwd").isFailure)
        assertTrue(EndpointValidator.validateHttpsEndpoint("").isFailure)
    }

    @Test
    fun `maskKey never exposes full secret`() {
        val masked = EndpointValidator.maskKey("sk-1234567890abcdef")
        assertFalse(masked.contains("1234567890"))
        assertTrue(masked.startsWith("sk-1"))
        assertTrue(masked.endsWith("cdef"))
        assertEquals("", EndpointValidator.maskKey(""))
    }

    @Test
    fun `rate limiter enforces sliding window limit`() {
        var now = 1_000L
        val limiter = ProviderRateLimiter(maxRequestsPerWindow = 3, windowMs = 60_000L, clock = { now })
        assertTrue(limiter.allow("openai"))
        assertTrue(limiter.allow("openai"))
        assertTrue(limiter.allow("openai"))
        assertFalse(limiter.allow("openai"))
        assertTrue(limiter.allow("groq"))

        now += 61_000L
        assertTrue(limiter.allow("openai"))
    }

    @Test
    fun `companion and security modes keep honest safety rules`() {
        assertTrue(KaveriPersonality.AFFECTIONATE.instruction.contains("AI companion"))
        assertTrue(KaveriMode.COMPANION.instruction.contains("boundaries"))
        assertTrue(KaveriMode.SECURITY.instruction.contains("OWASP"))
    }
}
