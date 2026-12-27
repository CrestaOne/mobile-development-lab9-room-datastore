package com.example.tasks

import com.example.tasks.fake.FakeTaskRepository
import com.example.tasks.model.TaskItem
import com.example.tasks.ui.detail.TaskDetailUiState
import com.example.tasks.ui.detail.TaskDetailViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class TaskDetailViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val task = TaskItem(
        id = 3L,
        title = "Встреча",
        description = "Обсудить план",
        date = LocalDate.of(2026, 12, 28),
        timeMinutes = 10 * 60 + 30
    )

    @Test
    fun existingTask_emitsSuccessState() = runTest {
        val viewModel = TaskDetailViewModel(FakeTaskRepository(listOf(task)), 3L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is TaskDetailUiState.Success)
        assertEquals(task, (state as TaskDetailUiState.Success).task)
    }

    @Test
    fun missingTask_emitsNotFound() = runTest {
        val viewModel = TaskDetailViewModel(FakeTaskRepository(), 42L)
        advanceUntilIdle()

        assertEquals(TaskDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun deleteTask_removesTaskAndStateBecomesNotFound() = runTest {
        val repository = FakeTaskRepository(listOf(task))
        val viewModel = TaskDetailViewModel(repository, 3L)
        advanceUntilIdle()

        viewModel.deleteTask()
        advanceUntilIdle()

        assertEquals(listOf(task), repository.deleted)
        assertEquals(TaskDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun databaseUpdate_isReflectedOnDetailsScreen() = runTest {
        val repository = FakeTaskRepository(listOf(task))
        val viewModel = TaskDetailViewModel(repository, 3L)
        advanceUntilIdle()
        val changed = task.copy(title = "Встреча перенесена", timeMinutes = 11 * 60)

        repository.tasks.value = listOf(changed)
        advanceUntilIdle()

        val state = viewModel.uiState.value as TaskDetailUiState.Success
        assertEquals("Встреча перенесена", state.task.title)
        assertEquals(660, state.task.timeMinutes)
    }
}
