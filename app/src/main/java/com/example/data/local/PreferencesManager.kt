package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cinemaDataStore: DataStore<Preferences> by preferencesDataStore(name = "secret_cinema_prefs")

data class LocalSettings(
    val onboardingCompleted: Boolean = false,
    val preferredQuality: String = "auto",
    val preferredLanguage: String = "en",
    val subtitlesEnabled: Boolean = true,
    val autoplayTrailers: Boolean = false,
    val searchHistory: List<String> = emptyList()
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PREFERRED_QUALITY = stringPreferencesKey("preferred_quality")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val AUTOPLAY_TRAILERS = booleanPreferencesKey("autoplay_trailers")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
    }

    private fun resumeKey(movieId: String) = longPreferencesKey("resume_ms_$movieId")
    private fun durationKey(movieId: String) = longPreferencesKey("duration_ms_$movieId")

    val settingsFlow: Flow<LocalSettings> = context.cinemaDataStore.data.map { prefs ->
        val historyRaw = prefs[Keys.SEARCH_HISTORY].orEmpty()
        LocalSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            preferredQuality = prefs[Keys.PREFERRED_QUALITY] ?: "auto",
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "en",
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            autoplayTrailers = prefs[Keys.AUTOPLAY_TRAILERS] ?: false,
            searchHistory = historyRaw.split("||").map { it.trim() }.filter { it.isNotEmpty() }
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.cinemaDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setPreferredQuality(quality: String) {
        val safe = quality.lowercase().takeIf { it in listOf("auto", "1080p", "720p", "480p") } ?: "auto"
        context.cinemaDataStore.edit { it[Keys.PREFERRED_QUALITY] = safe }
    }

    suspend fun setPreferredLanguage(lang: String) {
        context.cinemaDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = lang.take(10) }
    }

    suspend fun setSubtitlesEnabled(enabled: Boolean) {
        context.cinemaDataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    suspend fun setAutoplayTrailers(enabled: Boolean) {
        context.cinemaDataStore.edit { it[Keys.AUTOPLAY_TRAILERS] = enabled }
    }

    suspend fun addSearchQuery(query: String) {
        val cleaned = query.trim().replace("||", " ").take(80)
        if (cleaned.isEmpty()) return
        context.cinemaDataStore.edit { prefs ->
            val current = prefs[Keys.SEARCH_HISTORY].orEmpty()
                .split("||")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(cleaned, ignoreCase = true) }
            val updated = (listOf(cleaned) + current).take(12)
            prefs[Keys.SEARCH_HISTORY] = updated.joinToString("||")
        }
    }

    suspend fun clearSearchHistory() {
        context.cinemaDataStore.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    suspend fun savePlaybackPosition(movieId: String, positionMs: Long, durationMs: Long) {
        context.cinemaDataStore.edit { prefs ->
            prefs[resumeKey(movieId)] = positionMs.coerceAtLeast(0L)
            if (durationMs > 0L) {
                prefs[durationKey(movieId)] = durationMs
            }
        }
    }

    suspend fun getPlaybackPosition(movieId: String): Pair<Long, Long> {
        val prefs = context.cinemaDataStore.data.first()
        return (prefs[resumeKey(movieId)] ?: 0L) to (prefs[durationKey(movieId)] ?: 0L)
    }
}
