package com.fuellog.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.local.AppThemeMode
import com.fuellog.app.data.local.UserPreferences
import com.fuellog.app.data.model.CarDocument
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.data.repository.FuelLogRepository
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.EvaluatedReminder
import com.fuellog.app.domain.FuelCalculator
import com.fuellog.app.domain.FuelioCsvConverter
import com.fuellog.app.domain.PeriodFilter
import com.fuellog.app.domain.PeriodMode
import com.fuellog.app.domain.ReminderEvaluator
import com.fuellog.app.domain.ReminderStatus
import com.fuellog.app.domain.VehicleSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class FuelLogUiState(
    val language: AppLanguage = AppLanguage.TH,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appLockEnabled: Boolean = false,
    val priceAlertEnabled: Boolean = true,
    val lastBackupMillis: Long? = null,
    val monthlyBudgetThb: Double? = null,
    val currentMonthSpend: Double = 0.0,
    val vehicles: List<Vehicle> = emptyList(),
    val activeVehicle: Vehicle? = null,
    val periodFilter: PeriodFilter = PeriodFilter(mode = PeriodMode.ALL_TIME),
    val availableYears: List<Int> = emptyList(),
    val allComputedFuelLogs: List<ComputedFuelLog> = emptyList(),
    val computedFuelLogs: List<ComputedFuelLog> = emptyList(),
    val allExpenses: List<ExpenseEntry> = emptyList(),
    val expenses: List<ExpenseEntry> = emptyList(),
    val filteredExpenses: List<ExpenseEntry> = emptyList(),
    val selectedExpenseCategory: ExpenseCategory? = null,
    val reminders: List<EvaluatedReminder> = emptyList(),
    val carDocuments: List<CarDocument> = emptyList(),
    val urgentReminderCount: Int = 0,
    val summary: VehicleSummary = VehicleSummary(),
    val lifetimeLatestOdometerKm: Double = 0.0,
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class FuelLogViewModel(
    private val repository: FuelLogRepository,
    private val preferences: UserPreferences
) : ViewModel() {

    private val selectedCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val periodFilterFlow = MutableStateFlow(PeriodFilter(mode = PeriodMode.ALL_TIME))

    private val activeVehicleFlow = combine(
        repository.observeVehicles(),
        preferences.selectedVehicleId
    ) { vehicles, selectedId ->
        val active = vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()
        vehicles to active
    }

    private val activeFuelEntriesFlow = activeVehicleFlow.flatMapLatest { (_, active) ->
        if (active == null) flowOf(emptyList()) else repository.observeFuelEntries(active.id)
    }

    private val activeExpenseEntriesFlow = activeVehicleFlow.flatMapLatest { (_, active) ->
        if (active == null) flowOf(emptyList()) else repository.observeExpenseEntries(active.id)
    }

    private val activeRemindersAndDocsFlow = activeVehicleFlow.flatMapLatest { (_, active) ->
        if (active == null) {
            flowOf(emptyList<ReminderEntry>() to emptyList<CarDocument>())
        } else {
            combine(
                repository.observeReminders(active.id),
                repository.observeCarDocuments(active.id)
            ) { rems, docs -> rems to docs }
        }
    }

    private data class PrefsBundle(
        val language: AppLanguage,
        val themeMode: AppThemeMode,
        val appLockEnabled: Boolean,
        val monthlyBudgetThb: Double?,
        val priceAlertEnabled: Boolean,
        val lastBackupMillis: Long?
    )

    private val prefsFlow = combine(
        preferences.language,
        preferences.themeMode,
        preferences.appLockEnabled,
        preferences.monthlyBudgetThb,
        combine(preferences.priceAlertEnabled, preferences.lastBackupMillis) { a, b -> a to b }
    ) { language, themeMode, appLock, budget, extra ->
        PrefsBundle(language, themeMode, appLock, budget, extra.first, extra.second)
    }

    private val baseDataFlow = combine(
        prefsFlow,
        activeVehicleFlow,
        activeFuelEntriesFlow,
        activeExpenseEntriesFlow,
        activeRemindersAndDocsFlow
    ) { prefs, vehiclePair, fuelEntries, expenseEntries, remAndDocs ->
        BaseSnapshot(
            language = prefs.language,
            themeMode = prefs.themeMode,
            appLockEnabled = prefs.appLockEnabled,
            priceAlertEnabled = prefs.priceAlertEnabled,
            lastBackupMillis = prefs.lastBackupMillis,
            monthlyBudgetThb = prefs.monthlyBudgetThb,
            vehicles = vehiclePair.first,
            activeVehicle = vehiclePair.second,
            fuelEntries = fuelEntries,
            expenseEntries = expenseEntries,
            reminders = remAndDocs.first,
            carDocuments = remAndDocs.second
        )
    }

    val uiState: StateFlow<FuelLogUiState> = combine(
        baseDataFlow,
        selectedCategoryFilter,
        periodFilterFlow
    ) { snapshot, categoryFilter, periodFilter ->
        val locale = if (snapshot.language == AppLanguage.TH) Locale("th", "TH") else Locale.ENGLISH

        // Compute full-history consumption FIRST so month/year boundaries retain accurate km/L
        val allComputedLogs = FuelCalculator.computeFuelLogs(snapshot.fuelEntries)
        val lifetimeSummary = FuelCalculator.computeSummary(
            vehicle = snapshot.activeVehicle,
            fuelEntries = snapshot.fuelEntries,
            expenseEntries = snapshot.expenseEntries,
            locale = locale
        )

        // Filter computed logs & expenses by active PeriodFilter
        val periodComputedLogs = allComputedLogs.filter { periodFilter.matches(it.entry.timestamp) }
        val periodExpenses = snapshot.expenseEntries.filter { periodFilter.matches(it.timestamp) }

        val periodSummary = if (periodFilter.mode == PeriodMode.ALL_TIME) {
            lifetimeSummary
        } else {
            computePeriodSummary(
                vehicle = snapshot.activeVehicle,
                periodComputedLogs = periodComputedLogs,
                periodExpenses = periodExpenses,
                lifetimeLatestOdometer = lifetimeSummary.latestOdometerKm,
                locale = locale
            )
        }

        val filteredExpenses = if (categoryFilter == null) {
            periodExpenses
        } else {
            periodExpenses.filter { it.category == categoryFilter }
        }

        val evaluatedReminders = snapshot.reminders
            .map { ReminderEvaluator.evaluate(it, lifetimeSummary.latestOdometerKm) }
            .sortedWith(
                compareBy<EvaluatedReminder> {
                    when (it.status) {
                        ReminderStatus.OVERDUE -> 0
                        ReminderStatus.DUE_SOON -> 1
                        ReminderStatus.UPCOMING -> 2
                        ReminderStatus.COMPLETED -> 3
                    }
                }.thenBy { it.entry.dueDateMillis ?: Long.MAX_VALUE }
            )

        val urgentCount = evaluatedReminders.count {
            it.status == ReminderStatus.OVERDUE || it.status == ReminderStatus.DUE_SOON
        }

        val cal = java.util.Calendar.getInstance()
        val currentYear = cal.get(java.util.Calendar.YEAR)
        val dataYears = buildSet {
            for (y in currentYear downTo (currentYear - 7)) add(y)
            add(periodFilter.year)
            snapshot.fuelEntries.forEach { entry ->
                cal.timeInMillis = entry.timestamp
                add(cal.get(java.util.Calendar.YEAR))
            }
            snapshot.expenseEntries.forEach { entry ->
                cal.timeInMillis = entry.timestamp
                add(cal.get(java.util.Calendar.YEAR))
            }
        }.sortedDescending()

        val currentMonthFilter = PeriodFilter(
            mode = PeriodMode.MONTHLY,
            year = currentYear,
            month = cal.get(java.util.Calendar.MONTH)
        )
        val currentMonthSpend = snapshot.fuelEntries
            .filter { currentMonthFilter.matches(it.timestamp) }
            .sumOf { it.totalCost } +
            snapshot.expenseEntries
                .filter { currentMonthFilter.matches(it.timestamp) }
                .sumOf { it.amount }

        FuelLogUiState(
            language = snapshot.language,
            themeMode = snapshot.themeMode,
            appLockEnabled = snapshot.appLockEnabled,
            priceAlertEnabled = snapshot.priceAlertEnabled,
            lastBackupMillis = snapshot.lastBackupMillis,
            monthlyBudgetThb = snapshot.monthlyBudgetThb,
            currentMonthSpend = currentMonthSpend,
            vehicles = snapshot.vehicles,
            activeVehicle = snapshot.activeVehicle,
            periodFilter = periodFilter,
            availableYears = dataYears,
            allComputedFuelLogs = allComputedLogs,
            computedFuelLogs = periodComputedLogs,
            allExpenses = snapshot.expenseEntries,
            expenses = periodExpenses,
            filteredExpenses = filteredExpenses,
            selectedExpenseCategory = categoryFilter,
            reminders = evaluatedReminders,
            carDocuments = snapshot.carDocuments,
            urgentReminderCount = urgentCount,
            summary = periodSummary,
            lifetimeLatestOdometerKm = lifetimeSummary.latestOdometerKm,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FuelLogUiState()
    )

    private fun computePeriodSummary(
        vehicle: Vehicle?,
        periodComputedLogs: List<ComputedFuelLog>,
        periodExpenses: List<ExpenseEntry>,
        lifetimeLatestOdometer: Double,
        locale: Locale
    ): VehicleSummary {
        val entries = periodComputedLogs.map { it.entry }
        val totalFuelCost = entries.sumOf { it.totalCost }
        val totalOtherExpenses = periodExpenses.sumOf { it.amount }
        val grandTotal = totalFuelCost + totalOtherExpenses
        val totalLiters = entries.sumOf { it.liters }

        val periodDistance = periodComputedLogs.mapNotNull { it.deltaKmFromPrev }.sum()
            .takeIf { it > 0.0 }
            ?: run {
                val odos = entries.map { it.odometerKm }
                if (odos.size >= 2) (odos.max() - odos.min()).coerceAtLeast(0.0) else 0.0
            }

        val validConsumptions = periodComputedLogs.mapNotNull { it.kmPerLiter }
        val avgKmPerL = if (validConsumptions.isNotEmpty()) validConsumptions.average() else null
        val avgLPer100 = avgKmPerL?.let { if (it > 0.0) 100.0 / it else null }
        val validCostPerKm = periodComputedLogs.mapNotNull { it.costPerKm }
        val avgFuelCostPerKm = when {
            validCostPerKm.isNotEmpty() -> validCostPerKm.average()
            periodDistance > 0.0 && totalFuelCost > 0.0 -> totalFuelCost / periodDistance
            else -> null
        }
        val avgTotalCostPerKm = if (periodDistance > 0.0 && grandTotal > 0.0) grandTotal / periodDistance else null

        val categoryBreakdown = if (totalOtherExpenses > 0.0) {
            periodExpenses
                .groupBy { it.category }
                .map { (cat, list) ->
                    val sum = list.sumOf { it.amount }
                    com.fuellog.app.domain.CategoryTotal(
                        category = cat,
                        totalAmount = sum,
                        count = list.size,
                        share = (sum / totalOtherExpenses).toFloat().coerceIn(0f, 1f)
                    )
                }
                .sortedByDescending { it.totalAmount }
        } else emptyList()

        val monthlyTrends = FuelCalculator.computeMonthlyTrends(periodComputedLogs, periodExpenses, locale)

        return VehicleSummary(
            totalFuelCost = totalFuelCost,
            totalOtherExpenses = totalOtherExpenses,
            grandTotalCost = grandTotal,
            totalLiters = totalLiters,
            totalDistanceKm = periodDistance,
            latestOdometerKm = lifetimeLatestOdometer.takeIf { it > 0.0 } ?: (vehicle?.initialOdometerKm ?: 0.0),
            avgKmPerLiter = avgKmPerL,
            avgLitersPer100Km = avgLPer100,
            avgFuelCostPerKm = avgFuelCostPerKm,
            avgTotalCostPerKm = avgTotalCostPerKm,
            bestKmPerLiter = validConsumptions.maxOrNull(),
            worstKmPerLiter = validConsumptions.minOrNull(),
            avgPricePerLiter = if (totalLiters > 0.0) totalFuelCost / totalLiters else null,
            fuelFillCount = entries.size,
            expenseCount = periodExpenses.size,
            expenseByCategory = categoryBreakdown,
            monthlyTrends = monthlyTrends
        )
    }

    private data class BaseSnapshot(
        val language: AppLanguage,
        val themeMode: AppThemeMode,
        val appLockEnabled: Boolean,
        val priceAlertEnabled: Boolean,
        val lastBackupMillis: Long?,
        val monthlyBudgetThb: Double?,
        val vehicles: List<Vehicle>,
        val activeVehicle: Vehicle?,
        val fuelEntries: List<FuelEntry>,
        val expenseEntries: List<ExpenseEntry>,
        val reminders: List<ReminderEntry>,
        val carDocuments: List<CarDocument>
    )

    fun setPeriodMode(mode: PeriodMode) {
        periodFilterFlow.value = periodFilterFlow.value.copy(mode = mode)
    }

    fun setPeriodYear(year: Int) {
        val current = periodFilterFlow.value
        val nextMode = if (current.mode == PeriodMode.MONTHLY) PeriodMode.MONTHLY else PeriodMode.YEARLY
        periodFilterFlow.value = current.copy(mode = nextMode, year = year)
    }

    fun setPeriodMonth(month: Int) {
        periodFilterFlow.value = periodFilterFlow.value.copy(
            mode = PeriodMode.MONTHLY,
            month = month.coerceIn(0, 11)
        )
    }

    fun stepPeriodPrevious() {
        periodFilterFlow.value = periodFilterFlow.value.stepPrevious()
    }

    fun stepPeriodNext() {
        periodFilterFlow.value = periodFilterFlow.value.stepNext()
    }

    fun selectVehicle(vehicleId: Long) {
        viewModelScope.launch {
            preferences.setSelectedVehicleId(vehicleId)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAppLockEnabled(enabled)
        }
    }

    fun setMonthlyBudget(amount: Double?) {
        viewModelScope.launch {
            preferences.setMonthlyBudgetThb(amount)
        }
    }

    fun setExpenseCategoryFilter(category: ExpenseCategory?) {
        selectedCategoryFilter.value = category
    }

    fun saveVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            val savedId = repository.saveVehicle(vehicle)
            if (vehicle.id == 0L) {
                preferences.setSelectedVehicleId(savedId)
            }
        }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            repository.deleteVehicle(vehicle)
            val remaining = uiState.value.vehicles.filter { it.id != vehicle.id }
            preferences.setSelectedVehicleId(remaining.firstOrNull()?.id)
        }
    }

    fun saveFuelEntry(entry: FuelEntry) {
        viewModelScope.launch {
            repository.saveFuelEntry(entry)
        }
    }

    fun deleteFuelEntry(entry: FuelEntry) {
        viewModelScope.launch {
            repository.deleteFuelEntry(entry)
        }
    }

    fun saveExpenseEntry(entry: ExpenseEntry) {
        viewModelScope.launch {
            repository.saveExpenseEntry(entry)
        }
    }

    fun deleteExpenseEntry(entry: ExpenseEntry) {
        viewModelScope.launch {
            repository.deleteExpenseEntry(entry)
        }
    }

    fun saveReminder(reminder: ReminderEntry) {
        viewModelScope.launch {
            repository.saveReminder(reminder)
        }
    }

    fun deleteReminder(reminder: ReminderEntry) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    fun completeReminder(reminder: ReminderEntry) {
        viewModelScope.launch {
            repository.saveReminder(reminder.copy(isCompleted = true))
            val next = ReminderEvaluator.buildNextRecurring(
                completed = reminder,
                currentOdometerKm = uiState.value.lifetimeLatestOdometerKm
            )
            if (next != null) {
                repository.saveReminder(next)
            }
        }
    }

    fun buildExportCsv(): String? {
        val state = uiState.value
        val vehicle = state.activeVehicle ?: return null
        return FuelioCsvConverter.exportVehicleToCsv(
            vehicle = vehicle,
            computedLogs = state.allComputedFuelLogs,
            expenses = state.allExpenses
        )
    }

    fun importCsv(csvContent: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val imported = runCatching {
                FuelioCsvConverter.importFromCsv(csvContent)
            }.getOrNull()

            if (imported == null || (imported.fuelEntries.isEmpty() && imported.expenseEntries.isEmpty() && imported.vehicle.name == "Imported Car")) {
                onResult(false)
                return@launch
            }

            val newVehicleId = repository.importVehicleData(imported)
            preferences.setSelectedVehicleId(newVehicleId)
            onResult(true)
        }
    }

    suspend fun buildFullBackupJson(): String? {
        val bundles = repository.exportAllBundles()
        if (bundles.isEmpty()) return null
        return com.fuellog.app.domain.FullBackupManager.exportToJson(bundles)
    }

    fun restoreFullBackupJson(jsonText: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val backup = com.fuellog.app.domain.FullBackupManager.importFromJson(jsonText)
            if (backup == null) {
                onResult(false)
                return@launch
            }
            val firstId = repository.restoreAllBundles(backup.bundles)
            if (firstId != null) {
                preferences.setSelectedVehicleId(firstId)
            }
            onResult(firstId != null)
        }
    }

    fun saveCarDocument(doc: CarDocument) {
        viewModelScope.launch { repository.saveCarDocument(doc) }
    }

    fun deleteCarDocument(doc: CarDocument) {
        viewModelScope.launch { repository.deleteCarDocument(doc) }
    }

    fun setPriceAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setPriceAlertEnabled(enabled) }
    }

    fun recordBackupTimestamp() {
        viewModelScope.launch { preferences.setLastBackupMillis(System.currentTimeMillis()) }
    }

    fun loadVehicleComparisons(onReady: (List<com.fuellog.app.ui.components.VehicleComparisonRow>) -> Unit) {
        viewModelScope.launch {
            val bundles = repository.exportAllBundles()
            val locale = if (uiState.value.language == AppLanguage.TH) Locale("th", "TH") else Locale.ENGLISH
            val rows = bundles.map { b ->
                val sum = FuelCalculator.computeSummary(
                    vehicle = b.vehicle,
                    fuelEntries = b.fuelEntries,
                    expenseEntries = b.expenseEntries,
                    locale = locale
                )
                com.fuellog.app.ui.components.VehicleComparisonRow(
                    vehicle = b.vehicle,
                    summary = sum
                )
            }
            onReady(rows)
        }
    }

    val carBluetoothAddress = preferences.carBluetoothAddress
    val carBluetoothName = preferences.carBluetoothName
    val bluetoothAutoLogEnabled = preferences.bluetoothAutoLogEnabled
    val lastTripMinutes = preferences.lastTripMinutes
    val easyPassBalanceThb = preferences.easyPassBalanceThb
    val easyPassLowAlertThb = preferences.easyPassLowAlertThb
    val promptPayId = preferences.promptPayId

    fun setCarBluetoothDevice(address: String?, name: String?) {
        viewModelScope.launch { preferences.setCarBluetoothDevice(address, name) }
    }

    fun setBluetoothAutoLogEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBluetoothAutoLogEnabled(enabled) }
    }

    fun setPromptPayId(id: String) {
        viewModelScope.launch { preferences.setPromptPayId(id) }
    }

    fun saveEvLiveChargeLog(kwh: Double, totalCostThb: Double, startSoc: Int, endSoc: Int) {
        val state = uiState.value
        val vehicle = state.activeVehicle ?: return
        if (kwh <= 0.0) return
        viewModelScope.launch {
            val unitPrice = if (kwh > 0.0) (totalCostThb / kwh).coerceAtLeast(0.01) else 7.5
            repository.saveFuelEntry(
                FuelEntry(
                    vehicleId = vehicle.id,
                    timestamp = System.currentTimeMillis(),
                    odometerKm = state.lifetimeLatestOdometerKm,
                    liters = kwh,
                    pricePerLiter = unitPrice,
                    totalCost = totalCostThb,
                    fuelType = FuelType.EV,
                    isFullTank = endSoc >= 80,
                    stationName = "EV Live Charge",
                    notes = "⚡ Live EV Charge ($startSoc% → $endSoc%)",
                    chargeType = "DC",
                    socStartPercent = startSoc,
                    socEndPercent = endSoc
                )
            )
        }
    }

    fun topUpEasyPass(amountThb: Double) {
        if (amountThb <= 0.0) return
        viewModelScope.launch {
            val current = preferences.easyPassBalanceThb.first()
            preferences.setEasyPassBalanceThb(current + amountThb)
        }
    }

    fun deductTollAndLog(amountThb: Double, label: String, isMFlow: Boolean) {
        val vehicle = uiState.value.activeVehicle ?: return
        if (amountThb <= 0.0) return
        viewModelScope.launch {
            if (!isMFlow) {
                val current = preferences.easyPassBalanceThb.first()
                preferences.setEasyPassBalanceThb((current - amountThb).coerceAtLeast(0.0))
            }
            repository.saveExpenseEntry(
                ExpenseEntry(
                    vehicleId = vehicle.id,
                    timestamp = System.currentTimeMillis(),
                    title = label,
                    category = ExpenseCategory.TOLL,
                    amount = amountThb,
                    odometerKm = uiState.value.lifetimeLatestOdometerKm.takeIf { it > 0.0 },
                    vendor = if (isMFlow) "M-Flow" else "Easy Pass",
                    notes = if (isMFlow) "M-Flow Quick Pass" else "Easy Pass Auto-Deduct"
                )
            )
        }
    }

    fun saveVoiceQuickFuel(
        command: com.fuellog.app.car.ParsedVoiceFuelCommand,
        liveBoard: com.fuellog.app.domain.ThaiFuelPriceBoard?
    ) {
        val state = uiState.value
        val vehicle = state.activeVehicle ?: return
        if (!command.hasActionableAmount) return
        viewModelScope.launch {
            val fuelType = command.fuelType ?: vehicle.fuelType
            val defaultPrice = if (fuelType.isElectric) {
                7.5
            } else {
                liveBoard?.let { com.fuellog.app.domain.ThaiFuelPriceService.priceForFuelType(it, fuelType) } ?: 35.85
            }
            val totalCost: Double
            val liters: Double
            val unitPrice: Double
            when {
                command.totalCostThb != null && command.litersOrKwh != null -> {
                    totalCost = command.totalCostThb
                    liters = command.litersOrKwh
                    unitPrice = (totalCost / liters).coerceAtLeast(0.01)
                }
                command.totalCostThb != null -> {
                    totalCost = command.totalCostThb
                    unitPrice = defaultPrice
                    liters = (totalCost / unitPrice).coerceAtLeast(0.01)
                }
                else -> {
                    liters = command.litersOrKwh ?: 1.0
                    unitPrice = defaultPrice
                    totalCost = liters * unitPrice
                }
            }
            val entry = FuelEntry(
                vehicleId = vehicle.id,
                timestamp = System.currentTimeMillis(),
                odometerKm = command.odometerKm ?: state.lifetimeLatestOdometerKm,
                liters = liters,
                pricePerLiter = unitPrice,
                totalCost = totalCost,
                fuelType = fuelType,
                isFullTank = true,
                stationName = command.stationName.orEmpty(),
                notes = "🎙️ ${command.rawText}"
            )
            repository.saveFuelEntry(entry)
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            val defaultId = repository.seedDemoData()
            preferences.setSelectedVehicleId(defaultId)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            preferences.setSelectedVehicleId(null)
        }
    }

    companion object {
        fun factory(
            repository: FuelLogRepository,
            preferences: UserPreferences
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FuelLogViewModel(repository, preferences) as T
            }
        }
    }
}
