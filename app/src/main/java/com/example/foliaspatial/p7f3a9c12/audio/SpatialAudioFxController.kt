@file:Suppress("DEPRECATION")

package com.example.foliaspatial.p7f3a9c12.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectChainParams
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.EQ_BAND_FREQUENCIES_HZ
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

private const val FX_TAG = "FoliaAudioFx"

/**
 * Full 10-band + real-time audio effect chain DSP controller bound to an Android `audioSessionId`.
 *
 * Primary path (API 28+, PICO OS 6 API 35):
 * - [DynamicsProcessing]:
 *   - 10-band Pre-EQ (`31..16k Hz`, `-12..+12 dB`) matching Desktop `folia-major` 1:1
 *   - 4-band MBC (`动态压缩 punch`: ratio, threshold, knee, makeup gain)
 *   - 16-band Post-EQ (analytical 2nd-order Butterworth `低频截止`/`高频截止` + `饱和失真` warm tilt + `比特降质` lo-fi crunch)
 *   - Limiter (`饱和失真 drive` soft-clipping threshold + warm makeup drive)
 * - [EnvironmentalReverb] (with [PresetReverb] fallback): real `空间混响 space` wet level & decay
 * - [Virtualizer]: real `立体声宽度 width > 100%` stereo widening
 * - Procedural low-CPU `AudioTrack` noise layer: real `黑胶噪声 noise` (pink surface hiss + dust crackle pops)
 *   and subtle `比特降质 crush` quantization dither synced strictly to playback state & app volume.
 *
 * Graceful fallback path (if a host/emulator HAL declines `DynamicsProcessing`):
 * - Legacy [Equalizer] + [BassBoost] + [LoudnessEnhancer], interpolating the combined 10-band + HP/LP response curve.
 */
class SpatialAudioFxController {

    private var attachedSessionId: Int = -1
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var envReverb: EnvironmentalReverb? = null
    private var presetReverb: PresetReverb? = null
    private var virtualizer: Virtualizer? = null

    private var fallbackBandCount: Int = 0
    private var fallbackMinBandMb: Int = -1500
    private var fallbackMaxBandMb: Int = 1500

    private val noiseSynth = ProceduralVinylAndCrushSynth()
    private var lastAppliedState: AudioEqState = AudioEqState()
    private var isPlaybackActive: Boolean = false
    private var currentOutputVolume: Float = 1f

    @Synchronized
    fun attach(audioSessionId: Int, state: AudioEqState) {
        lastAppliedState = state
        if (audioSessionId <= 0) {
            release()
            return
        }
        val alreadyAttached = attachedSessionId == audioSessionId &&
            (dynamicsProcessing != null || equalizer != null)
        if (alreadyAttached) {
            apply(state)
            return
        }

        releaseSessionEffectsOnly()
        attachedSessionId = audioSessionId

        // 1) Primary: DynamicsProcessing (10-band PreEQ + 4-band MBC + 16-band PostEQ + Limiter)
        dynamicsProcessing = runCatching {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true,
                PRE_EQ_CUTOFFS_HZ.size,
                true,
                MBC_CUTOFFS_HZ.size,
                true,
                POST_EQ_CENTERS_HZ.size,
                true,
            ).build()
            DynamicsProcessing(0, audioSessionId, config)
        }.onFailure { err ->
            Log.w(FX_TAG, "DynamicsProcessing unavailable for session $audioSessionId: ${err.message}")
        }.getOrNull()

