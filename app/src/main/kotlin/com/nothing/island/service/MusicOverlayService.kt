package com.nothing.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nothing.island.MainActivity
import com.nothing.island.R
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

class MusicOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var settingsRepository: SettingsRepository

    private var overlayView: ComposeView? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var hideJob: Job? = null
    private var isExpanded by mutableStateOf(false)

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        settingsRepository = SettingsRepository(this)
        _isRunning.value = true
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())
        observeState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        _isRunning.value = false
        hideJob?.cancel()
        hideOverlay()
        serviceScope.cancel()
    }

    private fun observeState() {
        serviceScope.launch {
            combine(
                MediaListenerService.mediaStateFlow,
                settingsRepository.settingsFlow,
            ) { mediaState, settings ->
                mediaState to settings
            }.collect { (mediaState, settings) ->
                if (!settings.serviceEnabled || !Settings.canDrawOverlays(this@MusicOverlayService)) {
                    hideJob?.cancel()
                    hideJob = null
                    hideOverlay()
                    return@collect
                }

                // Update layout vertical offset immediately if overlay is currently attached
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
        if (overlayView != null || !Settings.canDrawOverlays(this)) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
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

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Island Overlay",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Active while Dot Island monitors media playback"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Dot Island Active")
            .setContentText("Zero-idle-drain media overlay ready")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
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
        private const val CHANNEL_ID = "music_overlay"
        private const val NOTIFICATION_ID = 1001
        private const val IDLE_REMOVE_DELAY_MS = 5000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, MusicOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MusicOverlayService::class.java))
        }
    }
}
