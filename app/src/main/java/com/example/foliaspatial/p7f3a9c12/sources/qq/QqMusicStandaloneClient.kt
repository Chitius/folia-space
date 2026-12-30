package com.example.foliaspatial.p7f3a9c12.sources.qq

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.lyrics.QrcDecryptor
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil

data class QqQrPollResult(
    val code: Int,
    val message: String,
    val session: OnlineAccountSession? = null,
)

/**
 * Standalone QQ Music client using verified qqmusiclight musicu.fcg endpoints,
 * ptlogin2 QR authentication, and QRC 3DES+zlib word-by-word lyric decryption.
 */
object QqMusicStandaloneClient {

    private const val PREFS_NAME = "folia_qq_auth"
    private const val KEY_COOKIE = "cookie"
    private const val KEY_UIN = "uin"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR = "avatar"

    private const val MUSICU_URL = "https://u.y.qq.com/cgi-bin/musicu.fcg"
    private const val DEFAULT_GUID = "1429839143"
    private const val DEFAULT_UA =
        "Mozilla/5.0 (Linux; Android 15; 24122RKC7C) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
    private val DEFAULT_AUDIO_HEADERS = mapOf(
        "User-Agent" to "Mozilla/5.0",
        "Referer" to "https://y.qq.com/",
    )

    private val ACCENT_COLORS = longArrayOf(
        0xFF34D399L,
        0xFF60A5FAL,
        0xFF2DD4BFL,
        0xFFFBBF24L,
        0xFFA78BFAL,
        0xFFFB7185L,
    )

    private val PTUICB_REGEX = Regex("""ptuiCB\((.*)\)""", RegexOption.DOT_MATCHES_ALL)
    private val PTUICB_ARG_REGEX = Regex("""'((?:\\.|[^'])*)'""")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val noRedirectClient = httpClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /**
     * Standard ptlogin2 hash33 token derived from the `qrsig` cookie.
     */
    fun ptqrtoken(qrsig: String): Int {
        var e = 0
        for (ch in qrsig) {
            e += (e shl 5) + ch.code
        }
        return e and 0x7fffffff
    }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSavedCookie(ctx: Context): Boolean = getSavedAccount(ctx).loggedIn

    fun getSavedAccount(ctx: Context): OnlineAccountSession {
        val sp = prefs(ctx)
        val cookie = sp.getString(KEY_COOKIE, "").orEmpty()
        val uin = sp.getString(KEY_UIN, "").orEmpty()
        val loggedIn = cookie.isNotBlank() && uin.isNotBlank() && uin != "0"
        return if (loggedIn) {
            val nickname = sp.getString(KEY_NICKNAME, "").orEmpty().ifBlank { "QQ 用户 ${uin.takeLast(4)}" }
            val avatar = sp.getString(KEY_AVATAR, "").orEmpty().ifBlank { "https://q1.qlogo.cn/g?b=qq&nk=$uin&s=640" }
            OnlineAccountSession(
                platform = QrLoginPlatform.QQ,
                loggedIn = true,
                userId = uin,
                nickname = nickname,
                avatarUrl = avatar,
            )
        } else {
            OnlineAccountSession(platform = QrLoginPlatform.QQ)
        }
    }

