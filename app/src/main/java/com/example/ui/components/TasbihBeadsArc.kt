package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.NightVoid
import com.example.ui.theme.SoftMoonGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

const val TASBIH_BEAD_COUNT = 13

// Closed 360-degree ring geometry shared identically by TasbihBeadsArc and TransformingHeart.
internal const val TASBIH_RING_CENTER_X_FRAC = 0.5f
internal const val TASBIH_RING_CENTER_Y_FRAC = 0.485f
internal const val TASBIH_RING_RADIUS_X_FRAC = 0.44f
internal const val TASBIH_RING_RADIUS_Y_FRAC = 0.425f
internal const val TASBIH_RING_CROWN_DEG = 270f
internal const val TASBIH_RING_STEP_DEG = 360f / TASBIH_BEAD_COUNT

private val FluidRingEasing = CubicBezierEasing(0.28f, 0.0f, 0.22f, 1.0f)

// Translucent crystal water droplet palette (soft white/silver/ice refraction — never flat opaque balls).
private val WaterPureHighlight = Color(0xFFFFFFFF)
private val WaterSilverRim = Color(0xFFEAF3FF)
private val WaterIceBody = Color(0xFFBBD8F8)
private val WaterMistMid = Color(0xFF7FAAD8)
private val WaterDeepRefract = Color(0xFF33527A)
private val WaterGoalTint = Color(0xFFFFF2CE)

/**
 * Ensures the living water-droplet ring rotation and separation always run smoothly
 * even if the system animator duration scale is 0.
 */
private object RingAlwaysRunMotionScale : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

/**
 * Returns the exact angular coordinate (in degrees) of droplet [beadIndex] on the closed
 * 360-degree circular ring, keeping uniform angular spacing across all [TASBIH_BEAD_COUNT] droplets.
 */
fun computeTasbihRingAngleDeg(
    beadIndex: Int,
    rotationDeg: Float = 0f
): Float {
    val safeIndex = ((beadIndex % TASBIH_BEAD_COUNT) + TASBIH_BEAD_COUNT) % TASBIH_BEAD_COUNT
    val raw = TASBIH_RING_CROWN_DEG + safeIndex * TASBIH_RING_STEP_DEG + rotationDeg
    val wrapped = raw % 360f
    return if (wrapped < 0f) wrapped + 360f else wrapped
}

/**
 * Exact pixel coordinate of the top crown of the closed water-droplet ring (`270°`),
 * where each selected droplet separates and falls straight into the heart.
 */
fun computeTasbihRingCrownCenter(
    canvasWidth: Float,
    canvasHeight: Float
): Offset {
    val centerX = canvasWidth * TASBIH_RING_CENTER_X_FRAC
    val centerY = canvasHeight * TASBIH_RING_CENTER_Y_FRAC
    val radiusY = canvasHeight * TASBIH_RING_RADIUS_Y_FRAC
    return Offset(x = centerX, y = centerY - radiusY)
}

/**
 * Shared exact droplet coordinate helper on the closed 360-degree circular ring.
 */
fun computeTasbihBeadCenter(
    beadIndex: Int,
    canvasWidth: Float,
    canvasHeight: Float,
    microShiftDeg: Float = 0f
): Offset {
    val centerX = canvasWidth * TASBIH_RING_CENTER_X_FRAC
    val centerY = canvasHeight * TASBIH_RING_CENTER_Y_FRAC
    val radiusX = canvasWidth * TASBIH_RING_RADIUS_X_FRAC
    val radiusY = canvasHeight * TASBIH_RING_RADIUS_Y_FRAC
    val angleRad = computeTasbihRingAngleDeg(beadIndex, microShiftDeg) * PI / 180.0
    return Offset(
        x = centerX + (cos(angleRad) * radiusX).toFloat(),
        y = centerY + (sin(angleRad) * radiusY).toFloat()
    )
}

/**
 * Living Water Droplets Tasbih Ring surrounding the central anatomical heart:
 *  - Renders [TASBIH_BEAD_COUNT] uniform, translucent 3D water droplets spaced evenly around a
 *    closed 360-degree circular path of constant radius (zero shape distortion, zero permanent gaps).
 *  - On each successful tap (`pulseTick`):
 *      1. The single droplet currently at the top crown (`270°`) softly separates downward into
 *         the falling teardrop rendered by `TransformingHeart` from the exact same pixel center.
 *      2. All remaining droplets glide smoothly clockwise around the circle by exactly one step
 *         (`360° / 13`) over `HeartVfxConfig.IMPACT_MS` (`680ms`) to seamlessly occupy the vacated
 *         crown position.
 *      3. The departing droplet's slot gently re-condenses after rotation so all 13 slots stay
 *         equally spaced and continuously balanced even under rapid consecutive tapping.
 */
