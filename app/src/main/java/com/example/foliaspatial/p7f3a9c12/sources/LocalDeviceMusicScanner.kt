package com.example.foliaspatial.p7f3a9c12.sources

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Environment
import com.example.foliaspatial.p7f3a9c12.audio.DemoCoverArtGenerator
import com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.security.MessageDigest

/**
 * Scans headset local audio directories (app-external Music/FoliaSpace + legacy Music/FoliaSpatial + shared Music):
 * - Extracts embedded ID3/FLAC cover artwork, or discovers sidecar `<basename>.(jpg|png|webp)` / folder cover art
 *   (falling back to cached online covers and leaving `coverUrl = null` so online cover matching can run cleanly).
 * - Pairs same-name sidecar lyrics (case-insensitive: .ttml, .krc, .yrc, .qrc, .lrc, .vtt) with BOM + GB18030 auto-decoding
 *   and both binary `krc1` and plain KRC text support.
 * - Parses `Artist - Title` filenames cleanly whenever ID3 tags are missing or `<unknown>`.
 */
object LocalDeviceMusicScanner {

    private val audioExtensions = setOf("mp3", "flac", "wav", "m4a", "ogg", "aac")
    private val lyricExtensions = listOf("ttml", "krc", "yrc", "qrc", "lrc", "vtt")
    private val coverExtensions = listOf("jpg", "jpeg", "png", "webp")
    private val folderCoverNames = listOf("cover", "folder", "front")
    private val leadingTrackNumberRegex = Regex("^\\d{1,3}\\s*[-._、]\\s*")
    private val artistTitleSeparatorRegex = Regex("\\s+[-—–]\\s+")
    private val gb18030Charset: Charset = Charset.forName("GB18030")

