package com.example.alarm

import com.example.scheduling.ScheduleEngine
import com.example.data.DaruRepository

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.PersianFormat
import com.example.data.db.MedicineEntity
import com.example.data.model.SoundType
import java.io.File

object NotificationHelper {
    const val CHANNEL_ALARM_SERVICE = "daru_alarm_service_channel"
    const val CHANNEL_LOW_STOCK = "daru_low_stock_channel"
    const val GROUP_MEDS = "daru_medicines_group"

    const val EXTRA_MEDICINE_IDS = "extra_medicine_ids"
    const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"
    const val EXTRA_SCHEDULED_ATS = "extra_scheduled_ats"
    const val CHANNEL_MISSED = "daru_missed_channel"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_ACTION_TYPE = "extra_action_type"

    const val ACTION_TAKEN = "com.example.daruyad.ACTION_TAKEN"
    const val ACTION_SNOOZE = "com.example.daruyad.ACTION_SNOOZE"
    const val ACTION_SKIP = "com.example.daruyad.ACTION_SKIP"

    fun ensureSystemChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val alarmServiceChannel = NotificationChannel(
            CHANNEL_ALARM_SERVICE,
            context.getString(R.string.channel_alarm_service_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_alarm_service_desc)
            setSound(null, null) // Service plays audio itself with USAGE_ALARM
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(alarmServiceChannel)

        val lowStockChannel = NotificationChannel(
            CHANNEL_LOW_STOCK,
            context.getString(R.string.channel_low_stock_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_low_stock_desc)
        }
        nm.createNotificationChannel(lowStockChannel)
    }

    /**
     * Resolves the audio URI for a given medicine (copied internal file, system ringtone, or default).
     */
    fun resolveSoundUri(medicine: MedicineEntity): Uri? {
        return when (medicine.soundType) {
            SoundType.DEFAULT_ALARM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            SoundType.DEFAULT_NOTIFICATION -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            SoundType.SYSTEM_RINGTONE -> medicine.soundUri?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            SoundType.CUSTOM_FILE -> {
                val path = medicine.soundUri
                if (!path.isNullOrBlank() && File(path).exists()) {
                    Uri.fromFile(File(path))
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                }
            }
        }
    }

