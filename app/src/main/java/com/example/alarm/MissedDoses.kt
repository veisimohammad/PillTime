package com.example.alarm

import android.content.Context
import com.example.core.JalaliCalendar
import com.example.data.DaruRepository
import com.example.data.model.DoseStatus
import com.example.scheduling.ScheduleEngine

/** Records unresolved doses from the previous 48 hours after a grace period. */
object MissedDoses {
    private const val LOOK_BACK = 48 * 3_600_000L
    private const val GRACE = 2 * 3_600_000L

    suspend fun record(context: Context, repository: DaruRepository) {
        val now = System.currentTimeMillis()
        var added = 0
        repository.getEnabledMedicines().forEach { med ->
            val from = maxOf(now - LOOK_BACK, med.createdAt, med.updatedAt)
            val days = (0..2).map { JalaliCalendar.addDays(now, -it) }
            days.flatMap { ScheduleEngine.dosesForDay(med, it) }
                .filter { it in from..(now - GRACE) }
                .forEach { at ->
                    val log = repository.getLog(med.id, at)
                    if (log == null || log.status == DoseStatus.SNOOZED) {
                        val snooze = repository.getSnooze(med.id, at)
                        val snoozeStillHasGrace = snooze != null && snooze.triggerAtMillis > now - GRACE
                        if (!snoozeStillHasGrace) {
                            repository.recordDoseAction(med.id, at, DoseStatus.MISSED)
                            added++
                        }
                    }
                }
        }
        if (added > 0) NotificationHelper.showMissedNotification(context, added)
    }
}
