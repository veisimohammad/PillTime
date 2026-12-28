package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.PersianFormat
import com.example.data.DaruRepository
import com.example.data.db.AppDatabase
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.db.SnoozeEntryEntity
import com.example.data.model.DoseStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DoseRecordingTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        AppDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val repo = DaruRepository(db)

    @After
    fun close() = db.close()

    @Test
    fun takingASnoozedDoseUpdatesStockAndRemovesSnooze() = runBlocking {
        val person = repo.savePerson(PersonEntity(name = "a", relation = "b"))
        val id = repo.saveMedicine(
            MedicineEntity(personId = person, name = "m", trackStock = true, stockQuantity = 10.0),
        )
        repo.saveSnooze(SnoozeEntryEntity(medicineId = id, originalScheduledAtMillis = 1_000L, triggerAtMillis = 2_000L))
        repo.recordDoseAction(id, 1_000L, DoseStatus.TAKEN)

        assertTrue(repo.isResolved(id, 1_000L))
        assertNull(repo.getSnooze(id, 1_000L))
        assertEquals(9.0, repo.getMedicineById(id)!!.stockQuantity, 0.001)
    }

    @Test
    fun parsesPersianAndArabicNumbers() {
        assertEquals(30.0, PersianFormat.parseDecimal("۳۰")!!, 0.0)
        assertEquals(30.0, PersianFormat.parseDecimal("٣٠")!!, 0.0)
        assertEquals(1.5, PersianFormat.parseDecimal("۱٫۵")!!, 0.0)
        assertNull(PersianFormat.parseDecimal("abc"))
    }
}
