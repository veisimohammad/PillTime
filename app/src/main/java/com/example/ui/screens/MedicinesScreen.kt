package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.db.PrescriptionEntity
import com.example.data.model.AlertMode
import com.example.data.model.ScheduleType
import com.example.scheduling.ScheduleEngine
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LowStockBadge
import com.example.ui.components.MedicineThumbnail
import com.example.ui.components.PersonChipBadge

@Composable
fun MedicinesScreen(
    medicines: List<MedicineEntity>,
    people: List<PersonEntity>,
    prescriptions: List<PrescriptionEntity>,
    selectedPersonFilter: Long?,
    onSelectPersonFilter: (Long?) -> Unit,
    onEditMedicine: (MedicineEntity) -> Unit,
    onDeleteMedicine: (MedicineEntity) -> Unit,
    onToggleEnabled: (MedicineEntity, Boolean) -> Unit,
    onAdjustStock: (MedicineEntity, Double) -> Unit,
    onAddMedicine: () -> Unit,
    onManagePeople: () -> Unit,
    onManagePrescriptions: () -> Unit,
    contentPadding: PaddingValues,
) {
    var pendingDelete by remember { mutableStateOf<MedicineEntity?>(null) }

    val peopleMap = remember(people) { people.associateBy { it.id } }
    val prescriptionsMap = remember(prescriptions) { prescriptions.associateBy { it.id } }
    val filtered = remember(medicines, selectedPersonFilter) {
        if (selectedPersonFilter == null) medicines
        else medicines.filter { it.personId == selectedPersonFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Quick navigation buttons for People and Prescriptions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onManagePeople,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("manage_people_button"),
                ) {
                    Icon(Icons.Rounded.People, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("افراد (${PersianFormat.digits(people.size)})", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = onManagePrescriptions,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("manage_prescriptions_button"),
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("نسخه‌ها (${PersianFormat.digits(prescriptions.size)})", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Person filter chips
        if (people.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedPersonFilter == null,
                        onClick = { onSelectPersonFilter(null) },
                        label = { Text("همه", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.height(48.dp),
                    )
                    people.forEach { person ->
                        FilterChip(
                            selected = selectedPersonFilter == person.id,
                            onClick = { onSelectPersonFilter(person.id) },
                            label = { Text(person.name, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Medication,
                    title = "هنوز دارویی ثبت نشده است",
                    subtitle = "داروهای خود و اعضای خانواده را با برنامه زمان‌بندی، عکس و آلارم دلخواه اضافه کنید.",
                    actionLabel = "افزودن دارو",
                    onAction = onAddMedicine,
                )
            }
        } else {
            items(filtered, key = { it.id }) { med ->
                MedicineManagementCard(
                    medicine = med,
                    person = peopleMap[med.personId],
                    prescription = med.prescriptionId?.let { prescriptionsMap[it] },
                    onEdit = { onEditMedicine(med) },
                    onDelete = { pendingDelete = med },
                    onToggle = { onToggleEnabled(med, it) },
                    onAdjustStock = { delta -> onAdjustStock(med, delta) },
                )
            }
        }
    }

    pendingDelete?.let { med ->
        ConfirmDeleteDialog(
            title = "حذف دارو",
            message = "آیا از حذف «${med.name}» و یادآورهای آن مطمئن هستید؟ سوابق مصرف باقی می‌ماند.",
            onConfirm = {
                onDeleteMedicine(med)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun MedicineManagementCard(
    medicine: MedicineEntity,
    person: PersonEntity?,
    prescription: PrescriptionEntity?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onAdjustStock: (Double) -> Unit,
) {
    val accent = Color(medicine.colorHex)
    val scheduleSummary = remember(medicine) { formatScheduleSummary(medicine) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle top color band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(accent.copy(alpha = if (medicine.isEnabled) 1f else 0.35f)),
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MedicineThumbnail(
                        photoPath = medicine.photoPath,
                        colorHex = medicine.colorHex,
                        form = medicine.form,
                        size = 56.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = medicine.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${medicine.doseLabel} • ${medicine.form.persianTitle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = medicine.isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier.testTag("toggle_med_${medicine.id}"),
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Badges row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (person != null) {
                        PersonChipBadge(name = person.name, colorHex = person.colorHex)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = prescription?.title ?: "بدون نسخه",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (medicine.alertMode == AlertMode.FULL_SCREEN_ALARM)
                                    Icons.Rounded.Alarm else Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = medicine.alertMode.persianTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = scheduleSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "شروع: ${JalaliCalendar.formatShort(medicine.startDateMillis)}" +
                        if (medicine.durationDays == null) " • مصرف مداوم"
                        else " • مدت: ${PersianFormat.digits(medicine.durationDays)} روز",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Stock section
                if (medicine.trackStock) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (medicine.isLowStock) {
                                LowStockBadge(medicine.stockQuantity, medicine.stockUnit)
                            } else {
                                Text(
                                    text = "موجودی: ${PersianFormat.quantity(medicine.stockQuantity)} ${medicine.stockUnit}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onAdjustStock(-1.0) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "کاهش موجودی")
                                }
                                IconButton(onClick = { onAdjustStock(1.0) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "افزایش موجودی")
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_med_${medicine.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش دارو", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_med_${medicine.id}")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف دارو", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

fun formatScheduleSummary(medicine: MedicineEntity): String {
    val times = ScheduleEngine.parseTimesCsv(medicine.timesCsv)
        .joinToString("، ") { PersianFormat.time(it.hour, it.minute) }
    return when (medicine.scheduleType) {
        ScheduleType.DAILY_TIMES -> "هر روز ساعت $times"
        ScheduleType.INTERVAL_HOURS -> "هر ${PersianFormat.digits(medicine.intervalHours)} ساعت یک‌بار (از ${PersianFormat.time(medicine.intervalStartMinute / 60, medicine.intervalStartMinute % 60)})"
        ScheduleType.SELECTED_WEEKDAYS -> {
            val days = ScheduleEngine.parseIntCsv(medicine.weekdaysCsv, 0, 6)
                .joinToString("، ") { JalaliCalendar.WEEKDAY_SHORT[it] }
            "روزهای $days ساعت $times"
        }
        ScheduleType.MONTHLY -> {
            val mDays = ScheduleEngine.parseIntCsv(medicine.monthlyDaysCsv, 1, 31)
                .joinToString("، ") { PersianFormat.digits(it) }
            "ماهانه روز $mDays ساعت $times"
        }
    }
}
