package com.example.foliaspatial.p7f3a9c12.sources.netease

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.foliaspatial.p7f3a9c12.lyrics.YrcParser
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.OnlineAccountSession
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.optCleanString
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.random.Random

data class NetEaseResolvedAudio(
    val url: String,
    val isFreeTrial: Boolean = false,
)

data class QrPollResult(
    val code: Int,
    val message: String,
    val session: OnlineAccountSession? = null,
)

/**
 * Standalone NetEase Cloud Music client speaking verified Android EAPI directly
 * to `https://interface3.music.163.com`.
 */
class NetEaseStandaloneClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val formMedia = "application/x-www-form-urlencoded".toMediaType()

    private data class EapiResponse(
        val json: JSONObject,
        val setCookies: List<String>,
    )

    fun hasSavedCookie(ctx: Context): Boolean = getSavedAccount(ctx).loggedIn

    fun getSavedAccount(ctx: Context): OnlineAccountSession {
        val prefs = prefs(ctx)
        val cookie = prefs.getString(KEY_COOKIE, "").orEmpty()
        val uid = prefs.getString(KEY_UID, "").orEmpty()
        val nickname = prefs.getString(KEY_NICKNAME, "").orEmpty()
        val avatar = prefs.getString(KEY_AVATAR, "").orEmpty().ifBlank { null }
        val loggedIn = cookie.contains("MUSIC_U=") && uid.isNotBlank()
        return OnlineAccountSession(
            platform = QrLoginPlatform.NETEASE,
            loggedIn = loggedIn,
            userId = if (loggedIn) uid else "",
            nickname = if (loggedIn && nickname.isNotBlank()) nickname else GUEST_NICKNAME,
            avatarUrl = if (loggedIn) avatar else null,
        )
    }

    suspend fun applyManualCookie(ctx: Context, rawCookie: String): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = parseManualCookie(rawCookie)
                if (normalized.isEmpty()) {
                    throw IllegalArgumentException("Cookie 不能为空")
                }
                val merged = mergeCookies(prefs(ctx).getString(KEY_COOKIE, "").orEmpty(), normalized)
                prefs(ctx).edit().putString(KEY_COOKIE, merged).apply()
                fetchAccountProfile(ctx).getOrElse {
                    getSavedAccount(ctx)
                }
            }
        }

    suspend fun fetchAccountProfile(ctx: Context): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/nuser/account/get",
                    apiPath = "/api/nuser/account/get",
                    payload = JSONObject(),
                )
                val profile = resp.json.optJSONObject("profile")
                val account = resp.json.optJSONObject("account")
                val uid = profile?.optLong("userId", 0L)?.takeIf { it > 0L }?.toString()
                    ?: account?.optLong("id", 0L)?.takeIf { it > 0L }?.toString()
                    ?: ""
                val nickname = profile?.optCleanString("nickname").orEmpty()
                val avatar = profile?.optCleanString("avatarUrl")?.takeIf { it.isNotBlank() }?.let(::upgradeHttps)

                val savedCookie = prefs(ctx).getString(KEY_COOKIE, "").orEmpty()
                val loggedIn = uid.isNotBlank() && savedCookie.contains("MUSIC_U=")
                if (loggedIn) {
                    prefs(ctx).edit()
                        .putString(KEY_UID, uid)
                        .putString(KEY_NICKNAME, nickname.ifBlank { "网易云用户" })
                        .putString(KEY_AVATAR, avatar.orEmpty())
                        .apply()
                }
                OnlineAccountSession(
                    platform = QrLoginPlatform.NETEASE,
                    loggedIn = loggedIn,
                    userId = if (loggedIn) uid else "",
                    nickname = if (loggedIn) nickname.ifBlank { "网易云用户" } else GUEST_NICKNAME,
                    avatarUrl = if (loggedIn) avatar else null,
                )
            }
        }

    fun logout(ctx: Context): OnlineAccountSession {
        prefs(ctx).edit().clear().apply()
        return OnlineAccountSession(
            platform = QrLoginPlatform.NETEASE,
            loggedIn = false,
            userId = "",
            nickname = GUEST_NICKNAME,
            avatarUrl = null,
        )
    }

    suspend fun startQrLogin(ctx: Context): Result<Pair<String, ByteArray>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("type", 1)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/login/qrcode/unikey",
                    apiPath = "/api/login/qrcode/unikey",
                    payload = payload,
                )
                val unikey = resp.json.optCleanString("unikey")
                if (unikey.isEmpty()) {
                    throw IllegalStateException("未能获取网易云二维码 unikey")
                }
                val qrUrl = "https://music.163.com/login?codekey=$unikey"
                val pngBytes = renderQrPng(qrUrl, 280)
                unikey to pngBytes
            }
        }

    suspend fun checkQrLogin(ctx: Context, unikey: String): Result<QrPollResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("key", unikey)
                    .put("type", 1)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/login/qrcode/client/login",
                    apiPath = "/api/login/qrcode/client/login",
                    payload = payload,
                )
                val code = resp.json.optInt("code", -1)
                when (code) {
                    800 -> QrPollResult(800, "二维码已过期，请点击刷新")
                    801 -> QrPollResult(801, "请使用网易云音乐 App 扫码")
                    802 -> QrPollResult(802, "已扫码，请在手机上确认登录")
                    803 -> {
                        val existing = prefs(ctx).getString(KEY_COOKIE, "").orEmpty()
                        val fromHeaders = extractCookieMapFromSetHeaders(resp.setCookies)
                        val fromBody = parseManualCookie(resp.json.optCleanString("cookie"))
                        val merged = mergeCookies(mergeCookies(existing, fromBody), fromHeaders)
                        prefs(ctx).edit().putString(KEY_COOKIE, merged).apply()

                        val profile = fetchAccountProfile(ctx).getOrElse {
                            val fallback = getSavedAccount(ctx)
                            fallback.copy(loggedIn = merged.contains("MUSIC_U="))
                        }
                        QrPollResult(
                            code = 803,
                            message = "登录成功：${profile.nickname}",
                            session = profile,
                        )
                    }
                    else -> QrPollResult(
                        code = code,
                        message = resp.json.optCleanString("message", "等待扫码状态 ($code)"),
                    )
                }
            }
        }

    suspend fun fetchRecommendTiles(ctx: Context, limit: Int = 24): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("limit", limit)
                    .put("total", true)
                    .put("n", limit)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/personalized/playlist",
                    apiPath = "/api/personalized/playlist",
                    payload = payload,
                )
                val arr = resp.json.optJSONArray("result") ?: JSONArray()
                mapPlaylistArray(arr, limit = limit, isToplist = false)
            }
        }

    suspend fun fetchToplistTiles(ctx: Context, limit: Int = 18): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/toplist",
                    apiPath = "/api/toplist",
                    payload = JSONObject(),
                )
                val arr = resp.json.optJSONArray("list") ?: JSONArray()
                mapPlaylistArray(arr, limit = limit, isToplist = true)
            }
        }

    suspend fun fetchUserPlaylistTiles(ctx: Context): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            val uid = prefs(ctx).getString(KEY_UID, "").orEmpty()
            if (uid.isBlank() || !getSavedAccount(ctx).loggedIn) {
                return@withContext fetchRecommendTiles(ctx)
            }
            runCatching {
                val payload = JSONObject()
                    .put("uid", uid)
                    .put("limit", 30)
                    .put("offset", 0)
                    .put("includeVideo", false)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/user/playlist",
                    apiPath = "/api/user/playlist",
                    payload = payload,
                )
                val arr = resp.json.optJSONArray("playlist") ?: JSONArray()
                mapPlaylistArray(arr, limit = 30, isToplist = false)
            }.recoverCatching {
                fetchRecommendTiles(ctx).getOrThrow()
            }
        }

    suspend fun fetchDailySongs(ctx: Context): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            val account = getSavedAccount(ctx)
            if (account.loggedIn) {
                val dailyResult = runCatching {
                    val resp = postEapi(
                        ctx = ctx,
                        eapiPath = "/eapi/v3/discovery/recommend/songs",
                        apiPath = "/api/v3/discovery/recommend/songs",
                        payload = JSONObject(),
                    )
                    val songs = resp.json.optJSONObject("data")?.optJSONArray("dailySongs") ?: JSONArray()
                    mapSongArray(songs)
                }
                val list = dailyResult.getOrNull().orEmpty()
                if (list.isNotEmpty()) return@withContext Result.success(list)
            }
            runCatching {
                val payload = JSONObject()
                    .put("type", "recommend")
                    .put("limit", 30)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/personalized/newsong",
                    apiPath = "/api/personalized/newsong",
                    payload = payload,
                )
                val arr = resp.json.optJSONArray("result") ?: JSONArray()
                val tracks = mutableListOf<TrackItem>()
                for (i in 0 until arr.length()) {
                    val entry = arr.optJSONObject(i) ?: continue
                    val songObj = entry.optJSONObject("song") ?: entry
                    val track = mapSongJson(songObj, fallbackCover = entry.optCleanString("picUrl"))
                    if (track != null) tracks.add(track)
                }
                tracks
            }
        }

    suspend fun fetchPersonalFm(ctx: Context): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            val fmResult = runCatching {
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/v1/radio/get",
                    apiPath = "/api/v1/radio/get",
                    payload = JSONObject(),
                )
                val arr = resp.json.optJSONArray("data") ?: JSONArray()
                mapSongArray(arr)
            }
            val list = fmResult.getOrNull().orEmpty()
            if (list.isNotEmpty()) {
                Result.success(list)
            } else {
                fetchDailySongs(ctx)
            }
        }

    suspend fun fetchPlaylistTracks(ctx: Context, playlistId: String): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("id", playlistId)
                    .put("n", 60)
                    .put("s", 0)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/v6/playlist/detail",
                    apiPath = "/api/v6/playlist/detail",
                    payload = payload,
                )
                val tracksArr = resp.json.optJSONObject("playlist")?.optJSONArray("tracks") ?: JSONArray()
                mapSongArray(tracksArr)
            }
        }

    suspend fun searchSongs(ctx: Context, query: String, limit: Int = 25): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("s", query.trim())
                    .put("type", 1)
                    .put("limit", limit)
                    .put("offset", 0)
                    .put("total", true)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/cloudsearch/pc",
                    apiPath = "/api/cloudsearch/pc",
                    payload = payload,
                )
                val songsArr = resp.json.optJSONObject("result")?.optJSONArray("songs") ?: JSONArray()
                mapSongArray(songsArr)
            }
        }

    suspend fun searchPlaylists(ctx: Context, query: String, limit: Int = 18): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("s", query.trim())
                    .put("type", 1000)
                    .put("limit", limit)
                    .put("offset", 0)
                    .put("total", true)
                val resp = postEapi(
                    ctx = ctx,
                    eapiPath = "/eapi/cloudsearch/pc",
                    apiPath = "/api/cloudsearch/pc",
                    payload = payload,
                )
                val arr = resp.json.optJSONObject("result")?.optJSONArray("playlists") ?: JSONArray()
                mapPlaylistArray(arr, limit = limit, isToplist = false)
            }
        }

    private val noRedirectClient: OkHttpClient by lazy {
        http.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    suspend fun resolveAudioStream(
        ctx: Context,
        songId: Long,
        quality: OnlineAudioQuality = OnlineAudioQuality.EXHIGH,
    ): Result<NetEaseResolvedAudio> =
        withContext(Dispatchers.IO) {
            runCatching {
                val levels = when (quality) {
                    OnlineAudioQuality.LOSSLESS -> listOf("lossless" to "flac", "exhigh" to "mp3", "standard" to "mp3")
                    OnlineAudioQuality.EXHIGH -> listOf("exhigh" to "mp3", "standard" to "mp3")
                    OnlineAudioQuality.STANDARD -> listOf("standard" to "mp3")
                }
                for ((level, encodeType) in levels) {
                    val payload = JSONObject()
                        .put("ids", "[$songId]")
                        .put("level", level)
                        .put("encodeType", encodeType)
                    val resp = postEapi(
                        ctx = ctx,
                        eapiPath = "/eapi/song/enhance/player/url/v1",
                        apiPath = "/api/song/enhance/player/url/v1",
                        payload = payload,
                    )
                    val dataObj = resp.json.optJSONArray("data")?.optJSONObject(0)
                    val rawUrl = dataObj?.optCleanString("url").orEmpty()
                    if (rawUrl.isNotEmpty() && rawUrl != "null") {
                        val isTrial = dataObj?.optJSONObject("freeTrialInfo") != null
                        return@runCatching NetEaseResolvedAudio(
                            url = upgradeHttps(rawUrl),
                            isFreeTrial = isTrial,
                        )
                    }
                }

                // Probe outer redirect without blindly returning a 404 HTML page to MediaPlayer.
                val outerUrl = "https://music.163.com/song/media/outer/url?id=$songId.mp3"
                val probed = runCatching {
                    val req = Request.Builder()
                        .url(outerUrl)
                        .header("User-Agent", USER_AGENT)
                        .header("Referer", "https://music.163.com/")
                        .head()
                        .build()
                    noRedirectClient.newCall(req).execute().use { r ->
                        val loc = r.header("Location").orEmpty().trim()
                        if (r.code in 300..399 && loc.isNotEmpty() && !loc.contains("/404")) {
                            upgradeHttps(loc)
                        } else {
                            ""
                        }
                    }
                }.getOrDefault("")
                if (probed.isNotEmpty()) {
                    NetEaseResolvedAudio(url = probed, isFreeTrial = false)
                } else {
                    error("该曲目需网易云 VIP 或暂无音源")
                }
            }
        }

    suspend fun fetchLyrics(
        ctx: Context,
        songId: Long,
        durationMs: Long = 240_000L,
    ): Result<Pair<List<LyricLine>, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("id", songId)
                .put("cp", false)
                .put("lv", 0)
                .put("tv", 0)
                .put("yv", 0)
                .put("rv", 0)
                .put("kv", 0)
                .put("ytv", 0)
                .put("yrv", 0)
            val resp = postEapi(
                ctx = ctx,
                eapiPath = "/eapi/song/lyric/v1",
                apiPath = "/api/song/lyric/v1",
                payload = payload,
            )
            val root = resp.json
            val yrc = root.optJSONObject("yrc")?.optLyricString("lyric")
            val lrc = root.optJSONObject("lrc")?.optLyricString("lyric")
            val tlyric = root.optJSONObject("tlyric")?.optLyricString("lyric").takeUnless { it.isNullOrBlank() }
                ?: root.optJSONObject("ytlrc")?.optLyricString("lyric")
            val romalrc = root.optJSONObject("romalrc")?.optLyricString("lyric").takeUnless { it.isNullOrBlank() }
                ?: root.optJSONObject("yromalrc")?.optLyricString("lyric")
            YrcParser.parseNetEaseLyrics(
                yrc = yrc,
                lrc = lrc,
                tlyric = tlyric,
                romalrc = romalrc,
                durationMs = durationMs,
            )
        }
    }

    private fun postEapi(
        ctx: Context,
        eapiPath: String,
        apiPath: String,
        payload: JSONObject,
    ): EapiResponse {
        val savedCookie = prefs(ctx).getString(KEY_COOKIE, "").orEmpty()
        val cookieMap = linkedMapOf(
            "osver" to "14",
            "deviceId" to DEVICE_ID,
            "os" to "android",
            "appver" to APP_VER,
            "versioncode" to VERSION_CODE,
            "mobilename" to MOBILE_NAME,
            "channel" to CHANNEL,
        )
        val requestId = "${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}"
        cookieMap["requestId"] = requestId
        cookieMap.putAll(parseCookieMap(savedCookie))

        val csrf = cookieMap["__csrf"].orEmpty()
        val headerObj = JSONObject()
            .put("osver", cookieMap["osver"] ?: "14")
            .put("deviceId", cookieMap["deviceId"] ?: DEVICE_ID)
            .put("os", cookieMap["os"] ?: "android")
            .put("appver", cookieMap["appver"] ?: APP_VER)
            .put("versioncode", cookieMap["versioncode"] ?: VERSION_CODE)
            .put("mobilename", cookieMap["mobilename"] ?: MOBILE_NAME)
            .put("buildver", (System.currentTimeMillis() / 1000L).toString())
            .put("resolution", "1920x1080")
            .put("__csrf", csrf)
            .put("channel", cookieMap["channel"] ?: CHANNEL)
            .put("requestId", requestId)
        cookieMap["MUSIC_U"]?.takeIf { it.isNotBlank() }?.let { headerObj.put("MUSIC_U", it) }

        val fullPayload = JSONObject(payload.toString())
            .put("header", headerObj)
        val params = encryptEapiParams(apiPath, fullPayload.toString())

        val cookieHeader = cookieMap.entries.joinToString("; ") { (k, v) -> "$k=$v" }
        val request = Request.Builder()
            .url("$BASE_URL$eapiPath")
            .header("User-Agent", USER_AGENT)
            .header("Cookie", cookieHeader)
            .header("Referer", "https://music.163.com/")
            .post("params=$params".toRequestBody(formMedia))
            .build()

        http.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("NetEase EAPI HTTP ${response.code}: $eapiPath")
            }
            val json = runCatching { JSONObject(bodyStr) }.getOrElse {
                throw IllegalStateException("NetEase EAPI 返回非 JSON 内容: $eapiPath")
            }
            return EapiResponse(
                json = json,
                setCookies = response.headers("Set-Cookie"),
            )
        }
    }

    private fun mapPlaylistArray(
        arr: JSONArray,
        limit: Int,
        isToplist: Boolean,
    ): List<PlaylistTile> {
        val count = minOf(arr.length(), limit)
        val featuredCount = max(1, (count * 0.35).toInt())
        val out = mutableListOf<PlaylistTile>()
        for (i in 0 until count) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optLong("id", 0L).takeIf { it > 0L }?.toString()
                ?: obj.optCleanString("id").takeIf { it.isNotBlank() }
                ?: continue
            val title = obj.optCleanString("name", "未命名歌单")
            val rawCover = obj.optCleanString("picUrl").ifBlank { obj.optCleanString("coverImgUrl") }
            val coverUrl = rawCover.takeIf { it.isNotBlank() }?.let { withImageParam(it, "400y400") }
            val playCount = obj.optLong("playCount", 0L)
            val trackCount = obj.optInt("trackCount", 0)
            val updateFrequency = obj.optCleanString("updateFrequency")
            val copywriter = obj.optCleanString("copywriter")
            val subtitle = when {
                updateFrequency.isNotEmpty() -> updateFrequency
                copywriter.isNotEmpty() -> copywriter
                playCount > 0L -> formatPlayCount(playCount)
                trackCount > 0 -> "$trackCount 首歌曲"
                else -> if (isToplist) "网易云榜单" else "个人歌单"
            }
            out.add(
                PlaylistTile(
                    id = id,
                    sourceType = MusicSourceType.NETEASE_CLOUD,
                    title = title,
                    subtitle = subtitle,
                    coverUrl = coverUrl,
                    trackCount = trackCount,
                    playCount = playCount,
                    accentColorHex = ACCENT_PALETTE[i % ACCENT_PALETTE.size],
                    isFeaturedFrontLayer = i < featuredCount,
                    isToplist = isToplist,
                )
            )
        }
        return out
    }

    private fun mapSongArray(arr: JSONArray): List<TrackItem> {
        val out = mutableListOf<TrackItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val track = mapSongJson(obj)
            if (track != null) out.add(track)
        }
        return out
    }

    private fun mapSongJson(obj: JSONObject, fallbackCover: String? = null): TrackItem? {
        val id = obj.optLong("id", 0L)
        if (id <= 0L) return null
        val title = obj.optCleanString("name", "未知曲目")
        val artistsArr = obj.optJSONArray("ar") ?: obj.optJSONArray("artists")
        val artist = if (artistsArr != null && artistsArr.length() > 0) {
            (0 until artistsArr.length())
                .mapNotNull { artistsArr.optJSONObject(it)?.optCleanString("name")?.takeIf { n -> n.isNotBlank() } }
                .joinToString(" / ")
                .ifBlank { "未知歌手" }
        } else {
            "未知歌手"
        }
        val albumObj = obj.optJSONObject("al") ?: obj.optJSONObject("album")
        val album = albumObj?.optCleanString("name").orEmpty().ifBlank { "未知专辑" }
        val rawCover = albumObj?.optCleanString("picUrl").orEmpty()
            .ifBlank { obj.optCleanString("picUrl") }
            .ifBlank { fallbackCover.orEmpty().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty() }
        val coverUrl = rawCover.takeIf { it.isNotBlank() }?.let { withImageParam(it, "500y500") }
        val durationMs = obj.optLong("dt", obj.optLong("duration", 240_000L))
            .takeIf { it > 0L } ?: 240_000L

        return TrackItem(
            id = "ne_$id",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sourceType = MusicSourceType.NETEASE_CLOUD,
            sourceRef = id.toString(),
            providerLabel = "NETEASE",
            coverUrl = coverUrl,
            httpHeaders = DEFAULT_MEDIA_HEADERS,
            numericSongId = id,
        )
    }

    private fun JSONObject.optLyricString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val raw = optString(key, "")
        return if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) null else raw
    }

    private fun renderQrPng(content: String, sizePx: Int): ByteArray {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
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

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun parseCookieMap(raw: String): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        if (raw.isBlank()) return map
        raw.split(';').forEach { part ->
            val trimmed = part.trim()
            if (trimmed.isEmpty()) return@forEach
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) return@forEach
            val key = trimmed.substring(0, eqIdx).trim()
            val value = trimmed.substring(eqIdx + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty() && !value.equals("deleted", ignoreCase = true)) {
                map[key] = value
            }
        }
        return map
    }

    private fun parseManualCookie(raw: String): Map<String, String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyMap()
        if (!trimmed.contains('=')) {
            return mapOf("MUSIC_U" to trimmed)
        }
        return parseCookieMap(trimmed)
    }

    private fun extractCookieMapFromSetHeaders(headers: List<String>): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        headers.forEach { header ->
            val pair = header.substringBefore(';').trim()
            val eqIdx = pair.indexOf('=')
            if (eqIdx <= 0) return@forEach
            val key = pair.substring(0, eqIdx).trim()
            val value = pair.substring(eqIdx + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty() && !value.equals("deleted", ignoreCase = true)) {
                map[key] = value
            }
        }
        return map
    }

    private fun mergeCookies(existing: String, updates: Map<String, String>): String {
        val map = parseCookieMap(existing)
        updates.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) map[k] = v
        }
        return map.entries.joinToString("; ") { (k, v) -> "$k=$v" }
    }

    private fun mergeCookies(existing: String, updates: String): String =
        mergeCookies(existing, parseCookieMap(updates))

    private fun upgradeHttps(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true)) {
            "https://${trimmed.substring(7)}"
        } else {
            trimmed
        }
    }

    private fun withImageParam(url: String, paramSize: String): String {
        val httpsUrl = upgradeHttps(url)
        if (httpsUrl.contains("param=")) return httpsUrl
        val sep = if (httpsUrl.contains('?')) '&' else '?'
        return "$httpsUrl${sep}param=$paramSize"
    }

    private fun formatPlayCount(count: Long): String = when {
        count >= 100_000_000L -> String.format("%.1f亿次播放", count / 100_000_000.0)
        count >= 10_000L -> String.format("%.1f万次播放", count / 10_000.0)
        else -> "${count}次播放"
    }

    companion object {
        private const val BASE_URL = "https://interface3.music.163.com"
        private const val EAPI_KEY = "e82ckenh8dichen8"
        private const val EAPI_DELIM = "-36cd479b6b5-"
        private const val PREFS_NAME = "folia_netease_auth"
        private const val KEY_COOKIE = "cookie"
        private const val KEY_UID = "uid"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_AVATAR = "avatar"
        private const val GUEST_NICKNAME = "游客模式（点击网页登录）"

        private const val DEVICE_ID = "foliaspatial0001"
        private const val APP_VER = "8.20.20"
        private const val VERSION_CODE = "8020020"
        private const val MOBILE_NAME = "PICOSpacePro"
        private const val CHANNEL = "offical"
        private const val USER_AGENT =
            "NeteaseMusic/8.20.20(8020020);Dalvik/2.1.0 (Linux; U; Android 14; PICO Space Pro)"

        private val DEFAULT_MEDIA_HEADERS = mapOf(
            "User-Agent" to "Mozilla/5.0",
            "Referer" to "https://music.163.com/",
        )

        private val ACCENT_PALETTE = longArrayOf(
            0xFF70D6FF,
            0xFFFF9EC4,
            0xFFFFBA6B,
            0xFF5EEAD4,
            0xFFF5B841,
            0xFF818CF8,
        )

        /**
         * Deterministic NetEase EAPI AES-128-ECB parameter encryption.
         */
        fun encryptEapiParams(apiPath: String, jsonText: String): String {
            val message = "nobody${apiPath}use${jsonText}md5forencrypt"
            val digest = md5HexLower(message)
            val payload = "${apiPath}${EAPI_DELIM}${jsonText}${EAPI_DELIM}${digest}"

            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            val secretKey = SecretKeySpec(EAPI_KEY.toByteArray(Charsets.UTF_8), "AES")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encrypted = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
            return encrypted.toHexUpper()
        }

        private fun md5HexLower(input: String): String {
            val md = MessageDigest.getInstance("MD5")
            val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                sb.append(HEX_LOWER[v ushr 4])
                sb.append(HEX_LOWER[v and 0x0F])
            }
            return sb.toString()
        }

        private fun ByteArray.toHexUpper(): String {
            val sb = StringBuilder(size * 2)
            for (b in this) {
                val v = b.toInt() and 0xFF
                sb.append(HEX_UPPER[v ushr 4])
                sb.append(HEX_UPPER[v and 0x0F])
            }
            return sb.toString()
        }

        private val HEX_LOWER = "0123456789abcdef".toCharArray()
        private val HEX_UPPER = "0123456789ABCDEF".toCharArray()
    }
}
