package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.audio.DemoCoverArtGenerator
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHashUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import java.io.File
import java.net.URI
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.Request

private const val APP_ASSETS_COVERS_HOST = "appassets.androidplatform.net"
private const val APP_ASSETS_COVERS_PREFIX = "/covers/"
private const val APP_ASSETS_FOLIUM_MODS_PREFIX = "/folium-mods/"

/**
 * Shared cover artwork loader backed by:
 * - Synchronous in-memory LRU cache (128 images)
 * - In-flight request deduplication on a bounded 4-thread IO pool
 * - Same-origin `filesDir/demo_covers/` interception (fixes bottom-capsule thumbnail loading)
 * - Persistent disk cache under `cacheDir/tile_covers/`
 * - API 35 `Bitmap.Config.HARDWARE` off-thread upload for zero RenderThread stall
 */
internal object SpatialCoverCache {
    private const val MAX_MEMORY_ENTRIES = 128
    private const val MAX_DECODE_DIMENSION_PX = 448
    private const val CACHE_DIR_NAME = "tile_covers"

    private val memoryCache = LruCache<String, ImageBitmap>(MAX_MEMORY_ENTRIES)
    private val softwareCache = LruCache<String, Bitmap>(72)
    private val inFlight = ConcurrentHashMap<String, Deferred<ImageBitmap?>>()
    private val inFlightSw = ConcurrentHashMap<String, Deferred<Bitmap?>>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val loadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(4))

    private val dynamicHeaderProviders = CopyOnWriteArrayList<(String) -> Map<String, String>>()

    fun registerDynamicHeaderProvider(provider: (String) -> Map<String, String>) {
        dynamicHeaderProviders.add(provider)
    }

    private val httpClient: OkHttpClient by lazy {
        FoliaHttpClients.newClient(
            connectTimeoutSec = 8L,
            readTimeoutSec = 8L,
            callTimeoutSec = 8L,
            followRedirects = true,
        )
    }

    private val privateLanTlsClient: OkHttpClient by lazy {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val ssl = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
        }
        FoliaHttpClients.newClient(
            connectTimeoutSec = 8L,
            readTimeoutSec = 8L,
            callTimeoutSec = 8L,
            followRedirects = true,
        ) {
            sslSocketFactory(ssl.socketFactory, trustAll)
            hostnameVerifier { _, _ -> true }
        }
    }

    private fun isPrivateLanHost(url: String): Boolean {
        val host = runCatching { URI(url).host?.lowercase()?.trim('[', ']') }.getOrNull() ?: return false
        if (host == "localhost" || host.endsWith(".local")) return true
        val parts = host.split('.').mapNotNull { it.toIntOrNull() }
        if (parts.size == 4 && parts.all { it in 0..255 }) {
            val (a, b) = parts
            if (a == 127 || a == 10) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
            if (a == 169 && b == 254) return true
            if (a == 100 && b in 64..127) return true
        }
        return false
    }

    fun getMemory(url: String): ImageBitmap? = memoryCache.get(url)

    fun getSoftwareMemory(url: String): Bitmap? = softwareCache.get(url)

    fun loadRawBytesBlocking(context: Context, rawUrl: String): ByteArray? {
        val url = normalizeUrl(rawUrl) ?: return null
        val appCtx = context.applicationContext
        return runCatching {
            when {
                url.contains(APP_ASSETS_COVERS_HOST, ignoreCase = true) -> {
                    val localFile = resolveLocalAppAssetCover(appCtx, url)
                    if (localFile != null && localFile.isFile && localFile.canRead()) {
                        localFile.readBytes()
                    } else {
                        null
                    }
                }
                url.startsWith("http://", ignoreCase = true) ||
                    url.startsWith("https://", ignoreCase = true) -> {
                    loadRemoteBytes(appCtx, url)
                }
                url.startsWith("file://", ignoreCase = true) -> {
                    val file = File(url.removePrefix("file://"))
                    if (file.isFile && file.canRead()) file.readBytes() else null
                }
                else -> {
                    val file = File(url)
                    if (file.isFile && file.canRead()) file.readBytes() else null
                }
            }
        }.getOrNull()
    }

    fun normalizeUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == "null") return null
        val withScheme = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
        val kwcdnFixed = withScheme.replace(
            Regex("^https?://(?:img\\d+\\.)?kwcdn\\.kuwo\\.cn", RegexOption.IGNORE_CASE),
            "https://img1.kuwo.cn",
        )
        val httpsUpgraded = if (
            kwcdnFixed.startsWith("http://", ignoreCase = true) &&
            (kwcdnFixed.contains("music.126.net", ignoreCase = true) ||
                kwcdnFixed.contains("y.gtimg.cn", ignoreCase = true) ||
                kwcdnFixed.contains("qpic.y.qq.com", ignoreCase = true) ||
                kwcdnFixed.contains("qqmusic.qq.com", ignoreCase = true) ||
                kwcdnFixed.contains(".kuwo.cn/", ignoreCase = true))
        ) {
            "https://${kwcdnFixed.substring(7)}"
        } else {
            kwcdnFixed
        }
        // Right-size NetEase CDN cover images so decode + download cost drops ~6x.
        return if (
            httpsUpgraded.contains("music.126.net", ignoreCase = true) &&
            !httpsUpgraded.contains("param=", ignoreCase = true)
        ) {
            val sep = if (httpsUpgraded.contains("?")) "&" else "?"
            "$httpsUpgraded${sep}param=${MAX_DECODE_DIMENSION_PX}y$MAX_DECODE_DIMENSION_PX"
        } else {
            httpsUpgraded
        }
    }

    internal fun resolveLocalAppAssetCover(context: Context, url: String): File? {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val host = parsed.host?.lowercase() ?: return null
        if (host != APP_ASSETS_COVERS_HOST) return null
        val path = parsed.path ?: return null
        if (path.startsWith(APP_ASSETS_FOLIUM_MODS_PREFIX)) {
            val relPath = path.removePrefix(APP_ASSETS_FOLIUM_MODS_PREFIX).trimStart('/')
            if (relPath.isEmpty() || relPath.contains("..") || relPath.contains('\\')) return null
            val modsRoot = File(context.filesDir, "folium_mods")
            val candidate = File(modsRoot, relPath)
            val canonicalOk = runCatching {
                val rootCanon = modsRoot.canonicalPath + File.separator
                candidate.canonicalPath.startsWith(rootCanon)
            }.getOrDefault(false)
            return if (canonicalOk && candidate.isFile && candidate.canRead()) candidate else null
        }
        if (!path.startsWith(APP_ASSETS_COVERS_PREFIX)) return null
        val fileName = path.removePrefix(APP_ASSETS_COVERS_PREFIX).trim('/')
        if (fileName.isEmpty() || fileName.contains("..")) return null
        val primary = File(File(context.filesDir, "demo_covers"), fileName)
        if (primary.isFile && primary.canRead()) return primary
        val fallback = File(DemoCoverArtGenerator.ensureCoversDir(context), fileName)
        return if (fallback.isFile && fallback.canRead()) fallback else null
    }

    suspend fun load(context: Context, rawUrl: String): ImageBitmap? {
        val url = normalizeUrl(rawUrl) ?: return null
        memoryCache.get(url)?.let { return it }

        val appCtx = context.applicationContext
        val deferred = inFlight.computeIfAbsent(url) {
            loadScope.async {
                try {
                    memoryCache.get(url)?.let { return@async it }
                    val bytes = when {
                        url.contains(APP_ASSETS_COVERS_HOST, ignoreCase = true) -> {
                            val localFile = resolveLocalAppAssetCover(appCtx, url)
                            if (localFile != null && localFile.isFile && localFile.canRead()) {
                                localFile.readBytes()
                            } else {
                                null
                            }
                        }
                        url.startsWith("http://", ignoreCase = true) ||
                            url.startsWith("https://", ignoreCase = true) -> {
                            loadRemoteBytes(appCtx, url) ?: run {
                                delay(220L)
                                loadRemoteBytes(appCtx, url)
                            }
                        }
                        url.startsWith("file://", ignoreCase = true) -> {
                            val file = File(url.removePrefix("file://"))
                            if (file.isFile && file.canRead()) file.readBytes() else null
                        }
                        else -> {
                            val file = File(url)
                            if (file.isFile && file.canRead()) file.readBytes() else null
                        }
                    } ?: return@async null

                    val bitmap = decodeDownsampled(bytes, MAX_DECODE_DIMENSION_PX)
                        ?.asImageBitmap()
                        ?: return@async null

                    memoryCache.put(url, bitmap)
                    bitmap
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                } finally {
                    inFlight.remove(url)
                }
            }
        }
        return deferred.await()
    }

    suspend fun loadSoftwareBitmap(context: Context, rawUrl: String): Bitmap? {
        val url = normalizeUrl(rawUrl) ?: return null
        softwareCache.get(url)?.let { if (!it.isRecycled) return it }

        val appCtx = context.applicationContext
        val deferred = inFlightSw.computeIfAbsent(url) {
            loadScope.async {
                try {
                    softwareCache.get(url)?.let { if (!it.isRecycled) return@async it }
                    val bytes = when {
                        url.contains(APP_ASSETS_COVERS_HOST, ignoreCase = true) -> {
                            val localFile = resolveLocalAppAssetCover(appCtx, url)
                            if (localFile != null && localFile.isFile && localFile.canRead()) {
                                localFile.readBytes()
                            } else {
                                null
                            }
                        }
                        url.startsWith("http://", ignoreCase = true) ||
                            url.startsWith("https://", ignoreCase = true) -> {
                            loadRemoteBytes(appCtx, url) ?: run {
                                delay(220L)
                                loadRemoteBytes(appCtx, url)
                            }
                        }
                        url.startsWith("file://", ignoreCase = true) -> {
                            val file = File(url.removePrefix("file://"))
                            if (file.isFile && file.canRead()) file.readBytes() else null
                        }
                        else -> {
                            val file = File(url)
                            if (file.isFile && file.canRead()) file.readBytes() else null
                        }
                    } ?: return@async null

                    val swBmp = decodeDownsampledSoftware(bytes, MAX_DECODE_DIMENSION_PX)
                        ?: return@async null

                    softwareCache.put(url, swBmp)
                    if (memoryCache.get(url) == null) {
                        val gpuImg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            runCatching { swBmp.copy(Bitmap.Config.HARDWARE, false)?.asImageBitmap() }.getOrNull()
                        } else {
                            null
                        }
                        memoryCache.put(url, gpuImg ?: swBmp.asImageBitmap())
                    }
                    swBmp
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                } finally {
                    inFlightSw.remove(url)
                }
            }
        }
        return deferred.await()
    }

    private fun decodeDownsampledSoftware(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sampleSize = 1
        while ((srcW / (sampleSize * 2)) >= maxDim && (srcH / (sampleSize * 2)) >= maxDim) {
            sampleSize *= 2
        }

        val swOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, swOpts)
    }

    private fun loadRemoteBytes(context: Context, url: String): ByteArray? {
        val cacheDir = File(context.cacheDir, CACHE_DIR_NAME)
        val cacheKey = FoliaHashUtils.sha1Hex(url).take(24)
        val cacheFile = File(cacheDir, "$cacheKey.img")

        if (cacheFile.isFile && cacheFile.length() > 128L) {
            val cached = runCatching { cacheFile.readBytes() }.getOrNull()
            if (cached != null && cached.isNotEmpty()) {
                return cached
            }
        }

        val referer = when {
            url.contains("qq.com", ignoreCase = true) || url.contains("gtimg.cn", ignoreCase = true) ->
                "https://y.qq.com/"
            url.contains("163.com", ignoreCase = true) || url.contains("126.net", ignoreCase = true) ->
                "https://music.163.com/"
            url.contains("kuwo.cn", ignoreCase = true) ->
                "https://www.kuwo.cn/"
            url.contains("googleusercontent.com", ignoreCase = true) || url.contains("ytimg.com", ignoreCase = true) ->
                "https://music.youtube.com/"
            else -> null
        }
        val extraHeaders = LinkedHashMap<String, String>()
        for (provider in dynamicHeaderProviders) {
            runCatching { provider(url) }.getOrNull()?.let { extraHeaders.putAll(it) }
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/124.0.0.0 Safari/537.36")
            .apply {
                if (referer != null) header("Referer", referer)
                for ((k, v) in extraHeaders) {
                    if (k.isNotBlank() && v.isNotBlank()) header(k, v)
                }
            }
            .build()

        val clientToUse = if (url.startsWith("https://", ignoreCase = true) && isPrivateLanHost(url)) {
            privateLanTlsClient
        } else {
            httpClient
        }
        val bytes = clientToUse.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            response.body?.bytes()
        } ?: return null

        if (bytes.isEmpty()) return null

        runCatching {
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val tempFile = File(cacheDir, "$cacheKey.${Thread.currentThread().id}.tmp")
            tempFile.writeBytes(bytes)
            if (!tempFile.renameTo(cacheFile)) {
                cacheFile.writeBytes(bytes)
                tempFile.delete()
            }
        }
        return bytes
    }

    private fun decodeDownsampled(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sampleSize = 1
        while ((srcW / (sampleSize * 2)) >= maxDim && (srcH / (sampleSize * 2)) >= maxDim) {
            sampleSize *= 2
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hwOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.HARDWARE
            }
            val hwBmp = runCatching {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, hwOpts)
            }.getOrNull()
            if (hwBmp != null) return hwBmp
        }

        val swOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, swOpts)
    }
}

