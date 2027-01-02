package com.fuellog.app.ui.components

import android.content.Intent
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.ThaiFuelPriceBoard
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings
import com.fuellog.app.ui.theme.FuelLogTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class DashboardStorySlide(
    val id: String,
    val ringLabel: String,
    val eyebrow: String,
    val headline: String,
    val subheadline: String,
    val highlights: List<Pair<String, String>>,
    val footnote: String,
    val icon: ImageVector,
    val accentStart: Color,
    val accentEnd: Color,
    val ctaLabel: String,
    val onCtaClick: () -> Unit
)

/**
 * Enterprise iOS Liquid Glass Story Carousel strip for the Dashboard.
 * Displays 5 live personalized vehicle insight rings; tapping any ring opens an interactive
 * full-screen Story Viewer with segmented progress bars, tap/button navigation, and share sheet.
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
        val fuelPct = if (grandTotal > 0.0) ((summary.totalFuelCost / grandTotal) * 100.0).roundToInt() else 0
        val budgetStatus = if (monthlyBudgetThb != null && monthlyBudgetThb > 0.0) {
            val pct = ((currentMonthSpend / monthlyBudgetThb) * 100.0).roundToInt()
            if (isTh) "$pct% ของงบ ${strings.formatCurrency(monthlyBudgetThb)}" else "$pct% of ${strings.formatCurrency(monthlyBudgetThb)} budget"
        } else {
            if (isTh) "ยังไม่ได้ตั้งงบรายเดือน" else "No monthly budget set"
        }

        val effHeadline = summary.avgKmPerLiter?.let { "${strings.formatDecimal(it, 2)} $effUnit" } ?: "—"
        val bestEff = summary.bestKmPerLiter?.let { "${strings.formatDecimal(it, 2)} $effUnit" } ?: "—"
        val costPerKm = summary.avgFuelCostPerKm?.let { "${strings.formatDecimal(it, 2)} ${strings.unitPerKm}" } ?: "—"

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
                ringLabel = if (isTh) "สรุปยอด" else "Spend",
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
                ctaLabel = if (isTh) "ดูรายการค่าใช้จ่าย" else "View Expenses",
                onCtaClick = onOpenExpensesTab
            ),
            // 2. Efficiency & Eco
            DashboardStorySlide(
                id = "efficiency_eco",
                ringLabel = if (isTh) "ความประหยัด" else "Efficiency",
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
                ctaLabel = if (isTh) "เปิด Eco & Wrapped" else "Open Eco & Wrapped",
                onCtaClick = onOpenEcoWrapped
            ),
            // 3. Best Station & Live Fuel Price
            DashboardStorySlide(
                id = "fuel_price_watch",
                ringLabel = if (isTh) "ราคาน้ำมัน" else "Fuel Watch",
                eyebrow = if (isTh) "ราคาน้ำมันวันนี้ & ปั๊มคุ้มสุด" else "LIVE PRICE & BEST STATION",
                headline = liveFuelItem?.let { String.format(Locale.US, "฿%.2f", it.priceToday) }
                    ?: (cheapestEntry?.let { String.format(Locale.US, "฿%.2f", it.pricePerLiter) } ?: "—"),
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
                ctaLabel = if (isTh) "ดูตารางราคาน้ำมันวันนี้" else "Open Fuel Price Board",
                onCtaClick = onOpenThaiFuelPrices
            ),
            // 4. Service Readiness
            DashboardStorySlide(
                id = "service_readiness",
                ringLabel = if (isTh) "เช็กระยะ" else "Service",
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
                ctaLabel = if (isTh) "เปิดบอร์ดเช็กระยะ" else "Open Maintenance Board",
                onCtaClick = onOpenRemindersTab
            ),
            // 5. Vehicle Milestones & AI Insights
            DashboardStorySlide(
                id = "vehicle_milestones",
                ringLabel = if (isTh) "สถิติรถ" else "Milestones",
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
                accentStart = Color(0xFF334155),
                accentEnd = Color(0xFF64748B),
                ctaLabel = if (isTh) "ถามผู้ช่วย AI ดูแลรถ" else "Ask Car AI",
                onCtaClick = onOpenAskCarAi
            )
        )
    }

    // Horizontal Story Ring Strip
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(slides, key = { _, s -> s.id }) { index, slide ->
            val isViewed = slide.id in viewedIds
            val ringBrush = if (isViewed) {
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                )
            } else {
                Brush.linearGradient(listOf(slide.accentStart, slide.accentEnd))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (!isViewed) viewedIds += slide.id
                        activeStoryIndex = index
                    }
                    .padding(vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .border(width = if (isViewed) 1.2.dp else 2.2.dp, brush = ringBrush, shape = CircleShape)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IosGlassCard(
                        shape = CircleShape,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            slide.accentEnd.copy(alpha = if (isViewed) 0.08f else 0.18f),
                                            Color.Transparent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = slide.ringLabel,
                                tint = if (isViewed) MaterialTheme.colorScheme.onSurfaceVariant else slide.accentEnd,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = slide.ringLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isViewed) FontWeight.Medium else FontWeight.SemiBold,
                    color = if (isViewed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // Interactive Full-Screen Story Viewer
    activeStoryIndex?.let { startIndex ->
        StoryCarouselViewerDialog(
            vehicleName = vehicle.name,
            slides = slides,
            initialIndex = startIndex,
            isTh = isTh,
            onSlideViewed = { id -> if (id !in viewedIds) viewedIds += id },
            onDismiss = { activeStoryIndex = null }
        )
    }
}

@Composable
private fun StoryCarouselViewerDialog(
    vehicleName: String,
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

                    // Center Animated Enterprise Glass Story Content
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
                                .padding(vertical = 18.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = activeSlide.accentEnd.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, activeSlide.accentEnd.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = activeSlide.icon,
                                        contentDescription = null,
                                        tint = activeSlide.accentEnd,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = activeSlide.eyebrow,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = activeSlide.headline,
                                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = activeSlide.subheadline,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFCBD5E1)
                            )

                            Spacer(Modifier.height(22.dp))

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

                            Spacer(Modifier.height(14.dp))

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
