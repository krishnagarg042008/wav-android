package com.wav.android.ui

import android.content.pm.ActivityInfo
import android.content.res.Configuration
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

internal val ObsidianBg = Color(0xFF06060A)
internal val GlassCard = Color(0x16FFFFFF)
internal val GlassBorder = Color(0x22FFFFFF)
internal val GlassTopBorder = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f))
)
internal val EmeraldGlow = Color(0xFF6EE7B7)
internal val HeartRed = Color(0xFFFB7185)

private enum class PlayerStage { SONG, LYRICS, QUEUE }

private val HOME_MOODS = listOf("All", "Punjabi", "Romantic", "Late Night", "Chill", "Party")

private data class BrowseCategory(
    val title: String,
    val subtitle: String,
    val query: String,
    val c1: Color,
    val c2: Color
)

private val BROWSE_CATEGORIES = listOf(
    BrowseCategory("Punjabi Heat", "Karan Aujla · Diljit", "punjabi hits karan aujla diljit dosanjh", Color(0xFF7C2D12), Color(0xFF1E1118)),
    BrowseCategory("Bollywood Love", "Arijit · Pritam", "arijit singh romantic bollywood hits", Color(0xFF831843), Color(0xFF191224)),
    BrowseCategory("Late Night", "Slowed · Lo-Fi", "hindi lofi chill night drive songs", Color(0xFF1E3A8A), Color(0xFF0F1326)),
    BrowseCategory("Desi Hip-Hop", "Honey Singh · Seedhe Maut", "indian hip hop rap hits honey singh divine", Color(0xFF4C1D95), Color(0xFF141122)),
    BrowseCategory("Indie India", "Anuv Jain · Prateek", "indie hindi acoustic anuv jain prateek kuhad", Color(0xFF065F46), Color(0xFF0D1D1C)),
    BrowseCategory("90s Classics", "Kumar Sanu · Udit", "90s evergreen bollywood hits kumar sanu", Color(0xFF78350F), Color(0xFF1A1412))
)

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
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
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
            if (haptic) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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

