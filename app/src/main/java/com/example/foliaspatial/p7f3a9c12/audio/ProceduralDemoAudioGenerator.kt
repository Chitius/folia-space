package com.example.foliaspatial.p7f3a9c12.audio

import android.content.Context
import android.os.Environment
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Generates pleasant stereo 44.1kHz ambient synth WAV tracks for instant out-of-the-box playback
 * and seeds one sample track + TTML sidecar in app-external Music/FoliaSpatial so the Local Music
 * scanner works immediately without manual ADB pushes.
 */
object ProceduralDemoAudioGenerator {

    private const val SAMPLE_RATE = 44100
    private const val CHANNELS = 2
    private const val TWO_PI = 2.0 * PI

    data class SeedTrackSpec(
        val id: String,
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val durationSec: Int,
        val bpm: Int,
        val rootFreqHz: Double,
        val palette: ThemePaletteId,
        val formatHint: String,
        val lyrics: String,
    )

    private val SHOWCASE_SPECS = listOf(
        SeedTrackSpec(
            id = "demo_aurora",
            fileName = "aurora_drifter_v2.wav",
            title = "极光浮世 (Aurora Drifter)",
            artist = "Folia Space Ensemble",
            album = "Spatial Showcase · 6.3",
            durationSec = 48,
            bpm = 96,
            rootFreqHz = 220.0,
            palette = ThemePaletteId.AURORA,
            formatHint = "TTML",
            lyrics = """
                <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
                  <body><div>
                    <p begin="00:00.800" end="00:07.800">
                      <span begin="00:00.800" end="00:01.700">光</span><span begin="00:01.700" end="00:02.600">落</span><span begin="00:02.600" end="00:03.600">进</span><span begin="00:03.600" end="00:04.500">悬</span><span begin="00:04.500" end="00:05.600">空</span><span begin="00:05.600" end="00:06.600">的</span><span begin="00:06.600" end="00:07.800">海</span>
                      <span ttm:role="x-bg">(Light drifts across the floating room)</span>
                      <span ttm:role="x-translation">Light descends softly into the hovering sea of air</span>
                      <span ttm:role="x-roman">Guāng luò jìn xuán kōng de hǎi</span>
                    </p>
                    <p begin="00:08.000" end="00:15.200">
                      <span begin="00:08.000" end="00:09.100">每</span><span begin="00:09.100" end="00:10.100">一</span><span begin="00:10.100" end="00:11.200">个</span><span begin="00:11.200" end="00:12.300">音</span><span begin="00:12.300" end="00:13.300">节</span><span begin="00:13.300" end="00:14.200">都</span><span begin="00:14.200" end="00:15.200">绽放</span>
                      <span ttm:role="x-bg">(oh let it bloom in 3D space)</span>
                      <span ttm:role="x-translation">Every syllable blooms across stereoscopic depth</span>
                      <span ttm:role="x-roman">Měi yī gè yīn jié dōu zhàn fàng</span>
                    </p>
                    <p begin="00:15.600" end="00:23.000">
                      <span begin="00:15.600" end="00:16.700">穿</span><span begin="00:16.700" end="00:17.800">过</span><span begin="00:17.800" end="00:18.800">玻</span><span begin="00:18.800" end="00:19.800">璃</span><span begin="00:19.800" end="00:20.800">折</span><span begin="00:20.800" end="00:21.900">射</span><span begin="00:21.900" end="00:23.000">微光</span>
                      <span ttm:role="x-bg">(shimmer · echo · stay)</span>
                      <span ttm:role="x-translation">Refracting quiet auroras through borderless glass</span>
                      <span ttm:role="x-roman">Chuān guò bō lí zhé shè wēi guāng</span>
                    </p>
                    <p begin="00:23.400" end="00:31.200">
                      <span begin="00:23.400" end="00:24.500">让</span><span begin="00:24.500" end="00:25.600">旋</span><span begin="00:25.600" end="00:26.700">律</span><span begin="00:26.700" end="00:27.800">停</span><span begin="00:27.800" end="00:28.900">在</span><span begin="00:28.900" end="00:30.000">你</span><span begin="00:30.000" end="00:31.200">眼前</span>
                      <span ttm:role="x-bg">(right beside your workspace)</span>
                      <span ttm:role="x-translation">Let the melody linger softly right before your eyes</span>
                      <span ttm:role="x-roman">Ràng xuán lǜ tíng zài nǐ yǎn qián</span>
                    </p>
                    <p begin="00:31.600" end="00:39.400">
                      <span begin="00:31.600" end="00:32.700">星</span><span begin="00:32.700" end="00:33.700">尘</span><span begin="00:33.700" end="00:34.900">随</span><span begin="00:34.900" end="00:36.000">鼓</span><span begin="00:36.000" end="00:37.100">点</span><span begin="00:37.100" end="00:38.200">缓</span><span begin="00:38.200" end="00:39.400">慢升起</span>
                      <span ttm:role="x-bg">(rising through the quiet night)</span>
                      <span ttm:role="x-translation">Stardust rises gently with the rhythm of the bass</span>
                      <span ttm:role="x-roman">Xīng chén suí gǔ diǎn huǎn màn shēng qǐ</span>
                    </p>
                    <p begin="00:39.800" end="00:47.200">
                      <span begin="00:39.800" end="00:40.900">整</span><span begin="00:40.900" end="00:42.000">间</span><span begin="00:42.000" end="00:43.200">房</span><span begin="00:43.200" end="00:44.400">间</span><span begin="00:44.400" end="00:45.400">成</span><span begin="00:45.400" end="00:46.300">了</span><span begin="00:46.300" end="00:47.200">舞台</span>
                      <span ttm:role="x-bg">(your own spatial lyric theater)</span>
                      <span ttm:role="x-translation">Until your whole room turns into a lyric theater</span>
                      <span ttm:role="x-roman">Zhěng jiān fáng jiān chéng le wǔ tái</span>
                    </p>
                  </div></body>
                </tt>
            """.trimIndent(),
        ),
        SeedTrackSpec(
            id = "demo_twilight",
            fileName = "twilight_pendolo_v2.wav",
            title = "暮色钟摆 (Twilight Pendolo)",
            artist = "Chroma & Echo",
            album = "Hourglass Echoes",
            durationSec = 48,
            bpm = 84,
            rootFreqHz = 196.0,
            palette = ThemePaletteId.TWILIGHT,
            formatHint = "ELRC",
            lyrics = """
                [00:00.70]<00:00.70>黄<00:01.60>昏<00:02.60>的<00:03.50>钟<00:04.50>摆<00:05.50>轻<00:06.40>轻<00:07.30>晃(slowly swaying)
                [00:00.70]The twilight pendulum swings in amber light
                [00:00.70]Huáng hūn de zhōng bǎi qīng qīng huàng
                [00:08.20]<00:08.20>把<00:09.10>秒<00:10.00>针<00:11.10>拆<00:12.00>成<00:13.00>金<00:14.00>色<00:15.00>光
                [00:08.20]Breaking every second into golden beams
                [00:08.20]Bǎ miǎo zhēn chāi chéng jīn sè guāng
                [00:16.00]<00:16.00>旧<00:17.00>唱<00:18.00>片<00:19.10>旋<00:20.10>转<00:21.20>在<00:22.20>桌<00:23.20>旁(spinning softly)
                [00:16.00]An old vinyl spins beside your desk tonight
                [00:24.00]<00:24.00>每<00:25.00>一<00:26.00>次<00:27.00>呼<00:28.00>吸<00:29.00>都<00:30.00>回<00:31.00>响
                [00:24.00]Every gentle breath echoes across the glass
                [00:32.00]<00:32.00>当<00:33.10>余<00:34.20>韵<00:35.30>退<00:36.40>向<00:37.50>深<00:38.50>邃<00:39.50>远<00:40.30>方
                [00:32.00]As echoes fade gently into distant depth
                [00:40.60]<00:40.60>明<00:41.60>天<00:42.60>的<00:43.60>歌<00:44.60>声<00:45.60>在<00:46.50>发<00:47.30>光
                [00:40.60]Tomorrow's melody is already glowing
            """.trimIndent(),
        ),
        SeedTrackSpec(
            id = "demo_sakura",
            fileName = "sakura_neon_v2.wav",
            title = "绯樱夜航 (Sakura Horizon)",
            artist = "Kaze Nocturne",
            album = "Neon Petals EP",
            durationSec = 44,
            bpm = 112,
            rootFreqHz = 261.63,
            palette = ThemePaletteId.SAKURA,
            formatHint = "YRC",
            lyrics = """
                [600,6800](600,800,0)夜(1400,800,0)风(2200,800,0)吹(3000,900,0)过(3900,900,0)绯(4800,1000,0)色(5800,900,0)星(6700,700,0)海
                [7600,6900](7600,800,0)Neo(8400,800,0)n (9200,900,0)pet(10100,800,0)als (10900,900,0)fall (11800,900,0)be(12700,900,0)side (13600,900,0)us
                [14800,7200](14800,900,0)心跳(15700,900,0)和(16600,900,0)和声(17500,950,0)在(18450,950,0)空(19400,950,0)中(20350,950,0)重(21300,700,0)叠
                [22200,7200](22200,900,0)抬(23100,900,0)头(24000,900,0)就(24900,900,0)看(25800,900,0)见(26700,900,0)流(27600,900,0)光(28500,900,0)溢(29400,0,0)出
                [29800,7000](29800,850,0)Fly (30650,850,0)past (31500,900,0)the (32400,900,0)glow(33300,900,0)ing (34200,900,0)or(35100,900,0)bit (36000,800,0)ring
                [37000,6800](37000,900,0)在(37900,900,0)零(38800,900,0)度(39700,900,0)空(40600,900,0)间(41500,900,0)里(42400,900,0)舞(43300,500,0)动
            """.trimIndent(),
        ),
        SeedTrackSpec(
            id = "demo_abyss",
            fileName = "abyss_crystal_v2.wav",
            title = "深海琉璃 (Crystal Abyss)",
            artist = "Glass Harbor",
            album = "Submerged Light",
            durationSec = 44,
            bpm = 88,
            rootFreqHz = 174.61,
            palette = ThemePaletteId.FOLIA_NOIR,
            formatHint = "ELRC",
            lyrics = """
                [00:00.80]<00:00.80>沉<00:01.90>入<00:03.00>一<00:04.00>片<00:05.10>安<00:06.20>静<00:07.30>蓝<00:08.10>色(deep translucent blue)
                [00:00.80]Drifting gently into quiet translucent blue
                [00:08.80]<00:08.80>每<00:09.90>一<00:11.00>缕<00:12.10>波<00:13.20>纹<00:14.30>都<00:15.40>有<00:16.40>温<00:17.20>度
                [00:08.80]Every soft ripple carries warmth in space
                [00:17.80]<00:17.80>光<00:18.90>束<00:20.00>穿<00:21.10>透<00:22.20>琉<00:23.30>璃<00:24.40>棱<00:25.40>镜(refracting softly)
                [00:17.80]Beams scatter softly through the crystal prism
                [00:26.00]<00:26.00>听<00:27.20>见<00:28.40>星<00:29.50>尘<00:30.60>轻<00:31.70>轻<00:32.80>回<00:33.90>应
                [00:26.00]Hearing distant stardust echo back to us
                [00:34.60]<00:34.60>在<00:35.80>无<00:37.00>声<00:38.20>深<00:39.40>海<00:40.60>里<00:41.80>亮<00:42.80>起
                [00:34.60]Shining brightly inside the silent deep sea
            """.trimIndent(),
        ),
    )

