package com.pro.neurotune.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

data class LastPlayedState(
    val songId: Long = -1L,
    val position: Long = 0L,
    val isShuffle: Boolean = false,
    val isRepeatOne: Boolean = false
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferenceKeys {
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION = longPreferencesKey("last_position")
        val IS_SHUFFLE = booleanPreferencesKey("is_shuffle")
        val IS_REPEAT_ONE = booleanPreferencesKey("is_repeat_one")
    }

    val lastPlayedState: Flow<LastPlayedState> = context.dataStore.data.map { preferences ->
        LastPlayedState(
            songId = preferences[PreferenceKeys.LAST_SONG_ID] ?: -1L,
            position = preferences[PreferenceKeys.LAST_POSITION] ?: 0L,
            isShuffle = preferences[PreferenceKeys.IS_SHUFFLE] ?: false,
            isRepeatOne = preferences[PreferenceKeys.IS_REPEAT_ONE] ?: false
        )
    }

    suspend fun saveLastPlayedSong(songId: Long, position: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferenceKeys.LAST_SONG_ID] = songId
            preferences[PreferenceKeys.LAST_POSITION] = position
        }
    }

    suspend fun savePlayerModes(isShuffle: Boolean, isRepeatOne: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferenceKeys.IS_SHUFFLE] = isShuffle
            preferences[PreferenceKeys.IS_REPEAT_ONE] = isRepeatOne
        }
    }
}
