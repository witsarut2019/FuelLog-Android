package com.fuellog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings

data class VehicleComparisonRow(
    val vehicle: Vehicle,
    val summary: VehicleSummary
)

/**
 * Multi-Vehicle Cost Comparison dialog comparing cost/km, efficiency, fuel/EV spend,
 * and total ownership cost across all vehicles in the user's garage.
 */
@Composable
fun VehicleComparisonDialog(
    rows: List<VehicleComparisonRow>,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    fun effectiveCostPerKm(s: VehicleSummary): Double? = s.avgTotalCostPerKm ?: s.avgFuelCostPerKm

    val sortedRows = rows.sortedBy { effectiveCostPerKm(it.summary) ?: Double.MAX_VALUE }
    val cheapestVehicleId = sortedRows.firstOrNull { (effectiveCostPerKm(it.summary) ?: 0.0) > 0.0 }?.vehicle?.id
    val maxGrandTotal = rows.maxOfOrNull { it.summary.grandTotalCost }?.coerceAtLeast(1.0) ?: 1.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "เปรียบเทียบรถในบ้าน" else "Vehicle Cost Comparison",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "เทียบต้นทุน บาท/กม. และค่าใช้จ่ายรวมทุกคัน" else "Compare cost/km & total spend across vehicles",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (rows.isEmpty()) {
                    Text(
                        text = if (isTh) "ยังไม่มีข้อมูลรถสำหรับเปรียบเทียบ" else "No vehicles to compare yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(sortedRows, key = { it.vehicle.id }) { row ->
                            val isWinner = row.vehicle.id == cheapestVehicleId && sortedRows.size > 1
                            val isEv = row.vehicle.fuelType.isElectric
                            val effUnit = if (isEv) (if (isTh) "กม./kWh" else "km/kWh") else strings.unitKmPerLiter
                            val barRatio = (row.summary.grandTotalCost / maxGrandTotal).toFloat().coerceIn(0.05f, 1f)
                            val cpk = effectiveCostPerKm(row.summary)

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ThaiFuelGradeBadge(fuelType = row.vehicle.fuelType)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = row.vehicle.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (isWinner) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color(0xFF34C759).copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (isTh) "🏆 ประหยัดสุด" else "🏆 Best Cost/km",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF047857),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = if (isTh) "ต้นทุน/กม." else "Cost / km",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = cpk?.let {
                                                    "${strings.formatDecimal(it, 2)} ${strings.unitPerKm}"
                                                } ?: "—",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isWinner) Color(0xFF047857) else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (isTh) "อัตราเฉลี่ย" else "Avg Efficiency",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = row.summary.avgKmPerLiter?.let {
                                                    "${strings.formatDecimal(it, 1)} $effUnit"
                                                } ?: "—",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = if (isTh) "จ่ายรวมทั้งหมด" else "Total Spend",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = strings.formatCurrency(row.summary.grandTotalCost),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    // Visual spend comparison bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barRatio)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (isEv) Color(0xFF007AFF) else Color(0xFFFF9500))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
