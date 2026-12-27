package com.example.tasks.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tasks.TasksApplication
import com.example.tasks.data.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class TaskDetailViewModel(
    private val taskRepository: TaskRepository,
    taskId: Long
) : ViewModel() {

    val uiState: StateFlow<TaskDetailUiState> = taskRepository.observeTask(taskId)
        .map { task ->
            if (task == null) TaskDetailUiState.NotFound else TaskDetailUiState.Success(task)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = TaskDetailUiState.Loading
        )

    /** Удаление выполняет корутина экрана; после него пользователь возвращается к списку. */
    suspend fun deleteTask() {
        val current = uiState.value as? TaskDetailUiState.Success ?: return
        taskRepository.deleteTask(current.task)
    }

    companion object {
        fun factory(taskId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as TasksApplication
                TaskDetailViewModel(
                    taskRepository = application.container.taskRepository,
                    taskId = taskId
                )
            }
        }
    }
}
