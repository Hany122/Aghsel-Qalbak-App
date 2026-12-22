package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NebulaBlue
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SoftMoonGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure, deterministic atmospheric lighting snapshot synced strictly to [progress] (0f..1f).
 *
 * Cinematic 4-stage progression:
 *  - 0.00 (Deep Night): Dark navy zenith, crescent moon & stars, low-luminance layered clouds.
 *  - 0.25 (Pre-Dawn): Twilight indigo & soft violet-rose horizon glow waking behind distant clouds.
 *  - 0.50 (Approaching Sunrise / Dawn): Warm apricot/coral horizon light band spreading laterally,
 *         rim-lit dawn clouds, moon & stars fading gracefully.
 *  - 0.75 (Sunrise / Morning): Soft proportional rising sun core & diffused warm mist behind heart,
 *         clear cerulean blue ascending, luminous silver-white clouds with cool underside shadows.
 *  - 1.00 (Balanced Soft Daylight): Serene sky blue zenith, textured ivory clouds with natural depth,
 *         zero blown-out white wash.
 */
data class SkyAtmosphereState(
    val effectiveProgress: Float,
    val zenithColor: Color,
    val midSkyColor: Color,
    val horizonColor: Color,
    val horizonBandColor: Color,
    val horizonGlowColor: Color,
    val horizonGlowAlpha: Float,
    val sunCoreColor: Color,
    val sunGlowColor: Color,
    val sunGlowAlpha: Float,
    val sunCenterXFraction: Float,
    val sunCenterYFraction: Float,
    val dawnMistColor: Color,
    val dawnMistAlpha: Float,
    val starAlpha: Float,
    val moonAlpha: Float,
    val veilCloudHighlight: Color,
    val veilCloudMid: Color,
    val veilCloudShadow: Color,
    val farCloudHighlight: Color,
    val farCloudMid: Color,
    val farCloudShadow: Color,
    val midCloudHighlight: Color,
    val midCloudMid: Color,
    val midCloudShadow: Color,
    val nearCloudHighlight: Color,
    val nearCloudMid: Color,
    val nearCloudShadow: Color,
    val ambientHeartLightColor: Color,
    val ambientHeartLightAlpha: Float,
    val vignetteAlpha: Float
) {
    val averageSkyLuminance: Float
        get() = (luminanceOf(zenithColor) * 0.35f +
            luminanceOf(midSkyColor) * 0.40f +
            luminanceOf(horizonColor) * 0.25f)

    val averageCloudLuminance: Float
        get() = (luminanceOf(midCloudHighlight) * 0.35f +
            luminanceOf(midCloudMid) * 0.45f +
            luminanceOf(nearCloudShadow) * 0.20f)
}

private fun luminanceOf(c: Color): Float =
    (0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue).coerceIn(0f, 1f)

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun lerpStops(t: Float, stops: List<Pair<Float, Color>>): Color {
    val clamped = t.coerceIn(0f, 1f)
    if (clamped <= stops.first().first) return stops.first().second
    if (clamped >= stops.last().first) return stops.last().second
    for (i in 0 until stops.lastIndex) {
        val (t0, c0) = stops[i]
        val (t1, c1) = stops[i + 1]
        if (clamped in t0..t1) {
            val local = ((clamped - t0) / (t1 - t0)).coerceIn(0f, 1f)
            return lerp(c0, c1, smoothstep(0f, 1f, local))
        }
    }
    return stops.last().second
}

