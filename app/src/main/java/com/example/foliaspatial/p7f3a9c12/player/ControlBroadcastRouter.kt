package com.example.foliaspatial.p7f3a9c12.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.ai.AiThemeProtocol
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumMarketFilter
import com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.LyricFontStyle
import com.example.foliaspatial.p7f3a9c12.model.MachiScenePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiTimePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiWeatherPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.SourceRunState
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchDockSide
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchKind
import com.example.foliaspatial.p7f3a9c12.model.StudioSurfaceMode
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset
import com.example.foliaspatial.p7f3a9c12.mods.FoliumVisualModStore
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus

/**
 * Routes `com.example.foliaspatial.CONTROL` debug/automation intents onto [SpatialPlayerRepository]
 * and [LaunchModeBus], preserving every broadcast command and fall-through contract verbatim.
 */
internal object ControlBroadcastRouter {

    const val ACTION_CONTROL = "com.example.foliaspatial.CONTROL"

    fun createReceiver(
        repo: SpatialPlayerRepository,
        onLaunchMode: (String) -> Unit = LaunchModeBus::dispatch,
    ): BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            handleIntent(repo, intent, onLaunchMode)
        }
    }

    internal fun handleIntent(
        repo: SpatialPlayerRepository,
        intent: Intent?,
        onLaunchMode: (String) -> Unit = LaunchModeBus::dispatch,
    ) {
        val extraUrl = intent?.getStringExtra("stage_url")
        val extraToken = intent?.getStringExtra("stage_token")
        val extraProvider = intent?.getStringExtra("stage_provider")
        if (!extraUrl.isNullOrBlank() || !extraToken.isNullOrBlank() || !extraProvider.isNullOrBlank()) {
            val cur = repo.state.value.stageState
            repo.updateStageConfig(
                baseUrl = extraUrl ?: cur.baseUrl,
                token = extraToken ?: cur.token,
                provider = extraProvider ?: cur.remoteProvider,
            )
        }

        val extraPlayQuery = intent?.getStringExtra("play_query")?.trim()
        val extraSeekSec = intent?.getIntExtra("seek_sec", -1) ?: -1
        if (!extraPlayQuery.isNullOrBlank()) {
            repo.playRealTrackByQuery(extraPlayQuery, seekSec = extraSeekSec)
            return
        }

        val extraSearchQuery = intent?.getStringExtra("search_query")?.trim()
        if (!extraSearchQuery.isNullOrBlank()) {
            repo.openSearchPanel(initialQuery = extraSearchQuery, autoSubmit = true)
            return
        }

        val extraArtistName = intent?.getStringExtra("artist_name")?.trim()
        if (!extraArtistName.isNullOrBlank()) {
            repo.openArtistHotSongs(artistName = extraArtistName)
            return
        }

        val mode = intent?.getStringExtra("mode")?.trim()?.lowercase() ?: return
        if (mode.isEmpty()) return
        when {
            mode == "stage_connect" -> {
                repo.connectToFoliaStage()
                return
            }
            mode == "stage_disconnect" -> {
                repo.disconnectFoliaStage()
                return
            }
            mode == "stage_queue" -> {
                repo.loadFoliaStageQueue(switchToFoliaSource = true)
                return
            }
            mode == "explore_wall" -> {
                repo.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                return
            }
            mode == "player_stage" -> {
                repo.setSurfaceMode(StudioSurfaceMode.ORIGINAL_PLAYER_STAGE)
                return
            }
            mode == "source_netease" -> {
                if (repo.getSourceRunState(MusicSourceType.NETEASE_CLOUD) != SourceRunState.ENABLED) {
                    repo.installNetEasePlugin()
                }
                repo.selectSource(MusicSourceType.NETEASE_CLOUD)
                return
            }
            mode == "source_qq" -> {
                repo.selectSource(MusicSourceType.QQ_MUSIC)
                return
            }
            mode == "source_local" -> {
                repo.selectSource(MusicSourceType.LOCAL_DEVICE)
                repo.refreshLocalMusic(silent = false)
                return
            }
            mode == "refresh_local" -> {
                repo.refreshLocalMusic(silent = false)
                return
            }
            mode.startsWith("play_local_") -> {
                val idx = mode.removePrefix("play_local_").toIntOrNull() ?: 0
                repo.getLocalTrackOrNull(idx)?.let { track ->
                    repo.playTrack(track, autoStart = true, morphToStage = true)
                }
                return
            }
            mode.startsWith("seek_ms_") -> {
                val ms = mode.removePrefix("seek_ms_").toLongOrNull()
                if (ms != null && ms >= 0L) repo.seekTo(ms)
                return
            }
            mode == "source_kugou" -> {
                repo.selectSource(MusicSourceType.KUGOU_MUSIC)
                return
            }
            mode == "source_bodian" -> {
                repo.selectSource(MusicSourceType.BODIAN_MUSIC)
                return
            }
            mode == "source_fn" || mode == "source_fnmusic" -> {
                repo.selectSource(MusicSourceType.FN_MUSIC)
                return
            }
            mode == "source_ytm" || mode == "source_youtube" -> {
                repo.selectSource(MusicSourceType.YOUTUBE_MUSIC)
                return
            }
            mode == "source_lx" || mode == "source_lxmusic" -> {
                repo.selectSource(MusicSourceType.LX_MUSIC)
                return
            }
            mode == "source_pc" -> {
                repo.selectSource(MusicSourceType.PC_FOLIA_STAGE)
                return
            }
            mode == "source_demo" -> {
                repo.selectSource(MusicSourceType.DEMO_SHOWCASE)
                return
            }
            mode == "plugin_install_netease" -> {
                repo.installNetEasePlugin()
                return
            }
            mode == "plugin_remove_netease" -> {
                repo.uninstallNetEasePlugin()
                return
            }
            mode == "mods_on" -> {
                repo.setCommunityModsEnabled(true)
                return
            }
            mode == "mods_off" -> {
                repo.setCommunityModsEnabled(false)
                return
            }
            mode == "cat_recommend" -> {
                repo.selectExploreCategory(ExploreCategory.RECOMMEND)
                return
            }
            mode == "cat_toplist" -> {
                repo.selectExploreCategory(ExploreCategory.TOPLIST)
                return
            }
            mode == "cat_liked" -> {
                repo.selectExploreCategory(ExploreCategory.LIKED)
                return
            }
            mode == "cat_recent" -> {
                repo.selectExploreCategory(ExploreCategory.RECENT)
                return
            }
            mode == "cat_my" -> {
                repo.selectExploreCategory(ExploreCategory.MY_PLAYLISTS)
                return
            }
            mode == "chrome_theme_light" -> {
                repo.setChromeThemeMode(ChromeThemeMode.LIGHT_PEARL)
                return
            }
            mode == "chrome_theme_dark" -> {
                repo.setChromeThemeMode(ChromeThemeMode.OBSIDIAN_DARK)
                return
            }
            mode == "chrome_theme_auto" -> {
                repo.toggleChromeThemeMode()
                return
            }
            mode == "chrome_theme_cycle" -> {
                repo.cycleChromeThemeMode()
                return
            }
            mode.startsWith("palette_") -> {
                val name = mode.removePrefix("palette_").trim().uppercase()
                val pal = ThemePaletteId.entries.firstOrNull { it.name == name }
                if (pal != null) {
                    repo.setAiThemeActiveForCurrentTrack(false)
                    repo.setUseCoverThemeColors(false)
                    repo.updateVisualConfig { it.copy(palette = pal) }
                }
                return
            }
            mode == "artist_hot" -> {
                repo.openArtistHotSongs()
                return
            }
            mode == "create_demo_playlist" -> {
                val seed = repo.state.value.currentTrack ?: repo.firstDemoTrackOrNull()
                repo.createCustomPlaylist("空间深夜混编", seed)
                return
            }
            mode == "backup_export" -> {
                repo.exportLibraryBackupToDownloads()
                return
            }
            mode == "backup_import" -> {
                repo.importLibraryBackupFromDownloads()
                return
            }
            mode == "like_current" -> {
                repo.toggleLikeCurrentTrack()
                return
            }
            mode == "queue_clear" -> {
                repo.clearQueue()
                return
            }
            mode == "mute_toggle" -> {
                repo.toggleMute()
                return
            }
            mode == "sleep_15" -> {
                repo.setSleepTimerMinutes(15)
                return
            }
            mode == "sleep_off" -> {
                repo.setSleepTimerMinutes(null)
                return
            }
            mode == "cover_theme_on" -> {
                repo.setUseCoverThemeColors(true)
                return
            }
            mode == "cover_theme_off" -> {
                repo.setUseCoverThemeColors(false)
                return
            }
            mode == "cover_theme_toggle" -> {
                repo.setUseCoverThemeColors(!repo.state.value.visualConfig.useCoverThemeColors)
                return
            }
            mode == "random_viz_toggle" -> {
                repo.setRandomVisualizerPerSong(!repo.state.value.visualConfig.randomVisualizerPerSong)
                return
            }
            mode == "handwriting_on" -> {
                repo.setHandwritingEnabled(true)
                return
            }
            mode == "handwriting_off" -> {
                repo.setHandwritingEnabled(false)
                return
            }
            mode == "handwriting_toggle" -> {
                repo.setHandwritingEnabled(!repo.state.value.visualConfig.handwritingEnabled)
                return
            }
            mode == "harmony_on" -> {
                repo.setShowHarmonySubtitle(true)
                return
            }
            mode == "harmony_off" -> {
                repo.setShowHarmonySubtitle(false)
                return
            }
            mode == "now_playing_card_on" -> {
                repo.setShowNowPlayingCard(true)
                return
            }
            mode == "now_playing_card_off" -> {
                repo.setShowNowPlayingCard(false)
                return
            }
            mode == "mirror_layout_toggle" -> {
                repo.setMirrorLayoutEnabled(!repo.state.value.visualConfig.mirrorLayoutEnabled)
                return
            }
            mode == "film_post_on" -> {
                repo.setFilmPostProcessEnabled(true)
                return
            }
            mode == "film_post_off" -> {
                repo.setFilmPostProcessEnabled(false)
                return
            }
            mode == "stage_follow_theme_on" -> {
                repo.setStageFollowsChromeTheme(true)
                return
            }
            mode == "stage_follow_theme_off" -> {
                repo.setStageFollowsChromeTheme(false)
                return
            }
            mode == "metaphor_flip_on" -> {
                repo.setMetaphorFlipPaperInk(true)
                return
            }
            mode == "metaphor_flip_off" -> {
                repo.setMetaphorFlipPaperInk(false)
                return
            }
            mode == "sora_blank_on" -> {
                repo.setSoraBlank(true)
                return
            }
            mode == "sora_blank_off" -> {
                repo.setSoraBlank(false)
                return
            }
            mode == "nomand_orig_on" -> {
                repo.setNomandOriginalColors(true)
                return
            }
            mode == "nomand_orig_off" -> {
                repo.setNomandOriginalColors(false)
                return
            }
            mode.startsWith("font_style_") -> {
                repo.setLyricFontStyle(LyricFontStyle.fromId(mode.removePrefix("font_style_")))
                return
            }
            mode.startsWith("anim_intensity_") -> {
                repo.setAnimationIntensity(LyricAnimationIntensity.fromId(mode.removePrefix("anim_intensity_")))
                return
            }
            mode.startsWith("machi_scene_") -> {
                repo.setMachiScene(MachiScenePreset.fromId(mode.removePrefix("machi_scene_")))
                return
            }
            mode.startsWith("machi_time_") -> {
                repo.setMachiTimeOfDay(MachiTimePreset.fromId(mode.removePrefix("machi_time_")))
                return
            }
            mode.startsWith("machi_weather_") -> {
                repo.setMachiWeather(MachiWeatherPreset.fromId(mode.removePrefix("machi_weather_")))
                return
            }
            mode.startsWith("nebbia_scene_") -> {
                repo.setNebbiaScene(NebbiaScenePreset.fromId(mode.removePrefix("nebbia_scene_")))
                return
            }
            mode.startsWith("nebbia_appear_") -> {
                repo.setNebbiaAppear(NebbiaAppearPreset.fromId(mode.removePrefix("nebbia_appear_")))
                return
            }
            mode.startsWith("nebbia_fade_") -> {
                repo.setNebbiaFade(NebbiaFadePreset.fromId(mode.removePrefix("nebbia_fade_")))
                return
            }
            mode.startsWith("cappella_avatar_") -> {
                repo.setCappellaAvatarSource(CappellaAvatarSource.fromId(mode.removePrefix("cappella_avatar_")))
                return
            }
            mode.startsWith("tempera_color_") -> {
                repo.setTemperaColorMode(TemperaColorMode.fromId(mode.removePrefix("tempera_color_")))
                return
            }
            mode.startsWith("tune_char_") -> {
                repo.setTuneCharacter(TuneCharacterPreset.fromId(mode.removePrefix("tune_char_")))
                return
            }
            mode.startsWith("tune_scene_") -> {
                repo.setTuneScene(TuneScenePreset.fromId(mode.removePrefix("tune_scene_")))
                return
            }
            mode == "monet_rect" -> {
                repo.setMonetPortraitStyle(MonetPortraitStyle.GALLERY_RECT)
                return
            }
            mode == "monet_square" -> {
                repo.setMonetPortraitStyle(MonetPortraitStyle.SQUARE)
                return
            }
            mode == "qr_netease" -> {
                repo.openQrLogin(QrLoginPlatform.NETEASE)
                return
            }
            mode == "qr_qq" -> {
                repo.openQrLogin(QrLoginPlatform.QQ)
                return
            }
            mode == "qr_kugou" -> {
                repo.openQrLogin(QrLoginPlatform.KUGOU)
                return
            }
            mode == "qr_bodian" -> {
                repo.openQrLogin(QrLoginPlatform.BODIAN)
                return
            }
            mode == "qr_ytm" -> {
                repo.openQrLogin(QrLoginPlatform.YOUTUBE_MUSIC)
                return
            }
            mode == "qr_close" -> {
                repo.closeQrLogin()
                return
            }
            mode == "open_first_tile" -> {
                val candidate = repo.state.value.exploreTiles.firstOrNull { it.trackCount != 1 }
                    ?: repo.state.value.exploreTiles.firstOrNull()
                if (candidate != null) repo.openPlaylistTile(candidate)
                return
            }
            mode == "close_tile" -> {
                repo.closeExpandedTile()
                return
            }
            mode == "wall_feathered" -> {
                repo.setBravaisDisplayMode(BravaisDisplayMode.FEATHERED_BORDERLESS)
                return
            }
            mode == "wall_classic" -> {
                repo.setBravaisDisplayMode(BravaisDisplayMode.CLASSIC_RECT)
                return
            }
            mode == "poster_tint_on" -> {
                repo.setBravaisPosterTintEnabled(true)
                return
            }
            mode == "poster_tint_off" -> {
                repo.setBravaisPosterTintEnabled(false)
                return
            }
            mode == "poster_tint_toggle" -> {
                repo.toggleBravaisPosterTint()
                return
            }
            mode.startsWith("tile_scale_") -> {
                val pct = mode.removePrefix("tile_scale_").toFloatOrNull()
                if (pct != null) {
                    repo.setBravaisTileScale(pct / 100f)
                }
                return
            }
            mode.startsWith("wall_backdrop_") -> {
                val pct = mode.removePrefix("wall_backdrop_").toFloatOrNull()
                if (pct != null) {
                    repo.setBravaisBackdropOpacity(pct / 100f)
                }
                return
            }
            mode == "stage_split_on" -> {
                repo.setSpatialLayeredStage(true)
                return
            }
            mode == "stage_split_off" -> {
                repo.setSpatialLayeredStage(false)
                return
            }
            mode == "stage_split_toggle" -> {
                repo.toggleSpatialLayeredStage()
                return
            }
            mode.startsWith("stage_depth_") -> {
                val depth = mode.removePrefix("stage_depth_").toFloatOrNull()
                if (depth != null) {
                    repo.setSpatialStageZDepthDp(depth)
                }
                return
            }
            mode == "order_cycle" -> {
                repo.cyclePlaybackOrderMode()
                return
            }
            mode == "queue_append_expanded" -> {
                val originTile = repo.state.value.expandedTile
                val list = repo.state.value.expandedTileTracks.ifEmpty {
                    originTile?.preloadedTracks.orEmpty()
                }
                if (list.isNotEmpty()) {
                    repo.appendTracksToQueue(list, originTile?.title ?: "当前歌单", originTile = originTile)
                }
                return
            }
            mode == "lyric_offset_plus" -> {
                repo.adjustLyricOffset(500L)
                return
            }
            mode == "lyric_offset_minus" -> {
                repo.adjustLyricOffset(-500L)
                return
            }
            mode == "lyric_offset_reset" -> {
                repo.resetLyricOffset()
                return
            }
            mode == "ai_import_demo" -> {
                val cur = repo.state.value.currentTrack
                if (cur != null) {
                    val demo = AiThemeProtocol.buildDemoShowcaseDualTheme(cur.title)
                    val raw = AiThemeProtocol.toJsonString(demo, indentSpaces = 0)
                    repo.importAiThemeJsonForCurrentTrack(raw)
                } else {
                    repo.showTransientBanner("当前暂无曲目，无法导入示例 AI 主题")
                }
                return
            }
            mode == "ai_clear_current" -> {
                repo.deleteAiThemeForCurrentTrack()
                return
            }
            mode == "ai_toggle_active" -> {
                repo.setAiThemeActiveForCurrentTrack(!repo.state.value.aiThemeActiveForCurrentTrack)
                return
            }
            mode == "settings_tab_ai" -> {
                onLaunchMode("settings_tab_ai")
                return
            }
            mode == "folium_install_samples" -> {
                repo.installBuiltInFoliumSamples()
                return
            }
            mode == "folium_viz_sample" -> {
                repo.selectModVisualizer("mod:${FoliumVisualModStore.SAMPLE_AURORA_ID}:aurora-text")
                return
            }
            mode == "folium_bg_sample" -> {
                repo.selectModBackground("mod:${FoliumVisualModStore.SAMPLE_NEBULA_BG_ID}:nebula-ribbon")
                return
            }
            mode == "folium_clear_selection" -> {
                repo.selectModVisualizer(null)
                repo.selectModBackground(null)
                return
            }
            mode == "folium_toggle_enabled" -> {
                repo.setVisualModsEnabled(!repo.state.value.visualModsEnabled)
                return
            }
            mode == "settings_tab_market" -> {
                onLaunchMode("settings_tab_market")
                repo.refreshFoliumMarketCatalog(forceNetwork = false)
                return
            }
            mode == "market_refresh" -> {
                repo.refreshFoliumMarketCatalog(forceNetwork = true)
                return
            }
            mode == "market_filter_compatible" -> {
                repo.setFoliumMarketFilter(FoliumMarketFilter.COMPATIBLE)
                return
            }
            mode == "market_filter_all" -> {
                repo.setFoliumMarketFilter(FoliumMarketFilter.ALL)
                return
            }
            mode == "market_install_52hz" -> {
                repo.installMarketModByIdAndSelect(
                    modId = "visualizer52hz",
                    preferredVisualizerFullId = "mod:visualizer52hz:rings",
                )
                return
            }
            mode.startsWith("market_install:") -> {
                val modId = mode.removePrefix("market_install:").trim()
                if (modId.isNotEmpty()) {
                    repo.installMarketModByIdAndSelect(
                        modId = modId,
                        preferredVisualizerFullId = null,
                    )
                }
                return
            }
            mode.startsWith("folium_select_viz:") -> {
                val fullId = mode.removePrefix("folium_select_viz:").trim()
                if (fullId.isNotEmpty()) repo.selectModVisualizer(fullId)
                return
            }
            mode.startsWith("folium_select_bg:") -> {
                val fullId = mode.removePrefix("folium_select_bg:").trim()
                if (fullId.isNotEmpty()) repo.selectModBackground(fullId)
                return
            }
            mode.startsWith("folium_set_param:") -> {
                val parts = mode.removePrefix("folium_set_param:").split("|", limit = 3)
                if (parts.size == 3) {
                    repo.setFoliumModParam(parts[0].trim(), parts[1].trim(), parts[2].trim())
                }
                return
            }
            mode == "mod_perf_performance" -> {
                repo.setFoliumModPerformanceMode(FoliumModPerformanceMode.PERFORMANCE)
                return
            }
            mode == "mod_perf_balanced" -> {
                repo.setFoliumModPerformanceMode(FoliumModPerformanceMode.BALANCED)
                return
            }
            mode == "mod_perf_crisp" -> {
                repo.setFoliumModPerformanceMode(FoliumModPerformanceMode.CRISP)
                return
            }
            mode == "mod_perf_native" -> {
                repo.setFoliumModPerformanceMode(FoliumModPerformanceMode.NATIVE)
                return
            }
            mode == "folium_dump_status" -> {
                val s = repo.state.value
                val reg = s.foliumRegistry
                Log.i("FoliumAudit", "enabled=${s.visualModsEnabled} activeViz=${s.activeModVisualizerId} activeBg=${s.activeModBackgroundId}")
                Log.i("FoliumAudit", "installed(${s.installedVisualMods.size}): " + s.installedVisualMods.joinToString(" | ") { "${it.id}(v${it.version},en=${it.enabled},err=${it.errorMessage ?: "ok"})" })
                Log.i("FoliumAudit", "visualizers(${reg.visualizers.size}): " + reg.visualizers.joinToString(",") { it.fullId })
                Log.i("FoliumAudit", "backgrounds(${reg.backgrounds.size}): " + reg.backgrounds.joinToString(",") { it.fullId })
                Log.i("FoliumAudit", "stageLayers(${reg.stageLayers.size}): " + reg.stageLayers.joinToString(",") { it.fullId })
                Log.i("FoliumAudit", "tunings(${reg.tunings.size}): " + reg.tunings.joinToString(",") { "${it.fullId}->${it.target}(${it.settings.size})" })
                Log.i("FoliumAudit", "modErrors(${reg.modErrors.size}): " + reg.modErrors.entries.joinToString(" | ") { "${it.key}=${it.value}" })
                return
            }
            mode == "wall_finite_on" -> {
                repo.setBravaisFiniteWallMode(true)
                return
            }
            mode == "wall_finite_off" -> {
                repo.setBravaisFiniteWallMode(false)
                return
            }
            mode == "wall_finite_toggle" -> {
                repo.setBravaisFiniteWallMode(!repo.state.value.bravaisFiniteWallMode)
                return
            }
            mode == "locate_playing" -> {
                onLaunchMode("locate_playing")
                return
            }
            mode == "eq_off" -> {
                repo.setAudioEqEnabled(false)
                return
            }
            mode == "quality_standard" -> {
                repo.setAudioQuality(OnlineAudioQuality.STANDARD)
                return
            }
            mode == "quality_exhigh" -> {
                repo.setAudioQuality(OnlineAudioQuality.EXHIGH)
                return
            }
            mode == "quality_lossless" -> {
                repo.setAudioQuality(OnlineAudioQuality.LOSSLESS)
                return
            }
            mode == "scene_none" -> {
                repo.setStageSceneMode(FoliaStageSceneMode.NONE)
                return
            }
            mode == "scene_heart" -> {
                repo.setStageSceneMode(FoliaStageSceneMode.HEART_PULSE)
                return
            }
            mode == "scene_vinyl" -> {
                repo.setStageSceneMode(FoliaStageSceneMode.VINYL_OCULAR)
                return
            }
            mode.startsWith("eq_preset_") -> {
                val preset = AudioEqPreset.fromId(mode.removePrefix("eq_preset_"))
                repo.selectAudioEqPreset(preset)
                return
            }
            mode == "speed_125" -> {
                repo.setPlaybackSpeed(1.25f)
                return
            }
            mode == "speed_100" -> {
                repo.setPlaybackSpeed(1.0f)
                return
            }
            mode == "sleep_stop_after_current" -> {
                repo.setSleepTimerStopAfterCurrent(true)
                return
            }
            mode == "monet_desc_always" -> {
                repo.setMonetDescriptionMode(MonetDescriptionMode.ALWAYS)
                return
            }
            mode == "monet_desc_auto" -> {
                repo.setMonetDescriptionMode(MonetDescriptionMode.AUTO)
                return
            }
            mode == "monet_desc_hidden" -> {
                repo.setMonetDescriptionMode(MonetDescriptionMode.HIDDEN)
                return
            }
            mode == "song_note_demo" -> {
                val cur = repo.state.value.currentTrack
                if (cur != null) {
                    repo.saveSongNoteForCurrentTrack(
                        "戴上耳机的那一刻，雨夜和初恋的味道一起回来了。",
                        listOf("深夜", "回忆", "经典"),
                    )
                    repo.setShowSongNoteOnMonet(true)
                }
                return
            }
            mode == "play_real_classic" -> {
                repo.playRealTrackByQuery(
                    query = null,
                    preferBilingual = false,
                    seekSec = extraSeekSec,
                )
                return
            }
            mode == "play_real_bilingual" -> {
                repo.playRealTrackByQuery(
                    query = null,
                    preferBilingual = true,
                    seekSec = extraSeekSec,
                )
                return
            }
            mode == "play_demo_now" -> {
                repo.playDemoShowcaseNow()
                return
            }
            mode.startsWith("viz_") -> {
                val vizId = mode.removePrefix("viz_")
                repo.setVisualizerMode(FoliaVisualizerMode.fromId(vizId))
            }
            mode == "bg_latent_both" -> {
                repo.setLatentDisplayMode(LatentDisplayMode.BOTH)
                return
            }
            mode == "bg_latent_dithering" -> {
                repo.setLatentDisplayMode(LatentDisplayMode.DITHERING)
                return
            }
            mode == "bg_latent_mesh" -> {
                repo.setLatentDisplayMode(LatentDisplayMode.MESH)
                return
            }
            mode == "nomand_dither" || mode == "nomand_dithering" -> {
                repo.setNomandEffectMode(NomandEffectMode.DITHERING)
                return
            }
            mode == "nomand_glass" || mode == "nomand_fluted_glass" -> {
                repo.setNomandEffectMode(NomandEffectMode.FLUTED_GLASS)
                return
            }
            mode == "nomand_paper" || mode == "nomand_paper_texture" -> {
                repo.setNomandEffectMode(NomandEffectMode.PAPER_TEXTURE)
                return
            }
            mode == "nomand_halftone" || mode == "nomand_halftone_dots" -> {
                repo.setNomandEffectMode(NomandEffectMode.HALFTONE_DOTS)
                return
            }
            mode == "nomand_lens" || mode == "nomand_lens_distortion" -> {
                repo.setNomandEffectMode(NomandEffectMode.LENS_DISTORTION)
                return
            }
            mode == "bg_overlay_on" -> {
                repo.setBackgroundOverlayEnabled(true)
                return
            }
            mode == "bg_overlay_off" -> {
                repo.setBackgroundOverlayEnabled(false)
                return
            }
            mode == "bg_overlay_toggle" -> {
                repo.setBackgroundOverlayEnabled(!repo.state.value.visualConfig.backgroundOverlayEnabled)
                return
            }
            mode.startsWith("bg_") -> {
                val bgId = mode.removePrefix("bg_")
                repo.setBackgroundMode(FoliaBackgroundMode.fromId(bgId))
            }
            mode == "theme_cycle" -> repo.cycleTheme()
            mode == "track_next" -> repo.nextTrack()
            mode == "track_prev" -> repo.prevTrack()
            mode.startsWith("vibrancy_") -> {
                val pct = mode.removePrefix("vibrancy_").toIntOrNull()
                if (pct != null) {
                    repo.updateVisualConfig { it.copy(backgroundVibrancy = (pct / 100f).coerceIn(0.25f, 0.95f)) }
                }
            }
            mode.startsWith("companion_viz_") -> {
                repo.selectCompanionVisualizerMode(mode.removePrefix("companion_viz_"))
                return
            }
            mode == "chrome_hide" -> LaunchModeBus.setChromeForceHidden(true)
            mode == "chrome_show" -> LaunchModeBus.setChromeForceHidden(false)
            mode == "search_panel_open" -> {
                repo.openSearchPanel(autoSubmit = false)
                return
            }
            mode == "search_panel_close" -> {
                repo.closeSearchPanel()
                return
            }
            mode == "search_panel_dock_left" -> {
                repo.setSearchPanelDockSide(SpatialSearchDockSide.LEFT)
                return
            }
            mode == "search_panel_dock_right" -> {
                repo.setSearchPanelDockSide(SpatialSearchDockSide.RIGHT)
                return
            }
            mode == "search_panel_kind_song" -> {
                repo.selectSearchPanelKind(SpatialSearchKind.SONG)
                return
            }
            mode == "search_panel_kind_album" -> {
                repo.selectSearchPanelKind(SpatialSearchKind.ALBUM)
                return
            }
            mode == "search_panel_kind_playlist" -> {
                repo.selectSearchPanelKind(SpatialSearchKind.PLAYLIST)
                return
            }
            mode.startsWith("search_panel_query:") -> {
                val q = intent.getStringExtra("mode")?.trim()?.substringAfter(":")?.trim().orEmpty()
                repo.openSearchPanel(initialQuery = q, autoSubmit = q.isNotBlank())
                return
            }
            mode == "artist_open_current" -> {
                repo.openArtistHotSongs()
                return
            }
            mode.startsWith("artist_open:") -> {
                val name = intent.getStringExtra("mode")?.trim()?.substringAfter(":")?.trim().orEmpty()
                repo.openArtistHotSongs(artistName = name.ifBlank { null })
                return
            }
            mode == "artist_close" -> {
                repo.closeArtistProfile()
                return
            }
            mode == "artist_all_songs_toggle" -> {
                repo.toggleArtistAllSongs()
                return
            }
            mode == "open_first_artist_album" -> {
                val firstAlbum = repo.state.value.activeArtistProfile?.albums?.firstOrNull {
                    it.trackCount > 1 || it.preloadedTracks.size > 1
                } ?: repo.state.value.activeArtistProfile?.albums?.firstOrNull()
                if (firstAlbum != null) {
                    repo.openPlaylistTile(firstAlbum)
                }
                return
            }
            mode.startsWith("artist_filter:") -> {
                val q = intent.getStringExtra("mode")?.trim()?.substringAfter(":")?.trim().orEmpty()
                repo.updateArtistAlbumFilter(q)
                return
            }
            mode == "restore_main" || mode == "close_windows" -> {
                if (LaunchModeBus.isCompanionMounted.value) {
                    onLaunchMode("restore_main")
                } else {
                    repo.restoreMainWindowWhenCompanionNotMounted()
                }
                return
            }
        }
        onLaunchMode(mode)
    }
}
