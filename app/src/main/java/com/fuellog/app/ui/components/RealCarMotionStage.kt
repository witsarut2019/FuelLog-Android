package com.fuellog.app.ui.components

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

/**
 * Photorealistic real-car hero backdrop with smooth cinematic camera motion:
 * - Gentle Ken Burns zoom & horizontal glide (parallax)
 * - Subtle passing studio rim-light sweep
 * - Smooth crossfade when switching vehicles/models
 */
@Composable
fun RealCarMotionStage(
    @DrawableRes imageRes: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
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
            targetState = imageRes,
            animationSpec = tween(durationMillis = 420),
            label = "carPhotoCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { targetRes ->
            Image(
                painter = painterResource(id = targetRes),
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

        // Subtle studio floor accent glow + drifting rim-light sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft bottom studio reflection tinted gently with the vehicle's accent color
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.65f to Color.Transparent,
                    1.0f to accentColor.copy(alpha = 0.14f)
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
