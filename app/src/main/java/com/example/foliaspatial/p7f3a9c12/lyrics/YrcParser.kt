package com.example.foliaspatial.p7f3a9c12.lyrics

import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import java.util.regex.Pattern
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * NetEase Cloud Music word-by-word (YRC) lyric parser with standard LRC fallback
 * and timestamp-aligned translation (`tlyric`) / romanization (`romalrc`) merging.
 */
object YrcParser {

    private const val ALIGN_TOLERANCE_MS = 850L

    private val YRC_LINE_REGEX = Pattern.compile("^\\[(\\d+),(\\d+)](.*)$")
    private val YRC_WORD_REGEX = Pattern.compile("\\((\\d+),(\\d+),\\d+\\)([^(]*)")
    private val LRC_TAG_REGEX = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val LRC_META_REGEX = Pattern.compile("^\\[(ti|ar|al|by|offset|re|ve|length):", Pattern.CASE_INSENSITIVE)

    /**
     * Parses NetEase lyric payload components into [LyricLine] list.
     *
     * @return Pair of `(lines, isWordByWord)`.
     */
    fun parseNetEaseLyrics(
        yrc: String?,
        lrc: String?,
        tlyric: String? = null,
        romalrc: String? = null,
        durationMs: Long = 240_000L,
    ): Pair<List<LyricLine>, Boolean> {
        val translationMap = parseLrcTimeMap(tlyric)
        val romanMap = parseLrcTimeMap(romalrc)

        val yrcLines = parseYrcLines(yrc, durationMs)
        if (yrcLines.isNotEmpty()) {
            val merged = mergeSidecarLines(yrcLines, translationMap, romanMap)
            return merged to true
        }

        val fallbackRaw = lrc.orEmpty()
        val fallbackLines = if (fallbackRaw.isBlank()) {
            emptyList()
        } else {
            LyricParser.parse(fallbackRaw, durationMs = durationMs)
        }
        val mergedFallback = mergeSidecarLines(fallbackLines, translationMap, romanMap)
        return mergedFallback to mergedFallback.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
    }

    /**
     * Parses standard LRC timestamps (`[mm:ss.xx]`, `[mm:ss.xxx]`, or `[mm:ss:xxx]`)
     * into sorted `(startMs, text)` pairs. Skips JSON metadata lines starting with `{`.
     */
    fun parseLrcTimeMap(lrc: String?): List<Pair<Long, String>> {
        if (lrc.isNullOrBlank()) return emptyList()
        val offsetTagMs = LyricParser.extractOffsetTagMs(lrc)
        val out = mutableListOf<Pair<Long, String>>()
        lrc.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("{") || LRC_META_REGEX.matcher(trimmed).find()) {
                return@forEach
            }

            val matcher = LRC_TAG_REGEX.matcher(trimmed)
            val timestamps = mutableListOf<Long>()
            var lastTagEnd = 0
            while (matcher.find()) {
                if (matcher.start() != lastTagEnd && timestamps.isNotEmpty()) break
                timestamps.add((toMillis(matcher.group(1), matcher.group(2), matcher.group(3)) - offsetTagMs).coerceAtLeast(0L))
                lastTagEnd = matcher.end()
            }
            if (timestamps.isEmpty()) return@forEach

