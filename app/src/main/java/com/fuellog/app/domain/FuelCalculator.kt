package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.Vehicle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ComputedFuelLog(
    val entry: FuelEntry,
    val deltaKmFromPrev: Double?,
    val kmPerLiter: Double?,
    val litersPer100Km: Double?,
    val costPerKm: Double?,
    val isPartialPending: Boolean
)

data class CategoryTotal(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val count: Int,
    val share: Float
)

data class MonthlyTrendPoint(
    val yearMonthKey: String, // e.g. "2026-11"
    val label: String,        // e.g. "Nov 26"
    val avgKmPerLiter: Double?,
    val totalFuelCost: Double,
    val totalOtherCost: Double,
    val totalLiters: Double
)

data class VehicleSummary(
    val totalFuelCost: Double = 0.0,
    val totalOtherExpenses: Double = 0.0,
    val grandTotalCost: Double = 0.0,
    val totalLiters: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val latestOdometerKm: Double = 0.0,
    val avgKmPerLiter: Double? = null,
    val avgLitersPer100Km: Double? = null,
    val avgFuelCostPerKm: Double? = null,
    val avgTotalCostPerKm: Double? = null,
    val bestKmPerLiter: Double? = null,
    val worstKmPerLiter: Double? = null,
    val avgPricePerLiter: Double? = null,
    val fuelFillCount: Int = 0,
    val expenseCount: Int = 0,
    val expenseByCategory: List<CategoryTotal> = emptyList(),
    val monthlyTrends: List<MonthlyTrendPoint> = emptyList()
)

object FuelCalculator {

    /**
     * Computes Fuelio-style full-to-full consumption metrics.
     * Partial fill-ups accumulate liters & cost until the next full tank fill-up.
     * Returns list sorted newest-first (descending odometer, then timestamp) for UI display.
     */
    fun computeFuelLogs(entries: List<FuelEntry>): List<ComputedFuelLog> {
        if (entries.isEmpty()) return emptyList()

        val ascending = entries.sortedWith(
            compareBy<FuelEntry> { it.odometerKm }.thenBy { it.timestamp }.thenBy { it.id }
        )

        var prevOdometer: Double? = null
        var lastFullOdometer: Double? = null
        var accumulatedLiters = 0.0
        var accumulatedCost = 0.0

        val computedAsc = ascending.map { entry ->
            val deltaKm = prevOdometer?.let { prev ->
                val diff = entry.odometerKm - prev
                if (diff > 0.0) diff else null
            }

            var kmPerL: Double? = null
            var lPer100Km: Double? = null
            var costPerKm: Double? = null
            var partialPending = false

            if (entry.isMissedPrevious) {
                lastFullOdometer = if (entry.isFullTank) entry.odometerKm else null
                accumulatedLiters = 0.0
                accumulatedCost = 0.0
                partialPending = !entry.isFullTank
            } else if (lastFullOdometer == null) {
                if (entry.isFullTank) {
                    lastFullOdometer = entry.odometerKm
                    accumulatedLiters = 0.0
                    accumulatedCost = 0.0
                } else {
                    partialPending = true
                }
            } else {
                accumulatedLiters += entry.liters
                accumulatedCost += entry.totalCost

                if (entry.isFullTank) {
                    val spanKm = entry.odometerKm - lastFullOdometer!!
                    if (spanKm > 0.0 && accumulatedLiters > 0.0) {
                        kmPerL = spanKm / accumulatedLiters
                        lPer100Km = (accumulatedLiters / spanKm) * 100.0
                        costPerKm = accumulatedCost / spanKm
                    }
                    lastFullOdometer = entry.odometerKm
                    accumulatedLiters = 0.0
                    accumulatedCost = 0.0
                } else {
                    partialPending = true
                }
            }

            prevOdometer = entry.odometerKm

            ComputedFuelLog(
                entry = entry,
                deltaKmFromPrev = deltaKm,
                kmPerLiter = kmPerL,
                litersPer100Km = lPer100Km,
                costPerKm = costPerKm,
                isPartialPending = partialPending
            )
        }

        return computedAsc.sortedWith(
            compareByDescending<ComputedFuelLog> { it.entry.timestamp }
                .thenByDescending { it.entry.id }
        )
    }

