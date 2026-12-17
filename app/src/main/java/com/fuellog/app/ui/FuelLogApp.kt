package com.fuellog.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.ui.components.VehicleSwitcherSheet
import com.fuellog.app.ui.i18n.LocalStrings
import com.fuellog.app.ui.i18n.stringsFor
import com.fuellog.app.ui.screens.DashboardScreen
import com.fuellog.app.ui.screens.ExpenseEntryDialog
import com.fuellog.app.ui.screens.ExpensesScreen
import com.fuellog.app.ui.screens.FuelEntryDialog
import com.fuellog.app.ui.screens.FuelLogScreen
import com.fuellog.app.ui.screens.ReminderDialog
import com.fuellog.app.ui.screens.RemindersScreen
import com.fuellog.app.ui.screens.VehicleDialog
import com.fuellog.app.ui.screens.VehiclesSettingsScreen
import com.fuellog.app.ui.theme.FuelLogTheme
import kotlinx.coroutines.launch

private enum class MainTab(val icon: ImageVector) {
    DASHBOARD(Icons.Filled.Dashboard),
    FUEL(Icons.Filled.LocalGasStation),
    EXPENSES(Icons.AutoMirrored.Filled.ReceiptLong),
    REMINDERS(Icons.Filled.NotificationsActive),
    VEHICLES(Icons.Filled.DirectionsCar)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelLogApp(viewModel: FuelLogViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(state.language) { stringsFor(state.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var showVehicleSwitcher by remember { mutableStateOf(false) }

    var showFuelDialog by remember { mutableStateOf(false) }
    var editingFuelEntry by remember { mutableStateOf<FuelEntry?>(null) }

    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpenseEntry by remember { mutableStateOf<ExpenseEntry?>(null) }

    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntry?>(null) }

    var showVehicleDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }

    // Notification permission launcher (Android 13+)
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* User decision handled gracefully */ }

