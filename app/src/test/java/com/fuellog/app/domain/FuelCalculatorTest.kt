package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelCalculatorTest {

    @Test
    fun `full to full fill-ups compute exact km per liter and cost per km`() {
        val entries = listOf(
            FuelEntry(id = 1, vehicleId = 1, timestamp = 1000L, odometerKm = 10_000.0, liters = 40.0, pricePerLiter = 35.0, totalCost = 1400.0, isFullTank = true),
            FuelEntry(id = 2, vehicleId = 1, timestamp = 2000L, odometerKm = 10_600.0, liters = 40.0, pricePerLiter = 36.0, totalCost = 1440.0, isFullTank = true)
        )

        val result = FuelCalculator.computeFuelLogs(entries)
        assertEquals(2, result.size)

        // Newest first
        val latest = result[0]
        assertEquals(2L, latest.entry.id)
        assertEquals(600.0, latest.deltaKmFromPrev!!, 0.001)
        assertEquals(15.0, latest.kmPerLiter!!, 0.001)
        assertEquals(6.6667, latest.litersPer100Km!!, 0.01)
        assertEquals(2.40, latest.costPerKm!!, 0.001)
        assertFalse(latest.isPartialPending)

        // Baseline first full tank has no consumption yet
        val first = result[1]
        assertNull(first.kmPerLiter)
    }

    @Test
    fun `partial fill-up accumulates liters until next full tank`() {
        val entries = listOf(
            FuelEntry(id = 1, vehicleId = 1, timestamp = 1000L, odometerKm = 20_000.0, liters = 35.0, pricePerLiter = 35.0, totalCost = 1225.0, isFullTank = true),
            FuelEntry(id = 2, vehicleId = 1, timestamp = 2000L, odometerKm = 20_300.0, liters = 20.0, pricePerLiter = 36.0, totalCost = 720.0, isFullTank = false),
            FuelEntry(id = 3, vehicleId = 1, timestamp = 3000L, odometerKm = 20_750.0, liters = 30.0, pricePerLiter = 36.0, totalCost = 1080.0, isFullTank = true)
        )

        val result = FuelCalculator.computeFuelLogs(entries)

        val latest = result[0]
        assertEquals(3L, latest.entry.id)
        // Span = 20,750 - 20,000 = 750 km; accumulated liters = 20 + 30 = 50 L => 15.0 km/L
        assertEquals(15.0, latest.kmPerLiter!!, 0.001)
        // Accumulated cost = 720 + 1080 = 1800 => 2.40 THB/km
        assertEquals(2.40, latest.costPerKm!!, 0.001)

        val partial = result[1]
        assertEquals(2L, partial.entry.id)
        assertNull(partial.kmPerLiter)
        assertTrue(partial.isPartialPending)
    }

    @Test
    fun `missed previous flag resets baseline without skewed consumption`() {
        val entries = listOf(
            FuelEntry(id = 1, vehicleId = 1, timestamp = 1000L, odometerKm = 30_000.0, liters = 40.0, pricePerLiter = 35.0, totalCost = 1400.0, isFullTank = true),
            FuelEntry(id = 2, vehicleId = 1, timestamp = 2000L, odometerKm = 31_500.0, liters = 38.0, pricePerLiter = 35.0, totalCost = 1330.0, isFullTank = true, isMissedPrevious = true),
            FuelEntry(id = 3, vehicleId = 1, timestamp = 3000L, odometerKm = 32_100.0, liters = 40.0, pricePerLiter = 35.0, totalCost = 1400.0, isFullTank = true)
        )

        val result = FuelCalculator.computeFuelLogs(entries)

        // Entry 2 had missed previous => null consumption
        val missed = result.first { it.entry.id == 2L }
        assertNull(missed.kmPerLiter)

        // Entry 3 calculates cleanly from Entry 2 (600 km / 40 L = 15 km/L)
        val afterMissed = result.first { it.entry.id == 3L }
        assertNotNull(afterMissed.kmPerLiter)
        assertEquals(15.0, afterMissed.kmPerLiter!!, 0.001)
    }

    @Test
    fun `computeSummary aggregates fuel and other expenses accurately`() {
        val vehicle = Vehicle(id = 1, name = "Civic", initialOdometerKm = 10_000.0)
        val fuels = listOf(
            FuelEntry(id = 1, vehicleId = 1, timestamp = 1000L, odometerKm = 10_000.0, liters = 35.0, pricePerLiter = 36.0, totalCost = 1260.0, isFullTank = true),
            FuelEntry(id = 2, vehicleId = 1, timestamp = 2000L, odometerKm = 10_500.0, liters = 31.25, pricePerLiter = 36.0, totalCost = 1125.0, isFullTank = true)
        )
        val expenses = listOf(
            ExpenseEntry(id = 1, vehicleId = 1, timestamp = 1500L, title = "Oil change", category = ExpenseCategory.MAINTENANCE, amount = 3000.0),
            ExpenseEntry(id = 2, vehicleId = 1, timestamp = 1800L, title = "Car wash", category = ExpenseCategory.CAR_WASH, amount = 1000.0)
        )

        val summary = FuelCalculator.computeSummary(vehicle, fuels, expenses)

        assertEquals(2385.0, summary.totalFuelCost, 0.01)
        assertEquals(4000.0, summary.totalOtherExpenses, 0.01)
        assertEquals(6385.0, summary.grandTotalCost, 0.01)
        assertEquals(500.0, summary.totalDistanceKm, 0.01)
        assertEquals(16.0, summary.avgKmPerLiter!!, 0.01)
        assertEquals(2, summary.expenseByCategory.size)
        assertEquals(ExpenseCategory.MAINTENANCE, summary.expenseByCategory[0].category)
        assertEquals(0.75f, summary.expenseByCategory[0].share, 0.001f)
    }
}
