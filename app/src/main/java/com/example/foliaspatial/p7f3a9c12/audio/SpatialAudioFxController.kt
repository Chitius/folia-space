package com.example.foliaspatial.p7f3a9c12.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private const val FX_TAG = "FoliaAudioFx"

/**
 * Hardware/framework audio effects controller bound to a single audio session ID.
 * Manages [Equalizer], [BassBoost], and [LoudnessEnhancer] with every platform call
 * guarded by [runCatching] so unsupported emulator or HAL sessions never crash.
 */
class SpatialAudioFxController {

    private var attachedSessionId: Int = -1
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var bandCount: Int = 0
    private var minBandMb: Int = -1500
    private var maxBandMb: Int = 1500

    @Synchronized
    fun attach(audioSessionId: Int, state: AudioEqState) {
        if (audioSessionId <= 0) {
            release()
            return
        }
        val alreadyAttached = attachedSessionId == audioSessionId &&
            (equalizer != null || bassBoost != null || loudnessEnhancer != null)
        if (alreadyAttached) {
            apply(state)
            return
        }

        release()
        attachedSessionId = audioSessionId

        equalizer = runCatching {
            Equalizer(0, audioSessionId).also { eq ->
                bandCount = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0).coerceAtLeast(0)
                runCatching { eq.bandLevelRange }.getOrNull()?.let { range ->
                    if (range.size >= 2) {
                        minBandMb = minOf(range[0].toInt(), range[1].toInt())
                        maxBandMb = maxOf(range[0].toInt(), range[1].toInt())
                    }
                }
            }
        }.onFailure { err ->
            Log.w(FX_TAG, "Equalizer unavailable for session $audioSessionId: ${err.message}")
        }.getOrNull()

        bassBoost = runCatching {
            BassBoost(0, audioSessionId)
        }.onFailure { err ->
            Log.w(FX_TAG, "BassBoost unavailable for session $audioSessionId: ${err.message}")
        }.getOrNull()

        loudnessEnhancer = runCatching {
            LoudnessEnhancer(audioSessionId)
        }.onFailure { err ->
            Log.w(FX_TAG, "LoudnessEnhancer unavailable for session $audioSessionId: ${err.message}")
        }.getOrNull()

        apply(state)
    }

    @Synchronized
    fun apply(state: AudioEqState) {
        equalizer?.let { eq ->
            runCatching { eq.enabled = state.enabled }
                .onFailure { Log.w(FX_TAG, "Equalizer.enabled failed: ${it.message}") }
            if (state.enabled && bandCount > 0) {
                for (band in 0 until bandCount) {
                    val levelMb = interpolateBandGainMb(
                        canonical5Db = state.bandGainsDb,
                        targetBandIndex = band,
                        targetBandCount = bandCount,
                        minMb = minBandMb,
                        maxMb = maxBandMb,
                    )
                    runCatching { eq.setBandLevel(band.toShort(), levelMb) }
                        .onFailure { Log.w(FX_TAG, "Equalizer.setBandLevel($band) failed: ${it.message}") }
                }
            }
        }

        bassBoost?.let { bb ->
            val clampedStrength = state.bassBoostStrength.coerceIn(0, 1000).toShort()
            val shouldEnable = state.enabled && clampedStrength > 0
            runCatching { bb.enabled = shouldEnable }
                .onFailure { Log.w(FX_TAG, "BassBoost.enabled failed: ${it.message}") }
            runCatching {
                if (bb.strengthSupported) {
                    bb.setStrength(if (shouldEnable) clampedStrength else 0.toShort())
                }
            }.onFailure { Log.w(FX_TAG, "BassBoost.setStrength failed: ${it.message}") }
        }

        loudnessEnhancer?.let { le ->
            val clampedGainMb = state.loudnessGainMb.coerceIn(0, 1500)
            val shouldEnable = state.enabled && clampedGainMb > 0
            runCatching { le.enabled = shouldEnable }
                .onFailure { Log.w(FX_TAG, "LoudnessEnhancer.enabled failed: ${it.message}") }
            runCatching { le.setTargetGain(if (shouldEnable) clampedGainMb else 0) }
                .onFailure { Log.w(FX_TAG, "LoudnessEnhancer.setTargetGain failed: ${it.message}") }
        }
    }

    @Synchronized
    fun release() {
        equalizer?.let { eq -> runCatching { eq.release() } }
        bassBoost?.let { bb -> runCatching { bb.release() } }
        loudnessEnhancer?.let { le -> runCatching { le.release() } }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        attachedSessionId = -1
        bandCount = 0
        minBandMb = -1500
        maxBandMb = 1500
    }

    companion object {
        /**
         * Maps canonical dB band gains (typically 5 bands) smoothly via linear interpolation
         * onto an arbitrary hardware band count, converts dB -> millibels (* 100), and clamps
         * strictly to `[minMb, maxMb]` within [Short] bounds.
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