    fun computeMonthlyTrends(
        computedLogs: List<ComputedFuelLog>,
        expenseEntries: List<ExpenseEntry>,
        locale: Locale = Locale.US
    ): List<MonthlyTrendPoint> {
        val keyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        val labelFormat = SimpleDateFormat("MMM yy", locale)

        val logsByMonth = computedLogs.groupBy { keyFormat.format(Date(it.entry.timestamp)) }
        val expensesByMonth = expenseEntries.groupBy { keyFormat.format(Date(it.timestamp)) }

        val allKeys = (logsByMonth.keys + expensesByMonth.keys).sorted()
        return allKeys.map { key ->
            val monthLogs = logsByMonth[key].orEmpty()
            val monthExpenses = expensesByMonth[key].orEmpty()
            val validKmL = monthLogs.mapNotNull { it.kmPerLiter }
            val sampleTimestamp = monthLogs.firstOrNull()?.entry?.timestamp
                ?: monthExpenses.first().timestamp

            MonthlyTrendPoint(
                yearMonthKey = key,
                label = labelFormat.format(Date(sampleTimestamp)),
                avgKmPerLiter = if (validKmL.isNotEmpty()) validKmL.average() else null,
                totalFuelCost = monthLogs.sumOf { it.entry.totalCost },
                totalOtherCost = monthExpenses.sumOf { it.amount },
                totalLiters = monthLogs.sumOf { it.entry.liters }
            )
        }
    }

    fun computeSummary(
        vehicle: Vehicle?,
        fuelEntries: List<FuelEntry>,
        expenseEntries: List<ExpenseEntry>,
        locale: Locale = Locale.US
    ): VehicleSummary {
        val computedLogs = computeFuelLogs(fuelEntries)
        val totalFuelCost = fuelEntries.sumOf { it.totalCost }
        val totalOtherExpenses = expenseEntries.sumOf { it.amount }
        val grandTotal = totalFuelCost + totalOtherExpenses
        val totalLiters = fuelEntries.sumOf { it.liters }

        val allOdometers = buildList {
            if (vehicle != null && vehicle.initialOdometerKm > 0.0) add(vehicle.initialOdometerKm)
            fuelEntries.forEach { add(it.odometerKm) }
            expenseEntries.mapNotNull { it.odometerKm }.forEach { add(it) }
        }
        val latestOdometer = allOdometers.maxOrNull() ?: 0.0

        val fuelOdometers = fuelEntries.map { it.odometerKm }
        val totalDistanceKm = when {
            fuelOdometers.size >= 2 -> (fuelOdometers.max() - fuelOdometers.min()).coerceAtLeast(0.0)
            fuelOdometers.size == 1 && vehicle != null && vehicle.initialOdometerKm > 0.0 ->
                (fuelOdometers.first() - vehicle.initialOdometerKm).coerceAtLeast(0.0)
            else -> 0.0
        }

        val validConsumptions = computedLogs.mapNotNull { it.kmPerLiter }
        val avgKmPerL = if (validConsumptions.isNotEmpty()) validConsumptions.average() else null
        val avgLPer100 = avgKmPerL?.let { if (it > 0.0) 100.0 / it else null }
        val bestKmPerL = validConsumptions.maxOrNull()
        val worstKmPerL = validConsumptions.minOrNull()

        val avgPricePerL = if (totalLiters > 0.0) totalFuelCost / totalLiters else null

        val validCostPerKm = computedLogs.mapNotNull { it.costPerKm }
        val avgFuelCostPerKm = when {
            validCostPerKm.isNotEmpty() -> validCostPerKm.average()
            totalDistanceKm > 0.0 && totalFuelCost > 0.0 -> totalFuelCost / totalDistanceKm
            else -> null
        }

        val avgTotalCostPerKm = if (totalDistanceKm > 0.0 && grandTotal > 0.0) {
            grandTotal / totalDistanceKm
        } else {
            null
        }

        val categoryBreakdown = if (totalOtherExpenses > 0.0) {
            expenseEntries
                .groupBy { it.category }
                .map { (category, list) ->
                    val sum = list.sumOf { it.amount }
                    CategoryTotal(
                        category = category,
                        totalAmount = sum,
                        count = list.size,
                        share = (sum / totalOtherExpenses).toFloat().coerceIn(0f, 1f)
                    )
                }
                .sortedByDescending { it.totalAmount }
        } else {
            emptyList()
        }

        val monthlyTrends = computeMonthlyTrends(computedLogs, expenseEntries, locale)

        return VehicleSummary(
            totalFuelCost = totalFuelCost,
            totalOtherExpenses = totalOtherExpenses,
            grandTotalCost = grandTotal,
            totalLiters = totalLiters,
            totalDistanceKm = totalDistanceKm,
            latestOdometerKm = latestOdometer,
            avgKmPerLiter = avgKmPerL,
            avgLitersPer100Km = avgLPer100,
            avgFuelCostPerKm = avgFuelCostPerKm,
            avgTotalCostPerKm = avgTotalCostPerKm,
            bestKmPerLiter = bestKmPerL,
            worstKmPerLiter = worstKmPerL,
            avgPricePerLiter = avgPricePerL,
            fuelFillCount = fuelEntries.size,
            expenseCount = expenseEntries.size,
            expenseByCategory = categoryBreakdown,
            monthlyTrends = monthlyTrends
        )
    }
}
