package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import kotlin.math.cos
import kotlin.math.sin

/**
 * VFX palette constants & balanced natural 2260ms timeline matching reference video pacing:
 *  - 0–180ms: droplet swells gently beneath the bead.
 *  - 180–350ms: smooth surface-tension stretch & release.
 *  - 350–680ms: natural gravity fall into contact (total descent: 680ms).
 *  - 680–2160ms: single smooth golden wavefront expands across the heart and fades cleanly.
 */
object HeartVfxConfig {
    const val TOTAL_LIFETIME_MS = 2260
    const val CHARGE_END_MS = 180f
    const val DETACH_END_MS = 350f
    const val IMPACT_MS = 680f
    const val FLASH_END_MS = 960f
    const val SHOCKWAVE_START_MS = 685f
    const val SHOCKWAVE_END_MS = 1650f
    const val ECHO_WAVE_START_MS = 820f
    const val ECHO_WAVE_END_MS = 1820f
    const val SPLASH_START_MS = 685f
    const val SPLASH_END_MS = 1580f
    const val RED_RIPPLE_START_MS = 720f
    const val RED_RIPPLE_END_MS = 2020f
    const val MICRO_START_MS = 720f
    const val MICRO_END_MS = 2160f

    const val IMPACT_PHASE = IMPACT_MS / TOTAL_LIFETIME_MS.toFloat()

    const val MAX_ACTIVE_DROPS = 6
    const val SPLASH_DROPLET_COUNT = 12
    const val MICRO_PARTICLE_COUNT = 14

    const val REVIVAL_LIFETIME_MS = 1700
    const val REVIVAL_PARTICLE_COUNT = 18

