package com.fuellog.app.domain

import com.fuellog.app.data.model.ReminderEntry
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class ReminderStatus {
    OVERDUE,
    DUE_SOON,
    UPCOMING,
    COMPLETED
}

data class EvaluatedReminder(
    val entry: ReminderEntry,
    val status: ReminderStatus,
    val daysRemaining: Long?,
    val kmRemaining: Double?
)

object ReminderEvaluator {
    const val DUE_SOON_DAYS = 14L
    const val DUE_SOON_KM = 500.0

    fun evaluate(
        reminder: ReminderEntry,
        currentOdometerKm: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): EvaluatedReminder {
        val daysRem = reminder.dueDateMillis?.let { due ->
            val diffMs = due - nowMillis
            if (diffMs >= 0) {
                (diffMs + TimeUnit.DAYS.toMillis(1) - 1) / TimeUnit.DAYS.toMillis(1)
            } else {
                diffMs / TimeUnit.DAYS.toMillis(1)
            }
        }

        val kmRem = reminder.dueOdometerKm?.let { dueKm ->
            dueKm - currentOdometerKm
        }

        if (reminder.isCompleted) {
            return EvaluatedReminder(reminder, ReminderStatus.COMPLETED, daysRem, kmRem)
        }

        val isOverdue = (daysRem != null && daysRem < 0L) || (kmRem != null && kmRem <= 0.0)
        val isDueSoon = (daysRem != null && daysRem <= DUE_SOON_DAYS) || (kmRem != null && kmRem <= DUE_SOON_KM)

        val status = when {
            isOverdue -> ReminderStatus.OVERDUE
            isDueSoon -> ReminderStatus.DUE_SOON
            else -> ReminderStatus.UPCOMING
        }

        return EvaluatedReminder(
            entry = reminder,
            status = status,
            daysRemaining = daysRem,
            kmRemaining = kmRem
        )
    }

    /**
     * When a recurring reminder is marked complete, creates the next scheduled instance.
     */
    fun buildNextRecurring(
        completed: ReminderEntry,
        currentOdometerKm: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): ReminderEntry? {
        if (completed.repeatMonths == null && completed.repeatKm == null) return null

        val nextDate = completed.repeatMonths?.let { months ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = completed.dueDateMillis?.coerceAtLeast(nowMillis) ?: nowMillis
                add(Calendar.MONTH, months)
            }
            cal.timeInMillis
        }

        val nextKm = completed.repeatKm?.let { kmInterval ->
            val base = maxOf(currentOdometerKm, completed.dueOdometerKm ?: 0.0)
            base + kmInterval
        }

        return completed.copy(
            id = 0L,
            dueDateMillis = nextDate,
            dueOdometerKm = nextKm,
            isCompleted = false,
            createdAt = nowMillis
        )
    }
}
