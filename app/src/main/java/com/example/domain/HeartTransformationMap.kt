package com.example.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic, pixel-exact organic heart transformation field.
 *
 * Every visible pixel inside the anatomical heart silhouette receives a unique quantile rank
 * in `[0f, 1f]` derived from a video-faithful multi-layer organic perfusion pattern:
 *  - Coherent organic tissue islands (10 balanced regions across all chambers) so restoration
 *    grows as unified expanding pools rather than scattered confetti dots.
 *  - Gentle superior-arch lead so the upper aortic arch & main vessels start awakening first,
 *    while preserving balanced coverage across all four heart quadrants.
 *  - Optional coronary-vessel affinity field extracted directly from `img_heart_pure` so real
 *    arteries & raised veins softly regain living red color ahead of surrounding myocardium.
 *  - Smooth multi-frequency harmonic domain warping + velvety feathered boundary ramp so the
 *    black-to-red transition feels organic, soft, and tissue-bound with zero sharp/triangular cuts.
 *  - Exact quantile sorting over ONLY opaque heart pixels guaranteeing integrated visible red
 *    coverage equals `progress * 100%` for ANY target (33, 100, 1,000, 1,000,000,000,000+).
 */
class HeartTransformationMap private constructor(
    val width: Int,
    val height: Int,
    /** Normalized rank in [0f, 1f] for opaque heart pixels; -1f for transparent exterior pixels. */
    val normalizedRank: FloatArray,
    /** Indices into [normalizedRank] sorted ascending by rank (length == opaquePixelCount). */
    val sortedPixelIndices: IntArray
) {
    val opaquePixelCount: Int
        get() = sortedPixelIndices.size

    /**
     * Computes the exact velvety soft-edge alpha `[0f, 1f]` for a pixel with [rank] at [progress].
     * Uses a symmetric linear ramp whose half-width collapses smoothly near `0` and `1` so the
     * total integrated red area equals `progress * 100%` across the entire `[0, 1]` range.
     */
    fun pixelAlpha(rank: Float, progress: Float): Float {
        if (rank < 0f) return 0f
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0f) return 0f
        if (p >= 1f) return 1f
        val halfWidth = minOf(EDGE_HALF_WIDTH, p, 1f - p)
        if (halfWidth <= 0.0001f) {
            return if (rank <= p) 1f else 0f
        }
        return ((p - rank) / (2f * halfWidth) + 0.5f).coerceIn(0f, 1f)
    }

    /**
     * Writes an ARGB_8888 white alpha mask into [outPixels] (must have length `width * height`)
     * representing the exact velvety red coverage for [progress].
     */
    fun fillMaskPixels(progress: Float, outPixels: IntArray) {
        val p = progress.coerceIn(0f, 1f)
        outPixels.fill(0)
        if (p <= 0f) return
        if (p >= 1f) {
            for (i in sortedPixelIndices.indices) {
                outPixels[sortedPixelIndices[i]] = WHITE_OPAQUE
            }
            return
        }

        val halfWidth = minOf(EDGE_HALF_WIDTH, p, 1f - p)
        val fullCutoff = p - halfWidth
        val zeroCutoff = p + halfWidth
        val invBand = if (halfWidth > 0.0001f) 1f / (2f * halfWidth) else 0f

        for (i in sortedPixelIndices.indices) {
            val idx = sortedPixelIndices[i]
            val rank = normalizedRank[idx]
            val alphaInt = when {
                rank <= fullCutoff -> 255
                rank >= zeroCutoff -> break // sorted ascending: all remaining pixels are 0!
                halfWidth <= 0.0001f -> if (rank <= p) 255 else break
                else -> (((p - rank) * invBand + 0.5f).coerceIn(0f, 1f) * 255f + 0.5f).toInt()
            }
            if (alphaInt > 0) {
                outPixels[idx] = (alphaInt shl 24) or 0x00FFFFFF
            }
        }
    }

    /**
     * Writes a delicate, translucent crimson/rose transition sheen strictly along the live melting
     * boundary (`|rank - progress| <= edgeBand`) inside opaque heart pixels only.
     * Completely empty (`0`) when `progress <= 0f` or `progress >= 1f` so untouched/completed
     * hearts remain pure.
     */
    fun fillEdgeGlowPixels(progress: Float, outPixels: IntArray) {
        val p = progress.coerceIn(0f, 1f)
        outPixels.fill(0)
        if (p <= 0.002f || p >= 0.998f) return

        // Fade glow cleanly to 0 right at the endpoints (no abrupt pop-in or lingering rim).
        val endpointFade = (minOf(p, 1f - p) / 0.08f).coerceIn(0f, 1f)
        val halfBand = minOf(GLOW_HALF_BAND, p, 1f - p)
        if (halfBand <= 0.0005f) return
        val startRank = p - halfBand
        val endRank = p + halfBand
        val invHalf = 1f / halfBand

        // Binary search to jump directly to startRank inside sortedPixelIndices (fast O(log N + band)).
        var lo = 0
        var hi = sortedPixelIndices.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (normalizedRank[sortedPixelIndices[mid]] < startRank) lo = mid + 1 else hi = mid
        }

        for (i in lo until sortedPixelIndices.size) {
            val idx = sortedPixelIndices[i]
            val rank = normalizedRank[idx]
            if (rank > endRank) break
            val distNorm = abs(rank - p) * invHalf
            // Smooth bell curve peaking right on the active black-to-red boundary — delicate & translucent.
            val bell = (1f - distNorm) * (1f - distNorm)
            val alphaF = bell * 0.26f * endpointFade
            val alphaInt = (alphaF * 255f + 0.5f).toInt().coerceIn(0, 255)
            if (alphaInt > 0) {
                // Whisper-thin deep crimson blending delicately toward soft rose at the melting front.
                val core = (1f - distNorm).coerceIn(0f, 1f)
                val r = (0xB8 + (0xF2 - 0xB8) * core * 0.45f).toInt().coerceIn(0, 255)
                val g = (0x16 + (0x4C - 0x16) * core * 0.60f).toInt().coerceIn(0, 255)
                val b = (0x26 + (0x5A - 0x26) * core * 0.52f).toInt().coerceIn(0, 255)
                outPixels[idx] = (alphaInt shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }

    /**
     * Returns the exact normalized `(xNorm, yNorm)` coordinate inside the heart silhouette
     * corresponding to the tissue patch revealed at [progress].
     */
    fun pointForProgress(progress: Float): Pair<Float, Float> {
        if (sortedPixelIndices.isEmpty()) return 0.5f to 0.5f
        val p = progress.coerceIn(0f, 1f)
        val rankIdx = ((p * (sortedPixelIndices.size - 1)).toInt())
            .coerceIn(0, sortedPixelIndices.lastIndex)
        val pixelIndex = sortedPixelIndices[rankIdx]
        val x = (pixelIndex % width) / (width - 1).coerceAtLeast(1).toFloat()
        val y = (pixelIndex / width) / (height - 1).coerceAtLeast(1).toFloat()
        return x to y
    }

    /**
     * Computes exact actual visible red coverage fraction `[0f, 1f]` over all opaque heart pixels.
     */
    fun computeActualRedCoverage(progress: Float): Float {
        if (sortedPixelIndices.isEmpty()) return 0f
        var sum = 0.0
        for (i in sortedPixelIndices.indices) {
            sum += pixelAlpha(normalizedRank[sortedPixelIndices[i]], progress)
        }
        return (sum / sortedPixelIndices.size.toDouble()).toFloat()
    }

    /**
     * Computes red coverage fraction inside each of the 4 quadrants around the heart centroid,
     * confirming spatially balanced transformation rather than clustering in one region.
     */
    fun computeQuadrantRedCoverage(progress: Float): FloatArray {
        if (sortedPixelIndices.isEmpty()) return floatArrayOf(0f, 0f, 0f, 0f)
        var cx = 0.0
        var cy = 0.0
        for (idx in sortedPixelIndices) {
            cx += idx % width
            cy += idx / width
        }
        cx /= sortedPixelIndices.size
        cy /= sortedPixelIndices.size

        val sums = DoubleArray(4)
        val counts = IntArray(4)
        for (idx in sortedPixelIndices) {
            val x = idx % width
            val y = idx / width
            val q = (if (y >= cy) 2 else 0) + (if (x >= cx) 1 else 0)
            sums[q] += pixelAlpha(normalizedRank[idx], progress)
            counts[q]++
        }
        return FloatArray(4) { q ->
            if (counts[q] == 0) 0f else (sums[q] / counts[q]).toFloat()
        }
    }

    companion object {
        const val DEFAULT_SIZE = 256
        // Extra-velvety dissolving tissue border (symmetric ramp preserves exact integrated progress).
        internal const val EDGE_HALF_WIDTH = 0.030f
        // Whisper-thin crimson sheen straddling only the live melting edge (never a hard outline).
        private const val GLOW_HALF_BAND = 0.026f
        private const val WHITE_OPAQUE = 0xFFFFFFFF.toInt()

        // 8 coherent organic anatomical clusters inspired by the reference video:
        // Aortic arch crown & superior vessels emerge subtly first; balanced lower pools merge smoothly.
        private val COHERENT_SEEDS = arrayOf(
            // (xNorm, yNorm, phaseBias)
            floatArrayOf(0.49f, 0.23f, 0.00f), // Aortic arch crown (leads gently)
            floatArrayOf(0.61f, 0.36f, 0.14f), // Superior right pulmonary / coronary root
            floatArrayOf(0.36f, 0.44f, 0.17f), // Left atrium & upper coronary curve
            floatArrayOf(0.57f, 0.52f, 0.15f), // Right ventricular anterior wall
            floatArrayOf(0.41f, 0.60f, 0.13f), // Left mid myocardium pool
            floatArrayOf(0.64f, 0.67f, 0.22f), // Lower right flank pool
            floatArrayOf(0.38f, 0.73f, 0.24f), // Lower left wall pool
            floatArrayOf(0.53f, 0.76f, 0.20f)  // Apex-side lower pool
        )

        /**
         * Builds a deterministic [HeartTransformationMap] directly from an opaque pixel predicate.
         * Optionally accepts [vesselAffinity] returning `[0f, 1f]` per pixel (higher values reveal
         * earlier so real coronary arteries & glossy vessels regain living red color first).
         */
        fun build(
            width: Int = DEFAULT_SIZE,
            height: Int = DEFAULT_SIZE,
            vesselAffinity: ((x: Int, y: Int, xNorm: Float, yNorm: Float) -> Float)? = null,
            isHeartPixel: (x: Int, y: Int, xNorm: Float, yNorm: Float) -> Boolean
        ): HeartTransformationMap {
            val total = width * height
            val opaqueList = ArrayList<Int>(total / 3)
            val scores = FloatArray(total)

            val invW = 1f / (width - 1).coerceAtLeast(1).toFloat()
            val invH = 1f / (height - 1).coerceAtLeast(1).toFloat()
            for (y in 0 until height) {
                val yn = y * invH
                val rowOff = y * width
                for (x in 0 until width) {
                    val xn = x * invW
                    if (isHeartPixel(x, y, xn, yn)) {
                        opaqueList.add(rowOff + x)
                    }
                }
            }

            if (opaqueList.isEmpty()) {
                return HeartTransformationMap(width, height, FloatArray(total) { -1f }, IntArray(0))
            }

            val seedCount = COHERENT_SEEDS.size
            // Compute smooth organic tissue perfusion field combining:
            //  1. Coherent soft-growing tissue islands (closest warped seed with subtle edge wobble)
            //  2. Gentle superior-arch lead (crown restores ahead of lower body without starving lower quadrants)
            //  3. Real coronary-vessel affinity (when provided from img_heart_pure.png)
            for (idx in opaqueList) {
                val x = idx % width
                val y = idx / width
                val xn = x * invW
                val yn = y * invH

                // Two smooth harmonic warp octaves give organic flowing tissue borders (no sharp lines/triangles).
                val wx = xn +
                    0.026f * sin(yn * 21f + xn * 9f) +
                    0.011f * cos(yn * 43f - xn * 31f)
                val wy = yn +
                    0.024f * cos(xn * 19f - yn * 11f) +
                    0.011f * sin(xn * 39f + yn * 35f)

                var bestWeighted = Float.MAX_VALUE
                var bestDist = Float.MAX_VALUE
                var bestSeed = 0
                for (s in 0 until seedCount) {
                    val seed = COHERENT_SEEDS[s]
                    val dx = wx - seed[0]
                    val dy = wy - seed[1]
                    val dist = sqrt(dx * dx + dy * dy)
                    // Smooth organic growth score: island phase lead + local radial expansion.
                    val weighted = seed[2] * 0.42f + dist * 1.15f
                    if (weighted < bestWeighted) {
                        bestWeighted = weighted
                        bestDist = dist
                        bestSeed = s
                    }
                }

                val seed = COHERENT_SEEDS[bestSeed]
                val angle = atan2((wy - seed[1]).toDouble(), (wx - seed[0]).toDouble()).toFloat()
                // Smooth even-harmonic organic petal contour (zero sharp triangular pinch).
                val organicEdge = 0.016f * sin(angle * 2f + bestSeed * 1.7f) +
                    0.009f * cos(angle * 4f - bestSeed * 2.3f)

                // Moderate superior-arch bias so upper vessels lead softly while all 4 quadrants stay balanced.
                val archLead = (yn * 0.032f).coerceIn(0f, 0.032f)

                // Real coronary vessel/ridge preference (0 when no bitmap affinity is passed).
                val vesselBoost = vesselAffinity?.invoke(x, y, xn, yn)?.coerceIn(0f, 1f) ?: 0f

                // Delicate tissue micro-grain prevents sterile geometric rings inside expanding islands.
                val fineGrain = 0.020f * (sin(xn * 37f + yn * 25f) * cos(yn * 33f - xn * 21f))

                scores[idx] = bestWeighted + organicEdge + archLead + fineGrain - vesselBoost * 0.17f +
                    (bestDist * 0.05f)
            }

            // Sort opaque pixel indices ascending by score using primitive index quicksort (zero boxing).
            val sorted = opaqueList.toIntArray()
            quickSortByScore(sorted, scores, 0, sorted.lastIndex)

            val ranks = FloatArray(total) { -1f }
            val denom = (sorted.size - 1).coerceAtLeast(1).toFloat()
            for (i in sorted.indices) {
                ranks[sorted[i]] = i / denom
            }

            return HeartTransformationMap(width, height, ranks, sorted)
        }

        private fun quickSortByScore(arr: IntArray, scores: FloatArray, lowInit: Int, highInit: Int) {
            if (lowInit >= highInit) return
            val stackLow = IntArray(64)
            val stackHigh = IntArray(64)
            var top = 0
            stackLow[top] = lowInit
            stackHigh[top] = highInit
            top++

            while (top > 0) {
                top--
                var lo = stackLow[top]
                var hi = stackHigh[top]
                while (lo < hi) {
                    val mid = (lo + hi) ushr 1
                    val pivotIdx = arr[mid]
                    val pivotScore = scores[pivotIdx]
                    var i = lo
                    var j = hi
                    while (i <= j) {
                        while (scores[arr[i]] < pivotScore || (scores[arr[i]] == pivotScore && arr[i] < pivotIdx)) i++
                        while (scores[arr[j]] > pivotScore || (scores[arr[j]] == pivotScore && arr[j] > pivotIdx)) j--
                        if (i <= j) {
                            val tmp = arr[i]
                            arr[i] = arr[j]
                            arr[j] = tmp
                            i++
                            j--
                        }
                    }
                    // Push larger partition onto stack, loop on smaller partition (O(log N) stack guaranteed).
                    if (j - lo < hi - i) {
                        if (i < hi) {
                            stackLow[top] = i
                            stackHigh[top] = hi
                            top++
                        }
                        hi = j
                    } else {
                        if (lo < j) {
                            stackLow[top] = lo
                            stackHigh[top] = j
                            top++
                        }
                        lo = i
                    }
                }
            }
        }

        /**
         * Helper returning the exact target-based progress clamped to `[0f, 1f]`.
         */
        fun computeProgress(currentCount: Int, targetCount: Int): Float {
            val safeTarget = targetCount.coerceAtLeast(1)
            return (currentCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        }

        /**
         * Helper returning rounded display percentage in `[0, 100]` for a count and target.
         */
        fun computeRedCoveragePercent(currentCount: Int, targetCount: Int): Float =
            computeProgress(currentCount, targetCount) * 100f

        /**
         * Maps any tap index `k` of `target` to a deterministic well-spaced pearl bead index `[0, 12]`.
         */
        fun beadIndexForTap(tapIndex: Int): Int = floor(tapIndex.toDouble()).toInt().mod(13)
    }
}
