package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class AnomalySeverity { HIGH, MEDIUM, INFO }

data class CarAnomalyInsight(
    val titleTh: String,
    val titleEn: String,
    val detailTh: String,
    val detailEn: String,
    val severity: AnomalySeverity
)

data class MonthlyForecastPoint(
    val yearMonthLabel: String,
    val fuelProjectedThb: Double,
    val fixedScheduledThb: Double,
    val scheduledItems: List<String>
) {
    val totalProjectedThb: Double get() = fuelProjectedThb + fixedScheduledThb
}

data class CashflowForecast12M(
    val months: List<MonthlyForecastPoint>,
    val totalAnnualThb: Double,
    val avgMonthlyThb: Double,
    val peakMonthLabel: String,
    val peakMonthAmountThb: Double
)

/**
 * On-device AI Car Intelligence Engine:
 * - Feature 5: Statistical Anomaly Detection (efficiency drops, station comparison, spend spikes)
 * - Feature 6: Natural Thai/English "Ask My Car" Q&A Assistant
 * - Feature 8: 12-Month Car Cashflow Forecast (fuel baseline + scheduled tax/insurance/service)
 */
object CarAiAnalyzer {

    fun detectAnomalies(
        vehicle: Vehicle?,
        computedLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>,
        summary: VehicleSummary
    ): List<CarAnomalyInsight> {
        val insights = mutableListOf<CarAnomalyInsight>()
        if (vehicle == null) return insights

        // 1. Efficiency drop detection (last 3 valid full-to-full fills vs overall average)
        val validEff = computedLogs.mapNotNull { it.kmPerLiter }.filter { it > 0.0 }
        val baseline = summary.avgKmPerLiter
        if (validEff.size >= 4 && baseline != null && baseline > 0.0) {
            val recentAvg = validEff.take(3).average()
            val dropPct = ((baseline - recentAvg) / baseline) * 100.0
            if (dropPct >= 10.0) {
                insights += CarAnomalyInsight(
                    titleTh = String.format(Locale.US, "รถกินน้ำมันเพิ่มขึ้น %.0f%% ในช่วง 3 ถังล่าสุด", dropPct),
                    titleEn = String.format(Locale.US, "Efficiency dropped %.0f%% in last 3 fills", dropPct),
                    detailTh = String.format(
                        Locale.US,
                        "ค่าเฉลี่ยล่าสุด %.1f กม./ล. (เทียบค่าปกติ %.1f กม./ล.) แนะนำเช็กลมยาง กรองอากาศ หรือตรวจ O2 Sensor",
                        recentAvg,
                        baseline
                    ),
                    detailEn = String.format(
                        Locale.US,
                        "Recent avg %.1f km/L vs baseline %.1f km/L. Check tire pressure, air filter, or O2 sensor.",
                        recentAvg,
                        baseline
                    ),
                    severity = if (dropPct >= 18.0) AnomalySeverity.HIGH else AnomalySeverity.MEDIUM
                )
            } else if (dropPct <= -8.0) {
                insights += CarAnomalyInsight(
                    titleTh = String.format(Locale.US, "ขับประหยัดขึ้น %.0f%% ในช่วงล่าสุด!", abs(dropPct)),
                    titleEn = String.format(Locale.US, "Efficiency improved by %.0f%% recently!", abs(dropPct)),
                    detailTh = String.format(Locale.US, "ค่าเฉลี่ยล่าสุดทำได้ %.1f กม./ล. ยอดเยี่ยมมากครับ", recentAvg),
                    detailEn = String.format(Locale.US, "Recent average reached %.1f km/L — great eco driving!", recentAvg),
                    severity = AnomalySeverity.INFO
                )
            }
        }

        // 2. Station efficiency comparison (which station gives best vs worst km/L)
        val byStation = computedLogs
            .filter { it.entry.stationName.isNotBlank() && (it.kmPerLiter ?: 0.0) > 0.0 }
            .groupBy { it.entry.stationName.trim() }
            .mapValues { (_, list) -> list.mapNotNull { it.kmPerLiter }.average() to list.size }
            .filter { it.value.second >= 1 }
        if (byStation.size >= 2) {
            val best = byStation.maxByOrNull { it.value.first }
            val worst = byStation.minByOrNull { it.value.first }
            if (best != null && worst != null && best.key != worst.key && best.value.first > 0.0) {
                val gapPct = ((best.value.first - worst.value.first) / best.value.first) * 100.0
                if (gapPct >= 8.0) {
                    insights += CarAnomalyInsight(
                        titleTh = "ปั๊ม ${best.key} วิ่งคุ้มกว่า ${worst.key} ${String.format(Locale.US, "%.0f%%", gapPct)}",
                        titleEn = "${best.key} yields ${String.format(Locale.US, "%.0f%%", gapPct)} better km/L than ${worst.key}",
                        detailTh = String.format(
                            Locale.US,
                            "${best.key} เฉลี่ย %.1f กม./ล. ส่วน ${worst.key} เฉลี่ย %.1f กม./ล.",
                            best.value.first,
                            worst.value.first
                        ),
                        detailEn = String.format(
                            Locale.US,
                            "${best.key} averages %.1f km/L vs ${worst.key} at %.1f km/L.",
                            best.value.first,
                            worst.value.first
                        ),
                        severity = AnomalySeverity.INFO
                    )
                }
            }
        }

        // 3. Monthly spend spike check
        val zone = ZoneId.systemDefault()
        val nowYm = YearMonth.now(zone)
        val monthlyTotals = mutableMapOf<YearMonth, Double>()
        computedLogs.forEach { log ->
            val ym = YearMonth.from(Instant.ofEpochMilli(log.entry.timestamp).atZone(zone))
            monthlyTotals[ym] = (monthlyTotals[ym] ?: 0.0) + log.entry.totalCost
        }
        expenses.forEach { exp ->
            val ym = YearMonth.from(Instant.ofEpochMilli(exp.timestamp).atZone(zone))
            monthlyTotals[ym] = (monthlyTotals[ym] ?: 0.0) + exp.amount
        }
        val currentMonthCost = monthlyTotals[nowYm] ?: 0.0
        val pastMonths = monthlyTotals.filterKeys { it != nowYm }.values
        if (pastMonths.size >= 2 && currentMonthCost > 0.0) {
            val pastAvg = pastMonths.average()
            if (pastAvg > 0.0 && currentMonthCost > pastAvg * 1.25) {
                val overPct = ((currentMonthCost - pastAvg) / pastAvg) * 100.0
                insights += CarAnomalyInsight(
                    titleTh = String.format(Locale.US, "ค่าใช้จ่ายเดือนนี้สูงกว่าค่าเฉลี่ย +%.0f%%", overPct),
                    titleEn = String.format(Locale.US, "This month's spend is +%.0f%% above average", overPct),
                    detailTh = String.format(Locale.US, "เดือนนี้จ่ายแล้ว ฿%,.0f (ปกติเฉลี่ย ฿%,.0f/เดือน)", currentMonthCost, pastAvg),
                    detailEn = String.format(Locale.US, "Spent ฿%,.0f this month vs ฿%,.0f/month average.", currentMonthCost, pastAvg),
                    severity = AnomalySeverity.MEDIUM
                )
            }
        }

        if (insights.isEmpty()) {
            insights += CarAnomalyInsight(
                titleTh = "สุขภาพการใช้น้ำมันและค่าใช้จ่ายปกติ",
                titleEn = "Fuel Economy & Spending Look Healthy",
                detailTh = "ยังไม่พบความผิดปกติของอัตราสิ้นเปลืองหรือค่าใช้จ่ายที่พุ่งสูงเกินเกณฑ์ครับ",
                detailEn = "No abnormal efficiency drops or unexpected spending spikes detected.",
                severity = AnomalySeverity.INFO
            )
        }
        return insights
    }

