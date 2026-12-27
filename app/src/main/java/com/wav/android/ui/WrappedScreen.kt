package com.wav.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wav.android.data.LocalStore
import com.wav.android.data.TrackStat
import com.wav.android.data.WrappedData
import com.wav.android.data.WrappedPeriodBucket
import kotlinx.coroutines.delay
import java.util.Calendar

private enum class WrappedRange { DAY, MONTH, YEAR, ALL }

private val MONTH_SHORT = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)
private val MONTH_LONG = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

private fun formatWrappedTime(sec: Long): String {
    if (sec <= 0L) return "0 min"
    if (sec < 60L) return "${sec}s"
    val mins = sec / 60L
    if (mins < 60L) return "$mins min"
    val hrs = mins / 60L
    val rem = mins % 60L
    return "${hrs}h ${rem}m"
}

private fun formatDayLabel(dayKey: String, todayKey: String, yesterdayKey: String): String {
    val parts = dayKey.split("-")
    if (parts.size != 3) return dayKey
    val mIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val dNum = parts[2].toIntOrNull() ?: 1
    val base = "$dNum ${MONTH_SHORT.getOrElse(mIdx) { parts[1] }} ${parts[0]}"
    return when (dayKey) {
        todayKey -> "Today · $base"
        yesterdayKey -> "Yesterday · $base"
        else -> base
    }
}

private fun formatMonthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val mIdx = (parts[1].toIntOrNull() ?: 1) - 1
    return "${MONTH_LONG.getOrElse(mIdx) { parts[1] }} ${parts[0]}"
}

