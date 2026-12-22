package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrandDeepBlue
import com.example.ui.theme.BrandDeepNightNavy
import com.example.ui.theme.BrandHeartCrimson
import com.example.ui.theme.BrandWarmGold
import com.example.ui.theme.BrandWaterBlue
import com.example.ui.theme.ReadexProFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SplashStar(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val phase: Float
)

private val CalmCinematicEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

/**
 * Calm, luxury cinematic brand splash screen for «اغسل قلبك».
 * Reuses the exact anatomical heart asset from the main screen (`img_heart_pure`)
 * so the transition into the live tasbih world feels seamless and unified.
 */
@Composable
fun BrandSplashScreen(
    isAppReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(7070)
        List(28) {
            SplashStar(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat() * 0.88f,
                radiusDp = 0.65f + rng.nextFloat() * 1.15f,
                baseAlpha = 0.12f + rng.nextFloat() * 0.28f,
                phase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    // Match the instant OS splash heart layer seamlessly so handoff has zero dimming dip.
    val backdropAlpha = remember { Animatable(1f) }
    val heartAlpha = remember { Animatable(0.94f) }
    val heartScale = remember { Animatable(0.97f) }
    val innerGlow = remember { Animatable(0.85f) }
    val rippleOne = remember { Animatable(0f) }
    val rippleTwo = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(12f) }
    val overlayExitAlpha = remember { Animatable(1f) }
    val overlayExitScale = remember { Animatable(1f) }

    val entranceComplete = remember { androidx.compose.runtime.mutableStateOf(false) }

    // Phase 1: Immediate frame-1 presence + calm reveal + steady reading hold (~3.24s before fade exit).
    // Timeline: heart emerges right away at t=0, title starts at 380ms and is fully readable at 940ms,
    // held steady for ~2.30s so users comfortably read «اغْسِلْ قَلْبَكَ».
    LaunchedEffect(Unit) {
        launch {
            heartAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = CalmCinematicEasing)
            )
        }
        launch {
            heartScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 760, easing = CalmCinematicEasing)
            )
        }
        launch {
            innerGlow.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = CalmCinematicEasing)
            )
        }
        delay(80L)
        launch {
            rippleOne.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1320, easing = CalmCinematicEasing)
            )
        }
        delay(200L)
        launch {
            rippleTwo.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1220, easing = CalmCinematicEasing)
            )
        }
        delay(100L)
        launch {
            titleAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = CalmCinematicEasing)
            )
        }
        launch {
            titleOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 560, easing = CalmCinematicEasing)
            )
        }
        delay(2860L)
        entranceComplete.value = true
    }

    // Phase 2: Smooth exit (~480ms -> ~3.72s total) once reading hold ends AND app state is ready.
    LaunchedEffect(entranceComplete.value, isAppReady) {
        if (entranceComplete.value && isAppReady) {
            launch {
                overlayExitScale.animateTo(
                    targetValue = 1.035f,
                    animationSpec = tween(durationMillis = 480, easing = CalmCinematicEasing)
                )
            }
            overlayExitAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 480, easing = CalmCinematicEasing)
            )
            onFinished()
        }
    }

    val splashCd = stringResource(R.string.cd_splash_screen)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayExitAlpha.value
                scaleX = overlayExitScale.value
                scaleY = overlayExitScale.value
            }
            .background(BrandDeepNightNavy)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .testTag("brand_splash_screen")
            .semantics { contentDescription = splashCd }
    ) {
        // Atmospheric deep navy gradient + ultra-soft horizon blue depth + faint stars.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
        ) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to BrandDeepNightNavy,
                        0.52f to Color(0xFF0E1D38),
                        0.82f to BrandDeepBlue.copy(alpha = 0.65f),
                        1.0f to BrandDeepNightNavy
                    )
                )
            )

            // Soft off-center upper atmospheric glow matching main screen nocturnal ambiance.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandDeepBlue.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.44f),
                    radius = maxOf(w, h) * 0.56f
                ),
                radius = maxOf(w, h) * 0.56f,
                center = Offset(w * 0.5f, h * 0.44f)
            )

            // Very faint, calm stars.
            stars.forEach { star ->
                val twinkle = 0.78f + 0.22f * sin(star.phase + rippleOne.value * 2.2f)
                val alpha = (star.baseAlpha * twinkle).coerceIn(0f, 0.48f)
                drawCircle(
                    color = BrandWarmGold.copy(alpha = alpha),
                    radius = star.radiusDp * density,
                    center = Offset(star.xFraction * w, star.yFraction * h)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val isCompact = maxHeight < 680.dp
            val heartSize = if (isCompact) {
                minOf(maxWidth * 0.54f, maxHeight * 0.36f).coerceIn(156.dp, 224.dp)
            } else {
                minOf(maxWidth * 0.62f, maxHeight * 0.36f).coerceIn(200.dp, 286.dp)
            }
            val rippleStageSize = heartSize * 1.48f

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(rippleStageSize),
                    contentAlignment = Alignment.Center
                ) {
                    // Soft crimson inner glow & translucent water-blue concentric ripples.
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = minOf(size.width, size.height) / 2f

                        // Calm crimson aura blossoming behind the anatomical heart.
                        val glowStrength = innerGlow.value
                        if (glowStrength > 0.005f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        BrandHeartCrimson.copy(alpha = 0.42f * glowStrength),
                                        BrandHeartCrimson.copy(alpha = 0.16f * glowStrength),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = maxR * (0.68f + 0.10f * glowStrength)
                                ),
                                radius = maxR * (0.68f + 0.10f * glowStrength),
                                center = center
                            )
                        }

                        // Primary expanding translucent water ripple.
                        val r1 = rippleOne.value
                        if (r1 > 0.01f) {
                            val radius1 = maxR * (0.44f + 0.50f * r1)
                            val alpha1 = (sin(r1 * PI.toFloat()).coerceAtLeast(0f)) * 0.50f
                            drawCircle(
                                color = BrandWaterBlue.copy(alpha = alpha1),
                                radius = radius1,
                                center = center,
                                style = Stroke(width = (1.6f + (1f - r1) * 1.4f) * density)
                            )
                            // Delicate soft outer water sheen halo.
                            drawCircle(
                                color = BrandWaterBlue.copy(alpha = alpha1 * 0.25f),
                                radius = radius1 + 5f * density,
                                center = center,
                                style = Stroke(width = 4.5f * density)
                            )
                        }

                        // Secondary delicate ripple echoing gently behind the first.
                        val r2 = rippleTwo.value
                        if (r2 > 0.01f) {
                            val radius2 = maxR * (0.42f + 0.38f * r2)
                            val alpha2 = ((1f - r2 * 0.45f) * r2 * 0.48f).coerceIn(0f, 0.42f)
                            drawCircle(
                                color = BrandWaterBlue.copy(alpha = alpha2),
                                radius = radius2,
                                center = center,
                                style = Stroke(width = 1.4f * density)
                            )

                            // Subtle warm gold glint dot travelling quietly along the upper ripple edge.
                            val glintAngle = (-PI / 4.0) + (r2 * 0.22)
                            val glintPos = Offset(
                                x = center.x + (cos(glintAngle) * radius2).toFloat(),
                                y = center.y + (sin(glintAngle) * radius2).toFloat()
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        BrandWarmGold.copy(alpha = alpha2 * 1.35f),
                                        Color.Transparent
                                    ),
                                    center = glintPos,
                                    radius = 12f * density
                                ),
                                radius = 12f * density,
                                center = glintPos
                            )
                        }
                    }

                    // Exact anatomical heart asset matching MainTasbihScreen seamlessly.
                    Image(
                        painter = painterResource(id = R.drawable.img_heart_pure),
                        contentDescription = stringResource(R.string.cd_splash_heart),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(heartSize)
                            .graphicsLayer {
                                alpha = heartAlpha.value
                                scaleX = heartScale.value
                                scaleY = heartScale.value
                            }
                            .testTag("brand_splash_heart")
                    )

                    // Subtle crimson inner warmth overlay gently lifting the heart's silhouette.
                    Canvas(
                        modifier = Modifier
                            .size(heartSize * 0.72f)
                            .graphicsLayer {
                                alpha = innerGlow.value * 0.20f
                                scaleX = heartScale.value
                                scaleY = heartScale.value
                            }
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BrandHeartCrimson.copy(alpha = 0.65f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.48f, size.height * 0.56f),
                                radius = size.minDimension * 0.48f
                            ),
                            radius = size.minDimension * 0.48f,
                            center = Offset(size.width * 0.48f, size.height * 0.56f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 14.dp))

                // Vocalized Arabic brand title appearing calmly after the heart.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = titleOffsetY.value * density
                    }
                ) {
                    Text(
                        text = stringResource(R.string.title_wash_your_heart),
                        style = TextStyle(
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 36.sp else 42.sp,
                            color = BrandWarmGold,
                            shadow = Shadow(
                                color = BrandWarmGold.copy(alpha = 0.42f),
                                offset = Offset(0f, 2f),
                                blurRadius = 20f
                            )
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("brand_splash_title")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Delicate golden hairline accent with a water-blue center bead.
                    Canvas(modifier = Modifier.size(width = 112.dp, height = 8.dp)) {
                        val y = size.height / 2f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    BrandWarmGold.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.1f * density
                        )
                        drawCircle(
                            color = BrandWaterBlue.copy(alpha = 0.85f),
                            radius = 2.4f * density,
                            center = Offset(size.width / 2f, y)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.subtitle_electronic_tasbih),
                        style = TextStyle(
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            color = BrandWarmGold.copy(alpha = 0.68f),
                            letterSpacing = 0.4.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("brand_splash_subtitle")
                    )
                }
            }
        }
    }
}
