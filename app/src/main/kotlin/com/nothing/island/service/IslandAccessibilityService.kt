package com.nothing.island.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nothing.island.data.CalibrationSettings
import com.nothing.island.data.SettingsRepository
import com.nothing.island.ui.overlay.OverlayContent
import com.nothing.island.ui.theme.NothingIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var settingsRepository: SettingsRepository

    private var overlayView: ComposeView? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var hideJob: Job? = null
    private var observeJob: Job? = null
    private var isExpanded by mutableStateOf(false)

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = this.getSystemService(WindowManager::class.java)
        settingsRepository = SettingsRepository(this)
        _isConnected.value = true
        observeState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No window content inspection required; overlay lifecycle is driven by MediaListenerService.
    }

    override fun onInterrupt() {
        // Required override; no active feedback streams to interrupt.
    }

    override fun onDestroy() {
        super.onDestroy()
        _isConnected.value = false
        observeJob?.cancel()
        hideJob?.cancel()
        hideOverlay()
        serviceScope.cancel()
    }

    private fun observeState() {
        observeJob?.cancel()
        observeJob = serviceScope.launch {
            combine(
                MediaListenerService.mediaStateFlow,
                settingsRepository.settingsFlow,
            ) { mediaState, settings ->
                mediaState to settings
            }.collect { (mediaState, settings) ->
                if (!settings.serviceEnabled) {
                    hideJob?.cancel()
                    hideJob = null
                    hideOverlay()
                    return@collect
                }

                // Update vertical offset immediately if overlay is currently attached
                overlayView?.let { view ->
                    overlayLayoutParams?.let { params ->
                        val targetY = dpToPx(settings.verticalOffsetDp)
                        if (params.y != targetY) {
                            params.y = targetY
                            try {
                                windowManager.updateViewLayout(view, params)
                            } catch (_: IllegalArgumentException) {
                            }
                        }
                    }
                }

                if (mediaState.isPlaying) {
                    hideJob?.cancel()
                    hideJob = null
                    if (overlayView == null) {
                        showOverlay(settings)
                    }
                } else {
                    if (overlayView != null && hideJob == null) {
                        hideJob = serviceScope.launch {
                            delay(IDLE_REMOVE_DELAY_MS)
                            hideOverlay()
                            hideJob = null
                        }
                    }
                }
            }
        }
    }

    private fun showOverlay(initialSettings: CalibrationSettings) {
        if (overlayView != null) return

        @Suppress("DEPRECATION")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = dpToPx(initialSettings.verticalOffsetDp)
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val lifecycleOwner = OverlayLifecycleOwner()
        lifecycleOwner.onCreate()
        lifecycleOwner.onResume()

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val mediaState by MediaListenerService.mediaStateFlow.collectAsState()
                val controller by MediaListenerService.controllerFlow.collectAsState()
                val settings by settingsRepository.settingsFlow.collectAsState(
                    initial = initialSettings,
                )

                NothingIslandTheme {
                    OverlayContent(
                        mediaState = mediaState,
                        controller = controller,
                        isExpanded = isExpanded,
                        onToggleExpand = { isExpanded = !isExpanded },
                        cutoutPaddingPx = settings.cutoutPaddingPx,
                    )
                }
            }
        }

        try {
            windowManager.addView(composeView, params)
            overlayView = composeView
            overlayLayoutParams = params
            overlayLifecycleOwner = lifecycleOwner
        } catch (_: Exception) {
            lifecycleOwner.onDestroy()
        }
    }

    private fun hideOverlay() {
        isExpanded = false
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: IllegalArgumentException) {
        }
        view.disposeComposition()
        overlayLifecycleOwner?.onDestroy()
        overlayView = null
        overlayLayoutParams = null
        overlayLifecycleOwner = null
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun onCreate() {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }

        fun onResume() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }

    companion object {
        private const val IDLE_REMOVE_DELAY_MS = 5000L

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
