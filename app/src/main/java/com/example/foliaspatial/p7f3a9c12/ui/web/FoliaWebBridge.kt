package com.example.foliaspatial.p7f3a9c12.ui.web

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.foliaspatial.p7f3a9c12.audio.DemoCoverArtGenerator
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.MachiWeatherPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetAudioVisPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.mods.FoliumVisualModStore
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialCoverCache
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "FoliaWebBridge"
const val FOLIA_ASSET_HOST = "appassets.androidplatform.net"
const val FOLIA_OBS_URL = "https://$FOLIA_ASSET_HOST/assets/folia/index.html?obs=1&splash=0"
const val FOLIA_DEFAULT_COVER_URL =
    "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='64' height='64'%3E%3Cdefs%3E%3ClinearGradient id='g' x1='0' y1='0' x2='1' y2='1'%3E%3Cstop offset='0%25' stop-color='%230b1020'/%3E%3Cstop offset='100%25' stop-color='%231d2b4f'/%3E%3C/linearGradient%3E%3C/defs%3E%3Crect width='64' height='64' fill='url(%23g)'/%3E%3C/svg%3E"

object FoliaWebPayloadBuilder {

    internal fun toWebSameOriginCoverUrl(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == "null") return FOLIA_DEFAULT_COVER_URL
        if (trimmed.startsWith("data:", ignoreCase = true) ||
            trimmed.contains(FOLIA_ASSET_HOST, ignoreCase = true)
        ) {
            return trimmed
        }
        val normalized = SpatialCoverCache.normalizeUrl(trimmed) ?: return FOLIA_DEFAULT_COVER_URL
        val encoded = URLEncoder.encode(normalized, "UTF-8")
        return "https://$FOLIA_ASSET_HOST/proxy-cover?u=$encoded"
    }

    internal val isEmulatorRuntime: Boolean by lazy {
        val fp = android.os.Build.FINGERPRINT.orEmpty()
        val prod = android.os.Build.PRODUCT.orEmpty()
        val model = android.os.Build.MODEL.orEmpty()
        fp.contains("generic", ignoreCase = true) ||
            prod.contains("emulator", ignoreCase = true) ||
            prod.contains("sdk_gphone", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true)
    }

    private fun isAsciiWordPiece(text: String): Boolean {
        if (text.isEmpty()) return false
        var hasAlnum = false
        for (ch in text) {
            if (ch.isWhitespace()) return false
            if (ch.code >= 0x80) return false
            if (ch.isLetterOrDigit() || ch == '\'' || ch == '-') hasAlnum = true
        }
        return hasAlnum
    }

    /**
     * Groups consecutive non-whitespace-separated ASCII/Latin sub-word syllables
     * (e.g. `"for" + "ev" + "er "`) into a single `LyricWord` carrying its `syllables` array,
     * mirroring upstream `parserCore-B5faeMNl.js` so `Partita` (`云阶`) never splits English words apart.
     */
    internal fun buildAuthenticWebWordsJson(syllables: List<com.example.foliaspatial.p7f3a9c12.model.LyricSyllable>): JSONArray {
        val wordsArr = JSONArray()
        var i = 0
        while (i < syllables.size) {
            val first = syllables[i]
            val group = mutableListOf(first)
            val firstTrimRight = first.text.trimEnd()
            val canMerge = isAsciiWordPiece(firstTrimRight) &&
                !first.text.lastOrNull().let { it != null && it.isWhitespace() }
            if (canMerge) {
                var j = i + 1
                while (j < syllables.size) {
                    val next = syllables[j]
                    val nextHead = next.text
                    if (nextHead.isEmpty() || nextHead.first().isWhitespace()) break
                    val nextTrimRight = nextHead.trimEnd()
                    if (!isAsciiWordPiece(nextTrimRight)) break
                    group.add(next)
                    j++
                    if (nextHead.last().isWhitespace()) break
                }
                i = j
            } else {
                i++
            }

            val sylsJson = JSONArray()
            val joinedText = StringBuilder()
            var minStart = Long.MAX_VALUE
            var maxEnd = Long.MIN_VALUE
            for (syl in group) {
                val sStartMs = syl.startMs
                val sEndMs = syl.endMs.coerceAtLeast(syl.startMs + 40L)
                if (sStartMs < minStart) minStart = sStartMs
                if (sEndMs > maxEnd) maxEnd = sEndMs
                joinedText.append(syl.text)
                sylsJson.put(
                    JSONObject()
                        .put("text", syl.text)
                        .put("startTime", sStartMs / 1000.0)
                        .put("endTime", sEndMs / 1000.0),
                )
            }
            wordsArr.put(
                JSONObject()
                    .put("text", joinedText.toString())
                    .put("startTime", minStart / 1000.0)
                    .put("endTime", maxEnd / 1000.0)
                    .put("syllables", sylsJson),
            )
        }
        return wordsArr
    }

    internal fun colorToWebHex(color: ComposeColor): String {
        val r = (color.red.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        val g = (color.green.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        val b = (color.blue.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return "#%02x%02x%02x".format(r, g, b)
    }

    fun buildConfigJson(
        state: PlayerUiState,
        transparent: Boolean,
        overrideModeId: String? = null,
        fontScaleBoost: Float = 1.0f,
        spatialSplitDecor: Boolean = false,
        coverPalette: CoverFluidPalette? = null,
        isCompanion: Boolean = false,
        stageWidthDp: Float = 1272f,
        stageHeightDp: Float = 634f,
        rightOutOfFrameAllowed: Boolean = true,
    ): String {
        val cfg = state.visualConfig
        val pal = cfg.palette
        val track = state.currentTrack
        val modeId = overrideModeId ?: cfg.visualizerMode.id

        val root = JSONObject()
        root.put("activePlaybackContext", if (state.isExternalStageDriven) "stage" else "main")
        if (state.isExternalStageDriven) {
            root.put("stageSource", "stage-api")
        } else {
            root.put("stageSource", JSONObject.NULL)
        }
        root.put("hasTrack", track != null)

        if (track != null) {
            root.put(
                "song",
                JSONObject()
                    .put("id", track.id)
                    .put("name", track.title),
            )
            root.put("songArtist", track.artist)
            root.put("songAlbum", track.album)
            root.put("coverUrl", toWebSameOriginCoverUrl(track.coverUrl))
        } else {
            root.put("song", JSONObject.NULL)
            root.put("songArtist", JSONObject.NULL)
            root.put("songAlbum", JSONObject.NULL)
            root.put("coverUrl", FOLIA_DEFAULT_COVER_URL)
        }

        // Convert parsed LyricLine list into folia-major's exact LyricData schema (seconds!)
        val effectiveLyrics = if (state.isPureMusicTrack) {
            emptyList()
        } else {
            LyricSanitizer.sanitize(
                lines = state.parsedLyrics,
                enabled = cfg.filterLyricCredits,
            )
        }
        val hasExplicitAgents = effectiveLyrics.any { !it.agentId.isNullOrBlank() }
        val distinctAgentIds = LinkedHashSet<String>()
        val linesArr = JSONArray()
        for (line in effectiveLyrics) {
            val startSec = line.startMs / 1000.0
            val endSec = line.endMs.coerceAtLeast(line.startMs + 200L) / 1000.0

            val wordsArr = if (line.hasAuthenticWordTimings) {
                buildAuthenticWebWordsJson(line.syllables)
            } else {
                JSONArray().put(
                    JSONObject()
                        .put("text", line.text)
                        .put("startTime", startSec)
                        .put("endTime", endSec),
                )
            }

            val lineObj = JSONObject()
                .put("id", "line-${line.index}")
                .put("startTime", startSec)
                .put("endTime", endSec)
                .put("fullText", line.text)
                .put("words", wordsArr)

            if (cfg.showTranslation && !line.translation.isNullOrBlank()) {
                lineObj.put("translation", line.translation)
            }
            if (cfg.showPhonetic && !line.phonetic.isNullOrBlank()) {
                lineObj.put("romanization", line.phonetic)
            }
            if (line.backingSyllables.isNotEmpty()) {
                val bgWords = JSONArray()
                for (syl in line.backingSyllables) {
                    val bStart = syl.startMs / 1000.0
                    val bEnd = syl.endMs.coerceAtLeast(syl.startMs + 40L) / 1000.0
                    bgWords.put(
                        JSONObject()
                            .put("text", syl.text)
                            .put("startTime", bStart)
                            .put("endTime", bEnd),
                    )
                }
                val firstBgStartMs = line.backingSyllables.first().startMs
                val lastBgEndMs = line.backingSyllables.last().endMs.coerceAtLeast(firstBgStartMs + 100L)
                val bgText = line.backingText?.takeIf { it.isNotBlank() }
                    ?: line.backingSyllables.joinToString("") { it.text }
                val bgObj = JSONObject()
                    .put("text", bgText)
                    .put("startTime", firstBgStartMs / 1000.0)
                    .put("endTime", lastBgEndMs / 1000.0)
                    .put("words", bgWords)
                lineObj.put("backgroundVocal", bgObj)
                lineObj.put("backgroundVocals", JSONArray().put(bgObj))
            } else if (!line.backingText.isNullOrBlank()) {
                val bgWord = JSONObject()
                    .put("text", line.backingText)
                    .put("startTime", startSec + 0.15)
                    .put("endTime", endSec)
                val bgObj = JSONObject()
                    .put("text", line.backingText)
                    .put("startTime", startSec + 0.15)
                    .put("endTime", endSec)
                    .put("words", JSONArray().put(bgWord))
                lineObj.put("backgroundVocal", bgObj)
                lineObj.put("backgroundVocals", JSONArray().put(bgObj))
            }

            val explicitAgent = line.agentId?.trim()?.takeIf { it.isNotEmpty() }
            if (explicitAgent != null) {
                lineObj.put("agentId", explicitAgent)
                distinctAgentIds.add(explicitAgent)
            } else if (!hasExplicitAgents && modeId == "cappella") {
                // Fallback alternating agent IDs so cappella duet bubbles feel alive when source has no TTML agents
                lineObj.put("agentId", if (line.index % 2 == 0) "v1" else "v2")
            }
            linesArr.put(lineObj)
        }

        val isWordByWord = effectiveLyrics.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
        val lyricsObj = JSONObject()
            .put("lines", linesArr)
            .put("title", track?.title ?: "")
            .put("artist", track?.artist ?: "")
            .put("isWordByWord", isWordByWord)

        if (distinctAgentIds.isNotEmpty()) {
            val agentsObj = JSONObject()
            for (aid in distinctAgentIds) {
                val roleName = when (aid.lowercase()) {
                    "v1" -> "Lead"
                    "v2" -> "Duet"
                    "v3" -> "Vocal 3"
                    "v1000", "v2000" -> "Chorus"
                    else -> if (aid.startsWith("v100", ignoreCase = true)) "Chorus" else aid
                }
                agentsObj.put(
                    aid,
                    JSONObject()
                        .put("id", aid)
                        .put("name", roleName),
                )
            }
            lyricsObj.put(
                "ttml",
                JSONObject()
                    .put("timingMode", if (isWordByWord) "Word" else "Line")
                    .put("agents", agentsObj),
            )
        } else if (!hasExplicitAgents && modeId == "cappella" && !state.isPureMusicTrack) {
            lyricsObj.put(
                "ttml",
                JSONObject()
                    .put("timingMode", "Word")
                    .put(
                        "agents",
                        JSONObject()
                            .put("v1", JSONObject().put("id", "v1").put("name", "Lead"))
                            .put("v2", JSONObject().put("id", "v2").put("name", "Harmony")),
                    ),
            )
        }
        root.put("lyrics", lyricsObj)

        val isNightLockedMode = modeId == "lumiere" || modeId == "hanabi"
        val effectiveDaylight = !isCompanion && !isNightLockedMode && cfg.resolveStageDaylight()
        val activeAiVariant = state.activeSongAiTheme
            ?.takeIf { state.aiThemeActiveForCurrentTrack }
            ?.let { if (effectiveDaylight) it.light else it.dark }
        val activeCoverPalette = coverPalette?.takeIf { activeAiVariant == null && cfg.useCoverThemeColors }
        val resolvedBgHex = when {
            modeId == "hanabi" -> "#0b0d24"
            activeAiVariant != null -> activeAiVariant.backgroundColor
            effectiveDaylight -> pal.lightWebBgHex
            activeCoverPalette != null -> colorToWebHex(activeCoverPalette.deepBase)
            else -> pal.webBgHex
        }
        val resolvedPrimaryHex = when {
            activeAiVariant != null -> activeAiVariant.primaryColor
            effectiveDaylight -> pal.lightWebPrimaryHex
            activeCoverPalette != null -> colorToWebHex(lerp(ComposeColor.White, activeCoverPalette.accent, 0.28f))
            else -> pal.webPrimaryHex
        }
        val resolvedAccentHex = when {
            activeAiVariant != null -> activeAiVariant.accentColor
            effectiveDaylight -> pal.lightWebAccentHex
            activeCoverPalette != null -> colorToWebHex(lerp(activeCoverPalette.secondary, ComposeColor.White, 0.16f))
            else -> pal.webAccentHex
        }
        val resolvedSecondaryHex = when {
            activeAiVariant != null -> activeAiVariant.secondaryColor
            effectiveDaylight -> pal.lightWebSecondaryHex
            activeCoverPalette != null -> colorToWebHex(lerp(activeCoverPalette.primary, ComposeColor.White, 0.12f))
            else -> pal.webSecondaryHex
        }
        val themeObj = JSONObject()
            .put(
                "name",
                when {
                    activeAiVariant != null -> activeAiVariant.name
                    effectiveDaylight -> "${pal.displayName} · 日间"
                    activeCoverPalette != null -> "封面动态配色"
                    else -> pal.displayName
                },
            )
            .put("backgroundColor", resolvedBgHex)
            .put("primaryColor", resolvedPrimaryHex)
            .put("accentColor", resolvedAccentHex)
            .put("secondaryColor", resolvedSecondaryHex)
            .put("fontStyle", cfg.lyricFontStyle.id)
            .put("fontWeight", JSONObject.NULL)
            .put("animationIntensity", cfg.animationIntensity.id)
        if (activeAiVariant != null) {
            themeObj.put("provider", activeAiVariant.provider)
            if (activeAiVariant.description.isNotBlank()) {
                themeObj.put("description", activeAiVariant.description)
            }
            themeObj.put(
                "wordColors",
                JSONArray().apply {
                    for (wc in activeAiVariant.wordColors) {
                        put(JSONObject().put("word", wc.word).put("color", wc.color))
                    }
                },
            )
            themeObj.put(
                "lyricsIcons",
                JSONArray().apply {
                    for (icon in activeAiVariant.lyricsIcons) put(icon)
                },
            )
        }
        root.put("theme", themeObj)
        root.put("isDaylight", effectiveDaylight)
        root.put("visualizerMode", modeId)

        val vibrancy = cfg.backgroundVibrancy.coerceIn(0.25f, 0.95f).toDouble()
        val isSelfScenedOpaqueMode = !transparent && (modeId == "machi" || modeId == "tune" || modeId == "nebbia" || modeId == "metaphor")
        val bgObj = JSONObject()
            .put("mode", if (transparent || isSelfScenedOpaqueMode) "common" else cfg.backgroundMode.id)
            .put("transparent", transparent)
            .put(
                "common",
                JSONObject()
                    .put("useCoverColorBg", !transparent && !isSelfScenedOpaqueMode)
                    .put("opacity", if (transparent) 0.0 else (1.0 - vibrancy * 0.80).coerceIn(0.16, 0.72))
                    .put("disableGeometricBackground", transparent)
                    .put("disableVignette", transparent),
            )
            .put(
                "latent",
                JSONObject().put(
                    "tuning",
                    JSONObject()
                        // On dual-GPU Windows emulator Intel Vulkan ICD, cap non-transparent Web Latent to single-context
                        // "mesh" when paired with multi-context WebGL visualizers; real PICO Space Pro runs full "both".
                        .put(
                            "displayMode",
                            if (!transparent && isEmulatorRuntime && cfg.latentDisplayMode == LatentDisplayMode.BOTH) {
                                "mesh"
                            } else {
                                cfg.latentDisplayMode.id
                            },
                        )
                        .put("colorSource", "cover-theme")
                        .put("dynamicOnlyInPlayer", false)
                        .put("enhancedBeatResponse", true)
                        .put("ditheringSpeed", 0.1)
                        .put("ditheringAudioSpeed", 1.2)
                        .put("ditheringSize", 2.5)
                        .put("ditheringOpacity", 0.68)
                        .put("meshSpeed", 0.3)
                        .put("meshAudioSpeed", 2.0)
                        .put("meshDistortion", 0.8)
                        .put("meshSwirl", 0.1)
                        .put("overlayEnabled", true)
                        .put("overlayOpacity", (1.0 - vibrancy * 0.78).coerceIn(0.12, 0.42)),
                ),
            )
            .put(
                "monet",
                JSONObject().put(
                    "tuning",
                    JSONObject()
                        .put("backgroundSource", "cover-derived")
                        .put("backgroundLayout", "full-overlay")
                        .put("backgroundBlurPx", 8)
                        .put("backgroundOverlayOpacity", (1.0 - vibrancy * 0.86).coerceIn(0.12, 0.58))
                        .put("backgroundGrayscale", 0.0)
                        .put("backgroundSaturation", 1.32)
                        .put("backgroundWash", 0.30)
                        .put("backgroundHalfPaneOffsetX", 0)
                        .put("backgroundWashColorMode", "theme")
                        .put("backgroundWashCustomColor", if (effectiveDaylight) pal.lightWebBgHex else "#09090b")
                        .put("backgroundDriftEnabled", true)
                        .put("backgroundDriftStrength", 0.75)
                        .put("backgroundStreaksEnabled", true),
                ),
            )
            .put(
                "nomand",
                JSONObject().put(
                    "tuning",
                    JSONObject()
                        .put("imageSource", "cover-derived")
                        .put("effect", cfg.nomandEffectMode.id)
                        .put("ditheringType", "8x8")
                        .put("size", 3)
                        .put("colorSteps", 4)
                        .put("originalColors", cfg.nomandOriginalColors)
                        .put("inverted", false)
                        .put("flutedGlassSize", 0.5)
                        .put("flutedGlassDistortion", 0.5)
                        .put("flutedGlassBlur", 0.08)
                        .put("paperTextureContrast", 0.36)
                        .put("paperTextureRoughness", 0.45)
                        .put("paperTextureFiber", 0.35)
                        .put("halftoneDotsSize", 0.5)
                        .put("halftoneDotsRadius", 1.25)
                        .put("halftoneDotsContrast", 0.42)
                        .put("halftoneDotsOriginalColors", cfg.nomandOriginalColors)
                        .put("halftoneDotsInverted", false)
                        .put("lensDistortionSpread", 0.45)
                        .put("lensDistortionBulge", 0.30)
                        .put("lensDistortionDispersion", 0.65)
                        .put("overlayEnabled", true)
                        .put("overlayOpacity", (1.0 - vibrancy * 0.78).coerceIn(0.14, 0.45)),
                ),
            )
            .put(
                "sora",
                JSONObject().put(
                    "tuning",
                    JSONObject()
                        .put("blank", cfg.soraBlank),
                ),
            )
        root.put("background", bgObj)
        root.put("transparentBackground", transparent)

        // Upstream Lumiere & Hanabi allocate 3w x 3h bloom Filter FBOs (`antialias = "inherit"`).
        // At 2.0x real-device DPR, full scale creates 8192x4096 POT RGBA8 textures (~134 MB + mip pyramid)
        // that spill Adreno GMEM and thrash Pixi's texture pool (flickering + stalls).
        // Cap their render scale so 3w x 3h stays safely inside 4096x2048 POT while keeping text crisp.
        val renderGlobal = JSONObject()
            .put("scale", 1)
            .put("antialias", if (isEmulatorRuntime) "off" else "auto")
        val renderLumiere = JSONObject()
            .put("scale", if (isEmulatorRuntime) 0.85 else 0.50)
            .put("antialias", "off")
        val renderHanabi = JSONObject()
            .put("scale", if (isEmulatorRuntime) 0.85 else 0.52)
            .put("antialias", "off")
        // Sonnet & Tempera use 1w x 1h geometry/post-process buffers and ignore window.devicePixelRatio in favor
        // of `textureResolution`. Use `antialias = "auto"` so Pixi does not allocate 67-134 MB 4x MSAA Filter FBOs
        // (`Mt("auto", false) -> "off"`) while keeping smooth canvas edges, and right-size `textureResolution` to
        // 1.35x on real devices (1.0x on emulator) to cut glyph rasterization load by >55%.
        val renderVectorCrisp = JSONObject()
            .put("scale", 1)
            .put("antialias", if (isEmulatorRuntime) "off" else "auto")
        val hiTexRes = if (isEmulatorRuntime) 1.0 else 1.35

        val lumiereDarkField = if (transparent) 0.0 else ((1.0 - vibrancy) * 0.85).coerceIn(0.06, 0.65)
        val lumiereTuning = JSONObject()
            .put("render", renderLumiere)
            .put("lightIntensity", if (isCompanion) 0.98 else 1.12)
            .put("audioResponse", 1.25)
            // Keep Plane 0 Latent fluid backdrop visible whenever transparent == true (both stereo ON and OFF),
            // while preserving full Lumiere echoes, line art, fog wisps, and motes on the Main Stage.
            .put("fogDensity", if (isCompanion) 0.16 else 0.38)
            .put("darkField", lumiereDarkField)
            .put("moteAmount", if (isCompanion) 0.80 else 1.0)
            .put("bloom", if (isCompanion) 0.90 else 1.0)
            .put("textBloom", if (isCompanion) 0.94 else 1.05)
            .put("unlitOpacity", 0.24)
            .put("windowNeighbors", if (isCompanion) 1 else 2)
            .put("decay", 1.0)
            .put("echo", if (isCompanion) 0.78 else 1.0)
            .put("fogOctaves", 3)
            .put("lineArt", true)
            .put("frontBokeh", true)
            .put("trails", cfg.lumiereTrailsEnabled)
            .put("hideTrails", !cfg.lumiereTrailsEnabled)
            .put("seamlessTransitions", true)
            .put("overlayFrame", !isCompanion && !spatialSplitDecor)
            .put("textOnly", false)
            .put("keywordColors", true)
            .put("themeIcons", true)
            .put("themeColorMix", if (isCompanion) 0.45 else cfg.lumiereColorMix.mixRatio.toDouble())
            .put("renderQuality", "balanced")

        val fumeTrackingMode = when (cfg.fumeTrackingMode) {
            FumeTrackingMode.SMOOTH -> "smooth"
            FumeTrackingMode.SNAP -> "stepped"
        }
        val fumeTuning = JSONObject()
            .put("hidePrintSymbols", spatialSplitDecor || !cfg.fumeShowPrintMarks)
            .put("disableGeometricBackground", false)
            .put("backgroundObjectOpacity", if (isCompanion) 0.34 else 0.48)
            .put("textHoldRatio", 0.5)
            .put("cameraTrackingMode", fumeTrackingMode)
            .put("cameraSpeed", 1.0)
            .put("glowIntensity", if (isCompanion) 1.0 else 1.15)
            .put("heroScale", if (isCompanion) 0.86 else 1.0)
            .put("render", JSONObject(renderGlobal.toString()))
            .put("handwriting", cfg.handwritingEnabled)

        val hanabiTuning = JSONObject()
            .put("colorMode", cfg.hanabiColorPreset.id)
            .put("sparkAmount", 1.0)
            .put("ornamentAmount", 1.0)
            .put("textMotion", 1.0)
            .put("blockOpacity", if (isCompanion) 0.90 else 1.0)
            .put("riseSpeed", 1.0)
            .put("spin", 1.0)
            .put("ambient", if (isCompanion) 0.65 else 0.85)
            .put("glow", 1.05)
            .put("bloom", if (isCompanion) 0.85 else 1.05)
            .put("chorusBloom", if (isCompanion) 1.0 else 1.35)
            .put("launches", true)
            .put("overlayFrame", !isCompanion && !spatialSplitDecor)
            .put("textOnly", false)
            .put("sky", 0.0)
            .put("collage", if (isCompanion) 0.0 else 1.0)
            .put("render", renderHanabi)
            .put("renderQuality", "balanced")

        val monetAudioStyle = when (cfg.monetAudioVis) {
            MonetAudioVisPreset.BARS -> "bar"
            MonetAudioVisPreset.LINE -> "line"
            MonetAudioVisPreset.OFF -> "bar"
        }
        val activeNoteText = if (cfg.showSongNoteOnMonet) {
            state.currentTrack?.id?.let { state.songNotes[it] }
                ?.let { rec ->
                    val tagsText = rec.tags.filter { it.isNotBlank() }.joinToString(" · ") { "#$it" }
                    listOf(rec.note.trim(), tagsText).filter { it.isNotBlank() }.joinToString("  ")
                }
                ?.takeIf { it.isNotBlank() }
                .orEmpty()
        } else {
            ""
        }
        val monetShowDesc = !isCompanion && cfg.monetDescriptionMode != MonetDescriptionMode.HIDDEN
        val monetDescVisibility = when {
            isCompanion || cfg.monetDescriptionMode == MonetDescriptionMode.HIDDEN -> "hidden"
            cfg.monetDescriptionMode == MonetDescriptionMode.ALWAYS -> "always"
            else -> "auto"
        }
        val monetTuning = JSONObject()
            .put("keywordColoringEnabled", true)
            .put("showDescription", monetShowDesc)
            .put("descriptionVisibility", monetDescVisibility)
            .put("showAudioVisualization", cfg.monetAudioVis != MonetAudioVisPreset.OFF)
            .put("audioStyle", monetAudioStyle)
            .put("fontScale", if (isCompanion) 0.92 else 1.05)
            .put("portraitSource", if (!isCompanion && !spatialSplitDecor && cfg.monetShowPortrait) "cover" else "none")
            .put("portraitOffsetX", 0)
            .put("portraitStyle", cfg.monetPortraitStyle.id)
            .put("showPortraitDragHanger", false)
            .put("portraitHangerVisibility", "hidden")
            .put("mirrorLayout", cfg.mirrorLayoutEnabled)
            .put("customDescription", activeNoteText)
            .put("render", JSONObject(renderGlobal.toString()))

        val nebbiaAppearArr = when (cfg.nebbiaAppear) {
            NebbiaAppearPreset.AUTO -> JSONArray().put("write").put("fade")
            NebbiaAppearPreset.BREATH -> JSONArray().put("breath").put("fade")
            NebbiaAppearPreset.FADE -> JSONArray().put("fade")
        }
        val nebbiaFadeArr = when (cfg.nebbiaFade) {
            NebbiaFadePreset.FOG -> JSONArray().put("fog")
            NebbiaFadePreset.WIPE -> JSONArray().put("fingers")
        }
        val nebbiaTuning = JSONObject()
            .put("render", JSONObject(renderGlobal.toString()))
            // Verbatim defaults from noLyricLines-BYn9Avci.js (ip/ap/op/sp/pp)
            .put("appear", nebbiaAppearArr)
            .put("fade", nebbiaFadeArr)
            .put(
                "layouts",
                JSONArray()
                    .put("ribbon")
                    .put("lines2")
                    .put("lines3")
                    .put("cross")
                    .put("pillar")
                    .put("header")
                    .put("badge")
                    .put("columns")
                    .put("orbit"),
            )
            .put(
                "scenery",
                JSONArray()
                    .put("spot")
                    .put("buildings")
                    .put("lights")
                    .put("cars")
                    .put("road"),
            )
            .put("behind", cfg.nebbiaScene.id)
            .put("glass", cfg.nebbiaScene.glassMode)
            .put("rain", "slant")
            .put("credits", true)
            .put("jitter", 0.6)
            .put("warp", 0.6)
            .put("mist", 0.75)
            .put("hold", 1.2)
            .put("refog", 4.0)
            .put("strokeWidth", 0.09)
            .put("writeSpeed", 1.0)
            .put("doodle", 0.3)
            .put("busSpeed", 1.0)
            .put("neon", 1.0)
            .put("spot", 0.5)
            .put("spotX", 0.8)
            .put("rainHit", 1.0)
            .put("rainBig", 1.0)
            .put("bump", 1.0)
            .put("jellies", 16)
            .put("jellySize", 1.0)
            .put("bubbles", 0.6)
            .put("dew", 1.0)
            .put("dewSize", 1.0)
            .put("dewGlint", 1.0)
            .put("snow", 1.0)
            .put("snowSize", 1.0)
            .put("snowMelt", 1.0)
            .put("snowGroundMelt", 1.0)
            .put("snowGroundLight", 0.55)

        fun defaultMachiView(): JSONObject = JSONObject()
            .put("azimuth", 0)
            .put("elevation", 0)
            .put("zoom", 1.0)
            .put("panX", 0)
            .put("panZ", 0)

        val machiTuning = JSONObject()
            .put("scene", cfg.machiScene.id)
            .put("timeOfDay", cfg.machiTimeOfDay.id)
            .put("weather", cfg.machiWeather.id)
            .put("camera", "default")
            .put(
                "views",
                JSONObject()
                    .put("konbini", defaultMachiView())
                    .put("station", defaultMachiView())
                    .put("kowloon", defaultMachiView()),
            )
            .put("motion", cfg.machiMotionEnabled)
            .put("motionSpeed", 0.85)
            .put("aperture", 8)
            .put("dof", 0.85)
            .put("dofRange", 1.0)
            .put("tiltShift", 0.25)
            .put("focus", "center")
            .put("focusOffset", 0)
            .put("simulatedBeat", true)
            .put(
                "quality",
                JSONObject()
                    .put("renderScale", "global")
                    .put("antialias", if (isEmulatorRuntime) "fxaa" else "global")
                    .put("shadows", "low")
                    .put("reflections", "low")
                    .put("glow", true)
                    .put("adaptive", true)
                    .put("revision", 2),
            )

        val sonnetTuning = JSONObject()
            .put("render", JSONObject(renderVectorCrisp.toString()))
            .put("cameraIntensity", 0.82)
            .put("typographyMotion", 0.96)
            .put("mgDensity", if (isCompanion) 0.72 else 1.0)
            .put("showOnlyText", false)
            .put("showGuide", cfg.sonnetShowGuide)
            .put("showBackgroundMg", true)
            .put("showFixedGeo", true)
            .put("showGiantDecorativeText", !isCompanion)
            .put("showBackgroundDecor", !isCompanion)
            .put("enableTransitions", cfg.filmPostProcessEnabled && !isCompanion)
            .put("outerFrameMode", if (isCompanion || spatialSplitDecor) "none" else "full")
            .put("textureResolution", hiTexRes)
            .put("postProcessEnabled", cfg.filmPostProcessEnabled && !isCompanion)
            .put("postProcessGrain", 0.16)
            .put("postProcessContrast", 0.18)
            .put("postProcessRgbShift", 0.12)
            .put("postProcessHalftone", 0.0)
            .put("postProcessVignette", 0.32)
            .put("postProcessLensDistortion", 0.0)
            .put("postProcessLensDispersion", 0.0)

        val temperaTuning = JSONObject()
            .put("render", JSONObject(renderVectorCrisp.toString()))
            .put("cameraIntensity", 1.0)
            .put("glyphMotion", 1.0)
            .put("wholeLineLyrics", cfg.temperaWholeLine)
            .put("glyphSettleStretch", 0.5)
            .put("depthOfField", 0.85)
            .put("depthPan", 0.9)
            .put("glyphDepth", 1.0)
            .put("colorMode", cfg.temperaColorMode.id)
            .put("textInversion", true)
            .put("layerImages", JSONArray())
            .put("layerImageDepth", "back")
            .put("layerImageFrequency", 0.6)
            .put("showBlocks", true)
            .put("showDecor", true)
            .put("showCornerMarks", !isCompanion && !spatialSplitDecor)
            .put("enableTransitions", true)
            .put("textureResolution", hiTexRes)
            .put("postProcessEnabled", cfg.filmPostProcessEnabled && !isCompanion)
            .put("postProcessTextureCompression", false)
            .put("postProcessGrain", 0.16)
            .put("postProcessContrast", 0.15)
            .put("postProcessRgbShift", 0.08)
            .put("postProcessVignette", 0.28)
            .put("postProcessLensDistortion", 0.0)

        val safeStageW = stageWidthDp.coerceAtLeast(320f).toDouble()
        val safeStageH = stageHeightDp.coerceAtLeast(240f).toDouble()
        val baseR = minOf(safeStageW, safeStageH) * 0.295
        // Both Plane 1 and Plane 2 are frustum-locked to the Plane 0 frame (rayScale = 1.0 on-axis).
        val xP1 = when {
            isCompanion && spatialSplitDecor -> baseR * 1.25
            !rightOutOfFrameAllowed && cfg.mirrorLayoutEnabled -> baseR * 1.25 + 16.0
            else -> baseR
        }
        // VisualizerPendolo mirrors wheelCenterX symmetrically via x = mirrorLayout ? W*(1 - wheelCenterX) : W*wheelCenterX.
        val splitPendoloWheelCenterX = (xP1 / safeStageW).coerceIn(0.10, if (isCompanion) 0.42 else 0.36)
        val splitPendoloArcRadius = 0.295

        val pendoloTuning = JSONObject()
            .put("render", JSONObject(renderGlobal.toString()))
            .put("arcRadius", if (spatialSplitDecor) splitPendoloArcRadius else 0.52)
            .put("arcAngleDeg", 96)
            .put("wheelCenterX", if (spatialSplitDecor) splitPendoloWheelCenterX else 0.0)
            .put("wheelCenterY", 0.5)
            .put("tickSnappiness", 1.1)
            .put("activeScale", 1.24)
            // In stereo split mode (`spatialSplitDecor = true`), disable Web gears completely ("none")
            // so Layer 1 (`+0.54z`) renders the full 360° unclipped out-of-frame horological astrolabe!
            .put("showGearDecor", if (spatialSplitDecor) "none" else if (isCompanion) "subtle" else "full")
            .put("showCenterGradient", !isCompanion && !spatialSplitDecor)
            .put("showCoverOnWatchFace", !isCompanion && !spatialSplitDecor)
            .put("enableLineGlow", true)
            .put("mirrorLayout", cfg.mirrorLayoutEnabled)
            .put("tiltDeg", 0)
            .put("tiltAxisDeg", 0)
            .put("parallaxDepth", 1.15)
            .put("hubView", cfg.pendoloHubView)
            .put("hubViewHeight", 1.4)
            .put("hubViewBack", 1.2)

        val claddaghTuning = JSONObject()
            .put("focusScaleRatio", if (spatialSplitDecor) 0.55 else 0.65)
            .put("radiusScale", if (spatialSplitDecor) 1.05 else if (isCompanion) 0.76 else 0.82)
            .put("ellipseTiltDeg", if (isCompanion) 0 else if (spatialSplitDecor) 20 else 45)
            .put("showAxisLine", !spatialSplitDecor && cfg.claddaghShowAxisLine)
            .put("letterSpacingOffset", if (spatialSplitDecor) 1.5 else 0.0)
            .put("positionX", 0)
            .put("positionY", 0)
            .put("showTranslation", cfg.showTranslation)
            .put("translationScale", 1.0)
            .put("translationLetterSpacingOffset", 0.0)

        val partitaTuning = JSONObject()
            .put("showGuideLines", cfg.partitaShowGuideLines)
            .put("useSemanticLayout", true)
            .put("staggerMin", 28)
            .put("staggerMax", 96)
            .put("avoidOverlap", true)
            .put("handwriting", cfg.handwritingEnabled)

        val cadenzaTuning = JSONObject()
            .put("fontScale", 1.12)
            .put("widthRatio", 0.72)
            .put("motionAmount", 1.0)
            .put("glowIntensity", 1.0)
            .put("beamIntensity", 0)
            .put("handwriting", cfg.handwritingEnabled)
            .put("render", JSONObject(renderGlobal.toString()))

        val tiltTuning = JSONObject()
            .put("splitProbability", 0.65)
            .put("tiltStyleProbability", 0.65)
            .put("colorScheme", cfg.tiltColorPreset.id)

        val metaphorTuning = JSONObject()
            .put("render", JSONObject(renderGlobal.toString()))
            .put("cutPace", 1.0)
            .put("cameraMotion", 1.0)
            .put("flow", 1.0)
            .put("blobs", if (isCompanion && transparent) 0.35 else 1.0)
            .put("halftone", 1.0)
            .put("grain", 0.85)
            .put("negative", cfg.metaphorNegative)
            .put("flip", cfg.metaphorFlipPaperInk)
            .put("keywordColors", true)
            .put("transitions", cfg.metaphorTransitionsEnabled)

        val tuneTuning = JSONObject()
            .put("scene", cfg.tuneScene.id)
            .put("character", cfg.tuneCharacter.id)
            .put("keywordColors", true)

        val classicTuning = JSONObject()
            .put("enableWordRotation", cfg.classicWordRotation)
            .put("breathingFloatMultiplier", 1.0)
            .put("useLegacyLayout", false)
            .put("wordSpacing", 0.7)
            .put("avoidOverlap", true)
            .put("handwriting", cfg.handwritingEnabled)

        val cappellaAvatarSource = when (cfg.cappellaAvatarSource) {
            CappellaAvatarSource.COVER -> "cover"
            CappellaAvatarSource.BUILTIN -> "builtin"
            CappellaAvatarSource.SOLID -> "color"
        }
        val cappellaTuning = JSONObject()
            .put("showEmoMessages", cfg.cappellaShowEmoji)
            .put("emojiPackSource", "builtin")
            .put("avatarSource", cappellaAvatarSource)

        root.put(
            "visualizerTunings",
            JSONObject()
                .put("lumiere", lumiereTuning)
                .put("fume", fumeTuning)
                .put("hanabi", hanabiTuning)
                .put("monet", monetTuning)
                .put("nebbia", nebbiaTuning)
                .put("machi", machiTuning)
                .put("sonnet", sonnetTuning)
                .put("tempera", temperaTuning)
                .put("pendolo", pendoloTuning)
                .put("claddagh", claddaghTuning)
                .put("partita", partitaTuning)
                .put("cadenza", cadenzaTuning)
                .put("tilt", tiltTuning)
                .put("metaphor", metaphorTuning)
                .put("tune", tuneTuning)
                .put("classic", classicTuning)
                .put("cappella", cappellaTuning),
        )

        if (cfg.showNowPlayingCard && !isCompanion && track != null) {
            root.put(
                "nowPlayingCard",
                JSONObject()
                    .put("mode", "auto")
                    .put("timeoutSec", 6)
                    .put("position", JSONObject().put("x", 24).put("y", 20)),
            )
        } else {
            root.put("nowPlayingCard", JSONObject.NULL)
        }

        // Hide plain-text bottom second lyric overlay (<VisualizerSubtitleOverlay>) across both Stage and Companion
        // while keeping inline secondary lyrics (translation/romanization) active inside monet/pendolo/still/cappella.
        val subtitleContentMode = when {
            cfg.showTranslation && cfg.showPhonetic -> "both"
            cfg.showTranslation -> "translation"
            cfg.showPhonetic -> "romanization"
            else -> "none"
        }
        val modeScaleMultiplier = when {
            !isCompanion && (modeId == "classic" || modeId == "tilt") -> 0.90f
            else -> 1.0f
        }
        root.put("lyricsFontScale", (cfg.lyricsFontScale * fontScaleBoost * modeScaleMultiplier).toDouble())
        root.put("subtitleFontScale", (cfg.lyricsFontScale * 0.95f).toDouble())
        root.put("visualizerOpacity", 1.0)
        root.put("subtitleOverlayOpacity", 0.0)
        root.put("subtitleOverlayBackground", false)
        root.put("subtitleUpcomingLyricsBlur", false)
        root.put("showHarmonySubtitle", cfg.showHarmonySubtitle)
        root.put("harmonySubtitleBackground", !transparent)
        root.put("staticMode", false)
        root.put("hideTranslationSubtitle", subtitleContentMode == "none")
        root.put("showSubtitleTranslation", cfg.showTranslation)
        root.put("subtitleContentMode", subtitleContentMode)
        root.put("subtitleOverlayLayout", "translation|only")
        root.put("seed", track?.id ?: "folia-spatial")
        root.put("language", "zh-CN")
        root.put("updatedAt", System.currentTimeMillis())
        return root.toString()
    }

    /**
     * Pre-compensates standalone XR audio/visual pipeline lag (Android NuPlayer + SpatialAudioHelper
     * + cross-process WebView SurfaceTexture -> PXR-HWUI stereo quad + word spring ramp).
     * Returns 0L when driven by an external PC stage clock or under pure-JVM unit tests.
     */
    fun defaultXrAudioVisualLeadMs(isExternalStageDriven: Boolean): Long {
        if (isExternalStageDriven) return 0L
        val fingerprint = android.os.Build.FINGERPRINT ?: return 0L
        if (fingerprint.isEmpty()) return 0L
        return if (isEmulatorRuntime) 160L else 400L
    }

    fun buildClockJson(
        state: PlayerUiState,
        telemetry: PlaybackTelemetry,
        xrLeadMs: Long = defaultXrAudioVisualLeadMs(state.isExternalStageDriven),
    ): String {
        val nowMs = System.currentTimeMillis()
        return buildClockJsonAtPosition(
            state = state,
            positionMs = telemetry.positionMs,
            durationMs = telemetry.durationMs,
            sentAtMs = nowMs,
            xrLeadMs = xrLeadMs,
        )
    }

    fun buildLiveClockJson(
        state: PlayerUiState = SpatialPlayerRepository.state.value,
        exactPositionMs: Long = SpatialPlayerRepository.sampleExactPlaybackPositionMs(),
        xrLeadMs: Long = defaultXrAudioVisualLeadMs(state.isExternalStageDriven),
    ): String {
        val nowMs = System.currentTimeMillis()
        val dur = state.durationMs.coerceAtLeast(
            SpatialPlayerRepository.telemetry.value.durationMs.coerceAtLeast(1000L),
        )
        return buildClockJsonAtPosition(
            state = state,
            positionMs = exactPositionMs,
            durationMs = dur,
            sentAtMs = nowMs,
            xrLeadMs = xrLeadMs,
        )
    }

    private fun buildClockJsonAtPosition(
        state: PlayerUiState,
        positionMs: Long,
        durationMs: Long,
        sentAtMs: Long,
        xrLeadMs: Long = defaultXrAudioVisualLeadMs(state.isExternalStageDriven),
    ): String {
        val effectivelyPlaying = state.isPlaying && !state.isAudioBuffering
        val safeDurMs = durationMs.coerceAtLeast(1000L)
        val appliedLeadMs = if (!state.isExternalStageDriven && (effectivelyPlaying || positionMs > 0L)) xrLeadMs else 0L
        val compensatedPosMs = (positionMs + appliedLeadMs).coerceIn(0L, safeDurMs)
        return JSONObject()
            .put("currentTime", compensatedPosMs / 1000.0)
            .put("duration", safeDurMs / 1000.0)
            .put("playerState", if (effectivelyPlaying) "PLAYING" else "PAUSED")
            .put("sentAtMs", sentAtMs)
            .put("playbackRate", state.playbackSpeed.toDouble())
            .put("lyricOffsetMs", state.visualConfig.lyricOffsetMs)
            .toString()
    }

    fun buildAudioJson(
        state: PlayerUiState,
        telemetry: PlaybackTelemetry = SpatialPlayerRepository.telemetry.value,
    ): String {
        // Use exact 0..255 Desktop Folia FFT scaling so LatentBackground / Lumiere / Hanabi react vividly
        val fft = telemetry.audioFft
        val specArr = JSONArray()
        if (fft.spectrum64.size == 64) {
            for (v in fft.spectrum64) specArr.put(v.coerceIn(0, 255))
        } else {
            val bins = telemetry.spectrum
            for (i in 0 until 64) {
                val idx = ((i / 64f) * bins.size).toInt().coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                val value = if (bins.isNotEmpty()) bins[idx] else 0.1f
                specArr.put((value * 255f).roundToInt().coerceIn(0, 255))
            }
        }

        return JSONObject()
            .put("audioPower", fft.audioPower255.toDouble().coerceIn(0.0, 255.0))
            .put(
                "bands",
                JSONObject()
                    .put("bass", fft.bass255.toDouble().coerceIn(0.0, 255.0))
                    .put("lowMid", fft.lowMid255.toDouble().coerceIn(0.0, 255.0))
                    .put("mid", fft.mid255.toDouble().coerceIn(0.0, 255.0))
                    .put("vocal", fft.vocal255.toDouble().coerceIn(0.0, 255.0))
                    .put("treble", fft.treble255.toDouble().coerceIn(0.0, 255.0)),
            )
            .put("spectrum", specArr)
            .put("sentAtMs", System.currentTimeMillis())
            .toString()
    }
}

private class FoliaNativeJsInterface(
    private val transparent: () -> Boolean,
    private val spatialSplitDecor: () -> Boolean,
    private val overrideModeId: () -> String?,
    private val coverPalette: () -> CoverFluidPalette?,
    private val isCompanion: () -> Boolean,
    private val fontScaleBoost: () -> Float,
    private val stageWidthDp: () -> Float,
    private val stageHeightDp: () -> Float,
    private val rightOutOfFrameAllowed: () -> Boolean,
) {
    @JavascriptInterface
    fun getInitialConfig(): String =
        FoliaWebPayloadBuilder.buildConfigJson(
            state = SpatialPlayerRepository.state.value,
            transparent = transparent(),
            overrideModeId = overrideModeId(),
            fontScaleBoost = fontScaleBoost(),
            spatialSplitDecor = spatialSplitDecor(),
            coverPalette = coverPalette(),
            isCompanion = isCompanion(),
            stageWidthDp = stageWidthDp(),
            stageHeightDp = stageHeightDp(),
            rightOutOfFrameAllowed = rightOutOfFrameAllowed(),
        )

    @JavascriptInterface
    fun getInitialClock(): String =
        FoliaWebPayloadBuilder.buildLiveClockJson(SpatialPlayerRepository.state.value)

    @JavascriptInterface
    fun getInitialAudio(): String =
        FoliaWebPayloadBuilder.buildAudioJson(SpatialPlayerRepository.state.value)

    @JavascriptInterface
    fun isEmulator(): Boolean = FoliaWebPayloadBuilder.isEmulatorRuntime

    @JavascriptInterface
    fun isCompanionWindow(): Boolean = isCompanion()

    @JavascriptInterface
    fun getTargetDpr(): Double = if (FoliaWebPayloadBuilder.isEmulatorRuntime) 1.0 else 2.0

    @JavascriptInterface
    fun getFoliumModsBootstrap(): String = SpatialPlayerRepository.buildFoliumModsBootstrapJson()

    @JavascriptInterface
    fun onFoliumRegistryChanged(json: String) {
        SpatialPlayerRepository.updateFoliumRegistrySnapshot(json)
    }
}

/**
 * Embeds the authentic folia-major (v0.8.4) PixiJS / Three.js / Canvas2D visualizer engine
 * served cleanly through Android WebViewAssetLoader and driven in real time by SpatialPlayerRepository.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FoliaWebCanvas(
    state: PlayerUiState,
    transparent: Boolean = false,
    spatialSplitDecor: Boolean = false,
    edgeFeatherMask: Boolean = false,
    overrideModeId: String? = null,
    coverPalette: CoverFluidPalette? = null,
    fontScaleBoost: Float = 1.0f,
    hostPaused: Boolean = false,
    prewarmInBackground: Boolean = false,
    isCompanion: Boolean = false,
    chromeVisible: Boolean = true,
    stageWidthDp: Float = 1272f,
    stageHeightDp: Float = 634f,
    rightOutOfFrameAllowed: Boolean = true,
    windowWidthDp: Float = 1380f,
    windowHeightDp: Float = 790f,
    stageStartDp: Float = 0f,
    stageTopDp: Float = 0f,
    stageEndDp: Float = 0f,
    stageBottomDp: Float = 0f,
    stageRevealAlpha: Float = 1f,
    frustumScale: Float = 1f,
    onStageTouchDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }
    val prewarmCompleted = remember { booleanArrayOf(false) }
    val canvasCreatedAtMs = remember { System.currentTimeMillis() }
    val lastPushedConfigSig = remember { arrayOf<String?>(null) }
    val lastPushedSurfaceSig = remember { arrayOf<String?>(null) }
    val lastPushedFrustumMillis = remember { intArrayOf(Int.MIN_VALUE) }
    val lastPushedRevealPct = remember { intArrayOf(Int.MIN_VALUE) }

    val latestTransparent by rememberUpdatedState(transparent)
    val latestSpatialSplit by rememberUpdatedState(spatialSplitDecor)
    val latestOverrideMode by rememberUpdatedState(overrideModeId)
    val latestEdgeFeather by rememberUpdatedState(edgeFeatherMask)
    val latestCoverPalette by rememberUpdatedState(coverPalette)
    val latestHostPaused by rememberUpdatedState(hostPaused)
    val latestIsCompanion by rememberUpdatedState(isCompanion)
    val latestChromeVisible by rememberUpdatedState(chromeVisible)
    val latestFontScaleBoost by rememberUpdatedState(fontScaleBoost)
    val latestStageWidthDp by rememberUpdatedState(stageWidthDp)
    val latestStageHeightDp by rememberUpdatedState(stageHeightDp)
    val latestRightOutOfFrameAllowed by rememberUpdatedState(rightOutOfFrameAllowed)
    val latestWindowWidthDp by rememberUpdatedState(windowWidthDp)
    val latestWindowHeightDp by rememberUpdatedState(windowHeightDp)
    val latestStageStartDp by rememberUpdatedState(stageStartDp)
    val latestStageTopDp by rememberUpdatedState(stageTopDp)
    val latestStageEndDp by rememberUpdatedState(stageEndDp)
    val latestStageBottomDp by rememberUpdatedState(stageBottomDp)
    val latestStageRevealAlpha by rememberUpdatedState(stageRevealAlpha)
    val latestFrustumScale by rememberUpdatedState(frustumScale)
    val latestOnStageTouchDown by rememberUpdatedState(onStageTouchDown)
    val clockSyncEpoch by SpatialPlayerRepository.clockSyncEpoch.collectAsState()
    val activeModeId = overrideModeId ?: state.visualConfig.visualizerMode.id
    val effectiveActiveModVizId = if (state.visualModsEnabled) state.activeModVisualizerId?.trim()?.takeIf { it.isNotEmpty() } else null
    val isNightLockedMode = activeModeId == "lumiere" || activeModeId == "hanabi"
    val effectiveDaylight = !isCompanion && !isNightLockedMode && state.visualConfig.resolveStageDaylight()
    val daylightBgHex = state.visualConfig.palette.lightWebBgHex
    val monetDescAlways = !isCompanion && state.visualConfig.monetDescriptionMode == MonetDescriptionMode.ALWAYS
    val frustumScaleMillis = (frustumScale.coerceIn(0.85f, 1.0f) * 1000f).roundToInt()
    val stageRevealPct = (stageRevealAlpha.coerceIn(0f, 1f) * 100f).roundToInt()
    val surfaceStyleSignature = "$transparent|$edgeFeatherMask|$isCompanion|$chromeVisible|$activeModeId|$effectiveActiveModVizId|$effectiveDaylight|$daylightBgHex|${state.visualConfig.monetShowPortrait}|$monetDescAlways|${state.visualConfig.animationIntensity.id}|$spatialSplitDecor|${state.visualConfig.zDepthDp.roundToInt()}|${stageWidthDp.roundToInt()}x${stageHeightDp.roundToInt()}|${windowWidthDp.roundToInt()}x${windowHeightDp.roundToInt()}|${stageStartDp.roundToInt()},${stageTopDp.roundToInt()},${stageEndDp.roundToInt()},${stageBottomDp.roundToInt()}|$rightOutOfFrameAllowed"

    fun buildSurfaceOptsJsonNow(
        curTransparent: Boolean,
        curEdgeFeather: Boolean,
        curIsCompanion: Boolean,
        curChromeVisible: Boolean,
        curModeId: String,
        curActiveModVizId: String?,
        curSpatialSplit: Boolean,
        curZDepthDp: Float,
        curStageWidthDp: Float,
        curStageHeightDp: Float,
        curWindowWidthDp: Float,
        curWindowHeightDp: Float,
        curStageStartDp: Float,
        curStageTopDp: Float,
        curStageEndDp: Float,
        curStageBottomDp: Float,
        curDaylight: Boolean,
        curDaylightBgHex: String,
        curMonetShowPortrait: Boolean,
        curAnimIntensity: String,
        curMonetDescAlways: Boolean,
    ): String {
        val useInsets = !curIsCompanion && (curStageStartDp > 0f || curStageTopDp > 0f || curStageEndDp > 0f || curStageBottomDp > 0f)
        val stageSig = "${curStageStartDp.roundToInt()},${curStageTopDp.roundToInt()},${curStageEndDp.roundToInt()},${curStageBottomDp.roundToInt()}"
        val fixesCss = buildSpatialFixesCss(
            transparent = curTransparent,
            isCompanion = curIsCompanion,
            chromeVisible = curChromeVisible,
            modeId = curModeId,
            spatialSplitDecor = curSpatialSplit,
            zDepthDp = curZDepthDp,
            stageWidthDp = curStageWidthDp,
            stageHeightDp = curStageHeightDp,
            windowWidthDp = curWindowWidthDp,
            windowHeightDp = curWindowHeightDp,
            stageStartDp = curStageStartDp,
            stageTopDp = curStageTopDp,
            stageEndDp = curStageEndDp,
            stageBottomDp = curStageBottomDp,
            isDaylight = curDaylight,
            daylightBgHex = curDaylightBgHex,
            monetShowPortrait = curMonetShowPortrait,
            animationIntensity = curAnimIntensity,
            monetDescriptionAlways = curMonetDescAlways,
        )
        return JSONObject()
            .put("transparent", curTransparent)
            .put("edgeFeatherMask", curEdgeFeather)
            .put("useRootInsets", useInsets)
            .put("fallbackBgHex", if (curDaylight) curDaylightBgHex else "#09090b")
            .put("fixesCss", fixesCss)
            .put("stageSig", stageSig)
            .put("activeModVisualizerId", curActiveModVizId ?: JSONObject.NULL)
            .toString()
    }

    suspend fun pushFullSnapshotAsync(wv: WebView) {
        val cur = SpatialPlayerRepository.state.value
        val tel = SpatialPlayerRepository.telemetry.value
        val curModeId = latestOverrideMode ?: cur.visualConfig.visualizerMode.id
        val curActiveModId = if (cur.visualModsEnabled) cur.activeModVisualizerId?.trim()?.takeIf { it.isNotEmpty() } else null
        val curDaylight = !latestIsCompanion && curModeId != "lumiere" && curModeId != "hanabi" && cur.visualConfig.resolveStageDaylight()
        val curDaylightBgHex = cur.visualConfig.palette.lightWebBgHex
        val curFrustumMillis = (latestFrustumScale.coerceIn(0.85f, 1.0f) * 1000f).roundToInt()
        val curRevealPct = (latestStageRevealAlpha.coerceIn(0f, 1f) * 100f).roundToInt()
        val (cfg, surfaceOpts) = withContext(Dispatchers.Default) {
            val builtCfg = FoliaWebPayloadBuilder.buildConfigJson(
                state = cur,
                transparent = latestTransparent,
                overrideModeId = latestOverrideMode,
                fontScaleBoost = latestFontScaleBoost,
                spatialSplitDecor = latestSpatialSplit,
                coverPalette = latestCoverPalette,
                isCompanion = latestIsCompanion,
                stageWidthDp = latestStageWidthDp,
                stageHeightDp = latestStageHeightDp,
                rightOutOfFrameAllowed = latestRightOutOfFrameAllowed,
            )
            val builtSurf = buildSurfaceOptsJsonNow(
                curTransparent = latestTransparent,
                curEdgeFeather = latestEdgeFeather,
                curIsCompanion = latestIsCompanion,
                curChromeVisible = latestChromeVisible,
                curModeId = curModeId,
                curActiveModVizId = curActiveModId,
                curSpatialSplit = latestSpatialSplit,
                curZDepthDp = cur.visualConfig.zDepthDp,
                curStageWidthDp = latestStageWidthDp,
                curStageHeightDp = latestStageHeightDp,
                curWindowWidthDp = latestWindowWidthDp,
                curWindowHeightDp = latestWindowHeightDp,
                curStageStartDp = latestStageStartDp,
                curStageTopDp = latestStageTopDp,
                curStageEndDp = latestStageEndDp,
                curStageBottomDp = latestStageBottomDp,
                curDaylight = curDaylight,
                curDaylightBgHex = curDaylightBgHex,
                curMonetShowPortrait = cur.visualConfig.monetShowPortrait,
                curAnimIntensity = cur.visualConfig.animationIntensity.id,
                curMonetDescAlways = !latestIsCompanion && cur.visualConfig.monetDescriptionMode == MonetDescriptionMode.ALWAYS,
            )
            builtCfg to builtSurf
        }
        val clk = FoliaWebPayloadBuilder.buildLiveClockJson(cur)
        val aud = FoliaWebPayloadBuilder.buildAudioJson(cur, tel)
        val scaleStr = "%.4f".format(java.util.Locale.US, curFrustumMillis / 1000f)
        val alphaStr = "%.3f".format(java.util.Locale.US, curRevealPct / 100f)
        lastPushedFrustumMillis[0] = curFrustumMillis
        lastPushedRevealPct[0] = curRevealPct
        wv.evaluateJavascript(
            "document.documentElement.style.setProperty('--folia-frustum-scale','$scaleStr');" +
                "document.documentElement.style.setProperty('--folia-stage-reveal','$alphaStr');" +
                "window.__foliaPushConfig && window.__foliaPushConfig(${JSONObject.quote(cfg)},${JSONObject.quote(surfaceOpts)});" +
                "window.__foliaPushClock && window.__foliaPushClock(${JSONObject.quote(clk)});" +
                "window.__foliaPushAudio && window.__foliaPushAudio(${JSONObject.quote(aud)});",
            null,
        )
    }

    // Pause / hide the underlying WebView render functor when the host window is parked or Explore wall is active,
    // with optional startup-deferred invisible background pre-warming so first entry into Lyric Stage has zero cold-load wait.
    LaunchedEffect(webViewRef, hostPaused, prewarmInBackground, pageReady) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!hostPaused) {
            wv.visibility = View.VISIBLE
            wv.onResume()
            if (pageReady) {
                prewarmCompleted[0] = true
            }
        } else if (prewarmInBackground && !prewarmCompleted[0]) {
            val remainingStartupGraceMs = (3800L - (System.currentTimeMillis() - canvasCreatedAtMs)).coerceAtLeast(0L)
            if (!pageReady) {
                if (remainingStartupGraceMs > 0L) {
                    wv.visibility = View.GONE
                    wv.onPause()
                    delay(remainingStartupGraceMs)
                }
                if (!pageReady) {
                    wv.visibility = View.INVISIBLE
                    wv.onResume()
                }
            } else {
                if (remainingStartupGraceMs > 0L) {
                    wv.visibility = View.GONE
                    wv.onPause()
                    delay(remainingStartupGraceMs)
                }
                wv.visibility = View.INVISIBLE
                wv.onResume()
                pushFullSnapshotAsync(wv)
                delay(450L)
                prewarmCompleted[0] = true
                wv.visibility = View.GONE
                wv.onPause()
            }
        } else {
            wv.visibility = View.GONE
            wv.onPause()
        }
    }

    // Lightweight 1-line CSS custom property update for frustumScale (zero stylesheet rebuilds during depth animation)
    LaunchedEffect(webViewRef, pageReady, hostPaused, frustumScaleMillis) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        if (lastPushedFrustumMillis[0] == frustumScaleMillis) return@LaunchedEffect
        lastPushedFrustumMillis[0] = frustumScaleMillis
        val scaleStr = "%.4f".format(java.util.Locale.US, frustumScaleMillis / 1000f)
        wv.evaluateJavascript(
            "document.documentElement.style.setProperty('--folia-frustum-scale','$scaleStr');",
            null,
        )
    }

    // Lightweight 1-line CSS custom property update for stageRevealAlpha
    LaunchedEffect(webViewRef, pageReady, hostPaused, stageRevealPct) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        if (lastPushedRevealPct[0] == stageRevealPct) return@LaunchedEffect
        lastPushedRevealPct[0] = stageRevealPct
        val alphaStr = "%.3f".format(java.util.Locale.US, stageRevealPct / 100f)
        wv.evaluateJavascript(
            "document.documentElement.style.setProperty('--folia-stage-reveal','$alphaStr');",
            null,
        )
    }

    val coverPaletteSig = remember(coverPalette, state.visualConfig.useCoverThemeColors) {
        if (!state.visualConfig.useCoverThemeColors || coverPalette == null) {
            "preset"
        } else {
            "${FoliaWebPayloadBuilder.colorToWebHex(coverPalette.deepBase)}_${FoliaWebPayloadBuilder.colorToWebHex(coverPalette.secondary)}_${FoliaWebPayloadBuilder.colorToWebHex(coverPalette.accent)}"
        }
    }

    // Push config whenever track, lyrics, pure-music flag, visualizer mode, soul tunings, background, palette, or subtitle flags change
    val vc = state.visualConfig
    val configSignature = remember(
        state.isExternalStageDriven,
        state.currentTrack?.id,
        state.currentTrack?.title,
        state.currentTrack?.artist,
        state.currentTrack?.coverUrl,
        state.isPureMusicTrack,
        state.parsedLyrics,
        vc.chromeThemeMode,
        vc.stageFollowsChromeTheme,
        vc.visualizerMode,
        vc.backgroundMode,
        vc.latentDisplayMode,
        vc.nomandEffectMode.id,
        vc.nomandOriginalColors,
        vc.soraBlank,
        vc.backgroundVibrancy,
        vc.palette,
        vc.lyricFontStyle,
        vc.animationIntensity,
        vc.useCoverThemeColors,
        coverPaletteSig,
        state.aiThemeActiveForCurrentTrack,
        state.activeSongAiTheme,
        vc.showTranslation,
        vc.showPhonetic,
        vc.showHarmonySubtitle,
        vc.showNowPlayingCard,
        vc.filterLyricCredits,
        vc.blurInactiveLines,
        vc.lyricsFontScale,
        vc.handwritingEnabled,
        vc.mirrorLayoutEnabled,
        vc.pendoloHubView,
        vc.filmPostProcessEnabled,
        vc.metaphorNegative,
        vc.metaphorFlipPaperInk,
        vc.metaphorTransitionsEnabled,
        vc.machiScene,
        vc.machiTimeOfDay,
        vc.machiWeather,
        vc.machiMotionEnabled,
        vc.nebbiaScene,
        vc.nebbiaAppear,
        vc.nebbiaFade,
        vc.tuneScene,
        vc.tuneCharacter,
        vc.tiltColorPreset,
        vc.hanabiColorPreset,
        vc.lumiereTrailsEnabled,
        vc.lumiereColorMix,
        vc.cappellaAvatarSource,
        vc.cappellaShowEmoji,
        vc.temperaColorMode,
        vc.temperaWholeLine,
        vc.fumeTrackingMode,
        vc.fumeShowPrintMarks,
        vc.claddaghShowAxisLine,
        vc.classicWordRotation,
        vc.partitaShowGuideLines,
        vc.sonnetShowGuide,
        vc.monetPortraitStyle,
        vc.monetShowPortrait,
        vc.monetAudioVis,
        vc.monetDescriptionMode,
        vc.showSongNoteOnMonet,
        state.songNotes,
        vc.zDepthDp,
        effectiveActiveModVizId,
        transparent,
        spatialSplitDecor,
        edgeFeatherMask,
        overrideModeId,
        fontScaleBoost,
        isCompanion,
        stageWidthDp,
        stageHeightDp,
        rightOutOfFrameAllowed,
    ) {
        buildString(320) {
            append(state.isExternalStageDriven).append('|')
            append(state.currentTrack?.id).append('|')
            append(state.currentTrack?.title).append('|')
            append(state.currentTrack?.artist).append('|')
            append(state.currentTrack?.coverUrl).append('|')
            append(state.isPureMusicTrack).append('|')
            append(state.parsedLyrics.size).append(':').append(state.parsedLyrics.hashCode()).append('|')
            append(vc.chromeThemeMode.id).append(':').append(vc.stageFollowsChromeTheme).append('|')
            append(overrideModeId ?: vc.visualizerMode.id).append('|')
            append(effectiveActiveModVizId).append('|')
            append(vc.backgroundMode.id).append('|')
            append(vc.latentDisplayMode.id).append('|')
            append(vc.nomandEffectMode.id).append(':').append(vc.nomandOriginalColors).append('|')
            append(vc.soraBlank).append('|')
            append(vc.backgroundVibrancy).append('|')
            append(vc.palette.name).append('|')
            append(vc.lyricFontStyle.id).append(':').append(vc.animationIntensity.id).append('|')
            append(coverPaletteSig).append('|')
            append(state.aiThemeActiveForCurrentTrack).append(':').append(state.activeSongAiTheme?.generatedAtMs ?: 0L).append(':').append(state.activeSongAiTheme?.hashCode() ?: 0).append('|')
            append(vc.showTranslation).append('|')
            append(vc.showPhonetic).append('|')
            append(vc.showHarmonySubtitle).append('|')
            append(vc.showNowPlayingCard).append('|')
            append(vc.filterLyricCredits).append('|')
            append(vc.blurInactiveLines).append('|')
            append(vc.lyricsFontScale).append(':').append(fontScaleBoost).append('|')
            append(vc.handwritingEnabled).append('|')
            append(vc.mirrorLayoutEnabled).append('|')
            append(vc.pendoloHubView).append('|')
            append(vc.filmPostProcessEnabled).append('|')
            append(vc.metaphorNegative).append(':').append(vc.metaphorFlipPaperInk).append(':').append(vc.metaphorTransitionsEnabled).append('|')
            append(vc.machiScene.id).append(':').append(vc.machiTimeOfDay.id).append(':').append(vc.machiWeather.id).append(':').append(vc.machiMotionEnabled).append('|')
            append(vc.nebbiaScene.id).append(':').append(vc.nebbiaAppear.id).append(':').append(vc.nebbiaFade.id).append('|')
            append(vc.tuneScene.id).append(':').append(vc.tuneCharacter.id).append('|')
            append(vc.tiltColorPreset.id).append('|')
            append(vc.hanabiColorPreset.id).append('|')
            append(vc.lumiereTrailsEnabled).append(':').append(vc.lumiereColorMix.id).append('|')
            append(vc.cappellaAvatarSource.id).append(':').append(vc.cappellaShowEmoji).append('|')
            append(vc.temperaColorMode.id).append(':').append(vc.temperaWholeLine).append('|')
            append(vc.fumeTrackingMode.id).append(':').append(vc.fumeShowPrintMarks).append('|')
            append(vc.claddaghShowAxisLine).append(':').append(vc.classicWordRotation).append(':').append(vc.partitaShowGuideLines).append(':').append(vc.sonnetShowGuide).append('|')
            append(vc.monetPortraitStyle.id).append(':').append(vc.monetShowPortrait).append(':').append(vc.monetAudioVis.id).append(':').append(vc.monetDescriptionMode.id).append(':').append(vc.showSongNoteOnMonet).append(':').append(state.songNotes[state.currentTrack?.id]?.updatedAtMs ?: 0L).append('|')
            append(vc.zDepthDp.roundToInt()).append('|')
            append(transparent).append('|')
            append(spatialSplitDecor).append('|')
            append(edgeFeatherMask).append('|')
            append(isCompanion).append('|')
            append(stageWidthDp.roundToInt()).append('x').append(stageHeightDp.roundToInt()).append('|').append(rightOutOfFrameAllowed)
        }
    }

    // Deduplicated single-channel config + surface CSS push; builds JSON off the main UI thread on Dispatchers.Default.
    // Surface background/CSS updates are bundled with `__foliaPushConfig` so `folia-spatial-bridge.js` applies them at
    // the opacity:0 transition trough (never flashing black at t=0).
    LaunchedEffect(webViewRef, pageReady, configSignature, surfaceStyleSignature, hostPaused) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        val configChanged = lastPushedConfigSig[0] != configSignature
        val surfaceChanged = lastPushedSurfaceSig[0] != surfaceStyleSignature
        if (!configChanged && !surfaceChanged) return@LaunchedEffect

        if (configChanged) {
            val (json, surfaceOpts) = withContext(Dispatchers.Default) {
                val cfgJson = FoliaWebPayloadBuilder.buildConfigJson(
                    state = state,
                    transparent = transparent,
                    overrideModeId = overrideModeId,
                    fontScaleBoost = fontScaleBoost,
                    spatialSplitDecor = spatialSplitDecor,
                    coverPalette = coverPalette,
                    isCompanion = isCompanion,
                    stageWidthDp = stageWidthDp,
                    stageHeightDp = stageHeightDp,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                )
                val surfJson = if (surfaceChanged) {
                    buildSurfaceOptsJsonNow(
                        curTransparent = transparent,
                        curEdgeFeather = edgeFeatherMask,
                        curIsCompanion = isCompanion,
                        curChromeVisible = chromeVisible,
                        curModeId = activeModeId,
                        curActiveModVizId = effectiveActiveModVizId,
                        curSpatialSplit = spatialSplitDecor,
                        curZDepthDp = state.visualConfig.zDepthDp,
                        curStageWidthDp = stageWidthDp,
                        curStageHeightDp = stageHeightDp,
                        curWindowWidthDp = windowWidthDp,
                        curWindowHeightDp = windowHeightDp,
                        curStageStartDp = stageStartDp,
                        curStageTopDp = stageTopDp,
                        curStageEndDp = stageEndDp,
                        curStageBottomDp = stageBottomDp,
                        curDaylight = effectiveDaylight,
                        curDaylightBgHex = daylightBgHex,
                        curMonetShowPortrait = state.visualConfig.monetShowPortrait,
                        curAnimIntensity = state.visualConfig.animationIntensity.id,
                        curMonetDescAlways = monetDescAlways,
                    )
                } else {
                    null
                }
                cfgJson to surfJson
            }
            lastPushedConfigSig[0] = configSignature
            if (surfaceChanged) lastPushedSurfaceSig[0] = surfaceStyleSignature
            val jsCall = if (surfaceOpts != null) {
                "window.__foliaPushConfig && window.__foliaPushConfig(${JSONObject.quote(json)},${JSONObject.quote(surfaceOpts)});"
            } else {
                "window.__foliaPushConfig && window.__foliaPushConfig(${JSONObject.quote(json)});"
            }
            wv.evaluateJavascript(jsCall, null)
        } else {
            val surfaceOpts = withContext(Dispatchers.Default) {
                buildSurfaceOptsJsonNow(
                    curTransparent = transparent,
                    curEdgeFeather = edgeFeatherMask,
                    curIsCompanion = isCompanion,
                    curChromeVisible = chromeVisible,
                    curModeId = activeModeId,
                    curActiveModVizId = effectiveActiveModVizId,
                    curSpatialSplit = spatialSplitDecor,
                    curZDepthDp = state.visualConfig.zDepthDp,
                    curStageWidthDp = stageWidthDp,
                    curStageHeightDp = stageHeightDp,
                    curWindowWidthDp = windowWidthDp,
                    curWindowHeightDp = windowHeightDp,
                    curStageStartDp = stageStartDp,
                    curStageTopDp = stageTopDp,
                    curStageEndDp = stageEndDp,
                    curStageBottomDp = stageBottomDp,
                    curDaylight = effectiveDaylight,
                    curDaylightBgHex = daylightBgHex,
                    curMonetShowPortrait = state.visualConfig.monetShowPortrait,
                    curAnimIntensity = state.visualConfig.animationIntensity.id,
                    curMonetDescAlways = monetDescAlways,
                )
            }
            lastPushedSurfaceSig[0] = surfaceStyleSignature
            wv.evaluateJavascript(
                "window.__foliaApplySurfaceOpts && window.__foliaApplySurfaceOpts(${JSONObject.quote(surfaceOpts)});",
                null,
            )
        }
    }

    // Push clock sync immediately on transport/buffering/offset/seek changes and check drift at ~5.5 Hz
    LaunchedEffect(
        webViewRef,
        pageReady,
        state.isPlaying,
        state.isAudioBuffering,
        state.currentTrack?.id,
        state.playbackSpeed,
        state.visualConfig.lyricOffsetMs,
        clockSyncEpoch,
        hostPaused,
    ) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        while (true) {
            val cur = SpatialPlayerRepository.state.value
            val clk = FoliaWebPayloadBuilder.buildLiveClockJson(cur)
            wv.evaluateJavascript("window.__foliaPushClock && window.__foliaPushClock(${JSONObject.quote(clk)});", null)
            delay(180L)
        }
    }

    // Push live FFT audio envelope (~15 Hz playing, 4 Hz paused/buffering) to keep WebView GPU frame pacing smooth.
    LaunchedEffect(webViewRef, pageReady, hostPaused) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        var pushedIdle = false
        while (true) {
            val cur = SpatialPlayerRepository.state.value
            val active = cur.isPlaying && !cur.isAudioBuffering
            if (active || !pushedIdle) {
                val aud = FoliaWebPayloadBuilder.buildAudioJson(cur)
                wv.evaluateJavascript("window.__foliaPushAudio && window.__foliaPushAudio(${JSONObject.quote(aud)});", null)
                pushedIdle = !active
            }
            delay(if (active) 64L else 240L)
        }
    }

    // Sync Tier 2 pure-frontend Folium visual mods (visualizers, backgrounds, stageLayers, params)
    LaunchedEffect(
        webViewRef,
        pageReady,
        hostPaused,
        state.visualModsEnabled,
        state.installedVisualMods,
        state.activeModVisualizerId,
        state.activeModBackgroundId,
        state.foliumModParams,
    ) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        val bootstrapJson = SpatialPlayerRepository.buildFoliumModsBootstrapJson()
        wv.evaluateJavascript(
            "window.__foliumSyncMods && window.__foliumSyncMods(${JSONObject.quote(bootstrapJson)});",
            null,
        )
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val assetLoader = WebViewAssetLoader.Builder()
                .setDomain(FOLIA_ASSET_HOST)
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .addPathHandler(
                    "/covers/",
                    WebViewAssetLoader.InternalStoragePathHandler(context, DemoCoverArtGenerator.ensureCoversDir(context)),
                )
                .build()

            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                // Omit redundant LAYER_TYPE_HARDWARE FBO (~11.2MB) because Chromium WebView uses its native functor.
                // Keep outer Android WebView surface permanently TRANSPARENT so `#root` CSS handles opaque/transparent
                // backgrounds smoothly at the opacity:0 transition trough without ever flashing black at t=0.
                setBackgroundColor(AndroidColor.TRANSPARENT)
                visibility = if (hostPaused) View.GONE else View.VISIBLE
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false

                setOnTouchListener { _, event ->
                    if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                        com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus.markMainWindowActive()
                        com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus.clearChromeOverrideOnTouch()
                        latestOnStageTouchDown?.invoke()
                    }
                    false
                }

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = true
                    mediaPlaybackRequiresUserGesture = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                addJavascriptInterface(
                    FoliaNativeJsInterface(
                        transparent = { latestTransparent },
                        spatialSplitDecor = { latestSpatialSplit },
                        overrideModeId = { latestOverrideMode },
                        coverPalette = { latestCoverPalette },
                        isCompanion = { latestIsCompanion },
                        fontScaleBoost = { latestFontScaleBoost },
                        stageWidthDp = { latestStageWidthDp },
                        stageHeightDp = { latestStageHeightDp },
                        rightOutOfFrameAllowed = { latestRightOutOfFrameAllowed },
                    ),
                    "FoliaSpatialNative",
                )

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                        val msg = "[${consoleMessage.messageLevel()}] ${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                        when (consoleMessage.messageLevel()) {
                            ConsoleMessage.MessageLevel.ERROR -> Log.e(TAG, msg)
                            ConsoleMessage.MessageLevel.WARNING -> Log.w(TAG, msg)
                            else -> Log.d(TAG, msg)
                        }
                        return true
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse? {
                        val reqUrl = request.url
                        if (reqUrl.host.equals(FOLIA_ASSET_HOST, ignoreCase = true) &&
                            reqUrl.path?.startsWith("/folium-mods/") == true
                        ) {
                            val rel = reqUrl.path?.removePrefix("/folium-mods/").orEmpty().trimStart('/')
                            if (rel.isNotEmpty() && !rel.contains("..") && !rel.contains('\\')) {
                                val modsRoot = FoliumVisualModStore.ensureModsDir(context)
                                val targetFile = java.io.File(modsRoot, rel)
                                val rootCanon = modsRoot.canonicalPath + java.io.File.separator
                                if (targetFile.canonicalPath.startsWith(rootCanon) && targetFile.exists() && targetFile.isFile) {
                                    val lower = targetFile.name.lowercase()
                                    val mime = when {
                                        lower.endsWith(".mjs") || lower.endsWith(".js") -> "application/javascript"
                                        lower.endsWith(".css") -> "text/css"
                                        lower.endsWith(".json") -> "application/json"
                                        lower.endsWith(".svg") -> "image/svg+xml"
                                        lower.endsWith(".png") -> "image/png"
                                        lower.endsWith(".webp") -> "image/webp"
                                        lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
                                        lower.endsWith(".gif") -> "image/gif"
                                        lower.endsWith(".avif") -> "image/avif"
                                        lower.endsWith(".woff2") -> "font/woff2"
                                        lower.endsWith(".woff") -> "font/woff"
                                        lower.endsWith(".ttf") -> "font/ttf"
                                        lower.endsWith(".otf") -> "font/otf"
                                        lower.endsWith(".wasm") -> "application/wasm"
                                        lower.endsWith(".glsl") || lower.endsWith(".vert") || lower.endsWith(".frag") || lower.endsWith(".txt") -> "text/plain"
                                        lower.endsWith(".mp3") -> "audio/mpeg"
                                        lower.endsWith(".wav") -> "audio/wav"
                                        lower.endsWith(".ogg") -> "audio/ogg"
                                        else -> "application/octet-stream"
                                    }
                                    return WebResourceResponse(
                                        mime,
                                        "UTF-8",
                                        200,
                                        "OK",
                                        mapOf(
                                            "Access-Control-Allow-Origin" to "*",
                                            "Cache-Control" to "no-store",
                                        ),
                                        java.io.FileInputStream(targetFile),
                                    )
                                }
                            }
                            return WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                404,
                                "Not Found",
                                mapOf("Access-Control-Allow-Origin" to "*"),
                                ByteArrayInputStream(ByteArray(0)),
                            )
                        }
                        if (reqUrl.host.equals(FOLIA_ASSET_HOST, ignoreCase = true) &&
                            reqUrl.path == "/proxy-cover"
                        ) {
                            val target = reqUrl.getQueryParameter("u")
                            val bytes = if (!target.isNullOrBlank()) {
                                SpatialCoverCache.loadRawBytesBlocking(context, target)
                            } else {
                                null
                            }
                            if (bytes != null && bytes.isNotEmpty()) {
                                val mime = when {
                                    bytes.size > 4 &&
                                        bytes[0] == 0x89.toByte() &&
                                        bytes[1] == 0x50.toByte() -> "image/png"
                                    bytes.size > 12 &&
                                        bytes[8] == 0x57.toByte() &&
                                        bytes[9] == 0x45.toByte() -> "image/webp"
                                    else -> "image/jpeg"
                                }
                                return WebResourceResponse(
                                    mime,
                                    null,
                                    200,
                                    "OK",
                                    mapOf(
                                        "Access-Control-Allow-Origin" to "*",
                                        "Cache-Control" to "public, max-age=86400",
                                    ),
                                    ByteArrayInputStream(bytes),
                                )
                            }
                        }
                        return assetLoader.shouldInterceptRequest(reqUrl)
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        super.onPageFinished(view, url)
                        lastPushedConfigSig[0] = null
                        lastPushedSurfaceSig[0] = null
                        lastPushedFrustumMillis[0] = Int.MIN_VALUE
                        lastPushedRevealPct[0] = Int.MIN_VALUE
                        pageReady = true
                        if (!latestHostPaused) {
                            prewarmCompleted[0] = true
                        }
                    }
                }

                loadUrl(FOLIA_OBS_URL)
                webViewRef = this
            }
        },
        update = { /* Surface CSS & frustumScale are driven via deduplicated LaunchedEffects */ },
    )

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
            pageReady = false
        }
    }
}

