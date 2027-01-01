package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.QrLoginUiState
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import com.example.foliaspatial.p7f3a9c12.sources.MusicSourceDescriptor
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.TextFieldDefaults
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
private const val MOBILE_ANDROID_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

private const val NETEASE_DESKTOP_LOGIN_URL = "https://music.163.com/#/login"
private const val NETEASE_MOBILE_LOGIN_URL = "https://m.music.163.com/"
private const val KUGOU_DESKTOP_LOGIN_URL = "https://www.kugou.com/"
private const val KUGOU_MOBILE_LOGIN_URL = "https://m.kugou.com/"
private const val QQ_LOGIN_URL =
    "https://xui.ptlogin2.qq.com/cgi-bin/xlogin?appid=716027609&daid=383&style=33" +
        "&login_text=%E7%99%BB%E5%BD%95&hide_title_bar=1&hide_border=1&target=self" +
        "&s_url=https%3A%2F%2Fgraph.qq.com%2Foauth2.0%2Flogin_jump&pt_3rd_aid=100497308"
private const val QQ_MUSIC_HOME_URL = "https://y.qq.com/"
private const val BODIAN_LOGIN_URL = "https://bodian-oia.kuwo.cn/"
private const val YTM_LOGIN_URL = "https://music.youtube.com/"
private const val YTM_GOOGLE_SIGNIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F"

private val NETEASE_COOKIE_DOMAINS = listOf(
    "https://music.163.com",
    "https://interface3.music.163.com",
)
private val KUGOU_COOKIE_DOMAINS = listOf(
    "https://www.kugou.com",
    "https://m.kugou.com",
    "https://kugou.com",
)
private val QQ_COOKIE_DOMAINS = listOf(
    "https://y.qq.com",
    "https://u.y.qq.com",
    "https://graph.qq.com",
    "https://qq.com",
)
private val BODIAN_COOKIE_DOMAINS = listOf(
    "https://bodian-oia.kuwo.cn",
    "https://bd-api.kuwo.cn",
    "https://kuwo.cn",
)
private val YTM_COOKIE_DOMAINS = listOf(
    "https://.google.com",
    "https://google.com",
    "https://.youtube.com",
    "https://youtube.com",
    "https://music.youtube.com",
)
private val YTM_AUTH_COOKIE_KEYS = listOf(
    "SAPISID",
    "__Secure-3PAPISID",
    "__Secure-1PAPISID",
    "SID",
    "HSID",
    "SSID",
    "APISID",
    "LOGIN_INFO",
    "__Secure-3PSID",
    "__Secure-1PSID",
)

private enum class LoginModalTab(val label: String) {
    WEB_AUTO("网页登录（自动提取）"),
    MANUAL_COOKIE("手动粘贴 Cookie"),
    QR_CODE("二维码（辅助）"),
}

private data class PlatformLoginSpec(
    val supportsNativeQr: Boolean,
    val defaultTab: LoginModalTab,
    val visibleTabs: List<LoginModalTab>,
    val qrTabLabel: String,
    val desktopLoginUrl: String,
    val mobileLoginUrl: String? = null,
    val cookieDomains: List<String>,
    val authCookieKeys: List<String>,
    val initialWebStatus: String,
    val missingCookieHint: String,
    val manualHint: String,
    val manualPlaceholder: String,
)

private fun descriptorForPlatform(platform: QrLoginPlatform): MusicSourceDescriptor? =
    FoliaSourcePluginRegistry.CANONICAL_ORDER
        .asSequence()
        .map { FoliaSourcePluginRegistry.descriptorFor(it) }
        .firstOrNull { it.loginPlatform == platform }

private fun canonicalLoginPlatforms(): List<QrLoginPlatform> =
    FoliaSourcePluginRegistry.CANONICAL_ORDER.mapNotNull {
        FoliaSourcePluginRegistry.descriptorFor(it).loginPlatform
    }

private fun QrLoginPlatform.canonicalDisplayName(): String =
    descriptorForPlatform(this)?.source?.displayName ?: displayName

