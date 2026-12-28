package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.core.PermissionHelper
import com.example.data.db.MedicineEntity
import com.example.ui.MainViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AddEditMedicineScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MedicinesScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.PrescriptionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DaruYadTheme

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TODAY("امروز", Icons.Rounded.Today, Icons.Outlined.Today, "tab_today"),
    MEDICINES("داروها", Icons.Rounded.Medication, Icons.Outlined.Medication, "tab_medicines"),
    HISTORY("سوابق", Icons.Rounded.History, Icons.Outlined.History, "tab_history"),
    SETTINGS("تنظیمات", Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings"),
}

private enum class OverlayScreen {
    NONE, ADD_EDIT_MEDICINE, PEOPLE, PRESCRIPTIONS, ABOUT
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
            val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

            DaruYadTheme(themeMode = state.preferences.themeMode) {
                DaruYadRoot(
                    viewModel = viewModel,
                    state = state,
                    todaySummary = todaySummary,
                    snackbarMessage = snackbarMessage,
                    isBusy = isBusy,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DaruYadRoot(
    viewModel: MainViewModel,
    state: com.example.ui.DaruUiState,
    todaySummary: com.example.ui.TodaySummary,
    snackbarMessage: String?,
    isBusy: Boolean,
) {
    val context = LocalContext.current
    var currentTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
    var editingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Request POST_NOTIFICATIONS politely on Android 13+ on first launch
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.snapshot(context).notificationsGranted
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            viewModel.clearSnackbar()
        }
    }

    val liveMedicines = state.medicines.filterNot { it.isArchived }
    var permissionsMissing by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        val permissions = PermissionHelper.snapshot(context)
        permissionsMissing = !permissions.notificationsGranted || !permissions.exactAlarmGranted
        onPauseOrDispose { }
    }

    Crossfade(targetState = overlay, label = "root_overlay") { activeOverlay ->
        when (activeOverlay) {
            OverlayScreen.ADD_EDIT_MEDICINE -> {
                AddEditMedicineScreen(
                    existing = editingMedicine,
                    people = state.people,
                    prescriptions = state.prescriptions,
                    defaultSnoozeMinutes = state.preferences.defaultSnoozeMinutes,
                    onSave = { med ->
                        viewModel.saveMedicine(med) {
                            overlay = OverlayScreen.NONE
                            editingMedicine = null
                        }
                    },
                    onClose = {
                        overlay = OverlayScreen.NONE
                        editingMedicine = null
                    },
                )
            }

            OverlayScreen.PEOPLE -> {
                val counts = remember(liveMedicines) {
                    liveMedicines.groupingBy { it.personId }.eachCount()
                }
                PeopleScreen(
                    people = state.people,
                    medicineCountsByPerson = counts,
                    onSave = viewModel::savePerson,
                    onDelete = viewModel::deletePerson,
                    onBack = { overlay = OverlayScreen.NONE },
                )
            }

            OverlayScreen.PRESCRIPTIONS -> {
                val counts = remember(liveMedicines) {
                    liveMedicines.mapNotNull { it.prescriptionId }.groupingBy { it }.eachCount()
                }
                PrescriptionsScreen(
                    prescriptions = state.prescriptions,
                    people = state.people,
                    medicineCountsByPrescription = counts,
                    onSave = viewModel::savePrescription,
                    onDelete = viewModel::deletePrescription,
                    onBack = { overlay = OverlayScreen.NONE },
                )
            }

            OverlayScreen.ABOUT -> AboutScreen(onBack = { overlay = OverlayScreen.NONE })

            OverlayScreen.NONE -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                            title = {
                                Text(
                                    text = when (currentTab) {
                                        MainTab.TODAY -> "یادآور دارو"
                                        MainTab.MEDICINES -> "داروها و نسخه‌ها"
                                        MainTab.HISTORY -> "سوابق مصرف"
                                        MainTab.SETTINGS -> "تنظیمات"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                        )
                        if (permissionsMissing) {
                            Text(
                                text = "یادآورها ممکن است کار نکنند. برای تنظیم مجوزها لمس کنید.",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .clickable { currentTab = MainTab.SETTINGS }
                                    .padding(16.dp),
                            )
                        }
                        }
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentTab == MainTab.TODAY || currentTab == MainTab.MEDICINES) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    editingMedicine = null
                                    overlay = OverlayScreen.ADD_EDIT_MEDICINE
                                },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text("افزودن دارو", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .height(58.dp)
                                    .testTag("fab_add_medicine"),
                            )
                        }
                    },
                ) { contentPadding ->
                    when (currentTab) {
                        MainTab.TODAY -> TodayScreen(
                            summary = todaySummary,
                            people = state.people,
                            selectedPersonId = state.selectedTodayPersonId,
                            lowStockCount = liveMedicines.count { it.isLowStock },
                            onSelectPerson = viewModel::setTodayPersonFilter,
                            onShiftDay = viewModel::shiftSelectedDay,
                            onPickDate = viewModel::setSelectedDate,
                            onTaken = viewModel::markDoseTaken,
                            onSnooze = viewModel::snoozeDose,
                            onSkip = viewModel::markDoseSkipped,
                            onAddMedicine = {
                                editingMedicine = null
                                overlay = OverlayScreen.ADD_EDIT_MEDICINE
                            },
                            onOpenMedicines = { currentTab = MainTab.MEDICINES },
                            contentPadding = contentPadding,
                        )

                        MainTab.MEDICINES -> MedicinesScreen(
                            medicines = liveMedicines,
                            people = state.people,
                            prescriptions = state.prescriptions,
                            selectedPersonFilter = state.selectedMedicinePersonFilter,
                            onSelectPersonFilter = viewModel::setMedicinePersonFilter,
                            onEditMedicine = { med ->
                                editingMedicine = med
                                overlay = OverlayScreen.ADD_EDIT_MEDICINE
                            },
                            onDeleteMedicine = viewModel::deleteMedicine,
                            onToggleEnabled = viewModel::toggleMedicineEnabled,
                            onAdjustStock = viewModel::adjustStock,
                            onAddMedicine = {
                                editingMedicine = null
                                overlay = OverlayScreen.ADD_EDIT_MEDICINE
                            },
                            onManagePeople = { overlay = OverlayScreen.PEOPLE },
                            onManagePrescriptions = { overlay = OverlayScreen.PRESCRIPTIONS },
                            contentPadding = contentPadding,
                        )

                        MainTab.HISTORY -> HistoryScreen(
                            logs = state.doseLogs,
                            people = state.people,
                            medicines = state.medicines,
                            personFilter = state.historyPersonFilter,
                            medicineFilter = state.historyMedicineFilter,
                            onPersonFilter = viewModel::setHistoryPersonFilter,
                            onMedicineFilter = viewModel::setHistoryMedicineFilter,
                            onDeleteLog = viewModel::deleteDoseLog,
                            contentPadding = contentPadding,
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            preferences = state.preferences,
                            isBusy = isBusy,
                            onThemeMode = viewModel::setThemeMode,
                            onDefaultSnooze = viewModel::setDefaultSnoozeMinutes,
                            onLowStockNotifications = viewModel::setLowStockNotifications,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup,
                            contentPadding = contentPadding,
                            onAboutClick = { overlay = OverlayScreen.ABOUT },
                        )
                    }
                }
            }
        }
    }
}
