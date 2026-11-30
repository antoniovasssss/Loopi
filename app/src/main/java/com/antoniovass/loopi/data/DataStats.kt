package com.antoniovass.loopi.data

import com.antoniovass.loopi.model.DayRecord
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * "Data saved" = how much less short-form video data you used than your normal habit.
 * Your normal habit (baseline) is the average of your first [BASELINE_DAYS] tracked days.
 * All numbers are estimates based on typical video data use per app.
 */
object DataStats {

    const val BASELINE_DAYS = 3

    /** Average daily MB over the first tracked days, or null while Loopi is still learning. */
    fun baselineMb(history: List<DayRecord>): Double? {
        val first = history.sortedBy { it.date }.take(BASELINE_DAYS)
        return if (first.size < BASELINE_DAYS) null else first.map { it.dataMb }.average()
    }

    /** MB saved on finished days in the last 7 days (after the learning days). */
    fun savedThisWeekMb(history: List<DayRecord>, today: LocalDate = LocalDate.now()): Double? =
        savedSince(history, today.minusDays(7), today)

    /** MB saved since the learning days ended. */
    fun savedAllTimeMb(history: List<DayRecord>, today: LocalDate = LocalDate.now()): Double? =
        savedSince(history, LocalDate.MIN, today)

    private fun savedSince(history: List<DayRecord>, from: LocalDate, today: LocalDate): Double? {
        val baseline = baselineMb(history) ?: return null
        val learningDays = history.sortedBy { it.date }.take(BASELINE_DAYS).map { it.date }.toSet()
        return history
            .filter { it.date !in learningDays && it.date >= from && it.date < today }
            .sumOf { max(0.0, baseline - it.dataMb) }
    }

    /** Which learning day we're on (1..3), counting today. */
    fun learningDay(history: List<DayRecord>): Int = (history.size + 1).coerceAtMost(BASELINE_DAYS)

    fun format(mb: Double): String = when {
        mb >= 1000 -> "%.1f GB".format(mb / 1000)
        else -> "${mb.roundToInt()} MB"
    }
}
