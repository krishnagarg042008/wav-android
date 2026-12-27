package com.wav.android.data

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationText: String = "",
    val thumbnailUrl: String = ""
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
