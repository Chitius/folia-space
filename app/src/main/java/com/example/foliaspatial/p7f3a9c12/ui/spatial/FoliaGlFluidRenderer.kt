package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.GLUtils
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

private const val GL_TAG = "FoliaGlFluid"

/**
 * Offscreen EGL14 + OpenGL ES 3.0 (`#version 300 es`) hardware shader renderer
 * implementing Desktop `folia-major v0.8.4`'s verbatim `<MeshGradient>` +
 * 5-pass coupled-cosine `<Dithering shape="warp" type="4x4">` + W3C `soft-light`
 * flowing-sand composite at `1152×648`.
 *
 * Output is read back into a ping-pong ARGB Bitmap drawn through `#Uni-Render#`-proven
 * `Canvas.drawImage`, avoiding `RuntimeShader` IPC bugs while preserving exact GPU fidelity.
 */
internal class FoliaGlFluidRenderer(
    val width: Int = 1152,
    val height: Int = 648,
) {
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program: Int = 0
    private var vbo: Int = 0
    private var coverTexId: Int = 0
    private var sharpCoverTexId: Int = 0
    private var lastCoverVersion: Int = -1
    private var lastSharpCoverVersion: Int = -1
    private var readBuffer: ByteBuffer? = null
    private var initialized = false
    private var failed = false
    private val anchorsArray = FloatArray(12)
    private val colorsArray = FloatArray(18)

    // Cached uniform locations
    private var uResolutionLoc = -1
    private var uDisplayAspectLoc = -1
    private var uModeLoc = -1
    private var uLatentLayerLoc = -1
    private var uNomandEffectLoc = -1
    private var uMeshTimeLoc = -1
    private var uDitherTimeLoc = -1
    private var uDistortionLoc = -1
    private var uSwirlLoc = -1
    private var uPxSizeLoc = -1
    private var uDitherScaleLoc = -1
    private var uDitherOpacityLoc = -1
    private var uOverlayOpacityLoc = -1
    private var uEnergyLoc = -1
    private var uBeatLoc = -1
    private var uVocalLoc = -1
    private var uWallTimeLoc = -1
    private var uHasCoverLoc = -1
    private var uHasSharpCoverLoc = -1
    private var uCoverTexLoc = -1
    private var uSharpCoverTexLoc = -1
    private var uDeepBaseLoc = -1
    private var uDitherBackLoc = -1
    private var uDitherFrontLoc = -1
    private var uColorsLoc = -1
    private var uAnchorsLoc = -1
    private var uIsDaylightLoc = -1
    private var uNomandOriginalColorsLoc = -1
    private var uInkPrimaryLoc = -1
    private var uInkAccentLoc = -1

    private fun ensureInitialized(): Boolean {
        if (initialized) return true
        if (failed) return false

        return runCatching {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay === EGL14.EGL_NO_DISPLAY) error("eglGetDisplay failed")

            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
                error("eglInitialize failed")
            }

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] <= 0 ||
                configs[0] == null
            ) {
                error("eglChooseConfig failed")
            }

            val ctxAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
                EGL14.EGL_NONE,
            )
            eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext === EGL14.EGL_NO_CONTEXT) error("eglCreateContext(ES3) failed")

            val pbufAttribs = intArrayOf(
                EGL14.EGL_WIDTH, width,
                EGL14.EGL_HEIGHT, height,
                EGL14.EGL_NONE,
            )
            eglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, configs[0], pbufAttribs, 0)
            if (eglSurface === EGL14.EGL_NO_SURFACE) error("eglCreatePbufferSurface failed")

            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                error("eglMakeCurrent failed")
            }

            val vs = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER_300)
            val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_300)
            val prog = GLES30.glCreateProgram()
            GLES30.glAttachShader(prog, vs)
            GLES30.glAttachShader(prog, fs)
            GLES30.glLinkProgram(prog)
            val linkStatus = IntArray(1)
            GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
            GLES30.glDeleteShader(vs)
            GLES30.glDeleteShader(fs)
            if (linkStatus[0] == 0) {
                val info = GLES30.glGetProgramInfoLog(prog)
                GLES30.glDeleteProgram(prog)
                error("Program link failed: $info")
            }
            program = prog

            // Fullscreen quad (two triangles)
            val quadData = floatArrayOf(
                -1f, -1f,
                1f, -1f,
                -1f, 1f,
                1f, 1f,
            )
            val fb: FloatBuffer = ByteBuffer.allocateDirect(quadData.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(quadData)
            fb.position(0)

            val vbos = IntArray(1)
            GLES30.glGenBuffers(1, vbos, 0)
            vbo = vbos[0]
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quadData.size * 4, fb, GLES30.GL_STATIC_DRAW)

            val texIds = IntArray(2)
            GLES30.glGenTextures(2, texIds, 0)
            coverTexId = texIds[0]
            sharpCoverTexId = texIds[1]
            for (texId in texIds) {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            }

            uResolutionLoc = GLES30.glGetUniformLocation(program, "u_resolution")
            uDisplayAspectLoc = GLES30.glGetUniformLocation(program, "u_displayAspect")
            uModeLoc = GLES30.glGetUniformLocation(program, "u_mode")
            uLatentLayerLoc = GLES30.glGetUniformLocation(program, "u_latentLayer")
            uNomandEffectLoc = GLES30.glGetUniformLocation(program, "u_nomandEffect")
            uMeshTimeLoc = GLES30.glGetUniformLocation(program, "u_meshTime")
            uDitherTimeLoc = GLES30.glGetUniformLocation(program, "u_ditherTime")
            uDistortionLoc = GLES30.glGetUniformLocation(program, "u_distortion")
            uSwirlLoc = GLES30.glGetUniformLocation(program, "u_swirl")
            uPxSizeLoc = GLES30.glGetUniformLocation(program, "u_pxSize")
            uDitherScaleLoc = GLES30.glGetUniformLocation(program, "u_ditherScale")
            uDitherOpacityLoc = GLES30.glGetUniformLocation(program, "u_ditherOpacity")
            uOverlayOpacityLoc = GLES30.glGetUniformLocation(program, "u_overlayOpacity")
            uEnergyLoc = GLES30.glGetUniformLocation(program, "u_energy")
            uBeatLoc = GLES30.glGetUniformLocation(program, "u_beat")
            uVocalLoc = GLES30.glGetUniformLocation(program, "u_vocal")
            uWallTimeLoc = GLES30.glGetUniformLocation(program, "u_wallTime")
            uHasCoverLoc = GLES30.glGetUniformLocation(program, "u_hasCover")
            uHasSharpCoverLoc = GLES30.glGetUniformLocation(program, "u_hasSharpCover")
            uCoverTexLoc = GLES30.glGetUniformLocation(program, "u_coverTex")
            uSharpCoverTexLoc = GLES30.glGetUniformLocation(program, "u_sharpCoverTex")
            uDeepBaseLoc = GLES30.glGetUniformLocation(program, "u_deepBase")
            uDitherBackLoc = GLES30.glGetUniformLocation(program, "u_ditherBack")
            uDitherFrontLoc = GLES30.glGetUniformLocation(program, "u_ditherFront")
            uColorsLoc = GLES30.glGetUniformLocation(program, "u_colors")
            uAnchorsLoc = GLES30.glGetUniformLocation(program, "u_anchors")
            uIsDaylightLoc = GLES30.glGetUniformLocation(program, "u_isDaylight")
            uNomandOriginalColorsLoc = GLES30.glGetUniformLocation(program, "u_nomandOriginalColors")
            uInkPrimaryLoc = GLES30.glGetUniformLocation(program, "u_inkPrimary")
            uInkAccentLoc = GLES30.glGetUniformLocation(program, "u_inkAccent")

            GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 4)
            readBuffer = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            initialized = true
            Log.i(GL_TAG, "GLES30 flowing-sand renderer initialized (${width}x$height)")
            true
        }.onFailure { err ->
            Log.w(GL_TAG, "GLES30 init failed, falling back to CPU renderer: ${err.message}")
            failed = true
            release()
        }.getOrDefault(false)
    }

    fun renderToBitmap(
        target: Bitmap,
        mode: FoliaBackgroundMode,
        latentDisplayMode: LatentDisplayMode,
        palette: CoverFluidPalette,
        coverBitmap: Bitmap?,
        coverVersion: Int,
        meshTime: Float,
        ditherTime: Float,
        energy: Float,
        bassNorm: Float,
        vibrancy: Float,
        beatOnset: Float = 0f,
        vocalNorm: Float = 0f,
        wallTimeSec: Float = 0f,
        sharpCoverBitmap: Bitmap? = null,
        sharpCoverVersion: Int = 0,
        nomandEffect: NomandEffectMode = NomandEffectMode.DITHERING,
        displayAspect: Float = width.toFloat() / height.toFloat().coerceAtLeast(1f),
        isDaylight: Boolean = false,
        nomandOriginalColors: Boolean = false,
    ): Boolean {
        if (!ensureInitialized()) return false
        if (target.width != width || target.height != height || target.isRecycled) {
            return false
        }
        val buf = readBuffer ?: return false

        return runCatching {
            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                return false
            }

            // Upload soft-blurred cover texture onto GL_TEXTURE0 only when song cover changes
            val hasCover = coverBitmap != null && !coverBitmap.isRecycled
            if (hasCover && coverVersion != lastCoverVersion) {
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, coverTexId)
                GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, coverBitmap, 0)
                lastCoverVersion = coverVersion
            }

            // Upload sharp cover texture onto GL_TEXTURE1 only when song cover changes
            val hasSharpCover = sharpCoverBitmap != null && !sharpCoverBitmap.isRecycled
            if (hasSharpCover && sharpCoverVersion != lastSharpCoverVersion) {
                GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sharpCoverTexId)
                GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, sharpCoverBitmap, 0)
                lastSharpCoverVersion = sharpCoverVersion
            }

            GLES30.glViewport(0, 0, width, height)
            GLES30.glUseProgram(program)

            GLES30.glUniform2f(uResolutionLoc, width.toFloat(), height.toFloat())
            GLES30.glUniform1f(uDisplayAspectLoc, displayAspect.coerceIn(0.20f, 6.0f))
            val modeIdx = when (mode) {
                FoliaBackgroundMode.LATENT -> 0
                FoliaBackgroundMode.MONET -> 1
                FoliaBackgroundMode.NOMAND -> 2
                FoliaBackgroundMode.SORA -> 3
                FoliaBackgroundMode.COMMON -> 4
            }
            val latentLayer = when (latentDisplayMode) {
                LatentDisplayMode.BOTH -> 0
                LatentDisplayMode.DITHERING -> 1
                LatentDisplayMode.MESH -> 2
            }
            val nomandIdx = when (nomandEffect) {
                NomandEffectMode.DITHERING -> 0
                NomandEffectMode.FLUTED_GLASS -> 1
                NomandEffectMode.PAPER_TEXTURE -> 2
                NomandEffectMode.HALFTONE_DOTS -> 3
                NomandEffectMode.LENS_DISTORTION -> 4
            }
            GLES30.glUniform1i(uModeLoc, modeIdx)
            GLES30.glUniform1i(uLatentLayerLoc, latentLayer)
            GLES30.glUniform1i(uNomandEffectLoc, nomandIdx)
            GLES30.glUniform1f(uMeshTimeLoc, meshTime)
            GLES30.glUniform1f(uDitherTimeLoc, ditherTime)
            val safeBeat = beatOnset.coerceIn(0f, 1.2f)
            GLES30.glUniform1f(uDistortionLoc, 0.80f + energy * 0.65f + safeBeat * 0.42f)
            GLES30.glUniform1f(uSwirlLoc, 0.10f + vocalNorm * 0.38f + safeBeat * 0.14f)

            // Precompute 6 MeshGradient anchor positions on CPU once per frame (eliminates 12-24 trig calls/px)
            val anchorT = 0.5 * (meshTime.toDouble() + 41.5) + safeBeat.toDouble() * 0.15
            for (i in 0 until 6) {
                val fi = i.toDouble()
                val a = fi * 0.37
                val b = 0.6 + ((fi / 3.0) - kotlin.math.floor(fi / 3.0)) * 0.9
                val c = 0.8 + (((fi + 1.0) / 4.0) - kotlin.math.floor((fi + 1.0) / 4.0))
                anchorsArray[i * 2] = (0.5 + 0.5 * kotlin.math.sin(anchorT * b + a)).toFloat()
                anchorsArray[i * 2 + 1] = (0.5 + 0.5 * kotlin.math.cos(anchorT * c + a * 1.5)).toFloat()
            }
            GLES30.glUniform2fv(uAnchorsLoc, 6, anchorsArray, 0)

            // Upstream Bi dynamic Bayer cell contraction & radial zoom pulse:
            // stays fine (~1.14) and subtle (~0.31) at rest, while shimmering/pulsing crisply on beats.
            val pxSizeDynamic = (1.16f - (bassNorm * 0.20f + safeBeat * 0.14f)).coerceIn(0.85f, 1.18f)
            val ditherScale = 1.015f + bassNorm * 0.032f + safeBeat * 0.028f
            GLES30.glUniform1f(uPxSizeLoc, pxSizeDynamic)
            GLES30.glUniform1f(uDitherScaleLoc, ditherScale)
            GLES30.glUniform1f(uDitherOpacityLoc, (0.31f + bassNorm * 0.13f + safeBeat * 0.12f).coerceIn(0.26f, 0.56f))
            val overlayOp = (1f - vibrancy.coerceIn(0.25f, 0.96f) * 0.78f).coerceIn(0.12f, 0.38f)
            GLES30.glUniform1f(uOverlayOpacityLoc, overlayOp)
            GLES30.glUniform1f(uEnergyLoc, energy.coerceIn(0f, 1.4f))
            GLES30.glUniform1f(uBeatLoc, safeBeat)
            GLES30.glUniform1f(uVocalLoc, vocalNorm.coerceIn(0f, 1.2f))
            GLES30.glUniform1f(uWallTimeLoc, wallTimeSec)
            GLES30.glUniform1i(uHasCoverLoc, if (hasCover) 1 else 0)
            GLES30.glUniform1i(uHasSharpCoverLoc, if (hasSharpCover) 1 else 0)

            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, coverTexId)
            GLES30.glUniform1i(uCoverTexLoc, 0)

            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sharpCoverTexId)
            GLES30.glUniform1i(uSharpCoverTexLoc, 1)

            val dR = palette.deepBase.red
            val dG = palette.deepBase.green
            val dB = palette.deepBase.blue
            val c1R = palette.primary.red
            val c1G = palette.primary.green
            val c1B = palette.primary.blue
            val c2R = palette.secondary.red
            val c2G = palette.secondary.green
            val c2B = palette.secondary.blue
            val c3R = palette.accent.red
            val c3G = palette.accent.green
            val c3B = palette.accent.blue

            GLES30.glUniform3f(uDeepBaseLoc, dR, dG, dB)
            GLES30.glUniform1f(uIsDaylightLoc, if (isDaylight) 1.0f else 0.0f)
            GLES30.glUniform1f(uNomandOriginalColorsLoc, if (nomandOriginalColors) 1.0f else 0.0f)
            GLES30.glUniform3f(uInkPrimaryLoc, palette.inkPrimary.red, palette.inkPrimary.green, palette.inkPrimary.blue)
            GLES30.glUniform3f(uInkAccentLoc, palette.inkAccent.red, palette.inkAccent.green, palette.inkAccent.blue)

            val fR: Float
            val fG: Float
            val fB: Float
            if (isDaylight) {
                // Daylight Xuan-paper balance: deepBase back + mid-tone ink/accent front (no harsh whitewash or black crush)
                fR = (c1R * 0.56f + palette.inkAccent.red * 0.44f).coerceIn(0.28f, 0.72f)
                fG = (c1G * 0.56f + palette.inkAccent.green * 0.44f).coerceIn(0.28f, 0.72f)
                fB = (c1B * 0.56f + palette.inkAccent.blue * 0.44f).coerceIn(0.28f, 0.72f)
            } else {
                // Match upstream zi(): natural mid-tone ditheringFront (no harsh whitewash) & true deepBase back
                val pLuma = 0.2126f * c1R + 0.7152f * c1G + 0.0722f * c1B
                val targetLift = (0.46f / pLuma.coerceAtLeast(0.08f)).coerceIn(0.85f, 1.55f)
                fR = (c1R * targetLift).coerceIn(0f, 0.78f)
                fG = (c1G * targetLift).coerceIn(0f, 0.78f)
                fB = (c1B * targetLift).coerceIn(0f, 0.78f)
            }
            GLES30.glUniform3f(uDitherFrontLoc, fR, fG, fB)
            GLES30.glUniform3f(uDitherBackLoc, dR, dG, dB)

            // 6 moving MeshGradient anchor colors mirroring Desktop folia-major zi()
            val c5Scale = if (isDaylight) 1.0f else 0.88f
            colorsArray[0] = c1R; colorsArray[1] = c1G; colorsArray[2] = c1B
            colorsArray[3] = c2R; colorsArray[4] = c2G; colorsArray[5] = c2B
            colorsArray[6] = c3R; colorsArray[7] = c3G; colorsArray[8] = c3B
            colorsArray[9] = c1R * 0.55f + c2R * 0.45f
            colorsArray[10] = c1G * 0.55f + c2G * 0.45f
            colorsArray[11] = c1B * 0.55f + c2B * 0.45f
            colorsArray[12] = dR; colorsArray[13] = dG; colorsArray[14] = dB
            colorsArray[15] = fR * c5Scale; colorsArray[16] = fG * c5Scale; colorsArray[17] = fB * c5Scale
            GLES30.glUniform3fv(uColorsLoc, 6, colorsArray, 0)

            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
            GLES30.glDisableVertexAttribArray(0)

            buf.rewind()
            GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
            buf.rewind()
            target.copyPixelsFromBuffer(buf)
            true
        }.onFailure { err ->
            Log.w(GL_TAG, "GLES30 draw error: ${err.message}")
        }.getOrDefault(false)
    }

    fun release() {
        runCatching {
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            }
            if (program != 0) {
                GLES30.glDeleteProgram(program)
                program = 0
            }
            if (vbo != 0) {
                GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
                vbo = 0
            }
            if (coverTexId != 0) {
                GLES30.glDeleteTextures(1, intArrayOf(coverTexId), 0)
                coverTexId = 0
            }
            if (sharpCoverTexId != 0) {
                GLES30.glDeleteTextures(1, intArrayOf(sharpCoverTexId), 0)
                sharpCoverTexId = 0
            }
            lastCoverVersion = -1
            lastSharpCoverVersion = -1
            if (eglSurface !== EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(eglDisplay, eglSurface)
                eglSurface = EGL14.EGL_NO_SURFACE
            }
            if (eglContext !== EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(eglDisplay, eglContext)
                eglContext = EGL14.EGL_NO_CONTEXT
            }
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglTerminate(eglDisplay)
                eglDisplay = EGL14.EGL_NO_DISPLAY
            }
        }
        initialized = false
        readBuffer = null
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(shader)
            GLES30.glDeleteShader(shader)
            error("Shader compile failed: $log")
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER_300 = """#version 300 es
layout(location = 0) in vec2 a_pos;
out vec2 v_uv;
void main() {
    // glReadPixels row 0 (a_pos.y = -1) maps to Android Bitmap row 0 (top of screen = uv.y 0.0)
    v_uv = vec2(a_pos.x * 0.5 + 0.5, a_pos.y * 0.5 + 0.5);
    gl_Position = vec4(a_pos, 0.0, 1.0);
}
"""

        private const val FRAGMENT_SHADER_300 = """#version 300 es
precision highp float;

in vec2 v_uv;
out vec4 fragColor;

uniform vec2 u_resolution;
uniform float u_displayAspect;
uniform int u_mode;
uniform int u_latentLayer;
uniform int u_nomandEffect;
uniform float u_meshTime;
uniform float u_ditherTime;
uniform float u_distortion;
uniform float u_swirl;
uniform float u_pxSize;
uniform float u_ditherScale;
uniform float u_ditherOpacity;
uniform float u_overlayOpacity;
uniform float u_energy;
uniform float u_beat;
uniform float u_vocal;
uniform float u_wallTime;
uniform int u_hasCover;
uniform int u_hasSharpCover;
uniform sampler2D u_coverTex;
uniform sampler2D u_sharpCoverTex;
uniform vec3 u_deepBase;
uniform vec3 u_ditherBack;
uniform vec3 u_ditherFront;
uniform vec3 u_colors[6];
uniform vec2 u_anchors[6];
uniform float u_isDaylight;
uniform float u_nomandOriginalColors;
uniform vec3 u_inkPrimary;
uniform vec3 u_inkAccent;

const int bayer4x4[16] = int[16](
    0,  8,  2, 10,
   12,  4, 14,  6,
    3, 11,  1,  9,
   15,  7, 13,  5
);

// Verbatim folia-major ImageDithering 8x8 Bayer ordered matrix
const int bayer8x8[64] = int[64](
    0, 32,  8, 40,  2, 34, 10, 42,
   48, 16, 56, 24, 50, 18, 58, 26,
   12, 44,  4, 36, 14, 46,  6, 38,
   60, 28, 52, 20, 62, 30, 54, 22,
    3, 35, 11, 43,  1, 33,  9, 41,
   51, 19, 59, 27, 49, 17, 57, 25,
   15, 47,  7, 39, 13, 45,  5, 37,
   63, 31, 55, 23, 61, 29, 53, 21
);

vec2 rotate2d(vec2 v, float a) {
    float s = sin(a);
    float c = cos(a);
    return vec2(v.x * c - v.y * s, v.x * s + v.y * c);
}

float getBayer4x4(vec2 uv) {
    ivec2 pos = ivec2(fract(uv / 4.0) * 4.0);
    pos = clamp(pos, ivec2(0), ivec2(3));
    return float(bayer4x4[pos.y * 4 + pos.x]) / 16.0;
}

float getBayer8x8(vec2 uv) {
    ivec2 pos = ivec2(fract(uv / 8.0) * 8.0);
    pos = clamp(pos, ivec2(0), ivec2(7));
    return float(bayer8x8[pos.y * 8 + pos.x]) / 64.0;
}

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float valueNoise(vec2 st) {
    vec2 i = floor(st);
    vec2 f = fract(st);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// Aspect-correct cover framing (maps square 1:1 album cover cleanly into live stage aspect ratio)
vec2 aspectCoverUv(vec2 uv) {
    float aspect = max(u_displayAspect, 0.20);
    vec2 c = uv - vec2(0.5);
    if (aspect > 1.0) {
        c.y /= aspect;
    } else {
        c.x *= aspect;
    }
    return c + vec2(0.5);
}

vec3 sampleProceduralField(vec2 uv) {
    float t = u_meshTime * 0.25;
    vec2 p = uv - vec2(0.5);
    float w1 = 0.5 + 0.5 * sin(p.x * 4.2 + p.y * 2.8 + t);
    float w2 = 0.5 + 0.5 * cos(p.x * 3.1 - p.y * 4.4 - t * 0.7);
    vec3 base = mix(u_deepBase, u_colors[0], w1 * 0.78);
    base = mix(base, u_colors[1], w2 * 0.45);
    float glow = exp(-dot(p + vec2(0.18, 0.08), p + vec2(0.18, 0.08)) * 4.8);
    return clamp(base + u_colors[2] * glow * 0.36, 0.0, 1.0);
}

vec3 sampleSharpCover(vec2 uv) {
    vec2 clamped = clamp(uv, vec2(0.0), vec2(1.0));
    if (u_hasSharpCover == 1) {
        return texture(u_sharpCoverTex, clamped).rgb;
    } else if (u_hasCover == 1) {
        return texture(u_coverTex, clamped).rgb;
    }
    return sampleProceduralField(clamped);
}

vec3 rampMonetWash(float luma, vec3 shadowCol, vec3 midCol, vec3 hiCol) {
    if (luma <= 0.55) {
        return mix(shadowCol, midCol, clamp(luma / 0.55, 0.0, 1.0));
    }
    return mix(midCol, hiCol, clamp((luma - 0.55) / 0.45, 0.0, 1.0));
}

// Verbatim folia-major <MeshGradient> shader with CPU-precomputed u_anchors[6]
vec3 sampleMeshGradient(vec2 baseUv) {
    vec2 uv = baseUv;
    float t = 0.5 * (u_meshTime + 41.5) + u_beat * 0.15;
    float radius = smoothstep(0.0, 1.0, length(uv - 0.5));
    float center = 1.0 - radius;
    for (float i = 1.0; i <= 2.0; i += 1.0) {
        float sy = smoothstep(0.0, 1.0, uv.y);
        float sx = smoothstep(0.0, 1.0, uv.x);
        uv.x += u_distortion * center / i * sin(t + i * 0.4 * sy) * cos(0.2 * t + i * 2.4 * sy);
        uv.y += u_distortion * center / i * cos(t + i * 2.0 * sx);
    }
    vec2 uvRot = rotate2d(uv - 0.5, -3.0 * u_swirl * radius) + 0.5;

    vec3 col = vec3(0.0);
    float totalW = 0.0;
    for (int i = 0; i < 6; i++) {
        vec2 diff = uvRot - u_anchors[i];
        float d2 = dot(diff, diff);
        float d1 = sqrt(d2);
        float w = 1.0 / (d2 * d1 * sqrt(d1) + 1e-3);
        col += u_colors[i] * w;
        totalW += w;
    }
    return clamp(col / max(1e-4, totalW), 0.0, 1.0);
}

// Single-pass verbatim folia-major <Dithering shape="warp" type="4x4"> flowing-sand shader (mono)
float sampleWarpSandMask(vec2 fragPx) {
    float pxSize = max(0.85, u_pxSize);
    float dScale = max(0.95, u_ditherScale);
    float dispAspect = max(u_displayAspect, 0.20);
    float bufAspect = u_resolution.x / max(u_resolution.y, 1.0);
    vec2 centeredPx = (fragPx - 0.5 * u_resolution) / dScale;
    vec2 pxStep = vec2(pxSize * (bufAspect / dispAspect), pxSize);
    vec2 pxSizeUV = centeredPx / pxStep;
    float refScale = 600.0 / max(u_resolution.y, 1.0);
    vec2 canvasPixelizedUV = (floor(pxSizeUV) + 0.5) * pxSize;

    vec2 shapeUV = canvasPixelizedUV * (0.0062 * refScale);
    float t = 0.5 * u_ditherTime + u_beat * 0.14;
    for (float i = 1.0; i < 6.0; i += 1.0) {
        shapeUV.x += 0.6 / i * cos(i * 2.5 * shapeUV.y + t);
        shapeUV.y += 0.6 / i * cos(i * 1.5 * shapeUV.x + t);
    }
    float shape = smoothstep(0.02, 1.0, 0.15 / max(0.001, abs(sin(t - shapeUV.y - shapeUV.x))));
    float bayer = getBayer4x4(pxSizeUV) - 0.5;
    return step(0.5, shape + bayer);
}

// Exact W3C CSS mix-blend-mode: soft-light
vec3 softLightChannel(vec3 b, vec3 s) {
    vec3 lo = b - (1.0 - 2.0 * s) * b * (1.0 - b);
    vec3 d = mix(sqrt(max(b, vec3(0.0))), ((16.0 * b - 12.0) * b + 4.0) * b, step(b, vec3(0.25)));
    vec3 hi = b + (2.0 * s - 1.0) * (d - b);
    return clamp(mix(lo, hi, step(vec3(0.5), s)), 0.0, 1.0);
}

// Verbatim upstream MonetBackground 240s periodic 2-octave smooth random walk (vo / go / ho)
float monetHash(float idx, float seed) {
    return fract(sin(idx * 127.1 + seed * 311.7) * 43758.5453);
}

float monetPeriodicNoise(float x, float period, float seed) {
    float i = floor(x);
    float f = x - i;
    float u = f * f * (3.0 - 2.0 * f);
    float i0 = mod(mod(i, period) + period, period);
    float i1 = mod(i0 + 1.0, period);
    return mix(monetHash(i0, seed), monetHash(i1, seed), u);
}

float monetRandomWalk(float phase76, float seed) {
    float n1 = monetPeriodicNoise(phase76, 76.0, seed);
    float n2 = monetPeriodicNoise(phase76 * 2.0, 152.0, seed + 17.31);
    return (n1 * 0.68 + n2 * 0.32) * 2.0 - 1.0;
}

void main() {
    vec2 uv = v_uv;
    vec3 col = u_deepBase;

    if (u_mode == 0) {
        // 0: 隐现 (LATENT) — instant zero-phase-lag beat scale/saturation/brightness pulse on MeshGradient
        float meshZoom = 1.025 + u_energy * 0.028 + u_beat * 0.032;
        float brightBase = (u_isDaylight > 0.5)
            ? (0.98 + u_energy * 0.03 + u_beat * 0.03)
            : (0.94 + u_energy * 0.15 + u_beat * 0.10);
        vec2 zoomedUv = (uv - vec2(0.5)) / meshZoom + vec2(0.5);
        if (u_latentLayer == 2) {
            vec3 meshCol = sampleMeshGradient(zoomedUv);
            float mLuma = dot(meshCol, vec3(0.2126, 0.7152, 0.0722));
            meshCol = mix(vec3(mLuma), meshCol, 1.04 + u_vocal * 0.34);
            col = clamp(meshCol * brightBase, 0.0, 1.0);
        } else if (u_latentLayer == 1) {
            float res = sampleWarpSandMask(gl_FragCoord.xy);
            col = mix(u_ditherBack, u_ditherFront, res);
        } else {
            vec3 meshCol = sampleMeshGradient(zoomedUv);
            float mLuma = dot(meshCol, vec3(0.2126, 0.7152, 0.0722));
            meshCol = mix(vec3(mLuma), meshCol, 1.04 + u_vocal * 0.34);
            meshCol = clamp(meshCol * brightBase, 0.0, 1.0);
            float res = sampleWarpSandMask(gl_FragCoord.xy);
            vec3 ditherCol = mix(u_ditherBack, u_ditherFront, res);
            col = mix(meshCol, softLightChannel(meshCol, ditherCol), u_ditherOpacity);
        }
    } else if (u_mode == 1) {
        // 1: 莫奈 (MONET) — Desktop soft-focus hazy cover + continuous 240s random walk drift + paper texture
        float t = u_wallTime * 0.22;
        float aspect = max(u_displayAspect, 0.20);
        float bufAspect = u_resolution.x / max(u_resolution.y, 1.0);

        // Upstream MonetBackground periodic random walk active regardless of play/pause
        float phase76 = (u_wallTime / 240.0) * 76.0;
        float strength = 0.85;
        float maxTravel = 0.034 * strength;
        float minScale = 1.0 + maxTravel * 2.0 + 0.012;
        float scaleRange = 0.038 * strength;
        vec2 drift = vec2(
            monetRandomWalk(phase76, 12.9898),
            monetRandomWalk(phase76, 78.233)
        ) * maxTravel;
        float driftScale = minScale + scaleRange * (monetRandomWalk(phase76, 39.425) * 0.5 + 0.5);
        vec2 baseCovUv = aspectCoverUv(uv);
        vec2 suv = clamp((baseCovUv - vec2(0.5)) / driftScale + vec2(0.5) + drift, vec2(0.0), vec2(1.0));

        // Sort (u_deepBase, u_colors[0]) by luma so both dark-room & daylight Xuan-paper ramps stay ordered
        float baseLuma = dot(u_deepBase, vec3(0.2126, 0.7152, 0.0722));
        float priLuma = dot(u_colors[0], vec3(0.2126, 0.7152, 0.0722));
        vec3 monetShadowCol = (baseLuma <= priLuma) ? u_deepBase : u_colors[0];
        vec3 monetHiCol = (baseLuma <= priLuma) ? u_colors[0] : u_deepBase;
        vec3 monetMidCol = (u_isDaylight > 0.5) ? mix(u_colors[2], monetHiCol, 0.28) : u_colors[2];

        if (u_hasCover == 1) {
            vec3 cov = texture(u_coverTex, suv).rgb;
            float luma = dot(cov, vec3(0.2126, 0.7152, 0.0722));
            // Preserve recognizable soft-focus artwork with gentle saturation boost (~1.24 dark / ~1.12 daylight)
            float satBoost = (u_isDaylight > 0.5) ? 1.12 : 1.24;
            col = clamp(mix(vec3(luma), cov, satBoost), 0.0, 1.0);
            if (u_isDaylight > 0.5) {
                col = mix(col, u_deepBase, 0.26);
            }
            // Light theme color wash (keeps cover composition crisp and identifiable)
            vec3 washTarget = rampMonetWash(luma, monetShadowCol, monetMidCol, monetHiCol);
            col = mix(col, washTarget, (u_isDaylight > 0.5) ? 0.22 : 0.16);
        } else {
            // Graceful palette fallback matching Desktop linear-gradient(135deg, accent, bg, primary)
            float diagFallback = clamp(uv.x * 0.55 + uv.y * 0.45 + 0.06 * sin(t * 0.7), 0.0, 1.0);
            if (diagFallback < 0.5) {
                col = mix(mix(u_deepBase, u_colors[2], 0.36), u_deepBase, diagFallback * 2.0);
            } else {
                col = mix(u_deepBase, mix(u_deepBase, u_colors[0], 0.32), (diagFallback - 0.5) * 2.0);
            }
        }

        // Subtle diagonal luminous theme tint echoing Desktop worker b()
        float diag = clamp(uv.x * 0.52 + uv.y * 0.48, 0.0, 1.0);
        vec3 diagTint = (diag < 0.44)
            ? mix(u_colors[2], u_deepBase, diag / 0.44)
            : mix(u_deepBase, u_colors[0], (diag - 0.44) / 0.56);
        float diagAlpha = (diag < 0.44)
            ? mix(0.09, 0.08, diag / 0.44)
            : mix(0.08, 0.06, (diag - 0.44) / 0.56);
        col = mix(col, diagTint, diagAlpha);

        // Radial accent glow anchored around (0.18, 0.34)
        vec2 glowDelta = (uv - vec2(0.18, 0.34)) * vec2(1.0, 1.0 / max(aspect, 0.5));
        float glowDist = length(glowDelta) / 0.55;
        float glowMask = clamp(1.0 - smoothstep(0.0, 1.0, glowDist), 0.0, 1.0);
        float glowStrength = (u_isDaylight > 0.5) ? (0.065 + u_energy * 0.025) : (0.16 + u_energy * 0.05);
        col += u_colors[2] * (glowMask * glowMask) * glowStrength;

        // Subtle diagonal luminous light-streak shimmer (backgroundStreaksEnabled — toned down in daylight)
        float streakCoord = uv.x * 0.78 + uv.y * 0.42;
        float s1 = pow(max(0.0, 0.5 + 0.5 * sin(streakCoord * 14.0 + t * 1.15)), 5.0);
        float s2 = pow(max(0.0, 0.5 + 0.5 * sin(streakCoord * 23.0 - t * 0.72 + 1.9)), 7.0);
        float streakVertMask = smoothstep(0.0, 0.35, uv.y) * smoothstep(1.0, 0.25, uv.y);
        float streakIntensity = (s1 * 0.042 + s2 * 0.028) * streakVertMask;
        if (u_isDaylight > 0.5) {
            vec3 streakCol = mix(u_colors[0], u_deepBase, 0.45);
            col += streakCol * (streakIntensity * 0.32);
        } else {
            vec3 streakCol = mix(u_colors[0], vec3(1.0), 0.45);
            col += streakCol * streakIntensity;
        }

        // Delicate right-side readability wash leaving the soft-focus artwork legible
        float hAlpha = 0.08;
        if (uv.x < 0.36) {
            hAlpha = mix(0.08, 0.18, uv.x / 0.36);
        } else if (uv.x < 0.72) {
            hAlpha = mix(0.18, 0.42, (uv.x - 0.36) / 0.36);
        } else {
            hAlpha = mix(0.42, 0.58, clamp((uv.x - 0.72) / 0.28, 0.0, 1.0));
        }
        float opScale = mix(0.72, 1.0, clamp(u_overlayOpacity / 0.38, 0.0, 1.0));
        col = mix(col, u_deepBase, clamp(hAlpha * opScale, 0.06, 0.68));

        // Low-opacity fine vellum paper fiber + subtle film micro-grain (Desktop paper haze texture)
        vec2 pAspect = (uv - vec2(0.5)) * vec2(aspect, 1.0);
        vec2 p1 = rotate2d(pAspect, 0.6457718);  // +37 deg
        vec2 p2 = rotate2d(pAspect, -1.0122910); // -58 deg
        float fibers = (valueNoise(vec2(p1.x * 290.0, p1.y * 32.0)) * 0.55 +
            valueNoise(vec2(p2.x * 255.0, p2.y * 28.0)) * 0.45) - 0.5;
        float tooth = valueNoise(vec2(gl_FragCoord.x * (aspect / bufAspect), gl_FragCoord.y) * 0.72) - 0.5;
        float filmGrain = hash21(gl_FragCoord.xy) - 0.5;
        float paperTex = (fibers * 0.68 + tooth * 0.32) * 0.036 + filmGrain * 0.016;
        col = clamp(col + vec3(paperTex), 0.0, 1.0);
    } else if (u_mode == 2) {
        // 2: 漫游 (NOMAND) — 5 Desktop Paper shader modes over sharp cover texture
        float aspect = max(u_displayAspect, 0.20);
        float bufAspect = u_resolution.x / max(u_resolution.y, 1.0);
        vec2 coverUv = aspectCoverUv(uv);

        // Restrained editorial foreground/highlight tones matching Desktop ImageDithering + NomandOverlay
        vec3 nomandFront;
        vec3 nomandHighlight;
        if (u_isDaylight > 0.5) {
            // Daylight colored ink tones derived from high-contrast OKLab inkAccent / inkPrimary
            nomandFront = mix(u_inkAccent, u_inkPrimary, 0.24);
            nomandHighlight = mix(u_inkAccent, u_colors[0], 0.35);
        } else {
            vec3 rawAccent = mix(u_colors[0], u_colors[2], 0.55);
            float fLum = dot(rawAccent, vec3(0.2126, 0.7152, 0.0722));
            vec3 mutedFront = mix(vec3(fLum), rawAccent, 0.42);
            float liftFront = clamp(0.48 / max(fLum, 0.10), 0.52, 1.22);
            nomandFront = clamp(mutedFront * liftFront, vec3(0.0), vec3(0.62));

            float hLum = dot(u_colors[0], vec3(0.2126, 0.7152, 0.0722));
            vec3 mutedHi = mix(vec3(hLum), u_colors[0], 0.32);
            float liftHi = clamp(0.60 / max(hLum, 0.12), 0.58, 1.25);
            nomandHighlight = clamp(max(nomandFront + vec3(0.06), mutedHi * liftHi), vec3(0.0), vec3(0.70));
        }

        if (u_nomandEffect == 0) {
            // 0: 点阵 (DITHERING) — verbatim upstream 8x8 Bayer 4-step duotone (with Lo daylight inversion)
            float pxSize = 2.0;
            vec2 pxStep = vec2(pxSize * (bufAspect / aspect), pxSize);
            vec2 pxUV = (gl_FragCoord.xy - 0.5 * u_resolution) / pxStep;
            vec2 cellFrag = (floor(pxUV) + 0.5) * pxStep + 0.5 * u_resolution;
            vec2 cellUv = cellFrag / u_resolution;
            vec3 cov = sampleSharpCover(aspectCoverUv(cellUv));
            float lum = dot(cov, vec3(0.2126, 0.7152, 0.0722));
            float steps = 4.0;
            float d = getBayer8x8(pxUV) - 0.5;
            float brightness = clamp(lum + d / steps, 0.0, 1.0);
            float quantLum = floor(brightness * steps + 0.5) / steps;
            if (u_isDaylight > 0.5) {
                // Lo daylight inversion: dark artwork prints colored ink onto light Xuan paper
                float inkMask = 1.0 - quantLum;
                vec3 fg = (u_nomandOriginalColors > 0.5)
                    ? mix(cov * 0.90, nomandFront, 0.14)
                    : mix(nomandFront, nomandHighlight, step(0.06, 1.0 - brightness));
                col = mix(u_deepBase, fg, inkMask);
            } else {
                vec3 fg = (u_nomandOriginalColors > 0.5)
                    ? mix(cov, nomandHighlight, step(0.94, brightness) * 0.15)
                    : mix(nomandFront, nomandHighlight, step(0.94, brightness));
                col = mix(u_deepBase, fg, quantLum);
            }
        } else if (u_nomandEffect == 1) {
            // 1: 长虹 (FLUTED_GLASS) — fine vertical ribbed cylindrical glass refraction + restrained highlights
            float fluteCount = max(14.0, floor(68.0 * (aspect / 1.777778) + 0.5));
            float drift = u_meshTime * 0.018;
            float fx = uv.x * fluteCount + drift;
            float cell = fract(fx);
            float ridge = cell * 2.0 - 1.0;
            // Cylindrical lens refraction slope
            float distort = ridge * ridge * sign(ridge) * 0.010 + sin((cell - 0.5) * 3.14159265) * 0.0065;
            vec2 baseUv = vec2(coverUv.x + distort, coverUv.y);
            // Subtle prism chromatic offset + soft horizontal glass blur (3-tap)
            float blurOff = 0.0026;
            float disp = 0.0016 * abs(ridge);
            vec3 cL = sampleSharpCover(vec2(baseUv.x - blurOff - disp, baseUv.y));
            vec3 cC = sampleSharpCover(baseUv);
            vec3 cR = sampleSharpCover(vec2(baseUv.x + blurOff + disp, baseUv.y));
            vec3 refracted = vec3(
                cL.r * 0.35 + cC.r * 0.50 + cR.r * 0.15,
                cL.g * 0.22 + cC.g * 0.56 + cR.g * 0.22,
                cL.b * 0.15 + cC.b * 0.50 + cR.b * 0.35
            );
            float rLum = dot(refracted, vec3(0.2126, 0.7152, 0.0722));
            if (u_nomandOriginalColors > 0.5) {
                refracted = mix(refracted, mix(refracted, u_deepBase, 0.14), step(0.5, u_isDaylight));
            } else if (u_isDaylight > 0.5) {
                refracted = mix(vec3(rLum), refracted, 0.88);
                refracted = mix(refracted, u_deepBase, 0.24);
            } else {
                refracted = mix(vec3(rLum), refracted, 0.76) * (0.72 / max(0.72, rLum + 0.14));
            }
            // Specular highlight & subtle groove shadow along each flute
            float spec = pow(max(0.0, 1.0 - abs(cell - 0.24) * 5.8), 2.2);
            float groove = smoothstep(0.0, 0.08, cell) * smoothstep(1.0, 0.90, cell);
            float shade = (u_isDaylight > 0.5) ? (0.90 + 0.10 * groove) : (0.78 + 0.22 * groove);
            vec3 highlightTint = mix(nomandFront, nomandHighlight, 0.52);
            col = refracted * shade + highlightTint * spec * ((u_isDaylight > 0.5) ? 0.05 : 0.09);
            col = mix(col, u_deepBase, 0.14);
        } else if (u_nomandEffect == 2) {
            // 2: 纸纹 (PAPER_TEXTURE) — dual-angle (37° / -58°) fibrous grain & restrained relief
            vec3 cov = sampleSharpCover(coverUv);
            float luma = dot(cov, vec3(0.2126, 0.7152, 0.0722));
            vec3 baseArt;
            if (u_nomandOriginalColors > 0.5) {
                baseArt = (u_isDaylight > 0.5) ? mix(cov, u_deepBase, 0.16) : cov * 0.90;
            } else if (u_isDaylight > 0.5) {
                vec3 duo = mix(nomandFront, u_deepBase, clamp(luma * 1.08, 0.0, 1.0));
                baseArt = mix(duo, mix(cov, u_deepBase, 0.18), 0.28);
            } else {
                vec3 duo = mix(u_deepBase, nomandFront, clamp(luma * 1.06, 0.0, 1.0));
                baseArt = mix(duo, cov * 0.74, 0.22);
            }

            vec2 pAspect = (uv - vec2(0.5)) * vec2(aspect, 1.0);
            vec2 p1 = rotate2d(pAspect, 0.6457718);  // +37 deg
            vec2 p2 = rotate2d(pAspect, -1.0122910); // -58 deg

            // Elongated anisotropic fine paper fibers along both angles at 1152×648
            float f1 = valueNoise(vec2(p1.x * 285.0, p1.y * 30.0));
            float f2 = valueNoise(vec2(p2.x * 250.0, p2.y * 26.0));
            float fibers = (f1 * 0.55 + f2 * 0.45) - 0.5;

            // Micro-roughness relief (central difference, isotropic across resize)
            vec2 rUv = vec2(gl_FragCoord.x * (aspect / bufAspect), gl_FragCoord.y) * 0.68;
            float rL = valueNoise(rUv - vec2(1.0, 0.0));
            float rR = valueNoise(rUv + vec2(1.0, 0.0));
            float rD = valueNoise(rUv - vec2(0.0, 1.0));
            float rU = valueNoise(rUv + vec2(0.0, 1.0));
            float roughSlope = (rR - rL) * 0.65 + (rU - rD) * 0.35;

            // Soft low-frequency paper tooth / crumple variation
            float tooth = valueNoise(pAspect * 24.0) - 0.5;
            float relief = fibers * 0.22 + roughSlope * 0.24 + tooth * 0.14;
            vec3 paperTint = mix(nomandHighlight, vec3(0.84, 0.82, 0.79), 0.42);
            col = clamp(baseArt * (1.0 + relief * 0.36) + paperTint * max(0.0, relief) * 0.08, 0.0, 1.0);
        } else if (u_nomandEffect == 3) {
            // 3: 网点 (HALFTONE_DOTS) — fine rotated editorial circular halftone matrix (with Ro daylight inversion)
            float cellSize = 1.777778 / 108.0;
            float screenAngle = 0.3839724; // ~22 deg classic editorial screen angle
            vec2 p = (uv - vec2(0.5)) * vec2(aspect, 1.0);
            vec2 rp = rotate2d(p, screenAngle);
            vec2 cellIdx = floor(rp / cellSize);
            vec2 cellLocal = fract(rp / cellSize) - vec2(0.5);
            vec2 cellCenterRot = (cellIdx + vec2(0.5)) * cellSize;
            vec2 cellCenter = rotate2d(cellCenterRot, -screenAngle);
            vec2 sampleUv = aspectCoverUv(vec2(cellCenter.x / aspect + 0.5, cellCenter.y + 0.5));
            vec3 cov = sampleSharpCover(sampleUv);
            float luma = dot(cov, vec3(0.2126, 0.7152, 0.0722));
            float qLuma = clamp(floor(luma * 6.0 + 0.5) / 6.0, 0.0, 1.0);
            float toneVal = (u_isDaylight > 0.5) ? (1.0 - qLuma) : qLuma;
            float dotRadius = 0.05 + sqrt(max(toneVal, 0.0)) * 0.38;
            float dist = length(cellLocal);
            float dotMask = 1.0 - smoothstep(dotRadius - 0.06, dotRadius + 0.06, dist);
            vec3 dotColor;
            vec3 bgCol;
            if (u_isDaylight > 0.5) {
                // Ro daylight inversion: colored ink dots stamped on light Xuan paper
                dotColor = (u_nomandOriginalColors > 0.5) ? cov * 0.90 : mix(nomandFront, cov * 0.78, 0.30);
                bgCol = u_deepBase;
            } else {
                dotColor = (u_nomandOriginalColors > 0.5) ? cov : mix(nomandFront, cov * 0.72, 0.22);
                bgCol = u_deepBase * 0.88;
            }
            float microGrain = (hash21(gl_FragCoord.xy) - 0.5) * 0.025;
            col = clamp(mix(bgCol, dotColor, dotMask) + vec3(microGrain), 0.0, 1.0);
        } else {
            // 4: 透镜 (LENS_DISTORTION) — optical barrel/bulge warp + RGB chromatic dispersion
            // Matches Desktop parameters: spread=0.45, bulge=0.22, dispersion=0.65
            float spread = 0.45;
            float bulge = 0.22;
            float dispersion = 0.65;
            vec2 fromCenter = (uv - vec2(0.5)) * vec2(aspect, 1.0);
            float radius = length(fromCenter);
            float inradius = 0.5;
            float bulgeFade = 1.0;
            vec2 warpedFromCenter = fromCenter;
            if (radius > 1e-5) {
                float rn = radius / inradius;
                float k = bulge * 1.4;
                bulgeFade = 1.0 - smoothstep(1.42, 1.52, rn * k);
                float mapped = tan(min(rn * k, 1.50)) / tan(k);
                warpedFromCenter = fromCenter * (mapped / rn);
            }
            vec2 baseUv = aspectCoverUv(vec2(warpedFromCenter.x / aspect + 0.5, warpedFromCenter.y + 0.5));
            vec2 radialDir = (radius > 1e-5) ? (fromCenter / radius) : vec2(0.0);
            float edgeWeight = smoothstep(0.16, 1.05, radius / inradius);
            float caMag = 0.032 * spread * dispersion * (0.35 + edgeWeight * 1.35 + u_energy * 0.10);
            vec2 off = radialDir * caMag * vec2(1.0 / aspect, 1.0);

            vec3 cR = sampleSharpCover(baseUv + off * 1.0);
            vec3 cY = sampleSharpCover(baseUv + off * 0.45);
            vec3 cG = sampleSharpCover(baseUv);
            vec3 cC = sampleSharpCover(baseUv - off * 0.45);
            vec3 cB = sampleSharpCover(baseUv - off * 1.0);
            col = vec3(
                cR.r * 0.72 + cY.r * 0.28,
                cY.g * 0.22 + cG.g * 0.56 + cC.g * 0.22,
                cC.b * 0.28 + cB.b * 0.72
            );
            float cLum = dot(col, vec3(0.2126, 0.7152, 0.0722));
            if (u_nomandOriginalColors > 0.5) {
                col = mix(col, mix(col, u_deepBase, 0.12), step(0.5, u_isDaylight));
            } else if (u_isDaylight > 0.5) {
                col = mix(vec3(cLum), col, 0.88);
                col = mix(col, u_deepBase, 0.18);
            } else {
                col = mix(vec3(cLum), col, 0.82) * (0.72 / max(0.72, cLum + 0.15));
            }
            // Soft optical edge vignette matching bulgeFade
            float vig = smoothstep(1.25, 0.45, length(fromCenter));
            col = mix(u_deepBase, col, clamp(bulgeFade * (0.52 + 0.48 * vig), 0.0, 1.0));
        }

        // Upstream full-screen NomandOverlay: soft paper scrim (0.22..0.38) in daylight vs matte charcoal scrim in dark
        float edgeV = length((uv - vec2(0.5)) * vec2(1.05, 1.15));
        float nomandVignette = smoothstep(0.45, 1.05, edgeV) * ((u_isDaylight > 0.5) ? 0.12 : 0.20);
        if (u_isDaylight > 0.5) {
            float paperScrim = clamp(0.22 + u_overlayOpacity * 0.42, 0.22, 0.38);
            col = mix(col, u_deepBase, clamp(paperScrim + nomandVignette * 0.35, 0.22, 0.44));
        } else {
            float nomandScrim = clamp(0.35 + u_overlayOpacity * 0.34, 0.35, 0.50);
            col = mix(col, u_deepBase, clamp(nomandScrim + nomandVignette * 0.45, 0.35, 0.60));
        }
    } else if (u_mode == 3) {
        // 3: 空 (SORA) — deep cosmic starry night nebula (or airy paper sky in daylight)
        if (u_isDaylight > 0.5) {
            col = u_deepBase;
        } else {
            float t = u_meshTime * 0.35;
            vec3 zenith = vec3(0.03, 0.05, 0.12) + u_colors[1] * 0.24;
            vec3 horizon = vec3(0.09, 0.13, 0.24) + u_colors[0] * 0.32;
            col = mix(zenith, horizon, uv.y);
            float neb1 = 0.5 + 0.5 * sin(uv.x * 4.6 + sin(uv.y * 3.8 + t) * 0.85 + t * 0.8);
            float neb2 = 0.5 + 0.5 * cos(uv.x * 3.4 - uv.y * 5.0 - t * 0.6);
            float band = exp(-pow((uv.y - 0.52) * 2.5, 2.0));
            col += u_colors[2] * (neb1 * neb2) * band * (0.38 + u_energy * 0.12);
        }
    } else {
        // 4: 通用 (COMMON)
        col = sampleMeshGradient(uv) * 0.86 + u_deepBase * 0.14;
    }

    if (u_mode != 1 && u_mode != 2) {
        float veilAmt = (u_isDaylight > 0.5) ? (u_overlayOpacity * 0.52) : (u_overlayOpacity * 0.68);
        col = mix(col, u_deepBase, veilAmt);
    }
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
"""
    }
}
