package com.wav.android.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Low-pass filtered phone tilt sensor (-1f..1f on X and Y).
 * Returns State<Offset> so callers can read it exclusively inside graphicsLayer / drawWithContent
 * with ZERO Compose recompositions.
 */
@Composable
internal fun rememberTiltState(enabled: Boolean = true): State<Offset> {
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(enabled, isLandscape) {
        if (!enabled) {
            tiltState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sm == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothX = 0f
        var smoothY = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values[0]
                val gy = event.values[1]

                // Normalize around natural handheld viewing angle
                val targetX: Float
                val targetY: Float
                if (isLandscape) {
                    targetX = (gy / 5.2f).coerceIn(-1f, 1f)
                    targetY = ((gx - 5.5f) / 4.8f).coerceIn(-1f, 1f)
                } else {
                    targetX = (gx / 5.2f).coerceIn(-1f, 1f)
                    targetY = ((gy - 6.2f) / 4.6f).coerceIn(-1f, 1f)
                }

                // Smooth exponential moving average for silky physical feel
                smoothX += 0.12f * (targetX - smoothX)
                smoothY += 0.12f * (targetY - smoothY)

                if (kotlin.math.abs(smoothX - tiltState.value.x) > 0.004f ||
                    kotlin.math.abs(smoothY - tiltState.value.y) > 0.004f
                ) {
                    tiltState.value = Offset(smoothX, smoothY)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sm.unregisterListener(listener)
        }
    }

    return tiltState
}

/**
 * Applies physical 3D perspective tilt + drifting specular glass shine driven by tiltState.
 */
@Composable
internal fun Modifier.luxuryTiltAndShine(
    tiltState: State<Offset>,
    cornerRadius: Dp = 28.dp,
    maxTiltDeg: Float = 8.5f
): Modifier = this
    .graphicsLayer {
        val t = tiltState.value
        rotationY = (t.x * maxTiltDeg).coerceIn(-maxTiltDeg, maxTiltDeg)
        rotationX = (-t.y * maxTiltDeg).coerceIn(-maxTiltDeg, maxTiltDeg)
        cameraDistance = 14f * density
    }
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithContent {
        drawContent()
        val t = tiltState.value
        val cx = size.width * (0.50f - t.x * 0.42f)
        val cy = size.height * (0.34f - t.y * 0.36f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.maxDimension * 0.78f
            )
        )
        val shift = (t.x - t.y) * size.width * 0.32f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.13f),
                    Color.Transparent
                ),
                start = Offset(shift - size.width * 0.22f, 0f),
                end = Offset(shift + size.width * 0.62f, size.height)
            )
        )
    }

/**
 * Sculpted 48-bar acoustic waveform seekbar.
 * - Deterministic per-track musical silhouette
 * - Reads positionState.value directly inside Canvas (60fps glide, zero layout overhead)
 * - Interactive wave-magnification around finger while scrubbing
 */
@Composable
internal fun WavWaveformSeekBar(
    trackId: String,
    positionState: State<Long>,
    durationMs: Long,
    accentColor: Color,
    barHeight: Dp = 36.dp,
    showTimes: Boolean = true,
    onSeek: (Long) -> Unit
) {
    val maxMs = durationMs.coerceAtLeast(1_000L)
    val view = LocalView.current

    var dragging by remember { mutableStateOf(false) }
    var dragPosMs by remember { mutableLongStateOf(0L) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    val bars = remember(trackId) {
        var seed = trackId.hashCode().toLong() * 2654435761L
        if (seed == 0L) seed = 0x5DEECE66DL
        List(48) { idx ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val rand = ((seed ushr 16) and 0xFFFFL).toFloat() / 65535f
            val env = 0.44f + 0.56f * sin((idx.toFloat() / 47f) * PI).toFloat()
            val wave = 0.5f + 0.5f * sin(idx * 0.54f + rand * 1.5f)
            (0.20f + 0.80f * (rand * 0.42f + wave * 0.58f) * env).coerceIn(0.18f, 1.0f)
        }
    }

    val displaySec by remember {
        derivedStateOf {
            val ms = if (dragging) dragPosMs else positionState.value
            (ms / 1000L).coerceAtLeast(0L)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(maxMs) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragging = true
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        var curF = (down.position.x / barWidthPx).coerceIn(0f, 1f)
                        dragFrac = curF
                        dragPosMs = (curF * maxMs).toLong()
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSeek(dragPosMs)
                                dragging = false
                                break
                            }
                            curF = (ch.position.x / barWidthPx).coerceIn(0f, 1f)
                            dragFrac = curF
                            dragPosMs = (curF * maxMs).toLong()
                            ch.consume()
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = bars.size
                val totalW = size.width.coerceAtLeast(1f)
                val totalH = size.height.coerceAtLeast(1f)
                val slotW = totalW / count
                val barW = (slotW * 0.56f).coerceIn(2.2f, 8.5f)
                val radius = CornerRadius(barW / 2f, barW / 2f)

                val curMs = if (dragging) dragPosMs else positionState.value
                val frac = (curMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
                val headFloat = frac * count
                val headIdx = headFloat.toInt().coerceIn(0, count - 1)

                val headColor = Color(
                    red = (accentColor.red * 0.45f + 0.55f).coerceIn(0f, 1f),
                    green = (accentColor.green * 0.45f + 0.55f).coerceIn(0f, 1f),
                    blue = (accentColor.blue * 0.45f + 0.55f).coerceIn(0f, 1f),
                    alpha = 1f
                )

                for (i in 0 until count) {
                    val baseAmp = bars[i]
                    val distFromFinger = if (dragging) {
                        val barCenterF = (i + 0.5f) / count.toFloat()
                        val d = (barCenterF - dragFrac) * 9.5f
                        exp(-d * d)
                    } else 0f

                    val headBoost = if (i == headIdx) 0.14f else 0f
                    val amp = (baseAmp * (0.76f + 0.24f * distFromFinger) + headBoost).coerceIn(0.16f, 1.0f)
                    val h = totalH * amp
                    val top = (totalH - h) / 2f
                    val left = i * slotW + (slotW - barW) / 2f

                    val barColor = when {
                        i < headIdx -> Color.White.copy(alpha = 0.94f)
                        i == headIdx -> if (dragging) EmeraldGlow else headColor
                        else -> Color.White.copy(alpha = 0.22f)
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, top),
                        size = Size(barW, h),
                        cornerRadius = radius
                    )
                }
            }
        }

        if (showTimes) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMs(displaySec * 1000L),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatMs(durationMs),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