fun computeSkyAtmosphere(
    progress: Float,
    isNightModeEnabled: Boolean = true
): SkyAtmosphereState {
    val raw = progress.coerceIn(0f, 1f)
    // Default (Night Mode ON) starts strictly in deep dark night at 0f.
    val p = if (isNightModeEnabled) raw else (0.22f + raw * 0.78f).coerceIn(0f, 1f)

    val zenith = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF02050E),
            0.25f to Color(0xFF0A1634),
            0.50f to Color(0xFF1D3E72),
            0.75f to Color(0xFF3A78BC),
            1.00f to Color(0xFF4F8ECA)
        )
    )
    val midSky = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF060E21),
            0.25f to Color(0xFF182A54),
            0.50f to Color(0xFF536390),
            0.75f to Color(0xFF79AEDD),
            1.00f to Color(0xFF8EC0E8)
        )
    )
    val horizon = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF0A1630),
            0.25f to Color(0xFF3B365E),
            0.48f to Color(0xFFD68D72),
            0.74f to Color(0xFFDCE1EA),
            1.00f to Color(0xFFE0ECF6)
        )
    )

    // Wide lateral atmospheric sunrise band sitting just behind the distant cloud ridge.
    val horizonBandColor = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF0E1D3D),
            0.22f to Color(0xFF75476B),
            0.44f to Color(0xFFE99A6B),
            0.66f to Color(0xFFF3C594),
            1.00f to Color(0xFFECF2F8)
        )
    )
    val horizonGlowColor = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF182C58),
            0.22f to Color(0xFFA85C6E),
            0.48f to Color(0xFFF5A96A),
            0.74f to Color(0xFFFAE2B8),
            1.00f to Color(0xFFFFF3DA)
        )
    )
    val horizonGlowAlpha = when {
        p < 0.12f -> 0.05f + p * 0.68f
        p < 0.48f -> 0.13f + smoothstep(0.12f, 0.48f, p) * 0.60f
        else -> 0.73f - smoothstep(0.48f, 1.00f, p) * 0.34f
    }.coerceIn(0f, 0.74f)

    // Subtle proportional rising sun emerging gently from horizon behind far clouds.
    val sunCoreColor = lerp(Color(0xFFFFE1B3), Color(0xFFFFFAF0), smoothstep(0.48f, 0.92f, p))
    val sunGlowColor = lerp(Color(0xFFF2A56A), Color(0xFFFFF1CE), smoothstep(0.42f, 0.94f, p))
    val sunGlowAlpha = smoothstep(0.32f, 0.78f, p) * (0.48f - smoothstep(0.78f, 1.0f, p) * 0.10f)
    val sunCenterX = 0.68f + smoothstep(0.30f, 1.00f, p) * 0.05f
    val sunCenterY = 0.80f - smoothstep(0.30f, 1.00f, p) * 0.42f

    // Delicate atmospheric sunrise mist tying the horizon softly behind the heart.
    val dawnMistColor = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF1A2A52),
            0.35f to Color(0xFFD98E76),
            0.68f to Color(0xFFF5CFA8),
            1.00f to Color(0xFFEAF3FB)
        )
    )
    val dawnMistAlpha = when {
        p < 0.20f -> 0.0f
        p < 0.56f -> smoothstep(0.20f, 0.56f, p) * 0.20f
        else -> 0.20f - smoothstep(0.56f, 1.00f, p) * 0.10f
    }.coerceIn(0f, 0.22f)

    val starAlpha = (1f - smoothstep(0.10f, 0.52f, p)).coerceIn(0f, 1f)
    val moonAlpha = (1f - smoothstep(0.16f, 0.54f, p)).coerceIn(0f, 1f)

    // Layer 0: Distant misty cloud veil (cool hazy atmosphere fading delicately into sky).
    val veilCloudHighlight = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF152344),
            0.25f to Color(0xFF4F4B73),
            0.50f to Color(0xFFE4AA8F),
            0.75f to Color(0xFFE6EEF6),
            1.00f to Color(0xFFF1F6FB)
        )
    )
    val veilCloudMid = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF0D1730),
            0.25f to Color(0xFF333658),
            0.50f to Color(0xFF8B7B93),
            0.75f to Color(0xFFBDD1E6),
            1.00f to Color(0xFFD3E4F3)
        )
    )
    val veilCloudShadow = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF070E20),
            0.25f to Color(0xFF1E2644),
            0.50f to Color(0xFF535275),
            0.75f to Color(0xFF9EB9D4),
            1.00f to Color(0xFFB5CDE3)
        )
    )

    // Layer 1: Far cumulus ridge catching early rose/peach sunrise light.
    val farCloudHighlight = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF1B2B4E),
            0.25f to Color(0xFF5B4D76),
            0.50f to Color(0xFFECAF90),
            0.75f to Color(0xFFF2F5F9),
            1.00f to Color(0xFFF6FAFD)
        )
    )
    val farCloudMid = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF101C36),
            0.25f to Color(0xFF2D365A),
            0.50f to Color(0xFF7D7490),
            0.75f to Color(0xFFC2D6EB),
            1.00f to Color(0xFFD7E6F4)
        )
    )
    val farCloudShadow = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF070E20),
            0.25f to Color(0xFF19223E),
            0.50f to Color(0xFF42476A),
            0.75f to Color(0xFF92AECB),
            1.00f to Color(0xFFABC4DC)
        )
    )

    // Layer 2: Mid sculpted cumulus banks with vivid rim light and dimensional shadow bellies.
    val midCloudHighlight = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF22345B),
            0.25f to Color(0xFF635A84),
            0.50f to Color(0xFFF5C199),
            0.75f to Color(0xFFF7F9FC),
            1.00f to Color(0xFFFCFDFF)
        )
    )
    val midCloudMid = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF13203D),
            0.25f to Color(0xFF333D65),
            0.50f to Color(0xFF867A93),
            0.75f to Color(0xFFCADCED),
            1.00f to Color(0xFFDFECF7)
        )
    )
    val midCloudShadow = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF081024),
            0.25f to Color(0xFF1B2544),
            0.50f to Color(0xFF3E4466),
            0.75f to Color(0xFF88A4C2),
            1.00f to Color(0xFFA2BAD3)
        )
    )

    // Layer 3: Near foreground cloud bed anchoring the counter with rich depth shadows.
    val nearCloudHighlight = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF1E2F53),
            0.25f to Color(0xFF4D527A),
            0.50f to Color(0xFFEAB28C),
            0.75f to Color(0xFFF1F5FA),
            1.00f to Color(0xFFF8FBFF)
        )
    )
    val nearCloudMid = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF0D1831),
            0.25f to Color(0xFF263153),
            0.50f to Color(0xFF635E7B),
            0.75f to Color(0xFFB3CAE1),
            1.00f to Color(0xFFCEE0F0)
        )
    )
    val nearCloudShadow = lerpStops(
        p,
        listOf(
            0.00f to Color(0xFF050A18),
            0.25f to Color(0xFF131D36),
            0.50f to Color(0xFF2C3350),
            0.75f to Color(0xFF7590AE),
            1.00f to Color(0xFF93ADC7)
        )
    )

    val ambientHeartColor = lerpStops(
        p,
        listOf(
            0.00f to NebulaViolet,
            0.46f to Color(0xFFEBA278),
            1.00f to Color(0xFFFFF2D8)
        )
    )
    val ambientHeartAlpha = 0.08f + smoothstep(0.12f, 1.00f, p) * 0.14f
    val vignetteAlpha = (0.34f - smoothstep(0.25f, 1.00f, p) * 0.24f).coerceIn(0.08f, 0.34f)

    return SkyAtmosphereState(
        effectiveProgress = p,
        zenithColor = zenith,
        midSkyColor = midSky,
        horizonColor = horizon,
        horizonBandColor = horizonBandColor,
        horizonGlowColor = horizonGlowColor,
        horizonGlowAlpha = horizonGlowAlpha,
        sunCoreColor = sunCoreColor,
        sunGlowColor = sunGlowColor,
        sunGlowAlpha = sunGlowAlpha,
        sunCenterXFraction = sunCenterX,
        sunCenterYFraction = sunCenterY,
        dawnMistColor = dawnMistColor,
        dawnMistAlpha = dawnMistAlpha,
        starAlpha = starAlpha,
        moonAlpha = moonAlpha,
        veilCloudHighlight = veilCloudHighlight,
        veilCloudMid = veilCloudMid,
        veilCloudShadow = veilCloudShadow,
        farCloudHighlight = farCloudHighlight,
        farCloudMid = farCloudMid,
        farCloudShadow = farCloudShadow,
        midCloudHighlight = midCloudHighlight,
        midCloudMid = midCloudMid,
        midCloudShadow = midCloudShadow,
        nearCloudHighlight = nearCloudHighlight,
        nearCloudMid = nearCloudMid,
        nearCloudShadow = nearCloudShadow,
        ambientHeartLightColor = ambientHeartColor,
        ambientHeartLightAlpha = ambientHeartAlpha,
        vignetteAlpha = vignetteAlpha
    )
}