    /**
     * Ensures a per-medicine NotificationChannel exists with the current channelVersion ID.
     * Deletes older channel versions for this medicine so updated sound/vibration takes effect.
     */
    fun ensureMedicineChannel(context: Context, medicine: MedicineEntity): String {
        val channelId = medicine.notificationChannelId()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return channelId

        val nm = context.getSystemService(NotificationManager::class.java) ?: return channelId
        val prefix = "daru_med_${medicine.id}_v"
        // Clean obsolete versions for this medicine
        nm.notificationChannels.forEach { ch ->
            if (ch.id.startsWith(prefix) && ch.id != channelId) {
                nm.deleteNotificationChannel(ch.id)
            }
        }

        if (nm.getNotificationChannel(channelId) == null) {
            val soundUri = resolveSoundUri(medicine)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                channelId,
                "یادآور ${medicine.name}",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "اعلان اختصاصی برای داروی ${medicine.name}"
                enableVibration(medicine.vibrate)
                if (medicine.vibrate) {
                    vibrationPattern = longArrayOf(0, 350, 200, 350)
                }
                enableLights(true)
                lightColor = medicine.colorHex.toInt()
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                if (soundUri != null && medicine.soundType != SoundType.CUSTOM_FILE) {
                    setSound(soundUri, attrs)
                } else {
                    // For internal custom files, AlarmForegroundService/MediaPlayer plays cleanly with volume control
                    setSound(null, null)
                }
            }
            nm.createNotificationChannel(channel)
        }
        return channelId
    }

    fun deleteMedicineChannels(context: Context, medicineId: Long) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val prefix = "daru_med_${medicineId}_v"
        nm.notificationChannels
            .filter { it.id.startsWith(prefix) }
            .forEach { nm.deleteNotificationChannel(it.id) }
    }

    fun buildDoseNotification(
        context: Context,
        medicines: List<MedicineEntity>,
        personNames: Map<Long, String>,
        scheduledAtMillis: Long,
        notificationId: Int,
        fullScreen: Boolean = false,
        silent: Boolean = false,
        scheduledTimes: LongArray? = null,
    ): Notification {
        val primary = medicines.first()
        val channelId = if (fullScreen || silent) {
            ensureSystemChannels(context)
            CHANNEL_ALARM_SERVICE
        } else {
            ensureMedicineChannel(context, primary)
        }

        val medIds = medicines.map { it.id }.toLongArray()
        val title = if (medicines.size == 1) {
            "زمان مصرف ${primary.name}"
        } else {
            "زمان مصرف ${PersianFormat.digits(medicines.size)} دارو"
        }

        val body = if (medicines.size == 1) {
            val person = personNames[primary.personId]?.let { " ($it)" } ?: ""
            val custom = primary.customNotificationText.trim()
            if (custom.isNotEmpty()) "$custom$person"
            else "${primary.doseLabel} • ${primary.form.persianTitle}$person"
        } else {
            medicines.joinToString("، ") { "${it.name} (${it.doseLabel})" }
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, if (fullScreen) AlarmActivity::class.java else MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_MEDICINE_IDS, medIds)
                putExtra(EXTRA_SCHEDULED_AT, scheduledAtMillis)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val takenIntent = actionPendingIntent(context, ACTION_TAKEN, medIds, scheduledAtMillis, notificationId, 1, scheduledTimes)
        val snoozeIntent = actionPendingIntent(context, ACTION_SNOOZE, medIds, scheduledAtMillis, notificationId, 2, scheduledTimes)
        val skipIntent = actionPendingIntent(context, ACTION_SKIP, medIds, scheduledAtMillis, notificationId, 3, scheduledTimes)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_capsule)
            .setColor(primary.colorHex.toInt())
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (fullScreen) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .setAutoCancel(false)
            .setOngoing(fullScreen)
            .setGroup(GROUP_MEDS)
            .addAction(0, "مصرف شد", takenIntent)
            .addAction(0, "یادآوری دوباره", snoozeIntent)
            .addAction(0, "رد کردن", skipIntent)

        if (silent) {
            builder.setSilent(true)
        }

        if (fullScreen) {
            builder.setFullScreenIntent(contentIntent, true)
        }

        return builder.build()
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        medicineIds: LongArray,
        scheduledAtMillis: Long,
        notificationId: Int,
        offset: Int,
        scheduledTimes: LongArray?,
    ): PendingIntent {
        val intent = Intent(context, AlarmActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_MEDICINE_IDS, medicineIds)
            putExtra(EXTRA_SCHEDULED_AT, scheduledAtMillis)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            scheduledTimes?.let { putExtra(EXTRA_SCHEDULED_ATS, it) }
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId * 10 + offset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    suspend fun clearDoseNotifications(context: Context, repository: DaruRepository, medicineId: Long, scheduledAtMillis: Long) {
        if (AlarmForegroundService.activeItems.value.any { it.medicineId == medicineId && it.scheduledAtMillis == scheduledAtMillis }) {
            AlarmForegroundService.dismiss(context, longArrayOf(medicineId))
        }
        val minute = scheduledAtMillis / 60_000L
        val othersPending = repository.getEnabledMedicines().any { other ->
            other.id != medicineId && ScheduleEngine.dosesForDay(other, scheduledAtMillis).any {
                it / 60_000L == minute && !repository.isResolved(other.id, it)
            }
        }
        if (!othersPending) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val slot = (minute % 4000L).toInt()
            nm.cancel(5000 + slot)
            nm.cancel(10_000 + slot)
        }
    }

    fun showMissedNotification(context: Context, count: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_MISSED, "نوبت‌های فراموش‌شده", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(context, 300_000, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_MISSED)
            .setSmallIcon(R.drawable.ic_notification_capsule)
            .setContentTitle("نوبت دارو ثبت نشده است")
            .setContentText("${PersianFormat.digits(count)} نوبت فراموش‌شده را در برنامه بررسی کنید.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(300_000, notification) }
    }

    fun showLowStockNotification(context: Context, medicine: MedicineEntity) {
        ensureSystemChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val contentIntent = PendingIntent.getActivity(
            context,
            200_000 + medicine.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_LOW_STOCK)
            .setSmallIcon(R.drawable.ic_notification_capsule)
            .setColor(0xFFEA580C.toInt())
            .setContentTitle("موجودی کم: ${medicine.name}")
            .setContentText(
                "تنها ${PersianFormat.quantity(medicine.stockQuantity)} ${medicine.stockUnit} باقی مانده است."
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(200_000 + medicine.id.toInt(), notif) }
    }
}
