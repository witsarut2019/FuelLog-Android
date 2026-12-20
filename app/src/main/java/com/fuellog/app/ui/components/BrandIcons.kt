package com.fuellog.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fuellog.app.R
import com.fuellog.app.data.model.ExpenseCategory
import java.util.Locale

enum class FuelBrand {
    PTT, BANGCHAK, CALTEX, SHELL, PT, SUSCO, ESSO,
    EV_PLUZ, PEA_VOLTA, EA_ANYWHERE, ELEX_EGAT, TESLA_SC, REVER, HOME_EV,
    GENERIC
}

fun detectFuelBrand(stationName: String): FuelBrand {
    val s = stationName.lowercase(Locale.US)
    return when {
        s.contains("pluz") || s.contains("ev station") -> FuelBrand.EV_PLUZ
        s.contains("volta") || s.contains("pea") -> FuelBrand.PEA_VOLTA
        s.contains("ea anywhere") || s.contains("anywhere") -> FuelBrand.EA_ANYWHERE
        s.contains("elex") || s.contains("egat") -> FuelBrand.ELEX_EGAT
        s.contains("tesla") || s.contains("supercharger") -> FuelBrand.TESLA_SC
        s.contains("rever") || s.contains("sharger") -> FuelBrand.REVER
        s.contains("home") || s.contains("wallbox") || s.contains("ที่บ้าน") || s.contains("บ้าน") -> FuelBrand.HOME_EV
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

@DrawableRes
private fun fuelBrandLogoRes(brand: FuelBrand): Int? = when (brand) {
    FuelBrand.PTT -> R.drawable.logo_station_ptt
    FuelBrand.BANGCHAK -> R.drawable.logo_station_bangchak
    FuelBrand.CALTEX -> R.drawable.logo_station_caltex
    FuelBrand.SHELL -> R.drawable.logo_station_shell
    FuelBrand.PT -> R.drawable.logo_station_pt
    FuelBrand.SUSCO -> R.drawable.logo_station_susco
    FuelBrand.ESSO -> R.drawable.logo_station_esso
    else -> null
}

private data class EvBadgeStyle(
    val shortLabel: String,
    val startColor: Color,
    val endColor: Color
)

private fun evBadgeStyle(brand: FuelBrand): EvBadgeStyle? = when (brand) {
    FuelBrand.EV_PLUZ -> EvBadgeStyle("PluZ", Color(0xFF005EB8), Color(0xFF06B6D4))
    FuelBrand.PEA_VOLTA -> EvBadgeStyle("PEA", Color(0xFF6B21A8), Color(0xFFD946EF))
    FuelBrand.EA_ANYWHERE -> EvBadgeStyle("EA", Color(0xFF047857), Color(0xFF10B981))
    FuelBrand.ELEX_EGAT -> EvBadgeStyle("EleX", Color(0xFF1E3A8A), Color(0xFFEAB308))
    FuelBrand.TESLA_SC -> EvBadgeStyle("T⚡", Color(0xFFB91C1C), Color(0xFFEF4444))
    FuelBrand.REVER -> EvBadgeStyle("REV", Color(0xFF0F172A), Color(0xFF0284C7))
    FuelBrand.HOME_EV -> EvBadgeStyle("HOME", Color(0xFF065F46), Color(0xFF14B8A6))
    else -> null
}

/**
 * Official Thai gas station brand logo badge (PTT, Bangchak, Caltex, Shell, PT, SUSCO, Esso)
 * AND Thai EV charging network badges (EV Station PluZ, PEA VOLTA, EA Anywhere, EleX, Tesla, RÊVER, Home).
 */
@Composable
fun FuelStationBadge(
    stationName: String,
    size: Dp = 42.dp,
    isElectric: Boolean = false
) {
    val brand = detectFuelBrand(stationName)
    val logoRes = fuelBrandLogoRes(brand)
    val evStyle = evBadgeStyle(brand)
    val cornerRadius = if (size <= 28.dp) 7.dp else 12.dp

    if (logoRes != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color.White)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(cornerRadius)
                )
                .padding(if (size <= 28.dp) 2.dp else 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = brand.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (evStyle != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Brush.linearGradient(listOf(evStyle.startColor, evStyle.endColor))),
            contentAlignment = Alignment.Center
        ) {
            if (size <= 24.dp) {
                Icon(
                    imageVector = Icons.Filled.BatteryChargingFull,
                    contentDescription = evStyle.shortLabel,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.65f)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = evStyle.shortLabel,
                        color = Color.White,
                        fontSize = if (size >= 40.dp) 10.sp else 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    if (isElectric) Color(0xFF0284C7).copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isElectric) Icons.Filled.BatteryChargingFull else Icons.Filled.LocalGasStation,
                contentDescription = null,
                tint = if (isElectric) Color(0xFF0284C7) else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

/**
 * Official Thai Easy Pass / EXAT (การทางพิเศษแห่งประเทศไทย) logo badge.
 */
@Composable
fun EasyPassLogoBadge(size: Dp = 44.dp) {
    val cornerRadius = if (size <= 28.dp) 7.dp else 12.dp
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White)
            .border(
                width = 1.dp,
                color = Color(0xFF0066B3).copy(alpha = 0.25f),
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(if (size <= 28.dp) 2.dp else 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_thai_easypass),
            contentDescription = "Thai Easy Pass (EXAT)",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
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

data class ThaiFuelGradeStyle(
    val shortCode: String,
    val subLabel: String?,
    val bgColor: Color,
    val textColor: Color = Color.White
)

fun fuelGradeStyleFor(fuelType: com.fuellog.app.data.model.FuelType): ThaiFuelGradeStyle = when (fuelType) {
    com.fuellog.app.data.model.FuelType.DIESEL_PREMIUM -> ThaiFuelGradeStyle("Premium", "ดีเซล", Color(0xFF94A3B8))
    com.fuellog.app.data.model.FuelType.DIESEL_B7 -> ThaiFuelGradeStyle("Diesel", "B7", Color(0xFF0072BC))
    com.fuellog.app.data.model.FuelType.BENZENE_95 -> ThaiFuelGradeStyle("เบนซิน", null, Color(0xFFFFCC00), Color(0xFF111827))
    com.fuellog.app.data.model.FuelType.GASOHOL_95 -> ThaiFuelGradeStyle("95", "Gasohol", Color(0xFFF37021))
    com.fuellog.app.data.model.FuelType.GASOHOL_91 -> ThaiFuelGradeStyle("91", "Gasohol", Color(0xFF00A651))
    com.fuellog.app.data.model.FuelType.E20 -> ThaiFuelGradeStyle("E20", "แก๊สโซฮอล์", Color(0xFF8DC63F))
    com.fuellog.app.data.model.FuelType.E85 -> ThaiFuelGradeStyle("E85", "แก๊สโซฮอล์", Color(0xFFA3238E))
    com.fuellog.app.data.model.FuelType.LPG -> ThaiFuelGradeStyle("LPG", null, Color(0xFF0D9488))
    com.fuellog.app.data.model.FuelType.NGV -> ThaiFuelGradeStyle("NGV", null, Color(0xFF0284C7))
    com.fuellog.app.data.model.FuelType.HYBRID -> ThaiFuelGradeStyle("HEV", null, Color(0xFF059669))
    com.fuellog.app.data.model.FuelType.EV -> ThaiFuelGradeStyle("⚡ EV", null, Color(0xFF0284C7))
}

fun fuelGradeStyleFromOilName(oilName: String): ThaiFuelGradeStyle {
    val s = oilName.lowercase(Locale.US)
    return when {
        s.contains("พรีเมียม") && (s.contains("ดีเซล") || s.contains("diesel")) ->
            ThaiFuelGradeStyle("Premium", "ดีเซล", Color(0xFF94A3B8))
        s.contains("b20") ->
            ThaiFuelGradeStyle("B20", "ดีเซล", Color(0xFFC8102E))
        s.contains("b10") ->
            ThaiFuelGradeStyle("B10", "ดีเซล", Color(0xFF1E3A8A))
        s.contains("ดีเซล") || s.contains("diesel") ->
            ThaiFuelGradeStyle("Diesel", "ดีเซล", Color(0xFF0072BC))
        s.contains("e85") ->
            ThaiFuelGradeStyle("E85", "แก๊สโซฮอล์", Color(0xFFA3238E))
        s.contains("e20") ->
            ThaiFuelGradeStyle("E20", "แก๊สโซฮอล์", Color(0xFF8DC63F))
        s.contains("97") || (s.contains("พรีเมียม") && s.contains("95")) ->
            ThaiFuelGradeStyle("97", "Premium", Color(0xFFEA580C))
        s.contains("95") && (s.contains("แก๊สโซฮอล์") || s.contains("gasohol") || s.contains("evo") || s.contains("s ")) ->
            ThaiFuelGradeStyle("95", "Gasohol", Color(0xFFF37021))
        s.contains("91") ->
            ThaiFuelGradeStyle("91", "Gasohol", Color(0xFF00A651))
        s.contains("เบนซิน") || s.contains("benzene") || s.contains("gasoline") ->
            ThaiFuelGradeStyle("เบนซิน", null, Color(0xFFFFCC00), Color(0xFF111827))
        s.contains("lpg") ->
            ThaiFuelGradeStyle("LPG", null, Color(0xFF0D9488))
        s.contains("ngv") ->
            ThaiFuelGradeStyle("NGV", null, Color(0xFF0284C7))
        else ->
            ThaiFuelGradeStyle("95", "Gasohol", Color(0xFFF37021))
    }
}

/**
 * Compact Thai fuel-grade color badge pill (matching official Thai gas station colors).
 */
@Composable
fun ThaiFuelGradeBadge(
    fuelType: com.fuellog.app.data.model.FuelType,
    modifier: Modifier = Modifier
) {
    val style = fuelGradeStyleFor(fuelType)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(style.bgColor)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = style.shortCode,
            color = style.textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Official Thai fuel price-board grade pill (e.g. Orange Gasohol 95, Green Gasohol 91, Lime E20, Purple E85, Yellow เบนซิน, Blue Diesel).
 */
@Composable
fun ThaiFuelPriceBoardPill(
    oilName: String,
    modifier: Modifier = Modifier
) {
    val style = fuelGradeStyleFromOilName(oilName)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(style.bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!style.subLabel.isNullOrBlank()) {
                Text(
                    text = style.subLabel,
                    color = style.textColor.copy(alpha = 0.9f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 10.sp,
                    maxLines = 1
                )
            }
            Text(
                text = style.shortCode,
                color = style.textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 16.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Minimalist FuelLog App Brand Logo mark (uses the exact minimalist adaptive icon vectors
 * so the Overview header matches the launcher icon and launch splash screen).
 */
@Composable
fun FuelLogMinimalLogo(
    size: Dp = 34.dp,
    modifier: Modifier = Modifier
) {
    val corner = size * 0.28f
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "FuelLog Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.38f
                    scaleY = 1.38f
                }
        )
    }
}


