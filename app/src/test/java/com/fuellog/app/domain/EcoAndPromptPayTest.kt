package com.fuellog.app.domain

import com.fuellog.app.car.EvLiveChargingManager
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EcoAndPromptPayTest {

    @Test
    fun promptPay_buildsValidEmvcoPayloadAndQrMatrix() {
        val payload = PromptPayQrGenerator.buildPayload("081-234-5678", 250.50)
        assertNotNull(payload)
        assertTrue(payload!!.startsWith("00020101021229370016A00000067701011101130066812345678"))
        assertTrue(payload.contains("5303764"))
        assertTrue(payload.contains("5406250.50"))
        assertTrue(payload.contains("5802TH6304"))

        // Verify CRC16-CCITT matches last 4 hex characters
        val bodyWithoutCrc = payload.dropLast(4)
        val expectedCrc = String.format("%04X", PromptPayQrGenerator.crc16Ccitt(bodyWithoutCrc.toByteArray(Charsets.US_ASCII)))
        assertEquals(expectedCrc, payload.takeLast(4))

        // Verify pure-Kotlin QR matrix encodes cleanly
        val matrix = PromptPayQrGenerator.encodeQrMatrix(payload)
        assertNotNull(matrix)
        assertTrue(matrix!!.size >= 29)

        // Invalid ID returns null
        assertNull(PromptPayQrGenerator.buildPayload("12345", 100.0))
    }

    @Test
    fun ecoWrappedAnalyzer_computesEvScoreAndCo2Savings() {
        val ev = Vehicle(id = 1L, name = "BYD Atto 3", fuelType = FuelType.EV)
        val now = System.currentTimeMillis()
        val logs = listOf(
            ComputedFuelLog(
                FuelEntry(id = 1, vehicleId = 1, timestamp = now, odometerKm = 4000.0, liters = 50.0, pricePerLiter = 7.5, totalCost = 375.0, fuelType = FuelType.EV, stationName = "PTT PluZ"),
                deltaKmFromPrev = 350.0,
                kmPerLiter = 7.0,
                litersPer100Km = 14.3,
                costPerKm = 1.07,
                isPartialPending = false
            )
        )
        val summary = VehicleSummary(totalDistanceKm = 3500.0, avgLitersPer100Km = 14.3, totalFuelCost = 3750.0, grandTotalCost = 3750.0)
        val report = EcoWrappedAnalyzer.buildReport(ev, logs, emptyList(), summary)
        assertTrue(report.ecoScore in 80..99)
        assertTrue(report.co2SavedVsPetrolKg > 0.0)
        assertTrue(report.badges.any { it.titleEn == "EV Pioneer" && it.unlocked })
        val shareText = EcoWrappedAnalyzer.buildShareableSummary(ev.name, report, isTh = true)
        assertTrue(shareText.contains("BYD Atto 3"))
    }

    @Test
    fun evLiveCharging_computesSocAndRemainingMinutes() {
        val state = EvLiveChargingManager.computeLiveState(
            vehicleName = "Tesla Model 3",
            startSocPct = 20,
            targetSocPct = 80,
            batteryKwh = 60.0,
            powerKw = 60.0,
            tariffPerKwh = 7.5,
            elapsedSeconds = 1800L // 30 minutes at 60kW = +30 kWh = +50% SoC -> 70%
        )
        assertEquals(70, state.currentSocPct)
        assertEquals(30.0, state.kwhAdded, 0.1)
        assertEquals(225.0, state.estimatedCostThb, 0.1)
        assertEquals(6, state.remainingMinutes) // 6 kWh remaining at 60 kW = 6 min
    }
}
