package com.fuellog.app.ui.components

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuellog.app.domain.MonthlyTrendPoint
import com.fuellog.app.ui.i18n.LocalStrings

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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                Text(
                    text = strings.unitKmPerLiter,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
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

            Spacer(Modifier.height(8.dp))

            // Selected Month Highlight Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selectedPoint.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.formatDecimal(selectedPoint.avgKmPerLiter ?: 0.0, 2)} ${strings.unitKmPerLiter}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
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

            // Canvas Line Chart
            val values = pointsWithConsumption.map { it.avgKmPerLiter!! }
            val rawMin = values.min()
            val rawMax = values.max()
            val paddingVal = ((rawMax - rawMin) * 0.25).coerceAtLeast(1.0)
            val minVal = (rawMin - paddingVal).coerceAtLeast(0.0)
            val maxVal = rawMax + paddingVal
            val range = (maxVal - minVal).coerceAtLeast(1.0)

            val lineColor = MaterialTheme.colorScheme.primary
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            val surfaceColor = MaterialTheme.colorScheme.surface

            Row(modifier = Modifier.fillMaxWidth()) {
                // Y-axis Labels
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

                // Chart Canvas
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(150.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val horizontalPad = 14f
                    val verticalPad = 12f
                    val chartW = (w - horizontalPad * 2).coerceAtLeast(1f)
                    val chartH = (h - verticalPad * 2).coerceAtLeast(1f)

                    // Horizontal dashed gridlines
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

                    // Area gradient under curve
                    val fillPath = Path().apply {
                        moveTo(coords.first().x, verticalPad + chartH)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, verticalPad + chartH)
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
                            endY = verticalPad + chartH
                        )
                    )

                    // Main trend line
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Points
                    coords.forEachIndexed { idx, offset ->
                        val isSelected = idx == safeIndex
                        if (isSelected) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.22f),
                                radius = 15f,
                                center = offset
                            )
                        }
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 9f else 6.5f,
                            center = offset
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isSelected) 6.5f else 4.5f,
                            center = offset
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Interactive Month Selector Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(pointsWithConsumption) { idx, pt ->
                    val isSelected = idx == safeIndex
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { selectedIndex = idx }
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = strings.monthlySpendChartTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.formatCurrency(selected.totalFuelCost + selected.totalOtherCost),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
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
                    .height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                recentTrends.forEachIndexed { idx, pt ->
                    val isSelected = idx == safeIndex
                    val total = pt.totalFuelCost + pt.totalOtherCost
                    val totalFrac = (total / maxTotal).toFloat().coerceIn(0.06f, 1f)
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
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (otherFrac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(otherFrac)
                                            .background(if (isSelected) otherColor else otherColor.copy(alpha = 0.55f))
                                    )
                                }
                                if (fuelFrac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(fuelFrac)
                                            .background(if (isSelected) fuelColor else fuelColor.copy(alpha = 0.6f))
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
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

