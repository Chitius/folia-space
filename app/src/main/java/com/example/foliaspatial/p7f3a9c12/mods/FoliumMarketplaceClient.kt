package com.example.foliaspatial.p7f3a9c12.mods

import com.example.foliaspatial.p7f3a9c12.model.FoliumCompatibilityLevel
import com.example.foliaspatial.p7f3a9c12.model.FoliumCompatibilityReport
import com.example.foliaspatial.p7f3a9c12.model.FoliumMarketModItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Client for the official Folium community mod marketplace (`folium-compound`).
 * Pure JVM testable: parsing, compatibility checks, and SHA-256 verification have zero Android deps.
 */
object FoliumMarketplaceClient {
    const val DEFAULT_MARKET_BASE_URL = "https://folium-compound.cielaniska.top"
    const val DEFAULT_CATALOG_URL = "$DEFAULT_MARKET_BASE_URL/catalog.json"
    const val MAX_MOD_ZIP_BYTES = 32L * 1024L * 1024L

    val SUPPORTED_CLIENT_PERMISSIONS: Set<String> = setOf(
        "stageLayers",
        "ui.stage",
        "visualizer.beatEffects",
        "visualizer.tuning",
        "filesystem.data",
    )

    val INCOMPATIBLE_CATEGORIES: Set<String> = setOf(
        "source",
        "system",
        "audio",
        "ai",
        "data",
    )

    val VISUAL_CATEGORIES: Set<String> = setOf(
        "visualizer",
        "background",
    )

    private val httpClient: OkHttpClient by lazy {
        FoliaHttpClients.newClient(
            connectTimeoutSec = 12L,
            readTimeoutSec = 25L,
            callTimeoutSec = 35L,
            followRedirects = true,
        )
    }

