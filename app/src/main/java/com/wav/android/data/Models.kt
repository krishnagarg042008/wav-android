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

data class StreamResult(
    val url: String,
    val userAgent: String,
    val durationMs: Long = 0L,
    val isHls: Boolean = false,
    val clientLabel: String = "",
    val sourceClient: String = ""
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val source: String
)

enum class AppTab {
    HOME, SEARCH, LIBRARY
}
