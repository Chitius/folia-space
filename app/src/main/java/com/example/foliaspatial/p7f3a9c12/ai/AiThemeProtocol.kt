package com.example.foliaspatial.p7f3a9c12.ai

import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.AiSongThemeVariant
import com.example.foliaspatial.p7f3a9c12.model.AiWordColor
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Verbatim port of upstream `folia-major v0.8.4` (`src/utils/aiThemePrompts.ts` &
 * `src/services/themeSanitizer.ts`) for dual light/dark AI theme generation and validation.
 */
object AiThemeProtocol {

    private val HEX_COLOR_PATTERN = Regex("^#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")
    private val FENCE_PATTERN = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

    val FALLBACK_LIGHT_THEME = AiSongThemeVariant(
        name = "AI 浅色",
        description = "",
        backgroundColor = "#f7f5f0",
        primaryColor = "#18212f",
        accentColor = "#2563eb",
        secondaryColor = "#475569",
        wordColors = emptyList(),
        lyricsIcons = emptyList(),
        provider = "AI",
    )

    val FALLBACK_DARK_THEME = AiSongThemeVariant(
        name = "AI 深色",
        description = "",
        backgroundColor = "#0f172a",
        primaryColor = "#f8fafc",
        accentColor = "#7dd3fc",
        secondaryColor = "#cbd5e1",
        wordColors = emptyList(),
        lyricsIcons = emptyList(),
        provider = "AI",
    )

