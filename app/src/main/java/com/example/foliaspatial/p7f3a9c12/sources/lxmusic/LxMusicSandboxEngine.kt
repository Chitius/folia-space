package com.example.foliaspatial.p7f3a9c12.sources.lxmusic

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.example.foliaspatial.p7f3a9c12.model.LxMusicScriptRecord
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Headless off-screen Android WebView sandbox engine for executing third-party LX Music
 * custom source scripts safely with zero EGL/WebGL surface allocation (`LAYER_TYPE_SOFTWARE`)
 * and strict SSRF-guarded egress networking.
 */
class LxMusicSandboxEngine {

    private val loadMutex = Mutex()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val callSeq = AtomicLong(0L)
    private val generation = AtomicLong(0L)
    private val activeHttpCount = AtomicInteger(0)

    private val pendingCalls = ConcurrentHashMap<String, CompletableDeferred<String>>()
    private val inFlightHttp = ConcurrentHashMap<String, Call>()

    @Volatile
    private var sandboxWebView: WebView? = null

    @Volatile
    private var loadedScriptId: String? = null

    @Volatile
    private var loadedScriptCodeHash: Int = 0

    @Volatile
    private var loadedDeclaredSources: Map<String, Pair<List<String>, List<String>>> = emptyMap()

    private val baseEgressClient: OkHttpClient by lazy {
        FoliaHttpClients.newClient(
            connectTimeoutSec = 10L,
            readTimeoutSec = 15L,
            writeTimeoutSec = 15L,
            followRedirects = false,
            followSslRedirects = false,
        ) {
            dns(LxMusicScriptStore.guardedDns)
        }
    }

    /**
     * Loads a brand-new sandbox page (preventing any leaked globals from prior scripts),
     * executes [code], awaits `lx.send('inited', ...)`, and returns sanitized declared
     * platforms (`Map<platform, Pair<actions, qualities>>`).
     */
    suspend fun validateAndLoadScript(
        ctx: Context,
        code: String,
        info: LxMusicScriptRecord,
        timeoutMs: Long = DEFAULT_LOAD_TIMEOUT_MS,
    ): Result<Map<String, Pair<List<String>, List<String>>>> = loadMutex.withLock {
        runCatching {
            loadIntoFreshSandboxLocked(ctx.applicationContext, code, info, timeoutMs)
        }
    }

    /**
     * Ensures [record] is active in the sandbox, reusing the loaded WebView if
     * `loadedScriptId == record.id` and the script body matches.
     */
    suspend fun ensureLoaded(
        ctx: Context,
        record: LxMusicScriptRecord,
        code: String,
    ): Result<Unit> = loadMutex.withLock {
        runCatching {
            if (sandboxWebView != null &&
                loadedScriptId == record.id &&
                loadedScriptCodeHash == code.hashCode() &&
                loadedDeclaredSources.isNotEmpty()
            ) {
                return@runCatching
            }
            loadIntoFreshSandboxLocked(ctx.applicationContext, code, record, DEFAULT_LOAD_TIMEOUT_MS)
        }
    }

    /**
     * Resolves a playable HTTP(S) audio stream URL and matched LX quality tag for [track].
     */
    suspend fun resolveMusicUrl(
        ctx: Context,
        record: LxMusicScriptRecord,
        code: String,
        track: TrackItem,
        quality: OnlineAudioQuality,
    ): Result<Pair<String, String>> = runCatching {
        val (platform, nativeId) = LxMusicCatalogClient.parseSourceRef(track.sourceRef)
            ?: LxMusicCatalogClient.parseSourceRef(track.id)
            ?: throw IllegalArgumentException("曲目缺少有效的 LX 平台标识: ${track.sourceRef}")

        ensureLoaded(ctx, record, code).getOrThrow()

        val supportedQualities = loadedDeclaredSources[platform]?.second
            ?: record.platformQualities[platform]
            ?: throw IllegalStateException("当前 LX 脚本不支持 ${LxMusicScriptStore.platformDisplayName(platform)}")
        val wantedLxQuality = LxMusicCatalogClient.qualityToLx(quality)
        val matchedQuality = LxMusicCatalogClient.pickLxQuality(wantedLxQuality, supportedQualities)
            ?: throw IllegalStateException("当前 LX 脚本未声明可用音质档位")

        val payload = JSONObject()
            .put("source", platform)
            .put("action", "musicUrl")
            .put(
                "info",
                JSONObject()
                    .put("type", matchedQuality)
                    .put("musicInfo", LxMusicCatalogClient.buildMusicInfoJson(platform, nativeId, track)),
            )

        val resultObj = invokeScriptCall(payload, CALL_TIMEOUT_MS)
        val rawUrl = extractMediaUrl(resultObj)
            ?: throw IllegalStateException("LX 脚本未返回有效的音频播放地址")
        val blockReason = LxMusicScriptStore.egressBlockReason(rawUrl)
        if (blockReason != null) {
            throw SecurityException("LX 脚本返回的音频地址被安全策略拦截 ($blockReason)")
        }
        rawUrl to matchedQuality
    }