@Composable
fun TasbihBeadsArc(
    currentCount: Int,
    pulseTick: Long,
    progress: Float,
    isGoalReached: Boolean,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val stepDeg = TASBIH_RING_STEP_DEG

    // Monotonic ring rotation accumulator wrapped only at exact 360° multiples when idle.
    val ringRotationDeg = remember { Animatable(0f) }
    var targetStepAccum by remember { mutableIntStateOf(0) }
    var lastHandledPulseTick by remember { mutableLongStateOf(pulseTick) }
    var rotationJob by remember { mutableStateOf<Job?>(null) }

    // Stable per-droplet visibility & separation state (13 pre-allocated floats, zero GC churn).
    val slotAlpha = remember { Array(TASBIH_BEAD_COUNT) { Animatable(1f) } }
    val slotJobs = remember { Array<Job?>(TASBIH_BEAD_COUNT) { null } }
    val flashAlpha = remember { Animatable(0f) }
    val dropletPath = remember { Path() }

    LaunchedEffect(pulseTick) {
        if (pulseTick <= lastHandledPulseTick) return@LaunchedEffect
        lastHandledPulseTick = pulseTick

        // Identify the exact droplet currently positioned at the top crown (270°).
        val departingSlot = ((TASBIH_BEAD_COUNT - (targetStepAccum % TASBIH_BEAD_COUNT)) % TASBIH_BEAD_COUNT)
        targetStepAccum += 1
        val targetAngleDeg = targetStepAccum * stepDeg

        // 1. Subtle crown sheen pulse (synced softly with separation, never a harsh flash).
        scope.launch(RingAlwaysRunMotionScale) {
            flashAlpha.snapTo(1f)
            flashAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }

        // 2. Smoothly rotate ALL droplets clockwise by exactly one step over IMPACT_MS (680ms)
        //    so the next droplet glides cleanly into 270° with zero ring jump or distortion.
        rotationJob?.cancel()
        rotationJob = scope.launch(RingAlwaysRunMotionScale) {
            try {
                ringRotationDeg.animateTo(
                    targetValue = targetAngleDeg,
                    animationSpec = tween(
                        durationMillis = HeartVfxConfig.IMPACT_MS.toInt(),
                        easing = FluidRingEasing
                    )
                )
            } finally {
                // Keep floating-point value small at exact full revolutions (zero visual jump).
                if (targetStepAccum >= TASBIH_BEAD_COUNT && abs(ringRotationDeg.value - targetStepAccum * stepDeg) < 0.01f) {
                    val modSteps = targetStepAccum % TASBIH_BEAD_COUNT
                    targetStepAccum = modSteps
                    ringRotationDeg.snapTo(modSteps * stepDeg)
                }
            }
        }

        // 3. Separate ONLY the crown droplet downward (handing off cleanly into TransformingHeart's
        //    falling teardrop), then gently re-condense that slot once it has rotated past the crown.
        slotJobs[departingSlot]?.cancel()
        slotJobs[departingSlot] = scope.launch(RingAlwaysRunMotionScale) {
            val anim = slotAlpha[departingSlot]
            try {
                anim.snapTo(1f)
                anim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = HeartVfxConfig.CHARGE_END_MS.toInt(),
                        easing = FastOutSlowInEasing
                    )
                )
                delay(180L)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 360,
                        easing = FluidRingEasing
                    )
                )
            } finally {
                anim.snapTo(1f)
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasbih_water_ring")
    ) {
        val centerX = size.width * TASBIH_RING_CENTER_X_FRAC
        val centerY = size.height * TASBIH_RING_CENTER_Y_FRAC
        val radiusX = size.width * TASBIH_RING_RADIUS_X_FRAC
        val radiusY = size.height * TASBIH_RING_RADIUS_Y_FRAC
        val rotDeg = ringRotationDeg.value

        // Whisper-thin continuous closed liquid thread connecting the 13 water droplets.
        val ringPath = Path()
        val ringSegments = 96
        for (s in 0..ringSegments) {
            val t = s.toFloat() / ringSegments
            val angleRad = (t * 2.0 * PI)
            val x = centerX + (cos(angleRad) * radiusX).toFloat()
            val y = centerY + (sin(angleRad) * radiusY).toFloat()
            if (s == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
        }
        ringPath.close()

        val ringAccent = if (isGoalReached) SoftMoonGold else WaterIceBody
        drawPath(
            path = ringPath,
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to ringAccent.copy(alpha = 0.14f),
                    0.25f to ringAccent.copy(alpha = 0.22f),
                    0.50f to ringAccent.copy(alpha = 0.14f),
                    0.75f to if (isGoalReached) ChampagneGold.copy(alpha = 0.56f) else WaterSilverRim.copy(alpha = 0.42f),
                    1.00f to ringAccent.copy(alpha = 0.14f)
                ),
                center = Offset(centerX, centerY)
            ),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Subtle shimmer halo at the exact crown detachment point during handoff into the falling drop.
        val crownCenter = computeTasbihRingCrownCenter(size.width, size.height)
        val baseDropletRadius = (size.minDimension * 0.036f).coerceIn(7.8.dp.toPx(), 10.6.dp.toPx())
        if (flashAlpha.value > 0.02f) {
            val glowColor = if (isGoalReached) WaterGoalTint else WaterSilverRim
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.46f * flashAlpha.value),
                        WaterIceBody.copy(alpha = 0.18f * flashAlpha.value),
                        Color.Transparent
                    ),
                    center = crownCenter,
                    radius = baseDropletRadius * 2.6f
                ),
                radius = baseDropletRadius * 2.6f,
                center = crownCenter
            )
        }

        // Draw each persistent water droplet strictly along the constant-radius closed circular ring.
        val clampedProgress = progress.coerceIn(0f, 1f)
        for (i in 0 until TASBIH_BEAD_COUNT) {
            val visAlpha = slotAlpha[i].value.coerceIn(0f, 1f)
            if (visAlpha <= 0.01f) continue

            val angleDeg = computeTasbihRingAngleDeg(i, rotDeg)
            val angleRad = angleDeg * PI / 180.0
            val bx = centerX + (cos(angleRad) * radiusX).toFloat()
            val by = centerY + (sin(angleRad) * radiusY).toFloat()

            // Distance from top crown (0 = at crown, 1 = opposite bottom) drives natural lighting & subtle depth.
            val rawDistCrown = abs(((angleDeg - TASBIH_RING_CROWN_DEG + 540f) % 360f) - 180f) / 180f
            val crownProximity = (1f - rawDistCrown).coerceIn(0f, 1f)
            val isLit = (i.toFloat() / TASBIH_BEAD_COUNT) <= clampedProgress || isGoalReached

            // Smooth scale ramp during separation / re-condensation (never alters ring radius).
            val condenseScale = 0.45f + 0.55f * visAlpha
            val depthScale = 0.90f + 0.14f * crownProximity
            val r = baseDropletRadius * depthScale * condenseScale

            // Orient the plump rounded teardrop nose gently along the ring's tangent (clockwise flow).
            val tangentTiltDeg = angleDeg - TASBIH_RING_CROWN_DEG
            // Dynamic light shift based on droplet's angle relative to upper-left celestial light.
            val lightAngleRad = (angleDeg + 135f) * PI / 180.0
            val specShiftX = (cos(lightAngleRad) * 0.08f).toFloat()
            val specShiftY = (sin(lightAngleRad) * 0.08f).toFloat()

            drawWaterDroplet(
                center = Offset(bx, by),
                radius = r,
                rotationDeg = tangentTiltDeg * 0.22f,
                alpha = visAlpha,
                crownProximity = crownProximity,
                isLit = isLit,
                isGoalReached = isGoalReached,
                specShiftX = specShiftX,
                specShiftY = specShiftY,
                dropPath = dropletPath
            )
        }
    }
}

