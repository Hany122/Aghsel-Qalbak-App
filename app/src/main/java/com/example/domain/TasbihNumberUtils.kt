package com.example.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Exact arbitrary-precision integer utilities powering unlimited custom tasbih goals
 * (e.g., 1,000, 100,000, 1,000,000, 1,000,000,000, 1,000,000,000,000, or larger)
 * with zero Int/Long overflow and zero floating-point rounding drift.
 */
object TasbihNumberUtils {
    val BIG_ZERO: BigInteger = BigInteger.ZERO
    val BIG_ONE: BigInteger = BigInteger.ONE
    val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)
    val BIG_240: BigInteger = BigInteger.valueOf(240L)
    val MAX_INT_BIG: BigInteger = BigInteger.valueOf(Int.MAX_VALUE.toLong())
    val MAX_LONG_BIG: BigInteger = BigInteger.valueOf(Long.MAX_VALUE)

    /**
     * Converts Arabic-Indic (٠-٩) and Extended Arabic-Indic (۰-۹) digits to ASCII (0-9).
     */
    fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0' + (ch - '\u0660')))
                in '\u06F0'..'\u06F9' -> sb.append(('0' + (ch - '\u06F0')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Filters free-form text input into normalized ASCII digits only (no arbitrary max length).
     * Strips commas, Arabic commas, underscores, and spaces so pasting "1,000,000,000,000"
     * or "١٬٠٠٠٬٠٠٠" works seamlessly.
     */
    fun filterNumericInput(raw: String): String {
        val normalized = normalizeDigits(raw)
        val sb = StringBuilder(normalized.length)
        for (ch in normalized) {
            if (ch in '0'..'9') {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Strictly parses a positive arbitrary-size integer target.
     * Returns null for empty, blank, zero, negative, decimal, or non-numeric input.
     */
    fun parsePositiveBigInteger(raw: String): BigInteger? {
        val trimmed = normalizeDigits(raw).trim()
        if (trimmed.isEmpty()) return null
        val cleaned = buildString(trimmed.length) {
            for (ch in trimmed) {
                when (ch) {
                    in '0'..'9' -> append(ch)
                    ',', '\u066C', '_', ' ', '\u00A0', '\u2009' -> Unit
                    else -> return null
                }
            }
        }
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toBigIntegerOrNull() ?: return null
        return if (parsed > BIG_ZERO) parsed else null
    }

    fun parseNonNegativeBigInteger(raw: String?): BigInteger? {
        if (raw.isNullOrBlank()) return null
        val trimmed = normalizeDigits(raw).trim()
        if (trimmed.isEmpty()) return null
        val cleaned = buildString(trimmed.length) {
            for (ch in trimmed) {
                when (ch) {
                    in '0'..'9' -> append(ch)
                    ',', '\u066C', '_', ' ', '\u00A0', '\u2009' -> Unit
                    else -> return null
                }
            }
        }
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toBigIntegerOrNull() ?: return null
        return if (parsed >= BIG_ZERO) parsed else null
    }

    /**
     * Parses an arbitrary-size signed integer (positive, zero, or negative).
     * Returns null for empty, blank, decimal, or non-numeric input.
     */
    fun parseSignedBigInteger(raw: String?): BigInteger? {
        if (raw.isNullOrBlank()) return null
        val trimmed = normalizeDigits(raw).trim()
        if (trimmed.isEmpty()) return null
        val isNegative = trimmed.startsWith('-') || trimmed.startsWith('\u2212')
        val body = if (isNegative || trimmed.startsWith('+')) trimmed.substring(1) else trimmed
        if (body.isEmpty()) return null
        val cleaned = buildString(body.length) {
            for (ch in body) {
                when (ch) {
                    in '0'..'9' -> append(ch)
                    ',', '\u066C', '_', ' ', '\u00A0', '\u2009' -> Unit
                    else -> return null
                }
            }
        }
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toBigIntegerOrNull() ?: return null
        return if (isNegative && parsed != BIG_ZERO) parsed.negate() else parsed
    }

    /**
     * Formats any non-negative [BigInteger] with readable ASCII thousands separators
     * (e.g. `100` -> `"100"`, `1000` -> `"1,000"`, `1000000000000` -> `"1,000,000,000,000"`).
     */
    fun formatWithGrouping(value: BigInteger): String {
        val absDigits = value.abs().toString()
        if (absDigits.length <= 3) {
            return if (value.signum() < 0) "-$absDigits" else absDigits
        }
        val sb = StringBuilder(absDigits.length + absDigits.length / 3 + 1)
        if (value.signum() < 0) sb.append('-')
        val firstGroupLen = absDigits.length % 3
        if (firstGroupLen > 0) {
            sb.append(absDigits, 0, firstGroupLen)
            if (firstGroupLen < absDigits.length) sb.append(',')
        }
        var i = firstGroupLen
        while (i < absDigits.length) {
            sb.append(absDigits, i, i + 3)
            i += 3
            if (i < absDigits.length) sb.append(',')
        }
        return sb.toString()
    }

    /**
     * Computes exact ratio `current / target` clamped to `[0f, 1f]` using [BigDecimal]
     * division so very large integers never lose precision to IEEE-754 float conversion
     * before division.
     */
    fun exactProgress(current: BigInteger, target: BigInteger): Float {
        if (current <= BIG_ZERO) return 0f
        val safeTarget = if (target > BIG_ZERO) target else BIG_ONE
        if (current >= safeTarget) return 1f
        return BigDecimal(current)
            .divide(BigDecimal(safeTarget), 12, RoundingMode.DOWN)
            .toFloat()
            .coerceIn(0f, 1f)
    }

    /**
     * Computes mathematically exact floor percentage `[0, 100]` using integer division.
     */
    fun exactPurityPercent(current: BigInteger, target: BigInteger): Int {
        if (current <= BIG_ZERO) return 0
        val safeTarget = if (target > BIG_ZERO) target else BIG_ONE
        if (current >= safeTarget) return 100
        return current
            .multiply(BIG_HUNDRED)
            .divide(safeTarget)
            .coerceIn(BIG_ZERO, BIG_HUNDRED)
            .toInt()
    }

    /**
     * Overflow-safe bead index modulo [beadCount].
     */
    fun beadIndex(current: BigInteger, beadCount: Int = 13): Int {
        if (beadCount <= 0) return 0
        val mod = current.abs().mod(BigInteger.valueOf(beadCount.toLong())).toInt()
        return mod.coerceIn(0, beadCount - 1)
    }

    /**
     * Clamps a [BigInteger] safely into `[minValue, Int.MAX_VALUE]` for legacy Room `INTEGER` columns.
     */
    fun toSafeIntClamped(value: BigInteger, minValue: Int = 0): Int {
        val minBig = BigInteger.valueOf(minValue.toLong())
        return when {
            value < minBig -> minValue
            value > MAX_INT_BIG -> Int.MAX_VALUE
            else -> value.toInt()
        }
    }

    /**
     * Clamps a [BigInteger] safely into `[minValue, Long.MAX_VALUE]` for legacy stats columns.
     */
    fun toSafeLongClamped(value: BigInteger, minValue: Long = 0L): Long {
        val minBig = BigInteger.valueOf(minValue)
        return when {
            value < minBig -> minValue
            value > MAX_LONG_BIG -> Long.MAX_VALUE
            else -> value.toLong()
        }
    }

    /**
     * Smoothly interpolates between arbitrary-precision integers [from] and [to]
     * for visual counter animations without Int/Long overflow.
     */
    fun interpolateBigInteger(from: BigInteger, to: BigInteger, fraction: Float): BigInteger {
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped <= 0f) return from
        if (clamped >= 1f) return to
        val delta = to.subtract(from)
        if (delta == BIG_ZERO) return to
        val scaled = BigDecimal(delta)
            .multiply(BigDecimal.valueOf(clamped.toDouble()))
            .setScale(0, RoundingMode.HALF_UP)
            .toBigInteger()
        return from.add(scaled)
    }
}
