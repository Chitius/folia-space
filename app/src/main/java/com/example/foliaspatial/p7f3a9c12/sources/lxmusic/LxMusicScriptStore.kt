package com.example.foliaspatial.p7f3a9c12.sources.lxmusic

import android.content.Context
import android.os.Environment
import com.example.foliaspatial.p7f3a9c12.model.LxMusicConfig
import com.example.foliaspatial.p7f3a9c12.model.LxMusicScriptRecord
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URLDecoder
import java.net.UnknownHostException
import java.util.UUID

data class LxScriptHeaderInfo(
    val name: String,
    val version: String = "",
    val author: String = "",
    val description: String = "",
    val homepage: String = "",
)

class LxScriptValidationException(
    val errorCode: String,
    message: String,
) : IllegalArgumentException(message)

/**
 * Storage, static parser/validator, external directory scanner, remote downloader,
 * and SSRF egress guard for LX Music custom source scripts (`LX 洛雪音源`).
 */
class LxMusicScriptStore {

    private val downloadClient: OkHttpClient by lazy {
        FoliaHttpClients.newClient(
            connectTimeoutSec = 10L,
            readTimeoutSec = 20L,
            followRedirects = false,
            followSslRedirects = false,
        ) {
            dns(guardedDns)
        }
    }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun scriptsDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, SCRIPTS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    private fun scriptFile(ctx: Context, id: String): File {
        val safeId = sanitizeScriptId(id)
        return File(scriptsDir(ctx), "$safeId.js")
    }

    @Synchronized
    fun loadConfig(ctx: Context): LxMusicConfig {
        val sp = prefs(ctx)
        val records = parseStoredRecords(sp.getString(KEY_SCRIPTS_JSON, null))
        val storedActiveId = sp.getString(KEY_ACTIVE_SCRIPT_ID, null)?.takeIf { it.isNotBlank() }
        val storedPlatform = sp.getString(KEY_ACTIVE_PLATFORM, null)?.takeIf { isLxPlatform(it) }
        return buildConfig(records, storedActiveId, storedPlatform)
    }

