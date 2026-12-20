package com.fuellog.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimalist animated launch splash screen featuring the FuelLog geometric droplet + sweeping gauge needle.
 * Runs cleanly (~1.55s) on cold launch while local Room/DataStore data initializes in the background.
 */
@Composable
fun SplashOverlay(
    isTh: Boolean,
    onFinished: () -> Unit
) {
    val dropletDraw = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.84f) }
    val arcProgress = remember { Animatable(0f) }
    val needleAngle = remember { Animatable(-138f) }
    val needleAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textTranslateY = remember { Animatable(24f) }
    val loadingBarProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: Draw geometric fuel droplet outline + subtle scale pop
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            dropletDraw.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
        launch {
            loadingBarProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1220, easing = FastOutSlowInEasing)
            )
        }

        // Phase 2: Inner gauge arc & spring-loaded needle sweep to 1:30 (-45 deg)
        delay(260)
        launch {
            arcProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            needleAlpha.animateTo(1f, tween(durationMillis = 200))
        }
        launch {
            needleAngle.animateTo(
                targetValue = -45f,
                animationSpec = spring(
                    dampingRatio = 0.58f,
                    stiffness = 190f
                )
            )
        }

        // Phase 3: Wordmark & tagline glide in
        delay(180)
        launch {
            textAlpha.animateTo(1f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
        }
        launch {
            textTranslateY.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }

        // Hold briefly so the completed mark breathes cleanly, then dissolve into Dashboard
        delay(860)
        launch {
            overlayScale.animateTo(1.05f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF162032),
                        Color(0xFF0F172A),
                        Color(0xFF070B14)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated Minimalist Logo Canvas
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .graphicsLayer {
                        scaleX = emblemScale.value
                        scaleY = emblemScale.value
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.58f
                    val r = w * 0.27f

                    // Subtle ambient radial emerald-cyan glow behind emblem
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF10B981).copy(alpha = 0.20f * dropletDraw.value),
                                Color(0xFF06B6D4).copy(alpha = 0.08f * dropletDraw.value),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(cx, cy)
                    )

                    // Build geometric fuel droplet path
                    val apexY = h * 0.14f
                    val dropletPath = Path().apply {
                        moveTo(cx + r * 0.55f, cy - r * 0.85f)
                        lineTo(cx, apexY)
                        cubicTo(
                            cx - r * 0.42f, cy - r * 0.92f,
                            cx - r, cy - r * 0.36f,
                            cx - r, cy
                        )
                        // Circular lower bowl from left (180°) around bottom to ~-32°
                        arcTo(
                            rect = androidx.compose.ui.geometry.Rect(
                                left = cx - r,
                                top = cy - r,
                                right = cx + r,
                                bottom = cy + r
                            ),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = -212f,
                            forceMoveTo = false
                        )
                    }

                    val measured = PathMeasure().apply { setPath(dropletPath, false) }
                    val drawnSegment = Path()
                    measured.getSegment(0f, measured.length * dropletDraw.value, drawnSegment, true)

                    drawPath(
                        path = drawnSegment,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFF8FAFC),
                                Color(0xFF10B981),
                                Color(0xFF06B6D4)
                            ),
                            start = Offset(cx, apexY),
                            end = Offset(cx + r, cy + r)
                        ),
                        style = Stroke(
                            width = w * 0.062f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Inner odometer/fuel-gauge arc
                    if (arcProgress.value > 0.01f) {
                        val innerR = r * 0.56f
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF10B981), Color(0xFFE2F8F3)),
                                start = Offset(cx - innerR, cy),
                                end = Offset(cx + innerR, cy - innerR)
                            ),
                            startAngle = 175f,
                            sweepAngle = 128f * arcProgress.value,
                            useCenter = false,
                            topLeft = Offset(cx - innerR, cy - innerR),
                            size = Size(innerR * 2f, innerR * 2f),
                            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
                        )
                    }

                    // Sweeping crisp white speedometer/fuel needle
                    if (needleAlpha.value > 0.01f) {
                        rotate(degrees = needleAngle.value, pivot = Offset(cx, cy)) {
                            val needleLen = r * 1.38f
                            val hubR = w * 0.048f
                            val needlePath = Path().apply {
                                moveTo(cx + needleLen, cy)
                                lineTo(cx, cy + hubR)
                                arcTo(
                                    rect = androidx.compose.ui.geometry.Rect(
                                        left = cx - hubR,
                                        top = cy - hubR,
                                        right = cx + hubR,
                                        bottom = cy + hubR
                                    ),
                                    startAngleDegrees = 90f,
                                    sweepAngleDegrees = 180f,
                                    forceMoveTo = false
                                )
                                close()
                            }
                            drawPath(
                                path = needlePath,
                                color = Color.White.copy(alpha = needleAlpha.value)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Wordmark & tagline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textTranslateY.value
                }
            ) {
                Text(
                    text = "FuelLog",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isTh) "บันทึกค่าน้ำมัน & รถ EV อัจฉริยะ" else "Smart Fuel & EV Tracker",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp
                )
            }

            Spacer(Modifier.height(34.dp))

            // Minimalist sleek loading progress pill
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .width(124.dp * loadingBarProgress.value)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF10B981), Color(0xFF06B6D4))
                            )
                        )
                )
            }
        }
    }
}
