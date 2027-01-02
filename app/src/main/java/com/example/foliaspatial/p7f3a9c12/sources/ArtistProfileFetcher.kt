package com.example.foliaspatial.p7f3a9c12.sources

import android.content.Context
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.model.ArtistProfileData
import com.example.foliaspatial.p7f3a9c12.model.FnMusicConfig
import com.example.foliaspatial.p7f3a9c12.model.LxMusicConfig
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.bodian.BodianStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.fnmusic.FnMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.kugou.KuGouStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.lxmusic.LxMusicCatalogClient
import com.example.foliaspatial.p7f3a9c12.sources.netease.NetEaseStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.qq.QqMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.ytm.YouTubeMusicStandaloneClient
import java.net.URLEncoder
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fetches rich artist profiles (portrait avatar, biography, track/album totals, ranked hot songs,
 * discography albums with release years, and all-songs catalog) across KuGou, QQ Music, NetEase,
 * and fallback sources for the upstream-aligned `-10°` Tempera Artist Poster View.
 */
internal object ArtistProfileFetcher {

    private const val TAG = "ArtistProfileFetcher"
    private const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 15; PICO Space Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()

    private val httpClient = FoliaHttpClients.newClient(
        connectTimeoutSec = 7L,
        readTimeoutSec = 10L,
        writeTimeoutSec = 8L,
    )

    private val ACCENT_COLORS = longArrayOf(
        0xFF5A6588L,
        0xFF4F6B7EL,
        0xFF6B5C7BL,
        0xFF4B7065L,
        0xFF7B6356L,
        0xFF586478L,
    )