    fun ensureDemoTracks(context: Context): List<TrackItem> {
        val dir = File(context.cacheDir, "demo_tracks").apply { mkdirs() }
        val items = SHOWCASE_SPECS.map { spec ->
            val wavFile = File(dir, spec.fileName)
            if (!wavFile.exists() || wavFile.length() < 44_100L) {
                synthesizeWavFile(wavFile, spec.durationSec, spec.bpm, spec.rootFreqHz)
            }
            TrackItem(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                durationMs = spec.durationSec * 1000L,
                sourceType = MusicSourceType.DEMO_SHOWCASE,
                sourceRef = spec.id,
                providerLabel = spec.formatHint,
                audioPath = wavFile.absolutePath,
                coverUrl = DemoCoverArtGenerator.ensureTrackCover(context, spec.id, spec.palette),
                lyricFormatHint = spec.formatHint,
                rawLyrics = spec.lyrics,
                paletteHint = spec.palette,
                bpm = spec.bpm,
            )
        }

        // Seed 1 sample audio + sidecar .ttml in external Music/FoliaSpatial for Local Scanner showcase
        runCatching {
            val baseMusic = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            val localDir = File(baseMusic, "FoliaSpace").apply { mkdirs() }
            val sampleWav = File(localDir, "Emerald_Nebula_Sample.wav")
            val sampleTtml = File(localDir, "Emerald_Nebula_Sample.ttml")
            if (!sampleWav.exists()) {
                synthesizeWavFile(sampleWav, 36, 90, 246.94)
            }
            if (!sampleTtml.exists()) {
                sampleTtml.writeText(
                    """
                    <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
                      <body><div>
                        <p begin="00:00.800" end="00:08.000">
                          <span begin="00:00.800" end="00:02.000">这</span><span begin="00:02.000" end="00:03.200">是</span><span begin="00:03.200" end="00:04.400">头</span><span begin="00:04.400" end="00:05.600">显</span><span begin="00:05.600" end="00:06.800">本</span><span begin="00:06.800" end="00:08.000">地曲目</span>
                          <span ttm:role="x-translation">Loaded directly from sidecar .ttml on your headset</span>
                        </p>
                        <p begin="00:08.600" end="00:16.500">
                          <span begin="00:08.600" end="00:09.900">支</span><span begin="00:09.900" end="00:11.200">持</span><span begin="00:11.200" end="00:12.500">同</span><span begin="00:12.500" end="00:13.800">名</span><span begin="00:13.800" end="00:15.100">逐</span><span begin="00:15.100" end="00:16.500">字歌词</span>
                          <span ttm:role="x-bg">(ttml · yrc · qrc · lrc)</span>
                          <span ttm:role="x-translation">Put your audio and same-name lyric file into Music/FoliaSpace</span>
                        </p>
                        <p begin="00:17.200" end="00:26.000">
                          <span begin="00:17.200" end="00:18.800">翡</span><span begin="00:18.800" end="00:20.400">翠</span><span begin="00:20.400" end="00:22.000">星</span><span begin="00:22.000" end="00:23.600">云</span><span begin="00:23.600" end="00:26.000">轻轻流淌</span>
                          <span ttm:role="x-translation">Emerald nebula gently flowing across the room</span>
                        </p>
                        <p begin="00:26.800" end="00:35.000">
                          <span begin="00:26.800" end="00:28.400">每</span><span begin="00:28.400" end="00:30.000">一</span><span begin="00:30.000" end="00:31.600">帧</span><span begin="00:31.600" end="00:33.200">都</span><span begin="00:33.200" end="00:35.000">为空间而生</span>
                          <span ttm:role="x-translation">Every frame sculpted for spatial listening</span>
                        </p>
                      </div></body>
                    </tt>
                    """.trimIndent(),
                )
            }
        }
        return items
    }

