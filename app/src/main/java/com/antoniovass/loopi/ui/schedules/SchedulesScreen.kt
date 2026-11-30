package com.antoniovass.loopi.ui.schedules

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antoniovass.loopi.data.UsageStore
import com.antoniovass.loopi.model.FocusSchedule
import com.antoniovass.loopi.model.letter
import com.antoniovass.loopi.ui.theme.Coral
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Outline
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.Surface2
import com.antoniovass.loopi.ui.theme.TextSecondary
import java.time.DayOfWeek
import java.time.LocalDateTime

private val CardShape = RoundedCornerShape(24.dp)

@Composable
private fun loopiSwitch() = SwitchDefaults.colors(
    checkedThumbColor = Ink,
    checkedTrackColor = Mint,
    uncheckedThumbColor = TextSecondary,
    uncheckedTrackColor = Surface2,
    uncheckedBorderColor = TextSecondary,
)

// ---------------------------------------------------------------- Home card

/** Small card on the home screen: shows the active/next schedule and opens the schedules screen. */
@Composable
fun SchedulesCard(schedules: List<FocusSchedule>, now: LocalDateTime, onClick: () -> Unit) {
    val active = schedules.firstOrNull { it.isActiveAt(now) }
    val firstOn = schedules.firstOrNull { it.enabled }
    val subtitle = when {
        active != null -> "Active now: ${active.name} until ${FocusSchedule.formatTime(active.endMinute)}"
        firstOn != null -> "${firstOn.name} · ${firstOn.daysLabel()} ${firstOn.timeRange()}"
        else -> "Turn on Focus Mode automatically"
    }
    Surface(shape = CardShape, color = Surface1, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(if (active != null) Mint.copy(alpha = 0.18f) else Surface2, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = if (active != null) Mint else TextSecondary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Focus schedules", style = MaterialTheme.typography.titleLarge)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (active != null) Mint else TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
        }
    }
}

// ---------------------------------------------------------------- Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulesScreen(onBack: () -> Unit) {
    val schedules by UsageStore.schedules.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<FocusSchedule?>(null) }
    val now = LocalDateTime.now()

    Scaffold(
        containerColor = Ink,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Focus schedules", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Focus Mode turns on by itself at these times. Shorts, Reels, TikTok, X and Facebook close while a schedule is active.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }

            items(schedules, key = { it.id }) { schedule ->
                ScheduleRow(
                    schedule = schedule,
                    activeNow = schedule.isActiveAt(now),
                    onToggle = { UsageStore.saveSchedule(schedule.copy(enabled = it)) },
                    onClick = { editing = schedule },
                )
            }

            if (schedules.size < FocusSchedule.MAX) {
                item {
                    Text(
                        "ADD A SCHEDULE",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp),
                    )
                }
                item { PresetRow(Icons.Filled.Work, "Work hours", "Weekdays 09:00–17:00") { editing = FocusSchedule.workHours() } }
                item { PresetRow(Icons.Filled.Bedtime, "Bedtime", "Every day 22:00–07:00") { editing = FocusSchedule.bedtime() } }
                item { PresetRow(Icons.Filled.Add, "Custom", "Pick your own days and times") { editing = FocusSchedule.custom() } }
            } else {
                item {
                    Text(
                        "You can have up to ${FocusSchedule.MAX} schedules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }

    editing?.let { schedule ->
        ScheduleEditor(
            initial = schedule,
            isNew = schedules.none { it.id == schedule.id },
            onDismiss = { editing = null },
            onSave = {
                UsageStore.saveSchedule(it)
                editing = null
            },
            onDelete = {
                UsageStore.deleteSchedule(schedule.id)
                editing = null
            },
        )
    }
}

@Composable
private fun ScheduleRow(
    schedule: FocusSchedule,
    activeNow: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        shape = CardShape,
        color = Surface1,
        border = if (activeNow) BorderStroke(1.5.dp, Mint) else null,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(schedule.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${schedule.daysLabel()} · ${schedule.timeRange()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                if (activeNow) {
                    Text("Active now", style = MaterialTheme.typography.labelLarge, color = Mint)
                }
            }
            Switch(checked = schedule.enabled, onCheckedChange = onToggle, colors = loopiSwitch())
        }
    }
}

@Composable
private fun PresetRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        shape = CardShape,
        color = Surface1,
        border = BorderStroke(1.dp, Outline),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Mint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Icon(Icons.Filled.Add, contentDescription = "Add $title", tint = TextSecondary)
        }
    }
}

// ---------------------------------------------------------------- Editor

private enum class Picking { NONE, START, END }

@Composable
private fun ScheduleEditor(
    initial: FocusSchedule,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (FocusSchedule) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var days by remember(initial.id) { mutableStateOf(initial.days) }
    var start by remember(initial.id) { mutableIntStateOf(initial.startMinute) }
    var end by remember(initial.id) { mutableIntStateOf(initial.endMinute) }
    var picking by remember { mutableStateOf(Picking.NONE) }

    val error = when {
        days.isEmpty() -> "Pick at least one day."
        start == end -> "Start and end can't be the same time."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text(if (isNew) "New schedule" else "Edit schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Days", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.values().forEach { day ->
                        val on = day in days
                        Box(
                            Modifier
                                .size(34.dp)
                                .background(if (on) Mint else Surface2, CircleShape)
                                .clickable { days = if (on) days - day else days + day },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                day.letter(),
                                color = if (on) Ink else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeBox("From", start, Modifier.weight(1f)) { picking = Picking.START }
                    TimeBox("Until", end, Modifier.weight(1f)) { picking = Picking.END }
                }
                if (end < start) {
                    Text("Runs overnight, ends the next morning.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = Coral)
                }
                if (!isNew) {
                    TextButton(onClick = onDelete) { Text("Delete schedule", color = Coral) }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = error == null,
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim().ifEmpty { "Schedule" },
                            days = days,
                            startMinute = start,
                            endMinute = end,
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    when (picking) {
        Picking.START -> TimeDialog(start, onDismiss = { picking = Picking.NONE }) { start = it; picking = Picking.NONE }
        Picking.END -> TimeDialog(end, onDismiss = { picking = Picking.NONE }) { end = it; picking = Picking.NONE }
        Picking.NONE -> Unit
    }
}

@Composable
private fun TimeBox(label: String, minute: Int, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Surface2,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(2.dp))
            Text(FocusSchedule.formatTime(minute), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(minute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