    /**
     * Resolves lyrics from the script via `action = "lyric"` only when the active script
     * explicitly declared `"lyric"` support for the track's platform.
     */
    suspend fun resolveLyric(
        ctx: Context,
        record: LxMusicScriptRecord,
        code: String,
        track: TrackItem,
    ): String? = runCatching {
        val (platform, nativeId) = LxMusicCatalogClient.parseSourceRef(track.sourceRef)
            ?: LxMusicCatalogClient.parseSourceRef(track.id)
            ?: return@runCatching null

        if (ensureLoaded(ctx, record, code).isFailure) return@runCatching null

        val declaredActions = loadedDeclaredSources[platform]?.first.orEmpty()
        if ("lyric" !in declaredActions) return@runCatching null

        val payload = JSONObject()
            .put("source", platform)
            .put("action", "lyric")
            .put(
                "info",
                JSONObject()
                    .put("type", JSONObject.NULL)
                    .put("musicInfo", LxMusicCatalogClient.buildMusicInfoJson(platform, nativeId, track)),
            )

        val resultObj = invokeScriptCall(payload, LYRIC_TIMEOUT_MS)
        extractMergedLyrics(resultObj)
    }.getOrNull()

    /**
     * Destroys the active sandbox WebView, cancels all in-flight script HTTP requests,
     * and clears cached script state. Safe to invoke from any thread.
     */
    fun reset() {
        val nextGen = generation.incrementAndGet()
        loadedScriptId = null
        loadedScriptCodeHash = 0
        loadedDeclaredSources = emptyMap()

        cancelAllPendingWork("LX 沙箱已重置 (gen=$nextGen)")
        val oldWebView = sandboxWebView
        sandboxWebView = null
        if (oldWebView != null) {
            destroyWebViewOnMain(oldWebView)
        }
    }

    private suspend fun loadIntoFreshSandboxLocked(
        appContext: Context,
        code: String,
        info: LxMusicScriptRecord,
        timeoutMs: Long,
    ): Map<String, Pair<List<String>, List<String>>> {
        val safeTimeoutMs = timeoutMs.coerceIn(2_000L, 60_000L)
        val gen = generation.incrementAndGet()
        loadedScriptId = null
        loadedScriptCodeHash = 0
        loadedDeclaredSources = emptyMap()
        cancelAllPendingWork("正在重新加载 LX 沙箱")

        val oldWebView = sandboxWebView
        sandboxWebView = null
        if (oldWebView != null) {
            withContext(Dispatchers.Main) {
                destroyWebViewNow(oldWebView)
            }
        }

        val pageReady = CompletableDeferred<Unit>()
        val bridge = LxNativeBridge(gen)
        val webView = withContext(Dispatchers.Main) {
            createSandboxWebView(appContext, bridge, pageReady)
        }
        sandboxWebView = webView

        try {
            withTimeout(safeTimeoutMs) {
                pageReady.await()
            }

            val scriptB64 = Base64.getEncoder().encodeToString(code.toByteArray(Charsets.UTF_8))
            val infoJson = JSONObject()
                .put("name", info.name.ifBlank { "LX Script" })
                .put("version", info.version)
                .put("author", info.author)
                .put("description", info.description)
                .put("homepage", info.homepage)
                .toString()

            val callId = "load_${callSeq.incrementAndGet()}"
            val deferred = CompletableDeferred<String>()
            pendingCalls[callId] = deferred

            val js = "window.__lxLoad(${JSONObject.quote(callId)}, ${JSONObject.quote(scriptB64)}, ${JSONObject.quote(infoJson)}, $safeTimeoutMs);"
            withContext(Dispatchers.Main) {
                if (generation.get() != gen) {
                    deferred.completeExceptionally(IllegalStateException("LX 沙箱已切换"))
                } else {
                    webView.evaluateJavascript(js, null)
                }
            }

            val rawResponse = try {
                withTimeout(safeTimeoutMs + 3_000L) {
                    deferred.await()
                }
            } finally {
                pendingCalls.remove(callId)
            }

            val envelope = JSONObject(rawResponse)
            if (!envelope.optBoolean("ok", false)) {
                val err = envelope.optString("error", "脚本初始化失败").take(300)
                throw IllegalStateException(err)
            }
            val rawSources = envelope.optJSONObject("data")?.optJSONObject("sources")
            val sanitized = LxMusicScriptStore.sanitizeDeclaredSources(rawSources)
            if (sanitized.isEmpty()) {
                throw IllegalStateException("脚本未在 inited 中声明任何受支持的平台（kw/kg/tx/wy）")
            }

            if (generation.get() != gen) {
                throw IllegalStateException("LX 沙箱在加载期间被重置")
            }
            loadedScriptId = info.id
            loadedScriptCodeHash = code.hashCode()
            loadedDeclaredSources = sanitized
            return sanitized
        } catch (t: Throwable) {
            if (generation.get() == gen) {
                reset()
            }
            throw t
        }
    }

