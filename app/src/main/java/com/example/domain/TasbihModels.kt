package com.example.domain

import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.ExternalDhikrLogEntity
import com.example.data.local.WirdGoalEntity
import com.example.data.local.WirdSessionEntity
import com.example.data.local.effectiveAddedCountBig
import java.math.BigInteger
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class PlaybackSpeed(
    val multiplier: Int,
    val intervalMs: Long,
    val label: String
) {
    SPEED_1X(multiplier = 1, intervalMs = 1000L, label = "1x"),
    SPEED_2X(multiplier = 2, intervalMs = 500L, label = "2x"),
    SPEED_3X(multiplier = 3, intervalMs = 333L, label = "3x");

    fun next(): PlaybackSpeed = when (this) {
        SPEED_1X -> SPEED_2X
        SPEED_2X -> SPEED_3X
        SPEED_3X -> SPEED_1X
    }

    companion object {
        fun fromMultiplier(multiplier: Int): PlaybackSpeed =
            entries.firstOrNull { it.multiplier == multiplier } ?: SPEED_1X

        fun fromMultiplier(multiplier: Float): PlaybackSpeed =
            fromMultiplier(multiplier.roundToInt().coerceIn(1, 3))
    }
}

object PlaybackSpeedConfig {
    const val BASE_INTERVAL_MS = 1000L
    const val MIN_MULTIPLIER = 0.5f
    const val MAX_MULTIPLIER = 3.0f
    const val DEFAULT_MULTIPLIER = 1.0f
    const val STEP_MULTIPLIER = 0.1f

    /** Number of intermediate slider stops between 0.5X and 3.0X at 0.1X increments (25 intervals -> 24 steps). */
    const val SLIDER_STEPS = 24

    val QUICK_PRESETS = listOf(0.5f, 0.7f, 0.8f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f)

    fun normalize(multiplier: Float): Float {
        if (!multiplier.isFinite()) return DEFAULT_MULTIPLIER
        val clamped = multiplier.coerceIn(MIN_MULTIPLIER, MAX_MULTIPLIER)
        return (clamped * 10f).roundToInt() / 10f
    }

    /** NewInterval = BaseInterval / SpeedMultiplier */
    fun intervalMs(multiplier: Float): Long {
        val safeSpeed = normalize(multiplier)
        return (BASE_INTERVAL_MS.toDouble() / safeSpeed.toDouble())
            .roundToLong()
            .coerceAtLeast(100L)
    }

    fun formatLabel(multiplier: Float): String =
        String.format(Locale.US, "%.1fX", normalize(multiplier))

    fun nextCycle(current: Float): Float {
        val normalized = normalize(current)
        return QUICK_PRESETS.firstOrNull { it > normalized + 0.01f } ?: QUICK_PRESETS.first()
    }

    fun stepDown(current: Float): Float =
        normalize(normalize(current) - STEP_MULTIPLIER)

    fun stepUp(current: Float): Float =
        normalize(normalize(current) + STEP_MULTIPLIER)

    fun formatIntervalArabic(multiplier: Float): String {
        val safe = normalize(multiplier)
        val ms = intervalMs(safe)
        val secondsText = String.format(Locale.US, "%.2f", ms / 1000.0)
        return when (safe) {
            0.5f -> "تسبيحة كل ثانيتين (نصف السرعة الطبيعية)"
            1.0f -> "تسبيحة كل ثانية (السرعة الطبيعية)"
            2.0f -> "تسبيحتان في الثانية (ضعف السرعة الطبيعية)"
            3.0f -> "ثلاث تسبيحات في الثانية (3 أضعاف السرعة)"
            else -> "تسبيحة كل $secondsText ثانية (${formatLabel(safe)})"
        }
    }
}

enum class HeartStage {
    STAGE_0,
    STAGE_25,
    STAGE_50,
    STAGE_75,
    STAGE_100;

    companion object {
        fun fromProgress(progress: Float): HeartStage = when {
            progress >= 1.0f -> STAGE_100
            progress >= 0.75f -> STAGE_75
            progress >= 0.50f -> STAGE_50
            progress >= 0.25f -> STAGE_25
            else -> STAGE_0
        }
    }
}

enum class StatsPeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

object HeartAppearanceDefaults {
    const val MIN_SCALE = 0.70f
    const val MAX_SCALE = 1.80f
    const val DEFAULT_SCALE = 1.60f
    const val BASE_HEART_FRACTION = 0.62f
}

