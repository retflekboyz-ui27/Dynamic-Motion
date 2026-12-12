package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AnimationPreset
import com.example.model.CapsuleLayoutMode
import com.example.model.DefaultOpenState
import com.example.model.DynamicConfig
import com.example.model.EqualizerStyle
import com.example.model.IdleBehavior
import com.example.model.IslandStyle
import com.example.model.MusicCapsuleMode
import com.example.model.PriorityPreset
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dynamicConfigDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dynamic_motion_config"
)

class ConfigRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CAPSULE_STYLE = stringPreferencesKey("capsule_style")
        val PANEL_STYLE = stringPreferencesKey("panel_style")
        val MONOCHROME_MODE = booleanPreferencesKey("monochrome_mode")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val ISLAND_SURFACE = longPreferencesKey("island_surface")
        val GRADIENT_ENABLED = booleanPreferencesKey("gradient_enabled")
        val CAPSULE_OPACITY = floatPreferencesKey("capsule_opacity")
        val PANEL_GLASS_OPACITY = floatPreferencesKey("panel_glass_opacity")
        val PANEL_GLASS_REFLECTION = floatPreferencesKey("panel_glass_reflection")
        val PANEL_BLUR = floatPreferencesKey("panel_blur")
        val PANEL_GLASS_REFRACTION = floatPreferencesKey("panel_glass_refraction")
        val BORDER_THICKNESS = floatPreferencesKey("border_thickness")
        val SHADOW_INTENSITY = floatPreferencesKey("shadow_intensity")

        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val MAIN_WIDTH = floatPreferencesKey("main_width")
        val MAIN_HEIGHT = floatPreferencesKey("main_height")
        val CIRCULAR_SIZE = floatPreferencesKey("circular_size")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val HORIZONTAL_SPACING = floatPreferencesKey("horizontal_spacing")
        val INTERNAL_PADDING = floatPreferencesKey("internal_padding")
        val ICON_SIZE = floatPreferencesKey("icon_size")
        val PUNCH_HOLE_GAP = floatPreferencesKey("punch_hole_gap")

        val PANEL_WIDTH_FRACTION = floatPreferencesKey("panel_width_fraction")
        val PANEL_MIN_HEIGHT = floatPreferencesKey("panel_min_height")
        val PANEL_PADDING = floatPreferencesKey("panel_padding")
        val PANEL_CORNER_RADIUS = floatPreferencesKey("panel_corner_radius")
        val PANEL_HORIZONTAL_OFFSET = floatPreferencesKey("panel_horizontal_offset")
        val PANEL_TOP_OFFSET = floatPreferencesKey("panel_top_offset")

        val ALIGN_WITH_STATUS_BAR = booleanPreferencesKey("align_with_status_bar")
        val HORIZONTAL_OFFSET = floatPreferencesKey("horizontal_offset")
        val VERTICAL_OFFSET = floatPreferencesKey("vertical_offset")

        val ANIMATION_PRESET = stringPreferencesKey("animation_preset")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val SPRING_STIFFNESS = floatPreferencesKey("spring_stiffness")
        val SPRING_DAMPING = floatPreferencesKey("spring_damping")
        val BOUNCE_INTENSITY = floatPreferencesKey("bounce_intensity")
        val LIQUID_INTENSITY = floatPreferencesKey("liquid_intensity")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")

        val IDLE_MODE_ENABLED = booleanPreferencesKey("idle_mode_enabled")
        val IDLE_BEHAVIOR = stringPreferencesKey("idle_behavior")
        val IDLE_WIDTH = floatPreferencesKey("idle_width")
        val IDLE_HEIGHT = floatPreferencesKey("idle_height")
        val IDLE_OPACITY = floatPreferencesKey("idle_opacity")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val IDLE_AUTO_HIDE_SEC = intPreferencesKey("idle_auto_hide_sec")

        val APP_ICONS_ONLY_CIRCULAR = booleanPreferencesKey("app_icons_only_circular")
        val SHOW_SENDER_AVATAR = booleanPreferencesKey("show_sender_avatar")
        val SHOW_MESSAGE_PREVIEW = booleanPreferencesKey("show_message_preview")
        val MESSAGE_TEXT_SIZE = floatPreferencesKey("message_text_size")
        val INLINE_REPLY_ENABLED = booleanPreferencesKey("inline_reply_enabled")
        val DISMISS_SOURCE_NOTIF = booleanPreferencesKey("dismiss_source_notif")
        val AUTO_DISMISS_SEC = intPreferencesKey("auto_dismiss_sec")
        val PRIORITY_PRESET = stringPreferencesKey("priority_preset")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")

        val MUSIC_CAPSULE_MODE = stringPreferencesKey("music_capsule_mode")
        val EQUALIZER_STYLE = stringPreferencesKey("equalizer_style")
        val EQUALIZER_SPEED = floatPreferencesKey("equalizer_speed")
        val SHOW_ALBUM_ARTWORK = booleanPreferencesKey("show_album_artwork")
        val SHOW_PLAYBACK_PROGRESS = booleanPreferencesKey("show_playback_progress")
        val SHOW_SHUFFLE_REPEAT = booleanPreferencesKey("show_shuffle_repeat")

        val SHOW_CALL_EQUALIZER = booleanPreferencesKey("show_call_equalizer")
        val CALL_BUTTON_SIZE = floatPreferencesKey("call_button_size")
        val CALL_ACTIVE_ACCENT = longPreferencesKey("call_active_accent")

        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val USE_ACCESSIBILITY_OVERLAY = booleanPreferencesKey("use_accessibility_overlay")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val DEFAULT_OPEN_STATE = stringPreferencesKey("default_open_state")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val DEBUG_MODE = booleanPreferencesKey("debug_mode")
    }

    val configFlow: Flow<DynamicConfig> = context.dynamicConfigDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val defaults = DynamicConfig()
            DynamicConfig(
                themeMode = enumOrDefault(prefs[Keys.THEME_MODE], defaults.themeMode),
                capsuleStyle = enumOrDefault(prefs[Keys.CAPSULE_STYLE], defaults.capsuleStyle),
                panelStyle = enumOrDefault(prefs[Keys.PANEL_STYLE], defaults.panelStyle),
                monochromeMode = prefs[Keys.MONOCHROME_MODE] ?: defaults.monochromeMode,
                accentColorArgb = prefs[Keys.ACCENT_COLOR] ?: defaults.accentColorArgb,
                islandSurfaceArgb = prefs[Keys.ISLAND_SURFACE] ?: defaults.islandSurfaceArgb,
                islandGradientEnabled = prefs[Keys.GRADIENT_ENABLED] ?: defaults.islandGradientEnabled,
                capsuleOpacity = prefs[Keys.CAPSULE_OPACITY] ?: defaults.capsuleOpacity,
                panelGlassOpacity = prefs[Keys.PANEL_GLASS_OPACITY] ?: defaults.panelGlassOpacity,
                panelGlassReflection = prefs[Keys.PANEL_GLASS_REFLECTION] ?: defaults.panelGlassReflection,
                panelBlurIntensity = prefs[Keys.PANEL_BLUR] ?: defaults.panelBlurIntensity,
                panelGlassRefraction = prefs[Keys.PANEL_GLASS_REFRACTION] ?: defaults.panelGlassRefraction,
                borderThicknessDp = prefs[Keys.BORDER_THICKNESS] ?: defaults.borderThicknessDp,
                shadowIntensity = prefs[Keys.SHADOW_INTENSITY] ?: defaults.shadowIntensity,

                layoutMode = enumOrDefault(prefs[Keys.LAYOUT_MODE], defaults.layoutMode),
                mainCapsuleWidthDp = prefs[Keys.MAIN_WIDTH] ?: defaults.mainCapsuleWidthDp,
                mainCapsuleHeightDp = prefs[Keys.MAIN_HEIGHT] ?: defaults.mainCapsuleHeightDp,
                circularCapsuleSizeDp = prefs[Keys.CIRCULAR_SIZE] ?: defaults.circularCapsuleSizeDp,
                capsuleCornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: defaults.capsuleCornerRadiusDp,
                horizontalSpacingDp = prefs[Keys.HORIZONTAL_SPACING] ?: defaults.horizontalSpacingDp,
                internalPaddingDp = prefs[Keys.INTERNAL_PADDING] ?: defaults.internalPaddingDp,
                iconSizeDp = prefs[Keys.ICON_SIZE] ?: defaults.iconSizeDp,
                centerPunchHoleGapDp = prefs[Keys.PUNCH_HOLE_GAP] ?: defaults.centerPunchHoleGapDp,

                panelWidthFraction = prefs[Keys.PANEL_WIDTH_FRACTION] ?: defaults.panelWidthFraction,
                panelMinHeightDp = prefs[Keys.PANEL_MIN_HEIGHT] ?: defaults.panelMinHeightDp,
                panelPaddingDp = prefs[Keys.PANEL_PADDING] ?: defaults.panelPaddingDp,
                panelCornerRadiusDp = prefs[Keys.PANEL_CORNER_RADIUS] ?: defaults.panelCornerRadiusDp,
                panelHorizontalOffsetDp = prefs[Keys.PANEL_HORIZONTAL_OFFSET] ?: defaults.panelHorizontalOffsetDp,
                panelTopOffsetDp = prefs[Keys.PANEL_TOP_OFFSET] ?: defaults.panelTopOffsetDp,

                alignWithStatusBar = prefs[Keys.ALIGN_WITH_STATUS_BAR] ?: defaults.alignWithStatusBar,
                horizontalOffsetDp = prefs[Keys.HORIZONTAL_OFFSET] ?: defaults.horizontalOffsetDp,
                verticalOffsetDp = prefs[Keys.VERTICAL_OFFSET] ?: defaults.verticalOffsetDp,

                animationPreset = enumOrDefault(prefs[Keys.ANIMATION_PRESET], defaults.animationPreset),
                animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: defaults.animationSpeed,
                springStiffness = prefs[Keys.SPRING_STIFFNESS] ?: defaults.springStiffness,
                springDamping = prefs[Keys.SPRING_DAMPING] ?: defaults.springDamping,
                bounceIntensity = prefs[Keys.BOUNCE_INTENSITY] ?: defaults.bounceIntensity,
                liquidMorphIntensity = prefs[Keys.LIQUID_INTENSITY] ?: defaults.liquidMorphIntensity,
                reduceMotion = prefs[Keys.REDUCE_MOTION] ?: defaults.reduceMotion,

                idleModeEnabled = prefs[Keys.IDLE_MODE_ENABLED] ?: defaults.idleModeEnabled,
                idleBehavior = enumOrDefault(prefs[Keys.IDLE_BEHAVIOR], defaults.idleBehavior),
                idleWidthDp = prefs[Keys.IDLE_WIDTH] ?: defaults.idleWidthDp,
                idleHeightDp = prefs[Keys.IDLE_HEIGHT] ?: defaults.idleHeightDp,
                idleOpacity = prefs[Keys.IDLE_OPACITY] ?: defaults.idleOpacity,
                use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: defaults.use24HourClock,
                idleAutoHideSeconds = prefs[Keys.IDLE_AUTO_HIDE_SEC] ?: defaults.idleAutoHideSeconds,

                showAppIconsOnlyInCircular = prefs[Keys.APP_ICONS_ONLY_CIRCULAR] ?: defaults.showAppIconsOnlyInCircular,
                showSenderAvatarInPanel = prefs[Keys.SHOW_SENDER_AVATAR] ?: defaults.showSenderAvatarInPanel,
                showMessagePreview = prefs[Keys.SHOW_MESSAGE_PREVIEW] ?: defaults.showMessagePreview,
                messageTextSizeSp = prefs[Keys.MESSAGE_TEXT_SIZE] ?: defaults.messageTextSizeSp,
                inlineReplyEnabled = prefs[Keys.INLINE_REPLY_ENABLED] ?: defaults.inlineReplyEnabled,
                dismissSourceNotification = prefs[Keys.DISMISS_SOURCE_NOTIF] ?: defaults.dismissSourceNotification,
                autoDismissSeconds = prefs[Keys.AUTO_DISMISS_SEC] ?: defaults.autoDismissSeconds,
                priorityPreset = enumOrDefault(prefs[Keys.PRIORITY_PRESET], defaults.priorityPreset),
                blockedPackages = prefs[Keys.BLOCKED_PACKAGES] ?: defaults.blockedPackages,

                musicCapsuleMode = enumOrDefault(prefs[Keys.MUSIC_CAPSULE_MODE], defaults.musicCapsuleMode),
                equalizerStyle = enumOrDefault(prefs[Keys.EQUALIZER_STYLE], defaults.equalizerStyle),
                equalizerSpeed = prefs[Keys.EQUALIZER_SPEED] ?: defaults.equalizerSpeed,
                showAlbumArtwork = prefs[Keys.SHOW_ALBUM_ARTWORK] ?: defaults.showAlbumArtwork,
                showPlaybackProgress = prefs[Keys.SHOW_PLAYBACK_PROGRESS] ?: defaults.showPlaybackProgress,
                showShuffleRepeat = prefs[Keys.SHOW_SHUFFLE_REPEAT] ?: defaults.showShuffleRepeat,

                showCallEqualizer = prefs[Keys.SHOW_CALL_EQUALIZER] ?: defaults.showCallEqualizer,
                callButtonSizeDp = prefs[Keys.CALL_BUTTON_SIZE] ?: defaults.callButtonSizeDp,
                callActiveAccentArgb = prefs[Keys.CALL_ACTIVE_ACCENT] ?: defaults.callActiveAccentArgb,

                overlayServiceEnabled = prefs[Keys.OVERLAY_ENABLED] ?: defaults.overlayServiceEnabled,
                useAccessibilityOverlay = prefs[Keys.USE_ACCESSIBILITY_OVERLAY] ?: defaults.useAccessibilityOverlay,
                autoSave = prefs[Keys.AUTO_SAVE] ?: defaults.autoSave,
                defaultOpenState = enumOrDefault(prefs[Keys.DEFAULT_OPEN_STATE], defaults.defaultOpenState),
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: defaults.hapticFeedback,
                startOnBoot = prefs[Keys.START_ON_BOOT] ?: defaults.startOnBoot,
                debugMode = prefs[Keys.DEBUG_MODE] ?: defaults.debugMode
            )
        }

    suspend fun saveConfig(config: DynamicConfig) {
        context.dynamicConfigDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = config.themeMode.name
            prefs[Keys.CAPSULE_STYLE] = config.capsuleStyle.name
            prefs[Keys.PANEL_STYLE] = config.panelStyle.name
            prefs[Keys.MONOCHROME_MODE] = config.monochromeMode
            prefs[Keys.ACCENT_COLOR] = config.accentColorArgb
            prefs[Keys.ISLAND_SURFACE] = config.islandSurfaceArgb
            prefs[Keys.GRADIENT_ENABLED] = config.islandGradientEnabled
            prefs[Keys.CAPSULE_OPACITY] = config.capsuleOpacity
            prefs[Keys.PANEL_GLASS_OPACITY] = config.panelGlassOpacity
            prefs[Keys.PANEL_GLASS_REFLECTION] = config.panelGlassReflection
            prefs[Keys.PANEL_BLUR] = config.panelBlurIntensity
            prefs[Keys.PANEL_GLASS_REFRACTION] = config.panelGlassRefraction
            prefs[Keys.BORDER_THICKNESS] = config.borderThicknessDp
            prefs[Keys.SHADOW_INTENSITY] = config.shadowIntensity

            prefs[Keys.LAYOUT_MODE] = config.layoutMode.name
            prefs[Keys.MAIN_WIDTH] = config.mainCapsuleWidthDp
            prefs[Keys.MAIN_HEIGHT] = config.mainCapsuleHeightDp
            prefs[Keys.CIRCULAR_SIZE] = config.circularCapsuleSizeDp
            prefs[Keys.CORNER_RADIUS] = config.capsuleCornerRadiusDp
            prefs[Keys.HORIZONTAL_SPACING] = config.horizontalSpacingDp
            prefs[Keys.INTERNAL_PADDING] = config.internalPaddingDp
            prefs[Keys.ICON_SIZE] = config.iconSizeDp
            prefs[Keys.PUNCH_HOLE_GAP] = config.centerPunchHoleGapDp

            prefs[Keys.PANEL_WIDTH_FRACTION] = config.panelWidthFraction
            prefs[Keys.PANEL_MIN_HEIGHT] = config.panelMinHeightDp
            prefs[Keys.PANEL_PADDING] = config.panelPaddingDp
            prefs[Keys.PANEL_CORNER_RADIUS] = config.panelCornerRadiusDp
            prefs[Keys.PANEL_HORIZONTAL_OFFSET] = config.panelHorizontalOffsetDp
            prefs[Keys.PANEL_TOP_OFFSET] = config.panelTopOffsetDp

            prefs[Keys.ALIGN_WITH_STATUS_BAR] = config.alignWithStatusBar
            prefs[Keys.HORIZONTAL_OFFSET] = config.horizontalOffsetDp
            prefs[Keys.VERTICAL_OFFSET] = config.verticalOffsetDp

            prefs[Keys.ANIMATION_PRESET] = config.animationPreset.name
            prefs[Keys.ANIMATION_SPEED] = config.animationSpeed
            prefs[Keys.SPRING_STIFFNESS] = config.springStiffness
            prefs[Keys.SPRING_DAMPING] = config.springDamping
            prefs[Keys.BOUNCE_INTENSITY] = config.bounceIntensity
            prefs[Keys.LIQUID_INTENSITY] = config.liquidMorphIntensity
            prefs[Keys.REDUCE_MOTION] = config.reduceMotion

            prefs[Keys.IDLE_MODE_ENABLED] = config.idleModeEnabled
            prefs[Keys.IDLE_BEHAVIOR] = config.idleBehavior.name
            prefs[Keys.IDLE_WIDTH] = config.idleWidthDp
            prefs[Keys.IDLE_HEIGHT] = config.idleHeightDp
            prefs[Keys.IDLE_OPACITY] = config.idleOpacity
            prefs[Keys.USE_24H_CLOCK] = config.use24HourClock
            prefs[Keys.IDLE_AUTO_HIDE_SEC] = config.idleAutoHideSeconds

            prefs[Keys.APP_ICONS_ONLY_CIRCULAR] = config.showAppIconsOnlyInCircular
            prefs[Keys.SHOW_SENDER_AVATAR] = config.showSenderAvatarInPanel
            prefs[Keys.SHOW_MESSAGE_PREVIEW] = config.showMessagePreview
            prefs[Keys.MESSAGE_TEXT_SIZE] = config.messageTextSizeSp
            prefs[Keys.INLINE_REPLY_ENABLED] = config.inlineReplyEnabled
            prefs[Keys.DISMISS_SOURCE_NOTIF] = config.dismissSourceNotification
            prefs[Keys.AUTO_DISMISS_SEC] = config.autoDismissSeconds
            prefs[Keys.PRIORITY_PRESET] = config.priorityPreset.name
            prefs[Keys.BLOCKED_PACKAGES] = config.blockedPackages

            prefs[Keys.MUSIC_CAPSULE_MODE] = config.musicCapsuleMode.name
            prefs[Keys.EQUALIZER_STYLE] = config.equalizerStyle.name
            prefs[Keys.EQUALIZER_SPEED] = config.equalizerSpeed
            prefs[Keys.SHOW_ALBUM_ARTWORK] = config.showAlbumArtwork
            prefs[Keys.SHOW_PLAYBACK_PROGRESS] = config.showPlaybackProgress
            prefs[Keys.SHOW_SHUFFLE_REPEAT] = config.showShuffleRepeat

            prefs[Keys.SHOW_CALL_EQUALIZER] = config.showCallEqualizer
            prefs[Keys.CALL_BUTTON_SIZE] = config.callButtonSizeDp
            prefs[Keys.CALL_ACTIVE_ACCENT] = config.callActiveAccentArgb

            prefs[Keys.OVERLAY_ENABLED] = config.overlayServiceEnabled
            prefs[Keys.USE_ACCESSIBILITY_OVERLAY] = config.useAccessibilityOverlay
            prefs[Keys.AUTO_SAVE] = config.autoSave
            prefs[Keys.DEFAULT_OPEN_STATE] = config.defaultOpenState.name
            prefs[Keys.HAPTIC_FEEDBACK] = config.hapticFeedback
            prefs[Keys.START_ON_BOOT] = config.startOnBoot
            prefs[Keys.DEBUG_MODE] = config.debugMode
        }
    }

    suspend fun resetConfig() {
        saveConfig(DynamicConfig())
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
