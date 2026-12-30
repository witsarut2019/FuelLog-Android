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
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.fuellog.app.MainActivity
import com.fuellog.app.R
import com.fuellog.app.widget.FuelLogWidgetProvider

/**
 * Manages Wear OS Smartwatch Companion notifications with inline RemoteInput voice/text quick-log
 * so drivers can speak "แก๊สโซฮอล์ 95 1000 บาท" directly from their watch or phone shade.
 */
object WearQuickLogManager {

    const val CHANNEL_ID = "fuellog_wear_companion_channel"
    const val NOTIFICATION_ID = 4301
    const val ACTION_WEAR_QUICK_LOG = "com.fuellog.app.action.WEAR_QUICK_LOG"
    const val KEY_VOICE_TEXT_REPLY = "key_voice_text_reply"
    const val EXTRA_OPEN_CAR_MODE = "extra_open_car_mode"

    fun buildVoiceQuickLogAction(context: Context, isTh: Boolean): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(KEY_VOICE_TEXT_REPLY)
            .setLabel(
                if (isTh) "พูดหรือพิมพ์ เช่น แก๊สโซฮอล์ 95 1000 บาท"
                else "Speak or type e.g. Gasohol 95 1000 baht"
            )
            .setChoices(
                if (isTh) {
                    arrayOf("แก๊สโซฮอล์ 95 1000 บาท", "แก๊สโซฮอล์ 95 500 บาท", "ดีเซล 1000 บาท", "ชาร์จไฟ 300 บาท")
                } else {
                    arrayOf("Gasohol 95 1000 baht", "Gasohol 95 500 baht", "Diesel 1000 baht", "Charge EV 300 baht")
                }
            )
            .build()

        // Explicit internal component Intent (non-exported receiver) as required for RemoteInput FLAG_MUTABLE
        val replyIntent = Intent(context, WearQuickLogReceiver::class.java).apply {
            action = ACTION_WEAR_QUICK_LOG
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPi = PendingIntent.getBroadcast(context, 4302, replyIntent, flags)

        return NotificationCompat.Action.Builder(
            R.drawable.ic_notification_fuel,
            if (isTh) "⌚ สั่งบันทึกด้วยเสียง" else "⌚ Voice Quick-Log",
            replyPi
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun postWearCompanionCard(
        context: Context,
        vehicleName: String,
        summaryLine: String,
        maintenanceLine: String?,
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
            if (isTh) "FuelLog นาฬิกา (Wear OS)" else "FuelLog Smartwatch (Wear OS)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = if (isTh) {
                "การ์ดบันทึกเติมน้ำมันด้วยเสียงสำหรับนาฬิกา Wear OS"
            } else {
                "Quick voice-log card for Wear OS smartwatches"
            }
        }
        nm.createNotificationChannel(channel)

        val openCarModeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CAR_MODE, true)
        }
        val openCarModePi = PendingIntent.getActivity(
            context,
            4303,
            openCarModeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAddIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FuelLogWidgetProvider.EXTRA_OPEN_ADD_FUEL, true)
        }
        val openAddPi = PendingIntent.getActivity(
            context,
            4304,
            openAddIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceAction = buildVoiceQuickLogAction(context, isTh)
        val openCarAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification_fuel,
            if (isTh) "🚗 เปิด Car Mode" else "🚗 Car Mode",
            openCarModePi
        ).build()

        val fullBody = buildString {
            append(summaryLine)
            if (!maintenanceLine.isNullOrBlank()) {
                append("\n")
                append(maintenanceLine)
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fuel)
            .setContentTitle("⌚ FuelLog • $vehicleName")
            .setContentText(summaryLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setContentIntent(openAddPi)
            .setOnlyAlertOnce(true)
            .addAction(voiceAction)
            .addAction(openCarAction)
            .extend(
                NotificationCompat.WearableExtender()
                    .addAction(voiceAction)
                    .addAction(openCarAction)
            )
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }.isSuccess
    }
}
