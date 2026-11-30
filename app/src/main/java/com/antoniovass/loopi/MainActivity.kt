package com.antoniovass.loopi

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.antoniovass.loopi.data.UsageStore
import com.antoniovass.loopi.service.LoopiNotifier
import com.antoniovass.loopi.ui.home.HomeScreen
import com.antoniovass.loopi.ui.schedules.SchedulesScreen
import com.antoniovass.loopi.ui.report.ReportScreen
import com.antoniovass.loopi.ui.settings.SettingsScreen
import com.antoniovass.loopi.ui.theme.LoopiTheme

/** Rename the app in one place (also update app_name in res/values/strings.xml). */
object AppInfo {
    const val NAME = "Loopi"
    const val VERSION = "1.0.0"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Load saved usage + settings before any screen reads them.
        UsageStore.init(applicationContext)
        LoopiNotifier.ensureChannel(this)
        askForNotificationPermission()
        // App is dark-only, so force light status/nav bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            LoopiTheme {
                LoopiApp()
            }
        }
    }

    /** Android 13+ needs permission before Loopi can post lockout notifications. Asked once. */
    private fun askForNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}

private enum class Screen { Home, Settings, Schedules, Report }

@Composable
private fun LoopiApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    when (screen) {
        Screen.Home -> HomeScreen(
            onOpenSettings = { screen = Screen.Settings },
            onOpenSchedules = { screen = Screen.Schedules },
            onOpenReport = { screen = Screen.Report },
        )
        Screen.Settings -> {
            BackHandler { screen = Screen.Home }
            SettingsScreen(onBack = { screen = Screen.Home })
        }
        Screen.Schedules -> {
            BackHandler { screen = Screen.Home }
            SchedulesScreen(onBack = { screen = Screen.Home })
        }
        Screen.Report -> {
            BackHandler { screen = Screen.Home }
            ReportScreen(onBack = { screen = Screen.Home })
        }
    }
}
