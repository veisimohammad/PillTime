package com.example.core

import android.content.Context
import android.net.Uri
import com.example.data.DaruRepository
import com.example.data.db.DoseLogEntity
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.db.PrescriptionEntity
import com.example.data.db.SnoozeEntryEntity
import com.example.data.model.AlertMode
import com.example.data.model.DoseStatus
import com.example.data.model.MedicineForm
import com.example.data.model.ScheduleType
import com.example.data.model.SoundType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val peopleCount: Int,
    val prescriptionsCount: Int,
    val medicinesCount: Int,
    val logsCount: Int,
    val mediaFilesCount: Int,
)

/**
 * Full offline backup and restore using a standard ZIP archive containing:
 * - data.json (all Room entities)
 * - photos/<filename> (all medicine photos)
 * - sounds/<filename> (all custom audio files)
 */
object BackupManager {
    private const val ENTRY_DATA = "data.json"
    private const val BACKUP_VERSION = 2

    suspend fun exportToUri(
        context: Context,
        repository: DaruRepository,
        destinationUri: Uri,
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val people = repository.getAllPeople()
            val prescriptions = repository.getAllPrescriptions()
            val medicines = repository.getAllMedicines()
            val logs = repository.getAllLogs()
            val snoozes = repository.getAllSnoozes()

            val json = JSONObject().apply {
                put("version", BACKUP_VERSION)
                put("exportedAt", System.currentTimeMillis())
                put("people", JSONArray().apply {
                    people.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("relation", p.relation)
                            put("colorHex", p.colorHex)
                            put("notes", p.notes)
                            put("createdAt", p.createdAt)
                        })
                    }
                })
                put("prescriptions", JSONArray().apply {
                    prescriptions.forEach { pr ->
                        put(JSONObject().apply {
                            put("id", pr.id)
                            put("personId", pr.personId)
                            put("title", pr.title)
                            put("doctorName", pr.doctorName)
                            put("dateMillis", pr.dateMillis)
                            put("notes", pr.notes)
                            put("createdAt", pr.createdAt)
                        })
                    }
                })
                put("medicines", JSONArray().apply {
                    medicines.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("personId", m.personId)
                            put("prescriptionId", m.prescriptionId ?: JSONObject.NULL)
                            put("name", m.name)
                            put("form", m.form.name)
                            put("doseLabel", m.doseLabel)
                            put("dosePerIntake", m.dosePerIntake)
                            put("photoFile", m.photoPath?.let { File(it).name } ?: JSONObject.NULL)
                            put("notes", m.notes)
                            put("colorHex", m.colorHex)
                            put("startDateMillis", m.startDateMillis)
                            put("durationDays", m.durationDays ?: JSONObject.NULL)
                            put("scheduleType", m.scheduleType.name)
                            put("intervalHours", m.intervalHours)
                            put("intervalStartMinute", m.intervalStartMinute)
                            put("timesCsv", m.timesCsv)
                            put("weekdaysCsv", m.weekdaysCsv)
                            put("monthlyDaysCsv", m.monthlyDaysCsv)
                            put("isEnabled", m.isEnabled)
                            put("isArchived", m.isArchived)
                            put("alertMode", m.alertMode.name)
                            put("soundType", m.soundType.name)
                            put(
                                "soundRef",
                                when {
                                    m.soundType == SoundType.CUSTOM_FILE && !m.soundUri.isNullOrBlank() -> File(m.soundUri).name
                                    else -> m.soundUri ?: JSONObject.NULL
                                }
                            )
                            put("soundTitle", m.soundTitle)
                            put("customNotificationText", m.customNotificationText)
                            put("vibrate", m.vibrate)
                            put("volumePercent", m.volumePercent)
                            put("gradualVolume", m.gradualVolume)
                            put("snoozeMinutes", m.snoozeMinutes)
                            put("maxRepeatCount", m.maxRepeatCount)
                            put("channelVersion", m.channelVersion)
                            put("trackStock", m.trackStock)
                            put("stockQuantity", m.stockQuantity)
                            put("stockUnit", m.stockUnit)
                            put("lowStockThreshold", m.lowStockThreshold)
                            put("createdAt", m.createdAt)
                            put("updatedAt", m.updatedAt)
                        })
                    }
                })
                put("doseLogs", JSONArray().apply {
                    logs.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("medicineId", l.medicineId)
                            put("personId", l.personId)
                            put("medicineName", l.medicineName)
                            put("personName", l.personName)
                            put("medicineColorHex", l.medicineColorHex)
                            put("scheduledAtMillis", l.scheduledAtMillis)
                            put("actionAtMillis", l.actionAtMillis)
                            put("status", l.status.name)
                            put("snoozeCount", l.snoozeCount)
                            put("notes", l.notes)
                        })
                    }
                })
                put("snoozes", JSONArray().apply {
                    snoozes.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("medicineId", s.medicineId)
                            put("originalScheduledAtMillis", s.originalScheduledAtMillis)
                            put("triggerAtMillis", s.triggerAtMillis)
                            put("repeatCount", s.repeatCount)
                        })
                    }
                })
            }

            var mediaCount = 0
            val os = context.contentResolver.openOutputStream(destinationUri)
                ?: throw IllegalStateException("خطا در باز کردن مسیر ذخیره فایل")

            ZipOutputStream(BufferedOutputStream(os)).use { zip ->
                // Write JSON data
                zip.putNextEntry(ZipEntry(ENTRY_DATA))
                zip.write(json.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                // Write photos
                val photosDir = MediaStorage.photosDir(context)
                photosDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                    zip.putNextEntry(ZipEntry("photos/${file.name}"))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                    mediaCount++
                }

                // Write custom sounds
                val soundsDir = MediaStorage.soundsDir(context)
                soundsDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                    zip.putNextEntry(ZipEntry("sounds/${file.name}"))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                    mediaCount++
                }
            }

            BackupSummary(
                peopleCount = people.size,
                prescriptionsCount = prescriptions.size,
                medicinesCount = medicines.size,
                logsCount = logs.size,
                mediaFilesCount = mediaCount,
            )
        }
    }

    suspend fun importFromUri(
        context: Context,
        repository: DaruRepository,
        sourceUri: Uri,
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val ins = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("خطا در خواندن فایل پشتیبان")

            val photosDir = MediaStorage.photosDir(context)
            val soundsDir = MediaStorage.soundsDir(context)
            val photosCanonical = photosDir.canonicalPath
            val soundsCanonical = soundsDir.canonicalPath

            var jsonText: String? = null
            var mediaCount = 0

            ZipInputStream(BufferedInputStream(ins)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    when {
                        name == ENTRY_DATA -> {
                            jsonText = zip.readBytes().toString(Charsets.UTF_8)
                        }
                        name.startsWith("photos/") && !entry.isDirectory -> {
                            val fileName = File(name).name
                            val dest = File(photosDir, fileName)
                            if (dest.canonicalPath.startsWith(photosCanonical)) {
                                FileOutputStream(dest).use { zip.copyTo(it) }
                                mediaCount++
                            }
                        }
                        name.startsWith("sounds/") && !entry.isDirectory -> {
                            val fileName = File(name).name
                            val dest = File(soundsDir, fileName)
                            if (dest.canonicalPath.startsWith(soundsCanonical)) {
                                FileOutputStream(dest).use { zip.copyTo(it) }
                                mediaCount++
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val raw = jsonText ?: throw IllegalStateException("فایل پشتیبان معتبر نیست")
            val root = JSONObject(raw)
            require(root.optInt("version", 0) in 1..BACKUP_VERSION) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود" }

            val people = mutableListOf<PersonEntity>()
            val peopleArr = root.optJSONArray("people") ?: JSONArray()
            for (i in 0 until peopleArr.length()) {
                val o = peopleArr.getJSONObject(i)
                people.add(
                    PersonEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        relation = o.optString("relation", "شخصی"),
                        colorHex = o.optLong("colorHex", 0xFF0F9D8A),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
            }

            val prescriptions = mutableListOf<PrescriptionEntity>()
            val prArr = root.optJSONArray("prescriptions") ?: JSONArray()
            for (i in 0 until prArr.length()) {
                val o = prArr.getJSONObject(i)
                prescriptions.add(
                    PrescriptionEntity(
                        id = o.getLong("id"),
                        personId = o.getLong("personId"),
                        title = o.getString("title"),
                        doctorName = o.optString("doctorName", ""),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
            }

            val medicines = mutableListOf<MedicineEntity>()
            val mArr = root.optJSONArray("medicines") ?: JSONArray()
            for (i in 0 until mArr.length()) {
                val o = mArr.getJSONObject(i)
                val photoFile = if (o.isNull("photoFile")) null else o.optString("photoFile")
                val soundType = runCatching { SoundType.valueOf(o.optString("soundType")) }
                    .getOrDefault(SoundType.DEFAULT_NOTIFICATION)
                val soundRef = if (o.isNull("soundRef")) null else o.optString("soundRef")
                val resolvedSoundUri = when {
                    soundType == SoundType.CUSTOM_FILE && !soundRef.isNullOrBlank() ->
                        File(soundsDir, File(soundRef).name).absolutePath
                    else -> soundRef
                }
                medicines.add(
                    MedicineEntity(
                        id = o.getLong("id"),
                        personId = o.getLong("personId"),
                        prescriptionId = if (o.isNull("prescriptionId")) null else o.optLong("prescriptionId"),
                        name = o.getString("name"),
                        form = runCatching { MedicineForm.valueOf(o.optString("form")) }
                            .getOrDefault(MedicineForm.PILL),
                        doseLabel = o.optString("doseLabel", "۱ عدد"),
                        dosePerIntake = o.optDouble("dosePerIntake", 1.0),
                        photoPath = photoFile?.let { File(photosDir, File(it).name).absolutePath },
                        notes = o.optString("notes", ""),
                        colorHex = o.optLong("colorHex", 0xFF0F9D8A),
                        startDateMillis = o.optLong("startDateMillis", System.currentTimeMillis()),
                        durationDays = if (o.isNull("durationDays")) null else o.optInt("durationDays"),
                        scheduleType = runCatching { ScheduleType.valueOf(o.optString("scheduleType")) }
                            .getOrDefault(ScheduleType.DAILY_TIMES),
                        intervalHours = o.optInt("intervalHours", 8),
                        intervalStartMinute = o.optInt("intervalStartMinute", 480),
                        timesCsv = o.optString("timesCsv", "08:00"),
                        weekdaysCsv = o.optString("weekdaysCsv", "0,1,2,3,4,5,6"),
                        monthlyDaysCsv = o.optString("monthlyDaysCsv", "1"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        isArchived = o.optBoolean("isArchived", false),
                        alertMode = runCatching { AlertMode.valueOf(o.optString("alertMode")) }
                            .getOrDefault(AlertMode.NOTIFICATION),
                        soundType = soundType,
                        soundUri = resolvedSoundUri,
                        soundTitle = o.optString("soundTitle", "صدای پیش‌فرض"),
                        customNotificationText = o.optString("customNotificationText", ""),
                        vibrate = o.optBoolean("vibrate", true),
                        volumePercent = o.optInt("volumePercent", 90),
                        gradualVolume = o.optBoolean("gradualVolume", false),
                        snoozeMinutes = o.optInt("snoozeMinutes", 10),
                        maxRepeatCount = o.optInt("maxRepeatCount", 3),
                        channelVersion = o.optInt("channelVersion", 1),
                        trackStock = o.optBoolean("trackStock", false),
                        stockQuantity = o.optDouble("stockQuantity", 0.0),
                        stockUnit = o.optString("stockUnit", "عدد"),
                        lowStockThreshold = o.optDouble("lowStockThreshold", 5.0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }

            val logs = mutableListOf<DoseLogEntity>()
            val lArr = root.optJSONArray("doseLogs") ?: JSONArray()
            for (i in 0 until lArr.length()) {
                val o = lArr.getJSONObject(i)
                val status = runCatching { DoseStatus.valueOf(o.optString("status")) }.getOrNull() ?: continue
                logs.add(
                    DoseLogEntity(
                        id = o.getLong("id"),
                        medicineId = o.getLong("medicineId"),
                        personId = o.getLong("personId"),
                        medicineName = o.optString("medicineName", ""),
                        personName = o.optString("personName", ""),
                        medicineColorHex = o.optLong("medicineColorHex", 0xFF0F9D8A),
                        scheduledAtMillis = o.getLong("scheduledAtMillis"),
                        actionAtMillis = o.getLong("actionAtMillis"),
                        status = status,
                        snoozeCount = o.optInt("snoozeCount", 0),
                        notes = o.optString("notes", ""),
                    )
                )
            }

            val snoozes = mutableListOf<SnoozeEntryEntity>()
            val sArr = root.optJSONArray("snoozes") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val o = sArr.getJSONObject(i)
                snoozes.add(
                    SnoozeEntryEntity(
                        id = o.getLong("id"),
                        medicineId = o.getLong("medicineId"),
                        originalScheduledAtMillis = o.getLong("originalScheduledAtMillis"),
                        triggerAtMillis = o.getLong("triggerAtMillis"),
                        repeatCount = o.optInt("repeatCount", 1),
                    )
                )
            }

            repository.replaceAllData(people, prescriptions, medicines, logs, snoozes)

            BackupSummary(
                peopleCount = people.size,
                prescriptionsCount = prescriptions.size,
                medicinesCount = medicines.size,
                logsCount = logs.size,
                mediaFilesCount = mediaCount,
            )
        }
    }
}