    private fun synthesizeWavFile(target: File, durationSec: Int, bpm: Int, rootHz: Double) {
        val totalFrames = SAMPLE_RATE * durationSec
        val dataSize = totalFrames * CHANNELS * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat PCM
            putShort(CHANNELS.toShort())
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * CHANNELS * 2)
            putShort((CHANNELS * 2).toShort())
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }

        // Lush minor-9th / major-7th 4-chord ambient progression
        val chordsSemitones = arrayOf(
            intArrayOf(0, 3, 7, 10, 14),
            intArrayOf(-4, 0, 3, 7, 10),
            intArrayOf(-7, -4, 0, 3, 7),
            intArrayOf(-5, -1, 2, 7, 11),
        )
        val arpPattern = intArrayOf(0, 2, 3, 4, 2, 1, 3, 0)
        val beatSec = 60.0 / bpm
        val barSec = beatSec * 4.0

        val tmp = File(target.parentFile, "${target.name}.tmp")
        BufferedOutputStream(FileOutputStream(tmp), 64 * 1024).use { out ->
            out.write(header.array())
            val buf = ByteArray(4096)
            var bi = 0
            for (i in 0 until totalFrames) {
                val t = i.toDouble() / SAMPLE_RATE
                val barIndex = ((t / barSec).toInt()) % chordsSemitones.size
                val chord = chordsSemitones[barIndex]
                val beatPos = (t % beatSec) / beatSec
                val eighthPos = (t % (beatSec * 0.5)) / (beatSec * 0.5)
                val arpIdx = ((t / (beatSec * 0.5)).toInt()) % arpPattern.size

                // Soft stereo pad
                var padL = 0.0
                var padR = 0.0
                for ((ci, semi) in chord.withIndex()) {
                    val f = rootHz * 2.0.pow(semi / 12.0)
                    val detune = 1.0 + (ci - 2) * 0.0018
                    val s1 = sin(TWO_PI * f * t)
                    val s2 = sin(TWO_PI * f * detune * t + ci * 0.4)
                    val w = 0.075 / (1.0 + ci * 0.15)
                    padL += (s1 * 0.7 + s2 * 0.3) * w
                    padR += (s2 * 0.7 + s1 * 0.3) * w
                }

                // Dynamic groove contrast: soft intro/bridge vs punchy chorus beats for real FFT separation
                val groove = if (barIndex % 4 == 0 && t < 3.0) 0.45 else 1.0
                val bassFreq = (rootHz * 0.5) * 2.0.pow(chord[0] / 12.0)
                val bassEnv = exp(-beatPos * 2.3) * 0.28 * groove
                val bass = (sin(TWO_PI * bassFreq * t) + 0.35 * sin(TWO_PI * bassFreq * 2.0 * t)) * bassEnv

                // Expressive vocal-range lead synth melody (700..2200 Hz)
                val melodyNote = chord[(barIndex + arpPattern[arpIdx]) % chord.size]
                val leadFreq = rootHz * 4.0 * 2.0.pow(melodyNote / 12.0)
                val leadEnv = exp(-eighthPos * 3.8) * 0.14 * groove
                val arp = sin(TWO_PI * leadFreq * t) * leadEnv + sin(TWO_PI * leadFreq * 1.5 * t) * leadEnv * 0.28

                // Punchy kick drum thump (52..135 Hz)
                val kickFreq = 52.0 + 83.0 * exp(-beatPos * 22.0)
                val kick = sin(TWO_PI * kickFreq * beatPos * beatSec) * exp(-beatPos * 8.5) * 0.36 * groove

                // Crisp high-frequency shimmer burst (5.5k..7.8k Hz) on off-beats for real treble FFT energy
                val offBeat = ((t + beatSec * 0.5) % beatSec) / beatSec
                val hatEnv = exp(-offBeat * 28.0) * 0.08 * groove
                val shimmer = (sin(TWO_PI * 5840.0 * t) + sin(TWO_PI * 7420.0 * t) * 0.65) * hatEnv

                // Fade in / out envelope
                val masterFade = when {
                    t < 0.8 -> t / 0.8
                    t > durationSec - 2.0 -> ((durationSec - t) / 2.0).coerceAtLeast(0.0)
                    else -> 1.0
                }

                val left = ((padL + bass + arp * 0.85 + kick + shimmer) * masterFade).coerceIn(-0.96, 0.96)
                val right = ((padR + bass + arp * 1.15 + kick + shimmer) * masterFade).coerceIn(-0.96, 0.96)

                val lPcm = (left * 32767.0).toInt()
                val rPcm = (right * 32767.0).toInt()
                buf[bi++] = (lPcm and 0xFF).toByte()
                buf[bi++] = ((lPcm shr 8) and 0xFF).toByte()
                buf[bi++] = (rPcm and 0xFF).toByte()
                buf[bi++] = ((rPcm shr 8) and 0xFF).toByte()
                if (bi >= buf.size) {
                    out.write(buf, 0, bi)
                    bi = 0
                }
            }
            if (bi > 0) out.write(buf, 0, bi)
        }
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }
}
