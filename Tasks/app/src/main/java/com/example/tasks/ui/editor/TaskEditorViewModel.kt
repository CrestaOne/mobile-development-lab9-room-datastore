package com.example.tasks.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasks.TasksApplication
import com.example.tasks.data.TaskRepository
import com.example.tasks.model.TaskItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class TaskEditorViewModel(
    private val taskRepository: TaskRepository,
    private val taskId: Long?,
    dateEpochDay: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TaskEditorUiState(
            taskId = taskId,
            dateEpochDay = dateEpochDay,
            isLoading = taskId != null
        )
    )
    val uiState: StateFlow<TaskEditorUiState> = _uiState.asStateFlow()

    init {
        if (taskId != null) {
            viewModelScope.launch {
                val task = taskRepository.getTask(taskId)
                if (task == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true) }
                } else {
                    _uiState.update {
                        it.copy(
                            taskId = task.id,
                            title = task.title,
                            description = task.description,
                            timeMinutes = task.timeMinutes,
                            dateEpochDay = task.date.toEpochDay(),
                            isLoading = false,
                            notFound = false
                        )
                    }
                }
            }
        }
    }

    fun updateTitle(title: String) {
        _uiState.update { it.copy(title = title, titleError = false, saveFailed = false) }
    }

    fun updateDescription(description: String) {
        _uiState.update {
            it.copy(description = description, descriptionError = false, saveFailed = false)
        }
    }

    fun updateTime(minutesOfDay: Int) {
        _uiState.update { it.copy(timeMinutes = minutesOfDay.coerceIn(0, 1439)) }
    }

    /**
     * Проверяет ввод и сохраняет задачу в Room. Возвращает true, когда экран
     * можно закрыть. Исключения базы данных показываются пользователю.
     */
    suspend fun save(): Boolean {
        val state = _uiState.value
        val titleError = state.title.isBlank()
        val descriptionError = state.description.isBlank()
        if (titleError || descriptionError) {
            _uiState.update {
                it.copy(titleError = titleError, descriptionError = descriptionError)
            }
            return false
        }
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        return try {
            val task = TaskItem(
                id = state.taskId ?: 0L,
                title = state.title.trim(),
                description = state.description.trim(),
                date = LocalDate.ofEpochDay(state.dateEpochDay),
                timeMinutes = state.timeMinutes
            )
            if (state.taskId == null) {
                taskRepository.insertTask(task)
            } else {
                taskRepository.updateTask(task)
            }
            _uiState.update { it.copy(isSaving = false) }
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            false
        }
    }

    companion object {
        const val DEFAULT_TIME_MINUTES = 12 * 60

        fun factory(taskId: Long?, dateEpochDay: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val application = this[APPLICATION_KEY] as TasksApplication
                    TaskEditorViewModel(
                        taskRepository = application.container.taskRepository,
                        taskId = taskId,
                        dateEpochDay = dateEpochDay
                    )
                }
            }
    }
}
