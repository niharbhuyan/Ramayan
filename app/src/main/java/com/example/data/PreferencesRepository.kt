package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ramayan_prefs")

data class UserPreferences(
    val languageCode: String = "hi",
    val darkMode: Boolean? = null, // null = follow system
    val readerFontScale: Float = 1.0f,
    val speechRate: Float = 1.0f,
    val lastEpisodeId: String = "ep_01",
    val autoTranslateOnSwitch: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DARK_MODE_SET = booleanPreferencesKey("dark_mode_set")
        val DARK_MODE_VALUE = booleanPreferencesKey("dark_mode_value")
        val FONT_SCALE = floatPreferencesKey("reader_font_scale")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val LAST_EPISODE_ID = stringPreferencesKey("last_episode_id")
        val AUTO_TRANSLATE_ON_SWITCH = booleanPreferencesKey("auto_translate_on_switch")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val darkMode = if (prefs[Keys.DARK_MODE_SET] == true) {
            prefs[Keys.DARK_MODE_VALUE] ?: false
        } else {
            null
        }
        UserPreferences(
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "hi",
            darkMode = darkMode,
            readerFontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.5f),
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.7f, 1.6f),
            lastEpisodeId = prefs[Keys.LAST_EPISODE_ID] ?: "ep_01",
            autoTranslateOnSwitch = prefs[Keys.AUTO_TRANSLATE_ON_SWITCH] ?: true
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.DARK_MODE_SET] = true
            it[Keys.DARK_MODE_VALUE] = enabled
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.5f) }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.7f, 1.6f) }
    }

    suspend fun setLastEpisodeId(episodeId: String) {
        context.dataStore.edit { it[Keys.LAST_EPISODE_ID] = episodeId }
    }

    suspend fun setAutoTranslateOnSwitch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_TRANSLATE_ON_SWITCH] = enabled }
    }
}
