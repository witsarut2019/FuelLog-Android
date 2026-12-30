package com.fuellog.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fuellog_prefs")

enum class AppLanguage(val code: String) {
    TH("th"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: TH
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val SELECTED_VEHICLE_ID = longPreferencesKey("selected_vehicle_id")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val MONTHLY_BUDGET_THB = doublePreferencesKey("monthly_budget_thb")
        val PRICE_ALERT_ENABLED = booleanPreferencesKey("price_alert_enabled")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val CAR_BT_ADDRESS = stringPreferencesKey("car_bt_address")
        val CAR_BT_NAME = stringPreferencesKey("car_bt_name")
        val BT_AUTO_LOG_ENABLED = booleanPreferencesKey("bt_auto_log_enabled")
        val ACTIVE_TRIP_START_MILLIS = longPreferencesKey("active_trip_start_millis")
        val LAST_TRIP_MINUTES = longPreferencesKey("last_trip_minutes")
        val EASY_PASS_BALANCE = doublePreferencesKey("easy_pass_balance")
        val EASY_PASS_LOW_ALERT = doublePreferencesKey("easy_pass_low_alert")
        val PROMPT_PAY_ID = stringPreferencesKey("prompt_pay_id")
    }

    val selectedVehicleId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_VEHICLE_ID]
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
    }

    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map { prefs ->
        AppThemeMode.fromCode(prefs[Keys.THEME_MODE])
    }

    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.APP_LOCK_ENABLED] ?: false
    }

    val monthlyBudgetThb: Flow<Double?> = context.dataStore.data.map { prefs ->
        prefs[Keys.MONTHLY_BUDGET_THB]
    }

    val priceAlertEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PRICE_ALERT_ENABLED] ?: true
    }

    val lastBackupMillis: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_BACKUP_MILLIS]
    }

    val carBluetoothAddress: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.CAR_BT_ADDRESS]
    }

    val carBluetoothName: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.CAR_BT_NAME]
    }

    val bluetoothAutoLogEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.BT_AUTO_LOG_ENABLED] ?: false
    }

    val activeTripStartMillis: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_TRIP_START_MILLIS]
    }

    val lastTripMinutes: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_TRIP_MINUTES]
    }

    val easyPassBalanceThb: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.EASY_PASS_BALANCE] ?: 500.0
    }

    val easyPassLowAlertThb: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.EASY_PASS_LOW_ALERT] ?: 200.0
    }

    val promptPayId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.PROMPT_PAY_ID] ?: ""
    }

    suspend fun setSelectedVehicleId(vehicleId: Long?) {
        context.dataStore.edit { prefs ->
            if (vehicleId == null) {
                prefs.remove(Keys.SELECTED_VEHICLE_ID)
            } else {
                prefs[Keys.SELECTED_VEHICLE_ID] = vehicleId
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.code
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setMonthlyBudgetThb(amount: Double?) {
        context.dataStore.edit { prefs ->
            if (amount == null || amount <= 0.0) {
                prefs.remove(Keys.MONTHLY_BUDGET_THB)
            } else {
                prefs[Keys.MONTHLY_BUDGET_THB] = amount
            }
        }
    }

    suspend fun setPriceAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRICE_ALERT_ENABLED] = enabled
        }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_MILLIS] = millis
        }
    }

    suspend fun setCarBluetoothDevice(address: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (address.isNullOrBlank()) {
                prefs.remove(Keys.CAR_BT_ADDRESS)
                prefs.remove(Keys.CAR_BT_NAME)
                prefs[Keys.BT_AUTO_LOG_ENABLED] = false
            } else {
                prefs[Keys.CAR_BT_ADDRESS] = address
                prefs[Keys.CAR_BT_NAME] = name.orEmpty().ifBlank { address }
                prefs[Keys.BT_AUTO_LOG_ENABLED] = true
            }
        }
    }

    suspend fun setBluetoothAutoLogEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BT_AUTO_LOG_ENABLED] = enabled
        }
    }

    suspend fun setActiveTripStartMillis(millis: Long?) {
        context.dataStore.edit { prefs ->
            if (millis == null) prefs.remove(Keys.ACTIVE_TRIP_START_MILLIS)
            else prefs[Keys.ACTIVE_TRIP_START_MILLIS] = millis
        }
    }

    suspend fun setLastTripMinutes(minutes: Long?) {
        context.dataStore.edit { prefs ->
            if (minutes == null) prefs.remove(Keys.LAST_TRIP_MINUTES)
            else prefs[Keys.LAST_TRIP_MINUTES] = minutes
        }
    }

    suspend fun setEasyPassBalanceThb(balance: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EASY_PASS_BALANCE] = balance.coerceAtLeast(0.0)
        }
    }

    suspend fun setEasyPassLowAlertThb(threshold: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EASY_PASS_LOW_ALERT] = threshold.coerceAtLeast(0.0)
        }
    }

    suspend fun setPromptPayId(id: String) {
        context.dataStore.edit { prefs ->
            val digits = id.filter { it.isDigit() }.take(13)
            if (digits.isBlank()) prefs.remove(Keys.PROMPT_PAY_ID)
            else prefs[Keys.PROMPT_PAY_ID] = digits
        }
    }
}
