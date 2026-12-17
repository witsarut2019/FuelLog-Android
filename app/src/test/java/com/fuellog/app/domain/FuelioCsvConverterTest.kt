package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelioCsvConverterTest {

    @Test
    fun `export and re-import Fuelio CSV preserves vehicle, fuel logs, and expenses`() {
        val vehicle = Vehicle(
            id = 1,
            name = "Honda Civic RS",
            makeModel = "Honda Civic",
            licensePlate = "กข 4521",
            year = 2023,
            fuelType = FuelType.GASOHOL_95,
            tankCapacityLiters = 47.0,
            notes = "Daily car, Bangkok"
        )
        val fuelEntries = listOf(
            FuelEntry(
                id = 1,
                vehicleId = 1,
                timestamp = 1_760_000_000_000L,
                odometerKm = 24_000.0,
                liters = 38.5,
                pricePerLiter = 36.85,
                totalCost = 1418.73,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "PTT Station",
                notes = "First fill, highway"
            ),
            FuelEntry(
                id = 2,
                vehicleId = 1,
                timestamp = 1_761_000_000_000L,
                odometerKm = 24_580.0,
                liters = 36.0,
                pricePerLiter = 36.50,
                totalCost = 1314.0,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = false,
                isMissedPrevious = true,
                stationName = "Bangchak",
                notes = "Partial fill"
            )
        )
        val expenses = listOf(
            ExpenseEntry(
                id = 1,
                vehicleId = 1,
                timestamp = 1_760_500_000_000L,
                title = "Oil Change 25k",
                category = ExpenseCategory.MAINTENANCE,
                amount = 3450.0,
                odometerKm = 24_300.0,
                vendor = "Honda Service",
                notes = "Synthetic oil"
            )
        )

        val computed = FuelCalculator.computeFuelLogs(fuelEntries)
        val csv = FuelioCsvConverter.exportVehicleToCsv(vehicle, computed, expenses)

        assertTrue(csv.contains("## Vehicle"))
        assertTrue(csv.contains("## Log"))
        assertTrue(csv.contains("## CostCategories"))
        assertTrue(csv.contains("## Costs"))

        val imported = FuelioCsvConverter.importFromCsv(csv)
        assertEquals("Honda Civic RS", imported.vehicle.name)
        assertEquals("กข 4521", imported.vehicle.licensePlate)
        assertEquals(2023, imported.vehicle.year)
        assertEquals(FuelType.GASOHOL_95, imported.vehicle.fuelType)
        assertEquals(47.0, imported.vehicle.tankCapacityLiters!!, 0.01)

        assertEquals(2, imported.fuelEntries.size)
        val firstImported = imported.fuelEntries.first { it.odometerKm == 24_000.0 }
        assertEquals(38.5, firstImported.liters, 0.01)
        assertEquals("PTT Station", firstImported.stationName)
        assertEquals("First fill, highway", firstImported.notes)
        assertTrue(firstImported.isFullTank)

        val secondImported = imported.fuelEntries.first { it.odometerKm == 24_580.0 }
        assertFalse(secondImported.isFullTank)
        assertTrue(secondImported.isMissedPrevious)

        assertEquals(1, imported.expenseEntries.size)
        val exp = imported.expenseEntries.first()
        assertEquals("Oil Change 25k", exp.title)
        assertEquals(ExpenseCategory.MAINTENANCE, exp.category)
        assertEquals(3450.0, exp.amount, 0.01)
        assertEquals("Honda Service", exp.vendor)
        assertEquals("Synthetic oil", exp.notes)
    }
}
