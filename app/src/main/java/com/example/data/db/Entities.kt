package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AlertMode
import com.example.data.model.DoseStatus
import com.example.data.model.MedicineForm
import com.example.data.model.ScheduleType
import com.example.data.model.SoundType

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relation: String,
    val colorHex: Long = 0xFF0F9D8A,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "prescriptions",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("personId")],
)
data class PrescriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val title: String,
    val doctorName: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "medicines",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PrescriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["prescriptionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("personId"), Index("prescriptionId")],
)
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val prescriptionId: Long? = null,
    val name: String,
    val form: MedicineForm = MedicineForm.PILL,
    val doseLabel: String = "۱ عدد",
    val dosePerIntake: Double = 1.0,
    val photoPath: String? = null,
    val notes: String = "",
    val colorHex: Long = 0xFF0F9D8A,
    val startDateMillis: Long = System.currentTimeMillis(),
    val durationDays: Int? = null, // null = ongoing (مداوم)
    val scheduleType: ScheduleType = ScheduleType.DAILY_TIMES,
    val intervalHours: Int = 8,
    val intervalStartMinute: Int = 8 * 60,
    val timesCsv: String = "08:00,20:00",
    val weekdaysCsv: String = "0,1,2,3,4,5,6",
    val monthlyDaysCsv: String = "1",
    // Per-medicine alerts
    val isEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    val alertMode: AlertMode = AlertMode.NOTIFICATION,
    val soundType: SoundType = SoundType.DEFAULT_NOTIFICATION,
    val soundUri: String? = null,
    val soundTitle: String = "صدای اعلان پیش‌فرض",
    val customNotificationText: String = "",
    val vibrate: Boolean = true,
    val volumePercent: Int = 90,
    val gradualVolume: Boolean = false,
    val snoozeMinutes: Int = 10,
    val maxRepeatCount: Int = 3,
    val channelVersion: Int = 1,
    // Stock tracking
    val trackStock: Boolean = false,
    val stockQuantity: Double = 0.0,
    val stockUnit: String = "عدد",
    val lowStockThreshold: Double = 5.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isLowStock: Boolean
        get() = trackStock && stockQuantity <= lowStockThreshold

    fun notificationChannelId(): String = "daru_med_${id}_v${channelVersion}"
}

@Entity(
    tableName = "dose_logs",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["medicineId", "scheduledAtMillis"], unique = true),
        Index("personId"),
        Index("actionAtMillis"),
    ],
)
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    val personId: Long,
    val medicineName: String,
    val personName: String,
    val medicineColorHex: Long,
    val scheduledAtMillis: Long,
    val actionAtMillis: Long = System.currentTimeMillis(),
    val status: DoseStatus,
    val snoozeCount: Int = 0,
    val notes: String = "",
)

@Entity(
    tableName = "snooze_entries",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["medicineId", "originalScheduledAtMillis"], unique = true)],
)
data class SnoozeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    val originalScheduledAtMillis: Long,
    val triggerAtMillis: Long,
    val repeatCount: Int = 1,
)
