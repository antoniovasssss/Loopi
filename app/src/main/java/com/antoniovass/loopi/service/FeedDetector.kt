package com.antoniovass.loopi.service

import android.view.accessibility.AccessibilityNodeInfo
import com.antoniovass.loopi.model.TrackedApp

class FeedDetector(private val rules: DetectionRules) {

    fun isTracked(packageName: String): Boolean = rules.forPackage(packageName) != null

    fun needsScreenContent(packageName: String): Boolean =
        rules.forPackage(packageName)?.wholeApp == false

    /** Returns the feed currently on screen in [packageName], or null if none. */
    fun detect(packageName: String, root: AccessibilityNodeInfo?): TrackedApp? {
        val rule = rules.forPackage(packageName) ?: return null
        if (rule.wholeApp) return rule.app
        if (root == null) return null

        val feedVisible = rule.viewIds.any { id ->
            root.findAccessibilityNodeInfosByViewId("$packageName:id/$id")
                .any { it.isVisibleToUser }
        }
        return if (feedVisible) rule.app else null
    }

    /** Debug helper: every view ID on screen. Use it to find IDs for new apps or after app updates. */
    fun collectViewIds(root: AccessibilityNodeInfo?, out: MutableSet<String> = sortedSetOf()): Set<String> {
        if (root == null) return out
        root.viewIdResourceName?.let { out.add(it.substringAfter(":id/")) }
        for (i in 0 until root.childCount) {
            collectViewIds(root.getChild(i), out)
        }
        return out
    }
}
