package com.wav.android.ui

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.wav.android.data.AppTab
import com.wav.android.data.HomeShelf
import com.wav.android.data.LyricLine
import com.wav.android.data.Track
import com.wav.android.playback.YtWebViewEngine
import com.wav.android.viewmodel.PlayerUiState
import com.wav.android.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

internal val ObsidianBg = Color(0xFF07070B)
internal val GlassCard = Color(0x16FFFFFF)
internal val GlassBorder = Color(0x24FFFFFF)
internal val EmeraldGlow = Color(0xFF6EE7B7)
private val HeartRed = Color(0xFFFB7185)

private enum class PlayerStage { SONG, LYRICS, QUEUE }

@Composable
internal fun Modifier.tactileClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactileScale"
    )
    val view = LocalView.current
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (haptic) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            onClick()
        }
}

@Composable
private fun rememberShimmerBrush(): Brush {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val shift by infinite.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    return Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.05f)
        ),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 300f)
    )
}

@Composable
private fun rememberSmoothPositionState(
    trackId: String,
    positionMs: Long,
    positionUpdatedAtMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean
): State<Long> {
    val state = remember(trackId) { mutableLongStateOf(positionMs) }

    LaunchedEffect(trackId, positionMs, positionUpdatedAtMs, isPlaying, isBuffering) {
        val cur = state.longValue
        val basePos = if (isPlaying && positionMs in (cur - 160L)..cur) cur else positionMs
        state.longValue = basePos
        if (!isPlaying || isBuffering) return@LaunchedEffect

        val anchorElapsed = if (positionUpdatedAtMs > 0L) positionUpdatedAtMs else SystemClock.elapsedRealtime()
        while (true) {
            withFrameNanos {
                val delta = (SystemClock.elapsedRealtime() - anchorElapsed).coerceIn(0L, 1200L)
                val next = basePos + delta
                state.longValue = if (durationMs > 0L) next.coerceAtMost(durationMs) else next
            }
        }
    }
    return state
}

