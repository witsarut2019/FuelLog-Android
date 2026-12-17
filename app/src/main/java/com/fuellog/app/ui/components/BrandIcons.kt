package com.fuellog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fuellog.app.data.model.ExpenseCategory
import java.util.Locale

enum class FuelBrand {
    PTT, BANGCHAK, CALTEX, SHELL, PT, SUSCO, ESSO, GENERIC
}

fun detectFuelBrand(stationName: String): FuelBrand {
    val s = stationName.lowercase(Locale.US)
    return when {
        s.contains("ptt") || s.contains("ปตท") -> FuelBrand.PTT
        s.contains("bangchak") || s.contains("บางจาก") || s.contains("bcp") -> FuelBrand.BANGCHAK
        s.contains("caltex") || s.contains("คาลเท็กซ์") -> FuelBrand.CALTEX
        s.contains("shell") || s.contains("เชลล์") -> FuelBrand.SHELL
        s.contains("susco") || s.contains("ซัสโก้") -> FuelBrand.SUSCO
        s.contains("esso") || s.contains("เอสโซ่") -> FuelBrand.ESSO
        Regex("(^|\\W)pt(\\W|$)").containsMatchIn(s) || s.contains("พีที") -> FuelBrand.PT
        else -> FuelBrand.GENERIC
    }
}

/**
 * Stylized Thai gas station brand emblem badge (PTT, Bangchak, Caltex, Shell, PT, SUSCO, Esso).
 */
@Composable
fun FuelStationBadge(
    stationName: String,
    size: Dp = 42.dp
) {
    val brand = detectFuelBrand(stationName)
    when (brand) {
        FuelBrand.PTT -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF003B8E), Color(0xFF0284C7))
                        )
                    )
                    .border(1.5.dp, Color(0xFFEF4444), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PTT",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        FuelBrand.BANGCHAK -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF15803D), Color(0xFF65A30D))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "BCP",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        FuelBrand.CALTEX -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFC62828)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "★",
                        color = Color.White,
                        fontSize = 14.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        text = "CTX",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 9.sp
                    )
                }
            }
        }

        FuelBrand.SHELL -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFACC15))
                    .border(2.dp, Color(0xFFDC2626), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SHELL",
                    color = Color(0xFFDC2626),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        FuelBrand.PT -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF16A34A))
                    .border(1.5.dp, Color(0xFFF97316), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PT",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        FuelBrand.SUSCO -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1D4ED8), Color(0xFFDC2626))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SUSCO",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        FuelBrand.ESSO -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(2.dp, Color(0xFFDC2626), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Esso",
                    color = Color(0xFF1D4ED8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        FuelBrand.GENERIC -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalGasStation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

/**
 * Custom EasyPass emblem badge (EXAT blue + golden expressway signal arc + bold "Easy / PASS" styling).
 */
@Composable
fun EasyPassLogoBadge(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF003DA5), Color(0xFF1D6CE0))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val arcW = this.size.width * 0.55f
            val arcH = this.size.height * 0.35f
            drawArc(
                color = Color(0xFFFACC15),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset((this.size.width - arcW) / 2f, this.size.height * 0.08f),
                size = Size(arcW, arcH),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFFDE047).copy(alpha = 0.7f),
                startAngle = 220f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset((this.size.width - arcW * 0.65f) / 2f, this.size.height * 0.16f),
                size = Size(arcW * 0.65f, arcH * 0.65f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Easy",
                color = Color(0xFFFACC15),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 10.sp
            )
            Text(
                text = "PASS",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                lineHeight = 9.sp
            )
        }
    }
}

/**
 * Custom M-Flow highway badge.
 */
@Composable
fun MFlowLogoBadge(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF0284C7))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "M",
                color = Color(0xFF38BDF8),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 13.sp
            )
            Text(
                text = "FLOW",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 8.sp
            )
        }
    }
}

/**
 * Smart expense badge: shows EasyPass / M-Flow logo when matched, specific item icons
 * (Battery, Tire, Brake) when detected in title, or colorful category badge otherwise.
 */
@Composable
fun ExpenseItemBadge(
    title: String,
    vendor: String,
    category: ExpenseCategory,
    size: Dp = 44.dp
) {
    val text = "$title $vendor".lowercase(Locale.US)
    when {
        text.contains("easypass") || text.contains("easy pass") || text.contains("exat") -> {
            EasyPassLogoBadge(size = size)
        }

        text.contains("m-flow") || text.contains("mflow") -> {
            MFlowLogoBadge(size = size)
        }

        category == ExpenseCategory.TOLL && (text.contains("ทางด่วน") || text.contains("toll")) -> {
            EasyPassLogoBadge(size = size)
        }

        text.contains("แบต") || text.contains("battery") -> {
            MenuIconBadge(
                icon = Icons.Filled.BatteryChargingFull,
                bgColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                iconColor = Color(0xFF15803D),
                size = size
            )
        }

        text.contains("ยาง") || text.contains("tire") -> {
            MenuIconBadge(
                icon = Icons.Filled.TireRepair,
                bgColor = Color(0xFFC62828).copy(alpha = 0.16f),
                iconColor = Color(0xFFC62828),
                size = size
            )
        }

        text.contains("เบรค") || text.contains("เบรก") || text.contains("brake") -> {
            MenuIconBadge(
                icon = Icons.Filled.Warning,
                bgColor = Color(0xFFAD1457).copy(alpha = 0.16f),
                iconColor = Color(0xFFAD1457),
                size = size
            )
        }

        else -> {
            val catColor = Color(category.colorHex)
            MenuIconBadge(
                icon = categoryIcon(category),
                bgColor = catColor.copy(alpha = 0.15f),
                iconColor = catColor,
                size = size
            )
        }
    }
}

/**
 * Polished rounded-square icon container for menus, settings, and feature rows.
 */
@Composable
fun MenuIconBadge(
    icon: ImageVector,
    bgColor: Color,
    iconColor: Color,
    size: Dp = 40.dp,
    circle: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(if (circle) CircleShape else RoundedCornerShape(12.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
