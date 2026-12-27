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
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.draw.shadow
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val ObsidianBg = Color(0xFF07070B)
private val GlassCard = Color(0x16FFFFFF)
private val GlassBorder = Color(0x24FFFFFF)
private val EmeraldGlow = Color(0xFF6EE7B7)

private enum class PlayerStage { SONG, LYRICS, QUEUE }

@Composable
private fun Modifier.tactileClick(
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
            dampingRatio = Spring.DampingRatioMediumBouncy,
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
            animation = tween(durationMillis = 1250, easing = LinearEasing),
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

    val sheetOpen = state.playerExpanded && state.currentTrack != null
    val bgDepthScale by animateFloatAsState(
        targetValue = if (sheetOpen) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bgDepthScale"
    )
    val bgDepthRadius by animateDpAsState(
        targetValue = if (sheetOpen) 28.dp else 0.dp,
        animationSpec = tween(320),
        label = "bgDepthRadius"
    )
    val bgDimAlpha by animateFloatAsState(
        targetValue = if (sheetOpen) 0.55f else 0f,
        animationSpec = tween(300),
        label = "bgDimAlpha"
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Real 320x200dp YouTube watch engine occluded behind opaque UI
        AndroidView(
            factory = { ctx -> YtWebViewEngine.getOrCreateWebView(ctx.applicationContext) },
            modifier = Modifier.size(width = 320.dp, height = 200.dp)
        )

        // Main App Layer (gently recedes in depth when Now Playing opens)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = bgDepthScale
                    scaleY = bgDepthScale
                }
                .clip(RoundedCornerShape(bgDepthRadius))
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
                        Text(
                            text = "Wav",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                    ) {
                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = {
                                (fadeIn(tween(180)) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(tween(140)) + slideOutVertically { -it / 2 })
                            },
                            label = "tabBadge"
                        ) { tab ->
                            Text(
                                text = when (tab) {
                                    AppTab.HOME -> "For You"
                                    AppTab.SEARCH -> "YT Music"
                                    AppTab.LIBRARY -> "Recent"
                                },
                                color = Color.White.copy(alpha = 0.74f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Smooth Directional Tab Content Switcher
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                                    if (forward) it / 8 else -it / 8
                                } +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(260))
                            val exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                                    if (forward) -it / 10 else it / 10
                                }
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
                }

                // Smoothly Appearing Floating Mini-Player (swipe left/right to skip, tap to expand)
                AnimatedVisibility(
                    visible = state.currentTrack != null,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(tween(240)) + expandVertically(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)) + shrinkVertically()
                ) {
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
                            onNext = { viewModel.playNext() },
                            onPrev = { viewModel.playPrevious() }
                        )
                    }
                }

                // Floating Glass Bottom Navigation Dock
                WavBottomDock(
                    activeTab = state.activeTab,
                    onSelect = { viewModel.setTab(it) }
                )
            }

            // Depth Dim Overlay when Sheet Opens
            if (bgDimAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = bgDimAlpha))
                )
            }
        }

        // Full-Screen Interactive Liquid Glass Now Playing Sheet
        AnimatedVisibility(
            visible = sheetOpen,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 340f
                )
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(180))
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

        // Toast / Status Banner (Floats above all layers with spring entrance)
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { it / 2 }) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 2 }) + scaleOut(targetScale = 0.94f),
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
private fun HomeSkeleton() {
    val shimmer = rememberShimmerBrush()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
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
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .tactileClick { onRetry() }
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
            Column(modifier = Modifier.animateItem()) {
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
                        val borderColor by animateColorAsState(
                            targetValue = if (isCurrent) EmeraldGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                            animationSpec = tween(300),
                            label = "cardBorder"
                        )
                        val titleColor by animateColorAsState(
                            targetValue = if (isCurrent) EmeraldGlow else Color.White,
                            animationSpec = tween(260),
                            label = "cardTitle"
                        )

                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .animateItem()
                                .tactileClick(pressedScale = 0.93f) { onTrackClick(track) }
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
                                            color = borderColor,
                                            shape = RoundedCornerShape(22.dp)
                                        )
                                )
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isCurrent,
                                    enter = scaleIn(spring(dampingRatio = 0.65f)) + fadeIn(),
                                    exit = scaleOut() + fadeOut(),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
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
                                color = titleColor,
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
                            modifier = Modifier.animateItem(),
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
                modifier = Modifier.animateItem(),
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isCurrent) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(240),
        label = "rowBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isCurrent) EmeraldGlow.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(240),
        label = "rowBorder"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isCurrent) EmeraldGlow else Color.White,
        animationSpec = tween(240),
        label = "rowTitle"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactileClick(pressedScale = 0.97f) { onClick() }
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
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
                color = titleColor,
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
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val dragX = remember { Animatable(0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .graphicsLayer {
                translationX = dragX.value * 0.45f
            }
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val v = dragX.value
                        if (v < -130f) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onNext()
                        } else if (v > 130f) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onPrev()
                        }
                        scope.launch {
                            dragX.animateTo(
                                0f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragX.animateTo(0f, spring()) }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            dragX.snapTo((dragX.value + dragAmount).coerceIn(-240f, 240f))
                        }
                    }
                )
            }
            .tactileClick(pressedScale = 0.98f) { onExpand() }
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
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = track,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 6 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 6 })
                },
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
                            modifier = Modifier.basicMarquee()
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
                        .tactileClick(pressedScale = 0.85f) { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.65f, animationSpec = spring(dampingRatio = 0.72f)) + fadeIn(tween(140))) togetherWith
                                (scaleOut(targetScale = 0.65f, animationSpec = tween(110)) + fadeOut(tween(110)))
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
                    .tactileClick(pressedScale = 0.85f) { onNext() },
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
            val pillBg by animateColorAsState(
                targetValue = if (selected) Color.White.copy(alpha = 0.15f) else Color.Transparent,
                animationSpec = tween(220),
                label = "dockPillBg"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                animationSpec = tween(220),
                label = "dockTint"
            )

            Row(
                modifier = Modifier
                    .tactileClick(pressedScale = 0.92f) { onSelect(tab) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(pillBg)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.80f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                AnimatedVisibility(
                    visible = selected,
                    enter = fadeIn(tween(180)) + expandHorizontally(spring(stiffness = Spring.StiffnessMedium)),
                    exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160))
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 12.sp,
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
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val stage = when {
        state.showLyrics -> PlayerStage.LYRICS
        state.showQueue -> PlayerStage.QUEUE
        else -> PlayerStage.SONG
    }
    val inSideStage = stage != PlayerStage.SONG

    val sheetDragY = remember { Animatable(0f) }
    val artDragX = remember { Animatable(0f) }
    var dragAxis by remember { mutableIntStateOf(0) } // 0=none, 1=horizontal, 2=vertical

    val artPlayScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "artPlayScale"
    )

    val dragProgress = (sheetDragY.value / 720f).coerceIn(0f, 1f)
    val sheetCorner = (34f * dragProgress).dp

    fun finishVerticalDismiss() {
        if (sheetDragY.value > 220f) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onCollapse()
            scope.launch { sheetDragY.snapTo(0f) }
        } else {
            scope.launch {
                sheetDragY.animateTo(
                    0f,
                    spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = sheetDragY.value
                val sc = 1f - 0.05f * dragProgress
                scaleX = sc
                scaleY = sc
            }
            .clip(RoundedCornerShape(topStart = sheetCorner, topEnd = sheetCorner))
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
            // Draggable Top Area (always lets you pull down to dismiss even in Lyrics/Queue)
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
                // Top Drag Pill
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

                // Top Sheet Bar with Smooth Sliding Glass Switcher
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

                    Spacer(Modifier.width(38.dp))
                }

                // Compact Track Header when in Lyrics / Queue mode
                AnimatedVisibility(
                    visible = inSideStage,
                    enter = fadeIn(tween(220)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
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
            }

            // Center Stage: Smooth Animated Transition between Artwork / Lyrics / Queue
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
                        val enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) {
                                if (forward) it / 6 else -it / 6
                            } +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(260))
                        val exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                                if (forward) -it / 8 else it / 8
                            } +
                            scaleOut(targetScale = 0.97f, animationSpec = tween(180))
                        enter togetherWith exit
                    },
                    label = "sheetStageTransition"
                ) { activeStage ->
                    when (activeStage) {
                        PlayerStage.LYRICS -> LyricsStage(
                            state = state,
                            smoothPositionMs = smoothPositionMs,
                            onSeek = onSeek,
                            onNudgeOffset = onNudgeLyricsOffset,
                            onResetOffset = onResetLyricsOffset
                        )
                        PlayerStage.QUEUE -> QueueStage(state = state, onJump = onJumpQueue)
                        PlayerStage.SONG -> {
                            // Swipe Left/Right to skip track OR Pull Down to close sheet
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(track.id) {
                                        detectDragGestures(
                                            onDragStart = { dragAxis = 0 },
                                            onDragEnd = {
                                                if (dragAxis == 1) {
                                                    val x = artDragX.value
                                                    if (x < -160f) {
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                        onNext()
                                                    } else if (x > 160f) {
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                        onPrev()
                                                    }
                                                    scope.launch {
                                                        artDragX.animateTo(
                                                            0f,
                                                            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                                        )
                                                    }
                                                } else if (dragAxis == 2) {
                                                    finishVerticalDismiss()
                                                }
                                                dragAxis = 0
                                            },
                                            onDragCancel = {
                                                scope.launch { artDragX.animateTo(0f, spring()) }
                                                finishVerticalDismiss()
                                                dragAxis = 0
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (dragAxis == 0) {
                                                    if (abs(dragAmount.x) > abs(dragAmount.y) * 1.1f) {
                                                        dragAxis = 1
                                                    } else if (dragAmount.y > 0f) {
                                                        dragAxis = 2
                                                    }
                                                }
                                                if (dragAxis == 1) {
                                                    scope.launch {
                                                        artDragX.snapTo((artDragX.value + dragAmount.x).coerceIn(-360f, 360f))
                                                    }
                                                } else if (dragAxis == 2) {
                                                    scope.launch {
                                                        sheetDragY.snapTo((sheetDragY.value + dragAmount.y).coerceAtLeast(0f))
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
                                        val enter = fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                            scaleIn(
                                                initialScale = 0.90f,
                                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
                                            )
                                        val exit = fadeOut(tween(200)) +
                                            scaleOut(targetScale = 0.92f, animationSpec = tween(200))
                                        enter togetherWith exit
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
                                                translationX = artDragX.value * 0.55f
                                                rotationZ = (artDragX.value / 42f).coerceIn(-7f, 7f)
                                                val s = artPlayScale * (1f - (abs(artDragX.value) / 2400f).coerceAtMost(0.08f))
                                                scaleX = s
                                                scaleY = s
                                            }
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
                }
            }

            // Full Track Title & Artist (smoothly morphs on track change & collapses in side stages)
            AnimatedVisibility(
                visible = !inSideStage,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    AnimatedContent(
                        targetState = track,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 4 }) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 4 })
                        },
                        label = "titleMorph"
                    ) { t ->
                        Column {
                            Text(
                                text = t.title,
                                color = Color.White,
                                fontSize = 24.sp,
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
                }
            }

            // Custom Smooth Pill Seekbar
            WavSeekBar(
                positionMs = smoothPositionMs,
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
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "shuffleDot"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.84f) { onToggleShuffle() },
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
                        .tactileClick(pressedScale = 0.84f) { onPrev() },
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
                        .tactileClick(pressedScale = 0.88f) { onTogglePlay() }
                        .shadow(20.dp, CircleShape, ambientColor = Color.White, spotColor = primaryColor)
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
                                (scaleIn(
                                    initialScale = 0.60f,
                                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f)
                                ) + fadeIn(tween(150))) togetherWith
                                    (scaleOut(targetScale = 0.60f, animationSpec = tween(110)) + fadeOut(tween(110)))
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
                        .tactileClick(pressedScale = 0.84f) { onNext() },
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
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "repeatDot"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.84f) { onCycleRepeat() },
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
            .background(Color.Black.copy(alpha = 0.32f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / 3f
        val pillOffset by animateDpAsState(
            targetValue = segWidth * stage.ordinal,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 440f
            ),
            label = "stagePillOffset"
        )

        // Smoothly sliding glass indicator pill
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
                    animationSpec = tween(200),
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
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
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
                            .tactileClick(pressedScale = 0.82f) { onNudgeOffset(-250L) },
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
                            .tactileClick(pressedScale = 0.82f) { onNudgeOffset(250L) },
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
        targetValue = if (isActive) 1.04f else 0.95f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "lyricScale"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = when {
            !isSynced -> 0.86f
            isActive -> 1f
            isPast -> 0.36f
            else -> 0.28f
        },
        animationSpec = tween(320, easing = FastOutSlowInEasing),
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
            .clip(RoundedCornerShape(12.dp))
            .tactileClick(enabled = isSynced, pressedScale = 0.97f) { onTap() }
            .padding(vertical = 2.dp)
    ) {
        if (isSynced && isActive && line.words.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                line.words.forEach { w ->
                    val span = (w.endMs - w.startMs).coerceAtLeast(1L).toFloat()
                    val prog = ((effectivePosMs - w.startMs).toFloat() / span).coerceIn(0f, 1f)
                    val liftPx = -5.0f * sin(prog * PI).toFloat()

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
            Text(
                text = line.text,
                color = Color.White,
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
                modifier = Modifier.animateItem(),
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