    suspend fun fetchProfile(
        context: Context,
        artistName: String,
        sourceType: MusicSourceType,
        originLabel: String,
        fallbackCoverUrl: String?,
        fallbackAccentHex: Long,
        netEaseClient: NetEaseStandaloneClient,
        ytmClient: YouTubeMusicStandaloneClient,
        fnMusicClient: FnMusicStandaloneClient,
        fnMusicConfig: FnMusicConfig,
        lxCatalogClient: LxMusicCatalogClient,
        lxMusicConfig: LxMusicConfig,
        localTracks: List<TrackItem>,
        allowKuGouMetadataEnrich: Boolean,
    ): ArtistProfileData = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        val fetched = when (sourceType) {
            MusicSourceType.KUGOU_MUSIC -> fetchKuGouProfile(
                context = context,
                artistName = cleanName,
                originLabel = originLabel,
                fallbackCoverUrl = fallbackCoverUrl,
                fallbackAccentHex = fallbackAccentHex,
            )

            MusicSourceType.QQ_MUSIC -> fetchQqProfile(
                context = context,
                artistName = cleanName,
                originLabel = originLabel,
                fallbackCoverUrl = fallbackCoverUrl,
                fallbackAccentHex = fallbackAccentHex,
                allowKuGouMetadataEnrich = allowKuGouMetadataEnrich,
            )

            MusicSourceType.NETEASE_CLOUD -> fetchNetEaseProfile(
                context = context,
                artistName = cleanName,
                originLabel = originLabel,
                fallbackCoverUrl = fallbackCoverUrl,
                fallbackAccentHex = fallbackAccentHex,
                netEaseClient = netEaseClient,
            )

            else -> fetchGenericSourceProfile(
                context = context,
                artistName = cleanName,
                sourceType = sourceType,
                originLabel = originLabel,
                fallbackCoverUrl = fallbackCoverUrl,
                fallbackAccentHex = fallbackAccentHex,
                ytmClient = ytmClient,
                fnMusicClient = fnMusicClient,
                fnMusicConfig = fnMusicConfig,
                lxCatalogClient = lxCatalogClient,
                lxMusicConfig = lxMusicConfig,
                localTracks = localTracks,
                allowKuGouMetadataEnrich = allowKuGouMetadataEnrich,
            )
        }
        fetched
    }

    /**
     * Resolves an album tile launched from the Artist Poster wall when `preloadedTracks` is empty.
     */
    suspend fun fetchAlbumTracks(
        context: Context,
        tile: PlaylistTile,
        artistNameHint: String,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val id = tile.id
            when {
                id.startsWith("kg_album_") -> {
                    val albumId = id.removePrefix("kg_album_")
                    val direct = fetchKuGouAlbumSongs(albumId, tile.title, artistNameHint, tile.coverUrl)
                    if (direct.isNotEmpty()) direct
                    else {
                        val query = listOf(artistNameHint, tile.title).filter { it.isNotBlank() }.joinToString(" ")
                        KuGouStandaloneClient.searchSongs(context, query, limit = 25).getOrDefault(emptyList())
                            .filter { it.album.contains(tile.title, ignoreCase = true) || it.title.contains(tile.title, ignoreCase = true) }
                            .ifEmpty {
                                KuGouStandaloneClient.searchSongs(context, query, limit = 18).getOrDefault(emptyList())
                            }
                    }
                }

                id.startsWith("qq_album_") -> {
                    val albumMid = id.removePrefix("qq_album_")
                    val direct = fetchQqAlbumSongs(albumMid, tile.title, tile.coverUrl)
                    if (direct.isNotEmpty()) direct
                    else {
                        val query = listOf(artistNameHint, tile.title).filter { it.isNotBlank() }.joinToString(" ")
                        QqMusicStandaloneClient.searchSongs(context, query, limit = 25).getOrDefault(emptyList())
                            .filter { it.album.contains(tile.title, ignoreCase = true) || it.title.contains(tile.title, ignoreCase = true) }
                            .ifEmpty {
                                QqMusicStandaloneClient.searchSongs(context, query, limit = 18).getOrDefault(emptyList())
                            }
                    }
                }

                id.startsWith("ncm_album_") -> {
                    val albumId = id.removePrefix("ncm_album_")
                    fetchNetEaseAlbumSongs(albumId, tile.title, tile.coverUrl)
                }

                else -> emptyList()
            }
        }
    }

    // -------------------------------------------------------------------------
    // KuGou Music Artist Profile
    // -------------------------------------------------------------------------

    private data class KuGouSingerMeta(
        val singerId: String = "",
        val name: String = "",
        val avatarUrl: String? = null,
        val intro: String = "",
        val songCount: Int = 0,
        val albumCount: Int = 0,
    )

    private suspend fun fetchKuGouProfile(
        context: Context,
        artistName: String,
        originLabel: String,
        fallbackCoverUrl: String?,
        fallbackAccentHex: Long,
    ): ArtistProfileData = coroutineScope {
        val songsDeferred = async {
            KuGouStandaloneClient.searchSongs(context, artistName, limit = 50).getOrDefault(emptyList())
        }
        val metaDeferred = async {
            fetchKuGouSingerMeta(artistName)
        }
        val rawSongs = songsDeferred.await()
        val prioritizedSongs = prioritizeArtistTracks(rawSongs, artistName)
        val meta = metaDeferred.await()
        val remoteAlbums = if (meta != null && meta.singerId.isNotBlank()) {
            fetchKuGouSingerAlbums(meta.singerId, artistName, prioritizedSongs)
        } else {
            emptyList()
        }
        val albums = remoteAlbums.ifEmpty {
            deriveAlbumsFromTracks(MusicSourceType.KUGOU_MUSIC, prioritizedSongs)
        }
        val topSongs = prioritizedSongs.take(16)
        val bestCover = meta?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: topSongs.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: albums.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: fallbackCoverUrl

        ArtistProfileData(
            artistName = meta?.name?.takeIf { it.isNotBlank() } ?: artistName,
            artistId = meta?.singerId.orEmpty(),
            sourceType = MusicSourceType.KUGOU_MUSIC,
            avatarUrl = bestCover,
            description = meta?.intro.orEmpty(),
            trackCount = maxOf(meta?.songCount ?: 0, prioritizedSongs.size),
            albumCount = maxOf(meta?.albumCount ?: 0, albums.size),
            topSongs = topSongs,
            albums = albums,
            allSongs = prioritizedSongs,
            originLabel = originLabel,
            accentColorHex = fallbackAccentHex,
        )
    }

    private fun fetchKuGouSingerMeta(artistName: String): KuGouSingerMeta? {
        return runCatching {
            val encoded = URLEncoder.encode(artistName, "UTF-8")
            val url = "http://mobilecdn.kugou.com/api/v3/singer/info?singername=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_UA)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val data = root.optJSONObject("data") ?: return@runCatching null
                val singerId = data.optLong("singerid", 0L).takeIf { it > 0L }?.toString()
                    ?: data.optString("singerid", "").trim()
                val imgRaw = data.optCleanString("imgurl").orEmpty()
                val avatar = normalizeKuGouImageUrl(imgRaw)
                val intro = data.optCleanString("intro").orEmpty()
                    .replace("\r\n", "\n")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
                KuGouSingerMeta(
                    singerId = singerId,
                    name = data.optCleanString("singername").orEmpty().ifBlank { artistName },
                    avatarUrl = avatar,
                    intro = intro,
                    songCount = data.optInt("songcount", 0).coerceAtLeast(0),
                    albumCount = data.optInt("albumcount", 0).coerceAtLeast(0),
                )
            }
        }.onFailure {
            Log.d(TAG, "KuGou singer meta lookup skipped for '$artistName': ${it.message}")
        }.getOrNull()
    }

    private fun fetchKuGouSingerAlbums(
        singerId: String,
        artistName: String,
        knownTracks: List<TrackItem>,
    ): List<PlaylistTile> {
        return runCatching {
            val url = "http://mobilecdn.kugou.com/api/v3/singer/album?singerid=$singerId&page=1&pagesize=30"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_UA)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val info = root.optJSONObject("data")?.optJSONArray("info") ?: return@runCatching emptyList()
                val out = mutableListOf<PlaylistTile>()
                for (i in 0 until info.length()) {
                    val obj = info.optJSONObject(i) ?: continue
                    val albumId = obj.optLong("albumid", 0L).takeIf { it > 0L }?.toString()
                        ?: obj.optString("albumid", "").trim()
                    val title = obj.optCleanString("albumname").orEmpty()
                    if (title.isBlank()) continue
                    val cover = normalizeKuGouImageUrl(obj.optCleanString("imgurl").orEmpty())
                    val publishTime = obj.optCleanString("publishtime").orEmpty()
                    val year = extractYearString(publishTime)
                    val songCount = obj.optInt("songcount", 0).coerceAtLeast(0)
                    val matched = knownTracks.filter {
                        it.album.equals(title, ignoreCase = true)
                    }
                    out += PlaylistTile(
                        id = if (albumId.isNotBlank()) "kg_album_$albumId" else "artist_album_kg_${title.hashCode()}_$i",
                        sourceType = MusicSourceType.KUGOU_MUSIC,
                        title = title,
                        subtitle = year.ifBlank { artistName },
                        coverUrl = cover ?: matched.firstNotNullOfOrNull { it.coverUrl },
                        trackCount = maxOf(songCount, matched.size),
                        accentColorHex = ACCENT_COLORS[i % ACCENT_COLORS.size],
                        isAlbum = true,
                        albumArtist = artistName,
                        releaseYear = year,
                        preloadedTracks = if (matched.size >= songCount && matched.isNotEmpty()) matched else emptyList(),
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchKuGouAlbumSongs(
        albumId: String,
        albumName: String,
        artistNameHint: String,
        fallbackCoverUrl: String?,
    ): List<TrackItem> {
        return runCatching {
            val url = "http://mobilecdn.kugou.com/api/v3/album/song?albumid=$albumId&page=1&pagesize=50&plat=0&version=9108"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", MOBILE_UA)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val info = root.optJSONObject("data")?.optJSONArray("info") ?: return@runCatching emptyList()
                val out = mutableListOf<TrackItem>()
                for (i in 0 until info.length()) {
                    val obj = info.optJSONObject(i) ?: continue
                    val hash = obj.optCleanString("hash").orEmpty()
                    if (hash.isBlank()) continue
                    val filename = obj.optCleanString("filename").orEmpty()
                    val split = filename.split(" - ", limit = 2)
                    val parsedArtist = if (split.size == 2) split[0].trim() else artistNameHint
                    val parsedTitle = if (split.size == 2) split[1].trim() else filename.ifBlank { "曲目 ${i + 1}" }
                    val durSec = obj.optInt("duration", 0).coerceAtLeast(0)
                    val hqHash = obj.optCleanString("320hash").orEmpty()
                    val sqHash = obj.optCleanString("sqhash").orEmpty()
                    val headers = buildMap {
                        if (hqHash.isNotBlank()) put("X-KuGou-HQHash", hqHash)
                        if (sqHash.isNotBlank()) put("X-KuGou-SQHash", sqHash)
                        if (albumId.isNotBlank()) put("X-KuGou-AlbumId", albumId)
                    }
                    out += TrackItem(
                        id = "kugou_${hash.lowercase()}",
                        title = parsedTitle,
                        artist = parsedArtist.ifBlank { artistNameHint },
                        album = albumName,
                        durationMs = if (durSec > 0) durSec * 1000L else 210_000L,
                        coverUrl = fallbackCoverUrl,
                        sourceType = MusicSourceType.KUGOU_MUSIC,
                        sourceRef = hash,
                        httpHeaders = headers,
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    // -------------------------------------------------------------------------
    // QQ Music Artist Profile
    // -------------------------------------------------------------------------

    private data class QqSingerMeta(
        val singerMid: String = "",
        val name: String = "",
        val avatarUrl: String? = null,
        val songCount: Int = 0,
        val albumCount: Int = 0,
    )

    private suspend fun fetchQqProfile(
        context: Context,
        artistName: String,
        originLabel: String,
        fallbackCoverUrl: String?,
        fallbackAccentHex: Long,
        allowKuGouMetadataEnrich: Boolean,
    ): ArtistProfileData = coroutineScope {
        val songsDeferred = async {
            QqMusicStandaloneClient.searchSongs(context, artistName, limit = 50).getOrDefault(emptyList())
        }
        val metaDeferred = async { fetchQqSingerMeta(artistName) }
        val albumsDeferred = async { fetchQqArtistAlbums(artistName) }
        val kgBioDeferred = async {
            if (allowKuGouMetadataEnrich) fetchKuGouSingerMeta(artistName) else null
        }

        val rawSongs = songsDeferred.await()
        val prioritizedSongs = prioritizeArtistTracks(rawSongs, artistName)
        val qqMeta = metaDeferred.await()
        val qqAlbums = albumsDeferred.await()
        val kgMeta = kgBioDeferred.await()

        val albums = qqAlbums.ifEmpty {
            deriveAlbumsFromTracks(MusicSourceType.QQ_MUSIC, prioritizedSongs)
        }
        val topSongs = prioritizedSongs.take(16)
        val bestCover = qqMeta?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: kgMeta?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: topSongs.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: albums.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: fallbackCoverUrl

        ArtistProfileData(
            artistName = qqMeta?.name?.takeIf { it.isNotBlank() } ?: artistName,
            artistId = qqMeta?.singerMid.orEmpty(),
            sourceType = MusicSourceType.QQ_MUSIC,
            avatarUrl = bestCover,
            description = kgMeta?.intro.orEmpty(),
            trackCount = maxOf(qqMeta?.songCount ?: 0, prioritizedSongs.size),
            albumCount = maxOf(qqMeta?.albumCount ?: 0, albums.size),
            topSongs = topSongs,
            albums = albums,
            allSongs = prioritizedSongs,
            originLabel = originLabel,
            accentColorHex = fallbackAccentHex,
        )
    }

    private fun fetchQqSingerMeta(artistName: String): QqSingerMeta? {
        return runCatching {
            val payload = JSONObject().apply {
                put("comm", JSONObject().apply {
                    put("ct", 24)
                    put("cv", 0)
                })
                put("req", JSONObject().apply {
                    put("method", "DoSearchForQQMusicDesktop")
                    put("module", "music.search.SearchCgiService")
                    put("param", JSONObject().apply {
                        put("query", artistName)
                        put("page_num", 1)
                        put("num_per_page", 5)
                        put("search_type", 9)
                    })
                })
            }
            val req = Request.Builder()
                .url("https://u.y.qq.com/cgi-bin/musicu.fcg")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://y.qq.com/")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = JSONObject(resp.body?.string().orEmpty())
                val list = root.optJSONObject("req")
                    ?.optJSONObject("data")
                    ?.optJSONObject("body")
                    ?.optJSONObject("singer")
                    ?.optJSONArray("list") ?: return@runCatching null
                var best: JSONObject? = null
                for (i in 0 until list.length()) {
                    val obj = list.optJSONObject(i) ?: continue
                    val name = obj.optCleanString("singerName").orEmpty()
                    if (name.equals(artistName, ignoreCase = true)) {
                        best = obj
                        break
                    }
                    if (best == null) best = obj
                }
                val item = best ?: return@runCatching null
                val mid = item.optCleanString("singerMID").orEmpty()
                val pic = item.optCleanString("singerPic")?.takeIf { it.isNotBlank() }
                    ?: mid.takeIf { it.isNotBlank() }?.let { "https://y.gtimg.cn/music/photo_new/T001R500x500M000$it.jpg" }
                QqSingerMeta(
                    singerMid = mid,
                    name = item.optCleanString("singerName").orEmpty().ifBlank { artistName },
                    avatarUrl = pic?.replace("http://", "https://"),
                    songCount = item.optInt("songNum", 0).coerceAtLeast(0),
                    albumCount = item.optInt("albumNum", 0).coerceAtLeast(0),
                )
            }
        }.getOrNull()
    }

    private fun fetchQqArtistAlbums(artistName: String): List<PlaylistTile> {
        return runCatching {
            val payload = JSONObject().apply {
                put("comm", JSONObject().apply {
                    put("ct", 24)
                    put("cv", 0)
                })
                put("req", JSONObject().apply {
                    put("method", "DoSearchForQQMusicDesktop")
                    put("module", "music.search.SearchCgiService")
                    put("param", JSONObject().apply {
                        put("query", artistName)
                        put("page_num", 1)
                        put("num_per_page", 24)
                        put("search_type", 2)
                    })
                })
            }
            val req = Request.Builder()
                .url("https://u.y.qq.com/cgi-bin/musicu.fcg")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://y.qq.com/")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val list = root.optJSONObject("req")
                    ?.optJSONObject("data")
                    ?.optJSONObject("body")
                    ?.optJSONObject("album")
                    ?.optJSONArray("list") ?: return@runCatching emptyList()
                val out = mutableListOf<PlaylistTile>()
                for (i in 0 until list.length()) {
                    val obj = list.optJSONObject(i) ?: continue
                    val singerName = obj.optCleanString("singerName").orEmpty()
                    val singerMatch = singerName.isBlank() ||
                        singerName.contains(artistName, ignoreCase = true) ||
                        artistName.contains(singerName, ignoreCase = true)
                    if (!singerMatch) continue
                    val mid = obj.optCleanString("albumMID").orEmpty()
                    val title = obj.optCleanString("albumName").orEmpty()
                    if (title.isBlank()) continue
                    val year = extractYearString(obj.optCleanString("publicTime").orEmpty())
                    val songCount = obj.optInt("song_count", 0).coerceAtLeast(0)
                    val cover = obj.optCleanString("albumPic")?.takeIf { it.isNotBlank() }?.replace("http://", "https://")
                        ?: mid.takeIf { it.isNotBlank() }?.let { "https://y.gtimg.cn/music/photo_new/T002R500x500M000$it.jpg" }
                    out += PlaylistTile(
                        id = if (mid.isNotBlank()) "qq_album_$mid" else "artist_album_qq_${title.hashCode()}_$i",
                        sourceType = MusicSourceType.QQ_MUSIC,
                        title = title,
                        subtitle = year.ifBlank { artistName },
                        coverUrl = cover,
                        trackCount = songCount,
                        accentColorHex = ACCENT_COLORS[i % ACCENT_COLORS.size],
                        isAlbum = true,
                        albumArtist = singerName.ifBlank { artistName },
                        releaseYear = year,
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchQqAlbumSongs(
        albumMid: String,
        albumName: String,
        fallbackCoverUrl: String?,
    ): List<TrackItem> {
        return runCatching {
            val payload = JSONObject().apply {
                put("comm", JSONObject().apply {
                    put("ct", 24)
                    put("cv", 0)
                })
                put("albumSonglist", JSONObject().apply {
                    put("method", "GetAlbumSongList")
                    put("module", "music.musichallAlbum.AlbumSongList")
                    put("param", JSONObject().apply {
                        put("albumMid", albumMid)
                        put("begin", 0)
                        put("num", 50)
                        put("order", 2)
                    })
                })
            }
            val req = Request.Builder()
                .url("https://u.y.qq.com/cgi-bin/musicu.fcg")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://y.qq.com/")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val list = root.optJSONObject("albumSonglist")
                    ?.optJSONObject("data")
                    ?.optJSONArray("songList") ?: return@runCatching emptyList()
                val out = mutableListOf<TrackItem>()
                for (i in 0 until list.length()) {
                    val info = list.optJSONObject(i)?.optJSONObject("songInfo") ?: continue
                    val mid = info.optCleanString("mid").orEmpty()
                    val title = info.optCleanString("name").orEmpty()
                    if (mid.isBlank() || title.isBlank()) continue
                    val singers = info.optJSONArray("singer")
                    val artistJoined = buildString {
                        if (singers != null) {
                            for (j in 0 until singers.length()) {
                                val sName = singers.optJSONObject(j)?.optCleanString("name").orEmpty()
                                if (sName.isNotBlank()) {
                                    if (isNotEmpty()) append(" / ")
                                    append(sName)
                                }
                            }
                        }
                    }
                    val interval = info.optInt("interval", 0).coerceAtLeast(0)
                    val coverMid = info.optJSONObject("album")?.optCleanString("mid").orEmpty().ifBlank { albumMid }
                    val mediaMid = info.optJSONObject("file")?.optCleanString("media_mid").orEmpty().ifBlank { mid }
                    val numericId = info.optLong("id", 0L)
                    out += TrackItem(
                        id = "qq_$mid",
                        title = title,
                        artist = artistJoined.ifBlank { "未知艺人" },
                        album = albumName,
                        durationMs = if (interval > 0) interval * 1000L else 210_000L,
                        coverUrl = coverMid.takeIf { it.isNotBlank() }
                            ?.let { "https://y.gtimg.cn/music/photo_new/T002R500x500M000$it.jpg" }
                            ?: fallbackCoverUrl,
                        sourceType = MusicSourceType.QQ_MUSIC,
                        sourceRef = mid,
                        numericSongId = numericId,
                        mediaMid = mediaMid,
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    // -------------------------------------------------------------------------
    // NetEase Cloud Artist Profile (only invoked when active source is NETEASE_CLOUD)
    // -------------------------------------------------------------------------

    private data class NetEaseArtistSearchHit(
        val id: String,
        val name: String,
        val picUrl: String?,
        val musicSize: Int,
        val albumSize: Int,
        val aliases: List<String>,
    )

    private data class NetEaseArtistDetail(
        val briefDesc: String,
        val picUrl: String?,
        val musicSize: Int,
        val albumSize: Int,
        val hotSongs: List<TrackItem>,
    )

    private suspend fun fetchNetEaseProfile(
        context: Context,
        artistName: String,
        originLabel: String,
        fallbackCoverUrl: String?,
        fallbackAccentHex: Long,
        netEaseClient: NetEaseStandaloneClient,
    ): ArtistProfileData = coroutineScope {
        val searchSongsDeferred = async {
            netEaseClient.searchSongs(context, artistName, limit = 50).getOrDefault(emptyList())
        }
        val hit = searchNetEaseArtist(artistName)
        val detailDeferred = async {
            if (hit != null) fetchNetEaseArtistDetail(hit.id) else null
        }
        val albumsDeferred = async {
            if (hit != null) fetchNetEaseArtistAlbums(hit.id, artistName) else emptyList()
        }

        val searchSongs = prioritizeArtistTracks(searchSongsDeferred.await(), artistName)
        val detail = detailDeferred.await()
        val remoteAlbums = albumsDeferred.await()

        val hotSongs = detail?.hotSongs?.takeIf { it.isNotEmpty() } ?: searchSongs
        val allSongs = (hotSongs + searchSongs).distinctBy { it.sourceRef.ifBlank { it.id } }
        val albums = remoteAlbums.ifEmpty {
            deriveAlbumsFromTracks(MusicSourceType.NETEASE_CLOUD, allSongs)
        }
        val bestCover = detail?.picUrl?.takeIf { it.isNotBlank() }
            ?: hit?.picUrl?.takeIf { it.isNotBlank() }
            ?: hotSongs.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: fallbackCoverUrl

        ArtistProfileData(
            artistName = hit?.name?.takeIf { it.isNotBlank() } ?: artistName,
            artistId = hit?.id.orEmpty(),
            sourceType = MusicSourceType.NETEASE_CLOUD,
            avatarUrl = bestCover,
            description = detail?.briefDesc.orEmpty(),
            aliases = hit?.aliases.orEmpty(),
            trackCount = maxOf(detail?.musicSize ?: 0, hit?.musicSize ?: 0, allSongs.size),
            albumCount = maxOf(detail?.albumSize ?: 0, hit?.albumSize ?: 0, albums.size),
            topSongs = hotSongs.take(18),
            albums = albums,
            allSongs = allSongs,
            originLabel = originLabel,
            accentColorHex = fallbackAccentHex,
        )
    }

    private fun searchNetEaseArtist(artistName: String): NetEaseArtistSearchHit? {
        return runCatching {
            val encoded = URLEncoder.encode(artistName, "UTF-8")
            val req = Request.Builder()
                .url("https://music.163.com/api/search/get?s=$encoded&type=100&limit=5")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://music.163.com/")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = JSONObject(resp.body?.string().orEmpty())
                val artists = root.optJSONObject("result")?.optJSONArray("artists") ?: return@runCatching null
                var best: JSONObject? = null
                for (i in 0 until artists.length()) {
                    val obj = artists.optJSONObject(i) ?: continue
                    val name = obj.optCleanString("name").orEmpty()
                    if (name.equals(artistName, ignoreCase = true)) {
                        best = obj
                        break
                    }
                    if (best == null) best = obj
                }
                val item = best ?: return@runCatching null
                val id = item.optLong("id", 0L).takeIf { it > 0L }?.toString() ?: return@runCatching null
                val aliasesArr = item.optJSONArray("alias")
                val aliases = buildList {
                    if (aliasesArr != null) {
                        for (j in 0 until aliasesArr.length()) {
                            aliasesArr.optString(j).trim().takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                val pic = item.optCleanString("picUrl")?.takeIf { it.isNotBlank() }
                    ?: item.optCleanString("img1v1Url")?.takeIf { it.isNotBlank() }
                NetEaseArtistSearchHit(
                    id = id,
                    name = item.optCleanString("name").orEmpty().ifBlank { artistName },
                    picUrl = pic?.replace("http://", "https://"),
                    musicSize = item.optInt("musicSize", 0).coerceAtLeast(0),
                    albumSize = item.optInt("albumSize", 0).coerceAtLeast(0),
                    aliases = aliases,
                )
            }
        }.getOrNull()
    }

    private fun fetchNetEaseArtistDetail(artistId: String): NetEaseArtistDetail? {
        return runCatching {
            val req = Request.Builder()
                .url("https://music.163.com/api/v1/artist/$artistId")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://music.163.com/")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = JSONObject(resp.body?.string().orEmpty())
                val artistObj = root.optJSONObject("artist") ?: return@runCatching null
                val briefDesc = artistObj.optCleanString("briefDesc").orEmpty()
                    .replace("\r\n", "\n")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
                val pic = artistObj.optCleanString("picUrl")?.takeIf { it.isNotBlank() }
                    ?.replace("http://", "https://")
                val hotArr = root.optJSONArray("hotSongs")
                val hotSongs = parseNetEaseSongArray(hotArr)
                NetEaseArtistDetail(
                    briefDesc = briefDesc,
                    picUrl = pic,
                    musicSize = artistObj.optInt("musicSize", 0).coerceAtLeast(0),
                    albumSize = artistObj.optInt("albumSize", 0).coerceAtLeast(0),
                    hotSongs = hotSongs,
                )
            }
        }.getOrNull()
    }

    private fun fetchNetEaseArtistAlbums(artistId: String, artistName: String): List<PlaylistTile> {
        return runCatching {
            val req = Request.Builder()
                .url("https://music.163.com/api/artist/albums/$artistId?limit=30&offset=0")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://music.163.com/")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("hotAlbums") ?: return@runCatching emptyList()
                val out = mutableListOf<PlaylistTile>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optLong("id", 0L).takeIf { it > 0L }?.toString() ?: continue
                    val title = obj.optCleanString("name").orEmpty()
                    if (title.isBlank()) continue
                    val pic = obj.optCleanString("picUrl")?.takeIf { it.isNotBlank() }
                        ?.replace("http://", "https://")
                    val publishTime = obj.optLong("publishTime", 0L)
                    val year = yearFromEpochMs(publishTime)
                    val size = obj.optInt("size", 0).coerceAtLeast(0)
                    out += PlaylistTile(
                        id = "ncm_album_$id",
                        sourceType = MusicSourceType.NETEASE_CLOUD,
                        title = title,
                        subtitle = year.ifBlank { artistName },
                        coverUrl = pic,
                        trackCount = size,
                        accentColorHex = ACCENT_COLORS[i % ACCENT_COLORS.size],
                        isAlbum = true,
                        albumArtist = artistName,
                        releaseYear = year,
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchNetEaseAlbumSongs(
        albumId: String,
        albumName: String,
        fallbackCoverUrl: String?,
    ): List<TrackItem> {
        return runCatching {
            val req = Request.Builder()
                .url("https://music.163.com/api/v1/album/$albumId")
                .header("User-Agent", MOBILE_UA)
                .header("Referer", "https://music.163.com/")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                parseNetEaseSongArray(root.optJSONArray("songs"), albumOverride = albumName, coverOverride = fallbackCoverUrl)
            }
        }.getOrDefault(emptyList())
    }

    private fun parseNetEaseSongArray(
        arr: JSONArray?,
        albumOverride: String? = null,
        coverOverride: String? = null,
    ): List<TrackItem> {
        if (arr == null) return emptyList()
        val out = mutableListOf<TrackItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optLong("id", 0L).takeIf { it > 0L }?.toString() ?: continue
            val name = obj.optCleanString("name").orEmpty()
            if (name.isBlank()) continue
            val arArr = obj.optJSONArray("ar") ?: obj.optJSONArray("artists")
            val artists = buildString {
                if (arArr != null) {
                    for (j in 0 until arArr.length()) {
                        val aName = arArr.optJSONObject(j)?.optCleanString("name").orEmpty()
                        if (aName.isNotBlank()) {
                            if (isNotEmpty()) append(" / ")
                            append(aName)
                        }
                    }
                }
            }
            val alObj = obj.optJSONObject("al") ?: obj.optJSONObject("album")
            val alName = albumOverride?.takeIf { it.isNotBlank() } ?: alObj?.optCleanString("name").orEmpty()
            val pic = alObj?.optCleanString("picUrl")?.takeIf { it.isNotBlank() }
                ?.replace("http://", "https://")
                ?: coverOverride
            val durMs = obj.optLong("dt", obj.optLong("duration", 210_000L)).coerceAtLeast(30_000L)
            out += TrackItem(
                id = "ncm_$id",
                title = name,
                artist = artists.ifBlank { "未知艺人" },
                album = alName,
                durationMs = durMs,
                coverUrl = pic,
                sourceType = MusicSourceType.NETEASE_CLOUD,
                sourceRef = id,
                numericSongId = id.toLongOrNull() ?: 0L,
            )
        }
        return out
    }

    // -------------------------------------------------------------------------
    // Generic fallback for Bodian, YouTube Music, fnOS, LX Music, Local, Subsonic
    // -------------------------------------------------------------------------

    private suspend fun fetchGenericSourceProfile(
        context: Context,
        artistName: String,
        sourceType: MusicSourceType,
        originLabel: String,
        fallbackCoverUrl: String?,
        fallbackAccentHex: Long,
        ytmClient: YouTubeMusicStandaloneClient,
        fnMusicClient: FnMusicStandaloneClient,
        fnMusicConfig: FnMusicConfig,
        lxCatalogClient: LxMusicCatalogClient,
        lxMusicConfig: LxMusicConfig,
        localTracks: List<TrackItem>,
        allowKuGouMetadataEnrich: Boolean,
    ): ArtistProfileData = coroutineScope {
        val songsDeferred = async {
            when (sourceType) {
                MusicSourceType.BODIAN_MUSIC ->
                    BodianStandaloneClient.searchTracks(context, artistName, limit = 40).getOrDefault(emptyList())
                MusicSourceType.YOUTUBE_MUSIC ->
                    ytmClient.searchTracks(context, artistName, limit = 30).getOrDefault(emptyList())
                MusicSourceType.FN_MUSIC ->
                    fnMusicClient.searchTracks(fnMusicConfig, artistName, limit = 40).getOrDefault(emptyList())
                MusicSourceType.LX_MUSIC ->
                    lxCatalogClient.searchSongs(lxMusicConfig.activePlatform, artistName, limit = 40).getOrDefault(emptyList())
                else -> localTracks.filter { it.artist.contains(artistName, ignoreCase = true) }
            }.ifEmpty {
                localTracks.filter { it.artist.contains(artistName, ignoreCase = true) }
            }
        }
        val kgMetaDeferred = async {
            if (allowKuGouMetadataEnrich) fetchKuGouSingerMeta(artistName) else null
        }

        val prioritized = prioritizeArtistTracks(songsDeferred.await(), artistName)
        val kgMeta = kgMetaDeferred.await()
        val albums = deriveAlbumsFromTracks(sourceType, prioritized)
        val topSongs = prioritized.take(16)
        val bestCover = kgMeta?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: topSongs.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: fallbackCoverUrl

        ArtistProfileData(
            artistName = artistName,
            artistId = kgMeta?.singerId.orEmpty(),
            sourceType = sourceType,
            avatarUrl = bestCover,
            description = kgMeta?.intro.orEmpty(),
            trackCount = maxOf(kgMeta?.songCount ?: 0, prioritized.size),
            albumCount = maxOf(kgMeta?.albumCount ?: 0, albums.size),
            topSongs = topSongs,
            albums = albums,
            allSongs = prioritized,
            originLabel = originLabel,
            accentColorHex = fallbackAccentHex,
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    internal fun prioritizeArtistTracks(tracks: List<TrackItem>, artistName: String): List<TrackItem> {
        if (tracks.isEmpty()) return emptyList()
        val needle = artistName.trim().lowercase()
        val exact = mutableListOf<TrackItem>()
        val contains = mutableListOf<TrackItem>()
        val other = mutableListOf<TrackItem>()
        val seenKeys = HashSet<String>()
        for (t in tracks) {
            val dedupKey = "${t.title.trim().lowercase()}::${t.artist.trim().lowercase()}"
            if (!seenKeys.add(dedupKey)) continue
            val a = t.artist.trim().lowercase()
            when {
                a == needle || a.split("/", "、", "&", ",").any { it.trim() == needle } -> exact += t
                a.contains(needle) -> contains += t
                else -> other += t
            }
        }
        return if (exact.isNotEmpty() || contains.isNotEmpty()) {
            exact + contains + other.take(6)
        } else {
            other
        }
    }

    internal fun deriveAlbumsFromTracks(
        sourceType: MusicSourceType,
        tracks: List<TrackItem>,
    ): List<PlaylistTile> {
        if (tracks.isEmpty()) return emptyList()
        val grouped = LinkedHashMap<String, MutableList<TrackItem>>()
        for (track in tracks) {
            val albumName = track.album.trim()
            if (albumName.isBlank()) continue
            val key = albumName.lowercase()
            grouped.getOrPut(key) { mutableListOf() }.add(track)
        }
        return grouped.values.take(24).mapIndexed { idx, list ->
            val lead = list.first()
            PlaylistTile(
                id = "artist_album_${sourceType.name}_${lead.album.hashCode()}_$idx",
                sourceType = sourceType,
                title = lead.album.trim(),
                subtitle = lead.artist.ifBlank { sourceType.shortLabel },
                coverUrl = list.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) },
                trackCount = list.size,
                accentColorHex = ACCENT_COLORS[idx % ACCENT_COLORS.size],
                isAlbum = true,
                albumArtist = lead.artist,
                preloadedTracks = list.toList(),
            )
        }
    }

    private fun normalizeKuGouImageUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null") return null
        val replaced = trimmed
            .replace("{size}", "400", ignoreCase = true)
            .replace("%7Bsize%7D", "400", ignoreCase = true)
        return when {
            replaced.startsWith("//") -> "https:$replaced"
            replaced.startsWith("http://", ignoreCase = true) -> "https://${replaced.substring(7)}"
            else -> replaced
        }
    }

    private fun extractYearString(rawDate: String): String {
        val match = Regex("""(19\d{2}|20\d{2})""").find(rawDate)
        return match?.value.orEmpty()
    }

    private fun yearFromEpochMs(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        val year = cal.get(Calendar.YEAR)
        return if (year in 1900..2100) year.toString() else ""
    }
}
