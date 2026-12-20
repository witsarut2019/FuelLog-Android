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
}
