package com.example.foliaspatial.p7f3a9c12.sources.bodian

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.OnlineAccountSession
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaCookieUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHashUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import com.example.foliaspatial.p7f3a9c12.sources.optCleanString
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.GZIPInputStream
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.math.abs

data class BodianQrSession(
    val key: String,
    val qrUrl: String,
    val qrPngBytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BodianQrSession) return false
        return key == other.key &&
            qrUrl == other.qrUrl &&
            qrPngBytes.contentEquals(other.qrPngBytes)
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + qrUrl.hashCode()
        result = 31 * result + qrPngBytes.contentHashCode()
        return result
    }
}

enum class BodianQrState {
    WAITING,
    SCANNED,
    CONFIRMED,
    EXPIRED,
    ERROR,
}

data class BodianQrPollResult(
    val state: BodianQrState,
    val message: String,
    val account: OnlineAccountSession? = null,
)

data class BodianResolvedAudio(
    val url: String,
    val qualityLabel: String,
    val isPreview: Boolean,
    val previewStartMs: Long = 0L,
    val previewEndMs: Long = 0L,
)

/**
 * Standalone Bodian Music (`波点音乐`) client speaking the live-verified desktop protocol
 * (`bd-api.kuwo.cn` + `mlyric.kuwo.cn`), including raw TLS `GET`-with-JSON-body support for
 * `/api/play/music/v2/checkRight` and `/api/play/music/v2/audioUrl`, native QR & manual
 * credential login, Discover/recommended/user library browsing, and AWLRC word-timing decoding.
 */
object BodianStandaloneClient {

    const val HEADER_FREE_SIGN = "X-Bodian-FreeSign"

    private const val API_ORIGIN = "https://bd-api.kuwo.cn"
    private const val LYRIC_ORIGIN = "https://mlyric.kuwo.cn"
    private const val QR_LANDING_URL = "https://bodian-oia.kuwo.cn/bodian/download.html"

    private const val PREFS_NAME = "folia_bodian_session"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_UID = "uid"
    private const val KEY_TOKEN = "token"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR = "avatar_url"

    private const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
    private const val DEFAULT_TIMEOUT_MS = 15_000
    private const val QR_TTL_MS = 5 * 60 * 1000L
    private const val DISCOVER_MODULE_ID = 1

    private const val CODE_OK = 200
    private const val CODE_REGION_RESTRICTED = 407
    private const val CODE_AUTH_REQUIRED = 11012
    private const val CODE_QR_SCANNED = 11027
    private const val CODE_NOT_PLAYABLE = 20018

    private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    private val HEX_LOWER = "0123456789abcdef".toCharArray()
    private val SECURE_RANDOM = SecureRandom()
    private val DEVICE_ID_LOCK = Any()

