package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.LyricCandidateMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricCandidateMatcherTest {

    @Test
    fun nativeLineRankStrictlyProtectsAgainstFuzzyCrossSourceOverrides() {
        assertTrue(
            "Native line-by-line LRC (NetEase/QQ/KuGou) must outrank fuzzy cross-source search",
            LyricCandidateMatcher.RANK_NATIVE_LINE > LyricCandidateMatcher.RANK_FUZZY_CROSS_WORD,
        )
        assertTrue(
            "Exact-ID AMLL TTML word-by-word may still safely upgrade native line-by-line LRC",
            LyricCandidateMatcher.RANK_EXACT_ID_AMLL_WORD > LyricCandidateMatcher.RANK_NATIVE_LINE,
        )
        assertTrue(
            "Native word-by-word (YRC/QRC/KRC) remains the highest online rank",
            LyricCandidateMatcher.RANK_NATIVE_WORD > LyricCandidateMatcher.RANK_EXACT_ID_AMLL_WORD,
        )
    }

    @Test
    fun kuGouNativeValidationRejectsMistaggedWrongSongAndAcceptsAuthenticMatches() {
        // Real matching JP / CN / subtitle variants pass with high confidence
        val bibbidibaScore = LyricCandidateMatcher.validateKuGouNativeCandidate(
            trackTitle = "ビビデバ",
            trackArtist = "星街すいせい",
            trackDurationMs = 165_000L,
            candSong = "ビビデバ (星彗闪耀)",
            candSinger = "星街すいせい",
            candDurationMs = 165_041L,
        )
        assertNotNull("Valid JP song with Chinese subtitle should pass", bibbidibaScore)
        assertTrue("Expected high score for exact title + artist + duration", bibbidibaScore!! >= 85)

        val liveVariantScore = LyricCandidateMatcher.validateKuGouNativeCandidate(
            trackTitle = "红豆",
            trackArtist = "王菲",
            trackDurationMs = 243_000L,
            candSong = "红豆 (Live)",
            candSinger = "王菲",
            candDurationMs = 245_000L,
        )
        assertNotNull("Live edition of matching track should pass", liveVariantScore)

        // Pure hash-only candidate without song metadata stays allowed
        val hashOnlyScore = LyricCandidateMatcher.validateKuGouNativeCandidate(
            trackTitle = "Caramel Pain",
            trackArtist = "星街すいせい",
            trackDurationMs = 179_000L,
            candSong = "",
            candSinger = "",
            candDurationMs = 179_784L,
        )
        assertNotNull("Metadata-less pure hash candidate must not be falsely rejected", hashOnlyScore)

        // Crowd-uploaded wrong Chinese song mis-tagged on Caramel Pain hash MUST be rejected
        val wrongSongScore = LyricCandidateMatcher.validateKuGouNativeCandidate(
            trackTitle = "Caramel Pain",
            trackArtist = "星街すいせい",
            trackDurationMs = 179_000L,
            candSong = "刑天战船",
            candSinger = "某某古风歌手",
            candDurationMs = 180_000L,
        )
        assertNull("Unrelated Chinese song metadata must be rejected", wrongSongScore)

        // Extreme duration mismatch (>35s) rejected
        val wrongDurationScore = LyricCandidateMatcher.validateKuGouNativeCandidate(
            trackTitle = "First Love",
            trackArtist = "宇多田光",
            trackDurationMs = 258_000L,
            candSong = "First Love",
            candSinger = "宇多田光",
            candDurationMs = 95_000L,
        )
        assertNull("Extreme duration mismatch (>35s) must be rejected", wrongDurationScore)
    }

    @Test
    fun crossSourceMatcherRejectsZeroScoreGarbageAndRequiresTitleCompatibility() {
        assertFalse(LyricCandidateMatcher.isTitleCompatible("Caramel Pain", "刑天战船不如官军的水师"))
        assertTrue(LyricCandidateMatcher.isTitleCompatible("First Love", "First Love (2022 Mix)"))
        assertTrue(LyricCandidateMatcher.isTitleCompatible("夜に駆ける", "夜に駆ける - YOASOBI"))

        val rejected = LyricCandidateMatcher.scoreCrossSourceCandidate(
            expectedTitle = "Caramel Pain",
            expectedArtist = "星街すいせい",
            expectedDurationMs = 179_000L,
            candTitle = "完全不相关的中文曲目",
            candArtist = "其他歌手",
            candDurationMs = 179_500L,
        )
        assertNull("Zero-overlap cross-source hit must be rejected even with matching duration", rejected)

        val accepted = LyricCandidateMatcher.scoreCrossSourceCandidate(
            expectedTitle = "First Love",
            expectedArtist = "宇多田光",
            expectedDurationMs = 258_000L,
            candTitle = "First Love",
            candArtist = "宇多田光 / Utada Hikaru",
            candDurationMs = 257_400L,
        )
        assertNotNull("Authentic cross-source match should pass threshold", accepted)
        assertTrue(accepted!! >= LyricCandidateMatcher.MIN_CROSS_SOURCE_SCORE_WITH_ARTIST)
    }
}
