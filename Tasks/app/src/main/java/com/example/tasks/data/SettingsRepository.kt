package com.example.tasks.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tasks.model.TaskSortMode
import com.example.tasks.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setSelectedDate(epochDay: Long)
    suspend fun setSortMode(mode: TaskSortMode)
}

/**
 * Настройки хранятся в Preferences DataStore. Готовый экземпляр DataStore
 * передаётся сюда через конструктор, а не создаётся внутри репозитория.
 */
class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val savedMode = preferences[sortModeKey]
            UserSettings(
                selectedDateEpochDay = preferences[selectedDateKey],
                sortMode = TaskSortMode.entries.firstOrNull { it.name == savedMode }
                    ?: TaskSortMode.DATE_ASC
            )
        }

    override suspend fun setSelectedDate(epochDay: Long) {
        dataStore.edit { preferences -> preferences[selectedDateKey] = epochDay }
    }

    override suspend fun setSortMode(mode: TaskSortMode) {
        dataStore.edit { preferences -> preferences[sortModeKey] = mode.name }
    }

    private companion object {
        val selectedDateKey = longPreferencesKey("selected_date_epoch_day")
        val sortModeKey = stringPreferencesKey("sort_mode")
    }
}
