package com.fuellog.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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

class UserPreferences(private val context: Context) {

    private object Keys {
        val SELECTED_VEHICLE_ID = longPreferencesKey("selected_vehicle_id")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val selectedVehicleId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_VEHICLE_ID]
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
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
}
