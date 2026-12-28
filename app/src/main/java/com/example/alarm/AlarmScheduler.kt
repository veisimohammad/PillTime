package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.DaruRepository
import com.example.data.db.MedicineEntity
import com.example.scheduling.ScheduleEngine

object AlarmScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Reschedules all enabled medicines + active snoozes.
     */
    suspend fun rescheduleAll(context: Context, repository: DaruRepository, restorePastSnoozes: Boolean = true) {
        val now = System.currentTimeMillis()
        val medicines = repository.getAllMedicines()
        medicines.forEach { med ->
            // Replaces regular alarms while preserving active snoozes.
            scheduleNextForMedicine(context, med, now)
        }
        val snoozes = repository.getAllSnoozes()
        snoozes.forEach { entry ->
            val earliest = if (restorePastSnoozes) now - 60_000L else now
            if (entry.triggerAtMillis > earliest) {
                scheduleExact(
                    context = context,
                    medicineId = entry.medicineId,
                    triggerAtMillis = maxOf(entry.triggerAtMillis, now + 5_000L),
                    isSnooze = true,
                    scheduledAtMillis = entry.originalScheduledAtMillis,
                )
            }
        }
        MissedDoses.record(context, repository)
    }

    fun scheduleNextForMedicine(
        context: Context,
        medicine: MedicineEntity,
        afterMillis: Long = System.currentTimeMillis(),
    ): Long? {
        if (!medicine.isEnabled) {
            cancelMedicineAlarm(context, medicine.id)
            return null
        }
        // Replace only the regular alarm; a pending snooze must survive.
        cancelAlarm(context, medicine.id, isSnooze = false)
        val nextMillis = ScheduleEngine.nextOccurrenceAfter(medicine, afterMillis) ?: return null
        scheduleExact(context, medicine.id, nextMillis, isSnooze = false)
        return nextMillis
    }

    fun scheduleSnooze(
        context: Context,
        medicineId: Long,
        triggerAtMillis: Long,
        originalScheduledAtMillis: Long,
    ) {
        scheduleExact(context, medicineId, triggerAtMillis, isSnooze = true, scheduledAtMillis = originalScheduledAtMillis)
    }

    fun cancelMedicineAlarm(context: Context, medicineId: Long) {
        cancelAlarm(context, medicineId, isSnooze = false)
        cancelAlarm(context, medicineId, isSnooze = true)
    }

    private fun cancelAlarm(context: Context, medicineId: Long, isSnooze: Boolean) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildAlarmPendingIntent(
            context = context,
            medicineId = medicineId,
            triggerAtMillis = 0L,
            isSnooze = isSnooze,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    private fun scheduleExact(
        context: Context,
        medicineId: Long,
        triggerAtMillis: Long,
        isSnooze: Boolean,
        // Dose time used as the log key; differs from the ring time for snoozes.
        scheduledAtMillis: Long = triggerAtMillis,
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildAlarmPendingIntent(
            context = context,
            medicineId = medicineId,
            triggerAtMillis = scheduledAtMillis,
            isSnooze = isSnooze,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        val showIntent = PendingIntent.getActivity(
            context,
            ScheduleEngine.alarmRequestCode(medicineId, isSnooze),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        runCatching {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            am.setAlarmClock(info, pi)
        }.onFailure {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        medicineId: Long,
        triggerAtMillis: Long,
        isSnooze: Boolean,
        flags: Int,
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.daruyad.TRIGGER_ALARM"
            putExtra(NotificationHelper.EXTRA_MEDICINE_IDS, longArrayOf(medicineId))
            putExtra(NotificationHelper.EXTRA_SCHEDULED_AT, triggerAtMillis)
            putExtra(NotificationHelper.EXTRA_IS_SNOOZE, isSnooze)
        }
        return PendingIntent.getBroadcast(
            context,
            ScheduleEngine.alarmRequestCode(medicineId, isSnooze),
            intent,
            flags,
        )
    }
}
