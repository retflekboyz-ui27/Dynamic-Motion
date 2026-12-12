package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.LiveActivityActionBridge
import com.example.data.LiveActivityEngine
import com.example.model.ActivityCategory
import com.example.model.LiveActivity

class DynamicNotificationListener : NotificationListenerService(), LiveActivityActionBridge {

    private data class NotificationActionsRef(
        val contentIntent: PendingIntent? = null,
        val replyAction: Notification.Action? = null,
        val remoteInput: RemoteInput? = null,
        val markReadAction: Notification.Action? = null,
        val muteAction: Notification.Action? = null,
        val speakerAction: Notification.Action? = null,
        val endCallAction: Notification.Action? = null
    )

    private val iconCache = LruCache<String, ImageBitmap>(48)
    private val actionsMap = mutableMapOf<String, NotificationActionsRef>()
    private val mediaControllers = mutableMapOf<String, MediaController>()
    private val mediaCallbacks = mutableMapOf<String, MediaController.Callback>()
    private var mediaSessionManager: MediaSessionManager? = null

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncMediaSessions(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveActivityEngine.setListenerConnected(true)
        LiveActivityEngine.setActionBridge(this)
        initMediaSessionObserver()
        runCatching {
            activeNotifications?.forEach { processNotification(it) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        LiveActivityEngine.setListenerConnected(false)
        LiveActivityEngine.setActionBridge(null)
        teardownMediaObserver()
        LiveActivityEngine.clearAllRealNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        processNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val id = buildNotificationId(sbn)
        actionsMap.remove(id)
        LiveActivityEngine.removeByNotificationKey(sbn.key)
    }

    private fun processNotification(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        if (isAndroidSystemNotification(sbn)) return
        val notif = sbn.notification ?: return
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notif.extras ?: Bundle()
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()

        if (title.isEmpty() && text.isEmpty()) return

        val category = classifyCategory(sbn.packageName, notif)
        // Media notifications are tracked cleanly via MediaSession when available,
        // so avoid duplicating transport notifications if an active MediaController handles that package.
        if (category == ActivityCategory.MUSIC && mediaControllers.containsKey(sbn.packageName)) {
            return
        }

        val id = buildNotificationId(sbn)
        val appLabel = resolveAppLabel(sbn.packageName)
        val appIcon = getOrLoadAppIcon(sbn.packageName)
        val senderAvatar = extractSenderAvatar(notif)

        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progressVal = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progress = if (progressMax > 0) (progressVal.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f) else null

        var replyAction: Notification.Action? = null
        var remoteInput: RemoteInput? = null
        var markReadAction: Notification.Action? = null
        var muteAction: Notification.Action? = null
        var speakerAction: Notification.Action? = null
        var endCallAction: Notification.Action? = null

        notif.actions?.forEach { action ->
            val actionTitle = action.title?.toString()?.lowercase().orEmpty()
            val inputs = action.remoteInputs
            if (inputs != null && inputs.isNotEmpty() && replyAction == null) {
                replyAction = action
                remoteInput = inputs.first()
            } else if (actionTitle.contains("mark") && actionTitle.contains("read")) {
                markReadAction = action
            } else if (actionTitle.contains("mute") || actionTitle.contains("unmute")) {
                muteAction = action
            } else if (actionTitle.contains("speaker")) {
                speakerAction = action
            } else if (
                actionTitle.contains("hang") ||
                actionTitle.contains("end") ||
                actionTitle.contains("decline") ||
                actionTitle.contains("reject")
            ) {
                endCallAction = action
            }
        }

        actionsMap[id] = NotificationActionsRef(
            contentIntent = notif.contentIntent,
            replyAction = replyAction,
            remoteInput = remoteInput,
            markReadAction = markReadAction,
            muteAction = muteAction,
            speakerAction = speakerAction,
            endCallAction = endCallAction
        )

        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val callStart = if (notif.`when` > 0L) notif.`when` else sbn.postTime

        LiveActivityEngine.upsertActivity(
            LiveActivity(
                id = id,
                packageName = sbn.packageName,
                appLabel = appLabel,
                category = category,
                title = title.ifEmpty { appLabel },
                subtitle = text,
                secondaryText = convTitle.ifEmpty { subText },
                senderName = if (category == ActivityCategory.MESSAGE || category == ActivityCategory.CALL) title else null,
                timestampMillis = sbn.postTime,
                priority = if (isOngoing) 85 else 60,
                isOngoing = isOngoing,
                progress = progress,
                callStartMillis = callStart,
                accentColorArgb = brandColorForPackage(sbn.packageName, category),
                appIconBitmap = appIcon,
                senderAvatarBitmap = senderAvatar,
                hasReplyAction = replyAction != null && remoteInput != null,
                hasMarkReadAction = markReadAction != null,
                hasCallMuteAction = muteAction != null,
                hasCallSpeakerAction = speakerAction != null,
                hasCallEndAction = endCallAction != null,
                isSimulated = false,
                notificationKey = sbn.key
            )
        )
    }

    private fun initMediaSessionObserver() {
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = manager
            val component = ComponentName(this, DynamicNotificationListener::class.java)
            manager.addOnActiveSessionsChangedListener(activeSessionsListener, component)
            syncMediaSessions(manager.getActiveSessions(component))
        }
    }

    private fun teardownMediaObserver() {
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
        mediaCallbacks.forEach { (pkg, cb) ->
            mediaControllers[pkg]?.unregisterCallback(cb)
        }
        mediaCallbacks.clear()
        mediaControllers.clear()
    }

    private fun syncMediaSessions(controllers: List<MediaController>) {
        val activePkgs = controllers.map { it.packageName }.toSet()
        val stalePkgs = mediaControllers.keys.filter { it !in activePkgs }
        stalePkgs.forEach { pkg ->
            mediaCallbacks.remove(pkg)?.let { cb -> mediaControllers[pkg]?.unregisterCallback(cb) }
            mediaControllers.remove(pkg)
            LiveActivityEngine.removeActivity("media_$pkg")
        }

        controllers.forEach { controller ->
            val pkg = controller.packageName
            if (pkg == packageName) return@forEach
            if (!mediaControllers.containsKey(pkg)) {
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        publishMediaActivity(controller)
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        publishMediaActivity(controller)
                    }

                    override fun onSessionDestroyed() {
                        LiveActivityEngine.removeActivity("media_$pkg")
                    }
                }
                mediaControllers[pkg] = controller
                mediaCallbacks[pkg] = callback
                controller.registerCallback(callback)
            }
            publishMediaActivity(controller)
        }
    }

    private fun publishMediaActivity(controller: MediaController) {
        val pkg = controller.packageName
        val state = controller.playbackState
        val stateCode = state?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            LiveActivityEngine.removeActivity("media_$pkg")
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: resolveAppLabel(pkg)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = state?.position ?: 0L
        val artBmp = (metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART))
            ?.let { scaleBitmap(it, 160)?.asImageBitmap() }

        val actions = state?.actions ?: 0L
        val supportsPlayPause = (actions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)) != 0L
        val supportsSkip = (actions and (PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)) != 0L

        LiveActivityEngine.upsertActivity(
            LiveActivity(
                id = "media_$pkg",
                packageName = pkg,
                appLabel = resolveAppLabel(pkg),
                category = ActivityCategory.MUSIC,
                title = title,
                subtitle = artist,
                secondaryText = album,
                timestampMillis = System.currentTimeMillis(),
                priority = 92,
                isOngoing = true,
                isPlaying = stateCode == PlaybackState.STATE_PLAYING,
                durationMs = duration,
                positionMs = position.coerceAtLeast(0L),
                accentColorArgb = brandColorForPackage(pkg, ActivityCategory.MUSIC),
                appIconBitmap = getOrLoadAppIcon(pkg),
                albumArtBitmap = artBmp,
                supportsPlayPause = supportsPlayPause || true,
                supportsSkip = supportsSkip,
                isSimulated = false
            )
        )
    }

    override fun sendReply(activityId: String, replyText: String): Boolean {
        val ref = actionsMap[activityId] ?: return false
        val action = ref.replyAction ?: return false
        val remoteInput = ref.remoteInput ?: return false
        return runCatching {
            val intent = Intent()
            val results = Bundle().apply {
                putCharSequence(remoteInput.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, results)
            action.actionIntent.send(this, 0, intent)
            true
        }.getOrDefault(false)
    }

    override fun markAsRead(activityId: String): Boolean {
        val ref = actionsMap[activityId] ?: return false
        val action = ref.markReadAction ?: return false
        return runCatching {
            action.actionIntent.send()
            true
        }.getOrDefault(false)
    }

    override fun openActivity(activityId: String): Boolean {
        val pendingIntent = actionsMap[activityId]?.contentIntent
        if (pendingIntent != null) {
            val sent = runCatching {
                pendingIntent.send()
                true
            }.getOrDefault(false)
            if (sent) return true
        }
        val pkg = LiveActivityEngine.slotState.value.queue
            .firstOrNull { it.id == activityId }
            ?.packageName ?: return false
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching {
            startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    override fun dismissNotification(activityId: String, removeSource: Boolean) {
        if (!removeSource) return
        val key = LiveActivityEngine.slotState.value.queue
            .firstOrNull { it.id == activityId }
            ?.notificationKey ?: return
        runCatching { cancelNotification(key) }
    }

    override fun togglePlayPause(activityId: String) {
        val pkg = activityId.removePrefix("media_")
        val controller = mediaControllers[pkg] ?: return
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
    }

    override fun skipNext(activityId: String) {
        val pkg = activityId.removePrefix("media_")
        mediaControllers[pkg]?.transportControls?.skipToNext()
    }

    override fun skipPrevious(activityId: String) {
        val pkg = activityId.removePrefix("media_")
        mediaControllers[pkg]?.transportControls?.skipToPrevious()
    }

    override fun toggleCallMute(activityId: String) {
        runCatching { actionsMap[activityId]?.muteAction?.actionIntent?.send() }
    }

    override fun toggleCallSpeaker(activityId: String) {
        runCatching { actionsMap[activityId]?.speakerAction?.actionIntent?.send() }
    }

    override fun endCall(activityId: String) {
        runCatching { actionsMap[activityId]?.endCallAction?.actionIntent?.send() }
    }

    private fun buildNotificationId(sbn: StatusBarNotification): String {
        return "notif_${sbn.packageName}_${sbn.id}_${sbn.tag.orEmpty()}"
    }

    private fun classifyCategory(pkg: String, notif: Notification): ActivityCategory {
        return when (notif.category) {
            Notification.CATEGORY_CALL -> ActivityCategory.CALL
            Notification.CATEGORY_MESSAGE, Notification.CATEGORY_SOCIAL -> ActivityCategory.MESSAGE
            Notification.CATEGORY_TRANSPORT -> ActivityCategory.MUSIC
            Notification.CATEGORY_ALARM -> ActivityCategory.TIMER
            Notification.CATEGORY_PROGRESS -> ActivityCategory.DOWNLOAD
            Notification.CATEGORY_NAVIGATION -> ActivityCategory.NAVIGATION
            else -> when {
                pkg.contains("dialer") || pkg.contains("telecom") -> ActivityCategory.CALL
                pkg.contains("whatsapp") || pkg.contains("discord") || pkg.contains("telegram") ||
                    pkg.contains("messaging") || pkg.contains("instagram") -> ActivityCategory.MESSAGE
                pkg.contains("spotify") || pkg.contains("music") || pkg.contains("vlc") -> ActivityCategory.MUSIC
                pkg.contains("deskclock") || pkg.contains("clock") -> ActivityCategory.TIMER
                else -> ActivityCategory.SYSTEM
            }
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    private fun getOrLoadAppIcon(pkg: String): ImageBitmap? {
        iconCache.get(pkg)?.let { return it }
        val loaded = runCatching {
            val drawable = packageManager.getApplicationIcon(pkg)
            drawableToBitmap(drawable, 96)?.asImageBitmap()
        }.getOrNull()
        if (loaded != null) {
            iconCache.put(pkg, loaded)
        }
        return loaded
    }

    private fun extractSenderAvatar(notif: Notification): ImageBitmap? {
        return runCatching {
            val icon = notif.getLargeIcon() ?: return null
            val drawable = icon.loadDrawable(this) ?: return null
            drawableToBitmap(drawable, 128)?.asImageBitmap()
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return scaleBitmap(drawable.bitmap, sizePx)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap? {
        if (src.width <= 0 || src.height <= 0) return null
        return if (src.width <= maxDim && src.height <= maxDim) {
            src
        } else {
            Bitmap.createScaledBitmap(src, maxDim, maxDim, true)
        }
    }

    private fun brandColorForPackage(pkg: String, category: ActivityCategory): Long {
        return when {
            pkg.contains("whatsapp") -> 0xFF25D366
            pkg.contains("spotify") -> 0xFF1DB954
            pkg.contains("discord") -> 0xFF5865F2
            pkg.contains("telegram") -> 0xFF2AABEE
            pkg.contains("instagram") -> 0xFFE1306C
            pkg.contains("youtube") -> 0xFFFF0033
            category == ActivityCategory.CALL -> 0xFF30D158
            category == ActivityCategory.TIMER -> 0xFFFF9F0A
            else -> 0xFF635BFF
        }
    }

    private fun isAndroidSystemNotification(sbn: StatusBarNotification): Boolean {
        val pkg = sbn.packageName
        if (pkg in SYSTEM_NOTIFICATION_PACKAGES) return true
        val notif = sbn.notification ?: return true
        val category = notif.category
        return category == Notification.CATEGORY_SYSTEM ||
            category == Notification.CATEGORY_SERVICE
    }

    companion object {
        private val SYSTEM_NOTIFICATION_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.providers.settings",
            "com.android.shell"
        )

        fun isActionAvailable(pkg: String): Boolean {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && pkg.isNotEmpty()
        }
    }
}
