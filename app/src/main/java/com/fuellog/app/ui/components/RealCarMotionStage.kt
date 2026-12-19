package com.fuellog.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.fuellog.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private enum class CarPhotoBaseMode {
    RED,
    BLUE,
    NEUTRAL
}

private data class WheelSpec(
    val cx: Float, // normalized X in 16:9 image (0..1)
    val cy: Float, // normalized Y in 16:9 image (0..1)
    val rx: Float, // ellipse horizontal radius as fraction of image width
    val ry: Float  // ellipse vertical radius as fraction of image height
)

private data class CarMotionGeometry(
    val frontWheel: WheelSpec,
    val rearWheel: WheelSpec,
    val headlightX: Float,
    val headlightY: Float,
    val roadY: Float
)

private fun geometryForDrawable(@DrawableRes imageRes: Int): CarMotionGeometry = when (imageRes) {
    R.drawable.car_mazda2 -> CarMotionGeometry(
        frontWheel = WheelSpec(0.618f, 0.708f, 0.036f, 0.092f),
        rearWheel = WheelSpec(0.903f, 0.680f, 0.025f, 0.072f),
        headlightX = 0.495f, headlightY = 0.565f, roadY = 0.815f
    )
    R.drawable.car_honda_civic -> CarMotionGeometry(
        frontWheel = WheelSpec(0.635f, 0.678f, 0.036f, 0.095f),
        rearWheel = WheelSpec(0.888f, 0.625f, 0.025f, 0.072f),
        headlightX = 0.505f, headlightY = 0.545f, roadY = 0.785f
    )
    R.drawable.car_honda_hrv -> CarMotionGeometry(
        frontWheel = WheelSpec(0.742f, 0.680f, 0.033f, 0.098f),
        rearWheel = WheelSpec(0.916f, 0.630f, 0.022f, 0.074f),
        headlightX = 0.640f, headlightY = 0.515f, roadY = 0.790f
    )
    R.drawable.car_toyota_yaris -> CarMotionGeometry(
        frontWheel = WheelSpec(0.705f, 0.672f, 0.031f, 0.098f),
        rearWheel = WheelSpec(0.906f, 0.600f, 0.020f, 0.068f),
        headlightX = 0.605f, headlightY = 0.525f, roadY = 0.785f
    )
    R.drawable.car_toyota_fortuner -> CarMotionGeometry(
        frontWheel = WheelSpec(0.642f, 0.702f, 0.035f, 0.098f),
        rearWheel = WheelSpec(0.875f, 0.660f, 0.026f, 0.080f),
        headlightX = 0.540f, headlightY = 0.520f, roadY = 0.810f
    )
    R.drawable.car_toyota_hilux -> CarMotionGeometry(
        frontWheel = WheelSpec(0.665f, 0.688f, 0.035f, 0.102f),
        rearWheel = WheelSpec(0.865f, 0.630f, 0.025f, 0.076f),
        headlightX = 0.570f, headlightY = 0.510f, roadY = 0.805f
    )
    R.drawable.car_mitsubishi_xpander -> CarMotionGeometry(
        frontWheel = WheelSpec(0.578f, 0.688f, 0.034f, 0.095f),
        rearWheel = WheelSpec(0.868f, 0.640f, 0.025f, 0.074f),
        headlightX = 0.455f, headlightY = 0.545f, roadY = 0.795f
    )
    R.drawable.car_byd_seal -> CarMotionGeometry(
        frontWheel = WheelSpec(0.630f, 0.692f, 0.035f, 0.098f),
        rearWheel = WheelSpec(0.892f, 0.645f, 0.024f, 0.072f),
        headlightX = 0.510f, headlightY = 0.555f, roadY = 0.805f
    )
    R.drawable.car_tesla_model3 -> CarMotionGeometry(
        frontWheel = WheelSpec(0.695f, 0.652f, 0.034f, 0.098f),
        rearWheel = WheelSpec(0.916f, 0.605f, 0.022f, 0.072f),
        headlightX = 0.585f, headlightY = 0.525f, roadY = 0.770f
    )
    else -> CarMotionGeometry(
        frontWheel = WheelSpec(0.635f, 0.678f, 0.036f, 0.095f),
        rearWheel = WheelSpec(0.888f, 0.625f, 0.025f, 0.072f),
        headlightX = 0.505f, headlightY = 0.545f, roadY = 0.785f
    )
}

