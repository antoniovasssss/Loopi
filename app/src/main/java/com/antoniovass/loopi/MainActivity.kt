package com.antoniovass.loopi

import android.graphics.Color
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
import com.antoniovass.loopi.ui.home.HomeScreen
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
}

private enum class Screen { Home, Settings }

@Composable
private fun LoopiApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    when (screen) {
        Screen.Home -> HomeScreen(onOpenSettings = { screen = Screen.Settings })
        Screen.Settings -> {
            BackHandler { screen = Screen.Home }
            SettingsScreen(onBack = { screen = Screen.Home })
        }
    }
}