    // Fuelio CSV Export SAF launcher
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val csv = viewModel.buildExportCsv()
        if (csv == null) {
            scope.launch { snackbarHostState.showSnackbar(strings.exportCsvError) }
            return@rememberLauncherForActivityResult
        }
        val success = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            }
        }.isSuccess
        scope.launch {
            snackbarHostState.showSnackbar(
                if (success) strings.exportCsvSuccess else strings.exportCsvError
            )
        }
    }

    // Fuelio CSV Import SAF launcher
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val content = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (content.isNullOrBlank()) {
            scope.launch { snackbarHostState.showSnackbar(strings.importCsvError) }
            return@rememberLauncherForActivityResult
        }
        viewModel.importCsv(content) { ok ->
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) strings.importCsvSuccess else strings.importCsvError
                )
            }
        }
    }

    FuelLogTheme {
        CompositionLocalProvider(LocalStrings provides strings) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            val title = when (currentTab) {
                                MainTab.DASHBOARD -> strings.appName
                                MainTab.FUEL -> strings.fuelLogsTitle
                                MainTab.EXPENSES -> strings.expensesTitle
                                MainTab.REMINDERS -> strings.remindersTitle
                                MainTab.VEHICLES -> strings.vehiclesAndSettingsTitle
                            }
                            Text(title, fontWeight = FontWeight.Bold, maxLines = 1)
                        },
                        actions = {
                            if (state.activeVehicle != null && currentTab != MainTab.VEHICLES) {
                                TextButton(onClick = { showVehicleSwitcher = true }) {
                                    Text(
                                        text = state.activeVehicle!!.name,
                                        maxLines = 1,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = strings.selectVehicle)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(end = 10.dp),
                                onClick = {
                                    val next = if (state.language == AppLanguage.TH) AppLanguage.EN else AppLanguage.TH
                                    viewModel.setLanguage(next)
                                }
                            ) {
                                Text(
                                    text = if (state.language == AppLanguage.TH) "TH" else "EN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val label = when (tab) {
                                MainTab.DASHBOARD -> strings.navDashboard
                                MainTab.FUEL -> strings.navFuel
                                MainTab.EXPENSES -> strings.navExpenses
                                MainTab.REMINDERS -> strings.navReminders
                                MainTab.VEHICLES -> strings.navVehicles
                            }
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab == MainTab.REMINDERS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                icon = {
                                    if (tab == MainTab.REMINDERS && state.urgentReminderCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text(state.urgentReminderCount.toString())
                                                }
                                            }
                                        ) {
                                            Icon(tab.icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    when (currentTab) {
                        MainTab.FUEL -> {
                            if (state.activeVehicle != null) {
                                FloatingActionButton(
                                    onClick = {
                                        editingFuelEntry = null
                                        showFuelDialog = true
                                    },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = strings.addFuelEntry)
                                }
                            }
                        }

                        MainTab.EXPENSES -> {
                            if (state.activeVehicle != null) {
                                FloatingActionButton(
                                    onClick = {
                                        editingExpenseEntry = null
                                        showExpenseDialog = true
                                    },
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = strings.addExpense)
                                }
                            }
                        }

                        MainTab.REMINDERS -> {
                            if (state.activeVehicle != null) {
                                FloatingActionButton(
                                    onClick = {
                                        editingReminder = null
                                        showReminderDialog = true
                                    },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = strings.addReminder)
                                }
                            }
                        }

                        MainTab.DASHBOARD -> {
                            if (state.activeVehicle != null) {
                                FloatingActionButton(
                                    onClick = {
                                        editingFuelEntry = null
                                        showFuelDialog = true
                                    },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Icon(Icons.Filled.LocalGasStation, contentDescription = strings.addFuelEntry)
                                }
                            }
                        }

                        MainTab.VEHICLES -> Unit
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Surface(
                    modifier = Modifier.padding(innerPadding),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val onLoadDemo: () -> Unit = {
                        viewModel.loadDemoData()
                        scope.launch { snackbarHostState.showSnackbar(strings.loadDemoSuccess) }
                    }

                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            activeVehicle = state.activeVehicle,
                            periodFilter = state.periodFilter,
                            summary = state.summary,
                            fuelLogs = state.computedFuelLogs,
                            expenses = state.expenses,
                            urgentReminderCount = state.urgentReminderCount,
                            onSelectPeriodMode = viewModel::setPeriodMode,
                            onStepPeriodPrevious = viewModel::stepPeriodPrevious,
                            onStepPeriodNext = viewModel::stepPeriodNext,
                            onOpenVehicleSwitcher = { showVehicleSwitcher = true },
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onLoadDemoData = onLoadDemo,
                            onQuickAddFuel = {
                                editingFuelEntry = null
                                showFuelDialog = true
                            },
                            onQuickAddExpense = {
                                editingExpenseEntry = null
                                showExpenseDialog = true
                            },
                            onOpenFuelTab = { currentTab = MainTab.FUEL },
                            onOpenExpensesTab = { currentTab = MainTab.EXPENSES },
                            onOpenRemindersTab = { currentTab = MainTab.REMINDERS }
                        )

                        MainTab.FUEL -> FuelLogScreen(
                            activeVehicle = state.activeVehicle,
                            periodFilter = state.periodFilter,
                            summary = state.summary,
                            fuelLogs = state.computedFuelLogs,
                            onSelectPeriodMode = viewModel::setPeriodMode,
                            onStepPeriodPrevious = viewModel::stepPeriodPrevious,
                            onStepPeriodNext = viewModel::stepPeriodNext,
                            onEditEntry = { entry ->
                                editingFuelEntry = entry
                                showFuelDialog = true
                            },
                            onDeleteEntry = viewModel::deleteFuelEntry,
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onLoadDemoData = onLoadDemo
                        )

                        MainTab.EXPENSES -> ExpensesScreen(
                            activeVehicle = state.activeVehicle,
                            periodFilter = state.periodFilter,
                            expenses = state.filteredExpenses,
                            selectedCategory = state.selectedExpenseCategory,
                            onSelectPeriodMode = viewModel::setPeriodMode,
                            onStepPeriodPrevious = viewModel::stepPeriodPrevious,
                            onStepPeriodNext = viewModel::stepPeriodNext,
                            onSelectCategory = viewModel::setExpenseCategoryFilter,
                            onEditExpense = { entry ->
                                editingExpenseEntry = entry
                                showExpenseDialog = true
                            },
                            onDeleteExpense = viewModel::deleteExpenseEntry,
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onLoadDemoData = onLoadDemo
                        )

                        MainTab.REMINDERS -> RemindersScreen(
                            activeVehicle = state.activeVehicle,
                            reminders = state.reminders,
                            onEditReminder = { entry ->
                                editingReminder = entry
                                showReminderDialog = true
                            },
                            onCompleteReminder = viewModel::completeReminder,
                            onDeleteReminder = viewModel::deleteReminder,
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onLoadDemoData = onLoadDemo
                        )

                        MainTab.VEHICLES -> VehiclesSettingsScreen(
                            vehicles = state.vehicles,
                            activeVehicleId = state.activeVehicle?.id,
                            currentLanguage = state.language,
                            onSelectVehicle = viewModel::selectVehicle,
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onEditVehicle = { vehicle ->
                                editingVehicle = vehicle
                                showVehicleDialog = true
                            },
                            onDeleteVehicle = viewModel::deleteVehicle,
                            onChangeLanguage = viewModel::setLanguage,
                            onExportCsv = {
                                val vehicleName = state.activeVehicle?.name
                                    ?.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    ?: "vehicle"
                                exportCsvLauncher.launch("fuellog_${vehicleName}.csv")
                            },
                            onImportCsv = {
                                importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            },
                            onLoadDemoData = onLoadDemo,
                            onClearAllData = viewModel::clearAllData
                        )
                    }
                }
            }

            if (showVehicleSwitcher && state.vehicles.isNotEmpty()) {
                VehicleSwitcherSheet(
                    vehicles = state.vehicles,
                    activeVehicleId = state.activeVehicle?.id,
                    onSelect = viewModel::selectVehicle,
                    onAddNew = {
                        editingVehicle = null
                        showVehicleDialog = true
                    },
                    onDismiss = { showVehicleSwitcher = false }
                )
            }

            if (showFuelDialog && state.activeVehicle != null) {
                FuelEntryDialog(
                    vehicle = state.activeVehicle!!,
                    lastOdometerKm = state.lifetimeLatestOdometerKm,
                    existing = editingFuelEntry,
                    onSave = { entry ->
                        viewModel.saveFuelEntry(entry)
                        showFuelDialog = false
                        editingFuelEntry = null
                    },
                    onDismiss = {
                        showFuelDialog = false
                        editingFuelEntry = null
                    }
                )
            }

            if (showExpenseDialog && state.activeVehicle != null) {
                ExpenseEntryDialog(
                    vehicleId = state.activeVehicle!!.id,
                    existing = editingExpenseEntry,
                    onSave = { entry ->
                        viewModel.saveExpenseEntry(entry)
                        showExpenseDialog = false
                        editingExpenseEntry = null
                    },
                    onDismiss = {
                        showExpenseDialog = false
                        editingExpenseEntry = null
                    }
                )
            }

            if (showReminderDialog && state.activeVehicle != null) {
                ReminderDialog(
                    vehicleId = state.activeVehicle!!.id,
                    currentOdometerKm = state.lifetimeLatestOdometerKm,
                    existing = editingReminder,
                    onSave = { entry ->
                        viewModel.saveReminder(entry)
                        showReminderDialog = false
                        editingReminder = null
                    },
                    onDismiss = {
                        showReminderDialog = false
                        editingReminder = null
                    }
                )
            }

            if (showVehicleDialog) {
                VehicleDialog(
                    existing = editingVehicle,
                    onSave = { vehicle ->
                        viewModel.saveVehicle(vehicle)
                        showVehicleDialog = false
                        editingVehicle = null
                    },
                    onDismiss = {
                        showVehicleDialog = false
                        editingVehicle = null
                    }
                )
            }
        }
    }
}