private data class TwinkleStar(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phase: Float,
    val isGold: Boolean
)

/**
 * Multi-lobe billowing cloud cluster specification (asymmetric silhouettes avoid uniform ovals).
 */
private data class CloudClusterSpec(
    val xFrac: Float,
    val yOffsetFrac: Float,
    val mainRxFrac: Float,
    val mainRyFrac: Float,
    val leftLobeOffsetFrac: Float,
    val leftLobeScale: Float,
    val rightLobeOffsetFrac: Float,
    val rightLobeScale: Float,
    val topCrestShiftFrac: Float,
    val topCrestScale: Float
)

private val VEIL_CLOUD_CLUSTERS = listOf(
    CloudClusterSpec(0.05f, 0.015f, 0.25f, 0.068f, -0.58f, 0.72f, 0.62f, 0.65f, 0.14f, 0.78f),
    CloudClusterSpec(0.38f, -0.012f, 0.22f, 0.075f, -0.52f, 0.68f, 0.56f, 0.76f, -0.10f, 0.82f),
    CloudClusterSpec(0.72f, 0.010f, 0.26f, 0.064f, -0.60f, 0.70f, 0.58f, 0.62f, 0.08f, 0.74f)
)

private val FAR_CLOUD_CLUSTERS = listOf(
    CloudClusterSpec(0.00f, 0.022f, 0.21f, 0.082f, -0.56f, 0.76f, 0.60f, 0.70f, -0.12f, 0.85f),
    CloudClusterSpec(0.28f, -0.018f, 0.23f, 0.095f, -0.48f, 0.72f, 0.54f, 0.82f, 0.16f, 0.88f),
    CloudClusterSpec(0.58f, 0.016f, 0.20f, 0.078f, -0.55f, 0.74f, 0.52f, 0.66f, -0.06f, 0.79f),
    CloudClusterSpec(0.84f, -0.010f, 0.22f, 0.088f, -0.50f, 0.70f, 0.62f, 0.74f, 0.10f, 0.84f)
)

