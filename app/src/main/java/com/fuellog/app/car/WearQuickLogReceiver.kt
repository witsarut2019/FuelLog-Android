package com.fuellog.app.car

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.fuellog.app.FuelLogApplication
import com.fuellog.app.R
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.domain.ThaiFuelPriceService
import com.fuellog.app.widget.FuelLogWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Receives voice/text quick-log replies from Wear OS smartwatch or Android notification shade,
 * parses them with VoiceFuelCommandParser, saves directly to Room DB, and confirms on the watch.
 */
class WearQuickLogReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != WearQuickLogManager.ACTION_WEAR_QUICK_LOG) return
        val remoteResults = RemoteInput.getResultsFromIntent(intent) ?: return
        val spokenText = remoteResults.getCharSequence(WearQuickLogManager.KEY_VOICE_TEXT_REPLY)
            ?.toString()
            ?.trim()
            ?.take(200)
            ?: return
        if (spokenText.isBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? FuelLogApplication ?: return@launch
                val isTh = app.userPreferences.language.first() == AppLanguage.TH
                val parsed = VoiceFuelCommandParser.parse(spokenText)
                val vehicles = app.repository.observeVehicles().first()
                val selectedId = app.userPreferences.selectedVehicleId.first()
                val vehicle = vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()

                if (vehicle == null || !parsed.hasActionableAmount) {
                    val failMsg = if (isTh) {
                        "ไม่พบจำนวนเงินหรือลิตรจาก \"$spokenText\""
                    } else {
                        "Could not detect cost or liters from \"$spokenText\""
                    }
                    postConfirmation(context, failMsg, isTh)
                    return@launch
                }

                val existingLogs = app.repository.observeFuelEntries(vehicle.id).first()
                val latestOdo = existingLogs.maxOfOrNull { it.odometerKm } ?: vehicle.initialOdometerKm
                val fuelType = parsed.fuelType ?: vehicle.fuelType

                val board = ThaiFuelPriceService.fetchPrices(forceRefresh = false)
                val defaultUnitPrice = if (fuelType.isElectric) {
                    7.5
                } else {
                    ThaiFuelPriceService.priceForFuelType(board, fuelType) ?: 35.85
                }

                val totalCost: Double
                val liters: Double
                val pricePerLiter: Double
                when {
                    parsed.totalCostThb != null && parsed.litersOrKwh != null -> {
                        totalCost = parsed.totalCostThb
                        liters = parsed.litersOrKwh
                        pricePerLiter = (totalCost / liters).coerceAtLeast(0.01)
                    }
                    parsed.totalCostThb != null -> {
                        totalCost = parsed.totalCostThb
                        pricePerLiter = defaultUnitPrice
                        liters = (totalCost / pricePerLiter).coerceAtLeast(0.01)
                    }
                    else -> {
                        liters = parsed.litersOrKwh ?: 1.0
                        pricePerLiter = defaultUnitPrice
                        totalCost = liters * pricePerLiter
                    }
                }

                val entry = FuelEntry(
                    vehicleId = vehicle.id,
                    timestamp = System.currentTimeMillis(),
                    odometerKm = parsed.odometerKm ?: latestOdo,
                    liters = liters,
                    pricePerLiter = pricePerLiter,
                    totalCost = totalCost,
                    fuelType = fuelType,
                    isFullTank = true,
                    stationName = parsed.stationName.orEmpty(),
                    notes = if (isTh) "บันทึกผ่านเสียง/นาฬิกา: $spokenText" else "Watch/Voice log: $spokenText"
                )
                app.repository.saveFuelEntry(entry)
                FuelLogWidgetProvider.refreshAll(context)

                val unitLabel = if (fuelType.isElectric) "kWh" else if (isTh) "ล." else "L"
                val okMsg = if (isTh) {
                    String.format(Locale.US, "✅ บันทึกแล้ว (%s): ฿%,.0f (%.1f %s)", vehicle.name, totalCost, liters, unitLabel)
                } else {
                    String.format(Locale.US, "✅ Saved (%s): ฿%,.0f (%.1f %s)", vehicle.name, totalCost, liters, unitLabel)
                }
                postConfirmation(context, okMsg, isTh)
            } finally {
                pendingResult.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun postConfirmation(context: Context, message: String, isTh: Boolean) {
        val notification = NotificationCompat.Builder(context, WearQuickLogManager.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fuel)
            .setContentTitle(if (isTh) "FuelLog • บันทึกด่วน" else "FuelLog • Quick Log")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(WearQuickLogManager.NOTIFICATION_ID, notification)
        }
    }
}