    suspend fun applyManualCookie(ctx: Context, rawCookie: String): Result<OnlineAccountSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = rawCookie.replace("\r", " ").replace("\n", "; ").trim()
                require(normalized.isNotBlank()) { "Cookie 不能为空" }
                val cookieMap = parseCookieHeader(normalized)
                val uin = extractUinFromCookies(cookieMap)
                require(uin.isNotBlank()) { "Cookie 中未找到有效的 uin / p_uin" }
                val cookieString = formatCookieMap(cookieMap)
                val avatar = "https://q1.qlogo.cn/g?b=qq&nk=$uin&s=640"
                val existingNick = prefs(ctx).getString(KEY_NICKNAME, "").orEmpty()
                val nickname = existingNick.ifBlank { "QQ 用户 ${uin.takeLast(4)}" }
                prefs(ctx).edit()
                    .putString(KEY_COOKIE, cookieString)
                    .putString(KEY_UIN, uin)
                    .putString(KEY_NICKNAME, nickname)
                    .putString(KEY_AVATAR, avatar)
                    .apply()
                getSavedAccount(ctx)
            }
        }

    fun logout(ctx: Context): OnlineAccountSession {
        prefs(ctx).edit().clear().apply()
        return OnlineAccountSession(platform = QrLoginPlatform.QQ)
    }

    suspend fun startQrLogin(ctx: Context): Result<Pair<String, ByteArray>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://ssl.ptlogin2.qq.com/ptqrshow" +
                "?appid=716027609&e=2&l=M&s=4&d=72&v=4&t=${Math.random()}&daid=383&pt_3rd_aid=100497308"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DEFAULT_UA)
                .header("Referer", "https://xui.ptlogin2.qq.com/")
                .get()
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("获取 QQ 二维码失败: HTTP ${resp.code}")
                val setCookies = collectSetCookies(resp.headers("Set-Cookie"))
                val qrsig = setCookies["qrsig"].orEmpty()
                if (qrsig.isBlank()) error("响应中未返回 qrsig")
                val pngBytes = resp.body?.bytes() ?: error("二维码图片为空")
                if (pngBytes.isEmpty()) error("二维码图片为空")
                qrsig to pngBytes
            }
        }
    }

    suspend fun checkQrLogin(ctx: Context, qrsig: String): Result<QqQrPollResult> = withContext(Dispatchers.IO) {
        runCatching {
            val token = ptqrtoken(qrsig)
            val action = "0-0-${System.currentTimeMillis()}"
            val url = "https://ssl.ptlogin2.qq.com/ptqrlogin" +
                "?u1=https%3A%2F%2Fy.qq.com%2F" +
                "&ptqrtoken=$token&ptredirect=0&h=1&t=1&g=1&from_ui=1&ptlang=2052" +
                "&action=$action&js_ver=23111510&js_type=1&login_sig=&pt_uistyle=40" +
                "&aid=716027609&daid=383&pt_3rd_aid=100497308&"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DEFAULT_UA)
                .header("Referer", "https://xui.ptlogin2.qq.com/")
                .header("Cookie", "qrsig=$qrsig")
                .get()
                .build()

            val mergedCookies = linkedMapOf<String, String>()
            val bodyText: String
            noRedirectClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("轮询扫码状态失败: HTTP ${resp.code}")
                mergedCookies.putAll(collectSetCookies(resp.headers("Set-Cookie")))
                bodyText = resp.body?.string().orEmpty()
            }

            val cbArgs = parsePtuiCb(bodyText) ?: error("无法解析 ptlogin2 响应")
            val code = cbArgs.getOrNull(0)?.toIntOrNull() ?: -1
            val redirectUrl = cbArgs.getOrNull(2).orEmpty()
            val message = cbArgs.getOrNull(4).orEmpty().ifBlank {
                when (code) {
                    66 -> "二维码未失效，请使用手机 QQ 扫码"
                    67 -> "二维码认证中，请在手机上确认登录"
                    65 -> "二维码已失效，请刷新二维码"
                    0 -> "登录成功"
                    else -> "扫码状态未知 ($code)"
                }
            }
            val nicknameArg = cbArgs.getOrNull(5).orEmpty()

            if (code != 0) {
                return@runCatching QqQrPollResult(code = code, message = message)
            }

            // Follow ptlogin2 redirect chain manually to keep every Set-Cookie header
            var nextUrl = redirectUrl
            var hops = 0
            while (nextUrl.startsWith("http") && hops < 5) {
                val rReq = Request.Builder()
                    .url(nextUrl)
                    .header("User-Agent", DEFAULT_UA)
                    .header("Referer", "https://y.qq.com/")
                    .apply {
                        if (mergedCookies.isNotEmpty()) header("Cookie", formatCookieMap(mergedCookies))
                    }
                    .get()
                    .build()
                val location = runCatching {
                    noRedirectClient.newCall(rReq).execute().use { rResp ->
                        mergedCookies.putAll(collectSetCookies(rResp.headers("Set-Cookie")))
                        rResp.header("Location").orEmpty()
                    }
                }.getOrDefault("")
                if (location.isBlank()) break
                nextUrl = if (location.startsWith("http")) location else ""
                hops++
            }

            val uin = extractUinFromCookies(mergedCookies)
            if (uin.isBlank()) {
                error("扫码成功但未获取到 QQ uin")
            }
            val nickname = nicknameArg.ifBlank { "QQ 用户 ${uin.takeLast(4)}" }
            val avatar = "https://q1.qlogo.cn/g?b=qq&nk=$uin&s=640"
            prefs(ctx).edit()
                .putString(KEY_COOKIE, formatCookieMap(mergedCookies))
                .putString(KEY_UIN, uin)
                .putString(KEY_NICKNAME, nickname)
                .putString(KEY_AVATAR, avatar)
                .apply()

            QqQrPollResult(
                code = 0,
                message = "登录成功",
                session = getSavedAccount(ctx),
            )
        }
    }

    suspend fun fetchExploreTiles(ctx: Context, limit: Int = 24): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val perQuery = (limit / 2 + 4).coerceIn(10, 24)
                val first = runCatching { searchPlaylistsInternal(ctx, "热门精选", perQuery) }.getOrDefault(emptyList())
                val second = runCatching { searchPlaylistsInternal(ctx, "ACG 流行", perQuery) }.getOrDefault(emptyList())
                val deduped = linkedMapOf<String, PlaylistTile>()
                for (tile in first + second) {
                    if (tile.id !in deduped) {
                        deduped[tile.id] = tile
                    }
                }
                val resultList = deduped.values.take(limit).toList()
                val featuredCount = ceil(resultList.size * 0.35).toInt()
                resultList.mapIndexed { idx, tile ->
                    tile.copy(
                        accentColorHex = ACCENT_COLORS[idx % ACCENT_COLORS.size],
                        isFeaturedFrontLayer = idx < featuredCount,
                    )
                }
            }
        }

    suspend fun fetchToplistTiles(ctx: Context, limit: Int = 18): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = postMusicu(
                    ctx = ctx,
                    module = "musicToplist.ToplistInfoServer",
                    method = "GetAll",
                    param = JSONObject(),
                )
                val groups = root.optJSONObject("req")
                    ?.optJSONObject("data")
                    ?.optJSONArray("group")
                    ?: JSONArray()

                val tiles = mutableListOf<PlaylistTile>()
                val seenIds = mutableSetOf<Int>()
                for (g in 0 until groups.length()) {
                    val toplistArr = groups.optJSONObject(g)?.optJSONArray("toplist") ?: continue
                    for (i in 0 until toplistArr.length()) {
                        val obj = toplistArr.optJSONObject(i) ?: continue
                        val topId = obj.optInt("topId", -1)
                        if (topId <= 0 || !seenIds.add(topId)) continue
                        val title = obj.optCleanString("title").ifBlank { obj.optCleanString("titleShare") }
                        if (title.isBlank()) continue
                        val subtitle = obj.optCleanString("updateTips")
                            .ifBlank { obj.optCleanString("intro") }
                            .ifBlank { "QQ 音乐官方榜单" }
                        val cover = obj.optCleanString("frontPicUrl")
                            .ifBlank { obj.optCleanString("headPicUrl") }
                            .ifBlank { obj.optCleanString("musichallPicUrl") }
                            .takeIf { it.isNotBlank() }
                        val songCount = obj.optInt("totalNum", obj.optJSONArray("song")?.length() ?: 0)
                        val listenNum = obj.optLong("listenNum", 0L)
                        val idx = tiles.size
                        tiles.add(
                            PlaylistTile(
                                id = "top:$topId",
                                sourceType = MusicSourceType.QQ_MUSIC,
                                title = title,
                                subtitle = subtitle,
                                coverUrl = cover,
                                trackCount = songCount,
                                playCount = listenNum,
                                accentColorHex = ACCENT_COLORS[idx % ACCENT_COLORS.size],
                                isFeaturedFrontLayer = idx < 4,
                                isToplist = true,
                            )
                        )
                        if (tiles.size >= limit) break
                    }
                    if (tiles.size >= limit) break
                }
                tiles
            }
        }

    suspend fun fetchUserPlaylistTiles(ctx: Context): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sp = prefs(ctx)
                val cookie = sp.getString(KEY_COOKIE, "").orEmpty()
                val uin = sp.getString(KEY_UIN, "").orEmpty()
                if (cookie.isNotBlank() && uin.isNotBlank() && uin != "0") {
                    val fromProfile = runCatching { fetchProfilePlaylists(uin, cookie) }.getOrDefault(emptyList())
                    if (fromProfile.isNotEmpty()) return@runCatching fromProfile

                    val fromMusicu = runCatching { fetchMusicuUserPlaylists(ctx, uin) }.getOrDefault(emptyList())
                    if (fromMusicu.isNotEmpty()) return@runCatching fromMusicu
                }
                fetchExploreTiles(ctx).getOrThrow()
            }
        }

    suspend fun fetchPlaylistTracks(ctx: Context, tileId: String): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (tileId.startsWith("top:")) {
                    val topId = tileId.removePrefix("top:").toIntOrNull()
                        ?: error("无效榜单 ID: $tileId")
                    val root = postMusicu(
                        ctx = ctx,
                        module = "musicToplist.ToplistInfoServer",
                        method = "GetDetail",
                        param = JSONObject()
                            .put("topId", topId)
                            .put("offset", 0)
                            .put("num", 40)
                            .put("period", ""),
                    )
                    val data = root.optJSONObject("req")?.optJSONObject("data")
                    val songArr = data?.optJSONArray("songInfoList")
                        ?: data?.optJSONObject("data")?.optJSONArray("song")
                        ?: JSONArray()
                    mapSongArray(songArr)
                } else {
                    val disstid = tileId.toLongOrNull() ?: error("无效歌单 ID: $tileId")
                    val root = postMusicu(
                        ctx = ctx,
                        module = "music.srfDissInfo.aiDissInfo",
                        method = "uniform_get_Dissinfo",
                        param = JSONObject()
                            .put("disstid", disstid) // MUST be numeric Long, NOT string
                            .put("enc_host_uin", "")
                            .put("tag", 1)
                            .put("userinfo", 1)
                            .put("song_begin", 0)
                            .put("song_num", 50),
                    )
                    val songArr = root.optJSONObject("req")
                        ?.optJSONObject("data")
                        ?.optJSONArray("songlist")
                        ?: JSONArray()
                    mapSongArray(songArr)
                }
            }
        }

    suspend fun searchSongs(ctx: Context, query: String, limit: Int = 25): Result<List<TrackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val q = query.trim()
                if (q.isEmpty()) return@runCatching emptyList()
                val root = postMusicu(
                    ctx = ctx,
                    module = "music.search.SearchCgiService",
                    method = "DoSearchForQQMusicLite",
                    param = JSONObject()
                        .put("search_type", 7) // VERIFIED: search_type=7 for songs
                        .put("query", q)
                        .put("page_num", 1)
                        .put("num_per_page", limit.coerceIn(1, 50)),
                )
                val body = root.optJSONObject("req")
                    ?.optJSONObject("data")
                    ?.optJSONObject("body")
                val arr = body?.optJSONArray("item_song") ?: JSONArray()
                mapSongArray(arr)
            }
        }

    suspend fun searchPlaylists(ctx: Context, query: String, limit: Int = 18): Result<List<PlaylistTile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                searchPlaylistsInternal(ctx, query, limit)
            }
        }

    internal fun stripHtmlMarkup(raw: String): String =
        raw.replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()

    private fun searchPlaylistsInternal(ctx: Context, query: String, limit: Int): List<PlaylistTile> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val root = postMusicu(
            ctx = ctx,
            module = "music.search.SearchCgiService",
            method = "DoSearchForQQMusicLite",
            param = JSONObject()
                .put("search_type", 3) // VERIFIED: search_type=3 for playlists
                .put("query", q)
                .put("page_num", 1)
                .put("num_per_page", limit.coerceIn(1, 40)),
        )
        val arr = root.optJSONObject("req")
            ?.optJSONObject("data")
            ?.optJSONObject("body")
            ?.optJSONArray("item_songlist")
            ?: JSONArray()

        val result = mutableListOf<PlaylistTile>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val dissid = obj.optCleanString("dissid").ifBlank { obj.optLong("dissid", 0L).takeIf { it > 0 }?.toString().orEmpty() }
            if (dissid.isBlank()) continue
            val name = stripHtmlMarkup(obj.optCleanString("dissname"))
            if (name.isBlank()) continue
            val cover = obj.optCleanString("logo").takeIf { it.isNotBlank() }
            val songCount = obj.optInt("songnum", 0)
            val listenNum = obj.optLong("listennum", 0L)
            val creator = stripHtmlMarkup(
                obj.optCleanString("nickname")
                    .ifBlank { obj.optJSONObject("creator")?.optCleanString("name").orEmpty() },
            ).ifBlank { "QQ 音乐歌单" }
            result.add(
                PlaylistTile(
                    id = dissid,
                    sourceType = MusicSourceType.QQ_MUSIC,
                    title = name,
                    subtitle = "$creator · ${songCount}首",
                    coverUrl = cover,
                    trackCount = songCount,
                    playCount = listenNum,
                    accentColorHex = ACCENT_COLORS[result.size % ACCENT_COLORS.size],
                )
            )
        }
        return result
    }

    suspend fun resolveAudioUrl(
        ctx: Context,
        songMid: String,
        mediaMid: String? = null,
        quality: OnlineAudioQuality = OnlineAudioQuality.EXHIGH,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(songMid.isNotBlank()) { "songMid 不能为空" }
                val sp = prefs(ctx)
                val cookie = sp.getString(KEY_COOKIE, "").orEmpty()
                val uin = sp.getString(KEY_UIN, "").orEmpty().ifBlank { "0" }
                val loggedIn = cookie.isNotBlank() && uin != "0"
                val effectiveMediaMid = mediaMid?.takeIf { it.isNotBlank() } ?: songMid

                val qualities = when (quality) {
                    OnlineAudioQuality.LOSSLESS -> if (loggedIn) {
                        listOf("F000" to "flac", "M800" to "mp3", "M500" to "mp3", "C400" to "m4a")
                    } else {
                        listOf("M500" to "mp3", "C400" to "m4a")
                    }
                    OnlineAudioQuality.EXHIGH -> if (loggedIn) {
                        listOf("M800" to "mp3", "M500" to "mp3", "C400" to "m4a")
                    } else {
                        listOf("M500" to "mp3", "C400" to "m4a")
                    }
                    OnlineAudioQuality.STANDARD -> listOf("M500" to "mp3", "C400" to "m4a")
                }

                for ((prefix, ext) in qualities) {
                    val filename = "${prefix}${effectiveMediaMid}.$ext"
                    val payload = JSONObject()
                        .put("comm", buildComm(uin))
                        .put(
                            "req",
                            JSONObject()
                                .put("module", "vkey.GetVkeyServer")
                                .put("method", "CgiGetVkey")
                                .put(
                                    "param",
                                    JSONObject()
                                        .put("guid", DEFAULT_GUID)
                                        .put("songmid", JSONArray().put(songMid))
                                        .put("songtype", JSONArray().put(0))
                                        .put("uin", uin)
                                        .put("loginflag", if (loggedIn) 1 else 0)
                                        .put("platform", "20")
                                        .put("filename", JSONArray().put(filename)),
                                ),
                        )
                    val encoded = URLEncoder.encode(payload.toString(), "UTF-8")
                    val url = "$MUSICU_URL?format=json&data=$encoded"
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", DEFAULT_UA)
                        .header("Referer", "https://y.qq.com/")
                        .apply {
                            if (cookie.isNotBlank()) header("Cookie", cookie)
                        }
                        .get()
                        .build()

                    val resolved = runCatching {
                        httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use ""
                            val root = JSONObject(resp.body?.string().orEmpty())
                            val data = root.optJSONObject("req")?.optJSONObject("data") ?: return@use ""
                            val midUrlInfo = data.optJSONArray("midurlinfo")?.optJSONObject(0) ?: return@use ""
                            val purl = midUrlInfo.optCleanString("purl")
                            if (purl.isBlank()) return@use ""
                            val sipDomain = pickPreferredSip(data.optJSONArray("sip"))
                            if (sipDomain.isBlank()) return@use ""
                            sipDomain.trimEnd('/') + "/" + purl.trimStart('/')
                        }
                    }.getOrDefault("")
                    if (resolved.isNotBlank()) return@runCatching resolved
                }

                val previewCandidates = resolvePreviewFilenames(ctx, songMid)
                for (filename in previewCandidates) {
                    val resolved = requestVkeyUrl(songMid, filename, uin, loggedIn, cookie)
                    if (resolved.isNotBlank()) return@runCatching resolved
                }

                error("未能解析 QQ 音乐播放地址（可能为 VIP 或版权受限曲目）")
            }
        }

    private fun requestVkeyUrl(
        songMid: String,
        filename: String,
        uin: String,
        loggedIn: Boolean,
        cookie: String,
    ): String {
        val payload = JSONObject()
            .put("comm", buildComm(uin))
            .put(
                "req",
                JSONObject()
                    .put("module", "vkey.GetVkeyServer")
                    .put("method", "CgiGetVkey")
                    .put(
                        "param",
                        JSONObject()
                            .put("guid", DEFAULT_GUID)
                            .put("songmid", JSONArray().put(songMid))
                            .put("songtype", JSONArray().put(0))
                            .put("uin", uin)
                            .put("loginflag", if (loggedIn) 1 else 0)
                            .put("platform", "20")
                            .put("filename", JSONArray().put(filename)),
                    ),
            )
        val encoded = URLEncoder.encode(payload.toString(), "UTF-8")
        val url = "$MUSICU_URL?format=json&data=$encoded"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DEFAULT_UA)
            .header("Referer", "https://y.qq.com/")
            .apply {
                if (cookie.isNotBlank()) header("Cookie", cookie)
            }
            .get()
            .build()

        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val root = JSONObject(resp.body?.string().orEmpty())
                val data = root.optJSONObject("req")?.optJSONObject("data") ?: return@use ""
                val midUrlInfo = data.optJSONArray("midurlinfo")?.optJSONObject(0) ?: return@use ""
                val purl = midUrlInfo.optCleanString("purl")
                if (purl.isBlank()) return@use ""
                val sipDomain = pickPreferredSip(data.optJSONArray("sip"))
                if (sipDomain.isBlank()) return@use ""
                sipDomain.trimEnd('/') + "/" + purl.trimStart('/')
            }
        }.getOrDefault("")
    }

    private fun resolvePreviewFilenames(
        ctx: Context,
        songMid: String,
    ): List<String> = runCatching {
        val root = postMusicu(
            ctx = ctx,
            module = "music.pf_song_detail_svr",
            method = "get_song_detail_yqq",
            param = JSONObject().put("song_type", 0).put("song_mid", songMid),
        )
        val vsArr = root.optJSONObject("req")
            ?.optJSONObject("data")
            ?.optJSONObject("track_info")
            ?.optJSONArray("vs")
            ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until minOf(vsArr.length(), 4)) {
                val vsMid = vsArr.optCleanString(i)
                if (vsMid.length >= 10) {
                    add("RS02${vsMid}.mp3")
                }
            }
        }.distinct()
    }.getOrDefault(emptyList())

    suspend fun fetchLyrics(
        ctx: Context,
        numericSongId: Long,
        songMid: String,
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long = 240_000L,
    ): Result<Pair<List<LyricLine>, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedId = if (numericSongId > 0L) numericSongId else resolveNumericSongId(ctx, songMid)
            require(resolvedId > 0L) { "无法获取 QQ 歌曲 numericSongId" }

            val root = postMusicu(
                ctx = ctx,
                module = "music.musichallSong.PlayLyricInfo",
                method = "GetPlayLyricInfo",
                param = JSONObject()
                    .put("crypt", 1)
                    .put("ct", 11)
                    .put("cv", 1003006)
                    .put("lrc_t", 0)
                    .put("qrc", 1)
                    .put("qrc_t", 0)
                    .put("roma", 1)
                    .put("roma_t", 0)
                    .put("songID", resolvedId)
                    .put("trans", 1)
                    .put("trans_t", 0)
                    .put("type", 1)
                    .put("songName", base64Utf8(title))
                    .put("singerName", base64Utf8(artist))
                    .put("albumName", base64Utf8(album))
                    .put("interval", (durationMs / 1000L).toInt().coerceAtLeast(0)),
            )

            val data = root.optJSONObject("req")?.optJSONObject("data")
                ?: error("QQ 歌词响应为空")

            val qrcRaw = decodeQqLyricField(data.optCleanString("lyric"), allowDecrypt = true)
            val transRaw = decodeQqLyricField(data.optCleanString("trans"), allowDecrypt = true)
            val romaRaw = decodeQqLyricField(data.optCleanString("roma"), allowDecrypt = true)

            if (qrcRaw.isBlank()) {
                return@runCatching emptyList<LyricLine>() to false
            }

            val isWordByWord = QrcDecryptor.hasWordByWordTimings(qrcRaw)
            val lines = QrcDecryptor.parseQrcToLyricLines(
                qrcRaw = qrcRaw,
                transLrc = transRaw,
                romaRaw = romaRaw,
                durationMs = durationMs,
            )
            lines to isWordByWord
        }
    }

    suspend fun findCrossSourceWordLyrics(
        ctx: Context,
        title: String,
        artist: String,
        durationMs: Long,
    ): List<LyricLine>? = withContext(Dispatchers.IO) {
        runCatching {
            val query = "$title $artist".trim()
            if (query.isEmpty()) return@runCatching null
            val candidates = searchSongs(ctx, query, 5).getOrNull().orEmpty()
            if (candidates.isEmpty()) return@runCatching null

            val normTitle = normalizeForMatch(title)
            val normArtist = normalizeForMatch(artist)

            val ranked = candidates.sortedByDescending { cand ->
                var score = 0
                val ct = normalizeForMatch(cand.title)
                val ca = normalizeForMatch(cand.artist)
                if (normTitle.isNotEmpty() && ct == normTitle) score += 60
                else if (normTitle.isNotEmpty() && (ct.contains(normTitle) || normTitle.contains(ct))) score += 35
                if (normArtist.isNotEmpty() && (ca.contains(normArtist) || normArtist.contains(ca))) score += 25
                if (durationMs > 0L && cand.durationMs > 0L) {
                    val diff = abs(cand.durationMs - durationMs)
                    when {
                        diff <= 3_000L -> score += 30
                        diff <= 8_000L -> score += 15
                        diff > 20_000L -> score -= 40
                    }
                }
                score
            }

            for (cand in ranked.take(2)) {
                val (lines, isWord) = fetchLyrics(
                    ctx = ctx,
                    numericSongId = cand.numericSongId,
                    songMid = cand.id,
                    title = cand.title,
                    artist = cand.artist,
                    album = cand.album,
                    durationMs = if (cand.durationMs > 0L) cand.durationMs else durationMs,
                ).getOrNull() ?: continue
                if (isWord && lines.any { it.syllables.size > 1 }) {
                    return@runCatching lines
                }
            }
            null
        }.getOrNull()
    }

    private fun resolveNumericSongId(ctx: Context, songMid: String): Long {
        if (songMid.isBlank()) return 0L
        return runCatching {
            val root = postMusicu(
                ctx = ctx,
                module = "music.pf_song_detail_svr",
                method = "get_song_detail_yqq",
                param = JSONObject().put("song_mid", songMid),
            )
            root.optJSONObject("req")
                ?.optJSONObject("data")
                ?.optJSONObject("track_info")
                ?.optLong("id", 0L)
                ?: 0L
        }.getOrDefault(0L)
    }

    private fun fetchProfilePlaylists(uin: String, cookie: String): List<PlaylistTile> {
        val url = "https://c.y.qq.com/rsc/fcgi-bin/fcg_get_profile_homepage.fcg" +
            "?format=json&inCharset=utf8&outCharset=utf-8&cid=205360838&userid=$uin&reqfrom=1"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DEFAULT_UA)
            .header("Referer", "https://y.qq.com/")
            .header("Cookie", cookie)
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val data = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data") ?: return emptyList()
            val tiles = mutableListOf<PlaylistTile>()

            val myMusic = data.optJSONArray("mymusic") ?: JSONArray()
            for (i in 0 until myMusic.length()) {
                val obj = myMusic.optJSONObject(i) ?: continue
                val id = obj.optCleanString("id")
                if (id.isBlank()) continue
                val title = obj.optCleanString("title", "我喜欢")
                val cover = obj.optCleanString("picurl").takeIf { it.isNotBlank() }
                val num = obj.optInt("num0", 0)
                tiles.add(
                    PlaylistTile(
                        id = id,
                        sourceType = MusicSourceType.QQ_MUSIC,
                        title = title,
                        subtitle = "个人收藏 · ${num}首",
                        coverUrl = cover,
                        trackCount = num,
                        accentColorHex = ACCENT_COLORS[tiles.size % ACCENT_COLORS.size],
                        isFeaturedFrontLayer = tiles.size < 2,
                    )
                )
            }

            val myDiss = data.optJSONObject("mydiss")?.optJSONArray("list") ?: JSONArray()
            for (i in 0 until myDiss.length()) {
                val obj = myDiss.optJSONObject(i) ?: continue
                val id = obj.optCleanString("dissid")
                if (id.isBlank()) continue
                val title = obj.optCleanString("title")
                if (title.isBlank()) continue
                val cover = obj.optCleanString("picurl").takeIf { it.isNotBlank() }
                val subtitle = obj.optCleanString("subtitle", "自建歌单")
                tiles.add(
                    PlaylistTile(
                        id = id,
                        sourceType = MusicSourceType.QQ_MUSIC,
                        title = title,
                        subtitle = subtitle,
                        coverUrl = cover,
                        accentColorHex = ACCENT_COLORS[tiles.size % ACCENT_COLORS.size],
                        isFeaturedFrontLayer = tiles.size < 3,
                    )
                )
            }
            return tiles
        }
    }

    private fun fetchMusicuUserPlaylists(ctx: Context, uin: String): List<PlaylistTile> {
        val root = postMusicu(
            ctx = ctx,
            module = "music.musicasset.PlaylistBaseRead",
            method = "GetPlaylistByUin",
            param = JSONObject().put("uin", uin),
        )
        val arr = root.optJSONObject("req")
            ?.optJSONObject("data")
            ?.optJSONArray("v_playlist")
            ?: JSONArray()
        val result = mutableListOf<PlaylistTile>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val tid = obj.optLong("tid", 0L).takeIf { it > 0 }?.toString()
                ?: obj.optCleanString("dissid")
            if (tid.isBlank()) continue
            val title = obj.optCleanString("dissname").ifBlank { obj.optCleanString("dirName") }
            if (title.isBlank()) continue
            val cover = obj.optCleanString("logo").ifBlank { obj.optCleanString("picUrl") }.takeIf { it.isNotBlank() }
            val count = obj.optInt("songnum", obj.optInt("songNum", 0))
            result.add(
                PlaylistTile(
                    id = tid,
                    sourceType = MusicSourceType.QQ_MUSIC,
                    title = title,
                    subtitle = "我的歌单 · ${count}首",
                    coverUrl = cover,
                    trackCount = count,
                    accentColorHex = ACCENT_COLORS[result.size % ACCENT_COLORS.size],
                )
            )
        }
        return result
    }

    private fun postMusicu(
        ctx: Context,
        module: String,
        method: String,
        param: JSONObject,
    ): JSONObject {
        val sp = prefs(ctx)
        val cookie = sp.getString(KEY_COOKIE, "").orEmpty()
        val uin = sp.getString(KEY_UIN, "").orEmpty().ifBlank { "0" }
        val payload = JSONObject()
            .put("comm", buildComm(uin))
            .put(
                "req",
                JSONObject()
                    .put("module", module)
                    .put("method", method)
                    .put("param", param),
            )
        val req = Request.Builder()
            .url(MUSICU_URL)
            .header("User-Agent", DEFAULT_UA)
            .header("Referer", "https://y.qq.com/")
            .header("Origin", "https://y.qq.com")
            .apply {
                if (cookie.isNotBlank()) header("Cookie", cookie)
            }
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("musicu HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            return JSONObject(body)
        }
    }

    private fun buildComm(uinOrZero: String): JSONObject = JSONObject()
        .put("ct", 11)
        .put("cv", "1003006")
        .put("v", "1003006")
        .put("os_ver", "15")
        .put("phonetype", "24122RKC7C")
        .put("tmeAppID", "qqmusiclight")
        .put("nettype", "NETWORK_WIFI")
        .put("udid", "0")
        .put("uid", uinOrZero.ifBlank { "0" })

    private fun mapSongArray(arr: JSONArray): List<TrackItem> {
        val out = mutableListOf<TrackItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val songMid = obj.optCleanString("mid").ifBlank { obj.optCleanString("songmid") }
            if (songMid.isBlank()) continue
            val numericId = obj.optLong("id", obj.optLong("songid", 0L))
            val title = stripHtmlMarkup(
                obj.optCleanString("title").ifBlank { obj.optCleanString("name") }.ifBlank { obj.optCleanString("songname") },
            )
            if (title.isBlank()) continue

            val singerArr = obj.optJSONArray("singer")
            val artist = if (singerArr != null && singerArr.length() > 0) {
                (0 until singerArr.length())
                    .mapNotNull { idx ->
                        singerArr.optJSONObject(idx)?.optCleanString("name")
                            ?.let(::stripHtmlMarkup)
                            ?.takeIf { it.isNotBlank() }
                    }
                    .joinToString(" / ")
                    .ifBlank { "未知艺人" }
            } else {
                "未知艺人"
            }

            val albumObj = obj.optJSONObject("album")
            val albumName = stripHtmlMarkup(
                albumObj?.optCleanString("name").orEmpty().ifBlank { obj.optCleanString("albumname") },
            )
            val albumMid = albumObj?.optCleanString("mid").orEmpty().ifBlank { obj.optCleanString("albummid") }
            val intervalSec = obj.optLong("interval", 0L)
            val fileMediaMid = obj.optJSONObject("file")?.optCleanString("media_mid")?.takeIf { it.isNotBlank() } ?: songMid
            val coverUrl = if (albumMid.isNotBlank()) {
                "https://y.gtimg.cn/music/photo_new/T002R500x500M000${albumMid}.jpg"
            } else {
                null
            }

            out.add(
                TrackItem(
                    id = songMid,
                    title = title,
                    artist = artist,
                    album = albumName,
                    durationMs = if (intervalSec > 0L) intervalSec * 1000L else 240_000L,
                    sourceType = MusicSourceType.QQ_MUSIC,
                    sourceRef = songMid,
                    providerLabel = "QQ",
                    coverUrl = coverUrl,
                    paletteHint = ThemePaletteId.EMERALD,
                    httpHeaders = DEFAULT_AUDIO_HEADERS,
                    numericSongId = numericId,
                    mediaMid = fileMediaMid,
                )
            )
        }
        return out
    }

    private fun pickPreferredSip(sipArr: JSONArray?): String {
        if (sipArr == null || sipArr.length() == 0) return ""
        var fallback = ""
        for (i in 0 until sipArr.length()) {
            val s = sipArr.optCleanString(i)
            if (s.isBlank()) continue
            if (fallback.isBlank()) fallback = s
            val host = s.removePrefix("https://").removePrefix("http://").lowercase()
            if (!host.startsWith("ws.")) return s
        }
        return fallback
    }

    private fun decodeQqLyricField(raw: String, allowDecrypt: Boolean): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (allowDecrypt && looksLikeHex(trimmed)) {
            val decrypted = runCatching { QrcDecryptor.decryptQrcHex(trimmed) }.getOrNull()
            if (!decrypted.isNullOrBlank()) return decrypted
        }
        val b64Decoded = runCatching {
            String(Base64.getDecoder().decode(trimmed), Charsets.UTF_8)
        }.getOrNull()
        if (!b64Decoded.isNullOrBlank()) {
            if (allowDecrypt && looksLikeHex(b64Decoded.trim())) {
                val decrypted = runCatching { QrcDecryptor.decryptQrcHex(b64Decoded.trim()) }.getOrNull()
                if (!decrypted.isNullOrBlank()) return decrypted
            }
            if (b64Decoded.contains("[") || b64Decoded.contains("<")) {
                return b64Decoded
            }
        }
        return if (trimmed.contains("[") || trimmed.contains("<")) trimmed else ""
    }

    private fun looksLikeHex(s: String): Boolean {
        if (s.length < 16 || s.length % 2 != 0) return false
        for (ch in s) {
            val isHex = ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F'
            if (!isHex) return false
        }
        return true
    }

    private fun base64Utf8(text: String): String =
        Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun normalizeForMatch(text: String): String =
        text.lowercase()
            .replace(Regex("""[\(（][^\)）]*[\)）]"""), "")
            .replace(Regex("""[\s\-_/·,.!?;:'"《》【】]+"""), "")

    private fun parsePtuiCb(body: String): List<String>? {
        val m = PTUICB_REGEX.find(body) ?: return null
        val inner = m.groupValues[1]
        return PTUICB_ARG_REGEX.findAll(inner).map { it.groupValues[1] }.toList()
    }

    private fun collectSetCookies(headers: List<String>): Map<String, String> {
        val out = linkedMapOf<String, String>()
        for (header in headers) {
            val firstPair = header.substringBefore(';').trim()
            val eqIdx = firstPair.indexOf('=')
            if (eqIdx <= 0) continue
            val name = firstPair.substring(0, eqIdx).trim()
            val value = firstPair.substring(eqIdx + 1).trim()
            if (name.isNotEmpty() && value.isNotEmpty()) {
                out[name] = value
            }
        }
        return out
    }

    private fun parseCookieHeader(cookieHeader: String): Map<String, String> {
        val out = linkedMapOf<String, String>()
        for (part in cookieHeader.split(';')) {
            val trimmed = part.trim()
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) continue
            val name = trimmed.substring(0, eqIdx).trim()
            val value = trimmed.substring(eqIdx + 1).trim()
            if (name.isNotEmpty() && value.isNotEmpty()) {
                out[name] = value
            }
        }
        return out
    }

    private fun formatCookieMap(map: Map<String, String>): String =
        map.entries.joinToString("; ") { "${it.key}=${it.value}" }

    private fun extractUinFromCookies(cookies: Map<String, String>): String {
        val raw = cookies["uin"]
            ?: cookies["p_uin"]
            ?: cookies["ptui_loginuin"]
            ?: cookies["wxuin"]
            ?: ""
        val digits = raw.trim().removePrefix("o").removePrefix("O").trimStart('0')
        return if (digits.isNotEmpty() && digits.all { it.isDigit() }) digits else ""
    }
}
