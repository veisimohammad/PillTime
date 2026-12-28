package com.example.alarm

import android.net.Uri
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.IBinder
import android.os.PowerManager
import android.os.Vibrator
import com.example.DaruYadApp
import com.example.data.db.MedicineEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class ActiveAlarmItem(
    val medicineId: Long,
    val medicineName: String,
    val doseLabel: String,
    val formTitle: String,
    val personName: String,
    val notes: String,
    val colorHex: Long,
    val photoPath: String?,
    val scheduledAtMillis: Long,
    val snoozeMinutes: Int,
)

/**
 * Foreground service playing alarm audio with USAGE_ALARM.
 * Groups simultaneous doses so alarm sounds NEVER overlap.
 */
class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var rampJob: Job? = null
    private var autoStopJob: Job? = null

    private val activeDoses = linkedMapOf<Long, Pair<MedicineEntity, Long>>() // medId -> (med, scheduledAt)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            ACTION_DISMISS_MEDS -> {
                val ids = intent.getLongArrayExtra(NotificationHelper.EXTRA_MEDICINE_IDS) ?: longArrayOf()
                ids.forEach { activeDoses.remove(it) }
                if (activeDoses.isEmpty()) {
                    stopPlaybackAndSelf()
                } else {
                    refreshActiveState()
                }
                return START_NOT_STICKY
            }
        }

        val medIds = intent?.getLongArrayExtra(NotificationHelper.EXTRA_MEDICINE_IDS) ?: longArrayOf()
        val scheduledAt = intent?.getLongExtra(NotificationHelper.EXTRA_SCHEDULED_AT, System.currentTimeMillis())
            ?: System.currentTimeMillis()
        if (medIds.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()

        serviceScope.launch {
            val app = applicationContext as DaruYadApp
            val people = app.repository.getAllPeople().associateBy { it.id }
            val loaded = medIds.toList().mapNotNull { id -> app.repository.getMedicineById(id) }
            if (loaded.isEmpty()) {
                if (activeDoses.isEmpty()) stopPlaybackAndSelf()
                return@launch
            }
            val scheduledTimes = intent?.getLongArrayExtra(NotificationHelper.EXTRA_SCHEDULED_ATS)
            loaded.forEachIndexed { index, med ->
                activeDoses[med.id] = med to (scheduledTimes?.getOrNull(index) ?: scheduledAt)
            }

            val allMeds = activeDoses.values.map { it.first }
            val personNames = people.mapValues { it.value.name }
            val notification = NotificationHelper.buildDoseNotification(
                context = this@AlarmForegroundService,
                medicines = allMeds,
                personNames = personNames,
                scheduledAtMillis = scheduledAt,
                notificationId = FOREGROUND_NOTIFICATION_ID,
                fullScreen = true,
                silent = true,
                scheduledTimes = activeDoses.values.map { it.second }.toLongArray(),
            )
            startForeground(FOREGROUND_NOTIFICATION_ID, notification)

            _activeItems.value = activeDoses.values.map { (med, sched) ->
                ActiveAlarmItem(
                    medicineId = med.id,
                    medicineName = med.name,
                    doseLabel = med.doseLabel,
                    formTitle = med.form.persianTitle,
                    personName = people[med.personId]?.name ?: "",
                    notes = med.customNotificationText.ifBlank { med.notes },
                    colorHex = med.colorHex,
                    photoPath = med.photoPath,
                    scheduledAtMillis = sched,
                    snoozeMinutes = med.snoozeMinutes,
                )
            }

            // Start playback ONLY if not already playing (prevents overlapping sounds!)
            if (mediaPlayer == null) {
                val primary = allMeds.first()
                startAlarmAudio(primary)
                vibrator = triggerVibrationLoop(primary.vibrate)
            }
            autoStopJob?.cancel()
            autoStopJob = serviceScope.launch {
                delay(5 * 60_000L)
                postUnansweredNotifications()
                stopPlaybackAndSelf()
            }

            // Launch AlarmActivity over lock screen
            val activityIntent = Intent(this@AlarmForegroundService, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            runCatching { startActivity(activityIntent) }
        }

        return START_STICKY
    }

    private fun refreshActiveState() {
        serviceScope.launch {
            val app = applicationContext as DaruYadApp
            val people = app.repository.getAllPeople().associateBy { it.id }
            _activeItems.value = activeDoses.values.map { (med, sched) ->
                ActiveAlarmItem(
                    medicineId = med.id,
                    medicineName = med.name,
                    doseLabel = med.doseLabel,
                    formTitle = med.form.persianTitle,
                    personName = people[med.personId]?.name ?: "",
                    notes = med.customNotificationText.ifBlank { med.notes },
                    colorHex = med.colorHex,
                    photoPath = med.photoPath,
                    scheduledAtMillis = sched,
                    snoozeMinutes = med.snoozeMinutes,
                )
            }
            val firstPair = activeDoses.values.firstOrNull() ?: return@launch
            val nm = getSystemService(NotificationManager::class.java)
            val notif = NotificationHelper.buildDoseNotification(
                context = this@AlarmForegroundService,
                medicines = activeDoses.values.map { it.first },
                personNames = people.mapValues { it.value.name },
                scheduledAtMillis = firstPair.second,
                notificationId = FOREGROUND_NOTIFICATION_ID,
                fullScreen = true,
                silent = true,
                scheduledTimes = activeDoses.values.map { it.second }.toLongArray(),
            )
            nm?.notify(FOREGROUND_NOTIFICATION_ID, notif)
        }
    }

    private fun startAlarmAudio(medicine: MedicineEntity) {
        val targetVol = medicine.volumePercent.coerceIn(10, 100) / 100f
        val startVol = if (medicine.gradualVolume) targetVol * 0.15f else targetVol
        val candidates = listOfNotNull(
            NotificationHelper.resolveSoundUri(medicine),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
        ).distinct()
        mediaPlayer = candidates.firstNotNullOfOrNull { uri -> createPlayer(uri, startVol) }
        if (mediaPlayer != null && medicine.gradualVolume) {
            rampJob = serviceScope.launch {
                val steps = 20
                for (i in 1..steps) {
                    delay(1_000L)
                    val vol = (targetVol * 0.15f) + (targetVol * 0.85f * (i.toFloat() / steps))
                    runCatching { mediaPlayer?.setVolume(vol, vol) }
                }
            }
        }
    }

    private fun createPlayer(uri: Uri, volume: Float): MediaPlayer? {
        val player = MediaPlayer()
        return runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            val path = uri.path
            if (uri.scheme == "file" && path != null && File(path).exists()) {
                player.setDataSource(path)
            } else {
                player.setDataSource(this, uri)
            }
            player.isLooping = true
            player.prepare()
            player.setVolume(volume, volume)
            player.start()
            player
        }.onFailure { player.release() }.getOrNull()
    }

    /** Keeps unanswered doses visible, with their actions, after the sound stops. */
    private suspend fun postUnansweredNotifications() {
        val app = applicationContext as DaruYadApp
        val people = app.repository.getAllPeople().associate { it.id to it.name }
        val nm = getSystemService(NotificationManager::class.java) ?: return
        activeDoses.values.toList().groupBy { it.second }.forEach { (scheduledAt, doses) ->
            val notifId = 10_000 + (scheduledAt / 60_000L % 4000L).toInt()
            val notification = NotificationHelper.buildDoseNotification(
                context = this,
                medicines = doses.map { it.first },
                personNames = people,
                scheduledAtMillis = scheduledAt,
                notificationId = notifId,
                fullScreen = false,
                silent = true,
                scheduledTimes = doses.map { it.second }.toLongArray(),
            )
            runCatching { nm.notify(notifId, notification) }
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "DaruYad:AlarmWakeLock",
        ).apply {
            setReferenceCounted(false)
            acquire(5 * 60_000L)
        }
    }

    private fun stopPlaybackAndSelf() {
        rampJob?.cancel()
        autoStopJob?.cancel()
        mediaPlayer?.let {
            runCatching { if (it.isPlaying) it.stop() }
            runCatching { it.release() }
        }
        mediaPlayer = null
        vibrator?.let { runCatching { it.cancel() } }
        vibrator = null
        wakeLock?.let { if (it.isHeld) runCatching { it.release() } }
        wakeLock = null
        activeDoses.clear()
        _activeItems.value = emptyList()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopPlaybackAndSelf()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val FOREGROUND_NOTIFICATION_ID = 9001
        const val ACTION_START = "com.example.daruyad.ALARM_SERVICE_START"
        const val ACTION_STOP = "com.example.daruyad.ALARM_SERVICE_STOP"
        const val ACTION_DISMISS_MEDS = "com.example.daruyad.ALARM_SERVICE_DISMISS"

        private val _activeItems = MutableStateFlow<List<ActiveAlarmItem>>(emptyList())
        val activeItems = _activeItems.asStateFlow()

        fun start(context: Context, medicineIds: LongArray, scheduledAtMillis: Long, scheduledTimes: LongArray? = null): Boolean {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(NotificationHelper.EXTRA_MEDICINE_IDS, medicineIds)
                putExtra(NotificationHelper.EXTRA_SCHEDULED_AT, scheduledAtMillis)
                scheduledTimes?.let { putExtra(NotificationHelper.EXTRA_SCHEDULED_ATS, it) }
            }
            return runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.isSuccess
        }

        fun dismiss(context: Context, medicineIds: LongArray) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_DISMISS_MEDS
                putExtra(NotificationHelper.EXTRA_MEDICINE_IDS, medicineIds)
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
