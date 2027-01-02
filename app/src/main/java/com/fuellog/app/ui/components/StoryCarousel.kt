package com.fuellog.app.ui.components

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.CarCatalog
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.ThaiFuelPriceBoard
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings
import com.fuellog.app.ui.theme.FuelLogTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class StoryArtworkType {
    SPEND_DONUT,
    EFFICIENCY_GAUGE,
    FUEL_PRICE_WAVE,
    SERVICE_SHIELD,
    VEHICLE_PHOTO
}

private data class DashboardStorySlide(
    val id: String,
    val artworkType: StoryArtworkType,
    val cardTitle: String,
    val cardMetric: String,
    val eyebrow: String,
    val headline: String,
    val subheadline: String,
    val highlights: List<Pair<String, String>>,
    val footnote: String,
    val icon: ImageVector,
    val accentStart: Color,
    val accentEnd: Color,
    val artworkProgress: Float,
    val ctaLabel: String,
    val onCtaClick: () -> Unit
)

/**
 * Enterprise Visual Story Carousel for the Dashboard.
 * Displays rich 112x142dp illustrated poster cards (bespoke high-DPI Canvas telemetry graphics
 * + photorealistic studio vehicle photo) with live metrics. Tapping any card launches the
 * interactive full-screen Story Viewer with bespoke hero artwork, segmented progress bars,
 * tap/hold controls, and share sheet.
 */
