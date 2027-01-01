package com.example.foliaspatial.p7f3a9c12.sources

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialCoverCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

data class RemotePlayerSnapshot(
    val track: TrackItem?,
    val hasTrackField: Boolean,
    val isPlaying: Boolean?,
    val positionMs: Long?,
    val durationMs: Long?,
    val rawLyrics: String?,
    val lyricFormatHint: String?,
    val eventName: String,
)

/**
 * Implements PC Folia Desktop (v0.8.4+) Stage API (:32107) + Lyric API (:32109):
 * - GET /stage/health
 * - GET /stage/player/status
 * - GET /stage/player/time
 * - GET /stage/player/queue?around=current&limit=<n>
 * - POST /stage/player/search (netease / qq / bodian / kugou / omni providers)
 * - POST /stage/player/play
 * - POST /stage/player/control (pause | resume | next | prev | seek)
 * - WS /stage/player/ws?token=<token>
 * - GET /v1/lyric (word-by-word lyrics, seconds -> ms)
 */
class FoliaStageBridgeClient {

    private val client = FoliaHttpClients.newClient(
        connectTimeoutSec = 5L,
        readTimeoutSec = 12L,
    ) {
        pingInterval(20, TimeUnit.SECONDS)
    }

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private var activeWs: WebSocket? = null

