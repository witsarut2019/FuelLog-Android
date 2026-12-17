package com.fuellog.app.domain

import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class ReminderEvaluatorTest {

    @Test
    fun `evaluates overdue, due soon, upcoming, and completed statuses accurately`() {
        val now = 1_760_000_000_000L
        val day = TimeUnit.DAYS.toMillis(1)

        val overdueDate = ReminderEntry(
            vehicleId = 1,
            title = "Tax & PRB",
            type = ReminderType.TAX_PRB,
            dueDateMillis = now - 3 * day
        )
        assertEquals(ReminderStatus.OVERDUE, ReminderEvaluator.evaluate(overdueDate, 20_000.0, now).status)

        val dueSoonKm = ReminderEntry(
            vehicleId = 1,
            title = "Oil Change",
            type = ReminderType.OIL_CHANGE,
            dueOdometerKm = 20_300.0
        )
        assertEquals(ReminderStatus.DUE_SOON, ReminderEvaluator.evaluate(dueSoonKm, 20_000.0, now).status)

        val upcoming = ReminderEntry(
            vehicleId = 1,
            title = "Insurance",
            type = ReminderType.INSURANCE,
            dueDateMillis = now + 60 * day
        )
        assertEquals(ReminderStatus.UPCOMING, ReminderEvaluator.evaluate(upcoming, 20_000.0, now).status)

        val done = overdueDate.copy(isCompleted = true)
        assertEquals(ReminderStatus.COMPLETED, ReminderEvaluator.evaluate(done, 20_000.0, now).status)
    }

    @Test
    fun `buildNextRecurring schedules next date and odometer cleanly`() {
        val now = 1_760_000_000_000L
        val base = ReminderEntry(
            id = 5,
            vehicleId = 1,
            title = "Service Check",
            type = ReminderType.SERVICE_CHECK,
            dueDateMillis = now,
            dueOdometerKm = 30_000.0,
            repeatMonths = 6,
            repeatKm = 10_000.0
        )

        val next = ReminderEvaluator.buildNextRecurring(base, currentOdometerKm = 30_250.0, nowMillis = now)
        assertNotNull(next)
        assertEquals(0L, next!!.id)
        assertEquals(40_250.0, next.dueOdometerKm!!, 0.01)
        assertNotNull(next.dueDateMillis)
        assertEquals(false, next.isCompleted)

        val nonRecurring = base.copy(repeatMonths = null, repeatKm = null)
        assertNull(ReminderEvaluator.buildNextRecurring(nonRecurring, 30_250.0, now))
    }
}
