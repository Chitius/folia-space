package com.example.foliaspatial.p7f3a9c12.player

import android.content.Context
import android.content.SharedPreferences
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectChainParams
import com.example.foliaspatial.p7f3a9c12.model.AudioEqCustomSlot
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.EQ_BAND_FREQUENCIES_HZ
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistence store for [AudioEqState] in `folia_spatial_prefs`, preserving v2 JSON format
 * and legacy V0.1.0 5-band preference migration verbatim.
 */
internal object AudioEqPrefsStore {

    const val PREFS_NAME = VisualConfigPrefsStore.PREFS_NAME

    const val KEY_STATE_V2_JSON = "audio_eq_state_v2_json"
    const val KEY_LEGACY_ENABLED = "audio_eq_enabled"
    const val KEY_LEGACY_PRESET = "audio_eq_preset"

    val PERSISTED_KEYS: Set<String> = linkedSetOf(
        KEY_STATE_V2_JSON,
        KEY_LEGACY_ENABLED,
        KEY_LEGACY_PRESET,
    )

    fun load(prefs: SharedPreferences): AudioEqState {
        val rawV2 = prefs.getString(KEY_STATE_V2_JSON, null)
        if (!rawV2.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(rawV2)
                val enabled = root.optBoolean("enabled", false)
                val preset = AudioEqPreset.fromId(root.optString("preset", AudioEqPreset.FLAT.id))
                val bandsArr = root.optJSONArray("bands")
                val bands = List(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
                    if (bandsArr != null && idx < bandsArr.length()) {
                        bandsArr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f)
                    } else {
                        preset.bandGainsDb.getOrElse(idx) { 0f }
                    }
                }
                val effects = decodeAudioEffectJson(root.optJSONObject("effects"))
                val slotsArr = root.optJSONArray("customSlots")
                val customSlots = List(2) { slotIdx ->
                    val slotObj = slotsArr?.optJSONObject(slotIdx)
                    if (slotObj == null) {
                        AudioEqCustomSlot()
                    } else {
                        val sb = slotObj.optJSONArray("bands")
                        val slotBands = List(EQ_BAND_FREQUENCIES_HZ.size) { bi ->
                            sb?.optDouble(bi, 0.0)?.toFloat()?.coerceIn(-12f, 12f) ?: 0f
                        }
                        AudioEqCustomSlot(
                            bandGainsDb = slotBands,
                            effects = decodeAudioEffectJson(slotObj.optJSONObject("effects")),
                        )
                    }
                }
                return AudioEqState(
                    enabled = enabled,
                    preset = preset,
                    bandGainsDb = bands,
                    effects = effects,
                    customSlots = customSlots,
                )
            }
        }
        // Clean migration from legacy V0.1.0 5-band preferences
        val legacyEnabled = prefs.getBoolean(KEY_LEGACY_ENABLED, false)
        val legacyPreset = AudioEqPreset.fromId(prefs.getString(KEY_LEGACY_PRESET, AudioEqPreset.FLAT.id))
        return AudioEqState(
            enabled = legacyEnabled,
            preset = legacyPreset,
            bandGainsDb = legacyPreset.bandGainsDb,
            effects = legacyPreset.effects,
        )
    }

    fun save(prefs: SharedPreferences, eq: AudioEqState) {
        val root = JSONObject().apply {
            put("enabled", eq.enabled)
            put("preset", eq.preset.id)
            put("bands", JSONArray().apply { eq.normalizedBands().forEach { put(it.toDouble()) } })
            put("effects", encodeAudioEffectJson(eq.effects.sanitized()))
            put(
                "customSlots",
                JSONArray().apply {
                    for (slotIdx in 0 until 2) {
                        val slot = eq.customSlots.getOrElse(slotIdx) { AudioEqCustomSlot() }
                        put(
                            JSONObject().apply {
                                put("bands", JSONArray().apply { slot.bandGainsDb.forEach { put(it.toDouble()) } })
                                put("effects", encodeAudioEffectJson(slot.effects.sanitized()))
                            },
                        )
                    }
                },
            )
        }
        prefs.edit().apply {
            putString(KEY_STATE_V2_JSON, root.toString())
            putBoolean(KEY_LEGACY_ENABLED, eq.enabled)
            putString(KEY_LEGACY_PRESET, eq.preset.id)
        }.apply()
    }

    fun save(context: Context?, eq: AudioEqState) {
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        save(prefs, eq)
    }

    private fun encodeAudioEffectJson(fx: AudioEffectChainParams): JSONObject =
        JSONObject().apply {
            put("highpass", fx.highpassHz.toDouble())
            put("lowpass", fx.lowpassHz.toDouble())
            put("drive", fx.drive.toDouble())
            put("crush", fx.crush.toDouble())
            put("wow", fx.wow.toDouble())
            put("noise", fx.noise.toDouble())
            put("width", fx.width.toDouble())
            put("space", fx.space.toDouble())
            put("punch", fx.punch.toDouble())
        }

    private fun decodeAudioEffectJson(obj: JSONObject?): AudioEffectChainParams {
        if (obj == null) return AudioEffectChainParams.NEUTRAL
        return AudioEffectChainParams(
            highpassHz = obj.optDouble("highpass", 20.0).toFloat(),
            lowpassHz = obj.optDouble("lowpass", 20000.0).toFloat(),
            drive = obj.optDouble("drive", 0.0).toFloat(),
            crush = obj.optDouble("crush", 0.0).toFloat(),
            wow = obj.optDouble("wow", 0.0).toFloat(),
            noise = obj.optDouble("noise", 0.0).toFloat(),
            width = obj.optDouble("width", 1.0).toFloat(),
            space = obj.optDouble("space", 0.0).toFloat(),
            punch = obj.optDouble("punch", 0.0).toFloat(),
        ).sanitized()
    }
}
