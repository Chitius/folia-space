package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.graphics.Color
import com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.SourceRunState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.player.UserLibraryPersistence
import com.example.foliaspatial.p7f3a9c12.sources.AmllLyricClient
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import com.example.foliaspatial.p7f3a9c12.sources.InMemoryRegistryStore
import com.example.foliaspatial.p7f3a9c12.sources.kugou.KuGouStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.qq.QqMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import java.nio.file.Files
import java.util.Base64
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KuGouPluginAndLibraryTest {

    @Test
    fun krc1BinaryEncryptDecryptAndLanguageAlignmentRoundTrips() {
        val langJson = """
            {
              "content": [
                {"type": 1, "lyricContent": [["第一句中文翻译"], ["第二句中文翻译"]]},
                {"type": 0, "lyricContent": [["di", "yi", "ju"], ["di", "er", "ju"]]}
              ]
            }
        """.trimIndent()
        val langB64 = Base64.getEncoder().encodeToString(langJson.toByteArray(Charsets.UTF_8))
        val plainKrc = """
            [ti:星海漫游]
            [ar:Folia Space]
            [language:$langB64]
            [1000,2400]<0,600,0>星<600,800,0>海<1400,1000,0>漫游
            [4000,2000]<0,900,0>破晓<900,1100,0>微光
        """.trimIndent()

        val encoded = KrcDecryptor.encodeKrcBytesForTest(plainKrc)
        assertEquals('k'.code.toByte(), encoded[0])
        assertEquals('r'.code.toByte(), encoded[1])
        assertEquals('c'.code.toByte(), encoded[2])
        assertEquals('1'.code.toByte(), encoded[3])

        val b64Payload = Base64.getEncoder().encodeToString(encoded)
        val decoded = KrcDecryptor.decodeBase64Krc(b64Payload)
        assertNotNull(decoded)

        val lines = LyricParser.parse(decoded!!, formatHint = "KRC", durationMs = 10_000L)
        assertEquals(2, lines.size)
        assertEquals("星海漫游", lines[0].text)
        assertEquals(3, lines[0].syllables.size)
        assertEquals(1000L, lines[0].syllables[0].startMs)
        assertEquals(1600L, lines[0].syllables[1].startMs)
        assertEquals(2400L, lines[0].syllables[2].startMs)
        assertEquals("第一句中文翻译", lines[0].translation)
        assertEquals("di yi ju", lines[0].phonetic)
        assertEquals("第二句中文翻译", lines[1].translation)
        assertEquals("di er ju", lines[1].phonetic)
    }

    @Test
    fun kugouSignedSearchAndCoverNormalizationMatchUpstreamContract() {
        val (url, headers) = KuGouStandaloneClient.buildSignedSearchUrl(
            keyword = "One Last Kiss",
            page = 1,
            pageSize = 20,
            nowMs = 1_735_344_000_000L,
        )
        assertTrue(url.startsWith("https://complexsearch.kugou.com/v2/search/song?"))
        assertTrue(url.contains("appid=3116"))
        assertTrue(url.contains("clientver=11070"))
        assertTrue(url.contains("platform=AndroidFilter"))
        assertTrue(url.contains("signature="))
        assertEquals("Android14-1070-11070-201-0-SearchSong-wifi", headers["User-Agent"])
        assertEquals("complexsearch.kugou.com", headers["x-router"])

        val normalizedTemplate = KuGouStandaloneClient.normalizeCoverUrl(
            "http://imge.kugou.com/stdmusic/{size}/20240102/20240102998877.jpg",
            size = 400,
        )
        assertEquals("https://imge.kugou.com/stdmusic/400/20240102/20240102998877.jpg", normalizedTemplate)

        val normalizedBare = KuGouStandaloneClient.normalizeCoverUrl("20240506112233.jpg", size = 400)
        assertEquals("https://c1.kgimg.com/stdmusic/400/20240506/20240506112233.jpg", normalizedBare)

        assertEquals(
            "抖音热门推荐｜自带流量 & 爆款BGM",
            QqMusicStandaloneClient.stripHtmlMarkup("抖音<em>热门</em>推荐｜自带流量 &amp; 爆款BGM"),
        )
    }

    @Test
    fun sourcePluginRegistryDefaultsToNeutralSourcesWithoutNetEaseUntilInstalled() {
        val tempDir = Files.createTempDirectory("folia_plugins_test").toFile()
        try {
            val registry = FoliaSourcePluginRegistry(InMemoryRegistryStore(), tempDir)

            // Fresh boot: community mods disabled, NetEase uninstalled & absent from enabledSources
            assertFalse(registry.isCommunityModsEnabled())
            assertFalse(registry.isNetEasePluginInstalled())
            assertTrue(registry.isAnonymousLyricFallbackEnabled())
            val initialEnabled = registry.enabledSources()
            assertTrue(MusicSourceType.QQ_MUSIC in initialEnabled)
            assertTrue(MusicSourceType.KUGOU_MUSIC in initialEnabled)
            assertTrue(MusicSourceType.LOCAL_DEVICE in initialEnabled)
            assertFalse(MusicSourceType.NETEASE_CLOUD in initialEnabled)
            assertFalse(registry.canUseForMatching(MusicSourceType.NETEASE_CLOUD))

            // Switching QQ to MATCHING_ONLY hides it from top bar while keeping matching enabled
            registry.setRunState(MusicSourceType.QQ_MUSIC, SourceRunState.MATCHING_ONLY)
            assertFalse(MusicSourceType.QQ_MUSIC in registry.enabledSources())
            assertTrue(registry.canUseForMatching(MusicSourceType.QQ_MUSIC))

            // Installing folium-netease opts into community mods and mounts NetEase in top bar
            registry.installNetEasePlugin()
            assertTrue(registry.isCommunityModsEnabled())
            assertTrue(registry.isNetEasePluginInstalled())
            assertTrue(MusicSourceType.NETEASE_CLOUD in registry.enabledSources())

            // Uninstalling folium-netease cleanly removes it again
            registry.uninstallNetEasePlugin()
            assertFalse(registry.isNetEasePluginInstalled())
            assertFalse(MusicSourceType.NETEASE_CLOUD in registry.enabledSources())

            // Custom JSON plugin manifest import works
            val imported = registry.importPluginManifestJson(
                """{"id":"custom-subsonic-bridge","name":"My Subsonic Mod","version":"1.2.0","author":"Community"}""",
            )
            assertTrue(imported.isSuccess)
            assertEquals(1, registry.listCustomPlugins().size)
            assertEquals("custom-subsonic-bridge", registry.listCustomPlugins().first().id)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun userLibraryPersistenceRoundTripsFavoritesMultiPinnedHistoryOffsetsAndQueue() {
        val tempDir = Files.createTempDirectory("folia_library_test").toFile()
        try {
            val lib = UserLibraryPersistence(tempDir)
            val trackA = TrackItem(
                id = "qq_001",
                title = "透明水曜日",
                artist = "NOMELON NOLEMON",
                album = "Rule",
                durationMs = 215_000L,
                sourceType = MusicSourceType.QQ_MUSIC,
                sourceRef = "001abc",
                mediaMid = "001media",
            )
            val trackB = TrackItem(
                id = "kugou_hash99",
                title = "雨にうたえば",
                artist = "NOMELON NOLEMON",
                album = "Rule",
                durationMs = 198_000L,
                sourceType = MusicSourceType.KUGOU_MUSIC,
                sourceRef = "hash99",
            )

            assertTrue(lib.toggleLike(trackA))
            lib.recordTrackPlayed(trackA)
            lib.recordTrackPlayed(trackB)
            lib.setTrackLyricOffsetMs(trackA.id, -400L)
            lib.setTrackLyricOffsetMs(trackB.id, 600L)

            val tile1 = PlaylistTile(
                id = "tile_1",
                sourceType = MusicSourceType.QQ_MUSIC,
                title = "年度日系精选",
                subtitle = "12首",
                coverUrl = "https://y.gtimg.cn/a.jpg",
                trackCount = 2,
                preloadedTracks = listOf(trackA, trackB),
            )
            val tile2 = PlaylistTile(
                id = "tile_2",
                sourceType = MusicSourceType.KUGOU_MUSIC,
                title = "深夜纯音钢琴",
                subtitle = "20首",
                coverUrl = "https://c1.kgimg.com/b.jpg",
                trackCount = 1,
                preloadedTracks = listOf(trackB),
            )
            assertTrue(lib.togglePinTile(tile1))
            assertTrue(lib.togglePinTile(tile2))
            lib.saveQueueSession(listOf(trackA, trackB), trackB, positionMs = 42_500L)

            // Reload from disk in a brand-new instance
            val reloaded = UserLibraryPersistence(tempDir)
            assertEquals(1, reloaded.getLikedTracks().size)
            assertTrue(reloaded.isTrackLiked("qq_001"))
            assertEquals(2, reloaded.getPinnedTiles().size)
            assertEquals(listOf("tile_2", "tile_1"), reloaded.getPinnedTiles().map { it.id })
            assertEquals(listOf("kugou_hash99", "qq_001"), reloaded.getRecentTracks().map { it.id })
            assertEquals(-400L, reloaded.getTrackLyricOffsetMs("qq_001"))
            assertEquals(600L, reloaded.getTrackLyricOffsetMs("kugou_hash99"))

            val queueSnap = reloaded.loadQueueSession()
            assertNotNull(queueSnap)
            assertEquals(2, queueSnap!!.queue.size)
            assertEquals("kugou_hash99", queueSnap.currentTrack?.id)
            assertEquals(42_500L, queueSnap.positionMs)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun webPayloadBuilderInjectsCoverDerivedDynamicThemeWhenEnabled() {
        val coverPal = CoverFluidPalette(
            deepBase = Color(0xFF101828),
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFFF472B6),
            accent = Color(0xFFFDE047),
        )
        val stateAuto = PlayerUiState(
            visualConfig = SpatialVisualConfig(
                palette = ThemePaletteId.FOLIA_NOIR,
                useCoverThemeColors = true,
            ),
        )
        val jsonAuto = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = stateAuto,
                transparent = false,
                coverPalette = coverPal,
            ),
        )
        val themeAuto = jsonAuto.getJSONObject("theme")
        assertEquals("封面动态配色", themeAuto.getString("name"))
        assertNotEquals(ThemePaletteId.FOLIA_NOIR.webAccentHex, themeAuto.getString("accentColor"))

        val stateLocked = stateAuto.copy(
            visualConfig = stateAuto.visualConfig.copy(useCoverThemeColors = false),
        )
        val jsonLocked = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = stateLocked,
                transparent = false,
                coverPalette = coverPal,
            ),
        )
        val themeLocked = jsonLocked.getJSONObject("theme")
        assertEquals(ThemePaletteId.FOLIA_NOIR.webAccentHex, themeLocked.getString("accentColor"))
    }

    @Test
    fun amllRateLimiterEnforcesWindowAnd429Cooldown() {
        AmllLyricClient.resetRateLimiterForTest()
        val t0 = 1_000_000L
        repeat(25) {
            assertTrue(AmllLyricClient.tryAcquireRateSlot(t0 + it * 10L))
        }
        assertFalse(AmllLyricClient.tryAcquireRateSlot(t0 + 500L))
        assertTrue(AmllLyricClient.tryAcquireRateSlot(t0 + 61_000L))

        AmllLyricClient.recordHttp429Backoff(t0 + 62_000L)
        assertFalse(AmllLyricClient.tryAcquireRateSlot(t0 + 120_000L))
        assertTrue(AmllLyricClient.tryAcquireRateSlot(t0 + 250_000L))
        AmllLyricClient.resetRateLimiterForTest()
    }
}
