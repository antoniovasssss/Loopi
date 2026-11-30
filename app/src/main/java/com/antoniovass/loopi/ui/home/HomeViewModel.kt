package com.antoniovass.loopi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.antoniovass.loopi.data.UsageRepository
import com.antoniovass.loopi.data.UsageStore
import com.antoniovass.loopi.model.AppUsage
import com.antoniovass.loopi.model.Limits
import com.antoniovass.loopi.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val usage: List<AppUsage>,
    val limits: Limits,
    val focusMode: Boolean,
    val breakMode: Boolean,
    val streakDays: Int,
) {
    val totalSeconds: Int get() = usage.sumOf { it.seconds }
    val totalMinutes: Int get() = totalSeconds / 60
    val totalSwipes: Int get() = usage.sumOf { it.swipes }
    val maxAppMinutes: Int get() = usage.maxOfOrNull { it.minutes } ?: 0

    companion object {
        fun from(usage: List<AppUsage>, settings: UserSettings) = HomeUiState(
            usage = usage.sortedByDescending { it.seconds },
            limits = settings.limits,
            focusMode = settings.focusMode,
            breakMode = settings.breakMode,
            streakDays = settings.streakDays,
        )
    }
}

// All params have defaults, so the default viewModel() factory can create it.
class HomeViewModel(
    private val repo: UsageRepository = UsageStore,
) : ViewModel() {

    init {
        repo.refresh()
    }

    val uiState: StateFlow<HomeUiState> =
        combine(repo.usage, repo.settings, HomeUiState::from)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState.from(repo.usage.value, repo.settings.value),
            )

    fun onFocusModeChange(on: Boolean) = repo.setFocusMode(on)
}