@Composable
fun DashboardStoryCarousel(
    vehicle: Vehicle,
    summary: VehicleSummary,
    fuelLogs: List<ComputedFuelLog>,
    expenses: List<ExpenseEntry>,
    urgentReminderCount: Int,
    monthlyBudgetThb: Double?,
    currentMonthSpend: Double,
    fuelPriceBoard: ThaiFuelPriceBoard?,
    onOpenExpensesTab: () -> Unit,
    onOpenEcoWrapped: () -> Unit,
    onOpenThaiFuelPrices: () -> Unit,
    onOpenRemindersTab: () -> Unit,
    onOpenAskCarAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val isEv = vehicle.fuelType.isElectric
    val effUnit = if (isEv) (if (isTh) "กม./kWh" else "km/kWh") else strings.unitKmPerLiter
    val volUnit = if (isEv) "kWh" else strings.unitLiter
    val priceUnit = if (isEv) "฿/kWh" else (if (isTh) "฿/ล." else "THB/L")
    val carImageRes = remember(vehicle) { CarCatalog.imageResFor(vehicle) }

    val viewedIds = remember(vehicle.id) { mutableStateListOf<String>() }
    var activeStoryIndex by remember { mutableStateOf<Int?>(null) }

    val cheapestEntry = remember(fuelLogs) {
        fuelLogs.map { it.entry }.filter { it.pricePerLiter > 0.0 }.minByOrNull { it.pricePerLiter }
    }
    val liveFuelItem = remember(fuelPriceBoard, vehicle.fuelType) {
        fuelPriceBoard?.items?.firstOrNull { it.mappedFuelType == vehicle.fuelType }
            ?: fuelPriceBoard?.items?.firstOrNull()
    }

    val slides = remember(
        vehicle,
        summary,
        fuelLogs,
        expenses,
        urgentReminderCount,
        monthlyBudgetThb,
        currentMonthSpend,
        cheapestEntry,
        liveFuelItem,
        isTh
    ) {
        val grandTotal = summary.grandTotalCost
        val fuelRatio = if (grandTotal > 0.0) (summary.totalFuelCost / grandTotal).toFloat().coerceIn(0.05f, 0.95f) else 0.65f
        val fuelPct = if (grandTotal > 0.0) (fuelRatio * 100f).roundToInt() else 0
        val budgetStatus = if (monthlyBudgetThb != null && monthlyBudgetThb > 0.0) {
            val pct = ((currentMonthSpend / monthlyBudgetThb) * 100.0).roundToInt()
            if (isTh) "$pct% ของงบ ${strings.formatCurrency(monthlyBudgetThb)}" else "$pct% of ${strings.formatCurrency(monthlyBudgetThb)} budget"
        } else {
            if (isTh) "ยังไม่ได้ตั้งงบรายเดือน" else "No monthly budget set"
        }

        val effVal = summary.avgKmPerLiter
        val effHeadline = effVal?.let { "${strings.formatDecimal(it, 2)} $effUnit" } ?: "—"
        val effCardMetric = effVal?.let { "${strings.formatDecimal(it, 1)} $effUnit" } ?: "—"
        val effGaugeProgress = if (effVal != null) {
            val maxRef = if (isEv) 10.0 else 25.0
            (effVal / maxRef).toFloat().coerceIn(0.18f, 0.96f)
        } else 0.62f
        val bestEff = summary.bestKmPerLiter?.let { "${strings.formatDecimal(it, 2)} $effUnit" } ?: "—"
        val costPerKm = summary.avgFuelCostPerKm?.let { "${strings.formatDecimal(it, 2)} ${strings.unitPerKm}" } ?: "—"

        val livePriceMetric = liveFuelItem?.let { String.format(Locale.US, "฿%.2f", it.priceToday) }
            ?: (cheapestEntry?.let { String.format(Locale.US, "฿%.2f", it.pricePerLiter) } ?: "—")
        val liveDiffText = liveFuelItem?.let { item ->
            when {
                item.diffTomorrow > 0.001 -> String.format(Locale.US, "+%.2f ฿", item.diffTomorrow)
                item.diffTomorrow < -0.001 -> String.format(Locale.US, "%.2f ฿", item.diffTomorrow)
                else -> if (isTh) "ราคาคงที่" else "Unchanged"
            }
        } ?: "—"

        listOf(
            // 1. Monthly Spend Pulse
            DashboardStorySlide(
                id = "spend_pulse",
                artworkType = StoryArtworkType.SPEND_DONUT,
                cardTitle = if (isTh) "สรุปยอด" else "Spend",
                cardMetric = strings.formatCurrency(grandTotal),
                eyebrow = if (isTh) "สรุปค่าใช้จ่ายรถ" else "SPEND OVERVIEW",
                headline = strings.formatCurrency(grandTotal),
                subheadline = if (isTh) {
                    "ค่าน้ำมัน/ชาร์จ $fuelPct% • ค่าใช้จ่ายอื่น ${100 - fuelPct}%"
                } else {
                    "Energy $fuelPct% • Other Expenses ${100 - fuelPct}%"
                },
                highlights = listOf(
                    (if (isTh) "เดือนนี้ใช้ไปแล้ว" else "Spent This Month") to strings.formatCurrency(currentMonthSpend),
                    (if (isTh) "สถานะงบประมาณ" else "Budget Status") to budgetStatus,
                    (if (isTh) "จำนวนรายการทั้งหมด" else "Logged Records") to "${summary.fuelFillCount + expenses.size}"
                ),
                footnote = if (isTh) {
                    "ติดตามสัดส่วนค่าใช้จ่ายช่วยควบคุมต้นทุนรถต่อเดือนได้อย่างแม่นยำ"
                } else {
                    "Tracking spend ratios helps keep your monthly ownership cost predictable."
                },
                icon = Icons.Filled.AccountBalanceWallet,
                accentStart = Color(0xFF0F4C81),
                accentEnd = Color(0xFF3B82F6),
                artworkProgress = fuelRatio,
                ctaLabel = if (isTh) "ดูรายการค่าใช้จ่าย" else "View Expenses",
                onCtaClick = onOpenExpensesTab
            ),
            // 2. Efficiency & Eco
            DashboardStorySlide(
                id = "efficiency_eco",
                artworkType = StoryArtworkType.EFFICIENCY_GAUGE,
                cardTitle = if (isTh) "ความประหยัด" else "Efficiency",
                cardMetric = effCardMetric,
                eyebrow = if (isEv) (if (isTh) "ประสิทธิภาพรถ EV" else "EV EFFICIENCY") else (if (isTh) "อัตราสิ้นเปลืองเฉลี่ย" else "FUEL EFFICIENCY"),
                headline = effHeadline,
                subheadline = if (isTh) "ต้นทุนพลังงานเฉลี่ย $costPerKm" else "Average energy cost $costPerKm",
                highlights = listOf(
                    (if (isTh) "สถิติประหยัดสูงสุด" else "Personal Best") to bestEff,
                    (if (isTh) "ราคาเฉลี่ยต่อหน่วย" else "Avg Unit Price") to (summary.avgPricePerLiter?.let { "${strings.formatDecimal(it, 2)} $priceUnit" } ?: "—"),
                    (if (isTh) "พลังงานรวมที่ใช้" else "Total Energy Used") to "${strings.formatDecimal(summary.totalLiters, 1)} $volUnit"
                ),
                footnote = if (isTh) {
                    "ขับขี่ความเร็วคงที่และตรวจลมยางสม่ำเสมอช่วยประหยัดได้ 8–12%"
                } else {
                    "Steady cruising speeds and proper tire pressure improve efficiency by 8–12%."
                },
                icon = if (isEv) Icons.Filled.Bolt else Icons.Filled.Eco,
                accentStart = Color(0xFF047857),
                accentEnd = Color(0xFF10B981),
                artworkProgress = effGaugeProgress,
                ctaLabel = if (isTh) "เปิด Eco & Wrapped" else "Open Eco & Wrapped",
                onCtaClick = onOpenEcoWrapped
            ),
            // 3. Best Station & Live Fuel Price
            DashboardStorySlide(
                id = "fuel_price_watch",
                artworkType = StoryArtworkType.FUEL_PRICE_WAVE,
                cardTitle = if (isTh) "ราคาน้ำมัน" else "Fuel Watch",
                cardMetric = livePriceMetric,
                eyebrow = if (isTh) "ราคาน้ำมันวันนี้ & ปั๊มคุ้มสุด" else "LIVE PRICE & BEST STATION",
                headline = livePriceMetric,
                subheadline = liveFuelItem?.let {
                    if (isTh) "${it.oilName} • พรุ่งนี้ $liveDiffText" else "${it.oilName} • Tomorrow $liveDiffText"
                } ?: (if (isTh) "เช็กราคาน้ำมันไทยแบบเรียลไทม์" else "Check live Thailand fuel price board"),
                highlights = listOf(
                    (if (isTh) "ปั๊มถูกสุดที่เคยเติม" else "Cheapest Station") to (cheapestEntry?.stationName?.ifBlank { "-" } ?: "—"),
                    (if (isTh) "ราคาต่ำสุดที่เคยจ่าย" else "Lowest Paid") to (cheapestEntry?.let { "${strings.formatDecimal(it.pricePerLiter, 2)} $priceUnit" } ?: "—"),
                    (if (isTh) "ปรับราคาพรุ่งนี้" else "Tomorrow Change") to liveDiffText
                ),
                footnote = if (liveFuelItem != null && liveFuelItem.diffTomorrow > 0.001) {
                    if (isTh) "พรุ่งนี้ราคาน้ำมันปรับขึ้น แนะนำเติมวันนี้ก่อน 05:00 น." else "Price rises tomorrow — refuel today before 05:00."
                } else if (liveFuelItem != null && abs(liveFuelItem.diffTomorrow) > 0.001) {
                    if (isTh) "พรุ่งนี้ราคาน้ำมันปรับลง รอเติมพรุ่งนี้ช่วยประหยัดได้มากขึ้น" else "Price drops tomorrow — wait until 05:00 to save."
                } else {
                    if (isTh) "แตะเพื่อดูตารางราคาน้ำมันทุกชนิดของไทยวันนี้" else "Tap below to inspect today's full Thai fuel price board."
                },
                icon = Icons.Filled.LocalGasStation,
                accentStart = Color(0xFFB45309),
                accentEnd = Color(0xFFF59E0B),
                artworkProgress = if (liveFuelItem != null && liveFuelItem.diffTomorrow > 0.001) 0.85f else 0.45f,
                ctaLabel = if (isTh) "ดูตารางราคาน้ำมันวันนี้" else "Open Fuel Price Board",
                onCtaClick = onOpenThaiFuelPrices
            ),
            // 4. Service Readiness
            DashboardStorySlide(
                id = "service_readiness",
                artworkType = StoryArtworkType.SERVICE_SHIELD,
                cardTitle = if (isTh) "เช็กระยะ" else "Service",
                cardMetric = if (urgentReminderCount > 0) {
                    if (isTh) "$urgentReminderCount ด่วน" else "$urgentReminderCount Due"
                } else {
                    if (isTh) "พร้อม 100%" else "100% OK"
                },
                eyebrow = if (isTh) "สถานะความพร้อมรถ" else "MAINTENANCE READINESS",
                headline = if (urgentReminderCount > 0) {
                    if (isTh) "$urgentReminderCount รายการด่วน" else "$urgentReminderCount Due Soon"
                } else {
                    if (isTh) "พร้อมใช้งาน 100%" else "All Clear"
                },
                subheadline = if (urgentReminderCount > 0) {
                    if (isTh) "มีรายการเช็กระยะหรือต่อ พ.ร.บ. ใกล้ถึงกำหนด" else "Upcoming service, tax, or insurance items need attention"
                } else {
                    if (isTh) "ไม่มีรายการเกินกำหนดหรือใกล้ครบกำหนด" else "No overdue or urgent maintenance reminders"
                },
                highlights = listOf(
                    (if (isTh) "เลขไมล์ล่าสุด" else "Latest Odometer") to strings.formatOdometer(summary.latestOdometerKm),
                    (if (isTh) "รายการแจ้งเตือนด่วน" else "Urgent Reminders") to "$urgentReminderCount",
                    (if (isTh) "ทะเบียนรถ" else "License Plate") to vehicle.licensePlate.ifBlank { "—" }
                ),
                footnote = if (isTh) {
                    "บำรุงรักษาตามรอบช่วยยืดอายุเครื่องยนต์และเพิ่มมูลค่าขายต่อ"
                } else {
                    "On-time maintenance protects reliability and boosts resale value."
                },
                icon = if (urgentReminderCount > 0) Icons.Filled.NotificationsActive else Icons.Filled.CheckCircle,
                accentStart = if (urgentReminderCount > 0) Color(0xFFB91C1C) else Color(0xFF0F766E),
                accentEnd = if (urgentReminderCount > 0) Color(0xFFEF4444) else Color(0xFF14B8A6),
                artworkProgress = if (urgentReminderCount > 0) 0.45f else 1f,
                ctaLabel = if (isTh) "เปิดบอร์ดเช็กระยะ" else "Open Maintenance Board",
                onCtaClick = onOpenRemindersTab
            ),
            // 5. Vehicle Milestones (Photorealistic Studio Car Photo Card!)
            DashboardStorySlide(
                id = "vehicle_milestones",
                artworkType = StoryArtworkType.VEHICLE_PHOTO,
                cardTitle = if (isTh) "สถิติรถ" else "Milestones",
                cardMetric = strings.formatOdometer(summary.totalDistanceKm),
                eyebrow = if (isTh) "สถิติการใช้งานรถของคุณ" else "VEHICLE MILESTONES",
                headline = strings.formatOdometer(summary.totalDistanceKm),
                subheadline = if (isTh) {
                    "ระยะทางที่บันทึกไว้ทั้งหมดของ ${vehicle.name}"
                } else {
                    "Total tracked distance for ${vehicle.name}"
                },
                highlights = listOf(
                    (if (isTh) "จำนวนครั้งที่เติม/ชาร์จ" else "Total Refills") to "${summary.fuelFillCount}",
                    (if (isTh) "ต้นทุนรวมต่อกม." else "Total Cost / km") to (summary.avgTotalCostPerKm?.let { "${strings.formatDecimal(it, 2)} ${strings.unitPerKm}" } ?: costPerKm),
                    (if (isTh) "เชื้อเพลิงหลัก" else "Primary Energy") to strings.fuelTypeLabel(vehicle.fuelType)
                ),
                footnote = if (isTh) {
                    "ถามผู้ช่วย AI เพื่อวิเคราะห์แนวโน้มและพยากรณ์ค่าใช้จ่ายล่วงหน้า 12 เดือน"
                } else {
                    "Ask Car AI for anomaly checks and a 12-month ownership forecast."
                },
                icon = Icons.Filled.Route,
                accentStart = Color(0xFF1E3A5F),
                accentEnd = Color(0xFF60A5FA),
                artworkProgress = 0.85f,
                ctaLabel = if (isTh) "ถามผู้ช่วย AI ดูแลรถ" else "Ask Car AI",
                onCtaClick = onOpenAskCarAi
            )
        )
    }

    // Horizontal Visual Story Poster Carousel
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(slides, key = { _, s -> s.id }) { index, slide ->
            val isViewed = slide.id in viewedIds
            val borderBrush = if (isViewed) {
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                )
            } else {
                Brush.linearGradient(listOf(slide.accentEnd, slide.accentStart))
            }

            Box(
                modifier = Modifier
                    .width(114.dp)
                    .height(142.dp)
                    .shadow(
                        elevation = if (isViewed) 2.dp else 6.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = slide.accentStart.copy(alpha = 0.28f),
                        spotColor = slide.accentStart.copy(alpha = 0.32f)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = if (isViewed) 1.dp else 1.8.dp,
                        brush = borderBrush,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B1220),
                                slide.accentStart.copy(alpha = 0.72f),
                                Color(0xFF090E18)
                            )
                        )
                    )
                    .clickable {
                        if (!isViewed) viewedIds += slide.id
                        activeStoryIndex = index
                    }
            ) {
                // Full-bleed bespoke graphic or studio car photo background
                StoryArtworkCanvas(
                    slide = slide,
                    carImageRes = carImageRes,
                    isHero = false,
                    modifier = Modifier.fillMaxSize()
                )

                // Soft bottom readability gradient scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.14f),
                                0.52f to Color.Transparent,
                                1.0f to Color(0xFF060A12).copy(alpha = 0.90f)
                            )
                        )
                )

                // Top-left crisp icon badge + top-right unread indicator dot
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.38f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = slide.cardTitle,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (!isViewed) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(slide.accentEnd)
                                .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        )
                    }
                }

                // Bottom live metric + story title
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = slide.cardMetric,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.cardTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Interactive Full-Screen Story Viewer
    activeStoryIndex?.let { startIndex ->
        StoryCarouselViewerDialog(
            vehicleName = vehicle.name,
            carImageRes = carImageRes,
            slides = slides,
            initialIndex = startIndex,
            isTh = isTh,
            onSlideViewed = { id -> if (id !in viewedIds) viewedIds += id },
            onDismiss = { activeStoryIndex = null }
        )
    }
}

