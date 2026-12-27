package com.example.tasks.fake

import com.example.tasks.data.SettingsRepository
import com.example.tasks.model.TaskSortMode
import com.example.tasks.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    val savedDates = mutableListOf<Long>()
    val savedModes = mutableListOf<TaskSortMode>()

    override val settings: Flow<UserSettings> = state

    override suspend fun setSelectedDate(epochDay: Long) {
        savedDates += epochDay
        state.value = state.value.copy(selectedDateEpochDay = epochDay)
    }

    override suspend fun setSortMode(mode: TaskSortMode) {
        savedModes += mode
        state.value = state.value.copy(sortMode = mode)
    }
}
