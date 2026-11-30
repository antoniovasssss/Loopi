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
        if (feedVisible) return rule.app

        // Backup signal: the app's own "Reels" / "Shorts" tab is selected.
        val tabSelected = rule.selectedLabels.any { label ->
            root.findAccessibilityNodeInfosByText(label).any { node ->
                node.isVisibleToUser && isTabLabel(node, label) &&
                    (node.isSelected || node.parent?.isSelected == true || saysSelected(node))
            }
        }
        return if (tabSelected) rule.app else null
    }

    /**
     * Matches a tab called [label]: "Reels", or Facebook-style "Reels, tab 3 of 6" / "Reels tab".
     * Doesn't match longer text like "Reels by friends" (the search matches substrings).
     */
    private fun isTabLabel(node: AccessibilityNodeInfo, label: String): Boolean =
        listOfNotNull(node.text?.toString(), node.contentDescription?.toString()).any { raw ->
            val t = raw.trim().lowercase()
            val l = label.lowercase()
            t == l || t.startsWith("$l,") || t.startsWith("$l tab")
        }

    /** Some apps put the state in the label, e.g. "Video, tab 3 of 6, selected". */
    private fun saysSelected(node: AccessibilityNodeInfo): Boolean {
        val d = node.contentDescription?.toString()?.lowercase() ?: return false
        return SELECTED.containsMatchIn(d) && !d.contains("not selected")
    }

    /** Debug helper: every tab-like label on screen and whether it's selected. */
    fun collectLabels(root: AccessibilityNodeInfo?, out: MutableList<String> = mutableListOf()): List<String> {
        if (root == null || out.size > 200) return out
        val label = root.contentDescription ?: root.text
        if (!label.isNullOrBlank() && label.length < 40) {
            out.add("$label${if (root.isSelected) " [SELECTED]" else ""}")
        }
        for (i in 0 until root.childCount) collectLabels(root.getChild(i), out)
        return out
    }

    private companion object {
        val SELECTED = Regex("\\bselected\\b")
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
