package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.PersianFormat
import com.example.data.model.MedicineForm
import com.example.data.model.TimelineStatus
import com.example.ui.theme.StatusLowStock
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBgDark
import com.example.ui.theme.StatusPendingBgLight
import com.example.ui.theme.StatusSkipped
import com.example.ui.theme.StatusSkippedBgDark
import com.example.ui.theme.StatusSkippedBgLight
import com.example.ui.theme.StatusSnoozed
import com.example.ui.theme.StatusSnoozedBgDark
import com.example.ui.theme.StatusSnoozedBgLight
import com.example.ui.theme.StatusTaken
import com.example.ui.theme.StatusTakenBgDark
import com.example.ui.theme.StatusTakenBgLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun medicineFormIcon(form: MedicineForm): ImageVector = when (form) {
    MedicineForm.PILL -> Icons.Rounded.Medication
    MedicineForm.CAPSULE -> Icons.Rounded.Medication
    MedicineForm.SYRUP -> Icons.Rounded.LocalPharmacy
    MedicineForm.INJECTION -> Icons.Rounded.Vaccines
    MedicineForm.DROPS -> Icons.Rounded.WaterDrop
    MedicineForm.SPRAY -> Icons.Rounded.Air
    MedicineForm.OINTMENT -> Icons.Rounded.Healing
    MedicineForm.POWDER -> Icons.Rounded.LocalDrink
    MedicineForm.SUPPOSITORY -> Icons.Rounded.Medication
    MedicineForm.OTHER -> Icons.Rounded.Medication
}

@Composable
fun MedicineThumbnail(
    photoPath: String?,
    colorHex: Long,
    form: MedicineForm = MedicineForm.PILL,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier,
) {
    val accent = Color(colorHex)
    val bitmap = produceState<ImageBitmap?>(initialValue = null, key1 = photoPath) {
        value = if (!photoPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(photoPath)
                    if (!file.exists()) return@runCatching null
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()
            }
        } else null
    }.value

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.16f)),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "تصویر دارو",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = medicineFormIcon(form),
                contentDescription = form.persianTitle,
                tint = accent,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}

@Composable
fun StatusBadge(status: TimelineStatus, modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val (bg, fg, icon) = when (status) {
        TimelineStatus.TAKEN -> Triple(
            if (isDark) StatusTakenBgDark else StatusTakenBgLight,
            if (isDark) Color(0xFF4ADE80) else StatusTaken,
            Icons.Rounded.CheckCircle,
        )
        TimelineStatus.SKIPPED -> Triple(
            if (isDark) StatusSkippedBgDark else StatusSkippedBgLight,
            if (isDark) Color(0xFFF87171) else StatusSkipped,
            Icons.Rounded.Close,
        )
        TimelineStatus.SNOOZED -> Triple(
            if (isDark) StatusSnoozedBgDark else StatusSnoozedBgLight,
            if (isDark) Color(0xFFFBBF24) else StatusSnoozed,
            Icons.Rounded.Snooze,
        )
        TimelineStatus.DUE -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.tertiary,
            Icons.Rounded.NotificationsActive,
        )
        TimelineStatus.MISSED -> Triple(
            if (isDark) StatusSkippedBgDark else StatusSkippedBgLight,
            if (isDark) Color(0xFFF87171) else StatusSkipped,
            Icons.Rounded.Warning,
        )
        TimelineStatus.UPCOMING -> Triple(
            if (isDark) StatusPendingBgDark else StatusPendingBgLight,
            if (isDark) Color(0xFFA5B4FC) else StatusPending,
            Icons.Rounded.Schedule,
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = status.persianTitle,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun LowStockBadge(quantity: Double, unit: String, modifier: Modifier = Modifier) {
    Surface(
        color = StatusLowStock.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "هشدار موجودی کم",
                tint = StatusLowStock,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "موجودی کم: ${PersianFormat.quantity(quantity)} $unit",
                color = StatusLowStock,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(56.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier.height(48.dp),
            ) {
                Text("حذف", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("انصراف", style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
fun PersonChipBadge(
    name: String,
    colorHex: Long,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = Color(colorHex)
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