/**
 * High-DPI bespoke visual artwork for each Story Poster Card & Full-Screen Story Hero Stage:
 * - SPEND_DONUT: Glowing dual-arc financial breakdown ring + ambient radial aura
 * - EFFICIENCY_GAUGE: Precision calibrated speedometer arc + luminous indicator needle
 * - FUEL_PRICE_WAVE: Smooth gradient area sparkline + floating highlight nodes
 * - SERVICE_SHIELD: Concentric radar readiness rings + telemetry sweep arcs
 * - VEHICLE_PHOTO: Photorealistic studio car image with executive cobalt spotlight
 */
@Composable
private fun StoryArtworkCanvas(
    slide: DashboardStorySlide,
    @DrawableRes carImageRes: Int,
    isHero: Boolean,
    modifier: Modifier = Modifier
) {
    if (slide.artworkType == StoryArtworkType.VEHICLE_PHOTO) {
        Box(modifier = modifier) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(slide.accentEnd.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.55f, size.height * 0.45f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.55f, size.height * 0.45f)
                )
            }
            Image(
                painter = painterResource(id = carImageRes),
                contentDescription = null,
                contentScale = if (isHero) ContentScale.Crop else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (isHero) 0.dp else 18.dp)
            )
        }
        return
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = if (isHero) h * 0.52f else h * 0.44f
        val minDim = size.minDimension

        // Ambient radial studio glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    slide.accentEnd.copy(alpha = if (isHero) 0.34f else 0.28f),
                    slide.accentStart.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.78f
            ),
            radius = minDim * 0.78f,
            center = Offset(cx, cy)
        )

        when (slide.artworkType) {
            StoryArtworkType.SPEND_DONUT -> {
                val radius = minDim * (if (isHero) 0.36f else 0.28f)
                val strokeW = minDim * (if (isHero) 0.085f else 0.08f)
                val topLeft = Offset(cx - radius, cy - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // Outer subtle glass orbit
                drawCircle(
                    color = Color.White.copy(alpha = 0.09f),
                    radius = radius + strokeW * 0.9f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5f)
                )
                // Track ring
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW)
                )
                // Fuel/Energy primary luminous arc
                val primarySweep = (slide.artworkProgress * 360f).coerceIn(36f, 320f)
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(slide.accentStart, slide.accentEnd, Color(0xFF93C5FD))
                    ),
                    startAngle = -90f,
                    sweepAngle = primarySweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Secondary expense amber accent arc
                val remainingSweep = (360f - primarySweep - 18f).coerceAtLeast(16f)
                drawArc(
                    color = Color(0xFFF59E0B).copy(alpha = 0.85f),
                    startAngle = -90f + primarySweep + 9f,
                    sweepAngle = remainingSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW * 0.8f, cap = StrokeCap.Round)
                )
            }

            StoryArtworkType.EFFICIENCY_GAUGE -> {
                val radius = minDim * (if (isHero) 0.40f else 0.30f)
                val gaugeCy = cy + radius * 0.20f
                val strokeW = minDim * (if (isHero) 0.075f else 0.075f)
                val topLeft = Offset(cx - radius, gaugeCy - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                // Background arc (220° sweep)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 160f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Active efficiency emerald gradient arc
                val activeSweep = 220f * slide.artworkProgress
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF047857), Color(0xFF10B981), Color(0xFF6EE7B7)),
                        start = Offset(cx - radius, gaugeCy),
                        end = Offset(cx + radius, gaugeCy - radius)
                    ),
                    startAngle = 160f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Calibrated dial ticks
                for (i in 0..8) {
                    val deg = 160.0 + (220.0 * i / 8.0)
                    val rad = deg * PI / 180.0
                    val innerR = radius * 0.72f
                    val outerR = radius * 0.82f
                    drawLine(
                        color = Color.White.copy(alpha = if (i % 2 == 0) 0.45f else 0.20f),
                        start = Offset(cx + (innerR * cos(rad)).toFloat(), gaugeCy + (innerR * sin(rad)).toFloat()),
                        end = Offset(cx + (outerR * cos(rad)).toFloat(), gaugeCy + (outerR * sin(rad)).toFloat()),
                        strokeWidth = if (isHero) 2.5f else 1.6f,
                        cap = StrokeCap.Round
                    )
                }
                // Precision needle
                val needleDeg = 160.0 + activeSweep
                val needleRad = needleDeg * PI / 180.0
                val needleLen = radius * 0.76f
                drawLine(
                    color = Color.White,
                    start = Offset(cx, gaugeCy),
                    end = Offset(
                        cx + (needleLen * cos(needleRad)).toFloat(),
                        gaugeCy + (needleLen * sin(needleRad)).toFloat()
                    ),
                    strokeWidth = if (isHero) 4.5f else 2.8f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color.White, radius = if (isHero) 7f else 4.5f, center = Offset(cx, gaugeCy))
                drawCircle(color = slide.accentEnd, radius = if (isHero) 3.5f else 2.2f, center = Offset(cx, gaugeCy))
            }

            StoryArtworkType.FUEL_PRICE_WAVE -> {
                val baseY = h * (if (isHero) 0.80f else 0.68f)
                val topY = h * (if (isHero) 0.22f else 0.24f)
                val amp = baseY - topY
                val normalized = listOf(0.56f, 0.48f, 0.62f, 0.40f, 0.52f, if (slide.artworkProgress > 0.6f) 0.24f else 0.68f)
                val pts = normalized.mapIndexed { idx, frac ->
                    Offset(
                        x = w * (idx.toFloat() / (normalized.lastIndex)),
                        y = topY + amp * frac
                    )
                }
                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.size - 1) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(slide.accentEnd.copy(alpha = 0.42f), Color.Transparent),
                        startY = topY,
                        endY = h
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFDE68A), slide.accentEnd, Color(0xFFFBBF24))),
                    style = Stroke(width = if (isHero) 5f else 3f, cap = StrokeCap.Round)
                )
                // Glowing price nodes
                pts.drop(1).forEachIndexed { i, pt ->
                    val isLast = i == pts.lastIndex - 1
                    if (isLast) {
                        drawCircle(color = slide.accentEnd.copy(alpha = 0.28f), radius = if (isHero) 18f else 11f, center = pt)
                    }
                    drawCircle(color = Color.White, radius = if (isLast) (if (isHero) 6.5f else 4.5f) else (if (isHero) 4f else 2.6f), center = pt)
                }
            }

            StoryArtworkType.SERVICE_SHIELD -> {
                val r1 = minDim * (if (isHero) 0.18f else 0.14f)
                val r2 = minDim * (if (isHero) 0.30f else 0.24f)
                val r3 = minDim * (if (isHero) 0.42f else 0.34f)
                listOf(r3 to 0.14f, r2 to 0.26f, r1 to 0.45f).forEach { (r, alpha) ->
                    drawCircle(
                        color = slide.accentEnd.copy(alpha = alpha),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = if (isHero) 2.5f else 1.8f)
                    )
                }
                // Highlight sweep arc
                drawArc(
                    color = Color.White.copy(alpha = 0.78f),
                    startAngle = -65f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r2, cy - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = if (isHero) 4.5f else 3f, cap = StrokeCap.Round)
                )
                // Center glowing beacon
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, slide.accentEnd),
                        center = Offset(cx, cy),
                        radius = r1 * 0.65f
                    ),
                    radius = r1 * 0.55f,
                    center = Offset(cx, cy)
                )
            }

            StoryArtworkType.VEHICLE_PHOTO -> Unit
        }
    }
}

