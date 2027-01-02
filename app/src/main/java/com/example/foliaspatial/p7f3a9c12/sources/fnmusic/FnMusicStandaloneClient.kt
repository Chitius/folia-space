package com.example.foliaspatial.p7f3a9c12.sources.fnmusic

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.model.FnMusicConfig
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHashUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import com.example.foliaspatial.p7f3a9c12.sources.optCleanString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Locale
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Standalone fnOS FnMusic (`飞牛音乐`) client speaking `/music/api/v1/` directly
 * over LAN (HTTP/HTTPS with private-LAN self-signed TLS support) or FN Connect relays
 * (`*.5ddd.com` and `*.fnos.net` with strict public TLS verification).
 */
class FnMusicStandaloneClient {

    private data class RelayCluster(
        val domain: String,
        val relayCookie: Boolean,
    )

    private sealed interface ApiResponse {
        data class Success(
            val data: Any?,
            val httpStatus: Int,
        ) : ApiResponse

        data class BusinessError(
            val code: Int,
            val message: String,
            val httpStatus: Int,
        ) : ApiResponse

        data class NetworkOrParseError(
            val kind: String,
            val message: String,
            val httpStatus: Int,
        ) : ApiResponse
    }

    private data class ProbeSummary(
        val ok: Boolean,
        val total: Int = 0,
        val firstCoverUrl: String? = null,
        val error: ApiResponse? = null,
    )

    private val publicHttpClient: OkHttpClient by lazy {
        FoliaHttpClients.newClient(
            connectTimeoutSec = TIMEOUT_SECONDS,
            readTimeoutSec = TIMEOUT_SECONDS,
            writeTimeoutSec = TIMEOUT_SECONDS,
            followRedirects = true,
        )
    }

