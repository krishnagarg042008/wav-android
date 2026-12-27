package com.wav.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object YtMusicRepository {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var webVisitorData: String = ""

    private const val WEB_REMIX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private fun webRemixContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB_REMIX")
            put("clientVersion", "1.20250101.01.00")
            put("hl", "en")
            put("gl", "IN")
            if (webVisitorData.isNotBlank()) {
                put("visitorData", webVisitorData)
            }
        })
    }

    private fun captureWebVisitorData(root: JSONObject?) {
        val vd = root?.optJSONObject("responseContext")?.optString("visitorData", "").orEmpty()
        if (vd.isNotBlank()) webVisitorData = vd
    }

    suspend fun getHomeShelves(): List<HomeShelf> = coroutineScope {
        val queries = listOf(
            "Trending Now" to "top trending hindi punjabi songs 2026",
            "Punjabi Bangers" to "karan aujla ap dhillon diljit dosanjh hits",
            "Bollywood Vibes" to "arijit singh pritam top romantic songs",
            "Late Night Chill" to "lofi chill indie hindi night drive"
        )
        queries.map { (shelfTitle, q) ->
            async(Dispatchers.IO) {
                val tracks = runCatching { searchTracks(q, limit = 12) }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) HomeShelf(shelfTitle, tracks) else null
            }
        }.awaitAll().filterNotNull()
    }

    suspend fun getPersonalizedHomeShelves(
        topArtists: List<String>,
        seedTracks: List<Track>
    ): List<HomeShelf> = coroutineScope {
        if (topArtists.isEmpty() && seedTracks.isEmpty()) {
            return@coroutineScope getHomeShelves()
        }

        val tasks = mutableListOf<kotlinx.coroutines.Deferred<HomeShelf?>>()

        // 1. Real YT Music Up Next radio based on user's top/recent seed track
        val seed1 = seedTracks.firstOrNull()
        if (seed1 != null) {
            tasks.add(async(Dispatchers.IO) {
                val radio = runCatching { getUpNext(seed1.id, limit = 14) }.getOrDefault(emptyList())
                val tracks = if (radio.size >= 4) radio
                else runCatching { searchTracks("${seed1.artist} best songs", limit = 12) }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) HomeShelf("Picked For You", tracks) else null
            })
        }

        // 2. Top Artist deep shelf
        val artist1 = topArtists.getOrNull(0)
        if (!artist1.isNullOrBlank()) {
            tasks.add(async(Dispatchers.IO) {
                val tracks = runCatching { searchTracks("$artist1 top hits songs", limit = 12) }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) HomeShelf("More From $artist1", tracks) else null
            })
        }

        // 3. Second seed similarity radio OR second artist shelf
        val seed2 = seedTracks.getOrNull(1)
        val artist2 = topArtists.getOrNull(1)
        if (seed2 != null) {
            val shortTitle = if (seed2.title.length > 22) seed2.title.take(22).trimEnd() + "…" else seed2.title
            tasks.add(async(Dispatchers.IO) {
                val radio = runCatching { getUpNext(seed2.id, limit = 12) }.getOrDefault(emptyList())
                if (radio.isNotEmpty()) HomeShelf("Similar To $shortTitle", radio) else null
            })
        } else if (!artist2.isNullOrBlank()) {
            tasks.add(async(Dispatchers.IO) {
                val tracks = runCatching { searchTracks("$artist2 best songs mix", limit = 12) }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) HomeShelf("Because You Play $artist2", tracks) else null
            })
        }

        // 4. Second/Third artist or taste-blended discovery shelf
        val blendArtist = if (seed2 != null && !artist2.isNullOrBlank()) artist2 else topArtists.getOrNull(2)
        if (!blendArtist.isNullOrBlank()) {
            tasks.add(async(Dispatchers.IO) {
                val tracks = runCatching { searchTracks("$blendArtist songs mix", limit = 12) }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) HomeShelf("Because You Play $blendArtist", tracks) else null
            })
        }

        // 5. Fresh discovery anchored in user's top artists
        tasks.add(async(Dispatchers.IO) {
            val q = if (topArtists.isNotEmpty()) {
                "${topArtists.take(2).joinToString(" ")} new trending songs"
            } else {
                "top trending hindi punjabi songs 2026"
            }
            val tracks = runCatching { searchTracks(q, limit = 12) }.getOrDefault(emptyList())
            if (tracks.isNotEmpty()) HomeShelf("Fresh For Your Vibe", tracks) else null
        })

        val built = tasks.awaitAll().filterNotNull().distinctBy { it.title }
        if (built.isEmpty()) getHomeShelves() else built
    }

    suspend fun getSearchSuggestions(query: String, limit: Int = 8): List<String> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val out = mutableListOf<String>()
        val seen = HashSet<String>()

        // 1. Primary: YouTube Music Innertube search suggestions
        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("input", trimmed)
        }
        val root = postJson(
            url = "https://music.youtube.com/youtubei/v1/music/get_search_suggestions?prettyPrint=false",
            body = body,
            userAgent = WEB_REMIX_UA,
            extraHeaders = mapOf(
                "Origin" to "https://music.youtube.com",
                "Referer" to "https://music.youtube.com/",
                "X-YouTube-Client-Name" to "67",
                "X-YouTube-Client-Version" to "1.20250101.01.00"
            )
        )
        if (root != null) {
            captureWebVisitorData(root)
            collectSuggestionTexts(root, out, seen, limit)
        }

        // 2. Fast fallback / top-up from YouTube autocomplete
        if (out.size < 5) {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val req = Request.Builder()
                .url("https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=$encoded")
                .header("User-Agent", WEB_REMIX_UA)
                .get()
                .build()
            runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val raw = resp.body?.string().orEmpty()
                    val arr = JSONArray(raw)
                    val items = arr.optJSONArray(1) ?: return@use
                    for (i in 0 until items.length()) {
                        if (out.size >= limit) break
                        val text = items.optString(i, "").trim()
                        if (text.isNotEmpty() && seen.add(text.lowercase())) {
                            out.add(text)
                        }
                    }
                }
            }
        }
        out
    }

    private fun collectSuggestionTexts(
        node: Any?,
        out: MutableList<String>,
        seen: MutableSet<String>,
        limit: Int
    ) {
        if (out.size >= limit || node == null) return
        when (node) {
            is JSONObject -> {
                val sugRenderer = node.optJSONObject("searchSuggestionRenderer")
                if (sugRenderer != null) {
                    val text = extractRunsText(sugRenderer.optJSONObject("suggestion"))
                    if (text.isNotBlank() && seen.add(text.lowercase())) {
                        out.add(text)
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    collectSuggestionTexts(node.opt(keys.next()), out, seen, limit)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= limit) break
                    collectSuggestionTexts(node.opt(i), out, seen, limit)
                }
            }
        }
    }

    suspend fun searchTracks(query: String, limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("query", trimmed)
            put("params", "EgWKAQIIAWoMEAMQBBAJEA4QChAF")
        }

        val root = postJson(
            url = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false",
            body = body,
            userAgent = WEB_REMIX_UA,
            extraHeaders = mapOf(
                "Origin" to "https://music.youtube.com",
                "Referer" to "https://music.youtube.com/",
                "X-YouTube-Client-Name" to "67",
                "X-YouTube-Client-Version" to "1.20250101.01.00"
            )
        ) ?: return@withContext emptyList()

        captureWebVisitorData(root)
        val found = mutableListOf<Track>()
        val seen = HashSet<String>()
        collectResponsiveItems(root, found, seen, limit)
        found
    }

    suspend fun getUpNext(videoId: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
        }

        val root = postJson(
            url = "https://music.youtube.com/youtubei/v1/next?prettyPrint=false",
            body = body,
            userAgent = WEB_REMIX_UA,
            extraHeaders = mapOf(
                "Origin" to "https://music.youtube.com",
                "Referer" to "https://music.youtube.com/",
                "X-YouTube-Client-Name" to "67",
                "X-YouTube-Client-Version" to "1.20250101.01.00"
            )
        ) ?: return@withContext emptyList()

        captureWebVisitorData(root)
        val found = mutableListOf<Track>()
        val seen = HashSet<String>().apply { add(videoId) }
        collectPlaylistPanelItems(root, found, seen, limit)
        found
    }

    suspend fun fetchLyrics(
        title: String,
        artist: String,
        expectedDurationSec: Int = 0
    ): ParsedLyrics? = withContext(Dispatchers.IO) {
        val cleanTitle = title
            .replace(Regex("""\s*[\(\[].*?[\)\]]"""), "")
            .replace(Regex("""\s*[\|\-]\s*(official|full|lyrical|video|audio|song).*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { title.trim() }

        val cleanArtist = artist
            .split(",", "&", "feat.", "ft.", "·", "•")
            .firstOrNull()
            ?.trim()
            .orEmpty()

        val queries = listOfNotNull(
            "$cleanTitle $cleanArtist".trim().takeIf { it.isNotBlank() },
            cleanTitle.takeIf { it.isNotBlank() && cleanArtist.isNotBlank() }
        ).distinct()

        for (queryStr in queries) {
            val encoded = URLEncoder.encode(queryStr, "UTF-8")
            val req = Request.Builder()
                .url("https://lrclib.net/api/search?q=$encoded")
                .header("User-Agent", "WavAndroid/0.1.6")
                .get()
                .build()

            val result = runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string().orEmpty()
                    val arr = JSONArray(raw)
                    if (arr.length() == 0) return@use null

                    var bestSynced: Pair<Int, String>? = null
                    var bestPlain: Pair<Int, String>? = null

                    val normTitle = cleanTitle.lowercase()
                    val normArtist = cleanArtist.lowercase()

                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val synced = item.optString("syncedLyrics", "").trim()
                        val plain = item.optString("plainLyrics", "").trim()
                        val itemTrack = item.optString("trackName", "").lowercase()
                        val itemArtist = item.optString("artistName", "").lowercase()
                        val itemDur = item.optDouble("duration", 0.0).toInt()

                        var score = 0
                        if (itemTrack == normTitle) score += 260
                        else if (itemTrack.contains(normTitle) || normTitle.contains(itemTrack)) score += 140
                        if (normArtist.isNotBlank() && (itemArtist.contains(normArtist) || normArtist.contains(itemArtist))) {
                            score += 180
                        }
                        if (expectedDurationSec > 0 && itemDur > 0) {
                            val diff = abs(itemDur - expectedDurationSec)
                            score += when {
                                diff <= 2 -> 320
                                diff <= 5 -> 200
                                diff <= 10 -> 80
                                else -> -diff * 6
                            }
                        }

                        if (synced.isNotEmpty()) {
                            if (bestSynced == null || score > bestSynced.first) {
                                bestSynced = score to synced
                            }
                        } else if (plain.isNotEmpty()) {
                            if (bestPlain == null || score > bestPlain.first) {
                                bestPlain = score to plain
                            }
                        }
                    }

                    bestSynced?.let { (_, lrc) ->
                        val (parsed, exactWord) = parseLrcWithWords(lrc)
                        if (parsed.isNotEmpty()) {
                            return@use ParsedLyrics(
                                lines = parsed,
                                isSynced = true,
                                hasExactWordTiming = exactWord,
                                source = if (exactWord) "Word-Synced" else "LRCLIB Synced"
                            )
                        }
                    }

                    bestPlain?.let { (_, text) ->
                        val lines = text.lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { LyricLine(0L, 0L, it) }
                        if (lines.isNotEmpty()) {
                            ParsedLyrics(lines, isSynced = false, source = "LRCLIB Plain")
                        } else null
                    }
                }
            }.getOrNull()

            if (result != null) return@withContext result
        }
        null
    }

    private fun parseTimestampMs(minStr: String, secStr: String, fracStr: String): Long {
        val min = minStr.toLongOrNull() ?: 0L
        val sec = secStr.toLongOrNull() ?: 0L
        val ms = when (fracStr.length) {
            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            3 -> fracStr.toLongOrNull() ?: 0L
            else -> 0L
        }
        return min * 60_000L + sec * 1_000L + ms
    }

    private fun parseLrcWithWords(lrc: String): Pair<List<LyricLine>, Boolean> {
        val lineTagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val wordTagRegex = Regex("""<(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?>""")

        data class RawEntry(val timeMs: Long, val rawText: String)

        val entries = mutableListOf<RawEntry>()
        for (rawLine in lrc.lines()) {
            val matches = lineTagRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = rawLine.replace(lineTagRegex, "").trim()
            if (text.isEmpty()) continue
            for (m in matches) {
                val tMs = parseTimestampMs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
                entries.add(RawEntry(tMs, text))
            }
        }
        entries.sortBy { it.timeMs }

        var anyExactWordTiming = false
        val out = mutableListOf<LyricLine>()

        for (i in entries.indices) {
            val cur = entries[i]
            val nextTime = entries.getOrNull(i + 1)?.timeMs
            val spanMs = if (nextTime != null && nextTime > cur.timeMs) {
                (nextTime - cur.timeMs).coerceIn(550L, 6500L)
            } else {
                4200L
            }
            val endMs = cur.timeMs + spanMs

            val wordMatches = wordTagRegex.findAll(cur.rawText).toList()
            if (wordMatches.isNotEmpty()) {
                anyExactWordTiming = true
                val timedWords = mutableListOf<LyricWord>()
                for (wIdx in wordMatches.indices) {
                    val wm = wordMatches[wIdx]
                    val wStart = parseTimestampMs(wm.groupValues[1], wm.groupValues[2], wm.groupValues[3])
                    val nextSliceStart = wm.range.last + 1
                    val nextSliceEnd = wordMatches.getOrNull(wIdx + 1)?.range?.first ?: cur.rawText.length
                    val segment = cur.rawText.substring(nextSliceStart, nextSliceEnd).trim()
                    if (segment.isEmpty()) continue
                    val wEnd = wordMatches.getOrNull(wIdx + 1)?.let { nm ->
                        parseTimestampMs(nm.groupValues[1], nm.groupValues[2], nm.groupValues[3])
                    } ?: endMs
                    timedWords.add(
                        LyricWord(
                            startMs = wStart,
                            endMs = wEnd.coerceAtLeast(wStart + 120L),
                            text = segment
                        )
                    )
                }
                val cleanText = cur.rawText.replace(wordTagRegex, "").replace(Regex("\\s+"), " ").trim()
                out.add(LyricLine(cur.timeMs, endMs, cleanText, timedWords))
            } else {
                // Syllable/character-weighted smooth word pacing for standard line-synced LRC
                val tokens = cur.rawText.split(Regex("\\s+")).filter { it.isNotBlank() }
                val activeWindow = (spanMs * 0.90).toLong().coerceAtLeast(420L)
                val weights = tokens.map { tok ->
                    val alphaLen = tok.count { it.isLetterOrDigit() }.coerceAtLeast(2)
                    val pauseWeight = if (tok.endsWith(",") || tok.endsWith(";") || tok.endsWith("—")) 2.2 else 0.0
                    alphaLen.toDouble() + pauseWeight + 1.0
                }
                val totalWeight = weights.sum().coerceAtLeast(1.0)
                var cursorMs = cur.timeMs.toDouble()
                val timedWords = tokens.mapIndexed { idx, tok ->
                    val dur = (weights[idx] / totalWeight) * activeWindow
                    val sMs = cursorMs.toLong()
                    cursorMs += dur
                    val eMs = cursorMs.toLong().coerceAtLeast(sMs + 90L)
                    LyricWord(startMs = sMs, endMs = eMs, text = tok)
                }
                out.add(LyricLine(cur.timeMs, endMs, cur.rawText, timedWords))
            }
        }
        return out to anyExactWordTiming
    }

    private fun postJson(
        url: String,
        body: JSONObject,
        userAgent: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): JSONObject? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody(jsonMedia))
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        return runCatching {
            httpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else JSONObject(raw)
            }
        }.getOrNull()
    }

    private fun collectResponsiveItems(
        node: Any?,
        out: MutableList<Track>,
        seen: MutableSet<String>,
        limit: Int
    ) {
        if (out.size >= limit || node == null) return
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("musicResponsiveListItemRenderer")
                if (renderer != null) {
                    parseResponsiveTrack(renderer)?.let { track ->
                        if (seen.add(track.id)) out.add(track)
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    collectResponsiveItems(node.opt(keys.next()), out, seen, limit)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= limit) break
                    collectResponsiveItems(node.opt(i), out, seen, limit)
                }
            }
        }
    }

    private fun parseResponsiveTrack(r: JSONObject): Track? {
        val videoId = r.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
            .ifBlank {
                r.optJSONObject("overlay")
                    ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("musicPlayButtonRenderer")
                    ?.optJSONObject("playNavigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
        if (videoId.isBlank()) return null

        val cols = r.optJSONArray("flexColumns") ?: return null
        val title = extractRunsText(
            cols.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        ).ifBlank { return null }

        val metaRuns = cols.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")

        val metaParts = mutableListOf<String>()
        if (metaRuns != null) {
            for (i in 0 until metaRuns.length()) {
                val t = metaRuns.optJSONObject(i)?.optString("text", "")?.trim().orEmpty()
                if (t.isNotEmpty() && t != "•" && t != "·" && t != "Song" && t != "Video") {
                    metaParts.add(t)
                }
            }
        }

        val durationRegex = Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")
        val duration = metaParts.lastOrNull { durationRegex.matches(it) }.orEmpty()
        val nonDur = metaParts.filterNot { durationRegex.matches(it) || it.contains("plays", true) || it.contains("views", true) }
        val artist = nonDur.firstOrNull().orEmpty().ifBlank { "Unknown Artist" }
        val album = nonDur.getOrNull(1).orEmpty()

        val thumb = extractBestThumbnail(
            r.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails"),
            videoId
        )

        return Track(
            id = videoId,
            title = title,
            artist = artist,
            album = album,
            durationText = duration,
            thumbnailUrl = thumb
        )
    }

    private fun collectPlaylistPanelItems(
        node: Any?,
        out: MutableList<Track>,
        seen: MutableSet<String>,
        limit: Int
    ) {
        if (out.size >= limit || node == null) return
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("playlistPanelVideoRenderer")
                if (renderer != null) {
                    val videoId = renderer.optString("videoId", "")
                    val title = extractRunsText(renderer.optJSONObject("title"))
                    val byline = extractRunsText(renderer.optJSONObject("shortBylineText"))
                        .ifBlank { extractRunsText(renderer.optJSONObject("longBylineText")) }
                    val artist = byline.split("•", "·").firstOrNull()?.trim().orEmpty().ifBlank { "Unknown Artist" }
                    val dur = extractRunsText(renderer.optJSONObject("lengthText"))
                    val thumb = extractBestThumbnail(
                        renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails"),
                        videoId
                    )
                    if (videoId.isNotBlank() && title.isNotBlank() && seen.add(videoId)) {
                        out.add(Track(videoId, title, artist, durationText = dur, thumbnailUrl = thumb))
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    collectPlaylistPanelItems(node.opt(keys.next()), out, seen, limit)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= limit) break
                    collectPlaylistPanelItems(node.opt(i), out, seen, limit)
                }
            }
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText", "")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text", "").orEmpty())
        }
        return sb.toString().trim()
    }

    private fun extractBestThumbnail(arr: JSONArray?, videoId: String): String {
        if (arr != null && arr.length() > 0) {
            val raw = arr.optJSONObject(arr.length() - 1)?.optString("url", "").orEmpty()
            if (raw.isNotBlank()) {
                return raw.replace(Regex("=w\\d+-h\\d+"), "=w544-h544")
            }
        }
        return "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
    }
}