private val MID_CLOUD_CLUSTERS = listOf(
    CloudClusterSpec(0.08f, -0.015f, 0.22f, 0.102f, -0.54f, 0.78f, 0.56f, 0.74f, 0.18f, 0.88f),
    CloudClusterSpec(0.36f, 0.020f, 0.25f, 0.112f, -0.58f, 0.75f, 0.52f, 0.84f, -0.14f, 0.90f),
    CloudClusterSpec(0.66f, -0.008f, 0.21f, 0.098f, -0.50f, 0.72f, 0.58f, 0.78f, 0.12f, 0.82f),
    CloudClusterSpec(0.90f, 0.018f, 0.24f, 0.108f, -0.52f, 0.80f, 0.55f, 0.72f, -0.10f, 0.86f)
)

private val NEAR_CLOUD_CLUSTERS = listOf(
    CloudClusterSpec(0.04f, 0.014f, 0.26f, 0.124f, -0.55f, 0.82f, 0.58f, 0.76f, -0.08f, 0.86f),
    CloudClusterSpec(0.33f, -0.018f, 0.24f, 0.116f, -0.50f, 0.78f, 0.54f, 0.80f, 0.14f, 0.92f),
    CloudClusterSpec(0.64f, 0.018f, 0.27f, 0.128f, -0.56f, 0.76f, 0.60f, 0.82f, -0.12f, 0.88f),
    CloudClusterSpec(0.89f, -0.010f, 0.25f, 0.120f, -0.52f, 0.80f, 0.52f, 0.74f, 0.10f, 0.84f)
)

