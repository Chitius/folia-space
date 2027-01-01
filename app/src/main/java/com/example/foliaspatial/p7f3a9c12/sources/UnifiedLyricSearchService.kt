package com.example.foliaspatial.p7f3a9c12.sources

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.LyricCandidate
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.bodian.BodianStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.kugou.KuGouStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.netease.NetEaseStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.qq.QqMusicStandaloneClient
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext

/**
 * Multi-provider parallel lyric candidate search aggregating:
 * - AMLL TTML DB (`AMLLDB` — word-by-word TTML with translation/romanization/backing vocals)
 * - NetEase Cloud Music (`网易云音乐` — YRC word-by-word + tlyric/romalrc serialized losslessly as TTML, strictly opt-in via [allowNetEase])
 * - QQ Music (`QQ 音乐` — QRC 3DES word-by-word + translation/roma serialized losslessly as TTML)
 * - KuGou Music (`酷狗音乐` — KRC word-by-word + language block serialized losslessly as TTML)
 * - LRCLIB (`LRCLIB` — line-synced LRC)
 */
object UnifiedLyricSearchService {

    private val netEaseClient = NetEaseStandaloneClient()

    /**
     * Resolves a NetEase numeric song ID reliably from `numericSongId`, `sourceRef`, or `ne_<id>` track IDs.
     */
    internal fun resolveNetEaseNumericSongId(track: TrackItem): Long {
        if (track.numericSongId > 0L) return track.numericSongId
        track.sourceRef.trim().toLongOrNull()?.takeIf { it > 0L }?.let { return it }
        track.id.trim().removePrefix("ne_").toLongOrNull()?.takeIf { it > 0L }?.let { return it }
        return 0L
    }

    suspend fun searchCandidates(
        ctx: Context?,
        query: String,
        durationMsHint: Long = 0L,
        allowQq: Boolean = true,
        allowKuGou: Boolean = true,
        allowBodian: Boolean = false,
        allowNetEase: Boolean = false,
        allowAmll: Boolean = true,
        allowLrcLib: Boolean = true,
        preferredTrack: TrackItem? = null,
    ): List<LyricCandidate> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext emptyList()

        val merged = supervisorScope {
            val tasks = buildList {
                if (allowAmll) {
                    add(
                        async {
                            runCatching {
                                AmllLyricClient.searchLyricCandidates(
                                    query = cleanQuery,
                                    durationMs = if (durationMsHint > 0L) durationMsHint else 240_000L,
                                    limit = 4,
                                )
                            }.getOrDefault(emptyList())
                        },
                    )
                }
                if (allowNetEase && ctx != null) {
                    add(
                        async {
                            runCatching {
                                searchNetEaseCandidates(ctx, cleanQuery, durationMsHint, preferredTrack)
                            }.getOrDefault(emptyList())
                        },
                    )
                }
                if (allowQq && ctx != null) {
                    add(
                        async {
                            runCatching {
                                searchQqCandidates(ctx, cleanQuery, durationMsHint)
                            }.getOrDefault(emptyList())
                        },
                    )
                }
                if (allowKuGou && ctx != null) {
                    add(
                        async {
                            runCatching {
                                searchKuGouCandidates(ctx, cleanQuery, durationMsHint)
                            }.getOrDefault(emptyList())
                        },
                    )
                }
                if (allowBodian && ctx != null) {
                    add(
                        async {
                            runCatching {
                                searchBodianCandidates(ctx, cleanQuery, durationMsHint)
                            }.getOrDefault(emptyList())
                        },
                    )
                }
                if (allowLrcLib) {
                    add(
                        async {
                            runCatching {
                                LrcLibClient.searchLyricCandidates(
                                    query = cleanQuery,
                                    limit = 3,
                                )
                            }.getOrDefault(emptyList())
                        },
                    )
                }
            }
            tasks.awaitAll().flatten()
        }