@Composable
internal fun WrappedScreen(
    data: WrappedData,
    onReplayTrack: (TrackStat) -> Unit,
    onReset: () -> Unit,
    bottomPadding: Dp = 100.dp
) {
    val nowKeys = remember {
        val now = Calendar.getInstance()
        val yest = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val (today, month, year) = LocalStore.getLocalDateKeys(now)
        val yesterday = LocalStore.getLocalDateKeys(yest).first
        listOf(today, yesterday, month, year)
    }
    val todayKey = nowKeys[0]
    val yesterdayKey = nowKeys[1]
    val currentMonthKey = nowKeys[2]
    val currentYearKey = nowKeys[3]

    var range by remember { mutableStateOf(WrappedRange.DAY) }
    var selectedDay by remember { mutableStateOf(todayKey) }
    var selectedMonth by remember { mutableStateOf(currentMonthKey) }
    var selectedYear by remember { mutableStateOf(currentYearKey) }
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(confirmReset) {
        if (confirmReset) {
            delay(3200)
            confirmReset = false
        }
    }

    val availableDays = remember(data.daily, todayKey) {
        (setOf(todayKey) + data.daily.keys).sorted()
    }
    val availableMonths = remember(data.monthly, currentMonthKey) {
        (setOf(currentMonthKey) + data.monthly.keys).sorted()
    }
    val availableYears = remember(data.yearly, currentYearKey) {
        (setOf(currentYearKey) + data.yearly.keys).sorted()
    }

    val activeDayKey = if (selectedDay in availableDays) selectedDay else availableDays.last()
    val activeMonthKey = if (selectedMonth in availableMonths) selectedMonth else availableMonths.last()
    val activeYearKey = if (selectedYear in availableYears) selectedYear else availableYears.last()

    val bucket: WrappedPeriodBucket = when (range) {
        WrappedRange.DAY -> data.daily[activeDayKey] ?: WrappedPeriodBucket()
        WrappedRange.MONTH -> data.monthly[activeMonthKey] ?: WrappedPeriodBucket()
        WrappedRange.YEAR -> data.yearly[activeYearKey] ?: WrappedPeriodBucket()
        WrappedRange.ALL -> data.allTime
    }

    val (streakDays, _) = remember(data.daily) { LocalStore.computeListeningStreak(data.daily) }

    val topTracks = remember(bucket) {
        bucket.tracks.values
            .sortedWith(compareByDescending<TrackStat> { it.seconds }.thenByDescending { it.plays })
            .take(6)
    }

    val topArtists = remember(bucket) {
        val map = LinkedHashMap<String, Long>()
        bucket.tracks.values.forEach { t ->
            val name = t.artist.ifBlank { "Unknown Artist" }
            map[name] = (map[name] ?: 0L) + t.seconds
        }
        map.entries.sortedByDescending { it.value }.take(5)
    }

    val peakHour = remember(bucket.hours) {
        var maxIdx = -1
        var maxVal = 0
        bucket.hours.forEachIndexed { idx, v ->
            if (v > maxVal) {
                maxVal = v
                maxIdx = idx
            }
        }
        if (maxIdx >= 0) maxIdx else null
    }

    val vibeTag = when {
        peakHour == null -> "Fresh Canvas"
        peakHour in 0..4 -> "Nocturnal Audiophile"
        peakHour in 5..10 -> "Early Bird Melophile"
        peakHour in 11..16 -> "Daytime Flow State"
        else -> "Sunset & Chill"
    }

    val totalUnique = bucket.tracks.size
    val totalPlays = remember(bucket) { bucket.tracks.values.sumOf { it.plays } }

    // Navigation metadata
    val periodLabel = when (range) {
        WrappedRange.DAY -> formatDayLabel(activeDayKey, todayKey, yesterdayKey)
        WrappedRange.MONTH -> formatMonthLabel(activeMonthKey)
        WrappedRange.YEAR -> "$activeYearKey Wrapped"
        WrappedRange.ALL -> "All-Time Archive"
    }
    val canPrev = when (range) {
        WrappedRange.DAY -> availableDays.indexOf(activeDayKey) > 0
        WrappedRange.MONTH -> availableMonths.indexOf(activeMonthKey) > 0
        WrappedRange.YEAR -> availableYears.indexOf(activeYearKey) > 0
        WrappedRange.ALL -> false
    }
    val canNext = when (range) {
        WrappedRange.DAY -> availableDays.indexOf(activeDayKey) < availableDays.lastIndex
        WrappedRange.MONTH -> availableMonths.indexOf(activeMonthKey) < availableMonths.lastIndex
        WrappedRange.YEAR -> availableYears.indexOf(activeYearKey) < availableYears.lastIndex
        WrappedRange.ALL -> false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Streak + Reset
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "100% ON-DEVICE · ZERO TRACKING",
                        color = Color.White.copy(alpha = 0.46f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Instant Wrapped",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (streakDays > 0) {
                            Spacer(Modifier.width(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x28FBBF24))
                                    .border(1.dp, Color(0x55FBBF24), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "${streakDays}d Streak",
                                    color = Color(0xFFFDE68A),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .tactileClick(pressedScale = 0.92f) {
                            if (!confirmReset) {
                                confirmReset = true
                            } else {
                                confirmReset = false
                                onReset()
                            }
                        }
                        .clip(RoundedCornerShape(50))
                        .background(if (confirmReset) Color(0x44EF4444) else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (confirmReset) Color(0x88EF4444) else GlassBorder,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset",
                            tint = if (confirmReset) Color(0xFFFECACA) else Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (confirmReset) "Tap to Wipe" else "Reset",
                            color = if (confirmReset) Color(0xFFFECACA) else Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Period Switcher + Date Navigator
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, GlassTopBorder, RoundedCornerShape(20.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.30f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val tabs = listOf(
                        WrappedRange.DAY to "Day",
                        WrappedRange.MONTH to "Month",
                        WrappedRange.YEAR to "Year",
                        WrappedRange.ALL to "All Time"
                    )
                    tabs.forEach { (r, label) ->
                        val active = range == r
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClick(pressedScale = 0.94f) { range = r }
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (active) Color.White else Color.Transparent)
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else Color.White.copy(alpha = 0.68f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (range != WrappedRange.ALL) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .tactileClick(enabled = canPrev, pressedScale = 0.86f) {
                                    when (range) {
                                        WrappedRange.DAY -> selectedDay = availableDays[availableDays.indexOf(activeDayKey) - 1]
                                        WrappedRange.MONTH -> selectedMonth = availableMonths[availableMonths.indexOf(activeMonthKey) - 1]
                                        WrappedRange.YEAR -> selectedYear = availableYears[availableYears.indexOf(activeYearKey) - 1]
                                        WrappedRange.ALL -> {}
                                    }
                                }
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (canPrev) 0.10f else 0.03f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous",
                                tint = Color.White.copy(alpha = if (canPrev) 0.9f else 0.25f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(30.dp))
                    }

                    Text(
                        text = periodLabel,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (range != WrappedRange.ALL) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .tactileClick(enabled = canNext, pressedScale = 0.86f) {
                                    when (range) {
                                        WrappedRange.DAY -> selectedDay = availableDays[availableDays.indexOf(activeDayKey) + 1]
                                        WrappedRange.MONTH -> selectedMonth = availableMonths[availableMonths.indexOf(activeMonthKey) + 1]
                                        WrappedRange.YEAR -> selectedYear = availableYears[availableYears.indexOf(activeYearKey) + 1]
                                        WrappedRange.ALL -> {}
                                    }
                                }
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (canNext) 0.10f else 0.03f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next",
                                tint = Color.White.copy(alpha = if (canNext) 0.9f else 0.25f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(30.dp))
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WrappedKpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Schedule,
                    label = "Time Listened",
                    value = formatWrappedTime(bucket.totalSeconds),
                    sub = "$totalUnique tracks · $totalPlays plays"
                )
                WrappedKpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Your Vibe",
                    value = vibeTag,
                    sub = peakHour?.let { "Peak: %02d:00".format(it) } ?: "Play to unlock"
                )
            }
        }

        item {
            WrappedKpiCard(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.BarChart,
                label = "#1 Artist",
                value = topArtists.firstOrNull()?.key ?: "—",
                sub = topArtists.firstOrNull()?.let { formatWrappedTime(it.value) } ?: "Play some tracks"
            )
        }

        // Adaptive Activity Chart
        item {
            when (range) {
                WrappedRange.MONTH -> {
                    val parts = activeMonthKey.split("-")
                    val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
                    val daysInMonth = Calendar.getInstance().apply {
                        set(Calendar.YEAR, y)
                        set(Calendar.MONTH, m - 1)
                        set(Calendar.DAY_OF_MONTH, 1)
                    }.getActualMaximum(Calendar.DAY_OF_MONTH)

                    val bars = (1..daysInMonth).map { d ->
                        val k = "%04d-%02d-%02d".format(y, m, d)
                        Triple(d.toString(), k, data.daily[k]?.totalSeconds ?: 0L)
                    }
                    val maxSec = (bars.maxOfOrNull { it.third } ?: 1L).coerceAtLeast(1L)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Daily Activity", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Tap bar to inspect", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            bars.forEach { (_, k, sec) ->
                                val frac = if (sec > 0L) (sec.toFloat() / maxSec.toFloat()).coerceIn(0.14f, 1f) else 0.08f
                                val isToday = k == todayKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .tactileClick(enabled = sec > 0L || isToday, haptic = false) {
                                            selectedDay = k
                                            range = WrappedRange.DAY
                                        },
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(frac)
                                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                            .background(
                                                when {
                                                    sec > 0L && isToday -> EmeraldGlow
                                                    sec > 0L -> Color.White.copy(alpha = 0.85f)
                                                    else -> Color.White.copy(alpha = 0.11f)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("1", "8", "15", "22", daysInMonth.toString()).forEach {
                                Text(it, color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp)
                            }
                        }
                    }
                }

                WrappedRange.YEAR -> {
                    val bars = MONTH_SHORT.mapIndexed { idx, lbl ->
                        val k = "$activeYearKey-${if (idx + 1 < 10) "0${idx + 1}" else "${idx + 1}"}"
                        Triple(lbl, k, data.monthly[k]?.totalSeconds ?: 0L)
                    }
                    val maxSec = (bars.maxOfOrNull { it.third } ?: 1L).coerceAtLeast(1L)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Monthly Breakdown", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Tap month to inspect", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            bars.forEach { (lbl, k, sec) ->
                                val frac = if (sec > 0L) (sec.toFloat() / maxSec.toFloat()).coerceIn(0.14f, 1f) else 0.08f
                                val isCur = k == currentMonthKey
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .tactileClick(enabled = sec > 0L || isCur, haptic = false) {
                                            selectedMonth = k
                                            range = WrappedRange.MONTH
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(frac)
                                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                                .background(
                                                    when {
                                                        sec > 0L && isCur -> EmeraldGlow
                                                        sec > 0L -> Color.White.copy(alpha = 0.85f)
                                                        else -> Color.White.copy(alpha = 0.11f)
                                                    }
                                                )
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(lbl.take(1), color = Color.White.copy(alpha = 0.50f), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                else -> {
                    val maxHr = (bucket.hours.maxOrNull() ?: 1).coerceAtLeast(1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Text("24-Hour Listening Heatmap", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            bucket.hours.forEach { sec ->
                                val frac = if (sec > 0) (sec.toFloat() / maxHr.toFloat()).coerceIn(0.14f, 1f) else 0.08f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(frac)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(
                                            if (sec > 0) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f)
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM").forEach {
                                Text(it, color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Top Tracks
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text("Top Tracks", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (topTracks.isEmpty()) {
                    Text(
                        text = "Listen to a few tracks and your rankings will appear here.",
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topTracks.forEachIndexed { idx, stat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClick(pressedScale = 0.97f) { onReplayTrack(stat) }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(20.dp)
                                )
                                AsyncImage(
                                    model = stat.thumbnailUrl,
                                    contentDescription = stat.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GlassCard)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stat.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stat.artist,
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatWrappedTime(stat.seconds),
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Artists
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text("Top Artists", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                if (topArtists.isEmpty()) {
                    Text(
                        text = "No artist stats for this period yet.",
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    val topSec = topArtists.first().value.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        topArtists.forEachIndexed { idx, (artist, sec) ->
                            val frac = (sec.toFloat() / topSec.toFloat()).coerceIn(0.12f, 1f)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${idx + 1}. $artist",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatWrappedTime(sec),
                                        color = Color.White.copy(alpha = 0.58f),
                                        fontSize = 11.5.sp
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(if (idx == 0) EmeraldGlow else Color.White.copy(alpha = 0.82f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun WrappedKpiCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    sub: String
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, GlassTopBorder, RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.62f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = sub,
            color = Color.White.copy(alpha = 0.48f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
