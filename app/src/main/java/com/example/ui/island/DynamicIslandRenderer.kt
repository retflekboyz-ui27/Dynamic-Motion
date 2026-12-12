package com.example.ui.island

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiveActivityEngine
import com.example.model.ActivityCategory
import com.example.model.DynamicConfig
import com.example.model.IdleBehavior
import com.example.model.IslandSlotState
import com.example.model.IslandStyle
import com.example.model.LiveActivity
import com.example.model.MusicCapsuleMode
import com.example.model.ResolvedMotionParams
import com.example.ui.theme.CrimsonEnd
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.SignalEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DynamicIslandHost(
    config: DynamicConfig,
    slotState: IslandSlotState,
    isOverlayContext: Boolean,
    modifier: Modifier = Modifier,
    expandedTopClearance: Dp = 0.dp,
    onCapsuleTap: (String) -> Unit,
    onCollapse: () -> Unit,
    onSendReply: (String, String) -> Unit,
    onMarkRead: (String) -> Unit,
    onMuteShortcut: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onPlayPause: (String) -> Unit,
    onSkipNext: (String) -> Unit,
    onSkipPrevious: (String) -> Unit,
    onCallMute: (String) -> Unit,
    onCallSpeaker: (String) -> Unit,
    onEndCall: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val motion = remember(config.animationPreset, config.animationSpeed, config.springStiffness, config.springDamping, config.bounceIntensity, config.liquidMorphIntensity, config.reduceMotion) {
        config.resolveMotion()
    }

    val expandedActivity = slotState.expandedActivity
    val isExpanded = expandedActivity != null

    // Liquid organic stretch/squash impulse whenever capsules swap, appear/disappear, or expand
    val liquidPulse = remember { Animatable(1f) }
    LaunchedEffect(
        slotState.expandedActivityId,
        slotState.activeCount,
        slotState.center?.id,
        slotState.left?.id,
        slotState.right?.id
    ) {
        if (motion.stretchFactor > 0.01f) {
            liquidPulse.snapTo(1f + (0.11f * motion.stretchFactor))
            liquidPulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = motion.dampingRatio,
                    stiffness = motion.stiffness
                )
            )
        } else {
            liquidPulse.snapTo(1f)
        }
    }

    val scaleX by animateFloatAsState(
        targetValue = liquidPulse.value,
        animationSpec = spring(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness),
        label = "liquid_scale_x"
    )
    val scaleY by animateFloatAsState(
        targetValue = 2f - liquidPulse.value,
        animationSpec = spring(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness),
        label = "liquid_scale_y"
    )

    val baseSurface = Color(config.islandSurfaceArgb)
    val (capsuleSurfaceBrush, capsuleBorderBrush) = remember(
        baseSurface,
        config.capsuleStyle,
        config.islandGradientEnabled,
        config.monochromeMode
    ) {
        buildStyleBrushes(
            style = config.capsuleStyle,
            baseSurface = baseSurface,
            gradientEnabled = config.islandGradientEnabled,
            monochromeMode = config.monochromeMode,
            glassOpacity = 0.68f,
            glassReflection = 0.65f,
            glassRefraction = 0.72f
        )
    }

    val (panelSurfaceBrush, panelBorderBrush) = remember(
        baseSurface,
        config.panelStyle,
        config.islandGradientEnabled,
        config.monochromeMode,
        config.panelGlassOpacity,
        config.panelGlassReflection,
        config.panelGlassRefraction
    ) {
        buildStyleBrushes(
            style = config.panelStyle,
            baseSurface = baseSurface,
            gradientEnabled = config.islandGradientEnabled,
            monochromeMode = config.monochromeMode,
            glassOpacity = config.panelGlassOpacity,
            glassReflection = config.panelGlassReflection,
            glassRefraction = config.panelGlassRefraction
        )
    }

    val triggerHaptic: () -> Unit = {
        if (config.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    var backdropSwipeY by remember(expandedActivity?.id) { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .then(if (isExpanded && isOverlayContext) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .then(
                if (isExpanded) {
                    Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                triggerHaptic()
                                onCollapse()
                            }
                        )
                        .pointerInput(expandedActivity?.id) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (backdropSwipeY < -28f) {
                                        triggerHaptic()
                                        onCollapse()
                                    }
                                    backdropSwipeY = 0f
                                },
                                onDragCancel = { backdropSwipeY = 0f }
                            ) { _, dragAmount ->
                                backdropSwipeY += dragAmount
                            }
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        val intOffsetLiquidSpring = remember(motion) {
            spring<IntOffset>(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness)
        }
        val intSizeLiquidSpring = remember(motion) {
            spring<IntSize>(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness)
        }
        val floatLiquidSpring = remember(motion) {
            spring<Float>(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness)
        }

        Column(
            modifier = Modifier
                .graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = expandedActivity,
                contentAlignment = Alignment.TopCenter,
                transitionSpec = {
                    val expanding = targetState != null
                    if (expanding) {
                        (fadeIn(tween((motion.durationMs * 0.68f).toInt())) +
                            scaleIn(
                                initialScale = 0.28f,
                                transformOrigin = TransformOrigin(0.5f, 0f),
                                animationSpec = spring(
                                    dampingRatio = motion.dampingRatio,
                                    stiffness = motion.stiffness
                                )
                            ) +
                            expandVertically(
                                expandFrom = Alignment.Top,
                                animationSpec = spring(
                                    dampingRatio = motion.dampingRatio,
                                    stiffness = motion.stiffness
                                )
                            )).togetherWith(
                            fadeOut(tween((motion.durationMs * 0.32f).toInt())) +
                                scaleOut(
                                    targetScale = 1.22f,
                                    transformOrigin = TransformOrigin(0.5f, 0f),
                                    animationSpec = tween((motion.durationMs * 0.36f).toInt())
                                )
                        ).using(SizeTransform(clip = false))
                    } else {
                        (fadeIn(
                            tween(
                                durationMillis = (motion.durationMs * 0.58f).toInt(),
                                delayMillis = (motion.durationMs * 0.14f).toInt()
                            )
                        ) +
                            scaleIn(
                                initialScale = 1.32f,
                                transformOrigin = TransformOrigin(0.5f, 0f),
                                animationSpec = spring(
                                    dampingRatio = motion.dampingRatio,
                                    stiffness = motion.stiffness
                                )
                            )).togetherWith(
                            fadeOut(tween((motion.durationMs * 0.60f).toInt())) +
                                scaleOut(
                                    targetScale = 0.26f,
                                    transformOrigin = TransformOrigin(0.5f, 0f),
                                    animationSpec = spring(
                                        dampingRatio = motion.dampingRatio,
                                        stiffness = motion.stiffness
                                    )
                                ) +
                                shrinkVertically(
                                    shrinkTowards = Alignment.Top,
                                    animationSpec = spring(
                                        dampingRatio = motion.dampingRatio,
                                        stiffness = motion.stiffness
                                    )
                                )
                        ).using(SizeTransform(clip = false))
                    }
                },
                label = "island_morph_content"
            ) { currentExpanded ->
                if (currentExpanded != null) {
                    // Capsules are completely hidden while expanded; panel clears status bar cleanly.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (expandedTopClearance > 0.dp) {
                            Spacer(modifier = Modifier.height(expandedTopClearance))
                        }

                        ExpandedPanelCard(
                            activity = currentExpanded,
                            config = config,
                            surfaceBrush = panelSurfaceBrush,
                            borderBrush = panelBorderBrush,
                            onCollapse = {
                                triggerHaptic()
                                onCollapse()
                            },
                            onSendReply = onSendReply,
                            onMarkRead = onMarkRead,
                            onMuteShortcut = onMuteShortcut,
                            onOpenApp = onOpenApp,
                            onDismiss = onDismiss,
                            onPlayPause = onPlayPause,
                            onSkipNext = onSkipNext,
                            onSkipPrevious = onSkipPrevious,
                            onCallMute = onCallMute,
                            onCallSpeaker = onCallSpeaker,
                            onEndCall = onEndCall
                        )
                    }
                } else {
                    // Collapsed Capsule Layout (Idle / 1 / 2 / 3 Capsules) with independent capsule offset
                    Box(
                        modifier = Modifier.offset { IntOffset(config.horizontalOffsetDp.dp.roundToPx(), 0) },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = slotState.activeCount == 0,
                            contentAlignment = Alignment.Center,
                            transitionSpec = {
                                (fadeIn(tween((motion.durationMs * 0.7f).toInt())) +
                                    scaleIn(
                                        initialScale = 0.72f,
                                        animationSpec = floatLiquidSpring
                                    )).togetherWith(
                                    fadeOut(tween((motion.durationMs * 0.45f).toInt())) +
                                        scaleOut(
                                            targetScale = 0.78f,
                                            animationSpec = tween((motion.durationMs * 0.45f).toInt())
                                        )
                                ).using(SizeTransform(clip = false))
                            },
                            label = "idle_active_morph"
                        ) { isIdle ->
                            if (isIdle) {
                                IdleCapsule(
                                    config = config,
                                    slotState = slotState,
                                    isOverlayContext = isOverlayContext,
                                    surfaceBrush = capsuleSurfaceBrush,
                                    borderBrush = capsuleBorderBrush
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(config.horizontalSpacingDp.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .animateContentSize(animationSpec = intSizeLiquidSpring)
                                        .testTag("capsule_row")
                                ) {
                                    AnimatedVisibility(
                                        visible = slotState.left != null,
                                        enter = fadeIn(tween((motion.durationMs * 0.65f).toInt())) +
                                            slideInHorizontally(
                                                initialOffsetX = { it + 22 },
                                                animationSpec = intOffsetLiquidSpring
                                            ) +
                                            expandHorizontally(
                                                expandFrom = Alignment.End,
                                                animationSpec = intSizeLiquidSpring
                                            ) +
                                            scaleIn(
                                                initialScale = 0.42f,
                                                transformOrigin = TransformOrigin(1f, 0.5f),
                                                animationSpec = floatLiquidSpring
                                            ),
                                        exit = fadeOut(tween((motion.durationMs * 0.45f).toInt())) +
                                            slideOutHorizontally(
                                                targetOffsetX = { it + 22 },
                                                animationSpec = intOffsetLiquidSpring
                                            ) +
                                            shrinkHorizontally(
                                                shrinkTowards = Alignment.End,
                                                animationSpec = intSizeLiquidSpring
                                            ) +
                                            scaleOut(
                                                targetScale = 0.42f,
                                                transformOrigin = TransformOrigin(1f, 0.5f),
                                                animationSpec = floatLiquidSpring
                                            )
                                    ) {
                                        slotState.left?.let { leftActivity ->
                                            CircularCapsuleItem(
                                                activity = leftActivity,
                                                config = config,
                                                motion = motion,
                                                surfaceBrush = capsuleSurfaceBrush,
                                                borderBrush = capsuleBorderBrush,
                                                onClick = {
                                                    triggerHaptic()
                                                    onCapsuleTap(leftActivity.id)
                                                }
                                            )
                                        }
                                    }

                                    slotState.center?.let { centerActivity ->
                                        CenterMainCapsule(
                                            activity = centerActivity,
                                            config = config,
                                            motion = motion,
                                            surfaceBrush = capsuleSurfaceBrush,
                                            borderBrush = capsuleBorderBrush,
                                            onClick = {
                                                triggerHaptic()
                                                onCapsuleTap(centerActivity.id)
                                            }
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = slotState.right != null,
                                        enter = fadeIn(tween((motion.durationMs * 0.65f).toInt())) +
                                            slideInHorizontally(
                                                initialOffsetX = { -it - 22 },
                                                animationSpec = intOffsetLiquidSpring
                                            ) +
                                            expandHorizontally(
                                                expandFrom = Alignment.Start,
                                                animationSpec = intSizeLiquidSpring
                                            ) +
                                            scaleIn(
                                                initialScale = 0.42f,
                                                transformOrigin = TransformOrigin(0f, 0.5f),
                                                animationSpec = floatLiquidSpring
                                            ),
                                        exit = fadeOut(tween((motion.durationMs * 0.45f).toInt())) +
                                            slideOutHorizontally(
                                                targetOffsetX = { -it - 22 },
                                                animationSpec = intOffsetLiquidSpring
                                            ) +
                                            shrinkHorizontally(
                                                shrinkTowards = Alignment.Start,
                                                animationSpec = intSizeLiquidSpring
                                            ) +
                                            scaleOut(
                                                targetScale = 0.42f,
                                                transformOrigin = TransformOrigin(0f, 0.5f),
                                                animationSpec = floatLiquidSpring
                                            )
                                    ) {
                                        slotState.right?.let { rightActivity ->
                                            CircularCapsuleItem(
                                                activity = rightActivity,
                                                config = config,
                                                motion = motion,
                                                surfaceBrush = capsuleSurfaceBrush,
                                                borderBrush = capsuleBorderBrush,
                                                onClick = {
                                                    triggerHaptic()
                                                    onCapsuleTap(rightActivity.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleCapsule(
    config: DynamicConfig,
    slotState: IslandSlotState,
    isOverlayContext: Boolean,
    surfaceBrush: Brush,
    borderBrush: Brush
) {
    if (config.idleModeEnabled || config.idleBehavior == IdleBehavior.HIDDEN) {
        return
    }

    val width by animateDpAsState(config.idleWidthDp.dp, label = "idle_w")
    val height by animateDpAsState(config.idleHeightDp.dp, label = "idle_h")
    val shape = RoundedCornerShape(config.capsuleCornerRadiusDp.dp)

    val nowFormat = remember(config.use24HourClock) {
        SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val timeText = nowFormat.format(Date())

    val effectiveBorderWidth = if (config.capsuleStyle == IslandStyle.IOS_LIQUID_GLASS) {
        config.borderThicknessDp.coerceAtLeast(1.1f)
    } else {
        config.borderThicknessDp
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .alpha(config.idleOpacity)
            .shadow(
                elevation = (10f * config.shadowIntensity).dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(shape)
            .background(surfaceBrush)
            .liquidGlassHighlight(config.capsuleStyle)
            .then(
                if (effectiveBorderWidth > 0.05f) {
                    Modifier.border(effectiveBorderWidth.dp, borderBrush, shape)
                } else Modifier
            )
            .padding(horizontal = 9.dp)
            .testTag("idle_capsule"),
        contentAlignment = Alignment.Center
    ) {
        when (config.idleBehavior) {
            IdleBehavior.HIDDEN -> Unit
            IdleBehavior.MINIMAL_PILL, IdleBehavior.ALWAYS_VISIBLE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                    if (config.idleBehavior == IdleBehavior.ALWAYS_VISIBLE) {
                        Text(
                            text = "IDLE",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 9.sp,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            IdleBehavior.CLOCK -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.45f))
                    )
                    Text(
                        text = timeText,
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            IdleBehavior.BATTERY -> {
                val batColor = if (slotState.isCharging) SignalEmerald else Color.White.copy(alpha = 0.85f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = "Battery",
                        tint = batColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${slotState.batteryLevel}%",
                        color = batColor,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            IdleBehavior.CUSTOM_ICON -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.8f))
                    )
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.8f))
                    )
                }
            }
        }
    }
}

@Composable
private fun CircularCapsuleItem(
    activity: LiveActivity,
    config: DynamicConfig,
    motion: ResolvedMotionParams,
    surfaceBrush: Brush,
    borderBrush: Brush,
    onClick: () -> Unit
) {
    val size by animateDpAsState(
        targetValue = config.circularCapsuleSizeDp.dp,
        animationSpec = spring(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness),
        label = "circ_size"
    )
    val shape = CircleShape

    val effectiveBorderWidth = if (config.capsuleStyle == IslandStyle.IOS_LIQUID_GLASS) {
        config.borderThicknessDp.coerceAtLeast(1.1f)
    } else {
        config.borderThicknessDp
    }

    Box(
        modifier = Modifier
            .size(size)
            .alpha(config.capsuleOpacity)
            .shadow(
                elevation = (10f * config.shadowIntensity).dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(shape)
            .background(surfaceBrush)
            .liquidGlassHighlight(config.capsuleStyle)
            .then(
                if (effectiveBorderWidth > 0.05f) {
                    Modifier.border(effectiveBorderWidth.dp, borderBrush, shape)
                } else Modifier
            )
            .clickable(onClick = onClick)
            .testTag("circular_capsule_${activity.id}"),
        contentAlignment = Alignment.Center
    ) {
        // Liquid swap transition when an activity swaps into/out of a circular capsule slot
        AnimatedContent(
            targetState = activity,
            contentKey = { it.id },
            contentAlignment = Alignment.Center,
            transitionSpec = {
                (fadeIn(tween((motion.durationMs * 0.6f).toInt())) +
                    scaleIn(
                        initialScale = 0.52f,
                        animationSpec = spring(
                            dampingRatio = motion.dampingRatio,
                            stiffness = motion.stiffness
                        )
                    )).togetherWith(
                    fadeOut(tween((motion.durationMs * 0.45f).toInt())) +
                        scaleOut(
                            targetScale = 0.52f,
                            animationSpec = tween((motion.durationMs * 0.45f).toInt())
                        )
                )
            },
            label = "circular_swap_morph"
        ) { currentItem ->
            if (currentItem.category == ActivityCategory.MUSIC &&
                !config.showAppIconsOnlyInCircular &&
                config.musicCapsuleMode == MusicCapsuleMode.ALBUM_ARTWORK &&
                currentItem.albumArtBitmap != null
            ) {
                AlbumArtworkTile(
                    activity = currentItem,
                    size = config.iconSizeDp.dp + 3.dp,
                    cornerRadius = 99.dp,
                    monochromeMode = config.monochromeMode
                )
            } else {
                ActivityAppBadge(
                    activity = currentItem,
                    iconSize = config.iconSizeDp.dp,
                    monochromeMode = config.monochromeMode
                )
            }
        }
    }
}

@Composable
private fun CenterMainCapsule(
    activity: LiveActivity,
    config: DynamicConfig,
    motion: ResolvedMotionParams,
    surfaceBrush: Brush,
    borderBrush: Brush,
    onClick: () -> Unit
) {
    val targetWidth = when (activity.category) {
        ActivityCategory.CALL -> (config.mainCapsuleWidthDp + config.centerPunchHoleGapDp * 0.34f).dp
        ActivityCategory.MUSIC -> if (config.musicCapsuleMode == MusicCapsuleMode.TRACK_TITLE) {
            (config.mainCapsuleWidthDp + 18f).dp
        } else {
            config.mainCapsuleWidthDp.dp
        }
        else -> config.mainCapsuleWidthDp.dp
    }

    val width by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness),
        label = "center_w"
    )
    val height by animateDpAsState(
        targetValue = config.mainCapsuleHeightDp.dp,
        animationSpec = spring(dampingRatio = motion.dampingRatio, stiffness = motion.stiffness),
        label = "center_h"
    )
    val shape = RoundedCornerShape(config.capsuleCornerRadiusDp.dp)
    val effectiveBorderWidth = if (config.capsuleStyle == IslandStyle.IOS_LIQUID_GLASS) {
        config.borderThicknessDp.coerceAtLeast(1.1f)
    } else {
        config.borderThicknessDp
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .alpha(config.capsuleOpacity)
            .shadow(
                elevation = (12f * config.shadowIntensity).dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(shape)
            .background(surfaceBrush)
            .liquidGlassHighlight(config.capsuleStyle)
            .then(
                if (effectiveBorderWidth > 0.05f) {
                    Modifier.border(effectiveBorderWidth.dp, borderBrush, shape)
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = config.internalPaddingDp.dp)
            .testTag("center_capsule_${activity.id}"),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = activity,
            contentKey = { it.id },
            contentAlignment = Alignment.Center,
            transitionSpec = {
                (fadeIn(tween((motion.durationMs * 0.65f).toInt())) +
                    scaleIn(
                        initialScale = 0.68f,
                        animationSpec = spring(
                            dampingRatio = motion.dampingRatio,
                            stiffness = motion.stiffness
                        )
                    )).togetherWith(
                    fadeOut(tween((motion.durationMs * 0.45f).toInt())) +
                        scaleOut(
                            targetScale = 0.72f,
                            animationSpec = tween((motion.durationMs * 0.45f).toInt())
                        )
                )
            },
            label = "center_swap_morph"
        ) { currentActivity ->
        val accent = if (config.monochromeMode) Color.White else Color(currentActivity.accentColorArgb)
        when (currentActivity.category) {
            ActivityCategory.CALL -> {
                // PRD 4.1 & 7.1: Call icon on left, equalizer on right, EMPTY center for punch-hole/camera!
                val callColor = if (config.monochromeMode) Color.White else Color(config.callActiveAccentArgb)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Active Call",
                        tint = callColor,
                        modifier = Modifier.size(config.iconSizeDp.dp)
                    )
                    Spacer(modifier = Modifier.width(config.centerPunchHoleGapDp.dp))
                    if (config.showCallEqualizer) {
                        EqualizerVisualizer(
                            isActive = true,
                            style = config.equalizerStyle,
                            speedMultiplier = config.equalizerSpeed,
                            tint = callColor,
                            modifier = Modifier
                                .width(20.dp)
                                .height(12.dp),
                            barCount = 4
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(callColor)
                        )
                    }
                }
            }
            ActivityCategory.MUSIC -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    when (config.musicCapsuleMode) {
                        MusicCapsuleMode.ALBUM_ARTWORK -> {
                            AlbumArtworkTile(
                                activity = currentActivity,
                                size = config.iconSizeDp.dp + 2.dp,
                                cornerRadius = 6.dp,
                                monochromeMode = config.monochromeMode
                            )
                        }
                        MusicCapsuleMode.MINIMAL_INDICATOR -> {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        }
                        else -> {
                            ActivityAppBadge(
                                activity = currentActivity,
                                iconSize = config.iconSizeDp.dp,
                                monochromeMode = config.monochromeMode
                            )
                        }
                    }

                    if (config.musicCapsuleMode == MusicCapsuleMode.TRACK_TITLE) {
                        Text(
                            text = currentActivity.title,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    EqualizerVisualizer(
                        isActive = currentActivity.isPlaying,
                        style = if (config.musicCapsuleMode == MusicCapsuleMode.WAVEFORM) {
                            com.example.model.EqualizerStyle.WAVEFORM
                        } else {
                            config.equalizerStyle
                        },
                        speedMultiplier = config.equalizerSpeed,
                        tint = accent,
                        modifier = Modifier
                            .width(22.dp)
                            .height(12.dp),
                        barCount = 4
                    )
                }
            }
            ActivityCategory.TIMER, ActivityCategory.STOPWATCH -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ActivityAppBadge(
                        activity = currentActivity,
                        iconSize = config.iconSizeDp.dp,
                        monochromeMode = config.monochromeMode
                    )
                    Text(
                        text = currentActivity.title,
                        color = accent,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            ActivityCategory.BATTERY, ActivityCategory.DOWNLOAD -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ActivityAppBadge(
                        activity = currentActivity,
                        iconSize = config.iconSizeDp.dp,
                        monochromeMode = config.monochromeMode
                    )
                    Text(
                        text = currentActivity.title,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 5.dp)
                    )
                    currentActivity.progress?.let { pct ->
                        CircularProgressRing(
                            progress = pct,
                            color = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ActivityAppBadge(
                        activity = currentActivity,
                        iconSize = config.iconSizeDp.dp,
                        monochromeMode = config.monochromeMode
                    )
                    Text(
                        text = currentActivity.title,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                    )
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandedPanelCard(
    activity: LiveActivity,
    config: DynamicConfig,
    surfaceBrush: Brush,
    borderBrush: Brush,
    onCollapse: () -> Unit,
    onSendReply: (String, String) -> Unit,
    onMarkRead: (String) -> Unit,
    onMuteShortcut: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onPlayPause: (String) -> Unit,
    onSkipNext: (String) -> Unit,
    onSkipPrevious: (String) -> Unit,
    onCallMute: (String) -> Unit,
    onCallSpeaker: (String) -> Unit,
    onEndCall: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(config.panelCornerRadiusDp.dp)
    var dragOffsetX by remember(activity.id) { mutableStateOf(0f) }
    var dragOffsetY by remember(activity.id) { mutableStateOf(0f) }
    val isGlassPanel = config.panelStyle == IslandStyle.IOS_LIQUID_GLASS
    val effectiveBorderWidth = if (isGlassPanel) {
        (0.75f + 1.25f * config.panelGlassRefraction).coerceAtLeast(0.4f)
    } else {
        config.borderThicknessDp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(config.panelWidthFraction.coerceIn(0.68f, 0.98f))
            .widthIn(max = 460.dp)
            .defaultMinSize(
                minHeight = if (config.panelMinHeightDp > 1f) config.panelMinHeightDp.dp else Dp.Unspecified
            )
            .offset {
                IntOffset(
                    x = config.panelHorizontalOffsetDp.dp.roundToPx() + dragOffsetX.roundToInt(),
                    y = config.panelTopOffsetDp.dp.roundToPx() + dragOffsetY.roundToInt().coerceAtMost(24)
                )
            }
            .shadow(
                elevation = (20f * config.shadowIntensity).dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(shape)
            .then(
                if (effectiveBorderWidth > 0.05f) {
                    Modifier.border(effectiveBorderWidth.dp, borderBrush, shape)
                } else Modifier
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = {
                    if (config.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onOpenApp(activity.id)
                }
            )
            .pointerInput(activity.id) {
                detectDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetY < -28f && abs(dragOffsetY) >= abs(dragOffsetX) -> {
                                onCollapse()
                            }
                            abs(dragOffsetX) > 96f && abs(dragOffsetX) > abs(dragOffsetY) -> {
                                if (config.hapticFeedback) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onDismiss(activity.id)
                            }
                        }
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                    },
                    onDragCancel = {
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                    }
                ) { _, dragAmount ->
                    dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(-180f, 180f)
                    dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-120f, 30f)
                }
            }
            .testTag("expanded_panel_${activity.id}")
    ) {
        // Dedicated frosted-glass backdrop layer (blur only affects backdrop, never child text/icons)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (isGlassPanel && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.panelBlurIntensity > 0.02f) {
                        Modifier.blur((18f * config.panelBlurIntensity).dp)
                    } else {
                        Modifier
                    }
                )
                .background(surfaceBrush)
                .then(
                    if (isGlassPanel && config.panelBlurIntensity > 0.02f) {
                        Modifier.background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f * config.panelBlurIntensity),
                                    Color.Transparent
                                ),
                                center = Offset(140f, 60f),
                                radius = 440f
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        )

        if (isGlassPanel) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidGlassHighlight(
                        style = config.panelStyle,
                        reflection = config.panelGlassReflection,
                        blur = config.panelBlurIntensity
                    )
            )
        }

        Box(modifier = Modifier.padding(config.panelPaddingDp.coerceIn(10f, 28f).dp)) {
            when (activity.category) {
                ActivityCategory.CALL -> ExpandedCallContent(
                    activity = activity,
                    config = config,
                    onCallMute = { onCallMute(activity.id) },
                    onCallSpeaker = { onCallSpeaker(activity.id) },
                    onEndCall = { onEndCall(activity.id) }
                )
                ActivityCategory.MUSIC -> ExpandedMusicContent(
                    activity = activity,
                    config = config,
                    onPlayPause = { onPlayPause(activity.id) },
                    onSkipNext = { onSkipNext(activity.id) },
                    onSkipPrevious = { onSkipPrevious(activity.id) }
                )
                ActivityCategory.MESSAGE -> ExpandedNotificationContent(
                    activity = activity,
                    config = config,
                    onSendReply = { text -> onSendReply(activity.id, text) },
                    onMarkRead = { onMarkRead(activity.id) },
                    onMuteShortcut = { onMuteShortcut(activity.packageName) }
                )
                else -> ExpandedGenericActivityContent(
                    activity = activity,
                    config = config,
                    onPlayPause = { onPlayPause(activity.id) }
                )
            }
        }
    }
}

@Composable
private fun ExpandedCallContent(
    activity: LiveActivity,
    config: DynamicConfig,
    onCallMute: () -> Unit,
    onCallSpeaker: () -> Unit,
    onEndCall: () -> Unit
) {
    val activeAccent = if (config.monochromeMode) Color.White else Color(config.callActiveAccentArgb)
    val btnSize = config.callButtonSizeDp.dp.coerceIn(44.dp, 60.dp)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(42.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(activeAccent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Active Call",
                        tint = activeAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                ActivityAppBadge(
                    activity = activity,
                    iconSize = 18.dp,
                    monochromeMode = config.monochromeMode,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .border(1.5.dp, Color(config.islandSurfaceArgb), CircleShape)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = activity.subtitle.ifEmpty { activity.appLabel },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans
                    )
                    if (activity.secondaryText.isNotEmpty()) {
                        Text(
                            text = activity.secondaryText,
                            color = activeAccent,
                            fontSize = 12.sp,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // PRD 7.2: 3 icon-only circular buttons (Mute, Speaker, Red End Call) enabled only when supported
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mute Mic
            val muteSupported = activity.hasCallMuteAction || activity.isSimulated
            Surface(
                onClick = { if (muteSupported) onCallMute() },
                enabled = muteSupported,
                shape = CircleShape,
                color = if (activity.isCallMuted) Color.White else Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(btnSize)
                    .testTag("call_mute_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (activity.isCallMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Mute microphone",
                        tint = if (activity.isCallMuted) Color.Black else Color.White.copy(alpha = if (muteSupported) 1f else 0.35f)
                    )
                }
            }

            // Speaker
            val speakerSupported = activity.hasCallSpeakerAction || activity.isSimulated
            Surface(
                onClick = { if (speakerSupported) onCallSpeaker() },
                enabled = speakerSupported,
                shape = CircleShape,
                color = if (activity.isSpeakerOn) Color.White else Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(btnSize)
                    .testTag("call_speaker_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Speaker",
                        tint = if (activity.isSpeakerOn) Color.Black else Color.White.copy(alpha = if (speakerSupported) 1f else 0.35f)
                    )
                }
            }

            // End Call (Red)
            val endSupported = activity.hasCallEndAction || activity.isSimulated
            Surface(
                onClick = { if (endSupported) onEndCall() },
                enabled = endSupported,
                shape = CircleShape,
                color = if (endSupported) CrimsonEnd else CrimsonEnd.copy(alpha = 0.35f),
                modifier = Modifier
                    .size(btnSize)
                    .testTag("call_end_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "End call",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedMusicContent(
    activity: LiveActivity,
    config: DynamicConfig,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit
) {
    val accent = if (config.monochromeMode) Color.White else Color(activity.accentColorArgb)
    var shuffleState by remember(activity.id) { mutableStateOf(activity.isShuffleOn) }
    var repeatState by remember(activity.id) { mutableStateOf(activity.isRepeatOn) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (config.showAlbumArtwork) {
                Box(modifier = Modifier.size(56.dp)) {
                    AlbumArtworkTile(
                        activity = activity,
                        size = 54.dp,
                        cornerRadius = 14.dp,
                        monochromeMode = config.monochromeMode
                    )
                    ActivityAppBadge(
                        activity = activity,
                        iconSize = 18.dp,
                        monochromeMode = config.monochromeMode,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .border(1.5.dp, Color(config.islandSurfaceArgb), CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            } else {
                ActivityAppBadge(
                    activity = activity,
                    iconSize = 28.dp,
                    monochromeMode = config.monochromeMode
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityAppBadge(
                        activity = activity,
                        iconSize = 14.dp,
                        monochromeMode = config.monochromeMode
                    )
                    Text(
                        text = listOf(activity.subtitle, activity.secondaryText)
                            .filter { it.isNotBlank() }
                            .joinToString(" • ")
                            .ifEmpty { activity.appLabel },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.5.sp,
                        fontFamily = PlusJakartaSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            EqualizerVisualizer(
                isActive = activity.isPlaying,
                style = config.equalizerStyle,
                speedMultiplier = config.equalizerSpeed,
                tint = accent,
                modifier = Modifier
                    .width(28.dp)
                    .height(16.dp),
                barCount = 5
            )
        }

        if (config.showPlaybackProgress && activity.durationMs > 0L) {
            val fraction = (activity.positionMs.toFloat() / activity.durationMs.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { fraction },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = LiveActivityEngine.formatSeconds(activity.positionMs / 1000L),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMono
                    )
                    Text(
                        text = "-${LiveActivityEngine.formatSeconds(((activity.durationMs - activity.positionMs) / 1000L).coerceAtLeast(0L))}",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMono
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (config.showShuffleRepeat) {
                IconButton(
                    onClick = { shuffleState = !shuffleState },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleState) accent else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onSkipPrevious,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("music_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Surface(
                onClick = onPlayPause,
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("music_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (activity.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (activity.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            IconButton(
                onClick = onSkipNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("music_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            if (config.showShuffleRepeat) {
                IconButton(
                    onClick = { repeatState = !repeatState },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatState) accent else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedNotificationContent(
    activity: LiveActivity,
    config: DynamicConfig,
    onSendReply: (String) -> Unit,
    onMarkRead: () -> Unit,
    onMuteShortcut: () -> Unit
) {
    var showReplyBox by remember(activity.id) { mutableStateOf(false) }
    var replyDraft by remember(activity.id) { mutableStateOf("") }

    val timeLabel = remember(activity.timestampMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(activity.timestampMillis))
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (config.showSenderAvatarInPanel && activity.senderAvatarBitmap != null) {
                Box {
                    Image(
                        bitmap = activity.senderAvatarBitmap,
                        contentDescription = activity.senderName ?: activity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                    )
                    ActivityAppBadge(
                        activity = activity,
                        iconSize = 18.dp,
                        monochromeMode = config.monochromeMode,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            } else {
                ActivityAppBadge(
                    activity = activity,
                    iconSize = 40.dp,
                    monochromeMode = config.monochromeMode
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = activity.title,
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "• $timeLabel",
                        color = Color.White.copy(alpha = 0.50f),
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono
                    )
                }
                val convInfo = listOf(activity.appLabel, activity.secondaryText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (convInfo.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ActivityAppBadge(
                            activity = activity,
                            iconSize = 14.dp,
                            monochromeMode = config.monochromeMode
                        )
                        Text(
                            text = convInfo,
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (config.showMessagePreview && activity.subtitle.isNotBlank()) {
            Text(
                text = activity.subtitle,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = config.messageTextSizeSp.sp,
                lineHeight = (config.messageTextSizeSp + 5f).sp,
                fontFamily = PlusJakartaSans,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (showReplyBox && config.inlineReplyEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = replyDraft,
                    onValueChange = { replyDraft = it },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontFamily = PlusJakartaSans
                    ),
                    cursorBrush = SolidColor(Color.White),
                    decorationBox = { inner ->
                        if (replyDraft.isEmpty()) {
                            Text(
                                text = "Write a reply...",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 13.5.sp
                            )
                        }
                        inner()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp)
                        .testTag("inline_reply_input")
                )
                IconButton(
                    onClick = {
                        if (replyDraft.isNotBlank()) {
                            onSendReply(replyDraft)
                            replyDraft = ""
                            showReplyBox = false
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("inline_reply_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send reply",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (config.inlineReplyEnabled && (activity.hasReplyAction || activity.isSimulated)) {
                PanelActionPill(
                    icon = Icons.AutoMirrored.Rounded.Reply,
                    label = "Reply",
                    onClick = { showReplyBox = !showReplyBox },
                    modifier = Modifier.weight(1f)
                )
            }
            if (activity.hasMarkReadAction || activity.isSimulated) {
                PanelActionPill(
                    icon = Icons.Rounded.DoneAll,
                    label = "Read",
                    onClick = onMarkRead,
                    modifier = Modifier.weight(1f)
                )
            }
            PanelActionPill(
                icon = Icons.Rounded.NotificationsOff,
                label = "Mute",
                onClick = onMuteShortcut,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExpandedGenericActivityContent(
    activity: LiveActivity,
    config: DynamicConfig,
    onPlayPause: () -> Unit
) {
    val accent = if (config.monochromeMode) Color.White else Color(activity.accentColorArgb)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActivityAppBadge(
                activity = activity,
                iconSize = 42.dp,
                monochromeMode = config.monochromeMode
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = if (activity.category == ActivityCategory.TIMER) 22.sp else 16.sp,
                    fontFamily = if (activity.category == ActivityCategory.TIMER) JetBrainsMono else PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityAppBadge(
                        activity = activity,
                        iconSize = 14.dp,
                        monochromeMode = config.monochromeMode
                    )
                    Text(
                        text = activity.subtitle.ifBlank { activity.appLabel },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.5.sp,
                        fontFamily = PlusJakartaSans,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (activity.progress != null) {
                CircularProgressRing(
                    progress = activity.progress,
                    color = accent,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        if (activity.progress != null) {
            LinearProgressIndicator(
                progress = { activity.progress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        if (activity.category == ActivityCategory.TIMER && (activity.supportsPlayPause || activity.isSimulated)) {
            PanelActionPill(
                icon = if (activity.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                label = if (activity.isPlaying) "Pause" else "Resume",
                onClick = onPlayPause,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PanelActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildStyleBrushes(
    style: IslandStyle,
    baseSurface: Color,
    gradientEnabled: Boolean,
    monochromeMode: Boolean,
    glassOpacity: Float,
    glassReflection: Float,
    glassRefraction: Float
): Pair<Brush, Brush> {
    val surfaceBrush = when (style) {
        IslandStyle.IOS_LIQUID_GLASS -> {
            val alphaMain = glassOpacity.coerceIn(0.18f, 0.94f)
            val alphaMid = (alphaMain - 0.12f).coerceIn(0.14f, 0.90f)
            val alphaEdge = (alphaMain + 0.06f).coerceIn(0.22f, 0.96f)
            Brush.linearGradient(
                colors = listOf(
                    Color(
                        red = (baseSurface.red + 0.14f).coerceAtMost(1f),
                        green = (baseSurface.green + 0.16f).coerceAtMost(1f),
                        blue = (baseSurface.blue + 0.22f).coerceAtMost(1f),
                        alpha = alphaEdge
                    ),
                    baseSurface.copy(alpha = alphaMid),
                    Color(
                        red = (baseSurface.red + 0.08f).coerceAtMost(1f),
                        green = (baseSurface.green + 0.10f).coerceAtMost(1f),
                        blue = (baseSurface.blue + 0.15f).coerceAtMost(1f),
                        alpha = alphaMain
                    )
                ),
                start = Offset.Zero,
                end = Offset(520f, 360f)
            )
        }
        IslandStyle.ONE_UI_MATTE -> {
            val matteBase = Color(
                red = (baseSurface.red + 0.08f).coerceAtMost(1f),
                green = (baseSurface.green + 0.08f).coerceAtMost(1f),
                blue = (baseSurface.blue + 0.10f).coerceAtMost(1f),
                alpha = 0.96f
            )
            if (gradientEnabled) {
                Brush.verticalGradient(
                    colors = listOf(
                        matteBase,
                        Color(
                            red = (matteBase.red + 0.04f).coerceAtMost(1f),
                            green = (matteBase.green + 0.04f).coerceAtMost(1f),
                            blue = (matteBase.blue + 0.05f).coerceAtMost(1f),
                            alpha = 0.96f
                        )
                    )
                )
            } else {
                SolidColor(matteBase)
            }
        }
        IslandStyle.OBSIDIAN -> {
            if (gradientEnabled) {
                Brush.verticalGradient(
                    colors = listOf(
                        baseSurface,
                        Color(
                            red = (baseSurface.red + 0.05f).coerceAtMost(1f),
                            green = (baseSurface.green + 0.05f).coerceAtMost(1f),
                            blue = (baseSurface.blue + 0.07f).coerceAtMost(1f),
                            alpha = 1f
                        )
                    )
                )
            } else {
                SolidColor(baseSurface)
            }
        }
    }

    val borderBrush = when (style) {
        IslandStyle.IOS_LIQUID_GLASS -> {
            val rimStrength = (0.35f + 0.65f * glassRefraction).coerceIn(0.1f, 1f)
            val reflBoost = (0.12f * glassReflection)
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.76f * rimStrength + reflBoost).coerceAtMost(0.95f)),
                    Color.White.copy(alpha = (0.16f * rimStrength).coerceAtLeast(0.06f)),
                    Color.White.copy(alpha = (0.50f * rimStrength).coerceAtMost(0.85f))
                ),
                start = Offset.Zero,
                end = Offset(340f, 240f)
            )
        }
        IslandStyle.ONE_UI_MATTE -> SolidColor(
            Color.White.copy(alpha = if (monochromeMode) 0.26f else 0.18f)
        )
        IslandStyle.OBSIDIAN -> SolidColor(
            Color.White.copy(alpha = if (monochromeMode) 0.24f else 0.14f)
        )
    }
    return surfaceBrush to borderBrush
}

private fun Modifier.liquidGlassHighlight(
    style: IslandStyle,
    reflection: Float = 0.72f,
    blur: Float = 0.72f
): Modifier =
    if (style == IslandStyle.IOS_LIQUID_GLASS) {
        val refl = reflection.coerceIn(0f, 1f)
        val frost = blur.coerceIn(0f, 1f)
        this
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f * refl + 0.05f * frost),
                        Color.White.copy(alpha = 0.07f * refl + 0.06f * frost),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f * refl)
                    ),
                    start = Offset.Zero,
                    end = Offset(440f, 300f)
                )
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.18f * refl),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.12f * frost)
                    )
                )
            )
    } else {
        this
    }
