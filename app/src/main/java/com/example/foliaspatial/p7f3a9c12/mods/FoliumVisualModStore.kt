package com.example.foliaspatial.p7f3a9c12.mods

import android.content.Context
import com.example.foliaspatial.p7f3a9c12.model.FoliumModManifest
import com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModSurfaceOverride
import com.example.foliaspatial.p7f3a9c12.model.FoliumPicoSpatialMeta
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegisteredBackground
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegisteredStageLayer
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegisteredTuning
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegisteredVisualizer
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegistrySnapshot
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingField
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingOption
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingType
import com.example.foliaspatial.p7f3a9c12.model.FoliumSpatialMode
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.zip.ZipInputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-JVM unit-testable store for Tier 2 pure-frontend Folium visual mods
 * (custom lyric visualizers, custom backgrounds, and stage overlay layers).
 */
class FoliumVisualModStore(
    private val storageDir: File,
    private val asyncDiskWrites: Boolean = false,
) {
    private val diskWriter: ExecutorService? = if (asyncDiskWrites) {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "FoliaModStateDiskWriter").apply { isDaemon = true }
        }
    } else {
        null
    }

    val modsDir: File
        get() = File(storageDir, MODS_DIR_NAME)

    private val stateFile: File
        get() = File(storageDir, STATE_FILE_NAME)

    private val enabledFlags = LinkedHashMap<String, Boolean>()
    private val bundledSampleIds = LinkedHashSet<String>()
    private val paramsByScope = LinkedHashMap<String, LinkedHashMap<String, String>>()
    private val surfaceOverridesByMod = LinkedHashMap<String, FoliumModSurfaceOverride>()

    init {
        runCatching { storageDir.mkdirs() }
        runCatching { modsDir.mkdirs() }
        loadStateFromDisk()
    }

    @Synchronized
    fun listInstalledMods(): List<FoliumModManifest> {
        val dir = modsDir
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val children = dir.listFiles { f -> f.isDirectory } ?: return emptyList()
        return children.mapNotNull { modFolder ->
            val manifestFile = File(modFolder, "mod.json")
            if (!manifestFile.exists() || !manifestFile.isFile) return@mapNotNull null
            runCatching {
                val obj = JSONObject(manifestFile.readText(Charsets.UTF_8))
                val parsed = parseManifestJson(obj, modFolder).getOrNull() ?: return@mapNotNull null
                parsed.copy(
                    enabled = enabledFlags[parsed.id] ?: true,
                    isBundledSample = bundledSampleIds.contains(parsed.id),
                )
            }.getOrNull()
        }.sortedWith(compareBy<FoliumModManifest>({ !it.isBundledSample }, { it.name }, { it.id }))
    }

    @Synchronized
    fun setModEnabled(modId: String, enabled: Boolean) {
        if (!isValidModId(modId)) return
        enabledFlags[modId] = enabled
        persistStateToDisk()
    }

    @Synchronized
    fun uninstallMod(modId: String): Boolean {
        if (!isValidModId(modId)) return false
        val target = resolveSafeModDir(modId) ?: return false
        val deleted = if (target.exists()) target.deleteRecursively() else false
        enabledFlags.remove(modId)
        bundledSampleIds.remove(modId)
        surfaceOverridesByMod.remove(modId)
        // Clean scopes belonging to this mod (`visualizer:<modId>:...`, `background:<modId>:...`, `tuning:...`)
        paramsByScope.keys.removeAll { scope ->
            scope.startsWith("visualizer:$modId:") ||
                scope.startsWith("background:$modId:") ||
                scope.startsWith("tuning:$modId:") ||
                scope.startsWith("tuning:mod:$modId:")
        }
        persistStateToDisk()
        return deleted
    }

    @Synchronized
    fun getAllParams(): Map<String, Map<String, String>> =
        paramsByScope.mapValues { (_, inner) -> inner.toMap() }

    @Synchronized
    fun setParamValue(scope: String, key: String, value: String) {
        val cleanScope = scope.trim()
        val cleanKey = key.trim()
        if (cleanScope.isEmpty() || cleanKey.isEmpty()) return
        val inner = paramsByScope.getOrPut(cleanScope) { LinkedHashMap() }
        inner[cleanKey] = value
        persistStateToDisk()
    }

    @Synchronized
    fun resetParams(scope: String) {
        if (paramsByScope.remove(scope.trim()) != null) {
            persistStateToDisk()
        }
    }

    @Synchronized
    fun getSurfaceOverrides(): Map<String, FoliumModSurfaceOverride> =
        surfaceOverridesByMod.toMap()

    @Synchronized
    fun setSurfaceOverride(modId: String, override: FoliumModSurfaceOverride) {
        if (!isValidModId(modId)) return
        if (override == FoliumModSurfaceOverride.AUTO) {
            surfaceOverridesByMod.remove(modId)
        } else {
            surfaceOverridesByMod[modId] = override
        }
        persistStateToDisk()
    }

    @Synchronized
    fun installFromZipFile(zipFile: File): Result<FoliumModManifest> {
        if (!zipFile.exists() || !zipFile.isFile) {
            return Result.failure(IllegalArgumentException("找不到模组压缩包：${zipFile.name}"))
        }
        if (zipFile.length() > MAX_ZIP_BYTES) {
            return Result.failure(IllegalArgumentException("模组压缩包超过 32 MB 上限"))
        }

        val stagingRoot = File(storageDir, ".folium_stage_${UUID.randomUUID().toString().take(8)}")
        try {
            stagingRoot.mkdirs()
            val stagingCanonical = stagingRoot.canonicalPath + File.separator

            var entryCount = 0
            var totalBytes = 0L
            val buffer = ByteArray(16 * 1024)

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        return Result.failure(IllegalArgumentException("模组文件数量超过 500 个上限"))
                    }
                    val rawName = entry.name.replace('\\', '/')
                    if (!isSafeRelativeEntryPath(rawName.trimEnd('/'))) {
                        return Result.failure(SecurityException("检测到不安全的模组路径：$rawName"))
                    }
                    val cleanRel = rawName.trimStart('/')
                    if (cleanRel.isEmpty()) {
                        zis.closeEntry()
                        continue
                    }
                    val outFile = File(stagingRoot, cleanRel)
                    val outCanonical = outFile.canonicalPath
                    if (outCanonical != stagingRoot.canonicalPath && !outCanonical.startsWith(stagingCanonical)) {
                        return Result.failure(SecurityException("模组路径试图越界访问：$rawName"))
                    }

                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        var entryBytes = 0L
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                entryBytes += read
                                totalBytes += read
                                if (entryBytes > MAX_SINGLE_FILE_BYTES) {
                                    return Result.failure(IllegalArgumentException("单个模组文件超过 16 MB 上限：$cleanRel"))
                                }
                                if (totalBytes > MAX_EXTRACTED_BYTES) {
                                    return Result.failure(IllegalArgumentException("模组解压后总大小超过 32 MB 上限"))
                                }
                                fos.write(buffer, 0, read)
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            val modRoot = locateModRoot(stagingRoot)
                ?: return Result.failure(IllegalArgumentException("压缩包中未找到 mod.json 清单"))
            return commitStagedModRoot(modRoot, markBundled = false)
        } catch (t: Throwable) {
            return Result.failure(t)
        } finally {
            runCatching { stagingRoot.deleteRecursively() }
        }
    }

    @Synchronized
    fun installFromFolder(folder: File): Result<FoliumModManifest> {
        if (!folder.exists() || !folder.isDirectory) {
            return Result.failure(IllegalArgumentException("找不到模组目录：${folder.name}"))
        }
        val manifestFile = File(folder, "mod.json")
        if (!manifestFile.exists() || !manifestFile.isFile) {
            return Result.failure(IllegalArgumentException("目录中缺少 mod.json：${folder.name}"))
        }

        val stagingRoot = File(storageDir, ".folium_stage_${UUID.randomUUID().toString().take(8)}")
        try {
            stagingRoot.mkdirs()
            val folderCanonical = folder.canonicalPath + File.separator
            var fileCount = 0
            var totalBytes = 0L
            for (src in folder.walkTopDown()) {
                if (src == folder) continue
                if (Files.isSymbolicLink(src.toPath())) {
                    return Result.failure(SecurityException("拒绝包含符号链接的模组：${src.name}"))
                }
                val srcCanonical = src.canonicalPath
                if (!srcCanonical.startsWith(folderCanonical)) {
                    return Result.failure(SecurityException("模组文件超出目录边界：${src.name}"))
                }
                val rel = src.relativeTo(folder).path.replace('\\', '/')
                if (!isSafeRelativeEntryPath(rel)) {
                    return Result.failure(SecurityException("检测到不安全的模组文件名：$rel"))
                }
                val dst = File(stagingRoot, rel)
                if (src.isDirectory) {
                    dst.mkdirs()
                } else {
                    fileCount++
                    if (fileCount > MAX_ENTRIES) {
                        return Result.failure(IllegalArgumentException("模组文件数量超过 500 个上限"))
                    }
                    val size = src.length()
                    totalBytes += size
                    if (size > MAX_SINGLE_FILE_BYTES || totalBytes > MAX_EXTRACTED_BYTES) {
                        return Result.failure(IllegalArgumentException("模组体积超过安全上限（32 MB）"))
                    }
                    dst.parentFile?.mkdirs()
                    src.copyTo(dst, overwrite = true)
                }
            }
            return commitStagedModRoot(stagingRoot, markBundled = false)
        } catch (t: Throwable) {
            return Result.failure(t)
        } finally {
            runCatching { stagingRoot.deleteRecursively() }
        }
    }

    @Synchronized
    fun scanAndImportFromExternalDir(externalDir: File): List<Result<FoliumModManifest>> {
        if (!externalDir.exists() || !externalDir.isDirectory) return emptyList()
        val results = mutableListOf<Result<FoliumModManifest>>()
        val items = externalDir.listFiles()?.sortedBy { it.name.lowercase() }.orEmpty()
        for (item in items) {
            when {
                item.isFile && item.name.endsWith(".zip", ignoreCase = true) ->
                    results.add(installFromZipFile(item))
                item.isDirectory && File(item, "mod.json").isFile ->
                    results.add(installFromFolder(item))
            }
        }
        return results
    }

    @Synchronized
    fun installBuiltInSamples(): List<FoliumModManifest> {
        val installed = mutableListOf<FoliumModManifest>()
        val samples = listOf(
            Triple(SAMPLE_AURORA_ID, SAMPLE_AURORA_MANIFEST, SAMPLE_AURORA_CLIENT),
            Triple(SAMPLE_NEBULA_BG_ID, SAMPLE_NEBULA_BG_MANIFEST, SAMPLE_NEBULA_BG_CLIENT),
            Triple(SAMPLE_FRAME_LAYER_ID, SAMPLE_FRAME_LAYER_MANIFEST, SAMPLE_FRAME_LAYER_CLIENT),
        )
        for ((id, manifestJson, clientJs) in samples) {
            val target = resolveSafeModDir(id) ?: continue
            target.mkdirs()
            File(target, "mod.json").writeText(manifestJson, Charsets.UTF_8)
            File(target, "client.mjs").writeText(clientJs, Charsets.UTF_8)
            enabledFlags[id] = true
            bundledSampleIds.add(id)
            runCatching {
                parseManifestJson(JSONObject(manifestJson), target).getOrNull()?.let {
                    installed.add(it.copy(enabled = true, isBundledSample = true))
                }
            }
        }
        persistStateToDisk()
        return installed
    }

    @Synchronized
    fun buildBootstrapJson(
        visualModsEnabled: Boolean,
        activeModVizId: String?,
        activeModBgId: String?,
        perfMode: com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode =
            com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode.BALANCED,
    ): String {
        val modsArr = JSONArray()
        if (visualModsEnabled) {
            for (m in listInstalledMods()) {
                if (!m.enabled) continue
                val modObj = JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("version", m.version)
                    .put("author", m.author)
                    .put("folium", m.foliumVersion)
                    .put("client", m.clientEntry)
                    .put("preview", m.previewPath ?: JSONObject.NULL)
                    .put("surfaceOverride", (surfaceOverridesByMod[m.id] ?: FoliumModSurfaceOverride.AUTO).id)
                serializeFoliaSpaceMeta(m.foliaSpace)?.let { modObj.put("foliaSpace", it) }
                modsArr.put(modObj)
            }
        }
        val paramsObj = JSONObject()
        for ((scope, kv) in paramsByScope) {
            val inner = JSONObject()
            for ((k, v) in kv) inner.put(k, v)
            paramsObj.put(scope, inner)
        }
        val perfObj = JSONObject()
            .put("mode", perfMode.id)
            .put("dprScale", perfMode.dprScale.toDouble())
            .put("renderQuality", perfMode.renderQuality)
            .put("maxFps", perfMode.maxFps)
            .put("shadowBlurScale", perfMode.shadowBlurScale.toDouble())
            .put("disableWebGlAntialias", perfMode.disableWebGlAntialias)
            .put("simplifyCssFilters", perfMode.simplifyCssFilters)
        return JSONObject()
            .put("enabled", visualModsEnabled)
            .put("activeVisualizerId", activeModVizId ?: JSONObject.NULL)
            .put("activeBackgroundId", activeModBgId ?: JSONObject.NULL)
            .put("perfProfile", perfObj)
            .put("mods", modsArr)
            .put("params", paramsObj)
            .toString()
    }

    private fun commitStagedModRoot(modRoot: File, markBundled: Boolean): Result<FoliumModManifest> {
        val manifestFile = File(modRoot, "mod.json")
        if (!manifestFile.exists() || !manifestFile.isFile) {
            return Result.failure(IllegalArgumentException("缺少 mod.json 清单文件"))
        }
        val manifestObj = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val parsed = parseManifestJson(manifestObj, modRoot).getOrElse { return Result.failure(it) }

        val targetDir = resolveSafeModDir(parsed.id)
            ?: return Result.failure(IllegalArgumentException("无效的模组 ID：${parsed.id}"))
        if (!modsDir.exists()) modsDir.mkdirs()

        val backupDir = File(storageDir, ".folium_backup_${parsed.id}")
        runCatching { if (backupDir.exists()) backupDir.deleteRecursively() }
        if (targetDir.exists()) {
            targetDir.renameTo(backupDir)
        }
        val moved = moveDirectory(modRoot, targetDir)
        if (!moved) {
            // Fallback copy
            runCatching {
                modRoot.copyRecursively(targetDir, overwrite = true)
            }.onFailure { err ->
                if (backupDir.exists()) backupDir.renameTo(targetDir)
                return Result.failure(err)
            }
        }
        runCatching { if (backupDir.exists()) backupDir.deleteRecursively() }

        enabledFlags[parsed.id] = true
        if (markBundled) bundledSampleIds.add(parsed.id) else bundledSampleIds.remove(parsed.id)
        persistStateToDisk()
        return Result.success(parsed.copy(enabled = true, isBundledSample = markBundled))
    }

    private fun moveDirectory(src: File, dst: File): Boolean =
        runCatching {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING)
            true
        }.getOrDefault(false) || src.renameTo(dst)

    private fun locateModRoot(stagingRoot: File): File? {
        if (File(stagingRoot, "mod.json").isFile) return stagingRoot
        val topEntries = stagingRoot.listFiles().orEmpty()
        val dirs = topEntries.filter { it.isDirectory }
        if (dirs.size == 1 && topEntries.none { it.isFile }) {
            val nested = dirs.first()
            if (File(nested, "mod.json").isFile) return nested
        }
        return null
    }

    internal fun resolveModDir(modId: String): File? = resolveSafeModDir(modId)

    private fun resolveSafeModDir(modId: String): File? {
        if (!isValidModId(modId)) return null
        val candidate = File(modsDir, modId)
        val rootCanonical = modsDir.canonicalPath + File.separator
        return if (candidate.canonicalPath.startsWith(rootCanonical)) candidate else null
    }

    private fun parseManifestJson(obj: JSONObject, modRoot: File): Result<FoliumModManifest> {
        val id = obj.optString("id", "").trim().lowercase()
        if (!isValidModId(id)) {
            return Result.failure(IllegalArgumentException("mod.json 中的 id 格式无效（需为小写字母/数字/连字符）：$id"))
        }
        val mainEntry = obj.optString("main", "").trim()
        val hasSources = obj.has("sources") && !obj.isNull("sources")
        val clientRaw = obj.optString("client", "").trim().replace('\\', '/').removePrefix("./")
        val perms = FoliumMarketplaceClient.extractStringList(obj.opt("permissions"))
        val depends = FoliumMarketplaceClient.extractDependsList(obj.opt("depends"))
        val category = obj.optString("category", "").trim().ifBlank { null }
        val compat = FoliumMarketplaceClient.evaluateCompatibility(
            hasClient = clientRaw.isNotEmpty(),
            hasMain = mainEntry.isNotEmpty(),
            category = category,
            permissions = perms,
            depends = depends,
            hasSources = hasSources,
        )
        if (compat.level == com.example.foliaspatial.p7f3a9c12.model.FoliumCompatibilityLevel.INCOMPATIBLE) {
            return Result.failure(IllegalArgumentException("模组不兼容：${compat.reason}"))
        }
        if (!isSafeRelativeEntryPath(clientRaw)) {
            return Result.failure(SecurityException("client 入口路径不安全：$clientRaw"))
        }
        val clientFile = File(modRoot, clientRaw)
        val rootCanonical = modRoot.canonicalPath + File.separator
        if (!clientFile.canonicalPath.startsWith(rootCanonical) || !clientFile.isFile) {
            return Result.failure(IllegalArgumentException("找不到 client 入口文件：$clientRaw"))
        }

        val previewRaw = obj.optString("preview", "").trim().replace('\\', '/').removePrefix("./")
        val explicitPreview = previewRaw.takeIf { rel ->
            if (rel.isEmpty() || !isSafeRelativeEntryPath(rel)) return@takeIf false
            val f = File(modRoot, rel)
            f.canonicalPath.startsWith(rootCanonical) && f.isFile && f.length() > 0L
        }
        val safePreview = explicitPreview ?: AUTO_PREVIEW_CANDIDATES.firstOrNull { candidate ->
            val f = File(modRoot, candidate)
            f.canonicalPath.startsWith(rootCanonical) && f.isFile && f.length() > 0L
        }

        val foliaSpaceMeta = parseFoliaSpaceMeta(obj.optJSONObject("foliaSpace"), modRoot)

        return Result.success(
            FoliumModManifest(
                id = id,
                name = obj.optString("name", "").trim().ifBlank { id },
                version = obj.optString("version", "").trim().ifBlank { "1.0.0" },
                author = obj.optString("author", "").trim().ifBlank { "Community" },
                description = obj.optString("description", "").trim(),
                foliumVersion = obj.optInt("folium", 1).coerceIn(1, 2),
                clientEntry = clientRaw,
                previewPath = safePreview,
                enabled = true,
                foliaSpace = foliaSpaceMeta,
            ),
        )
    }

    private fun loadStateFromDisk() {
        val file = stateFile
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            root.optJSONObject("enabled")?.let { enObj ->
                val keys = enObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    enabledFlags[k] = enObj.optBoolean(k, true)
                }
            }
            root.optJSONArray("bundledSamples")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "").trim()
                    if (id.isNotEmpty()) bundledSampleIds.add(id)
                }
            }
            root.optJSONObject("params")?.let { pObj ->
                val scopes = pObj.keys()
                while (scopes.hasNext()) {
                    val scope = scopes.next()
                    val innerObj = pObj.optJSONObject(scope) ?: continue
                    val map = LinkedHashMap<String, String>()
                    val keys = innerObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        map[k] = innerObj.optString(k, "")
                    }
                    if (map.isNotEmpty()) paramsByScope[scope] = map
                }
            }
            root.optJSONObject("surfaceOverrides")?.let { oObj ->
                val keys = oObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().trim()
                    val ov = FoliumModSurfaceOverride.fromId(oObj.optString(k, ""))
                    if (k.isNotEmpty() && ov != FoliumModSurfaceOverride.AUTO) {
                        surfaceOverridesByMod[k] = ov
                    }
                }
            }
        }
    }

    private fun persistStateToDisk() {
        val enabledSnapshot = LinkedHashMap(enabledFlags)
        val bundledSnapshot = bundledSampleIds.toList()
        val paramsSnapshot = paramsByScope.mapValues { (_, kv) -> LinkedHashMap(kv) }
        val overridesSnapshot = LinkedHashMap(surfaceOverridesByMod)

        val writeTask: () -> Unit = {
            runCatching {
                if (!storageDir.exists()) storageDir.mkdirs()
                val enObj = JSONObject()
                for ((k, v) in enabledSnapshot) enObj.put(k, v)
                val samplesArr = JSONArray()
                for (id in bundledSnapshot) samplesArr.put(id)
                val pObj = JSONObject()
                for ((scope, kv) in paramsSnapshot) {
                    val inner = JSONObject()
                    for ((k, v) in kv) inner.put(k, v)
                    pObj.put(scope, inner)
                }
                val ovObj = JSONObject()
                for ((modId, ov) in overridesSnapshot) {
                    if (ov != FoliumModSurfaceOverride.AUTO) ovObj.put(modId, ov.id)
                }
                val root = JSONObject()
                    .put("version", 1)
                    .put("enabled", enObj)
                    .put("bundledSamples", samplesArr)
                    .put("params", pObj)
                    .put("surfaceOverrides", ovObj)
                val tmp = File(storageDir, "$STATE_FILE_NAME.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                val moved = runCatching {
                    Files.move(tmp.toPath(), stateFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                }.isSuccess
                if (!moved) {
                    runCatching {
                        Files.move(tmp.toPath(), stateFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }.onFailure {
                        if (stateFile.exists()) stateFile.delete()
                        tmp.renameTo(stateFile)
                    }
                }
            }
        }
        val executor = diskWriter
        if (executor == null) {
            writeTask()
        } else {
            runCatching { executor.execute(writeTask) }
        }
    }

    companion object {
        const val MODS_DIR_NAME = "folium_mods"
        const val STATE_FILE_NAME = "folium_mods_state.json"
        const val MAX_ZIP_BYTES = 32L * 1024L * 1024L
        const val MAX_EXTRACTED_BYTES = 32L * 1024L * 1024L
        const val MAX_SINGLE_FILE_BYTES = 16L * 1024L * 1024L
        const val MAX_ENTRIES = 500

        const val SAMPLE_AURORA_ID = "sample-aurora-visualizer"
        const val SAMPLE_NEBULA_BG_ID = "sample-nebula-bg"
        const val SAMPLE_FRAME_LAYER_ID = "sample-cinematic-frame"

        private val MOD_ID_REGEX = Regex("^[a-z0-9][a-z0-9_-]{1,63}$")
        val AUTO_PREVIEW_CANDIDATES: List<String> = listOf(
            "preview.jpg",
            "preview.png",
            "preview.webp",
            "cover.jpg",
        )

        fun isValidModId(id: String): Boolean = MOD_ID_REGEX.matches(id.trim())

        fun isSafeRelativeEntryPath(path: String): Boolean {
            if (path.isEmpty()) return false
            if (path.startsWith("/") || path.startsWith("\\")) return false
            if (path.contains('\\') || path.contains(':') || path.contains('\u0000')) return false
            for (ch in path) {
                if (ch.code < 0x20 || ch.code == 0x7F) return false
            }
            val segments = path.split('/')
            return segments.none { it == ".." || it == "." || it.isEmpty() }
        }

        fun ensureModsDir(context: Context): File =
            File(context.filesDir, MODS_DIR_NAME).apply { if (!exists()) mkdirs() }

        fun create(context: Context): FoliumVisualModStore =
            FoliumVisualModStore(context.filesDir, asyncDiskWrites = true)

        fun parseFoliaSpaceMeta(
            obj: JSONObject?,
            modRoot: File? = null,
        ): FoliumPicoSpatialMeta? {
            if (obj == null) return null
            val specVersion = obj.optInt("specVersion", 1).coerceAtLeast(1)
            val picoOptimized = obj.optBoolean("picoOptimized", false)
            val spatialMode = FoliumSpatialMode.fromId(obj.optString("spatialMode", ""))
            val companionSupported = if (obj.has("companionSupported") && !obj.isNull("companionSupported")) {
                obj.optBoolean("companionSupported")
            } else {
                null
            }
            val rawTier = obj.optString("recommendedPerfTier", "").trim().lowercase()
            val recommendedPerfTier = FoliumModPerformanceMode.entries
                .firstOrNull { it.id == rawTier }
                ?.id
            val maxDpr = if (obj.has("maxDpr") && !obj.isNull("maxDpr")) {
                val num = obj.optDouble("maxDpr", Double.NaN)
                if (num.isFinite()) num.toFloat().coerceIn(0.5f, 2.0f) else null
            } else {
                null
            }
            val safeMarginPct = if (obj.has("safeMarginPct") && !obj.isNull("safeMarginPct")) {
                val num = obj.optDouble("safeMarginPct", Double.NaN)
                if (num.isFinite()) num.toInt().coerceIn(0, 20) else null
            } else {
                null
            }
            val rawSceneAsset = obj.optString("sceneAsset", "").trim().replace('\\', '/').removePrefix("./")
            val sceneAsset = rawSceneAsset.takeIf { rel ->
                if (rel.isEmpty() || !isSafeRelativeEntryPath(rel)) return@takeIf false
                if (modRoot == null) return@takeIf true
                val f = File(modRoot, rel)
                val rootCanon = modRoot.canonicalPath + File.separator
                f.canonicalPath.startsWith(rootCanon)
            }
            return FoliumPicoSpatialMeta(
                specVersion = specVersion,
                picoOptimized = picoOptimized,
                spatialMode = spatialMode,
                companionSupported = companionSupported,
                recommendedPerfTier = recommendedPerfTier,
                maxDpr = maxDpr,
                safeMarginPct = safeMarginPct,
                sceneAsset = sceneAsset,
            )
        }

        fun serializeFoliaSpaceMeta(meta: FoliumPicoSpatialMeta?): JSONObject? {
            if (meta == null) return null
            val obj = JSONObject()
                .put("specVersion", meta.specVersion)
                .put("picoOptimized", meta.picoOptimized)
            meta.spatialMode?.let { obj.put("spatialMode", it.id) }
            meta.companionSupported?.let { obj.put("companionSupported", it) }
            meta.recommendedPerfTier?.let { obj.put("recommendedPerfTier", it) }
            meta.maxDpr?.let { obj.put("maxDpr", it.toDouble()) }
            meta.safeMarginPct?.let { obj.put("safeMarginPct", it) }
            meta.sceneAsset?.let { obj.put("sceneAsset", it) }
            return obj
        }

        private fun parseSettingsSchema(arr: JSONArray?): List<FoliumSettingField> {
            if (arr == null) return emptyList()
            val out = mutableListOf<FoliumSettingField>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("key", "").trim()
                if (key.isEmpty()) continue
                val typeRaw = obj.optString("type", "number").trim().lowercase()
                val type = when (typeRaw) {
                    "boolean", "bool", "switch" -> FoliumSettingType.BOOLEAN
                    "select", "enum" -> FoliumSettingType.SELECT
                    "color" -> FoliumSettingType.COLOR
                    "string", "text" -> FoliumSettingType.STRING
                    else -> FoliumSettingType.NUMBER
                }
                val options = mutableListOf<FoliumSettingOption>()
                obj.optJSONArray("options")?.let { optArr ->
                    for (j in 0 until optArr.length()) {
                        val optObj = optArr.optJSONObject(j) ?: continue
                        val v = optObj.optString("value", "").trim()
                        if (v.isEmpty()) continue
                        val l = optObj.optString("label", v).trim().ifBlank { v }
                        options.add(FoliumSettingOption(v, l))
                    }
                }
                val defaultVal = when {
                    obj.has("defaultValue") && !obj.isNull("defaultValue") -> obj.opt("defaultValue")?.toString().orEmpty()
                    type == FoliumSettingType.BOOLEAN -> "false"
                    type == FoliumSettingType.SELECT -> options.firstOrNull()?.value.orEmpty()
                    else -> obj.optDouble("min", 0.0).toString()
                }
                out.add(
                    FoliumSettingField(
                        key = key,
                        type = type,
                        label = obj.optString("label", key).trim().ifBlank { key },
                        description = obj.optString("description", "").trim(),
                        min = obj.optDouble("min", 0.0).toFloat(),
                        max = obj.optDouble("max", 1.0).toFloat().coerceAtLeast(obj.optDouble("min", 0.0).toFloat() + 0.01f),
                        step = obj.optDouble("step", 0.05).toFloat().coerceAtLeast(0.001f),
                        defaultValue = defaultVal,
                        options = options,
                    ),
                )
            }
            return out
        }

        fun parseRegistrySnapshotJson(rawJson: String): FoliumRegistrySnapshot {
            if (rawJson.isBlank()) return FoliumRegistrySnapshot()
            return runCatching {
                val root = JSONObject(rawJson)
                val vizList = mutableListOf<FoliumRegisteredVisualizer>()
                root.optJSONArray("visualizers")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val fullId = o.optString("fullId", "").trim()
                        if (fullId.isEmpty()) continue
                        vizList.add(
                            FoliumRegisteredVisualizer(
                                fullId = fullId,
                                modId = o.optString("modId", "").trim(),
                                localId = o.optString("localId", "").trim(),
                                label = o.optString("label", fullId).trim().ifBlank { fullId },
                                order = o.optInt("order", 500),
                                hostBackground = o.optBoolean("hostBackground", true),
                                previewUrl = o.optString("previewUrl", "").trim().ifBlank { null },
                                settings = parseSettingsSchema(o.optJSONArray("settings")),
                                foliaSpace = parseFoliaSpaceMeta(o.optJSONObject("foliaSpace")),
                            ),
                        )
                    }
                }
                val bgList = mutableListOf<FoliumRegisteredBackground>()
                root.optJSONArray("backgrounds")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val fullId = o.optString("fullId", "").trim()
                        if (fullId.isEmpty()) continue
                        bgList.add(
                            FoliumRegisteredBackground(
                                fullId = fullId,
                                modId = o.optString("modId", "").trim(),
                                localId = o.optString("localId", "").trim(),
                                label = o.optString("label", fullId).trim().ifBlank { fullId },
                                order = o.optInt("order", 500),
                                settings = parseSettingsSchema(o.optJSONArray("settings")),
                            ),
                        )
                    }
                }
                val layerList = mutableListOf<FoliumRegisteredStageLayer>()
                root.optJSONArray("stageLayers")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val fullId = o.optString("fullId", "").trim()
                        if (fullId.isEmpty()) continue
                        layerList.add(
                            FoliumRegisteredStageLayer(
                                fullId = fullId,
                                modId = o.optString("modId", "").trim(),
                                localId = o.optString("localId", "").trim(),
                                slot = o.optString("slot", "player.stage.front").trim(),
                                order = o.optInt("order", 500),
                            ),
                        )
                    }
                }
                val tuningList = mutableListOf<FoliumRegisteredTuning>()
                root.optJSONArray("tunings")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val fullId = o.optString("fullId", "").trim()
                        if (fullId.isEmpty()) continue
                        tuningList.add(
                            FoliumRegisteredTuning(
                                fullId = fullId,
                                modId = o.optString("modId", "").trim(),
                                localId = o.optString("localId", "").trim(),
                                target = o.optString("target", "").trim(),
                                label = o.optString("label", fullId).trim().ifBlank { fullId },
                                settings = parseSettingsSchema(o.optJSONArray("settings")),
                            ),
                        )
                    }
                }
                val errMap = LinkedHashMap<String, String>()
                root.optJSONObject("modErrors")?.let { eObj ->
                    val keys = eObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val msg = eObj.optString(k, "").trim()
                        if (msg.isNotEmpty()) errMap[k] = msg
                    }
                }
                FoliumRegistrySnapshot(
                    visualizers = vizList.sortedWith(compareBy({ it.order }, { it.fullId })),
                    backgrounds = bgList.sortedWith(compareBy({ it.order }, { it.fullId })),
                    stageLayers = layerList.sortedWith(compareBy({ it.order }, { it.fullId })),
                    tunings = tuningList.sortedWith(compareBy({ it.target }, { it.fullId })),
                    modErrors = errMap,
                )
            }.getOrDefault(FoliumRegistrySnapshot())
        }

        // --- Built-in Pure-ESM Folium Showcase Mods ---

        private const val SAMPLE_AURORA_MANIFEST = """{
  "folium": 1,
  "id": "sample-aurora-visualizer",
  "name": "虹光歌词（官方样例）",
  "version": "1.1.0",
  "author": "Folia Space",
  "description": "移植自上游 sample-aurora-visualizer 并按 foliaSpace v1 规范适配 PICO 立体景深与悬浮歌词：居中展示当前句并逐字虹光扫过。",
  "client": "client.mjs",
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "spatialMode": "transparent-layer",
    "companionSupported": true,
    "recommendedPerfTier": "balanced",
    "maxDpr": 1.5,
    "safeMarginPct": 9
  }
}"""

        private const val SAMPLE_AURORA_CLIENT = """
const buildCharTimings = (line) => {
  const timings = [];
  if (line.words && line.words.length > 0) {
    line.words.forEach((word) => {
      const chars = Array.from(String(word.text || ''));
      if (chars.length === 0) return;
      const duration = Math.max(0.001, word.endTime - word.startTime);
      chars.forEach((char, index) => {
        timings.push({
          char,
          start: word.startTime + (duration * index) / chars.length,
          end: word.startTime + (duration * (index + 1)) / chars.length,
        });
      });
    });
    return timings;
  }
  const chars = Array.from(String(line.fullText || ''));
  const duration = Math.max(0.001, line.endTime - line.startTime);
  return chars.map((char, index) => ({
    char,
    start: line.startTime + (duration * index) / Math.max(1, chars.length),
    end: line.startTime + (duration * (index + 1)) / Math.max(1, chars.length),
  }));
};

const mountAurora = (folium, container, ctx) => {
  const pico = ctx.foliaSpace || null;
  const safeMargin = pico && isFinite(Number(pico.safeMarginPct)) ? Number(pico.safeMarginPct) : 9;
  const scenePad = pico && (pico.stageSceneMode === 'heart' || pico.stageSceneMode === 'circle') ? 5 : 0;
  const shell = document.createElement('div');
  shell.style.cssText = 'position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:14px;padding:0 ' + (safeMargin + scenePad) + '%;box-sizing:border-box;overflow:hidden;pointer-events:none;';

  const songBadge = document.createElement('div');
  songBadge.style.cssText = 'font-size:13px;letter-spacing:0.18em;text-transform:uppercase;opacity:0.62;';
  const lineBox = document.createElement('div');
  lineBox.style.cssText = 'max-width:100%;text-align:center;line-height:1.35;letter-spacing:0.04em;';
  const subBox = document.createElement('div');
  subBox.style.cssText = 'max-width:85%;text-align:center;font-size:18px;letter-spacing:0.03em;opacity:0.78;';
  shell.appendChild(songBadge);
  shell.appendChild(lineBox);
  shell.appendChild(subBox);
  container.appendChild(shell);

  let dimColor = 'rgba(255,255,255,0.28)';
  let glowMul = 1.0;

  const applyTheme = () => {
    const theme = ctx.getTheme();
    const s = ctx.getSettings() || {};
    const fontScale = Number(s.fontScale) || 1.0;
    glowMul = Number(s.glowIntensity) || 1.0;
    const basePx = 56 * (ctx.getDisplay().lyricsFontScale || 1.0) * fontScale;
    lineBox.style.fontFamily = folium.theme.resolveFontStack(theme);
    lineBox.style.fontWeight = String(folium.theme.resolveFontWeight(theme, 600));
    lineBox.style.fontSize = basePx.toFixed(1) + 'px';
    subBox.style.fontFamily = folium.theme.resolveTranslationFontStack(theme);
    subBox.style.color = theme.secondaryColor || (theme.isDaylight ? '#475569' : '#cbd5e1');
    songBadge.style.color = theme.accentColor || '#7dd3fc';
    songBadge.textContent = ctx.song && ctx.song.title ? (ctx.song.title + (ctx.song.artist ? ' · ' + ctx.song.artist : '')) : '';
    dimColor = theme.isDaylight ? 'rgba(15,23,42,0.24)' : 'rgba(255,255,255,0.28)';
  };

  let spans = [];
  let renderedIndex = -2;
  const renderLine = (index) => {
    renderedIndex = index;
    lineBox.replaceChildren();
    spans = [];
    const line = index >= 0 ? ctx.lines[index] : null;
    if (!line) {
      subBox.textContent = '';
      return;
    }
    buildCharTimings(line).forEach(({ char, start, end }) => {
      const span = document.createElement('span');
      span.textContent = char;
      span.style.cssText = 'display:inline-block;white-space:pre;transition:none;';
      lineBox.appendChild(span);
      spans.push({ el: span, start, end });
    });
    subBox.textContent = line.translation || line.romanization || '';
  };

  const paint = (timeSec) => {
    const idx = ctx.getLineIndex();
    if (idx !== renderedIndex) renderLine(idx);
    const pulse = ctx.audio ? ctx.audio.getPower() : 0;
    for (let i = 0; i < spans.length; i++) {
      const item = spans[i];
      const t = (timeSec - item.start) / Math.max(0.001, item.end - item.start);
      const clamped = Math.min(1, Math.max(0, t));
      const hue = Math.round(((item.start % 4) * 70 + clamped * 44) % 360);
      if (clamped <= 0) {
        item.el.style.color = dimColor;
        item.el.style.textShadow = 'none';
        item.el.style.transform = 'none';
      } else {
        item.el.style.color = 'hsl(' + hue + ' 92% ' + (60 + clamped * 14).toFixed(1) + '%)';
        const glow = (8 + clamped * 14 + pulse * 10) * glowMul;
        item.el.style.textShadow = '0 0 ' + glow.toFixed(1) + 'px hsl(' + hue + ' 90% 65% / 0.72)';
        item.el.style.transform = clamped < 1 ? 'translateY(-3px) scale(1.04)' : 'none';
      }
    }
  };

  applyTheme();
  paint(ctx.lyricTime.get());
  ctx.onLyricTime(paint);
  ctx.onChange(() => {
    applyTheme();
    paint(ctx.lyricTime.get());
  });

  return () => {
    shell.remove();
    spans = [];
  };
};

export default function activate(folium) {
  folium.registries.visualizers.register({
    id: 'aurora-text',
    label: { 'zh-CN': '虹光', en: 'Aurora' },
    order: 420,
    hostLayers: { background: true },
    settings: [
      { key: 'fontScale', type: 'number', label: { 'zh-CN': '字号缩放', en: 'Font scale' }, min: 0.7, max: 1.4, step: 0.05, defaultValue: 1.0 },
      { key: 'glowIntensity', type: 'number', label: { 'zh-CN': '虹光辉光', en: 'Glow' }, min: 0.2, max: 1.6, step: 0.05, defaultValue: 1.0 },
    ],
    mount: (container, ctx) => mountAurora(folium, container, ctx),
  });
}
"""

        private const val SAMPLE_NEBULA_BG_MANIFEST = """{
  "folium": 2,
  "id": "sample-nebula-bg",
  "name": "星尘极光背景（官方样例）",
  "version": "1.1.0",
  "author": "Folia Space",
  "description": "音频律动驱动的 Canvas2D 极光丝带与漫游星尘背景模组（已按 foliaSpace v1 规范限幅 DPR）。",
  "client": "client.mjs",
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "recommendedPerfTier": "balanced",
    "maxDpr": 1.25
  }
}"""

        private const val SAMPLE_NEBULA_BG_CLIENT = """
const mountNebula = (folium, container, ctx) => {
  const canvas = document.createElement('canvas');
  canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;pointer-events:none;';
  container.appendChild(canvas);
  const g = canvas.getContext('2d');

  let w = 1280;
  let h = 720;
  const resize = () => {
    const r = container.getBoundingClientRect();
    w = Math.max(2, Math.floor(r.width || window.innerWidth || 1280));
    h = Math.max(2, Math.floor(r.height || window.innerHeight || 720));
    canvas.width = Math.max(2, Math.floor(w * 0.65));
    canvas.height = Math.max(2, Math.floor(h * 0.65));
  };
  resize();
  ctx.onResize(resize);

  const stars = Array.from({ length: 48 }, (_, i) => ({
    x: ((i * 73.13) % 100) / 100,
    y: ((i * 39.71) % 100) / 100,
    r: 0.8 + (i % 4) * 0.55,
    sp: 0.008 + (i % 5) * 0.004,
    ph: i * 1.17,
  }));

  let phase = 0;
  let lastTs = 0;
  const draw = (ts) => {
    if (!g) return;
    const dt = lastTs > 0 ? Math.min(0.08, Math.max(0.004, (ts - lastTs) / 1000)) : 0.016;
    lastTs = ts;
    const s = ctx.getSettings() || {};
    const speed = Number(s.speed) || 1.0;
    const density = Number(s.density) || 1.0;
    const paused = ctx.isPaused();
    const bands = ctx.audio ? ctx.audio.getBands() : { bass: 0, mid: 0, treble: 0 };
    const beat = ctx.audio ? ctx.audio.getPower() : 0;
    if (!paused) phase += dt * speed * (0.65 + beat * 0.9);

    const theme = ctx.getTheme();
    const cw = canvas.width;
    const ch = canvas.height;
    g.fillStyle = theme.backgroundColor || '#0d1022';
    g.fillRect(0, 0, cw, ch);

    const accent = theme.accentColor || '#7dd3fc';
    const secondary = theme.secondaryColor || '#a78bfa';

    // Aurora ribbons
    const ribbonCount = Math.max(2, Math.min(5, Math.round(3 * density)));
    for (let i = 0; i < ribbonCount; i++) {
      const yBase = ch * (0.28 + i * 0.17);
      const amp = ch * (0.09 + bands.bass * 0.08 + i * 0.02);
      const grad = g.createLinearGradient(0, yBase - amp, cw, yBase + amp);
      grad.addColorStop(0, 'rgba(0,0,0,0)');
      grad.addColorStop(0.35, i % 2 === 0 ? accent : secondary);
      grad.addColorStop(0.7, i % 2 === 0 ? secondary : accent);
      grad.addColorStop(1, 'rgba(0,0,0,0)');
      g.save();
      g.globalAlpha = theme.isDaylight ? (0.14 + beat * 0.10) : (0.22 + beat * 0.14);
      g.beginPath();
      g.moveTo(0, yBase);
      for (let x = 0; x <= cw; x += Math.max(16, cw / 28)) {
        const nx = x / cw;
        const y = yBase + Math.sin(nx * 5.2 + phase + i * 1.6) * amp + Math.cos(nx * 9.0 - phase * 0.7 + i) * amp * 0.35;
        g.lineTo(x, y);
      }
      g.lineTo(cw, ch);
      g.lineTo(0, ch);
      g.closePath();
      g.fillStyle = grad;
      g.fill();
      g.restore();
    }

    // Drifting stardust
    const count = Math.min(stars.length, Math.round(28 * density));
    g.fillStyle = theme.isDaylight ? 'rgba(30,41,59,0.22)' : 'rgba(255,255,255,0.65)';
    for (let i = 0; i < count; i++) {
      const st = stars[i];
      const sx = ((st.x + phase * st.sp) % 1) * cw;
      const sy = st.y * ch + Math.sin(phase * 1.3 + st.ph) * 8;
      const tw = 0.45 + 0.55 * Math.sin(phase * 2.1 + st.ph);
      g.globalAlpha = tw * (0.55 + bands.treble * 0.45);
      g.beginPath();
      g.arc(sx, sy, st.r * (1 + beat * 0.5), 0, Math.PI * 2);
      g.fill();
    }
    g.globalAlpha = 1;
  };

  draw(performance.now());
  ctx.onFrame(draw);
  ctx.onChange(() => draw(performance.now()));

  return () => {
    canvas.remove();
  };
};

export default function activate(folium) {
  folium.registries.backgrounds.register({
    id: 'nebula-ribbon',
    label: { 'zh-CN': '星尘极光', en: 'Nebula Ribbon' },
    order: 410,
    settings: [
      { key: 'density', type: 'number', label: { 'zh-CN': '星尘密度', en: 'Density' }, min: 0.4, max: 1.8, step: 0.1, defaultValue: 1.0 },
      { key: 'speed', type: 'number', label: { 'zh-CN': '流动速度', en: 'Speed' }, min: 0.3, max: 2.0, step: 0.1, defaultValue: 1.0 },
    ],
    mount: (container, ctx) => mountNebula(folium, container, ctx),
  });
}
"""

        private const val SAMPLE_FRAME_LAYER_MANIFEST = """{
  "folium": 2,
  "id": "sample-cinematic-frame",
  "name": "拍点光学取景框（官方样例）",
  "version": "1.1.0",
  "author": "Folia Space",
  "description": "挂载在 player.stage.front 的轻盈取景角标叠加层，随音乐拍点呼吸。",
  "client": "client.mjs",
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "spatialMode": "transparent-layer",
    "companionSupported": false,
    "maxDpr": 1.5
  }
}"""

        private const val SAMPLE_FRAME_LAYER_CLIENT = """
const mountFrame = (folium, container, ctx) => {
  const root = document.createElement('div');
  root.style.cssText = 'position:absolute;inset:0;pointer-events:none;box-sizing:border-box;';
  const makeCorner = (posCss) => {
    const c = document.createElement('div');
    c.style.cssText = 'position:absolute;width:22px;height:22px;box-sizing:border-box;transition:opacity 120ms linear;' + posCss;
    root.appendChild(c);
    return c;
  };
  const tl = makeCorner('top:18px;left:18px;border-top:2px solid currentColor;border-left:2px solid currentColor;border-top-left-radius:4px;');
  const tr = makeCorner('top:18px;right:18px;border-top:2px solid currentColor;border-right:2px solid currentColor;border-top-right-radius:4px;');
  const bl = makeCorner('bottom:18px;left:18px;border-bottom:2px solid currentColor;border-left:2px solid currentColor;border-bottom-left-radius:4px;');
  const br = makeCorner('bottom:18px;right:18px;border-bottom:2px solid currentColor;border-right:2px solid currentColor;border-bottom-right-radius:4px;');
  const badge = document.createElement('div');
  badge.style.cssText = 'position:absolute;top:18px;left:50%;transform:translateX(-50%);font-size:10px;letter-spacing:0.22em;opacity:0.48;font-family:monospace;';
  badge.textContent = 'FOLIUM STAGE LAYER';
  root.appendChild(badge);
  container.appendChild(root);

  const paint = () => {
    const theme = ctx.getTheme();
    const power = ctx.audio ? ctx.audio.getPower() : 0;
    const color = theme.accentColor || (theme.isDaylight ? '#1e3a8a' : '#7dd3fc');
    root.style.color = color;
    const alpha = (0.36 + power * 0.44).toFixed(2);
    tl.style.opacity = alpha;
    tr.style.opacity = alpha;
    bl.style.opacity = alpha;
    br.style.opacity = alpha;
  };
  paint();
  ctx.onFrame(paint);
  ctx.onChange(paint);

  return () => root.remove();
};

export default function activate(folium) {
  folium.registries.stageLayers.register({
    id: 'cinematic-frame',
    slot: 'player.stage.front',
    order: 400,
    mount: (container, ctx) => mountFrame(folium, container, ctx),
  });
}
"""
    }
}
