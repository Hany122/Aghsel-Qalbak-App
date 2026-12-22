package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.domain.HeartTransformationMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Strictly Champagne Gold / Warm Pale Gold / Soft Amber / Warm White palette (matches reference images).
// Avoids harsh orange, neon yellow, cyan, or violet.
private val GoldWarmWhite = Color(0xFFFFF8E6)
private val ChampagneGoldLite = Color(0xFFF5DEAA)
private val WarmPaleGold = Color(0xFFEAC77E)
private val TranslucentGold = Color(0xFFDFB969)
private val SoftAmberGlow = Color(0xFFC68F43)
private val DeepAmberEdge = Color(0xFF8C5B23)

internal const val RIPPLE_START_MS = HeartVfxConfig.IMPACT_MS
internal const val RIPPLE_END_MS = 2160f

/**
 * Pixel-exact anatomical heart silhouette mask & distance-field Fresnel glass-water rim bitmaps,
 * computed ONCE from [HeartTransformationMap] via a fast 2-pass chamfer distance transform.
 *
 * Ensures the golden translucent water membranes hug EVERY vessel tube, atrium, and lobe of
 * the real anatomical heart — never a flat geometric circle or detached oval bubble.
 */
class HeartEdgeGlowBitmaps(
    val width: Int,
    val height: Int,
    /** Solid opaque white mask of the exact anatomical heart silhouette (for crisp clipping). */
    val silhouetteMask: ImageBitmap,
    /** Glassy Champagne-Gold -> Soft-Amber inner rim clinging right inside every vessel & lobe. */
    val innerRimBitmap: ImageBitmap,
    /** Soft warm-gold translucent outer wrap spilling gently just outside the anatomical edge. */
    val outerHaloBitmap: ImageBitmap
) {
    companion object {
        private const val SQRT2 = 1.4142135f
        private const val MAX_INNER_DIST = 10.5f
        // Razor-tight outer glass rim clinging strictly to the anatomical edge (never a detached halo).
        private const val MAX_OUTER_DIST = 2.8f

        /**
         * Builds cached edge bitmaps from the opaque pixels (`normalizedRank[idx] >= 0f`) of [map].
         */
        fun fromMap(map: HeartTransformationMap): HeartEdgeGlowBitmaps {
            val w = map.width.coerceAtLeast(1)
            val h = map.height.coerceAtLeast(1)
            val total = w * h

            val insideDist = FloatArray(total)
            val outsideDist = FloatArray(total)
            val maskPixels = IntArray(total)

            for (i in 0 until total) {
                val opaque = map.normalizedRank[i] >= 0f
                insideDist[i] = if (opaque) 99f else 0f
                outsideDist[i] = if (opaque) 0f else 99f
                maskPixels[i] = if (opaque) 0xFFFFFFFF.toInt() else 0
            }

            computeChamferDistance(insideDist, w, h)
            computeChamferDistance(outsideDist, w, h)

            val innerPixels = IntArray(total)
            val outerPixels = IntArray(total)

            for (y in 0 until h) {
                val yn = y.toFloat() / (h - 1).coerceAtLeast(1)
                // Upper vessels & apex slightly boost rim readability to match reference photos.
                val vesselBoost = if (yn < 0.42f) 1.08f else 1.0f
                val rowOff = y * w
                for (x in 0 until w) {
                    val idx = rowOff + x

                    // Inner Fresnel water-film rim right inside the heart outline.
                    val dIn = insideDist[idx]
                    if (dIn > 0f && dIn < MAX_INNER_DIST) {
                        val t = (dIn / MAX_INNER_DIST).coerceIn(0f, 1f)
                        val alphaF = when {
                            dIn <= 1.8f -> 0.96f
                            else -> {
                                val u = 1f - ((dIn - 1.8f) / (MAX_INNER_DIST - 1.8f)).coerceIn(0f, 1f)
                                u * u * (0.78f + 0.22f * u)
                            }
                        } * vesselBoost
                        val alpha = (alphaF.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                        val color = when {
                            t < 0.20f -> lerpRgb(0xFFF8E6, 0xF5DEAA, t / 0.20f)
                            t < 0.52f -> lerpRgb(0xF5DEAA, 0xEAC77E, (t - 0.20f) / 0.32f)
                            else -> lerpRgb(0xEAC77E, 0xC68F43, (t - 0.52f) / 0.48f)
                        }
                        innerPixels[idx] = (alpha shl 24) or color
                    }

                    // Whisper-thin warm-gold outer rim hugging tightly along the exact anatomical edge.
                    val dOut = outsideDist[idx]
                    if (dOut > 0f && dOut < MAX_OUTER_DIST) {
                        val u = (1f - dOut / MAX_OUTER_DIST).coerceIn(0f, 1f)
                        val alphaF = u * u * 0.56f
                        val alpha = (alphaF.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                        val color = if (u > 0.55f) {
                            lerpRgb(0xEAC77E, 0xFFF2CF, (u - 0.55f) / 0.45f)
                        } else {
                            lerpRgb(0x8C5B23, 0xEAC77E, u / 0.55f)
                        }
                        outerPixels[idx] = (alpha shl 24) or color
                    }
                }
            }

            return HeartEdgeGlowBitmaps(
                width = w,
                height = h,
                silhouetteMask = bitmapFromPixels(w, h, maskPixels),
                innerRimBitmap = bitmapFromPixels(w, h, innerPixels),
                outerHaloBitmap = bitmapFromPixels(w, h, outerPixels)
            )
        }

        private fun computeChamferDistance(dist: FloatArray, w: Int, h: Int) {
            // Forward pass (top-left -> bottom-right).
            for (y in 0 until h) {
                val rowOff = y * w
                for (x in 0 until w) {
                    val idx = rowOff + x
                    var d = dist[idx]
                    if (d <= 0f) continue
                    if (x > 0) d = min(d, dist[idx - 1] + 1f)
                    if (y > 0) {
                        val up = idx - w
                        d = min(d, dist[up] + 1f)
                        if (x > 0) d = min(d, dist[up - 1] + SQRT2)
                        if (x < w - 1) d = min(d, dist[up + 1] + SQRT2)
                    }
                    dist[idx] = d
                }
            }
            // Backward pass (bottom-right -> top-left).
            for (y in h - 1 downTo 0) {
                val rowOff = y * w
                for (x in w - 1 downTo 0) {
                    val idx = rowOff + x
                    var d = dist[idx]
                    if (d <= 0f) continue
                    if (x < w - 1) d = min(d, dist[idx + 1] + 1f)
                    if (y < h - 1) {
                        val dn = idx + w
                        d = min(d, dist[dn] + 1f)
                        if (x > 0) d = min(d, dist[dn - 1] + SQRT2)
                        if (x < w - 1) d = min(d, dist[dn + 1] + SQRT2)
                    }
                    dist[idx] = d
                }
            }
        }

        private fun lerpRgb(from: Int, to: Int, t: Float): Int {
            val c = t.coerceIn(0f, 1f)
            val r = (((from ushr 16) and 0xFF) + (((to ushr 16) and 0xFF) - ((from ushr 16) and 0xFF)) * c).roundToInt()
            val g = (((from ushr 8) and 0xFF) + (((to ushr 8) and 0xFF) - ((from ushr 8) and 0xFF)) * c).roundToInt()
            val b = ((from and 0xFF) + ((to and 0xFF) - (from and 0xFF)) * c).roundToInt()
            return (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
        }

        private fun bitmapFromPixels(w: Int, h: Int, pixels: IntArray): ImageBitmap {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, w, 0, 0, w, h)
            return bmp.asImageBitmap()
        }
    }
}

/**
 * Smoothed radial outer contour extracted from the real anatomical heart mask, used for
 * the subtle expanding back liquid-light ribbons wrapping around the left/right flanks & vessels.
 */
class HeartContourProfile(
    val sampleCount: Int,
    val centerXNorm: Float,
    val centerYNorm: Float,
    val radiiNorm: FloatArray
) {
    fun radiusAt(thetaRad: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        var wrapped = thetaRad % twoPi
        if (wrapped < 0f) wrapped += twoPi
        val fIdx = (wrapped / twoPi) * sampleCount
        val i0 = fIdx.toInt() % sampleCount
        val i1 = (i0 + 1) % sampleCount
        val frac = fIdx - fIdx.toInt()
        return radiiNorm[i0] * (1f - frac) + radiiNorm[i1] * frac
    }

    companion object {
        const val DEFAULT_SAMPLES = 96

        fun fromMap(
            map: HeartTransformationMap,
            samples: Int = DEFAULT_SAMPLES
        ): HeartContourProfile {
            if (map.sortedPixelIndices.isEmpty()) return defaultAnatomical(samples)

            val w = map.width
            val h = map.height
            val invW = 1f / (w - 1).coerceAtLeast(1).toFloat()
            val invH = 1f / (h - 1).coerceAtLeast(1).toFloat()

            var sumX = 0.0
            var sumY = 0.0
            for (idx in map.sortedPixelIndices) {
                sumX += (idx % w) * invW
                sumY += (idx / w) * invH
            }
            val cx = (sumX / map.sortedPixelIndices.size).toFloat()
            val cy = (sumY / map.sortedPixelIndices.size).toFloat()

            val raw = FloatArray(samples) { 0f }
            val twoPi = (2.0 * PI).toFloat()
            for (idx in map.sortedPixelIndices) {
                val px = (idx % w) * invW
                val py = (idx / w) * invH
                val dx = px - cx
                val dy = py - cy
                val dist = sqrt(dx * dx + dy * dy)
                var angle = atan2(dy, dx)
                if (angle < 0f) angle += twoPi
                val bin = (((angle / twoPi) * samples).toInt()).coerceIn(0, samples - 1)
                if (dist > raw[bin]) raw[bin] = dist
            }

            for (i in 0 until samples) {
                if (raw[i] <= 0.01f) {
                    var best = 0.30f
                    for (offset in 1 until samples / 2) {
                        val left = raw[(i - offset + samples) % samples]
                        val right = raw[(i + offset) % samples]
                        if (left > 0.01f) {
                            best = left
                            break
                        }
                        if (right > 0.01f) {
                            best = right
                            break
                        }
                    }
                    raw[i] = best
                }
            }

            var current = raw
            repeat(3) {
                val next = FloatArray(samples)
                for (i in 0 until samples) {
                    val m2 = current[(i - 2 + samples) % samples]
                    val m1 = current[(i - 1 + samples) % samples]
                    val c0 = current[i]
                    val p1 = current[(i + 1) % samples]
                    val p2 = current[(i + 2) % samples]
                    next[i] = (m2 + 2f * m1 + 3f * c0 + 2f * p1 + p2) / 9f
                }
                current = next
            }

            return HeartContourProfile(samples, cx, cy, current)
        }

        fun defaultAnatomical(samples: Int = DEFAULT_SAMPLES): HeartContourProfile {
            val radii = FloatArray(samples) { i ->
                val theta = (i.toFloat() / samples) * (2f * PI.toFloat())
                val sinT = sin(theta)
                val cosT = cos(theta)
                val base = 0.31f +
                    (if (sinT < 0f) 0.032f * (-sinT) else -0.025f * sinT) +
                    0.022f * cos(2f * theta) +
                    0.010f * sin(theta * 3f + 0.3f)
                (base + 0.015f * cosT * cosT).coerceIn(0.24f, 0.41f)
            }
            return HeartContourProfile(samples, 0.5f, 0.51f, radii)
        }
    }
}

/**
 * Active post-impact golden layered heart ripple descriptor synced strictly to [HeartDropParticlePool].
 * Zero ripples are returned before impact (`timeMs < IMPACT_MS`), while idle, or after `RIPPLE_END_MS`.
 */
internal data class ActiveWaterRipple(
    val impactAngleRad: Float,
    val impactXNorm: Float,
    val impactYNorm: Float,
    val waveProgress: Float,
    val fadeAlpha: Float,
    val embraceFraction: Float,
    val flowPhaseRad: Float,
    val seed: Int
)

internal fun collectActiveRipples(
    particlePool: HeartDropParticlePool?,
    poolRevision: Int,
    contourProfile: HeartContourProfile,
    outList: MutableList<ActiveWaterRipple>
) {
    outList.clear()
    if (particlePool == null || poolRevision < 0 || particlePool.activeCount() == 0) return
    for (slot in particlePool.slots) {
        if (!slot.active) continue
        val timeMs = slot.progress.value * HeartVfxConfig.TOTAL_LIFETIME_MS
        if (timeMs < RIPPLE_START_MS || timeMs >= RIPPLE_END_MS) continue
        val wt = HeartVfxConfig.normalizedWindow(timeMs, RIPPLE_START_MS, RIPPLE_END_MS)
        // Smooth gentle onset (~148ms of 1480ms) — zero sudden flash at impact.
        val fadeIn = HeartVfxConfig.smoothFadeIn((wt / 0.10f).coerceIn(0f, 1f))
        // Clean silky fade-out (~650ms of 1480ms) as the single expanding wave finishes.
        val fadeOut = HeartVfxConfig.smoothFadeOut(((wt - 0.56f) / 0.44f).coerceIn(0f, 1f))
        val fade = fadeIn * fadeOut
        if (fade <= 0.004f) continue
        val embrace = HeartVfxConfig.smoothFadeIn((wt / 0.48f).coerceIn(0f, 1f))
        val dx = slot.targetXNorm - contourProfile.centerXNorm
        val dy = slot.targetYNorm - contourProfile.centerYNorm
        outList.add(
            ActiveWaterRipple(
                impactAngleRad = atan2(dy, dx),
                impactXNorm = slot.targetXNorm,
                impactYNorm = slot.targetYNorm,
                waveProgress = wt,
                fadeAlpha = fade,
                embraceFraction = embrace,
                flowPhaseRad = wt * 1.8f * PI.toFloat() + slot.slotIndex * 0.85f,
                seed = slot.slotIndex * 37 + 13
            )
        )
    }
}

private fun shortestAngularDistanceRad(a: Float, b: Float): Float {
    var diff = (a - b) % (2f * PI.toFloat())
    if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
    if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
    return diff
}

/**
 * Pure geometry helper computing an organic anatomical-heart-conforming contour path with
 * subtle breathing wave and localized elastic impact bulge (used for outer flank wrap layers).
 */
internal fun buildConformingWaterAuraPath(
    contourProfile: HeartContourProfile,
    heartDrawSizePx: Float,
    containerCenter: Offset,
    marginFraction: Float,
    wavePhaseRad: Float,
    waveAmplitudeFraction: Float,
    pulseExpand: Float,
    phaseTwist: Float = 0f,
    activeRipples: List<ActiveWaterRipple> = emptyList(),
    segments: Int = 96,
    outPath: Path = Path()
): Path {
    outPath.reset()
    val twoPi = (2.0 * PI).toFloat()
    val cx = containerCenter.x + (contourProfile.centerXNorm - 0.5f) * heartDrawSizePx
    val cy = containerCenter.y + (contourProfile.centerYNorm - 0.5f) * heartDrawSizePx

    for (i in 0 until segments) {
        val theta = (i.toFloat() / segments) * twoPi
        val baseRadius = contourProfile.radiusAt(theta) * heartDrawSizePx * pulseExpand
        val baseMargin = heartDrawSizePx * marginFraction
        val calmWave = 0.62f * sin(theta * 4f + wavePhaseRad + phaseTwist) +
            0.38f * cos(theta * 6f - wavePhaseRad * 1.25f + phaseTwist * 0.8f)

        var rippleBulge = 0f
        for (rIdx in activeRipples.indices) {
            val ripple = activeRipples[rIdx]
            val angDist = abs(shortestAngularDistanceRad(theta, ripple.impactAngleRad))
            val waveFrontAng = ripple.waveProgress * PI.toFloat() * 1.15f
            val distFromFront = angDist - waveFrontAng
            val envelope = exp(-(distFromFront * distFromFront) / 0.24f)
            val crest = cos(distFromFront * 6.5f)
            rippleBulge += heartDrawSizePx * 0.036f * ripple.fadeAlpha * envelope * (0.45f + 0.55f * crest)
        }

        val r = (baseRadius + baseMargin) * (1f + waveAmplitudeFraction * calmWave) + rippleBulge
        val px = cx + cos(theta) * r
        val py = cy + sin(theta) * r
        if (i == 0) outPath.moveTo(px, py) else outPath.lineTo(px, py)
    }
    outPath.close()
    return outPath
}

/**
 * Smooth slow-motion radial expansion curve shared identically by the golden wavefront mask
 * and concentric organic membrane shells.
 * Starts right at contact (0.045f of heartDrawSize) and expands smoothly past the opposite side.
 */
internal fun evaluateWavefrontRadiusNorm(waveProgress: Float): Float {
    val t = waveProgress.coerceIn(0f, 1f)
    // Natural, steady single-wave expansion matching the reference video (not sluggish).
    val smooth = t * t * (3f - 2f * t)
    val eased = t * 0.42f + smooth * 0.58f
    return 0.045f + eased * 1.18f
}

/**
 * Builds the progressive radial wavefront [Brush] centered strictly at [impactPt].
 *  - Outside [outerRadiusPx]: mathematically exact [Color.Transparent] (unreached heart regions
 *    remain completely untouched with `alpha = 0`).
 *  - Moving crest near the leading edge illuminates regions ONLY as the wavefront sweeps over them.
 *  - Behind the crest, alpha smoothly recedes back down to transparent so passed areas fade gradually.
 */
private fun buildWavefrontMaskBrush(
    impactPt: Offset,
    heartDrawSize: Float,
    waveProgress: Float,
    masterFade: Float
): Pair<Brush, Float> {
    val t = waveProgress.coerceIn(0f, 1f)
    val frontRadiusNorm = evaluateWavefrontRadiusNorm(t)
    val outerRadiusPx = (heartDrawSize * frontRadiusNorm).coerceAtLeast(4f)
    val bandWidthNorm = 0.26f + 0.22f * t
    val tailZeroFrac = ((frontRadiusNorm - bandWidthNorm) / frontRadiusNorm).coerceIn(0f, 0.72f)
    val innerClearStop = (tailZeroFrac * 0.90f).coerceIn(0.01f, 0.70f)
    val midTailStop = (innerClearStop + (0.86f - innerClearStop) * 0.48f).coerceIn(innerClearStop + 0.02f, 0.85f)

    // Center glows softly right at landing, then clears cleanly so only the single ring travels outward.
    val centerAlpha = HeartVfxConfig.smoothFadeOut(((t - 0.08f) / 0.36f).coerceIn(0f, 1f)) * 0.90f * masterFade
    val tailFloorAlpha = centerAlpha * 0.90f
    val mAlpha = masterFade.coerceIn(0f, 1f)

    val brush = Brush.radialGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = centerAlpha),
            innerClearStop to Color.White.copy(alpha = tailFloorAlpha),
            midTailStop to Color.White.copy(alpha = 0.44f * mAlpha),
            0.86f to Color.White.copy(alpha = mAlpha),
            0.94f to Color.White.copy(alpha = 0.56f * mAlpha),
            1.0f to Color.Transparent
        ),
        center = impactPt,
        radius = outerRadiusPx
    )
    return brush to outerRadiusPx
}

