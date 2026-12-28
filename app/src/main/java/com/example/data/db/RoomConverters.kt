package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.model.AlertMode
import com.example.data.model.DoseStatus
import com.example.data.model.MedicineForm
import com.example.data.model.ScheduleType
import com.example.data.model.SoundType

class RoomConverters {
    @TypeConverter fun fromMedicineForm(value: MedicineForm): String = value.name
    @TypeConverter fun toMedicineForm(value: String): MedicineForm =
        runCatching { MedicineForm.valueOf(value) }.getOrDefault(MedicineForm.PILL)

    @TypeConverter fun fromScheduleType(value: ScheduleType): String = value.name
    @TypeConverter fun toScheduleType(value: String): ScheduleType =
        runCatching { ScheduleType.valueOf(value) }.getOrDefault(ScheduleType.DAILY_TIMES)

    @TypeConverter fun fromAlertMode(value: AlertMode): String = value.name
    @TypeConverter fun toAlertMode(value: String): AlertMode =
        runCatching { AlertMode.valueOf(value) }.getOrDefault(AlertMode.NOTIFICATION)

    @TypeConverter fun fromSoundType(value: SoundType): String = value.name
    @TypeConverter fun toSoundType(value: String): SoundType =
        runCatching { SoundType.valueOf(value) }.getOrDefault(SoundType.DEFAULT_NOTIFICATION)

    @TypeConverter fun fromDoseStatus(value: DoseStatus): String = value.name
    @TypeConverter fun toDoseStatus(value: String): DoseStatus =
        runCatching { DoseStatus.valueOf(value) }.getOrDefault(DoseStatus.SKIPPED)
}
