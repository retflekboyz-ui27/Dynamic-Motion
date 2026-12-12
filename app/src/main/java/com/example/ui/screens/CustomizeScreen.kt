package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PreviewScenario
import com.example.model.AnimationPreset
import com.example.model.CapsuleLayoutMode
import com.example.model.DynamicConfig
import com.example.model.EqualizerStyle
import com.example.model.IdleBehavior
import com.example.model.IslandSlotState
import com.example.model.IslandStyle
import com.example.model.MusicCapsuleMode
import com.example.model.PriorityPreset
import com.example.model.ThemeMode
import com.example.ui.components.CardDivider
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.SectionCard
import com.example.ui.components.SettingsNavigationRow
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.SliderSettingRow
import com.example.ui.island.DynamicIslandHost
import com.example.ui.theme.JetBrainsMono
import kotlin.math.roundToInt

enum class CustomizeCategory(val label: String) {
    APPEARANCE("Appearance"),
    CAPSULE("Capsule"),
    ANIMATION("Animation"),
    NOTIFICATION("Notification"),
    MUSIC("Music"),
    CALL("Call"),
    POSITION("Position"),
    IDLE("Idle Mode")
}

@Composable
fun CustomizeScreen(
    config: DynamicConfig,
    slotState: IslandSlotState,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit,
    onLoadScenario: (PreviewScenario, Boolean) -> Unit,
    onOpenAppFilter: () -> Unit,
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
    onEndCall: (String) -> Unit,
    contentPadding: PaddingValues
) {
    var selectedCategory by remember { mutableStateOf(CustomizeCategory.APPEARANCE) }
    var previewLightBackdrop by remember { mutableStateOf(false) }
    var selectedScenario by remember { mutableStateOf(PreviewScenario.TRIO) }
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pinned Interactive Live Preview Stage (PRD Section 12)
        LivePreviewStage(
            config = config,
            slotState = slotState,
            lightBackdrop = previewLightBackdrop,
            selectedScenario = selectedScenario,
            onToggleBackdrop = { previewLightBackdrop = !previewLightBackdrop },
            onSelectScenario = { scenario ->
                selectedScenario = scenario
                onLoadScenario(scenario, false)
            },
            onReplayMorph = {
                val targetId = slotState.center?.id ?: slotState.left?.id ?: slotState.right?.id
                if (targetId != null) {
                    onCapsuleTap(targetId)
                } else {
                    onLoadScenario(PreviewScenario.MUSIC, true)
                }
            },
            onDragDelta = { dxPx, dyPx ->
                val dxDp = with(density) { dxPx.toDp().value }
                val dyDp = with(density) { dyPx.toDp().value }
                val isPanelOpen = slotState.expandedActivityId != null
                onUpdateConfig { current ->
                    if (isPanelOpen) {
                        current.copy(
                            panelHorizontalOffsetDp = (current.panelHorizontalOffsetDp + dxDp).coerceIn(-60f, 60f),
                            panelTopOffsetDp = (current.panelTopOffsetDp + dyDp).coerceIn(-12f, 64f)
                        )
                    } else {
                        current.copy(
                            horizontalOffsetDp = (current.horizontalOffsetDp + dxDp).coerceIn(-60f, 60f),
                            verticalOffsetDp = (current.verticalOffsetDp + dyDp).coerceIn(0f, 36f)
                        )
                    }
                }
            },
            onCapsuleTap = onCapsuleTap,
            onCollapse = onCollapse,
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

        // Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CustomizeCategory.entries.forEach { cat ->
                val isSelected = cat == selectedCategory
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("customize_tab_${cat.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.label,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.background
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Editor Panels
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                when (selectedCategory) {
                    CustomizeCategory.APPEARANCE -> AppearanceEditorSection(config, onUpdateConfig)
                    CustomizeCategory.CAPSULE -> CapsuleEditorSection(config, onUpdateConfig)
                    CustomizeCategory.ANIMATION -> AnimationEditorSection(config, onUpdateConfig)
                    CustomizeCategory.NOTIFICATION -> NotificationEditorSection(config, onUpdateConfig, onOpenAppFilter)
                    CustomizeCategory.MUSIC -> MusicEditorSection(config, onUpdateConfig)
                    CustomizeCategory.CALL -> CallEditorSection(config, onUpdateConfig)
                    CustomizeCategory.POSITION -> PositionEditorSection(config, onUpdateConfig)
                    CustomizeCategory.IDLE -> IdleEditorSection(config, onUpdateConfig)
                }
            }
        }
    }
}

