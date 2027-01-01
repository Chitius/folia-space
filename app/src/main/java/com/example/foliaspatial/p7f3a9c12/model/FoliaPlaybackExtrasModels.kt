package com.example.foliaspatial.p7f3a9c12.model

import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Exact 10-band graphic equalizer center frequencies matching Desktop `folia-major v0.8.4`.
 */
val EQ_BAND_FREQUENCIES_HZ: List<Int> = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
val EQ_BAND_LABELS: List<String> = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
val PLAYBACK_SPEED_PRESETS: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f)

enum class AudioEffectParamId(
    val id: String,
    val label: String,
    val min: Float,
    val max: Float,
    val neutral: Float,
    val isLogScale: Boolean = false,
    val isHzUnit: Boolean = false,
    val addsNoise: Boolean = false,
) {
    HIGHPASS("highpass", "低频截止", 20f, 2000f, 20f, isLogScale = true, isHzUnit = true),
    LOWPASS("lowpass", "高频截止", 500f, 20000f, 20000f, isLogScale = true, isHzUnit = true),
    DRIVE("drive", "饱和失真", 0f, 1f, 0f),
    CRUSH("crush", "比特降质", 0f, 1f, 0f, addsNoise = true),
    WOW("wow", "抖晃", 0f, 1f, 0f),
    NOISE("noise", "黑胶噪声", 0f, 1f, 0f, addsNoise = true),
    WIDTH("width", "立体声宽度", 0f, 2f, 1f),
    SPACE("space", "空间混响", 0f, 1f, 0f),
    PUNCH("punch", "动态压缩", 0f, 1f, 0f);

    fun clamp(value: Float): Float =
        if (value.isFinite()) value.coerceIn(min, max) else neutral

    fun valueToFraction(value: Float): Float {
        val c = clamp(value)
        return if (isLogScale) {
            val lo = ln(min.toDouble())
            val hi = ln(max.toDouble())
            ((ln(c.toDouble()) - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
        } else {
            ((c - min) / (max - min)).coerceIn(0f, 1f)
        }
    }

    fun fractionToValue(fraction: Float): Float {
        val f = fraction.coerceIn(0f, 1f)
        return if (isLogScale) {
            val lo = ln(min.toDouble())
            val hi = ln(max.toDouble())
            exp(lo + f.toDouble() * (hi - lo)).roundToInt().toFloat().coerceIn(min, max)
        } else {
            val raw = min + f * (max - min)
            ((raw * 100f).roundToInt() / 100f).coerceIn(min, max)
        }
    }

    fun formatValue(value: Float): String {
        val c = clamp(value)
        return if (isHzUnit) {
            if (c >= 1000f) "%.1f kHz".format(c / 1000f) else "${c.roundToInt()} Hz"
        } else {
            "${(c * 100f).roundToInt()}%"
        }
    }
}

/**
 * Post-EQ audio effect chain parameters aligned verbatim with Desktop `folia-major v0.8.4`.
 */
data class AudioEffectChainParams(
    val highpassHz: Float = 20f,
    val lowpassHz: Float = 20000f,
    val drive: Float = 0f,
    val crush: Float = 0f,
    val wow: Float = 0f,
    val noise: Float = 0f,
    val width: Float = 1f,
    val space: Float = 0f,
    val punch: Float = 0f,
) {
    fun get(param: AudioEffectParamId): Float = when (param) {
        AudioEffectParamId.HIGHPASS -> highpassHz
        AudioEffectParamId.LOWPASS -> lowpassHz
        AudioEffectParamId.DRIVE -> drive
        AudioEffectParamId.CRUSH -> crush
        AudioEffectParamId.WOW -> wow
        AudioEffectParamId.NOISE -> noise
        AudioEffectParamId.WIDTH -> width
        AudioEffectParamId.SPACE -> space
        AudioEffectParamId.PUNCH -> punch
    }

    fun withParam(param: AudioEffectParamId, rawValue: Float): AudioEffectChainParams {
        val v = param.clamp(rawValue)
        return when (param) {
            AudioEffectParamId.HIGHPASS -> copy(highpassHz = v)
            AudioEffectParamId.LOWPASS -> copy(lowpassHz = v)
            AudioEffectParamId.DRIVE -> copy(drive = v)
            AudioEffectParamId.CRUSH -> copy(crush = v)
            AudioEffectParamId.WOW -> copy(wow = v)
            AudioEffectParamId.NOISE -> copy(noise = v)
            AudioEffectParamId.WIDTH -> copy(width = v)
            AudioEffectParamId.SPACE -> copy(space = v)
            AudioEffectParamId.PUNCH -> copy(punch = v)
        }
    }

    fun activeEffectCount(): Int = AudioEffectParamId.entries.count { param ->
        kotlin.math.abs(get(param) - param.neutral) > if (param.isHzUnit) 1f else 0.005f
    }

    fun sanitized(): AudioEffectChainParams = AudioEffectChainParams(
        highpassHz = AudioEffectParamId.HIGHPASS.clamp(highpassHz),
        lowpassHz = AudioEffectParamId.LOWPASS.clamp(lowpassHz),
        drive = AudioEffectParamId.DRIVE.clamp(drive),
        crush = AudioEffectParamId.CRUSH.clamp(crush),
        wow = AudioEffectParamId.WOW.clamp(wow),
        noise = AudioEffectParamId.NOISE.clamp(noise),
        width = AudioEffectParamId.WIDTH.clamp(width),
        space = AudioEffectParamId.SPACE.clamp(space),
        punch = AudioEffectParamId.PUNCH.clamp(punch),
    )

    companion object {
        val NEUTRAL = AudioEffectChainParams()
    }
}

data class AudioEqCustomSlot(
    val bandGainsDb: List<Float> = List(EQ_BAND_FREQUENCIES_HZ.size) { 0f },
    val effects: AudioEffectChainParams = AudioEffectChainParams.NEUTRAL,
)

/**
 * 8 exact presets aligned with Desktop `folia-major v0.8.4`:
 * 水平 / Lo-Fi / 收音机 / 大厅 / 人声 / 低音增强 / 自定义 1 / 自定义 2.
 */
enum class AudioEqPreset(
    val id: String,
    val displayName: String,
    val bandGainsDb: List<Float>,
    val effects: AudioEffectChainParams = AudioEffectChainParams.NEUTRAL,
    val isCustomSlot: Boolean = false,
    val customSlotIndex: Int = -1,
) {
    FLAT(
        id = "flat",
        displayName = "水平",
        bandGainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        effects = AudioEffectChainParams.NEUTRAL,
    ),
    LOFI(
        id = "lofi",
        displayName = "Lo-Fi",
        bandGainsDb = listOf(-4f, -2f, 0f, 2f, 3f, 2f, 0f, -3f, -7f, -10f),
        effects = AudioEffectChainParams(
            highpassHz = 90f,
            lowpassHz = 6000f,
            drive = 0.28f,
            crush = 0.45f,
            wow = 0.32f,
            noise = 0.22f,
            width = 0.70f,
            space = 0.16f,
            punch = 0.40f,
        ),
    ),
    RADIO(
        id = "radio",
        displayName = "收音机",
        bandGainsDb = listOf(-12f, -8f, -3f, 2f, 4f, 4f, 2f, -3f, -8f, -12f),
        effects = AudioEffectChainParams(
            highpassHz = 420f,
            lowpassHz = 3800f,
            drive = 0.42f,
            crush = 0.30f,
            wow = 0.10f,
            noise = 0.20f,
            width = 0.12f,
            space = 0f,
            punch = 0.60f,
        ),
    ),
    HALL(
        id = "hall",
        displayName = "大厅",
        bandGainsDb = listOf(1f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 0f),
        effects = AudioEffectChainParams(
            lowpassHz = 16000f,
            width = 1.30f,
            space = 0.55f,
            punch = 0.15f,
        ),
    ),
    VOCAL(
        id = "vocal",
        displayName = "人声",
        bandGainsDb = listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 1f, 0f, -1f),
        effects = AudioEffectChainParams(
            highpassHz = 110f,
            width = 0.90f,
            space = 0.08f,
            punch = 0.35f,
        ),
    ),
    BASS(
        id = "bass",
        displayName = "低音增强",
        bandGainsDb = listOf(6f, 5f, 3f, 1f, 0f, -1f, -1f, 0f, 1f, 2f),
        effects = AudioEffectChainParams(
            drive = 0.10f,
            width = 1.15f,
            punch = 0.45f,
        ),
    ),
    CUSTOM_1(
        id = "custom1",
        displayName = "自定义 1",
        bandGainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        effects = AudioEffectChainParams.NEUTRAL,
        isCustomSlot = true,
        customSlotIndex = 0,
    ),
    CUSTOM_2(
        id = "custom2",
        displayName = "自定义 2",
        bandGainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        effects = AudioEffectChainParams.NEUTRAL,
        isCustomSlot = true,
        customSlotIndex = 1,
    );

    companion object {
        fun fromId(id: String?): AudioEqPreset = when (id?.trim()?.lowercase()) {
            "custom", "tape", "vinyl", "pop", "classical", "electronic", "night" -> CUSTOM_1
            else -> entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FLAT
        }
    }
}

data class AudioEqState(
    val enabled: Boolean = false,
    val preset: AudioEqPreset = AudioEqPreset.FLAT,
    val bandGainsDb: List<Float> = List(EQ_BAND_FREQUENCIES_HZ.size) { 0f },
    val effects: AudioEffectChainParams = AudioEffectChainParams.NEUTRAL,
    val customSlots: List<AudioEqCustomSlot> = listOf(AudioEqCustomSlot(), AudioEqCustomSlot()),
) {
    fun normalizedBands(): List<Float> = List(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
        bandGainsDb.getOrElse(idx) { 0f }.let { if (it.isFinite()) it.coerceIn(-12f, 12f) else 0f }
    }
}

enum class MonetDescriptionMode(
    val id: String,
    val displayName: String,
) {
    AUTO("auto", "自动"),
    ALWAYS("always", "常驻"),
    HIDDEN("hidden", "隐藏");

    companion object {
        fun fromId(id: String?): MonetDescriptionMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

data class SongNoteRecord(
    val trackId: String,
    val note: String,
    val tags: List<String> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Spatial Stage Scene ("场景") — orthogonal 3rd axis parallel to Lyric Style and Background Type.
 * Governs the physical/spatial silhouette of the stage canvas itself (`矩形 / 心形 / 圆形`).
 */
enum class FoliaStageSceneMode(
    val id: String,
    val shortLabel: String,
    val displayName: String,
    val description: String,
    val safeLyricScale: Float = 1.0f,
    val isShapedMask: Boolean = false,
) {
    NONE(
        id = "none",
        shortLabel = "矩形",
        displayName = "矩形",
        description = "标准圆角矩形空间画布，支持低频律动与轮廓流光",
        safeLyricScale = 1.0f,
    ),
    HEART_PULSE(
        id = "heart",
        shortLabel = "心形",
        displayName = "心形",
        description = "圆润心形空间视窗，随真实鼓点弹性搏动",
        safeLyricScale = 0.88f,
        isShapedMask = true,
    ),
    VINYL_OCULAR(
        id = "vinyl",
        shortLabel = "圆形",
        displayName = "圆形",
        description = "纯净正圆空间视窗，随音乐节拍轻柔呼吸",
        safeLyricScale = 0.84f,
        isShapedMask = true,
    );

    companion object {
        fun fromId(id: String?): FoliaStageSceneMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

/**
 * Verified real audio track specification probed from the active local file header (`MediaExtractor`)
 * or active `MediaPlayer.trackInfo` + stream URL metadata. Never fabricates unverified bitrates.
 */
data class AudioStreamSpec(
    val codecLabel: String,
    val tierLabel: String,
    val sampleRateHz: Int? = null,
    val bitrateKbps: Int? = null,
    val channelCount: Int? = null,
    val bitDepth: Int? = null,
    val isLossless: Boolean = false,
    val isTrialPreview: Boolean = false,
    val sourceLabel: String = "",
) {
    fun formattedSampleRate(): String {
        val sr = sampleRateHz?.takeIf { it > 0 } ?: return "—"
        return if (sr % 1000 == 0) {
            "${sr / 1000} kHz"
        } else {
            "%.1f kHz".format(sr / 1000.0)
        }
    }

    fun formattedBitrate(): String {
        val br = bitrateKbps?.takeIf { it > 0 } ?: return "—"
        return "$br kbps"
    }

    fun formattedChannels(): String = when (channelCount) {
        1 -> "单声道"
        2 -> "立体声"
        null -> "—"
        else -> "${channelCount}声道"
    }

    fun compactSummaryLine(): String {
        val parts = mutableListOf(codecLabel)
        sampleRateHz?.takeIf { it > 0 }?.let { parts += formattedSampleRate() }
        bitDepth?.takeIf { it > 0 }?.let { parts += "${it}-bit" }
        bitrateKbps?.takeIf { it > 0 }?.let { parts += formattedBitrate() }
        channelCount?.takeIf { it > 0 }?.let { parts += formattedChannels() }
        return parts.joinToString(" · ")
    }

    companion object {
        fun resolveFromMetadata(
            mimeType: String?,
            pathOrUrl: String?,
            sourceType: MusicSourceType,
            requestedQuality: OnlineAudioQuality,
            sampleRateHz: Int? = null,
            bitrateKbps: Int? = null,
            channelCount: Int? = null,
            bitDepth: Int? = null,
            isTrialPreview: Boolean = false,
        ): AudioStreamSpec {
            val mime = mimeType?.trim()?.lowercase().orEmpty()
            val ref = pathOrUrl?.trim()?.lowercase().orEmpty()

            val codec = when {
                mime.contains("flac") || ref.contains(".flac") || ref.contains("/f000") -> "FLAC"
                mime.contains("alac") -> "ALAC"
                mime.contains("raw") || mime.contains("pcm") || ref.endsWith(".wav") -> "WAV"
                mime.contains("opus") || mime.contains("webm") || ref.endsWith(".opus") || ref.contains("mime=audio%2fwebm") -> "OPUS"
                mime.contains("vorbis") || ref.endsWith(".ogg") -> "OGG"
                mime.contains("mp4a") || mime.contains("aac") || mime.contains("mp4") || ref.contains(".m4a") || ref.contains("/c400") || ref.contains("mime=audio%2fmp4") -> "AAC"
                mime.contains("mpeg") || ref.contains(".mp3") || ref.contains("/m800") || ref.contains("/m500") -> "MP3"
                else -> "AUDIO"
            }

            val lossless = codec == "FLAC" || codec == "WAV" || codec == "ALAC"
            val isHiRes = lossless && ((sampleRateHz ?: 0) >= 88_200 || (bitDepth ?: 0) >= 24)
            val inferredBitrate = bitrateKbps?.takeIf { it > 0 } ?: when {
                ref.contains("/m800") -> 320
                ref.contains("/m500") -> 128
                else -> null
            }

            val tier = when {
                isTrialPreview -> "试听片段"
                isHiRes -> "Hi-Res 无损"
                lossless -> "无损音质"
                (inferredBitrate ?: 0) >= 256 || ref.contains("/m800") -> "极高音质"
                (inferredBitrate ?: 0) in 1..255 -> "标准音质"
                sourceType == MusicSourceType.LOCAL_DEVICE -> "本地原轨"
                requestedQuality == OnlineAudioQuality.LOSSLESS -> "无损优先"
                requestedQuality == OnlineAudioQuality.EXHIGH -> "极高音质"
                else -> "标准音质"
            }

            val descriptor = FoliaSourcePluginRegistry.descriptorFor(sourceType)
            val srcLabel = when (descriptor.source) {
                MusicSourceType.LOCAL_DEVICE -> "本地文件"
                MusicSourceType.FN_MUSIC -> "飞牛音乐"
                MusicSourceType.LX_MUSIC -> "LX 洛雪"
                MusicSourceType.NAVIDROME_SUBSONIC -> "Navidrome"
                MusicSourceType.PC_FOLIA_STAGE -> "PC 联动"
                MusicSourceType.DEMO_SHOWCASE -> "内置精选"
                else -> descriptor.loginPlatform?.displayName ?: descriptor.source.displayName
            }

            return AudioStreamSpec(
                codecLabel = codec,
                tierLabel = tier,
                sampleRateHz = sampleRateHz?.takeIf { it > 0 },
                bitrateKbps = inferredBitrate,
                channelCount = channelCount?.takeIf { it > 0 },
                bitDepth = bitDepth?.takeIf { it > 0 },
                isLossless = lossless,
                isTrialPreview = isTrialPreview,
                sourceLabel = srcLabel,
            )
        }
    }
}
