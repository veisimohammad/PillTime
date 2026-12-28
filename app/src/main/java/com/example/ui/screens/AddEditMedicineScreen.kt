package com.example.ui.screens

import android.app.Activity
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alarm.NotificationHelper
import com.example.alarm.SoundPreviewPlayer
import com.example.core.JalaliCalendar
import com.example.core.MediaStorage
import com.example.core.PersianFormat
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.db.PrescriptionEntity
import com.example.data.model.AlertMode
import com.example.data.model.MedicineForm
import com.example.data.model.ScheduleType
import com.example.data.model.SoundType
import com.example.scheduling.ScheduleEngine
import com.example.scheduling.TimeOfDay
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.MedicineThumbnail
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.theme.MedicineColorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditMedicineScreen(
    existing: MedicineEntity?,
    people: List<PersonEntity>,
    prescriptions: List<PrescriptionEntity>,
    defaultSnoozeMinutes: Int,
    onSave: (MedicineEntity) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0..3
    val stepTitles = listOf("اطلاعات دارو", "زمان‌بندی", "هشدار و صدا", "موجودی و ذخیره")

    // Step 1 state
    var personId by remember {
        mutableLongStateOf(existing?.personId ?: people.firstOrNull()?.id ?: 0L)
    }
    var prescriptionId by remember { mutableStateOf(existing?.prescriptionId) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var form by remember { mutableStateOf(existing?.form ?: MedicineForm.PILL) }
    var doseLabel by remember { mutableStateOf(existing?.doseLabel ?: "۱ عدد") }
    var dosePerIntake by remember { mutableStateOf((existing?.dosePerIntake ?: 1.0).toString()) }
    var photoPath by remember { mutableStateOf(existing?.photoPath) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: MedicineColorOptions.first()) }
    var showNameError by remember { mutableStateOf(false) }

    // Step 2 state
    var startDateMillis by remember {
        mutableLongStateOf(existing?.startDateMillis ?: JalaliCalendar.startOfDayMillis(System.currentTimeMillis()))
    }
    var isOngoing by remember { mutableStateOf(existing?.durationDays == null) }
    var durationDaysText by remember { mutableStateOf((existing?.durationDays ?: 7).toString()) }
    var scheduleType by remember { mutableStateOf(existing?.scheduleType ?: ScheduleType.DAILY_TIMES) }
    var intervalHours by remember { mutableIntStateOf(existing?.intervalHours ?: 8) }
    var intervalStartMinute by remember { mutableIntStateOf(existing?.intervalStartMinute ?: 8 * 60) }
    var timesList by remember {
        mutableStateOf(
            ScheduleEngine.parseTimesCsv(existing?.timesCsv ?: "08:00,20:00")
                .ifEmpty { listOf(TimeOfDay(8, 0)) }
        )
    }
    var selectedWeekdays by remember {
        mutableStateOf(ScheduleEngine.parseIntCsv(existing?.weekdaysCsv ?: "0,1,2,3,4,5,6", 0, 6))
    }
    var selectedMonthDays by remember {
        mutableStateOf(ScheduleEngine.parseIntCsv(existing?.monthlyDaysCsv ?: "1", 1, 31))
    }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showIntervalStartPicker by remember { mutableStateOf(false) }

    // Step 3 state
    var isEnabled by remember { mutableStateOf(existing?.isEnabled ?: true) }
    var alertMode by remember { mutableStateOf(existing?.alertMode ?: AlertMode.FULL_SCREEN_ALARM) }
    var soundType by remember { mutableStateOf(existing?.soundType ?: SoundType.DEFAULT_ALARM) }
    var soundUri by remember { mutableStateOf(existing?.soundUri) }
    var soundTitle by remember { mutableStateOf(existing?.soundTitle ?: "زنگ هشدار پیش‌فرض") }
    var customNotificationText by remember { mutableStateOf(existing?.customNotificationText ?: "") }
    var vibrate by remember { mutableStateOf(existing?.vibrate ?: true) }
    var volumePercent by remember { mutableDoubleStateOf((existing?.volumePercent ?: 90).toDouble()) }
    var gradualVolume by remember { mutableStateOf(existing?.gradualVolume ?: true) }
    var snoozeMinutes by remember { mutableIntStateOf(existing?.snoozeMinutes ?: defaultSnoozeMinutes) }
    var maxRepeatCount by remember { mutableIntStateOf(existing?.maxRepeatCount ?: 3) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    // Step 4 state
    var trackStock by remember { mutableStateOf(existing?.trackStock ?: false) }
    var stockQtyText by remember { mutableStateOf((existing?.stockQuantity ?: 20.0).toString()) }
    var stockUnit by remember { mutableStateOf(existing?.stockUnit ?: form.defaultUnit) }
    var lowThresholdText by remember { mutableStateOf((existing?.lowStockThreshold ?: 5.0).toString()) }

    DisposableEffect(Unit) {
        onDispose { SoundPreviewPlayer.stop() }
    }

    BackHandler {
        if (step > 0) step-- else onClose()
    }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val savedPath = MediaStorage.copyPhoto(context, uri)
                if (savedPath != null) {
                    withContext(Dispatchers.Main) { photoPath = savedPath }
                }
            }
        }
    }

    // Custom audio file picker via SAF OpenDocument (zero storage permission)
    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val copied = MediaStorage.copySound(context, uri)
                if (copied != null) {
                    withContext(Dispatchers.Main) {
                        soundType = SoundType.CUSTOM_FILE
                        soundUri = copied.first
                        soundTitle = copied.second
                    }
                }
            }
        }
    }

    // System ringtone picker
    val ringtonePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (picked != null) {
                soundType = SoundType.SYSTEM_RINGTONE
                soundUri = picked.toString()
                val title = runCatching {
                    RingtoneManager.getRingtone(context, picked)?.getTitle(context)
                }.getOrNull() ?: "زنگ سیستم"
                soundTitle = title
            }
        }
    }

    fun buildEntity(): MedicineEntity {
        val durDays = if (isOngoing) null else durationDaysText.toIntOrNull()?.coerceAtLeast(1)
        return MedicineEntity(
            id = existing?.id ?: 0L,
            personId = personId.takeIf { it > 0L } ?: (people.firstOrNull()?.id ?: 0L),
            prescriptionId = prescriptionId,
            name = name.trim(),
            form = form,
            doseLabel = doseLabel.trim().ifBlank { "۱ ${form.defaultUnit}" },
            dosePerIntake = PersianFormat.parseDecimal(dosePerIntake)?.coerceAtLeast(0.1) ?: 1.0,
            photoPath = photoPath,
            notes = notes.trim(),
            colorHex = colorHex,
            startDateMillis = startDateMillis,
            durationDays = durDays,
            scheduleType = scheduleType,
            intervalHours = intervalHours.coerceAtLeast(1),
            intervalStartMinute = intervalStartMinute.coerceIn(0, 23 * 60 + 59),
            timesCsv = ScheduleEngine.formatTimesCsv(timesList.ifEmpty { listOf(TimeOfDay(8, 0)) }),
            weekdaysCsv = ScheduleEngine.formatIntCsv(selectedWeekdays.ifEmpty { setOf(0) }),
            monthlyDaysCsv = ScheduleEngine.formatIntCsv(selectedMonthDays.ifEmpty { setOf(1) }),
            isEnabled = isEnabled,
            alertMode = alertMode,
            soundType = soundType,
            soundUri = soundUri,
            soundTitle = soundTitle,
            customNotificationText = customNotificationText.trim(),
            vibrate = vibrate,
            volumePercent = volumePercent.toInt().coerceIn(10, 100),
            gradualVolume = gradualVolume,
            snoozeMinutes = snoozeMinutes.coerceIn(1, 60),
            maxRepeatCount = maxRepeatCount.coerceIn(0, 10),
            channelVersion = existing?.channelVersion ?: 1,
            trackStock = trackStock,
            stockQuantity = PersianFormat.parseDecimal(stockQtyText)?.coerceAtLeast(0.0) ?: 0.0,
            stockUnit = stockUnit.trim().ifBlank { form.defaultUnit },
            lowStockThreshold = PersianFormat.parseDecimal(lowThresholdText)?.coerceAtLeast(0.0) ?: 5.0,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (existing == null) "افزودن داروی جدید" else "ویرایش دارو",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "مرحله ${PersianFormat.digits(step + 1)} از ۴: ${stepTitles[step]}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (step > 0) step-- else onClose() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "بازگشت")
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(56.dp),
                        ) {
                            Text("مرحله قبل", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Button(
                        onClick = {
                            if (step == 0 && name.isBlank()) {
                                showNameError = true
                                return@Button
                            }
                            if (step < 3) {
                                step++
                            } else {
                                SoundPreviewPlayer.stop()
                                onSave(buildEntity())
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(56.dp)
                            .testTag(if (step < 3) "wizard_next_button" else "wizard_save_button"),
                    ) {
                        Icon(
                            imageVector = if (step < 3) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Check,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (step < 3) "مرحله بعد" else "ذخیره دارو",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )

            AnimatedContent(
                targetState = step,
                label = "wizard_step",
                modifier = Modifier.weight(1f),
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (currentStep) {
                        0 -> {
                            // Photo + Color row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                MedicineThumbnail(
                                    photoPath = photoPath,
                                    colorHex = colorHex,
                                    form = form,
                                    size = 76.dp,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (photoPath == null) "افزودن عکس دارو" else "تغییر عکس")
                                    }
                                    if (photoPath != null) {
                                        TextButton(onClick = { photoPath = null }) {
                                            Text("حذف عکس", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    if (it.isNotBlank()) showNameError = false
                                },
                                label = { Text("نام دارو *") },
                                isError = showNameError,
                                supportingText = if (showNameError) {
                                    { Text("لطفاً نام دارو را وارد کنید") }
                                } else null,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_name_input"),
                            )

                            // Person selection
                            Text("برای چه کسی؟", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                people.forEach { p ->
                                    FilterChip(
                                        selected = personId == p.id,
                                        onClick = {
                                            personId = p.id
                                            if (prescriptionId != null &&
                                                prescriptions.none { it.id == prescriptionId && it.personId == p.id }
                                            ) {
                                                prescriptionId = null
                                            }
                                        },
                                        label = { Text(p.name, style = MaterialTheme.typography.labelLarge) },
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }

                            // Prescription selection
                            val personPrescriptions = prescriptions.filter { it.personId == personId }
                            Text("نسخه پزشک (اختیاری)", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = prescriptionId == null,
                                    onClick = { prescriptionId = null },
                                    label = { Text("بدون نسخه") },
                                    modifier = Modifier.height(48.dp),
                                )
                                personPrescriptions.forEach { pr ->
                                    FilterChip(
                                        selected = prescriptionId == pr.id,
                                        onClick = { prescriptionId = pr.id },
                                        label = { Text(pr.title) },
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }

                            // Form selection
                            Text("شکل دارو", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MedicineForm.entries.forEach { item ->
                                    FilterChip(
                                        selected = form == item,
                                        onClick = {
                                            form = item
                                            stockUnit = item.defaultUnit
                                        },
                                        label = { Text(item.persianTitle) },
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = doseLabel,
                                    onValueChange = { doseLabel = it },
                                    label = { Text("مقدار مصرف (متن)") },
                                    placeholder = { Text("مثلاً ۱ قرص") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f),
                                )
                                OutlinedTextField(
                                    value = dosePerIntake,
                                    onValueChange = { dosePerIntake = it },
                                    label = { Text("تعداد کسر موجودی") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("توضیحات (قبل/بعد غذا، محل تزریق...)") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Color picker
                            Text("رنگ کارت دارو", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MedicineColorOptions.forEach { hex ->
                                    val selected = colorHex == hex
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .then(
                                                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { colorHex = hex },
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "انتخاب شده", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Start date (Jalali)
                            Text("تاریخ شروع مصرف", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = { showStartDatePicker = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(JalaliCalendar.formatFull(startDateMillis), style = MaterialTheme.typography.titleSmall)
                            }

                            // Duration
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("مصرف مداوم (بدون تاریخ پایان)", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = isOngoing, onCheckedChange = { isOngoing = it })
                            }
                            if (!isOngoing) {
                                OutlinedTextField(
                                    value = durationDaysText,
                                    onValueChange = { durationDaysText = it.filter(Char::isDigit) },
                                    label = { Text("مدت دوره (تعداد روز)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            // Schedule Type
                            Text("الگوی یادآوری", style = MaterialTheme.typography.titleMedium)
                            ScheduleType.entries.forEach { st ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (scheduleType == st) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { scheduleType = st },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st.persianTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(st.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (scheduleType == st) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }

                            // Schedule details
                            when (scheduleType) {
                                ScheduleType.INTERVAL_HOURS -> {
                                    Text("فاصله زمانی (ساعت)", style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        IconButton(onClick = { if (intervalHours > 1) intervalHours-- }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "کاهش ساعت")
                                        }
                                        Text(
                                            text = "هر ${PersianFormat.digits(intervalHours)} ساعت",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        IconButton(onClick = { if (intervalHours < 72) intervalHours++ }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "افزایش ساعت")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showIntervalStartPicker = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp),
                                    ) {
                                        Text(
                                            "ساعت اولین نوبت: ${PersianFormat.time(intervalStartMinute / 60, intervalStartMinute % 60)}",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                }
                                else -> {
                                    if (scheduleType == ScheduleType.SELECTED_WEEKDAYS) {
                                        Text("روزهای هفته", style = MaterialTheme.typography.titleMedium)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            JalaliCalendar.WEEKDAY_NAMES.forEachIndexed { idx, dayName ->
                                                val sel = idx in selectedWeekdays
                                                FilterChip(
                                                    selected = sel,
                                                    onClick = {
                                                        selectedWeekdays = if (sel) {
                                                            (selectedWeekdays - idx).ifEmpty { setOf(idx) }
                                                        } else {
                                                            selectedWeekdays + idx
                                                        }
                                                    },
                                                    label = { Text(dayName) },
                                                    modifier = Modifier.height(48.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (scheduleType == ScheduleType.MONTHLY) {
                                        Text("روزهای ماه شمسی", style = MaterialTheme.typography.titleMedium)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            (1..31).forEach { day ->
                                                val sel = day in selectedMonthDays
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (sel) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clickable {
                                                            selectedMonthDays = if (sel) {
                                                                (selectedMonthDays - day).ifEmpty { setOf(day) }
                                                            } else {
                                                                selectedMonthDays + day
                                                            }
                                                        },
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = PersianFormat.digits(day),
                                                            color = if (sel) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text("ساعت‌های مصرف", style = MaterialTheme.typography.titleMedium)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        timesList.sorted().forEach { tod ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(start = 14.dp, end = 4.dp),
                                                ) {
                                                    Text(
                                                        text = PersianFormat.time(tod.hour, tod.minute),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    )
                                                    if (timesList.size > 1) {
                                                        IconButton(onClick = { timesList = timesList - tod }) {
                                                            Icon(Icons.Rounded.Close, contentDescription = "حذف ساعت", modifier = Modifier.size(18.dp))
                                                        }
                                                    } else {
                                                        Spacer(Modifier.width(10.dp))
                                                    }
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { showTimePicker = true },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("افزودن ساعت")
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("فعال بودن یادآوری", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                            }

                            Text("نوع هشدار", style = MaterialTheme.typography.titleMedium)
                            AlertMode.entries.forEach { mode ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (alertMode == mode) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { alertMode = mode },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mode.persianTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (alertMode == mode) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }

                            // Sound picker + preview
                            Text("صدای هشدار: $soundTitle", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = android.content.Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "انتخاب زنگ هشدار دارو")
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                        }
                                        runCatching { ringtonePicker.launch(intent) }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp),
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("زنگ گوشی")
                                }
                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp),
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("فایل صوتی")
                                }
                            }

                            Button(
                                onClick = {
                                    if (isPreviewPlaying) {
                                        SoundPreviewPlayer.stop()
                                        isPreviewPlaying = false
                                    } else {
                                        val previewMed = buildEntity()
                                        val resolved = NotificationHelper.resolveSoundUri(previewMed)
                                        isPreviewPlaying = true
                                        SoundPreviewPlayer.play(
                                            context = context,
                                            uri = resolved,
                                            volumePercent = volumePercent.toInt(),
                                            gradualVolume = gradualVolume,
                                            onCompleted = { isPreviewPlaying = false },
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (isPreviewPlaying) "توقف پخش نمونه" else "پخش نمونه صدا")
                            }

                            // Volume & gradual volume & vibration
                            Text("بلندی صدا: ${PersianFormat.percent(volumePercent.toInt())}", style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = volumePercent.toFloat(),
                                onValueChange = { volumePercent = it.toDouble() },
                                valueRange = 10f..100f,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("افزایش تدریجی صدا (ملایم)", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = gradualVolume, onCheckedChange = { gradualVolume = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("لرزش (ویبره)", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                            }

                            OutlinedTextField(
                                value = customNotificationText,
                                onValueChange = { customNotificationText = it },
                                label = { Text("متن دلخواه اعلان (اختیاری)") },
                                placeholder = { Text("مثلاً: با یک لیوان آب میل شود") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Snooze & repeat
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("فاصله یادآوری دوباره", style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { if (snoozeMinutes > 1) snoozeMinutes -= 1 }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null)
                                    }
                                    Text("${PersianFormat.digits(snoozeMinutes)} دقیقه", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { if (snoozeMinutes < 60) snoozeMinutes += 1 }) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("حداکثر تعداد تکرار", style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { if (maxRepeatCount > 0) maxRepeatCount -= 1 }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null)
                                    }
                                    Text(
                                        if (maxRepeatCount == 0) "نامحدود" else "${PersianFormat.digits(maxRepeatCount)} بار",
                                        fontWeight = FontWeight.Bold,
                                    )
                                    IconButton(onClick = { if (maxRepeatCount < 10) maxRepeatCount += 1 }) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                    }
                                }
                            }
                        }

                        3 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("پیگیری موجودی دارو", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = trackStock, onCheckedChange = { trackStock = it })
                            }

                            if (trackStock) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = stockQtyText,
                                        onValueChange = { stockQtyText = it },
                                        label = { Text("موجودی فعلی") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = stockUnit,
                                        onValueChange = { stockUnit = it },
                                        label = { Text("واحد") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                OutlinedTextField(
                                    value = lowThresholdText,
                                    onValueChange = { lowThresholdText = it },
                                    label = { Text("هشدار وقتی موجودی کمتر یا مساوی این مقدار شد") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            // Summary card
                            val preview = buildEntity()
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("خلاصه تنظیمات دارو", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("• نام: ${preview.name.ifBlank { "وارد نشده" }} (${preview.form.persianTitle})")
                                    Text("• فرد: ${people.firstOrNull { it.id == preview.personId }?.name ?: "-"}")
                                    Text("• دوز مصرفی: ${preview.doseLabel}")
                                    Text("• برنامه: ${formatScheduleSummary(preview)}")
                                    Text("• هشدار: ${preview.alertMode.persianTitle} • صدا: $soundTitle")
                                    if (preview.trackStock) {
                                        Text("• موجودی: ${PersianFormat.quantity(preview.stockQuantity)} ${preview.stockUnit}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStartDatePicker) {
        JalaliDatePickerDialog(
            initialMillis = startDateMillis,
            onSelect = {
                startDateMillis = it
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
        )
    }

    if (showTimePicker) {
        PersianTimePickerDialog(
            onSelect = { tod ->
                timesList = (timesList + tod).distinct().sorted()
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }

    if (showIntervalStartPicker) {
        PersianTimePickerDialog(
            initial = TimeOfDay(intervalStartMinute / 60, intervalStartMinute % 60),
            onSelect = { tod ->
                intervalStartMinute = tod.hour * 60 + tod.minute
                showIntervalStartPicker = false
            },
            onDismiss = { showIntervalStartPicker = false },
        )
    }
}
