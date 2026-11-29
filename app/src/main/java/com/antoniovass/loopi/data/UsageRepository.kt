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
}

/**
 * Milestone 1: in-memory fake data so the UI can be built and previewed.
 * Replaced by a Room/DataStore-backed implementation (injected with Hilt) in M3.
 */
object FakeUsageRepository : UsageRepository {

    val sampleUsage = listOf(
        AppUsage(TrackedApp.YOUTUBE_SHORTS, minutes = 12, swipes = 48),
        AppUsage(TrackedApp.X, minutes = 9, swipes = 22),
        AppUsage(TrackedApp.INSTAGRAM_REELS, minutes = 6, swipes = 31),
        AppUsage(TrackedApp.TIKTOK, minutes = 3, swipes = 19),
        AppUsage(TrackedApp.FACEBOOK_REELS, minutes = 0, swipes = 0),
    )

    private val _usage = MutableStateFlow(sampleUsage)
    override val usage: StateFlow<List<AppUsage>> = _usage.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings(streakDays = 4))
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    override fun setFocusMode(on: Boolean) = _settings.update { it.copy(focusMode = on) }

    override fun setBreakMode(on: Boolean) = _settings.update { it.copy(breakMode = on) }

    override fun updateLimits(limits: Limits) = _settings.update { it.copy(limits = limits) }
}
