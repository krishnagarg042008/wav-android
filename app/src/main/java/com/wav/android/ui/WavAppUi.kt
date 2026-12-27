package com.wav.android.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ObsidianBg = Color(0xFF07070B)
private val GlassCard = Color(0x16FFFFFF)
private val GlassBorder = Color(0x24FFFFFF)
private val EmeraldGlow = Color(0xFF6EE7B7)

@Composable
fun WavRootScreen(viewModel: PlayerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val primaryColor by animateColorAsState(
        targetValue = Color(state.accentColor),
        animationSpec = tween(900),
        label = "primaryColor"
    )
    val secondaryColor by animateColorAsState(
        targetValue = Color(state.accentSecondary),
        animationSpec = tween(900),
        label = "secondaryColor"
    )
    val tertiaryColor by animateColorAsState(
        targetValue = Color(state.accentTertiary),
        animationSpec = tween(900),
        label = "tertiaryColor"
    )

    val smoothPositionMs = rememberSmoothPositionMs(
        trackId = state.currentTrack?.id.orEmpty(),
        positionMs = state.positionMs,
        positionUpdatedAtMs = state.positionUpdatedAtMs,
        durationMs = state.durationMs,
        isPlaying = state.isPlaying,
        isBuffering = state.isBuffering
    )

    BackHandler(enabled = state.playerExpanded) {
        if (state.showLyrics || state.showQueue) {
            viewModel.setSheetStage(lyrics = false, queue = false)
        } else {
            viewModel.setPlayerExpanded(false)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real 320x200dp YouTube watch engine occluded behind opaque UI
        AndroidView(
            factory = { ctx -> YtWebViewEngine.getOrCreateWebView(ctx.applicationContext) },
            modifier = Modifier.size(width = 320.dp, height = 200.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            AmbientAuraBackdrop(
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                intensity = 0.42f
            )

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
                        Column {
                            Text(
                                text = "Wav",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = when (state.activeTab) {
                                AppTab.HOME -> "For You"
                                AppTab.SEARCH -> "YT Music"
                                AppTab.LIBRARY -> "Recent"
                            },
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Main Tab Content
                Box(modifier = Modifier.weight(1f)) {
                    when (state.activeTab) {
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
                            onQueryChange = { viewModel.onSearchQueryChanged(it) },
                            onSearch = { viewModel.performSearch() },
                            onTrackClick = { viewModel.playTrackWithRadio(it) }
                        )
                        AppTab.LIBRARY -> LibraryTabContent(
                            recentTracks = state.recentTracks,
                            currentTrackId = state.currentTrack?.id,
                            isPlaying = state.isPlaying,
                            onTrackClick = { idx -> viewModel.playFromList(state.recentTracks, idx) }
                        )
                    }
                }

                // Floating Glass Mini-Player
                state.currentTrack?.let { track ->
                    MiniPlayerBar(
                        track = track,
                        accentColor = primaryColor,
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        progress = if (state.durationMs > 0L) {
                            (smoothPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f,
                        onExpand = { viewModel.setPlayerExpanded(true) },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onNext = { viewModel.playNext() }
                    )
                }

                // Floating Glass Bottom Navigation Dock
                WavBottomDock(
                    activeTab = state.activeTab,
                    onSelect = { viewModel.setTab(it) }
                )
            }

            // Toast / Status Banner
            AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 160.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE813131B))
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

            // Full-Screen Liquid Glass Now Playing Sheet
            AnimatedVisibility(
                visible = state.playerExpanded && state.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(320, easing = FastOutSlowInEasing)),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(250, easing = FastOutSlowInEasing))
            ) {
                NowPlayingSheet(
                    state = state,
                    smoothPositionMs = smoothPositionMs,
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
                    onSelectStage = { lyrics, queue -> viewModel.setSheetStage(lyrics, queue) },
                    onJumpQueue = { viewModel.jumpToQueueIndex(it) },
                    onNudgeLyricsOffset = { viewModel.nudgeLyricsOffset(it) },
                    onResetLyricsOffset = { viewModel.resetLyricsOffset() }
                )
            }
        }
    }
}

