package com.wav.android.data

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationText: String = "",
    val thumbnailUrl: String = "",
    val isLocal: Boolean = false,
    val localUri: String = "",
    val formatBadge: String = ""
)

data class HomeShelf(
    val title: String,
    val tracks: List<Track>
)

data class UserPlaylist(
    val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val tracks: List<Track> = emptyList()
)

data class TrackStat(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String = "",
    val seconds: Long = 0L,
    val plays: Int = 0,
    val lastPlayed: Long = 0L
)

data class WrappedPeriodBucket(
    val totalSeconds: Long = 0L,
    val hours: List<Int> = List(24) { 0 },
    val tracks: Map<String, TrackStat> = emptyMap()
)

data class WrappedData(
    val allTime: WrappedPeriodBucket = WrappedPeriodBucket(),
    val daily: Map<String, WrappedPeriodBucket> = emptyMap(),
    val monthly: Map<String, WrappedPeriodBucket> = emptyMap(),
    val yearly: Map<String, WrappedPeriodBucket> = emptyMap()
)

data class AudioLabSettings(
    val enabled: Boolean = false,
    val presetName: String = "Flat",
    val bandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f), // 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12)
    val bassBoost: Float = 0f, // 0..100
    val loudnessEnabled: Boolean = false,
    val speed: Float = 1.0f, // 0.75..1.50
    val preservesPitch: Boolean = true
)

object AudioLabPresets {
    val all: List<Pair<String, AudioLabSettings>> = listOf(
        "Flat" to AudioLabSettings(
            enabled = false,
            presetName = "Flat",
            bandsDb = listOf(0f, 0f, 0f, 0f, 0f),
            bassBoost = 0f,
            loudnessEnabled = false,
            speed = 1.0f,
            preservesPitch = true
        ),
        "Bass Boost" to AudioLabSettings(
            enabled = true,
            presetName = "Bass Boost",
            bandsDb = listOf(6.5f, 3.5f, 0f, 1.0f, 2.0f),
            bassBoost = 55f,
            loudnessEnabled = true,
            speed = 1.0f,
            preservesPitch = true
        ),
        "Vocal" to AudioLabSettings(
            enabled = true,
            presetName = "Vocal",
            bandsDb = listOf(-2.0f, 1.0f, 4.5f, 3.5f, 1.5f),
            bassBoost = 0f,
            loudnessEnabled = false,
            speed = 1.0f,
            preservesPitch = true
        ),
        "Late Night" to AudioLabSettings(
            enabled = true,
            presetName = "Late Night",
            bandsDb = listOf(3.0f, 2.0f, 0.5f, -1.5f, -2.5f),
            bassBoost = 25f,
            loudnessEnabled = true,
            speed = 1.0f,
            preservesPitch = true
        ),
        "Studio V" to AudioLabSettings(
            enabled = true,
            presetName = "Studio V",
            bandsDb = listOf(5.0f, 1.5f, -1.5f, 3.0f, 5.0f),
            bassBoost = 30f,
            loudnessEnabled = false,
            speed = 1.0f,
            preservesPitch = true
        ),
        "Slowed + Warm" to AudioLabSettings(
            enabled = true,
            presetName = "Slowed + Warm",
            bandsDb = listOf(4.0f, 2.5f, 0f, -1.0f, -2.0f),
            bassBoost = 35f,
            loudnessEnabled = true,
            speed = 0.85f,
            preservesPitch = false
        )
    )
}

data class LyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class LyricLine(
    val timeMs: Long,
    val endTimeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList()
)

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val hasExactWordTiming: Boolean = false,
    val source: String
)

enum class AppTab {
    HOME, SEARCH, LIBRARY, WRAPPED
}
