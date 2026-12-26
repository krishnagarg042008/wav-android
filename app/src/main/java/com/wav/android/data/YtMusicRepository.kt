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

object YtMusicRepository {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val WEB_REMIX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private fun webRemixContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB_REMIX")
            put("clientVersion", "1.20250101.01.00")
            put("hl", "en")
            put("gl", "IN")
        })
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

    suspend fun searchTracks(query: String, limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val body = JSONObject().apply {
            put("context", webRemixContext())
            put("query", trimmed)
            // Songs filter on YouTube Music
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

        val found = mutableListOf<Track>()
        val seen = HashSet<String>().apply { add(videoId) }
        collectPlaylistPanelItems(root, found, seen, limit)
        found
    }

    suspend fun resolveAudioStream(videoId: String): StreamResult? = withContext(Dispatchers.IO) {
        data class ClientProfile(
            val name: String,
            val version: String,
            val clientId: String,
            val ua: String,
            val extraClient: Map<String, Any>
        )

        val profiles = listOf(
            ClientProfile(
                name = "ANDROID_VR",
                version = "1.60.19",
                clientId = "28",
                ua = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                extraClient = mapOf(
                    "deviceMake" to "Oculus",
                    "deviceModel" to "Quest 3",
                    "osName" to "Android",
                    "osVersion" to "12L",
                    "androidSdkVersion" to 32
                )
            ),
            ClientProfile(
                name = "IOS",
                version = "20.10.4",
                clientId = "5",
                ua = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                extraClient = mapOf(
                    "deviceMake" to "Apple",
                    "deviceModel" to "iPhone16,2",
                    "osName" to "iPhone",
                    "osVersion" to "18.3.2.22D82"
                )
            ),
            ClientProfile(
                name = "ANDROID_TESTSUITE",
                version = "1.9",
                clientId = "30",
                ua = "com.google.android.youtube/1.9 (Linux; U; Android 11) gzip",
                extraClient = mapOf(
                    "osName" to "Android",
                    "osVersion" to "11",
                    "androidSdkVersion" to 30
                )
            )
        )

        for (p in profiles) {
            val clientObj = JSONObject().apply {
                put("clientName", p.name)
                put("clientVersion", p.version)
                put("hl", "en")
                put("gl", "IN")
                p.extraClient.forEach { (k, v) -> put(k, v) }
            }
            val body = JSONObject().apply {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put("context", JSONObject().apply { put("client", clientObj) })
            }

            val root = postJson(
                url = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false",
                body = body,
                userAgent = p.ua,
                extraHeaders = mapOf(
                    "X-YouTube-Client-Name" to p.clientId,
                    "X-YouTube-Client-Version" to p.version
                )
            ) ?: continue

            val streamingData = root.optJSONObject("streamingData") ?: continue
            val adaptive = streamingData.optJSONArray("adaptiveFormats")
            val formats = streamingData.optJSONArray("formats")

            val bestAudio = pickBestAudioFormat(adaptive) ?: pickBestAudioFormat(formats)
            if (bestAudio != null) {
                val durMs = bestAudio.second.takeIf { it > 0L }
                    ?: (root.optJSONObject("videoDetails")?.optString("lengthSeconds")?.toLongOrNull()?.times(1000L) ?: 0L)
                return@withContext StreamResult(
                    url = bestAudio.first,
                    userAgent = p.ua,
                    durationMs = durMs
                )
            }
        }
        null
    }

    private fun pickBestAudioFormat(arr: JSONArray?): Pair<String, Long>? {
        if (arr == null) return null
        var bestUrl: String? = null
        var bestScore = -1
        var bestDur = 0L

        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val url = f.optString("url", "")
            if (url.isBlank()) continue
            val mime = f.optString("mimeType", "")
            val isAudioOnly = mime.startsWith("audio/")
            val bitrate = f.optInt("bitrate", 0)
            val isOpus = mime.contains("opus", ignoreCase = true)
            val isMp4Audio = mime.contains("audio/mp4", ignoreCase = true)

            // Prefer audio-only Opus / M4A streams with highest bitrate
            val score = (if (isAudioOnly) 1_000_000 else 0) +
                (if (isOpus) 200_000 else if (isMp4Audio) 150_000 else 0) +
                bitrate

            if (score > bestScore) {
                bestScore = score
                bestUrl = url
                bestDur = f.optString("approxDurationMs", "0").toLongOrNull() ?: 0L
            }
        }
        return bestUrl?.let { it to bestDur }
    }

    suspend fun fetchLyrics(title: String, artist: String): ParsedLyrics? = withContext(Dispatchers.IO) {
        val cleanTitle = title.replace(Regex("\\s*[\\(\\[].*?[\\)\\]]"), "").trim()
        val cleanArtist = artist.split(",", "&", "feat.", "ft.", "·").firstOrNull()?.trim().orEmpty()
        val q = URLEncoder.encode("$cleanTitle $cleanArtist".trim(), "UTF-8")
        val req = Request.Builder()
            .url("https://lrclib.net/api/search?q=$q")
            .header("User-Agent", "WavAndroid/0.1.0")
            .get()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val arr = JSONArray(raw)
                if (arr.length() == 0) return@use null

                // Prefer first synced match, fallback to first plain lyrics match
                var plainFallback: String? = null
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val synced = item.optString("syncedLyrics", "").trim()
                    if (synced.isNotEmpty()) {
                        val parsed = parseLrc(synced)
                        if (parsed.isNotEmpty()) {
                            return@use ParsedLyrics(parsed, isSynced = true, source = "LRCLIB Synced")
                        }
                    }
                    if (plainFallback == null) {
                        val plain = item.optString("plainLyrics", "").trim()
                        if (plain.isNotEmpty()) plainFallback = plain
                    }
                }
                plainFallback?.let { text ->
                    val lines = text.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .map { LyricLine(0L, it) }
                    if (lines.isNotEmpty()) ParsedLyrics(lines, isSynced = false, source = "LRCLIB Plain") else null
                }
            }
        }.getOrNull()
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val out = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val matches = lineRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = rawLine.replace(lineRegex, "").trim()
            if (text.isEmpty()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracStr = m.groupValues[3]
                val ms = when (fracStr.length) {
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    3 -> fracStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
                out.add(LyricLine(min * 60_000L + sec * 1_000L + ms, text))
            }
        }
        return out.sortedBy { it.timeMs }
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
