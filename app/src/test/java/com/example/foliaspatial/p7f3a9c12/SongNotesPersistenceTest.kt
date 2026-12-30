package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.example.foliaspatial.p7f3a9c12.player.UserLibraryPersistence
import java.io.File
import java.nio.file.Files
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongNotesPersistenceTest {

    @Test
    fun saveReloadUpdateAndDeleteSongNotes() {
        val dir = Files.createTempDirectory("folia_song_notes_crud").toFile()
        try {
            val lib = UserLibraryPersistence(dir)
            assertNull(lib.getSongNote("track_1"))
            assertTrue(lib.getAllSongNotesMap().isEmpty())

            val note1 = SongNoteRecord(
                trackId = "track_1",
                note = "雨夜循环的一首",
                tags = listOf("深夜", "治愈"),
                updatedAtMs = 1_700_000_001_000L,
            )
            lib.setSongNote(note1)
            lib.setSongNote(
                SongNoteRecord(
                    trackId = "track_2",
                    note = "前奏钢琴太温柔",
                    tags = listOf("钢琴"),
                    updatedAtMs = 1_700_000_002_000L,
                ),
            )

            // Reload from disk and verify values + insertion order
            val reloaded = UserLibraryPersistence(dir)
            assertEquals(listOf("track_1", "track_2"), reloaded.getAllSongNotesMap().keys.toList())
            assertEquals(note1, reloaded.getSongNote("track_1"))

            // Update moves entry to end (LRU order)
            val updated = SongNoteRecord(
                trackId = "track_1",
                note = "副歌转调很惊艳",
                tags = listOf("深夜", "惊艳"),
                updatedAtMs = 1_700_000_003_000L,
            )
            reloaded.setSongNote(updated)
            assertEquals(listOf("track_2", "track_1"), reloaded.getAllSongNotesMap().keys.toList())
            assertEquals(updated, reloaded.getSongNote("track_1"))

            // Delete removes from memory and disk
            assertTrue(reloaded.deleteSongNote("track_2"))
            assertFalse(reloaded.deleteSongNote("track_2"))
            assertNull(reloaded.getSongNote("track_2"))

            val reloadedAfterDelete = UserLibraryPersistence(dir)
            assertNull(reloadedAfterDelete.getSongNote("track_2"))
            assertEquals(updated, reloadedAfterDelete.getSongNote("track_1"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun tagsAreTrimmedDeduplicatedCappedAndBlankNotesRemoveOrSkipSafely() {
        val dir = Files.createTempDirectory("folia_song_notes_sanitize").toFile()
        try {
            val lib = UserLibraryPersistence(dir)

            // Blank trackId or blank note when absent is skipped safely
            lib.setSongNote(SongNoteRecord(trackId = "   ", note = "ignored"))
            lib.setSongNote(SongNoteRecord(trackId = "track_absent", note = "   \n  "))
            assertTrue(lib.getAllSongNotesMap().isEmpty())

            // Trim, dedup, cap tags at 8, and cap note chars at 500
            val longNote = "A".repeat(620)
            val rawTags = listOf(
                "  tag1  ",
                "",
                "   ",
                "tag1",
                "tag2",
                " tag3 ",
                "tag4",
                "tag5",
                "tag6",
                "tag7",
                "tag8",
                "tag9",
                "tag10",
            )
            lib.setSongNote(
                SongNoteRecord(
                    trackId = "  track_cap  ",
                    note = "  $longNote  ",
                    tags = rawTags,
                    updatedAtMs = 1_700_000_010_000L,
                ),
            )

            val saved = lib.getSongNote("track_cap")
            assertNotNull(saved)
            assertEquals("track_cap", saved!!.trackId)
            assertEquals(500, saved.note.length)
            assertEquals(
                listOf("tag1", "tag2", "tag3", "tag4", "tag5", "tag6", "tag7", "tag8"),
                saved.tags,
            )

            // Setting blank note on existing track removes it safely and persists
            lib.setSongNote(SongNoteRecord(trackId = "track_cap", note = "   "))
            assertNull(lib.getSongNote("track_cap"))
            assertNull(UserLibraryPersistence(dir).getSongNote("track_cap"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun backupExportImportRoundTripMergeAndReplace() {
        val dirSrc = Files.createTempDirectory("folia_song_notes_src").toFile()
        val dirDst = Files.createTempDirectory("folia_song_notes_dst").toFile()
        try {
            val src = UserLibraryPersistence(dirSrc)
            val noteA = SongNoteRecord(
                trackId = "qq_001",
                note = "初听时的夏天味道",
                tags = listOf("夏日", "回忆"),
                updatedAtMs = 1_700_000_100_000L,
            )
            val noteB = SongNoteRecord(
                trackId = "kg_002",
                note = "适合夜跑听的鼓点",
                tags = listOf("运动", "鼓点"),
                updatedAtMs = 1_700_000_200_000L,
            )
            src.setSongNote(noteA)
            src.setSongNote(noteB)

            val backupFile = File(dirSrc, "backup/folia_notes_backup.json")
            assertTrue(src.exportBackupToFile(backupFile).isSuccess)
            val exportedJson = JSONObject(backupFile.readText(Charsets.UTF_8))
            val notesArray: JSONArray = exportedJson.getJSONArray("songNotes")
            assertEquals(2, notesArray.length())

            // Seed dst with an older version of noteA and an extra noteC
            val dst = UserLibraryPersistence(dirDst)
            dst.setSongNote(
                SongNoteRecord(
                    trackId = "qq_001",
                    note = "旧备注",
                    tags = listOf("旧"),
                    updatedAtMs = 1_700_000_050_000L,
                ),
            )
            val noteC = SongNoteRecord(
                trackId = "local_003",
                note = "本地无损收藏",
                tags = listOf("FLAC"),
                updatedAtMs = 1_700_000_300_000L,
            )
            dst.setSongNote(noteC)

            // Merge import updates qq_001 (newer timestamp wins), adds kg_002, keeps local_003
            val mergeSummary = dst.importBackupFromFile(backupFile, merge = true).getOrThrow()
            assertEquals(2, mergeSummary.songNoteCount)

            val mergedReloaded = UserLibraryPersistence(dirDst)
            assertEquals(3, mergedReloaded.getAllSongNotesMap().size)
            assertEquals(noteA, mergedReloaded.getSongNote("qq_001"))
            assertEquals(noteB, mergedReloaded.getSongNote("kg_002"))
            assertEquals(noteC, mergedReloaded.getSongNote("local_003"))

            // Replace import keeps only backup notes
            val replaceSummary = mergedReloaded.importBackupFromFile(backupFile, merge = false).getOrThrow()
            assertEquals(2, replaceSummary.songNoteCount)
            val replacedReloaded = UserLibraryPersistence(dirDst)
            assertEquals(2, replacedReloaded.getAllSongNotesMap().size)
            assertNull(replacedReloaded.getSongNote("local_003"))
            assertEquals(noteA, replacedReloaded.getSongNote("qq_001"))
            assertEquals(noteB, replacedReloaded.getSongNote("kg_002"))

            // Note-only backup JSON is valid
            val noteOnlyJson = JSONObject()
                .put("version", 1)
                .put(
                    "songNotes",
                    JSONArray().put(
                        JSONObject()
                            .put("trackId", "only_01")
                            .put("note", "仅含备注备份")
                            .put("tags", JSONArray().put("备份"))
                            .put("updatedAtMs", 1_700_000_400_000L),
                    ),
                )
                .toString()
            val noteOnlySummary = replacedReloaded.importBackupJson(noteOnlyJson, merge = true).getOrThrow()
            assertEquals(1, noteOnlySummary.songNoteCount)
            assertEquals("仅含备注备份", replacedReloaded.getSongNote("only_01")?.note)
        } finally {
            dirSrc.deleteRecursively()
            dirDst.deleteRecursively()
        }
    }

    @Test
    fun missingSongNotesFieldLoadsGracefullyAndLruEvictsBeyond500() {
        val dir = Files.createTempDirectory("folia_song_notes_compat").toFile()
        try {
            // Backward compatibility: library JSON without songNotes field
            File(dir, "folia_space_library.json").writeText(
                """{"likedTracks":[],"pinnedTiles":[],"recentTracks":[],"customPlaylists":[],"lyricOffsetsMs":{}}""",
                Charsets.UTF_8,
            )
            val lib = UserLibraryPersistence(dir)
            assertTrue(lib.getAllSongNotesMap().isEmpty())

            // LRU eviction beyond MAX_SONG_NOTES (500)
            for (i in 1..505) {
                lib.setSongNote(
                    SongNoteRecord(
                        trackId = "t_$i",
                        note = "note $i",
                        updatedAtMs = i.toLong(),
                    ),
                )
            }
            val map = lib.getAllSongNotesMap()
            assertEquals(500, map.size)
            assertNull(lib.getSongNote("t_1"))
            assertNull(lib.getSongNote("t_5"))
            assertNotNull(lib.getSongNote("t_6"))
            assertNotNull(lib.getSongNote("t_505"))
        } finally {
            dir.deleteRecursively()
        }
    }
}
