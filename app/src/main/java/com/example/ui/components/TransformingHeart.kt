package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartImpactSpot
import com.example.domain.HeartPosition
import com.example.domain.HeartTransformationMap
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HealingRose
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureRuby
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SoftMoonGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Dedicated pearl-white & crimson VFX palette (no gold/orange primary effect tones).
private val PearlLuminous = Color(0xFFF8FBFF)
private val PearlShadow = Color(0xFFAEC3E8)
private val CrimsonDeep = Color(0xFFA80E22)
private val CrimsonBright = Color(0xFFFF2F47)

/**
 * Ensures the essential pearl-drop & impact VFX always plays its full visual duration
 * even when an emulator or device has ANIMATOR_DURATION_SCALE set to 0.
 */
private object AlwaysRunMotionDurationScale : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

/**
 * Opt-in lifecycle telemetry used solely during VFX verification tests (never shown in production UI).
 */
data class VfxDebugStatus(
    val dropStarted: Boolean = false,
    val dropInProgress: Boolean = false,
    val impactTriggered: Boolean = false,
    val vfxRendering: Boolean = false,
    val vfxCompleted: Boolean = false,
    val activeSlots: Int = 0,
    val renderedFrames: Int = 0
)

@Volatile
private var cachedHeartTransformationMap: HeartTransformationMap? = null

private fun getOrBuildHeartMap(pureHeartBitmap: ImageBitmap): HeartTransformationMap {
    cachedHeartTransformationMap?.let { return it }
    val size = HeartTransformationMap.DEFAULT_SIZE
    val androidBmp = pureHeartBitmap.asAndroidBitmap()
    val scaled = if (androidBmp.width == size && androidBmp.height == size) {
        androidBmp
    } else {
        Bitmap.createScaledBitmap(androidBmp, size, size, true)
    }
    val pixels = IntArray(size * size)
    scaled.getPixels(pixels, 0, size, 0, 0, size, size)
    if (scaled !== androidBmp) {
        scaled.recycle()
    }

    // Extract normalized coronary-vessel & crimson-ridge affinity directly from img_heart_pure
    // so living red color naturally awakens along real arteries & veins first.
    val luma = FloatArray(size * size)
    val rawVessel = FloatArray(size * size)
    var maxVessel = 0.001f
    for (i in pixels.indices) {
        val px = pixels[i]
        val a = (px ushr 24) and 0xFF
        if (a <= 16) continue
        val r = (px ushr 16) and 0xFF
        val g = (px ushr 8) and 0xFF
        val b = px and 0xFF
        luma[i] = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val redDominance = ((r - maxOf(g, b)) / 255f).coerceIn(0f, 1f)
        rawVessel[i] = redDominance
        if (redDominance > maxVessel) maxVessel = redDominance
    }

    // Boost thin local luminance ridges/valleys (coronary arteries sitting on myocardium).
    val rawAffinity = FloatArray(size * size)
    for (y in 1 until size - 1) {
        val row = y * size
        for (x in 1 until size - 1) {
            val idx = row + x
            if (((pixels[idx] ushr 24) and 0xFF) <= 16) continue
            val gx = abs(luma[idx + 1] - luma[idx - 1])
            val gy = abs(luma[idx + size] - luma[idx - size])
            val edge = (gx + gy).coerceIn(0f, 1f)
            val normRed = rawVessel[idx] / maxVessel
            rawAffinity[idx] = (normRed * 0.60f + edge * 0.40f).coerceIn(0f, 1f)
        }
    }

    // Gentle 3x3 smoothing makes real coronary vessel trails flow organically instead of speckling.
    val vesselAffinity = FloatArray(size * size)
    var maxAffinity = 0.001f
    for (y in 1 until size - 1) {
        val row = y * size
        for (x in 1 until size - 1) {
            val idx = row + x
            if (((pixels[idx] ushr 24) and 0xFF) <= 16) continue
            val smoothed = (
                rawAffinity[idx] * 4f +
                    rawAffinity[idx - 1] + rawAffinity[idx + 1] +
                    rawAffinity[idx - size] + rawAffinity[idx + size] +
                    rawAffinity[idx - size - 1] * 0.5f + rawAffinity[idx - size + 1] * 0.5f +
                    rawAffinity[idx + size - 1] * 0.5f + rawAffinity[idx + size + 1] * 0.5f
                ) / 10f
            vesselAffinity[idx] = smoothed
            if (smoothed > maxAffinity) maxAffinity = smoothed
        }
    }
    if (maxAffinity > 0.001f) {
        val inv = 1f / maxAffinity
        for (i in vesselAffinity.indices) {
            vesselAffinity[i] = (vesselAffinity[i] * inv).coerceIn(0f, 1f)
        }
    }

    val built = HeartTransformationMap.build(
        width = size,
        height = size,
        vesselAffinity = { x, y, _, _ -> vesselAffinity[y * size + x] }
    ) { x, y, _, _ ->
        val alpha = (pixels[y * size + x] ushr 24) and 0xFF
        alpha > 16
    }
    cachedHeartTransformationMap = built
    return built
}

// Rich glossy obsidian-black deepening for img_heart_dark (preserves wet specular highlights & veins).
private val GlossyObsidianFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.76f, 0f, 0f, 0f, -11f,
            0f, 0.76f, 0f, 0f, -11f,
            0f, 0f, 0.79f, 0f, -9f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private class MaskBufferHolder(val width: Int, val height: Int) {
    val pixels = IntArray(width * height)
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val imageBitmap: ImageBitmap = bitmap.asImageBitmap()
    var lastProgress: Float = -1f

    fun syncIfNeeded(map: HeartTransformationMap, targetProgress: Float) {
        val clamped = targetProgress.coerceIn(0f, 1f)
        if (abs(clamped - lastProgress) < 0.0001f) return
        map.fillMaskPixels(clamped, pixels)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        lastProgress = clamped
    }
}

