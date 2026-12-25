package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.db.PersonEntity
import com.example.data.model.TimelineStatus
import com.example.scheduling.ScheduleEngine
import com.example.ui.TimelineDoseItem
import com.example.ui.TodaySummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.LowStockBadge
import com.example.ui.components.MedicineThumbnail
import com.example.ui.components.PersonChipBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DaruIndigo
import com.example.ui.theme.DaruTeal
import com.example.ui.theme.StatusTaken

@Composable
fun TodayScreen(
    summary: TodaySummary,
    people: List<PersonEntity>,
    selectedPersonId: Long?,
    lowStockCount: Int,
    onSelectPerson: (Long?) -> Unit,
    onShiftDay: (Int) -> Unit,
    onPickDate: (Long) -> Unit,
    onTaken: (TimelineDoseItem) -> Unit,
    onSnooze: (TimelineDoseItem) -> Unit,
    onSkip: (TimelineDoseItem) -> Unit,
    onAddMedicine: () -> Unit,
    onOpenMedicines: () -> Unit,
    contentPadding: PaddingValues,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val grouped = remember(summary.items) {
        ScheduleEngine.groupByMinute(summary.items) { it.scheduledAtMillis }
    }
    val isToday = remember(summary.selectedDateMillis) {
        summary.selectedDateMillis == JalaliCalendar.startOfDayMillis(System.currentTimeMillis())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Progress Ring + Jalali Date Navigation Card
        item {
            TodayHeroCard(
                summary = summary,
                isToday = isToday,
                onShiftDay = onShiftDay,
                onOpenCalendar = { showDatePicker = true },
            )
        }

        // Low stock alert banner
        if (lowStockCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFEA580C).copy(alpha = 0.13f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMedicines),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = Color(0xFFEA580C),
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${PersianFormat.digits(lowStockCount)} دارو موجودی کمی دارند",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFC2410C),
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "برای شارژ یا بررسی موجودی لمس کنید",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // People filter chips
        if (people.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedPersonId == null,
                        onClick = { onSelectPerson(null) },
                        label = { Text("همه افراد", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.height(48.dp),
                    )
                    people.forEach { person ->
                        FilterChip(
                            selected = selectedPersonId == person.id,
                            onClick = { onSelectPerson(person.id) },
                            label = { Text(person.name, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }

        // Empty state or Grouped Timeline
        if (summary.items.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Medication,
                    title = if (isToday) "برای امروز دارویی ثبت نشده" else "در این تاریخ دارویی وجود ندارد",
                    subtitle = "با لمس دکمه افزودن دارو، برنامه مصرف و آلارم اختصاصی بسازید.",
                    actionLabel = "افزودن اولین دارو",
                    onAction = onAddMedicine,
                )
            }
        } else {
            grouped.entries.forEach { (_, slotItems) ->
                val timeLabel = PersianFormat.timeFromMillis(slotItems.first().scheduledAtMillis)
                item(key = "header_${slotItems.first().scheduledAtMillis}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ساعت $timeLabel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (slotItems.size > 1) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "${PersianFormat.digits(slotItems.size)} دارو هم‌زمان",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                items(
                    items = slotItems,
                    key = { "${it.medicine.id}_${it.scheduledAtMillis}" },
                ) { item ->
                    TimelineDoseCard(
                        item = item,
                        showPerson = people.size > 1 && selectedPersonId == null,
                        onTaken = { onTaken(item) },
                        onSnooze = { onSnooze(item) },
                        onSkip = { onSkip(item) },
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialMillis = summary.selectedDateMillis,
            onSelect = {
                onPickDate(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun TodayHeroCard(
    summary: TodaySummary,
    isToday: Boolean,
    onShiftDay: (Int) -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = summary.progressFraction,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "daily_ring",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(DaruTeal, DaruIndigo)
                )
            )
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Jalali Date Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { onShiftDay(-1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "روز قبل",
                        tint = Color.White,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onOpenCalendar)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isToday) "امروز • ${JalaliCalendar.formatFull(summary.selectedDateMillis)}"
                        else JalaliCalendar.formatFull(summary.selectedDateMillis),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(onClick = { onShiftDay(1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "روز بعد",
                        tint = Color.White,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "پیشرفت مصرف روزانه",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (summary.totalCount == 0) "برنامه‌ای نیست"
                        else "${PersianFormat.digits(summary.takenCount)} از ${PersianFormat.digits(summary.totalCount)} نوبت مصرف شده",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (summary.skippedCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${PersianFormat.digits(summary.skippedCount)} نوبت رد شده",
                            color = Color(0xFFFFE4DC),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                // Daily Progress Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(92.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = Color.White.copy(alpha = 0.24f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke,
                        )
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = stroke,
                        )
                    }
                    Text(
                        text = PersianFormat.percent((summary.progressFraction * 100).toInt()),
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineDoseCard(
    item: TimelineDoseItem,
    showPerson: Boolean,
    onTaken: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit,
) {
    val accent = Color(item.medicine.colorHex)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left/Right accent color strip matching medicine color
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(if (item.status == TimelineStatus.TAKEN || item.status == TimelineStatus.SKIPPED) 98.dp else 160.dp)
                    .background(accent),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MedicineThumbnail(
                        photoPath = item.medicine.photoPath,
                        colorHex = item.medicine.colorHex,
                        form = item.medicine.form,
                        size = 54.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.medicine.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${item.medicine.doseLabel} • ${item.medicine.form.persianTitle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (item.medicine.notes.isNotBlank()) {
                            Text(
                                text = item.medicine.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = accent,
                                maxLines = 1,
                            )
                        }
                    }
                    StatusBadge(status = item.status)
                }

                if (showPerson && item.person != null || item.medicine.isLowStock) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showPerson && item.person != null) {
                            PersonChipBadge(name = item.person.name, colorHex = item.person.colorHex)
                        }
                        if (item.medicine.isLowStock) {
                            LowStockBadge(item.medicine.stockQuantity, item.medicine.stockUnit)
                        }
                    }
                }

                if (item.status != TimelineStatus.TAKEN && item.status != TimelineStatus.SKIPPED) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onTaken,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusTaken),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(56.dp)
                                .testTag("dose_taken_${item.medicine.id}"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مصرف شد", style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = onSnooze,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(56.dp)
                                .testTag("dose_snooze_${item.medicine.id}"),
                        ) {
                            Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("بعداً", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onSkip,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("dose_skip_${item.medicine.id}"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "رد کردن", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