    fun smoothFadeOut(fraction: Float): Float {
        val c = (1f - fraction).coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun smoothFadeIn(fraction: Float): Float {
        val c = fraction.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun normalizedWindow(timeMs: Float, startMs: Float, endMs: Float): Float =
        ((timeMs - startMs) / (endMs - startMs)).coerceIn(0f, 1f)

    /**
     * Exact transformed anatomical heart pixel bounds inside a square/rectangular hero container.
     * Shared identically by the heart layer and bead-drop impact trajectory to guarantee zero drift
     * across custom heart sizes (70%–180%) and vertical positions (top/center/bottom).
     */
    data class HeartBounds(
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float
    ) {
        val centerX: Float get() = left + width * 0.5f
        val centerY: Float get() = top + height * 0.5f

        fun pointAt(xNorm: Float, yNorm: Float): Pair<Float, Float> =
            (left + width * xNorm) to (top + height * yNorm)
    }

    fun computeHeartBounds(
        heroWidth: Float,
        heroHeight: Float,
        heartFraction: Float,
        verticalOffsetFraction: Float
    ): HeartBounds {
        val heartW = heroWidth * heartFraction
        val heartH = heroHeight * heartFraction
        return HeartBounds(
            left = (heroWidth - heartW) * 0.5f,
            top = (heroHeight - heartH) * 0.5f + heroHeight * verticalOffsetFraction,
            width = heartW,
            height = heartH
        )
    }
}

/**
 * Reusable pre-allocated sub-particle descriptor for zero-allocation splash & micro-particle bursts.
 */
class PooledSubParticle(
    var dirX: Float = 0f,
    var dirY: Float = 0f,
    var speedScale: Float = 1f,
    var sizeScale: Float = 1f,
    var isCrimson: Boolean = false
)

/**
 * Fixed reusable slot inside [HeartDropParticlePool].
 */
class DropVfxSlot(val slotIndex: Int) {
    var active: Boolean = false
    var eventId: Long = 0L
    var sourceBeadIndex: Int = 0
    var targetXNorm: Float = 0.5f
    var targetYNorm: Float = 0.5f
    val progress: Animatable<Float, AnimationVector1D> = Animatable(0f)

    val splashDroplets: Array<PooledSubParticle> =
        Array(HeartVfxConfig.SPLASH_DROPLET_COUNT) { PooledSubParticle() }
    val microParticles: Array<PooledSubParticle> =
        Array(HeartVfxConfig.MICRO_PARTICLE_COUNT) { PooledSubParticle() }

    fun configure(
        eventId: Long,
        sourceBeadIndex: Int,
        targetXNorm: Float,
        targetYNorm: Float,
        seed: Int
    ) {
        this.active = true
        this.eventId = eventId
        this.sourceBeadIndex = sourceBeadIndex
        this.targetXNorm = targetXNorm
        this.targetYNorm = targetYNorm

        // Precompute water-spray droplet directions (upward fan bias simulating surface splash).
        for (i in splashDroplets.indices) {
            val baseAngleDeg = -165.0 + i * (150.0 / (splashDroplets.size - 1).coerceAtLeast(1))
            val jitterDeg = (((seed * 17 + i * 31) % 24) - 12).toDouble()
            val rad = Math.toRadians(baseAngleDeg + jitterDeg)
            val p = splashDroplets[i]
            p.dirX = cos(rad).toFloat()
            p.dirY = sin(rad).toFloat()
            p.speedScale = 0.72f + (((seed + i * 19) % 7) / 10f)
            p.sizeScale = 0.70f + (((seed + i * 13) % 5) / 10f)
            p.isCrimson = (i % 3 == 1) // crisp white-dominant with delicate crimson droplets
        }

        // Precompute 360-degree micro-particles drifting outward gently then fading out.
        for (i in microParticles.indices) {
            val angleDeg = (i * (360.0 / microParticles.size)) + (((seed * 7 + i * 23) % 22) - 11)
            val rad = Math.toRadians(angleDeg)
            val p = microParticles[i]
            p.dirX = cos(rad).toFloat()
            p.dirY = sin(rad).toFloat()
            p.speedScale = 0.65f + (((seed + i * 11) % 8) / 12f)
            p.sizeScale = 0.65f + (((seed + i * 17) % 6) / 12f)
            p.isCrimson = (i % 2 == 1)
        }
    }

    fun release() {
        active = false
        eventId = 0L
    }
}

/**
 * Bounded reusable pool of [DropVfxSlot] objects ensuring zero unbounded memory growth
 * even under rapid consecutive tapping.
 */
class HeartDropParticlePool(
    val capacity: Int = HeartVfxConfig.MAX_ACTIVE_DROPS
) {
    val slots: Array<DropVfxSlot> = Array(capacity) { idx -> DropVfxSlot(idx) }

    fun activeCount(): Int {
        var count = 0
        for (s in slots) if (s.active) count++
        return count
    }

    /**
     * Acquires an idle slot or recycles the oldest active slot if at full capacity.
     * Returns `(slot, evictedEventIdOrNull)`.
     */
    fun acquire(
        eventId: Long,
        sourceBeadIndex: Int,
        targetXNorm: Float,
        targetYNorm: Float,
        seed: Int
    ): Pair<DropVfxSlot, Long?> {
        for (s in slots) {
            if (!s.active) {
                s.configure(eventId, sourceBeadIndex, targetXNorm, targetYNorm, seed)
                return s to null
            }
        }
        // Recycle the oldest active slot cleanly (smallest eventId).
        var oldest = slots[0]
        for (i in 1 until slots.size) {
            if (slots[i].eventId < oldest.eventId) {
                oldest = slots[i]
            }
        }
        val evictedId = oldest.eventId
        oldest.configure(eventId, sourceBeadIndex, targetXNorm, targetYNorm, seed)
        return oldest to evictedId
    }

    fun releaseIfMatches(slot: DropVfxSlot, eventId: Long) {
        if (slot.eventId == eventId) {
            slot.release()
        }
    }

    fun releaseAll() {
        for (s in slots) s.release()
    }
}

/**
 * Reusable precomputed descriptors for the subtle goal-completion revival aura particles.
 */
class RevivalParticle(
    val angleRad: Float,
    val radiusScale: Float,
    val riseScale: Float,
    val sizeScale: Float,
    val isCrimson: Boolean
) {
    companion object {
        fun buildDefaults(): Array<RevivalParticle> = Array(HeartVfxConfig.REVIVAL_PARTICLE_COUNT) { i ->
            val deg = i * (360.0 / HeartVfxConfig.REVIVAL_PARTICLE_COUNT) + (i % 3) * 6.0
            RevivalParticle(
                angleRad = Math.toRadians(deg).toFloat(),
                radiusScale = 0.72f + (i % 4) * 0.14f,
                riseScale = 0.45f + (i % 3) * 0.28f,
                sizeScale = 0.75f + (i % 3) * 0.25f,
                isCrimson = (i % 2 == 1)
            )
        }
    }
}