@Composable
fun StarrySkyBackground(
    progress: Float,
    isNightModeEnabled: Boolean = true,
    cloudDriftOverride: Float? = null,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(786)
        List(42) {
            TwinkleStar(
                xFraction = rng.nextFloat().coerceIn(0.04f, 0.96f),
                yFraction = rng.nextFloat().coerceIn(0.04f, 0.66f),
                radiusDp = 0.85f + rng.nextFloat() * 1.45f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                isGold = rng.nextFloat() > 0.45f
            )
        }
    }

    // Smooth continuous transition synchronized strictly to uiState.progress (never restarts on rapid taps).
    val smoothedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "sky_progress_smooth"
    )
    val sky = remember(smoothedProgress, isNightModeEnabled) {
        computeSkyAtmosphere(smoothedProgress, isNightModeEnabled)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sky_world_motion")
    val twinkleTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle_phase"
    )
    val ambientBreath by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_breath"
    )
    // Gentle breeze parallax across 4 distinct depth speeds (calm & seamless).
    val driftVeilRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 152_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift_veil"
    )
    val driftFarRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 112_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift_far"
    )
    val driftMidRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 74_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift_mid"
    )
    val driftNearRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift_near"
    )

    val driftVeil = cloudDriftOverride?.let { (it * 0.30f) % 1f } ?: driftVeilRaw
    val driftFar = cloudDriftOverride?.let { (it * 0.50f) % 1f } ?: driftFarRaw
    val driftMid = cloudDriftOverride?.let { (it * 0.74f) % 1f } ?: driftMidRaw
    val driftNear = cloudDriftOverride?.let { (it * 1.00f) % 1f } ?: driftNearRaw
    val skyDesc = stringResource(id = R.string.cd_dynamic_sky)

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = skyDesc }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Primary continuous vertical sky gradient (Deep Night -> Dawn -> Sunrise -> Daylight).
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to sky.zenithColor,
                        0.44f to sky.midSkyColor,
                        0.76f to sky.horizonColor,
                        1.00f to lerp(sky.horizonColor, sky.nearCloudShadow, 0.38f)
                    )
                )
            )

            // 2. Subtle nocturnal nebula veil strictly fading out as dawn approaches.
            if (sky.starAlpha > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NebulaViolet.copy(alpha = 0.22f * sky.starAlpha * ambientBreath),
                            NebulaBlue.copy(alpha = 0.14f * sky.starAlpha),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.42f),
                        radius = w * 0.85f
                    ),
                    center = Offset(w * 0.50f, h * 0.42f),
                    radius = w * 0.85f
                )
            }

            // 3. Cinematic wide horizontal sunrise band spreading softly across the horizon behind clouds.
            if (sky.horizonGlowAlpha > 0.01f) {
                val bandCenterY = h * 0.775f
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            sky.horizonBandColor.copy(alpha = sky.horizonGlowAlpha * 0.52f),
                            sky.horizonGlowColor.copy(alpha = sky.horizonGlowAlpha * 0.68f),
                            Color.Transparent
                        ),
                        startY = bandCenterY - h * 0.26f,
                        endY = bandCenterY + h * 0.18f
                    ),
                    topLeft = Offset(-w * 0.28f, bandCenterY - h * 0.26f),
                    size = Size(w * 1.56f, h * 0.44f)
                )

                // Focused warm glow radiating naturally from where the sun breaks the horizon.
                val glowOrigin = Offset(w * sky.sunCenterXFraction, h * 0.79f)
                val glowRadius = maxOf(w, h) * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            sky.horizonGlowColor.copy(alpha = sky.horizonGlowAlpha * 0.82f),
                            sky.horizonBandColor.copy(alpha = sky.horizonGlowAlpha * 0.36f),
                            Color.Transparent
                        ),
                        center = glowOrigin,
                        radius = glowRadius
                    ),
                    center = glowOrigin,
                    radius = glowRadius
                )
            }

            // 4. Delicate rising sun disc & atmospheric scattering halo (soft & proportional, never harsh).
            if (sky.sunGlowAlpha > 0.01f) {
                val sunCenter = Offset(w * sky.sunCenterXFraction, h * sky.sunCenterYFraction)
                val outerRadius = w * 0.64f * ambientBreath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            sky.sunCoreColor.copy(alpha = sky.sunGlowAlpha * 0.78f),
                            sky.sunGlowColor.copy(alpha = sky.sunGlowAlpha * 0.50f),
                            sky.sunGlowColor.copy(alpha = sky.sunGlowAlpha * 0.16f),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = outerRadius
                    ),
                    center = sunCenter,
                    radius = outerRadius
                )

                // Soft feathered proportional solar core (tiny calm glow, never dominates screen).
                val discRadius = (w * 0.072f).coerceIn(18.dp.toPx(), 34.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFDF7).copy(alpha = sky.sunGlowAlpha * 0.90f),
                            sky.sunCoreColor.copy(alpha = sky.sunGlowAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = discRadius * 1.9f
                    ),
                    center = sunCenter,
                    radius = discRadius * 1.9f
                )
            }

            // 5. Layered soft atmospheric light-mist strata floating subtly behind the heart during dawn/sunrise.
            if (sky.dawnMistAlpha > 0.01f) {
                val mistY = h * 0.62f
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            sky.dawnMistColor.copy(alpha = sky.dawnMistAlpha * 0.78f),
                            Color.Transparent
                        ),
                        startY = mistY - h * 0.14f,
                        endY = mistY + h * 0.14f
                    ),
                    topLeft = Offset(-w * 0.2f, mistY - h * 0.14f),
                    size = Size(w * 1.4f, h * 0.28f)
                )
            }

            // 6. Gentle twinkling starfield fading seamlessly as morning rises.
            if (sky.starAlpha > 0.01f) {
                stars.forEach { star ->
                    val twinkle = 0.36f + 0.64f * ((sin(twinkleTime + star.phase) + 1f) * 0.5f)
                    val alpha = twinkle * sky.starAlpha
                    val center = Offset(w * star.xFraction, h * star.yFraction)
                    val rPx = star.radiusDp.dp.toPx()
                    val tint = if (star.isGold) SoftMoonGold else Color.White
                    drawCircle(
                        color = tint.copy(alpha = alpha * 0.24f),
                        radius = rPx * 2.5f,
                        center = center
                    )
                    drawCircle(
                        color = tint.copy(alpha = alpha * 0.92f),
                        radius = rPx * 0.78f,
                        center = center
                    )
                }
            }

            // 7. Luminous procedural crescent moon (upper-left sky) that fades gracefully at dawn.
            if (sky.moonAlpha > 0.02f) {
                val moonCenter = Offset(w * 0.21f, h * 0.195f)
                val moonRadius = (w * 0.11f).coerceIn(26.dp.toPx(), 56.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SoftMoonGold.copy(alpha = 0.28f * sky.moonAlpha * ambientBreath),
                            SoftMoonGold.copy(alpha = 0.08f * sky.moonAlpha),
                            Color.Transparent
                        ),
                        center = moonCenter,
                        radius = moonRadius * 2.6f
                    ),
                    center = moonCenter,
                    radius = moonRadius * 2.6f
                )
                val outerCircle = Path().apply {
                    addOval(
                        Rect(
                            left = moonCenter.x - moonRadius,
                            top = moonCenter.y - moonRadius,
                            right = moonCenter.x + moonRadius,
                            bottom = moonCenter.y + moonRadius
                        )
                    )
                }
                val cutoutCenter = Offset(
                    moonCenter.x + moonRadius * 0.42f,
                    moonCenter.y - moonRadius * 0.14f
                )
                val cutoutCircle = Path().apply {
                    addOval(
                        Rect(
                            left = cutoutCenter.x - moonRadius * 0.88f,
                            top = cutoutCenter.y - moonRadius * 0.88f,
                            right = cutoutCenter.x + moonRadius * 0.88f,
                            bottom = cutoutCenter.y + moonRadius * 0.88f
                        )
                    )
                }
                val crescent = Path.combine(PathOperation.Difference, outerCircle, cutoutCircle)
                drawPath(
                    path = crescent,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFF8E1).copy(alpha = 0.94f * sky.moonAlpha),
                            SoftMoonGold.copy(alpha = 0.82f * sky.moonAlpha),
                            Color(0xFFD6B97C).copy(alpha = 0.56f * sky.moonAlpha)
                        ),
                        start = Offset(moonCenter.x - moonRadius, moonCenter.y - moonRadius),
                        end = Offset(moonCenter.x + moonRadius, moonCenter.y + moonRadius)
                    )
                )
            }

            // 8. Ambient atmospheric glow synchronized gently around the central heart stage.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sky.ambientHeartLightColor.copy(alpha = sky.ambientHeartLightAlpha * ambientBreath),
                        sky.ambientHeartLightColor.copy(alpha = sky.ambientHeartLightAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.44f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.50f, h * 0.44f),
                radius = w * 0.72f
            )

            // 9. Four multi-lobe parallax cloud layers strictly BELOW/BEHIND the heart (y >= 0.72f * h).
            // Sunward bias shifts rim highlights softly toward the rising sun direction.
            val sunSideBias = (sky.sunCenterXFraction - 0.5f) * 1.4f
            drawMultiLobeCloudLayer(
                clusters = VEIL_CLOUD_CLUSTERS,
                baseY = h * 0.775f,
                bottomY = h * 1.04f,
                canvasW = w,
                canvasH = h,
                drift = driftVeil,
                sunSideBias = sunSideBias,
                highlightColor = sky.veilCloudHighlight.copy(alpha = 0.56f),
                midColor = sky.veilCloudMid.copy(alpha = 0.62f),
                shadowColor = sky.veilCloudShadow.copy(alpha = 0.68f),
                underBankAlpha = 0.48f
            )
            drawMultiLobeCloudLayer(
                clusters = FAR_CLOUD_CLUSTERS,
                baseY = h * 0.818f,
                bottomY = h * 1.06f,
                canvasW = w,
                canvasH = h,
                drift = driftFar,
                sunSideBias = sunSideBias,
                highlightColor = sky.farCloudHighlight.copy(alpha = 0.82f),
                midColor = sky.farCloudMid.copy(alpha = 0.88f),
                shadowColor = sky.farCloudShadow.copy(alpha = 0.92f),
                underBankAlpha = 0.74f
            )
            drawMultiLobeCloudLayer(
                clusters = MID_CLOUD_CLUSTERS,
                baseY = h * 0.870f,
                bottomY = h * 1.09f,
                canvasW = w,
                canvasH = h,
                drift = driftMid,
                sunSideBias = sunSideBias,
                highlightColor = sky.midCloudHighlight.copy(alpha = 0.94f),
                midColor = sky.midCloudMid.copy(alpha = 0.97f),
                shadowColor = sky.midCloudShadow.copy(alpha = 0.99f),
                underBankAlpha = 0.88f
            )
            drawMultiLobeCloudLayer(
                clusters = NEAR_CLOUD_CLUSTERS,
                baseY = h * 0.930f,
                bottomY = h * 1.12f,
                canvasW = w,
                canvasH = h,
                drift = driftNear,
                sunSideBias = sunSideBias,
                highlightColor = sky.nearCloudHighlight.copy(alpha = 0.97f),
                midColor = sky.nearCloudMid.copy(alpha = 0.99f),
                shadowColor = sky.nearCloudShadow,
                underBankAlpha = 0.98f
            )

            // 10. Very subtle framing vignette deep at night while keeping daytime airy and crisp.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF050814).copy(alpha = sky.vignetteAlpha * 0.75f),
                        Color.Transparent,
                        Color.Transparent,
                        Color(0xFF050814).copy(alpha = sky.vignetteAlpha * 0.95f)
                    )
                )
            )
        }
    }
}