    private val privateLanTlsClient: OkHttpClient by lazy {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val ssl = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
        }
        FoliaHttpClients.newClient(
            connectTimeoutSec = TIMEOUT_SECONDS,
            readTimeoutSec = TIMEOUT_SECONDS,
            writeTimeoutSec = TIMEOUT_SECONDS,
            followRedirects = true,
        ) {
            sslSocketFactory(ssl.socketFactory, trustAll)
            hostnameVerifier { _, _ -> true }
        }
    }

    private fun clientForUrl(url: String): OkHttpClient {
        val parsed = url.toHttpUrlOrNull() ?: return publicHttpClient
        return if (parsed.isHttps && isPrivateHost(parsed.host)) {
            privateLanTlsClient
        } else {
            publicHttpClient
        }
    }

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun ensureDeviceId(ctx: Context): String {
        val sp = prefs(ctx)
        val existing = sp.getString(KEY_DEVICE_ID, "").orEmpty().trim().lowercase(Locale.ROOT)
        if (existing.length == 32 && existing.all { it in '0'..'9' || it in 'a'..'f' }) {
            return existing
        }
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val generated = FoliaHashUtils.bytesToHexLower(bytes)
        sp.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun loadSavedConfig(ctx: Context): FnMusicConfig {
        val sp = prefs(ctx)
        val serverUrl = sp.getString(KEY_SERVER_URL, "").orEmpty().trim()
        val resolvedBaseUrl = sp.getString(KEY_RESOLVED_BASE_URL, "").orEmpty().trim().trimEnd('/')
        val username = sp.getString(KEY_USERNAME, "").orEmpty().trim()
        val token = sp.getString(KEY_TOKEN, "").orEmpty().trim()
        val deviceId = sp.getString(KEY_DEVICE_ID, "").orEmpty().trim()
        val userId = sp.getString(KEY_USER_ID, "").orEmpty().trim()
        val nickname = sp.getString(KEY_NICKNAME, "").orEmpty().trim()
        val connected = resolvedBaseUrl.isNotEmpty() && token.isNotEmpty()
        val statusMessage = when {
            connected -> buildConnectedStatus(resolvedBaseUrl, nickname, username)
            serverUrl.isNotEmpty() -> "飞牛音乐尚未登录，请填写账号与密码"
            else -> DEFAULT_STATUS_MESSAGE
        }
        return FnMusicConfig(
            serverUrl = serverUrl,
            resolvedBaseUrl = resolvedBaseUrl,
            username = username,
            password = "",
            token = token,
            deviceId = deviceId,
            userId = userId,
            nickname = nickname,
            connected = connected,
            statusMessage = statusMessage,
        )
    }

    fun authHeadersForUrl(url: String, cfg: FnMusicConfig): Map<String, String> {
        val base = cfg.resolvedBaseUrl.trim().trimEnd('/')
        val token = cfg.token.trim()
        if (base.isEmpty() || token.isEmpty()) return emptyMap()

        val target = url.trim()
        if (!target.startsWith(base, ignoreCase = true)) return emptyMap()
        if (target.length > base.length) {
            val boundary = target[base.length]
            if (boundary != '/' && boundary != '?' && boundary != '#') return emptyMap()
        }

        val cookie = buildAuthCookie(token = token, relay = usesRelayCookie(base)) ?: return emptyMap()
        return mapOf("Cookie" to cookie)
    }

    suspend fun login(
        ctx: Context,
        rawServer: String,
        username: String,
        password: String,
    ): Result<FnMusicConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedServer = rawServer.trim()
            val trimmedUser = username.trim()
            require(trimmedServer.isNotEmpty() && trimmedUser.isNotEmpty() && password.isNotEmpty()) {
                "请填写飞牛音乐服务器地址、账号与密码"
            }

            val candidates = resolveServerCandidates(trimmedServer)
            val normalizedBases = candidates.mapNotNull { normalizeBase(it) }
            if (normalizedBases.isEmpty() || normalizedBases.size != candidates.size) {
                throw IllegalArgumentException("服务器地址无效，请输入局域网 IP:5666 或纯 FN ID")
            }

            val deviceId = ensureDeviceId(ctx)
            val bodyJson = JSONObject().apply {
                put("username", trimmedUser)
                put("password", sha256Hex(password))
                put("deviceId", deviceId)
            }

            var chosenBase = normalizedBases.first()
            var lastResponse: ApiResponse? = null
            val relayFailures = ArrayList<String>(normalizedBases.size)

            for (candidateBase in normalizedBases) {
                chosenBase = candidateBase
                val relay = usesRelayCookie(candidateBase)
                val hostLabel = hostLabelOf(candidateBase)
                val modeTag = if (relayClusterOf(candidateBase.toHttpUrlOrNull()?.host.orEmpty()) != null) {
                    "FN Connect 中继"
                } else {
                    "局域网/直连"
                }
                Log.d(TAG, "登录尝试 $modeTag host=$hostLabel relayCookie=$relay")

                val resp = performApiRequest(
                    base = candidateBase,
                    method = "POST",
                    path = PATH_PASSWORD_LOGIN,
                    body = bodyJson,
                    token = null,
                    relay = relay,
                )
                lastResponse = resp

                // Received a valid fnOS JSON reply (success or business error such as 120001):
                // we reached the right cluster, so stop probing further relay domains.
                if (resp is ApiResponse.Success || resp is ApiResponse.BusinessError) {
                    break
                }
                if (resp is ApiResponse.NetworkOrParseError) {
                    relayFailures.add("$hostLabel: ${resp.message}")
                }
            }

            when (val finalResp = lastResponse) {
                is ApiResponse.Success -> {
                    val dataObj = finalResp.data as? JSONObject
                        ?: throw IllegalStateException("登录响应格式异常")
                    val userToken = dataObj.optScalarString("userToken")
                    val userObj = dataObj.optJSONObject("user")
                    if (userToken.isEmpty() || userObj == null) {
                        throw IllegalStateException("登录响应缺少 userToken 或用户信息")
                    }
                    val userId = userObj.optScalarString("guid")
                        .ifEmpty { userObj.optScalarString("id") }
                        .ifEmpty { userObj.optScalarString("uid") }
                    val nickname = userObj.optScalarString("name")
                        .ifEmpty { userObj.optScalarString("nickname") }
                        .ifEmpty { userObj.optScalarString("username") }
                        .ifEmpty { trimmedUser }

                    prefs(ctx).edit()
                        .putString(KEY_SERVER_URL, trimmedServer)
                        .putString(KEY_RESOLVED_BASE_URL, chosenBase)
                        .putString(KEY_USERNAME, trimmedUser)
                        .putString(KEY_TOKEN, userToken)
                        .putString(KEY_DEVICE_ID, deviceId)
                        .putString(KEY_USER_ID, userId)
                        .putString(KEY_NICKNAME, nickname)
                        .apply()

                    FnMusicConfig(
                        serverUrl = trimmedServer,
                        resolvedBaseUrl = chosenBase,
                        username = trimmedUser,
                        password = "",
                        token = userToken,
                        deviceId = deviceId,
                        userId = userId,
                        nickname = nickname,
                        connected = true,
                        statusMessage = buildConnectedStatus(chosenBase, nickname, trimmedUser),
                    )
                }

                is ApiResponse.BusinessError -> {
                    throw IllegalStateException(formatBusinessError(finalResp, isLogin = true))
                }

                is ApiResponse.NetworkOrParseError -> {
                    if (normalizedBases.size > 1) {
                        throw IllegalStateException(
                            "FN Connect 两个中继集群均未连上该 FN ID：${relayFailures.joinToString("；")}",
                        )
                    }
                    throw IllegalStateException("无法连接飞牛音乐服务器：${finalResp.message}")
                }

                null -> throw IllegalStateException("未发起飞牛音乐登录请求")
            }
        }
    }

    suspend fun logout(ctx: Context, cfg: FnMusicConfig) = withContext(Dispatchers.IO) {
        val base = cfg.resolvedBaseUrl.trim().trimEnd('/')
        val token = cfg.token.trim()
        if (base.isNotEmpty() && token.isNotEmpty()) {
            runCatching {
                performApiRequest(
                    base = base,
                    method = "POST",
                    path = PATH_LOGOUT,
                    body = null,
                    token = token,
                    relay = usesRelayCookie(base),
                )
            }
        }
        // Clear session credentials/base while intentionally preserving KEY_DEVICE_ID
        // so subsequent logins reuse the same device identity on the NAS.
        prefs(ctx).edit()
            .remove(KEY_RESOLVED_BASE_URL)
            .remove(KEY_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_NICKNAME)
            .apply()
    }

    suspend fun fetchExploreTiles(
        cfg: FnMusicConfig,
        includeHistoryTile: Boolean = true,
    ): Result<List<PlaylistTile>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = requireConfiguredBase(cfg)
            val token = requireAuthToken(cfg)
            val relay = usesRelayCookie(base)

            coroutineScope {
                val playlistsDeferred = async {
                    performApiRequest(
                        base = base,
                        method = "GET",
                        path = PATH_PLAYLIST_LIST,
                        params = mapOf("page" to "1", "size" to EXPLORE_PAGE_SIZE.toString()),
                        token = token,
                        relay = relay,
                    )
                }
                val albumsDeferred = async {
                    performApiRequest(
                        base = base,
                        method = "GET",
                        path = PATH_ALBUM_LIST,
                        params = mapOf("page" to "1", "size" to EXPLORE_PAGE_SIZE.toString()),
                        token = token,
                        relay = relay,
                    )
                }
                val allProbeDeferred = async {
                    probeTrackCollection(base, token, relay, cfg, PATH_TRACK_LIST)
                }
                val favProbeDeferred = async {
                    probeTrackCollection(base, token, relay, cfg, PATH_FAVORITE_LIST)
                }
                val historyProbeDeferred = if (includeHistoryTile) {
                    async {
                        probeTrackCollection(base, token, relay, cfg, PATH_HISTORY_LIST)
                    }
                } else {
                    null
                }

                val playlistsResp = playlistsDeferred.await()
                val albumsResp = albumsDeferred.await()
                val allProbe = allProbeDeferred.await()
                val favProbe = favProbeDeferred.await()
                val historyProbe = historyProbeDeferred?.await()

                val anySucceeded = playlistsResp is ApiResponse.Success ||
                    albumsResp is ApiResponse.Success ||
                    allProbe.ok ||
                    favProbe.ok ||
                    (historyProbe?.ok == true)
                if (!anySucceeded) {
                    val primaryFailure = listOfNotNull(
                        playlistsResp.takeUnless { it is ApiResponse.Success },
                        albumsResp.takeUnless { it is ApiResponse.Success },
                        allProbe.error,
                    ).firstOrNull()
                    throw IllegalStateException(formatApiFailure(primaryFailure, "加载飞牛曲库"))
                }

                val playlistTiles = if (playlistsResp is ApiResponse.Success) {
                    parseCollectionTiles(
                        cfg = cfg,
                        data = playlistsResp.data,
                        prefix = TILE_PREFIX_PLAYLIST,
                        isAlbum = false,
                    )
                } else {
                    emptyList()
                }
                val albumTiles = if (albumsResp is ApiResponse.Success) {
                    parseCollectionTiles(
                        cfg = cfg,
                        data = albumsResp.data,
                        prefix = TILE_PREFIX_ALBUM,
                        isAlbum = true,
                    )
                } else {
                    emptyList()
                }

                val fallbackCover = playlistTiles.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
                    ?: albumTiles.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl

                val out = ArrayList<PlaylistTile>(3 + playlistTiles.size + albumTiles.size)
                val seenIds = HashSet<String>()

                val allTile = PlaylistTile(
                    id = TILE_ID_ALL,
                    sourceType = MusicSourceType.FN_MUSIC,
                    title = "全部曲库",
                    subtitle = if (allProbe.total > 0) "飞牛音乐 · ${allProbe.total} 首" else "飞牛 NAS 全部曲目",
                    coverUrl = allProbe.firstCoverUrl ?: fallbackCover,
                    trackCount = allProbe.total,
                    accentColorHex = 0xFF06B6D4L,
                    isFeaturedFrontLayer = true,
                )
                out.add(allTile)
                seenIds.add(allTile.id)

                val favTile = PlaylistTile(
                    id = TILE_ID_FAVORITES,
                    sourceType = MusicSourceType.FN_MUSIC,
                    title = "红心收藏",
                    subtitle = if (favProbe.total > 0) "我的喜欢 · ${favProbe.total} 首" else "飞牛红心收藏",
                    coverUrl = favProbe.firstCoverUrl ?: fallbackCover,
                    trackCount = favProbe.total,
                    accentColorHex = 0xFFFB7185L,
                    isFeaturedFrontLayer = true,
                )
                out.add(favTile)
                seenIds.add(favTile.id)

                if (includeHistoryTile) {
                    val histTotal = historyProbe?.total ?: 0
                    val histTile = PlaylistTile(
                        id = TILE_ID_HISTORY,
                        sourceType = MusicSourceType.FN_MUSIC,
                        title = "最近播放",
                        subtitle = if (histTotal > 0) "最近聆听 · $histTotal 首" else "飞牛播放记录",
                        coverUrl = historyProbe?.firstCoverUrl ?: fallbackCover,
                        trackCount = histTotal,
                        accentColorHex = 0xFF38BDF8L,
                        isFeaturedFrontLayer = true,
                    )
                    out.add(histTile)
                    seenIds.add(histTile.id)
                }

                for (tile in playlistTiles) {
                    if (seenIds.add(tile.id)) out.add(tile)
                }
                for (tile in albumTiles) {
                    if (seenIds.add(tile.id)) out.add(tile)
                }
                out
            }
        }
    }

    suspend fun fetchTileTracks(
        cfg: FnMusicConfig,
        tile: PlaylistTile,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = requireConfiguredBase(cfg)
            val token = requireAuthToken(cfg)
            val relay = usesRelayCookie(base)

            val (path, params) = when {
                tile.id.startsWith(TILE_PREFIX_PLAYLIST) -> {
                    val guid = tile.id.removePrefix(TILE_PREFIX_PLAYLIST)
                    require(guid.isNotEmpty()) { "歌单 ID 为空" }
                    PATH_PLAYLIST_TRACKS to mapOf(
                        "playlistGUID" to guid,
                        "page" to "1",
                        "size" to TRACK_LIST_PAGE_SIZE.toString(),
                    )
                }

                tile.id.startsWith(TILE_PREFIX_ALBUM) -> {
                    val guid = tile.id.removePrefix(TILE_PREFIX_ALBUM)
                    require(guid.isNotEmpty()) { "专辑 ID 为空" }
                    PATH_ALBUM_TRACKS to mapOf(
                        "albumGUID" to guid,
                        "page" to "1",
                        "size" to TRACK_LIST_PAGE_SIZE.toString(),
                    )
                }

                tile.id == TILE_ID_ALL -> {
                    PATH_TRACK_LIST to mapOf(
                        "page" to "1",
                        "size" to TRACK_LIST_PAGE_SIZE.toString(),
                    )
                }

                tile.id == TILE_ID_FAVORITES -> {
                    PATH_FAVORITE_LIST to mapOf(
                        "page" to "1",
                        "size" to TRACK_LIST_PAGE_SIZE.toString(),
                    )
                }

                tile.id == TILE_ID_HISTORY -> {
                    PATH_HISTORY_LIST to mapOf(
                        "page" to "1",
                        "size" to HISTORY_PAGE_SIZE.toString(),
                    )
                }

                tile.preloadedTracks.isNotEmpty() -> {
                    return@runCatching tile.preloadedTracks
                }

                else -> throw IllegalArgumentException("不支持的飞牛音乐歌单标识: ${tile.id}")
            }

            when (val resp = performApiRequest(base, "GET", path, params = params, token = token, relay = relay)) {
                is ApiResponse.Success -> {
                    val (_, arr) = extractListEnvelope(resp.data)
                    parseTracks(cfg, arr)
                }

                else -> throw IllegalStateException(formatApiFailure(resp, "加载曲目列表"))
            }
        }
    }

    suspend fun searchTracks(
        cfg: FnMusicConfig,
        query: String,
        limit: Int = 30,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@runCatching emptyList()

            val base = requireConfiguredBase(cfg)
            val token = requireAuthToken(cfg)
            val safeLimit = limit.coerceIn(1, 100)

            val resp = performApiRequest(
                base = base,
                method = "GET",
                path = PATH_SEARCH_TRACK,
                params = mapOf(
                    "q" to cleanQuery,
                    "page" to "1",
                    "size" to safeLimit.toString(),
                ),
                token = token,
                relay = usesRelayCookie(base),
            )
            when (resp) {
                is ApiResponse.Success -> {
                    val (_, arr) = extractListEnvelope(resp.data)
                    parseTracks(cfg, arr)
                }

                else -> throw IllegalStateException(formatApiFailure(resp, "搜索飞牛音乐"))
            }
        }
    }

    suspend fun fetchLyrics(cfg: FnMusicConfig, trackGuid: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val cleanGuid = trackGuid.trim()
            if (cleanGuid.isEmpty()) return@withContext null
            val base = cfg.resolvedBaseUrl.trim().trimEnd('/')
            val token = cfg.token.trim()
            if (base.isEmpty() || token.isEmpty()) return@withContext null

            val resp = performApiRequest(
                base = base,
                method = "GET",
                path = PATH_LYRIC_LIST,
                params = mapOf("trackGUID" to cleanGuid),
                token = token,
                relay = usesRelayCookie(base),
            )
            if (resp !is ApiResponse.Success) return@withContext null

            val (items, preferredIndex) = when (val data = resp.data) {
                is JSONArray -> data to 0
                is JSONObject -> (data.optJSONArray("list") ?: JSONArray()) to data.optInt("preferred", 0)
                else -> return@withContext null
            }
            if (items.length() == 0) return@withContext null

            val orderedIndices = buildList(items.length()) {
                if (preferredIndex in 0 until items.length()) {
                    add(preferredIndex)
                }
                for (i in 0 until items.length()) {
                    if (i != preferredIndex) add(i)
                }
            }

            for (idx in orderedIndices) {
                val entry = items.opt(idx) ?: continue
                val text = extractLyricText(entry)
                if (text.isNotBlank()) return@withContext text
            }
            null
        }.getOrNull()
    }

    fun resolveStream(cfg: FnMusicConfig, trackGuid: String): Pair<String, Map<String, String>>? {
        val base = cfg.resolvedBaseUrl.trim().trimEnd('/')
        val token = cfg.token.trim()
        val cleanGuid = trackGuid.trim()
        if (base.isEmpty() || token.isEmpty() || cleanGuid.isEmpty()) return null
        val url = "$base$PATH_TRACK_STREAM?guid=${encodeUriComponent(cleanGuid)}"
        val headers = authHeadersForUrl(url, cfg)
        return url to headers
    }

    fun buildCoverUrl(cfg: FnMusicConfig, coverId: String): String? {
        val base = cfg.resolvedBaseUrl.trim().trimEnd('/')
        val cleanCoverId = coverId.trim()
        if (base.isEmpty() || cleanCoverId.isEmpty()) return null
        return "$base$PATH_STATIC_COVER?coverId=${encodeUriComponent(cleanCoverId)}&size=$COVER_SIZE_PX"
    }

    private fun probeTrackCollection(
        base: String,
        token: String,
        relay: Boolean,
        cfg: FnMusicConfig,
        path: String,
    ): ProbeSummary {
        val resp = performApiRequest(
            base = base,
            method = "GET",
            path = path,
            params = mapOf("page" to "1", "size" to "1"),
            token = token,
            relay = relay,
        )
        return when (resp) {
            is ApiResponse.Success -> {
                val (total, arr) = extractListEnvelope(resp.data)
                val firstCover = if (arr.length() > 0) {
                    val firstObj = arr.optJSONObject(0)
                    firstObj?.let { extractTrackCoverUrl(cfg, it) }
                } else {
                    null
                }
                ProbeSummary(ok = true, total = total, firstCoverUrl = firstCover)
            }

            else -> ProbeSummary(ok = false, error = resp)
        }
    }

    private fun performApiRequest(
        base: String,
        method: String,
        path: String,
        params: Map<String, String>? = null,
        body: JSONObject? = null,
        token: String? = null,
        relay: Boolean = false,
    ): ApiResponse {
        val pathname = if (path.startsWith("/")) path else "/$path"
        val rawEndpoint = "${base.trimEnd('/')}$pathname"
        val urlBuilder = rawEndpoint.toHttpUrlOrNull()?.newBuilder()
            ?: return ApiResponse.NetworkOrParseError("invalid-base", "无效的请求地址", 0)
        if (!params.isNullOrEmpty()) {
            for ((k, v) in params) {
                urlBuilder.addQueryParameter(k, v)
            }
        }
        val finalUrl = urlBuilder.build().toString()

        val reqBuilder = Request.Builder()
            .url(finalUrl)
            .header("Accept", "application/json")
        val cookie = buildAuthCookie(token = token, relay = relay)
        if (cookie != null) {
            reqBuilder.header("Cookie", cookie)
        }

        when (method.uppercase(Locale.ROOT)) {
            "POST" -> {
                val reqBody = if (body != null) {
                    body.toString().toRequestBody(JSON_MEDIA_TYPE)
                } else {
                    "".toRequestBody(null)
                }
                reqBuilder.post(reqBody)
            }

            else -> reqBuilder.get()
        }

        val httpStatus: Int
        val rawBody: String
        try {
            clientForUrl(finalUrl).newCall(reqBuilder.build()).execute().use { resp ->
                httpStatus = resp.code
                rawBody = resp.body?.string().orEmpty()
            }
        } catch (e: Exception) {
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            Log.w(TAG, "FAIL $method $pathname: $detail")
            return ApiResponse.NetworkOrParseError("network", detail, 0)
        }

        val envelope = parseJsonObjectOrNull(rawBody)
        if (envelope == null) {
            Log.w(TAG, "BAD-RESP $method $pathname status=$httpStatus")
            val snippet = rawBody.trim().take(120).ifEmpty { "HTTP $httpStatus 空响应" }
            return ApiResponse.NetworkOrParseError("invalid-response", snippet, httpStatus)
        }

        val codeNum = (envelope.opt("code") as? Number)?.toInt()
        if (codeNum != null && codeNum !in SUCCESS_CODES) {
            val msg = envelope.optScalarString("msg").ifEmpty { "业务错误 code=$codeNum" }
            Log.w(TAG, "BIZ-ERR $method $pathname status=$httpStatus code=$codeNum msg=$msg")
            return ApiResponse.BusinessError(code = codeNum, message = msg, httpStatus = httpStatus)
        }

        if (codeNum == null && httpStatus !in 200..299) {
            val msg = envelope.optScalarString("msg").ifEmpty { "HTTP $httpStatus" }
            return ApiResponse.NetworkOrParseError("invalid-response", msg, httpStatus)
        }

        val dataVal = envelope.opt("data")?.takeUnless { it === JSONObject.NULL }
        return ApiResponse.Success(data = dataVal, httpStatus = httpStatus)
    }

    private fun parseCollectionTiles(
        cfg: FnMusicConfig,
        data: Any?,
        prefix: String,
        isAlbum: Boolean,
    ): List<PlaylistTile> {
        val (_, arr) = extractListEnvelope(data)
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val guid = item.optScalarString("guid").ifEmpty { item.optScalarString("id") }
                if (guid.isEmpty()) continue
                val name = item.optScalarString("name")
                    .ifEmpty { item.optScalarString("title") }
                    .ifEmpty { if (isAlbum) "未命名专辑" else "未命名歌单" }
                val trackCount = parsePositiveCount(item, "trackCount", "track_total", "songCount", "trackTotal")
                val coverUrl = buildCoverUrl(cfg, item.optScalarString("coverId"))
                val albumArtists = if (isAlbum) parseArtistsString(item.optJSONArray("artists")) else ""
                val releaseYear = if (isAlbum) {
                    Regex("""(19\d{2}|20\d{2})""").find(
                        item.optScalarString("releaseDate")
                            .ifEmpty { item.optScalarString("publishTime") }
                            .ifEmpty { item.optScalarString("year") },
                    )?.value.orEmpty()
                } else {
                    ""
                }
                val subtitle = if (isAlbum) {
                    when {
                        albumArtists.isNotEmpty() && trackCount > 0 -> "$albumArtists · $trackCount 首"
                        albumArtists.isNotEmpty() -> albumArtists
                        trackCount > 0 -> "飞牛专辑 · $trackCount 首"
                        else -> "飞牛专辑"
                    }
                } else {
                    val desc = item.optScalarString("description").ifEmpty { item.optScalarString("summary") }
                    when {
                        trackCount > 0 -> "飞牛歌单 · $trackCount 首"
                        desc.isNotEmpty() -> desc.take(36)
                        else -> "飞牛歌单"
                    }
                }
                val accentIndex = (if (isAlbum) i + 2 else i) % ACCENT_COLORS.size
                add(
                    PlaylistTile(
                        id = "$prefix$guid",
                        sourceType = MusicSourceType.FN_MUSIC,
                        title = name,
                        subtitle = subtitle,
                        coverUrl = coverUrl,
                        trackCount = trackCount,
                        accentColorHex = ACCENT_COLORS[accentIndex],
                        isFeaturedFrontLayer = !isAlbum && i < 2,
                        isAlbum = isAlbum,
                        albumArtist = albumArtists,
                        releaseYear = releaseYear,
                    ),
                )
            }
        }
    }

    private fun parseTracks(cfg: FnMusicConfig, arr: JSONArray): List<TrackItem> = buildList(arr.length()) {
        for (i in 0 until arr.length()) {
            val raw = arr.optJSONObject(i) ?: continue
            parseTrackObject(cfg, raw)?.let(::add)
        }
    }

    private fun parseTrackObject(cfg: FnMusicConfig, raw: JSONObject): TrackItem? {
        val nested = raw.optJSONObject("track") ?: raw.optJSONObject("song")
        val item = nested ?: raw
        val guid = item.optScalarString("guid")
            .ifEmpty { item.optScalarString("trackGUID") }
            .ifEmpty { raw.optScalarString("trackGUID") }
            .ifEmpty { item.optScalarString("id") }
            .ifEmpty { item.optScalarString("mediaId") }
        if (guid.isEmpty()) return null

        val title = item.optScalarString("title")
            .ifEmpty { item.optScalarString("trackName") }
            .ifEmpty { item.optScalarString("name") }
            .ifEmpty { "未命名曲目" }

        val artist = parseArtistsString(item.optJSONArray("artists"))
            .ifEmpty { item.optScalarString("artist") }
            .ifEmpty { item.optScalarString("artistName") }
            .ifEmpty { "未知艺人" }

        val albumObj = item.optJSONObject("album")
        val albumName = albumObj?.optScalarString("name").orEmpty()
            .ifEmpty { item.optScalarString("albumName") }
            .ifEmpty { if (albumObj == null) item.optScalarString("album") else "" }
            .ifEmpty { "飞牛音乐" }

        val coverId = item.optScalarString("coverId")
            .ifEmpty { albumObj?.optScalarString("coverId").orEmpty() }
            .ifEmpty { raw.optScalarString("coverId") }
        val coverUrl = buildCoverUrl(cfg, coverId)

        val durationMs = item.optLong("duration", 0L)
            .takeIf { it > 0L }
            ?: item.optLong("durationMs", 0L).coerceAtLeast(0L)

        val streamPair = resolveStream(cfg, guid)
        return TrackItem(
            id = "fnmusic:$guid",
            title = title,
            artist = artist,
            album = albumName,
            durationMs = durationMs,
            sourceType = MusicSourceType.FN_MUSIC,
            sourceRef = guid,
            providerLabel = "飞牛",
            audioUrl = streamPair?.first,
            coverUrl = coverUrl,
            paletteHint = ThemePaletteId.AURORA,
            httpHeaders = streamPair?.second.orEmpty(),
        )
    }

    private fun extractTrackCoverUrl(cfg: FnMusicConfig, raw: JSONObject): String? {
        val item = raw.optJSONObject("track") ?: raw.optJSONObject("song") ?: raw
        val albumObj = item.optJSONObject("album")
        val coverId = item.optScalarString("coverId")
            .ifEmpty { albumObj?.optScalarString("coverId").orEmpty() }
            .ifEmpty { raw.optScalarString("coverId") }
        return buildCoverUrl(cfg, coverId)
    }

    private fun parseArtistsString(arr: JSONArray?): String {
        if (arr == null || arr.length() == 0) return ""
        val names = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val el = arr.opt(i) ?: continue
            val name = when (el) {
                is String -> el.trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
                is JSONObject -> el.optScalarString("name").ifEmpty { el.optScalarString("artistName") }
                else -> ""
            }
            if (name.isNotEmpty()) names.add(name)
        }
        return names.joinToString(" / ")
    }

    private fun extractListEnvelope(data: Any?): Pair<Int, JSONArray> = when (data) {
        is JSONArray -> data.length() to data
        is JSONObject -> {
            val listArr = data.optJSONArray("list")
                ?: data.optJSONArray("items")
                ?: JSONArray()
            val total = data.optInt("total", listArr.length()).coerceAtLeast(listArr.length())
            total to listArr
        }

        else -> 0 to JSONArray()
    }

    private fun extractLyricText(entry: Any): String = when (entry) {
        is String -> entry.trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
        is JSONObject -> entry.optCleanString("lyric")
            .ifEmpty { entry.optCleanString("lyrics") }
            .ifEmpty { entry.optCleanString("content") }
            .ifEmpty { entry.optCleanString("lrc") }
            .ifEmpty { entry.optCleanString("text") }

        else -> ""
    }

    private fun parsePositiveCount(obj: JSONObject, vararg keys: String): Int {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.opt(key)
            val parsed = when (value) {
                is Number -> value.toInt()
                is String -> value.trim().toIntOrNull() ?: 0
                else -> 0
            }
            if (parsed > 0) return parsed
        }
        return 0
    }

    private fun JSONObject.optScalarString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        val value = opt(key)
        if (value is JSONObject || value is JSONArray) return ""
        return optCleanString(key)
    }

    private fun parseJsonObjectOrNull(raw: String): JSONObject? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching { JSONObject(trimmed) }.getOrNull()
    }

    private fun requireConfiguredBase(cfg: FnMusicConfig): String {
        val base = cfg.resolvedBaseUrl.trim().trimEnd('/')
        if (base.isEmpty()) {
            throw IllegalStateException("飞牛音乐尚未配置或未登录，请先在设置中登录")
        }
        return base
    }

    private fun requireAuthToken(cfg: FnMusicConfig): String {
        val token = cfg.token.trim()
        if (token.isEmpty()) {
            throw IllegalStateException("飞牛音乐登录态已失效，请重新登录")
        }
        return token
    }

    private fun formatBusinessError(err: ApiResponse.BusinessError, isLogin: Boolean): String {
        if (err.code == CODE_BAD_CREDENTIALS) {
            return "账号或密码错误（飞牛支持 NAS 账号与音乐独立账号，请核对后重试）"
        }
        if (err.httpStatus == 401 || err.httpStatus == 403 || err.code == 401 || err.code == 403) {
            return if (isLogin) {
                "账号认证失败（HTTP ${err.httpStatus}）：${err.message}"
            } else {
                "飞牛音乐登录已失效（HTTP ${err.httpStatus}），请重新登录"
            }
        }
        return err.message.ifBlank { "飞牛音乐业务错误（code=${err.code}）" }
    }

    private fun formatApiFailure(resp: ApiResponse?, action: String): String = when (resp) {
        is ApiResponse.BusinessError -> formatBusinessError(resp, isLogin = false)
        is ApiResponse.NetworkOrParseError -> {
            if (resp.httpStatus == 401 || resp.httpStatus == 403) {
                "飞牛音乐登录已失效（HTTP ${resp.httpStatus}），请重新登录"
            } else {
                "${action}失败：${resp.message}"
            }
        }

        else -> "${action}失败"
    }

    private fun buildConnectedStatus(resolvedBaseUrl: String, nickname: String, username: String): String {
        val displayUser = nickname.ifBlank { username.ifBlank { "fnOS 用户" } }
        val hostLabel = hostLabelOf(resolvedBaseUrl)
        val isRelay = relayClusterOf(resolvedBaseUrl.toHttpUrlOrNull()?.host.orEmpty()) != null
        val suffix = if (isRelay) " · FN Connect" else ""
        return "已连接飞牛音乐（$displayUser · $hostLabel$suffix）"
    }

    private fun hostLabelOf(base: String): String {
        val parsed = base.toHttpUrlOrNull() ?: return base
        return formatHostPort(parsed)
    }

    companion object {
        private const val TAG = "FnMusicClient"
        private const val TIMEOUT_SECONDS = 12L
        private const val COVER_SIZE_PX = 480
        private const val EXPLORE_PAGE_SIZE = 40
        private const val TRACK_LIST_PAGE_SIZE = 200
        private const val HISTORY_PAGE_SIZE = 100

        private const val PREFS_NAME = "folia_fnmusic_session"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_RESOLVED_BASE_URL = "resolved_base_url"
        private const val KEY_USERNAME = "username"
        private const val KEY_TOKEN = "token"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_NICKNAME = "nickname"

        private const val DEFAULT_STATUS_MESSAGE =
            "未配置飞牛音乐（支持局域网 IP:5666 或纯 FN ID 中继）"

        private const val PATH_PASSWORD_LOGIN = "/music/api/v1/user/password-login"
        private const val PATH_LOGOUT = "/music/api/v1/user/logout"
        private const val PATH_PLAYLIST_LIST = "/music/api/v1/playlist/list"
        private const val PATH_ALBUM_LIST = "/music/api/v1/album/list"
        private const val PATH_PLAYLIST_TRACKS = "/music/api/v1/track/playlist-detail/list"
        private const val PATH_ALBUM_TRACKS = "/music/api/v1/track/album-detail/list"
        private const val PATH_TRACK_LIST = "/music/api/v1/track/list"
        private const val PATH_FAVORITE_LIST = "/music/api/v1/favorite-track/list"
        private const val PATH_HISTORY_LIST = "/music/api/v1/play-history/list"
        private const val PATH_SEARCH_TRACK = "/music/api/v1/search/track"
        private const val PATH_LYRIC_LIST = "/music/api/v1/lyric/list"
        private const val PATH_TRACK_STREAM = "/music/api/v1/track/stream"
        private const val PATH_STATIC_COVER = "/music/api/v1/static/cover"

        private const val TILE_ID_ALL = "fn_all"
        private const val TILE_ID_FAVORITES = "fn_favorites"
        private const val TILE_ID_HISTORY = "fn_history"
        private const val TILE_PREFIX_PLAYLIST = "fn_pl_"
        private const val TILE_PREFIX_ALBUM = "fn_al_"

        private const val CODE_BAD_CREDENTIALS = 120001
        private val SUCCESS_CODES = setOf(0, 200)
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val RELAY_COOKIE = "mode=relay"

        // Order matters: try newer 5ddd.com cluster first, fall back to legacy fnos.net cluster.
        private val RELAY_CLUSTERS = listOf(
            RelayCluster(domain = "5ddd.com", relayCookie = false),
            RelayCluster(domain = "fnos.net", relayCookie = true),
        )

        private val FN_ID_PATTERN = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$", RegexOption.IGNORE_CASE)
        private val SCHEME_PATTERN = Regex("^[a-z][a-z\\d+.-]*://", RegexOption.IGNORE_CASE)

        private val ACCENT_COLORS = longArrayOf(
            0xFF0891B2L,
            0xFF38BDF8L,
            0xFF2DD4BFL,
            0xFF60A5FAL,
            0xFFA78BFAL,
            0xFFFBBF24L,
            0xFFFB7185L,
        )

        /**
         * Resolves user input into ordered server base candidates.
         * Bare FN IDs (excluding `localhost`) expand to both FN Connect relay clusters
         * (`5ddd.com` first, then `fnos.net`). Everything else is returned verbatim for [normalizeBase].
         */
        internal fun resolveServerCandidates(input: String): List<String> {
            val s = input.trim()
            if (FN_ID_PATTERN.matches(s) && !s.equals("localhost", ignoreCase = true)) {
                val lower = s.lowercase(Locale.ROOT)
                return RELAY_CLUSTERS.map { cluster -> "https://$lower.${cluster.domain}" }
            }
            return listOf(s)
        }

        /**
         * Normalizes a user-provided fnOS server address:
         * - Defaults missing scheme to `http://` (fnOS default port 5666 is HTTP)
         * - Accepts only `http` / `https`
         * - Rewrites path-style relay URLs (`5ddd.com/<fnid>`, `fnos.net/<fnid>`, with optional `www.`)
         *   into subdomain form `https://<fnid>.<cluster>`
         * - Forces `https://` and strips any trailing path on relay hosts (`*.5ddd.com`, `*.fnos.net`)
         * - Strips trailing slashes
         */
        internal fun normalizeBase(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val withScheme = if (SCHEME_PATTERN.containsMatchIn(trimmed)) trimmed else "http://$trimmed"
            val url = withScheme.toHttpUrlOrNull() ?: return null
            if (url.scheme != "http" && url.scheme != "https") return null
            if (url.host.isEmpty()) return null

            val host = url.host.lowercase(Locale.ROOT)
            val firstSegment = url.pathSegments.firstOrNull { it.isNotEmpty() }.orEmpty()
            val pathCluster = RELAY_CLUSTERS.firstOrNull { cluster ->
                host == cluster.domain || host == "www.${cluster.domain}"
            }
            if (pathCluster != null && FN_ID_PATTERN.matches(firstSegment)) {
                return "https://${firstSegment.lowercase(Locale.ROOT)}.${pathCluster.domain}"
            }

            if (relayClusterOf(host) != null) {
                return "https://${formatHostPort(url)}"
            }

            val origin = "${url.scheme}://${formatHostPort(url)}"
            return "$origin${url.encodedPath}".trimEnd('/')
        }

        /**
         * Returns `true` only when [base] points to the legacy `*.fnos.net` relay cluster,
         * which requires `Cookie: mode=relay`.
         */
        internal fun usesRelayCookie(base: String): Boolean {
            val host = base.trim().toHttpUrlOrNull()?.host ?: return false
            return relayClusterOf(host)?.relayCookie == true
        }

        /**
         * Returns `true` for local/LAN/CGNAT addresses where self-signed NAS TLS certificates
         * are allowed. Public hosts and FN Connect relays always return `false`.
         */
        internal fun isPrivateHost(hostname: String): Boolean {
            val host = hostname.trim().lowercase(Locale.ROOT).removePrefix("[").removeSuffix("]")
            if (host.isEmpty()) return false
            if (host == "localhost" || host.endsWith(".local")) return true

            val rawParts = host.split('.')
            if (rawParts.size == 4) {
                val parts = IntArray(4)
                for (i in 0 until 4) {
                    val seg = rawParts[i]
                    if (seg.isEmpty() || !seg.all { it in '0'..'9' }) return false
                    val n = seg.toIntOrNull() ?: return false
                    if (n !in 0..255) return false
                    parts[i] = n
                }
                val a = parts[0]
                val b = parts[1]
                if (a == 127 || a == 10) return true
                if (a == 192 && b == 168) return true
                if (a == 172 && b in 16..31) return true
                if (a == 169 && b == 254) return true
                if (a == 100 && b in 64..127) return true
            }
            return false
        }

        /**
         * Builds the `Cookie` header combining URL-encoded `music-token` and optional `mode=relay`.
         */
        internal fun buildAuthCookie(token: String?, relay: Boolean): String? {
            val parts = ArrayList<String>(2)
            val cleanToken = token?.trim().orEmpty()
            if (cleanToken.isNotEmpty()) {
                parts.add("music-token=${encodeUriComponent(cleanToken)}")
            }
            if (relay) {
                parts.add(RELAY_COOKIE)
            }
            return if (parts.isEmpty()) null else parts.joinToString("; ")
        }

        /**
         * Returns the 64-character lowercase hexadecimal SHA-256 digest of [plain] (UTF-8).
         */
        internal fun sha256Hex(plain: String): String = FoliaHashUtils.sha256Hex(plain)

        private fun relayClusterOf(hostname: String): RelayCluster? {
            val host = hostname.lowercase(Locale.ROOT)
            return RELAY_CLUSTERS.firstOrNull { cluster -> host.endsWith(".${cluster.domain}") }
        }

        private fun formatHostPort(url: HttpUrl): String {
            val formattedHost = if (url.host.contains(':') && !url.host.startsWith("[")) {
                "[${url.host}]"
            } else {
                url.host
            }
            return if (url.port == HttpUrl.defaultPort(url.scheme)) {
                formattedHost
            } else {
                "$formattedHost:${url.port}"
            }
        }

        private fun encodeUriComponent(value: String): String =
            URLEncoder.encode(value, "UTF-8")
                .replace("+", "%20")
                .replace("%21", "!")
                .replace("%27", "'")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("%7E", "~")
    }
}
