package com.example

import com.example.domain.HeartSpotDistributor
import com.example.domain.HeartTransformationMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class HeartTransformationMapTest {

    private val map: HeartTransformationMap by lazy {
        HeartTransformationMap.build(width = 128, height = 128) { _, _, xNorm, yNorm ->
            HeartSpotDistributor.isInsideHeartSilhouette(xNorm, yNorm)
        }
    }

    @Test
    fun allTargetsMatchActualVisibleRedCoverageAtEveryMilestone() {
        val targets = listOf(33, 100, 500, 1000, 10000)
        val milestones = listOf(0f, 0.25f, 0.50f, 0.75f, 0.90f, 0.99f, 1.0f)

        for (target in targets) {
            for (milestone in milestones) {
                val count = (target * milestone).roundToInt().coerceIn(0, target)
                val expectedProgress = HeartTransformationMap.computeProgress(count, target)
                val actualCoverage = map.computeActualRedCoverage(expectedProgress)
                val diff = abs(actualCoverage - expectedProgress)
                assertTrue(
                    "Target=$target count=$count expected=${expectedProgress * 100}% actual=${actualCoverage * 100}% (diff=${diff * 100}%)",
                    diff <= 0.005f
                )
            }
        }
    }

    @Test
    fun singleTapIncrementsAreProportionalAndFinalTapHasNoJump() {
        val cases = listOf(
            33 to (1f / 33f),
            100 to 0.01f,
            500 to 0.002f,
            1000 to 0.001f
        )

        for ((target, expectedStep) in cases) {
            val after1 = map.computeActualRedCoverage(HeartTransformationMap.computeProgress(1, target))
            assertTrue(
                "Target=$target first tap expected=${expectedStep * 100}% actual=${after1 * 100}%",
                abs(after1 - expectedStep) <= 0.003f
            )

            val beforeLast = map.computeActualRedCoverage(HeartTransformationMap.computeProgress(target - 1, target))
            val atLast = map.computeActualRedCoverage(HeartTransformationMap.computeProgress(target, target))
            val lastStep = atLast - beforeLast
            assertEquals("Target=$target must reach 100% at exact goal", 1.0f, atLast, 0.0001f)
            assertTrue(
                "Target=$target final tap jump too large: expected=${expectedStep * 100}% actual=${lastStep * 100}%",
                abs(lastStep - expectedStep) <= 0.004f
            )
        }
    }

    @Test
    fun spatialDistributionCoversAllFourQuadrantsEvenly() {
        val q25 = map.computeQuadrantRedCoverage(0.25f)
        val q50 = map.computeQuadrantRedCoverage(0.50f)

        for (q in 0 until 4) {
            assertTrue("Quadrant $q at 25% should not be empty or saturated: ${q25[q]}", q25[q] in 0.08f..0.48f)
            assertTrue("Quadrant $q at 50% should be balanced: ${q50[q]}", q50[q] in 0.25f..0.75f)
        }
    }

    @Test
    fun targetChangeRecalculatesActualMaskCoverageImmediately() {
        val count = 50
        val maskPixels = IntArray(map.width * map.height)

        fun actualMaskRatio(progress: Float): Float {
            map.fillMaskPixels(progress, maskPixels)
            var sum = 0.0
            for (idx in map.sortedPixelIndices) {
                sum += ((maskPixels[idx] ushr 24) and 0xFF) / 255.0
            }
            return (sum / map.opaquePixelCount.toDouble()).toFloat()
        }

        // 50 / 100 -> 50%
        val p100 = HeartTransformationMap.computeProgress(count, 100)
        assertEquals(0.50f, actualMaskRatio(p100), 0.005f)

        // Change target to 1000 -> 50 / 1000 -> 5%
        val p1000 = HeartTransformationMap.computeProgress(count, 1000)
        assertEquals(0.05f, actualMaskRatio(p1000), 0.005f)

        // Change target to 33 -> 50 / 33 -> clamped 100%
        val p33 = HeartTransformationMap.computeProgress(count, 33)
        assertEquals(1.00f, actualMaskRatio(p33), 0.0001f)
    }

    @Test
    fun pointForProgressAlwaysLiesInsideHeartSilhouette() {
        val samples = listOf(0f, 0.001f, 0.03f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 0.99f, 1.0f)
        for (p in samples) {
            val (x, y) = map.pointForProgress(p)
            assertTrue(
                "pointForProgress($p) = ($x, $y) must lie inside heart silhouette",
                HeartSpotDistributor.isInsideHeartSilhouette(x, y)
            )
        }
    }

    @Test
    fun velvetyEdgeFeatheringAndTransitionGlowStayStrictlyInsideHeart() {
        assertEquals(256, HeartTransformationMap.DEFAULT_SIZE)
        assertTrue("Edge feather band must be soft and velvety", HeartTransformationMap.EDGE_HALF_WIDTH >= 0.02f)

        // Verify mid-band pixel smoothly interpolates (no hard binary step).
        val midAlpha = map.pixelAlpha(rank = 0.40f + HeartTransformationMap.EDGE_HALF_WIDTH * 0.4f, progress = 0.40f)
        assertTrue("Expected soft partial alpha inside edge feather band (got $midAlpha)", midAlpha in 0.15f..0.45f)

        // Verify transition glow is completely empty at 0% and 100%, and strictly inside heart at 30%.
        val glow = IntArray(map.width * map.height)
        map.fillEdgeGlowPixels(0f, glow)
        assertEquals(0, glow.count { it != 0 })
        map.fillEdgeGlowPixels(1f, glow)
        assertEquals(0, glow.count { it != 0 })

        map.fillEdgeGlowPixels(0.30f, glow)
        var glowPixels = 0
        for (i in glow.indices) {
            if (glow[i] != 0) {
                glowPixels++
                assertTrue("Edge glow pixel MUST be inside opaque heart silhouette", map.normalizedRank[i] >= 0f)
            }
        }
        assertTrue("Expected subtle glowing transition band at 30% progress (got $glowPixels px)", glowPixels > 40)
    }

    @Test
    fun coronaryVesselAffinityRevealsMarkedPixelsEarlierWithoutBreakingCoverage() {
        val vesselMap = HeartTransformationMap.build(
            width = 128,
            height = 128,
            vesselAffinity = { _, _, xn, _ -> if (xn in 0.48f..0.52f) 1f else 0f }
        ) { _, _, xNorm, yNorm ->
            HeartSpotDistributor.isInsideHeartSilhouette(xNorm, yNorm)
        }

        // Exact overall red coverage still holds at 25%, 50%, 75%.
        for (p in listOf(0.25f, 0.50f, 0.75f)) {
            assertEquals(p, vesselMap.computeActualRedCoverage(p), 0.005f)
        }

        // High-affinity vessel strip must have lower average rank (reveals earlier) than neighboring tissue.
        var vesselSum = 0.0
        var vesselCount = 0
        var neighborSum = 0.0
        var neighborCount = 0
        for (idx in vesselMap.sortedPixelIndices) {
            val xn = (idx % 128) / 127f
            val r = vesselMap.normalizedRank[idx]
            if (xn in 0.48f..0.52f) {
                vesselSum += r
                vesselCount++
            } else if (xn in 0.38f..0.44f) {
                neighborSum += r
                neighborCount++
            }
        }
        val avgVessel = vesselSum / vesselCount
        val avgNeighbor = neighborSum / neighborCount
        assertTrue(
            "Expected high-affinity vessel strip to reveal earlier (vessel=$avgVessel < neighbor=$avgNeighbor)",
            avgVessel < avgNeighbor
        )
    }
}
