package com.example.foliaspatial.p7f3a9c12.sources

import android.content.Context
import android.content.SharedPreferences
import com.example.foliaspatial.p7f3a9c12.model.CustomSourcePluginSummary
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.SourceEntryUiState
import com.example.foliaspatial.p7f3a9c12.model.SourceRunState
import com.example.foliaspatial.p7f3a9c12.model.SourceTier
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Safely reads a string field from [JSONObject], returning [fallback] when the key is absent,
 * JSON `null`, blank, or the literal 4-character string `"null"` produced by Android's `optString`.
 */
internal fun JSONObject.optCleanString(key: String, fallback: String = ""): String {
    if (!has(key) || isNull(key)) return fallback
    val raw = optString(key, "").trim()
    return if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) fallback else raw
}

/**
 * Safely reads a string element from [JSONArray], guarding against JSON `null` and literal `"null"`.
 */
internal fun JSONArray.optCleanString(index: Int, fallback: String = ""): String {
    if (index < 0 || index >= length() || isNull(index)) return fallback
    val raw = optString(index, "").trim()
    return if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) fallback else raw
}

interface RegistryKeyValueStore {
    fun getString(key: String, defaultValue: String = ""): String
    fun putString(key: String, value: String)
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun contains(key: String): Boolean
}

class InMemoryRegistryStore : RegistryKeyValueStore {
    private val entries = LinkedHashMap<String, Any>()

    @Synchronized
    override fun getString(key: String, defaultValue: String): String =
        (entries[key] as? String) ?: defaultValue

    @Synchronized
    override fun putString(key: String, value: String) {
        entries[key] = value
    }

    @Synchronized
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        (entries[key] as? Boolean) ?: defaultValue

    @Synchronized
    override fun putBoolean(key: String, value: Boolean) {
        entries[key] = value
    }

    @Synchronized
    override fun contains(key: String): Boolean = entries.containsKey(key)
}

internal class SharedPrefsRegistryStore(
    private val prefs: SharedPreferences,
) : RegistryKeyValueStore {
    override fun getString(key: String, defaultValue: String): String =
        prefs.getString(key, defaultValue) ?: defaultValue

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        prefs.getBoolean(key, defaultValue)

    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    override fun contains(key: String): Boolean = prefs.contains(key)
}

/**
 * Neutral-core source & Folium community plugin registry aligned with Desktop folia-major v0.8.4.
 */
