package com.antoniovass.loopi.data

import com.antoniovass.loopi.model.AppUsage
import com.antoniovass.loopi.model.Limits
import com.antoniovass.loopi.model.TrackedApp
import com.antoniovass.loopi.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface UsageRepository {
    val usage: StateFlow<List<AppUsage>>
    val settings: StateFlow<UserSettings>
    fun setFocusMode(on: Boolean)
    fun setBreakMode(on: Boolean)
    fun updateLimits(limits: Limits)

    /** Start a new day if the date has changed. */
    fun refresh() = Unit
}

/** Sample data for @Preview screens only. The real app uses [UsageStore]. */
object FakeUsageRepository : UsageRepository {

    val sampleUsage = listOf(
        AppUsage(TrackedApp.YOUTUBE_SHORTS, seconds = 12 * 60, swipes = 48),
        AppUsage(TrackedApp.X, seconds = 9 * 60, swipes = 22),
        AppUsage(TrackedApp.INSTAGRAM_REELS, seconds = 6 * 60, swipes = 31),
        AppUsage(TrackedApp.TIKTOK, seconds = 3 * 60, swipes = 19),
        AppUsage(TrackedApp.FACEBOOK_REELS, seconds = 0, swipes = 0),
    )

    private val _usage = MutableStateFlow(sampleUsage)
    override val usage: StateFlow<List<AppUsage>> = _usage.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings(streakDays = 4))
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    override fun setFocusMode(on: Boolean) = _settings.update { it.copy(focusMode = on) }

    override fun setBreakMode(on: Boolean) = _settings.update { it.copy(breakMode = on) }

    override fun updateLimits(limits: Limits) = _settings.update { it.copy(limits = limits) }
}
