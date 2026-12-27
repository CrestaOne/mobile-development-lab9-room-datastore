package com.example.tasks.ui.common

import com.example.tasks.model.RelativeDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.Locale

private val monthsGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

private val weekdays = listOf(
    "понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье"
)

/** 5 января 2027 — без зависимости от системной локали устройства. */
fun formatFullDate(date: LocalDate): String =
    "${date.dayOfMonth} ${monthsGenitive[date.monthValue - 1]} ${date.year}"

fun formatWeekday(date: LocalDate): String =
    weekdays[date.dayOfWeek.value - 1].replaceFirstChar { it.uppercase() }

/** 5 -> "05:00", 14 * 60 + 5 -> "14:05". */
fun formatTime(minutesOfDay: Int): String {
    val safe = minutesOfDay.coerceIn(0, 1439)
    return String.format(Locale.ROOT, "%02d:%02d", safe / 60, safe % 60)
}

fun relativeDay(date: LocalDate, today: LocalDate): RelativeDay? =
    when (ChronoUnit.DAYS.between(today, date)) {
        0L -> RelativeDay.TODAY
        1L -> RelativeDay.TOMORROW
        -1L -> RelativeDay.YESTERDAY
        else -> null
    }

/** DatePicker Material3 хранит выбранный день как полночь UTC. */
fun epochMillisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