@Composable
private fun AmbientAuraBackdrop(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val infinite = rememberInfiniteTransition(label = "aura")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auraPhase"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)

        val x1 = w * (0.28f + 0.14f * cos(phase))
        val y1 = h * (0.20f + 0.08f * sin(phase))
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = intensity), Color.Transparent),
                center = Offset(x1, y1),
                radius = (w * 0.95f).coerceAtLeast(1f)
            )
        )

        val x2 = w * (0.76f + 0.14f * sin(phase * 0.8f))
        val y2 = h * (0.52f + 0.10f * cos(phase * 0.8f))
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = intensity * 0.85f), Color.Transparent),
                center = Offset(x2, y2),
                radius = (w * 1.05f).coerceAtLeast(1f)
            )
        )

        val x3 = w * (0.42f + 0.10f * cos(phase * 1.1f))
        val y3 = h * 0.86f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = intensity * 0.7f), Color.Transparent),
                center = Offset(x3, y3),
                radius = (w * 0.9f).coerceAtLeast(1f)
            )
        )
    }
}

@Composable
private fun rememberSmoothPositionMs(
    trackId: String,
    positionMs: Long,
    positionUpdatedAtMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean
): Long {
    var smoothMs by remember(trackId) { mutableLongStateOf(positionMs) }

    LaunchedEffect(trackId, positionMs, positionUpdatedAtMs, isPlaying, isBuffering) {
        // Avoid tiny backwards flicker (<140ms) during continuous playback
        val basePos = if (isPlaying && positionMs in (smoothMs - 140L)..smoothMs) {
            smoothMs
        } else {
            positionMs
        }
        smoothMs = basePos
        if (!isPlaying || isBuffering) return@LaunchedEffect

        val anchorElapsed = if (positionUpdatedAtMs > 0L) positionUpdatedAtMs else SystemClock.elapsedRealtime()
        while (true) {
            withFrameNanos {
                val delta = (SystemClock.elapsedRealtime() - anchorElapsed).coerceIn(0L, 1200L)
                val next = basePos + delta
                smoothMs = if (durationMs > 0L) next.coerceAtMost(durationMs) else next
            }
        }
    }
    return smoothMs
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
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
        }
        return
    }

    if (shelves.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Could not load feed", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .clickable { onRetry() }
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
                                .clickable { onTrackClick(track) }
                        ) {
                            Box {
                                AsyncImage(
                                    model = track.thumbnailUrl,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(152.dp)
                                        .shadow(
                                            elevation = if (isCurrent) 18.dp else 10.dp,
                                            shape = RoundedCornerShape(22.dp),
                                            ambientColor = Color.Black,
                                            spotColor = Color.Black
                                        )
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
                                            .background(Color(0xCC0A0A10))
                                            .border(1.dp, EmeraldGlow.copy(alpha = 0.6f), CircleShape),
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
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onTrackClick: (Track) -> Unit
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
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                }
            }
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
                            onClick = { onTrackClick(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTabContent(
    recentTracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (Int) -> Unit
) {
    if (recentTracks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Recently played songs will appear here",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Text(
                text = "Recently Played",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
        itemsIndexed(recentTracks, key = { _, t -> t.id }) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                onClick = { onTrackClick(idx) }
            )
        }
    }
}

@Composable
private fun TrackRowItem(
    track: Track,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isCurrent) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f)
            )
            .border(
                width = 1.dp,
                color = if (isCurrent) EmeraldGlow.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(GlassCard)
        )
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
            Text(
                text = track.artist,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isPlaying) {
            LiveMiniBars(color = EmeraldGlow, modifier = Modifier.padding(horizontal = 8.dp))
        } else if (track.durationText.isNotBlank()) {
            Text(
                text = track.durationText,
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 8.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun LiveMiniBars(color: Color, modifier: Modifier = Modifier) {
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
private fun MiniPlayerBar(
    track: Track,
    accentColor: Color,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xEB151520))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            .clickable { onExpand() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(GlassCard)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = track.artist,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Sleek bottom progress hairline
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
}

@Composable
private fun WavBottomDock(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xCC11111A))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val items = listOf(
            Triple(AppTab.HOME, "Home", Icons.Rounded.Home),
            Triple(AppTab.SEARCH, "Search", Icons.Rounded.Search),
            Triple(AppTab.LIBRARY, "Library", Icons.Rounded.LibraryMusic)
        )
        items.forEach { (tab, label, icon) ->
            val selected = activeTab == tab
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
                if (selected) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingSheet(
    state: PlayerUiState,
    smoothPositionMs: Long,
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
    onSelectStage: (lyrics: Boolean, queue: Boolean) -> Unit,
    onJumpQueue: (Int) -> Unit,
    onNudgeLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit
) {
    val track = state.currentTrack ?: return
    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "artScale"
    )
    val inSideStage = state.showLyrics || state.showQueue

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        AmbientAuraBackdrop(
            primary = primaryColor,
            secondary = secondaryColor,
            tertiary = tertiaryColor,
            intensity = 0.65f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Subtle Top Drag Pill
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.28f))
                    .clickable { onCollapse() }
            )

            // Top Sheet Bar with Segmented Glass Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable { onCollapse() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Segmented Stage Switcher (Song / Lyrics / Queue)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.30f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StageSegmentChip(
                        label = "Song",
                        active = !state.showLyrics && !state.showQueue,
                        onClick = { onSelectStage(false, false) }
                    )
                    StageSegmentChip(
                        label = "Lyrics",
                        active = state.showLyrics,
                        onClick = { onSelectStage(true, false) }
                    )
                    StageSegmentChip(
                        label = "Queue",
                        active = state.showQueue,
                        onClick = { onSelectStage(false, true) }
                    )
                }

                Spacer(Modifier.width(38.dp))
            }

            // Compact Track Header when in Lyrics / Queue mode (Apple Music style)
            AnimatedVisibility(visible = inSideStage) {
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
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            text = track.artist,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.isPlaying) {
                        LiveMiniBars(color = Color.White, modifier = Modifier.padding(end = 6.dp))
                    }
                }
            }

            // Center Stage: Artwork OR 60fps Word-by-Word Lyrics OR Queue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    state.showLyrics -> LyricsStage(
                        state = state,
                        smoothPositionMs = smoothPositionMs,
                        onSeek = onSeek,
                        onNudgeOffset = onNudgeLyricsOffset,
                        onResetOffset = onResetLyricsOffset
                    )
                    state.showQueue -> QueueStage(state = state, onJump = onJumpQueue)
                    else -> {
                        Box(contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = track.thumbnailUrl,
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.90f)
                                    .aspectRatio(1f)
                                    .scale(artScale)
                                    .shadow(
                                        elevation = 36.dp,
                                        shape = RoundedCornerShape(30.dp),
                                        ambientColor = primaryColor,
                                        spotColor = primaryColor
                                    )
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(GlassCard)
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(30.dp))
                            )
                        }
                    }
                }
            }

            // Full Track Title & Artist (hidden when Lyrics/Queue already shows compact header)
            if (!inSideStage) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = track.artist,
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            // Custom Smooth Pill Seekbar (zero chunky vertical thumb)
            WavSeekBar(
                positionMs = smoothPositionMs,
                durationMs = state.durationMs,
                onSeek = onSeek
            )

            Spacer(Modifier.height(10.dp))

            // Playback Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.shuffleEnabled) EmeraldGlow else Color.White.copy(alpha = 0.52f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (state.shuffleEnabled) EmeraldGlow else Color.Transparent)
                    )
                }

                IconButton(onClick = onPrev, modifier = Modifier.size(52.dp)) {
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
                        .shadow(20.dp, CircleShape, ambientColor = Color.White, spotColor = primaryColor)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            strokeWidth = 2.6.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (state.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode != 0) EmeraldGlow else Color.White.copy(alpha = 0.52f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (state.repeatMode != 0) EmeraldGlow else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun StageSegmentChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Color.White else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.Black else Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WavSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit
) {
    val maxMs = durationMs.coerceAtLeast(1_000L)
    var dragging by remember { mutableStateOf(false) }
    var dragPosMs by remember { mutableLongStateOf(0L) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    val displayMs = if (dragging) dragPosMs else positionMs
    val fraction = (displayMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (dragging) 9.dp else 5.dp,
        animationSpec = tween(160),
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
                                listOf(Color.White.copy(alpha = 0.80f), Color.White)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricsStage(
    state: PlayerUiState,
    smoothPositionMs: Long,
    onSeek: (Long) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit
) {
    val lyrics = state.lyrics
    if (state.loadingLyrics) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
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

    val effectivePosMs = smoothPositionMs + state.lyricsOffsetMs

    val activeIdx = remember(effectivePosMs / 40L, lyrics) {
        if (!lyrics.isSynced) -1
        else lyrics.lines.indexOfLast { it.timeMs <= effectivePosMs + 120L }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem(index = activeIdx, scrollOffset = 0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Soft Top & Bottom Edge Fade Mask around Scrolling Lyrics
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
                            0.12f to Color.Black,
                            0.84f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 86.dp, bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                itemsIndexed(lyrics.lines) { idx, line ->
                    val isActive = idx == activeIdx
                    val isPast = activeIdx >= 0 && idx < activeIdx
                    KineticLyricRow(
                        line = line,
                        isSynced = lyrics.isSynced,
                        isActive = isActive,
                        isPast = isPast,
                        effectivePosMs = effectivePosMs,
                        onTap = {
                            if (lyrics.isSynced) {
                                onSeek((line.timeMs - state.lyricsOffsetMs).coerceAtLeast(0L))
                            }
                        }
                    )
                }
            }
        }

        // Sync Fine-Tune Bar (for tracks with video intros)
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
                            .clickable { onNudgeOffset(-250L) },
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
                            .clickable { onResetOffset() }
                            .padding(horizontal = 4.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable { onNudgeOffset(250L) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KineticLyricRow(
    line: LyricLine,
    isSynced: Boolean,
    isActive: Boolean,
    isPast: Boolean,
    effectivePosMs: Long,
    onTap: () -> Unit
) {
    val rowScale by animateFloatAsState(
        targetValue = if (isActive) 1.03f else 0.96f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "lyricScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = isSynced) { onTap() }
            .padding(vertical = 2.dp)
    ) {
        if (isSynced && isActive && line.words.isNotEmpty()) {
            // 60fps Liquid Word-by-Word Karaoke Sweep
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                line.words.forEach { w ->
                    val span = (w.endMs - w.startMs).coerceAtLeast(1L).toFloat()
                    val prog = ((effectivePosMs - w.startMs).toFloat() / span).coerceIn(0f, 1f)
                    val liftPx = -4.5f * sin(prog * PI).toFloat()

                    val wordModifier = Modifier.graphicsLayer {
                        translationY = liftPx
                    }

                    when {
                        prog <= 0.005f -> {
                            Text(
                                text = w.text,
                                color = Color.White.copy(alpha = 0.34f),
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 32.sp,
                                modifier = wordModifier
                            )
                        }
                        prog >= 0.995f -> {
                            Text(
                                text = w.text,
                                color = Color.White,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 32.sp,
                                modifier = wordModifier
                            )
                        }
                        else -> {
                            val edge = prog.coerceIn(0.02f, 0.98f)
                            val featherEnd = (edge + 0.14f).coerceAtMost(1f)
                            val sweepBrush = Brush.horizontalGradient(
                                0f to Color.White,
                                edge to Color.White,
                                featherEnd to Color.White.copy(alpha = 0.34f),
                                1f to Color.White.copy(alpha = 0.34f)
                            )
                            Text(
                                text = w.text,
                                style = TextStyle(
                                    brush = sweepBrush,
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 32.sp
                                ),
                                modifier = wordModifier
                            )
                        }
                    }
                }
            }
        } else {
            val textColor = when {
                !isSynced -> Color.White.copy(alpha = 0.86f)
                isActive -> Color.White
                isPast -> Color.White.copy(alpha = 0.34f)
                else -> Color.White.copy(alpha = 0.28f)
            }
            Text(
                text = line.text,
                color = textColor,
                fontSize = if (isActive) 25.sp else 20.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                lineHeight = if (isActive) 32.sp else 27.sp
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
