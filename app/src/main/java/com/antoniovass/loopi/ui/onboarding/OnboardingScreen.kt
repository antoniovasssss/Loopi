package com.antoniovass.loopi.ui.onboarding

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.antoniovass.loopi.service.DetectionState
import com.antoniovass.loopi.ui.theme.Ink
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.Surface1
import com.antoniovass.loopi.ui.theme.Surface2
import com.antoniovass.loopi.ui.theme.TextSecondary

/** Remembers that setup is finished and when the disclosure was accepted. */
object OnboardingPrefs {
    private const val PREFS = "loopi_onboarding"
    private const val KEY_DONE = "done"
    private const val KEY_CONSENT_AT = "consent_at"

    fun isDone(context: Context) = prefs(context).getBoolean(KEY_DONE, false)
    fun setDone(context: Context) = prefs(context).edit().putBoolean(KEY_DONE, true).apply()
    fun recordConsent(context: Context) =
        prefs(context).edit().putLong(KEY_CONSENT_AT, System.currentTimeMillis()).apply()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

private enum class Step { WELCOME, DISCLOSURE, ENABLE, NOTIFICATIONS, DONE }

/** First-run setup. Calls [onFinished] when the user reaches the home screen. */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    val live by DetectionState.status.collectAsStateWithLifecycle()

    fun notificationsGranted() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun afterEnable() {
        step = if (notificationsGranted()) Step.DONE else Step.NOTIFICATIONS
    }

    // When the user comes back from Settings with detection switched on, move on automatically.
    LaunchedEffect(step, live.serviceRunning) {
        if (step == Step.ENABLE && live.serviceRunning) afterEnable()
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        step = Step.DONE
    }

    BackHandler(enabled = step != Step.WELCOME) {
        step = when (step) {
            Step.DISCLOSURE -> Step.WELCOME
            Step.ENABLE -> Step.DISCLOSURE
            else -> step
        }
    }

    Surface(
        color = Ink,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize(),
    ) {
        AnimatedContent(
            modifier = Modifier.safeDrawingPadding(),
            targetState = step,
            transitionSpec = { (fadeIn() + slideInHorizontally { it / 6 }) togetherWith fadeOut() },
            label = "onboarding",
        ) { s ->
            when (s) {
                Step.WELCOME -> Page(
                    icon = Icons.Filled.Timer,
                    title = "Break the scroll loop",
                    body = "Loopi tracks your time on YouTube Shorts, Instagram Reels, TikTok, X and Facebook Reels, " +
                        "and closes the feed when you hit your limit or turn on Focus Mode.",
                    primary = "Get started",
                    onPrimary = { step = Step.DISCLOSURE },
                ) {
                    Bullet(Icons.Filled.Timer, "Daily and session limits")
                    Bullet(Icons.Filled.Lock, "Focus Mode and focus schedules")
                    Bullet(Icons.Filled.VisibilityOff, "Private: your data never leaves your phone")
                }

                Step.DISCLOSURE -> Page(
                    icon = Icons.Filled.Accessibility,
                    title = "Loopi uses Accessibility",
                    body = "To work, Loopi needs Android's Accessibility Service permission. Here's exactly what it does:",
                    primary = "Agree & continue",
                    onPrimary = {
                        OnboardingPrefs.recordConsent(context)
                        step = Step.ENABLE
                    },
                    secondary = "Not now",
                    onSecondary = {
                        OnboardingPrefs.setDone(context)
                        onFinished()
                    },
                ) {
                    Disclosure(
                        Icons.Filled.Visibility,
                        "What Loopi reads",
                        "Only which app is open, and whether a short-video feed (Shorts, Reels, TikTok, X, Facebook Reels) is on screen.",
                    )
                    Disclosure(
                        Icons.Filled.Timer,
                        "Why",
                        "To count your time and swipes on those feeds, and to close the feed when Focus Mode is on or a limit is reached.",
                    )
                    Disclosure(
                        Icons.Filled.Lock,
                        "What Loopi never does",
                        "It doesn't read your messages, passwords or anything you type. Nothing is collected, sold or sent anywhere. All data stays on your phone.",
                    )
                }

                Step.ENABLE -> Page(
                    icon = Icons.Filled.Accessibility,
                    title = "Turn on feed detection",
                    body = "On the next screen:\n1. Tap Installed apps\n2. Tap Loopi feed detection\n3. Switch it on and tap Allow\n\nThen come back here.",
                    primary = if (live.serviceRunning) "Continue" else "Open settings",
                    onPrimary = {
                        if (live.serviceRunning) {
                            afterEnable()
                        } else {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                    },
                    secondary = "Skip for now",
                    onSecondary = { afterEnable() },
                ) {
                    Status(on = live.serviceRunning)
                }

                Step.NOTIFICATIONS -> Page(
                    icon = Icons.Filled.Notifications,
                    title = "One last thing",
                    body = "Allow notifications so Loopi can play a sound and tell you why a feed was closed.",
                    primary = "Allow notifications",
                    onPrimary = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            step = Step.DONE
                        }
                    },
                    secondary = "Skip",
                    onSecondary = { step = Step.DONE },
                )

                Step.DONE -> Page(
                    icon = Icons.Filled.CheckCircle,
                    title = "You're all set",
                    body = "Set your daily limit in Settings, or turn on Focus Mode whenever you need to focus.",
                    primary = "Start using Loopi",
                    onPrimary = {
                        OnboardingPrefs.setDone(context)
                        onFinished()
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Building blocks

@Composable
private fun Page(
    icon: ImageVector,
    title: String,
    body: String,
    primary: String,
    onPrimary: () -> Unit,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    content: @Composable () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(32.dp))
            Box(Modifier.size(72.dp).background(Surface2, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text(
                title,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize), color = TextSecondary)
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
        Button(
            onClick = onPrimary,
            colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(primary, fontWeight = FontWeight.Bold) }
        if (secondary != null) {
            TextButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth()) {
                Text(secondary, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun Bullet(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun Disclosure(icon: ImageVector, title: String, text: String) {
    Surface(shape = RoundedCornerShape(20.dp), color = Surface1, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun Status(on: Boolean) {
    Surface(shape = RoundedCornerShape(20.dp), color = Surface1, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(if (on) Mint else MaterialTheme.colorScheme.error, CircleShape))
            Spacer(Modifier.width(10.dp))
            Text(
                if (on) "Feed detection is on" else "Feed detection is off",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
