package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AssistantLanguage(val displayName: String, val speechLocaleTag: String) {
    HINGLISH("Hinglish", "hi-IN"),
    HINDI("Hindi (हिंदी)", "hi-IN"),
    ENGLISH("English", "en-IN")
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val preferredLanguage: AssistantLanguage = AssistantLanguage.HINGLISH,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val selectedTtsVoiceName: String = "",
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.05f,
    val wakePhraseMonitorEnabled: Boolean = false,
    val sensitiveMemoryConsent: Boolean = false,
    val customProxyUrl: String = ""
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maya_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_TTS_VOICE = stringPreferencesKey("selected_tts_voice")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val WAKE_PHRASE_ENABLED = booleanPreferencesKey("wake_phrase_enabled")
        val SENSITIVE_MEMORY_CONSENT = booleanPreferencesKey("sensitive_memory_consent")
        val CUSTOM_PROXY_URL = stringPreferencesKey("custom_proxy_url")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE]?.let { name ->
                    AssistantLanguage.entries.find { it.name == name }
                } ?: AssistantLanguage.HINGLISH,
                themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                    AppThemeMode.entries.find { it.name == name }
                } ?: AppThemeMode.DARK,
                selectedTtsVoiceName = prefs[Keys.SELECTED_TTS_VOICE] ?: "",
                ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
                ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.05f,
                wakePhraseMonitorEnabled = prefs[Keys.WAKE_PHRASE_ENABLED] ?: false,
                sensitiveMemoryConsent = prefs[Keys.SENSITIVE_MEMORY_CONSENT] ?: false,
                customProxyUrl = prefs[Keys.CUSTOM_PROXY_URL] ?: ""
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setPreferredLanguage(language: AssistantLanguage) {
        context.dataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSelectedTtsVoice(voiceName: String) {
        context.dataStore.edit { it[Keys.SELECTED_TTS_VOICE] = voiceName }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.dataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setWakePhraseMonitorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WAKE_PHRASE_ENABLED] = enabled }
    }

    suspend fun setSensitiveMemoryConsent(consented: Boolean) {
        context.dataStore.edit { it[Keys.SENSITIVE_MEMORY_CONSENT] = consented }
    }

    suspend fun setCustomProxyUrl(url: String) {
        context.dataStore.edit { it[Keys.CUSTOM_PROXY_URL] = url.trim() }
    }
}
