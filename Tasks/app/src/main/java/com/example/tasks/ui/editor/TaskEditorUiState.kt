package com.example.tasks.ui.editor

import java.time.LocalDate

data class TaskEditorUiState(
    val taskId: Long? = null,
    val title: String = "",
    val description: String = "",
    val timeMinutes: Int = TaskEditorViewModel.DEFAULT_TIME_MINUTES,
    val dateEpochDay: Long,
    val isLoading: Boolean = false,
    val titleError: Boolean = false,
    val descriptionError: Boolean = false,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false
) {
    val isNew: Boolean get() = taskId == null
    val date: LocalDate get() = LocalDate.ofEpochDay(dateEpochDay)
}
