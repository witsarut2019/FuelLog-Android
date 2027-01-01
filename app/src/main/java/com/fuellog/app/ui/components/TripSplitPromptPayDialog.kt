package com.fuellog.app.ui.components

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.domain.PromptPayQrGenerator
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

private data class SplittableBill(
    val key: String,
    val title: String,
    val amountThb: Double,
    val timestamp: Long
)

/**
 * Unified Trip Cost Estimator + Bill Split & Thai PromptPay QR Dialog:
 * - Tab 0: Select actual fuel/toll bills, split by people, generate EMVCo PromptPay QR
 * - Tab 1: Estimate upcoming trip energy/fuel + toll cost per person, with 1-tap send to PromptPay QR
 */
@Composable
fun TripSplitPromptPayDialog(
    fuelEntries: List<FuelEntry>,
    expenses: List<ExpenseEntry>,
    savedPromptPayId: String,
    defaultKmPerUnit: Double? = null,
    defaultPricePerUnit: Double? = null,
    isEvVehicle: Boolean = false,
    onSavePromptPayId: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }

    val recentBills = remember(fuelEntries, expenses, isTh) {
        val list = mutableListOf<SplittableBill>()
        fuelEntries.take(8).forEach { f ->
            val st = f.stationName.ifBlank { if (isTh) "เติมน้ำมัน" else "Fuel" }
            list += SplittableBill("f_${f.id}", st, f.totalCost, f.timestamp)
        }
        expenses.filter { it.category in setOf(ExpenseCategory.TOLL, ExpenseCategory.PARKING) }
            .take(8)
            .forEach { e ->
                list += SplittableBill("e_${e.id}", e.title, e.amount, e.timestamp)
            }
        list.sortedByDescending { it.timestamp }.take(12)
    }

    val checkedMap = remember(recentBills) {
        mutableStateMapOf<String, Boolean>().apply {
            recentBills.take(2).forEach { put(it.key, true) }
        }
    }

    var extraCostText by remember { mutableStateOf("") }
    var peopleCount by remember { mutableIntStateOf(3) }
    var promptPayInput by remember(savedPromptPayId) { mutableStateOf(savedPromptPayId) }

    // Tab 1: Trip Estimator states
    var estDistanceText by remember { mutableStateOf("250") }
    var estRoundTrip by remember { mutableStateOf(true) }
    var estEffText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", defaultKmPerUnit ?: (if (isEvVehicle) 6.5 else 15.0))
        )
    }
    var estPriceText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", defaultPricePerUnit ?: (if (isEvVehicle) 7.5 else 35.85))
        )
    }
    var estTollText by remember { mutableStateOf("0") }

    val selectedBills = recentBills.filter { checkedMap[it.key] == true }
    val extraCost = extraCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val grandTotal = selectedBills.sumOf { it.amountThb } + extraCost
    val perPerson = if (peopleCount > 0) grandTotal / peopleCount else grandTotal

    val payload = remember(promptPayInput, perPerson) {
        if (perPerson > 0.0) PromptPayQrGenerator.buildPayload(promptPayInput, perPerson) else null
    }
    val qrBitmap = remember(payload) {
        payload?.let { PromptPayQrGenerator.renderQrBitmap(it, 520)?.asImageBitmap() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        IosGlassModalCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "คำนวณ & หารค่าทริป QR" else "Trip Estimator & PromptPay QR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "คำนวณค่าน้ำมันล่วงหน้า • หารบิลจริง • สร้าง QR พร้อมเพย์" else "Estimate trip cost • Split bills • Scannable PromptPay QR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Segmented 2-Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        if (isTh) "หารบิลจริง & QR" else "Split Bills & QR",
                        if (isTh) "คำนวณล่วงหน้า" else "Trip Estimator"
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (active) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = idx }
                        ) {
                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    // Selectable Bills
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                    ) {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            if (recentBills.isEmpty()) {
                                Text(
                                    text = if (isTh) "ยังไม่มีบิลล่าสุด — ใส่ยอดรวมในช่องด้านล่างได้เลย" else "No recent bills — enter custom trip cost below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            } else {
                                recentBills.forEachIndexed { idx, bill ->
                                    val isChecked = checkedMap[bill.key] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { checkedMap[bill.key] = !isChecked }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(checked = isChecked, onCheckedChange = { checkedMap[bill.key] = it })
                                        Text(
                                            text = bill.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "฿%,.0f", bill.amountThb),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (idx < recentBills.lastIndex) HorizontalDivider()
                                }
                            }
                        }
                    }

                    // Extra cost + People stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = extraCostText,
                            onValueChange = { extraCostText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(if (isTh) "ค่าใช้จ่ายเพิ่ม (฿)" else "Extra Cost (฿)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                IconButton(
                                    onClick = { if (peopleCount > 1) peopleCount-- },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = null)
                                }
                                Text(
                                    text = if (isTh) "$peopleCount คน" else "$peopleCount pax",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { if (peopleCount < 20) peopleCount++ },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                }
                            }
                        }
                    }

                    // PromptPay ID Input
                    OutlinedTextField(
                        value = promptPayInput,
                        onValueChange = {
                            promptPayInput = it
                            onSavePromptPayId(it)
                        },
                        label = { Text(if (isTh) "เบอร์พร้อมเพย์ (10 หลัก) หรือ เลขบัตรประชาชน (13 หลัก)" else "PromptPay Mobile (10 digits) or National ID (13 digits)") },
                        placeholder = { Text("0812345678") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Per-Person Summary & Scannable PromptPay QR Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF113566))
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "THAI QR PAYMENT • PromptPay พร้อมเพย์",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isTh) {
                                    String.format(Locale.US, "รวม ฿%,.2f ÷ %d คน", grandTotal, peopleCount)
                                } else {
                                    String.format(Locale.US, "Total ฿%,.2f ÷ %d people", grandTotal, peopleCount)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFF475569)
                            )
                            Text(
                                text = String.format(Locale.US, if (isTh) "คนละ ฿%,.2f" else "฿%,.2f / person", perPerson),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFF113566),
                                fontWeight = FontWeight.ExtraBold
                            )

                            if (qrBitmap != null) {
                                Spacer(Modifier.height(8.dp))
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "PromptPay QR Code",
                                    modifier = Modifier
                                        .size(210.dp)
                                        .padding(4.dp)
                                )
                                Text(
                                    text = if (isTh) "สแกนด้วยแอปธนาคารไทยได้ทันที (ระบุยอดอัตโนมัติ)" else "Scan with any Thai banking app (exact amount embedded)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            } else {
                                Text(
                                    text = if (isTh) "กรอกเบอร์พร้อมเพย์ 10 หลัก (ขึ้นต้น 0) หรือเลขบัตร 13 หลัก เพื่อสร้าง QR" else "Enter a valid 10-digit Thai mobile or 13-digit ID to generate QR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    // Share breakdown button
                    Button(
                        onClick = {
                            val shareText = if (isTh) {
                                String.format(
                                    Locale.US,
                                    "สรุปหารค่าทริป (FuelLog)\nยอดรวมทั้งหมด: ฿%,.2f (%d คน)\nตกคนละ: ฿%,.2f\nพร้อมเพย์: %s",
                                    grandTotal, peopleCount, perPerson, promptPayInput.ifBlank { "-" }
                                )
                            } else {
                                String.format(
                                    Locale.US,
                                    "Trip Cost Split (FuelLog)\nTotal: ฿%,.2f (%d people)\nPer person: ฿%,.2f\nPromptPay: %s",
                                    grandTotal, peopleCount, perPerson, promptPayInput.ifBlank { "-" }
                                )
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, if (isTh) "แชร์ยอดหารทริป" else "Share Trip Split"))
                        },
                        enabled = grandTotal > 0.0,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF113566)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isTh) "แชร์สรุปยอดให้เพื่อนในแชต" else "Share Split Summary", fontWeight = FontWeight.Bold)
                    }
                } else {
                    // Tab 1: Interactive Trip Cost Estimator
                    val baseDist = estDistanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val totalDist = if (estRoundTrip) baseDist * 2.0 else baseDist
                    val eff = estEffText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                    val price = estPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val toll = estTollText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val energyNeeded = totalDist / eff
                    val energyCost = energyNeeded * price
                    val estTotalCost = energyCost + toll
                    val estPerPerson = estTotalCost / peopleCount.coerceAtLeast(1)

                    val unitVol = if (isEvVehicle) "kWh" else (if (isTh) "ลิตร" else "L")
                    val unitEff = if (isEvVehicle) (if (isTh) "กม./kWh" else "km/kWh") else strings.unitKmPerLiter
                    val unitPrice = if (isEvVehicle) {
                        if (isTh) "บาท/kWh" else "THB/kWh"
                    } else {
                        if (isTh) "บาท/ลิตร" else "THB/L"
                    }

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
                                        text = strings.formatCurrency(estTotalCost),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isTh) "หาร $peopleCount คน (คนละ)" else "Split ($peopleCount ppl)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = strings.formatCurrency(estPerPerson),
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
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = estDistanceText,
                            onValueChange = { estDistanceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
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
                            androidx.compose.material3.Switch(
                                checked = estRoundTrip,
                                onCheckedChange = { estRoundTrip = it }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = estEffText,
                            onValueChange = { estEffText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(if (isTh) "อัตราสิ้นเปลือง ($unitEff)" else "Efficiency ($unitEff)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = estPriceText,
                            onValueChange = { estPriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(unitPrice) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = estTollText,
                            onValueChange = { estTollText = it.filter { ch -> ch.isDigit() || ch == '.' } },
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
                                    onClick = { if (peopleCount > 1) peopleCount-- },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "$peopleCount " + (if (isTh) "คน" else "ppl"),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { if (peopleCount < 20) peopleCount++ },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            checkedMap.keys.forEach { checkedMap[it] = false }
                            extraCostText = String.format(Locale.US, "%.2f", estTotalCost)
                            selectedTab = 0
                        },
                        enabled = estTotalCost > 0.0,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isTh) "นำยอดนี้ไปสร้าง PromptPay QR" else "Generate PromptPay QR for This Trip",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
