package com.wav.android.ui

import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.wav.android.data.LyricLine
import com.wav.android.viewmodel.PlayerUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun StandByScreen(
    state: PlayerUiState,
    isLiked: Boolean,
    positionState: State<Long>,
    primaryColor: Color,
    secondaryColor: Color,
    onExit: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleLike: () -> Unit
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    val view = LocalView.current
    val tiltState = rememberTiltState(enabled = true)

    // Keep screen awake & enter true fullscreen immersive mode while in StandBy
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Live editorial desk clock
    var timeText by remember { mutableStateOf("") }
    var amPmText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("h:mm", Locale.getDefault())
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        while (true) {
            val now = Date()
            timeText = timeFmt.format(now)
            amPmText = amPmFmt.format(now).uppercase(Locale.getDefault())
            dateText = dateFmt.format(now)
            delay(10_000L)
        }
    }

    // Auto-dim secondary chrome gently after 5s of idle (tap anywhere to wake)
    var wakeTick by remember { mutableIntStateOf(0) }
    var chromeAwake by remember { mutableStateOf(true) }
    LaunchedEffect(wakeTick) {
        chromeAwake = true
        delay(5_500L)
        chromeAwake = false
    }
    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeAwake) 1f else 0.34f,
        animationSpec = tween(500),
        label = "standbyChromeAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030306))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { wakeTick++ }
    ) {
        // Deep OLED-friendly blurred artwork ambient wash
        if (track.thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(100.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .alpha(0.38f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xCC040408),
                        0.45f to primaryColor.copy(alpha = 0.24f),
                        1.0f to secondaryColor.copy(alpha = 0.38f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99040408))
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 30.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT PANEL (~42%): Luxury Desk Clock + 3D Tilted Artwork + Minimal Controls
            Column(
                modifier = Modifier
                    .weight(0.43f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Editorial Desk Clock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1.5).sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = amPmText,
                            color = EmeraldGlow.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Text(
                        text = dateText,
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                // Artwork + Track Info Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .luxuryTiltAndShine(tiltState = tiltState, cornerRadius = 22.dp, maxTiltDeg = 7.5f)
                            .background(GlassCard)
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier.size(40.dp)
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

                    Spacer(Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            maxLines = 2,
                            lineHeight = 22.sp,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = track.artist,
                            color = Color.White.copy(alpha = 0.64f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        if (state.isPlaying) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiveMiniBars(color = EmeraldGlow)
                                Text(
                                    text = if (track.isLocal && track.formatBadge.isNotBlank()) track.formatBadge else "LIVE",
                                    color = EmeraldGlow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }

                // Minimal Glass Controls Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(chromeAlpha)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, GlassTopBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .tactileClick(pressedScale = 0.85f) {
                                wakeTick++
                                onToggleLike()
                            }
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) HeartRed else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .tactileClick(pressedScale = 0.85f) {
                                wakeTick++
                                onPrev()
                            }
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .tactileClick(pressedScale = 0.88f) {
                                wakeTick++
                                onTogglePlay()
                            }
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            AnimatedContent(
                                targetState = state.isPlaying,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.7f) + fadeIn(tween(140))) togetherWith
                                        (scaleOut(targetScale = 0.7f) + fadeOut(tween(110)))
                                },
                                label = "standbyPlay"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.Black,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .tactileClick(pressedScale = 0.85f) {
                                wakeTick++
                                onNext()
                            }
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // RIGHT PANEL (~57%): Live 60fps Word-by-Word Lyrics OR Editorial Waveform Stage
            Box(
                modifier = Modifier
                    .weight(0.57f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(1.dp, GlassTopBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                val lyrics = state.lyrics
                if (lyrics != null && lyrics.lines.isNotEmpty()) {
                    StandByLyricsPane(
                        lines = lyrics.lines,
                        isSynced = lyrics.isSynced,
                        lyricsOffsetMs = state.lyricsOffsetMs,
                        positionState = positionState,
                        onSeek = {
                            wakeTick++
                            onSeek(it)
                        }
                    )
                } else {
                    // Minimal Zen Fallback when track has no lyrics
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "ZEN STANDBY",
                            color = EmeraldGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 2,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = track.artist,
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(22.dp))
                        WavWaveformSeekBar(
                            trackId = track.id,
                            positionState = positionState,
                            durationMs = state.durationMs,
                            accentColor = primaryColor,
                            barHeight = 44.dp,
                            onSeek = {
                                wakeTick++
                                onSeek(it)
                            }
                        )
                        val upNext = state.queue.getOrNull(state.currentIndex + 1)
                        if (upNext != null) {
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "UP NEXT · ${upNext.title} — ${upNext.artist}",
                                color = Color.White.copy(alpha = 0.46f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Subtle Top-Right Exit Pill
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 16.dp)
                .alpha(chromeAlpha)
                .size(36.dp)
                .tactileClick(pressedScale = 0.86f) { onExit() }
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, GlassTopBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Exit StandBy",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StandByLyricsPane(
    lines: List<LyricLine>,
    isSynced: Boolean,
    lyricsOffsetMs: Long,
    positionState: State<Long>,
    onSeek: (Long) -> Unit
) {
    val activeIdx by remember(lines, isSynced, lyricsOffsetMs) {
        derivedStateOf {
            if (!isSynced) -1
            else {
                val eff = positionState.value + lyricsOffsetMs
                lines.indexOfLast { it.timeMs <= eff + 100L }
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem(index = activeIdx, scrollOffset = 0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.14f to Color.Black,
                        0.82f to Color.Black,
                        1.0f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 70.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            itemsIndexed(lines) { idx, line ->
                val isActive = idx == activeIdx
                val isPast = activeIdx >= 0 && idx < activeIdx
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.03f else 0.93f,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    label = "sbScale"
                )
                val alpha by animateFloatAsState(
                    targetValue = when {
                        !isSynced -> 0.85f
                        isActive -> 1f
                        isPast -> 0.34f
                        else -> 0.25f
                    },
                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                    label = "sbAlpha"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = if (isSynced && isActive && line.words.isNotEmpty()) 1f else alpha
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = isSynced) {
                            onSeek((line.timeMs - lyricsOffsetMs).coerceAtLeast(0L))
                        }
                        .padding(vertical = 2.dp)
                ) {
                    if (isSynced && isActive && line.words.isNotEmpty()) {
                        val effMs = positionState.value + lyricsOffsetMs
                        val styled = buildAnnotatedString {
                            line.words.forEachIndexed { wIdx, w ->
                                if (wIdx > 0) append(" ")
                                val span = (w.endMs - w.startMs).coerceAtLeast(1L).toFloat()
                                val t = ((effMs - w.startMs).toFloat() / span).coerceIn(0f, 1f)
                                val eased = t * t * (3f - 2f * t)
                                val a = 0.32f + 0.68f * eased
                                withStyle(SpanStyle(color = Color.White.copy(alpha = a))) {
                                    append(w.text)
                                }
                            }
                        }
                        Text(
                            text = styled,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 33.sp
                        )
                    } else {
                        Text(
                            text = line.text,
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 33.sp
                        )
                    }
                }
            }
        }
    }
}
