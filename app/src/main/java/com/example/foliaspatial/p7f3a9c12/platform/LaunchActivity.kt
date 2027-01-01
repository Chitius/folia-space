package com.example.foliaspatial.p7f3a9c12.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val NAV_TAG = "FoliaNav"

/**
 * Typed settings-modal tabs matching `HomeSettingsSpatialModal` indices (`0..5`).
 */
enum class SettingsTab(
    val tabIndex: Int,
    val wireCommand: String,
) {
    SOURCES(0, "settings_tab_0"),
    VISUALS(1, "settings_tab_1"),
    AI_THEME(2, "settings_tab_ai"),
    SELF_HOSTED(3, "settings_tab_3"),
    ABOUT(4, "settings_about"),
    MARKETPLACE(5, "settings_tab_market"),
    ;

    companion object {
        fun fromTabIndex(index: Int): SettingsTab? =
            entries.firstOrNull { it.tabIndex == index }
    }
}

/**
 * Popover surfaces controlled through [LaunchModeBus].
 */
enum class SpatialPopover(val wirePrefix: String) {
    AUDIO_FX("audio_fx"),
    TIMELINE("timeline"),
    QUEUE("queue"),
    COMPANION_QUEUE("companion_queue"),
    PLAYLIST_PICKER("playlist_picker"),
    COMPANION_EFFECTS("companion_effects"),
}

/**
 * Open/close/toggle verb for [SpatialNavEvent.SetPopover].
 */
enum class PopoverAction(val wireSuffix: String) {
    OPEN("open"),
    CLOSE("close"),
    TOGGLE("toggle"),
}

/**
 * Sub-navigation targets inside `FoliaUnifiedEffectsPanel`.
 */
enum class EffectsNavTarget(val wireCommand: String) {
    TAB_CONTROL("effects_tab_control"),
    TAB_LYRICS("effects_tab_lyrics"),
    TAB_AUDIO("effects_tab_audio"),
    TAB_QUALITY("effects_tab_quality"),
    TAB_NOTES("effects_tab_notes"),
    PICKER_SCENE("effects_picker_scene"),
    PICKER_VISUALIZER("effects_picker_viz"),
    PICKER_BACKGROUND("effects_picker_bg"),
    DETAIL_SCENE("effects_detail_scene"),
    DETAIL_VISUALIZER("effects_detail_viz"),
    DETAIL_BACKGROUND("effects_detail_bg"),
    DETAIL_THEME("effects_detail_theme"),
}

/**
 * Compile-checked navigation, settings, panel, popover, and wall-control events routed
 * through [LaunchModeBus]. Maps deterministically to and from the existing lowercase wire
 * command strings so typed callers and legacy/ADB broadcast callers interoperate seamlessly.
 */
sealed interface SpatialNavEvent {
    data object RestoreMain : SpatialNavEvent
    data object EnterCompanion : SpatialNavEvent
    data object CloseCompanion : SpatialNavEvent

    data class OpenSettings(val tab: SettingsTab? = null) : SpatialNavEvent
    data object CloseSettings : SpatialNavEvent
    data object ToggleSettings : SpatialNavEvent

    data class OpenPanel(val panel: String) : SpatialNavEvent
    data object ClosePanel : SpatialNavEvent

    data class SetPopover(val popover: SpatialPopover, val action: PopoverAction) : SpatialNavEvent
    data class NavigateEffects(val target: EffectsNavTarget) : SpatialNavEvent

    data object LocatePlaying : SpatialNavEvent
    data object ResetWallPan : SpatialNavEvent
    data object RecenterCollectionSpine : SpatialNavEvent

    data class Raw(val command: String) : SpatialNavEvent