        // 2) Fallback: Legacy Equalizer + BassBoost + LoudnessEnhancer if DynamicsProcessing unavailable
        if (dynamicsProcessing == null) {
            equalizer = runCatching {
                Equalizer(0, audioSessionId).also { eq ->
                    fallbackBandCount = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0).coerceAtLeast(0)
                    runCatching { eq.bandLevelRange }.getOrNull()?.let { range ->
                        if (range.size >= 2) {
                            fallbackMinBandMb = minOf(range[0].toInt(), range[1].toInt())
                            fallbackMaxBandMb = maxOf(range[0].toInt(), range[1].toInt())
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(FX_TAG, "Fallback Equalizer unavailable for session $audioSessionId: ${err.message}")
            }.getOrNull()

            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            loudnessEnhancer = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
        }

        // 3) Spatial Reverb (EnvironmentalReverb preferred, PresetReverb fallback)
        envReverb = runCatching {
            EnvironmentalReverb(0, audioSessionId)
        }.onFailure { err ->
            Log.w(FX_TAG, "EnvironmentalReverb unavailable: ${err.message}")
        }.getOrNull()

        if (envReverb == null) {
            presetReverb = runCatching {
                PresetReverb(0, audioSessionId)
            }.onFailure { err ->
                Log.w(FX_TAG, "PresetReverb unavailable: ${err.message}")
            }.getOrNull()
        }

        // 4) Stereo Width widening (Virtualizer)
        virtualizer = runCatching {
            Virtualizer(0, audioSessionId)
        }.onFailure { err ->
            Log.w(FX_TAG, "Virtualizer unavailable: ${err.message}")
        }.getOrNull()

        apply(state)
    }

    @Synchronized
    fun updatePlaybackContext(isPlaying: Boolean, effectiveVolume: Float) {
        isPlaybackActive = isPlaying
        currentOutputVolume = effectiveVolume.coerceIn(0f, 1f)
        syncNoiseGenerator()
    }

    @Synchronized
    fun apply(state: AudioEqState) {
        lastAppliedState = state
        val bands10 = state.normalizedBands()
        val fx = state.effects.sanitized()
        val enabled = state.enabled

        // 1) DynamicsProcessing path
        dynamicsProcessing?.let { dp ->
            runCatching { dp.enabled = enabled }
                .onFailure { Log.w(FX_TAG, "DynamicsProcessing.enabled failed: ${it.message}") }
            if (enabled) {
                applyDynamicsProcessing(dp, bands10, fx)
            }
        }

        // 2) Fallback Equalizer / BassBoost / LoudnessEnhancer path
        if (dynamicsProcessing == null) {
            equalizer?.let { eq ->
                runCatching { eq.enabled = enabled }
                if (enabled && fallbackBandCount > 0) {
                    val combined10 = EQ_BAND_FREQUENCIES_HZ.mapIndexed { idx, freqHz ->
                        (bands10[idx] + computePostEqFilterGainDb(freqHz.toFloat(), fx))
                            .coerceIn(-15f, 15f)
                            .roundToInt()
                    }
                    for (band in 0 until fallbackBandCount) {
                        val levelMb = interpolateBandGainMb(
                            canonical5Db = combined10,
                            targetBandIndex = band,
                            targetBandCount = fallbackBandCount,
                            minMb = fallbackMinBandMb,
                            maxMb = fallbackMaxBandMb,
                        )
                        runCatching { eq.setBandLevel(band.toShort(), levelMb) }
                    }
                }
            }
            bassBoost?.let { bb ->
                val lowAvg = ((bands10[0] + bands10[1]) * 0.5f).coerceAtLeast(0f)
                val strength = ((lowAvg / 12f) * 650f).roundToInt().coerceIn(0, 1000).toShort()
                val active = enabled && strength > 0
                runCatching { bb.enabled = active }
                runCatching { if (bb.strengthSupported) bb.setStrength(if (active) strength else 0) }
            }
            loudnessEnhancer?.let { le ->
                val gainMb = ((fx.punch * 450f + fx.drive * 250f)).roundToInt().coerceIn(0, 900)
                val active = enabled && gainMb > 0
                runCatching { le.enabled = active }
                runCatching { le.setTargetGain(if (active) gainMb else 0) }
            }
        }

        // 3) Spatial Reverb (`space` 0..1)
        val reverbActive = enabled && fx.space > 0.01f
        envReverb?.let { rev ->
            runCatching {
                rev.enabled = reverbActive
                if (reverbActive) {
                    val s = fx.space.coerceIn(0f, 1f)
                    rev.decayTime = (480f + s * 3200f).roundToInt().coerceIn(100, 7000)
                    rev.reverbLevel = (-3200f + s * 2800f).roundToInt().coerceIn(-9000, 0).toShort()
                    rev.roomLevel = (-2400f + s * 2200f).roundToInt().coerceIn(-9000, 0).toShort()
                    rev.roomHFLevel = (-1800f + (1f - s) * 900f).roundToInt().coerceIn(-9000, 0).toShort()
                    rev.diffusion = (650f + s * 350f).roundToInt().coerceIn(0, 1000).toShort()
                    rev.density = (600f + s * 400f).roundToInt().coerceIn(0, 1000).toShort()
                }
            }.onFailure { Log.w(FX_TAG, "EnvironmentalReverb apply failed: ${it.message}") }
        }
        presetReverb?.let { rev ->
            runCatching {
                rev.enabled = reverbActive
                if (reverbActive) {
                    rev.preset = when {
                        fx.space < 0.28f -> PresetReverb.PRESET_SMALLROOM
                        fx.space < 0.55f -> PresetReverb.PRESET_MEDIUMHALL
                        fx.space < 0.80f -> PresetReverb.PRESET_LARGEHALL
                        else -> PresetReverb.PRESET_PLATE
                    }
                }
            }.onFailure { Log.w(FX_TAG, "PresetReverb apply failed: ${it.message}") }
        }

        // 4) Stereo Width widening (`width` 0..2, >1 engages Virtualizer)
        virtualizer?.let { virt ->
            val widenAmount = (fx.width - 1f).coerceIn(0f, 1f)
            val virtActive = enabled && widenAmount > 0.02f
            runCatching {
                virt.enabled = virtActive
                if (virt.strengthSupported) {
                    virt.setStrength(if (virtActive) (widenAmount * 1000f).roundToInt().coerceIn(0, 1000).toShort() else 0)
                }
            }.onFailure { Log.w(FX_TAG, "Virtualizer apply failed: ${it.message}") }
        }

        // 5) Procedural Vinyl Crackle + Bitcrush Dither Noise Layer
        syncNoiseGenerator()
    }

    private fun applyDynamicsProcessing(
        dp: DynamicsProcessing,
        bands10: List<Float>,
        fx: AudioEffectChainParams,
    ) {
        // Stage A: 10-band Graphic Pre-EQ
        runCatching {
            val preEq = DynamicsProcessing.Eq(true, true, PRE_EQ_CUTOFFS_HZ.size)
            for (i in PRE_EQ_CUTOFFS_HZ.indices) {
                val gain = bands10.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                preEq.setBand(i, DynamicsProcessing.EqBand(true, PRE_EQ_CUTOFFS_HZ[i], gain))
            }
            dp.setPreEqAllChannelsTo(preEq)
        }.onFailure { Log.w(FX_TAG, "PreEQ update failed: ${it.message}") }

        // Stage B: 4-band MBC (`动态压缩 punch`)
        runCatching {
            val punchActive = fx.punch > 0.01f
            val mbc = DynamicsProcessing.Mbc(true, punchActive, MBC_CUTOFFS_HZ.size)
            if (punchActive) {
                val p = fx.punch.coerceIn(0f, 1f)
                val ratio = 1.25f + p * 5.25f
                val threshold = -8f - p * 18f
                val knee = 6f + p * 8f
                val postGain = p * 3.8f
                for (i in MBC_CUTOFFS_HZ.indices) {
                    mbc.setBand(
                        i,
                        DynamicsProcessing.MbcBand(
                            true,
                            MBC_CUTOFFS_HZ[i],
                            8f,
                            95f,
                            ratio,
                            threshold,
                            knee,
                            -90f,
                            1f,
                            0f,
                            postGain,
                        ),
                    )
                }
            }
            dp.setMbcAllChannelsTo(mbc)
        }.onFailure { Log.w(FX_TAG, "MBC update failed: ${it.message}") }

        // Stage C: 16-band Post-EQ (Butterworth High-Pass / Low-Pass + Drive warmth + Crush lo-fi shaping)
        runCatching {
            val postEqActive = fx.highpassHz > 21f ||
                fx.lowpassHz < 19900f ||
                fx.drive > 0.01f ||
                fx.crush > 0.01f ||
                fx.width < 0.96f
            val postEq = DynamicsProcessing.Eq(true, postEqActive, POST_EQ_CENTERS_HZ.size)
            if (postEqActive) {
                for (i in POST_EQ_CENTERS_HZ.indices) {
                    val gainDb = computePostEqFilterGainDb(POST_EQ_CENTERS_HZ[i], fx)
                    postEq.setBand(i, DynamicsProcessing.EqBand(true, POST_EQ_CUTOFFS_HZ[i], gainDb))
                }
            }
            dp.setPostEqAllChannelsTo(postEq)
        }.onFailure { Log.w(FX_TAG, "PostEQ update failed: ${it.message}") }

        // Stage D: Soft-clipping Limiter (`饱和失真 drive` + anti-clip protection when EQ/punch boosted)
        runCatching {
            val maxBoost = bands10.maxOrNull()?.coerceAtLeast(0f) ?: 0f
            val limiterActive = fx.drive > 0.01f || fx.punch > 0.01f || maxBoost > 2f
            val d = fx.drive.coerceIn(0f, 1f)
            val limiter = DynamicsProcessing.Limiter(
                true,
                limiterActive,
                0,
                if (d > 0.01f) 1.5f else 3f,
                if (d > 0.01f) 42f else 65f,
                if (d > 0.01f) (2.5f + d * 9.5f) else 6f,
                if (d > 0.01f) (-1.5f - d * 13.5f) else -1.0f,
                if (d > 0.01f) (d * 3.2f) else 0f,
            )
            dp.setLimiterAllChannelsTo(limiter)
        }.onFailure { Log.w(FX_TAG, "Limiter update failed: ${it.message}") }
    }

    private fun syncNoiseGenerator() {
        val fx = lastAppliedState.effects.sanitized()
        val shouldPlayNoise = lastAppliedState.enabled &&
            isPlaybackActive &&
            currentOutputVolume > 0.01f &&
            (fx.noise > 0.01f || fx.crush > 0.01f)
        if (shouldPlayNoise) {
            noiseSynth.update(
                vinylLevel = fx.noise,
                crushLevel = fx.crush,
                masterVolume = currentOutputVolume,
            )
        } else {
            noiseSynth.stop()
        }
    }

    private fun releaseSessionEffectsOnly() {
        dynamicsProcessing?.let { runCatching { it.release() } }
        equalizer?.let { runCatching { it.release() } }
        bassBoost?.let { runCatching { it.release() } }
        loudnessEnhancer?.let { runCatching { it.release() } }
        envReverb?.let { runCatching { it.release() } }
        presetReverb?.let { runCatching { it.release() } }
        virtualizer?.let { runCatching { it.release() } }
        dynamicsProcessing = null
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        envReverb = null
        presetReverb = null
        virtualizer = null
        attachedSessionId = -1
        fallbackBandCount = 0
        fallbackMinBandMb = -1500
        fallbackMaxBandMb = 1500
    }

    @Synchronized
    fun release() {
        releaseSessionEffectsOnly()
        isPlaybackActive = false
        noiseSynth.stop()
    }

    companion object {
        // Upper cutoff edges (Hz) for the 10 Pre-EQ bands centered at [31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k]
        private val PRE_EQ_CUTOFFS_HZ = floatArrayOf(
            44f, 88f, 177f, 354f, 707f, 1414f, 2828f, 5657f, 11314f, 20000f,
        )

        // 4 multiband compressor crossover cutoffs
        private val MBC_CUTOFFS_HZ = floatArrayOf(180f, 900f, 4000f, 20000f)

        // 16 log-spaced Post-EQ bands for smooth Butterworth HP/LP filtering + tonal shaping
        private val POST_EQ_CENTERS_HZ = floatArrayOf(
            28f, 45f, 72f, 115f, 185f, 300f, 480f, 770f,
            1230f, 1960f, 3150f, 5000f, 7900f, 11800f, 15500f, 18500f,
        )
        private val POST_EQ_CUTOFFS_HZ = floatArrayOf(
            35f, 57f, 91f, 146f, 235f, 380f, 610f, 975f,
            1550f, 2480f, 3970f, 6300f, 9650f, 13500f, 16900f, 20000f,
        )

        /**
         * Analytical 2nd-order Butterworth high-pass (`highpassHz`) + low-pass (`lowpassHz`)
         * gain response in dB plus warm analog drive tilt and lo-fi bitcrush tonal grit.
         * Pure JVM math for deterministic unit testing and DynamicsProcessing Post-EQ rendering.
         */
        fun computePostEqFilterGainDb(freqHz: Float, fx: AudioEffectChainParams): Float {
            val f = freqHz.coerceAtLeast(10f).toDouble()
            var totalDb = 0.0

            // 2nd-order Butterworth High-Pass: |H(jw)| = (f/fc)^2 / sqrt(1 + (f/fc)^4)
            if (fx.highpassHz > 21f) {
                val r = f / fx.highpassHz.coerceIn(20f, 2000f).toDouble()
                val r2 = r * r
                val mag = r2 / sqrt(1.0 + r2 * r2)
                totalDb += 20.0 * log10(mag.coerceAtLeast(1e-4))
            }

            // 2nd-order Butterworth Low-Pass: |H(jw)| = 1 / sqrt(1 + (f/fc)^4)
            if (fx.lowpassHz < 19900f) {
                val r = f / fx.lowpassHz.coerceIn(500f, 20000f).toDouble()
                val r4 = r.pow(4.0)
                val mag = 1.0 / sqrt(1.0 + r4)
                totalDb += 20.0 * log10(mag.coerceAtLeast(1e-4))
            }

            // Warm analog saturation harmonic tilt (`drive`): subtle 160–600 Hz warmth + gentle air tame
            if (fx.drive > 0.01f) {
                val d = fx.drive.coerceIn(0f, 1f).toDouble()
                if (f in 120.0..700.0) {
                    totalDb += d * 2.4
                } else if (f > 9000.0) {
                    totalDb -= d * 1.6
                }
            }

            // Lo-fi bitcrush aliasing crunch (`crush`): gritty 2.5–6 kHz presence + top-end truncation
            if (fx.crush > 0.01f) {
                val c = fx.crush.coerceIn(0f, 1f).toDouble()
                if (f in 2200.0..5800.0) {
                    totalDb += c * 2.2
                } else if (f > 9500.0) {
                    totalDb -= c * 5.5
                }
            }

            // Narrow/radio mono-like midrange focus when `width < 100%`
            if (fx.width < 0.96f) {
                val narrow = (1f - fx.width.coerceIn(0f, 1f)).toDouble()
                if (f < 80.0 || f > 12000.0) {
                    totalDb -= narrow * 2.5
                } else if (f in 600.0..2400.0) {
                    totalDb += narrow * 1.4
                }
            }

            return totalDb.toFloat().coerceIn(-36f, 12f)
        }

        /**
         * Maps canonical dB band gains smoothly via linear interpolation onto an arbitrary
         * hardware band count, converts dB -> millibels (* 100), and clamps strictly to
         * `[minMb, maxMb]` within [Short] bounds.
         */
        fun interpolateBandGainMb(
            canonical5Db: List<Int>,
            targetBandIndex: Int,
            targetBandCount: Int,
            minMb: Int,
            maxMb: Int,
        ): Short {
            val lo = minOf(minMb, maxMb).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val hi = maxOf(minMb, maxMb).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            if (canonical5Db.isEmpty() || targetBandCount <= 0) {
                return 0.coerceIn(lo, hi).toShort()
            }
            if (canonical5Db.size == 1) {
                return (canonical5Db[0] * 100).coerceIn(lo, hi).toShort()
            }

            val clampedIndex = targetBandIndex.coerceIn(0, targetBandCount - 1)
            val position = if (targetBandCount == 1) {
                (canonical5Db.size - 1) / 2.0
            } else {
                (clampedIndex.toDouble() / (targetBandCount - 1).toDouble()) *
                    (canonical5Db.size - 1).toDouble()
            }

            val lowIdx = floor(position).toInt().coerceIn(0, canonical5Db.lastIndex)
            val highIdx = ceil(position).toInt().coerceIn(0, canonical5Db.lastIndex)
            val frac = position - lowIdx
            val interpolatedDb = canonical5Db[lowIdx] + (canonical5Db[highIdx] - canonical5Db[lowIdx]) * frac
            val gainMb = (interpolatedDb * 100.0).roundToInt()
            return gainMb.coerceIn(lo, hi).toShort()
        }
    }
}

/**
 * Low-CPU procedural vinyl crackle + lo-fi quantization dither texture generator.
 * Runs a single mono 22.05 kHz [AudioTrack] ONLY when active playback has `noise > 0` or `crush > 0`;
 * stops immediately on pause, mute, or preset reset.
 */
private class ProceduralVinylAndCrushSynth {
    private val lock = Any()
    @Volatile private var running = false
    @Volatile private var generation = 0L
    @Volatile private var vinylLevel = 0f
    @Volatile private var crushLevel = 0f
    @Volatile private var masterVolume = 1f
    @Volatile private var activeTrack: AudioTrack? = null
    private var worker: Thread? = null

