package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.model.AudioStreamSpec
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.SourceRunState
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import com.example.foliaspatial.p7f3a9c12.sources.InMemoryRegistryStore
import com.example.foliaspatial.p7f3a9c12.sources.bodian.BodianStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.fnmusic.FnMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.lxmusic.LxMusicCatalogClient
import com.example.foliaspatial.p7f3a9c12.sources.lxmusic.LxMusicScriptStore
import com.example.foliaspatial.p7f3a9c12.sources.ytm.YouTubeMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.ui.spatial.filterTopBarVisibleSources
import java.nio.file.Files
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedSourcesTest {

    @Test
    fun bodianSigningWordTimingAndAwlrcParserWorkEndToEnd() {
        val sig1 = BodianStandaloneClient.signQuery(
            path = "/api/search/music/list",
            params = linkedMapOf("keyword" to "红豆", "uid" to "-1", "token" to "", "timestamp" to "1700000000000"),
            body = "",
        )
        assertEquals(32, sig1.length)
        val sigWithBody = BodianStandaloneClient.signQuery(
            path = "/api/play/music/v2/checkRight",
            params = linkedMapOf("musicId" to "326890", "uid" to "-1", "token" to "", "timestamp" to "1700000000000"),
            body = """{"musicId":326890,"freeSign":""}""",
        )
        assertEquals(32, sigWithBody.length)
        assertTrue(sig1 != sigWithBody)

        // Kuwo octal factor [kuwo:13] => octal 13 = decimal 11 => startFactor=1, durationFactor=1
        // <a,b> where start=(a+b)/2, dur=(a-b)/2 => <329,-329> => start=0, dur=329; <658,0> => start=329, dur=329
        val rawBodianLrcx = """
            [kuwo:13]
            [00:12.000]<329,-329>红<658,0>豆<987,329>
        """.trimIndent()
        val decoded = BodianStandaloneClient.decodeBodianWordTiming(rawBodianLrcx)
        assertNotNull(decoded)
        assertTrue(decoded!!.contains("<0,329>红<329,329>豆"))

        val parsed = LyricParser.parse(decoded, durationMs = 240_000L)
        assertEquals(1, parsed.size)
        assertEquals("红豆", parsed[0].text)
        assertFalse("Decoded Bodian AWLRC must produce authentic word timings", parsed[0].isSyntheticSyllables)
        assertTrue(parsed[0].hasAuthenticWordTimings)
        assertEquals(2, parsed[0].syllables.size)
        assertEquals(12_000L, parsed[0].syllables[0].startMs)
        assertEquals(12_329L, parsed[0].syllables[0].endMs)
        assertEquals(12_329L, parsed[0].syllables[1].startMs)

        assertEquals(
            "https://img1.kuwo.cn/star/albumcover/120/1.jpg",
            BodianStandaloneClient.normalizeCoverUrl("http://img1.kuwo.cn/star/albumcover/120/1.jpg"),
        )
    }

    @Test
    fun fnMusicServerResolutionRelayCookiePrivateHostAndHashMatchSpec() {
        assertEquals(
            listOf("https://myhome.5ddd.com", "https://myhome.fnos.net"),
            FnMusicStandaloneClient.resolveServerCandidates("myhome"),
        )
        assertEquals(
            listOf("localhost"),
            FnMusicStandaloneClient.resolveServerCandidates("localhost"),
        )
        assertEquals(
            listOf("192.168.1.10:5666"),
            FnMusicStandaloneClient.resolveServerCandidates("192.168.1.10:5666"),
        )

        assertEquals("https://myhome.5ddd.com", FnMusicStandaloneClient.normalizeBase("https://5ddd.com/myhome/music/"))
        assertEquals("https://myhome.fnos.net", FnMusicStandaloneClient.normalizeBase("http://www.fnos.net/myhome"))
        assertEquals("http://192.168.1.10:5666", FnMusicStandaloneClient.normalizeBase("192.168.1.10:5666/"))

        assertFalse(FnMusicStandaloneClient.usesRelayCookie("https://myhome.5ddd.com"))
        assertTrue(FnMusicStandaloneClient.usesRelayCookie("https://myhome.fnos.net"))
        assertFalse(FnMusicStandaloneClient.usesRelayCookie("http://192.168.1.10:5666"))

        assertTrue(FnMusicStandaloneClient.isPrivateHost("192.168.1.10"))
        assertTrue(FnMusicStandaloneClient.isPrivateHost("10.0.0.5"))
        assertTrue(FnMusicStandaloneClient.isPrivateHost("172.16.4.2"))
        assertTrue(FnMusicStandaloneClient.isPrivateHost("localhost"))
        assertTrue(FnMusicStandaloneClient.isPrivateHost("nas.local"))
        assertFalse(FnMusicStandaloneClient.isPrivateHost("myhome.5ddd.com"))
        assertFalse(FnMusicStandaloneClient.isPrivateHost("8.8.8.8"))

        assertEquals(
            "music-token=tok123; mode=relay",
            FnMusicStandaloneClient.buildAuthCookie("tok123", relay = true),
        )
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            FnMusicStandaloneClient.sha256Hex("hello"),
        )
    }

    @Test
    fun ytmAuthHashCoverUpgradeTimedLyricsAndFormatPickerWork() {
        val sapisid = YouTubeMusicStandaloneClient.extractSapisidFromCookie(
            "SID=abc; __Secure-3PAPISID=secret_val_99; HSID=def",
        )
        assertEquals("secret_val_99", sapisid)
        val auth = YouTubeMusicStandaloneClient.computeSapisidHash("secret_val_99", epochSec = 1700000000L)
        assertTrue(auth.startsWith("SAPISIDHASH 1700000000_"))
        assertEquals("SAPISIDHASH 1700000000_".length + 40, auth.length)

        assertEquals(
            "https://lh3.googleusercontent.com/abc=w544-h544-l90-rj",
            YouTubeMusicStandaloneClient.upgradeYtmSquareCover("https://lh3.googleusercontent.com/abc=w120-h120-l90-rj"),
        )
        assertEquals(
            "https://lh3.googleusercontent.com/abc=w800-h450-l90-rj",
            YouTubeMusicStandaloneClient.upgradeYtmSquareCover("https://lh3.googleusercontent.com/abc=w800-h450-l90-rj"),
        )

        val lyricsPage = JSONObject(
            """
            {
              "contents": {
                "elementRenderer": {
                  "newElement": {
                    "type": {
                      "componentType": {
                        "model": {
                          "timedLyricsModel": {
                            "lyricsData": {
                              "timedLyricsData": [
                                {"lyricLine": "♪", "cueRange": {"startTimeMilliseconds": "1000"}},
                                {"lyricLine": "还没好好地感受", "cueRange": {"startTimeMilliseconds": "14250"}},
                                {"lyricLine": "雪花绽放的气候", "cueRange": {"startTimeMilliseconds": "18500"}}
                              ]
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )
        val lrc = YouTubeMusicStandaloneClient.parseTimedLyricsToLrc(lyricsPage)
        assertNotNull(lrc)
        assertFalse("Pure ♪ break marker must be skipped", lrc!!.contains("♪"))
        assertTrue(lrc.contains("[00:14.250]还没好好地感受"))
        assertTrue(lrc.contains("[00:18.500]雪花绽放的气候"))

        val formats = JSONArray(
            """
            [
              {"itag": 249, "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 52000, "url": "https://rr1.googlevideo.com/249"},
              {"itag": 250, "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 66000, "url": "https://rr1.googlevideo.com/250"},
              {"itag": 140, "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 130000, "url": "https://rr1.googlevideo.com/140"},
              {"itag": 251, "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 135000, "url": "https://rr1.googlevideo.com/251"}
            ]
            """.trimIndent(),
        )
        val highPick = YouTubeMusicStandaloneClient.selectBestAudioFormat(formats, OnlineAudioQuality.EXHIGH)
        assertNotNull(highPick)
        assertTrue(highPick!!.optInt("itag") in setOf(140, 251))
        val stdPick = YouTubeMusicStandaloneClient.selectBestAudioFormat(formats, OnlineAudioQuality.STANDARD)
        assertNotNull(stdPick)
        assertTrue(stdPick!!.optInt("itag") in setOf(250, 249, 139))
    }

    @Test
    fun lxMusicScriptParserEgressGuardCatalogAndMusicInfoMatchUpstream() {
        val rawScript = """
            /**
             * @name 测试自定义源
             * @description 演示 LX 脚本解析
             * @version 2.3.1
             * @author FoliaTest
             */
            const { EVENT_NAMES, on, send, request } = globalThis.lx;
            send(EVENT_NAMES.inited, { status: true, sources: { kw: { actions: ['musicUrl'], qualitys: ['128k', '320k'] } } });
        """.trimIndent()

        val header = LxMusicScriptStore.parseLxHeader(rawScript, "fallback.js")
        assertEquals("测试自定义源", header.name)
        assertEquals("2.3.1", header.version)
        assertEquals("FoliaTest", header.author)
        assertTrue(LxMusicScriptStore.validateLxScript(rawScript).isSuccess)
        assertTrue(LxMusicScriptStore.validateLxScript("<html><body>Not a script</body></html>").isFailure)

        val wrappedJson = JSONObject().put("script", rawScript).toString()
        assertEquals(rawScript, LxMusicScriptStore.normalizeLxScript(wrappedJson))

        val declared = LxMusicScriptStore.sanitizeDeclaredSources(
            JSONObject(
                """
                {
                  "kw": {"actions": ["musicUrl", "lyric"], "qualitys": ["128k", "320k", "flac"]},
                  "tx": {"actions": ["musicUrl"], "qualities": ["320k"]},
                  "unknown": {"actions": ["musicUrl"], "qualitys": ["128k"]}
                }
                """.trimIndent(),
            ),
        )
        assertEquals(setOf("kw", "tx"), declared.keys)
        assertEquals(listOf("128k", "320k", "flac"), declared["kw"]!!.second)
        assertEquals(listOf("320k"), declared["tx"]!!.second)

        // SSRF egress guard strictly blocks loopback, private LAN, metadata & non-HTTP schemes
        assertTrue(LxMusicScriptStore.isEgressUrlAllowed("https://api.example.com/play?id=1"))
        assertFalse(LxMusicScriptStore.isEgressUrlAllowed("http://127.0.0.1:32107/api/state"))
        assertFalse(LxMusicScriptStore.isEgressUrlAllowed("http://localhost:8080/secret"))
        assertFalse(LxMusicScriptStore.isEgressUrlAllowed("http://192.168.1.1/admin"))
        assertFalse(LxMusicScriptStore.isEgressUrlAllowed("http://10.0.0.1/internal"))
        assertFalse(LxMusicScriptStore.isEgressUrlAllowed("http://169.254.169.254/latest/meta-data"))
        assertFalse(LxMusicScriptStore.isEgressUrlAllowed("file:///etc/passwd"))

        // Kuwo single-quote JSON & quality picker & musicInfo aliases
        val loose = LxMusicCatalogClient.parseLooseJson("{'TOTAL':'1','abslist':[{'SONGNAME':'红豆'}]}")
        assertNotNull(loose)
        assertEquals("1", loose!!.optString("TOTAL"))
        assertEquals("320k", LxMusicCatalogClient.pickLxQuality("flac", listOf("128k", "320k")))
        assertEquals("flac", LxMusicCatalogClient.pickLxQuality("flac", listOf("128k", "320k", "flac")))

        val track = TrackItem(
            id = "lx_tx_001",
            title = "红豆",
            artist = "王菲",
            album = "唱游",
            durationMs = 259_000L,
            sourceType = MusicSourceType.LX_MUSIC,
            sourceRef = "tx:0039MnYb0qxYhV",
            mediaMid = "0039MnYb0qxYhV",
            coverUrl = "https://y.qq.com/cover.jpg",
        )
        val info = LxMusicCatalogClient.buildMusicInfoJson("tx", "0039MnYb0qxYhV", track)
        assertEquals("tx", info.optString("source"))
        assertEquals("0039MnYb0qxYhV", info.optString("songmid"))
        assertEquals("04:19", info.optString("interval"))
    }

    @Test
    fun topBarFilterRegistryAndAudioSpecRecognizeAllFourNewSources() {
        val tempDir = Files.createTempDirectory("folia_4sources_test").toFile()
        try {
            val registry = FoliaSourcePluginRegistry(InMemoryRegistryStore(), tempDir)
            assertTrue(MusicSourceType.BODIAN_MUSIC in registry.enabledSources())
            assertTrue(MusicSourceType.YOUTUBE_MUSIC in registry.enabledSources())
            assertEquals(SourceRunState.DISABLED, registry.getRunState(MusicSourceType.FN_MUSIC))
            assertEquals(SourceRunState.DISABLED, registry.getRunState(MusicSourceType.LX_MUSIC))

            registry.promoteSourceIfConfigured(MusicSourceType.FN_MUSIC)
            registry.promoteSourceIfConfigured(MusicSourceType.LX_MUSIC)
            assertEquals(SourceRunState.ENABLED, registry.getRunState(MusicSourceType.FN_MUSIC))
            assertEquals(SourceRunState.ENABLED, registry.getRunState(MusicSourceType.LX_MUSIC))

            val allEnabled = registry.enabledSources()
            val noneReady = filterTopBarVisibleSources(
                enabledSources = allEnabled,
                qqLoggedIn = false,
                kugouLoggedIn = false,
                neteaseLoggedIn = false,
                subsonicReady = false,
                bridgeConnected = false,
            )
            assertEquals(listOf(MusicSourceType.LOCAL_DEVICE), noneReady)

            val fourNewReady = filterTopBarVisibleSources(
                enabledSources = allEnabled,
                qqLoggedIn = false,
                kugouLoggedIn = false,
                neteaseLoggedIn = false,
                subsonicReady = false,
                bridgeConnected = false,
                bodianLoggedIn = true,
                ytmReady = true,
                fnMusicConnected = true,
                lxMusicReady = true,
            )
            assertTrue(MusicSourceType.BODIAN_MUSIC in fourNewReady)
            assertTrue(MusicSourceType.YOUTUBE_MUSIC in fourNewReady)
            assertTrue(MusicSourceType.FN_MUSIC in fourNewReady)
            assertTrue(MusicSourceType.LX_MUSIC in fourNewReady)
            assertTrue(MusicSourceType.LOCAL_DEVICE in fourNewReady)

            assertEquals(
                "波点音乐",
                AudioStreamSpec.resolveFromMetadata(null, null, MusicSourceType.BODIAN_MUSIC, OnlineAudioQuality.EXHIGH).sourceLabel,
            )
            assertEquals(
                "飞牛音乐",
                AudioStreamSpec.resolveFromMetadata(null, null, MusicSourceType.FN_MUSIC, OnlineAudioQuality.LOSSLESS).sourceLabel,
            )
            assertEquals(
                "YouTube Music",
                AudioStreamSpec.resolveFromMetadata("audio/mp4", null, MusicSourceType.YOUTUBE_MUSIC, OnlineAudioQuality.EXHIGH).sourceLabel,
            )
            assertEquals(
                "LX 洛雪",
                AudioStreamSpec.resolveFromMetadata("audio/mpeg", null, MusicSourceType.LX_MUSIC, OnlineAudioQuality.EXHIGH).sourceLabel,
            )
            assertNull(FnMusicStandaloneClient.normalizeBase(""))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
