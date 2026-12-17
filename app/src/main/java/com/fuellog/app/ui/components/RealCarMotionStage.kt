package com.fuellog.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.fuellog.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private enum class CarPhotoBaseMode {
    RED,
    BLUE,
    NEUTRAL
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

    // Scale to 800x450 for fast ~15ms repainting while staying razor-sharp on Hero cards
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
                    // Keep dark charcoal studio wall untouched; target brighter car panels
                    if (lum < 0.24f) continue
                    // Preserve red tail lights / orange turn indicators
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
                // Chromatic metallic paint (Soul Red, Deep Blue, Ice Blue, Emerald, Champagne)
                val paintL = baseL.toDouble().pow(1.15).toFloat() * (0.45f + 0.65f * tLum)
                outR = paintL * (nr * 0.92f + 0.08f) + highlight * 0.42f
                outG = paintL * (ng * 0.92f + 0.08f) + highlight * 0.42f
                outB = paintL * (nb * 0.92f + 0.08f) + highlight * 0.42f
            } else {
                // Achromatic metallic paint (Pearl White, Sonic Silver, Graphite, Obsidian)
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
 * Photorealistic real-car hero backdrop with live paint-color recoloring & smooth cinematic motion:
 * - Real-time car body paint recoloring matching the user's selected vehicle color
 * - Gentle Ken Burns zoom & horizontal glide (parallax)
 * - Subtle passing studio rim-light sweep
 * - Smooth crossfade when switching vehicles, models, or paint colors
 */
@Composable
fun RealCarMotionStage(
    @DrawableRes imageRes: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetArgb = accentColor.toArgb()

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

    val transition = rememberInfiniteTransition(label = "realCarMotion")

    // Slow Ken Burns cinematic zoom (1.04x -> 1.12x)
    val scale by transition.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kenBurnsScale"
    )

    // Smooth horizontal camera pan
    val panX by transition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cameraPanX"
    )

    // Subtle vertical camera drift
    val panY by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cameraPanY"
    )

    // Soft studio light sweep gliding across the frame
    val sheenProgress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "studioSheen"
    )

    Box(
        modifier = modifier.background(Color(0xFF0A1118))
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
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panX
                            translationY = panY
                        }
                )
            } else {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panX
                            translationY = panY
                        }
                )
            }
        }

        // Subtle studio floor accent glow + drifting rim-light sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft bottom studio reflection tinted gently with the vehicle's paint color
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.68f to Color.Transparent,
                    1.0f to accentColor.copy(alpha = 0.16f)
                )
            )

            // Drifting soft diagonal studio spotlight sheen
            val centerX = w * sheenProgress
            val bandWidth = w * 0.28f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    start = Offset(centerX - bandWidth, 0f),
                    end = Offset(centerX + bandWidth, h)
                )
            )
        }
    }
}
