package com.fuellog.app.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.ui.i18n.LocalStrings

private data class GlassToolTile(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tint: Color,
    val onClick: () -> Unit
)

/**
 * Clean iOS Liquid Glass Control Center / All Tools Hub.
 * Keeps the main Dashboard minimal and uncluttered while keeping every smart tool 1 tap away.
 */
@Composable
fun ToolsHubDialog(
    onOpenCarMode: () -> Unit,
    onOpenObd2Scanner: () -> Unit,
    onOpenAskCarAi: () -> Unit,
    onOpenExpenseClaim: () -> Unit,
    onOpenThaiHub: () -> Unit,
    onOpenEvChargerMap: () -> Unit,
    onOpenEcoWrapped: () -> Unit,
    onOpenTripSplitPromptPay: () -> Unit,
    onOpenThaiFuelPrices: () -> Unit,
    onOpenGlovebox: () -> Unit,
    onOpenFuelHistoryMap: () -> Unit,
    onOpenVehicleCompare: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    fun launch(action: () -> Unit) {
        onDismiss()
        action()
    }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val slateAccent = MaterialTheme.colorScheme.onSurfaceVariant

    val drivingTools = listOf(
        GlassToolTile(Icons.Filled.DirectionsCar, if (isTh) "Car Mode" else "Car Mode", if (isTh) "สั่งเสียง & Bluetooth" else "Voice & BT Auto", primaryAccent) { launch(onOpenCarMode) },
        GlassToolTile(Icons.Filled.Speed, "OBD-II", if (isTh) "สแกนรถ & โค้ดไฟ" else "Live ECU & DTC", primaryAccent) { launch(onOpenObd2Scanner) },
        GlassToolTile(Icons.Filled.Bolt, if (isTh) "สถานีชาร์จ EV" else "EV Chargers", if (isTh) "แผนที่ & แวะชาร์จ" else "Map & Stops", primaryAccent) { launch(onOpenEvChargerMap) },
        GlassToolTile(Icons.Filled.Map, if (isTh) "แผนที่ปั๊ม" else "Fuel Map", if (isTh) "ประวัติจุดเติม" else "Refill History", slateAccent) { launch(onOpenFuelHistoryMap) }
    )

    val aiFinanceTools = listOf(
        GlassToolTile(Icons.Filled.AutoAwesome, if (isTh) "ผู้ช่วย AI รถ" else "Ask Car AI", if (isTh) "วิเคราะห์ & พยากรณ์" else "Insights & 12M", primaryAccent) { launch(onOpenAskCarAi) },
        GlassToolTile(Icons.Filled.Description, if (isTh) "เบิกค่าเดินทาง" else "Claim & Tax", if (isTh) "VAT 7% & กม." else "VAT & Mileage", primaryAccent) { launch(onOpenExpenseClaim) },
        GlassToolTile(Icons.Filled.QrCode2, if (isTh) "คำนวณ & หารทริป" else "Trip & Split QR", if (isTh) "คำนวณ + พร้อมเพย์" else "Estimate & QR", primaryAccent) { launch(onOpenTripSplitPromptPay) },
        GlassToolTile(Icons.Filled.LocalGasStation, if (isTh) "ราคาน้ำมันวันนี้" else "Fuel Prices", if (isTh) "อัปเดตพรุ่งนี้ขึ้น/ลง" else "Live Thai Board", slateAccent) { launch(onOpenThaiFuelPrices) }
    )

    val ownerTools = listOf(
        GlassToolTile(Icons.Filled.Toll, if (isTh) "Easy Pass & คู่มือ" else "Thai Hub", if (isTh) "ทางด่วน & PDF รถ" else "Tolls & Service PDF", primaryAccent) { launch(onOpenThaiHub) },
        GlassToolTile(Icons.Filled.Eco, if (isTh) "Eco & Wrapped" else "Eco & Wrapped", if (isTh) "คะแนน & Live EV" else "Score & Live EV", Color(0xFF047857)) { launch(onOpenEcoWrapped) },
        GlassToolTile(Icons.Filled.FolderShared, if (isTh) "เอกสารรถ" else "Glovebox", if (isTh) "ประกัน พ.ร.บ. ภาษี" else "Insurance & Tax", slateAccent) { launch(onOpenGlovebox) },
        GlassToolTile(Icons.AutoMirrored.Filled.CompareArrows, if (isTh) "เทียบรถในบ้าน" else "Compare Cars", if (isTh) "เทียบ บาท/กม." else "Cost per km", slateAccent) { launch(onOpenVehicleCompare) }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        IosGlassModalCard(
            shape = RoundedCornerShape(26.dp),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isTh) "เครื่องมือทั้งหมด" else "All Smart Tools",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isTh) "เลือกใช้งานฟีเจอร์ทั้งหมดของ FuelLog" else "Control Center for every FuelLog feature",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IosGlassPill(shape = RoundedCornerShape(50)) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                ToolGroupSection(if (isTh) "ขับขี่ & เชื่อมต่อรถ" else "Driving & Vehicle", drivingTools)
                ToolGroupSection(if (isTh) "AI & การเงิน" else "AI & Finance", aiFinanceTools)
                ToolGroupSection(if (isTh) "สิทธิประโยชน์ & ดูแลรถ" else "Owner & Eco", ownerTools)
            }
        }
    }
}

@Composable
private fun ToolGroupSection(title: String, items: List<GlassToolTile>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        items.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { item ->
                    IosGlassPill(
                        shape = RoundedCornerShape(18.dp),
                        accentTint = item.tint,
                        onClick = item.onClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(item.tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
