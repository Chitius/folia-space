package com.example.foliaspatial.p7f3a9c12.sources

import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.LyricCandidate
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * AMLL TTML lyric client (`api.amll.dev` + `Steve-xmh/amll-ttml-db` raw GitHub mirror)
 * with a non-blocking sliding-window rate limiter (`25 req / 60s` + `180s` HTTP 429 backoff)
 * and short socket timeouts so playback startup is never delayed.
 */
object AmllLyricClient {

    private const val MAX_REQUESTS_PER_WINDOW = 25
    private const val WINDOW_MS = 60_000L
    private const val BACKOFF_429_MS = 180_000L
    private const val USER_AGENT = "FoliaSpatial/0.8 (PICO Space Pro)"

    private val client = FoliaHttpClients.newClient(
        connectTimeoutSec = 4L,
        readTimeoutSec = 6L,
        callTimeoutSec = 8L,
    )

    private val requestTimestamps = ArrayDeque<Long>()
    private var backoffUntilMs: Long = 0L

    data class AmllFetchResult(
        val formatLabel: String,
        val lines: List<LyricLine>,
        val isExactIdMatch: Boolean,
    )

    private val cache = object : LinkedHashMap<String, AmllFetchResult>(64, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, AmllFetchResult>?,
        ): Boolean = size > 64
    }

    @Synchronized
    internal fun tryAcquireRateSlot(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (nowMs < backoffUntilMs) return false
        while (requestTimestamps.isNotEmpty() && nowMs - requestTimestamps.first() >= WINDOW_MS) {
            requestTimestamps.removeFirst()
        }
        if (requestTimestamps.size >= MAX_REQUESTS_PER_WINDOW) {
            return false
        }
        requestTimestamps.addLast(nowMs)
        return true
    }

    @Synchronized
    internal fun recordHttp429Backoff(nowMs: Long = System.currentTimeMillis()) {
        backoffUntilMs = maxOf(backoffUntilMs, nowMs + BACKOFF_429_MS)
    }

    @Synchronized
    internal fun resetRateLimiterForTest() {
        requestTimestamps.clear()
        backoffUntilMs = 0L
        cache.clear()
    }

    @Synchronized
    private fun getCached(key: String): AmllFetchResult? = cache[key]

    @Synchronized
    private fun putCached(key: String, value: AmllFetchResult) {
        cache[key] = value
    }

    suspend fun fetchLyricsForTrack(track: TrackItem): Pair<String, List<LyricLine>>? =
        fetchLyricsForTrackWithMeta(track)?.let { it.formatLabel to it.lines }

    suspend fun fetchLyricsForTrackWithMeta(track: TrackItem): AmllFetchResult? =
        withContext(Dispatchers.IO) {
            val cacheKey = buildCacheKey(track)
            getCached(cacheKey)?.let { return@withContext it }

            val directUrls = buildDirectCandidateUrls(track)
            for (url in directUrls) {
                val body = fetchTextRespectingLimit(url) ?: continue
                val parsed = extractAndParseLyricPayload(
                    rawBody = body,
                    track = track,
                    allowFollowUpFetch = false,
                )
                if (parsed != null) {
                    val result = AmllFetchResult(
                        formatLabel = parsed.first,
                        lines = parsed.second,
                        isExactIdMatch = true,
                    )
                    putCached(cacheKey, result)
                    return@withContext result
                }
            }

            val cleanTitle = track.title.trim()
            if (cleanTitle.isNotEmpty()) {
                val cleanArtist = track.artist.trim()
                    .takeUnless {
                        it == "未知艺人" ||
                            it == "未知歌手" ||
                            it == "本地音乐" ||
                            it.equals("unknown", ignoreCase = true) ||
                            it.equals("<unknown>", ignoreCase = true)
                    }
                    .orEmpty()
                val query = "$cleanTitle $cleanArtist".trim()
                val encodedQ = URLEncoder.encode(query, "UTF-8")
                val searchUrl = "https://api.amll.dev/v1/lyrics/search?q=$encodedQ"
                val searchBody = fetchTextRespectingLimit(searchUrl)
                if (!searchBody.isNullOrBlank()) {
                    val parsed = extractAndParseLyricPayload(
                        rawBody = searchBody,
                        track = track,
                        allowFollowUpFetch = true,
                    )
                    if (parsed != null) {
                        val result = AmllFetchResult(
                            formatLabel = parsed.first,
                            lines = parsed.second,
                            isExactIdMatch = false,
                        )
                        putCached(cacheKey, result)
                        return@withContext result
                    }
                }
            }

            null
        }

    /**
     * Searches AMLL TTML DB (`api.amll.dev/v1/lyrics/search`) and resolves up to [limit]
     * lyric candidates while respecting the shared sliding-window rate limiter.
     */
    suspend fun searchLyricCandidates(
        query: String,
        durationMs: Long = 240_000L,
        limit: Int = 4,
    ): List<LyricCandidate> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty() || limit <= 0) return@withContext emptyList()
        val safeLimit = limit.coerceIn(1, 8)
        val safeDurationMs = durationMs.coerceAtLeast(1_000L)

        val encodedQ = URLEncoder.encode(cleanQuery, "UTF-8")
        val searchUrl = "https://api.amll.dev/v1/lyrics/search?q=$encodedQ"
        val searchBody = fetchTextRespectingLimit(searchUrl) ?: return@withContext emptyList()
        parseSearchCandidatesPayload(
            rawBody = searchBody,
            fallbackQuery = cleanQuery,
            durationMs = safeDurationMs,
            limit = safeLimit,
        )
    }

    internal fun parseSearchCandidatesPayload(
        rawBody: String,
        fallbackQuery: String,
        durationMs: Long,
        limit: Int,
        followUpFetcher: (String) -> String? = { id ->
            val encodedId = URLEncoder.encode(id, "UTF-8")
            fetchTextRespectingLimit("https://api.amll.dev/v1/lyrics/get?id=$encodedId")
        },
    ): List<LyricCandidate> {
        val trimmed = rawBody.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty() || limit <= 0) return emptyList()

        if (looksLikeDirectLyricDocument(trimmed)) {
            val lines = LyricParser.parse(trimmed, durationMs = durationMs)
            if (lines.isEmpty()) return emptyList()
            return listOf(
                buildAmllCandidate(
                    id = "amll:${fallbackQuery.lowercase().hashCode().toUInt().toString(16)}",
                    title = fallbackQuery,
                    artist = "AMLL TTML DB",
                    durationMs = lines.lastOrNull()?.endMs?.coerceAtLeast(durationMs) ?: durationMs,
                    rawLyrics = trimmed,
                    lines = lines,
                ),
            )
        }

        val itemsArray: JSONArray = when {
            trimmed.startsWith("[") -> runCatching { JSONArray(trimmed) }.getOrNull()
            trimmed.startsWith("{") -> {
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
                extractInlineLyricFromObject(obj)?.let { inline ->
                    val lines = LyricParser.parse(inline, durationMs = durationMs)
                    if (lines.isNotEmpty()) {
                        return listOf(
                            buildAmllCandidate(
                                id = "amll:${extractSearchItemId(obj, 0)}",
                                title = extractSearchItemTitle(obj).ifBlank { fallbackQuery },
                                artist = extractSearchItemArtist(obj).ifBlank { "未知艺人" },
                                durationMs = extractSearchItemDurationMs(obj, durationMs),
                                rawLyrics = inline,
                                lines = lines,
                            ),
                        )
                    }
                }
                obj.optJSONArray("results")
                    ?: obj.optJSONArray("data")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("list")
                    ?: obj.optJSONObject("data")?.let { JSONArray().put(it) }
                    ?: JSONArray().put(obj)
            }
            else -> null
        } ?: return emptyList()

        val candidates = ArrayList<LyricCandidate>(minOf(limit, itemsArray.length()))
        val maxScan = minOf(itemsArray.length(), limit * 2)
        for (i in 0 until maxScan) {
            if (candidates.size >= limit) break
            val item = itemsArray.optJSONObject(i) ?: continue
            val itemId = extractSearchItemId(item, i)
            val itemDuration = extractSearchItemDurationMs(item, durationMs)
            val rawLyric = resolveRawLyricFromSearchItem(item, followUpFetcher) ?: continue
            val lines = LyricParser.parse(rawLyric, durationMs = itemDuration)
            if (lines.isEmpty()) continue

            val title = extractSearchItemTitle(item).ifBlank { fallbackQuery }
            val artist = extractSearchItemArtist(item).ifBlank { "未知艺人" }
            candidates.add(
                buildAmllCandidate(
                    id = "amll:$itemId",
                    title = title,
                    artist = artist,
                    durationMs = itemDuration,
                    rawLyrics = rawLyric,
                    lines = lines,
                ),
            )
        }
        return candidates
    }

    private fun resolveRawLyricFromSearchItem(
        obj: JSONObject,
        followUpFetcher: (String) -> String?,
    ): String? {
        extractInlineLyricFromObject(obj)?.let { return it }
        val rawId = obj.optString("id")
            .ifBlank { obj.optString("lyricId") }
            .ifBlank { obj.optString("file") }
            .trim()
        if (rawId.isEmpty()) return null

        val followBody = followUpFetcher(rawId)?.trim()?.removePrefix("\uFEFF") ?: return null
        if (looksLikeDirectLyricDocument(followBody)) {
            return followBody
        }
        if (followBody.startsWith("{")) {
            val followJson = runCatching { JSONObject(followBody) }.getOrNull()
            if (followJson != null) {
                extractInlineLyricFromObject(followJson)?.let { return it }
                followJson.optJSONObject("data")?.let { nested ->
                    extractInlineLyricFromObject(nested)?.let { return it }
                }
            }
        }
        return null
    }

    private fun extractSearchItemId(obj: JSONObject, fallbackIdx: Int): String =
        obj.optString("id")
            .ifBlank { obj.optString("lyricId") }
            .ifBlank { obj.optString("file") }
            .trim()
            .ifBlank { "item_$fallbackIdx" }

    private fun extractSearchItemTitle(obj: JSONObject): String =
        obj.optString("title")
            .ifBlank { obj.optString("name") }
            .ifBlank { obj.optString("musicName") }
            .trim()

    private fun extractSearchItemArtist(obj: JSONObject): String {
        val artistsArr = obj.optJSONArray("artists")
        if (artistsArr != null && artistsArr.length() > 0) {
            val joined = (0 until artistsArr.length()).mapNotNull { idx ->
                val elem = artistsArr.opt(idx)
                when (elem) {
                    is JSONObject -> elem.optString("name").trim().takeIf { it.isNotEmpty() }
                    is String -> elem.trim().takeIf { it.isNotEmpty() }
                    else -> null
                }
            }.joinToString(" / ")
            if (joined.isNotBlank()) return joined
        }
        return obj.optString("artist")
            .ifBlank { obj.optString("artists") }
            .ifBlank { obj.optString("singer") }
            .trim()
    }

    private fun extractSearchItemDurationMs(obj: JSONObject, fallbackDurationMs: Long): Long {
        val ms = obj.optLong("durationMs", 0L)
        if (ms > 0L) return ms
        val rawDur = obj.optDouble("duration", 0.0)
        if (rawDur > 0.0) {
            return if (rawDur > 1_500.0) rawDur.toLong() else (rawDur * 1000.0).toLong()
        }
        return fallbackDurationMs
    }

    private fun buildAmllCandidate(
        id: String,
        title: String,
        artist: String,
        durationMs: Long,
        rawLyrics: String,
        lines: List<LyricLine>,
    ): LyricCandidate {
        val sanitized = LyricSanitizer.sanitize(lines, enabled = true)
        val preview = sanitized.asSequence()
            .map { it.text.trim() }
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString(" / ")
            .take(90)
        return LyricCandidate(
            id = id,
            providerLabel = "AMLLDB",
            formatLabel = "TTML",
            title = title,
            artist = artist,
            durationMs = durationMs,
            isWordByWord = lines.any { it.hasAuthenticWordTimings && it.syllables.size > 1 },
            hasTranslation = lines.any { !it.translation.isNullOrBlank() },
            hasPhonetic = lines.any { !it.phonetic.isNullOrBlank() },
            rawLyrics = rawLyrics,
            previewSnippet = preview,
        )
    }

    internal fun buildDirectCandidateUrls(track: TrackItem): List<String> {
        val urls = ArrayList<String>(4)
        if (track.sourceType == MusicSourceType.NETEASE_CLOUD && track.numericSongId > 0L) {
            val id = track.numericSongId
            urls.add("https://api.amll.dev/v1/lyrics/get?ncmMusicId=$id")
            urls.add("https://raw.githubusercontent.com/Steve-xmh/amll-ttml-db/main/ncm-lyrics/$id.ttml")
        }
        if (track.sourceType == MusicSourceType.QQ_MUSIC) {
            val ids = linkedSetOf<String>()
            track.sourceRef.trim().takeIf { it.isNotEmpty() }?.let(ids::add)
            if (track.numericSongId > 0L) ids.add(track.numericSongId.toString())
            track.mediaMid?.trim()?.takeIf { it.isNotEmpty() }?.let(ids::add)
            for (rawId in ids) {
                val encodedId = URLEncoder.encode(rawId, "UTF-8")
                urls.add("https://api.amll.dev/v1/lyrics/get?qqMusicId=$encodedId")
                urls.add("https://raw.githubusercontent.com/Steve-xmh/amll-ttml-db/main/qq-lyrics/$encodedId.ttml")
            }
        }
        return urls
    }

    private fun fetchTextRespectingLimit(url: String): String? {
        if (!tryAcquireRateSlot()) return null
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 429) {
                    recordHttp429Backoff()
                    return@use null
                }
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.trim()?.takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    private fun extractAndParseLyricPayload(
        rawBody: String,
        track: TrackItem,
        allowFollowUpFetch: Boolean,
    ): Pair<String, List<LyricLine>>? {
        val trimmed = rawBody.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return null

        if (looksLikeDirectLyricDocument(trimmed)) {
            return parseRawLyricText(trimmed, track.durationMs)
        }

        if (trimmed.startsWith("{")) {
            val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
            extractInlineLyricFromObject(obj)?.let { inlineText ->
                parseRawLyricText(inlineText, track.durationMs)?.let { return it }
            }
            val nestedArr = obj.optJSONArray("results")
                ?: obj.optJSONArray("data")
                ?: obj.optJSONArray("items")
                ?: obj.optJSONArray("list")
            if (nestedArr != null) {
                extractFromSearchArray(nestedArr, track, allowFollowUpFetch)?.let { return it }
            }
            val nestedObj = obj.optJSONObject("data")
            if (nestedObj != null) {
                extractInlineLyricFromObject(nestedObj)?.let { inlineText ->
                    parseRawLyricText(inlineText, track.durationMs)?.let { return it }
                }
                if (allowFollowUpFetch) {
                    followUpByIdObject(nestedObj, track.durationMs)?.let { return it }
                }
            }
            if (allowFollowUpFetch) {
                followUpByIdObject(obj, track.durationMs)?.let { return it }
            }
            return null
        }

        if (trimmed.startsWith("[")) {
            val arr = runCatching { JSONArray(trimmed) }.getOrNull() ?: return null
            return extractFromSearchArray(arr, track, allowFollowUpFetch)
        }

        return null
    }

    private fun extractFromSearchArray(
        arr: JSONArray,
        track: TrackItem,
        allowFollowUpFetch: Boolean,
    ): Pair<String, List<LyricLine>>? {
        if (arr.length() == 0) return null
        for (i in 0 until minOf(arr.length(), 4)) {
            val item = arr.optJSONObject(i) ?: continue
            extractInlineLyricFromObject(item)?.let { inlineText ->
                parseRawLyricText(inlineText, track.durationMs)?.let { return it }
            }
        }
        if (!allowFollowUpFetch) return null
        val bestItem = pickBestSearchItem(arr, track) ?: return null
        return followUpByIdObject(bestItem, track.durationMs)
    }

    private fun pickBestSearchItem(arr: JSONArray, track: TrackItem): JSONObject? {
        val normTitle = track.title.trim().lowercase()
        val normArtist = track.artist.trim().lowercase()
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until minOf(arr.length(), 6)) {
            val obj = arr.optJSONObject(i) ?: continue
            val itemTitle = (
                obj.optString("title")
                    .ifBlank { obj.optString("name") }
                    .ifBlank { obj.optString("musicName") }
                ).trim().lowercase()
            val itemArtist = (
                obj.optString("artist")
                    .ifBlank { obj.optString("artists") }
                    .ifBlank { obj.optString("singer") }
                ).trim().lowercase()
            var score = 10 - i
            if (normTitle.isNotEmpty() && itemTitle.isNotEmpty()) {
                if (itemTitle == normTitle) score += 40
                else if (itemTitle.contains(normTitle) || normTitle.contains(itemTitle)) score += 20
            }
            if (normArtist.isNotEmpty() && itemArtist.isNotEmpty()) {
                if (itemArtist.contains(normArtist) || normArtist.contains(itemArtist)) score += 15
            }
            if (score > bestScore) {
                bestScore = score
                bestObj = obj
            }
        }
        return bestObj
    }

    private fun followUpByIdObject(
        obj: JSONObject,
        durationMs: Long,
    ): Pair<String, List<LyricLine>>? {
        val id = obj.optString("id")
            .ifBlank { obj.optString("lyricId") }
            .ifBlank { obj.optString("file") }
            .trim()
        if (id.isNotEmpty()) {
            val encodedId = URLEncoder.encode(id, "UTF-8")
            val followBody = fetchTextRespectingLimit("https://api.amll.dev/v1/lyrics/get?id=$encodedId")
            if (!followBody.isNullOrBlank()) {
                val trimmed = followBody.trim().removePrefix("\uFEFF")
                if (looksLikeDirectLyricDocument(trimmed)) {
                    return parseRawLyricText(trimmed, durationMs)
                }
                if (trimmed.startsWith("{")) {
                    val followJson = runCatching { JSONObject(trimmed) }.getOrNull()
                    if (followJson != null) {
                        extractInlineLyricFromObject(followJson)?.let {
                            return parseRawLyricText(it, durationMs)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun extractInlineLyricFromObject(obj: JSONObject): String? {
        val candidates = listOf("ttml", "lyric", "rawLyric", "content", "lyrics")
        for (key in candidates) {
            val v = obj.optString(key).trim()
            if (v.isNotEmpty() && v != "null" && looksLikeDirectLyricDocument(v)) {
                return v
            }
        }
        return null
    }

    private val LRC_HEAD_REGEX = Regex("^\\[(?:\\d{1,8}[:,]\\d|[a-zA-Z]{2,8}:)")

    private fun looksLikeDirectLyricDocument(text: String): Boolean {
        val t = text.trimStart()
        if (t.isEmpty() || t.startsWith("{")) return false
        if (t.startsWith("<tt", ignoreCase = true) || t.startsWith("<?xml", ignoreCase = true)) {
            return true
        }
        if (t.startsWith("<") && t.contains("<p ", ignoreCase = true) && t.contains("begin=")) {
            return true
        }
        return LRC_HEAD_REGEX.containsMatchIn(t)
    }

    private fun parseRawLyricText(
        rawText: String,
        durationMs: Long,
    ): Pair<String, List<LyricLine>>? {
        val lines = LyricParser.parse(rawText, durationMs = durationMs)
        if (lines.isEmpty()) return null
        return LyricParser.detectFormat(rawText) to lines
    }

    private fun buildCacheKey(track: TrackItem): String =
        "${track.sourceType.name}|${track.numericSongId}|${track.mediaMid.orEmpty()}|${track.sourceRef}|${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"
}
