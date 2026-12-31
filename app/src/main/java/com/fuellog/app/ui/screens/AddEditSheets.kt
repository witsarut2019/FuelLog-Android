package com.fuellog.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.OdometerIssueSeverity
import com.fuellog.app.domain.OdometerValidationIssue
import com.fuellog.app.domain.OdometerValidator
import com.fuellog.app.ui.components.IosGlassModalCard
import com.fuellog.app.ui.components.LocationPickerDialog
import com.fuellog.app.ui.components.VehicleColorPalette
import com.fuellog.app.ui.components.categoryIcon
import com.fuellog.app.ui.i18n.LocalStrings
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

@Composable
private fun LocationPickerRow(
    latitude: Double?,
    longitude: Double?,
    isTh: Boolean,
    isFuelStation: Boolean,
    onOpenMap: () -> Unit,
    onClearLocation: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onOpenMap,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (latitude != null && longitude != null) {
                    if (isTh) "เปลี่ยนตำแหน่งบนแผนที่ / GPS" else "Change Map / GPS Location"
                } else if (isFuelStation) {
                    if (isTh) "เลือกปั๊มน้ำมันจากแผนที่ / GPS" else "Pick Gas Station on Map / GPS"
                } else {
                    if (isTh) "ปักหมุดสถานที่บนแผนที่ / GPS" else "Pin Location on Map / GPS"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (latitude != null && longitude != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.5f, %.5f", latitude, longitude),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(onClick = onClearLocation, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun mergePickedDateWithTime(pickedUtcMillis: Long, referenceMillis: Long): Long {
    val zone = ZoneId.systemDefault()
    val pickedDate = Instant.ofEpochMilli(pickedUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    val refTime = Instant.ofEpochMilli(referenceMillis).atZone(zone).toLocalTime()
    return pickedDate.atTime(refTime).atZone(zone).toInstant().toEpochMilli()
}

@Composable
private fun OdometerAlertBanner(
    issue: OdometerValidationIssue,
    isTh: Boolean
) {
    val isError = issue.severity == OdometerIssueSeverity.ERROR
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)
    } else {
        Color(0xFFFEF3C7)
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        Color(0xFF92400E)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isTh) issue.messageTh else issue.messageEn,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun OdometerConfirmAlertDialog(
    issue: OdometerValidationIssue,
    isTh: Boolean,
    onGoBack: () -> Unit,
    onSaveAnyway: () -> Unit
) {
    val isDark = com.fuellog.app.ui.components.isGlassDarkTheme()
    AlertDialog(
        onDismissRequest = onGoBack,
        containerColor = if (isDark) Color(0xFA131C2B) else Color(0xFAFFFFFF),
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = if (issue.severity == OdometerIssueSeverity.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    Color(0xFFD97706)
                }
            )
        },
        title = {
            Text(
                text = if (isTh) "แจ้งเตือนเลขไมล์ไม่ต่อเนื่อง" else "Odometer Continuity Alert",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isTh) {
                    "${issue.messageTh}\n\nคุณต้องการกลับไปแก้ไขเลขไมล์ หรือยืนยันบันทึกต่อ?"
                } else {
                    "${issue.messageEn}\n\nWould you like to go back and fix the odometer or save anyway?"
                }
            )
        },
        confirmButton = {
            Button(onClick = onGoBack) {
                Text(if (isTh) "กลับไปแก้ไข" else "Go Back & Fix")
            }
        },
        dismissButton = {
            TextButton(onClick = onSaveAnyway) {
                Text(if (isTh) "บันทึกต่อไป" else "Save Anyway")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelEntryDialog(
    vehicle: Vehicle,
    lastOdometerKm: Double,
    existing: FuelEntry? = null,
    existingFuelEntries: List<FuelEntry> = emptyList(),
    onSave: (FuelEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    var timestamp by remember { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var odometerText by remember {
        mutableStateOf(existing?.odometerKm?.let { formatNumInput(it) } ?: "")
    }
    var litersText by remember {
        mutableStateOf(existing?.liters?.let { formatNumInput(it) } ?: "")
    }
    var pricePerLiterText by remember {
        mutableStateOf(existing?.pricePerLiter?.let { formatNumInput(it) } ?: "")
    }
    var totalCostText by remember {
        mutableStateOf(existing?.totalCost?.let { formatNumInput(it) } ?: "")
    }
    var fuelType by remember { mutableStateOf(existing?.fuelType ?: vehicle.fuelType) }
    var isFullTank by remember { mutableStateOf(existing?.isFullTank ?: true) }
    var isMissedPrevious by remember { mutableStateOf(existing?.isMissedPrevious ?: false) }
    var stationName by remember { mutableStateOf(existing?.stationName ?: "") }
    var latitude by remember { mutableStateOf(existing?.latitude) }
    var longitude by remember { mutableStateOf(existing?.longitude) }
    var receiptPhotoPath by remember { mutableStateOf(existing?.receiptPhotoPath) }
    var chargeType by remember { mutableStateOf(existing?.chargeType ?: "DC_FAST") }
    var socStartText by remember { mutableStateOf(existing?.socStartPercent?.toString() ?: "") }
    var socEndText by remember { mutableStateOf(existing?.socEndPercent?.toString() ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showFuelDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var pendingConfirmEntry by remember { mutableStateOf<FuelEntry?>(null) }

    if (showLocationPicker) {
        LocationPickerDialog(
            initialName = stationName,
            initialLatitude = latitude,
            initialLongitude = longitude,
            isFuelStationMode = true,
            onConfirm = { picked ->
                if (picked.name.isNotBlank()) stationName = picked.name
                latitude = picked.latitude
                longitude = picked.longitude
                showLocationPicker = false
            },
            onDismiss = { showLocationPicker = false }
        )
    }

    val parsedOdo = odometerText.toDoubleOrNull()
    val odometerIssue = remember(parsedOdo, timestamp, existingFuelEntries, vehicle.initialOdometerKm, existing?.id, isMissedPrevious) {
        if (parsedOdo != null && parsedOdo >= 0.0) {
            OdometerValidator.validate(
                odometerKm = parsedOdo,
                timestamp = timestamp,
                existingFuelEntries = existingFuelEntries,
                vehicleInitialOdometerKm = vehicle.initialOdometerKm,
                editingEntryId = existing?.id,
                isMissedPrevious = isMissedPrevious
            )
        } else {
            null
        }
    }

    if (pendingConfirmEntry != null && odometerIssue != null) {
        OdometerConfirmAlertDialog(
            issue = odometerIssue,
            isTh = isTh,
            onGoBack = { pendingConfirmEntry = null },
            onSaveAnyway = {
                val entry = pendingConfirmEntry!!
                pendingConfirmEntry = null
                onSave(entry)
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        timestamp = mergePickedDateWithTime(it, timestamp)
                    }
                    showDatePicker = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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
                Text(
                    text = if (existing == null) strings.addFuelEntry else strings.editFuelEntry,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Date Row (full-area tap target)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = strings.formatDate(timestamp),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.dateLabel) },
                        trailingIcon = {
                            Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                // Odometer with live continuity check
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = filterDecimal(it) },
                    label = { Text(strings.odometerLabel) },
                    isError = odometerIssue != null,
                    supportingText = if (lastOdometerKm > 0.0) {
                        { Text("${strings.lastOdometerHint} ${strings.formatOdometer(lastOdometerKm)}") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                odometerIssue?.let { issue ->
                    OdometerAlertBanner(issue = issue, isTh = isTh)
                }

                // Liters / kWh & Price/Unit (auto-calculates Total)
                val isEv = fuelType.isElectric
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = { newVal ->
                            litersText = filterDecimal(newVal)
                            val l = litersText.toDoubleOrNull()
                            val p = pricePerLiterText.toDoubleOrNull()
                            val t = totalCostText.toDoubleOrNull()
                            if (l != null && p != null && l > 0 && p > 0) {
                                totalCostText = formatNumInput(l * p)
                            } else if (l != null && t != null && l > 0 && t > 0) {
                                pricePerLiterText = formatNumInput(t / l)
                            }
                        },
                        label = {
                            Text(
                                if (isEv) {
                                    if (isTh) "พลังงาน (kWh)" else "Energy (kWh)"
                                } else strings.litersLabel
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pricePerLiterText,
                        onValueChange = { newVal ->
                            pricePerLiterText = filterDecimal(newVal)
                            val l = litersText.toDoubleOrNull()
                            val p = pricePerLiterText.toDoubleOrNull()
                            val t = totalCostText.toDoubleOrNull()
                            if (l != null && p != null && l > 0 && p > 0) {
                                totalCostText = formatNumInput(l * p)
                            } else if (t != null && p != null && t > 0 && p > 0) {
                                litersText = formatNumInput(t / p)
                            }
                        },
                        label = {
                            Text(
                                if (isEv) {
                                    if (isTh) "บาท / kWh" else "Price / kWh"
                                } else strings.pricePerLiterLabel
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Total Cost (auto-calculates Liters if Price/L is set)
                OutlinedTextField(
                    value = totalCostText,
                    onValueChange = { newVal ->
                        totalCostText = filterDecimal(newVal)
                        val t = totalCostText.toDoubleOrNull()
                        val p = pricePerLiterText.toDoubleOrNull()
                        val l = litersText.toDoubleOrNull()
                        if (t != null && p != null && t > 0 && p > 0) {
                            litersText = formatNumInput(t / p)
                        } else if (t != null && l != null && t > 0 && l > 0) {
                            pricePerLiterText = formatNumInput(t / l)
                        }
                    },
                    label = { Text(strings.totalCostLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Fuel Type Dropdown with official Thai color-coded fuel grade badges
                ExposedDropdownMenuBox(
                    expanded = showFuelDropdown,
                    onExpandedChange = { showFuelDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.fuelTypeLabel(fuelType),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.fuelTypeLabel) },
                        leadingIcon = {
                            com.fuellog.app.ui.components.ThaiFuelGradeBadge(
                                fuelType = fuelType,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showFuelDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showFuelDropdown,
                        onDismissRequest = { showFuelDropdown = false }
                    ) {
                        FuelType.entries.forEach { type ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    com.fuellog.app.ui.components.ThaiFuelGradeBadge(fuelType = type)
                                },
                                text = { Text(strings.fuelTypeLabel(type)) },
                                onClick = {
                                    fuelType = type
                                    showFuelDropdown = false
                                }
                            )
                        }
                    }
                }

                // Full Tank & Missed Previous Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.fullTankLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.fullTankDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isFullTank, onCheckedChange = { isFullTank = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.missedPreviousLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.missedPreviousDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isMissedPrevious, onCheckedChange = { isMissedPrevious = it })
                }

                // Quick Station Chips: Thai EV Charging Networks when EV, or Thai Gas Stations when ICE/Hybrid
                val quickStations = remember(isTh, isEv) {
                    if (isEv) {
                        listOf(
                            "EV Station PluZ",
                            "PEA VOLTA",
                            "EA Anywhere",
                            "EleX by EGAT",
                            "Tesla Supercharger",
                            "RÊVERSHARGER",
                            if (isTh) "ชาร์จที่บ้าน (Home)" else "Home Wallbox"
                        )
                    } else {
                        listOf(
                            if (isTh) "PTT ปตท." else "PTT Station",
                            if (isTh) "บางจาก" else "Bangchak",
                            if (isTh) "เชลล์" else "Shell",
                            if (isTh) "คาลเท็กซ์" else "Caltex",
                            "PT",
                            "SUSCO",
                            "Esso"
                        )
                    }
                }
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(quickStations.size) { idx ->
                        val stName = quickStations[idx]
                        val isSelected = stationName.equals(stName, ignoreCase = true)
                        androidx.compose.material3.FilterChip(
                            selected = isSelected,
                            onClick = {
                                stationName = stName
                                if (isEv && (stName.contains("บ้าน") || stName.contains("Home", true))) {
                                    chargeType = "HOME_AC"
                                }
                            },
                            leadingIcon = {
                                com.fuellog.app.ui.components.FuelStationBadge(
                                    stationName = stName,
                                    size = 20.dp,
                                    isElectric = isEv
                                )
                            },
                            label = {
                                Text(
                                    text = stName,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                // EV-Specific Section: Charging Mode (Home AC / Public AC / DC Fast), Battery SoC %, & Thai Electricity Rate Presets
                if (isEv) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0284C7).copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isTh) "ข้อมูลการชาร์จ EV" else "EV Charging Details",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7)
                                )
                            }

                            // Charge Mode Chips
                            val chargeModes = remember(isTh) {
                                listOf(
                                    "HOME_AC" to (if (isTh) "Home AC" else "Home AC"),
                                    "PUBLIC_AC" to (if (isTh) "Public AC" else "Public AC"),
                                    "DC_FAST" to (if (isTh) "DC Fast" else "DC Fast")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chargeModes.forEach { (key, label) ->
                                    androidx.compose.material3.FilterChip(
                                        selected = chargeType == key,
                                        onClick = { chargeType = key },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // 1-Tap Thai EV Electricity Rate Presets
                            val evRates = remember(isTh) {
                                listOf(
                                    (if (isTh) "TOU Off-Peak ฿2.63" else "TOU Off-Peak ฿2.63") to 2.63,
                                    (if (isTh) "บ้านปกติ ฿4.20" else "Home Std ฿4.20") to 4.20,
                                    (if (isTh) "TOU On-Peak ฿5.80" else "TOU On-Peak ฿5.80") to 5.80,
                                    (if (isTh) "DC Fast ฿7.50" else "DC Fast ฿7.50") to 7.50
                                )
                            }
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(evRates.size) { idx ->
                                    val (rateLabel, rateVal) = evRates[idx]
                                    androidx.compose.material3.AssistChip(
                                        onClick = {
                                            pricePerLiterText = formatNumInput(rateVal)
                                            val l = litersText.toDoubleOrNull()
                                            val t = totalCostText.toDoubleOrNull()
                                            if (l != null && l > 0) {
                                                totalCostText = formatNumInput(l * rateVal)
                                            } else if (t != null && t > 0) {
                                                litersText = formatNumInput(t / rateVal)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = rateLabel,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }

                            // Battery SoC % Start -> End
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = socStartText,
                                    onValueChange = { v ->
                                        val digits = v.filter { it.isDigit() }.take(3)
                                        val num = digits.toIntOrNull()
                                        if (digits.isEmpty() || (num != null && num in 0..100)) {
                                            socStartText = digits
                                        }
                                    },
                                    label = { Text(if (isTh) "แบตก่อนชาร์จ (%)" else "Battery Start (%)") },
                                    placeholder = { Text("20") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = socEndText,
                                    onValueChange = { v ->
                                        val digits = v.filter { it.isDigit() }.take(3)
                                        val num = digits.toIntOrNull()
                                        if (digits.isEmpty() || (num != null && num in 0..100)) {
                                            socEndText = digits
                                        }
                                    },
                                    label = { Text(if (isTh) "แบตหลังชาร์จ (%)" else "Battery End (%)") },
                                    placeholder = { Text("80") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Station & Notes
                OutlinedTextField(
                    value = stationName,
                    onValueChange = { stationName = it },
                    label = {
                        Text(
                            if (isEv) (if (isTh) "สถานีชาร์จ EV / ชาร์จที่บ้าน" else "EV Charging Station")
                            else strings.stationLabel
                        )
                    },
                    placeholder = {
                        Text(
                            if (isEv) (if (isTh) "เช่น EV Station PluZ, PEA VOLTA" else "e.g. EV Station PluZ, Home")
                            else strings.stationPlaceholder
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LocationPickerRow(
                    latitude = latitude,
                    longitude = longitude,
                    isTh = isTh,
                    isFuelStation = true,
                    onOpenMap = { showLocationPicker = true },
                    onClearLocation = {
                        latitude = null
                        longitude = null
                    }
                )

                val dialogScope = androidx.compose.runtime.rememberCoroutineScope()
                if (!isEv) {
                    OutlinedButton(
                        onClick = {
                            dialogScope.launch {
                                val board = com.fuellog.app.domain.ThaiFuelPriceService.fetchPrices()
                                val todayPrice = com.fuellog.app.domain.ThaiFuelPriceService.priceForFuelType(board, fuelType)
                                if (todayPrice != null && todayPrice > 0.0) {
                                    pricePerLiterText = formatNumInput(todayPrice)
                                    val l = litersText.toDoubleOrNull()
                                    val t = totalCostText.toDoubleOrNull()
                                    if (l != null && l > 0) {
                                        totalCostText = formatNumInput(l * todayPrice)
                                    } else if (t != null && t > 0) {
                                        litersText = formatNumInput(t / todayPrice)
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalGasStation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTh) "ดึงราคาน้ำมันวันนี้ (${strings.fuelTypeLabel(fuelType)})" else "Fill Today's Price (${strings.fuelTypeLabel(fuelType)})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                com.fuellog.app.ui.components.ReceiptAttachmentRow(
                    photoPath = receiptPhotoPath,
                    isTh = isTh,
                    onPhotoPicked = { receiptPhotoPath = it },
                    onRemovePhoto = { receiptPhotoPath = null },
                    onOcrParsed = { parsed ->
                        parsed.totalCost?.let { totalCostText = formatNumInput(it) }
                        parsed.liters?.let { litersText = formatNumInput(it) }
                        parsed.pricePerLiter?.let { pricePerLiterText = formatNumInput(it) }
                        if (stationName.isBlank() && !parsed.stationName.isNullOrBlank()) {
                            stationName = parsed.stationName
                        }
                        // Auto-derive the 3rd field when 2 fields are now known (e.g. bank slip total + today's price)
                        val t = totalCostText.toDoubleOrNull()
                        val l = litersText.toDoubleOrNull()
                        val p = pricePerLiterText.toDoubleOrNull()
                        if (t != null && t > 0) {
                            if ((l == null || l <= 0) && p != null && p > 0) {
                                litersText = formatNumInput(t / p)
                            } else if ((p == null || p <= 0) && l != null && l > 0) {
                                pricePerLiterText = formatNumInput(t / l)
                            }
                        } else if (l != null && l > 0 && p != null && p > 0) {
                            totalCostText = formatNumInput(l * p)
                        }
                    }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val odo = odometerText.toDoubleOrNull()
                        val lit = litersText.toDoubleOrNull()
                        val ppl = pricePerLiterText.toDoubleOrNull()
                        val tot = totalCostText.toDoubleOrNull()

                        val finalLiters = lit ?: if (tot != null && ppl != null && ppl > 0) tot / ppl else null
                        val finalPpl = ppl ?: if (tot != null && finalLiters != null && finalLiters > 0) tot / finalLiters else null
                        val finalTotal = tot ?: if (finalLiters != null && finalPpl != null) finalLiters * finalPpl else null

                        if (odo == null || odo < 0 || finalLiters == null || finalLiters <= 0 ||
                            finalPpl == null || finalPpl <= 0 || finalTotal == null || finalTotal <= 0
                        ) {
                            errorMessage = strings.fuelValidationError
                            return@Button
                        }

                        val entry = FuelEntry(
                            id = existing?.id ?: 0L,
                            vehicleId = vehicle.id,
                            timestamp = timestamp,
                            odometerKm = odo,
                            liters = finalLiters,
                            pricePerLiter = finalPpl,
                            totalCost = finalTotal,
                            fuelType = fuelType,
                            isFullTank = isFullTank,
                            isMissedPrevious = isMissedPrevious,
                            stationName = stationName.trim(),
                            notes = notes.trim(),
                            latitude = latitude,
                            longitude = longitude,
                            receiptPhotoPath = receiptPhotoPath,
                            chargeType = if (isEv) chargeType else null,
                            socStartPercent = if (isEv) socStartText.toIntOrNull() else null,
                            socEndPercent = if (isEv) socEndText.toIntOrNull() else null
                        )
                        if (odometerIssue != null) {
                            pendingConfirmEntry = entry
                        } else {
                            onSave(entry)
                        }
                    }) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEntryDialog(
    vehicleId: Long,
    existing: ExpenseEntry? = null,
    initialCategory: ExpenseCategory = ExpenseCategory.MAINTENANCE,
    existingFuelEntries: List<FuelEntry> = emptyList(),
    vehicleInitialOdometerKm: Double = 0.0,
    onSave: (ExpenseEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    var timestamp by remember(existing) { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing, initialCategory) { mutableStateOf(existing?.category ?: initialCategory) }
    var amountText by remember(existing) { mutableStateOf(existing?.amount?.let { formatNumInput(it) } ?: "") }
    var odometerText by remember(existing) { mutableStateOf(existing?.odometerKm?.let { formatNumInput(it) } ?: "") }
    var vendor by remember(existing) { mutableStateOf(existing?.vendor ?: "") }
    var latitude by remember(existing) { mutableStateOf(existing?.latitude) }
    var longitude by remember(existing) { mutableStateOf(existing?.longitude) }
    var receiptPhotoPath by remember(existing) { mutableStateOf(existing?.receiptPhotoPath) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var pendingConfirmExpense by remember { mutableStateOf<ExpenseEntry?>(null) }

    if (showLocationPicker) {
        LocationPickerDialog(
            initialName = vendor,
            initialLatitude = latitude,
            initialLongitude = longitude,
            isFuelStationMode = false,
            onConfirm = { picked ->
                if (picked.name.isNotBlank()) vendor = picked.name
                latitude = picked.latitude
                longitude = picked.longitude
                showLocationPicker = false
            },
            onDismiss = { showLocationPicker = false }
        )
    }

    val parsedExpenseOdo = odometerText.toDoubleOrNull()
    val expenseOdometerIssue = remember(parsedExpenseOdo, timestamp, existingFuelEntries, vehicleInitialOdometerKm) {
        if (parsedExpenseOdo != null && parsedExpenseOdo >= 0.0) {
            OdometerValidator.validate(
                odometerKm = parsedExpenseOdo,
                timestamp = timestamp,
                existingFuelEntries = existingFuelEntries,
                vehicleInitialOdometerKm = vehicleInitialOdometerKm
            )
        } else {
            null
        }
    }

    if (pendingConfirmExpense != null && expenseOdometerIssue != null) {
        OdometerConfirmAlertDialog(
            issue = expenseOdometerIssue,
            isTh = isTh,
            onGoBack = { pendingConfirmExpense = null },
            onSaveAnyway = {
                val entry = pendingConfirmExpense!!
                pendingConfirmExpense = null
                onSave(entry)
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        timestamp = mergePickedDateWithTime(it, timestamp)
                    }
                    showDatePicker = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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
                Text(
                    text = if (existing == null) strings.addExpense else strings.editExpense,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.expenseTitleLabel) },
                    placeholder = { Text(strings.expenseTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = showCategoryDropdown,
                    onExpandedChange = { showCategoryDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.categoryLabel(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                tint = Color(category.colorHex)
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showCategoryDropdown,
                        onDismissRequest = { showCategoryDropdown = false }
                    ) {
                        ExpenseCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        tint = Color(cat.colorHex)
                                    )
                                },
                                text = { Text(strings.categoryLabel(cat)) },
                                onClick = {
                                    category = cat
                                    showCategoryDropdown = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = filterDecimal(it) },
                    label = { Text(strings.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = strings.formatDate(timestamp),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.dateLabel) },
                        trailingIcon = {
                            Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it },
                    label = { Text(strings.vendorLabel) },
                    placeholder = { Text(strings.vendorPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LocationPickerRow(
                    latitude = latitude,
                    longitude = longitude,
                    isTh = isTh,
                    isFuelStation = false,
                    onOpenMap = { showLocationPicker = true },
                    onClearLocation = {
                        latitude = null
                        longitude = null
                    }
                )

                com.fuellog.app.ui.components.ReceiptAttachmentRow(
                    photoPath = receiptPhotoPath,
                    isTh = isTh,
                    onPhotoPicked = { receiptPhotoPath = it },
                    onRemovePhoto = { receiptPhotoPath = null },
                    onOcrParsed = { parsed ->
                        parsed.totalCost?.let { amountText = formatNumInput(it) }
                        if (vendor.isBlank() && !parsed.stationName.isNullOrBlank()) {
                            vendor = parsed.stationName
                        }
                    }
                )

                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = filterDecimal(it) },
                    label = { Text(strings.odometerOptionalLabel) },
                    isError = expenseOdometerIssue != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                expenseOdometerIssue?.let { issue ->
                    OdometerAlertBanner(issue = issue, isTh = isTh)
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val amount = amountText.toDoubleOrNull()
                        if (title.isBlank() || amount == null || amount <= 0.0) {
                            errorMessage = strings.expenseValidationError
                            return@Button
                        }
                        val entry = ExpenseEntry(
                            id = existing?.id ?: 0L,
                            vehicleId = vehicleId,
                            timestamp = timestamp,
                            title = title.trim(),
                            category = category,
                            amount = amount,
                            odometerKm = odometerText.toDoubleOrNull(),
                            vendor = vendor.trim(),
                            notes = notes.trim(),
                            latitude = latitude,
                            longitude = longitude,
                            receiptPhotoPath = receiptPhotoPath
                        )
                        if (expenseOdometerIssue != null) {
                            pendingConfirmExpense = entry
                        } else {
                            onSave(entry)
                        }
                    }) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDialog(
    existing: Vehicle? = null,
    onSave: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val initialModel = remember(existing) {
        existing?.let {
            com.fuellog.app.data.model.CarCatalog.findModel(it.modelKey)
                ?: com.fuellog.app.data.model.CarCatalog.detectModelFromText(it.name, it.makeModel, it.brand)
        }
    }

    var selectedBrandId by remember(existing) {
        mutableStateOf(
            initialModel?.brandId
                ?: existing?.brand?.takeIf { it.isNotBlank() }
                ?: com.fuellog.app.data.model.CarCatalog.brands.first().id
        )
    }
    var selectedModelKey by remember(existing) {
        mutableStateOf(
            initialModel?.key
                ?: existing?.modelKey?.takeIf { it.isNotBlank() }
                ?: com.fuellog.app.data.model.CarCatalog.modelsForBrand(selectedBrandId).firstOrNull()?.key.orEmpty()
        )
    }

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var makeModel by remember(existing) { mutableStateOf(existing?.makeModel ?: "") }
    var licensePlate by remember(existing) { mutableStateOf(existing?.licensePlate ?: "") }
    var yearText by remember(existing) { mutableStateOf(existing?.year?.toString() ?: "") }
    var fuelType by remember(existing) { mutableStateOf(existing?.fuelType ?: FuelType.GASOHOL_95) }
    var tankText by remember(existing) { mutableStateOf(existing?.tankCapacityLiters?.let { formatNumInput(it) } ?: "") }
    var initialOdoText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.initialOdometerKm > 0.0) formatNumInput(existing.initialOdometerKm) else ""
        )
    }
    var selectedColor by remember(existing) {
        mutableLongStateOf(
            existing?.colorHex
                ?: initialModel?.defaultPaintHex
                ?: com.fuellog.app.data.model.CarCatalog.carPaintPalette.first().second
        )
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showBrandDropdown by remember { mutableStateOf(false) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var showFuelDropdown by remember { mutableStateOf(false) }

    val availableModels = remember(selectedBrandId) {
        com.fuellog.app.data.model.CarCatalog.modelsForBrand(selectedBrandId)
    }
    val currentModelSpec = remember(selectedModelKey, selectedBrandId) {
        com.fuellog.app.data.model.CarCatalog.findModel(selectedModelKey)
            ?: availableModels.firstOrNull()
    }
    val previewBodyStyle = currentModelSpec?.bodyStyle ?: com.fuellog.app.data.model.CarBodyStyle.SEDAN
    val previewImageRes = currentModelSpec?.imageRes
        ?: com.fuellog.app.data.model.CarCatalog.imageResForBodyStyle(previewBodyStyle)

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
                Text(
                    text = if (existing == null) strings.addVehicle else strings.editVehicle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Live Real-Car Photorealistic Preview Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    com.fuellog.app.ui.components.RealCarMotionStage(
                        imageRes = previewImageRes,
                        accentColor = Color(selectedColor),
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    0.0f to Color(0xFF0A1118).copy(alpha = 0.78f),
                                    0.48f to Color(0xFF0A1118).copy(alpha = 0.25f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        val brandDisplay = com.fuellog.app.data.model.CarCatalog.findBrand(selectedBrandId)?.displayName.orEmpty()
                        val bodyName = if (strings.language == com.fuellog.app.data.local.AppLanguage.TH) {
                            previewBodyStyle.thLabel
                        } else {
                            previewBodyStyle.enLabel
                        }
                        Text(
                            text = listOf(brandDisplay.uppercase(), bodyName).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentModelSpec?.modelName ?: name.ifBlank { strings.addVehicle },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Brand & Model Selectors (strictly synced)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = showBrandDropdown,
                        onExpandedChange = { showBrandDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = com.fuellog.app.data.model.CarCatalog.findBrand(selectedBrandId)?.displayName ?: selectedBrandId,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.carBrandLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showBrandDropdown) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = showBrandDropdown,
                            onDismissRequest = { showBrandDropdown = false }
                        ) {
                            com.fuellog.app.data.model.CarCatalog.brands.forEach { brand ->
                                DropdownMenuItem(
                                    text = { Text(brand.displayName) },
                                    onClick = {
                                        selectedBrandId = brand.id
                                        val firstModel = com.fuellog.app.data.model.CarCatalog.modelsForBrand(brand.id).firstOrNull()
                                        if (firstModel != null) {
                                            val prevModelName = currentModelSpec?.modelName
                                            selectedModelKey = firstModel.key
                                            if (existing == null && (name.isBlank() || name == prevModelName)) {
                                                name = firstModel.modelName
                                            }
                                            makeModel = firstModel.modelName
                                            fuelType = firstModel.defaultFuelType
                                            if (existing == null) {
                                                selectedColor = firstModel.defaultPaintHex
                                            }
                                            firstModel.defaultTankLiters?.let { tankText = formatNumInput(it) }
                                        }
                                        showBrandDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = showModelDropdown,
                        onExpandedChange = { showModelDropdown = it },
                        modifier = Modifier.weight(1.15f)
                    ) {
                        OutlinedTextField(
                            value = currentModelSpec?.modelName ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.carModelLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showModelDropdown) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = showModelDropdown,
                            onDismissRequest = { showModelDropdown = false }
                        ) {
                            availableModels.forEach { spec ->
                                DropdownMenuItem(
                                    text = { Text(spec.modelName) },
                                    onClick = {
                                        val prevModelName = currentModelSpec?.modelName
                                        selectedModelKey = spec.key
                                        if (existing == null && (name.isBlank() || name == prevModelName || com.fuellog.app.data.model.CarCatalog.models.any { it.modelName == name })) {
                                            name = spec.modelName
                                        }
                                        makeModel = spec.modelName
                                        fuelType = spec.defaultFuelType
                                        if (existing == null) {
                                            selectedColor = spec.defaultPaintHex
                                        }
                                        spec.defaultTankLiters?.let { tankText = formatNumInput(it) }
                                        showModelDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Realistic Car Paint Swatches (live-repaints the animated car!)
                Text(
                    text = strings.vehicleColorLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.fuellog.app.data.model.CarCatalog.carPaintPalette.forEach { (_, colorHex) ->
                        val isSelected = selectedColor == colorHex
                        val isLightColor = colorHex == 0xFFE2E8F0L || colorHex == 0xFF94A3B8L
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorHex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = if (isLightColor) Color(0xFF111827) else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.vehicleNameLabel) },
                    placeholder = { Text(strings.vehicleNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = makeModel,
                    onValueChange = { makeModel = it },
                    label = { Text(strings.makeModelLabel) },
                    placeholder = { Text(strings.makeModelPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = licensePlate,
                        onValueChange = { licensePlate = it },
                        label = { Text(strings.licensePlateLabel) },
                        placeholder = { Text(strings.licensePlatePlaceholder) },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text(strings.yearLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = showFuelDropdown,
                    onExpandedChange = { showFuelDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.fuelTypeLabel(fuelType),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.fuelTypeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showFuelDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showFuelDropdown,
                        onDismissRequest = { showFuelDropdown = false }
                    ) {
                        FuelType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(strings.fuelTypeLabel(type)) },
                                onClick = {
                                    fuelType = type
                                    showFuelDropdown = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = tankText,
                        onValueChange = { tankText = filterDecimal(it) },
                        label = { Text(strings.tankCapacityLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = initialOdoText,
                        onValueChange = { initialOdoText = filterDecimal(it) },
                        label = { Text(strings.initialOdometerLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (name.isBlank()) {
                            errorMessage = strings.vehicleValidationError
                            return@Button
                        }
                        onSave(
                            Vehicle(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                brand = selectedBrandId,
                                modelKey = currentModelSpec?.key ?: selectedModelKey,
                                makeModel = makeModel.trim(),
                                licensePlate = licensePlate.trim(),
                                year = yearText.toIntOrNull(),
                                fuelType = fuelType,
                                tankCapacityLiters = tankText.toDoubleOrNull(),
                                initialOdometerKm = initialOdoText.toDoubleOrNull() ?: 0.0,
                                colorHex = selectedColor,
                                notes = notes.trim(),
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

private fun filterDecimal(input: String): String {
    var dotSeen = false
    return buildString {
        for (ch in input) {
            if (ch.isDigit()) {
                append(ch)
            } else if (ch == '.' && !dotSeen) {
                dotSeen = true
                append(ch)
            }
        }
    }
}

private fun formatNumInput(value: Double): String {
    val formatted = String.format(Locale.US, "%.2f", value)
    return formatted.trimEnd('0').trimEnd('.')
}