private fun QrLoginPlatform.loginSpec(): PlatformLoginSpec = when (this) {
    QrLoginPlatform.NETEASE -> PlatformLoginSpec(
        supportsNativeQr = true,
        defaultTab = LoginModalTab.WEB_AUTO,
        visibleTabs = LoginModalTab.entries,
        qrTabLabel = LoginModalTab.QR_CODE.label,
        desktopLoginUrl = NETEASE_DESKTOP_LOGIN_URL,
        mobileLoginUrl = NETEASE_MOBILE_LOGIN_URL,
        cookieDomains = NETEASE_COOKIE_DOMAINS,
        authCookieKeys = listOf("MUSIC_U", "__csrf", "NMTID"),
        initialWebStatus = "在网页中完成登录后将自动提取 Cookie · 无需扫码",
        missingCookieHint = "未检测到有效 MUSIC_U，仍在尝试提交当前 Cookie…",
        manualHint = "粘贴网易云音乐完整 Cookie（必须包含 MUSIC_U=...）",
        manualPlaceholder = "例如：MUSIC_U=xxxx; __csrf=xxxx;",
    )

    QrLoginPlatform.KUGOU -> PlatformLoginSpec(
        supportsNativeQr = false,
        defaultTab = LoginModalTab.WEB_AUTO,
        visibleTabs = listOf(LoginModalTab.WEB_AUTO, LoginModalTab.MANUAL_COOKIE),
        qrTabLabel = LoginModalTab.QR_CODE.label,
        desktopLoginUrl = KUGOU_DESKTOP_LOGIN_URL,
        mobileLoginUrl = KUGOU_MOBILE_LOGIN_URL,
        cookieDomains = KUGOU_COOKIE_DOMAINS,
        authCookieKeys = listOf("token", "t", "userid", "KugooID", "KuGou", "NickName"),
        initialWebStatus = "在网页中完成登录后将自动提取 Cookie · 无需扫码",
        missingCookieHint = "未检测到完整 token / userid，仍在尝试提交当前 Cookie…",
        manualHint = "粘贴酷狗音乐完整 Cookie（建议包含 token=...、userid=...）",
        manualPlaceholder = "例如：token=xxxx; userid=123456; KugooID=123456;",
    )

    QrLoginPlatform.QQ -> PlatformLoginSpec(
        supportsNativeQr = true,
        defaultTab = LoginModalTab.WEB_AUTO,
        visibleTabs = LoginModalTab.entries,
        qrTabLabel = LoginModalTab.QR_CODE.label,
        desktopLoginUrl = QQ_LOGIN_URL,
        cookieDomains = QQ_COOKIE_DOMAINS,
        authCookieKeys = listOf("qm_keyst", "qqmusic_key", "p_skey", "skey", "uin", "p_uin"),
        initialWebStatus = "在网页中完成登录后将自动提取 Cookie · 无需扫码",
        missingCookieHint = "未检测到完整 qm_keyst / uin，仍在尝试提交当前 Cookie…",
        manualHint = "粘贴 QQ 音乐完整 Cookie（建议包含 uin=...、p_skey=... 或 qm_keyst=...）",
        manualPlaceholder = "例如：uin=o123456; p_skey=xxxx; qm_keyst=xxxx;",
    )

    QrLoginPlatform.BODIAN -> PlatformLoginSpec(
        supportsNativeQr = true,
        defaultTab = LoginModalTab.QR_CODE,
        visibleTabs = listOf(LoginModalTab.QR_CODE, LoginModalTab.MANUAL_COOKIE),
        qrTabLabel = "二维码登录（推荐）",
        desktopLoginUrl = BODIAN_LOGIN_URL,
        cookieDomains = BODIAN_COOKIE_DOMAINS,
        authCookieKeys = listOf("uid", "userid", "token"),
        initialWebStatus = "波点音乐支持在「二维码登录」直接用波点 App 扫码，或在「手动粘贴 Cookie」输入 uid=...; token=...",
        missingCookieHint = "未检测到完整 uid / token，建议使用「二维码登录」或手动粘贴凭据…",
        manualHint = "粘贴波点音乐凭据 Cookie（包含 uid=...; token=...）或抓包 JSON；也可切到「二维码登录」用波点 App 直接扫码",
        manualPlaceholder = "例如：uid=12345678; token=xxxxxxxx;",
    )

    QrLoginPlatform.YOUTUBE_MUSIC -> PlatformLoginSpec(
        supportsNativeQr = false,
        defaultTab = LoginModalTab.WEB_AUTO,
        visibleTabs = listOf(LoginModalTab.WEB_AUTO, LoginModalTab.MANUAL_COOKIE),
        qrTabLabel = LoginModalTab.QR_CODE.label,
        desktopLoginUrl = YTM_LOGIN_URL,
        cookieDomains = YTM_COOKIE_DOMAINS,
        authCookieKeys = YTM_AUTH_COOKIE_KEYS,
        initialWebStatus = "在网页登录 YouTube Music 自动提取 Cookie；若被 Google 拦截，请切到「手动粘贴 Cookie」",
        missingCookieHint = "未检测到有效 SAPISID / __Secure-3PAPISID，仍在尝试提交当前 Cookie…",
        manualHint = "若 Google 拦截内置浏览器登录，请在电脑浏览器打开 music.youtube.com 并复制请求头中含 SAPISID=... 的 Cookie 粘贴于此（PICO OS 6 剪贴板与电脑自动同步）",
        manualPlaceholder = "例如：SAPISID=xxxx; SID=xxxx; HSID=xxxx; SSID=xxxx; APISID=xxxx; __Secure-3PAPISID=xxxx;",
    )
}