    fun evaluateCompatibility(
        hasClient: Boolean,
        hasMain: Boolean,
        category: String?,
        permissions: List<String>,
        depends: List<String>,
        hasSources: Boolean = false,
    ): FoliumCompatibilityReport {
        if (hasMain || hasSources) {
            return FoliumCompatibilityReport(
                level = FoliumCompatibilityLevel.INCOMPATIBLE,
                reason = "包含桌面 Node/Electron 主进程代码，头显端无法运行",
            )
        }
        if (!hasClient) {
            return FoliumCompatibilityReport(
                level = FoliumCompatibilityLevel.INCOMPATIBLE,
                reason = "缺少纯前端 client 入口",
            )
        }
        val cleanCat = category?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (cleanCat != null && cleanCat in INCOMPATIBLE_CATEGORIES) {
            return FoliumCompatibilityReport(
                level = FoliumCompatibilityLevel.INCOMPATIBLE,
                reason = "属于桌面系统 / 音源 / 原生音频扩展，头显舞台不支持",
            )
        }
        val cleanDepends = depends.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanDepends.isNotEmpty()) {
            return FoliumCompatibilityReport(
                level = FoliumCompatibilityLevel.INCOMPATIBLE,
                reason = "依赖其他模组（${cleanDepends.joinToString(", ")}），暂不支持自动依赖",
            )
        }
        val unsupportedPerms = permissions
            .map { it.trim() }
            .filter { it.isNotEmpty() && it !in SUPPORTED_CLIENT_PERMISSIONS }
        if (unsupportedPerms.isNotEmpty()) {
            return FoliumCompatibilityReport(
                level = FoliumCompatibilityLevel.INCOMPATIBLE,
                reason = "需要头显端未开放的权限：${unsupportedPerms.joinToString(", ")}",
            )
        }
        if (cleanCat == null || cleanCat in VISUAL_CATEGORIES) {
            return FoliumCompatibilityReport(
                level = FoliumCompatibilityLevel.COMPATIBLE,
                reason = "纯前端舞台模组，兼容头显运行",
            )
        }
        return FoliumCompatibilityReport(
            level = FoliumCompatibilityLevel.EXPERIMENTAL,
            reason = "实验性：仅挂载词效 / 背景 / 舞台叠加层，桌面界面扩展会自动忽略",
        )
    }

    fun parseCatalogJson(
        rawJson: String,
        baseUrl: String = DEFAULT_MARKET_BASE_URL,
    ): Result<List<FoliumMarketModItem>> = runCatching {
        val cleanBase = baseUrl.trimEnd('/')
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("mods") ?: throw IllegalArgumentException("catalog.json 缺少 mods 数组")
        val out = mutableListOf<FoliumMarketModItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            if (id.isEmpty()) continue
            val hasMain = o.optBoolean("hasMain", false)
            val hasClient = o.optBoolean("hasClient", false)
            val category = o.optString("category", "").trim()
            val perms = extractStringList(o.opt("permissions"))
            val depends = extractDependsList(o.opt("depends"))
            val dlObj = o.optJSONObject("download")
            val dlRawUrl = dlObj?.optString("url", "")?.trim().orEmpty()
            val dlUrl = resolveMarketUrl(cleanBase, dlRawUrl)
            val dlSize = dlObj?.optLong("size", 0L)?.coerceAtLeast(0L) ?: 0L
            val dlSha256 = dlObj?.optString("sha256", "")?.trim()?.takeIf { it.isNotEmpty() }
            val previewObj = o.optJSONObject("preview")
            val previewRawUrl = previewObj?.optString("url", "")?.trim().orEmpty()
            val previewUrl = resolveMarketUrl(cleanBase, previewRawUrl)
            val foliaSpaceMeta = FoliumVisualModStore.parseFoliaSpaceMeta(o.optJSONObject("foliaSpace"))
            val compat = evaluateCompatibility(
                hasClient = hasClient,
                hasMain = hasMain,
                category = category.ifBlank { null },
                permissions = perms,
                depends = depends,
                hasSources = category.equals("source", ignoreCase = true),
            )
            out.add(
                FoliumMarketModItem(
                    id = id,
                    name = o.optString("name", "").trim().ifBlank { id },
                    version = o.optString("version", "").trim().ifBlank { "1.0.0" },
                    author = o.optString("author", "").trim().ifBlank { "Community" },
                    description = o.optString("description", "").trim(),
                    origin = o.optString("origin", "community").trim().lowercase(),
                    channel = o.optString("channel", "release").trim().lowercase(),
                    category = category.lowercase(),
                    hasMain = hasMain,
                    hasClient = hasClient,
                    permissions = perms,
                    depends = depends,
                    downloadUrl = dlUrl,
                    downloadSizeBytes = dlSize,
                    downloadSha256 = dlSha256,
                    previewUrl = previewUrl,
                    keyLabel = o.optString("keyLabel", "").trim().takeIf { it.isNotEmpty() },
                    compatibility = compat,
                    foliaSpace = foliaSpaceMeta,
                ),
            )
        }
        out.sortedWith(
            compareBy<FoliumMarketModItem>(
                { compatRank(it.compatibility.level) },
                { if (it.foliaSpace?.picoOptimized == true) 0 else 1 },
                { originRank(it.origin) },
                { it.name.lowercase() },
                { it.id.lowercase() },
            ),
        )
    }

    fun fetchCatalog(
        cacheFile: File? = null,
        forceNetwork: Boolean = false,
        catalogUrl: String = DEFAULT_CATALOG_URL,
        baseUrl: String = DEFAULT_MARKET_BASE_URL,
    ): Result<List<FoliumMarketModItem>> {
        if (!forceNetwork && cacheFile != null && cacheFile.exists() && cacheFile.length() > 16L) {
            val ageMs = System.currentTimeMillis() - cacheFile.lastModified()
            if (ageMs in 0L..CATALOG_CACHE_TTL_MS) {
                val cached = runCatching { cacheFile.readText(Charsets.UTF_8) }.getOrNull()
                if (!cached.isNullOrBlank()) {
                    val parsed = parseCatalogJson(cached, baseUrl)
                    if (parsed.isSuccess) return parsed
                }
            }
        }

        val networkResult = runCatching {
            val req = Request.Builder()
                .url(catalogUrl)
                .header("User-Agent", "FoliaSpace/1.2 (PICO OS 6)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("市场索引请求失败（HTTP ${resp.code}）")
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) throw IllegalStateException("市场索引返回内容为空")
                val parsed = parseCatalogJson(body, baseUrl).getOrThrow()
                if (cacheFile != null) {
                    runCatching {
                        cacheFile.parentFile?.mkdirs()
                        cacheFile.writeText(body, Charsets.UTF_8)
                    }
                }
                parsed
            }
        }
        if (networkResult.isSuccess) return networkResult

        if (cacheFile != null && cacheFile.exists() && cacheFile.length() > 16L) {
            val fallback = runCatching {
                parseCatalogJson(cacheFile.readText(Charsets.UTF_8), baseUrl).getOrThrow()
            }
            if (fallback.isSuccess) return fallback
        }
        return networkResult
    }

    fun downloadModZip(
        downloadUrl: String,
        destFile: File,
        expectedSha256: String?,
        maxBytes: Long = MAX_MOD_ZIP_BYTES,
    ): Result<File> = runCatching {
        if (!downloadUrl.startsWith("https://", ignoreCase = true) &&
            !downloadUrl.startsWith("http://", ignoreCase = true)
        ) {
            throw IllegalArgumentException("不支持的模组下载链接：$downloadUrl")
        }
        destFile.parentFile?.mkdirs()
        val req = Request.Builder()
            .url(downloadUrl)
            .header("User-Agent", "FoliaSpace/1.2 (PICO OS 6)")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("下载失败（HTTP ${resp.code}）")
            }
            val declaredLen = resp.body?.contentLength() ?: -1L
            if (declaredLen > maxBytes) {
                throw IllegalArgumentException("模组压缩包超过 32 MB 上限")
            }
            val stream = resp.body?.byteStream() ?: throw IllegalStateException("下载响应体为空")
            var total = 0L
            val buf = ByteArray(16 * 1024)
            FileOutputStream(destFile).use { fos ->
                while (true) {
                    val n = stream.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > maxBytes) {
                        runCatching { destFile.delete() }
                        throw IllegalArgumentException("模组压缩包超过 32 MB 上限")
                    }
                    fos.write(buf, 0, n)
                }
            }
        }
        if (!verifyFileSha256(destFile, expectedSha256)) {
            runCatching { destFile.delete() }
            throw SecurityException("下载校验失败（SHA-256 不匹配），已取消安装")
        }
        destFile
    }

    fun computeFileSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        FileInputStream(file).use { fis ->
            while (true) {
                val n = fis.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        val bytes = digest.digest()
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(HEX_CHARS[(b.toInt() ushr 4) and 0x0F])
            sb.append(HEX_CHARS[b.toInt() and 0x0F])
        }
        return sb.toString()
    }

    fun verifyFileSha256(file: File, expectedSha256: String?): Boolean {
        val cleanExpected = expectedSha256
            ?.trim()
            ?.removePrefix("sha256:")
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
            ?: return true
        if (!file.exists() || !file.isFile) return false
        return computeFileSha256Hex(file).equals(cleanExpected, ignoreCase = true)
    }

    internal fun extractStringList(raw: Any?): List<String> = when (raw) {
        is JSONArray -> buildList {
            for (i in 0 until raw.length()) {
                val v = raw.optString(i, "").trim()
                if (v.isNotEmpty()) add(v)
            }
        }
        else -> emptyList()
    }

    internal fun extractDependsList(raw: Any?): List<String> = when (raw) {
        is JSONArray -> extractStringList(raw)
        is JSONObject -> buildList {
            val keys = raw.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim()
                if (k.isNotEmpty()) add(k)
            }
        }
        else -> emptyList()
    }

    private fun resolveMarketUrl(baseUrl: String, raw: String): String? {
        if (raw.isEmpty()) return null
        if (raw.startsWith("https://", ignoreCase = true) || raw.startsWith("http://", ignoreCase = true)) {
            return raw
        }
        val path = if (raw.startsWith("/")) raw else "/$raw"
        return "$baseUrl$path"
    }

    private fun compatRank(level: FoliumCompatibilityLevel): Int = when (level) {
        FoliumCompatibilityLevel.COMPATIBLE -> 0
        FoliumCompatibilityLevel.EXPERIMENTAL -> 1
        FoliumCompatibilityLevel.INCOMPATIBLE -> 2
    }

    private fun originRank(origin: String): Int = when (origin) {
        "official" -> 0
        "community" -> 1
        "beta" -> 2
        else -> 3
    }

    private const val CATALOG_CACHE_TTL_MS = 10L * 60L * 1000L
    private const val HEX_CHARS = "0123456789abcdef"
}
