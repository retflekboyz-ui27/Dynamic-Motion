package com.example.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    CUSTOM("Custom")
}

enum class IslandStyle(val label: String) {
    OBSIDIAN("Solid Obsidian"),
    IOS_LIQUID_GLASS("iOS Liquid Glass"),
    ONE_UI_MATTE("One UI Matte")
}

enum class CapsuleLayoutMode(val label: String) {
    THREE_CAPSULE("Three Capsule"),
    DUAL_CAPSULE("Dual Capsule"),
    SINGLE_CAPSULE("Single Capsule")
}

enum class AnimationPreset(val label: String) {
    IOS_SMOOTH("iOS Smooth"),
    ONE_UI_SOFT("One UI Soft"),
    LIQUID_SQUISHY("Liquid Squishy"),
    ELASTIC_BOUNCE("Elastic Bounce"),
    MINIMAL("Minimal"),
    CUSTOM("Custom")
}

enum class IdleBehavior(val label: String) {
    HIDDEN("Hidden"),
    MINIMAL_PILL("Minimal Pill"),
    CLOCK("Clock"),
    BATTERY("Battery"),
    CUSTOM_ICON("Custom Icon"),
    ALWAYS_VISIBLE("Always Visible")
}

enum class MusicCapsuleMode(val label: String) {
    APP_ICON("App Icon"),
    ALBUM_ARTWORK("Album Art"),
    WAVEFORM("Waveform"),
    EQUALIZER("Equalizer"),
    TRACK_TITLE("Track Title"),
    MINIMAL_INDICATOR("Minimal Dot")
}

enum class EqualizerStyle(val label: String) {
    BARS("Bars"),
    WAVEFORM("Waveform"),
    PULSE("Pulse"),
    DOTS("Dots")
}

enum class DefaultOpenState(val label: String) {
    QUICK("Quick"),
    EXPANDED("Expanded"),
    COMPACT("Compact")
}

enum class PriorityPreset(val label: String) {
    CALL_FIRST("Call > Music > Message"),
    MUSIC_FIRST("Music > Call > Message"),
    MESSAGE_FIRST("Call > Message > Music")
}

data class ResolvedMotionParams(
    val stiffness: Float,
    val dampingRatio: Float,
    val durationMs: Int,
    val stretchFactor: Float,
    val bounceFactor: Float
)

