package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

data class ImportedVehicleData(
    val vehicle: Vehicle,
    val fuelEntries: List<FuelEntry>,
    val expenseEntries: List<ExpenseEntry>
)

/**
 * Exports and imports data in Fuelio's exact multi-section CSV format:
 * ## Vehicle (22 columns)
 * ## Log (21 columns, km/l unit)
 * ## CostCategories (6 columns)
 * ## Costs (18 columns)
 *
 * Uses header-name lookup on import and immutable java.time formatters (thread-safe).
 */
object FuelioCsvConverter {

    private val exportDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private val dateTimeFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.US)
    )

    private val dateOnlyFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US),
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US)
    )

    private fun formatTimestamp(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(exportDateFormatter)

    fun exportVehicleToCsv(
        vehicle: Vehicle,
        computedLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>
    ): String {
        val sb = StringBuilder()
        val nowMs = System.currentTimeMillis().toString()

        // Section 1: Vehicle (exact Fuelio 22-column header)
        sb.appendLine("\"## Vehicle\"")
        sb.appendLine(
            csvRow(
                "Name", "Description", "DistUnit", "FuelUnit", "ConsumptionUnit",
                "ImportCSVDateFormat", "VIN", "Insurance", "Plate", "Make",
                "Model", "Year", "TankCount", "Tank1Type", "Tank2Type",
                "Active", "Tank1Capacity", "Tank2Capacity", "FuelUnitTank2",
                "FuelConsumptionTank2", "guid", "lastupdated"
            )
        )
        sb.appendLine(
            csvRow(
                vehicle.name,
                vehicle.notes.ifBlank { "Description" },
                "0", // km
                "0", // litres
                "3", // km/l (Fuelio code 3 = km/L)
                "yyyy-MM-dd",
                "",
                "",
                vehicle.licensePlate,
                vehicle.makeModel,
                "",
                vehicle.year?.toString() ?: "",
                "1",
                toFuelioTankTypeCode(vehicle.fuelType),
                "0",
                "1",
                vehicle.tankCapacityLiters?.let { formatNum(it, 1) } ?: "0.0",
                "0.0",
                "0",
                "0",
                UUID.randomUUID().toString(),
                nowMs
            )
        )

        // Section 2: Fuel Logs (exact Fuelio 21-column header)
        sb.appendLine("\"## Log\"")
        sb.appendLine(
            csvRow(
                "Data", "Odo (km)", "Fuel (litres)", "Full", "Price (optional)",
                "km/l (optional)", "latitude (optional)", "longitude (optional)",
                "City (optional)", "Notes (optional)", "Missed", "TankNumber",
                "FuelType", "VolumePrice", "StationID (optional)", "ExcludeDistance",
                "UniqueId", "TankCalc", "Weather", "guid", "lastupdated"
            )
        )
        computedLogs.forEachIndexed { idx, computed ->
            val e = computed.entry
            sb.appendLine(
                csvRow(
                    formatTimestamp(e.timestamp),
                    formatNum(e.odometerKm, 1),
                    formatNum(e.liters, 3),
                    if (e.isFullTank) "1" else "0",
                    formatNum(e.totalCost, 2),
                    computed.kmPerLiter?.let { formatNum(it, 2) } ?: "",
                    e.latitude?.let { formatNum(it, 6) } ?: "0.0",
                    e.longitude?.let { formatNum(it, 6) } ?: "0.0",
                    e.stationName,
                    e.notes,
                    if (e.isMissedPrevious) "1" else "0",
                    "1",
                    toFuelioFuelTypeCode(e.fuelType),
                    formatNum(e.pricePerLiter, 3),
                    "0",
                    "0.0",
                    (e.id.takeIf { it > 0L } ?: (idx + 1L)).toString(),
                    "0.0",
                    "",
                    UUID.randomUUID().toString(),
                    e.timestamp.toString()
                )
            )
        }

        // Section 3: Cost Categories (exact Fuelio IDs & 6-column header)
        sb.appendLine("\"## CostCategories\"")
        sb.appendLine(csvRow("CostTypeID", "Name", "priority", "color", "guid", "lastupdated"))
        ExpenseCategory.entries.forEach { category ->
            sb.appendLine(
                csvRow(
                    toFuelioCostTypeId(category).toString(),
                    toFuelioCategoryName(category),
                    "0",
                    "",
                    UUID.randomUUID().toString(),
                    nowMs
                )
            )
        }

        // Section 4: Costs (exact Fuelio 18-column header)
        sb.appendLine("\"## Costs\"")
        sb.appendLine(
            csvRow(
                "CostTitle", "Date", "Odo", "CostTypeID", "Notes", "Cost",
                "flag", "idR", "read", "RemindOdo", "RemindDate", "isTemplate",
                "RepeatOdo", "RepeatMonths", "isIncome", "UniqueId", "guid", "lastupdated"
            )
        )
        expenses.forEachIndexed { idx, exp ->
            val combinedNotes = listOfNotNull(
                exp.vendor.takeIf { it.isNotBlank() }?.let { "Vendor: $it" },
                exp.notes.takeIf { it.isNotBlank() }
            ).joinToString(" | ")

            sb.appendLine(
                csvRow(
                    exp.title,
                    formatTimestamp(exp.timestamp),
                    exp.odometerKm?.let { formatNum(it, 0) } ?: "0",
                    toFuelioCostTypeId(exp.category).toString(),
                    combinedNotes,
                    formatNum(exp.amount, 2),
                    "0",
                    "0",
                    "1",
                    "0",
                    "2011-01-01",
                    "0",
                    "0",
                    "0",
                    "0",
                    (exp.id.takeIf { it > 0L } ?: (idx + 1L)).toString(),
                    UUID.randomUUID().toString(),
                    exp.timestamp.toString()
                )
            )
        }

        return sb.toString()
    }

    fun importFromCsv(csvContent: String, fallbackVehicleName: String = "Imported Car"): ImportedVehicleData {
        val cleanContent = csvContent.removePrefix("\uFEFF")
        val lines = cleanContent.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var section = ""
        var headers: Map<String, Int> = emptyMap()

        var vehicle = Vehicle(name = fallbackVehicleName)
        val fuelEntries = mutableListOf<FuelEntry>()
        val expenseEntries = mutableListOf<ExpenseEntry>()
        val categoryIdMap = mutableMapOf<String, ExpenseCategory>()

        for (line in lines) {
            val cols = parseCsvLine(line)
            if (cols.isEmpty()) continue

            val firstCell = cols[0].trim()
            if (firstCell.startsWith("##")) {
                section = firstCell.removePrefix("##").trim().lowercase(Locale.US)
                headers = emptyMap()
                continue
            }

            if (headers.isEmpty()) {
                headers = cols.mapIndexed { idx, name ->
                    name.trim().lowercase(Locale.US) to idx
                }.toMap()
                continue
            }

            fun col(vararg names: String, fallbackIdx: Int = -1): String {
                for (name in names) {
                    val idx = headers[name.lowercase(Locale.US)]
                    if (idx != null) return cols.getOrNull(idx)?.trim().orEmpty()
                }
                return if (fallbackIdx >= 0) cols.getOrNull(fallbackIdx)?.trim().orEmpty() else ""
            }

            when (section) {
                "vehicle" -> {
                    val name = col("Name", fallbackIdx = 0).ifBlank { fallbackVehicleName }
                    val desc = col("Description", fallbackIdx = 1).let {
                        if (it.equals("Description", true)) "" else it
                    }
                    val plate = col("Plate", fallbackIdx = 8)
                    val make = col("Make", fallbackIdx = 9)
                    val model = col("Model", fallbackIdx = 10)
                    val makeModel = listOf(make, model).filter { it.isNotBlank() }.joinToString(" ")
                    val year = col("Year", fallbackIdx = 11).toIntOrNull()
                    val fuelType = parseFuelType(col("Tank1Type", fallbackIdx = 13))
                    val tankCap = col("Tank1Capacity", fallbackIdx = 16)
                        .replace(",", "")
                        .toDoubleOrNull()
                        ?.takeIf { it > 0.0 }

                    val detected = com.fuellog.app.data.model.CarCatalog.detectModelFromText(name, makeModel)
                    vehicle = Vehicle(
                        name = name,
                        brand = detected?.brandId ?: make,
                        modelKey = detected?.key ?: "",
                        makeModel = makeModel.ifBlank { detected?.modelName.orEmpty() },
                        licensePlate = plate,
                        year = year,
                        fuelType = fuelType,
                        tankCapacityLiters = tankCap,
                        notes = desc
                    )
                }

                "log" -> {
                    val dateStr = col("Data", "Date", fallbackIdx = 0)
                    val odo = col("Odo (km)", "Odo (mi)", "Odo", fallbackIdx = 1)
                        .replace(",", "").toDoubleOrNull() ?: continue
                    val liters = col("Fuel (litres)", "Fuel (gal)", "Fuel", fallbackIdx = 2)
                        .replace(",", "").toDoubleOrNull() ?: continue
                    if (liters <= 0.0) continue

                    val isFull = col("Full", fallbackIdx = 3)
                        .let { it.isEmpty() || it == "1" || it.equals("true", true) }
                    val rawTotal = col("Price (optional)", "Price", fallbackIdx = 4)
                        .replace(",", "").toDoubleOrNull()
                    val rawLat = col("latitude (optional)", "latitude", fallbackIdx = 6)
                        .replace(",", "").toDoubleOrNull()?.takeIf { it != 0.0 }
                    val rawLng = col("longitude (optional)", "longitude", fallbackIdx = 7)
                        .replace(",", "").toDoubleOrNull()?.takeIf { it != 0.0 }
                    val station = col("City (optional)", "City", fallbackIdx = 8)
                    val notes = col("Notes (optional)", "Notes", fallbackIdx = 9)
                    val isMissed = col("Missed", fallbackIdx = 10)
                        .let { it == "1" || it.equals("true", true) }
                    val fuelType = parseFuelType(col("FuelType", fallbackIdx = 12), vehicle.fuelType)
                    val rawVolumePrice = col("VolumePrice", fallbackIdx = 13)
                        .replace(",", "").toDoubleOrNull()

                    val pricePerLiter = when {
                        rawVolumePrice != null && rawVolumePrice > 0.0 -> rawVolumePrice
                        rawTotal != null && rawTotal > 0.0 -> rawTotal / liters
                        else -> 0.0
                    }
                    val totalCost = when {
                        rawTotal != null && rawTotal > 0.0 -> rawTotal
                        pricePerLiter > 0.0 -> pricePerLiter * liters
                        else -> 0.0
                    }

                    fuelEntries.add(
                        FuelEntry(
                            vehicleId = 0L,
                            timestamp = parseDate(dateStr),
                            odometerKm = odo,
                            liters = liters,
                            pricePerLiter = pricePerLiter,
                            totalCost = totalCost,
                            fuelType = fuelType,
                            isFullTank = isFull,
                            isMissedPrevious = isMissed,
                            stationName = station,
                            notes = notes,
                            latitude = rawLat,
                            longitude = rawLng
                        )
                    )
                }

                "costcategories" -> {
                    val id = col("CostTypeID", fallbackIdx = 0)
                    val catName = col("Name", fallbackIdx = 1)
                    if (id.isNotEmpty()) {
                        categoryIdMap[id] = matchExpenseCategory(catName, id.toIntOrNull())
                    }
                }

                "costs" -> {
                    val title = col("CostTitle", fallbackIdx = 0).ifBlank { "Expense" }
                    val dateStr = col("Date", fallbackIdx = 1)
                    val odo = col("Odo", fallbackIdx = 2)
                        .replace(",", "").toDoubleOrNull()?.takeIf { it > 0.0 }
                    val typeId = col("CostTypeID", fallbackIdx = 3)
                    val rawNotes = col("Notes", fallbackIdx = 4)
                    val amount = col("Cost", fallbackIdx = 5)
                        .replace(",", "").toDoubleOrNull() ?: continue
                    if (amount <= 0.0) continue

                    val category = categoryIdMap[typeId] ?: matchExpenseCategory(typeId, typeId.toIntOrNull())
                    val (vendor, cleanNotes) = extractVendorAndNotes(rawNotes)

                    expenseEntries.add(
                        ExpenseEntry(
                            vehicleId = 0L,
                            timestamp = parseDate(dateStr),
                            title = title,
                            category = category,
                            amount = amount,
                            odometerKm = odo,
                            vendor = vendor,
                            notes = cleanNotes
                        )
                    )
                }

                // Gracefully ignore other Fuelio sections such as ## Pictures, ## Category
                else -> Unit
            }
        }

        return ImportedVehicleData(
            vehicle = vehicle,
            fuelEntries = fuelEntries,
            expenseEntries = expenseEntries
        )
    }

    private fun extractVendorAndNotes(raw: String): Pair<String, String> {
        if (!raw.startsWith("Vendor: ")) return "" to raw
        val parts = raw.split(" | ", limit = 2)
        val vendor = parts[0].removePrefix("Vendor: ").trim()
        val notes = parts.getOrNull(1)?.trim().orEmpty()
        return vendor to notes
    }

    private fun toFuelioTankTypeCode(type: FuelType): String = when (type) {
        FuelType.DIESEL_B7, FuelType.DIESEL_PREMIUM -> "200"
        FuelType.LPG -> "300"
        FuelType.NGV -> "400"
        FuelType.HYBRID -> "500"
        else -> "100"
    }

    private fun toFuelioFuelTypeCode(type: FuelType): String = when (type) {
        FuelType.GASOHOL_95 -> "110"
        FuelType.GASOHOL_91 -> "111"
        FuelType.BENZENE_95 -> "112"
        FuelType.E20 -> "121"
        FuelType.E85 -> "122"
        FuelType.DIESEL_B7 -> "201"
        FuelType.DIESEL_PREMIUM -> "202"
        FuelType.LPG -> "301"
        FuelType.NGV -> "401"
        FuelType.HYBRID -> "501"
        FuelType.EV -> "502"
    }

    private fun toFuelioCostTypeId(category: ExpenseCategory): Int = when (category) {
        ExpenseCategory.MAINTENANCE -> 2
        ExpenseCategory.TAX_REGISTRATION -> 4
        ExpenseCategory.PARKING -> 5
        ExpenseCategory.CAR_WASH -> 6
        ExpenseCategory.TOLL -> 7
        ExpenseCategory.FINE -> 8
        ExpenseCategory.ACCESSORIES -> 9
        ExpenseCategory.TIRES_BATTERY -> 1
        ExpenseCategory.INSURANCE -> 31
        ExpenseCategory.OTHER -> 99
    }

    private fun toFuelioCategoryName(category: ExpenseCategory): String = when (category) {
        ExpenseCategory.MAINTENANCE -> "Maintenance"
        ExpenseCategory.TAX_REGISTRATION -> "Registration"
        ExpenseCategory.PARKING -> "Parking"
        ExpenseCategory.CAR_WASH -> "Wash"
        ExpenseCategory.TOLL -> "Tolls"
        ExpenseCategory.FINE -> "Tickets/Fines"
        ExpenseCategory.ACCESSORIES -> "Tuning"
        ExpenseCategory.TIRES_BATTERY -> "Service"
        ExpenseCategory.INSURANCE -> "Insurance"
        ExpenseCategory.OTHER -> "Other"
    }

    private fun parseFuelType(raw: String?, default: FuelType = FuelType.GASOHOL_95): FuelType {
        if (raw.isNullOrBlank()) return default
        val trimmed = raw.trim()

        // Numeric Fuelio FuelType / Tank1Type codes
        trimmed.toIntOrNull()?.let { code ->
            return when (code) {
                0 -> default
                100, 110 -> FuelType.GASOHOL_95
                111 -> FuelType.GASOHOL_91
                112, 113 -> FuelType.BENZENE_95
                120, 121 -> FuelType.E20
                122 -> FuelType.E85
                200, 201 -> FuelType.DIESEL_B7
                202 -> FuelType.DIESEL_PREMIUM
                300, 301 -> FuelType.LPG
                400, 401 -> FuelType.NGV
                500, 501 -> FuelType.HYBRID
                502 -> FuelType.EV
                in 101..199 -> FuelType.GASOHOL_95
                in 203..299 -> FuelType.DIESEL_B7
                else -> default
            }
        }

        FuelType.entries.firstOrNull {
            it.name.equals(trimmed, true) ||
                it.enLabel.equals(trimmed, true) ||
                it.thLabel.equals(trimmed, true)
        }?.let { return it }

        val lower = trimmed.lowercase(Locale.US)
        return when {
            lower.contains("ev") || lower.contains("electric") || lower.contains("ไฟฟ้า") -> FuelType.EV
            lower.contains("diesel") || lower.contains("ดีเซล") -> FuelType.DIESEL_B7
            lower.contains("e20") -> FuelType.E20
            lower.contains("e85") -> FuelType.E85
            lower.contains("91") -> FuelType.GASOHOL_91
            lower.contains("lpg") -> FuelType.LPG
            lower.contains("ngv") || lower.contains("cng") -> FuelType.NGV
            lower.contains("hybrid") -> FuelType.HYBRID
            else -> default
        }
    }

    private fun matchExpenseCategory(nameOrId: String, numericId: Int?): ExpenseCategory {
        val lower = nameOrId.lowercase(Locale.US)
        return when {
            lower.contains("maint") || lower.contains("service") || lower.contains("ซ่อม") -> ExpenseCategory.MAINTENANCE
            lower.contains("insur") || lower.contains("ประกัน") -> ExpenseCategory.INSURANCE
            lower.contains("tax") || lower.contains("reg") || lower.contains("ภาษี") -> ExpenseCategory.TAX_REGISTRATION
            lower.contains("wash") || lower.contains("ล้าง") -> ExpenseCategory.CAR_WASH
            lower.contains("park") || lower.contains("จอด") -> ExpenseCategory.PARKING
            lower.contains("toll") || lower.contains("ทางด่วน") -> ExpenseCategory.TOLL
            lower.contains("tire") || lower.contains("batt") || lower.contains("ยาง") -> ExpenseCategory.TIRES_BATTERY
            lower.contains("access") || lower.contains("tuning") || lower.contains("แต่ง") -> ExpenseCategory.ACCESSORIES
            lower.contains("fine") || lower.contains("ticket") || lower.contains("ปรับ") -> ExpenseCategory.FINE
            numericId == 1 || numericId == 2 -> ExpenseCategory.MAINTENANCE
            numericId == 4 -> ExpenseCategory.TAX_REGISTRATION
            numericId == 5 -> ExpenseCategory.PARKING
            numericId == 6 -> ExpenseCategory.CAR_WASH
            numericId == 7 -> ExpenseCategory.TOLL
            numericId == 8 -> ExpenseCategory.FINE
            numericId == 9 -> ExpenseCategory.ACCESSORIES
            numericId == 31 -> ExpenseCategory.INSURANCE
            else -> ExpenseCategory.OTHER
        }
    }

    private fun parseDate(text: String): Long {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return System.currentTimeMillis()
        val zone = ZoneId.systemDefault()

        for (formatter in dateTimeFormatters) {
            runCatching {
                LocalDateTime.parse(trimmed, formatter).atZone(zone).toInstant().toEpochMilli()
            }.getOrNull()?.let { return it }
        }
        for (formatter in dateOnlyFormatters) {
            runCatching {
                LocalDate.parse(trimmed, formatter).atStartOfDay(zone).toInstant().toEpochMilli()
            }.getOrNull()?.let { return it }
        }
        return System.currentTimeMillis()
    }

    /**
     * Neutralizes spreadsheet formula injection (=, +, -, @) on non-numeric text fields
     * while preserving valid numbers and Fuelio section headers (## ...).
     */
    internal fun sanitizeCsvCell(value: String): String {
        val cleaned = value.replace("\n", " ").replace("\r", "")
        if (cleaned.isEmpty() || cleaned.startsWith("##")) return cleaned
        val first = cleaned.first()
        val isFormulaTrigger = first == '=' || first == '@' || first == '\t' ||
            ((first == '+' || first == '-') && cleaned.toDoubleOrNull() == null)
        return if (isFormulaTrigger) "'$cleaned" else cleaned
    }

    private fun csvRow(vararg values: String): String =
        values.joinToString(",") { value ->
            val safe = sanitizeCsvCell(value).replace("\"", "\"\"")
            "\"$safe\""
        }

    private fun formatNum(value: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", value).trimEnd('0').trimEnd('.')

    internal fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
