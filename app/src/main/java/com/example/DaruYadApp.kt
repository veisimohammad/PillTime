package com.example

import android.app.Application
import com.example.core.MediaStorage
import com.example.alarm.AlarmScheduler
import com.example.alarm.NotificationHelper
import com.example.data.DaruRepository
import com.example.data.PreferencesRepository
import com.example.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DaruYadApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: DaruRepository by lazy { DaruRepository(database) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureSystemChannels(this)
        appScope.launch {
            AlarmScheduler.rescheduleAll(this@DaruYadApp, repository, restorePastSnoozes = false)
            val medicines = repository.getAllMedicines()
            MediaStorage.deleteUnused(this@DaruYadApp, medicines.flatMap { listOf(it.photoPath, it.soundUri) })
        }
    }
}