        rankAndDeduplicateCandidates(
            candidates = merged,
            query = cleanQuery,
            durationMsHint = durationMsHint,
        )
    }

    private suspend fun searchNetEaseCandidates(
        ctx: Context,
        query: String,
        durationMsHint: Long,
        preferredTrack: TrackItem?,
    ): List<LyricCandidate> {
        val candidateSongs = LinkedHashMap<Long, TrackItem>()
        if (preferredTrack != null && preferredTrack.sourceType == MusicSourceType.NETEASE_CLOUD) {
            val directId = resolveNetEaseNumericSongId(preferredTrack)
            if (directId > 0L) {
                val normQuery = normalizeToken(query)
                val normTitle = normalizeToken(preferredTrack.title)
                if (normQuery.isEmpty() || normTitle.isEmpty() || normQuery.contains(normTitle) || normTitle.contains(normQuery)) {
                    candidateSongs[directId] = preferredTrack.copy(numericSongId = directId)
                }
            }
        }

        val searched = netEaseClient.searchSongs(ctx, query, limit = 5).getOrDefault(emptyList())
        if (searched.isNotEmpty()) {
            val topMatches = pickBestSongMatches(searched, query, durationMsHint, maxCount = 2)
            for (song in topMatches) {
                val sid = resolveNetEaseNumericSongId(song)
                if (sid > 0L && !candidateSongs.containsKey(sid)) {
                    candidateSongs[sid] = song.copy(numericSongId = sid)
                }
            }
        }
        if (candidateSongs.isEmpty()) return emptyList()

        val out = ArrayList<LyricCandidate>(candidateSongs.size)
        for ((songId, song) in candidateSongs.entries.take(3)) {
            val effectiveDur = if (song.durationMs > 0L) {
                song.durationMs
            } else {
                durationMsHint.coerceAtLeast(180_000L)
            }
            val (lines, isWord) = netEaseClient.fetchLyrics(
                ctx = ctx,
                songId = songId,
                durationMs = effectiveDur,
            ).getOrNull() ?: continue

            if (lines.isEmpty()) continue
            val serialized = LyricSanitizer.serializeLinesToTtml(lines)
            if (serialized.isBlank()) continue

            val wordByWord = isWord && lines.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
            out.add(
                buildTrackLyricCandidate(
                    id = "netease:$songId",
                    providerLabel = "网易云音乐",
                    // Note: Avoid bare "YRC" so LyricParser.parse(raw, formatLabel) auto-detects the lossless TTML envelope.
                    formatLabel = if (wordByWord) "YRC·逐字" else "LRC",
                    song = song,
                    lines = lines,
                    isWordByWord = wordByWord,
                    rawLyrics = serialized,
                ),
            )
        }
        return out
    }

    private suspend fun searchQqCandidates(
        ctx: Context,
        query: String,
        durationMsHint: Long,
    ): List<LyricCandidate> {
        val songs = QqMusicStandaloneClient.searchSongs(ctx, query, limit = 5).getOrDefault(emptyList())
        if (songs.isEmpty()) return emptyList()

        val topSongs = pickBestSongMatches(songs, query, durationMsHint, maxCount = 2)
        val out = ArrayList<LyricCandidate>(topSongs.size)
        for (song in topSongs) {
            val effectiveDur = if (song.durationMs > 0L) {
                song.durationMs
            } else {
                durationMsHint.coerceAtLeast(180_000L)
            }
            val (lines, isWord) = QqMusicStandaloneClient.fetchLyrics(
                ctx = ctx,
                numericSongId = song.numericSongId,
                songMid = song.sourceRef.ifBlank { song.id },
                title = song.title,
                artist = song.artist,
                album = song.album,
                durationMs = effectiveDur,
            ).getOrNull() ?: continue

            if (lines.isEmpty()) continue
            val serialized = LyricSanitizer.serializeLinesToTtml(lines)
            if (serialized.isBlank()) continue

            val wordByWord = isWord && lines.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
            out.add(
                buildTrackLyricCandidate(
                    id = "qq:${song.sourceRef.ifBlank { song.id }}",
                    providerLabel = "QQ 音乐",
                    // Note: Avoid bare "QRC" so LyricParser.parse(raw, formatLabel) auto-detects the lossless TTML envelope.
                    formatLabel = if (wordByWord) "QRC·逐字" else "LRC",
                    song = song,
                    lines = lines,
                    isWordByWord = wordByWord,
                    rawLyrics = serialized,
                ),
            )
        }
        return out
    }

    private suspend fun searchKuGouCandidates(
        ctx: Context,
        query: String,
        durationMsHint: Long,
    ): List<LyricCandidate> {
        val songs = KuGouStandaloneClient.searchSongs(ctx, query, limit = 5).getOrDefault(emptyList())
        if (songs.isEmpty()) return emptyList()

        val topSongs = pickBestSongMatches(songs, query, durationMsHint, maxCount = 2)
        val out = ArrayList<LyricCandidate>(topSongs.size)
        for (song in topSongs) {
            val (fmt, lines) = KuGouStandaloneClient.fetchLyrics(song).getOrNull() ?: continue
            if (lines.isEmpty()) continue
            val serialized = LyricSanitizer.serializeLinesToTtml(lines)
            if (serialized.isBlank()) continue

            val wordByWord = fmt.equals("KRC", ignoreCase = true) && lines.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
            out.add(
                buildTrackLyricCandidate(
                    id = "kugou:${song.sourceRef.ifBlank { song.id }}",
                    providerLabel = "酷狗音乐",
                    // Note: Avoid bare "KRC" so LyricParser.parse(raw, formatLabel) auto-detects the lossless TTML envelope.
                    formatLabel = if (wordByWord) "KRC·逐字" else "LRC",
                    song = song,
                    lines = lines,
                    isWordByWord = wordByWord,
                    rawLyrics = serialized,
                ),
            )
        }
        return out
    }

    private suspend fun searchBodianCandidates(
        ctx: Context,
        query: String,
        durationMsHint: Long,
    ): List<LyricCandidate> {
        val songs = BodianStandaloneClient.searchTracks(ctx, query, limit = 5).getOrDefault(emptyList())
        if (songs.isEmpty()) return emptyList()

        val topSongs = pickBestSongMatches(songs, query, durationMsHint, maxCount = 2)
        val out = ArrayList<LyricCandidate>(topSongs.size)
        for (song in topSongs) {
            val songId = song.sourceRef.ifBlank { song.id }
            val raw = BodianStandaloneClient.fetchLyrics(ctx, songId) ?: continue
            val effectiveDur = if (song.durationMs > 0L) {
                song.durationMs
            } else {
                durationMsHint.coerceAtLeast(180_000L)
            }
            val lines = LyricParser.parse(raw, durationMs = effectiveDur)
            if (lines.isEmpty()) continue
            val serialized = LyricSanitizer.serializeLinesToTtml(lines)
            if (serialized.isBlank()) continue

            val wordByWord = lines.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
            out.add(
                buildTrackLyricCandidate(
                    id = "bodian:$songId",
                    providerLabel = "波点音乐",
                    formatLabel = if (wordByWord) "LRCX·逐字" else "LRC",
                    song = song,
                    lines = lines,
                    isWordByWord = wordByWord,
                    rawLyrics = serialized,
                ),
            )
        }
        return out
    }

    private fun buildTrackLyricCandidate(
        id: String,
        providerLabel: String,
        formatLabel: String,
        song: TrackItem,
        lines: List<LyricLine>,
        isWordByWord: Boolean,
        rawLyrics: String,
    ): LyricCandidate {
        val cleanLines = LyricSanitizer.sanitize(lines, enabled = true)
        val preview = cleanLines.asSequence()
            .map { it.text.trim() }
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString(" / ")
            .take(90)
        return LyricCandidate(
            id = id,
            providerLabel = providerLabel,
            formatLabel = formatLabel,
            title = song.title,
            artist = song.artist,
            durationMs = song.durationMs,
            isWordByWord = isWordByWord,
            hasTranslation = lines.any { !it.translation.isNullOrBlank() },
            hasPhonetic = lines.any { !it.phonetic.isNullOrBlank() },
            rawLyrics = rawLyrics,
            previewSnippet = preview,
        )
    }

    private fun pickBestSongMatches(
        songs: List<TrackItem>,
        query: String,
        durationMsHint: Long,
        maxCount: Int,
    ): List<TrackItem> {
        val normQuery = normalizeToken(query)
        return songs.mapIndexed { idx, track ->
            var score = 50 - idx * 5
            val normTitle = normalizeToken(track.title)
            val normArtist = normalizeToken(track.artist)
            if (normQuery.isNotEmpty() && normTitle.isNotEmpty()) {
                if (normQuery == normTitle || normQuery == normTitle + normArtist) score += 50
                else if (normQuery.contains(normTitle) || normTitle.contains(normQuery)) score += 25
            }
            if (durationMsHint > 0L && track.durationMs > 0L) {
                val diff = abs(track.durationMs - durationMsHint)
                when {
                    diff <= 3_000L -> score += 45
                    diff <= 8_000L -> score += 20
                    diff > 25_000L -> score -= 45
                }
            }
            track to score
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinctBy { it.id }
            .take(maxCount)
    }

    internal fun rankAndDeduplicateCandidates(
        candidates: List<LyricCandidate>,
        query: String = "",
        durationMsHint: Long = 0L,
    ): List<LyricCandidate> {
        if (candidates.isEmpty()) return emptyList()
        val normQuery = normalizeToken(query)

        val scored = candidates
            .filter { it.rawLyrics.isNotBlank() }
            .mapIndexed { index, cand ->
                val score = scoreCandidate(cand, normQuery, durationMsHint) - index
                cand to score
            }
            .sortedByDescending { it.second }

        val deduped = ArrayList<LyricCandidate>(scored.size)
        val seenIds = HashSet<String>()
        val seenProviderFingerprints = HashSet<String>()
        val seenRawPayloads = HashSet<String>()

        for ((cand, _) in scored) {
            if (!seenIds.add(cand.id)) continue
            val rawKey = cand.rawLyrics.trim()
            if (!seenRawPayloads.add(rawKey)) continue

            val durBucket = if (cand.durationMs > 0L) cand.durationMs / 4_000L else 0L
            val providerFp = buildString {
                append(cand.providerLabel.lowercase())
                append('|')
                append(normalizeToken(cand.title))
                append('|')
                append(normalizeToken(cand.artist))
                append('|')
                append(cand.isWordByWord)
                append('|')
                append(durBucket)
                append('|')
                append(normalizeToken(cand.previewSnippet).take(32))
            }
            if (!seenProviderFingerprints.add(providerFp)) continue
            deduped.add(cand)
        }
        return deduped
    }

    private fun scoreCandidate(
        cand: LyricCandidate,
        normQuery: String,
        durationMsHint: Long,
    ): Int {
        var score = 0
        if (cand.isWordByWord) score += 1_000
        if (cand.hasTranslation) score += 70
        if (cand.hasPhonetic) score += 35

        if (durationMsHint > 0L && cand.durationMs > 0L) {
            val diff = abs(cand.durationMs - durationMsHint)
            score += when {
                diff <= 2_500L -> 420
                diff <= 6_000L -> 260
                diff <= 14_000L -> 90
                diff > 30_000L -> -320
                else -> 0
            }
        }

        if (normQuery.isNotEmpty()) {
            val normTitle = normalizeToken(cand.title)
            val normArtist = normalizeToken(cand.artist)
            if (normTitle.isNotEmpty()) {
                if (normTitle == normQuery || (normTitle + normArtist) == normQuery) {
                    score += 120
                } else if (normQuery.contains(normTitle) || normTitle.contains(normQuery)) {
                    score += 65
                }
            }
            if (normArtist.isNotEmpty() && normQuery.contains(normArtist)) {
                score += 35
            }
        }

        score += when (cand.providerLabel) {
            "AMLLDB" -> 30
            "网易云音乐" -> 26
            "QQ 音乐" -> 24
            "波点音乐" -> 22
            "酷狗音乐" -> 20
            "LRCLIB" -> 10
            else -> 5
        }
        return score
    }

    private fun normalizeToken(raw: String): String =
        LyricSanitizer.normalizeFullWidthAscii(raw)
            .lowercase()
            .replace(Regex("""[\(（][^\)）]*[\)）]"""), "")
            .replace(Regex("""[\s\-_/·,.!?;:'"《》【】\[\]]+"""), "")
}
