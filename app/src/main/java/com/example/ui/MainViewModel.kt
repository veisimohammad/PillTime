package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DaruYadApp
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmForegroundService
import com.example.alarm.NotificationHelper
import com.example.core.BackupManager
import com.example.core.BackupSummary
import com.example.core.JalaliCalendar
import com.example.data.AppPreferences
import com.example.data.db.DoseLogEntity
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.db.PrescriptionEntity
import com.example.data.db.SnoozeEntryEntity
import com.example.data.model.DoseStatus
import com.example.data.model.TimelineStatus
import com.example.scheduling.ScheduleEngine
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimelineDoseItem(
    val medicine: MedicineEntity,
    val person: PersonEntity?,
    val scheduledAtMillis: Long,
    val status: TimelineStatus,
    val log: DoseLogEntity? = null,
    val snoozeTriggerMillis: Long? = null,
)

data class TodaySummary(
    val selectedDateMillis: Long,
    val items: List<TimelineDoseItem>,
    val takenCount: Int,
    val skippedCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
)

data class DaruUiState(
    val people: List<PersonEntity> = emptyList(),
    val prescriptions: List<PrescriptionEntity> = emptyList(),
    val medicines: List<MedicineEntity> = emptyList(),
    val doseLogs: List<DoseLogEntity> = emptyList(),
    val snoozes: List<SnoozeEntryEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val selectedDateMillis: Long = JalaliCalendar.startOfDayMillis(System.currentTimeMillis()),
    val selectedTodayPersonId: Long? = null,
    val selectedMedicinePersonFilter: Long? = null,
    val historyPersonFilter: Long? = null,
    val historyMedicineFilter: Long? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DaruYadApp
    private val repo = app.repository
    private val prefsRepo = app.preferences

    private val _selectedDateMillis = MutableStateFlow(JalaliCalendar.startOfDayMillis(System.currentTimeMillis()))
    private val _selectedTodayPersonId = MutableStateFlow<Long?>(null)
    private val _selectedMedPersonFilter = MutableStateFlow<Long?>(null)
    private val _historyPersonFilter = MutableStateFlow<Long?>(null)
    private val _historyMedicineFilter = MutableStateFlow<Long?>(null)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val baseData = combine(
        repo.people,
        repo.prescriptions,
        repo.medicines,
        repo.doseLogs,
        repo.snoozes,
    ) { people, prescriptions, medicines, logs, snoozes ->
        BaseData(people, prescriptions, medicines, logs, snoozes)
    }

    private val filterData = combine(
        _selectedDateMillis,
        _selectedTodayPersonId,
        _selectedMedPersonFilter,
        _historyPersonFilter,
        _historyMedicineFilter,
    ) { date, todayPerson, medPerson, histPerson, histMed ->
        FilterData(date, todayPerson, medPerson, histPerson, histMed)
    }

    val uiState: StateFlow<DaruUiState> = combine(
        baseData,
        filterData,
        prefsRepo.preferences,
    ) { base, filters, prefs ->
        DaruUiState(
            people = base.people,
            prescriptions = base.prescriptions,
            medicines = base.medicines,
            doseLogs = base.logs,
            snoozes = base.snoozes,
            preferences = prefs,
            selectedDateMillis = filters.selectedDate,
            selectedTodayPersonId = filters.todayPersonId,
            selectedMedicinePersonFilter = filters.medPersonId,
            historyPersonFilter = filters.histPersonId,
            historyMedicineFilter = filters.histMedId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DaruUiState())

    private var lastToday = JalaliCalendar.startOfDayMillis(System.currentTimeMillis())
    private val ticker = flow {
        while (true) {
            emit(Unit)
            delay(30_000L)
        }
    }

    val todaySummary: StateFlow<TodaySummary> = combine(uiState, ticker) { state, _ ->
        val today = JalaliCalendar.startOfDayMillis(System.currentTimeMillis())
        if (today != lastToday) {
            if (_selectedDateMillis.value == lastToday) _selectedDateMillis.value = today
            lastToday = today
        }
        buildTodaySummary(state)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TodaySummary(_selectedDateMillis.value, emptyList(), 0, 0, 0, 0f),
    )

    private fun buildTodaySummary(state: DaruUiState): TodaySummary {
        val peopleMap = state.people.associateBy { it.id }
        val dayStart = JalaliCalendar.startOfDayMillis(state.selectedDateMillis)
        val dayEnd = JalaliCalendar.endOfDayMillis(state.selectedDateMillis)
        val now = System.currentTimeMillis()

        val logsByKey = state.doseLogs
            .filter { it.scheduledAtMillis in dayStart..dayEnd }
            .associateBy { it.medicineId to it.scheduledAtMillis }

        val snoozesByKey = state.snoozes.associateBy { it.medicineId to it.originalScheduledAtMillis }

        val items = mutableListOf<TimelineDoseItem>()
        state.medicines
            .filter { state.selectedTodayPersonId == null || it.personId == state.selectedTodayPersonId }
            .forEach { med ->
                val times = if (med.isEnabled) ScheduleEngine.dosesForDay(med, dayStart)
                else logsByKey.keys.filter { it.first == med.id }.map { it.second }
                val person = peopleMap[med.personId]
                times.forEach { scheduledMillis ->
                    val log = logsByKey[med.id to scheduledMillis]
                    val snooze = snoozesByKey[med.id to scheduledMillis]
                    val status = when {
                        log?.status == DoseStatus.TAKEN -> TimelineStatus.TAKEN
                        log?.status == DoseStatus.SKIPPED -> TimelineStatus.SKIPPED
                        log?.status == DoseStatus.MISSED -> TimelineStatus.MISSED
                        snooze != null || log?.status == DoseStatus.SNOOZED -> TimelineStatus.SNOOZED
                        scheduledMillis <= now -> TimelineStatus.DUE
                        else -> TimelineStatus.UPCOMING
                    }
                    items.add(
                        TimelineDoseItem(
                            medicine = med,
                            person = person,
                            scheduledAtMillis = scheduledMillis,
                            status = status,
                            log = log,
                            snoozeTriggerMillis = snooze?.triggerAtMillis,
                        )
                    )
                }
            }

        items.sortWith(compareBy<TimelineDoseItem> { it.scheduledAtMillis }.thenBy { it.medicine.name })
        val taken = items.count { it.status == TimelineStatus.TAKEN }
        val skipped = items.count { it.status == TimelineStatus.SKIPPED }
        val total = items.size
        val fraction = if (total == 0) 0f else taken.toFloat() / total.toFloat()
        return TodaySummary(dayStart, items, taken, skipped, total, fraction)
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    private fun showMessage(msg: String) { _snackbarMessage.value = msg }

    fun shiftSelectedDay(days: Int) {
        _selectedDateMillis.value = JalaliCalendar.addDays(_selectedDateMillis.value, days)
    }

    fun setSelectedDate(epochMillis: Long) {
        _selectedDateMillis.value = JalaliCalendar.startOfDayMillis(epochMillis)
    }

    fun setTodayPersonFilter(personId: Long?) { _selectedTodayPersonId.value = personId }
    fun setMedicinePersonFilter(personId: Long?) { _selectedMedPersonFilter.value = personId }
    fun setHistoryPersonFilter(personId: Long?) { _historyPersonFilter.value = personId }
    fun setHistoryMedicineFilter(medicineId: Long?) { _historyMedicineFilter.value = medicineId }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepo.setDefaultSnoozeMinutes(minutes) }
    }

    fun setLowStockNotifications(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setLowStockNotifications(enabled) }
    }

    // --- Dose actions ---
    fun markDoseTaken(item: TimelineDoseItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repo.recordDoseAction(item.medicine.id, item.scheduledAtMillis, DoseStatus.TAKEN)
            NotificationHelper.clearDoseNotifications(app, repo, item.medicine.id, item.scheduledAtMillis)
            if (updated != null && updated.isLowStock && uiState.value.preferences.lowStockNotifications) {
                NotificationHelper.showLowStockNotification(app, updated)
            }
            showMessage("«${item.medicine.name}» به عنوان مصرف‌شده ثبت شد.")
        }
    }

    fun markDoseSkipped(item: TimelineDoseItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.recordDoseAction(item.medicine.id, item.scheduledAtMillis, DoseStatus.SKIPPED)
            NotificationHelper.clearDoseNotifications(app, repo, item.medicine.id, item.scheduledAtMillis)
            showMessage("نوبت «${item.medicine.name}» رد شد.")
        }
    }

    fun snoozeDose(item: TimelineDoseItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val triggerAt = System.currentTimeMillis() + item.medicine.snoozeMinutes.coerceAtLeast(1) * 60_000L
            val existing = repo.getSnooze(item.medicine.id, item.scheduledAtMillis)
            repo.saveSnooze(
                SnoozeEntryEntity(
                    id = existing?.id ?: 0L,
                    medicineId = item.medicine.id,
                    originalScheduledAtMillis = item.scheduledAtMillis,
                    triggerAtMillis = triggerAt,
                    repeatCount = (existing?.repeatCount ?: 0) + 1,
                )
            )
            repo.recordDoseAction(item.medicine.id, item.scheduledAtMillis, DoseStatus.SNOOZED)
            NotificationHelper.clearDoseNotifications(app, repo, item.medicine.id, item.scheduledAtMillis)
            AlarmScheduler.scheduleSnooze(app, item.medicine.id, triggerAt, item.scheduledAtMillis)
            showMessage("یادآوری دوباره برای ${item.medicine.snoozeMinutes} دقیقه دیگر تنظیم شد.")
        }
    }

    fun deleteDoseLog(log: DoseLogEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteDoseLog(log)
            showMessage("سابقه حذف شد.")
        }
    }

    // --- People CRUD ---
    fun savePerson(person: PersonEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.savePerson(person)
            showMessage("اطلاعات «${person.name}» ذخیره شد.")
        }
    }

    fun deletePerson(person: PersonEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            // Cancel alarms for all medicines belonging to this person
            repo.getAllMedicines().filter { it.personId == person.id }.forEach { med ->
                AlarmScheduler.cancelMedicineAlarm(app, med.id)
                NotificationHelper.deleteMedicineChannels(app, med.id)
            }
            repo.deletePerson(person)
            if (_selectedTodayPersonId.value == person.id) _selectedTodayPersonId.value = null
            if (_selectedMedPersonFilter.value == person.id) _selectedMedPersonFilter.value = null
            if (_historyPersonFilter.value == person.id) _historyPersonFilter.value = null
            showMessage("«${person.name}» حذف شد.")
        }
    }

    // --- Prescriptions CRUD ---
    fun savePrescription(prescription: PrescriptionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.savePrescription(prescription)
            showMessage("نسخه «${prescription.title}» ذخیره شد.")
        }
    }

    fun deletePrescription(prescription: PrescriptionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deletePrescription(prescription)
            showMessage("نسخه حذف شد. داروهای آن بدون نسخه باقی ماندند.")
        }
    }

    // --- Medicines CRUD ---
    fun saveMedicine(medicine: MedicineEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedId = repo.saveMedicine(medicine)
            val persisted = repo.getMedicineById(savedId) ?: return@launch
            NotificationHelper.ensureMedicineChannel(app, persisted)
            AlarmScheduler.scheduleNextForMedicine(app, persisted)
            showMessage("داروی «${persisted.name}» ذخیره و زمان‌بندی شد.")
            viewModelScope.launch(Dispatchers.Main) { onSaved() }
        }
    }

    fun toggleMedicineEnabled(medicine: MedicineEntity, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = medicine.copy(isEnabled = enabled)
            repo.saveMedicine(updated)
            if (enabled) {
                AlarmScheduler.scheduleNextForMedicine(app, updated)
                showMessage("یادآوری «${medicine.name}» فعال شد.")
            } else {
                AlarmScheduler.cancelMedicineAlarm(app, medicine.id)
                showMessage("یادآوری «${medicine.name}» موقتاً متوقف شد.")
            }
        }
    }

    fun adjustStock(medicine: MedicineEntity, delta: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val newQty = (medicine.stockQuantity + delta).coerceAtLeast(0.0)
            repo.saveMedicine(medicine.copy(stockQuantity = newQty, trackStock = true))
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancelMedicineAlarm(app, medicine.id)
            NotificationHelper.deleteMedicineChannels(app, medicine.id)
            repo.deleteMedicine(medicine)
            if (_historyMedicineFilter.value == medicine.id) _historyMedicineFilter.value = null
            showMessage("داروی «${medicine.name}» حذف شد.")
        }
    }

    // --- Backup & Restore ---
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = BackupManager.exportToUri(app, repo, uri)
            _isBusy.value = false
            result.onSuccess { s ->
                showMessage("پشتیبان‌گیری انجام شد: ${formatSummary(s)}")
            }.onFailure {
                showMessage("خطا در پشتیبان‌گیری: ${it.localizedMessage ?: "نامشخص"}")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val previous = repo.getAllMedicines()
            val result = BackupManager.importFromUri(app, repo, uri)
            if (result.isSuccess) {
                AlarmForegroundService.stop(app)
                previous.forEach {
                    AlarmScheduler.cancelMedicineAlarm(app, it.id)
                    NotificationHelper.deleteMedicineChannels(app, it.id)
                }
                AlarmScheduler.rescheduleAll(app, repo)
                val s = result.getOrNull()!!
                showMessage("بازیابی با موفقیت انجام شد: ${formatSummary(s)}")
            } else {
                showMessage("خطا در بازیابی فایل پشتیبان.")
            }
            _isBusy.value = false
        }
    }

    private fun formatSummary(s: BackupSummary): String =
        "${s.peopleCount} فرد، ${s.medicinesCount} دارو، ${s.mediaFilesCount} فایل رسانه"

    private data class BaseData(
        val people: List<PersonEntity>,
        val prescriptions: List<PrescriptionEntity>,
        val medicines: List<MedicineEntity>,
        val logs: List<DoseLogEntity>,
        val snoozes: List<SnoozeEntryEntity>,
    )

    private data class FilterData(
        val selectedDate: Long,
        val todayPersonId: Long?,
        val medPersonId: Long?,
        val histPersonId: Long?,
        val histMedId: Long?,
    )
}
