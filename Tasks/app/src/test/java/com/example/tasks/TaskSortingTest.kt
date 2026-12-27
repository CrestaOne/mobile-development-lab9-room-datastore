package com.example.tasks

import com.example.tasks.model.TASK_DATE_RANGE_DAYS
import com.example.tasks.model.TaskItem
import com.example.tasks.model.TaskSortMode
import com.example.tasks.model.clampToDateRange
import com.example.tasks.model.dateForPage
import com.example.tasks.model.pageForDate
import com.example.tasks.model.sortTasks
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TaskSortingTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val tomorrow = today.plusDays(1)

    private fun task(
        id: Long,
        title: String,
        timeMinutes: Int,
        date: LocalDate = today
    ) = TaskItem(
        id = id,
        title = title,
        description = "Описание",
        date = date,
        timeMinutes = timeMinutes
    )

    @Test
    fun dateAscending_sortsByDateThenTime() {
        val tasks = listOf(
            task(1, "Завтра", 10 * 60, tomorrow),
            task(2, "Вечер", 18 * 60),
            task(3, "Утро", 9 * 60)
        )
        val sorted = sortTasks(tasks, TaskSortMode.DATE_ASC)
        assertEquals(listOf("Утро", "Вечер", "Завтра"), sorted.map { it.title })
    }

    @Test
    fun dateDescending_sortsLatestFirst() {
        val tasks = listOf(
            task(1, "Утро", 9 * 60),
            task(2, "Завтра", 10 * 60, tomorrow),
            task(3, "Вечер", 18 * 60)
        )
        val sorted = sortTasks(tasks, TaskSortMode.DATE_DESC)
        assertEquals(listOf("Завтра", "Вечер", "Утро"), sorted.map { it.title })
    }

    @Test
    fun alphabetical_sortsRussianTitlesIgnoreCase() {
        val tasks = listOf(
            task(1, "встреча", 12 * 60),
            task(2, "Билет", 11 * 60),
            task(3, "аптека", 10 * 60),
            task(4, "Альбом", 9 * 60)
        )
        val sorted = sortTasks(tasks, TaskSortMode.TITLE_ASC)
        assertEquals(listOf("Альбом", "аптека", "Билет", "встреча"), sorted.map { it.title })
    }

    @Test
    fun pageAndDate_roundTripAndClampOutsideRange() {
        assertEquals(tomorrow, dateForPage(pageForDate(tomorrow, today), today))

        val tooFarFuture = today.plusDays(TASK_DATE_RANGE_DAYS + 500L)
        val tooFarPast = today.minusDays(TASK_DATE_RANGE_DAYS + 500L)
        assertEquals(
            today.plusDays(TASK_DATE_RANGE_DAYS.toLong()),
            clampToDateRange(tooFarFuture, today)
        )
        assertEquals(
            today.minusDays(TASK_DATE_RANGE_DAYS.toLong()),
            clampToDateRange(tooFarPast, today)
        )
    }
}