@Composable
private fun StoryCarouselViewerDialog(
    vehicleName: String,
    @DrawableRes carImageRes: Int,
    slides: List<DashboardStorySlide>,
    initialIndex: Int,
    isTh: Boolean,
    onSlideViewed: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var currentIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, slides.lastIndex)) }
    var isPaused by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    val slide = slides[currentIndex]

    LaunchedEffect(currentIndex) {
        onSlideViewed(slides[currentIndex].id)
        progress.snapTo(0f)
    }

    LaunchedEffect(currentIndex, isPaused) {
        if (!isPaused) {
            val remainingFrac = (1f - progress.value).coerceIn(0f, 1f)
            val durationMs = (5500f * remainingFrac).toInt().coerceAtLeast(100)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
            if (currentIndex < slides.lastIndex) {
                currentIndex++
            } else {
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        FuelLogTheme(darkTheme = true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF070B12),
                                slide.accentStart.copy(alpha = 0.42f),
                                Color(0xFF090E18)
                            )
                        )
                    )
                    .pointerInput(slides.size) {
                        detectTapGestures(
                            onPress = {
                                isPaused = true
                                tryAwaitRelease()
                                isPaused = false
                            },
                            onTap = { offset ->
                                if (offset.x < size.width * 0.32f) {
                                    if (currentIndex > 0) currentIndex-- else onDismiss()
                                } else {
                                    if (currentIndex < slides.lastIndex) currentIndex++ else onDismiss()
                                }
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Progress Segments + Header
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            slides.forEachIndexed { idx, _ ->
                                val barFraction = when {
                                    idx < currentIndex -> 1f
                                    idx == currentIndex -> progress.value
                                    else -> 0f
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.22f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(slide.accentStart, slide.accentEnd))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = slide.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = vehicleName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${slide.eyebrow} • ${currentIndex + 1}/${slides.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { isPaused = !isPaused },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Center Animated Visual Hero Stage + KPI Breakdown
                    AnimatedContent(
                        targetState = slide,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInHorizontally { it / 6 })
                                .togetherWith(fadeOut(tween(180)) + slideOutHorizontally { -it / 6 })
                        },
                        label = "storySlideTransition",
                        modifier = Modifier.weight(1f)
                    ) { activeSlide ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Bespoke Hero Graphic / Studio Photo Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(22.dp)
                                    )
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF0E1626),
                                                activeSlide.accentStart.copy(alpha = 0.55f),
                                                Color(0xFF0B111E)
                                            )
                                        )
                                    )
                            ) {
                                StoryArtworkCanvas(
                                    slide = activeSlide,
                                    carImageRes = carImageRes,
                                    isHero = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.48f),
                                    border = BorderStroke(0.8.dp, activeSlide.accentEnd.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = activeSlide.icon,
                                            contentDescription = null,
                                            tint = activeSlide.accentEnd,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = activeSlide.eyebrow,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            letterSpacing = 0.6.sp
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = activeSlide.headline,
                                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = activeSlide.subheadline,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFCBD5E1)
                            )

                            Spacer(Modifier.height(16.dp))

                            // Frosted Glass KPI Breakdown Card
                            IosGlassCard(
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    activeSlide.highlights.forEachIndexed { idx, (label, value) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF94A3B8)
                                            )
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                        if (idx < activeSlide.highlights.lastIndex) {
                                            HorizontalDivider(
                                                color = Color.White.copy(alpha = 0.10f),
                                                thickness = 0.7.dp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = activeSlide.footnote,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    // Bottom Action Bar: Prev / CTA / Share / Next
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    slide.onCtaClick()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = slide.accentEnd,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = slide.ctaLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                onClick = {
                                    val summaryLines = slide.highlights.joinToString("\n") { "${it.first}: ${it.second}" }
                                    val shareText = "FuelLog • $vehicleName\n${slide.eyebrow}\n${slide.headline}\n${slide.subheadline}\n\n$summaryLines"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(intent, if (isTh) "แชร์การ์ดสรุป" else "Share Story")
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = if (isTh) "แชร์" else "Share",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Subtle Prev / Next slide indicator row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = currentIndex > 0) {
                                        if (currentIndex > 0) currentIndex--
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isTh) "ก่อนหน้า" else "Prev",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.25f)
                                )
                            }

                            Text(
                                text = if (isTh) "แตะซ้าย/ขวา • กดค้างหยุด" else "Tap left/right • Hold to pause",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (currentIndex < slides.lastIndex) currentIndex++ else onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (currentIndex < slides.lastIndex) (if (isTh) "ถัดไป" else "Next") else (if (isTh) "ปิด" else "Done"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
