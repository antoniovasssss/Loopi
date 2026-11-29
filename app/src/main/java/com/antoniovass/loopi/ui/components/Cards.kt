package com.antoniovass.loopi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.antoniovass.loopi.model.AppUsage
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.Surface2
import com.antoniovass.loopi.ui.theme.TextSecondary
import com.antoniovass.loopi.ui.theme.Track

val CardShape = RoundedCornerShape(24.dp)

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = CardShape, color = Surface1) {
        Column(Modifier.padding(20.dp)) { content() }
    }
}

/** Coloured text badge used instead of third-party logos. */
@Composable
fun AppBadge(label: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AppUsageRow(usage: AppUsage, maxMinutes: Int, modifier: Modifier = Modifier) {
    val accent = Color(usage.app.accentArgb)
    val fraction = if (maxMinutes > 0) (usage.minutes.toFloat() / maxMinutes).coerceIn(0f, 1f) else 0f

    Column(modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppBadge(usage.app.shortLabel, accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(usage.app.displayName, style = MaterialTheme.typography.titleMedium)
                Text("${usage.swipes} swipes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text("${usage.minutes} min", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        // Custom bar (avoids Material progress-indicator API differences between versions).
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Track),
        ) {
            if (fraction > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}

@Composable
fun StatChip(icon: ImageVector, text: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = Surface2) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun FocusModeCard(enabled: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (enabled) Mint.copy(alpha = 0.18f) else Surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = if (enabled) Mint else TextSecondary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Focus Mode", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (enabled) "All feeds blocked" else "Block every feed instantly",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = loopiSwitchColors(),
            )
        }
    }
}

@Composable
fun loopiSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Ink,
    checkedTrackColor = Mint,
    uncheckedThumbColor = TextSecondary,
    uncheckedTrackColor = Surface2,
    uncheckedBorderColor = TextSecondary,
)
