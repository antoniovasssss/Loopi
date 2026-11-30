package com.antoniovass.loopi.model

import java.time.DayOfWeek
import java.time.LocalDateTime

/**
 * Focus Mode that switches itself on at set times.
 * Times are minutes after midnight. If [endMinute] <= [startMinute] the schedule runs overnight
 * (e.g. 22:00–07:00 ends the next morning).
 */
data class FocusSchedule(
    val id: Long,
    val name: String,
    val days: Set<DayOfWeek>,
    val startMinute: Int,
    val endMinute: Int,
    val enabled: Boolean = true,
) {
    val overnight: Boolean get() = endMinute <= startMinute

    fun isActiveAt(now: LocalDateTime): Boolean {
        if (!enabled || days.isEmpty()) return false
        val minute = now.hour * 60 + now.minute
        val today = now.dayOfWeek
        val yesterday = today.minus(1)
        return if (!overnight) {
            today in days && minute >= startMinute && minute < endMinute
        } else {
            (today in days && minute >= startMinute) || (yesterday in days && minute < endMinute)
        }
    }

    fun timeRange(): String = "${formatTime(startMinute)}–${formatTime(endMinute)}"

    fun daysLabel(): String = when {
        days.size == 7 -> "Every day"
        days == WEEKDAYS -> "Weekdays"
        days == WEEKEND -> "Weekends"
        else -> DayOfWeek.values().filter { it in days }.joinToString(" ") { it.shortName() }
    }

    companion object {
        const val MAX = 3
        val WEEKDAYS = setOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
        )
        val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

        fun formatTime(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

        fun workHours() = FocusSchedule(newId(), "Work hours", WEEKDAYS, 9 * 60, 17 * 60)
        fun bedtime() = FocusSchedule(newId(), "Bedtime", DayOfWeek.values().toSet(), 22 * 60, 7 * 60)
        fun custom() = FocusSchedule(newId(), "My schedule", WEEKDAYS, 18 * 60, 20 * 60)

        private fun newId() = System.currentTimeMillis()
    }
}

fun DayOfWeek.shortName(): String = name.take(3).lowercase().replaceFirstChar { it.uppercase() }
fun DayOfWeek.letter(): String = name.take(1)