    fun update(vinylLevel: Float, crushLevel: Float, masterVolume: Float) {
        this.vinylLevel = vinylLevel.coerceIn(0f, 1f)
        this.crushLevel = crushLevel.coerceIn(0f, 1f)
        this.masterVolume = masterVolume.coerceIn(0f, 1f)

        val prevToJoin: Thread?
        synchronized(lock) {
            val cur = worker
            if (running && cur != null && cur.isAlive) {
                return
            }
            prevToJoin = cur?.takeIf { it.isAlive }
            if (prevToJoin != null) {
                generation++
                running = false
                activeTrack?.let { tr ->
                    runCatching { tr.pause() }
                    runCatching { tr.flush() }
                }
                prevToJoin.interrupt()
            }
        }
        if (prevToJoin != null && prevToJoin !== Thread.currentThread()) {
            runCatching { prevToJoin.join(150L) }
        }
        synchronized(lock) {
            val cur = worker
            if (running && cur != null && cur.isAlive) return
            if (cur != null && cur.isAlive) return
            val myGen = ++generation
            running = true
            worker = Thread({ runLoop(myGen) }, "FoliaVinylSynth").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun stop() {
        val toJoin: Thread?
        synchronized(lock) {
            generation++
            running = false
            toJoin = worker
            worker = null
            activeTrack?.let { tr ->
                runCatching { tr.pause() }
                runCatching { tr.flush() }
            }
            toJoin?.interrupt()
        }
        if (toJoin != null && toJoin !== Thread.currentThread()) {
            runCatching { toJoin.join(150L) }
        }
    }

    private fun runLoop(myGen: Long) {
        val sampleRate = 22050
        val minBuf = runCatching {
            AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(-1)
        if (minBuf <= 0) {
            synchronized(lock) {
                if (generation == myGen) {
                    running = false
                    if (worker === Thread.currentThread()) worker = null
                }
            }
            return
        }
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(maxOf(minBuf, 4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: run {
            synchronized(lock) {
                if (generation == myGen) {
                    running = false
                    if (worker === Thread.currentThread()) worker = null
                }
            }
            return
        }

        activeTrack = track
        val chunk = ShortArray(1024)
        val rng = Random(System.nanoTime())
        // 3-pole Paul Kellet pink-noise state for warm analog tape/vinyl surface floor
        var b0 = 0f
        var b1 = 0f
        var b2 = 0f
        var crackleEnv = 0f
        var holdSample = 0f
        var holdCounter = 0

        try {
            track.play()
            while (running && generation == myGen && !Thread.currentThread().isInterrupted) {
                val vLvl = vinylLevel
                val cLvl = crushLevel
                val vol = masterVolume
                val holdPeriod = (2 + (cLvl * 7f).roundToInt()).coerceAtLeast(2)
                for (i in chunk.indices) {
                    val white = rng.nextFloat() * 2f - 1f
                    b0 = 0.997f * b0 + white * 0.029f
                    b1 = 0.985f * b1 + white * 0.032f
                    b2 = 0.950f * b2 + white * 0.048f
                    val pink = (b0 + b1 + b2) * 0.36f

                    // Sparse dust crackles & micro-pops scaled by vinylLevel
                    if (vLvl > 0.01f && rng.nextFloat() < (0.00045f + vLvl * 0.0014f)) {
                        crackleEnv = (0.35f + rng.nextFloat() * 0.65f) * (if (rng.nextBoolean()) 1f else -1f)
                    }
                    crackleEnv *= 0.84f

                    // Subtle quantized lo-fi grit bed when crushLevel > 0
                    if (++holdCounter >= holdPeriod) {
                        holdCounter = 0
                        holdSample = ((white * 6f).roundToInt() / 6f) * 0.024f * cLvl
                    }

                    val vinylSignal = (pink * 0.065f + crackleEnv * 0.14f) * vLvl
                    val mixed = (vinylSignal + holdSample) * vol
                    chunk[i] = (mixed.coerceIn(-0.45f, 0.45f) * 32767f).roundToInt().toShort()
                }
                val written = track.write(chunk, 0, chunk.size)
                if (written < 0) break
            }
        } catch (_: Throwable) {
            // Ignored on interrupted shutdown or headless HAL
        } finally {
            if (activeTrack === track) {
                activeTrack = null
            }
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.release() }
            synchronized(lock) {
                if (generation == myGen) {
                    running = false
                    if (worker === Thread.currentThread()) {
                        worker = null
                    }
                }
            }
        }
    }
}
