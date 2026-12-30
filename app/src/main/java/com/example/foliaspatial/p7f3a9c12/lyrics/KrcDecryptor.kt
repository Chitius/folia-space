package com.example.foliaspatial.p7f3a9c12.lyrics

import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.DataFormatException
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-JVM KuGou KRC (`krc1` 16-byte XOR + zlib) decryptor and word-by-word lyric parser
 * with `[language:<base64>]` translation (`type == 1`) and romanization (`type == 0`) alignment.
 */
object KrcDecryptor {

    internal val KRC_XOR_KEY = intArrayOf(
        64, 71, 97, 119, 94, 50, 116, 71,
        81, 54, 49, 45, 206, 210, 110, 105,
    )

    private val LANGUAGE_TAG_REGEX = Regex("""^\[language:([^\]]+)\]""", RegexOption.IGNORE_CASE)
    private val KRC_TIMED_LINE_REGEX = Regex("""^\[(\d+),(\d+)\](.*)$""")
    private val KRC_WORD_TAG_REGEX = Regex("""<(-?\d+),(\d+),\d+>([^<]*)""")
    private val STRIP_ANGLE_TAG_REGEX = Regex("""<[^>]*>""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    /**
     * Decodes raw KRC bytes (`"krc1"` + XOR + zlib/raw-deflate) or plain UTF-8 bracketed lyrics.
     */
    fun decodeKrcBytes(raw: ByteArray): String? {
        if (raw.isEmpty()) return null
        if (
            raw.size > 4 &&
            raw[0] == 'k'.code.toByte() &&
            raw[1] == 'r'.code.toByte() &&
            raw[2] == 'c'.code.toByte() &&
            raw[3] == '1'.code.toByte()
        ) {
            val payload = ByteArray(raw.size - 4)
            for (i in payload.indices) {
                payload[i] = ((raw[i + 4].toInt() and 0xFF) xor (KRC_XOR_KEY[i % 16] and 0xFF)).toByte()
            }
            val inflated = decompressPayload(payload) ?: return null
            return String(inflated, Charsets.UTF_8).removePrefix("\uFEFF")
        }

        val plain = runCatching { String(raw, Charsets.UTF_8).removePrefix("\uFEFF") }.getOrNull() ?: return null
        return if (plain.contains('[') && plain.contains(']')) plain else null
    }

    /**
     * Decodes a Base64-encoded KRC payload returned by KuGou's `lyrics.kugou.com/download` API.
     */
    fun decodeBase64Krc(base64Content: String): String? {
        val trimmed = base64Content.trim()
        if (trimmed.isEmpty()) return null
        val raw = runCatching { Base64.getMimeDecoder().decode(trimmed) }.getOrNull() ?: return null
        return decodeKrcBytes(raw)
    }

    /**
     * Pure-JVM helper for unit tests: compresses [plainKrc] with zlib, XORs with [KRC_XOR_KEY],
     * and prepends the 4-byte `"krc1"` magic header.
     */
    fun encodeKrcBytesForTest(plainKrc: String): ByteArray {
        val utf8 = plainKrc.toByteArray(Charsets.UTF_8)
        val deflater = Deflater()
        val compressed = try {
            deflater.setInput(utf8)
            deflater.finish()
            val out = ByteArrayOutputStream(max(64, utf8.size))
            val buffer = ByteArray(4096)
            while (!deflater.finished()) {
                val count = deflater.deflate(buffer)
                if (count > 0) {
                    out.write(buffer, 0, count)
                } else if (deflater.needsInput()) {
                    break
                }
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }

        val header = "krc1".toByteArray(Charsets.US_ASCII)
        val out = ByteArray(header.size + compressed.size)
        System.arraycopy(header, 0, out, 0, header.size)
        for (i in compressed.indices) {
            out[header.size + i] = ((compressed[i].toInt() and 0xFF) xor (KRC_XOR_KEY[i % 16] and 0xFF)).toByte()
        }
        return out
    }

    /**
     * Parses decrypted KRC text into word-by-word [LyricLine]s with aligned translation and
     * romanization/phonetic lines from `[language:<base64>]`.
     * Falls back to [LyricParser.parse] when no KRC `[start,dur]` lines exist.
     */
    fun parseKrcText(krcText: String, durationMs: Long = 0L): List<LyricLine> {
        val normalized = krcText.removePrefix("\uFEFF")
        if (normalized.isBlank()) return emptyList()

        var translations: List<String?> = emptyList()
        var phonetics: List<String?> = emptyList()
        for (rawLine in normalized.lineSequence()) {
            val trimmed = rawLine.trim()
            val langMatch = LANGUAGE_TAG_REGEX.find(trimmed)
            if (langMatch != null) {
                val parsed = parseLanguageMetadata(langMatch.groupValues[1])
                if (parsed != null) {
                    translations = parsed.first
                    phonetics = parsed.second
                    break
                }
            }
        }

        val offsetTagMs = LyricParser.extractOffsetTagMs(normalized)
        var rawTimedLineIdx = 0
        val parsedLines = mutableListOf<LyricLine>()

        for (rawLine in normalized.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val match = KRC_TIMED_LINE_REGEX.matchEntire(trimmed) ?: continue
            val ordinalIdx = rawTimedLineIdx++

            val rawLineStartMs = match.groupValues[1].toLongOrNull() ?: continue
            val lineStartMs = (rawLineStartMs - offsetTagMs).coerceAtLeast(0L)
            val lineDurMs = max(1L, match.groupValues[2].toLongOrNull() ?: 1L)
            val lineEndMs = lineStartMs + lineDurMs
            val body = match.groupValues[3]

            val syllables = mutableListOf<LyricSyllable>()
            for (wm in KRC_WORD_TAG_REGEX.findAll(body)) {
                val wordOffsetMs = wm.groupValues[1].toLongOrNull() ?: continue
                val wordDurMs = max(1L, wm.groupValues[2].toLongOrNull() ?: 1L)
                val wordText = wm.groupValues[3]
                if (wordText.isNotEmpty()) {
                    val sylStart = max(0L, lineStartMs + wordOffsetMs)
                    val sylEnd = sylStart + wordDurMs
                    syllables.add(
                        LyricSyllable(
                            text = wordText,
                            startMs = sylStart,
                            endMs = sylEnd,
                        )
                    )
                }
            }

            val rawText = syllables.joinToString("") { it.text }
                .ifBlank { body.replace(STRIP_ANGLE_TAG_REGEX, "") }
                .trim()
            if (rawText.isEmpty()) continue

            val split = LyricParser.splitBackingSyllables(
                rawText = rawText,
                syllables = syllables,
                lineStartMs = lineStartMs,
                lineEndMs = lineEndMs,
            )

            parsedLines.add(
                LyricLine(
                    index = parsedLines.size,
                    startMs = lineStartMs,
                    endMs = lineEndMs,
                    text = split.leadText,
                    syllables = split.leadSyllables,
                    backingText = split.backingText,
                    translation = translations.getOrNull(ordinalIdx),
                    phonetic = phonetics.getOrNull(ordinalIdx),
                    backingSyllables = split.backingSyllables,
                )
            )
        }

        if (rawTimedLineIdx == 0) {
            return LyricParser.parse(normalized, durationMs = durationMs)
        }
        if (parsedLines.isEmpty()) {
            return emptyList()
        }

        return parsedLines
            .sortedBy { it.startMs }
            .mapIndexed { idx, line ->
                val clampedEnd = if (durationMs > 0L && line.startMs < durationMs && line.endMs > durationMs) {
                    max(line.startMs + 1L, min(line.endMs, durationMs))
                } else {
                    max(line.startMs + 1L, line.endMs)
                }
                line.copy(
                    index = idx,
                    endMs = clampedEnd,
                )
            }
    }

    private fun decompressPayload(payload: ByteArray): ByteArray? {
        if (payload.isEmpty()) return null
        try {
            return inflateBytes(payload, nowrap = false)
        } catch (_: DataFormatException) {
            // Fall through to raw-deflate fallback
        } catch (_: Exception) {
            // Fall through to raw-deflate fallback
        }
        return try {
            inflateBytes(payload, nowrap = true)
        } catch (_: Exception) {
            null
        }
    }

    private fun inflateBytes(payload: ByteArray, nowrap: Boolean): ByteArray {
        val inflater = Inflater(nowrap)
        return try {
            inflater.setInput(payload)
            val out = ByteArrayOutputStream(max(256, payload.size * 2))
            val buffer = ByteArray(4096)
            var guard = 0
            while (!inflater.finished() && guard < 16_384) {
                val count = try {
                    inflater.inflate(buffer)
                } catch (e: DataFormatException) {
                    if (out.size() > 0) break else throw e
                }
                if (count > 0) {
                    out.write(buffer, 0, count)
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break
                }
                guard++
            }
            if (out.size() == 0 && !inflater.finished()) {
                throw DataFormatException("Failed to inflate KRC payload")
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    private fun parseLanguageMetadata(base64Payload: String): Pair<List<String?>, List<String?>>? =
        runCatching {
            val cleanB64 = base64Payload.trim()
            if (cleanB64.isEmpty()) return@runCatching null
            val decodedJson = String(Base64.getMimeDecoder().decode(cleanB64), Charsets.UTF_8).trim()
            val root = JSONObject(decodedJson)
            val contentArr = root.optJSONArray("content") ?: return@runCatching null

            var translations: List<String?> = emptyList()
            var phonetics: List<String?> = emptyList()

            for (i in 0 until contentArr.length()) {
                val entry = contentArr.optJSONObject(i) ?: continue
                val type = entry.optInt("type", -1)
                val lyricContent = entry.optJSONArray("lyricContent") ?: continue
                when (type) {
                    1 -> translations = parseTranslationContent(lyricContent)
                    0 -> phonetics = parsePhoneticContent(lyricContent)
                }
            }
            translations to phonetics
        }.getOrNull()

    private fun parseTranslationContent(lyricContent: JSONArray): List<String?> {
        val result = ArrayList<String?>(lyricContent.length())
        for (i in 0 until lyricContent.length()) {
            val item = lyricContent.opt(i)
            val text = when (item) {
                is JSONArray -> joinTranslationSegments(item)
                is String -> item.trim()
                else -> ""
            }
            result.add(if (text.isEmpty() || text == "//") null else text)
        }
        return result
    }

    private fun joinTranslationSegments(arr: JSONArray): String {
        if (arr.length() == 0) return ""
        if (arr.length() == 1) return arr.optString(0).trim()
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val seg = arr.optString(i)
            if (seg.isEmpty() || seg == "//") continue
            if (sb.isNotEmpty() && !sb.last().isWhitespace() && !seg.first().isWhitespace()) {
                if (sb.last().code < 128 && seg.first().code < 128) {
                    sb.append(' ')
                }
            }
            sb.append(seg)
        }
        return sb.toString().trim()
    }

    private fun parsePhoneticContent(lyricContent: JSONArray): List<String?> {
        val result = ArrayList<String?>(lyricContent.length())
        for (i in 0 until lyricContent.length()) {
            val item = lyricContent.opt(i)
            val text = when (item) {
                is JSONArray -> {
                    val tokens = ArrayList<String>(item.length())
                    for (j in 0 until item.length()) {
                        val tok = item.optString(j).trim()
                        if (tok.isNotEmpty() && tok != "//") {
                            tokens.add(tok)
                        }
                    }
                    tokens.joinToString(" ").replace(MULTI_SPACE_REGEX, " ").trim()
                }
                is String -> item.replace(MULTI_SPACE_REGEX, " ").trim()
                else -> ""
            }
            result.add(if (text.isEmpty() || text == "//") null else text)
        }
        return result
    }
}
