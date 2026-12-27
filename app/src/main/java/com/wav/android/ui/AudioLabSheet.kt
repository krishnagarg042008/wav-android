package com.wav.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wav.android.data.AudioLabPresets
import com.wav.android.data.AudioLabSettings
import kotlin.math.roundToInt

private val BAND_LABELS = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
private val BAND_HINTS = listOf("Sub Bass", "Warmth", "Vocals", "Presence", "Air / Sparkle")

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
                    0.0f to Color(0xFF1A2038),
                    0.45f to Color(0xFF0E101A),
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
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Audio Lab",
                            tint = EmeraldGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Audio Lab",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isLocalTrack) "Hardware DSP · Local Audio" else "Web Audio DSP · YT Stream",
                            color = Color.White.copy(alpha = 0.55f),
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
                        .border(1.dp, GlassBorder, CircleShape),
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
                // Master EQ Toggle + Presets
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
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
                                    tint = if (settings.enabled) EmeraldGlow else Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("EQ & Sound Engine", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (settings.enabled) "Active · ${settings.presetName}" else "Bypassed (Original Audio)",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            Switch(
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
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = EmeraldGlow,
                                    uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.16f)
                                )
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

                // 5-Band Graphic Equalizer
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (settings.enabled) 1f else 0.56f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("5-Band Equalizer", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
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
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Reset", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        BAND_LABELS.forEachIndexed { idx, freq ->
                            val db = settings.bandsDb.getOrElse(idx) { 0f }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(freq, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(6.dp))
                                        Text(BAND_HINTS[idx], color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
                                    }
                                    Text(
                                        text = "%+.1f dB".format(db),
                                        color = if (db == 0f) Color.White.copy(alpha = 0.55f) else EmeraldGlow,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Slider(
                                    value = db,
                                    onValueChange = { v ->
                                        val snapped = (v * 2f).roundToInt() / 2f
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
                                    },
                                    valueRange = -12f..12f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = if (settings.enabled) EmeraldGlow else Color.White.copy(alpha = 0.4f),
                                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                                    )
                                )
                            }
                        }

                        // Bass Boost + Loudness Leveler
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Bass Boost", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${settings.bassBoost.roundToInt()}%",
                                color = if (settings.bassBoost > 0f) EmeraldGlow else Color.White.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Slider(
                            value = settings.bassBoost,
                            onValueChange = { v ->
                                onUpdateSettings {
                                    it.copy(
                                        enabled = true,
                                        presetName = "Custom",
                                        bassBoost = v.roundToInt().toFloat()
                                    )
                                }
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = EmeraldGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Loudness Leveler", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Smooths volume jumps between quiet & loud songs",
                                    color = Color.White.copy(alpha = 0.50f),
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = settings.loudnessEnabled,
                                onCheckedChange = { on ->
                                    onUpdateSettings {
                                        it.copy(
                                            enabled = if (on) true else it.enabled,
                                            presetName = "Custom",
                                            loudnessEnabled = on
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = EmeraldGlow,
                                    uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                // Speed & Tape Pitch Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (settings.enabled) 1f else 0.56f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Speed & Vibe", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "%.2fx".format(settings.speed),
                                color = if (settings.speed != 1.0f) EmeraldGlow else Color.White.copy(alpha = 0.65f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0.85f to "0.85x Slowed",
                                1.0f to "1.0x",
                                1.15f to "1.15x",
                                1.25f to "1.25x"
                            ).forEach { (spd, lbl) ->
                                val active = kotlin.math.abs(settings.speed - spd) < 0.015f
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
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        color = if (active) Color.Black else Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Slider(
                            value = settings.speed,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings {
                                    it.copy(
                                        enabled = true,
                                        presetName = "Custom",
                                        speed = snapped
                                    )
                                }
                            },
                            valueRange = 0.75f..1.50f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = EmeraldGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tape Pitch Shift", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Drop pitch with speed for authentic slowed vibe",
                                    color = Color.White.copy(alpha = 0.50f),
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = !settings.preservesPitch,
                                onCheckedChange = { tape ->
                                    onUpdateSettings {
                                        it.copy(
                                            enabled = if (tape) true else it.enabled,
                                            presetName = if (tape) "Custom" else it.presetName,
                                            preservesPitch = !tape
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = EmeraldGlow,
                                    uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                // Sleep Timer Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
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
                                Text("Sleep Timer", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            }
                            val statusText = when {
                                sleepAfterTrack -> "After this track"
                                sleepRemainingSec > 0 -> "%d:%02d left".format(sleepRemainingSec / 60, sleepRemainingSec % 60)
                                else -> "Off"
                            }
                            Text(
                                text = statusText,
                                color = if (sleepAfterTrack || sleepRemainingSec > 0) EmeraldGlow else Color.White.copy(alpha = 0.50f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Softly fades volume out over the final 10 seconds",
                            color = Color.White.copy(alpha = 0.48f),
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

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
