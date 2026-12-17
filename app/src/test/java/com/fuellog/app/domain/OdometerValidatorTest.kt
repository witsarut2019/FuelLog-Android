package com.fuellog.app.domain

import com.fuellog.app.data.model.FuelEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OdometerValidatorTest {

    private val baseLogs = listOf(
        FuelEntry(id = 1, vehicleId = 1, timestamp = 1_700_000_000_000L, odometerKm = 10_000.0, liters = 35.0, pricePerLiter = 35.0, totalCost = 1225.0),
        FuelEntry(id = 2, vehicleId = 1, timestamp = 1_700_864_000_000L, odometerKm = 10_500.0, liters = 34.0, pricePerLiter = 35.0, totalCost = 1190.0)
    )

    @Test
    fun `valid continuous odometer returns null`() {
        val issue = OdometerValidator.validate(
            odometerKm = 11_000.0,
            timestamp = 1_701_728_000_000L,
            existingFuelEntries = baseLogs,
            vehicleInitialOdometerKm = 9_500.0
        )
        assertNull(issue)
    }

    @Test
    fun `odometer lower than or equal to previous triggers ERROR`() {
        val issue = OdometerValidator.validate(
            odometerKm = 10_400.0,
            timestamp = 1_701_728_000_000L,
            existingFuelEntries = baseLogs
        )
        assertNotNull(issue)
        assertEquals(OdometerIssueSeverity.ERROR, issue!!.severity)
    }

    @Test
    fun `backdated odometer higher than next entry triggers ERROR`() {
        val issue = OdometerValidator.validate(
            odometerKm = 10_600.0,
            timestamp = 1_700_400_000_000L,
            existingFuelEntries = baseLogs
        )
        assertNotNull(issue)
        assertEquals(OdometerIssueSeverity.ERROR, issue!!.severity)
    }

    @Test
    fun `odometer lower than initial vehicle odometer triggers ERROR`() {
        val issue = OdometerValidator.validate(
            odometerKm = 9_000.0,
            timestamp = 1_700_000_000_000L,
            existingFuelEntries = emptyList(),
            vehicleInitialOdometerKm = 9_500.0
        )
        assertNotNull(issue)
        assertEquals(OdometerIssueSeverity.ERROR, issue!!.severity)
    }

    @Test
    fun `abnormally large odometer jump triggers WARNING unless missedPrevious`() {
        val warn = OdometerValidator.validate(
            odometerKm = 15_000.0,
            timestamp = 1_701_728_000_000L,
            existingFuelEntries = baseLogs,
            isMissedPrevious = false
        )
        assertNotNull(warn)
        assertEquals(OdometerIssueSeverity.WARNING, warn!!.severity)

        val suppressed = OdometerValidator.validate(
            odometerKm = 15_000.0,
            timestamp = 1_701_728_000_000L,
            existingFuelEntries = baseLogs,
            isMissedPrevious = true
        )
        assertNull(suppressed)
    }

    @Test
    fun `editing existing entry excludes itself from continuity check`() {
        val issue = OdometerValidator.validate(
            odometerKm = 10_520.0,
            timestamp = 1_700_864_000_000L,
            existingFuelEntries = baseLogs,
            editingEntryId = 2L
        )
        assertNull(issue)
    }
}
