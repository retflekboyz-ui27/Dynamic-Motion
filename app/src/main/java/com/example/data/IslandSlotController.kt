package com.example.data

import com.example.model.ActivityCategory
import com.example.model.CapsuleLayoutMode
import com.example.model.DefaultOpenState
import com.example.model.DynamicConfig
import com.example.model.IslandSlotState
import com.example.model.LiveActivity
import com.example.model.PriorityPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Isolated slot & activity state controller.
 * Used separately by LiveActivityEngine (real system/overlay activities only)
 * and by DynamicMotionViewModel (in-app preview & simulation only).
 */
class IslandSlotController(
    private val simulationOnly: Boolean
) {
    private val systemNotificationPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.providers.settings",
        "com.android.shell"
    )

    private val _config = MutableStateFlow(DynamicConfig())
    private val _slotState = MutableStateFlow(IslandSlotState())
    val slotState: StateFlow<IslandSlotState> = _slotState.asStateFlow()

    private val _activeActivities = mutableMapOf<String, LiveActivity>()
    private var actionBridge: LiveActivityActionBridge? = null

    fun setActionBridge(bridge: LiveActivityActionBridge?) {
        actionBridge = bridge
    }

    fun updateConfig(newConfig: DynamicConfig) {
        _config.value = newConfig
        recomputeSlots()
    }

    fun updateBattery(level: Int, charging: Boolean) {
        if (simulationOnly) return
        val prev = _slotState.value
        val wasCharging = prev.isCharging
        _slotState.update { it.copy(batteryLevel = level, isCharging = charging) }
        if (charging && !wasCharging) {
            upsertActivity(
                LiveActivity(
                    id = "system_battery_charging",
                    packageName = "android",
                    appLabel = "System",
                    category = ActivityCategory.BATTERY,
                    title = "Charging $level%",
                    subtitle = "Fast charging connected",
                    progress = level / 100f,
                    isOngoing = true,
                    priority = 45,
                    accentColorArgb = 0xFF30D158,
                    isSimulated = false
                )
            )
        } else if (!charging && _activeActivities.containsKey("system_battery_charging")) {
            removeActivity("system_battery_charging")
        } else if (charging && _activeActivities.containsKey("system_battery_charging")) {
            val existing = _activeActivities["system_battery_charging"]
            if (existing != null) {
                upsertActivity(
                    existing.copy(
                        title = "Charging $level%",
                        progress = level / 100f
                    )
                )
            }
        }
    }

    fun upsertActivity(activity: LiveActivity) {
        // Strict isolation: real engine refuses simulated items; simulator refuses non-simulated items.
        if (!simulationOnly && activity.isSimulated) return
        if (simulationOnly && !activity.isSimulated) return

        val isNew = synchronized(_activeActivities) {
            if (!activity.isSimulated && activity.notificationKey != null &&
                activity.packageName in systemNotificationPackages
            ) {
                return
            }
            if (_config.value.blockedPackages.contains(activity.packageName) && !activity.isSimulated) {
                return
            }
            val existed = _activeActivities.containsKey(activity.id)
            _activeActivities[activity.id] = activity
            !existed
        }
        if (isNew && !activity.isSimulated && !activity.isOngoing &&
            _config.value.defaultOpenState == DefaultOpenState.EXPANDED
        ) {
            _slotState.update {
                it.copy(expandedActivityId = activity.id, lastOpenedActivityId = activity.id)
            }
        }
        recomputeSlots()
    }

    fun removeActivity(id: String) {
        synchronized(_activeActivities) {
            _activeActivities.remove(id)
        }
        _slotState.update { current ->
            val nextExpanded = if (current.expandedActivityId == id) null else current.expandedActivityId
            val nextLast = if (current.lastOpenedActivityId == id) null else current.lastOpenedActivityId
            current.copy(expandedActivityId = nextExpanded, lastOpenedActivityId = nextLast)
        }
        recomputeSlots()
    }

    fun removeByNotificationKey(key: String) {
        val toRemove = synchronized(_activeActivities) {
            _activeActivities.values.filter { it.notificationKey == key }.map { it.id }
        }
        toRemove.forEach { removeActivity(it) }
    }

    fun clearAllRealNotifications() {
        synchronized(_activeActivities) {
            val keys = _activeActivities.values
                .filter { !it.isSimulated && it.notificationKey != null }
                .map { it.id }
            keys.forEach { _activeActivities.remove(it) }
        }
        recomputeSlots()
    }

    fun clearSimulations() {
        synchronized(_activeActivities) {
            val simIds = _activeActivities.values.filter { it.isSimulated }.map { it.id }
            simIds.forEach { _activeActivities.remove(it) }
        }
        _slotState.update {
            it.copy(
                expandedActivityId = null,
                isPreviewSimulationActive = false
            )
        }
        recomputeSlots()
    }

    fun loadScenario(scenario: PreviewScenario, autoExpand: Boolean = false) {
        if (!simulationOnly) return
        clearSimulations()
        val now = System.currentTimeMillis()
        when (scenario) {
            PreviewScenario.IDLE -> Unit
            PreviewScenario.TRIO -> {
                upsertActivity(
                    LiveActivity(
                        id = "sim_flashlight",
                        packageName = "com.android.systemui",
                        appLabel = "Flashlight",
                        category = ActivityCategory.FLASHLIGHT,
                        title = "Flashlight Active",
                        subtitle = "Rear torch enabled",
                        isOngoing = true,
                        priority = 40,
                        accentColorArgb = 0xFFFF9F0A,
                        isSimulated = true
                    )
                )
                upsertActivity(
                    LiveActivity(
                        id = "sim_whatsapp_call",
                        packageName = "com.whatsapp",
                        appLabel = "WhatsApp",
                        category = ActivityCategory.CALL,
                        title = "Nadia Putri",
                        subtitle = "WhatsApp Voice Call",
                        secondaryText = "02:14",
                        senderName = "Nadia Putri",
                        isOngoing = true,
                        callStartMillis = now - 134_000L,
                        priority = 100,
                        accentColorArgb = 0xFF30D158,
                        hasCallMuteAction = true,
                        hasCallSpeakerAction = true,
                        hasCallEndAction = true,
                        isSimulated = true
                    )
                )
                upsertActivity(
                    LiveActivity(
                        id = "sim_spotify",
                        packageName = "com.spotify.music",
                        appLabel = "Spotify",
                        category = ActivityCategory.MUSIC,
                        title = "Midnight City",
                        subtitle = "M83",
                        secondaryText = "Hurry Up, We're Dreaming",
                        isOngoing = true,
                        isPlaying = true,
                        positionMs = 82_000L,
                        durationMs = 243_000L,
                        priority = 85,
                        accentColorArgb = 0xFF1DB954,
                        supportsPlayPause = true,
                        supportsSkip = true,
                        supportsShuffleRepeat = true,
                        isSimulated = true
                    )
                )
            }
            PreviewScenario.CALL -> {
                val call = LiveActivity(
                    id = "sim_whatsapp_call",
                    packageName = "com.whatsapp",
                    appLabel = "WhatsApp",
                    category = ActivityCategory.CALL,
                    title = "Nadia Putri",
                    subtitle = "WhatsApp Voice Call",
                    secondaryText = "01:48",
                    senderName = "Nadia Putri",
                    isOngoing = true,
                    callStartMillis = now - 108_000L,
                    priority = 100,
                    accentColorArgb = 0xFF30D158,
                    hasCallMuteAction = true,
                    hasCallSpeakerAction = true,
                    hasCallEndAction = true,
                    isSimulated = true
                )
                upsertActivity(call)
                if (autoExpand) expandActivity(call.id)
            }
            PreviewScenario.MUSIC -> {
                val music = LiveActivity(
                    id = "sim_spotify",
                    packageName = "com.spotify.music",
                    appLabel = "Spotify",
                    category = ActivityCategory.MUSIC,
                    title = "Midnight City",
                    subtitle = "M83",
                    secondaryText = "Hurry Up, We're Dreaming",
                    isOngoing = true,
                    isPlaying = true,
                    positionMs = 80_000L,
                    durationMs = 215_000L,
                    priority = 90,
                    accentColorArgb = 0xFF1DB954,
                    supportsPlayPause = true,
                    supportsSkip = true,
                    supportsShuffleRepeat = true,
                    isSimulated = true
                )
                upsertActivity(music)
                if (autoExpand) expandActivity(music.id)
            }
            PreviewScenario.MESSAGE -> {
                val msg = LiveActivity(
                    id = "sim_discord_msg",
                    packageName = "com.discord",
                    appLabel = "Discord",
                    category = ActivityCategory.MESSAGE,
                    title = "Raka Pratama",
                    subtitle = "Are we still deploying the Infinix XOS build tonight?",
                    secondaryText = "#design-system",
                    senderName = "Raka Pratama",
                    priority = 78,
                    accentColorArgb = 0xFF5865F2,
                    hasReplyAction = true,
                    hasMarkReadAction = true,
                    isSimulated = true
                )
                upsertActivity(msg)
                if (autoExpand) expandActivity(msg.id)
            }
            PreviewScenario.TIMER -> {
                val timer = LiveActivity(
                    id = "sim_timer",
                    packageName = "com.google.android.deskclock",
                    appLabel = "Clock",
                    category = ActivityCategory.TIMER,
                    title = "04:22",
                    subtitle = "Focus Sprint",
                    secondaryText = "Timer running",
                    isOngoing = true,
                    isPlaying = true,
                    durationMs = 262_000L,
                    positionMs = 300_000L,
                    progress = 0.13f,
                    priority = 70,
                    accentColorArgb = 0xFFFF9F0A,
                    supportsPlayPause = true,
                    isSimulated = true
                )
                upsertActivity(timer)
                if (autoExpand) expandActivity(timer.id)
            }
        }
        _slotState.update { it.copy(isPreviewSimulationActive = true) }
    }

    fun expandActivity(id: String) {
        _slotState.update { current ->
            current.copy(
                expandedActivityId = id,
                lastOpenedActivityId = id
            )
        }
        recomputeSlots()
    }

    fun collapsePanel() {
        _slotState.update { current ->
            current.copy(expandedActivityId = null)
        }
        recomputeSlots()
    }

    fun toggleExpand(id: String) {
        val currentExpanded = _slotState.value.expandedActivityId
        if (currentExpanded == id) {
            collapsePanel()
        } else {
            expandActivity(id)
        }
    }

    fun handleReply(activityId: String, message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            val sent = actionBridge?.sendReply(activityId, trimmed) ?: false
            if (sent) {
                upsertActivity(
                    activity.copy(
                        secondaryText = "Replied: $trimmed",
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            }
        } else {
            upsertActivity(
                activity.copy(
                    subtitle = "You: $trimmed",
                    secondaryText = "Sent just now",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun handleMarkAsRead(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            val ok = actionBridge?.markAsRead(activityId) ?: false
            if (ok) {
                removeActivity(activityId)
            }
        } else {
            removeActivity(activityId)
        }
    }

    fun handleOpen(activityId: String): String? {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] }
        collapsePanel()
        if (activity == null) return null
        if (!activity.isSimulated) {
            val opened = actionBridge?.openActivity(activityId) ?: false
            if (opened) return null
        }
        return activity.packageName
    }

    fun handleDismiss(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] }
        if (activity != null && !activity.isSimulated) {
            actionBridge?.dismissNotification(activityId, _config.value.dismissSourceNotification)
        }
        removeActivity(activityId)
    }

    fun handlePlayPause(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            actionBridge?.togglePlayPause(activityId)
        }
        upsertActivity(activity.copy(isPlaying = !activity.isPlaying))
    }

    fun handleSkipNext(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            actionBridge?.skipNext(activityId)
        } else {
            upsertActivity(
                activity.copy(
                    title = if (activity.title == "Midnight City") "After Hours" else "Midnight City",
                    subtitle = if (activity.subtitle == "M83") "The Weeknd" else "M83",
                    positionMs = 12_000L
                )
            )
        }
    }

    fun handleSkipPrevious(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            actionBridge?.skipPrevious(activityId)
        } else {
            upsertActivity(activity.copy(positionMs = 0L))
        }
    }

    fun handleCallMute(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            actionBridge?.toggleCallMute(activityId)
        }
        upsertActivity(activity.copy(isCallMuted = !activity.isCallMuted))
    }

    fun handleCallSpeaker(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] } ?: return
        if (!activity.isSimulated) {
            actionBridge?.toggleCallSpeaker(activityId)
        }
        upsertActivity(activity.copy(isSpeakerOn = !activity.isSpeakerOn))
    }

    fun handleEndCall(activityId: String) {
        val activity = synchronized(_activeActivities) { _activeActivities[activityId] }
        if (activity != null && !activity.isSimulated) {
            actionBridge?.endCall(activityId)
        }
        removeActivity(activityId)
    }

    fun tickLiveDurations() {
        val now = System.currentTimeMillis()
        var changed = false
        synchronized(_activeActivities) {
            _activeActivities.entries.toList().forEach { (id, item) ->
                when (item.category) {
                    ActivityCategory.MUSIC -> {
                        if (item.isPlaying && item.durationMs > 0L) {
                            val nextPos = (item.positionMs + 1000L).coerceAtMost(item.durationMs)
                            val finalPos = if (nextPos >= item.durationMs) 0L else nextPos
                            _activeActivities[id] = item.copy(positionMs = finalPos)
                            changed = true
                        }
                    }
                    ActivityCategory.TIMER -> {
                        if (item.isPlaying && item.durationMs > 0L) {
                            val remaining = (item.durationMs - 1000L).coerceAtLeast(0L)
                            val progress = if (item.positionMs > 0L) {
                                1f - (remaining.toFloat() / item.positionMs.toFloat())
                            } else item.progress
                            _activeActivities[id] = item.copy(
                                durationMs = remaining,
                                progress = progress,
                                title = LiveActivityEngine.formatSeconds(remaining / 1000L)
                            )
                            changed = true
                        }
                    }
                    ActivityCategory.CALL -> {
                        if (item.isOngoing) {
                            val elapsedSec = ((now - item.callStartMillis) / 1000L).coerceAtLeast(0L)
                            _activeActivities[id] = item.copy(
                                secondaryText = LiveActivityEngine.formatSeconds(elapsedSec)
                            )
                            changed = true
                        }
                    }
                    else -> Unit
                }
            }

            val autoDismissSec = _config.value.autoDismissSeconds
            if (autoDismissSec > 0) {
                val expandedId = _slotState.value.expandedActivityId
                val expiredIds = _activeActivities.values
                    .filter {
                        !it.isOngoing &&
                            !it.isSimulated &&
                            it.id != expandedId &&
                            (now - it.timestampMillis) >= autoDismissSec * 1000L
                    }
                    .map { it.id }
                if (expiredIds.isNotEmpty()) {
                    expiredIds.forEach { _activeActivities.remove(it) }
                    changed = true
                }
            }
        }
        if (changed) {
            recomputeSlots()
        }
    }

    private fun recomputeSlots() {
        val cfg = _config.value
        val snapshot = synchronized(_activeActivities) { _activeActivities.values.toList() }

        val sorted = snapshot.sortedWith(
            compareByDescending<LiveActivity> { effectivePriority(it, cfg.priorityPreset) }
                .thenByDescending { it.timestampMillis }
        )

        val current = _slotState.value
        val expandedId = current.expandedActivityId?.takeIf { id -> sorted.any { it.id == id } }
        val lastOpenedId = current.lastOpenedActivityId?.takeIf { id -> sorted.any { it.id == id } }

        // PRD 4.2: When panel closes, the most recently opened activity receives center priority.
        val centerCandidate = if (expandedId == null && lastOpenedId != null) {
            sorted.firstOrNull { it.id == lastOpenedId } ?: sorted.firstOrNull()
        } else {
            sorted.firstOrNull()
        }

        val remaining = sorted.filter { it.id != centerCandidate?.id }

        val leftCandidate: LiveActivity?
        val rightCandidate: LiveActivity?

        when (cfg.layoutMode) {
            CapsuleLayoutMode.SINGLE_CAPSULE -> {
                leftCandidate = null
                rightCandidate = null
            }
            CapsuleLayoutMode.DUAL_CAPSULE -> {
                leftCandidate = null
                rightCandidate = remaining.firstOrNull()
            }
            CapsuleLayoutMode.THREE_CAPSULE -> {
                leftCandidate = remaining.getOrNull(0)
                rightCandidate = remaining.getOrNull(1)
            }
        }

        _slotState.update {
            it.copy(
                left = leftCandidate,
                center = centerCandidate,
                right = rightCandidate,
                expandedActivityId = expandedId,
                lastOpenedActivityId = lastOpenedId,
                queue = sorted
            )
        }
    }

    private fun effectivePriority(activity: LiveActivity, preset: PriorityPreset): Int {
        val base = when (activity.category) {
            ActivityCategory.CALL -> when (preset) {
                PriorityPreset.CALL_FIRST, PriorityPreset.MESSAGE_FIRST -> 1000
                PriorityPreset.MUSIC_FIRST -> 850
            }
            ActivityCategory.MUSIC -> when (preset) {
                PriorityPreset.MUSIC_FIRST -> 1000
                PriorityPreset.CALL_FIRST -> 850
                PriorityPreset.MESSAGE_FIRST -> 700
            }
            ActivityCategory.MESSAGE -> when (preset) {
                PriorityPreset.MESSAGE_FIRST -> 850
                else -> 720
            }
            ActivityCategory.TIMER, ActivityCategory.STOPWATCH, ActivityCategory.SCREEN_RECORDING -> 680
            ActivityCategory.NAVIGATION -> 650
            ActivityCategory.DOWNLOAD, ActivityCategory.BATTERY -> 560
            else -> 400
        }
        return base + activity.priority.coerceIn(0, 100)
    }
}