internal fun buildSpatialFixesCss(
    transparent: Boolean,
    isCompanion: Boolean,
    chromeVisible: Boolean,
    modeId: String = "",
    spatialSplitDecor: Boolean = false,
    zDepthDp: Float = 0f,
    stageWidthDp: Float = 1272f,
    stageHeightDp: Float = 634f,
    windowWidthDp: Float = 1380f,
    windowHeightDp: Float = 790f,
    stageStartDp: Float = 0f,
    stageTopDp: Float = 0f,
    stageEndDp: Float = 0f,
    stageBottomDp: Float = 0f,
    stageRevealAlpha: Float = 1f,
    frustumScale: Float = 1f,
    isDaylight: Boolean = false,
    daylightBgHex: String = "#f5f5f4",
    monetShowPortrait: Boolean = true,
    animationIntensity: String = "normal",
    monetDescriptionAlways: Boolean = false,
): String {
    val sb = StringBuilder()
    val effectiveDaylightCss = !isCompanion && isDaylight && modeId != "hanabi" && modeId != "lumiere"
    val fallbackBgHex = if (effectiveDaylightCss) daylightBgHex else "#09090b"
    // Root-anchored AndroidViewHolder (`mLeft=0, mTop=0`) frames `#root` cleanly inside CSS percentages
    // to eliminate PICO OS 6 `PXR-HWUI` double-offset whenever `zOffset > 0`.
    val useRootInsets = !isCompanion && (stageStartDp > 0f || stageTopDp > 0f || stageEndDp > 0f || stageBottomDp > 0f)
    if (useRootInsets) {
        val ww = windowWidthDp.coerceAtLeast(320f)
        val wh = windowHeightDp.coerceAtLeast(240f)
        val leftPct = "%.4f".format(java.util.Locale.US, (stageStartDp / ww * 100f).coerceIn(0f, 45f))
        val topPct = "%.4f".format(java.util.Locale.US, (stageTopDp / wh * 100f).coerceIn(0f, 45f))
        val rightPct = "%.4f".format(java.util.Locale.US, (stageEndDp / ww * 100f).coerceIn(0f, 65f))
        val botPct = "%.4f".format(java.util.Locale.US, (stageBottomDp / wh * 100f).coerceIn(0f, 45f))
        val radiusPx = if (!spatialSplitDecor || modeId == "tempera") "26px" else "0px"
        val bgCol = if (transparent) "transparent" else fallbackBgHex
        val opStr = "%.3f".format(java.util.Locale.US, stageRevealAlpha.coerceIn(0f, 1f))
        val scaleStr = "%.4f".format(java.util.Locale.US, frustumScale.coerceIn(0.85f, 1.0f))
        sb.append(
            "html, body { background: transparent !important; background-color: transparent !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; }\n" +
                "body { opacity: var(--folia-stage-reveal, $opStr); }\n" +
                "#root { position: fixed !important; left: $leftPct% !important; top: $topPct% !important; right: $rightPct% !important; bottom: $botPct% !important; width: auto !important; height: auto !important; overflow: hidden !important; border-radius: $radiusPx !important; background: var(--folia-root-bg, $bgCol) !important; transform: scale(var(--folia-frustum-scale, $scaleStr)) !important; transform-origin: 50% 50% !important; }\n" +
                "#root > div.overflow-hidden { width: 100% !important; height: 100% !important; zoom: 1 !important; }\n",
        )
    } else if (!transparent) {
        sb.append(
            "html, body { background: transparent !important; background-color: transparent !important; overflow: hidden !important; }\n" +
                "#root { background: var(--folia-root-bg, $fallbackBgHex) !important; background-color: var(--folia-root-bg, $fallbackBgHex) !important; min-width: 100% !important; min-height: 100% !important; }\n",
        )
    }
    // Always suppress plain-text second bottom lyric overlay (<VisualizerSubtitleOverlay>) in both Stage & Companion.
    sb.append(
        "div.absolute.left-0.right-0.text-center.space-y-2.px-4.z-20.pointer-events-none, [data-font-debug-target=\"visualizer-translation\"] { display: none !important; opacity: 0 !important; }\n",
    )
    if (modeId == "monet") {
        val safeW = stageWidthDp.coerceAtLeast(320f)
        val safeH = stageHeightDp.coerceAtLeast(240f)
        val baseOuterPx = if (isCompanion) {
            (safeW * 0.075f).coerceIn(76f, 100f)
        } else {
            (safeW * 0.082f).coerceIn(96f, 120f)
        }
        // Keep Monet gallery margins invariant across flat and stereo modes (Plane 2 is frustum-locked),
        // and relax right-side reservation to symmetric padding when the portrait frame is hidden.
        val outerPadPx = baseOuterPx.roundToInt()
        val innerPadPx = when {
            spatialSplitDecor && !isCompanion && monetShowPortrait ->
                ((maxOf(safeW, 1320f) * 0.28f + 28f).roundToInt()).coerceIn(380, 456).coerceAtMost((safeW * 0.46f).roundToInt())
            transparent || !monetShowPortrait -> outerPadPx
            else -> 44
        }
        val vTopPx = if (isCompanion) 26 else 52
        val vBotPx = if (isCompanion) 28 else 48
        val monetRailMaxPx = if (isCompanion) {
            (safeH * 0.54f).roundToInt().coerceIn(200, 290)
        } else {
            (safeH * 0.48f).roundToInt().coerceIn(236, 320)
        }
        sb.append(
            "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"]:not([data-monet-mirrored]) { " +
                "padding-left: ${outerPadPx}px !important; " +
                "padding-right: ${innerPadPx}px !important; " +
                "padding-top: ${vTopPx}px !important; " +
                "padding-bottom: ${vBotPx}px !important; " +
                "}\n",
        )
        sb.append(
            "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"][data-monet-mirrored] { " +
                "padding-left: ${innerPadPx}px !important; " +
                "padding-right: ${outerPadPx}px !important; " +
                "padding-top: ${vTopPx}px !important; " +
                "padding-bottom: ${vBotPx}px !important; " +
                "}\n",
        )
        // Constrain Monet's lyric rail to the framed stage height (instead of 52vh of full WebView)
        // so artist/title ("宇多田光") never crowd the top border.
        sb.append(
            "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.relative.select-none.overflow-hidden { " +
                "height: clamp(210px, ${monetRailMaxPx}px, ${monetRailMaxPx}px) !important; " +
                "}\n",
        )
        sb.append(
            "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.mb-6.flex.flex-col { " +
                "margin-bottom: 14px !important; " +
                "}\n",
        )
        // Detach the auto-hidden description pill's `mt-auto` from flex flow so the artist/title/lyrics
        // block centers cleanly vertically instead of being shoved into the top-left corner.
        sb.append(
            "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div[class*=\"group/monet-description\"] { " +
                "position: absolute !important; " +
                "bottom: 24px !important; " +
                "margin-top: 0 !important; " +
                "padding-top: 0 !important; " +
                (if (monetDescriptionAlways) "opacity: 0.96 !important; visibility: visible !important; " else "") +
                "}\n",
        )
        if (monetDescriptionAlways) {
            sb.append(
                "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div[class*=\"group/monet-description\"] > div { " +
                    "opacity: 1 !important; visibility: visible !important; " +
                    "}\n",
            )
        }
        sb.append(
            "div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.h-14.w-px.rounded-full { " +
                "height: 22px !important; " +
                "}\n",
        )
        if (animationIntensity != "chaotic") {
            val amp = if (animationIntensity == "calm") 0.50f else 0.80f
            val fx = "%.1f".format(java.util.Locale.US, 9f * amp)
            val fy = "%.1f".format(java.util.Locale.US, 18f * amp)
            val fr = "%.2f".format(java.util.Locale.US, 1.2f * amp)
            sb.append(
                "@keyframes foliaMonetFloat { " +
                    "0%, 100% { transform: translate3d(0px, 0px, 0px) rotate(0deg); } " +
                    "25% { transform: translate3d(-${fx}px, -${fy}px, 0px) rotate(${fr}deg); } " +
                    "75% { transform: translate3d(${fx}px, ${fy}px, 0px) rotate(-${fr}deg); } " +
                    "}\n" +
                    ".group\\/monet-cover { animation: foliaMonetFloat 9s ease-in-out 0.2s infinite !important; will-change: transform; }\n",
            )
        }
    }
    if (modeId == "classic" && !isCompanion) {
        sb.append(
            "#root div.relative.z-10.w-full.p-8 { padding-left: 10% !important; padding-right: 10% !important; box-sizing: border-box !important; }\n" +
                "#root [data-overlap-fit-line] { max-width: 88% !important; margin-left: auto !important; margin-right: auto !important; box-sizing: border-box !important; }\n",
        )
    }
    if (modeId == "tilt" && !isCompanion) {
        sb.append(
            "#root div.relative.z-10.w-full.p-8 { padding-left: 9% !important; padding-right: 9% !important; box-sizing: border-box !important; }\n",
        )
    }
    if (modeId == "claddagh" && !spatialSplitDecor) {
        sb.append(
            "div[class*=\"z-[1]\"] > div[style*=\"300px\"] { " +
                "width: 224px !important; " +
                "height: 3px !important; " +
                "border-radius: 999px !important; " +
                "opacity: 0.60 !important; " +
                "-webkit-mask-image: linear-gradient(90deg, transparent 0%, rgba(0,0,0,0.5) 24%, #000 50%, rgba(0,0,0,0.5) 76%, transparent 100%) !important; " +
                "mask-image: linear-gradient(90deg, transparent 0%, rgba(0,0,0,0.5) 24%, #000 50%, rgba(0,0,0,0.5) 76%, transparent 100%) !important; " +
                "filter: blur(2px) drop-shadow(0 0 10px rgba(255,255,255,0.24)) !important; " +
                "}\n",
        )
    }
    return sb.toString()
}
