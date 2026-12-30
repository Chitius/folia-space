package com.example.foliaspatial.p7f3a9c12.model

enum class NomandEffectMode(
    val id: String,
    val displayName: String,
) {
    DITHERING("dithering", "点阵"),
    FLUTED_GLASS("fluted-glass", "长虹"),
    PAPER_TEXTURE("paper-texture", "纸纹"),
    HALFTONE_DOTS("halftone-dots", "网点"),
    LENS_DISTORTION("lens-distortion", "透镜");

    companion object {
        fun fromId(id: String?): NomandEffectMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DITHERING
    }
}
