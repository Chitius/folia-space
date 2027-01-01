package com.example.foliaspatial.p7f3a9c12.player

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.model.BackupImportSummary
import com.example.foliaspatial.p7f3a9c12.model.BoundLyricRecord
import com.example.foliaspatial.p7f3a9c12.model.CustomUserPlaylist
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

data class QueueSessionSnapshot(
    val queue: List<TrackItem>,
    val currentTrack: TrackItem?,
    val positionMs: Long,
)

/**
 * Pure-JVM unit-testable local persistence for user favorites, pinned Bravais tiles,
 * recent playback history, custom cross-source playlists, per-track lyric timeline offsets,
 * per-track bound custom lyrics, per-track song notes, JSON backup/restore, and last playback queue session.
 */
class UserLibraryPersistence(
    private val storageDir: File,
    private val asyncDiskWrites: Boolean = false,
) {
    private val diskWriter: ExecutorService? = if (asyncDiskWrites) {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "FoliaLibraryDiskWriter").apply { isDaemon = true }
        }
    } else {
        null
    }

    private val likedTracks = mutableListOf<TrackItem>()
    private val pinnedTiles = mutableListOf<PlaylistTile>()
    private val recentTracks = mutableListOf<TrackItem>()
    private val customPlaylists = mutableListOf<CustomUserPlaylist>()
    private val lyricOffsetsMs = LinkedHashMap<String, Long>()
    private val boundLyrics = LinkedHashMap<String, BoundLyricRecord>()
    private val songNotes = LinkedHashMap<String, SongNoteRecord>()
    private var nextPlaylistColorCursor = 0

    private val libraryFile: File
        get() = File(storageDir, LIBRARY_FILE_NAME)

    private val queueFile: File
        get() = File(storageDir, QUEUE_FILE_NAME)

    private val boundLyricsFile: File
        get() = File(storageDir, BOUND_LYRICS_FILE_NAME)

    init {
        runCatching { storageDir.mkdirs() }
        loadLibraryFromDisk()
        loadBoundLyricsFromDisk()
    }

    @Synchronized
    fun getLikedTracks(): List<TrackItem> = likedTracks.toList()

    @Synchronized
    fun getLikedTrackIds(): Set<String> =
        likedTracks.mapTo(LinkedHashSet()) { it.id }

    @Synchronized
    fun isTrackLiked(trackId: String): Boolean =
        likedTracks.any { it.id == trackId }

    @Synchronized
    fun toggleLike(track: TrackItem): Boolean {
        val existed = likedTracks.removeAll { it.id == track.id }
        if (existed) {
            persistLibraryToDisk()
            return false
        }
        likedTracks.add(0, sanitizeTrack(track))
        if (likedTracks.size > MAX_LIKED_TRACKS) {
            likedTracks.subList(MAX_LIKED_TRACKS, likedTracks.size).clear()
        }
        persistLibraryToDisk()
        return true
    }

    @Synchronized
    fun getPinnedTiles(): List<PlaylistTile> = pinnedTiles.toList()

    @Synchronized
    fun isTilePinned(tileId: String): Boolean =
        pinnedTiles.any { it.id == tileId }

    @Synchronized
    fun togglePinTile(tile: PlaylistTile): Boolean {
        val existed = pinnedTiles.removeAll { it.id == tile.id }
        if (existed) {
            persistLibraryToDisk()
            return false
        }
        val cappedTile = tile.copy(
            preloadedTracks = tile.preloadedTracks
                .take(MAX_PINNED_TILE_TRACKS)
                .map(::sanitizeTrack),
        )
        pinnedTiles.add(0, cappedTile)
        if (pinnedTiles.size > MAX_PINNED_TILES) {
            pinnedTiles.subList(MAX_PINNED_TILES, pinnedTiles.size).clear()
        }
        persistLibraryToDisk()
        return true
    }

    @Synchronized
    fun getRecentTracks(): List<TrackItem> = recentTracks.toList()

    @Synchronized
    fun recordTrackPlayed(track: TrackItem) {
        recentTracks.removeAll { it.id == track.id }
        recentTracks.add(0, sanitizeTrack(track))
        if (recentTracks.size > MAX_RECENT_TRACKS) {
            recentTracks.subList(MAX_RECENT_TRACKS, recentTracks.size).clear()
        }
        persistLibraryToDisk()
    }

    @Synchronized
    fun clearSourceData(source: MusicSourceType) {
        recentTracks.removeAll { it.sourceType == source }
        persistLibraryToDisk()
    }

    @Synchronized
    fun getTrackLyricOffsetMs(trackId: String): Long {
        if (trackId.isBlank()) return 0L
        return lyricOffsetsMs[trackId]?.coerceIn(MIN_LYRIC_OFFSET_MS, MAX_LYRIC_OFFSET_MS) ?: 0L
    }

    @Synchronized
    fun setTrackLyricOffsetMs(trackId: String, offsetMs: Long) {
        if (trackId.isBlank()) return
        if (offsetMs == 0L) {
            lyricOffsetsMs.remove(trackId)
        } else {
            val clamped = offsetMs.coerceIn(MIN_LYRIC_OFFSET_MS, MAX_LYRIC_OFFSET_MS)
            lyricOffsetsMs.remove(trackId)
            lyricOffsetsMs[trackId] = clamped
            while (lyricOffsetsMs.size > MAX_LYRIC_OFFSETS) {
                val eldestKey = lyricOffsetsMs.keys.firstOrNull() ?: break
                lyricOffsetsMs.remove(eldestKey)
            }
        }
        persistLibraryToDisk()
    }

    // --- Per-Track Bound Custom Lyrics (`folia_space_bound_lyrics.json`) ---

    @Synchronized
    fun getBoundLyric(trackId: String): BoundLyricRecord? {
        if (trackId.isBlank()) return null
        return boundLyrics[trackId]
    }

    @Synchronized
    fun getAllBoundLyrics(): List<BoundLyricRecord> =
        boundLyrics.values.toList()

    @Synchronized
    fun setBoundLyric(record: BoundLyricRecord) {
        val cleanTrackId = record.trackId.trim()
        if (cleanTrackId.isEmpty() || record.rawLyrics.isBlank()) return
        val sanitized = record.copy(
            trackId = cleanTrackId,
            rawLyrics = record.rawLyrics.take(MAX_BOUND_LYRIC_CHARS),
        )
        boundLyrics.remove(cleanTrackId)
        boundLyrics[cleanTrackId] = sanitized
        while (boundLyrics.size > MAX_BOUND_LYRICS) {
            val eldestKey = boundLyrics.keys.firstOrNull() ?: break
            boundLyrics.remove(eldestKey)
        }
        persistBoundLyricsToDisk()
    }

    @Synchronized
    fun clearBoundLyric(trackId: String): Boolean {
        if (trackId.isBlank()) return false
        val removed = boundLyrics.remove(trackId) != null
        if (removed) {
            persistBoundLyricsToDisk()
        }
        return removed
    }

    // --- Per-Track Song Notes (`songNotes` in `folia_space_library.json`) ---

    @Synchronized
    fun getSongNote(trackId: String): SongNoteRecord? {
        val cleanTrackId = trackId.trim()
        if (cleanTrackId.isEmpty()) return null
        return songNotes[cleanTrackId]
    }

    @Synchronized
    fun getAllSongNotesMap(): Map<String, SongNoteRecord> =
        LinkedHashMap(songNotes)

    @Synchronized
    fun setSongNote(record: SongNoteRecord) {
        val cleanTrackId = record.trackId.trim()
        if (cleanTrackId.isEmpty()) return
        val cleanNote = record.note.trim().take(MAX_SONG_NOTE_CHARS)
        if (cleanNote.isEmpty()) {
            if (songNotes.remove(cleanTrackId) != null) {
                persistLibraryToDisk()
            }
            return
        }
        val sanitized = record.copy(
            trackId = cleanTrackId,
            note = cleanNote,
            tags = sanitizeTags(record.tags),
        )
        songNotes.remove(cleanTrackId)
        songNotes[cleanTrackId] = sanitized
        while (songNotes.size > MAX_SONG_NOTES) {
            val eldestKey = songNotes.keys.firstOrNull() ?: break
            songNotes.remove(eldestKey)
        }
        persistLibraryToDisk()
    }

    @Synchronized
    fun deleteSongNote(trackId: String): Boolean {
        val cleanTrackId = trackId.trim()
        if (cleanTrackId.isEmpty()) return false
        val removed = songNotes.remove(cleanTrackId) != null
        if (removed) {
            persistLibraryToDisk()
        }
        return removed
    }

    // --- Custom Cross-Source User Playlists (`customPlaylists` in `folia_space_library.json`) ---

    @Synchronized
    fun getCustomPlaylists(): List<CustomUserPlaylist> =
        customPlaylists.toList()

    @Synchronized
    fun createCustomPlaylist(
        name: String,
        initialTrack: TrackItem? = null,
    ): CustomUserPlaylist {
        val cleanName = name.trim().ifBlank { "我的歌单 ${customPlaylists.size + 1}" }
        val accentHex = CUSTOM_PLAYLIST_ACCENTS[nextPlaylistColorCursor % CUSTOM_PLAYLIST_ACCENTS.size]
        nextPlaylistColorCursor++
        val id = "upl_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val initialTracks = if (initialTrack != null) {
            listOf(sanitizeTrack(initialTrack))
        } else {
            emptyList()
        }
        val created = CustomUserPlaylist(
            id = id,
            name = cleanName,
            createdAtMs = System.currentTimeMillis(),
            accentColorHex = accentHex,
            tracks = initialTracks,
        )
        customPlaylists.add(0, created)
        if (customPlaylists.size > MAX_CUSTOM_PLAYLISTS) {
            customPlaylists.subList(MAX_CUSTOM_PLAYLISTS, customPlaylists.size).clear()
        }
        persistLibraryToDisk()
        return created
    }

    @Synchronized
    fun renameCustomPlaylist(playlistId: String, newName: String): Boolean {
        val cleanName = newName.trim()
        if (playlistId.isBlank() || cleanName.isEmpty()) return false
        val idx = customPlaylists.indexOfFirst { it.id == playlistId }
        if (idx < 0) return false
        customPlaylists[idx] = customPlaylists[idx].copy(name = cleanName)
        persistLibraryToDisk()
        return true
    }

    @Synchronized
    fun deleteCustomPlaylist(playlistId: String): Boolean {
        if (playlistId.isBlank()) return false
        val removed = customPlaylists.removeAll { it.id == playlistId }
        if (removed) {
            persistLibraryToDisk()
        }
        return removed
    }

    @Synchronized
    fun addTrackToCustomPlaylist(playlistId: String, track: TrackItem): Boolean {
        if (playlistId.isBlank() || track.id.isBlank()) return false
        val idx = customPlaylists.indexOfFirst { it.id == playlistId }
        if (idx < 0) return false
        val existing = customPlaylists[idx]
        val updatedTracks = buildList(minOf(existing.tracks.size + 1, MAX_CUSTOM_PLAYLIST_TRACKS)) {
            add(sanitizeTrack(track))
            for (item in existing.tracks) {
                if (size >= MAX_CUSTOM_PLAYLIST_TRACKS) break
                if (item.id != track.id) {
                    add(item)
                }
            }
        }
        customPlaylists[idx] = existing.copy(tracks = updatedTracks)
        persistLibraryToDisk()
        return true
    }

    @Synchronized
    fun removeTrackFromCustomPlaylist(playlistId: String, trackId: String): Boolean {
        if (playlistId.isBlank() || trackId.isBlank()) return false
        val idx = customPlaylists.indexOfFirst { it.id == playlistId }
        if (idx < 0) return false
        val existing = customPlaylists[idx]
        val filtered = existing.tracks.filterNot { it.id == trackId }
        if (filtered.size == existing.tracks.size) return false
        customPlaylists[idx] = existing.copy(tracks = filtered)
        persistLibraryToDisk()
        return true
    }

    // --- Full JSON Backup Export & Import ---

    @Synchronized
    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", BACKUP_SCHEMA_VERSION)
        root.put("app", BACKUP_APP_NAME)
        root.put("exportedAtMs", System.currentTimeMillis())

        val likedArr = JSONArray()
        for (track in likedTracks) {
            likedArr.put(trackToJson(track))
        }
        root.put("likedTracks", likedArr)

        val pinnedArr = JSONArray()
        for (tile in pinnedTiles) {
            pinnedArr.put(tileToJson(tile))
        }
        root.put("pinnedTiles", pinnedArr)

        val playlistsArr = JSONArray()
        for (playlist in customPlaylists) {
            playlistsArr.put(customPlaylistToJson(playlist))
        }
        root.put("customPlaylists", playlistsArr)

        val offsetsObj = JSONObject()
        for ((trackId, offset) in lyricOffsetsMs) {
            if (offset != 0L) {
                offsetsObj.put(trackId, offset)
            }
        }
        root.put("lyricOffsetsMs", offsetsObj)

        val boundArr = JSONArray()
        for (record in boundLyrics.values) {
            boundArr.put(boundLyricToJson(record))
        }
        root.put("boundLyrics", boundArr)

        val songNotesArr = JSONArray()
        for (noteRecord in songNotes.values) {
            songNotesArr.put(songNoteToJson(noteRecord))
        }
        root.put("songNotes", songNotesArr)

        return root.toString(2)
    }

    @Synchronized
    fun importBackupJson(
        jsonText: String,
        merge: Boolean = true,
    ): Result<BackupImportSummary> = runCatching {
        val trimmed = jsonText.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "备份 JSON 内容不能为空" }
        val root = JSONObject(trimmed)

        if (root.has("version")) {
            val ver = root.optInt("version", -1)
            require(ver in 1..BACKUP_MAX_SUPPORTED_VERSION) { "不支持的备份文件版本: $ver" }
        }
        val hasKnownSection = root.has("likedTracks") ||
            root.has("pinnedTiles") ||
            root.has("customPlaylists") ||
            root.has("lyricOffsetsMs") ||
            root.has("boundLyrics") ||
            root.has("songNotes")
        require(hasKnownSection) { "无效的 Folia Space 备份文件（缺少曲库字段）" }

        val incomingLikes = parseTrackArray(root.optJSONArray("likedTracks"))
            .distinctBy { it.id }
            .map(::sanitizeTrack)
            .take(MAX_LIKED_TRACKS)

        val incomingPinned = parseTileArray(root.optJSONArray("pinnedTiles"))
            .distinctBy { it.id }
            .map { tile ->
                tile.copy(
                    preloadedTracks = tile.preloadedTracks
                        .take(MAX_PINNED_TILE_TRACKS)
                        .map(::sanitizeTrack),
                )
            }
            .take(MAX_PINNED_TILES)

        val incomingPlaylists = parseCustomPlaylistArray(root.optJSONArray("customPlaylists"))
            .distinctBy { it.id }
            .take(MAX_CUSTOM_PLAYLISTS)

        val incomingOffsets = parseLyricOffsetsMap(root.optJSONObject("lyricOffsetsMs"))
        val incomingBound = parseBoundLyricsSection(root.opt("boundLyrics"))
            .distinctBy { it.trackId }
            .take(MAX_BOUND_LYRICS)
        val incomingSongNotes = parseSongNotesArray(root.optJSONArray("songNotes"))
            .distinctBy { it.trackId }
            .take(MAX_SONG_NOTES)

        if (!merge) {
            likedTracks.clear()
            likedTracks.addAll(incomingLikes)

            pinnedTiles.clear()
            pinnedTiles.addAll(incomingPinned)

            customPlaylists.clear()
            customPlaylists.addAll(incomingPlaylists)

            lyricOffsetsMs.clear()
            for ((trackId, offset) in incomingOffsets) {
                if (lyricOffsetsMs.size >= MAX_LYRIC_OFFSETS) break
                lyricOffsetsMs[trackId] = offset
            }

            boundLyrics.clear()
            for (rec in incomingBound) {
                if (boundLyrics.size >= MAX_BOUND_LYRICS) break
                boundLyrics[rec.trackId] = rec
            }

            songNotes.clear()
            for (noteRecord in incomingSongNotes) {
                if (songNotes.size >= MAX_SONG_NOTES) break
                songNotes[noteRecord.trackId] = noteRecord
            }
        } else {
            val existingLikeIds = likedTracks.mapTo(HashSet()) { it.id }
            for (track in incomingLikes) {
                if (likedTracks.size >= MAX_LIKED_TRACKS) break
                if (existingLikeIds.add(track.id)) {
                    likedTracks.add(track)
                }
            }

            val existingPinnedIds = pinnedTiles.mapTo(HashSet()) { it.id }
            for (tile in incomingPinned) {
                if (pinnedTiles.size >= MAX_PINNED_TILES) break
                if (existingPinnedIds.add(tile.id)) {
                    pinnedTiles.add(tile)
                }
            }

            val playlistIndexById = customPlaylists.withIndex().associate { it.value.id to it.index }.toMutableMap()
            for (incomingPl in incomingPlaylists) {
                val existingIdx = playlistIndexById[incomingPl.id]
                if (existingIdx != null) {
                    val cur = customPlaylists[existingIdx]
                    val mergedTracks = (cur.tracks + incomingPl.tracks)
                        .distinctBy { it.id }
                        .take(MAX_CUSTOM_PLAYLIST_TRACKS)
                    customPlaylists[existingIdx] = cur.copy(tracks = mergedTracks)
                } else if (customPlaylists.size < MAX_CUSTOM_PLAYLISTS) {
                    playlistIndexById[incomingPl.id] = customPlaylists.size
                    customPlaylists.add(incomingPl)
                }
            }

            for ((trackId, offset) in incomingOffsets) {
                lyricOffsetsMs.remove(trackId)
                lyricOffsetsMs[trackId] = offset
                while (lyricOffsetsMs.size > MAX_LYRIC_OFFSETS) {
                    val eldest = lyricOffsetsMs.keys.firstOrNull() ?: break
                    lyricOffsetsMs.remove(eldest)
                }
            }

            for (rec in incomingBound) {
                val existing = boundLyrics[rec.trackId]
                if (existing == null || rec.boundAtMs >= existing.boundAtMs) {
                    boundLyrics.remove(rec.trackId)
                    boundLyrics[rec.trackId] = rec
                    while (boundLyrics.size > MAX_BOUND_LYRICS) {
                        val eldest = boundLyrics.keys.firstOrNull() ?: break
                        boundLyrics.remove(eldest)
                    }
                }
            }

            for (noteRecord in incomingSongNotes) {
                val existing = songNotes[noteRecord.trackId]
                if (existing == null || noteRecord.updatedAtMs >= existing.updatedAtMs) {
                    songNotes.remove(noteRecord.trackId)
                    songNotes[noteRecord.trackId] = noteRecord
                    while (songNotes.size > MAX_SONG_NOTES) {
                        val eldest = songNotes.keys.firstOrNull() ?: break
                        songNotes.remove(eldest)
                    }
                }
            }
        }

        nextPlaylistColorCursor = maxOf(nextPlaylistColorCursor, customPlaylists.size)
        persistLibraryToDisk()
        persistBoundLyricsToDisk()

        BackupImportSummary(
            likedCount = incomingLikes.size,
            pinnedCount = incomingPinned.size,
            customPlaylistCount = incomingPlaylists.size,
            offsetCount = incomingOffsets.size,
            boundLyricCount = incomingBound.size,
            songNoteCount = incomingSongNotes.size,
        )
    }

    @Synchronized
    fun exportBackupToFile(targetFile: File): Result<File> = runCatching {
        val json = exportBackupJson()
        val parent = targetFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        writeJsonAtomicallyToTarget(targetFile, json)
        require(targetFile.exists() && targetFile.isFile) { "写入备份文件失败: ${targetFile.absolutePath}" }
        targetFile
    }

    @Synchronized
    fun importBackupFromFile(
        sourceFile: File,
        merge: Boolean = true,
    ): Result<BackupImportSummary> = runCatching {
        require(sourceFile.exists() && sourceFile.isFile) { "备份文件不存在: ${sourceFile.absolutePath}" }
        val text = sourceFile.readText(Charsets.UTF_8)
        importBackupJson(text, merge = merge).getOrThrow()
    }

    @Synchronized
    fun saveQueueSession(
        queue: List<TrackItem>,
        currentTrack: TrackItem?,
        positionMs: Long,
    ) {
        val queueSnapshot = queue.take(MAX_QUEUE_TRACKS)
        val clampedPos = positionMs.coerceAtLeast(0L)
        enqueueDiskWrite {
            val root = JSONObject()
            val queueArr = JSONArray()
            for (item in queueSnapshot) {
                queueArr.put(trackToJson(item))
            }
            root.put("queue", queueArr)
            if (currentTrack != null) {
                root.put("currentTrack", trackToJson(currentTrack))
            }
            root.put("positionMs", clampedPos)
            writeJsonAtomically(queueFile, root.toString())
        }
    }

    @Synchronized
    fun loadQueueSession(): QueueSessionSnapshot? {
        if (!queueFile.exists() || !queueFile.isFile) return null
        return runCatching {
            val root = JSONObject(queueFile.readText(Charsets.UTF_8))
            val queue = parseTrackArray(root.optJSONArray("queue")).take(MAX_QUEUE_TRACKS)
            val currentObj = if (root.has("currentTrack") && !root.isNull("currentTrack")) {
                root.optJSONObject("currentTrack")
            } else {
                null
            }
            val currentTrack = currentObj?.let { obj ->
                runCatching { jsonToTrack(obj) }.getOrNull()
            }
            val positionMs = root.optLong("positionMs", 0L).coerceAtLeast(0L)
            if (currentTrack == null && queue.isEmpty()) {
                null
            } else {
                QueueSessionSnapshot(
                    queue = queue,
                    currentTrack = currentTrack,
                    positionMs = positionMs,
                )
            }
        }.getOrNull()
    }

    @Synchronized
    private fun loadLibraryFromDisk() {
        if (!libraryFile.exists() || !libraryFile.isFile) return
        runCatching {
            val root = JSONObject(libraryFile.readText(Charsets.UTF_8))

            val loadedLikes = parseTrackArray(root.optJSONArray("likedTracks")).take(MAX_LIKED_TRACKS)
            likedTracks.clear()
            likedTracks.addAll(loadedLikes)

            val loadedPinned = parseTileArray(root.optJSONArray("pinnedTiles")).take(MAX_PINNED_TILES)
            pinnedTiles.clear()
            pinnedTiles.addAll(loadedPinned)

            val loadedRecent = parseTrackArray(root.optJSONArray("recentTracks")).take(MAX_RECENT_TRACKS)
            recentTracks.clear()
            recentTracks.addAll(loadedRecent)

            val loadedCustomPlaylists = parseCustomPlaylistArray(root.optJSONArray("customPlaylists"))
                .take(MAX_CUSTOM_PLAYLISTS)
            customPlaylists.clear()
            customPlaylists.addAll(loadedCustomPlaylists)
            nextPlaylistColorCursor = customPlaylists.size

            lyricOffsetsMs.clear()
            lyricOffsetsMs.putAll(parseLyricOffsetsMap(root.optJSONObject("lyricOffsetsMs")))

            songNotes.clear()
            for (noteRecord in parseSongNotesArray(root.optJSONArray("songNotes")).take(MAX_SONG_NOTES)) {
                songNotes.remove(noteRecord.trackId)
                songNotes[noteRecord.trackId] = noteRecord
            }
        }
    }

    @Synchronized
    private fun loadBoundLyricsFromDisk() {
        if (!boundLyricsFile.exists() || !boundLyricsFile.isFile) return
        runCatching {
            val raw = boundLyricsFile.readText(Charsets.UTF_8).trim()
            if (raw.isEmpty()) return
            val parsed: List<BoundLyricRecord> = when {
                raw.startsWith("[") -> parseBoundLyricsSection(JSONArray(raw))
                raw.startsWith("{") -> {
                    val root = JSONObject(raw)
                    if (root.has("boundLyrics")) {
                        parseBoundLyricsSection(root.opt("boundLyrics"))
                    } else {
                        parseBoundLyricsSection(root)
                    }
                }
                else -> emptyList()
            }
            boundLyrics.clear()
            for (rec in parsed.take(MAX_BOUND_LYRICS)) {
                boundLyrics[rec.trackId] = rec
            }
        }
    }

    private fun persistLibraryToDisk() {
        val likedSnapshot = likedTracks.toList()
        val pinnedSnapshot = pinnedTiles.toList()
        val recentSnapshot = recentTracks.toList()
        val customPlaylistsSnapshot = customPlaylists.toList()
        val offsetsSnapshot = LinkedHashMap(lyricOffsetsMs)
        val songNotesSnapshot = songNotes.values.toList()

        enqueueDiskWrite {
            val root = JSONObject()

            val likedArr = JSONArray()
            for (track in likedSnapshot) {
                likedArr.put(trackToJson(track))
            }
            root.put("likedTracks", likedArr)

            val pinnedArr = JSONArray()
            for (tile in pinnedSnapshot) {
                pinnedArr.put(tileToJson(tile))
            }
            root.put("pinnedTiles", pinnedArr)

            val recentArr = JSONArray()
            for (track in recentSnapshot) {
                recentArr.put(trackToJson(track))
            }
            root.put("recentTracks", recentArr)

            val customPlaylistsArr = JSONArray()
            for (playlist in customPlaylistsSnapshot) {
                customPlaylistsArr.put(customPlaylistToJson(playlist))
            }
            root.put("customPlaylists", customPlaylistsArr)

            val offsetsObj = JSONObject()
            for ((trackId, offset) in offsetsSnapshot) {
                if (offset != 0L) {
                    offsetsObj.put(trackId, offset)
                }
            }
            root.put("lyricOffsetsMs", offsetsObj)

            val songNotesArr = JSONArray()
            for (noteRecord in songNotesSnapshot) {
                songNotesArr.put(songNoteToJson(noteRecord))
            }
            root.put("songNotes", songNotesArr)

            writeJsonAtomically(libraryFile, root.toString())
        }
    }

    private fun persistBoundLyricsToDisk() {
        val recordsSnapshot = boundLyrics.values.toList()
        enqueueDiskWrite {
            val root = JSONObject()
            val arr = JSONArray()
            for (record in recordsSnapshot) {
                arr.put(boundLyricToJson(record))
            }
            root.put("boundLyrics", arr)
            writeJsonAtomically(boundLyricsFile, root.toString())
        }
    }

    private fun enqueueDiskWrite(task: () -> Unit) {
        val executor = diskWriter
        if (executor == null) {
            runCatching(task)
        } else {
            runCatching { executor.execute { runCatching(task) } }
        }
    }

    private fun writeJsonAtomically(targetFile: File, content: String) {
        runCatching {
            writeJsonAtomicallyToTarget(targetFile, content)
        }
    }

    private fun writeJsonAtomicallyToTarget(targetFile: File, content: String) {
        val dir = targetFile.parentFile ?: storageDir
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val tmpFile = File(dir, "${targetFile.name}.tmp")
        tmpFile.writeText(content, Charsets.UTF_8)
        val moved = runCatching {
            Files.move(
                tmpFile.toPath(),
                targetFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
            true
        }.getOrElse {
            runCatching {
                Files.move(
                    tmpFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                true
            }.getOrDefault(false)
        }
        if (!moved && !tmpFile.renameTo(targetFile)) {
            targetFile.writeText(content, Charsets.UTF_8)
            tmpFile.delete()
        }
    }

    companion object {
        private const val LIBRARY_FILE_NAME = "folia_space_library.json"
        private const val QUEUE_FILE_NAME = "folia_space_queue.json"
        private const val BOUND_LYRICS_FILE_NAME = "folia_space_bound_lyrics.json"
        private const val BACKUP_SCHEMA_VERSION = 1
        private const val BACKUP_MAX_SUPPORTED_VERSION = 2
        private const val BACKUP_APP_NAME = "Folia Space"
        private const val MAX_LIKED_TRACKS = 500
        private const val MAX_PINNED_TILES = 60
        private const val MAX_PINNED_TILE_TRACKS = 40
        private const val MAX_RECENT_TRACKS = 80
        private const val MAX_CUSTOM_PLAYLISTS = 100
        private const val MAX_CUSTOM_PLAYLIST_TRACKS = 300
        private const val MAX_LYRIC_OFFSETS = 500
        private const val MAX_BOUND_LYRICS = 300
        private const val MAX_SONG_NOTES = 500
        private const val MAX_SONG_NOTE_CHARS = 500
        private const val MAX_SONG_NOTE_TAGS = 8
        private const val MAX_QUEUE_TRACKS = 150
        private const val MAX_RAW_LYRICS_CHARS = 32_768
        private const val MAX_BOUND_LYRIC_CHARS = 262_144
        private const val MIN_LYRIC_OFFSET_MS = -15_000L
        private const val MAX_LYRIC_OFFSET_MS = 15_000L

        private val CUSTOM_PLAYLIST_ACCENTS = longArrayOf(
            0xFF70D6FFL,
            0xFFF5B841L,
            0xFFFF9EC4L,
            0xFF5EEAD4L,
            0xFF818CF8L,
            0xFFFFBA6BL,
        )

        fun create(ctx: Context): UserLibraryPersistence =
            UserLibraryPersistence(ctx.applicationContext.filesDir, asyncDiskWrites = true)

        fun trackToJson(track: TrackItem): JSONObject {
            val obj = JSONObject()
            obj.put("id", track.id)
            obj.put("title", track.title)
            obj.put("artist", track.artist)
            obj.put("album", track.album)
            obj.put("durationMs", track.durationMs)
            obj.put("sourceType", track.sourceType.name)
            obj.put("sourceRef", track.sourceRef)
            obj.put("providerLabel", track.providerLabel)
            if (track.audioPath != null) obj.put("audioPath", track.audioPath)
            if (track.audioUrl != null) obj.put("audioUrl", track.audioUrl)
            if (track.coverUrl != null) obj.put("coverUrl", track.coverUrl)
            if (track.lyricFormatHint != null) obj.put("lyricFormatHint", track.lyricFormatHint)
            if (track.rawLyrics != null) {
                obj.put("rawLyrics", track.rawLyrics.take(MAX_RAW_LYRICS_CHARS))
            }
            obj.put("paletteHint", track.paletteHint.name)
            obj.put("bpm", track.bpm)
            if (track.httpHeaders.isNotEmpty()) {
                val headersObj = JSONObject()
                for ((key, value) in track.httpHeaders) {
                    headersObj.put(key, value)
                }
                obj.put("httpHeaders", headersObj)
            }
            obj.put("numericSongId", track.numericSongId)
            if (track.mediaMid != null) obj.put("mediaMid", track.mediaMid)
            return obj
        }

        fun jsonToTrack(json: JSONObject): TrackItem {
            val id = json.optNullableString("id").orEmpty()
            require(id.isNotBlank()) { "TrackItem id must not be blank" }
            val sourceName = json.optNullableString("sourceType").orEmpty()
            val sourceType = MusicSourceType.entries.firstOrNull { it.name == sourceName }
                ?: MusicSourceType.LOCAL_DEVICE
            val paletteName = json.optNullableString("paletteHint").orEmpty()
            val paletteHint = ThemePaletteId.entries.firstOrNull { it.name == paletteName }
                ?: ThemePaletteId.AURORA

            val headers = LinkedHashMap<String, String>()
            val headersObj = json.optJSONObject("httpHeaders")
            if (headersObj != null) {
                val iter = headersObj.keys()
                while (iter.hasNext()) {
                    val key = iter.next()
                    if (!headersObj.isNull(key)) {
                        headers[key] = headersObj.optString(key, "")
                    }
                }
            }

            return TrackItem(
                id = id,
                title = json.optNullableString("title").orEmpty(),
                artist = json.optNullableString("artist").orEmpty(),
                album = json.optNullableString("album").orEmpty(),
                durationMs = json.optLong("durationMs", 0L),
                sourceType = sourceType,
                sourceRef = json.optNullableString("sourceRef") ?: id,
                providerLabel = json.optNullableString("providerLabel") ?: sourceType.shortLabel,
                audioPath = json.optNullableString("audioPath"),
                audioUrl = json.optNullableString("audioUrl"),
                coverUrl = json.optNullableString("coverUrl"),
                lyricFormatHint = json.optNullableString("lyricFormatHint"),
                rawLyrics = json.optNullableString("rawLyrics")?.take(MAX_RAW_LYRICS_CHARS),
                paletteHint = paletteHint,
                bpm = json.optInt("bpm", 92),
                httpHeaders = headers,
                numericSongId = json.optLong("numericSongId", 0L),
                mediaMid = json.optNullableString("mediaMid"),
            )
        }

        fun tileToJson(tile: PlaylistTile): JSONObject {
            val obj = JSONObject()
            obj.put("id", tile.id)
            obj.put("sourceType", tile.sourceType.name)
            obj.put("title", tile.title)
            obj.put("subtitle", tile.subtitle)
            if (tile.coverUrl != null) obj.put("coverUrl", tile.coverUrl)
            if (tile.localCoverPath != null) obj.put("localCoverPath", tile.localCoverPath)
            obj.put("trackCount", tile.trackCount)
            obj.put("playCount", tile.playCount)
            obj.put("accentColorHex", tile.accentColorHex)
            obj.put("isFeaturedFrontLayer", tile.isFeaturedFrontLayer)
            obj.put("isToplist", tile.isToplist)
            if (tile.preloadedTracks.isNotEmpty()) {
                val tracksArr = JSONArray()
                for (track in tile.preloadedTracks) {
                    tracksArr.put(trackToJson(track))
                }
                obj.put("preloadedTracks", tracksArr)
            }
            return obj
        }

        fun jsonToTile(json: JSONObject): PlaylistTile {
            val id = json.optNullableString("id").orEmpty()
            require(id.isNotBlank()) { "PlaylistTile id must not be blank" }
            val sourceName = json.optNullableString("sourceType").orEmpty()
            val sourceType = MusicSourceType.entries.firstOrNull { it.name == sourceName }
                ?: MusicSourceType.LOCAL_DEVICE
            return PlaylistTile(
                id = id,
                sourceType = sourceType,
                title = json.optNullableString("title").orEmpty(),
                subtitle = json.optNullableString("subtitle").orEmpty(),
                coverUrl = json.optNullableString("coverUrl"),
                localCoverPath = json.optNullableString("localCoverPath"),
                trackCount = json.optInt("trackCount", 0),
                playCount = json.optLong("playCount", 0L),
                accentColorHex = json.optLong("accentColorHex", 0xFF70D6FF),
                isFeaturedFrontLayer = json.optBoolean("isFeaturedFrontLayer", false),
                isToplist = json.optBoolean("isToplist", false),
                preloadedTracks = parseTrackArray(json.optJSONArray("preloadedTracks")),
            )
        }

        fun customPlaylistToJson(playlist: CustomUserPlaylist): JSONObject {
            val obj = JSONObject()
            obj.put("id", playlist.id)
            obj.put("name", playlist.name)
            if (playlist.description.isNotEmpty()) {
                obj.put("description", playlist.description)
            }
            obj.put("createdAtMs", playlist.createdAtMs)
            obj.put("accentColorHex", playlist.accentColorHex)
            val tracksArr = JSONArray()
            for (track in playlist.tracks.take(MAX_CUSTOM_PLAYLIST_TRACKS)) {
                tracksArr.put(trackToJson(track))
            }
            obj.put("tracks", tracksArr)
            return obj
        }

        fun jsonToCustomPlaylist(json: JSONObject): CustomUserPlaylist {
            val id = json.optNullableString("id").orEmpty().trim()
            require(id.isNotBlank()) { "CustomUserPlaylist id must not be blank" }
            val name = json.optNullableString("name").orEmpty().trim().ifBlank { "自建歌单" }
            val tracks = parseTrackArray(json.optJSONArray("tracks"))
                .distinctBy { it.id }
                .take(MAX_CUSTOM_PLAYLIST_TRACKS)
                .map(::sanitizeTrack)
            return CustomUserPlaylist(
                id = id,
                name = name,
                description = json.optNullableString("description").orEmpty(),
                createdAtMs = json.optLong("createdAtMs", System.currentTimeMillis()),
                accentColorHex = json.optLong("accentColorHex", CUSTOM_PLAYLIST_ACCENTS[0]),
                tracks = tracks,
            )
        }

        fun boundLyricToJson(record: BoundLyricRecord): JSONObject {
            val obj = JSONObject()
            obj.put("trackId", record.trackId)
            obj.put("providerLabel", record.providerLabel)
            obj.put("formatLabel", record.formatLabel)
            obj.put("rawLyrics", record.rawLyrics.take(MAX_BOUND_LYRIC_CHARS))
            obj.put("boundAtMs", record.boundAtMs)
            return obj
        }

        fun jsonToBoundLyric(json: JSONObject): BoundLyricRecord {
            val trackId = json.optNullableString("trackId").orEmpty().trim()
            require(trackId.isNotBlank()) { "BoundLyricRecord trackId must not be blank" }
            val rawLyrics = json.optNullableString("rawLyrics").orEmpty().take(MAX_BOUND_LYRIC_CHARS)
            require(rawLyrics.isNotBlank()) { "BoundLyricRecord rawLyrics must not be blank" }
            return BoundLyricRecord(
                trackId = trackId,
                providerLabel = json.optNullableString("providerLabel").orEmpty().ifBlank { "自定义" },
                formatLabel = json.optNullableString("formatLabel").orEmpty().ifBlank { "TTML" },
                rawLyrics = rawLyrics,
                boundAtMs = json.optLong("boundAtMs", System.currentTimeMillis()),
            )
        }

        fun songNoteToJson(record: SongNoteRecord): JSONObject {
            val obj = JSONObject()
            obj.put("trackId", record.trackId.trim())
            obj.put("note", record.note.trim().take(MAX_SONG_NOTE_CHARS))
            val tagsArr = JSONArray()
            for (tag in sanitizeTags(record.tags)) {
                tagsArr.put(tag)
            }
            obj.put("tags", tagsArr)
            obj.put("updatedAtMs", record.updatedAtMs)
            return obj
        }

        fun jsonToSongNote(json: JSONObject): SongNoteRecord {
            val trackId = json.optNullableString("trackId").orEmpty().trim()
            require(trackId.isNotBlank()) { "SongNoteRecord trackId must not be blank" }
            val note = json.optNullableString("note").orEmpty().trim().take(MAX_SONG_NOTE_CHARS)
            require(note.isNotBlank()) { "SongNoteRecord note must not be blank" }
            val rawTags = mutableListOf<String>()
            val tagsArr = json.optJSONArray("tags")
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    if (!tagsArr.isNull(i)) {
                        rawTags.add(tagsArr.optString(i, ""))
                    }
                }
            }
            return SongNoteRecord(
                trackId = trackId,
                note = note,
                tags = sanitizeTags(rawTags),
                updatedAtMs = json.optLong("updatedAtMs", System.currentTimeMillis()),
            )
        }

        private fun sanitizeTags(tags: List<String>): List<String> =
            tags.asSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_SONG_NOTE_TAGS)
                .toList()

        private fun sanitizeTrack(track: TrackItem): TrackItem =
            if (track.rawLyrics != null && track.rawLyrics.length > MAX_RAW_LYRICS_CHARS) {
                track.copy(rawLyrics = track.rawLyrics.take(MAX_RAW_LYRICS_CHARS))
            } else {
                track
            }

        private fun parseTrackArray(arr: JSONArray?): List<TrackItem> {
            if (arr == null) return emptyList()
            val out = ArrayList<TrackItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                runCatching { jsonToTrack(obj) }.getOrNull()?.let(out::add)
            }
            return out
        }

        private fun parseTileArray(arr: JSONArray?): List<PlaylistTile> {
            if (arr == null) return emptyList()
            val out = ArrayList<PlaylistTile>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                runCatching { jsonToTile(obj) }.getOrNull()?.let(out::add)
            }
            return out
        }

        private fun parseCustomPlaylistArray(arr: JSONArray?): List<CustomUserPlaylist> {
            if (arr == null) return emptyList()
            val out = ArrayList<CustomUserPlaylist>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                runCatching { jsonToCustomPlaylist(obj) }.getOrNull()?.let(out::add)
            }
            return out
        }

        private fun parseLyricOffsetsMap(offsetsObj: JSONObject?): LinkedHashMap<String, Long> {
            val out = LinkedHashMap<String, Long>()
            if (offsetsObj == null) return out
            val keys = offsetsObj.keys()
            while (keys.hasNext() && out.size < MAX_LYRIC_OFFSETS) {
                val trackId = keys.next()
                if (trackId.isNotBlank() && !offsetsObj.isNull(trackId)) {
                    val rawOffset = offsetsObj.optLong(trackId, 0L)
                    if (rawOffset != 0L) {
                        out[trackId] = rawOffset.coerceIn(MIN_LYRIC_OFFSET_MS, MAX_LYRIC_OFFSET_MS)
                    }
                }
            }
            return out
        }

        private fun parseSongNotesArray(arr: JSONArray?): List<SongNoteRecord> {
            if (arr == null) return emptyList()
            val out = ArrayList<SongNoteRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                runCatching { jsonToSongNote(obj) }.getOrNull()?.let(out::add)
            }
            return out
        }

        private fun parseBoundLyricsSection(rawSection: Any?): List<BoundLyricRecord> {
            val out = ArrayList<BoundLyricRecord>()
            when (rawSection) {
                is JSONArray -> {
                    for (i in 0 until rawSection.length()) {
                        val obj = rawSection.optJSONObject(i) ?: continue
                        runCatching { jsonToBoundLyric(obj) }.getOrNull()?.let(out::add)
                    }
                }
                is JSONObject -> {
                    val keys = rawSection.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val item = rawSection.optJSONObject(key)
                        if (item != null) {
                            val withTrackId = if (item.has("trackId")) {
                                item
                            } else {
                                JSONObject(item.toString()).put("trackId", key)
                            }
                            runCatching { jsonToBoundLyric(withTrackId) }.getOrNull()?.let(out::add)
                        }
                    }
                }
            }
            return out
        }

        private fun JSONObject.optNullableString(key: String): String? =
            if (has(key) && !isNull(key)) getString(key) else null
    }
}
