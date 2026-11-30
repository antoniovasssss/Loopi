package com.antoniovass.loopi.data

import android.content.Context
import android.content.SharedPreferences
import com.antoniovass.loopi.model.AppUsage
import com.antoniovass.loopi.model.DayRecord
import com.antoniovass.loopi.model.FocusSchedule
import com.antoniovass.loopi.model.Limits
import com.antoniovass.loopi.model.TrackedApp
import com.antoniovass.loopi.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * The real data source: today's usage per app, settings and streak, saved on the phone.
 *
 * Shared by the app UI and the accessibility service (same process).
 * Call [init] once before use (MainActivity and the service both do; it's safe to call twice).
 * Data never leaves the device.
 */
object UsageStore : UsageRepository {

    private const val PREFS = "loopi_store"
    private const val KEY_DAY = "day"
    private const val KEY_DAILY = "limit_daily"
    private const val KEY_SESSION = "limit_session"
    private const val KEY_COOLDOWN = "limit_cooldown"
    private const val KEY_FOCUS = "focus_mode"
    private const val KEY_BREAK = "break_mode"
    private const val KEY_STREAK = "streak_days"
    private const val KEY_COOLDOWN_UNTIL = "cooldown_until"
    private const val KEY_SCHEDULES = "focus_schedules"
    private const val KEY_HISTORY = "history"
    private const val MAX_HISTORY_DAYS = 60

    private data class Counts(val seconds: Int = 0, val swipes: Int = 0)

    private var prefs: SharedPreferences? = null
    private var date: String = today()
    private val counts = mutableMapOf<TrackedApp, Counts>()

    /** Highest mood popup already shown today (0 = none), so each popup shows once per day. */
    var alertStage: Int = 0
        private set

    /** Wall-clock time until which feeds stay blocked after a session limit. */
    var cooldownUntil: Long = 0L
        private set

    private val _usage = MutableStateFlow(buildUsage())
    override val usage: StateFlow<List<AppUsage>> = _usage.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings())
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _schedules = MutableStateFlow<List<FocusSchedule>>(emptyList())
    val schedules: StateFlow<List<FocusSchedule>> = _schedules.asStateFlow()

    /** Finished days, oldest first (today is not included). */
    private val _history = MutableStateFlow<List<DayRecord>>(emptyList())
    val history: StateFlow<List<DayRecord>> = _history.asStateFlow()

    /** How many times Loopi closed a feed today. */
    private val _lockoutsToday = MutableStateFlow(0)
    val lockoutsToday: StateFlow<Int> = _lockoutsToday.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        _settings.value = UserSettings(
            limits = Limits(
                dailyMinutes = p.getInt(KEY_DAILY, 60),
                sessionMinutes = p.getInt(KEY_SESSION, 15),
                cooldownMinutes = p.getInt(KEY_COOLDOWN, 5),
            ),
            focusMode = p.getBoolean(KEY_FOCUS, false),
            breakMode = p.getBoolean(KEY_BREAK, false),
            streakDays = p.getInt(KEY_STREAK, 0),
        )
        cooldownUntil = p.getLong(KEY_COOLDOWN_UNTIL, 0L)
        _schedules.value = parseSchedules(p.getString(KEY_SCHEDULES, null))
        _history.value = parseHistory(p.getString(KEY_HISTORY, null))
        loadDay(p.getString(KEY_DAY, null))
        rollOverIfNeeded()
        publish()
    }

    // ---------- Called by the accessibility service ----------

    @Synchronized
    fun addTime(app: TrackedApp, seconds: Int) {
        if (seconds <= 0) return
        rollOverIfNeeded()
        val c = counts[app] ?: Counts()
        counts[app] = c.copy(seconds = c.seconds + seconds)
        saveDay()
        publish()
    }

    @Synchronized
    fun addSwipe(app: TrackedApp) {
        rollOverIfNeeded()
        val c = counts[app] ?: Counts()
        counts[app] = c.copy(swipes = c.swipes + 1)
        saveDay()
        publish()
    }

    fun totalSecondsToday(): Int = counts.values.sumOf { it.seconds }

    @Synchronized
    fun addLockout() {
        rollOverIfNeeded()
        _lockoutsToday.value += 1
        saveDay()
    }

    @Synchronized
    fun setAlertStage(stage: Int) {
        alertStage = stage
        saveDay()
    }

    fun startCooldown(minutes: Int) {
        cooldownUntil = System.currentTimeMillis() + minutes * 60_000L
        prefs?.edit()?.putLong(KEY_COOLDOWN_UNTIL, cooldownUntil)?.apply()
    }

    // ---------- UsageRepository (used by the screens) ----------

    @Synchronized
    override fun refresh() {
        rollOverIfNeeded()
    }

    override fun setFocusMode(on: Boolean) {
        _settings.value = _settings.value.copy(focusMode = on)
        prefs?.edit()?.putBoolean(KEY_FOCUS, on)?.apply()
    }

    override fun setBreakMode(on: Boolean) {
        _settings.value = _settings.value.copy(breakMode = on)
        prefs?.edit()?.putBoolean(KEY_BREAK, on)?.apply()
    }

    override fun updateLimits(limits: Limits) {
        _settings.value = _settings.value.copy(limits = limits)
        prefs?.edit()
            ?.putInt(KEY_DAILY, limits.dailyMinutes)
            ?.putInt(KEY_SESSION, limits.sessionMinutes)
            ?.putInt(KEY_COOLDOWN, limits.cooldownMinutes)
            ?.apply()
    }

    // ---------- Focus schedules ----------

    /** The schedule switching Focus Mode on right now, if any. */
    fun activeSchedule(now: LocalDateTime = LocalDateTime.now()): FocusSchedule? =
        _schedules.value.firstOrNull { it.isActiveAt(now) }

    /** Adds a new schedule or replaces the one with the same id. */
    fun saveSchedule(schedule: FocusSchedule) {
        val list = _schedules.value.toMutableList()
        val index = list.indexOfFirst { it.id == schedule.id }
        if (index >= 0) list[index] = schedule else if (list.size < FocusSchedule.MAX) list.add(schedule)
        setSchedules(list)
    }

    fun deleteSchedule(id: Long) = setSchedules(_schedules.value.filterNot { it.id == id })

    private fun setSchedules(list: List<FocusSchedule>) {
        _schedules.value = list
        val json = JSONArray()
        list.forEach { s ->
            json.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("days", JSONArray(s.days.map { it.value }))
                    .put("start", s.startMinute)
                    .put("end", s.endMinute)
                    .put("on", s.enabled),
            )
        }
        prefs?.edit()?.putString(KEY_SCHEDULES, json.toString())?.apply()
    }

    private fun parseSchedules(raw: String?): List<FocusSchedule> {
        if (raw == null) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val days = o.getJSONArray("days")
                FocusSchedule(
                    id = o.getLong("id"),
                    name = o.optString("name", "Schedule"),
                    days = (0 until days.length()).map { DayOfWeek.of(days.getInt(it)) }.toSet(),
                    startMinute = o.getInt("start"),
                    endMinute = o.getInt("end"),
                    enabled = o.optBoolean("on", true),
                )
            }
        }.getOrDefault(emptyList())
    }

    // ---------- Day handling ----------

    /** On a new day: update the streak, then start from zero. */
    private fun rollOverIfNeeded() {
        val now = today()
        if (date == now) return

        val previous = runCatching { LocalDate.parse(date) }.getOrNull()
        val gapDays = previous?.let { ChronoUnit.DAYS.between(it, LocalDate.parse(now)).toInt() } ?: 1
        val stayedUnderLimit = totalSecondsToday() <= _settings.value.limits.dailyMinutes * 60

        // Days with no scrolling at all (the gap) count as good days too.
        var streak = if (stayedUnderLimit) _settings.value.streakDays + 1 else 0
        streak += (gapDays - 1).coerceAtLeast(0)

        _settings.value = _settings.value.copy(streakDays = streak)
        prefs?.edit()?.putInt(KEY_STREAK, streak)?.apply()

        // Keep the finished day for the data counter and weekly report.
        if (previous != null && (counts.isNotEmpty() || _lockoutsToday.value > 0)) {
            val record = DayRecord(
                date = previous,
                seconds = counts.mapValues { it.value.seconds },
                swipes = counts.mapValues { it.value.swipes },
                lockouts = _lockoutsToday.value,
            )
            val updated = (_history.value.filterNot { it.date == previous } + record)
                .sortedBy { it.date }
                .takeLast(MAX_HISTORY_DAYS)
            _history.value = updated
            saveHistory(updated)
        }

        date = now
        counts.clear()
        _lockoutsToday.value = 0
        alertStage = 0
        saveDay()
        publish()
    }

    private fun publish() {
        _usage.value = buildUsage()
    }

    private fun buildUsage(): List<AppUsage> = TrackedApp.entries.map { app ->
        val c = counts[app] ?: Counts()
        AppUsage(app, c.seconds, c.swipes)
    }

    // ---------- Saving (JSON in SharedPreferences) ----------
    // {"date":"2026-11-29","alert":1,"apps":{"YOUTUBE_SHORTS":{"s":120,"w":4}}}

    private fun saveDay() {
        val apps = JSONObject()
        counts.forEach { (app, c) ->
            apps.put(app.name, JSONObject().put("s", c.seconds).put("w", c.swipes))
        }
        val json = JSONObject().put("date", date).put("alert", alertStage)
            .put("lockouts", _lockoutsToday.value).put("apps", apps)
        prefs?.edit()?.putString(KEY_DAY, json.toString())?.apply()
    }

    private fun loadDay(raw: String?) {
        counts.clear()
        if (raw == null) {
            date = today()
            return
        }
        runCatching {
            val json = JSONObject(raw)
            date = json.getString("date")
            alertStage = json.optInt("alert", 0)
            _lockoutsToday.value = json.optInt("lockouts", 0)
            val apps = json.getJSONObject("apps")
            apps.keys().forEach { key ->
                val app = runCatching { TrackedApp.valueOf(key) }.getOrNull() ?: return@forEach
                val o = apps.getJSONObject(key)
                counts[app] = Counts(o.optInt("s", 0), o.optInt("w", 0))
            }
        }.onFailure {
            date = today()
            alertStage = 0
            counts.clear()
        }
    }

    // [{"date":"2026-11-29","lockouts":3,"apps":{"TIKTOK":{"s":600,"w":40}}}, ...]
    private fun saveHistory(list: List<DayRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            val apps = JSONObject()
            r.seconds.keys.union(r.swipes.keys).forEach { app ->
                apps.put(app.name, JSONObject().put("s", r.seconds[app] ?: 0).put("w", r.swipes[app] ?: 0))
            }
            arr.put(JSONObject().put("date", r.date.toString()).put("lockouts", r.lockouts).put("apps", apps))
        }
        prefs?.edit()?.putString(KEY_HISTORY, arr.toString())?.apply()
    }

    private fun parseHistory(raw: String?): List<DayRecord> {
        if (raw == null) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val apps = o.getJSONObject("apps")
                val seconds = mutableMapOf<TrackedApp, Int>()
                val swipes = mutableMapOf<TrackedApp, Int>()
                apps.keys().forEach { key ->
                    val app = runCatching { TrackedApp.valueOf(key) }.getOrNull() ?: return@forEach
                    val a = apps.getJSONObject(key)
                    seconds[app] = a.optInt("s", 0)
                    swipes[app] = a.optInt("w", 0)
                }
                DayRecord(LocalDate.parse(o.getString("date")), seconds, swipes, o.optInt("lockouts", 0))
            }.sortedBy { it.date }
        }.getOrDefault(emptyList())
    }

    private fun today(): String = LocalDate.now().toString()
}
