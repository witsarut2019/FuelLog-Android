package com.fuellog.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.fuellog.app.data.model.CarBodyStyle
import kotlin.math.PI
import kotlin.math.sin

/**
 * 60fps Minimal Animated Car Stage rendered in Jetpack Compose Canvas.
 * Dynamically adapts its silhouette to the exact [bodyStyle] (Hatchback, Sedan, Crossover,
 * SUV, Pickup, EV Fastback, MPV) and paints the chassis in [carPaintColor].
 *
 * Includes:
 * - Smooth parallax horizon hills/skyline
 * - Continuous gliding road dashes
 * - Rotating 5-spoke alloy wheels
 * - Organic micro suspension bounce
 * - Soft LED headlight beam cone & glowing ruby taillight
 */
@Composable
fun AnimatedCarStage(
    bodyStyle: CarBodyStyle,
    carPaintColor: Color,
    modifier: Modifier = Modifier,
    alignRight: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "car_stage")

    val wheelRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel_spin"
    )

    val roadOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "road_scroll"
    )

    val parallaxOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "horizon_parallax"
    )

    val bouncePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "suspension_bounce"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val roadY = h * 0.80f

        // 1. Minimal Deep Night-Slate to Calm Teal Backdrop
        val bgTop = Color(0xFF0E1722)
        val bgMid = Color(0xFF132631)
        val bgBottom = Color(0xFF0B131B)
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to bgTop,
                0.68f to bgMid,
                1.0f to bgBottom
            )
        )

        // Subtle ambient studio glow tinted softly with car paint
        val carCenterX = if (alignRight) w * 0.68f else w * 0.50f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    carPaintColor.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(carCenterX, roadY - h * 0.18f),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(carCenterX, roadY - h * 0.18f)
        )

        // 2. Gentle Parallax Minimal Horizon Hills
        val hillPeriod = w * 0.85f
        val shift = parallaxOffset * hillPeriod
        val hillPath = Path().apply {
            moveTo(-hillPeriod - shift, roadY)
            var x = -hillPeriod - shift
            while (x < w + hillPeriod) {
                cubicTo(
                    x + hillPeriod * 0.28f, roadY - h * 0.22f,
                    x + hillPeriod * 0.52f, roadY - h * 0.06f,
                    x + hillPeriod, roadY
                )
                x += hillPeriod
            }
            lineTo(w + hillPeriod, roadY)
            close()
        }
        drawPath(path = hillPath, color = Color.White.copy(alpha = 0.045f))

        // 3. Minimal Road Surface & Gliding Lane Dashes
        drawRect(
            color = Color(0xFF0A1017),
            topLeft = Offset(0f, roadY),
            size = Size(w, h - roadY)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(0f, roadY),
            end = Offset(w, roadY),
            strokeWidth = 1.5f
        )

        val dashSpacing = w * 0.16f
        val dashWidth = dashSpacing * 0.42f
        val dashY = roadY + (h - roadY) * 0.48f
        var dx = -(roadOffset * dashSpacing)
        while (dx < w + dashSpacing) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(dx, dashY),
                size = Size(dashWidth, 3.2f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            dx += dashSpacing
        }

        // 4. Car Geometry (scaled cleanly to stage height)
        val carW = (w * if (alignRight) 0.48f else 0.62f).coerceAtMost(h * 2.15f)
        val carH = carW * 0.40f
        val left = carCenterX - carW / 2f
        val bounceY = (sin(bouncePhase.toDouble()) * 1.8).toFloat()
        val wheelR = when (bodyStyle) {
            CarBodyStyle.SUV, CarBodyStyle.PICKUP -> carH * 0.28f
            CarBodyStyle.CROSSOVER -> carH * 0.26f
            else -> carH * 0.24f
        }
        val wheelY = roadY - wheelR
        val rearWheelX = left + carW * 0.22f
        val frontWheelX = left + carW * 0.78f
        val bodyBottomY = wheelY + wheelR * 0.18f + bounceY

        // Soft ground shadow under car
        drawOval(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(left + carW * 0.04f, roadY - 4f),
            size = Size(carW * 0.92f, 10f)
        )

        // Headlight LED Beam Cone (shining forward to the right)
        val headLightX = left + carW * 0.96f
        val headLightY = bodyBottomY - carH * 0.34f
        val beamPath = Path().apply {
            moveTo(headLightX, headLightY - 3f)
            lineTo(headLightX + carW * 0.48f, roadY - 2f)
            lineTo(headLightX + carW * 0.48f, roadY + 6f)
            lineTo(headLightX, headLightY + 5f)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF08A).copy(alpha = 0.34f),
                    Color(0xFFFEF08A).copy(alpha = 0.0f)
                ),
                startX = headLightX,
                endX = headLightX + carW * 0.48f
            )
        )

        // 5. Car Chassis & Cabin Silhouette (7 distinct accurate body styles!)
        val bodyHighlight = lerp(carPaintColor, Color.White, 0.24f)
        val bodyShadow = lerp(carPaintColor, Color.Black, 0.28f)
        val chassisBrush = Brush.verticalGradient(
            0.0f to bodyHighlight,
            0.55f to carPaintColor,
            1.0f to bodyShadow
        )
        val windowColor = Color(0xFF0F1E2B).copy(alpha = 0.92f)
        val windowHighlight = Color.White.copy(alpha = 0.16f)

        val (bodyPath, windowPath) = buildBodyPaths(
            style = bodyStyle,
            left = left,
            bottomY = bodyBottomY,
            w = carW,
            h = carH
        )

        drawPath(path = bodyPath, brush = chassisBrush)
        drawPath(
            path = bodyPath,
            color = Color.White.copy(alpha = 0.18f),
            style = Stroke(width = 1.4f)
        )

        // Cabin Glass
        drawPath(path = windowPath, color = windowColor)
        drawPath(
            path = windowPath,
            color = windowHighlight,
            style = Stroke(width = 1.2f)
        )

        // Crisp Side Character Line
        drawLine(
            color = Color.White.copy(alpha = 0.26f),
            start = Offset(left + carW * 0.12f, bodyBottomY - carH * 0.34f),
            end = Offset(left + carW * 0.86f, bodyBottomY - carH * 0.38f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )

        // Glowing LED Headlight & Ruby Taillight
        drawRoundRect(
            color = Color(0xFFFEF9C3),
            topLeft = Offset(left + carW * 0.90f, bodyBottomY - carH * 0.40f),
            size = Size(carW * 0.075f, carH * 0.11f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(left + carW * 0.02f, bodyBottomY - carH * 0.44f),
            size = Size(carW * 0.055f, carH * 0.12f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // 6. Wheel Arches & Rotating 5-Spoke Alloy Wheels
        drawAlloyWheel(center = Offset(rearWheelX, wheelY), radius = wheelR, rotationDeg = wheelRotation)
        drawAlloyWheel(center = Offset(frontWheelX, wheelY), radius = wheelR, rotationDeg = wheelRotation)
    }
}

private fun buildBodyPaths(
    style: CarBodyStyle,
    left: Float,
    bottomY: Float,
    w: Float,
    h: Float
): Pair<Path, Path> {
    val body = Path()
    val window = Path()

    when (style) {
        CarBodyStyle.HATCHBACK -> {
            // Compact sporty hatchback (Mazda 2, Yaris, Swift, Dolphin)
            body.moveTo(left + w * 0.04f, bottomY)
            body.lineTo(left + w * 0.03f, bottomY - h * 0.46f)
            body.cubicTo(left + w * 0.07f, bottomY - h * 0.86f, left + w * 0.18f, bottomY - h * 0.94f, left + w * 0.34f, bottomY - h * 0.94f)
            body.lineTo(left + w * 0.56f, bottomY - h * 0.92f)
            body.cubicTo(left + w * 0.66f, bottomY - h * 0.86f, left + w * 0.72f, bottomY - h * 0.60f, left + w * 0.77f, bottomY - h * 0.56f)
            body.cubicTo(left + w * 0.88f, bottomY - h * 0.54f, left + w * 0.97f, bottomY - h * 0.46f, left + w * 0.98f, bottomY - h * 0.22f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.15f, bottomY - h * 0.52f)
            window.cubicTo(left + w * 0.18f, bottomY - h * 0.80f, left + w * 0.24f, bottomY - h * 0.84f, left + w * 0.36f, bottomY - h * 0.84f)
            window.lineTo(left + w * 0.54f, bottomY - h * 0.82f)
            window.lineTo(left + w * 0.69f, bottomY - h * 0.54f)
            window.close()
        }

        CarBodyStyle.SEDAN -> {
            // Sleek sporty 3-box sedan (Honda Civic, City, Altis, Mazda 3, BMW 3)
            body.moveTo(left + w * 0.03f, bottomY)
            body.lineTo(left + w * 0.02f, bottomY - h * 0.44f)
            body.lineTo(left + w * 0.12f, bottomY - h * 0.54f)
            body.cubicTo(left + w * 0.22f, bottomY - h * 0.86f, left + w * 0.34f, bottomY - h * 0.90f, left + w * 0.48f, bottomY - h * 0.90f)
            body.cubicTo(left + w * 0.62f, bottomY - h * 0.88f, left + w * 0.69f, bottomY - h * 0.62f, left + w * 0.75f, bottomY - h * 0.54f)
            body.cubicTo(left + w * 0.88f, bottomY - h * 0.52f, left + w * 0.97f, bottomY - h * 0.44f, left + w * 0.98f, bottomY - h * 0.18f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.21f, bottomY - h * 0.52f)
            window.cubicTo(left + w * 0.28f, bottomY - h * 0.80f, left + w * 0.37f, bottomY - h * 0.82f, left + w * 0.50f, bottomY - h * 0.81f)
            window.lineTo(left + w * 0.68f, bottomY - h * 0.52f)
            window.close()
        }

        CarBodyStyle.CROSSOVER -> {
            // Modern CUV / Crossover (HR-V, CX-30, Corolla Cross, Atto 3, Kicks)
            body.moveTo(left + w * 0.03f, bottomY)
            body.lineTo(left + w * 0.03f, bottomY - h * 0.52f)
            body.cubicTo(left + w * 0.09f, bottomY - h * 0.90f, left + w * 0.20f, bottomY - h * 0.98f, left + w * 0.36f, bottomY - h * 0.98f)
            body.lineTo(left + w * 0.58f, bottomY - h * 0.96f)
            body.cubicTo(left + w * 0.68f, bottomY - h * 0.90f, left + w * 0.73f, bottomY - h * 0.66f, left + w * 0.78f, bottomY - h * 0.60f)
            body.cubicTo(left + w * 0.89f, bottomY - h * 0.58f, left + w * 0.97f, bottomY - h * 0.50f, left + w * 0.98f, bottomY - h * 0.20f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.14f, bottomY - h * 0.58f)
            window.cubicTo(left + w * 0.19f, bottomY - h * 0.86f, left + w * 0.26f, bottomY - h * 0.88f, left + w * 0.38f, bottomY - h * 0.88f)
            window.lineTo(left + w * 0.56f, bottomY - h * 0.86f)
            window.lineTo(left + w * 0.71f, bottomY - h * 0.58f)
            window.close()
        }

        CarBodyStyle.SUV -> {
            // Bold full-size SUV (Fortuner, CR-V, MU-X, Everest, Pajero)
            body.moveTo(left + w * 0.03f, bottomY)
            body.lineTo(left + w * 0.02f, bottomY - h * 0.58f)
            body.cubicTo(left + w * 0.04f, bottomY - h * 0.96f, left + w * 0.10f, bottomY - h * 1.06f, left + w * 0.22f, bottomY - h * 1.06f)
            body.lineTo(left + w * 0.60f, bottomY - h * 1.04f)
            body.lineTo(left + w * 0.74f, bottomY - h * 0.64f)
            body.cubicTo(left + w * 0.87f, bottomY - h * 0.64f, left + w * 0.97f, bottomY - h * 0.56f, left + w * 0.98f, bottomY - h * 0.20f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.09f, bottomY - h * 0.62f)
            window.lineTo(left + w * 0.12f, bottomY - h * 0.94f)
            window.lineTo(left + w * 0.57f, bottomY - h * 0.93f)
            window.lineTo(left + w * 0.68f, bottomY - h * 0.62f)
            window.close()
        }

        CarBodyStyle.PICKUP -> {
            // Rugged 4-door Double-Cab Pickup (Hilux Revo, D-Max, Ranger, Triton)
            body.moveTo(left + w * 0.02f, bottomY)
            body.lineTo(left + w * 0.02f, bottomY - h * 0.60f)
            body.lineTo(left + w * 0.33f, bottomY - h * 0.60f) // Open bed line
            body.lineTo(left + w * 0.35f, bottomY - h * 1.04f) // Cab rear pillar
            body.lineTo(left + w * 0.62f, bottomY - h * 1.04f)
            body.lineTo(left + w * 0.74f, bottomY - h * 0.64f)
            body.cubicTo(left + w * 0.87f, bottomY - h * 0.64f, left + w * 0.97f, bottomY - h * 0.56f, left + w * 0.98f, bottomY - h * 0.20f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.39f, bottomY - h * 0.62f)
            window.lineTo(left + w * 0.39f, bottomY - h * 0.93f)
            window.lineTo(left + w * 0.59f, bottomY - h * 0.93f)
            window.lineTo(left + w * 0.69f, bottomY - h * 0.62f)
            window.close()
        }

        CarBodyStyle.EV_FASTBACK -> {
            // Low-slung aerodynamic EV Fastback (BYD Seal, Tesla Model 3, MG4)
            body.moveTo(left + w * 0.03f, bottomY)
            body.lineTo(left + w * 0.02f, bottomY - h * 0.42f)
            body.cubicTo(left + w * 0.14f, bottomY - h * 0.76f, left + w * 0.32f, bottomY - h * 0.88f, left + w * 0.50f, bottomY - h * 0.86f)
            body.cubicTo(left + w * 0.64f, bottomY - h * 0.84f, left + w * 0.72f, bottomY - h * 0.58f, left + w * 0.78f, bottomY - h * 0.50f)
            body.cubicTo(left + w * 0.90f, bottomY - h * 0.46f, left + w * 0.98f, bottomY - h * 0.36f, left + w * 0.99f, bottomY - h * 0.16f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.17f, bottomY - h * 0.48f)
            window.cubicTo(left + w * 0.28f, bottomY - h * 0.78f, left + w * 0.42f, bottomY - h * 0.79f, left + w * 0.54f, bottomY - h * 0.77f)
            window.lineTo(left + w * 0.71f, bottomY - h * 0.48f)
            window.close()
        }

        CarBodyStyle.MPV -> {
            // Tall spacious 7-seater MPV (Xpander, Veloz, BR-V, Ertiga)
            body.moveTo(left + w * 0.03f, bottomY)
            body.lineTo(left + w * 0.02f, bottomY - h * 0.56f)
            body.cubicTo(left + w * 0.04f, bottomY - h * 0.98f, left + w * 0.10f, bottomY - h * 1.04f, left + w * 0.24f, bottomY - h * 1.04f)
            body.lineTo(left + w * 0.64f, bottomY - h * 1.02f)
            body.cubicTo(left + w * 0.74f, bottomY - h * 0.94f, left + w * 0.80f, bottomY - h * 0.64f, left + w * 0.84f, bottomY - h * 0.58f)
            body.cubicTo(left + w * 0.92f, bottomY - h * 0.54f, left + w * 0.98f, bottomY - h * 0.46f, left + w * 0.98f, bottomY - h * 0.18f)
            body.lineTo(left + w * 0.96f, bottomY)
            body.close()

            window.moveTo(left + w * 0.09f, bottomY - h * 0.60f)
            window.lineTo(left + w * 0.12f, bottomY - h * 0.92f)
            window.lineTo(left + w * 0.61f, bottomY - h * 0.91f)
            window.lineTo(left + w * 0.76f, bottomY - h * 0.60f)
            window.close()
        }
    }

    return body to window
}

private fun DrawScope.drawAlloyWheel(
    center: Offset,
    radius: Float,
    rotationDeg: Float
) {
    // Dark wheel well cutout
    drawCircle(color = Color(0xFF0A0F14), radius = radius * 1.18f, center = center)
    // Rubber tire
    drawCircle(color = Color(0xFF1F2937), radius = radius, center = center)
    // Alloy rim
    drawCircle(color = Color(0xFFCBD5E1), radius = radius * 0.62f, center = center)
    drawCircle(color = Color(0xFF334155), radius = radius * 0.50f, center = center)

    // Rotating 5-spoke pattern
    rotate(degrees = rotationDeg, pivot = center) {
        for (i in 0 until 5) {
            rotate(degrees = i * 72f, pivot = center) {
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = center,
                    end = Offset(center.x, center.y - radius * 0.54f),
                    strokeWidth = radius * 0.16f,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // Center hub cap
    drawCircle(color = Color(0xFF94A3B8), radius = radius * 0.18f, center = center)
}
