package com.example

import com.example.domain.HeartPosition
import com.example.ui.components.HeartDropParticlePool
import com.example.ui.components.HeartVfxConfig
import com.example.ui.components.RevivalParticle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartImpactVfxTest {

    @Test
    fun particlePoolBoundsCapacityAndEvictsOldestUnderRapidTaps() {
        val pool = HeartDropParticlePool(capacity = HeartVfxConfig.MAX_ACTIVE_DROPS)
        assertEquals(6, pool.capacity)
        assertEquals(0, pool.activeCount())

        // Fill pool to capacity — zero evictions expected.
        for (id in 1L..6L) {
            val (slot, evicted) = pool.acquire(
                eventId = id,
                sourceBeadIndex = (id % 13).toInt(),
                targetXNorm = 0.5f,
                targetYNorm = 0.5f,
                seed = id.toInt() * 31
            )
            assertTrue(slot.active)
            assertEquals(id, slot.eventId)
            assertNull(evicted)
        }
        assertEquals(6, pool.activeCount())

        // Fire rapid taps 7..15 — oldest active event must be evicted each time, capping at 6.
        for (id in 7L..15L) {
            val (slot, evicted) = pool.acquire(
                eventId = id,
                sourceBeadIndex = (id % 13).toInt(),
                targetXNorm = 0.45f,
                targetYNorm = 0.55f,
                seed = id.toInt() * 17
            )
            assertNotNull(evicted)
            assertEquals(id - 6L, evicted)
            assertEquals(id, slot.eventId)
            assertEquals(6, pool.activeCount())
        }

        // Remaining active event IDs must strictly be 10..15.
        val activeIds = pool.slots.filter { it.active }.map { it.eventId }.sorted()
        assertEquals(listOf(10L, 11L, 12L, 13L, 14L, 15L), activeIds)
    }

    @Test
    fun particlePoolReleaseIfMatchesIsIdempotentAndReleaseAllClearsEverySlot() {
        val pool = HeartDropParticlePool()
        val (slot1, _) = pool.acquire(100L, 2, 0.4f, 0.4f, 11)
        val (slot2, _) = pool.acquire(101L, 5, 0.6f, 0.5f, 22)
        assertEquals(2, pool.activeCount())

        // Stale eventId must NOT release a recycled/active slot.
        pool.releaseIfMatches(slot1, eventId = 99L)
        assertEquals(2, pool.activeCount())

        // Matching eventId releases cleanly, repeated calls remain safe.
        pool.releaseIfMatches(slot1, eventId = 100L)
        pool.releaseIfMatches(slot1, eventId = 100L)
        assertEquals(1, pool.activeCount())
        assertTrue(slot2.active)

        pool.releaseAll()
        assertEquals(0, pool.activeCount())
    }

    @Test
    fun vfxTimelineWindowsAndSmoothCurvesAreOrderedAndFadeCleanly() {
        assertTrue(0f < HeartVfxConfig.CHARGE_END_MS)
        assertEquals(180f, HeartVfxConfig.CHARGE_END_MS, 0.001f)
        assertEquals(350f, HeartVfxConfig.DETACH_END_MS, 0.001f)
        assertEquals(680f, HeartVfxConfig.IMPACT_MS, 0.001f)
        assertTrue(HeartVfxConfig.IMPACT_MS < HeartVfxConfig.FLASH_END_MS)
        assertTrue(HeartVfxConfig.SHOCKWAVE_START_MS < HeartVfxConfig.SHOCKWAVE_END_MS)
        assertTrue(HeartVfxConfig.ECHO_WAVE_START_MS < HeartVfxConfig.ECHO_WAVE_END_MS)
        assertTrue(HeartVfxConfig.SPLASH_START_MS < HeartVfxConfig.SPLASH_END_MS)
        assertTrue(HeartVfxConfig.RED_RIPPLE_START_MS < HeartVfxConfig.RED_RIPPLE_END_MS)
        assertTrue(HeartVfxConfig.MICRO_START_MS < HeartVfxConfig.MICRO_END_MS)
        assertTrue(HeartVfxConfig.MICRO_END_MS <= HeartVfxConfig.TOTAL_LIFETIME_MS.toFloat())
        assertEquals(2260, HeartVfxConfig.TOTAL_LIFETIME_MS)
        assertTrue(
            "Post-impact lifetime must be natural and crisp (not sluggish)",
            (HeartVfxConfig.TOTAL_LIFETIME_MS - HeartVfxConfig.IMPACT_MS) in 1400f..1900f
        )

        // Smooth fade curves hit exact 0 and 1 endpoints.
        assertEquals(0f, HeartVfxConfig.smoothFadeIn(0f), 0.0001f)
        assertEquals(1f, HeartVfxConfig.smoothFadeIn(1f), 0.0001f)
        assertEquals(1f, HeartVfxConfig.smoothFadeOut(0f), 0.0001f)
        assertEquals(0f, HeartVfxConfig.smoothFadeOut(1f), 0.0001f)
        assertEquals(0f, HeartVfxConfig.normalizedWindow(200f, 450f, 750f), 0.0001f)
        assertEquals(0.5f, HeartVfxConfig.normalizedWindow(600f, 450f, 750f), 0.0001f)
        assertEquals(1f, HeartVfxConfig.normalizedWindow(900f, 450f, 750f), 0.0001f)
    }

    @Test
    fun computeHeartBoundsTracksScaleAndPositionAccurately() {
        val heroW = 400f
        val heroH = 500f
        val baseFraction = 0.56f

        for (scale in listOf(0.70f, 1.20f, 1.80f)) {
            val fraction = (baseFraction * scale).coerceAtMost(0.88f)
            val centerBounds = HeartVfxConfig.computeHeartBounds(
                heroWidth = heroW,
                heroHeight = heroH,
                heartFraction = fraction,
                verticalOffsetFraction = HeartPosition.CENTER.verticalOffsetFraction
            )
            assertEquals(heroW * fraction, centerBounds.width, 0.01f)
            assertEquals(heroH * fraction, centerBounds.height, 0.01f)
            val (px, py) = centerBounds.pointAt(0.5f, 0.5f)
            assertEquals(centerBounds.centerX, px, 0.01f)
            assertEquals(centerBounds.centerY, py, 0.01f)

            val topBounds = HeartVfxConfig.computeHeartBounds(
                heroWidth = heroW,
                heroHeight = heroH,
                heartFraction = fraction,
                verticalOffsetFraction = HeartPosition.TOP.verticalOffsetFraction
            )
            val bottomBounds = HeartVfxConfig.computeHeartBounds(
                heroWidth = heroW,
                heroHeight = heroH,
                heartFraction = fraction,
                verticalOffsetFraction = HeartPosition.BOTTOM.verticalOffsetFraction
            )
            assertTrue(topBounds.centerY < centerBounds.centerY)
            assertTrue(bottomBounds.centerY > centerBounds.centerY)
        }
    }

    @Test
    fun revivalParticlesBuildEighteenBalancedDescriptors() {
        val particles = RevivalParticle.buildDefaults()
        assertEquals(18, particles.size)
        val crimsonCount = particles.count { it.isCrimson }
        val pearlCount = particles.count { !it.isCrimson }
        assertEquals(9, crimsonCount)
        assertEquals(9, pearlCount)
        particles.forEach { p ->
            assertTrue(p.radiusScale > 0f)
            assertTrue(p.riseScale > 0f)
            assertTrue(p.sizeScale > 0f)
        }
    }
}