/**
 * Spatial cover art renderer with synchronous LRU hit path (zero fade/flash),
 * off-thread HARDWARE bitmap decode, and zero overdraw once opaque.
 */
@Composable
fun SpatialCoverImage(
    url: String?,
    accentColorHex: Long,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    cornerRadius: Dp = 2.dp,
    clipToShape: Boolean = true,
) {
    val context = LocalContext.current
    val normalizedUrl = remember(url) { SpatialCoverCache.normalizeUrl(url) }
    val syncCached = remember(normalizedUrl) { normalizedUrl?.let(SpatialCoverCache::getMemory) }

    var asyncBitmap by remember(normalizedUrl) { mutableStateOf(syncCached) }
    LaunchedEffect(normalizedUrl) {
        if (normalizedUrl == null) {
            asyncBitmap = null
        } else if (syncCached != null) {
            asyncBitmap = syncCached
        } else {
            asyncBitmap = SpatialCoverCache.load(context, normalizedUrl)
        }
    }

    val loaded = syncCached ?: asyncBitmap
    val revealAlpha by animateFloatAsState(
        targetValue = if (loaded != null) 1f else 0f,
        animationSpec = if (syncCached != null) snap() else tween(durationMillis = 180),
        label = "coverReveal",
    )
    val showPlaceholder = loaded == null || revealAlpha < 0.999f

    val accent = Color(accentColorHex)
    val deepTone = remember(accentColorHex) {
        Color(
            red = (accent.red * 0.22f + 0.04f).coerceIn(0f, 1f),
            green = (accent.green * 0.22f + 0.04f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.26f + 0.06f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }
    val highlightTone = remember(accentColorHex) {
        Color(
            red = (accent.red * 0.72f + 0.14f).coerceIn(0f, 1f),
            green = (accent.green * 0.72f + 0.14f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.78f + 0.16f).coerceIn(0f, 1f),
            alpha = 0.88f,
        )
    }

    Box(
        modifier = modifier
            .then(if (clipToShape) Modifier.clip(RoundedCornerShape(cornerRadius)) else Modifier)
            .drawBehind {
                if (showPlaceholder) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(highlightTone, accent.copy(alpha = 0.42f), deepTone),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            radius = size.maxDimension * 0.7f,
                        ),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alpha = if (syncCached != null) 1f else revealAlpha,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
