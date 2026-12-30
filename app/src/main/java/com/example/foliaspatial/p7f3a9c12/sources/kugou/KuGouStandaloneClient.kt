package com.example.foliaspatial.p7f3a9c12.sources.kugou

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.OnlineAccountSession
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.optCleanString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil

data class KuGouResolvedAudio(
    val url: String,
    val isFreeTrial: Boolean = false,
)

/**
 * Standalone KuGou Music client supporting signed `complexsearch` (`appid=3116`),
 * mobile rank & playlist exploration with curated Bravais wall fallback, multi-quality
 * audio stream resolution, and KRC word-by-word decrypted lyrics.
 */
object KuGouStandaloneClient {

    const val SIGN_SALT = "LnT6xpN3khm36zse0QzvmgTZ3waWdRSA"

    private const val PREFS_NAME = "folia_kugou_auth"
    private const val KEY_COOKIE = "cookie"
    private const val KEY_USERID = "userid"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR = "avatar"

    private const val HEADER_HQ_HASH = "X-KuGou-HQHash"
    private const val HEADER_SQ_HASH = "X-KuGou-SQHash"

    private const val SEARCH_UA = "Android14-1070-11070-201-0-SearchSong-wifi"
    private const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 15; PICO Space Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val BARE_COVER_FILENAME_REGEX = Regex("""^\d{8,}\.(jpg|jpeg|png|webp)$""", RegexOption.IGNORE_CASE)
    private val SIZE_PLACEHOLDER_REGEX = Regex("""\{size\}|%7Bsize%7D""", RegexOption.IGNORE_CASE)
    private val STDMUSIC_SIZE_REGEX = Regex("""/stdmusic/\d+/""")
    private val HTML_EM_TAG_REGEX = Regex("""</?em[^>]*>""", RegexOption.IGNORE_CASE)

    private val ACCENT_COLORS = longArrayOf(
        0xFF60A5FAL,
        0xFF38BDF8L,
        0xFFFBBF24L,
        0xFF34D399L,
        0xFFA78BFAL,
        0xFFFB7185L,
    )

    private data class CuratedSeed(
        val keyword: String,
        val title: String,
        val subtitle: String,
    )

    private val CURATED_SEEDS = listOf(
        CuratedSeed("周杰伦 精选", "华语流行金曲", "酷狗精选 · 经典逐字热歌"),
        CuratedSeed("粤语经典 怀旧", "粤语黄金年代", "酷狗精选 · 港乐经典流光"),
        CuratedSeed("动漫 ACG 燃曲", "二次元 ACG 漫游", "酷狗精选 · 动画主题曲集"),
        CuratedSeed("国风古风 戏腔", "国风新韵星墙", "酷狗精选 · 东方诗意旋律"),
        CuratedSeed("欧美流行 热单", "欧美潮流前线", "酷狗精选 · 全球流行精选"),
        CuratedSeed("林俊杰 热门", "都市深情叙事", "酷狗精选 · 华语实力唱作"),
        CuratedSeed("深夜治愈 民谣", "深夜微光治愈", "酷狗精选 · 轻柔晚安声场"),
        CuratedSeed("电音 律动 节拍", "空间电子律动", "酷狗精选 · 沉浸节奏空间"),
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        val hexDigits = "0123456789abcdef"
        val out = CharArray(digest.size * 2)
        for (i in digest.indices) {
            val b = digest[i].toInt() and 0xFF
            out[i * 2] = hexDigits[b ushr 4]
            out[i * 2 + 1] = hexDigits[b and 0x0F]
        }
        return String(out)
    }

    fun computeSearchSignature(params: Map<String, String>): String {
        val joined = params.toSortedMap().entries.joinToString("") { (k, v) -> "$k=$v" }
        return md5Hex(SIGN_SALT + joined + SIGN_SALT)
    }

    fun buildSignedSearchUrl(
        keyword: String,
        page: Int = 1,
        pageSize: Int = 30,
        nowMs: Long = System.currentTimeMillis(),
        scheme: String = "https",
    ): Pair<String, Map<String, String>> {
        val safeScheme = if (scheme.equals("http", ignoreCase = true)) "http" else "https"
        val clienttime = (nowMs / 1000L).toString()
        val mid = md5Hex(nowMs.toString())
        val params = sortedMapOf(
            "appid" to "3116",
            "clienttime" to clienttime,
            "clientver" to "11070",
            "dfid" to "-",
            "iscorrection" to "1",
            "keyword" to keyword.trim(),
            "mid" to mid,
            "page" to page.coerceAtLeast(1).toString(),
            "pagesize" to pageSize.coerceIn(1, 50).toString(),
            "platform" to "AndroidFilter",
            "sorttype" to "0",
            "token" to "",
            "userid" to "0",
            "uuid" to "-",
        )
        val signature = computeSearchSignature(params)
        val queryString = params.entries.joinToString("&") { (k, v) ->
            val encodedValue = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
            "$k=$encodedValue"
        }
        val url = "$safeScheme://complexsearch.kugou.com/v2/search/song?$queryString&signature=$signature"
        val headers = mapOf(
            "User-Agent" to SEARCH_UA,
            "KG-Rec" to "1",
            "KG-RC" to "1",
            "KG-CLIENTTIMEMS" to nowMs.toString(),
            "mid" to mid,
            "x-router" to "complexsearch.kugou.com",
        )
        return url to headers
    }

    fun normalizeCoverUrl(rawUrl: String?, size: Int = 400): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return null

