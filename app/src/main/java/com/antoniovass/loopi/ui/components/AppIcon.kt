package com.antoniovass.loopi.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.antoniovass.loopi.model.TrackedApp

/**
 * The app's real icon, provided by the phone (like Digital Wellbeing does).
 * No third-party logos are bundled in Loopi. Falls back to the letter badge
 * if the app isn't installed.
 */
@Composable
fun AppIcon(app: TrackedApp, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val context = LocalContext.current
    val icon = remember(app) {
        packagesFor(app).firstNotNullOfOrNull { pkg ->
            runCatching {
                context.packageManager.getApplicationIcon(pkg).toBitmap(128, 128).asImageBitmap()
            }.getOrNull()
        }
    }
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = app.displayName,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp)),
        )
    } else {
        AppBadge(app.shortLabel, Color(app.accentArgb), modifier)
    }
}

/** Some apps have regional or "lite" versions with different package names. */
private fun packagesFor(app: TrackedApp): List<String> = when (app) {
    TrackedApp.TIKTOK -> listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")
    else -> listOf(app.packageName)
}
