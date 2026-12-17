package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportedVehicleData(
    val vehicle: Vehicle,
    val fuelEntries: List<FuelEntry>,
    val expenseEntries: List<ExpenseEntry>
)

/**
 * Exports and imports data in Fuelio's multi-section CSV format:
 * ## Vehicle
 * ## Log
 * ## CostCategories
 * ## Costs
 */
object FuelioCsvConverter {

    private val exportDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private val parseFormats = listOf(
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
        "dd/MM/yyyy HH:mm",
        "dd/MM/yyyy",
        "MM/dd/yyyy"
    )

    fun exportVehicleToCsv(
        vehicle: Vehicle,
        computedLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>
    ): String {
        val sb = StringBuilder()

        // Section 1: Vehicle
        sb.appendLine("\"## Vehicle\"")
        sb.appendLine("\"Name\",\"Description\",\"DistUnit\",\"FuelUnit\",\"ConsumptionUnit\",\"ImportCSVDateFormat\",\"VIN\",\"Insurance\",\"Plate\",\"Make\",\"Model\",\"Year\",\"TankCount\",\"Tank1Type\",\"Tank1Capacity\"")
        sb.appendLine(
            csvRow(
                vehicle.name,
                vehicle.notes,
                "0", // km
                "0", // litres
                "1", // km/L
                "yyyy-MM-dd HH:mm",
                "",
                "",
                vehicle.licensePlate,
                vehicle.makeModel,
                "",
                vehicle.year?.toString() ?: "",
                "1",
                vehicle.fuelType.name,
                vehicle.tankCapacityLiters?.let { formatNum(it) } ?: ""
            )
        )

        // Section 2: Fuel Logs (oldest to newest or newest to oldest — Fuelio uses newest-first)
        sb.appendLine("\"## Log\"")
        sb.appendLine("\"Data\",\"Odo (km)\",\"Fuel (litres)\",\"Full\",\"Price (optional)\",\"l/100km (optional)\",\"latitude (optional)\",\"longitude (optional)\",\"City (optional)\",\"Notes (optional)\",\"Missed\",\"TankNumber\",\"FuelType\",\"VolumePrice\",\"StationID (optional)\"")
        computedLogs.forEach { computed ->
            val e = computed.entry
            sb.appendLine(
                csvRow(
                    exportDateFormat.format(Date(e.timestamp)),
                    formatNum(e.odometerKm),
                    formatNum(e.liters),
                    if (e.isFullTank) "1" else "0",
                    formatNum(e.totalCost),
                    computed.litersPer100Km?.let { formatNum(it) } ?: "",
                    "",
                    "",
                    e.stationName,
                    e.notes,
                    if (e.isMissedPrevious) "1" else "0",
                    "1",
                    e.fuelType.name,
                    formatNum(e.pricePerLiter),
                    ""
                )
            )
        }

        // Section 3: Cost Categories
        sb.appendLine("\"## CostCategories\"")
        sb.appendLine("\"CostTypeID\",\"Name\",\"priority\",\"color\"")
        ExpenseCategory.entries.forEachIndexed { index, category ->
            sb.appendLine(
                csvRow(
                    (index + 1).toString(),
                    category.enLabel,
                    index.toString(),
                    String.format(Locale.US, "#%06X", (0xFFFFFF and category.colorHex.toInt()))
                )
            )
        }

        // Section 4: Costs
        sb.appendLine("\"## Costs\"")
        sb.appendLine("\"CostTitle\",\"Date\",\"Odo\",\"CostTypeID\",\"Notes\",\"Cost\",\"flag\",\"idR\",\"read\",\"RemindOdo\",\"RemindDate\",\"isTemplate\",\"RepeatOdo\",\"RepeatMonths\",\"isIncome\",\"UniqueId\",\"FuelType\"")
        expenses.forEach { exp ->
            val typeId = ExpenseCategory.entries.indexOf(exp.category) + 1
            val combinedNotes = listOfNotNull(
                exp.vendor.takeIf { it.isNotBlank() }?.let { "Vendor: $it" },
                exp.notes.takeIf { it.isNotBlank() }
            ).joinToString(" | ")

            sb.appendLine(
                csvRow(
                    exp.title,
                    exportDateFormat.format(Date(exp.timestamp)),
                    exp.odometerKm?.let { formatNum(it) } ?: "",
                    typeId.toString(),
                    combinedNotes,
                    formatNum(exp.amount),
                    "0",
                    "0",
                    "0",
                    "",
                    "",
                    "0",
                    "0",
                    "0",
                    "0",
                    exp.id.toString(),
                    ""
                )
            )
        }

        return sb.toString()
    }