    fun forecastNext12Months(
        computedLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>,
        reminders: List<EvaluatedReminder>,
        locale: Locale
    ): CashflowForecast12M {
        val zone = ZoneId.systemDefault()
        val nowYm = YearMonth.now(zone)

        // Compute average monthly fuel spend from recent active months
        val fuelByMonth = computedLogs.groupBy {
            YearMonth.from(Instant.ofEpochMilli(it.entry.timestamp).atZone(zone))
        }.mapValues { (_, list) -> list.sumOf { it.entry.totalCost } }

        val avgMonthlyFuel = if (fuelByMonth.isNotEmpty()) {
            fuelByMonth.values.average()
        } else {
            2500.0 // sensible baseline when no logs yet
        }

        // Compute average routine monthly expense (tolls, parking, wash)
        val routineCategories = setOf(ExpenseCategory.TOLL, ExpenseCategory.PARKING, ExpenseCategory.CAR_WASH)
        val routineByMonth = expenses.filter { it.category in routineCategories }.groupBy {
            YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone))
        }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val avgRoutineMonthly = if (routineByMonth.isNotEmpty()) routineByMonth.values.average() else 0.0

        // Estimate historical cost per category for scheduled reminders
        val avgInsurance = expenses.filter { it.category == ExpenseCategory.INSURANCE }
            .map { it.amount }.takeIf { it.isNotEmpty() }?.average() ?: 12_000.0
        val avgTaxPrb = expenses.filter { it.category == ExpenseCategory.TAX_REGISTRATION }
            .map { it.amount }.takeIf { it.isNotEmpty() }?.average() ?: 2_200.0
        val avgService = expenses.filter { it.category == ExpenseCategory.MAINTENANCE }
            .map { it.amount }.takeIf { it.isNotEmpty() }?.average() ?: 3_500.0
        val avgTires = expenses.filter { it.category == ExpenseCategory.TIRES_BATTERY }
            .map { it.amount }.takeIf { it.isNotEmpty() }?.average() ?: 4_500.0

        val fmt = DateTimeFormatter.ofPattern("MMM yy", locale)
        val months = (0 until 12).map { offset ->
            val ym = nowYm.plusMonths(offset.toLong())
            var fixedCost = avgRoutineMonthly
            val items = mutableListOf<String>()
            reminders.filter { !it.entry.isCompleted }.forEach { eval ->
                val dueMs = eval.entry.dueDateMillis ?: return@forEach
                val dueYm = YearMonth.from(Instant.ofEpochMilli(dueMs).atZone(zone))
                val matchesMonth = if (dueYm == ym) {
                    true
                } else {
                    val repeatM = eval.entry.repeatMonths
                    repeatM != null && repeatM > 0 && ym.isAfter(dueYm) &&
                        ((ym.year - dueYm.year) * 12 + (ym.monthValue - dueYm.monthValue)) % repeatM == 0
                }
                if (matchesMonth) {
                    val est = when (eval.entry.type) {
                        com.fuellog.app.data.model.ReminderType.INSURANCE -> avgInsurance
                        com.fuellog.app.data.model.ReminderType.TAX_PRB -> avgTaxPrb
                        com.fuellog.app.data.model.ReminderType.TIRES,
                        com.fuellog.app.data.model.ReminderType.BATTERY -> avgTires
                        else -> avgService
                    }
                    fixedCost += est
                    items += eval.entry.title
                }
            }
            MonthlyForecastPoint(
                yearMonthLabel = ym.format(fmt),
                fuelProjectedThb = avgMonthlyFuel,
                fixedScheduledThb = fixedCost,
                scheduledItems = items
            )
        }

        val totalAnnual = months.sumOf { it.totalProjectedThb }
        val peak = months.maxByOrNull { it.totalProjectedThb }
        return CashflowForecast12M(
            months = months,
            totalAnnualThb = totalAnnual,
            avgMonthlyThb = totalAnnual / 12.0,
            peakMonthLabel = peak?.yearMonthLabel ?: "-",
            peakMonthAmountThb = peak?.totalProjectedThb ?: 0.0
        )
    }

    fun answerQuestion(
        question: String,
        vehicle: Vehicle?,
        computedLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>,
        reminders: List<EvaluatedReminder>,
        summary: VehicleSummary,
        isTh: Boolean
    ): String {
        val q = question.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return ""
        val vName = vehicle?.name ?: (if (isTh) "รถของคุณ" else "your car")
        val locale = if (isTh) Locale("th", "TH") else Locale.ENGLISH

        return when {
            q.contains("ทางด่วน") || q.contains("toll") || q.contains("easy pass") || q.contains("m-flow") -> {
                val tolls = expenses.filter { it.category == ExpenseCategory.TOLL }
                val total = tolls.sumOf { it.amount }
                if (isTh) {
                    String.format(Locale.US, "🛣️ ค่าทางด่วนของ %s รวมทั้งหมด ฿%,.0f (%d รายการ)", vName, total, tolls.size)
                } else {
                    String.format(Locale.US, "🛣️ Total tolls for %s: ฿%,.0f (%d entries).", vName, total, tolls.size)
                }
            }
            q.contains("ซ่อม") || q.contains("เช็กระยะ") || q.contains("maintenance") || q.contains("service") -> {
                val maint = expenses.filter { it.category == ExpenseCategory.MAINTENANCE || it.category == ExpenseCategory.TIRES_BATTERY }
                val total = maint.sumOf { it.amount }
                val nextRem = reminders.filter { !it.entry.isCompleted }.minByOrNull { it.entry.dueDateMillis ?: Long.MAX_VALUE }
                if (isTh) {
                    val nextTxt = nextRem?.let { "\n🔔 รอบถัดไป: ${it.entry.title}" } ?: ""
                    String.format(Locale.US, "🔧 ค่าซ่อมบำรุงและยาง/แบตของ %s รวม ฿%,.0f (%d รายการ)%s", vName, total, maint.size, nextTxt)
                } else {
                    val nextTxt = nextRem?.let { "\n🔔 Next due: ${it.entry.title}" } ?: ""
                    String.format(Locale.US, "🔧 Maintenance & tires/battery for %s: ฿%,.0f (%d entries)%s", vName, total, maint.size, nextTxt)
                }
            }
            q.contains("ปั๊ม") || q.contains("คุ้ม") || q.contains("station") || q.contains("brand") -> {
                val ranked = computedLogs
                    .filter { it.entry.stationName.isNotBlank() && (it.kmPerLiter ?: 0.0) > 0.0 }
                    .groupBy { it.entry.stationName.trim() }
                    .map { (name, list) -> name to list.mapNotNull { it.kmPerLiter }.average() }
                    .sortedByDescending { it.second }
                if (ranked.isEmpty()) {
                    if (isTh) "ยังไม่มีข้อมูลชื่อปั๊มพร้อมอัตราสิ้นเปลืองเพียงพอครับ ลองระบุชื่อปั๊มตอนเติมเต็มถังดูนะ"
                    else "Not enough station efficiency data yet. Log station names on full-tank fills!"
                } else {
                    val top = ranked.first()
                    if (isTh) {
                        String.format(Locale.US, "🏆 ปั๊มที่วิ่งคุ้มที่สุดสำหรับ %s คือ **%s** เฉลี่ย %.2f กม./ล.", vName, top.first, top.second)
                    } else {
                        String.format(Locale.US, "🏆 Most efficient station for %s is **%s** at %.2f km/L.", vName, top.first, top.second)
                    }
                }
            }
            q.contains("พยากรณ์") || q.contains("ปีหน้า") || q.contains("ล่วงหน้า") || q.contains("forecast") || q.contains("12") -> {
                val fc = forecastNext12Months(computedLogs, expenses, reminders, locale)
                if (isTh) {
                    String.format(
                        Locale.US,
                        "📈 คาดการณ์ค่าใช้จ่าย 12 เดือนข้างหน้าของ %s รวมประมาณ ฿%,.0f (เฉลี่ย ฿%,.0f/เดือน) เดือนที่จ่ายสูงสุดคือ %s (฿%,.0f)",
                        vName, fc.totalAnnualThb, fc.avgMonthlyThb, fc.peakMonthLabel, fc.peakMonthAmountThb
                    )
                } else {
                    String.format(
                        Locale.US,
                        "📈 12-month projected spend for %s: ฿%,.0f (avg ฿%,.0f/mo). Peak month: %s (฿%,.0f).",
                        vName, fc.totalAnnualThb, fc.avgMonthlyThb, fc.peakMonthLabel, fc.peakMonthAmountThb
                    )
                }
            }
            q.contains("ผิดปกติ") || q.contains("กินน้ำมัน") || q.contains("anomaly") || q.contains("health") -> {
                val list = detectAnomalies(vehicle, computedLogs, expenses, summary)
                list.joinToString("\n• ", prefix = "• ") {
                    if (isTh) "${it.titleTh}: ${it.detailTh}" else "${it.titleEn}: ${it.detailEn}"
                }
            }
            q.contains("กม") || q.contains("กิโล") || q.contains("บาท") || q.contains("cost") || q.contains("เฉลี่ย") -> {
                val cpk = summary.avgTotalCostPerKm ?: summary.avgFuelCostPerKm
                val kpl = summary.avgKmPerLiter
                if (isTh) {
                    String.format(
                        Locale.US,
                        "📊 สรุปต้นทุน %s: ค่าใช้จ่ายรวม ฿%,.0f • เฉลี่ย %s กม./ล. • ต้นทุน %s บาท/กม.",
                        vName,
                        summary.grandTotalCost,
                        kpl?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        cpk?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
                    )
                } else {
                    String.format(
                        Locale.US,
                        "📊 %s summary: Total ฿%,.0f • Avg %s km/L • Cost %s ฿/km.",
                        vName,
                        summary.grandTotalCost,
                        kpl?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        cpk?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
                    )
                }
            }
            else -> {
                if (isTh) {
                    String.format(
                        Locale.US,
                        "🤖 ข้อมูลภาพรวม %s: เติมน้ำมัน %d ครั้ง (฿%,.0f), ค่าใช้จ่ายอื่น %d รายการ (฿%,.0f) — ลองถามเช่น \"ค่าทางด่วนทั้งหมด\", \"ปั๊มไหนวิ่งคุ้มสุด\", \"รถกินน้ำมันผิดปกติไหม\" หรือ \"พยากรณ์ 12 เดือน\" ได้เลยครับ",
                        vName, summary.fuelFillCount, summary.totalFuelCost, summary.expenseCount, summary.totalOtherExpenses
                    )
                } else {
                    String.format(
                        Locale.US,
                        "🤖 %s overview: %d fuel logs (฿%,.0f), %d expenses (฿%,.0f). Try asking about tolls, best station, anomalies, or 12-month forecast!",
                        vName, summary.fuelFillCount, summary.totalFuelCost, summary.expenseCount, summary.totalOtherExpenses
                    )
                }
            }
        }
    }
}
