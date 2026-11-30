package com.nothing.island.service

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MediaState(
    val title: String = "",
    val artist: String = "",
    val albumArtBitmap: Bitmap? = null,
    val albumArtUri: String? = null,
    val duration: Long = 0L,
    val position: Long = 0L,
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1f,
    val hasActiveSession: Boolean = false,
)

class MediaListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var positionJob: Job? = null
    private lateinit var listenerComponent: ComponentName

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateActiveController(controllers)
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            syncFromController(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            syncFromController(activeController)
        }

        override fun onSessionDestroyed() {
            activeController?.unregisterCallback(this)
            activeController = null
            _controllerFlow.value = null
            _mediaStateFlow.value = MediaState()
            stopPositionPolling()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        listenerComponent = ComponentName(this, MediaListenerService::class.java)
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        try {
            mediaSessionManager?.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                listenerComponent,
            )
            val initialControllers = mediaSessionManager?.getActiveSessions(listenerComponent)
            updateActiveController(initialControllers)
        } catch (_: SecurityException) {
            _mediaStateFlow.value = MediaState()
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        cleanup()
    }

    override fun onDestroy() {
        super.onDestroy()
        cleanup()
        serviceScope.cancel()
    }

    private fun cleanup() {
        stopPositionPolling()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {
        }
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        _controllerFlow.value = null
        _mediaStateFlow.value = MediaState()
    }

    private fun updateActiveController(controllers: List<MediaController>?) {
        val chosen = controllers
            ?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers?.firstOrNull()

        if (chosen?.sessionToken == activeController?.sessionToken) {
            syncFromController(activeController)
            return
        }

        activeController?.unregisterCallback(controllerCallback)
        activeController = chosen
        _controllerFlow.value = chosen

        if (chosen != null) {
            chosen.registerCallback(controllerCallback)
            syncFromController(chosen)
        } else {
            stopPositionPolling()
            _mediaStateFlow.value = MediaState()
        }
    }

    private fun syncFromController(controller: MediaController?) {
        if (controller == null) {
            stopPositionPolling()
            _mediaStateFlow.value = MediaState()
            return
        }

        val metadata = controller.metadata
        val playbackState = controller.playbackState

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val artUri = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L

        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING ||
            playbackState?.state == PlaybackState.STATE_BUFFERING
        val speed = playbackState?.playbackSpeed ?: 1f
        val computedPosition = computeCurrentPosition(playbackState, duration)

        _mediaStateFlow.value = MediaState(
            title = title,
            artist = artist,
            albumArtBitmap = bitmap,
            albumArtUri = artUri,
            duration = duration,
            position = computedPosition,
            isPlaying = isPlaying,
            playbackSpeed = speed,
            hasActiveSession = true,
        )

        if (isPlaying) {
            startPositionPolling()
        } else {
            stopPositionPolling()
        }
    }

    private fun computeCurrentPosition(state: PlaybackState?, duration: Long): Long {
        if (state == null) return 0L
        var pos = state.position
        if (state.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
            pos += (elapsed * state.playbackSpeed).toLong()
        }
        return if (duration > 0L) pos.coerceIn(0L, duration) else pos.coerceAtLeast(0L)
    }

    private fun startPositionPolling() {
        if (positionJob?.isActive == true) return
        positionJob = serviceScope.launch {
            while (isActive) {
                delay(500L)
                val controller = activeController ?: break
                val state = controller.playbackState ?: continue
                val current = _mediaStateFlow.value
                if (!current.isPlaying) break
                val newPos = computeCurrentPosition(state, current.duration)
                if (newPos != current.position) {
                    _mediaStateFlow.value = current.copy(position = newPos)
                }
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    companion object {
        private val _mediaStateFlow = MutableStateFlow(MediaState())
        val mediaStateFlow: StateFlow<MediaState> = _mediaStateFlow.asStateFlow()

        private val _controllerFlow = MutableStateFlow<MediaController?>(null)
        val controllerFlow: StateFlow<MediaController?> = _controllerFlow.asStateFlow()
    }
}
