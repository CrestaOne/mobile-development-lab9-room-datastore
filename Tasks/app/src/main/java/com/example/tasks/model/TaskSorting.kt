package com.example.tasks.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** На главном экране можно листать даты в пределах десяти лет от сегодняшней. */
const val TASK_DATE_RANGE_DAYS = 3650
const val TASK_PAGE_COUNT = TASK_DATE_RANGE_DAYS * 2 + 1

fun clampToDateRange(date: LocalDate, today: LocalDate): LocalDate {
    val difference = ChronoUnit.DAYS.between(today, date)
    return when {
        difference < -TASK_DATE_RANGE_DAYS -> today.minusDays(TASK_DATE_RANGE_DAYS.toLong())
        difference > TASK_DATE_RANGE_DAYS -> today.plusDays(TASK_DATE_RANGE_DAYS.toLong())
        else -> date
    }
}

fun pageForDate(date: LocalDate, today: LocalDate): Int =
    (clampToDateRange(date, today).toEpochDay() - today.toEpochDay() + TASK_DATE_RANGE_DAYS).toInt()

fun dateForPage(page: Int, today: LocalDate): LocalDate =
    today.plusDays((page - TASK_DATE_RANGE_DAYS).toLong())

/**
 * Сортировка выполняется по полному значению даты и времени, даже если на экране
 * открыт один день. Алфавитный режим сравнивает русские названия без учёта регистра.
 */
fun sortTasks(tasks: List<TaskItem>, mode: TaskSortMode): List<TaskItem> {
    val russian = Locale.forLanguageTag("ru-RU")
    return when (mode) {
        TaskSortMode.DATE_ASC -> tasks.sortedWith(
            compareBy<TaskItem> { it.date }
                .thenBy { it.timeMinutes }
                .thenBy { it.id }
        )
        TaskSortMode.DATE_DESC -> tasks.sortedWith(
            compareByDescending<TaskItem> { it.date }
                .thenByDescending { it.timeMinutes }
                .thenByDescending { it.id }
        )
        TaskSortMode.TITLE_ASC -> tasks.sortedWith(
            compareBy<TaskItem> { it.title.lowercase(russian) }
                .thenBy { it.timeMinutes }
                .thenBy { it.id }
        )
    }
}
