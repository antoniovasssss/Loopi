package com.antoniovass.loopi.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antoniovass.loopi.AppInfo
import com.antoniovass.loopi.model.UserSettings
import com.antoniovass.loopi.ui.components.CardShape
import com.antoniovass.loopi.ui.components.loopiSwitchColors
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Outline
import com.antoniovass.loopi.ui.theme.LoopiTheme
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.Surface2
import com.antoniovass.loopi.ui.theme.TextSecondary
import com.antoniovass.loopi.ui.theme.Track
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsContent(
        settings = settings,
        onBack = onBack,
        onBreakModeChange = viewModel::onBreakModeChange,
        onLimitChange = viewModel::onLimitChange,
        onOpenPrivacyPolicy = { /* TODO M8: open hosted privacy policy URL */ },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    settings: UserSettings,
    onBack: () -> Unit,
    onBreakModeChange: (Boolean) -> Unit,
    onLimitChange: (LimitType, Int) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<LimitType?>(null) }
    val limits = settings.limits

    Scaffold(
        containerColor = Ink,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionHeader("Limits") }
            item {
                SettingsGroup {
                    SettingsRow(Icons.Filled.Timer, "Daily limit", "${limits.dailyMinutes} minutes", onClick = { editing = LimitType.DAILY })
                    RowDivider()
                    SettingsRow(Icons.Filled.HourglassBottom, "Session limit", "${limits.sessionMinutes} minutes", onClick = { editing = LimitType.SESSION })
                    RowDivider()
                    SettingsRow(Icons.Filled.AcUnit, "Cooldown", "${limits.cooldownMinutes} minutes", onClick = { editing = LimitType.COOLDOWN })
                }
            }

            item { SectionHeader("Controls") }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Filled.Pause,
                        title = "Break Mode",
                        subtitle = "Pause all tracking and blocking",
                        onClick = { onBreakModeChange(!settings.breakMode) },
                        trailing = {
                            Switch(
                                checked = settings.breakMode,
                                onCheckedChange = onBreakModeChange,
                                colors = loopiSwitchColors(),
                            )
                        },
                    )
                }
            }

            item { SectionHeader("About") }
            item {
                SettingsGroup {
                    SettingsRow(Icons.Filled.Shield, "Privacy policy", "Your data never leaves this phone", onClick = onOpenPrivacyPolicy)
                    RowDivider()
                    SettingsRow(Icons.Filled.Info, "Version", AppInfo.VERSION, onClick = null, trailing = {})
                }
            }
        }
    }

    editing?.let { type ->
        val current = when (type) {
            LimitType.DAILY -> limits.dailyMinutes
            LimitType.SESSION -> limits.sessionMinutes
            LimitType.COOLDOWN -> limits.cooldownMinutes
        }
        LimitDialog(
            type = type,
            initial = current,
            onDismiss = { editing = null },
            onConfirm = { minutes ->
                onLimitChange(type, minutes)
                editing = null
            },
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Surface(shape = CardShape, color = Surface1, modifier = Modifier.fillMaxWidth()) {
        Column { content() }
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(color = Outline, modifier = Modifier.padding(start = 72.dp))

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    trailing: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    },
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(Surface2, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        trailing()
    }
}

@Composable
private fun LimitDialog(
    type: LimitType,
    initial: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var value by remember(type) { mutableFloatStateOf(initial.toFloat()) }
    val stepCount = (type.range.last - type.range.first) / type.step - 1

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text(type.title) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${value.roundToInt()} min", style = MaterialTheme.typography.displayLarge)
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = type.range.first.toFloat()..type.range.last.toFloat(),
                    steps = stepCount.coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = Mint,
                        activeTrackColor = Mint,
                        inactiveTrackColor = Track,
                    ),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(value.roundToInt()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0E14, heightDp = 900)
@Composable
private fun SettingsPreview() {
    LoopiTheme {
        SettingsContent(
            settings = UserSettings(),
            onBack = {},
            onBreakModeChange = {},
            onLimitChange = { _, _ -> },
            onOpenPrivacyPolicy = {},
        )
    }
}
