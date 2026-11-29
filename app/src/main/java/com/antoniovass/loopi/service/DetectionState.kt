package com.antoniovass.loopi.service

import android.util.Log
import com.antoniovass.loopi.model.TrackedApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FeedEvent(val timeMillis: Long, val text: String)

data class LiveStatus(
    val serviceRunning: Boolean = false,
    val currentFeed: TrackedApp? = null,
    val sessionSwipes: Int = 0,
    val recent: List<FeedEvent> = emptyList(),
)

/**
 * Live detection status shared between the service and the UI (same process).
 * M3 will persist sessions to Room; this stays as the in-memory live view.
 */
object DetectionState {
    const val TAG = "LoopiA11y"
    private const val MAX_EVENTS = 20

    private val _status = MutableStateFlow(LiveStatus())
    val status: StateFlow<LiveStatus> = _status.asStateFlow()

    fun setRunning(running: Boolean) =
        _status.update { if (running) it.copy(serviceRunning = true) else LiveStatus() }

    fun enter(app: TrackedApp) = _status.update { it.copy(currentFeed = app, sessionSwipes = 0) }

    fun exit() = _status.update { it.copy(currentFeed = null) }

    fun swipe() = _status.update { it.copy(sessionSwipes = it.sessionSwipes + 1) }

    fun log(text: String) {
        Log.d(TAG, text)
        _status.update {
            it.copy(recent = (listOf(FeedEvent(System.currentTimeMillis(), text)) + it.recent).take(MAX_EVENTS))
        }
    }
}
