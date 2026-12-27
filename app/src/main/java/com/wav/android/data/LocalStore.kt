package com.wav.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

object LocalStore {

    private const val PREF_NAME = "wav_store_v2"
    private const val KEY_LIKED = "liked_tracks"
    private const val KEY_PLAYLISTS = "user_playlists"
    private const val KEY_WRAPPED = "wrapped_stats_v1"
    private const val KEY_AUDIO_LAB = "audio_lab_v1"
    private const val KEY_RECENT_SEARCHES = "recent_searches_v1"

    private const val MAX_TRACKS_ALL = 500
    private const val MAX_TRACKS_YEAR = 400
    private const val MAX_TRACKS_MONTH = 250
    private const val MAX_TRACKS_DAY = 120
    private const val MAX_DAILY_BUCKETS = 60
    private const val MAX_MONTHLY_BUCKETS = 36

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun pad2(n: Int): String = if (n < 10) "0$n" else n.toString()

    fun getLocalDateKeys(cal: Calendar = Calendar.getInstance()): Triple<String, String, String> {
        val y = cal.get(Calendar.YEAR)
        val m = pad2(cal.get(Calendar.MONTH) + 1)
        val d = pad2(cal.get(Calendar.DAY_OF_MONTH))
        return Triple("$y-$m-$d", "$y-$m", y.toString())
    }

    // ---- Track JSON helpers ----