private fun baseModeForDrawable(@DrawableRes imageRes: Int): CarPhotoBaseMode = when (imageRes) {
    R.drawable.car_mazda2 -> CarPhotoBaseMode.RED
    R.drawable.car_byd_seal -> CarPhotoBaseMode.BLUE
    else -> CarPhotoBaseMode.NEUTRAL
}

private object CarPaintBitmapCache {
    private val cache = LruCache<Long, ImageBitmap>(10)

    fun key(@DrawableRes imageRes: Int, colorArgb: Int): Long {
        return (imageRes.toLong() shl 32) or (colorArgb.toLong() and 0xFFFFFFFFL)
    }

    fun get(@DrawableRes imageRes: Int, colorArgb: Int): ImageBitmap? =
        cache.get(key(imageRes, colorArgb))

    fun put(@DrawableRes imageRes: Int, colorArgb: Int, bitmap: ImageBitmap) {
        cache.put(key(imageRes, colorArgb), bitmap)
    }
}

/**
 * Recolors only the car body paint in a dark-studio automotive photograph while preserving
 * metallic clearcoat highlights, dark studio backdrop, tires, grilles, and headlights.
 */
private fun renderRepaintedCarBitmap(
    context: Context,
    @DrawableRes imageRes: Int,
    targetColorArgb: Int
): ImageBitmap? {
    CarPaintBitmapCache.get(imageRes, targetColorArgb)?.let { return it }

    val opts = BitmapFactory.Options().apply {
        inMutable = true
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = BitmapFactory.decodeResource(context.resources, imageRes, opts) ?: return null

    val srcBitmap = if (decoded.width > 800) {
        val scaled = Bitmap.createScaledBitmap(decoded, 800, 450, true)
        decoded.recycle()
        scaled
    } else {
        decoded
    }

    val w = srcBitmap.width
    val h = srcBitmap.height
    val pixels = IntArray(w * h)
    srcBitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    val baseMode = baseModeForDrawable(imageRes)

    val tr = ((targetColorArgb ushr 16) and 0xFF) / 255f
    val tg = ((targetColorArgb ushr 8) and 0xFF) / 255f
    val tb = (targetColorArgb and 0xFF) / 255f
    val tMax = max(tr, max(tg, tb))
    val tMin = min(tr, min(tg, tb))
    val tSat = if (tMax < 0.001f) 0f else (tMax - tMin) / tMax
    val tLum = 0.299f * tr + 0.587f * tg + 0.114f * tb

    val nr = if (tMax > 0.01f) tr / tMax else 1f
    val ng = if (tMax > 0.01f) tg / tMax else 1f
    val nb = if (tMax > 0.01f) tb / tMax else 1f

    val invW = 1f / w.toFloat()
    val invH = 1f / h.toFloat()
    val isChromaticBase = baseMode != CarPhotoBaseMode.NEUTRAL

    for (y in 0 until h) {
        val ny = y * invH
        if (ny < 0.16f || (!isChromaticBase && ny > 0.86f)) continue

        val vy = when {
            ny < 0.24f -> (ny - 0.16f) / 0.08f
            !isChromaticBase && ny > 0.78f -> (0.86f - ny) / 0.08f
            else -> 1f
        }

        val rowOffset = y * w
        for (x in 0 until w) {
            val nx = x * invW
            if (nx < 0.25f) continue
            val vx = if (nx > 0.35f) 1f else (nx - 0.25f) / 0.10f

            val idx = rowOffset + x
            val argb = pixels[idx]
            val rf = ((argb ushr 16) and 0xFF) * (1f / 255f)
            val gf = ((argb ushr 8) and 0xFF) * (1f / 255f)
            val bf = (argb and 0xFF) * (1f / 255f)

            val cMax = max(rf, max(gf, bf))
            val cMin = min(rf, min(gf, bf))
            val sat = if (cMax < 0.001f) 0f else (cMax - cMin) / cMax
            val lum = 0.299f * rf + 0.587f * gf + 0.114f * bf

            var mask = when (baseMode) {
                CarPhotoBaseMode.RED -> {
                    val redness = rf - max(gf, bf)
                    if (redness <= 0.035f) continue
                    min(1f, (redness - 0.035f) / 0.14f)
                }

                CarPhotoBaseMode.BLUE -> {
                    val blueness = bf - min(rf, gf)
                    if (blueness <= 0.035f || bf <= rf) continue
                    min(1f, (blueness - 0.035f) / 0.14f)
                }

                CarPhotoBaseMode.NEUTRAL -> {
                    if (lum < 0.24f) continue
                    if (sat > 0.26f && rf > gf + 0.08f) continue
                    val lumW = min(1f, (lum - 0.24f) / 0.14f)
                    val specProtect = if (lum < 0.92f) 1f else max(0.25f, (1f - lum) / 0.08f)
                    lumW * specProtect
                }
            }

            mask *= vx * vy
            if (mask <= 0.005f) continue

            val baseL = if (isChromaticBase) cMax * 0.85f else lum
            val rawHi = max(0f, (baseL - 0.72f) / 0.28f)
            val highlight = rawHi * rawHi

            val outR: Float
            val outG: Float
            val outB: Float

            if (tSat > 0.15f) {
                val paintL = baseL.toDouble().pow(1.15).toFloat() * (0.45f + 0.65f * tLum)
                outR = paintL * (nr * 0.92f + 0.08f) + highlight * 0.42f
                outG = paintL * (ng * 0.92f + 0.08f) + highlight * 0.42f
                outB = paintL * (nb * 0.92f + 0.08f) + highlight * 0.42f
            } else {
                when {
                    tLum > 0.75f -> {
                        val v = min(1f, baseL.toDouble().pow(0.72).toFloat() * 1.06f)
                        outR = v
                        outG = v
                        outB = min(1f, v * 1.01f)
                    }

                    tLum > 0.48f -> {
                        val v = min(1f, baseL.toDouble().pow(0.95).toFloat() * 0.86f)
                        outR = v * 0.97f
                        outG = v * 0.99f
                        outB = min(1f, v * 1.03f)
                    }

                    tLum > 0.18f -> {
                        val v = min(1f, baseL.toDouble().pow(1.35).toFloat() * 0.56f + highlight * 0.35f)
                        outR = v * 0.95f
                        outG = v * 0.98f
                        outB = min(1f, v * 1.05f)
                    }

                    else -> {
                        val v = min(1f, baseL.toDouble().pow(1.85).toFloat() * 0.32f + highlight * 0.48f)
                        outR = v * 0.96f
                        outG = v * 0.98f
                        outB = min(1f, v * 1.03f)
                    }
                }
            }

            val invMask = 1f - mask
            val fr = min(1f, rf * invMask + min(1f, outR) * mask)
            val fg = min(1f, gf * invMask + min(1f, outG) * mask)
            val fb = min(1f, bf * invMask + min(1f, outB) * mask)

            pixels[idx] = (0xFF shl 24) or
                ((fr * 255f).toInt() shl 16) or
                ((fg * 255f).toInt() shl 8) or
                (fb * 255f).toInt()
        }
    }

    srcBitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    val imageBitmap = srcBitmap.asImageBitmap()
    CarPaintBitmapCache.put(imageRes, targetColorArgb, imageBitmap)
    return imageBitmap
}

/**
 * Photorealistic real-car hero backdrop with live paint recoloring + 60fps driving motion:
 * - Perspective-locked spinning alloy wheels with realistic motion-blur spokes (CCW forward spin)
 * - Subtle road suspension bounce & passing highway speed lines under the tires
 * - Soft LED headlight glow & gliding overhead tunnel light sheen
 * - Supports Pause/Play toggle via [isDriving]
 */
@Composable
fun RealCarMotionStage(
    @DrawableRes imageRes: Int,
    accentColor: Color,
    isDriving: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetArgb = accentColor.toArgb()
    val geometry = remember(imageRes) { geometryForDrawable(imageRes) }

    var paintedBitmap by remember(imageRes, targetArgb) {
        mutableStateOf(CarPaintBitmapCache.get(imageRes, targetArgb))
    }

    LaunchedEffect(imageRes, targetArgb) {
        if (paintedBitmap == null) {
            paintedBitmap = withContext(Dispatchers.Default) {
                renderRepaintedCarBitmap(context, imageRes, targetArgb)
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "realCarDrivingMotion")

    // Wheel rotation angle: 0 -> 360 deg continuously (car faces left -> forward = CCW)
    val wheelAngleDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 440, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheelSpin"
    )

    // Road speed lines phase: 0 -> 1 continuously (moves left-to-right under the tires)
    val roadPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "roadPhase"
    )

    // Subtle suspension heave wave while cruising
    val heavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "suspensionHeave"
    )

    // Overhead highway light sweep
    val sheenProgress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "highwaySheen"
    )

    val activeWheelAngle = if (isDriving) -wheelAngleDeg else 0f
    val activeHeaveY = if (isDriving) sin(heavePhase) * 2.2f + sin(heavePhase * 2.3f) * 0.7f else 0f
    val activeTiltDeg = if (isDriving) cos(heavePhase) * 0.22f else 0f
    val baseScale = 1.04f

    Box(
        modifier = modifier.background(Color(0xFF0A1118))
    ) {
        // 1. Real Car Photo + Perspective-Locked Spinning Wheels & Headlight Cone
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = baseScale
                    scaleY = baseScale
                    translationY = activeHeaveY
                    rotationZ = activeTiltDeg
                }
        ) {
            Crossfade(
                targetState = Pair(imageRes, paintedBitmap),
                animationSpec = tween(durationMillis = 360),
                label = "carPhotoPaintCrossfade",
                modifier = Modifier.fillMaxSize()
            ) { (resId, bmp) ->
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Spinning Wheel Rims + Headlight Glow locked to exact ContentScale.Crop coordinates
            if (isDriving) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val srcAspect = 16f / 9f
                    val dstAspect = size.width / size.height
                    val drawW: Float
                    val drawH: Float
                    val offsetX: Float
                    val offsetY: Float
                    if (dstAspect > srcAspect) {
                        drawW = size.width
                        drawH = size.width / srcAspect
                        offsetX = 0f
                        offsetY = (size.height - drawH) * 0.5f
                    } else {
                        drawH = size.height
                        drawW = size.height * srcAspect
                        offsetX = (size.width - drawW) * 0.5f
                        offsetY = 0f
                    }

                    // Soft LED headlight glow shining forward-left
                    val hlX = offsetX + geometry.headlightX * drawW
                    val hlY = offsetY + geometry.headlightY * drawH
                    val beamRadius = drawW * 0.24f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFE0F2FE).copy(alpha = 0.26f),
                                Color(0xFFBAE6FD).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(hlX - beamRadius * 0.45f, hlY + beamRadius * 0.14f),
                            radius = beamRadius
                        ),
                        radius = beamRadius,
                        center = Offset(hlX - beamRadius * 0.45f, hlY + beamRadius * 0.14f)
                    )

                    // Front & Rear Spinning Alloy Wheels
                    drawSpinningAlloyWheel(
                        wheel = geometry.frontWheel,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        drawW = drawW,
                        drawH = drawH,
                        angleDeg = activeWheelAngle
                    )
                    drawSpinningAlloyWheel(
                        wheel = geometry.rearWheel,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        drawW = drawW,
                        drawH = drawH,
                        angleDeg = activeWheelAngle
                    )
                }
            }
        }

        // 2. High-Speed Road Surface Lines, Passing Overhead Light Sheen & Floor Glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft bottom studio reflection tinted gently with vehicle's paint color
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.70f to Color.Transparent,
                    1.0f to accentColor.copy(alpha = 0.15f)
                )
            )

            if (isDriving) {
                // Rushing road speed streaks moving left -> right below the car tires
                val laneYPositions = listOf(0.84f, 0.89f, 0.94f)
                laneYPositions.forEachIndexed { rowIdx, yFrac ->
                    val y = h * yFrac
                    val speedMul = 1f + rowIdx * 0.35f
                    val phase = (roadPhase * speedMul) % 1f
                    val segSpacing = w * 0.32f
                    val segLen = w * (0.11f + rowIdx * 0.03f)
                    val alpha = 0.16f + rowIdx * 0.06f

                    for (i in -1..4) {
                        val startX = (i * segSpacing) + (phase * segSpacing)
                        val endX = startX + segLen
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = alpha),
                                    Color.Transparent
                                ),
                                startX = startX,
                                endX = endX
                            ),
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = 2.2f + rowIdx * 0.8f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Subtle fast passing highway/tunnel light sheen across top/car roof
                val centerX = w * sheenProgress
                val bandWidth = w * 0.22f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.075f),
                            Color.Transparent
                        ),
                        start = Offset(centerX - bandWidth, 0f),
                        end = Offset(centerX + bandWidth, h * 0.85f)
                    )
                )
            }
        }
    }
}