    companion object {
        const val PANEL_DEFAULT = "open"
        const val PANEL_THEMES = "themes"
        const val PANEL_LIBRARY = "library"
        const val PANEL_BRIDGE = "bridge"

        fun fromWireCommand(raw: String): SpatialNavEvent {
            val cleaned = raw.trim().lowercase()
            return when (cleaned) {
                "restore_main" -> RestoreMain
                "companion" -> EnterCompanion
                "close_companion" -> CloseCompanion

                "settings_open" -> OpenSettings(tab = null)
                "settings_close" -> CloseSettings
                "settings_toggle" -> ToggleSettings
                "settings_tab_0" -> OpenSettings(SettingsTab.SOURCES)
                "settings_tab_1", "settings_tab_visuals" -> OpenSettings(SettingsTab.VISUALS)
                "settings_tab_2", "settings_tab_ai" -> OpenSettings(SettingsTab.AI_THEME)
                "settings_tab_3" -> OpenSettings(SettingsTab.SELF_HOSTED)
                "settings_tab_4", "settings_about" -> OpenSettings(SettingsTab.ABOUT)
                "settings_tab_5", "settings_tab_market" -> OpenSettings(SettingsTab.MARKETPLACE)

                "panel_open" -> OpenPanel(PANEL_DEFAULT)
                "panel_close", "tab_stage" -> ClosePanel
                "panel_themes", "tab_studio" -> OpenPanel(PANEL_THEMES)
                "panel_library", "tab_library" -> OpenPanel(PANEL_LIBRARY)
                "panel_bridge", "tab_bridge" -> OpenPanel(PANEL_BRIDGE)

                "audio_fx_open" -> SetPopover(SpatialPopover.AUDIO_FX, PopoverAction.OPEN)
                "audio_fx_close" -> SetPopover(SpatialPopover.AUDIO_FX, PopoverAction.CLOSE)
                "audio_fx_toggle" -> SetPopover(SpatialPopover.AUDIO_FX, PopoverAction.TOGGLE)

                "timeline_open" -> SetPopover(SpatialPopover.TIMELINE, PopoverAction.OPEN)
                "timeline_close" -> SetPopover(SpatialPopover.TIMELINE, PopoverAction.CLOSE)
                "timeline_toggle" -> SetPopover(SpatialPopover.TIMELINE, PopoverAction.TOGGLE)

                "queue_open" -> SetPopover(SpatialPopover.QUEUE, PopoverAction.OPEN)
                "queue_close" -> SetPopover(SpatialPopover.QUEUE, PopoverAction.CLOSE)
                "queue_toggle" -> SetPopover(SpatialPopover.QUEUE, PopoverAction.TOGGLE)

                "companion_queue_open" -> SetPopover(SpatialPopover.COMPANION_QUEUE, PopoverAction.OPEN)
                "companion_queue_close" -> SetPopover(SpatialPopover.COMPANION_QUEUE, PopoverAction.CLOSE)
                "companion_queue_toggle" -> SetPopover(SpatialPopover.COMPANION_QUEUE, PopoverAction.TOGGLE)

                "playlist_picker_open" -> SetPopover(SpatialPopover.PLAYLIST_PICKER, PopoverAction.OPEN)
                "playlist_picker_close" -> SetPopover(SpatialPopover.PLAYLIST_PICKER, PopoverAction.CLOSE)
                "playlist_picker_toggle" -> SetPopover(SpatialPopover.PLAYLIST_PICKER, PopoverAction.TOGGLE)

                "companion_effects_open" -> SetPopover(SpatialPopover.COMPANION_EFFECTS, PopoverAction.OPEN)
                "companion_effects_close" -> SetPopover(SpatialPopover.COMPANION_EFFECTS, PopoverAction.CLOSE)
                "companion_effects_toggle" -> SetPopover(SpatialPopover.COMPANION_EFFECTS, PopoverAction.TOGGLE)

                "effects_tab_control" -> NavigateEffects(EffectsNavTarget.TAB_CONTROL)
                "effects_tab_lyrics" -> NavigateEffects(EffectsNavTarget.TAB_LYRICS)
                "effects_tab_audio" -> NavigateEffects(EffectsNavTarget.TAB_AUDIO)
                "effects_tab_quality" -> NavigateEffects(EffectsNavTarget.TAB_QUALITY)
                "effects_tab_notes" -> NavigateEffects(EffectsNavTarget.TAB_NOTES)
                "effects_picker_scene" -> NavigateEffects(EffectsNavTarget.PICKER_SCENE)
                "effects_picker_viz" -> NavigateEffects(EffectsNavTarget.PICKER_VISUALIZER)
                "effects_picker_bg" -> NavigateEffects(EffectsNavTarget.PICKER_BACKGROUND)
                "effects_detail_scene" -> NavigateEffects(EffectsNavTarget.DETAIL_SCENE)
                "effects_detail_viz" -> NavigateEffects(EffectsNavTarget.DETAIL_VISUALIZER)
                "effects_detail_bg" -> NavigateEffects(EffectsNavTarget.DETAIL_BACKGROUND)
                "effects_detail_theme" -> NavigateEffects(EffectsNavTarget.DETAIL_THEME)

                "locate_playing" -> LocatePlaying
                "pan_reset" -> ResetWallPan
                "recenter_spine" -> RecenterCollectionSpine

                else -> if (cleaned.startsWith("panel_") && cleaned.length > 6) {
                    OpenPanel(cleaned.removePrefix("panel_"))
                } else {
                    Raw(cleaned)
                }
            }
        }
    }
}

