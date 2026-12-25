package com.example

import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.data.db.DoseLogEntity
import com.example.data.db.MedicineEntity
import com.example.data.model.DoseStatus
import com.example.data.model.ScheduleType
import com.example.scheduling.ScheduleEngine
import com.example.scheduling.TimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ScheduleEngineTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun jalaliConversion_knownDatesAreExact() {
        // Nowruz 1403 = 2024-03-20 (1403 is a leap year!)
        assertEquals(JalaliDate(1403, 1, 1), JalaliCalendar.gregorianToJalali(2024, 3, 20))
        assertEquals(Triple(2024, 3, 20), JalaliCalendar.jalaliToGregorian(1403, 1, 1))
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertEquals(30, JalaliCalendar.monthLength(1403, 12))

        // Nowruz 1404 = 2025-03-21 (1404 is not a leap year)
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.gregorianToJalali(2025, 3, 21))
        assertFalse(JalaliCalendar.isLeapYear(1404))
        assertEquals(29, JalaliCalendar.monthLength(1404, 12))

        // Farvardin has 31 days, Mehr has 30 days
        assertEquals(31, JalaliCalendar.monthLength(1404, 1))
        assertEquals(30, JalaliCalendar.monthLength(1404, 7))
    }

    @Test
    fun persianFormat_digitsAndTimeWorkCorrectly() {
        assertEquals("۰۸:۰۵", PersianFormat.time(8, 5))
        assertEquals("۱۴۰۴/۰۱/۰۵", JalaliDate(1404, 1, 5).formatShort())
        assertEquals("۷۵٪", PersianFormat.percent(75))
        assertEquals("۵", PersianFormat.quantity(5.0))
        assertEquals("۲.۵", PersianFormat.quantity(2.5))
    }

    @Test
    fun dailyTimesSchedule_generatesSortedExactTimes() {
        val start = utcMillis(2025, 5, 1, 0, 0)
        val med = MedicineEntity(
            id = 1L,
            personId = 1L,
            name = "آسپرین",
            startDateMillis = start,
            durationDays = null,
            scheduleType = ScheduleType.DAILY_TIMES,
            timesCsv = "20:30, 08:00, 14:15, 08:00",
        )

        val doses = ScheduleEngine.dosesForDay(med, start, utc)
        assertEquals(3, doses.size)
        assertEquals(utcMillis(2025, 5, 1, 8, 0), doses[0])
        assertEquals(utcMillis(2025, 5, 1, 14, 15), doses[1])
        assertEquals(utcMillis(2025, 5, 1, 20, 30), doses[2])
    }

    @Test
    fun intervalHoursSchedule_every8HoursMatchesDayWindow() {
        val start = utcMillis(2025, 5, 1, 0, 0)
        val med = MedicineEntity(
            id = 2L,
            personId = 1L,
            name = "آنتی‌بیوتیک",
            startDateMillis = start,
            durationDays = 5,
            scheduleType = ScheduleType.INTERVAL_HOURS,
            intervalHours = 8,
            intervalStartMinute = 6 * 60, // 06:00
        )

        // Day 1: 06:00, 14:00, 22:00
        val day1 = ScheduleEngine.dosesForDay(med, utcMillis(2025, 5, 1), utc)
        assertEquals(3, day1.size)
        assertEquals(utcMillis(2025, 5, 1, 6, 0), day1[0])
        assertEquals(utcMillis(2025, 5, 1, 14, 0), day1[1])
        assertEquals(utcMillis(2025, 5, 1, 22, 0), day1[2])

        // Day 6 is outside 5-day duration -> empty
        val day6 = ScheduleEngine.dosesForDay(med, utcMillis(2025, 5, 6), utc)
        assertTrue(day6.isEmpty())
    }

    @Test
    fun selectedWeekdaysSchedule_respectsIranianWeekIndex() {
        // 2025-05-03 is Saturday (شنبه = index 0)
        val saturday = utcMillis(2025, 5, 3)
        val sunday = utcMillis(2025, 5, 4)
        val tuesday = utcMillis(2025, 5, 6)
        assertEquals(0, JalaliCalendar.persianWeekdayIndex(saturday, utc))
        assertEquals(1, JalaliCalendar.persianWeekdayIndex(sunday, utc))
        assertEquals(3, JalaliCalendar.persianWeekdayIndex(tuesday, utc))

        val med = MedicineEntity(
            id = 3L,
            personId = 1L,
            name = "ویتامین D",
            startDateMillis = saturday,
            scheduleType = ScheduleType.SELECTED_WEEKDAYS,
            weekdaysCsv = "0,3", // شنبه و سه‌شنبه
            timesCsv = "09:00",
        )

        assertEquals(1, ScheduleEngine.dosesForDay(med, saturday, utc).size)
        assertTrue(ScheduleEngine.dosesForDay(med, sunday, utc).isEmpty())
        assertEquals(1, ScheduleEngine.dosesForDay(med, tuesday, utc).size)
    }

    @Test
    fun monthlySchedule_usesJalaliDayOfMonth() {
        // 1404/02/01 = 2025-04-21
        val start = JalaliCalendar.toStartOfDayMillis(JalaliDate(1404, 2, 1), utc)
        val day15Ordibehesht = JalaliCalendar.toStartOfDayMillis(JalaliDate(1404, 2, 15), utc)
        val day15Khordad = JalaliCalendar.toStartOfDayMillis(JalaliDate(1404, 3, 15), utc)
        val day16Khordad = JalaliCalendar.toStartOfDayMillis(JalaliDate(1404, 3, 16), utc)

        val med = MedicineEntity(
            id = 4L,
            personId = 1L,
            name = "آمپول ماهانه",
            startDateMillis = start,
            scheduleType = ScheduleType.MONTHLY,
            monthlyDaysCsv = "15",
            timesCsv = "10:00",
        )

        assertEquals(1, ScheduleEngine.dosesForDay(med, day15Ordibehesht, utc).size)
        assertEquals(1, ScheduleEngine.dosesForDay(med, day15Khordad, utc).size)
        assertTrue(ScheduleEngine.dosesForDay(med, day16Khordad, utc).isEmpty())

        val nextAfterFirst = ScheduleEngine.nextOccurrenceAfter(med, day15Ordibehesht + 12 * 3_600_000L, utc)
        assertNotNull(nextAfterFirst)
        assertEquals(day15Khordad + 10 * 3_600_000L, nextAfterFirst)
    }

    @Test
    fun nextOccurrenceAfter_returnsNullWhenDisabledOrExpired() {
        val start = utcMillis(2025, 5, 1)
        val disabled = MedicineEntity(
            id = 5L,
            personId = 1L,
            name = "متوقف",
            startDateMillis = start,
            isEnabled = false,
            timesCsv = "08:00",
        )
        assertNull(ScheduleEngine.nextOccurrenceAfter(disabled, start, utc))

        val expired = MedicineEntity(
            id = 6L,
            personId = 1L,
            name = "کوتاه‌مدت",
            startDateMillis = start,
            durationDays = 2,
            timesCsv = "08:00",
        )
        assertNull(ScheduleEngine.nextOccurrenceAfter(expired, utcMillis(2025, 5, 2, 9, 0), utc))
    }

    @Test
    fun groupByMinute_groupsSimultaneousDosesToPreventSoundOverlap() {
        val t1 = utcMillis(2025, 5, 1, 8, 0)
        val t2 = utcMillis(2025, 5, 1, 8, 0) + 15_000L // same minute
        val t3 = utcMillis(2025, 5, 1, 9, 0)

        val groups = ScheduleEngine.groupByMinute(listOf(t1, t2, t3)) { it }
        assertEquals(2, groups.size)
        assertEquals(2, groups.values.first().size)
        assertEquals(1, groups.values.last().size)
    }

    @Test
    fun adherenceAndSnoozeLimits_computeProperly() {
        val logs = listOf(
            DoseLogEntity(1, 1, 1, "A", "Me", 0, 1L, 1L, DoseStatus.TAKEN),
            DoseLogEntity(2, 1, 1, "A", "Me", 0, 2L, 2L, DoseStatus.TAKEN),
            DoseLogEntity(3, 1, 1, "A", "Me", 0, 3L, 3L, DoseStatus.TAKEN),
            DoseLogEntity(4, 1, 1, "A", "Me", 0, 4L, 4L, DoseStatus.SKIPPED),
            DoseLogEntity(5, 1, 1, "A", "Me", 0, 5L, 5L, DoseStatus.SNOOZED), // excluded
        )
        assertEquals(75, ScheduleEngine.calculateAdherencePercent(logs))
        assertEquals(0, ScheduleEngine.calculateAdherencePercent(emptyList()))

        assertTrue(ScheduleEngine.canSnooze(0, 3))
        assertTrue(ScheduleEngine.canSnooze(2, 3))
        assertFalse(ScheduleEngine.canSnooze(3, 3))
        assertTrue(ScheduleEngine.canSnooze(99, 0)) // 0 = unlimited
    }

    @Test
    fun formatTimesCsv_normalizesOrder() {
        val csv = ScheduleEngine.formatTimesCsv(listOf(TimeOfDay(22, 0), TimeOfDay(6, 5), TimeOfDay(6, 5)))
        assertEquals("06:05,22:00", csv)
    }
}
