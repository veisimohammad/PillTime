package com.example.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.DaruYadApp
import com.example.data.db.SnoozeEntryEntity
import com.example.data.model.AlertMode
import com.example.data.model.DoseStatus
import com.example.data.model.SoundType
import com.example.scheduling.ScheduleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val medIds = intent.getLongArrayExtra(NotificationHelper.EXTRA_MEDICINE_IDS) ?: longArrayOf()
        val scheduledAt = intent.getLongExtra(NotificationHelper.EXTRA_SCHEDULED_AT, System.currentTimeMillis())
        val isSnooze = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_SNOOZE, false)

        if (medIds.isEmpty()) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as DaruYadApp
                val repo = app.repository
                // A snooze entry is removed once the dose is taken or skipped; don't ring again then.
                val medicines = medIds.toList()
                    .filter { !isSnooze || repo.getSnooze(it, scheduledAt) != null }
                    .filter { !repo.isResolved(it, scheduledAt) }
                    .mapNotNull { repo.getMedicineById(it) }
                    .filter { it.isEnabled }
                if (medicines.isEmpty()) return@launch

                // Immediately schedule next regular occurrence (unless this was a snooze trigger)
                if (!isSnooze) {
                    medicines.forEach { med ->
                        AlarmScheduler.scheduleNextForMedicine(context, med, scheduledAt + 1_000L)
                    }
                }

                // Group any other medicines scheduled in the same minute bucket
                val allEnabled = repo.getEnabledMedicines()
                val sameMinuteMeds = allEnabled.filter { candidate ->
                    candidate.id in medIds ||
                        ScheduleEngine.dosesForDay(candidate, scheduledAt).any {
                            kotlin.math.abs(it - scheduledAt) < 60_000L
                        }
                }
                val candidates = if (isSnooze) medicines else sameMinuteMeds.ifEmpty { medicines }
                val paired = candidates.map { med ->
                    val doseAt = ScheduleEngine.dosesForDay(med, scheduledAt)
                        .firstOrNull { it / 60_000L == scheduledAt / 60_000L } ?: scheduledAt
                    med to doseAt
                }.filter { (med, doseAt) -> !repo.isResolved(med.id, doseAt) }
                val finalMeds = paired.map { it.first }
                val scheduledTimes = paired.map { it.second }.toLongArray()
                if (finalMeds.isEmpty()) return@launch
                val people = repo.getAllPeople().associate { it.id to it.name }

                val hasFullScreen = finalMeds.any { it.alertMode == AlertMode.FULL_SCREEN_ALARM }
                val hasCustomFile = finalMeds.any { it.soundType == SoundType.CUSTOM_FILE }

                val serviceStarted = (hasFullScreen || hasCustomFile) && AlarmForegroundService.start(
                    context = context,
                    medicineIds = finalMeds.map { it.id }.toLongArray(),
                    scheduledAtMillis = scheduledAt,
                    scheduledTimes = scheduledTimes,
                )
                if (!serviceStarted) {
                    val nm = context.getSystemService(NotificationManager::class.java)
                    val notifId = 5000 + (scheduledAt / 60_000L % 4000L).toInt()
                    val notif = NotificationHelper.buildDoseNotification(
                        context = context,
                        medicines = finalMeds,
                        personNames = people,
                        scheduledAtMillis = scheduledAt,
                        notificationId = notifId,
                        fullScreen = false,
                        silent = false,
                        scheduledTimes = scheduledTimes,
                    )
                    runCatching { nm?.notify(notifId, notif) }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val medIds = intent.getLongArrayExtra(NotificationHelper.EXTRA_MEDICINE_IDS) ?: longArrayOf()
        val scheduledAt = intent.getLongExtra(NotificationHelper.EXTRA_SCHEDULED_AT, System.currentTimeMillis())
        val scheduledTimes = intent.getLongArrayExtra(NotificationHelper.EXTRA_SCHEDULED_ATS)
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        val action = intent.action ?: ""

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as DaruYadApp
                val repo = app.repository

                val nm = context.getSystemService(NotificationManager::class.java)
                if (notifId > 0) nm?.cancel(notifId)
                AlarmForegroundService.dismiss(context, medIds)

                when (action) {
                    NotificationHelper.ACTION_TAKEN -> {
                        medIds.forEachIndexed { index, medId ->
                            val doseAt = scheduledTimes?.getOrNull(index) ?: scheduledAt
                            if (repo.isResolved(medId, doseAt)) return@forEachIndexed
                            val updated = repo.recordDoseAction(medId, doseAt, DoseStatus.TAKEN)
                            if (updated != null && updated.isLowStock) {
                                NotificationHelper.showLowStockNotification(context, updated)
                            }
                        }
                    }
                    NotificationHelper.ACTION_SKIP -> {
                        medIds.forEachIndexed { index, medId ->
                            val doseAt = scheduledTimes?.getOrNull(index) ?: scheduledAt
                            if (repo.isResolved(medId, doseAt)) return@forEachIndexed
                            repo.recordDoseAction(medId, doseAt, DoseStatus.SKIPPED)
                        }
                    }
                    NotificationHelper.ACTION_SNOOZE -> {
                        val now = System.currentTimeMillis()
                        medIds.forEachIndexed { index, medId ->
                            val doseAt = scheduledTimes?.getOrNull(index) ?: scheduledAt
                            if (repo.isResolved(medId, doseAt)) return@forEachIndexed
                            val med = repo.getMedicineById(medId) ?: return@forEachIndexed
                            val existing = repo.getSnooze(medId, doseAt)
                            val nextRepeat = (existing?.repeatCount ?: 0) + 1
                            if (ScheduleEngine.canSnooze(existing?.repeatCount ?: 0, med.maxRepeatCount)) {
                                val triggerAt = now + med.snoozeMinutes.coerceAtLeast(1) * 60_000L
                                repo.saveSnooze(
                                    SnoozeEntryEntity(
                                        id = existing?.id ?: 0L,
                                        medicineId = medId,
                                        originalScheduledAtMillis = doseAt,
                                        triggerAtMillis = triggerAt,
                                        repeatCount = nextRepeat,
                                    )
                                )
                                repo.recordDoseAction(medId, doseAt, DoseStatus.SNOOZED)
                                AlarmScheduler.scheduleSnooze(context, medId, triggerAt, doseAt)
                            } else {
                                repo.recordDoseAction(medId, doseAt, DoseStatus.SKIPPED, notes = "پایان تکرار یادآوری")
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as DaruYadApp
                AlarmScheduler.rescheduleAll(context, app.repository)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
