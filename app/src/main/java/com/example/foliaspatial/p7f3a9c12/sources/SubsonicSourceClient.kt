package com.example.foliaspatial.p7f3a9c12.sources

import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.SubsonicConfig
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Standard Navidrome / Subsonic REST API v1.16.1 client with token+salt MD5 auth.
 */
class SubsonicSourceClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private fun base(cfg: SubsonicConfig): String =
        cfg.serverUrl.trim().trimEnd('/').let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "http://$it"
        }

    private fun authParams(cfg: SubsonicConfig): String {
        val salt = UUID.randomUUID().toString().replace("-", "").take(10)
        val token = md5(cfg.password + salt)
        val user = URLEncoder.encode(cfg.username.trim(), "UTF-8")
        return "u=$user&t=$token&s=$salt&v=1.16.1&c=FoliaSpace&f=json"
    }

    private fun md5(input: String): String =
        MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    suspend fun pingAndLoadRandom(cfg: SubsonicConfig): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${base(cfg)}/rest/getRandomSongs.view?${authParams(cfg)}&size=24"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty()).optJSONObject("subsonic-response")
                    ?: error("响应格式非 Subsonic JSON")
                if (root.optCleanString("status") != "ok") {
                    val msg = root.optJSONObject("error")?.optCleanString("message", "认证失败") ?: "认证失败"
                    error(msg)
                }
                val songs = root.optJSONObject("randomSongs")?.optJSONArray("song") ?: JSONArray()
                parseSongs(cfg, songs)
            }
        }
    }

    suspend fun searchSongs(cfg: SubsonicConfig, query: String): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "${base(cfg)}/rest/search3.view?${authParams(cfg)}&query=$q&songCount=25"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty()).optJSONObject("subsonic-response")
                    ?: error("响应格式非 Subsonic JSON")
                val songs = root.optJSONObject("searchResult3")?.optJSONArray("song") ?: JSONArray()
                parseSongs(cfg, songs)
            }
        }
    }

    suspend fun fetchLyrics(cfg: SubsonicConfig, songId: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${base(cfg)}/rest/getLyricsBySongId.view?${authParams(cfg)}&id=${URLEncoder.encode(songId, "UTF-8")}"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val structured = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("subsonic-response")
                    ?.optJSONObject("lyricsList")
                    ?.optJSONArray("structuredLyrics")
                    ?: return@withContext null
                val first = structured.optJSONObject(0) ?: return@withContext null
                val lines = first.optJSONArray("line") ?: return@withContext null
                val sb = StringBuilder()
                for (i in 0 until lines.length()) {
                    val l = lines.optJSONObject(i) ?: continue
                    val startMs = l.optLong("start", 0L)
                    val value = l.optCleanString("value")
                    val m = startMs / 60_000L
                    val s = (startMs % 60_000L) / 1000L
                    val cs = (startMs % 1000L) / 10L
                    sb.append("[%02d:%02d.%02d]%s\n".format(m, s, cs, value))
                }
                sb.toString().takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun parseSongs(cfg: SubsonicConfig, arr: JSONArray): List<TrackItem> = buildList {
        val baseUrl = base(cfg)
        val auth = authParams(cfg)
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val id = s.optCleanString("id")
            if (id.isEmpty()) continue
            val encId = URLEncoder.encode(id, "UTF-8")
            add(
                TrackItem(
                    id = "subsonic:$id",
                    title = s.optCleanString("title", "Untitled"),
                    artist = s.optCleanString("artist", "Unknown"),
                    album = s.optCleanString("album", "Navidrome"),
                    durationMs = s.optLong("duration", 180L) * 1000L,
                    sourceType = MusicSourceType.NAVIDROME_SUBSONIC,
                    sourceRef = id,
                    providerLabel = "NAS",
                    audioUrl = "$baseUrl/rest/stream.view?$auth&id=$encId",
                    coverUrl = "$baseUrl/rest/getCoverArt.view?$auth&id=$encId&size=400",
                    paletteHint = ThemePaletteId.FOLIA_NOIR,
                )
            )
        }
    }
}