private data class ExtractedCookieResult(
    val mergedMap: Map<String, String>,
    val headerString: String,
    val isReadyForAutoSubmit: Boolean,
    val shouldNavigateQqHome: Boolean,
)

private fun mergeDomainCookies(domains: List<String>): LinkedHashMap<String, String> {
    val cm = CookieManager.getInstance()
    val merged = LinkedHashMap<String, String>()
    for (domain in domains) {
        val raw = runCatching { cm.getCookie(domain) }.getOrNull().orEmpty()
        if (raw.isBlank()) continue
        raw.split(';').forEach { segment ->
            val idx = segment.indexOf('=')
            if (idx <= 0) return@forEach
            val key = segment.substring(0, idx).trim()
            val value = segment.substring(idx + 1).trim()
            if (key.isEmpty()) return@forEach
            if (value.isEmpty() || value.equals("deleted", ignoreCase = true) || value == "\"\"") {
                return@forEach
            }
            merged[key] = value
        }
    }
    return merged
}

private fun formatCookieHeader(cookies: Map<String, String>): String =
    cookies.entries.joinToString("; ") { (k, v) -> "$k=$v" }

private fun extractPlatformCookies(
    platform: QrLoginPlatform,
    currentUrl: String,
): ExtractedCookieResult {
    return when (platform) {
        QrLoginPlatform.NETEASE -> {
            val map = mergeDomainCookies(NETEASE_COOKIE_DOMAINS)
            val musicU = map["MUSIC_U"].orEmpty()
            ExtractedCookieResult(
                mergedMap = map,
                headerString = formatCookieHeader(map),
                isReadyForAutoSubmit = musicU.length >= 20,
                shouldNavigateQqHome = false,
            )
        }

        QrLoginPlatform.KUGOU -> {
            val map = mergeDomainCookies(KUGOU_COOKIE_DOMAINS)
            val token = map["token"].orEmpty().ifBlank { map["t"].orEmpty() }
            val userid = map["userid"].orEmpty().ifBlank { map["KugooID"].orEmpty() }
            val kuGouBundle = map["KuGou"].orEmpty()
            val ready = (token.isNotBlank() && userid.isNotBlank() && userid != "0") ||
                kuGouBundle.contains("userid=", ignoreCase = true)
            ExtractedCookieResult(
                mergedMap = map,
                headerString = formatCookieHeader(map),
                isReadyForAutoSubmit = ready,
                shouldNavigateQqHome = false,
            )
        }

        QrLoginPlatform.QQ -> {
            val map = mergeDomainCookies(QQ_COOKIE_DOMAINS)
            val qmKeyst = map["qm_keyst"].orEmpty()
            val qqMusicKey = map["qqmusic_key"].orEmpty()
            val pSkey = map["p_skey"].orEmpty()
            val skey = map["skey"].orEmpty()
            val uin = map["uin"].orEmpty().ifBlank { map["p_uin"].orEmpty() }
            val hasJumpUrl = currentUrl.contains("login_jump", ignoreCase = true) ||
                currentUrl.contains("graph.qq.com", ignoreCase = true)
            val hasAnySkey = pSkey.isNotBlank() || skey.isNotBlank() ||
                currentUrl.contains("p_skey=", ignoreCase = true) ||
                currentUrl.contains("skey=", ignoreCase = true)
            val shouldJumpHome = hasJumpUrl && hasAnySkey && qmKeyst.isBlank() && qqMusicKey.isBlank()
            val onQqMusic = currentUrl.contains("y.qq.com", ignoreCase = true)
            val hasKey = qmKeyst.isNotBlank() || qqMusicKey.isNotBlank()
            val ready = hasKey || (pSkey.isNotBlank() && uin.isNotBlank() && onQqMusic)
            ExtractedCookieResult(
                mergedMap = map,
                headerString = formatCookieHeader(map),
                isReadyForAutoSubmit = ready,
                shouldNavigateQqHome = shouldJumpHome,
            )
        }

        QrLoginPlatform.BODIAN -> {
            val map = mergeDomainCookies(BODIAN_COOKIE_DOMAINS)
            val uid = map["uid"].orEmpty().ifBlank { map["userid"].orEmpty() }
            val token = map["token"].orEmpty()
            val ready = uid.isNotBlank() && uid != "0" && token.isNotBlank()
            ExtractedCookieResult(
                mergedMap = map,
                headerString = formatCookieHeader(map),
                isReadyForAutoSubmit = ready,
                shouldNavigateQqHome = false,
            )
        }

        QrLoginPlatform.YOUTUBE_MUSIC -> {
            val map = mergeDomainCookies(YTM_COOKIE_DOMAINS)
            val sapisid = map["SAPISID"].orEmpty()
            val secure3p = map["__Secure-3PAPISID"].orEmpty()
            val ready = sapisid.isNotBlank() || secure3p.isNotBlank()
            ExtractedCookieResult(
                mergedMap = map,
                headerString = formatCookieHeader(map),
                isReadyForAutoSubmit = ready,
                shouldNavigateQqHome = false,
            )
        }
    }
}

