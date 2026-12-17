package com.fuellog.app.notifications

import android.Manifest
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
import com.fuellog.app.domain.ReminderEvaluator
import com.fuellog.app.domain.ReminderStatus
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ReminderNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val db = FuelLogDatabase.getInstance(applicationContext)
        val language = UserPreferences(applicationContext).language.first()
        val activeReminders = db.reminderDao().getAllActive()
        if (activeReminders.isEmpty()) return Result.success()

        ensureChannel(applicationContext, language)

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        activeReminders.forEach { reminder ->
            val vehicle = db.vehicleDao().getById(reminder.vehicleId) ?: return@forEach
            val latestOdo = maxOf(
                vehicle.initialOdometerKm,
                db.fuelEntryDao().getLatestOdometer(vehicle.id) ?: 0.0
            )
            val evaluated = ReminderEvaluator.evaluate(reminder, latestOdo)
            if (evaluated.status == ReminderStatus.OVERDUE || evaluated.status == ReminderStatus.DUE_SOON) {
                val title = if (language == AppLanguage.TH) {
                    val prefix = if (evaluated.status == ReminderStatus.OVERDUE) "เลยกำหนด" else "ใกล้ถึงกำหนด"
                    "$prefix: ${reminder.title} (${vehicle.name})"
                } else {
                    val prefix = if (evaluated.status == ReminderStatus.OVERDUE) "Overdue" else "Due soon"
                    "$prefix: ${reminder.title} (${vehicle.name})"
                }

                val detailParts = buildList {
                    evaluated.daysRemaining?.let { days ->
                        add(
                            if (language == AppLanguage.TH) {
                                if (days < 0) "เลยมา ${-days} วัน" else "อีก $days วัน"
                            } else {
                                if (days < 0) "${-days} days overdue" else "in $days days"
                            }
                        )
                    }
                    evaluated.kmRemaining?.let { km ->
                        val rounded = km.toInt()
                        add(
                            if (language == AppLanguage.TH) {
                                if (rounded <= 0) "เลยมา ${-rounded} กม." else "อีก $rounded กม."
                            } else {
                                if (rounded <= 0) "${-rounded} km overdue" else "in $rounded km"
                            }
                        )
                    }
                }

                val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(title)
                    .setContentText(detailParts.joinToString(" • "))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

                notificationManager.notify((1000 + reminder.id).toInt(), notification)
            }
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "fuellog_reminders"
        private const val WORK_NAME = "fuellog_daily_reminder_check"

        fun scheduleDailyCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderNotificationWorker>(
                24,
                TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        private fun ensureChannel(context: Context, language: AppLanguage) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val name = if (language == AppLanguage.TH) "แจ้งเตือนดูแลรถ / พ.ร.บ." else "Vehicle Reminders"
                val desc = if (language == AppLanguage.TH) {
                    "แจ้งเตือนเมื่อใกล้ถึงกำหนดเช็กระยะ เปลี่ยนน้ำมันเครื่อง ต่อภาษี และ พ.ร.บ."
                } else {
                    "Notifications for upcoming service, oil change, tax, and insurance renewals."
                }
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    name,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = desc
                }
                val manager = context.getSystemService(NotificationManager::class.java)
                manager?.createNotificationChannel(channel)
            }
        }
    }
}
