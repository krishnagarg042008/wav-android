package com.wav.android.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.wav.android.data.AppTab
import com.wav.android.data.HomeShelf
import com.wav.android.data.LocalStore
import com.wav.android.data.ParsedLyrics
import com.wav.android.data.Track
import com.wav.android.data.TrackStat
import com.wav.android.data.UserPlaylist
import com.wav.android.data.WrappedData
import com.wav.android.data.YtMusicRepository
import com.wav.android.playback.MediaSessionSnapshot
import com.wav.android.playback.PlaybackBridge
import com.wav.android.playback.WavPlaybackService
import com.wav.android.playback.YtEngineEvent
import com.wav.android.playback.YtWebViewEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class PlayerUiState(
    val activeTab: AppTab = AppTab.HOME,
    val homeShelves: List<HomeShelf> = emptyList(),
    val loadingHome: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<Track> = emptyList(),
    val loadingSearch: Boolean = false,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val positionUpdatedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0, // 0=off, 1=all, 2=one
    val playerExpanded: Boolean = false,
    val showLyrics: Boolean = false,
    val showQueue: Boolean = false,
    val lyrics: ParsedLyrics? = null,
    val loadingLyrics: Boolean = false,
    val lyricsOffsetMs: Long = 0L,
    val accentColor: Int = 0xFF4F5D95.toInt(),
    val accentSecondary: Int = 0xFF1D233B.toInt(),
    val accentTertiary: Int = 0xFF2B1B3D.toInt(),
    val recentTracks: List<Track> = emptyList(),
    val likedTracks: List<Track> = emptyList(),
    val playlists: List<UserPlaylist> = emptyList(),
    val wrapped: WrappedData = WrappedData(),
    val playlistPickerTrack: Track? = null,
    val statusBanner: String? = null
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            recentTracks = loadRecentTracks(),
            likedTracks = LocalStore.loadLiked(application),
            playlists = LocalStore.loadPlaylists(application),
            wrapped = LocalStore.loadWrapped(application)
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null
    private var searchJob: Job? = null
    private var bannerJob: Job? = null
    private var errSkipJob: Job? = null
    private var consecutiveErrors = 0
    private var lastAdvanceAtMs = 0L
    private var lastSessionSyncMs = 0L
    private val imageLoader = ImageLoader(application)

    init {
        PlaybackBridge.onPlayPauseRequested = { shouldPlay ->
            if (shouldPlay) YtWebViewEngine.play() else YtWebViewEngine.pause()
        }
        PlaybackBridge.onNextRequested = { playNext(manual = true) }
        PlaybackBridge.onPrevRequested = { playPrevious() }
        PlaybackBridge.onSeekRequested = { ms -> seekTo(ms) }

        YtWebViewEngine.eventListener = { ev -> handleYtEvent(ev) }
        connectMediaSessionService()
        loadHome()
        startWrappedTicker()
    }

    private fun connectMediaSessionService() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val token = SessionToken(app, ComponentName(app, WavPlaybackService::class.java))
            controller = runCatching {
                MediaController.Builder(app, token).buildAsync().await()
            }.getOrNull()
        }
    }

    private fun startWrappedTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                val s = _uiState.value
                val cur = s.currentTrack
                if (cur != null && s.isPlaying && !s.isBuffering) {
                    recordWrappedTick(cur, deltaSec = 5L, isNewPlay = false)
                }
            }
        }
    }

    private fun recordWrappedTick(track: Track, deltaSec: Long, isNewPlay: Boolean) {
        val nextWrapped = LocalStore.recordListeningTick(_uiState.value.wrapped, track, deltaSec, isNewPlay)
        _uiState.update { it.copy(wrapped = nextWrapped) }
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.saveWrapped(getApplication(), nextWrapped)
        }
    }

    private fun handleYtEvent(ev: YtEngineEvent) {
        val activeId = _uiState.value.currentTrack?.id.orEmpty()
        when (ev) {
            is YtEngineEvent.State -> {
                if (ev.videoId.isNotBlank() && ev.videoId != activeId) return
                when (ev.state) {
                    "playing" -> {
                        errSkipJob?.cancel()
                        consecutiveErrors = 0
                        _uiState.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = true,
                                positionUpdatedAtMs = SystemClock.elapsedRealtime()
                            )
                        }
                        publishSessionNow()
                    }
                    "buffering" -> {
                        _uiState.update { it.copy(isBuffering = true) }
                        publishSessionNow()
                    }
                    "paused" -> {
                        _uiState.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                positionUpdatedAtMs = SystemClock.elapsedRealtime()
                            )
                        }
                        publishSessionNow()
                    }
                }
            }
            is YtEngineEvent.Progress -> {
                if (ev.videoId.isNotBlank() && ev.videoId != activeId) return
                val nowElapsed = SystemClock.elapsedRealtime()
                _uiState.update {
                    it.copy(
                        positionMs = ev.positionMs,
                        positionUpdatedAtMs = nowElapsed,
                        durationMs = if (ev.durationMs > 0L) ev.durationMs else it.durationMs
                    )
                }
                val now = System.currentTimeMillis()
                if (now - lastSessionSyncMs >= 4000L) {
                    lastSessionSyncMs = now
                    publishSessionNow()
                }
            }
            is YtEngineEvent.Ended -> {
                if (ev.videoId.isNotBlank() && ev.videoId != activeId) return
                _uiState.update { it.copy(isBuffering = false) }
                val now = System.currentTimeMillis()
                if (now - lastAdvanceAtMs > 1800L) {
                    lastAdvanceAtMs = now
                    handleTrackEnded()
                }
            }
            is YtEngineEvent.Error -> {
                if (ev.videoId.isNotBlank() && ev.videoId != activeId) return
                consecutiveErrors += 1
                _uiState.update { it.copy(isBuffering = false, isPlaying = false) }
                publishSessionNow()
                errSkipJob?.cancel()
                if (consecutiveErrors >= 3) {
                    showBanner("${ev.message} — tap Play to retry")
                } else {
                    showBanner("${ev.message} — skipping to next...")
                    errSkipJob = viewModelScope.launch {
                        delay(1000)
                        playNext(manual = false)
                    }
                }
            }
        }
    }

    private fun publishSessionNow() {
        val s = _uiState.value
        val cur = s.currentTrack
        PlaybackBridge.publishSession(
            MediaSessionSnapshot(
                trackId = cur?.id.orEmpty(),
                title = cur?.title.orEmpty(),
                artist = cur?.artist.orEmpty(),
                album = cur?.album.orEmpty(),
                artworkUrl = cur?.thumbnailUrl.orEmpty(),
                isPlaying = s.isPlaying,
                isBuffering = s.isBuffering,
                positionMs = s.positionMs,
                durationMs = s.durationMs
            )
        )
    }

    fun setTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _uiState.update {
            it.copy(
                playerExpanded = expanded,
                showLyrics = if (expanded) it.showLyrics else false,
                showQueue = if (expanded) it.showQueue else false
            )
        }
    }

    fun setSheetStage(lyrics: Boolean, queue: Boolean) {
        _uiState.update { it.copy(showLyrics = lyrics, showQueue = queue) }
    }

    fun nudgeLyricsOffset(deltaMs: Long) {
        _uiState.update { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs + deltaMs).coerceIn(-10_000L, 10_000L)) }
    }

    fun resetLyricsOffset() {
        _uiState.update { it.copy(lyricsOffsetMs = 0L) }
    }

    // ---- Liked Songs & Playlists ----

    fun toggleLike(track: Track) {
        val current = _uiState.value.likedTracks
        val exists = current.any { it.id == track.id }
        val updated = if (exists) {
            current.filterNot { it.id == track.id }
        } else {
            listOf(track) + current
        }
        _uiState.update { it.copy(likedTracks = updated) }
        showBanner(if (exists) "Removed from Liked Songs" else "Added to Liked Songs")
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.saveLiked(getApplication(), updated)
        }
    }

    fun openPlaylistPicker(track: Track) {
        _uiState.update { it.copy(playlistPickerTrack = track) }
    }

    fun closePlaylistPicker() {
        _uiState.update { it.copy(playlistPickerTrack = null) }
    }

    fun createPlaylist(rawName: String, initialTrack: Track? = null) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        val newPl = UserPlaylist(
            id = LocalStore.newPlaylistId(),
            name = name,
            createdAt = System.currentTimeMillis(),
            tracks = if (initialTrack != null) listOf(initialTrack) else emptyList()
        )
        val updated = listOf(newPl) + _uiState.value.playlists
        _uiState.update { it.copy(playlists = updated) }
        showBanner(
            if (initialTrack != null) "Added to \"$name\"" else "Created \"$name\""
        )
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.savePlaylists(getApplication(), updated)
        }
    }

    fun deletePlaylist(playlistId: String) {
        val removed = _uiState.value.playlists.firstOrNull { it.id == playlistId }
        val updated = _uiState.value.playlists.filterNot { it.id == playlistId }
        _uiState.update { it.copy(playlists = updated) }
        if (removed != null) showBanner("Deleted \"${removed.name}\"")
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.savePlaylists(getApplication(), updated)
        }
    }

    fun toggleTrackInPlaylist(playlistId: String, track: Track) {
        var added = false
        var plName = ""
        val updated = _uiState.value.playlists.map { pl ->
            if (pl.id != playlistId) pl
            else {
                plName = pl.name
                val exists = pl.tracks.any { it.id == track.id }
                if (exists) {
                    added = false
                    pl.copy(tracks = pl.tracks.filterNot { it.id == track.id })
                } else {
                    added = true
                    pl.copy(tracks = pl.tracks + track)
                }
            }
        }
        _uiState.update { it.copy(playlists = updated) }
        if (plName.isNotBlank()) {
            showBanner(if (added) "Added to \"$plName\"" else "Removed from \"$plName\"")
        }
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.savePlaylists(getApplication(), updated)
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val updated = _uiState.value.playlists.map { pl ->
            if (pl.id != playlistId) pl
            else pl.copy(tracks = pl.tracks.filterNot { it.id == trackId })
        }
        _uiState.update { it.copy(playlists = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.savePlaylists(getApplication(), updated)
        }
    }

    fun resetWrappedStats() {
        _uiState.update { it.copy(wrapped = WrappedData()) }
        showBanner("Wrapped stats cleared")
        viewModelScope.launch(Dispatchers.IO) {
            LocalStore.resetWrapped(getApplication())
        }
    }

    fun replayTrackStat(stat: TrackStat) {
        playTrackWithRadio(
            Track(
                id = stat.id,
                title = stat.title,
                artist = stat.artist,
                thumbnailUrl = stat.thumbnailUrl
            )
        )
    }

    // ---- Feed & Search ----

    fun loadHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingHome = true) }
            val shelves = YtMusicRepository.getHomeShelves()
            _uiState.update { it.copy(homeShelves = shelves, loadingHome = false) }
        }
    }

    fun onSearchQueryChanged(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun performSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: _uiState.value.searchQuery).trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(loadingSearch = true, searchQuery = q) }
            val results = runCatching { YtMusicRepository.searchTracks(q) }.getOrDefault(emptyList())
            _uiState.update { it.copy(searchResults = results, loadingSearch = false) }
        }
    }

    // ---- Playback ----

    fun playTrackWithRadio(track: Track) {
        consecutiveErrors = 0
        _uiState.update {
            it.copy(
                queue = listOf(track),
                currentIndex = 0,
                playerExpanded = true,
                showLyrics = false,
                showQueue = false
            )
        }
        startTrackAtIndex(0, track)

        viewModelScope.launch {
            val radio = runCatching { YtMusicRepository.getUpNext(track.id) }.getOrDefault(emptyList())
            if (radio.isNotEmpty()) {
                _uiState.update { state ->
                    if (state.queue.firstOrNull()?.id == track.id) {
                        state.copy(queue = listOf(track) + radio)
                    } else state
                }
            }
        }
    }

    fun playFromList(tracks: List<Track>, index: Int, shuffled: Boolean = false) {
        if (tracks.isEmpty()) return
        val finalQueue = if (shuffled) tracks.shuffled() else tracks
        val safeIdx = if (shuffled) 0 else index.coerceIn(0, finalQueue.lastIndex)
        val target = finalQueue[safeIdx]
        consecutiveErrors = 0
        _uiState.update {
            it.copy(
                queue = finalQueue,
                currentIndex = safeIdx,
                shuffleEnabled = shuffled,
                playerExpanded = true,
                showLyrics = false,
                showQueue = false
            )
        }
        startTrackAtIndex(safeIdx, target)
    }

    fun jumpToQueueIndex(index: Int) {
        val target = _uiState.value.queue.getOrNull(index) ?: return
        consecutiveErrors = 0
        _uiState.update { it.copy(currentIndex = index) }
        startTrackAtIndex(index, target)
    }

    private fun parseDurationTextSec(text: String): Int {
        val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private fun startTrackAtIndex(index: Int, track: Track) {
        errSkipJob?.cancel()
        saveRecentTrack(track)
        recordWrappedTick(track, deltaSec = 0L, isNewPlay = true)
        extractPalette(track.thumbnailUrl)

        val expectedSec = parseDurationTextSec(track.durationText)
        _uiState.update {
            it.copy(
                currentIndex = index,
                isBuffering = true,
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime(),
                durationMs = if (expectedSec > 0) expectedSec * 1000L else 0L,
                lyrics = null,
                loadingLyrics = true,
                lyricsOffsetMs = 0L
            )
        }
        publishSessionNow()

        YtWebViewEngine.load(track.id)

        viewModelScope.launch {
            val lyr = YtMusicRepository.fetchLyrics(track.title, track.artist, expectedSec)
            if (_uiState.value.currentTrack?.id == track.id) {
                _uiState.update { it.copy(lyrics = lyr, loadingLyrics = false) }
            }
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.currentTrack == null) return
        if (state.isPlaying) {
            YtWebViewEngine.pause()
            _uiState.update {
                it.copy(isPlaying = false, positionUpdatedAtMs = SystemClock.elapsedRealtime())
            }
            publishSessionNow()
        } else {
            YtWebViewEngine.play()
        }
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceAtLeast(0L)
        YtWebViewEngine.seekToMs(clamped)
        _uiState.update {
            it.copy(positionMs = clamped, positionUpdatedAtMs = SystemClock.elapsedRealtime())
        }
        publishSessionNow()
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { it.copy(repeatMode = (it.repeatMode + 1) % 3) }
    }

    fun playNext(manual: Boolean = true) {
        if (manual) consecutiveErrors = 0
        val state = _uiState.value
        val nextIdx = resolveNextIndex(state, manual = manual)
        val nextTrack = state.queue.getOrNull(nextIdx) ?: return
        startTrackAtIndex(nextIdx, nextTrack)
    }

    fun playPrevious() {
        consecutiveErrors = 0
        val state = _uiState.value
        if (state.positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        if (state.queue.isEmpty()) return
        val prevIdx = if (state.currentIndex > 0) state.currentIndex - 1 else state.queue.lastIndex
        val prevTrack = state.queue.getOrNull(prevIdx) ?: return
        startTrackAtIndex(prevIdx, prevTrack)
    }

    private fun handleTrackEnded() {
        val state = _uiState.value
        if (state.repeatMode == 2) {
            seekTo(0L)
            YtWebViewEngine.play()
            return
        }
        val nextIdx = resolveNextIndex(state, manual = false)
        val nextTrack = state.queue.getOrNull(nextIdx)
        if (nextTrack != null) {
            startTrackAtIndex(nextIdx, nextTrack)
        } else {
            _uiState.update { it.copy(isPlaying = false) }
            publishSessionNow()
        }
    }

    private fun resolveNextIndex(state: PlayerUiState, manual: Boolean): Int {
        val size = state.queue.size
        if (size == 0) return -1
        if (size == 1) return if (manual || state.repeatMode == 1) 0 else -1
        if (state.shuffleEnabled) {
            var pick = state.currentIndex
            repeat(6) {
                val cand = (0 until size).random()
                if (cand != state.currentIndex) {
                    pick = cand
                    return@repeat
                }
            }
            return if (pick == state.currentIndex) (state.currentIndex + 1) % size else pick
        }
        return when {
            state.currentIndex + 1 < size -> state.currentIndex + 1
            manual || state.repeatMode == 1 -> 0
            else -> -1
        }
    }

    private fun extractPalette(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(getApplication())
                    .data(url)
                    .allowHardware(false)
                    .size(96)
                    .build()
                val res = imageLoader.execute(req)
                val bmp = (res as? SuccessResult)?.drawable?.let { (it as? BitmapDrawable)?.bitmap }
                if (bmp != null) {
                    val pal = Palette.from(bmp).generate()
                    val primary = pal.getVibrantColor(pal.getDominantColor(0xFF4F5D95.toInt()))
                    val secondary = pal.getDarkVibrantColor(pal.getMutedColor(0xFF1D233B.toInt()))
                    val tertiary = pal.getDarkMutedColor(0xFF181629.toInt())
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                accentColor = primary,
                                accentSecondary = secondary,
                                accentTertiary = tertiary
                            )
                        }
                    }
                }
            }
        }
    }

    private fun showBanner(msg: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = msg) }
        bannerJob = viewModelScope.launch {
            delay(3200)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    private fun prefs() =
        getApplication<Application>().getSharedPreferences("wav_prefs_v1", Context.MODE_PRIVATE)

    private fun saveRecentTrack(track: Track) {
        val updated = (listOf(track) + _uiState.value.recentTracks.filterNot { it.id == track.id }).take(30)
        _uiState.update { it.copy(recentTracks = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            val arr = JSONArray()
            updated.forEach { t ->
                arr.put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("album", t.album)
                    put("durationText", t.durationText)
                    put("thumbnailUrl", t.thumbnailUrl)
                })
            }
            prefs().edit().putString("recent_tracks", arr.toString()).apply()
        }
    }

    private fun loadRecentTracks(): List<Track> {
        val raw = prefs().getString("recent_tracks", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val title = o.optString("title")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        add(
                            Track(
                                id = id,
                                title = title,
                                artist = o.optString("artist", "Unknown Artist"),
                                album = o.optString("album", ""),
                                durationText = o.optString("durationText", ""),
                                thumbnailUrl = o.optString("thumbnailUrl", "")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun onCleared() {
        YtWebViewEngine.eventListener = null
        PlaybackBridge.onPlayPauseRequested = null
        PlaybackBridge.onNextRequested = null
        PlaybackBridge.onPrevRequested = null
        PlaybackBridge.onSeekRequested = null
        controller?.release()
        controller = null
        super.onCleared()
    }
}
