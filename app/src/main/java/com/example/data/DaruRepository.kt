package com.example.data

import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.db.DoseLogEntity
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.db.PrescriptionEntity
import com.example.data.db.SnoozeEntryEntity
import com.example.data.model.DoseStatus
import kotlinx.coroutines.flow.Flow

class DaruRepository(private val db: AppDatabase) {
    val people: Flow<List<PersonEntity>> = db.personDao().observeAll()
    val prescriptions: Flow<List<PrescriptionEntity>> = db.prescriptionDao().observeAll()
    val medicines: Flow<List<MedicineEntity>> = db.medicineDao().observeAll()
    val doseLogs: Flow<List<DoseLogEntity>> = db.doseLogDao().observeAll()
    val snoozes: Flow<List<SnoozeEntryEntity>> = db.snoozeDao().observeAll()

    fun observeMedicine(id: Long): Flow<MedicineEntity?> = db.medicineDao().observeById(id)
    fun observeLogsBetween(startMillis: Long, endMillis: Long): Flow<List<DoseLogEntity>> =
        db.doseLogDao().observeBetween(startMillis, endMillis)

    suspend fun getAllPeople(): List<PersonEntity> = db.personDao().getAll()
    suspend fun getAllPrescriptions(): List<PrescriptionEntity> = db.prescriptionDao().getAll()
    suspend fun getAllMedicines(): List<MedicineEntity> = db.medicineDao().getAll()
    suspend fun getEnabledMedicines(): List<MedicineEntity> = db.medicineDao().getEnabled()
    suspend fun getMedicineById(id: Long): MedicineEntity? = db.medicineDao().getById(id)
    suspend fun getPersonById(id: Long): PersonEntity? = db.personDao().getById(id)
    suspend fun getAllLogs(): List<DoseLogEntity> = db.doseLogDao().getAll()
    suspend fun getAllSnoozes(): List<SnoozeEntryEntity> = db.snoozeDao().getAll()

    suspend fun savePerson(person: PersonEntity): Long =
        if (person.id == 0L) db.personDao().insert(person)
        else {
            db.personDao().update(person)
            person.id
        }

    suspend fun deletePerson(person: PersonEntity) = db.personDao().delete(person)

    suspend fun savePrescription(prescription: PrescriptionEntity): Long =
        if (prescription.id == 0L) db.prescriptionDao().insert(prescription)
        else {
            db.prescriptionDao().update(prescription)
            prescription.id
        }

    suspend fun deletePrescription(prescription: PrescriptionEntity) = db.prescriptionDao().delete(prescription)

    suspend fun saveMedicine(medicine: MedicineEntity): Long {
        val existing = if (medicine.id != 0L) db.medicineDao().getById(medicine.id) else null
        val adjusted = if (existing != null && notificationSettingsChanged(existing, medicine)) {
            medicine.copy(channelVersion = existing.channelVersion + 1, updatedAt = System.currentTimeMillis())
        } else {
            medicine.copy(updatedAt = System.currentTimeMillis())
        }
        return if (adjusted.id == 0L) {
            db.medicineDao().insert(adjusted)
        } else {
            db.medicineDao().update(adjusted)
            adjusted.id
        }
    }

    private fun notificationSettingsChanged(old: MedicineEntity, new: MedicineEntity): Boolean {
        return old.soundType != new.soundType ||
            old.soundUri != new.soundUri ||
            old.vibrate != new.vibrate ||
            old.colorHex != new.colorHex ||
            old.alertMode != new.alertMode ||
            old.name != new.name ||
            old.volumePercent != new.volumePercent
    }

    suspend fun deleteMedicine(medicine: MedicineEntity) {
        db.withTransaction {
            db.snoozeDao().deleteForMedicine(medicine.id)
            db.medicineDao().update(medicine.copy(isArchived = true, isEnabled = false, trackStock = false, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun recordDoseAction(
        medicineId: Long,
        scheduledAtMillis: Long,
        status: DoseStatus,
        notes: String = "",
        actionAtMillis: Long = System.currentTimeMillis(),
    ): MedicineEntity? {
        val med = db.medicineDao().getById(medicineId) ?: return null
        val person = db.personDao().getById(med.personId)
        val existing = db.doseLogDao().getByMedicineAndTime(medicineId, scheduledAtMillis)

        val log = DoseLogEntity(
            id = existing?.id ?: 0L,
            medicineId = med.id,
            personId = med.personId,
            medicineName = med.name,
            personName = person?.name ?: "نامشخص",
            medicineColorHex = med.colorHex,
            scheduledAtMillis = scheduledAtMillis,
            actionAtMillis = actionAtMillis,
            status = status,
            snoozeCount = (existing?.snoozeCount ?: 0) + if (status == DoseStatus.SNOOZED) 1 else 0,
            notes = notes,
        )
        db.doseLogDao().upsert(log)

        // Update stock atomically on status transitions
        val wasTaken = existing?.status == DoseStatus.TAKEN
        if (med.trackStock) {
            if (!wasTaken && status == DoseStatus.TAKEN) {
                db.medicineDao().decrementStock(med.id, med.dosePerIntake)
            } else if (wasTaken && status != DoseStatus.TAKEN) {
                db.medicineDao().incrementStock(med.id, med.dosePerIntake)
            }
        }

        if (status != DoseStatus.SNOOZED) {
            db.snoozeDao().deleteByKey(medicineId, scheduledAtMillis)
        }
        return db.medicineDao().getById(medicineId)
    }

    suspend fun getLog(medicineId: Long, scheduledAtMillis: Long): DoseLogEntity? =
        db.doseLogDao().getByMedicineAndTime(medicineId, scheduledAtMillis)

    suspend fun isResolved(medicineId: Long, scheduledAtMillis: Long): Boolean {
        val status = getLog(medicineId, scheduledAtMillis)?.status
        return status == DoseStatus.TAKEN || status == DoseStatus.SKIPPED || status == DoseStatus.MISSED
    }

    suspend fun deleteDoseLog(log: DoseLogEntity) = db.doseLogDao().delete(log)

    suspend fun saveSnooze(entry: SnoozeEntryEntity) = db.snoozeDao().upsert(entry)
    suspend fun getSnooze(medicineId: Long, originalMillis: Long): SnoozeEntryEntity? =
        db.snoozeDao().get(medicineId, originalMillis)
    suspend fun deleteSnooze(medicineId: Long, originalMillis: Long) =
        db.snoozeDao().deleteByKey(medicineId, originalMillis)

    suspend fun replaceAllData(
        people: List<PersonEntity>,
        prescriptions: List<PrescriptionEntity>,
        medicines: List<MedicineEntity>,
        logs: List<DoseLogEntity>,
        snoozes: List<SnoozeEntryEntity>,
    ) {
        db.withTransaction {
            db.snoozeDao().deleteAll()
            db.doseLogDao().deleteAll()
            db.medicineDao().deleteAll()
            db.prescriptionDao().deleteAll()
            db.personDao().deleteAll()
            people.forEach { db.personDao().insert(it) }
            prescriptions.forEach { db.prescriptionDao().insert(it) }
            medicines.forEach { db.medicineDao().insert(it) }
            logs.forEach { db.doseLogDao().upsert(it) }
            snoozes.forEach { db.snoozeDao().upsert(it) }
        }
    }
}