    fun importFromCsv(csvContent: String, fallbackVehicleName: String = "Imported Car"): ImportedVehicleData {
        val cleanContent = csvContent.removePrefix("\uFEFF")
        val lines = cleanContent.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var section = ""
        var headerSkipped = false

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
                headerSkipped = false
                continue
            }

            if (!headerSkipped) {
                headerSkipped = true
                continue
            }

            when (section) {
                "vehicle" -> {
                    val name = cols.getOrNull(0)?.trim().orEmpty().ifBlank { fallbackVehicleName }
                    val notes = cols.getOrNull(1)?.trim().orEmpty()
                    val plate = cols.getOrNull(8)?.trim().orEmpty()
                    val make = cols.getOrNull(9)?.trim().orEmpty()
                    val model = cols.getOrNull(10)?.trim().orEmpty()
                    val makeModel = listOf(make, model).filter { it.isNotBlank() }.joinToString(" ")
                    val year = cols.getOrNull(11)?.trim()?.toIntOrNull()
                    val fuelType = parseFuelType(cols.getOrNull(13))
                    val tankCap = cols.getOrNull(14)?.trim()?.toDoubleOrNull()

                    vehicle = Vehicle(
                        name = name,
                        makeModel = makeModel,
                        licensePlate = plate,
                        year = year,
                        fuelType = fuelType,
                        tankCapacityLiters = tankCap,
                        notes = notes
                    )
                }

                "log" -> {
                    val dateStr = cols.getOrNull(0)?.trim().orEmpty()
                    val odo = cols.getOrNull(1)?.trim()?.replace(",", "")?.toDoubleOrNull() ?: continue
                    val liters = cols.getOrNull(2)?.trim()?.replace(",", "")?.toDoubleOrNull() ?: continue
                    if (liters <= 0.0) continue

                    val isFull = cols.getOrNull(3)?.trim()?.let { it == "1" || it.equals("true", true) } ?: true
                    val rawTotal = cols.getOrNull(4)?.trim()?.replace(",", "")?.toDoubleOrNull()
                    val station = cols.getOrNull(8)?.trim().orEmpty()
                    val notes = cols.getOrNull(9)?.trim().orEmpty()
                    val isMissed = cols.getOrNull(10)?.trim()?.let { it == "1" || it.equals("true", true) } ?: false
                    val fuelType = parseFuelType(cols.getOrNull(12), vehicle.fuelType)
                    val rawVolumePrice = cols.getOrNull(13)?.trim()?.replace(",", "")?.toDoubleOrNull()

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
                            notes = notes
                        )
                    )
                }

                "costcategories" -> {
                    val id = cols.getOrNull(0)?.trim().orEmpty()
                    val catName = cols.getOrNull(1)?.trim().orEmpty()
                    if (id.isNotEmpty()) {
                        categoryIdMap[id] = matchExpenseCategory(catName, id.toIntOrNull())
                    }
                }

                "costs" -> {
                    val title = cols.getOrNull(0)?.trim().orEmpty().ifBlank { "Expense" }
                    val dateStr = cols.getOrNull(1)?.trim().orEmpty()
                    val odo = cols.getOrNull(2)?.trim()?.replace(",", "")?.toDoubleOrNull()
                    val typeId = cols.getOrNull(3)?.trim().orEmpty()
                    val rawNotes = cols.getOrNull(4)?.trim().orEmpty()
                    val amount = cols.getOrNull(5)?.trim()?.replace(",", "")?.toDoubleOrNull() ?: continue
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

    private fun parseFuelType(raw: String?, default: FuelType = FuelType.GASOHOL_95): FuelType {
        if (raw.isNullOrBlank()) return default
        val trimmed = raw.trim()
        FuelType.entries.firstOrNull {
            it.name.equals(trimmed, true) ||
                it.enLabel.equals(trimmed, true) ||
                it.thLabel.equals(trimmed, true)
        }?.let { return it }

        val lower = trimmed.lowercase(Locale.US)
        return when {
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
            lower.contains("access") || lower.contains("แต่ง") -> ExpenseCategory.ACCESSORIES
            lower.contains("fine") || lower.contains("ticket") || lower.contains("ปรับ") -> ExpenseCategory.FINE
            numericId != null && numericId in 1..ExpenseCategory.entries.size -> ExpenseCategory.entries[numericId - 1]
            else -> ExpenseCategory.OTHER
        }
    }

    private fun parseDate(text: String): Long {
        if (text.isBlank()) return System.currentTimeMillis()
        for (pattern in parseFormats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.isLenient = false
                sdf.parse(text)?.time
            }.getOrNull()?.let { return it }
        }
        return System.currentTimeMillis()
    }

    private fun csvRow(vararg values: String): String =
        values.joinToString(",") { value ->
            val escaped = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", "")
            "\"$escaped\""
        }

    private fun formatNum(value: Double): String =
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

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
