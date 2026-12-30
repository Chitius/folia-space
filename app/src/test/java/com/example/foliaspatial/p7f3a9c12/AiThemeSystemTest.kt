package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.ai.AiThemeApiClient
import com.example.foliaspatial.p7f3a9c12.ai.AiThemeCacheStore
import com.example.foliaspatial.p7f3a9c12.ai.AiThemeProtocol
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import java.nio.file.Files
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiThemeSystemTest {

    private fun sampleTrack(
        id: String = "qq_001",
        title: String = "First Love",
        artist: String = "宇多田光",
    ) = TrackItem(
        id = id,
        title = title,
        artist = artist,
        album = "First Love",
        durationMs = 258_000L,
        sourceType = MusicSourceType.QQ_MUSIC,
    )

    @Test
    fun parseRawFencedAndProseWrappedDualThemeJson() {
        val rawJson = """
            {
              "light": {
                "name": "晨雾初恋",
                "description": "耳机亮起的那一瞬，窗外的雨停了。",
                "backgroundColor": "#F4E",
                "primaryColor": "#1b2430",
                "accentColor": "#b8506b",
                "secondaryColor": "invalid-color",
                "wordColors": [
                  { "word": "kiss", "color": "#f0a" },
                  { "word": "kiss", "color": "#000000" },
                  { "word": "  ", "color": "#111111" },
                  { "word": "flavor", "color": "#d4a373" }
                ],
                "lyricsIcons": ["Heart", "CloudRain", "  ", "Sparkles"]
              },
              "dark": {
                "name": "暮紫子夜",
                "description": "微醺的夜色把那句再见吹得很轻很远。",
                "backgroundColor": "#1a1326",
                "primaryColor": "#f6eef6",
                "accentColor": "#f29cb8",
                "secondaryColor": "#c7b2cc",
                "wordColors": [
                  { "word": "kiss", "color": "#f5a3b7" }
                ],
                "lyricsIcons": ["Moon", "Music"]
              }
            }
        """.trimIndent()

        // Raw JSON
        val r1 = AiThemeProtocol.parseAndSanitizeDualTheme(rawJson, "TestAI").getOrThrow()
        assertEquals("晨雾初恋", r1.light.name)
        assertEquals("#ff44ee", r1.light.backgroundColor)
        assertEquals(AiThemeProtocol.FALLBACK_LIGHT_THEME.secondaryColor, r1.light.secondaryColor)
        assertEquals(2, r1.light.wordColors.size)
        assertEquals("#ff00aa", r1.light.wordColors[0].color)
        assertEquals(3, r1.light.lyricsIcons.size)
        assertEquals("TestAI", r1.dark.provider)

        // Markdown fenced JSON
        val fenced = "Here is the result:\n```json\n$rawJson\n```\nEnjoy!"
        val r2 = AiThemeProtocol.parseAndSanitizeDualTheme(fenced).getOrThrow()
        assertEquals("暮紫子夜", r2.dark.name)

        // Prose-wrapped JSON without code fence
        val prose = "好的，我为你生成了如下配色：\n$rawJson\n希望你喜欢！"
        val r3 = AiThemeProtocol.parseAndSanitizeDualTheme(prose).getOrThrow()
        assertEquals("#1a1326", r3.dark.backgroundColor)

        // Invalid input rejected
        assertTrue(AiThemeProtocol.parseAndSanitizeDualTheme("not json at all").isFailure)
        assertTrue(AiThemeProtocol.parseAndSanitizeDualTheme("""{"light":{}}""").isFailure)
    }

    @Test
    fun buildManualPromptHandlesLyricsAndPureMusic() {
        val track = sampleTrack()
        val lines = listOf(
            LyricLine(0, 1000, 4000, "最後のキスは", emptyList()),
            LyricLine(1, 4000, 8000, "タバコのflavorがした", emptyList()),
            LyricLine(2, 8000, 10000, "最後のキスは", emptyList()), // duplicate skipped
        )

        val lyricPrompt = AiThemeProtocol.buildFullManualPrompt(track, lines, isPureMusic = false)
        assertTrue(lyricPrompt.contains("Pure instrumental: no"))
        assertTrue(lyricPrompt.contains("最後のキスは"))
        assertTrue(lyricPrompt.contains("タバコのflavorがした"))

        val purePrompt = AiThemeProtocol.buildFullManualPrompt(track, emptyList(), isPureMusic = true)
        assertTrue(purePrompt.contains("Pure instrumental: yes"))
        assertTrue(purePrompt.contains("Song title: First Love"))
        assertTrue(purePrompt.contains("First Love - 宇多田光"))
    }

    @Test
    fun apiUrlNormalizersAndSecretRedaction() {
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            AiThemeApiClient.normalizeOpenAiChatUrl(""),
        )
        assertEquals(
            "https://api.deepseek.com/v1/chat/completions",
            AiThemeApiClient.normalizeOpenAiChatUrl("https://api.deepseek.com/v1"),
        )
        assertEquals(
            "https://api.deepseek.com/v1/chat/completions",
            AiThemeApiClient.normalizeOpenAiChatUrl("https://api.deepseek.com"),
        )
        assertEquals(
            "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions",
            AiThemeApiClient.normalizeOpenAiChatUrl("https://dashscope.aliyuncs.com/compatible-mode/v1/"),
        )
        assertEquals(
            "https://api.anthropic.com/v1/messages",
            AiThemeApiClient.normalizeAnthropicMessagesUrl("https://api.anthropic.com/v1/chat/completions"),
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
            AiThemeApiClient.normalizeGeminiGenerateUrl("", "models/gemini-2.5-flash"),
        )
        assertEquals(
            "Auth failed with key *** on server",
            AiThemeApiClient.redactSecret("Auth failed with key sk-1234567890 on server", "sk-1234567890"),
        )
    }

    @Test
    fun cacheStorePersistsAndMatchesAcrossSourceFingerprint() {
        val dir = Files.createTempDirectory("folia_ai_cache_test").toFile()
        try {
            val store1 = AiThemeCacheStore(dir, maxEntries = 10)
            val qqTrack = sampleTrack(id = "qq_first_love", title = "First Love", artist = "宇多田光")
            val demo = AiThemeProtocol.buildDemoShowcaseDualTheme(qqTrack.title)
            store1.putTheme(qqTrack, demo)
            assertEquals(1, store1.count())

            // Reload from disk in a fresh store instance
            val store2 = AiThemeCacheStore(dir, maxEntries = 10)
            assertEquals(1, store2.count())
            assertNotNull(store2.getTheme(qqTrack))

            // Cross-source track with same title+artist hits fingerprint
            val localCopy = sampleTrack(id = "local_999", title = "first love", artist = "宇多田光")
            val fpHit = store2.getTheme(localCopy)
            assertNotNull(fpHit)
            assertEquals("暮紫初恋", fpHit!!.dark.name)

            // Remove & verify cleared
            assertTrue(store2.removeTheme(qqTrack))
            assertNull(store2.getTheme(localCopy))
            assertFalse(store2.removeTheme(qqTrack))

            store2.putTheme(qqTrack, demo)
            store2.clearAll()
            assertEquals(0, store2.count())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun webPayloadInjectsAiThemeWordsIconsDescriptionAndDaylightVariant() {
        val track = sampleTrack()
        val demo = AiThemeProtocol.buildDemoShowcaseDualTheme(track.title)

        val darkState = PlayerUiState(
            currentTrack = track,
            activeSongAiTheme = demo,
            aiThemeActiveForCurrentTrack = true,
            visualConfig = SpatialVisualConfig(
                chromeThemeMode = ChromeThemeMode.OBSIDIAN_DARK,
                visualizerMode = FoliaVisualizerMode.MONET,
            ),
        )
        val darkJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(darkState, transparent = false),
        )
        val darkTheme = darkJson.getJSONObject("theme")
        assertEquals("暮紫初恋", darkTheme.getString("name"))
        assertEquals("#1a1326", darkTheme.getString("backgroundColor"))
        assertTrue(darkTheme.getString("description").isNotBlank())
        assertTrue(darkTheme.getJSONArray("wordColors").length() >= 8)
        assertEquals(4, darkTheme.getJSONArray("lyricsIcons").length())
        assertEquals("AI 示例", darkTheme.getString("provider"))

        val lightState = darkState.copy(
            visualConfig = darkState.visualConfig.copy(
                chromeThemeMode = ChromeThemeMode.LIGHT_PEARL,
                stageFollowsChromeTheme = true,
            ),
        )
        val lightJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(lightState, transparent = false),
        )
        val lightTheme = lightJson.getJSONObject("theme")
        assertEquals("烟雨微醺", lightTheme.getString("name"))
        assertEquals("#f4ede6", lightTheme.getString("backgroundColor"))
    }
}
