package com.example.foliaspatial.p7f3a9c12.sources

import java.security.MessageDigest

/**
 * Shared cryptographic hash and hex-encoding utilities for standalone music source clients
 * and cache key generators. Pure JVM with zero Android dependencies.
 */
object FoliaHashUtils {
    private val HEX_LOWER = "0123456789abcdef".toCharArray()
    private val HEX_UPPER = "0123456789ABCDEF".toCharArray()

    /**
     * Returns the 32-character lowercase hexadecimal MD5 digest of UTF-8 [input].
     */
    fun md5Hex(input: String): String = digestHex("MD5", input)

    /**
     * Returns the 40-character lowercase hexadecimal SHA-1 digest of UTF-8 [input].
     */
    fun sha1Hex(input: String): String = digestHex("SHA-1", input)

    /**
     * Returns the 64-character lowercase hexadecimal SHA-256 digest of UTF-8 [input].
     */
    fun sha256Hex(input: String): String = digestHex("SHA-256", input)

    /**
     * Computes a lowercase hexadecimal digest of UTF-8 [input] using JCA [algorithm].
     */
    fun digestHex(algorithm: String, input: String): String {
        val bytes = MessageDigest.getInstance(algorithm).digest(input.toByteArray(Charsets.UTF_8))
        return bytesToHexLower(bytes)
    }

    /**
     * Encodes [bytes] as a lowercase hexadecimal string without intermediate format allocations.
     */
    fun bytesToHexLower(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_LOWER[v ushr 4]
            out[i * 2 + 1] = HEX_LOWER[v and 0x0F]
        }
        return String(out)
    }

    /**
     * Encodes [bytes] as an uppercase hexadecimal string without intermediate format allocations.
     */
    fun bytesToHexUpper(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_UPPER[v ushr 4]
            out[i * 2 + 1] = HEX_UPPER[v and 0x0F]
        }
        return String(out)
    }
}

/**
 * Shared cookie parsing, lookup, merging, and RFC 6265 header formatting helpers
 * used across standalone music source clients. Pure JVM with zero Android dependencies.
 */
object FoliaCookieUtils {

    /**
     * Normalizes raw pasted cookie text by collapsing CR/LF line breaks into `; `
     * separators and stripping an optional leading `Cookie:` header prefix.
     */
    fun normalizeCookieHeader(raw: String): String {
        val collapsed = raw.replace("\r", " ").replace("\n", "; ").trim()
        return if (collapsed.startsWith("cookie:", ignoreCase = true)) {
            collapsed.substring(7).trim()
        } else {
            collapsed
        }
    }

    /**
     * Parses a semicolon-delimited `Cookie` header (or multi-line pasted cookie text)
     * into an insertion-ordered map of `name -> value`.
     *
     * @param ignoreDeleted When true, omits entries whose value equals `"deleted"` (case-insensitive).
     */
    fun parseCookieMap(
        rawCookie: String,
        ignoreDeleted: Boolean = false,
    ): LinkedHashMap<String, String> {
        val result = LinkedHashMap<String, String>()
        if (rawCookie.isBlank()) return result
        val normalized = normalizeCookieHeader(rawCookie)
        for (segment in normalized.split(';')) {
            val trimmed = segment.trim()
            if (trimmed.isEmpty()) continue
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) continue
            val key = trimmed.substring(0, eqIdx).trim()
            val value = trimmed.substring(eqIdx + 1).trim()
            if (key.isEmpty() || value.isEmpty()) continue
            if (ignoreDeleted && value.equals("deleted", ignoreCase = true)) continue
            result[key] = value
        }
        return result
    }

    /**
     * Extracts `name=value` pairs from HTTP `Set-Cookie` response headers,
     * discarding cookie attributes (`Path`, `Domain`, `HttpOnly`, `Expires`, etc.).
     */
    fun parseSetCookieHeaders(
        headers: List<String>,
        ignoreDeleted: Boolean = false,
    ): LinkedHashMap<String, String> {
        val result = LinkedHashMap<String, String>()
        for (header in headers) {
            val firstPair = header.substringBefore(';').trim()
            val eqIdx = firstPair.indexOf('=')
            if (eqIdx <= 0) continue
            val key = firstPair.substring(0, eqIdx).trim()
            val value = firstPair.substring(eqIdx + 1).trim()
            if (key.isEmpty() || value.isEmpty()) continue
            if (ignoreDeleted && value.equals("deleted", ignoreCase = true)) continue
            result[key] = value
        }
        return result
    }

    /**
     * Looks up a cookie value by [name] in a parsed cookie map, preferring an exact
     * key match and optionally falling back to a case-insensitive match.
     */
    fun extractCookieValue(
        cookies: Map<String, String>,
        name: String,
        ignoreCase: Boolean = true,
    ): String? {
        if (name.isEmpty() || cookies.isEmpty()) return null
        cookies[name]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        if (!ignoreCase) return null
        return cookies.entries
            .firstOrNull { it.key.equals(name, ignoreCase = true) }
            ?.value
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    /**
     * Extracts a cookie value directly from a raw `Cookie` header string.
     */
    fun extractCookieValue(
        rawCookie: String,
        name: String,
        ignoreCase: Boolean = true,
    ): String? {
        if (rawCookie.isBlank() || name.isBlank()) return null
        return extractCookieValue(parseCookieMap(rawCookie), name, ignoreCase = ignoreCase)
    }

    /**
     * Formats a cookie map as an RFC 6265 `Cookie` header string (`k1=v1; k2=v2`).
     */
    fun formatCookieHeader(cookies: Map<String, String>): String =
        cookies.entries
            .filter { (k, v) -> k.isNotBlank() && v.isNotBlank() }
            .joinToString("; ") { (k, v) -> "${k.trim()}=${v.trim()}" }

    /**
     * Merges [updates] on top of an [existing] cookie header string and returns the
     * formatted `Cookie` header.
     */
    fun mergeCookies(
        existing: String,
        updates: Map<String, String>,
        ignoreDeleted: Boolean = false,
    ): String {
        val merged = parseCookieMap(existing, ignoreDeleted = ignoreDeleted)
        for ((k, v) in updates) {
            val cleanK = k.trim()
            val cleanV = v.trim()
            if (cleanK.isNotEmpty() && cleanV.isNotEmpty() &&
                !(ignoreDeleted && cleanV.equals("deleted", ignoreCase = true))
            ) {
                merged[cleanK] = cleanV
            }
        }
        return formatCookieHeader(merged)
    }
}
