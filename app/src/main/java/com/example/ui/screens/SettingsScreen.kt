package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InstalledAppItem
import com.example.data.PermissionStatus
import com.example.model.DefaultOpenState
import com.example.model.DynamicConfig
import com.example.model.IdleBehavior
import com.example.model.IslandStyle
import com.example.model.ThemeMode
import com.example.ui.components.CardDivider
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.SectionCard
import com.example.ui.components.SettingsNavigationRow
import com.example.ui.components.SettingsToggleRow
import com.example.ui.theme.CrimsonEnd

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    config: DynamicConfig,
    permissions: PermissionStatus,
    installedApps: List<InstalledAppItem>,
    showPersistenceSheet: Boolean,
    showAppFilterSheet: Boolean,
    onDismissPersistenceSheet: () -> Unit,
    onOpenPersistenceSheet: () -> Unit,
    onDismissAppFilterSheet: () -> Unit,
    onOpenAppFilterSheet: () -> Unit,
    onUpdateConfig: ((DynamicConfig) -> DynamicConfig) -> Unit,
    onTogglePackageBlocked: (String) -> Unit,
    onSaveNow: () -> Unit,
    onResetConfig: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    contentPadding: PaddingValues
) {
    var showOpenStateDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 620.dp),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Appearance Visual Picker matching the user's reference screenshot
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ThemePreviewCard(
                                label = "System",
                                mode = ThemeMode.SYSTEM,
                                selected = config.themeMode == ThemeMode.SYSTEM,
                                onClick = { onUpdateConfig { it.copy(themeMode = ThemeMode.SYSTEM) } },
                                modifier = Modifier.weight(1f)
                            )
                            ThemePreviewCard(
                                label = "Light",
                                mode = ThemeMode.LIGHT,
                                selected = config.themeMode == ThemeMode.LIGHT,
                                onClick = { onUpdateConfig { it.copy(themeMode = ThemeMode.LIGHT) } },
                                modifier = Modifier.weight(1f)
                            )
                            ThemePreviewCard(
                                label = "Dark",
                                mode = ThemeMode.DARK,
                                selected = config.themeMode == ThemeMode.DARK || config.themeMode == ThemeMode.CUSTOM,
                                onClick = { onUpdateConfig { it.copy(themeMode = ThemeMode.DARK) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CardDivider()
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
                        SettingsToggleRow(
                            title = "Monochrome Accent",
                            subtitle = "Pure black & white One UI × Dynamic Island styling",
                            checked = config.monochromeMode,
                            onCheckedChange = { v -> onUpdateConfig { it.copy(monochromeMode = v) } }
                        )
                    }
                }
            }
        }

        // Capture & Interaction Behavior (inspired by reference screenshot)
        item {
            SectionCard(title = "Behavior") {
                SettingsToggleRow(
                    icon = Icons.Rounded.CloudDone,
                    title = "Auto-save",
                    subtitle = "Save customization changes immediately",
                    checked = config.autoSave,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(autoSave = v) } }
                )
                if (!config.autoSave) {
                    CardDivider()
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Save,
                        title = "Save Configuration Now",
                        onClick = onSaveNow
                    )
                }
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.OpenInFull,
                    title = "Default open state",
                    valueText = config.defaultOpenState.label,
                    onClick = { showOpenStateDialog = true }
                )
                CardDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Haptic feedback",
                    checked = config.hapticFeedback,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(hapticFeedback = v) } }
                )
                CardDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Idle Mode",
                    subtitle = "Hide capsule when there are no notifications",
                    checked = config.idleModeEnabled,
                    onCheckedChange = { v ->
                        onUpdateConfig { current ->
                            current.copy(
                                idleModeEnabled = v,
                                idleBehavior = if (!v && current.idleBehavior == IdleBehavior.HIDDEN) {
                                    IdleBehavior.CLOCK
                                } else {
                                    current.idleBehavior
                                }
                            )
                        }
                    }
                )
            }
        }

        // App Settings, Persistence & Privacy
        item {
            SectionCard(title = "App settings") {
                SettingsNavigationRow(
                    icon = Icons.Rounded.Apps,
                    title = "App Notification Filter",
                    valueText = "${config.blockedPackages.size} muted",
                    onClick = onOpenAppFilterSheet,
                    testTag = "settings_app_filter"
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.Security,
                    title = "Overlay Permission",
                    valueText = if (permissions.overlayGranted) "Granted" else "Required",
                    onClick = onOpenOverlaySettings
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.Lock,
                    title = "Notification Access",
                    valueText = if (permissions.notificationAccessGranted) "Connected" else "Required",
                    onClick = onOpenListenerSettings
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Android Accessibility",
                    valueText = if (permissions.accessibilityEnabled) "Enabled" else "Setup",
                    subtitle = "Allows capsule alignment directly in the status bar layer",
                    onClick = onOpenAccessibilitySettings,
                    testTag = "settings_accessibility_row"
                )
                CardDivider()
                SettingsToggleRow(
                    title = "Use Accessibility Overlay",
                    subtitle = "Render over status bar & lockscreen when Accessibility is active",
                    checked = config.useAccessibilityOverlay,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(useAccessibilityOverlay = v) } }
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "Infinix XOS Persistence Guide",
                    valueText = if (permissions.batteryOptimizationIgnored) "Optimized" else "Setup",
                    onClick = onOpenPersistenceSheet,
                    testTag = "settings_xos_guide"
                )
                CardDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = "Start on Boot",
                    subtitle = "Restore floating island automatically after restart",
                    checked = config.startOnBoot,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(startOnBoot = v) } }
                )
                CardDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Debug Mode",
                    subtitle = "Show extra diagnostic metadata in queue",
                    checked = config.debugMode,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(debugMode = v) } }
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.Security,
                    title = "Privacy & Local Processing",
                    onClick = { showPrivacyDialog = true }
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.Info,
                    title = "About Dynamic Motion",
                    valueText = "v1.0",
                    onClick = { showAboutDialog = true }
                )
                CardDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Reset Configuration",
                    titleColor = CrimsonEnd,
                    onClick = { showResetDialog = true },
                    testTag = "settings_reset_btn"
                )
            }
        }
    }

    if (showOpenStateDialog) {
        AlertDialog(
            onDismissRequest = { showOpenStateDialog = false },
            title = { Text("Default open state") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultOpenState.entries.forEach { state ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateConfig { it.copy(defaultOpenState = state) }
                                    showOpenStateDialog = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(state.label, style = MaterialTheme.typography.titleMedium)
                            if (config.defaultOpenState == state) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOpenStateDialog = false }) { Text("Close") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all settings?") },
            text = { Text("Restores appearance, capsule dimensions, animation presets, and notification filters to defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetConfig()
                        showResetDialog = false
                    }
                ) {
                    Text("Reset", color = CrimsonEnd)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Local-Only Privacy") },
            text = {
                Text(
                    "All notification content, sender details, and media metadata are processed exclusively on-device in memory. " +
                        "Dynamic Motion never transmits messages to external servers and never permanently stores message contents."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Dynamic Motion") },
            text = {
                Text(
                    "One Island. Every Activity. Your Style.\n\n" +
                        "Adaptive three-capsule Dynamic Island, MediaSession player, call monitor, and liquid morphing engine built for Android 10–16."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Done") }
            }
        )
    }

    if (showPersistenceSheet) {
        BackHandler(onBack = onDismissPersistenceSheet)
        ModalBottomSheet(
            onDismissRequest = onDismissPersistenceSheet,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Infinix XOS & Background Persistence",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "To prevent XOS / HyperOS / ColorOS RAM management from closing the overlay when clearing Recent Apps:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                GuideStepCard("1. Disable Battery Optimization", "Set Battery usage to Unrestricted so Android keeps the Foreground Service alive.", onOpenBatterySettings, "Open Battery")
                GuideStepCard("2. Enable Auto-Start (XOS Phone Master)", "Open Phone Master -> App Management -> Auto-start Management -> Enable Dynamic Motion.", onOpenAppDetails, "App Info")
                GuideStepCard("3. Lock in Recent Apps", "Open Recents, pull down or tap the lock icon on Dynamic Motion so Clear All does not kill it.", null, null)

                Text(
                    text = "Note: Android OEM battery savers or manual Force Stop can still suspend background services under OS policy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showAppFilterSheet) {
        BackHandler(onBack = onDismissAppFilterSheet)
        var query by remember { mutableStateOf("") }
        val filtered = remember(installedApps, query) {
            if (query.isBlank()) installedApps
            else installedApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
        ModalBottomSheet(
            onDismissRequest = onDismissAppFilterSheet,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Notification App Filter",
                    style = MaterialTheme.typography.headlineMedium
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isAllowed = !config.blockedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTogglePackageBlocked(app.packageName) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isAllowed,
                                onCheckedChange = { onTogglePackageBlocked(app.packageName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    label: String,
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("theme_card_${label.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(3.dp)
                .clip(RoundedCornerShape(13.dp))
        ) {
            when (mode) {
                ThemeMode.SYSTEM -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFFF3F3F7))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFF1E1E24))
                        )
                    }
                }
                ThemeMode.LIGHT -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF4F4F8))
                    )
                }
                ThemeMode.DARK, ThemeMode.CUSTOM -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1B1B20))
                    )
                }
            }

            // Mini phone island pill inside mockup
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .width(28.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (mode == ThemeMode.LIGHT) Color(0xFF141418) else Color(0xFF060608))
            )

            // Checkmark badge on selected card
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "$label selected",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.sp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GuideStepCard(
    title: String,
    description: String,
    onAction: (() -> Unit)?,
    actionLabel: String?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onAction != null && actionLabel != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(actionLabel, fontSize = 12.sp)
                }
            }
        }
    }
}
