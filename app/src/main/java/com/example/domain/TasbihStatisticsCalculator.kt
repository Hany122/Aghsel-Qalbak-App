package com.example.domain

import com.example.data.local.DailyLogEntity
import com.example.data.local.WirdSessionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TasbihStatisticsCalculator {

    private fun dateKeyFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun dayLabelFormat(): SimpleDateFormat =
        SimpleDateFormat("dd/MM", Locale.US)

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        dateKeyFormat().format(Date(nowMillis))

    private val arabicDiacriticsRegex = Regex("[\\u064B-\\u065F\\u0670]")

    fun isIstighfar(text: String): Boolean {
        val normalized = text
            .replace(arabicDiacriticsRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
        return normalized.contains("استغف")
    }

    fun isSalawat(text: String): Boolean =
        text.contains("صل") || text.contains("محمد") || text.contains("النبي") || text.contains("صَلِّ")

    fun compute(
        totalLifetimeCount: Long,
        dailyLogs: List<DailyLogEntity>,
        completedWirds: List<WirdSessionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): TasbihStatistics {
        val fmt = dateKeyFormat()
        val labelFmt = dayLabelFormat()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        val todayStr = fmt.format(cal.time)
        val last7Keys = mutableListOf<Pair<String, String>>()
        val last30Keys = mutableSetOf<String>()

        for (daysAgo in 29 downTo 0) {
            val c = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val key = fmt.format(c.time)
            last30Keys.add(key)
            if (daysAgo < 7) {
                last7Keys.add(key to labelFmt.format(c.time))
            }
        }

        val logsByDate = dailyLogs.groupBy { it.dateKey }

        val todayCount = logsByDate[todayStr]?.sumOf { it.count } ?: 0L
        val weekCount = last7Keys.sumOf { (k, _) -> logsByDate[k]?.sumOf { it.count } ?: 0L }
        val monthCount = dailyLogs.filter { it.dateKey in last30Keys }.sumOf { it.count }

        val istighfarFromLogs = dailyLogs.filter { isIstighfar(it.dhikrText) }.sumOf { it.count }
        val salawatFromLogs = dailyLogs.filter { isSalawat(it.dhikrText) }.sumOf { it.count }

        // Fallback gracefully to completed sessions if older installs have sessions before v3 migration.
        val istighfarCount = if (istighfarFromLogs > 0L) {
            istighfarFromLogs
        } else {
            completedWirds.filter { isIstighfar(it.dhikrText) }.sumOf { it.count.toLong() }
        }

        val salawatCount = if (salawatFromLogs > 0L) {
            salawatFromLogs
        } else {
            completedWirds.filter { isSalawat(it.dhikrText) }.sumOf { it.count.toLong() }
        }

        val dailyBars = last7Keys.map { (key, label) ->
            PeriodStatBar(
                label = label,
                count = logsByDate[key]?.sumOf { it.count } ?: 0L
            )
        }

        val weeklyBars = (3 downTo 0).map { weekAgo ->
            var sum = 0L
            for (d in 0 until 7) {
                val c = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, -(weekAgo * 7 + d))
                }
                sum += logsByDate[fmt.format(c.time)]?.sumOf { it.count } ?: 0L
            }
            val label = when (weekAgo) {
                0 -> "هذا الأسبوع"
                1 -> "قبل أسبوع"
                2 -> "قبل أسبوعين"
                else -> "قبل 3 أسابيع"
            }
            PeriodStatBar(label = label, count = sum)
        }

        val monthlyTotals = dailyLogs.groupBy { it.dateKey.take(7) }
        val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthShortFmt = SimpleDateFormat("MM/yy", Locale.US)
        val monthlyBars = (5 downTo 0).map { mAgo ->
            val c = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -mAgo)
            }
            val key = monthFmt.format(c.time)
            PeriodStatBar(
                label = monthShortFmt.format(c.time),
                count = monthlyTotals[key]?.sumOf { it.count } ?: 0L
            )
        }

        return TasbihStatistics(
            totalTasbihs = maxOf(totalLifetimeCount, dailyLogs.sumOf { it.count }),
            totalIstighfar = istighfarCount,
            totalSalawat = salawatCount,
            todayCount = todayCount,
            weekCount = weekCount,
            monthCount = monthCount,
            completedWirdsCount = completedWirds.size,
            dailyBars = dailyBars,
            weeklyBars = weeklyBars,
            monthlyBars = monthlyBars
        )
    }
}
