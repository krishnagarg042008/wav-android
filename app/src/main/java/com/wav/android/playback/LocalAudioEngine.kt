package com.wav.android.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.wav.android.data.AudioLabSettings
import kotlin.math.abs
import kotlin.math.roundToInt

sealed class LocalEngineEvent {
    data class State(val trackId: String, val isPlaying: Boolean, val isBuffering: Boolean) : LocalEngineEvent()
    data class Progress(val trackId: String, val positionMs: Long, val durationMs: Long) : LocalEngineEvent()
    data class Ended(val trackId: String) : LocalEngineEvent()
    data class Error(val trackId: String, val message: String) : LocalEngineEvent()
}

@OptIn(UnstableApi::class)
object LocalAudioEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    @Volatile
    private var activeTrackId: String = ""

    @Volatile
    private var currentSettings: AudioLabSettings = AudioLabSettings()

    @Volatile
    private var currentVolume: Float = 1.0f

    @Volatile
    var eventListener: ((LocalEngineEvent) -> Unit)? = null

    private val bandTargetHz = intArrayOf(60, 230, 910, 3600, 14000)

    private val progressRunnable = object : Runnable {
        override fun run() {
            val p = player
            val tid = activeTrackId
            if (p != null && tid.isNotBlank() && p.isPlaying) {
                val pos = p.currentPosition.coerceAtLeast(0L)
                val dur = p.duration.coerceAtLeast(0L)
                eventListener?.invoke(LocalEngineEvent.Progress(tid, pos, dur))
                mainHandler.postDelayed(this, 250L)
            }
        }
    }

    private fun ensurePlayer(ctx: Context): ExoPlayer {
        val existing = player
        if (existing != null) return existing

        val p = ExoPlayer.Builder(ctx.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val tid = activeTrackId
                if (tid.isBlank()) return
                if (isPlaying) {
                    syncAudioEffects(p)
                    mainHandler.removeCallbacks(progressRunnable)
                    mainHandler.post(progressRunnable)
                } else {
                    mainHandler.removeCallbacks(progressRunnable)
                }
                eventListener?.invoke(
                    LocalEngineEvent.State(
                        trackId = tid,
                        isPlaying = isPlaying,
                        isBuffering = p.playbackState == Player.STATE_BUFFERING
                    )
                )
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val tid = activeTrackId
                if (tid.isBlank()) return
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        eventListener?.invoke(LocalEngineEvent.State(tid, p.isPlaying, true))
                    }
                    Player.STATE_READY -> {
                        syncAudioEffects(p)
                        val dur = p.duration.coerceAtLeast(0L)
                        eventListener?.invoke(LocalEngineEvent.Progress(tid, p.currentPosition.coerceAtLeast(0L), dur))
                        eventListener?.invoke(LocalEngineEvent.State(tid, p.isPlaying, false))
                    }
                    Player.STATE_ENDED -> {
                        mainHandler.removeCallbacks(progressRunnable)
                        eventListener?.invoke(LocalEngineEvent.Ended(tid))
                    }
                    else -> {}
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val tid = activeTrackId
                if (tid.isBlank()) return
                mainHandler.removeCallbacks(progressRunnable)
                eventListener?.invoke(LocalEngineEvent.Error(tid, "Local audio error (${error.errorCodeName})"))
            }
        })

        player = p
        return p
    }

    fun loadAndPlay(ctx: Context, trackId: String, uriString: String) {
        activeTrackId = trackId
        mainHandler.post {
            val p = ensurePlayer(ctx)
            p.volume = currentVolume
            applyPlaybackParams(p, currentSettings)
            p.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            p.prepare()
            p.play()
        }
    }

    fun play() {
        mainHandler.post {
            player?.let { p ->
                p.volume = currentVolume
                p.play()
            }
        }
    }

    fun pause() {
        mainHandler.post {
            mainHandler.removeCallbacks(progressRunnable)
            player?.pause()
        }
    }

    fun stop() {
        activeTrackId = ""
        mainHandler.post {
            mainHandler.removeCallbacks(progressRunnable)
            player?.stop()
            player?.clearMediaItems()
        }
    }

    fun seekToMs(ms: Long) {
        mainHandler.post {
            player?.seekTo(ms.coerceAtLeast(0L))
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        currentVolume = clamped
        mainHandler.post {
            player?.volume = clamped
        }
    }

    fun applyAudioLab(settings: AudioLabSettings) {
        currentSettings = settings
        mainHandler.post {
            player?.let { p ->
                applyPlaybackParams(p, settings)
                syncAudioEffects(p)
            }
        }
    }

    private fun applyPlaybackParams(p: ExoPlayer, s: AudioLabSettings) {
        val spd = if (s.enabled) s.speed.coerceIn(0.75f, 1.50f) else 1.0f
        val pitch = if (s.enabled && !s.preservesPitch) spd else 1.0f
        runCatching {
            p.playbackParameters = PlaybackParameters(spd, pitch)
        }
    }

    private fun syncAudioEffects(p: ExoPlayer) {
        val sessionId = p.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        if (attachedSessionId != sessionId) {
            releaseEffectsOnly()
            attachedSessionId = sessionId
            equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
            bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
            loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        }

        val s = currentSettings

        // 1. Hardware 5-band Equalizer
        equalizer?.let { eq ->
            runCatching {
                val range = eq.bandLevelRange
                val minMb = range.getOrElse(0) { (-1200).toShort() }.toInt()
                val maxMb = range.getOrElse(1) { (1200).toShort() }.toInt()
                val numBands = eq.numberOfBands.toInt()
                if (!s.enabled) {
                    for (b in 0 until numBands) eq.setBandLevel(b.toShort(), 0.toShort())
                }
                eq.enabled = s.enabled
                if (s.enabled) {
                    for (b in 0 until numBands) {
                        val centerHz = eq.getCenterFreq(b.toShort()) / 1000
                        var bestIdx = 0
                        var bestDist = Int.MAX_VALUE
                        for (i in bandTargetHz.indices) {
                            val d = abs(centerHz - bandTargetHz[i])
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = i
                            }
                        }
                        val targetMb = (s.bandsDb.getOrElse(bestIdx) { 0f } * 100f)
                            .roundToInt()
                            .coerceIn(minMb, maxMb)
                        eq.setBandLevel(b.toShort(), targetMb.toShort())
                    }
                }
            }
        }

        // 2. Hardware BassBoost
        bassBoost?.let { bb ->
            runCatching {
                val active = s.enabled && s.bassBoost > 0.5f
                if (bb.strengthSupported) {
                    bb.setStrength(if (active) (s.bassBoost * 10f).roundToInt().coerceIn(0, 1000).toShort() else 0.toShort())
                }
                bb.enabled = active
            }
        }

        // 3. Loudness Enhancer
        loudnessEnhancer?.let { le ->
            runCatching {
                val active = s.enabled && s.loudnessEnabled
                le.enabled = active
                le.setTargetGain(if (active) 350 else 0)
            }
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    fun release() {
        mainHandler.post {
            mainHandler.removeCallbacks(progressRunnable)
            releaseEffectsOnly()
            player?.release()
            player = null
            activeTrackId = ""
        }
    }
}