/**
 * Isolates a single ripple strictly inside [heartRect] so applying [BlendMode.DstIn] with that
 * ripple's expanding wavefront mask NEVER leaves pixels outside the rectangle AND never erases
 * other overlapping ripples.
 */
private fun DrawScope.drawIsolatedWavefrontRipple(
    heartRect: Rect,
    layerPaint: Paint,
    impactPt: Offset,
    heartDrawSize: Float,
    waveProgress: Float,
    masterFade: Float,
    content: DrawScope.(outerRadiusPx: Float) -> Unit
) {
    val (maskBrush, outerRadiusPx) = buildWavefrontMaskBrush(
        impactPt = impactPt,
        heartDrawSize = heartDrawSize,
        waveProgress = waveProgress,
        masterFade = masterFade
    )
    val canvas = drawContext.canvas
    canvas.saveLayer(heartRect, layerPaint)
    try {
        content(outerRadiusPx)
        drawRect(
            brush = maskBrush,
            topLeft = Offset(heartRect.left, heartRect.top),
            size = Size(heartRect.width, heartRect.height),
            blendMode = BlendMode.DstIn
        )
    } finally {
        canvas.restore()
    }
}

/**
 * Back depth layer (`zIndex(0.5f)`) of the progressive Champagne-Gold translucent water membrane:
 *  - ZERO pixels drawn before impact (`timeMs < IMPACT_MS`), while idle, or after fade-out.
 *  - Strictly clipped to [heartRect]; renders ONLY the razor-tight anatomical outer contour rim
 *    ([HeartEdgeGlowBitmaps.outerHaloBitmap]) modulated by the traveling wavefront — zero sky glow,
 *    zero detached expanding rings, zero floating outer droplets, zero rectangular artifacts.
 */
