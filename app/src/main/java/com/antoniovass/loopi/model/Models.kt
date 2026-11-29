package com.antoniovass.loopi.model

/**
 * Apps whose short-form feeds we track. Brand logos are NOT used (trademarks);
 * the UI shows [shortLabel] in a coloured badge instead.
 */
enum class TrackedApp(
    val displayName: String,
    val shortLabel: String,
    val accentArgb: Long,
    val packageName: String,
) {
    YOUTUBE_SHORTS("YouTube Shorts", "YT", 0xFFFF4E45, "com.google.android.youtube"),
    INSTAGRAM_REELS("Instagram Reels", "IG", 0xFFE1306C, "com.instagram.android"),
    TIKTOK("TikTok", "TT", 0xFF25F4EE, "com.zhiliaoapp.musically"),
    X("X", "X", 0xFFE7E9EA, "com.twitter.android"),
    FACEBOOK_REELS("Facebook Reels", "FB", 0xFF4C8DFF, "com.facebook.katana"),
}

data class AppUsage(
    val app: TrackedApp,
    val minutes: Int,
    val swipes: Int,
)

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
