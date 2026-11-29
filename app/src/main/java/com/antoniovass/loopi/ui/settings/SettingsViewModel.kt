package com.antoniovass.loopi.ui.settings

import androidx.lifecycle.ViewModel
import com.antoniovass.loopi.data.FakeUsageRepository
import com.antoniovass.loopi.data.UsageRepository
import com.antoniovass.loopi.model.UserSettings
import kotlinx.coroutines.flow.StateFlow

enum class LimitType(val title: String, val range: IntRange, val step: Int) {
    DAILY("Daily limit", 10..240, 5),
    SESSION("Session limit", 5..60, 5),
    COOLDOWN("Cooldown", 1..30, 1),
}

class SettingsViewModel(
    private val repo: UsageRepository = FakeUsageRepository,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repo.settings

    fun onBreakModeChange(on: Boolean) = repo.setBreakMode(on)

    fun onLimitChange(type: LimitType, minutes: Int) {
        val current = repo.settings.value.limits
        repo.updateLimits(
            when (type) {
                LimitType.DAILY -> current.copy(dailyMinutes = minutes)
                LimitType.SESSION -> current.copy(sessionMinutes = minutes)
                LimitType.COOLDOWN -> current.copy(cooldownMinutes = minutes)
            },
        )
    }
}
