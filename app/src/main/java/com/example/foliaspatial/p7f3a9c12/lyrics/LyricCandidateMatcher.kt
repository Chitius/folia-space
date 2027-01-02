package com.example.foliaspatial.p7f3a9c12.lyrics

import kotlin.math.abs

/**
 * Deterministic title/artist/duration validation & confidence scoring for native KuGou KRC
 * candidates and cross-source QQ/KuGou/AMLL lyric fallback.
 *
 * Prevents crowd-uploaded mis-tagged KuGou hash candidates and zero-score cross-source hits
 * from overriding authentic lyrics or displaying unrelated songs.
 */
object LyricCandidateMatcher {

    const val MIN_CROSS_SOURCE_SCORE_WITH_ARTIST = 55
    const val MIN_CROSS_SOURCE_SCORE_NO_ARTIST = 50
    const val MAX_NATIVE_DURATION_DIFF_MS = 35_000L
    const val MAX_CROSS_SOURCE_DURATION_DIFF_MS = 18_000L

    private val parenEditionRegex = Regex(
        "\\s*[\\(（\\[【][^\\)）\\]】]{1,40}[\\)）\\]】]",
    )
    private val featSuffixRegex = Regex(
        "\\s*(?:feat\\.?|ft\\.?|featuring)\\s+.*$",
        RegexOption.IGNORE_CASE,
    )
    private val nonTokenRegex = Regex("[^\\p{L}\\p{N}]")
    private val artistSplitRegex = Regex("\\s*[/、,&+×xX]\\s*|\\s+(?:feat\\.?|ft\\.?|with)\\s+", RegexOption.IGNORE_CASE)

    /**
     * Normalizes a song title by removing bracketed edition tags (e.g. `(Live)`, `(星彗闪耀)`),
     * trailing `feat.` suffixes, punctuation, and whitespace, lowercasing Latin letters.
     */
    fun normalizeTitle(raw: String): String {
        val stripped = raw
            .replace(parenEditionRegex, " ")
            .replace(featSuffixRegex, "")
            .trim()
        val primary = stripped.lowercase().replace(nonTokenRegex, "")
        if (primary.isNotEmpty()) return primary
        return raw.lowercase().replace(nonTokenRegex, "")
    }

    /**
     * Full raw normalization preserving bracketed text so alternate/translated subtitles
     * inside parentheses (e.g. `"ビビデバ (星彗闪耀)"`) still match either part cleanly.
     */
    fun normalizeRaw(raw: String): String =
        raw.lowercase().replace(nonTokenRegex, "")

    fun splitNormalizedArtists(raw: String): List<String> =
        raw.split(artistSplitRegex)
            .map { it.lowercase().replace(nonTokenRegex, "") }
            .filter { it.isNotEmpty() }

    /**
     * Returns `true` when [candidateTitle] credibly matches [expectedTitle]:
     * - exact normalized match (stripped or full raw),
     * - containment when the shorter normalized form has >= 2 characters,
     * - or >= 55% character-overlap coverage on the shorter string when both have >= 3 chars.
     */
    fun isTitleCompatible(expectedTitle: String, candidateTitle: String): Boolean {
        val expBase = normalizeTitle(expectedTitle)
        val candBase = normalizeTitle(candidateTitle)
        if (expBase.isEmpty() || candBase.isEmpty()) return false
        if (expBase == candBase) return true

        val expRaw = normalizeRaw(expectedTitle)
        val candRaw = normalizeRaw(candidateTitle)
        if (expRaw == candRaw) return true

        val pairs = listOf(expBase to candBase, expRaw to candRaw)
        for ((a, b) in pairs) {
            val shorterLen = minOf(a.length, b.length)
            if (shorterLen >= 2 && (a.contains(b) || b.contains(a))) {
                return true
            }
        }

        // Character-multiset overlap for minor spelling/romanization or subtitle variations
        if (expBase.length >= 3 && candBase.length >= 3) {
            val overlap = multisetCharOverlap(expBase, candBase)
            val shorter = minOf(expBase.length, candBase.length)
            if (overlap.toFloat() / shorter.toFloat() >= 0.55f) {
                return true
            }
        }
        return false
    }

