package com.fuellog.app.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.ui.i18n.LocalStrings

private data class EfficiencyGroupStat(
    val label: String,
    val avgKmPerUnit: Double,
    val avgPricePerUnit: Double,
    val count: Int,
    val isStation: Boolean
)

/**
 * Minimal comparison card showing fuel/energy efficiency grouped by Gas Station or Fuel Type.
 */
@Composable
fun StationFuelComparisonCard(
    fuelLogs: List<ComputedFuelLog>,
    isEvVehicle: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    var byStation by remember { mutableStateOf(true) }

    val validLogs = remember(fuelLogs) {
        fuelLogs.filter { it.kmPerLiter != null && it.kmPerLiter > 0.0 }
    }
    if (validLogs.isEmpty()) return

    val stationStats = remember(validLogs, isTh) {
        validLogs
            .groupBy { log ->
                val raw = log.entry.stationName.trim()
                if (raw.isBlank()) (if (isTh) "ไม่ระบุปั๊ม" else "Unspecified") else raw
            }
            .map { (name, list) ->
                EfficiencyGroupStat(
                    label = name,
                    avgKmPerUnit = list.mapNotNull { it.kmPerLiter }.average(),
                    avgPricePerUnit = list.map { it.entry.pricePerLiter }.average(),
                    count = list.size,
                    isStation = true
                )
            }
            .sortedByDescending { it.avgKmPerUnit }
            .take(5)
    }

    val fuelTypeStats = remember(validLogs, strings) {
        validLogs
            .groupBy { it.entry.fuelType }
            .map { (type, list) ->
                EfficiencyGroupStat(
                    label = strings.fuelTypeLabel(type),
                    avgKmPerUnit = list.mapNotNull { it.kmPerLiter }.average(),
                    avgPricePerUnit = list.map { it.entry.pricePerLiter }.average(),
                    count = list.size,
                    isStation = false
                )
            }
            .sortedByDescending { it.avgKmPerUnit }
            .take(5)
    }

    val activeList = if (byStation) stationStats else fuelTypeStats
    val maxVal = activeList.maxOfOrNull { it.avgKmPerUnit }?.coerceAtLeast(0.1) ?: 1.0
    val effUnit = if (isEvVehicle) {
        if (isTh) "กม./kWh" else "km/kWh"
    } else strings.unitKmPerLiter
    val priceUnit = if (isEvVehicle) {
        if (isTh) "฿/kWh" else "THB/kWh"
    } else {
        if (isTh) "฿/ล." else "THB/L"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTh) "เปรียบเทียบความประหยัด" else "Efficiency Comparison",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        TogglePill(
                            text = if (isTh) "ตามปั๊ม" else "Station",
                            selected = byStation,
                            onClick = { byStation = true }
                        )
                        TogglePill(
                            text = if (isTh) "ชนิดน้ำมัน" else "Fuel",
                            selected = !byStation,
                            onClick = { byStation = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                activeList.forEachIndexed { idx, stat ->
                    val progress = (stat.avgKmPerUnit / maxVal).toFloat().coerceIn(0.08f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stat.isStation) {
                            FuelStationBadge(stationName = stat.label, size = 30.dp)
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stat.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (idx == 0 && activeList.size > 1) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (isTh) "ประหยัดสุด" else "Best",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${strings.formatDecimal(stat.avgKmPerUnit, 2)} $effUnit",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isTh) {
                                    "${stat.count} ครั้ง • เฉลี่ย ${strings.formatDecimal(stat.avgPricePerUnit, 2)} $priceUnit"
                                } else {
                                    "${stat.count} fills • avg ${strings.formatDecimal(stat.avgPricePerUnit, 2)} $priceUnit"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TogglePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
