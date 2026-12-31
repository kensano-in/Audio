package com.example.service.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import com.example.core.permissions.VerlynPermissions
import com.example.domain.model.MediaSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream

class VerlynMediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaSessionHub.onListenerStateChanged(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MediaSessionHub.onListenerStateChanged(false)
    }
}

object MediaSessionHub {
    private val _state = MutableStateFlow(MediaSnapshot())
    val state: StateFlow<MediaSnapshot> = _state.asStateFlow()

    private var activeController: MediaController? = null
    private var appContext: Context? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(playbackState: PlaybackState?) = emitSnapshot()
        override fun onMetadataChanged(metadata: MediaMetadata?) = emitSnapshot()
    }

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestController(controllers.orEmpty())
    }

    fun onListenerStateChanged(connected: Boolean) {
        val ctx = appContext ?: return
        if (connected) refresh(ctx) else {
            activeController?.unregisterCallback(controllerCallback)
            activeController = null
            _state.value = MediaSnapshot(
                hasNotificationAccess = false,
                musicVolume = currentMusicVolume(ctx),
                musicMaxVolume = maxMusicVolume(ctx),
            )
        }
    }

    fun refresh(context: Context) {
        appContext = context.applicationContext
        val hasAccess = VerlynPermissions.hasNotificationListenerAccess(context)
        val vol = currentMusicVolume(context)
        val maxVol = maxMusicVolume(context)
        if (!hasAccess) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = null
            _state.value = MediaSnapshot(
                hasNotificationAccess = false,
                musicVolume = vol,
                musicMaxVolume = maxVol,
            )
            return
        }
        val msm = context.getSystemService(MediaSessionManager::class.java) ?: return
        val component = ComponentName(context, VerlynMediaListenerService::class.java)
        runCatching {
            val controllers = msm.getActiveSessions(component)
            msm.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            msm.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            bindBestController(controllers)
        }.onFailure {
            _state.value = MediaSnapshot(
                hasNotificationAccess = false,
                musicVolume = vol,
                musicMaxVolume = maxVol,
            )
        }
    }

    private fun bindBestController(controllers: List<MediaController>) {
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        if (activeController?.sessionToken != preferred?.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = preferred
            preferred?.registerCallback(controllerCallback)
        }
        emitSnapshot(controllers.size)
    }

    private fun emitSnapshot(sessionCount: Int? = null) {
        val ctx = appContext ?: return
        val ctrl = activeController
        val meta = ctrl?.metadata
        val pb = ctrl?.playbackState
        val pkg = ctrl?.packageName.orEmpty()
        val label = if (pkg.isNotBlank()) {
            runCatching {
                val ai = ctx.packageManager.getApplicationInfo(pkg, 0)
                ctx.packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)
        } else ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val artBytes = art?.let { bmp ->
            runCatching {
                val scaled = Bitmap.createScaledBitmap(bmp, 160, 160, true)
                ByteArrayOutputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    out.toByteArray()
                }
            }.getOrNull()
        }
        _state.value = MediaSnapshot(
            hasNotificationAccess = VerlynPermissions.hasNotificationListenerAccess(ctx),
            isPlaying = pb?.state == PlaybackState.STATE_PLAYING,
            title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            appPackage = pkg,
            appLabel = label,
            activeSessionCount = sessionCount ?: if (ctrl != null) 1 else 0,
            musicVolume = currentMusicVolume(ctx),
            musicMaxVolume = maxMusicVolume(ctx),
            artBytes = artBytes,
        )
    }

    fun togglePlayPause() {
        val ctrl = activeController ?: return
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun setMusicVolume(context: Context, index: Int) {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, index.coerceIn(0, max), 0)
        _state.value = _state.value.copy(musicVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC), musicMaxVolume = max)
    }

    fun stepMusicVolume(context: Context, delta: Int) {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        setMusicVolume(context, cur + delta)
    }

    private fun currentMusicVolume(context: Context): Int =
        context.getSystemService(AudioManager::class.java)?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0

    private fun maxMusicVolume(context: Context): Int =
        context.getSystemService(AudioManager::class.java)?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
}