    fun isArtistCompatible(expectedArtist: String, candidateArtist: String): Boolean {
        val expList = splitNormalizedArtists(expectedArtist)
        val candList = splitNormalizedArtists(candidateArtist)
        if (expList.isEmpty() || candList.isEmpty()) return false
        for (ea in expList) {
            for (ca in candList) {
                if (ea == ca) return true
                if (minOf(ea.length, ca.length) >= 2 && (ea.contains(ca) || ca.contains(ea))) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Validates and scores a KuGou native `krcs.kugou.com/search` candidate against the playing track.
     *
     * Returns `null` when candidate metadata explicitly contradicts the track (wrong song name or
     * extreme duration mismatch > 35s). Blank `candSong` (pure hash-only server entry) returns `0`
     * so valid metadata-less hash hits are never falsely rejected.
     */
    fun validateKuGouNativeCandidate(
        trackTitle: String,
        trackArtist: String,
        trackDurationMs: Long,
        candSong: String,
        candSinger: String,
        candDurationMs: Long,
    ): Int? {
        if (trackDurationMs > 0L && candDurationMs > 0L) {
            if (abs(candDurationMs - trackDurationMs) > MAX_NATIVE_DURATION_DIFF_MS) {
                return null
            }
        }
        val cleanCandSong = candSong.trim()
        val cleanTrackTitle = trackTitle.trim()
        if (cleanCandSong.isEmpty() || cleanTrackTitle.isEmpty()) {
            return 0
        }
        if (!isTitleCompatible(cleanTrackTitle, cleanCandSong)) {
            return null
        }

        var score = 0
        val expBase = normalizeTitle(cleanTrackTitle)
        val candBase = normalizeTitle(cleanCandSong)
        score += if (expBase == candBase) 60 else 35

        if (trackArtist.isNotBlank() && candSinger.isNotBlank()) {
            if (isArtistCompatible(trackArtist, candSinger)) {
                score += 25
            }
        }
        if (trackDurationMs > 0L && candDurationMs > 0L) {
            val diff = abs(candDurationMs - trackDurationMs)
            score += when {
                diff <= 3_500L -> 25
                diff <= 10_000L -> 12
                else -> 0
            }
        }
        return score
    }

    /**
     * Validates and scores a fuzzy cross-source (QQ / KuGou / AMLL search) lyric candidate.
     * Returns `null` if title is incompatible, duration differs by > 18s, or total confidence
     * falls below the minimum acceptance threshold.
     */
    fun scoreCrossSourceCandidate(
        expectedTitle: String,
        expectedArtist: String,
        expectedDurationMs: Long,
        candTitle: String,
        candArtist: String,
        candDurationMs: Long,
    ): Int? {
        if (!isTitleCompatible(expectedTitle, candTitle)) return null
        if (expectedDurationMs > 0L && candDurationMs > 0L) {
            if (abs(candDurationMs - expectedDurationMs) > MAX_CROSS_SOURCE_DURATION_DIFF_MS) {
                return null
            }
        }

        var score = 0
        val expBase = normalizeTitle(expectedTitle)
        val candBase = normalizeTitle(candTitle)
        score += if (expBase == candBase) 60 else 35

        val hasExpectedArtist = expectedArtist.isNotBlank()
        if (hasExpectedArtist && candArtist.isNotBlank()) {
            if (isArtistCompatible(expectedArtist, candArtist)) {
                score += 25
            }
        }
        if (expectedDurationMs > 0L && candDurationMs > 0L) {
            val diff = abs(candDurationMs - expectedDurationMs)
            score += when {
                diff <= 3_500L -> 25
                diff <= 9_000L -> 12
                else -> 0
            }
        }

        val threshold = if (hasExpectedArtist) {
            MIN_CROSS_SOURCE_SCORE_WITH_ARTIST
        } else {
            MIN_CROSS_SOURCE_SCORE_NO_ARTIST
        }
        return score.takeIf { it >= threshold }
    }

    /**
     * Monotonic lyric rank hierarchy:
     * - 5: Native source word-by-word (YRC / QRC / KRC / native TTML)
     * - 4: Exact platform-ID AMLL TTML word-by-word (e.g. `ncm/<songId>`, `qq/<songId>`)
     * - 3: Native source line-by-line LRC (strictly protected against fuzzy cross-source overrides)
     * - 2: Fuzzy title-search word-by-word (QQ/KuGou/AMLL search, gated by [scoreCrossSourceCandidate])
     * - 1: Fuzzy line-by-line fallback (LRCLIB / fuzzy AMLL line)
     */
    const val RANK_NATIVE_WORD = 5
    const val RANK_EXACT_ID_AMLL_WORD = 4
    const val RANK_NATIVE_LINE = 3
    const val RANK_FUZZY_CROSS_WORD = 2
    const val RANK_FUZZY_LINE = 1

    private fun multisetCharOverlap(a: String, b: String): Int {
        val counts = HashMap<Char, Int>(a.length)
        for (ch in a) counts[ch] = (counts[ch] ?: 0) + 1
        var matched = 0
        for (ch in b) {
            val rem = counts[ch] ?: 0
            if (rem > 0) {
                matched++
                counts[ch] = rem - 1
            }
        }
        return matched
    }
}
