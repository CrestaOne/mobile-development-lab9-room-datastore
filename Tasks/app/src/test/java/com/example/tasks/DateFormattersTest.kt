package com.example.tasks

import com.example.tasks.model.RelativeDay
import com.example.tasks.ui.common.epochMillisToLocalDate
import com.example.tasks.ui.common.formatFullDate
import com.example.tasks.ui.common.formatTime
import com.example.tasks.ui.common.formatWeekday
import com.example.tasks.ui.common.relativeDay
import com.example.tasks.ui.common.toUtcMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DateFormattersTest {

    @Test
    fun formatFullDate_usesRussianMonths() {
        assertEquals("5 января 2027", formatFullDate(LocalDate.of(2027, 1, 5)))
        assertEquals("27 декабря 2026", formatFullDate(LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun formatTime_padsHoursAndMinutes() {
        assertEquals("00:00", formatTime(0))
        assertEquals("09:05", formatTime(9 * 60 + 5))
        assertEquals("23:59", formatTime(23 * 60 + 59))
    }

    @Test
    fun formatWeekday_returnsRussianName() {
        assertEquals("Пятница", formatWeekday(LocalDate.of(2026, 12, 25)))
        assertEquals("Воскресенье", formatWeekday(LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun relativeDay_detectsTodayTomorrowYesterday() {
        val today = LocalDate.of(2026, 12, 27)
        assertEquals(RelativeDay.TODAY, relativeDay(today, today))
        assertEquals(RelativeDay.TOMORROW, relativeDay(today.plusDays(1), today))
        assertEquals(RelativeDay.YESTERDAY, relativeDay(today.minusDays(1), today))
        assertNull(relativeDay(today.plusDays(2), today))
    }

    @Test
    fun datePickerUtcMillis_roundTrip() {
        val date = LocalDate.of(2027, 2, 15)
        assertEquals(date, epochMillisToLocalDate(date.toUtcMillis()))
    }
}
