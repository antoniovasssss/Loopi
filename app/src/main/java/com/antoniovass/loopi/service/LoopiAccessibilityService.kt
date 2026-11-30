package com.antoniovass.loopi.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.antoniovass.loopi.data.UsageStore
import com.antoniovass.loopi.model.FocusSchedule
import com.antoniovass.loopi.model.TrackedApp
import kotlin.math.ceil

/**
 * Detects short-form feeds, records real time + swipes, and closes the feed
 * (Back + Home, sound + shade notification) for Focus Mode, daily limit, session limit or cooldown.
 *
 * Watch the logs with:  adb logcat -s LoopiA11y
 */
class LoopiAccessibilityService : AccessibilityService() {

    private var detector: FeedDetector? = null

    private var currentFeed: TrackedApp? = null
    private var enteredAt = 0L
    private var lastTickAt = 0L
    private var swipes = 0
    private var lastSwipeAt = 0L
    private var lastDumpAt = 0L

    // Session limit: leaving a feed for under SESSION_GAP_MS doesn't reset the session.
    private var sessionBaseSeconds = 0L
    private var lastExitAt = 0L

    // When we last closed a feed (short grace period so we don't fire twice).
    private var kickedAt = 0L

    private val handler = Handler(Looper.getMainLooper())

    /** Saves watched time every few seconds and checks the limits. */
    private val tick = object : Runnable {
        override fun run() {
            flushTime()
            checkLimits()
            // A block may have ended the session; only keep ticking while in a feed.
            if (currentFeed != null) handler.postDelayed(this, TICK_MS)
        }
    }

