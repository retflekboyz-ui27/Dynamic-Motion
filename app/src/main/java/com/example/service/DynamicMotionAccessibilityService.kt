package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.data.ConfigRepository
import com.example.data.LiveActivityEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DynamicMotionAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: OverlayWindowController? = null
    private var syncJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        LiveActivityEngine.setAccessibilityConnected(true)

        val windowController = OverlayWindowController(
            serviceContext = this,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        )
        controller = windowController

        val repo = ConfigRepository(applicationContext)
        syncJob?.cancel()
        syncJob = scope.launch {
            combine(repo.configFlow, LiveActivityEngine.isOverlayRunning) { cfg, running ->
                cfg to running
            }.collect { (cfg, running) ->
                LiveActivityEngine.updateConfig(cfg)
                val shouldAttachHere = (cfg.overlayServiceEnabled || running) && cfg.useAccessibilityOverlay
                if (shouldAttachHere) {
                    windowController.attach()
                } else {
                    windowController.detach()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Privacy-safe: we do not inspect or scrape window content.
    }

    override fun onInterrupt() {
        controller?.detach()
    }

    override fun onDestroy() {
        syncJob?.cancel()
        controller?.detach()
        controller = null
        LiveActivityEngine.setAccessibilityConnected(false)
        scope.cancel()
        super.onDestroy()
    }
}