enum class TasbihSoundOption(
    val id: String
) {
    WATER_DROP_DEFAULT(id = "water_drop_default"),
    WATER_DRIP_SINGLE(id = "water_drip_single"),
    WATER_DRIPS_SOFT(id = "water_drips_soft"),
    MATCH_SIZZLE(id = "match_sizzle"),
    EMBER_EXTINGUISH(id = "ember_extinguish"),
    STEAM_EXTINGUISH(id = "steam_extinguish"),
    SOFT_CLICK(id = "soft_click");

    companion object {
        fun fromId(id: String?): TasbihSoundOption =
            entries.firstOrNull { it.id == id } ?: WATER_DROP_DEFAULT
    }
}

enum class HeartPosition(
    val id: String,
    /** Desired vertical shift inside the hero box as a fraction of hero height. */
    val verticalOffsetFraction: Float
) {
    TOP(id = "top", verticalOffsetFraction = -0.075f),
    CENTER(id = "center", verticalOffsetFraction = 0f),
    BOTTOM(id = "bottom", verticalOffsetFraction = 0.075f);

    companion object {
        fun fromId(id: String?): HeartPosition =
            entries.firstOrNull { it.id == id } ?: CENTER
    }
}

/**
 * Persistent anatomical impact site revealed on the heart when a pearl bead lands.
 * Coordinates [xNorm], [yNorm] and [radiusNorm] are normalized in [0f, 1f] relative
 * to the anatomical heart image bounds so spots stay strictly aligned at any screen size.
 */
data class HeartImpactSpot(
    val id: Long,
    val xNorm: Float,
    val yNorm: Float,
    val radiusNorm: Float,
    val seed: Int,
    val sourceBeadIndex: Int = 0
) {
    fun serialize(): String =
        "$id,${format4(xNorm)},${format4(yNorm)},${format4(radiusNorm)},$seed,$sourceBeadIndex"

    private fun format4(v: Float): String = ((v * 10000f).toInt() / 10000f).toString()

    companion object {
        fun serializeList(spots: List<HeartImpactSpot>): String =
            spots.joinToString(";") { it.serialize() }

        fun parseList(raw: String?): List<HeartImpactSpot> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(";").mapNotNull { entry ->
                val parts = entry.split(",")
                if (parts.size < 5) return@mapNotNull null
                val id = parts[0].toLongOrNull() ?: return@mapNotNull null
                val x = parts[1].toFloatOrNull() ?: return@mapNotNull null
                val y = parts[2].toFloatOrNull() ?: return@mapNotNull null
                val r = parts[3].toFloatOrNull() ?: return@mapNotNull null
                val seed = parts[4].toIntOrNull() ?: return@mapNotNull null
                val beadIdx = parts.getOrNull(5)?.toIntOrNull() ?: 0
                HeartImpactSpot(
                    id = id,
                    xNorm = x.coerceIn(0.24f, 0.74f),
                    yNorm = y.coerceIn(0.12f, 0.87f),
                    radiusNorm = r.coerceIn(0.018f, 0.22f),
                    seed = seed,
                    sourceBeadIndex = beadIdx
                )
            }
        }
    }
}

/**
 * Generates well-distributed anatomical heart impact coordinates strictly inside the
 * visible `img_heart_pure.png` alpha silhouette, using farthest-point interior sampling
 * and target-calibrated radii so:
 *  - 0%  -> 100% dark heart
 *  - 10% -> ~8–12% red, mostly black
 *  - 25% -> ~20–27% red, scattered limited patches
 *  - 50% -> ~45–52% red, balanced red & black
 *  - 75% -> ~66–75% red, mostly red with clear dark zones
 *  - 90% -> ~77–86% red, distinct dark pockets remaining
 *  - 99% -> small dark traces still visible
 *  - 100% -> complete pure anatomical red heart
 */
object HeartSpotDistributor {
    private const val BASE_SCALE_AT_100 = 0.041f
    private const val MIN_Y = 0.13f
    private const val MAX_Y = 0.86f

    // Horizontal [minX, maxX] silhouette bounds sampled from the medical photorealistic img_heart_pure.png alpha channel.
    private val ROW_BOUNDS: Array<Pair<Float, Float>> = arrayOf(
        0.37f to 0.59f, // y ≈ 0.13 (upper vessels)
        0.37f to 0.57f, // y ≈ 0.18
        0.35f to 0.60f, // y ≈ 0.23
        0.35f to 0.62f, // y ≈ 0.29
        0.35f to 0.67f, // y ≈ 0.34
        0.32f to 0.71f, // y ≈ 0.39
        0.29f to 0.73f, // y ≈ 0.44
        0.27f to 0.73f, // y ≈ 0.49
        0.27f to 0.70f, // y ≈ 0.55
        0.27f to 0.70f, // y ≈ 0.60
        0.29f to 0.71f, // y ≈ 0.65
        0.32f to 0.71f, // y ≈ 0.70
        0.33f to 0.71f, // y ≈ 0.76
        0.37f to 0.70f, // y ≈ 0.81
        0.43f to 0.67f  // y ≈ 0.86 (lower apex)
    )

