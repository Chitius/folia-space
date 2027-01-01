package com.example.foliaspatial.p7f3a9c12.sources.lxmusic

import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

data class ParsedLxTileRef(
    val platform: String,
    val kind: String, // "chart" | "playlist" | "album"
    val nativeId: String,
)

/**
 * Unauthenticated public catalog client for LX Music custom source scripts across
 * Kuwo (`kw`), KuGou (`kg`), QQ Music (`tx`), and NetEase Cloud (`wy`).
 *
 * 1:1 Kotlin port of upstream `sources/lxmusic/main/catalog.ts` and `musicInfo.ts`.
 */
class LxMusicCatalogClient {

    private val http: OkHttpClient by lazy {
        FoliaHttpClients.newClient(
            connectTimeoutSec = 8L,
            readTimeoutSec = 12L,
        )
    }

    suspend fun fetchCharts(platform: String): Result<List<PlaylistTile>> = withContext(Dispatchers.IO) {
        runCatching {
            val p = platform.lowercase(Locale.US)
            require(LxMusicScriptStore.isLxPlatform(p)) { "不支持的 LX 平台: $platform" }
            when (p) {
                "kg" -> {
                    val root = fetchJson("$KUGOU_WEB/rank/list&json=true")
                    val list = root.optJSONObject("rank")?.optJSONArray("list") ?: JSONArray()
                    mapChartsArray(p, list) { raw ->
                        val nativeId = pickText(raw, "rankid", "rank_id", "id")
                        val name = stripTags(pickText(raw, "rankname", "rank_name", "name"))
                        val cover = normalizeCover(pickText(raw, "imgurl", "img_9", "album_img_9", "banner_9"))
                        val desc = stripTags(raw.optClean("intro"))
                        ChartRow(nativeId, name, cover, desc)
                    }
                }
                "tx" -> {
                    val req1 = qqMusicu("musicToplist.ToplistInfoServer", "GetAll", JSONObject())
                    val groups = req1?.optJSONObject("data")?.optJSONArray("group") ?: JSONArray()
                    val rows = mutableListOf<ChartRow>()
                    for (g in 0 until groups.length()) {
                        val group = groups.optJSONObject(g) ?: continue
                        val toplists = group.optJSONArray("toplist") ?: continue
                        for (t in 0 until toplists.length()) {
                            val raw = toplists.optJSONObject(t) ?: continue
                            rows.add(
                                ChartRow(
                                    nativeId = pickText(raw, "topId", "topid", "id"),
                                    name = stripTags(pickText(raw, "title", "name")),
                                    coverUrl = normalizeCover(pickText(raw, "frontPicUrl", "headPicUrl")),
                                    description = stripTags(raw.optClean("intro")),
                                ),
                            )
                        }
                    }
                    rows.mapNotNullIndexed { idx, row -> buildChartTile(p, row, idx) }
                }
                "wy" -> {
                    val live = runCatching {
                        val root = fetchNeteaseJson("/api/toplist")
                        val list = root.optJSONArray("list") ?: JSONArray()
                        mapChartsArray(p, list) { raw ->
                            ChartRow(
                                nativeId = raw.optClean("id"),
                                name = raw.optClean("name"),
                                coverUrl = normalizeCover(raw.optClean("coverImgUrl")),
                                description = raw.optClean("description"),
                                trackCount = raw.optInt("trackCount", 0),
                                playCount = raw.optLong("playCount", 0L),
                            )
                        }
                    }.getOrDefault(emptyList())
                    if (live.isNotEmpty()) {
                        live
                    } else {
                        NETEASE_CHARTS.mapNotNullIndexed { idx, (id, name) ->
                            buildChartTile(p, ChartRow(id, name, null, ""), idx)
                        }
                    }
                }
                else -> { // "kw"
                    KUWO_CHARTS.mapNotNullIndexed { idx, (id, name) ->
                        buildChartTile(p, ChartRow(id, name, null, ""), idx)
                    }
                }
            }
        }
    }

