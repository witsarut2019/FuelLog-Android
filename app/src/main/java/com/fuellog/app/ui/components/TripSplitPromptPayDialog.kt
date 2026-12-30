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
 * Feature 18: Quick Split Trip Cost + Real Thai PromptPay EMVCo QR Code Generator.
 * Pick fuel & toll bills from the trip, divide by friends, and display a scannable PromptPay QR!
 */
@Composable
fun TripSplitPromptPayDialog(
    fuelEntries: List<FuelEntry>,
    expenses: List<ExpenseEntry>,
    savedPromptPayId: String,
    onSavePromptPayId: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current

    val recentBills = remember(fuelEntries, expenses, isTh) {
        val list = mutableListOf<SplittableBill>()
        fuelEntries.take(8).forEach { f ->
            val st = f.stationName.ifBlank { if (isTh) "เติมน้ำมัน" else "Fuel" }
            list += SplittableBill("f_${f.id}", "⛽ $st", f.totalCost, f.timestamp)
        }
        expenses.filter { it.category in setOf(ExpenseCategory.TOLL, ExpenseCategory.PARKING) }
            .take(8)
            .forEach { e ->
                list += SplittableBill("e_${e.id}", "🛣️ ${e.title}", e.amount, e.timestamp)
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
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF113566).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = Color(0xFF113566))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "หารค่าน้ำมัน & PromptPay QR" else "Split Trip Cost & PromptPay QR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "เลือกบิลน้ำมัน/ทางด่วน หารเพื่อน แล้วสร้าง QR รับเงินทันที" else "Select trip bills & generate scannable Thai PromptPay QR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Selectable Bills
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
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
                                        style = MaterialTheme.typography.labelLarge,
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
                        onValueChange = { extraCostText = it },
                        label = { Text(if (isTh) "ค่าใช้จ่ายเพิ่ม (฿)" else "Extra Cost (฿)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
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
                                style = MaterialTheme.typography.titleSmall,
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
                        // Official PromptPay Blue Header Banner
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
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF475569)
                        )
                        Text(
                            text = String.format(Locale.US, "คนละ ฿%,.2f", perPerson),
                            style = MaterialTheme.typography.headlineMedium,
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
                                "🚗 สรุปหารค่าทริป (FuelLog)\nยอดรวมทั้งหมด: ฿%,.2f (%d คน)\n💸 ตกคนละ: ฿%,.2f\n📱 พร้อมเพย์: %s",
                                grandTotal, peopleCount, perPerson, promptPayInput.ifBlank { "-" }
                            )
                        } else {
                            String.format(
                                Locale.US,
                                "🚗 Trip Cost Split (FuelLog)\nTotal: ฿%,.2f (%d people)\n💸 Per person: ฿%,.2f\n📱 PromptPay: %s",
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
            }
        }
    }
}
