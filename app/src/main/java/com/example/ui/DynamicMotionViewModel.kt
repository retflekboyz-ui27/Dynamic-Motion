package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConfigRepository
import com.example.data.InstalledAppItem
import com.example.data.IslandSlotController
import com.example.data.LiveActivityEngine
import com.example.data.PermissionHelper
import com.example.data.PermissionStatus
import com.example.data.PreviewScenario
import com.example.model.DynamicConfig
import com.example.model.IdleBehavior
import com.example.model.IslandSlotState
import com.example.service.DynamicIslandOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DynamicMotionViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = ConfigRepository(appContext)

    private val _config = MutableStateFlow(DynamicConfig())
    val config: StateFlow<DynamicConfig> = _config.asStateFlow()

    // Isolated in-app controllers — never touch LiveActivityEngine or the running floating overlay
    private val customizePreviewController = IslandSlotController(simulationOnly = true).apply {
        loadScenario(PreviewScenario.TRIO, autoExpand = false)
    }
    private val homeSimulatorController = IslandSlotController(simulationOnly = true)

    private val _homeSimulationActive = MutableStateFlow(false)
    val homeSimulationActive: StateFlow<Boolean> = _homeSimulationActive.asStateFlow()

    private val _homeSelectedScenario = MutableStateFlow<PreviewScenario?>(null)
    val homeSelectedScenario: StateFlow<PreviewScenario?> = _homeSelectedScenario.asStateFlow()

    val customizeSlotState: StateFlow<IslandSlotState> = customizePreviewController.slotState

    val homeSlotState: StateFlow<IslandSlotState> = combine(
        LiveActivityEngine.slotState,
        homeSimulatorController.slotState,
        _homeSimulationActive
    ) { realState, simState, isSimActive ->
        if (isSimActive) simState else realState
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LiveActivityEngine.slotState.value
    )

    val isOverlayRunning: StateFlow<Boolean> = LiveActivityEngine.isOverlayRunning
    val isListenerConnected: StateFlow<Boolean> = LiveActivityEngine.isListenerConnected

    private val _permissions = MutableStateFlow(PermissionHelper.checkPermissions(appContext))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private var saveJob: Job? = null
    private var loadedInitialConfig = false

    init {
        viewModelScope.launch {
            repository.configFlow.collect { stored ->
                _config.value = stored
                syncAllConfigs(stored)
                if (!loadedInitialConfig) {
                    loadedInitialConfig = true
                    val perms = PermissionHelper.checkPermissions(appContext)
                    val canStart = perms.overlayGranted || (perms.accessibilityEnabled && stored.useAccessibilityOverlay)
                    if (stored.overlayServiceEnabled && canStart) {
                        DynamicIslandOverlayService.start(appContext)
                    }
                }
            }
        }

        // Tick real activities + isolated in-app preview/simulation timers smoothly
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                LiveActivityEngine.tickLiveDurations()
                customizePreviewController.tickLiveDurations()
                if (_homeSimulationActive.value) {
                    homeSimulatorController.tickLiveDurations()
                }
            }
        }
    }

    private fun syncAllConfigs(cfg: DynamicConfig) {
        LiveActivityEngine.updateConfig(cfg)
        customizePreviewController.updateConfig(cfg)
        homeSimulatorController.updateConfig(cfg)
    }

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.checkPermissions(appContext)
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = PermissionHelper.queryLaunchableApps(appContext)
        }
    }

    fun updateConfig(autoPersist: Boolean = true, transform: (DynamicConfig) -> DynamicConfig) {
        val updated = transform(_config.value)
        _config.value = updated
        syncAllConfigs(updated)
        if (autoPersist && updated.autoSave) {
            saveJob?.cancel()
            saveJob = viewModelScope.launch {
                delay(180L)
                repository.saveConfig(updated)
            }
        }
    }

    fun setIdleModeEnabled(enabled: Boolean) {
        updateConfig { current ->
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

    fun saveNow() {
        viewModelScope.launch {
            repository.saveConfig(_config.value)
        }
    }

    fun resetConfig() {
        viewModelScope.launch {
            repository.resetConfig()
        }
    }

    fun setOverlayEnabled(enabled: Boolean): Boolean {
        refreshPermissions()
        val perms = _permissions.value
        val canOverlay = perms.overlayGranted || (perms.accessibilityEnabled && _config.value.useAccessibilityOverlay)
        if (enabled && !canOverlay) {
            return false
        }
        updateConfig { it.copy(overlayServiceEnabled = enabled) }
        if (enabled) {
            DynamicIslandOverlayService.start(appContext)
        } else {
            DynamicIslandOverlayService.stop(appContext)
        }
        return true
    }

    fun togglePackageBlocked(packageName: String) {
        updateConfig { current ->
            val next = current.blockedPackages.toMutableSet()
            if (next.contains(packageName)) {
                next.remove(packageName)
            } else {
                next.add(packageName)
            }
            current.copy(blockedPackages = next)
        }
    }

    // --- Home Simulation Controls (In-App Only) ---

    fun loadHomeScenario(scenario: PreviewScenario) {
        _homeSelectedScenario.value = scenario
        _homeSimulationActive.value = true
        homeSimulatorController.loadScenario(scenario, autoExpand = false)
    }

    fun clearHomeSimulations() {
        homeSimulatorController.clearSimulations()
        _homeSelectedScenario.value = null
        _homeSimulationActive.value = false
    }

    private fun homeTargetController(): IslandSlotController? =
        if (_homeSimulationActive.value) homeSimulatorController else null

    fun homeToggleExpand(id: String) {
        homeTargetController()?.toggleExpand(id) ?: LiveActivityEngine.toggleExpand(id)
    }

    fun homeCollapsePanel() {
        homeTargetController()?.collapsePanel() ?: LiveActivityEngine.collapsePanel()
    }

    fun homeSendReply(id: String, text: String) {
        homeTargetController()?.handleReply(id, text) ?: LiveActivityEngine.handleReply(id, text)
    }

    fun homeMarkRead(id: String) {
        homeTargetController()?.handleMarkAsRead(id) ?: LiveActivityEngine.handleMarkAsRead(id)
    }

    fun homeDismissActivity(id: String) {
        homeTargetController()?.handleDismiss(id) ?: LiveActivityEngine.handleDismiss(id)
    }

    fun homeTogglePlayPause(id: String) {
        homeTargetController()?.handlePlayPause(id) ?: LiveActivityEngine.handlePlayPause(id)
    }

    fun homeSkipNext(id: String) {
        homeTargetController()?.handleSkipNext(id) ?: LiveActivityEngine.handleSkipNext(id)
    }

    fun homeSkipPrevious(id: String) {
        homeTargetController()?.handleSkipPrevious(id) ?: LiveActivityEngine.handleSkipPrevious(id)
    }

    fun homeToggleCallMute(id: String) {
        homeTargetController()?.handleCallMute(id) ?: LiveActivityEngine.handleCallMute(id)
    }

    fun homeToggleCallSpeaker(id: String) {
        homeTargetController()?.handleCallSpeaker(id) ?: LiveActivityEngine.handleCallSpeaker(id)
    }

    fun homeEndCall(id: String) {
        homeTargetController()?.handleEndCall(id) ?: LiveActivityEngine.handleEndCall(id)
    }

    fun homeOpenActivity(id: String): Boolean {
        val fallbackPkg = homeTargetController()?.handleOpen(id) ?: LiveActivityEngine.handleOpen(id) ?: return true
        return launchPackage(fallbackPkg)
    }

    // --- Customize Live Preview Controls (In-App Only) ---

    fun loadCustomizeScenario(scenario: PreviewScenario, autoExpand: Boolean = false) {
        customizePreviewController.loadScenario(scenario, autoExpand)
    }

    fun customizeToggleExpand(id: String) = customizePreviewController.toggleExpand(id)
    fun customizeCollapsePanel() = customizePreviewController.collapsePanel()
    fun customizeSendReply(id: String, text: String) = customizePreviewController.handleReply(id, text)
    fun customizeMarkRead(id: String) = customizePreviewController.handleMarkAsRead(id)
    fun customizeDismissActivity(id: String) = customizePreviewController.handleDismiss(id)
    fun customizeTogglePlayPause(id: String) = customizePreviewController.handlePlayPause(id)
    fun customizeSkipNext(id: String) = customizePreviewController.handleSkipNext(id)
    fun customizeSkipPrevious(id: String) = customizePreviewController.handleSkipPrevious(id)
    fun customizeToggleCallMute(id: String) = customizePreviewController.handleCallMute(id)
    fun customizeToggleCallSpeaker(id: String) = customizePreviewController.handleCallSpeaker(id)
    fun customizeEndCall(id: String) = customizePreviewController.handleEndCall(id)

    fun customizeOpenActivity(id: String): Boolean {
        val fallbackPkg = customizePreviewController.handleOpen(id) ?: return true
        return launchPackage(fallbackPkg)
    }

    fun openNotificationSettings(pkg: String) {
        runCatching {
            appContext.startActivity(PermissionHelper.createChannelNotificationSettingsIntent(appContext, pkg))
        }
    }

    fun launchSettingsIntent(intent: Intent) {
        runCatching { appContext.startActivity(intent) }
    }

    private fun launchPackage(packageName: String): Boolean {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching {
            appContext.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }
}
