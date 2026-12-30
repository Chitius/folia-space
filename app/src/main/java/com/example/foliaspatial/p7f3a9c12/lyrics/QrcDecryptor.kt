package com.example.foliaspatial.p7f3a9c12.lyrics

import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import java.io.ByteArrayOutputStream
import java.util.zip.DataFormatException
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-JVM QQ Music QRC lyric decryptor (exact 1:1 port of folia-major's qrcDecrypt.ts)
 * and word-by-word QRC parser with translation/romanization merging.
 */
object QrcDecryptor {

    internal val QRC_KEY_BYTES: ByteArray = "!@#)(*$%123ZXC!@!@#)(NHL".toByteArray(Charsets.UTF_8)

    private val SBOX: Array<IntArray> = arrayOf(
        intArrayOf(
            14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
            0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
            4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
            15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13,
        ),
        intArrayOf(
            15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
            3, 13, 4, 7, 15, 2, 8, 15, 12, 0, 1, 10, 6, 9, 11, 5,
            0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
            13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9,
        ),
        intArrayOf(
            10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
            13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
            13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
            1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12,
        ),
        intArrayOf(
            7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
            13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
            10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
            3, 15, 0, 6, 10, 10, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14,
        ),
        intArrayOf(
            2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
            14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
            4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
            11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3,
        ),
        intArrayOf(
            12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
            10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
            9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
            4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13,
        ),
        intArrayOf(
            4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
            13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
            1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
            6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12,
        ),
        intArrayOf(
            13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
            1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
            7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
            2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11,
        ),
    )

    private val KEY_RND_SHIFT = intArrayOf(1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
    private val KEY_PERM_C = intArrayOf(
        56, 48, 40, 32, 24, 16, 8, 0, 57, 49, 41, 33, 25, 17, 9, 1,
        58, 50, 42, 34, 26, 18, 10, 2, 59, 51, 43, 35,
    )
    private val KEY_PERM_D = intArrayOf(
        62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37, 29, 21, 13, 5,
        60, 52, 44, 36, 28, 20, 12, 4, 27, 19, 11, 3,
    )
    private val KEY_COMPRESSION = intArrayOf(
        13, 16, 10, 23, 0, 4, 2, 27, 14, 5, 20, 9, 22, 18, 11, 3,
        25, 7, 15, 6, 26, 19, 12, 1, 40, 51, 30, 36, 46, 54, 29, 39,
        50, 44, 32, 47, 43, 48, 38, 55, 33, 52, 45, 41, 49, 35, 28, 31,
    )

    private val QRC_XML_DOUBLE_QUOTED = Regex("LyricContent\\s*=\\s*\"([^\"]*)\"")
    private val QRC_XML_SINGLE_QUOTED = Regex("""LyricContent\s*=\s*'([^']*)'""")
    private val XML_ENTITY_REGEX = Regex("""&(#x[0-9a-fA-F]+|#[0-9]+|quot|apos|amp|lt|gt);""")
    private val QRC_LINE_REGEX = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val QRC_WORD_REGEX = Regex("""([^()]+)\((\d+),(\d+)\)""")
    private val QRC_WORD_STRIP_REGEX = Regex("""\(\d+,\d+(?:,\d+)?\)""")
    private val LRC_LINE_REGEX = Regex("""^\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)$""")
    private val META_TAG_REGEX = Regex("""^\[(ti|ar|al|by|offset|re|ve|length):""", RegexOption.IGNORE_CASE)
    private val PAREN_BACKING_REGEX = Regex("""^(.*?)\s*[\(（]([^\)）]+)[\)）]\s*$""")

    private const val AUX_MATCH_TOLERANCE_MS = 850L

    private fun bitnum(a: ByteArray, b: Int, c: Int): Int {
        val index = (b / 32) * 4 + 3 - ((b % 32) / 8)
        val shift = 7 - (b % 8)
        return (((a[index].toInt() and 0xff) ushr shift) and 1) shl c
    }

    private fun bitnumIntr(a: Int, b: Int, c: Int): Int {
        return ((a ushr (31 - b)) and 1) shl c
    }

    private fun bitnumIntl(a: Int, b: Int, c: Int): Int {
        return ((a shl b) and Int.MIN_VALUE) ushr c
    }

    private fun sboxBit(a: Int): Int {
        return (a and 32) or ((a and 31) ushr 1) or ((a and 1) shl 4)
    }

    private fun initialPermutation(inputData: ByteArray): Pair<Int, Int> {
        val s0 =
            bitnum(inputData, 57, 31) or bitnum(inputData, 49, 30) or bitnum(inputData, 41, 29) or bitnum(inputData, 33, 28) or
                bitnum(inputData, 25, 27) or bitnum(inputData, 17, 26) or bitnum(inputData, 9, 25) or bitnum(inputData, 1, 24) or
                bitnum(inputData, 59, 23) or bitnum(inputData, 51, 22) or bitnum(inputData, 43, 21) or bitnum(inputData, 35, 20) or
                bitnum(inputData, 27, 19) or bitnum(inputData, 19, 18) or bitnum(inputData, 11, 17) or bitnum(inputData, 3, 16) or
                bitnum(inputData, 61, 15) or bitnum(inputData, 53, 14) or bitnum(inputData, 45, 13) or bitnum(inputData, 37, 12) or
                bitnum(inputData, 29, 11) or bitnum(inputData, 21, 10) or bitnum(inputData, 13, 9) or bitnum(inputData, 5, 8) or
                bitnum(inputData, 63, 7) or bitnum(inputData, 55, 6) or bitnum(inputData, 47, 5) or bitnum(inputData, 39, 4) or
                bitnum(inputData, 31, 3) or bitnum(inputData, 23, 2) or bitnum(inputData, 15, 1) or bitnum(inputData, 7, 0)

        val s1 =
            bitnum(inputData, 56, 31) or bitnum(inputData, 48, 30) or bitnum(inputData, 40, 29) or bitnum(inputData, 32, 28) or
                bitnum(inputData, 24, 27) or bitnum(inputData, 16, 26) or bitnum(inputData, 8, 25) or bitnum(inputData, 0, 24) or
                bitnum(inputData, 58, 23) or bitnum(inputData, 50, 22) or bitnum(inputData, 42, 21) or bitnum(inputData, 34, 20) or
                bitnum(inputData, 26, 19) or bitnum(inputData, 18, 18) or bitnum(inputData, 10, 17) or bitnum(inputData, 2, 16) or
                bitnum(inputData, 60, 15) or bitnum(inputData, 52, 14) or bitnum(inputData, 44, 13) or bitnum(inputData, 36, 12) or
                bitnum(inputData, 28, 11) or bitnum(inputData, 20, 10) or bitnum(inputData, 12, 9) or bitnum(inputData, 4, 8) or
                bitnum(inputData, 62, 7) or bitnum(inputData, 54, 6) or bitnum(inputData, 46, 5) or bitnum(inputData, 38, 4) or
                bitnum(inputData, 30, 3) or bitnum(inputData, 22, 2) or bitnum(inputData, 14, 1) or bitnum(inputData, 6, 0)

        return s0 to s1
    }

    private fun inversePermutation(s0: Int, s1: Int): ByteArray {
        val data = ByteArray(8)
        data[3] = (
            bitnumIntr(s1, 7, 7) or bitnumIntr(s0, 7, 6) or bitnumIntr(s1, 15, 5) or
                bitnumIntr(s0, 15, 4) or bitnumIntr(s1, 23, 3) or bitnumIntr(s0, 23, 2) or
                bitnumIntr(s1, 31, 1) or bitnumIntr(s0, 31, 0)
            ).toByte()
        data[2] = (
            bitnumIntr(s1, 6, 7) or bitnumIntr(s0, 6, 6) or bitnumIntr(s1, 14, 5) or
                bitnumIntr(s0, 14, 4) or bitnumIntr(s1, 22, 3) or bitnumIntr(s0, 22, 2) or
                bitnumIntr(s1, 30, 1) or bitnumIntr(s0, 30, 0)
            ).toByte()
        data[1] = (
            bitnumIntr(s1, 5, 7) or bitnumIntr(s0, 5, 6) or bitnumIntr(s1, 13, 5) or
                bitnumIntr(s0, 13, 4) or bitnumIntr(s1, 21, 3) or bitnumIntr(s0, 21, 2) or
                bitnumIntr(s1, 29, 1) or bitnumIntr(s0, 29, 0)
            ).toByte()
        data[0] = (
            bitnumIntr(s1, 4, 7) or bitnumIntr(s0, 4, 6) or bitnumIntr(s1, 12, 5) or
                bitnumIntr(s0, 12, 4) or bitnumIntr(s1, 20, 3) or bitnumIntr(s0, 20, 2) or
                bitnumIntr(s1, 28, 1) or bitnumIntr(s0, 28, 0)
            ).toByte()
        data[7] = (
            bitnumIntr(s1, 3, 7) or bitnumIntr(s0, 3, 6) or bitnumIntr(s1, 11, 5) or
                bitnumIntr(s0, 11, 4) or bitnumIntr(s1, 19, 3) or bitnumIntr(s0, 19, 2) or
                bitnumIntr(s1, 27, 1) or bitnumIntr(s0, 27, 0)
            ).toByte()
        data[6] = (
            bitnumIntr(s1, 2, 7) or bitnumIntr(s0, 2, 6) or bitnumIntr(s1, 10, 5) or
                bitnumIntr(s0, 10, 4) or bitnumIntr(s1, 18, 3) or bitnumIntr(s0, 18, 2) or
                bitnumIntr(s1, 26, 1) or bitnumIntr(s0, 26, 0)
            ).toByte()
        data[5] = (
            bitnumIntr(s1, 1, 7) or bitnumIntr(s0, 1, 6) or bitnumIntr(s1, 9, 5) or
                bitnumIntr(s0, 9, 4) or bitnumIntr(s1, 17, 3) or bitnumIntr(s0, 17, 2) or
                bitnumIntr(s1, 25, 1) or bitnumIntr(s0, 25, 0)
            ).toByte()
        data[4] = (
            bitnumIntr(s1, 0, 7) or bitnumIntr(s0, 0, 6) or bitnumIntr(s1, 8, 5) or
                bitnumIntr(s0, 8, 4) or bitnumIntr(s1, 16, 3) or bitnumIntr(s0, 16, 2) or
                bitnumIntr(s1, 24, 1) or bitnumIntr(s0, 24, 0)
            ).toByte()
        return data
    }

    private fun f(state: Int, key: IntArray): Int {
        val t1 =
            bitnumIntl(state, 31, 0) or
                ((state and 0xf0000000.toInt()) ushr 1) or
                bitnumIntl(state, 4, 5) or
                bitnumIntl(state, 3, 6) or
                ((state and 0x0f000000) ushr 3) or
                bitnumIntl(state, 8, 11) or
                bitnumIntl(state, 7, 12) or
                ((state and 0x00f00000) ushr 5) or
                bitnumIntl(state, 12, 17) or
                bitnumIntl(state, 11, 18) or
                ((state and 0x000f0000) ushr 7) or
                bitnumIntl(state, 16, 23)

        val t2 =
            bitnumIntl(state, 15, 0) or
                ((state and 0x0000f000) shl 15) or
                bitnumIntl(state, 20, 5) or
                bitnumIntl(state, 19, 6) or
                ((state and 0x00000f00) shl 13) or
                bitnumIntl(state, 24, 11) or
                bitnumIntl(state, 23, 12) or
                ((state and 0x000000f0) shl 11) or
                bitnumIntl(state, 28, 17) or
                bitnumIntl(state, 27, 18) or
                ((state and 0x0000000f) shl 9) or
                bitnumIntl(state, 0, 23)

        val x0 = ((t1 ushr 24) and 0xff) xor key[0]
        val x1 = ((t1 ushr 16) and 0xff) xor key[1]
        val x2 = ((t1 ushr 8) and 0xff) xor key[2]
        val x3 = ((t2 ushr 24) and 0xff) xor key[3]
        val x4 = ((t2 ushr 16) and 0xff) xor key[4]
        val x5 = ((t2 ushr 8) and 0xff) xor key[5]

        val outputState =
            (SBOX[0][sboxBit(x0 ushr 2)] shl 28) or
                (SBOX[1][sboxBit(((x0 and 0x03) shl 4) or (x1 ushr 4))] shl 24) or
                (SBOX[2][sboxBit(((x1 and 0x0f) shl 2) or (x2 ushr 6))] shl 20) or
                (SBOX[3][sboxBit(x2 and 0x3f)] shl 16) or
                (SBOX[4][sboxBit(x3 ushr 2)] shl 12) or
                (SBOX[5][sboxBit(((x3 and 0x03) shl 4) or (x4 ushr 4))] shl 8) or
                (SBOX[6][sboxBit(((x4 and 0x0f) shl 2) or (x5 ushr 6))] shl 4) or
                SBOX[7][sboxBit(x5 and 0x3f)]

        return bitnumIntl(outputState, 15, 0) or bitnumIntl(outputState, 6, 1) or bitnumIntl(outputState, 19, 2) or
            bitnumIntl(outputState, 20, 3) or bitnumIntl(outputState, 28, 4) or bitnumIntl(outputState, 11, 5) or
            bitnumIntl(outputState, 27, 6) or bitnumIntl(outputState, 16, 7) or bitnumIntl(outputState, 0, 8) or
            bitnumIntl(outputState, 14, 9) or bitnumIntl(outputState, 22, 10) or bitnumIntl(outputState, 25, 11) or
            bitnumIntl(outputState, 4, 12) or bitnumIntl(outputState, 17, 13) or bitnumIntl(outputState, 30, 14) or
            bitnumIntl(outputState, 9, 15) or bitnumIntl(outputState, 1, 16) or bitnumIntl(outputState, 7, 17) or
            bitnumIntl(outputState, 23, 18) or bitnumIntl(outputState, 13, 19) or bitnumIntl(outputState, 31, 20) or
            bitnumIntl(outputState, 26, 21) or bitnumIntl(outputState, 2, 22) or bitnumIntl(outputState, 8, 23) or
            bitnumIntl(outputState, 18, 24) or bitnumIntl(outputState, 12, 25) or bitnumIntl(outputState, 29, 26) or
            bitnumIntl(outputState, 5, 27) or bitnumIntl(outputState, 21, 28) or bitnumIntl(outputState, 10, 29) or
            bitnumIntl(outputState, 3, 30) or bitnumIntl(outputState, 24, 31)
    }

    private fun crypt(inputData: ByteArray, key: Array<IntArray>): ByteArray {
        var (s0, s1) = initialPermutation(inputData)
        for (idx in 0 until 15) {
            val previousS1 = s1
            s1 = f(s1, key[idx]) xor s0
            s0 = previousS1
        }
        s0 = f(s1, key[15]) xor s0
        return inversePermutation(s0, s1)
    }

    private fun keySchedule(key: ByteArray, mode: Int): Array<IntArray> {
        val schedule = Array(16) { IntArray(6) }

        var c = 0
        for (i in 0 until 28) {
            c = c or bitnum(key, KEY_PERM_C[i], 31 - i)
        }
        var d = 0
        for (i in 0 until 28) {
            d = d or bitnum(key, KEY_PERM_D[i], 31 - i)
        }

        for (i in 0 until 16) {
            val shift = KEY_RND_SHIFT[i]
            c = ((c shl shift) or (c ushr (28 - shift))) and 0xfffffff0.toInt()
            d = ((d shl shift) or (d ushr (28 - shift))) and 0xfffffff0.toInt()

            val togen = if (mode == 0) 15 - i else i
            for (j in 0 until 6) {
                schedule[togen][j] = 0
            }
            for (j in 0 until 24) {
                schedule[togen][j / 8] = schedule[togen][j / 8] or bitnumIntr(c, KEY_COMPRESSION[j], 7 - (j % 8))
            }
            for (j in 24 until 48) {
                // Intentionally matches qrcDecrypt.ts exact offset (- 27)
                schedule[togen][j / 8] = schedule[togen][j / 8] or bitnumIntr(d, KEY_COMPRESSION[j] - 27, 7 - (j % 8))
            }
        }
        return schedule
    }

    internal fun tripleDesKeySetup(key: ByteArray, mode: Int): Array<Array<IntArray>> {
        val key0 = key.copyOfRange(0, 8)
        val key8 = key.copyOfRange(8, 16)
        val key16 = key.copyOfRange(16, 24)
        return if (mode == 1) {
            arrayOf(
                keySchedule(key0, 1),
                keySchedule(key8, 0),
                keySchedule(key16, 1),
            )
        } else {
            arrayOf(
                keySchedule(key16, 0),
                keySchedule(key8, 1),
                keySchedule(key0, 0),
            )
        }
    }

    internal fun tripleDesCrypt(data: ByteArray, keySchedule: Array<Array<IntArray>>): ByteArray {
        var temp = data
        for (i in 0 until 3) {
            temp = crypt(temp, keySchedule[i])
        }
        return temp
    }

    /**
     * Decrypts a hex-encoded QQ Music QRC lyric blob into UTF-8 XML/QRC text.
     */
    fun decryptQrcHex(hex: String): String {
        val cleaned = hex.filterNot { it.isWhitespace() }
        if (cleaned.isEmpty()) {
            throw IllegalArgumentException("No data to decrypt")
        }
        if (cleaned.length % 2 != 0) {
            throw IllegalArgumentException("Invalid hex length: ${cleaned.length}")
        }
        val encryptedBytes = ByteArray(cleaned.length / 2) { idx ->
            val hi = Character.digit(cleaned[idx * 2], 16)
            val lo = Character.digit(cleaned[idx * 2 + 1], 16)
            if (hi < 0 || lo < 0) {
                throw IllegalArgumentException("Invalid hex character at offset ${idx * 2}")
            }
            ((hi shl 4) or lo).toByte()
        }

        val schedule = tripleDesKeySetup(QRC_KEY_BYTES, 0)
        val decryptedBytes = ByteArray(encryptedBytes.size)
        var offset = 0
        while (offset < encryptedBytes.size) {
            val end = min(offset + 8, encryptedBytes.size)
            val blockLen = end - offset
            val block = ByteArray(8)
            System.arraycopy(encryptedBytes, offset, block, 0, blockLen)
            val decryptedBlock = tripleDesCrypt(block, schedule)
            System.arraycopy(decryptedBlock, 0, decryptedBytes, offset, blockLen)
            offset += 8
        }

        val inflated = decompressWithFallback(decryptedBytes)
        return String(inflated, Charsets.UTF_8)
    }

    private fun decompressWithFallback(bytes: ByteArray): ByteArray {
        var zlibError: Exception? = null
        try {
            val out = inflate(bytes, nowrap = false)
            if (out.isNotEmpty()) return out
        } catch (e: Exception) {
            zlibError = e
        }
        try {
            return inflate(bytes, nowrap = true)
        } catch (rawError: Exception) {
            throw IllegalStateException("Failed to decompress QRC payload", zlibError ?: rawError)
        }
    }

    private fun inflate(bytes: ByteArray, nowrap: Boolean): ByteArray {
        val inflater = Inflater(nowrap)
        return try {
            inflater.setInput(bytes)
            val out = ByteArrayOutputStream(max(256, bytes.size * 2))
            val buffer = ByteArray(4096)
            while (!inflater.finished()) {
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
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    /**
     * Extracts the `LyricContent="..."` attribute from QQ `<QrcInfos>` XML wrappers
     * and unescapes XML entities. Returns [raw] unchanged when not XML-wrapped.
     */
    fun extractQrcLyricContent(raw: String): String {
        if (raw.isBlank()) return ""
        val match = QRC_XML_DOUBLE_QUOTED.find(raw) ?: QRC_XML_SINGLE_QUOTED.find(raw)
        return if (match != null) {
            unescapeXmlEntities(match.groupValues[1])
        } else {
            raw
        }
    }

    private fun unescapeXmlEntities(input: String): String {
        return XML_ENTITY_REGEX.replace(input) { m ->
            val entity = m.groupValues[1]
            when {
                entity == "quot" -> "\""
                entity == "apos" -> "'"
                entity == "amp" -> "&"
                entity == "lt" -> "<"
                entity == "gt" -> ">"
                entity.startsWith("#x", ignoreCase = true) -> {
                    val code = entity.substring(2).toIntOrNull(16)
                    if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else m.value
                }
                entity.startsWith("#") -> {
                    val code = entity.substring(1).toIntOrNull(10)
                    if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else m.value
                }
                else -> m.value
            }
        }
    }

    /**
     * Parses QRC word-by-word lyrics (or plain LRC fallback) and merges optional
     * translation and romanization lines by closest start timestamp within 850ms.
     */
    fun parseQrcToLyricLines(
        qrcRaw: String,
        transLrc: String = "",
        romaRaw: String = "",
        durationMs: Long = 240_000L,
    ): List<LyricLine> {
        val content = extractQrcLyricContent(qrcRaw)
        if (content.isBlank()) return emptyList()

        val qrcLines = parseQrcLinesOnly(content, durationMs)
        val baseLines = if (qrcLines.isNotEmpty()) {
            qrcLines
        } else {
            LyricParser.parse(content, durationMs = durationMs)
        }
        if (baseLines.isEmpty()) return emptyList()

        val transEntries = parseAuxiliaryEntries(extractQrcLyricContent(transLrc))
        val romaEntries = parseAuxiliaryEntries(extractQrcLyricContent(romaRaw))
        if (transEntries.isEmpty() && romaEntries.isEmpty()) return baseLines

        return baseLines.map { line ->
            val matchedTrans = line.translation ?: findClosestAuxiliary(transEntries, line.startMs)
            val matchedRoma = line.phonetic ?: findClosestAuxiliary(romaEntries, line.startMs)
            line.copy(
                translation = matchedTrans,
                phonetic = matchedRoma,
            )
        }
    }

    /**
     * Returns true when the decrypted/extracted lyric text actually contains QRC word timestamps.
     */
    fun hasWordByWordTimings(raw: String): Boolean {
        val content = extractQrcLyricContent(raw)
        return content.lineSequence().any { line ->
            val m = QRC_LINE_REGEX.matchEntire(line.trim()) ?: return@any false
            QRC_WORD_REGEX.containsMatchIn(m.groupValues[3])
        }
    }

    private fun parseQrcLinesOnly(content: String, durationMs: Long): List<LyricLine> {
        val offsetTagMs = LyricParser.extractOffsetTagMs(content)
        val rawLines = mutableListOf<LyricLine>()
        content.lineSequence().forEach { lineRaw ->
            val trimmed = lineRaw.trim()
            if (trimmed.isEmpty() || META_TAG_REGEX.containsMatchIn(trimmed)) return@forEach
            val match = QRC_LINE_REGEX.matchEntire(trimmed) ?: return@forEach
            val rawLineStart = match.groupValues[1].toLongOrNull() ?: return@forEach
            val lineStart = (rawLineStart - offsetTagMs).coerceAtLeast(0L)
            val lineDur = match.groupValues[2].toLongOrNull() ?: 4000L
            val body = match.groupValues[3]
            if (body.isBlank()) return@forEach

            val syllables = mutableListOf<LyricSyllable>()
            val textBuilder = StringBuilder()
            val wordMatches = QRC_WORD_REGEX.findAll(body).toList()
            for (wm in wordMatches) {
                val wordText = wm.groupValues[1]
                val rawWStart = wm.groupValues[2].toLongOrNull() ?: continue
                val wStart = (rawWStart - offsetTagMs).coerceAtLeast(0L)
                val wDur = wm.groupValues[3].toLongOrNull() ?: 0L
                if (wordText.isEmpty()) continue
                textBuilder.append(wordText)
                syllables.add(
                    LyricSyllable(
                        text = wordText,
                        startMs = wStart,
                        endMs = wStart + max(40L, wDur),
                    )
                )
            }

            val fullText = if (wordMatches.isNotEmpty()) {
                textBuilder.toString().trim()
            } else {
                body.replace(QRC_WORD_STRIP_REGEX, "").trim()
            }
            if (fullText.isEmpty()) return@forEach

            val (leadText, backing) = splitBackingVocal(fullText)
            val lineEnd = lineStart + max(200L, lineDur)
            val isSynth = syllables.isEmpty()
            val finalSyllables = if (syllables.isNotEmpty()) {
                syllables
            } else {
                LyricParser.synthesizeSyllables(leadText, lineStart, lineEnd)
            }

            rawLines.add(
                LyricLine(
                    index = rawLines.size,
                    startMs = lineStart,
                    endMs = lineEnd,
                    text = leadText,
                    syllables = finalSyllables,
                    backingText = backing,
                    isSyntheticSyllables = isSynth,
                )
            )
        }

        if (rawLines.isEmpty()) return emptyList()
        val sorted = rawLines.sortedBy { it.startMs }
        return sorted.mapIndexed { idx, line ->
            val nextStart = sorted.getOrNull(idx + 1)?.startMs
            val safeEnd = when {
                line.endMs > line.startMs + 200L -> {
                    if (nextStart != null && nextStart > line.startMs + 300L) min(line.endMs, nextStart) else line.endMs
                }
                nextStart != null -> max(line.startMs + 500L, nextStart)
                durationMs > line.startMs + 500L -> durationMs
                else -> line.startMs + 4000L
            }
            line.copy(index = idx, endMs = safeEnd)
        }
    }

    private fun parseAuxiliaryEntries(raw: String): List<Pair<Long, String>> {
        if (raw.isBlank()) return emptyList()
        val offsetTagMs = LyricParser.extractOffsetTagMs(raw)
        val entries = mutableListOf<Pair<Long, String>>()
        raw.lineSequence().forEach { lineRaw ->
            val trimmed = lineRaw.trim()
            if (trimmed.isEmpty() || META_TAG_REGEX.containsMatchIn(trimmed)) return@forEach

            val qrcMatch = QRC_LINE_REGEX.matchEntire(trimmed)
            if (qrcMatch != null) {
                val rawStart = qrcMatch.groupValues[1].toLongOrNull() ?: return@forEach
                val startMs = (rawStart - offsetTagMs).coerceAtLeast(0L)
                val body = qrcMatch.groupValues[3]
                val cleanText = body.replace(QRC_WORD_STRIP_REGEX, "").trim()
                if (cleanText.isNotEmpty() && cleanText != "//") {
                    entries.add(startMs to cleanText)
                }
                return@forEach
            }

            val lrcMatch = LRC_LINE_REGEX.matchEntire(trimmed)
            if (lrcMatch != null) {
                val startMs = (lrcToMs(lrcMatch.groupValues[1], lrcMatch.groupValues[2], lrcMatch.groupValues[3]) - offsetTagMs).coerceAtLeast(0L)
                val cleanText = lrcMatch.groupValues[4].trim()
                if (cleanText.isNotEmpty() && cleanText != "//") {
                    entries.add(startMs to cleanText)
                }
            }
        }
        return entries
    }

    private fun findClosestAuxiliary(entries: List<Pair<Long, String>>, targetStartMs: Long): String? {
        var bestText: String? = null
        var bestDiff = Long.MAX_VALUE
        for ((ts, text) in entries) {
            val diff = abs(ts - targetStartMs)
            if (diff <= AUX_MATCH_TOLERANCE_MS && diff < bestDiff) {
                bestDiff = diff
                bestText = text
            }
        }
        return bestText
    }

    private fun lrcToMs(minStr: String, secStr: String, fracStr: String): Long {
        val m = minStr.toLongOrNull() ?: 0L
        val s = secStr.toLongOrNull() ?: 0L
        val ms = when (fracStr.length) {
            0 -> 0L
            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            else -> fracStr.take(3).toLongOrNull() ?: 0L
        }
        return m * 60_000L + s * 1_000L + ms
    }

    private fun splitBackingVocal(text: String): Pair<String, String?> {
        val m = PAREN_BACKING_REGEX.matchEntire(text) ?: return text to null
        val lead = m.groupValues[1].trim()
        val bg = m.groupValues[2].trim()
        return if (lead.isNotEmpty() && bg.isNotEmpty()) lead to bg else text to null
    }
}
