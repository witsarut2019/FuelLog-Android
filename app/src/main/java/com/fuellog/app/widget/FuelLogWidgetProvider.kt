package com.fuellog.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.fuellog.app.MainActivity
import com.fuellog.app.R
import com.fuellog.app.data.local.FuelLogDatabase
import com.fuellog.app.data.local.UserPreferences
import com.fuellog.app.domain.FuelCalculator
import com.fuellog.app.domain.PeriodFilter
import com.fuellog.app.domain.PeriodMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Lightweight iOS-inspired Home Screen Widget displaying active vehicle, current month's spend,
 * avg consumption, and a 1-tap "+ เติมน้ำมัน" quick launch button.
 */
class FuelLogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD_FUEL = "com.fuellog.app.EXTRA_OPEN_ADD_FUEL"

        fun refreshAll(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, FuelLogWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, manager, ids)
                    }
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = FuelLogDatabase.getInstance(context)
            val prefs = UserPreferences(context)
            val vehicles = db.vehicleDao().observeAll().first()
            val selectedId = prefs.selectedVehicleId.first()
            val vehicle = vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()

            var titleText = "FuelLog"
            var spendText = "฿0"
            var effText = "—"

            if (vehicle != null) {
                titleText = vehicle.name
                val fuelEntries = db.fuelEntryDao().observeByVehicle(vehicle.id).first()
                val expenseEntries = db.expenseEntryDao().observeByVehicle(vehicle.id).first()
                val cal = java.util.Calendar.getInstance()
                val monthFilter = PeriodFilter(
                    mode = PeriodMode.MONTHLY,
                    year = cal.get(java.util.Calendar.YEAR),
                    month = cal.get(java.util.Calendar.MONTH)
                )
                val monthSpend = fuelEntries.filter { monthFilter.matches(it.timestamp) }.sumOf { it.totalCost } +
                    expenseEntries.filter { monthFilter.matches(it.timestamp) }.sumOf { it.amount }
                val summary = FuelCalculator.computeSummary(
                    vehicle = vehicle,
                    fuelEntries = fuelEntries,
                    expenseEntries = expenseEntries,
                    locale = Locale("th", "TH")
                )
                spendText = String.format(Locale.US, "฿%,.0f", monthSpend)
                val unit = if (vehicle.fuelType.isElectric) "กม./kWh" else "กม./ล."
                effText = summary.avgKmPerLiter?.let {
                    String.format(Locale.US, "%.1f %s", it, unit)
                } ?: "—"
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val addFuelIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ADD_FUEL, true)
            }
            val addFuelPi = PendingIntent.getActivity(
                context,
                1002,
                addFuelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_fuellog).apply {
                    setTextViewText(R.id.widget_vehicle_name, titleText)
                    setTextViewText(R.id.widget_month_spend, spendText)
                    setTextViewText(R.id.widget_efficiency, effText)
                    setOnClickPendingIntent(R.id.widget_root, openAppPi)
                    setOnClickPendingIntent(R.id.widget_add_btn, addFuelPi)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
