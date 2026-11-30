package com.antoniovass.loopi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.antoniovass.loopi.data.DataStats
import com.antoniovass.loopi.model.DayRecord
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.Surface2
import com.antoniovass.loopi.ui.theme.TextSecondary

/** Data used on feeds today + data saved this week vs your normal habit. */
@Composable
fun DataSavedCard(todayMb: Double, history: List<DayRecord>, modifier: Modifier = Modifier) {
    val savedWeek = DataStats.savedThisWeekMb(history)
    val savedAll = DataStats.savedAllTimeMb(history)

    Surface(shape = RoundedCornerShape(24.dp), color = Surface1, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(Surface2, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.SignalCellularAlt, contentDescription = null, tint = Mint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text("Data", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(16.dp))
            Row {
                Stat("Used on feeds today", "≈ ${DataStats.format(todayMb)}", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                if (savedWeek != null) {
                    Stat("Saved this week", "≈ ${DataStats.format(savedWeek)}", Mint, Modifier.weight(1f))
                } else {
                    Stat(
                        "Saved this week",
                        "Learning…",
                        TextSecondary,
                        Modifier.weight(1f),
                        note = "Day ${DataStats.learningDay(history)} of ${DataStats.BASELINE_DAYS}",
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                when {
                    savedAll != null && savedAll > 0 -> "≈ ${DataStats.format(savedAll)} saved since you started. "
                    else -> ""
                } + "Estimates, compared with your first ${DataStats.BASELINE_DAYS} days.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier, note: String? = null) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
