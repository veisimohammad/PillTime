package com.example.alarm

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.DaruYadApp
import com.example.core.PersianFormat
import com.example.data.db.SnoozeEntryEntity
import com.example.data.model.DoseStatus
import com.example.scheduling.ScheduleEngine
import com.example.ui.components.MedicineThumbnail
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DaruCoral
import com.example.ui.theme.DaruIndigo
import com.example.ui.theme.DaruTeal
import com.example.ui.theme.DaruYadTheme
import com.example.ui.theme.StatusTaken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        configureLockScreen()

        setContent {
            val items by AlarmForegroundService.activeItems.collectAsStateWithLifecycle()

            LaunchedEffect(items) {
                if (items.isEmpty()) {
                    finish()
                }
            }

            DaruYadTheme(themeMode = AppThemeMode.DARK) {
                AlarmScreen(
                    items = items,
                    onTakenAll = { handleAction(items, DoseStatus.TAKEN) },
                    onSnoozeAll = { handleAction(items, DoseStatus.SNOOZED) },
                    onSkipAll = { handleAction(items, DoseStatus.SKIPPED) },
                )
            }
        }
    }

    private fun configureLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val kg = getSystemService(KeyguardManager::class.java)
            kg?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun handleAction(items: List<ActiveAlarmItem>, status: DoseStatus) {
        if (items.isEmpty()) {
            AlarmForegroundService.stop(this)
            finish()
            return
        }
        val app = applicationContext as DaruYadApp
        lifecycleScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            items.forEach { item ->
                when (status) {
                    DoseStatus.MISSED -> Unit
                    DoseStatus.TAKEN -> {
                        val updated = app.repository.recordDoseAction(
                            item.medicineId,
                            item.scheduledAtMillis,
                            DoseStatus.TAKEN,
                        )
                        if (updated != null && updated.isLowStock) {
                            NotificationHelper.showLowStockNotification(this@AlarmActivity, updated)
                        }
                    }
                    DoseStatus.SKIPPED -> {
                        app.repository.recordDoseAction(
                            item.medicineId,
                            item.scheduledAtMillis,
                            DoseStatus.SKIPPED,
                        )
                    }
                    DoseStatus.SNOOZED -> {
                        val med = app.repository.getMedicineById(item.medicineId) ?: return@forEach
                        val existing = app.repository.getSnooze(item.medicineId, item.scheduledAtMillis)
                        val nextRepeat = (existing?.repeatCount ?: 0) + 1
                        if (ScheduleEngine.canSnooze(existing?.repeatCount ?: 0, med.maxRepeatCount)) {
                            val triggerAt = now + med.snoozeMinutes.coerceAtLeast(1) * 60_000L
                            app.repository.saveSnooze(
                                SnoozeEntryEntity(
                                    id = existing?.id ?: 0L,
                                    medicineId = med.id,
                                    originalScheduledAtMillis = item.scheduledAtMillis,
                                    triggerAtMillis = triggerAt,
                                    repeatCount = nextRepeat,
                                )
                            )
                            app.repository.recordDoseAction(
                                item.medicineId,
                                item.scheduledAtMillis,
                                DoseStatus.SNOOZED,
                            )
                            AlarmScheduler.scheduleSnooze(this@AlarmActivity, med.id, triggerAt, item.scheduledAtMillis)
                        } else {
                            app.repository.recordDoseAction(
                                item.medicineId,
                                item.scheduledAtMillis,
                                DoseStatus.SKIPPED,
                                notes = "پایان تکرار یادآوری",
                            )
                        }
                    }
                }
            }
            AlarmForegroundService.stop(this@AlarmActivity)
            runOnUiThread { finish() }
        }
    }
}

@Composable
private fun AlarmScreen(
    items: List<ActiveAlarmItem>,
    onTakenAll: () -> Unit,
    onSnoozeAll: () -> Unit,
    onSkipAll: () -> Unit,
) {
    val pulse = rememberInfiniteTransition(label = "alarm_pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "icon_scale",
    )

    val primaryColor = items.firstOrNull()?.colorHex?.let { Color(it) } ?: DaruTeal
    val timeText = items.firstOrNull()?.scheduledAtMillis?.let { PersianFormat.timeFromMillis(it) } ?: ""

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        primaryColor.copy(alpha = 0.40f),
                        Color(0xFF0F141A),
                        DaruIndigo.copy(alpha = 0.28f),
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.22f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "هشدار مصرف دارو",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                )
                Text(
                    text = if (items.size > 1) {
                        "زمان مصرف ${PersianFormat.digits(items.size)} دارو"
                    } else {
                        "زمان مصرف دارو"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }

            // Medicine Cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                items.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF1A212B).copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MedicineThumbnail(
                                photoPath = item.photoPath,
                                colorHex = item.colorHex,
                                size = 60.dp,
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.medicineName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${item.doseLabel} • ${item.formTitle}" +
                                        if (item.personName.isNotBlank()) " • ${item.personName}" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                                if (item.notes.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = item.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DaruCoral,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Large elderly-friendly action buttons (>= 56dp height)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onTakenAll,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("alarm_taken_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusTaken),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("مصرف شد", style = MaterialTheme.typography.titleLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledTonalButton(
                        onClick = onSnoozeAll,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("alarm_snooze_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DaruIndigo,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.Snooze, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        val snoozeMins = items.firstOrNull()?.snoozeMinutes ?: 10
                        Text(
                            "بعداً (${PersianFormat.digits(snoozeMins)} د)",
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                        )
                    }

                    OutlinedButton(
                        onClick = onSkipAll,
                        modifier = Modifier
                            .weight(0.75f)
                            .height(58.dp)
                            .testTag("alarm_skip_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5)),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("رد کردن", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