    private fun trackToJson(t: Track): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("title", t.title)
        put("artist", t.artist)
        put("album", t.album)
        put("durationText", t.durationText)
        put("thumbnailUrl", t.thumbnailUrl)
        put("isLocal", t.isLocal)
        put("localUri", t.localUri)
        put("formatBadge", t.formatBadge)
    }

    private fun trackFromJson(o: JSONObject?): Track? {
        if (o == null) return null
        val id = o.optString("id", "")
        val title = o.optString("title", "")
        if (id.isBlank() || title.isBlank()) return null
        return Track(
            id = id,
            title = title,
            artist = o.optString("artist", "Unknown Artist"),
            album = o.optString("album", ""),
            durationText = o.optString("durationText", ""),
            thumbnailUrl = o.optString("thumbnailUrl", ""),
            isLocal = o.optBoolean("isLocal", false),
            localUri = o.optString("localUri", ""),
            formatBadge = o.optString("formatBadge", "")
        )
    }

    // ---- Liked Songs ----

    fun loadLiked(ctx: Context): List<Track> {
        val raw = prefs(ctx).getString(KEY_LIKED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    trackFromJson(arr.optJSONObject(i))?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveLiked(ctx: Context, tracks: List<Track>) {
        val arr = JSONArray()
        tracks.forEach { arr.put(trackToJson(it)) }
        prefs(ctx).edit().putString(KEY_LIKED, arr.toString()).apply()
    }

    // ---- Playlists ----

    fun loadPlaylists(ctx: Context): List<UserPlaylist> {
        val raw = prefs(ctx).getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "")
                    val name = o.optString("name", "").trim()
                    if (id.isBlank() || name.isBlank()) continue
                    val createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    val tracksArr = o.optJSONArray("tracks")
                    val tracks = buildList {
                        if (tracksArr != null) {
                            for (j in 0 until tracksArr.length()) {
                                trackFromJson(tracksArr.optJSONObject(j))?.let { add(it) }
                            }
                        }
                    }
                    add(UserPlaylist(id = id, name = name, createdAt = createdAt, tracks = tracks))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(ctx: Context, playlists: List<UserPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val tracksArr = JSONArray()
            pl.tracks.forEach { tracksArr.put(trackToJson(it)) }
            arr.put(JSONObject().apply {
                put("id", pl.id)
                put("name", pl.name)
                put("createdAt", pl.createdAt)
                put("tracks", tracksArr)
            })
        }
        prefs(ctx).edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun newPlaylistId(): String = "pl_${UUID.randomUUID().toString().take(8)}"

    // ---- Wrapped Stats ----

    private fun bucketToJson(b: WrappedPeriodBucket): JSONObject = JSONObject().apply {
        put("totalSeconds", b.totalSeconds)
        val hrs = JSONArray()
        for (i in 0 until 24) hrs.put(b.hours.getOrElse(i) { 0 })
        put("hours", hrs)
        val tracksObj = JSONObject()
        b.tracks.forEach { (k, st) ->
            tracksObj.put(k, JSONObject().apply {
                put("id", st.id)
                put("title", st.title)
                put("artist", st.artist)
                put("thumbnailUrl", st.thumbnailUrl)
                put("seconds", st.seconds)
                put("plays", st.plays)
                put("lastPlayed", st.lastPlayed)
            })
        }
        put("tracks", tracksObj)
    }

    private fun bucketFromJson(o: JSONObject?): WrappedPeriodBucket {
        if (o == null) return WrappedPeriodBucket()
        val totalSec = o.optLong("totalSeconds", 0L).coerceAtLeast(0L)
        val hrsArr = o.optJSONArray("hours")
        val hours = List(24) { i ->
            if (hrsArr != null && i < hrsArr.length()) hrsArr.optInt(i, 0).coerceAtLeast(0) else 0
        }
        val tracksMap = LinkedHashMap<String, TrackStat>()
        val tracksObj = o.optJSONObject("tracks")
        if (tracksObj != null) {
            val keys = tracksObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = tracksObj.optJSONObject(k) ?: continue
                val title = item.optString("title", "")
                if (title.isBlank()) continue
                val id = item.optString("id", k).ifBlank { k }
                tracksMap[id] = TrackStat(
                    id = id,
                    title = title,
                    artist = item.optString("artist", "Unknown Artist"),
                    thumbnailUrl = item.optString("thumbnailUrl", ""),
                    seconds = item.optLong("seconds", 0L).coerceAtLeast(0L),
                    plays = item.optInt("plays", 0).coerceAtLeast(0),
                    lastPlayed = item.optLong("lastPlayed", 0L)
                )
            }
        }
        return WrappedPeriodBucket(totalSeconds = totalSec, hours = hours, tracks = tracksMap)
    }

    private fun bucketMapToJson(map: Map<String, WrappedPeriodBucket>): JSONObject = JSONObject().apply {
        map.forEach { (k, b) -> put(k, bucketToJson(b)) }
    }

    private fun bucketMapFromJson(o: JSONObject?, pattern: Regex): Map<String, WrappedPeriodBucket> {
        if (o == null) return emptyMap()
        val out = LinkedHashMap<String, WrappedPeriodBucket>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (pattern.matches(k)) {
                out[k] = bucketFromJson(o.optJSONObject(k))
            }
        }
        return out
    }

    fun loadWrapped(ctx: Context): WrappedData {
        val raw = prefs(ctx).getString(KEY_WRAPPED, null) ?: return WrappedData()
        return runCatching {
            val root = JSONObject(raw)
            WrappedData(
                allTime = bucketFromJson(root.optJSONObject("allTime")),
                daily = bucketMapFromJson(root.optJSONObject("daily"), Regex("""^\d{4}-\d{2}-\d{2}$""")),
                monthly = bucketMapFromJson(root.optJSONObject("monthly"), Regex("""^\d{4}-\d{2}$""")),
                yearly = bucketMapFromJson(root.optJSONObject("yearly"), Regex("""^\d{4}$"""))
            )
        }.getOrDefault(WrappedData())
    }

    fun saveWrapped(ctx: Context, data: WrappedData) {
        val root = JSONObject().apply {
            put("allTime", bucketToJson(data.allTime))
            put("daily", bucketMapToJson(data.daily))
            put("monthly", bucketMapToJson(data.monthly))
            put("yearly", bucketMapToJson(data.yearly))
        }
        prefs(ctx).edit().putString(KEY_WRAPPED, root.toString()).apply()
    }

    fun resetWrapped(ctx: Context) {
        prefs(ctx).edit().remove(KEY_WRAPPED).apply()
    }

    private fun applyTickToBucket(
        bucket: WrappedPeriodBucket,
        track: Track,
        deltaSec: Long,
        isNewPlay: Boolean,
        hour: Int,
        nowMs: Long,
        maxTracks: Int
    ): WrappedPeriodBucket {
        val nextHours = bucket.hours.toMutableList()
        if (hour in 0..23) {
            nextHours[hour] = nextHours[hour] + deltaSec.toInt()
        }
        val prev = bucket.tracks[track.id]
        val updatedStat = if (prev != null) {
            prev.copy(
                title = track.title.ifBlank { prev.title },
                artist = track.artist.ifBlank { prev.artist },
                thumbnailUrl = track.thumbnailUrl.ifBlank { prev.thumbnailUrl },
                seconds = prev.seconds + deltaSec,
                plays = prev.plays + (if (isNewPlay) 1 else 0),
                lastPlayed = nowMs
            )
        } else {
            TrackStat(
                id = track.id,
                title = track.title,
                artist = track.artist,
                thumbnailUrl = track.thumbnailUrl,
                seconds = deltaSec,
                plays = if (isNewPlay) 1 else 0,
                lastPlayed = nowMs
            )
        }

        val nextTracks = LinkedHashMap(bucket.tracks)
        nextTracks[track.id] = updatedStat

        val trimmedTracks = if (nextTracks.size > maxTracks) {
            val sorted = nextTracks.values
                .sortedWith(compareByDescending<TrackStat> { it.seconds }.thenByDescending { it.lastPlayed })
                .take(maxTracks)
            val kept = LinkedHashMap<String, TrackStat>(sorted.size)
            sorted.forEach { kept[it.id] = it }
            kept
        } else {
            nextTracks
        }

        return WrappedPeriodBucket(
            totalSeconds = bucket.totalSeconds + deltaSec,
            hours = nextHours,
            tracks = trimmedTracks
        )
    }

    private fun pruneBucketMap(
        map: Map<String, WrappedPeriodBucket>,
        maxKeys: Int
    ): Map<String, WrappedPeriodBucket> {
        if (map.size <= maxKeys) return map
        val keptKeys = map.keys.sortedDescending().take(maxKeys)
        val out = LinkedHashMap<String, WrappedPeriodBucket>(keptKeys.size)
        keptKeys.forEach { k -> map[k]?.let { out[k] = it } }
        return out
    }

    fun recordListeningTick(
        current: WrappedData,
        track: Track,
        deltaSec: Long,
        isNewPlay: Boolean
    ): WrappedData {
        val cal = Calendar.getInstance()
        val nowMs = cal.timeInMillis
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val (dayKey, monthKey, yearKey) = getLocalDateKeys(cal)

        val nextAll = applyTickToBucket(
            current.allTime, track, deltaSec, isNewPlay, hour, nowMs, MAX_TRACKS_ALL
        )

        val nextDailyMap = LinkedHashMap(current.daily)
        nextDailyMap[dayKey] = applyTickToBucket(
            current.daily[dayKey] ?: WrappedPeriodBucket(),
            track, deltaSec, isNewPlay, hour, nowMs, MAX_TRACKS_DAY
        )

        val nextMonthlyMap = LinkedHashMap(current.monthly)
        nextMonthlyMap[monthKey] = applyTickToBucket(
            current.monthly[monthKey] ?: WrappedPeriodBucket(),
            track, deltaSec, isNewPlay, hour, nowMs, MAX_TRACKS_MONTH
        )

        val nextYearlyMap = LinkedHashMap(current.yearly)
        nextYearlyMap[yearKey] = applyTickToBucket(
            current.yearly[yearKey] ?: WrappedPeriodBucket(),
            track, deltaSec, isNewPlay, hour, nowMs, MAX_TRACKS_YEAR
        )

        return WrappedData(
            allTime = nextAll,
            daily = pruneBucketMap(nextDailyMap, MAX_DAILY_BUCKETS),
            monthly = pruneBucketMap(nextMonthlyMap, MAX_MONTHLY_BUCKETS),
            yearly = nextYearlyMap
        )
    }

    fun computeListeningStreak(daily: Map<String, WrappedPeriodBucket>): Pair<Int, Int> {
        val active = HashSet<String>()
        daily.forEach { (k, b) ->
            if (b.totalSeconds > 0L || b.tracks.isNotEmpty()) active.add(k)
        }
        if (active.isEmpty()) return 0 to 0

        val cursor = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val todayKey = getLocalDateKeys(cursor).first
        if (todayKey !in active) {
            cursor.add(Calendar.DAY_OF_YEAR, -1)
            if (getLocalDateKeys(cursor).first !in active) {
                return 0 to active.size
            }
        }

        var streak = 0
        while (getLocalDateKeys(cursor).first in active) {
            streak += 1
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak to active.size
    }

    // ---- Audio Lab Settings ----

    fun loadAudioLab(ctx: Context): AudioLabSettings {
        val raw = prefs(ctx).getString(KEY_AUDIO_LAB, null) ?: return AudioLabSettings()
        return runCatching {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("bandsDb")
            val bands = List(5) { idx ->
                if (arr != null && idx < arr.length()) arr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f)
                else 0f
            }
            AudioLabSettings(
                enabled = o.optBoolean("enabled", false),
                presetName = o.optString("presetName", "Flat"),
                bandsDb = bands,
                bassBoost = o.optDouble("bassBoost", 0.0).toFloat().coerceIn(0f, 100f),
                loudnessEnabled = o.optBoolean("loudnessEnabled", false),
                speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.75f, 1.50f),
                preservesPitch = o.optBoolean("preservesPitch", true)
            )
        }.getOrDefault(AudioLabSettings())
    }

    fun saveAudioLab(ctx: Context, settings: AudioLabSettings) {
        val bandsArr = JSONArray()
        for (i in 0 until 5) bandsArr.put(settings.bandsDb.getOrElse(i) { 0f }.toDouble())
        val obj = JSONObject().apply {
            put("enabled", settings.enabled)
            put("presetName", settings.presetName)
            put("bandsDb", bandsArr)
            put("bassBoost", settings.bassBoost.toDouble())
            put("loudnessEnabled", settings.loudnessEnabled)
            put("speed", settings.speed.toDouble())
            put("preservesPitch", settings.preservesPitch)
        }
        prefs(ctx).edit().putString(KEY_AUDIO_LAB, obj.toString()).apply()
    }

    // ---- Recent Searches ----

    fun loadRecentSearches(ctx: Context): List<String> {
        val raw = prefs(ctx).getString(KEY_RECENT_SEARCHES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val q = arr.optString(i, "").trim()
                    if (q.isNotEmpty()) add(q)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRecentSearches(ctx: Context, queries: List<String>) {
        val arr = JSONArray()
        queries.take(10).forEach { arr.put(it) }
        prefs(ctx).edit().putString(KEY_RECENT_SEARCHES, arr.toString()).apply()
    }
}
