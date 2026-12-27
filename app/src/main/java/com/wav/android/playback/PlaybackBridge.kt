package com.wav.android.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaSessionSnapshot(
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

object PlaybackBridge {
    private val _sessionState = MutableStateFlow(MediaSessionSnapshot())
    val sessionState: StateFlow<MediaSessionSnapshot> = _sessionState.asStateFlow()

    @Volatile
    var onPlayPauseRequested: ((Boolean) -> Unit)? = null

    @Volatile
    var onNextRequested: (() -> Unit)? = null

    @Volatile
    var onPrevRequested: (() -> Unit)? = null

    @Volatile
    var onSeekRequested: ((Long) -> Unit)? = null

    fun publishSession(snapshot: MediaSessionSnapshot) {
        _sessionState.value = snapshot
    }
}