/**
 * Draws a single 3D translucent water droplet with curved teardrop geometry,
 * internal light refraction, delicate silver-white rim, bottom caustic crescent,
 * and angle-responsive dual specular catchlights.
 */
private fun DrawScope.drawWaterDroplet(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    alpha: Float,
    crownProximity: Float,
    isLit: Boolean,
    isGoalReached: Boolean,
    specShiftX: Float,
    specShiftY: Float,
    dropPath: Path
) {
    val dropW = radius * 0.92f
    val tipY = center.y - radius * 1.18f
    val bulbY = center.y + radius * 0.10f

    dropPath.reset()
    dropPath.moveTo(center.x, tipY)
    dropPath.cubicTo(
        center.x + dropW * 0.36f, center.y - radius * 0.62f,
        center.x + dropW * 1.12f, bulbY - radius * 0.12f,
        center.x + dropW * 0.98f, bulbY + radius * 0.36f
    )
    dropPath.cubicTo(
        center.x + dropW * 0.84f, bulbY + radius * 0.98f,
        center.x - dropW * 0.84f, bulbY + radius * 0.98f,
        center.x - dropW * 0.98f, bulbY + radius * 0.36f
    )
    dropPath.cubicTo(
        center.x - dropW * 1.12f, bulbY - radius * 0.12f,
        center.x - dropW * 0.36f, center.y - radius * 0.62f,
        center.x, tipY
    )
    dropPath.close()

    rotate(degrees = rotationDeg, pivot = center) {
        // Subtle ambient halo on lit or crown-adjacent water droplets.
        if (isLit || crownProximity > 0.62f) {
            val auraAlpha = ((if (isGoalReached) 0.28f else 0.15f) + 0.12f * crownProximity) * alpha
            val auraColor = if (isGoalReached) SoftMoonGold else WaterIceBody
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor.copy(alpha = auraAlpha), Color.Transparent),
                    center = center,
                    radius = radius * 1.95f
                ),
                radius = radius * 1.95f,
                center = center
            )
        }

        // Soft floating drop shadow for crisp 3D depth over the night sky.
        drawCircle(
            color = NightVoid.copy(alpha = 0.36f * alpha),
            radius = radius * 0.92f,
            center = Offset(center.x + radius * 0.14f, center.y + radius * 0.22f)
        )

        // Translucent crystal water body with internal refraction gradient.
        val topTint = if (isGoalReached) WaterGoalTint else WaterSilverRim
        val bodyTint = if (isGoalReached) SoftMoonGold else WaterIceBody
        val midTint = if (isGoalReached) ChampagneGold else WaterMistMid
        drawPath(
            path = dropPath,
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to WaterPureHighlight.copy(alpha = 0.72f * alpha),
                    0.34f to bodyTint.copy(alpha = (0.42f + 0.10f * crownProximity) * alpha),
                    0.72f to midTint.copy(alpha = 0.32f * alpha),
                    1.00f to WaterDeepRefract.copy(alpha = 0.44f * alpha)
                ),
                center = Offset(
                    center.x - radius * (0.28f - specShiftX),
                    bulbY - radius * (0.24f - specShiftY)
                ),
                radius = radius * 1.48f
            )
        )

        // Inner lower caustic refraction crescent (signature optical glint of a real water droplet).
        drawArc(
            color = topTint.copy(alpha = (0.46f + 0.18f * crownProximity) * alpha),
            startAngle = 24f,
            sweepAngle = 132f,
            useCenter = false,
            topLeft = Offset(center.x - dropW * 0.70f, bulbY - radius * 0.56f),
            size = Size(dropW * 1.40f, radius * 1.24f),
            style = Stroke(width = (radius * 0.14f).coerceAtLeast(1f), cap = StrokeCap.Round)
        )

        // Crisp glossy translucent glass-water outer rim.
        drawPath(
            path = dropPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    WaterPureHighlight.copy(alpha = (0.80f + 0.16f * crownProximity) * alpha),
                    topTint.copy(alpha = 0.42f * alpha),
                    WaterMistMid.copy(alpha = 0.58f * alpha)
                ),
                start = Offset(center.x - dropW, tipY),
                end = Offset(center.x + dropW, bulbY + radius * 0.9f)
            ),
            style = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Primary upper-left white specular catchlight shifting organically with ring angle.
        drawCircle(
            color = WaterPureHighlight.copy(alpha = (0.88f + 0.12f * crownProximity) * alpha),
            radius = radius * 0.21f,
            center = Offset(
                center.x - dropW * (0.30f - specShiftX * 0.5f),
                bulbY - radius * (0.16f - specShiftY * 0.5f)
            )
        )

        // Tiny secondary silver reflection dot opposite the main catchlight.
        drawCircle(
            color = WaterSilverRim.copy(alpha = 0.56f * alpha),
            radius = radius * 0.09f,
            center = Offset(
                center.x + dropW * 0.26f,
                bulbY + radius * 0.36f
            )
        )
    }
}
