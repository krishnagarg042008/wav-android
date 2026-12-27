package com.wav.android.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wav.android.data.AudioLabPresets
import com.wav.android.data.AudioLabSettings
import kotlin.math.abs
import kotlin.math.roundToInt

private val BAND_SHORT = listOf("60", "230", "910", "3.6k", "14k")
private val BAND_UNIT = listOf("Hz", "Hz", "Hz", "Hz", "Hz")

@Composable
internal fun GlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) EmeraldGlow else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(220),
        label = "toggleTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "toggleThumb"
    )

    Box(
        modifier = Modifier
            .width(48.dp)
            .height(28.dp)
            .tactileClick(pressedScale = 0.94f) { onCheckedChange(!checked) }
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(
                1.dp,
                if (checked) EmeraldGlow.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(50)
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) Color(0xFF061510) else Color.White.copy(alpha = 0.92f))
        )
    }
}

@Composable
private fun GlassHorizontalSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    activeColor: Color = EmeraldGlow,
    onValueChange: (Float) -> Unit
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun updateFromX(x: Float) {
                        val f = (x / widthPx).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * span)
                    }
                    updateFromX(down.position.x)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        updateFromX(ch.position.x)
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(activeColor.copy(alpha = 0.65f), activeColor)
                        )
                    )
            )
        }
        // Subtle glowing pill knob
        Box(
            modifier = Modifier
                .fillMaxWidth(frac.coerceAtLeast(0.04f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, activeColor.copy(alpha = 0.55f), CircleShape)
            )
        }
    }
}

