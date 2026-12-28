package com.example.scheduling

import com.example.core.JalaliCalendar
import com.example.data.db.DoseLogEntity
import com.example.data.db.MedicineEntity
import com.example.data.model.DoseStatus
import com.example.data.model.ScheduleType
import java.util.Calendar
import java.util.TimeZone

data class TimeOfDay(val hour: Int, val minute: Int) : Comparable<TimeOfDay> {
    override fun compareTo(other: TimeOfDay): Int {
        return compareValuesBy(this, other, TimeOfDay::hour, TimeOfDay::minute)
    }

    fun toCsvToken(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

data class ScheduledDose(
    val medicineId: Long,
    val scheduledAtMillis: Long,
)

object ScheduleEngine {

    fun parseTimesCsv(csv: String): List<TimeOfDay> {
        return csv.split(',')
            .mapNotNull { token ->
                val trimmed = token.trim()
                val parts = trimmed.split(':')
                if (parts.size != 2) return@mapNotNull null
                val h = parts[0].toIntOrNull() ?: return@mapNotNull null
                val m = parts[1].toIntOrNull() ?: return@mapNotNull null
                if (h in 0..23 && m in 0..59) TimeOfDay(h, m) else null
            }
            .distinct()
            .sorted()
    }

    fun formatTimesCsv(times: List<TimeOfDay>): String =
        times.distinct().sorted().joinToString(",") { it.toCsvToken() }

    fun parseIntCsv(csv: String, min: Int, max: Int): Set<Int> {
        return csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in min..max }
            .toSortedSet()
    }

    fun formatIntCsv(values: Collection<Int>): String =
        values.distinct().sorted().joinToString(",")

    /**
     * Checks whether the given medicine's active date window covers [dayMillis].
     * If [MedicineEntity.durationDays] is null, the medicine is ongoing.
     */
    fun isActiveOnDay(
        medicine: MedicineEntity,
        dayMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val startDay = JalaliCalendar.startOfDayMillis(medicine.startDateMillis, timeZone)
        val targetDay = JalaliCalendar.startOfDayMillis(dayMillis, timeZone)
        if (targetDay < startDay) return false
        val duration = medicine.durationDays ?: return true
        if (duration <= 0) return false
        // Last inclusive day = startDay + (duration - 1) days
        val endDay = JalaliCalendar.addDays(startDay, duration - 1, timeZone)
        return targetDay <= endDay
    }

    /**
     * Returns all scheduled dose timestamps (in epoch millis) falling inside the calendar day
     * containing [dayMillis].
     */
    fun dosesForDay(
        medicine: MedicineEntity,
        dayMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<Long> {
        if (!medicine.isEnabled) return emptyList()
        if (!isActiveOnDay(medicine, dayMillis, timeZone)) return emptyList()

        val dayStart = JalaliCalendar.startOfDayMillis(dayMillis, timeZone)
        val dayEnd = JalaliCalendar.endOfDayMillis(dayMillis, timeZone)

        return when (medicine.scheduleType) {
            ScheduleType.DAILY_TIMES -> {
                buildTimeSlots(dayStart, medicine.timesCsv, timeZone)
            }
            ScheduleType.SELECTED_WEEKDAYS -> {
                val allowedDays = parseIntCsv(medicine.weekdaysCsv, 0, 6)
                val todayIdx = JalaliCalendar.persianWeekdayIndex(dayStart, timeZone)
                if (todayIdx in allowedDays) buildTimeSlots(dayStart, medicine.timesCsv, timeZone)
                else emptyList()
            }
            ScheduleType.MONTHLY -> {
                val allowedMonthDays = parseIntCsv(medicine.monthlyDaysCsv, 1, 31)
                val jalali = JalaliCalendar.fromMillis(dayStart, timeZone)
                if (jalali.day in allowedMonthDays) buildTimeSlots(dayStart, medicine.timesCsv, timeZone)
                else emptyList()
            }
            ScheduleType.INTERVAL_HOURS -> {
                computeIntervalDosesInRange(medicine, dayStart, dayEnd, timeZone)
            }
        }
    }

    private fun buildTimeSlots(
        dayStartMillis: Long,
        timesCsv: String,
        timeZone: TimeZone,
    ): List<Long> {
        val times = parseTimesCsv(timesCsv)
        if (times.isEmpty()) return emptyList()
        val cal = Calendar.getInstance(timeZone)
        return times.map { tod ->
            cal.timeInMillis = dayStartMillis
            cal.set(Calendar.HOUR_OF_DAY, tod.hour)
            cal.set(Calendar.MINUTE, tod.minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }.sorted()
    }

    private fun computeIntervalDosesInRange(
        medicine: MedicineEntity,
        rangeStartMillis: Long,
        rangeEndMillis: Long,
        timeZone: TimeZone,
    ): List<Long> {
        val intervalHours = medicine.intervalHours.coerceAtLeast(1)
        val intervalMs = intervalHours * 3_600_000L
        val startDay = JalaliCalendar.startOfDayMillis(medicine.startDateMillis, timeZone)
        val startMinute = medicine.intervalStartMinute.coerceIn(0, 23 * 60 + 59)

        val anchorCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = startDay
            set(Calendar.HOUR_OF_DAY, startMinute / 60)
            set(Calendar.MINUTE, startMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val anchor = anchorCal.timeInMillis

        if (rangeEndMillis < anchor) return emptyList()

        val firstStep = if (rangeStartMillis <= anchor) 0L
        else ((rangeStartMillis - anchor) + intervalMs - 1L) / intervalMs

        val result = mutableListOf<Long>()
        var step = firstStep
        while (true) {
            val candidate = anchor + step * intervalMs
            if (candidate > rangeEndMillis) break
            if (candidate >= rangeStartMillis && isActiveOnDay(medicine, candidate, timeZone)) {
                result.add(candidate)
            }
            step++
            if (step > 500_000L) break // safety guard
        }
        return result
    }

    /**
     * Returns the earliest scheduled occurrence strictly after [afterMillis], or null if none exist.
     */
    fun nextOccurrenceAfter(
        medicine: MedicineEntity,
        afterMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        maxSearchDays: Int = 400,
    ): Long? {
        if (!medicine.isEnabled) return null

        val startDay = JalaliCalendar.startOfDayMillis(
            maxOf(afterMillis, medicine.startDateMillis),
            timeZone,
        )
        val endLimitDay = medicine.durationDays?.let { dur ->
            if (dur <= 0) return null
            JalaliCalendar.addDays(
                JalaliCalendar.startOfDayMillis(medicine.startDateMillis, timeZone),
                dur - 1,
                timeZone,
            )
        }

        for (offset in 0..maxSearchDays) {
            val candidateDay = JalaliCalendar.addDays(startDay, offset, timeZone)
            if (endLimitDay != null && candidateDay > endLimitDay) return null
            val dayDoses = dosesForDay(medicine, candidateDay, timeZone)
            val first = dayDoses.firstOrNull { it > afterMillis }
            if (first != null) return first
        }
        return null
    }

    /**
     * Groups simultaneous doses (within the same minute bucket) so their alarm sounds never overlap.
     */
    fun <T> groupByMinute(items: List<T>, timeSelector: (T) -> Long): Map<Long, List<T>> {
        return items.groupBy { timeSelector(it) / 60_000L }.toSortedMap()
    }

    /**
     * Computes adherence percentage from TAKEN and SKIPPED dose logs (SNOOZED is excluded).
     */
    fun calculateAdherencePercent(logs: List<DoseLogEntity>): Int {
        val taken = logs.count { it.status == DoseStatus.TAKEN }
        val skipped = logs.count { it.status == DoseStatus.SKIPPED }
        val total = taken + skipped + logs.count { it.status == DoseStatus.MISSED }
        if (total == 0) return 0
        return ((taken * 100.0) / total).toInt().coerceIn(0, 100)
    }

    /**
     * Calculates the next snooze trigger time if repeat count hasn't exceeded maxRepeatCount.
     */
    fun canSnooze(currentRepeatCount: Int, maxRepeatCount: Int): Boolean {
        return maxRepeatCount <= 0 || currentRepeatCount < maxRepeatCount
    }

    /**
     * Deterministic unique request code for AlarmManager PendingIntents per medicine.
     */
    fun alarmRequestCode(medicineId: Long, isSnooze: Boolean = false): Int {
        val base = (medicineId % 100_000L).toInt() * 2
        return if (isSnooze) base + 1 else base
    }
}