    private val interiorCandidates: List<Pair<Float, Float>> by lazy {
        val pts = ArrayList<Pair<Float, Float>>(240)
        for (iy in 0 until 20) {
            val y = 0.13f + iy * (0.72f / 19f)
            for (ix in 0 until 16) {
                val x = 0.24f + ix * (0.50f / 15f)
                if (isInsideHeartSilhouette(x, y)) {
                    pts.add(x to y)
                }
            }
        }
        pts
    }

    fun isInsideHeartSilhouette(xNorm: Float, yNorm: Float): Boolean {
        if (yNorm < 0.12f || yNorm > 0.87f) return false
        val t = ((yNorm - MIN_Y) / (MAX_Y - MIN_Y)).coerceIn(0f, 1f)
        val idx = (t * (ROW_BOUNDS.lastIndex)).toInt().coerceIn(0, ROW_BOUNDS.lastIndex)
        val (minX, maxX) = ROW_BOUNDS[idx]
        return xNorm in (minX - 0.005f)..(maxX + 0.005f)
    }

    /**
     * Calibrated radius for a single healing patch at [tapIndex] of [targetCount].
     * Scales strictly with `sqrt(100 / effectiveTarget)` so larger goals use finer patches
     * and never saturate the heart red early.
     */
    fun calibratedRadiusForTap(tapIndex: Int, targetCount: Int): Float {
        val safeTarget = targetCount.coerceAtLeast(1)
        val effectiveTarget = safeTarget.coerceAtMost(240)
        val baseRadius = (BASE_SCALE_AT_100 * sqrt(100f / effectiveTarget.toFloat()))
            .coerceIn(0.024f, 0.145f)
        val progress = (tapIndex.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        return (baseRadius * (0.86f + 0.18f * progress)).coerceIn(0.020f, 0.165f)
    }

    /**
     * Maximum safe radius allowed for any persisted spot so legacy oversized spots
     * from earlier app builds are automatically shrunk back to balanced progression.
     */
    fun maxSafeRadiusForTarget(targetCount: Int): Float {
        val safeTarget = targetCount.coerceAtLeast(1)
        return calibratedRadiusForTap(safeTarget, safeTarget) * 1.05f
    }

    fun recalibrateSpotsForTarget(
        spots: List<HeartImpactSpot>,
        targetCount: Int
    ): List<HeartImpactSpot> {
        val maxAllowed = maxSafeRadiusForTarget(targetCount)
        return spots.mapIndexed { idx, spot ->
            val clampedX = spot.xNorm.coerceIn(0.24f, 0.74f)
            val clampedY = spot.yNorm.coerceIn(0.12f, 0.87f)
            val safeRadius = if (spot.radiusNorm > maxAllowed || !isInsideHeartSilhouette(clampedX, clampedY)) {
                calibratedRadiusForTap(idx + 1, targetCount)
            } else {
                spot.radiusNorm
            }
            if (isInsideHeartSilhouette(clampedX, clampedY)) {
                spot.copy(xNorm = clampedX, yNorm = clampedY, radiusNorm = safeRadius)
            } else {
                // Replace any legacy out-of-silhouette spot with a valid interior coordinate.
                val fallback = interiorCandidates.getOrNull((idx * 37) % interiorCandidates.size)
                    ?: (0.48f to 0.48f)
                spot.copy(xNorm = fallback.first, yNorm = fallback.second, radiusNorm = safeRadius)
            }
        }
    }

    fun nextSpot(
        id: Long,
        tapIndex: Int,
        targetCount: Int,
        existingSpots: List<HeartImpactSpot>
    ): HeartImpactSpot {
        val safeTarget = targetCount.coerceAtLeast(1)
        val beadIndex = (tapIndex % 13).coerceIn(0, 12)
        val radiusNorm = calibratedRadiusForTap(tapIndex, safeTarget)
        val candidates = interiorCandidates

        // Track already-used coordinates within rounding precision to prevent stacking on the same pixel.
        val occupiedKeys = existingSpots.mapTo(HashSet(existingSpots.size * 2)) {
            ((it.xNorm * 1000f).toInt() shl 16) or (it.yNorm * 1000f).toInt()
        }

        var bestCandidate: Pair<Float, Float>? = null
        var bestScore = -1f

        val allowReuse = existingSpots.size >= candidates.size
        for (idx in candidates.indices) {
            val (cx, cy) = candidates[idx]
            val key = ((cx * 1000f).toInt() shl 16) or (cy * 1000f).toInt()
            if (!allowReuse && key in occupiedKeys) continue

            val score = if (existingSpots.isEmpty()) {
                val dx = cx - 0.48f
                val dy = cy - 0.48f
                1.0f - sqrt(dx * dx + dy * dy)
            } else {
                var minDist = Float.MAX_VALUE
                for (s in existingSpots) {
                    val dx = cx - s.xNorm
                    val dy = cy - s.yNorm
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < minDist) minDist = d
                }
                val tieBreaker = (((tapIndex * 73 + idx * 41) % 100) / 100f) * 0.008f
                minDist + tieBreaker
            }

            if (score > bestScore) {
                bestScore = score
                bestCandidate = cx to cy
            }
        }

        val (x, y) = bestCandidate ?: (0.48f to 0.48f)
        return HeartImpactSpot(
            id = id,
            xNorm = x,
            yNorm = y,
            radiusNorm = radiusNorm,
            seed = (tapIndex * 31 + 17) and 0xFFFF,
            sourceBeadIndex = beadIndex
        )
    }

