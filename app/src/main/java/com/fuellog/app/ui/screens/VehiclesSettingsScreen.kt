package com.fuellog.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.ui.components.ConfirmDeleteDialog
import com.fuellog.app.ui.components.IosGlassCard
import com.fuellog.app.ui.i18n.LocalStrings

@Composable
fun VehiclesSettingsScreen(
    vehicles: List<Vehicle>,
    activeVehicleId: Long?,
    currentLanguage: AppLanguage,
    currentThemeMode: com.fuellog.app.data.local.AppThemeMode = com.fuellog.app.data.local.AppThemeMode.SYSTEM,
    appLockEnabled: Boolean = false,
    priceAlertEnabled: Boolean = true,
    lastBackupMillis: Long? = null,
    onSelectVehicle: (Long) -> Unit,
    onAddVehicle: () -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (Vehicle) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onChangeThemeMode: (com.fuellog.app.data.local.AppThemeMode) -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onTogglePriceAlert: (Boolean) -> Unit = {},
    onTestPriceAlert: () -> Unit = {},
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onExportPdf: () -> Unit = {},
    onExportBackupJson: () -> Unit = {},
    onShareCloudBackup: () -> Unit = {},
    onImportBackupJson: () -> Unit = {},
    onLoadDemoData: () -> Unit,
    onClearAllData: () -> Unit
) {
    val strings = LocalStrings.current
    var vehicleToDelete by remember { mutableStateOf<Vehicle?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    vehicleToDelete?.let { vehicle ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = "${vehicle.name} — ${strings.confirmDeleteMessage}",
            onConfirm = {
                onDeleteVehicle(vehicle)
                vehicleToDelete = null
            },
            onDismiss = { vehicleToDelete = null }
        )
    }

    if (showClearAllDialog) {
        ConfirmDeleteDialog(
            title = strings.clearAllConfirmTitle,
            message = strings.clearAllConfirmMsg,
            onConfirm = {
                onClearAllData()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // My Vehicles Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.myVehicles,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(onClick = onAddVehicle) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addVehicle)
                }
            }
        }

        if (vehicles.isEmpty()) {
            item {
                IosGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = strings.noVehicleTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(vehicles, key = { it.id }) { vehicle ->
                val isActive = vehicle.id == activeVehicleId
                IosGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isActive) {
                                Modifier.border(
                                    width = 1.4.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                            } else Modifier
                        ),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp,
                    onClick = { onSelectVehicle(vehicle.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isActive) {
                                    Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                } else Modifier
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(vehicle.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsCar,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = vehicle.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isActive) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = strings.activeBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            val details = listOfNotNull(
                                vehicle.makeModel.takeIf { it.isNotBlank() },
                                vehicle.licensePlate.takeIf { it.isNotBlank() },
                                strings.fuelTypeLabel(vehicle.fuelType)
                            ).joinToString(" • ")
                            Text(
                                text = details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEditVehicle(vehicle) }) {
                            Icon(Icons.Filled.Edit, contentDescription = strings.edit)
                        }
                        IconButton(onClick = { vehicleToDelete = vehicle }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Settings Section (Language)
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.settingsSection,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.Language,
                            bgColor = MaterialTheme.colorScheme.primaryContainer,
                            iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 38.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings.languageSetting,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (currentLanguage == AppLanguage.TH) {
                            Button(
                                onClick = { onChangeLanguage(AppLanguage.TH) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(strings.languageThai) }
                            OutlinedButton(
                                onClick = { onChangeLanguage(AppLanguage.EN) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(strings.languageEnglish) }
                        } else {
                            OutlinedButton(
                                onClick = { onChangeLanguage(AppLanguage.TH) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(strings.languageThai) }
                            Button(
                                onClick = { onChangeLanguage(AppLanguage.EN) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(strings.languageEnglish) }
                        }
                    }
                }
            }
        }

        // App Theme (System / Light / Dark)
        item {
            val isTh = currentLanguage == AppLanguage.TH
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.DarkMode,
                            bgColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            size = 38.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (isTh) "ธีมการแสดงผล" else "Appearance / Theme",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options = listOf(
                            com.fuellog.app.data.local.AppThemeMode.SYSTEM to (if (isTh) "ตามระบบ" else "System"),
                            com.fuellog.app.data.local.AppThemeMode.LIGHT to (if (isTh) "สว่าง" else "Light"),
                            com.fuellog.app.data.local.AppThemeMode.DARK to (if (isTh) "มืด" else "Dark")
                        )
                        options.forEach { (mode, label) ->
                            val selected = currentThemeMode == mode
                            if (selected) {
                                Button(
                                    onClick = { onChangeThemeMode(mode) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                                ) { Text(label, maxLines = 1) }
                            } else {
                                OutlinedButton(
                                    onClick = { onChangeThemeMode(mode) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                                ) { Text(label, maxLines = 1) }
                            }
                        }
                    }
                }
            }
        }

        // Biometric / Device PIN App Lock
        item {
            val isTh = currentLanguage == AppLanguage.TH
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.fuellog.app.ui.components.MenuIconBadge(
                        icon = Icons.Filled.Fingerprint,
                        bgColor = MaterialTheme.colorScheme.primaryContainer,
                        iconColor = MaterialTheme.colorScheme.primary,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTh) "ล็อคแอปด้วยลายนิ้วมือ / PIN" else "Biometric / PIN App Lock",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isTh) "ยืนยันตัวตนก่อนเปิดดูข้อมูลรถ" else "Require authentication when opening app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = appLockEnabled,
                        onCheckedChange = onToggleAppLock
                    )
                }
            }
        }

        // Auto Fuel Price Change Alert (Tomorrow Up/Down)
        item {
            val isTh = currentLanguage == AppLanguage.TH
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.NotificationsActive,
                            bgColor = Color(0xFFD97706).copy(alpha = 0.14f),
                            iconColor = Color(0xFFD97706),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTh) "แจ้งเตือนพรุ่งนี้น้ำมันขึ้น/ลงราคา" else "Tomorrow Fuel Price Alert",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isTh) "เช็กราคาอัตโนมัติทุกวัน เตือนก่อนขึ้นราคา 05:00 น." else "Daily background check before 05:00 price change",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = priceAlertEnabled,
                            onCheckedChange = onTogglePriceAlert
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onTestPriceAlert,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTh) "เช็กราคาพรุ่งนี้ & ทดสอบแจ้งเตือนตอนนี้" else "Check Tomorrow's Price Now",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Reports & Cloud Drive Backup Section (Google Drive / OneDrive / Dropbox / PDF)
        item {
            val isTh = currentLanguage == AppLanguage.TH
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTh) "สำรองข้อมูล Cloud Drive & PDF" else "Cloud Drive Backup & PDF",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                lastBackupMillis?.let { ts ->
                    Text(
                        text = (if (isTh) "ล่าสุด " else "Last ") + strings.formatDate(ts),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = activeVehicleId != null, onClick = onExportPdf)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.PictureAsPdf,
                            bgColor = Color(0xFFDC2626).copy(alpha = 0.12f),
                            iconColor = Color(0xFFDC2626),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTh) "ส่งออกรายงานสรุป PDF" else "Export Summary PDF Report",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeVehicleId != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isTh) "สรุปยอดน้ำมัน ค่าใช้จ่าย และตารางรายการตามช่วงเวลาที่เลือก" else "A4 summary of fuel, expenses & logs for selected period",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = vehicles.isNotEmpty(), onClick = onExportBackupJson)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.CloudUpload,
                            bgColor = Color(0xFF0284C7).copy(alpha = 0.12f),
                            iconColor = Color(0xFF0284C7),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTh) "บันทึกสำรองลง Google Drive / OneDrive / เครื่อง" else "Save Backup to Cloud Drive / Device",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (vehicles.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isTh) "เลือกโฟลเดอร์ Google Drive, OneDrive, Dropbox หรือเครื่องได้โดยตรง" else "Pick any folder in Google Drive, OneDrive, Dropbox, or local storage",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = vehicles.isNotEmpty(), onClick = onShareCloudBackup)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.Share,
                            bgColor = Color(0xFF6D28D9).copy(alpha = 0.12f),
                            iconColor = Color(0xFF6D28D9),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTh) "แชร์ไฟล์สำรองไปแอป Drive / Dropbox / LINE" else "Share Backup to Drive / Dropbox / Apps",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (vehicles.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isTh) "ส่งไฟล์ .json ขึ้นคลาวด์หรือเก็บไว้ในแอปอื่นใน 1 แตะ" else "Send backup .json straight to Save to Drive, OneDrive, or Dropbox",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onImportBackupJson)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.CloudDownload,
                            bgColor = Color(0xFF15803D).copy(alpha = 0.12f),
                            iconColor = Color(0xFF15803D),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTh) "กู้คืนข้อมูลจาก Google Drive / OneDrive / เครื่อง" else "Restore Backup from Cloud Drive / Device",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isTh) "เลือกไฟล์ .json จากคลาวด์ไดรฟ์เพื่อกู้คืนข้อมูลรถทั้งหมด" else "Pick your .json backup from Drive, OneDrive, or Dropbox to restore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Fuelio CSV Export / Import Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.csvSectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = activeVehicleId != null, onClick = onExportCsv)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.FileUpload,
                            bgColor = MaterialTheme.colorScheme.primaryContainer,
                            iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.exportCsvTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeVehicleId != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.exportCsvDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onImportCsv)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.FileDownload,
                            bgColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.importCsvTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.importCsvDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Data Management Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.dataToolsSection,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            IosGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onLoadDemoData)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.AutoAwesome,
                            bgColor = Color(0xFF0284C7).copy(alpha = 0.14f),
                            iconColor = Color(0xFF0284C7),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.loadDemoButton,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.loadDemoDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showClearAllDialog = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.fuellog.app.ui.components.MenuIconBadge(
                            icon = Icons.Filled.DeleteForever,
                            bgColor = MaterialTheme.colorScheme.errorContainer,
                            iconColor = MaterialTheme.colorScheme.onErrorContainer,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.clearAllData,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = strings.clearAllDataDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(96.dp)) }
    }
}
