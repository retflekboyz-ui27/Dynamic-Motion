package com.example.model

import androidx.compose.ui.graphics.ImageBitmap

enum class ActivityCategory(val label: String) {
    CALL("Call"),
    MUSIC("Music"),
    MESSAGE("Message"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
    NAVIGATION("Navigation"),
    BATTERY("Battery"),
    DOWNLOAD("Download"),
    SCREEN_RECORDING("Screen Rec"),
    FLASHLIGHT("Flashlight"),
    DND("Do Not Disturb"),
    SYSTEM("System")
}

enum class SlotPosition {
    LEFT,
    CENTER,
    RIGHT
}

data class LiveActivity(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val category: ActivityCategory,
    val title: String,
    val subtitle: String = "",
    val secondaryText: String = "",
    val senderName: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val priority: Int = 50,
    val isOngoing: Boolean = false,
    val progress: Float? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isCallMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val callStartMillis: Long = System.currentTimeMillis(),
    val accentColorArgb: Long = 0xFF635BFF,
    val appIconBitmap: ImageBitmap? = null,
    val senderAvatarBitmap: ImageBitmap? = null,
    val albumArtBitmap: ImageBitmap? = null,
    val hasReplyAction: Boolean = false,
    val hasMarkReadAction: Boolean = false,
    val hasCallMuteAction: Boolean = false,
    val hasCallSpeakerAction: Boolean = false,
    val hasCallEndAction: Boolean = false,
    val supportsPlayPause: Boolean = false,
    val supportsSkip: Boolean = false,
    val supportsShuffleRepeat: Boolean = false,
    val isShuffleOn: Boolean = false,
    val isRepeatOn: Boolean = false,
    val isSimulated: Boolean = false,
    val notificationKey: String? = null
)

data class IslandSlotState(
    val left: LiveActivity? = null,
    val center: LiveActivity? = null,
    val right: LiveActivity? = null,
    val expandedActivityId: String? = null,
    val lastOpenedActivityId: String? = null,
    val queue: List<LiveActivity> = emptyList(),
    val batteryLevel: Int = 86,
    val isCharging: Boolean = false,
    val isPreviewSimulationActive: Boolean = false
) {
    val expandedActivity: LiveActivity?
        get() = expandedActivityId?.let { id ->
            listOfNotNull(center, left, right).firstOrNull { it.id == id }
                ?: queue.firstOrNull { it.id == id }
        }

    val activeCount: Int
        get() = listOfNotNull(left, center, right).size
}
