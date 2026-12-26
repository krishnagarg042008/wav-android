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
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object YtMusicRepository {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val probeClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    // Kept strictly separate so WEB_REMIX visitorData never pollutes ANDROID_VR / IOS / TV clients
    @Volatile
    private var webVisitorData: String = ""

    @Volatile
    private var vrVisitorData: String = ""

    @Volatile
    var lastResolveDebug: String = ""

    private const val WEB_REMIX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val VR_65_UA =
        "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 14; eureka-user Build/UP1A.231005.007) gzip"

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

    private fun ensureVrVisitorData(): String {
        if (vrVisitorData.isNotBlank()) return vrVisitorData
        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "ANDROID_VR")
                    put("clientVersion", "1.65.10")
                    put("deviceMake", "Oculus")
                    put("deviceModel", "Quest 3")
                    put("osName", "Android")
                    put("osVersion", "14")
                    put("androidSdkVersion", 34)
                    put("hl", "en")
                    put("gl", "IN")
                })
            })
        }
        val resp = postJson(
            url = "https://youtubei.googleapis.com/youtubei/v1/visitor_id?prettyPrint=false",
            body = body,
            userAgent = VR_65_UA,
            extraHeaders = mapOf(
                "X-YouTube-Client-Name" to "28",
                "X-YouTube-Client-Version" to "1.65.10"
            )
        )
        val vd = resp?.optJSONObject("responseContext")?.optString("visitorData", "").orEmpty()
        if (vd.isNotBlank()) vrVisitorData = vd
        return vrVisitorData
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

    private data class CandidateStream(
        val url: String,
        val durationMs: Long,
        val isHls: Boolean,
        val tag: String
    )

    suspend fun resolveAudioStream(
        videoId: String,
        excludeLabels: Set<String> = emptySet()
    ): StreamResult? = withContext(Dispatchers.IO) {
        val ownVrVisitor = ensureVrVisitorData()
        val debugTrail = mutableListOf<String>()

        data class ClientProfile(
            val label: String,
            val endpoint: String,
            val name: String,
            val version: String,
            val clientId: String,
            val ua: String,
            val visitorData: String = "",
            val embedUrl: String? = null,
            val signatureTimestamp: Int? = null,
            val extraClient: Map<String, Any> = emptyMap()
        )

        val profiles = listOf(
            ClientProfile(
                label = "VR65",
                endpoint = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false",
                name = "ANDROID_VR",
                version = "1.65.10",
                clientId = "28",
                ua = VR_65_UA,
                visitorData = ownVrVisitor,
                extraClient = mapOf(
                    "deviceMake" to "Oculus",
                    "deviceModel" to "Quest 3",
                    "osName" to "Android",
                    "osVersion" to "14",
                    "androidSdkVersion" to 34
                )
            ),
            ClientProfile(
                label = "VR61",
                endpoint = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false",
                name = "ANDROID_VR",
                version = "1.61.48",
                clientId = "28",
                ua = "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                extraClient = mapOf(
                    "deviceMake" to "Oculus",
                    "deviceModel" to "Quest 3",
                    "osName" to "Android",
                    "osVersion" to "12L",
                    "androidSdkVersion" to 32
                )
            ),
            ClientProfile(
                label = "VR43",
                endpoint = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false",
                name = "ANDROID_VR",
                version = "1.43.32",
                clientId = "28",
                ua = "com.google.android.apps.youtube.vr.oculus/1.43.32 (Linux; U; Android 12; Quest 2) gzip",
                extraClient = mapOf(
                    "deviceMake" to "Oculus",
                    "deviceModel" to "Quest 2",
                    "osName" to "Android",
                    "osVersion" to "12",
                    "androidSdkVersion" to 32
                )
            ),
            ClientProfile(
                label = "IOS",
                endpoint = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false",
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
                label = "AMUSIC",
                endpoint = "https://music.youtube.com/youtubei/v1/player?prettyPrint=false",
                name = "ANDROID_MUSIC",
                version = "8.10.52",
                clientId = "21",
                ua = "com.google.android.apps.youtube.music/8.10.52 (Linux; U; Android 14; Pixel 8) gzip",
                extraClient = mapOf(
                    "osName" to "Android",
                    "osVersion" to "14",
                    "androidSdkVersion" to 34
                )
            ),
            ClientProfile(
                label = "TVE",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                name = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
                version = "2.0",
                clientId = "85",
                ua = WEB_REMIX_UA,
                embedUrl = "https://www.youtube.com/",
                signatureTimestamp = 20073,
                extraClient = mapOf(
                    "clientScreen" to "EMBED"
                )
            )
        )

        for (p in profiles) {
            if (p.label in excludeLabels) continue

            val clientObj = JSONObject().apply {
                put("clientName", p.name)
                put("clientVersion", p.version)
                put("hl", "en")
                put("gl", "IN")
                if (p.visitorData.isNotBlank()) put("visitorData", p.visitorData)
                p.extraClient.forEach { (k, v) -> put(k, v) }
            }
            val ctxObj = JSONObject().apply {
                put("client", clientObj)
                if (p.embedUrl != null) {
                    put("thirdParty", JSONObject().apply { put("embedUrl", p.embedUrl) })
                }
            }
            val body = JSONObject().apply {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put("context", ctxObj)
                if (p.signatureTimestamp != null) {
                    put("playbackContext", JSONObject().apply {
                        put("contentPlaybackContext", JSONObject().apply {
                            put("signatureTimestamp", p.signatureTimestamp)
                            put("html5Preference", "HTML5_PREF_WANTS")
                        })
                    })
                }
            }

            val headers = mutableMapOf(
                "X-YouTube-Client-Name" to p.clientId,
                "X-YouTube-Client-Version" to p.version
            )
            if (p.visitorData.isNotBlank()) {
                headers["X-Goog-Visitor-Id"] = p.visitorData
            }

            val root = postJson(
                url = p.endpoint,
                body = body,
                userAgent = p.ua,
                extraHeaders = headers
            )
            if (root == null) {
                debugTrail.add("${p.label}:NET")
                continue
            }

            val playStatus = root.optJSONObject("playabilityStatus")?.optString("status", "")
            val streamingData = root.optJSONObject("streamingData")
            if (streamingData == null) {
                debugTrail.add("${p.label}:${playStatus.orEmpty().ifBlank { "NODATA" }}")
                continue
            }

            val videoDurMs = root.optJSONObject("videoDetails")
                ?.optString("lengthSeconds")
                ?.toLongOrNull()
                ?.times(1000L) ?: 0L

            val candidates = collectCandidates(streamingData, videoDurMs)
            if (candidates.isEmpty()) {
                debugTrail.add("${p.label}:CIPHER")
                continue
            }

            var lastCode = 0
            for (cand in candidates.take(4)) {
                val code = if (cand.isHls) {
                    probeHlsDeep(cand.url, p.ua)
                } else {
                    probeDirectStream(cand.url, p.ua)
                }
                if (code == 200 || code == 206) {
                    lastResolveDebug = "${p.label}/${cand.tag}:OK"
                    return@withContext StreamResult(
                        url = cand.url,
                        userAgent = p.ua,
                        durationMs = cand.durationMs.takeIf { it > 0L } ?: videoDurMs,
                        isHls = cand.isHls,
                        clientLabel = p.label,
                        sourceClient = "${p.label}/${cand.tag}"
                    )
                }
                lastCode = code
            }
            debugTrail.add("${p.label}:$lastCode")
        }

        lastResolveDebug = debugTrail.joinToString(" · ")
        null
    }

    private fun collectCandidates(
        streamingData: JSONObject,
        fallbackDurMs: Long
    ): List<CandidateStream> {
        val hlsUrl = streamingData.optString("hlsManifestUrl", "").trim()
        val directAudio = mutableListOf<Pair<Int, CandidateStream>>()
        val muxed = mutableListOf<Pair<Int, CandidateStream>>()

        fun parseArr(arr: JSONArray?, isAdaptive: Boolean) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val url = f.optString("url", "").trim()
                if (url.isBlank()) continue
                val mime = f.optString("mimeType", "")
                val itag = f.optInt("itag", 0)
                val bitrate = f.optInt("bitrate", 0)
                val dur = f.optString("approxDurationMs", "0").toLongOrNull() ?: fallbackDurMs

                if (mime.startsWith("audio/")) {
                    val base = when {
                        itag == 140 -> 3_000_000
                        mime.contains("audio/mp4", true) -> 2_500_000
                        itag == 251 -> 2_200_000
                        mime.contains("opus", true) -> 2_000_000
                        else -> 1_000_000
                    }
                    directAudio.add((base + bitrate) to CandidateStream(url, dur, false, "a$itag"))
                } else if (!isAdaptive) {
                    val bonus = if (itag == 18) 2_000_000 else 0
                    muxed.add((bonus + bitrate) to CandidateStream(url, dur, false, "m$itag"))
                }
            }
        }

        parseArr(streamingData.optJSONArray("adaptiveFormats"), isAdaptive = true)
        parseArr(streamingData.optJSONArray("formats"), isAdaptive = false)

        val orderedAudio = directAudio.sortedByDescending { it.first }.map { it.second }
        val orderedMuxed = muxed.sortedByDescending { it.first }.map { it.second }

        val out = mutableListOf<CandidateStream>()
        val seen = HashSet<String>()
        fun addUnique(c: CandidateStream) {
            if (seen.add(c.url)) out.add(c)
        }

        // Direct audio first -> resilient muxed itag 18 -> deep-probed HLS last
        orderedAudio.take(2).forEach(::addUnique)
        orderedMuxed.take(1).forEach(::addUnique)
        if (hlsUrl.isNotBlank()) {
            addUnique(CandidateStream(hlsUrl, fallbackDurMs, true, "HLS"))
        }
        return out
    }

    private fun probeDirectStream(url: String, userAgent: String): Int {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "*/*")
            .header("Range", "bytes=0-")
            .build()
        val call = probeClient.newCall(req)
        return runCatching {
            call.execute().use { resp ->
                val code = resp.code
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                call.cancel()
                if ((code == 200 || code == 206) && !contentType.startsWith("text/")) {
                    code
                } else if (code == 200 || code == 206) {
                    422
                } else {
                    code
                }
            }
        }.getOrDefault(-1)
    }

    private fun probeHlsDeep(masterUrl: String, userAgent: String): Int {
        fun fetchText(u: String): Pair<Int, String> {
            val req = Request.Builder()
                .url(u)
                .header("User-Agent", userAgent)
                .header("Accept", "*/*")
                .build()
            return runCatching {
                probeClient.newCall(req).execute().use { r ->
                    r.code to r.body?.string().orEmpty()
                }
            }.getOrDefault(-1 to "")
        }

        fun resolveRef(base: String, ref: String): String {
            return runCatching { URI(base).resolve(ref).toString() }.getOrDefault(ref)
        }

        fun extractFirstUri(base: String, manifest: String): String? {
            // Prefer dedicated AUDIO rendition URI if present
            val uriAttr = Regex("""#EXT-X-MEDIA:[^\n]*TYPE=AUDIO[^\n]*URI="([^"]+)"""")
                .find(manifest)
                ?.groupValues
                ?.getOrNull(1)
            if (!uriAttr.isNullOrBlank()) return resolveRef(base, uriAttr)

            val firstLine = manifest.lines()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            return firstLine?.let { resolveRef(base, it) }
        }

        val (masterCode, masterBody) = fetchText(masterUrl)
        if (masterCode != 200 || !masterBody.contains("#EXTM3U")) {
            return if (masterCode == 200) 422 else masterCode
        }

        val level1Url = extractFirstUri(masterUrl, masterBody) ?: return 422
        val (l1Code, l1Body) = fetchText(level1Url)
        if (l1Code != 200) return l1Code

        // If level1 is a media playlist, probe the actual first media segment!
        if (l1Body.contains("#EXTM3U")) {
            val segUrl = extractFirstUri(level1Url, l1Body) ?: return 422
            return probeDirectStream(segUrl, userAgent)
        }
        return l1Code
    }

    suspend fun fetchLyrics(title: String, artist: String): ParsedLyrics? = withContext(Dispatchers.IO) {
        val cleanTitle = title.replace(Regex("\\s*[\\(\\[].*?[\\)\\]]"), "").trim()
        val cleanArtist = artist.split(",", "&", "feat.", "ft.", "·").firstOrNull()?.trim().orEmpty()
        val q = URLEncoder.encode("$cleanTitle $cleanArtist".trim(), "UTF-8")
        val req = Request.Builder()
            .url("https://lrclib.net/api/search?q=$q")
            .header("User-Agent", "WavAndroid/0.1.2")
            .get()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val arr = JSONArray(raw)
                if (arr.length() == 0) return@use null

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