private class EdgeGlowBufferHolder(val width: Int, val height: Int) {
    val pixels = IntArray(width * height)
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val imageBitmap: ImageBitmap = bitmap.asImageBitmap()
    var lastProgress: Float = -1f

    fun syncIfNeeded(map: HeartTransformationMap, targetProgress: Float) {
        val clamped = targetProgress.coerceIn(0f, 1f)
        if (abs(clamped - lastProgress) < 0.0001f) return
        map.fillEdgeGlowPixels(clamped, pixels)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        lastProgress = clamped
    }
}

/**
 * Evaluates a smooth continuous lub-dub double heartbeat scale offset for phase in [0, 1).
 */
private fun evaluateLubDubScale(phase: Float, amplitude: Float): Float {
    val d1 = phase - 0.14f
    val beat1 = exp(-(d1 * d1) / 0.0028f)
    val d2 = phase - 0.31f
    val beat2 = 0.62f * exp(-(d2 * d2) / 0.0032f)
    return 1.0f + amplitude * (beat1 + beat2)
}

/**
 * Evaluates a quadratic Bezier point at parameter [t] in [0, 1].
 */
private fun bezierPoint(start: Offset, control: Offset, end: Offset, t: Float): Offset {
    val inv = 1f - t
    return Offset(
        x = inv * inv * start.x + 2f * inv * t * control.x + t * t * end.x,
        y = inv * inv * start.y + 2f * inv * t * control.y + t * t * end.y
    )
}

/**
 * Three-phase natural droplet motion curve:
 *  - 0–180ms (Charge): bead swells gently at source bead center before breaking surface tension.
 *  - 180–350ms (Release): smooth breakaway with delicate light tether pulling thin.
 *  - 350–680ms (Gravity fall): weighted accelerating drop into exact anatomical surface contact.
 */
private fun evaluateDescentCurve(timeMs: Float): Float {
    return when {
        timeMs <= HeartVfxConfig.CHARGE_END_MS -> {
            val c = (timeMs / HeartVfxConfig.CHARGE_END_MS).coerceIn(0f, 1f)
            c * c * 0.025f
        }
        timeMs <= HeartVfxConfig.DETACH_END_MS -> {
            val d = ((timeMs - HeartVfxConfig.CHARGE_END_MS) /
                (HeartVfxConfig.DETACH_END_MS - HeartVfxConfig.CHARGE_END_MS)).coerceIn(0f, 1f)
            0.025f + d * d * 0.125f
        }
        else -> {
            val a = ((timeMs - HeartVfxConfig.DETACH_END_MS) /
                (HeartVfxConfig.IMPACT_MS - HeartVfxConfig.DETACH_END_MS)).coerceIn(0f, 1f)
            // Weighted slow-motion water drop fall accelerating smoothly into contact.
            val smoothFall = a * a * (1.35f - 0.35f * a)
            0.15f + 0.85f * smoothFall.coerceIn(0f, 1f)
        }
    }.coerceIn(0f, 1f)
}

/**
 * Renders the pixel-aligned medical photorealistic anatomical heart with:
 *  - A) Pooled Temporary VFX ([HeartDropParticlePool]): density-scaled spherical luminous pearl bead
 *       detachment, crisp tapered light trail, staggered white Flash, surface-curved elliptical
 *       Shockwave, visible white/crimson Water Splash, restrained Red Energy Ripple, and Micro Particles —
 *       all composited above the heart via explicit [zIndex] and unaffected by 0x system animator scale.
 *  - B) Permanent target-based transformation map ([HeartTransformationMap]): unmodified exact
 *       `progress = (currentCount / targetCount).coerceIn(0f, 1f)` mask inside `img_heart_pure`
 *       with [BlendMode.SrcIn]. Temporary effects NEVER expand or obscure actual dark ratio.
 *  - C) Subtle Goal Revival Burst triggered strictly when reaching the true goal via a live tap.
 * Zero sound is triggered by any visual effect.
 */
