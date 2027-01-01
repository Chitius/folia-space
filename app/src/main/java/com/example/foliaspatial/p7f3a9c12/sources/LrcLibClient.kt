package com.example.foliaspatial.p7f3a9c12.sources

import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.LyricCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder

/**
 * Automatic synced-lyric fallback and candidate search via public LRCLIB API.
 */
object LrcLibClient {

    private const val MAX_CACHE_ENTRIES = 128

    private val client: OkHttpClient = FoliaHttpClients.newClient(
        connectTimeoutSec = 5L,
        readTimeoutSec = 8L,
    )

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, String>(MAX_CACHE_ENTRIES + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    suspend fun searchSyncedLyrics(title: String, artist: String): String? = withContext(Dispatchers.IO) {
        val key = "${title.trim().lowercase()}|${artist.trim().lowercase()}"
        synchronized(cacheLock) { cache[key] }?.let { return@withContext it }

        runCatching {
            val q = URLEncoder.encode("$title $artist".trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://lrclib.net/api/search?q=$q")
                .header("User-Agent", "FoliaSpace/1.0 (PICO Space Pro)")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val arr = JSONArray(resp.body?.string().orEmpty())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val synced = obj.optString("syncedLyrics")
                    if (synced.isNotBlank() && synced != "null") {
                        synchronized(cacheLock) { cache[key] = synced }
                        return@withContext synced
                    }
                }
                null
            }
        }.getOrNull()
    }

    suspend fun searchLyricCandidates(
        query: String,
        limit: Int = 5,
    ): List<LyricCandidate> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty() || limit <= 0) return@withContext emptyList()
        val safeLimit = limit.coerceIn(1, 15)

        runCatching {
            val q = URLEncoder.encode(cleanQuery, "UTF-8")
            val req = Request.Builder()
                .url("https://lrclib.net/api/search?q=$q")
                .header("User-Agent", "FoliaSpace/1.0 (PICO Space Pro)")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                parseSearchCandidatesJson(resp.body?.string().orEmpty(), cleanQuery, safeLimit)
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseSearchCandidatesJson(
        rawJson: String,
        fallbackQuery: String,
        limit: Int,
    ): List<LyricCandidate> {
        if (rawJson.isBlank() || limit <= 0) return emptyList()
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val out = ArrayList<LyricCandidate>(minOf(limit, arr.length()))
        for (i in 0 until arr.length()) {
            if (out.size >= limit) break
            val obj = arr.optJSONObject(i) ?: continue
            val synced = obj.optString("syncedLyrics").trim()
            if (synced.isEmpty() || synced == "null") continue

            val durationSec = obj.optDouble("duration", 0.0)
            val durationMs = if (durationSec > 0.0) (durationSec * 1000.0).toLong() else 0L
            val parsedLines = LyricParser.parse(synced, formatHint = "LRC", durationMs = durationMs)
            if (parsedLines.isEmpty()) continue

            val cleanLines = LyricSanitizer.sanitize(parsedLines, enabled = true)
            val preview = cleanLines.asSequence()
                .map { it.text.trim() }
                .filter { it.isNotEmpty() }
                .take(2)
                .joinToString(" / ")
                .take(90)

            val trackName = obj.optString("trackName")
                .ifBlank { obj.optString("name") }
                .trim()
                .ifBlank { fallbackQuery }
            val artistName = obj.optString("artistName")
                .trim()
                .ifBlank { "未知艺人" }
            val idVal = obj.optLong("id", 0L).takeIf { it > 0L }?.toString() ?: "idx_$i"

            out.add(
                LyricCandidate(
                    id = "lrclib:$idVal",
                    providerLabel = "LRCLIB",
                    formatLabel = "LRC",
                    title = trackName,
                    artist = artistName,
                    durationMs = durationMs,
                    isWordByWord = false,
                    hasTranslation = parsedLines.any { !it.translation.isNullOrBlank() },
                    hasPhonetic = parsedLines.any { !it.phonetic.isNullOrBlank() },
                    rawLyrics = synced,
                    previewSnippet = preview,
                ),
            )
        }
        return out
    }
}
