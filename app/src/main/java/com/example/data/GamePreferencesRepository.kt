package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BoardBackground
import com.example.model.UserRecords
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.pinForgeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pinforge_preferences",
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = longPreferencesKey("best_score")
        val DEEPEST_FLOOR = intPreferencesKey("deepest_floor")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val BOARD_BACKGROUND = stringPreferencesKey("board_background")
    }

    val recordsFlow: Flow<UserRecords> = context.pinForgeDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            UserRecords(
                bestScore = prefs[Keys.BEST_SCORE] ?: 0L,
                deepestFloor = prefs[Keys.DEEPEST_FLOOR] ?: 0,
                totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                boardBackground = BoardBackground.fromStoredName(prefs[Keys.BOARD_BACKGROUND]),
            )
        }

    suspend fun recordRunResult(score: Long, floorReached: Int) {
        context.pinForgeDataStore.edit { prefs ->
            val currentBest = prefs[Keys.BEST_SCORE] ?: 0L
            val currentDeepest = prefs[Keys.DEEPEST_FLOOR] ?: 0
            val currentRuns = prefs[Keys.TOTAL_RUNS] ?: 0
            if (score > currentBest) prefs[Keys.BEST_SCORE] = score
            if (floorReached > currentDeepest) prefs[Keys.DEEPEST_FLOOR] = floorReached
            prefs[Keys.TOTAL_RUNS] = currentRuns + 1
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.pinForgeDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.pinForgeDataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.pinForgeDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setBoardBackground(background: BoardBackground) {
        context.pinForgeDataStore.edit { prefs ->
            prefs[Keys.BOARD_BACKGROUND] = background.name
        }
    }
}