        val safeSize = size.coerceAtLeast(64)
        if (BARE_COVER_FILENAME_REGEX.matches(trimmed)) {
            return "https://c1.kgimg.com/stdmusic/$safeSize/${trimmed.take(8)}/$trimmed"
        }

        var normalized = trimmed
            .replace(SIZE_PLACEHOLDER_REGEX, safeSize.toString())
            .replace(STDMUSIC_SIZE_REGEX, "/stdmusic/$safeSize/")

        if (normalized.startsWith("//")) {
            normalized = "https:$normalized"
        } else if (normalized.startsWith("http://", ignoreCase = true)) {
            val afterScheme = normalized.substring(7)
            val host = afterScheme.substringBefore('/').substringBefore(':').lowercase()
            if (
                host == "kgimg.com" ||
                host.endsWith(".kgimg.com") ||
                host == "kugou.com" ||
                host.endsWith(".kugou.com")
            ) {
                normalized = "https://$afterScheme"
            }
        }
        return normalized
    }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSavedAccount(ctx: Context): OnlineAccountSession {
        val sp = prefs(ctx)
        val cookie = sp.getString(KEY_COOKIE, "").orEmpty()
        val userId = sp.getString(KEY_USERID, "").orEmpty()
        val loggedIn = cookie.isNotBlank() && userId.isNotBlank() && userId != "0"
        return if (loggedIn) {
            val nickname = sp.getString(KEY_NICKNAME, "").orEmpty()
                .ifBlank { "酷狗用户 ${userId.takeLast(4)}" }
            val avatar = sp.getString(KEY_AVATAR, "").orEmpty().takeIf { it.isNotBlank() }
            OnlineAccountSession(
                platform = QrLoginPlatform.KUGOU,
                loggedIn = true,
                userId = userId,
                nickname = nickname,
                avatarUrl = avatar,
            )
        } else {
            OnlineAccountSession(platform = QrLoginPlatform.KUGOU)
        }
    }

    suspend fun applyManualCookie(ctx: Context, rawCookie: String): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleaned = rawCookie.replace("\r", " ").replace("\n", "; ").trim()
                require(cleaned.isNotBlank()) { "Cookie 不能为空" }
                val cookieMap = parseCookiePairs(cleaned)
                require(cookieMap.isNotEmpty()) { "未找到有效的 Cookie 键值对" }

                val formattedCookie = formatCookiePairs(cookieMap)
                val nestedKuGooMap = parseNestedAmpersandPairs(
                    findCaseInsensitive(cookieMap, "KuGoo").orEmpty()
                )

                val extractedUserId = listOfNotNull(
                    findCaseInsensitive(cookieMap, "userid"),
                    findCaseInsensitive(cookieMap, "KugooID"),
                    findCaseInsensitive(nestedKuGooMap, "KugooID"),
                    findCaseInsensitive(cookieMap, "uid"),
                    findCaseInsensitive(cookieMap, "KugooUid"),
                    findCaseInsensitive(cookieMap, "t1"),
                    findCaseInsensitive(nestedKuGooMap, "t1"),
                ).map { it.trim() }
                    .firstOrNull { it.isNotBlank() && it != "0" }
                    ?: md5Hex(formattedCookie).take(8)

                val rawNick = findCaseInsensitive(cookieMap, "NickName")
                    ?: findCaseInsensitive(nestedKuGooMap, "NickName")
                    ?: findCaseInsensitive(cookieMap, "UserName")
                    ?: ""
                val decodedNick = runCatching { URLDecoder.decode(rawNick, "UTF-8") }
                    .getOrDefault(rawNick)
                    .trim()
                val existingNick = prefs(ctx).getString(KEY_NICKNAME, "").orEmpty()
                val nickname = decodedNick
                    .ifBlank { existingNick }
                    .ifBlank { "酷狗用户 ${extractedUserId.takeLast(4)}" }

                val rawAvatar = findCaseInsensitive(cookieMap, "Pic")
                    ?: findCaseInsensitive(nestedKuGooMap, "Pic")
                    ?: ""
                val decodedAvatar = runCatching { URLDecoder.decode(rawAvatar, "UTF-8") }
                    .getOrDefault(rawAvatar)
                    .trim()
                val avatarUrl = normalizeCoverUrl(decodedAvatar)

                prefs(ctx).edit()
                    .putString(KEY_COOKIE, formattedCookie)
                    .putString(KEY_USERID, extractedUserId)
                    .putString(KEY_NICKNAME, nickname)
                    .putString(KEY_AVATAR, avatarUrl.orEmpty())
                    .apply()

                getSavedAccount(ctx)
            }
        }

    fun logout(ctx: Context): OnlineAccountSession {
        prefs(ctx).edit().clear().apply()
        return OnlineAccountSession(platform = QrLoginPlatform.KUGOU)
    }

    suspend fun searchSongs(
        ctx: Context,
        query: String,
        limit: Int = 30,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            if (q.isEmpty()) return@runCatching emptyList()
            val safeLimit = limit.coerceIn(1, 50)
            val savedCookie = runCatching { prefs(ctx).getString(KEY_COOKIE, "").orEmpty() }.getOrDefault("")

            for (scheme in listOf("https", "http")) {
                val tracks = runCatching {
                    searchViaComplexSearch(q, safeLimit, scheme, savedCookie)
                }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) return@runCatching tracks
            }

            for (scheme in listOf("https", "http")) {
                val tracks = runCatching {
                    searchViaMobileCdn(q, safeLimit, scheme, savedCookie)
                }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) return@runCatching tracks
            }

            emptyList()
        }
    }

    suspend fun fetchExploreTiles(
        ctx: Context,
        category: ExploreCategory = ExploreCategory.RECOMMEND,
    ): Result<List<PlaylistTile>> = withContext(Dispatchers.IO) {
        runCatching {
            val savedCookie = runCatching { prefs(ctx).getString(KEY_COOKIE, "").orEmpty() }.getOrDefault("")
            val primaryTiles = if (category == ExploreCategory.TOPLIST) {
                runCatching { fetchRankTiles(savedCookie) }.getOrDefault(emptyList())
            } else {
                runCatching { fetchPlistIndexTiles(savedCookie) }.getOrDefault(emptyList())
            }

            if (primaryTiles.size >= 6) {
                return@runCatching decorateExploreTiles(primaryTiles)
            }

            val merged = LinkedHashMap<String, PlaylistTile>()
            for (tile in primaryTiles) {
                merged[tile.id] = tile
            }
            val curated = buildCuratedFallbackTiles(ctx, category == ExploreCategory.TOPLIST)
            for (tile in curated) {
                if (tile.id !in merged) {
                    merged[tile.id] = tile
                }
            }
            decorateExploreTiles(merged.values.toList())
        }
    }

    suspend fun openPlaylistTracks(
        ctx: Context,
        tile: PlaylistTile,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (tile.preloadedTracks.isNotEmpty()) {
                return@runCatching tile.preloadedTracks
            }
            val savedCookie = runCatching { prefs(ctx).getString(KEY_COOKIE, "").orEmpty() }.getOrDefault("")
            val id = tile.id.trim()

            val loaded: List<TrackItem> = when {
                id.startsWith("kg_rank:") -> {
                    val rankId = id.removePrefix("kg_rank:").trim()
                    runCatching { fetchRankTracks(rankId, tile.coverUrl, savedCookie) }
                        .getOrDefault(emptyList())
                }
                id.startsWith("kg_plist:") -> {
                    val specialId = id.removePrefix("kg_plist:").trim()
                    runCatching { fetchSpecialPlaylistTracks(specialId, tile.coverUrl, savedCookie) }
                        .getOrDefault(emptyList())
                }
                id.startsWith("kg_curated:") -> {
                    val kw = id.removePrefix("kg_curated:").trim().ifBlank { tile.title }
                    searchSongs(ctx, kw, 28).getOrDefault(emptyList())
                }
                id.all { it.isDigit() } && id.isNotEmpty() -> {
                    runCatching { fetchSpecialPlaylistTracks(id, tile.coverUrl, savedCookie) }
                        .getOrDefault(emptyList())
                }
                else -> emptyList()
            }

            if (loaded.isNotEmpty()) {
                loaded
            } else {
                searchSongs(ctx, tile.title, 25).getOrDefault(emptyList())
            }
        }
    }

    suspend fun resolveAudioStream(
        ctx: Context,
        track: TrackItem,
        quality: OnlineAudioQuality = OnlineAudioQuality.EXHIGH,
    ): Result<KuGouResolvedAudio> = withContext(Dispatchers.IO) {
        runCatching {
            val baseHash = track.sourceRef.removePrefix("kugou_").trim()
            val hqHash = track.httpHeaders[HEADER_HQ_HASH]?.trim().orEmpty()
            val sqHash = track.httpHeaders[HEADER_SQ_HASH]?.trim().orEmpty()

            val orderedHashes = when (quality) {
                OnlineAudioQuality.LOSSLESS -> listOf(sqHash, hqHash, baseHash)
                OnlineAudioQuality.EXHIGH -> listOf(hqHash, baseHash)
                OnlineAudioQuality.STANDARD -> listOf(baseHash)
            }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }

            require(orderedHashes.isNotEmpty()) { "酷狗曲目缺少有效的音频 Hash" }
            val savedCookie = runCatching { prefs(ctx).getString(KEY_COOKIE, "").orEmpty() }.getOrDefault("")

            for (hash in orderedHashes) {
                val fromPlayInfo = runCatching {
                    queryMobilePlayInfo(hash, track.durationMs, savedCookie)
                }.getOrNull()
                if (fromPlayInfo != null && fromPlayInfo.url.isNotBlank()) {
                    return@runCatching fromPlayInfo
                }

                val fromWwwApi = runCatching {
                    queryWwwPlayGetData(
                        hash = hash,
                        albumId = track.mediaMid.orEmpty(),
                        albumAudioId = track.numericSongId,
                        trackDurationMs = track.durationMs,
                        savedCookie = savedCookie,
                    )
                }.getOrNull()
                if (fromWwwApi != null && fromWwwApi.url.isNotBlank()) {
                    return@runCatching fromWwwApi
                }
            }

            error("未能解析酷狗音乐播放地址（可能为 VIP 专享或版权受限曲目）")
        }
    }

    suspend fun fetchLyrics(track: TrackItem): Result<Pair<String, List<LyricLine>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val hash = track.sourceRef.removePrefix("kugou_").trim()
                val durationMs = track.durationMs.coerceAtLeast(1000L)
                val albumAudioId = track.numericSongId.takeIf { it > 0L }?.toString().orEmpty()

                var candidates = queryLyricCandidates(
                    hash = hash,
                    durationMs = durationMs,
                    albumAudioId = albumAudioId,
                    keyword = null,
                )
                if (candidates.length() == 0 && track.title.isNotBlank()) {
                    val kw = "${track.artist} - ${track.title}".trim(' ', '-')
                    candidates = queryLyricCandidates(
                        hash = hash,
                        durationMs = durationMs,
                        albumAudioId = albumAudioId,
                        keyword = kw,
                    )
                }
                if (candidates.length() == 0) {
                    error("未找到酷狗歌词候选")
                }

                val maxToTry = minOf(candidates.length(), 2)
                for (i in 0 until maxToTry) {
                    val cand = candidates.optJSONObject(i) ?: continue
                    val id = cand.optCleanString("id")
                    val accessKey = cand.optCleanString("accesskey")
                    if (id.isEmpty() || accessKey.isEmpty()) continue

                    val krcLines = runCatching {
                        downloadAndParseKrc(id, accessKey, track.durationMs)
                    }.getOrNull()
                    if (!krcLines.isNullOrEmpty()) {
                        return@runCatching "KRC" to krcLines
                    }

                    val lrcLines = runCatching {
                        downloadAndParseLrc(id, accessKey, track.durationMs)
                    }.getOrNull()
                    if (!lrcLines.isNullOrEmpty()) {
                        return@runCatching "LRC" to lrcLines
                    }
                }

                error("酷狗歌词内容为空或解析失败")
            }
        }

    suspend fun findCrossSourceWordLyrics(
        ctx: Context,
        title: String,
        artist: String,
        durationMs: Long,
    ): List<LyricLine> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanArtist = artist.trim().takeUnless { it == "未知艺人" }.orEmpty()
            val query = "${title.trim()} $cleanArtist".trim()
            if (query.isEmpty()) return@runCatching emptyList()

            val candidates = searchSongs(ctx, query, limit = 6).getOrNull().orEmpty()
            if (candidates.isEmpty()) return@runCatching emptyList()

            val normTitle = normalizeMatchToken(title)
            val normArtist = normalizeMatchToken(cleanArtist)

            val ranked = candidates.filter { cand ->
                durationMs <= 0L || cand.durationMs <= 0L || abs(cand.durationMs - durationMs) <= 25_000L
            }.sortedByDescending { cand ->
                var score = 0
                val ct = normalizeMatchToken(cand.title)
                val ca = normalizeMatchToken(cand.artist)
                if (normTitle.isNotEmpty() && ct == normTitle) score += 60
                else if (normTitle.isNotEmpty() && (ct.contains(normTitle) || normTitle.contains(ct))) score += 35
                if (normArtist.isNotEmpty() && (ca.contains(normArtist) || normArtist.contains(ca))) score += 25
                if (durationMs > 0L && cand.durationMs > 0L) {
                    val diff = abs(cand.durationMs - durationMs)
                    when {
                        diff <= 3_500L -> score += 30
                        diff <= 9_000L -> score += 15
                    }
                }
                score
            }

            for (match in ranked.take(2)) {
                val (fmt, lines) = fetchLyrics(match).getOrNull() ?: continue
                if (fmt == "KRC" && lines.isNotEmpty()) {
                    return@runCatching lines
                }
            }
            emptyList()
        }.getOrDefault(emptyList())
    }

    private fun searchViaComplexSearch(
        query: String,
        limit: Int,
        scheme: String,
        savedCookie: String,
    ): List<TrackItem> {
        val (url, signedHeaders) = buildSignedSearchUrl(
            keyword = query,
            page = 1,
            pageSize = limit,
            scheme = scheme,
        )
        val reqBuilder = Request.Builder().url(url).get()
        for ((k, v) in signedHeaders) {
            reqBuilder.header(k, v)
        }
        if (savedCookie.isNotBlank()) {
            reqBuilder.header("Cookie", savedCookie)
        }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = unwrapJsonBody(resp.body?.string().orEmpty())
            if (body.isEmpty()) return emptyList()
            val root = JSONObject(body)
            val lists = root.optJSONObject("data")?.optJSONArray("lists") ?: return emptyList()
            val out = ArrayList<TrackItem>(lists.length())
            for (i in 0 until lists.length()) {
                val obj = lists.optJSONObject(i) ?: continue
                parseComplexSearchTrack(obj)?.let { out.add(it) }
            }
            return out
        }
    }

    private fun parseComplexSearchTrack(obj: JSONObject): TrackItem? {
        val fileHash = obj.optCleanString("FileHash")
            .ifBlank { obj.optCleanString("Hash") }
            .ifBlank { obj.optCleanString("HQFileHash") }
            .ifBlank { obj.optCleanString("SQFileHash") }
        if (fileHash.isEmpty()) return null

        val hqHash = obj.optCleanString("HQFileHash").ifBlank { obj.optCleanString("320hash") }
        val sqHash = obj.optCleanString("SQFileHash").ifBlank { obj.optCleanString("sqhash") }

        val rawSongName = stripHighlightTags(
            obj.optCleanString("OriSongName").ifBlank { obj.optCleanString("SongName") }
        )
        val rawSingerName = stripHighlightTags(obj.optCleanString("SingerName"))
            .ifBlank { joinSingersArray(obj.optJSONArray("Singers")) }
        val fileName = stripHighlightTags(obj.optCleanString("FileName"))
        val (title, artist) = resolveTitleAndArtist(rawSongName, rawSingerName, fileName)
        if (title.isBlank()) return null

        val albumName = stripHighlightTags(obj.optCleanString("AlbumName"))
        val durationSec = obj.optLong("Duration", obj.optLong("duration", 0L))
        val durationMs = if (durationSec > 0L) durationSec * 1000L else 240_000L

        val rawCover = obj.optJSONObject("trans_param")?.optCleanString("union_cover").orEmpty()
            .ifBlank { obj.optCleanString("UnionCover") }
            .ifBlank { obj.optCleanString("Image") }
            .ifBlank { obj.optCleanString("imgurl") }
        val coverUrl = normalizeCoverUrl(rawCover, 400)

        val audioId = obj.optLong("Audioid", 0L).takeIf { it > 0L }
            ?: obj.optLong("MixSongID", 0L).takeIf { it > 0L }
            ?: obj.optLong("album_audio_id", 0L)
        val albumId = obj.optCleanString("AlbumID")
            .ifBlank { obj.optLong("AlbumID", 0L).takeIf { it > 0L }?.toString().orEmpty() }
            .takeIf { it.isNotBlank() && it != "0" }

        return buildKuGouTrackItem(
            baseHash = fileHash,
            hqHash = hqHash,
            sqHash = sqHash,
            title = title,
            artist = artist,
            album = albumName,
            durationMs = durationMs,
            coverUrl = coverUrl,
            audioId = audioId,
            albumId = albumId,
        )
    }

    private fun searchViaMobileCdn(
        query: String,
        limit: Int,
        scheme: String,
        savedCookie: String,
    ): List<TrackItem> {
        val safeScheme = if (scheme.equals("http", ignoreCase = true)) "http" else "https"
        val encodedKw = URLEncoder.encode(query, "UTF-8")
        val url = "$safeScheme://mobilecdn.kugou.com/api/v3/search/song" +
            "?format=json&keyword=$encodedKw&page=1&pagesize=$limit&showtype=1"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Referer", "https://m.kugou.com/")
            .apply {
                if (savedCookie.isNotBlank()) header("Cookie", savedCookie)
            }
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = unwrapJsonBody(resp.body?.string().orEmpty())
            if (body.isEmpty()) return emptyList()
            val root = JSONObject(body)
            val info = root.optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
            val out = ArrayList<TrackItem>(info.length())
            for (i in 0 until info.length()) {
                val obj = info.optJSONObject(i) ?: continue
                parseMobileTrackItem(obj, fallbackCoverUrl = null)?.let { out.add(it) }
            }
            return out
        }
    }

    private fun fetchRankTiles(savedCookie: String): List<PlaylistTile> {
        val urls = listOf(
            "https://m.kugou.com/rank/list&json=true",
            "https://m.kugou.com/rank/list?json=true",
        )
        for (url in urls) {
            val tiles = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", MOBILE_UA)
                    .header("Referer", "https://m.kugou.com/")
                    .apply { if (savedCookie.isNotBlank()) header("Cookie", savedCookie) }
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
                    val arr = root.optJSONObject("rank")?.optJSONArray("list") ?: return@use emptyList()
                    val list = ArrayList<PlaylistTile>(arr.length())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val rankId = obj.optCleanString("rankid")
                            .ifBlank { obj.optInt("rankid", 0).takeIf { it > 0 }?.toString().orEmpty() }
                        val rankName = obj.optCleanString("rankname")
                        if (rankId.isBlank() || rankName.isBlank()) continue
                        val imgUrl = obj.optCleanString("imgurl")
                            .ifBlank { obj.optCleanString("banner7url") }
                            .ifBlank { obj.optCleanString("album_img_9") }
                        val freq = obj.optCleanString("update_frequency", "每日更新")
                        list.add(
                            PlaylistTile(
                                id = "kg_rank:$rankId",
                                sourceType = MusicSourceType.KUGOU_MUSIC,
                                title = rankName,
                                subtitle = "酷狗榜单 · $freq",
                                coverUrl = normalizeCoverUrl(imgUrl, 400),
                                trackCount = obj.optInt("songcount", 30).coerceAtLeast(20),
                                playCount = obj.optLong("play_times", obj.optLong("playcount", 0L)),
                                accentColorHex = ACCENT_COLORS[list.size % ACCENT_COLORS.size],
                                isToplist = true,
                            )
                        )
                    }
                    list
                }
            }.getOrDefault(emptyList())
            if (tiles.isNotEmpty()) return tiles
        }
        return emptyList()
    }

    private fun fetchPlistIndexTiles(savedCookie: String): List<PlaylistTile> {
        val urls = listOf(
            "https://m.kugou.com/plist/index&json=true",
            "https://m.kugou.com/plist/index?json=true",
        )
        for (url in urls) {
            val tiles = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", MOBILE_UA)
                    .header("Referer", "https://m.kugou.com/")
                    .apply { if (savedCookie.isNotBlank()) header("Cookie", savedCookie) }
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
                    val arr = root.optJSONObject("plist")
                        ?.optJSONObject("list")
                        ?.optJSONArray("info")
                        ?: return@use emptyList()
                    val list = ArrayList<PlaylistTile>(arr.length())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val specialId = obj.optCleanString("specialid")
                            .ifBlank { obj.optLong("specialid", 0L).takeIf { it > 0L }?.toString().orEmpty() }
                        val specialName = obj.optCleanString("specialname")
                        if (specialId.isBlank() || specialName.isBlank()) continue
                        val imgUrl = obj.optCleanString("imgurl").ifBlank { obj.optCleanString("flexible_cover") }
                        val username = obj.optCleanString("username")
                        val intro = obj.optCleanString("intro")
                        val songCount = obj.optInt("songcount", 0)
                        val playCount = obj.optLong("playcount", 0L)
                        val subtitle = when {
                            username.isNotBlank() && songCount > 0 -> "$username · ${songCount}首"
                            intro.isNotBlank() -> intro.lineSequence().first().trim().take(28)
                            songCount > 0 -> "酷狗歌单 · ${songCount}首"
                            else -> "酷狗精选歌单"
                        }
                        list.add(
                            PlaylistTile(
                                id = "kg_plist:$specialId",
                                sourceType = MusicSourceType.KUGOU_MUSIC,
                                title = specialName,
                                subtitle = subtitle,
                                coverUrl = normalizeCoverUrl(imgUrl, 400),
                                trackCount = songCount,
                                playCount = playCount,
                                accentColorHex = ACCENT_COLORS[list.size % ACCENT_COLORS.size],
                                isToplist = false,
                            )
                        )
                    }
                    list
                }
            }.getOrDefault(emptyList())
            if (tiles.isNotEmpty()) return tiles
        }
        return emptyList()
    }

    private suspend fun buildCuratedFallbackTiles(
        ctx: Context,
        isToplistStyle: Boolean,
    ): List<PlaylistTile> {
        val out = ArrayList<PlaylistTile>(CURATED_SEEDS.size)
        for ((idx, seed) in CURATED_SEEDS.withIndex()) {
            val topTracks = searchSongs(ctx, seed.keyword, limit = 6).getOrDefault(emptyList())
            val cover = topTracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
            out.add(
                PlaylistTile(
                    id = "kg_curated:${seed.keyword}",
                    sourceType = MusicSourceType.KUGOU_MUSIC,
                    title = seed.title,
                    subtitle = seed.subtitle,
                    coverUrl = cover,
                    trackCount = if (topTracks.isNotEmpty()) 28 else 20,
                    accentColorHex = ACCENT_COLORS[idx % ACCENT_COLORS.size],
                    isFeaturedFrontLayer = idx < 3,
                    isToplist = isToplistStyle,
                )
            )
        }
        return out
    }

    private fun decorateExploreTiles(tiles: List<PlaylistTile>): List<PlaylistTile> {
        if (tiles.isEmpty()) return emptyList()
        val featuredCount = ceil(tiles.size * 0.35).toInt().coerceAtLeast(1)
        return tiles.mapIndexed { idx, tile ->
            tile.copy(
                accentColorHex = ACCENT_COLORS[idx % ACCENT_COLORS.size],
                isFeaturedFrontLayer = idx < featuredCount,
            )
        }
    }

    private fun fetchRankTracks(
        rankId: String,
        fallbackCoverUrl: String?,
        savedCookie: String,
    ): List<TrackItem> {
        val encodedId = URLEncoder.encode(rankId, "UTF-8")
        val url = "https://m.kugou.com/rank/info/?rankid=$encodedId&page=1&json=true"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Referer", "https://m.kugou.com/")
            .apply { if (savedCookie.isNotBlank()) header("Cookie", savedCookie) }
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
            val arr = root.optJSONObject("songs")?.optJSONArray("list")
                ?: root.optJSONObject("data")?.optJSONArray("info")
                ?: return emptyList()
            val out = ArrayList<TrackItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseMobileTrackItem(obj, fallbackCoverUrl)?.let { out.add(it) }
            }
            return out
        }
    }

    private fun fetchSpecialPlaylistTracks(
        specialId: String,
        fallbackCoverUrl: String?,
        savedCookie: String,
    ): List<TrackItem> {
        val encodedId = URLEncoder.encode(specialId, "UTF-8")
        val url = "https://m.kugou.com/plist/list/$encodedId?json=true"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Referer", "https://m.kugou.com/")
            .apply { if (savedCookie.isNotBlank()) header("Cookie", savedCookie) }
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
            val arr = root.optJSONObject("list")?.optJSONObject("list")?.optJSONArray("info")
                ?: root.optJSONObject("plist")?.optJSONObject("list")?.optJSONArray("info")
                ?: root.optJSONObject("songs")?.optJSONArray("list")
                ?: return emptyList()
            val out = ArrayList<TrackItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseMobileTrackItem(obj, fallbackCoverUrl)?.let { out.add(it) }
            }
            return out
        }
    }

    private fun parseMobileTrackItem(
        obj: JSONObject,
        fallbackCoverUrl: String?,
    ): TrackItem? {
        val baseHash = obj.optCleanString("hash")
            .ifBlank { obj.optCleanString("FileHash") }
            .ifBlank { obj.optCleanString("320hash") }
            .ifBlank { obj.optCleanString("sqhash") }
        if (baseHash.isEmpty()) return null

        val hqHash = obj.optCleanString("320hash").ifBlank { obj.optCleanString("HQFileHash") }
        val sqHash = obj.optCleanString("sqhash").ifBlank { obj.optCleanString("SQFileHash") }

        val rawSongName = stripHighlightTags(
            obj.optCleanString("songname").ifBlank { obj.optCleanString("songname_original") }
        )
        val rawSingerName = stripHighlightTags(obj.optCleanString("singername"))
            .ifBlank { joinAuthorsArray(obj.optJSONArray("authors")) }
        val fileName = stripHighlightTags(
            obj.optCleanString("filename").ifBlank { obj.optCleanString("FileName") }
        )
        val (title, artist) = resolveTitleAndArtist(rawSongName, rawSingerName, fileName)
        if (title.isBlank()) return null

        val albumName = stripHighlightTags(
            obj.optCleanString("album_name").ifBlank { obj.optCleanString("remark") }
        )
        val durationSec = obj.optLong("duration", obj.optLong("timelen", 0L))
        val durationMs = when {
            durationSec > 10_000L -> durationSec
            durationSec > 0L -> durationSec * 1000L
            else -> 240_000L
        }

        val rawCover = obj.optJSONObject("trans_param")?.optCleanString("union_cover").orEmpty()
            .ifBlank { obj.optCleanString("imgurl") }
            .ifBlank { obj.optCleanString("album_img") }
        val coverUrl = normalizeCoverUrl(rawCover, 400) ?: normalizeCoverUrl(fallbackCoverUrl, 400)

        val audioId = obj.optLong("album_audio_id", 0L).takeIf { it > 0L }
            ?: obj.optLong("audio_id", 0L).takeIf { it > 0L }
            ?: 0L
        val albumId = obj.optCleanString("album_id")
            .ifBlank { obj.optLong("album_id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
            .takeIf { it.isNotBlank() && it != "0" }

        return buildKuGouTrackItem(
            baseHash = baseHash,
            hqHash = hqHash,
            sqHash = sqHash,
            title = title,
            artist = artist,
            album = albumName,
            durationMs = durationMs,
            coverUrl = coverUrl,
            audioId = audioId,
            albumId = albumId,
        )
    }

    private fun buildKuGouTrackItem(
        baseHash: String,
        hqHash: String,
        sqHash: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        coverUrl: String?,
        audioId: Long,
        albumId: String?,
    ): TrackItem {
        val headers = LinkedHashMap<String, String>()
        headers["User-Agent"] = MOBILE_UA
        headers["Referer"] = "https://m.kugou.com/"
        if (hqHash.isNotBlank()) {
            headers[HEADER_HQ_HASH] = hqHash
        }
        if (sqHash.isNotBlank()) {
            headers[HEADER_SQ_HASH] = sqHash
        }
        return TrackItem(
            id = "kugou_$baseHash",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sourceType = MusicSourceType.KUGOU_MUSIC,
            sourceRef = baseHash,
            providerLabel = MusicSourceType.KUGOU_MUSIC.shortLabel,
            coverUrl = coverUrl,
            paletteHint = ThemePaletteId.TWILIGHT,
            httpHeaders = headers,
            numericSongId = audioId,
            mediaMid = albumId,
        )
    }

    private fun queryMobilePlayInfo(
        hash: String,
        trackDurationMs: Long,
        savedCookie: String,
    ): KuGouResolvedAudio? {
        val encodedHash = URLEncoder.encode(hash, "UTF-8")
        val url = "https://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=$encodedHash"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Referer", "https://m.kugou.com/")
            .apply {
                if (savedCookie.isNotBlank()) header("Cookie", savedCookie)
            }
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
            val directUrl = json.optCleanString("url")
            val backupUrl = firstNonBlankString(json.optJSONArray("backup_url"))
                .ifBlank { firstNonBlankString(json.optJSONArray("backupUrl")) }
            val resolvedUrl = sanitizeStreamUrl(directUrl.ifBlank { backupUrl })
            if (resolvedUrl.isBlank()) return null

            val timeLengthSec = json.optLong("timeLength", 0L)
            val hasHashOffset = json.optJSONObject("trans_param")?.optJSONObject("hash_offset") != null
            val isTrial = hasHashOffset ||
                (timeLengthSec > 0L && trackDurationMs > 0L && timeLengthSec < (trackDurationMs / 1000L) / 2L)
            return KuGouResolvedAudio(url = resolvedUrl, isFreeTrial = isTrial)
        }
    }

    private fun queryWwwPlayGetData(
        hash: String,
        albumId: String,
        albumAudioId: Long,
        trackDurationMs: Long,
        savedCookie: String,
    ): KuGouResolvedAudio? {
        val mid = md5Hex(hash)
        val encodedHash = URLEncoder.encode(hash, "UTF-8")
        val encodedAlbumId = URLEncoder.encode(albumId, "UTF-8")
        val audioIdParam = if (albumAudioId > 0L) "&album_audio_id=$albumAudioId" else ""
        val url = "https://wwwapi.kugou.com/yy/index.php" +
            "?r=play/getdata&hash=$encodedHash&album_id=$encodedAlbumId&mid=$mid&platid=4$audioIdParam"

        val cookieHeader = when {
            savedCookie.isBlank() -> "kg_mid=$mid"
            savedCookie.contains("kg_mid=") -> savedCookie
            else -> "$savedCookie; kg_mid=$mid"
        }

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Referer", "https://www.kugou.com/")
            .header("Cookie", cookieHeader)
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
            val data = root.optJSONObject("data") ?: return null
            val playUrl = sanitizeStreamUrl(
                data.optCleanString("play_url")
                    .ifBlank { data.optCleanString("play_backup_url") }
            )
            if (playUrl.isBlank()) return null

            val timeLengthMs = data.optLong("timelength", 0L)
            val isFreePart = data.optInt("is_free_part", 0) == 1
            val isTrial = isFreePart ||
                (timeLengthMs > 0L && trackDurationMs > 0L && timeLengthMs < trackDurationMs / 2L)
            return KuGouResolvedAudio(url = playUrl, isFreeTrial = isTrial)
        }
    }

    private fun queryLyricCandidates(
        hash: String,
        durationMs: Long,
        albumAudioId: String,
        keyword: String?,
    ): JSONArray {
        val encodedHash = URLEncoder.encode(hash, "UTF-8")
        val encodedAudioId = URLEncoder.encode(albumAudioId, "UTF-8")
        val kwPart = if (!keyword.isNullOrBlank()) {
            "&keyword=${URLEncoder.encode(keyword, "UTF-8")}"
        } else {
            ""
        }
        val url = "https://krcs.kugou.com/search" +
            "?ver=1&man=no&client=mobi&hash=$encodedHash&duration=$durationMs&album_audio_id=$encodedAudioId$kwPart"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return JSONArray()
            val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
            return root.optJSONArray("candidates") ?: JSONArray()
        }
    }

    private fun downloadAndParseKrc(
        id: String,
        accessKey: String,
        durationMs: Long,
    ): List<LyricLine> {
        val content = downloadLyricBase64(id, accessKey, fmt = "krc")
        if (content.isBlank()) return emptyList()
        val decoded = KrcDecryptor.decodeBase64Krc(content) ?: return emptyList()
        return KrcDecryptor.parseKrcText(decoded, durationMs = durationMs)
    }

    private fun downloadAndParseLrc(
        id: String,
        accessKey: String,
        durationMs: Long,
    ): List<LyricLine> {
        val content = downloadLyricBase64(id, accessKey, fmt = "lrc")
        if (content.isBlank()) return emptyList()
        val plain = runCatching {
            String(Base64.getMimeDecoder().decode(content.trim()), Charsets.UTF_8).removePrefix("\uFEFF")
        }.getOrNull().orEmpty()
        if (plain.isBlank()) return emptyList()
        return LyricParser.parse(plain, durationMs = durationMs)
    }

    private fun downloadLyricBase64(
        id: String,
        accessKey: String,
        fmt: String,
    ): String {
        val encodedId = URLEncoder.encode(id, "UTF-8")
        val encodedKey = URLEncoder.encode(accessKey, "UTF-8")
        val url = "https://lyrics.kugou.com/download" +
            "?ver=1&client=pc&id=$encodedId&accesskey=$encodedKey&fmt=$fmt&charset=utf8"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return ""
            val root = JSONObject(unwrapJsonBody(resp.body?.string().orEmpty()))
            return root.optCleanString("content")
        }
    }

    private fun resolveTitleAndArtist(
        rawSongName: String,
        rawSingerName: String,
        rawFileName: String,
    ): Pair<String, String> {
        if (rawSongName.isNotBlank() && rawSingerName.isNotBlank()) {
            return rawSongName.trim() to rawSingerName.trim()
        }
        if (rawFileName.isNotBlank()) {
            val sepIdx = rawFileName.indexOf(" - ")
            if (sepIdx > 0) {
                val leftArtist = rawFileName.substring(0, sepIdx).trim()
                val rightTitle = rawFileName.substring(sepIdx + 3).trim()
                val title = rawSongName.ifBlank { rightTitle }.trim()
                val artist = rawSingerName.ifBlank { leftArtist }.ifBlank { "未知艺人" }.trim()
                return title to artist
            }
            val dashParts = rawFileName.split('-', limit = 2)
            if (dashParts.size == 2 && dashParts[0].isNotBlank() && dashParts[1].isNotBlank()) {
                val title = rawSongName.ifBlank { dashParts[1].trim() }.trim()
                val artist = rawSingerName.ifBlank { dashParts[0].trim() }.ifBlank { "未知艺人" }.trim()
                return title to artist
            }
        }
        val finalTitle = rawSongName.ifBlank { rawFileName }.trim()
        val finalArtist = rawSingerName.ifBlank { "未知艺人" }.trim()
        return finalTitle to finalArtist
    }

    private fun joinSingersArray(arr: JSONArray?): String {
        if (arr == null || arr.length() == 0) return ""
        val names = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val name = stripHighlightTags(arr.optJSONObject(i)?.optCleanString("name").orEmpty()).trim()
            if (name.isNotEmpty()) names.add(name)
        }
        return names.joinToString(" / ")
    }

    private fun joinAuthorsArray(arr: JSONArray?): String {
        if (arr == null || arr.length() == 0) return ""
        val names = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val name = stripHighlightTags(arr.optJSONObject(i)?.optCleanString("author_name").orEmpty()).trim()
            if (name.isNotEmpty()) names.add(name)
        }
        return names.joinToString(" / ")
    }

    private fun firstNonBlankString(arr: JSONArray?): String {
        if (arr == null) return ""
        for (i in 0 until arr.length()) {
            val candidate = arr.optCleanString(i)
            if (candidate.isNotBlank()) return candidate
        }
        return ""
    }

    private fun sanitizeStreamUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return ""
        return if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
    }

    private fun stripHighlightTags(input: String): String =
        input.replace(HTML_EM_TAG_REGEX, "").trim()

    private fun unwrapJsonBody(rawBody: String): String {
        var text = rawBody.trim().removePrefix("\uFEFF")
        if (text.contains("<!--KG_TAG_RES_START-->")) {
            text = text.substringAfter("<!--KG_TAG_RES_START-->")
                .substringBefore("<!--KG_TAG_RES_END-->")
                .trim()
        }
        return text
    }

    private fun parseCookiePairs(rawCookie: String): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        for (segment in rawCookie.split(';')) {
            val trimmed = segment.trim()
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) continue
            val key = trimmed.substring(0, eqIdx).trim()
            val value = trimmed.substring(eqIdx + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                map[key] = value
            }
        }
        return map
    }

    private fun parseNestedAmpersandPairs(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (segment in raw.split('&')) {
            val trimmed = segment.trim()
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) continue
            val key = trimmed.substring(0, eqIdx).trim()
            val value = trimmed.substring(eqIdx + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                map[key] = value
            }
        }
        return map
    }

    private fun findCaseInsensitive(map: Map<String, String>, targetKey: String): String? =
        map.entries.firstOrNull { it.key.equals(targetKey, ignoreCase = true) }?.value

    private fun formatCookiePairs(map: Map<String, String>): String =
        map.entries.joinToString("; ") { "${it.key}=${it.value}" }

    private fun normalizeMatchToken(text: String): String =
        text.lowercase()
            .replace(Regex("""[\(（][^\)）]*[\)）]"""), "")
            .replace(Regex("""[\s\-_/·,.!?;:'"《》【】]+"""), "")
}
