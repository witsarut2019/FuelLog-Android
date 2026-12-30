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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.AnomalySeverity
import com.fuellog.app.domain.CarAiAnalyzer
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.EvaluatedReminder
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

private data class AiChatMsg(val isUser: Boolean, val text: String)

/**
 * Unified AI Car Assistant Dialog covering:
 * - Tab 0: Anomaly Detection + Ask My Car AI Chat (Features 5 & 6)
 * - Tab 1: 12-Month Car Cashflow Forecast (Feature 8)
 */
@Composable
fun AskCarAiDialog(
    vehicle: Vehicle?,
    computedLogs: List<ComputedFuelLog>,
    expenses: List<ExpenseEntry>,
    reminders: List<EvaluatedReminder>,
    summary: VehicleSummary,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val locale = if (isTh) Locale("th", "TH") else Locale.ENGLISH

    var selectedTab by remember { mutableIntStateOf(0) }
    var inputQuery by remember { mutableStateOf("") }
    val chatMessages = remember { mutableStateListOf<AiChatMsg>() }

    val anomalies = remember(vehicle, computedLogs, expenses, summary) {
        CarAiAnalyzer.detectAnomalies(vehicle, computedLogs, expenses, summary)
    }
    val forecast = remember(computedLogs, expenses, reminders, locale) {
        CarAiAnalyzer.forecastNext12Months(computedLogs, expenses, reminders, locale)
    }

    fun ask(q: String) {
        val trimmed = q.trim()
        if (trimmed.isBlank()) return
        chatMessages += AiChatMsg(isUser = true, text = trimmed)
        val reply = CarAiAnalyzer.answerQuestion(
            question = trimmed,
            vehicle = vehicle,
            computedLogs = computedLogs,
            expenses = expenses,
            reminders = reminders,
            summary = summary,
            isTh = isTh
        )
        chatMessages += AiChatMsg(isUser = false, text = reply)
        inputQuery = ""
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
                                .background(Color(0xFF8B5CF6).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF8B5CF6))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "ผู้ช่วย AI ดูแลรถ" else "Ask My Car AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "ตรวจความผิดปกติ • ถามข้อมูลรถ • พยากรณ์งบ 12 เดือน" else "Anomalies • Car Q&A • 12-Month Cashflow",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Segmented Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        if (isTh) "🧠 วิเคราะห์ & แชต AI" else "🧠 Insights & Chat",
                        if (isTh) "📈 พยากรณ์ 12 เดือน" else "📈 12M Forecast"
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
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Anomaly Cards
                        anomalies.forEach { item ->
                            val tint = when (item.severity) {
                                AnomalySeverity.HIGH -> Color(0xFFEF4444)
                                AnomalySeverity.MEDIUM -> Color(0xFFF59E0B)
                                AnomalySeverity.INFO -> Color(0xFF10B981)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tint.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = if (item.severity == AnomalySeverity.INFO) Icons.Filled.AutoAwesome else Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = if (isTh) item.titleTh else item.titleEn,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isTh) item.detailTh else item.detailEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Suggested Quick Prompts
                        val prompts = if (isTh) {
                            listOf("ค่าทางด่วนทั้งหมด", "ปั๊มไหนวิ่งคุ้มสุด", "รอบซ่อมบำรุง", "เฉลี่ยกิโลละกี่บาท", "พยากรณ์ 12 เดือน")
                        } else {
                            listOf("Total tolls", "Best station", "Maintenance", "Cost per km", "12M forecast")
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(prompts.size) { idx ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { ask(prompts[idx]) }
                                ) {
                                    Text(
                                        text = prompts[idx],
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Chat History
                        chatMessages.forEach { msg ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(11.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Chat Input Bar
                    OutlinedTextField(
                        value = inputQuery,
                        onValueChange = { inputQuery = it },
                        placeholder = {
                            Text(
                                if (isTh) "ถามเกี่ยวกับรถของคุณ เช่น ค่าทางด่วนปีนี้..." else "Ask anything about your car...",
                                maxLines = 1
                            )
                        },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { ask(inputQuery) }) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Tab 1: 12-Month Cashflow Forecast
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (isTh) "งบประมาณรวม 12 เดือน" else "12-Month Projected Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "฿%,.0f", forecast.totalAnnualThb),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isTh) "เดือนที่จ่ายสูงสุด" else "Peak Month",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${forecast.peakMonthLabel} • ${String.format(Locale.US, "฿%,.0f", forecast.peakMonthAmountThb)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEF4444)
                                    )
                                }
                            }
                        }

                        val maxVal = forecast.months.maxOfOrNull { it.totalProjectedThb }?.coerceAtLeast(1.0) ?: 1.0
                        forecast.months.forEach { pt ->
                            val ratio = (pt.totalProjectedThb / maxVal).toFloat().coerceIn(0.06f, 1f)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = pt.yearMonthLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = String.format(Locale.US, "฿%,.0f", pt.totalProjectedThb),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (pt.scheduledItems.isNotEmpty()) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (pt.scheduledItems.isNotEmpty()) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    if (pt.scheduledItems.isNotEmpty()) {
                                        Text(
                                            text = "🔔 ${pt.scheduledItems.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD97706)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
