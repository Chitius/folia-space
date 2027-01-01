package com.example.foliaspatial.p7f3a9c12.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.foliaspatial.p7f3a9c12.model.AudioFftSnapshot
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

private const val FFT_TAG = "FoliaFFT"

/**
 * Authentic 2048-point real-time Audio FFT analyzer calibrated to Desktop folia-major's exact
 * frequency bands and 0..255 scaling (usePlaybackVisualizerBridge.ts):
 * - Tier 1: Android hardware/mixer Visualizer FFT (when RECORD_AUDIO granted & returning live signal)
 * - Tier 2: Direct PCM 2048-point Hann-windowed Radix-2 FFT on local .wav tracks (zero permission required)
 * - Tier 3: Pause idle breath / dynamic beat-onset fallback for remote streams without audio tap
 */
class RealAudioFftAnalyzer(private val context: Context) {

    companion object {
        const val FFT_SIZE = 2048
        const val HALF_BINS = FFT_SIZE / 2

        private val hannWindow = DoubleArray(FFT_SIZE) { i ->
            0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))
        }

        private val bitReverse = IntArray(FFT_SIZE).also { table ->
            val bits = 11 // log2(2048)
            for (i in 0 until FFT_SIZE) {
                var x = i
                var r = 0
                for (b in 0 until bits) {
                    r = (r shl 1) or (x and 1)
                    x = x shr 1
                }
                table[i] = r
            }
        }

        /**
         * In-place Cooley-Tukey Radix-2 complex FFT (length must equal FFT_SIZE = 2048).
         */
        fun computeRadix2Fft(real: DoubleArray, imag: DoubleArray) {
            val n = real.size
            if (n == FFT_SIZE) {
                for (i in 0 until n) {
                    val j = bitReverse[i]
                    if (j > i) {
                        val tr = real[i]; real[i] = real[j]; real[j] = tr
                        val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
                    }
                }
            }
            var size = 2
            while (size <= n) {
                val half = size shr 1
                val stepAngle = -2.0 * PI / size
                val wStepR = cos(stepAngle)
                val wStepI = sin(stepAngle)
                var start = 0
                while (start < n) {
                    var wr = 1.0
                    var wi = 0.0
                    for (k in 0 until half) {
                        val even = start + k
                        val odd = even + half
                        val tr = wr * real[odd] - wi * imag[odd]
                        val ti = wr * imag[odd] + wi * real[odd]
                        real[odd] = real[even] - tr
                        imag[odd] = imag[even] - ti
                        real[even] += tr
                        imag[even] += ti
                        val nextWr = wr * wStepR - wi * wStepI
                        wi = wr * wStepI + wi * wStepR
                        wr = nextWr
                    }
                    start += size
                }
                size = size shl 1
            }
        }

        /**
         * Converts normalized mono PCM samples (-1.0..1.0, length 2048) to 0..255 dB spectrum bins.
         */
        fun pcmSamplesToDbBins255(
            samples: DoubleArray,
            minDb: Double = -78.0,
            maxDb: Double = -12.0,
        ): DoubleArray {
            val re = DoubleArray(FFT_SIZE)
            val im = DoubleArray(FFT_SIZE)
            val copyLen = minOf(samples.size, FFT_SIZE)
            for (i in 0 until copyLen) {
                re[i] = samples[i] * hannWindow[i]
            }
            computeRadix2Fft(re, im)

            val bins = DoubleArray(HALF_BINS)
            val dbSpan = (maxDb - minDb).coerceAtLeast(1.0)
            // Coherent gain correction for Hann window = 2.0 / sum(hann) ≈ 2.0 / 1024
            val scale = 2.0 / (FFT_SIZE * 0.5)
            for (k in 0 until HALF_BINS) {
                val mag = hypot(re[k], im[k]) * scale
                val db = 20.0 * log10(mag + 1e-9)
                bins[k] = (((db - minDb) / dbSpan) * 255.0).coerceIn(0.0, 255.0)
            }
            return bins
        }

        /**
         * Maps 0..255 FFT bins into Desktop folia-major's exact 5 bands & power curve (0..255 scale).
         */
        fun magnitudesToFoliaSnapshot(
            dbBins255: DoubleArray,
            sampleRateHz: Int,
            sourceLabel: String,
        ): AudioFftSnapshot {
            val binHz = (sampleRateHz.toDouble() / (dbBins255.size * 2.0)).coerceAtLeast(1.0)
            fun getEnergy(minHz: Double, maxHz: Double): Double {
                val start = (minHz / binHz).toInt().coerceIn(0, (dbBins255.size - 1).coerceAtLeast(0))
                val end = (maxHz / binHz).toInt().coerceIn(start, (dbBins255.size - 1).coerceAtLeast(0))
                var sum = 0.0
                var peak = 0.0
                for (i in start..end) {
                    val v = dbBins255[i]
                    sum += v
                    if (v > peak) peak = v
                }
                val count = (end - start + 1).coerceAtLeast(1)
                val avg = sum / count
                return avg * 0.45 + peak * 0.55
            }

            fun process(value: Double, boost: Double): Float {
                val norm = (value / 255.0).coerceIn(0.0, 1.0)
                return (norm.pow(boost) * 255.0).toFloat().coerceIn(0f, 255f)
            }

            val bass = getEnergy(20.0, 150.0)
            val lowMid = getEnergy(150.0, 400.0)
            val mid = getEnergy(400.0, 1200.0)
            val vocal = getEnergy(1000.0, 3500.0)
            val treble = getEnergy(3500.0, 12000.0)

            // Downsample musical spectrum (0..12 kHz) to 64 crisp bars (0..255)
            val maxMusicalBin = (12000.0 / binHz).toInt().coerceIn(64, dbBins255.size)
            val spec64 = List(64) { i ->
                val f0 = (i * maxMusicalBin) / 64
                val f1 = (((i + 1) * maxMusicalBin) / 64).coerceAtLeast(f0 + 1).coerceAtMost(maxMusicalBin)
                var peak = 0.0
                for (b in f0 until f1) {
                    if (dbBins255[b] > peak) peak = dbBins255[b]
                }
                peak.toInt().coerceIn(0, 255)
            }

            return AudioFftSnapshot(
                audioPower255 = process((bass + lowMid) * 0.5, 1.55),
                bass255 = process(bass, 1.38),
                lowMid255 = process(lowMid, 1.72),
                mid255 = process(mid, 1.75),
                vocal255 = process(vocal, 1.40),
                treble255 = process(treble, 1.75),
                spectrum64 = spec64,
                sourceLabel = sourceLabel,
            )
        }
    }

    private data class WavMeta(
        val file: File,
        val sampleRate: Int,
        val channels: Int,
        val bitsPerSample: Int,
        val dataOffset: Long,
        val dataSize: Long,
    )

    private val stateLock = Any()

    private var visualizer: Visualizer? = null
    private var vizBuffer: ByteArray = ByteArray(0)
    private var vizZeroFrames = 0
    private var hasSeenLiveVisualizerSignal = false
    private var vizPollCounter = 0
    private var vizRollingPeakMag: Double = 22.0

    private var wavMeta: WavMeta? = null
    private var wavRaf: RandomAccessFile? = null
    private val pcmByteBuf = ByteArray(FFT_SIZE * 2 * 2) // 2048 stereo 16-bit frames
    private val pcmMonoBuf = DoubleArray(FFT_SIZE)
    private val smoothedBins = DoubleArray(HALF_BINS)

    fun attachToTrack(audioPath: String?) {
        synchronized(stateLock) {
            releaseWavLocked()
            if (audioPath.isNullOrBlank() || !audioPath.endsWith(".wav", ignoreCase = true)) return
            val file = File(audioPath)
            if (!file.exists() || !file.canRead()) return
            runCatching {
                val meta = parseWavHeader(file) ?: return
                wavMeta = meta
                wavRaf = RandomAccessFile(file, "r")
                smoothedBins.fill(0.0)
                Log.i(FFT_TAG, "Attached direct PCM 2048-FFT to ${file.name} (${meta.sampleRate}Hz, ${meta.channels}ch)")
            }.onFailure {
                Log.w(FFT_TAG, "Failed to open wav for PCM FFT: ${it.message}")
            }
        }
    }

    fun attachVisualizer(mediaPlayer: MediaPlayer?) {
        synchronized(stateLock) {
            releaseVisualizerLocked()
            val mp = mediaPlayer ?: return
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.i(FFT_TAG, "RECORD_AUDIO not granted; using direct PCM 2048-FFT / envelope")
                return
            }
            runCatching {
                val sessionId = mp.audioSessionId
                if (sessionId <= 0) return
                val viz = Visualizer(sessionId).apply {
                    val range = Visualizer.getCaptureSizeRange()
                    captureSize = range[1].coerceAtMost(1024)
                    enabled = true
                }
                vizBuffer = ByteArray(viz.captureSize)
                visualizer = viz
                vizZeroFrames = 0
                hasSeenLiveVisualizerSignal = false
                vizPollCounter = 0
                vizRollingPeakMag = 22.0
                Log.i(FFT_TAG, "Attached Android Visualizer FFT (session=$sessionId, size=${viz.captureSize})")
            }.onFailure {
                Log.w(FFT_TAG, "Visualizer attach unavailable: ${it.message}")
            }
        }
    }

    fun sampleFrame(isPlaying: Boolean, positionMs: Long, bpmFallback: Int): AudioFftSnapshot {
        val now = System.currentTimeMillis()
        if (!isPlaying) {
            // Exact Desktop folia-major idle breath: (sin(Date.now() / 2000) + 1) * 20
            val breath = ((sin(now / 2000.0) + 1.0) * 20.0).toFloat()
            return AudioFftSnapshot(
                audioPower255 = breath,
                bass255 = breath,
                lowMid255 = breath * 0.9f,
                mid255 = breath * 0.85f,
                vocal255 = breath * 0.8f,
                treble255 = breath * 0.65f,
                spectrum64 = List(64) { i ->
                    ((breath * 0.9f + 8f * abs(sin(now / 1200.0 + i * 0.14))).toInt()).coerceIn(4, 60)
                },
                sourceLabel = "静音呼吸",
            )
        }

        synchronized(stateLock) {
            // Tier 1: Hardware/mixer Visualizer FFT — never permanently lock out on quiet song intros!
            val viz = visualizer
            if (viz != null) {
                vizPollCounter++
                val shouldPoll = hasSeenLiveVisualizerSignal || vizZeroFrames <= 90 || (vizPollCounter % 3 == 0)
                if (shouldPoll) {
                    val ok = runCatching { viz.getFft(vizBuffer) }.getOrDefault(Visualizer.ERROR)
                    if (ok == Visualizer.SUCCESS && vizBuffer.size >= 4) {
                        val half = vizBuffer.size / 2
                        val mags = DoubleArray(half)
                        var framePeakMag = 0.0
                        // Android Visualizer.getFft packs DC in [0] and Nyquist in [1] (both real);
                        // complex frequency bins start at k = 1.
                        for (k in 1 until half) {
                            val re = vizBuffer[2 * k].toDouble()
                            val im = if (2 * k + 1 < vizBuffer.size) vizBuffer[2 * k + 1].toDouble() else 0.0
                            val mag = hypot(re, im)
                            mags[k] = mag
                            if (mag > framePeakMag) framePeakMag = mag
                        }
                        if (framePeakMag < 1.0 && abs(vizBuffer[1].toDouble()) >= 1.0) {
                            framePeakMag = abs(vizBuffer[1].toDouble())
                        }
                        if (framePeakMag >= 1.0) {
                            hasSeenLiveVisualizerSignal = true
                            vizZeroFrames = 0
                            vizRollingPeakMag = if (framePeakMag > vizRollingPeakMag) {
                                vizRollingPeakMag + (framePeakMag - vizRollingPeakMag) * 0.48
                            } else {
                                (vizRollingPeakMag * 0.992).coerceAtLeast(10.0)
                            }
                            val refPeak = vizRollingPeakMag.coerceIn(10.0, 128.0)
                            val bins = DoubleArray(half)
                            bins[0] = 0.0
                            for (k in 1 until half) {
                                val normMag = (mags[k] / refPeak).coerceIn(0.0, 1.25)
                                val db = 20.0 * log10(normMag + 1e-6)
                                bins[k] = (((db + 46.0) / 46.0) * 255.0).coerceIn(0.0, 255.0)
                            }
                            val smoothLen = minOf(bins.size, smoothedBins.size)
                            for (k in 0 until smoothLen) {
                                val prev = smoothedBins[k]
                                val target = bins[k]
                                val retain = if (target > prev) 0.06 else 0.22
                                smoothedBins[k] = retain * prev + (1.0 - retain) * target
                            }
                            return magnitudesToFoliaSnapshot(
                                dbBins255 = smoothedBins.copyOfRange(0, smoothLen),
                                sampleRateHz = wavMeta?.sampleRate ?: 44100,
                                sourceLabel = "原生 Visualizer FFT",
                            )
                        } else if (hasSeenLiveVisualizerSignal) {
                            // Genuine quiet rest / vocal pause inside an active song: decay smoothly instead of fake BPM!
                            val smoothLen = minOf(half, smoothedBins.size)
                            for (k in 0 until smoothLen) {
                                smoothedBins[k] *= 0.72
                            }
                            return magnitudesToFoliaSnapshot(
                                dbBins255 = smoothedBins.copyOfRange(0, smoothLen),
                                sampleRateHz = wavMeta?.sampleRate ?: 44100,
                                sourceLabel = "原生 Visualizer FFT",
                            )
                        } else {
                            vizZeroFrames++
                        }
                    }
                } else {
                    vizZeroFrames++
                }
            }

            // Tier 2: Direct PCM 2048-point Hann-windowed Radix-2 FFT on local WAV
            val meta = wavMeta
            val raf = wavRaf
            if (meta != null && raf != null && meta.bitsPerSample == 16 && meta.channels in 1..2) {
                val bytesPerFrame = meta.channels * 2
                val framePos = ((positionMs.coerceAtLeast(0L) / 1000.0) * meta.sampleRate).toLong()
                val totalFrames = (meta.dataSize / bytesPerFrame).coerceAtLeast(1L)
                val wrappedStart = ((framePos - FFT_SIZE / 2).coerceAtLeast(0L)) % totalFrames
                val maxStart = (totalFrames - FFT_SIZE).coerceAtLeast(0L)
                val readFrame = wrappedStart.coerceIn(0L, maxStart)
                val readBytes = minOf(FFT_SIZE * bytesPerFrame, pcmByteBuf.size)
                val readOk = runCatching {
                    raf.seek(meta.dataOffset + readFrame * bytesPerFrame)
                    raf.readFully(pcmByteBuf, 0, readBytes)
                    true
                }.getOrDefault(false)

                if (readOk) {
                    var frameCount = 0
                    var bi = 0
                    while (frameCount < FFT_SIZE && bi + bytesPerFrame <= readBytes) {
                        val sampleL = ((pcmByteBuf[bi + 1].toInt() shl 8) or (pcmByteBuf[bi].toInt() and 0xFF)).toShort() / 32768.0
                        val mono = if (meta.channels == 2) {
                            val sampleR = ((pcmByteBuf[bi + 3].toInt() shl 8) or (pcmByteBuf[bi + 2].toInt() and 0xFF)).toShort() / 32768.0
                            0.5 * (sampleL + sampleR)
                        } else {
                            sampleL
                        }
                        pcmMonoBuf[frameCount] = mono
                        bi += bytesPerFrame
                        frameCount++
                    }
                    while (frameCount < FFT_SIZE) {
                        pcmMonoBuf[frameCount++] = 0.0
                    }
                    val rawBins = pcmSamplesToDbBins255(pcmMonoBuf, minDb = -74.0, maxDb = -10.0)
                    for (k in 0 until HALF_BINS) {
                        smoothedBins[k] = 0.12 * smoothedBins[k] + 0.88 * rawBins[k]
                    }
                    return magnitudesToFoliaSnapshot(
                        dbBins255 = smoothedBins,
                        sampleRateHz = meta.sampleRate,
                        sourceLabel = "实时 PCM 2048-FFT",
                    )
                }
            }
        }

        // Tier 3: Dynamic 0..255 beat-onset fallback (e.g. remote MP3/FLAC without Visualizer permission)
        val beatPhase = ((positionMs / 1000.0) * (bpmFallback / 60.0)) % 1.0
        val tSec = now / 1000.0
        val kick = exp(-beatPhase * 4.2)
        val bass = ((kick * 0.80 + 0.16) * 255.0).toFloat().coerceIn(0f, 255f)
        val lowMid = ((kick * 0.58 + 0.24 + 0.10 * sin(tSec * 2.1)) * 255.0).toFloat().coerceIn(0f, 255f)
        val mid = ((0.35 + 0.28 * abs(sin(tSec * 3.4))) * 255.0).toFloat().coerceIn(0f, 255f)
        val vocal = ((0.42 + 0.34 * abs(sin(tSec * 4.7 + 0.8))) * 255.0).toFloat().coerceIn(0f, 255f)
        val treble = ((0.22 + 0.32 * abs(sin(tSec * 7.2 + 1.5))) * 255.0).toFloat().coerceIn(0f, 255f)
        return AudioFftSnapshot(
            audioPower255 = ((bass * 0.6f + lowMid * 0.4f) * 0.92f).coerceIn(0f, 255f),
            bass255 = bass,
            lowMid255 = lowMid,
            mid255 = mid,
            vocal255 = vocal,
            treble255 = treble,
            spectrum64 = List(64) { i ->
                val f = i / 64.0
                val wave = abs(sin(tSec * (2.4 + f * 7.5) + i * 0.28))
                ((kick * (1.0 - f * 0.72) * 0.65 + wave * 0.42) * 255.0).toInt().coerceIn(10, 255)
            },
            sourceLabel = "节拍包络",
        )
    }

    private fun parseWavHeader(file: File): WavMeta? {
        RandomAccessFile(file, "r").use { raf ->
            if (raf.length() < 44L) return null
            val hdr = ByteArray(12)
            raf.readFully(hdr)
            if (String(hdr, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                String(hdr, 8, 4, Charsets.US_ASCII) != "WAVE"
            ) return null

            var sampleRate = 44100
            var channels = 2
            var bitsPerSample = 16
            var dataOffset = 44L
            var dataSize = (raf.length() - 44L).coerceAtLeast(0L)

            val chunkHdr = ByteArray(8)
            var pos = 12L
            while (pos + 8L <= raf.length()) {
                raf.seek(pos)
                raf.readFully(chunkHdr)
                val chunkId = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                val chunkLen = readLeInt(chunkHdr, 4).toLong() and 0xFFFFFFFFL
                if (chunkId == "fmt " && chunkLen >= 16L) {
                    val fmt = ByteArray(16)
                    raf.readFully(fmt)
                    channels = readLeShort(fmt, 2)
                    sampleRate = readLeInt(fmt, 4)
                    bitsPerSample = readLeShort(fmt, 14)
                } else if (chunkId == "data") {
                    dataOffset = pos + 8L
                    dataSize = chunkLen.coerceAtMost((raf.length() - dataOffset).coerceAtLeast(0L))
                    break
                }
                pos += 8L + chunkLen + (chunkLen and 1L)
            }
            return WavMeta(file, sampleRate, channels, bitsPerSample, dataOffset, dataSize)
        }
    }

    private fun readLeShort(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    private fun readLeInt(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or
            ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or
            ((b[o + 3].toInt() and 0xFF) shl 24)

    fun releaseVisualizer() {
        synchronized(stateLock) {
            releaseVisualizerLocked()
        }
    }

    private fun releaseVisualizerLocked() {
        visualizer?.let { v ->
            runCatching { v.enabled = false }
            runCatching { v.release() }
        }
        visualizer = null
        vizZeroFrames = 0
        hasSeenLiveVisualizerSignal = false
        vizPollCounter = 0
        vizRollingPeakMag = 22.0
    }

    private fun releaseWavLocked() {
        runCatching { wavRaf?.close() }
        wavRaf = null
        wavMeta = null
    }

    fun release() {
        synchronized(stateLock) {
            releaseVisualizerLocked()
            releaseWavLocked()
        }
    }
}
