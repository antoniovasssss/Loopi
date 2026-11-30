package com.antoniovass.loopi.model

import java.time.LocalDate

/**
 * Apps whose short-form feeds we track. Brand logos are NOT used (trademarks);
 * the UI shows [shortLabel] in a coloured badge instead.
 */
enum class TrackedApp(
    val displayName: String,
    val shortLabel: String,
    val accentArgb: Long,
    val packageName: String,
    /** Rough data use while scrolling, in MB per minute (estimate, typical mobile video quality). */
    val mbPerMinute: Double,
) {
    YOUTUBE_SHORTS("YouTube Shorts", "YT", 0xFFFF4E45, "com.google.android.youtube", 7.0),
    INSTAGRAM_REELS("Instagram Reels", "IG", 0xFFE1306C, "com.instagram.android", 9.0),
    TIKTOK("TikTok", "TT", 0xFF25F4EE, "com.zhiliaoapp.musically", 10.0),
    X("X", "X", 0xFFE7E9EA, "com.twitter.android", 4.0),
    FACEBOOK_REELS("Facebook Reels", "FB", 0xFF4C8DFF, "com.facebook.katana", 8.0),
}

/** Today's usage for one app. Time is stored in seconds so short sessions still count. */
data class AppUsage(
    val app: TrackedApp,
    val seconds: Int,
    val swipes: Int,
) {
    val minutes: Int get() = seconds / 60
    val dataMb: Double get() = seconds / 60.0 * app.mbPerMinute
}

/** One finished day, kept for the data counter and the weekly report. */
data class DayRecord(
    val date: LocalDate,
    val seconds: Map<TrackedApp, Int>,
    val swipes: Map<TrackedApp, Int>,
    val lockouts: Int,
) {
    val totalSeconds: Int get() = seconds.values.sum()
    val totalSwipes: Int get() = swipes.values.sum()
    val dataMb: Double get() = seconds.entries.sumOf { (app, s) -> s / 60.0 * app.mbPerMinute }
}

data class Limits(
    val dailyMinutes: Int = 60,
    val sessionMinutes: Int = 15,
    val cooldownMinutes: Int = 5,
)

data class UserSettings(
    val limits: Limits = Limits(),
    val focusMode: Boolean = false,
    val breakMode: Boolean = false,
    val streakDays: Int = 0,
)
