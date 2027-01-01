package com.fuellog.app.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.car.BluetoothCarHelper
import com.fuellog.app.car.CarBluetoothReceiver
import com.fuellog.app.car.PairedBluetoothDeviceInfo
import com.fuellog.app.car.ParsedVoiceFuelCommand
import com.fuellog.app.car.VoiceFuelCommandParser
import com.fuellog.app.car.WearQuickLogManager
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ThaiFuelPriceBoard
import com.fuellog.app.domain.ThaiFuelPriceService
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

/**
 * Full-screen Driving-Safe Car Mode Cockpit (Android Auto / Car Mode companion).
 * Combines:
 * 1) High-contrast oversized driving UI + live fuel price + Thai/EN Voice Quick-Log
 * 2) Car Bluetooth Auto-Detect Trip & Engine-Off Prompt pairing
 * 3) 1-tap launch to OBD-II ELM327 Live Scanner
 * 4) 1-tap Wear OS Smartwatch Companion card push
 */
@Composable
fun CarModeDialog(
    vehicle: Vehicle?,
    summary: VehicleSummary,
    fuelPriceBoard: ThaiFuelPriceBoard?,
    overdueOrSoonCount: Int,
    carBtName: String?,
    carBtAddress: String?,
    btAutoLogEnabled: Boolean,
    lastTripMinutes: Long?,
    onSelectCarBluetooth: (address: String?, name: String?) -> Unit,
    onToggleBtAutoLog: (Boolean) -> Unit,
    onQuickSaveVoiceFuel: (ParsedVoiceFuelCommand) -> Unit,
    onOpenAddFuel: () -> Unit,
    onOpenObd2Scanner: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current

    var parsedVoice by remember { mutableStateOf<ParsedVoiceFuelCommand?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var showBtPicker by remember { mutableStateOf(false) }
    var pairedDevices by remember { mutableStateOf<List<PairedBluetoothDeviceInfo>>(emptyList()) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                val parsed = VoiceFuelCommandParser.parse(spoken)
                parsedVoice = parsed
                feedbackMessage = if (!parsed.hasActionableAmount) {
                    if (isTh) "ได้ยินว่า \"$spoken\" — ลองระบุจำนวนเงิน เช่น \"แก๊สโซฮอล์ 95 1000 บาท\""
                    else "Heard \"$spoken\" — include cost or liters e.g. \"Gasohol 95 1000 baht\""
                } else {
                    null
                }
            }
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pairedDevices = BluetoothCarHelper.getPairedDevices(context)
            showBtPicker = true
        } else {
            feedbackMessage = if (isTh) "ต้องอนุญาตสิทธิ์ Bluetooth เพื่อเลือกเครื่องเสียงรถยนต์" else "Bluetooth permission is required to pick your car."
        }
    }

    fun openBluetoothPicker() {
        if (BluetoothCarHelper.hasBluetoothConnectPermission(context)) {
            pairedDevices = BluetoothCarHelper.getPairedDevices(context)
            showBtPicker = true
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    fun launchVoiceRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isTh) "th-TH" else "en-US")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isTh) "พูด เช่น เติมแก๊สโซฮอล์ 95 หนึ่งพันบาท ปตท" else "Say e.g. Gasohol 95 1000 baht PTT"
            )
        }
        runCatching { speechLauncher.launch(intent) }.onFailure {
            feedbackMessage = if (isTh) "เครื่องนี้ไม่รองรับการสั่งงานด้วยเสียง (Google Speech)" else "Speech recognition is not available on this device."
        }
    }

    val activeFuelType = vehicle?.fuelType ?: FuelType.GASOHOL_95
    val livePrice = remember(fuelPriceBoard, activeFuelType) {
        fuelPriceBoard?.items?.firstOrNull { it.mappedFuelType == activeFuelType }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        com.fuellog.app.ui.theme.FuelLogTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0F1A), Color(0xFF111827), Color(0xFF090D16))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cockpit Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF007AFF).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsCar,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "CAR MODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF60A5FA),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = vehicle?.name ?: "FuelLog",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                // Live Telemetry / Price Hero Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF1A2333),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeFuelType.isElectric) {
                                    if (isTh) "รถไฟฟ้า EV • ประสิทธิภาพ" else "EV • Efficiency"
                                } else {
                                    strings.fuelTypeLabel(activeFuelType)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF94A3B8)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when {
                                    activeFuelType.isElectric -> {
                                        summary.avgLitersPer100Km?.let { String.format(Locale.US, "%.1f kWh/100km", it) }
                                            ?: "EV Ready"
                                    }
                                    livePrice != null -> String.format(Locale.US, "฿%.2f / ล.", livePrice.priceToday)
                                    else -> "฿35.85 / ล."
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            livePrice?.let { lp ->
                                if (lp.diffTomorrow != 0.0) {
                                    val arrow = if (lp.diffTomorrow > 0) "▲" else "▼"
                                    val diffColor = if (lp.diffTomorrow > 0) Color(0xFFF87171) else Color(0xFF34D399)
                                    Text(
                                        text = if (isTh) {
                                            String.format(Locale.US, "พรุ่งนี้ %s %+.2f ฿", arrow, lp.diffTomorrow)
                                        } else {
                                            String.format(Locale.US, "Tomorrow %s %+.2f ฿", arrow, lp.diffTomorrow)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = diffColor
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isTh) "อัตราสิ้นเปลือง" else "Avg Economy",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = summary.avgKmPerLiter?.let { String.format(Locale.US, "%.1f กม./ล.", it) } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399)
                            )
                            if (overdueOrSoonCount > 0) {
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFEF4444).copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = if (isTh) "⚠️ แจ้งเตือนเช็กระยะ $overdueOrSoonCount" else "⚠️ $overdueOrSoonCount Service Due",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFCA5A5),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Oversized Voice Quick-Log Button
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF007AFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { launchVoiceRecognizer() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = if (isTh) "สั่งบันทึกด้วยเสียง" else "Voice Quick-Log",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isTh) "พูด เช่น \"เติมแก๊สโซฮอล์ 95 หนึ่งพันบาท ปตท\"" else "Say \"Gasohol 95 1000 baht PTT\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Parsed Voice Preview Card (1-tap confirm)
                parsedVoice?.takeIf { it.hasActionableAmount }?.let { pv ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF064E3B),
                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isTh) "🎙️ ตรวจพบคำสั่งเสียง:" else "🎙️ Voice Command Ready:",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF6EE7B7),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "\"${pv.rawText}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            val summaryChips = buildList {
                                pv.fuelType?.let { add(strings.fuelTypeLabel(it)) }
                                pv.totalCostThb?.let { add(String.format(Locale.US, "฿%,.0f", it)) }
                                pv.litersOrKwh?.let { add(String.format(Locale.US, "%.2f ล./kWh", it)) }
                                pv.odometerKm?.let { add(String.format(Locale.US, "ไมล์ %,.0f กม.", it)) }
                                pv.stationName?.let { add(it) }
                            }.joinToString(" • ")
                            Text(
                                text = summaryChips,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { parsedVoice = null }) {
                                    Text(strings.cancel, color = Color(0xFFA7F3D0))
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        onQuickSaveVoiceFuel(pv)
                                        parsedVoice = null
                                        feedbackMessage = if (isTh) "✅ บันทึกรายการจากเสียงเรียบร้อยแล้ว!" else "✅ Voice fuel log saved!"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                ) {
                                    Text(if (isTh) "ยืนยันบันทึกเลย" else "Confirm & Save", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 3 Large Cockpit Action Tiles (Add Fuel, OBD-II Scanner, Wear OS Watch)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CockpitActionTile(
                        icon = Icons.Filled.LocalGasStation,
                        title = if (isTh) "เติมน้ำมัน" else "Add Fuel",
                        subtitle = if (isTh) "เปิดหน้าบันทึก" else "Quick Form",
                        accent = Color(0xFF34C759),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onOpenAddFuel()
                        }
                    )
                    CockpitActionTile(
                        icon = Icons.Filled.Speed,
                        title = "OBD-II",
                        subtitle = if (isTh) "สแกนรถสด" else "Live ECU",
                        accent = Color(0xFFFF9500),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenObd2Scanner
                    )
                    CockpitActionTile(
                        icon = Icons.Filled.Watch,
                        title = "Wear OS",
                        subtitle = if (isTh) "ส่งไปนาฬิกา" else "Watch Card",
                        accent = Color(0xFFAF52DE),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val vName = vehicle?.name ?: "FuelLog"
                            val econ = summary.avgKmPerLiter?.let { String.format(Locale.US, "%.1f กม./ล.", it) } ?: "—"
                            val priceTxt = livePrice?.let { String.format(Locale.US, "฿%.2f/ล.", it.priceToday) } ?: ""
                            val summaryLine = if (isTh) "เฉลี่ย $econ $priceTxt" else "Avg $econ $priceTxt"
                            val maintLine = if (overdueOrSoonCount > 0) {
                                if (isTh) "⚠️ แจ้งเตือนเช็กระยะ $overdueOrSoonCount รายการ" else "⚠️ $overdueOrSoonCount service reminders due"
                            } else null
                            val ok = WearQuickLogManager.postWearCompanionCard(
                                context = context,
                                vehicleName = vName,
                                summaryLine = summaryLine.trim(),
                                maintenanceLine = maintLine,
                                isTh = isTh
                            )
                            feedbackMessage = if (ok) {
                                if (isTh) "⌚ ส่งการ์ดบันทึกด่วนไปที่นาฬิกา Wear OS / แถบแจ้งเตือนแล้ว!" else "⌚ Sent quick-log card to Wear OS watch / notification shade!"
                            } else {
                                if (isTh) "กรุณาอนุญาตการแจ้งเตือน (Notifications) ก่อนส่งไปนาฬิกา" else "Please enable Notifications permission first."
                            }
                        }
                    )
                }

                // Feature 2: Car Bluetooth Auto-Detect Trip Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1A2333),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (carBtAddress != null) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                                    contentDescription = null,
                                    tint = if (carBtAddress != null) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isTh) "ตรวจจับทริปด้วย Bluetooth รถ" else "Bluetooth Car Auto-Detect",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (carBtName != null) {
                                            if (isTh) "ผูกกับ: $carBtName" else "Paired: $carBtName"
                                        } else {
                                            if (isTh) "แจ้งเตือนบันทึกอัตโนมัติเมื่อดับเครื่องรถ" else "Auto-prompt quick log when engine turns off"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                            if (carBtAddress != null) {
                                Switch(
                                    checked = btAutoLogEnabled,
                                    onCheckedChange = onToggleBtAutoLog
                                )
                            }
                        }

                        if (lastTripMinutes != null && lastTripMinutes > 0L) {
                            Text(
                                text = if (isTh) "⏱️ ทริปล่าสุดที่ตรวจพบ: $lastTripMinutes นาที" else "⏱️ Last detected trip: $lastTripMinutes min",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF60A5FA)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { openBluetoothPicker() },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = if (carBtAddress == null) {
                                        if (isTh) "เลือก Bluetooth รถ" else "Select Car BT"
                                    } else {
                                        if (isTh) "เปลี่ยนอุปกรณ์" else "Change Car BT"
                                    },
                                    color = Color(0xFF38BDF8),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    CarBluetoothReceiver.postTripEndedAutoLogNotification(
                                        context = context,
                                        carBtName = carBtName ?: (vehicle?.name ?: "My Car"),
                                        durationMinutes = lastTripMinutes ?: 18L,
                                        isTh = isTh
                                    )
                                    feedbackMessage = if (isTh) "🔔 ส่งการแจ้งเตือนทดสอบจบทริปแล้ว!" else "🔔 Sent test trip-ended notification!"
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = if (isTh) "ทดสอบแจ้งเตือน" else "Test Prompt",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Quick Settings Tile Tip
                Text(
                    text = if (isTh) {
                        "เคล็ดลับ: เพิ่มปุ่ม \"FuelLog Car\" ในแถบ Quick Settings ของเครื่อง เพื่อเปิด Car Mode ได้ใน 1 แตะจากทุกหน้าจอ"
                    } else {
                        "Tip: Add the \"FuelLog Car\" Quick Settings tile to launch Car Mode in 1 tap from anywhere."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }
        }
    }

    if (showBtPicker) {
        Dialog(onDismissRequest = { showBtPicker = false }) {
            IosGlassModalCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isTh) "เลือก Bluetooth รถยนต์ของคุณ" else "Select Your Car Bluetooth",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (pairedDevices.isEmpty()) {
                        Text(
                            text = if (isTh) {
                                "ไม่พบอุปกรณ์ Bluetooth ที่จับคู่ไว้ กรุณาเปิด Bluetooth และเชื่อมต่อเครื่องเสียงรถใน Settings ของมือถือก่อนครับ"
                            } else {
                                "No paired Bluetooth devices found. Pair your car audio in Android Settings first."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            pairedDevices.forEachIndexed { idx, dev ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectCarBluetooth(dev.address, dev.name)
                                            showBtPicker = false
                                            feedbackMessage = if (isTh) "🔗 ผูกกับ ${dev.name} แล้ว!" else "🔗 Paired with ${dev.name}!"
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bluetooth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(dev.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(dev.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (idx < pairedDevices.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (carBtAddress != null) {
                            TextButton(onClick = {
                                onSelectCarBluetooth(null, null)
                                showBtPicker = false
                            }) {
                                Text(if (isTh) "ยกเลิกการผูก" else "Unpair", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(onClick = { showBtPicker = false }) {
                            Text(strings.cancel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CockpitActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF1A2333),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 1
            )
        }
    }
}
