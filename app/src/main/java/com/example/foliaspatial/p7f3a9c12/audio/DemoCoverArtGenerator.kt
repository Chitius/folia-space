package com.example.foliaspatial.p7f3a9c12.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates vivid, high-saturation 512x512 artwork stored inside internal filesDir/demo_covers
 * and served same-origin at https://appassets.androidplatform.net/covers/<id>.png so that
 * folia-major's Latent, Monet, and Common FluidBackground extract rich cover palettes with zero CORS taint.
 */
object DemoCoverArtGenerator {

    private const val SIZE = 512
    private const val COVER_HOST = "appassets.androidplatform.net"
    private const val VERSION_TAG = "v3"

    fun ensureCoversDir(context: Context): File =
        File(context.filesDir, "demo_covers").apply { mkdirs() }

    private data class CoverPalette(
        val bgTop: Int,
        val bgBottom: Int,
        val blob1: Int,
        val blob2: Int,
        val blob3: Int,
        val blob4: Int,
        val accentHex: Int,
    )

    private fun paletteFor(id: String, fallback: ThemePaletteId): CoverPalette = when {
        id.contains("aurora") -> CoverPalette(
            bgTop = Color.parseColor("#041226"),
            bgBottom = Color.parseColor("#0A1F3D"),
            blob1 = Color.parseColor("#00E5FF"),
            blob2 = Color.parseColor("#2563EB"),
            blob3 = Color.parseColor("#8B5CF6"),
            blob4 = Color.parseColor("#10B981"),
            accentHex = Color.parseColor("#7CE8FF"),
        )
        id.contains("twilight") -> CoverPalette(
            bgTop = Color.parseColor("#1C0B1E"),
            bgBottom = Color.parseColor("#2E1216"),
            blob1 = Color.parseColor("#F59E0B"),
            blob2 = Color.parseColor("#F43F5E"),
            blob3 = Color.parseColor("#A855F7"),
            blob4 = Color.parseColor("#FB923C"),
            accentHex = Color.parseColor("#FFD180"),
        )
        id.contains("sakura") -> CoverPalette(
            bgTop = Color.parseColor("#17091F"),
            bgBottom = Color.parseColor("#0D1B38"),
            blob1 = Color.parseColor("#FB7185"),
            blob2 = Color.parseColor("#C084FC"),
            blob3 = Color.parseColor("#38BDF8"),
            blob4 = Color.parseColor("#F472B6"),
            accentHex = Color.parseColor("#FFB4D3"),
        )
        id.contains("abyss") || id.contains("emerald") -> CoverPalette(
            bgTop = Color.parseColor("#03141C"),
            bgBottom = Color.parseColor("#082430"),
            blob1 = Color.parseColor("#14B8A6"),
            blob2 = Color.parseColor("#06B6D4"),
            blob3 = Color.parseColor("#3B82F6"),
            blob4 = Color.parseColor("#FBBF24"),
            accentHex = Color.parseColor("#5EEAD4"),
        )
        fallback == ThemePaletteId.TWILIGHT -> paletteFor("twilight", fallback)
        fallback == ThemePaletteId.SAKURA -> paletteFor("sakura", fallback)
        fallback == ThemePaletteId.EMERALD -> paletteFor("emerald", fallback)
        else -> paletteFor("aurora", fallback)
    }

    fun ensureTrackCover(context: Context, id: String, palette: ThemePaletteId): String {
        val safeId = "${id.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_$VERSION_TAG"
        val dir = ensureCoversDir(context)
        val outFile = File(dir, "$safeId.png")
        if (!outFile.exists() || outFile.length() < 4_096L) {
            renderCoverPng(outFile, paletteFor(id, palette), safeId.hashCode())
        }
        return "https://$COVER_HOST/covers/$safeId.png"
    }

    private fun renderCoverPng(target: File, cp: CoverPalette, seed: Int) {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                cp.bgTop, cp.bgBottom, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        fun drawOrb(cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
            val c0 = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            val c1 = Color.argb((alpha * 0.42f).toInt(), Color.red(color), Color.green(color), Color.blue(color))
            val c2 = Color.argb(0, Color.red(color), Color.green(color), Color.blue(color))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(c0, c1, c2),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, radius, p)
        }

        val phase = (seed and 0xFF) * 0.025
        val s = SIZE.toFloat()
        drawOrb(s * (0.24f + 0.06f * sin(phase).toFloat()), s * 0.28f, s * 0.62f, cp.blob1, 240)
        drawOrb(s * (0.78f + 0.05f * cos(phase).toFloat()), s * 0.26f, s * 0.58f, cp.blob2, 235)
        drawOrb(s * 0.72f, s * (0.78f - 0.05f * sin(phase).toFloat()), s * 0.64f, cp.blob3, 228)
        drawOrb(s * 0.26f, s * (0.76f + 0.04f * cos(phase).toFloat()), s * 0.54f, cp.blob4, 215)

        // Luminous horizon core ribbon
        drawOrb(s * 0.50f, s * 0.50f, s * 0.34f, cp.accentHex, 175)

        // Subtle orbital ring highlight for Monet painterly texture
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(90, 255, 255, 255)
        }
        canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.29f, ringPaint)

        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bmp.recycle()
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }
}