@Composable
private fun LivePreviewStage(
    config: DynamicConfig,
    slotState: IslandSlotState,
    lightBackdrop: Boolean,
    selectedScenario: PreviewScenario,
    onToggleBackdrop: () -> Unit,
    onSelectScenario: (PreviewScenario) -> Unit,
    onReplayMorph: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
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
    val stageInk = if (lightBackdrop) Color(0xFF141418) else Color(0xFFF5F5F7)

    Surface(
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 620.dp)
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = if (lightBackdrop) {
                        listOf(Color(0xFFFFFFFF), Color(0xFFDDE0EC))
                    } else {
                        listOf(Color(0xFF202230), Color(0xFF0B0C10))
                    }
                )
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDelta(dragAmount.x, dragAmount.y)
                }
            }
            .testTag("customize_live_preview")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Status Bar + Dynamic Island inline alignment preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = slotState.expandedActivityId != null, onClick = onCollapse),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "09:41",
                        color = stageInk,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SignalCellularAlt,
                            contentDescription = null,
                            tint = stageInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = stageInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = stageInk,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (config.alignWithStatusBar) {
                                config.verticalOffsetDp.dp.coerceIn(0.dp, 20.dp)
                            } else {
                                (26f + config.verticalOffsetDp).dp.coerceIn(20.dp, 56.dp)
                            }
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    DynamicIslandHost(
                        config = config,
                        slotState = slotState,
                        isOverlayContext = false,
                        expandedTopClearance = if (config.alignWithStatusBar) 34.dp else 0.dp,
                        onCapsuleTap = onCapsuleTap,
                        onCollapse = onCollapse,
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
            }

            if (slotState.activeCount == 0 && config.idleModeEnabled) {
                Text(
                    text = "Idle Mode ON • Capsule hidden when no activity (app-only preview)",
                    color = stageInk.copy(alpha = 0.62f),
                    fontSize = 10.5.sp,
                    fontFamily = JetBrainsMono
                )
            }

            // Scenario & Preview Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewScenario.entries.forEach { scenario ->
                        val active = scenario == selectedScenario
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else stageInk.copy(alpha = 0.08f)
                                )
                                .clickable { onSelectScenario(scenario) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = scenario.label,
                                color = if (active) Color.White else stageInk.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(stageInk.copy(alpha = 0.09f))
                            .clickable(onClick = onReplayMorph)
                            .testTag("preview_replay_morph"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Test Morph Animation",
                            tint = stageInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(stageInk.copy(alpha = 0.09f))
                            .clickable(onClick = onToggleBackdrop)
                            .testTag("preview_toggle_backdrop"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (lightBackdrop) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = "Toggle preview backdrop",
                            tint = stageInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = "Capsule & Panel Surface") {
            ChipSelectorRow(
                title = "Capsule Style",
                options = IslandStyle.entries.map { it to it.label },
                selected = config.capsuleStyle,
                onSelect = { style -> onUpdateConfig { it.copy(capsuleStyle = style) } }
            )
            CardDivider()
            ChipSelectorRow(
                title = "Expanded Panel Style",
                options = IslandStyle.entries.map { it to it.label },
                selected = config.panelStyle,
                onSelect = { style -> onUpdateConfig { it.copy(panelStyle = style) } }
            )
            CardDivider()
            ChipSelectorRow(
                title = "App Theme",
                options = ThemeMode.entries.map { it to it.label },
                selected = config.themeMode,
                onSelect = { mode -> onUpdateConfig { it.copy(themeMode = mode) } }
            )
            CardDivider()
            SettingsToggleRow(
                title = "Monochrome Mode",
                subtitle = "Pure obsidian & white futuristic contrast",
                checked = config.monochromeMode,
                onCheckedChange = { v -> onUpdateConfig { it.copy(monochromeMode = v) } }
            )
            CardDivider()
            ColorSwatchRow(
                title = "Accent Color",
                colors = listOf(0xFF635BFF, 0xFF30D158, 0xFF32ADE6, 0xFFFF9F0A, 0xFFFF375F, 0xFFFFFFFF),
                selectedArgb = config.accentColorArgb,
                onSelect = { argb -> onUpdateConfig { it.copy(accentColorArgb = argb) } }
            )
            CardDivider()
            ColorSwatchRow(
                title = "Surface Tint",
                colors = listOf(0xFF070709, 0xFF101014, 0xFF16161C, 0xFF0E1420, 0xFF181014),
                selectedArgb = config.islandSurfaceArgb,
                onSelect = { argb -> onUpdateConfig { it.copy(islandSurfaceArgb = argb) } }
            )
            CardDivider()
            SettingsToggleRow(
                title = "Subtle Surface Gradient",
                checked = config.islandGradientEnabled,
                onCheckedChange = { v -> onUpdateConfig { it.copy(islandGradientEnabled = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Capsule Opacity",
                valueText = "${(config.capsuleOpacity * 100).roundToInt()}%",
                value = config.capsuleOpacity,
                valueRange = 0.5f..1.0f,
                onValueChange = { v -> onUpdateConfig { it.copy(capsuleOpacity = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Border Thickness",
                valueText = String.format("%.1f dp", config.borderThicknessDp),
                value = config.borderThicknessDp,
                valueRange = 0f..2.5f,
                onValueChange = { v -> onUpdateConfig { it.copy(borderThicknessDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Shadow Intensity",
                valueText = "${(config.shadowIntensity * 100).roundToInt()}%",
                value = config.shadowIntensity,
                valueRange = 0f..1.0f,
                onValueChange = { v -> onUpdateConfig { it.copy(shadowIntensity = v) } }
            )
        }

        if (config.panelStyle == IslandStyle.IOS_LIQUID_GLASS) {
            SectionCard(title = "Panel Liquid Glass Controls") {
                SliderSettingRow(
                    title = "Glass Density (Kaca)",
                    valueText = "${(config.panelGlassOpacity * 100).roundToInt()}%",
                    value = config.panelGlassOpacity,
                    valueRange = 0.18f..0.94f,
                    onValueChange = { v -> onUpdateConfig { it.copy(panelGlassOpacity = v) } }
                )
                CardDivider()
                SliderSettingRow(
                    title = "Specular Reflection (Refleksi)",
                    valueText = "${(config.panelGlassReflection * 100).roundToInt()}%",
                    value = config.panelGlassReflection,
                    valueRange = 0f..1.0f,
                    onValueChange = { v -> onUpdateConfig { it.copy(panelGlassReflection = v) } }
                )
                CardDivider()
                SliderSettingRow(
                    title = "Frost Blur (Buram)",
                    valueText = "${(config.panelBlurIntensity * 100).roundToInt()}%",
                    value = config.panelBlurIntensity,
                    valueRange = 0f..1.0f,
                    onValueChange = { v -> onUpdateConfig { it.copy(panelBlurIntensity = v) } }
                )
                CardDivider()
                SliderSettingRow(
                    title = "Edge Refraction (Refraksi)",
                    valueText = "${(config.panelGlassRefraction * 100).roundToInt()}%",
                    value = config.panelGlassRefraction,
                    valueRange = 0f..1.0f,
                    onValueChange = { v -> onUpdateConfig { it.copy(panelGlassRefraction = v) } }
                )
            }
        }
    }
}

@Composable
private fun CapsuleEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = "Capsule Size & Layout") {
            ChipSelectorRow(
                title = "Layout Mode",
                options = CapsuleLayoutMode.entries.map { it to it.label },
                selected = config.layoutMode,
                onSelect = { mode -> onUpdateConfig { it.copy(layoutMode = mode) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Center Capsule Width",
                valueText = "${config.mainCapsuleWidthDp.roundToInt()} dp",
                value = config.mainCapsuleWidthDp,
                valueRange = 84f..210f,
                onValueChange = { v -> onUpdateConfig { it.copy(mainCapsuleWidthDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Center Capsule Height",
                valueText = "${config.mainCapsuleHeightDp.roundToInt()} dp",
                value = config.mainCapsuleHeightDp,
                valueRange = 22f..48f,
                onValueChange = { v -> onUpdateConfig { it.copy(mainCapsuleHeightDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Circular Capsule Size",
                valueText = "${config.circularCapsuleSizeDp.roundToInt()} dp",
                value = config.circularCapsuleSizeDp,
                valueRange = 22f..48f,
                onValueChange = { v -> onUpdateConfig { it.copy(circularCapsuleSizeDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Capsule Corner Radius",
                valueText = "${config.capsuleCornerRadiusDp.roundToInt()} dp",
                value = config.capsuleCornerRadiusDp,
                valueRange = 12f..32f,
                onValueChange = { v -> onUpdateConfig { it.copy(capsuleCornerRadiusDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Horizontal Spacing",
                valueText = "${config.horizontalSpacingDp.roundToInt()} dp",
                value = config.horizontalSpacingDp,
                valueRange = 2f..20f,
                onValueChange = { v -> onUpdateConfig { it.copy(horizontalSpacingDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Capsule Icon Size",
                valueText = "${config.iconSizeDp.roundToInt()} dp",
                value = config.iconSizeDp,
                valueRange = 12f..24f,
                onValueChange = { v -> onUpdateConfig { it.copy(iconSizeDp = v) } }
            )
        }

        SectionCard(title = "Expanded Panel Size") {
            SliderSettingRow(
                title = "Panel Width",
                valueText = "${(config.panelWidthFraction * 100).roundToInt()}%",
                value = config.panelWidthFraction,
                valueRange = 0.68f..0.98f,
                onValueChange = { v -> onUpdateConfig { it.copy(panelWidthFraction = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Panel Min Height",
                valueText = if (config.panelMinHeightDp < 2f) "Auto" else "${config.panelMinHeightDp.roundToInt()} dp",
                value = config.panelMinHeightDp,
                valueRange = 0f..260f,
                onValueChange = { v -> onUpdateConfig { it.copy(panelMinHeightDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Panel Inner Padding",
                valueText = "${config.panelPaddingDp.roundToInt()} dp",
                value = config.panelPaddingDp,
                valueRange = 10f..28f,
                onValueChange = { v -> onUpdateConfig { it.copy(panelPaddingDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Panel Corner Radius",
                valueText = "${config.panelCornerRadiusDp.roundToInt()} dp",
                value = config.panelCornerRadiusDp,
                valueRange = 16f..42f,
                onValueChange = { v -> onUpdateConfig { it.copy(panelCornerRadiusDp = v) } }
            )
        }
    }
}

@Composable
private fun AnimationEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    SectionCard(title = "Liquid Animation Engine") {
        ChipSelectorRow(
            title = "Physics Preset",
            options = AnimationPreset.entries.map { it to it.label },
            selected = config.animationPreset,
            onSelect = { preset -> onUpdateConfig { it.copy(animationPreset = preset) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Reduce Motion",
            subtitle = "Use minimal crossfade transitions",
            checked = config.reduceMotion,
            onCheckedChange = { v -> onUpdateConfig { it.copy(reduceMotion = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Animation Speed",
            valueText = String.format("%.2fx", config.animationSpeed),
            value = config.animationSpeed,
            valueRange = 0.5f..1.8f,
            onValueChange = { v -> onUpdateConfig { it.copy(animationSpeed = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Spring Stiffness",
            valueText = "${config.springStiffness.roundToInt()}",
            value = config.springStiffness,
            valueRange = 160f..650f,
            onValueChange = { v ->
                onUpdateConfig { it.copy(animationPreset = AnimationPreset.CUSTOM, springStiffness = v) }
            }
        )
        CardDivider()
        SliderSettingRow(
            title = "Damping Ratio",
            valueText = String.format("%.2f", config.springDamping),
            value = config.springDamping,
            valueRange = 0.42f..1.0f,
            onValueChange = { v ->
                onUpdateConfig { it.copy(animationPreset = AnimationPreset.CUSTOM, springDamping = v) }
            }
        )
        CardDivider()
        SliderSettingRow(
            title = "Liquid Morph Stretch",
            valueText = "${(config.liquidMorphIntensity * 100).roundToInt()}%",
            value = config.liquidMorphIntensity,
            valueRange = 0f..1.0f,
            onValueChange = { v ->
                onUpdateConfig { it.copy(animationPreset = AnimationPreset.CUSTOM, liquidMorphIntensity = v) }
            }
        )
    }
}

@Composable
private fun NotificationEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit,
    onOpenAppFilter: () -> Unit
) {
    SectionCard(title = "Notification Behavior") {
        ChipSelectorRow(
            title = "Priority Order",
            options = PriorityPreset.entries.map { it to it.label },
            selected = config.priorityPreset,
            onSelect = { p -> onUpdateConfig { it.copy(priorityPreset = p) } }
        )
        CardDivider()
        SettingsNavigationRow(
            icon = Icons.Rounded.DarkMode,
            title = "Allowed Applications",
            valueText = "${config.blockedPackages.size} blocked",
            onClick = onOpenAppFilter
        )
        CardDivider()
        SettingsToggleRow(
            title = "Sender Avatar in Panel",
            subtitle = "Circular capsules always keep app icons",
            checked = config.showSenderAvatarInPanel,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showSenderAvatarInPanel = v) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Message Preview",
            checked = config.showMessagePreview,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showMessagePreview = v) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Inline Reply",
            subtitle = "Reply directly from expanded panel when supported",
            checked = config.inlineReplyEnabled,
            onCheckedChange = { v -> onUpdateConfig { it.copy(inlineReplyEnabled = v) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Dismiss Source Notification",
            subtitle = "Also clear system shade notification on dismiss",
            checked = config.dismissSourceNotification,
            onCheckedChange = { v -> onUpdateConfig { it.copy(dismissSourceNotification = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Message Text Size",
            valueText = "${config.messageTextSizeSp.roundToInt()} sp",
            value = config.messageTextSizeSp,
            valueRange = 11f..17f,
            onValueChange = { v -> onUpdateConfig { it.copy(messageTextSizeSp = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Auto-Dismiss Delay",
            valueText = if (config.autoDismissSeconds == 0) "Off" else "${config.autoDismissSeconds}s",
            value = config.autoDismissSeconds.toFloat(),
            valueRange = 0f..20f,
            onValueChange = { v -> onUpdateConfig { it.copy(autoDismissSeconds = v.roundToInt()) } }
        )
    }
}

@Composable
private fun MusicEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    SectionCard(title = "Music Capsule & Panel") {
        ChipSelectorRow(
            title = "Capsule Display Mode",
            options = MusicCapsuleMode.entries.map { it to it.label },
            selected = config.musicCapsuleMode,
            onSelect = { mode -> onUpdateConfig { it.copy(musicCapsuleMode = mode) } }
        )
        CardDivider()
        ChipSelectorRow(
            title = "Equalizer Style",
            options = EqualizerStyle.entries.map { it to it.label },
            selected = config.equalizerStyle,
            onSelect = { style -> onUpdateConfig { it.copy(equalizerStyle = style) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Equalizer Speed",
            valueText = String.format("%.1fx", config.equalizerSpeed),
            value = config.equalizerSpeed,
            valueRange = 0.5f..2.0f,
            onValueChange = { v -> onUpdateConfig { it.copy(equalizerSpeed = v) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Show Album Artwork",
            checked = config.showAlbumArtwork,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showAlbumArtwork = v) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Show Playback Progress",
            checked = config.showPlaybackProgress,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showPlaybackProgress = v) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "Show Shuffle & Repeat",
            checked = config.showShuffleRepeat,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showShuffleRepeat = v) } }
        )
    }
}

@Composable
private fun CallEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    SectionCard(title = "Call Activity") {
        SettingsToggleRow(
            title = "Call Equalizer Indicator",
            subtitle = "Center gap remains open for camera punch-hole",
            checked = config.showCallEqualizer,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showCallEqualizer = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Punch-Hole Center Gap",
            valueText = "${config.centerPunchHoleGapDp.roundToInt()} dp",
            value = config.centerPunchHoleGapDp,
            valueRange = 16f..80f,
            onValueChange = { v -> onUpdateConfig { it.copy(centerPunchHoleGapDp = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Control Button Size",
            valueText = "${config.callButtonSizeDp.roundToInt()} dp",
            value = config.callButtonSizeDp,
            valueRange = 44f..58f,
            onValueChange = { v -> onUpdateConfig { it.copy(callButtonSizeDp = v) } }
        )
        CardDivider()
        ColorSwatchRow(
            title = "Active Call Accent",
            colors = listOf(0xFF30D158, 0xFF32ADE6, 0xFF635BFF, 0xFFFFFFFF),
            selectedArgb = config.callActiveAccentArgb,
            onSelect = { argb -> onUpdateConfig { it.copy(callActiveAccentArgb = argb) } }
        )
    }
}

@Composable
private fun PositionEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = "Capsule Position") {
            SettingsToggleRow(
                title = "Align with Status Bar",
                subtitle = "Sit inline between clock, Wi-Fi, signal, and battery icons",
                checked = config.alignWithStatusBar,
                onCheckedChange = { v -> onUpdateConfig { it.copy(alignWithStatusBar = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Capsule Horizontal Offset",
                valueText = "${config.horizontalOffsetDp.roundToInt()} dp",
                value = config.horizontalOffsetDp,
                valueRange = -60f..60f,
                onValueChange = { v -> onUpdateConfig { it.copy(horizontalOffsetDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Capsule Vertical Offset",
                valueText = "${config.verticalOffsetDp.roundToInt()} dp",
                value = config.verticalOffsetDp,
                valueRange = 0f..36f,
                onValueChange = { v -> onUpdateConfig { it.copy(verticalOffsetDp = v) } }
            )
        }

        SectionCard(title = "Expanded Panel Position") {
            SliderSettingRow(
                title = "Panel Horizontal Offset",
                valueText = "${config.panelHorizontalOffsetDp.roundToInt()} dp",
                value = config.panelHorizontalOffsetDp,
                valueRange = -60f..60f,
                onValueChange = { v -> onUpdateConfig { it.copy(panelHorizontalOffsetDp = v) } }
            )
            CardDivider()
            SliderSettingRow(
                title = "Panel Vertical Offset",
                valueText = "${config.panelTopOffsetDp.roundToInt()} dp",
                value = config.panelTopOffsetDp,
                valueRange = -12f..64f,
                onValueChange = { v -> onUpdateConfig { it.copy(panelTopOffsetDp = v) } }
            )
        }
    }
}

@Composable
private fun IdleEditorSection(
    config: DynamicConfig,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit
) {
    val visibleIdleOptions = remember {
        IdleBehavior.entries.filter { it != IdleBehavior.HIDDEN }.map { it to it.label }
    }
    SectionCard(title = "Idle Mode") {
        SettingsToggleRow(
            title = "Idle Mode (Hide When Empty)",
            subtitle = "When ON, capsule disappears when there are no notifications",
            checked = config.idleModeEnabled,
            onCheckedChange = { enabled ->
                onUpdateConfig { current ->
                    current.copy(
                        idleModeEnabled = enabled,
                        idleBehavior = if (!enabled && current.idleBehavior == IdleBehavior.HIDDEN) {
                            IdleBehavior.CLOCK
                        } else {
                            current.idleBehavior
                        }
                    )
                }
            }
        )
        CardDivider()
        ChipSelectorRow(
            title = "Idle Capsule Style (When Idle Mode OFF)",
            options = visibleIdleOptions,
            selected = if (config.idleBehavior == IdleBehavior.HIDDEN) IdleBehavior.CLOCK else config.idleBehavior,
            onSelect = { b -> onUpdateConfig { it.copy(idleBehavior = b) } }
        )
        CardDivider()
        SettingsToggleRow(
            title = "24-Hour Clock Format",
            checked = config.use24HourClock,
            onCheckedChange = { v -> onUpdateConfig { it.copy(use24HourClock = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Idle Width",
            valueText = "${config.idleWidthDp.roundToInt()} dp",
            value = config.idleWidthDp,
            valueRange = 64f..150f,
            onValueChange = { v -> onUpdateConfig { it.copy(idleWidthDp = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Idle Height",
            valueText = "${config.idleHeightDp.roundToInt()} dp",
            value = config.idleHeightDp,
            valueRange = 18f..36f,
            onValueChange = { v -> onUpdateConfig { it.copy(idleHeightDp = v) } }
        )
        CardDivider()
        SliderSettingRow(
            title = "Idle Opacity",
            valueText = "${(config.idleOpacity * 100).roundToInt()}%",
            value = config.idleOpacity,
            valueRange = 0.35f..1.0f,
            onValueChange = { v -> onUpdateConfig { it.copy(idleOpacity = v) } }
        )
    }
}