    /**
     * Generates a fallback spot list consistent with a saved count if no serialized spots existed.
     */
    fun rebuildForCount(count: Int, targetCount: Int): List<HeartImpactSpot> {
        val capped = count.coerceIn(0, 240)
        val result = ArrayList<HeartImpactSpot>(capped)
        for (i in 1..capped) {
            result.add(nextSpot(id = i.toLong(), tapIndex = i, targetCount = targetCount, existingSpots = result))
        }
        return result
    }

    /**
     * Overflow-safe arbitrary-precision wrapper ensuring huge goals (e.g. 10^12 or larger)
     * never hang or allocate more than 240 visual spots.
     */
    fun rebuildForCountBig(count: BigInteger, targetCount: BigInteger): List<HeartImpactSpot> {
        val cappedCount = TasbihNumberUtils.toSafeIntClamped(count.coerceAtMost(TasbihNumberUtils.BIG_240), 0)
        val safeTargetInt = TasbihNumberUtils.toSafeIntClamped(targetCount.coerceAtMost(TasbihNumberUtils.BIG_240), 1)
        return rebuildForCount(cappedCount, safeTargetInt)
    }

    fun recalibrateSpotsForTargetBig(
        spots: List<HeartImpactSpot>,
        targetCount: BigInteger
    ): List<HeartImpactSpot> {
        val safeTargetInt = TasbihNumberUtils.toSafeIntClamped(targetCount.coerceAtMost(TasbihNumberUtils.BIG_240), 1)
        return recalibrateSpotsForTarget(spots, safeTargetInt)
    }

    fun nextSpotBig(
        id: Long,
        tapIndex: Int,
        targetCount: BigInteger,
        existingSpots: List<HeartImpactSpot>
    ): HeartImpactSpot {
        val safeTargetInt = TasbihNumberUtils.toSafeIntClamped(targetCount.coerceAtMost(TasbihNumberUtils.BIG_240), 1)
        return nextSpot(id = id, tapIndex = tapIndex, targetCount = safeTargetInt, existingSpots = existingSpots)
    }
}

/**
 * In-flight falling pearl bead animation event. Zero sound is ever triggered by this drop.
 */
data class ActiveBeadDrop(
    val id: Long,
    val sourceBeadIndex: Int,
    val targetSpot: HeartImpactSpot,
    val startedAtNanos: Long
)

data class PeriodStatBar(
    val label: String,
    val count: Long
)

data class TasbihStatistics(
    val totalTasbihs: Long = 0L,
    val totalIstighfar: Long = 0L,
    val totalSalawat: Long = 0L,
    val todayCount: Long = 0L,
    val weekCount: Long = 0L,
    val monthCount: Long = 0L,
    val completedWirdsCount: Int = 0,
    val dailyBars: List<PeriodStatBar> = emptyList(),
    val weeklyBars: List<PeriodStatBar> = emptyList(),
    val monthlyBars: List<PeriodStatBar> = emptyList()
)

