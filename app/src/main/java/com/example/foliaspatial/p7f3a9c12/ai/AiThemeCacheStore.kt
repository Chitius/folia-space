package com.example.foliaspatial.p7f3a9c12.ai

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.json.JSONObject

/**
 * File-backed LRU cache for per-song AI DualThemes (`folia_space_ai_themes.json`).
 * Indexes by exact `track.id` and normalized `fp:title|artist` so the same song across
 * QQ / KuGou / Local shares its generated theme seamlessly.
 */
class AiThemeCacheStore(
    private val storageDir: File,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    private val byTrackId = LinkedHashMap<String, AiDualTheme>()
    private val byFingerprint = LinkedHashMap<String, AiDualTheme>()

    private val cacheFile: File
        get() = File(storageDir, CACHE_FILE_NAME)

    init {
        runCatching { storageDir.mkdirs() }
        loadFromDisk()
    }

    @Synchronized
    fun getTheme(track: TrackItem): AiDualTheme? {
        val idKey = track.id.trim()
        if (idKey.isNotEmpty()) {
            val hit = byTrackId[idKey]
            if (hit != null) {
                touchEntry(byTrackId, idKey, hit)
                return hit
            }
        }
        val fpKey = buildFingerprintKey(track)
        if (fpKey != null) {
            val hit = byFingerprint[fpKey]
            if (hit != null) {
                touchEntry(byFingerprint, fpKey, hit)
                return hit
            }
        }
        return null
    }

    @Synchronized
    fun putTheme(track: TrackItem, theme: AiDualTheme) {
        val idKey = track.id.trim()
        if (idKey.isNotEmpty()) {
            putBounded(byTrackId, idKey, theme)
        }
        val fpKey = buildFingerprintKey(track)
        if (fpKey != null) {
            putBounded(byFingerprint, fpKey, theme)
        }
        persistToDisk()
    }

    @Synchronized
    fun removeTheme(track: TrackItem): Boolean {
        val idKey = track.id.trim()
        var removed = false
        if (idKey.isNotEmpty()) {
            removed = (byTrackId.remove(idKey) != null) || removed
        }
        val fpKey = buildFingerprintKey(track)
        if (fpKey != null) {
            removed = (byFingerprint.remove(fpKey) != null) || removed
        }
        if (removed) persistToDisk()
        return removed
    }

    @Synchronized
    fun clearAll() {
        byTrackId.clear()
        byFingerprint.clear()
        persistToDisk()
    }

    @Synchronized
    fun count(): Int = byTrackId.size.coerceAtLeast(byFingerprint.size)

    private fun touchEntry(map: LinkedHashMap<String, AiDualTheme>, key: String, value: AiDualTheme) {
        map.remove(key)
        map[key] = value
    }

    private fun putBounded(map: LinkedHashMap<String, AiDualTheme>, key: String, value: AiDualTheme) {
        map.remove(key)
        map[key] = value
        while (map.size > maxEntries) {
            val eldest = map.keys.firstOrNull() ?: break
            map.remove(eldest)
        }
    }

    private fun loadFromDisk() {
        val file = cacheFile
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val idsObj = root.optJSONObject("byTrackId")
            if (idsObj != null) {
                val keys = idsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val theme = AiThemeProtocol.fromJsonObject(idsObj.optJSONObject(key)) ?: continue
                    putBounded(byTrackId, key, theme)
                }
            }
            val fpsObj = root.optJSONObject("byFingerprint")
            if (fpsObj != null) {
                val keys = fpsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val theme = AiThemeProtocol.fromJsonObject(fpsObj.optJSONObject(key)) ?: continue
                    putBounded(byFingerprint, key, theme)
                }
            }
        }
    }

    private fun persistToDisk() {
        runCatching {
            if (!storageDir.exists()) storageDir.mkdirs()
            val idsObj = JSONObject()
            for ((k, v) in byTrackId) {
                idsObj.put(k, AiThemeProtocol.toJsonObject(v))
            }
            val fpsObj = JSONObject()
            for ((k, v) in byFingerprint) {
                fpsObj.put(k, AiThemeProtocol.toJsonObject(v))
            }
            val root = JSONObject()
                .put("version", 1)
                .put("byTrackId", idsObj)
                .put("byFingerprint", fpsObj)

            val tmp = File(storageDir, "$CACHE_FILE_NAME.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            val moved = runCatching {
                Files.move(
                    tmp.toPath(),
                    cacheFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            }.isSuccess
            if (!moved) {
                runCatching {
                    Files.move(tmp.toPath(), cacheFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }.onFailure {
                    if (cacheFile.exists()) cacheFile.delete()
                    tmp.renameTo(cacheFile)
                }
            }
        }
    }

    companion object {
        const val CACHE_FILE_NAME = "folia_space_ai_themes.json"
        const val DEFAULT_MAX_ENTRIES = 200

        internal fun normalizeToken(raw: String): String =
            raw.trim().lowercase()
                .replace(Regex("\\s+"), " ")

        internal fun buildFingerprintKey(track: TrackItem): String? {
            val title = normalizeToken(track.title)
            if (title.isEmpty()) return null
            val artist = normalizeToken(track.artist).let { if (it == "本地音乐") "" else it }
            return "fp:$title|$artist"
        }

        fun create(context: Context): AiThemeCacheStore =
            AiThemeCacheStore(context.filesDir)
    }
}
