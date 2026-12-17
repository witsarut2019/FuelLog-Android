package com.fuellog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.PeriodFilter
import com.fuellog.app.domain.PeriodMode
import com.fuellog.app.domain.VehicleSummary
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

private sealed class RecentItem(val timestamp: Long) {
    class Fuel(val log: ComputedFuelLog) : RecentItem(log.entry.timestamp)
    class Expense(val entry: ExpenseEntry) : RecentItem(entry.timestamp)
}

@Composable
fun DashboardScreen(
    activeVehicle: Vehicle?,
    periodFilter: PeriodFilter,
    summary: VehicleSummary,
    fuelLogs: List<ComputedFuelLog>,
    expenses: List<ExpenseEntry>,
    urgentReminderCount: Int,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onStepPeriodPrevious: () -> Unit,
    onStepPeriodNext: () -> Unit,
    onOpenVehicleSwitcher: () -> Unit,
    onAddVehicle: () -> Unit,
    onLoadDemoData: () -> Unit,
    onQuickAddFuel: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddReminder: () -> Unit,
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
        .sortedByDescending { it.timestamp }
        .take(5)

    val latestFill = fuelLogs.firstOrNull()?.entry

    val carBgRes = com.fuellog.app.data.model.CarCatalog.backgroundDrawableFor(activeVehicle)
    val brandInfo = com.fuellog.app.data.model.CarCatalog.findBrand(activeVehicle.brand)

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle ambient car backdrop behind top of Dashboard
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = carBgRes),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            alpha = 0.10f,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Studio Car Photo Hero Vehicle Card
            item {
                val baseColor = Color(activeVehicle.colorHex)
                val deepShade = lerp(baseColor, Color(0xFF041A14), 0.65f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenVehicleSwitcher)
                ) {
                    // Selected car model photorealistic studio background
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = carBgRes),
                        contentDescription = activeVehicle.name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )

                    // Left-to-right + bottom scrim for crystal-clear typography while showcasing the car on the right
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to deepShade.copy(alpha = 0.90f),
                                    0.48f to deepShade.copy(alpha = 0.68f),
                                    1.0f to deepShade.copy(alpha = 0.18f)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.25f),
                                    0.55f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.68f)
                                )
                            )
                    )

                    Column(modifier = Modifier.padding(20.dp)) {
                        // Brand Pill + Vehicle Name + License Plate Pill + Switch Chevron
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (brandInfo != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(brandInfo.badgeColorHex)
                                ) {
                                    Text(
                                        text = brandInfo.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsCar,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp)
                                )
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
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.32f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = activeVehicle.licensePlate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = strings.selectVehicle,
                                tint = Color.White.copy(alpha = 0.9f)
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        // Total Spend Hero Figure + Fuel Type Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = strings.totalSpend.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.formatCurrency(summary.grandTotalCost),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.38f),
                                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = strings.fuelTypeLabel(activeVehicle.fuelType),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.22f), thickness = 0.8.dp)
                        Spacer(Modifier.height(10.dp))

                        // Bottom Metadata Row: Odometer & Latest Fill-up
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.latestOdometer}: ${strings.formatOdometer(summary.latestOdometerKm)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.95f),
                                fontWeight = FontWeight.SemiBold
                            )
                            if (latestFill != null) {
                                Text(
                                    text = "${strings.formatDate(latestFill.timestamp)} (${strings.formatDecimal(latestFill.liters, 1)} ${strings.unitLiter})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

        // 2. Capsule Period Filter Bar
        item {
            PeriodFilterBar(
                periodFilter = periodFilter,
                onSelectMode = onSelectPeriodMode,
                onStepPrevious = onStepPeriodPrevious,
                onStepNext = onStepPeriodNext
            )
        }

        // 3. Tactile 3-Column Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.LocalGasStation,
                    title = strings.navFuel,
                    subtitle = "+ ${strings.add}",
                    circleColor = MaterialTheme.colorScheme.primary,
                    onClick = onQuickAddFuel,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = strings.navExpenses,
                    subtitle = "+ ${strings.add}",
                    circleColor = Color(0xFFEA580C),
                    onClick = onQuickAddExpense,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.NotificationsActive,
                    title = strings.navReminders,
                    subtitle = "+ ${strings.add}",
                    circleColor = Color(0xFF0284C7),
                    onClick = onQuickAddReminder,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Urgent Reminders Alert Banner
        if (urgentReminderCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenRemindersTab),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${strings.upcomingRemindersAlert} ($urgentReminderCount)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Bento 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val avgKmLText = summary.avgKmPerLiter?.let {
                        "${strings.formatDecimal(it, 2)} ${strings.unitKmPerLiter}"
                    } ?: "—"
                    val avgL100Text = summary.avgLitersPer100Km?.let {
                        "${strings.formatDecimal(it, 2)} ${strings.unitLPer100Km}"
                    }
                    StatCard(
                        title = strings.avgConsumption,
                        value = avgKmLText,
                        subtitle = avgL100Text,
                        accentColor = MaterialTheme.colorScheme.primary,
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
                        accentColor = MaterialTheme.colorScheme.secondary,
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
                        subtitle = "${strings.formatDecimal(summary.totalLiters, 1)} ${strings.unitLiter} (${summary.fuelFillCount} ${strings.fillUpsCount})",
                        accentColor = Color(0xFF0284C7),
                        icon = Icons.Filled.Route,
                        modifier = Modifier.weight(1f)
                    )

                    val avgPriceText = summary.avgPricePerLiter?.let {
                        "${strings.formatDecimal(it, 2)} ${strings.unitPerLiter}"
                    } ?: "—"
                    val bestWorstText = if (summary.bestKmPerLiter != null && summary.worstKmPerLiter != null) {
                        "${strings.formatDecimal(summary.bestKmPerLiter, 1)} / ${strings.formatDecimal(summary.worstKmPerLiter, 1)}"
                    } else null
                    StatCard(
                        title = strings.avgFuelPrice,
                        value = avgPriceText,
                        subtitle = bestWorstText?.let { "${strings.bestWorstConsumption}: $it" },
                        accentColor = Color(0xFF7C3AED),
                        icon = Icons.Filled.LocalOffer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Donut Chart: Fuel vs Other Expenses
        item {
            CostBreakdownDonutCard(
                totalFuelCost = summary.totalFuelCost,
                totalOtherExpenses = summary.totalOtherExpenses
            )
        }

        // 7. Smooth Bezier Monthly Fuel Consumption Trend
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                                    EasyPassLogoBadge(size = 26.dp)
                                } else {
                                    Icon(
                                        imageVector = categoryIcon(cat.category),
                                        contentDescription = null,
                                        tint = Color(cat.category.colorHex),
                                        modifier = Modifier.size(20.dp)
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
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { cat.share },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Color(cat.category.colorHex),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // 10. Recent Activity
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.recentActivity,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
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
                                        FuelStationBadge(stationName = entry.stationName, size = 40.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.stationName.ifBlank { strings.fuelTypeLabel(entry.fuelType) },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${strings.formatDate(entry.timestamp)} • ${strings.formatDecimal(entry.liters, 2)} ${strings.unitLiter}",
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
                                                Text(
                                                    text = "${strings.formatDecimal(kmL, 1)} ${strings.unitKmPerLiter}",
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
                                            size = 40.dp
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
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    thickness = 0.7.dp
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
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    circleColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(circleColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
