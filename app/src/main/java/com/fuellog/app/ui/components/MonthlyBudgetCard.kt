package com.fuellog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.ui.i18n.LocalStrings
import kotlin.math.roundToInt

/**
 * Minimal Monthly Car Budget card for Dashboard.
 * Shows spending progress this month vs user's budget with 80% warning & 100% alert colors.
 */
@Composable
fun MonthlyBudgetCard(
    currentMonthSpend: Double,
    monthlyBudgetThb: Double?,
    onSaveBudget: (Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    var showEditDialog by remember { mutableStateOf(false) }

    if (showEditDialog) {
        var budgetText by remember(monthlyBudgetThb) {
            mutableStateOf(monthlyBudgetThb?.let { it.roundToInt().toString() } ?: "")
        }
        val isDark = isGlassDarkTheme()
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = if (isDark) Color(0xFA131C2B) else Color(0xFAFFFFFF),
            title = {
                Text(
                    text = if (isTh) "ตั้งงบประมาณรถรายเดือน" else "Monthly Car Budget",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isTh) {
                            "กำหนดงบประมาณค่าน้ำมัน + ค่าใช้จ่ายรถต่อเดือน (เว้นว่างเพื่อปิดการแจ้งเตือนงบ)"
                        } else {
                            "Set a monthly fuel + expense budget (leave blank to disable)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { input ->
                            budgetText = input.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text(if (isTh) "งบประมาณต่อเดือน (บาท)" else "Monthly Budget (THB)") },
                        placeholder = { Text("5000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = budgetText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    onSaveBudget(value)
                    showEditDialog = false
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                Row {
                    if (monthlyBudgetThb != null) {
                        TextButton(onClick = {
                            onSaveBudget(null)
                            showEditDialog = false
                        }) {
                            Text(if (isTh) "ล้างงบ" else "Clear")
                        }
                    }
                    TextButton(onClick = { showEditDialog = false }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }

    IosGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 2.dp,
        onClick = { showEditDialog = true }
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isTh) "งบประมาณเดือนนี้" else "Monthly Budget",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (monthlyBudgetThb == null || monthlyBudgetThb <= 0.0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isTh) {
                        "เดือนนี้ใช้ไปแล้ว ${strings.formatCurrency(currentMonthSpend)} • แตะเพื่อตั้งงบรายเดือน"
                    } else {
                        "Spent ${strings.formatCurrency(currentMonthSpend)} this month • Tap to set budget"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val ratio = (currentMonthSpend / monthlyBudgetThb).toFloat()
                val pct = (ratio * 100f).roundToInt()
                val barColor = when {
                    ratio >= 1.0f -> Color(0xFFDC2626)
                    ratio >= 0.8f -> Color(0xFFD97706)
                    else -> MaterialTheme.colorScheme.primary
                }
                val statusLabel = when {
                    ratio >= 1.0f -> if (isTh) "เกินงบแล้ว!" else "Over budget!"
                    ratio >= 0.8f -> if (isTh) "ใกล้เต็มงบ" else "Near limit"
                    else -> "$pct%"
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.formatCurrency(currentMonthSpend)} / ${strings.formatCurrency(monthlyBudgetThb)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = barColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = barColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { ratio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}
