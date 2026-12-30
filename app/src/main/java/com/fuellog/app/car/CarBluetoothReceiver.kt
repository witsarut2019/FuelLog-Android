package com.fuellog.app.car

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fuellog.app.FuelLogApplication
import com.fuellog.app.MainActivity
import com.fuellog.app.R
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.widget.FuelLogWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Listens for paired Car Bluetooth connect/disconnect events to auto-detect driving trips
 * and prompt a 1-tap Fuel/EV quick-log notification when the engine turns off.
 */
class CarBluetoothReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != BluetoothDevice.ACTION_ACL_CONNECTED &&
            action != BluetoothDevice.ACTION_ACL_DISCONNECTED
        ) return

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val deviceAddress = device?.address ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? FuelLogApplication ?: return@launch
                val prefs = app.userPreferences
                val savedAddress = prefs.carBluetoothAddress.first() ?: return@launch
                if (!savedAddress.equals(deviceAddress, ignoreCase = true)) return@launch

                val now = System.currentTimeMillis()
                if (action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                    prefs.setActiveTripStartMillis(now)
                } else if (action == BluetoothDevice.ACTION_ACL_DISCONNECTED) {
                    val startMs = prefs.activeTripStartMillis.first()
                    prefs.setActiveTripStartMillis(null)
                    val durationMin = if (startMs != null && now > startMs) {
                        ((now - startMs) / 60_000L).coerceAtLeast(1L)
                    } else {
                        1L
                    }
                    prefs.setLastTripMinutes(durationMin)

                    val enabled = prefs.bluetoothAutoLogEnabled.first()
                    if (enabled) {
                        val carBtName = prefs.carBluetoothName.first().orEmpty().ifBlank { "My Car" }
                        val isTh = prefs.language.first() == AppLanguage.TH
                        postTripEndedAutoLogNotification(context, carBtName, durationMin, isTh)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "fuellog_car_trip_channel"
        private const val NOTIFICATION_ID = 4201

        @SuppressLint("MissingPermission")
        fun postTripEndedAutoLogNotification(
            context: Context,
            carBtName: String,
            durationMinutes: Long,
            isTh: Boolean
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                if (isTh) "ตรวจจับทริปจาก Bluetooth รถ" else "Car Bluetooth Trip Detection",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (isTh) {
                    "แจ้งเตือนบันทึกค่าน้ำมัน/ทางด่วนทันทีเมื่อดับเครื่องรถ"
                } else {
                    "Quick fuel/expense prompt when your car Bluetooth disconnects"
                }
            }
            nm.createNotificationChannel(channel)

            val openAddIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(FuelLogWidgetProvider.EXTRA_OPEN_ADD_FUEL, true)
            }
            val openAddPi = PendingIntent.getActivity(
                context,
                4202,
                openAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = if (isTh) {
                "🚗 ดับเครื่องแล้ว — บันทึกเติมน้ำมันไหม?"
            } else {
                "🚗 Engine Off — Log Fuel or Toll?"
            }
            val body = if (isTh) {
                "จบทริปจาก $carBtName ($durationMinutes นาที) แตะเพื่อบันทึก หรือสั่งด้วยเสียงจากนาฬิกา"
            } else {
                "Trip ended on $carBtName ($durationMinutes min). Tap to log or voice-reply from your watch."
            }

            val voiceReplyAction = WearQuickLogManager.buildVoiceQuickLogAction(context, isTh)

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_fuel)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openAddPi)
                .addAction(
                    R.drawable.ic_notification_fuel,
                    if (isTh) "⛽ บันทึกเลย" else "⛽ Quick Log",
                    openAddPi
                )
                .addAction(voiceReplyAction)
                .extend(
                    NotificationCompat.WearableExtender()
                        .addAction(voiceReplyAction)
                )

            runCatching {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            }
        }
    }
}
