package com.fuellog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fuellog.app.domain.MonthlyTrendPoint
import com.fuellog.app.ui.i18n.LocalStrings
import kotlin.math.roundToInt

/**
 * Donut chart card comparing Fuel Spend vs Other Car Expenses with centered total.
 */
@Composable
fun CostBreakdownDonutCard(
    totalFuelCost: Double,
    totalOtherExpenses: Double,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val grandTotal = totalFuelCost + totalOtherExpenses
    val fuelFrac = if (grandTotal > 0.0) (totalFuelCost / grandTotal).toFloat().coerceIn(0f, 1f) else 0f
    val otherFrac = if (grandTotal > 0.0) (1f - fuelFrac).coerceIn(0f, 1f) else 0f
    val fuelPct = (fuelFrac * 100f).roundToInt()
    val otherPct = if (grandTotal > 0.0) (100 - fuelPct) else 0

    val fuelColor = MaterialTheme.colorScheme.primary
    val otherColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = strings.costBreakdown,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(110.dp)) {
                        val strokeWidth = 14.dp.toPx()
                        val pad = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(pad, pad)

                        // Track ring
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )

                        if (grandTotal > 0.0) {
                            val fuelSweep = fuelFrac * 360f
                            val otherSweep = otherFrac * 360f
                            val gap = if (fuelSweep > 8f && otherSweep > 8f) 4f else 0f

                            if (fuelSweep > 0f) {
                                drawArc(
                                    color = fuelColor,
                                    startAngle = -90f + gap / 2f,
                                    sweepAngle = (fuelSweep - gap).coerceAtLeast(2f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            if (otherSweep > 0f) {
                                drawArc(
                                    color = otherColor,
                                    startAngle = -90f + fuelSweep + gap / 2f,
                                    sweepAngle = (otherSweep - gap).coerceAtLeast(2f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.formatCurrency(grandTotal),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.all,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(fuelColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.fuelSpend,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.formatCurrency(totalFuelCost)} ($fuelPct%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(otherColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.otherExpenses,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.formatCurrency(totalOtherExpenses)} ($otherPct%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smooth Cubic Bezier monthly fuel consumption trend line chart with interactive month selector.
 */
@Composable
fun MonthlyConsumptionTrendCard(
    trends: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val pointsWithConsumption = remember(trends) {
        trends.filter { it.avgKmPerLiter != null }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.monthlyConsumptionChartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = strings.unitKmPerLiter,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (pointsWithConsumption.size < 2) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.chartNotEnoughData,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            var selectedIndex by remember(pointsWithConsumption.size) {
                mutableIntStateOf(pointsWithConsumption.lastIndex)
            }
            val safeIndex = selectedIndex.coerceIn(0, pointsWithConsumption.lastIndex)
            val selectedPoint = pointsWithConsumption[safeIndex]

            Spacer(Modifier.height(10.dp))

            // Selected Month Highlight Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selectedPoint.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.formatDecimal(selectedPoint.avgKmPerLiter ?: 0.0, 2)} ${strings.unitKmPerLiter}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${strings.fuelSpend}: ${strings.formatCurrency(selectedPoint.totalFuelCost)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${strings.formatDecimal(selectedPoint.totalLiters, 1)} ${strings.unitLiter}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val values = pointsWithConsumption.map { it.avgKmPerLiter!! }
            val rawMin = values.min()
            val rawMax = values.max()
            val paddingVal = ((rawMax - rawMin) * 0.25).coerceAtLeast(1.0)
            val minVal = (rawMin - paddingVal).coerceAtLeast(0.0)
            val maxVal = rawMax + paddingVal
            val range = (maxVal - minVal).coerceAtLeast(1.0)

            val lineColor = MaterialTheme.colorScheme.primary
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            val surfaceColor = MaterialTheme.colorScheme.surface

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .height(150.dp)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.formatDecimal(maxVal, 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.formatDecimal((maxVal + minVal) / 2.0, 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.formatDecimal(minVal, 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(150.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val horizontalPad = 14f
                    val verticalPad = 14f
                    val chartW = (w - horizontalPad * 2).coerceAtLeast(1f)
                    val chartH = (h - verticalPad * 2).coerceAtLeast(1f)
                    val baselineY = verticalPad + chartH

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = verticalPad + chartH * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.5f,
                            pathEffect = dashEffect
                        )
                    }

                    val stepX = if (pointsWithConsumption.size > 1) {
                        chartW / (pointsWithConsumption.size - 1)
                    } else 0f

                    val coords = pointsWithConsumption.mapIndexed { idx, pt ->
                        val x = horizontalPad + idx * stepX
                        val normY = ((pt.avgKmPerLiter!! - minVal) / range).toFloat().coerceIn(0f, 1f)
                        val y = verticalPad + chartH * (1f - normY)
                        Offset(x, y)
                    }

                    // Smooth Cubic Bezier Path
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val ctrlX = (p0.x + p1.x) / 2f
                            cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, baselineY)
                        lineTo(coords.first().x, baselineY)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            startY = verticalPad,
                            endY = baselineY
                        )
                    )

                    // Vertical indicator line for selected point
                    val selCoord = coords[safeIndex]
                    drawLine(
                        color = lineColor.copy(alpha = 0.45f),
                        start = Offset(selCoord.x, selCoord.y),
                        end = Offset(selCoord.x, baselineY),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 5.5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    coords.forEachIndexed { idx, offset ->
                        val isSelected = idx == safeIndex
                        if (isSelected) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.22f),
                                radius = 16f,
                                center = offset
                            )
                        }
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 9.5f else 6.5f,
                            center = offset
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isSelected) 6.5f else 4.2f,
                            center = offset
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(pointsWithConsumption) { idx, pt ->
                    val isSelected = idx == safeIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.clickable { selectedIndex = idx }
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlySpendBarChartCard(
    trends: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val recentTrends = remember(trends) {
        trends.filter { it.totalFuelCost > 0.0 || it.totalOtherCost > 0.0 }.takeLast(12)
    }
    if (recentTrends.size < 2) return

    var selectedIndex by remember(recentTrends.size) {
        mutableIntStateOf(recentTrends.lastIndex)
    }
    val safeIndex = selectedIndex.coerceIn(0, recentTrends.lastIndex)
    val selected = recentTrends[safeIndex]
    val maxTotal = recentTrends.maxOf { it.totalFuelCost + it.totalOtherCost }.coerceAtLeast(1.0)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = strings.monthlySpendChartTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.formatCurrency(selected.totalFuelCost + selected.totalOtherCost),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${strings.fuelSpend}: ${strings.formatCurrency(selected.totalFuelCost)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${strings.otherExpenses}: ${strings.formatCurrency(selected.totalOtherCost)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val fuelColor = MaterialTheme.colorScheme.primary
            val otherColor = MaterialTheme.colorScheme.secondary

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                recentTrends.forEachIndexed { idx, pt ->
                    val isSelected = idx == safeIndex
                    val total = pt.totalFuelCost + pt.totalOtherCost
                    val totalFrac = (total / maxTotal).toFloat().coerceIn(0.08f, 1f)
                    val fuelFrac = if (total > 0.0) (pt.totalFuelCost / total).toFloat() else 0f
                    val otherFrac = (1f - fuelFrac).coerceAtLeast(0f)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedIndex = idx },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((96.dp * totalFrac).coerceAtLeast(8.dp))
                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (otherFrac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(otherFrac)
                                            .background(if (isSelected) otherColor else otherColor.copy(alpha = 0.45f))
                                    )
                                }
                                if (fuelFrac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(fuelFrac)
                                            .background(if (isSelected) fuelColor else fuelColor.copy(alpha = 0.5f))
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = pt.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
