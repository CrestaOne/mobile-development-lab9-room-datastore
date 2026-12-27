package com.example.tasks

import com.example.tasks.fake.FakeTaskRepository
import com.example.tasks.model.TaskItem
import com.example.tasks.ui.editor.TaskEditorViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class TaskEditorViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val selectedDate = LocalDate.of(2026, 12, 30)

    @Test
    fun newTask_hasSelectedDateAndDefaultTime() {
        val viewModel = TaskEditorViewModel(
            taskRepository = FakeTaskRepository(),
            taskId = null,
            dateEpochDay = selectedDate.toEpochDay()
        )
        val state = viewModel.uiState.value
        assertTrue(state.isNew)
        assertEquals(selectedDate, state.date)
        assertEquals(TaskEditorViewModel.DEFAULT_TIME_MINUTES, state.timeMinutes)
        assertFalse(state.isLoading)
    }

    @Test
    fun saveNewTask_trimsFieldsAndInsertsTask() = runTest {
        val repository = FakeTaskRepository()
        val viewModel = TaskEditorViewModel(repository, null, selectedDate.toEpochDay())
        viewModel.updateTitle("  Встреча команды  ")
        viewModel.updateDescription("  Обсудить план работ  ")
        viewModel.updateTime(9 * 60 + 30)

        val saved = viewModel.save()

        assertTrue(saved)
        val inserted = repository.inserted.single()
        assertEquals("Встреча команды", inserted.title)
        assertEquals("Обсудить план работ", inserted.description)
        assertEquals(selectedDate, inserted.date)
        assertEquals(570, inserted.timeMinutes)
        assertTrue(repository.updated.isEmpty())
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun saveWithBlankFields_showsErrorsAndDoesNotWrite() = runTest {
        val repository = FakeTaskRepository()
        val viewModel = TaskEditorViewModel(repository, null, selectedDate.toEpochDay())
        viewModel.updateTitle("   ")
        viewModel.updateDescription("")

        val saved = viewModel.save()

        assertFalse(saved)
        assertTrue(viewModel.uiState.value.titleError)
        assertTrue(viewModel.uiState.value.descriptionError)
        assertTrue(repository.inserted.isEmpty())

        viewModel.updateTitle("Встреча")
        assertFalse(viewModel.uiState.value.titleError)
        assertTrue(viewModel.uiState.value.descriptionError)
        viewModel.updateDescription("Описание")
        assertFalse(viewModel.uiState.value.descriptionError)
    }

    @Test
    fun editTask_loadsExistingValues() = runTest {
        val task = TaskItem(
            id = 7L,
            title = "Исходная задача",
            description = "Исходное описание",
            date = selectedDate,
            timeMinutes = 14 * 60 + 15
        )
        val viewModel = TaskEditorViewModel(FakeTaskRepository(listOf(task)), 7L, 0L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isNew)
        assertEquals(7L, state.taskId)
        assertEquals("Исходная задача", state.title)
        assertEquals("Исходное описание", state.description)
        assertEquals(selectedDate, state.date)
        assertEquals(855, state.timeMinutes)
        assertFalse(state.isLoading)
        assertFalse(state.notFound)
    }

    @Test
    fun editTask_saveUpdatesExistingRow() = runTest {
        val task = TaskItem(
            id = 7L,
            title = "Исходная задача",
            description = "Исходное описание",
            date = selectedDate,
            timeMinutes = 14 * 60
        )
        val repository = FakeTaskRepository(listOf(task))
        val viewModel = TaskEditorViewModel(repository, 7L, 0L)
        advanceUntilIdle()
        viewModel.updateTitle("Изменённая задача")
        viewModel.updateDescription("Новое описание")
        viewModel.updateTime(10 * 60 + 45)

        val saved = viewModel.save()

        assertTrue(saved)
        val updated = repository.updated.single()
        assertEquals(7L, updated.id)
        assertEquals("Изменённая задача", updated.title)
        assertEquals("Новое описание", updated.description)
        assertEquals(selectedDate, updated.date)
        assertEquals(645, updated.timeMinutes)
        assertTrue(repository.inserted.isEmpty())
    }

    @Test
    fun missingTask_showsNotFound() = runTest {
        val viewModel = TaskEditorViewModel(FakeTaskRepository(), 999L, 0L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.notFound)
        assertFalse(state.isLoading)
    }

    @Test
    fun databaseFailure_showsSaveErrorAndReturnsFalse() = runTest {
        val repository = FakeTaskRepository().apply { failInsert = true }
        val viewModel = TaskEditorViewModel(repository, null, selectedDate.toEpochDay())
        viewModel.updateTitle("Встреча")
        viewModel.updateDescription("Описание")

        val saved = viewModel.save()

        assertFalse(saved)
        assertTrue(viewModel.uiState.value.saveFailed)
        assertFalse(viewModel.uiState.value.isSaving)
        assertTrue(repository.inserted.isEmpty())
    }
}