            val text = trimmed.substring(lastTagEnd).trim()
            if (text.isEmpty()) return@forEach
            timestamps.forEach { ts -> out.add(ts to text) }
        }
        return out.sortedBy { it.first }
    }

    private fun parseYrcLines(yrc: String?, totalDurationMs: Long): List<LyricLine> {
        if (yrc.isNullOrBlank()) return emptyList()
        val offsetTagMs = LyricParser.extractOffsetTagMs(yrc)
        val rawParsed = mutableListOf<LyricLine>()

        yrc.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("{")) return@forEach

            val lineMatcher = YRC_LINE_REGEX.matcher(trimmed)
            if (!lineMatcher.find()) return@forEach

            val rawLineStartMs = lineMatcher.group(1)?.toLongOrNull() ?: return@forEach
            val lineStartMs = (rawLineStartMs - offsetTagMs).coerceAtLeast(0L)
            val lineDurMs = lineMatcher.group(2)?.toLongOrNull() ?: 0L
            val body = lineMatcher.group(3).orEmpty()

            val syllables = mutableListOf<LyricSyllable>()
            val textBuilder = StringBuilder()
            val wordMatcher = YRC_WORD_REGEX.matcher(body)
            while (wordMatcher.find()) {
                val rawWordStart = wordMatcher.group(1)?.toLongOrNull() ?: continue
                val wordStart = (rawWordStart - offsetTagMs).coerceAtLeast(0L)
                val wordDur = max(0L, wordMatcher.group(2)?.toLongOrNull() ?: 0L)
                val wordText = wordMatcher.group(3).orEmpty()
                if (wordText.isEmpty()) continue
                textBuilder.append(wordText)
                syllables.add(
                    LyricSyllable(
                        text = wordText,
                        startMs = wordStart,
                        endMs = wordStart + wordDur,
                    )
                )
            }

            val fullText = textBuilder.toString().trim()
            if (fullText.isEmpty() && syllables.isEmpty()) return@forEach

            val computedEnd = when {
                lineDurMs > 0L -> lineStartMs + lineDurMs
                syllables.isNotEmpty() -> max(lineStartMs + 500L, syllables.last().endMs)
                else -> lineStartMs + 4000L
            }
            val isSynth = syllables.isEmpty()
            val finalSyllables = if (syllables.isNotEmpty()) {
                syllables
            } else {
                LyricParser.synthesizeSyllables(fullText, lineStartMs, computedEnd)
            }

            rawParsed.add(
                LyricLine(
                    index = rawParsed.size,
                    startMs = lineStartMs,
                    endMs = computedEnd,
                    text = fullText,
                    syllables = finalSyllables,
                    translation = null,
                    phonetic = null,
                    isSyntheticSyllables = isSynth,
                )
            )
        }

        if (rawParsed.isEmpty()) return emptyList()
        val sorted = rawParsed.sortedBy { it.startMs }
        return sorted.mapIndexed { idx, line ->
            val nextStart = sorted.getOrNull(idx + 1)?.startMs
            val safeEnd = when {
                line.endMs > line.startMs -> {
                    if (nextStart != null && nextStart > line.startMs) min(line.endMs, nextStart) else line.endMs
                }
                nextStart != null && nextStart > line.startMs -> nextStart
                totalDurationMs > line.startMs -> totalDurationMs
                else -> line.startMs + 4000L
            }
            line.copy(index = idx, endMs = safeEnd)
        }
    }

    private fun mergeSidecarLines(
        lines: List<LyricLine>,
        translationMap: List<Pair<Long, String>>,
        romanMap: List<Pair<Long, String>>,
    ): List<LyricLine> {
        if (lines.isEmpty() || (translationMap.isEmpty() && romanMap.isEmpty())) return lines
        return lines.map { line ->
            val matchedTranslation = findClosestText(line.startMs, translationMap) ?: line.translation
            val matchedRoman = findClosestText(line.startMs, romanMap) ?: line.phonetic
            line.copy(
                translation = matchedTranslation,
                phonetic = matchedRoman,
            )
        }
    }

    private fun findClosestText(targetMs: Long, entries: List<Pair<Long, String>>): String? {
        if (entries.isEmpty()) return null
        var bestText: String? = null
        var bestDiff = Long.MAX_VALUE
        for ((ts, text) in entries) {
            val diff = abs(ts - targetMs)
            if (diff <= ALIGN_TOLERANCE_MS && diff < bestDiff) {
                bestDiff = diff
                bestText = text
            }
        }
        return bestText
    }

    private fun toMillis(minStr: String?, secStr: String?, fracStr: String?): Long {
        val m = minStr?.toLongOrNull() ?: 0L
        val s = secStr?.toLongOrNull() ?: 0L
        val frac = fracStr.orEmpty()
        val ms = when (frac.length) {
            0 -> 0L
            1 -> (frac.toLongOrNull() ?: 0L) * 100L
            2 -> (frac.toLongOrNull() ?: 0L) * 10L
            else -> frac.take(3).toLongOrNull() ?: 0L
        }
        return m * 60_000L + s * 1_000L + ms
    }
}
