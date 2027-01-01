package com.example.foliaspatial.p7f3a9c12.lyrics

import com.example.foliaspatial.p7f3a9c12.model.ActiveLyricState
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import java.util.regex.Pattern
import kotlin.math.max
import kotlin.math.min

/**
 * Multi-format word-by-word / syllabic lyric parser supporting:
 * - TTML (AMLL / Apple Music style <p begin end><span begin end>... with x-bg / x-translation / x-roman)
 * - Enhanced LRC ([mm:ss.xx]<mm:ss.xx>word...)
 * - YRC / QRC ([start,dur](wordStart,wordDur,0)word or [start,dur]word(wordStart,wordDur))
 * - WebVTT & Standard LRC with automatic proportional CJK/word syllable synthesis
 */
object LyricParser {

    private val ENHANCED_LINE_TAG = Pattern.compile("^\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)$")
    private val ENHANCED_WORD_TAG = Pattern.compile("<(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]*)")
    private val AWLRC_WORD_TAG = Pattern.compile("<(\\d+),(\\d+)>([^<]*)")
    private val YRC_LINE_TAG = Pattern.compile("^\\[(\\d+),(\\d+)](.*)$")
    private val YRC_LINE_START_WORD_TAG = Pattern.compile("^\\[\\d+,\\d+]\\s*\\(\\d+,\\d+(?:,\\d+)?\\)")
    private val YRC_THREE_NUM_TAG = Pattern.compile("\\(\\d+,\\d+,\\d+\\)")
    private val YRC_TIMING_TAG = Pattern.compile("\\((\\d+),(\\d+)(?:,\\d+)?\\)")
    private val KRC_WORD_TAG = Pattern.compile("<\\d+,\\d+,\\d+>")
    private val QRC_TIMING_TAG = Pattern.compile("\\((\\d+),(\\d+)\\)")
    private val VTT_CUE_TAG = Pattern.compile("((?:\\d{2}:)?\\d{2}:\\d{2}[.,]\\d{3})\\s*-->\\s*((?:\\d{2}:)?\\d{2}:\\d{2}[.,]\\d{3})")
    private val TTML_P_TAG = Pattern.compile("<p\\b([^>]*)>(.*?)</p>", Pattern.DOTALL or Pattern.CASE_INSENSITIVE)
    private val ATTR_PATTERN = Pattern.compile("([a-zA-Z0-9_:-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')")
    private val PAREN_BACKING = Pattern.compile("^(.*?)\\s*[\\(（]([^\\(（\\)）]+)[\\)）]\\s*$")
    private val META_LINE_TAG = Pattern.compile("^\\[(ti|ar|al|by|offset|re|ve|length):", Pattern.CASE_INSENSITIVE)
    private val OFFSET_TAG_REGEX = Regex("(?im)^\\s*\\[offset:\\s*([+-]?\\d+)\\s*]")

    /**
     * Extracts `[offset:±N]` (milliseconds) from LRC/ELRC/QRC/KRC/YRC headers.
     * Standard convention: positive offset shifts lyrics earlier (`ts - offsetMs`).
     */
    fun extractOffsetTagMs(raw: String): Long {
        if (raw.isBlank()) return 0L
        return OFFSET_TAG_REGEX.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    data class BackingSplitResult(
        val leadText: String,
        val backingText: String?,
        val leadSyllables: List<LyricSyllable>,
        val backingSyllables: List<LyricSyllable>,
    )

    private enum class TtmlSpanRole {
        LEAD,
        BACKGROUND,
        TRANSLATION,
        ROMAN,
    }

    private sealed interface TtmlInlineNode {
        data class Text(val text: String) : TtmlInlineNode
        data class Span(
            val attrs: Map<String, String>,
            val children: List<TtmlInlineNode>,
        ) : TtmlInlineNode
    }

    fun detectFormat(raw: String): String {
        val trimmed = raw.trimStart()
        val firstBracketLine = trimmed.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("[") && !META_LINE_TAG.matcher(it).find() }
            ?: ""
        return when {
            trimmed.contains("<tt", ignoreCase = true) || (trimmed.contains("<p ", ignoreCase = true) && trimmed.contains("begin=")) -> "TTML"
            trimmed.startsWith("WEBVTT", ignoreCase = true) -> "VTT"
            YRC_LINE_TAG.matcher(firstBracketLine).find() -> {
                when {
                    KRC_WORD_TAG.matcher(trimmed).find() -> "KRC"
                    YRC_LINE_START_WORD_TAG.matcher(firstBracketLine).find() || YRC_THREE_NUM_TAG.matcher(trimmed).find() -> "YRC"
                    else -> "QRC"
                }
            }
            ENHANCED_WORD_TAG.matcher(trimmed).find() || AWLRC_WORD_TAG.matcher(trimmed).find() -> "ELRC"
            else -> "LRC"
        }
    }

