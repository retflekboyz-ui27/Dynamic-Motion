package com.example.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ActivityCategory
import com.example.model.EqualizerStyle
import com.example.model.LiveActivity
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ActivityAppBadge(
    activity: LiveActivity,
    iconSize: Dp,
    monochromeMode: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (monochromeMode) Color.White else Color(activity.accentColorArgb)

    if (activity.appIconBitmap != null && !monochromeMode) {
        Image(
            bitmap = activity.appIconBitmap,
            contentDescription = activity.appLabel,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(iconSize)
                .clip(CircleShape)
        )
        return
    }

    val vector: ImageVector = when {
        activity.packageName.contains("discord") -> Icons.Rounded.Forum
        activity.packageName.contains("telegram") -> Icons.Rounded.Send
        activity.packageName.contains("whatsapp") && activity.category == ActivityCategory.CALL -> Icons.Rounded.Call
        activity.packageName.contains("whatsapp") -> Icons.Rounded.ChatBubble
        activity.category == ActivityCategory.CALL -> Icons.Rounded.Call
        activity.category == ActivityCategory.MUSIC -> Icons.Rounded.MusicNote
        activity.category == ActivityCategory.MESSAGE -> Icons.Rounded.ChatBubble
        activity.category == ActivityCategory.TIMER || activity.category == ActivityCategory.STOPWATCH -> Icons.Rounded.Timer
        activity.category == ActivityCategory.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        activity.category == ActivityCategory.BATTERY -> Icons.Rounded.BatteryChargingFull
        activity.category == ActivityCategory.DOWNLOAD -> Icons.Rounded.Download
        activity.category == ActivityCategory.NAVIGATION -> Icons.Rounded.Navigation
        activity.category == ActivityCategory.SCREEN_RECORDING -> Icons.Rounded.RadioButtonChecked
        activity.category == ActivityCategory.DND -> Icons.Rounded.DarkMode
        else -> Icons.Rounded.Notifications
    }

    Box(
        modifier = modifier
            .size(iconSize)
            .clip(CircleShape)
            .background(accent.copy(alpha = if (monochromeMode) 0.16f else 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vector,
            contentDescription = activity.appLabel,
            tint = accent,
            modifier = Modifier.size(iconSize * 0.65f)
        )
    }
}

@Composable
fun AlbumArtworkTile(
    activity: LiveActivity,
    size: Dp,
    cornerRadius: Dp,
    monochromeMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (activity.albumArtBitmap != null) {
        Image(
            bitmap = activity.albumArtBitmap,
            contentDescription = "${activity.title} artwork",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        )
    } else {
        val primary = if (monochromeMode) Color(0xFFD4D4DC) else Color(activity.accentColorArgb)
        val secondary = if (monochromeMode) Color(0xFF42424A) else Color(0xFF635BFF)
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        colors = listOf(primary.copy(alpha = 0.9f), secondary.copy(alpha = 0.85f))
                    )
                )
                .padding(size * 0.2f),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = activity.title,
                tint = Color.White,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun EqualizerVisualizer(
    isActive: Boolean,
    style: EqualizerStyle,
    speedMultiplier: Float,
    tint: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 5
) {
    val safeSpeed = speedMultiplier.coerceIn(0.4f, 2.2f)
    val duration = (900f / safeSpeed).toInt().coerceAtLeast(350)
    val infiniteTransition = rememberInfiniteTransition(label = "eq_transition")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (style) {
            EqualizerStyle.BARS -> {
                val count = barCount.coerceAtLeast(3)
                val gap = w / (count * 2.1f)
                val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(2f)
                for (i in 0 until count) {
                    val amp = if (isActive) {
                        0.30f + 0.70f * ((sin(phase + i * 1.15f) + 1f) * 0.5f)
                    } else {
                        0.24f
                    }
                    val barH = (h * amp).coerceAtLeast(barW)
                    val x = i * (barW + gap)
                    val y = (h - barH) / 2f
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            EqualizerStyle.WAVEFORM -> {
                val points = 12
                val step = w / (points - 1).coerceAtLeast(1)
                val centerY = h / 2f
                for (i in 0 until points - 1) {
                    val a1 = if (isActive) sin(phase + i * 0.7f) * (h * 0.36f) else 0f
                    val a2 = if (isActive) sin(phase + (i + 1) * 0.7f) * (h * 0.36f) else 0f
                    drawLine(
                        color = tint,
                        start = Offset(i * step, centerY + a1),
                        end = Offset((i + 1) * step, centerY + a2),
                        strokeWidth = (h * 0.14f).coerceIn(2f, 5f),
                        cap = StrokeCap.Round
                    )
                }
            }
            EqualizerStyle.PULSE -> {
                val r = if (isActive) {
                    (minOf(w, h) * 0.28f) + (minOf(w, h) * 0.18f) * ((sin(phase) + 1f) * 0.5f)
                } else {
                    minOf(w, h) * 0.25f
                }
                drawCircle(color = tint.copy(alpha = 0.28f), radius = r * 1.3f)
                drawCircle(color = tint, radius = r * 0.75f)
            }
            EqualizerStyle.DOTS -> {
                val count = 4
                val dotR = (h * 0.14f).coerceAtLeast(2f)
                val spacing = (w - dotR * 2) / (count - 1).coerceAtLeast(1)
                for (i in 0 until count) {
                    val offsetY = if (isActive) {
                        sin(phase + i * 0.9f) * (h * 0.25f)
                    } else 0f
                    drawCircle(
                        color = tint,
                        radius = dotR,
                        center = Offset(dotR + i * spacing, h / 2f + offsetY)
                    )
                }
            }
        }
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color = Color.White.copy(alpha = 0.16f),
    strokeWidth: Dp = 2.5.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * clamped,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}