@Composable
fun HeartWaterAuraBack(
    progress: Float,
    heartbeatScale: Float,
    heartFraction: Float,
    verticalOffsetPx: Float,
    contourProfile: HeartContourProfile,
    edgeBitmaps: HeartEdgeGlowBitmaps? = null,
    particlePool: HeartDropParticlePool? = null,
    poolRevision: Int = 0,
    isGoalReached: Boolean = false,
    isHeartbeatEnabled: Boolean = true,
    isEffectsActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rippleList = remember { ArrayList<ActiveWaterRipple>(HeartVfxConfig.MAX_ACTIVE_DROPS) }
    val layerPaint = remember { Paint() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(0.5f)
            .graphicsLayer {
                translationY = verticalOffsetPx
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .testTag("heart_water_aura")
    ) {
        if (!isEffectsActive || edgeBitmaps == null) return@Canvas
        collectActiveRipples(particlePool, poolRevision, contourProfile, rippleList)
        // Strict rule: completely invisible before droplet impact and after completion.
        if (rippleList.isEmpty()) return@Canvas

        val heartDrawSize = minOf(size.width, size.height) * heartFraction
        if (heartDrawSize <= 2f) return@Canvas
        val heartLeft = (size.width - heartDrawSize) * 0.5f
        val heartTop = (size.height - heartDrawSize) * 0.5f
        val heartRight = heartLeft + heartDrawSize
        val heartBottom = heartTop + heartDrawSize
        val dstOffset = IntOffset(heartLeft.roundToInt(), heartTop.roundToInt())
        val dstSize = IntSize(heartDrawSize.roundToInt(), heartDrawSize.roundToInt())
        val heartRect = Rect(heartLeft, heartTop, heartRight, heartBottom)

        val goalBoost = if (isGoalReached) 1.06f else 1.0f
        val progressBoost = 0.88f + 0.12f * progress.coerceIn(0f, 1f)

        // Hard clip strictly inside the exact heart bitmap square so no outer rectangular frame can ever leak.
        clipRect(
            left = heartLeft,
            top = heartTop,
            right = heartRight,
            bottom = heartBottom
        ) {
            for (ripple in rippleList) {
                val impactPt = Offset(
                    heartLeft + ripple.impactXNorm * heartDrawSize,
                    heartTop + ripple.impactYNorm * heartDrawSize
                )
                val rippleAlpha = (ripple.fadeAlpha * progressBoost * goalBoost).coerceIn(0f, 1f)
                if (rippleAlpha <= 0.005f) continue

                drawIsolatedWavefrontRipple(
                    heartRect = heartRect,
                    layerPaint = layerPaint,
                    impactPt = impactPt,
                    heartDrawSize = heartDrawSize,
                    waveProgress = ripple.waveProgress,
                    masterFade = rippleAlpha
                ) {
                    // Whisper-thin anatomical contour rim — illuminated ONLY where the wavefront reaches.
                    drawImage(
                        image = edgeBitmaps.outerHaloBitmap,
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        alpha = 0.72f
                    )
                }
            }
        }
    }
}

/**
 * Front depth layer (`zIndex(2.5f)`) rendering the **progressive radial expanding Champagne-Gold
 * liquid membrane strictly inside the anatomical heart silhouette**:
 *  - ZERO pixels rendered before impact, while idle, during droplet descent, or after fade-out.
 *  - Every stroke, wash, Fresnel rim, and contact ripple is bounded inside `clipRect(heartRect)`
 *    AND multiplied by [HeartEdgeGlowBitmaps.silhouetteMask] over that exact same rectangle using
 *    [BlendMode.DstIn] inside an offscreen compositing layer — mathematically eliminating any glow
 *    outside the heart outline and any rectangular/square border artifact on all GPUs.
 */
@Composable
fun HeartWaterAuraFront(
    progress: Float,
    heartbeatScale: Float,
    heartFraction: Float,
    verticalOffsetPx: Float,
    contourProfile: HeartContourProfile,
    edgeBitmaps: HeartEdgeGlowBitmaps? = null,
    particlePool: HeartDropParticlePool? = null,
    poolRevision: Int = 0,
    isGoalReached: Boolean = false,
    isHeartbeatEnabled: Boolean = true,
    isEffectsActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rippleList = remember { ArrayList<ActiveWaterRipple>(HeartVfxConfig.MAX_ACTIVE_DROPS) }
    val shellPath = remember { Path() }
    val layerPaint = remember { Paint() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(2.5f)
            .graphicsLayer {
                translationY = verticalOffsetPx
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .testTag("heart_water_aura_front")
    ) {
        if (!isEffectsActive) return@Canvas
        collectActiveRipples(particlePool, poolRevision, contourProfile, rippleList)
        // Strict rule: zero front membranes unless a real droplet impact is active.
        if (rippleList.isEmpty()) return@Canvas

        val heartDrawSize = minOf(size.width, size.height) * heartFraction
        if (heartDrawSize <= 2f) return@Canvas
        val heartLeft = (size.width - heartDrawSize) * 0.5f
        val heartTop = (size.height - heartDrawSize) * 0.5f
        val heartRight = heartLeft + heartDrawSize
        val heartBottom = heartTop + heartDrawSize
        val dstOffset = IntOffset(heartLeft.roundToInt(), heartTop.roundToInt())
        val dstSize = IntSize(heartDrawSize.roundToInt(), heartDrawSize.roundToInt())
        val heartRect = Rect(heartLeft, heartTop, heartRight, heartBottom)

        val goalBoost = if (isGoalReached) 1.08f else 1.0f
        val progressBoost = 0.88f + 0.12f * progress.coerceIn(0f, 1f)
        val strokeUnit = 1.dp.toPx()
        val pulseExpand = 1f + if (isHeartbeatEnabled) (heartbeatScale - 1f) * 0.08f else 0f

        // Hard clip strictly inside heartRect BEFORE any ripple compositing or DstIn mask pass.
        // Because silhouetteMask fills the exact same heartRect, NO pixel outside the heart outline
        // can ever remain opaque, and NO rectangular edge can ever form on any GPU.
        clipRect(
            left = heartLeft,
            top = heartTop,
            right = heartRight,
            bottom = heartBottom
        ) {
            for (ripple in rippleList) {
                val impactPt = Offset(
                    heartLeft + ripple.impactXNorm * heartDrawSize,
                    heartTop + ripple.impactYNorm * heartDrawSize
                )
                val rippleAlpha = (ripple.fadeAlpha * progressBoost * goalBoost).coerceIn(0f, 1f)
                if (rippleAlpha <= 0.005f) continue

                drawIsolatedWavefrontRipple(
                    heartRect = heartRect,
                    layerPaint = layerPaint,
                    impactPt = impactPt,
                    heartDrawSize = heartDrawSize,
                    waveProgress = ripple.waveProgress,
                    masterFade = rippleAlpha
                ) { outerRadiusPx ->
                    // 1. Pixel-exact golden translucent Fresnel rim — strictly illuminated only where wavefront reaches.
                    if (edgeBitmaps != null) {
                        drawImage(
                            image = edgeBitmaps.innerRimBitmap,
                            dstOffset = dstOffset,
                            dstSize = dstSize,
                            alpha = 0.90f
                        )
                    }

                    // 2. Soft translucent expanding golden liquid-film wash following the moving wavefront.
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.52f to SoftAmberGlow.copy(alpha = 0.10f),
                                0.78f to TranslucentGold.copy(alpha = 0.24f),
                                0.90f to ChampagneGoldLite.copy(alpha = 0.36f),
                                1.0f to Color.Transparent
                            ),
                            center = impactPt,
                            radius = outerRadiusPx
                        ),
                        radius = outerRadiusPx,
                        center = impactPt
                    )

                    // 3. SINGLE smooth expanding golden wavefront ring emerging from impactPt
                    //    (matches reference video: one expanding ring gliding across the heart, no multiple circles).
                    val singleShellR = outerRadiusPx * 0.91f
                    if (singleShellR >= heartDrawSize * 0.025f) {
                        drawOrganicWavefrontShell(
                            impactPt = impactPt,
                            shellRadiusPx = singleShellR * pulseExpand,
                            heartDrawSize = heartDrawSize,
                            layerIndex = 0,
                            layerWeight = 1.0f,
                            phase = ripple.flowPhaseRad,
                            strokeUnit = strokeUnit,
                            shellPath = shellPath
                        )
                    }
                }

                // 4. Soft liquid surface cushion glow right under the landing droplet (NO extra stroke ring,
                //    so the user sees a single expanding golden circle rather than doubled concentric rings).
                if (ripple.waveProgress < 0.28f) {
                    val cT = (ripple.waveProgress / 0.28f).coerceIn(0f, 1f)
                    val cFade = HeartVfxConfig.smoothFadeIn((cT / 0.20f).coerceIn(0f, 1f)) *
                        HeartVfxConfig.smoothFadeOut(((cT - 0.18f) / 0.82f).coerceIn(0f, 1f)) *
                        rippleAlpha
                    if (cFade > 0.015f) {
                        val dropUnit = (heartDrawSize * 0.042f).coerceAtLeast(4f * strokeUnit)
                        val domeRadius = dropUnit * (1.20f + cT * 1.90f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to GoldWarmWhite.copy(alpha = 0.44f * cFade),
                                    0.38f to ChampagneGoldLite.copy(alpha = 0.26f * cFade),
                                    0.72f to WarmPaleGold.copy(alpha = 0.10f * cFade),
                                    1.0f to Color.Transparent
                                ),
                                center = impactPt,
                                radius = domeRadius
                            ),
                            radius = domeRadius,
                            center = impactPt
                        )
                    }
                }
            }

            // Final pixel-exact anatomical silhouette mask over the EXACT same clipped heartRect.
            if (edgeBitmaps != null) {
                drawImage(
                    image = edgeBitmaps.silhouetteMask,
                    dstOffset = dstOffset,
                    dstSize = dstSize,
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }
}

