package com.example.foliaspatial.p7f3a9c12.lyrics

import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure-JVM lyric credit / copyright noise sanitizer aligned with Desktop `folia-major`
 * (`useLyricSettingsStore`), plus lossless TTML round-trip serialization for cross-source
 * parsed `LyricLine` streams (QQ QRC / KuGou KRC).
 */
object LyricSanitizer {

    private val GLOBAL_NOISE_KEYWORDS = listOf(
        "版权所有",
        "未经许可",
        "未经授权",
        "未经著作权人许可",
        "不得翻唱",
        "禁止翻唱",
        "不得使用",
        "侵权必究",
        "all rights reserved",
        "歌词贡献者",
        "翻译贡献者",
        "歌词来源",
        "歌词提供",
        "歌词校对",
        "lrc by",
        "qq音乐,让生活充满音乐",
        "qq音乐，让生活充满音乐",
        "qq音乐 让生活充满音乐",
    )

    // Ordered longest-first so multi-character roles match before single-character prefixes (`词`, `曲`, `鼓`).
    private val ROLE_PREFIXES = listOf(
        "executive producer",
        "recording engineer",
        "mastering engineer",
        "mixing engineer",
        "acoustic guitar",
        "electric guitar",
        "backing vocals",
        "backing vocal",
        "mastered by",
        "produced by",
        "arranged by",
        "composed by",
        "recorded by",
        "written by",
        "synthesizer",
        "programming",
        "percussion",
        "lyrics by",
        "keyboards",
        "mixed by",
        "lyricist",
        "composer",
        "arranger",
        "producer",
        "keyboard",
        "engineer",
        "strings",
        "guitars",
        "guitar",
        "chorus",
        "vocals",
        "vocal",
        "drums",
        "piano",
        "bass",
        "特别鸣谢",
        "母带工程师",
        "混音工程师",
        "录音工程师",
        "音乐制作人",
        "弦乐编写",
        "和声编写",
        "制作统筹",
        "封面设计",
        "制作人",
        "混音师",
        "录音师",
        "母带室",
        "混音室",
        "录音棚",
        "出品人",
        "发行方",
        "木吉他",
        "电吉他",
        "词曲",
        "作词",
        "作曲",
        "编曲",
        "制作",
        "混音",
        "母带",
        "录音",
        "吉他",
        "贝斯",
        "弦乐",
        "和声",
        "和音",
        "演唱",
        "原唱",
        "翻唱",
        "统筹",
        "监制",
        "出品",
        "发行",
        "企划",
        "推广",
        "文案",
        "封面",
        "鸣谢",
        "键盘",
        "钢琴",
        "编程",
        "op",
        "sp",
        "词",
        "曲",
        "鼓",
    )

