package com.example.foliaspatial.p7f3a9c12.sources.ytm

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.OnlineAccountSession
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaCookieUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHashUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import com.example.foliaspatial.p7f3a9c12.sources.optCleanString
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class YtmResolvedAudio(
    val url: String,
    val headers: Map<String, String>,
    val mimeType: String,
    val bitrateKbps: Int,
    val itag: Int,
)

/**
 * Standalone YouTube Music InnerTube JSON client for Folia Space (pure OkHttp, zero Node/ESM).
 *
 * - Supports anonymous guest browsing, search, radio mix, direct plaintext audio playback,
 *   and line-synced mobile lyrics out of the box.
 * - Supports optional Google Cookie login (`SAPISID` / `__Secure-3PAPISID` -> `SAPISIDHASH`)
 *   to unlock personal library playlists/albums, personalized home shelves, and authenticated playback.
 */
class YouTubeMusicStandaloneClient(
    private val http: OkHttpClient = defaultHttpClient(),
) {

    private data class PlayerClientProfile(
        val name: String,
        val endpointUrl: String,
        val clientHeaderName: String,
        val clientVersion: String,
        val userAgent: String,
        val useAccountAuth: Boolean = false,
        val buildClientContext: () -> JSONObject,
    )

    private data class ParsedShelves(
        val tiles: List<PlaylistTile>,
        val seedSongs: List<TrackItem>,
        val mixIds: List<String>,
    )

    private data class AlbumHeaderMeta(
        val title: String,
        val artist: String,
        val coverUrl: String?,
    )

    private val noRedirectHttp: OkHttpClient by lazy {
        http.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSavedCookie(ctx: Context): Boolean = getSavedAccount(ctx).loggedIn

    fun getSavedAccount(ctx: Context): OnlineAccountSession {
        val sp = prefs(ctx)
        val cookie = sp.getString(KEY_COOKIE, "").orEmpty()
        val userId = sp.getString(KEY_USER_ID, "").orEmpty()
        val nickname = sp.getString(KEY_NICKNAME, "").orEmpty()
        val avatarUrl = sp.getString(KEY_AVATAR_URL, "").orEmpty().ifBlank { null }
        val loggedIn = cookie.isNotBlank() && extractSapisidFromCookie(cookie) != null && userId.isNotBlank()
        return if (loggedIn) {
            OnlineAccountSession(
                platform = QrLoginPlatform.YOUTUBE_MUSIC,
                loggedIn = true,
                userId = userId,
                nickname = nickname.ifBlank { DEFAULT_USER_NICKNAME },
                avatarUrl = avatarUrl,
            )
        } else {
            OnlineAccountSession(platform = QrLoginPlatform.YOUTUBE_MUSIC)
        }
    }

    fun logout(ctx: Context): OnlineAccountSession {
        prefs(ctx).edit().clear().apply()
        return OnlineAccountSession(platform = QrLoginPlatform.YOUTUBE_MUSIC)
    }

    /**
     * Validates a Google / YouTube Music cookie header against `/account/accounts_list`,
     * confirms `signedInMarkOf(json) == "1"`, parses the active account profile, and persists it.
     */
    suspend fun applyManualCookie(ctx: Context, rawCookie: String): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = FoliaCookieUtils.normalizeCookieHeader(rawCookie)
                require(normalized.isNotBlank()) { "Cookie 不能为空" }
                require(isValidHeaderValue(normalized)) { "Cookie 包含非法控制字符，请重新复制纯文本 Cookie" }
                val sapisid = extractSapisidFromCookie(normalized)
                require(!sapisid.isNullOrBlank()) { "Cookie 中未找到有效的 SAPISID 或 __Secure-3PAPISID" }

                val response = postInnerTubeJson(
                    url = ACCOUNTS_LIST_URL,
                    body = buildWebRemixBody(),
                    cookie = normalized,
                    userAgent = WEB_CHROME_UA,
                    clientHeaderName = WEB_REMIX_CLIENT_ID,
                    clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
                    isMusicOrigin = true,
                )
                if (signedInMarkOf(response) != "1") {
                    error("YouTube Music 未接受该 Cookie（登录态无效或已过期）")
                }
                val parsed = parseAccountFromList(response)
                    ?: error("未能从 YouTube Music 响应中解析账号信息")

                prefs(ctx).edit()
                    .putString(KEY_COOKIE, normalized)
                    .putString(KEY_USER_ID, parsed.userId)
                    .putString(KEY_NICKNAME, parsed.nickname)
                    .putString(KEY_AVATAR_URL, parsed.avatarUrl.orEmpty())
                    .apply()

                getSavedAccount(ctx)
            }
        }

    /**
     * Refreshes the currently saved YouTube Music account profile using the stored cookie.
     */
    suspend fun fetchAccountProfile(ctx: Context): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cookie = savedCookieOrNull(ctx)
                    ?: return@runCatching OnlineAccountSession(platform = QrLoginPlatform.YOUTUBE_MUSIC)
                val response = postInnerTubeJson(
                    url = ACCOUNTS_LIST_URL,
                    body = buildWebRemixBody(),
                    cookie = cookie,
                    userAgent = WEB_CHROME_UA,
                    clientHeaderName = WEB_REMIX_CLIENT_ID,
                    clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
                    isMusicOrigin = true,
                )
                if (signedInMarkOf(response) != "1") {
                    return@runCatching OnlineAccountSession(platform = QrLoginPlatform.YOUTUBE_MUSIC)
                }
                val parsed = parseAccountFromList(response)
                    ?: return@runCatching getSavedAccount(ctx)
                prefs(ctx).edit()
                    .putString(KEY_USER_ID, parsed.userId)
                    .putString(KEY_NICKNAME, parsed.nickname)
                    .putString(KEY_AVATAR_URL, parsed.avatarUrl.orEmpty())
                    .apply()
                getSavedAccount(ctx)
            }
        }

    /**
     * Browses YouTube Music home, explore, charts, or authenticated library playlists/albums
     * and converts shelves and collections into Bravais wall [PlaylistTile] entries.
     */
    suspend fun fetchExploreTiles(
        ctx: Context,
        category: ExploreCategory = ExploreCategory.RECOMMEND,
    ): Result<List<PlaylistTile>> = withContext(Dispatchers.IO) {
        runCatching {
            val cookie = savedCookieOrNull(ctx)
            val rawTiles: List<PlaylistTile> = when (category) {
                ExploreCategory.MY_PLAYLISTS -> {
                    if (cookie != null) {
                        val playlists = runCatching {
                            fetchLibraryGridTiles(BROWSE_LIKED_PLAYLISTS, cookie)
                        }.getOrDefault(emptyList())
                        val albums = runCatching {
                            fetchLibraryGridTiles(BROWSE_LIKED_ALBUMS, cookie)
                        }.getOrDefault(emptyList())
                        val combined = deduplicateTiles(playlists + albums)
                        if (combined.isNotEmpty()) {
                            combined
                        } else {
                            fetchBrowseShelves(BROWSE_EXPLORE, cookie = null, isCharts = false).tiles
                        }
                    } else {
                        fetchBrowseShelves(BROWSE_EXPLORE, cookie = null, isCharts = false).tiles
                    }
                }

                ExploreCategory.TOPLIST -> {
                    val charts = runCatching {
                        fetchBrowseShelves(BROWSE_CHARTS, cookie = null, isCharts = true).tiles
                    }.getOrDefault(emptyList())
                    if (charts.isNotEmpty()) {
                        charts
                    } else {
                        fetchBrowseShelves(BROWSE_EXPLORE, cookie = null, isCharts = true).tiles
                    }
                }

                else -> {
                    val home = runCatching {
                        fetchBrowseShelves(BROWSE_HOME, cookie = cookie, isCharts = false).tiles
                    }.getOrDefault(emptyList())
                    if (home.size >= 8) {
                        home
                    } else {
                        val explore = runCatching {
                            fetchBrowseShelves(BROWSE_EXPLORE, cookie = null, isCharts = false).tiles
                        }.getOrDefault(emptyList())
                        val merged = deduplicateTiles(home + explore)
                        if (merged.size >= 6) {
                            merged
                        } else {
                            val charts = runCatching {
                                fetchBrowseShelves(BROWSE_CHARTS, cookie = null, isCharts = false).tiles
                            }.getOrDefault(emptyList())
                            deduplicateTiles(merged + charts)
                        }
                    }
                }
            }
            decorateTiles(rawTiles)
        }
    }

    /**
     * Loads tracks for any YouTube Music [PlaylistTile] (`preloadedTracks`, `ytm_pl_*`,
     * `ytm_al_*`, `ytm_mix_*`, or fallback title search).
     */
    suspend fun fetchTileTracks(
        ctx: Context,
        tile: PlaylistTile,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (tile.preloadedTracks.isNotEmpty()) {
                return@runCatching tile.preloadedTracks
            }
            val cookie = savedCookieOrNull(ctx)
            val id = tile.id.trim()
            val tracks: List<TrackItem> = when {
                id.startsWith(TILE_PREFIX_PLAYLIST) -> {
                    val playlistId = id.removePrefix(TILE_PREFIX_PLAYLIST).trim()
                    require(LIST_ID_REGEX.matches(playlistId)) { "无效的 YouTube Music 歌单 ID: $id" }
                    val authed = if (cookie != null) {
                        runCatching { fetchPlaylistBrowseTracks(playlistId, tile.coverUrl, cookie) }
                            .getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                    if (authed.isNotEmpty()) {
                        authed
                    } else {
                        fetchPlaylistBrowseTracks(playlistId, tile.coverUrl, cookie = null)
                    }
                }

                id.startsWith(TILE_PREFIX_ALBUM) -> {
                    val albumId = id.removePrefix(TILE_PREFIX_ALBUM).trim()
                    require(albumId.startsWith("MPRE") && LIST_ID_REGEX.matches(albumId)) {
                        "无效的 YouTube Music 专辑 ID: $id"
                    }
                    fetchAlbumBrowseTracks(albumId, tile.coverUrl, cookie = null)
                }

                id.startsWith(TILE_PREFIX_MIX) -> {
                    val mixId = id.removePrefix(TILE_PREFIX_MIX).trim()
                    require(LIST_ID_REGEX.matches(mixId)) { "无效的 YouTube Music 电台 ID: $id" }
                    fetchMixQueueTracks(mixId, seedVideoId = null, cookie = cookie)
                }

                else -> {
                    searchTracks(ctx, tile.title, limit = 25).getOrDefault(emptyList())
                }
            }

            if (tracks.isNotEmpty()) {
                tracks
            } else {
                searchTracks(ctx, tile.title, limit = 25).getOrDefault(emptyList())
            }
        }
    }

    /**
     * Fetches a personal FM / radio queue by seeding from home/charts songs and querying
     * YouTube Music's `RDAMVM<seedVideoId>` radio mix endpoint.
     */
    suspend fun fetchPersonalFm(ctx: Context): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cookie = savedCookieOrNull(ctx)
                val home = runCatching {
                    fetchBrowseShelves(BROWSE_HOME, cookie = cookie, isCharts = false)
                }.getOrNull()
                val charts = if (home == null || (home.seedSongs.isEmpty() && home.mixIds.isEmpty())) {
                    runCatching {
                        fetchBrowseShelves(BROWSE_CHARTS, cookie = null, isCharts = true)
                    }.getOrNull()
                } else {
                    null
                }
                val explore = if (
                    (home?.seedSongs.orEmpty().isEmpty() && charts?.seedSongs.orEmpty().isEmpty()) &&
                    (home?.mixIds.orEmpty().isEmpty() && charts?.mixIds.orEmpty().isEmpty())
                ) {
                    runCatching {
                        fetchBrowseShelves(BROWSE_EXPLORE, cookie = null, isCharts = false)
                    }.getOrNull()
                } else {
                    null
                }

                val seedSongs = buildList {
                    home?.seedSongs?.let(::addAll)
                    charts?.seedSongs?.let(::addAll)
                    explore?.seedSongs?.let(::addAll)
                }.distinctBy { it.sourceRef }

                val mixIds = buildList {
                    home?.mixIds?.let(::addAll)
                    charts?.mixIds?.let(::addAll)
                    explore?.mixIds?.let(::addAll)
                }.distinct()

                val seedVideoId = seedSongs.firstOrNull()?.sourceRef?.takeIf { VIDEO_ID_REGEX.matches(it) }
                if (seedVideoId != null) {
                    val radioTracks = runCatching {
                        fetchMixQueueTracks(
                            mixId = "RDAMVM$seedVideoId",
                            seedVideoId = seedVideoId,
                            cookie = cookie,
                        )
                    }.getOrDefault(emptyList())
                    if (radioTracks.isNotEmpty()) {
                        return@runCatching radioTracks
                    }
                }

                val fallbackMixId = mixIds.firstOrNull()
                if (fallbackMixId != null) {
                    val mixTracks = runCatching {
                        fetchMixQueueTracks(fallbackMixId, seedVideoId = null, cookie = cookie)
                    }.getOrDefault(emptyList())
                    if (mixTracks.isNotEmpty()) {
                        return@runCatching mixTracks
                    }
                }

                if (seedSongs.isNotEmpty()) {
                    return@runCatching seedSongs
                }

                val firstTile = listOfNotNull(
                    home?.tiles?.firstOrNull(),
                    charts?.tiles?.firstOrNull(),
                    explore?.tiles?.firstOrNull(),
                ).firstOrNull()
                if (firstTile != null) {
                    fetchTileTracks(ctx, firstTile).getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }
        }

    /**
     * Searches YouTube Music songs via `WEB_REMIX` `/youtubei/v1/search` using the verified
     * songs filter parameter (`EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D`).
     */
    suspend fun searchTracks(
        @Suppress("UNUSED_PARAMETER") ctx: Context,
        query: String,
        limit: Int = 25,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@runCatching emptyList()
            val safeLimit = limit.coerceIn(1, 50)
            val body = buildWebRemixBody()
                .put("query", trimmed)
                .put("params", SEARCH_PARAMS_SONGS)

            val response = postInnerTubeJson(
                url = SEARCH_URL,
                body = body,
                cookie = null,
                userAgent = WEB_CHROME_UA,
                clientHeaderName = WEB_REMIX_CLIENT_ID,
                clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
                isMusicOrigin = true,
            )

            val rows = collectSearchSongRows(response)
            val tracks = ArrayList<TrackItem>(minOf(rows.size, safeLimit))
            val seenVideoIds = HashSet<String>()
            for (row in rows) {
                val track = parseMusicResponsiveListItem(
                    row = row,
                    fallbackArtist = "",
                    fallbackAlbum = "",
                    fallbackCover = null,
                ) ?: continue
                if (seenVideoIds.add(track.sourceRef)) {
                    tracks.add(track)
                    if (tracks.size >= safeLimit) break
                }
            }
            tracks
        }
    }

    /**
     * Searches YouTube Music community/featured playlists for unified search tiles.
     */
    suspend fun searchPlaylists(
        @Suppress("UNUSED_PARAMETER") ctx: Context,
        query: String,
        limit: Int = 18,
    ): Result<List<PlaylistTile>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@runCatching emptyList()
            val safeLimit = limit.coerceIn(1, 40)
            val body = buildWebRemixBody()
                .put("query", trimmed)
                .put("params", SEARCH_PARAMS_PLAYLISTS)

            val response = postInnerTubeJson(
                url = SEARCH_URL,
                body = body,
                cookie = null,
                userAgent = WEB_CHROME_UA,
                clientHeaderName = WEB_REMIX_CLIENT_ID,
                clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
                isMusicOrigin = true,
            )

            val rows = collectSearchSongRows(response)
            val tiles = ArrayList<PlaylistTile>(minOf(rows.size, safeLimit))
            val seenIds = HashSet<String>()
            for (row in rows) {
                val nav = row.optJSONObject("navigationEndpoint") ?: continue
                val browse = nav.optJSONObject("browseEndpoint") ?: continue
                val browseId = browse.optCleanString("browseId")
                val flexCols = extractFlexColumnTexts(row)
                val title = textOf(flexCols.getOrNull(0))
                if (title.isBlank()) continue
                val subtitle = textOf(flexCols.getOrNull(1)).ifBlank { "YouTube Music 歌单" }
                val cover = pickThumbnailUrl(
                    row.optJSONObject("thumbnail")
                        ?.optJSONObject("musicThumbnailRenderer")
                        ?.optJSONObject("thumbnail")
                        ?.optJSONArray("thumbnails"),
                )
                val tileId = when {
                    browseId.startsWith("VL") && browseId.length >= 4 -> {
                        val plId = browseId.removePrefix("VL")
                        if (LIST_ID_REGEX.matches(plId)) "$TILE_PREFIX_PLAYLIST$plId" else null
                    }
                    browseId.startsWith("MPRE") && LIST_ID_REGEX.matches(browseId) -> {
                        "$TILE_PREFIX_ALBUM$browseId"
                    }
                    else -> null
                } ?: continue

                if (seenIds.add(tileId)) {
                    tiles.add(
                        PlaylistTile(
                            id = tileId,
                            sourceType = MusicSourceType.YOUTUBE_MUSIC,
                            title = title,
                            subtitle = subtitle,
                            coverUrl = cover,
                            trackCount = extractSongCount(subtitle) ?: 0,
                        ),
                    )
                    if (tiles.size >= safeLimit) break
                }
            }
            decorateTiles(tiles)
        }
    }

    /**
     * Resolves a direct plaintext audio stream URL by cascading across InnerTube `/player`
     * clients (`ANDROID_VR` -> `IOS` -> `ANDROID_MUSIC` -> optional authenticated `WEB_REMIX`)
     * without requiring JS signature deciphering.
     */
    suspend fun resolvePlayableAudio(
        ctx: Context,
        videoId: String,
        quality: OnlineAudioQuality = OnlineAudioQuality.EXHIGH,
    ): Result<YtmResolvedAudio> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanVideoId = sanitizeVideoId(videoId)
            require(cleanVideoId != null) { "无效的 YouTube Music 视频 ID: $videoId" }
            val savedCookie = savedCookieOrNull(ctx)

            val profiles = buildPlayerClientCascade(hasAuthCookie = savedCookie != null)
            var lastReason = ""

            for (profile in profiles) {
                val attempt = runCatching {
                    val body = JSONObject()
                        .put("context", JSONObject().put("client", profile.buildClientContext()))
                        .put("videoId", cleanVideoId)
                        .put("contentCheckOk", true)
                        .put("racyCheckOk", true)

                    val json = postInnerTubeJson(
                        url = profile.endpointUrl,
                        body = body,
                        cookie = if (profile.useAccountAuth) savedCookie else null,
                        userAgent = profile.userAgent,
                        clientHeaderName = profile.clientHeaderName,
                        clientHeaderVersion = profile.clientVersion,
                        isMusicOrigin = profile.endpointUrl.startsWith(YTM_ORIGIN),
                    )

                    val playability = json.optJSONObject("playabilityStatus")
                    val status = playability?.optCleanString("status").orEmpty()
                    if (status != "OK") {
                        val reason = playability?.optCleanString("reason").orEmpty()
                        val summary = listOf(status, reason).filter { it.isNotBlank() }.joinToString(": ")
                        lastReason = if (summary.isNotBlank()) "${profile.name}: $summary" else profile.name
                        return@runCatching null
                    }

                    val adaptiveFormats = json.optJSONObject("streamingData")
                        ?.optJSONArray("adaptiveFormats")
                        ?: return@runCatching null
                    val selected = selectBestAudioFormat(adaptiveFormats, quality)
                        ?: return@runCatching null
                    val directUrl = selected.optCleanString("url")
                    if (directUrl.isBlank()) return@runCatching null

                    val rawMime = selected.optCleanString("mimeType").ifBlank {
                        selected.optCleanString("mime_type", "audio/mp4")
                    }
                    val cleanMime = rawMime.substringBefore(';').trim().ifBlank { "audio/mp4" }
                    val bps = formatBitrateBps(selected)
                    YtmResolvedAudio(
                        url = directUrl,
                        headers = mapOf("User-Agent" to profile.userAgent),
                        mimeType = cleanMime,
                        bitrateKbps = ((bps + 500) / 1000).coerceAtLeast(0),
                        itag = selected.optInt("itag", 0),
                    )
                }.getOrNull()

                if (attempt != null) {
                    return@runCatching attempt
                }
            }

            val detail = if (lastReason.isNotBlank()) "（$lastReason）" else ""
            error("未能解析 YouTube Music 音频直链$detail")
        }
    }

    /**
     * Fetches line-synced lyrics (`ANDROID_MUSIC 7.21.50` `timedLyricsData` -> `[mm:ss.SSS]` LRC)
     * with automatic fallback to plain `musicDescriptionShelfRenderer` lyrics text.
     */
    suspend fun fetchLyrics(
        ctx: Context,
        videoId: String,
        durationMs: Long = 0L,
    ): Result<Pair<String, List<LyricLine>>> = withContext(Dispatchers.IO) {
        runCatching {
            val (rawText, isSynced) = fetchRawLyrics(ctx, videoId).getOrThrow()
            if (isSynced) {
                val lines = LyricParser.parse(rawText, formatHint = "LRC", durationMs = durationMs)
                if (lines.isEmpty()) error("YouTube Music 逐行歌词解析为空")
                "YTM LRC" to lines
            } else {
                val lines = buildUntimedLyricLines(rawText, durationMs)
                if (lines.isEmpty()) error("YouTube Music 纯文本歌词为空")
                "YTM 纯文本" to lines
            }
        }
    }

    /**
     * Fetches raw lyric content from YouTube Music (`rawText to isSynced`).
     * Step 1 locates `MUSIC_PAGE_TYPE_TRACK_LYRICS` browseId via `WEB_REMIX` `/next`.
     * Step 2 requests `/browse` as `ANDROID_MUSIC 7.21.50` for timed lyrics (falling back to
     * plain description shelf text on `ANDROID_MUSIC` or `WEB_REMIX`).
     */
    suspend fun fetchRawLyrics(
        @Suppress("UNUSED_PARAMETER") ctx: Context,
        videoId: String,
    ): Result<Pair<String, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanVideoId = sanitizeVideoId(videoId)
            require(cleanVideoId != null) { "无效的 YouTube Music 视频 ID: $videoId" }

            // Step 1: Locate MUSIC_PAGE_TYPE_TRACK_LYRICS browseId via WEB_REMIX /next
            val watchBody = buildWebRemixBody().put("videoId", cleanVideoId)
            val watchJson = postInnerTubeJson(
                url = NEXT_URL,
                body = watchBody,
                cookie = null,
                userAgent = WEB_CHROME_UA,
                clientHeaderName = WEB_REMIX_CLIENT_ID,
                clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
                isMusicOrigin = true,
            )
            val lyricsBrowseId = extractLyricsBrowseId(watchJson)
                ?: error("该曲目在 YouTube Music 暂无歌词")

            // Step 2: Fetch timed lyrics as ANDROID_MUSIC 7.21.50
            val mobileBody = JSONObject()
                .put(
                    "context",
                    JSONObject().put("client", buildAndroidMusicClientContext()),
                )
                .put("browseId", lyricsBrowseId)
            val mobilePage = postInnerTubeJson(
                url = BROWSE_URL,
                body = mobileBody,
                cookie = null,
                userAgent = ANDROID_MUSIC_UA,
                clientHeaderName = ANDROID_MUSIC_CLIENT_ID,
                clientHeaderVersion = ANDROID_MUSIC_CLIENT_VERSION,
                isMusicOrigin = true,
            )

            val timedLrc = parseTimedLyricsToLrc(mobilePage)
            if (!timedLrc.isNullOrBlank()) {
                return@runCatching timedLrc to true
            }

            val mobilePlain = extractPlainLyricsText(mobilePage)
            if (!mobilePlain.isNullOrBlank()) {
                return@runCatching mobilePlain to false
            }

            // Fallback: Query WEB_REMIX /browse for plain musicDescriptionShelfRenderer text
            val webBody = buildWebRemixBody().put("browseId", lyricsBrowseId)
            val webPage = runCatching {
                postInnerTubeJson(
                    url = BROWSE_URL,
                    body = webBody,
                    cookie = null,
                    userAgent = WEB_CHROME_UA,
                    clientHeaderName = WEB_REMIX_CLIENT_ID,
                    clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
                    isMusicOrigin = true,
                )
            }.getOrNull()
            val webPlain = webPage?.let(::extractPlainLyricsText)
            if (!webPlain.isNullOrBlank()) {
                return@runCatching webPlain to false
            }

            error("该曲目在 YouTube Music 暂无可用歌词内容")
        }
    }

    private fun savedCookieOrNull(ctx: Context): String? {
        val sp = prefs(ctx)
        val cookie = sp.getString(KEY_COOKIE, "").orEmpty().trim()
        return if (cookie.isNotBlank() && extractSapisidFromCookie(cookie) != null) cookie else null
    }

    private fun buildPlayerClientCascade(hasAuthCookie: Boolean): List<PlayerClientProfile> {
        val list = mutableListOf(
            PlayerClientProfile(
                name = "ANDROID_VR",
                endpointUrl = WWW_PLAYER_URL,
                clientHeaderName = ANDROID_VR_CLIENT_ID,
                clientVersion = ANDROID_VR_CLIENT_VERSION,
                userAgent = ANDROID_VR_UA,
                useAccountAuth = false,
                buildClientContext = {
                    JSONObject()
                        .put("clientName", "ANDROID_VR")
                        .put("clientVersion", ANDROID_VR_CLIENT_VERSION)
                        .put("deviceMake", "Oculus")
                        .put("deviceModel", "Quest 3")
                        .put("osName", "Android")
                        .put("osVersion", "12L")
                        .put("androidSdkVersion", 32)
                        .put("hl", "en")
                        .put("timeZone", "UTC")
                        .put("utcOffsetMinutes", 0)
                },
            ),
            PlayerClientProfile(
                name = "IOS",
                endpointUrl = WWW_PLAYER_URL,
                clientHeaderName = IOS_CLIENT_ID,
                clientVersion = IOS_CLIENT_VERSION,
                userAgent = IOS_UA,
                useAccountAuth = false,
                buildClientContext = {
                    JSONObject()
                        .put("clientName", "IOS")
                        .put("clientVersion", IOS_CLIENT_VERSION)
                        .put("deviceMake", "Apple")
                        .put("deviceModel", "iPhone16,2")
                        .put("osName", "iPhone")
                        .put("osVersion", "18.1.0.22B83")
                        .put("hl", "en")
                        .put("timeZone", "UTC")
                        .put("utcOffsetMinutes", 0)
                },
            ),
            PlayerClientProfile(
                name = "ANDROID_MUSIC",
                endpointUrl = MUSIC_PLAYER_URL,
                clientHeaderName = ANDROID_MUSIC_CLIENT_ID,
                clientVersion = ANDROID_MUSIC_CLIENT_VERSION,
                userAgent = ANDROID_MUSIC_UA,
                useAccountAuth = false,
                buildClientContext = ::buildAndroidMusicClientContext,
            ),
        )
        if (hasAuthCookie) {
            list.add(
                PlayerClientProfile(
                    name = "WEB_REMIX",
                    endpointUrl = MUSIC_PLAYER_URL,
                    clientHeaderName = WEB_REMIX_CLIENT_ID,
                    clientVersion = WEB_REMIX_CLIENT_VERSION,
                    userAgent = WEB_CHROME_UA,
                    useAccountAuth = true,
                    buildClientContext = ::buildWebRemixClientContext,
                ),
            )
        }
        return list
    }

    private fun fetchLibraryGridTiles(browseId: String, cookie: String): List<PlaylistTile> {
        val body = buildWebRemixBody().put("browseId", browseId)
        val data = postInnerTubeJson(
            url = BROWSE_URL,
            body = body,
            cookie = cookie,
            userAgent = WEB_CHROME_UA,
            clientHeaderName = WEB_REMIX_CLIENT_ID,
            clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
            isMusicOrigin = true,
        )
        if (signedInMarkOf(data) == "0") return emptyList()
        val rows = readGridRows(data)
        val out = ArrayList<PlaylistTile>(rows.size)
        for (row in rows) {
            parseLibraryCollectionRow(row)?.let(out::add)
        }
        return out
    }

    private fun fetchBrowseShelves(
        browseId: String,
        cookie: String?,
        isCharts: Boolean,
    ): ParsedShelves {
        val body = buildWebRemixBody().put("browseId", browseId)
        val data = postInnerTubeJson(
            url = BROWSE_URL,
            body = body,
            cookie = cookie,
            userAgent = WEB_CHROME_UA,
            clientHeaderName = WEB_REMIX_CLIENT_ID,
            clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
            isMusicOrigin = true,
        )
        return parseBrowseShelves(data, isCharts = isCharts)
    }

    private fun parseBrowseShelves(
        data: JSONObject,
        isCharts: Boolean,
    ): ParsedShelves {
        val sectionList = findSectionListRenderer(data)
            ?: return ParsedShelves(emptyList(), emptyList(), emptyList())
        val shelfArray = sectionList.optJSONArray("contents") ?: JSONArray()

        val tiles = mutableListOf<PlaylistTile>()
        val allSeedSongs = mutableListOf<TrackItem>()
        val allMixIds = mutableListOf<String>()

        for (i in 0 until shelfArray.length()) {
            val container = shelfArray.optJSONObject(i) ?: continue
            val carousel = container.optJSONObject("musicCarouselShelfRenderer")
            val shelf = container.optJSONObject("musicShelfRenderer")
            val grid = container.optJSONObject("gridRenderer")

            val (shelfTitle, entries) = when {
                carousel != null -> {
                    val title = textOf(
                        carousel.optJSONObject("header")
                            ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                            ?.optJSONObject("title"),
                    )
                    title to (carousel.optJSONArray("contents") ?: JSONArray())
                }
                shelf != null -> {
                    val title = textOf(shelf.optJSONObject("title"))
                    title to (shelf.optJSONArray("contents") ?: JSONArray())
                }
                grid != null -> {
                    val title = textOf(
                        grid.optJSONObject("header")
                            ?.optJSONObject("gridHeaderRenderer")
                            ?.optJSONObject("title"),
                    )
                    title to (grid.optJSONArray("items") ?: JSONArray())
                }
                else -> continue
            }

            val shelfSongs = mutableListOf<TrackItem>()
            for (j in 0 until entries.length()) {
                val entry = entries.optJSONObject(j) ?: continue
                parseExploreEntry(
                    entry = entry,
                    isCharts = isCharts,
                    outTiles = tiles,
                    outShelfSongs = shelfSongs,
                    outMixIds = allMixIds,
                )
            }

            if (shelfSongs.isNotEmpty()) {
                val uniqueSongs = shelfSongs.distinctBy { it.sourceRef }
                allSeedSongs.addAll(uniqueSongs)
                val cleanTitle = shelfTitle.ifBlank {
                    if (isCharts) "YouTube Music 热门单曲榜" else "YouTube Music 精选单曲"
                }
                val hashInput = "$cleanTitle|${uniqueSongs.joinToString(",") { it.sourceRef }}"
                val firstArtist = uniqueSongs.firstOrNull()?.artist.orEmpty().ifBlank { "YouTube Music" }
                val firstCover = uniqueSongs.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
                tiles.add(
                    PlaylistTile(
                        id = "$TILE_PREFIX_SHELF${shortStableHash(hashInput)}",
                        sourceType = MusicSourceType.YOUTUBE_MUSIC,
                        title = cleanTitle,
                        subtitle = "$firstArtist 等 · ${uniqueSongs.size} 首",
                        coverUrl = firstCover,
                        trackCount = uniqueSongs.size,
                        isToplist = isCharts,
                        preloadedTracks = uniqueSongs,
                    ),
                )
            }
        }

        return ParsedShelves(
            tiles = deduplicateTiles(tiles),
            seedSongs = allSeedSongs.distinctBy { it.sourceRef },
            mixIds = allMixIds.distinct(),
        )
    }

    private fun parseExploreEntry(
        entry: JSONObject,
        isCharts: Boolean,
        outTiles: MutableList<PlaylistTile>,
        outShelfSongs: MutableList<TrackItem>,
        outMixIds: MutableList<String>,
    ) {
        val card = entry.optJSONObject("musicTwoRowItemRenderer")
        val row = entry.optJSONObject("musicResponsiveListItemRenderer")
        if (card == null && row == null) return

        if (row != null) {
            val flexCols = extractFlexColumnTexts(row)
            val titleNode = flexCols.getOrNull(0)
            val title = textOf(titleNode)
            val endpoint = row.optJSONObject("navigationEndpoint")
                ?: firstRunNavigationEndpoint(titleNode)
                ?: extractOverlayPlayEndpoint(row)
            if (title.isBlank() || endpoint == null) return

            val coverUrl = pickThumbnailUrl(
                row.optJSONObject("thumbnail")
                    ?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")
                    ?.optJSONArray("thumbnails"),
            )
            val watchEndpoint = endpoint.optJSONObject("watchEndpoint")
            if (watchEndpoint != null) {
                parseMusicResponsiveListItem(
                    row = row,
                    fallbackArtist = "",
                    fallbackAlbum = "",
                    fallbackCover = coverUrl,
                )?.let(outShelfSongs::add)
                val mixPl = watchEndpoint.optCleanString("playlistId")
                if (mixPl.startsWith("RD") && LIST_ID_REGEX.matches(mixPl)) {
                    outMixIds.add(mixPl)
                }
                return
            }
            val subtitleText = textOf(flexCols.getOrNull(1))
            val artists = extractLinkedArtistNames(flexCols.getOrNull(1))
            classifyCollectionEndpoint(
                endpoint = endpoint,
                title = title,
                subtitle = subtitleText,
                artists = artists,
                coverUrl = coverUrl,
                isCharts = isCharts,
                outTiles = outTiles,
                outMixIds = outMixIds,
            )
            return
        }

        // musicTwoRowItemRenderer
        val cardObj = card ?: return
        val titleNode = cardObj.optJSONObject("title")
        val title = textOf(titleNode)
        val endpoint = cardObj.optJSONObject("navigationEndpoint")
            ?: firstRunNavigationEndpoint(titleNode)
            ?: extractOverlayPlayEndpoint(cardObj)
        if (title.isBlank() || endpoint == null) return

        val coverUrl = pickThumbnailUrl(
            cardObj.optJSONObject("thumbnailRenderer")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails"),
        )
        val subtitleNode = cardObj.optJSONObject("subtitle")
        val subtitleText = textOf(subtitleNode)
        val artists = extractLinkedArtistNames(subtitleNode)

        val watchEndpoint = endpoint.optJSONObject("watchEndpoint")
        if (watchEndpoint != null) {
            val videoId = watchEndpoint.optCleanString("videoId")
            if (VIDEO_ID_REGEX.matches(videoId)) {
                val artistLabel = artists.joinToString(" / ")
                    .ifBlank { extractFallbackArtistFromSubtitle(subtitleText) }
                    .ifBlank { "YouTube Music" }
                val albumName = extractLinkedAlbumName(subtitleNode)
                outShelfSongs.add(
                    TrackItem(
                        id = "ytm_$videoId",
                        title = title,
                        artist = artistLabel,
                        album = albumName,
                        durationMs = 0L,
                        sourceType = MusicSourceType.YOUTUBE_MUSIC,
                        sourceRef = videoId,
                        providerLabel = MusicSourceType.YOUTUBE_MUSIC.shortLabel,
                        coverUrl = coverUrl,
                    ),
                )
            }
            val mixPl = watchEndpoint.optCleanString("playlistId")
            if (mixPl.startsWith("RD") && LIST_ID_REGEX.matches(mixPl)) {
                outMixIds.add(mixPl)
            }
            return
        }

        classifyCollectionEndpoint(
            endpoint = endpoint,
            title = title,
            subtitle = subtitleText,
            artists = artists,
            coverUrl = coverUrl,
            isCharts = isCharts,
            outTiles = outTiles,
            outMixIds = outMixIds,
        )
    }

    private fun classifyCollectionEndpoint(
        endpoint: JSONObject,
        title: String,
        subtitle: String,
        artists: List<String>,
        coverUrl: String?,
        isCharts: Boolean,
        outTiles: MutableList<PlaylistTile>,
        outMixIds: MutableList<String>,
    ) {
        val watchPlaylist = endpoint.optJSONObject("watchPlaylistEndpoint")
        if (watchPlaylist != null) {
            val played = watchPlaylist.optCleanString("playlistId")
            if (!LIST_ID_REGEX.matches(played)) return
            val isMix = played.startsWith("RD")
            if (isMix) outMixIds.add(played)
            val tileId = if (isMix) "$TILE_PREFIX_MIX$played" else "$TILE_PREFIX_PLAYLIST$played"
            val label = subtitle.ifBlank { if (isMix) "YouTube Music 精选电台" else "YouTube Music 歌单" }
            outTiles.add(
                PlaylistTile(
                    id = tileId,
                    sourceType = MusicSourceType.YOUTUBE_MUSIC,
                    title = title,
                    subtitle = label,
                    coverUrl = coverUrl,
                    trackCount = extractSongCount(subtitle) ?: 0,
                    isToplist = isCharts,
                ),
            )
            return
        }

        val browseEndpoint = endpoint.optJSONObject("browseEndpoint") ?: return
        val browseId = browseEndpoint.optCleanString("browseId")
        if (browseId.isBlank()) return
        val pageType = pageTypeOf(endpoint)

        when (pageType) {
            PAGE_TYPE_ALBUM -> {
                if (!browseId.startsWith("MPRE") || !LIST_ID_REGEX.matches(browseId)) return
                val artistJoined = artists.joinToString(" / ")
                val artistText = artistJoined.ifBlank { subtitle.ifBlank { "YouTube Music 专辑" } }
                val year = YEAR_ONLY_REGEX.find(subtitle)?.value.orEmpty()
                outTiles.add(
                    PlaylistTile(
                        id = "$TILE_PREFIX_ALBUM$browseId",
                        sourceType = MusicSourceType.YOUTUBE_MUSIC,
                        title = title,
                        subtitle = artistText,
                        coverUrl = coverUrl,
                        trackCount = extractSongCount(subtitle) ?: 0,
                        isToplist = isCharts,
                        isAlbum = true,
                        albumArtist = artistJoined,
                        releaseYear = year,
                    ),
                )
            }

            PAGE_TYPE_PLAYLIST -> {
                if (!browseId.startsWith("VL") || browseId.length < 4) return
                val playlistId = browseId.removePrefix("VL")
                if (!LIST_ID_REGEX.matches(playlistId)) return
                val label = subtitle.ifBlank {
                    if (playlistId == "LM") "我喜欢的音乐" else "YouTube Music 歌单"
                }
                outTiles.add(
                    PlaylistTile(
                        id = "$TILE_PREFIX_PLAYLIST$playlistId",
                        sourceType = MusicSourceType.YOUTUBE_MUSIC,
                        title = title,
                        subtitle = label,
                        coverUrl = coverUrl,
                        trackCount = extractSongCount(subtitle) ?: 0,
                        isToplist = isCharts,
                    ),
                )
            }

            else -> {
                // Skip artists, mood chips, podcasts, and non-collection browse pages.
            }
        }
    }

    private fun parseLibraryCollectionRow(row: JSONObject): PlaylistTile? {
        val browseId = row.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optCleanString("browseId")
            .orEmpty()
        val title = textOf(row.optJSONObject("title"))
        if (browseId.isBlank() || title.isBlank()) return null

        val coverUrl = pickThumbnailUrl(
            row.optJSONObject("thumbnailRenderer")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails"),
        )
        val subtitleNode = row.optJSONObject("subtitle")
        val subtitleText = textOf(subtitleNode)
        val runs = subtitleNode?.optJSONArray("runs")
        val lastWords = if (runs != null && runs.length() > 0) {
            runs.optJSONObject(runs.length() - 1)?.optCleanString("text").orEmpty()
        } else {
            subtitleText
        }

        if (browseId.startsWith("MPRE") && LIST_ID_REGEX.matches(browseId)) {
            val artists = extractLinkedArtistNames(subtitleNode)
            val year = YEAR_ONLY_REGEX.find(lastWords.trim())?.value
            val desc = buildList {
                if (artists.isNotEmpty()) add(artists.joinToString(" / "))
                if (!year.isNullOrBlank()) add(year)
            }.joinToString(" · ").ifBlank { subtitleText.ifBlank { "已收藏专辑" } }
            return PlaylistTile(
                id = "$TILE_PREFIX_ALBUM$browseId",
                sourceType = MusicSourceType.YOUTUBE_MUSIC,
                title = title,
                subtitle = desc,
                coverUrl = coverUrl,
                isAlbum = true,
                albumArtist = artists.joinToString(" / "),
                releaseYear = year.orEmpty(),
            )
        }

        if (!browseId.startsWith("VL") || browseId.length < 4) return null
        val playlistId = browseId.removePrefix("VL")
        if (!LIST_ID_REGEX.matches(playlistId)) return null
        val count = extractSongCount(lastWords) ?: extractSongCount(subtitleText) ?: 0
        val desc = when {
            playlistId == "LM" && count > 0 -> "我喜欢的音乐 · ${count} 首"
            playlistId == "LM" -> "我喜欢的音乐"
            subtitleText.isNotBlank() -> subtitleText
            count > 0 -> "我的歌单 · ${count} 首"
            else -> "YouTube Music 歌单"
        }
        return PlaylistTile(
            id = "$TILE_PREFIX_PLAYLIST$playlistId",
            sourceType = MusicSourceType.YOUTUBE_MUSIC,
            title = title,
            subtitle = desc,
            coverUrl = coverUrl,
            trackCount = count,
        )
    }

    private fun fetchPlaylistBrowseTracks(
        playlistId: String,
        fallbackCoverUrl: String?,
        cookie: String?,
    ): List<TrackItem> {
        val body = buildWebRemixBody().put("browseId", "VL$playlistId")
        val data = postInnerTubeJson(
            url = BROWSE_URL,
            body = body,
            cookie = cookie,
            userAgent = WEB_CHROME_UA,
            clientHeaderName = WEB_REMIX_CLIENT_ID,
            clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
            isMusicOrigin = true,
        )
        val headerCover = extractHeaderMeta(data).coverUrl ?: fallbackCoverUrl
        val rows = collectPlaylistOrAlbumRows(data)
        val out = ArrayList<TrackItem>(rows.size)
        for (row in rows) {
            parseMusicResponsiveListItem(
                row = row,
                fallbackArtist = "",
                fallbackAlbum = "",
                fallbackCover = headerCover,
            )?.let(out::add)
        }
        return out
    }

    private fun fetchAlbumBrowseTracks(
        albumBrowseId: String,
        fallbackCoverUrl: String?,
        cookie: String?,
    ): List<TrackItem> {
        val body = buildWebRemixBody().put("browseId", albumBrowseId)
        val data = postInnerTubeJson(
            url = BROWSE_URL,
            body = body,
            cookie = cookie,
            userAgent = WEB_CHROME_UA,
            clientHeaderName = WEB_REMIX_CLIENT_ID,
            clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
            isMusicOrigin = true,
        )
        val header = extractHeaderMeta(data)
        val cover = header.coverUrl ?: fallbackCoverUrl
        val rows = collectPlaylistOrAlbumRows(data)
        val out = ArrayList<TrackItem>(rows.size)
        for (row in rows) {
            parseMusicResponsiveListItem(
                row = row,
                fallbackArtist = header.artist,
                fallbackAlbum = header.title,
                fallbackCover = cover,
            )?.let(out::add)
        }
        return out
    }

    private fun fetchMixQueueTracks(
        mixId: String,
        seedVideoId: String?,
        cookie: String?,
    ): List<TrackItem> {
        val body = buildWebRemixBody().put("playlistId", mixId)
        if (!seedVideoId.isNullOrBlank() && VIDEO_ID_REGEX.matches(seedVideoId)) {
            body.put("videoId", seedVideoId)
        }
        val data = postInnerTubeJson(
            url = NEXT_URL,
            body = body,
            cookie = cookie,
            userAgent = WEB_CHROME_UA,
            clientHeaderName = WEB_REMIX_CLIENT_ID,
            clientHeaderVersion = WEB_REMIX_CLIENT_VERSION,
            isMusicOrigin = true,
        )
        val renderers = collectPlaylistPanelVideoRenderers(data)
        val out = ArrayList<TrackItem>(renderers.size)
        val seenIds = HashSet<String>()
        for (renderer in renderers) {
            val track = parsePlaylistPanelVideoRenderer(renderer) ?: continue
            if (seenIds.add(track.sourceRef)) {
                out.add(track)
            }
        }
        return out
    }

    private fun parseMusicResponsiveListItem(
        row: JSONObject,
        fallbackArtist: String,
        fallbackAlbum: String,
        fallbackCover: String?,
    ): TrackItem? {
        val flexCols = extractFlexColumnTexts(row)
        val titleNode = flexCols.getOrNull(0)
        val videoId = extractVideoIdFromListItem(row, titleNode) ?: return null
        val title = textOf(titleNode)
        if (title.isBlank()) return null

        val linkedArtists = mutableListOf<String>()
        var linkedAlbum = ""
        var durationMs = 0L

        // Check fixedColumns first for duration
        val fixedColumns = row.optJSONArray("fixedColumns")
        if (fixedColumns != null) {
            for (i in 0 until fixedColumns.length()) {
                val textObj = fixedColumns.optJSONObject(i)
                    ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
                    ?.optJSONObject("text")
                val candidateMs = parseDurationMs(textOf(textObj))
                if (candidateMs > 0L) {
                    durationMs = candidateMs
                    break
                }
            }
        }

        // Scan flexColumns[1..] for linked artists, album, and inline duration
        for (colIdx in 1 until flexCols.size) {
            val colObj = flexCols[colIdx] ?: continue
            val runs = colObj.optJSONArray("runs") ?: continue
            for (r in 0 until runs.length()) {
                val run = runs.optJSONObject(r) ?: continue
                val runText = run.optCleanString("text")
                if (runText.isBlank() || runText == "•" || runText == "·") continue

                val nav = run.optJSONObject("navigationEndpoint")
                val browseId = nav?.optJSONObject("browseEndpoint")?.optCleanString("browseId").orEmpty()
                val pageType = if (nav != null) pageTypeOf(nav) else ""

                when {
                    pageType == PAGE_TYPE_ARTIST || ARTIST_ID_REGEX.matches(browseId) -> {
                        if (runText !in linkedArtists) linkedArtists.add(runText)
                    }
                    pageType == PAGE_TYPE_ALBUM || browseId.startsWith("MPRE") -> {
                        if (linkedAlbum.isBlank()) linkedAlbum = runText
                    }
                    durationMs <= 0L -> {
                        val ms = parseDurationMs(runText)
                        if (ms > 0L) durationMs = ms
                    }
                }
            }
        }

        val artist = if (linkedArtists.isNotEmpty()) {
            linkedArtists.joinToString(" / ")
        } else {
            val fromCol1 = extractFallbackArtistFromSubtitle(
                subtitle = textOf(flexCols.getOrNull(1)),
                excludeAlbum = linkedAlbum,
            )
            fromCol1.ifBlank { fallbackArtist }.ifBlank { "YouTube Music" }
        }

        val album = when {
            linkedAlbum.isNotBlank() -> linkedAlbum
            flexCols.size >= 3 -> {
                val col2Text = textOf(flexCols.getOrNull(2))
                if (col2Text.isNotBlank() && parseDurationMs(col2Text) == 0L && !isPlayCountToken(col2Text)) {
                    col2Text
                } else {
                    fallbackAlbum
                }
            }
            else -> fallbackAlbum
        }

        val coverUrl = pickThumbnailUrl(
            row.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails"),
        ) ?: fallbackCover

        return TrackItem(
            id = "ytm_$videoId",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs.coerceAtLeast(0L),
            sourceType = MusicSourceType.YOUTUBE_MUSIC,
            sourceRef = videoId,
            providerLabel = MusicSourceType.YOUTUBE_MUSIC.shortLabel,
            coverUrl = coverUrl,
        )
    }

    private fun parsePlaylistPanelVideoRenderer(renderer: JSONObject): TrackItem? {
        val videoId = renderer.optCleanString("videoId")
        if (!VIDEO_ID_REGEX.matches(videoId)) return null
        val title = textOf(renderer.optJSONObject("title"))
        if (title.isBlank()) return null

        val byline = renderer.optJSONObject("longBylineText")
            ?: renderer.optJSONObject("shortBylineText")
        val linkedArtists = extractLinkedArtistNames(byline)
        val linkedAlbum = extractLinkedAlbumName(byline)
        val bylineText = textOf(byline)

        val artist = if (linkedArtists.isNotEmpty()) {
            linkedArtists.joinToString(" / ")
        } else {
            extractFallbackArtistFromSubtitle(bylineText, excludeAlbum = linkedAlbum)
                .ifBlank { "YouTube Music" }
        }

        val durationMs = parseDurationMs(textOf(renderer.optJSONObject("lengthText")))
        val coverUrl = pickThumbnailUrl(
            renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails"),
        )

        return TrackItem(
            id = "ytm_$videoId",
            title = title,
            artist = artist,
            album = linkedAlbum,
            durationMs = durationMs,
            sourceType = MusicSourceType.YOUTUBE_MUSIC,
            sourceRef = videoId,
            providerLabel = MusicSourceType.YOUTUBE_MUSIC.shortLabel,
            coverUrl = coverUrl,
        )
    }

    private fun extractHeaderMeta(data: JSONObject): AlbumHeaderMeta {
        val headerObj = findFirstObjectByKeys(
            node = data,
            keys = setOf(
                "musicResponsiveHeaderRenderer",
                "musicDetailHeaderRenderer",
                "musicEditablePlaylistDetailHeaderRenderer",
            ),
        ) ?: return AlbumHeaderMeta("", "", null)

        val resolved = headerObj.optJSONObject("header")
            ?.optJSONObject("musicResponsiveHeaderRenderer")
            ?: headerObj.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")
            ?: headerObj

        val title = textOf(resolved.optJSONObject("title"))
        val coverUrl = pickThumbnailUrl(
            resolved.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
                ?: resolved.optJSONObject("thumbnail")
                    ?.optJSONObject("croppedSquareThumbnailRenderer")
                    ?.optJSONObject("thumbnail")
                    ?.optJSONArray("thumbnails"),
        )
        val strapline = resolved.optJSONObject("straplineTextOne")
        val subtitle = resolved.optJSONObject("subtitle")
        val linkedArtists = extractLinkedArtistNames(strapline)
            .ifEmpty { extractLinkedArtistNames(subtitle) }
        val artist = if (linkedArtists.isNotEmpty()) {
            linkedArtists.joinToString(" / ")
        } else {
            textOf(strapline).ifBlank { extractFallbackArtistFromSubtitle(textOf(subtitle)) }
        }
        return AlbumHeaderMeta(title = title, artist = artist, coverUrl = coverUrl)
    }

    private fun postInnerTubeJson(
        url: String,
        body: JSONObject,
        cookie: String?,
        userAgent: String,
        clientHeaderName: String,
        clientHeaderVersion: String,
        isMusicOrigin: Boolean,
    ): JSONObject {
        val origin = if (isMusicOrigin) YTM_ORIGIN else YT_ORIGIN
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Content-Type", "application/json; charset=UTF-8")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            .header("X-YouTube-Client-Name", clientHeaderName)
            .header("X-YouTube-Client-Version", clientHeaderVersion)
            .header("Origin", origin)
            .header("X-Origin", origin)
            .header("Referer", "$origin/")

        val accountSapisid = if (!cookie.isNullOrBlank() &&
            (url.startsWith(YTM_ORIGIN) || url.startsWith(YT_ORIGIN))
        ) {
            extractSapisidFromCookie(cookie)
        } else {
            null
        }
        val hasAccountHeaders = !accountSapisid.isNullOrBlank() && !cookie.isNullOrBlank()
        if (hasAccountHeaders) {
            reqBuilder.header("Authorization", computeSapisidHash(sapisid = accountSapisid!!, origin = origin))
            reqBuilder.header("X-Goog-AuthUser", "0")
            reqBuilder.header("Cookie", cookie!!)
        }

        val req = reqBuilder
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val activeClient = if (hasAccountHeaders) noRedirectHttp else http
        activeClient.newCall(req).execute().use { resp ->
            val respText = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("YouTube Music InnerTube HTTP ${resp.code}")
            }
            if (respText.isBlank()) {
                error("YouTube Music InnerTube 返回空响应")
            }
            return JSONObject(respText)
        }
    }

    companion object {
        private const val PREFS_NAME = "folia_ytm_session"
        private const val KEY_COOKIE = "cookie"
        private const val KEY_USER_ID = "userId"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_AVATAR_URL = "avatarUrl"
        private const val DEFAULT_USER_NICKNAME = "YouTube Music 用户"

        internal const val YTM_ORIGIN = "https://music.youtube.com"
        private const val YT_ORIGIN = "https://www.youtube.com"

        private const val ACCOUNTS_LIST_URL = "$YTM_ORIGIN/youtubei/v1/account/accounts_list?prettyPrint=false"
        private const val BROWSE_URL = "$YTM_ORIGIN/youtubei/v1/browse?prettyPrint=false"
        private const val NEXT_URL = "$YTM_ORIGIN/youtubei/v1/next?prettyPrint=false"
        private const val SEARCH_URL = "$YTM_ORIGIN/youtubei/v1/search?prettyPrint=false"
        private const val MUSIC_PLAYER_URL = "$YTM_ORIGIN/youtubei/v1/player?prettyPrint=false"
        private const val WWW_PLAYER_URL = "$YT_ORIGIN/youtubei/v1/player?prettyPrint=false"

        private const val BROWSE_HOME = "FEmusic_home"
        private const val BROWSE_EXPLORE = "FEmusic_explore"
        private const val BROWSE_CHARTS = "FEmusic_charts"
        private const val BROWSE_LIKED_PLAYLISTS = "FEmusic_liked_playlists"
        private const val BROWSE_LIKED_ALBUMS = "FEmusic_liked_albums"

        private const val SEARCH_PARAMS_SONGS = "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D"
        private const val SEARCH_PARAMS_PLAYLISTS = "EgeKAQQoAEABagoQAxAEEAkQChAF"

        private const val WEB_REMIX_CLIENT_ID = "67"
        private const val WEB_REMIX_CLIENT_VERSION = "1.20250512.01.00"
        private const val WEB_CHROME_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36"

        private const val ANDROID_VR_CLIENT_ID = "28"
        private const val ANDROID_VR_CLIENT_VERSION = "1.60.19"
        private const val ANDROID_VR_UA =
            "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

        private const val IOS_CLIENT_ID = "5"
        private const val IOS_CLIENT_VERSION = "19.45.4"
        private const val IOS_UA =
            "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)"

        private const val ANDROID_MUSIC_CLIENT_ID = "21"
        private const val ANDROID_MUSIC_CLIENT_VERSION = "7.21.50"
        private const val ANDROID_MUSIC_UA =
            "com.google.android.apps.youtube.music/7.21.50 (Linux; U; Android 14; en_US; Pixel 8 Build/AP2A.240805.005) gzip"

        private const val PAGE_TYPE_ALBUM = "MUSIC_PAGE_TYPE_ALBUM"
        private const val PAGE_TYPE_PLAYLIST = "MUSIC_PAGE_TYPE_PLAYLIST"
        private const val PAGE_TYPE_ARTIST = "MUSIC_PAGE_TYPE_ARTIST"
        private const val PAGE_TYPE_TRACK_LYRICS = "MUSIC_PAGE_TYPE_TRACK_LYRICS"
        private const val VIDEO_TYPE_SONG_ATV = "MUSIC_VIDEO_TYPE_ATV"

        private const val TILE_PREFIX_PLAYLIST = "ytm_pl_"
        private const val TILE_PREFIX_ALBUM = "ytm_al_"
        private const val TILE_PREFIX_MIX = "ytm_mix_"
        private const val TILE_PREFIX_SHELF = "ytm_shelf_"

        private const val STANDARD_FLOOR_BPS = 40_000
        private const val WEBM_UPGRADE_MIN_RATIO = 1.5
        private const val WEBM_UPGRADE_MIN_DELTA_BPS = 48_000

        private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
        private val VIDEO_ID_REGEX = Regex("""^[\w-]{11}$""")
        private val LIST_ID_REGEX = Regex("""^[\w-]{2,128}$""")
        private val ARTIST_ID_REGEX = Regex("""^UC[\w-]{10,62}$""")
        private val SQUARE_COVER_SIZE_REGEX = Regex("""=w(\d+)-h(\d+)(-[^=/]*)?$""")
        private val DURATION_CLOCK_REGEX = Regex("""^(\d+):(\d{2})(?::(\d{2}))?$""")
        private val LETTER_OR_DIGIT_REGEX = Regex("""[\p{L}\p{N}]""")
        private val SONG_COUNT_REGEX = Regex(
            """(?<!\d[., \u00A0\u202F]?)(\d+(?:[., \u00A0\u202F]\d{3})*)\s*(?:首歌曲|首曲目|(?:songs?|videos?|tracks?|lagu)\b)""",
            RegexOption.IGNORE_CASE,
        )
        private val YEAR_ONLY_REGEX = Regex("""^(19|20)\d{2}$""")
        private val PLAY_COUNT_REGEX = Regex(
            """(?i)(\d[\d.,]*\s*[kmb万亿]?\s*(plays?|views?|listeners?|次播放|次观看|播放)|^\d{4}$)""",
        )
        private val GENERIC_SUBTITLE_TOKENS = setOf(
            "song", "video", "single", "ep", "album", "playlist",
            "歌曲", "视频", "单曲", "专辑", "播放列表", "歌单",
        )

        private val ACCENT_COLORS = longArrayOf(
            0xFFFF4E45L,
            0xFFFB7185L,
            0xFFFBBF24L,
            0xFF38BDF8L,
            0xFFA78BFAL,
            0xFF34D399L,
        )

        private fun defaultHttpClient(): OkHttpClient = FoliaHttpClients.newClient(
            connectTimeoutSec = 10L,
            readTimeoutSec = 18L,
            writeTimeoutSec = 15L,
        )

        private fun buildWebRemixClientContext(): JSONObject = JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", WEB_REMIX_CLIENT_VERSION)
            .put("hl", "zh-CN")

        private fun buildAndroidMusicClientContext(): JSONObject = JSONObject()
            .put("clientName", "ANDROID_MUSIC")
            .put("clientVersion", ANDROID_MUSIC_CLIENT_VERSION)
            .put("osName", "Android")
            .put("osVersion", "14")
            .put("androidSdkVersion", 34)
            .put("hl", "zh-CN")

        private fun buildWebRemixBody(): JSONObject = JSONObject()
            .put("context", JSONObject().put("client", buildWebRemixClientContext()))

        /**
         * Computes the Google `Authorization` header value:
         * `SAPISIDHASH <epochSec>_<sha1Hex("$epochSec $sapisid $origin")>`.
         */
        internal fun computeSapisidHash(
            sapisid: String,
            epochSec: Long = System.currentTimeMillis() / 1000L,
            origin: String = YTM_ORIGIN,
        ): String {
            val digest = FoliaHashUtils.sha1Hex("$epochSec $sapisid $origin")
            return "SAPISIDHASH ${epochSec}_$digest"
        }

        /**
         * Extracts `SAPISID` (or fallback `__Secure-3PAPISID` / `__Secure-1PAPISID`) from a
         * raw semicolon/newline-delimited Cookie header string.
         */
        internal fun extractSapisidFromCookie(rawCookie: String): String? {
            if (rawCookie.isBlank()) return null
            val cookies = FoliaCookieUtils.parseCookieMap(rawCookie)
            val preferredKeys = listOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")
            for (key in preferredKeys) {
                FoliaCookieUtils.extractCookieValue(cookies, key, ignoreCase = false)?.let { return it }
            }
            for (key in preferredKeys) {
                FoliaCookieUtils.extractCookieValue(cookies, key, ignoreCase = true)?.let { return it }
            }
            return null
        }

        /**
         * Upgrades low-resolution square Google/YouTube Music thumbnails (`=w60-h60`, `=w120-h120`,
         * etc.) to `=w544-h544` while preserving aspect ratio on wide video stills (`=w800-h450`).
         */
        internal fun upgradeYtmSquareCover(url: String, targetSize: Int = 544): String {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return ""
            val https = when {
                trimmed.startsWith("//") -> "https:$trimmed"
                trimmed.startsWith("http://", ignoreCase = true) -> "https://${trimmed.substring(7)}"
                else -> trimmed
            }
            val safeTarget = targetSize.coerceAtLeast(64)
            return SQUARE_COVER_SIZE_REGEX.replace(https) { match ->
                val width = match.groupValues[1].toIntOrNull() ?: return@replace match.value
                val height = match.groupValues[2].toIntOrNull() ?: return@replace match.value
                val rest = match.groupValues[3]
                if (width == height && width < safeTarget) {
                    "=w$safeTarget-h$safeTarget$rest"
                } else {
                    match.value
                }
            }
        }

        /**
         * Parses `m:ss`, `mm:ss`, or `h:mm:ss` duration labels into milliseconds.
         * Returns `0L` for invalid or non-duration strings (e.g., years or view counts).
         */
        internal fun parseDurationMs(text: String?): Long {
            val trimmed = text?.trim().orEmpty()
            if (trimmed.isEmpty()) return 0L
            val match = DURATION_CLOCK_REGEX.matchEntire(trimmed) ?: return 0L
            val part1 = match.groupValues[1].toLongOrNull() ?: return 0L
            val part2 = match.groupValues[2].toLongOrNull() ?: return 0L
            val part3Str = match.groupValues[3]
            return if (part3Str.isEmpty()) {
                if (part2 >= 60L) return 0L
                (part1 * 60L + part2) * 1000L
            } else {
                val part3 = part3Str.toLongOrNull() ?: return 0L
                if (part2 >= 60L || part3 >= 60L) return 0L
                (part1 * 3600L + part2 * 60L + part3) * 1000L
            }
        }

        /**
         * Parses `ANDROID_MUSIC` `timedLyricsData` JSON into `[mm:ss.SSS]<text>` LRC lines,
         * matching `catalog.cjs:lrcFromLyricsPage` (skips symbol-only `♪` interlude markers).
         */
        internal fun parseTimedLyricsToLrc(pageJson: JSONObject): String? {
            val timedArray = pageJson.optJSONObject("contents")
                ?.optJSONObject("elementRenderer")
                ?.optJSONObject("newElement")
                ?.optJSONObject("type")
                ?.optJSONObject("componentType")
                ?.optJSONObject("model")
                ?.optJSONObject("timedLyricsModel")
                ?.optJSONObject("lyricsData")
                ?.optJSONArray("timedLyricsData")
                ?: findFirstArrayByKey(pageJson, "timedLyricsData")
                ?: return null

            val lines = ArrayList<String>(timedArray.length())
            for (i in 0 until timedArray.length()) {
                val entry = timedArray.optJSONObject(i) ?: continue
                val text = entry.optCleanString("lyricLine")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (!LETTER_OR_DIGIT_REGEX.containsMatchIn(text)) continue
                val startMs = parseNonNegativeMs(entry.optJSONObject("cueRange"), "startTimeMilliseconds")
                    ?: continue
                lines.add("${formatLrcTimestamp(startMs)}$text")
            }
            return if (lines.isNotEmpty()) lines.joinToString("\n") else null
        }

        /**
         * Selects the best direct-URL audio-only format from InnerTube `streamingData.adaptiveFormats`:
         * - Filters `mimeType` starting with `audio/` and non-empty direct `url`.
         * - Excludes dubbed and DRC (`isDrc`) variants whenever original tracks exist.
         * - `STANDARD`: prefers `itag 139` / `250`, else lowest bitrate >= 40 kbps.
         * - `EXHIGH` / `LOSSLESS`: prefers highest-bitrate `audio/mp4` (`141`, `140`) for reliable
         *   Android `MediaPlayer` playback/seeking, falling back to `audio/webm` (`774`, `251`, `250`)
         *   when `audio/mp4` is absent or has substantially lower bitrate.
         */
        internal fun selectBestAudioFormat(
            adaptiveFormats: JSONArray,
            quality: OnlineAudioQuality = OnlineAudioQuality.EXHIGH,
        ): JSONObject? {
            val audioCandidates = ArrayList<JSONObject>(adaptiveFormats.length())
            for (i in 0 until adaptiveFormats.length()) {
                val fmt = adaptiveFormats.optJSONObject(i) ?: continue
                val mime = formatMimeType(fmt)
                if (!mime.startsWith("audio/")) continue
                val directUrl = fmt.optCleanString("url")
                if (directUrl.isBlank()) continue
                if (!directUrl.startsWith("https://", ignoreCase = true) &&
                    !directUrl.startsWith("http://", ignoreCase = true)
                ) {
                    continue
                }
                audioCandidates.add(fmt)
            }
            if (audioCandidates.isEmpty()) return null

            val original = audioCandidates.filter { !isDrcFormat(it) && !isDubbedFormat(it) }
            val pool = if (original.isNotEmpty()) original else audioCandidates

            if (quality == OnlineAudioQuality.STANDARD) {
                pool.firstOrNull { it.optInt("itag", -1) == 139 }?.let { return it }
                pool.firstOrNull { it.optInt("itag", -1) == 250 }?.let { return it }

                val audible = pool.filter { formatBitrateBps(it) >= STANDARD_FLOOR_BPS }
                val targetPool = if (audible.isNotEmpty()) audible else pool
                return targetPool.minWithOrNull(
                    compareBy<JSONObject> { formatBitrateBps(it) }
                        .thenBy { if (formatMimeType(it).startsWith("audio/mp4")) 0 else 1 },
                )
            }

            val mp4Formats = pool.filter { formatMimeType(it).startsWith("audio/mp4") }
            val webmFormats = pool.filter { formatMimeType(it).startsWith("audio/webm") }

            val bestMp4 = mp4Formats.maxWithOrNull(
                compareBy<JSONObject> { formatBitrateBps(it) }
                    .thenBy { mp4ItagRank(it.optInt("itag", 0)) },
            )
            val bestWebm = webmFormats.maxWithOrNull(
                compareBy<JSONObject> { formatBitrateBps(it) }
                    .thenBy { webmItagRank(it.optInt("itag", 0)) },
            )

            if (bestMp4 == null) {
                return bestWebm ?: pool.maxByOrNull(::formatBitrateBps)
            }
            if (bestWebm == null) {
                return bestMp4
            }

            val mp4Bps = formatBitrateBps(bestMp4)
            val webmBps = formatBitrateBps(bestWebm)
            val mp4MuchLower = mp4Bps <= 0 ||
                (webmBps > mp4Bps * WEBM_UPGRADE_MIN_RATIO && webmBps - mp4Bps >= WEBM_UPGRADE_MIN_DELTA_BPS)

            return if (mp4MuchLower) bestWebm else bestMp4
        }

        /**
         * Reads the `GFEEDBACK` `logged_in` tracking marker (`"1"` signed in, `"0"` guest)
         * matching `webPages.cjs:signedInMarkOf`.
         */
        internal fun signedInMarkOf(data: JSONObject): String? {
            val services = data.optJSONObject("responseContext")
                ?.optJSONArray("serviceTrackingParams")
                ?: return null
            for (i in 0 until services.length()) {
                val service = services.optJSONObject(i) ?: continue
                if (service.optCleanString("service") != "GFEEDBACK") continue
                val params = service.optJSONArray("params") ?: continue
                for (j in 0 until params.length()) {
                    val param = params.optJSONObject(j) ?: continue
                    if (param.optCleanString("key") == "logged_in") {
                        return param.optCleanString("value").ifBlank { null }
                    }
                }
            }
            return null
        }

        /**
         * Parses active Google account metadata from `/account/accounts_list`, matching
         * `webPages.cjs:accountFromList` and `session.cjs:publicAccountId`.
         */
        internal fun parseAccountFromList(data: JSONObject): OnlineAccountSession? {
            val accounts = mutableListOf<JSONObject>()
            val actions = data.optJSONArray("actions") ?: JSONArray()
            for (a in 0 until actions.length()) {
                val sections = actions.optJSONObject(a)
                    ?.optJSONObject("getMultiPageMenuAction")
                    ?.optJSONObject("menu")
                    ?.optJSONObject("multiPageMenuRenderer")
                    ?.optJSONArray("sections")
                    ?: continue
                for (s in 0 until sections.length()) {
                    val groups = sections.optJSONObject(s)
                        ?.optJSONObject("accountSectionListRenderer")
                        ?.optJSONArray("contents")
                        ?: continue
                    for (g in 0 until groups.length()) {
                        val entries = groups.optJSONObject(g)
                            ?.optJSONObject("accountItemSectionRenderer")
                            ?.optJSONArray("contents")
                            ?: continue
                        for (e in 0 until entries.length()) {
                            entries.optJSONObject(e)?.optJSONObject("accountItem")?.let(accounts::add)
                        }
                    }
                }
            }
            if (accounts.isEmpty()) return null
            val selected = accounts.firstOrNull { it.optBoolean("isSelected", false) } ?: accounts.first()
            val nickname = textOf(selected.optJSONObject("accountName"))
            if (nickname.isBlank()) return null

            var gaiaId = ""
            val tokens = selected.optJSONObject("serviceEndpoint")
                ?.optJSONObject("selectActiveIdentityEndpoint")
                ?.optJSONArray("supportedTokens")
            if (tokens != null) {
                for (t in 0 until tokens.length()) {
                    val candidate = tokens.optJSONObject(t)
                        ?.optJSONObject("accountStateToken")
                        ?.optCleanString("obfuscatedGaiaId")
                        .orEmpty()
                    if (candidate.isNotBlank()) {
                        gaiaId = candidate
                        break
                    }
                }
            }
            val idSeed = gaiaId.ifBlank { textOf(selected.optJSONObject("channelHandle")).ifBlank { nickname } }
            val publicId = FoliaHashUtils.sha256Hex("folia-ytm:$idSeed").take(24)

            val avatarThumbs = selected.optJSONObject("accountPhoto")?.optJSONArray("thumbnails")
            val avatarUrl = if (avatarThumbs != null && avatarThumbs.length() > 0) {
                avatarThumbs.optJSONObject(avatarThumbs.length() - 1)
                    ?.optCleanString("url")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { upgradeYtmSquareCover(it, targetSize = 256) }
            } else {
                null
            }

            return OnlineAccountSession(
                platform = QrLoginPlatform.YOUTUBE_MUSIC,
                loggedIn = true,
                userId = publicId,
                nickname = nickname,
                avatarUrl = avatarUrl,
            )
        }

        /**
         * Extracts the `MUSIC_PAGE_TYPE_TRACK_LYRICS` browseId from `/next` watch response,
         * matching `catalog.cjs:lyricsBrowseId`.
         */
        internal fun extractLyricsBrowseId(watchPage: JSONObject): String? {
            val tabs = watchPage.optJSONObject("contents")
                ?.optJSONObject("singleColumnMusicWatchNextResultsRenderer")
                ?.optJSONObject("tabbedRenderer")
                ?.optJSONObject("watchNextTabbedResultsRenderer")
                ?.optJSONArray("tabs")
                ?: return null

            for (i in 0 until tabs.length()) {
                val tabRenderer = tabs.optJSONObject(i)?.optJSONObject("tabRenderer") ?: continue
                if (tabRenderer.optBoolean("unselectable", false)) continue
                val endpoint = tabRenderer.optJSONObject("endpoint") ?: continue
                if (pageTypeOf(endpoint) == PAGE_TYPE_TRACK_LYRICS) {
                    val browseId = endpoint.optJSONObject("browseEndpoint")?.optCleanString("browseId").orEmpty()
                    if (browseId.isNotBlank()) return browseId
                }
            }
            return null
        }

        /**
         * Extracts plain untimed lyrics text from `musicDescriptionShelfRenderer.description`.
         */
        internal fun extractPlainLyricsText(pageJson: JSONObject): String? {
            val shelf = findFirstObjectByKeys(pageJson, setOf("musicDescriptionShelfRenderer")) ?: return null
            val raw = textOf(shelf.optJSONObject("description"), preserveNewlines = true).trim()
            return raw.takeIf { it.isNotBlank() && LETTER_OR_DIGIT_REGEX.containsMatchIn(it) }
        }

        private fun sanitizeVideoId(raw: String): String? {
            val trimmed = raw.trim().removePrefix("ytm_")
            return trimmed.takeIf { VIDEO_ID_REGEX.matches(it) }
        }

        private fun isValidHeaderValue(value: String): Boolean =
            value.all { ch -> ch.code in 0x20..0x7E }

        private fun formatLrcTimestamp(ms: Long): String {
            val safe = ms.coerceAtLeast(0L)
            val minutes = safe / 60_000L
            val seconds = (safe % 60_000L) / 1000L
            val millis = safe % 1000L
            return String.format(Locale.US, "[%02d:%02d.%03d]", minutes, seconds, millis)
        }

        private fun parseNonNegativeMs(obj: JSONObject?, key: String): Long? {
            if (obj == null || !obj.has(key) || obj.isNull(key)) return null
            val raw = obj.opt(key) ?: return null
            val numeric = when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.trim().toDoubleOrNull()
                else -> null
            } ?: return null
            if (!numeric.isFinite() || numeric < 0.0) return null
            return numeric.toLong()
        }

        private fun formatMimeType(fmt: JSONObject): String {
            val raw = fmt.optCleanString("mimeType").ifBlank { fmt.optCleanString("mime_type") }
            return raw.lowercase(Locale.US)
        }

        private fun formatBitrateBps(fmt: JSONObject): Int {
            val avg = fmt.optInt("averageBitrate", 0)
            if (avg > 0) return avg
            val bit = fmt.optInt("bitrate", 0)
            if (bit > 0) return bit
            val snakeAvg = fmt.optInt("average_bitrate", 0)
            return if (snakeAvg > 0) snakeAvg else 0
        }

        private fun isDrcFormat(fmt: JSONObject): Boolean =
            fmt.optBoolean("isDrc", false) || fmt.optBoolean("is_drc", false)

        private fun isDubbedFormat(fmt: JSONObject): Boolean {
            if (fmt.optBoolean("isDubbed", false) ||
                fmt.optBoolean("isAutoDubbed", false) ||
                fmt.optBoolean("is_dubbed", false) ||
                fmt.optBoolean("is_auto_dubbed", false)
            ) {
                return true
            }
            val track = fmt.optJSONObject("audioTrack") ?: fmt.optJSONObject("audio_track") ?: return false
            if (track.has("audioIsDefault") && !track.optBoolean("audioIsDefault", true)) return true
            if (track.has("audio_is_default") && !track.optBoolean("audio_is_default", true)) return true
            if (track.optBoolean("isAutoDubbed", false)) return true
            val displayName = track.optCleanString("displayName").ifBlank { track.optCleanString("display_name") }
            return displayName.contains("dubbed", ignoreCase = true)
        }

        private fun mp4ItagRank(itag: Int): Int = when (itag) {
            141 -> 3
            140 -> 2
            139 -> 1
            else -> 0
        }

        private fun webmItagRank(itag: Int): Int = when (itag) {
            774 -> 4
            251 -> 3
            250 -> 2
            249 -> 1
            else -> 0
        }

        private fun buildUntimedLyricLines(plainText: String, durationMs: Long): List<LyricLine> {
            val rawLines = plainText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && LETTER_OR_DIGIT_REGEX.containsMatchIn(it) }
                .toList()
            if (rawLines.isEmpty()) return emptyList()
            val totalDuration = if (durationMs > 10_000L) durationMs else rawLines.size * 3_500L
            val stepMs = max(1_800L, totalDuration / rawLines.size.coerceAtLeast(1))
            return rawLines.mapIndexed { idx, lineText ->
                val startMs = idx * stepMs
                val endMs = startMs + stepMs
                LyricLine(
                    index = idx,
                    startMs = startMs,
                    endMs = endMs,
                    text = lineText,
                    syllables = listOf(LyricSyllable(lineText, startMs, endMs)),
                    isSyntheticSyllables = true,
                )
            }
        }

        private fun textOf(node: JSONObject?, preserveNewlines: Boolean = false): String {
            if (node == null) return ""
            val simple = node.optCleanString("simpleText")
            if (simple.isNotEmpty()) return simple
            val runs = node.optJSONArray("runs") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until runs.length()) {
                val runObj = runs.optJSONObject(i) ?: continue
                if (!runObj.has("text") || runObj.isNull("text")) continue
                val piece = runObj.optString("text", "")
                if (piece.isNotEmpty()) sb.append(piece)
            }
            val joined = sb.toString()
            return if (preserveNewlines) joined.trim() else joined.replace(Regex("\\s+"), " ").trim()
        }

        private fun pageTypeOf(endpoint: JSONObject): String =
            endpoint.optJSONObject("browseEndpoint")
                ?.optJSONObject("browseEndpointContextSupportedConfigs")
                ?.optJSONObject("browseEndpointContextMusicConfig")
                ?.optCleanString("pageType")
                .orEmpty()

        private fun watchVideoTypeOf(watchEndpoint: JSONObject?): String =
            watchEndpoint?.optJSONObject("watchEndpointMusicSupportedConfigs")
                ?.optJSONObject("watchEndpointMusicConfig")
                ?.optCleanString("musicVideoType")
                .orEmpty()

        private fun pickThumbnailUrl(thumbnails: JSONArray?, maxWidth: Int = 1200): String? {
            if (thumbnails == null || thumbnails.length() == 0) return null
            val list = ArrayList<Pair<Int, String>>(thumbnails.length())
            for (i in 0 until thumbnails.length()) {
                val obj = thumbnails.optJSONObject(i) ?: continue
                val url = obj.optCleanString("url")
                if (url.isBlank()) continue
                val width = obj.optInt("width", 0)
                list.add(width to url)
            }
            if (list.isEmpty()) return null
            list.sortBy { it.first }
            val chosen = list.lastOrNull { it.first <= maxWidth } ?: list.first()
            return upgradeYtmSquareCover(chosen.second).ifBlank { null }
        }

        private fun extractFlexColumnTexts(row: JSONObject): List<JSONObject?> {
            val cols = row.optJSONArray("flexColumns") ?: return emptyList()
            val out = ArrayList<JSONObject?>(cols.length())
            for (i in 0 until cols.length()) {
                val textObj = cols.optJSONObject(i)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                out.add(textObj)
            }
            return out
        }

        private fun firstRunNavigationEndpoint(textObj: JSONObject?): JSONObject? {
            val runs = textObj?.optJSONArray("runs") ?: return null
            for (i in 0 until runs.length()) {
                val nav = runs.optJSONObject(i)?.optJSONObject("navigationEndpoint")
                if (nav != null) return nav
            }
            return null
        }

        private fun extractOverlayPlayEndpoint(container: JSONObject): JSONObject? =
            (container.optJSONObject("overlay") ?: container.optJSONObject("thumbnailOverlay"))
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")

        private fun extractVideoIdFromListItem(row: JSONObject, titleNode: JSONObject?): String? {
            val candidates = listOf(
                row.optJSONObject("playlistItemData")?.optCleanString("videoId"),
                firstRunNavigationEndpoint(titleNode)?.optJSONObject("watchEndpoint")?.optCleanString("videoId"),
                extractOverlayPlayEndpoint(row)?.optJSONObject("watchEndpoint")?.optCleanString("videoId"),
                row.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optCleanString("videoId"),
            )
            return candidates.firstOrNull { !it.isNullOrBlank() && VIDEO_ID_REGEX.matches(it) }
        }

        private fun extractLinkedArtistNames(textNode: JSONObject?): List<String> {
            val runs = textNode?.optJSONArray("runs") ?: return emptyList()
            val out = mutableListOf<String>()
            for (i in 0 until runs.length()) {
                val run = runs.optJSONObject(i) ?: continue
                val name = run.optCleanString("text")
                if (name.isBlank()) continue
                val nav = run.optJSONObject("navigationEndpoint") ?: continue
                val browseId = nav.optJSONObject("browseEndpoint")?.optCleanString("browseId").orEmpty()
                val pageType = pageTypeOf(nav)
                if ((pageType == PAGE_TYPE_ARTIST || ARTIST_ID_REGEX.matches(browseId)) && name !in out) {
                    out.add(name)
                }
            }
            return out
        }

        private fun extractLinkedAlbumName(textNode: JSONObject?): String {
            val runs = textNode?.optJSONArray("runs") ?: return ""
            for (i in 0 until runs.length()) {
                val run = runs.optJSONObject(i) ?: continue
                val name = run.optCleanString("text")
                if (name.isBlank()) continue
                val nav = run.optJSONObject("navigationEndpoint") ?: continue
                val browseId = nav.optJSONObject("browseEndpoint")?.optCleanString("browseId").orEmpty()
                val pageType = pageTypeOf(nav)
                if (pageType == PAGE_TYPE_ALBUM || browseId.startsWith("MPRE")) {
                    return name
                }
            }
            return ""
        }

        private fun extractFallbackArtistFromSubtitle(
            subtitle: String,
            excludeAlbum: String = "",
        ): String {
            if (subtitle.isBlank()) return ""
            val segments = subtitle.split("•", "·")
                .map { it.trim() }
                .filter { seg ->
                    seg.isNotEmpty() &&
                        seg.lowercase(Locale.US) !in GENERIC_SUBTITLE_TOKENS &&
                        parseDurationMs(seg) == 0L &&
                        !isPlayCountToken(seg) &&
                        (excludeAlbum.isBlank() || !seg.equals(excludeAlbum, ignoreCase = true))
                }
            return segments.firstOrNull().orEmpty()
        }

        private fun isPlayCountToken(text: String): Boolean =
            PLAY_COUNT_REGEX.containsMatchIn(text.trim())

        private fun extractSongCount(text: String): Int? {
            if (text.isBlank()) return null
            val last = SONG_COUNT_REGEX.findAll(text).lastOrNull()?.groupValues?.getOrNull(1) ?: return null
            return last.replace(Regex("[., \u00A0\u202F]"), "").toIntOrNull()
        }

        private fun findSectionListRenderer(data: JSONObject): JSONObject? {
            val singleTab = data.optJSONObject("contents")
                ?.optJSONObject("singleColumnBrowseResultsRenderer")
                ?.optJSONArray("tabs")
                ?.optJSONObject(0)
                ?.optJSONObject("tabRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("sectionListRenderer")
            if (singleTab != null) return singleTab

            val twoCol = data.optJSONObject("contents")
                ?.optJSONObject("twoColumnBrowseResultsRenderer")
                ?.optJSONObject("secondaryContents")
                ?.optJSONObject("sectionListRenderer")
            if (twoCol != null) return twoCol

            val continuation = data.optJSONObject("continuationContents")
                ?.optJSONObject("sectionListContinuation")
            if (continuation != null) return continuation

            return findFirstObjectByKeys(data, setOf("sectionListRenderer"))
        }

        private fun readGridRows(data: JSONObject): List<JSONObject> {
            val grid = findFirstObjectByKeys(data, setOf("gridRenderer", "gridContinuation"))
                ?: return emptyList()
            val items = grid.optJSONArray("items") ?: return emptyList()
            val out = ArrayList<JSONObject>(items.length())
            for (i in 0 until items.length()) {
                items.optJSONObject(i)?.optJSONObject("musicTwoRowItemRenderer")?.let(out::add)
            }
            return out
        }

        private fun collectSearchSongRows(data: JSONObject): List<JSONObject> {
            val rows = mutableListOf<JSONObject>()
            val shelves = mutableListOf<JSONObject>()
            collectObjectsByKeys(data, setOf("musicShelfRenderer"), shelves)
            for (shelf in shelves) {
                val contents = shelf.optJSONArray("contents") ?: continue
                for (i in 0 until contents.length()) {
                    contents.optJSONObject(i)
                        ?.optJSONObject("musicResponsiveListItemRenderer")
                        ?.let(rows::add)
                }
            }
            return rows
        }

        private fun collectPlaylistOrAlbumRows(data: JSONObject): List<JSONObject> {
            val rows = mutableListOf<JSONObject>()
            val primaryShelves = mutableListOf<JSONObject>()
            collectObjectsByKeys(
                node = data,
                keys = setOf("musicPlaylistShelfRenderer", "musicPlaylistShelfContinuation"),
                out = primaryShelves,
                skipKeys = setOf("musicCarouselShelfRenderer"),
            )
            if (primaryShelves.isEmpty()) {
                collectObjectsByKeys(
                    node = data,
                    keys = setOf("musicShelfRenderer"),
                    out = primaryShelves,
                    skipKeys = setOf("musicCarouselShelfRenderer"),
                )
            }
            for (shelf in primaryShelves) {
                val contents = shelf.optJSONArray("contents") ?: continue
                for (i in 0 until contents.length()) {
                    contents.optJSONObject(i)
                        ?.optJSONObject("musicResponsiveListItemRenderer")
                        ?.let(rows::add)
                }
            }
            return rows
        }

        private fun collectPlaylistPanelVideoRenderers(data: JSONObject): List<JSONObject> {
            val out = mutableListOf<JSONObject>()
            fun walk(node: Any?) {
                when (node) {
                    is JSONObject -> {
                        val wrapper = node.optJSONObject("playlistPanelVideoWrapperRenderer")
                        if (wrapper != null) {
                            val chosen = pickSongFromPanelWrapper(wrapper)
                            if (chosen != null) out.add(chosen)
                            return
                        }
                        val panel = node.optJSONObject("playlistPanelVideoRenderer")
                        if (panel != null) {
                            out.add(panel)
                            return
                        }
                        val keys = node.keys()
                        while (keys.hasNext()) {
                            walk(node.opt(keys.next()))
                        }
                    }
                    is JSONArray -> {
                        for (i in 0 until node.length()) {
                            walk(node.opt(i))
                        }
                    }
                }
            }
            walk(data)
            return out
        }

        private fun pickSongFromPanelWrapper(wrapper: JSONObject): JSONObject? {
            val primary = wrapper.optJSONObject("primaryRenderer")
                ?.optJSONObject("playlistPanelVideoRenderer")
            val counterparts = wrapper.optJSONArray("counterpart")
            if (counterparts != null) {
                for (i in 0 until counterparts.length()) {
                    val alt = counterparts.optJSONObject(i)
                        ?.optJSONObject("counterpartRenderer")
                        ?.optJSONObject("playlistPanelVideoRenderer")
                        ?: continue
                    val watchEp = alt.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")
                    if (watchVideoTypeOf(watchEp) == VIDEO_TYPE_SONG_ATV) {
                        return alt
                    }
                }
            }
            return primary
        }

        private fun findFirstObjectByKeys(node: Any?, keys: Set<String>): JSONObject? {
            when (node) {
                is JSONObject -> {
                    val it = node.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        val child = node.opt(k)
                        if (k in keys && child is JSONObject) return child
                        val nested = findFirstObjectByKeys(child, keys)
                        if (nested != null) return nested
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        val nested = findFirstObjectByKeys(node.opt(i), keys)
                        if (nested != null) return nested
                    }
                }
            }
            return null
        }

        private fun findFirstArrayByKey(node: Any?, key: String): JSONArray? {
            when (node) {
                is JSONObject -> {
                    val it = node.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        val child = node.opt(k)
                        if (k == key && child is JSONArray) return child
                        val nested = findFirstArrayByKey(child, key)
                        if (nested != null) return nested
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        val nested = findFirstArrayByKey(node.opt(i), key)
                        if (nested != null) return nested
                    }
                }
            }
            return null
        }

        private fun collectObjectsByKeys(
            node: Any?,
            keys: Set<String>,
            out: MutableList<JSONObject>,
            skipKeys: Set<String> = emptySet(),
        ) {
            when (node) {
                is JSONObject -> {
                    val it = node.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        if (k in skipKeys) continue
                        val child = node.opt(k)
                        if (k in keys && child is JSONObject) {
                            out.add(child)
                        } else {
                            collectObjectsByKeys(child, keys, out, skipKeys)
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        collectObjectsByKeys(node.opt(i), keys, out, skipKeys)
                    }
                }
            }
        }

        private fun deduplicateTiles(tiles: List<PlaylistTile>): List<PlaylistTile> {
            val map = LinkedHashMap<String, PlaylistTile>(tiles.size)
            for (tile in tiles) {
                if (tile.id !in map) {
                    map[tile.id] = tile
                }
            }
            return map.values.toList()
        }

        private fun decorateTiles(tiles: List<PlaylistTile>): List<PlaylistTile> {
            if (tiles.isEmpty()) return emptyList()
            val featuredCount = ceil(tiles.size * 0.35).toInt().coerceAtLeast(1)
            return tiles.mapIndexed { idx, tile ->
                tile.copy(
                    accentColorHex = ACCENT_COLORS[idx % ACCENT_COLORS.size],
                    isFeaturedFrontLayer = idx < featuredCount,
                )
            }
        }

        private fun shortStableHash(input: String): String =
            FoliaHashUtils.sha256Hex(input).take(12)
    }
}
