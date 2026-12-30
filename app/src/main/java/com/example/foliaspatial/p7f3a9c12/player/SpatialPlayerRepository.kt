package com.example.foliaspatial.p7f3a9c12.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.audio.ProceduralDemoAudioGenerator
import com.example.foliaspatial.p7f3a9c12.audio.RealAudioFftAnalyzer
import com.example.foliaspatial.p7f3a9c12.audio.SpatialAudioFxController
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.ai.AiThemeApiClient
import com.example.foliaspatial.p7f3a9c12.ai.AiThemeCacheStore
import com.example.foliaspatial.p7f3a9c12.ai.AiThemeProtocol
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.AiProviderPreset
import com.example.foliaspatial.p7f3a9c12.model.AiProviderProtocol
import com.example.foliaspatial.p7f3a9c12.model.AiThemeGenerationStatus
import com.example.foliaspatial.p7f3a9c12.model.AiThemeSettings
import com.example.foliaspatial.p7f3a9c12.model.FoliumCompatibilityLevel
import com.example.foliaspatial.p7f3a9c12.model.FoliumMarketFilter
import com.example.foliaspatial.p7f3a9c12.model.FoliumMarketModItem
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegistrySnapshot
import com.example.foliaspatial.p7f3a9c12.mods.FoliumMarketplaceClient
import com.example.foliaspatial.p7f3a9c12.mods.FoliumVisualModStore
import com.example.foliaspatial.p7f3a9c12.model.AudioFftSnapshot
import com.example.foliaspatial.p7f3a9c12.model.BoundLyricRecord
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.CustomUserPlaylist
import com.example.foliaspatial.p7f3a9c12.model.DEFAULT_BRAVAIS_BACKDROP_OPACITY
import com.example.foliaspatial.p7f3a9c12.model.DEFAULT_BRAVAIS_TILE_SCALE
import com.example.foliaspatial.p7f3a9c12.model.DEFAULT_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LumiereColorMixPreset
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.LyricCandidate
import com.example.foliaspatial.p7f3a9c12.model.LyricFontStyle
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.MAX_BRAVAIS_TILE_SCALE
import com.example.foliaspatial.p7f3a9c12.model.MAX_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MIN_BRAVAIS_TILE_SCALE
import com.example.foliaspatial.p7f3a9c12.model.MIN_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MachiScenePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiTimePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiWeatherPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetAudioVisPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.QrLoginUiState
import com.example.foliaspatial.p7f3a9c12.model.SourceRunState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.StudioSurfaceMode
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.TiltColorPreset
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.sources.AmllLyricClient
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import com.example.foliaspatial.p7f3a9c12.sources.FoliaStageBridgeClient
import com.example.foliaspatial.p7f3a9c12.sources.LocalDeviceMusicScanner
import com.example.foliaspatial.p7f3a9c12.sources.LrcLibClient
import com.example.foliaspatial.p7f3a9c12.sources.RemotePlayerSnapshot
import com.example.foliaspatial.p7f3a9c12.sources.SubsonicSourceClient
import com.example.foliaspatial.p7f3a9c12.sources.UnifiedLyricSearchService
import com.example.foliaspatial.p7f3a9c12.sources.kugou.KuGouStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.netease.NetEaseStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.qq.QqMusicStandaloneClient
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Application-wide singleton repository for Folia Space synchronized across:
 * - Main Studio Hub (DefaultWindowContainer — Infinite Bravais Wall + Folia major Web core)
 * - Floating Companion Lyrics (WindowContainer "CompanionLyrics")
 * - Full Space Lyric Theater (Stage "LyricStage")
 */
object SpatialPlayerRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tickerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()
    private val _telemetry = MutableStateFlow(PlaybackTelemetry())
    val telemetry: StateFlow<PlaybackTelemetry> = _telemetry.asStateFlow()
    private val _clockSyncEpoch = MutableStateFlow(0)
    val clockSyncEpoch: StateFlow<Int> = _clockSyncEpoch.asStateFlow()

    private fun bumpClockSyncEpoch() {
        _clockSyncEpoch.update { it + 1 }
    }

    /**
     * Atomically samples the freshest live playback position at the exact instant of clock push,
     * eliminating stale background ticker lag paired with a fresh `sentAtMs`.
     */
    fun sampleExactPlaybackPositionMs(): Long {
        val s = _state.value
        val dur = s.durationMs.coerceAtLeast(1000L)
        if (!s.isPlaying) {
            return _telemetry.value.positionMs.coerceIn(0L, dur)
        }
        return when {
            s.isExternalStageDriven -> {
                val now = System.currentTimeMillis()
                (externalClockAnchorPosMs + (now - externalClockAnchorWallMs)).coerceIn(0L, dur)
            }
            usingPreparedMediaPlayer && mediaPlayer != null -> {
                runCatching {
                    mediaPlayer!!.currentPosition.toLong().coerceIn(0L, dur)
                }.getOrDefault(_telemetry.value.positionMs.coerceIn(0L, dur))
            }
            else -> _telemetry.value.positionMs.coerceIn(0L, dur)
        }
    }

    private const val TAG = "FoliaPlayerRepo"

    private const val EMPTY_BANNER_LIKED = "暂无喜欢的音乐"
    private const val EMPTY_BANNER_PINNED = "暂无已钉或自建歌单"
    private const val EMPTY_BANNER_RECENT = "暂无最近播放记录"
    private const val EMPTY_BANNER_LOCAL = "暂无本地音乐，可将音频放入 Music/FoliaSpace"
    private const val EMPTY_BANNER_PC_DISCONNECTED = "未连接 PC 端，请在「设置 → 联动与自托管」中配置"
    private const val EMPTY_BANNER_PC_EMPTY = "PC 端当前暂无播放曲目"
    private const val EMPTY_BANNER_SUBSONIC_UNCONFIGURED = "未配置服务器，请在「设置 → 联动与自托管」中设置"
    private const val EMPTY_BANNER_SUBSONIC_EMPTY = "当前服务器暂无曲目"
    private const val EMPTY_BANNER_NETEASE_DISABLED = "网易云音源未启用，可在「设置 → 音源与模组」中开启"
    private const val EMPTY_BANNER_LOGIN_REQUIRED = "请先点击顶栏「网页登录」同步歌单"
    private const val EMPTY_BANNER_NO_PLAYLISTS = "暂未获取到歌单内容"

    private val EMPTY_SOURCE_BANNERS: Set<String> = setOf(
        EMPTY_BANNER_LIKED,
        EMPTY_BANNER_PINNED,
        EMPTY_BANNER_RECENT,
        EMPTY_BANNER_LOCAL,
        EMPTY_BANNER_PC_DISCONNECTED,
        EMPTY_BANNER_PC_EMPTY,
        EMPTY_BANNER_SUBSONIC_UNCONFIGURED,
        EMPTY_BANNER_SUBSONIC_EMPTY,
        EMPTY_BANNER_NETEASE_DISABLED,
        EMPTY_BANNER_LOGIN_REQUIRED,
        EMPTY_BANNER_NO_PLAYLISTS,
        "尚未收藏歌曲，点击底部播放栏红心即可加入「我喜欢」",
        "暂无已钉或自建歌单，点击顶栏「+ 歌单」或展开歌单点击「钉在桌面」即可固定",
    )

    private val stageClient = FoliaStageBridgeClient()
    private val subsonicClient = SubsonicSourceClient()
    private val netEaseClient = NetEaseStandaloneClient()
    private val qqClient = QqMusicStandaloneClient
    private val kugouClient = KuGouStandaloneClient

    private var appContext: Context? = null
    private var sourceRegistry: FoliaSourcePluginRegistry? = null
    private var libraryPersistence: UserLibraryPersistence? = null
    private var aiThemeCache: AiThemeCacheStore? = null
    private var visualModStore: FoliumVisualModStore? = null
    private val aiThemeClient = AiThemeApiClient()
    private var activeAiThemeJob: Job? = null
    private val autoAttemptedAiTrackIds = LinkedHashSet<String>()
    private var mediaPlayer: MediaPlayer? = null
    private var fftAnalyzer: RealAudioFftAnalyzer? = null
    private val audioFxController = SpatialAudioFxController()
    private val shuffleRoundPlanner = ShuffleRoundPlanner()
    private var volumeFadeJob: Job? = null
    private var consecutiveSkipFailures = 0
    private var initialized = false
    private var demoTracks: List<TrackItem> = emptyList()
    private var localTracks: List<TrackItem> = emptyList()
    private var subsonicTracks: List<TrackItem> = emptyList()
    private var remoteSearchTracks: List<TrackItem> = emptyList()
    private var neteaseTracks: List<TrackItem> = emptyList()
    private var qqTracks: List<TrackItem> = emptyList()
    private var kugouTracks: List<TrackItem> = emptyList()
    private var activeQueue: List<TrackItem> = emptyList()
    private val trackOriginTiles = java.util.concurrent.ConcurrentHashMap<String, PlaylistTile>()

    private var exploreLoadJob: Job? = null
    private var expandedTileJob: Job? = null
    private var audioResolveJob: Job? = null
    private var qrPollJob: Job? = null
    private var bannerAutoClearJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var queueSaveDebounceJob: Job? = null
    private var activeLyricFetchJob: Job? = null
    private var activeLyricSearchJob: Job? = null
    private var activeCoverCacheJob: Job? = null
    private var rawCurrentTrackLyrics: List<LyricLine> = emptyList()

    private var externalClockAnchorPosMs = 0L
    private var externalClockAnchorWallMs = 0L
    private var synthFallbackClockMs = 0L
    private var usingPreparedMediaPlayer = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val ctx = context.applicationContext
        appContext = ctx
        fftAnalyzer = RealAudioFftAnalyzer(ctx)
        val registry = FoliaSourcePluginRegistry.create(ctx)
        val library = UserLibraryPersistence.create(ctx)
        val aiCache = AiThemeCacheStore.create(ctx)
        val modStore = FoliumVisualModStore.create(ctx)
        sourceRegistry = registry
        libraryPersistence = library
        aiThemeCache = aiCache
        visualModStore = modStore

        loadSavedSettings(ctx, registry, library)

        val enabledList = registry.enabledSources()
        val bootSource = enabledList.firstOrNull() ?: MusicSourceType.QQ_MUSIC

        _state.update {
            it.copy(
                currentSource = bootSource,
                enabledSources = enabledList,
                sourceEntries = registry.buildUiEntries(),
                customPlugins = registry.listCustomPlugins(),
                communityModsEnabled = registry.isCommunityModsEnabled(),
                anonymousLyricFallbackEnabled = registry.isAnonymousLyricFallbackEnabled(),
                likedTracks = library.getLikedTracks(),
                likedTrackIds = library.getLikedTrackIds(),
                pinnedTiles = library.getPinnedTiles(),
                customPlaylists = library.getCustomPlaylists(),
                recentTracks = library.getRecentTracks(),
                songNotes = library.getAllSongNotesMap(),
                neteaseAccount = netEaseClient.getSavedAccount(ctx),
                qqAccount = qqClient.getSavedAccount(ctx),
                kugouAccount = kugouClient.getSavedAccount(ctx),
            )
        }
        registerControlReceiver(ctx)
        startFrameTicker()

        scope.launch {
            val generated = withContext(Dispatchers.IO) {
                ProceduralDemoAudioGenerator.ensureDemoTracks(ctx)
            }
            demoTracks = generated

            val savedSession = withContext(Dispatchers.IO) { library.loadQueueSession() }
            if (savedSession != null && (savedSession.currentTrack != null || savedSession.queue.isNotEmpty())) {
                if (savedSession.queue.isNotEmpty()) {
                    activeQueue = savedSession.queue
                    _state.update { it.copy(queueTracks = savedSession.queue) }
                }
                val restoreTrack = savedSession.currentTrack ?: savedSession.queue.firstOrNull()
                if (restoreTrack != null && _state.value.currentTrack == null) {
                    playTrack(
                        track = restoreTrack,
                        autoStart = false,
                        morphToStage = false,
                        initialPositionMs = savedSession.positionMs,
                        recordHistory = false,
                    )
                }
            }
            refreshLocalMusic(silent = true)
        }

        // Populate the Bravais Explore Wall with the neutral boot source (QQ Music by default; never touches NetEase unless plugin enabled)
        loadExploreWall(bootSource, ExploreCategory.RECOMMEND)
    }

    private fun syncRegistryStateToUi() {
        val registry = sourceRegistry ?: return
        val enabled = registry.enabledSources()
        val entries = registry.buildUiEntries()
        val plugins = registry.listCustomPlugins()
        val curSrc = _state.value.currentSource
        val nextSrc = if (curSrc in enabled) curSrc else (enabled.firstOrNull() ?: MusicSourceType.LOCAL_DEVICE)
        val sourceSwitched = nextSrc != curSrc
        _state.update {
            it.copy(
                currentSource = nextSrc,
                enabledSources = enabled,
                sourceEntries = entries,
                customPlugins = plugins,
                communityModsEnabled = registry.isCommunityModsEnabled(),
                anonymousLyricFallbackEnabled = registry.isAnonymousLyricFallbackEnabled(),
            )
        }
        if (sourceSwitched) {
            selectSource(nextSrc)
        }
    }

    private fun syncLibraryStateToUi() {
        val library = libraryPersistence ?: return
        val playlists = library.getCustomPlaylists()
        _state.update { s ->
            val currentExpanded = s.expandedTile
            val isCustomExpanded = currentExpanded?.id?.startsWith("custom_pl_") == true
            val refreshedCustomExpanded = if (isCustomExpanded) {
                val plId = currentExpanded!!.id.removePrefix("custom_pl_")
                playlists.firstOrNull { it.id == plId }?.toPlaylistTile()
            } else {
                null
            }
            s.copy(
                likedTracks = library.getLikedTracks(),
                likedTrackIds = library.getLikedTrackIds(),
                pinnedTiles = library.getPinnedTiles(),
                customPlaylists = playlists,
                recentTracks = library.getRecentTracks(),
                songNotes = library.getAllSongNotesMap(),
                expandedTile = if (isCustomExpanded) (refreshedCustomExpanded ?: currentExpanded) else currentExpanded,
                expandedTileTracks = if (isCustomExpanded && refreshedCustomExpanded != null) {
                    refreshedCustomExpanded.preloadedTracks
                } else {
                    s.expandedTileTracks
                },
            )
        }
    }

    private fun scheduleSaveQueueSession() {
        queueSaveDebounceJob?.cancel()
        queueSaveDebounceJob = scope.launch {
            delay(450L)
            val s = _state.value
            val pos = _telemetry.value.positionMs
            withContext(Dispatchers.IO) {
                libraryPersistence?.saveQueueSession(
                    queue = activeQueue,
                    currentTrack = s.currentTrack,
                    positionMs = pos,
                )
            }
        }
    }

    private fun registerControlReceiver(ctx: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val extraUrl = intent?.getStringExtra("stage_url")
                val extraToken = intent?.getStringExtra("stage_token")
                val extraProvider = intent?.getStringExtra("stage_provider")
                if (!extraUrl.isNullOrBlank() || !extraToken.isNullOrBlank() || !extraProvider.isNullOrBlank()) {
                    val cur = _state.value.stageState
                    updateStageConfig(
                        baseUrl = extraUrl ?: cur.baseUrl,
                        token = extraToken ?: cur.token,
                        provider = extraProvider ?: cur.remoteProvider,
                    )
                }

                val extraPlayQuery = intent?.getStringExtra("play_query")?.trim()
                val extraSeekSec = intent?.getIntExtra("seek_sec", -1) ?: -1
                if (!extraPlayQuery.isNullOrBlank()) {
                    playRealTrackByQuery(extraPlayQuery, seekSec = extraSeekSec)
                    return
                }

                val mode = intent?.getStringExtra("mode")?.trim()?.lowercase() ?: return
                if (mode.isEmpty()) return
                when {
                    mode == "stage_connect" -> {
                        connectToFoliaStage()
                        return
                    }
                    mode == "stage_disconnect" -> {
                        disconnectFoliaStage()
                        return
                    }
                    mode == "stage_queue" -> {
                        loadFoliaStageQueue(switchToFoliaSource = true)
                        return
                    }
                    mode == "explore_wall" -> {
                        setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                        return
                    }
                    mode == "player_stage" -> {
                        setSurfaceMode(StudioSurfaceMode.ORIGINAL_PLAYER_STAGE)
                        return
                    }
                    mode == "source_netease" -> {
                        if (sourceRegistry?.getRunState(MusicSourceType.NETEASE_CLOUD) != SourceRunState.ENABLED) {
                            installNetEasePlugin()
                        }
                        selectSource(MusicSourceType.NETEASE_CLOUD)
                        return
                    }
                    mode == "source_qq" -> {
                        selectSource(MusicSourceType.QQ_MUSIC)
                        return
                    }
                    mode == "source_local" -> {
                        selectSource(MusicSourceType.LOCAL_DEVICE)
                        refreshLocalMusic(silent = false)
                        return
                    }
                    mode == "refresh_local" -> {
                        refreshLocalMusic(silent = false)
                        return
                    }
                    mode.startsWith("play_local_") -> {
                        val idx = mode.removePrefix("play_local_").toIntOrNull() ?: 0
                        localTracks.getOrNull(idx)?.let { track ->
                            playTrack(track, autoStart = true, morphToStage = true)
                        }
                        return
                    }
                    mode == "source_kugou" -> {
                        selectSource(MusicSourceType.KUGOU_MUSIC)
                        return
                    }
                    mode == "source_local" -> {
                        selectSource(MusicSourceType.LOCAL_DEVICE)
                        return
                    }
                    mode == "source_pc" -> {
                        selectSource(MusicSourceType.PC_FOLIA_STAGE)
                        return
                    }
                    mode == "source_demo" -> {
                        selectSource(MusicSourceType.DEMO_SHOWCASE)
                        return
                    }
                    mode == "plugin_install_netease" -> {
                        installNetEasePlugin()
                        return
                    }
                    mode == "plugin_remove_netease" -> {
                        uninstallNetEasePlugin()
                        return
                    }
                    mode == "mods_on" -> {
                        setCommunityModsEnabled(true)
                        return
                    }
                    mode == "mods_off" -> {
                        setCommunityModsEnabled(false)
                        return
                    }
                    mode == "cat_recommend" -> {
                        selectExploreCategory(ExploreCategory.RECOMMEND)
                        return
                    }
                    mode == "cat_toplist" -> {
                        selectExploreCategory(ExploreCategory.TOPLIST)
                        return
                    }
                    mode == "cat_liked" -> {
                        selectExploreCategory(ExploreCategory.LIKED)
                        return
                    }
                    mode == "cat_pinned" -> {
                        selectExploreCategory(ExploreCategory.PINNED)
                        return
                    }
                    mode == "cat_recent" -> {
                        selectExploreCategory(ExploreCategory.RECENT)
                        return
                    }
                    mode == "cat_my" -> {
                        selectExploreCategory(ExploreCategory.MY_PLAYLISTS)
                        return
                    }
                    mode == "chrome_theme_light" -> {
                        setChromeThemeMode(ChromeThemeMode.LIGHT_PEARL)
                        return
                    }
                    mode == "chrome_theme_dark" -> {
                        setChromeThemeMode(ChromeThemeMode.OBSIDIAN_DARK)
                        return
                    }
                    mode == "chrome_theme_auto" -> {
                        toggleChromeThemeMode()
                        return
                    }
                    mode == "chrome_theme_cycle" -> {
                        cycleChromeThemeMode()
                        return
                    }
                    mode == "artist_hot" -> {
                        openArtistHotSongs()
                        return
                    }
                    mode == "create_demo_playlist" -> {
                        val seed = _state.value.currentTrack ?: demoTracks.firstOrNull()
                        createCustomPlaylist("空间深夜混编", seed)
                        return
                    }
                    mode == "backup_export" -> {
                        exportLibraryBackupToDownloads()
                        return
                    }
                    mode == "backup_import" -> {
                        importLibraryBackupFromDownloads()
                        return
                    }
                    mode == "like_current" -> {
                        toggleLikeCurrentTrack()
                        return
                    }
                    mode == "pin_expanded" -> {
                        _state.value.expandedTile?.let { pinTileToDesk(it) }
                        return
                    }
                    mode == "queue_clear" -> {
                        clearQueue()
                        return
                    }
                    mode == "mute_toggle" -> {
                        toggleMute()
                        return
                    }
                    mode == "sleep_15" -> {
                        setSleepTimerMinutes(15)
                        return
                    }
                    mode == "sleep_off" -> {
                        setSleepTimerMinutes(null)
                        return
                    }
                    mode == "cover_theme_on" -> {
                        setUseCoverThemeColors(true)
                        return
                    }
                    mode == "cover_theme_off" -> {
                        setUseCoverThemeColors(false)
                        return
                    }
                    mode == "cover_theme_toggle" -> {
                        setUseCoverThemeColors(!_state.value.visualConfig.useCoverThemeColors)
                        return
                    }
                    mode == "random_viz_toggle" -> {
                        setRandomVisualizerPerSong(!_state.value.visualConfig.randomVisualizerPerSong)
                        return
                    }
                    mode == "handwriting_on" -> {
                        setHandwritingEnabled(true)
                        return
                    }
                    mode == "handwriting_off" -> {
                        setHandwritingEnabled(false)
                        return
                    }
                    mode == "handwriting_toggle" -> {
                        setHandwritingEnabled(!_state.value.visualConfig.handwritingEnabled)
                        return
                    }
                    mode == "harmony_on" -> {
                        setShowHarmonySubtitle(true)
                        return
                    }
                    mode == "harmony_off" -> {
                        setShowHarmonySubtitle(false)
                        return
                    }
                    mode == "now_playing_card_on" -> {
                        setShowNowPlayingCard(true)
                        return
                    }
                    mode == "now_playing_card_off" -> {
                        setShowNowPlayingCard(false)
                        return
                    }
                    mode == "mirror_layout_toggle" -> {
                        setMirrorLayoutEnabled(!_state.value.visualConfig.mirrorLayoutEnabled)
                        return
                    }
                    mode == "film_post_on" -> {
                        setFilmPostProcessEnabled(true)
                        return
                    }
                    mode == "film_post_off" -> {
                        setFilmPostProcessEnabled(false)
                        return
                    }
                    mode == "stage_follow_theme_on" -> {
                        setStageFollowsChromeTheme(true)
                        return
                    }
                    mode == "stage_follow_theme_off" -> {
                        setStageFollowsChromeTheme(false)
                        return
                    }
                    mode == "metaphor_flip_on" -> {
                        setMetaphorFlipPaperInk(true)
                        return
                    }
                    mode == "metaphor_flip_off" -> {
                        setMetaphorFlipPaperInk(false)
                        return
                    }
                    mode == "sora_blank_on" -> {
                        setSoraBlank(true)
                        return
                    }
                    mode == "sora_blank_off" -> {
                        setSoraBlank(false)
                        return
                    }
                    mode == "nomand_orig_on" -> {
                        setNomandOriginalColors(true)
                        return
                    }
                    mode == "nomand_orig_off" -> {
                        setNomandOriginalColors(false)
                        return
                    }
                    mode.startsWith("font_style_") -> {
                        setLyricFontStyle(LyricFontStyle.fromId(mode.removePrefix("font_style_")))
                        return
                    }
                    mode.startsWith("anim_intensity_") -> {
                        setAnimationIntensity(LyricAnimationIntensity.fromId(mode.removePrefix("anim_intensity_")))
                        return
                    }
                    mode.startsWith("machi_scene_") -> {
                        setMachiScene(MachiScenePreset.fromId(mode.removePrefix("machi_scene_")))
                        return
                    }
                    mode.startsWith("machi_time_") -> {
                        setMachiTimeOfDay(MachiTimePreset.fromId(mode.removePrefix("machi_time_")))
                        return
                    }
                    mode.startsWith("machi_weather_") -> {
                        setMachiWeather(MachiWeatherPreset.fromId(mode.removePrefix("machi_weather_")))
                        return
                    }
                    mode.startsWith("nebbia_scene_") -> {
                        setNebbiaScene(NebbiaScenePreset.fromId(mode.removePrefix("nebbia_scene_")))
                        return
                    }
                    mode.startsWith("nebbia_appear_") -> {
                        setNebbiaAppear(NebbiaAppearPreset.fromId(mode.removePrefix("nebbia_appear_")))
                        return
                    }
                    mode.startsWith("nebbia_fade_") -> {
                        setNebbiaFade(NebbiaFadePreset.fromId(mode.removePrefix("nebbia_fade_")))
                        return
                    }
                    mode.startsWith("cappella_avatar_") -> {
                        setCappellaAvatarSource(CappellaAvatarSource.fromId(mode.removePrefix("cappella_avatar_")))
                        return
                    }
                    mode.startsWith("tempera_color_") -> {
                        setTemperaColorMode(TemperaColorMode.fromId(mode.removePrefix("tempera_color_")))
                        return
                    }
                    mode.startsWith("tune_char_") -> {
                        setTuneCharacter(TuneCharacterPreset.fromId(mode.removePrefix("tune_char_")))
                        return
                    }
                    mode.startsWith("tune_scene_") -> {
                        setTuneScene(TuneScenePreset.fromId(mode.removePrefix("tune_scene_")))
                        return
                    }
                    mode == "monet_rect" -> {
                        setMonetPortraitStyle(MonetPortraitStyle.GALLERY_RECT)
                        return
                    }
                    mode == "monet_square" -> {
                        setMonetPortraitStyle(MonetPortraitStyle.SQUARE)
                        return
                    }
                    mode == "qr_netease" -> {
                        openQrLogin(QrLoginPlatform.NETEASE)
                        return
                    }
                    mode == "qr_qq" -> {
                        openQrLogin(QrLoginPlatform.QQ)
                        return
                    }
                    mode == "qr_kugou" -> {
                        openQrLogin(QrLoginPlatform.KUGOU)
                        return
                    }
                    mode == "qr_close" -> {
                        closeQrLogin()
                        return
                    }
                    mode == "open_first_tile" -> {
                        val candidate = _state.value.exploreTiles.firstOrNull { it.trackCount != 1 }
                            ?: _state.value.exploreTiles.firstOrNull()
                        if (candidate != null) openPlaylistTile(candidate)
                        return
                    }
                    mode == "close_tile" -> {
                        closeExpandedTile()
                        return
                    }
                    mode == "wall_feathered" -> {
                        setBravaisDisplayMode(BravaisDisplayMode.FEATHERED_BORDERLESS)
                        return
                    }
                    mode == "wall_classic" -> {
                        setBravaisDisplayMode(BravaisDisplayMode.CLASSIC_RECT)
                        return
                    }
                    mode == "poster_tint_on" -> {
                        setBravaisPosterTintEnabled(true)
                        return
                    }
                    mode == "poster_tint_off" -> {
                        setBravaisPosterTintEnabled(false)
                        return
                    }
                    mode == "poster_tint_toggle" -> {
                        toggleBravaisPosterTint()
                        return
                    }
                    mode.startsWith("tile_scale_") -> {
                        val pct = mode.removePrefix("tile_scale_").toFloatOrNull()
                        if (pct != null) {
                            setBravaisTileScale(pct / 100f)
                        }
                        return
                    }
                    mode.startsWith("wall_backdrop_") -> {
                        val pct = mode.removePrefix("wall_backdrop_").toFloatOrNull()
                        if (pct != null) {
                            setBravaisBackdropOpacity(pct / 100f)
                        }
                        return
                    }
                    mode == "stage_split_on" -> {
                        setSpatialLayeredStage(true)
                        return
                    }
                    mode == "stage_split_off" -> {
                        setSpatialLayeredStage(false)
                        return
                    }
                    mode == "stage_split_toggle" -> {
                        toggleSpatialLayeredStage()
                        return
                    }
                    mode.startsWith("stage_depth_") -> {
                        val depth = mode.removePrefix("stage_depth_").toFloatOrNull()
                        if (depth != null) {
                            setSpatialStageZDepthDp(depth)
                        }
                        return
                    }
                    mode == "order_cycle" -> {
                        cyclePlaybackOrderMode()
                        return
                    }
                    mode == "queue_append_expanded" -> {
                        val originTile = _state.value.expandedTile
                        val list = _state.value.expandedTileTracks.ifEmpty {
                            originTile?.preloadedTracks.orEmpty()
                        }
                        if (list.isNotEmpty()) {
                            appendTracksToQueue(list, originTile?.title ?: "当前歌单", originTile = originTile)
                        }
                        return
                    }
                    mode == "lyric_offset_plus" -> {
                        adjustLyricOffset(500L)
                        return
                    }
                    mode == "lyric_offset_minus" -> {
                        adjustLyricOffset(-500L)
                        return
                    }
                    mode == "lyric_offset_reset" -> {
                        resetLyricOffset()
                        return
                    }
                    mode == "ai_import_demo" -> {
                        val cur = _state.value.currentTrack
                        if (cur != null) {
                            val demo = AiThemeProtocol.buildDemoShowcaseDualTheme(cur.title)
                            val raw = AiThemeProtocol.toJsonString(demo, indentSpaces = 0)
                            importAiThemeJsonForCurrentTrack(raw)
                        } else {
                            showTransientBanner("当前暂无曲目，无法导入示例 AI 主题")
                        }
                        return
                    }
                    mode == "ai_clear_current" -> {
                        deleteAiThemeForCurrentTrack()
                        return
                    }
                    mode == "ai_toggle_active" -> {
                        setAiThemeActiveForCurrentTrack(!_state.value.aiThemeActiveForCurrentTrack)
                        return
                    }
                    mode == "settings_tab_ai" -> {
                        LaunchModeBus.dispatch("settings_tab_ai")
                        return
                    }
                    mode == "folium_install_samples" -> {
                        installBuiltInFoliumSamples()
                        return
                    }
                    mode == "folium_viz_sample" -> {
                        selectModVisualizer("mod:${FoliumVisualModStore.SAMPLE_AURORA_ID}:aurora-text")
                        return
                    }
                    mode == "folium_bg_sample" -> {
                        selectModBackground("mod:${FoliumVisualModStore.SAMPLE_NEBULA_BG_ID}:nebula-ribbon")
                        return
                    }
                    mode == "folium_clear_selection" -> {
                        selectModVisualizer(null)
                        selectModBackground(null)
                        return
                    }
                    mode == "folium_toggle_enabled" -> {
                        setVisualModsEnabled(!_state.value.visualModsEnabled)
                        return
                    }
                    mode == "settings_tab_market" -> {
                        LaunchModeBus.dispatch("settings_tab_market")
                        refreshFoliumMarketCatalog(forceNetwork = false)
                        return
                    }
                    mode == "market_refresh" -> {
                        refreshFoliumMarketCatalog(forceNetwork = true)
                        return
                    }
                    mode == "market_filter_compatible" -> {
                        setFoliumMarketFilter(FoliumMarketFilter.COMPATIBLE)
                        return
                    }
                    mode == "market_filter_all" -> {
                        setFoliumMarketFilter(FoliumMarketFilter.ALL)
                        return
                    }
                    mode == "market_install_52hz" -> {
                        installMarketModByIdAndSelect(
                            modId = "visualizer52hz",
                            preferredVisualizerFullId = "mod:visualizer52hz:rings",
                        )
                        return
                    }
                    mode.startsWith("market_install:") -> {
                        val modId = mode.removePrefix("market_install:").trim()
                        if (modId.isNotEmpty()) {
                            installMarketModByIdAndSelect(
                                modId = modId,
                                preferredVisualizerFullId = null,
                            )
                        }
                        return
                    }
                    mode.startsWith("folium_select_viz:") -> {
                        val fullId = mode.removePrefix("folium_select_viz:").trim()
                        if (fullId.isNotEmpty()) selectModVisualizer(fullId)
                        return
                    }
                    mode.startsWith("folium_select_bg:") -> {
                        val fullId = mode.removePrefix("folium_select_bg:").trim()
                        if (fullId.isNotEmpty()) selectModBackground(fullId)
                        return
                    }
                    mode.startsWith("folium_set_param:") -> {
                        val parts = mode.removePrefix("folium_set_param:").split("|", limit = 3)
                        if (parts.size == 3) {
                            setFoliumModParam(parts[0].trim(), parts[1].trim(), parts[2].trim())
                        }
                        return
                    }
                    mode == "folium_dump_status" -> {
                        val s = _state.value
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
                        setBravaisFiniteWallMode(true)
                        return
                    }
                    mode == "wall_finite_off" -> {
                        setBravaisFiniteWallMode(false)
                        return
                    }
                    mode == "wall_finite_toggle" -> {
                        setBravaisFiniteWallMode(!_state.value.bravaisFiniteWallMode)
                        return
                    }
                    mode == "locate_playing" -> {
                        LaunchModeBus.dispatch("locate_playing")
                        return
                    }
                    mode == "eq_off" -> {
                        setAudioEqEnabled(false)
                        return
                    }
                    mode.startsWith("eq_preset_") -> {
                        val preset = AudioEqPreset.fromId(mode.removePrefix("eq_preset_"))
                        selectAudioEqPreset(preset)
                        return
                    }
                    mode == "speed_125" -> {
                        setPlaybackSpeed(1.25f)
                        return
                    }
                    mode == "speed_100" -> {
                        setPlaybackSpeed(1.0f)
                        return
                    }
                    mode == "sleep_stop_after_current" -> {
                        setSleepTimerStopAfterCurrent(true)
                        return
                    }
                    mode == "monet_desc_always" -> {
                        setMonetDescriptionMode(MonetDescriptionMode.ALWAYS)
                        return
                    }
                    mode == "monet_desc_auto" -> {
                        setMonetDescriptionMode(MonetDescriptionMode.AUTO)
                        return
                    }
                    mode == "monet_desc_hidden" -> {
                        setMonetDescriptionMode(MonetDescriptionMode.HIDDEN)
                        return
                    }
                    mode == "song_note_demo" -> {
                        val cur = _state.value.currentTrack
                        if (cur != null) {
                            saveSongNoteForCurrentTrack("戴上耳机的那一刻，雨夜和初恋的味道一起回来了。", listOf("深夜", "回忆", "经典"))
                            setShowSongNoteOnMonet(true)
                        }
                        return
                    }
                    mode == "play_real_classic" -> {
                        playRealTrackByQuery(
                            query = null,
                            preferBilingual = false,
                            seekSec = extraSeekSec,
                        )
                        return
                    }
                    mode == "play_real_bilingual" -> {
                        playRealTrackByQuery(
                            query = null,
                            preferBilingual = true,
                            seekSec = extraSeekSec,
                        )
                        return
                    }
                    mode == "play_demo_now" -> {
                        val target = demoTracks.firstOrNull()
                        if (target != null) {
                            syncActiveQueue(demoTracks)
                            playTrack(target, autoStart = true, morphToStage = false)
                            seekTo(12_000L)
                        }
                        return
                    }
                    mode.startsWith("viz_") -> {
                        val vizId = mode.removePrefix("viz_")
                        setVisualizerMode(FoliaVisualizerMode.fromId(vizId))
                    }
                    mode == "bg_latent_both" -> {
                        setLatentDisplayMode(LatentDisplayMode.BOTH)
                        return
                    }
                    mode == "bg_latent_dithering" -> {
                        setLatentDisplayMode(LatentDisplayMode.DITHERING)
                        return
                    }
                    mode == "bg_latent_mesh" -> {
                        setLatentDisplayMode(LatentDisplayMode.MESH)
                        return
                    }
                    mode == "nomand_dither" || mode == "nomand_dithering" -> {
                        setNomandEffectMode(NomandEffectMode.DITHERING)
                        return
                    }
                    mode == "nomand_glass" || mode == "nomand_fluted_glass" -> {
                        setNomandEffectMode(NomandEffectMode.FLUTED_GLASS)
                        return
                    }
                    mode == "nomand_paper" || mode == "nomand_paper_texture" -> {
                        setNomandEffectMode(NomandEffectMode.PAPER_TEXTURE)
                        return
                    }
                    mode == "nomand_halftone" || mode == "nomand_halftone_dots" -> {
                        setNomandEffectMode(NomandEffectMode.HALFTONE_DOTS)
                        return
                    }
                    mode == "nomand_lens" || mode == "nomand_lens_distortion" -> {
                        setNomandEffectMode(NomandEffectMode.LENS_DISTORTION)
                        return
                    }
                    mode.startsWith("bg_") -> {
                        val bgId = mode.removePrefix("bg_")
                        setBackgroundMode(FoliaBackgroundMode.fromId(bgId))
                    }
                    mode == "theme_cycle" -> cycleTheme()
                    mode == "track_next" -> nextTrack()
                    mode == "track_prev" -> prevTrack()
                    mode.startsWith("vibrancy_") -> {
                        val pct = mode.removePrefix("vibrancy_").toIntOrNull()
                        if (pct != null) {
                            updateVisualConfig { it.copy(backgroundVibrancy = (pct / 100f).coerceIn(0.25f, 0.95f)) }
                        }
                    }
                    mode.startsWith("companion_viz_") -> {
                        selectCompanionVisualizerMode(mode.removePrefix("companion_viz_"))
                        return
                    }
                    mode == "chrome_hide" -> LaunchModeBus.setChromeForceHidden(true)
                    mode == "chrome_show" -> LaunchModeBus.setChromeForceHidden(false)
                    mode == "restore_main" || mode == "close_windows" -> {
                        scope.launch {
                            if (!LaunchModeBus.isMainStudioMounted.value) {
                                LaunchModeBus.openMainStudioActivity(appContext)
                                repeat(24) {
                                    if (LaunchModeBus.isMainStudioMounted.value) return@repeat
                                    delay(50L)
                                }
                                delay(120L)
                            }
                            LaunchModeBus.dispatch("close_companion")
                        }
                        return
                    }
                }
                LaunchModeBus.dispatch(mode)
            }
        }
        val filter = IntentFilter("com.example.foliaspatial.CONTROL")
        val isDebuggable = (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val receiverFlag = if (isDebuggable) Context.RECEIVER_EXPORTED else Context.RECEIVER_NOT_EXPORTED
        ctx.registerReceiver(receiver, filter, receiverFlag)
    }

    private fun loadSavedSettings(
        ctx: Context,
        registry: FoliaSourcePluginRegistry,
        @Suppress("UNUSED_PARAMETER") library: UserLibraryPersistence,
    ) {
        val prefs = ctx.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)
        val savedStageUrl = prefs.getString("stage_url", "http://127.0.0.1:32107") ?: "http://127.0.0.1:32107"
        val isEmulator = android.os.Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            android.os.Build.PRODUCT.contains("emulator", ignoreCase = true) ||
            android.os.Build.MODEL.contains("Emulator", ignoreCase = true)
        val stageUrl = if (
            !isEmulator &&
            (savedStageUrl == "http://10.0.2.2:32107" || savedStageUrl == "http://192.168.1.100:32107")
        ) {
            prefs.edit().putString("stage_url", "http://127.0.0.1:32107").apply()
            "http://127.0.0.1:32107"
        } else {
            savedStageUrl
        }
        val stageToken = prefs.getString("stage_token", "") ?: ""
        val stageProvider = prefs.getString("stage_provider", "qq") ?: "qq"
        val subUrl = prefs.getString("sub_url", "") ?: ""
        val subUser = prefs.getString("sub_user", "") ?: ""
        val subPass = prefs.getString("sub_pass", "") ?: ""

        // Auto-promote already-configured NAS or PC Stage sources unless explicitly toggled by user
        if (stageToken.isNotBlank()) {
            registry.promoteSourceIfConfigured(MusicSourceType.PC_FOLIA_STAGE)
        }
        if (subUrl.isNotBlank()) {
            registry.promoteSourceIfConfigured(MusicSourceType.NAVIDROME_SUBSONIC)
        }

        val savedLayeredStage = prefs.getBoolean("spatial_layered_stage", true)
        val savedStageDepthDp = prefs.getFloat("spatial_stage_z_depth_v2_dp", DEFAULT_STAGE_Z_DEPTH_DP)
            .coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP)
        val savedOrderMode = runCatching {
            PlaybackOrderMode.valueOf(
                prefs.getString("playback_order_mode", PlaybackOrderMode.SEQUENTIAL.name)
                    ?: PlaybackOrderMode.SEQUENTIAL.name,
            )
        }.getOrDefault(PlaybackOrderMode.SEQUENTIAL)
        val savedLatentDisplay = LatentDisplayMode.fromId(prefs.getString("latent_display_mode", "both"))
        val savedNomandEffect = NomandEffectMode.fromId(prefs.getString("nomand_effect_mode", "dithering"))
        val savedChromeTheme = ChromeThemeMode.fromId(prefs.getString("chrome_theme_mode", ChromeThemeMode.LIGHT_PEARL.id))
        val savedStageFollowsChrome = prefs.getBoolean("stage_follows_chrome_theme", true)
        val savedNomandOriginalColors = prefs.getBoolean("nomand_original_colors", false)
        val savedSoraBlank = prefs.getBoolean("sora_blank", false)
        val savedLyricFontStyle = LyricFontStyle.fromId(prefs.getString("viz_lyric_font_style", "serif"))
        val savedAnimationIntensity = LyricAnimationIntensity.fromId(prefs.getString("viz_animation_intensity", "normal"))
        val savedShowTranslation = prefs.getBoolean("show_translation", true)
        val savedShowPhonetic = prefs.getBoolean("show_phonetic", true)
        val savedShowHarmony = prefs.getBoolean("show_harmony_subtitle", true)
        val savedShowNowPlayingCard = prefs.getBoolean("show_now_playing_card", true)
        val savedFilterCredits = prefs.getBoolean("filter_lyric_credits", true)
        val savedUseCoverTheme = prefs.getBoolean("use_cover_theme_colors", true)
        val savedRandomViz = prefs.getBoolean("random_visualizer_per_song", false)
        val savedHandwriting = prefs.getBoolean("viz_handwriting_enabled", false)
        val savedMirrorLayout = prefs.getBoolean("viz_mirror_layout_enabled", false)
        val savedPendoloHub = prefs.getBoolean("viz_pendolo_hub_view", false)
        val savedFilmPost = prefs.getBoolean("viz_film_post_process", false)
        val savedMetaphorNeg = prefs.getBoolean("viz_metaphor_negative", true)
        val savedMetaphorFlip = prefs.getBoolean("viz_metaphor_flip_paper_ink", false)
        val savedMetaphorTransitions = prefs.getBoolean("viz_metaphor_transitions", true)
        val savedMachiScene = MachiScenePreset.fromId(prefs.getString("viz_machi_scene", "auto"))
        val savedMachiTime = MachiTimePreset.fromId(prefs.getString("viz_machi_time", "auto"))
        val savedMachiWeather = MachiWeatherPreset.fromId(prefs.getString("viz_machi_weather", "rain"))
        val savedMachiMotion = prefs.getBoolean("viz_machi_motion", true)
        val savedNebbiaScene = NebbiaScenePreset.fromId(prefs.getString("viz_nebbia_scene", "night"))
        val savedNebbiaAppear = NebbiaAppearPreset.fromId(prefs.getString("viz_nebbia_appear", "auto"))
        val savedNebbiaFade = NebbiaFadePreset.fromId(prefs.getString("viz_nebbia_fade", "fog"))
        val savedTuneScene = TuneScenePreset.fromId(prefs.getString("viz_tune_scene", "auto"))
        val savedTuneCharacter = TuneCharacterPreset.fromId(prefs.getString("viz_tune_character", "folia"))
        val savedTiltColor = TiltColorPreset.fromId(prefs.getString("viz_tilt_color", "default"))
        val savedHanabiColor = HanabiColorPreset.fromId(prefs.getString("viz_hanabi_color", "mixed"))
        val savedLumiereTrails = prefs.getBoolean("viz_lumiere_trails", true)
        val savedLumiereColorMix = LumiereColorMixPreset.fromId(prefs.getString("viz_lumiere_color_mix", "balanced"))
        val savedCappellaAvatar = CappellaAvatarSource.fromId(prefs.getString("viz_cappella_avatar", "cover"))
        val savedCappellaEmoji = prefs.getBoolean("viz_cappella_emoji", true)
        val savedTemperaColor = TemperaColorMode.fromId(prefs.getString("viz_tempera_color", "duo"))
        val savedTemperaWholeLine = prefs.getBoolean("viz_tempera_whole_line", false)
        val savedFumeTracking = FumeTrackingMode.fromId(prefs.getString("viz_fume_tracking", "smooth"))
        val savedFumePrintMarks = prefs.getBoolean("viz_fume_print_marks", true)
        val savedCladdaghAxis = prefs.getBoolean("viz_claddagh_axis_line", true)
        val savedClassicRotation = prefs.getBoolean("viz_classic_word_rotation", true)
        val savedPartitaGuides = prefs.getBoolean("viz_partita_guide_lines", true)
        val savedSonnetGuide = prefs.getBoolean("viz_sonnet_guide", false)
        val savedMonetPortraitStyle = MonetPortraitStyle.fromId(prefs.getString("viz_monet_portrait_style", "rectangular"))
        val savedMonetShowPortrait = prefs.getBoolean("viz_monet_show_portrait", true)
        val savedMonetAudioVis = MonetAudioVisPreset.fromId(prefs.getString("viz_monet_audio_vis", "off"))
        val savedVolume = prefs.getFloat("app_volume", 1.0f).coerceIn(0f, 1f)
        val savedMuted = prefs.getBoolean("app_muted", false)
        val savedQuality = OnlineAudioQuality.fromId(prefs.getString("online_audio_quality", "exhigh"))
        val savedTileScale = prefs.getFloat("bravais_tile_scale_v2", DEFAULT_BRAVAIS_TILE_SCALE)
            .coerceIn(MIN_BRAVAIS_TILE_SCALE, MAX_BRAVAIS_TILE_SCALE)
        val savedPosterTint = prefs.getBoolean("bravais_poster_tint_enabled", true)
        val savedBackdropOpacity = prefs.getFloat("bravais_backdrop_opacity", DEFAULT_BRAVAIS_BACKDROP_OPACITY)
            .coerceIn(0f, 1f)
        val savedCompanionMode = prefs.getString("companion_mode_id", "classic") ?: "classic"
        LaunchModeBus.setCompanionMode(savedCompanionMode)
        val savedAiProtocol = AiProviderProtocol.fromId(prefs.getString("ai_protocol", AiProviderProtocol.OPENAI_COMPATIBLE.id))
        val savedAiPresetId = prefs.getString("ai_preset_id", AiProviderPreset.DEEPSEEK.id) ?: AiProviderPreset.DEEPSEEK.id
        val savedAiUrl = prefs.getString("ai_api_url", AiProviderPreset.DEEPSEEK.baseUrl) ?: AiProviderPreset.DEEPSEEK.baseUrl
        val savedAiKey = prefs.getString("ai_api_key", "") ?: ""
        val savedAiModel = prefs.getString("ai_model", AiProviderPreset.DEEPSEEK.defaultModel) ?: AiProviderPreset.DEEPSEEK.defaultModel
        val savedAiAuto = prefs.getBoolean("ai_auto_generate", false)
        val savedAiPreferCached = prefs.getBoolean("ai_prefer_cached", true)
        val savedVisualModsEnabled = prefs.getBoolean("visual_mods_enabled", false)
        val savedModVizId = prefs.getString("active_mod_visualizer_id", null)?.takeIf { it.isNotBlank() }
        val savedModBgId = prefs.getString("active_mod_background_id", null)?.takeIf { it.isNotBlank() }
        val installedMods = visualModStore?.listInstalledMods().orEmpty()
        val loadedModParams = visualModStore?.getAllParams().orEmpty()
        val savedFiniteWall = prefs.getBoolean("bravais_finite_wall_mode", false)
        val savedPlaybackFade = prefs.getBoolean("playback_fade_enabled", true)
        val savedShuffleNoRepeat = prefs.getBoolean("shuffle_round_no_repeat", true)
        val savedAutoSkip = prefs.getBoolean("auto_skip_unplayable", true)
        val savedSpeed = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f)
        val savedMonetDescMode = MonetDescriptionMode.fromId(prefs.getString("viz_monet_desc_mode", "auto"))
        val savedShowNoteOnMonet = prefs.getBoolean("viz_show_note_on_monet", false)
        val savedEqEnabled = prefs.getBoolean("audio_eq_enabled", false)
        val savedEqPreset = AudioEqPreset.fromId(prefs.getString("audio_eq_preset", AudioEqPreset.FLAT.id))
        val savedEqBands = prefs.getString("audio_eq_bands_db", "0,0,0,0,0")
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull()?.coerceIn(-12, 12) }
            ?.takeIf { it.size == 5 }
            ?: savedEqPreset.bandGainsDb
        val savedEqBass = prefs.getInt("audio_eq_bass_boost", savedEqPreset.bassBoostStrength).coerceIn(0, 1000)
        val savedEqLoudness = prefs.getInt("audio_eq_loudness", savedEqPreset.loudnessGainMb).coerceIn(0, 1000)
        val loadedEqState = AudioEqState(
            enabled = savedEqEnabled,
            preset = savedEqPreset,
            bandGainsDb = savedEqBands,
            bassBoostStrength = savedEqBass,
            loudnessGainMb = savedEqLoudness,
        )
        val loadedAiSettings = AiThemeSettings(
            protocol = savedAiProtocol,
            presetId = savedAiPresetId,
            apiUrl = savedAiUrl,
            apiKey = savedAiKey,
            model = savedAiModel,
            autoGenerateOnTrackChange = savedAiAuto,
            preferCachedAiTheme = savedAiPreferCached,
        )
        _state.update {
            it.copy(
                // Always start cold launches with 边缘渐隐 OFF.
                bravaisDisplayMode = BravaisDisplayMode.CLASSIC_RECT,
                bravaisPosterTintEnabled = savedPosterTint,
                bravaisBackdropOpacity = savedBackdropOpacity,
                bravaisTileScale = savedTileScale,
                playbackOrderMode = savedOrderMode,
                appVolume = savedVolume,
                isMuted = savedMuted,
                audioQuality = savedQuality,
                aiThemeSettings = loadedAiSettings,
                aiThemeCacheCount = aiThemeCache?.count() ?: 0,
                visualModsEnabled = savedVisualModsEnabled,
                installedVisualMods = installedMods,
                activeModVisualizerId = if (savedVisualModsEnabled) savedModVizId else null,
                activeModBackgroundId = if (savedVisualModsEnabled) savedModBgId else null,
                foliumModParams = loadedModParams,
                bravaisFiniteWallMode = savedFiniteWall,
                playbackFadeEnabled = savedPlaybackFade,
                shuffleRoundNoRepeat = savedShuffleNoRepeat,
                autoSkipUnplayable = savedAutoSkip,
                playbackSpeed = savedSpeed,
                audioEqState = loadedEqState,
                songNotes = library.getAllSongNotesMap(),
                visualConfig = it.visualConfig.copy(
                    chromeThemeMode = savedChromeTheme,
                    stageFollowsChromeTheme = savedStageFollowsChrome,
                    spatialLayeredStage = savedLayeredStage,
                    zDepthDp = savedStageDepthDp,
                    latentDisplayMode = savedLatentDisplay,
                    nomandEffectMode = savedNomandEffect,
                    nomandOriginalColors = savedNomandOriginalColors,
                    soraBlank = savedSoraBlank,
                    lyricFontStyle = savedLyricFontStyle,
                    animationIntensity = savedAnimationIntensity,
                    showTranslation = savedShowTranslation,
                    showPhonetic = savedShowPhonetic,
                    showHarmonySubtitle = savedShowHarmony,
                    showNowPlayingCard = savedShowNowPlayingCard,
                    filterLyricCredits = savedFilterCredits,
                    useCoverThemeColors = savedUseCoverTheme,
                    randomVisualizerPerSong = savedRandomViz,
                    handwritingEnabled = savedHandwriting,
                    mirrorLayoutEnabled = savedMirrorLayout,
                    pendoloHubView = savedPendoloHub,
                    filmPostProcessEnabled = savedFilmPost,
                    metaphorNegative = savedMetaphorNeg,
                    metaphorFlipPaperInk = savedMetaphorFlip,
                    metaphorTransitionsEnabled = savedMetaphorTransitions,
                    machiScene = savedMachiScene,
                    machiTimeOfDay = savedMachiTime,
                    machiWeather = savedMachiWeather,
                    machiMotionEnabled = savedMachiMotion,
                    nebbiaScene = savedNebbiaScene,
                    nebbiaAppear = savedNebbiaAppear,
                    nebbiaFade = savedNebbiaFade,
                    tuneScene = savedTuneScene,
                    tuneCharacter = savedTuneCharacter,
                    tiltColorPreset = savedTiltColor,
                    hanabiColorPreset = savedHanabiColor,
                    lumiereTrailsEnabled = savedLumiereTrails,
                    lumiereColorMix = savedLumiereColorMix,
                    cappellaAvatarSource = savedCappellaAvatar,
                    cappellaShowEmoji = savedCappellaEmoji,
                    temperaColorMode = savedTemperaColor,
                    temperaWholeLine = savedTemperaWholeLine,
                    fumeTrackingMode = savedFumeTracking,
                    fumeShowPrintMarks = savedFumePrintMarks,
                    claddaghShowAxisLine = savedCladdaghAxis,
                    classicWordRotation = savedClassicRotation,
                    partitaShowGuideLines = savedPartitaGuides,
                    sonnetShowGuide = savedSonnetGuide,
                    monetPortraitStyle = savedMonetPortraitStyle,
                    monetShowPortrait = savedMonetShowPortrait,
                    monetAudioVis = savedMonetAudioVis,
                    monetDescriptionMode = savedMonetDescMode,
                    showSongNoteOnMonet = savedShowNoteOnMonet,
                ),
                stageState = it.stageState.copy(
                    baseUrl = stageUrl,
                    token = stageToken,
                    remoteProvider = stageProvider,
                ),
                subsonicConfig = it.subsonicConfig.copy(serverUrl = subUrl, username = subUser, password = subPass),
            )
        }
    }

    private fun startFrameTicker() {
        tickerScope.launch {
            var lastWall = System.currentTimeMillis()
            var emittedPausedForTrack: String? = null
            var lastReportedLineIdx = -999
            var lastQueueAutoSaveWall = System.currentTimeMillis()

            while (isActive) {
                val now = System.currentTimeMillis()
                val dtMs = (now - lastWall).coerceIn(0L, 120L)
                lastWall = now

                val s = _state.value
                val track = s.currentTrack
                val dur = s.durationMs.coerceAtLeast(1000L)

                if (!s.isPlaying) {
                    val pausedKey = "${track?.id}|$dur|${_telemetry.value.positionMs}|${s.parsedLyrics.size}|${s.visualConfig.lyricOffsetMs}"
                    if (emittedPausedForTrack != pausedKey) {
                        emittedPausedForTrack = pausedKey
                        val curPos = _telemetry.value.positionMs.coerceIn(0L, dur)
                        val leadMs = if (curPos > 0L || s.isPlaying) {
                            com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder.defaultXrAudioVisualLeadMs(s.isExternalStageDriven)
                        } else {
                            0L
                        }
                        val adjustedPos = (curPos + leadMs - s.visualConfig.lyricOffsetMs).coerceAtLeast(0L)
                        val activeLyric = LyricParser.resolveActiveState(s.parsedLyrics, adjustedPos)
                        val idleFft = AudioFftSnapshot(sourceLabel = "已暂停")
                        _telemetry.value = PlaybackTelemetry(
                            positionMs = curPos,
                            durationMs = dur,
                            beatEnergy = 0f,
                            spectrum = List(16) { 0.06f },
                            audioFft = idleFft,
                            activeLyric = activeLyric,
                        )
                        if (activeLyric.activeLineIndex != lastReportedLineIdx) {
                            lastReportedLineIdx = activeLyric.activeLineIndex
                            _state.update { cur ->
                                if (cur.activeLyric.activeLineIndex == activeLyric.activeLineIndex) cur
                                else cur.copy(activeLyric = activeLyric)
                            }
                        }
                    }
                    delay(220L)
                    continue
                }

                emittedPausedForTrack = null
                val pos = when {
                    s.isExternalStageDriven -> {
                        (externalClockAnchorPosMs + (now - externalClockAnchorWallMs)).coerceIn(0L, dur)
                    }
                    usingPreparedMediaPlayer && mediaPlayer != null -> {
                        runCatching {
                            mediaPlayer!!.currentPosition.toLong().coerceIn(0L, dur)
                        }.getOrDefault(_telemetry.value.positionMs)
                    }
                    track != null &&
                        track.sourceType == MusicSourceType.DEMO_SHOWCASE &&
                        track.audioPath == null &&
                        !s.isAudioBuffering -> {
                        val next = synthFallbackClockMs + dtMs
                        if (next >= dur) 0L else next
                    }
                    else -> _telemetry.value.positionMs
                }
                if (
                    !usingPreparedMediaPlayer &&
                    !s.isExternalStageDriven &&
                    track != null &&
                    track.sourceType == MusicSourceType.DEMO_SHOWCASE &&
                    track.audioPath == null
                ) {
                    synthFallbackClockMs = pos
                }

                // Periodically persist playback position every 12s during active playback
                if (now - lastQueueAutoSaveWall >= 12_000L && track != null) {
                    lastQueueAutoSaveWall = now
                    libraryPersistence?.saveQueueSession(activeQueue, track, pos)
                }

                val hasActiveVisualizer = s.surfaceMode == StudioSurfaceMode.ORIGINAL_PLAYER_STAGE ||
                    LaunchModeBus.isCompanionMounted.value
                val fftSnap: AudioFftSnapshot
                val activeEnergy: Float
                val spectrum: List<Float>
                if (hasActiveVisualizer) {
                    val bpm = track?.bpm ?: 96
                    fftSnap = fftAnalyzer?.sampleFrame(true, pos, bpm) ?: AudioFftSnapshot()
                    activeEnergy = (fftSnap.audioPower255 / 255f).coerceIn(0f, 1f)
                    spectrum = fftSnap.spectrum64.chunked(4) { chunk ->
                        (chunk.average() / 255.0).toFloat().coerceIn(0.04f, 1f)
                    }
                } else {
                    fftSnap = AudioFftSnapshot(sourceLabel = "壁纸省电")
                    activeEnergy = 0f
                    spectrum = _telemetry.value.spectrum
                }

                val leadMs = if (pos > 0L || s.isPlaying) {
                    com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder.defaultXrAudioVisualLeadMs(s.isExternalStageDriven)
                } else {
                    0L
                }
                val adjustedPos = (pos + leadMs - s.visualConfig.lyricOffsetMs).coerceAtLeast(0L)
                val activeLyric = LyricParser.resolveActiveState(s.parsedLyrics, adjustedPos)

                _telemetry.value = PlaybackTelemetry(
                    positionMs = pos,
                    durationMs = dur,
                    beatEnergy = activeEnergy,
                    spectrum = spectrum,
                    audioFft = fftSnap,
                    activeLyric = activeLyric,
                )

                if (activeLyric.activeLineIndex != lastReportedLineIdx) {
                    lastReportedLineIdx = activeLyric.activeLineIndex
                    _state.update { cur ->
                        if (cur.activeLyric.activeLineIndex == activeLyric.activeLineIndex) cur
                        else cur.copy(activeLyric = activeLyric)
                    }
                }

                delay(if (hasActiveVisualizer) 28L else 220L)
            }
        }
    }

    fun setSurfaceMode(mode: StudioSurfaceMode) {
        _state.update { it.copy(surfaceMode = mode) }
    }

    internal fun showTransientBanner(message: String, durationMs: Long = 3200L) {
        bannerAutoClearJob?.cancel()
        _state.update { it.copy(statusBanner = message) }
        bannerAutoClearJob = scope.launch {
            delay(durationMs)
            _state.update { cur ->
                if (cur.statusBanner == message) cur.copy(statusBanner = null) else cur
            }
        }
    }

    // --- Source & Plugin Registry Management (Desktop Folia v0.8.4 parity) ---

    fun setSourceRunState(source: MusicSourceType, runState: SourceRunState) {
        val registry = sourceRegistry ?: return
        registry.setRunState(source, runState)
        syncRegistryStateToUi()
        showTransientBanner("${source.displayName}：${runState.shortLabel}")
    }

    fun setCommunityModsEnabled(enabled: Boolean) {
        val registry = sourceRegistry ?: return
        registry.setCommunityModsEnabled(enabled)
        syncRegistryStateToUi()
        showTransientBanner(if (enabled) "社区音源模组：已启用" else "社区音源模组：已停用")
    }

    fun setAnonymousLyricFallbackEnabled(enabled: Boolean) {
        val registry = sourceRegistry ?: return
        registry.setAnonymousLyricFallbackEnabled(enabled)
        syncRegistryStateToUi()
        showTransientBanner(if (enabled) "匿名歌词保底 (AMLLDB)：已开启" else "匿名歌词保底：已关闭")
    }

    fun installNetEasePlugin() {
        val registry = sourceRegistry ?: return
        registry.installNetEasePlugin()
        syncRegistryStateToUi()
        showTransientBanner("已挂载并启用社区模组 folium-netease（网易云音乐）")
    }

    fun uninstallNetEasePlugin() {
        val ctx = appContext
        val registry = sourceRegistry ?: return
        registry.uninstallNetEasePlugin()
        if (ctx != null) {
            val clearedAcc = netEaseClient.logout(ctx)
            neteaseTracks = emptyList()
            _state.update { it.copy(neteaseAccount = clearedAcc) }
        }
        libraryPersistence?.clearSourceData(MusicSourceType.NETEASE_CLOUD)
        syncLibraryStateToUi()
        syncRegistryStateToUi()
        showTransientBanner("已卸载 folium-netease 模组并清除关联登录凭证")
    }

    fun clearSourceData(source: MusicSourceType) {
        val ctx = appContext
        when (source) {
            MusicSourceType.QQ_MUSIC -> {
                if (ctx != null) {
                    val acc = qqClient.logout(ctx)
                    _state.update { it.copy(qqAccount = acc) }
                }
                qqTracks = emptyList()
            }
            MusicSourceType.KUGOU_MUSIC -> {
                if (ctx != null) {
                    val acc = kugouClient.logout(ctx)
                    _state.update { it.copy(kugouAccount = acc) }
                }
                kugouTracks = emptyList()
            }
            MusicSourceType.NETEASE_CLOUD -> {
                if (ctx != null) {
                    val acc = netEaseClient.logout(ctx)
                    _state.update { it.copy(neteaseAccount = acc) }
                }
                neteaseTracks = emptyList()
            }
            else -> Unit
        }
        libraryPersistence?.clearSourceData(source)
        syncLibraryStateToUi()
        showTransientBanner("已清除「${source.displayName}」登录凭证与浏览历史（队列与红心收藏保留）")
        if (_state.value.currentSource == source) {
            refreshExploreWall()
        }
    }

    fun importLocalSourcePlugins() {
        val ctx = appContext ?: return
        val registry = sourceRegistry ?: return
        scope.launch {
            val count = withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                val dlBase = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val folders = listOfNotNull(
                    File(dlBase, "FoliaSpace/plugins"),
                    ctx.getExternalFilesDir("plugins"),
                )
                folders.sumOf { registry.scanExternalPluginFolder(it) }
            }
            syncRegistryStateToUi()
            showTransientBanner(
                if (count > 0) "已导入 $count 个音源模组清单"
                else "未在 Download/FoliaSpace/plugins 发现新的 .json 模组清单",
            )
        }
    }

    // --- Volume, Mute, Audio Quality, Sleep Timer & Visual Preferences ---

    private fun applyVolumeToMediaPlayer() {
        val s = _state.value
        val vol = if (s.isMuted) 0f else s.appVolume.coerceIn(0f, 1f)
        mediaPlayer?.let { mp ->
            runCatching { mp.setVolume(vol, vol) }
        }
    }

    fun setAppVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val unmute = if (clamped > 0.01f && _state.value.isMuted) false else _state.value.isMuted
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putFloat("app_volume", clamped)
            ?.putBoolean("app_muted", unmute)
            ?.apply()
        _state.update { it.copy(appVolume = clamped, isMuted = unmute) }
        applyVolumeToMediaPlayer()
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("app_muted", nextMuted)
            ?.apply()
        _state.update { it.copy(isMuted = nextMuted) }
        applyVolumeToMediaPlayer()
        showTransientBanner(if (nextMuted) "已静音" else "已恢复音量 ${(state.value.appVolume * 100).roundToInt()}%")
    }

    fun setAudioQuality(quality: OnlineAudioQuality) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("online_audio_quality", quality.id)
            ?.apply()
        _state.update { it.copy(audioQuality = quality) }
        showTransientBanner("在线默认音质：${quality.displayName}")
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingMin = null) }
            showTransientBanner("睡眠定时：已关闭")
            return
        }
        _state.update { it.copy(sleepTimerRemainingMin = minutes) }
        showTransientBanner("睡眠定时：将在 $minutes 分钟后自动暂停播放")
        sleepTimerJob = scope.launch {
            var remaining = minutes
            while (remaining > 0 && isActive) {
                delay(60_000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingMin = if (remaining > 0) remaining else null) }
            }
            if (isActive && _state.value.isPlaying) {
                togglePlayPause()
                showTransientBanner("睡眠定时已到点，已自动暂停播放")
            }
        }
    }

    fun setUseCoverThemeColors(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("use_cover_theme_colors", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(useCoverThemeColors = enabled)) }
        showTransientBanner(if (enabled) "歌词配色：自动跟随专辑封面" else "歌词配色：使用固定色调预设")
    }

    fun setRandomVisualizerPerSong(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("random_visualizer_per_song", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(randomVisualizerPerSong = enabled)) }
        showTransientBanner(if (enabled) "切歌随机词效：已开启" else "切歌随机词效：已关闭")
    }

    // --- Favorites (红心收藏) & Multi-Playlist Pinning ---

    fun toggleLikeCurrentTrack() {
        val cur = _state.value.currentTrack ?: return
        toggleLikeTrack(cur)
    }

    fun toggleLikeTrack(track: TrackItem) {
        val library = libraryPersistence ?: return
        val nowLiked = library.toggleLike(track)
        syncLibraryStateToUi()
        showTransientBanner(
            if (nowLiked) "♥ 已收藏「${track.title}」"
            else "已取消收藏「${track.title}」",
        )
        if (_state.value.exploreCategory == ExploreCategory.LIKED) {
            loadExploreWall(_state.value.currentSource, ExploreCategory.LIKED)
        }
    }

    fun pinTileToDesk(tile: PlaylistTile?) {
        if (tile == null) return
        val library = libraryPersistence ?: return
        val enrichedTile = if (tile.preloadedTracks.isEmpty() && _state.value.expandedTile?.id == tile.id) {
            tile.copy(preloadedTracks = _state.value.expandedTileTracks)
        } else {
            tile
        }
        val nowPinned = library.togglePinTile(enrichedTile)
        syncLibraryStateToUi()
        showTransientBanner(
            if (nowPinned) "★ 已钉在「已钉歌单」：${tile.title}"
            else "已取消钉选：${tile.title}",
        )
        if (_state.value.exploreCategory == ExploreCategory.PINNED) {
            loadExploreWall(_state.value.currentSource, ExploreCategory.PINNED)
        }
    }

    // --- Wall & Stage Display Controls ---

    fun onAudioVisualizerPermissionGranted() {
        val mp = mediaPlayer
        if (usingPreparedMediaPlayer && mp != null) {
            fftAnalyzer?.attachVisualizer(mp)
        }
    }

    fun setBravaisDisplayMode(mode: BravaisDisplayMode) {
        // Session-only toggle: cold starts always default to 边缘渐隐 OFF (CLASSIC_RECT).
        _state.update { it.copy(bravaisDisplayMode = mode) }
        val msg = if (mode == BravaisDisplayMode.FEATHERED_BORDERLESS) "边缘渐隐：已开启" else "边缘渐隐：已关闭"
        showTransientBanner(msg)
    }

    fun toggleBravaisDisplayMode() {
        val next = if (_state.value.bravaisDisplayMode == BravaisDisplayMode.FEATHERED_BORDERLESS) {
            BravaisDisplayMode.CLASSIC_RECT
        } else {
            BravaisDisplayMode.FEATHERED_BORDERLESS
        }
        setBravaisDisplayMode(next)
    }

    fun setBravaisPosterTintEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("bravais_poster_tint_enabled", enabled)
            ?.apply()
        _state.update { it.copy(bravaisPosterTintEnabled = enabled) }
        showTransientBanner(if (enabled) "海报聚焦叠色：已开启" else "海报聚焦叠色：已关闭")
    }

    fun toggleBravaisPosterTint() {
        setBravaisPosterTintEnabled(!_state.value.bravaisPosterTintEnabled)
    }

    fun setBravaisBackdropOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putFloat("bravais_backdrop_opacity", clamped)
            ?.apply()
        _state.update { it.copy(bravaisBackdropOpacity = clamped) }
    }

    fun setBravaisTileScale(scale: Float) {
        val clamped = scale.coerceIn(MIN_BRAVAIS_TILE_SCALE, MAX_BRAVAIS_TILE_SCALE)
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putFloat("bravais_tile_scale_v2", clamped)
            ?.apply()
        _state.update { it.copy(bravaisTileScale = clamped) }
    }

    fun setSpatialLayeredStage(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("spatial_layered_stage", enabled)
            ?.apply()
        _state.update {
            it.copy(visualConfig = it.visualConfig.copy(spatialLayeredStage = enabled))
        }
    }

    fun toggleSpatialLayeredStage() {
        setSpatialLayeredStage(!_state.value.visualConfig.spatialLayeredStage)
    }

    fun setSpatialStageZDepthDp(depthDp: Float) {
        val clamped = depthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP)
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putFloat("spatial_stage_z_depth_v2_dp", clamped)
            ?.apply()
        _state.update {
            it.copy(visualConfig = it.visualConfig.copy(zDepthDp = clamped))
        }
    }

    fun setLatentDisplayMode(mode: LatentDisplayMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("latent_display_mode", mode.id)
            ?.apply()
        _state.update {
            it.copy(
                visualConfig = it.visualConfig.copy(
                    backgroundMode = FoliaBackgroundMode.LATENT,
                    latentDisplayMode = mode,
                ),
            )
        }
        showTransientBanner("隐现图层：${mode.displayName}")
    }

    fun setNomandEffectMode(mode: NomandEffectMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("nomand_effect_mode", mode.id)
            ?.apply()
        _state.update {
            it.copy(
                visualConfig = it.visualConfig.copy(
                    backgroundMode = FoliaBackgroundMode.NOMAND,
                    nomandEffectMode = mode,
                ),
            )
        }
        showTransientBanner("漫游特效：${mode.displayName}")
    }

    fun selectCompanionVisualizerMode(modeId: String) {
        val cleaned = modeId.trim().lowercase()
        if (FoliaVisualizerMode.entries.none { it.id == cleaned }) return
        LaunchModeBus.setCompanionMode(cleaned)
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("companion_mode_id", cleaned)
            ?.remove("active_mod_visualizer_id")
            ?.apply()
        if (_state.value.activeModVisualizerId != null) {
            _state.update { it.copy(activeModVisualizerId = null) }
        }
    }

    fun cyclePlaybackOrderMode() {
        val next = _state.value.playbackOrderMode.next()
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("playback_order_mode", next.name)
            ?.apply()
        _state.update { it.copy(playbackOrderMode = next) }
        showTransientBanner("播放顺序：${next.displayName}")
    }

    // --- Queue Management ---

    private fun syncActiveQueue(tracks: List<TrackItem>) {
        activeQueue = tracks
        _state.update { it.copy(queueTracks = tracks) }
        scheduleSaveQueueSession()
    }

    private fun recordTrackOriginTile(tracks: List<TrackItem>, originTile: PlaylistTile?): PlaylistTile? {
        if (originTile == null) return null
        val enrichedOrigin = if (originTile.preloadedTracks.isEmpty() && tracks.isNotEmpty()) {
            originTile.copy(preloadedTracks = tracks)
        } else {
            originTile
        }
        tracks.forEach { track ->
            trackOriginTiles[track.id] = enrichedOrigin
        }
        return enrichedOrigin
    }

    private fun resolveTrackOriginForQueueNavigation(track: TrackItem): PlaylistTile? {
        trackOriginTiles[track.id]?.let { return it }
        val cur = _state.value
        val expanded = cur.expandedTile ?: return null
        val expandedTracks = cur.expandedTileTracks.ifEmpty { expanded.preloadedTracks }
        if (expandedTracks.any { it.id == track.id }) {
            return recordTrackOriginTile(expandedTracks, expanded)
        }
        return null
    }

    fun appendTracksToQueue(tracks: List<TrackItem>, label: String, originTile: PlaylistTile? = null) {
        if (tracks.isEmpty()) return
        recordTrackOriginTile(tracks, originTile)
        val currentIds = activeQueue.mapTo(mutableSetOf()) { it.id }
        val toAdd = tracks.filter { currentIds.add(it.id) }
        val merged = activeQueue + toAdd
        syncActiveQueue(merged)
        showTransientBanner(
            if (toAdd.isNotEmpty()) {
                "已将「$label」${toAdd.size} 首加入播放队列（共 ${merged.size} 首）"
            } else {
                "「$label」曲目已在队列中（共 ${merged.size} 首）"
            },
        )
    }

    fun insertNextInQueue(track: TrackItem) {
        val curId = _state.value.currentTrack?.id
        val withoutTarget = activeQueue.filterNot { it.id == track.id }.toMutableList()
        val curIdx = if (curId != null) withoutTarget.indexOfFirst { it.id == curId } else -1
        val insertIdx = if (curIdx >= 0) (curIdx + 1).coerceAtMost(withoutTarget.size) else 0
        withoutTarget.add(insertIdx, track)
        syncActiveQueue(withoutTarget)
        showTransientBanner("已设为下一首播放：${track.title}")
    }

    fun clearQueue() {
        syncActiveQueue(emptyList())
        showTransientBanner("已清空播放队列")
    }

    fun removeFromQueue(trackId: String) {
        val updated = activeQueue.filterNot { it.id == trackId }
        syncActiveQueue(updated)
    }

    fun playFromQueue(track: TrackItem, morphToStage: Boolean = false) {
        val originTile = resolveTrackOriginForQueueNavigation(track)
        playTrack(track, autoStart = true, morphToStage = morphToStage, originTile = originTile)
    }

    // --- Per-Track Lyric Offset ---

    fun adjustLyricOffset(deltaMs: Long) {
        val next = (_state.value.visualConfig.lyricOffsetMs + deltaMs).coerceIn(-15_000L, 15_000L)
        val curTrackId = _state.value.currentTrack?.id.orEmpty()
        if (curTrackId.isNotBlank()) {
            libraryPersistence?.setTrackLyricOffsetMs(curTrackId, next)
        }
        _state.update {
            it.copy(
                visualConfig = it.visualConfig.copy(lyricOffsetMs = next),
            )
        }
        showTransientBanner("本曲歌词时间轴偏移：${formatLyricOffset(next)}")
        bumpClockSyncEpoch()
    }

    fun resetLyricOffset() {
        val curTrackId = _state.value.currentTrack?.id.orEmpty()
        if (curTrackId.isNotBlank()) {
            libraryPersistence?.setTrackLyricOffsetMs(curTrackId, 0L)
        }
        _state.update {
            it.copy(
                visualConfig = it.visualConfig.copy(lyricOffsetMs = 0L),
            )
        }
        showTransientBanner("本曲歌词时间轴已归零")
        bumpClockSyncEpoch()
    }

    private fun formatLyricOffset(ms: Long): String {
        val sec = ms / 1000.0
        return if (ms > 0) "+%.1fs".format(sec) else "%.1fs".format(sec)
    }

    // --- Explore Wall & Source Routing ---

    fun selectExploreCategory(category: ExploreCategory) {
        val src = _state.value.currentSource
        _state.update { it.copy(exploreCategory = category, expandedTile = null, expandedTileTracks = emptyList()) }
        loadExploreWall(src, category)
    }

    fun refreshExploreWall() {
        val s = _state.value
        loadExploreWall(s.currentSource, s.exploreCategory)
    }

    fun selectSource(source: MusicSourceType) {
        val list = when (source) {
            MusicSourceType.NETEASE_CLOUD -> neteaseTracks
            MusicSourceType.QQ_MUSIC -> qqTracks
            MusicSourceType.KUGOU_MUSIC -> kugouTracks
            MusicSourceType.DEMO_SHOWCASE -> demoTracks
            MusicSourceType.PC_FOLIA_STAGE -> remoteSearchTracks
            MusicSourceType.NAVIDROME_SUBSONIC -> subsonicTracks
            MusicSourceType.LOCAL_DEVICE -> localTracks
        }
        val resetCat = if (_state.value.exploreCategory in listOf(ExploreCategory.LIKED, ExploreCategory.PINNED, ExploreCategory.RECENT)) {
            ExploreCategory.RECOMMEND
        } else {
            _state.value.exploreCategory
        }
        _state.update {
            it.copy(
                currentSource = source,
                exploreCategory = resetCat,
                exploreTiles = emptyList(),
                isLoadingExplore = true,
                tracks = list,
                searchQuery = "",
                searchResults = emptyList(),
                expandedTile = null,
                expandedTileTracks = emptyList(),
                statusBanner = clearIfEmptySourceBanner(it.statusBanner),
            )
        }
        if (source == MusicSourceType.LOCAL_DEVICE && localTracks.isEmpty()) {
            refreshLocalMusic(silent = false)
        }
        loadExploreWall(source, resetCat)
    }

    private fun clearIfEmptySourceBanner(current: String?): String? =
        if (current != null && (current in EMPTY_SOURCE_BANNERS || current.contains("已展示本地精选"))) {
            null
        } else {
            current
        }

    private fun resolveEmptyWallMessage(
        ctx: Context,
        source: MusicSourceType,
        category: ExploreCategory,
    ): String = when (category) {
        ExploreCategory.LIKED -> EMPTY_BANNER_LIKED
        ExploreCategory.PINNED -> EMPTY_BANNER_PINNED
        ExploreCategory.RECENT -> EMPTY_BANNER_RECENT
        else -> when (source) {
            MusicSourceType.LOCAL_DEVICE -> EMPTY_BANNER_LOCAL
            MusicSourceType.PC_FOLIA_STAGE -> {
                val st = _state.value.stageState
                if (!st.connected && !st.wsConnected) EMPTY_BANNER_PC_DISCONNECTED
                else EMPTY_BANNER_PC_EMPTY
            }
            MusicSourceType.NAVIDROME_SUBSONIC -> {
                if (_state.value.subsonicConfig.serverUrl.isBlank()) EMPTY_BANNER_SUBSONIC_UNCONFIGURED
                else EMPTY_BANNER_SUBSONIC_EMPTY
            }
            MusicSourceType.NETEASE_CLOUD -> when {
                sourceRegistry?.getRunState(MusicSourceType.NETEASE_CLOUD) != SourceRunState.ENABLED ->
                    EMPTY_BANNER_NETEASE_DISABLED
                category == ExploreCategory.MY_PLAYLISTS && !netEaseClient.hasSavedCookie(ctx) ->
                    EMPTY_BANNER_LOGIN_REQUIRED
                else -> EMPTY_BANNER_NO_PLAYLISTS
            }
            MusicSourceType.QQ_MUSIC -> {
                if (category == ExploreCategory.MY_PLAYLISTS && !qqClient.hasSavedCookie(ctx)) {
                    EMPTY_BANNER_LOGIN_REQUIRED
                } else {
                    EMPTY_BANNER_NO_PLAYLISTS
                }
            }
            MusicSourceType.KUGOU_MUSIC -> EMPTY_BANNER_NO_PLAYLISTS
            MusicSourceType.DEMO_SHOWCASE -> EMPTY_BANNER_NO_PLAYLISTS
        }
    }

    private fun buildFallbackTilesFromTracks(
        source: MusicSourceType,
        tracks: List<TrackItem>,
        customTitle: String? = null,
        customSubtitle: String? = null,
    ): List<PlaylistTile> {
        val palette = listOf(0xFF70D6FFL, 0xFFFF9EC4L, 0xFFFFBA6BL, 0xFF5EEAD4L, 0xFFF5B841L, 0xFF818CF8L)
        if (tracks.isEmpty()) return emptyList()
        if (tracks.size == 1) {
            val t = tracks.first()
            return listOf(
                PlaylistTile(
                    id = "${source.name}_track_${t.id}",
                    sourceType = source,
                    title = t.title,
                    subtitle = "${t.artist} · ${t.providerLabel}",
                    coverUrl = t.coverUrl,
                    trackCount = 1,
                    accentColorHex = palette[source.ordinal % palette.size],
                    isFeaturedFrontLayer = true,
                    preloadedTracks = listOf(t),
                ),
            )
        }
        val mainTile = PlaylistTile(
            id = "${source.name}_${customTitle ?: "all"}",
            sourceType = source,
            title = customTitle ?: source.displayName,
            subtitle = customSubtitle ?: "${tracks.size} 首曲目",
            coverUrl = tracks.firstOrNull()?.coverUrl,
            trackCount = tracks.size,
            accentColorHex = palette[source.ordinal % palette.size],
            isFeaturedFrontLayer = true,
            preloadedTracks = tracks,
        )
        val singles = tracks.take(15).mapIndexed { idx, t ->
            PlaylistTile(
                id = "${source.name}_track_${t.id}",
                sourceType = source,
                title = t.title,
                subtitle = "${t.artist} · ${t.providerLabel}",
                coverUrl = t.coverUrl,
                trackCount = 1,
                accentColorHex = palette[(idx + 1) % palette.size],
                isFeaturedFrontLayer = idx < 3,
                preloadedTracks = listOf(t),
            )
        }
        return listOf(mainTile) + singles
    }

    fun loadExploreWall(source: MusicSourceType, category: ExploreCategory) {
        val ctx = appContext ?: return
        exploreLoadJob?.cancel()
        exploreLoadJob = scope.launch {
            _state.update { it.copy(isLoadingExplore = true) }

            // Cross-source local library categories work immediately regardless of selected source!
            when (category) {
                ExploreCategory.LIKED -> {
                    val liked = libraryPersistence?.getLikedTracks().orEmpty()
                    val customTiles = libraryPersistence?.getCustomPlaylists().orEmpty().map { it.toPlaylistTile() }
                    val tiles = customTiles + buildFallbackTilesFromTracks(
                        source = source,
                        tracks = liked,
                        customTitle = "♥ 我喜欢的音乐",
                        customSubtitle = "${liked.size} 首跨源收藏",
                    )
                    _state.update {
                        it.copy(
                            exploreTiles = tiles,
                            tracks = liked,
                            isLoadingExplore = false,
                            statusBanner = if (tiles.isEmpty()) EMPTY_BANNER_LIKED else clearIfEmptySourceBanner(it.statusBanner),
                        )
                    }
                    return@launch
                }
                ExploreCategory.PINNED -> {
                    val customTiles = libraryPersistence?.getCustomPlaylists().orEmpty().map { it.toPlaylistTile() }
                    val pinned = customTiles + libraryPersistence?.getPinnedTiles().orEmpty()
                    _state.update {
                        it.copy(
                            exploreTiles = pinned,
                            isLoadingExplore = false,
                            statusBanner = if (pinned.isEmpty()) EMPTY_BANNER_PINNED else clearIfEmptySourceBanner(it.statusBanner),
                        )
                    }
                    return@launch
                }
                ExploreCategory.RECENT -> {
                    val recent = libraryPersistence?.getRecentTracks().orEmpty()
                    val tiles = buildFallbackTilesFromTracks(
                        source = source,
                        tracks = recent,
                        customTitle = "最近播放足迹",
                        customSubtitle = "${recent.size} 首播放记录",
                    )
                    _state.update {
                        it.copy(
                            exploreTiles = tiles,
                            tracks = recent,
                            isLoadingExplore = false,
                            statusBanner = if (tiles.isEmpty()) EMPTY_BANNER_RECENT else clearIfEmptySourceBanner(it.statusBanner),
                        )
                    }
                    return@launch
                }
                else -> Unit
            }

            val loadedTiles: List<PlaylistTile> = when (source) {
                MusicSourceType.QQ_MUSIC -> {
                    when (category) {
                        ExploreCategory.TOPLIST -> qqClient.fetchToplistTiles(ctx, limit = 18).getOrElse { emptyList() }
                        ExploreCategory.MY_PLAYLISTS -> {
                            if (!qqClient.hasSavedCookie(ctx)) emptyList()
                            else qqClient.fetchUserPlaylistTiles(ctx).getOrElse { emptyList() }
                        }
                        else -> qqClient.fetchExploreTiles(ctx, limit = 24).getOrElse {
                            Log.w(TAG, "QQ explore failed: ${it.message}")
                            emptyList()
                        }
                    }
                }
                MusicSourceType.KUGOU_MUSIC -> {
                    kugouClient.fetchExploreTiles(ctx, category).getOrElse {
                        Log.w(TAG, "KuGou explore failed: ${it.message}")
                        emptyList()
                    }
                }
                MusicSourceType.NETEASE_CLOUD -> {
                    if (sourceRegistry?.getRunState(MusicSourceType.NETEASE_CLOUD) != SourceRunState.ENABLED) {
                        emptyList()
                    } else {
                        when (category) {
                            ExploreCategory.RECOMMEND -> netEaseClient.fetchRecommendTiles(ctx, limit = 24).getOrElse {
                                Log.w(TAG, "NetEase recommend failed: ${it.message}")
                                emptyList()
                            }
                            ExploreCategory.TOPLIST -> netEaseClient.fetchToplistTiles(ctx, limit = 18).getOrElse { emptyList() }
                            ExploreCategory.MY_PLAYLISTS -> {
                                if (!netEaseClient.hasSavedCookie(ctx)) emptyList()
                                else netEaseClient.fetchUserPlaylistTiles(ctx).getOrElse { emptyList() }
                            }
                            ExploreCategory.DAILY_30 -> {
                                val songs = netEaseClient.fetchDailySongs(ctx).getOrElse { emptyList() }
                                neteaseTracks = songs
                                buildFallbackTilesFromTracks(source, songs, customTitle = "每日推荐")
                            }
                            ExploreCategory.PERSONAL_FM -> {
                                val songs = netEaseClient.fetchPersonalFm(ctx).getOrElse { emptyList() }
                                neteaseTracks = songs
                                buildFallbackTilesFromTracks(source, songs, customTitle = "私人漫游")
                            }
                            else -> emptyList()
                        }
                    }
                }
                MusicSourceType.DEMO_SHOWCASE -> buildFallbackTilesFromTracks(source, demoTracks)
                MusicSourceType.LOCAL_DEVICE -> buildFallbackTilesFromTracks(source, localTracks)
                MusicSourceType.NAVIDROME_SUBSONIC -> buildFallbackTilesFromTracks(source, subsonicTracks)
                MusicSourceType.PC_FOLIA_STAGE -> buildFallbackTilesFromTracks(source, remoteSearchTracks)
            }

            val customForMy = if (category == ExploreCategory.MY_PLAYLISTS) {
                libraryPersistence?.getCustomPlaylists().orEmpty().map { it.toPlaylistTile() }
            } else {
                emptyList()
            }
            val finalTiles = customForMy + loadedTiles
            Log.i(TAG, "Explore loaded: source=$source category=$category count=${finalTiles.size} (live=${loadedTiles.isNotEmpty()})")
            _state.update { s ->
                if (s.currentSource == source && s.exploreCategory == category) {
                    s.copy(
                        exploreTiles = finalTiles,
                        isLoadingExplore = false,
                        statusBanner = if (finalTiles.isEmpty()) {
                            resolveEmptyWallMessage(ctx, source, category)
                        } else {
                            clearIfEmptySourceBanner(s.statusBanner)
                        },
                    )
                } else {
                    s.copy(isLoadingExplore = false)
                }
            }
        }
    }

    fun openPlaylistTile(tile: PlaylistTile) {
        val ctx = appContext ?: return
        expandedTileJob?.cancel()
        if (tile.preloadedTracks.size == 1) {
            playTrack(tile.preloadedTracks.first(), autoStart = true, morphToStage = true)
            return
        }
        _state.update {
            it.copy(
                expandedTile = tile,
                expandedTileTracks = tile.preloadedTracks,
                isLoadingExpandedTile = tile.preloadedTracks.isEmpty(),
            )
        }
        if (tile.preloadedTracks.isNotEmpty()) {
            syncActiveQueue(tile.preloadedTracks)
            return
        }
        expandedTileJob = scope.launch {
            val tracksRes = when (tile.sourceType) {
                MusicSourceType.QQ_MUSIC -> qqClient.fetchPlaylistTracks(ctx, tile.id)
                MusicSourceType.KUGOU_MUSIC -> kugouClient.openPlaylistTracks(ctx, tile)
                MusicSourceType.NETEASE_CLOUD -> netEaseClient.fetchPlaylistTracks(ctx, tile.id)
                else -> Result.success(emptyList())
            }
            val list = tracksRes.getOrElse {
                Log.w(TAG, "Failed to open playlist ${tile.id}: ${it.message}")
                emptyList()
            }
            if (tile.sourceType == MusicSourceType.KUGOU_MUSIC && list.isNotEmpty()) {
                kugouTracks = list
            }
            syncActiveQueue(list)
            _state.update { s ->
                if (s.expandedTile?.id == tile.id) {
                    s.copy(
                        expandedTile = s.expandedTile?.copy(preloadedTracks = list),
                        expandedTileTracks = list,
                        isLoadingExpandedTile = false,
                        tracks = if (list.isNotEmpty()) list else s.tracks,
                    )
                } else {
                    s
                }
            }
        }
    }

    fun closeExpandedTile() {
        expandedTileJob?.cancel()
        _state.update { it.copy(expandedTile = null, expandedTileTracks = emptyList(), isLoadingExpandedTile = false) }
    }

    fun playTrackInCollection(track: TrackItem) {
        val cur = _state.value
        val originTile = cur.expandedTile
        val list = cur.expandedTileTracks.ifEmpty {
            originTile?.preloadedTracks.orEmpty()
        }
        val resolvedOrigin = recordTrackOriginTile(list, originTile)
            ?: originTile?.also { trackOriginTiles[track.id] = it }
        if (list.isNotEmpty()) {
            syncActiveQueue(list)
        }
        playTrack(track, autoStart = true, morphToStage = true, originTile = resolvedOrigin)
    }

    fun playAllFromExpandedTile(morphToStage: Boolean = false) {
        val cur = _state.value
        val originTile = cur.expandedTile
        val list = cur.expandedTileTracks.ifEmpty {
            originTile?.preloadedTracks.orEmpty()
        }
        if (list.isEmpty()) return
        val resolvedOrigin = recordTrackOriginTile(list, originTile)
        syncActiveQueue(list)
        playTrack(list.first(), autoStart = true, morphToStage = morphToStage, originTile = resolvedOrigin)
    }

    fun shufflePlayFromExpandedTile(morphToStage: Boolean = false) {
        val cur = _state.value
        val originTile = cur.expandedTile
        val list = cur.expandedTileTracks.ifEmpty {
            originTile?.preloadedTracks.orEmpty()
        }
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        val resolvedOrigin = recordTrackOriginTile(shuffled, originTile)
        syncActiveQueue(shuffled)
        playTrack(shuffled.first(), autoStart = true, morphToStage = morphToStage, originTile = resolvedOrigin)
    }

    // --- Authentication ---

    fun openQrLogin(platform: QrLoginPlatform) {
        val ctx = appContext ?: return
        qrPollJob?.cancel()
        val existing = when (platform) {
            QrLoginPlatform.QQ -> _state.value.qqAccount
            QrLoginPlatform.KUGOU -> _state.value.kugouAccount
            QrLoginPlatform.NETEASE -> _state.value.neteaseAccount
        }
        val initialStatus = when {
            existing.loggedIn && existing.nickname.isNotBlank() ->
                "当前已登录：${existing.nickname}（可切换或重新登录）"
            platform == QrLoginPlatform.KUGOU ->
                "请在「网页登录」完成酷狗登录自动提取 Cookie，或手动粘贴 Cookie"
            else ->
                "正在向${platform.displayName}申请二维码…"
        }
        _state.update {
            it.copy(
                qrLoginState = QrLoginUiState(
                    visible = true,
                    platform = platform,
                    statusText = initialStatus,
                    isPolling = false,
                ),
            )
        }
        if (platform == QrLoginPlatform.KUGOU) {
            return
        }
        qrPollJob = scope.launch {
            val startRes = when (platform) {
                QrLoginPlatform.NETEASE -> netEaseClient.startQrLogin(ctx)
                QrLoginPlatform.QQ -> qqClient.startQrLogin(ctx)
                QrLoginPlatform.KUGOU -> return@launch
            }
            if (startRes.isFailure) {
                _state.update {
                    it.copy(
                        qrLoginState = it.qrLoginState.copy(
                            statusText = "二维码获取失败：${startRes.exceptionOrNull()?.message}",
                            isPolling = false,
                        ),
                    )
                }
                return@launch
            }
            val (keyOrSig, pngBytes) = startRes.getOrThrow()
            _state.update {
                it.copy(
                    qrLoginState = it.qrLoginState.copy(
                        qrKeyOrSig = keyOrSig,
                        qrPngBytes = pngBytes,
                        statusText = "请使用${platform.displayName} App 扫码",
                        isPolling = true,
                    ),
                )
            }
            while (isActive && _state.value.qrLoginState.visible && _state.value.qrLoginState.platform == platform) {
                delay(2200L)
                when (platform) {
                    QrLoginPlatform.NETEASE -> {
                        val poll = netEaseClient.checkQrLogin(ctx, keyOrSig).getOrNull() ?: continue
                        when (poll.code) {
                            803 -> {
                                val acc = poll.session ?: netEaseClient.getSavedAccount(ctx)
                                _state.update {
                                    it.copy(
                                        neteaseAccount = acc,
                                        qrLoginState = it.qrLoginState.copy(
                                            statusText = "登录成功：${acc.nickname}",
                                            isPolling = false,
                                        ),
                                    )
                                }
                                delay(900L)
                                closeQrLogin()
                                loadExploreWall(MusicSourceType.NETEASE_CLOUD, _state.value.exploreCategory)
                                return@launch
                            }
                            800 -> {
                                _state.update {
                                    it.copy(qrLoginState = it.qrLoginState.copy(statusText = "二维码已过期，请点击刷新", isPolling = false))
                                }
                                return@launch
                            }
                            802 -> _state.update {
                                it.copy(qrLoginState = it.qrLoginState.copy(statusText = "已扫码，请在手机端确认登录"))
                            }
                        }
                    }
                    QrLoginPlatform.QQ -> {
                        val poll = qqClient.checkQrLogin(ctx, keyOrSig).getOrNull() ?: continue
                        when (poll.code) {
                            0 -> {
                                val acc = poll.session ?: qqClient.getSavedAccount(ctx)
                                _state.update {
                                    it.copy(
                                        qqAccount = acc,
                                        qrLoginState = it.qrLoginState.copy(
                                            statusText = "登录成功：${acc.nickname}",
                                            isPolling = false,
                                        ),
                                    )
                                }
                                delay(900L)
                                closeQrLogin()
                                loadExploreWall(MusicSourceType.QQ_MUSIC, _state.value.exploreCategory)
                                return@launch
                            }
                            65 -> {
                                _state.update {
                                    it.copy(qrLoginState = it.qrLoginState.copy(statusText = "二维码已过期，请点击刷新", isPolling = false))
                                }
                                return@launch
                            }
                            67 -> _state.update {
                                it.copy(qrLoginState = it.qrLoginState.copy(statusText = "已扫码，请在手机端确认授权"))
                            }
                        }
                    }
                    QrLoginPlatform.KUGOU -> return@launch
                }
            }
        }
    }

    fun closeQrLogin() {
        qrPollJob?.cancel()
        _state.update { it.copy(qrLoginState = QrLoginUiState(visible = false, platform = it.qrLoginState.platform)) }
    }

    fun applyManualPlatformCookie(platform: QrLoginPlatform, rawCookie: String) {
        val ctx = appContext ?: return
        val clean = rawCookie.trim()
        if (clean.isEmpty()) return
        scope.launch {
            val prevAcc = when (platform) {
                QrLoginPlatform.NETEASE -> _state.value.neteaseAccount
                QrLoginPlatform.KUGOU -> _state.value.kugouAccount
                QrLoginPlatform.QQ -> _state.value.qqAccount
            }
            _state.update { it.copy(qrLoginState = it.qrLoginState.copy(statusText = "正在校验 Cookie…")) }
            val res = when (platform) {
                QrLoginPlatform.NETEASE -> netEaseClient.applyManualCookie(ctx, clean)
                QrLoginPlatform.KUGOU -> kugouClient.applyManualCookie(ctx, clean)
                QrLoginPlatform.QQ -> qqClient.applyManualCookie(ctx, clean)
            }
            res.onSuccess { acc ->
                val isSameExistingAccount = prevAcc.loggedIn &&
                    prevAcc.userId.isNotBlank() &&
                    prevAcc.userId == acc.userId
                val statusMsg = if (isSameExistingAccount) {
                    "已刷新当前账号凭证：${acc.nickname}"
                } else {
                    "Cookie 已生效：${acc.nickname}"
                }
                _state.update {
                    it.copy(
                        neteaseAccount = if (platform == QrLoginPlatform.NETEASE) acc else it.neteaseAccount,
                        kugouAccount = if (platform == QrLoginPlatform.KUGOU) acc else it.kugouAccount,
                        qqAccount = if (platform == QrLoginPlatform.QQ) acc else it.qqAccount,
                        qrLoginState = it.qrLoginState.copy(statusText = statusMsg, isPolling = false),
                    )
                }
                if (!isSameExistingAccount) {
                    delay(700L)
                    closeQrLogin()
                }
                refreshExploreWall()
            }.onFailure { err ->
                _state.update {
                    it.copy(qrLoginState = it.qrLoginState.copy(statusText = "Cookie 校验失败：${err.message}"))
                }
            }
        }
    }

    // --- Search ---

    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
        val src = _state.value.currentSource
        if (src == MusicSourceType.DEMO_SHOWCASE || src == MusicSourceType.LOCAL_DEVICE) {
            val pool = if (src == MusicSourceType.DEMO_SHOWCASE) demoTracks else localTracks
            val filtered = if (query.isBlank()) pool else pool.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
            }
            _state.update { it.copy(tracks = filtered) }
        }
    }

    fun performSearch() {
        val q = _state.value.searchQuery.trim()
        val src = _state.value.currentSource
        val ctx = appContext
        if (q.isEmpty()) return

        when (src) {
            MusicSourceType.QQ_MUSIC -> {
                if (ctx == null) return
                scope.launch {
                    _state.update { it.copy(isSearching = true, statusBanner = "正在搜索 QQ 音乐「$q」…") }
                    val songsRes = qqClient.searchSongs(ctx, q)
                    val tilesRes = qqClient.searchPlaylists(ctx, q)
                    val songs = songsRes.getOrElse { emptyList() }
                    val tiles = tilesRes.getOrElse { emptyList() }
                    qqTracks = songs
                    _state.update {
                        it.copy(
                            isSearching = false,
                            tracks = songs,
                            searchResults = songs,
                            exploreTiles = if (tiles.isNotEmpty()) tiles else buildFallbackTilesFromTracks(src, songs),
                            statusBanner = "QQ 音乐返回 ${songs.size} 首歌曲 · ${tiles.size} 张歌单",
                        )
                    }
                }
            }
            MusicSourceType.KUGOU_MUSIC -> {
                if (ctx == null) return
                scope.launch {
                    _state.update { it.copy(isSearching = true, statusBanner = "正在搜索酷狗音乐「$q」…") }
                    val songs = kugouClient.searchSongs(ctx, q, limit = 30).getOrElse { emptyList() }
                    kugouTracks = songs
                    _state.update {
                        it.copy(
                            isSearching = false,
                            tracks = songs,
                            searchResults = songs,
                            exploreTiles = buildFallbackTilesFromTracks(src, songs, customTitle = "搜索 · $q"),
                            statusBanner = "酷狗音乐返回 ${songs.size} 首歌曲",
                        )
                    }
                }
            }
            MusicSourceType.NETEASE_CLOUD -> {
                if (ctx == null) return
                scope.launch {
                    _state.update { it.copy(isSearching = true, statusBanner = "正在搜索网易云「$q」…") }
                    val songsRes = netEaseClient.searchSongs(ctx, q)
                    val tilesRes = netEaseClient.searchPlaylists(ctx, q)
                    val songs = songsRes.getOrElse { emptyList() }
                    val tiles = tilesRes.getOrElse { emptyList() }
                    neteaseTracks = songs
                    _state.update {
                        it.copy(
                            isSearching = false,
                            tracks = songs,
                            searchResults = songs,
                            exploreTiles = if (tiles.isNotEmpty()) tiles else buildFallbackTilesFromTracks(src, songs),
                            statusBanner = "网易云返回 ${songs.size} 首歌曲 · ${tiles.size} 张歌单",
                        )
                    }
                }
            }
            MusicSourceType.PC_FOLIA_STAGE -> {
                val st = _state.value.stageState
                scope.launch {
                    _state.update { it.copy(isSearching = true, statusBanner = "正在通过 PC Folia 搜索「$q」…") }
                    val res = stageClient.searchSongs(st.baseUrl, st.token, q, st.remoteProvider)
                    res.onSuccess { list ->
                        remoteSearchTracks = list
                        _state.update {
                            it.copy(isSearching = false, tracks = list, statusBanner = "PC Folia 返回 ${list.size} 首候选歌曲")
                        }
                    }.onFailure { err ->
                        _state.update {
                            it.copy(isSearching = false, statusBanner = "PC Folia 搜索失败：${err.message}")
                        }
                    }
                }
            }
            MusicSourceType.NAVIDROME_SUBSONIC -> {
                val cfg = _state.value.subsonicConfig
                scope.launch {
                    _state.update { it.copy(isSearching = true, statusBanner = "正在搜索 Navidrome「$q」…") }
                    val res = subsonicClient.searchSongs(cfg, q)
                    res.onSuccess { list ->
                        subsonicTracks = list
                        _state.update {
                            it.copy(isSearching = false, tracks = list, statusBanner = "Navidrome 返回 ${list.size} 首歌曲")
                        }
                    }.onFailure { err ->
                        _state.update {
                            it.copy(isSearching = false, statusBanner = "Navidrome 搜索失败：${err.message}")
                        }
                    }
                }
            }
            else -> updateSearchQuery(q)
        }
    }

    // --- Playback, Cross-Source Rescue & Word-by-Word Lyric Pipeline ---

    private fun isPlaceholderArtist(artist: String): Boolean {
        val t = artist.trim()
        return t.isEmpty() ||
            t == "本地音乐" ||
            t == "未知艺人" ||
            t == "未知歌手" ||
            t.equals("unknown", ignoreCase = true) ||
            t.equals("<unknown>", ignoreCase = true)
    }

    private fun sanitizeTrackForOnlineMatching(track: TrackItem): TrackItem =
        if (isPlaceholderArtist(track.artist)) track.copy(artist = "") else track

    private fun applyResolvedLocalCover(trackId: String, coverUrl: String) {
        if (coverUrl.isBlank()) return
        localTracks = localTracks.map { if (it.id == trackId) it.copy(coverUrl = coverUrl) else it }
        _state.update { s ->
            val cur = s.currentTrack
            val nextCur = if (cur != null && cur.id == trackId) cur.copy(coverUrl = coverUrl) else cur
            val nextTracks = s.tracks.map { if (it.id == trackId) it.copy(coverUrl = coverUrl) else it }
            val nextQueue = s.queueTracks.map { if (it.id == trackId) it.copy(coverUrl = coverUrl) else it }
            val nextExpanded = s.expandedTileTracks.map { if (it.id == trackId) it.copy(coverUrl = coverUrl) else it }
            val nextTiles = s.exploreTiles.map { tile ->
                val hasTrack = tile.preloadedTracks.any { it.id == trackId }
                if (hasTrack || tile.id == "track:$trackId") {
                    tile.copy(
                        coverUrl = coverUrl,
                        preloadedTracks = tile.preloadedTracks.map { if (it.id == trackId) it.copy(coverUrl = coverUrl) else it },
                    )
                } else {
                    tile
                }
            }
            s.copy(
                currentTrack = nextCur,
                tracks = nextTracks,
                queueTracks = nextQueue,
                expandedTileTracks = nextExpanded,
                exploreTiles = nextTiles,
            )
        }
    }

    private suspend fun resolveOnlineCoverForLocalTrack(ctx: Context, track: TrackItem): String? {
        if (track.sourceType != MusicSourceType.LOCAL_DEVICE || track.sourceRef.isBlank()) return null
        val cacheFile = LocalDeviceMusicScanner.onlineCoverCacheFile(ctx, track.sourceRef)
        if (cacheFile.exists() && cacheFile.length() > 128L) {
            return "https://appassets.androidplatform.net/covers/${cacheFile.name}"
        }
        val clean = sanitizeTrackForOnlineMatching(track)
        val query = "${clean.title} ${clean.artist}".trim()
        if (query.isEmpty()) return null

        val candidateSources = listOf(
            MusicSourceType.QQ_MUSIC,
            MusicSourceType.KUGOU_MUSIC,
            MusicSourceType.NETEASE_CLOUD,
        ).filter { canUseSourceForRescueOrMatching(it) }

        var remoteCoverUrl: String? = null
        for (src in candidateSources) {
            if (!remoteCoverUrl.isNullOrBlank()) break
            val list = runCatching {
                when (src) {
                    MusicSourceType.QQ_MUSIC -> qqClient.searchSongs(ctx, query, limit = 5).getOrElse { emptyList() }
                    MusicSourceType.KUGOU_MUSIC -> kugouClient.searchSongs(ctx, query, limit = 5).getOrElse { emptyList() }
                    MusicSourceType.NETEASE_CLOUD -> netEaseClient.searchSongs(ctx, query, limit = 5).getOrElse { emptyList() }
                    else -> emptyList()
                }
            }.getOrDefault(emptyList())
            val best = list.firstOrNull {
                !it.coverUrl.isNullOrBlank() &&
                    (it.title.contains(clean.title, ignoreCase = true) || clean.title.contains(it.title, ignoreCase = true))
            } ?: list.firstOrNull { !it.coverUrl.isNullOrBlank() }
            remoteCoverUrl = best?.coverUrl
        }
        if (remoteCoverUrl.isNullOrBlank()) return null

        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                val client = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val req = okhttp3.Request.Builder()
                    .url(remoteCoverUrl)
                    .header("User-Agent", "Mozilla/5.0 FoliaSpace/1.2")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    if (bytes.size <= 128) return@runCatching null
                    cacheFile.parentFile?.mkdirs()
                    cacheFile.writeBytes(bytes)
                    "https://appassets.androidplatform.net/covers/${cacheFile.name}"
                }
            }.getOrNull()
        }
    }

    private fun canUseSourceForRescueOrMatching(source: MusicSourceType): Boolean {
        val registry = sourceRegistry ?: return source != MusicSourceType.NETEASE_CLOUD
        return registry.canUseForMatching(source)
    }

    fun playTrack(
        track: TrackItem,
        autoStart: Boolean = true,
        morphToStage: Boolean = false,
        initialPositionMs: Long = 0L,
        recordHistory: Boolean = true,
        originTile: PlaylistTile? = null,
    ) {
        if (originTile != null) {
            trackOriginTiles[track.id] = originTile
        }
        val resolvedSourceTile = originTile ?: trackOriginTiles[track.id]
        if (track.sourceType == MusicSourceType.PC_FOLIA_STAGE) {
            val st = _state.value.stageState
            scope.launch {
                _state.update {
                    it.copy(
                        playingSourceTile = resolvedSourceTile,
                        surfaceMode = if (morphToStage) StudioSurfaceMode.ORIGINAL_PLAYER_STAGE else it.surfaceMode,
                        statusBanner = "正在向 PC Folia 点播：${track.title}",
                    )
                }
                val res = stageClient.playSong(st.baseUrl, st.token, track.sourceRef)
                res.onFailure { err ->
                    _state.update { it.copy(statusBanner = "点播失败：${err.message}") }
                }
            }
            return
        }

        val boundRecord = libraryPersistence?.getBoundLyric(track.id)
        val rawInitLyrics = when {
            boundRecord != null -> LyricParser.parse(boundRecord.rawLyrics, durationMs = track.durationMs)
            track.rawLyrics != null -> LyricParser.parse(track.rawLyrics, track.lyricFormatHint, track.durationMs)
            else -> emptyList()
        }
        rawCurrentTrackLyrics = rawInitLyrics
        val initialLyrics = LyricSanitizer.sanitize(
            rawInitLyrics,
            enabled = _state.value.visualConfig.filterLyricCredits,
        )
        val fmtLabel = when {
            boundRecord != null -> "${boundRecord.providerLabel} · ${boundRecord.formatLabel}"
            track.rawLyrics != null -> track.lyricFormatHint ?: LyricParser.detectFormat(track.rawLyrics)
            else -> "匹配中"
        }

        if (recordHistory) {
            libraryPersistence?.recordTrackPlayed(track)
            syncLibraryStateToUi()
        }
        val savedTrackOffset = libraryPersistence?.getTrackLyricOffsetMs(track.id) ?: 0L
        val clampedInitPos = initialPositionMs.coerceIn(0L, track.durationMs.coerceAtLeast(1000L))

        stopMediaPlayer()
        audioResolveJob?.cancel()
        activeLyricFetchJob?.cancel()
        activeCoverCacheJob?.cancel()
        synthFallbackClockMs = clampedInitPos
        _telemetry.value = PlaybackTelemetry(
            positionMs = clampedInitPos,
            durationMs = track.durationMs.coerceAtLeast(1000L),
            activeLyric = LyricParser.resolveActiveState(
                initialLyrics,
                (clampedInitPos - savedTrackOffset).coerceAtLeast(0L),
            ),
        )
        bumpClockSyncEpoch()

        val needsOnlineResolve =
            (track.sourceType == MusicSourceType.NETEASE_CLOUD ||
                track.sourceType == MusicSourceType.QQ_MUSIC ||
                track.sourceType == MusicSourceType.KUGOU_MUSIC) &&
                track.audioUrl.isNullOrBlank()

        _state.update { s ->
            val nextViz = if (recordHistory && s.visualConfig.randomVisualizerPerSong && s.currentTrack?.id != track.id) {
                val others = FoliaVisualizerMode.entries.filter { it != s.visualConfig.visualizerMode }
                others.randomOrNull() ?: s.visualConfig.visualizerMode
            } else {
                s.visualConfig.visualizerMode
            }
            val nextPalette = if (s.visualConfig.useCoverThemeColors) track.paletteHint else s.visualConfig.palette
            s.copy(
                currentTrack = track,
                playingSourceTile = resolvedSourceTile,
                surfaceMode = if (morphToStage) StudioSurfaceMode.ORIGINAL_PLAYER_STAGE else s.surfaceMode,
                parsedLyrics = initialLyrics,
                isPureMusicTrack = LyricSanitizer.isPureMusicLines(rawInitLyrics),
                lyricFormatLabel = fmtLabel,
                hasBoundCustomLyric = boundRecord != null && rawInitLyrics.isNotEmpty(),
                lyricSearchQuery = "${track.title} ${track.artist}".trim(),
                lyricCandidates = emptyList(),
                isSearchingLyrics = false,
                durationMs = track.durationMs.coerceAtLeast(1000L),
                positionMs = clampedInitPos,
                isPlaying = autoStart && !needsOnlineResolve,
                isAudioBuffering = needsOnlineResolve,
                isTrialPreview = false,
                isExternalStageDriven = false,
                activeLyric = _telemetry.value.activeLyric,
                visualConfig = s.visualConfig.copy(
                    visualizerMode = nextViz,
                    palette = nextPalette,
                    lyricOffsetMs = savedTrackOffset,
                ),
                statusBanner = if (needsOnlineResolve) "正在解析音源：${track.title}…" else null,
            )
        }
        scheduleSaveQueueSession()
        syncAiThemeForCurrentTrack(
            triggerAutoIfEligible = initialLyrics.isNotEmpty() || LyricSanitizer.isPureMusicLines(rawInitLyrics),
        )

        val ctx = appContext
        val quality = _state.value.audioQuality

        // Cache online album cover (or auto-match online cover for coverless local tracks)
        if (ctx != null && track.sourceType == MusicSourceType.LOCAL_DEVICE && track.coverUrl.isNullOrBlank()) {
            activeCoverCacheJob = scope.launch {
                val matched = resolveOnlineCoverForLocalTrack(ctx, track)
                if (!matched.isNullOrBlank()) {
                    applyResolvedLocalCover(track.id, matched)
                }
            }
        } else if (ctx != null && !track.coverUrl.isNullOrBlank() && !track.coverUrl.startsWith("https://appassets.androidplatform.net/")) {
            val stUrl = _state.value.stageState.baseUrl
            activeCoverCacheJob = scope.launch {
                val cached = stageClient.cacheRemoteCoverToSameOrigin(ctx, stUrl, track.coverUrl)
                if (!cached.isNullOrBlank()) {
                    _state.update { s ->
                        val cur = s.currentTrack
                        if (cur != null && cur.id == track.id && cur.coverUrl != cached) {
                            s.copy(currentTrack = cur.copy(coverUrl = cached))
                        } else {
                            s
                        }
                    }
                }
            }
        }

        // Resolve live audio stream URL for standalone QQ / KuGou / NetEase tracks (with registry-gated cross-source rescue)
        if (ctx != null && needsOnlineResolve) {
            audioResolveJob = scope.launch {
                var resolvedUrl: String? = null
                var resolvedHeaders: Map<String, String> = track.httpHeaders
                var isTrial = false
                var usedRescue = false

                when (track.sourceType) {
                    MusicSourceType.QQ_MUSIC -> {
                        resolvedUrl = qqClient.resolveAudioUrl(ctx, track.sourceRef, track.mediaMid, quality).getOrNull()
                    }
                    MusicSourceType.KUGOU_MUSIC -> {
                        val primary = kugouClient.resolveAudioStream(ctx, track, quality).getOrNull()
                        if (primary != null) {
                            resolvedUrl = primary.url
                            isTrial = primary.isFreeTrial
                        }
                    }
                    MusicSourceType.NETEASE_CLOUD -> {
                        val primary = netEaseClient.resolveAudioStream(ctx, track.numericSongId, quality).getOrNull()
                        if (primary != null) {
                            resolvedUrl = primary.url
                            isTrial = primary.isFreeTrial
                        }
                    }
                    else -> Unit
                }

                // Cross-source audio rescue across enabled/matching sources ONLY (never hits disabled/uninstalled NetEase!)
                if (resolvedUrl.isNullOrBlank()) {
                    val searchQuery = "${track.title} ${track.artist}".trim()
                    val rescueCandidates = listOf(
                        MusicSourceType.KUGOU_MUSIC,
                        MusicSourceType.QQ_MUSIC,
                        MusicSourceType.NETEASE_CLOUD,
                    ).filter { it != track.sourceType && canUseSourceForRescueOrMatching(it) }

                    for (rescueSrc in rescueCandidates) {
                        if (!resolvedUrl.isNullOrBlank()) break
                        when (rescueSrc) {
                            MusicSourceType.KUGOU_MUSIC -> {
                                val list = kugouClient.searchSongs(ctx, searchQuery, limit = 5).getOrElse { emptyList() }
                                val best = list.firstOrNull {
                                    it.title.contains(track.title, ignoreCase = true) || track.title.contains(it.title, ignoreCase = true)
                                } ?: list.firstOrNull()
                                if (best != null) {
                                    val alt = kugouClient.resolveAudioStream(ctx, best, quality).getOrNull()
                                    if (alt != null && alt.url.isNotBlank()) {
                                        resolvedUrl = alt.url
                                        resolvedHeaders = emptyMap()
                                        isTrial = alt.isFreeTrial
                                        usedRescue = true
                                    }
                                }
                            }
                            MusicSourceType.QQ_MUSIC -> {
                                val list = qqClient.searchSongs(ctx, searchQuery, limit = 5).getOrElse { emptyList() }
                                val best = list.firstOrNull {
                                    it.title.contains(track.title, ignoreCase = true) || track.title.contains(it.title, ignoreCase = true)
                                } ?: list.firstOrNull()
                                if (best != null) {
                                    val altUrl = qqClient.resolveAudioUrl(ctx, best.sourceRef, best.mediaMid, quality).getOrNull()
                                    if (!altUrl.isNullOrBlank()) {
                                        resolvedUrl = altUrl
                                        resolvedHeaders = best.httpHeaders
                                        usedRescue = true
                                    }
                                }
                            }
                            MusicSourceType.NETEASE_CLOUD -> {
                                val list = netEaseClient.searchSongs(ctx, searchQuery, limit = 5).getOrElse { emptyList() }
                                val best = list.firstOrNull {
                                    it.title.contains(track.title, ignoreCase = true) || track.title.contains(it.title, ignoreCase = true)
                                } ?: list.firstOrNull()
                                if (best != null) {
                                    val alt = netEaseClient.resolveAudioStream(ctx, best.numericSongId, quality).getOrNull()
                                    if (alt != null && alt.url.isNotBlank()) {
                                        resolvedUrl = alt.url
                                        resolvedHeaders = best.httpHeaders
                                        isTrial = alt.isFreeTrial
                                        usedRescue = true
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                if (_state.value.currentTrack?.id != track.id) return@launch

                if (!resolvedUrl.isNullOrBlank()) {
                    val banner = when {
                        isTrial -> "VIP 试听片段 · 点击右上角「网页登录」解锁完整版"
                        usedRescue -> "原音源受限，已自动切换允许匹配的跨源音频"
                        autoStart -> "正在缓冲音频…"
                        else -> null
                    }
                    _state.update {
                        it.copy(
                            isTrialPreview = isTrial,
                            isPlaying = autoStart,
                            statusBanner = banner,
                        )
                    }
                    prepareMediaSource(
                        track = track.copy(audioUrl = resolvedUrl, httpHeaders = resolvedHeaders),
                        autoStart = autoStart,
                        initialSeekMs = clampedInitPos,
                    )
                } else {
                    Log.w(TAG, "No playable audio URL for ${track.title} on primary or rescue source")
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isAudioBuffering = false,
                            isTrialPreview = false,
                            positionMs = 0L,
                            statusBanner = "「${track.title}」需 VIP 会员授权，请点击右上角「网页登录」登录账号",
                        )
                    }
                    tryAutoSkipUnplayable(track.title)
                }
            }
        } else {
            prepareMediaSource(track, autoStart, initialSeekMs = clampedInitPos)
        }

        // Fetch native QRC/KRC/YRC word-by-word lyrics + anonymous AMLLDB / QRC / KRC / LRCLIB fallback
        if (initialLyrics.isEmpty()) {
            activeLyricFetchJob = scope.launch {
                var bestLines: List<LyricLine> = emptyList()
                var bestLabel = "LRC"
                var isWordByWord = false

                if (ctx != null) {
                    when (track.sourceType) {
                        MusicSourceType.QQ_MUSIC -> {
                            val res = qqClient.fetchLyrics(
                                ctx = ctx,
                                numericSongId = track.numericSongId,
                                songMid = track.sourceRef,
                                title = track.title,
                                artist = track.artist,
                                album = track.album,
                                durationMs = track.durationMs,
                            ).getOrNull()
                            if (res != null && res.first.isNotEmpty()) {
                                bestLines = res.first
                                isWordByWord = res.second
                                bestLabel = if (isWordByWord) "QRC 逐字" else "QQ LRC"
                            }
                        }
                        MusicSourceType.KUGOU_MUSIC -> {
                            val res = kugouClient.fetchLyrics(track).getOrNull()
                            if (res != null && res.second.isNotEmpty()) {
                                bestLines = res.second
                                isWordByWord = res.first == "KRC" && res.second.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                bestLabel = if (isWordByWord) "KRC 逐字" else "酷狗 LRC"
                            }
                        }
                        MusicSourceType.NETEASE_CLOUD -> {
                            val res = netEaseClient.fetchLyrics(ctx, track.numericSongId, track.durationMs).getOrNull()
                            if (res != null && res.first.isNotEmpty()) {
                                bestLines = res.first
                                isWordByWord = res.second && res.first.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                bestLabel = if (isWordByWord) "YRC 逐字" else "网易云 LRC"
                            }
                        }
                        else -> Unit
                    }
                }

                // Commit native lyrics immediately so user never waits for cross-source lookup
                if (bestLines.isNotEmpty() && _state.value.currentTrack?.id == track.id) {
                    commitResolvedLyricsForCurrentTrack(track.id, bestLines, bestLabel)
                }

                val allowAnonFallback = _state.value.anonymousLyricFallbackEnabled
                val matchTrack = sanitizeTrackForOnlineMatching(track)

                // 1) Anonymous AMLLDB TTML word-by-word upgrade
                if (!isWordByWord && allowAnonFallback) {
                    val amll = AmllLyricClient.fetchLyricsForTrack(matchTrack)
                    if (amll != null && amll.second.isNotEmpty() && _state.value.currentTrack?.id == track.id) {
                        val amllWord = amll.second.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                        if (amllWord || bestLines.isEmpty()) {
                            commitResolvedLyricsForCurrentTrack(
                                track.id,
                                amll.second,
                                if (amllWord) "AMLL TTML" else amll.first,
                            )
                            if (amllWord) return@launch
                            bestLines = amll.second
                        }
                    }
                }

                // 2) Cross-source QQ QRC upgrade (if QQ is ENABLED or MATCHING_ONLY)
                if (ctx != null && !isWordByWord && allowAnonFallback &&
                    track.sourceType != MusicSourceType.QQ_MUSIC &&
                    canUseSourceForRescueOrMatching(MusicSourceType.QQ_MUSIC)
                ) {
                    val enhanced = qqClient.findCrossSourceWordLyrics(ctx, matchTrack.title, matchTrack.artist, matchTrack.durationMs)
                    if (!enhanced.isNullOrEmpty() && _state.value.currentTrack?.id == track.id) {
                        commitResolvedLyricsForCurrentTrack(track.id, enhanced, "QRC 跨源逐字")
                        return@launch
                    }
                }

                // 3) Cross-source KuGou KRC upgrade (if KuGou is ENABLED or MATCHING_ONLY)
                if (ctx != null && !isWordByWord && allowAnonFallback &&
                    track.sourceType != MusicSourceType.KUGOU_MUSIC &&
                    canUseSourceForRescueOrMatching(MusicSourceType.KUGOU_MUSIC)
                ) {
                    val krcEnhanced = kugouClient.findCrossSourceWordLyrics(ctx, matchTrack.title, matchTrack.artist, matchTrack.durationMs)
                    if (krcEnhanced.isNotEmpty() && _state.value.currentTrack?.id == track.id) {
                        commitResolvedLyricsForCurrentTrack(track.id, krcEnhanced, "KRC 跨源逐字")
                        return@launch
                    }
                }

                // 4) Final fallback: Subsonic / LRCLIB if still empty
                if (bestLines.isEmpty() && _state.value.currentTrack?.id == track.id) {
                    val fetched = when (track.sourceType) {
                        MusicSourceType.NAVIDROME_SUBSONIC -> subsonicClient.fetchLyrics(_state.value.subsonicConfig, track.sourceRef)
                        else -> null
                    } ?: if (allowAnonFallback) LrcLibClient.searchSyncedLyrics(matchTrack.title, matchTrack.artist) else null

                    if (!fetched.isNullOrBlank() && _state.value.currentTrack?.id == track.id) {
                        val parsed = LyricParser.parse(fetched, durationMs = track.durationMs)
                        commitResolvedLyricsForCurrentTrack(
                            track.id,
                            parsed,
                            LyricParser.detectFormat(fetched),
                        )
                    }
                }
            }
        }
    }

    private fun prepareMediaSource(
        track: TrackItem,
        autoStart: Boolean,
        initialSeekMs: Long = 0L,
    ) {
        fftAnalyzer?.attachToTrack(track.audioPath)
        val dataSource = track.audioPath ?: track.audioUrl
        val ctx = appContext
        if (dataSource.isNullOrBlank()) {
            usingPreparedMediaPlayer = false
            return
        }
        val isOnlineStream = track.audioPath == null && !track.audioUrl.isNullOrBlank()
        val cleanHeaders = track.httpHeaders.filterKeys { !it.startsWith("X-KuGou-", ignoreCase = true) }
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                isLooping = false
                val vol = if (_state.value.isMuted) 0f else _state.value.appVolume.coerceIn(0f, 1f)
                setVolume(vol, vol)
                if (isOnlineStream && ctx != null && cleanHeaders.isNotEmpty()) {
                    setDataSource(ctx, Uri.parse(dataSource), cleanHeaders)
                } else {
                    setDataSource(dataSource)
                }
                setOnPreparedListener { player ->
                    usingPreparedMediaPlayer = true
                    val realDur = player.duration.toLong()
                    val resolvedDur = if (realDur > 1000L) realDur else _state.value.durationMs
                    val curVol = if (_state.value.isMuted) 0f else _state.value.appVolume.coerceIn(0f, 1f)
                    runCatching { player.setVolume(curVol, curVol) }
                    if (initialSeekMs in 1L until resolvedDur) {
                        runCatching { player.seekTo(initialSeekMs.toInt()) }
                    }
                    _telemetry.update { it.copy(durationMs = resolvedDur) }
                    _state.update { s ->
                        s.copy(
                            durationMs = resolvedDur,
                            isAudioBuffering = false,
                            statusBanner = if (s.isTrialPreview) s.statusBanner else null,
                        )
                    }
                    fftAnalyzer?.attachVisualizer(player)
                    consecutiveSkipFailures = 0
                    runCatching { audioFxController.attach(player.audioSessionId, _state.value.audioEqState) }
                    val targetSpeed = _state.value.playbackSpeed.coerceIn(0.5f, 2.0f)
                    if (kotlin.math.abs(targetSpeed - 1.0f) > 0.01f) {
                        runCatching {
                            player.playbackParams = player.playbackParams.setSpeed(targetSpeed)
                        }
                    }
                    if (_state.value.isPlaying || autoStart) {
                        if (_state.value.playbackFadeEnabled && curVol > 0.01f) {
                            runCatching { player.setVolume(0f, 0f) }
                            runCatching { player.start() }
                            fadeMediaVolume(player, 0f, curVol, 220L)
                        } else {
                            runCatching { player.start() }
                        }
                    }
                    bumpClockSyncEpoch()
                }
                setOnSeekCompleteListener {
                    bumpClockSyncEpoch()
                }
                setOnInfoListener { _, what, _ ->
                    when (what) {
                        // AOSP hidden MediaPlayer.MEDIA_INFO_AUDIO_RENDERING_START = 10002
                        10002 -> {
                            _state.update { s ->
                                if (!s.isAudioBuffering && s.statusBanner != "正在缓冲音频…") s
                                else s.copy(
                                    isAudioBuffering = false,
                                    statusBanner = if (s.statusBanner == "正在缓冲音频…") null else s.statusBanner,
                                )
                            }
                            bumpClockSyncEpoch()
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                            _state.update { it.copy(isAudioBuffering = true) }
                            bumpClockSyncEpoch()
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                            _state.update { it.copy(isAudioBuffering = false) }
                            bumpClockSyncEpoch()
                        }
                    }
                    false
                }
                setOnCompletionListener {
                    scope.launch {
                        if (_state.value.sleepStopAfterCurrent) {
                            _state.update { it.copy(sleepStopAfterCurrent = false, isPlaying = false) }
                            seekTo(0L)
                            showTransientBanner("睡眠定时：当前歌曲已播完，已自动暂停")
                            return@launch
                        }
                        when (_state.value.playbackOrderMode) {
                            PlaybackOrderMode.REPEAT_ONE -> {
                                seekTo(0L)
                                runCatching { mediaPlayer?.start() }
                                _state.update { it.copy(isPlaying = true) }
                            }
                            PlaybackOrderMode.SHUFFLE,
                            PlaybackOrderMode.SEQUENTIAL -> {
                                if (isOnlineStream || _state.value.queueTracks.size > 1) {
                                    nextTrack()
                                } else {
                                    seekTo(0L)
                                    runCatching { mediaPlayer?.start() }
                                }
                            }
                        }
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error what=$what extra=$extra for ${track.title}")
                    usingPreparedMediaPlayer = false
                    _state.update {
                        it.copy(
                            isAudioBuffering = false,
                            isPlaying = false,
                            statusBanner = "音频流加载失败，请重试或点击「网页登录」授权账号",
                        )
                    }
                    tryAutoSkipUnplayable(track.title)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            Log.w(TAG, "prepareMediaSource failed: ${it.message}")
            usingPreparedMediaPlayer = false
            _state.update {
                it.copy(
                    isAudioBuffering = false,
                    isPlaying = false,
                    statusBanner = "音频初始化失败，请重试",
                )
            }
        }
    }

    private fun stopMediaPlayer() {
        volumeFadeJob?.cancel()
        volumeFadeJob = null
        usingPreparedMediaPlayer = false
        fftAnalyzer?.release()
        audioFxController.release()
        mediaPlayer?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    private fun fadeMediaVolume(
        player: MediaPlayer,
        fromVol: Float,
        toVol: Float,
        durationMs: Long = 220L,
        onComplete: (() -> Unit)? = null,
    ) {
        volumeFadeJob?.cancel()
        volumeFadeJob = scope.launch {
            val steps = 8
            val stepDelayMs = (durationMs / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val v = (fromVol + (toVol - fromVol) * frac).coerceIn(0f, 1f)
                if (mediaPlayer !== player) return@launch
                runCatching { player.setVolume(v, v) }
                if (i < steps) delay(stepDelayMs)
            }
            onComplete?.invoke()
        }
    }

    private fun tryAutoSkipUnplayable(failedTitle: String) {
        val s = _state.value
        if (!s.autoSkipUnplayable) return
        val pool = resolveActivePlaybackPool(s)
        if (pool.size <= 1) return
        if (consecutiveSkipFailures >= 3) {
            showTransientBanner("连续跳过 3 首无法播放的曲目，已停止自动跳转")
            consecutiveSkipFailures = 0
            return
        }
        consecutiveSkipFailures += 1
        showTransientBanner("「$failedTitle」无法播放，即将自动切换下一首", 1800L)
        scope.launch {
            delay(1400L)
            if (_state.value.currentTrack?.title == failedTitle && !_state.value.isPlaying) {
                nextTrack()
            }
        }
    }

    fun togglePlayPause() {
        val s = _state.value
        if (s.isExternalStageDriven) {
            val st = s.stageState
            val action = if (s.isPlaying) "pause" else "resume"
            scope.launch {
                stageClient.sendControl(st.baseUrl, st.token, action)
            }
            return
        }

        val targetPlay = !s.isPlaying
        val targetVol = if (s.isMuted) 0f else s.appVolume.coerceIn(0f, 1f)
        _state.update { it.copy(isPlaying = targetPlay) }
        val mp = mediaPlayer
        if (mp != null && usingPreparedMediaPlayer) {
            if (s.playbackFadeEnabled && targetVol > 0.01f) {
                if (targetPlay) {
                    runCatching { mp.setVolume(0f, 0f) }
                    runCatching { mp.start() }
                    fadeMediaVolume(mp, 0f, targetVol, 220L)
                } else {
                    fadeMediaVolume(mp, targetVol, 0f, 200L) {
                        if (!_state.value.isPlaying && mediaPlayer === mp) {
                            runCatching { mp.pause() }
                            runCatching { mp.setVolume(targetVol, targetVol) }
                        }
                    }
                }
            } else {
                volumeFadeJob?.cancel()
                runCatching {
                    mp.setVolume(targetVol, targetVol)
                    if (targetPlay) mp.start() else mp.pause()
                }
            }
        }
        scheduleSaveQueueSession()
        bumpClockSyncEpoch()
    }

    fun seekTo(positionMs: Long) {
        val s = _state.value
        val clamped = positionMs.coerceIn(0L, s.durationMs.coerceAtLeast(1000L))
        if (s.isExternalStageDriven) {
            val st = s.stageState
            externalClockAnchorPosMs = clamped
            externalClockAnchorWallMs = System.currentTimeMillis()
            bumpClockSyncEpoch()
            scope.launch {
                stageClient.sendControl(st.baseUrl, st.token, "seek", clamped)
            }
            return
        }
        synthFallbackClockMs = clamped
        _telemetry.update { it.copy(positionMs = clamped) }
        _state.update { it.copy(positionMs = clamped) }
        mediaPlayer?.let { mp ->
            if (usingPreparedMediaPlayer) {
                runCatching { mp.seekTo(clamped.toInt()) }
            }
        }
        scheduleSaveQueueSession()
        bumpClockSyncEpoch()
    }

    private fun resolveActivePlaybackPool(s: PlayerUiState): List<TrackItem> =
        activeQueue.ifEmpty {
            when (s.currentSource) {
                MusicSourceType.NETEASE_CLOUD -> neteaseTracks
                MusicSourceType.QQ_MUSIC -> qqTracks
                MusicSourceType.KUGOU_MUSIC -> kugouTracks
                MusicSourceType.DEMO_SHOWCASE -> demoTracks
                MusicSourceType.LOCAL_DEVICE -> localTracks
                MusicSourceType.NAVIDROME_SUBSONIC -> subsonicTracks
                MusicSourceType.PC_FOLIA_STAGE -> remoteSearchTracks
            }
        }

    fun nextTrack() {
        val s = _state.value
        if (s.isExternalStageDriven) {
            scope.launch { stageClient.sendControl(s.stageState.baseUrl, s.stageState.token, "next") }
            return
        }
        val pool = resolveActivePlaybackPool(s)
        if (pool.isEmpty()) return
        if (activeQueue.isEmpty()) syncActiveQueue(pool)
        val idx = pool.indexOfFirst { it.id == s.currentTrack?.id }
        val nextIdx = if (s.playbackOrderMode == PlaybackOrderMode.SHUFFLE && pool.size > 1) {
            shuffleRoundPlanner.nextIndex(
                trackIds = pool.map { it.id },
                currentIndex = idx,
                roundNoRepeat = s.shuffleRoundNoRepeat,
            )
        } else {
            (idx + 1) % pool.size
        }
        val nextTarget = pool[nextIdx]
        playTrack(
            nextTarget,
            autoStart = true,
            originTile = resolveTrackOriginForQueueNavigation(nextTarget),
        )
    }

    fun prevTrack() {
        val s = _state.value
        if (s.isExternalStageDriven) {
            scope.launch { stageClient.sendControl(s.stageState.baseUrl, s.stageState.token, "prev") }
            return
        }
        if (_telemetry.value.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val pool = resolveActivePlaybackPool(s)
        if (pool.isEmpty()) return
        if (activeQueue.isEmpty()) syncActiveQueue(pool)
        val idx = pool.indexOfFirst { it.id == s.currentTrack?.id }
        val prevIdx = if (s.playbackOrderMode == PlaybackOrderMode.SHUFFLE && pool.size > 1) {
            shuffleRoundPlanner.nextIndex(
                trackIds = pool.map { it.id },
                currentIndex = idx,
                roundNoRepeat = s.shuffleRoundNoRepeat,
            )
        } else {
            if (idx <= 0) pool.lastIndex else idx - 1
        }
        val prevTarget = pool[prevIdx]
        playTrack(
            prevTarget,
            autoStart = true,
            originTile = resolveTrackOriginForQueueNavigation(prevTarget),
        )
    }

    fun cycleTheme() {
        val modes = FoliaVisualizerMode.entries
        _state.update { s ->
            val nextIdx = (modes.indexOf(s.visualConfig.visualizerMode) + 1) % modes.size
            s.copy(visualConfig = s.visualConfig.copy(visualizerMode = modes[nextIdx]))
        }
    }

    fun setVisualizerMode(mode: FoliaVisualizerMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.remove("active_mod_visualizer_id")
            ?.apply()
        _state.update {
            it.copy(
                activeModVisualizerId = null,
                visualConfig = it.visualConfig.copy(visualizerMode = mode),
            )
        }
    }

    fun setBackgroundMode(mode: FoliaBackgroundMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.remove("active_mod_background_id")
            ?.apply()
        _state.update {
            it.copy(
                activeModBackgroundId = null,
                visualConfig = it.visualConfig.copy(backgroundMode = mode),
            )
        }
    }

    fun updateVisualConfig(transform: (SpatialVisualConfig) -> SpatialVisualConfig) {
        _state.update { it.copy(visualConfig = transform(it.visualConfig)) }
    }

    // --- PC Folia Stage Bridge & Navidrome NAS ---

    fun updateStageConfig(baseUrl: String, token: String, provider: String? = null) {
        val nextProvider = provider?.trim()?.ifBlank { null } ?: _state.value.stageState.remoteProvider
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("stage_url", baseUrl.trim())
            ?.putString("stage_token", token.trim())
            ?.putString("stage_provider", nextProvider)
            ?.apply()
        if (token.trim().isNotBlank()) {
            sourceRegistry?.promoteSourceIfConfigured(MusicSourceType.PC_FOLIA_STAGE)
            syncRegistryStateToUi()
        }
        _state.update {
            it.copy(
                stageState = it.stageState.copy(
                    baseUrl = baseUrl.trim(),
                    token = token.trim(),
                    remoteProvider = nextProvider,
                )
            )
        }
    }

    fun setStageProvider(provider: String) {
        val clean = provider.trim().ifBlank { "qq" }
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("stage_provider", clean)
            ?.apply()
        _state.update {
            it.copy(stageState = it.stageState.copy(remoteProvider = clean))
        }
    }

    fun loadFoliaStageQueue(switchToFoliaSource: Boolean = false) {
        val st = _state.value.stageState
        if (st.baseUrl.isBlank()) return
        scope.launch {
            val res = stageClient.fetchQueue(st.baseUrl, st.token)
            res.onSuccess { list ->
                remoteSearchTracks = list
                if (switchToFoliaSource) {
                    sourceRegistry?.setRunState(MusicSourceType.PC_FOLIA_STAGE, SourceRunState.ENABLED)
                    syncRegistryStateToUi()
                }
                _state.update { s ->
                    val shouldShow = switchToFoliaSource || s.currentSource == MusicSourceType.PC_FOLIA_STAGE
                    s.copy(
                        currentSource = if (switchToFoliaSource) MusicSourceType.PC_FOLIA_STAGE else s.currentSource,
                        tracks = if (shouldShow) list else s.tracks,
                        statusBanner = if (list.isNotEmpty()) "已同步电脑端播放队列 ${list.size} 首" else "电脑端当前播放队列为空",
                    )
                }
            }.onFailure { err ->
                _state.update { s ->
                    s.copy(
                        stageState = s.stageState.copy(
                            statusMessage = if (err.message?.contains("401") == true) {
                                "Token 校验未通过 (401)，请确认已粘贴电脑端最新 Stage Token"
                            } else {
                                "队列同步失败：${err.message}"
                            },
                        ),
                    )
                }
            }
        }
    }

    fun connectToFoliaStage() {
        val st = _state.value.stageState
        scope.launch {
            _state.update { it.copy(stageState = it.stageState.copy(statusMessage = "正在检测 ${st.baseUrl}/stage/health …")) }
            val health = stageClient.checkHealth(st.baseUrl)
            if (health.isFailure) {
                val errMsg = health.exceptionOrNull()?.message.orEmpty()
                _state.update {
                    it.copy(
                        stageState = it.stageState.copy(
                            connected = false,
                            wsConnected = false,
                            statusMessage = "无法连接 ${st.baseUrl}：$errMsg（USB 直连请选 127.0.0.1:32107；Wi-Fi 请在电脑运行 folia-lan-bridge.mjs）",
                        )
                    )
                }
                return@launch
            }
            val statusRes = stageClient.fetchStatus(st.baseUrl, st.token)
            if (statusRes.isFailure) {
                val errMsg = statusRes.exceptionOrNull()?.message.orEmpty()
                val friendly = if (errMsg.contains("401")) {
                    "Token 校验未通过 (401)，请确认已粘贴电脑端最新 Stage Token"
                } else {
                    "HTTP 状态获取失败：$errMsg"
                }
                _state.update {
                    it.copy(
                        stageState = it.stageState.copy(
                            connected = false,
                            wsConnected = false,
                            statusMessage = friendly,
                        )
                    )
                }
                return@launch
            }
            sourceRegistry?.setRunState(MusicSourceType.PC_FOLIA_STAGE, SourceRunState.ENABLED)
            syncRegistryStateToUi()
            statusRes.onSuccess { snap ->
                applyRemoteSnapshot(snap)
            }
            _state.update {
                it.copy(
                    stageState = it.stageState.copy(
                        connected = true,
                        statusMessage = "HTTP 已连通，正在建立 WebSocket 实时同步…",
                    )
                )
            }
            loadFoliaStageQueue(switchToFoliaSource = true)
            stageClient.connectWebSocket(
                baseUrl = st.baseUrl,
                token = st.token,
                onSnapshot = { snap ->
                    scope.launch { applyRemoteSnapshot(snap) }
                },
                onConnected = {
                    scope.launch {
                        _state.update {
                            it.copy(
                                stageState = it.stageState.copy(
                                    connected = true,
                                    wsConnected = true,
                                    statusMessage = "已连接 PC Folia Stage API + 逐字歌词同步中",
                                )
                            )
                        }
                    }
                },
                onDisconnected = { reason ->
                    scope.launch {
                        _state.update {
                            it.copy(
                                stageState = it.stageState.copy(
                                    wsConnected = false,
                                    statusMessage = "WS 已断开：$reason",
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    fun disconnectFoliaStage() {
        activeLyricFetchJob?.cancel()
        activeCoverCacheJob?.cancel()
        stageClient.disconnectWebSocket()
        _state.update {
            it.copy(
                isExternalStageDriven = false,
                stageState = it.stageState.copy(
                    connected = false,
                    wsConnected = false,
                    statusMessage = "已断开 PC Folia 联动，切回本地播放",
                )
            )
        }
    }

    private fun applyRemoteSnapshot(snap: RemotePlayerSnapshot) {
        val now = System.currentTimeMillis()
        if (snap.positionMs != null) {
            externalClockAnchorPosMs = snap.positionMs
            externalClockAnchorWallMs = now
        }

        val incomingTrack = snap.track
        if (incomingTrack == null) {
            _state.update { s ->
                s.copy(
                    isPlaying = snap.isPlaying ?: s.isPlaying,
                    positionMs = snap.positionMs ?: s.positionMs,
                    durationMs = snap.durationMs?.takeIf { it > 0L } ?: s.durationMs,
                )
            }
            bumpClockSyncEpoch()
            return
        }

        stopMediaPlayer()
        val prevTrack = _state.value.currentTrack
        val trackChanged = prevTrack?.id != incomingTrack.id
        val parsedInline = snap.rawLyrics?.let {
            LyricParser.parse(it, snap.lyricFormatHint, snap.durationMs ?: incomingTrack.durationMs)
        }
        val preserveCachedCover = !trackChanged &&
            prevTrack?.coverUrl?.startsWith("https://appassets.androidplatform.net/covers/") == true
        val resolvedTrack = if (preserveCachedCover) {
            incomingTrack.copy(coverUrl = prevTrack?.coverUrl)
        } else {
            incomingTrack
        }

        val savedTrackOffset = libraryPersistence?.getTrackLyricOffsetMs(resolvedTrack.id) ?: 0L
        _state.update { s ->
            s.copy(
                currentTrack = resolvedTrack,
                playingSourceTile = if (trackChanged) trackOriginTiles[resolvedTrack.id] else s.playingSourceTile,
                isExternalStageDriven = true,
                isPlaying = snap.isPlaying ?: s.isPlaying,
                positionMs = snap.positionMs ?: if (trackChanged) 0L else s.positionMs,
                durationMs = (snap.durationMs ?: incomingTrack.durationMs).coerceAtLeast(1000L),
                visualConfig = if (trackChanged) s.visualConfig.copy(lyricOffsetMs = savedTrackOffset) else s.visualConfig,
                parsedLyrics = when {
                    parsedInline != null && parsedInline.isNotEmpty() -> parsedInline
                    trackChanged -> emptyList()
                    else -> s.parsedLyrics
                },
                isPureMusicTrack = when {
                    parsedInline != null && parsedInline.isNotEmpty() -> LyricSanitizer.isPureMusicLines(parsedInline)
                    trackChanged -> false
                    else -> s.isPureMusicTrack
                },
                lyricFormatLabel = when {
                    parsedInline != null && parsedInline.isNotEmpty() -> LyricParser.detectFormat(snap.rawLyrics ?: "")
                    trackChanged -> "同步中"
                    else -> s.lyricFormatLabel
                },
            )
        }
        bumpClockSyncEpoch()

        val st = _state.value.stageState
        if (parsedInline.isNullOrEmpty() && (trackChanged || _state.value.parsedLyrics.isEmpty())) {
            activeLyricFetchJob?.cancel()
            activeLyricFetchJob = scope.launch {
                val delays = listOf(0L, 700L, 1600L)
                for (waitMs in delays) {
                    if (waitMs > 0L) delay(waitMs)
                    if (_state.value.currentTrack?.id != incomingTrack.id) return@launch
                    val liveRes = stageClient.fetchLiveDesktopLyrics(st.baseUrl)
                    val lines = liveRes.getOrNull().orEmpty()
                    if (lines.isNotEmpty()) {
                        val isWordByWord = lines.any { it.syllables.size > 1 }
                        _state.update { s ->
                            if (s.currentTrack?.id == incomingTrack.id) {
                                s.copy(
                                    parsedLyrics = lines,
                                    lyricFormatLabel = if (isWordByWord) "PC 逐字" else "PC 歌词",
                                )
                            } else {
                                s
                            }
                        }
                        return@launch
                    }
                }
                if (_state.value.currentTrack?.id != incomingTrack.id) return@launch
                val fallback = LrcLibClient.searchSyncedLyrics(incomingTrack.title, incomingTrack.artist)
                if (!fallback.isNullOrBlank() && _state.value.currentTrack?.id == incomingTrack.id) {
                    val p = LyricParser.parse(fallback, durationMs = incomingTrack.durationMs)
                    _state.update {
                        it.copy(parsedLyrics = p, lyricFormatLabel = LyricParser.detectFormat(fallback))
                    }
                }
            }
        }

        val ctx = appContext
        val remoteCover = incomingTrack.coverUrl
        if (ctx != null && !preserveCachedCover && !remoteCover.isNullOrBlank()) {
            activeCoverCacheJob?.cancel()
            activeCoverCacheJob = scope.launch {
                val sameOriginUrl = stageClient.cacheRemoteCoverToSameOrigin(ctx, st.baseUrl, remoteCover)
                if (!sameOriginUrl.isNullOrBlank()) {
                    _state.update { s ->
                        val cur = s.currentTrack
                        if (cur != null && cur.id == incomingTrack.id && cur.coverUrl != sameOriginUrl) {
                            s.copy(currentTrack = cur.copy(coverUrl = sameOriginUrl))
                        } else {
                            s
                        }
                    }
                }
            }
        }
    }

    fun updateSubsonicConfig(serverUrl: String, username: String, password: String) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("sub_url", serverUrl.trim())
            ?.putString("sub_user", username.trim())
            ?.putString("sub_pass", password.trim())
            ?.apply()
        if (serverUrl.trim().isNotBlank()) {
            sourceRegistry?.promoteSourceIfConfigured(MusicSourceType.NAVIDROME_SUBSONIC)
            syncRegistryStateToUi()
        }
        _state.update {
            it.copy(
                subsonicConfig = it.subsonicConfig.copy(
                    serverUrl = serverUrl.trim(),
                    username = username.trim(),
                    password = password,
                )
            )
        }
    }

    fun connectSubsonic() {
        val cfg = _state.value.subsonicConfig
        if (cfg.serverUrl.isBlank()) {
            _state.update {
                it.copy(subsonicConfig = it.subsonicConfig.copy(statusMessage = "请先填入 Navidrome / Subsonic 地址"))
            }
            return
        }
        scope.launch {
            _state.update { it.copy(subsonicConfig = it.subsonicConfig.copy(statusMessage = "正在连接 Navidrome…")) }
            val res = subsonicClient.pingAndLoadRandom(cfg)
            res.onSuccess { list ->
                subsonicTracks = list
                sourceRegistry?.setRunState(MusicSourceType.NAVIDROME_SUBSONIC, SourceRunState.ENABLED)
                syncRegistryStateToUi()
                _state.update {
                    it.copy(
                        subsonicConfig = it.subsonicConfig.copy(
                            connected = true,
                            statusMessage = "已连接，加载随机曲库 ${list.size} 首",
                        ),
                        tracks = if (it.currentSource == MusicSourceType.NAVIDROME_SUBSONIC) list else it.tracks,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        subsonicConfig = it.subsonicConfig.copy(
                            connected = false,
                            statusMessage = "连接失败：${err.message}",
                        )
                    )
                }
            }
        }
    }

    fun refreshLocalMusic(silent: Boolean = false) {
        val ctx = appContext ?: return
        scope.launch {
            val found = LocalDeviceMusicScanner.scan(ctx)
            localTracks = found
            _state.update { s ->
                val isLocalView = s.currentSource == MusicSourceType.LOCAL_DEVICE &&
                    s.exploreCategory !in listOf(ExploreCategory.LIKED, ExploreCategory.PINNED, ExploreCategory.RECENT)
                val nextBanner = when {
                    isLocalView && found.isEmpty() -> EMPTY_BANNER_LOCAL
                    isLocalView && !silent -> "已扫描头显本地曲目 ${found.size} 首"
                    !silent -> "已扫描头显本地曲目 ${found.size} 首"
                    isLocalView && found.isNotEmpty() -> clearIfEmptySourceBanner(s.statusBanner)
                    else -> s.statusBanner
                }
                s.copy(
                    tracks = if (s.currentSource == MusicSourceType.LOCAL_DEVICE) found else s.tracks,
                    exploreTiles = if (isLocalView) buildFallbackTilesFromTracks(MusicSourceType.LOCAL_DEVICE, found) else s.exploreTiles,
                    isLoadingExplore = if (isLocalView) false else s.isLoadingExplore,
                    statusBanner = nextBanner,
                )
            }
            // Background online cover matching for coverless local tracks (capped at 12 per scan)
            val needCovers = found.filter { it.coverUrl.isNullOrBlank() }.take(12)
            if (needCovers.isNotEmpty()) {
                scope.launch {
                    for (item in needCovers) {
                        val matched = resolveOnlineCoverForLocalTrack(ctx, item)
                        if (!matched.isNullOrBlank()) {
                            applyResolvedLocalCover(item.id, matched)
                        }
                    }
                }
            }
        }
    }

    fun getLocalMusicDirectoryPath(): String {
        val ctx = appContext ?: return "Android/data/io.github.chitius.foliaspace/files/Music/FoliaSpace"
        return LocalDeviceMusicScanner.getPrimaryLocalDir(ctx).absolutePath
    }

    // --- v1.1 Chrome Theme, Subtitle/Sanitizer Toggles, Manual Lyric Search, Artist View & Custom Playlists ---

    fun setChromeThemeMode(mode: ChromeThemeMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("chrome_theme_mode", mode.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(chromeThemeMode = mode)) }
        showTransientBanner("界面外观主题：${mode.displayName}")
    }

    fun cycleChromeThemeMode() {
        setChromeThemeMode(_state.value.visualConfig.chromeThemeMode.next())
    }

    fun toggleChromeThemeMode() {
        setChromeThemeMode(_state.value.visualConfig.chromeThemeMode.next())
    }

    fun setShowTranslation(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("show_translation", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showTranslation = enabled)) }
        showTransientBanner(if (enabled) "歌词中文译文：已显示" else "歌词中文译文：已隐藏")
    }

    fun setShowPhonetic(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("show_phonetic", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showPhonetic = enabled)) }
        showTransientBanner(if (enabled) "歌词音译/罗马音：已显示" else "歌词音译/罗马音：已隐藏")
    }

    fun setShowHarmonySubtitle(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("show_harmony_subtitle", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showHarmonySubtitle = enabled)) }
        showTransientBanner(if (enabled) "顶部伴唱/和声字幕：已显示" else "顶部伴唱/和声字幕：已隐藏")
    }

    fun setShowNowPlayingCard(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("show_now_playing_card", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showNowPlayingCard = enabled)) }
        showTransientBanner(if (enabled) "切歌报幕卡片：已开启" else "切歌报幕卡片：已关闭")
    }

    fun setHandwritingEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_handwriting_enabled", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(handwritingEnabled = enabled)) }
        showTransientBanner(if (enabled) "汉字笔顺手写生成：已开启" else "汉字笔顺手写生成：已关闭")
    }

    fun setMirrorLayoutEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_mirror_layout_enabled", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(mirrorLayoutEnabled = enabled)) }
        showTransientBanner(if (enabled) "左右镜像构图：已开启" else "左右镜像构图：已恢复默认")
    }

    fun setPendoloHubView(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_pendolo_hub_view", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(pendoloHubView = enabled)) }
        showTransientBanner(if (enabled) "时计轮轴俯视视角：已开启" else "时计轮轴俯视视角：已关闭")
    }

    fun setFilmPostProcessEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_film_post_process", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(filmPostProcessEnabled = enabled)) }
        showTransientBanner(if (enabled) "胶片颗粒与转场后处理：已开启" else "胶片颗粒与转场后处理：已关闭")
    }

    fun setMetaphorNegative(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_metaphor_negative", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(metaphorNegative = enabled)) }
        showTransientBanner(if (enabled) "隐喻胶片负片：已开启" else "隐喻胶片正片：已切换")
    }

    fun setMachiScene(preset: MachiScenePreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_machi_scene", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiScene = preset)) }
        showTransientBanner("町景街区：${preset.displayName}")
    }

    fun setMachiWeather(preset: MachiWeatherPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_machi_weather", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiWeather = preset)) }
        showTransientBanner("町景天气：${preset.displayName}")
    }

    fun setNebbiaScene(preset: NebbiaScenePreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_nebbia_scene", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nebbiaScene = preset)) }
        showTransientBanner("雾笺玻璃景致：${preset.displayName}")
    }

    fun setTuneScene(preset: TuneScenePreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_tune_scene", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(tuneScene = preset)) }
        showTransientBanner("调谐远景：${preset.displayName}")
    }

    fun setTuneCharacter(preset: TuneCharacterPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_tune_character", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(tuneCharacter = preset)) }
        showTransientBanner("调谐律动角色：${preset.displayName}")
    }

    fun setTiltColorPreset(preset: TiltColorPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_tilt_color", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(tiltColorPreset = preset)) }
        showTransientBanner("倾诉撞色：${preset.displayName}")
    }

    fun setHanabiColorPreset(preset: HanabiColorPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_hanabi_color", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(hanabiColorPreset = preset)) }
        showTransientBanner("花火配色：${preset.displayName}")
    }

    fun setMonetPortraitStyle(style: MonetPortraitStyle) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_monet_portrait_style", style.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetPortraitStyle = style)) }
        showTransientBanner("莫奈肖像画框：${style.displayName}")
    }

    fun setStageFollowsChromeTheme(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("stage_follows_chrome_theme", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(stageFollowsChromeTheme = enabled)) }
        showTransientBanner(if (enabled) "舞台配色跟随外观：已开启" else "舞台配色跟随外观：已关闭（固定深色舞台）")
    }

    fun setNomandOriginalColors(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("nomand_original_colors", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nomandOriginalColors = enabled)) }
        showTransientBanner(if (enabled) "漫游保留封面原色：已开启" else "漫游保留封面原色：已关闭")
    }

    fun setSoraBlank(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("sora_blank", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(soraBlank = enabled)) }
        showTransientBanner(if (enabled) "空·纯静背景：已开启" else "空·纯静背景：已关闭")
    }

    fun setLyricFontStyle(style: LyricFontStyle) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_lyric_font_style", style.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(lyricFontStyle = style)) }
        showTransientBanner("歌词字体风格：${style.displayName}")
    }

    fun setAnimationIntensity(intensity: LyricAnimationIntensity) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_animation_intensity", intensity.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(animationIntensity = intensity)) }
        showTransientBanner("动画律动强度：${intensity.displayName}")
    }

    fun setLumiereTrailsEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_lumiere_trails", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(lumiereTrailsEnabled = enabled)) }
    }

    fun setLumiereColorMix(preset: LumiereColorMixPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_lumiere_color_mix", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(lumiereColorMix = preset)) }
        showTransientBanner("绘光混色：${preset.displayName}")
    }

    fun setCappellaAvatarSource(source: CappellaAvatarSource) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_cappella_avatar", source.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(cappellaAvatarSource = source)) }
        showTransientBanner("群唱头像来源：${source.displayName}")
    }

    fun setCappellaShowEmoji(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_cappella_emoji", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(cappellaShowEmoji = enabled)) }
    }

    fun setMachiTimeOfDay(preset: MachiTimePreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_machi_time", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiTimeOfDay = preset)) }
        showTransientBanner("町景时段：${preset.displayName}")
    }

    fun setMachiMotionEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_machi_motion", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiMotionEnabled = enabled)) }
    }

    fun setNebbiaAppear(preset: NebbiaAppearPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_nebbia_appear", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nebbiaAppear = preset)) }
        showTransientBanner("雾笺出现方式：${preset.displayName}")
    }

    fun setNebbiaFade(preset: NebbiaFadePreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_nebbia_fade", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nebbiaFade = preset)) }
        showTransientBanner("雾笺消散方式：${preset.displayName}")
    }

    fun setMetaphorFlipPaperInk(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_metaphor_flip_paper_ink", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(metaphorFlipPaperInk = enabled)) }
    }

    fun setMetaphorTransitionsEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_metaphor_transitions", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(metaphorTransitionsEnabled = enabled)) }
    }

    fun setTemperaColorMode(mode: TemperaColorMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_tempera_color", mode.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(temperaColorMode = mode)) }
        showTransientBanner("凝彩色彩模式：${mode.displayName}")
    }

    fun setTemperaWholeLine(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_tempera_whole_line", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(temperaWholeLine = enabled)) }
    }

    fun setFumeTrackingMode(mode: FumeTrackingMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_fume_tracking", mode.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(fumeTrackingMode = mode)) }
        showTransientBanner("浮名镜头追焦：${mode.displayName}")
    }

    fun setFumeShowPrintMarks(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_fume_print_marks", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(fumeShowPrintMarks = enabled)) }
    }

    fun setCladdaghShowAxisLine(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_claddagh_axis_line", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(claddaghShowAxisLine = enabled)) }
    }

    fun setClassicWordRotation(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_classic_word_rotation", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(classicWordRotation = enabled)) }
    }

    fun setPartitaShowGuideLines(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_partita_guide_lines", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(partitaShowGuideLines = enabled)) }
    }

    fun setSonnetShowGuide(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_sonnet_guide", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(sonnetShowGuide = enabled)) }
    }

    fun setMonetShowPortrait(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_monet_show_portrait", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetShowPortrait = enabled)) }
    }

    fun setMonetAudioVis(preset: MonetAudioVisPreset) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_monet_audio_vis", preset.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetAudioVis = preset)) }
        showTransientBanner("莫奈音频波形：${preset.displayName}")
    }

    /**
     * Resolves and plays a real online classic track with authentic album cover art,
     * playable stream URL (preferring full-length non-trial streams), and synced/word-by-word lyrics,
     * then seeks onto an active sung vocal verse so verification screenshots never rely on synthetic demo placeholders.
     */
    fun playRealTrackByQuery(
        query: String? = null,
        preferBilingual: Boolean = false,
        seekSec: Int = -1,
    ) {
        val ctx = appContext ?: return
        val candidateQueries = when {
            !query.isNullOrBlank() -> listOf(query.trim())
            preferBilingual -> listOf(
                "First Love 宇多田光",
                "Fly Me To The Moon Frank Sinatra",
                "Lemon 米津玄师",
                "My Heart Will Go On Celine Dion",
            )
            else -> listOf(
                "平凡之路 朴树",
                "光年之外 邓紫棋",
                "但愿人长久 王菲",
                "演员 薛之谦",
                "红豆 王菲",
            )
        }
        scope.launch {
            val quality = _state.value.audioQuality
            var chosenTrack: TrackItem? = null
            var chosenQueue: List<TrackItem> = emptyList()
            var fallbackTrialTrack: TrackItem? = null
            var fallbackTrialQueue: List<TrackItem> = emptyList()

            outer@ for (q in candidateQueries) {
                val kgHits = kugouClient.searchSongs(ctx, q, limit = 8)
                    .getOrDefault(emptyList())
                    .filter { !it.coverUrl.isNullOrBlank() }
                val qqHits = qqClient.searchSongs(ctx, q, limit = 8)
                    .getOrDefault(emptyList())
                    .filter { !it.coverUrl.isNullOrBlank() }
                val merged = (kgHits.take(4) + qqHits.take(4))
                for (hit in merged) {
                    when (hit.sourceType) {
                        MusicSourceType.KUGOU_MUSIC -> {
                            val stream = kugouClient.resolveAudioStream(ctx, hit, quality).getOrNull()
                            if (stream != null && stream.url.isNotBlank()) {
                                val lyrics = kugouClient.fetchLyrics(hit).getOrNull()?.second.orEmpty()
                                val hasRichLyrics = lyrics.size >= 8 && !LyricSanitizer.isPureMusicLines(lyrics)
                                val ready = hit.copy(audioUrl = stream.url, httpHeaders = emptyMap())
                                if (!stream.isFreeTrial && hasRichLyrics) {
                                    chosenTrack = ready
                                    chosenQueue = kgHits.ifEmpty { listOf(ready) }
                                    break@outer
                                } else if (fallbackTrialTrack == null && hasRichLyrics) {
                                    fallbackTrialTrack = ready
                                    fallbackTrialQueue = kgHits.ifEmpty { listOf(ready) }
                                }
                            }
                        }
                        MusicSourceType.QQ_MUSIC -> {
                            val url = qqClient.resolveAudioUrl(ctx, hit.sourceRef, hit.mediaMid, quality).getOrNull()
                            if (!url.isNullOrBlank()) {
                                val lyrics = qqClient.fetchLyrics(
                                    ctx = ctx,
                                    numericSongId = hit.numericSongId,
                                    songMid = hit.sourceRef,
                                    title = hit.title,
                                    artist = hit.artist,
                                    album = hit.album,
                                    durationMs = hit.durationMs,
                                ).getOrNull()?.first.orEmpty()
                                val hasRichLyrics = lyrics.size >= 8 && !LyricSanitizer.isPureMusicLines(lyrics)
                                val ready = hit.copy(audioUrl = url)
                                if (hasRichLyrics) {
                                    chosenTrack = ready
                                    chosenQueue = qqHits.ifEmpty { listOf(ready) }
                                    break@outer
                                } else if (fallbackTrialTrack == null) {
                                    fallbackTrialTrack = ready
                                    fallbackTrialQueue = qqHits.ifEmpty { listOf(ready) }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            val finalTrack = chosenTrack ?: fallbackTrialTrack
            if (finalTrack == null) {
                Log.w(TAG, "playRealTrackByQuery found no playable real track for queries=$candidateQueries")
                return@launch
            }
            val finalQueue = if (chosenTrack != null) chosenQueue else fallbackTrialQueue
            syncActiveQueue(finalQueue)
            playTrack(
                track = finalTrack,
                autoStart = true,
                morphToStage = false,
                initialPositionMs = 0L,
            )

            // Wait up to 4.5s for MediaPlayer preparation + real QRC/KRC/AMLL TTML lyric resolution, then seek to an active verse!
            repeat(18) {
                delay(250L)
                if (_state.value.currentTrack?.id != finalTrack.id) return@launch
                if (_state.value.parsedLyrics.size >= 6 && !_state.value.isAudioBuffering) return@repeat
            }
            val cur = _state.value
            if (cur.currentTrack?.id != finalTrack.id) return@launch
            val safeDur = cur.durationMs.coerceAtLeast(10_000L)
            val targetMs = if (seekSec > 0) {
                (seekSec * 1000L).coerceIn(1000L, (safeDur - 3000L).coerceAtLeast(1000L))
            } else {
                val bestLine = cur.parsedLyrics.firstOrNull { line ->
                    line.startMs in 14_000L..(safeDur - 8_000L).coerceAtLeast(15_000L) &&
                        line.text.trim().length >= 4 &&
                        (!preferBilingual || !line.translation.isNullOrBlank())
                } ?: cur.parsedLyrics.firstOrNull { line ->
                    line.startMs in 8_000L..(safeDur - 6_000L).coerceAtLeast(9_000L) &&
                        line.text.trim().length >= 3
                }
                ((bestLine?.startMs ?: 18_000L) + 650L).coerceIn(1000L, (safeDur - 3000L).coerceAtLeast(1000L))
            }
            seekTo(targetMs)
        }
    }

    private fun commitResolvedLyricsForCurrentTrack(
        trackId: String,
        rawLines: List<LyricLine>,
        formatLabel: String,
    ) {
        if (_state.value.currentTrack?.id != trackId) return
        rawCurrentTrackLyrics = rawLines
        val pureMusic = LyricSanitizer.isPureMusicLines(rawLines)
        val sanitized = LyricSanitizer.sanitize(
            rawLines,
            enabled = _state.value.visualConfig.filterLyricCredits,
        )
        _state.update {
            it.copy(
                parsedLyrics = sanitized,
                isPureMusicTrack = pureMusic,
                lyricFormatLabel = if (pureMusic) "纯音乐" else formatLabel,
            )
        }
        bumpClockSyncEpoch()
        syncAiThemeForCurrentTrack(triggerAutoIfEligible = true)
    }

    fun setFilterLyricCredits(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("filter_lyric_credits", enabled)
            ?.apply()
        val reprojected = if (rawCurrentTrackLyrics.isNotEmpty()) {
            LyricSanitizer.sanitize(rawCurrentTrackLyrics, enabled = enabled)
        } else {
            _state.value.parsedLyrics
        }
        _state.update {
            it.copy(
                parsedLyrics = reprojected,
                visualConfig = it.visualConfig.copy(filterLyricCredits = enabled),
            )
        }
        bumpClockSyncEpoch()
        showTransientBanner(if (enabled) "歌词首尾杂讯净化：已开启" else "歌词首尾杂讯净化：已关闭")
    }

    fun updateLyricSearchQuery(query: String) {
        _state.update { it.copy(lyricSearchQuery = query) }
    }

    fun searchLyricCandidates(customQuery: String? = null) {
        val s = _state.value
        val track = s.currentTrack
        val effectiveQuery = (customQuery ?: s.lyricSearchQuery).trim().ifBlank {
            listOfNotNull(track?.title, track?.artist).joinToString(" ").trim()
        }
        if (effectiveQuery.isBlank()) {
            showTransientBanner("请输入要搜索的歌曲名或歌手名")
            return
        }
        activeLyricSearchJob?.cancel()
        _state.update { it.copy(lyricSearchQuery = effectiveQuery, isSearchingLyrics = true) }
        activeLyricSearchJob = scope.launch {
            val found = UnifiedLyricSearchService.searchCandidates(
                ctx = appContext,
                query = effectiveQuery,
                durationMsHint = track?.durationMs ?: 0L,
                allowQq = canUseSourceForRescueOrMatching(MusicSourceType.QQ_MUSIC),
                allowKuGou = canUseSourceForRescueOrMatching(MusicSourceType.KUGOU_MUSIC),
                allowAmll = true,
                allowLrcLib = true,
            )
            _state.update {
                it.copy(
                    isSearchingLyrics = false,
                    lyricCandidates = found,
                    statusBanner = if (found.isEmpty()) "未找到「$effectiveQuery」的候选歌词" else "找到 ${found.size} 个歌词候选版本",
                )
            }
        }
    }

    fun applyLyricCandidate(candidate: LyricCandidate) {
        val track = _state.value.currentTrack ?: return
        val parsed = LyricParser.parse(candidate.rawLyrics, durationMs = track.durationMs)
        if (parsed.isEmpty()) {
            showTransientBanner("所选歌词内容为空，请尝试其他候选")
            return
        }
        activeLyricFetchJob?.cancel()
        libraryPersistence?.setBoundLyric(
            BoundLyricRecord(
                trackId = track.id,
                providerLabel = candidate.providerLabel,
                formatLabel = candidate.formatLabel,
                rawLyrics = candidate.rawLyrics,
            ),
        )
        rawCurrentTrackLyrics = parsed
        val pureMusic = LyricSanitizer.isPureMusicLines(parsed)
        val sanitized = LyricSanitizer.sanitize(
            parsed,
            enabled = _state.value.visualConfig.filterLyricCredits,
        )
        _state.update {
            it.copy(
                parsedLyrics = sanitized,
                isPureMusicTrack = pureMusic,
                lyricFormatLabel = if (pureMusic) "纯音乐" else "${candidate.providerLabel} · ${candidate.formatLabel}",
                hasBoundCustomLyric = true,
            )
        }
        bumpClockSyncEpoch()
        syncAiThemeForCurrentTrack(triggerAutoIfEligible = true)
        showTransientBanner("已为「${track.title}」永久绑定 ${candidate.providerLabel} (${candidate.formatLabel}) 歌词")
    }

    fun clearBoundLyricForCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        libraryPersistence?.clearBoundLyric(track.id)
        _state.update { it.copy(hasBoundCustomLyric = false) }
        playTrack(
            track = track,
            autoStart = _state.value.isPlaying,
            morphToStage = _state.value.surfaceMode == StudioSurfaceMode.ORIGINAL_PLAYER_STAGE,
            initialPositionMs = sampleExactPlaybackPositionMs(),
            recordHistory = false,
        )
        showTransientBanner("已恢复「${track.title}」自动歌词匹配")
    }

    fun openArtistHotSongs(
        artistName: String? = null,
        preferredSource: MusicSourceType? = null,
    ) {
        val ctx = appContext ?: return
        val s = _state.value
        val rawArtist = (artistName ?: s.currentTrack?.artist).orEmpty()
            .split("/", "、", "&", "feat.", "Feat.")
            .firstOrNull()
            ?.trim()
            .orEmpty()
        if (rawArtist.isBlank() || rawArtist == "未知艺人") {
            showTransientBanner("当前歌曲暂无可检索的歌手信息")
            return
        }
        val targetSource = preferredSource
            ?: s.currentTrack?.sourceType?.takeIf {
                it in listOf(MusicSourceType.QQ_MUSIC, MusicSourceType.KUGOU_MUSIC, MusicSourceType.NETEASE_CLOUD) &&
                    canUseSourceForRescueOrMatching(it)
            }
            ?: s.currentSource.takeIf {
                it in listOf(MusicSourceType.QQ_MUSIC, MusicSourceType.KUGOU_MUSIC, MusicSourceType.NETEASE_CLOUD)
            }
            ?: MusicSourceType.QQ_MUSIC

        val placeholderTile = PlaylistTile(
            id = "artist_${targetSource.name}_$rawArtist",
            sourceType = targetSource,
            title = "$rawArtist · 热门单曲",
            subtitle = "歌手精选 · ${targetSource.shortLabel}",
            coverUrl = s.currentTrack?.coverUrl,
            trackCount = 0,
            accentColorHex = s.currentTrack?.paletteHint?.accentHex ?: 0xFF70D6FF,
            isFeaturedFrontLayer = true,
        )
        expandedTileJob?.cancel()
        _state.update {
            it.copy(
                surfaceMode = StudioSurfaceMode.SPATIAL_EXPLORE_WALL,
                expandedTile = placeholderTile,
                expandedTileTracks = emptyList(),
                isLoadingExpandedTile = true,
            )
        }
        expandedTileJob = scope.launch {
            val found = when (targetSource) {
                MusicSourceType.QQ_MUSIC -> qqClient.searchSongs(ctx, rawArtist, limit = 30).getOrDefault(emptyList())
                MusicSourceType.KUGOU_MUSIC -> kugouClient.searchSongs(ctx, rawArtist, limit = 30).getOrDefault(emptyList())
                MusicSourceType.NETEASE_CLOUD -> netEaseClient.searchSongs(ctx, rawArtist, limit = 30).getOrDefault(emptyList())
                else -> localTracks.filter { it.artist.contains(rawArtist, ignoreCase = true) }
            }.ifEmpty {
                localTracks.filter { it.artist.contains(rawArtist, ignoreCase = true) }
            }
            val updatedTile = placeholderTile.copy(
                trackCount = found.size,
                coverUrl = found.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl ?: placeholderTile.coverUrl,
                preloadedTracks = found,
            )
            _state.update { cur ->
                if (cur.expandedTile?.id == placeholderTile.id) {
                    cur.copy(
                        expandedTile = updatedTile,
                        expandedTileTracks = found,
                        isLoadingExpandedTile = false,
                        statusBanner = if (found.isEmpty()) "未检索到「$rawArtist」的相关曲目" else "已展开歌手「$rawArtist」热门单曲 ${found.size} 首",
                    )
                } else {
                    cur
                }
            }
        }
    }

    fun createCustomPlaylist(name: String, initialTrack: TrackItem? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            showTransientBanner("请输入自建歌单名称")
            return
        }
        val library = libraryPersistence
        if (library != null) {
            library.createCustomPlaylist(trimmed, initialTrack)
            syncLibraryStateToUi()
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.PINNED, ExploreCategory.LIKED)) {
                refreshExploreWall()
            }
        } else {
            val created = CustomUserPlaylist(
                id = "pl_${System.currentTimeMillis()}",
                name = trimmed,
                tracks = listOfNotNull(initialTrack),
            )
            _state.update { it.copy(customPlaylists = listOf(created) + it.customPlaylists) }
        }
        showTransientBanner(
            if (initialTrack != null) "已创建歌单「$trimmed」并加入「${initialTrack.title}」"
            else "已创建自建歌单「$trimmed」",
        )
    }

    fun renameCustomPlaylist(playlistId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val library = libraryPersistence
        if (library != null) {
            library.renameCustomPlaylist(playlistId, trimmed)
            syncLibraryStateToUi()
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.PINNED, ExploreCategory.LIKED)) {
                refreshExploreWall()
            }
        }
        showTransientBanner("已重命名歌单为「$trimmed」")
    }

    fun deleteCustomPlaylist(playlistId: String) {
        val library = libraryPersistence
        if (library != null) {
            library.deleteCustomPlaylist(playlistId)
            if (_state.value.expandedTile?.id == "custom_pl_$playlistId") {
                closeExpandedTile()
            }
            syncLibraryStateToUi()
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.PINNED, ExploreCategory.LIKED)) {
                refreshExploreWall()
            }
        }
        showTransientBanner("已删除自建歌单")
    }

    fun addTrackToCustomPlaylist(playlistId: String, track: TrackItem) {
        val library = libraryPersistence
        if (library != null) {
            val added = library.addTrackToCustomPlaylist(playlistId, track)
            syncLibraryStateToUi()
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.PINNED, ExploreCategory.LIKED)) {
                refreshExploreWall()
            }
            showTransientBanner(
                if (added) "已将「${track.title}」加入自建歌单"
                else "「${track.title}」已在该歌单中",
            )
        }
    }

    fun removeTrackFromCustomPlaylist(playlistId: String, trackId: String) {
        val library = libraryPersistence ?: return
        if (library.removeTrackFromCustomPlaylist(playlistId, trackId)) {
            syncLibraryStateToUi()
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.PINNED, ExploreCategory.LIKED)) {
                refreshExploreWall()
            }
            showTransientBanner("已从自建歌单移出曲目")
        }
    }

    private fun resolveCandidateBackupFiles(ctx: Context): List<File> {
        @Suppress("DEPRECATION")
        val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val publicFile = dlDir?.let { File(File(it, "FoliaSpace"), "library-backup.json") }
        val appExternalFile = ctx.getExternalFilesDir("Backups")?.let { File(it, "library-backup.json") }
        val internalFile = File(File(ctx.filesDir, "backups"), "library-backup.json")
        return listOfNotNull(publicFile, appExternalFile, internalFile).distinctBy { it.absolutePath }
    }

    fun getLibraryBackupFilePath(): String {
        val ctx = appContext ?: return "Download/FoliaSpace/library-backup.json"
        return resolveCandidateBackupFiles(ctx).firstOrNull()?.absolutePath ?: "Download/FoliaSpace/library-backup.json"
    }

    fun exportLibraryBackupToDownloads() {
        val ctx = appContext ?: return
        val library = libraryPersistence ?: return
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val candidates = resolveCandidateBackupFiles(ctx)
                var firstSuccess: File? = null
                var lastErr: Throwable? = null
                for (target in candidates) {
                    val r = library.exportBackupToFile(target)
                    if (r.isSuccess) {
                        if (firstSuccess == null) firstSuccess = r.getOrNull()
                    } else {
                        lastErr = r.exceptionOrNull()
                    }
                }
                if (firstSuccess != null) Result.success(firstSuccess)
                else Result.failure(lastErr ?: IllegalStateException("无法写入备份目录"))
            }
            result.onSuccess { savedFile ->
                val msg = "已导出备份至 ${savedFile.absolutePath}"
                _state.update { it.copy(lastBackupStatus = msg) }
                showTransientBanner("曲库备份已导出（含收藏/自建歌单/词偏绑定）")
            }.onFailure { err ->
                val msg = "导出失败：${err.message}"
                _state.update { it.copy(lastBackupStatus = msg) }
                showTransientBanner(msg)
            }
        }
    }

    fun importLibraryBackupFromDownloads() {
        val ctx = appContext ?: return
        val library = libraryPersistence ?: return
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val existing = resolveCandidateBackupFiles(ctx).firstOrNull { it.exists() && it.isFile && it.canRead() }
                    ?: return@withContext Result.failure(IllegalStateException("未找到 library-backup.json 备份文件"))
                library.importBackupFromFile(existing, merge = true)
            }
            result.onSuccess { summary ->
                syncLibraryStateToUi()
                if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.PINNED, ExploreCategory.LIKED)) {
                    refreshExploreWall()
                }
                val msg = "已恢复：收藏 ${summary.likedCount} 首 · 自建歌单 ${summary.customPlaylistCount} 个 · 已钉 ${summary.pinnedCount} 个"
                _state.update { it.copy(lastBackupStatus = msg) }
                showTransientBanner(msg)
            }.onFailure { err ->
                val msg = "恢复失败：${err.message}"
                _state.update { it.copy(lastBackupStatus = msg) }
                showTransientBanner(msg)
            }
        }
    }

    // --- AI Theme Generation & Local Cache (`folia_space_ai_themes.json`) ---

    fun updateAiThemeSettings(transform: (AiThemeSettings) -> AiThemeSettings) {
        val next = transform(_state.value.aiThemeSettings)
        _state.update { it.copy(aiThemeSettings = next) }
        persistAiThemeSettings(next)
    }

    fun applyAiProviderPreset(preset: AiProviderPreset) {
        updateAiThemeSettings { cur ->
            cur.copy(
                presetId = preset.id,
                protocol = preset.protocol,
                apiUrl = if (preset == AiProviderPreset.CUSTOM) cur.apiUrl else preset.baseUrl,
                model = if (preset == AiProviderPreset.CUSTOM) cur.model else preset.defaultModel,
            )
        }
    }

    private fun persistAiThemeSettings(s: AiThemeSettings) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("ai_protocol", s.protocol.id)
            ?.putString("ai_preset_id", s.presetId)
            ?.putString("ai_api_url", s.apiUrl.trim())
            ?.putString("ai_api_key", s.apiKey.trim())
            ?.putString("ai_model", s.model.trim())
            ?.putBoolean("ai_auto_generate", s.autoGenerateOnTrackChange)
            ?.putBoolean("ai_prefer_cached", s.preferCachedAiTheme)
            ?.apply()
    }

    fun testAiConnection() {
        val settings = _state.value.aiThemeSettings
        if (settings.apiKey.isBlank()) {
            _state.update {
                it.copy(
                    aiThemeStatus = AiThemeGenerationStatus.ERROR,
                    aiThemeStatusMessage = "请先填入 API Key 再测试连接",
                )
            }
            return
        }
        activeAiThemeJob?.cancel()
        _state.update {
            it.copy(
                aiThemeStatus = AiThemeGenerationStatus.TESTING_CONNECTION,
                aiThemeStatusMessage = "正在测试连接…",
            )
        }
        activeAiThemeJob = scope.launch {
            val res = aiThemeClient.testConnection(settings)
            res.onSuccess { msg ->
                _state.update {
                    it.copy(
                        aiThemeStatus = AiThemeGenerationStatus.IDLE,
                        aiThemeStatusMessage = msg,
                    )
                }
                showTransientBanner(msg)
            }.onFailure { err ->
                val msg = err.message ?: "连接失败"
                _state.update {
                    it.copy(
                        aiThemeStatus = AiThemeGenerationStatus.ERROR,
                        aiThemeStatusMessage = msg,
                    )
                }
            }
        }
    }

    fun generateAiThemeForCurrentTrack(
        forceRegenerate: Boolean = false,
        isAuto: Boolean = false,
    ) {
        val snapshot = _state.value
        val targetTrack = snapshot.currentTrack ?: return
        val targetTrackId = targetTrack.id
        val cache = aiThemeCache

        if (!forceRegenerate && cache != null) {
            val cached = cache.getTheme(targetTrack)
            if (cached != null) {
                _state.update {
                    it.copy(
                        activeSongAiTheme = cached,
                        aiThemeActiveForCurrentTrack = true,
                        aiThemeStatus = AiThemeGenerationStatus.IDLE,
                        aiThemeStatusMessage = "已加载缓存「${cached.dark.name} / ${cached.light.name}」",
                        aiThemeCacheCount = cache.count(),
                    )
                }
                return
            }
        }

        val settings = snapshot.aiThemeSettings
        if (settings.apiKey.isBlank()) {
            if (!isAuto) {
                _state.update {
                    it.copy(
                        aiThemeStatus = AiThemeGenerationStatus.ERROR,
                        aiThemeStatusMessage = "请先在「设置 → AI 主题」填入 API Key，或使用免 Key 剪贴板导入",
                    )
                }
            }
            return
        }

        activeAiThemeJob?.cancel()
        val lyricsSnapshot = snapshot.parsedLyrics
        val pureSnapshot = snapshot.isPureMusicTrack
        _state.update {
            it.copy(
                aiThemeStatus = AiThemeGenerationStatus.GENERATING,
                aiThemeStatusMessage = "正在为《${targetTrack.title}》生成意境主题…",
            )
        }

        activeAiThemeJob = scope.launch {
            val result = aiThemeClient.generateDualTheme(
                settings = settings,
                track = targetTrack,
                lyrics = lyricsSnapshot,
                isPureMusic = pureSnapshot,
            )
            result.onSuccess { dual ->
                cache?.putTheme(targetTrack, dual)
                val newCount = cache?.count() ?: 0
                val stillCurrent = _state.value.currentTrack?.id == targetTrackId
                _state.update { s ->
                    if (!stillCurrent) {
                        s.copy(aiThemeCacheCount = newCount)
                    } else {
                        s.copy(
                            activeSongAiTheme = dual,
                            aiThemeActiveForCurrentTrack = true,
                            aiThemeStatus = AiThemeGenerationStatus.IDLE,
                            aiThemeStatusMessage = "已生成「${dual.dark.name} / ${dual.light.name}」",
                            aiThemeCacheCount = newCount,
                        )
                    }
                }
                if (stillCurrent) {
                    showTransientBanner("AI 主题已应用：${dual.dark.name} / ${dual.light.name}")
                }
            }.onFailure { err ->
                if (_state.value.currentTrack?.id == targetTrackId) {
                    val msg = err.message ?: "AI 主题生成失败"
                    _state.update {
                        it.copy(
                            aiThemeStatus = if (isAuto) AiThemeGenerationStatus.IDLE else AiThemeGenerationStatus.ERROR,
                            aiThemeStatusMessage = if (isAuto) null else msg,
                        )
                    }
                }
            }
        }
    }

    fun importAiThemeJsonForCurrentTrack(rawJson: String): Result<AiDualTheme> {
        val track = _state.value.currentTrack
            ?: return Result.failure(IllegalStateException("当前暂无正在播放的歌曲"))
        val parsed = AiThemeProtocol.parseAndSanitizeDualTheme(rawJson, defaultProvider = "手动导入")
        parsed.onSuccess { dual ->
            aiThemeCache?.putTheme(track, dual)
            val newCount = aiThemeCache?.count() ?: 0
            _state.update {
                it.copy(
                    activeSongAiTheme = dual,
                    aiThemeActiveForCurrentTrack = true,
                    aiThemeStatus = AiThemeGenerationStatus.IDLE,
                    aiThemeStatusMessage = "已导入「${dual.dark.name} / ${dual.light.name}」",
                    aiThemeCacheCount = newCount,
                )
            }
            showTransientBanner("已导入 AI 主题：${dual.dark.name} / ${dual.light.name}")
        }.onFailure { err ->
            val msg = err.message ?: "JSON 格式无效"
            _state.update {
                it.copy(
                    aiThemeStatus = AiThemeGenerationStatus.ERROR,
                    aiThemeStatusMessage = msg,
                )
            }
            showTransientBanner(msg)
        }
        return parsed
    }

    fun exportCurrentAiThemeJson(): String? =
        _state.value.activeSongAiTheme?.let { AiThemeProtocol.toJsonString(it, indentSpaces = 2) }

    fun buildCurrentTrackAiPrompt(): String? {
        val s = _state.value
        val track = s.currentTrack ?: return null
        return AiThemeProtocol.buildFullManualPrompt(
            track = track,
            lyrics = s.parsedLyrics,
            isPureMusic = s.isPureMusicTrack,
        )
    }

    fun setAiThemeActiveForCurrentTrack(active: Boolean) {
        _state.update { s ->
            val allow = active && s.activeSongAiTheme != null
            s.copy(aiThemeActiveForCurrentTrack = allow)
        }
    }

    fun deleteAiThemeForCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        aiThemeCache?.removeTheme(track)
        val newCount = aiThemeCache?.count() ?: 0
        _state.update {
            it.copy(
                activeSongAiTheme = null,
                aiThemeActiveForCurrentTrack = false,
                aiThemeStatus = AiThemeGenerationStatus.IDLE,
                aiThemeStatusMessage = "已清除当前歌曲 AI 主题",
                aiThemeCacheCount = newCount,
            )
        }
    }

    fun clearAllAiThemeCache() {
        aiThemeCache?.clearAll()
        autoAttemptedAiTrackIds.clear()
        _state.update {
            it.copy(
                activeSongAiTheme = null,
                aiThemeActiveForCurrentTrack = false,
                aiThemeStatus = AiThemeGenerationStatus.IDLE,
                aiThemeStatusMessage = "已清空全部 AI 主题缓存",
                aiThemeCacheCount = 0,
            )
        }
        showTransientBanner("已清空 AI 主题缓存")
    }

    private fun syncAiThemeForCurrentTrack(triggerAutoIfEligible: Boolean) {
        val s = _state.value
        val track = s.currentTrack ?: return
        val cached = aiThemeCache?.getTheme(track)
        if (cached != null) {
            _state.update {
                it.copy(
                    activeSongAiTheme = cached,
                    aiThemeActiveForCurrentTrack = s.aiThemeSettings.preferCachedAiTheme,
                    aiThemeStatus = AiThemeGenerationStatus.IDLE,
                    aiThemeStatusMessage = null,
                    aiThemeCacheCount = aiThemeCache?.count() ?: it.aiThemeCacheCount,
                )
            }
            return
        }

        _state.update {
            it.copy(
                activeSongAiTheme = null,
                aiThemeActiveForCurrentTrack = false,
                aiThemeStatus = AiThemeGenerationStatus.IDLE,
                aiThemeStatusMessage = null,
            )
        }

        if (triggerAutoIfEligible &&
            s.aiThemeSettings.autoGenerateOnTrackChange &&
            s.aiThemeSettings.apiKey.isNotBlank() &&
            !autoAttemptedAiTrackIds.contains(track.id) &&
            (s.isPureMusicTrack || s.parsedLyrics.isNotEmpty())
        ) {
            autoAttemptedAiTrackIds.add(track.id)
            while (autoAttemptedAiTrackIds.size > 200) {
                val eldest = autoAttemptedAiTrackIds.firstOrNull() ?: break
                autoAttemptedAiTrackIds.remove(eldest)
            }
            generateAiThemeForCurrentTrack(forceRegenerate = false, isAuto = true)
        }
    }

    // --- Tier 2 Pure-Frontend Folium Visual Mods ---

    fun setVisualModsEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("visual_mods_enabled", enabled)
            ?.apply {
                if (!enabled) {
                    remove("active_mod_visualizer_id")
                    remove("active_mod_background_id")
                }
            }
            ?.apply()
        _state.update { s ->
            s.copy(
                visualModsEnabled = enabled,
                installedVisualMods = visualModStore?.listInstalledMods() ?: s.installedVisualMods,
                activeModVisualizerId = if (enabled) s.activeModVisualizerId else null,
                activeModBackgroundId = if (enabled) s.activeModBackgroundId else null,
                foliumRegistry = if (enabled) s.foliumRegistry else FoliumRegistrySnapshot(),
            )
        }
        showTransientBanner(if (enabled) "已开启舞台视觉模组 (Folium)" else "已关闭舞台视觉模组")
    }

    fun installBuiltInFoliumSamples() {
        val store = visualModStore ?: return
        scope.launch {
            val installed = withContext(Dispatchers.IO) { store.installBuiltInSamples() }
            appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
                ?.putBoolean("visual_mods_enabled", true)
                ?.apply()
            _state.update {
                it.copy(
                    visualModsEnabled = true,
                    installedVisualMods = store.listInstalledMods(),
                )
            }
            showTransientBanner("已安装 ${installed.size} 个 Folium 舞台视觉样例模组")
        }
    }

    fun scanAndImportLocalVisualMods() {
        val ctx = appContext ?: return
        val store = visualModStore ?: return
        scope.launch {
            val results = withContext(Dispatchers.IO) {
                val dirs = listOfNotNull(
                    File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FoliaSpace/mods"),
                    ctx.getExternalFilesDir("mods"),
                )
                dirs.flatMap { store.scanAndImportFromExternalDir(it) }
            }
            val okCount = results.count { it.isSuccess }
            val failMsg = results.firstOrNull { it.isFailure }?.exceptionOrNull()?.message
            if (okCount > 0) {
                appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
                    ?.putBoolean("visual_mods_enabled", true)
                    ?.apply()
            }
            _state.update {
                it.copy(
                    visualModsEnabled = if (okCount > 0) true else it.visualModsEnabled,
                    installedVisualMods = store.listInstalledMods(),
                )
            }
            when {
                results.isEmpty() -> showTransientBanner("未在 Download/FoliaSpace/mods 中找到模组 .zip 或文件夹")
                okCount > 0 && failMsg == null -> showTransientBanner("已导入 $okCount 个舞台视觉模组")
                okCount > 0 -> showTransientBanner("已导入 $okCount 个模组，部分失败：$failMsg")
                else -> showTransientBanner("导入失败：${failMsg ?: "未知错误"}")
            }
        }
    }

    fun setVisualModEnabled(modId: String, enabled: Boolean) {
        val store = visualModStore ?: return
        store.setModEnabled(modId, enabled)
        _state.update { s ->
            val clearViz = !enabled && s.activeModVisualizerId?.startsWith("mod:$modId:") == true
            val clearBg = !enabled && s.activeModBackgroundId?.startsWith("mod:$modId:") == true
            if (clearViz || clearBg) {
                appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()?.apply {
                    if (clearViz) remove("active_mod_visualizer_id")
                    if (clearBg) remove("active_mod_background_id")
                }?.apply()
            }
            s.copy(
                installedVisualMods = store.listInstalledMods(),
                activeModVisualizerId = if (clearViz) null else s.activeModVisualizerId,
                activeModBackgroundId = if (clearBg) null else s.activeModBackgroundId,
            )
        }
    }

    fun uninstallVisualMod(modId: String) {
        val store = visualModStore ?: return
        val removed = store.uninstallMod(modId)
        if (!removed) return
        _state.update { s ->
            val clearViz = s.activeModVisualizerId?.startsWith("mod:$modId:") == true
            val clearBg = s.activeModBackgroundId?.startsWith("mod:$modId:") == true
            appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()?.apply {
                if (clearViz) remove("active_mod_visualizer_id")
                if (clearBg) remove("active_mod_background_id")
            }?.apply()
            s.copy(
                installedVisualMods = store.listInstalledMods(),
                foliumModParams = store.getAllParams(),
                activeModVisualizerId = if (clearViz) null else s.activeModVisualizerId,
                activeModBackgroundId = if (clearBg) null else s.activeModBackgroundId,
            )
        }
        showTransientBanner("已卸载模组：$modId")
    }

    fun selectModVisualizer(fullId: String?) {
        val clean = fullId?.trim()?.takeIf { it.isNotEmpty() }
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()?.apply {
            if (clean == null) remove("active_mod_visualizer_id")
            else putString("active_mod_visualizer_id", clean)
        }?.apply()
        _state.update { it.copy(activeModVisualizerId = clean) }
    }

    fun selectModBackground(fullId: String?) {
        val clean = fullId?.trim()?.takeIf { it.isNotEmpty() }
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()?.apply {
            if (clean == null) remove("active_mod_background_id")
            else putString("active_mod_background_id", clean)
        }?.apply()
        _state.update { it.copy(activeModBackgroundId = clean) }
    }

    fun setFoliumModParam(scope: String, key: String, value: String) {
        val store = visualModStore ?: return
        store.setParamValue(scope, key, value)
        _state.update { it.copy(foliumModParams = store.getAllParams()) }
    }

    fun resetFoliumModParams(scope: String) {
        val store = visualModStore ?: return
        store.resetParams(scope)
        _state.update { it.copy(foliumModParams = store.getAllParams()) }
    }

    fun updateFoliumRegistrySnapshot(rawJson: String) {
        val snapshot = FoliumVisualModStore.parseRegistrySnapshotJson(rawJson)
        scope.launch {
            _state.update { s ->
                val activeVizValid = s.activeModVisualizerId == null ||
                    snapshot.visualizers.any { it.fullId == s.activeModVisualizerId }
                val activeBgValid = s.activeModBackgroundId == null ||
                    snapshot.backgrounds.any { it.fullId == s.activeModBackgroundId }
                val updatedMods = s.installedVisualMods.map { mod ->
                    mod.copy(errorMessage = snapshot.modErrors[mod.id])
                }
                s.copy(
                    foliumRegistry = snapshot,
                    installedVisualMods = updatedMods,
                    activeModVisualizerId = if (activeVizValid) s.activeModVisualizerId else s.activeModVisualizerId,
                    activeModBackgroundId = if (activeBgValid) s.activeModBackgroundId else s.activeModBackgroundId,
                )
            }
        }
    }

    fun buildFoliumModsBootstrapJson(): String {
        val s = _state.value
        val store = visualModStore ?: return """{"enabled":false,"mods":[],"params":{}}"""
        return store.buildBootstrapJson(
            visualModsEnabled = s.visualModsEnabled,
            activeModVizId = s.activeModVisualizerId,
            activeModBgId = s.activeModBackgroundId,
        )
    }

    // --- Official Folium Community Mod Marketplace (`folium-compound`) ---

    fun setFoliumMarketFilter(filter: FoliumMarketFilter) {
        _state.update { it.copy(foliumMarketState = it.foliumMarketState.copy(filter = filter)) }
    }

    fun setFoliumMarketSearchQuery(query: String) {
        _state.update { it.copy(foliumMarketState = it.foliumMarketState.copy(searchQuery = query)) }
    }

    fun refreshFoliumMarketCatalog(forceNetwork: Boolean = false) {
        val ctx = appContext ?: return
        if (_state.value.foliumMarketState.isLoading) return
        _state.update {
            it.copy(
                foliumMarketState = it.foliumMarketState.copy(
                    isLoading = true,
                    errorMessage = null,
                ),
            )
        }
        scope.launch(Dispatchers.IO) {
            val cacheFile = java.io.File(ctx.filesDir, "folium_market_cache.json")
            val result = FoliumMarketplaceClient.fetchCatalog(
                cacheFile = cacheFile,
                forceNetwork = forceNetwork,
            )
            result.onSuccess { items ->
                _state.update {
                    it.copy(
                        foliumMarketState = it.foliumMarketState.copy(
                            isLoading = false,
                            errorMessage = null,
                            lastUpdatedMs = System.currentTimeMillis(),
                            items = items,
                        ),
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        foliumMarketState = it.foliumMarketState.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "无法连接社区模组市场",
                        ),
                    )
                }
                showTransientBanner("市场加载失败：${err.message ?: "网络异常"}")
            }
        }
    }

    fun installFoliumMarketMod(
        item: FoliumMarketModItem,
        onInstalled: ((com.example.foliaspatial.p7f3a9c12.model.FoliumModManifest) -> Unit)? = null,
    ) {
        if (item.compatibility.level == FoliumCompatibilityLevel.INCOMPATIBLE) {
            showTransientBanner("无法安装 ${item.name}：${item.compatibility.reason}")
            return
        }
        val url = item.downloadUrl
        if (url.isNullOrBlank()) {
            showTransientBanner("无法安装 ${item.name}：市场未提供下载包")
            return
        }
        val ctx = appContext ?: return
        val store = visualModStore ?: return
        if (_state.value.foliumMarketState.installingIds.contains(item.id)) return
        _state.update {
            it.copy(
                foliumMarketState = it.foliumMarketState.copy(
                    installingIds = it.foliumMarketState.installingIds + item.id,
                ),
            )
        }
        scope.launch(Dispatchers.IO) {
            val tmpZip = java.io.File(ctx.cacheDir, "folium_dl_${item.id}_${System.currentTimeMillis()}.zip")
            try {
                val dl = FoliumMarketplaceClient.downloadModZip(
                    downloadUrl = url,
                    destFile = tmpZip,
                    expectedSha256 = item.downloadSha256,
                )
                val file = dl.getOrElse { err ->
                    showTransientBanner("下载失败 ${item.name}：${err.message ?: "未知错误"}")
                    return@launch
                }
                val installRes = store.installFromZipFile(file)
                installRes.onSuccess { manifest ->
                    val modDir = store.resolveModDir(manifest.id) ?: File(store.modsDir, manifest.id)
                    val hasLocalPreview = !manifest.previewPath.isNullOrBlank() ||
                        FoliumVisualModStore.AUTO_PREVIEW_CANDIDATES.any { cand ->
                            val f = File(modDir, cand)
                            f.isFile && f.length() > 0L
                        }
                    if (!hasLocalPreview && !item.previewUrl.isNullOrBlank()) {
                        downloadModPreviewImage(modDir = modDir, previewUrl = item.previewUrl)
                    }
                    ctx.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE).edit()
                        .putBoolean("visual_mods_enabled", true)
                        .apply()
                    val refreshedMods = store.listInstalledMods()
                    val refreshedManifest = refreshedMods.firstOrNull { it.id == manifest.id } ?: manifest
                    _state.update {
                        it.copy(
                            visualModsEnabled = true,
                            installedVisualMods = refreshedMods,
                        )
                    }
                    showTransientBanner("已安装社区模组：${refreshedManifest.name} v${refreshedManifest.version}")
                    onInstalled?.invoke(refreshedManifest)
                }.onFailure { err ->
                    showTransientBanner("安装失败 ${item.name}：${err.message ?: "未知错误"}")
                }
            } finally {
                runCatching { tmpZip.delete() }
                _state.update {
                    it.copy(
                        foliumMarketState = it.foliumMarketState.copy(
                            installingIds = it.foliumMarketState.installingIds - item.id,
                        ),
                    )
                }
            }
        }
    }

    private val modPreviewHttpClient: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private fun downloadModPreviewImage(modDir: File, previewUrl: String) {
        val cleanUrl = previewUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) &&
            !cleanUrl.startsWith("http://", ignoreCase = true)
        ) {
            return
        }
        if (!modDir.exists() || !modDir.isDirectory) return
        runCatching {
            val req = okhttp3.Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "FoliaSpace/1.2 (PICO OS 6)")
                .get()
                .build()
            modPreviewHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = resp.body ?: return@use
                val maxBytes = 4L * 1024L * 1024L
                if (body.contentLength() > maxBytes) return@use
                val bytes = body.bytes()
                if (bytes.size <= 64 || bytes.size > maxBytes) return@use
                val target = File(modDir, "preview.jpg")
                val tmp = File(modDir, ".preview.jpg.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(target)) {
                    target.writeBytes(bytes)
                    runCatching { tmp.delete() }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Mod preview fallback download skipped: ${err.message}")
        }
    }

    private fun installMarketModByIdAndSelect(
        modId: String,
        preferredVisualizerFullId: String?,
    ) {
        val ctx = appContext ?: return
        scope.launch(Dispatchers.IO) {
            val items = _state.value.foliumMarketState.items.ifEmpty {
                val cacheFile = java.io.File(ctx.filesDir, "folium_market_cache.json")
                FoliumMarketplaceClient.fetchCatalog(cacheFile = cacheFile, forceNetwork = false)
                    .getOrNull()
                    ?.also { fetched ->
                        _state.update {
                            it.copy(
                                foliumMarketState = it.foliumMarketState.copy(
                                    isLoading = false,
                                    errorMessage = null,
                                    lastUpdatedMs = System.currentTimeMillis(),
                                    items = fetched,
                                ),
                            )
                        }
                    }
                    .orEmpty()
            }
            val target = items.firstOrNull { it.id.equals(modId, ignoreCase = true) }
            if (target == null) {
                showTransientBanner("市场中未找到模组：$modId")
                return@launch
            }
            installFoliumMarketMod(target) {
                if (!preferredVisualizerFullId.isNullOrBlank()) {
                    selectModVisualizer(preferredVisualizerFullId)
                }
            }
        }
    }

    // --- Playback Extras: Finite Wall, Fade, Round Shuffle, Auto-Skip, Speed, EQ, Notes, AI Quick Edit ---

    fun setBravaisFiniteWallMode(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("bravais_finite_wall_mode", enabled)
            ?.apply()
        _state.update { it.copy(bravaisFiniteWallMode = enabled) }
        showTransientBanner(if (enabled) "有限墙模式：已开启（去重 + 渐暗灰砖）" else "有限墙模式：已关闭（无限平铺）")
    }

    fun setPlaybackFadeEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("playback_fade_enabled", enabled)
            ?.apply()
        _state.update { it.copy(playbackFadeEnabled = enabled) }
    }

    fun setShuffleRoundNoRepeat(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("shuffle_round_no_repeat", enabled)
            ?.apply()
        if (!enabled) shuffleRoundPlanner.reset()
        _state.update { it.copy(shuffleRoundNoRepeat = enabled) }
    }

    fun setAutoSkipUnplayable(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("auto_skip_unplayable", enabled)
            ?.apply()
        _state.update { it.copy(autoSkipUnplayable = enabled) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putFloat("playback_speed", clamped)
            ?.apply()
        _state.update { it.copy(playbackSpeed = clamped) }
        mediaPlayer?.let { mp ->
            if (usingPreparedMediaPlayer) {
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(clamped) }
            }
        }
        bumpClockSyncEpoch()
        showTransientBanner("播放倍速：%.2gx".format(clamped))
    }

    fun setSleepTimerStopAfterCurrent(enabled: Boolean) {
        if (enabled) sleepTimerJob?.cancel()
        _state.update {
            it.copy(
                sleepStopAfterCurrent = enabled,
                sleepTimerRemainingMin = if (enabled) null else it.sleepTimerRemainingMin,
            )
        }
        showTransientBanner(if (enabled) "睡眠定时：播完当前曲目后暂停" else "睡眠定时：已取消播完暂停")
    }

    private fun persistAudioEqState(eq: AudioEqState) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("audio_eq_enabled", eq.enabled)
            ?.putString("audio_eq_preset", eq.preset.id)
            ?.putString("audio_eq_bands_db", eq.bandGainsDb.joinToString(","))
            ?.putInt("audio_eq_bass_boost", eq.bassBoostStrength)
            ?.putInt("audio_eq_loudness", eq.loudnessGainMb)
            ?.apply()
    }

    fun setAudioEqEnabled(enabled: Boolean) {
        val next = _state.value.audioEqState.copy(enabled = enabled)
        _state.update { it.copy(audioEqState = next) }
        persistAudioEqState(next)
        audioFxController.apply(next)
    }

    fun selectAudioEqPreset(preset: AudioEqPreset) {
        val cur = _state.value.audioEqState
        val next = if (preset == AudioEqPreset.CUSTOM) {
            cur.copy(enabled = true, preset = AudioEqPreset.CUSTOM)
        } else {
            cur.copy(
                enabled = true,
                preset = preset,
                bandGainsDb = preset.bandGainsDb,
                bassBoostStrength = preset.bassBoostStrength,
                loudnessGainMb = preset.loudnessGainMb,
            )
        }
        _state.update { it.copy(audioEqState = next) }
        persistAudioEqState(next)
        audioFxController.apply(next)
    }

    fun setAudioEqBandGain(bandIndex: Int, gainDb: Int) {
        val cur = _state.value.audioEqState
        if (bandIndex !in 0..4) return
        val nextBands = cur.bandGainsDb.toMutableList()
        while (nextBands.size < 5) nextBands.add(0)
        nextBands[bandIndex] = gainDb.coerceIn(-12, 12)
        val next = cur.copy(enabled = true, preset = AudioEqPreset.CUSTOM, bandGainsDb = nextBands)
        _state.update { it.copy(audioEqState = next) }
        persistAudioEqState(next)
        audioFxController.apply(next)
    }

    fun setAudioEqBassBoost(strength: Int) {
        val cur = _state.value.audioEqState
        val next = cur.copy(enabled = true, preset = AudioEqPreset.CUSTOM, bassBoostStrength = strength.coerceIn(0, 1000))
        _state.update { it.copy(audioEqState = next) }
        persistAudioEqState(next)
        audioFxController.apply(next)
    }

    fun setAudioEqLoudness(gainMb: Int) {
        val cur = _state.value.audioEqState
        val next = cur.copy(enabled = true, preset = AudioEqPreset.CUSTOM, loudnessGainMb = gainMb.coerceIn(0, 1000))
        _state.update { it.copy(audioEqState = next) }
        persistAudioEqState(next)
        audioFxController.apply(next)
    }

    fun setMonetDescriptionMode(mode: MonetDescriptionMode) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("viz_monet_desc_mode", mode.id)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetDescriptionMode = mode)) }
    }

    fun setShowSongNoteOnMonet(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("viz_show_note_on_monet", enabled)
            ?.apply()
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showSongNoteOnMonet = enabled)) }
    }

    fun saveSongNoteForCurrentTrack(note: String, tags: List<String>) {
        val track = _state.value.currentTrack ?: return
        val library = libraryPersistence ?: return
        val rec = SongNoteRecord(
            trackId = track.id,
            note = note.trim(),
            tags = tags.map { it.trim() }.filter { it.isNotEmpty() },
            updatedAtMs = System.currentTimeMillis(),
        )
        library.setSongNote(rec)
        syncLibraryStateToUi()
        showTransientBanner(if (rec.note.isBlank()) "已清空「${track.title}」笔记" else "已保存「${track.title}」笔记")
    }

    fun deleteSongNoteForCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        val library = libraryPersistence ?: return
        library.deleteSongNote(track.id)
        syncLibraryStateToUi()
        showTransientBanner("已清除「${track.title}」笔记")
    }

    fun updateActiveAiThemeVariant(isDark: Boolean, name: String, description: String, accentHex: String) {
        val track = _state.value.currentTrack ?: return
        val curDual = _state.value.activeSongAiTheme ?: return
        val cleanAccent = AiThemeProtocol.normalizeHexColor(accentHex, if (isDark) curDual.dark.accentColor else curDual.light.accentColor)
        val updatedDual = if (isDark) {
            curDual.copy(
                dark = curDual.dark.copy(
                    name = name.trim().ifBlank { curDual.dark.name },
                    description = description.trim(),
                    accentColor = cleanAccent,
                ),
                generatedAtMs = System.currentTimeMillis(),
            )
        } else {
            curDual.copy(
                light = curDual.light.copy(
                    name = name.trim().ifBlank { curDual.light.name },
                    description = description.trim(),
                    accentColor = cleanAccent,
                ),
                generatedAtMs = System.currentTimeMillis(),
            )
        }
        aiThemeCache?.putTheme(track, updatedDual)
        _state.update { it.copy(activeSongAiTheme = updatedDual, aiThemeActiveForCurrentTrack = true) }
        showTransientBanner("已应用 AI 主题微调")
    }
}
