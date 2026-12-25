package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY createdAt ASC")
    suspend fun getAll(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getById(id: Long): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(person: PersonEntity): Long

    @Update
    suspend fun update(person: PersonEntity)

    @Delete
    suspend fun delete(person: PersonEntity)

    @Query("DELETE FROM people")
    suspend fun deleteAll()
}

@Dao
interface PrescriptionDao {
    @Query("SELECT * FROM prescriptions ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<PrescriptionEntity>>

    @Query("SELECT * FROM prescriptions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAll(): List<PrescriptionEntity>

    @Query("SELECT * FROM prescriptions WHERE personId = :personId ORDER BY dateMillis DESC")
    fun observeByPerson(personId: Long): Flow<List<PrescriptionEntity>>

    @Query("SELECT * FROM prescriptions WHERE id = :id")
    suspend fun getById(id: Long): PrescriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(prescription: PrescriptionEntity): Long

    @Update
    suspend fun update(prescription: PrescriptionEntity)

    @Delete
    suspend fun delete(prescription: PrescriptionEntity)

    @Query("DELETE FROM prescriptions")
    suspend fun deleteAll()
}

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY isEnabled DESC, name ASC")
    fun observeAll(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines ORDER BY id ASC")
    suspend fun getAll(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE isEnabled = 1 ORDER BY id ASC")
    suspend fun getEnabled(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun getById(id: Long): MedicineEntity?

    @Query("SELECT * FROM medicines WHERE id = :id")
    fun observeById(id: Long): Flow<MedicineEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(medicine: MedicineEntity): Long

    @Update
    suspend fun update(medicine: MedicineEntity)

    @Delete
    suspend fun delete(medicine: MedicineEntity)

    @Query("DELETE FROM medicines")
    suspend fun deleteAll()

    @Query("UPDATE medicines SET stockQuantity = MAX(0, stockQuantity - :amount), updatedAt = :now WHERE id = :id AND trackStock = 1")
    suspend fun decrementStock(id: Long, amount: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE medicines SET stockQuantity = stockQuantity + :amount, updatedAt = :now WHERE id = :id AND trackStock = 1")
    suspend fun incrementStock(id: Long, amount: Double, now: Long = System.currentTimeMillis())
}

@Dao
interface DoseLogDao {
    @Query("SELECT * FROM dose_logs ORDER BY actionAtMillis DESC")
    fun observeAll(): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs ORDER BY actionAtMillis DESC")
    suspend fun getAll(): List<DoseLogEntity>

    @Query("SELECT * FROM dose_logs WHERE scheduledAtMillis BETWEEN :startMillis AND :endMillis")
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs WHERE medicineId = :medicineId AND scheduledAtMillis = :scheduledAtMillis LIMIT 1")
    suspend fun getByMedicineAndTime(medicineId: Long, scheduledAtMillis: Long): DoseLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DoseLogEntity): Long

    @Delete
    suspend fun delete(log: DoseLogEntity)

    @Query("DELETE FROM dose_logs")
    suspend fun deleteAll()
}

@Dao
interface SnoozeDao {
    @Query("SELECT * FROM snooze_entries ORDER BY triggerAtMillis ASC")
    fun observeAll(): Flow<List<SnoozeEntryEntity>>

    @Query("SELECT * FROM snooze_entries ORDER BY triggerAtMillis ASC")
    suspend fun getAll(): List<SnoozeEntryEntity>

    @Query("SELECT * FROM snooze_entries WHERE medicineId = :medicineId AND originalScheduledAtMillis = :originalMillis LIMIT 1")
    suspend fun get(medicineId: Long, originalMillis: Long): SnoozeEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SnoozeEntryEntity): Long

    @Query("DELETE FROM snooze_entries WHERE medicineId = :medicineId AND originalScheduledAtMillis = :originalMillis")
    suspend fun deleteByKey(medicineId: Long, originalMillis: Long)

    @Query("DELETE FROM snooze_entries WHERE medicineId = :medicineId")
    suspend fun deleteForMedicine(medicineId: Long)

    @Query("DELETE FROM snooze_entries")
    suspend fun deleteAll()
}
