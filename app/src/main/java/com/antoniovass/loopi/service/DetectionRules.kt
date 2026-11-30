package com.antoniovass.loopi.service

import android.content.Context
import com.antoniovass.loopi.model.TrackedApp
import org.json.JSONArray
import org.json.JSONObject

/**
 * How to recognise one app's short-form feed.
 * - wholeApp = true: the whole app counts as the feed (TikTok, X).
 * - otherwise: the feed is open when any of [viewIds] is visible on screen,
 *   OR a tab labelled with one of [selectedLabels] (e.g. "Reels", "Shorts") is selected.
 */
data class AppRule(
    val app: TrackedApp,
    val packages: List<String>,
    val wholeApp: Boolean,
    val viewIds: List<String>,
    val selectedLabels: List<String> = emptyList(),
)

/** Rules loaded from assets/detection_rules.json, so they can be updated without code changes. */
class DetectionRules(val version: Int, rules: List<AppRule>) {

    private val byPackage: Map<String, AppRule> =
        rules.flatMap { rule -> rule.packages.map { it to rule } }.toMap()

    fun forPackage(packageName: String): AppRule? = byPackage[packageName]

    companion object {
        private const val FILE_NAME = "detection_rules.json"

        fun load(context: Context): DetectionRules {
            val json = context.assets.open(FILE_NAME).bufferedReader().use { it.readText() }
            return parse(json)
        }

        fun parse(json: String): DetectionRules {
            val root = JSONObject(json)
            val apps = root.getJSONArray("apps")
            val rules = (0 until apps.length()).mapNotNull { i ->
                val obj = apps.getJSONObject(i)
                val app = runCatching { TrackedApp.valueOf(obj.getString("app")) }.getOrNull()
                    ?: return@mapNotNull null
                AppRule(
                    app = app,
                    packages = obj.getJSONArray("packages").toStringList(),
                    wholeApp = obj.optBoolean("wholeApp", false),
                    viewIds = obj.optJSONArray("viewIds")?.toStringList() ?: emptyList(),
                    selectedLabels = obj.optJSONArray("selectedLabels")?.toStringList() ?: emptyList(),
                )
            }
            return DetectionRules(root.optInt("version", 1), rules)
        }

        private fun JSONArray.toStringList(): List<String> = (0 until length()).map { getString(it) }
    }
}