internal fun extractPrimaryAuthSignature(
    platform: QrLoginPlatform,
    mergedMap: Map<String, String>,
    isReady: Boolean,
): String {
    if (!isReady) return ""
    return when (platform) {
        QrLoginPlatform.NETEASE -> mergedMap["MUSIC_U"].orEmpty()
        QrLoginPlatform.KUGOU ->
            "${mergedMap["token"].orEmpty()}|${mergedMap["userid"].orEmpty()}|${mergedMap["KugooID"].orEmpty()}|${mergedMap["KuGou"].orEmpty()}"
        QrLoginPlatform.QQ -> {
            val uin = mergedMap["uin"].orEmpty().ifBlank { mergedMap["p_uin"].orEmpty() }
            "${mergedMap["qm_keyst"].orEmpty()}|${mergedMap["qqmusic_key"].orEmpty()}|${mergedMap["p_skey"].orEmpty()}|$uin"
        }
        QrLoginPlatform.BODIAN -> {
            val uid = mergedMap["uid"].orEmpty().ifBlank { mergedMap["userid"].orEmpty() }
            val token = mergedMap["token"].orEmpty()
            if (uid.isBlank() && token.isBlank()) "" else "$uid|$token"
        }
        QrLoginPlatform.YOUTUBE_MUSIC -> {
            val sapisid = mergedMap["SAPISID"].orEmpty()
            val secure3p = mergedMap["__Secure-3PAPISID"].orEmpty()
            val loginInfo = mergedMap["LOGIN_INFO"].orEmpty()
            val primary = sapisid.ifBlank { secure3p }
            if (primary.isBlank()) "" else "$primary|$secure3p|$loginInfo"
        }
    }
}

internal fun shouldAutoSubmitExtractedCookie(
    isReady: Boolean,
    currentSignature: String,
    baselineSignature: String,
): Boolean = isReady && currentSignature.isNotEmpty() && currentSignature != baselineSignature

private fun expirePlatformAuthCookies(platform: QrLoginPlatform) {
    val cm = CookieManager.getInstance()
    val spec = platform.loginSpec()
    for (domain in spec.cookieDomains) {
        for (key in spec.authCookieKeys) {
            runCatching { cm.setCookie(domain, "$key=; Max-Age=0; Path=/") }
        }
    }
    runCatching { cm.flush() }
}

/**
 * Forward-floating compact opaque theme-adaptive Folia account sign-in card.
 * Supports direct in-headset interactive WebView sign-in with automatic CookieManager
 * extraction (default), manual Cookie paste, and QR code fallback.
 * Built without any full-window scrim or coplanar `backgroundMaterial` (zero XR flicker).
 * Built strictly with SpatialUI components (zero Material imports).
 */
