package com.wav.android.playback

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.wav.android.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class WavPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var virtualPlayer: WavVirtualPlayer? = null
    private var mediaSession: MediaSession? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var noisyRegistered = false

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                PlaybackBridge.onPlayPauseRequested?.invoke(false)
            }
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                PlaybackBridge.onPlayPauseRequested?.invoke(false)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Wav::BackgroundAudio")?.apply {
            setReferenceCounted(false)
        }

        ContextCompat.registerReceiver(
            this,
            noisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        noisyRegistered = true

        val basePlayer = WavVirtualPlayer(Looper.getMainLooper())
        virtualPlayer = basePlayer

        val sessionPlayer = object : ForwardingPlayer(basePlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .addAll(
                        COMMAND_PLAY_PAUSE,
                        COMMAND_STOP,
                        COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                        COMMAND_SEEK_TO_NEXT,
                        COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        COMMAND_SEEK_TO_PREVIOUS,
                        COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                    )
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    COMMAND_PLAY_PAUSE,
                    COMMAND_STOP,
                    COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() {
                PlaybackBridge.onNextRequested?.invoke()
            }

            override fun seekToNextMediaItem() {
                PlaybackBridge.onNextRequested?.invoke()
            }

            override fun seekToPrevious() {
                PlaybackBridge.onPrevRequested?.invoke()
            }

            override fun seekToPreviousMediaItem() {
                PlaybackBridge.onPrevRequested?.invoke()
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        serviceScope.launch {
            PlaybackBridge.sessionState.collect { snap ->
                basePlayer.applySnapshot(snap)
                updatePowerAndFocus(snap.isPlaying)
            }
        }
    }

    private fun updatePowerAndFocus(playing: Boolean) {
        if (playing) {
            if (wakeLock?.isHeld == false) {
                runCatching { wakeLock?.acquire(4 * 60 * 60 * 1000L) }
            }
            if (focusRequest == null) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        PlatformAudioAttributes.Builder()
                            .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                            .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                focusRequest = req
                runCatching { audioManager?.requestAudioFocus(req) }
            }
        } else {
            if (wakeLock?.isHeld == true) {
                runCatching { wakeLock?.release() }
            }
            focusRequest?.let { req ->
                runCatching { audioManager?.abandonAudioFocusRequest(req) }
                focusRequest = null
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val snap = PlaybackBridge.sessionState.value
        if (!snap.isPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        updatePowerAndFocus(false)
        if (noisyRegistered) {
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyRegistered = false
        }
        serviceScope.cancel()
        mediaSession?.release()
        mediaSession = null
        virtualPlayer = null
        super.onDestroy()
    }
}

@OptIn(UnstableApi::class)
private class WavVirtualPlayer(looper: Looper) : SimpleBasePlayer(looper) {

    private val handler = Handler(looper)
    private var snapshot = MediaSessionSnapshot()

    private val audioAttrs = AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        .build()

    private val supportedCommands = Player.Commands.Builder()
        .addAll(
            COMMAND_PLAY_PAUSE,
            COMMAND_STOP,
            COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
            COMMAND_SEEK_TO_NEXT,
            COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            COMMAND_SEEK_TO_PREVIOUS,
            COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            COMMAND_GET_CURRENT_MEDIA_ITEM,
            COMMAND_GET_METADATA,
            COMMAND_GET_TIMELINE
        )
        .build()

    fun applySnapshot(next: MediaSessionSnapshot) {
        handler.post {
            snapshot = next
            invalidateState()
        }
    }

    override fun getState(): State {
        val s = snapshot
        val builder = State.Builder()
            .setAvailableCommands(supportedCommands)
            .setAudioAttributes(audioAttrs)

        if (s.trackId.isNotBlank()) {
            val metadata = MediaMetadata.Builder()
                .setTitle(s.title)
                .setArtist(s.artist)
                .setAlbumTitle(s.album.ifBlank { "Wav" })
                .apply {
                    if (s.artworkUrl.isNotBlank()) {
                        setArtworkUri(Uri.parse(s.artworkUrl))
                    }
                }
                .build()

            val mediaItem = MediaItem.Builder()
                .setMediaId(s.trackId)
                .setMediaMetadata(metadata)
                .build()

            val durUs = if (s.durationMs > 0L) s.durationMs * 1000L else C.TIME_UNSET
            val itemData = MediaItemData.Builder(s.trackId)
                .setMediaItem(mediaItem)
                .setMediaMetadata(metadata)
                .setDurationUs(durUs)
                .setIsSeekable(true)
                .build()

            builder
                .setPlaylist(listOf(itemData))
                .setCurrentMediaItemIndex(0)
                .setPlaybackState(if (s.isBuffering) Player.STATE_BUFFERING else Player.STATE_READY)
                .setPlayWhenReady(s.isPlaying, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                .setContentPositionMs(s.positionMs.coerceAtLeast(0L))
        } else {
            builder
                .setPlaybackState(Player.STATE_IDLE)
                .setPlayWhenReady(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        }

        return builder.build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        PlaybackBridge.onPlayPauseRequested?.invoke(playWhenReady)
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int
    ): ListenableFuture<*> {
        when (seekCommand) {
            COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> {
                PlaybackBridge.onNextRequested?.invoke()
            }
            COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> {
                PlaybackBridge.onPrevRequested?.invoke()
            }
            else -> {
                if (positionMs != C.TIME_UNSET) {
                    PlaybackBridge.onSeekRequested?.invoke(positionMs)
                }
            }
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        PlaybackBridge.onPlayPauseRequested?.invoke(false)
        return Futures.immediateVoidFuture()
    }
}
