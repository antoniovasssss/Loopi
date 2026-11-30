package com.antoniovass.loopi.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.antoniovass.loopi.MainActivity
import com.antoniovass.loopi.R

/** Why Loopi closed a feed. [message] is what the notification says. */
enum class BlockReason(val message: String) {
    FOCUS("Focus Mode is on"),
    DAILY("Daily limit reached"),
    SESSION("Session limit reached. Time for a break"),
    COOLDOWN("Cooling down. Feeds unlock soon"),
}

/**
 * Posts a quiet notification to the shade: the phone's normal notification sound,
 * no banner dropping over the screen.
 */
object LoopiNotifier {

    // New channel ID: Android won't change the importance of a channel that already exists.
    private const val CHANNEL_ID = "loopi_lockouts_v2"
    private const val OLD_CHANNEL_ID = "loopi_lockouts"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Lockouts",
            NotificationManager.IMPORTANCE_DEFAULT, // normal sound, shows in the shade, no pop-down banner
        ).apply {
            description = "Alerts when Loopi locks you out of a feed"
        }
        manager.createNotificationChannel(channel)
    }

    /** Sound + "Loopi: <reason>" in the notification shade. Plays on every lockout. */
    fun notifyLockout(context: Context, text: String) {
        val title = "Loopi"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_loopi_lock)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission was revoked; nothing else to do.
        }
    }
}
