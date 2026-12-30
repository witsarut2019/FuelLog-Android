package com.fuellog.app.car

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fuellog.app.MainActivity
import com.fuellog.app.R
import java.util.Locale
import kotlin.math.ceil

data class LiveEvChargeState(
    val vehicleName: String,
    val startSocPct: Int,
    val currentSocPct: Int,
    val targetSocPct: Int,
    val kwhAdded: Double,
    val estimatedCostThb: Double,
    val remainingMinutes: Int,
    val powerKw: Double
)

/**
 * Feature 16: Live EV Charging Ongoing Lockscreen / Status Bar Progress Notification.
 * Displays real-time SoC %, remaining time, added kWh, and live cost on the lockscreen.
 */
object EvLiveChargingManager {

    const val CHANNEL_ID = "fuellog_ev_live_charging_channel"
    const val NOTIFICATION_ID = 4501

    fun computeLiveState(
        vehicleName: String,
        startSocPct: Int,
        targetSocPct: Int,
        batteryKwh: Double,
        powerKw: Double,
        tariffPerKwh: Double,
        elapsedSeconds: Long
    ): LiveEvChargeState {
        val safeBattery = batteryKwh.coerceAtLeast(10.0)
        val safePower = powerKw.coerceAtLeast(2.0)
        val safeTarget = targetSocPct.coerceIn(startSocPct + 1, 100)
        val hours = elapsedSeconds.coerceAtLeast(0L) / 3600.0
        val maxKwhToTarget = safeBattery * ((safeTarget - startSocPct) / 100.0)
        val kwhAdded = (safePower * hours).coerceIn(0.0, maxKwhToTarget)
        val pctGained = ((kwhAdded / safeBattery) * 100.0).toInt()
        val currentSoc = (startSocPct + pctGained).coerceIn(startSocPct, safeTarget)
        val remainingKwh = (maxKwhToTarget - kwhAdded).coerceAtLeast(0.0)
        val remainingMin = ceil((remainingKwh / safePower) * 60.0).toInt()
        val cost = kwhAdded * tariffPerKwh.coerceAtLeast(0.0)

        return LiveEvChargeState(
            vehicleName = vehicleName,
            startSocPct = startSocPct,
            currentSocPct = currentSoc,
            targetSocPct = safeTarget,
            kwhAdded = kwhAdded,
            estimatedCostThb = cost,
            remainingMinutes = remainingMin,
            powerKw = safePower
        )
    }

    @SuppressLint("MissingPermission")
    fun postOrUpdateNotification(
        context: Context,
        state: LiveEvChargeState,
        isTh: Boolean
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        val channel = NotificationChannel(
            CHANNEL_ID,
            if (isTh) "สถานะการชาร์จ EV แบบเรียลไทม์" else "Live EV Charging Progress",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = if (isTh) {
                "แสดงเปอร์เซ็นต์แบต เวลาที่เหลือ และค่าไฟสะสมบนหน้าจอล็อก"
            } else {
                "Live SoC %, remaining time, and charging cost on lockscreen"
            }
        }
        nm.createNotificationChannel(channel)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            4502,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val done = state.currentSocPct >= state.targetSocPct
        val title = if (done) {
            if (isTh) "⚡ ชาร์จเต็มเป้าแล้ว! ${state.vehicleName} (${state.currentSocPct}%)"
            else "⚡ Target Reached! ${state.vehicleName} (${state.currentSocPct}%)"
        } else {
            if (isTh) "⚡ กำลังชาร์จ ${state.vehicleName} • ${state.currentSocPct}% → ${state.targetSocPct}%"
            else "⚡ Charging ${state.vehicleName} • ${state.currentSocPct}% → ${state.targetSocPct}%"
        }
        val detail = if (isTh) {
            String.format(
                Locale.US,
                "+%.1f kWh • ฿%,.0f • เหลือ ~%d นาที (%.0f kW)",
                state.kwhAdded,
                state.estimatedCostThb,
                state.remainingMinutes,
                state.powerKw
            )
        } else {
            String.format(
                Locale.US,
                "+%.1f kWh • ฿%,.0f • ~%d min left (%.0f kW)",
                state.kwhAdded,
                state.estimatedCostThb,
                state.remainingMinutes,
                state.powerKw
            )
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fuel)
            .setContentTitle(title)
            .setContentText(detail)
            .setOngoing(!done)
            .setOnlyAlertOnce(true)
            .setProgress(100, state.currentSocPct, false)
            .setContentIntent(openPi)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notif)
        }.isSuccess
    }

    fun cancelNotification(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }
}
