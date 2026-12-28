package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.db.DoseLogEntity
import com.example.data.db.MedicineEntity
import com.example.data.db.PersonEntity
import com.example.data.model.DoseStatus
import com.example.data.model.TimelineStatus
import com.example.scheduling.ScheduleEngine
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersonChipBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusSkipped
import com.example.ui.theme.StatusTaken

@Composable
fun HistoryScreen(
    logs: List<DoseLogEntity>,
    people: List<PersonEntity>,
    medicines: List<MedicineEntity>,
    personFilter: Long?,
    medicineFilter: Long?,
    onPersonFilter: (Long?) -> Unit,
    onMedicineFilter: (Long?) -> Unit,
    onDeleteLog: (DoseLogEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    var pendingDelete by remember { mutableStateOf<DoseLogEntity?>(null) }

    val filtered = remember(logs, personFilter, medicineFilter) {
        logs.filter {
            (personFilter == null || it.personId == personFilter) &&
                (medicineFilter == null || it.medicineId == medicineFilter)
        }.sortedByDescending { it.actionAtMillis }
    }

    val adherencePercent = remember(filtered) { ScheduleEngine.calculateAdherencePercent(filtered) }
    val takenCount = remember(filtered) { filtered.count { it.status == DoseStatus.TAKEN } }
    val skippedCount = remember(filtered) { filtered.count { it.status == DoseStatus.SKIPPED } }
    val peopleMap = remember(people) { people.associateBy { it.id } }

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
        // Adherence Summary Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "درصد پایبندی به مصرف",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = PersianFormat.percent(adherencePercent),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "مصرف‌شده: ${PersianFormat.digits(takenCount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusTaken,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "رد‌شده: ${PersianFormat.digits(skippedCount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSkipped,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
                        val ringColor = when {
                            adherencePercent >= 80 -> StatusTaken
                            adherencePercent >= 50 -> Color(0xFFD97706)
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = ringColor.copy(alpha = 0.18f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke,
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * (adherencePercent / 100f),
                                useCenter = false,
                                style = stroke,
                            )
                        }
                        Text(
                            text = PersianFormat.digits(adherencePercent),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Person Filter
        if (people.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = personFilter == null,
                        onClick = { onPersonFilter(null) },
                        label = { Text("همه افراد") },
                        modifier = Modifier.height(48.dp),
                    )
                    people.forEach { p ->
                        FilterChip(
                            selected = personFilter == p.id,
                            onClick = { onPersonFilter(p.id) },
                            label = { Text(p.name) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }

        // Medicine Filter
        if (medicines.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = medicineFilter == null,
                        onClick = { onMedicineFilter(null) },
                        label = { Text("همه داروها") },
                        modifier = Modifier.height(48.dp),
                    )
                    medicines.forEach { m ->
                        FilterChip(
                            selected = medicineFilter == m.id,
                            onClick = { onMedicineFilter(m.id) },
                            label = { Text(m.name) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "هنوز سابقه‌ای ثبت نشده",
                    subtitle = "پس از ثبت مصرف یا رد کردن هر نوبت، تاریخچه کامل و درصد پایبندی اینجا نمایش داده می‌شود.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { log ->
                HistoryLogCard(
                    log = log,
                    personColor = peopleMap[log.personId]?.colorHex ?: log.medicineColorHex,
                    onDelete = { pendingDelete = log },
                )
            }
        }
    }

    pendingDelete?.let { log ->
        ConfirmDeleteDialog(
            title = "حذف سابقه",
            message = "آیا از حذف این رکورد مربوط به «${log.medicineName}» مطمئن هستید؟",
            onConfirm = {
                onDeleteLog(log)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun HistoryLogCard(
    log: DoseLogEntity,
    personColor: Long,
    onDelete: () -> Unit,
) {
    val badgeStatus = when (log.status) {
        DoseStatus.TAKEN -> TimelineStatus.TAKEN
        DoseStatus.SKIPPED -> TimelineStatus.SKIPPED
        DoseStatus.SNOOZED -> TimelineStatus.SNOOZED
        DoseStatus.MISSED -> TimelineStatus.MISSED
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(54.dp)
                    .background(Color(log.medicineColorHex), RoundedCornerShape(4.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(log.medicineName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "زمان ثبت: ${JalaliCalendar.formatDateTime(log.actionAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PersonChipBadge(name = log.personName, colorHex = personColor)
                    StatusBadge(status = badgeStatus)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "حذف سابقه", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