    val THEME_GENERATION_PROMPT_PREFIX: String = """Analyze the mood of the provided song source text and generate TWO visual theme configurations for a music player - one for LIGHT mode and one for DARK mode.

DUAL THEME REQUIREMENTS:
1. Generate TWO complete themes: one optimized for LIGHT/DAYLIGHT mode, one for DARK/MIDNIGHT mode.
2. Both themes should capture the SAME emotional essence of the source text, but with appropriate color palettes for their respective modes.
3. The theme names must be in Chinese and strictly limited to 10 characters or less. They should reflect both the mood AND the mode (e.g., "忧郁破晓" for light, "忧郁子夜" for dark).
4. The theme description must be a brief, emotional sentence in Chinese (strictly limited to 15 to 30 Chinese characters) reflecting a stream-of-consciousness style with youth and literary characteristics, capturing a listener's immediate emotional reaction to this song. Do not write formal analytical text. Must be written from a first-person listener perspective.
   GUIDELINES FOR THE EXPRESSIVE STYLE:
   - Stream of Consciousness & Literary Vibe: Emphasize poetic, reflective, or introspective thoughts (e.g., emotional connection, existential thoughts, quiet solitude).
   - Youth & Nostalgia: Associate the mood with nostalgic memories of youth, dreams, seasons, or romantic longing.
   - Spatial & Situational Synesthesia: Translate the music's vibe into a vivid situation, atmosphere, weather, or imagery (e.g., summer breeze, starry sky, quiet room).
   Examples for reference: "戴上耳机的那一刻，喧嚣的世界瞬间消失了。", "然后，这份爱编织了太阳和所有星星", "你的世界，也包括我在内吗？", "微醺的夏夜吹拂过一阵海风。", "青春是一种眺望的姿态！", "仿佛回到了那个满是汽水味和单车后座的夏天。"。

SOURCE MODE:
1. If 'Pure instrumental' is yes, the source text below is the song title of a pure instrumental track, not lyrics.
2. If 'Pure instrumental' is no, the source text below is a lyrics snippet.
3. Base your mood inference only on the provided source text.

COLOR & THEME GENERATION WORKFLOW:
1. First, identify 10-20 key emotional standalone words from the source text that represent the core mood and atmosphere of the song.
2. Assign a specific, representative color to each of these key emotional standalone words under 'wordColors'.
3. Based on the emotional direction and colors of these identified words, construct the overall color palettes (backgroundColor, primaryColor, secondaryColor, accentColor) for the light and dark themes.
4. Coordinated Colors: The colors assigned in 'wordColors' must be designed in coordination and harmony with the overall color schemes of the themes.

LIGHT THEME RULES:
- Use LIGHT backgrounds. Avoid defaulting to pure white background for every light theme. Generate diverse and rich light-colored backgrounds (e.g., warm creams, soft pastel blues, pale sage greens, gentle peach, warm sands, pale lavenders) that directly match the song's mood.
- Ensure text/icons are dark enough for contrast, but avoid defaulting to pure black (#000000). Generate a very dark tone that coordinates with the background color's hue (e.g., deep navy, dark charcoal, dark plum).
- 'accentColor' must be visible against the light background.

DARK THEME RULES:
- Use DARK backgrounds. Avoid generic pure black backgrounds; use rich, diverse dark colors (e.g., deep midnight blue, dark forest green, charcoal gray, dark plum, deep chocolate, burgundy) matching the song's mood.
- Ensure text/icons are light enough for contrast, but avoid defaulting to pure white (#ffffff). Generate a very bright, soft tone that coordinates with the background color's hue (e.g., soft sky blue, pale mint green, light warm cream).
- 'accentColor' must contrast with the dark background and should be creatively derived from the song's specific mood (e.g., soft blues, mint greens, warm corals, lavender, pale gold) rather than defaulting to generic bright yellow.

SHARED RULES FOR BOTH THEMES:
1. CRITICAL for 'secondaryColor': This color is used for secondary TEXT (e.g., album name, artist name).
   - It MUST have sufficient contrast against 'backgroundColor' to be easily readable.
   - Aim for a contrast ratio of at least 4.5:1 for accessibility.
2. 'wordColors' and 'lyricsIcons' should be the SAME for both themes (they represent the source text's meaning).

IMPORTANT for 'wordColors':
1. Extract 10-20 emotional standalone words. For Latin-script text, each 'word' MUST be one complete word only, not a phrase.
2. CRITICAL: Do NOT include punctuation, apostrophes, curly quotes, hyphens, or spaces in Latin-script 'word' values. Use clean whole words like "train", "gone", "hidden", "cities"; do NOT return "train’s gone", "well-hidden", "set me free", or "shun the light".
3. Avoid function words such as articles, prepositions, pronouns, particles, and auxiliaries (for example: the, a, an, to, me, and, of, in, on).
4. For CJK lyrics, short meaningful semantic terms may contain multiple CJK characters, but do not select single particles unless they are emotionally meaningful.
5. The 'word' field MUST match text from the source snippet after removing surrounding punctuation. If the pure-instrumental title is very short, using the exact full title as a phrase is allowed.

IMPORTANT for 'lyricsIcons':
1. Identify 3-5 visual concepts/objects mentioned in or strongly implied by the source text.
2. Return them as valid Lucide React icon names (PascalCase, e.g., 'CloudLightning', 'HeartHandshake').

OUTPUT CONTRACT:
Return one JSON object with required "light" and "dark" objects. Each theme object requires "name", "backgroundColor", "primaryColor", "accentColor", "secondaryColor", "wordColors", and "lyricsIcons".

Expected JSON structure:
{
  "light": {
    "name": "string (max 10 chars, in Chinese)",
    "description": "string (15-30 chars, in Chinese)",
    "backgroundColor": "hex string",
    "primaryColor": "hex string",
    "accentColor": "hex string",
    "secondaryColor": "hex string",
    "wordColors": [
      {
        "word": "string",
        "color": "hex string"
      }
    ],
    "lyricsIcons": ["string", "string"]
  },
  "dark": {
    "name": "string (max 10 chars, in Chinese)",
    "description": "string (15-30 chars, in Chinese)",
    "backgroundColor": "hex string",
    "primaryColor": "hex string",
    "accentColor": "hex string",
    "secondaryColor": "hex string",
    "wordColors": [
      {
        "word": "string",
        "color": "hex string"
      }
    ],
    "lyricsIcons": ["string", "string"]
  }
}"""

    fun buildThemeSourcePrompt(snippet: String, isPureMusic: Boolean, songTitle: String? = null): String {
        val titleLine = if (isPureMusic && !songTitle.isNullOrBlank()) "Song title: ${songTitle.trim()}\n" else ""
        return "Pure instrumental: ${if (isPureMusic) "yes" else "no"}\n${titleLine}Source snippet:\n$snippet"
    }

