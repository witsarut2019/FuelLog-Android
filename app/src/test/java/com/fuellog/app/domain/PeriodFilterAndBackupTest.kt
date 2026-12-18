package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.ReminderType
import com.fuellog.app.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PeriodFilterAndBackupTest {

    @Test
    fun `PeriodFilter monthly and yearly step and match accurately`() {
        val filter = PeriodFilter(mode = PeriodMode.MONTHLY, year = 2026, month = Calendar.JANUARY)
        val prev = filter.stepPrevious()
        assertEquals(2025, prev.year)
        assertEquals(Calendar.DECEMBER, prev.month)

        val next = prev.stepNext()
        assertEquals(2026, next.year)
        assertEquals(Calendar.JANUARY, next.month)

        val jan15 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 15, 12, 0, 0)
        }.timeInMillis
        val feb15 = Calendar.getInstance().apply {
            set(2026, Calendar.FEBRUARY, 15, 12, 0, 0)
        }.timeInMillis

        assertTrue(filter.matches(jan15))
        assertFalse(filter.matches(feb15))

        val yearly = PeriodFilter(mode = PeriodMode.YEARLY, year = 2026)
        assertTrue(yearly.matches(jan15))
        assertTrue(yearly.matches(feb15))
    }

    @Test
    fun `FuelioCsvConverter preserves latitude longitude and EV fuel type on round-trip`() {
        val evVehicle = Vehicle(
            id = 1L,
            name = "BYD Seal",
            brand = "byd",
            modelKey = "byd_seal",
            fuelType = FuelType.EV,
            tankCapacityLiters = 82.5
        )
        val entries = listOf(
            FuelEntry(
                id = 1L,
                vehicleId = 1L,
                timestamp = 1_734_500_000_000L,
                odometerKm = 12_345.0,
                liters = 45.5,
                pricePerLiter = 7.5,
                totalCost = 341.25,
                fuelType = FuelType.EV,
                isFullTank = true,
                stationName = "PTT EV Station PluZ",
                latitude = 13.756312,
                longitude = 100.501765
            )
        )
        val computed = FuelCalculator.computeFuelLogs(entries)
        val csv = FuelioCsvConverter.exportVehicleToCsv(evVehicle, computed, emptyList())
        val imported = FuelioCsvConverter.importFromCsv(csv)

        assertNotNull(imported)
        assertEquals(1, imported.fuelEntries.size)
        val roundTripped = imported.fuelEntries.first()
        assertEquals(FuelType.EV, roundTripped.fuelType)
        assertEquals(13.756312, roundTripped.latitude!!, 0.00001)
        assertEquals(100.501765, roundTripped.longitude!!, 0.00001)
    }

    @Test
    fun `FullBackupManager round-trips multi-vehicle backup cleanly`() {
        val v1 = Vehicle(id = 1L, name = "Honda Civic", brand = "honda", modelKey = "honda_civic", fuelType = FuelType.GASOHOL_95)
        val f1 = FuelEntry(id = 10L, vehicleId = 1L, timestamp = 1_734_000_000_000L, odometerKm = 20_000.0, liters = 35.0, pricePerLiter = 35.5, totalCost = 1242.5, stationName = "PTT", latitude = 13.75, longitude = 100.50)
        val e1 = ExpenseEntry(id = 20L, vehicleId = 1L, timestamp = 1_734_100_000_000L, title = "Easy Pass", category = ExpenseCategory.TOLL, amount = 500.0, vendor = "EXAT")
        val r1 = ReminderEntry(id = 30L, vehicleId = 1L, title = "ต่อ พ.ร.บ.", type = ReminderType.TAX_PRB, dueDateMillis = 1_760_000_000_000L)

        val json = FullBackupManager.exportToJson(listOf(VehicleBackupBundle(v1, listOf(f1), listOf(e1), listOf(r1))))
        val restored = FullBackupManager.importFromJson(json)

        assertNotNull(restored)
        assertEquals(1, restored!!.bundles.size)
        val b = restored.bundles.first()
        assertEquals("Honda Civic", b.vehicle.name)
        assertEquals(1, b.fuelEntries.size)
        assertEquals(13.75, b.fuelEntries.first().latitude!!, 0.0001)
        assertEquals(1, b.expenseEntries.size)
        assertEquals(ExpenseCategory.TOLL, b.expenseEntries.first().category)
        assertEquals(1, b.reminders.size)
        assertEquals("ต่อ พ.ร.บ.", b.reminders.first().title)
    }
}
