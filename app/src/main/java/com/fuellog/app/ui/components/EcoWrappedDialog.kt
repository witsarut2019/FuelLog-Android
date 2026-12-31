package com.fuellog.app.ui.components

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.car.EvLiveChargingManager
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.EcoWrappedAnalyzer
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings
import kotlinx.coroutines.delay
import java.time.Year
import java.util.Locale

/**
 * Features 16 & 17 Dialog:
 * - Tab 0: Eco-Driving Score, Badges & Spotify-style "FuelLog Year in Review" (Wrapped)
 * - Tab 1: Live EV Charging Lockscreen Progress Notification + 1-tap Save Charge
 */
@Composable
fun EcoWrappedDialog(
    vehicle: Vehicle?,
    computedLogs: List<ComputedFuelLog>,
    expenses: List<ExpenseEntry>,
    summary: VehicleSummary,
    onSaveEvChargeLog: (kwh: Double, totalCostThb: Double, startSoc: Int, endSoc: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var useCurrentYearOnly by remember { mutableStateOf(false) }
    val currentYear = remember { Year.now().value }

    val report = remember(vehicle, computedLogs, expenses, summary, useCurrentYearOnly) {
        EcoWrappedAnalyzer.buildReport(
            vehicle = vehicle,
            computedLogs = computedLogs,
            expenses = expenses,
            summary = summary,
            targetYear = if (useCurrentYearOnly) currentYear else null
        )
    }

    // Feature 16: Live EV Charging Session state
    var isChargingLive by remember { mutableStateOf(false) }
    var startSocText by remember { mutableStateOf("25") }
    var targetSocText by remember { mutableStateOf("80") }
    var batteryKwhText by remember { mutableStateOf("60") }
    var powerKwText by remember { mutableStateOf("60") }
    var tariffText by remember { mutableStateOf("7.5") }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var liveNotice by remember { mutableStateOf<String?>(null) }

    val liveState = EvLiveChargingManager.computeLiveState(
        vehicleName = vehicle?.name ?: "EV",
        startSocPct = startSocText.toIntOrNull()?.coerceIn(1, 95) ?: 25,
        targetSocPct = targetSocText.toIntOrNull()?.coerceIn(20, 100) ?: 80,
        batteryKwh = batteryKwhText.toDoubleOrNull() ?: 60.0,
        powerKw = powerKwText.toDoubleOrNull() ?: 60.0,
        tariffPerKwh = tariffText.toDoubleOrNull() ?: 7.5,
        elapsedSeconds = elapsedSeconds
    )

    LaunchedEffect(isChargingLive) {
        while (isChargingLive) {
            EvLiveChargingManager.postOrUpdateNotification(context, liveState, isTh)
            delay(5_000L)
            elapsedSeconds += 5L
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        com.fuellog.app.ui.theme.FuelLogTheme(darkTheme = true) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0B1120),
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
                // Header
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
                                .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Eco, contentDescription = null, tint = Color(0xFF34D399))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "Eco Score & สรุปประจำปี" else "Eco Score & Year in Review",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isTh) "FuelLog Wrapped • สถานะชาร์จ EV หน้าจอล็อก" else "FuelLog Wrapped • Live EV Charging",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
                    }
                }

                // Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        if (isTh) "Eco & Wrapped" else "Eco & Wrapped",
                        if (isTh) "Live EV Charge" else "Live EV Charge"
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) Color(0xFF10B981) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = idx }
                        ) {
                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == 0) {
                        // Year toggle chip
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to (if (isTh) "ทั้งหมด" else "All-Time"), true to "$currentYear").forEach { (yearOnly, lbl) ->
                                val active = useCurrentYearOnly == yearOnly
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (active) Color(0xFF34D399) else Color(0xFF1E293B),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { useCurrentYearOnly = yearOnly }
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color(0xFF064E3B) else Color(0xFFCBD5E1),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Hero Wrapped Gradient Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF065F46), Color(0xFF0F766E), Color(0xFF1D4ED8))
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "FUELLOG WRAPPED • ${report.yearLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA7F3D0),
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (isTh) report.ecoTierTh else report.ecoTierEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (isTh) {
                                            String.format(Locale.US, "🛣️ วิ่งไปแล้ว %,.0f กม.\n(≈ กทม.–เชียงใหม่ %.1f รอบ)", report.totalDistanceKm, report.bkkToChiangMaiTrips)
                                        } else {
                                            String.format(Locale.US, "🛣️ Driven %,.0f km\n(≈ %.1f BKK–CNX trips)", report.totalDistanceKm, report.bkkToChiangMaiTrips)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(78.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${report.ecoScore}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color(0xFF6EE7B7),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text("ECO", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                        }

                        // Wrapped Stat Cards
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WrappedMiniStat(
                                label = if (isTh) "ค่าใช้จ่ายรวม" else "Total Spend",
                                value = String.format(Locale.US, "฿%,.0f", report.totalSpendThb),
                                accent = Color(0xFF60A5FA),
                                modifier = Modifier.weight(1f)
                            )
                            WrappedMiniStat(
                                label = if (report.isEv) (if (isTh) "ลด CO₂ ได้" else "CO₂ Saved") else (if (isTh) "ปั๊มประจำ" else "Top Station"),
                                value = if (report.isEv) {
                                    String.format(Locale.US, "%,.0f กก.", report.co2SavedVsPetrolKg)
                                } else {
                                    report.favoriteStation ?: "—"
                                },
                                accent = Color(0xFF34D399),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (report.co2SavedVsPetrolKg > 5.0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF064E3B),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isTh) {
                                        String.format(Locale.US, "🌳 คุณช่วยลดก๊าซ CO₂ ไปแล้ว %,.0f กก. เทียบเท่าการปลูกต้นไม้ %d ต้น!", report.co2SavedVsPetrolKg, report.equivalentTrees)
                                    } else {
                                        String.format(Locale.US, "🌳 You saved %,.0f kg CO₂ — equal to planting %d trees!", report.co2SavedVsPetrolKg, report.equivalentTrees)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFA7F3D0),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Badges
                        Text(
                            text = if (isTh) "🏅 เหรียญรางวัลความสำเร็จ (Badges)" else "🏅 Driver Badges",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            report.badges.forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (badge.unlocked) Color(0xFF1E293B) else Color(0xFF111827),
                                    border = BorderStroke(
                                        1.dp,
                                        if (badge.unlocked) Color(0xFF34D399).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${badge.emoji}  ${if (isTh) badge.titleTh else badge.titleEn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (badge.unlocked) Color.White else Color(0xFF64748B),
                                            fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = if (badge.unlocked) "✓" else "🔒",
                                            color = if (badge.unlocked) Color(0xFF34D399) else Color(0xFF475569),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val text = EcoWrappedAnalyzer.buildShareableSummary(
                                    vehicleName = vehicle?.name ?: "My Car",
                                    report = report,
                                    isTh = isTh
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, if (isTh) "แชร์ FuelLog Wrapped" else "Share FuelLog Wrapped"))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isTh) "แชร์สรุปประจำปี (Wrapped)" else "Share Year in Review", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Tab 1: Feature 16 — Live EV Charging Progress Notification
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFF38BDF8))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${liveState.currentSocPct}% → ${liveState.targetSocPct}%",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = String.format(Locale.US, "฿%,.1f", liveState.estimatedCostThb),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFF34D399),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (liveState.currentSocPct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = Color(0xFF38BDF8),
                                    trackColor = Color(0xFF0F172A)
                                )
                                Text(
                                    text = if (isTh) {
                                        String.format(Locale.US, "+%.2f kWh • เหลือ ~%d นาที (%.0f kW)", liveState.kwhAdded, liveState.remainingMinutes, liveState.powerKw)
                                    } else {
                                        String.format(Locale.US, "+%.2f kWh • ~%d min left (%.0f kW)", liveState.kwhAdded, liveState.remainingMinutes, liveState.powerKw)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startSocText,
                                onValueChange = { startSocText = it },
                                label = { Text(if (isTh) "แบตเริ่ม (%)" else "Start %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetSocText,
                                onValueChange = { targetSocText = it },
                                label = { Text(if (isTh) "เป้าหมาย (%)" else "Target %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = powerKwText,
                                onValueChange = { powerKwText = it },
                                label = { Text("kW") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = batteryKwhText,
                                onValueChange = { batteryKwhText = it },
                                label = { Text(if (isTh) "แบตรถ (kWh)" else "Battery kWh") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tariffText,
                                onValueChange = { tariffText = it },
                                label = { Text("฿/kWh") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    isChargingLive = !isChargingLive
                                    if (isChargingLive) {
                                        val ok = EvLiveChargingManager.postOrUpdateNotification(context, liveState, isTh)
                                        liveNotice = if (ok) {
                                            if (isTh) "⚡ แสดงแถบ Live Charging บนหน้าจอล็อกแล้ว!" else "⚡ Live Charging progress active on lockscreen!"
                                        } else {
                                            if (isTh) "กรุณาอนุญาตการแจ้งเตือน (Notifications) ก่อน" else "Enable Notifications permission first."
                                        }
                                    } else {
                                        EvLiveChargingManager.cancelNotification(context)
                                        liveNotice = if (isTh) "หยุดแสดงสถานะ Live Charging แล้ว" else "Stopped Live Charging notification."
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isChargingLive) Color(0xFFEF4444) else Color(0xFF007AFF)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (isChargingLive) (if (isTh) "⏹ หยุดชาร์จ" else "⏹ Stop") else (if (isTh) "⚡ เริ่ม Live Charge" else "⚡ Start Live"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    elapsedSeconds += 300L // +5 min fast preview
                                    if (isChargingLive) {
                                        EvLiveChargingManager.postOrUpdateNotification(context, liveState, isTh)
                                    }
                                },
                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("+5 นาที", color = Color(0xFF38BDF8))
                            }
                        }

                        if (liveState.kwhAdded > 0.1) {
                            Button(
                                onClick = {
                                    isChargingLive = false
                                    EvLiveChargingManager.cancelNotification(context)
                                    onSaveEvChargeLog(
                                        liveState.kwhAdded,
                                        liveState.estimatedCostThb,
                                        liveState.startSocPct,
                                        liveState.currentSocPct
                                    )
                                    liveNotice = if (isTh) "✅ บันทึกการชาร์จ EV ลงแอปเรียบร้อย!" else "✅ Saved EV charge log!"
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (isTh) {
                                        String.format(Locale.US, "✅ จบชาร์จ & บันทึก (%.1f kWh • ฿%,.0f)", liveState.kwhAdded, liveState.estimatedCostThb)
                                    } else {
                                        String.format(Locale.US, "✅ Finish & Log (%.1f kWh • ฿%,.0f)", liveState.kwhAdded, liveState.estimatedCostThb)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        liveNotice?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD))
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WrappedMiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E293B),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}
