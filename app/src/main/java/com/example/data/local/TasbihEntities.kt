package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.TasbihNumberUtils
import java.math.BigInteger

@Entity(tableName = "wird_sessions")
data class WirdSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dhikrText: String,
    val count: Int,
    val targetCount: Int,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val countText: String = "",
    val targetCountText: String = ""
)

@Entity(tableName = "custom_dhikr")
data class CustomDhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val defaultTarget: Int = 100,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val defaultTargetText: String = ""
)

@Entity(tableName = "dhikr_configs")
data class DhikrConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val targetCount: Int = 100,
    val isCustom: Boolean = false,
    val totalCount: Long = 0L,
    val lastUsedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val targetCountText: String = ""
)

/**
 * Exact per-day, per-dhikr count log powering daily, weekly, monthly, Istighfar,
 * and Salawat statistics even for in-progress sessions.
 */
@Entity(
    tableName = "daily_logs",
    primaryKeys = ["dateKey", "dhikrText"]
)
data class DailyLogEntity(
    val dateKey: String,
    val dhikrText: String,
    val count: Long
)

/**
 * Audit-safe history entry for dhikr performed outside the app (fingers, manual misbaha, etc.).
 * Enforces a UNIQUE index on [operationId] so rapid double-taps or retries can never duplicate rows.
 */
@Entity(
    tableName = "external_dhikr_logs",
    indices = [
        Index(value = ["operationId"], unique = true),
        Index(value = ["createdAtMillis"])
    ]
)
data class ExternalDhikrLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val operationId: String,
    val dhikrText: String,
    val addedCount: Int,
    val addedCountText: String,
    val previousCountText: String,
    val newCountText: String,
    val targetCountText: String,
    val operationType: String = TYPE_EXTERNAL_ADDITION,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val goalId: Long = 0L
) {
    companion object {
        const val TYPE_EXTERNAL_ADDITION = "external_addition"
    }
}

enum class WirdGoalStatus(val id: String) {
    ACTIVE("active"),
    COMPLETED("completed"),
    PAUSED("paused");

    companion object {
        fun fromId(id: String?): WirdGoalStatus =
            entries.firstOrNull { it.id == id } ?: ACTIVE
    }
}

/**
 * Independent dhikr goal entity backing the «أورادي» multi-goal management system.
 * Each goal maintains its own target, current count, healing spots, and per-goal symbolic stats.
 */
@Entity(
    tableName = "awrad_goals",
    indices = [
        Index(value = ["updatedAtMillis"])
    ]
)
data class WirdGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dhikrText: String,
    val targetCountText: String,
    val currentCountText: String = "0",
    val description: String = "",
    val status: String = WirdGoalStatus.ACTIVE.id,
    val healingSpotsRaw: String = "",
    val currentGoalIstighfarText: String = "0",
    val currentGoalSinsDecreasedText: String = "0",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

val WirdSessionEntity.effectiveCountBig: BigInteger
    get() = TasbihNumberUtils.parseNonNegativeBigInteger(countText)
        ?: BigInteger.valueOf(count.coerceAtLeast(0).toLong())

val WirdSessionEntity.effectiveTargetBig: BigInteger
    get() = TasbihNumberUtils.parsePositiveBigInteger(targetCountText)
        ?: BigInteger.valueOf(targetCount.coerceAtLeast(1).toLong())

val CustomDhikrEntity.effectiveDefaultTargetBig: BigInteger
    get() = TasbihNumberUtils.parsePositiveBigInteger(defaultTargetText)
        ?: BigInteger.valueOf(defaultTarget.coerceAtLeast(1).toLong())

val DhikrConfigEntity.effectiveTargetBig: BigInteger
    get() = TasbihNumberUtils.parsePositiveBigInteger(targetCountText)
        ?: BigInteger.valueOf(targetCount.coerceAtLeast(1).toLong())

val ExternalDhikrLogEntity.effectiveAddedCountBig: BigInteger
    get() = TasbihNumberUtils.parsePositiveBigInteger(addedCountText)
        ?: BigInteger.valueOf(addedCount.coerceAtLeast(0).toLong())

val ExternalDhikrLogEntity.effectivePreviousCountBig: BigInteger
    get() = TasbihNumberUtils.parseNonNegativeBigInteger(previousCountText)
        ?: BigInteger.ZERO

val ExternalDhikrLogEntity.effectiveNewCountBig: BigInteger
    get() = TasbihNumberUtils.parseNonNegativeBigInteger(newCountText)
        ?: BigInteger.ZERO

val ExternalDhikrLogEntity.effectiveTargetCountBig: BigInteger
    get() = TasbihNumberUtils.parsePositiveBigInteger(targetCountText)
        ?: BigInteger.ONE

val WirdGoalEntity.effectiveTargetBig: BigInteger
    get() = TasbihNumberUtils.parsePositiveBigInteger(targetCountText) ?: BigInteger.ONE

val WirdGoalEntity.effectiveCurrentCountBig: BigInteger
    get() = TasbihNumberUtils.parseNonNegativeBigInteger(currentCountText) ?: BigInteger.ZERO

val WirdGoalEntity.effectiveRemainingBig: BigInteger
    get() = effectiveTargetBig.subtract(effectiveCurrentCountBig).max(BigInteger.ZERO)

val WirdGoalEntity.effectiveProgress: Float
    get() = TasbihNumberUtils.exactProgress(effectiveCurrentCountBig, effectiveTargetBig)

val WirdGoalEntity.effectivePercent: Int
    get() = TasbihNumberUtils.exactPurityPercent(effectiveCurrentCountBig, effectiveTargetBig)

val WirdGoalEntity.effectiveStatus: WirdGoalStatus
    get() = when {
        status == WirdGoalStatus.PAUSED.id -> WirdGoalStatus.PAUSED
        effectiveCurrentCountBig >= effectiveTargetBig -> WirdGoalStatus.COMPLETED
        else -> WirdGoalStatus.ACTIVE
    }

val WirdGoalEntity.effectiveCurrentGoalIstighfarBig: BigInteger
    get() = TasbihNumberUtils.parseNonNegativeBigInteger(currentGoalIstighfarText) ?: BigInteger.ZERO

val WirdGoalEntity.effectiveCurrentGoalSinsDecreasedBig: BigInteger
    get() = TasbihNumberUtils.parseNonNegativeBigInteger(currentGoalSinsDecreasedText) ?: BigInteger.ZERO
