package com.example.data

import com.example.model.DynamicConfig
import com.example.model.IslandSlotState
import com.example.model.LiveActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PreviewScenario(val label: String) {
    TRIO("Three Capsules"),
    CALL("WhatsApp Call"),
    MUSIC("Spotify Music"),
    MESSAGE("Discord Message"),
    TIMER("Focus Timer"),
    IDLE("Idle Mode")
}

interface LiveActivityActionBridge {
    fun sendReply(activityId: String, replyText: String): Boolean
    fun markAsRead(activityId: String): Boolean
    fun openActivity(activityId: String): Boolean
    fun dismissNotification(activityId: String, removeSource: Boolean)
    fun togglePlayPause(activityId: String)
    fun skipNext(activityId: String)
    fun skipPrevious(activityId: String)
    fun toggleCallMute(activityId: String)
    fun toggleCallSpeaker(activityId: String)
    fun endCall(activityId: String)
}

/**
 * Global real-time engine powering the floating Dynamic Island overlay.
 * Strictly accepts real system/notification/media/call activities only —
 * in-app preview simulations never enter this engine.
 */
object LiveActivityEngine {

    private val realController = IslandSlotController(simulationOnly = false)

    private val _config = MutableStateFlow(DynamicConfig())
    val config: StateFlow<DynamicConfig> = _config.asStateFlow()

    val slotState: StateFlow<IslandSlotState> = realController.slotState

    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    private val _isListenerConnected = MutableStateFlow(false)
    val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

    private val _isAccessibilityConnected = MutableStateFlow(false)
    val isAccessibilityConnected: StateFlow<Boolean> = _isAccessibilityConnected.asStateFlow()

    fun setActionBridge(bridge: LiveActivityActionBridge?) {
        realController.setActionBridge(bridge)
    }

    fun updateConfig(newConfig: DynamicConfig) {
        _config.value = newConfig
        realController.updateConfig(newConfig)
    }

    fun setOverlayRunning(running: Boolean) {
        _isOverlayRunning.value = running
    }

    fun setListenerConnected(connected: Boolean) {
        _isListenerConnected.value = connected
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _isAccessibilityConnected.value = connected
    }

    fun updateBattery(level: Int, charging: Boolean) {
        realController.updateBattery(level, charging)
    }

    fun upsertActivity(activity: LiveActivity) {
        realController.upsertActivity(activity)
    }

    fun removeActivity(id: String) {
        realController.removeActivity(id)
    }

    fun removeByNotificationKey(key: String) {
        realController.removeByNotificationKey(key)
    }

    fun clearAllRealNotifications() {
        realController.clearAllRealNotifications()
    }

    fun expandActivity(id: String) {
        realController.expandActivity(id)
    }

    fun collapsePanel() {
        realController.collapsePanel()
    }

    fun toggleExpand(id: String) {
        realController.toggleExpand(id)
    }

    fun handleReply(activityId: String, message: String) {
        realController.handleReply(activityId, message)
    }

    fun handleMarkAsRead(activityId: String) {
        realController.handleMarkAsRead(activityId)
    }

    fun handleOpen(activityId: String): String? = realController.handleOpen(activityId)

    fun handleDismiss(activityId: String) {
        realController.handleDismiss(activityId)
    }

    fun handlePlayPause(activityId: String) {
        realController.handlePlayPause(activityId)
    }

    fun handleSkipNext(activityId: String) {
        realController.handleSkipNext(activityId)
    }

    fun handleSkipPrevious(activityId: String) {
        realController.handleSkipPrevious(activityId)
    }

    fun handleCallMute(activityId: String) {
        realController.handleCallMute(activityId)
    }

    fun handleCallSpeaker(activityId: String) {
        realController.handleCallSpeaker(activityId)
    }

    fun handleEndCall(activityId: String) {
        realController.handleEndCall(activityId)
    }

    fun tickLiveDurations() {
        realController.tickLiveDurations()
    }

    fun formatSeconds(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600L
        val minutes = (clamped % 3600L) / 60L
        val seconds = clamped % 60L
        return if (hours > 0L) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}