    private suspend fun invokeScriptCall(payload: JSONObject, timeoutMs: Long): JSONObject {
        val gen = generation.get()
        val wv = sandboxWebView ?: throw IllegalStateException("LX 沙箱尚未初始化")
        val callId = "call_${callSeq.incrementAndGet()}"
        val deferred = CompletableDeferred<String>()
        pendingCalls[callId] = deferred

        val js = "window.__lxCall(${JSONObject.quote(callId)}, ${JSONObject.quote(payload.toString())}, $timeoutMs);"
        withContext(Dispatchers.Main) {
            if (generation.get() != gen || sandboxWebView !== wv) {
                deferred.completeExceptionally(IllegalStateException("LX 沙箱已关闭"))
            } else {
                wv.evaluateJavascript(js, null)
            }
        }

        val rawResponse = try {
            withTimeout(timeoutMs + 3_000L) {
                deferred.await()
            }
        } catch (t: kotlinx.coroutines.TimeoutCancellationException) {
            // Unresponsive script page (infinite loop / stuck worker) -> recycle sandbox.
            if (generation.get() == gen) {
                Log.w(TAG, "LX sandbox timed out on call=$callId; resetting sandbox")
                reset()
            }
            throw IOException("LX 音源脚本响应超时", t)
        } finally {
            pendingCalls.remove(callId)
        }

        val envelope = JSONObject(rawResponse)
        if (!envelope.optBoolean("ok", false)) {
            val err = envelope.optString("error", "LX 脚本调用失败").take(300)
            throw IllegalStateException(err)
        }
        return envelope
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createSandboxWebView(
        appContext: Context,
        bridge: LxNativeBridge,
        pageReady: CompletableDeferred<Unit>,
    ): WebView {
        val assetLoader = WebViewAssetLoader.Builder()
            .setDomain(SANDBOX_HOST)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(appContext))
            .build()

        return WebView(appContext).apply {
            // Software rendering ensures ZERO WebGL/EGL GPU surface allocations.
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            visibility = View.GONE
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                mediaPlaybackRequiresUserGesture = true
                cacheMode = WebSettings.LOAD_NO_CACHE
                loadsImagesAutomatically = false
                blockNetworkImage = true
            }
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        val msg = consoleMessage.message().orEmpty().replace(Regex("\\s+"), " ").take(240)
                        Log.d(TAG, "[sandbox:${consoleMessage.messageLevel()}] $msg")
                    }
                    return true
                }

                override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                    result?.cancel()
                    return true
                }

                override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                    result?.cancel()
                    return true
                }

                override fun onJsPrompt(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    defaultValue: String?,
                    result: JsPromptResult?,
                ): Boolean {
                    result?.cancel()
                    return true
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    request?.deny()
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?,
                ) {
                    callback?.invoke(origin, false, false)
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse {
                    val uri = request?.url
                    if (uri != null &&
                        uri.scheme.equals("https", ignoreCase = true) &&
                        uri.host.equals(SANDBOX_HOST, ignoreCase = true) &&
                        uri.path == SANDBOX_PATH
                    ) {
                        assetLoader.shouldInterceptRequest(uri)?.let { return it }
                    }
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        403,
                        "Forbidden",
                        mapOf("Cache-Control" to "no-store"),
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url == SANDBOX_URL && !pageReady.isCompleted) {
                        pageReady.complete(Unit)
                    }
                }
            }
            addJavascriptInterface(bridge, NATIVE_BRIDGE_NAME)
            loadUrl(SANDBOX_URL)
        }
    }

    private fun destroyWebViewOnMain(webView: WebView) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            destroyWebViewNow(webView)
        } else {
            mainHandler.post { destroyWebViewNow(webView) }
        }
    }

    private fun destroyWebViewNow(webView: WebView) {
        runCatching {
            webView.stopLoading()
            webView.removeJavascriptInterface(NATIVE_BRIDGE_NAME)
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.destroy()
        }
    }

    private fun cancelAllPendingWork(reason: String) {
        val calls = inFlightHttp.keys.toList()
        for (reqId in calls) {
            inFlightHttp.remove(reqId)?.cancel()
        }
        val waiting = pendingCalls.keys.toList()
        for (callId in waiting) {
            pendingCalls.remove(callId)?.completeExceptionally(IllegalStateException(reason))
        }
    }

    private inner class LxNativeBridge(
        private val ownerGen: Long,
    ) {
        @JavascriptInterface
        fun onCallResult(callId: String, resultJson: String) {
            if (generation.get() != ownerGen) return
            pendingCalls.remove(callId)?.complete(resultJson)
        }

        @JavascriptInterface
        fun httpRequest(reqId: String, payloadJson: String) {
            if (generation.get() != ownerGen) return
            if (activeHttpCount.incrementAndGet() > MAX_PENDING_HTTP) {
                activeHttpCount.decrementAndGet()
                deliverHttpResponse(
                    ownerGen,
                    reqId,
                    JSONObject().put("ok", false).put("error", "too many concurrent requests"),
                )
                return
            }
            engineScope.launch {
                try {
                    val responseJson = executeGuardedHttpRequest(ownerGen, reqId, payloadJson)
                    deliverHttpResponse(ownerGen, reqId, responseJson)
                } catch (t: Throwable) {
                    val message = (t.message ?: "request failed").replace(Regex("\\s+"), " ").take(200)
                    deliverHttpResponse(
                        ownerGen,
                        reqId,
                        JSONObject().put("ok", false).put("error", message),
                    )
                } finally {
                    inFlightHttp.remove(reqId)
                    activeHttpCount.decrementAndGet()
                }
            }
        }
    }

    private fun executeGuardedHttpRequest(ownerGen: Long, reqId: String, payloadJson: String): JSONObject {
        val obj = JSONObject(payloadJson)
        val rawUrl = obj.optString("url", "").trim()
        if (rawUrl.isEmpty() || rawUrl.length > 8192) {
            return JSONObject().put("ok", false).put("error", "bad request url")
        }
        val initialBlock = LxMusicScriptStore.egressBlockReason(rawUrl)
        if (initialBlock != null) {
            return JSONObject().put("ok", false).put("error", "egress blocked ($initialBlock)")
        }

        var currentUrl: HttpUrl = rawUrl.toHttpUrlOrNull()
            ?: return JSONObject().put("ok", false).put("error", "invalid url")

        var method = obj.optString("method", "GET").uppercase(Locale.US).ifBlank { "GET" }
        val timeoutMs = obj.optLong("timeoutMs", DEFAULT_HTTP_TIMEOUT_MS)
            .coerceIn(1_000L, MAX_HTTP_TIMEOUT_MS)
        var headers = cleanRequestHeaders(obj.optJSONObject("headers"))
        if (!headers.containsKey("user-agent")) headers["user-agent"] = DEFAULT_USER_AGENT
        if (!headers.containsKey("accept")) headers["accept"] = "*/*"

        val rawBodyB64 = if (obj.isNull("body")) null else obj.optString("body", "").takeIf { it.isNotEmpty() }
        var bodyBytes: ByteArray? = if (rawBodyB64 != null && method != "GET" && method != "HEAD") {
            val decoded = Base64.getDecoder().decode(rawBodyB64)
            if (decoded.size > MAX_HTTP_REQUEST_BYTES) {
                return JSONObject().put("ok", false).put("error", "request body too large")
            }
            decoded
        } else {
            null
        }

        val perCallClient = baseEgressClient.newBuilder()
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        var redirects = 0
        while (true) {
            if (generation.get() != ownerGen) {
                return JSONObject().put("ok", false).put("error", "sandbox closed")
            }
            val hopBlock = LxMusicScriptStore.egressBlockReason(currentUrl.toString())
            if (hopBlock != null) {
                return JSONObject().put("ok", false).put("error", "egress blocked ($hopBlock)")
            }

            // Strip embedded URL credentials before dispatching.
            val sanitizedUrl = currentUrl.newBuilder().username("").password("").fragment(null).build()
            val reqBuilder = Request.Builder().url(sanitizedUrl)
            for ((k, v) in headers) {
                reqBuilder.header(k, v)
            }
            val contentType = headers["content-type"]?.toMediaTypeOrNull()
            val requestBody = when {
                method == "GET" || method == "HEAD" -> null
                bodyBytes != null -> bodyBytes.toRequestBody(contentType)
                method == "POST" || method == "PUT" || method == "PATCH" -> ByteArray(0).toRequestBody(contentType)
                else -> null
            }
            reqBuilder.method(method, requestBody)

            val call = perCallClient.newCall(reqBuilder.build())
            inFlightHttp[reqId] = call
            if (generation.get() != ownerGen) {
                call.cancel()
                return JSONObject().put("ok", false).put("error", "sandbox closed")
            }

            call.execute().use { resp ->
                val status = resp.code
                val location = resp.header("Location")?.trim()
                if (status in REDIRECT_CODES && !location.isNullOrEmpty()) {
                    redirects += 1
                    if (redirects > MAX_REDIRECTS) {
                        return JSONObject().put("ok", false).put("error", "egress blocked (too-many-redirects)")
                    }
                    val nextUrl = sanitizedUrl.resolve(location)
                        ?: return JSONObject().put("ok", false).put("error", "invalid redirect location")
                    if ((status == 303 && method != "HEAD") || ((status == 301 || status == 302) && method == "POST")) {
                        method = "GET"
                        bodyBytes = null
                        headers = headers.filterKeys { !it.startsWith("content-") }.toMutableMap()
                    }
                    val sameOrigin = nextUrl.scheme == sanitizedUrl.scheme &&
                        nextUrl.host.equals(sanitizedUrl.host, ignoreCase = true) &&
                        nextUrl.port == sanitizedUrl.port
                    if (!sameOrigin) {
                        headers = headers.filterKeys { it !in CREDENTIAL_HEADERS }.toMutableMap()
                    }
                    currentUrl = nextUrl
                    return@use
                }

                val respBody = resp.body
                val declaredLen = respBody?.contentLength() ?: -1L
                if (declaredLen > MAX_HTTP_RESPONSE_BYTES.toLong()) {
                    return JSONObject().put("ok", false).put("error", "response exceeds 4MB limit")
                }
                val bytes = if (respBody != null) {
                    readBoundedResponseBytes(respBody.byteStream(), MAX_HTTP_RESPONSE_BYTES)
                } else {
                    ByteArray(0)
                }
                val respHeadersJson = JSONObject()
                for (name in resp.headers.names()) {
                    val lower = name.lowercase(Locale.US)
                    respHeadersJson.put(lower, resp.headers.values(name).joinToString(", "))
                }
                val bodyB64 = Base64.getEncoder().encodeToString(bytes)
                return JSONObject()
                    .put("ok", true)
                    .put("statusCode", status)
                    .put("statusMessage", resp.message)
                    .put("headers", respHeadersJson)
                    .put("body", bodyB64)
            }
        }
    }

    private fun deliverHttpResponse(ownerGen: Long, reqId: String, responseJson: JSONObject) {
        if (generation.get() != ownerGen) return
        val wv = sandboxWebView ?: return
        val js = "window.__lxResolveHttp && window.__lxResolveHttp(${JSONObject.quote(reqId)}, ${JSONObject.quote(responseJson.toString())});"
        mainHandler.post {
            if (generation.get() == ownerGen && sandboxWebView === wv) {
                runCatching { wv.evaluateJavascript(js, null) }
            }
        }
    }

    private fun cleanRequestHeaders(raw: JSONObject?): MutableMap<String, String> {
        val out = linkedMapOf<String, String>()
        if (raw == null) return out
        val keys = raw.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            val lower = name.lowercase(Locale.US)
            if (lower in HOP_HEADERS || !HEADER_NAME_REGEX.matches(lower)) continue
            val value = if (raw.isNull(name)) continue else raw.opt(name)?.toString() ?: continue
            if (HEADER_UNSAFE_VALUE_REGEX.containsMatchIn(value)) continue
            out[lower] = value
        }
        return out
    }

    private fun readBoundedResponseBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        input.use { stream ->
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                total += n
                if (total > maxBytes) {
                    throw IOException("response exceeds ${maxBytes / (1024 * 1024)}MB limit")
                }
                out.write(buf, 0, n)
            }
        }
        return out.toByteArray()
    }

    private fun extractMediaUrl(envelope: JSONObject): String? {
        val rawData = if (envelope.isNull("data")) null else envelope.opt("data")
        val rawUrl = when (rawData) {
            is String -> rawData
            is JSONObject -> if (rawData.isNull("url")) null else rawData.optString("url", "")
            else -> null
        }?.trim().orEmpty()
        if (rawUrl.isEmpty() || rawUrl.length > 4096) return null
        if (!rawUrl.startsWith("http://", ignoreCase = true) && !rawUrl.startsWith("https://", ignoreCase = true)) {
            return null
        }
        return rawUrl
    }

    private fun extractMergedLyrics(envelope: JSONObject): String? {
        val rawData = if (envelope.isNull("data")) null else envelope.opt("data")
        return when (rawData) {
            is String -> rawData.trim().takeIf { it.isNotEmpty() }
            is JSONObject -> {
                val lxlyric = if (rawData.isNull("lxlyric")) "" else rawData.optString("lxlyric", "").trim()
                val lyric = if (rawData.isNull("lyric")) "" else rawData.optString("lyric", "").trim()
                val tlyric = if (rawData.isNull("tlyric")) "" else rawData.optString("tlyric", "").trim()
                val rlyric = if (rawData.isNull("rlyric")) "" else rawData.optString("rlyric", "").trim()
                val primary = when {
                    lxlyric.isNotEmpty() && lxlyric.contains('<') -> lxlyric
                    lyric.isNotEmpty() -> lyric
                    else -> lxlyric
                }
                LxMusicCatalogClient.mergeLrcLayers(primary, tlyric, rlyric)
            }
            else -> null
        }
    }

    companion object {
        private const val TAG = "LxMusicSandboxEngine"
        private const val SANDBOX_HOST = "appassets.androidplatform.net"
        private const val SANDBOX_PATH = "/assets/lx/lx-sandbox.html"
        private const val SANDBOX_URL = "https://$SANDBOX_HOST$SANDBOX_PATH"
        private const val NATIVE_BRIDGE_NAME = "__lxNative"

        private const val DEFAULT_LOAD_TIMEOUT_MS = 10_000L
        private const val CALL_TIMEOUT_MS = 20_000L
        private const val LYRIC_TIMEOUT_MS = 12_000L
        private const val DEFAULT_HTTP_TIMEOUT_MS = 15_000L
        private const val MAX_HTTP_TIMEOUT_MS = 60_000L
        private const val MAX_HTTP_REQUEST_BYTES = 2 * 1024 * 1024
        private const val MAX_HTTP_RESPONSE_BYTES = 4 * 1024 * 1024
        private const val MAX_PENDING_HTTP = 24
        private const val MAX_REDIRECTS = 8
        private const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private val HEADER_NAME_REGEX = Regex("^[!#$%&'*+.^_`|~0-9a-z-]+$")
        private val HEADER_UNSAFE_VALUE_REGEX = Regex("[\\r\\n\\u0000]")
        private val HOP_HEADERS = setOf(
            "host",
            "content-length",
            "connection",
            "transfer-encoding",
            "upgrade",
            "keep-alive",
            "te",
            "trailer",
            "expect",
            "proxy-authorization",
            "proxy-connection",
        )
        private val CREDENTIAL_HEADERS = setOf("authorization", "cookie", "proxy-authorization")

        val shared: LxMusicSandboxEngine by lazy { LxMusicSandboxEngine() }
    }
}