@Composable
fun QrLoginSpatialModal(
    qrState: QrLoginUiState,
    onSwitchPlatform: (QrLoginPlatform) -> Unit,
    onRefreshQr: () -> Unit,
    onSubmitManualCookie: (String) -> Unit,
    onDismiss: () -> Unit,
    availablePlatforms: List<QrLoginPlatform> = canonicalLoginPlatforms(),
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val loginSpec = remember(qrState.platform) { qrState.platform.loginSpec() }
    var activeTab by remember(qrState.platform) { mutableStateOf(loginSpec.defaultTab) }
    val visibleTabs = loginSpec.visibleTabs
    var cookieText by remember(qrState.platform) { mutableStateOf("") }

    val modalShape = RoundedCornerShape(26.dp)

    Column(
        modifier = modifier
            .width(920.dp)
            .height(640.dp)
            .clip(modalShape)
            .background(chrome.modalCardBrush, modalShape)
            .border(if (chrome.isDark) 0.6.dp else 1.0.dp, chrome.modalCardBorderBrush, modalShape)
            .pointerInput(Unit) {
                detectTapGestures { /* absorb inner clicks */ }
            }
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top header bar: title + platform pills + close button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zOffset { 2.dp.toPx() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "账号登录",
                    style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassInkPrimary,
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(chrome.modalSubtleFill)
                        .border(if (chrome.isDark) 0.55.dp else 1.dp, chrome.modalSectionBorder, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val platformsToShow = remember(availablePlatforms, qrState.platform) {
                        if (qrState.platform in availablePlatforms) availablePlatforms
                        else availablePlatforms + qrState.platform
                    }
                    platformsToShow.forEach { platform ->
                        val selected = qrState.platform == platform
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) chrome.modalCyanFill else Color.Transparent,
                                    CircleShape,
                                )
                                .border(
                                    1.dp,
                                    if (selected) chrome.modalCyanBorder else Color.Transparent,
                                    CircleShape,
                                )
                                .spatialHoverEffect()
                                .clickable { onSwitchPlatform(platform) }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = platform.canonicalDisplayName(),
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) GlassCyanInk else GlassInkSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(chrome.modalSubtleFill)
                    .border(1.dp, chrome.modalSectionBorder, CircleShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✕ 关闭",
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
            }
        }

        // Login Tabs (QR tab shown for platforms supporting native QR login)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zOffset { 2.dp.toPx() }
                .clip(CircleShape)
                .background(chrome.modalSubtleFill)
                .border(1.dp, chrome.modalSectionBorder, CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            visibleTabs.forEach { tab ->
                val selected = activeTab == tab
                val tabLabel = if (tab == LoginModalTab.QR_CODE) loginSpec.qrTabLabel else tab.label
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            if (selected) chrome.modalChipActiveFill else Color.Transparent,
                            CircleShape,
                        )
                        .border(
                            1.dp,
                            if (selected) chrome.modalCyanBorder else Color.Transparent,
                            CircleShape,
                        )
                        .spatialHoverEffect()
                        .clickable { activeTab = tab }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tabLabel,
                        style = PicoTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (selected) GlassCyanInk else GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Body content elevated 2dp above opaque card plane
        when (activeTab) {
            LoginModalTab.WEB_AUTO -> {
                key(qrState.platform) {
                    WebCookieAutoLoginTab(
                        platform = qrState.platform,
                        repoStatusText = qrState.statusText,
                        onSubmitCookie = onSubmitManualCookie,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .zOffset { 2.dp.toPx() },
                    )
                }
            }

            LoginModalTab.MANUAL_COOKIE -> {
                ManualCookieLoginTab(
                    platform = qrState.platform,
                    statusText = qrState.statusText,
                    cookieText = cookieText,
                    onCookieTextChange = { cookieText = it },
                    onSubmit = {
                        val trimmed = cookieText.trim()
                        if (trimmed.isNotEmpty()) {
                            onSubmitManualCookie(trimmed)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .zOffset { 2.dp.toPx() },
                )
            }

            LoginModalTab.QR_CODE -> {
                QrFallbackLoginTab(
                    qrState = qrState,
                    onRefreshQr = onRefreshQr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .zOffset { 2.dp.toPx() },
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun WebCookieAutoLoginTab(
    platform: QrLoginPlatform,
    repoStatusText: String,
    onSubmitCookie: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val context = LocalContext.current
    val loginSpec = remember(platform) { platform.loginSpec() }
    val initialUrl = loginSpec.desktopLoginUrl

    // Snapshot any pre-existing session cookie on mount so already-logged-in sources NEVER auto-exit!
    var baselineAuthSignature by remember(platform) {
        val init = extractPlatformCookies(platform, initialUrl)
        mutableStateOf(extractPrimaryAuthSignature(platform, init.mergedMap, init.isReadyForAutoSubmit))
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var useMobileNetEase by remember { mutableStateOf(false) }
    var currentPageUrl by remember { mutableStateOf(initialUrl) }
    var webPageStatus by remember(platform) {
        mutableStateOf(
            if (baselineAuthSignature.isNotEmpty()) {
                "当前音源已登录 · 可在网页中切换账号，或点击「重置网页登录态」重新登录"
            } else {
                loginSpec.initialWebStatus
            },
        )
    }
    var statusTone by remember(platform) { mutableIntStateOf(if (baselineAuthSignature.isNotEmpty()) 1 else 0) }
    var autoSubmitted by remember { mutableStateOf(false) }
    var qqHomeRedirected by remember { mutableStateOf(false) }

    fun handleCookieCheck(wv: WebView?, urlHint: String, forceSubmit: Boolean) {
        val cm = CookieManager.getInstance()
        runCatching { cm.flush() }
        val activeUrl = urlHint.ifBlank { wv?.url.orEmpty() }.ifBlank { currentPageUrl }
        val result = extractPlatformCookies(platform, activeUrl)
        val currentSig = extractPrimaryAuthSignature(platform, result.mergedMap, result.isReadyForAutoSubmit)

        if (!forceSubmit && platform == QrLoginPlatform.QQ && result.shouldNavigateQqHome && !qqHomeRedirected) {
            qqHomeRedirected = true
            webPageStatus = "已检测到 QQ 授权跳转，正在打开 y.qq.com 换取凭证…"
            statusTone = 1
            wv?.loadUrl(QQ_MUSIC_HOME_URL)
            return
        }

        if (forceSubmit) {
            if (result.headerString.isBlank()) {
                webPageStatus = "暂未检测到 ${platform.canonicalDisplayName()} Cookie，请先完成网页登录"
                statusTone = 3
                return
            }
            if (!result.isReadyForAutoSubmit) {
                webPageStatus = loginSpec.missingCookieHint
                statusTone = 1
            } else {
                webPageStatus = "已检测到登录凭证，正在保存…"
                statusTone = 2
            }
            autoSubmitted = true
            baselineAuthSignature = currentSig
            onSubmitCookie(result.headerString)
            return
        }

        // Ignore pre-existing unchanged cookies matching baselineAuthSignature.
        if (!autoSubmitted && shouldAutoSubmitExtractedCookie(result.isReadyForAutoSubmit, currentSig, baselineAuthSignature)) {
            autoSubmitted = true
            baselineAuthSignature = currentSig
            webPageStatus = "已检测到新登录凭证，正在保存…"
            statusTone = 2
            onSubmitCookie(result.headerString)
        }
    }

    // Periodic CookieManager sniffer (every 900ms) while WebView tab is mounted
    LaunchedEffect(platform, webViewRef, autoSubmitted) {
        while (!autoSubmitted) {
            delay(900L)
            handleCookieCheck(webViewRef, currentPageUrl, forceSubmit = false)
        }
    }

    // Surface validation feedback from repository when auto/manual submit completes or fails
    LaunchedEffect(repoStatusText, autoSubmitted) {
        if (!autoSubmitted) return@LaunchedEffect
        when {
            repoStatusText.contains("Cookie 已生效") -> {
                webPageStatus = repoStatusText
                statusTone = 2
            }
            repoStatusText.contains("Cookie 校验失败") -> {
                webPageStatus = repoStatusText
                statusTone = 3
                autoSubmitted = false
            }
            repoStatusText.contains("正在校验") -> {
                webPageStatus = "已检测到登录凭证，正在保存…"
                statusTone = 2
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching { wv.stopLoading() }
                runCatching { (wv.parent as? ViewGroup)?.removeView(wv) }
                runCatching { wv.destroy() }
            }
            webViewRef = null
        }
    }

    val frameShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Interactive WebView frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(frameShape)
                .background(Color.White, frameShape)
                .border(1.dp, chrome.modalSectionBorder, frameShape),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(AndroidColor.WHITE)
                        isFocusable = true
                        isFocusableInTouchMode = true
                        setOnTouchListener { v, _ ->
                            v.requestFocus()
                            false
                        }

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = false
                            displayZoomControls = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString = DESKTOP_CHROME_UA
                        }

                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val uri: Uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                return scheme != "http" && scheme != "https"
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val finishedUrl = url.orEmpty()
                                if (finishedUrl.isNotBlank()) {
                                    currentPageUrl = finishedUrl
                                }
                                runCatching { CookieManager.getInstance().flush() }
                                handleCookieCheck(view, finishedUrl, forceSubmit = false)
                            }
                        }

                        loadUrl(initialUrl)
                        webViewRef = this
                    }
                },
            )
        }

        // Crisp status line under WebView
        val statusColor = when (statusTone) {
            2 -> GlassSuccessInk
            3 -> GlassErrorInk
            1 -> GlassAmberInk
            else -> GlassInkSecondary
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(chrome.modalSectionFill)
                .border(1.dp, chrome.modalSectionBorder, CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when (statusTone) {
                                2 -> GlassSuccessInk
                                3 -> GlassErrorInk
                                1 -> GlassAmberDot
                                else -> GlassCyanDot
                            },
                        ),
                )
                Text(
                    text = webPageStatus,
                    style = PicoTheme.typography.bodySmall.merge(FoliaTabularNumeralStyle).copy(
                        fontWeight = if (statusTone != 0) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (currentPageUrl.isNotBlank()) {
                val hostLabel = runCatching { Uri.parse(currentPageUrl).host.orEmpty() }.getOrDefault("")
                if (hostLabel.isNotBlank()) {
                    Text(
                        text = hostLabel,
                        style = PicoTheme.typography.bodyTiny.merge(FoliaTabularNumeralStyle),
                        color = GlassInkSecondary.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                }
            }
        }

        // Action buttons bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { handleCookieCheck(webViewRef, currentPageUrl, forceSubmit = true) },
                size = ButtonDefaults.Small,
                modifier = Modifier.weight(1.2f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = chrome.modalCyanFill,
                    contentColor = GlassCyanInk,
                ),
            ) {
                Text("立即提取 Cookie")
            }

            Button(
                onClick = {
                    expirePlatformAuthCookies(platform)
                    webViewRef?.post {
                        baselineAuthSignature = ""
                        autoSubmitted = false
                        qqHomeRedirected = false
                        statusTone = 0
                        webPageStatus = "已重置网页登录态，请登录新账号"
                        val reloadUrl = if (useMobileNetEase) {
                            loginSpec.mobileLoginUrl ?: loginSpec.desktopLoginUrl
                        } else {
                            loginSpec.desktopLoginUrl
                        }
                        currentPageUrl = reloadUrl
                        webViewRef?.loadUrl(reloadUrl)
                    }
                },
                size = ButtonDefaults.Small,
                modifier = Modifier.weight(1.05f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = chrome.modalSubtleFill,
                    contentColor = GlassInkPrimary,
                ),
            ) {
                Text("重置网页登录态")
            }

            Button(
                onClick = {
                    when (platform) {
                        QrLoginPlatform.NETEASE -> {
                            val nextMobile = !useMobileNetEase
                            useMobileNetEase = nextMobile
                            val targetUrl = if (nextMobile) NETEASE_MOBILE_LOGIN_URL else NETEASE_DESKTOP_LOGIN_URL
                            val targetUa = if (nextMobile) MOBILE_ANDROID_UA else DESKTOP_CHROME_UA
                            webViewRef?.apply {
                                settings.userAgentString = targetUa
                                currentPageUrl = targetUrl
                                loadUrl(targetUrl)
                            }
                            webPageStatus = if (nextMobile) {
                                "已切到移动版（适合手机号/验证码登录）"
                            } else {
                                "已切到桌面版网易云登录页"
                            }
                            statusTone = 1
                        }

                        QrLoginPlatform.KUGOU -> {
                            val nextMobile = !useMobileNetEase
                            useMobileNetEase = nextMobile
                            val targetUrl = if (nextMobile) KUGOU_MOBILE_LOGIN_URL else KUGOU_DESKTOP_LOGIN_URL
                            val targetUa = if (nextMobile) MOBILE_ANDROID_UA else DESKTOP_CHROME_UA
                            webViewRef?.apply {
                                settings.userAgentString = targetUa
                                currentPageUrl = targetUrl
                                loadUrl(targetUrl)
                            }
                            webPageStatus = if (nextMobile) {
                                "已切到移动版酷狗（m.kugou.com）"
                            } else {
                                "已切到桌面版酷狗首页（右上角点击登录）"
                            }
                            statusTone = 1
                        }

                        QrLoginPlatform.QQ -> {
                            qqHomeRedirected = true
                            currentPageUrl = QQ_MUSIC_HOME_URL
                            webViewRef?.loadUrl(QQ_MUSIC_HOME_URL)
                            webPageStatus = "正在打开 QQ 音乐首页以同步 Cookie…"
                            statusTone = 1
                        }

                        QrLoginPlatform.BODIAN -> {
                            currentPageUrl = BODIAN_LOGIN_URL
                            webViewRef?.loadUrl(BODIAN_LOGIN_URL)
                            webPageStatus = "波点音乐推荐使用「二维码登录」扫码，或手动粘贴 uid=...; token=..."
                            statusTone = 1
                        }

                        QrLoginPlatform.YOUTUBE_MUSIC -> {
                            val goingSignIn = !currentPageUrl.contains("accounts.google.com", ignoreCase = true)
                            val targetUrl = if (goingSignIn) YTM_GOOGLE_SIGNIN_URL else YTM_LOGIN_URL
                            currentPageUrl = targetUrl
                            webViewRef?.loadUrl(targetUrl)
                            webPageStatus = if (goingSignIn) {
                                "正在前往 Google 登录（若被拦截请切到「手动粘贴 Cookie」）"
                            } else {
                                "正在打开 music.youtube.com 同步 Cookie…"
                            }
                            statusTone = 1
                        }
                    }
                },
                size = ButtonDefaults.Small,
                modifier = Modifier.weight(1.1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = chrome.modalSubtleFill,
                    contentColor = GlassInkPrimary,
                ),
            ) {
                Text(
                    when (platform) {
                        QrLoginPlatform.NETEASE,
                        QrLoginPlatform.KUGOU -> if (useMobileNetEase) "切到桌面版" else "切到移动版"
                        QrLoginPlatform.QQ -> "打开 QQ 音乐首页"
                        QrLoginPlatform.BODIAN -> "打开波点页面"
                        QrLoginPlatform.YOUTUBE_MUSIC ->
                            if (currentPageUrl.contains("accounts.google.com", ignoreCase = true)) {
                                "返回 YTM 首页"
                            } else {
                                "前往 Google 登录"
                            }
                    },
                )
            }

            Button(
                onClick = {
                    webPageStatus = "正在刷新网页…"
                    statusTone = 0
                    webViewRef?.reload()
                },
                size = ButtonDefaults.Small,
                modifier = Modifier.weight(0.8f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = chrome.modalSubtleFill,
                    contentColor = GlassInkPrimary,
                ),
            ) {
                Text("刷新网页")
            }
        }
    }
}

