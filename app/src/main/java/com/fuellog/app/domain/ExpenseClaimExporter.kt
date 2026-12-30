package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.Vehicle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ClaimLineItem(
    val idKey: String,
    val timestamp: Long,
    val typeLabel: String,
    val description: String,
    val vendor: String,
    val amountThb: Double,
    val vatIncludedThb: Double,
    val hasReceiptPhoto: Boolean
)

/**
 * Builds accounting-ready Business Expense Claim & Thai VAT 7% reports (CSV with formula injection guard)
 * supporting both actual receipt claims and mileage allowance reimbursement (฿/km).
 */
object ExpenseClaimExporter {

    private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun buildClaimItems(
        fuelEntries: List<FuelEntry>,
        expenses: List<ExpenseEntry>,
        isTh: Boolean
    ): List<ClaimLineItem> {
        val list = mutableListOf<ClaimLineItem>()
        fuelEntries.forEach { f ->
            val vat = f.totalCost * 7.0 / 107.0
            list += ClaimLineItem(
                idKey = "fuel_${f.id}",
                timestamp = f.timestamp,
                typeLabel = if (isTh) "ค่าน้ำมัน/ชาร์จ EV" else "Fuel / EV",
                description = if (isTh) {
                    String.format(Locale.US, "%s (%.1f ล./kWh)", f.fuelType.thLabel, f.liters)
                } else {
                    String.format(Locale.US, "%s (%.1f L/kWh)", f.fuelType.enLabel, f.liters)
                },
                vendor = f.stationName.ifBlank { "-" },
                amountThb = f.totalCost,
                vatIncludedThb = vat,
                hasReceiptPhoto = !f.receiptPhotoPath.isNullOrBlank()
            )
        }
        expenses.filter {
            it.category in setOf(
                ExpenseCategory.TOLL,
                ExpenseCategory.PARKING,
                ExpenseCategory.MAINTENANCE,
                ExpenseCategory.CAR_WASH
            )
        }.forEach { e ->
            val vat = if (e.category == ExpenseCategory.TOLL) 0.0 else e.amount * 7.0 / 107.0
            list += ClaimLineItem(
                idKey = "exp_${e.id}",
                timestamp = e.timestamp,
                typeLabel = if (isTh) e.category.thLabel else e.category.enLabel,
                description = e.title,
                vendor = e.vendor.ifBlank { "-" },
                amountThb = e.amount,
                vatIncludedThb = vat,
                hasReceiptPhoto = !e.receiptPhotoPath.isNullOrBlank()
            )
        }
        return list.sortedByDescending { it.timestamp }
    }

    fun exportClaimCsv(
        vehicle: Vehicle,
        employeeName: String,
        companyOrTaxId: String,
        selectedItems: List<ClaimLineItem>,
        businessKm: Double,
        ratePerKmThb: Double
    ): String {
        val sb = StringBuilder()
        val zone = ZoneId.systemDefault()
        val totalActual = selectedItems.sumOf { it.amountThb }
        val totalVat = selectedItems.sumOf { it.vatIncludedThb }
        val mileageAllowance = (businessKm * ratePerKmThb).coerceAtLeast(0.0)

        sb.appendLine(csvLine("FuelLog Business Travel & Tax Expense Claim"))
        sb.appendLine(csvLine("Vehicle", "${vehicle.name} (${vehicle.licensePlate})"))
        sb.appendLine(csvLine("Employee / Claimant", employeeName.ifBlank { "-" }))
        sb.appendLine(csvLine("Company / Tax ID", companyOrTaxId.ifBlank { "-" }))
        sb.appendLine(csvLine("Total Actual Receipts (THB)", String.format(Locale.US, "%.2f", totalActual)))
        sb.appendLine(csvLine("Estimated VAT 7% Included (THB)", String.format(Locale.US, "%.2f", totalVat)))
        if (businessKm > 0.0 && ratePerKmThb > 0.0) {
            sb.appendLine(
                csvLine(
                    "Mileage Allowance",
                    String.format(Locale.US, "%.1f km x %.2f THB/km = %.2f THB", businessKm, ratePerKmThb, mileageAllowance)
                )
            )
        }
        sb.appendLine()
        sb.appendLine(csvLine("Date", "Category", "Description", "Vendor / Station", "Amount (THB)", "VAT 7% (THB)", "Receipt Attached"))
        selectedItems.forEach { item ->
            val dateStr = Instant.ofEpochMilli(item.timestamp).atZone(zone).format(dateFmt)
            sb.appendLine(
                csvLine(
                    dateStr,
                    item.typeLabel,
                    item.description,
                    item.vendor,
                    String.format(Locale.US, "%.2f", item.amountThb),
                    String.format(Locale.US, "%.2f", item.vatIncludedThb),
                    if (item.hasReceiptPhoto) "Yes" else "No"
                )
            )
        }
        return sb.toString()
    }

    private fun csvLine(vararg cells: String): String =
        cells.joinToString(",") { cell ->
            val safe = FuelioCsvConverter.sanitizeCsvCell(cell).replace("\"", "\"\"")
            "\"$safe\""
        }
}