@Composable
private fun VerticalEqFader(
    freqLabel: String,
    db: Float,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Float) -> Unit
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val norm = ((db + 12f) / 24f).coerceIn(0f, 1f) // 0 = -12dB, 0.5 = 0dB, 1 = +12dB

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (db > 0f) "+${db.roundToInt()}" else "${db.roundToInt()}",
            color = when {
                !enabled -> Color.White.copy(alpha = 0.35f)
                abs(db) > 0.2f -> EmeraldGlow
                else -> Color.White.copy(alpha = 0.55f)
            },
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .width(40.dp)
                .height(152.dp)
                .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun updateFromY(y: Float) {
                            val f = 1f - (y / heightPx).coerceIn(0f, 1f)
                            val rawDb = -12f + f * 24f
                            val snapped = (rawDb * 2f).roundToInt() / 2f
                            onChange(snapped.coerceIn(-12f, 12f))
                        }
                        updateFromY(down.position.y)
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            updateFromY(ch.position.y)
                            ch.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // 0dB center reference tick
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.22f))
            )

            // Vertical glass rail
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.11f))
            ) {
                // Active fill from bottom up to thumb
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(norm.coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (enabled) {
                                Brush.verticalGradient(
                                    listOf(EmeraldGlow, EmeraldGlow.copy(alpha = 0.35f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.12f))
                                )
                            }
                        )
                )
            }

            // Sliding white studio cap
            val capY = (1f - norm) * 134f
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = capY.dp)
                    .width(24.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (enabled) Color.White else Color.White.copy(alpha = 0.65f))
                    .border(
                        1.5.dp,
                        if (enabled && abs(db) > 0.2f) EmeraldGlow else Color.Black.copy(alpha = 0.25f),
                        RoundedCornerShape(50)
                    )
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = freqLabel,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun AudioLabOverlay(
    settings: AudioLabSettings,
    isLocalTrack: Boolean,
    sleepRemainingSec: Int,
    sleepAfterTrack: Boolean,
    onClose: () -> Unit,
    onApplyPreset: (String) -> Unit,
    onUpdateSettings: ((AudioLabSettings) -> AudioLabSettings) -> Unit,
    onSetSleepTimer: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF171E34),
                    0.45f to Color(0xFF0B0D16),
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
            // Header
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
                            .background(Color.White.copy(alpha = 0.11f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Audio Lab",
                            tint = EmeraldGlow,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Audio Lab",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            text = if (isLocalTrack) "Hardware DSP · Local Audio" else "Web Audio DSP · YT Stream",
                            color = Color.White.copy(alpha = 0.52f),
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .tactileClick(pressedScale = 0.86f) { onClose() }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, GlassTopBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Master Engine Toggle + Presets
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(24.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Equalizer,
                                    contentDescription = null,
                                    tint = if (settings.enabled) EmeraldGlow else Color.White.copy(alpha = 0.48f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("EQ & Sound Engine", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (settings.enabled) "Active · ${settings.presetName}" else "Bypassed (Original Audio)",
                                        color = if (settings.enabled) EmeraldGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.50f),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            GlassToggle(
                                checked = settings.enabled,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        onUpdateSettings { it.copy(enabled = true) }
                                    } else {
                                        onUpdateSettings {
                                            AudioLabSettings(
                                                enabled = false,
                                                presetName = "Flat",
                                                bandsDb = listOf(0f, 0f, 0f, 0f, 0f),
                                                bassBoost = 0f,
                                                loudnessEnabled = false,
                                                speed = 1.0f,
                                                preservesPitch = true
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AudioLabPresets.all, key = { it.first }) { (name, _) ->
                                val selected = settings.presetName == name && (name == "Flat" || settings.enabled)
                                Box(
                                    modifier = Modifier
                                        .tactileClick(pressedScale = 0.94f) { onApplyPreset(name) }
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
                                        .border(
                                            1.dp,
                                            if (selected) Color.White else GlassBorder,
                                            RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = name,
                                        color = if (selected) Color.Black else Color.White.copy(alpha = 0.82f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Vertical 5-Band Studio Fader Console + Bass Boost + Loudness
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (settings.enabled) 1f else 0.54f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(24.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("5-Band Studio EQ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Drag faders · -12 dB to +12 dB", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .tactileClick(pressedScale = 0.92f) {
                                        onUpdateSettings {
                                            it.copy(
                                                presetName = "Flat",
                                                bandsDb = listOf(0f, 0f, 0f, 0f, 0f),
                                                bassBoost = 0f
                                            )
                                        }
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text("Reset", color = Color.White.copy(alpha = 0.80f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BAND_SHORT.forEachIndexed { idx, lbl ->
                                val db = settings.bandsDb.getOrElse(idx) { 0f }
                                VerticalEqFader(
                                    freqLabel = lbl,
                                    db = db,
                                    enabled = settings.enabled,
                                    modifier = Modifier.weight(1f),
                                    onChange = { snapped ->
                                        onUpdateSettings { cur ->
                                            val nextBands = cur.bandsDb.toMutableList()
                                            while (nextBands.size < 5) nextBands.add(0f)
                                            nextBands[idx] = snapped
                                            cur.copy(
                                                enabled = true,
                                                presetName = "Custom",
                                                bandsDb = nextBands
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        // Bass Boost
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sub-Bass Boost", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${settings.bassBoost.roundToInt()}%",
                                color = if (settings.bassBoost > 0f && settings.enabled) EmeraldGlow else Color.White.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        GlassHorizontalSlider(
                            value = settings.bassBoost,
                            valueRange = 0f..100f,
                            onValueChange = { v ->
                                onUpdateSettings {
                                    it.copy(
                                        enabled = true,
                                        presetName = "Custom",
                                        bassBoost = v.roundToInt().toFloat()
                                    )
                                }
                            }
                        )

                        Spacer(Modifier.height(12.dp))

                        // Loudness Leveler
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Loudness Leveler", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Smooths volume jumps between quiet & loud tracks",
                                    color = Color.White.copy(alpha = 0.48f),
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            GlassToggle(
                                checked = settings.loudnessEnabled,
                                onCheckedChange = { on ->
                                    onUpdateSettings {
                                        it.copy(
                                            enabled = if (on) true else it.enabled,
                                            presetName = "Custom",
                                            loudnessEnabled = on
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // Speed & Tape Pitch Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (settings.enabled) 1f else 0.54f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(24.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Speed & Vibe", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "%.2fx".format(settings.speed),
                                color = if (settings.speed != 1.0f && settings.enabled) EmeraldGlow else Color.White.copy(alpha = 0.65f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0.85f to "0.85x Slow",
                                1.0f to "1.0x",
                                1.15f to "1.15x",
                                1.25f to "1.25x"
                            ).forEach { (spd, lbl) ->
                                val active = abs(settings.speed - spd) < 0.015f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactileClick(pressedScale = 0.94f) {
                                            onUpdateSettings {
                                                it.copy(
                                                    enabled = if (spd != 1.0f) true else it.enabled,
                                                    presetName = if (spd != 1.0f) "Custom" else it.presetName,
                                                    speed = spd
                                                )
                                            }
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        color = if (active) Color.Black else Color.White.copy(alpha = 0.80f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        GlassHorizontalSlider(
                            value = settings.speed,
                            valueRange = 0.75f..1.50f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings {
                                    it.copy(
                                        enabled = true,
                                        presetName = "Custom",
                                        speed = snapped
                                    )
                                }
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tape Pitch Shift", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Drop pitch with speed for slowed + warm feel",
                                    color = Color.White.copy(alpha = 0.48f),
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            GlassToggle(
                                checked = !settings.preservesPitch,
                                onCheckedChange = { tape ->
                                    onUpdateSettings {
                                        it.copy(
                                            enabled = if (tape) true else it.enabled,
                                            presetName = "Custom",
                                            preservesPitch = !tape
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // Sleep Timer Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(24.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = Color(0xFFA5B4FC), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sleep Timer", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            val statusText = when {
                                sleepAfterTrack -> "After this track"
                                sleepRemainingSec > 0 -> "%d:%02d left".format(sleepRemainingSec / 60, sleepRemainingSec % 60)
                                else -> "Off"
                            }
                            Text(
                                text = statusText,
                                color = if (sleepAfterTrack || sleepRemainingSec > 0) EmeraldGlow else Color.White.copy(alpha = 0.48f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Softly fades volume out over the final 10 seconds",
                            color = Color.White.copy(alpha = 0.46f),
                            fontSize = 11.sp
                        )

                        Spacer(Modifier.height(12.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val opts = listOf(
                                0 to "Off",
                                15 to "15 min",
                                30 to "30 min",
                                45 to "45 min",
                                60 to "60 min",
                                -1 to "End of Track"
                            )
                            items(opts, key = { it.first }) { (mins, lbl) ->
                                val active = when {
                                    mins == 0 -> !sleepAfterTrack && sleepRemainingSec == 0
                                    mins < 0 -> sleepAfterTrack
                                    else -> !sleepAfterTrack && sleepRemainingSec > (mins - 1) * 60 && sleepRemainingSec <= mins * 60
                                }
                                Box(
                                    modifier = Modifier
                                        .tactileClick(pressedScale = 0.94f) { onSetSleepTimer(mins) }
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, if (active) Color.White else GlassBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        color = if (active) Color.Black else Color.White.copy(alpha = 0.80f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