class FoliaSourcePluginRegistry(
    private val store: RegistryKeyValueStore,
    private val pluginDir: File,
) {
    private data class SourceDescriptor(
        val defaultRunState: SourceRunState,
        val tier: SourceTier,
        val keepForMatching: Boolean,
        val pluginId: String? = null,
        val subtitle: String,
    )

    @Synchronized
    fun isCommunityModsEnabled(): Boolean =
        store.getBoolean(KEY_COMMUNITY_MODS_ENABLED, false)

    @Synchronized
    fun setCommunityModsEnabled(enabled: Boolean) {
        store.putBoolean(KEY_COMMUNITY_MODS_ENABLED, enabled)
    }

    @Synchronized
    fun isNetEasePluginInstalled(): Boolean =
        store.getBoolean(KEY_NETEASE_PLUGIN_INSTALLED, false)

    @Synchronized
    fun installNetEasePlugin() {
        store.putBoolean(KEY_COMMUNITY_MODS_ENABLED, true)
        store.putBoolean(KEY_NETEASE_PLUGIN_INSTALLED, true)
        store.putString(runStateKey(MusicSourceType.NETEASE_CLOUD), SourceRunState.ENABLED.name)
    }

    @Synchronized
    fun uninstallNetEasePlugin() {
        store.putBoolean(KEY_NETEASE_PLUGIN_INSTALLED, false)
        store.putString(runStateKey(MusicSourceType.NETEASE_CLOUD), SourceRunState.DISABLED.name)
        runCatching {
            val manifestFile = File(pluginDir, "$NETEASE_PLUGIN_ID.json")
            if (manifestFile.exists()) {
                manifestFile.delete()
            }
        }
    }

    @Synchronized
    fun isAnonymousLyricFallbackEnabled(): Boolean =
        store.getBoolean(KEY_ANONYMOUS_LYRIC_FALLBACK, true)

    @Synchronized
    fun setAnonymousLyricFallbackEnabled(enabled: Boolean) {
        store.putBoolean(KEY_ANONYMOUS_LYRIC_FALLBACK, enabled)
    }

    @Synchronized
    fun getRunState(source: MusicSourceType): SourceRunState {
        if (source == MusicSourceType.NETEASE_CLOUD &&
            (!isCommunityModsEnabled() || !isNetEasePluginInstalled())
        ) {
            return SourceRunState.DISABLED
        }
        val key = runStateKey(source)
        val descriptor = descriptorFor(source)
        if (!store.contains(key)) {
            return descriptor.defaultRunState
        }
        val saved = store.getString(key, "")
        return SourceRunState.entries.firstOrNull { it.name.equals(saved, ignoreCase = true) }
            ?: descriptor.defaultRunState
    }

    @Synchronized
    fun setRunState(source: MusicSourceType, state: SourceRunState) {
        if (source == MusicSourceType.NETEASE_CLOUD &&
            (!isCommunityModsEnabled() || !isNetEasePluginInstalled()) &&
            state != SourceRunState.DISABLED
        ) {
            return
        }
        store.putString(runStateKey(source), state.name)
    }

    @Synchronized
    fun promoteSourceIfConfigured(source: MusicSourceType) {
        if (!store.contains(runStateKey(source))) {
            setRunState(source, SourceRunState.ENABLED)
        }
    }

    @Synchronized
    fun enabledSources(): List<MusicSourceType> {
        val enabled = CANONICAL_ORDER.filter { getRunState(it) == SourceRunState.ENABLED }
        return enabled.ifEmpty {
            listOf(
                MusicSourceType.QQ_MUSIC,
                MusicSourceType.KUGOU_MUSIC,
                MusicSourceType.LOCAL_DEVICE,
            )
        }
    }

    @Synchronized
    fun canUseForMatching(source: MusicSourceType): Boolean {
        val state = getRunState(source)
        return state == SourceRunState.ENABLED || state == SourceRunState.MATCHING_ONLY
    }

    @Synchronized
    fun buildUiEntries(): List<SourceEntryUiState> =
        SETTINGS_ORDER.map { source ->
            val desc = descriptorFor(source)
            SourceEntryUiState(
                source = source,
                tier = desc.tier,
                runState = getRunState(source),
                installed = if (source == MusicSourceType.NETEASE_CLOUD) {
                    isNetEasePluginInstalled()
                } else {
                    true
                },
                keepForMatching = desc.keepForMatching,
                pluginId = desc.pluginId,
                subtitle = desc.subtitle,
            )
        }

    @Synchronized
    fun listCustomPlugins(): List<CustomSourcePluginSummary> {
        if (!pluginDir.exists() || !pluginDir.isDirectory) return emptyList()
        val files = pluginDir.listFiles { file ->
            file.isFile && file.name.endsWith(".json", ignoreCase = true)
        } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                parseManifestObject(JSONObject(file.readText(Charsets.UTF_8)))
            }.getOrNull()
        }.sortedBy { it.id }
    }

    @Synchronized
    fun importPluginManifestJson(rawJson: String): Result<CustomSourcePluginSummary> =
        runCatching {
            val trimmed = rawJson.trim()
            require(trimmed.isNotEmpty()) { "Plugin manifest JSON must not be empty" }
            val obj = JSONObject(trimmed)
            val summary = parseManifestObject(obj)

            if (!pluginDir.exists() && !pluginDir.mkdirs() && !pluginDir.exists()) {
                throw IllegalStateException("Cannot create plugin directory: ${pluginDir.absolutePath}")
            }

            obj.put("id", summary.id)
            obj.put("name", summary.name)
            obj.put("version", summary.version)
            obj.put("author", summary.author)
            obj.put("apiBase", summary.apiBase)
            obj.put("enabled", summary.enabled)

            val outFile = File(pluginDir, sanitizePluginFileName(summary.id))
            outFile.writeText(obj.toString(2), Charsets.UTF_8)

            if (summary.id.equals(NETEASE_PLUGIN_ID, ignoreCase = true) ||
                summary.id.equals("netease", ignoreCase = true)
            ) {
                installNetEasePlugin()
            }
            summary
        }

    @Synchronized
    fun scanExternalPluginFolder(folder: File): Int {
        if (!folder.exists() || !folder.isDirectory) return 0
        val jsonFiles = folder.listFiles { file ->
            file.isFile && file.name.endsWith(".json", ignoreCase = true)
        }?.sortedBy { it.name } ?: return 0

        var importedCount = 0
        for (file in jsonFiles) {
            val imported = runCatching {
                val raw = file.readText(Charsets.UTF_8)
                importPluginManifestJson(raw).isSuccess
            }.getOrDefault(false)
            if (imported) {
                importedCount++
            }
        }
        return importedCount
    }

    @Synchronized
    fun removeCustomPlugin(pluginId: String): Boolean {
        val normalizedId = pluginId.trim()
        if (normalizedId.isEmpty()) return false

        var deleted = false
        if (pluginDir.exists() && pluginDir.isDirectory) {
            val directFile = File(pluginDir, sanitizePluginFileName(normalizedId))
            if (directFile.exists() && directFile.isFile) {
                deleted = directFile.delete() || deleted
            }
            val remaining = pluginDir.listFiles { file ->
                file.isFile && file.name.endsWith(".json", ignoreCase = true)
            }.orEmpty()
            for (file in remaining) {
                val matchesId = runCatching {
                    val obj = JSONObject(file.readText(Charsets.UTF_8))
                    obj.optCleanString("id").equals(normalizedId, ignoreCase = true)
                }.getOrDefault(false)
                if (matchesId) {
                    deleted = file.delete() || deleted
                }
            }
        }

        if (normalizedId.equals(NETEASE_PLUGIN_ID, ignoreCase = true)) {
            val wasInstalled = isNetEasePluginInstalled()
            uninstallNetEasePlugin()
            deleted = deleted || wasInstalled
        }
        return deleted
    }

    private fun parseManifestObject(obj: JSONObject): CustomSourcePluginSummary {
        val id = obj.optCleanString("id")
        val name = obj.optCleanString("name")
        require(id.isNotBlank()) { "Plugin manifest requires a non-blank 'id'" }
        require(name.isNotBlank()) { "Plugin manifest requires a non-blank 'name'" }

        val version = obj.optCleanString("version", "1.0.0")
        val author = obj.optCleanString("author", "Community")
        val apiBase = obj.optCleanString("apiBase")
        val enabled = if (obj.has("enabled") && !obj.isNull("enabled")) {
            obj.optBoolean("enabled", true)
        } else {
            true
        }

        return CustomSourcePluginSummary(
            id = id,
            name = name,
            version = version,
            author = author,
            apiBase = apiBase,
            enabled = enabled,
        )
    }

    companion object {
        const val NETEASE_PLUGIN_ID = "folium-netease"

        private const val PREFS_NAME = "folia_space_source_registry"
        private const val KEY_COMMUNITY_MODS_ENABLED = "community_mods_enabled"
        private const val KEY_NETEASE_PLUGIN_INSTALLED = "netease_plugin_installed"
        private const val KEY_ANONYMOUS_LYRIC_FALLBACK = "anonymous_lyric_fallback_enabled"

        val CANONICAL_ORDER: List<MusicSourceType> = listOf(
            MusicSourceType.QQ_MUSIC,
            MusicSourceType.KUGOU_MUSIC,
            MusicSourceType.NETEASE_CLOUD,
            MusicSourceType.LOCAL_DEVICE,
            MusicSourceType.NAVIDROME_SUBSONIC,
            MusicSourceType.PC_FOLIA_STAGE,
        )

        val SETTINGS_ORDER: List<MusicSourceType> = listOf(
            MusicSourceType.QQ_MUSIC,
            MusicSourceType.KUGOU_MUSIC,
            MusicSourceType.LOCAL_DEVICE,
            MusicSourceType.NAVIDROME_SUBSONIC,
            MusicSourceType.PC_FOLIA_STAGE,
            MusicSourceType.NETEASE_CLOUD,
        )

        fun create(ctx: Context): FoliaSourcePluginRegistry {
            val appCtx = ctx.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dir = File(appCtx.filesDir, "plugins")
            return FoliaSourcePluginRegistry(
                store = SharedPrefsRegistryStore(prefs),
                pluginDir = dir,
            )
        }

        private fun runStateKey(source: MusicSourceType): String = "run_state_${source.name}"

        private fun sanitizePluginFileName(id: String): String {
            val sanitized = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val safeStem = when (sanitized) {
                "", "." -> "_"
                ".." -> "__"
                else -> sanitized
            }
            return "$safeStem.json"
        }

        private fun descriptorFor(source: MusicSourceType): SourceDescriptor = when (source) {
            MusicSourceType.QQ_MUSIC -> SourceDescriptor(
                defaultRunState = SourceRunState.ENABLED,
                tier = SourceTier.BUILTIN_MOD,
                keepForMatching = true,
                subtitle = "内置主力音源 · musicu + QRC 逐字歌词",
            )
            MusicSourceType.KUGOU_MUSIC -> SourceDescriptor(
                defaultRunState = SourceRunState.ENABLED,
                tier = SourceTier.BUILTIN_MOD,
                keepForMatching = true,
                subtitle = "内置主力音源 · 签名搜索 + KRC 逐字歌词",
            )
            MusicSourceType.LOCAL_DEVICE -> SourceDescriptor(
                defaultRunState = SourceRunState.ENABLED,
                tier = SourceTier.CORE_HOST,
                keepForMatching = false,
                subtitle = "头显本地无损音频与内嵌封面 / 同名歌词",
            )
            MusicSourceType.DEMO_SHOWCASE -> SourceDescriptor(
                defaultRunState = SourceRunState.DISABLED,
                tier = SourceTier.CORE_HOST,
                keepForMatching = false,
                subtitle = "内置免网络逐字歌词与空间声场演示曲",
            )
            MusicSourceType.NAVIDROME_SUBSONIC -> SourceDescriptor(
                defaultRunState = SourceRunState.DISABLED,
                tier = SourceTier.CORE_HOST,
                keepForMatching = false,
                subtitle = "OpenSubsonic / Navidrome 私有曲库直连",
            )
            MusicSourceType.PC_FOLIA_STAGE -> SourceDescriptor(
                defaultRunState = SourceRunState.DISABLED,
                tier = SourceTier.CORE_HOST,
                keepForMatching = false,
                subtitle = "电脑端 Folia Stage 实时队列与逐字桥接",
            )
            MusicSourceType.NETEASE_CLOUD -> SourceDescriptor(
                defaultRunState = SourceRunState.DISABLED,
                tier = SourceTier.EXTERNAL_PLUGIN,
                keepForMatching = false,
                pluginId = NETEASE_PLUGIN_ID,
                subtitle = "社区音源模组 (folium-netease) · EAPI + YRC 逐字",
            )
        }
    }
}