@Composable
fun TransformingHeart(
    progress: Float,
    pulseTick: Long,
    isGoalReached: Boolean,
    healingSpots: List<HeartImpactSpot>,
    heartScale: Float = HeartAppearanceDefaults.DEFAULT_SCALE,
    heartPosition: HeartPosition = HeartPosition.CENTER,
    maxSafeHeartFraction: Float = 0.88f,
    isHeartbeatEnabled: Boolean = true,
    isEffectsActive: Boolean = true,
    activeBeadIndex: Int = -1,
    skyDaylight: Float = 0f,
    debugVfxEnabled: Boolean = false,
    onDebugStatusChange: ((VfxDebugStatus) -> Unit)? = null,
    externalCelebrationTrigger: Long = 0L,
    onCelebrationFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentOnCelebrationFinished by rememberUpdatedState(onCelebrationFinished)
    val safeTargetFraction = (
        HeartAppearanceDefaults.BASE_HEART_FRACTION *
            heartScale.coerceIn(HeartAppearanceDefaults.MIN_SCALE, HeartAppearanceDefaults.MAX_SCALE)
        ).coerceIn(0.38f, maxSafeHeartFraction.coerceIn(0.62f, 0.98f))
    val animatedHeartFraction by animateFloatAsState(
        targetValue = safeTargetFraction,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "heart_size_fraction"
    )
    val maxSafeOffsetFraction = ((1f - animatedHeartFraction) * 0.44f).coerceAtLeast(0.015f)
    val safeTargetOffsetFraction = heartPosition.verticalOffsetFraction
        .coerceIn(-maxSafeOffsetFraction, maxSafeOffsetFraction)
    val animatedOffsetFraction by animateFloatAsState(
        targetValue = safeTargetOffsetFraction,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "heart_vertical_offset"
    )

    val clampedProgress = progress.coerceIn(0f, 1f)
    val pureHeartBitmap = ImageBitmap.imageResource(id = R.drawable.img_heart_pure)
    val heartMap = remember(pureHeartBitmap) { getOrBuildHeartMap(pureHeartBitmap) }
    val heartContourProfile = remember(heartMap) { HeartContourProfile.fromMap(heartMap) }
    val heartEdgeBitmaps = remember(heartMap) { HeartEdgeGlowBitmaps.fromMap(heartMap) }
    val maskHolder = remember(heartMap) { MaskBufferHolder(heartMap.width, heartMap.height) }
    val edgeGlowHolder = remember(heartMap) { EdgeGlowBufferHolder(heartMap.width, heartMap.height) }

    val displayedProgress = remember { Animatable(clampedProgress) }
    val currentRenderProgress = displayedProgress.value.coerceIn(0f, 1f)

    // Continuous lub-dub heartbeat clock (idle-safe infinite transition).
    val infiniteTransition = rememberInfiniteTransition(label = "heartbeat_clock")
    val heartPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1280, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heartbeat_phase"
    )

    val effectScope = rememberCoroutineScope()
    val tapScale = remember { Animatable(1f) }
    val plusOneProgress = remember { Animatable(0f) }

    // Pooled temporary drop effects & jobs.
    val particlePool = remember { HeartDropParticlePool() }
    val slotJobs = remember { mutableMapOf<Long, Job>() }
    var poolRevision by remember { mutableIntStateOf(0) }

    // Optional debug lifecycle status (inactive in production unless debugVfxEnabled = true).
    var debugStatus by remember { mutableStateOf(VfxDebugStatus()) }
    val debugFrameCounter = remember { intArrayOf(0) }
    val debugFlagsReported = remember { booleanArrayOf(false, false) } // [0]=rendered, [1]=impact
    fun updateDebug(transform: (VfxDebugStatus) -> VfxDebugStatus) {
        if (!debugVfxEnabled && onDebugStatusChange == null) return
        val next = transform(debugStatus)
        if (next != debugStatus) {
            debugStatus = next
            onDebugStatusChange?.invoke(next)
        }
    }

    // Dedicated subtle goal-completion revival burst (strictly live-tap triggered, never on reopen).
    val revivalProgress = remember { Animatable(0f) }
    val revivalParticles = remember { RevivalParticle.buildDefaults() }
    var revivalActive by remember { mutableStateOf(false) }
    var revivalJob by remember { mutableStateOf<Job?>(null) }
    var wasGoalReached by remember { mutableStateOf(isGoalReached) }

    var progressAnimJob by remember { mutableStateOf<Job?>(null) }
    var tapScaleJob by remember { mutableStateOf<Job?>(null) }
    var plusOneJob by remember { mutableStateOf<Job?>(null) }
    var lastHandledPulseTick by remember { mutableLongStateOf(pulseTick) }
    var lastHandledTapProgress by remember { mutableStateOf(clampedProgress) }
    var lastHandledExternalCelebration by remember { mutableLongStateOf(externalCelebrationTrigger) }

    fun clearAllTemporaryEffects() {
        slotJobs.values.forEach { it.cancel() }
        slotJobs.clear()
        particlePool.releaseAll()
        poolRevision++
        revivalJob?.cancel()
        revivalJob = null
        revivalActive = false
        tapScaleJob?.cancel()
        tapScaleJob = null
        plusOneJob?.cancel()
        plusOneJob = null
        effectScope.launch(AlwaysRunMotionDurationScale) {
            tapScale.snapTo(1f)
            plusOneProgress.snapTo(0f)
            revivalProgress.snapTo(0f)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            slotJobs.values.forEach { it.cancel() }
            slotJobs.clear()
            particlePool.releaseAll()
            revivalJob?.cancel()
            progressAnimJob?.cancel()
            tapScaleJob?.cancel()
            plusOneJob?.cancel()
        }
    }

    LaunchedEffect(isEffectsActive) {
        if (!isEffectsActive) {
            clearAllTemporaryEffects()
            lastHandledPulseTick = pulseTick
            lastHandledTapProgress = clampedProgress
            wasGoalReached = isGoalReached
            displayedProgress.snapTo(clampedProgress)
        }
    }

    // Immediately clear any lingering particles on confirmed Reset / New Wird.
    LaunchedEffect(clampedProgress, isGoalReached) {
        if (clampedProgress <= 0f && !isGoalReached) {
            if (particlePool.activeCount() > 0 || revivalActive) {
                clearAllTemporaryEffects()
            }
            wasGoalReached = false
        }
    }

    // Smoothly recalculate permanent mask when target or count changes without a tap drop.
    LaunchedEffect(clampedProgress) {
        if (pulseTick > lastHandledPulseTick) return@LaunchedEffect
        if (abs(clampedProgress - lastHandledTapProgress) < 0.0001f &&
            abs(displayedProgress.value - clampedProgress) < 0.0001f
        ) {
            return@LaunchedEffect
        }
        progressAnimJob?.cancel()
        progressAnimJob = effectScope.launch(AlwaysRunMotionDurationScale) {
            displayedProgress.animateTo(
                targetValue = clampedProgress,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    // Launch each independent pooled bead drop effect on effectScope with AlwaysRunMotionDurationScale.
    LaunchedEffect(pulseTick) {
        if (pulseTick <= lastHandledPulseTick) return@LaunchedEffect
        val crossedGoalNow = isGoalReached && !wasGoalReached
        wasGoalReached = isGoalReached
        lastHandledPulseTick = pulseTick
        lastHandledTapProgress = clampedProgress

        if (!isEffectsActive) {
            displayedProgress.snapTo(clampedProgress)
            if (crossedGoalNow) {
                currentOnCelebrationFinished()
            }
            return@LaunchedEffect
        }

        val (targetX, targetY) = heartMap.pointForProgress(clampedProgress)
        val beadIndex = when {
            activeBeadIndex in 0 until TASBIH_BEAD_COUNT -> activeBeadIndex
            healingSpots.isNotEmpty() -> healingSpots.last().sourceBeadIndex
            else -> HeartTransformationMap.beadIndexForTap(pulseTick.toInt())
        }
        val seed = ((pulseTick * 31L + 17L) and 0xFFFFL).toInt()

        val (slot, evictedEventId) = particlePool.acquire(
            eventId = pulseTick,
            sourceBeadIndex = beadIndex,
            targetXNorm = targetX,
            targetYNorm = targetY,
            seed = seed
        )
        if (evictedEventId != null) {
            slotJobs.remove(evictedEventId)?.cancel()
        }
        // Reset progress to 0f BEFORE bumping poolRevision so reused slots never skip frame 1.
        slot.progress.snapTo(0f)
        val eventId = pulseTick
        poolRevision++

        debugFrameCounter[0] = 0
        debugFlagsReported[0] = false
        debugFlagsReported[1] = false
        updateDebug {
            VfxDebugStatus(
                dropStarted = true,
                dropInProgress = true,
                impactTriggered = false,
                vfxRendering = false,
                vfxCompleted = false,
                activeSlots = particlePool.activeCount(),
                renderedFrames = 0
            )
        }

        val job = effectScope.launch(AlwaysRunMotionDurationScale) {
            try {
                slot.progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = HeartVfxConfig.TOTAL_LIFETIME_MS,
                        easing = LinearEasing
                    )
                )
            } finally {
                particlePool.releaseIfMatches(slot, eventId)
                slotJobs.remove(eventId)
                poolRevision++
                updateDebug { prev ->
                    prev.copy(
                        dropInProgress = particlePool.activeCount() > 0,
                        vfxCompleted = particlePool.activeCount() == 0,
                        activeSlots = particlePool.activeCount(),
                        renderedFrames = debugFrameCounter[0]
                    )
                }
            }
        }
        slotJobs[eventId] = job

        // Trigger impact debug milestone & heart tactile recoil right at exact impact time (500ms).
        val targetNow = clampedProgress
        val activeNow = particlePool.activeCount()
        progressAnimJob?.cancel()
        progressAnimJob = effectScope.launch(AlwaysRunMotionDurationScale) {
            if (activeNow <= 2) {
                delay(HeartVfxConfig.IMPACT_MS.toLong())
            }
            updateDebug { prev -> prev.copy(impactTriggered = true) }
            displayedProgress.animateTo(
                targetValue = targetNow,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }

        // Tactile heart beat response synced lightly to each tap.
        tapScaleJob?.cancel()
        tapScaleJob = effectScope.launch(AlwaysRunMotionDurationScale) {
            try {
                tapScale.snapTo(1f)
                tapScale.animateTo(
                    targetValue = if (crossedGoalNow) 1.12f else 1.07f,
                    animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing)
                )
                tapScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            } finally {
                tapScale.snapTo(1f)
            }
        }

        plusOneJob?.cancel()
        plusOneJob = effectScope.launch(AlwaysRunMotionDurationScale) {
            try {
                plusOneProgress.snapTo(0f)
                plusOneProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
            } finally {
                plusOneProgress.snapTo(0f)
            }
        }

        // Trigger dignified pearl-white & crimson Goal Revival effect strictly on true completion.
        // Only invoke onCelebrationFinished() when the animation completes naturally (never if cancelled by reset).
        if (crossedGoalNow) {
            revivalJob?.cancel()
            revivalActive = true
            revivalJob = effectScope.launch(AlwaysRunMotionDurationScale) {
                var completedNaturally = false
                try {
                    delay(HeartVfxConfig.IMPACT_MS.toLong())
                    revivalProgress.snapTo(0f)
                    revivalProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = HeartVfxConfig.REVIVAL_LIFETIME_MS,
                            easing = LinearEasing
                        )
                    )
                    completedNaturally = true
                } finally {
                    revivalActive = false
                    revivalProgress.snapTo(0f)
                    if (completedNaturally) {
                        currentOnCelebrationFinished()
                    }
                }
            }
        }
    }

    // Launch the exact same goal revival celebration once when an external dhikr addition
    // reaches/exceeds the target — with zero water drop spawns or fake tap effects.
    LaunchedEffect(externalCelebrationTrigger) {
        if (externalCelebrationTrigger <= lastHandledExternalCelebration) return@LaunchedEffect
        lastHandledExternalCelebration = externalCelebrationTrigger
        wasGoalReached = true
        if (!isEffectsActive) {
            currentOnCelebrationFinished()
            return@LaunchedEffect
        }
        revivalJob?.cancel()
        revivalActive = true
        revivalJob = effectScope.launch(AlwaysRunMotionDurationScale) {
            var completedNaturally = false
            try {
                // Allow the 480ms permanent heart mask animation to settle smoothly first.
                delay(480L)
                revivalProgress.snapTo(0f)
                revivalProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = HeartVfxConfig.REVIVAL_LIFETIME_MS,
                        easing = LinearEasing
                    )
                )
                completedNaturally = true
            } finally {
                revivalActive = false
                revivalProgress.snapTo(0f)
                if (completedNaturally) {
                    currentOnCelebrationFinished()
                }
            }
        }
    }

    val revivalT = revivalProgress.value
    val revivalBeatBoost = if (revivalActive && revivalT > 0f && revivalT < 0.55f) {
        val b = revivalT / 0.55f
        sin(b * Math.PI).toFloat() * 0.045f
    } else {
        0f
    }

    val heartbeatScale = if (isHeartbeatEnabled) {
        val amplitude = 0.026f + 0.032f * currentRenderProgress
        evaluateLubDubScale(heartPhase, amplitude) + revivalBeatBoost
    } else {
        1.0f + revivalBeatBoost
    }

    val auraCoreColor = when {
        currentRenderProgress < 0.25f -> lerp(Color(0xFF5D0D18), CrimsonDeep, currentRenderProgress / 0.25f)
        currentRenderProgress < 0.65f -> lerp(CrimsonDeep, HealingRose, (currentRenderProgress - 0.25f) / 0.40f)
        else -> lerp(HealingRose, CrimsonBright, (currentRenderProgress - 0.65f) / 0.35f)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val heroHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val verticalOffsetPx = heroHeightPx * animatedOffsetFraction

        // Layer 0: Studio rim/back lighting behind the heart.
        Canvas(
            modifier = Modifier
                .fillMaxSize((animatedHeartFraction * 1.24f).coerceIn(0.55f, 1.0f))
                .zIndex(0f)
                .graphicsLayer { translationY = verticalOffsetPx }
        ) {
            val radius = size.minDimension * 0.46f
            val baseGlow = 0.08f + 0.26f * currentRenderProgress
            val heartbeatAuraBoost = if (isHeartbeatEnabled) (heartbeatScale - 1f) * 1.8f else 0f
            val auraStrength = (baseGlow + heartbeatAuraBoost * 0.09f).coerceIn(0f, 0.58f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraCoreColor.copy(alpha = auraStrength),
                        PureRuby.copy(alpha = auraStrength * 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.47f, size.height * 0.48f),
                    radius = radius * (1.02f + 0.16f * currentRenderProgress)
                ),
                center = Offset(size.width * 0.47f, size.height * 0.48f),
                radius = radius * (1.02f + 0.16f * currentRenderProgress)
            )

            val clampedDay = skyDaylight.coerceIn(0f, 1f)
            val rimTint = lerp(
                PearlLuminous,
                Color(0xFFFFF3D6),
                clampedDay
            )
            val rimAlpha = (0.08f + 0.05f * (1f - currentRenderProgress) + 0.14f * clampedDay)
                .coerceIn(0f, 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        rimTint.copy(alpha = rimAlpha),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.36f + size.width * 0.14f * clampedDay, size.height * 0.32f),
                    radius = radius * (0.85f + 0.18f * clampedDay)
                ),
                center = Offset(size.width * 0.36f + size.width * 0.14f * clampedDay, size.height * 0.32f),
                radius = radius * (0.85f + 0.18f * clampedDay)
            )
        }

        // Layer 1 & 2: Anatomical Heart Container (3D GPU layer explicitly behind falling droplet VFX zIndex).
        val gentleDepthSway = if (isHeartbeatEnabled) {
            sin(heartPhase * 2.0 * Math.PI).toFloat() * 1.8f
        } else {
            0f
        }
        Box(
            modifier = Modifier
                .fillMaxSize(animatedHeartFraction)
                .zIndex(1f)
                .graphicsLayer {
                    translationY = verticalOffsetPx
                    cameraDistance = 18f * density
                    rotationY = gentleDepthSway
                }
                .scale(heartbeatScale * tapScale.value),
            contentAlignment = Alignment.Center
        ) {
            // Layer 0.5: Whisper-thin outer anatomical rim locked to heart transform & wavefront.
            HeartWaterAuraBack(
                progress = currentRenderProgress,
                heartbeatScale = heartbeatScale,
                heartFraction = 1f,
                verticalOffsetPx = 0f,
                contourProfile = heartContourProfile,
                edgeBitmaps = heartEdgeBitmaps,
                particlePool = particlePool,
                poolRevision = poolRevision,
                isGoalReached = isGoalReached,
                isHeartbeatEnabled = isHeartbeatEnabled,
                isEffectsActive = isEffectsActive
            )

            Image(
                painter = painterResource(id = R.drawable.img_heart_dark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = GlossyObsidianFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
            )

            if (currentRenderProgress > 0.0001f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    if (currentRenderProgress >= 0.9999f) {
                        drawImage(image = pureHeartBitmap, dstSize = dstSize)
                    } else {
                        maskHolder.syncIfNeeded(heartMap, currentRenderProgress)
                        drawImage(image = maskHolder.imageBitmap, dstSize = dstSize)
                        drawImage(
                            image = pureHeartBitmap,
                            dstSize = dstSize,
                            blendMode = BlendMode.SrcIn
                        )
                    }
                }

                // Delicate crimson/rose living transition sheen strictly on the active melting boundary.
                if (currentRenderProgress < 0.998f) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(2.1f)
                    ) {
                        val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        edgeGlowHolder.syncIfNeeded(heartMap, currentRenderProgress)
                        drawImage(image = edgeGlowHolder.imageBitmap, dstSize = dstSize)
                    }
                }
            }

            // Layer 2.5: Progressive golden liquid membrane locked pixel-exactly inside heart silhouette.
            HeartWaterAuraFront(
                progress = currentRenderProgress,
                heartbeatScale = heartbeatScale,
                heartFraction = 1f,
                verticalOffsetPx = 0f,
                contourProfile = heartContourProfile,
                edgeBitmaps = heartEdgeBitmaps,
                particlePool = particlePool,
                poolRevision = poolRevision,
                isGoalReached = isGoalReached,
                isHeartbeatEnabled = isHeartbeatEnabled,
                isEffectsActive = isEffectsActive
            )
        }

        // Layer 3: C) Subtle Goal Revival aura pulse & drifting pearl-white/crimson particles.
        if (revivalActive && revivalT > 0.001f && revivalT < 0.999f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(9f)
            ) {
                val bounds = HeartVfxConfig.computeHeartBounds(
                    heroWidth = size.width,
                    heroHeight = size.height,
                    heartFraction = animatedHeartFraction,
                    verticalOffsetFraction = animatedOffsetFraction
                )
                val center = Offset(bounds.centerX, bounds.centerY)
                val heartRadius = minOf(bounds.width, bounds.height) * 0.44f

                val glowAlpha = HeartVfxConfig.smoothFadeIn((revivalT / 0.16f).coerceIn(0f, 1f)) *
                    HeartVfxConfig.smoothFadeOut(((revivalT - 0.16f) / 0.84f).coerceIn(0f, 1f))
                if (glowAlpha > 0.005f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                PearlLuminous.copy(alpha = 0.30f * glowAlpha),
                                CrimsonBright.copy(alpha = 0.20f * glowAlpha),
                                Color.Transparent
                            ),
                            center = center,
                            radius = heartRadius * (1.18f + revivalT * 0.58f)
                        ),
                        center = center,
                        radius = heartRadius * (1.18f + revivalT * 0.58f)
                    )

                    // Density-scaled soft pearl-white inner revival ring (2.8–4.0 dp).
                    val ringStroke = (1f - revivalT) * 3.8.dp.toPx()
                    if (ringStroke > 0.5f) {
                        drawCircle(
                            color = PearlLuminous.copy(alpha = 0.65f * glowAlpha),
                            radius = heartRadius * (0.85f + revivalT * 0.68f),
                            center = center,
                            style = Stroke(width = ringStroke)
                        )
                    }

                    // Density-scaled soft crimson outer revival ring.
                    if (revivalT > 0.10f) {
                        val rt = ((revivalT - 0.10f) / 0.90f).coerceIn(0f, 1f)
                        val rStroke = (1f - rt) * 3.0.dp.toPx()
                        val rAlpha = HeartVfxConfig.smoothFadeOut(rt) * 0.48f
                        if (rStroke > 0.5f && rAlpha > 0.005f) {
                            drawCircle(
                                color = CrimsonBright.copy(alpha = rAlpha),
                                radius = heartRadius * (0.80f + rt * 0.86f),
                                center = center,
                                style = Stroke(width = rStroke)
                            )
                        }
                    }

                    // 18 refined pearl-white & crimson radial light streaks + drifting pinpoints (00:07 motif).
                    val pFade = HeartVfxConfig.smoothFadeOut(revivalT)
                    val pRadiusBase = (1f - revivalT * 0.60f) * 3.8.dp.toPx()
                    val streakFade = HeartVfxConfig.smoothFadeOut((revivalT / 0.72f).coerceIn(0f, 1f))
                    if (pFade > 0.005f && pRadiusBase > 0.8f) {
                        revivalParticles.forEach { rp ->
                            val dist = heartRadius * (0.68f + revivalT * 0.78f * rp.radiusScale)
                            val rise = heartRadius * 0.34f * revivalT * rp.riseScale
                            val px = center.x + cos(rp.angleRad) * dist
                            val py = center.y + sin(rp.angleRad) * dist - rise
                            val color = if (rp.isCrimson) CrimsonBright else PearlLuminous
                            if (streakFade > 0.02f) {
                                val tailDist = heartRadius * (0.50f + revivalT * 0.42f * rp.radiusScale)
                                val tx = center.x + cos(rp.angleRad) * tailDist
                                val ty = center.y + sin(rp.angleRad) * tailDist - rise * 0.45f
                                drawLine(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            color.copy(alpha = 0.56f * streakFade)
                                        ),
                                        start = Offset(tx, ty),
                                        end = Offset(px, py)
                                    ),
                                    start = Offset(tx, ty),
                                    end = Offset(px, py),
                                    strokeWidth = 1.6.dp.toPx() * rp.sizeScale,
                                    cap = StrokeCap.Round
                                )
                            }
                            drawCircle(
                                color = color.copy(alpha = 0.90f * pFade),
                                radius = pRadiusBase * rp.sizeScale,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
        }

        // Layer 4: A) Pooled Temporary Drop & Cinematic Impact VFX — permanently mounted above
        // the 3D-rotated heart layer via zIndex(10f) so frame 0 renders immediately with zero mount race!
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .testTag("heart_vfx_canvas")
        ) {
            if (poolRevision < 0 || particlePool.activeCount() == 0) return@Canvas
            val heroW = size.width
            val heroH = size.height
                val bounds = HeartVfxConfig.computeHeartBounds(
                    heroWidth = heroW,
                    heroHeight = heroH,
                    heartFraction = animatedHeartFraction,
                    verticalOffsetFraction = animatedOffsetFraction
                )
                // Density-scaled spherical pearl radius: ~9.5–12.5 dp (20–25 dp diameter on any phone!).
                val beadRadius = (size.minDimension * 0.036f).coerceIn(9.5.dp.toPx(), 12.8.dp.toPx())
                val heartCenter = Offset(bounds.centerX, bounds.centerY)
                var drewAnyInFrame = false
                var sawImpactInFrame = false

                for (slot in particlePool.slots) {
                    if (!slot.active) continue
                    val t = slot.progress.value
                    if (t >= 0.998f) continue
                    drewAnyInFrame = true
                    val timeMs = t * HeartVfxConfig.TOTAL_LIFETIME_MS

                    val start = computeTasbihRingCrownCenter(
                        canvasWidth = heroW,
                        canvasHeight = heroH
                    )
                    val (endX, endY) = bounds.pointAt(slot.targetXNorm, slot.targetYNorm)
                    val end = Offset(endX, endY)
                    val control = Offset(
                        x = (start.x + end.x) * 0.5f + (end.x - start.x) * 0.14f,
                        y = minOf(start.y, end.y) + (end.y - start.y) * 0.22f - heroH * 0.05f
                    )

                    if (timeMs < HeartVfxConfig.IMPACT_MS) {
                        // Stage 1 (0–180ms): crystal droplet swells gently hanging beneath source bead.
                        // Stage 2 (180–350ms): droplet stretches smoothly into a teardrop pulling a thin liquid thread.
                        // Stage 3 (350–680ms): smooth natural gravity fall into contact.
                        val eased = evaluateDescentCurve(timeMs)
                        val chargeT = (timeMs / HeartVfxConfig.CHARGE_END_MS).coerceIn(0f, 1f)
                        val entryFade = HeartVfxConfig.smoothFadeIn((timeMs / 110f).coerceIn(0f, 1f))
                        val trailExitFade = ((HeartVfxConfig.IMPACT_MS - timeMs) / 100f).coerceIn(0f, 1f)

                        val swellScale = when {
                            timeMs <= HeartVfxConfig.CHARGE_END_MS -> {
                                0.78f + 0.24f * sin(chargeT * Math.PI * 0.65).toFloat()
                            }
                            timeMs <= HeartVfxConfig.DETACH_END_MS -> {
                                val rt = HeartVfxConfig.normalizedWindow(
                                    timeMs,
                                    HeartVfxConfig.CHARGE_END_MS,
                                    HeartVfxConfig.DETACH_END_MS
                                )
                                1.02f - 0.06f * rt
                            }
                            else -> 0.96f
                        }
                        val activeRadius = beadRadius * swellScale
                        val pos = bezierPoint(start, control, end, eased)

                        // Delicate hanging liquid filament (like 00:00 and 00:08 of the reference video).
                        val threadStartMs = HeartVfxConfig.CHARGE_END_MS * 0.70f
                        val threadEndMs = HeartVfxConfig.IMPACT_MS * 0.86f
                        if (timeMs in threadStartMs..threadEndMs) {
                            val tetherT = HeartVfxConfig.normalizedWindow(
                                timeMs,
                                threadStartMs,
                                threadEndMs
                            )
                            val tetherAlpha = HeartVfxConfig.smoothFadeOut(tetherT) * 0.52f
                            val tetherW = (1f - tetherT * 0.78f) * beadRadius * 0.30f
                            if (tetherAlpha > 0.01f && tetherW > 0.7f) {
                                drawLine(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFFF5DEAA).copy(alpha = tetherAlpha * 0.52f),
                                            Color(0xFFFFF8E6).copy(alpha = tetherAlpha * 0.88f)
                                        ),
                                        start = start,
                                        end = pos
                                    ),
                                    start = start,
                                    end = pos,
                                    strokeWidth = tetherW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Silky tapered crystal wake ribbon as the teardrop glides downward.
                        if (timeMs > HeartVfxConfig.CHARGE_END_MS * 0.80f) {
                            val trailPath = Path()
                            val trailSteps = 10
                            for (s in trailSteps downTo 0) {
                                val tu = (eased - s * 0.032f).coerceIn(0f, 1f)
                                val tp = bezierPoint(start, control, end, tu)
                                if (s == trailSteps) trailPath.moveTo(tp.x, tp.y) else trailPath.lineTo(tp.x, tp.y)
                            }
                            val tailStart = bezierPoint(start, control, end, (eased - 0.30f).coerceIn(0f, 1f))
                            if (trailExitFade > 0.01f && (pos - tailStart).getDistance() > 2f) {
                                drawPath(
                                    path = trailPath,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFFF5DEAA).copy(alpha = 0.24f * entryFade * trailExitFade),
                                            Color(0xFFFFF8E6).copy(alpha = 0.48f * entryFade * trailExitFade)
                                        ),
                                        start = tailStart,
                                        end = pos
                                    ),
                                    style = Stroke(width = activeRadius * 0.44f, cap = StrokeCap.Round)
                                )
                            }
                        }

                        // Soft subtle atmospheric halo around the water droplet (never a harsh white flash).
                        val haloScale = if (timeMs <= HeartVfxConfig.CHARGE_END_MS) {
                            1.85f + 0.50f * chargeT
                        } else {
                            2.15f
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFF8E6).copy(alpha = 0.38f * entryFade),
                                    Color(0xFFF5DEAA).copy(alpha = 0.20f * eased * entryFade),
                                    Color.Transparent
                                ),
                                center = pos,
                                radius = activeRadius * haloScale
                            ),
                            radius = activeRadius * haloScale,
                            center = pos
                        )

                        // Compute tangent angle so teardrop nose points naturally along its curved glide path.
                        val prevPos = bezierPoint(start, control, end, (eased - 0.04f).coerceIn(0f, 1f))
                        val dx = pos.x - prevPos.x
                        val dy = pos.y - prevPos.y
                        val fallAngleDeg = if (dx * dx + dy * dy > 0.25f) {
                            Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() - 90f
                        } else {
                            0f
                        }
                        // Starts small and rounded, gently stretches as gravity accelerates it into the heart.
                        val stretchRatio = when {
                            timeMs <= HeartVfxConfig.CHARGE_END_MS -> 0.96f + 0.16f * chargeT
                            timeMs <= HeartVfxConfig.DETACH_END_MS -> 1.12f + 0.34f * HeartVfxConfig.normalizedWindow(
                                timeMs, HeartVfxConfig.CHARGE_END_MS, HeartVfxConfig.DETACH_END_MS
                            )
                            else -> 1.46f + 0.24f * HeartVfxConfig.normalizedWindow(
                                timeMs, HeartVfxConfig.DETACH_END_MS, HeartVfxConfig.IMPACT_MS
                            )
                        }

                        rotate(degrees = fallAngleDeg, pivot = pos) {
                            val dropW = activeRadius * 0.90f
                            val bulbY = pos.y + activeRadius * 0.14f
                            val tipY = pos.y - activeRadius * stretchRatio
                            val dropPath = Path().apply {
                                moveTo(pos.x, tipY)
                                cubicTo(
                                    pos.x + dropW * 0.32f, pos.y - activeRadius * 0.55f,
                                    pos.x + dropW * 1.12f, bulbY - activeRadius * 0.10f,
                                    pos.x + dropW * 0.98f, bulbY + activeRadius * 0.32f
                                )
                                cubicTo(
                                    pos.x + dropW * 0.84f, bulbY + activeRadius * 0.98f,
                                    pos.x - dropW * 0.84f, bulbY + activeRadius * 0.98f,
                                    pos.x - dropW * 0.98f, bulbY + activeRadius * 0.32f
                                )
                                cubicTo(
                                    pos.x - dropW * 1.12f, bulbY - activeRadius * 0.10f,
                                    pos.x - dropW * 0.32f, pos.y - activeRadius * 0.55f,
                                    pos.x, tipY
                                )
                                close()
                            }

                            // Subtle translucent drop shadow for depth readability over bright or dark regions.
                            drawPath(
                                path = dropPath,
                                color = Color(0xFF0A0D18).copy(alpha = 0.28f * entryFade),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Translucent crystal water teardrop body with warm pearl bottom refraction.
                            drawPath(
                                path = dropPath,
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.98f * entryFade),
                                        PearlLuminous.copy(alpha = 0.84f * entryFade),
                                        PearlShadow.copy(alpha = 0.52f * entryFade),
                                        Color(0xFFF5DEAA).copy(alpha = (0.34f + 0.28f * eased) * entryFade)
                                    ),
                                    center = Offset(pos.x - dropW * 0.28f, bulbY - activeRadius * 0.18f),
                                    radius = activeRadius * 1.55f
                                )
                            )

                            // Thin crisp glass rim outlining the water droplet.
                            drawPath(
                                path = dropPath,
                                color = Color.White.copy(alpha = 0.92f * entryFade),
                                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Bright specular glint on the curved upper-left belly of the drop.
                            drawCircle(
                                color = Color.White.copy(alpha = 0.98f * entryFade),
                                radius = activeRadius * 0.32f,
                                center = Offset(pos.x - dropW * 0.32f, bulbY - activeRadius * 0.12f)
                            )

                            // Curved lower refraction crescent matching real hanging droplet optics.
                            drawArc(
                                color = Color.White.copy(alpha = 0.88f * entryFade),
                                startAngle = 22f,
                                sweepAngle = 136f,
                                useCenter = false,
                                topLeft = Offset(pos.x - dropW * 0.72f, bulbY - activeRadius * 0.58f),
                                size = Size(dropW * 1.44f, activeRadius * 1.32f),
                                style = Stroke(width = activeRadius * 0.18f, cap = StrokeCap.Round)
                            )
                        }
                    } else {
                        // Strict PROMPT 06.14 boundary rule: once the droplet lands, all golden ripples,
                        // Fresnel rims, and contact splash effects render exclusively inside the heart's
                        // own silhouette-clipped HeartWaterAuraBack/Front layers — zero leakage outside.
                        sawImpactInFrame = true
                    }
                }

                if (drewAnyInFrame && (debugVfxEnabled || onDebugStatusChange != null)) {
                    debugFrameCounter[0]++
                    val shouldReportRender = !debugFlagsReported[0]
                    val shouldReportImpact = sawImpactInFrame && !debugFlagsReported[1]
                    if (shouldReportRender || shouldReportImpact) {
                        if (shouldReportRender) debugFlagsReported[0] = true
                        if (shouldReportImpact) debugFlagsReported[1] = true
                        val framesSnapshot = debugFrameCounter[0]
                        val impactSnapshot = debugFlagsReported[1]
                        effectScope.launch {
                            updateDebug { prev ->
                                prev.copy(
                                    vfxRendering = true,
                                    impactTriggered = prev.impactTriggered || impactSnapshot,
                                    renderedFrames = framesSnapshot
                                )
                            }
                        }
                    }
                }
            }

        val pop = plusOneProgress.value
        if (pop > 0.01f && pop < 0.98f) {
            val fadeOut = HeartVfxConfig.smoothFadeOut(pop)
            val risePx = (-110f * pop).roundToInt()
            Text(
                text = "+1",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = if (isGoalReached) PearlLuminous else EmeraldBright,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(11f)
                    .offset { IntOffset(0, risePx + 18) }
                    .alpha(fadeOut)
                    .scale(0.92f + 0.25f * (1f - pop))
            )
        }

        // Opt-in Debug Visual Mode HUD (strictly hidden unless debugVfxEnabled = true).
        if (debugVfxEnabled) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(20f)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("vfx_debug_hud"),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DebugPhaseLine("Drop Started", debugStatus.dropStarted)
                DebugPhaseLine("Drop In Progress", debugStatus.dropInProgress)
                DebugPhaseLine("Impact Triggered", debugStatus.impactTriggered)
                DebugPhaseLine("VFX Rendering", debugStatus.vfxRendering)
                DebugPhaseLine("VFX Completed", debugStatus.vfxCompleted)
            }
        }
    }
}

@Composable
private fun DebugPhaseLine(label: String, active: Boolean) {
    Text(
        text = "${if (active) "●" else "○"} $label",
        fontSize = 10.sp,
        color = if (active) EmeraldBright else MutedSilver,
        fontFamily = ReadexProFontFamily
    )
}

/**
 * Minimal 5-milestone indicator (0%, 25%, 50%, 75%, 100%) reflecting the current transformation stage.
 */
@Composable
fun HeartStageIndicatorDots(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val thresholds = listOf(0f, 0.25f, 0.50f, 0.75f, 1.0f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        thresholds.forEachIndexed { index, threshold ->
            val reached = progress >= threshold - 0.001f
            val dotColor = when {
                !reached -> MutedSilver.copy(alpha = 0.28f)
                index == 0 -> EmberCrimson
                index == 1 -> Color(0xFFC43B47)
                index == 2 -> HealingRose
                index == 3 -> PureRuby
                else -> SoftMoonGold
            }
            val dotSize = if (reached && progress < (thresholds.getOrNull(index + 1) ?: 2f)) 9.dp else 6.dp
            Surface(
                shape = CircleShape,
                color = dotColor,
                modifier = Modifier.size(dotSize)
            ) {}
        }
    }
}