    fun buildLyricSnippet(
        track: TrackItem,
        lyrics: List<LyricLine>,
        isPureMusic: Boolean,
        maxChars: Int = 1800,
    ): String {
        if (isPureMusic || lyrics.isEmpty()) {
            return listOf(track.title, track.artist)
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "本地音乐" }
                .joinToString(" - ")
                .ifBlank { track.title.ifBlank { "Untitled" } }
        }
        val seen = LinkedHashSet<String>()
        val sb = StringBuilder()
        for (line in lyrics) {
            if (line.isInstrumental) continue
            val clean = line.text.trim()
            if (clean.isEmpty() || !seen.add(clean)) continue
            val extra = if (sb.isEmpty()) clean.length else clean.length + 1
            if (sb.length + extra > maxChars) {
                if (sb.isEmpty()) sb.append(clean.take(maxChars))
                break
            }
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(clean)
        }
        return sb.toString().ifBlank {
            listOf(track.title, track.artist)
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "本地音乐" }
                .joinToString(" - ")
        }
    }

    fun buildFullManualPrompt(
        track: TrackItem,
        lyrics: List<LyricLine>,
        isPureMusic: Boolean,
    ): String {
        val effectivePure = isPureMusic || lyrics.isEmpty()
        val snippet = buildLyricSnippet(track, lyrics, effectivePure)
        return "$THEME_GENERATION_PROMPT_PREFIX\n\n${buildThemeSourcePrompt(snippet, effectivePure, track.title)}"
    }

    internal fun normalizeHexColor(value: String?, fallback: String): String {
        val trimmed = value?.trim().orEmpty()
        if (!HEX_COLOR_PATTERN.matches(trimmed)) return fallback
        val hex = trimmed.substring(1).lowercase()
        return if (hex.length == 3) {
            "#${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}"
        } else {
            "#$hex"
        }
    }

    private fun findBalancedJsonObject(text: String): String? {
        val start = text.indexOf('{')
        if (start == -1) return null

        var depth = 0
        var inString = false
        var isEscaped = false

        for (index in start until text.length) {
            val ch = text[index]
            if (inString) {
                if (isEscaped) {
                    isEscaped = false
                } else if (ch == '\\') {
                    isEscaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return text.substring(start, index + 1)
                    }
                }
            }
        }
        return null
    }

    private fun getJsonCandidates(input: String): List<String> {
        val trimmed = input.trim()
        val candidates = LinkedHashSet<String>()
        if (trimmed.isNotEmpty()) candidates.add(trimmed)

        for (match in FENCE_PATTERN.findAll(trimmed)) {
            val body = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (body.isNotEmpty()) candidates.add(body)
        }

        val balanced = findBalancedJsonObject(trimmed)
        if (!balanced.isNullOrBlank()) candidates.add(balanced)

        return candidates.toList()
    }

    private fun sanitizeVariant(
        obj: JSONObject?,
        fallback: AiSongThemeVariant,
        defaultProvider: String,
    ): AiSongThemeVariant {
        if (obj == null) return fallback.copy(provider = defaultProvider)
        val accent = normalizeHexColor(obj.optString("accentColor", ""), fallback.accentColor)
        val name = obj.optString("name", "").trim().ifBlank { fallback.name }.take(24)
        val description = obj.optString("description", "").trim().take(80)
        val provider = obj.optString("provider", "").trim().ifBlank { defaultProvider }

        val wordsArr = obj.optJSONArray("wordColors")
        val sanitizedWords = mutableListOf<AiWordColor>()
        if (wordsArr != null) {
            val seen = HashSet<String>()
            for (i in 0 until wordsArr.length()) {
                if (sanitizedWords.size >= 24) break
                val item = wordsArr.optJSONObject(i) ?: continue
                val word = item.optString("word", "").trim()
                if (word.isEmpty() || !seen.add(word.lowercase())) continue
                val color = normalizeHexColor(item.optString("color", ""), accent)
                sanitizedWords.add(AiWordColor(word = word, color = color))
            }
        }

        val iconsArr = obj.optJSONArray("lyricsIcons")
        val sanitizedIcons = mutableListOf<String>()
        if (iconsArr != null) {
            for (i in 0 until iconsArr.length()) {
                if (sanitizedIcons.size >= 12) break
                val icon = iconsArr.optString(i, "").trim()
                if (icon.isNotEmpty()) sanitizedIcons.add(icon)
            }
        }

        return AiSongThemeVariant(
            name = name,
            description = description,
            backgroundColor = normalizeHexColor(obj.optString("backgroundColor", ""), fallback.backgroundColor),
            primaryColor = normalizeHexColor(obj.optString("primaryColor", ""), fallback.primaryColor),
            accentColor = accent,
            secondaryColor = normalizeHexColor(obj.optString("secondaryColor", ""), fallback.secondaryColor),
            wordColors = sanitizedWords,
            lyricsIcons = sanitizedIcons,
            provider = provider,
        )
    }

    fun parseAndSanitizeDualTheme(
        rawInput: String,
        defaultProvider: String = "AI",
    ): Result<AiDualTheme> {
        if (rawInput.isBlank()) {
            return Result.failure(IllegalArgumentException("JSON 内容为空，请粘贴包含 light 与 dark 的主题 JSON"))
        }
        var lastError: Throwable? = null
        for (candidate in getJsonCandidates(rawInput)) {
            val parsed = runCatching { JSONObject(candidate) }
                .onFailure { lastError = it }
                .getOrNull() ?: continue
            val lightObj = parsed.optJSONObject("light")
            val darkObj = parsed.optJSONObject("dark")
            if (lightObj != null && darkObj != null) {
                return Result.success(
                    AiDualTheme(
                        light = sanitizeVariant(lightObj, FALLBACK_LIGHT_THEME, defaultProvider),
                        dark = sanitizeVariant(darkObj, FALLBACK_DARK_THEME, defaultProvider),
                        generatedAtMs = System.currentTimeMillis(),
                    ),
                )
            }
        }
        return Result.failure(
            IllegalArgumentException(
                "未识别到有效的双主题 JSON（需要包含 light 和 dark 对象）",
                lastError,
            ),
        )
    }

    private fun variantToJson(v: AiSongThemeVariant): JSONObject =
        JSONObject()
            .put("name", v.name)
            .put("description", v.description)
            .put("backgroundColor", v.backgroundColor)
            .put("primaryColor", v.primaryColor)
            .put("accentColor", v.accentColor)
            .put("secondaryColor", v.secondaryColor)
            .put("provider", v.provider)
            .put(
                "wordColors",
                JSONArray().apply {
                    for (wc in v.wordColors) {
                        put(JSONObject().put("word", wc.word).put("color", wc.color))
                    }
                },
            )
            .put(
                "lyricsIcons",
                JSONArray().apply {
                    for (icon in v.lyricsIcons) put(icon)
                },
            )

    fun toJsonObject(dualTheme: AiDualTheme): JSONObject =
        JSONObject()
            .put("light", variantToJson(dualTheme.light))
            .put("dark", variantToJson(dualTheme.dark))
            .put("generatedAtMs", dualTheme.generatedAtMs)

    fun toJsonString(dualTheme: AiDualTheme, indentSpaces: Int = 2): String =
        if (indentSpaces > 0) {
            toJsonObject(dualTheme).toString(indentSpaces)
        } else {
            toJsonObject(dualTheme).toString()
        }

    fun fromJsonObject(obj: JSONObject?): AiDualTheme? {
        if (obj == null) return null
        val lightObj = obj.optJSONObject("light") ?: return null
        val darkObj = obj.optJSONObject("dark") ?: return null
        return AiDualTheme(
            light = sanitizeVariant(lightObj, FALLBACK_LIGHT_THEME, "AI"),
            dark = sanitizeVariant(darkObj, FALLBACK_DARK_THEME, "AI"),
            generatedAtMs = obj.optLong("generatedAtMs", System.currentTimeMillis()),
        )
    }

    /**
     * Realistic sample dual-theme used for ADB verification (`ai_import_demo`) so visual checks
     * exercise authentic literary copy, keyword highlights, and floating icon metadata on real songs.
     */
    fun buildDemoShowcaseDualTheme(trackTitle: String): AiDualTheme {
        val wordColors = listOf(
            AiWordColor("kiss", "#f5a3b7"),
            AiWordColor("flavor", "#d4a373"),
            AiWordColor("煙草", "#b8b2a6"),
            AiWordColor("悲しい", "#8ecae6"),
            AiWordColor("Last", "#e9c46a"),
            AiWordColor("愛してる", "#ff8fab"),
            AiWordColor("First", "#a8dadc"),
            AiWordColor("love", "#f4a261"),
            AiWordColor("夜", "#90cdf4"),
            AiWordColor("月", "#fde68a"),
            AiWordColor("风", "#7dd3fc"),
        )
        val icons = listOf("Sparkles", "CloudRain", "Heart", "Music")
        val shortHint = trackTitle.trim().take(6).ifBlank { "夜曲" }
        return AiDualTheme(
            light = AiSongThemeVariant(
                name = "烟雨微醺",
                description = "黄昏微雨后，窗边还留着$shortHint 轻轻褪去的温度。",
                backgroundColor = "#f4ede6",
                primaryColor = "#2a2029",
                accentColor = "#b8506b",
                secondaryColor = "#6e5662",
                wordColors = wordColors,
                lyricsIcons = icons,
                provider = "AI 示例",
            ),
            dark = AiSongThemeVariant(
                name = "暮紫初恋",
                description = "耳机亮起的瞬间，那段未写完的告白又在夜风里回响。",
                backgroundColor = "#1a1326",
                primaryColor = "#f6eef6",
                accentColor = "#f29cb8",
                secondaryColor = "#c7b2cc",
                wordColors = wordColors,
                lyricsIcons = icons,
                provider = "AI 示例",
            ),
            generatedAtMs = System.currentTimeMillis(),
        )
    }
}