fun SpatialNavEvent.toWireCommand(): String = when (this) {
    SpatialNavEvent.RestoreMain -> "restore_main"
    SpatialNavEvent.EnterCompanion -> "companion"
    SpatialNavEvent.CloseCompanion -> "close_companion"
    is SpatialNavEvent.OpenSettings -> tab?.wireCommand ?: "settings_open"
    SpatialNavEvent.CloseSettings -> "settings_close"
    SpatialNavEvent.ToggleSettings -> "settings_toggle"
    is SpatialNavEvent.OpenPanel -> {
        val cleaned = panel.trim().lowercase()
        when {
            cleaned.isEmpty() || cleaned == SpatialNavEvent.PANEL_DEFAULT || cleaned == "panel_open" -> "panel_open"
            cleaned.startsWith("panel_") -> cleaned
            else -> "panel_$cleaned"
        }
    }
    SpatialNavEvent.ClosePanel -> "panel_close"
    is SpatialNavEvent.SetPopover -> "${popover.wirePrefix}_${action.wireSuffix}"
    is SpatialNavEvent.NavigateEffects -> target.wireCommand
    SpatialNavEvent.LocatePlaying -> "locate_playing"
    SpatialNavEvent.ResetWallPan -> "pan_reset"
    SpatialNavEvent.RecenterCollectionSpine -> "recenter_spine"
    is SpatialNavEvent.Raw -> command.trim().lowercase()
}

object LaunchModeBus {
    private val _initialLaunchMode = MutableStateFlow<String?>(null)
    val initialLaunchMode: StateFlow<String?> = _initialLaunchMode.asStateFlow()

    private val _commands = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val commands: SharedFlow<String> = _commands.asSharedFlow()

    private val _events = MutableSharedFlow<SpatialNavEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<SpatialNavEvent> = _events.asSharedFlow()

    private val _chromeForceHidden = MutableStateFlow<Boolean?>(null)
    val chromeForceHidden: StateFlow<Boolean?> = _chromeForceHidden.asStateFlow()

    private val _wakeEpoch = MutableStateFlow(0)
    val wakeEpoch: StateFlow<Int> = _wakeEpoch.asStateFlow()

    private val _companionModeId = MutableStateFlow("classic")
    val companionModeId: StateFlow<String> = _companionModeId.asStateFlow()

    private val _isMainStudioMounted = MutableStateFlow(false)
    val isMainStudioMounted: StateFlow<Boolean> = _isMainStudioMounted.asStateFlow()

    private val _isCompanionMounted = MutableStateFlow(false)
    val isCompanionMounted: StateFlow<Boolean> = _isCompanionMounted.asStateFlow()

    private val pendingPostMountLock = Any()
    private val pendingPostMountCommands = mutableListOf<String>()

    private fun emitWireCommand(cleaned: String) {
        _commands.tryEmit(cleaned)
        _events.tryEmit(SpatialNavEvent.fromWireCommand(cleaned))
    }