@Composable
private fun ManualCookieLoginTab(
    platform: QrLoginPlatform,
    statusText: String,
    cookieText: String,
    onCookieTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val context = LocalContext.current
    val loginSpec = remember(platform) { platform.loginSpec() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(chrome.modalSectionFill)
            .border(1.dp, chrome.modalSectionBorder, RoundedCornerShape(18.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "手动粘贴 ${platform.canonicalDisplayName()} Cookie",
                style = PicoTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
            )
            Text(
                text = loginSpec.manualHint,
                style = PicoTheme.typography.bodySmall,
                color = GlassInkSecondary,
            )
        }

        TextField(
            value = cookieText,
            onValueChange = onCookieTextChange,
            placeholder = {
                Text(
                    text = loginSpec.manualPlaceholder,
                    color = GlassInkSecondary,
                    style = PicoTheme.typography.bodySmall,
                )
            },
            textStyle = PicoTheme.typography.bodySmall.copy(color = GlassInkPrimary),
            colors = TextFieldDefaults.textFieldColors(
                textColor = GlassInkPrimary,
                backgroundColor = chrome.modalSubtleFill,
                focusedColor = GlassCyanInk,
                placeholderColor = GlassInkSecondary,
                errorColor = GlassErrorInk,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )

        if (statusText.isNotBlank()) {
            Text(
                text = statusText,
                style = PicoTheme.typography.bodySmall.merge(FoliaTabularNumeralStyle),
                color = when {
                    statusText.contains("生效") || statusText.contains("成功") -> GlassSuccessInk
                    statusText.contains("失败") -> GlassErrorInk
                    else -> GlassInkSecondary
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    val pasted = readClipboardPlainText(context)
                    if (pasted.isNotEmpty()) {
                        onCookieTextChange(pasted)
                    }
                },
                size = ButtonDefaults.Regular,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = chrome.modalSubtleFill,
                    contentColor = GlassInkPrimary,
                ),
            ) {
                Text("粘贴剪贴板")
            }

            Button(
                onClick = onSubmit,
                enabled = cookieText.isNotBlank(),
                size = ButtonDefaults.Regular,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = chrome.modalCyanFill,
                    contentColor = GlassCyanInk,
                ),
            ) {
                Text("保存 Cookie")
            }
        }
    }
}