sealed interface ActiveSheet {
    data object DhikrPicker : ActiveSheet
    data object TargetPicker : ActiveSheet
    data object Settings : ActiveSheet
    data object History : ActiveSheet
    data object ResetConfirm : ActiveSheet
    data object ClearHistoryConfirm : ActiveSheet
    data object ExternalDhikrAdd : ActiveSheet
    data object ExternalDhikrHistory : ActiveSheet
    data object GoodDeedsDetails : ActiveSheet
    data object SinsDetails : ActiveSheet
    data object MeaningsLibrary : ActiveSheet
    data object AwradManager : ActiveSheet
    data object CreateGoal : ActiveSheet
    data class GoalDetails(val goalId: Long) : ActiveSheet
    data class EditDhikr(val item: DhikrConfigEntity) : ActiveSheet
    data class DeleteDhikrConfirm(val item: DhikrConfigEntity) : ActiveSheet
}

data class ExternalAdditionEvent(
    val id: Long,
    val fromCount: BigInteger,
    val toCount: BigInteger,
    val addedAmount: BigInteger
)

data class GoalDeedsSummary(
    val dhikrText: String,
    val targetCountText: String,
    val istighfarCountText: String,
    val goodDeedsText: String,
    val sinsDecreasedText: String,
    val completedAtMillis: Long
) {
    val targetCountBig: BigInteger
        get() = TasbihNumberUtils.parsePositiveBigInteger(targetCountText) ?: BigInteger.ONE

    val istighfarCountBig: BigInteger
        get() = TasbihNumberUtils.parseNonNegativeBigInteger(istighfarCountText) ?: BigInteger.ZERO

    val goodDeedsBig: BigInteger
        get() = TasbihNumberUtils.parseNonNegativeBigInteger(goodDeedsText) ?: BigInteger.ZERO

    val sinsDecreasedBig: BigInteger
        get() = TasbihNumberUtils.parseNonNegativeBigInteger(sinsDecreasedText) ?: BigInteger.ZERO

    companion object {
        const val MAX_HISTORY_ITEMS = 50

        fun serializeList(items: List<GoalDeedsSummary>): String {
            val arr = org.json.JSONArray()
            items.take(MAX_HISTORY_ITEMS).forEach { item ->
                arr.put(org.json.JSONObject().apply {
                    put("dhikrText", item.dhikrText)
                    put("targetCountText", item.targetCountText)
                    put("istighfarCountText", item.istighfarCountText)
                    put("goodDeedsText", item.goodDeedsText)
                    put("sinsDecreasedText", item.sinsDecreasedText)
                    put("completedAtMillis", item.completedAtMillis)
                })
            }
            return arr.toString()
        }

        fun parseList(raw: String?): List<GoalDeedsSummary> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = org.json.JSONArray(raw)
                val out = ArrayList<GoalDeedsSummary>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    out.add(
                        GoalDeedsSummary(
                            dhikrText = obj.optString("dhikrText", TasbihPresets.DEFAULT_DHIKR),
                            targetCountText = obj.optString("targetCountText", "100"),
                            istighfarCountText = obj.optString("istighfarCountText", "0"),
                            goodDeedsText = obj.optString("goodDeedsText", "0"),
                            sinsDecreasedText = obj.optString("sinsDecreasedText", "0"),
                            completedAtMillis = obj.optLong("completedAtMillis", 0L)
                        )
                    )
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

object GoodDeedsConfig {
    const val GOOD_DEEDS_PER_DHIKR = 10L
    const val SINS_DECREASE_PER_DHIKR = 1L
    const val GOOD_DEEDS_PER_ISTIGHFAR = GOOD_DEEDS_PER_DHIKR
    const val SINS_DECREASE_PER_ISTIGHFAR = SINS_DECREASE_PER_DHIKR
    val SYMBOLIC_SINS_PRESETS: List<Int> = listOf(0, 33, 100, 500, 1000)
}

object SoundDefaults {
    const val DEFAULT_SOUND_ENABLED: Boolean = true
    val DEFAULT_SOUND_OPTION: TasbihSoundOption = TasbihSoundOption.WATER_DROP_DEFAULT
    const val DEFAULT_AUDIO_VOLUME: Float = 0.65f
}

enum class SinsCalculationMode(val id: String) {
    DEFINED_BALANCE("defined_balance"),
    OPEN_DECREMENT("open_decrement");

    companion object {
        fun fromId(id: String?): SinsCalculationMode =
            entries.firstOrNull { it.id == id } ?: OPEN_DECREMENT
    }
}

enum class DhikrSource(val id: String) {
    DIRECT("direct"),
    EXTERNAL("external")
}

data class DeedsUpdateResult(
    val isIstighfar: Boolean,
    val addedGoodDeeds: BigInteger,
    val decreasedSins: BigInteger,
    val updatedGoodDeeds: BigInteger,
    val updatedSins: BigInteger,
    val updatedOpenSinsCounter: BigInteger,
    val updatedCurrentGoalIstighfar: BigInteger,
    val updatedTotalIstighfar: BigInteger,
    val updatedDirectIstighfar: BigInteger,
    val updatedExternalIstighfar: BigInteger,
    val updatedCurrentGoalSinsDecreased: BigInteger,
    val updatedTotalSinsDecreased: BigInteger,
    val shouldTickGoodDeeds: Boolean,
    val shouldTickSins: Boolean,
    val hasDhikrUpdate: Boolean = false,
    val updatedTotalDhikr: BigInteger = BigInteger.ZERO,
    val updatedDirectDhikr: BigInteger = BigInteger.ZERO,
    val updatedExternalDhikr: BigInteger = BigInteger.ZERO
)

/**
 * Single source of truth for applying symbolic good deeds and sins updates
 * across direct manual taps, auto-play ticks, and confirmed external dhikr additions.
 *
 * Dual sins modes remain strictly independent:
 * - [SinsCalculationMode.DEFINED_BALANCE]: decrements [TasbihUiState.sinsCount] floored at 0;
 *   never mutates [TasbihUiState.openSinsCounter].
 * - [SinsCalculationMode.OPEN_DECREMENT]: decrements [TasbihUiState.openSinsCounter] with no
 *   lower bound (0, -1, -2, ...); never mutates [TasbihUiState.sinsCount].
 */
object DhikrDeedsCalculator {
    fun apply(
        state: TasbihUiState,
        dhikrText: String,
        amount: BigInteger,
        source: DhikrSource
    ): DeedsUpdateResult {
        val safeSins = state.sinsCount.max(BigInteger.ZERO)
        val safeOpenSins = state.openSinsCounter
        val baseTotalDhikr = maxOf(
            state.totalDhikrAllGoals.max(BigInteger.ZERO),
            state.totalIstighfarAllGoals.max(BigInteger.ZERO)
        )
        val baseDirectDhikr = maxOf(
            state.directDhikrAllGoals.max(BigInteger.ZERO),
            state.directIstighfarAllGoals.max(BigInteger.ZERO)
        )
        val baseExternalDhikr = maxOf(
            state.externalDhikrAllGoals.max(BigInteger.ZERO),
            state.externalIstighfarAllGoals.max(BigInteger.ZERO)
        )
        val hasDhikrUpdate = amount > BigInteger.ZERO
        if (!hasDhikrUpdate) {
            return DeedsUpdateResult(
                isIstighfar = false,
                addedGoodDeeds = BigInteger.ZERO,
                decreasedSins = BigInteger.ZERO,
                updatedGoodDeeds = state.goodDeedsCount,
                updatedSins = safeSins,
                updatedOpenSinsCounter = safeOpenSins,
                updatedCurrentGoalIstighfar = state.currentGoalIstighfarCount,
                updatedTotalIstighfar = state.totalIstighfarAllGoals,
                updatedDirectIstighfar = state.directIstighfarAllGoals,
                updatedExternalIstighfar = state.externalIstighfarAllGoals,
                updatedCurrentGoalSinsDecreased = state.currentGoalSinsDecreased,
                updatedTotalSinsDecreased = state.totalSinsDecreasedAllGoals,
                shouldTickGoodDeeds = false,
                shouldTickSins = false,
                hasDhikrUpdate = false,
                updatedTotalDhikr = baseTotalDhikr,
                updatedDirectDhikr = baseDirectDhikr,
                updatedExternalDhikr = baseExternalDhikr
            )
        }

        val isIstighfar = TasbihStatisticsCalculator.isIstighfar(dhikrText)
        val addedGoodDeeds = amount.multiply(BigInteger.valueOf(GoodDeedsConfig.GOOD_DEEDS_PER_DHIKR))
        val sinUnitsRequested = amount.multiply(BigInteger.valueOf(GoodDeedsConfig.SINS_DECREASE_PER_DHIKR))

        val updatedTotalDhikr = baseTotalDhikr.add(amount)
        val updatedDirectDhikr = if (source == DhikrSource.DIRECT) baseDirectDhikr.add(amount) else baseDirectDhikr
        val updatedExternalDhikr = if (source == DhikrSource.EXTERNAL) baseExternalDhikr.add(amount) else baseExternalDhikr

        val updatedCurrentGoalIstighfar = if (isIstighfar) state.currentGoalIstighfarCount.add(amount) else state.currentGoalIstighfarCount
        val updatedTotalIstighfar = if (isIstighfar) state.totalIstighfarAllGoals.add(amount) else state.totalIstighfarAllGoals
        val updatedDirectIstighfar = if (isIstighfar && source == DhikrSource.DIRECT) {
            state.directIstighfarAllGoals.add(amount)
        } else {
            state.directIstighfarAllGoals
        }
        val updatedExternalIstighfar = if (isIstighfar && source == DhikrSource.EXTERNAL) {
            state.externalIstighfarAllGoals.add(amount)
        } else {
            state.externalIstighfarAllGoals
        }

        val decreasedSins: BigInteger
        val updatedSins: BigInteger
        val updatedOpenSins: BigInteger
        when (state.sinsCalculationMode) {
            SinsCalculationMode.DEFINED_BALANCE -> {
                decreasedSins = sinUnitsRequested.min(safeSins)
                updatedSins = safeSins.subtract(decreasedSins).max(BigInteger.ZERO)
                updatedOpenSins = safeOpenSins
            }
            SinsCalculationMode.OPEN_DECREMENT -> {
                decreasedSins = sinUnitsRequested
                updatedSins = safeSins
                // Unified single source of truth across ALL dhikr types: sinsIndicator = -totalDhikrCount.
                updatedOpenSins = updatedTotalDhikr.negate()
            }
        }

        return DeedsUpdateResult(
            isIstighfar = isIstighfar,
            addedGoodDeeds = addedGoodDeeds,
            decreasedSins = decreasedSins,
            updatedGoodDeeds = state.goodDeedsCount.add(addedGoodDeeds),
            updatedSins = updatedSins,
            updatedOpenSinsCounter = updatedOpenSins,
            updatedCurrentGoalIstighfar = updatedCurrentGoalIstighfar,
            updatedTotalIstighfar = updatedTotalIstighfar,
            updatedDirectIstighfar = updatedDirectIstighfar,
            updatedExternalIstighfar = updatedExternalIstighfar,
            updatedCurrentGoalSinsDecreased = state.currentGoalSinsDecreased.add(decreasedSins),
            updatedTotalSinsDecreased = state.totalSinsDecreasedAllGoals.add(decreasedSins),
            shouldTickGoodDeeds = true,
            shouldTickSins = decreasedSins > BigInteger.ZERO,
            hasDhikrUpdate = true,
            updatedTotalDhikr = updatedTotalDhikr,
            updatedDirectDhikr = updatedDirectDhikr,
            updatedExternalDhikr = updatedExternalDhikr
        )
    }
}

object TasbihPresets {
    const val DEFAULT_DHIKR = "أستغفر الله"
    const val DEFAULT_TARGET = 100

    val targetOptions: List<Int> = listOf(33, 100, 500, 1000)

    val builtInSeedAdhkar: List<Pair<String, Int>> = listOf(
        "أستغفر الله" to 100,
        "سبحان الله" to 33,
        "الحمد لله" to 33,
        "الله أكبر" to 33,
        "لا إله إلا الله" to 100,
        "سبحان الله وبحمده" to 100,
        "سبحان الله العظيم" to 100,
        "لا حول ولا قوة إلا بالله" to 100,
        "اللهم صل وسلم على نبينا محمد" to 100
    )
}

enum class CompletionPhase {
    NORMAL,
    CELEBRATION,
    COMPLETION_DIALOG
}

data class TasbihUiState(
    val currentCount: BigInteger = BigInteger.ZERO,
    val targetCount: BigInteger = BigInteger.valueOf(TasbihPresets.DEFAULT_TARGET.toLong()),
    val selectedDhikr: String = TasbihPresets.DEFAULT_DHIKR,
    val selectedDhikrId: Long? = null,
    val isAutoPlaying: Boolean = false,
    val playbackSpeed: PlaybackSpeed = PlaybackSpeed.SPEED_1X,
    val playbackSpeedMultiplier: Float = PlaybackSpeedConfig.DEFAULT_MULTIPLIER,
    val continueAfterTarget: Boolean = false,
    val isVibrationEnabled: Boolean = true,
    val isSoundEnabled: Boolean = SoundDefaults.DEFAULT_SOUND_ENABLED,
    val tasbihSoundOption: TasbihSoundOption = SoundDefaults.DEFAULT_SOUND_OPTION,
    val isHeartbeatEnabled: Boolean = true,
    val isNightModeEnabled: Boolean = true,
    val heartScale: Float = HeartAppearanceDefaults.DEFAULT_SCALE,
    val heartPosition: HeartPosition = HeartPosition.CENTER,
    val isDhikrVoiceEnabled: Boolean = false,
    val isIstighfarChantEnabled: Boolean = false,
    val isVoicePromptEnabled: Boolean = false,
    val audioVolume: Float = SoundDefaults.DEFAULT_AUDIO_VOLUME,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val ttsAvailable: Boolean = true,
    val totalLifetimeCount: BigInteger = BigInteger.ZERO,
    val goodDeedsCount: BigInteger = BigInteger.ZERO,
    val sinsCalculationMode: SinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
    val definedSinsInitialBalance: BigInteger = BigInteger.ZERO,
    val sinsCount: BigInteger = BigInteger.ZERO,
    val openSinsCounter: BigInteger = BigInteger.ZERO,
    val currentGoalIstighfarCount: BigInteger = BigInteger.ZERO,
    val totalIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    val directIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    val externalIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    val totalDhikrAllGoals: BigInteger = BigInteger.ZERO,
    val directDhikrAllGoals: BigInteger = BigInteger.ZERO,
    val externalDhikrAllGoals: BigInteger = BigInteger.ZERO,
    val currentGoalSinsDecreased: BigInteger = BigInteger.ZERO,
    val totalSinsDecreasedAllGoals: BigInteger = BigInteger.ZERO,
    val goalHistory: List<GoalDeedsSummary> = emptyList(),
    val goodDeedsTick: Long = 0L,
    val sinsTick: Long = 0L,
    val lastShownMeaningId: String? = null,
    val lastShownMeaningNumber: Int = 0,
    val lastShownMeaningMilestone: Long = 0L,
    val shownMeaningIds: Set<String> = emptySet(),
    val activeMeaningPopup: IstighfarMeaning? = null,
    val settingsScrollToSinsTrigger: Long = 0L,
    val healingSpots: List<HeartImpactSpot> = emptyList(),
    val pendingBeadDrops: List<ActiveBeadDrop> = emptyList(),
    val dhikrItems: List<DhikrConfigEntity> = emptyList(),
    val completedWirds: List<WirdSessionEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val externalDhikrLogs: List<ExternalDhikrLogEntity> = emptyList(),
    val externalAdditionEvent: ExternalAdditionEvent? = null,
    val externalCelebrationTrigger: Long = 0L,
    val isAddingExternalCount: Boolean = false,
    val externalAddError: String? = null,
    val statistics: TasbihStatistics = TasbihStatistics(),
    val statsPeriod: StatsPeriod = StatsPeriod.DAILY,
    val customAdhkar: List<CustomDhikrEntity> = emptyList(),
    val completionPhase: CompletionPhase = CompletionPhase.NORMAL,
    val showCompletionDialog: Boolean = false,
    val pulseTick: Long = 0L,
    val activeSheet: ActiveSheet? = null,
    val goals: List<WirdGoalEntity> = emptyList(),
    val activeGoalId: Long? = null,
    val statusMessage: String? = null,
    val isLoaded: Boolean = false
) {
    val displayedSinsValue: BigInteger
        get() = when (sinsCalculationMode) {
            SinsCalculationMode.DEFINED_BALANCE -> sinsCount.max(BigInteger.ZERO)
            // Unified single source of truth across ALL dhikr types: sinsIndicator = -totalDhikrCount.
            SinsCalculationMode.OPEN_DECREMENT -> maxOf(
                totalDhikrAllGoals.max(BigInteger.ZERO),
                totalIstighfarAllGoals.max(BigInteger.ZERO)
            ).negate()
        }

    val activeGoal: WirdGoalEntity?
        get() = goals.firstOrNull { it.id == activeGoalId }

    val currentGoalGoodDeeds: BigInteger
        get() = currentCount.max(BigInteger.ZERO)
            .multiply(BigInteger.valueOf(GoodDeedsConfig.GOOD_DEEDS_PER_DHIKR))
    val safeTarget: BigInteger
        get() = if (targetCount > BigInteger.ZERO) targetCount else BigInteger.ONE

    val progress: Float
        get() = TasbihNumberUtils.exactProgress(currentCount, safeTarget)

    val heartStage: HeartStage
        get() = HeartStage.fromProgress(progress)

    val purityPercent: Int
        get() = TasbihNumberUtils.exactPurityPercent(currentCount, safeTarget)

    val isGoalReached: Boolean
        get() = currentCount >= safeTarget

    val externalTotalCount: BigInteger
        get() = externalDhikrLogs.fold(BigInteger.ZERO) { acc, item ->
            acc.add(item.effectiveAddedCountBig)
        }
}
