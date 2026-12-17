package com.fuellog.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.local.UserPreferences
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.data.repository.FuelLogRepository
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.EvaluatedReminder
import com.fuellog.app.domain.FuelCalculator
import com.fuellog.app.domain.FuelioCsvConverter
import com.fuellog.app.domain.ReminderEvaluator
import com.fuellog.app.domain.ReminderStatus
import com.fuellog.app.domain.VehicleSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class FuelLogUiState(
    val language: AppLanguage = AppLanguage.TH,
    val vehicles: List<Vehicle> = emptyList(),
    val activeVehicle: Vehicle? = null,
    val computedFuelLogs: List<ComputedFuelLog> = emptyList(),
    val expenses: List<ExpenseEntry> = emptyList(),
    val filteredExpenses: List<ExpenseEntry> = emptyList(),
    val selectedExpenseCategory: ExpenseCategory? = null,
    val reminders: List<EvaluatedReminder> = emptyList(),
    val urgentReminderCount: Int = 0,
    val summary: VehicleSummary = VehicleSummary(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class FuelLogViewModel(
    private val repository: FuelLogRepository,
    private val preferences: UserPreferences
) : ViewModel() {

    private val selectedCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)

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

    private val activeRemindersFlow = activeVehicleFlow.flatMapLatest { (_, active) ->
        if (active == null) flowOf(emptyList()) else repository.observeReminders(active.id)
    }

    private val baseDataFlow = combine(
        preferences.language,
        activeVehicleFlow,
        activeFuelEntriesFlow,
        activeExpenseEntriesFlow,
        activeRemindersFlow
    ) { language, vehiclePair, fuelEntries, expenseEntries, reminders ->
        BaseSnapshot(
            language = language,
            vehicles = vehiclePair.first,
            activeVehicle = vehiclePair.second,
            fuelEntries = fuelEntries,
            expenseEntries = expenseEntries,
            reminders = reminders
        )
    }

    val uiState: StateFlow<FuelLogUiState> = combine(
        baseDataFlow,
        selectedCategoryFilter
    ) { snapshot, categoryFilter ->
        val locale = if (snapshot.language == AppLanguage.TH) Locale("th", "TH") else Locale.ENGLISH
        val computedLogs = FuelCalculator.computeFuelLogs(snapshot.fuelEntries)
        val summary = FuelCalculator.computeSummary(
            vehicle = snapshot.activeVehicle,
            fuelEntries = snapshot.fuelEntries,
            expenseEntries = snapshot.expenseEntries,
            locale = locale
        )
        val filteredExpenses = if (categoryFilter == null) {
            snapshot.expenseEntries
        } else {
            snapshot.expenseEntries.filter { it.category == categoryFilter }
        }

        val evaluatedReminders = snapshot.reminders
            .map { ReminderEvaluator.evaluate(it, summary.latestOdometerKm) }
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

        FuelLogUiState(
            language = snapshot.language,
            vehicles = snapshot.vehicles,
            activeVehicle = snapshot.activeVehicle,
            computedFuelLogs = computedLogs,
            expenses = snapshot.expenseEntries,
            filteredExpenses = filteredExpenses,
            selectedExpenseCategory = categoryFilter,
            reminders = evaluatedReminders,
            urgentReminderCount = urgentCount,
            summary = summary,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FuelLogUiState()
    )

    private data class BaseSnapshot(
        val language: AppLanguage,
        val vehicles: List<Vehicle>,
        val activeVehicle: Vehicle?,
        val fuelEntries: List<FuelEntry>,
        val expenseEntries: List<ExpenseEntry>,
        val reminders: List<ReminderEntry>
    )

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
                currentOdometerKm = uiState.value.summary.latestOdometerKm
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
            computedLogs = state.computedFuelLogs,
            expenses = state.expenses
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