@Composable
private fun QrFallbackLoginTab(
    qrState: QrLoginUiState,
    onRefreshQr: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val qrBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = qrState.qrKeyOrSig,
        key2 = qrState.qrPngBytes,
    ) {
        val bytes = qrState.qrPngBytes
        if (bytes == null || bytes.isEmpty()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val isHighlightedStatus = qrState.isPolling ||
        qrState.statusText.contains("成功") ||
        qrState.statusText.contains("已登录") ||
        qrState.statusText.contains("确认")

    val decoded = qrBitmap

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(chrome.modalSectionFill)
            .border(1.dp, chrome.modalSectionBorder, RoundedCornerShape(18.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(248.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (decoded != null) Color.White else chrome.modalSubtleFill,
                    RoundedCornerShape(18.dp),
                )
                .border(
                    2.dp,
                    if (isHighlightedStatus) chrome.modalAmberBorder else chrome.modalSectionBorder,
                    RoundedCornerShape(18.dp),
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (decoded != null) {
                Image(
                    bitmap = decoded,
                    contentDescription = "${qrState.platform.canonicalDisplayName()} 登录二维码",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(GlassCyanDot),
                    )
                    Text(
                        text = if (qrState.platform.loginSpec().supportsNativeQr) {
                            "正在生成二维码…"
                        } else {
                            "当前平台请使用网页登录或手动粘贴 Cookie"
                        },
                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = GlassInkPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isHighlightedStatus) chrome.modalAmberFill else chrome.modalSubtleFill)
                .border(
                    1.dp,
                    if (isHighlightedStatus) chrome.modalAmberBorder else chrome.modalSectionBorder,
                    CircleShape,
                )
                .padding(horizontal = 18.dp, vertical = 7.dp),
        ) {
            Text(
                text = qrState.statusText,
                style = PicoTheme.typography.labelMedium.merge(FoliaTabularNumeralStyle).copy(
                    fontWeight = if (isHighlightedStatus) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (isHighlightedStatus) GlassAmberInk else GlassInkPrimary,
                textAlign = TextAlign.Center,
            )
        }

        Button(
            onClick = onRefreshQr,
            size = ButtonDefaults.Regular,
            modifier = Modifier.width(200.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = chrome.modalSubtleFill,
                contentColor = GlassInkPrimary,
            ),
        ) {
            Text("刷新二维码")
        }
    }
}
