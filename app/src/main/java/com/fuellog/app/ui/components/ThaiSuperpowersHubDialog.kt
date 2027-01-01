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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ThaiFuelPriceBoard
import com.fuellog.app.domain.ThaiFuelPriceService
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale
import kotlin.math.abs

/**
 * Thailand-First Superpowers Hub Dialog:
 * - Tab 0 (Feature 9): Easy Pass / M-Flow Balance Tracker, Quick Toll Deduct & Low-Balance Alert
 * - Tab 1 (Feature 11): Tonight's Tank-Specific Fuel Price Alert Simulator & Savings Calculator
 * - Tab 2 (Feature 12): Verified Digital Service Book (Resale PDF Export)
 */
@Composable
fun ThaiSuperpowersHubDialog(
    vehicle: Vehicle,
    latestOdometerKm: Double,
    summary: VehicleSummary,
    expenses: List<ExpenseEntry>,
    easyPassBalanceThb: Double,
    easyPassLowAlertThb: Double,
    onTopUpEasyPass: (Double) -> Unit,
    onDeductTollAndLog: (amount: Double, label: String, isMFlow: Boolean) -> Unit,
    onTestTankPriceAlert: () -> Unit,
    onExportServiceBookPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    var selectedTab by remember { mutableIntStateOf(0) }
    var fuelBoard by remember { mutableStateOf<ThaiFuelPriceBoard?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        fuelBoard = ThaiFuelPriceService.fetchPrices(forceRefresh = false)
    }

    val isLowBalance = easyPassBalanceThb <= easyPassLowAlertThb
    val tollExpenses = remember(expenses) { expenses.filter { it.category == ExpenseCategory.TOLL } }
    val serviceExpenses = remember(expenses) {
        expenses.filter {
            it.category in setOf(
                ExpenseCategory.MAINTENANCE,
                ExpenseCategory.TIRES_BATTERY,
                ExpenseCategory.INSURANCE,
                ExpenseCategory.TAX_REGISTRATION
            )
        }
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isTh) "ศูนย์รวมฟีเจอร์คนใช้รถในไทย" else "Thailand Driver Hub",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isTh) "Easy Pass / M-Flow • น้ำมันพรุ่งนี้ • สมุดคู่มือรถ" else "Easy Pass / M-Flow • Price Alert • Service Book",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // 3-Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        if (isTh) "Easy Pass" else "Toll Pass",
                        if (isTh) "น้ำมันพรุ่งนี้" else "Price Alert",
                        if (isTh) "คู่มือรถ" else "Service Book"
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
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Feature 9: Easy Pass & M-Flow Tracker
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isLowBalance) Color(0xFFEF4444).copy(alpha = 0.12f) else Color(0xFF0056A6).copy(alpha = 0.12f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isLowBalance) Color(0xFFEF4444).copy(alpha = 0.4f) else Color(0xFF0056A6).copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Toll, contentDescription = null, tint = Color(0xFF0056A6))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Easy Pass / M-Pass",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = String.format(Locale.US, "฿%,.0f", easyPassBalanceThb),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isLowBalance) Color(0xFFDC2626) else Color(0xFF0056A6)
                                        )
                                    }
                                    if (isLowBalance) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (isTh) {
                                                    String.format(Locale.US, "ยอดเงินต่ำกว่า ฿%.0f! แนะนำเติมเงิน Easy Pass", easyPassLowAlertThb)
                                                } else {
                                                    String.format(Locale.US, "Low balance (< ฿%.0f)! Top up Easy Pass soon.", easyPassLowAlertThb)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isTh) {
                                            String.format(Locale.US, "ยอดผ่านทางด่วนที่บันทึกไว้แล้ว: ฿%,.0f (%d ครั้ง)", tollExpenses.sumOf { it.amount }, tollExpenses.size)
                                        } else {
                                            String.format(Locale.US, "Recorded tolls: ฿%,.0f (%d passes)", tollExpenses.sumOf { it.amount }, tollExpenses.size)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = if (isTh) "⚡ หักยอด & บันทึกด่านทางด่วนใน 1 แตะ" else "⚡ 1-Tap Toll Pass & Auto-Log",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val quickTolls = listOf(
                                Triple(25.0, "ทางด่วน ฿25", false),
                                Triple(50.0, "ทางด่วน ฿50", false),
                                Triple(60.0, "ทางด่วน ฿60", false),
                                Triple(30.0, "M-Flow ฿30", true),
                                Triple(60.0, "M-Flow ฿60", true),
                                Triple(90.0, "ทางด่วน ฿90", false)
                            )
                            quickTolls.chunked(3).forEach { rowItems ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { (amt, lbl, isMFlow) ->
                                        OutlinedButton(
                                            onClick = {
                                                onDeductTollAndLog(amt, lbl, isMFlow)
                                                toastMsg = if (isTh) "✅ บันทึก $lbl และหักยอดเรียบร้อย" else "✅ Logged $lbl"
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(lbl, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (isTh) "💳 เติมเงินเข้า Easy Pass" else "💳 Top Up Easy Pass",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(300.0, 500.0, 1000.0).forEach { amt ->
                                    Button(
                                        onClick = {
                                            onTopUpEasyPass(amt)
                                            toastMsg = if (isTh) "💳 เติมเงิน Easy Pass +฿${amt.toInt()} แล้ว" else "💳 Topped up +฿${amt.toInt()}"
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0056A6))
                                    ) {
                                        Text("+฿${amt.toInt()}", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Feature 11: Tank-Specific Tomorrow Fuel Price Alert
                            val tankL = vehicle.tankCapacityLiters?.takeIf { it > 0.0 } ?: 45.0
                            val targetItem = fuelBoard?.items?.firstOrNull { it.mappedFuelType == vehicle.fuelType }
                                ?: fuelBoard?.items?.firstOrNull()
                            val diff = targetItem?.diffTomorrow ?: 0.0
                            val savings = abs(diff) * tankL

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.LocalGasStation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${vehicle.name} • ${vehicle.fuelType.thLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (isTh) {
                                            String.format(Locale.US, "ขนาดถังน้ำมันอ้างอิง: %.0f ลิตร", tankL)
                                        } else {
                                            String.format(Locale.US, "Reference Tank Size: %.0f L", tankL)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (targetItem != null) {
                                        val advice = when {
                                            diff > 0.001 -> if (isTh) {
                                                String.format(Locale.US, "🔥 พรุ่งนี้ขึ้น +%.2f ฿/ล. — เติมคืนนี้ประหยัดทันที ฿%.0f!", diff, savings)
                                            } else {
                                                String.format(Locale.US, "🔥 UP +%.2f/L tomorrow — refill tonight to save ฿%.0f!", diff, savings)
                                            }
                                            diff < -0.001 -> if (isTh) {
                                                String.format(Locale.US, "💚 พรุ่งนี้ลง %.2f ฿/ล. — รอเติมหลัง 05:00 น. ประหยัด ฿%.0f!", diff, savings)
                                            } else {
                                                String.format(Locale.US, "💚 DOWN %.2f/L tomorrow — wait till 05:00 to save ฿%.0f!", diff, savings)
                                            }
                                            else -> if (isTh) {
                                                String.format(Locale.US, "✅ วันนี้ ฿%.2f/ล. (พรุ่งนี้ราคาคงที่ — ถ้าขึ้น 0.60 ฿ จะประหยัดได้ ฿%.0f/ถัง)", targetItem.priceToday, 0.60 * tankL)
                                            } else {
                                                String.format(Locale.US, "✅ Today ฿%.2f/L (unchanged tomorrow — a ฿0.60 hike = ฿%.0f/tank)", targetItem.priceToday, 0.60 * tankL)
                                            }
                                        }
                                        Text(
                                            text = advice,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (diff > 0.001) Color(0xFFDC2626) else Color(0xFF059669)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            onTestTankPriceAlert()
                                            toastMsg = if (isTh) "🔔 ส่งการแจ้งเตือนราคาน้ำมันเจาะจงถังรถของคุณแล้ว!" else "🔔 Sent tank-specific price alert!"
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(if (isTh) "🔔 ทดสอบแจ้งเตือนราคาน้ำมันเจาะจงรถนี้" else "🔔 Test Tank Price Alert Now")
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Feature 12: Digital Service Book (Resale Report PDF)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = Color(0xFF0F766E))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isTh) "สมุดคู่มือประวัติรถดิจิทัล" else "Verified Digital Service Book",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (isTh) {
                                            "รวมประวัติเช็กระยะ ซ่อมบำรุง เปลี่ยนยาง/แบต ประกัน และยืนยันความต่อเนื่องของเลขไมล์เป็นไฟล์ PDF พร้อมส่งให้ผู้ซื้อเพื่อเพิ่มมูลค่าขายต่อ"
                                        } else {
                                            "Compile verified maintenance, tires/battery, insurance, and continuous odometer logs into a resale-ready PDF."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isTh) {
                                            String.format(
                                                Locale.US,
                                                "✓ เลขไมล์ล่าสุด: %,.0f กม.\n✓ ประวัติซ่อม/เช็กระยะ/ประกัน: %d รายการ (รวม ฿%,.0f)",
                                                latestOdometerKm,
                                                serviceExpenses.size,
                                                serviceExpenses.sumOf { it.amount }
                                            )
                                        } else {
                                            String.format(
                                                Locale.US,
                                                "✓ Latest Odometer: %,.0f km\n✓ Service/Insurance Records: %d entries (฿%,.0f)",
                                                latestOdometerKm,
                                                serviceExpenses.size,
                                                serviceExpenses.sumOf { it.amount }
                                            )
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Button(
                                        onClick = onExportServiceBookPdf,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (isTh) "ส่งออกสมุดคู่มือรถ PDF (พร้อมขายต่อ)" else "Export Digital Service Book PDF",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    toastMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
