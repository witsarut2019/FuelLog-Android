package com.fuellog.app.ui.components

import android.Manifest
import android.os.Build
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
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.car.BluetoothCarHelper
import com.fuellog.app.car.DtcSeverity
import com.fuellog.app.car.Obd2Elm327Client
import com.fuellog.app.car.Obd2TelemetrySnapshot
import com.fuellog.app.car.PairedBluetoothDeviceInfo
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.ui.i18n.LocalStrings
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Interactive OBD-II (ELM327 Bluetooth) Live Telemetry & Thai DTC Fault Code Scanner Dialog.
 * Supports real ELM327 Bluetooth RFCOMM dongles + offline Demo simulator.
 */
@Composable
fun Obd2ScannerDialog(
    latestVehicleOdometerKm: Double,
    onUseOdometerForFuelLog: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pairedDevices by remember { mutableStateOf<List<PairedBluetoothDeviceInfo>>(emptyList()) }
    var selectedDevice by remember { mutableStateOf<PairedBluetoothDeviceInfo?>(null) }
    var showDeviceList by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var snapshot by remember { mutableStateOf<Obd2TelemetrySnapshot?>(null) }

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pairedDevices = BluetoothCarHelper.getPairedDevices(context)
            showDeviceList = true
        } else {
            statusText = if (isTh) "ต้องอนุญาตสิทธิ์ Bluetooth เพื่อเชื่อมต่อตัวอ่าน OBD-II" else "Bluetooth permission required for OBD-II dongle."
        }
    }

    fun scanDevice(dev: PairedBluetoothDeviceInfo) {
        selectedDevice = dev
        showDeviceList = false
        scope.launch {
            isScanning = true
            statusText = if (isTh) "กำลังเชื่อมต่อ ${dev.name} และอ่านค่า ECU..." else "Connecting to ${dev.name} & reading ECU..."
            val res = Obd2Elm327Client.readSnapshot(context, dev.address)
            isScanning = false
            res.onSuccess { data ->
                snapshot = data
                statusText = if (isTh) "✅ อ่านค่าจาก ${dev.name} สำเร็จ" else "✅ Read telemetry from ${dev.name}"
            }.onFailure { err ->
                statusText = if (isTh) {
                    "ไม่สามารถเชื่อมต่อ ${dev.name} ได้ (${err.message ?: "ตรวจสอบปลั๊ก OBD-II"})"
                } else {
                    "Could not connect to ${dev.name} (${err.message ?: "Check OBD-II plug"})"
                }
            }
        }
    }

    fun openObdPicker() {
        if (BluetoothCarHelper.hasBluetoothConnectPermission(context)) {
            pairedDevices = BluetoothCarHelper.getPairedDevices(context)
            showDeviceList = true
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        com.fuellog.app.ui.theme.FuelLogTheme(darkTheme = true) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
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
                                .background(Color(0xFFFF9500).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null, tint = Color(0xFFFF9500))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "สแกนรถ OBD-II (ELM327)" else "OBD-II Scanner (ELM327)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isTh) "ดึงรอบเครื่อง แบต 12V น้ำหล่อเย็น เลขไมล์ และโค้ดไฟเครื่องยนต์" else "Live RPM, 12V battery, coolant, odometer & DTC codes",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
                    }
                }

                // Connection Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openObdPicker() },
                        enabled = !isScanning,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTh) "เชื่อมต่อ ELM327" else "Connect ELM327",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val includeDtc = snapshot?.dtcCodes?.isEmpty() ?: true
                            snapshot = Obd2Elm327Client.generateDemoSnapshot(
                                baseOdometerKm = latestVehicleOdometerKm,
                                includeSampleDtc = includeDtc
                            )
                            statusText = if (isTh) {
                                "🧪 โหมดจำลอง OBD-II (กดอีกครั้งเพื่อสลับกรณีมี/ไม่มีโค้ดไฟเครื่องยนต์)"
                            } else {
                                "🧪 OBD-II Demo Mode (tap again to toggle sample DTC codes)"
                            }
                        },
                        enabled = !isScanning,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, Color(0xFFFF9500).copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isTh) "🧪 โหมดทดลอง" else "🧪 Demo Mode",
                            color = Color(0xFFFBBF24),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                if (isScanning) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Color(0xFF60A5FA))
                        Spacer(Modifier.width(10.dp))
                        Text(statusText ?: "", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                    }
                } else if (!statusText.isNullOrBlank()) {
                    Text(
                        text = statusText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93C5FD)
                    )
                }

                // Paired OBD Device Picker
                if (showDeviceList) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            if (pairedDevices.isEmpty()) {
                                Text(
                                    text = if (isTh) "ไม่พบอุปกรณ์ Bluetooth ที่จับคู่ไว้ (จับคู่ OBDII / ELM327 ในการตั้งค่ามือถือก่อน)" else "No paired Bluetooth devices found. Pair your ELM327 in Android Settings first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            } else {
                                pairedDevices.forEachIndexed { idx, dev ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { scanDevice(dev) }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(dev.name, style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.Bold)
                                            Text(dev.address, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                        }
                                    }
                                    if (idx < pairedDevices.lastIndex) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Telemetry Grid
                snapshot?.let { data ->
                    if (selectedDevice != null && !data.isDemo) {
                        OutlinedButton(
                            onClick = { scanDevice(selectedDevice!!) },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isTh) "อ่านค่าใหม่ (Refresh)" else "Refresh Live Data", color = Color.White)
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ObdGaugeCard(
                            label = if (isTh) "รอบเครื่อง" else "RPM",
                            value = data.rpm?.let { "%,d".format(Locale.US, it) } ?: "—",
                            unit = "rpm",
                            accent = Color(0xFF60A5FA),
                            modifier = Modifier.weight(1f)
                        )
                        ObdGaugeCard(
                            label = if (isTh) "ความเร็ว" else "Speed",
                            value = data.speedKmh?.toString() ?: "—",
                            unit = "km/h",
                            accent = Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        )
                        ObdGaugeCard(
                            label = if (isTh) "น้ำหล่อเย็น" else "Coolant",
                            value = data.coolantTempC?.toString() ?: "—",
                            unit = "°C",
                            accent = if ((data.coolantTempC ?: 0) >= 105) Color(0xFFEF4444) else Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val battLow = (data.batteryVoltage ?: 14.0) < 12.1
                        ObdGaugeCard(
                            label = if (isTh) "แบตเตอรี่ 12V" else "12V Battery",
                            value = data.batteryVoltage?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                            unit = "V",
                            accent = if (battLow) Color(0xFFEF4444) else Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        )
                        ObdGaugeCard(
                            label = if (isTh) "น้ำมันในถัง" else "Fuel Tank",
                            value = data.fuelLevelPercent?.toString() ?: "—",
                            unit = "%",
                            accent = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f)
                        )
                        ObdGaugeCard(
                            label = if (isTh) "เลขไมล์ ECU" else "ECU Odo",
                            value = data.odometerKm?.let { String.format(Locale.US, "%,.0f", it) } ?: "—",
                            unit = "km",
                            accent = Color(0xFFC084FC),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // DTC Engine Fault Code Diagnostics
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isTh) "ผลการสแกนโค้ดไฟเครื่องยนต์ (DTC)" else "Engine Diagnostic Codes (DTC)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            if (data.dtcCodes.isEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isTh) "ปกติ! ไม่พบโค้ดแจ้งเตือนไฟเครื่องยนต์" else "All clear! No stored DTC fault codes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF6EE7B7)
                                    )
                                }
                            } else {
                                data.dtcCodes.forEach { dtc ->
                                    val badgeColor = when (dtc.severity) {
                                        DtcSeverity.CRITICAL -> Color(0xFFEF4444)
                                        DtcSeverity.WARNING -> Color(0xFFF59E0B)
                                        DtcSeverity.INFO -> Color(0xFF38BDF8)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = badgeColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Warning, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${dtc.code} — ${if (isTh) dtc.titleTh else dtc.titleEn}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = if (isTh) dtc.adviceTh else dtc.adviceEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFE2E8F0)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1-Tap Use Odometer for Fuel Log
                    data.odometerKm?.let { ecuOdo ->
                        Button(
                            onClick = {
                                onDismiss()
                                onUseOdometerForFuelLog(ecuOdo)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (isTh) {
                                    String.format(Locale.US, "⛽ นำเลขไมล์ %,.0f กม. ไปบันทึกเติมน้ำมัน", ecuOdo)
                                } else {
                                    String.format(Locale.US, "⛽ Log Fuel with %,.0f km Odometer", ecuOdo)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ObdGaugeCard(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E293B),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8), maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(unit, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
        }
    }
}
