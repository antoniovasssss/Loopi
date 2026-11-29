package com.antoniovass.loopi.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.antoniovass.loopi.model.TrackedApp

/**
 * Milestone 2: detects when a short-form feed is on screen and logs
 * ENTER / EXIT / swipe events. It does NOT block anything yet (that's M4).
 *
 * Watch the logs with:  adb logcat -s LoopiA11y
 */
class LoopiAccessibilityService : AccessibilityService() {

    private var detector: FeedDetector? = null

    private var currentFeed: TrackedApp? = null
    private var enteredAt = 0L
    private var swipes = 0
    private var lastSwipeAt = 0L
    private var lastDumpPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val rules = runCatching { DetectionRules.load(this) }
            .onFailure { Log.e(DetectionState.TAG, "Could not load detection rules", it) }
            .getOrDefault(DetectionRules(0, emptyList()))
        detector = FeedDetector(rules)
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

        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            if (currentFeed != null) countSwipe()
            return
        }

        val root = rootInActiveWindow
        // Screen content can be briefly unavailable; don't end a session because of that.
        if (root == null && detector.needsScreenContent(pkg)) return

        if (DUMP_VIEW_IDS && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg != lastDumpPackage) {
            lastDumpPackage = pkg
            Log.d(DUMP_TAG, "$pkg view IDs: ${detector.collectViewIds(root)}")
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

    private fun startSession(app: TrackedApp) {
        currentFeed = app
        enteredAt = SystemClock.elapsedRealtime()
        swipes = 0
        DetectionState.enter(app)
        DetectionState.log("ENTER ${app.displayName}")
    }

    private fun endSession() {
        val app = currentFeed ?: return
        val seconds = (SystemClock.elapsedRealtime() - enteredAt) / 1000
        DetectionState.log("EXIT ${app.displayName} · ${formatDuration(seconds)} · $swipes swipes")
        DetectionState.exit()
        currentFeed = null
    }

    private fun countSwipe() {
        val now = SystemClock.elapsedRealtime()
        // One swipe fires several scroll events; count at most one per SWIPE_DEBOUNCE_MS.
        if (now - lastSwipeAt < SWIPE_DEBOUNCE_MS) return
        lastSwipeAt = now
        swipes++
        DetectionState.swipe()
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
        DetectionState.setRunning(false)
        return super.onUnbind(intent)
    }

    companion object {
        private const val SWIPE_DEBOUNCE_MS = 700L

        /** Set to true to log every view ID when you open a tracked app (adb logcat -s LoopiA11yDump). */
        private const val DUMP_VIEW_IDS = false
        private const val DUMP_TAG = "LoopiA11yDump"
    }
}
