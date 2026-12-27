package com.example.tasks

import com.example.tasks.fake.FakeSettingsRepository
import com.example.tasks.fake.FakeTaskRepository
import com.example.tasks.model.DateProvider
import com.example.tasks.model.TASK_DATE_RANGE_DAYS
import com.example.tasks.model.TaskItem
import com.example.tasks.model.TaskSortMode
import com.example.tasks.model.UserSettings
import com.example.tasks.ui.list.TaskListViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class TaskListViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val today = LocalDate.of(2026, 12, 27)
    private val dateProvider = DateProvider { today }

    private fun task(
        id: Long,
        title: String,
        timeMinutes: Int,
        date: LocalDate = today
    ) = TaskItem(
        id = id,
        title = title,
        description = "Описание задачи",
        date = date,
        timeMinutes = timeMinutes
    )

    @Test
    fun initialState_restoresSavedDateAndSortMode() = runTest {
        val savedDate = today.plusDays(2)
        val repository = FakeTaskRepository(
            listOf(
                task(1, "Поздняя", 15 * 60, savedDate),
                task(2, "Ранняя", 9 * 60, savedDate),
                task(3, "Дневная", 12 * 60, savedDate),
                task(4, "Другой день", 10 * 60, today)
            )
        )
        val settings = FakeSettingsRepository(
            UserSettings(savedDate.toEpochDay(), TaskSortMode.DATE_DESC)
        )

        val viewModel = TaskListViewModel(repository, settings, dateProvider)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(savedDate, state.selectedDate)
        assertEquals(TaskSortMode.DATE_DESC, state.sortMode)
        assertEquals(listOf("Поздняя", "Дневная", "Ранняя"), state.tasks.map { it.title })
        assertFalse(state.isLoading)
        assertTrue(settings.savedDates.isEmpty())
    }

    @Test
    fun noSavedDate_defaultsToTodayAndPersistsIt() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = TaskListViewModel(FakeTaskRepository(), settings, dateProvider)
        advanceUntilIdle()

        assertEquals(today, viewModel.uiState.value.selectedDate)
        assertEquals(TaskSortMode.DATE_ASC, viewModel.uiState.value.sortMode)
        assertEquals(listOf(today.toEpochDay()), settings.savedDates)
    }

    @Test
    fun selectDate_loadsTasksForDayAndPersistsSelection() = runTest {
        val tomorrow = today.plusDays(1)
        val repository = FakeTaskRepository(
            listOf(
                task(1, "Сегодняшняя", 10 * 60, today),
                task(2, "Завтрашняя", 11 * 60, tomorrow)
            )
        )
        val settings = FakeSettingsRepository()
        val viewModel = TaskListViewModel(repository, settings, dateProvider)
        advanceUntilIdle()
        assertEquals(listOf("Сегодняшняя"), viewModel.uiState.value.tasks.map { it.title })

        viewModel.selectDate(tomorrow)
        advanceUntilIdle()

        assertEquals(tomorrow, viewModel.uiState.value.selectedDate)
        assertEquals(listOf("Завтрашняя"), viewModel.uiState.value.tasks.map { it.title })
        assertEquals(tomorrow.toEpochDay(), settings.savedDates.last())

        val farFuture = today.plusDays(TASK_DATE_RANGE_DAYS + 100L)
        viewModel.selectDate(farFuture)
        advanceUntilIdle()
        val clamped = today.plusDays(TASK_DATE_RANGE_DAYS.toLong())
        assertEquals(clamped, viewModel.uiState.value.selectedDate)
        assertEquals(clamped.toEpochDay(), settings.savedDates.last())
    }

    @Test
    fun setSortMode_sortsCurrentTasksAndPersistsMode() = runTest {
        val repository = FakeTaskRepository(
            listOf(
                task(1, "Бета", 14 * 60),
                task(2, "Альфа", 9 * 60),
                task(3, "Встреча", 12 * 60)
            )
        )
        val settings = FakeSettingsRepository()
        val viewModel = TaskListViewModel(repository, settings, dateProvider)
        advanceUntilIdle()
        assertEquals(listOf("Альфа", "Встреча", "Бета"), viewModel.uiState.value.tasks.map { it.title })

        viewModel.setSortMode(TaskSortMode.DATE_DESC)
        advanceUntilIdle()
        assertEquals(listOf("Бета", "Встреча", "Альфа"), viewModel.uiState.value.tasks.map { it.title })

        viewModel.setSortMode(TaskSortMode.TITLE_ASC)
        advanceUntilIdle()
        assertEquals(listOf("Альфа", "Бета", "Встреча"), viewModel.uiState.value.tasks.map { it.title })
        assertEquals(listOf(TaskSortMode.DATE_DESC, TaskSortMode.TITLE_ASC), settings.savedModes)
    }

    @Test
    fun databaseUpdates_areReflectedWithoutManualReload() = runTest {
        val repository = FakeTaskRepository()
        val viewModel = TaskListViewModel(repository, FakeSettingsRepository(), dateProvider)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.tasks.isEmpty())

        repository.tasks.value = listOf(task(7, "Новая задача", 16 * 60))
        advanceUntilIdle()
        assertEquals(listOf("Новая задача"), viewModel.uiState.value.tasks.map { it.title })

        repository.tasks.value = emptyList()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.tasks.isEmpty())
    }

    @Test
    fun savedDateOutsideRange_isClampedAndCorrectedInSettings() = runTest {
        val saved = today.plusDays(TASK_DATE_RANGE_DAYS + 999L)
        val settings = FakeSettingsRepository(UserSettings(saved.toEpochDay()))
        val viewModel = TaskListViewModel(FakeTaskRepository(), settings, dateProvider)
        advanceUntilIdle()

        val clamped = today.plusDays(TASK_DATE_RANGE_DAYS.toLong())
        assertEquals(clamped, viewModel.uiState.value.selectedDate)
        assertEquals(listOf(clamped.toEpochDay()), settings.savedDates)
    }
}