    fun parse(raw: String, formatHint: String? = null, durationMs: Long = 0L): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val detected = detectFormat(raw)
        val format = (formatHint?.uppercase() ?: detected).trim()
        val effectiveFormat = when (format) {
            "TTML", "KRC", "YRC", "QRC", "VTT", "ELRC", "ENHANCED-LRC", "LRC" -> format
            else -> detected
        }
        val parsed = when (effectiveFormat) {
            "TTML" -> parseTtml(raw)
            "KRC" -> return KrcDecryptor.parseKrcText(raw, durationMs)
            "YRC" -> parseYrc(raw)
            "QRC" -> parseQrc(raw)
            "VTT" -> parseVtt(raw)
            "ELRC", "ENHANCED-LRC", "LRC" -> parseLrc(raw)
            else -> parseLrc(raw)
        }
        return finalizeDurations(
            lines = parsed,
            totalDurationMs = durationMs,
            preserveExplicitOverlap = effectiveFormat == "TTML",
        )
    }

    fun resolveActiveState(lines: List<LyricLine>, positionMs: Long): ActiveLyricState {
        if (lines.isEmpty()) return ActiveLyricState()
        val pos = max(0L, positionMs)

        // Find active line index (last line whose startMs <= pos)
        var activeIdx = -1
        for (i in lines.indices) {
            if (pos >= lines[i].startMs) {
                activeIdx = i
            } else {
                break
            }
        }
        if (activeIdx < 0) {
            return ActiveLyricState(activeLineIndex = 0, lineProgress = 0f, activeSyllableIndex = -1, syllableProgress = 0f)
        }

        val line = lines[activeIdx]
        val lineDur = max(1L, line.endMs - line.startMs)
        val lineProg = ((pos - line.startMs).toFloat() / lineDur.toFloat()).coerceIn(0f, 1f)

        var sylIdx = -1
        var sylProg = 0f
        if (line.syllables.isNotEmpty()) {
            for (j in line.syllables.indices) {
                val syl = line.syllables[j]
                if (pos >= syl.startMs && pos <= syl.endMs) {
                    sylIdx = j
                    val sd = max(1L, syl.endMs - syl.startMs)
                    sylProg = ((pos - syl.startMs).toFloat() / sd.toFloat()).coerceIn(0f, 1f)
                    break
                } else if (pos > syl.endMs) {
                    sylIdx = j
                    sylProg = 1f
                }
            }
        }

        return ActiveLyricState(
            activeLineIndex = activeIdx,
            lineProgress = lineProg,
            activeSyllableIndex = sylIdx,
            syllableProgress = sylProg,
        )
    }

    private fun parseTtml(raw: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        val pMatcher = TTML_P_TAG.matcher(raw)
        while (pMatcher.find()) {
            val pAttrs = parseAttrs(pMatcher.group(1) ?: "")
            val pBody = pMatcher.group(2) ?: ""
            val beginMs = parseTimestampMs(pAttrs["begin"] ?: "") ?: continue
            val endMs = parseTimestampMs(pAttrs["end"] ?: "") ?: (beginMs + 4000L)
            val agentId = (pAttrs["ttm:agent"] ?: pAttrs["agent"])?.trim()?.takeIf { it.isNotEmpty() }

            val syllables = mutableListOf<LyricSyllable>()
            val backingSyllables = mutableListOf<LyricSyllable>()
            val backingParts = mutableListOf<String>()
            var translation: String? = null
            var phonetic: String? = null
            val leadTextBuilder = StringBuilder()

            val inlineNodes = parseTtmlInlineNodes(pBody)
            for (i in inlineNodes.indices) {
                when (val node = inlineNodes[i]) {
                    is TtmlInlineNode.Text -> {
                        appendTtmlVocalTextNode(
                            rawNodeText = node.text,
                            siblingNodes = inlineNodes,
                            currentIndex = i,
                            allowBackgroundSiblings = false,
                            outSyllables = syllables,
                            outText = leadTextBuilder,
                        )
                    }
                    is TtmlInlineNode.Span -> {
                        when (classifySpanRole(node.attrs)) {
                            TtmlSpanRole.TRANSLATION -> {
                                val t = collectAllPlainText(node.children).trim()
                                if (t.isNotEmpty()) translation = t
                            }
                            TtmlSpanRole.ROMAN -> {
                                val r = collectAllPlainText(node.children).trim()
                                if (r.isNotEmpty()) phonetic = r
                            }
                            TtmlSpanRole.BACKGROUND -> {
                                val spanBgSyls = mutableListOf<LyricSyllable>()
                                val spanBgText = StringBuilder()
                                collectVocalNodes(
                                    nodes = node.children,
                                    allowBackgroundRole = true,
                                    outSyllables = spanBgSyls,
                                    outText = spanBgText,
                                )
                                if (spanBgSyls.isNotEmpty()) {
                                    val cleanedBgSyls = stripOuterParensFromBackingSyllables(spanBgSyls)
                                    backingSyllables.addAll(cleanedBgSyls)
                                    val cleanedBgText = cleanedBgSyls.joinToString("") { it.text }.trim()
                                    if (cleanedBgText.isNotEmpty()) {
                                        backingParts.add(cleanedBgText)
                                    }
                                } else {
                                    val cleanedBgText = spanBgText.toString()
                                        .trim()
                                        .trimStart('(', '（')
                                        .trimEnd(')', '）')
                                        .trim()
                                    if (cleanedBgText.isNotEmpty()) {
                                        backingParts.add(cleanedBgText)
                                        val bgBegin = parseTimestampMs(node.attrs["begin"] ?: "")
                                        if (bgBegin != null) {
                                            val bgEnd = parseTimestampMs(node.attrs["end"] ?: "")
                                                ?: max(bgBegin + 400L, endMs)
                                            backingSyllables.addAll(
                                                synthesizeSyllables(
                                                    text = cleanedBgText,
                                                    startMs = bgBegin,
                                                    endMs = max(bgBegin + 40L, bgEnd),
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                            TtmlSpanRole.LEAD -> {
                                processTtmlVocalSpan(
                                    span = node,
                                    siblingNodes = inlineNodes,
                                    currentIndex = i,
                                    allowBackgroundRole = false,
                                    outSyllables = syllables,
                                    outText = leadTextBuilder,
                                )
                            }
                        }
                    }
                }
            }

            val finalLeadText = leadTextBuilder.toString().trim()
            if (finalLeadText.isBlank() && backingParts.isEmpty() && backingSyllables.isEmpty()) continue

            val isSynthLead = syllables.isEmpty() && finalLeadText.isNotBlank()
            val finalSyllables = if (syllables.isNotEmpty()) {
                syllables
            } else if (finalLeadText.isNotBlank()) {
                synthesizeSyllables(finalLeadText, beginMs, endMs)
            } else {
                emptyList()
            }

            val maxSylEnd = finalSyllables.maxOfOrNull { it.endMs } ?: 0L
            val maxBgEnd = backingSyllables.maxOfOrNull { it.endMs } ?: 0L
            val resolvedEndMs = max(max(beginMs + 500L, endMs), max(maxSylEnd, maxBgEnd))

            result.add(
                LyricLine(
                    index = result.size,
                    startMs = beginMs,
                    endMs = resolvedEndMs,
                    text = finalLeadText,
                    syllables = finalSyllables,
                    backingText = backingParts.joinToString(" · ").takeIf { it.isNotBlank() },
                    translation = translation,
                    phonetic = phonetic,
                    backingSyllables = backingSyllables,
                    agentId = agentId,
                    isSyntheticSyllables = isSynthLead,
                )
            )
        }
        return result.sortedBy { it.startMs }
    }

    private fun collectVocalNodes(
        nodes: List<TtmlInlineNode>,
        allowBackgroundRole: Boolean,
        outSyllables: MutableList<LyricSyllable>,
        outText: StringBuilder,
    ) {
        for (i in nodes.indices) {
            when (val child = nodes[i]) {
                is TtmlInlineNode.Text -> {
                    appendTtmlVocalTextNode(
                        rawNodeText = child.text,
                        siblingNodes = nodes,
                        currentIndex = i,
                        allowBackgroundSiblings = allowBackgroundRole,
                        outSyllables = outSyllables,
                        outText = outText,
                    )
                }
                is TtmlInlineNode.Span -> {
                    when (classifySpanRole(child.attrs)) {
                        TtmlSpanRole.TRANSLATION, TtmlSpanRole.ROMAN -> Unit
                        TtmlSpanRole.BACKGROUND -> {
                            if (allowBackgroundRole) {
                                processTtmlVocalSpan(
                                    span = child,
                                    siblingNodes = nodes,
                                    currentIndex = i,
                                    allowBackgroundRole = true,
                                    outSyllables = outSyllables,
                                    outText = outText,
                                )
                            }
                        }
                        TtmlSpanRole.LEAD -> {
                            processTtmlVocalSpan(
                                span = child,
                                siblingNodes = nodes,
                                currentIndex = i,
                                allowBackgroundRole = allowBackgroundRole,
                                outSyllables = outSyllables,
                                outText = outText,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun processTtmlVocalSpan(
        span: TtmlInlineNode.Span,
        siblingNodes: List<TtmlInlineNode>,
        currentIndex: Int,
        allowBackgroundRole: Boolean,
        outSyllables: MutableList<LyricSyllable>,
        outText: StringBuilder,
    ) {
        val sBegin = parseTimestampMs(span.attrs["begin"] ?: "")
        val sEnd = parseTimestampMs(span.attrs["end"] ?: "")
        if (sBegin == null && span.children.any { it is TtmlInlineNode.Span }) {
            collectVocalNodes(
                nodes = span.children,
                allowBackgroundRole = allowBackgroundRole,
                outSyllables = outSyllables,
                outText = outText,
            )
            return
        }

        val spanText = collectVocalPlainText(span.children, allowBackgroundRole)
        if (spanText.isEmpty()) return
        if (spanText.isBlank()) {
            if (
                !spanText.contains('\n') &&
                !spanText.contains('\r') &&
                outText.isNotEmpty() &&
                hasSubsequentVocalNode(siblingNodes, currentIndex + 1, allowBackgroundRole)
            ) {
                outText.append(spanText)
                if (outSyllables.isNotEmpty()) {
                    val prev = outSyllables.removeAt(outSyllables.lastIndex)
                    outSyllables.add(
                        prev.copy(
                            text = prev.text + spanText,
                            endMs = max(prev.endMs, sEnd ?: prev.endMs),
                        ),
                    )
                }
            }
            return
        }

        outText.append(spanText)
        if (sBegin != null) {
            val resolvedEnd = sEnd ?: (sBegin + estimateSyllableMs(spanText))
            outSyllables.add(LyricSyllable(spanText, sBegin, max(sBegin + 40L, resolvedEnd)))
        }
    }

    private fun appendTtmlVocalTextNode(
        rawNodeText: String,
        siblingNodes: List<TtmlInlineNode>,
        currentIndex: Int,
        allowBackgroundSiblings: Boolean,
        outSyllables: MutableList<LyricSyllable>,
        outText: StringBuilder,
    ) {
        if (rawNodeText.isEmpty()) return
        if (rawNodeText.isBlank()) {
            if (
                !rawNodeText.contains('\n') &&
                !rawNodeText.contains('\r') &&
                outText.isNotEmpty() &&
                hasSubsequentVocalNode(siblingNodes, currentIndex + 1, allowBackgroundSiblings)
            ) {
                outText.append(rawNodeText)
                if (outSyllables.isNotEmpty()) {
                    val prev = outSyllables.removeAt(outSyllables.lastIndex)
                    outSyllables.add(prev.copy(text = prev.text + rawNodeText))
                }
            }
        } else {
            outText.append(rawNodeText)
        }
    }

    private fun hasSubsequentVocalNode(
        nodes: List<TtmlInlineNode>,
        fromIndex: Int,
        allowBackgroundSiblings: Boolean,
    ): Boolean {
        for (i in fromIndex until nodes.size) {
            when (val n = nodes[i]) {
                is TtmlInlineNode.Text -> if (n.text.isNotBlank()) return true
                is TtmlInlineNode.Span -> {
                    val role = classifySpanRole(n.attrs)
                    if (role == TtmlSpanRole.LEAD || (allowBackgroundSiblings && role == TtmlSpanRole.BACKGROUND)) {
                        if (collectVocalPlainText(n.children, allowBackgroundSiblings).isNotBlank()) {
                            return true
                        }
                    }
                }
            }
        }
        return false
    }

    private fun classifySpanRole(attrs: Map<String, String>): TtmlSpanRole {
        val role = (attrs["ttm:role"] ?: attrs["role"] ?: "").trim().lowercase()
        return when {
            role.contains("translation") -> TtmlSpanRole.TRANSLATION
            role.contains("roman") || role.contains("phonetic") -> TtmlSpanRole.ROMAN
            role.contains("x-bg") || role.contains("background") -> TtmlSpanRole.BACKGROUND
            else -> TtmlSpanRole.LEAD
        }
    }

    private fun collectAllPlainText(nodes: List<TtmlInlineNode>): String {
        val sb = StringBuilder()
        for (node in nodes) {
            when (node) {
                is TtmlInlineNode.Text -> sb.append(node.text)
                is TtmlInlineNode.Span -> sb.append(collectAllPlainText(node.children))
            }
        }
        return sb.toString()
    }

    private fun collectVocalPlainText(nodes: List<TtmlInlineNode>, allowBackgroundRole: Boolean): String {
        val sb = StringBuilder()
        for (node in nodes) {
            when (node) {
                is TtmlInlineNode.Text -> sb.append(node.text)
                is TtmlInlineNode.Span -> {
                    when (classifySpanRole(node.attrs)) {
                        TtmlSpanRole.TRANSLATION, TtmlSpanRole.ROMAN -> Unit
                        TtmlSpanRole.BACKGROUND -> {
                            if (allowBackgroundRole) {
                                sb.append(collectVocalPlainText(node.children, true))
                            }
                        }
                        TtmlSpanRole.LEAD -> sb.append(collectVocalPlainText(node.children, allowBackgroundRole))
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun parseTtmlInlineNodes(xml: String): List<TtmlInlineNode> {
        if (xml.isEmpty()) return emptyList()
        val nodes = mutableListOf<TtmlInlineNode>()
        var cursor = 0
        while (cursor < xml.length) {
            val openIdx = findNextSpanOpen(xml, cursor)
            if (openIdx < 0) {
                val tail = stripXmlTags(xml.substring(cursor)).decodeXmlEntities()
                if (tail.isNotEmpty()) nodes.add(TtmlInlineNode.Text(tail))
                break
            }
            if (openIdx > cursor) {
                val prefix = stripXmlTags(xml.substring(cursor, openIdx)).decodeXmlEntities()
                if (prefix.isNotEmpty()) nodes.add(TtmlInlineNode.Text(prefix))
            }
            val openTagEnd = findTagEndRespectingQuotes(xml, openIdx + 5)
            if (openTagEnd < 0) {
                val malformed = stripXmlTags(xml.substring(openIdx)).decodeXmlEntities()
                if (malformed.isNotEmpty()) nodes.add(TtmlInlineNode.Text(malformed))
                break
            }
            val rawAttrPart = xml.substring(openIdx + 5, openTagEnd)
            val isSelfClosing = rawAttrPart.trimEnd().endsWith("/")
            val cleanAttrPart = if (isSelfClosing) rawAttrPart.trimEnd().dropLast(1) else rawAttrPart
            val attrs = parseAttrs(cleanAttrPart)
            if (isSelfClosing) {
                nodes.add(TtmlInlineNode.Span(attrs, emptyList()))
                cursor = openTagEnd + 1
                continue
            }

            var depth = 1
            var scanPos = openTagEnd + 1
            var matchCloseStart = -1
            var matchCloseEnd = -1
            while (depth > 0 && scanPos <= xml.length) {
                val nextOpen = findNextSpanOpen(xml, scanPos)
                val nextClose = findNextSpanClose(xml, scanPos)
                if (nextClose < 0) {
                    matchCloseStart = xml.length
                    matchCloseEnd = xml.length
                    break
                }
                if (nextOpen >= 0 && nextOpen < nextClose) {
                    val innerOpenEnd = findTagEndRespectingQuotes(xml, nextOpen + 5)
                    if (innerOpenEnd < 0) {
                        matchCloseStart = xml.length
                        matchCloseEnd = xml.length
                        break
                    }
                    val innerAttr = xml.substring(nextOpen + 5, innerOpenEnd)
                    if (!innerAttr.trimEnd().endsWith("/")) {
                        depth++
                    }
                    scanPos = innerOpenEnd + 1
                } else {
                    val closeEnd = xml.indexOf('>', nextClose + 6)
                    val resolvedCloseEnd = if (closeEnd >= 0) closeEnd + 1 else xml.length
                    depth--
                    if (depth == 0) {
                        matchCloseStart = nextClose
                        matchCloseEnd = resolvedCloseEnd
                    } else {
                        scanPos = resolvedCloseEnd
                    }
                }
            }

            val innerXml = xml.substring(openTagEnd + 1, matchCloseStart.coerceAtLeast(openTagEnd + 1))
            val children = parseTtmlInlineNodes(innerXml)
            nodes.add(TtmlInlineNode.Span(attrs, children))
            cursor = matchCloseEnd.coerceAtLeast(openTagEnd + 1)
        }
        return nodes
    }

    private fun isSpanTagBoundary(xml: String, afterKeywordIdx: Int): Boolean {
        if (afterKeywordIdx >= xml.length) return false
        val ch = xml[afterKeywordIdx]
        return ch.isWhitespace() || ch == '>' || ch == '/'
    }

    private fun findNextSpanOpen(xml: String, fromIndex: Int): Int {
        var idx = fromIndex
        while (idx < xml.length) {
            val found = xml.indexOf("<span", idx, ignoreCase = true)
            if (found < 0) return -1
            if (isSpanTagBoundary(xml, found + 5)) return found
            idx = found + 5
        }
        return -1
    }

    private fun findNextSpanClose(xml: String, fromIndex: Int): Int {
        var idx = fromIndex
        while (idx < xml.length) {
            val found = xml.indexOf("</span", idx, ignoreCase = true)
            if (found < 0) return -1
            val after = found + 6
            if (after < xml.length && (xml[after].isWhitespace() || xml[after] == '>')) {
                return found
            }
            idx = after
        }
        return -1
    }

    private fun findTagEndRespectingQuotes(xml: String, fromIndex: Int): Int {
        var quote = '\u0000'
        var i = fromIndex
        while (i < xml.length) {
            val ch = xml[i]
            if (quote != '\u0000') {
                if (ch == quote) quote = '\u0000'
            } else {
                if (ch == '"' || ch == '\'') {
                    quote = ch
                } else if (ch == '>') {
                    return i
                }
            }
            i++
        }
        return -1
    }

    private fun parseYrc(raw: String): List<LyricLine> {
        val offsetTagMs = extractOffsetTagMs(raw)
        val result = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { lineRaw ->
            val trimmed = lineRaw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("{")) return@forEach
            val matcher = YRC_LINE_TAG.matcher(trimmed)
            if (!matcher.find()) return@forEach
            val rawLineStart = matcher.group(1)?.toLongOrNull() ?: return@forEach
            val lineStart = (rawLineStart - offsetTagMs).coerceAtLeast(0L)
            val lineDur = matcher.group(2)?.toLongOrNull() ?: 4000L
            val lineEnd = lineStart + max(500L, lineDur)
            val body = matcher.group(3) ?: ""

            data class YrcTagSpan(val tagStart: Int, val tagEnd: Int, val wStart: Long, val wDur: Long)
            val tags = mutableListOf<YrcTagSpan>()
            val tm = YRC_TIMING_TAG.matcher(body)
            while (tm.find()) {
                val rawWStart = tm.group(1)?.toLongOrNull() ?: continue
                val wStart = (rawWStart - offsetTagMs).coerceAtLeast(0L)
                val wDur = tm.group(2)?.toLongOrNull() ?: 200L
                tags.add(YrcTagSpan(tm.start(), tm.end(), wStart, wDur))
            }

            val syllables = mutableListOf<LyricSyllable>()
            val textBuilder = StringBuilder()
            for (i in tags.indices) {
                val tag = tags[i]
                val nextTagStart = tags.getOrNull(i + 1)?.tagStart ?: body.length
                val wText = body.substring(tag.tagEnd, nextTagStart)
                if (wText.isEmpty()) continue
                textBuilder.append(wText)
                syllables.add(LyricSyllable(wText, tag.wStart, tag.wStart + max(40L, tag.wDur)))
            }
            val fullText = if (tags.isNotEmpty()) {
                textBuilder.toString().trim()
            } else {
                body.trim()
            }
            if (fullText.isEmpty()) return@forEach

            val split = splitBackingSyllables(
                rawText = fullText,
                syllables = syllables,
                lineStartMs = lineStart,
                lineEndMs = lineEnd,
            )
            result.add(
                LyricLine(
                    index = result.size,
                    startMs = lineStart,
                    endMs = lineEnd,
                    text = split.leadText,
                    syllables = split.leadSyllables,
                    backingText = split.backingText,
                    backingSyllables = split.backingSyllables,
                )
            )
        }
        return result.sortedBy { it.startMs }
    }

    private fun parseQrc(raw: String): List<LyricLine> {
        val offsetTagMs = extractOffsetTagMs(raw)
        val result = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { lineRaw ->
            val trimmed = lineRaw.trim()
            if (trimmed.isEmpty() || META_LINE_TAG.matcher(trimmed).find()) return@forEach
            val matcher = YRC_LINE_TAG.matcher(trimmed)
            if (!matcher.find()) return@forEach
            val rawLineStart = matcher.group(1)?.toLongOrNull() ?: return@forEach
            val lineStart = (rawLineStart - offsetTagMs).coerceAtLeast(0L)
            val lineDur = matcher.group(2)?.toLongOrNull() ?: 4000L
            val lineEnd = lineStart + max(500L, lineDur)
            val body = matcher.group(3) ?: ""

            val syllables = mutableListOf<LyricSyllable>()
            val textBuilder = StringBuilder()
            val tm = QRC_TIMING_TAG.matcher(body)
            var prevEnd = 0
            var matchedAnyTag = false
            while (tm.find()) {
                matchedAnyTag = true
                val wText = body.substring(prevEnd, tm.start())
                val rawWStart = tm.group(1)?.toLongOrNull()
                val wDur = tm.group(2)?.toLongOrNull() ?: 200L
                prevEnd = tm.end()
                if (rawWStart == null || wText.isEmpty()) continue
                val wStart = (rawWStart - offsetTagMs).coerceAtLeast(0L)
                textBuilder.append(wText)
                syllables.add(LyricSyllable(wText, wStart, wStart + max(40L, wDur)))
            }
            if (matchedAnyTag && prevEnd < body.length) {
                val trailingText = body.substring(prevEnd)
                if (trailingText.isNotEmpty()) {
                    textBuilder.append(trailingText)
                    if (syllables.isNotEmpty()) {
                        val last = syllables.removeAt(syllables.lastIndex)
                        syllables.add(last.copy(text = last.text + trailingText))
                    }
                }
            }
            val fullText = if (matchedAnyTag) {
                textBuilder.toString().trim()
            } else {
                body.trim()
            }
            if (fullText.isEmpty()) return@forEach

            val split = splitBackingSyllables(
                rawText = fullText,
                syllables = syllables,
                lineStartMs = lineStart,
                lineEndMs = lineEnd,
            )
            result.add(
                LyricLine(
                    index = result.size,
                    startMs = lineStart,
                    endMs = lineEnd,
                    text = split.leadText,
                    syllables = split.leadSyllables,
                    backingText = split.backingText,
                    backingSyllables = split.backingSyllables,
                )
            )
        }
        return result.sortedBy { it.startMs }
    }

    private fun parseVtt(raw: String): List<LyricLine> {
        val lines = raw.lines()
        val result = mutableListOf<LyricLine>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            val m = VTT_CUE_TAG.matcher(line)
            if (m.find()) {
                val startMs = parseTimestampMs((m.group(1) ?: "").replace(',', '.')) ?: 0L
                val endMs = parseTimestampMs((m.group(2) ?: "").replace(',', '.')) ?: (startMs + 3500L)
                val bodyLines = mutableListOf<String>()
                i++
                while (i < lines.size && lines[i].isNotBlank()) {
                    bodyLines.add(stripXmlTags(lines[i]).trim())
                    i++
                }
                val lead = bodyLines.firstOrNull().orEmpty()
                val trans = bodyLines.getOrNull(1)
                if (lead.isNotBlank()) {
                    val (cleanLead, backing) = splitBackingVocal(lead)
                    result.add(
                        LyricLine(
                            index = result.size,
                            startMs = startMs,
                            endMs = max(startMs + 500L, endMs),
                            text = cleanLead,
                            syllables = synthesizeSyllables(cleanLead, startMs, endMs),
                            backingText = backing,
                            translation = trans,
                            isSyntheticSyllables = true,
                        )
                    )
                }
            }
            i++
        }
        return result.sortedBy { it.startMs }
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        data class RawEntry(val startMs: Long, val text: String, val syllables: List<LyricSyllable>?)

        val offsetTagMs = extractOffsetTagMs(raw)
        val entries = mutableListOf<RawEntry>()
        raw.lineSequence().forEach { lineRaw ->
            val trimmed = lineRaw.trim()
            if (trimmed.isEmpty() || META_LINE_TAG.matcher(trimmed).find()) return@forEach

            val m = ENHANCED_LINE_TAG.matcher(trimmed)
            if (!m.find()) return@forEach

            val startMs = (toMs(m.group(1), m.group(2), m.group(3)) - offsetTagMs).coerceAtLeast(0L)
            val body = (m.group(4) ?: "").trim()
            if (body.isEmpty()) return@forEach

            val wordMatcher = ENHANCED_WORD_TAG.matcher(body)
            val parsedSyllables = mutableListOf<LyricSyllable>()
            val plainBuilder = StringBuilder()
            val rawTimed = mutableListOf<Pair<Long, String>>()
            while (wordMatcher.find()) {
                val wMs = (toMs(wordMatcher.group(1), wordMatcher.group(2), wordMatcher.group(3)) - offsetTagMs).coerceAtLeast(0L)
                val wTxt = wordMatcher.group(4) ?: ""
                if (wTxt.isNotEmpty()) {
                    rawTimed.add(wMs to wTxt)
                    plainBuilder.append(wTxt)
                }
            }

            if (rawTimed.isNotEmpty()) {
                for (i in rawTimed.indices) {
                    val (wStart, wText) = rawTimed[i]
                    val nextStart = rawTimed.getOrNull(i + 1)?.first ?: (wStart + estimateSyllableMs(wText))
                    parsedSyllables.add(LyricSyllable(wText, wStart, max(wStart + 80L, nextStart)))
                }
                entries.add(RawEntry(startMs, plainBuilder.toString().trim(), parsedSyllables))
            } else {
                // Bodian / Kuwo decoded AWLRC inline relative word timings: `[mm:ss.SSS]<relStartMs,durMs>字`
                val awlrcMatcher = AWLRC_WORD_TAG.matcher(body)
                val awlrcSyllables = mutableListOf<LyricSyllable>()
                val awlrcPlain = StringBuilder()
                while (awlrcMatcher.find()) {
                    val relStart = awlrcMatcher.group(1)?.toLongOrNull() ?: 0L
                    val durMs = (awlrcMatcher.group(2)?.toLongOrNull() ?: 0L).coerceAtLeast(40L)
                    val wTxt = awlrcMatcher.group(3) ?: ""
                    if (wTxt.isNotEmpty()) {
                        val absStart = (startMs + relStart).coerceAtLeast(0L)
                        awlrcSyllables.add(LyricSyllable(wTxt, absStart, absStart + durMs))
                        awlrcPlain.append(wTxt)
                    }
                }
                if (awlrcSyllables.isNotEmpty()) {
                    entries.add(RawEntry(startMs, awlrcPlain.toString().trim(), awlrcSyllables))
                } else {
                    entries.add(RawEntry(startMs, body, null))
                }
            }
        }

        // Merge duplicate timestamps: 1st = lead, 2nd = translation, 3rd = phonetic
        val grouped = entries.groupBy { it.startMs }.toSortedMap()
        val result = mutableListOf<LyricLine>()
        val keys = grouped.keys.toList()
        for ((idx, startMs) in keys.withIndex()) {
            val group = grouped[startMs].orEmpty()
            val leadEntry = group.first()
            val nextStart = keys.getOrNull(idx + 1)
            val inferredEnd = leadEntry.syllables?.lastOrNull()?.endMs
                ?: nextStart?.let { max(startMs + 800L, min(it, startMs + 9000L)) }
                ?: (startMs + 4200L)

            val split = if (leadEntry.syllables != null) {
                splitBackingSyllables(
                    rawText = leadEntry.text,
                    syllables = leadEntry.syllables,
                    lineStartMs = startMs,
                    lineEndMs = inferredEnd,
                )
            } else {
                val (cleanLead, backing) = splitBackingVocal(leadEntry.text)
                BackingSplitResult(
                    leadText = cleanLead,
                    backingText = backing,
                    leadSyllables = synthesizeSyllables(cleanLead, startMs, inferredEnd),
                    backingSyllables = emptyList(),
                )
            }

            result.add(
                LyricLine(
                    index = result.size,
                    startMs = startMs,
                    endMs = inferredEnd,
                    text = split.leadText,
                    syllables = split.leadSyllables,
                    backingText = split.backingText,
                    translation = group.getOrNull(1)?.text?.takeIf { it.isNotBlank() },
                    phonetic = group.getOrNull(2)?.text?.takeIf { it.isNotBlank() },
                    backingSyllables = split.backingSyllables,
                    isSyntheticSyllables = leadEntry.syllables == null,
                )
            )
        }
        return result
    }

    private fun finalizeDurations(
        lines: List<LyricLine>,
        totalDurationMs: Long,
        preserveExplicitOverlap: Boolean = false,
    ): List<LyricLine> {
        if (lines.isEmpty()) return lines
        return lines.mapIndexed { idx, line ->
            val nextStart = lines.getOrNull(idx + 1)?.startMs
            val maxWordEnd = max(
                line.syllables.maxOfOrNull { it.endMs } ?: 0L,
                line.backingSyllables.maxOfOrNull { it.endMs } ?: 0L,
            )
            val keepOverlap = preserveExplicitOverlap ||
                !line.agentId.isNullOrBlank() ||
                (nextStart != null && maxWordEnd > nextStart)
            val safeEnd = when {
                line.endMs > line.startMs + 200L -> {
                    val baseEnd = max(line.endMs, maxWordEnd)
                    if (!keepOverlap && nextStart != null && nextStart > line.startMs + 300L) {
                        min(baseEnd, nextStart)
                    } else {
                        baseEnd
                    }
                }
                nextStart != null -> max(max(line.startMs + 500L, nextStart), maxWordEnd)
                totalDurationMs > line.startMs + 500L -> max(totalDurationMs, maxWordEnd)
                else -> max(line.startMs + 4000L, maxWordEnd)
            }
            val isSynthNow = line.isSyntheticSyllables || (line.syllables.isEmpty() && line.text.isNotBlank())
            val safeSyllables = if (line.syllables.isEmpty() && line.text.isNotBlank()) {
                synthesizeSyllables(line.text, line.startMs, safeEnd)
            } else {
                line.syllables
            }
            line.copy(index = idx, endMs = safeEnd, syllables = safeSyllables, isSyntheticSyllables = isSynthNow)
        }
    }

    /**
     * Splits trailing parenthesized backing vocals (e.g. `主唱词句 (伴唱和声)`) across both text and
     * per-word [syllables], stripping wrapping `(`/`（` and `)`/`）` from [BackingSplitResult.backingSyllables]
     * while preserving exact per-word timestamps.
     */
    fun splitBackingSyllables(
        rawText: String,
        syllables: List<LyricSyllable>,
        lineStartMs: Long,
        lineEndMs: Long,
    ): BackingSplitResult {
        val (leadText, backingText) = splitBackingVocal(rawText.trim())
        if (backingText == null) {
            val finalLead = syllables.ifEmpty { synthesizeSyllables(leadText, lineStartMs, lineEndMs) }
            return BackingSplitResult(
                leadText = leadText,
                backingText = null,
                leadSyllables = finalLead,
                backingSyllables = emptyList(),
            )
        }
        if (syllables.isEmpty()) {
            return BackingSplitResult(
                leadText = leadText,
                backingText = backingText,
                leadSyllables = synthesizeSyllables(leadText, lineStartMs, lineEndMs),
                backingSyllables = emptyList(),
            )
        }

        val concat = buildString { syllables.forEach { append(it.text) } }
        val openCharIdx = concat.lastIndexOfAny(charArrayOf('(', '（'))
        if (openCharIdx <= 0) {
            return BackingSplitResult(
                leadText = leadText,
                backingText = backingText,
                leadSyllables = synthesizeSyllables(leadText, lineStartMs, lineEndMs),
                backingSyllables = emptyList(),
            )
        }

        val leadSyls = mutableListOf<LyricSyllable>()
        val rawBgSyls = mutableListOf<LyricSyllable>()
        var charCursor = 0
        for (syl in syllables) {
            val sylStartChar = charCursor
            val sylEndChar = charCursor + syl.text.length
            charCursor = sylEndChar

            when {
                sylEndChar <= openCharIdx -> leadSyls.add(syl)
                sylStartChar >= openCharIdx -> rawBgSyls.add(syl)
                else -> {
                    val localSplit = openCharIdx - sylStartChar
                    val beforePart = syl.text.substring(0, localSplit)
                    val fromParenPart = syl.text.substring(localSplit)
                    if (beforePart.isBlank()) {
                        rawBgSyls.add(syl.copy(text = fromParenPart))
                    } else {
                        val cleanLeadPart = beforePart.trimEnd()
                        val cleanBgPart = fromParenPart.trim()
                            .trimStart('(', '（')
                            .trimEnd(')', '）')
                            .trim()
                        if (cleanBgPart.isEmpty()) {
                            leadSyls.add(syl.copy(text = cleanLeadPart))
                        } else {
                            val totalDur = max(80L, syl.endMs - syl.startMs)
                            val wLead = tokenWeight(cleanLeadPart)
                            val wBg = tokenWeight(cleanBgPart)
                            val leadDur = (totalDur * (wLead / (wLead + wBg).coerceAtLeast(0.1f)))
                                .toLong()
                                .coerceIn(40L, max(40L, totalDur - 40L))
                            val splitMs = syl.startMs + leadDur
                            leadSyls.add(syl.copy(text = cleanLeadPart, endMs = splitMs))
                            rawBgSyls.add(
                                syl.copy(
                                    text = fromParenPart,
                                    startMs = splitMs,
                                    endMs = max(splitMs + 40L, syl.endMs),
                                ),
                            )
                        }
                    }
                }
            }
        }

        while (leadSyls.isNotEmpty() && leadSyls.last().text.isBlank()) {
            leadSyls.removeAt(leadSyls.lastIndex)
        }
        if (leadSyls.isNotEmpty()) {
            val last = leadSyls.last()
            val trimmedTail = last.text.trimEnd()
            if (trimmedTail != last.text) {
                leadSyls[leadSyls.lastIndex] = last.copy(text = trimmedTail)
            }
        }
        while (leadSyls.isNotEmpty() && leadSyls.first().text.isBlank()) {
            leadSyls.removeAt(0)
        }
        if (leadSyls.isNotEmpty()) {
            val first = leadSyls.first()
            val trimmedHead = first.text.trimStart()
            if (trimmedHead != first.text) {
                leadSyls[0] = first.copy(text = trimmedHead)
            }
        }

        val cleanBgSyls = stripOuterParensFromBackingSyllables(rawBgSyls)
        val finalLeadSyls = leadSyls.ifEmpty { synthesizeSyllables(leadText, lineStartMs, lineEndMs) }

        return BackingSplitResult(
            leadText = leadText,
            backingText = backingText,
            leadSyllables = finalLeadSyls,
            backingSyllables = cleanBgSyls,
        )
    }

    internal fun stripOuterParensFromBackingSyllables(syllables: List<LyricSyllable>): List<LyricSyllable> {
        if (syllables.isEmpty()) return emptyList()
        val mutable = syllables.toMutableList()

        while (mutable.isNotEmpty()) {
            val first = mutable.first()
            val trimmedLead = first.text.trimStart()
            if (trimmedLead.startsWith("(") || trimmedLead.startsWith("（")) {
                val stripped = trimmedLead.drop(1).trimStart { it == '(' || it == '（' }
                if (stripped.isBlank()) {
                    mutable.removeAt(0)
                } else {
                    mutable[0] = first.copy(text = stripped)
                }
                break
            } else if (trimmedLead.isEmpty()) {
                mutable.removeAt(0)
            } else {
                break
            }
        }

        while (mutable.isNotEmpty()) {
            val lastIdx = mutable.lastIndex
            val last = mutable[lastIdx]
            val trimmedTail = last.text.trimEnd()
            if (trimmedTail.endsWith(")") || trimmedTail.endsWith("）")) {
                val stripped = trimmedTail.dropLast(1).trimEnd { it == ')' || it == '）' }
                if (stripped.isBlank()) {
                    mutable.removeAt(lastIdx)
                } else {
                    mutable[lastIdx] = last.copy(text = stripped)
                }
                break
            } else if (trimmedTail.isEmpty()) {
                mutable.removeAt(lastIdx)
            } else {
                break
            }
        }

        return mutable.filter { it.text.isNotEmpty() }
    }

    fun synthesizeSyllables(text: String, startMs: Long, endMs: Long): List<LyricSyllable> {
        if (text.isBlank()) return emptyList()
        val tokens = tokenize(text)
        if (tokens.isEmpty()) return emptyList()
        val totalDur = max(300L, endMs - startMs)
        val weights = tokens.map { tokenWeight(it) }
        val sumW = weights.sum().coerceAtLeast(1f)
        var cursor = startMs
        return tokens.mapIndexed { idx, tok ->
            val w = weights[idx]
            val dur = if (idx == tokens.lastIndex) max(60L, endMs - cursor) else max(60L, (totalDur * (w / sumW)).toLong())
            val s = LyricSyllable(tok, cursor, cursor + dur)
            cursor += dur
            s
        }
    }

    private fun tokenize(text: String): List<String> {
        val out = mutableListOf<String>()
        val buf = StringBuilder()
        for (ch in text) {
            if (isCjkOrKana(ch)) {
                if (buf.isNotEmpty()) {
                    out.add(buf.toString())
                    buf.clear()
                }
                out.add(ch.toString())
            } else if (ch.isWhitespace()) {
                buf.append(ch)
                if (buf.isNotBlank()) {
                    out.add(buf.toString())
                    buf.clear()
                }
            } else {
                buf.append(ch)
            }
        }
        if (buf.isNotEmpty()) out.add(buf.toString())
        return out
    }

    private fun isCjkOrKana(ch: Char): Boolean {
        val block = Character.UnicodeBlock.of(ch)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.HANGUL_SYLLABLES
    }

    private fun tokenWeight(token: String): Float = when {
        token.length == 1 && isCjkOrKana(token[0]) -> 1.6f
        token.isBlank() -> 0.25f
        else -> max(1.0f, token.trim().length * 0.48f)
    }

    private fun estimateSyllableMs(text: String): Long =
        (tokenWeight(text) * 260f).toLong().coerceIn(180L, 1200L)

    private fun splitBackingVocal(text: String): Pair<String, String?> {
        val m = PAREN_BACKING.matcher(text)
        return if (m.matches()) {
            val lead = (m.group(1) ?: "").trim()
            val bg = (m.group(2) ?: "").trim()
            if (lead.isNotEmpty() && bg.isNotEmpty()) lead to bg else text to null
        } else {
            text to null
        }
    }

    private fun parseAttrs(attrString: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val m = ATTR_PATTERN.matcher(attrString)
        while (m.find()) {
            val rawVal = m.group(2) ?: m.group(3) ?: ""
            map[m.group(1) ?: ""] = rawVal.decodeXmlEntities()
        }
        return map
    }

    private fun parseTimestampMs(raw: String): Long? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        if (t.endsWith("s", ignoreCase = true) && !t.endsWith("ms", ignoreCase = true)) {
            return t.dropLast(1).toDoubleOrNull()?.let { (it * 1000.0).toLong() }
        }
        if (t.endsWith("ms", ignoreCase = true)) {
            return t.dropLast(2).toDoubleOrNull()?.toLong()
        }
        val parts = t.split(":")
        return try {
            when (parts.size) {
                3 -> {
                    val h = parts[0].toLong()
                    val m = parts[1].toLong()
                    val s = parts[2].toDouble()
                    h * 3_600_000L + m * 60_000L + (s * 1000.0).toLong()
                }
                2 -> {
                    val m = parts[0].toLong()
                    val s = parts[1].toDouble()
                    m * 60_000L + (s * 1000.0).toLong()
                }
                1 -> (parts[0].toDouble() * 1000.0).toLong()
                else -> null
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    private fun toMs(minStr: String?, secStr: String?, fracStr: String?): Long {
        val m = minStr?.toLongOrNull() ?: 0L
        val s = secStr?.toLongOrNull() ?: 0L
        val frac = fracStr ?: "0"
        val ms = when (frac.length) {
            1 -> frac.toLongOrNull()?.times(100L) ?: 0L
            2 -> frac.toLongOrNull()?.times(10L) ?: 0L
            else -> frac.take(3).toLongOrNull() ?: 0L
        }
        return m * 60_000L + s * 1_000L + ms
    }

    private fun stripXmlTags(input: String): String =
        input.replace(Regex("<[^>]+>"), "")

    private val NUMERIC_XML_ENTITY_REGEX = Regex("&#(x[0-9a-fA-F]+|[0-9]+);")

    private fun String.decodeXmlEntities(): String {
        val namedDecoded = this.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
        if (!namedDecoded.contains("&#")) return namedDecoded
        return NUMERIC_XML_ENTITY_REGEX.replace(namedDecoded) { m ->
            val token = m.groupValues[1]
            val code = if (token.startsWith("x", ignoreCase = true)) {
                token.substring(1).toIntOrNull(16)
            } else {
                token.toIntOrNull(10)
            }
            if (code != null && Character.isValidCodePoint(code)) {
                String(Character.toChars(code))
            } else {
                m.value
            }
        }
    }
}
