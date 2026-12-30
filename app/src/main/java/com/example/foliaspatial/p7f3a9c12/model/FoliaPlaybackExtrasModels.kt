package com.example.foliaspatial.p7f3a9c12.model

val EQ_BAND_LABELS: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
val PLAYBACK_SPEED_PRESETS: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f)

enum class AudioEqPreset(
    val id: String,
    val displayName: String,
    val bandGainsDb: List<Int>,
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
) {
    FLAT("flat", "原声", listOf(0, 0, 0, 0, 0), 0, 0),
    VOCAL("vocal", "人声", listOf(-2, 1, 4, 3, 1), 0, 120),
    BASS("bass", "重低音", listOf(5, 3, 0, 1, 2), 480, 180),
    POP("pop", "流行", listOf(2, 3, 1, 2, 3), 220, 140),
    CLASSICAL("classical", "古典", listOf(3, 1, -1, 2, 4), 100, 80),
    ELECTRONIC("electronic", "电子", listOf(4, 2, 0, 2, 4), 380, 200),
    LATE_NIGHT("night", "深夜", listOf(-3, 1, 2, 0, -2), 0, 0),
    CUSTOM("custom", "自定义", listOf(0, 0, 0, 0, 0), 0, 0);

    companion object {
        fun fromId(id: String?): AudioEqPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FLAT
    }
}

data class AudioEqState(
    val enabled: Boolean = false,
    val preset: AudioEqPreset = AudioEqPreset.FLAT,
    val bandGainsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
)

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
