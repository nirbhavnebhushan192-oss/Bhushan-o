package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "kaveri_api_keys_master_v1"
private const val PREFS_NAME = "kaveri_secure_keys_v1"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128

/**
 * Android Keystore-backed encrypted storage for user-entered API keys.
 * Plaintext keys are never written to disk, never logged, and excluded from backups.
 */
class ApiKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _configs = MutableStateFlow(loadAllConfigs())
    val configs: StateFlow<List<ApiProviderConfig>> = _configs.asStateFlow()

    private val _primaryProviderId = MutableStateFlow(prefs.getString("primary_provider", ApiProviderType.GEMINI.id) ?: ApiProviderType.GEMINI.id)
    val primaryProviderId: StateFlow<String> = _primaryProviderId.asStateFlow()

    private val _secondaryProviderId = MutableStateFlow(prefs.getString("secondary_provider", ApiProviderType.GEMINI.id) ?: ApiProviderType.GEMINI.id)
    val secondaryProviderId: StateFlow<String> = _secondaryProviderId.asStateFlow()

    private val _autoFallbackEnabled = MutableStateFlow(prefs.getBoolean("auto_fallback", true))
    val autoFallbackEnabled: StateFlow<Boolean> = _autoFallbackEnabled.asStateFlow()

    val isHardwareKeystoreReady: Boolean
        get() = try {
            getOrCreateSecretKey()
            true
        } catch (_: Exception) {
            false
        }

    fun getDecryptedKey(type: ApiProviderType): String? {
        val cipherB64 = prefs.getString("key_ct_${type.id}", null) ?: return null
        val ivB64 = prefs.getString("key_iv_${type.id}", null) ?: return null
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plain = cipher.doFinal(Base64.decode(cipherB64, Base64.NO_WRAP))
            String(plain, StandardCharsets.UTF_8).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun saveKey(type: ApiProviderType, rawKey: String): Result<Unit> {
        val cleaned = rawKey.trim()
        if (cleaned.length < 6) {
            return Result.failure(IllegalArgumentException("API key looks too short."))
        }
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encrypted = cipher.doFinal(cleaned.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            prefs.edit()
                .putString("key_ct_${type.id}", ctB64)
                .putString("key_iv_${type.id}", ivB64)
                .putString("key_mask_${type.id}", EndpointValidator.maskKey(cleaned))
                .putBoolean("enabled_${type.id}", true)
                .putString("health_${type.id}", ApiHealthStatus.NOT_CONFIGURED.name)
                .putString("msg_${type.id}", "Key encrypted in Android Keystore. Tap Test to verify live connection.")
                .apply()
            refresh()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not encrypt key with Android Keystore."))
        }
    }

    fun deleteKey(type: ApiProviderType) {
        prefs.edit()
            .remove("key_ct_${type.id}")
            .remove("key_iv_${type.id}")
            .remove("key_mask_${type.id}")
            .putString(
                "health_${type.id}",
                if (type == ApiProviderType.GEMINI || type == ApiProviderType.FIREBASE) {
                    ApiHealthStatus.SDK_MANAGED.name
                } else {
                    ApiHealthStatus.NOT_CONFIGURED.name
                }
            )
            .putString("msg_${type.id}", type.setupNote)
            .apply()
        if (_primaryProviderId.value == type.id && type != ApiProviderType.GEMINI) {
            setPrimaryProvider(ApiProviderType.GEMINI.id)
        }
        refresh()
    }

    fun deleteAllKeys() {
        val editor = prefs.edit()
        ApiProviderType.entries.forEach { type ->
            editor.remove("key_ct_${type.id}")
                .remove("key_iv_${type.id}")
                .remove("key_mask_${type.id}")
                .putString(
                    "health_${type.id}",
                    if (type == ApiProviderType.GEMINI || type == ApiProviderType.FIREBASE) {
                        ApiHealthStatus.SDK_MANAGED.name
                    } else {
                        ApiHealthStatus.NOT_CONFIGURED.name
                    }
                )
                .putString("msg_${type.id}", type.setupNote)
        }
        editor.putString("primary_provider", ApiProviderType.GEMINI.id)
        editor.putString("secondary_provider", ApiProviderType.GEMINI.id)
        editor.apply()
        _primaryProviderId.value = ApiProviderType.GEMINI.id
        _secondaryProviderId.value = ApiProviderType.GEMINI.id
        refresh()
    }

    fun setEnabled(type: ApiProviderType, enabled: Boolean) {
        prefs.edit().putBoolean("enabled_${type.id}", enabled).apply()
        refresh()
    }

    fun updateProviderSettings(
        type: ApiProviderType,
        model: String,
        endpoint: String
    ): Result<Unit> {
        val cleanedEndpoint = endpoint.trim()
        if (cleanedEndpoint.isNotBlank()) {
            val check = EndpointValidator.validateHttpsEndpoint(cleanedEndpoint)
            if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        }
        prefs.edit()
            .putString("model_${type.id}", model.trim().ifBlank { type.defaultModel })
            .putString("endpoint_${type.id}", cleanedEndpoint.ifBlank { type.defaultEndpoint })
            .apply()
        refresh()
        return Result.success(Unit)
    }

    fun setPrimaryProvider(providerId: String) {
        prefs.edit().putString("primary_provider", providerId).apply()
        _primaryProviderId.value = providerId
    }

    fun setSecondaryProvider(providerId: String) {
        prefs.edit().putString("secondary_provider", providerId).apply()
        _secondaryProviderId.value = providerId
    }

    fun setAutoFallback(enabled: Boolean) {
        prefs.edit().putBoolean("auto_fallback", enabled).apply()
        _autoFallbackEnabled.value = enabled
    }

    fun recordHealthResult(type: ApiProviderType, status: ApiHealthStatus, message: String) {
        prefs.edit()
            .putString("health_${type.id}", status.name)
            .putString("msg_${type.id}", message.take(240))
            .putLong("checked_${type.id}", System.currentTimeMillis())
            .apply()
        refresh()
    }

    fun recordUsage(type: ApiProviderType, success: Boolean, errorMessage: String? = null) {
        val reqs = prefs.getInt("usage_req_${type.id}", 0) + 1
        val errs = prefs.getInt("usage_err_${type.id}", 0) + if (success) 0 else 1
        val ed = prefs.edit()
            .putInt("usage_req_${type.id}", reqs)
            .putInt("usage_err_${type.id}", errs)
        if (!success && !errorMessage.isNullOrBlank()) {
            ed.putString("msg_${type.id}", errorMessage.take(240))
                .putString("health_${type.id}", ApiHealthStatus.ERROR.name)
        } else if (success && type != ApiProviderType.GEMINI && type != ApiProviderType.FIREBASE) {
            ed.putString("health_${type.id}", ApiHealthStatus.CONNECTED.name)
        }
        ed.apply()
        refresh()
    }

    fun getConfig(type: ApiProviderType): ApiProviderConfig =
        _configs.value.firstOrNull { it.type == type } ?: loadConfig(type)

    private fun refresh() {
        _configs.value = loadAllConfigs()
    }

    private fun loadAllConfigs(): List<ApiProviderConfig> =
        ApiProviderType.entries.map { loadConfig(it) }

    private fun loadConfig(type: ApiProviderType): ApiProviderConfig {
        val hasKey = !prefs.getString("key_ct_${type.id}", null).isNullOrBlank()
        val mask = prefs.getString("key_mask_${type.id}", "") ?: ""
        val enabled = prefs.getBoolean("enabled_${type.id}", true)
        val model = prefs.getString("model_${type.id}", type.defaultModel) ?: type.defaultModel
        val endpoint = prefs.getString("endpoint_${type.id}", type.defaultEndpoint) ?: type.defaultEndpoint
        val defaultHealth = when (type) {
            ApiProviderType.GEMINI, ApiProviderType.FIREBASE -> ApiHealthStatus.SDK_MANAGED
            else -> ApiHealthStatus.NOT_CONFIGURED
        }
        val rawHealth = prefs.getString("health_${type.id}", defaultHealth.name)
        val health = if (!enabled) {
            ApiHealthStatus.DISABLED
        } else {
            ApiHealthStatus.entries.firstOrNull { it.name == rawHealth } ?: defaultHealth
        }
        val checked = prefs.getLong("checked_${type.id}", 0L).takeIf { it > 0L }
        val msg = prefs.getString("msg_${type.id}", type.setupNote) ?: type.setupNote
        val reqs = prefs.getInt("usage_req_${type.id}", 0)
        val errs = prefs.getInt("usage_err_${type.id}", 0)

        return ApiProviderConfig(
            type = type,
            hasKey = hasKey,
            maskedKeyPreview = mask,
            enabled = enabled,
            selectedModel = model,
            customEndpoint = endpoint,
            healthStatus = health,
            lastCheckedAtMs = checked,
            lastMessage = msg,
            requestCount = reqs,
            errorCount = errs
        )
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
