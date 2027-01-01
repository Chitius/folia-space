package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.BoundLyricRecord
import com.example.foliaspatial.p7f3a9c12.model.LyricCandidate
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.player.UserLibraryPersistence
import com.example.foliaspatial.p7f3a9c12.sources.AmllLyricClient
import com.example.foliaspatial.p7f3a9c12.sources.LrcLibClient
import com.example.foliaspatial.p7f3a9c12.sources.UnifiedLyricSearchService
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import java.io.File
import java.nio.file.Files
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricSanitizerAndBackupTest {

    private fun simpleLine(idx: Int, text: String, translation: String? = null, phonetic: String? = null): LyricLine {
        val start = idx * 3_000L
        val end = start + 2_400L
        return LyricLine(
            index = idx,
            startMs = start,
            endMs = end,
            text = text,
            syllables = listOf(
                LyricSyllable(text.take(1).ifEmpty { text }, start, start + 1_000L),
                LyricSyllable(text.drop(1).ifEmpty { " " }, start + 1_000L, end),
            ),
            translation = translation,
            phonetic = phonetic,
        )
    }

    @Test
    fun lyricSanitizerStripsEdgeCreditsAndCopyrightWhilePreservingMiddleLyricsAndShortSnippets() {
        val rawTexts = listOf(
            "星海漫游 - Folia",
            "作词：方文山",
            "作曲：周杰伦",
            "编曲：洪敬尧",
            "制作人：Folia Studio",
            "词不达意地望向夜空",
            "风吹过窗台微凉的光",
            "哼着那首旧曲与熟悉的词",
            "就算世界偶尔沉默无声",
            "每一颗星都在替你闪烁",
            "曲终人未散的温柔回响",
            "穿过云层直到黎明破晓",
            "把所有思念写进晚风里",
            "直到海平面泛起琥珀微光",
            "再次听见心跳的节拍",
            "漫游在无边无际的星河",
            "轻轻拥抱此刻的宁静",
            "留住这一瞬不灭的烟火",
            "OP：Universal Music Publishing",
            "腾讯音乐版权所有，未经许可不得翻唱",
        )
        val rawLines = rawTexts.mapIndexed { idx, text -> simpleLine(idx, text) }

        assertTrue(LyricSanitizer.isCreditOrNoiseLine("作词：方文山", 1, rawLines.size))
        assertTrue(LyricSanitizer.isCreditOrNoiseLine("ＯＰ：Universal Music", 18, rawLines.size))
        assertTrue(LyricSanitizer.isCreditOrNoiseLine("未经著作权人许可不得翻唱", 10, rawLines.size))
        assertFalse(LyricSanitizer.isCreditOrNoiseLine("哼着那首旧曲与熟悉的词", 7, rawLines.size))
        assertFalse(LyricSanitizer.isCreditOrNoiseLine("词不达意地望向夜空", 0, rawLines.size))

        val sanitized = LyricSanitizer.sanitize(rawLines, enabled = true)
        assertEquals(13, sanitized.size)
        assertEquals("词不达意地望向夜空", sanitized.first().text)
        assertTrue(sanitized.any { it.text == "哼着那首旧曲与熟悉的词" })
        assertTrue(sanitized.any { it.text == "曲终人未散的温柔回响" })
        assertEquals("留住这一瞬不灭的烟火", sanitized.last().text)
        // Re-indexed contiguously 0 until sanitized.size
        assertEquals((0 until sanitized.size).toList(), sanitized.map { it.index })

        // Disabled flag leaves credits untouched
        val unsanitized = LyricSanitizer.sanitize(rawLines, enabled = false)
        assertEquals(rawLines.size, unsanitized.size)

        // Short <= 2 line snippets are never emptied
        val shortTwoLine = listOf(
            simpleLine(0, "作词：甲"),
            simpleLine(1, "作曲：乙"),
        )
        assertEquals(2, LyricSanitizer.sanitize(shortTwoLine, enabled = true).size)

        // Safety fallback: 3-line pure-credit snippet never becomes empty
        val allCreditThreeLine = listOf(
            simpleLine(0, "作词：甲"),
            simpleLine(1, "作曲：乙"),
            simpleLine(2, "编曲：丙"),
        )
        assertEquals(3, LyricSanitizer.sanitize(allCreditThreeLine, enabled = true).size)

        // Safety fallback: >= 4 line all-noise snippet also returns original lines rather than empty list
        val allNoiseFourLine = listOf(
            simpleLine(0, "作词：甲"),
            simpleLine(1, "未经许可不得翻唱"),
            simpleLine(2, "腾讯音乐版权所有"),
            simpleLine(3, "OP：Studio"),
        )
        assertEquals(4, LyricSanitizer.sanitize(allNoiseFourLine, enabled = true).size)
    }

    @Test
    fun ttmlSerializerAndLyricParserRoundTripWordByWordTranslationPhoneticAndBackingVocals() {
        val original = listOf(
            LyricLine(
                index = 0,
                startMs = 1_200L,
                endMs = 4_600L,
                text = "One Last Kiss",
                syllables = listOf(
                    LyricSyllable("One", 1_200L, 1_900L),
                    LyricSyllable(" ", 1_900L, 2_050L),
                    LyricSyllable("Last ", 2_050L, 3_100L),
                    LyricSyllable("Kiss", 3_100L, 4_600L),
                ),
                backingText = "初めてのルーヴル",
                translation = "最后的吻 & 永恒记忆",
                phonetic = "wan rasuto kisu",
            ),
            LyricLine(
                index = 1,
                startMs = 5_000L,
                endMs = 8_500L,
                text = "星海漫游",
                syllables = listOf(
                    LyricSyllable("星", 5_000L, 5_800L),
                    LyricSyllable("海", 5_800L, 6_700L),
                    LyricSyllable("漫", 6_700L, 7_500L),
                    LyricSyllable("游", 7_500L, 8_500L),
                ),
                translation = "漫步星辰大海",
                phonetic = "xing hai man you",
            ),
        )

        val serializedTtml = LyricSanitizer.serializeLinesToTtml(original)
        assertTrue(serializedTtml.startsWith("<tt "))
        assertEquals(serializedTtml, LyricSanitizer.serializeLinesToElrc(original))

        // Parses back cleanly both via auto-detection and via QRC·逐字 / KRC·逐字 candidate format labels
        val reparsedAuto = LyricParser.parse(serializedTtml, durationMs = 12_000L)
        val reparsedWithQqLabel = LyricParser.parse(serializedTtml, formatHint = "QRC·逐字", durationMs = 12_000L)
        assertEquals(reparsedAuto, reparsedWithQqLabel)

        assertEquals(2, reparsedAuto.size)
        assertEquals("One Last Kiss", reparsedAuto[0].text)
        assertEquals(1_200L, reparsedAuto[0].startMs)
        assertEquals(4_600L, reparsedAuto[0].endMs)
        assertEquals(3, reparsedAuto[0].syllables.size)
        assertEquals("One ", reparsedAuto[0].syllables[0].text)
        assertEquals(2_050L, reparsedAuto[0].syllables[0].endMs)
        assertEquals("初めてのルーヴル", reparsedAuto[0].backingText)
        assertEquals("最后的吻 & 永恒记忆", reparsedAuto[0].translation)
        assertEquals("wan rasuto kisu", reparsedAuto[0].phonetic)

        assertEquals("星海漫游", reparsedAuto[1].text)
        assertEquals(4, reparsedAuto[1].syllables.size)
        assertEquals(5_800L, reparsedAuto[1].syllables[1].startMs)
        assertEquals("漫步星辰大海", reparsedAuto[1].translation)
        assertEquals("xing hai man you", reparsedAuto[1].phonetic)
    }

    @Test
    fun amllLrcLibAndUnifiedCandidateRankingPrioritizeWordByWordAndCloseDuration() {
        val amllJson = """
            {
              "results": [
                {
                  "id": "amll_101",
                  "title": "晴天",
                  "artists": [{"name": "周杰伦"}],
                  "durationMs": 269000,
                  "ttml": "<tt xmlns=\"http://www.w3.org/ns/ttml\" xmlns:ttm=\"http://www.w3.org/ns/ttml#metadata\"><body><div><p begin=\"1000ms\" end=\"4000ms\"><span begin=\"1000ms\" end=\"2200ms\">故事的</span><span begin=\"2200ms\" end=\"4000ms\">小黄花</span><span ttm:role=\"x-translation\">Little yellow flower</span></p></div></body></tt>"
                }
              ]
            }
        """.trimIndent()
        val amllCandidates = AmllLyricClient.parseSearchCandidatesPayload(
            rawBody = amllJson,
            fallbackQuery = "晴天 周杰伦",
            durationMs = 269_000L,
            limit = 4,
            followUpFetcher = { null },
        )
        assertEquals(1, amllCandidates.size)
        assertEquals("AMLLDB", amllCandidates[0].providerLabel)
        assertEquals("TTML", amllCandidates[0].formatLabel)
        assertTrue(amllCandidates[0].isWordByWord)
        assertTrue(amllCandidates[0].hasTranslation)
        assertEquals("故事的小黄花", amllCandidates[0].previewSnippet)

        val lrcLibJson = """
            [
              {
                "id": 9901,
                "trackName": "晴天",
                "artistName": "周杰伦",
                "duration": 269.0,
                "syncedLyrics": "[00:01.00]作词：周杰伦\n[00:03.00]故事的小黄花\n[00:07.00]从出生那年就飘着\n[00:11.00]童年的荡秋千\n[00:15.00]随记忆一直晃到现在"
              }
            ]
        """.trimIndent()
        val lrcCandidates = LrcLibClient.parseSearchCandidatesJson(lrcLibJson, "晴天", limit = 3)
        assertEquals(1, lrcCandidates.size)
        assertEquals("LRCLIB", lrcCandidates[0].providerLabel)
        assertEquals("LRC", lrcCandidates[0].formatLabel)
        assertFalse(lrcCandidates[0].isWordByWord)
        assertTrue(lrcCandidates[0].previewSnippet.startsWith("故事的小黄花"))

        val wrongDurWord = LyricCandidate(
            id = "qq:far",
            providerLabel = "QQ 音乐",
            formatLabel = "QRC·逐字",
            title = "晴天 (Live)",
            artist = "周杰伦",
            durationMs = 340_000L,
            isWordByWord = true,
            rawLyrics = "<tt><body><div><p begin=\"1000ms\" end=\"3000ms\"><span begin=\"1000ms\" end=\"2000ms\">A</span><span begin=\"2000ms\" end=\"3000ms\">B</span></p></div></body></tt>",
            previewSnippet = "AB",
        )
        val ranked = UnifiedLyricSearchService.rankAndDeduplicateCandidates(
            candidates = listOf(lrcCandidates[0], wrongDurWord, amllCandidates[0], amllCandidates[0]),
            query = "晴天 周杰伦",
            durationMsHint = 269_000L,
        )
        assertEquals(3, ranked.size)
        assertEquals("amll:amll_101", ranked[0].id)
        assertEquals("qq:far", ranked[1].id)
        assertEquals("lrclib:9901", ranked[2].id)
    }

    @Test
    fun userLibraryPersistenceCustomPlaylistsBoundLyricsAndBackupExportImportRoundTrip() {
        val dirSource = Files.createTempDirectory("folia_backup_src").toFile()
        val dirTarget = Files.createTempDirectory("folia_backup_dst").toFile()
        try {
            val lib1 = UserLibraryPersistence(dirSource)
            val qqTrack = TrackItem(
                id = "qq_mid_01",
                title = "夜航星",
                artist = "不才",
                album = "我的三体",
                durationMs = 248_000L,
                sourceType = MusicSourceType.QQ_MUSIC,
                sourceRef = "mid_01",
            )
            val kugouTrack = TrackItem(
                id = "kugou_hash_02",
                title = "光亮",
                artist = "周深",
                album = "紫禁城",
                durationMs = 276_000L,
                sourceType = MusicSourceType.KUGOU_MUSIC,
                sourceRef = "hash_02",
            )
            val localTrack = TrackItem(
                id = "local_03",
                title = "Headset Demo",
                artist = "Local Artist",
                album = "FoliaSpace",
                durationMs = 190_000L,
                sourceType = MusicSourceType.LOCAL_DEVICE,
                audioPath = "/sdcard/Music/FoliaSpace/demo.flac",
            )

            // 1. Custom cross-source playlist CRUD + rotating accents
            val pl1 = lib1.createCustomPlaylist("跨平台深夜混编", initialTrack = qqTrack)
            val pl2 = lib1.createCustomPlaylist("临时歌单")
            assertEquals(0xFF70D6FFL, pl1.accentColorHex)
            assertEquals(0xFFF5B841L, pl2.accentColorHex)
            assertTrue(lib1.addTrackToCustomPlaylist(pl1.id, kugouTrack))
            assertTrue(lib1.addTrackToCustomPlaylist(pl1.id, localTrack))
            // Duplicate track id is deduplicated and moved to front
            assertTrue(lib1.addTrackToCustomPlaylist(pl1.id, qqTrack))
            val loadedPl1 = lib1.getCustomPlaylists().first { it.id == pl1.id }
            assertEquals(listOf("qq_mid_01", "local_03", "kugou_hash_02"), loadedPl1.tracks.map { it.id })

            assertTrue(lib1.removeTrackFromCustomPlaylist(pl1.id, "local_03"))
            assertEquals(listOf("qq_mid_01", "kugou_hash_02"), lib1.getCustomPlaylists().first { it.id == pl1.id }.tracks.map { it.id })

            assertTrue(lib1.renameCustomPlaylist(pl1.id, "星海跨源精选"))
            assertEquals("星海跨源精选", lib1.getCustomPlaylists().first { it.id == pl1.id }.name)
            assertTrue(lib1.deleteCustomPlaylist(pl2.id))
            assertEquals(1, lib1.getCustomPlaylists().size)

            // 2. Bound custom lyrics persistence across disk reload
            val boundRecord = BoundLyricRecord(
                trackId = qqTrack.id,
                providerLabel = "AMLLDB",
                formatLabel = "TTML",
                rawLyrics = "<tt><body><div><p begin=\"1000ms\" end=\"3000ms\"><span begin=\"1000ms\" end=\"3000ms\">执念的鱼</span></p></div></body></tt>",
                boundAtMs = 1_735_344_123_000L,
            )
            lib1.setBoundLyric(boundRecord)
            lib1.setBoundLyric(
                BoundLyricRecord(
                    trackId = localTrack.id,
                    providerLabel = "LRCLIB",
                    formatLabel = "LRC",
                    rawLyrics = "[00:01.00]Temporary",
                ),
            )
            assertTrue(lib1.clearBoundLyric(localTrack.id))
            assertNull(lib1.getBoundLyric(localTrack.id))
            assertNotNull(lib1.getBoundLyric(qqTrack.id))

            // 3. Favorites, pinned tiles, and offsets
            assertTrue(lib1.toggleLike(qqTrack))
            assertTrue(lib1.toggleLike(kugouTrack))
            lib1.setTrackLyricOffsetMs(qqTrack.id, -500L)
            val pinned = PlaylistTile(
                id = "pinned_tile_1",
                sourceType = MusicSourceType.QQ_MUSIC,
                title = "空间热歌榜",
                subtitle = "2首",
                coverUrl = "https://y.gtimg.cn/cover.jpg",
                trackCount = 2,
                preloadedTracks = listOf(qqTrack, kugouTrack),
            )
            assertTrue(lib1.togglePinTile(pinned))

            // Reload lib1 from disk directly to confirm persistence before backup
            val lib1Reloaded = UserLibraryPersistence(dirSource)
            assertEquals(1, lib1Reloaded.getCustomPlaylists().size)
            assertEquals("星海跨源精选", lib1Reloaded.getCustomPlaylists().first().name)
            assertEquals(boundRecord.rawLyrics, lib1Reloaded.getBoundLyric(qqTrack.id)?.rawLyrics)

            // 4. Full JSON backup export -> file -> fresh instance import round-trip
            val backupFile = File(dirSource, "exports/folia_backup.json")
            assertTrue(lib1Reloaded.exportBackupToFile(backupFile).isSuccess)
            val exportedObj = JSONObject(backupFile.readText(Charsets.UTF_8))
            assertEquals(1, exportedObj.getInt("version"))
            assertEquals("Folia Space", exportedObj.getString("app"))

            val lib2 = UserLibraryPersistence(dirTarget)
            val summary = lib2.importBackupFromFile(backupFile, merge = true).getOrThrow()
            assertEquals(2, summary.likedCount)
            assertEquals(1, summary.pinnedCount)
            assertEquals(1, summary.customPlaylistCount)
            assertEquals(1, summary.offsetCount)
            assertEquals(1, summary.boundLyricCount)

            // Verify lib2 in-memory AND reloaded-from-disk state
            val lib2Reloaded = UserLibraryPersistence(dirTarget)
            assertEquals(listOf("kugou_hash_02", "qq_mid_01"), lib2Reloaded.getLikedTracks().map { it.id })
            assertEquals(listOf("pinned_tile_1"), lib2Reloaded.getPinnedTiles().map { it.id })
            assertEquals(1, lib2Reloaded.getCustomPlaylists().size)
            assertEquals(
                listOf("qq_mid_01", "kugou_hash_02"),
                lib2Reloaded.getCustomPlaylists().first().tracks.map { it.id },
            )
            assertEquals(-500L, lib2Reloaded.getTrackLyricOffsetMs(qqTrack.id))
            assertEquals("AMLLDB", lib2Reloaded.getBoundLyric(qqTrack.id)?.providerLabel)
            assertEquals(boundRecord.rawLyrics, lib2Reloaded.getBoundLyric(qqTrack.id)?.rawLyrics)

            // Re-importing with merge = true causes zero duplication
            lib2Reloaded.importBackupJson(lib1Reloaded.exportBackupJson(), merge = true).getOrThrow()
            assertEquals(2, lib2Reloaded.getLikedTracks().size)
            assertEquals(1, lib2Reloaded.getCustomPlaylists().size)
            assertEquals(2, lib2Reloaded.getCustomPlaylists().first().tracks.size)

            // Invalid unrelated JSON fails validation cleanly
            assertTrue(lib2Reloaded.importBackupJson("""{"unrelated":true}""").isFailure)
        } finally {
            dirSource.deleteRecursively()
            dirTarget.deleteRecursively()
        }
    }

    @Test
    fun foliaWebPayloadBuilderHonorsSubtitleTogglesAndCreditSanitizerFlag() {
        val lines = listOf(
            simpleLine(0, "作词：方文山", translation = "Lyricist", phonetic = "zuo ci"),
            simpleLine(1, "第一句正式歌词", translation = "First real lyric", phonetic = "di yi ju"),
            simpleLine(2, "第二句正式歌词", translation = "Second real lyric", phonetic = "di er ju"),
            simpleLine(3, "第三句正式歌词", translation = "Third real lyric", phonetic = "di san ju"),
            simpleLine(4, "第四句正式歌词", translation = "Fourth real lyric", phonetic = "di si ju"),
            simpleLine(5, "未经许可不得翻唱", translation = "Copyright notice", phonetic = "ban quan"),
        )

        // Case 1: filterLyricCredits = true, showTranslation = false, showPhonetic = false
        val filteredNoSubsState = PlayerUiState(
            parsedLyrics = lines,
            visualConfig = SpatialVisualConfig(
                filterLyricCredits = true,
                showTranslation = false,
                showPhonetic = false,
            ),
        )
        val jsonFiltered = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = filteredNoSubsState,
                transparent = false,
            ),
        )
        assertEquals("none", jsonFiltered.getString("subtitleContentMode"))
        val filteredLinesArr = jsonFiltered.getJSONObject("lyrics").getJSONArray("lines")
        assertEquals(4, filteredLinesArr.length())
        assertEquals("line-0", filteredLinesArr.getJSONObject(0).getString("id"))
        assertEquals("第一句正式歌词", filteredLinesArr.getJSONObject(0).getString("fullText"))
        assertFalse(filteredLinesArr.getJSONObject(0).has("translation"))
        assertFalse(filteredLinesArr.getJSONObject(0).has("romanization"))

        // Case 2: filterLyricCredits = false, showTranslation = true, showPhonetic = true
        val rawFullSubsState = PlayerUiState(
            parsedLyrics = lines,
            visualConfig = SpatialVisualConfig(
                filterLyricCredits = false,
                showTranslation = true,
                showPhonetic = true,
            ),
        )
        val jsonUnfiltered = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = rawFullSubsState,
                transparent = false,
            ),
        )
        // Inline secondary lyrics follow showTranslation/showPhonetic while bottom <VisualizerSubtitleOverlay> stays suppressed.
        assertEquals("both", jsonUnfiltered.getString("subtitleContentMode"))
        assertEquals(0.0, jsonUnfiltered.getDouble("subtitleOverlayOpacity"), 0.001)
        assertFalse(jsonUnfiltered.getBoolean("hideTranslationSubtitle"))
        val rawLinesArr = jsonUnfiltered.getJSONObject("lyrics").getJSONArray("lines")
        assertEquals(6, rawLinesArr.length())
        assertEquals("作词：方文山", rawLinesArr.getJSONObject(0).getString("fullText"))
        assertEquals("First real lyric", rawLinesArr.getJSONObject(1).getString("translation"))
        assertEquals("di yi ju", rawLinesArr.getJSONObject(1).getString("romanization"))
    }

    @Test
    fun unifiedLyricSearchResolvesNetEaseSongIdAndRanksNetEaseYrcCandidates() {
        val trackWithNumeric = TrackItem(
            id = "ne_186016",
            title = "晴天",
            artist = "周杰伦",
            album = "叶惠美",
            durationMs = 269_000L,
            sourceType = MusicSourceType.NETEASE_CLOUD,
            sourceRef = "186016",
            numericSongId = 186016L,
        )
        val trackFallbackSourceRef = trackWithNumeric.copy(numericSongId = 0L, id = "custom_1", sourceRef = "29759733")
        val trackFallbackPrefixedId = trackWithNumeric.copy(numericSongId = 0L, id = "ne_1901371647", sourceRef = "bad")
        assertEquals(186016L, UnifiedLyricSearchService.resolveNetEaseNumericSongId(trackWithNumeric))
        assertEquals(29759733L, UnifiedLyricSearchService.resolveNetEaseNumericSongId(trackFallbackSourceRef))
        assertEquals(1901371647L, UnifiedLyricSearchService.resolveNetEaseNumericSongId(trackFallbackPrefixedId))

        val neTtml = LyricSanitizer.serializeLinesToTtml(
            listOf(
                LyricLine(
                    index = 0,
                    startMs = 1_000L,
                    endMs = 4_000L,
                    text = "故事的小黄花",
                    syllables = listOf(
                        LyricSyllable("故事的", 1_000L, 2_200L),
                        LyricSyllable("小黄花", 2_200L, 4_000L),
                    ),
                    translation = "Little yellow flower",
                ),
            ),
        )
        val reparsed = LyricParser.parse(neTtml, formatHint = "YRC·逐字", durationMs = 269_000L)
        assertEquals(1, reparsed.size)
        assertEquals("故事的小黄花", reparsed[0].text)
        assertEquals(2, reparsed[0].syllables.size)

        val neCandidate = LyricCandidate(
            id = "netease:186016",
            providerLabel = "网易云音乐",
            formatLabel = "YRC·逐字",
            title = "晴天",
            artist = "周杰伦",
            durationMs = 269_000L,
            isWordByWord = true,
            hasTranslation = true,
            rawLyrics = neTtml,
            previewSnippet = "故事的小黄花",
        )
        val qqCandidate = neCandidate.copy(
            id = "qq:0039MnYb0qxYhV",
            providerLabel = "QQ 音乐",
            formatLabel = "QRC·逐字",
            rawLyrics = neTtml + " ",
        )
        val lrcCandidate = LyricCandidate(
            id = "lrclib:1",
            providerLabel = "LRCLIB",
            formatLabel = "LRC",
            title = "晴天",
            artist = "周杰伦",
            durationMs = 269_000L,
            isWordByWord = false,
            rawLyrics = "[00:01.00]故事的小黄花",
            previewSnippet = "故事的小黄花",
        )
        val ranked = UnifiedLyricSearchService.rankAndDeduplicateCandidates(
            candidates = listOf(lrcCandidate, qqCandidate, neCandidate),
            query = "晴天 周杰伦",
            durationMsHint = 269_000L,
        )
        // Note: qqCandidate trimmed rawLyrics equals neCandidate -> dedup keeps higher-scoring 网易云音乐 first!
        assertEquals(2, ranked.size)
        assertEquals("netease:186016", ranked[0].id)
        assertEquals("网易云音乐", ranked[0].providerLabel)
        assertEquals("lrclib:1", ranked[1].id)
    }
}
