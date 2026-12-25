package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.core.JalaliCalendar
import com.example.core.PermissionHelper
import com.example.core.PersianFormat
import com.example.data.AppPreferences
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.StatusTaken

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    isBusy: Boolean,
    onThemeMode: (AppThemeMode) -> Unit,
    onDefaultSnooze: (Int) -> Unit,
    onLowStockNotifications: (Boolean) -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri) -> Unit,
    contentPadding: PaddingValues,
    onAboutClick: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permSnapshot by remember { mutableStateOf(PermissionHelper.snapshot(context)) }
    var expandedBrand by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permSnapshot = PermissionHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permSnapshot = PermissionHelper.snapshot(context)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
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
        // Offline Privacy Badge
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "۱۰۰٪ آفلاین و خصوصی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "بدون اینترنت، بدون سرور، بدون تبلیغات و بدون حساب کاربری. تمام اطلاعات فقط روی گوشی شما ذخیره می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Theme & Preferences
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("ظاهر برنامه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeMode(mode) },
                                label = { Text(mode.persianTitle) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("هشدار کاهش موجودی دارو", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = preferences.lowStockNotifications,
                            onCheckedChange = onLowStockNotifications,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("یادآوری دوباره پیش‌فرض", style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (preferences.defaultSnoozeMinutes > 1) onDefaultSnooze(preferences.defaultSnoozeMinutes - 1) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = null)
                            }
                            Text("${PersianFormat.digits(preferences.defaultSnoozeMinutes)} د", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { if (preferences.defaultSnoozeMinutes < 60) onDefaultSnooze(preferences.defaultSnoozeMinutes + 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }

        // Permissions Checklist
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("مجوزهای حیاتی هشدار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }

                    PermissionRow(
                        title = "نمایش اعلان‌ها",
                        granted = permSnapshot.notificationsGranted,
                        onFix = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permSnapshot.notificationsGranted) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                PermissionHelper.openNotificationSettings(context)
                            }
                        },
                    )
                    PermissionRow(
                        title = "آلارم دقیق (Exact Alarm)",
                        granted = permSnapshot.exactAlarmGranted,
                        onFix = { PermissionHelper.openExactAlarmSettings(context) },
                    )
                    PermissionRow(
                        title = "نمایش تمام‌صفحه روی قفل",
                        granted = permSnapshot.fullScreenIntentGranted,
                        onFix = { PermissionHelper.openFullScreenIntentSettings(context) },
                    )
                    PermissionRow(
                        title = "معافیت از محدودیت باتری",
                        granted = permSnapshot.ignoringBatteryOptimization,
                        onFix = { PermissionHelper.requestIgnoreBatteryOptimizations(context) },
                    )
                }
            }
        }

        // Brand-specific Persian Setup Guide (Xiaomi, Samsung, Huawei)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryAlert, contentDescription = null, tint = Color(0xFFD97706))
                        Spacer(Modifier.width(8.dp))
                        Text("راهنمای عملکرد مطمئن آلارم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "در برخی گوشی‌ها مدیریت باتری ممکن است زنگ هشدار را متوقف کند. راهنمای گوشی خود را ببینید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    BrandGuideItem(
                        brand = "شیائومی (Xiaomi / MIUI / HyperOS)",
                        steps = "۱. وارد تنظیمات برنامه یادآور دارو شوید.\n۲. گزینه «شروع خودکار (Autostart)» را فعال کنید.\n۳. در بخش «صرفه‌جویی باتری»، گزینه «بدون محدودیت (No restrictions)» را انتخاب کنید.\n۴. در «سایر مجوزها»، نمایش روی صفحه قفل و پنجره‌های بازشو در پس‌زمینه را مجاز کنید.\n۵. برنامه را در لیست برنامه‌های اخیر قفل (Lock) کنید.",
                        expanded = expandedBrand == "xiaomi",
                        onToggle = { expandedBrand = if (expandedBrand == "xiaomi") null else "xiaomi" },
                        onOpenSettings = { PermissionHelper.openAppDetails(context) },
                    )

                    BrandGuideItem(
                        brand = "سامسونگ (Samsung / One UI)",
                        steps = "۱. وارد تنظیمات > برنامه‌ها > یادآور دارو شوید.\n۲. بخش «باتری» را باز کرده و «نامحدود (Unrestricted)» را انتخاب کنید.\n۳. وارد تنظیمات > مراقبت از دستگاه > باتری > محدودیت‌های استفاده در پس‌زمینه شوید.\n۴. مطمئن شوید «یادآور دارو» در لیست برنامه‌های در حالت خواب یا خواب عمیق نیست و به «برنامه‌هایی که هرگز به خواب نمی‌روند» اضافه شده است.",
                        expanded = expandedBrand == "samsung",
                        onToggle = { expandedBrand = if (expandedBrand == "samsung") null else "samsung" },
                        onOpenSettings = { PermissionHelper.openAppDetails(context) },
                    )

                    BrandGuideItem(
                        brand = "هوآوی (Huawei / EMUI / HarmonyOS)",
                        steps = "۱. وارد تنظیمات > باتری > راه‌اندازی برنامه‌ها (App launch) شوید.\n۲. گزینه مدیریت خودکار را برای «یادآور دارو» خاموش کنید.\n۳. در پنجره بازشده هر سه گزینه «اجرای خودکار»، «اجرای ثانویه» و «اجرا در پس‌زمینه» را روشن نگه دارید.\n۴. در تنظیمات > برنامه‌ها > دسترسی ویژه > بهینه‌سازی باتری، «مجاز» را انتخاب کنید.",
                        expanded = expandedBrand == "huawei",
                        onToggle = { expandedBrand = if (expandedBrand == "huawei") null else "huawei" },
                        onOpenSettings = { PermissionHelper.openAppDetails(context) },
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAboutClick)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("درباره من", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("اطلاعات سازنده و نسخه برنامه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ExpandMore, contentDescription = "باز کردن")
                }
            }
        }

        // Local Backup & Restore
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("پشتیبان‌گیری و بازیابی محلی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "تمام افراد، نسخه‌ها، داروها، سوابق مصرف، عکس‌ها و فایل‌های صوتی در یک فایل فشرده ZIP ذخیره و بازیابی می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                val stamp = JalaliCalendar.formatShort(System.currentTimeMillis()).replace('/', '-')
                                exportLauncher.launch("DaruYad_Backup_$stamp.zip")
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("export_backup_button"),
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("پشتیبان‌گیری")
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("import_backup_button"),
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("بازیابی")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onFix: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) StatusTaken.copy(alpha = 0.08f)
        else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (granted) StatusTaken else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (granted) "فعال" else "نیاز به تنظیم",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) StatusTaken else MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (!granted) {
                OutlinedButton(
                    onClick = onFix,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("تنظیم")
                }
            }
        }
    }
}

@Composable
private fun BrandGuideItem(
    brand: String,
    steps: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(brand, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(steps, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.height(48.dp)) {
                        Text("باز کردن تنظیمات یادآور دارو")
                    }
                }
            }
        }
    }
}
