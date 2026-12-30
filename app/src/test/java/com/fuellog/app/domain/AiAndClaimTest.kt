package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AiAndClaimTest {

    private val sampleVehicle = Vehicle(
        id = 1L,
        name = "Civic Turbo",
        brand = "Honda",
        makeModel = "Civic",
        licensePlate = "กข 1234",
        fuelType = FuelType.GASOHOL_95,
        tankCapacityLiters = 47.0
    )

    @Test
    fun aiAnalyzer_detectsEfficiencyDropAndAnswersQuestions() {
        val now = System.currentTimeMillis()
        val logs = listOf(
            ComputedFuelLog(FuelEntry(id = 4, vehicleId = 1, timestamp = now, odometerKm = 1300.0, liters = 40.0, pricePerLiter = 35.0, totalCost = 1400.0, stationName = "Shell"), 400.0, 10.0, 10.0, 3.5, false),
            ComputedFuelLog(FuelEntry(id = 3, vehicleId = 1, timestamp = now - 86_400_000L, odometerKm = 900.0, liters = 40.0, pricePerLiter = 35.0, totalCost = 1400.0, stationName = "Shell"), 420.0, 10.5, 9.5, 3.3, false),
            ComputedFuelLog(FuelEntry(id = 2, vehicleId = 1, timestamp = now - 172_800_000L, odometerKm = 480.0, liters = 40.0, pricePerLiter = 35.0, totalCost = 1400.0, stationName = "PTT"), 440.0, 11.0, 9.1, 3.1, false),
            ComputedFuelLog(FuelEntry(id = 1, vehicleId = 1, timestamp = now - 259_200_000L, odometerKm = 40.0, liters = 30.0, pricePerLiter = 35.0, totalCost = 1050.0, stationName = "PTT"), 480.0, 16.0, 6.25, 2.2, false)
        )
        val expenses = listOf(
            ExpenseEntry(id = 1, vehicleId = 1, timestamp = now, title = "ทางด่วน", category = ExpenseCategory.TOLL, amount = 150.0)
        )
        val summary = VehicleSummary(avgKmPerLiter = 14.0, grandTotalCost = 5400.0, fuelFillCount = 4, expenseCount = 1)

        val anomalies = CarAiAnalyzer.detectAnomalies(sampleVehicle, logs, expenses, summary)
        assertTrue(anomalies.any { it.titleEn.contains("Efficiency dropped") })

        val tollReply = CarAiAnalyzer.answerQuestion("ค่าทางด่วนทั้งหมด", sampleVehicle, logs, expenses, emptyList(), summary, isTh = true)
        assertTrue(tollReply.contains("150"))

        val stationReply = CarAiAnalyzer.answerQuestion("ปั๊มไหนวิ่งคุ้มสุด", sampleVehicle, logs, expenses, emptyList(), summary, isTh = true)
        assertTrue(stationReply.contains("PTT"))

        val forecast = CarAiAnalyzer.forecastNext12Months(logs, expenses, emptyList(), Locale.US)
        assertEquals(12, forecast.months.size)
        assertTrue(forecast.totalAnnualThb > 0.0)
    }

    @Test
    fun expenseClaimExporter_calculatesVatAndNeutralizesFormulaInjection() {
        val now = System.currentTimeMillis()
        val fuel = listOf(
            FuelEntry(id = 1, vehicleId = 1, timestamp = now, odometerKm = 1000.0, liters = 30.0, pricePerLiter = 35.67, totalCost = 1070.0, stationName = "=CMD|'/C calc'!A0")
        )
        val items = ExpenseClaimExporter.buildClaimItems(fuel, emptyList(), isTh = true)
        assertEquals(1, items.size)
        assertEquals(70.0, items.first().vatIncludedThb, 0.1)

        val csv = ExpenseClaimExporter.exportClaimCsv(
            vehicle = sampleVehicle,
            employeeName = "Somchai",
            companyOrTaxId = "0105551234567",
            selectedItems = items,
            businessKm = 200.0,
            ratePerKmThb = 4.5
        )
        assertTrue(csv.contains("900.00 THB"))
        assertTrue(csv.contains("\"'=CMD"))
    }
}
