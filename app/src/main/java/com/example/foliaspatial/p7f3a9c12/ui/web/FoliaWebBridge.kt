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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.foliaspatial.p7f3a9c12.audio.DemoCoverArtGenerator
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.MonetAudioVisPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.example.foliaspatial.p7f3a9c12.mods.FoliumVisualModStore
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialCoverCache
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StageSceneGeometry
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ensureDarkStageInkLuminance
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

    /**
     * Splits a line-synced (non-word-by-word) lyric line into natural word/CJK-char tokens
     * sharing the exact line `[startSec, endSec]` so upstream `VisualizerPartita`'s
     * `Intl.Segmenter` semantic layout + `avoidOverlap` can form multi-row staggered stairs
     * and keep staircase guide-lines aligned with scaled text — without faking karaoke timing.
     */
    internal fun buildLineSyncedPartitaWordsJson(
        lineText: String,
        startSec: Double,
        endSec: Double,
    ): JSONArray {
        val out = JSONArray()
        val trimmed = lineText.trim()
        if (trimmed.isEmpty()) return out

        val tokens = ArrayList<String>(trimmed.length)
        var i = 0
        val n = trimmed.length
        while (i < n) {
            val ch = trimmed[i]
            when {
                ch.isWhitespace() -> {
                    var j = i + 1
                    while (j < n && trimmed[j].isWhitespace()) j++
                    if (tokens.isNotEmpty()) {
                        tokens[tokens.lastIndex] = tokens[tokens.lastIndex] + " "
                    }
                    i = j
                }
                isLatinOrDigitWordChar(ch) -> {
                    var j = i + 1
                    while (j < n && (isLatinOrDigitWordChar(trimmed[j]) ||
                            ((trimmed[j] == '\'' || trimmed[j] == '’' || trimmed[j] == '-') &&
                                j + 1 < n && isLatinOrDigitWordChar(trimmed[j + 1])))
                    ) {
                        j++
                    }
                    val word = trimmed.substring(i, j)
                    var spaceEnd = j
                    while (spaceEnd < n && trimmed[spaceEnd].isWhitespace()) spaceEnd++
                    tokens.add(if (spaceEnd > j) "$word " else word)
                    i = spaceEnd
                }
                else -> {
                    val cp = Character.codePointAt(trimmed, i)
                    val charLen = Character.charCount(cp)
                    tokens.add(trimmed.substring(i, i + charLen))
                    i += charLen
                }
            }
        }

        if (tokens.isEmpty()) {
            out.put(
                JSONObject()
                    .put("text", trimmed)
                    .put("startTime", startSec)
                    .put("endTime", endSec),
            )
            return out
        }

        for (tok in tokens) {
            out.put(
                JSONObject()
                    .put("text", tok)
                    .put("startTime", startSec)
                    .put("endTime", endSec),
            )
        }
        return out
    }

    private fun isLatinOrDigitWordChar(ch: Char): Boolean =
        (ch in 'a'..'z') || (ch in 'A'..'Z') || (ch in '0'..'9') || (ch in '\u00C0'..'\u024F')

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

            val wordsArr = when {
                line.hasAuthenticWordTimings -> buildAuthenticWebWordsJson(line.syllables)
                modeId == "partita" -> buildLineSyncedPartitaWordsJson(line.text, startSec, endSec)
                else -> JSONArray().put(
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
            activeCoverPalette != null -> colorToWebHex(
                ensureDarkStageInkLuminance(activeCoverPalette.inkPrimary, minOkL = 0.92f, maxOkC = 0.08f),
            )
            else -> pal.webPrimaryHex
        }
        val resolvedAccentHex = when {
            activeAiVariant != null -> activeAiVariant.accentColor
            effectiveDaylight -> pal.lightWebAccentHex
            activeCoverPalette != null -> colorToWebHex(
                ensureDarkStageInkLuminance(activeCoverPalette.inkAccent, minOkL = 0.82f, maxOkC = 0.16f),
            )
            else -> pal.webAccentHex
        }
        val resolvedSecondaryHex = when {
            activeAiVariant != null -> activeAiVariant.secondaryColor
            effectiveDaylight -> pal.lightWebSecondaryHex
            activeCoverPalette != null -> colorToWebHex(
                ensureDarkStageInkLuminance(activeCoverPalette.inkSecondary, minOkL = 0.68f, maxOkC = 0.09f),
            )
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
        val isSelfScenedOpaqueMode = !transparent &&
            (modeId == "machi" || modeId == "tune" || modeId == "tempera" || modeId == "nebbia" || modeId == "metaphor")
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
                        .put("overlayEnabled", cfg.backgroundOverlayEnabled)
                        .put("overlayOpacity", cfg.backgroundOverlayOpacity.coerceIn(0f, 1f).toDouble()),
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
                        .put("overlayEnabled", cfg.backgroundOverlayEnabled)
                        .put("overlayOpacity", cfg.backgroundOverlayOpacity.coerceIn(0f, 1f).toDouble()),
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
        // Metaphor runs a full-screen multi-octave noise + halftone + grain + animated blobs WebGL2
        // shader every frame. Sizing to 0.65x on headset cuts fragment fill-rate ~58% (~2.4x faster)
        // with zero visible softness on its bold halftone-poster aesthetic.
        val renderMetaphor = JSONObject()
            .put("scale", if (isEmulatorRuntime) 0.72 else 0.65)
            .put("antialias", "off")
        // Sonnet & Tempera use 1w x 1h geometry/post-process buffers and ignore window.devicePixelRatio in favor
        // of `textureResolution`. Use `antialias = "auto"` so Pixi does not allocate 67-134 MB 4x MSAA Filter FBOs
        // (`Mt("auto", false) -> "off"`) while keeping smooth canvas edges, and right-size `textureResolution` to
        // 1.35x on real devices (1.0x on emulator) to cut glyph rasterization load by >55%.
        val renderVectorCrisp = JSONObject()
            .put("scale", 1)
            .put("antialias", if (isEmulatorRuntime) "off" else "auto")
        val hiTexRes = if (isEmulatorRuntime) 1.0 else 1.35

        // Desktop `VisualizerLumiere` defaults to `darkField = 0.75`, `fogDensity = 1.0`, `fogOctaves = 5`.
        // When `transparent == true`, Plane 0 renders `LumiereDarkFieldOverlay` (exact 0.76 / 0.94 obsidian
        // theater veil clipped 1:1 to Rect/Heart/Circle) so Plane 2 stays cleanly transparent while restoring
        // full Desktop volumetric fog density & octaves!
        val lumiereDarkField = if (transparent) 0.0 else 0.75
        val lumiereTuning = JSONObject()
            .put("render", renderLumiere)
            .put("lightIntensity", if (isCompanion) 0.98 else 1.05)
            .put("audioResponse", 1.20)
            .put("fogDensity", if (isCompanion) 0.22 else 0.96)
            .put("darkField", lumiereDarkField)
            .put("moteAmount", if (isCompanion) 0.80 else 1.0)
            .put("bloom", if (isCompanion) 0.90 else 1.0)
            .put("textBloom", if (isCompanion) 0.94 else 1.02)
            .put("unlitOpacity", 0.22)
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
        // Fume renders a full-viewport 2D Canvas plus per-lyric shadowed offscreen glyph snapshots every frame.
        // At full 2.0x DPR (`scale = 1`), Skia's GPU cache thrashes on Adreno causing text/effect flicker;
        // capping to 0.65x (`~1.3x` crisp effective DPR) with slightly calmer shadowBlur cuts fill cost ~58%
        // and eliminates playback flickering completely!
        val renderFume = JSONObject()
            .put("scale", if (isEmulatorRuntime) 0.85 else 0.65)
            .put("antialias", "off")
        val fumeTuning = JSONObject()
            .put("hidePrintSymbols", spatialSplitDecor || !cfg.fumeShowPrintMarks)
            .put("disableGeometricBackground", false)
            .put("backgroundObjectOpacity", if (isCompanion) 0.34 else 0.48)
            .put("textHoldRatio", 0.5)
            .put("cameraTrackingMode", fumeTrackingMode)
            .put("cameraSpeed", 1.0)
            .put("glowIntensity", if (isCompanion) 0.88 else 0.90)
            .put("heroScale", if (isCompanion) 0.86 else 1.0)
            .put("render", renderFume)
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
            .put("showAudioVisualization", !isCompanion && cfg.monetAudioVis != MonetAudioVisPreset.OFF)
            .put("audioStyle", monetAudioStyle)
            .put("fontScale", if (isCompanion) 0.78 else 1.05)
            .put("portraitSource", if (cfg.monetShowPortrait && (isCompanion || !spatialSplitDecor)) "cover" else "none")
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
            // Disable heavy multi-pass bokeh DoF & tilt-shift pyramid on standalone XR GPU
            // (createMachiRuntime sets dofActive = dofEnabled && (coc > 0.5 || tilt > 0.5)),
            // keeping the miniature city crisp while dramatically reducing GPU tile pressure.
            .put("dof", 0.0)
            .put("dofRange", 1.0)
            .put("tiltShift", 0.0)
            .put("focus", "center")
            .put("focusOffset", 0)
            .put("simulatedBeat", true)
            .put(
                "quality",
                JSONObject()
                    // Explicit XR-tuned quality profile:
                    // - 0.62x renderScale cuts fragment load ~61% vs full 2.0x DPR;
                    // - "fxaa" explicitly bypasses upstream's "global" -> 4x MSAA HalfFloat FBO + 3-pass SMAA!;
                    // - shadows/reflections = "off" eliminates both 1024 shadow-map and full mirror-scene passes;
                    // - glow = true preserves signature neon bloom; adaptive = true retains safety fallback.
                    .put("renderScale", if (isEmulatorRuntime) 0.70 else 0.62)
                    .put("antialias", "fxaa")
                    .put("shadows", "off")
                    .put("reflections", "off")
                    .put("glow", true)
                    .put("adaptive", true)
                    .put("revision", 3),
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
            .put("postProcessVignette", if (transparent) 0.0 else 0.32)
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

        // Thread Plane 1's luminous Saturn track cleanly through the gap between Line 1 (main lyric)
        // and Line 2 (translation), slightly above gap midpoint so single-line lyrics also stay balanced:
        // - Main Stage stereo (-20°): lift lyrics ~35.6dp along polar normal + drop ring 25dp = ~60.6dp
        //   (Line 1 bottom ~49dp, Line 2 top ~77dp -> sits cleanly in the gap with ~11.5dp margin below Line 1).
        // - Companion (0° horizontal): lift lyrics ~27dp up + drop ring 17dp = ~44dp
        //   (Line 1 bottom ~35.5dp, Line 2 top ~56.3dp -> sits cleanly in the gap with ~8.5dp margin below Line 1).
        val claddaghStereoAxialLift = spatialSplitDecor && !isCompanion
        val claddaghTuning = JSONObject()
            .put("focusScaleRatio", if (spatialSplitDecor || isCompanion) 0.55 else 0.65)
            .put("radiusScale", if (isCompanion) 0.84 else if (spatialSplitDecor) 1.24 else 0.82)
            .put("ellipseTiltDeg", if (isCompanion) 0 else if (spatialSplitDecor) 20 else 45)
            .put("showAxisLine", !spatialSplitDecor && cfg.claddaghShowAxisLine)
            .put("letterSpacingOffset", if (claddaghStereoAxialLift) 1.5 else if (isCompanion) 1.0 else 0.0)
            .put("positionX", if (claddaghStereoAxialLift) -1.15 else 0)
            .put("positionY", if (isCompanion) -5.2 else if (claddaghStereoAxialLift) -5.6 else 0)
            .put("showTranslation", cfg.showTranslation)
            .put("translationScale", 1.0)
            .put("translationLetterSpacingOffset", 0.0)

        val partitaTuning = JSONObject()
            .put("showGuideLines", cfg.partitaShowGuideLines)
            .put("useSemanticLayout", true)
            .put("staggerMin", if (isCompanion) 14 else 18)
            .put("staggerMax", if (isCompanion) 44 else 56)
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
            .put("render", JSONObject(renderMetaphor.toString()))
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
                    // Pass null position (upstream GC clamps numeric x/y into [0..1] against window.innerWidth,
                    // which previously pushed the card past #root's inset right edge); CSS anchors it cleanly inside #root.
                    .put("position", JSONObject.NULL),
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
            !isCompanion && modeId == "partita" -> 0.84f
            isCompanion && modeId == "partita" -> 0.90f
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
        root.put("stageSceneMode", if (isCompanion) "none" else cfg.stageSceneMode.id)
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

internal fun buildCoverPaletteSig(
    coverPalette: CoverFluidPalette?,
    useCoverThemeColors: Boolean,
): String = if (!useCoverThemeColors || coverPalette == null) {
    "preset"
} else {
    buildString(32) {
        append(FoliaWebPayloadBuilder.colorToWebHex(coverPalette.deepBase)).append('_')
        append(FoliaWebPayloadBuilder.colorToWebHex(coverPalette.inkPrimary)).append('_')
        append(FoliaWebPayloadBuilder.colorToWebHex(coverPalette.inkAccent)).append('_')
        append(FoliaWebPayloadBuilder.colorToWebHex(coverPalette.inkSecondary))
    }
}

internal data class WebConfigKey(
    val isExternalStageDriven: Boolean,
    val trackId: String?,
    val trackTitle: String?,
    val trackArtist: String?,
    val trackAlbum: String?,
    val trackCoverUrl: String?,
    val isPureMusicTrack: Boolean,
    val lyricsSize: Int,
    val lyricsHash: Int,
    val chromeThemeModeId: String,
    val stageFollowsChromeTheme: Boolean,
    val modeId: String,
    val activeModVisualizerId: String?,
    val backgroundModeId: String,
    val latentDisplayModeId: String,
    val nomandEffectModeId: String,
    val nomandOriginalColors: Boolean,
    val soraBlank: Boolean,
    val backgroundOverlayEnabled: Boolean,
    val backgroundOverlayOpacityPct: Int,
    val backgroundVibrancyMillis: Int,
    val paletteName: String,
    val lyricFontStyleId: String,
    val animationIntensityId: String,
    val coverPaletteSig: String,
    val aiThemeActiveForCurrentTrack: Boolean,
    val activeSongAiTheme: AiDualTheme?,
    val showTranslation: Boolean,
    val showPhonetic: Boolean,
    val showHarmonySubtitle: Boolean,
    val showNowPlayingCard: Boolean,
    val filterLyricCredits: Boolean,
    val lyricsFontScaleMillis: Int,
    val effectiveFontScaleBoostMillis: Int,
    val effectiveSceneMode: FoliaStageSceneMode,
    val cfgStageSceneMode: FoliaStageSceneMode,
    val handwritingEnabled: Boolean,
    val mirrorLayoutEnabled: Boolean,
    val pendoloHubView: Boolean,
    val filmPostProcessEnabled: Boolean,
    val metaphorNegative: Boolean,
    val metaphorFlipPaperInk: Boolean,
    val metaphorTransitionsEnabled: Boolean,
    val machiSceneId: String,
    val machiTimeOfDayId: String,
    val machiWeatherId: String,
    val machiMotionEnabled: Boolean,
    val nebbiaSceneId: String,
    val nebbiaAppearId: String,
    val nebbiaFadeId: String,
    val tuneSceneId: String,
    val tuneCharacterId: String,
    val tiltColorPresetId: String,
    val hanabiColorPresetId: String,
    val lumiereTrailsEnabled: Boolean,
    val lumiereColorMixId: String,
    val cappellaAvatarSourceId: String,
    val cappellaShowEmoji: Boolean,
    val temperaColorModeId: String,
    val temperaWholeLine: Boolean,
    val fumeTrackingModeId: String,
    val fumeShowPrintMarks: Boolean,
    val claddaghShowAxisLine: Boolean,
    val classicWordRotation: Boolean,
    val partitaShowGuideLines: Boolean,
    val sonnetShowGuide: Boolean,
    val monetPortraitStyleId: String,
    val monetShowPortrait: Boolean,
    val monetAudioVisId: String,
    val monetDescriptionModeId: String,
    val showSongNoteOnMonet: Boolean,
    val activeSongNote: SongNoteRecord?,
    val transparent: Boolean,
    val spatialSplitDecor: Boolean,
    val isCompanion: Boolean,
    val stageWidthDp: Int,
    val stageHeightDp: Int,
    val rightOutOfFrameAllowed: Boolean,
)

internal fun buildWebConfigKey(
    state: PlayerUiState,
    transparent: Boolean = false,
    spatialSplitDecor: Boolean = false,
    overrideModeId: String? = null,
    coverPalette: CoverFluidPalette? = null,
    fontScaleBoost: Float = 1.0f,
    stageSceneMode: FoliaStageSceneMode = state.visualConfig.stageSceneMode,
    isCompanion: Boolean = false,
    stageWidthDp: Float = 1272f,
    stageHeightDp: Float = 634f,
    rightOutOfFrameAllowed: Boolean = true,
    lyricsHash: Int = state.parsedLyrics.hashCode(),
): WebConfigKey {
    val vc = state.visualConfig
    val track = state.currentTrack
    val effectiveSceneMode = if (isCompanion) FoliaStageSceneMode.NONE else stageSceneMode
    val cfgStageSceneMode = if (isCompanion) FoliaStageSceneMode.NONE else vc.stageSceneMode
    val effectiveFontScaleBoost = fontScaleBoost * effectiveSceneMode.safeLyricScale
    val activeModVizId = if (state.visualModsEnabled) {
        state.activeModVisualizerId?.trim()?.takeIf { it.isNotEmpty() }
    } else {
        null
    }
    return WebConfigKey(
        isExternalStageDriven = state.isExternalStageDriven,
        trackId = track?.id,
        trackTitle = track?.title,
        trackArtist = track?.artist,
        trackAlbum = track?.album,
        trackCoverUrl = track?.coverUrl,
        isPureMusicTrack = state.isPureMusicTrack,
        lyricsSize = state.parsedLyrics.size,
        lyricsHash = lyricsHash,
        chromeThemeModeId = vc.chromeThemeMode.id,
        stageFollowsChromeTheme = vc.stageFollowsChromeTheme,
        modeId = overrideModeId ?: vc.visualizerMode.id,
        activeModVisualizerId = activeModVizId,
        backgroundModeId = vc.backgroundMode.id,
        latentDisplayModeId = vc.latentDisplayMode.id,
        nomandEffectModeId = vc.nomandEffectMode.id,
        nomandOriginalColors = vc.nomandOriginalColors,
        soraBlank = vc.soraBlank,
        backgroundOverlayEnabled = vc.backgroundOverlayEnabled,
        backgroundOverlayOpacityPct = (vc.backgroundOverlayOpacity.coerceIn(0f, 1f) * 100f).roundToInt(),
        backgroundVibrancyMillis = (vc.backgroundVibrancy.coerceIn(0.25f, 0.95f) * 1000f).roundToInt(),
        paletteName = vc.palette.name,
        lyricFontStyleId = vc.lyricFontStyle.id,
        animationIntensityId = vc.animationIntensity.id,
        coverPaletteSig = buildCoverPaletteSig(coverPalette, vc.useCoverThemeColors),
        aiThemeActiveForCurrentTrack = state.aiThemeActiveForCurrentTrack,
        activeSongAiTheme = if (state.aiThemeActiveForCurrentTrack) state.activeSongAiTheme else null,
        showTranslation = vc.showTranslation,
        showPhonetic = vc.showPhonetic,
        showHarmonySubtitle = vc.showHarmonySubtitle,
        showNowPlayingCard = vc.showNowPlayingCard,
        filterLyricCredits = vc.filterLyricCredits,
        lyricsFontScaleMillis = (vc.lyricsFontScale * 1000f).roundToInt(),
        effectiveFontScaleBoostMillis = (effectiveFontScaleBoost * 1000f).roundToInt(),
        effectiveSceneMode = effectiveSceneMode,
        cfgStageSceneMode = cfgStageSceneMode,
        handwritingEnabled = vc.handwritingEnabled,
        mirrorLayoutEnabled = vc.mirrorLayoutEnabled,
        pendoloHubView = vc.pendoloHubView,
        filmPostProcessEnabled = vc.filmPostProcessEnabled,
        metaphorNegative = vc.metaphorNegative,
        metaphorFlipPaperInk = vc.metaphorFlipPaperInk,
        metaphorTransitionsEnabled = vc.metaphorTransitionsEnabled,
        machiSceneId = vc.machiScene.id,
        machiTimeOfDayId = vc.machiTimeOfDay.id,
        machiWeatherId = vc.machiWeather.id,
        machiMotionEnabled = vc.machiMotionEnabled,
        nebbiaSceneId = vc.nebbiaScene.id,
        nebbiaAppearId = vc.nebbiaAppear.id,
        nebbiaFadeId = vc.nebbiaFade.id,
        tuneSceneId = vc.tuneScene.id,
        tuneCharacterId = vc.tuneCharacter.id,
        tiltColorPresetId = vc.tiltColorPreset.id,
        hanabiColorPresetId = vc.hanabiColorPreset.id,
        lumiereTrailsEnabled = vc.lumiereTrailsEnabled,
        lumiereColorMixId = vc.lumiereColorMix.id,
        cappellaAvatarSourceId = vc.cappellaAvatarSource.id,
        cappellaShowEmoji = vc.cappellaShowEmoji,
        temperaColorModeId = vc.temperaColorMode.id,
        temperaWholeLine = vc.temperaWholeLine,
        fumeTrackingModeId = vc.fumeTrackingMode.id,
        fumeShowPrintMarks = vc.fumeShowPrintMarks,
        claddaghShowAxisLine = vc.claddaghShowAxisLine,
        classicWordRotation = vc.classicWordRotation,
        partitaShowGuideLines = vc.partitaShowGuideLines,
        sonnetShowGuide = vc.sonnetShowGuide,
        monetPortraitStyleId = vc.monetPortraitStyle.id,
        monetShowPortrait = vc.monetShowPortrait,
        monetAudioVisId = vc.monetAudioVis.id,
        monetDescriptionModeId = vc.monetDescriptionMode.id,
        showSongNoteOnMonet = vc.showSongNoteOnMonet,
        activeSongNote = if (vc.showSongNoteOnMonet) track?.id?.let { state.songNotes[it] } else null,
        transparent = transparent,
        spatialSplitDecor = spatialSplitDecor,
        isCompanion = isCompanion,
        stageWidthDp = stageWidthDp.roundToInt(),
        stageHeightDp = stageHeightDp.roundToInt(),
        rightOutOfFrameAllowed = rightOutOfFrameAllowed,
    )
}

internal data class WebSurfaceSpec(
    val transparent: Boolean,
    val edgeFeatherMask: Boolean = false,
    val isCompanion: Boolean = false,
    val chromeVisible: Boolean = true,
    val modeId: String = "",
    val activeModVisualizerId: String? = null,
    val spatialSplitDecor: Boolean = false,
    val stageWidthDp: Float = 1272f,
    val stageHeightDp: Float = 634f,
    val windowWidthDp: Float = 1380f,
    val windowHeightDp: Float = 790f,
    val stageStartDp: Float = 0f,
    val stageTopDp: Float = 0f,
    val stageEndDp: Float = 0f,
    val stageBottomDp: Float = 0f,
    val isDaylight: Boolean = false,
    val daylightBgHex: String = "#f5f5f4",
    val monetShowPortrait: Boolean = true,
    val monetPortraitStyle: MonetPortraitStyle = MonetPortraitStyle.GALLERY_RECT,
    val monetMirrorLayout: Boolean = false,
    val animationIntensity: String = "normal",
    val monetDescriptionAlways: Boolean = false,
    val stageSceneMode: FoliaStageSceneMode = FoliaStageSceneMode.NONE,
)

internal fun buildWebSurfaceSpec(
    state: PlayerUiState,
    transparent: Boolean = false,
    edgeFeatherMask: Boolean = false,
    isCompanion: Boolean = false,
    chromeVisible: Boolean = true,
    overrideModeId: String? = null,
    spatialSplitDecor: Boolean = false,
    stageWidthDp: Float = 1272f,
    stageHeightDp: Float = 634f,
    windowWidthDp: Float = 1380f,
    windowHeightDp: Float = 790f,
    stageStartDp: Float = 0f,
    stageTopDp: Float = 0f,
    stageEndDp: Float = 0f,
    stageBottomDp: Float = 0f,
    stageSceneMode: FoliaStageSceneMode = state.visualConfig.stageSceneMode,
): WebSurfaceSpec {
    val vc = state.visualConfig
    val modeId = overrideModeId ?: vc.visualizerMode.id
    val activeModVizId = if (state.visualModsEnabled) {
        state.activeModVisualizerId?.trim()?.takeIf { it.isNotEmpty() }
    } else {
        null
    }
    val isNightLockedMode = modeId == "lumiere" || modeId == "hanabi"
    val effectiveDaylight = !isCompanion && !isNightLockedMode && vc.resolveStageDaylight()
    val effectiveSceneMode = if (isCompanion) FoliaStageSceneMode.NONE else stageSceneMode
    return WebSurfaceSpec(
        transparent = transparent,
        edgeFeatherMask = edgeFeatherMask,
        isCompanion = isCompanion,
        chromeVisible = chromeVisible,
        modeId = modeId,
        activeModVisualizerId = activeModVizId,
        spatialSplitDecor = spatialSplitDecor,
        stageWidthDp = stageWidthDp.roundToInt().toFloat(),
        stageHeightDp = stageHeightDp.roundToInt().toFloat(),
        windowWidthDp = windowWidthDp.roundToInt().toFloat(),
        windowHeightDp = windowHeightDp.roundToInt().toFloat(),
        stageStartDp = stageStartDp.roundToInt().toFloat(),
        stageTopDp = stageTopDp.roundToInt().toFloat(),
        stageEndDp = stageEndDp.roundToInt().toFloat(),
        stageBottomDp = stageBottomDp.roundToInt().toFloat(),
        isDaylight = effectiveDaylight,
        daylightBgHex = vc.palette.lightWebBgHex,
        monetShowPortrait = vc.monetShowPortrait,
        monetPortraitStyle = vc.monetPortraitStyle,
        monetMirrorLayout = vc.mirrorLayoutEnabled,
        animationIntensity = vc.animationIntensity.id,
        monetDescriptionAlways = !isCompanion && vc.monetDescriptionMode == MonetDescriptionMode.ALWAYS,
        stageSceneMode = effectiveSceneMode,
    )
}

internal fun buildSurfaceOptsJson(spec: WebSurfaceSpec): String {
    val useInsets = !spec.isCompanion &&
        (spec.stageStartDp > 0f || spec.stageTopDp > 0f || spec.stageEndDp > 0f || spec.stageBottomDp > 0f)
    val effectiveDaylight = !spec.isCompanion && spec.isDaylight && spec.modeId != "hanabi" && spec.modeId != "lumiere"
    val stageSig = "${spec.stageStartDp.roundToInt()},${spec.stageTopDp.roundToInt()}," +
        "${spec.stageEndDp.roundToInt()},${spec.stageBottomDp.roundToInt()}," +
        "${spec.stageSceneMode.id}|" +
        "${spec.stageWidthDp.roundToInt()}x${spec.stageHeightDp.roundToInt()}|" +
        "${spec.windowWidthDp.roundToInt()}x${spec.windowHeightDp.roundToInt()}"
    val fixesCss = buildSpatialFixesCss(spec)
    return JSONObject()
        .put("transparent", spec.transparent)
        .put("rootTransparent", spec.transparent || spec.stageSceneMode.isShapedMask)
        .put("edgeFeatherMask", spec.edgeFeatherMask)
        .put("useRootInsets", useInsets)
        .put("fallbackBgHex", if (effectiveDaylight) spec.daylightBgHex else "#09090b")
        .put("fixesCss", fixesCss)
        .put("stageSig", stageSig)
        .put("activeModVisualizerId", spec.activeModVisualizerId ?: JSONObject.NULL)
        .toString()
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
    beatPulseScale: Float = 1f,
    beatPulseScaleProvider: (() -> Float)? = null,
    stageSceneMode: FoliaStageSceneMode = FoliaStageSceneMode.NONE,
    nativeShapeClipEnabled: Boolean = false,
    onStageTouchDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }
    val prewarmCompleted = remember { booleanArrayOf(false) }
    val canvasCreatedAtMs = remember { System.currentTimeMillis() }
    val lastPushedConfigKey = remember { arrayOf<WebConfigKey?>(null) }
    val lastPushedSurfaceSpec = remember { arrayOf<WebSurfaceSpec?>(null) }
    val lastPushedFrustumMillis = remember { intArrayOf(Int.MIN_VALUE) }
    val lastPushedBeatScaleMillis = remember { intArrayOf(Int.MIN_VALUE) }
    val lastPushedRevealPct = remember { intArrayOf(Int.MIN_VALUE) }
    val lastNativeOutlineSig = remember { arrayOf("") }
    val liveBeatPulseScaleRef = remember { floatArrayOf(beatPulseScale.coerceIn(0.90f, 1.14f)) }

    val effectiveSceneMode = if (isCompanion) FoliaStageSceneMode.NONE else stageSceneMode
    val effectiveFontScaleBoost = fontScaleBoost * effectiveSceneMode.safeLyricScale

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
    val latestBeatPulseScale by rememberUpdatedState(beatPulseScale)
    val latestBeatPulseScaleProvider by rememberUpdatedState(beatPulseScaleProvider)
    val latestEffectiveSceneMode by rememberUpdatedState(effectiveSceneMode)
    val latestOnStageTouchDown by rememberUpdatedState(onStageTouchDown)
    val clockSyncEpoch by SpatialPlayerRepository.clockSyncEpoch.collectAsState()
    val frustumScaleMillis = (frustumScale.coerceIn(0.85f, 1.10f) * 1000f).roundToInt()
    val beatPulseScaleMillis = (beatPulseScale.coerceIn(0.90f, 1.14f) * 10000f).roundToInt()
    val stageRevealPct = (stageRevealAlpha.coerceIn(0f, 1f) * 100f).roundToInt()
    val memoizedLyricsHash = remember(state.parsedLyrics) { state.parsedLyrics.hashCode() }
    val configKey = buildWebConfigKey(
        state = state,
        transparent = transparent,
        spatialSplitDecor = spatialSplitDecor,
        overrideModeId = overrideModeId,
        coverPalette = coverPalette,
        fontScaleBoost = fontScaleBoost,
        stageSceneMode = stageSceneMode,
        isCompanion = isCompanion,
        stageWidthDp = stageWidthDp,
        stageHeightDp = stageHeightDp,
        rightOutOfFrameAllowed = rightOutOfFrameAllowed,
        lyricsHash = memoizedLyricsHash,
    )
    val surfaceSpec = buildWebSurfaceSpec(
        state = state,
        transparent = transparent,
        edgeFeatherMask = edgeFeatherMask,
        isCompanion = isCompanion,
        chromeVisible = chromeVisible,
        overrideModeId = overrideModeId,
        spatialSplitDecor = spatialSplitDecor,
        stageWidthDp = stageWidthDp,
        stageHeightDp = stageHeightDp,
        windowWidthDp = windowWidthDp,
        windowHeightDp = windowHeightDp,
        stageStartDp = stageStartDp,
        stageTopDp = stageTopDp,
        stageEndDp = stageEndDp,
        stageBottomDp = stageBottomDp,
        stageSceneMode = stageSceneMode,
    )

    suspend fun pushFullSnapshotAsync(wv: WebView) {
        val cur = SpatialPlayerRepository.state.value
        val tel = SpatialPlayerRepository.telemetry.value
        val curScene = latestEffectiveSceneMode
        val curFrustumMillis = (latestFrustumScale.coerceIn(0.85f, 1.10f) * 1000f).roundToInt()
        val liveBeatScale = (latestBeatPulseScaleProvider?.invoke() ?: latestBeatPulseScale).coerceIn(0.90f, 1.14f)
        liveBeatPulseScaleRef[0] = liveBeatScale
        val curBeatScaleMillis = (liveBeatScale * 10000f).roundToInt()
        val curRevealPct = (latestStageRevealAlpha.coerceIn(0f, 1f) * 100f).roundToInt()
        val snapConfigKey = buildWebConfigKey(
            state = cur,
            transparent = latestTransparent,
            spatialSplitDecor = latestSpatialSplit,
            overrideModeId = latestOverrideMode,
            coverPalette = latestCoverPalette,
            fontScaleBoost = latestFontScaleBoost,
            stageSceneMode = curScene,
            isCompanion = latestIsCompanion,
            stageWidthDp = latestStageWidthDp,
            stageHeightDp = latestStageHeightDp,
            rightOutOfFrameAllowed = latestRightOutOfFrameAllowed,
        )
        val snapSurfaceSpec = buildWebSurfaceSpec(
            state = cur,
            transparent = latestTransparent,
            edgeFeatherMask = latestEdgeFeather,
            isCompanion = latestIsCompanion,
            chromeVisible = latestChromeVisible,
            overrideModeId = latestOverrideMode,
            spatialSplitDecor = latestSpatialSplit,
            stageWidthDp = latestStageWidthDp,
            stageHeightDp = latestStageHeightDp,
            windowWidthDp = latestWindowWidthDp,
            windowHeightDp = latestWindowHeightDp,
            stageStartDp = latestStageStartDp,
            stageTopDp = latestStageTopDp,
            stageEndDp = latestStageEndDp,
            stageBottomDp = latestStageBottomDp,
            stageSceneMode = curScene,
        )
        val (cfg, surfaceOpts) = withContext(Dispatchers.Default) {
            val builtCfg = FoliaWebPayloadBuilder.buildConfigJson(
                state = cur,
                transparent = latestTransparent,
                overrideModeId = latestOverrideMode,
                fontScaleBoost = latestFontScaleBoost * curScene.safeLyricScale,
                spatialSplitDecor = latestSpatialSplit,
                coverPalette = latestCoverPalette,
                isCompanion = latestIsCompanion,
                stageWidthDp = latestStageWidthDp,
                stageHeightDp = latestStageHeightDp,
                rightOutOfFrameAllowed = latestRightOutOfFrameAllowed,
            )
            val builtSurf = buildSurfaceOptsJson(snapSurfaceSpec)
            builtCfg to builtSurf
        }
        val clk = FoliaWebPayloadBuilder.buildLiveClockJson(cur)
        val aud = FoliaWebPayloadBuilder.buildAudioJson(cur, tel)
        val scaleStr = "%.4f".format(java.util.Locale.US, curFrustumMillis / 1000f)
        val beatScaleStr = "%.4f".format(java.util.Locale.US, curBeatScaleMillis / 10000f)
        val alphaStr = "%.3f".format(java.util.Locale.US, curRevealPct / 100f)
        lastPushedConfigKey[0] = snapConfigKey
        lastPushedSurfaceSpec[0] = snapSurfaceSpec
        lastPushedFrustumMillis[0] = curFrustumMillis
        lastPushedBeatScaleMillis[0] = curBeatScaleMillis
        lastPushedRevealPct[0] = curRevealPct
        wv.evaluateJavascript(
            "document.documentElement.style.setProperty('--folia-frustum-scale','$scaleStr');" +
                "window.__foliaSetBeatScale && window.__foliaSetBeatScale($beatScaleStr);" +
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

    // Lightweight beat-pulse scale sync onto `#root` (legacy parameter path when no provider lambda is passed)
    LaunchedEffect(webViewRef, pageReady, hostPaused, beatPulseScaleMillis, beatPulseScaleProvider == null) {
        if (beatPulseScaleProvider != null) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        if (lastPushedBeatScaleMillis[0] == beatPulseScaleMillis) return@LaunchedEffect
        lastPushedBeatScaleMillis[0] = beatPulseScaleMillis
        val s = "%.4f".format(java.util.Locale.US, beatPulseScaleMillis / 10000f)
        wv.evaluateJavascript(
            "window.__foliaSetBeatScale && window.__foliaSetBeatScale($s);",
            null,
        )
    }

    // Zero-recomposition beat-pulse observer when caller passes `beatPulseScaleProvider`
    LaunchedEffect(webViewRef, pageReady, hostPaused, beatPulseScaleProvider != null) {
        if (beatPulseScaleProvider == null) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        if (hostPaused) return@LaunchedEffect
        var lastEmitAtMs = 0L
        snapshotFlow {
            val raw = latestBeatPulseScaleProvider?.invoke() ?: 1f
            (raw.coerceIn(0.90f, 1.14f) * 1000f).roundToInt()
        }.collect { _ ->
            val nowMs = System.currentTimeMillis()
            val waitMs = (36L - (nowMs - lastEmitAtMs)).coerceAtLeast(0L)
            if (waitMs > 0L) delay(waitMs)
            val latestRaw = (latestBeatPulseScaleProvider?.invoke() ?: 1f).coerceIn(0.90f, 1.14f)
            val latestMillis = (latestRaw * 1000f).roundToInt()
            val latestFloat = latestMillis / 1000f
            liveBeatPulseScaleRef[0] = latestFloat
            if (wv.clipToOutline) {
                wv.invalidateOutline()
            }
            if (!pageReady) return@collect
            val quantized = latestMillis * 10
            if (lastPushedBeatScaleMillis[0] == quantized) return@collect
            lastPushedBeatScaleMillis[0] = quantized
            lastEmitAtMs = System.currentTimeMillis()
            val s = "%.4f".format(java.util.Locale.US, latestFloat)
            wv.evaluateJavascript(
                "window.__foliaSetBeatScale && window.__foliaSetBeatScale($s);",
                null,
            )
        }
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

    // Deduplicated single-channel config + surface CSS push; builds JSON off the main UI thread on Dispatchers.Default.
    // Surface background/CSS updates are bundled with `__foliaPushConfig` so `folia-spatial-bridge.js` applies them at
    // the opacity:0 transition trough (never flashing black at t=0).
    LaunchedEffect(webViewRef, pageReady, configKey, surfaceSpec, hostPaused) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady || hostPaused) return@LaunchedEffect
        val configChanged = lastPushedConfigKey[0] != configKey
        val surfaceChanged = lastPushedSurfaceSpec[0] != surfaceSpec
        if (!configChanged && !surfaceChanged) return@LaunchedEffect

        if (configChanged) {
            val (json, surfaceOpts) = withContext(Dispatchers.Default) {
                val cfgJson = FoliaWebPayloadBuilder.buildConfigJson(
                    state = state,
                    transparent = transparent,
                    overrideModeId = overrideModeId,
                    fontScaleBoost = effectiveFontScaleBoost,
                    spatialSplitDecor = spatialSplitDecor,
                    coverPalette = coverPalette,
                    isCompanion = isCompanion,
                    stageWidthDp = stageWidthDp,
                    stageHeightDp = stageHeightDp,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                )
                val surfJson = if (surfaceChanged) buildSurfaceOptsJson(surfaceSpec) else null
                cfgJson to surfJson
            }
            lastPushedConfigKey[0] = configKey
            if (surfaceChanged) lastPushedSurfaceSpec[0] = surfaceSpec
            val freshClock = FoliaWebPayloadBuilder.buildLiveClockJson(SpatialPlayerRepository.state.value)
            val jsCall = if (surfaceOpts != null) {
                "window.__foliaPushConfig && window.__foliaPushConfig(${JSONObject.quote(json)},${JSONObject.quote(surfaceOpts)});" +
                    "window.__foliaPushClock && window.__foliaPushClock(${JSONObject.quote(freshClock)});"
            } else {
                "window.__foliaPushConfig && window.__foliaPushConfig(${JSONObject.quote(json)});" +
                    "window.__foliaPushClock && window.__foliaPushClock(${JSONObject.quote(freshClock)});"
            }
            wv.evaluateJavascript(jsCall, null)
        } else {
            val surfaceOpts = withContext(Dispatchers.Default) {
                buildSurfaceOptsJson(surfaceSpec)
            }
            lastPushedSurfaceSpec[0] = surfaceSpec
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

    // Sync Tier 2 pure-frontend Folium visual mods (visualizers, backgrounds, stageLayers, params, perf profile)
    LaunchedEffect(
        webViewRef,
        pageReady,
        hostPaused,
        state.visualModsEnabled,
        state.installedVisualMods,
        state.activeModVisualizerId,
        state.activeModBackgroundId,
        state.foliumModParams,
        state.foliumModSurfaceOverrides,
        state.foliumModPerformanceMode,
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

            object : WebView(context) {
                override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
                    // Belt-and-suspenders touch-gutter guard: when `#root` is inset inside a full-window
                    // WebView, never intercept taps in the bottom playback bar, top gutter, or right drawer!
                    if (!latestIsCompanion && ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                        val densityPx = resources.displayMetrics.density
                        val leftPx = latestStageStartDp * densityPx
                        val topPx = latestStageTopDp * densityPx
                        val rightPx = width - latestStageEndDp * densityPx
                        val bottomPx = height - latestStageBottomDp * densityPx
                        if (ev.x < leftPx || ev.x > rightPx || ev.y < topPx || ev.y > bottomPx) {
                            return false
                        }
                    }
                    return super.dispatchTouchEvent(ev)
                }
            }.apply {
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
                        fontScaleBoost = { latestFontScaleBoost * latestEffectiveSceneMode.safeLyricScale },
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
                            else -> if (msg.contains("[FoliumPerf]")) Log.i(TAG, msg) else Log.d(TAG, msg)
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
                                        lower.endsWith(".glb") -> "model/gltf-binary"
                                        lower.endsWith(".gltf") -> "model/gltf+json"
                                        lower.endsWith(".usdz") -> "model/vnd.usdz+zip"
                                        lower.endsWith(".ktx2") -> "image/ktx2"
                                        lower.endsWith(".hdr") -> "image/vnd.radiance"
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
                        lastPushedConfigKey[0] = null
                        lastPushedSurfaceSpec[0] = null
                        lastPushedFrustumMillis[0] = Int.MIN_VALUE
                        lastPushedBeatScaleMillis[0] = Int.MIN_VALUE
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
        update = { wv ->
            val useNativeOutline = !hostPaused && !isCompanion && nativeShapeClipEnabled && effectiveSceneMode.isShapedMask
            val currentBeatScale = if (beatPulseScaleProvider == null) {
                beatPulseScale.coerceIn(0.90f, 1.14f).also { liveBeatPulseScaleRef[0] = it }
            } else {
                liveBeatPulseScaleRef[0]
            }
            val frustumSnapVal = frustumScale.coerceIn(0.85f, 1.10f)
            val outlineScaleMillis = if (beatPulseScaleProvider == null) {
                ((frustumSnapVal * currentBeatScale) * 1000f).roundToInt()
            } else {
                (frustumSnapVal * 1000f).roundToInt()
            }
            val outlineSig = if (useNativeOutline) {
                "${effectiveSceneMode.id}|${stageStartDp.roundToInt()},${stageTopDp.roundToInt()},${stageEndDp.roundToInt()},${stageBottomDp.roundToInt()}|$outlineScaleMillis"
            } else {
                "off"
            }
            if (lastNativeOutlineSig[0] != outlineSig) {
                lastNativeOutlineSig[0] = outlineSig
                if (useNativeOutline) {
                    val clipScene = effectiveSceneMode
                    val startDpSnap = stageStartDp
                    val topDpSnap = stageTopDp
                    val endDpSnap = stageEndDp
                    val bottomDpSnap = stageBottomDp
                    val frustumSnap = frustumSnapVal
                    wv.outlineProvider = object : android.view.ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: android.graphics.Outline) {
                            val vw = view.width.toFloat()
                            val vh = view.height.toFloat()
                            if (vw < 4f || vh < 4f) {
                                outline.setEmpty()
                                return
                            }
                            val densityPx = view.resources.displayMetrics.density
                            val path = StageSceneGeometry.buildWindowSpaceAndroidClipPath(
                                mode = clipScene,
                                viewWidthPx = vw,
                                viewHeightPx = vh,
                                stageStartPx = startDpSnap * densityPx,
                                stageTopPx = topDpSnap * densityPx,
                                stageEndPx = endDpSnap * densityPx,
                                stageBottomPx = bottomDpSnap * densityPx,
                                scale = (frustumSnap * liveBeatPulseScaleRef[0]).coerceIn(0.75f, 1.25f),
                            )
                            outline.setPath(path)
                        }
                    }
                    wv.clipToOutline = true
                    wv.invalidateOutline()
                } else {
                    wv.clipToOutline = false
                    wv.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
                    wv.invalidateOutline()
                }
            }
        },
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

internal fun visualizerClipsToShapedCanvasInStereo(modeId: String): Boolean =
    FoliaVisualizerMode.entries.firstOrNull { it.id.equals(modeId, ignoreCase = true) }
        ?.clipsToShapedCanvasInStereo ?: false

internal fun buildSpatialFixesCss(
    transparent: Boolean,
    isCompanion: Boolean,
    chromeVisible: Boolean,
    modeId: String = "",
    spatialSplitDecor: Boolean = false,
    @Suppress("UNUSED_PARAMETER") zDepthDp: Float = 0f,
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
    monetPortraitStyle: MonetPortraitStyle = MonetPortraitStyle.GALLERY_RECT,
    monetMirrorLayout: Boolean = false,
    animationIntensity: String = "normal",
    monetDescriptionAlways: Boolean = false,
    stageSceneMode: FoliaStageSceneMode = FoliaStageSceneMode.NONE,
): String = buildSpatialFixesCss(
    spec = WebSurfaceSpec(
        transparent = transparent,
        isCompanion = isCompanion,
        chromeVisible = chromeVisible,
        modeId = modeId,
        spatialSplitDecor = spatialSplitDecor,
        stageWidthDp = stageWidthDp,
        stageHeightDp = stageHeightDp,
        windowWidthDp = windowWidthDp,
        windowHeightDp = windowHeightDp,
        stageStartDp = stageStartDp,
        stageTopDp = stageTopDp,
        stageEndDp = stageEndDp,
        stageBottomDp = stageBottomDp,
        isDaylight = isDaylight,
        daylightBgHex = daylightBgHex,
        monetShowPortrait = monetShowPortrait,
        monetPortraitStyle = monetPortraitStyle,
        monetMirrorLayout = monetMirrorLayout,
        animationIntensity = animationIntensity,
        monetDescriptionAlways = monetDescriptionAlways,
        stageSceneMode = stageSceneMode,
    ),
    stageRevealAlpha = stageRevealAlpha,
    frustumScale = frustumScale,
)

internal fun buildSpatialFixesCss(
    spec: WebSurfaceSpec,
    stageRevealAlpha: Float = 1f,
    frustumScale: Float = 1f,
): String {
    val transparent = spec.transparent
    val isCompanion = spec.isCompanion
    val chromeVisible = spec.chromeVisible
    val modeId = spec.modeId
    val spatialSplitDecor = spec.spatialSplitDecor
    val stageWidthDp = spec.stageWidthDp
    val stageHeightDp = spec.stageHeightDp
    val windowWidthDp = spec.windowWidthDp
    val windowHeightDp = spec.windowHeightDp
    val stageStartDp = spec.stageStartDp
    val stageTopDp = spec.stageTopDp
    val stageEndDp = spec.stageEndDp
    val stageBottomDp = spec.stageBottomDp
    val isDaylight = spec.isDaylight
    val daylightBgHex = spec.daylightBgHex
    val monetShowPortrait = spec.monetShowPortrait
    val monetPortraitStyle = spec.monetPortraitStyle
    val monetMirrorLayout = spec.monetMirrorLayout
    val animationIntensity = spec.animationIntensity
    val monetDescriptionAlways = spec.monetDescriptionAlways
    val stageSceneMode = spec.stageSceneMode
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

        val isShapedScene = stageSceneMode.isShapedMask
        val fullFieldClip = visualizerClipsToShapedCanvasInStereo(modeId) || !transparent
        val stereoSoftOverflow = !isCompanion && spatialSplitDecor && transparent && modeId == "fume"
        val stereoSoftOverflowCss = if (stereoSoftOverflow) {
            val rightDrawerOpen = stageEndDp > stageStartDp + 60f
            val bleedL = 24f
            val bleedT = 20f
            val bleedR = if (rightDrawerOpen) 8f else 24f
            val bleedB = 22f
            val featheredMask = StageSceneGeometry.buildStageSceneFeatheredMaskCss(
                mode = stageSceneMode,
                stageWidthDp = stageWidthDp,
                stageHeightDp = stageHeightDp,
                bleedLeftPx = bleedL,
                bleedTopPx = bleedT,
                bleedRightPx = bleedR,
                bleedBottomPx = bleedB,
            )
            "#root > div.overflow-hidden > :not([data-now-playing-card]) { " +
                "position: absolute !important; " +
                "left: -${bleedL.roundToInt()}px !important; " +
                "top: -${bleedT.roundToInt()}px !important; " +
                "right: -${bleedR.roundToInt()}px !important; " +
                "bottom: -${bleedB.roundToInt()}px !important; " +
                "width: auto !important; " +
                "height: auto !important; " +
                "overflow: hidden !important; " +
                "clip-path: none !important; " +
                "-webkit-clip-path: none !important; " +
                "transform: none !important; " +
                "mask-image: $featheredMask !important; " +
                "-webkit-mask-image: $featheredMask !important; " +
                "mask-size: 100% 100% !important; " +
                "-webkit-mask-size: 100% 100% !important; " +
                "mask-repeat: no-repeat !important; " +
                "-webkit-mask-repeat: no-repeat !important; " +
                "}\n"
        } else {
            null
        }
        // On shaped canvases (心形 / 圆形):
        // - Full-field lighting/canvas styles (`绘光/浮名/花火/商籁/隐喻/雾笺/凝彩/调谐/町景`) ALWAYS clip cleanly
        //   to the EXACT 100%-scale Heart/Circle contour (never cut off at an ugly outer rectangle, never shrunk!),
        //   except `绘光`/`浮名` in stereo mode which feather softly with a slight bleed outside the silhouette.
        // - Discrete spatial styles (`群唱/莫奈/云阶/回环/时计/流光/倾诉/心象/静止`) break out UNCLIPPED when
        //   stereo (`spatialSplitDecor == true`), and clip to the EXACT 100%-scale Heart/Circle when flat 2D!
        // - In ALL cases, `#root` and `#root > div.overflow-hidden` remain `background: transparent` + `overflow: visible`
        //   so ZERO pure-black exterior rectangle ever appears AND `[data-now-playing-card]` is NEVER clipped!
        val shouldClipVisualizer = isShapedScene && !stereoSoftOverflow && (!spatialSplitDecor || fullFieldClip)
        val sceneClipCss = if (shouldClipVisualizer) {
            StageSceneGeometry.buildStageSceneCssClipPath(
                mode = stageSceneMode,
                stageWidthDp = stageWidthDp,
                stageHeightDp = stageHeightDp,
            )
        } else {
            null
        }
        val opStr = "%.3f".format(java.util.Locale.US, stageRevealAlpha.coerceIn(0f, 1f))
        val scaleStr = "%.4f".format(java.util.Locale.US, frustumScale.coerceIn(0.85f, 1.10f))

        if (isShapedScene) {
            val modShapeClip = StageSceneGeometry.buildStageSceneCssClipPath(
                mode = stageSceneMode,
                stageWidthDp = stageWidthDp,
                stageHeightDp = stageHeightDp,
            )
            val modHostCss = if (modShapeClip != null) {
                "#root > [data-folium-host] { clip-path: $modShapeClip !important; -webkit-clip-path: $modShapeClip !important; overflow: hidden !important; }\n"
            } else {
                ""
            }
            val visualizerChildCss = when {
                stereoSoftOverflowCss != null -> stereoSoftOverflowCss
                sceneClipCss != null -> {
                    val childBg = if (transparent) {
                        "background: transparent !important; background-color: transparent !important; "
                    } else {
                        "background: $fallbackBgHex !important; background-color: $fallbackBgHex !important; "
                    }
                    // Apply `clip-path` strictly on the un-transformed 100% × 100% visualizer host (`<Kv />`),
                    // keeping `[data-now-playing-card]` unclipped and matching Plane 0's Heart/Circle 1:1!
                    val innerDiscreteHeartNudge = if (stageSceneMode == FoliaStageSceneMode.HEART_PULSE && !fullFieldClip) {
                        "#root > div.overflow-hidden > :not([data-now-playing-card]) [data-visualizer-style] { transform: translateY(3%) scale(0.86) !important; transform-origin: 50% 50% !important; }\n"
                    } else {
                        ""
                    }
                    "#root > div.overflow-hidden > :not([data-now-playing-card]) { width: 100% !important; height: 100% !important; transform: none !important; overflow: hidden !important; isolation: isolate !important; contain: paint !important; clip-path: $sceneClipCss !important; -webkit-clip-path: $sceneClipCss !important; $childBg}\n" +
                        innerDiscreteHeartNudge
                }
                else -> {
                    val breakoutTransform = when (stageSceneMode) {
                        FoliaStageSceneMode.HEART_PULSE -> "transform: translateY(1.5%) scale(0.90) !important; transform-origin: 50% 50% !important; "
                        FoliaStageSceneMode.VINYL_OCULAR -> "transform: scale(0.94) !important; transform-origin: 50% 50% !important; "
                        FoliaStageSceneMode.NONE -> ""
                    }
                    "#root > div.overflow-hidden > :not([data-now-playing-card]) { width: 100% !important; height: 100% !important; overflow: visible !important; clip-path: none !important; -webkit-clip-path: none !important; $breakoutTransform}\n"
                }
            }

            val nowPlayingCardCss = if (fullFieldClip) {
                // Keep NowPlaying toast cleanly centered inside the Circle/Heart silhouette when native clipping is active.
                "#root [data-now-playing-card] { left: 50% !important; right: auto !important; top: auto !important; bottom: 48px !important; transform: translateX(-50%) !important; max-width: calc(100% - 120px) !important; }\n"
            } else {
                "#root [data-now-playing-card] { left: auto !important; right: 28px !important; top: auto !important; bottom: 22px !important; max-width: calc(100% - 56px) !important; }\n"
            }
            sb.append(
                "html, body { background: transparent !important; background-color: transparent !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; }\n" +
                    "body { opacity: var(--folia-stage-reveal, $opStr); }\n" +
                    "#root { position: fixed !important; left: $leftPct% !important; top: $topPct% !important; right: $rightPct% !important; bottom: $botPct% !important; width: auto !important; height: auto !important; overflow: visible !important; border-radius: 0px !important; clip-path: none !important; -webkit-clip-path: none !important; background: transparent !important; background-color: transparent !important; transform: scale(calc(var(--folia-frustum-scale, $scaleStr) * var(--folia-beat-scale, 1))) !important; transform-origin: 50% 50% !important; }\n" +
                    "#root > div.overflow-hidden { position: relative !important; width: 100% !important; height: 100% !important; transform: none !important; overflow: visible !important; clip-path: none !important; -webkit-clip-path: none !important; background: transparent !important; background-color: transparent !important; zoom: 1 !important; }\n" +
                    visualizerChildCss +
                    modHostCss +
                    nowPlayingCardCss,
            )
        } else {
            val radiusPx = if (!spatialSplitDecor || modeId == "tempera") "26px" else "0px"
            val rootOverflow = if (spatialSplitDecor) "visible" else "hidden"
            val innerOverflow = if (spatialSplitDecor) "visible" else "hidden"
            val bgCol = if (transparent) "transparent" else fallbackBgHex
            sb.append(
                "html, body { background: transparent !important; background-color: transparent !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; }\n" +
                    "body { opacity: var(--folia-stage-reveal, $opStr); }\n" +
                    "#root { position: fixed !important; left: $leftPct% !important; top: $topPct% !important; right: $rightPct% !important; bottom: $botPct% !important; width: auto !important; height: auto !important; overflow: $rootOverflow !important; border-radius: $radiusPx !important; background: var(--folia-root-bg, $bgCol) !important; transform: scale(calc(var(--folia-frustum-scale, $scaleStr) * var(--folia-beat-scale, 1))) !important; transform-origin: 50% 50% !important; }\n" +
                    "#root > div.overflow-hidden { position: relative !important; width: 100% !important; height: 100% !important; overflow: $innerOverflow !important; zoom: 1 !important; }\n" +
                    (stereoSoftOverflowCss ?: "") +
                    "#root > [data-folium-host] { border-radius: 26px !important; overflow: hidden !important; }\n" +
                    "#root [data-now-playing-card] { left: auto !important; right: 28px !important; top: auto !important; bottom: 22px !important; max-width: calc(100% - 56px) !important; }\n",
            )
        }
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
        val monetScope = "[data-visualizer-style=\"monet\"]"
        if (isCompanion) {
            val bottomClearPx = if (chromeVisible) 68 else 22
            // Double insurance: hide Monet's bottom audio waveform bar completely in Companion floating lyrics
            sb.append(
                "$monetScope div.absolute.bottom-0.z-20.h-10 { display: none !important; }\n",
            )
            if (monetShowPortrait) {
                // Companion Monet bespoke back-to-back layout:
                // Default (!mirror): Album portrait brick on the LEFT + left-aligned lyrics on the RIGHT,
                // height-matched to the brick and optically centered above the bottom capsule.
                // Mirrored (mirror): Right-aligned lyrics on the LEFT + album portrait brick on the RIGHT.
                val rowDir = if (monetMirrorLayout) "row" else "row-reverse"
                val brickW: Int
                val brickH: Int
                if (monetPortraitStyle == MonetPortraitStyle.SQUARE) {
                    brickW = (safeH * 0.56f).roundToInt().coerceIn(272, 304)
                    brickH = brickW
                } else {
                    brickW = (safeH * 0.45f).roundToInt().coerceIn(220, 244)
                    brickH = (brickW / 0.74f).roundToInt()
                }
                val lyricsW = (safeW * 0.35f).roundToInt().coerceIn(360, 424)
                val clusterMaxW = (brickW + lyricsW + 40).coerceAtMost((safeW * 0.90f).roundToInt())
                // Left-aligned lines inside lyricsW occupy ~65–75% of column width visually; nudge gently
                // toward the lyrics side so the visual center of mass sits dead-center over the playback bar.
                val opticalShiftPx = if (monetMirrorLayout) -32 else 36
                val lyricsTopNudgePx = if (monetPortraitStyle == MonetPortraitStyle.SQUARE) 10 else 14
                val rowSel = "$monetScope div.relative.z-10.overflow-hidden > div.flex.h-full.w-full.items-center:has(.group\\/monet-cover)"
                sb.append(
                    "$rowSel { " +
                        "flex-direction: $rowDir !important; " +
                        "justify-content: center !important; " +
                        "align-items: center !important; " +
                        "gap: 32px !important; " +
                        "width: 100% !important; " +
                        "max-width: ${clusterMaxW}px !important; " +
                        "margin-left: auto !important; " +
                        "margin-right: auto !important; " +
                        "padding: 10px 20px ${bottomClearPx}px 20px !important; " +
                        "transform: translateX(${opticalShiftPx}px) !important; " +
                        "box-sizing: border-box !important; " +
                        "}\n" +
                        "$rowSel > div:has(.group\\/monet-cover) { " +
                        "position: relative !important; " +
                        "z-index: 3 !important; " +
                        "display: flex !important; " +
                        "flex: 0 0 ${brickW}px !important; " +
                        "width: ${brickW}px !important; " +
                        "padding: 0 !important; " +
                        "justify-content: center !important; " +
                        "align-items: center !important; " +
                        "}\n" +
                        "$rowSel > div:has(.group\\/monet-cover) > div.relative.w-full { " +
                        "max-width: 100% !important; " +
                        "width: 100% !important; " +
                        "}\n" +
                        "$monetScope .group\\/monet-cover { " +
                        "width: 100% !important; " +
                        "margin-left: 0 !important; " +
                        "margin-right: 0 !important; " +
                        "}\n" +
                        "$rowSel > div.flex-1 { " +
                        "position: relative !important; " +
                        "z-index: 2 !important; " +
                        "flex: 0 1 ${lyricsW}px !important; " +
                        "width: ${lyricsW}px !important; " +
                        "max-width: ${lyricsW}px !important; " +
                        "height: ${brickH}px !important; " +
                        "max-height: ${brickH}px !important; " +
                        "justify-content: flex-start !important; " +
                        "padding: ${lyricsTopNudgePx}px 0 0 0 !important; " +
                        "box-sizing: border-box !important; " +
                        "}\n" +
                        "$rowSel > div.flex-1 > div:last-of-type { " +
                        "flex: 1 1 0px !important; " +
                        "min-height: 0 !important; " +
                        "display: flex !important; " +
                        "flex-direction: column !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.relative.select-none.overflow-hidden { " +
                        "flex: 1 1 0px !important; " +
                        "min-height: 0 !important; " +
                        "height: 100% !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.mb-3 { " +
                        "margin-bottom: 4px !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.mb-6.flex.flex-col { " +
                        "margin-bottom: 6px !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.line-clamp-2.font-semibold { " +
                        "font-size: clamp(1.25rem, 2.3vw, 1.95rem) !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.h-14.w-px.rounded-full { " +
                        "height: 12px !important; " +
                        "}\n",
                )
                if (animationIntensity != "chaotic") {
                    val amp = if (animationIntensity == "calm") 0.40f else 0.65f
                    val fx = "%.1f".format(java.util.Locale.US, 4.5f * amp)
                    val fy = "%.1f".format(java.util.Locale.US, 10f * amp)
                    val fr = "%.2f".format(java.util.Locale.US, 0.75f * amp)
                    sb.append(
                        "@keyframes foliaMonetFloat { " +
                            "0%, 100% { transform: translate3d(0px, 0px, 0px) rotate(0deg); } " +
                            "25% { transform: translate3d(-${fx}px, -${fy}px, 0px) rotate(${fr}deg); } " +
                            "75% { transform: translate3d(${fx}px, ${fy}px, 0px) rotate(-${fr}deg); } " +
                            "}\n" +
                            "$monetScope .group\\/monet-cover { animation: foliaMonetFloat 9s ease-in-out 0.2s infinite !important; will-change: transform; }\n",
                    )
                }
            } else {
                // Companion Monet with portrait explicitly hidden: center the lyric block cleanly.
                val outerPadPx = (safeW * 0.08f).roundToInt().coerceIn(72, 110)
                val monetRailMaxPx = (safeH * 0.52f).roundToInt().coerceIn(196, 270)
                sb.append(
                    "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] { " +
                        "padding-left: ${outerPadPx}px !important; " +
                        "padding-right: ${outerPadPx}px !important; " +
                        "padding-top: 20px !important; " +
                        "padding-bottom: ${bottomClearPx}px !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.relative.select-none.overflow-hidden { " +
                        "height: clamp(190px, ${monetRailMaxPx}px, ${monetRailMaxPx}px) !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.mb-6.flex.flex-col { " +
                        "margin-bottom: 12px !important; " +
                        "}\n" +
                        "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.h-14.w-px.rounded-full { " +
                        "height: 20px !important; " +
                        "}\n",
                )
            }
        } else {
            val baseOuterPx = (safeW * 0.082f).coerceIn(96f, 120f)
            // Keep Monet gallery margins invariant across flat and stereo modes (Plane 2 is frustum-locked),
            // and relax right-side reservation to symmetric padding when the portrait frame is hidden.
            val outerPadPx = baseOuterPx.roundToInt()
            val innerPadPx = when {
                spatialSplitDecor && monetShowPortrait ->
                    ((maxOf(safeW, 1320f) * 0.28f + 28f).roundToInt()).coerceIn(380, 456).coerceAtMost((safeW * 0.46f).roundToInt())
                transparent || !monetShowPortrait -> outerPadPx
                else -> 44
            }
            val vTopPx = 52
            val vBotPx = 48
            val monetRailMaxPx = (safeH * 0.48f).roundToInt().coerceIn(236, 320)
            sb.append(
                "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"]:not([data-monet-mirrored]) { " +
                    "padding-left: ${outerPadPx}px !important; " +
                    "padding-right: ${innerPadPx}px !important; " +
                    "padding-top: ${vTopPx}px !important; " +
                    "padding-bottom: ${vBotPx}px !important; " +
                    "}\n",
            )
            sb.append(
                "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"][data-monet-mirrored] { " +
                    "padding-left: ${innerPadPx}px !important; " +
                    "padding-right: ${outerPadPx}px !important; " +
                    "padding-top: ${vTopPx}px !important; " +
                    "padding-bottom: ${vBotPx}px !important; " +
                    "}\n",
            )
            // Constrain Monet's lyric rail to the framed stage height (instead of 52vh of full WebView)
            // so artist/title ("宇多田光") never crowd the top border.
            sb.append(
                "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.relative.select-none.overflow-hidden { " +
                    "height: clamp(210px, ${monetRailMaxPx}px, ${monetRailMaxPx}px) !important; " +
                    "}\n",
            )
            sb.append(
                "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.mb-6.flex.flex-col { " +
                    "margin-bottom: 14px !important; " +
                    "}\n",
            )
            // Detach the auto-hidden description pill's `mt-auto` from flex flow so the artist/title/lyrics
            // block centers cleanly vertically instead of being shoved into the top-left corner.
            sb.append(
                "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div[class*=\"group/monet-description\"] { " +
                    "position: absolute !important; " +
                    "bottom: 24px !important; " +
                    "margin-top: 0 !important; " +
                    "padding-top: 0 !important; " +
                    (if (monetDescriptionAlways) "opacity: 0.96 !important; visibility: visible !important; " else "") +
                    "}\n",
            )
            if (monetDescriptionAlways) {
                sb.append(
                    "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div[class*=\"group/monet-description\"] > div { " +
                        "opacity: 1 !important; visibility: visible !important; " +
                        "}\n",
                )
            }
            sb.append(
                "$monetScope div.flex-1.flex-col.justify-center[class*=\"2xl:px-20\"] div.h-14.w-px.rounded-full { " +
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
                        "$monetScope .group\\/monet-cover { animation: foliaMonetFloat 9s ease-in-out 0.2s infinite !important; will-change: transform; }\n",
                )
            }
        }
    }
    if (modeId == "partita") {
        // Upstream `useOverlapFit` computes usable bounds from `div.relative.z-10.w-full.p-8`'s client box minus padding.
        // Generous symmetric horizontal/vertical inset ensures staggered chunks (±56px), active word scale pop, and
        // staircase guide-lines (`-16px .. +20px`) stay cleanly inside the XR stage without clipping or truncation.
        // Slightly wider inline padding on `[data-overlap-fit-row]` also keeps guide-lines wider than scaled edge words.
        val hPad = if (isCompanion) "11%" else "13%"
        val vPad = if (isCompanion) "5%" else "6%"
        sb.append(
            "#root div.relative.z-10.w-full.p-8 { padding-left: $hPad !important; padding-right: $hPad !important; padding-top: $vPad !important; padding-bottom: $vPad !important; box-sizing: border-box !important; }\n" +
                "#root [data-overlap-fit-line] { max-width: 100% !important; margin-left: auto !important; margin-right: auto !important; box-sizing: border-box !important; }\n" +
                "#root [data-overlap-fit-row] { padding-left: 0.9rem !important; padding-right: 0.9rem !important; }\n",
        )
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
    if (modeId == "cappella") {
        if (!isCompanion) {
            val (colMaxW, rowMaxW) = when (stageSceneMode) {
                FoliaStageSceneMode.NONE -> "min(680px, 74%)" to "82%"
                FoliaStageSceneMode.HEART_PULSE -> "min(510px, 60%)" to "88%"
                FoliaStageSceneMode.VINYL_OCULAR -> "min(480px, 56%)" to "88%"
            }
            sb.append(
                "[data-visualizer-style=\"cappella\"] div.max-w-4xl { max-width: $colMaxW !important; margin-left: auto !important; margin-right: auto !important; }\n" +
                    "[data-visualizer-style=\"cappella\"] div.max-w-4xl > div > div { max-width: $rowMaxW !important; }\n",
            )
        }
        // Eliminate Cappella's 0.2s Framer Motion width-tween vs char-reveal race (which briefly wrapped
        // incoming glyphs onto a clipped 2nd line before snapping back to line 1!) on BOTH Main Stage and
        // Companion, scoped strictly to text bubbles (`:has(> div.rounded-3xl)`) so emo stickers stay intact.
        sb.append(
            "[data-visualizer-style=\"cappella\"] div.max-w-4xl > div > div > div.relative.shrink-0:has(> div.rounded-3xl) { width: fit-content !important; max-width: calc(100% - 52px) !important; height: auto !important; }\n" +
                "[data-visualizer-style=\"cappella\"] div.max-w-4xl > div > div > div.relative.shrink-0 > div.rounded-3xl { width: auto !important; max-width: 100% !important; height: auto !important; }\n",
        )
    }
    if (modeId == "claddagh") {
        if (isCompanion) {
            sb.append(
                "#root > div.overflow-hidden, #root > div.overflow-hidden > :not([data-now-playing-card]), #root > div.overflow-hidden > :not([data-now-playing-card]) .overflow-hidden { overflow: visible !important; }\n",
            )
        } else if (!stageSceneMode.isShapedMask || spatialSplitDecor) {
            // Widen Claddagh (`回环`) lyric render bounds horizontally beyond `#root` (which shrinks under
            // `frustumScale` to ~1193dp while the `-20°` planetary orbit ring spans ~1304dp!).
            // When the right drawer is closed, remove clip-path completely so lyrics render across the full
            // `1380dp` WebView runway (`±690dp` > `±643.5dp` orbit ring apices + wide glyphs & glow halos).
            // When the right drawer is open (`stageEndDp > stageStartDp + 60`), keep full left expansion
            // (`-96px`) and retract right side to `-44px` to match the ring without bleeding behind the drawer.
            val rightDrawerOpen = stageEndDp > stageStartDp + 60f
            val clipRule = if (rightDrawerOpen) {
                "clip-path: inset(-96px -44px -96px -96px) !important; -webkit-clip-path: inset(-96px -44px -96px -96px) !important;"
            } else {
                "clip-path: none !important; -webkit-clip-path: none !important;"
            }
            sb.append(
                "#root, #root > div.overflow-hidden, #root > div.overflow-hidden > :not([data-now-playing-card]), #root > div.overflow-hidden > :not([data-now-playing-card]) .overflow-hidden { overflow: visible !important; }\n" +
                    "#root > div.overflow-hidden > :not([data-now-playing-card]) { $clipRule }\n",
            )
        } else {
            // Shaped canvas in flat 2D: outer host keeps exact Heart/Circle clip-path, while inner
            // Claddagh wrapper unlocks overflow so characters aren't prematurely cut before the shape rim.
            sb.append(
                "#root > div.overflow-hidden > :not([data-now-playing-card]) .overflow-hidden { overflow: visible !important; }\n",
            )
        }
        if (!spatialSplitDecor) {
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
    }
    return sb.toString()
}
