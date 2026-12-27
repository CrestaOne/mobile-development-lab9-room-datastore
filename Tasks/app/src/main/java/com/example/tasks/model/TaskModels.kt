package com.example.tasks.model

import java.time.LocalDate

/** Доменная модель задачи. Не зависит от Room и Android. */
data class TaskItem(
    val id: Long = 0L,
    val title: String,
    val description: String,
    val date: LocalDate,
    val timeMinutes: Int
)

enum class TaskSortMode {
    DATE_ASC,
    DATE_DESC,
    TITLE_ASC
}

data class UserSettings(
    val selectedDateEpochDay: Long? = null,
    val sortMode: TaskSortMode = TaskSortMode.DATE_ASC
)

/** Позволяет подменять «сегодня» в модульных тестах. */
fun interface DateProvider {
    fun today(): LocalDate
}

enum class RelativeDay {
    TODAY,
    TOMORROW,
    YESTERDAY
}
