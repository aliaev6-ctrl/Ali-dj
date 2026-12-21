package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.localization.AppLanguage
import com.example.core.localization.ConversationLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_settings"
)

data class JarvisSettings(
    val language: AppLanguage = defaultDeviceLanguage(),
    val voiceLanguage: ConversationLanguage = ConversationLanguage.AUTO,
    val autoSpeakResponses: Boolean = true,
    val continuousVoiceMode: Boolean = false,
    val speechRate: Float = 0.96f,
    val speechPitch: Float = 0.90f,
    val hapticFeedback: Boolean = true,
    val enhancedCoreGlow: Boolean = true,
    val backendMode: AiBackendMode = AiBackendMode.GEMINI_AI,
    val cloudSyncEnabled: Boolean = true,
    val useLongTermMemory: Boolean = true
)

enum class AiBackendMode(val id: String) {
    GEMINI_AI("gemini_ai"),
    LOCAL_DEMO("local_demo");

    companion object {
        fun fromId(id: String?): AiBackendMode = when (id) {
            LOCAL_DEMO.id -> LOCAL_DEMO
            GEMINI_AI.id, "remote_backend" -> GEMINI_AI
            else -> GEMINI_AI
        }
    }
}

private fun defaultDeviceLanguage(): AppLanguage {
    return if (Locale.getDefault().language.equals("ru", ignoreCase = true)) {
        AppLanguage.RUSSIAN
    } else {
        AppLanguage.ENGLISH
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language_code")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice_mode")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val ENHANCED_CORE_GLOW = booleanPreferencesKey("enhanced_core_glow")
        val BACKEND_MODE = stringPreferencesKey("backend_mode")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val USE_LONG_TERM_MEMORY = booleanPreferencesKey("use_long_term_memory")
    }

    val settingsFlow: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettings(
            language = prefs[Keys.LANGUAGE]?.let { AppLanguage.fromCode(it) }
                ?: defaultDeviceLanguage(),
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE]?.let { ConversationLanguage.fromCode(it) }
                ?: ConversationLanguage.AUTO,
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            continuousVoiceMode = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 0.96f).coerceIn(0.6f, 1.5f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 0.90f).coerceIn(0.6f, 1.4f),
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            enhancedCoreGlow = prefs[Keys.ENHANCED_CORE_GLOW] ?: true,
            backendMode = AiBackendMode.fromId(prefs[Keys.BACKEND_MODE]),
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: true,
            useLongTermMemory = prefs[Keys.USE_LONG_TERM_MEMORY] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setVoiceLanguage(language: ConversationLanguage) {
        context.jarvisDataStore.edit { it[Keys.VOICE_LANGUAGE] = language.code }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setContinuousVoiceMode(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.6f, 1.4f) }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setEnhancedCoreGlow(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.ENHANCED_CORE_GLOW] = enabled }
    }

    suspend fun setBackendMode(mode: AiBackendMode) {
        context.jarvisDataStore.edit { it[Keys.BACKEND_MODE] = mode.id }
    }

    suspend fun setCloudSyncEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CLOUD_SYNC_ENABLED] = enabled }
    }

    suspend fun setUseLongTermMemory(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.USE_LONG_TERM_MEMORY] = enabled }
    }
}