private fun timeGreeting(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..21 -> "Good Evening"
        else -> "Late Night"
    }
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

    // Scoped State<Long> — never read .value in root so 60fps progress never recomposes main UI
    val smoothPositionState = rememberSmoothPositionState(
        trackId = state.currentTrack?.id.orEmpty(),
        positionMs = state.positionMs,
        positionUpdatedAtMs = state.positionUpdatedAtMs,
        durationMs = state.durationMs,
        isPlaying = state.isPlaying,
        isBuffering = state.isBuffering
    )

    val sheetOpen = state.playerExpanded && state.currentTrack != null
    val floatingBottomPadding = if (state.currentTrack != null) 168.dp else 96.dp

    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var manualStandBy by remember { mutableStateOf(false) }
    var dismissedAutoStandBy by remember { mutableStateOf(false) }

    LaunchedEffect(isLandscape) {
        if (!isLandscape) dismissedAutoStandBy = false
    }

    DisposableEffect(manualStandBy) {
        val act = context.findActivity()
        if (manualStandBy) {
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            if (manualStandBy) {
                act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val standByVisible = state.currentTrack != null &&
        !state.showAudioLab &&
        (manualStandBy || (isLandscape && !dismissedAutoStandBy))

    fun exitStandBy() {
        manualStandBy = false
        if (isLandscape) dismissedAutoStandBy = true
    }

    BackHandler(enabled = standByVisible || state.showAudioLab || state.playerExpanded) {
        when {
            standByVisible -> exitStandBy()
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
        // Real 320x200dp YouTube watch engine cleanly behind full opaque shield
        AndroidView(
            factory = { ctx -> YtWebViewEngine.getOrCreateWebView(ctx.applicationContext) },
            modifier = Modifier.size(width = 320.dp, height = 200.dp)
        )

        // Opaque Full-Screen Glass Canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            // Subtle static blurred artwork ambience at top of home/library
            val artUrl = state.currentTrack?.thumbnailUrl.orEmpty()
            if (artUrl.isNotBlank()) {
                AsyncImage(
                    model = artUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .blur(85.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .alpha(0.24f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to primaryColor.copy(alpha = 0.24f),
                            0.38f to secondaryColor.copy(alpha = 0.14f),
                            0.72f to ObsidianBg.copy(alpha = 0.94f),
                            1.0f to ObsidianBg
                        )
                    )
            )

            // Main Content Layer (Header + Full-Bleed Scrollable Tabs)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Editorial Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.22f),
                                            Color.White.copy(alpha = 0.06f)
                                        )
                                    )
                                )
                                .border(1.dp, GlassTopBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Wav",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text(
                                text = when (state.activeTab) {
                                    AppTab.HOME -> timeGreeting()
                                    AppTab.SEARCH -> "Search"
                                    AppTab.LIBRARY -> "Your Library"
                                    AppTab.WRAPPED -> "Wrapped"
                                },
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        }
                    }

                    // Audio Lab Pill Button (shows live EQ / Sleep status)
                    Row(
                        modifier = Modifier
                            .tactileClick(pressedScale = 0.92f) { viewModel.setShowAudioLab(true) }
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (state.isAudioLabActive) EmeraldGlow.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                1.dp,
                                if (state.isAudioLabActive) SolidColor(EmeraldGlow.copy(alpha = 0.50f)) else GlassTopBorder,
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Audio Lab",
                            tint = if (state.isAudioLabActive) EmeraldGlow else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when {
                                state.sleepRemainingSec > 0 -> "%d:%02d".format(state.sleepRemainingSec / 60, state.sleepRemainingSec % 60)
                                state.audioLab.enabled -> state.audioLab.presetName
                                else -> "Audio Lab"
                            },
                            color = if (state.isAudioLabActive) EmeraldGlow else Color.White.copy(alpha = 0.82f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Full-Bleed Animated Tab Content (scrolls smoothly behind floating Mini-Player & Dock)
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                                    if (forward) it / 12 else -it / 12
                                }
                            val exit = fadeOut(tween(150, easing = FastOutSlowInEasing))
                            enter togetherWith exit
                        },
                        label = "mainTabTransition"
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeTabContent(
                                shelves = state.homeShelves,
                                recentTracks = state.recentTracks,
                                activeMood = state.activeMood,
                                moodTracks = state.moodTracks,
                                loadingHome = state.loadingHome,
                                loadingMood = state.loadingMood,
                                currentTrackId = state.currentTrack?.id,
                                isPlaying = state.isPlaying,
                                likedIds = likedIds,
                                bottomPadding = floatingBottomPadding,
                                onSelectMood = { viewModel.selectMood(it) },
                                onTrackClick = { viewModel.playTrackWithRadio(it) },
                                onPlayMoodList = { idx -> viewModel.playFromList(state.moodTracks, idx) },
                                isPersonalized = state.isHomePersonalized,
                                onToggleLike = { viewModel.toggleLike(it) },
                                onAddToPlaylist = { viewModel.openPlaylistPicker(it) },
                                onRefreshFeed = { viewModel.loadHome(shuffleSeeds = true) },
                                onRetry = { viewModel.loadHome() }
                            )
                            AppTab.SEARCH -> SearchTabContent(
                                query = state.searchQuery,
                                suggestions = state.searchSuggestions,
                                recentSearches = state.recentSearches,
                                results = state.searchResults,
                                loading = state.loadingSearch,
                                currentTrackId = state.currentTrack?.id,
                                isPlaying = state.isPlaying,
                                likedIds = likedIds,
                                bottomPadding = floatingBottomPadding,
                                onQueryChange = { viewModel.onSearchQueryChanged(it) },
                                onSearch = { viewModel.performSearch(it) },
                                onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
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
                                onRescanLocal = { viewModel.scanDeviceMusic() },
                                bottomPadding = floatingBottomPadding
                            )
                            AppTab.WRAPPED -> WrappedScreen(
                                data = state.wrapped,
                                onReplayTrack = { viewModel.replayTrackStat(it) },
                                onReset = { viewModel.resetWrappedStats() },
                                bottomPadding = floatingBottomPadding
                            )
                        }
                    }
                }
            }

            // Floating Bottom Scrim + Mini-Player + Liquid Glass Dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.35f to ObsidianBg.copy(alpha = 0.80f),
                            1.0f to ObsidianBg
                        )
                    )
                    .navigationBarsPadding()
                    .padding(top = 18.dp)
            ) {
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

                WavBottomDock(
                    activeTab = state.activeTab,
                    onSelect = { viewModel.setTab(it) }
                )
            }
        }

        // Full-Screen Apple Music × Liquid Glass Now Playing Sheet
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
                onEnterStandBy = {
                    dismissedAutoStandBy = false
                    manualStandBy = true
                },
                onSelectStage = { lyrics, queue -> viewModel.setSheetStage(lyrics, queue) },
                onJumpQueue = { viewModel.jumpToQueueIndex(it) },
                onNudgeLyricsOffset = { viewModel.nudgeLyricsOffset(it) },
                onResetLyricsOffset = { viewModel.resetLyricsOffset() }
            )
        }

        // Desk / Bedside StandBy Landscape Mode
        AnimatedVisibility(
            visible = standByVisible,
            enter = fadeIn(tween(260, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(200, easing = FastOutSlowInEasing))
        ) {
            StandByScreen(
                state = state,
                isLiked = state.currentTrack?.id?.let { it in likedIds } == true,
                positionState = smoothPositionState,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                onExit = { exitStandBy() },
                onTogglePlay = { viewModel.togglePlayPause() },
                onNext = { viewModel.playNext() },
                onPrev = { viewModel.playPrevious() },
                onSeek = { viewModel.seekTo(it) },
                onToggleLike = { state.currentTrack?.let { viewModel.toggleLike(it) } }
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

        // Floating Toast Banner
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 166.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xEE14141E))
                    .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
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
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        userScrollEnabled = false
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(148.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(shimmer)
            )
        }
        items(2) {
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
                        Column(modifier = Modifier.width(154.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(154.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(shimmer)
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .width(114.dp)
                                    .height(13.dp)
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
    recentTracks: List<Track>,
    activeMood: String,
    moodTracks: List<Track>,
    loadingHome: Boolean,
    loadingMood: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    bottomPadding: Dp,
    onSelectMood: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onPlayMoodList: (Int) -> Unit,
    onToggleLike: (Track) -> Unit,
    isPersonalized: Boolean,
    onAddToPlaylist: (Track) -> Unit,
    onRefreshFeed: () -> Unit,
    onRetry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Working Mood / Vibe Filter Bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 10.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HOME_MOODS, key = { it }) { mood ->
                val selected = mood == activeMood
                Box(
                    modifier = Modifier
                        .tactileClick(pressedScale = 0.93f) { onSelectMood(mood) }
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (selected) SolidColor(Color.White) else GlassTopBorder,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 15.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = mood,
                        color = if (selected) Color.Black else Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Filtered Mood Feed View
        if (activeMood != "All") {
            if (loadingMood) {
                SearchSkeleton()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "$activeMood Mix",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    itemsIndexed(moodTracks, key = { _, t -> "mood_${activeMood}_${t.id}" }) { idx, track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isLiked = track.id in likedIds,
                            onToggleLike = { onToggleLike(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onClick = { onPlayMoodList(idx) }
                        )
                    }
                }
            }
            return
        }

        if (loadingHome && shelves.isEmpty()) {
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
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text("Retry", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            return
        }

        val quickPicks = remember(recentTracks, shelves) {
            if (recentTracks.size >= 4) recentTracks.take(4)
            else (recentTracks + shelves.firstOrNull()?.tracks.orEmpty()).distinctBy { it.id }.take(4)
        }
        val heroTrack = remember(shelves) { shelves.firstOrNull()?.tracks?.firstOrNull() }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 2-Column "Jump Back In" Glass Grid
            if (quickPicks.size >= 2) {
                item(key = "quick_grid") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPicks.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { t ->
                                    val isCur = t.id == currentTrackId
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .tactileClick(pressedScale = 0.95f) { onTrackClick(t) }
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (isCur) Color.White.copy(alpha = 0.16f)
                                                else Color.White.copy(alpha = 0.07f)
                                            )
                                            .border(
                                                1.dp,
                                                if (isCur) SolidColor(EmeraldGlow.copy(alpha = 0.50f)) else GlassTopBorder,
                                                RoundedCornerShape(16.dp)
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = t.thumbnailUrl,
                                            contentDescription = t.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                                                .background(GlassCard)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = t.title,
                                            color = if (isCur) EmeraldGlow else Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            lineHeight = 16.sp,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Editorial Featured Hero Banner
            if (heroTrack != null) {
                item(key = "hero_banner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(148.dp)
                            .tactileClick(pressedScale = 0.97f) { onTrackClick(heroTrack) }
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xFF13131D))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(26.dp))
                    ) {
                        AsyncImage(
                            model = heroTrack.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(36.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                                .alpha(0.55f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xDD0B0B12),
                                            Color(0x990B0B12),
                                            Color(0x550B0B12)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = heroTrack.thumbnailUrl,
                                contentDescription = heroTrack.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, GlassTopBorder, RoundedCornerShape(18.dp))
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "FEATURED PICK",
                                    color = EmeraldGlow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = heroTrack.title,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    lineHeight = 21.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = heroTrack.artist,
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White)
                                        .padding(horizontal = 13.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play Now", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Editorial Horizontal Shelves
            itemsIndexed(shelves, key = { _, sh -> sh.title }) { shelfIdx, shelf ->
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (shelfIdx == 0 && isPersonalized) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = EmeraldGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = shelf.title,
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (shelfIdx == 0) {
                            Row(
                                modifier = Modifier
                                    .tactileClick(pressedScale = 0.90f) { onRefreshFeed() }
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh Mix",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Refresh",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(shelf.tracks, key = { "${shelf.title}_${it.id}" }) { track ->
                            val isCurrent = track.id == currentTrackId
                            Column(
                                modifier = Modifier
                                    .width(154.dp)
                                    .tactileClick(pressedScale = 0.94f) { onTrackClick(track) }
                            ) {
                                Box {
                                    AsyncImage(
                                        model = track.thumbnailUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(154.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(GlassCard)
                                            .border(
                                                width = if (isCurrent) 1.5.dp else 1.dp,
                                                brush = if (isCurrent) SolidColor(EmeraldGlow.copy(alpha = 0.85f)) else GlassTopBorder,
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
                                                modifier = Modifier.size(15.dp)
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
}

@Composable
private fun SearchTabContent(
    query: String,
    suggestions: List<String>,
    recentSearches: List<String>,
    results: List<Track>,
    loading: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Custom Liquid Glass Pill Search Input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.09f))
                .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Songs, artists, albums...",
                        color = Color.White.copy(alpha = 0.42f),
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(EmeraldGlow),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        onSearch(null)
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .tactileClick(pressedScale = 0.85f) { onQueryChange("") }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        when {
            loading -> SearchSkeleton()

            // Live autocomplete suggestions while typing
            query.isNotBlank() && suggestions.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Text(
                            text = "Suggestions",
                            color = Color.White.copy(alpha = 0.52f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    items(suggestions, key = { "sug_$it" }) { sug ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileClick(pressedScale = 0.97f) {
                                    keyboard?.hide()
                                    onSearch(sug)
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, GlassTopBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = EmeraldGlow.copy(alpha = 0.85f),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = sug,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .tactileClick(pressedScale = 0.85f) { onQueryChange(sug) }
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NorthWest,
                                    contentDescription = "Fill",
                                    tint = Color.White.copy(alpha = 0.48f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            results.isEmpty() && query.isBlank() -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (recentSearches.isNotEmpty()) {
                        item {
                            Text(
                                text = "Recent Searches",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recentSearches, key = { "rs_$it" }) { past ->
                                    Row(
                                        modifier = Modifier
                                            .tactileClick(pressedScale = 0.94f) {
                                                keyboard?.hide()
                                                onSearch(past)
                                            }
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
                                            .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.62f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = past,
                                            color = Color.White.copy(alpha = 0.90f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .tactileClick(pressedScale = 0.82f) { onRemoveRecentSearch(past) }
                                                .clip(CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Remove",
                                                tint = Color.White.copy(alpha = 0.48f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    item {
                        Text(
                            text = "Browse Vibes",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(BROWSE_CATEGORIES.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { cat ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(86.dp)
                                        .tactileClick(pressedScale = 0.95f) {
                                            keyboard?.hide()
                                            onSearch(cat.query)
                                        }
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(cat.c1, cat.c2)))
                                        .border(1.dp, GlassTopBorder, RoundedCornerShape(20.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cat.title,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = cat.subtitle,
                                        color = Color.White.copy(alpha = 0.68f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            results.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No songs found for '$query'", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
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
            .background(if (isCurrent) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.055f))
            .border(
                width = 1.dp,
                brush = if (isCurrent) SolidColor(EmeraldGlow.copy(alpha = 0.45f)) else GlassTopBorder,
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
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .tactileClick(pressedScale = 0.98f) { onExpand() }
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xF0151520))
            .background(
                Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.34f), Color.Transparent)
                )
            )
            .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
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
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
                        if (t.thumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = t.thumbnailUrl,
                                contentDescription = t.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t.title,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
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
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xE611111B))
            .border(1.dp, GlassTopBorder, RoundedCornerShape(28.dp))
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
                targetValue = if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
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
                    .clip(RoundedCornerShape(22.dp))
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
                        fontWeight = FontWeight.Bold,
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
    onEnterStandBy: () -> Unit,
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
        targetValue = if (state.isPlaying) 1f else 0.91f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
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
                sheetDragY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(800f) }
            .graphicsLayer { translationY = sheetDragY.value }
            .background(ObsidianBg)
    ) {
        // Apple Music Full-Bleed Blurred Artwork Ambient Backdrop (static blur = zero lag!)
        if (track.thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(90.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .alpha(0.50f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to primaryColor.copy(alpha = 0.40f),
                        0.45f to secondaryColor.copy(alpha = 0.56f),
                        0.80f to tertiaryColor.copy(alpha = 0.72f),
                        1.0f to Color(0xF5050509)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp)
        ) {
            // Draggable Minimal Top Bar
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
                        .padding(top = 2.dp, bottom = 8.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.34f))
                        .tactileClick { onCollapse() }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .tactileClick(pressedScale = 0.86f) { onCollapse() }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, GlassTopBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                stage == PlayerStage.LYRICS -> "LYRICS"
                                stage == PlayerStage.QUEUE -> "UP NEXT · ${state.queue.size}"
                                track.isLocal && track.formatBadge.isNotBlank() -> "LOCAL · ${track.formatBadge}"
                                else -> "NOW PLAYING"
                            },
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp
                        )
                        if (state.sleepRemainingSec > 0 || state.sleepAfterCurrentTrack) {
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(11.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (state.sleepAfterCurrentTrack) "Sleep after track"
                                    else "%d:%02d".format(state.sleepRemainingSec / 60, state.sleepRemainingSec % 60),
                                    color = EmeraldGlow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .tactileClick(pressedScale = 0.86f) { onOpenPlaylistPicker() }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, GlassTopBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = "Add to Playlist",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Compact Glass Header when viewing Lyrics or Queue
                AnimatedVisibility(
                    visible = inSideStage,
                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(170))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp)
                            .tactileClick(pressedScale = 0.98f) { onSelectStage(false, false) }
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(18.dp))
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
                                tint = if (isLiked) HeartRed else Color.White.copy(alpha = 0.78f),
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
                        val enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.97f, animationSpec = tween(220))
                        val exit = fadeOut(tween(150, easing = FastOutSlowInEasing))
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
                            val tiltState = rememberTiltState(enabled = true)
                            var artWidthPx by remember { mutableFloatStateOf(1f) }
                            var seekDir by remember { mutableIntStateOf(0) } // -1 rewind, +1 forward
                            var seekToken by remember { mutableIntStateOf(0) }
                            var heartVisible by remember { mutableStateOf(false) }
                            var heartToken by remember { mutableIntStateOf(0) }

                            LaunchedEffect(seekToken) {
                                if (seekToken > 0) {
                                    delay(540L)
                                    seekDir = 0
                                }
                            }
                            LaunchedEffect(heartToken) {
                                if (heartToken > 0) {
                                    heartVisible = true
                                    delay(620L)
                                    heartVisible = false
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { artWidthPx = it.width.toFloat().coerceAtLeast(1f) }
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
                                    }
                                    .pointerInput(track.id, state.durationMs) {
                                        detectTapGestures(
                                            onDoubleTap = { tapOffset ->
                                                val relX = tapOffset.x / artWidthPx
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                when {
                                                    relX < 0.34f -> {
                                                        val target = (positionState.value - 10_000L).coerceAtLeast(0L)
                                                        onSeek(target)
                                                        seekDir = -1
                                                        seekToken++
                                                    }
                                                    relX > 0.66f -> {
                                                        val cap = if (state.durationMs > 0L) state.durationMs else positionState.value + 10_000L
                                                        val target = (positionState.value + 10_000L).coerceAtMost(cap)
                                                        onSeek(target)
                                                        seekDir = 1
                                                        seekToken++
                                                    }
                                                    else -> {
                                                        onToggleLike()
                                                        heartToken++
                                                    }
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
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.92f)
                                            .aspectRatio(1f)
                                            .graphicsLayer {
                                                translationX = artDragX.value * 0.50f
                                                rotationZ = (artDragX.value / 48f).coerceIn(-6f, 6f)
                                                val s = artPlayScale * (1f - (abs(artDragX.value) / 2600f).coerceAtMost(0.07f))
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .luxuryTiltAndShine(tiltState = tiltState, cornerRadius = 28.dp, maxTiltDeg = 8.5f)
                                            .background(GlassCard)
                                            .border(1.dp, GlassTopBorder, RoundedCornerShape(28.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.28f),
                                            modifier = Modifier.size(64.dp)
                                        )
                                        if (t.thumbnailUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = t.thumbnailUrl,
                                                contentDescription = t.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        // Double-Tap -10s Left Ripple Pill
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = seekDir == -1,
                                            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.78f, animationSpec = spring(dampingRatio = 0.7f)),
                                            exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.08f),
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 24.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(Color(0xB80A0A12))
                                                    .border(1.dp, GlassTopBorder, RoundedCornerShape(20.dp))
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                                                Text("-10s", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }

                                        // Double-Tap +10s Right Ripple Pill
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = seekDir == 1,
                                            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.78f, animationSpec = spring(dampingRatio = 0.7f)),
                                            exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.08f),
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 24.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(Color(0xB80A0A12))
                                                    .border(1.dp, GlassTopBorder, RoundedCornerShape(20.dp))
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                                                Text("+10s", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }

                                        // Double-Tap Center Heart Burst
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = heartVisible,
                                            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.55f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f)),
                                            exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.25f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(86.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xB80A0A12))
                                                    .border(1.dp, HeartRed.copy(alpha = 0.55f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Favorite,
                                                    contentDescription = null,
                                                    tint = HeartRed,
                                                    modifier = Modifier.size(46.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Track Title + Artist + Heart Button (Apple Music Layout)
            AnimatedVisibility(
                visible = !inSideStage,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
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
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = t.artist,
                                color = Color.White.copy(alpha = 0.70f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .tactileClick(pressedScale = 0.80f) { onToggleLike() }
                            .clip(CircleShape)
                            .background(if (isLiked) HeartRed.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.10f))
                            .border(
                                1.dp,
                                if (isLiked) SolidColor(HeartRed.copy(alpha = 0.50f)) else GlassTopBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) HeartRed else Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Sculpted 48-Bar Acoustic Waveform Seekbar
            WavWaveformSeekBar(
                trackId = track.id,
                positionState = positionState,
                durationMs = state.durationMs,
                accentColor = primaryColor,
                onSeek = onSeek
            )

            Spacer(Modifier.height(8.dp))

            // Primary Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.size(38.dp)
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
                                modifier = Modifier.size(38.dp)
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
                        modifier = Modifier.size(38.dp)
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

            Spacer(Modifier.height(14.dp))

            // Bottom Glass Action Bar (Lyrics · EQ · StandBy · Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SheetFooterAction(
                    icon = Icons.Rounded.Lyrics,
                    label = "Lyrics",
                    active = stage == PlayerStage.LYRICS,
                    accent = Color.White,
                    onClick = {
                        if (stage == PlayerStage.LYRICS) onSelectStage(false, false)
                        else onSelectStage(true, false)
                    }
                )
                SheetFooterAction(
                    icon = Icons.Rounded.Tune,
                    label = if (state.audioLab.enabled) "EQ On" else "EQ",
                    active = state.isAudioLabActive,
                    accent = EmeraldGlow,
                    onClick = onOpenAudioLab
                )
                SheetFooterAction(
                    icon = Icons.Rounded.StayCurrentLandscape,
                    label = "StandBy",
                    active = false,
                    accent = EmeraldGlow,
                    onClick = onEnterStandBy
                )
                SheetFooterAction(
                    icon = Icons.Rounded.QueueMusic,
                    label = "Queue",
                    active = stage == PlayerStage.QUEUE,
                    accent = Color.White,
                    onClick = {
                        if (stage == PlayerStage.QUEUE) onSelectStage(false, false)
                        else onSelectStage(false, true)
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetFooterAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(180),
        label = "footerBg"
    )
    Row(
        modifier = Modifier
            .tactileClick(pressedScale = 0.92f) { onClick() }
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = if (active) accent else Color.White.copy(alpha = 0.68f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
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
                contentPadding = PaddingValues(top = 74.dp, bottom = 140.dp),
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
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lyrics.source,
                    color = Color.White.copy(alpha = 0.50f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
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

internal fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
