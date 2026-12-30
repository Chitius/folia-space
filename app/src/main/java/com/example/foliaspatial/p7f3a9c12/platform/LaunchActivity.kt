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

object LaunchModeBus {
    private val _initialLaunchMode = MutableStateFlow<String?>(null)
    val initialLaunchMode: StateFlow<String?> = _initialLaunchMode.asStateFlow()

    private val _commands = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val commands: SharedFlow<String> = _commands.asSharedFlow()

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

    fun publish(mode: String?) {
        val cleaned = mode?.trim()?.lowercase()
        if (!cleaned.isNullOrEmpty()) {
            _initialLaunchMode.value = cleaned
            _commands.tryEmit(cleaned)
        }
    }

    fun dispatch(mode: String?) {
        val cleaned = mode?.trim()?.lowercase()
        if (!cleaned.isNullOrEmpty()) {
            _commands.tryEmit(cleaned)
        }
    }

    fun consumeInitialMode(): String? {
        val value = _initialLaunchMode.value
        _initialLaunchMode.value = null
        return value
    }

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
