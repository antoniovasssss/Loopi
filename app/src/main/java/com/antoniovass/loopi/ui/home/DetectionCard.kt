package com.antoniovass.loopi.ui.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.antoniovass.loopi.service.LiveStatus
import com.antoniovass.loopi.ui.components.SectionCard
import com.antoniovass.loopi.ui.theme.Amber
import com.antoniovass.loopi.ui.theme.Coral
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shows whether feed detection is on, what's being watched now, and recent events (for testing M2). */
@Composable
fun DetectionCard(status: LiveStatus, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showDisclosure by rememberSaveable { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    SectionCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(if (status.serviceRunning) Mint else Coral, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                if (status.serviceRunning) "Feed detection on" else "Feed detection off",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Spacer(Modifier.height(6.dp))

        if (!status.serviceRunning) {
            Text(
                "Loopi needs Accessibility access to know when a Shorts, Reels or TikTok feed is open.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { showDisclosure = true },
                colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink),
            ) { Text("Turn on") }
        } else {
            val feed = status.currentFeed
            Text(
                if (feed != null) "Watching ${feed.displayName} · ${status.sessionSwipes} swipes" else "No feed open right now",
                style = MaterialTheme.typography.bodyMedium,
                color = if (feed != null) Amber else TextSecondary,
            )
            if (status.recent.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Recent activity", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Column {
                    status.recent.take(6).forEach { event ->
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text(
                                timeFormat.format(Date(event.timeMillis)),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.width(70.dp),
                            )
                            Text(event.text, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onDismiss = { showDisclosure = false },
            onAgree = {
                showDisclosure = false
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } catch (_: ActivityNotFoundException) {
                    // Very rare; nothing else to open.
                }
            },
        )
    }
}

/**
 * Prominent disclosure shown BEFORE sending the user to Accessibility settings.
 * Required by Google Play for apps that use the Accessibility API but aren't accessibility tools.
 */
@Composable
private fun AccessibilityDisclosureDialog(onDismiss: () -> Unit, onAgree: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text("Loopi uses Accessibility") },
        text = {
            Column {
                Text(
                    "Loopi uses the Accessibility Service API to detect when a short-form video feed " +
                        "(YouTube Shorts, Instagram Reels, TikTok, X, Facebook Reels) is on your screen. " +
                        "This lets Loopi track your time and swipes and enforce the limits you set.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Loopi does not read your messages, passwords or anything you type. " +
                        "All data stays on your phone and is never sent anywhere.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "On the next screen: Installed apps → Loopi feed detection → turn it on.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        },
        confirmButton = { TextButton(onClick = onAgree) { Text("Agree & continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } },
    )
}