/**
 * Draws a single curved, organic translucent Champagne-Gold water-membrane wavefront shell
 * expanding radially from [impactPt]. Uses subtle low-frequency harmonics so the moving ring
 * bends naturally across rounded anatomical contours rather than looking like a rigid compass circle.
 */
private fun DrawScope.drawOrganicWavefrontShell(
    impactPt: Offset,
    shellRadiusPx: Float,
    heartDrawSize: Float,
    layerIndex: Int,
    layerWeight: Float,
    phase: Float,
    strokeUnit: Float,
    shellPath: Path
) {
    shellPath.reset()
    val segments = 96
    val twoPi = (2.0 * PI).toFloat()
    // Ramp wobble smoothly from EXACTLY 0 at small impact radii so waves begin purely
    // circular/elliptical and never form 3-lobed triangular pinch shapes near impact.
    val radiusRamp = ((shellRadiusPx - heartDrawSize * 0.09f) / (heartDrawSize * 0.26f)).coerceIn(0f, 0.85f)
    val wobbleAmp = heartDrawSize * (0.0085f + layerIndex * 0.002f) * radiusRamp
    val twist = layerIndex * 1.15f

    for (i in 0 until segments) {
        val theta = (i.toFloat() / segments) * twoPi
        // Even harmonics (2θ, 4θ) produce smooth rounded organic ovals — never a 3-cornered triangle.
        val wave = 0.56f * sin(theta * 2f + phase + twist) +
            0.22f * cos(theta * 4f - phase * 0.7f + twist * 0.65f)
        // Slight vertical-oval convexity matching the curved anatomical surface.
        val r = (shellRadiusPx + wobbleAmp * wave).coerceAtLeast(2f)
        val px = impactPt.x + cos(theta) * r * 1.04f
        val py = impactPt.y + sin(theta) * r * 0.94f
        if (i == 0) shellPath.moveTo(px, py) else shellPath.lineTo(px, py)
    }
    shellPath.close()

    // Wide soft warm-amber outer meniscus bloom.
    drawPath(
        path = shellPath,
        color = SoftAmberGlow.copy(alpha = 0.28f * layerWeight),
        style = Stroke(
            width = (6.8f - layerIndex * 0.8f).coerceAtLeast(2.8f) * strokeUnit,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // Translucent Champagne-Gold mid crest.
    drawPath(
        path = shellPath,
        color = WarmPaleGold.copy(alpha = 0.58f * layerWeight),
        style = Stroke(
            width = (2.9f - layerIndex * 0.35f).coerceAtLeast(1.3f) * strokeUnit,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // Delicate warm-white specular water-rim highlight matching the translucent golden film look.
    drawPath(
        path = shellPath,
        color = GoldWarmWhite.copy(alpha = 0.82f * layerWeight),
        style = Stroke(
            width = (1.3f - layerIndex * 0.14f).coerceAtLeast(0.75f) * strokeUnit,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
