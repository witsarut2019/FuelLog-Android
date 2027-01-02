package com.fuellog.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.ui.components.AddEntryDropdownMenu
import com.fuellog.app.ui.components.AddEntryOption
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainTab(val icon: ImageVector) {
    DASHBOARD(Icons.Filled.Dashboard),
    FUEL(Icons.Filled.LocalGasStation),
    EXPENSES(Icons.AutoMirrored.Filled.ReceiptLong),
    REMINDERS(Icons.Filled.NotificationsActive),
    VEHICLES(Icons.Filled.DirectionsCar)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelLogApp(
    viewModel: FuelLogViewModel,
    openAddFuelTrigger: Int = 0,
    openCarModeTrigger: Int = 0
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val carBtAddress by viewModel.carBluetoothAddress.collectAsStateWithLifecycle(initialValue = null)
    val carBtName by viewModel.carBluetoothName.collectAsStateWithLifecycle(initialValue = null)
    val btAutoLogEnabled by viewModel.bluetoothAutoLogEnabled.collectAsStateWithLifecycle(initialValue = false)
    val lastTripMinutes by viewModel.lastTripMinutes.collectAsStateWithLifecycle(initialValue = null)
    val easyPassBalanceThb by viewModel.easyPassBalanceThb.collectAsStateWithLifecycle(initialValue = 500.0)
    val easyPassLowAlertThb by viewModel.easyPassLowAlertThb.collectAsStateWithLifecycle(initialValue = 200.0)
    val promptPayId by viewModel.promptPayId.collectAsStateWithLifecycle(initialValue = "")

    val strings = remember(state.language) { stringsFor(state.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var showVehicleSwitcher by remember { mutableStateOf(false) }
    var showFabAddMenu by remember { mutableStateOf(false) }

    var showFuelDialog by remember { mutableStateOf(false) }
    var editingFuelEntry by remember { mutableStateOf<FuelEntry?>(null) }
    var obdPrefillOdometerKm by remember { mutableStateOf<Double?>(null) }

    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpenseEntry by remember { mutableStateOf<ExpenseEntry?>(null) }
    var expenseInitialCategory by remember { mutableStateOf(ExpenseCategory.MAINTENANCE) }

    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntry?>(null) }

    var showVehicleDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }

    var showThaiFuelPricesDialog by remember { mutableStateOf(false) }
    var showGloveboxDialog by remember { mutableStateOf(false) }
    var showFuelHistoryMapDialog by remember { mutableStateOf(false) }
    var showCarModeDialog by remember { mutableStateOf(false) }
    var showObd2ScannerDialog by remember { mutableStateOf(false) }
    var showAskCarAiDialog by remember { mutableStateOf(false) }
    var showExpenseClaimDialog by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(openAddFuelTrigger) {
        if (openAddFuelTrigger > 0) {
            editingFuelEntry = null
            showFuelDialog = true
        }
    }
    androidx.compose.runtime.LaunchedEffect(openCarModeTrigger) {
        if (openCarModeTrigger > 0) {
            showCarModeDialog = true
        }
    }
    var showEvChargerMapDialog by remember { mutableStateOf(false) }
    var showThaiHubDialog by remember { mutableStateOf(false) }
    var showEcoWrappedDialog by remember { mutableStateOf(false) }
    var showTripSplitQrDialog by remember { mutableStateOf(false) }
    var showToolsHubDialog by remember { mutableStateOf(false) }
    var pendingClaimCsvContent by remember { mutableStateOf<String?>(null) }
    var liveFuelPriceBoard by remember { mutableStateOf<com.fuellog.app.domain.ThaiFuelPriceBoard?>(null) }
    var vehicleComparisonRows by remember { mutableStateOf<List<com.fuellog.app.ui.components.VehicleComparisonRow>?>(null) }

    androidx.compose.runtime.LaunchedEffect(showCarModeDialog) {
        if (showCarModeDialog && liveFuelPriceBoard == null) {
            liveFuelPriceBoard = com.fuellog.app.domain.ThaiFuelPriceService.fetchPrices(forceRefresh = false)
        }
    }

    val handleAddEntryOption: (AddEntryOption) -> Unit = { option ->
        when (option) {
            AddEntryOption.FUEL -> {
                editingFuelEntry = null
                showFuelDialog = true
            }
            AddEntryOption.TOLL -> {
                editingExpenseEntry = null
                expenseInitialCategory = ExpenseCategory.TOLL
                showExpenseDialog = true
            }
            AddEntryOption.MAINTENANCE -> {
                editingExpenseEntry = null
                expenseInitialCategory = ExpenseCategory.MAINTENANCE
                showExpenseDialog = true
            }
            AddEntryOption.INSURANCE -> {
                editingExpenseEntry = null
                expenseInitialCategory = ExpenseCategory.INSURANCE
                showExpenseDialog = true
            }
            AddEntryOption.WASH -> {
                editingExpenseEntry = null
                expenseInitialCategory = ExpenseCategory.CAR_WASH
                showExpenseDialog = true
            }
            AddEntryOption.PARKING -> {
                editingExpenseEntry = null
                expenseInitialCategory = ExpenseCategory.PARKING
                showExpenseDialog = true
            }
            AddEntryOption.OTHER_EXPENSE -> {
                editingExpenseEntry = null
                expenseInitialCategory = ExpenseCategory.OTHER
                showExpenseDialog = true
            }
            AddEntryOption.REMINDER -> {
                editingReminder = null
                showReminderDialog = true
            }
        }
    }

    // Notification permission launcher (Android 13+)
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* User decision handled gracefully */ }

    // Fuelio CSV Export SAF launcher (runs off Main thread on Dispatchers.IO)
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val csv = viewModel.buildExportCsv()
            if (csv == null) {
                snackbarHostState.showSnackbar(strings.exportCsvError)
                return@launch
            }
            val success = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            snackbarHostState.showSnackbar(
                if (success) strings.exportCsvSuccess else strings.exportCsvError
            )
        }
    }

    // Fuelio CSV Import SAF launcher (runs on Dispatchers.IO with 10 MB size guard)
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = readBoundedUtf8FromUri(context, uri)
            if (content.isNullOrBlank()) {
                snackbarHostState.showSnackbar(strings.importCsvError)
                return@launch
            }
            viewModel.importCsv(content) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) strings.importCsvSuccess else strings.importCsvError
                    )
                }
            }
        }
    }

    // PDF Summary Report SAF launcher (runs on Dispatchers.IO)
    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val vehicle = state.activeVehicle ?: return@rememberLauncherForActivityResult
        val isTh = state.language == AppLanguage.TH
        val locale = if (isTh) java.util.Locale("th", "TH") else java.util.Locale.ENGLISH
        val periodLabel = state.periodFilter.formattedRangeLabel(locale)
        scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.fuellog.app.domain.PdfReportGenerator.writeReportPdf(
                            outputStream = out,
                            vehicle = vehicle,
                            periodLabel = periodLabel,
                            summary = state.summary,
                            fuelLogs = state.computedFuelLogs,
                            expenses = state.expenses,
                            isTh = isTh
                        )
                    }
                }.isSuccess
            }
            snackbarHostState.showSnackbar(
                if (ok) {
                    if (isTh) "ส่งออกรายงาน PDF สำเร็จ" else "PDF report exported"
                } else {
                    if (isTh) "ไม่สามารถส่งออก PDF ได้" else "Failed to export PDF"
                }
            )
        }
    }

    // Expense Claim CSV SAF launcher
    val exportClaimCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingClaimCsvContent
        pendingClaimCsvContent = null
        if (uri == null || csv.isNullOrBlank()) return@rememberLauncherForActivityResult
        val isTh = state.language == AppLanguage.TH
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            snackbarHostState.showSnackbar(
                if (ok) {
                    if (isTh) "ส่งออกเอกสารเบิกค่าเดินทางสำเร็จ" else "Expense claim CSV exported"
                } else {
                    if (isTh) "ส่งออกเอกสารไม่สำเร็จ" else "Export failed"
                }
            )
        }
    }

    // Digital Service Book PDF SAF launcher
    val exportServiceBookPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val vehicle = state.activeVehicle ?: return@rememberLauncherForActivityResult
        val isTh = state.language == AppLanguage.TH
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        com.fuellog.app.domain.DigitalServiceBookGenerator.writeServiceBookPdf(
                            outputStream = out,
                            vehicle = vehicle,
                            latestOdometerKm = state.lifetimeLatestOdometerKm,
                            summary = state.summary,
                            expenses = state.allExpenses,
                            isTh = isTh
                        )
                    }
                }.isSuccess
            }
            snackbarHostState.showSnackbar(
                if (ok) {
                    if (isTh) "ส่งออกสมุดคู่มือรถ PDF สำเร็จ" else "Digital Service Book PDF exported"
                } else {
                    if (isTh) "ไม่สามารถส่งออกสมุดคู่มือรถได้" else "Failed to export Service Book"
                }
            )
        }
    }

    // Full App JSON Backup Export SAF launcher
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val isTh = state.language == AppLanguage.TH
        scope.launch {
            val json = viewModel.buildFullBackupJson()
            if (json == null) {
                snackbarHostState.showSnackbar(if (isTh) "ยังไม่มีข้อมูลสำหรับสำรอง" else "No data to backup")
                return@launch
            }
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            snackbarHostState.showSnackbar(
                if (ok) {
                    if (isTh) "สำรองข้อมูลทั้งแอปสำเร็จ" else "Full backup saved"
                } else {
                    if (isTh) "สำรองข้อมูลไม่สำเร็จ" else "Backup failed"
                }
            )
        }
    }

    // Full App JSON Backup Restore SAF launcher (10 MB guard)
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val isTh = state.language == AppLanguage.TH
        scope.launch {
            val content = readBoundedUtf8FromUri(context, uri)
            if (content.isNullOrBlank()) {
                snackbarHostState.showSnackbar(if (isTh) "ไฟล์สำรองไม่ถูกต้อง" else "Invalid backup file")
                return@launch
            }
            viewModel.restoreFullBackupJson(content) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) {
                            if (isTh) "กู้คืนข้อมูลทั้งหมดสำเร็จ" else "Full backup restored"
                        } else {
                            if (isTh) "ไม่สามารถกู้คืนไฟล์สำรองได้" else "Failed to restore backup"
                        }
                    )
                }
            }
        }
    }

    val isDarkTheme = when (state.themeMode) {
        com.fuellog.app.data.local.AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        com.fuellog.app.data.local.AppThemeMode.LIGHT -> false
        com.fuellog.app.data.local.AppThemeMode.DARK -> true
    }

    var isAppUnlocked by remember { mutableStateOf(false) }
    var backgroundedAtMillis by remember { mutableStateOf(0L) }
    var showSplashLaunch by remember { mutableStateOf(true) }

    // Auto-relock App Lock if the user leaves the app in the background for >= 2 minutes
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, state.appLockEnabled) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    if (state.appLockEnabled && isAppUnlocked) {
                        backgroundedAtMillis = System.currentTimeMillis()
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_START -> {
                    if (state.appLockEnabled && isAppUnlocked && backgroundedAtMillis > 0L) {
                        val elapsed = System.currentTimeMillis() - backgroundedAtMillis
                        if (elapsed >= 120_000L) {
                            isAppUnlocked = false
                        }
                        backgroundedAtMillis = 0L
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Protect sensitive documents & financial data in Recent Apps when App Lock is enabled
    androidx.compose.runtime.LaunchedEffect(state.appLockEnabled) {
        val window = (context as? android.app.Activity)?.window ?: return@LaunchedEffect
        if (state.appLockEnabled) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Sync system status bar & navigation bar icon contrast when user switches Light/Dark theme inside app
    androidx.compose.runtime.LaunchedEffect(isDarkTheme) {
        val activity = context as? androidx.activity.ComponentActivity ?: return@LaunchedEffect
        val barStyle = if (isDarkTheme) {
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            androidx.activity.SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }

    // Press Back on any secondary tab to return to Dashboard before exiting the app
    androidx.activity.compose.BackHandler(enabled = currentTab != MainTab.DASHBOARD) {
        currentTab = MainTab.DASHBOARD
    }

    FuelLogTheme(darkTheme = isDarkTheme) {
        com.fuellog.app.ui.components.IosGlassBackdrop(isDark = isDarkTheme) {
            if (state.appLockEnabled && !isAppUnlocked) {
                com.fuellog.app.ui.components.AppLockGate(
                    isTh = state.language == AppLanguage.TH,
                    onUnlocked = { isAppUnlocked = true }
                )
            } else {
        CompositionLocalProvider(LocalStrings provides strings) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentTab == MainTab.DASHBOARD) {
                                    com.fuellog.app.ui.components.FuelLogMinimalLogo(size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                }
                                val title = when (currentTab) {
                                    MainTab.DASHBOARD -> strings.appName
                                    MainTab.FUEL -> strings.fuelLogsTitle
                                    MainTab.EXPENSES -> strings.expensesTitle
                                    MainTab.REMINDERS -> strings.remindersTitle
                                    MainTab.VEHICLES -> strings.vehiclesAndSettingsTitle
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            if (state.activeVehicle != null && currentTab != MainTab.VEHICLES) {
                                com.fuellog.app.ui.components.IosGlassPill(
                                    shape = RoundedCornerShape(20.dp),
                                    onClick = { showVehicleSwitcher = true },
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DirectionsCar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = state.activeVehicle!!.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 124.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = strings.selectVehicle,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            com.fuellog.app.ui.components.IosGlassPill(
                                shape = RoundedCornerShape(20.dp),
                                onClick = {
                                    val next = if (state.language == AppLanguage.TH) AppLanguage.EN else AppLanguage.TH
                                    viewModel.setLanguage(next)
                                },
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text(
                                    text = if (state.language == AppLanguage.TH) "TH" else "EN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                },
                bottomBar = {
                    // Floating iOS 26 Liquid Glass Pill Dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        com.fuellog.app.ui.components.IosGlassCard(
                            shape = RoundedCornerShape(30.dp),
                            shadowElevation = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val label = when (tab) {
                                        MainTab.DASHBOARD -> strings.navDashboard
                                        MainTab.FUEL -> strings.navFuel
                                        MainTab.EXPENSES -> strings.navExpenses
                                        MainTab.REMINDERS -> strings.navReminders
                                        MainTab.VEHICLES -> strings.navVehicles
                                    }
                                    val activeBubbleColor = MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isDarkTheme) 0.22f else 0.12f
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(if (selected) activeBubbleColor else Color.Transparent)
                                            .clickable {
                                                currentTab = tab
                                                if (tab == MainTab.REMINDERS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            val iconTint = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            if (tab == MainTab.REMINDERS && state.urgentReminderCount > 0) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(
                                                            containerColor = MaterialTheme.colorScheme.error,
                                                            contentColor = Color.White
                                                        ) {
                                                            Text(state.urgentReminderCount.toString())
                                                        }
                                                    }
                                                ) {
                                                    Icon(tab.icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
                                                }
                                            } else {
                                                Icon(tab.icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = iconTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentTab != MainTab.VEHICLES && state.activeVehicle != null) {
                        Box {
                            Surface(
                                onClick = { showFabAddMenu = true },
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = strings.addFuelEntry,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            AddEntryDropdownMenu(
                                expanded = showFabAddMenu,
                                onDismissRequest = { showFabAddMenu = false },
                                onSelectOption = handleAddEntryOption
                            )
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val onLoadDemo: () -> Unit = {
                        viewModel.loadDemoData()
                        scope.launch { snackbarHostState.showSnackbar(strings.loadDemoSuccess) }
                    }

                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            activeVehicle = state.activeVehicle,
                            periodFilter = state.periodFilter,
                            availableYears = state.availableYears,
                            monthlyBudgetThb = state.monthlyBudgetThb,
                            currentMonthSpend = state.currentMonthSpend,
                            summary = state.summary,
                            fuelLogs = state.computedFuelLogs,
                            expenses = state.expenses,
                            urgentReminderCount = state.urgentReminderCount,
                            fuelPriceBoard = liveFuelPriceBoard,
                            onSelectPeriodMode = viewModel::setPeriodMode,
                            onSelectPeriodYear = viewModel::setPeriodYear,
                            onSelectPeriodMonth = viewModel::setPeriodMonth,
                            onStepPeriodPrevious = viewModel::stepPeriodPrevious,
                            onStepPeriodNext = viewModel::stepPeriodNext,
                            onOpenVehicleSwitcher = { showVehicleSwitcher = true },
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onLoadDemoData = onLoadDemo,
                            onSelectAddEntryOption = handleAddEntryOption,
                            onSaveMonthlyBudget = viewModel::setMonthlyBudget,
                            onOpenThaiFuelPrices = { showThaiFuelPricesDialog = true },
                            onOpenCarMode = { showCarModeDialog = true },
                            onOpenObd2Scanner = { showObd2ScannerDialog = true },
                            onOpenAskCarAi = { showAskCarAiDialog = true },
                            onOpenExpenseClaim = { showExpenseClaimDialog = true },
                            onOpenEvChargerMap = { showEvChargerMapDialog = true },
                            onOpenThaiHub = { showThaiHubDialog = true },
                            onOpenEcoWrapped = { showEcoWrappedDialog = true },
                            onOpenTripSplitPromptPay = { showTripSplitQrDialog = true },
                            onOpenToolsHub = { showToolsHubDialog = true },
                            onOpenTripCalculator = { showTripSplitQrDialog = true },
                            onOpenGlovebox = { showGloveboxDialog = true },
                            onOpenFuelHistoryMap = { showFuelHistoryMapDialog = true },
                            onOpenVehicleCompare = {
                                viewModel.loadVehicleComparisons { rows ->
                                    vehicleComparisonRows = rows
                                }
                            },
                            onOpenFuelTab = { currentTab = MainTab.FUEL },
                            onOpenExpensesTab = { currentTab = MainTab.EXPENSES },
                            onOpenRemindersTab = { currentTab = MainTab.REMINDERS }
                        )

                        MainTab.FUEL -> FuelLogScreen(
                            activeVehicle = state.activeVehicle,
                            periodFilter = state.periodFilter,
                            availableYears = state.availableYears,
                            summary = state.summary,
                            fuelLogs = state.computedFuelLogs,
                            onSelectPeriodMode = viewModel::setPeriodMode,
                            onSelectPeriodYear = viewModel::setPeriodYear,
                            onSelectPeriodMonth = viewModel::setPeriodMonth,
                            onStepPeriodPrevious = viewModel::stepPeriodPrevious,
                            onStepPeriodNext = viewModel::stepPeriodNext,
                            onEditEntry = { entry ->
                                editingFuelEntry = entry
                                showFuelDialog = true
                            },
                            onDeleteEntry = { entry ->
                                viewModel.deleteFuelEntry(entry)
                                com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                            },
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            onLoadDemoData = onLoadDemo
                        )

                        MainTab.EXPENSES -> ExpensesScreen(
                            activeVehicle = state.activeVehicle,
                            periodFilter = state.periodFilter,
                            availableYears = state.availableYears,
                            expenses = state.filteredExpenses,
                            selectedCategory = state.selectedExpenseCategory,
                            onSelectPeriodMode = viewModel::setPeriodMode,
                            onSelectPeriodYear = viewModel::setPeriodYear,
                            onSelectPeriodMonth = viewModel::setPeriodMonth,
                            onStepPeriodPrevious = viewModel::stepPeriodPrevious,
                            onStepPeriodNext = viewModel::stepPeriodNext,
                            onSelectCategory = viewModel::setExpenseCategoryFilter,
                            onEditExpense = { entry ->
                                editingExpenseEntry = entry
                                showExpenseDialog = true
                            },
                            onDeleteExpense = { entry ->
                                viewModel.deleteExpenseEntry(entry)
                                com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                            },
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
                            currentThemeMode = state.themeMode,
                            appLockEnabled = state.appLockEnabled,
                            priceAlertEnabled = state.priceAlertEnabled,
                            lastBackupMillis = state.lastBackupMillis,
                            onSelectVehicle = { id ->
                                viewModel.selectVehicle(id)
                                com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                            },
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
                            onChangeThemeMode = viewModel::setThemeMode,
                            onToggleAppLock = { enabled ->
                                if (enabled) isAppUnlocked = true
                                viewModel.setAppLockEnabled(enabled)
                            },
                            onTogglePriceAlert = { enabled ->
                                viewModel.setPriceAlertEnabled(enabled)
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onTestPriceAlert = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                scope.launch {
                                    val msg = com.fuellog.app.notifications.FuelPriceAlertWorker.checkAndNotify(
                                        context = context,
                                        forceNotifyIfUnchanged = true
                                    )
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            onExportCsv = {
                                val vehicleName = state.activeVehicle?.name
                                    ?.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    ?: "vehicle"
                                exportCsvLauncher.launch("fuellog_${vehicleName}.csv")
                            },
                            onImportCsv = {
                                importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            },
                            onExportPdf = {
                                val vehicleName = state.activeVehicle?.name
                                    ?.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    ?: "vehicle"
                                exportPdfLauncher.launch("fuellog_report_${vehicleName}.pdf")
                            },
                            onExportBackupJson = {
                                val dateTag = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
                                    .format(java.util.Date())
                                viewModel.recordBackupTimestamp()
                                exportBackupLauncher.launch("FuelLog-Backup-$dateTag.json")
                            },
                            onShareCloudBackup = {
                                scope.launch {
                                    val isTh = state.language == AppLanguage.TH
                                    val json = viewModel.buildFullBackupJson()
                                    if (json.isNullOrBlank()) {
                                        snackbarHostState.showSnackbar(
                                            if (isTh) "ยังไม่มีข้อมูลสำหรับสำรอง" else "No data to back up"
                                        )
                                        return@launch
                                    }
                                    val shared = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val dir = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
                                            dir.listFiles()?.forEach { old -> runCatching { old.delete() } }
                                            val dateTag = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
                                                .format(java.util.Date())
                                            val outFile = java.io.File(dir, "FuelLog-Backup-$dateTag.json")
                                            outFile.writeText(json)
                                            androidx.core.content.FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                outFile
                                            )
                                        }.getOrNull()
                                    }
                                    if (shared != null) {
                                        viewModel.recordBackupTimestamp()
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(android.content.Intent.EXTRA_STREAM, shared)
                                            putExtra(android.content.Intent.EXTRA_SUBJECT, "FuelLog Backup")
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            android.content.Intent.createChooser(
                                                shareIntent,
                                                if (isTh) "สำรองไฟล์ไปยัง Google Drive / OneDrive / Dropbox" else "Back up to Cloud Drive"
                                            )
                                        )
                                    }
                                }
                            },
                            onImportBackupJson = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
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
                    onSelect = { id ->
                        viewModel.selectVehicle(id)
                        com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                    },
                    onAddNew = {
                        editingVehicle = null
                        showVehicleDialog = true
                    },
                    onDismiss = { showVehicleSwitcher = false }
                )
            }

            if (showFuelDialog && state.activeVehicle != null) {
                val allFuelEntries = remember(state.allComputedFuelLogs) {
                    state.allComputedFuelLogs.map { it.entry }
                }
                FuelEntryDialog(
                    vehicle = state.activeVehicle!!,
                    lastOdometerKm = obdPrefillOdometerKm ?: state.lifetimeLatestOdometerKm,
                    existing = editingFuelEntry,
                    existingFuelEntries = allFuelEntries,
                    onSave = { entry ->
                        viewModel.saveFuelEntry(entry)
                        com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                        showFuelDialog = false
                        editingFuelEntry = null
                        obdPrefillOdometerKm = null
                    },
                    onDismiss = {
                        showFuelDialog = false
                        editingFuelEntry = null
                        obdPrefillOdometerKm = null
                    }
                )
            }

            if (showExpenseDialog && state.activeVehicle != null) {
                val allFuelEntries = remember(state.allComputedFuelLogs) {
                    state.allComputedFuelLogs.map { it.entry }
                }
                ExpenseEntryDialog(
                    vehicleId = state.activeVehicle!!.id,
                    existing = editingExpenseEntry,
                    initialCategory = expenseInitialCategory,
                    existingFuelEntries = allFuelEntries,
                    vehicleInitialOdometerKm = state.activeVehicle!!.initialOdometerKm,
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

            if (showThaiFuelPricesDialog) {
                com.fuellog.app.ui.components.ThaiFuelPricesDialog(
                    onDismiss = { showThaiFuelPricesDialog = false }
                )
            }

            if (showGloveboxDialog && state.activeVehicle != null) {
                com.fuellog.app.ui.components.GloveboxDialog(
                    vehicleId = state.activeVehicle!!.id,
                    vehicleName = state.activeVehicle!!.name,
                    documents = state.carDocuments,
                    onSaveDocument = viewModel::saveCarDocument,
                    onDeleteDocument = viewModel::deleteCarDocument,
                    onDismiss = { showGloveboxDialog = false }
                )
            }

            if (showFuelHistoryMapDialog) {
                com.fuellog.app.ui.components.FuelHistoryMapDialog(
                    fuelEntries = state.allComputedFuelLogs.map { it.entry },
                    onDismiss = { showFuelHistoryMapDialog = false }
                )
            }

            vehicleComparisonRows?.let { rows ->
                com.fuellog.app.ui.components.VehicleComparisonDialog(
                    rows = rows,
                    onDismiss = { vehicleComparisonRows = null }
                )
            }

            if (showCarModeDialog) {
                com.fuellog.app.ui.components.CarModeDialog(
                    vehicle = state.activeVehicle,
                    summary = state.summary,
                    fuelPriceBoard = liveFuelPriceBoard,
                    overdueOrSoonCount = state.urgentReminderCount,
                    carBtName = carBtName,
                    carBtAddress = carBtAddress,
                    btAutoLogEnabled = btAutoLogEnabled,
                    lastTripMinutes = lastTripMinutes,
                    onSelectCarBluetooth = viewModel::setCarBluetoothDevice,
                    onToggleBtAutoLog = viewModel::setBluetoothAutoLogEnabled,
                    onQuickSaveVoiceFuel = { cmd ->
                        viewModel.saveVoiceQuickFuel(cmd, liveFuelPriceBoard)
                        com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                    },
                    onOpenAddFuel = {
                        editingFuelEntry = null
                        showFuelDialog = true
                    },
                    onOpenObd2Scanner = { showObd2ScannerDialog = true },
                    onDismiss = { showCarModeDialog = false }
                )
            }

            if (showObd2ScannerDialog) {
                com.fuellog.app.ui.components.Obd2ScannerDialog(
                    latestVehicleOdometerKm = state.lifetimeLatestOdometerKm,
                    onUseOdometerForFuelLog = { ecuOdo ->
                        obdPrefillOdometerKm = ecuOdo
                        editingFuelEntry = null
                        showCarModeDialog = false
                        showFuelDialog = true
                    },
                    onDismiss = { showObd2ScannerDialog = false }
                )
            }

            if (showAskCarAiDialog) {
                com.fuellog.app.ui.components.AskCarAiDialog(
                    vehicle = state.activeVehicle,
                    computedLogs = state.allComputedFuelLogs,
                    expenses = state.allExpenses,
                    reminders = state.reminders,
                    summary = state.summary,
                    onDismiss = { showAskCarAiDialog = false }
                )
            }

            if (showExpenseClaimDialog && state.activeVehicle != null) {
                com.fuellog.app.ui.components.ExpenseClaimDialog(
                    vehicle = state.activeVehicle!!,
                    fuelEntries = state.allComputedFuelLogs.map { it.entry },
                    expenses = state.allExpenses,
                    onExportClaimCsv = { csvContent, filename ->
                        pendingClaimCsvContent = csvContent
                        exportClaimCsvLauncher.launch(filename)
                    },
                    onDismiss = { showExpenseClaimDialog = false }
                )
            }

            if (showEvChargerMapDialog) {
                com.fuellog.app.ui.components.EvChargerMapDialog(
                    onDismiss = { showEvChargerMapDialog = false }
                )
            }

            if (showThaiHubDialog && state.activeVehicle != null) {
                com.fuellog.app.ui.components.ThaiSuperpowersHubDialog(
                    vehicle = state.activeVehicle!!,
                    latestOdometerKm = state.lifetimeLatestOdometerKm,
                    summary = state.summary,
                    expenses = state.allExpenses,
                    easyPassBalanceThb = easyPassBalanceThb,
                    easyPassLowAlertThb = easyPassLowAlertThb,
                    onTopUpEasyPass = viewModel::topUpEasyPass,
                    onDeductTollAndLog = viewModel::deductTollAndLog,
                    onTestTankPriceAlert = {
                        scope.launch {
                            val res = com.fuellog.app.notifications.FuelPriceAlertWorker.checkAndNotify(
                                context = context,
                                forceNotifyIfUnchanged = true
                            )
                            snackbarHostState.showSnackbar(res)
                        }
                    },
                    onExportServiceBookPdf = {
                        val safeName = state.activeVehicle!!.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        exportServiceBookPdfLauncher.launch("FuelLog_ServiceBook_${safeName}.pdf")
                    },
                    onDismiss = { showThaiHubDialog = false }
                )
            }

            if (showEcoWrappedDialog) {
                com.fuellog.app.ui.components.EcoWrappedDialog(
                    vehicle = state.activeVehicle,
                    computedLogs = state.allComputedFuelLogs,
                    expenses = state.allExpenses,
                    summary = state.summary,
                    onSaveEvChargeLog = { kwh, cost, sSoc, eSoc ->
                        viewModel.saveEvLiveChargeLog(kwh, cost, sSoc, eSoc)
                        com.fuellog.app.widget.FuelLogWidgetProvider.refreshAll(context)
                    },
                    onDismiss = { showEcoWrappedDialog = false }
                )
            }

            if (showTripSplitQrDialog) {
                com.fuellog.app.ui.components.TripSplitPromptPayDialog(
                    fuelEntries = state.allComputedFuelLogs.map { it.entry },
                    expenses = state.allExpenses,
                    savedPromptPayId = promptPayId,
                    defaultKmPerUnit = state.summary.avgKmPerLiter,
                    defaultPricePerUnit = state.summary.avgPricePerLiter,
                    isEvVehicle = state.activeVehicle?.fuelType?.isElectric == true,
                    onSavePromptPayId = viewModel::setPromptPayId,
                    onDismiss = { showTripSplitQrDialog = false }
                )
            }

            if (showToolsHubDialog) {
                com.fuellog.app.ui.components.ToolsHubDialog(
                    onOpenCarMode = { showCarModeDialog = true },
                    onOpenObd2Scanner = { showObd2ScannerDialog = true },
                    onOpenAskCarAi = { showAskCarAiDialog = true },
                    onOpenExpenseClaim = { showExpenseClaimDialog = true },
                    onOpenThaiHub = { showThaiHubDialog = true },
                    onOpenEvChargerMap = { showEvChargerMapDialog = true },
                    onOpenEcoWrapped = { showEcoWrappedDialog = true },
                    onOpenTripSplitPromptPay = { showTripSplitQrDialog = true },
                    onOpenThaiFuelPrices = { showThaiFuelPricesDialog = true },
                    onOpenGlovebox = { showGloveboxDialog = true },
                    onOpenFuelHistoryMap = { showFuelHistoryMapDialog = true },
                    onOpenVehicleCompare = {
                        viewModel.loadVehicleComparisons { rows ->
                            vehicleComparisonRows = rows
                        }
                    },
                    onDismiss = { showToolsHubDialog = false }
                )
            }
        }
            }

            if (showSplashLaunch) {
                com.fuellog.app.ui.components.SplashOverlay(
                    isTh = state.language == AppLanguage.TH,
                    onFinished = { showSplashLaunch = false }
                )
            }
        }
    }
}

private suspend fun readBoundedUtf8FromUri(
    context: android.content.Context,
    uri: android.net.Uri,
    maxBytes: Int = 10 * 1024 * 1024
): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) return@use null
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }.getOrNull()
}
