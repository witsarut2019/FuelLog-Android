package com.fuellog.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fuellog.app.MainActivity
import com.fuellog.app.R
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.local.FuelLogDatabase
import com.fuellog.app.data.local.UserPreferences
import com.fuellog.app.domain.ThaiFuelPriceService
import kotlinx.coroutines.flow.first
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Periodic background worker that checks Bangchak's live Thai fuel price feed for tomorrow's
 * price changes and sends a notification when fuel prices are going up or down tomorrow.
 */
class FuelPriceAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferences(applicationContext)
        if (!prefs.priceAlertEnabled.first()) return Result.success()
        checkAndNotify(applicationContext, forceNotifyIfUnchanged = false)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "fuellog_fuel_price_alert"
        private const val CHANNEL_ID = "fuellog_price_alerts"
        private const val NOTIFICATION_ID = 4201

        fun scheduleDailyCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<FuelPriceAlertWorker>(
                12, TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        suspend fun checkAndNotify(context: Context, forceNotifyIfUnchanged: Boolean = false): String {
            val prefs = UserPreferences(context)
            val isTh = prefs.language.first() == AppLanguage.TH
            val db = FuelLogDatabase.getInstance(context)
            val vehicles = db.vehicleDao().observeAll().first()
            val selectedId = prefs.selectedVehicleId.first()
            val activeVehicle = vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()

            val board = ThaiFuelPriceService.fetchPrices(forceRefresh = true)
            val changedItems = board.items.filter { abs(it.diffTomorrow) > 0.001 }

            val targetItem = activeVehicle?.let { v ->
                if (!v.fuelType.isElectric) {
                    val targetPrice = ThaiFuelPriceService.priceForFuelType(board, v.fuelType)
                    board.items.firstOrNull { abs(it.priceToday - (targetPrice ?: -1.0)) < 0.005 }
                } else null
            }

            val featured = targetItem?.takeIf { abs(it.diffTomorrow) > 0.001 }
                ?: changedItems.firstOrNull()
                ?: targetItem
                ?: board.items.firstOrNull()
                ?: return if (isTh) "ไม่พบข้อมูลราคาน้ำมัน" else "No fuel price data"

            if (changedItems.isEmpty() && !forceNotifyIfUnchanged) {
                return if (isTh) "พรุ่งนี้ราคาน้ำมันคงที่" else "Fuel prices unchanged tomorrow"
            }

            val isUp = featured.diffTomorrow > 0.001
            val isDown = featured.diffTomorrow < -0.001
            val title = when {
                isUp -> if (isTh) {
                    String.format(Locale.US, "⛽ พรุ่งนี้ %s ขึ้น +%.2f ฿/ล.!", featured.oilName, featured.diffTomorrow)
                } else {
                    String.format(Locale.US, "⛽ %s UP +%.2f tomorrow!", featured.oilName, featured.diffTomorrow)
                }
                isDown -> if (isTh) {
                    String.format(Locale.US, "⛽ พรุ่งนี้ %s ลง %.2f ฿/ล.", featured.oilName, featured.diffTomorrow)
                } else {
                    String.format(Locale.US, "⛽ %s DOWN %.2f tomorrow", featured.oilName, featured.diffTomorrow)
                }
                else -> if (isTh) {
                    String.format(Locale.US, "⛽ %s วันนี้ ฿%.2f/ล. (พรุ่งนี้คงที่)", featured.oilName, featured.priceToday)
                } else {
                    String.format(Locale.US, "⛽ %s today ฿%.2f/L (unchanged)", featured.oilName, featured.priceToday)
                }
            }

            val body = when {
                isUp -> if (isTh) {
                    String.format(Locale.US, "ราคาพรุ่งนี้เป็น ฿%.2f/ล. แนะนำเติมน้ำมันวันนี้ก่อน 05:00 น.", featured.priceTomorrow)
                } else {
                    String.format(Locale.US, "Tomorrow ฿%.2f/L — consider refilling today before 05:00.", featured.priceTomorrow)
                }
                isDown -> if (isTh) {
                    String.format(Locale.US, "ราคาพรุ่งนี้ลดลงเหลือ ฿%.2f/ล. (มีผล 05:00 น.)", featured.priceTomorrow)
                } else {
                    String.format(Locale.US, "Tomorrow drops to ฿%.2f/L (effective 05:00).", featured.priceTomorrow)
                }
                else -> if (isTh) {
                    "ระบบแจ้งเตือนราคาน้ำมันพร้อมทำงานอัตโนมัติทุกวัน"
                } else {
                    "Daily automatic fuel price change alerts are active."
                }
            }

            postNotification(context, title, body, isTh)
            return title
        }

        private fun postNotification(context: Context, title: String, body: String, isTh: Boolean) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    if (isTh) "แจ้งเตือนราคาน้ำมันขึ้น/ลง" else "Fuel Price Change Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()

            runCatching { nm.notify(NOTIFICATION_ID, notification) }
        }
    }
}