    private fun normalizeBase(url: String): String =
        url.trim().trimEnd('/').let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "http://$it"
        }

    private fun buildRequest(url: String, token: String): Request.Builder {
        val builder = Request.Builder().url(url)
        if (token.isNotBlank()) {
            builder.header("Authorization", "Bearer ${token.trim()}")
        }
        return builder
    }

    suspend fun checkHealth(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBase(baseUrl)
            val req = Request.Builder().url("$base/stage/health").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.message}")
                resp.body?.string().orEmpty().ifBlank { "OK" }
            }
        }
    }

    suspend fun fetchStatus(baseUrl: String, token: String): Result<RemotePlayerSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = normalizeBase(baseUrl)
                val req = buildRequest("$base/stage/player/status", token).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(180)}")
                    parseSnapshot(JSONObject(resp.body?.string().orEmpty()), "STATUS")
                }
            }
        }

    suspend fun fetchQueue(
        baseUrl: String,
        token: String,
        limit: Int = 50,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBase(baseUrl)
            val capped = limit.coerceIn(1, 200)
            val req = buildRequest("$base/stage/player/queue?around=current&limit=$capped", token)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(180)}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONObject("queue")?.optJSONArray("items") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val source = item.optCleanString("source", "unknown")
                        val rawId = item.optCleanString("id")
                        if (rawId.isNotBlank()) {
                            val songRef = if (rawId.contains(":")) rawId else "$source:$rawId"
                            add(
                                TrackItem(
                                    id = songRef,
                                    title = item.optCleanString("title", "Unknown Song"),
                                    artist = item.optCleanString("artist", "Unknown"),
                                    album = item.optCleanString("album"),
                                    durationMs = item.optLong("durationMs", 180_000L).coerceAtLeast(1000L),
                                    sourceType = MusicSourceType.PC_FOLIA_STAGE,
                                    sourceRef = songRef,
                                    providerLabel = "FOLIA · ${source.uppercase()}",
                                    coverUrl = item.optCleanString("coverUrl").takeIf { it.isNotEmpty() },
                                    paletteHint = ThemePaletteId.AURORA,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun fetchLiveDesktopLyrics(baseUrl: String): Result<List<LyricLine>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = normalizeBase(baseUrl)
                val candidates = resolveLyricApiCandidates(base)
                var lastErr: Throwable? = null
                for (url in candidates) {
                    val req = Request.Builder().url(url).get().build()
                    val result = runCatching {
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val body = resp.body?.string().orEmpty()
                            parseDesktopLyricApiJson(body)
                        }
                    }
                    if (result.isSuccess) {
                        return@runCatching result.getOrThrow()
                    }
                    lastErr = result.exceptionOrNull()
                }
                throw lastErr ?: IllegalStateException("Lyric API unavailable")
            }
        }

    suspend fun cacheRemoteCoverToSameOrigin(
        context: Context,
        baseUrl: String,
        remoteCoverUrl: String?,
    ): String? = withContext(Dispatchers.IO) {
        val raw = remoteCoverUrl?.trim().orEmpty()
        if (raw.isEmpty() || raw == "null") return@withContext null
        if (raw.startsWith("https://appassets.androidplatform.net/")) return@withContext raw

        val base = normalizeBase(baseUrl)
        val resolvedUrl = if (raw.startsWith("http://127.0.0.1:32107")) {
            base + raw.removePrefix("http://127.0.0.1:32107")
        } else {
            raw
        }

        val dir = File(context.filesDir, "demo_covers").apply { mkdirs() }
        val hash = FoliaHashUtils.sha1Hex(resolvedUrl).take(16)
        val target = File(dir, "remote_$hash.jpg")
        if (target.exists() && target.length() > 64L) {
            return@withContext "https://appassets.androidplatform.net/covers/${target.name}"
        }

        runCatching {
            val maxBytes = 5 * 1024 * 1024
            val cachedBytes = SpatialCoverCache.loadRawBytesBlocking(context, resolvedUrl)
            if (cachedBytes != null && cachedBytes.size in 65..maxBytes) {
                val tmp = File(dir, "remote_$hash.tmp")
                tmp.writeBytes(cachedBytes)
                tmp.renameTo(target)
                return@runCatching
            }
            val req = Request.Builder()
                .url(resolvedUrl)
                .header("User-Agent", "Mozilla/5.0")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body ?: return@withContext null
                val contentLength = body.contentLength()
                if (contentLength > maxBytes) return@withContext null
                val bytes = body.bytes()
                if (bytes.size in 65..maxBytes) {
                    val tmp = File(dir, "remote_$hash.tmp")
                    tmp.writeBytes(bytes)
                    tmp.renameTo(target)
                }
            }
        }

        if (target.exists() && target.length() > 64L) {
            "https://appassets.androidplatform.net/covers/${target.name}"
        } else {
            null
        }
    }

    suspend fun searchSongs(
        baseUrl: String,
        token: String,
        query: String,
        provider: String = "netease",
        limit: Int = 15,
    ): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBase(baseUrl)
            val bodyJson = JSONObject().apply {
                put("query", query.trim())
                put("limit", limit.coerceIn(1, 50))
                if (provider.isNotBlank()) put("provider", provider.trim())
            }
            val req = buildRequest("$base/stage/player/search", token)
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(180)}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("songs") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optJSONObject(i) ?: continue
                        val prov = s.optCleanString("provider", provider)
                        val songRef = s.optCleanString("songRef", "$prov:${s.opt("songId")}")
                        val artistsArr = s.optJSONArray("artists") ?: JSONArray()
                        val artists = (0 until artistsArr.length())
                            .mapNotNull { artistsArr.optCleanString(it).takeIf(String::isNotBlank) }
                        add(
                            TrackItem(
                                id = songRef,
                                title = s.optCleanString("title", "Untitled"),
                                artist = artists.joinToString(" / ").ifBlank { "Unknown" },
                                album = s.optCleanString("album"),
                                durationMs = s.optLong("durationMs", 180_000L),
                                sourceType = MusicSourceType.PC_FOLIA_STAGE,
                                sourceRef = songRef,
                                providerLabel = prov.uppercase(),
                                coverUrl = s.optCleanString("coverUrl").takeIf { it.isNotEmpty() },
                                paletteHint = ThemePaletteId.AURORA,
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun playSong(
        baseUrl: String,
        token: String,
        songRef: String,
        appendToQueue: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBase(baseUrl)
            val payload = JSONObject().apply {
                put("songId", songRef)
                put("appendToQueue", appendToQueue)
            }
            val req = buildRequest("$base/stage/player/play", token)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(180)}")
            }
        }
    }

    suspend fun sendControl(
        baseUrl: String,
        token: String,
        action: String,
        positionMs: Long? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBase(baseUrl)
            val payload = JSONObject().apply {
                put("action", action)
                if (action == "seek" && positionMs != null) {
                    put("positionMs", positionMs.coerceAtLeast(0L))
                }
            }
            val req = buildRequest("$base/stage/player/control", token)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()?.take(180)}")
            }
        }
    }

    fun connectWebSocket(
        baseUrl: String,
        token: String,
        onSnapshot: (RemotePlayerSnapshot) -> Unit,
        onConnected: () -> Unit,
        onDisconnected: (String) -> Unit,
    ) {
        disconnectWebSocket()
        val base = normalizeBase(baseUrl)
        val wsBase = base.replaceFirst("https://", "wss://").replaceFirst("http://", "ws://")
        val wsUrl = if (token.isNotBlank()) {
            "$wsBase/stage/player/ws?token=${URLEncoder.encode(token.trim(), "UTF-8")}"
        } else {
            "$wsBase/stage/player/ws"
        }
        val req = buildRequest(wsUrl, token).build()
        activeWs = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onConnected()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val json = JSONObject(text)
                    val ev = json.optCleanString("event", "STATUS")
                    onSnapshot(parseSnapshot(json, ev))
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                onDisconnected("连接已关闭 ($code)")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onDisconnected(t.message ?: "WebSocket 断开")
            }
        })
    }

    fun disconnectWebSocket() {
        activeWs?.close(1000, "client disconnect")
        activeWs = null
    }

    companion object {
        fun resolveLyricApiCandidates(baseUrl: String): List<String> {
            val normalized = baseUrl.trim().trimEnd('/').let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "http://$it"
            }
            return runCatching {
                val uri = URI(normalized)
                val scheme = uri.scheme ?: "http"
                val host = uri.host ?: return listOf("$normalized/v1/lyric")
                val port = if (uri.port > 0) uri.port else 80
                if (port == 32107) {
                    listOf("$scheme://$host:32109/v1/lyric")
                } else {
                    listOf("$normalized/v1/lyric", "$scheme://$host:32109/v1/lyric")
                }
            }.getOrDefault(listOf("$normalized/v1/lyric"))
        }

        fun parseSnapshot(json: JSONObject, eventName: String): RemotePlayerSnapshot {
            val hasTrackField = json.has("current")
            val current = json.optJSONObject("current")
            val isPlaying = if (json.has("playerState")) {
                json.optCleanString("playerState").equals("PLAYING", ignoreCase = true)
            } else {
                null
            }

            var rawLyrics: String? = null
            var formatHint: String? = null
            val track = current?.let { cur ->
                val song = cur.optJSONObject("song") ?: cur.optJSONObject("track") ?: cur
                val source = song.optCleanString("source", cur.optCleanString("source", "remote"))
                val rawId = song.optCleanString("songRef", song.optCleanString("id", "folia_remote_current"))
                val songRef = if (rawId.contains(":")) rawId else "$source:$rawId"
                val artistsArr = song.optJSONArray("artists")
                val artist = when {
                    artistsArr != null -> (0 until artistsArr.length())
                        .mapNotNull { artistsArr.optCleanString(it).takeIf(String::isNotBlank) }
                        .joinToString(" / ")
                    else -> song.optCleanString("artist")
                }.ifBlank { "Unknown" }

                rawLyrics = song.optCleanString("lyricsText").takeIf { it.isNotEmpty() }
                    ?: cur.optCleanString("lrcContent").takeIf { it.isNotEmpty() }
                formatHint = song.optCleanString("lyricsFormat").takeIf { it.isNotEmpty() }

                val trackDur = song.optLong("durationMs", 0L)
                TrackItem(
                    id = songRef,
                    title = song.optCleanString("title", song.optCleanString("name", "Folia 播放中")),
                    artist = artist,
                    album = song.optCleanString("album", "PC Folia Stage"),
                    durationMs = if (trackDur > 0L) trackDur else 180_000L,
                    sourceType = MusicSourceType.PC_FOLIA_STAGE,
                    sourceRef = songRef,
                    providerLabel = "FOLIA · ${source.uppercase()}",
                    coverUrl = song.optCleanString("coverUrl").takeIf { it.isNotEmpty() },
                    rawLyrics = rawLyrics,
                    lyricFormatHint = formatHint,
                    paletteHint = ThemePaletteId.AURORA,
                )
            }

            val positionMs = when {
                json.has("positionMs") -> json.optLong("positionMs", 0L).coerceAtLeast(0L)
                eventName.equals("TRACK_CHANGED", ignoreCase = true) -> 0L
                else -> null
            }

            val durationMs = when {
                json.has("durationMs") -> json.optLong("durationMs", 0L).takeIf { it > 0L }
                else -> track?.durationMs?.takeIf { it > 0L }
            }

            return RemotePlayerSnapshot(
                track = track,
                hasTrackField = hasTrackField,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                rawLyrics = rawLyrics,
                lyricFormatHint = formatHint,
                eventName = eventName,
            )
        }

        fun parseDesktopLyricApiJson(jsonText: String): List<LyricLine> {
            val trimmed = jsonText.trim()
            if (trimmed.isEmpty() || trimmed == "null") return emptyList()

            val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
            val linesArr = root.optJSONArray("lines") ?: return emptyList()
            val clipStartMs = root.optLong("clipStartMs", 0L).coerceAtLeast(0L)

            return buildList {
                for (i in 0 until linesArr.length()) {
                    val lineObj = linesArr.optJSONObject(i) ?: continue
                    val lineText = lineObj.optCleanString("text")
                    val rawStartSec = lineObj.optDouble("startTime", Double.NaN)
                    val rawEndSec = lineObj.optDouble("endTime", Double.NaN)
                    val startMs = if (rawStartSec.isFinite()) {
                        ((rawStartSec * 1000.0).roundToLong() - clipStartMs).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    val endMs = if (rawEndSec.isFinite()) {
                        ((rawEndSec * 1000.0).roundToLong() - clipStartMs).coerceAtLeast(startMs + 120L)
                    } else {
                        startMs + 2000L
                    }

                    val wordsArr = lineObj.optJSONArray("words")
                    val syllables = if (wordsArr != null) {
                        buildList {
                            for (j in 0 until wordsArr.length()) {
                                val w = wordsArr.optJSONObject(j) ?: continue
                                val wText = if (!w.has("text") || w.isNull("text")) {
                                    ""
                                } else {
                                    w.optString("text", "").let { if (it.equals("null", ignoreCase = true)) "" else it }
                                }
                                if (wText.isEmpty()) continue
                                val wStartSec = w.optDouble("startTime", Double.NaN)
                                val wEndSec = w.optDouble("endTime", Double.NaN)
                                val wStartMs = if (wStartSec.isFinite()) {
                                    ((wStartSec * 1000.0).roundToLong() - clipStartMs).coerceAtLeast(0L)
                                } else {
                                    startMs
                                }
                                val wEndMs = if (wEndSec.isFinite()) {
                                    ((wEndSec * 1000.0).roundToLong() - clipStartMs).coerceAtLeast(wStartMs + 40L)
                                } else {
                                    wStartMs + 200L
                                }
                                add(LyricSyllable(text = wText, startMs = wStartMs, endMs = wEndMs))
                            }
                        }
                    } else {
                        emptyList()
                    }

                    val translation = lineObj.optCleanString("translation").takeIf { it.isNotEmpty() }
                    val phonetic = lineObj.optCleanString("romanization").takeIf { it.isNotEmpty() }
                    val bgArr = lineObj.optJSONArray("backgroundVocals")
                    val backingText = if (bgArr != null) {
                        (0 until bgArr.length())
                            .mapNotNull { bgArr.optJSONObject(it)?.optCleanString("text")?.takeIf(String::isNotBlank) }
                            .joinToString(" ")
                            .ifBlank { null }
                    } else {
                        null
                    }

                    val resolvedText = if (lineText.isNotEmpty()) lineText else syllables.joinToString("") { it.text }
                    if (resolvedText.isBlank() && syllables.isEmpty()) continue

                    add(
                        LyricLine(
                            index = i,
                            startMs = startMs,
                            endMs = endMs,
                            text = resolvedText,
                            syllables = syllables,
                            backingText = backingText,
                            translation = translation,
                            phonetic = phonetic,
                        ),
                    )
                }
            }
        }
    }
}
