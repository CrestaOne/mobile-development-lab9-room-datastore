package com.example.tasks.ui.list

import com.example.tasks.model.TaskItem
import com.example.tasks.model.TaskSortMode
import java.time.LocalDate

data class TaskListUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val sortMode: TaskSortMode = TaskSortMode.DATE_ASC,
    val tasks: List<TaskItem> = emptyList(),
    val isLoading: Boolean = true
)