    suspend fun fetchTileTracks(tile: PlaylistTile, limit: Int = 50): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeLimit = limit.coerceIn(1, MAX_PAGE)
                if (tile.preloadedTracks.isNotEmpty()) {
                    return@runCatching tile.preloadedTracks.take(safeLimit)
                }
                val parsed = parseTileId(tile.id)
                    ?: throw IllegalArgumentException("无法识别的 LX 歌单/榜单 ID: ${tile.id}")
                when (parsed.kind) {
                    "chart" -> fetchChartTracks(parsed.platform, parsed.nativeId, safeLimit)
                    "album" -> fetchAlbumTracks(parsed.platform, parsed.nativeId, safeLimit)
                    else -> fetchPlaylistTracks(parsed.platform, parsed.nativeId, safeLimit)
                }
            }
        }

    suspend fun searchSongs(platform: String, query: String, limit: Int = 30): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val p = platform.lowercase(Locale.US)
                require(LxMusicScriptStore.isLxPlatform(p)) { "不支持的 LX 平台: $platform" }
                val trimmed = query.trim().take(200)
                if (trimmed.isEmpty()) return@runCatching emptyList()
                val safeLimit = limit.coerceIn(1, MAX_PAGE)
                val keyword = urlEncode(trimmed)
                when (p) {
                    "wy" -> {
                        val root = fetchNeteaseJson("/api/cloudsearch/pc?s=$keyword&type=1&limit=$safeLimit&offset=0")
                        val songs = root.optJSONObject("result")?.optJSONArray("songs") ?: JSONArray()
                        mapSongs(songs, safeLimit, ::neteaseSong)
                    }
                    "kg" -> {
                        val root = fetchJson(
                            "$KUGOU_API/api/v3/search/song?format=json&keyword=$keyword&page=1&pagesize=$safeLimit&showtype=1",
                        )
                        val info = root.optJSONObject("data")?.optJSONArray("info") ?: JSONArray()
                        mapSongs(info, safeLimit, ::kugouSong)
                    }
                    "tx" -> {
                        val root = fetchJson(
                            "$QQ_CGI/soso/fcgi-bin/client_search_cp?format=json&p=1&n=$safeLimit&w=$keyword",
                            referer = QQ_REFERER,
                        )
                        val list = root.optJSONObject("data")?.optJSONObject("song")?.optJSONArray("list") ?: JSONArray()
                        mapSongs(list, safeLimit, ::qqSong)
                    }
                    else -> { // "kw"
                        val root = fetchJson(
                            "https://search.kuwo.cn/r.s?all=$keyword&ft=music&itemset=web_2013&client=kt&pn=0&rn=$safeLimit&rformat=json&encoding=utf8",
                        )
                        val list = root.optJSONArray("abslist") ?: JSONArray()
                        mapSongs(list, safeLimit, ::kuwoSong)
                    }
                }
            }
        }

    suspend fun searchPlaylists(platform: String, query: String, limit: Int = 20): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val p = platform.lowercase(Locale.US)
                require(LxMusicScriptStore.isLxPlatform(p)) { "不支持的 LX 平台: $platform" }
                val trimmed = query.trim().take(200)
                if (trimmed.isEmpty() || p == "kw") return@runCatching emptyList()
                val safeLimit = limit.coerceIn(1, MAX_PAGE)
                val keyword = urlEncode(trimmed)
                when (p) {
                    "wy" -> {
                        val root = fetchNeteaseJson("/api/search/get/web?s=$keyword&type=1000&limit=$safeLimit&offset=0")
                        val arr = root.optJSONObject("result")?.optJSONArray("playlists") ?: JSONArray()
                        buildList {
                            for (i in 0 until arr.length()) {
                                val raw = arr.optJSONObject(i) ?: continue
                                val id = raw.optClean("id")
                                val name = raw.optClean("name")
                                if (id.isEmpty() || name.isEmpty()) continue
                                val creator = raw.optJSONObject("creator")?.optClean("nickname").orEmpty()
                                add(
                                    PlaylistTile(
                                        id = "lx_pl_${p}_$id",
                                        sourceType = MusicSourceType.LX_MUSIC,
                                        title = name,
                                        subtitle = creator.ifBlank { "网易云歌单" },
                                        coverUrl = normalizeCover(pickText(raw, "coverImgUrl", "picUrl")),
                                        trackCount = raw.optInt("trackCount", 0),
                                        playCount = raw.optLong("playCount", 0L),
                                        accentColorHex = accentForPlatform(p, size),
                                    ),
                                )
                                if (size >= safeLimit) break
                            }
                        }
                    }
                    "kg" -> {
                        val root = fetchJson(
                            "$KUGOU_API/api/v3/search/special?format=json&keyword=$keyword&page=1&pagesize=$safeLimit",
                        )
                        val arr = root.optJSONObject("data")?.optJSONArray("info") ?: JSONArray()
                        buildList {
                            for (i in 0 until arr.length()) {
                                val raw = arr.optJSONObject(i) ?: continue
                                val id = pickText(raw, "specialid", "specialId", "id")
                                val name = stripTags(pickText(raw, "specialname", "special_name", "name"))
                                if (id.isEmpty() || name.isEmpty()) continue
                                val creator = stripTags(pickText(raw, "nickname", "username", "create_user_name"))
                                add(
                                    PlaylistTile(
                                        id = "lx_pl_${p}_$id",
                                        sourceType = MusicSourceType.LX_MUSIC,
                                        title = name,
                                        subtitle = creator.ifBlank { "酷狗歌单" },
                                        coverUrl = normalizeCover(pickText(raw, "imgurl", "img_9", "album_img_9", "cover", "img")),
                                        trackCount = pickInt(raw, "songcount", "song_count"),
                                        playCount = pickLong(raw, "playcount", "play_count"),
                                        accentColorHex = accentForPlatform(p, size),
                                    ),
                                )
                                if (size >= safeLimit) break
                            }
                        }
                    }
                    "tx" -> {
                        val root = fetchJson(
                            "$QQ_CGI/soso/fcgi-bin/client_search_cp?format=json&p=1&n=$safeLimit&t=8&w=$keyword",
                            referer = QQ_REFERER,
                        )
                        val arr = root.optJSONObject("data")?.optJSONObject("special")?.optJSONArray("list") ?: JSONArray()
                        buildList {
                            for (i in 0 until arr.length()) {
                                val raw = arr.optJSONObject(i) ?: continue
                                val id = pickText(raw, "dissid", "disstid", "id")
                                val name = stripTags(pickText(raw, "dissname", "title"))
                                if (id.isEmpty() || name.isEmpty()) continue
                                val creator = stripTags(raw.optJSONObject("creator")?.optClean("name").orEmpty())
                                add(
                                    PlaylistTile(
                                        id = "lx_pl_${p}_$id",
                                        sourceType = MusicSourceType.LX_MUSIC,
                                        title = name,
                                        subtitle = creator.ifBlank { "QQ 音乐歌单" },
                                        coverUrl = normalizeCover(pickText(raw, "imgurl", "logo")),
                                        trackCount = pickInt(raw, "song_count", "cur_song_num"),
                                        playCount = pickLong(raw, "listennum", "visitnum"),
                                        accentColorHex = accentForPlatform(p, size),
                                    ),
                                )
                                if (size >= safeLimit) break
                            }
                        }
                    }
                    else -> emptyList()
                }
            }
        }

    /**
     * Fetches unauthenticated public lyrics for `wy` (NetEase) and `kw` (Kuwo).
     * Returns `null` for `kg` and `tx` (handled by script `lyric` action or fallback providers).
     */
    suspend fun fetchPublicLyrics(sourceRef: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val (platform, nativeId) = parseSourceRef(sourceRef) ?: return@runCatching null
            val enc = urlEncode(nativeId)
            when (platform) {
                "wy" -> {
                    val root = fetchNeteaseJson("/api/song/lyric?id=$enc&lv=1&kv=1&tv=-1&rv=-1")
                    val lrc = root.optJSONObject("lrc")?.optClean("lyric").orEmpty()
                    if (lrc.isBlank()) return@runCatching null
                    val tlyric = root.optJSONObject("tlyric")?.optClean("lyric").orEmpty()
                    val romalrc = root.optJSONObject("romalrc")?.optClean("lyric").orEmpty()
                    mergeLrcLayers(primary = lrc, translation = tlyric, romanization = romalrc)
                }
                "kw" -> {
                    val root = fetchJson("https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=$enc")
                    val list = root.optJSONObject("data")?.optJSONArray("lrclist") ?: return@runCatching null
                    if (list.length() == 0) return@runCatching null
                    buildString {
                        for (i in 0 until list.length()) {
                            val line = list.optJSONObject(i) ?: continue
                            val timeSec = line.optDouble("time", 0.0).takeIf { it.isFinite() } ?: 0.0
                            val text = line.optClean("lineLyric")
                            if (i > 0) append('\n')
                            append(formatLrcTime(timeSec))
                            append(text)
                        }
                    }.takeIf { it.isNotBlank() }
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun fetchPlaylistTracks(platform: String, nativeId: String, limit: Int): List<TrackItem> {
        val enc = urlEncode(nativeId)
        return when (platform) {
            "wy" -> {
                val root = fetchNeteaseJson("/api/playlist/detail?id=$enc")
                val tracks = root.optJSONObject("result")?.optJSONArray("tracks") ?: JSONArray()
                mapSongs(tracks, limit, ::neteaseSong)
            }
            "kg" -> {
                val root = fetchJson(
                    "$KUGOU_API/api/v3/special/song?specialid=$enc&page=1&pagesize=$limit&plat=0&version=8000",
                )
                val info = root.optJSONObject("data")?.optJSONArray("info") ?: JSONArray()
                mapSongs(info, limit, ::kugouSong)
            }
            "kw" -> {
                val root = fetchJson(
                    "https://nplserver.kuwo.cn/pl.svc?op=getlistinfo&pid=$enc&pn=0&rn=$limit&encode=utf8&keyset=pl2012&identity=kuwo&pcmp4=1&vipver=1&mobi=1",
                    referer = "https://www.kuwo.cn/",
                )
                val list = root.optJSONArray("musiclist") ?: JSONArray()
                mapSongs(list, limit, ::kuwoSong)
            }
            else -> { // "tx"
                val root = fetchJson(
                    "$QQ_CGI/v8/fcg-bin/fcg_v8_playlist_cp.fcg?id=$enc&format=json&newsong=1&skin=1",
                    referer = QQ_REFERER,
                )
                val cd = root.optJSONObject("data")?.optJSONArray("cdlist")?.optJSONObject(0)
                val list = cd?.optJSONArray("songlist") ?: JSONArray()
                mapSongs(list, limit, ::qqSong)
            }
        }
    }

    private fun fetchChartTracks(platform: String, nativeId: String, limit: Int): List<TrackItem> {
        val enc = urlEncode(nativeId)
        return when (platform) {
            "wy" -> fetchPlaylistTracks(platform, nativeId, limit)
            "kg" -> {
                val root = fetchJson("$KUGOU_WEB/rank/info/?rankid=$enc&page=1&json=true")
                val list = root.optJSONObject("songs")?.optJSONArray("list") ?: JSONArray()
                mapSongs(list, limit, ::kugouSong)
            }
            "tx" -> {
                val root = fetchJson(
                    "$QQ_CGI/v8/fcg-bin/fcg_v8_toplist_cp.fcg?topid=$enc&format=json&page=detail&type=top&song_begin=0&song_num=$limit",
                    referer = QQ_REFERER,
                )
                val rawSongList = root.optJSONArray("songlist") ?: JSONArray()
                val unwrapped = JSONArray()
                for (i in 0 until rawSongList.length()) {
                    val data = rawSongList.optJSONObject(i)?.optJSONObject("data") ?: continue
                    unwrapped.put(data)
                }
                mapSongs(unwrapped, limit, ::qqSong)
            }
            else -> { // "kw"
                val root = fetchJson(
                    "https://kbangserver.kuwo.cn/ksong.s?from=pc&fmt=json&pn=0&rn=$limit&type=bang&data=content&id=$enc&show_copyright_off=1",
                )
                val list = root.optJSONArray("musiclist") ?: JSONArray()
                mapSongs(list, limit, ::kuwoSong)
            }
        }
    }

    private fun fetchAlbumTracks(platform: String, nativeId: String, limit: Int): List<TrackItem> {
        val enc = urlEncode(nativeId)
        return when (platform) {
            "wy" -> {
                val root = fetchNeteaseJson("/api/album/$enc")
                val songs = root.optJSONObject("album")?.optJSONArray("songs") ?: JSONArray()
                mapSongs(songs, limit, ::neteaseSong)
            }
            "kg" -> {
                val root = fetchJson(
                    "$KUGOU_API/api/v3/album/song?albumid=$enc&page=1&pagesize=$limit&plat=0&version=8000",
                )
                val info = root.optJSONObject("data")?.optJSONArray("info") ?: JSONArray()
                mapSongs(info, limit, ::kugouSong)
            }
            "tx" -> {
                val param = if (nativeId.all { it.isDigit() }) "albumid" else "albummid"
                val root = fetchJson(
                    "$QQ_CGI/v8/fcg-bin/fcg_v8_album_info_cp.fcg?$param=$enc&format=json&song_begin=0&song_num=$limit",
                    referer = QQ_REFERER,
                )
                val list = root.optJSONObject("data")?.optJSONArray("list") ?: JSONArray()
                mapSongs(list, limit, ::qqSong)
            }
            else -> throw UnsupportedOperationException("酷我无公开专辑曲目接口")
        }
    }

    private fun fetchJson(url: String, referer: String? = null): JSONObject {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", CATALOG_USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
            .get()
        if (!referer.isNullOrBlank()) {
            builder.header("Referer", referer)
        }
        http.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("平台曲库请求失败: HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IOException("平台曲库返回空响应")
            val declaredLen = body.contentLength()
            if (declaredLen > MAX_CATALOG_BYTES.toLong()) {
                throw IOException("曲库响应体积超限")
            }
            val text = readBoundedUtf8(body.byteStream(), MAX_CATALOG_BYTES)
            return parseLooseJson(text) ?: throw IOException("平台曲库返回非 JSON 内容")
        }
    }

    private fun fetchNeteaseJson(path: String): JSONObject {
        val payload = fetchJson("$NETEASE_BASE$path", referer = "$NETEASE_BASE/")
        if (payload.has("code") && !payload.isNull("code")) {
            val code = payload.optInt("code", 200)
            if (code != 200 && code != 0) {
                throw IOException("网易云公开曲库返回异常状态码: $code")
            }
        }
        return payload
    }

    private fun qqMusicu(module: String, method: String, param: JSONObject): JSONObject? {
        val envelope = JSONObject()
            .put("comm", buildQqComm())
            .put(
                "req_1",
                JSONObject()
                    .put("module", module)
                    .put("method", method)
                    .put("param", param),
            )
        val encoded = urlEncode(envelope.toString())
        val root = fetchJson("$QQ_MUSICU?format=json&data=$encoded", referer = QQ_REFERER)
        return root.optJSONObject("req_1")
    }

    private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        input.use { stream ->
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                total += n
                if (total > maxBytes) throw IOException("曲库响应体积超限")
                out.write(buf, 0, n)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private data class ChartRow(
        val nativeId: String,
        val name: String,
        val coverUrl: String?,
        val description: String,
        val trackCount: Int = 0,
        val playCount: Long = 0L,
    )

    private inline fun mapChartsArray(
        platform: String,
        arr: JSONArray,
        extract: (JSONObject) -> ChartRow,
    ): List<PlaylistTile> = buildList {
        for (i in 0 until arr.length()) {
            val raw = arr.optJSONObject(i) ?: continue
            val tile = buildChartTile(platform, extract(raw), size) ?: continue
            add(tile)
        }
    }

    private inline fun <T, R> List<T>.mapNotNullIndexed(transform: (Int, T) -> R?): List<R> = buildList {
        for ((index, item) in this@mapNotNullIndexed.withIndex()) {
            val mapped = transform(index, item)
            if (mapped != null) add(mapped)
        }
    }

    private fun buildChartTile(platform: String, row: ChartRow, idx: Int): PlaylistTile? {
        if (row.nativeId.isBlank() || row.name.isBlank()) return null
        val sub = row.description.take(80).ifBlank {
            "${LxMusicScriptStore.platformDisplayName(platform)} · 榜单"
        }
        return PlaylistTile(
            id = "lx_chart_${platform}_${row.nativeId}",
            sourceType = MusicSourceType.LX_MUSIC,
            title = row.name,
            subtitle = sub,
            coverUrl = row.coverUrl,
            trackCount = row.trackCount,
            playCount = row.playCount,
            accentColorHex = accentForPlatform(platform, idx),
            isFeaturedFrontLayer = idx < 4,
            isToplist = true,
        )
    }

    private inline fun mapSongs(
        arr: JSONArray,
        limit: Int,
        normalize: (JSONObject) -> TrackItem?,
    ): List<TrackItem> = buildList {
        for (i in 0 until arr.length()) {
            val raw = arr.optJSONObject(i) ?: continue
            val item = normalize(raw) ?: continue
            add(item)
            if (size >= limit) break
        }
    }

    private fun neteaseSong(raw: JSONObject): TrackItem? {
        val nativeId = raw.optClean("id")
        val title = raw.optClean("name")
        if (nativeId.isEmpty() || title.isEmpty()) return null
        val album = raw.optJSONObject("album") ?: raw.optJSONObject("al")
        val artistsArr = raw.optJSONArray("artists") ?: raw.optJSONArray("ar")
        val artists = extractNames(artistsArr).joinToString("、").ifBlank { "未知歌手" }
        val albumId = album?.optClean("id").orEmpty()
        val albumName = album?.optClean("name").orEmpty()
        val cover = album?.let { normalizeCover(pickText(it, "picUrl", "coverUrl")) }
        val durationMs = pickLong(raw, "duration", "dt", "durationMs").coerceAtLeast(0L)
        return buildTrack(
            platform = "wy",
            nativeId = nativeId,
            title = title,
            artist = artists,
            album = albumName,
            durationMs = durationMs,
            coverUrl = cover,
            albumId = albumId,
            numericSongId = nativeId.toLongOrNull() ?: 0L,
        )
    }

    private fun kugouSong(raw: JSONObject): TrackItem? {
        val nativeId = pickText(raw, "hash", "hash_128", "FileHash").lowercase(Locale.US)
        if (nativeId.isEmpty()) return null
        val (title, rawArtist) = kugouNames(raw)
        if (title.isEmpty()) return null
        val artist = splitArtists(rawArtist).joinToString("、").ifBlank { rawArtist.ifBlank { "未知歌手" } }
        val trans = raw.optJSONObject("trans_param")
        val audioId = pickText(raw, "audio_id", "album_audio_id")
        val albumId = pickText(raw, "album_id", "albumid")
        val albumName = stripTags(pickText(raw, "album_name", "albumname"))
        val coverRaw = trans?.let { pickText(it, "union_cover", "album_sizable_cover") }
            ?.takeIf { it.isNotEmpty() }
            ?: pickText(raw, "imgurl", "album_sizable_cover")
        val cover = normalizeCover(coverRaw)
        val durationSec = pickLong(raw, "duration", "timelength", "timeLength").coerceAtLeast(0L)
        val durationMs = if (durationSec > 10_000L) durationSec else durationSec * 1000L
        return buildTrack(
            platform = "kg",
            nativeId = nativeId,
            title = title,
            artist = artist,
            album = albumName,
            durationMs = durationMs,
            coverUrl = cover,
            albumId = albumId,
            audioId = audioId,
        )
    }

    private fun kuwoSong(raw: JSONObject): TrackItem? {
        val nativeId = pickText(raw, "MUSICRID", "musicrid", "rid", "id")
            .replace(Regex("^MUSIC_", RegexOption.IGNORE_CASE), "")
        val title = stripTags(pickText(raw, "SONGNAME", "name", "songname"))
        if (nativeId.isEmpty() || title.isEmpty()) return null
        val artist = splitArtists(stripTags(pickText(raw, "ARTIST", "artist", "aartist")))
            .joinToString("、")
            .ifBlank { "未知歌手" }
        val albumId = pickText(raw, "ALBUMID", "albumid")
            .replace(Regex("^MUSIC_", RegexOption.IGNORE_CASE), "")
        val albumName = stripTags(pickText(raw, "ALBUM", "album"))
        val cover = normalizeKuwoCover(pickText(raw, "web_albumpic_short", "web_album_short", "albumpic", "pic"))
        val seconds = max(
            pickLong(raw, "DURATION", "duration"),
            raw.optLong("song_duration", 0L),
        ).coerceAtLeast(0L)
        return buildTrack(
            platform = "kw",
            nativeId = nativeId,
            title = title,
            artist = artist,
            album = albumName,
            durationMs = seconds * 1000L,
            coverUrl = cover,
            albumId = albumId,
            numericSongId = nativeId.toLongOrNull() ?: 0L,
        )
    }

    private fun qqSong(raw: JSONObject): TrackItem? {
        val nativeId = pickText(raw, "mid", "songmid")
        val title = stripTags(pickText(raw, "name", "title", "songname"))
        if (nativeId.isEmpty() || title.isEmpty()) return null
        val albumObj = raw.optJSONObject("album")
        val albumMid = pickText(raw, "albummid").ifEmpty { albumObj?.optClean("mid").orEmpty() }
        val fileObj = raw.optJSONObject("file")
        val mediaMid = pickText(raw, "strMediaMid", "media_mid").ifEmpty { fileObj?.optClean("media_mid").orEmpty() }
        val numericIdStr = pickText(raw, "songid", "id")
        val numericId = numericIdStr.takeIf { it.all(Char::isDigit) }?.toLongOrNull() ?: 0L
        val albumId = pickText(raw, "albumid").ifEmpty { albumObj?.optClean("id").orEmpty() }
        val albumName = stripTags(pickText(raw, "albumname").ifEmpty { albumObj?.optClean("name").orEmpty() })
        val singers = extractNames(raw.optJSONArray("singer")) { stripTags(it) }
            .joinToString("、")
            .ifBlank { "未知歌手" }
        val cover = qqCover(albumMid) ?: normalizeCover(raw.optClean("albumcover"))
        val durationMs = raw.optLong("interval", 0L).coerceAtLeast(0L) * 1000L
        return buildTrack(
            platform = "tx",
            nativeId = nativeId,
            title = title,
            artist = singers,
            album = albumName,
            durationMs = durationMs,
            coverUrl = cover,
            albumId = albumId,
            albumMid = albumMid,
            mediaMid = mediaMid,
            songIdStr = if (numericId > 0L) numericIdStr else "",
            numericSongId = numericId,
        )
    }

    private fun buildTrack(
        platform: String,
        nativeId: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        coverUrl: String?,
        albumId: String = "",
        albumMid: String = "",
        mediaMid: String = "",
        songIdStr: String = "",
        audioId: String = "",
        numericSongId: Long = 0L,
    ): TrackItem {
        val metaHeaders = linkedMapOf<String, String>()
        metaHeaders[HEADER_PLATFORM] = platform
        if (albumId.isNotBlank()) metaHeaders[HEADER_ALBUM_ID] = albumId
        if (albumMid.isNotBlank()) metaHeaders[HEADER_ALBUM_MID] = albumMid
        if (mediaMid.isNotBlank()) metaHeaders[HEADER_MEDIA_MID] = mediaMid
        if (songIdStr.isNotBlank()) metaHeaders[HEADER_SONG_ID] = songIdStr
        if (audioId.isNotBlank()) metaHeaders[HEADER_AUDIO_ID] = audioId

        val palette = when (platform) {
            "wy" -> ThemePaletteId.SAKURA
            "tx" -> ThemePaletteId.EMERALD
            "kg" -> ThemePaletteId.AURORA
            else -> ThemePaletteId.TWILIGHT
        }
        return TrackItem(
            id = "lx:$platform:$nativeId",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sourceType = MusicSourceType.LX_MUSIC,
            sourceRef = "$platform:$nativeId",
            providerLabel = "洛雪·${LxMusicScriptStore.platformShortName(platform)}",
            coverUrl = coverUrl,
            paletteHint = palette,
            httpHeaders = metaHeaders,
            numericSongId = numericSongId,
            mediaMid = mediaMid.takeIf { it.isNotBlank() },
        )
    }

    private fun kugouNames(raw: JSONObject): Pair<String, String> {
        val title = stripTags(pickText(raw, "songname", "song_name", "name"))
        val artist = stripTags(pickText(raw, "singername", "singer_name", "author_name"))
        if (title.isNotEmpty() && artist.isNotEmpty()) return title to artist
        val filename = stripTags(pickText(raw, "filename", "fileName"))
        val parts = filename.split(" - ")
        if (parts.size >= 2) {
            val resolvedTitle = title.ifEmpty { parts.drop(1).joinToString(" - ") }
            val resolvedArtist = artist.ifEmpty { parts[0] }
            return resolvedTitle to resolvedArtist
        }
        return title.ifEmpty { filename } to artist
    }

    private fun extractNames(arr: JSONArray?, transform: (String) -> String = { it }): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val name = transform(arr.optJSONObject(i)?.optClean("name").orEmpty()).trim()
                if (name.isNotEmpty()) add(name)
            }
        }
    }

    private fun buildQqComm(): JSONObject = JSONObject()
        .put("cv", 4747474)
        .put("ct", 24)
        .put("format", "json")
        .put("inCharset", "utf-8")
        .put("outCharset", "utf-8")
        .put("notice", 0)
        .put("platform", "yqq.json")
        .put("needNewCode", 1)
        .put("uin", "0")
        .put("g_tk_new_20200303", 5381)
        .put("g_tk", 5381)

    companion object {
        const val HEADER_PLATFORM = "X-Lx-Platform"
        const val HEADER_ALBUM_ID = "X-Lx-Album-Id"
        const val HEADER_ALBUM_MID = "X-Lx-Album-Mid"
        const val HEADER_MEDIA_MID = "X-Lx-Media-Mid"
        const val HEADER_SONG_ID = "X-Lx-Song-Id"
        const val HEADER_AUDIO_ID = "X-Lx-Audio-Id"

        private const val NETEASE_BASE = "https://music.163.com"
        private const val KUGOU_API = "https://mobiles.kugou.com"
        private const val KUGOU_WEB = "https://m.kugou.com"
        private const val QQ_CGI = "https://c.y.qq.com"
        private const val QQ_MUSICU = "https://u.y.qq.com/cgi-bin/musicu.fcg"
        private const val QQ_REFERER = "https://y.qq.com/"
        private const val MAX_CATALOG_BYTES = 16 * 1024 * 1024
        private const val MAX_PAGE = 100
        private const val CATALOG_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

        private val NETEASE_CHARTS = listOf(
            "19723756" to "飙升榜",
            "3779629" to "新歌榜",
            "2884035" to "原创榜",
            "3778678" to "热歌榜",
        )

        private val KUWO_CHARTS = listOf(
            "93" to "飙升榜",
            "17" to "新歌榜",
            "16" to "热歌榜",
            "265" to "韩国Genie榜",
            "14" to "韩国M-net榜",
            "8" to "香港电台榜",
            "15" to "日本公信榜",
            "151" to "腾讯音乐人原创榜",
        )

        private val KWCDN_HOST_REGEX = Regex("^https?://(img\\d+\\.)?kwcdn\\.kuwo\\.cn", RegexOption.IGNORE_CASE)
        private val KUWO_COVER_SHORT_PATH =
            Regex("^\\d+/[\\w.-]+/[\\w.-]+/[\\w.-]+\\.(?:jpe?g|png|webp)$", RegexOption.IGNORE_CASE)
        private val KUWO_STAR_PREFIX_REGEX = Regex("^star/", RegexOption.IGNORE_CASE)
        private val HTTP_SCHEME_PREFIX_REGEX = Regex("^https?:", RegexOption.IGNORE_CASE)
        private val HTML_TAG_REGEX = Regex("<[^>]*>")
        private val WHITESPACE_RUN_REGEX = Regex("\\s+")
        private val ARTIST_SPLIT_REGEX = Regex("[、,&/]| feat\\.? ", RegexOption.IGNORE_CASE)

        /**
         * Parses JSON tolerantly, handling Kuwo's single-quoted JSON responses.
         */
        fun parseLooseJson(text: String): JSONObject? {
            val trimmed = text.removePrefix("\uFEFF").trim()
            if (trimmed.isEmpty()) return null
            runCatching { return JSONObject(trimmed) }
            runCatching { return JSONObject(trimmed.replace('\'', '"')) }
            return runCatching { JSONObject(convertSingleQuotedJson(trimmed)) }.getOrNull()
        }

        private fun convertSingleQuotedJson(input: String): String {
            val sb = StringBuilder(input.length + 16)
            var inSingle = false
            var inDouble = false
            var i = 0
            while (i < input.length) {
                val ch = input[i]
                when {
                    inSingle -> {
                        if (ch == '\\' && i + 1 < input.length) {
                            val next = input[i + 1]
                            if (next == '\'') {
                                sb.append('\'')
                            } else {
                                sb.append(ch).append(next)
                            }
                            i += 2
                            continue
                        } else if (ch == '"') {
                            sb.append("\\\"")
                        } else if (ch == '\'') {
                            val nextNonWs = nextNonWhitespace(input, i + 1)
                            if (nextNonWs == ':' || nextNonWs == ',' || nextNonWs == '}' || nextNonWs == ']' || nextNonWs == null) {
                                sb.append('"')
                                inSingle = false
                            } else {
                                sb.append('\'')
                            }
                        } else {
                            sb.append(ch)
                        }
                    }
                    inDouble -> {
                        if (ch == '\\' && i + 1 < input.length) {
                            sb.append(ch).append(input[i + 1])
                            i += 2
                            continue
                        }
                        if (ch == '"') inDouble = false
                        sb.append(ch)
                    }
                    else -> {
                        if (ch == '\'') {
                            inSingle = true
                            sb.append('"')
                        } else {
                            if (ch == '"') inDouble = true
                            sb.append(ch)
                        }
                    }
                }
                i += 1
            }
            return sb.toString()
        }

        private fun nextNonWhitespace(text: String, start: Int): Char? {
            var i = start
            while (i < text.length) {
                val c = text[i]
                if (!c.isWhitespace()) return c
                i += 1
            }
            return null
        }

        /**
         * Normalizes cover URLs across KuGou (`{size}`), Kuwo (`kwcdn.kuwo.cn -> img1.kuwo.cn`),
         * protocol-relative (`//`), and HTTP -> HTTPS.
         */
        fun normalizeCover(raw: String?, size: Int = 240): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val sized = trimmed
                .replace("{size}", size.toString())
                .replace(KWCDN_HOST_REGEX, "https://img1.kuwo.cn")
            return when {
                sized.startsWith("//") -> "https:$sized"
                sized.startsWith("http://", ignoreCase = true) -> "https://${sized.substring(7)}"
                sized.startsWith("https://", ignoreCase = true) -> sized
                else -> null
            }
        }

        /**
         * Normalizes Kuwo short cover paths (`120/85/1/4091887608.jpg` and `star/...`)
         * to `https://img1.kuwo.cn/...`.
         */
        fun normalizeKuwoCover(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val path = trimmed.trimStart('/')
            if (KUWO_STAR_PREFIX_REGEX.containsMatchIn(path) && !HTTP_SCHEME_PREFIX_REGEX.containsMatchIn(trimmed)) {
                return "https://img1.kuwo.cn/$path"
            }
            if (KUWO_COVER_SHORT_PATH.matches(path)) {
                return "https://img1.kuwo.cn/star/albumcover/$path"
            }
            return normalizeCover(trimmed)
        }

        fun qualityToLx(q: OnlineAudioQuality): String = when (q) {
            OnlineAudioQuality.STANDARD -> "128k"
            OnlineAudioQuality.EXHIGH -> "320k"
            OnlineAudioQuality.LOSSLESS -> "flac"
        }

        /**
         * Picks the closest supported LX quality: prefers stepping down first, then stepping up.
         */
        fun pickLxQuality(wanted: String, supported: List<String>): String? {
            val qualities = LxMusicScriptStore.LX_QUALITIES
            val at = qualities.indexOf(wanted)
            if (at < 0) return qualities.firstOrNull { it in supported }
            for (index in at downTo 0) {
                val candidate = qualities[index]
                if (candidate in supported) return candidate
            }
            for (index in (at + 1) until qualities.size) {
                val candidate = qualities[index]
                if (candidate in supported) return candidate
            }
            return null
        }

        fun parseSourceRef(sourceRef: String): Pair<String, String>? {
            val normalized = sourceRef.trim().removePrefix("lx:")
            val at = normalized.indexOf(':')
            if (at <= 0) return null
            val platform = normalized.substring(0, at).lowercase(Locale.US)
            val nativeId = normalized.substring(at + 1).trim()
            if (!LxMusicScriptStore.isLxPlatform(platform) || nativeId.isEmpty() || nativeId.length > 128) {
                return null
            }
            return platform to nativeId
        }

        fun parseTileId(tileId: String): ParsedLxTileRef? {
            val trimmed = tileId.trim()
            val prefixes = listOf(
                "lx_chart_" to "chart",
                "lx_pl_" to "playlist",
                "lx_al_" to "album",
            )
            for ((prefix, kind) in prefixes) {
                if (trimmed.startsWith(prefix)) {
                    val rest = trimmed.removePrefix(prefix)
                    val sep = rest.indexOf('_')
                    if (sep <= 0) return null
                    val platform = rest.substring(0, sep).lowercase(Locale.US)
                    val nativeId = rest.substring(sep + 1)
                    if (LxMusicScriptStore.isLxPlatform(platform) && nativeId.isNotEmpty() && nativeId.length <= 128) {
                        return ParsedLxTileRef(platform, kind, nativeId)
                    }
                    return null
                }
            }
            // Also accept upstream `<platform>:<c|p|a>:<nativeId>` collection ID format.
            val parts = trimmed.split(':')
            if (parts.size >= 3) {
                val platform = parts[0].lowercase(Locale.US)
                val kind = when (parts[1]) {
                    "c" -> "chart"
                    "p" -> "playlist"
                    "a" -> "album"
                    else -> null
                }
                val nativeId = parts.drop(2).joinToString(":")
                if (kind != null && LxMusicScriptStore.isLxPlatform(platform) && nativeId.isNotEmpty() && nativeId.length <= 128) {
                    return ParsedLxTileRef(platform, kind, nativeId)
                }
            }
            return null
        }

        /**
         * Builds the upstream-compatible `musicInfo` payload passed into LX custom scripts,
         * including all cross-script field aliases tested in upstream PR #1177.
         */
        fun buildMusicInfoJson(platform: String, nativeId: String, track: TrackItem): JSONObject {
            val p = platform.lowercase(Locale.US)
            val title = track.title.take(512)
            val singer = track.artist.take(512)
            val albumName = track.album.take(512)
            val durationSec = max(0L, (track.durationMs.toDouble() / 1000.0).roundToLong())
            val interval = "%02d:%02d".format(Locale.US, durationSec / 60L, durationSec % 60L)
            val albumId = track.httpHeaders[HEADER_ALBUM_ID].orEmpty().take(512)
            val txSongId = track.httpHeaders[HEADER_SONG_ID]?.takeIf { it.isNotBlank() }
                ?: track.numericSongId.takeIf { it > 0L }?.toString()
            val resolvedSongId = if (p == "tx" && !txSongId.isNullOrBlank()) txSongId.take(512) else nativeId
            val img = track.coverUrl.orEmpty().take(512)

            val json = JSONObject()
                .put("name", title)
                .put("title", title)
                .put("singer", singer)
                .put("artist", singer)
                .put("source", p)
                .put("platform", p)
                .put("songmid", nativeId)
                .put("songId", resolvedSongId)
                .put("songid", nativeId)
                .put("musicId", nativeId)
                .put("musicid", nativeId)
                .put("id", nativeId)
                .put("mid", nativeId)
                .put("rid", nativeId)
                .put("copyrightId", nativeId)
                .put("interval", interval)
                .put("duration", durationSec)
                .put("albumName", albumName)
                .put("album", albumName)
                .put("albumId", albumId)
                .put("img", img)

            if (p == "kg") {
                json.put("hash", nativeId)
                val audioId = track.httpHeaders[HEADER_AUDIO_ID].orEmpty().take(512)
                if (audioId.isNotEmpty()) {
                    json.put("audioId", audioId)
                }
            }
            if (p == "tx") {
                val strMediaMid = (track.mediaMid?.takeIf { it.isNotBlank() }
                    ?: track.httpHeaders[HEADER_MEDIA_MID]).orEmpty().take(512)
                val albumMid = track.httpHeaders[HEADER_ALBUM_MID].orEmpty().take(512)
                json.put("strMediaMid", strMediaMid)
                json.put("albumMid", albumMid)
            }
            return json
        }

        internal fun mergeLrcLayers(
            primary: String,
            translation: String? = null,
            romanization: String? = null,
        ): String? {
            val base = primary.trim()
            if (base.isEmpty()) return null
            val sb = StringBuilder(base)
            val trans = translation?.trim().orEmpty()
            if (trans.isNotEmpty()) {
                sb.append('\n').append(trans)
            }
            val roma = romanization?.trim().orEmpty()
            if (roma.isNotEmpty()) {
                sb.append('\n').append(roma)
            }
            return sb.toString()
        }

        private fun qqCover(albumMid: String): String? =
            if (albumMid.isNotBlank()) "https://y.qq.com/music/photo_new/T002R300x300M000$albumMid.jpg" else null

        private fun formatLrcTime(seconds: Double): String {
            val safe = max(0.0, seconds)
            val minutes = (safe / 60.0).toInt()
            val rem = safe - minutes * 60.0
            return "[%02d:%05.2f]".format(Locale.US, minutes, rem)
        }

        private fun decodeEntities(value: String): String = value
            .replace("&nbsp;", " ", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
            .replace("&apos;", "'", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace("&amp;", "&", ignoreCase = true)

        private fun stripTags(value: String): String =
            decodeEntities(HTML_TAG_REGEX.replace(value, ""))
                .replace(WHITESPACE_RUN_REGEX, " ")
                .trim()

        private fun splitArtists(value: String): List<String> =
            value.split(ARTIST_SPLIT_REGEX).map { it.trim() }.filter { it.isNotEmpty() }

        private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

        private fun accentForPlatform(platform: String, idx: Int): Long {
            val palette = when (platform) {
                "wy" -> longArrayOf(0xFFFF6B8B, 0xFFFF9EC4, 0xFFE879F9, 0xFFF472B6)
                "tx" -> longArrayOf(0xFF34D399, 0xFF5EEAD4, 0xFF38BDF8, 0xFF4ADE80)
                "kg" -> longArrayOf(0xFF60A5FA, 0xFF70D6FF, 0xFF818CF8, 0xFF38BDF8)
                else -> longArrayOf(0xFFFFBA6B, 0xFFF59E0B, 0xFFFB7185, 0xFF70D6FF)
            }
            return palette[idx % palette.size]
        }

        private fun JSONObject.optClean(key: String): String {
            if (isNull(key)) return ""
            val v = opt(key) ?: return ""
            return if (v === JSONObject.NULL) "" else v.toString().trim()
        }

        private fun pickText(obj: JSONObject, vararg keys: String): String {
            for (k in keys) {
                val value = obj.optClean(k)
                if (value.isNotEmpty()) return value
            }
            return ""
        }

        private fun pickInt(obj: JSONObject, vararg keys: String): Int {
            for (k in keys) {
                val raw = obj.optClean(k)
                if (raw.isEmpty()) continue
                raw.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { return it.toInt() }
            }
            return 0
        }

        private fun pickLong(obj: JSONObject, vararg keys: String): Long {
            for (k in keys) {
                val raw = obj.optClean(k)
                if (raw.isEmpty()) continue
                raw.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { return it.toLong() }
            }
            return 0L
        }
    }
}
