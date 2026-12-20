package com.fuellog.app

import android.app.Application
import com.fuellog.app.data.local.FuelLogDatabase
import com.fuellog.app.data.local.UserPreferences
import com.fuellog.app.data.repository.FuelLogRepository
import com.fuellog.app.notifications.FuelPriceAlertWorker
import com.fuellog.app.notifications.ReminderNotificationWorker

class FuelLogApplication : Application() {
    val database: FuelLogDatabase by lazy { FuelLogDatabase.getInstance(this) }
    val repository: FuelLogRepository by lazy {
        FuelLogRepository(
            database = database,
            vehicleDao = database.vehicleDao(),
            fuelEntryDao = database.fuelEntryDao(),
            expenseEntryDao = database.expenseEntryDao(),
            reminderDao = database.reminderDao(),
            carDocumentDao = database.carDocumentDao()
        )
    }
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationWorker.scheduleDailyCheck(this)
        FuelPriceAlertWorker.scheduleDailyCheck(this)
    }
}
