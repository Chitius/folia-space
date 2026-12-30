package com.example.foliaspatial.p7f3a9c12.platform

import android.app.Application
import com.example.foliaspatial.p7f3a9c12.mainApp
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.pico.spatial.ui.foundation.dsl.launch

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SpatialPlayerRepository.init(this)
        launch(::mainApp)
    }
}
