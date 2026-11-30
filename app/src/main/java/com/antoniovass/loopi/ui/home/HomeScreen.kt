package com.antoniovass.loopi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antoniovass.loopi.AppInfo
import com.antoniovass.loopi.data.FakeUsageRepository
import com.antoniovass.loopi.data.UsageStore
import com.antoniovass.loopi.model.DayRecord
import com.antoniovass.loopi.model.FocusSchedule
import com.antoniovass.loopi.model.UserSettings
import com.antoniovass.loopi.ui.schedules.SchedulesCard
import com.antoniovass.loopi.data.WeekReport
import com.antoniovass.loopi.ui.report.WeeklyReportCard
import com.antoniovass.loopi.ui.report.rememberWeekReport
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import androidx.compose.runtime.produceState
import com.antoniovass.loopi.service.DetectionState
import com.antoniovass.loopi.service.LiveStatus
import com.antoniovass.loopi.ui.components.AppUsageRow
import com.antoniovass.loopi.ui.components.FocusModeCard
import com.antoniovass.loopi.ui.components.SectionCard
import com.antoniovass.loopi.ui.components.StatChip
import com.antoniovass.loopi.ui.components.UsageRing
import com.antoniovass.loopi.ui.components.ringColorFor
import com.antoniovass.loopi.ui.theme.Amber
import com.antoniovass.loopi.ui.theme.Coral
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.LoopiTheme
import com.antoniovass.loopi.ui.theme.TextSecondary
import com.antoniovass.loopi.ui.theme.Violet

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenSchedules: () -> Unit,
    onOpenReport: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val live by DetectionState.status.collectAsStateWithLifecycle()
    val schedules by UsageStore.schedules.collectAsStateWithLifecycle()
    val history by UsageStore.history.collectAsStateWithLifecycle()
    // Re-check every 30 s so "Active now" appears/disappears on time.
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            delay(30_000)
            value = LocalDateTime.now()
        }
    }
    val report = rememberWeekReport()
    HomeContent(
        state = state,
        live = live,
        report = report,
        onOpenReport = onOpenReport,
        schedules = schedules,
        history = history,
        now = now,
        onFocusModeChange = viewModel::onFocusModeChange,
        onOpenSettings = onOpenSettings,
        onOpenSchedules = onOpenSchedules,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    live: LiveStatus = LiveStatus(),
    report: WeekReport? = null,
    onOpenReport: () -> Unit = {},
    schedules: List<FocusSchedule> = emptyList(),
    history: List<DayRecord> = emptyList(),
    now: LocalDateTime = LocalDateTime.now(),
    onFocusModeChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSchedules: () -> Unit = {},
) {
    Scaffold(
        containerColor = Ink,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(AppInfo.NAME, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Ink),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                val fraction = if (state.limits.dailyMinutes > 0) {
                    state.totalMinutes.toFloat() / state.limits.dailyMinutes
                } else 0f
                val glow = ringColorFor(fraction.coerceIn(0f, 1f))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.radialGradient(listOf(glow.copy(alpha = 0.12f), Ink)))
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    UsageRing(
                        usedMinutes = state.totalMinutes,
                        limitMinutes = state.limits.dailyMinutes,
                        modifier = Modifier.fillMaxWidth(0.72f),
                    )
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    StatChip(Icons.Filled.LocalFireDepartment, "${state.streakDays}-day streak", Amber)
                    StatChip(Icons.Filled.TouchApp, "${state.totalSwipes} swipes today", Violet)
                }
            }

            item {
                DataSavedCard(todayMb = state.usage.sumOf { it.dataMb }, history = history)
            }

            // Only shown until feed detection is switched on (a one-time setup).
            if (!live.serviceRunning) {
                item { DetectionCard(status = live) }
            }

            if (state.breakMode) {
                item { BreakModeBanner() }
            }

            item {
                SectionCard {
                    Text("Today", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Session limit ${state.limits.sessionMinutes} min · cooldown ${state.limits.cooldownMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    state.usage.forEach { usage ->
                        AppUsageRow(usage = usage, maxMinutes = state.maxAppMinutes)
                    }
                }
            }

            item {
                FocusModeCard(enabled = state.focusMode, onToggle = onFocusModeChange)
            }

            item {
                SchedulesCard(schedules = schedules, now = now, onClick = onOpenSchedules)
            }

            report?.let { r ->
                item { WeeklyReportCard(report = r, onClick = onOpenReport) }
            }
        }
    }
}

@Composable
private fun BreakModeBanner() {
    Surface(shape = RoundedCornerShape(16.dp), color = Coral.copy(alpha = 0.12f)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.PauseCircle, contentDescription = null, tint = Coral)
            Spacer(Modifier.width(10.dp))
            Text(
                "Break Mode is on — tracking and blocking are paused.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0E14, heightDp = 1000)
@Composable
private fun HomePreview() {
    LoopiTheme {
        HomeContent(
            state = HomeUiState.from(FakeUsageRepository.sampleUsage, UserSettings(streakDays = 4)),
            onFocusModeChange = {},
            onOpenSettings = {},
        )
    }
}