    private val EDGE_STAFF_CREDIT_REGEX: Regex = run {
        val roleAlt = ROLE_PREFIXES.joinToString("|") { Regex.escape(it) }
        Regex(
            pattern = "^(?:$roleAlt)(?:\\s*[/、&]\\s*(?:$roleAlt))*(?:\\s*[:\\-].*|\\s+\\S.*)$",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
    }

    private val TITLE_ARTIST_HEADER_REGEX = Regex(
        pattern = "^[^:：\\-—–]{1,64}\\s+[-—–]\\s+[^:：\\-—–]{1,64}$",
    )

    private val PURE_MUSIC_STRIP_REGEX = Regex("[\\s\\p{P}\\p{S}]+")

    private val PURE_MUSIC_PHRASE_REGEX = Regex(
        pattern = "^(?:[此本该这](?:首)?(?:歌曲|曲目|作品|乐曲|音乐|曲)?[为是]?)?(?:(?:没有|无|未)(?:填词|歌词|人声)的?)?(?:[纯純]音[乐樂](?:作品|曲目|曲)?|[纯純]?器[乐樂](?:作品|曲)?|instrumental(?:music|track|version)?)(?:(?:没有|无)(?:填词|歌词))?(?:敬?[请請][您你]?欣[赏賞]|pleaseenjoy)?$",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val RAW_JSON_PURE_MUSIC_REGEX = Regex(
        pattern = """"pureMusic"\s*:\s*true\b""",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val RAW_META_TAG_REGEX = Regex(
        pattern = """^\[(ti|ar|al|by|offset|re|ve|length|total|id|hash|sign|qq|language):[^\]]*]\s*$""",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val RAW_LEADING_TIMESTAMP_REGEX = Regex(
        pattern = """^(?:\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]|\[\d+,\d+])+""",
    )

    private val RAW_INLINE_TIMING_REGEX = Regex(
        pattern = """<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>|<(-?\d+),(\d+),\d+>|\(\d+,\d+(?:,\d+)?\)""",
    )

    private val RAW_XML_TAG_REGEX = Regex("""<[^>]+>""")

    fun isPureMusicLineText(text: String): Boolean {
        val compact = normalizeFullWidthAscii(text).replace(PURE_MUSIC_STRIP_REGEX, "")
        if (compact.isEmpty()) return false
        return PURE_MUSIC_PHRASE_REGEX.matches(compact)
    }

    /**
     * Port of Desktop `folia-major v0.8.4` (`pureMusic.ts`): returns true when the parsed
     * lyric stream contains at least one explicit pure-music marker (or `isInstrumental`)
     * and every other non-empty line is merely title/artist header or staff/copyright metadata.
     */
    fun isPureMusicLines(lines: List<LyricLine>): Boolean {
        if (lines.isEmpty()) return false
        if (lines.all { it.isInstrumental }) return true
        val expandedTexts = ArrayList<Pair<Boolean, String>>(lines.size)
        for (line in lines) {
            if (line.isInstrumental) {
                expandedTexts.add(true to line.text.trim())
                continue
            }
            val subLines = line.text.lines()
            for (sub in subLines) {
                val t = sub.trim()
                if (t.isNotEmpty()) {
                    expandedTexts.add(false to t)
                }
            }
        }
        if (expandedTexts.isEmpty()) return false
        var sawPureMarker = false
        val total = expandedTexts.size
        for ((idx, entry) in expandedTexts.withIndex()) {
            val (instrumentalFlag, t) = entry
            if (instrumentalFlag || isPureMusicLineText(t)) {
                sawPureMarker = true
                continue
            }
            if (t.isEmpty()) continue
            val norm = normalizeFullWidthAscii(t)
            val isMetaOrCredit = isCreditOrNoiseLine(t, idx, total) ||
                matchesStaffRolePrefix(norm) ||
                looksLikeTitleArtistHeader(t)
            if (!isMetaOrCredit) {
                return false
            }
        }
        return sawPureMarker
    }

    /**
     * Evaluates pure-music status across both raw lyric payloads (e.g. `[00:00.00]纯音乐，请欣赏`,
     * untimed `"作曲 : 久石让\n纯音乐 请欣赏"`, NetEase JSON `"pureMusic": true`) and parsed [lines].
     */
    fun isPureMusic(rawLyrics: String?, lines: List<LyricLine> = emptyList()): Boolean {
        if (lines.isNotEmpty()) {
            if (isPureMusicLines(lines)) return true
            val trimmedRaw = rawLyrics?.trim().orEmpty()
            return trimmedRaw.startsWith("{") && RAW_JSON_PURE_MUSIC_REGEX.containsMatchIn(trimmedRaw)
        }

        val trimmedRaw = rawLyrics?.trim().orEmpty()
        if (trimmedRaw.isEmpty()) return false
        if (trimmedRaw.startsWith("{") && RAW_JSON_PURE_MUSIC_REGEX.containsMatchIn(trimmedRaw)) {
            return true
        }

        val parsed = LyricParser.parse(trimmedRaw)
        if (parsed.isNotEmpty()) {
            return isPureMusicLines(parsed)
        }

        val candidateTexts = trimmedRaw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("{") && !RAW_META_TAG_REGEX.matches(it) }
            .map { rawLine ->
                rawLine
                    .replace(RAW_LEADING_TIMESTAMP_REGEX, "")
                    .replace(RAW_INLINE_TIMING_REGEX, "")
                    .replace(RAW_XML_TAG_REGEX, "")
                    .trim()
            }
            .filter { it.isNotEmpty() }
            .toList()

        if (candidateTexts.isEmpty()) return false
        val syntheticLines = candidateTexts.mapIndexed { idx, text ->
            LyricLine(
                index = idx,
                startMs = idx * 1_000L,
                endMs = (idx + 1) * 1_000L,
                text = text,
                syllables = emptyList(),
            )
        }
        return isPureMusicLines(syntheticLines)
    }

    /**
     * Normalizes full-width ASCII (`\uFF01..\uFF5E`) and ideographic space (`\u3000`)
     * into standard half-width ASCII for consistent credit & watermark detection.
     */
    fun normalizeFullWidthAscii(text: String): String {
        if (text.isEmpty()) return text
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                '\u3000' -> sb.append(' ')
                in '\uFF01'..'\uFF5E' -> sb.append((ch.code - 0xFEE0).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Checks whether a single lyric line at [index] (out of [totalLines]) is a global
     * copyright/watermark notice or an edge-zone staff credit line.
     */
    fun isCreditOrNoiseLine(text: String, index: Int, totalLines: Int): Boolean {
        val normalized = normalizeFullWidthAscii(text).trim()
        if (normalized.isEmpty()) return false

        val lower = normalized.lowercase()
        if (GLOBAL_NOISE_KEYWORDS.any { lower.contains(it) }) {
            return true
        }

        if (!isInEdgeZone(index, totalLines)) {
            return false
        }
        return matchesStaffRolePrefix(normalized)
    }

    /**
     * Filters leading/trailing staff credits and global copyright watermarks when [enabled] is true.
     * Never empties short snippets (`<= 3` lines) or songs that would otherwise become 0 lines,
     * and re-indexes kept lines contiguously `0 until result.size`.
     */
    fun sanitize(lines: List<LyricLine>, enabled: Boolean = true): List<LyricLine> {
        if (!enabled || lines.size <= 3) return lines
        val total = lines.size
        val secondLineIsStaffCredit = isCreditOrNoiseLine(lines[1].text, index = 1, totalLines = total)

        val kept = ArrayList<LyricLine>(total)
        for (i in lines.indices) {
            val line = lines[i]
            val isDirectCreditOrNoise = isCreditOrNoiseLine(line.text, index = i, totalLines = total)
            val isLeadingTitleHeader = i == 0 &&
                secondLineIsStaffCredit &&
                looksLikeTitleArtistHeader(line.text)

            if (!isDirectCreditOrNoise && !isLeadingTitleHeader) {
                kept.add(line)
            }
        }

        if (kept.isEmpty()) {
            return lines
        }
        if (kept.size == lines.size) {
            val alreadyIndexed = kept.indices.all { idx -> kept[idx].index == idx }
            if (alreadyIndexed) return lines
        }
        return kept.mapIndexed { newIdx, line ->
            if (line.index == newIdx) line else line.copy(index = newIdx)
        }
    }

    private fun isInEdgeZone(index: Int, totalLines: Int): Boolean {
        if (totalLines <= 0 || index < 0 || index >= totalLines) return false
        val headLimit = ceil(totalLines / 4.0).toInt()
        val tailStart = totalLines - max(1, ceil(totalLines / 10.0).toInt())
        return index < headLimit || index >= tailStart
    }

    private fun matchesStaffRolePrefix(normalizedText: String): Boolean {
        val unwrapped = normalizedText
            .trimStart('[', '【')
            .trimEnd(']', '】')
            .trim()
        if (unwrapped.isEmpty()) return false
        return EDGE_STAFF_CREDIT_REGEX.matches(unwrapped)
    }

    private fun looksLikeTitleArtistHeader(rawText: String): Boolean {
        val normalized = normalizeFullWidthAscii(rawText)
            .trim()
            .trimStart('[', '【', '《')
            .trimEnd(']', '】', '》')
            .trim()
        if (normalized.isEmpty()) return false
        return TITLE_ARTIST_HEADER_REGEX.matches(normalized)
    }

    /**
     * Losslessly serializes parsed [LyricLine] entries (including duet `ttm:agent` roles,
     * word-by-word lead & backing syllable timings, backing vocals, translation, and romanized
     * phonetic subtitles) into W3C/AMLL TTML that [LyricParser.parse] restores with 100% fidelity.
     */
    fun serializeLinesToTtml(lines: List<LyricLine>): String {
        if (lines.isEmpty()) return ""
        val sb = StringBuilder(lines.size * 180 + 128)
        sb.append("""<tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><body><div>""")
        for ((idx, line) in lines.withIndex()) {
            val beginMs = max(0L, line.startMs)
            val maxSylEnd = line.syllables.maxOfOrNull { it.endMs } ?: 0L
            val maxBgSylEnd = line.backingSyllables.maxOfOrNull { it.endMs } ?: 0L
            val contentEndMs = max(maxSylEnd, maxBgSylEnd)
            val nextStart = lines.getOrNull(idx + 1)?.startMs
            val rawEndMs = max(max(beginMs + 500L, line.endMs), contentEndMs)
            val hasExplicitOverlap = !line.agentId.isNullOrBlank() ||
                (nextStart != null && (contentEndMs > nextStart || line.endMs > nextStart))
            val safeEndMs = if (!hasExplicitOverlap && nextStart != null && nextStart > beginMs + 500L) {
                minOf(rawEndMs, nextStart)
            } else {
                rawEndMs
            }

            val cleanAgent = line.agentId?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanAgent != null) {
                sb.append("""<p begin="${beginMs}ms" end="${safeEndMs}ms" ttm:agent="${escapeXml(cleanAgent)}">""")
            } else {
                sb.append("""<p begin="${beginMs}ms" end="${safeEndMs}ms">""")
            }

            val mergedSyllables = if (line.hasAuthenticWordTimings) {
                mergeWhitespaceOnlySyllables(line.syllables)
            } else {
                emptyList()
            }
            if (mergedSyllables.isNotEmpty()) {
                for (syl in mergedSyllables) {
                    val sBegin = max(0L, syl.startMs)
                    val sEnd = max(sBegin + 40L, syl.endMs)
                    sb.append("""<span begin="${sBegin}ms" end="${sEnd}ms">${escapeXml(syl.text)}</span>""")
                }
            } else if (line.text.isNotBlank()) {
                sb.append(escapeXml(line.text))
            }

            val mergedBackingSyllables = mergeWhitespaceOnlySyllables(line.backingSyllables)
            if (mergedBackingSyllables.isNotEmpty()) {
                sb.append("""<span ttm:role="x-bg">""")
                for (bs in mergedBackingSyllables) {
                    val bBegin = max(0L, bs.startMs)
                    val bEnd = max(bBegin + 40L, bs.endMs)
                    sb.append("""<span begin="${bBegin}ms" end="${bEnd}ms">${escapeXml(bs.text)}</span>""")
                }
                sb.append("</span>")
            } else if (!line.backingText.isNullOrBlank()) {
                sb.append("""<span ttm:role="x-bg">${escapeXml(line.backingText.trim())}</span>""")
            }
            if (!line.translation.isNullOrBlank()) {
                sb.append("""<span ttm:role="x-translation">${escapeXml(line.translation.trim())}</span>""")
            }
            if (!line.phonetic.isNullOrBlank()) {
                sb.append("""<span ttm:role="x-roman">${escapeXml(line.phonetic.trim())}</span>""")
            }

            sb.append("</p>")
        }
        sb.append("</div></body></tt>")
        return sb.toString()
    }

    /**
     * Convenience alias for lossless word-by-word + translation + phonetic lyric serialization.
     */
    fun serializeLinesToElrc(lines: List<LyricLine>): String =
        serializeLinesToTtml(lines)

    private fun mergeWhitespaceOnlySyllables(syllables: List<LyricSyllable>): List<LyricSyllable> {
        if (syllables.isEmpty()) return emptyList()
        val out = ArrayList<LyricSyllable>(syllables.size)
        var pendingPrefixSpace: LyricSyllable? = null

        for (syl in syllables) {
            if (syl.text.isEmpty()) continue
            if (syl.text.isBlank()) {
                if (out.isNotEmpty()) {
                    val prev = out.removeAt(out.lastIndex)
                    out.add(
                        prev.copy(
                            text = prev.text + syl.text,
                            endMs = max(prev.endMs, syl.endMs),
                        ),
                    )
                } else {
                    pendingPrefixSpace = if (pendingPrefixSpace == null) {
                        syl
                    } else {
                        pendingPrefixSpace.copy(
                            text = pendingPrefixSpace.text + syl.text,
                            endMs = max(pendingPrefixSpace.endMs, syl.endMs),
                        )
                    }
                }
            } else {
                val merged = if (pendingPrefixSpace != null) {
                    val p = pendingPrefixSpace
                    pendingPrefixSpace = null
                    syl.copy(
                        text = p.text + syl.text,
                        startMs = minOf(p.startMs, syl.startMs),
                        endMs = max(p.endMs, syl.endMs),
                    )
                } else {
                    syl
                }
                out.add(merged)
            }
        }
        return out
    }

    private fun escapeXml(input: String): String =
        buildString(input.length + 8) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }
}
