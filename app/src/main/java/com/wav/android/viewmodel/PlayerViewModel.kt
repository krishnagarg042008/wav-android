package com.wav.android.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.BitmapDrawable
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
import com.wav.android.data.ParsedLyrics
import com.wav.android.data.Track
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
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0, // 0=off, 1=all, 2=one
    val playerExpanded: Boolean = false,
    val showLyrics: Boolean = false,
    val showQueue: Boolean = false,
    val lyrics: ParsedLyrics? = null,
    val loadingLyrics: Boolean = false,
    val accentColor: Int = 0xFF3A4B7C.toInt(),
    val accentSecondary: Int = 0xFF1A1E2E.toInt(),
    val recentTracks: List<Track> = emptyList(),
    val statusBanner: String? = null
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlayerUiState(recentTracks = loadRecentTracks()))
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

    private fun handleYtEvent(ev: YtEngineEvent) {
        when (ev) {
            is YtEngineEvent.Ready -> {
                _uiState.value.currentTrack?.let { cur ->
                    if (_uiState.value.isBuffering) {
                        YtWebViewEngine.load(cur.id)
                    }
                }
            }
            is YtEngineEvent.ApiError -> {
                _uiState.update { it.copy(isBuffering = false, isPlaying = false) }
                showBanner("YouTube player offline — check internet & tap Play")
                publishSessionNow()
            }
            is YtEngineEvent.State -> {
                when (ev.code) {
                    1 -> { // PLAYING
                        errSkipJob?.cancel()
                        consecutiveErrors = 0
                        _uiState.update { it.copy(isBuffering = false, isPlaying = true) }
                        publishSessionNow()
                    }
                    3 -> { // BUFFERING
                        _uiState.update { it.copy(isBuffering = true) }
                        publishSessionNow()
                    }
                    2 -> { // PAUSED
                        _uiState.update { it.copy(isBuffering = false, isPlaying = false) }
                        publishSessionNow()
                    }
                    0 -> { // ENDED
                        _uiState.update { it.copy(isBuffering = false) }
                        val now = System.currentTimeMillis()
                        if (now - lastAdvanceAtMs > 1500L) {
                            lastAdvanceAtMs = now
                            handleTrackEnded()
                        }
                    }
                }
            }
            is YtEngineEvent.Progress -> {
                _uiState.update {
                    it.copy(
                        positionMs = ev.positionMs,
                        durationMs = if (ev.durationMs > 0L) ev.durationMs else it.durationMs
                    )
                }
                val now = System.currentTimeMillis()
                if (now - lastSessionSyncMs >= 4000L) {
                    lastSessionSyncMs = now
                    publishSessionNow()
                }
            }
            is YtEngineEvent.Error -> {
                consecutiveErrors += 1
                _uiState.update { it.copy(isBuffering = false, isPlaying = false) }
                publishSessionNow()
                errSkipJob?.cancel()
                if (consecutiveErrors >= 3) {
                    showBanner("Track restricted (YT ${ev.code}) — try another version")
                } else {
                    showBanner("Track restricted (YT ${ev.code}) — skipping to next...")
                    errSkipJob = viewModelScope.launch {
                        delay(900)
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

    fun toggleLyrics() {
        _uiState.update { it.copy(showLyrics = !it.showLyrics, showQueue = false) }
    }

    fun toggleQueue() {
        _uiState.update { it.copy(showQueue = !it.showQueue, showLyrics = false) }
    }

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

    fun playFromList(tracks: List<Track>, index: Int) {
        val target = tracks.getOrNull(index) ?: return
        consecutiveErrors = 0
        _uiState.update {
            it.copy(
                queue = tracks,
                currentIndex = index,
                playerExpanded = true
            )
        }
        startTrackAtIndex(index, target)
    }

    fun jumpToQueueIndex(index: Int) {
        val target = _uiState.value.queue.getOrNull(index) ?: return
        consecutiveErrors = 0
        _uiState.update { it.copy(currentIndex = index) }
        startTrackAtIndex(index, target)
    }

    private fun startTrackAtIndex(index: Int, track: Track) {
        errSkipJob?.cancel()
        saveRecentTrack(track)
        extractPalette(track.thumbnailUrl)

        _uiState.update {
            it.copy(
                currentIndex = index,
                isBuffering = true,
                positionMs = 0L,
                durationMs = 0L,
                lyrics = null,
                loadingLyrics = true
            )
        }
        publishSessionNow()

        YtWebViewEngine.load(track.id)

        viewModelScope.launch {
            val lyr = YtMusicRepository.fetchLyrics(track.title, track.artist)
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
            _uiState.update { it.copy(isPlaying = false) }
            publishSessionNow()
        } else {
            YtWebViewEngine.play()
        }
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceAtLeast(0L)
        YtWebViewEngine.seekToMs(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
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
                    val primary = pal.getVibrantColor(pal.getDominantColor(0xFF3A4B7C.toInt()))
                    val secondary = pal.getDarkMutedColor(0xFF141724.toInt())
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(accentColor = primary, accentSecondary = secondary) }
                    }
                }
            }
        }
    }

    private fun showBanner(msg: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = msg) }
        bannerJob = viewModelScope.launch {
            delay(3800)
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