    fun readScriptCode(ctx: Context, id: String): String? {
        if (id.isBlank()) return null
        val file = scriptFile(ctx, id)
        if (!file.exists() || !file.isFile) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    @Synchronized
    fun readPlatformActions(ctx: Context, id: String): Map<String, List<String>> {
        if (id.isBlank()) return emptyMap()
        val sp = prefs(ctx)
        val raw = sp.getString(KEY_ACTIONS_JSON, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val scriptObj = root.optJSONObject(id) ?: return@runCatching emptyMap()
            val out = linkedMapOf<String, List<String>>()
            for (platform in LX_PLATFORMS) {
                val arr = scriptObj.optJSONArray(platform) ?: continue
                val actions = buildList {
                    for (i in 0 until arr.length()) {
                        val value = arr.optString(i, "")
                        if (value in LX_ACTIONS && value !in this) add(value)
                    }
                }
                if (actions.isNotEmpty()) out[platform] = actions
            }
            out
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    fun saveScript(
        ctx: Context,
        record: LxMusicScriptRecord,
        code: String,
        platformActions: Map<String, List<String>> = emptyMap(),
    ): LxMusicConfig {
        val sp = prefs(ctx)
        val existing = parseStoredRecords(sp.getString(KEY_SCRIPTS_JSON, null)).toMutableList()
        val existingIdx = existing.indexOfFirst { it.id == record.id }
        if (existingIdx < 0 && existing.size >= MAX_SCRIPTS) {
            throw LxScriptValidationException("too-many", "最多仅支持保存 $MAX_SCRIPTS 个 LX 音源脚本，请先移除旧脚本")
        }

        val file = scriptFile(ctx, record.id)
        file.parentFile?.mkdirs()
        file.writeText(code, Charsets.UTF_8)

        val cleanRecord = sanitizeRecord(record)
        if (existingIdx >= 0) {
            existing[existingIdx] = cleanRecord
        } else {
            existing.add(cleanRecord)
        }

        val storedPlatform = sp.getString(KEY_ACTIVE_PLATFORM, null)?.takeIf { isLxPlatform(it) }
        val resolvedPlatform = if (storedPlatform != null && storedPlatform in cleanRecord.supportedPlatforms) {
            storedPlatform
        } else {
            cleanRecord.supportedPlatforms.firstOrNull() ?: "kw"
        }

        val actionsRoot = runCatching {
            JSONObject(sp.getString(KEY_ACTIONS_JSON, null) ?: "{}")
        }.getOrDefault(JSONObject())
        if (platformActions.isNotEmpty()) {
            val scriptActions = JSONObject()
            for ((platform, actions) in platformActions) {
                if (platform in LX_PLATFORMS) {
                    val arr = JSONArray()
                    actions.filter { it in LX_ACTIONS }.distinct().forEach { arr.put(it) }
                    scriptActions.put(platform, arr)
                }
            }
            actionsRoot.put(cleanRecord.id, scriptActions)
        } else if (!actionsRoot.has(cleanRecord.id)) {
            val fallbackActions = JSONObject()
            for (platform in cleanRecord.supportedPlatforms) {
                fallbackActions.put(platform, JSONArray().put("musicUrl"))
            }
            actionsRoot.put(cleanRecord.id, fallbackActions)
        }

        sp.edit()
            .putString(KEY_SCRIPTS_JSON, serializeRecords(existing).toString())
            .putString(KEY_ACTIVE_SCRIPT_ID, cleanRecord.id)
            .putString(KEY_ACTIVE_PLATFORM, resolvedPlatform)
            .putString(KEY_ACTIONS_JSON, actionsRoot.toString())
            .apply()

        return buildConfig(existing, cleanRecord.id, resolvedPlatform)
    }

    @Synchronized
    fun selectScript(ctx: Context, id: String): LxMusicConfig {
        val sp = prefs(ctx)
        val records = parseStoredRecords(sp.getString(KEY_SCRIPTS_JSON, null))
        val target = records.firstOrNull { it.id == id }
        val storedPlatform = sp.getString(KEY_ACTIVE_PLATFORM, null)?.takeIf { isLxPlatform(it) }
        if (target == null) {
            val activeId = sp.getString(KEY_ACTIVE_SCRIPT_ID, null)
            return buildConfig(records, activeId, storedPlatform)
        }
        val resolvedPlatform = if (storedPlatform != null && storedPlatform in target.supportedPlatforms) {
            storedPlatform
        } else {
            target.supportedPlatforms.firstOrNull() ?: "kw"
        }
        sp.edit()
            .putString(KEY_ACTIVE_SCRIPT_ID, target.id)
            .putString(KEY_ACTIVE_PLATFORM, resolvedPlatform)
            .apply()
        return buildConfig(records, target.id, resolvedPlatform)
    }

    @Synchronized
    fun setActivePlatform(ctx: Context, platform: String): LxMusicConfig {
        val sp = prefs(ctx)
        val records = parseStoredRecords(sp.getString(KEY_SCRIPTS_JSON, null))
        val activeId = sp.getString(KEY_ACTIVE_SCRIPT_ID, null)
        val currentPlatform = if (isLxPlatform(platform)) {
            sp.edit().putString(KEY_ACTIVE_PLATFORM, platform).apply()
            platform
        } else {
            sp.getString(KEY_ACTIVE_PLATFORM, null)
        }
        return buildConfig(records, activeId, currentPlatform)
    }

    @Synchronized
    fun removeScript(ctx: Context, id: String): LxMusicConfig {
        val sp = prefs(ctx)
        val records = parseStoredRecords(sp.getString(KEY_SCRIPTS_JSON, null)).toMutableList()
        records.removeAll { it.id == id }
        runCatching { scriptFile(ctx, id).delete() }

        val currentActive = sp.getString(KEY_ACTIVE_SCRIPT_ID, null)
        val nextActive = if (currentActive == id) records.firstOrNull()?.id else currentActive
        val storedPlatform = sp.getString(KEY_ACTIVE_PLATFORM, null)?.takeIf { isLxPlatform(it) }
        val nextActiveRecord = records.firstOrNull { it.id == nextActive } ?: records.firstOrNull()
        val nextPlatform = when {
            nextActiveRecord == null -> "kw"
            storedPlatform != null && storedPlatform in nextActiveRecord.supportedPlatforms -> storedPlatform
            else -> nextActiveRecord.supportedPlatforms.firstOrNull() ?: "kw"
        }

        val actionsRoot = runCatching {
            JSONObject(sp.getString(KEY_ACTIONS_JSON, null) ?: "{}")
        }.getOrDefault(JSONObject())
        actionsRoot.remove(id)

        val editor = sp.edit()
            .putString(KEY_SCRIPTS_JSON, serializeRecords(records).toString())
            .putString(KEY_ACTIVE_PLATFORM, nextPlatform)
            .putString(KEY_ACTIONS_JSON, actionsRoot.toString())
        if (nextActive != null) {
            editor.putString(KEY_ACTIVE_SCRIPT_ID, nextActive)
        } else {
            editor.remove(KEY_ACTIVE_SCRIPT_ID)
        }
        editor.apply()

        return buildConfig(records, nextActive, nextPlatform)
    }

    fun scanExternalScriptsDir(): List<File> {
        val candidates = linkedSetOf<String>()
        val dirs = mutableListOf<File>()
        val primary = File(EXTERNAL_SCRIPTS_DIR)
        dirs.add(primary)
        runCatching {
            val ext = Environment.getExternalStorageDirectory()
            if (ext != null) {
                val alt = File(ext, "Music/FoliaSpace/lx_scripts")
                if (alt.canonicalPath != primary.canonicalPath) dirs.add(alt)
            }
        }

        val found = mutableListOf<File>()
        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            val children = dir.listFiles() ?: continue
            for (file in children) {
                if (!file.isFile || file.name.startsWith(".")) continue
                val ext = file.extension.lowercase()
                if (ext != "js" && ext != "json") continue
                if (file.length() <= 0L || file.length() > MAX_SCRIPT_BYTES.toLong() * 2L) continue
                val key = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
                if (candidates.add(key)) {
                    found.add(file)
                }
            }
        }
        return found.sortedByDescending { it.lastModified() }
    }

    suspend fun downloadScriptFromUrl(url: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = url.trim()
            val initialBlock = egressBlockReason(trimmed)
            if (initialBlock != null) {
                throw SecurityException("下载地址被安全策略拦截 ($initialBlock)")
            }
            var currentUrl: HttpUrl = trimmed.toHttpUrlOrNull()
                ?: throw IllegalArgumentException("无效的脚本 URL")

            var redirects = 0
            var downloaded: Pair<String, String>? = null
            while (downloaded == null) {
                val hopBlock = egressBlockReason(currentUrl.toString())
                if (hopBlock != null) {
                    throw SecurityException("下载地址被安全策略拦截 ($hopBlock)")
                }
                val req = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", DOWNLOAD_USER_AGENT)
                    .header("Accept", "application/javascript, text/javascript, application/json, text/plain, */*")
                    .get()
                    .build()

                downloadClient.newCall(req).execute().use { resp ->
                    val code = resp.code
                    val location = resp.header("Location")?.trim()
                    if (code in REDIRECT_STATUS_CODES && !location.isNullOrEmpty()) {
                        redirects += 1
                        if (redirects > MAX_REDIRECTS) {
                            throw IOException("重定向次数过多")
                        }
                        val nextUrl = currentUrl.resolve(location)
                            ?: throw IOException("无效的重定向地址")
                        currentUrl = nextUrl
                        return@use
                    }

                    if (!resp.isSuccessful) {
                        throw IOException("下载失败: HTTP $code")
                    }
                    val body = resp.body ?: throw IOException("服务器返回空内容")
                    val declaredLen = body.contentLength()
                    if (declaredLen > MAX_SCRIPT_BYTES.toLong()) {
                        throw LxScriptValidationException("too-large", "脚本超过 2MB 大小上限")
                    }
                    val bytes = readBoundedBytes(body.byteStream(), MAX_SCRIPT_BYTES)
                    val fileName = extractFileName(resp.header("Content-Disposition"), currentUrl)
                    downloaded = fileName to bytes.toString(Charsets.UTF_8)
                }
            }
            downloaded!!
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        input.use { stream ->
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                total += n
                if (total > maxBytes) {
                    throw LxScriptValidationException("too-large", "脚本超过 ${maxBytes / (1024 * 1024)}MB 大小上限")
                }
                out.write(buf, 0, n)
            }
        }
        return out.toByteArray()
    }

    private fun extractFileName(contentDisposition: String?, url: HttpUrl): String {
        if (!contentDisposition.isNullOrBlank()) {
            val match = CONTENT_DISPOSITION_FILENAME_REGEX.find(contentDisposition)
            val rawName = match?.groupValues?.getOrNull(1)?.trim()?.trim('"', '\'')
            if (!rawName.isNullOrBlank()) {
                val decoded = runCatching { URLDecoder.decode(rawName, "UTF-8") }.getOrDefault(rawName)
                val clean = decoded.substringAfterLast('/').substringAfterLast('\\').take(120)
                if (clean.isNotBlank()) return clean
            }
        }
        val segment = url.pathSegments.lastOrNull { it.isNotBlank() }?.take(120)
        return if (!segment.isNullOrBlank()) segment else "lx-source.js"
    }

    private fun buildConfig(
        records: List<LxMusicScriptRecord>,
        activeScriptId: String?,
        activePlatform: String?,
    ): LxMusicConfig {
        if (records.isEmpty()) {
            return LxMusicConfig(
                scripts = emptyList(),
                activeScriptId = null,
                activePlatform = "kw",
                connected = false,
                statusMessage = DEFAULT_EMPTY_STATUS,
            )
        }
        val active = records.firstOrNull { it.id == activeScriptId } ?: records.first()
        val resolvedPlatform = if (activePlatform != null && activePlatform in active.supportedPlatforms) {
            activePlatform
        } else {
            active.supportedPlatforms.firstOrNull() ?: "kw"
        }
        val platformsText = active.supportedPlatforms.joinToString("/") { platformShortName(it) }
        val versionSuffix = active.version.takeIf { it.isNotBlank() }?.let { " v$it" }.orEmpty()
        return LxMusicConfig(
            scripts = records,
            activeScriptId = active.id,
            activePlatform = resolvedPlatform,
            connected = true,
            statusMessage = "已就绪 · ${active.name}$versionSuffix（$platformsText）",
        )
    }

    private fun sanitizeRecord(record: LxMusicScriptRecord): LxMusicScriptRecord {
        val cleanQualities = linkedMapOf<String, List<String>>()
        val cleanPlatforms = mutableListOf<String>()
        for (platform in LX_PLATFORMS) {
            val rawQuals = record.platformQualities[platform]
            val included = platform in record.supportedPlatforms || rawQuals != null
            if (!included) continue
            val filteredQuals = LX_QUALITIES.filter { rawQuals != null && it in rawQuals }
                .ifEmpty { listOf("128k") }
            cleanPlatforms.add(platform)
            cleanQualities[platform] = filteredQuals
        }
        return record.copy(
            name = record.name.trim().take(48).ifEmpty { "LX Script" },
            version = record.version.trim().take(32),
            author = record.author.trim().take(48),
            description = record.description.trim().take(120),
            homepage = record.homepage.trim().take(256),
            fileName = record.fileName.trim().take(120),
            supportedPlatforms = cleanPlatforms,
            platformQualities = cleanQualities,
        )
    }

    private fun serializeRecords(records: List<LxMusicScriptRecord>): JSONArray {
        val arr = JSONArray()
        for (rec in records) {
            val platformsArr = JSONArray()
            rec.supportedPlatforms.forEach { platformsArr.put(it) }
            val qualitiesObj = JSONObject()
            for ((platform, quals) in rec.platformQualities) {
                val qArr = JSONArray()
                quals.forEach { qArr.put(it) }
                qualitiesObj.put(platform, qArr)
            }
            arr.put(
                JSONObject()
                    .put("id", rec.id)
                    .put("name", rec.name)
                    .put("version", rec.version)
                    .put("author", rec.author)
                    .put("description", rec.description)
                    .put("homepage", rec.homepage)
                    .put("fileName", rec.fileName)
                    .put("supportedPlatforms", platformsArr)
                    .put("platformQualities", qualitiesObj)
                    .put("importedAtMs", rec.importedAtMs),
            )
        }
        return arr
    }

    private fun parseStoredRecords(raw: String?): List<LxMusicScriptRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optCleanStr("id")
                    val name = obj.optCleanStr("name")
                    if (id.isEmpty() || name.isEmpty()) continue
                    val platformsArr = obj.optJSONArray("supportedPlatforms")
                    val supportedPlatforms = buildList {
                        if (platformsArr != null) {
                            for (j in 0 until platformsArr.length()) {
                                val p = platformsArr.optString(j, "")
                                if (isLxPlatform(p) && p !in this) add(p)
                            }
                        }
                    }
                    val qualObj = obj.optJSONObject("platformQualities")
                    val platformQualities = linkedMapOf<String, List<String>>()
                    for (platform in LX_PLATFORMS) {
                        val qArr = qualObj?.optJSONArray(platform) ?: continue
                        val quals = buildList {
                            for (k in 0 until qArr.length()) {
                                val q = qArr.optString(k, "")
                                if (q in LX_QUALITIES && q !in this) add(q)
                            }
                        }
                        if (quals.isNotEmpty()) platformQualities[platform] = quals
                    }
                    val mergedPlatforms = supportedPlatforms.ifEmpty { platformQualities.keys.toList() }
                    if (mergedPlatforms.isEmpty()) continue
                    add(
                        sanitizeRecord(
                            LxMusicScriptRecord(
                                id = id,
                                name = name,
                                version = obj.optCleanStr("version"),
                                author = obj.optCleanStr("author"),
                                description = obj.optCleanStr("description"),
                                homepage = obj.optCleanStr("homepage"),
                                fileName = obj.optCleanStr("fileName"),
                                supportedPlatforms = mergedPlatforms,
                                platformQualities = platformQualities,
                                importedAtMs = obj.optLong("importedAtMs", 0L),
                            ),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "folia_lxmusic_store"
        private const val SCRIPTS_DIR_NAME = "lx_scripts"
        private const val KEY_SCRIPTS_JSON = "scripts_json"
        private const val KEY_ACTIVE_SCRIPT_ID = "active_script_id"
        private const val KEY_ACTIVE_PLATFORM = "active_platform"
        private const val KEY_ACTIONS_JSON = "script_actions_json"
        private const val DEFAULT_EMPTY_STATUS =
            "未导入 LX 洛雪自定义音源脚本（支持粘贴、URL 或扫描 Music/FoliaSpace/lx_scripts）"
        private const val DOWNLOAD_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        private const val MAX_REDIRECTS = 8
        private val REDIRECT_STATUS_CODES = setOf(301, 302, 303, 307, 308)

        const val EXTERNAL_SCRIPTS_DIR = "/sdcard/Music/FoliaSpace/lx_scripts"
        const val MAX_SCRIPT_BYTES = 2 * 1024 * 1024
        const val MAX_SCRIPTS = 16

        val LX_PLATFORMS: List<String> = listOf("kw", "kg", "tx", "wy")
        val LX_QUALITIES: List<String> = listOf("128k", "320k", "flac", "flac24bit")
        val LX_ACTIONS: List<String> = listOf("musicUrl", "lyric", "pic")

        private val HEADER_BLOCK_REGEX = Regex("/\\*\\*?([\\s\\S]*?)\\*/")
        private val HEADER_TAG_REGEX = Regex("@(\\w+)[ \\t]+([^\\r\\n]+)")
        private val HTML_LEADING_REGEX = Regex("^\\s*<(!doctype|html)", RegexOption.IGNORE_CASE)
        private val LX_SIGNATURE_REGEX = Regex("globalThis|EVENT_NAMES|\\brequest\\b|\\bsend\\b|\\blx\\b")
        private val IPV4_PART_REGEX = Regex("^(?:0|[1-9]\\d{0,2})$")
        private val IPV6_CHARS_REGEX = Regex("^[0-9a-fA-F:.]+$")
        private val IPV6_HEX_PIECE_REGEX = Regex("^[0-9a-fA-F]{1,4}$")
        private val NUMERIC_IPV4_PART_REGEX = Regex("^(?:0[xX][0-9a-fA-F]+|0[0-7]*|[1-9]\\d*)$")
        private val CONTENT_DISPOSITION_FILENAME_REGEX =
            Regex("filename\\*?=(?:UTF-8''|utf-8'')?\"?([^\";\\r\\n]+)\"?", RegexOption.IGNORE_CASE)

        private val LOCAL_SUFFIXES = listOf(
            ".localhost",
            ".local",
            ".localdomain",
            ".internal",
            ".intranet",
            ".lan",
            ".home",
            ".corp",
            ".home.arpa",
        )

        private val BLOCKED_PORTS = setOf(
            1, 7, 9, 11, 13, 15, 17, 19, 20, 21, 22, 23, 25, 37, 42, 43, 53, 69, 77, 79, 87, 95,
            101, 102, 103, 104, 109, 110, 111, 113, 115, 117, 119, 123, 135, 137, 139, 143, 161, 179,
            389, 427, 465, 512, 513, 514, 515, 526, 530, 531, 532, 540, 548, 554, 556, 563, 587, 601,
            636, 989, 990, 993, 995, 1719, 1720, 1723, 2049, 3659, 4045, 5060, 5061, 6000, 6566,
            6665, 6666, 6667, 6668, 6669, 6697, 10080,
        )

        val guardedDns: Dns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val literalReason = hostnameBlockReason(hostname)
                if (literalReason != null) {
                    throw IOException("egress blocked ($literalReason)")
                }
                val resolved = Dns.SYSTEM.lookup(hostname)
                if (resolved.isEmpty()) {
                    throw UnknownHostException("Unable to resolve host: $hostname")
                }
                for (addr in resolved) {
                    val reason = inetAddressBlockReason(addr)
                    if (reason != null) {
                        throw IOException("egress blocked ($reason)")
                    }
                }
                return resolved
            }
        }

        fun isLxPlatform(value: String?): Boolean = value != null && value in LX_PLATFORMS

        fun platformDisplayName(platform: String): String = when (platform) {
            "kw" -> "酷我音乐"
            "kg" -> "酷狗音乐"
            "tx" -> "QQ 音乐"
            "wy" -> "网易云音乐"
            else -> platform.uppercase()
        }

        fun platformShortName(platform: String): String = when (platform) {
            "kw" -> "酷我"
            "kg" -> "酷狗"
            "tx" -> "QQ"
            "wy" -> "网易云"
            else -> platform.uppercase()
        }

        private fun clip(value: String, max: Int): String = value.trim().take(max)

        private fun sanitizeScriptId(id: String): String =
            id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(96).ifBlank { "script" }

        /**
         * Extracts `@name`, `@version`, `@author`, `@description`, `@homepage` from the opening
         * block comment of an LX Music custom source script (1:1 port of upstream `parseLxHeader`).
         */
        fun parseLxHeader(code: String, fallbackName: String): LxScriptHeaderInfo {
            var name = clip(fallbackName, 48).ifEmpty { "script" }
            var version = ""
            var author = ""
            var description = ""
            var homepage = ""

            val header = code.take(4000)
            val block = HEADER_BLOCK_REGEX.find(header)?.groupValues?.getOrNull(1).orEmpty()
            for (match in HEADER_TAG_REGEX.findAll(block)) {
                val tag = match.groupValues[1]
                val value = match.groupValues[2]
                when (tag) {
                    "name" -> if (value.trim().isNotEmpty()) name = clip(value, 48)
                    "description" -> description = clip(value, 120)
                    "version" -> version = clip(value, 32)
                    "author" -> author = clip(value, 48)
                    "homepage" -> homepage = clip(value, 256)
                }
            }
            return LxScriptHeaderInfo(
                name = name,
                version = version,
                author = author,
                description = description,
                homepage = homepage,
            )
        }

        /**
         * Strips UTF-8 BOM and unwraps JSON-packaged scripts (`{ script | source | code | js | rawScript }`).
         */
        fun normalizeLxScript(raw: String): String {
            val text = raw.removePrefix("\uFEFF").trim()
            if (text.startsWith("{") && text.endsWith("}")) {
                runCatching {
                    val wrapped = JSONObject(text)
                    for (key in listOf("script", "source", "code", "js", "rawScript")) {
                        val value = if (wrapped.isNull(key)) null else wrapped.opt(key)
                        if (value is String && value.isNotEmpty()) {
                            return value.trim()
                        }
                    }
                }
            }
            return text
        }

        /**
         * Performs fast static validation on a normalized LX script without executing it.
         */
        fun validateLxScript(code: String): Result<Unit> {
            val byteSize = code.toByteArray(Charsets.UTF_8).size
            if (byteSize > MAX_SCRIPT_BYTES) {
                return Result.failure(LxScriptValidationException("too-large", "脚本体积超过 2MB 上限"))
            }
            if (code.length < 40 || HTML_LEADING_REGEX.containsMatchIn(code)) {
                return Result.failure(LxScriptValidationException("not-a-script", "内容不是有效的 LX 音源脚本"))
            }
            if (!LX_SIGNATURE_REGEX.containsMatchIn(code)) {
                return Result.failure(LxScriptValidationException("not-a-script", "脚本未包含 LX 音源接口调用"))
            }
            return Result.success(Unit)
        }

        /**
         * Sanitizes the `sources` object emitted by an LX script in `lx.send('inited', { sources })`.
         * Returns `Map<platform, Pair<actions, qualities>>`.
         * Handles both `"qualitys"` (LX convention) and `"qualities"`, requires `"musicUrl"`,
         * and defaults missing qualities to `listOf("128k")`.
         */
        fun sanitizeDeclaredSources(rawJson: JSONObject?): Map<String, Pair<List<String>, List<String>>> {
            val out = linkedMapOf<String, Pair<List<String>, List<String>>>()
            if (rawJson == null) return out
            for (platform in LX_PLATFORMS) {
                val entry = rawJson.optJSONObject(platform) ?: continue
                val actionsArr = entry.optJSONArray("actions")
                val rawActions = hashSetOf<String>()
                if (actionsArr != null) {
                    for (i in 0 until actionsArr.length()) {
                        val item = actionsArr.opt(i)
                        if (item is String) rawActions.add(item)
                    }
                }
                val keptActions = LX_ACTIONS.filter { it in rawActions }
                if ("musicUrl" !in keptActions) continue

                val qualitiesArr = entry.optJSONArray("qualitys") ?: entry.optJSONArray("qualities")
                val rawQualities = hashSetOf<String>()
                if (qualitiesArr != null) {
                    for (i in 0 until qualitiesArr.length()) {
                        val item = qualitiesArr.opt(i)
                        if (item is String) rawQualities.add(item)
                    }
                }
                val keptQualities = LX_QUALITIES.filter { it in rawQualities }
                    .ifEmpty { listOf("128k") }
                out[platform] = keptActions to keptQualities
            }
            return out
        }

        fun buildScriptRecord(
            code: String,
            fileName: String,
            declaredSources: Map<String, Pair<List<String>, List<String>>>,
            id: String = UUID.randomUUID().toString(),
            importedAtMs: Long = System.currentTimeMillis(),
        ): LxMusicScriptRecord {
            val fallbackName = fileName.substringBeforeLast('.').ifBlank { "LX Script" }
            val header = parseLxHeader(code, fallbackName)
            return LxMusicScriptRecord(
                id = id,
                name = header.name,
                version = header.version.ifBlank { "1.0.0" },
                author = header.author,
                description = header.description,
                homepage = header.homepage,
                fileName = fileName.trim().take(120),
                supportedPlatforms = declaredSources.keys.toList(),
                platformQualities = declaredSources.mapValues { (_, pair) -> pair.second },
                importedAtMs = importedAtMs,
            )
        }

        // -------------------------------------------------------------------
        // SSRF Egress Guard (1:1 port of upstream egressGuard.ts + egress.ts)
        // -------------------------------------------------------------------

        fun parseIpv4(text: String): IntArray? {
            val parts = text.split('.')
            if (parts.size != 4) return null
            val bytes = IntArray(4)
            for (i in 0 until 4) {
                val part = parts[i]
                if (!IPV4_PART_REGEX.matches(part)) return null
                val num = part.toIntOrNull() ?: return null
                if (num !in 0..255) return null
                bytes[i] = num
            }
            return bytes
        }

        /**
         * Parses legacy non-canonical IPv4 literals (single 32-bit integer, hex `0x7f000001`,
         * octal `0177.0.0.1`, shorthand `127.1`) so bypass forms are always caught.
         */
        private fun parseLegacyIpv4(text: String): IntArray? {
            if (text.isEmpty() || text.endsWith('.')) return null
            val parts = text.split('.')
            if (parts.isEmpty() || parts.size > 4) return null
            val values = LongArray(parts.size)
            for (i in parts.indices) {
                val p = parts[i]
                if (!NUMERIC_IPV4_PART_REGEX.matches(p)) return null
                val v = when {
                    p.startsWith("0x", ignoreCase = true) -> p.substring(2).toLongOrNull(16)
                    p.length > 1 && p.startsWith("0") -> p.substring(1).toLongOrNull(8)
                    else -> p.toLongOrNull(10)
                } ?: return null
                if (v < 0L) return null
                values[i] = v
            }
            val lastIdx = values.lastIndex
            val lastLimit = 1L shl (8 * (5 - values.size))
            if (values[lastIdx] >= lastLimit) return null
            var ipv4 = values[lastIdx]
            for (i in 0 until lastIdx) {
                if (values[i] > 255L) return null
                ipv4 = ipv4 or (values[i] shl (8 * (3 - i)))
            }
            return intArrayOf(
                ((ipv4 ushr 24) and 0xffL).toInt(),
                ((ipv4 ushr 16) and 0xffL).toInt(),
                ((ipv4 ushr 8) and 0xffL).toInt(),
                (ipv4 and 0xffL).toInt(),
            )
        }

        fun parseIpv6(text: String): IntArray? {
            if (!text.contains(':') || !IPV6_CHARS_REGEX.matches(text)) return null
            var groups = text
            var tail = IntArray(0)
            val lastColon = text.lastIndexOf(':')
            if (text.contains('.')) {
                val v4 = parseIpv4(text.substring(lastColon + 1)) ?: return null
                tail = v4
                groups = text.substring(0, lastColon + 1)
                if (!groups.endsWith("::")) {
                    groups = groups.dropLast(1)
                }
            }
            val halves = groups.split("::")
            if (halves.size > 2) return null

            fun parseWords(part: String): IntArray? {
                if (part.isEmpty()) return IntArray(0)
                val pieces = part.split(':')
                val out = IntArray(pieces.size * 2)
                for (i in pieces.indices) {
                    val piece = pieces[i]
                    if (!IPV6_HEX_PIECE_REGEX.matches(piece)) return null
                    val value = piece.toInt(16)
                    out[i * 2] = (value ushr 8) and 0xff
                    out[i * 2 + 1] = value and 0xff
                }
                return out
            }

            val head = parseWords(halves[0]) ?: return null
            val rest = if (halves.size == 2) parseWords(halves[1]) ?: return null else IntArray(0)
            val fixed = head.size + rest.size + tail.size
            if (halves.size == 2) {
                if (fixed > 14) return null
                val out = IntArray(16)
                head.copyInto(out, 0)
                val restOffset = 16 - rest.size - tail.size
                rest.copyInto(out, restOffset)
                tail.copyInto(out, 16 - tail.size)
                return out
            }
            if (fixed != 16) return null
            val out = IntArray(16)
            head.copyInto(out, 0)
            tail.copyInto(out, 16 - tail.size)
            return out
        }

        private fun ipv4Reason(bytes: IntArray, blockFakeIpLiteral: Boolean): String? {
            val a = bytes[0]
            val b = bytes[1]
            val c = bytes[2]
            return when {
                a == 0 -> "unspecified"                              // 0.0.0.0/8
                a == 127 -> "loopback"                               // 127.0.0.0/8
                a == 10 -> "private"                                 // 10.0.0.0/8
                a == 172 && b in 16..31 -> "private"                 // 172.16.0.0/12
                a == 192 && b == 168 -> "private"                    // 192.168.0.0/16
                a == 100 && b in 64..127 -> "carrier-nat"            // 100.64.0.0/10
                a == 169 && b == 254 -> "link-local"                 // 169.254.0.0/16
                blockFakeIpLiteral && a == 198 && b in 18..19 -> "reserved" // 198.18.0.0/15 literal
                a == 192 && b == 0 && c == 0 -> "reserved"           // 192.0.0.0/24
                a == 192 && b == 0 && c == 2 -> "reserved"           // 192.0.2.0/24
                a == 198 && b == 51 && c == 100 -> "reserved"        // 198.51.100.0/24
                a == 203 && b == 0 && c == 113 -> "reserved"         // 203.0.113.0/24
                a in 224..239 -> "multicast"                         // 224.0.0.0/4
                a >= 240 -> "reserved"                               // 240.0.0.0/4
                else -> null
            }
        }

        private fun ipv6Reason(bytes: IntArray, blockFakeIpLiteral: Boolean): String? {
            fun zero(from: Int, to: Int): Boolean {
                for (i in from until to) if (bytes[i] != 0) return false
                return true
            }

            fun embedded(at: Int): String? =
                ipv4Reason(intArrayOf(bytes[at], bytes[at + 1], bytes[at + 2], bytes[at + 3]), blockFakeIpLiteral)

            if (zero(0, 16)) return "unspecified" // ::
            if (zero(0, 15) && bytes[15] == 1) return "loopback" // ::1
            if (zero(0, 10) && bytes[10] == 0xff && bytes[11] == 0xff) return embedded(12) // ::ffff:a.b.c.d
            if (zero(0, 12)) return embedded(12) ?: "reserved" // ::a.b.c.d
            if (zero(0, 8) && bytes[8] == 0xff && bytes[9] == 0xff && zero(10, 12)) {
                return embedded(12) ?: "reserved" // ::ffff:0:a.b.c.d
            }
            if (bytes[0] == 0 && bytes[1] == 0x64 && bytes[2] == 0xff && bytes[3] == 0x9b) {
                return if (zero(4, 12)) embedded(12) else "reserved" // 64:ff9b::/96 & 64:ff9b:1::/48
            }
            if (bytes[0] == 0x20 && bytes[1] == 0x02) return embedded(2) // 2002::/16 (6to4)
            if (bytes[0] == 0x20 && bytes[1] == 0x01 && bytes[2] == 0 && bytes[3] == 0) return "reserved" // Teredo
            if (bytes[0] == 0x20 && bytes[1] == 0x01 && bytes[2] == 0x0d && bytes[3] == 0xb8) return "reserved" // Doc
            if (bytes[0] == 0x01 && bytes[1] == 0 && zero(2, 8)) return "reserved" // 100::/64
            if ((bytes[0] and 0xfe) == 0xfc) return "private" // fc00::/7
            if (bytes[0] == 0xfe && (bytes[1] and 0xc0) == 0x80) return "link-local" // fe80::/10
            if (bytes[0] == 0xfe && (bytes[1] and 0xc0) == 0xc0) return "private" // fec0::/10
            if (bytes[0] == 0xff) return "multicast" // ff00::/8
            return null
        }

        fun addressBlockReason(address: String, blockFakeIpLiteral: Boolean = false): String? {
            val text = address.trim().removePrefix("[").removeSuffix("]")
            if (text.contains('%')) return "invalid-address"
            parseIpv4(text)?.let { return ipv4Reason(it, blockFakeIpLiteral) }
            parseIpv6(text)?.let { return ipv6Reason(it, blockFakeIpLiteral) }
            parseLegacyIpv4(text)?.let { return ipv4Reason(it, blockFakeIpLiteral) }
            return "invalid-address"
        }

        fun inetAddressBlockReason(address: InetAddress): String? {
            val raw = address.address
            return when {
                address is Inet4Address && raw.size == 4 ->
                    ipv4Reason(IntArray(4) { raw[it].toInt() and 0xff }, blockFakeIpLiteral = false)
                address is Inet6Address && raw.size == 16 ->
                    ipv6Reason(IntArray(16) { raw[it].toInt() and 0xff }, blockFakeIpLiteral = false)
                else -> "invalid-address"
            }
        }

        fun isInetAddressAllowed(address: InetAddress): Boolean = inetAddressBlockReason(address) == null

        fun isIpLiteral(hostname: String): Boolean {
            val text = hostname.trim().removePrefix("[").removeSuffix("]")
            if (text.contains('%')) return true
            return parseIpv4(text) != null || parseIpv6(text) != null || parseLegacyIpv4(text) != null
        }

        fun hostnameBlockReason(hostname: String): String? {
            val name = hostname.trim().lowercase().trimEnd('.')
            if (name.isEmpty()) return "invalid-address"
            if (isIpLiteral(name)) return addressBlockReason(name, blockFakeIpLiteral = true)
            if (name == "localhost" || LOCAL_SUFFIXES.any { name.endsWith(it) }) return "local-name"
            if (!name.contains('.')) return "local-name"
            return null
        }

        fun egressBlockReason(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || trimmed.length > 8192) return "invalid-address"
            val parsed = trimmed.toHttpUrlOrNull() ?: return "protocol"
            val scheme = parsed.scheme.lowercase()
            if (scheme != "http" && scheme != "https") return "protocol"
            if (parsed.port in BLOCKED_PORTS) return "port"
            return hostnameBlockReason(parsed.host)
        }

        /**
         * Returns `true` if `rawUrl` uses `http`/`https`, a safe port, and a public (non-local,
         * non-loopback, non-RFC1918, non-link-local, non-CGNAT) hostname or literal IP.
         */
        fun isEgressUrlAllowed(rawUrl: String): Boolean = egressBlockReason(rawUrl) == null

        private fun JSONObject.optCleanStr(key: String): String {
            if (isNull(key)) return ""
            val v = opt(key) ?: return ""
            return if (v === JSONObject.NULL) "" else v.toString().trim()
        }
    }
}