data class DynamicConfig(
    // Appearance (Capsule & Expanded Panel styles separated)
    val themeMode: ThemeMode = ThemeMode.DARK,
    val capsuleStyle: IslandStyle = IslandStyle.OBSIDIAN,
    val panelStyle: IslandStyle = IslandStyle.IOS_LIQUID_GLASS,
    val monochromeMode: Boolean = false,
    val accentColorArgb: Long = 0xFF635BFF,
    val islandSurfaceArgb: Long = 0xFF070709,
    val islandGradientEnabled: Boolean = true,
    val capsuleOpacity: Float = 0.98f,
    val panelGlassOpacity: Float = 0.56f,
    val panelGlassReflection: Float = 0.72f,
    val panelBlurIntensity: Float = 0.72f,
    val panelGlassRefraction: Float = 0.68f,
    val borderThicknessDp: Float = 1.0f,
    val shadowIntensity: Float = 0.65f,

    // Capsule Editor (compact proportions so it fits cleanly in status bar)
    val layoutMode: CapsuleLayoutMode = CapsuleLayoutMode.THREE_CAPSULE,
    val mainCapsuleWidthDp: Float = 114f,
    val mainCapsuleHeightDp: Float = 28f,
    val circularCapsuleSizeDp: Float = 28f,
    val capsuleCornerRadiusDp: Float = 20f,
    val horizontalSpacingDp: Float = 6f,
    val internalPaddingDp: Float = 8f,
    val iconSizeDp: Float = 15f,
    val centerPunchHoleGapDp: Float = 32f,

    // Expanded Panel (Independent Size & Position)
    val panelWidthFraction: Float = 0.92f,
    val panelMinHeightDp: Float = 0f,
    val panelPaddingDp: Float = 18f,
    val panelCornerRadiusDp: Float = 32f,
    val panelHorizontalOffsetDp: Float = 0f,
    val panelTopOffsetDp: Float = 10f,

    // Capsule Position Editor
    val alignWithStatusBar: Boolean = true,
    val horizontalOffsetDp: Float = 0f,
    val verticalOffsetDp: Float = 4f,

    // Animation Engine
    val animationPreset: AnimationPreset = AnimationPreset.LIQUID_SQUISHY,
    val animationSpeed: Float = 1.0f,
    val springStiffness: Float = 380f,
    val springDamping: Float = 0.68f,
    val bounceIntensity: Float = 0.55f,
    val liquidMorphIntensity: Float = 0.75f,
    val reduceMotion: Boolean = false,

    // Idle Mode
    val idleModeEnabled: Boolean = true,
    val idleBehavior: IdleBehavior = IdleBehavior.CLOCK,
    val idleWidthDp: Float = 86f,
    val idleHeightDp: Float = 24f,
    val idleOpacity: Float = 0.92f,
    val use24HourClock: Boolean = true,
    val idleAutoHideSeconds: Int = 0,

    // Notification Editor
    val showAppIconsOnlyInCircular: Boolean = true,
    val showSenderAvatarInPanel: Boolean = true,
    val showMessagePreview: Boolean = true,
    val messageTextSizeSp: Float = 13.5f,
    val inlineReplyEnabled: Boolean = true,
    val dismissSourceNotification: Boolean = true,
    val autoDismissSeconds: Int = 8,
    val priorityPreset: PriorityPreset = PriorityPreset.CALL_FIRST,
    val blockedPackages: Set<String> = emptySet(),

    // Music Editor
    val musicCapsuleMode: MusicCapsuleMode = MusicCapsuleMode.ALBUM_ARTWORK,
    val equalizerStyle: EqualizerStyle = EqualizerStyle.BARS,
    val equalizerSpeed: Float = 1.0f,
    val showAlbumArtwork: Boolean = true,
    val showPlaybackProgress: Boolean = true,
    val showShuffleRepeat: Boolean = true,

    // Call Editor
    val showCallEqualizer: Boolean = true,
    val callButtonSizeDp: Float = 48f,
    val callActiveAccentArgb: Long = 0xFF30D158,

    // App Settings & Persistence
    val overlayServiceEnabled: Boolean = false,
    val useAccessibilityOverlay: Boolean = true,
    val autoSave: Boolean = true,
    val defaultOpenState: DefaultOpenState = DefaultOpenState.QUICK,
    val hapticFeedback: Boolean = true,
    val startOnBoot: Boolean = true,
    val debugMode: Boolean = false
) {
    fun resolveMotion(): ResolvedMotionParams {
        if (reduceMotion || animationPreset == AnimationPreset.MINIMAL) {
            return ResolvedMotionParams(
                stiffness = 700f,
                dampingRatio = 1.0f,
                durationMs = 150,
                stretchFactor = 0.0f,
                bounceFactor = 0.0f
            )
        }
        val speedFactor = animationSpeed.coerceIn(0.4f, 2.0f)
        return when (animationPreset) {
            AnimationPreset.IOS_SMOOTH -> ResolvedMotionParams(
                stiffness = 420f * speedFactor,
                dampingRatio = 0.78f,
                durationMs = (320 / speedFactor).toInt(),
                stretchFactor = 0.45f,
                bounceFactor = 0.35f
            )
            AnimationPreset.ONE_UI_SOFT -> ResolvedMotionParams(
                stiffness = 340f * speedFactor,
                dampingRatio = 0.84f,
                durationMs = (360 / speedFactor).toInt(),
                stretchFactor = 0.35f,
                bounceFactor = 0.20f
            )
            AnimationPreset.LIQUID_SQUISHY -> ResolvedMotionParams(
                stiffness = 310f * speedFactor,
                dampingRatio = 0.62f,
                durationMs = (420 / speedFactor).toInt(),
                stretchFactor = 0.85f,
                bounceFactor = 0.70f
            )
            AnimationPreset.ELASTIC_BOUNCE -> ResolvedMotionParams(
                stiffness = 280f * speedFactor,
                dampingRatio = 0.52f,
                durationMs = (460 / speedFactor).toInt(),
                stretchFactor = 0.75f,
                bounceFactor = 0.90f
            )
            AnimationPreset.MINIMAL -> ResolvedMotionParams(700f, 1.0f, 150, 0f, 0f)
            AnimationPreset.CUSTOM -> ResolvedMotionParams(
                stiffness = springStiffness * speedFactor,
                dampingRatio = springDamping.coerceIn(0.4f, 1.0f),
                durationMs = (360 / speedFactor).toInt(),
                stretchFactor = liquidMorphIntensity,
                bounceFactor = bounceIntensity
            )
        }
    }
}
