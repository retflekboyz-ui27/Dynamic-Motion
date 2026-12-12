package com.example.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.LiveActivityEngine
import com.example.data.PermissionHelper
import com.example.model.IslandStyle
import com.example.ui.island.DynamicIslandHost
import com.example.ui.theme.DynamicMotionTheme
import kotlin.math.roundToInt

private class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    fun onCreate() {
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}

class OverlayWindowController(
    private val serviceContext: Context,
    private val windowType: Int
) {
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    val isAttached: Boolean
        get() = overlayView != null

    fun attach() {
        if (overlayView != null) return

        val wm = serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val owner = OverlayLifecycleOwner().apply { onCreate() }
        lifecycleOwner = owner

        val statusBarHeightPx = resolveStatusBarHeightPx()
        val statusBarHeightDp = (statusBarHeightPx / serviceContext.resources.displayMetrics.density).dp

        val view = ComposeView(serviceContext).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val cfg by LiveActivityEngine.config.collectAsStateWithLifecycle()
                val slotState by LiveActivityEngine.slotState.collectAsStateWithLifecycle()

                val isExpanded = slotState.expandedActivityId != null
                val useGlassBlur = cfg.panelStyle == IslandStyle.IOS_LIQUID_GLASS
                updateWindowForExpandedState(
                    expanded = isExpanded,
                    useGlassBlur = useGlassBlur,
                    blurIntensity = cfg.panelBlurIntensity
                )

                val collapsedTopPadding = if (cfg.alignWithStatusBar) {
                    cfg.verticalOffsetDp.dp.coerceAtLeast(0.dp)
                } else {
                    (statusBarHeightDp + cfg.verticalOffsetDp.dp).coerceAtLeast(4.dp)
                }

                DynamicMotionTheme(themeMode = cfg.themeMode) {
                    Box(
                        modifier = if (isExpanded) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                        },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = collapsedTopPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            DynamicIslandHost(
                                config = cfg,
                                slotState = slotState,
                                isOverlayContext = true,
                                expandedTopClearance = if (cfg.alignWithStatusBar) {
                                    (statusBarHeightDp - collapsedTopPadding + 6.dp).coerceAtLeast(8.dp)
                                } else {
                                    0.dp
                                },
                                onCapsuleTap = { activityId ->
                                    LiveActivityEngine.toggleExpand(activityId)
                                },
                                onCollapse = {
                                    LiveActivityEngine.collapsePanel()
                                },
                                onSendReply = { id, text ->
                                    LiveActivityEngine.handleReply(id, text)
                                },
                                onMarkRead = { id ->
                                    LiveActivityEngine.handleMarkAsRead(id)
                                },
                                onMuteShortcut = { pkg ->
                                    serviceContext.startActivity(
                                        PermissionHelper.createChannelNotificationSettingsIntent(
                                            serviceContext,
                                            pkg
                                        )
                                    )
                                    LiveActivityEngine.collapsePanel()
                                },
                                onOpenApp = { id ->
                                    val fallbackPkg = LiveActivityEngine.handleOpen(id)
                                    if (fallbackPkg != null) {
                                        serviceContext.packageManager.getLaunchIntentForPackage(fallbackPkg)?.let { intent ->
                                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            runCatching { serviceContext.startActivity(intent) }
                                        }
                                    }
                                },
                                onDismiss = { id ->
                                    LiveActivityEngine.handleDismiss(id)
                                },
                                onPlayPause = { id ->
                                    LiveActivityEngine.handlePlayPause(id)
                                },
                                onSkipNext = { id ->
                                    LiveActivityEngine.handleSkipNext(id)
                                },
                                onSkipPrevious = { id ->
                                    LiveActivityEngine.handleSkipPrevious(id)
                                },
                                onCallMute = { id ->
                                    LiveActivityEngine.handleCallMute(id)
                                },
                                onCallSpeaker = { id ->
                                    LiveActivityEngine.handleCallSpeaker(id)
                                },
                                onEndCall = { id ->
                                    LiveActivityEngine.handleEndCall(id)
                                }
                            )
                        }
                    }
                }
            }
        }

        overlayView = view
        runCatching { wm.addView(view, params) }
    }

    fun detach() {
        val view = overlayView ?: return
        runCatching { windowManager?.removeViewImmediate(view) }
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        overlayView = null
        layoutParams = null
    }

    private fun updateWindowForExpandedState(
        expanded: Boolean,
        useGlassBlur: Boolean,
        blurIntensity: Float
    ) {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val wm = windowManager ?: return

        val desiredHeight = if (expanded) {
            WindowManager.LayoutParams.MATCH_PARENT
        } else {
            WindowManager.LayoutParams.WRAP_CONTENT
        }
        val currentlyFocusable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) == 0
        val wantsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            expanded && useGlassBlur && blurIntensity > 0.04f
        val targetBlurRadius = if (wantsBlur) {
            (32f * blurIntensity).roundToInt().coerceIn(2, 42)
        } else {
            0
        }
        val currentlyBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND) != 0
        } else {
            false
        }
        val blurChanged = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            currentlyBlur != wantsBlur || params.blurBehindRadius != targetBlurRadius
        } else {
            false
        }

        if (currentlyFocusable != expanded || params.height != desiredHeight || blurChanged) {
            params.height = desiredHeight
            params.flags = if (expanded) {
                params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            } else {
                params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (wantsBlur) {
                    params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    params.blurBehindRadius = targetBlurRadius
                } else {
                    params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                    params.blurBehindRadius = 0
                }
            }
            runCatching { wm.updateViewLayout(view, params) }
        }
    }

    private fun resolveStatusBarHeightPx(): Int {
        val resourceId = serviceContext.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) serviceContext.resources.getDimensionPixelSize(resourceId) else 72
    }
}
