package com.fuellog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.CarCatalog
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.PeriodFilter
import com.fuellog.app.domain.PeriodMode
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.components.AddEntryDropdownBar
import com.fuellog.app.ui.components.AddEntryOption
import com.fuellog.app.ui.components.RealCarMotionStage
import com.fuellog.app.ui.components.CostBreakdownDonutCard
import com.fuellog.app.ui.components.EasyPassLogoBadge
import com.fuellog.app.ui.components.EmptyVehicleState
import com.fuellog.app.ui.components.ExpenseItemBadge
import com.fuellog.app.ui.components.FuelStationBadge
import com.fuellog.app.ui.components.MonthlyConsumptionTrendCard
import com.fuellog.app.ui.components.MonthlySpendBarChartCard
import com.fuellog.app.ui.components.PeriodFilterBar
import com.fuellog.app.ui.components.StatCard
import com.fuellog.app.ui.components.categoryIcon
import com.fuellog.app.ui.i18n.LocalStrings

private sealed class RecentItem(val timestamp: Long, val entryId: Long) {
    class Fuel(val log: ComputedFuelLog) : RecentItem(log.entry.timestamp, log.entry.id)
    class Expense(val entry: ExpenseEntry) : RecentItem(entry.timestamp, entry.id)
}

@Composable
fun DashboardScreen(
    activeVehicle: Vehicle?,
    periodFilter: PeriodFilter,
    availableYears: List<Int>,
    monthlyBudgetThb: Double? = null,
    currentMonthSpend: Double = 0.0,
    summary: VehicleSummary,
    fuelLogs: List<ComputedFuelLog>,
    expenses: List<ExpenseEntry>,
    urgentReminderCount: Int,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onSelectPeriodYear: (Int) -> Unit,
    onSelectPeriodMonth: (Int) -> Unit,
    onStepPeriodPrevious: () -> Unit,
    onStepPeriodNext: () -> Unit,
    onOpenVehicleSwitcher: () -> Unit,
    onAddVehicle: () -> Unit,
    onLoadDemoData: () -> Unit,
    onSelectAddEntryOption: (AddEntryOption) -> Unit,
    onSaveMonthlyBudget: (Double?) -> Unit = {},
    onOpenThaiFuelPrices: () -> Unit = {},
    onOpenCarMode: () -> Unit = {},
    onOpenObd2Scanner: () -> Unit = {},
    onOpenAskCarAi: () -> Unit = {},
    onOpenExpenseClaim: () -> Unit = {},
    onOpenEvChargerMap: () -> Unit = {},
    onOpenThaiHub: () -> Unit = {},
    onOpenEcoWrapped: () -> Unit = {},
    onOpenTripSplitPromptPay: () -> Unit = {},
    onOpenToolsHub: () -> Unit = {},
    onOpenTripCalculator: () -> Unit = {},
    onOpenGlovebox: () -> Unit = {},
    onOpenFuelHistoryMap: () -> Unit = {},
    onOpenVehicleCompare: () -> Unit = {},
    onOpenFuelTab: () -> Unit,
    onOpenExpensesTab: () -> Unit,
    onOpenRemindersTab: () -> Unit
) {
    val strings = LocalStrings.current

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyVehicleState(
                onAddVehicle = onAddVehicle,
                onLoadDemoData = onLoadDemoData
            )
        }
        return
    }

    val recentItems = (fuelLogs.map { RecentItem.Fuel(it) } + expenses.map { RecentItem.Expense(it) })
        .sortedWith(compareByDescending<RecentItem> { it.timestamp }.thenByDescending { it.entryId })
        .take(5)

    val bodyStyle = CarCatalog.bodyStyleFor(activeVehicle)
    val carImageRes = CarCatalog.imageResFor(activeVehicle)
    val brandInfo = CarCatalog.findBrand(activeVehicle.brand)
    val bodyLabel = if (strings.language == AppLanguage.TH) bodyStyle.thLabel else bodyStyle.enLabel

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Minimal Real-Car Photorealistic Driving Hero Stage
        item {
            val isCarDrivingState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenVehicleSwitcher)
            ) {
                // Real photorealistic studio car photo with 60fps spinning wheels & road motion
                RealCarMotionStage(
                    imageRes = carImageRes,
                    accentColor = Color(activeVehicle.colorHex),
                    isDriving = isCarDrivingState.value,
                    modifier = Modifier.matchParentSize()
                )

                // Soft left scrim so numbers stay razor-sharp while car cruises on the right
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xFF0A1118).copy(alpha = 0.82f),
                                0.45f to Color(0xFF0A1118).copy(alpha = 0.35f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                // Subtle Play / Pause driving toggle pill at bottom-right
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 44.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { isCarDrivingState.value = !isCarDrivingState.value }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isCarDrivingState.value) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Row: Brand Pill + Car Name + License Plate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (brandInfo != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = brandInfo.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = activeVehicle.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (activeVehicle.licensePlate.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = activeVehicle.licensePlate,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = strings.selectVehicle,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Middle: Executive Hero Metric (Tabular Total Spend + Body Style)
                    Column {
                        Text(
                            text = strings.totalSpend,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Text(
                            text = strings.formatCurrency(summary.grandTotalCost),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$bodyLabel • ${strings.fuelTypeLabel(activeVehicle.fuelType)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }

                    // Bottom Strip: Odometer & Avg Efficiency
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.formatOdometer(summary.latestOdometerKm),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.SemiBold
                        )
                        summary.avgKmPerLiter?.let { avg ->
                            val heroUnit = if (activeVehicle.fuelType.isElectric) {
                                if (strings.language == AppLanguage.TH) "กม./kWh" else "km/kWh"
                            } else strings.unitKmPerLiter
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${strings.formatDecimal(avg, 1)} $heroUnit",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color(0xFF6EE7B7),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Minimal Capsule Period Filter with Year & Month Dropdown
        item {
            PeriodFilterBar(
                periodFilter = periodFilter,
                onSelectMode = onSelectPeriodMode,
                onStepPrevious = onStepPeriodPrevious,
                onStepNext = onStepPeriodNext,
                availableYears = availableYears,
                onSelectYear = onSelectPeriodYear,
                onSelectMonth = onSelectPeriodMonth
            )
        }

        // 3. Real-Time Scrolling Today's Thai Fuel Price Ticker (tap to open full board)
        item {
            com.fuellog.app.ui.components.LiveFuelPriceTicker(
                onClick = onOpenThaiFuelPrices
            )
        }

        // 3b. Symmetrical 4-Column Enterprise Glass Command Bar (zero emojis, crisp vector icons)
        item {
            val isTh = strings.language == AppLanguage.TH
            val primaryTint = MaterialTheme.colorScheme.primary
            val commandItems = listOf(
                Triple(Icons.Filled.DirectionsCar, if (isTh) "Car Mode" else "Car Mode", onOpenCarMode),
                Triple(Icons.Filled.AutoAwesome, if (isTh) "AI รถ" else "Car AI", onOpenAskCarAi),
                Triple(Icons.Filled.QrCode2, if (isTh) "หารทริป" else "Split QR", onOpenTripSplitPromptPay),
                Triple(Icons.Filled.GridView, if (isTh) "เครื่องมือ" else "Tools", onOpenToolsHub)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                commandItems.forEach { (icon, label, action) ->
                    com.fuellog.app.ui.components.IosGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 2.dp,
                        onClick = action,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 11.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(primaryTint.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = primaryTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3c. Monthly Budget Card
        item {
            com.fuellog.app.ui.components.MonthlyBudgetCard(
                currentMonthSpend = currentMonthSpend,
                monthlyBudgetThb = monthlyBudgetThb,
                onSaveBudget = onSaveMonthlyBudget
            )
        }

        // 4. iOS Liquid Glass Mini Kanban Reminders Banner
        if (urgentReminderCount > 0) {
            item {
                val isTh = strings.language == AppLanguage.TH
                com.fuellog.app.ui.components.IosGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp,
                    onClick = onOpenRemindersTab
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${strings.upcomingRemindersAlert} ($urgentReminderCount)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isTh) "แตะเพื่อเปิดบอร์ดเช็กระยะ" else "Tap to open Maintenance Board",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                text = "$urgentReminderCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Executive 2x2 KPI Metrics Grid
        item {
            val isEvVehicle = activeVehicle.fuelType.isElectric
            val effUnit = if (isEvVehicle) {
                if (strings.language == AppLanguage.TH) "กม./kWh" else "km/kWh"
            } else strings.unitKmPerLiter
            val per100Unit = if (isEvVehicle) {
                if (strings.language == AppLanguage.TH) "kWh/100 กม." else "kWh/100km"
            } else strings.unitLPer100Km
            val volUnit = if (isEvVehicle) "kWh" else strings.unitLiter
            val kpiPrimary = MaterialTheme.colorScheme.primary
            val kpiSlate = MaterialTheme.colorScheme.onSurfaceVariant

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val avgKmLText = summary.avgKmPerLiter?.let {
                        "${strings.formatDecimal(it, 2)} $effUnit"
                    } ?: "—"
                    val avgL100Text = summary.avgLitersPer100Km?.let {
                        "${strings.formatDecimal(it, 2)} $per100Unit"
                    }
                    StatCard(
                        title = strings.avgConsumption,
                        value = avgKmLText,
                        subtitle = avgL100Text,
                        accentColor = kpiPrimary,
                        icon = Icons.Filled.LocalGasStation,
                        modifier = Modifier.weight(1f)
                    )

                    val fuelCostKmText = summary.avgFuelCostPerKm?.let {
                        "${strings.formatDecimal(it, 2)} ${strings.unitPerKm}"
                    } ?: "—"
                    val totalCostKmText = summary.avgTotalCostPerKm?.let {
                        "${strings.totalCostPerKm}: ${strings.formatDecimal(it, 2)}"
                    }
                    StatCard(
                        title = strings.fuelCostPerKm,
                        value = fuelCostKmText,
                        subtitle = totalCostKmText,
                        accentColor = kpiPrimary,
                        icon = Icons.Filled.Payments,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = strings.totalDistance,
                        value = strings.formatOdometer(summary.totalDistanceKm),
                        subtitle = "${strings.formatDecimal(summary.totalLiters, 1)} $volUnit (${summary.fuelFillCount})",
                        accentColor = kpiSlate,
                        icon = Icons.Filled.Route,
                        modifier = Modifier.weight(1f)
                    )

                    val priceUnit = if (isEvVehicle) "฿/kWh" else strings.unitPerLiter
                    val avgPriceText = summary.avgPricePerLiter?.let {
                        "${strings.formatDecimal(it, 2)} $priceUnit"
                    } ?: "—"
                    val bestWorstText = if (summary.bestKmPerLiter != null && summary.worstKmPerLiter != null) {
                        "${strings.formatDecimal(summary.bestKmPerLiter, 1)} / ${strings.formatDecimal(summary.worstKmPerLiter, 1)}"
                    } else null
                    StatCard(
                        title = if (isEvVehicle) {
                            if (strings.language == AppLanguage.TH) "ค่าไฟเฉลี่ย" else "Avg Energy Price"
                        } else strings.avgFuelPrice,
                        value = avgPriceText,
                        subtitle = bestWorstText?.let { "${strings.bestWorstConsumption}: $it" },
                        accentColor = kpiSlate,
                        icon = Icons.Filled.LocalOffer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5b. EV vs Gas Savings Card (shown for EV vehicles with recorded distance)
        if (activeVehicle.fuelType.isElectric && summary.totalDistanceKm > 0.0) {
            item {
                val isTh = strings.language == AppLanguage.TH
                val benchmarkGasKmPerL = 14.0
                val benchmarkGasPrice = 36.0
                val equivalentGasCost = (summary.totalDistanceKm / benchmarkGasKmPerL) * benchmarkGasPrice
                val savedBaht = (equivalentGasCost - summary.totalFuelCost).coerceAtLeast(0.0)
                val evCostPerKm = summary.totalFuelCost / summary.totalDistanceKm
                val gasCostPerKm = benchmarkGasPrice / benchmarkGasKmPerL
                val savedPercent = if (equivalentGasCost > 0.0) ((savedBaht / equivalentGasCost) * 100.0).toInt() else 0

                com.fuellog.app.ui.components.IosGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isTh) "ประหยัดกว่ารถน้ำมัน" else "EV vs Gas Savings",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            ) {
                                Text(
                                    text = if (isTh) "ประหยัด $savedPercent%" else "Save $savedPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = strings.formatCurrency(savedBaht),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF065F46)
                        )

                        Text(
                            text = if (isTh) {
                                "ค่าไฟจริง ${strings.formatDecimal(evCostPerKm, 2)} ฿/กม. เทียบรถน้ำมัน ~${strings.formatDecimal(gasCostPerKm, 2)} ฿/กม. (อ้างอิง 14 กม./ล. • ฿36/ล.)"
                            } else {
                                "Actual EV ${strings.formatDecimal(evCostPerKm, 2)} ฿/km vs Gas ~${strings.formatDecimal(gasCostPerKm, 2)} ฿/km (14 km/L @ ฿36/L)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 6. Minimal Donut Cost Breakdown
        item {
            CostBreakdownDonutCard(
                totalFuelCost = summary.totalFuelCost,
                totalOtherExpenses = summary.totalOtherExpenses
            )
        }

        // 7. Smooth Bezier Monthly Fuel Economy Trend
        item {
            MonthlyConsumptionTrendCard(trends = summary.monthlyTrends)
        }

        // 8. Monthly Spend Stacked Bar Chart
        item {
            MonthlySpendBarChartCard(trends = summary.monthlyTrends)
        }

        // 9. Expense Breakdown by Category
        if (summary.expenseByCategory.isNotEmpty()) {
            item {
                com.fuellog.app.ui.components.IosGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = strings.expenseByCategory,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(14.dp))
                        summary.expenseByCategory.forEach { cat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (cat.category == ExpenseCategory.TOLL) {
                                    EasyPassLogoBadge(size = 24.dp)
                                } else {
                                    Icon(
                                        imageVector = categoryIcon(cat.category),
                                        contentDescription = null,
                                        tint = Color(cat.category.colorHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.categoryLabel(cat.category),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = strings.formatCurrency(cat.totalAmount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { cat.share },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color(cat.category.colorHex),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // 9b. Efficiency Comparison by Station & Fuel Type
        if (fuelLogs.any { it.kmPerLiter != null }) {
            item {
                com.fuellog.app.ui.components.StationFuelComparisonCard(
                    fuelLogs = fuelLogs,
                    isEvVehicle = activeVehicle.fuelType.isElectric
                )
            }
        }

        // 10. Executive Recent Activity
        item {
            com.fuellog.app.ui.components.IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.recentActivity,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    if (recentItems.isEmpty()) {
                        Text(
                            text = strings.noData,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recentItems.forEachIndexed { idx, item ->
                            when (item) {
                                is RecentItem.Fuel -> {
                                    val entry = item.log.entry
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onOpenFuelTab)
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FuelStationBadge(
                                            stationName = entry.stationName,
                                            size = 38.dp,
                                            isElectric = entry.fuelType.isElectric
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.stationName.ifBlank { strings.fuelTypeLabel(entry.fuelType) },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val unitV = if (entry.fuelType.isElectric) "kWh" else strings.unitLiter
                                            Text(
                                                text = "${strings.formatDate(entry.timestamp)} • ${strings.formatDecimal(entry.liters, 2)} $unitV",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = strings.formatCurrency(entry.totalCost),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            item.log.kmPerLiter?.let { kmL ->
                                                val effU = if (entry.fuelType.isElectric) {
                                                    if (strings.language == AppLanguage.TH) "กม./kWh" else "km/kWh"
                                                } else strings.unitKmPerLiter
                                                Text(
                                                    text = "${strings.formatDecimal(kmL, 1)} $effU",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                is RecentItem.Expense -> {
                                    val entry = item.entry
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onOpenExpensesTab)
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ExpenseItemBadge(
                                            title = entry.title,
                                            vendor = entry.vendor,
                                            category = entry.category,
                                            size = 38.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${strings.formatDate(entry.timestamp)} • ${strings.categoryLabel(entry.category)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = strings.formatCurrency(entry.amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (idx < recentItems.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    thickness = 0.6.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun MinimalActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
