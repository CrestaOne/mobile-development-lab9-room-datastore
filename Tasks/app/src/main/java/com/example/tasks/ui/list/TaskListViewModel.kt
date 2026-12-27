package com.example.tasks.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasks.TasksApplication
import com.example.tasks.data.SettingsRepository
import com.example.tasks.data.TaskRepository
import com.example.tasks.model.DateProvider
import com.example.tasks.model.TaskSortMode
import com.example.tasks.model.UserSettings
import com.example.tasks.model.clampToDateRange
import com.example.tasks.model.sortTasks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TaskListViewModel(
    private val taskRepository: TaskRepository,
    private val settingsRepository: SettingsRepository,
    dateProvider: DateProvider = DateProvider { LocalDate.now() }
) : ViewModel() {

    val today: LocalDate = dateProvider.today()
    private val selectedDate = MutableStateFlow(today)
    private val sortMode = MutableStateFlow(TaskSortMode.DATE_ASC)
    private val isReady = MutableStateFlow(false)

    private val tasksFlow = selectedDate.flatMapLatest { date ->
        taskRepository.observeTasksForDate(date.toEpochDay())
    }

    val uiState: StateFlow<TaskListUiState> = combine(
        selectedDate,
        sortMode,
        tasksFlow,
        isReady
    ) { date, mode, tasks, ready ->
        TaskListUiState(
            today = today,
            selectedDate = date,
            sortMode = mode,
            tasks = if (ready) sortTasks(tasks, mode) else emptyList(),
            isLoading = !ready
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TaskListUiState(today = today, selectedDate = today)
    )

    init {
        viewModelScope.launch {
            val saved = settingsRepository.settings.first()
            val restored = saved.selectedDateEpochDay
                ?.let { epochDay -> LocalDate.ofEpochDay(epochDay) }
                ?.let { date -> clampToDateRange(date, today) }
                ?: today
            selectedDate.value = restored
            sortMode.value = saved.sortMode
            isReady.value = true
            if (saved.selectedDateEpochDay != restored.toEpochDay()) {
                settingsRepository.setSelectedDate(restored.toEpochDay())
            }
        }
    }

    /** Выбор дня из календаря или свайпа. Выбранная дата сразу сохраняется в DataStore. */
    fun selectDate(date: LocalDate) {
        val clamped = clampToDateRange(date, today)
        if (clamped == selectedDate.value) return
        selectedDate.value = clamped
        viewModelScope.launch {
            settingsRepository.setSelectedDate(clamped.toEpochDay())
        }
    }

    /** Режим сортировки сохраняется в DataStore и применяется к уже загруженному списку. */
    fun setSortMode(mode: TaskSortMode) {
        if (mode == sortMode.value) return
        sortMode.value = mode
        viewModelScope.launch {
            settingsRepository.setSortMode(mode)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as TasksApplication
                TaskListViewModel(
                    taskRepository = application.container.taskRepository,
                    settingsRepository = application.container.settingsRepository
                )
            }
        }
    }
}
