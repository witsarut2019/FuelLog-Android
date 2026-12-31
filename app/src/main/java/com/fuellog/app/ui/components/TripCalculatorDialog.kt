package com.fuellog.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

/**
 * Interactive Trip Cost & Fuel Split Calculator pre-filled with the active vehicle's
 * real average efficiency and fuel/energy price.
 */
@Composable
fun TripCalculatorDialog(
    defaultKmPerUnit: Double?,
    defaultPricePerUnit: Double?,
    isEvVehicle: Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    var distanceText by remember { mutableStateOf("250") }
    var isRoundTrip by remember { mutableStateOf(true) }
    var efficiencyText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", defaultKmPerUnit ?: (if (isEvVehicle) 6.5 else 15.0))
        )
    }
    var priceText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", defaultPricePerUnit ?: (if (isEvVehicle) 7.5 else 35.85))
        )
    }
    var tollText by remember { mutableStateOf("0") }
    var passengers by remember { mutableIntStateOf(2) }

    val baseDist = distanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val totalDist = if (isRoundTrip) baseDist * 2.0 else baseDist
    val eff = efficiencyText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val price = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val toll = tollText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val energyNeeded = totalDist / eff
    val energyCost = energyNeeded * price
    val totalTripCost = energyCost + toll
    val perPersonCost = totalTripCost / passengers.coerceAtLeast(1)

    val unitVol = if (isEvVehicle) "kWh" else (if (isTh) "ลิตร" else "L")
    val unitEff = if (isEvVehicle) {
        if (isTh) "กม./kWh" else "km/kWh"
    } else strings.unitKmPerLiter
    val unitPrice = if (isEvVehicle) {
        if (isTh) "บาท/kWh" else "THB/kWh"
    } else {
        if (isTh) "บาท/ลิตร" else "THB/L"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        IosGlassModalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isTh) "คำนวณค่าเดินทาง & หารค่าน้ำมัน" else "Trip Cost & Split Calculator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Live Result Highlight Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (isTh) "ค่าเดินทางรวม (${strings.formatDecimal(totalDist, 0)} กม.)" else "Total Trip (${strings.formatDecimal(totalDist, 0)} km)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = strings.formatCurrency(totalTripCost),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isTh) "หาร $passengers คน (คนละ)" else "Split ($passengers ppl)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = strings.formatCurrency(perPersonCost),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isTh) {
                                "ใช้พลังงาน ${strings.formatDecimal(energyNeeded, 1)} $unitVol (${strings.formatCurrency(energyCost)}) + ทางด่วน ${strings.formatCurrency(toll)}"
                            } else {
                                "Energy ${strings.formatDecimal(energyNeeded, 1)} $unitVol (${strings.formatCurrency(energyCost)}) + Tolls ${strings.formatCurrency(toll)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Distance + Round-trip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (isTh) "ระยะทางขาไป (กม.)" else "One-way Distance (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isTh) "ไป-กลับ" else "Round",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(checked = isRoundTrip, onCheckedChange = { isRoundTrip = it })
                    }
                }

                // Efficiency + Price
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = efficiencyText,
                        onValueChange = { efficiencyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (isTh) "อัตราสิ้นเปลือง ($unitEff)" else "Efficiency ($unitEff)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(unitPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Toll Fee + Passenger Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = tollText,
                        onValueChange = { tollText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (isTh) "ค่าทางด่วนรวม (฿)" else "Total Tolls (THB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            IconButton(
                                onClick = { if (passengers > 1) passengers-- },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "$passengers " + (if (isTh) "คน" else "ppl"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { if (passengers < 12) passengers++ },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
