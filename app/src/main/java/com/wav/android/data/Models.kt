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
    HOME, SEARCH, LIBRARY
}