    fun getPrimaryLocalDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "FoliaSpace").apply { mkdirs() }
    }

    private fun getLegacyLocalDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "FoliaSpatial")
    }

    fun shortHash(input: String): String =
        MessageDigest.getInstance("MD5")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(16)

    fun onlineCoverCacheFile(context: Context, audioPath: String): File =
        File(DemoCoverArtGenerator.ensureCoversDir(context), "local_online_${shortHash(audioPath)}.jpg")

    /**
     * Parses bare local filenames such as `"01. 周杰伦 - 晴天"` or `"宇多田光 - First Love"` into `(artist, title)`.
     * Returns `("" to cleanedTitle)` when no separator is present.
     */
    fun parseFilenameArtistTitle(baseName: String): Pair<String, String> {
        val cleaned = baseName
            .replace('_', ' ')
            .trim()
            .replace(leadingTrackNumberRegex, "")
            .trim()
        if (cleaned.isEmpty()) return "" to ""
        val match = artistTitleSeparatorRegex.find(cleaned) ?: return "" to cleaned
        val left = cleaned.substring(0, match.range.first).trim()
        val right = cleaned.substring(match.range.last + 1).trim()
        return if (left.isNotEmpty() && right.isNotEmpty()) {
            left to right
        } else {
            "" to cleaned
        }
    }

    /**
     * Decodes sidecar lyric bytes robustly across binary `krc1`, plain KRC text,
     * UTF-16LE/BE BOM, UTF-8 BOM, UTF-8, and Chinese GB18030/GBK.
     */
    fun decodeLyricBytes(bytes: ByteArray, ext: String): String? {
        if (bytes.isEmpty()) return null
        if (ext.equals("krc", ignoreCase = true)) {
            val decrypted = runCatching { KrcDecryptor.decodeKrcBytes(bytes) }.getOrNull()
            if (!decrypted.isNullOrBlank()) return decrypted.removePrefix("\uFEFF")
        }

        val text = when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> {
                String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            }
            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() -> {
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            }
            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() -> {
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            }
            else -> {
                val utf8 = String(bytes, Charsets.UTF_8)
                if (utf8.contains('\uFFFD')) {
                    String(bytes, gb18030Charset)
                } else {
                    utf8
                }
            }
        }
        return text.removePrefix("\uFEFF").takeIf { it.isNotBlank() }
    }

    private fun isUnknownMeta(value: String?): Boolean {
        val t = value?.trim().orEmpty()
        return t.isEmpty() ||
            t.equals("<unknown>", ignoreCase = true) ||
            t.equals("unknown", ignoreCase = true)
    }

    private fun findSidecarCoverFile(parentDir: File?, baseName: String): File? {
        val siblings = parentDir?.listFiles()?.filter { it.isFile && it.canRead() }.orEmpty()
        if (siblings.isEmpty()) return null
        val lowerMap = siblings.associateBy { it.name.lowercase() }
        val baseLower = baseName.lowercase()
        for (ext in coverExtensions) {
            lowerMap["$baseLower.$ext"]?.let { return it }
        }
        for (name in folderCoverNames) {
            for (ext in coverExtensions) {
                lowerMap["$name.$ext"]?.let { return it }
            }
        }
        return null
    }

    private fun findSidecarLyricFile(parentDir: File?, baseName: String): Pair<File, String>? {
        val siblings = parentDir?.listFiles()?.filter { it.isFile && it.canRead() }.orEmpty()
        if (siblings.isEmpty()) return null
        val lowerMap = siblings.associateBy { it.name.lowercase() }
        val baseLower = baseName.lowercase()
        for (ext in lyricExtensions) {
            lowerMap["$baseLower.$ext"]?.let { return it to ext }
        }
        return null
    }

    suspend fun scan(context: Context): List<TrackItem> = withContext(Dispatchers.IO) {
        @Suppress("DEPRECATION")
        val legacyMusicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        val dirs = listOfNotNull(
            getPrimaryLocalDir(context),
            getLegacyLocalDir(context).takeIf { it.exists() },
            legacyMusicDir,
        ).distinctBy { it.absolutePath }

        val coversDir = DemoCoverArtGenerator.ensureCoversDir(context)
        val discovered = mutableListOf<TrackItem>()
        val seen = mutableSetOf<String>()

        for (dir in dirs) {
            if (!dir.exists() || !dir.canRead()) continue
            val files = dir.walkTopDown().maxDepth(3).filter {
                it.isFile && it.extension.lowercase() in audioExtensions
            }.toList()

            for (file in files) {
                if (!seen.add(file.absolutePath)) continue
                val baseName = file.nameWithoutExtension
                var sidecarText: String? = null
                var sidecarFmt: String? = null
                findSidecarLyricFile(file.parentFile, baseName)?.let { (lyricFile, ext) ->
                    sidecarText = runCatching { decodeLyricBytes(lyricFile.readBytes(), ext) }.getOrNull()
                    if (!sidecarText.isNullOrBlank()) {
                        sidecarFmt = ext.uppercase()
                    }
                }

                val (fnArtist, fnTitle) = parseFilenameArtistTitle(baseName)
                var title = fnTitle.ifBlank { baseName.replace('_', ' ') }
                var artist = fnArtist.ifBlank { "本地音乐" }
                var album = file.parentFile?.name ?: dir.name
                var durationMs = 0L
                var resolvedCoverUrl: String? = null

                runCatching {
                    MediaMetadataRetriever().use { mmr ->
                        mmr.setDataSource(file.absolutePath)
                        mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                            ?.takeIf { !isUnknownMeta(it) }
                            ?.let { title = it.trim() }
                        mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                            ?.takeIf { !isUnknownMeta(it) }
                            ?.let { artist = it.trim() }
                        mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                            ?.takeIf { !isUnknownMeta(it) }
                            ?.let { album = it.trim() }
                        durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        val artBytes = mmr.embeddedPicture
                        if (artBytes != null && artBytes.size > 128) {
                            val ext = if (artBytes.size > 4 && artBytes[0] == 0x89.toByte() && artBytes[1] == 0x50.toByte()) "png" else "jpg"
                            val fileName = "local_${shortHash(file.absolutePath)}.$ext"
                            val outFile = File(coversDir, fileName)
                            if (!outFile.exists() || outFile.length() != artBytes.size.toLong()) {
                                outFile.writeBytes(artBytes)
                            }
                            resolvedCoverUrl = "https://appassets.androidplatform.net/covers/$fileName"
                        }
                    }
                }

                // Fallback 1: sidecar `<basename>.(jpg|jpeg|png|webp)` or folder `cover/folder/front`
                if (resolvedCoverUrl == null) {
                    findSidecarCoverFile(file.parentFile, baseName)?.let { sidecarCover ->
                        runCatching {
                            val ext = sidecarCover.extension.lowercase().ifBlank { "jpg" }
                            val fileName = "local_sidecar_${shortHash(file.absolutePath)}.$ext"
                            val outFile = File(coversDir, fileName)
                            if (!outFile.exists() || outFile.length() != sidecarCover.length()) {
                                sidecarCover.copyTo(outFile, overwrite = true)
                            }
                            resolvedCoverUrl = "https://appassets.androidplatform.net/covers/$fileName"
                        }
                    }
                }

                // Fallback 2: previously matched online cover cached offline
                if (resolvedCoverUrl == null) {
                    val onlineCached = onlineCoverCacheFile(context, file.absolutePath)
                    if (onlineCached.exists() && onlineCached.length() > 128L) {
                        resolvedCoverUrl = "https://appassets.androidplatform.net/covers/${onlineCached.name}"
                    }
                }

                discovered.add(
                    TrackItem(
                        id = "local:${file.absolutePath.hashCode()}",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = if (durationMs > 0L) durationMs else 36_000L,
                        sourceType = MusicSourceType.LOCAL_DEVICE,
                        sourceRef = file.absolutePath,
                        providerLabel = sidecarFmt ?: file.extension.uppercase(),
                        audioPath = file.absolutePath,
                        coverUrl = resolvedCoverUrl,
                        rawLyrics = sidecarText,
                        lyricFormatHint = sidecarFmt,
                        paletteHint = ThemePaletteId.EMERALD,
                    )
                )
            }
        }
        discovered
    }
}