@Composable
fun WavRootScreen(viewModel: PlayerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val primaryColor by animateColorAsState(
        targetValue = Color(state.accentColor),
        animationSpec = tween(750),
        label = "primaryColor"
    )
    val secondaryColor by animateColorAsState(
        targetValue = Color(state.accentSecondary),
        animationSpec = tween(750),
        label = "secondaryColor"
    )
    val tertiaryColor by animateColorAsState(
        targetValue = Color(state.accentTertiary),
        animationSpec = tween(750),
        label = "tertiaryColor"
    )

    val likedIds = remember(state.likedTracks) { state.likedTracks.mapTo(HashSet()) { it.id } }

    // Passed as State<Long> so root never recomposes at 60fps
    val smoothPositionState = rememberSmoothPositionState(
        trackId = state.currentTrack?.id.orEmpty(),
        positionMs = state.positionMs,
        positionUpdatedAtMs = state.positionUpdatedAtMs,
        durationMs = state.durationMs,
        isPlaying = state.isPlaying,
        isBuffering = state.isBuffering
    )

    val sheetOpen = state.playerExpanded && state.currentTrack != null

    BackHandler(enabled = state.showAudioLab || state.playerExpanded) {
        when {
            state.showAudioLab -> viewModel.setShowAudioLab(false)
            state.showLyrics || state.showQueue -> viewModel.setSheetStage(lyrics = false, queue = false)
            else -> viewModel.setPlayerExpanded(false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Real 320x200dp YouTube watch engine hidden cleanly behind opaque shield
        AndroidView(
            factory = { ctx -> YtWebViewEngine.getOrCreateWebView(ctx.applicationContext) },
            modifier = Modifier.size(width = 320.dp, height = 200.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .background(
                    Brush.verticalGradient(
                        0.0f to primaryColor.copy(alpha = 0.32f),
                        0.45f to secondaryColor.copy(alpha = 0.24f),
                        1.0f to ObsidianBg
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Brand Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.22f),
                                            Color.White.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Wav",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Wav",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .tactileClick(pressedScale = 0.88f) { viewModel.setShowAudioLab(true) }
                                .clip(CircleShape)
                                .background(
                                    if (state.isAudioLabActive) EmeraldGlow.copy(alpha = 0.18f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    1.dp,
                                    if (state.isAudioLabActive) EmeraldGlow.copy(alpha = 0.55f) else GlassBorder,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Audio Lab",
                                tint = if (state.isAudioLabActive) EmeraldGlow else Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "tabBadge"
                        ) { tab ->
                            Text(
                                text = when (tab) {
                                    AppTab.HOME -> "For You"
                                    AppTab.SEARCH -> "YT Music"
                                    AppTab.LIBRARY -> "Library"
                                    AppTab.WRAPPED -> "Wrapped"
                                },
                                color = Color.White.copy(alpha = 0.74f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    }
                }

                // Smooth Directional Tab Switcher
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                                    if (forward) it / 10 else -it / 10
                                }
                            val exit = fadeOut(tween(160, easing = FastOutSlowInEasing))
                            enter togetherWith exit
                        },
                        label = "mainTabTransition"
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeTabContent(
                                shelves = state.homeShelves,
                                loading = state.loadingHome,
                                currentTrackId = state.currentTrack?.id,
                                onTrackClick = { viewModel.playTrackWithRadio(it) },
                                onRetry = { viewModel.loadHome() }
                            )
                            AppTab.SEARCH -> SearchTabContent(
                                query = state.searchQuery,
                                results = state.searchResults,
                                loading = state.loadingSearch,
                                currentTrackId = state.currentTrack?.id,
                                isPlaying = state.isPlaying,
                                likedIds = likedIds,
                                onQueryChange = { viewModel.onSearchQueryChanged(it) },
                                onSearch = { viewModel.performSearch() },
                                onTrackClick = { viewModel.playTrackWithRadio(it) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onAddToPlaylist = { viewModel.openPlaylistPicker(it) }
                            )
                            AppTab.LIBRARY -> LibraryHubScreen(
                                likedTracks = state.likedTracks,
                                playlists = state.playlists,
                                localTracks = state.localTracks,
                                loadingLocalTracks = state.loadingLocalTracks,
                                localPermissionGranted = state.localPermissionGranted,
                                recentTracks = state.recentTracks,
                                currentTrackId = state.currentTrack?.id,
                                isPlaying = state.isPlaying,
                                onPlayList = { list, idx, shuf -> viewModel.playFromList(list, idx, shuf) },
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onRemoveFromPlaylist = { plId, tId -> viewModel.removeTrackFromPlaylist(plId, tId) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onOpenPlaylistPicker = { viewModel.openPlaylistPicker(it) },
                                onLocalPermissionResult = { viewModel.onLocalPermissionResult(it) },
                                onRescanLocal = { viewModel.scanDeviceMusic() }
                            )
                            AppTab.WRAPPED -> WrappedScreen(
                                data = state.wrapped,
                                onReplayTrack = { viewModel.replayTrackStat(it) },
                                onReset = { viewModel.resetWrappedStats() }
                            )
                        }
                    }
                }

                // Floating Glass Mini-Player
                AnimatedVisibility(
                    visible = state.currentTrack != null,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(160)) + shrinkVertically()
                ) {
                    state.currentTrack?.let { track ->
                        MiniPlayerBar(
                            track = track,
                            accentColor = primaryColor,
                            isPlaying = state.isPlaying,
                            isBuffering = state.isBuffering,
                            positionState = smoothPositionState,
                            durationMs = state.durationMs,
                            onExpand = { viewModel.setPlayerExpanded(true) },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.playNext() }
                        )
                    }
                }

                // Floating Glass Bottom Navigation Dock (4 Tabs)
                WavBottomDock(
                    activeTab = state.activeTab,
                    onSelect = { viewModel.setTab(it) }
                )
            }
        }

        // Full-Screen Liquid Glass Now Playing Sheet
        AnimatedVisibility(
            visible = sheetOpen,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(240, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(160))
        ) {
            NowPlayingSheet(
                state = state,
                isLiked = state.currentTrack?.id?.let { it in likedIds } == true,
                positionState = smoothPositionState,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                tertiaryColor = tertiaryColor,
                onCollapse = { viewModel.setPlayerExpanded(false) },
                onTogglePlay = { viewModel.togglePlayPause() },
                onNext = { viewModel.playNext() },
                onPrev = { viewModel.playPrevious() },
                onSeek = { viewModel.seekTo(it) },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onToggleLike = { state.currentTrack?.let { viewModel.toggleLike(it) } },
                onOpenPlaylistPicker = { state.currentTrack?.let { viewModel.openPlaylistPicker(it) } },
                onOpenAudioLab = { viewModel.setShowAudioLab(true) },
                onSelectStage = { lyrics, queue -> viewModel.setSheetStage(lyrics, queue) },
                onJumpQueue = { viewModel.jumpToQueueIndex(it) },
                onNudgeLyricsOffset = { viewModel.nudgeLyricsOffset(it) },
                onResetLyricsOffset = { viewModel.resetLyricsOffset() }
            )
        }

        // Audio Lab & Sleep Timer Overlay
        AnimatedVisibility(
            visible = state.showAudioLab,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(280, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(160))
        ) {
            AudioLabOverlay(
                settings = state.audioLab,
                isLocalTrack = state.currentTrack?.isLocal == true,
                sleepRemainingSec = state.sleepRemainingSec,
                sleepAfterTrack = state.sleepAfterCurrentTrack,
                onClose = { viewModel.setShowAudioLab(false) },
                onApplyPreset = { viewModel.applyAudioPreset(it) },
                onUpdateSettings = { viewModel.updateAudioLab(it) },
                onSetSleepTimer = { viewModel.setSleepTimerMinutes(it) }
            )
        }

        // Add-to-Playlist Modal Dialog
        state.playlistPickerTrack?.let { pickerTrack ->
            AddToPlaylistDialog(
                track = pickerTrack,
                playlists = state.playlists,
                onDismiss = { viewModel.closePlaylistPicker() },
                onTogglePlaylist = { plId -> viewModel.toggleTrackInPlaylist(plId, pickerTrack) },
                onCreateAndAdd = { name -> viewModel.createPlaylist(name, initialTrack = pickerTrack) }
            )
        }

        // Toast / Status Banner
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 160.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xEB13131B))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = state.statusBanner.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun HomeSkeleton() {
    val shimmer = rememberShimmerBrush()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
        userScrollEnabled = false
    ) {
        items(3) {
            Column {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .width(136.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmer)
                )
                Spacer(Modifier.height(14.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    userScrollEnabled = false
                ) {
                    items(3) {
                        Column(modifier = Modifier.width(152.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(shimmer)
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(13.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shimmer)
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(78.dp)
                                    .height(11.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shimmer)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSkeleton() {
    val shimmer = rememberShimmerBrush()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false
    ) {
        items(7) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(shimmer)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(13.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.42f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    shelves: List<HomeShelf>,
    loading: Boolean,
    currentTrackId: String?,
    onTrackClick: (Track) -> Unit,
    onRetry: () -> Unit
) {
    if (loading && shelves.isEmpty()) {
        HomeSkeleton()
        return
    }

    if (shelves.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Could not load feed", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .tactileClick { onRetry() }
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                ) {
                    Text("Retry", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        items(shelves, key = { it.title }) { shelf ->
            Column {
                Text(
                    text = shelf.title,
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(shelf.tracks, key = { "${shelf.title}_${it.id}" }) { track ->
                        val isCurrent = track.id == currentTrackId
                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .tactileClick(pressedScale = 0.94f) { onTrackClick(track) }
                        ) {
                            Box {
                                AsyncImage(
                                    model = track.thumbnailUrl,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(152.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(GlassCard)
                                        .border(
                                            width = if (isCurrent) 1.5.dp else 1.dp,
                                            color = if (isCurrent) EmeraldGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(22.dp)
                                        )
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xD90A0A10))
                                            .border(1.dp, EmeraldGlow.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = EmeraldGlow,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(
                                text = track.title,
                                color = if (isCurrent) EmeraldGlow else Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = track.artist,
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTabContent(
    query: String,
    results: List<Track>,
    loading: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    "Search songs, artists on YT Music...",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Rounded.Clear,
                            contentDescription = "Clear",
                            tint = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                keyboard?.hide()
                onSearch()
            }),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color.White.copy(alpha = 0.10f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
                focusedBorderColor = Color.White.copy(alpha = 0.35f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                cursorColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        )

        when {
            loading -> SearchSkeleton()
            results.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (query.isBlank()) "Type a song name and hit Search" else "No songs found",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(results, key = { it.id }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isLiked = track.id in likedIds,
                            onToggleLike = { onToggleLike(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onClick = { onTrackClick(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackRowItem(
    track: Track,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    isLiked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClick(pressedScale = 0.975f) { onClick() }
            .clip(RoundedCornerShape(18.dp))
            .background(if (isCurrent) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = 1.dp,
                color = if (isCurrent) EmeraldGlow.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(GlassCard),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(22.dp)
            )
            if (track.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) EmeraldGlow else Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (track.formatBadge.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(EmeraldGlow.copy(alpha = 0.18f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = track.formatBadge,
                            color = EmeraldGlow,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    text = track.artist,
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isPlaying) {
            LiveMiniBars(color = EmeraldGlow, modifier = Modifier.padding(horizontal = 6.dp))
        } else if (track.durationText.isNotBlank() && onToggleLike == null && onAddToPlaylist == null) {
            Text(
                text = track.durationText,
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 8.dp, end = 4.dp)
            )
        }

        if (onToggleLike != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .tactileClick(pressedScale = 0.84f) { onToggleLike() }
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) HeartRed else Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (onAddToPlaylist != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .tactileClick(pressedScale = 0.84f) { onAddToPlaylist() }
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistAdd,
                    contentDescription = "Add to Playlist",
                    tint = Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun LiveMiniBars(color: Color, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "eq")
    val b1 by inf.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1"
    )
    val b2 by inf.animateFloat(
        initialValue = 1f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "b2"
    )
    val b3 by inf.animateFloat(
        initialValue = 0.4f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(490), RepeatMode.Reverse), label = "b3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(b1, b2, b3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun MiniPlayerProgressHairline(
    positionState: State<Long>,
    durationMs: Long
) {
    val pos = positionState.value
    val progress = if (durationMs > 0L) (pos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(Color.White.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.White.copy(alpha = 0.7f), Color.White)
                    )
                )
        )
    }
}

@Composable
private fun MiniPlayerBar(
    track: Track,
    accentColor: Color,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionState: State<Long>,
    durationMs: Long,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .tactileClick(pressedScale = 0.98f) { onExpand() }
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xEE151520))
            .background(
                Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.30f), Color.Transparent)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = track,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                modifier = Modifier.weight(1f),
                label = "miniTrackSwap"
            ) { t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = t.thumbnailUrl,
                        contentDescription = t.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(GlassCard)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t.title,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = t.artist,
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isBuffering) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .size(20.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .tactileClick(pressedScale = 0.86f) { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.72f, animationSpec = tween(150)) + fadeIn(tween(130))) togetherWith
                                (scaleOut(targetScale = 0.72f, animationSpec = tween(110)) + fadeOut(tween(110)))
                        },
                        label = "miniPlayMorph"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .tactileClick(pressedScale = 0.86f) { onNext() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        MiniPlayerProgressHairline(positionState = positionState, durationMs = durationMs)
    }
}

@Composable
private fun WavBottomDock(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xD911111A))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val items = listOf(
            Triple(AppTab.HOME, "Home", Icons.Rounded.Home),
            Triple(AppTab.SEARCH, "Search", Icons.Rounded.Search),
            Triple(AppTab.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
            Triple(AppTab.WRAPPED, "Wrapped", Icons.Rounded.BarChart)
        )
        items.forEach { (tab, label, icon) ->
            val selected = activeTab == tab
            val pillBg by animateColorAsState(
                targetValue = if (selected) Color.White.copy(alpha = 0.15f) else Color.Transparent,
                animationSpec = tween(200),
                label = "dockPillBg"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                animationSpec = tween(200),
                label = "dockTint"
            )

            Row(
                modifier = Modifier
                    .tactileClick(pressedScale = 0.93f) { onSelect(tab) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(pillBg)
                    .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                AnimatedVisibility(
                    visible = selected,
                    enter = fadeIn(tween(160)) + expandHorizontally(tween(200)),
                    exit = fadeOut(tween(110)) + shrinkHorizontally(tween(150))
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingSheet(
    state: PlayerUiState,
    isLiked: Boolean,
    positionState: State<Long>,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenPlaylistPicker: () -> Unit,
    onOpenAudioLab: () -> Unit,
    onSelectStage: (lyrics: Boolean, queue: Boolean) -> Unit,
    onJumpQueue: (Int) -> Unit,
    onNudgeLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit
) {
    val track = state.currentTrack ?: return
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val stage = when {
        state.showLyrics -> PlayerStage.LYRICS
        state.showQueue -> PlayerStage.QUEUE
        else -> PlayerStage.SONG
    }
    val inSideStage = stage != PlayerStage.SONG

    val sheetDragY = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(1600f) }
    val artDragX = remember { Animatable(0f) }

    val artPlayScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessLow
        ),
        label = "artPlayScale"
    )

    fun finishVerticalDismiss() {
        if (sheetDragY.value > 220f) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            scope.launch {
                sheetDragY.animateTo(
                    targetValue = sheetHeightPx,
                    animationSpec = tween(180, easing = FastOutSlowInEasing)
                )
                onCollapse()
            }
        } else {
            scope.launch {
                sheetDragY.animateTo(
                    0f,
                    spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(800f) }
            .graphicsLayer { translationY = sheetDragY.value }
            .background(ObsidianBg)
            .background(
                Brush.verticalGradient(
                    0.0f to primaryColor.copy(alpha = 0.56f),
                    0.46f to secondaryColor.copy(alpha = 0.62f),
                    0.82f to tertiaryColor.copy(alpha = 0.45f),
                    1.0f to Color(0xFF06060A)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Draggable Top Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { finishVerticalDismiss() },
                            onDragCancel = { finishVerticalDismiss() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    sheetDragY.snapTo((sheetDragY.value + dragAmount).coerceAtLeast(0f))
                                }
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 10.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.30f))
                        .tactileClick { onCollapse() }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .tactileClick(pressedScale = 0.86f) { onCollapse() }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    SlidingStageSwitcher(
                        stage = stage,
                        onSelect = { next ->
                            when (next) {
                                PlayerStage.SONG -> onSelectStage(false, false)
                                PlayerStage.LYRICS -> onSelectStage(true, false)
                                PlayerStage.QUEUE -> onSelectStage(false, true)
                            }
                        }
                    )

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .tactileClick(pressedScale = 0.86f) { onOpenAudioLab() }
                            .clip(CircleShape)
                            .background(
                                if (state.isAudioLabActive) EmeraldGlow.copy(alpha = 0.20f)
                                else Color.White.copy(alpha = 0.10f)
                            )
                            .border(
                                1.dp,
                                if (state.isAudioLabActive) EmeraldGlow.copy(alpha = 0.55f)
                                else Color.White.copy(alpha = 0.16f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Audio Lab",
                            tint = if (state.isAudioLabActive) EmeraldGlow else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = inSideStage,
                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(170))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = track.thumbnailUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassCard)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .tactileClick(pressedScale = 0.82f) { onToggleLike() }
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (isLiked) HeartRed else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Center Stage: Artwork OR Lyrics OR Queue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        val enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) {
                                if (forward) it / 8 else -it / 8
                            }
                        val exit = fadeOut(tween(160, easing = FastOutSlowInEasing))
                        enter togetherWith exit
                    },
                    label = "sheetStageTransition"
                ) { activeStage ->
                    when (activeStage) {
                        PlayerStage.LYRICS -> LyricsStage(
                            state = state,
                            positionState = positionState,
                            onSeek = onSeek,
                            onNudgeOffset = onNudgeLyricsOffset,
                            onResetOffset = onResetLyricsOffset
                        )
                        PlayerStage.QUEUE -> QueueStage(state = state, onJump = onJumpQueue)
                        PlayerStage.SONG -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(track.id) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                val x = artDragX.value
                                                if (x < -150f) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onNext()
                                                } else if (x > 150f) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onPrev()
                                                }
                                                scope.launch {
                                                    artDragX.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
                                                    )
                                                }
                                            },
                                            onDragCancel = {
                                                scope.launch { artDragX.animateTo(0f, spring()) }
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                change.consume()
                                                scope.launch {
                                                    artDragX.snapTo((artDragX.value + dragAmount).coerceIn(-340f, 340f))
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = track,
                                    transitionSpec = {
                                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.93f, animationSpec = tween(260))) togetherWith
                                            fadeOut(tween(170))
                                    },
                                    label = "artworkMorph"
                                ) { t ->
                                    AsyncImage(
                                        model = t.thumbnailUrl,
                                        contentDescription = t.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth(0.90f)
                                            .aspectRatio(1f)
                                            .graphicsLayer {
                                                translationX = artDragX.value * 0.50f
                                                rotationZ = (artDragX.value / 48f).coerceIn(-6f, 6f)
                                                val s = artPlayScale * (1f - (abs(artDragX.value) / 2600f).coerceAtMost(0.07f))
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .clip(RoundedCornerShape(28.dp))
                                            .background(GlassCard)
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full Track Title + Artist + Like & Playlist+ Actions
            AnimatedVisibility(
                visible = !inSideStage,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = track,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        modifier = Modifier.weight(1f),
                        label = "titleMorph"
                    ) { t ->
                        Column {
                            Text(
                                text = t.title,
                                color = Color.White,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = t.artist,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .tactileClick(pressedScale = 0.80f) { onToggleLike() }
                            .clip(CircleShape)
                            .background(if (isLiked) HeartRed.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                if (isLiked) HeartRed.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) HeartRed else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .tactileClick(pressedScale = 0.84f) { onOpenPlaylistPicker() }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = "Add to Playlist",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Scoped Smooth Pill Seekbar
            WavSeekBar(
                positionState = positionState,
                durationMs = state.durationMs,
                onSeek = onSeek
            )

            Spacer(Modifier.height(10.dp))

            // Tactile Playback Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shuffleDotScale by animateFloatAsState(
                    targetValue = if (state.shuffleEnabled) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "shuffleDot"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.86f) { onToggleShuffle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.shuffleEnabled) EmeraldGlow else Color.White.copy(alpha = 0.52f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .scale(shuffleDotScale)
                            .clip(CircleShape)
                            .background(EmeraldGlow)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .tactileClick(pressedScale = 0.86f) { onPrev() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .tactileClick(pressedScale = 0.89f) { onTogglePlay() }
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            strokeWidth = 2.6.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        AnimatedContent(
                            targetState = state.isPlaying,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.68f, animationSpec = tween(150)) + fadeIn(tween(140))) togetherWith
                                    (scaleOut(targetScale = 0.68f, animationSpec = tween(110)) + fadeOut(tween(110)))
                            },
                            label = "heroPlayMorph"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .tactileClick(pressedScale = 0.86f) { onNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                val repeatDotScale by animateFloatAsState(
                    targetValue = if (state.repeatMode != 0) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "repeatDot"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.86f) { onCycleRepeat() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode != 0) EmeraldGlow else Color.White.copy(alpha = 0.52f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .scale(repeatDotScale)
                            .clip(CircleShape)
                            .background(EmeraldGlow)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidingStageSwitcher(
    stage: PlayerStage,
    onSelect: (PlayerStage) -> Unit
) {
    val stages = listOf(
        PlayerStage.SONG to "Song",
        PlayerStage.LYRICS to "Lyrics",
        PlayerStage.QUEUE to "Queue"
    )
    BoxWithConstraints(
        modifier = Modifier
            .width(216.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / 3f
        val pillOffset by animateDpAsState(
            targetValue = segWidth * stage.ordinal,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
            label = "stagePillOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(segWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Color.White)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            stages.forEach { (itemStage, label) ->
                val active = itemStage == stage
                val textColor by animateColorAsState(
                    targetValue = if (active) Color.Black else Color.White.copy(alpha = 0.72f),
                    animationSpec = tween(180),
                    label = "segText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .tactileClick(pressedScale = 0.94f) { onSelect(itemStage) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WavSeekBar(
    positionState: State<Long>,
    durationMs: Long,
    onSeek: (Long) -> Unit
) {
    val maxMs = durationMs.coerceAtLeast(1_000L)
    var dragging by remember { mutableStateOf(false) }
    var dragPosMs by remember { mutableLongStateOf(0L) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    val displayMs = if (dragging) dragPosMs else positionState.value
    val fraction = (displayMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (dragging) 9.dp else 5.dp,
        animationSpec = tween(140),
        label = "seekHeight"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(maxMs) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragging = true
                        var curX = down.position.x.coerceIn(0f, barWidthPx)
                        dragPosMs = ((curX / barWidthPx) * maxMs).toLong()
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                onSeek(dragPosMs)
                                dragging = false
                                break
                            }
                            curX = ch.position.x.coerceIn(0f, barWidthPx)
                            dragPosMs = ((curX / barWidthPx) * maxMs).toLong()
                            ch.consume()
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.20f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = 0.82f), Color.White)
                            )
                        )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatMs(displayMs),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = formatMs(durationMs),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LyricsStage(
    state: PlayerUiState,
    positionState: State<Long>,
    onSeek: (Long) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit
) {
    val lyrics = state.lyrics
    if (state.loadingLyrics) {
        val shimmer = rememberShimmerBrush()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 60.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            listOf(0.75f, 0.92f, 0.62f, 0.85f, 0.55f).forEach { w ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(w)
                        .height(22.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(shimmer)
                )
            }
        }
        return
    }
    if (lyrics == null || lyrics.lines.isEmpty()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.30f),
                modifier = Modifier.size(38.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Lyrics not available for this track",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val activeIdx by remember(lyrics, state.lyricsOffsetMs) {
        derivedStateOf {
            if (!lyrics.isSynced) -1
            else {
                val eff = positionState.value + state.lyricsOffsetMs
                lyrics.lines.indexOfLast { it.timeMs <= eff + 100L }
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem(index = activeIdx, scrollOffset = 0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.10f to Color.Black,
                            0.85f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 80.dp, bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                itemsIndexed(lyrics.lines) { idx, line ->
                    KineticLyricRow(
                        line = line,
                        isSynced = lyrics.isSynced,
                        isActive = idx == activeIdx,
                        isPast = activeIdx >= 0 && idx < activeIdx,
                        positionState = positionState,
                        lyricsOffsetMs = state.lyricsOffsetMs,
                        onTap = {
                            if (lyrics.isSynced) {
                                onSeek((line.timeMs - state.lyricsOffsetMs).coerceAtLeast(0L))
                            }
                        }
                    )
                }
            }
        }

        if (lyrics.isSynced) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lyrics.source,
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.84f) { onNudgeOffset(-250L) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = "Earlier",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    val secOffset = state.lyricsOffsetMs / 1000.0
                    Text(
                        text = if (state.lyricsOffsetMs == 0L) "Sync" else "%+.2fs".format(secOffset),
                        color = if (state.lyricsOffsetMs == 0L) Color.White.copy(alpha = 0.72f) else EmeraldGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .tactileClick(pressedScale = 0.90f) { onResetOffset() }
                            .padding(horizontal = 4.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.84f) { onNudgeOffset(250L) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Later",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KineticLyricRow(
    line: LyricLine,
    isSynced: Boolean,
    isActive: Boolean,
    isPast: Boolean,
    positionState: State<Long>,
    lyricsOffsetMs: Long,
    onTap: () -> Unit
) {
    val rowScale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 0.94f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "lyricScale"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = when {
            !isSynced -> 0.86f
            isActive -> 1f
            isPast -> 0.36f
            else -> 0.28f
        },
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "lyricAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
                alpha = if (isSynced && isActive && line.words.isNotEmpty()) 1f else rowAlpha
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = isSynced) { onTap() }
            .padding(vertical = 2.dp)
    ) {
        if (isSynced && isActive && line.words.isNotEmpty()) {
            val effMs = positionState.value + lyricsOffsetMs
            val styled = buildAnnotatedString {
                line.words.forEachIndexed { idx, w ->
                    if (idx > 0) append(" ")
                    val span = (w.endMs - w.startMs).coerceAtLeast(1L).toFloat()
                    val t = ((effMs - w.startMs).toFloat() / span).coerceIn(0f, 1f)
                    val eased = t * t * (3f - 2f * t)
                    val a = 0.34f + 0.66f * eased
                    withStyle(SpanStyle(color = Color.White.copy(alpha = a))) {
                        append(w.text)
                    }
                }
            }
            Text(
                text = styled,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 31.sp
            )
        } else {
            Text(
                text = line.text,
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 31.sp
            )
        }
    }
}

@Composable
private fun QueueStage(
    state: PlayerUiState,
    onJump: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        itemsIndexed(state.queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = idx == state.currentIndex,
                isPlaying = state.isPlaying && idx == state.currentIndex,
                onClick = { onJump(idx) }
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
