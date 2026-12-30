package com.fuellog.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ExpenseClaimExporter
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

/**
 * Feature 7: Business Travel Expense Claim & Thai Tax/VAT 7% Export Dialog.
 */
@Composable
fun ExpenseClaimDialog(
    vehicle: Vehicle,
    fuelEntries: List<FuelEntry>,
    expenses: List<ExpenseEntry>,
    onExportClaimCsv: (csvContent: String, suggestedFilename: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    val allItems = remember(fuelEntries, expenses, isTh) {
        ExpenseClaimExporter.buildClaimItems(fuelEntries, expenses, isTh)
    }
    val selectedMap = remember(allItems) {
        mutableStateMapOf<String, Boolean>().apply {
            allItems.take(10).forEach { put(it.idKey, true) }
        }
    }

    var employeeName by remember { mutableStateOf("") }
    var companyTaxId by remember { mutableStateOf("") }
    var businessKmText by remember { mutableStateOf("") }
    var ratePerKmText by remember { mutableStateOf("4.50") }

    val selectedItems = allItems.filter { selectedMap[it.idKey] == true }
    val totalActual = selectedItems.sumOf { it.amountThb }
    val totalVat = selectedItems.sumOf { it.vatIncludedThb }
    val businessKm = businessKmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val ratePerKm = ratePerKmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val mileageReimburse = businessKm * ratePerKm

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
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
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isTh) "เบิกค่าเดินทาง & ใบกำกับภาษี" else "Expense Claim & Tax Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "เลือกรายการเบิกบริษัท คำนวณ VAT 7% และค่ากิโลเมตร" else "Select business items, VAT 7%, & mileage claim",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Claimant Info
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = employeeName,
                        onValueChange = { employeeName = it },
                        label = { Text(if (isTh) "ชื่อผู้เบิก" else "Employee") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = companyTaxId,
                        onValueChange = { companyTaxId = it },
                        label = { Text(if (isTh) "บริษัท / Tax ID" else "Company / Tax ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Optional Mileage Reimbursement Calculator
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = businessKmText,
                        onValueChange = { businessKmText = it },
                        label = { Text(if (isTh) "ระยะทางงาน (กม.)" else "Business km") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ratePerKmText,
                        onValueChange = { ratePerKmText = it },
                        label = { Text(if (isTh) "อัตรา (฿/กม.)" else "Rate (฿/km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Summary Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (isTh) "ยอดเบิกตามใบเสร็จ (${selectedItems.size} รายการ)" else "Receipt Claim (${selectedItems.size} items)",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = String.format(Locale.US, "฿%,.2f", totalActual),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (isTh) "ภาษีมูลค่าเพิ่ม 7% โดยประมาณ" else "Estimated VAT 7% included",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "฿%,.2f", totalVat),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (mileageReimburse > 0.0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = if (isTh) "ค่าชดเชยตามระยะทาง" else "Mileage Allowance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669)
                                )
                                Text(
                                    text = String.format(Locale.US, "฿%,.2f", mileageReimburse),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                            }
                        }
                    }
                }

                // Selectable Receipts List
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        if (allItems.isEmpty()) {
                            Text(
                                text = if (isTh) "ยังไม่มีรายการค่าน้ำมันหรือค่าทางด่วนในช่วงนี้" else "No claimable fuel or toll entries yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        } else {
                            allItems.forEachIndexed { idx, item ->
                                val checked = selectedMap[item.idKey] == true
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedMap[item.idKey] = !checked }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { selectedMap[item.idKey] = it }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.typeLabel} • ${item.vendor}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.description + if (item.hasReceiptPhoto) " 📷" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = String.format(Locale.US, "฿%,.0f", item.amountThb),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (idx < allItems.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val csv = ExpenseClaimExporter.exportClaimCsv(
                            vehicle = vehicle,
                            employeeName = employeeName,
                            companyOrTaxId = companyTaxId,
                            selectedItems = selectedItems,
                            businessKm = businessKm,
                            ratePerKmThb = ratePerKm
                        )
                        val safeName = vehicle.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        onExportClaimCsv(csv, "FuelLog_Claim_${safeName}.csv")
                    },
                    enabled = selectedItems.isNotEmpty() || mileageReimburse > 0.0,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isTh) "📤 ส่งออกเอกสารเบิกค่าเดินทาง (CSV / Excel)" else "📤 Export Expense Claim (CSV / Excel)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
