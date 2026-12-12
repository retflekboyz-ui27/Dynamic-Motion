package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.PermissionHelper
import com.example.ui.DynamicMotionViewModel
import com.example.ui.components.FloatingBottomBar
import com.example.ui.components.MainTab
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DynamicMotionTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: DynamicMotionViewModel = viewModel()
            val config by vm.config.collectAsStateWithLifecycle()
            val homeSlotState by vm.homeSlotState.collectAsStateWithLifecycle()
            val homeSimulationActive by vm.homeSimulationActive.collectAsStateWithLifecycle()
            val homeSelectedScenario by vm.homeSelectedScenario.collectAsStateWithLifecycle()
            val customizeSlotState by vm.customizeSlotState.collectAsStateWithLifecycle()
            val permissions by vm.permissions.collectAsStateWithLifecycle()
            val isOverlayRunning by vm.isOverlayRunning.collectAsStateWithLifecycle()
            val isListenerConnected by vm.isListenerConnected.collectAsStateWithLifecycle()
            val installedApps by vm.installedApps.collectAsStateWithLifecycle()

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: MainTab.HOME.route
            val currentTab = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.HOME

            var showPersistenceSheet by remember { mutableStateOf(false) }
            var showAppFilterSheet by remember { mutableStateOf(false) }

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val postNotifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                vm.refreshPermissions()
            }

            // Refresh real Android permissions whenever user returns from System Settings
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        vm.refreshPermissions()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            DynamicMotionTheme(
                themeMode = config.themeMode,
                accentColor = Color(config.accentColorArgb),
                monochromeUi = config.monochromeMode
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = MainTab.HOME.route,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(MainTab.HOME.route) {
                                HomeScreen(
                                    config = config,
                                    slotState = homeSlotState,
                                    isSimulationMode = homeSimulationActive,
                                    selectedScenario = homeSelectedScenario,
                                    permissions = permissions,
                                    isOverlayRunning = isOverlayRunning,
                                    isListenerConnected = isListenerConnected,
                                    onToggleOverlay = { enable ->
                                        val started = vm.setOverlayEnabled(enable)
                                        if (enable && !started) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Grant Display Over Other Apps permission first")
                                            }
                                            vm.launchSettingsIntent(PermissionHelper.createOverlaySettingsIntent(this@MainActivity))
                                        } else if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.postNotificationsGranted) {
                                            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onToggleIdleMode = { enabled -> vm.setIdleModeEnabled(enabled) },
                                    onGrantOverlay = {
                                        vm.launchSettingsIntent(PermissionHelper.createOverlaySettingsIntent(this@MainActivity))
                                    },
                                    onGrantNotificationListener = {
                                        vm.launchSettingsIntent(PermissionHelper.createNotificationListenerIntent())
                                    },
                                    onGrantPostNotifications = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onGrantBatteryExemption = {
                                        vm.launchSettingsIntent(PermissionHelper.createBatteryOptimizationIntent(this@MainActivity))
                                    },
                                    onGrantAccessibility = {
                                        vm.launchSettingsIntent(PermissionHelper.createAccessibilitySettingsIntent())
                                    },
                                    onOpenCustomize = {
                                        navController.navigate(MainTab.CUSTOMIZE.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenPersistenceGuide = {
                                        showPersistenceSheet = true
                                        navController.navigate(MainTab.SETTINGS.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onLoadScenario = { scenario ->
                                        vm.loadHomeScenario(scenario)
                                    },
                                    onClearSimulations = { vm.clearHomeSimulations() },
                                    onCapsuleTap = { vm.homeToggleExpand(it) },
                                    onCollapse = { vm.homeCollapsePanel() },
                                    onSendReply = { id, text -> vm.homeSendReply(id, text) },
                                    onMarkRead = { vm.homeMarkRead(it) },
                                    onMuteShortcut = { pkg -> vm.openNotificationSettings(pkg) },
                                    onOpenApp = { id ->
                                        if (!vm.homeOpenActivity(id)) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("App is not installed on this device")
                                            }
                                        }
                                    },
                                    onDismiss = { vm.homeDismissActivity(it) },
                                    onPlayPause = { vm.homeTogglePlayPause(it) },
                                    onSkipNext = { vm.homeSkipNext(it) },
                                    onSkipPrevious = { vm.homeSkipPrevious(it) },
                                    onCallMute = { vm.homeToggleCallMute(it) },
                                    onCallSpeaker = { vm.homeToggleCallSpeaker(it) },
                                    onEndCall = { vm.homeEndCall(it) },
                                    contentPadding = innerPadding
                                )
                            }

                            composable(MainTab.CUSTOMIZE.route) {
                                CustomizeScreen(
                                    config = config,
                                    slotState = customizeSlotState,
                                    onUpdateConfig = { transform -> vm.updateConfig(transform = transform) },
                                    onLoadScenario = { scenario, autoExpand -> vm.loadCustomizeScenario(scenario, autoExpand) },
                                    onOpenAppFilter = {
                                        vm.loadInstalledApps()
                                        showAppFilterSheet = true
                                        navController.navigate(MainTab.SETTINGS.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onCapsuleTap = { vm.customizeToggleExpand(it) },
                                    onCollapse = { vm.customizeCollapsePanel() },
                                    onSendReply = { id, text -> vm.customizeSendReply(id, text) },
                                    onMarkRead = { vm.customizeMarkRead(it) },
                                    onMuteShortcut = { pkg -> vm.openNotificationSettings(pkg) },
                                    onOpenApp = { id ->
                                        if (!vm.customizeOpenActivity(id)) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("App is not installed on this device")
                                            }
                                        }
                                    },
                                    onDismiss = { vm.customizeDismissActivity(it) },
                                    onPlayPause = { vm.customizeTogglePlayPause(it) },
                                    onSkipNext = { vm.customizeSkipNext(it) },
                                    onSkipPrevious = { vm.customizeSkipPrevious(it) },
                                    onCallMute = { vm.customizeToggleCallMute(it) },
                                    onCallSpeaker = { vm.customizeToggleCallSpeaker(it) },
                                    onEndCall = { vm.customizeEndCall(it) },
                                    contentPadding = innerPadding
                                )
                            }

                            composable(MainTab.SETTINGS.route) {
                                SettingsScreen(
                                    config = config,
                                    permissions = permissions,
                                    installedApps = installedApps,
                                    showPersistenceSheet = showPersistenceSheet,
                                    showAppFilterSheet = showAppFilterSheet,
                                    onDismissPersistenceSheet = { showPersistenceSheet = false },
                                    onOpenPersistenceSheet = { showPersistenceSheet = true },
                                    onDismissAppFilterSheet = { showAppFilterSheet = false },
                                    onOpenAppFilterSheet = {
                                        vm.loadInstalledApps()
                                        showAppFilterSheet = true
                                    },
                                    onUpdateConfig = { transform -> vm.updateConfig(transform = transform) },
                                    onTogglePackageBlocked = { pkg -> vm.togglePackageBlocked(pkg) },
                                    onSaveNow = {
                                        vm.saveNow()
                                        scope.launch { snackbarHostState.showSnackbar("Configuration saved") }
                                    },
                                    onResetConfig = {
                                        vm.resetConfig()
                                        scope.launch { snackbarHostState.showSnackbar("Reset to defaults") }
                                    },
                                    onOpenBatterySettings = {
                                        vm.launchSettingsIntent(PermissionHelper.createBatteryOptimizationIntent(this@MainActivity))
                                    },
                                    onOpenAppDetails = {
                                        vm.launchSettingsIntent(PermissionHelper.createAppDetailsIntent(this@MainActivity))
                                    },
                                    onOpenOverlaySettings = {
                                        vm.launchSettingsIntent(PermissionHelper.createOverlaySettingsIntent(this@MainActivity))
                                    },
                                    onOpenListenerSettings = {
                                        vm.launchSettingsIntent(PermissionHelper.createNotificationListenerIntent())
                                    },
                                    onOpenAccessibilitySettings = {
                                        vm.launchSettingsIntent(PermissionHelper.createAccessibilitySettingsIntent())
                                    },
                                    contentPadding = innerPadding
                                )
                            }
                        }

                        FloatingBottomBar(
                            currentTab = currentTab,
                            hapticEnabled = config.hapticFeedback,
                            onSelectTab = { tab ->
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
