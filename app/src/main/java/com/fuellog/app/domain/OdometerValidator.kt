package com.fuellog.app.domain

import com.fuellog.app.data.model.FuelEntry
import java.text.DecimalFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class OdometerIssueSeverity {
    ERROR,
    WARNING
}

data class OdometerValidationIssue(
    val severity: OdometerIssueSeverity,
    val messageTh: String,
    val messageEn: String
)

/**
 * Validates odometer continuity against existing vehicle fuel logs and starting odometer.
 * Detects:
 * 1. Odometer lower than or equal to previous entry (at or before timestamp)
 * 2. Odometer greater than or equal to next entry (after timestamp, e.g., when backdating)
 * 3. Odometer lower than vehicle's initial starting odometer
 * 4. Unusually large single-fill jump (> 3,000 km) that often indicates an extra-digit typo
 */
object OdometerValidator {

    private const val LARGE_JUMP_THRESHOLD_KM = 3_000.0
    private val dateFormatterTh = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("th", "TH"))
    private val dateFormatterEn = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    fun validate(
        odometerKm: Double,
        timestamp: Long,
        existingFuelEntries: List<FuelEntry>,
        vehicleInitialOdometerKm: Double = 0.0,
        editingEntryId: Long? = null,
        isMissedPrevious: Boolean = false
    ): OdometerValidationIssue? {
        val others = existingFuelEntries.filter { entry ->
            editingEntryId == null || entry.id != editingEntryId
        }

        // Previous entry: latest entry at or before this timestamp
        val prev = others
            .filter { it.timestamp <= timestamp }
            .maxWithOrNull(compareBy<FuelEntry> { it.timestamp }.thenBy { it.id })

        // Next entry: earliest entry strictly after this timestamp
        val next = others
            .filter { it.timestamp > timestamp }
            .minWithOrNull(compareBy<FuelEntry> { it.timestamp }.thenBy { it.id })

        if (prev != null && odometerKm <= prev.odometerKm) {
            val prevStr = formatKm(prev.odometerKm)
            val dateTh = formatDate(prev.timestamp, true)
            val dateEn = formatDate(prev.timestamp, false)
            return OdometerValidationIssue(
                severity = OdometerIssueSeverity.ERROR,
                messageTh = "เลขไมล์ไม่ต่อเนื่อง: น้อยกว่าหรือเท่ากับครั้งก่อนหน้า ($prevStr กม. วันที่ $dateTh)",
                messageEn = "Non-continuous odometer: must be greater than previous ($prevStr km on $dateEn)"
            )
        }

        if (next != null && odometerKm >= next.odometerKm) {
            val nextStr = formatKm(next.odometerKm)
            val dateTh = formatDate(next.timestamp, true)
            val dateEn = formatDate(next.timestamp, false)
            return OdometerValidationIssue(
                severity = OdometerIssueSeverity.ERROR,
                messageTh = "เลขไมล์ไม่ต่อเนื่อง: มากกว่าหรือเท่ากับครั้งถัดไป ($nextStr กม. วันที่ $dateTh)",
                messageEn = "Non-continuous odometer: must be less than next entry ($nextStr km on $dateEn)"
            )
        }

        if (prev == null && vehicleInitialOdometerKm > 0.0 && odometerKm < vehicleInitialOdometerKm) {
            val initStr = formatKm(vehicleInitialOdometerKm)
            return OdometerValidationIssue(
                severity = OdometerIssueSeverity.ERROR,
                messageTh = "เลขไมล์น้อยกว่าเลขไมล์เริ่มต้นของรถ ($initStr กม.)",
                messageEn = "Odometer is lower than vehicle's starting odometer ($initStr km)"
            )
        }

        if (prev != null && !isMissedPrevious) {
            val delta = odometerKm - prev.odometerKm
            if (delta > LARGE_JUMP_THRESHOLD_KM) {
                val deltaStr = formatKm(delta)
                val prevStr = formatKm(prev.odometerKm)
                return OdometerValidationIssue(
                    severity = OdometerIssueSeverity.WARNING,
                    messageTh = "เลขไมล์ห่างจากครั้งก่อนมากผิดปกติ (+$deltaStr กม. จาก $prevStr กม.) กรุณาตรวจสอบตัวเลข",
                    messageEn = "Unusual odometer jump (+$deltaStr km from $prevStr km). Please double-check."
                )
            }
        }

        return null
    }

    private fun formatKm(value: Double): String = DecimalFormat("#,##0.#").format(value)

    private fun formatDate(millis: Long, isTh: Boolean): String {
        val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        return if (isTh) date.format(dateFormatterTh) else date.format(dateFormatterEn)
    }
}
