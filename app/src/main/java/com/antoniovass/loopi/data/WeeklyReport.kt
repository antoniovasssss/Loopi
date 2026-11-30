package com.antoniovass.loopi.data

import com.antoniovass.loopi.model.AppUsage
import com.antoniovass.loopi.model.DayRecord
import com.antoniovass.loopi.model.TrackedApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class DaySummary(
    val date: LocalDate,
    val seconds: Int,
    val swipes: Int,
    val lockouts: Int,
    val dataMb: Double,
)

/** The last 7 days (oldest first, today last). */
data class WeekReport(
    val days: List<DaySummary>,
    val dailyLimitMinutes: Int,
    val previousWeekSeconds: Int?,
    val appSeconds: Map<TrackedApp, Int>,
    val streakDays: Int,
) {
    val totalSeconds: Int get() = days.sumOf { it.seconds }
    val totalSwipes: Int get() = days.sumOf { it.swipes }
    val totalLockouts: Int get() = days.sumOf { it.lockouts }
    val dataMb: Double get() = days.sumOf { it.dataMb }
    val daysUnderLimit: Int get() = days.count { it.seconds <= dailyLimitMinutes * 60 }
    val topApp: TrackedApp? get() = appSeconds.filterValues { it > 0 }.maxByOrNull { it.value }?.key

    /** % change vs the week before; negative = less scrolling. Null if there's no previous week. */
    val changePercent: Int?
        get() {
            val prev = previousWeekSeconds ?: return null
            if (prev <= 0) return null
            return ((totalSeconds - prev) * 100.0 / prev).roundToInt()
        }

    val rangeLabel: String
        get() {
            val f = DateTimeFormatter.ofPattern("d MMM")
            return "${days.first().date.format(f)} – ${days.last().date.format(f)}"
        }
}

object WeeklyReport {

    fun build(
        history: List<DayRecord>,
        todayUsage: List<AppUsage>,
        lockoutsToday: Int,
        dailyLimitMinutes: Int,
        streakDays: Int,
        today: LocalDate = LocalDate.now(),
    ): WeekReport {
        val byDate = history.associateBy { it.date }
        val days = (6 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            if (back == 0) {
                DaySummary(
                    date,
                    todayUsage.sumOf { it.seconds },
                    todayUsage.sumOf { it.swipes },
                    lockoutsToday,
                    todayUsage.sumOf { it.dataMb },
                )
            } else {
                val r = byDate[date]
                DaySummary(date, r?.totalSeconds ?: 0, r?.totalSwipes ?: 0, r?.lockouts ?: 0, r?.dataMb ?: 0.0)
            }
        }

        val prevDays = history.filter { it.date >= today.minusDays(13) && it.date <= today.minusDays(7) }
        val previousWeekSeconds = if (prevDays.isEmpty()) null else prevDays.sumOf { it.totalSeconds }

        val appSeconds = mutableMapOf<TrackedApp, Int>()
        history.filter { it.date >= today.minusDays(6) }.forEach { r ->
            r.seconds.forEach { (app, s) -> appSeconds[app] = (appSeconds[app] ?: 0) + s }
        }
        todayUsage.forEach { u -> appSeconds[u.app] = (appSeconds[u.app] ?: 0) + u.seconds }

        return WeekReport(days, dailyLimitMinutes, previousWeekSeconds, appSeconds, streakDays)
    }

    /** 3h 20m · 45m · 0m */
    fun formatDuration(seconds: Int): String {
        val minutes = seconds / 60
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}