    private val DEVICE_ID_REGEX = Regex("""^[0-9a-f]{32}$""")
    private val VALID_UID_REGEX = Regex("""^[1-9]\d{0,19}$""")
    private val VALID_MEDIA_ID_REGEX = Regex("""^\d{1,20}$""")
    private val ALL_ZEROS_REGEX = Regex("""^0+$""")
    private val PLAYLIST_TILE_ID_REGEX = Regex("""^bodian_pl_([1-6])_(\d{1,20})$""")
    private val SINGLE_LEVEL_KUWO_HTTP_REGEX = Regex("""^http://(?=[\w-]+\.kuwo\.cn/)""", RegexOption.IGNORE_CASE)
    private val SINGLE_LEVEL_KUWO_PROTO_REL_REGEX = Regex("""^//(?=[\w-]+\.kuwo\.cn/)""", RegexOption.IGNORE_CASE)
    private val KUWO_FACTOR_TAG_REGEX = Regex("""\[kuwo:([0-7]+)(?:\]\[.*)?\]""")
    private val KUWO_META_TAG_REGEX = Regex("""\[kuwo:[^\]]*\]""")
    private val WORD_PAIR_REGEX = Regex("""<(-?\d+),(-?\d+)>""")
    private val IP_LITERAL_REGEX = Regex("""^(\d{1,3}\.){3}\d{1,3}$|.*:.*""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    private val ACCENT_COLORS = longArrayOf(
        0xFF0D9488L,
        0xFF2DD4BFL,
        0xFF38BDF8L,
        0xFF34D399L,
        0xFFA78BFAL,
        0xFFFBBF24L,
    )

    private val PALETTE_CYCLE = arrayOf(
        ThemePaletteId.EMERALD,
        ThemePaletteId.AURORA,
        ThemePaletteId.TWILIGHT,
        ThemePaletteId.SAKURA,
        ThemePaletteId.FOLIA_NOIR,
    )

    private val httpClient = FoliaHttpClients.newClient(
        connectTimeoutSec = 10L,
        readTimeoutSec = 15L,
        writeTimeoutSec = 15L,
    )

    private data class SavedSession(
        val uid: String,
        val token: String,
        val nickname: String,
        val avatarUrl: String,
    )

    private data class PendingQrEntry(
        val expiresAtMs: Long,
        val revision: Long,
    )

    private data class QualitySpec(
        val format: String,
        val br: String,
        val label: String,
    )

    private data class RawHttpResponse(
        val statusCode: Int,
        val bodyText: String,
    )

    private class BodianApiException(
        val upstreamCode: Int,
        message: String,
    ) : IllegalStateException(message)

    private val sessionRevision = AtomicLong(0L)
    private val pendingQrSessions = ConcurrentHashMap<String, PendingQrEntry>()

    // -------------------------------------------------------------------------
    // Public Session & Auth APIs
    // -------------------------------------------------------------------------

    fun getSavedAccount(ctx: Context): OnlineAccountSession {
        val saved = readSavedSession(ctx)
        return if (saved != null) {
            OnlineAccountSession(
                platform = QrLoginPlatform.BODIAN,
                loggedIn = true,
                userId = saved.uid,
                nickname = saved.nickname.ifBlank { "波点用户 ${saved.uid.takeLast(4)}" },
                avatarUrl = saved.avatarUrl.takeIf { it.isNotBlank() }?.let(::normalizeCoverUrl)?.ifBlank { null },
            )
        } else {
            OnlineAccountSession(platform = QrLoginPlatform.BODIAN)
        }
    }

    fun logout(ctx: Context) {
        sessionRevision.incrementAndGet()
        pendingQrSessions.clear()
        prefs(ctx).edit()
            .remove(KEY_UID)
            .remove(KEY_TOKEN)
            .remove(KEY_NICKNAME)
            .remove(KEY_AVATAR)
            .apply()
    }

    suspend fun startQrLogin(ctx: Context): Result<BodianQrSession> = withContext(Dispatchers.IO) {
        runCatching {
            val nowMs = System.currentTimeMillis()
            pruneExpiredQrSessions(nowMs)
            val resp = callApi(
                ctx = ctx,
                path = "/api/ucenter/login/qrCode",
                signed = true,
                anonymous = true,
            )
            val data = resp.optJSONObject("data")
                ?: throw BodianApiException(-1, "波点二维码响应缺少 data")
            val key = data.optCleanString("qrCode")
            if (key.isBlank()) {
                throw BodianApiException(-1, "未能获取波点登录二维码")
            }
            val qrUrl = "$QR_LANDING_URL?${encodeFormQuery(linkedMapOf("pageName" to "login_pc", "pt" to "3", "id" to key))}"
            val qrPngBytes = renderQrPng(qrUrl, 320)
            pendingQrSessions[key] = PendingQrEntry(
                expiresAtMs = nowMs + QR_TTL_MS,
                revision = sessionRevision.get(),
            )
            BodianQrSession(
                key = key,
                qrUrl = qrUrl,
                qrPngBytes = qrPngBytes,
            )
        }
    }

    suspend fun pollQrLogin(ctx: Context, key: String): Result<BodianQrPollResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = key.trim()
            if (cleanKey.isEmpty()) {
                return@runCatching BodianQrPollResult(BodianQrState.EXPIRED, "二维码已失效，请刷新二维码")
            }
            val nowMs = System.currentTimeMillis()
            val tracked = pendingQrSessions[cleanKey]
            if (tracked != null && (tracked.expiresAtMs <= nowMs || tracked.revision != sessionRevision.get())) {
                pendingQrSessions.remove(cleanKey)
                return@runCatching BodianQrPollResult(BodianQrState.EXPIRED, "二维码已失效，请刷新二维码")
            }

            val statusResp = callApi(
                ctx = ctx,
                path = "/api/ucenter/login/qrCodeStatus",
                params = linkedMapOf("qrCode" to cleanKey),
                signed = true,
                anonymous = true,
            )
            if (tracked != null && (pendingQrSessions[cleanKey] !== tracked || tracked.revision != sessionRevision.get())) {
                return@runCatching BodianQrPollResult(BodianQrState.EXPIRED, "登录已取消，请重新获取二维码")
            }

            val statusData = statusResp.optJSONObject("data")
            when (val status = statusData?.optInt("status", -1) ?: -1) {
                1 -> BodianQrPollResult(BodianQrState.WAITING, "请使用波点音乐 App 扫码登录")
                2 -> {
                    pendingQrSessions.remove(cleanKey)
                    BodianQrPollResult(BodianQrState.EXPIRED, "二维码已失效，请刷新二维码")
                }
                3 -> {
                    val loginBody = encodeJsonObject(
                        linkedMapOf<String, Any>(
                            "authType" to 10,
                            "qrCode" to cleanKey,
                        ),
                    )
                    val loginResp = try {
                        callApi(
                            ctx = ctx,
                            path = "/api/ucenter/users/login",
                            method = "POST",
                            bodyText = loginBody,
                            signed = true,
                            anonymous = true,
                        )
                    } catch (e: BodianApiException) {
                        if (e.upstreamCode == CODE_QR_SCANNED) {
                            return@runCatching BodianQrPollResult(
                                state = BodianQrState.SCANNED,
                                message = "已扫码，请在波点音乐 App 中确认登录",
                            )
                        }
                        return@runCatching BodianQrPollResult(
                            state = BodianQrState.ERROR,
                            message = e.message ?: "波点登录确认失败 (${e.upstreamCode})",
                        )
                    }

                    if (tracked != null && (pendingQrSessions[cleanKey] !== tracked || tracked.revision != sessionRevision.get())) {
                        return@runCatching BodianQrPollResult(BodianQrState.EXPIRED, "登录已取消，请重新获取二维码")
                    }

                    val loginData = loginResp.optJSONObject("data")
                        ?: return@runCatching BodianQrPollResult(BodianQrState.ERROR, "波点登录返回数据为空")
                    val identity = extractVerifiedLoginIdentity(loginData)
                        ?: return@runCatching BodianQrPollResult(BodianQrState.ERROR, "波点账号身份校验不一致")
                    val token = loginData.optCleanString("token")
                    if (token.isBlank()) {
                        return@runCatching BodianQrPollResult(BodianQrState.ERROR, "波点登录未返回有效 Token")
                    }

                    saveSession(
                        ctx = ctx,
                        uid = identity.uid,
                        token = token,
                        nickname = identity.nickname,
                        avatarUrl = identity.avatarUrl,
                    )
                    pendingQrSessions.clear()
                    val account = getSavedAccount(ctx)
                    BodianQrPollResult(
                        state = BodianQrState.CONFIRMED,
                        message = "登录成功：${account.nickname}",
                        account = account,
                    )
                }
                else -> BodianQrPollResult(
                    state = BodianQrState.ERROR,
                    message = "无法识别的波点扫码状态 ($status)",
                )
            }
        }
    }

    suspend fun applyManualCookie(ctx: Context, raw: String): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = raw.trim()
                require(trimmed.isNotEmpty()) { "波点凭据不能为空" }

                var uid = ""
                var token = ""
                var nickname = ""
                var avatarUrl = ""

                if (trimmed.startsWith("{")) {
                    val root = JSONObject(trimmed)
                    val container = root.optJSONObject("data") ?: root
                    val user = container.optJSONObject("userInfo") ?: container.optJSONObject("user")
                    uid = firstNonBlank(
                        extractIdString(container, "uid"),
                        extractIdString(container, "userId"),
                        extractIdString(container, "id"),
                        extractIdString(user, "uid"),
                        extractIdString(user, "userId"),
                        extractIdString(user, "id"),
                    )
                    token = firstNonBlank(
                        container.optCleanString("token"),
                        root.optCleanString("token"),
                    )
                    nickname = firstNonBlank(
                        user?.optCleanString("nickname").orEmpty(),
                        container.optCleanString("nickname"),
                        root.optCleanString("nickname"),
                    )
                    avatarUrl = firstNonBlank(
                        user?.optCleanString("headImg").orEmpty(),
                        user?.optCleanString("avatarUrl").orEmpty(),
                        container.optCleanString("headImg"),
                        container.optCleanString("avatarUrl"),
                        root.optCleanString("headImg"),
                        root.optCleanString("avatarUrl"),
                    )
                } else {
                    val map = parseManualPairs(trimmed)
                    uid = firstNonBlank(
                        findCaseInsensitive(map, "uid"),
                        findCaseInsensitive(map, "userid"),
                        findCaseInsensitive(map, "id"),
                    )
                    token = firstNonBlank(
                        findCaseInsensitive(map, "token"),
                    )
                    nickname = firstNonBlank(
                        findCaseInsensitive(map, "nickname"),
                        findCaseInsensitive(map, "nick"),
                    ).let(::safeUrlDecode)
                    avatarUrl = firstNonBlank(
                        findCaseInsensitive(map, "avatarurl"),
                        findCaseInsensitive(map, "headimg"),
                        findCaseInsensitive(map, "avatar"),
                    ).let(::safeUrlDecode)
                }

                require(VALID_UID_REGEX.matches(uid)) { "凭据中未找到有效的波点 uid（正整数）" }
                require(token.isNotBlank()) { "凭据中未找到有效的波点 token" }

                val sp = prefs(ctx)
                val resolvedNickname = nickname.ifBlank {
                    sp.getString(KEY_NICKNAME, "").orEmpty().takeIf { sp.getString(KEY_UID, "") == uid }.orEmpty()
                }.ifBlank { "波点用户 ${uid.takeLast(4)}" }
                val resolvedAvatar = normalizeCoverUrl(
                    avatarUrl.ifBlank {
                        sp.getString(KEY_AVATAR, "").orEmpty().takeIf { sp.getString(KEY_UID, "") == uid }.orEmpty()
                    },
                )

                saveSession(
                    ctx = ctx,
                    uid = uid,
                    token = token,
                    nickname = resolvedNickname,
                    avatarUrl = resolvedAvatar,
                )
                pendingQrSessions.clear()
                getSavedAccount(ctx)
            }
        }

    // -------------------------------------------------------------------------
    // Public Catalog, Library, Search, Playback & Lyrics APIs
    // -------------------------------------------------------------------------

    suspend fun fetchRecommendedPlaylists(ctx: Context, limit: Int = 24): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeLimit = limit.coerceIn(1, 100)
                coroutineScope {
                    val discoverDeferred = async { runCatching { fetchDiscoverPlaylistsInternal(ctx) } }
                    val regularDeferred = async { runCatching { fetchRegularRecommendedPlaylistsInternal(ctx) } }

                    val discoverResult = discoverDeferred.await()
                    val regularResult = regularDeferred.await()

                    val discover = discoverResult.getOrDefault(emptyList())
                    val regular = regularResult.getOrDefault(emptyList())

                    if (discover.isEmpty() && regular.isEmpty()) {
                        val firstError = regularResult.exceptionOrNull() ?: discoverResult.exceptionOrNull()
                        if (firstError != null) throw firstError
                    }

                    val seen = LinkedHashSet<String>()
                    val merged = ArrayList<PlaylistTile>(safeLimit)
                    for (tile in discover + regular) {
                        if (seen.add(tile.id)) {
                            merged.add(tile)
                            if (merged.size >= safeLimit) break
                        }
                    }
                    merged
                }
            }
        }

    suspend fun fetchPersonalFm(ctx: Context): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = callApi(
                ctx = ctx,
                path = "/api/service/music/recommendList",
            )
            val data = resp.optJSONObject("data")
            parseSongArray(data?.optJSONArray("musicList"))
        }
    }

    suspend fun fetchUserPlaylists(ctx: Context): Result<List<PlaylistTile>> = withContext(Dispatchers.IO) {
        runCatching {
            val saved = readSavedSession(ctx)
                ?: throw BodianApiException(CODE_AUTH_REQUIRED, "请先登录波点音乐账号以同步个人歌单")
            val userParams = linkedMapOf(
                "userId" to saved.uid,
                "fromUid" to saved.uid,
            )

            coroutineScope {
                val ownedDeferred = async {
                    val resp = callApi(ctx, "/api/service/playlist/userCreate", params = userParams)
                    extractCollectionItems(resp.opt("data"), "playLists")
                        .mapNotNull { parsePlaylistTile(it, isOwned = true, isLiked = false) }
                }
                val likedDeferred = async {
                    val resp = callApi(ctx, "/api/service/playlist/fond", params = userParams)
                    val likedObj = resp.optJSONObject("data")
                    if (likedObj != null && likedObj.optCleanString("id").isNotBlank()) {
                        parsePlaylistTile(likedObj, isOwned = true, isLiked = true, isFeatured = true)
                    } else {
                        null
                    }
                }
                val collectedDeferred = async {
                    fetchCollectedPlaylistsInternal(ctx, saved.uid)
                }

                val likedTile = likedDeferred.await()
                val ownedTiles = ownedDeferred.await()
                val collectedTiles = collectedDeferred.await()

                val ordered = ArrayList<PlaylistTile>(1 + ownedTiles.size + collectedTiles.size)
                if (likedTile != null) ordered.add(likedTile)
                ordered.addAll(ownedTiles)
                ordered.addAll(collectedTiles)

                val unique = LinkedHashMap<String, PlaylistTile>()
                for (tile in ordered) {
                    unique.putIfAbsent(tile.id, tile)
                }
                unique.values.toList()
            }
        }
    }

    suspend fun fetchPlaylistTracks(ctx: Context, tile: PlaylistTile): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val discoverIndex = extractDiscoverIndex(tile.id)
                if (discoverIndex != null) {
                    require(discoverIndex in 0..100) { "无效的波点 Discover 索引: $discoverIndex" }
                    return@runCatching runCatching {
                        val resp = callApi(
                            ctx = ctx,
                            path = "/api/service/home/aiPlaylistDetail",
                            params = linkedMapOf("index" to discoverIndex.toString()),
                        )
                        val data = resp.optJSONObject("data")
                        parseSongArray(data?.optJSONArray("musicList"))
                    }.fold(
                        onSuccess = { tracks -> if (tracks.isNotEmpty()) tracks else tile.preloadedTracks },
                        onFailure = { err -> if (tile.preloadedTracks.isNotEmpty()) tile.preloadedTracks else throw err },
                    )
                }

                val (source, playlistId) = parsePlaylistSourceAndId(tile.id)
                require(isValidMediaId(playlistId)) { "无效的波点歌单 ID: ${tile.id}" }

                val pageSize = 100
                val maxPages = 3
                val tracks = ArrayList<TrackItem>()
                val seenIds = LinkedHashSet<String>()
                var pn = 1

                while (pn <= maxPages) {
                    val resp = callApi(
                        ctx = ctx,
                        path = "/api/service/playlist/$playlistId/musicList",
                        params = linkedMapOf(
                            "source" to source.toString(),
                            "pn" to pn.toString(),
                            "rn" to pageSize.toString(),
                        ),
                    )
                    val data = resp.optJSONObject("data") ?: break
                    val rawList = data.optJSONArray("list") ?: break
                    if (rawList.length() == 0) break

                    for (i in 0 until rawList.length()) {
                        val songObj = rawList.optJSONObject(i) ?: continue
                        val track = parseSongObject(songObj) ?: continue
                        if (seenIds.add(track.id)) {
                            tracks.add(track)
                        }
                    }

                    val pageEnd = pn * pageSize
                    val total = if (data.has("total") && !data.isNull("total")) data.optInt("total", -1) else -1
                    val hasMore = if (total >= 0) pageEnd < total else rawList.length() >= pageSize
                    if (!hasMore) break
                    pn++
                }
                tracks
            }
        }

    suspend fun searchTracks(ctx: Context, query: String, limit: Int = 30): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@runCatching emptyList()
                require(trimmed.length <= 500) { "搜索关键词过长" }

                val safeLimit = limit.coerceIn(1, 100)
                val resp = callApi(
                    ctx = ctx,
                    path = "/api/search/music/list",
                    params = linkedMapOf(
                        "keyword" to trimmed,
                        "correct" to "1",
                        "pn" to "0",
                        "rn" to safeLimit.toString(),
                    ),
                )
                val data = resp.optJSONObject("data")
                parseSongArray(data?.optJSONArray("resultList"))
            }
        }

    suspend fun resolvePlayableAudio(
        ctx: Context,
        track: TrackItem,
        quality: OnlineAudioQuality,
    ): Result<BodianResolvedAudio> = withContext(Dispatchers.IO) {
        runCatching {
            val songId = extractTrackSongId(track)
            val numericId = songId.toLongOrNull()
                ?: throw BodianApiException(-1, "无效的波点歌曲 ID: $songId")
            val freeSign = track.httpHeaders[HEADER_FREE_SIGN].orEmpty()
            require(freeSign.length <= 4096) { "波点播放签名上下文异常" }

            val deviceId = getOrCreateDeviceId(ctx)
            val isLoggedIn = readSavedSession(ctx) != null

            // Step 1: checkRight (GET with JSON body + signed query)
            val rightBody = encodeJsonObject(
                linkedMapOf<String, Any>(
                    "musicId" to numericId,
                    "freeSign" to freeSign,
                ),
            )
            val rightResp = callApi(
                ctx = ctx,
                path = "/api/play/music/v2/checkRight",
                params = linkedMapOf(
                    "musicId" to songId,
                    "freeSign" to freeSign,
                ),
                method = "GET",
                bodyText = rightBody,
                signed = true,
            )
            val rightData = rightResp.optJSONObject("data")
                ?: throw BodianApiException(-1, if (isLoggedIn) "波点播放权限响应为空" else "请先登录波点音乐账号")

            if (!rightData.has("status") || rightData.isNull("status")) {
                throw BodianApiException(
                    if (isLoggedIn) CODE_NOT_PLAYABLE else CODE_AUTH_REQUIRED,
                    if (isLoggedIn) "波点歌曲播放权限不可用" else "请先登录波点音乐账号以播放此歌曲",
                )
            }

            when (rightData.optInt("status", Int.MIN_VALUE)) {
                3 -> {
                    val audition = rightData.optJSONObject("audition")
                        ?: throw BodianApiException(CODE_NOT_PLAYABLE, "该歌曲仅提供试听但试听片段不可用")
                    val startVal = audition.optDouble("start", Double.NaN)
                    val endVal = audition.optDouble("end", Double.NaN)
                    if (!startVal.isFinite() || !endVal.isFinite()) {
                        throw BodianApiException(CODE_NOT_PLAYABLE, "波点试听区间数据无效")
                    }
                    val previewUrl = validateAudioUrl(
                        audition.optCleanString("https").ifBlank { audition.optCleanString("url") },
                    )
                    return@runCatching BodianResolvedAudio(
                        url = previewUrl,
                        qualityLabel = "试听 128k",
                        isPreview = true,
                        previewStartMs = startVal.toLong().coerceAtLeast(0L),
                        previewEndMs = endVal.toLong().coerceAtLeast(0L),
                    )
                }
                7 -> {
                    throw BodianApiException(
                        if (isLoggedIn) CODE_NOT_PLAYABLE else CODE_AUTH_REQUIRED,
                        if (isLoggedIn) "波点音乐需要额外播放权限（会员或数字专辑）" else "请先登录波点音乐账号以获取完整播放权限",
                    )
                }
            }

            // Step 2: audioUrl (GET with JSON body + signed query), gracefully falling back to lower quality
            val fallbackSpecs = qualityFallbackChain(quality)
            var lastError: Throwable? = null
            for (spec in fallbackSpecs) {
                try {
                    val audioBody = encodeJsonObject(
                        linkedMapOf<String, Any>(
                            "devId" to deviceId,
                            "musicId" to numericId,
                            "format" to spec.format,
                            "br" to spec.br,
                            "freeSign" to freeSign,
                        ),
                    )
                    val audioResp = callApi(
                        ctx = ctx,
                        path = "/api/play/music/v2/audioUrl",
                        params = linkedMapOf(
                            "devId" to deviceId,
                            "musicId" to songId,
                            "format" to spec.format,
                            "br" to spec.br,
                            "freeSign" to freeSign,
                        ),
                        method = "GET",
                        bodyText = audioBody,
                        signed = true,
                    )
                    val audioData = audioResp.optJSONObject("data")
                    val rawUrl = audioData?.optCleanString("audioHttpsUrl").orEmpty()
                        .ifBlank { audioData?.optCleanString("audioUrl").orEmpty() }
                    val validUrl = validateAudioUrl(rawUrl)
                    return@runCatching BodianResolvedAudio(
                        url = validUrl,
                        qualityLabel = spec.label,
                        isPreview = false,
                    )
                } catch (e: BodianApiException) {
                    if (e.upstreamCode == CODE_REGION_RESTRICTED) throw e
                    lastError = e
                } catch (t: Throwable) {
                    lastError = t
                }
            }

            throw lastError ?: BodianApiException(CODE_NOT_PLAYABLE, "未能解析波点音频播放地址")
        }
    }

    suspend fun fetchLyrics(ctx: Context, songId: String): String? = withContext(Dispatchers.IO) {
        val cleanId = songId.trim().removePrefix("bodian_")
        if (!isValidMediaId(cleanId)) return@withContext null

        runCatching {
            val innerQuery =
                "type=lyric&req=2&lrcx=1&rid=$cleanId&songname=&artist=&corp=kuwo&fromchannel=bodian"
            val encodedQ = Base64.getEncoder().encodeToString(innerQuery.toByteArray(Charsets.UTF_8))
            val resp = callApi(
                ctx = ctx,
                path = "/mobi.s",
                params = linkedMapOf(
                    "f" to "bodian",
                    "q" to encodedQ,
                ),
                lyric = true,
            )
            val contentB64 = resp.optJSONObject("data")?.optCleanString("content").orEmpty()
            if (contentB64.isBlank()) return@runCatching null

            val decodedBytes = Base64.getMimeDecoder().decode(contentB64)
            val decoded = String(decodedBytes, Charsets.UTF_8)
            if (decoded.isBlank()) return@runCatching null

            if (WORD_PAIR_REGEX.containsMatchIn(decoded)) {
                val wordTimed = decodeBodianWordTiming(decoded)
                if (!wordTimed.isNullOrBlank()) {
                    return@runCatching wordTimed
                }
            }
            val cleanedMain = decoded
                .replace(WORD_PAIR_REGEX, "")
                .replace(KUWO_META_TAG_REGEX, "")
                .trim()
            cleanedMain.ifBlank { null }
        }.getOrNull()
    }

    // -------------------------------------------------------------------------
    // Pure JVM-Testable Protocol Helpers
    // -------------------------------------------------------------------------

    /**
     * Exact Bodian desktop signing algorithm:
     * 1. Form-URL-encode [params] matching JS `URLSearchParams`.
     * 2. Keep ASCII alphanumeric chars, sort by code unit, prefix with `"kuwotest"`.
     * 3. If [body] is non-empty, append `md5("${body}kuwotest")`.
     * 4. Return `md5("$seed$path")`.
     */
    internal fun signQuery(
        path: String,
        params: Map<String, String>,
        body: String = "",
    ): String {
        val encodedQuery = encodeFormQuery(params)
        val sortedAlnum = encodedQuery
            .filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
            .toCharArray()
            .sorted()
            .joinToString("")
        val seed = buildString(8 + sortedAlnum.length + if (body.isNotEmpty()) 32 else 0) {
            append("kuwotest")
            append(sortedAlnum)
            if (body.isNotEmpty()) {
                append(FoliaHashUtils.md5Hex("${body}kuwotest"))
            }
        }
        return FoliaHashUtils.md5Hex("$seed$path")
    }

    /**
     * Decodes Bodian's per-file obfuscated `[kuwo:<octal>]` `<a,b>` word-timing pairs
     * into standard AWLRC `<startMs,durationMs>` tags.
     */
    internal fun decodeBodianWordTiming(content: String): String? {
        val tagMatch = KUWO_FACTOR_TAG_REGEX.find(content)
        val factors = if (tagMatch != null) {
            tagMatch.groupValues[1].toLongOrNull(8) ?: return null
        } else {
            11L
        }
        val startFactor = factors / 10L
        val durationFactor = factors % 10L
        if (startFactor == 0L || durationFactor == 0L) return null

        val stripped = content.replace(KUWO_META_TAG_REGEX, "")
        return WORD_PAIR_REGEX.replace(stripped) { match ->
            val a = match.groupValues[1].toDouble()
            val b = match.groupValues[2].toDouble()
            val start = abs((a + b) / (2.0 * startFactor)).toLong()
            val duration = abs((a - b) / (2.0 * durationFactor)).toLong()
            "<$start,$duration>"
        }
    }

    /**
     * Upgrades single-level HTTP kuwo.cn subdomain cover/avatar URLs to HTTPS while preserving
     * nested hosts like `http://img1.kwcdn.kuwo.cn/...` whose TLS certs are not covered by wildcard kuwo.cn.
     */
    internal fun normalizeCoverUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return ""
        return when {
            SINGLE_LEVEL_KUWO_HTTP_REGEX.containsMatchIn(trimmed) ->
                SINGLE_LEVEL_KUWO_HTTP_REGEX.replaceFirst(trimmed, "https://")
            SINGLE_LEVEL_KUWO_PROTO_REL_REGEX.containsMatchIn(trimmed) ->
                "https:$trimmed"
            trimmed.startsWith("//") ->
                "http:$trimmed"
            else -> trimmed
        }
    }

    // -------------------------------------------------------------------------
    // Core Transport & Raw TLS GET-with-JSON-Body Implementation
    // -------------------------------------------------------------------------

    private fun callApi(
        ctx: Context,
        path: String,
        params: Map<String, String> = emptyMap(),
        method: String = "GET",
        bodyText: String = "",
        signed: Boolean = false,
        anonymous: Boolean = false,
        lyric: Boolean = false,
        timeoutMs: Int = DEFAULT_TIMEOUT_MS,
    ): JSONObject {
        require(path.startsWith("/") && !path.contains("..")) { "Invalid Bodian path: $path" }
        val deviceId = getOrCreateDeviceId(ctx)
        val session = if (anonymous) null else readSavedSession(ctx)

        val query = LinkedHashMap<String, String>(params.size + 4)
        query.putAll(params)
        query["uid"] = session?.uid ?: "-1"
        query["token"] = session?.token ?: ""
        if (signed) {
            query["timestamp"] = System.currentTimeMillis().toString()
            query["sign"] = signQuery(path, query, bodyText)
        }

        val origin = if (lyric) LYRIC_ORIGIN else API_ORIGIN
        val rawQuery = encodeFormQuery(query)
        val fullUrl = if (rawQuery.isNotEmpty()) "$origin$path?$rawQuery" else "$origin$path"

        val headers = desktopHeaders(deviceId, session)
        val upperMethod = method.uppercase()

        val httpResp = if (upperMethod == "GET" && bodyText.isNotEmpty()) {
            executeGetWithJsonBody(
                url = fullUrl,
                headers = headers,
                bodyText = bodyText,
                timeoutMs = timeoutMs,
            )
        } else {
            executeOkHttpRequest(
                url = fullUrl,
                method = upperMethod,
                headers = headers,
                bodyText = bodyText,
            )
        }

        if (httpResp.statusCode !in 200..299) {
            val code = if (httpResp.statusCode == 401) CODE_AUTH_REQUIRED else -httpResp.statusCode
            val msg = if (httpResp.statusCode == 401) {
                "波点音乐登录状态已失效 (HTTP 401)"
            } else {
                "波点音乐网络请求失败 (HTTP ${httpResp.statusCode})"
            }
            throw BodianApiException(code, msg)
        }

        val json = runCatching { JSONObject(httpResp.bodyText) }.getOrElse {
            throw BodianApiException(-1, "波点音乐返回了无法解析的数据")
        }

        val code = json.optInt("code", Int.MIN_VALUE)
        if (code != CODE_OK) {
            val serverMsg = json.optCleanString("msg").ifBlank { json.optCleanString("message") }
            val message = when (code) {
                CODE_REGION_RESTRICTED -> serverMsg.ifBlank { "由于版权保护，该资源仅限中国大陆地区使用" }
                CODE_AUTH_REQUIRED -> serverMsg.ifBlank { "波点音乐登录状态已失效，请重新登录" }
                CODE_NOT_PLAYABLE -> serverMsg.ifBlank { "该歌曲暂不支持在线播放" }
                else -> serverMsg.ifBlank { "波点接口拒绝了请求 (code $code)" }
            }
            throw BodianApiException(code, message)
        }
        return json
    }

    private fun executeOkHttpRequest(
        url: String,
        method: String,
        headers: Map<String, String>,
        bodyText: String,
    ): RawHttpResponse {
        val builder = Request.Builder().url(url)
        for ((k, v) in headers) {
            builder.header(k, v)
        }
        when (method) {
            "POST" -> {
                val body = bodyText.toByteArray(Charsets.UTF_8).toRequestBody(JSON_MEDIA_TYPE)
                builder.post(body)
            }
            else -> builder.get()
        }

        httpClient.newCall(builder.build()).execute().use { resp ->
            val rawStream = resp.body?.byteStream()
            val rawBytes = if (rawStream != null) {
                readBoundedToEof(rawStream, MAX_RESPONSE_BYTES)
            } else {
                ByteArray(0)
            }
            val encoding = resp.header("Content-Encoding").orEmpty()
            val decoded = maybeGunzip(rawBytes, encoding)
            return RawHttpResponse(
                statusCode = resp.code,
                bodyText = String(decoded, Charsets.UTF_8),
            )
        }
    }

    /**
     * Self-contained HTTP/1.1 `GET` with UTF-8 JSON body over TLS (`SSLSocket` with SNI +
     * HTTPS hostname verification). Required because `bd-api.kuwo.cn` rejects `POST` with
     * HTTP 500 on `/api/play/music/v2/checkRight` and `/api/play/music/v2/audioUrl`, while
     * OkHttp forbids `GET` requests carrying a request body.
     */
    private fun executeGetWithJsonBody(
        url: String,
        headers: Map<String, String>,
        bodyText: String,
        timeoutMs: Int = DEFAULT_TIMEOUT_MS,
    ): RawHttpResponse {
        val uri = URI(url)
        val scheme = uri.scheme?.lowercase() ?: "https"
        val host = uri.host ?: throw IllegalArgumentException("Missing host in URL: $url")
        val port = when {
            uri.port > 0 -> uri.port
            scheme == "http" -> 80
            else -> 443
        }
        val rawPath = uri.rawPath.orEmpty().ifEmpty { "/" }
        val rawQuery = uri.rawQuery
        val requestTarget = if (!rawQuery.isNullOrEmpty()) "$rawPath?$rawQuery" else rawPath
        val hostHeader = if ((scheme == "https" && port == 443) || (scheme == "http" && port == 80)) {
            host
        } else {
            "$host:$port"
        }

        val bodyBytes = bodyText.toByteArray(Charsets.UTF_8)
        val requestHead = buildString {
            append("GET ").append(requestTarget).append(" HTTP/1.1\r\n")
            append("Host: ").append(hostHeader).append("\r\n")
            append("Connection: close\r\n")
            append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            for ((key, value) in headers) {
                if (
                    key.equals("Host", ignoreCase = true) ||
                    key.equals("Connection", ignoreCase = true) ||
                    key.equals("Content-Length", ignoreCase = true)
                ) {
                    continue
                }
                val safeKey = sanitizeHeaderToken(key)
                val safeValue = sanitizeHeaderToken(value)
                append(safeKey).append(": ").append(safeValue).append("\r\n")
            }
            append("\r\n")
        }.toByteArray(Charsets.ISO_8859_1)

        val plainSocket = Socket()
        val socket: Socket = try {
            plainSocket.connect(InetSocketAddress(host, port), timeoutMs)
            if (scheme == "https") {
                val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
                val sslSocket = sslFactory.createSocket(plainSocket, host, port, true) as SSLSocket
                sslSocket.soTimeout = timeoutMs
                val sslParams = sslSocket.sslParameters
                sslParams.endpointIdentificationAlgorithm = "HTTPS"
                if (!IP_LITERAL_REGEX.matches(host)) {
                    sslParams.serverNames = listOf(SNIHostName(host))
                }
                sslSocket.sslParameters = sslParams
                sslSocket.startHandshake()
                sslSocket
            } else {
                plainSocket.soTimeout = timeoutMs
                plainSocket
            }
        } catch (t: Throwable) {
            runCatching { plainSocket.close() }
            throw t
        }

        socket.use { activeSocket ->
            val out = activeSocket.getOutputStream()
            out.write(requestHead)
            if (bodyBytes.isNotEmpty()) {
                out.write(bodyBytes)
            }
            out.flush()

            val input = BufferedInputStream(activeSocket.getInputStream(), 8192)
            var statusCode: Int
            var responseHeaders: Map<String, String>
            while (true) {
                val statusLine = readHttpLine(input)
                    ?: throw EOFException("Bodian server closed connection before status line")
                val parts = statusLine.trim().split(WHITESPACE_REGEX, limit = 3)
                statusCode = parts.getOrNull(1)?.toIntOrNull()
                    ?: throw IllegalStateException("Malformed HTTP status line: $statusLine")
                responseHeaders = readHttpHeaders(input)
                if (statusCode in 100..199 && statusCode != 101) {
                    continue
                }
                break
            }

            val transferEncoding = responseHeaders["transfer-encoding"].orEmpty()
            val contentLength = responseHeaders["content-length"]?.trim()?.toLongOrNull()
            val rawBodyBytes = when {
                statusCode == 204 || statusCode == 304 -> ByteArray(0)
                transferEncoding.contains("chunked", ignoreCase = true) ->
                    readChunkedBody(input, MAX_RESPONSE_BYTES)
                contentLength != null && contentLength >= 0L ->
                    readFixedLengthBody(input, contentLength, MAX_RESPONSE_BYTES)
                else ->
                    readBoundedToEof(input, MAX_RESPONSE_BYTES)
            }

            val contentEncoding = responseHeaders["content-encoding"].orEmpty()
            val decodedBytes = maybeGunzip(rawBodyBytes, contentEncoding)
            return RawHttpResponse(
                statusCode = statusCode,
                bodyText = String(decodedBytes, Charsets.UTF_8),
            )
        }
    }

    private fun readHttpLine(input: InputStream): String? {
        val out = ByteArrayOutputStream(128)
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (sawAny) String(out.toByteArray(), Charsets.ISO_8859_1) else null
            }
            sawAny = true
            if (b == '\n'.code) {
                break
            }
            out.write(b)
            if (out.size() > 64 * 1024) {
                throw IllegalStateException("HTTP header line exceeded 64 KiB limit")
            }
        }
        val bytes = out.toByteArray()
        val len = if (bytes.isNotEmpty() && bytes[bytes.size - 1] == '\r'.code.toByte()) {
            bytes.size - 1
        } else {
            bytes.size
        }
        return String(bytes, 0, len, Charsets.ISO_8859_1)
    }

    private fun readHttpHeaders(input: InputStream): Map<String, String> {
        val headers = LinkedHashMap<String, String>()
        while (true) {
            val line = readHttpLine(input) ?: break
            if (line.isEmpty()) break
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val name = line.substring(0, colon).trim().lowercase()
            val value = line.substring(colon + 1).trim()
            val existing = headers[name]
            headers[name] = if (existing == null) value else "$existing, $value"
        }
        return headers
    }

    private fun readChunkedBody(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var total = 0
        val buffer = ByteArray(8192)
        while (true) {
            val sizeLine = readHttpLine(input) ?: throw EOFException("Unexpected EOF reading chunk size")
            val hexSize = sizeLine.substringBefore(';').trim()
            if (hexSize.isEmpty()) continue
            val chunkSize = hexSize.toIntOrNull(16)
                ?: throw IllegalStateException("Invalid HTTP chunk size: $hexSize")
            if (chunkSize == 0) {
                // Consume optional trailing headers until blank line.
                while (true) {
                    val trailer = readHttpLine(input) ?: break
                    if (trailer.isEmpty()) break
                }
                break
            }
            if (total + chunkSize > maxBytes) {
                throw IllegalStateException("Bodian chunked response exceeded $maxBytes bytes")
            }
            var remaining = chunkSize
            while (remaining > 0) {
                val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                if (read == -1) throw EOFException("Unexpected EOF inside HTTP chunk")
                out.write(buffer, 0, read)
                remaining -= read
                total += read
            }
            // Consume CRLF terminating this chunk's payload.
            readHttpLine(input)
        }
        return out.toByteArray()
    }

    private fun readFixedLengthBody(input: InputStream, contentLength: Long, maxBytes: Int): ByteArray {
        if (contentLength > maxBytes) {
            throw IllegalStateException("Bodian response exceeded $maxBytes bytes")
        }
        val expected = contentLength.toInt()
        if (expected == 0) return ByteArray(0)
        val out = ByteArrayOutputStream(expected.coerceAtMost(64 * 1024))
        val buffer = ByteArray(8192)
        var remaining = expected
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read == -1) break
            out.write(buffer, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }

    private fun readBoundedToEof(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Bodian response exceeded $maxBytes bytes")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun maybeGunzip(rawBytes: ByteArray, contentEncoding: String): ByteArray {
        val hasGzipMagic = rawBytes.size >= 2 &&
            (rawBytes[0].toInt() and 0xFF) == 0x1F &&
            (rawBytes[1].toInt() and 0xFF) == 0x8B
        if (!hasGzipMagic) return rawBytes
        if (contentEncoding.isNotEmpty() && !contentEncoding.contains("gzip", ignoreCase = true)) {
            return rawBytes
        }
        return GZIPInputStream(ByteArrayInputStream(rawBytes)).use { gz ->
            readBoundedToEof(gz, MAX_RESPONSE_BYTES)
        }
    }

    // -------------------------------------------------------------------------
    // Internal Catalog & Normalization Helpers
    // -------------------------------------------------------------------------

    private suspend fun fetchDiscoverPlaylistsInternal(ctx: Context): List<PlaylistTile> = coroutineScope {
        val moduleResp = callApi(
            ctx = ctx,
            path = "/api/service/home/module",
            params = linkedMapOf("moduleId" to DISCOVER_MODULE_ID.toString()),
        )
        val songList = moduleResp.optJSONObject("data")?.optJSONArray("songList") ?: return@coroutineScope emptyList()
        val jobs = (0 until songList.length()).mapNotNull { i ->
            val card = songList.optJSONObject(i) ?: return@mapNotNull null
            val index = card.optInt("id", -1)
            if (index !in 0..100) return@mapNotNull null
            val fallbackTitle = card.optCleanString("title")
            async {
                runCatching {
                    val detailResp = callApi(
                        ctx = ctx,
                        path = "/api/service/home/aiPlaylistDetail",
                        params = linkedMapOf("index" to index.toString()),
                    )
                    val detail = detailResp.optJSONObject("data") ?: return@runCatching null
                    val songs = parseSongArray(detail.optJSONArray("musicList"))
                    val title = detail.optCleanString("title")
                        .ifBlank { fallbackTitle }
                        .ifBlank { "Discover ${index + 1}" }
                    val subtitle = detail.optCleanString("subTitle")
                        .ifBlank { "为你量身打造的专属歌单" }
                    val coverUrl = songs.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
                    PlaylistTile(
                        id = "bodian_discover_$index",
                        sourceType = MusicSourceType.BODIAN_MUSIC,
                        title = title,
                        subtitle = subtitle,
                        coverUrl = coverUrl,
                        trackCount = songs.size,
                        accentColorHex = accentForKey("discover_$index"),
                        isFeaturedFrontLayer = true,
                        preloadedTracks = songs,
                    )
                }.getOrNull()
            }
        }
        jobs.awaitAll().filterNotNull()
    }

    private fun fetchRegularRecommendedPlaylistsInternal(ctx: Context): List<PlaylistTile> {
        val resp = callApi(ctx = ctx, path = "/api/service/finds/playlist")
        val lists = resp.optJSONObject("data")?.optJSONArray("lists") ?: return emptyList()
        val result = ArrayList<PlaylistTile>()
        for (i in 0 until lists.length()) {
            val group = lists.optJSONObject(i) ?: continue
            val playlists = group.optJSONArray("playLists") ?: continue
            for (j in 0 until playlists.length()) {
                val item = playlists.optJSONObject(j) ?: continue
                parsePlaylistTile(item, isOwned = false, isLiked = false, isFeatured = result.size < 4)
                    ?.let(result::add)
            }
        }
        return result
    }

    private fun fetchCollectedPlaylistsInternal(ctx: Context, uid: String): List<PlaylistTile> {
        val pageSize = 100
        val maxPages = 5
        val collected = ArrayList<PlaylistTile>()
        val seenIds = LinkedHashSet<String>()
        var pn = 1

        while (pn <= maxPages) {
            val resp = callApi(
                ctx = ctx,
                path = "/api/service/collect/4/list",
                params = linkedMapOf(
                    "userId" to uid,
                    "fromUid" to uid,
                    "pn" to pn.toString(),
                    "rn" to pageSize.toString(),
                ),
            )
            val dataAny = resp.opt("data")
            val rawItems = extractCollectionItems(dataAny, "playLists")
            if (rawItems.isEmpty()) break

            val previousSeen = seenIds.size
            for (item in rawItems) {
                // sourceType == 6 denotes collected albums on the shared collect/4 endpoint.
                if (item.optInt("sourceType", 4) == 6) continue
                val tile = parsePlaylistTile(item, isOwned = false, isLiked = false) ?: continue
                if (seenIds.add(tile.id)) {
                    collected.add(tile)
                }
            }

            val dataObj = dataAny as? JSONObject
            val total = if (dataObj != null && dataObj.has("total") && !dataObj.isNull("total")) {
                dataObj.optInt("total", -1)
            } else {
                -1
            }
            val pageEnd = pn * pageSize
            val hasMore = if (total >= 0) pageEnd < total else rawItems.size >= pageSize
            val filteredAdded = seenIds.size > previousSeen
            if (!hasMore || (rawItems.any { it.optInt("sourceType", 4) != 6 } && !filteredAdded)) {
                break
            }
            pn++
        }
        return collected
    }

    private fun extractCollectionItems(data: Any?, field: String): List<JSONObject> {
        val arr: JSONArray = when (data) {
            is JSONArray -> data
            is JSONObject -> {
                if (data.length() == 0) return emptyList()
                data.optJSONArray(field) ?: return emptyList()
            }
            else -> return emptyList()
        }
        val list = ArrayList<JSONObject>(arr.length())
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let(list::add)
        }
        return list
    }

    private fun parsePlaylistTile(
        item: JSONObject,
        isOwned: Boolean,
        isLiked: Boolean,
        isFeatured: Boolean = false,
    ): PlaylistTile? {
        val id = extractIdString(item, "id")
        if (!isValidMediaId(id)) return null

        val rawSource = if (item.has("sourceType") && !item.isNull("sourceType")) {
            item.optInt("sourceType", if (isOwned) 5 else 4)
        } else {
            if (isOwned) 5 else 4
        }
        val source = if (rawSource in 1..6) rawSource else 4
        val name = item.optCleanString("name").ifBlank { if (isLiked) "我喜欢的音乐" else "波点歌单" }
        val coverUrl = normalizeCoverUrl(item.optCleanString("pic")).ifBlank { null }
        val desc = firstNonBlank(
            item.optCleanString("description"),
            item.optCleanString("info"),
            item.optCleanString("desc"),
        ).replace('\r', ' ').replace('\n', ' ').trim()
        val trackCount = item.optInt("musicCount", item.optInt("musicCnt", 0)).coerceAtLeast(0)
        val subtitle = when {
            isLiked -> if (trackCount > 0) "波点我喜欢 · $trackCount 首" else "波点我喜欢"
            desc.isNotBlank() -> desc.take(48)
            trackCount > 0 -> "波点歌单 · $trackCount 首"
            else -> "波点音乐精选"
        }

        return PlaylistTile(
            id = "bodian_pl_${source}_$id",
            sourceType = MusicSourceType.BODIAN_MUSIC,
            title = name,
            subtitle = subtitle,
            coverUrl = coverUrl,
            trackCount = trackCount,
            accentColorHex = accentForKey(id),
            isFeaturedFrontLayer = isFeatured,
        )
    }

    private fun parseSongArray(arr: JSONArray?): List<TrackItem> {
        if (arr == null || arr.length() == 0) return emptyList()
        val list = ArrayList<TrackItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseSongObject(obj)?.let(list::add)
        }
        return list
    }

    private fun parseSongObject(item: JSONObject): TrackItem? {
        val songId = extractIdString(item, "id")
        if (!isValidMediaId(songId)) return null

        val title = item.optCleanString("songName")
            .ifBlank { item.optCleanString("name") }
            .ifBlank { "未知曲目" }
        val artist = parseArtistsString(item).ifBlank { "未知歌手" }
        val album = item.optCleanString("album").ifBlank { "单曲" }
        val coverUrl = normalizeCoverUrl(
            item.optCleanString("albumPic").ifBlank { item.optCleanString("pic") },
        ).ifBlank { null }
        val durationSec = item.optDouble("duration", 0.0)
        val durationMs = if (durationSec.isFinite() && durationSec > 0.0) {
            (durationSec * 1000.0).toLong()
        } else {
            0L
        }
        val freeSign = item.optCleanString("freeSign").ifBlank { item.optCleanString("fsig") }
        val headers = if (freeSign.isNotBlank()) {
            mapOf(HEADER_FREE_SIGN to freeSign)
        } else {
            emptyMap()
        }

        return TrackItem(
            id = "bodian_$songId",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sourceType = MusicSourceType.BODIAN_MUSIC,
            sourceRef = songId,
            providerLabel = MusicSourceType.BODIAN_MUSIC.shortLabel,
            coverUrl = coverUrl,
            paletteHint = paletteForKey(songId),
            httpHeaders = headers,
            numericSongId = songId.toLongOrNull() ?: 0L,
        )
    }

    private fun parseArtistsString(item: JSONObject): String {
        val artistsArr = item.optJSONArray("artists")
        if (artistsArr != null && artistsArr.length() > 0) {
            val names = ArrayList<String>(artistsArr.length())
            for (i in 0 until artistsArr.length()) {
                val artistObj = artistsArr.optJSONObject(i) ?: continue
                val name = artistObj.optCleanString("name")
                if (name.isNotBlank()) names.add(name)
            }
            if (names.isNotEmpty()) return names.joinToString(" / ")
        }
        return item.optCleanString("artist")
    }

    private fun qualityFallbackChain(requested: OnlineAudioQuality): List<QualitySpec> {
        val standard = QualitySpec("mp3", "128kmp3", OnlineAudioQuality.STANDARD.displayName)
        val exhigh = QualitySpec("mp3", "320kmp3", OnlineAudioQuality.EXHIGH.displayName)
        val lossless = QualitySpec("flac", "2000kflac", OnlineAudioQuality.LOSSLESS.displayName)
        return when (requested) {
            OnlineAudioQuality.LOSSLESS -> listOf(lossless, exhigh, standard)
            OnlineAudioQuality.EXHIGH -> listOf(exhigh, standard)
            OnlineAudioQuality.STANDARD -> listOf(standard)
        }
    }

    private fun extractTrackSongId(track: TrackItem): String {
        val candidates = listOf(
            track.sourceRef.trim().removePrefix("bodian_"),
            track.numericSongId.takeIf { it > 0L }?.toString().orEmpty(),
            track.id.trim().removePrefix("bodian_"),
        )
        return candidates.firstOrNull { isValidMediaId(it) }
            ?: throw BodianApiException(-1, "无效的波点曲目 ID: ${track.id}")
    }

    private fun extractDiscoverIndex(tileId: String): Int? = when {
        tileId.startsWith("bodian_discover_") -> tileId.removePrefix("bodian_discover_").toIntOrNull()
        tileId.startsWith("discover-") -> tileId.removePrefix("discover-").toIntOrNull()
        else -> null
    }

    private fun parsePlaylistSourceAndId(tileId: String): Pair<Int, String> {
        val match = PLAYLIST_TILE_ID_REGEX.matchEntire(tileId.trim())
        if (match != null) {
            return match.groupValues[1].toInt() to match.groupValues[2]
        }
        val stripped = tileId.trim()
            .removePrefix("bodian_pl_")
            .removePrefix("bodian_")
        return 4 to stripped
    }

    private fun validateAudioUrl(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "波点未返回有效的音频流 URL" }
        val uri = runCatching { URI(trimmed) }.getOrElse {
            throw BodianApiException(-1, "波点返回了格式错误的音频流 URL")
        }
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || !uri.userInfo.isNullOrEmpty() || uri.host.isNullOrBlank()) {
            throw BodianApiException(-1, "波点返回了不受支持的音频流 URL")
        }
        return uri.toString()
    }

    // -------------------------------------------------------------------------
    // Session, Identity, QR & Utility Helpers
    // -------------------------------------------------------------------------

    private data class VerifiedLoginIdentity(
        val uid: String,
        val nickname: String,
        val avatarUrl: String,
    )

    private fun extractVerifiedLoginIdentity(login: JSONObject): VerifiedLoginIdentity? {
        val user = login.optJSONObject("userInfo") ?: login.optJSONObject("user")
        val ids = listOfNotNull(
            extractIdString(login, "id").takeIf { it.isNotEmpty() },
            extractIdString(login, "uid").takeIf { it.isNotEmpty() },
            extractIdString(user, "id").takeIf { it.isNotEmpty() },
            extractIdString(user, "uid").takeIf { it.isNotEmpty() },
        )
        if (ids.isEmpty()) return null
        val primaryId = ids.first()
        if (!VALID_UID_REGEX.matches(primaryId) || ids.any { it != primaryId }) {
            return null
        }
        val nickname = firstNonBlank(
            user?.optCleanString("nickname").orEmpty(),
            login.optCleanString("nickname"),
        ).ifBlank { "波点用户 ${primaryId.takeLast(4)}" }
        val avatarUrl = normalizeCoverUrl(
            firstNonBlank(
                user?.optCleanString("headImg").orEmpty(),
                user?.optCleanString("avatarUrl").orEmpty(),
                login.optCleanString("headImg"),
                login.optCleanString("avatarUrl"),
            ),
        )
        return VerifiedLoginIdentity(uid = primaryId, nickname = nickname, avatarUrl = avatarUrl)
    }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateDeviceId(ctx: Context): String {
        val sp = prefs(ctx)
        val existing = sp.getString(KEY_DEVICE_ID, "").orEmpty().lowercase()
        if (DEVICE_ID_REGEX.matches(existing)) return existing
        return synchronized(DEVICE_ID_LOCK) {
            val recheck = sp.getString(KEY_DEVICE_ID, "").orEmpty().lowercase()
            if (DEVICE_ID_REGEX.matches(recheck)) {
                recheck
            } else {
                val bytes = ByteArray(16)
                SECURE_RANDOM.nextBytes(bytes)
                val generated = FoliaHashUtils.bytesToHexLower(bytes)
                sp.edit().putString(KEY_DEVICE_ID, generated).apply()
                generated
            }
        }
    }

    private fun readSavedSession(ctx: Context): SavedSession? {
        val sp = prefs(ctx)
        val uid = sp.getString(KEY_UID, "").orEmpty().trim()
        val token = sp.getString(KEY_TOKEN, "").orEmpty().trim()
        if (!VALID_UID_REGEX.matches(uid) || token.isEmpty()) return null
        return SavedSession(
            uid = uid,
            token = token,
            nickname = sp.getString(KEY_NICKNAME, "").orEmpty(),
            avatarUrl = sp.getString(KEY_AVATAR, "").orEmpty(),
        )
    }

    private fun saveSession(
        ctx: Context,
        uid: String,
        token: String,
        nickname: String,
        avatarUrl: String,
    ) {
        sessionRevision.incrementAndGet()
        prefs(ctx).edit()
            .putString(KEY_UID, uid)
            .putString(KEY_TOKEN, token)
            .putString(KEY_NICKNAME, nickname)
            .putString(KEY_AVATAR, avatarUrl)
            .apply()
    }

    private fun desktopHeaders(deviceId: String, session: SavedSession?): Map<String, String> =
        LinkedHashMap<String, String>(16).apply {
            put("User-Agent", "Dart/3.3 (dart:io)")
            put("plat", "win")
            put("channel", "W1")
            put("ver", "1.1.7")
            put("svrver", "13")
            put("api-ver", "application/json")
            put("brand", "Windows")
            put("net", "wifi")
            put("devid", deviceId)
            put("qimei36", deviceId)
            put("Content-Type", "application/json")
            put("Accept-Encoding", "gzip")
            if (session != null) {
                put("uid", session.uid)
                put("token", session.token)
            }
        }

    private fun pruneExpiredQrSessions(nowMs: Long) {
        val rev = sessionRevision.get()
        pendingQrSessions.entries.removeIf { (_, entry) ->
            entry.expiresAtMs <= nowMs || entry.revision != rev
        }
    }

    private fun renderQrPng(content: String, sizePx: Int): ByteArray {
        val hints = mapOf(EncodeHintType.MARGIN to 2)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                bitmap.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    private fun encodeFormQuery(params: Map<String, String>): String =
        params.entries.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
        }

    /**
     * Emits deterministic compact JSON matching JS `JSON.stringify` verbatim (no `\/` escaping
     * as Android's `org.json.JSONObject.toString()` does) so signed bodies match byte-for-byte.
     */
    private fun encodeJsonObject(fields: Map<String, Any>): String {
        val sb = StringBuilder(64)
        sb.append('{')
        var first = true
        for ((key, value) in fields) {
            if (!first) sb.append(',')
            first = false
            appendJsonString(sb, key)
            sb.append(':')
            when (value) {
                is Number, is Boolean -> sb.append(value.toString())
                else -> appendJsonString(sb, value.toString())
            }
        }
        sb.append('}')
        return sb.toString()
    }

    private fun appendJsonString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    val code = ch.code
                    sb.append("\\u")
                    sb.append(HEX_LOWER[(code ushr 12) and 0x0F])
                    sb.append(HEX_LOWER[(code ushr 8) and 0x0F])
                    sb.append(HEX_LOWER[(code ushr 4) and 0x0F])
                    sb.append(HEX_LOWER[code and 0x0F])
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
    }

    private fun parseManualPairs(raw: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        val cleanedPrefix = raw.trim().let {
            if (it.startsWith("cookie:", ignoreCase = true)) it.substring(7).trim() else it
        }
        val normalized = cleanedPrefix.replace('\r', '\n')
        val delimiter = if (normalized.contains(';') || normalized.contains('\n')) {
            Regex("""[;\n]+""")
        } else {
            Regex("""[&]+""")
        }
        for (part in normalized.split(delimiter)) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) continue
            val key = trimmed.substring(0, eqIdx).trim().trim('"', '\'')
            val value = trimmed.substring(eqIdx + 1).trim().trim('"', '\'')
            if (key.isNotEmpty() && value.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    private fun findCaseInsensitive(map: Map<String, String>, key: String): String =
        FoliaCookieUtils.extractCookieValue(map, key).orEmpty()

    private fun safeUrlDecode(value: String): String =
        if (value.isEmpty()) "" else runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value).trim()

    private fun extractIdString(obj: JSONObject?, key: String): String {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return ""
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is Number -> {
                val asLong = raw.toLong()
                if (raw.toDouble() == asLong.toDouble()) asLong.toString() else ""
            }
            else -> raw.toString().trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
        }
    }

    private fun isValidMediaId(id: String): Boolean =
        VALID_MEDIA_ID_REGEX.matches(id) && !ALL_ZEROS_REGEX.matches(id)

    private fun firstNonBlank(vararg values: String): String =
        values.firstOrNull { it.isNotBlank() }.orEmpty()

    private fun sanitizeHeaderToken(value: String): String =
        value.replace("\r", "").replace("\n", "")

    private fun accentForKey(key: String): Long =
        ACCENT_COLORS[(key.hashCode() and 0x7FFFFFFF) % ACCENT_COLORS.size]

    private fun paletteForKey(key: String): ThemePaletteId =
        PALETTE_CYCLE[(key.hashCode() and 0x7FFFFFFF) % PALETTE_CYCLE.size]
}