private fun DrawScope.drawMultiLobeCloudLayer(
    clusters: List<CloudClusterSpec>,
    baseY: Float,
    bottomY: Float,
    canvasW: Float,
    canvasH: Float,
    drift: Float,
    sunSideBias: Float,
    highlightColor: Color,
    midColor: Color,
    shadowColor: Color,
    underBankAlpha: Float
) {
    // Grounded soft under-bank prevents visible sky seams between moving clusters.
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                midColor.copy(alpha = midColor.alpha * underBankAlpha * 0.78f),
                shadowColor.copy(alpha = shadowColor.alpha * underBankAlpha)
            ),
            startY = baseY + canvasH * 0.004f,
            endY = bottomY
        ),
        topLeft = Offset(0f, baseY + canvasH * 0.004f),
        size = Size(canvasW, (bottomY - baseY).coerceAtLeast(1f))
    )

    val span = canvasW * 1.44f
    val normalizedDrift = ((drift % 1f) + 1f) % 1f
    val shiftX = normalizedDrift * span

    for (tile in -1..1) {
        val tileOrigin = tile * span + shiftX - canvasW * 0.22f
        for (i in clusters.indices) {
            val c = clusters[i]
            val cx = tileOrigin + c.xFrac * span
            val rx = c.mainRxFrac * canvasW
            val ry = c.mainRyFrac * canvasW
            if (cx + rx * 1.9f < -40f || cx - rx * 1.9f > canvasW + 40f) continue

            val cy = baseY + c.yOffsetFrac * canvasH +
                sin(i * 1.85 + normalizedDrift * 2.0 * PI).toFloat() * 1.4f

            // Side lobes create natural asymmetric cumulus silhouettes.
            drawCloudLobe(
                cx = cx + rx * c.leftLobeOffsetFrac,
                cy = cy + ry * 0.14f,
                rx = rx * c.leftLobeScale,
                ry = ry * c.leftLobeScale * 0.90f,
                sunBiasX = sunSideBias,
                highlightColor = highlightColor,
                midColor = midColor,
                shadowColor = shadowColor
            )
            drawCloudLobe(
                cx = cx + rx * c.rightLobeOffsetFrac,
                cy = cy + ry * 0.12f,
                rx = rx * c.rightLobeScale,
                ry = ry * c.rightLobeScale * 0.92f,
                sunBiasX = sunSideBias,
                highlightColor = highlightColor,
                midColor = midColor,
                shadowColor = shadowColor
            )
            // Main body dome.
            drawCloudLobe(
                cx = cx,
                cy = cy,
                rx = rx,
                ry = ry,
                sunBiasX = sunSideBias,
                highlightColor = highlightColor,
                midColor = midColor,
                shadowColor = shadowColor
            )
            // Upper sunlit billowing crown adding sculpted depth.
            drawCloudLobe(
                cx = cx + rx * c.topCrestShiftFrac,
                cy = cy - ry * 0.26f,
                rx = rx * c.topCrestScale * 0.72f,
                ry = ry * c.topCrestScale * 0.68f,
                sunBiasX = sunSideBias + cos(i * 1.1f) * 0.12f,
                highlightColor = highlightColor,
                midColor = midColor.copy(alpha = midColor.alpha * 0.92f),
                shadowColor = shadowColor.copy(alpha = shadowColor.alpha * 0.45f)
            )
        }
    }
}

private fun DrawScope.drawCloudLobe(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    sunBiasX: Float,
    highlightColor: Color,
    midColor: Color,
    shadowColor: Color
) {
    val lightCenterX = cx + rx * sunBiasX.coerceIn(-0.45f, 0.45f)
    // Soft feathered outer rim catching horizon sunrise/daylight glow.
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                highlightColor,
                midColor,
                shadowColor.copy(alpha = shadowColor.alpha * 0.30f),
                Color.Transparent
            ),
            center = Offset(lightCenterX, cy - ry * 0.38f),
            radius = maxOf(rx, ry) * 1.14f
        ),
        topLeft = Offset(cx - rx * 1.08f, cy - ry * 1.08f),
        size = Size(rx * 2.16f, ry * 2.16f)
    )
    // Dimensional sculpted inner belly preserving volume & soft underside shadow.
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                highlightColor.copy(alpha = highlightColor.alpha * 0.56f),
                midColor,
                shadowColor
            ),
            startY = cy - ry * 0.86f,
            endY = cy + ry * 0.96f
        ),
        topLeft = Offset(cx - rx * 0.84f, cy - ry * 0.72f),
        size = Size(rx * 1.68f, ry * 1.54f)
    )
}
