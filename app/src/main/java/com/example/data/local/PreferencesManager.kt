package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.AIModelOption
import com.example.data.ai.AvatarEnvironment
import com.example.data.ai.AvatarQuality
import com.example.data.ai.AvatarStyle
import com.example.data.ai.CompanionLanguage
import com.example.data.ai.KaveriMode
import com.example.data.ai.KaveriPersonality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kaveriDataStore: DataStore<Preferences> by preferencesDataStore(name = "kaveri_prefs")

data class KaveriPreferences(
    val nickname: String = "Friend",
    val personality: KaveriPersonality = KaveriPersonality.CARING,
    val activeMode: KaveriMode = KaveriMode.CHAT,
    val language: CompanionLanguage = CompanionLanguage.HINGLISH,
    val preferredModel: AIModelOption = AIModelOption.GEMINI_HYDROGEN,
    val customInstructions: String = "",
    val memoryEnabled: Boolean = true,
    val cloudSyncEnabled: Boolean = true,
    val privacyMode: Boolean = false,
    val autoSpeakReplies: Boolean = false,
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.05f,
    val avatarStyle: AvatarStyle = AvatarStyle.CYBER,
    val avatarEnvironment: AvatarEnvironment = AvatarEnvironment.AI_LAB,
    val avatarQuality: AvatarQuality = AvatarQuality.HIGH,
    val avatarEnabled: Boolean = true,
    val animationEnabled: Boolean = true,
    val lipSyncEnabled: Boolean = true,
    val batterySaverMode: Boolean = false,
    val lowRamMode: Boolean = false,
    val darkTheme: Boolean = true,
    val reducedMotion: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val offlineMode: Boolean = false,
    val continuousConversation: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val NICKNAME = stringPreferencesKey("nickname")
        val PERSONALITY = stringPreferencesKey("personality")
        val MODE = stringPreferencesKey("active_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val MODEL = stringPreferencesKey("preferred_model")
        val CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val AVATAR_STYLE = stringPreferencesKey("avatar_style")
        val AVATAR_ENV = stringPreferencesKey("avatar_env")
        val AVATAR_QUALITY = stringPreferencesKey("avatar_quality")
        val AVATAR_ENABLED = booleanPreferencesKey("avatar_enabled")
        val ANIMATION_ENABLED = booleanPreferencesKey("animation_enabled")
        val LIP_SYNC_ENABLED = booleanPreferencesKey("lip_sync_enabled")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val LOW_RAM = booleanPreferencesKey("low_ram")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
    }

    val preferencesFlow: Flow<KaveriPreferences> = context.kaveriDataStore.data.map { prefs ->
        KaveriPreferences(
            nickname = prefs[Keys.NICKNAME] ?: "Friend",
            personality = enumOrDefault(prefs[Keys.PERSONALITY], KaveriPersonality.CARING),
            activeMode = enumOrDefault(prefs[Keys.MODE], KaveriMode.CHAT),
            language = enumOrDefault(prefs[Keys.LANGUAGE], CompanionLanguage.HINGLISH),
            preferredModel = enumOrDefault(prefs[Keys.MODEL], AIModelOption.GEMINI_HYDROGEN),
            customInstructions = prefs[Keys.CUSTOM_INSTRUCTIONS] ?: "",
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: true,
            privacyMode = prefs[Keys.PRIVACY_MODE] ?: false,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.05f,
            avatarStyle = enumOrDefault(prefs[Keys.AVATAR_STYLE], AvatarStyle.CYBER),
            avatarEnvironment = enumOrDefault(prefs[Keys.AVATAR_ENV], AvatarEnvironment.AI_LAB),
            avatarQuality = enumOrDefault(prefs[Keys.AVATAR_QUALITY], AvatarQuality.HIGH),
            avatarEnabled = prefs[Keys.AVATAR_ENABLED] ?: true,
            animationEnabled = prefs[Keys.ANIMATION_ENABLED] ?: true,
            lipSyncEnabled = prefs[Keys.LIP_SYNC_ENABLED] ?: true,
            batterySaverMode = prefs[Keys.BATTERY_SAVER] ?: false,
            lowRamMode = prefs[Keys.LOW_RAM] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: false,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: false
        )
    }

    suspend fun update(transform: (KaveriPreferences) -> KaveriPreferences) {
        context.kaveriDataStore.edit { prefs ->
            val current = KaveriPreferences(
                nickname = prefs[Keys.NICKNAME] ?: "Friend",
                personality = enumOrDefault(prefs[Keys.PERSONALITY], KaveriPersonality.CARING),
                activeMode = enumOrDefault(prefs[Keys.MODE], KaveriMode.CHAT),
                language = enumOrDefault(prefs[Keys.LANGUAGE], CompanionLanguage.HINGLISH),
                preferredModel = enumOrDefault(prefs[Keys.MODEL], AIModelOption.GEMINI_HYDROGEN),
                customInstructions = prefs[Keys.CUSTOM_INSTRUCTIONS] ?: "",
                memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
                cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: true,
                privacyMode = prefs[Keys.PRIVACY_MODE] ?: false,
                autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
                voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
                voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.05f,
                avatarStyle = enumOrDefault(prefs[Keys.AVATAR_STYLE], AvatarStyle.CYBER),
                avatarEnvironment = enumOrDefault(prefs[Keys.AVATAR_ENV], AvatarEnvironment.AI_LAB),
                avatarQuality = enumOrDefault(prefs[Keys.AVATAR_QUALITY], AvatarQuality.HIGH),
                avatarEnabled = prefs[Keys.AVATAR_ENABLED] ?: true,
                animationEnabled = prefs[Keys.ANIMATION_ENABLED] ?: true,
                lipSyncEnabled = prefs[Keys.LIP_SYNC_ENABLED] ?: true,
                batterySaverMode = prefs[Keys.BATTERY_SAVER] ?: false,
                lowRamMode = prefs[Keys.LOW_RAM] ?: false,
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
                reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
                quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: false,
                offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
                continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: false
            )
            val next = transform(current)
            prefs[Keys.NICKNAME] = next.nickname.trim().take(40).ifBlank { "Friend" }
            prefs[Keys.PERSONALITY] = next.personality.name
            prefs[Keys.MODE] = next.activeMode.name
            prefs[Keys.LANGUAGE] = next.language.name
            prefs[Keys.MODEL] = next.preferredModel.name
            prefs[Keys.CUSTOM_INSTRUCTIONS] = next.customInstructions.take(1000)
            prefs[Keys.MEMORY_ENABLED] = next.memoryEnabled
            prefs[Keys.CLOUD_SYNC_ENABLED] = next.cloudSyncEnabled
            prefs[Keys.PRIVACY_MODE] = next.privacyMode
            prefs[Keys.AUTO_SPEAK] = next.autoSpeakReplies
            prefs[Keys.VOICE_SPEED] = next.voiceSpeed.coerceIn(0.6f, 1.8f)
            prefs[Keys.VOICE_PITCH] = next.voicePitch.coerceIn(0.6f, 1.6f)
            prefs[Keys.AVATAR_STYLE] = next.avatarStyle.name
            prefs[Keys.AVATAR_ENV] = next.avatarEnvironment.name
            prefs[Keys.AVATAR_QUALITY] = next.avatarQuality.name
            prefs[Keys.AVATAR_ENABLED] = next.avatarEnabled
            prefs[Keys.ANIMATION_ENABLED] = next.animationEnabled
            prefs[Keys.LIP_SYNC_ENABLED] = next.lipSyncEnabled
            prefs[Keys.BATTERY_SAVER] = next.batterySaverMode
            prefs[Keys.LOW_RAM] = next.lowRamMode
            prefs[Keys.DARK_THEME] = next.darkTheme
            prefs[Keys.REDUCED_MOTION] = next.reducedMotion
            prefs[Keys.QUIET_HOURS] = next.quietHoursEnabled
            prefs[Keys.OFFLINE_MODE] = next.offlineMode
            prefs[Keys.CONTINUOUS_CONVERSATION] = next.continuousConversation
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default
}