    fun publish(mode: String?) {
        val cleaned = mode?.trim()?.lowercase()
        if (!cleaned.isNullOrEmpty()) {
            if (!_isMainStudioMounted.value) {
                _initialLaunchMode.value = cleaned
            }
            emitWireCommand(cleaned)
        }
    }

    fun publish(event: SpatialNavEvent) {
        publish(event.toWireCommand())
    }

    fun dispatch(mode: String?) {
        val cleaned = mode?.trim()?.lowercase()
        if (!cleaned.isNullOrEmpty()) {
            emitWireCommand(cleaned)
        }
    }

    fun dispatch(event: SpatialNavEvent) {
        dispatch(event.toWireCommand())
    }

    fun restoreMainThen(followUpMode: String) {
        val cleaned = followUpMode.trim().lowercase()
        if (cleaned.isNotEmpty()) {
            synchronized(pendingPostMountLock) {
                pendingPostMountCommands.add(cleaned)
            }
        }
        dispatch(SpatialNavEvent.RestoreMain)
    }

    fun restoreMainThen(event: SpatialNavEvent) {
        restoreMainThen(event.toWireCommand())
    }

    fun consumePendingPostMountCommands(): List<String> = synchronized(pendingPostMountLock) {
        if (pendingPostMountCommands.isEmpty()) {
            emptyList()
        } else {
            val snapshot = pendingPostMountCommands.toList()
            pendingPostMountCommands.clear()
            snapshot
        }
    }

    fun consumePendingPostMountEvents(): List<SpatialNavEvent> =
        consumePendingPostMountCommands().map(SpatialNavEvent::fromWireCommand)

    fun consumeInitialMode(): String? {
        val value = _initialLaunchMode.value
        _initialLaunchMode.value = null
        return value
    }

    fun consumeInitialEvent(): SpatialNavEvent? =
        consumeInitialMode()?.let(SpatialNavEvent::fromWireCommand)

    fun setChromeForceHidden(hidden: Boolean?) {
        _chromeForceHidden.value = hidden
        if (hidden == false) {
            _wakeEpoch.update { it + 1 }
        }
    }

    fun clearChromeOverrideOnTouch() {
        _chromeForceHidden.value = null
        _wakeEpoch.update { it + 1 }
    }

    fun setCompanionMode(modeId: String) {
        val cleaned = modeId.trim().lowercase()
        if (FoliaVisualizerMode.entries.any { it.id == cleaned }) {
            _companionModeId.value = cleaned
        }
    }

    fun markMainWindowActive() {
        _wakeEpoch.update { it + 1 }
    }

    fun setMainStudioMounted(mounted: Boolean) {
        _isMainStudioMounted.value = mounted
    }

    fun setCompanionMounted(mounted: Boolean) {
        _isCompanionMounted.value = mounted
    }

    fun openMainStudioActivity(context: Context?): Boolean {
        if (context == null) return false
        return runCatching {
            val intent = Intent(context, LaunchActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(intent)
            Log.i(NAV_TAG, "openMainStudioActivity() invoked")
            true
        }.onFailure {
            Log.w(NAV_TAG, "openMainStudioActivity() failed: ${it.message}")
        }.getOrDefault(false)
    }
}

class LaunchActivity : SpatialLaunchActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LaunchModeBus.publish(intent?.getStringExtra("folia_open_mode"))
        maybeRequestAudioVisualizerPermission()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        LaunchModeBus.markMainWindowActive()
        LaunchModeBus.publish(intent.getStringExtra("folia_open_mode"))
    }

    private fun maybeRequestAudioVisualizerPermission() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return
        val prefs = getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("asked_record_audio_fft", false)) {
            prefs.edit().putBoolean("asked_record_audio_fft", true).apply()
            runCatching {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_RECORD_AUDIO_FFT)
            }.onFailure {
                Log.w(NAV_TAG, "requestPermissions(RECORD_AUDIO) unavailable: ${it.message}")
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_RECORD_AUDIO_FFT &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            SpatialPlayerRepository.onAudioVisualizerPermissionGranted()
        }
    }

    companion object {
        private const val REQ_RECORD_AUDIO_FFT = 1001
    }
}
