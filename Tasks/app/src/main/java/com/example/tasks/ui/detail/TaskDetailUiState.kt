package com.example.tasks.ui.detail

import com.example.tasks.model.TaskItem

sealed interface TaskDetailUiState {
    data object Loading : TaskDetailUiState
    data class Success(val task: TaskItem) : TaskDetailUiState
    data object NotFound : TaskDetailUiState
}
