package com.antoniovass.loopi.ui.report

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antoniovass.loopi.data.DataStats
import com.antoniovass.loopi.data.UsageStore
import com.antoniovass.loopi.data.WeekReport
import com.antoniovass.loopi.data.WeeklyReport
import com.antoniovass.loopi.ui.components.AppIcon
import com.antoniovass.loopi.ui.theme.Coral
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.Surface2
import com.antoniovass.loopi.ui.theme.TextSecondary
import com.antoniovass.loopi.ui.theme.Track

private val CardShape = RoundedCornerShape(24.dp)

/** Collects everything needed and builds this week's report. */
@Composable
fun rememberWeekReport(): WeekReport {
    val history by UsageStore.history.collectAsStateWithLifecycle()
    val usage by UsageStore.usage.collectAsStateWithLifecycle()
    val lockouts by UsageStore.lockoutsToday.collectAsStateWithLifecycle()
    val settings by UsageStore.settings.collectAsStateWithLifecycle()
    return WeeklyReport.build(history, usage, lockouts, settings.limits.dailyMinutes, settings.streakDays)
}

// ---------------------------------------------------------------- Home card

@Composable
fun WeeklyReportCard(report: WeekReport, onClick: () -> Unit) {
    Surface(shape = CardShape, color = Surface1, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(Surface2, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.BarChart, contentDescription = null, tint = Mint)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Weekly report", style = MaterialTheme.typography.titleLarge)
                Text(
                    "This week: ${WeeklyReport.formatDuration(report.totalSeconds)} · tap to see & share",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
        }
    }
}

// ---------------------------------------------------------------- Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(onBack: () -> Unit) {
    val report = rememberWeekReport()
    val context = LocalContext.current

    Scaffold(
        containerColor = Ink,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Weekly report", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            item { Hero(report) }
            item { Bars(report) }
            item { StatGrid(report) }
            report.topApp?.let { app ->
                item {
                    Surface(shape = CardShape, color = Surface1, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Most scrolled", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(app.displayName, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                WeeklyReport.formatDuration(report.appSeconds[app] ?: 0),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { ShareCard.share(context, report) },
                    colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Share my week", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Hero(report: WeekReport) {
    val change = report.changePercent
    Column {
        Text(report.rangeLabel, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(WeeklyReport.formatDuration(report.totalSeconds), style = MaterialTheme.typography.displayLarge)
        Text("on short-form feeds this week", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        val (text, color) = when {
            change == null -> "Your first week with Loopi" to Mint
            change < 0 -> "↓ ${-change}% less than last week" to Mint
            change > 0 -> "↑ $change% more than last week" to Coral
            else -> "Same as last week" to TextSecondary
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Bars(report: WeekReport) {
    val limit = report.dailyLimitMinutes * 60
    val max = maxOf(report.days.maxOf { it.seconds }, limit, 60)
    Surface(shape = CardShape, color = Surface1, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(
                Modifier.fillMaxWidth().height(160.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                report.days.forEachIndexed { i, d ->
                    val fraction = (d.seconds.toFloat() / max).coerceIn(0f, 1f)
                    val color: Color = if (d.seconds > limit) Coral else Mint
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .width(22.dp)
                                .fillMaxHeight()
                                .background(Track, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (d.seconds > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(fraction.coerceAtLeast(0.06f))
                                        .background(if (i == 6) color else color.copy(alpha = 0.75f), RoundedCornerShape(8.dp)),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                report.days.forEachIndexed { i, d ->
                    Text(
                        d.date.dayOfWeek.name.take(1),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (i == 6) MaterialTheme.colorScheme.onSurface else TextSecondary,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Coral = over your ${report.dailyLimitMinutes} min daily limit",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun StatGrid(report: WeekReport) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("${report.totalSwipes}", "swipes", Modifier.weight(1f))
            StatTile("${report.totalLockouts}", "times Loopi closed a feed", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("${report.daysUnderLimit}/7", "days under your limit", Modifier.weight(1f))
            StatTile("≈ ${DataStats.format(report.dataMb)}", "data on feeds", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = Surface1, modifier = modifier) {
        Column(Modifier.padding(18.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
