package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class EcoBadge(
    val emoji: String,
    val titleTh: String,
    val titleEn: String,
    val unlocked: Boolean
)

data class EcoWrappedReport(
    val yearLabel: String,
    val ecoScore: Int, // 0..100
    val ecoTierTh: String,
    val ecoTierEn: String,
    val totalDistanceKm: Double,
    val bkkToChiangMaiTrips: Double,
    val totalFuelOrKwh: Double,
    val totalSpendThb: Double,
    val favoriteStation: String?,
    val favoriteStationCount: Int,
    val co2Kg: Double,
    val co2SavedVsPetrolKg: Double,
    val equivalentTrees: Int,
    val isEv: Boolean,
    val badges: List<EcoBadge>
)

/**
 * Feature 17: Eco-Driving Score, Driver Badges & "FuelLog Year in Review" (Wrapped) Analyzer.
 */
object EcoWrappedAnalyzer {

    private const val BKK_TO_CHIANG_MAI_KM = 695.0

    fun buildReport(
        vehicle: Vehicle?,
        computedLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>,
        summary: VehicleSummary,
        targetYear: Int? = null
    ): EcoWrappedReport {
        val zone = ZoneId.systemDefault()
        val yearLogs = if (targetYear != null) {
            computedLogs.filter {
                Instant.ofEpochMilli(it.entry.timestamp).atZone(zone).year == targetYear
            }
        } else {
            computedLogs
        }
        val yearExpenses = if (targetYear != null) {
            expenses.filter {
                Instant.ofEpochMilli(it.timestamp).atZone(zone).year == targetYear
            }
        } else {
            expenses
        }

        val isEv = vehicle?.fuelType?.isElectric == true
        val totalDistance = yearLogs.sumOf { it.deltaKmFromPrev ?: 0.0 }
            .takeIf { it > 0.0 } ?: summary.totalDistanceKm
        val totalVolume = yearLogs.sumOf { it.entry.liters }
        val totalSpend = yearLogs.sumOf { it.entry.totalCost } + yearExpenses.sumOf { it.amount }

        // Favorite station
        val topStation = yearLogs
            .filter { it.entry.stationName.isNotBlank() }
            .groupingBy { it.entry.stationName.trim() }
            .eachCount()
            .maxByOrNull { it.value }

        // Eco Score (0..100)
        val avgEff = yearLogs.mapNotNull { it.kmPerLiter }.takeIf { it.isNotEmpty() }?.average()
            ?: summary.avgKmPerLiter
        val ecoScore = when {
            isEv -> {
                val kwhPer100 = summary.avgLitersPer100Km ?: 15.5
                (100 - ((kwhPer100 - 12.0) * 3.0).toInt()).coerceIn(72, 99)
            }
            avgEff != null && avgEff > 0.0 -> {
                val benchmark = when (vehicle?.fuelType) {
                    FuelType.HYBRID -> 20.0
                    FuelType.DIESEL_B7, FuelType.DIESEL_PREMIUM -> 13.5
                    else -> 14.0
                }
                val ratio = avgEff / benchmark
                (70 + ((ratio - 1.0) * 45.0).toInt()).coerceIn(35, 99)
            }
            else -> 75
        }

        val (tierTh, tierEn) = when {
            ecoScore >= 90 -> "S+ นักขับรักษ์โลกระดับเทพ" to "S+ Eco Master"
            ecoScore >= 80 -> "A ขับประหยัดยอดเยี่ยม" to "A Eco Driver"
            ecoScore >= 65 -> "B สมดุลมาตรฐานดี" to "B Balanced Driver"
            else -> "C สายซิ่งเท้าหนัก" to "C Spirited Driver"
        }

        // CO2 math:
        // Petrol ~2.31 kg CO2/L, Diesel ~2.68 kg CO2/L, Thai grid EV ~0.45 kg CO2/kWh
        val co2Factor = when (vehicle?.fuelType) {
            FuelType.EV -> 0.45
            FuelType.DIESEL_B7, FuelType.DIESEL_PREMIUM -> 2.68
            FuelType.LPG -> 1.51
            else -> 2.31
        }
        val co2Kg = totalVolume * co2Factor
        val petrolBaselineCo2 = if (totalDistance > 0.0) (totalDistance / 13.5) * 2.31 else 0.0
        val co2Saved = (petrolBaselineCo2 - co2Kg).coerceAtLeast(0.0)
        val trees = (co2Saved / 21.0).toInt().coerceAtLeast(if (isEv && totalDistance > 100) 1 else 0)

        val serviceCount = yearExpenses.count {
            it.category == ExpenseCategory.MAINTENANCE || it.category == ExpenseCategory.TIRES_BATTERY
        }
        val badges = listOf(
            EcoBadge("🌱", "สายรักษ์โลก (Eco 80+)", "Eco Driver 80+", ecoScore >= 80),
            EcoBadge("⚡", "บุกเบิกรถไฟฟ้า EV", "EV Pioneer", isEv),
            EcoBadge("🛣️", "นักเดินทางไกล 3,000+ กม.", "Road Warrior 3k+ km", totalDistance >= 3_000.0),
            EcoBadge("🔧", "สายเป๊ะดูแลรถดี", "Careful Maintainer", serviceCount >= 1),
            EcoBadge("⛽", "นักบันทึกมือโปร 5+ ครั้ง", "Pro Logger 5+ Fills", yearLogs.size >= 5)
        )

        return EcoWrappedReport(
            yearLabel = targetYear?.toString() ?: "All-Time",
            ecoScore = ecoScore,
            ecoTierTh = tierTh,
            ecoTierEn = tierEn,
            totalDistanceKm = totalDistance,
            bkkToChiangMaiTrips = totalDistance / BKK_TO_CHIANG_MAI_KM,
            totalFuelOrKwh = totalVolume,
            totalSpendThb = totalSpend,
            favoriteStation = topStation?.key,
            favoriteStationCount = topStation?.value ?: 0,
            co2Kg = co2Kg,
            co2SavedVsPetrolKg = co2Saved,
            equivalentTrees = trees,
            isEv = isEv,
            badges = badges
        )
    }