/**
 * Draws a realistic perspective-projected spinning alloy wheel inside the car's exact rim ellipse:
 * - Soft dark metallic motion-blur disc masking static spokes
 * - 6 rotating brushed-silver spokes + circular speed blur arcs
 * - Metallic center hub & upper rim specular highlight
 */
private fun DrawScope.drawSpinningAlloyWheel(
    wheel: WheelSpec,
    offsetX: Float,
    offsetY: Float,
    drawW: Float,
    drawH: Float,
    angleDeg: Float
) {
    val cx = offsetX + wheel.cx * drawW
    val cy = offsetY + wheel.cy * drawH
    val rx = wheel.rx * drawW
    val ry = wheel.ry * drawH

    // 1. Subtle motion-blurred dark metallic rim disc (blends over static spokes, keeps rubber tire intact)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF1F2937).copy(alpha = 0.78f),
                Color(0xFF111827).copy(alpha = 0.72f),
                Color(0xFF0F172A).copy(alpha = 0.55f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = max(rx, ry) * 1.05f
        ),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )

    // 2. Outer brushed-alloy rim ring
    drawOval(
        color = Color(0xFFE2E8F0).copy(alpha = 0.42f),
        topLeft = Offset(cx - rx * 0.92f, cy - ry * 0.92f),
        size = Size(rx * 1.84f, ry * 1.84f),
        style = Stroke(width = max(1.6f, rx * 0.09f))
    )

    // 3. Motion-blur speed arcs (gives true high-RPM spinning rim feel)
    val arcTopLeft = Offset(cx - rx * 0.68f, cy - ry * 0.68f)
    val arcSize = Size(rx * 1.36f, ry * 1.36f)
    for (k in 0 until 3) {
        val startAngle = angleDeg + k * 120f
        drawArc(
            color = Color(0xFFF1F5F9).copy(alpha = 0.36f),
            startAngle = startAngle,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = max(2.0f, rx * 0.14f), cap = StrokeCap.Round)
        )
    }

    // 4. 6 rotating metallic alloy spokes projected onto the wheel's exact perspective ellipse
    val spokeCount = 6
    val radOffset = Math.toRadians(angleDeg.toDouble())
    for (i in 0 until spokeCount) {
        val theta = radOffset + (i * 2.0 * PI / spokeCount)
        val cosT = cos(theta).toFloat()
        val sinT = sin(theta).toFloat()

        // Main bright spoke
        val start = Offset(cx + cosT * rx * 0.18f, cy + sinT * ry * 0.18f)
        val end = Offset(cx + cosT * rx * 0.88f, cy + sinT * ry * 0.88f)
        drawLine(
            color = Color(0xFFE2E8F0).copy(alpha = 0.68f),
            start = start,
            end = end,
            strokeWidth = max(1.8f, rx * 0.11f),
            cap = StrokeCap.Round
        )

        // Trailing motion-blur ghost spoke
        val trailTheta = theta + 0.24
        val trailEnd = Offset(
            cx + cos(trailTheta).toFloat() * rx * 0.85f,
            cy + sin(trailTheta).toFloat() * ry * 0.85f
        )
        drawLine(
            color = Color(0xFFCBD5E1).copy(alpha = 0.28f),
            start = Offset(cx, cy),
            end = trailEnd,
            strokeWidth = max(1.5f, rx * 0.09f),
            cap = StrokeCap.Round
        )
    }

    // 5. Center alloy hub cap
    drawOval(
        color = Color(0xFF94A3B8).copy(alpha = 0.85f),
        topLeft = Offset(cx - rx * 0.18f, cy - ry * 0.18f),
        size = Size(rx * 0.36f, ry * 0.36f)
    )
    drawOval(
        color = Color(0xFF1E293B).copy(alpha = 0.9f),
        topLeft = Offset(cx - rx * 0.09f, cy - ry * 0.09f),
        size = Size(rx * 0.18f, ry * 0.18f)
    )
}