    /** Screen turned off while in a feed: end the session so time stops counting. */
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) endSession()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        UsageStore.init(this)
        val rules = runCatching { DetectionRules.load(this) }
            .onFailure { Log.e(DetectionState.TAG, "Could not load detection rules", it) }
            .getOrDefault(DetectionRules(0, emptyList()))
        detector = FeedDetector(rules)
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        DetectionState.setRunning(true)
        DetectionState.log("Detection started (rules v${rules.version})")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val detector = detector ?: return
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (isIgnored(pkg)) return
        // Switched to an app we don't track (home screen, WhatsApp, Loopi itself...)
        if (!detector.isTracked(pkg)) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) endSession()
            return
        }

        // Just kicked the user out: ignore the app while it closes.
        if (SystemClock.elapsedRealtime() - kickedAt < KICK_GRACE_MS) return

        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            if (currentFeed != null) countSwipe()
            return
        }

        val root = rootInActiveWindow
        // Screen content can be briefly unavailable; don't end a session because of that.
        if (root == null && detector.needsScreenContent(pkg)) return

        if (DUMP_VIEW_IDS && SystemClock.elapsedRealtime() - lastDumpAt > 3_000L) {
            lastDumpAt = SystemClock.elapsedRealtime()
            Log.d(DUMP_TAG, "$pkg view IDs: ${detector.collectViewIds(root)}")
            Log.d(DUMP_TAG, "$pkg labels: ${detector.collectLabels(root)}")
        }

        val feed = detector.detect(pkg, root)
        when {
            feed == currentFeed -> Unit
            feed == null -> endSession()
            else -> {
                endSession()
                startSession(feed)
            }
        }
    }

    // ---------------- Sessions ----------------

    private fun startSession(app: TrackedApp) {
        val now = SystemClock.elapsedRealtime()
        // Quick exit + re-enter continues the same session.
        if (now - lastExitAt > SESSION_GAP_MS) sessionBaseSeconds = 0
        currentFeed = app
        enteredAt = now
        lastTickAt = now
        swipes = 0
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, TICK_MS)
        DetectionState.enter(app)
        val paused = if (UsageStore.settings.value.breakMode) " (Break Mode: not counted)" else ""
        DetectionState.log("ENTER ${app.displayName}$paused")
        checkLimits()
    }

    private fun endSession() {
        val app = currentFeed ?: return
        flushTime()
        handler.removeCallbacks(tick)
        val now = SystemClock.elapsedRealtime()
        val seconds = (now - enteredAt) / 1000
        sessionBaseSeconds += seconds
        lastExitAt = now
        DetectionState.log("EXIT ${app.displayName} · ${formatDuration(seconds)} · $swipes swipes")
        DetectionState.exit()
        currentFeed = null
    }

    private fun sessionSeconds(): Long =
        sessionBaseSeconds + (SystemClock.elapsedRealtime() - enteredAt) / 1000

    // ---------------- Limits, popups and blocks ----------------

    /**
     * Decides whether to close the feed. Order matters:
     * Focus Mode and active focus schedules always win; Break Mode pauses the limits; then daily, cooldown, session.
     */
    private fun checkLimits() {
        if (currentFeed == null) return
        val settings = UsageStore.settings.value
        if (settings.focusMode) return block(BlockReason.FOCUS, BlockReason.FOCUS.message)
        UsageStore.activeSchedule()?.let { schedule ->
            return block(
                BlockReason.FOCUS,
                "Focus schedule: ${schedule.name} (until ${FocusSchedule.formatTime(schedule.endMinute)})",
            )
        }
        if (settings.breakMode) return

        val limits = settings.limits
        val nowWall = System.currentTimeMillis()
        when {
            UsageStore.totalSecondsToday() >= limits.dailyMinutes * 60 ->
                block(BlockReason.DAILY, "Daily limit reached (${limits.dailyMinutes} min). Resets at midnight")

            nowWall < UsageStore.cooldownUntil -> {
                val minutesLeft = ceil((UsageStore.cooldownUntil - nowWall) / 60_000.0).toInt()
                block(BlockReason.COOLDOWN, "Cooling down. Feeds unlock in $minutesLeft min")
            }

            sessionSeconds() >= limits.sessionMinutes * 60L -> {
                UsageStore.startCooldown(limits.cooldownMinutes)
                block(BlockReason.SESSION, "Session limit reached. Take a ${limits.cooldownMinutes} min break")
            }
        }
    }

    private fun block(reason: BlockReason, message: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - kickedAt < KICK_GRACE_MS) return
        kickedAt = now
        DetectionState.log("${reason.name} · closed ${currentFeed?.displayName ?: "feed"}")
        endSession()
        sessionBaseSeconds = 0 // a lockout counts as a break; the next session starts fresh
        kickOut()
        UsageStore.addLockout()
        LoopiNotifier.notifyLockout(this, message)
    }

    /**
     * Close the feed: Back first (leaves the Shorts/Reels player so YouTube doesn't
     * shrink it into a floating picture-in-picture window), then Home.
     */
    private fun kickOut() {
        performGlobalAction(GLOBAL_ACTION_BACK)
        handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_HOME) }, 300)
    }

    // ---------------- Time + swipes ----------------

    /** Adds the time since the last save to today's total. */
    private fun flushTime() {
        val app = currentFeed ?: return
        val now = SystemClock.elapsedRealtime()
        val delta = ((now - lastTickAt) / 1000).toInt()
        if (delta <= 0) return
        lastTickAt += delta * 1000L
        // Cap one step so a missed screen-off can't add hours.
        val counted = delta.coerceAtMost(MAX_STEP_SECONDS)
        if (!UsageStore.settings.value.breakMode) UsageStore.addTime(app, counted)
    }

    private fun countSwipe() {
        val app = currentFeed ?: return
        val now = SystemClock.elapsedRealtime()
        // One swipe fires several scroll events; count at most one per SWIPE_DEBOUNCE_MS.
        if (now - lastSwipeAt < SWIPE_DEBOUNCE_MS) return
        lastSwipeAt = now
        swipes++
        DetectionState.swipe()
        if (!UsageStore.settings.value.breakMode) UsageStore.addSwipe(app)
    }

    private fun isIgnored(pkg: String): Boolean =
        pkg == "com.android.systemui" ||
            pkg.contains("inputmethod") ||
            pkg.contains("keyboard") ||
            pkg.contains("honeyboard") // Samsung keyboard

    private fun formatDuration(seconds: Long): String =
        if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${seconds % 60}s"

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        endSession()
        runCatching { unregisterReceiver(screenOffReceiver) }
        DetectionState.setRunning(false)
        return super.onUnbind(intent)
    }

    companion object {
        private const val TICK_MS = 5_000L
        private const val MAX_STEP_SECONDS = 60
        private const val SWIPE_DEBOUNCE_MS = 700L
        private const val SESSION_GAP_MS = 2 * 60_000L
        private const val KICK_GRACE_MS = 1_500L

        /** Set to true to log every view ID when you open a tracked app (adb logcat -s LoopiA11yDump). */
        private const val DUMP_VIEW_IDS = false
        private const val DUMP_TAG = "LoopiA11yDump"
    }
}
