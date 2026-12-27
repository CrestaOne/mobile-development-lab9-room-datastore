package com.example.tasks.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

private val Context.taskSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "task_settings"
)

interface AppContainer {
    val taskRepository: TaskRepository
    val settingsRepository: SettingsRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    private val applicationContext = context.applicationContext
    private val settingsDataStore: DataStore<Preferences> = applicationContext.taskSettingsDataStore

    override val taskRepository: TaskRepository by lazy {
        OfflineTaskRepository(TasksDatabase.getDatabase(applicationContext).taskDao())
    }

    override val settingsRepository: SettingsRepository by lazy {
        UserPreferencesRepository(settingsDataStore)
    }
}
