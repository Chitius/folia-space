package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.ui.containers.CompanionLyricsWindow
import com.example.foliaspatial.p7f3a9c12.ui.screens.COMPANION_WINDOW_ID
import com.example.foliaspatial.p7f3a9c12.ui.screens.MainStudioScreen
import com.example.foliaspatial.p7f3a9c12.ui.spatial.FoliaTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.platform.resize.CaptionBarType
import com.pico.spatial.ui.platform.resize.ContainerResizeRestriction
import com.pico.spatial.ui.platform.resize.ContainerResizeType

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        // 1. Primary Studio Hub (Shared Space borderless Infinite Bravais Wall + Folia Visualizer Stage)
        DefaultWindowContainer {
            FoliaTheme {
                MainStudioScreen(
                    modifier = Modifier.windowConstraints(
                        minWidth = 1100.dp,
                        minHeight = 650.dp,
                        maxWidth = 2040.dp,
                        maxHeight = 1240.dp,
                    )
                )
            }
        }

        // 2. Borderless Floating Companion Lyrics (Shared Space, transparent glass backing OFF)
        WindowContainer(
            id = COMPANION_WINDOW_ID,
            form = Form.Planar,
            properties = {
                defaultSize = WindowContainerSize(width = 1180.dp, height = 520.dp)
                resizeType = ContainerResizeType.ContentSize
                defaultResizeRestriction = ContainerResizeRestriction.NonUniformResizable
                defaultCaptionBarType = CaptionBarType.AutomaticHide
                enableMaterialBackground = false
            },
        ) {
            FoliaTheme {
                CompanionLyricsWindow(
                    modifier = Modifier.windowConstraints(
                        minWidth = 860.dp,
                        minHeight = 320.dp,
                        maxWidth = 1760.dp,
                        maxHeight = 760.dp,
                    )
                )
            }
        }
    }