    fun buildShareableSummary(vehicleName: String, report: EcoWrappedReport, isTh: Boolean): String {
        return if (isTh) {
            buildString {
                appendLine("🏆 FuelLog Year in Review (${report.yearLabel}) • $vehicleName")
                appendLine("🌿 Eco Score: ${report.ecoScore}/100 (${report.ecoTierTh})")
                appendLine(String.format(Locale.US, "🛣️ ระยะทางรวม: %,.0f กม. (≈ กทม.–เชียงใหม่ %.1f รอบ)", report.totalDistanceKm, report.bkkToChiangMaiTrips))
                appendLine(String.format(Locale.US, "💰 ค่าใช้จ่ายรวม: ฿%,.0f", report.totalSpendThb))
                report.favoriteStation?.let {
                    appendLine("⛽ ปั๊มประจำ: $it (${report.favoriteStationCount} ครั้ง)")
                }
                if (report.co2SavedVsPetrolKg > 5.0) {
                    appendLine(String.format(Locale.US, "🌳 ลด CO₂ ได้ %,.0f กก. (เทียบเท่าปลูกต้นไม้ %d ต้น)", report.co2SavedVsPetrolKg, report.equivalentTrees))
                }
            }.trim()
        } else {
            buildString {
                appendLine("🏆 FuelLog Year in Review (${report.yearLabel}) • $vehicleName")
                appendLine("🌿 Eco Score: ${report.ecoScore}/100 (${report.ecoTierEn})")
                appendLine(String.format(Locale.US, "🛣️ Distance: %,.0f km", report.totalDistanceKm))
                appendLine(String.format(Locale.US, "💰 Total Spend: ฿%,.0f", report.totalSpendThb))
                report.favoriteStation?.let {
                    appendLine("⛽ Favorite Station: $it (${report.favoriteStationCount}x)")
                }
                if (report.co2SavedVsPetrolKg > 5.0) {
                    appendLine(String.format(Locale.US, "🌳 Saved %,.0f kg CO₂ (≈ %d trees)", report.co2SavedVsPetrolKg, report.equivalentTrees))
                }
            }.trim()
        }
    }
}
