package com.example.foliaspatial.p7f3a9c12.player

import android.content.Context
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.foliaspatial.p7f3a9c12.audio.ProceduralDemoAudioGenerator
import com.example.foliaspatial.p7f3a9c12.audio.RealAudioFftAnalyzer
import com.example.foliaspatial.p7f3a9c12.audio.SpatialAudioFxController
import com.example.foliaspatial.p7f3a9c12.model.ArtistProfileData
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectChainParams
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectParamId
import com.example.foliaspatial.p7f3a9c12.model.AudioEqCustomSlot
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.AudioStreamSpec
import com.example.foliaspatial.p7f3a9c12.model.EQ_BAND_FREQUENCIES_HZ
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchDockSide
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchKind
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchPanelState
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricCandidateMatcher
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
import com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModSurfaceOverride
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
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.VisualizerStageSurface
import com.example.foliaspatial.p7f3a9c12.model.resolveVisualizerForSurface
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LumiereColorMixPreset
import com.example.foliaspatial.p7f3a9c12.model.LxMusicConfig
import com.example.foliaspatial.p7f3a9c12.model.LxMusicScriptRecord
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
import com.example.foliaspatial.p7f3a9c12.model.PlaybackNotice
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
import com.example.foliaspatial.p7f3a9c12.model.ToastNotice
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.sources.AmllLyricClient
import com.example.foliaspatial.p7f3a9c12.sources.ArtistProfileFetcher
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import com.example.foliaspatial.p7f3a9c12.sources.FoliaStageBridgeClient
import com.example.foliaspatial.p7f3a9c12.sources.LocalDeviceMusicScanner
import com.example.foliaspatial.p7f3a9c12.sources.LrcLibClient
import com.example.foliaspatial.p7f3a9c12.sources.RemotePlayerSnapshot
import com.example.foliaspatial.p7f3a9c12.sources.SubsonicSourceClient
import com.example.foliaspatial.p7f3a9c12.sources.UnifiedLyricSearchService
import com.example.foliaspatial.p7f3a9c12.sources.bodian.BodianQrState
import com.example.foliaspatial.p7f3a9c12.sources.bodian.BodianStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.fnmusic.FnMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.kugou.KuGouStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.lxmusic.LxMusicCatalogClient
import com.example.foliaspatial.p7f3a9c12.sources.lxmusic.LxMusicSandboxEngine
import com.example.foliaspatial.p7f3a9c12.sources.lxmusic.LxMusicScriptStore
import com.example.foliaspatial.p7f3a9c12.sources.netease.NetEaseStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.qq.QqMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.sources.ytm.YouTubeMusicStandaloneClient
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialCoverCache
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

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
        val mp = mediaPlayer
        return when {
            s.isExternalStageDriven -> {
                val now = System.currentTimeMillis()
                (externalClockAnchorPosMs + (now - externalClockAnchorWallMs)).coerceIn(0L, dur)
            }
            usingPreparedMediaPlayer && mp != null -> {
                runCatching {
                    mp.currentPosition.toLong().coerceIn(0L, dur)
                }.getOrDefault(_telemetry.value.positionMs.coerceIn(0L, dur))
            }
            else -> _telemetry.value.positionMs.coerceIn(0L, dur)
        }
    }

    private const val TAG = "FoliaPlayerRepo"

    private const val EMPTY_BANNER_LIKED = "暂无喜欢的音乐"
    private const val EMPTY_BANNER_RECENT = "暂无最近播放记录"
    private const val EMPTY_BANNER_LOCAL = "暂无本地音乐，可将音频放入 Music/FoliaSpace"
    private const val EMPTY_BANNER_PC_DISCONNECTED = "未连接 PC 端，请在「设置 → 联动与自托管」中配置"
    private const val EMPTY_BANNER_PC_EMPTY = "PC 端当前暂无播放曲目"
    private const val EMPTY_BANNER_SUBSONIC_UNCONFIGURED = "未配置服务器，请在「设置 → 联动与自托管」中设置"
    private const val EMPTY_BANNER_SUBSONIC_EMPTY = "当前服务器暂无曲目"
    private const val EMPTY_BANNER_NETEASE_DISABLED = "网易云音源未启用，可在「设置 → 音源与模组」中开启"
    private const val EMPTY_BANNER_LOGIN_REQUIRED = "请先点击顶栏「网页登录」同步歌单"
    private const val EMPTY_BANNER_BODIAN_LOGIN = "请先点击顶栏「扫码登录」同步波点音乐歌单"
    private const val EMPTY_BANNER_FN_UNCONFIGURED = "未连接飞牛音乐，请在「设置 → 桥接与自托管」中登录"
    private const val EMPTY_BANNER_FN_EMPTY = "飞牛音乐当前曲库为空"
    private const val EMPTY_BANNER_YTM_EMPTY = "暂未获取到 YouTube Music 内容，请检查网络或切换访客/账号模式"
    private const val EMPTY_BANNER_LX_UNCONFIGURED = "尚未导入 LX 洛雪音源脚本，请在「设置 → 音源与模组」中导入"
    private const val EMPTY_BANNER_LX_EMPTY = "当前 LX 洛雪平台暂无榜单内容"
    private const val EMPTY_BANNER_NO_PLAYLISTS = "暂未获取到歌单内容"

    private val stageClient = FoliaStageBridgeClient()
    private val subsonicClient = SubsonicSourceClient()
    private val netEaseClient = NetEaseStandaloneClient()
    private val qqClient = QqMusicStandaloneClient
    private val kugouClient = KuGouStandaloneClient
    private val fnMusicClient = FnMusicStandaloneClient()
    private val ytmClient = YouTubeMusicStandaloneClient()
    private val lxScriptStore = LxMusicScriptStore()
    private val lxCatalogClient = LxMusicCatalogClient()
    private val lxSandbox = LxMusicSandboxEngine.shared
    private val coverDownloadHttpClient: okhttp3.OkHttpClient by lazy {
        FoliaHttpClients.newClient(connectTimeoutSec = 5L, readTimeoutSec = 8L)
    }

    private var appContext: Context? = null
    private var sourceRegistry: FoliaSourcePluginRegistry? = null
    private var libraryPersistence: UserLibraryPersistence? = null
    private var aiThemeCache: AiThemeCacheStore? = null
    private var visualModStore: FoliumVisualModStore? = null
    private val aiThemeClient = AiThemeApiClient()
    private var activeAiThemeJob: Job? = null
    private val autoAttemptedAiTrackIds = LinkedHashSet<String>()
    @Volatile private var mediaPlayer: MediaPlayer? = null
    private var fftAnalyzer: RealAudioFftAnalyzer? = null
    private val audioFxController = SpatialAudioFxController()
    private var wowFlutterJob: Job? = null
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
    private var bodianTracks: List<TrackItem> = emptyList()
    private var fnMusicTracks: List<TrackItem> = emptyList()
    private var ytmTracks: List<TrackItem> = emptyList()
    private var lxMusicTracks: List<TrackItem> = emptyList()
    private val queueLock = Any()
    @Volatile private var activeQueue: List<TrackItem> = emptyList()
    private val trackOriginTiles = java.util.concurrent.ConcurrentHashMap<String, PlaylistTile>()

    private var exploreLoadJob: Job? = null
    private var expandedTileJob: Job? = null
    private var artistProfileJob: Job? = null
    private var audioResolveJob: Job? = null
    private var qrPollJob: Job? = null
    private var bannerAutoClearJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var queueSaveDebounceJob: Job? = null
    private var activeLyricFetchJob: Job? = null
    private var activeLyricSearchJob: Job? = null
    private var activeCoverCacheJob: Job? = null
    private var searchJob: Job? = null
    private var preSearchExploreSnapshot: Triple<MusicSourceType, ExploreCategory, List<PlaylistTile>>? = null
    private var autoSkipJob: Job? = null
    private var localScanJob: Job? = null
    private var stageConnectJob: Job? = null
    private var subsonicConnectJob: Job? = null
    private var fnConnectJob: Job? = null
    private val nextToastId = AtomicLong(0L)
    private var rawCurrentTrackLyrics: List<LyricLine> = emptyList()

    @Volatile private var externalClockAnchorPosMs = 0L
    @Volatile private var externalClockAnchorWallMs = 0L
    private var synthFallbackClockMs = 0L
    @Volatile private var usingPreparedMediaPlayer = false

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

        SpatialCoverCache.registerDynamicHeaderProvider { url ->
            fnMusicClient.authHeadersForUrl(url, _state.value.fnMusicConfig)
        }

        loadSavedSettings(ctx, registry, library)

        val enabledList = registry.enabledSources()
        val savedNetease = netEaseClient.getSavedAccount(ctx)
        val savedQq = qqClient.getSavedAccount(ctx)
        val savedKugou = kugouClient.getSavedAccount(ctx)
        val savedBodian = BodianStandaloneClient.getSavedAccount(ctx)
        val savedYtm = ytmClient.getSavedAccount(ctx)
        val bootCheckState = _state.value.copy(
            neteaseAccount = savedNetease,
            qqAccount = savedQq,
            kugouAccount = savedKugou,
            bodianAccount = savedBodian,
            youtubeMusicAccount = savedYtm,
        )
        val firstLoggedOnline = enabledList.firstOrNull { src ->
            src != MusicSourceType.LOCAL_DEVICE &&
                src != MusicSourceType.DEMO_SHOWCASE &&
                FoliaSourcePluginRegistry.isSourceReady(src, bootCheckState)
        }
        val bootSource = firstLoggedOnline
            ?: enabledList.firstOrNull { it == MusicSourceType.LOCAL_DEVICE }
            ?: enabledList.firstOrNull()
            ?: MusicSourceType.LOCAL_DEVICE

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
                customPlaylists = library.getCustomPlaylists(),
                recentTracks = library.getRecentTracks(),
                songNotes = library.getAllSongNotesMap(),
                neteaseAccount = savedNetease,
                qqAccount = savedQq,
                kugouAccount = savedKugou,
                bodianAccount = savedBodian,
                youtubeMusicAccount = savedYtm,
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
                    val restoredQueue = savedSession.queue.toList()
                    synchronized(queueLock) { activeQueue = restoredQueue }
                    _state.update { it.copy(queueTracks = restoredQueue) }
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
            val queueSnapshot = synchronized(queueLock) { activeQueue.toList() }
            withContext(Dispatchers.IO) {
                libraryPersistence?.saveQueueSession(
                    queue = queueSnapshot,
                    currentTrack = s.currentTrack,
                    positionMs = pos,
                )
            }
        }
    }

    internal fun getSourceRunState(source: MusicSourceType): SourceRunState? =
        sourceRegistry?.getRunState(source)

    internal fun getLocalTrackOrNull(index: Int): TrackItem? = localTracks.getOrNull(index)

    internal fun firstDemoTrackOrNull(): TrackItem? = demoTracks.firstOrNull()

    internal fun playDemoShowcaseNow() {
        val target = demoTracks.firstOrNull() ?: return
        syncActiveQueue(demoTracks)
        playTrack(target, autoStart = true, morphToStage = false)
        seekTo(12_000L)
    }

    internal fun restoreMainWindowWhenCompanionNotMounted() {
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
    }

    private fun registerControlReceiver(ctx: Context) {
        val receiver = ControlBroadcastRouter.createReceiver(this)
        val filter = IntentFilter(ControlBroadcastRouter.ACTION_CONTROL)
        val isDebuggable = (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val receiverFlag = if (isDebuggable) Context.RECEIVER_EXPORTED else Context.RECEIVER_NOT_EXPORTED
        ctx.registerReceiver(receiver, filter, receiverFlag)
    }

    private fun loadSavedSettings(
        ctx: Context,
        registry: FoliaSourcePluginRegistry,
        @Suppress("UNUSED_PARAMETER") library: UserLibraryPersistence,
    ) {
        val prefs = ctx.getSharedPreferences(VisualConfigPrefsStore.PREFS_NAME, Context.MODE_PRIVATE)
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
        val savedFn = fnMusicClient.loadSavedConfig(ctx)
        val savedLx = lxScriptStore.loadConfig(ctx)
        val ytmGuest = prefs.getBoolean("ytm_guest_enabled", false)

        // Auto-promote already-configured NAS, PC Stage, FnMusic, or LX Music sources unless explicitly toggled by user
        if (stageToken.isNotBlank()) {
            registry.promoteSourceIfConfigured(MusicSourceType.PC_FOLIA_STAGE)
        }
        if (subUrl.isNotBlank()) {
            registry.promoteSourceIfConfigured(MusicSourceType.NAVIDROME_SUBSONIC)
        }
        if (savedFn.connected) {
            registry.promoteSourceIfConfigured(MusicSourceType.FN_MUSIC)
        }
        if (savedLx.connected) {
            registry.promoteSourceIfConfigured(MusicSourceType.LX_MUSIC)
        }

        val savedOrderMode = runCatching {
            PlaybackOrderMode.valueOf(
                prefs.getString("playback_order_mode", PlaybackOrderMode.SEQUENTIAL.name)
                    ?: PlaybackOrderMode.SEQUENTIAL.name,
            )
        }.getOrDefault(PlaybackOrderMode.SEQUENTIAL)
        val savedVolume = prefs.getFloat("app_volume", 1.0f).coerceIn(0f, 1f)
        val savedMuted = prefs.getBoolean("app_muted", false)
        val savedQuality = OnlineAudioQuality.fromId(prefs.getString("online_audio_quality", "exhigh"))
        val savedTileScale = prefs.getFloat("bravais_tile_scale_v2", DEFAULT_BRAVAIS_TILE_SCALE)
            .coerceIn(MIN_BRAVAIS_TILE_SCALE, MAX_BRAVAIS_TILE_SCALE)
        val savedPosterTint = prefs.getBoolean("bravais_poster_tint_enabled", true)
        val savedBackdropOpacity = prefs.getFloat("bravais_backdrop_opacity", DEFAULT_BRAVAIS_BACKDROP_OPACITY)
            .coerceIn(0f, 1f)
        val loadedVisualConfig = VisualConfigPrefsStore.loadVisualConfig(prefs)
        val initialCompanionMode = VisualConfigPrefsStore.loadCompanionFallbackMode(
            prefs = prefs,
            mainMode = loadedVisualConfig.visualizerMode,
        )
        lastCompanionCompatibleMode = initialCompanionMode
        LaunchModeBus.setCompanionMode(initialCompanionMode.id)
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
        val savedModPerfMode = FoliumModPerformanceMode.fromId(
            prefs.getString("folium_mod_perf_mode", FoliumModPerformanceMode.BALANCED.id),
        )
        val savedLastOptimizedModPerf = FoliumModPerformanceMode.fromId(
            prefs.getString("folium_mod_perf_last_optimized", FoliumModPerformanceMode.BALANCED.id),
        ).takeIf { it.isOptimized } ?: FoliumModPerformanceMode.BALANCED
        lastOptimizedModPerfMode = savedLastOptimizedModPerf
        val installedMods = visualModStore?.listInstalledMods().orEmpty()
        val loadedModParams = visualModStore?.getAllParams().orEmpty()
        val loadedModSurfaceOverrides = visualModStore?.getSurfaceOverrides().orEmpty()
        val savedPlaybackFade = prefs.getBoolean("playback_fade_enabled", true)
        val savedShuffleNoRepeat = prefs.getBoolean("shuffle_round_no_repeat", true)
        val savedAutoSkip = prefs.getBoolean("auto_skip_unplayable", true)
        val savedSpeed = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f)
        val loadedEqState = AudioEqPrefsStore.load(prefs)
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
                foliumModSurfaceOverrides = loadedModSurfaceOverrides,
                foliumModPerformanceMode = savedModPerfMode,
                // Always start cold launches with 有限墙模式 OFF (user toggles via top bar / collection bar).
                bravaisFiniteWallMode = false,
                playbackFadeEnabled = savedPlaybackFade,
                shuffleRoundNoRepeat = savedShuffleNoRepeat,
                autoSkipUnplayable = savedAutoSkip,
                playbackSpeed = savedSpeed,
                audioEqState = loadedEqState,
                songNotes = library.getAllSongNotesMap(),
                visualConfig = loadedVisualConfig,
                stageState = it.stageState.copy(
                    baseUrl = stageUrl,
                    token = stageToken,
                    remoteProvider = stageProvider,
                ),
                subsonicConfig = it.subsonicConfig.copy(serverUrl = subUrl, username = subUser, password = subPass),
                ytmGuestEnabled = ytmGuest,
                fnMusicConfig = savedFn,
                lxMusicConfig = savedLx,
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
                val mp = mediaPlayer
                val pos = when {
                    s.isExternalStageDriven -> {
                        (externalClockAnchorPosMs + (now - externalClockAnchorWallMs)).coerceIn(0L, dur)
                    }
                    usingPreparedMediaPlayer && mp != null -> {
                        runCatching {
                            mp.currentPosition.toLong().coerceIn(0L, dur)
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
                    val queueSnapshot = synchronized(queueLock) { activeQueue.toList() }
                    libraryPersistence?.saveQueueSession(queueSnapshot, track, pos)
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

    private fun recomputeStatusBanner(state: PlayerUiState): PlayerUiState {
        val resolved = state.transientToast?.message?.takeIf { it.isNotBlank() }
            ?: state.playbackNotice?.message?.takeIf { it.isNotBlank() }
            ?: state.exploreEmptyNotice?.takeIf { it.isNotBlank() }
        return if (state.statusBanner == resolved) state else state.copy(statusBanner = resolved)
    }

    internal fun setPlaybackNotice(notice: PlaybackNotice?) {
        _state.update { s ->
            recomputeStatusBanner(s.copy(playbackNotice = notice))
        }
    }

    internal fun showTransientBanner(message: String, durationMs: Long = 3200L) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val toastId = nextToastId.incrementAndGet()
        val toast = ToastNotice(id = toastId, message = clean, durationMs = durationMs)
        bannerAutoClearJob?.cancel()
        _state.update { s ->
            recomputeStatusBanner(s.copy(transientToast = toast))
        }
        bannerAutoClearJob = scope.launch {
            delay(durationMs)
            _state.update { cur ->
                if (cur.transientToast?.id == toastId) {
                    recomputeStatusBanner(cur.copy(transientToast = null))
                } else {
                    cur
                }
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
            MusicSourceType.BODIAN_MUSIC -> {
                if (ctx != null) {
                    BodianStandaloneClient.logout(ctx)
                    _state.update { it.copy(bodianAccount = BodianStandaloneClient.getSavedAccount(ctx)) }
                }
                bodianTracks = emptyList()
            }
            MusicSourceType.YOUTUBE_MUSIC -> {
                if (ctx != null) {
                    val acc = ytmClient.logout(ctx)
                    ctx.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE).edit()
                        .putBoolean("ytm_guest_enabled", false)
                        .apply()
                    _state.update { it.copy(youtubeMusicAccount = acc, ytmGuestEnabled = false) }
                }
                ytmTracks = emptyList()
            }
            MusicSourceType.FN_MUSIC -> {
                disconnectFnMusic()
            }
            MusicSourceType.LX_MUSIC -> {
                if (ctx != null) {
                    val scripts = lxScriptStore.loadConfig(ctx).scripts
                    var latestCfg = _state.value.lxMusicConfig
                    for (script in scripts) {
                        latestCfg = lxScriptStore.removeScript(ctx, script.id)
                    }
                    lxSandbox.reset()
                    _state.update { it.copy(lxMusicConfig = latestCfg) }
                }
                lxMusicTracks = emptyList()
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
        syncAudioFxPlaybackRuntime()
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

    fun setAudioQuality(quality: OnlineAudioQuality, reloadCurrentIfOnline: Boolean = true) {
        val prevQuality = _state.value.audioQuality
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("online_audio_quality", quality.id)
            ?.apply()
        _state.update { it.copy(audioQuality = quality) }

        val curState = _state.value
        val curTrack = curState.currentTrack
        val reloadTrack = curTrack?.takeIf { track ->
            reloadCurrentIfOnline &&
                prevQuality != quality &&
                !curState.isExternalStageDriven &&
                track.audioPath == null &&
                FoliaSourcePluginRegistry.descriptorFor(track.sourceType).supportsOnlineQualityReload
        }

        if (reloadTrack != null) {
            val resumePosMs = sampleExactPlaybackPositionMs()
            val wasPlaying = curState.isPlaying
            showTransientBanner("已切换为 ${quality.displayName}，正在原地重载…")
            playTrack(
                track = reloadTrack.copy(audioUrl = null),
                autoStart = wasPlaying,
                morphToStage = false,
                recordHistory = false,
                initialPositionMs = resumePosMs,
            )
        } else {
            showTransientBanner("在线默认音质：${quality.displayName}")
        }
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
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_USE_COVER_THEME_COLORS, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(useCoverThemeColors = enabled)) }
        showTransientBanner(if (enabled) "歌词配色：自动跟随专辑封面" else "歌词配色：使用固定色调预设")
    }

    fun setRandomVisualizerPerSong(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_RANDOM_VISUALIZER_PER_SONG, enabled)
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
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SPATIAL_LAYERED_STAGE, enabled)
        _state.update {
            it.copy(visualConfig = it.visualConfig.copy(spatialLayeredStage = enabled))
        }
    }

    fun toggleSpatialLayeredStage() {
        setSpatialLayeredStage(!_state.value.visualConfig.spatialLayeredStage)
    }

    fun setSpatialStageZDepthDp(depthDp: Float) {
        val clamped = depthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP)
        VisualConfigPrefsStore.putFloat(appContext, VisualConfigPrefsStore.KEY_SPATIAL_STAGE_Z_DEPTH_DP, clamped)
        _state.update {
            it.copy(visualConfig = it.visualConfig.copy(zDepthDp = clamped))
        }
    }

    fun setLatentDisplayMode(mode: LatentDisplayMode) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_LATENT_DISPLAY_MODE, mode.id)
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
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_NOMAND_EFFECT_MODE, mode.id)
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

    private var lastCompanionCompatibleMode: FoliaVisualizerMode = FoliaVisualizerMode.LUMIERE
    @Volatile
    private var pendingStageTransitionNotice: String? = null

    fun selectCompanionVisualizerMode(modeId: String) {
        val cleaned = modeId.trim().lowercase()
        val requested = FoliaVisualizerMode.entries.firstOrNull { it.id == cleaned } ?: return
        if (!requested.supportsCompanionWindow) {
            val fallback = lastCompanionCompatibleMode.takeIf { it.supportsCompanionWindow }
                ?: FoliaVisualizerMode.LUMIERE
            LaunchModeBus.setCompanionMode(fallback.id)
            VisualConfigPrefsStore.saveVisualizerModeSelection(
                context = appContext,
                mode = fallback,
                activeModVisualizerId = null,
            )
            _state.update {
                it.copy(
                    activeModVisualizerId = null,
                    visualConfig = it.visualConfig.copy(visualizerMode = fallback),
                )
            }
            showTransientBanner("${requested.displayName} 样式不兼容当前舞台，已切换为 ${fallback.displayName}", durationMs = 4200L)
            return
        }
        lastCompanionCompatibleMode = requested
        LaunchModeBus.setCompanionMode(requested.id)
        VisualConfigPrefsStore.saveVisualizerModeSelection(
            context = appContext,
            mode = requested,
            activeModVisualizerId = null,
        )
        _state.update {
            it.copy(
                activeModVisualizerId = null,
                visualConfig = it.visualConfig.copy(visualizerMode = requested),
            )
        }
    }

    fun syncVisualizerForStageTransition(
        targetSurface: VisualizerStageSurface,
        deferNoticeUntilMounted: Boolean = false,
    ) {
        val cur = _state.value
        val decision = resolveVisualizerForSurface(
            targetSurface = targetSurface,
            currentBuiltInMode = cur.visualConfig.visualizerMode,
            visualModsEnabled = cur.visualModsEnabled,
            activeModVisualizerId = cur.activeModVisualizerId,
            registeredVisualizers = cur.foliumRegistry.visualizers,
            installedVisualMods = cur.installedVisualMods,
            surfaceOverrides = cur.foliumModSurfaceOverrides,
            lastCompanionCompatibleMode = lastCompanionCompatibleMode,
        )
        if (decision.targetBuiltInMode.supportsCompanionWindow) {
            lastCompanionCompatibleMode = decision.targetBuiltInMode
            LaunchModeBus.setCompanionMode(decision.targetBuiltInMode.id)
        }
        VisualConfigPrefsStore.saveVisualizerModeSelection(
            context = appContext,
            mode = decision.targetBuiltInMode,
            activeModVisualizerId = decision.targetModVisualizerId,
        )
        _state.update {
            it.copy(
                activeModVisualizerId = decision.targetModVisualizerId,
                visualConfig = it.visualConfig.copy(visualizerMode = decision.targetBuiltInMode),
            )
        }
        val notice = decision.fallbackNotice
        if (notice != null) {
            if (deferNoticeUntilMounted) {
                pendingStageTransitionNotice = notice
            } else {
                pendingStageTransitionNotice = null
                showTransientBanner(notice, durationMs = 4200L)
            }
        }
    }

    fun flushPendingStageTransitionNotice() {
        val notice = pendingStageTransitionNotice ?: return
        pendingStageTransitionNotice = null
        showTransientBanner(notice, durationMs = 4200L)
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
        val snapshot = tracks.toList()
        synchronized(queueLock) {
            activeQueue = snapshot
        }
        _state.update { it.copy(queueTracks = snapshot) }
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
        searchJob?.cancel()
        searchJob = null
        artistProfileJob?.cancel()
        artistProfileJob = null
        preSearchExploreSnapshot = null
        val src = _state.value.currentSource
        _state.update {
            it.copy(
                exploreCategory = category,
                expandedTile = null,
                expandedTileTracks = emptyList(),
                activeArtistProfile = null,
                isLoadingArtistProfile = false,
                artistAlbumFilterQuery = "",
                artistShowingAllSongs = false,
                searchQuery = "",
                searchResults = emptyList(),
                isSearching = false,
            )
        }
        loadExploreWall(src, category)
    }

    fun refreshExploreWall() {
        searchJob?.cancel()
        searchJob = null
        preSearchExploreSnapshot = null
        val s = _state.value
        if (s.searchQuery.isNotEmpty() || s.searchResults.isNotEmpty() || s.isSearching) {
            _state.update {
                it.copy(
                    searchQuery = "",
                    searchResults = emptyList(),
                    isSearching = false,
                )
            }
        }
        loadExploreWall(s.currentSource, s.exploreCategory)
    }

    fun selectSource(source: MusicSourceType) {
        searchJob?.cancel()
        searchJob = null
        artistProfileJob?.cancel()
        artistProfileJob = null
        preSearchExploreSnapshot = null
        val list = when (source) {
            MusicSourceType.NETEASE_CLOUD -> neteaseTracks
            MusicSourceType.QQ_MUSIC -> qqTracks
            MusicSourceType.KUGOU_MUSIC -> kugouTracks
            MusicSourceType.BODIAN_MUSIC -> bodianTracks
            MusicSourceType.YOUTUBE_MUSIC -> ytmTracks
            MusicSourceType.FN_MUSIC -> fnMusicTracks
            MusicSourceType.LX_MUSIC -> lxMusicTracks
            MusicSourceType.DEMO_SHOWCASE -> demoTracks
            MusicSourceType.PC_FOLIA_STAGE -> remoteSearchTracks
            MusicSourceType.NAVIDROME_SUBSONIC -> subsonicTracks
            MusicSourceType.LOCAL_DEVICE -> localTracks
        }
        val resetCat = if (_state.value.exploreCategory in listOf(ExploreCategory.LIKED, ExploreCategory.RECENT)) {
            ExploreCategory.RECOMMEND
        } else {
            _state.value.exploreCategory
        }
        _state.update {
            recomputeStatusBanner(
                it.copy(
                    currentSource = source,
                    exploreCategory = resetCat,
                    exploreTiles = emptyList(),
                    isLoadingExplore = true,
                    isSearching = false,
                    tracks = list,
                    searchQuery = "",
                    searchResults = emptyList(),
                    expandedTile = null,
                    expandedTileTracks = emptyList(),
                    activeArtistProfile = null,
                    isLoadingArtistProfile = false,
                    artistAlbumFilterQuery = "",
                    artistShowingAllSongs = false,
                    exploreEmptyNotice = null,
                ),
            )
        }
        if (source == MusicSourceType.LOCAL_DEVICE && localTracks.isEmpty()) {
            refreshLocalMusic(silent = false)
        }
        loadExploreWall(source, resetCat)
    }

    private fun resolveEmptyWallMessage(
        ctx: Context,
        source: MusicSourceType,
        category: ExploreCategory,
    ): String = when (category) {
        ExploreCategory.LIKED -> EMPTY_BANNER_LIKED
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
            MusicSourceType.BODIAN_MUSIC -> {
                if (category == ExploreCategory.MY_PLAYLISTS && !BodianStandaloneClient.getSavedAccount(ctx).loggedIn) {
                    EMPTY_BANNER_BODIAN_LOGIN
                } else {
                    EMPTY_BANNER_NO_PLAYLISTS
                }
            }
            MusicSourceType.YOUTUBE_MUSIC -> EMPTY_BANNER_YTM_EMPTY
            MusicSourceType.FN_MUSIC -> {
                if (!_state.value.fnMusicConfig.connected) EMPTY_BANNER_FN_UNCONFIGURED
                else EMPTY_BANNER_FN_EMPTY
            }
            MusicSourceType.LX_MUSIC -> {
                if (!_state.value.lxMusicConfig.connected) EMPTY_BANNER_LX_UNCONFIGURED
                else EMPTY_BANNER_LX_EMPTY
            }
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
                        recomputeStatusBanner(
                            it.copy(
                                exploreTiles = tiles,
                                tracks = liked,
                                isLoadingExplore = false,
                                exploreEmptyNotice = if (tiles.isEmpty()) EMPTY_BANNER_LIKED else null,
                            ),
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
                        recomputeStatusBanner(
                            it.copy(
                                exploreTiles = tiles,
                                tracks = recent,
                                isLoadingExplore = false,
                                exploreEmptyNotice = if (tiles.isEmpty()) EMPTY_BANNER_RECENT else null,
                            ),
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
                MusicSourceType.BODIAN_MUSIC -> {
                    when (category) {
                        ExploreCategory.MY_PLAYLISTS -> {
                            val userLists = if (BodianStandaloneClient.getSavedAccount(ctx).loggedIn) {
                                BodianStandaloneClient.fetchUserPlaylists(ctx).getOrElse {
                                    Log.w(TAG, "Bodian user playlists failed: ${it.message}")
                                    emptyList()
                                }
                            } else {
                                emptyList()
                            }
                            userLists.ifEmpty {
                                BodianStandaloneClient.fetchRecommendedPlaylists(ctx, limit = 24).getOrElse {
                                    Log.w(TAG, "Bodian recommend fallback failed: ${it.message}")
                                    emptyList()
                                }
                            }
                        }
                        ExploreCategory.PERSONAL_FM -> {
                            val songs = BodianStandaloneClient.fetchPersonalFm(ctx).getOrElse {
                                Log.w(TAG, "Bodian personal FM failed: ${it.message}")
                                emptyList()
                            }
                            bodianTracks = songs
                            buildFallbackTilesFromTracks(source, songs, customTitle = "波点私人漫游")
                        }
                        else -> {
                            BodianStandaloneClient.fetchRecommendedPlaylists(ctx, limit = 24).getOrElse {
                                Log.w(TAG, "Bodian explore failed: ${it.message}")
                                emptyList()
                            }
                        }
                    }
                }
                MusicSourceType.YOUTUBE_MUSIC -> {
                    if (category == ExploreCategory.PERSONAL_FM) {
                        val songs = ytmClient.fetchPersonalFm(ctx).getOrElse {
                            Log.w(TAG, "YTM personal FM failed: ${it.message}")
                            emptyList()
                        }
                        ytmTracks = songs
                        buildFallbackTilesFromTracks(source, songs, customTitle = "YTM 私人电台")
                    } else {
                        ytmClient.fetchExploreTiles(ctx, category).getOrElse {
                            Log.w(TAG, "YTM explore failed: ${it.message}")
                            emptyList()
                        }
                    }
                }
                MusicSourceType.FN_MUSIC -> {
                    val cfg = _state.value.fnMusicConfig
                    if (!cfg.connected) {
                        emptyList()
                    } else {
                        fnMusicClient.fetchExploreTiles(cfg).getOrElse {
                            Log.w(TAG, "FnMusic explore failed: ${it.message}")
                            emptyList()
                        }
                    }
                }
                MusicSourceType.LX_MUSIC -> {
                    val cfg = _state.value.lxMusicConfig
                    if (!cfg.connected) {
                        emptyList()
                    } else {
                        lxCatalogClient.fetchCharts(cfg.activePlatform).getOrElse {
                            Log.w(TAG, "LX charts failed: ${it.message}")
                            emptyList()
                        }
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
                    recomputeStatusBanner(
                        s.copy(
                            exploreTiles = finalTiles,
                            isLoadingExplore = false,
                            exploreEmptyNotice = if (finalTiles.isEmpty()) {
                                resolveEmptyWallMessage(ctx, source, category)
                            } else {
                                null
                            },
                        ),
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
        if (!tile.isAlbumCollection() && tile.preloadedTracks.size == 1) {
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
            val isArtistAlbum = tile.id.startsWith("kg_album_") ||
                tile.id.startsWith("qq_album_") ||
                tile.id.startsWith("ncm_album_")
            val tracksRes = if (isArtistAlbum) {
                val artistHint = _state.value.activeArtistProfile?.artistName.orEmpty()
                ArtistProfileFetcher.fetchAlbumTracks(ctx, tile, artistHint)
            } else {
                when (tile.sourceType) {
                    MusicSourceType.QQ_MUSIC -> qqClient.fetchPlaylistTracks(ctx, tile.id)
                    MusicSourceType.KUGOU_MUSIC -> kugouClient.openPlaylistTracks(ctx, tile)
                    MusicSourceType.BODIAN_MUSIC -> BodianStandaloneClient.fetchPlaylistTracks(ctx, tile)
                    MusicSourceType.YOUTUBE_MUSIC -> ytmClient.fetchTileTracks(ctx, tile)
                    MusicSourceType.FN_MUSIC -> fnMusicClient.fetchTileTracks(_state.value.fnMusicConfig, tile)
                    MusicSourceType.LX_MUSIC -> lxCatalogClient.fetchTileTracks(tile)
                    MusicSourceType.NETEASE_CLOUD -> netEaseClient.fetchPlaylistTracks(ctx, tile.id)
                    else -> Result.success(emptyList())
                }
            }
            val list = tracksRes.getOrElse {
                Log.w(TAG, "Failed to open playlist ${tile.id}: ${it.message}")
                emptyList()
            }
            if (list.isNotEmpty()) {
                when (tile.sourceType) {
                    MusicSourceType.KUGOU_MUSIC -> kugouTracks = list
                    MusicSourceType.BODIAN_MUSIC -> bodianTracks = list
                    MusicSourceType.YOUTUBE_MUSIC -> ytmTracks = list
                    MusicSourceType.FN_MUSIC -> fnMusicTracks = list
                    MusicSourceType.LX_MUSIC -> lxMusicTracks = list
                    else -> Unit
                }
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
        val existing = FoliaSourcePluginRegistry.accountFor(platform, _state.value)
        val initialStatus = when {
            existing.loggedIn && existing.nickname.isNotBlank() ->
                "当前已登录：${existing.nickname}（可切换或重新登录）"
            platform == QrLoginPlatform.KUGOU ->
                "请在「网页登录」完成酷狗登录自动提取 Cookie，或手动粘贴 Cookie"
            platform == QrLoginPlatform.YOUTUBE_MUSIC ->
                "请在「网页登录」完成 Google / YouTube Music 登录自动提取 Cookie，或手动粘贴 Cookie"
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
        if (platform == QrLoginPlatform.KUGOU || platform == QrLoginPlatform.YOUTUBE_MUSIC) {
            return
        }
        qrPollJob = scope.launch {
            val startRes = when (platform) {
                QrLoginPlatform.NETEASE -> netEaseClient.startQrLogin(ctx)
                QrLoginPlatform.QQ -> qqClient.startQrLogin(ctx)
                QrLoginPlatform.BODIAN -> BodianStandaloneClient.startQrLogin(ctx).map { it.key to it.qrPngBytes }
                QrLoginPlatform.KUGOU,
                QrLoginPlatform.YOUTUBE_MUSIC -> return@launch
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
                    QrLoginPlatform.BODIAN -> {
                        val poll = BodianStandaloneClient.pollQrLogin(ctx, keyOrSig).getOrNull() ?: continue
                        when (poll.state) {
                            BodianQrState.CONFIRMED -> {
                                val acc = poll.account ?: BodianStandaloneClient.getSavedAccount(ctx)
                                if (sourceRegistry?.getRunState(MusicSourceType.BODIAN_MUSIC) == SourceRunState.DISABLED) {
                                    sourceRegistry?.setRunState(MusicSourceType.BODIAN_MUSIC, SourceRunState.ENABLED)
                                    syncRegistryStateToUi()
                                }
                                _state.update {
                                    it.copy(
                                        bodianAccount = acc,
                                        qrLoginState = it.qrLoginState.copy(
                                            statusText = poll.message.ifBlank { "登录成功：${acc.nickname}" },
                                            isPolling = false,
                                        ),
                                    )
                                }
                                delay(900L)
                                closeQrLogin()
                                loadExploreWall(MusicSourceType.BODIAN_MUSIC, _state.value.exploreCategory)
                                return@launch
                            }
                            BodianQrState.SCANNED -> _state.update {
                                it.copy(
                                    qrLoginState = it.qrLoginState.copy(
                                        statusText = poll.message.ifBlank { "已扫码，请在波点音乐 App 中确认登录" },
                                    ),
                                )
                            }
                            BodianQrState.EXPIRED -> {
                                _state.update {
                                    it.copy(
                                        qrLoginState = it.qrLoginState.copy(
                                            statusText = poll.message.ifBlank { "二维码已过期，请点击刷新" },
                                            isPolling = false,
                                        ),
                                    )
                                }
                                return@launch
                            }
                            BodianQrState.ERROR -> {
                                _state.update {
                                    it.copy(
                                        qrLoginState = it.qrLoginState.copy(
                                            statusText = poll.message.ifBlank { "波点扫码登录失败，请重试" },
                                            isPolling = false,
                                        ),
                                    )
                                }
                                return@launch
                            }
                            BodianQrState.WAITING -> Unit
                        }
                    }
                    QrLoginPlatform.KUGOU,
                    QrLoginPlatform.YOUTUBE_MUSIC -> return@launch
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
        qrPollJob?.cancel()
        qrPollJob = null
        scope.launch {
            val prevAcc = FoliaSourcePluginRegistry.accountFor(platform, _state.value)
            _state.update { it.copy(qrLoginState = it.qrLoginState.copy(statusText = "正在校验 Cookie…", isPolling = false)) }
            val res = when (platform) {
                QrLoginPlatform.NETEASE -> netEaseClient.applyManualCookie(ctx, clean)
                QrLoginPlatform.KUGOU -> kugouClient.applyManualCookie(ctx, clean)
                QrLoginPlatform.BODIAN -> BodianStandaloneClient.applyManualCookie(ctx, clean)
                QrLoginPlatform.YOUTUBE_MUSIC -> ytmClient.applyManualCookie(ctx, clean)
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
                        bodianAccount = if (platform == QrLoginPlatform.BODIAN) acc else it.bodianAccount,
                        youtubeMusicAccount = if (platform == QrLoginPlatform.YOUTUBE_MUSIC) acc else it.youtubeMusicAccount,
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

    internal fun computeClearedSearchState(
        current: PlayerUiState,
        snapshot: Triple<MusicSourceType, ExploreCategory, List<PlaylistTile>>?,
        restoredLocalTracks: List<TrackItem>?,
    ): Pair<PlayerUiState, Boolean> {
        val src = current.currentSource
        val hadActiveSearch = current.searchResults.isNotEmpty() || current.isSearching
        val restoredTiles = if (snapshot != null &&
            snapshot.first == src &&
            snapshot.second == current.exploreCategory &&
            snapshot.third.isNotEmpty()
        ) {
            snapshot.third
        } else {
            null
        }
        val next = current.copy(
            searchQuery = "",
            searchResults = emptyList(),
            isSearching = false,
            tracks = restoredLocalTracks ?: current.tracks,
            exploreTiles = restoredTiles ?: current.exploreTiles,
        )
        val shouldReloadExplore = hadActiveSearch &&
            restoredTiles == null &&
            src != MusicSourceType.DEMO_SHOWCASE &&
            src != MusicSourceType.LOCAL_DEVICE
        return next to shouldReloadExplore
    }

    fun clearSearch() {
        searchJob?.cancel()
        searchJob = null
        val cur = _state.value
        val src = cur.currentSource
        val snapshot = preSearchExploreSnapshot
        preSearchExploreSnapshot = null
        val restoredLocalTracks = when (src) {
            MusicSourceType.DEMO_SHOWCASE -> demoTracks
            MusicSourceType.LOCAL_DEVICE -> localTracks
            else -> null
        }
        var shouldReloadExplore = false
        _state.update {
            val (next, reload) = computeClearedSearchState(it, snapshot, restoredLocalTracks)
            shouldReloadExplore = reload
            next
        }
        if (shouldReloadExplore) {
            loadExploreWall(src, cur.exploreCategory)
        }
    }

    fun updateSearchQuery(query: String) {
        if (query.isBlank()) {
            // If the persistent Search Side Panel is open, clear only the text without closing it.
            if (_state.value.searchPanel.open) {
                _state.update {
                    it.copy(
                        searchQuery = "",
                        searchPanel = it.searchPanel.copy(query = ""),
                    )
                }
                return
            }
            clearSearch()
            return
        }
        _state.update {
            it.copy(
                searchQuery = query,
                searchPanel = it.searchPanel.copy(query = query),
            )
        }
        val src = _state.value.currentSource
        if (src == MusicSourceType.DEMO_SHOWCASE || src == MusicSourceType.LOCAL_DEVICE) {
            val pool = if (src == MusicSourceType.DEMO_SHOWCASE) demoTracks else localTracks
            val filtered = pool.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
            }
            _state.update { it.copy(tracks = filtered) }
        }
    }

    fun openSearchPanel(
        initialQuery: String? = null,
        preferredSource: MusicSourceType? = null,
        autoSubmit: Boolean = false,
    ) {
        val cur = _state.value
        val nextQuery = initialQuery ?: cur.searchPanel.query.ifBlank { cur.searchQuery }
        val nextSource = preferredSource
            ?: if (cur.searchPanel.open) cur.searchPanel.activeSource else cur.currentSource
        _state.update {
            it.copy(
                searchQuery = nextQuery,
                searchPanel = it.searchPanel.copy(
                    open = true,
                    query = nextQuery,
                    activeSource = nextSource,
                ),
            )
        }
        if (autoSubmit && nextQuery.isNotBlank()) {
            submitSearchPanel(loadMore = false)
        }
    }

    fun closeSearchPanel() {
        searchJob?.cancel()
        searchJob = null
        _state.update {
            it.copy(
                isSearching = false,
                searchResults = emptyList(),
                searchPanel = it.searchPanel.copy(
                    open = false,
                    isSearching = false,
                    isLoadingMore = false,
                ),
            )
        }
    }

    fun toggleSearchPanelDockSide() {
        _state.update {
            val next = if (it.searchPanel.dockSide == SpatialSearchDockSide.RIGHT) {
                SpatialSearchDockSide.LEFT
            } else {
                SpatialSearchDockSide.RIGHT
            }
            it.copy(searchPanel = it.searchPanel.copy(dockSide = next))
        }
    }

    fun setSearchPanelDockSide(side: SpatialSearchDockSide) {
        _state.update {
            it.copy(searchPanel = it.searchPanel.copy(dockSide = side))
        }
    }

    fun updateSearchPanelQuery(query: String) {
        _state.update {
            it.copy(
                searchQuery = query,
                searchPanel = it.searchPanel.copy(query = query),
            )
        }
    }

    fun selectSearchPanelSource(source: MusicSourceType) {
        val prev = _state.value.searchPanel
        if (prev.activeSource == source) return
        val allowedKinds = when (source) {
            MusicSourceType.LOCAL_DEVICE,
            MusicSourceType.DEMO_SHOWCASE,
            MusicSourceType.PC_FOLIA_STAGE,
            MusicSourceType.NAVIDROME_SUBSONIC,
            MusicSourceType.FN_MUSIC -> listOf(SpatialSearchKind.SONG, SpatialSearchKind.ALBUM)
            else -> listOf(SpatialSearchKind.SONG, SpatialSearchKind.ALBUM, SpatialSearchKind.PLAYLIST)
        }
        val nextKind = if (prev.activeKind in allowedKinds) prev.activeKind else SpatialSearchKind.SONG
        _state.update {
            it.copy(
                searchPanel = it.searchPanel.copy(
                    activeSource = source,
                    activeKind = nextKind,
                    errorMessage = null,
                    page = 1,
                ),
            )
        }
        if (prev.query.isNotBlank() || prev.submittedQuery.isNotBlank()) {
            submitSearchPanel(loadMore = false)
        }
    }

    fun selectSearchPanelKind(kind: SpatialSearchKind) {
        _state.update {
            it.copy(searchPanel = it.searchPanel.copy(activeKind = kind))
        }
    }

    private fun buildAlbumsFromTracks(source: MusicSourceType, tracks: List<TrackItem>): List<PlaylistTile> {
        if (tracks.isEmpty()) return emptyList()
        val grouped = LinkedHashMap<String, MutableList<TrackItem>>()
        for (t in tracks) {
            val albumName = t.album.trim().ifBlank { t.title.trim() }
            if (albumName.isEmpty()) continue
            val key = "${albumName.lowercase()}::${t.artist.trim().lowercase()}"
            grouped.getOrPut(key) { mutableListOf() }.add(t)
        }
        return grouped.values.take(24).mapIndexed { idx, group ->
            val lead = group.first()
            val albumTitle = lead.album.trim().ifBlank { lead.title.trim() }
            PlaylistTile(
                id = "album_${source.name}_${albumTitle.hashCode()}_$idx",
                sourceType = source,
                title = albumTitle,
                subtitle = lead.artist.ifBlank { source.shortLabel },
                coverUrl = group.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) },
                trackCount = group.size,
                accentColorHex = lead.paletteHint.accentHex,
                isAlbum = true,
                albumArtist = lead.artist,
                preloadedTracks = group.toList(),
            )
        }
    }

    fun submitSearchPanel(loadMore: Boolean = false) {
        searchJob?.cancel()
        searchJob = null
        val cur = _state.value
        val panel = cur.searchPanel
        val q = (if (loadMore) panel.submittedQuery else panel.query.ifBlank { cur.searchQuery }).trim()
        if (q.isEmpty()) {
            _state.update {
                it.copy(
                    searchPanel = it.searchPanel.copy(
                        open = true,
                        submittedQuery = "",
                        songs = emptyList(),
                        albums = emptyList(),
                        playlists = emptyList(),
                        totalCount = null,
                        hasMore = false,
                        isSearching = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    ),
                )
            }
            return
        }

        val targetSource = panel.activeSource
        val nextPage = if (loadMore) panel.page + 1 else 1
        val fetchLimit = (30 * nextPage).coerceAtMost(120)
        val nextRecent = (listOf(q) + panel.recentQueries.filterNot { it.equals(q, ignoreCase = true) }).take(8)
        val ctx = appContext

        _state.update {
            it.copy(
                searchQuery = q,
                searchPanel = it.searchPanel.copy(
                    open = true,
                    query = q,
                    submittedQuery = q,
                    isSearching = !loadMore,
                    isLoadingMore = loadMore,
                    errorMessage = null,
                    page = nextPage,
                    recentQueries = nextRecent,
                ),
            )
        }

        // Instant in-memory search for Local & Demo without mutating exploreTiles
        if (targetSource == MusicSourceType.LOCAL_DEVICE || targetSource == MusicSourceType.DEMO_SHOWCASE) {
            val pool = if (targetSource == MusicSourceType.DEMO_SHOWCASE) demoTracks else localTracks
            val hits = pool.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.album.contains(q, ignoreCase = true)
            }
            val albums = buildAlbumsFromTracks(targetSource, hits)
            _state.update {
                it.copy(
                    searchPanel = it.searchPanel.copy(
                        isSearching = false,
                        isLoadingMore = false,
                        songs = hits,
                        albums = albums,
                        playlists = emptyList(),
                        totalCount = hits.size,
                        hasMore = false,
                    ),
                )
            }
            return
        }

        searchJob = scope.launch {
            runCatching {
                var songs: List<TrackItem> = emptyList()
                var playlists: List<PlaylistTile> = emptyList()
                var canLoadMore = false

                when (targetSource) {
                    MusicSourceType.QQ_MUSIC -> {
                        if (ctx == null) error("上下文未就绪")
                        songs = qqClient.searchSongs(ctx, q, limit = fetchLimit).getOrDefault(emptyList())
                        if (!loadMore) {
                            playlists = qqClient.searchPlaylists(ctx, q, limit = 18).getOrDefault(emptyList())
                        }
                        canLoadMore = songs.size >= fetchLimit && fetchLimit < 120
                    }
                    MusicSourceType.KUGOU_MUSIC -> {
                        if (ctx == null) error("上下文未就绪")
                        songs = kugouClient.searchSongs(ctx, q, limit = fetchLimit).getOrDefault(emptyList())
                        if (!loadMore) {
                            playlists = buildFallbackTilesFromTracks(targetSource, songs, customTitle = "搜索 · $q")
                        }
                        canLoadMore = songs.size >= fetchLimit && fetchLimit < 120
                    }
                    MusicSourceType.BODIAN_MUSIC -> {
                        if (ctx == null) error("上下文未就绪")
                        songs = BodianStandaloneClient.searchTracks(ctx, q, limit = fetchLimit).getOrDefault(emptyList())
                        if (!loadMore) {
                            playlists = buildFallbackTilesFromTracks(targetSource, songs, customTitle = "搜索 · $q")
                        }
                        canLoadMore = songs.size >= fetchLimit && fetchLimit < 120
                    }
                    MusicSourceType.YOUTUBE_MUSIC -> {
                        if (ctx == null) error("上下文未就绪")
                        songs = ytmClient.searchTracks(ctx, q, limit = fetchLimit).getOrDefault(emptyList())
                        if (!loadMore) {
                            playlists = ytmClient.searchPlaylists(ctx, q, limit = 16).getOrDefault(emptyList())
                        }
                        canLoadMore = false
                    }
                    MusicSourceType.FN_MUSIC -> {
                        val cfg = _state.value.fnMusicConfig
                        if (!cfg.connected) error(EMPTY_BANNER_FN_UNCONFIGURED)
                        songs = fnMusicClient.searchTracks(cfg, q, limit = fetchLimit).getOrThrow()
                        canLoadMore = songs.size >= fetchLimit && fetchLimit < 120
                    }
                    MusicSourceType.LX_MUSIC -> {
                        val cfg = _state.value.lxMusicConfig
                        if (!cfg.connected) error(EMPTY_BANNER_LX_UNCONFIGURED)
                        val platform = cfg.activePlatform
                        songs = lxCatalogClient.searchSongs(platform, q, limit = fetchLimit).getOrDefault(emptyList())
                        if (!loadMore) {
                            playlists = lxCatalogClient.searchPlaylists(platform, q, limit = 18).getOrDefault(emptyList())
                        }
                        canLoadMore = songs.size >= fetchLimit && fetchLimit < 120
                    }
                    MusicSourceType.NETEASE_CLOUD -> {
                        if (ctx == null) error("上下文未就绪")
                        songs = netEaseClient.searchSongs(ctx, q, limit = fetchLimit).getOrDefault(emptyList())
                        if (!loadMore) {
                            playlists = netEaseClient.searchPlaylists(ctx, q, limit = 18).getOrDefault(emptyList())
                        }
                        canLoadMore = songs.size >= fetchLimit && fetchLimit < 120
                    }
                    MusicSourceType.PC_FOLIA_STAGE -> {
                        val st = _state.value.stageState
                        songs = stageClient.searchSongs(st.baseUrl, st.token, q, st.remoteProvider).getOrThrow()
                        canLoadMore = false
                    }
                    MusicSourceType.NAVIDROME_SUBSONIC -> {
                        val cfg = _state.value.subsonicConfig
                        songs = subsonicClient.searchSongs(cfg, q).getOrThrow()
                        canLoadMore = false
                    }
                    else -> Unit
                }

                val albums = buildAlbumsFromTracks(targetSource, songs)
                _state.update { s ->
                    if (s.searchPanel.activeSource != targetSource || s.searchPanel.submittedQuery != q) {
                        s
                    } else {
                        s.copy(
                            searchPanel = s.searchPanel.copy(
                                isSearching = false,
                                isLoadingMore = false,
                                errorMessage = null,
                                songs = songs,
                                albums = albums,
                                playlists = if (loadMore) s.searchPanel.playlists else playlists,
                                totalCount = songs.size,
                                hasMore = canLoadMore,
                            ),
                        )
                    }
                }
            }.onFailure { err ->
                _state.update { s ->
                    s.copy(
                        searchPanel = s.searchPanel.copy(
                            isSearching = false,
                            isLoadingMore = false,
                            errorMessage = err.message ?: "搜索失败，请稍后重试",
                        ),
                    )
                }
            }
        }
    }

    fun performSearch() {
        val cur = _state.value
        val q = cur.searchQuery.trim()
        if (q.isEmpty()) {
            openSearchPanel(initialQuery = "", preferredSource = cur.currentSource, autoSubmit = false)
            return
        }
        openSearchPanel(initialQuery = q, preferredSource = cur.currentSource, autoSubmit = true)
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
            MusicSourceType.BODIAN_MUSIC,
            MusicSourceType.NETEASE_CLOUD,
        ).filter { canUseSourceForRescueOrMatching(it) }

        var remoteCoverUrl: String? = null
        for (src in candidateSources) {
            if (!remoteCoverUrl.isNullOrBlank()) break
            val list = runCatching {
                when (src) {
                    MusicSourceType.QQ_MUSIC -> qqClient.searchSongs(ctx, query, limit = 5).getOrElse { emptyList() }
                    MusicSourceType.KUGOU_MUSIC -> kugouClient.searchSongs(ctx, query, limit = 5).getOrElse { emptyList() }
                    MusicSourceType.BODIAN_MUSIC -> BodianStandaloneClient.searchTracks(ctx, query, limit = 5).getOrElse { emptyList() }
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
                val req = okhttp3.Request.Builder()
                    .url(remoteCoverUrl)
                    .header("User-Agent", "Mozilla/5.0 FoliaSpace/1.2")
                    .build()
                coverDownloadHttpClient.newCall(req).execute().use { resp ->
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
        autoSkipJob?.cancel()
        autoSkipJob = null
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
                    )
                }
                showTransientBanner("正在向 PC Folia 点播：${track.title}", durationMs = 3000L)
                val res = stageClient.playSong(st.baseUrl, st.token, track.sourceRef)
                res.onFailure { err ->
                    showTransientBanner("点播失败：${err.message}", durationMs = 4200L)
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

        val needsOnlineResolve = when (track.sourceType) {
            MusicSourceType.FN_MUSIC ->
                track.audioUrl.isNullOrBlank() || track.httpHeaders["Cookie"].isNullOrBlank()
            else ->
                FoliaSourcePluginRegistry.descriptorFor(track.sourceType).supportsOnlineQualityReload &&
                    track.audioUrl.isNullOrBlank()
        }

        _state.update { s ->
            val nextViz = if (recordHistory && s.visualConfig.randomVisualizerPerSong && s.currentTrack?.id != track.id) {
                val others = FoliaVisualizerMode.entries.filter { it != s.visualConfig.visualizerMode }
                others.randomOrNull() ?: s.visualConfig.visualizerMode
            } else {
                s.visualConfig.visualizerMode
            }
            val nextPalette = if (s.visualConfig.useCoverThemeColors) track.paletteHint else s.visualConfig.palette
            recomputeStatusBanner(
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
                    isPlaying = autoStart && !needsOnlineResolve,
                    isAudioBuffering = needsOnlineResolve,
                    isTrialPreview = false,
                    currentAudioSpec = null,
                    isExternalStageDriven = false,
                    activeLyric = _telemetry.value.activeLyric,
                    visualConfig = s.visualConfig.copy(
                        visualizerMode = nextViz,
                        palette = nextPalette,
                        lyricOffsetMs = savedTrackOffset,
                    ),
                    playbackNotice = if (needsOnlineResolve) {
                        PlaybackNotice.Loading("正在解析音源：${track.title}…")
                    } else {
                        null
                    },
                ),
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

        // Resolve live audio stream URL for standalone online/NAS/sandbox tracks (with registry-gated cross-source rescue)
        if (ctx != null && needsOnlineResolve) {
            audioResolveJob = scope.launch {
                var resolvedUrl: String? = null
                var resolvedHeaders: Map<String, String> = track.httpHeaders
                var isTrial = false
                var usedRescue = false
                var primaryErrorMessage: String? = null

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
                    MusicSourceType.BODIAN_MUSIC -> {
                        val res = BodianStandaloneClient.resolvePlayableAudio(ctx, track, quality)
                        res.onSuccess { audio ->
                            resolvedUrl = audio.url
                            resolvedHeaders = emptyMap()
                            isTrial = audio.isPreview
                        }.onFailure { err ->
                            primaryErrorMessage = err.message
                            Log.w(TAG, "Bodian audio resolve failed for ${track.title}: ${err.message}")
                        }
                    }
                    MusicSourceType.FN_MUSIC -> {
                        val pair = fnMusicClient.resolveStream(_state.value.fnMusicConfig, track.sourceRef)
                        if (pair != null) {
                            resolvedUrl = pair.first
                            resolvedHeaders = pair.second
                        } else {
                            primaryErrorMessage = "飞牛音乐未连接或登录态已失效，请在设置中重新登录"
                        }
                    }
                    MusicSourceType.YOUTUBE_MUSIC -> {
                        val res = ytmClient.resolvePlayableAudio(ctx, track.sourceRef, quality)
                        res.onSuccess { audio ->
                            resolvedUrl = audio.url
                            resolvedHeaders = audio.headers
                        }.onFailure { err ->
                            primaryErrorMessage = err.message
                            Log.w(TAG, "YTM audio resolve failed for ${track.title}: ${err.message}")
                        }
                    }
                    MusicSourceType.LX_MUSIC -> {
                        val active = _state.value.lxMusicConfig.activeScript
                        val code = active?.let {
                            withContext(Dispatchers.IO) { lxScriptStore.readScriptCode(ctx, it.id) }
                        }
                        if (active != null && !code.isNullOrBlank()) {
                            val res = lxSandbox.resolveMusicUrl(ctx, active, code, track, quality)
                            res.onSuccess { (url, _) ->
                                resolvedUrl = url
                                resolvedHeaders = emptyMap()
                            }.onFailure { err ->
                                primaryErrorMessage = err.message
                                Log.w(TAG, "LX audio resolve failed for ${track.title}: ${err.message}")
                            }
                        } else {
                            primaryErrorMessage = "尚未导入或启用有效的 LX 音源脚本"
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

                // Cross-source audio rescue across enabled/matching online sources ONLY (never leaks private NAS tracks or hits disabled NetEase!)
                if (resolvedUrl.isNullOrBlank() && track.sourceType != MusicSourceType.FN_MUSIC) {
                    val searchQuery = "${track.title} ${track.artist}".trim()
                    val rescueCandidates = listOf(
                        MusicSourceType.KUGOU_MUSIC,
                        MusicSourceType.QQ_MUSIC,
                        MusicSourceType.NETEASE_CLOUD,
                    ).filter {
                        it != track.sourceType &&
                            FoliaSourcePluginRegistry.descriptorFor(it).supportsAudioRescue &&
                            canUseSourceForRescueOrMatching(it)
                    }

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
                    val nextNotice: PlaybackNotice? = when {
                        isTrial && track.sourceType == MusicSourceType.BODIAN_MUSIC ->
                            PlaybackNotice.TrialPreview(
                                source = track.sourceType,
                                message = "波点试听片段 · 点击右上角「扫码登录」解锁完整版",
                            )
                        isTrial ->
                            PlaybackNotice.TrialPreview(
                                source = track.sourceType,
                                message = "VIP 试听片段 · 点击右上角「网页登录」解锁完整版",
                            )
                        autoStart -> PlaybackNotice.Loading("正在缓冲音频…")
                        else -> null
                    }
                    _state.update {
                        recomputeStatusBanner(
                            it.copy(
                                isTrialPreview = isTrial,
                                isPlaying = autoStart,
                                playbackNotice = nextNotice,
                            ),
                        )
                    }
                    if (usedRescue && !isTrial) {
                        showTransientBanner("原音源受限，已自动切换允许匹配的跨源音频", durationMs = 3600L)
                    }
                    prepareMediaSource(
                        track = track.copy(audioUrl = resolvedUrl, httpHeaders = resolvedHeaders),
                        autoStart = autoStart,
                        initialSeekMs = clampedInitPos,
                    )
                } else {
                    Log.w(TAG, "No playable audio URL for ${track.title} on primary or rescue source")
                    val failureBanner = when (track.sourceType) {
                        MusicSourceType.FN_MUSIC ->
                            primaryErrorMessage ?: "飞牛音乐音频流获取失败，请检查 NAS 连接"
                        MusicSourceType.LX_MUSIC ->
                            "LX 脚本解析失败：${primaryErrorMessage ?: "请检查脚本或切换音质"}"
                        MusicSourceType.YOUTUBE_MUSIC ->
                            "YouTube Music 播放失败：${primaryErrorMessage ?: "请检查网络或账号状态"}"
                        MusicSourceType.BODIAN_MUSIC ->
                            primaryErrorMessage?.let { "波点音乐：$it" }
                                ?: "「${track.title}」需登录波点音乐账号获取完整播放权限"
                        else ->
                            "「${track.title}」需 VIP 会员授权，请点击右上角「网页登录」登录账号"
                    }
                    _telemetry.update { it.copy(positionMs = 0L) }
                    _state.update {
                        recomputeStatusBanner(
                            it.copy(
                                isPlaying = false,
                                isAudioBuffering = false,
                                isTrialPreview = false,
                                playbackNotice = null,
                            ),
                        )
                    }
                    showTransientBanner(failureBanner, durationMs = 4500L)
                    tryAutoSkipUnplayable(track.title)
                }
            }
        } else {
            prepareMediaSource(track, autoStart, initialSeekMs = clampedInitPos)
        }

        // Fetch native QRC/KRC/YRC/Bodian/FnMusic/YTM/LX lyrics + PARALLEL-RACING anonymous
        // AMLLDB / QRC / KRC / Subsonic / LRCLIB fallback so lyrics show within ~0.5-1.5s
        // instead of stalling behind any single slow upstream provider.
        if (initialLyrics.isEmpty()) {
            activeLyricFetchJob = scope.launch {
                val committedRank = AtomicInteger(0)

                fun tryCommitWithRank(rank: Int, lines: List<LyricLine>, label: String) {
                    if (lines.isEmpty()) return
                    while (true) {
                        val curRank = committedRank.get()
                        if (rank <= curRank) return
                        if (committedRank.compareAndSet(curRank, rank)) {
                            scope.launch {
                                commitResolvedLyricsForCurrentTrack(track.id, lines, label)
                            }
                            return
                        }
                    }
                }

                var nativeWordByWord = false
                if (ctx != null) {
                    withTimeoutOrNull(4_500L) {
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
                                    nativeWordByWord = res.second
                                    tryCommitWithRank(
                                        rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                        lines = res.first,
                                        label = if (nativeWordByWord) "QRC 逐字" else "QQ LRC",
                                    )
                                }
                            }
                            MusicSourceType.KUGOU_MUSIC -> {
                                val res = kugouClient.fetchLyrics(track).getOrNull()
                                if (res != null && res.second.isNotEmpty()) {
                                    nativeWordByWord = res.first == "KRC" &&
                                        res.second.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                    tryCommitWithRank(
                                        rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                        lines = res.second,
                                        label = if (nativeWordByWord) "KRC 逐字" else "酷狗 LRC",
                                    )
                                }
                            }
                            MusicSourceType.BODIAN_MUSIC -> {
                                val raw = BodianStandaloneClient.fetchLyrics(ctx, track.sourceRef)
                                if (!raw.isNullOrBlank()) {
                                    val parsed = LyricParser.parse(raw, durationMs = track.durationMs)
                                    if (parsed.isNotEmpty()) {
                                        nativeWordByWord = parsed.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                        tryCommitWithRank(
                                            rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                            lines = parsed,
                                            label = if (nativeWordByWord) "波点 逐字" else "波点 LRC",
                                        )
                                    }
                                }
                            }
                            MusicSourceType.FN_MUSIC -> {
                                val raw = fnMusicClient.fetchLyrics(_state.value.fnMusicConfig, track.sourceRef)
                                if (!raw.isNullOrBlank()) {
                                    val parsed = LyricParser.parse(raw, durationMs = track.durationMs)
                                    if (parsed.isNotEmpty()) {
                                        nativeWordByWord = parsed.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                        tryCommitWithRank(
                                            rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                            lines = parsed,
                                            label = "飞牛歌词",
                                        )
                                    }
                                }
                            }
                            MusicSourceType.YOUTUBE_MUSIC -> {
                                val res = ytmClient.fetchLyrics(ctx, track.sourceRef, track.durationMs).getOrNull()
                                if (res != null && res.second.isNotEmpty()) {
                                    nativeWordByWord = res.second.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                    tryCommitWithRank(
                                        rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                        lines = res.second,
                                        label = res.first,
                                    )
                                }
                            }
                            MusicSourceType.LX_MUSIC -> {
                                val active = _state.value.lxMusicConfig.activeScript
                                val code = active?.let {
                                    withContext(Dispatchers.IO) { lxScriptStore.readScriptCode(ctx, it.id) }
                                }
                                val scriptRaw = if (active != null && !code.isNullOrBlank()) {
                                    lxSandbox.resolveLyric(ctx, active, code, track)
                                } else {
                                    null
                                }
                                val raw = scriptRaw?.takeIf { it.isNotBlank() }
                                    ?: lxCatalogClient.fetchPublicLyrics(track.sourceRef)
                                if (!raw.isNullOrBlank()) {
                                    val parsed = LyricParser.parse(raw, durationMs = track.durationMs)
                                    if (parsed.isNotEmpty()) {
                                        nativeWordByWord = parsed.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                        tryCommitWithRank(
                                            rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                            lines = parsed,
                                            label = "LX 歌词",
                                        )
                                    }
                                }
                            }
                            MusicSourceType.NETEASE_CLOUD -> {
                                val neSongId = UnifiedLyricSearchService.resolveNetEaseNumericSongId(track)
                                val res = if (neSongId > 0L) {
                                    netEaseClient.fetchLyrics(ctx, neSongId, track.durationMs).getOrNull()
                                } else {
                                    null
                                }
                                if (res != null && res.first.isNotEmpty()) {
                                    nativeWordByWord = res.second &&
                                        res.first.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                    tryCommitWithRank(
                                        rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                        lines = res.first,
                                        label = if (nativeWordByWord) "YRC 逐字" else "网易云 LRC",
                                    )
                                }
                            }
                            MusicSourceType.NAVIDROME_SUBSONIC -> {
                                val raw = subsonicClient.fetchLyrics(_state.value.subsonicConfig, track.sourceRef)
                                if (!raw.isNullOrBlank()) {
                                    val parsed = LyricParser.parse(raw, durationMs = track.durationMs)
                                    if (parsed.isNotEmpty()) {
                                        nativeWordByWord = parsed.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                        tryCommitWithRank(
                                            rank = if (nativeWordByWord) LyricCandidateMatcher.RANK_NATIVE_WORD else LyricCandidateMatcher.RANK_NATIVE_LINE,
                                            lines = parsed,
                                            label = LyricParser.detectFormat(raw),
                                        )
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                if (nativeWordByWord || _state.value.currentTrack?.id != track.id) return@launch

                val allowAnonFallback = _state.value.anonymousLyricFallbackEnabled
                if (!allowAnonFallback) return@launch
                val matchTrack = sanitizeTrackForOnlineMatching(track)

                // Race all fallback/upgrade providers concurrently on Dispatchers.IO.
                // Native line-by-line LRC (RANK_NATIVE_LINE = 3) is strictly protected against fuzzy
                // title-search overrides (RANK_FUZZY_CROSS_WORD = 2), while exact-ID AMLL TTML
                // word-by-word (RANK_EXACT_ID_AMLL_WORD = 4) can still safely upgrade native LRC.
                withContext(Dispatchers.IO) {
                    supervisorScope {
                        // Rank 4 (exact-ID word) / Rank 2 (fuzzy word) / Rank 1 (line): Anonymous AMLLDB TTML
                        async {
                            withTimeoutOrNull(5_500L) {
                                val amll = runCatching { AmllLyricClient.fetchLyricsForTrackWithMeta(matchTrack) }.getOrNull()
                                if (amll != null && amll.lines.isNotEmpty() && _state.value.currentTrack?.id == track.id) {
                                    val amllWord = amll.lines.any { it.hasAuthenticWordTimings && it.syllables.size > 1 }
                                    val amllRank = when {
                                        amllWord && amll.isExactIdMatch -> LyricCandidateMatcher.RANK_EXACT_ID_AMLL_WORD
                                        amllWord -> LyricCandidateMatcher.RANK_FUZZY_CROSS_WORD
                                        else -> LyricCandidateMatcher.RANK_FUZZY_LINE
                                    }
                                    tryCommitWithRank(
                                        rank = amllRank,
                                        lines = amll.lines,
                                        label = if (amllWord) "AMLL TTML" else amll.formatLabel,
                                    )
                                }
                            }
                        }

                        // Rank 2: Cross-source QQ QRC word-by-word (strictly title/duration gated; never overrides native LRC)
                        if (ctx != null &&
                            track.sourceType != MusicSourceType.QQ_MUSIC &&
                            canUseSourceForRescueOrMatching(MusicSourceType.QQ_MUSIC)
                        ) {
                            async {
                                withTimeoutOrNull(5_000L) {
                                    val enhanced = runCatching {
                                        qqClient.findCrossSourceWordLyrics(
                                            ctx,
                                            matchTrack.title,
                                            matchTrack.artist,
                                            matchTrack.durationMs,
                                        )
                                    }.getOrNull()
                                    if (!enhanced.isNullOrEmpty() && _state.value.currentTrack?.id == track.id) {
                                        tryCommitWithRank(
                                            rank = LyricCandidateMatcher.RANK_FUZZY_CROSS_WORD,
                                            lines = enhanced,
                                            label = "QRC 跨源逐字",
                                        )
                                    }
                                }
                            }
                        }

                        // Rank 2: Cross-source KuGou KRC word-by-word (strictly title/duration gated; never overrides native LRC)
                        if (ctx != null &&
                            track.sourceType != MusicSourceType.KUGOU_MUSIC &&
                            canUseSourceForRescueOrMatching(MusicSourceType.KUGOU_MUSIC)
                        ) {
                            async {
                                withTimeoutOrNull(5_000L) {
                                    val krcEnhanced = runCatching {
                                        kugouClient.findCrossSourceWordLyrics(
                                            ctx,
                                            matchTrack.title,
                                            matchTrack.artist,
                                            matchTrack.durationMs,
                                        )
                                    }.getOrDefault(emptyList())
                                    if (krcEnhanced.isNotEmpty() && _state.value.currentTrack?.id == track.id) {
                                        tryCommitWithRank(
                                            rank = LyricCandidateMatcher.RANK_FUZZY_CROSS_WORD,
                                            lines = krcEnhanced,
                                            label = "KRC 跨源逐字",
                                        )
                                    }
                                }
                            }
                        }

                        // Rank 1: Fast LRCLIB synced fallback (commits immediately if nothing faster arrived yet)
                        async {
                            withTimeoutOrNull(4_500L) {
                                val fetched = runCatching {
                                    LrcLibClient.searchSyncedLyrics(matchTrack.title, matchTrack.artist)
                                }.getOrNull()
                                if (!fetched.isNullOrBlank() && _state.value.currentTrack?.id == track.id) {
                                    val parsed = LyricParser.parse(fetched, durationMs = track.durationMs)
                                    if (parsed.isNotEmpty()) {
                                        tryCommitWithRank(
                                            rank = LyricCandidateMatcher.RANK_FUZZY_LINE,
                                            lines = parsed,
                                            label = LyricParser.detectFormat(fetched),
                                        )
                                    }
                                }
                            }
                        }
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
        val cleanHeaders = track.httpHeaders.filterKeys { k ->
            !k.startsWith("X-KuGou-", ignoreCase = true) &&
                !k.startsWith("X-Bodian-", ignoreCase = true) &&
                !k.startsWith("X-Lx-", ignoreCase = true)
        }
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
                    val initialSpec = probeTrackInfoSpec(player, track, dataSource, resolvedDur)
                    _telemetry.update { it.copy(durationMs = resolvedDur) }
                    _state.update { s ->
                        recomputeStatusBanner(
                            s.copy(
                                durationMs = resolvedDur,
                                isAudioBuffering = false,
                                currentAudioSpec = initialSpec,
                                playbackNotice = if (s.playbackNotice is PlaybackNotice.Loading) null else s.playbackNotice,
                            ),
                        )
                    }
                    if (!track.audioPath.isNullOrBlank()) {
                        probeLocalAudioSpecAsync(track, resolvedDur)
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
                    syncAudioFxPlaybackRuntime()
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
                                val clearLoading = s.playbackNotice is PlaybackNotice.Loading
                                if (!s.isAudioBuffering && !clearLoading) s
                                else recomputeStatusBanner(
                                    s.copy(
                                        isAudioBuffering = false,
                                        playbackNotice = if (clearLoading) null else s.playbackNotice,
                                    ),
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
                        recomputeStatusBanner(
                            it.copy(
                                isAudioBuffering = false,
                                isPlaying = false,
                                playbackNotice = null,
                            ),
                        )
                    }
                    showTransientBanner("音频流加载失败，请重试或点击「网页登录」授权账号", durationMs = 4500L)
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
                recomputeStatusBanner(
                    it.copy(
                        isAudioBuffering = false,
                        isPlaying = false,
                        playbackNotice = null,
                    ),
                )
            }
            showTransientBanner("音频初始化失败，请重试", durationMs = 4000L)
        }
    }

    private fun probeTrackInfoSpec(
        player: MediaPlayer,
        track: TrackItem,
        dataSource: String,
        durationMs: Long,
    ): AudioStreamSpec {
        var mime: String? = null
        var sampleRate: Int? = null
        var channels: Int? = null
        var bitrateKbps: Int? = null
        var bitDepth: Int? = null

        runCatching {
            val audioFmt = player.trackInfo
                ?.firstOrNull { it.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO }
                ?.format
            if (audioFmt != null) {
                mime = audioFmt.getString(MediaFormat.KEY_MIME)
                if (audioFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    sampleRate = audioFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                }
                if (audioFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    channels = audioFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                }
                if (audioFmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                    val bps = audioFmt.getInteger(MediaFormat.KEY_BIT_RATE)
                    if (bps > 0) bitrateKbps = (bps / 1000).coerceAtLeast(1)
                }
                if (audioFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                    bitDepth = when (audioFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                        AudioFormat.ENCODING_PCM_8BIT -> 8
                        AudioFormat.ENCODING_PCM_16BIT -> 16
                        AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
                        AudioFormat.ENCODING_PCM_32BIT, AudioFormat.ENCODING_PCM_FLOAT -> 32
                        else -> null
                    }
                }
            }
        }

        // For local files, estimate real average bitrate immediately if MediaPlayer didn't populate KEY_BIT_RATE
        if (bitrateKbps == null && !track.audioPath.isNullOrBlank() && durationMs > 1000L) {
            runCatching {
                val sizeBytes = java.io.File(track.audioPath).length()
                if (sizeBytes > 4096L) {
                    bitrateKbps = ((sizeBytes * 8L) / durationMs).toInt().coerceAtLeast(1)
                }
            }
        }

        val curState = _state.value
        return AudioStreamSpec.resolveFromMetadata(
            mimeType = mime,
            pathOrUrl = dataSource,
            sourceType = track.sourceType,
            requestedQuality = curState.audioQuality,
            sampleRateHz = sampleRate,
            bitrateKbps = bitrateKbps,
            channelCount = channels,
            bitDepth = bitDepth,
            isTrialPreview = curState.isTrialPreview,
        )
    }

    private fun probeLocalAudioSpecAsync(track: TrackItem, durationMs: Long) {
        val localPath = track.audioPath ?: return
        scope.launch(Dispatchers.IO) {
            var mime: String? = null
            var sampleRate: Int? = null
            var channels: Int? = null
            var bitrateKbps: Int? = null
            var bitDepth: Int? = null

            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(localPath)
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val m = fmt.getString(MediaFormat.KEY_MIME)
                    if (m?.startsWith("audio/", ignoreCase = true) == true) {
                        mime = m
                        if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                            val bps = fmt.getInteger(MediaFormat.KEY_BIT_RATE)
                            if (bps > 0) bitrateKbps = (bps / 1000).coerceAtLeast(1)
                        }
                        if (fmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            bitDepth = when (fmt.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                                AudioFormat.ENCODING_PCM_8BIT -> 8
                                AudioFormat.ENCODING_PCM_16BIT -> 16
                                AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
                                AudioFormat.ENCODING_PCM_32BIT, AudioFormat.ENCODING_PCM_FLOAT -> 32
                                else -> null
                            }
                        }
                        break
                    }
                }
            } catch (_: Throwable) {
                // Fallback to MediaMetadataRetriever below
            } finally {
                runCatching { extractor.release() }
            }

            if (bitrateKbps == null) {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(localPath)
                    val br = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                    if (br != null && br > 0) bitrateKbps = (br / 1000).coerceAtLeast(1)
                } catch (_: Throwable) {
                    // Fallback to file size / duration
                } finally {
                    runCatching { mmr.release() }
                }
            }

            if (bitrateKbps == null && durationMs > 1000L) {
                runCatching {
                    val sizeBytes = java.io.File(localPath).length()
                    if (sizeBytes > 4096L) {
                        bitrateKbps = ((sizeBytes * 8L) / durationMs).toInt().coerceAtLeast(1)
                    }
                }
            }

            val refined = AudioStreamSpec.resolveFromMetadata(
                mimeType = mime,
                pathOrUrl = localPath,
                sourceType = track.sourceType,
                requestedQuality = _state.value.audioQuality,
                sampleRateHz = sampleRate,
                bitrateKbps = bitrateKbps,
                channelCount = channels,
                bitDepth = bitDepth,
                isTrialPreview = false,
            )
            _state.update { s ->
                if (s.currentTrack?.id == track.id) s.copy(currentAudioSpec = refined) else s
            }
        }
    }

    private fun stopMediaPlayer() {
        volumeFadeJob?.cancel()
        volumeFadeJob = null
        usingPreparedMediaPlayer = false
        wowFlutterJob?.cancel()
        wowFlutterJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        fftAnalyzer?.release()
        audioFxController.release()
        mp?.let { player ->
            runCatching { player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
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
        autoSkipJob?.cancel()
        autoSkipJob = scope.launch {
            delay(1400L)
            if (_state.value.currentTrack?.title == failedTitle && !_state.value.isPlaying) {
                nextTrack()
            }
        }
    }

    fun togglePlayPause() {
        autoSkipJob?.cancel()
        autoSkipJob = null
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
        syncAudioFxPlaybackRuntime()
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
        mediaPlayer?.let { mp ->
            if (usingPreparedMediaPlayer) {
                runCatching { mp.seekTo(clamped.toInt()) }
            }
        }
        scheduleSaveQueueSession()
        syncAudioFxPlaybackRuntime()
        bumpClockSyncEpoch()
    }

    private fun resolveActivePlaybackPool(s: PlayerUiState): List<TrackItem> =
        activeQueue.ifEmpty {
            when (s.currentSource) {
                MusicSourceType.NETEASE_CLOUD -> neteaseTracks
                MusicSourceType.QQ_MUSIC -> qqTracks
                MusicSourceType.KUGOU_MUSIC -> kugouTracks
                MusicSourceType.BODIAN_MUSIC -> bodianTracks
                MusicSourceType.YOUTUBE_MUSIC -> ytmTracks
                MusicSourceType.FN_MUSIC -> fnMusicTracks
                MusicSourceType.LX_MUSIC -> lxMusicTracks
                MusicSourceType.DEMO_SHOWCASE -> demoTracks
                MusicSourceType.LOCAL_DEVICE -> localTracks
                MusicSourceType.NAVIDROME_SUBSONIC -> subsonicTracks
                MusicSourceType.PC_FOLIA_STAGE -> remoteSearchTracks
            }
        }

    fun nextTrack() {
        autoSkipJob?.cancel()
        autoSkipJob = null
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
        autoSkipJob?.cancel()
        autoSkipJob = null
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
        if (mode.supportsCompanionWindow) {
            lastCompanionCompatibleMode = mode
            LaunchModeBus.setCompanionMode(mode.id)
        }
        VisualConfigPrefsStore.saveVisualizerModeSelection(
            context = appContext,
            mode = mode,
            activeModVisualizerId = null,
        )
        _state.update {
            it.copy(
                activeModVisualizerId = null,
                visualConfig = it.visualConfig.copy(visualizerMode = mode),
            )
        }
    }

    fun setBackgroundMode(mode: FoliaBackgroundMode) {
        appContext?.getSharedPreferences(VisualConfigPrefsStore.PREFS_NAME, Context.MODE_PRIVATE)?.edit()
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
        var nextPalName: String? = null
        _state.update {
            val nextCfg = transform(it.visualConfig)
            if (nextCfg.palette != it.visualConfig.palette) {
                nextPalName = nextCfg.palette.name
            }
            it.copy(visualConfig = nextCfg)
        }
        nextPalName?.let { palName ->
            VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_VISUAL_PALETTE_ID, palName)
        }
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
                    )
                }
                showTransientBanner(
                    if (list.isNotEmpty()) "已同步电脑端播放队列 ${list.size} 首" else "电脑端当前播放队列为空",
                )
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
        stageConnectJob?.cancel()
        stageConnectJob = scope.launch {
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
        stageConnectJob?.cancel()
        stageConnectJob = null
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
            if (snap.positionMs != null) {
                _telemetry.update { it.copy(positionMs = snap.positionMs) }
            }
            _state.update { s ->
                s.copy(
                    isPlaying = snap.isPlaying ?: s.isPlaying,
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
        val nextDur = (snap.durationMs ?: incomingTrack.durationMs).coerceAtLeast(1000L)
        val nextPos = snap.positionMs ?: if (trackChanged) 0L else _telemetry.value.positionMs
        _telemetry.update { it.copy(positionMs = nextPos, durationMs = nextDur) }
        _state.update { s ->
            s.copy(
                currentTrack = resolvedTrack,
                playingSourceTile = if (trackChanged) trackOriginTiles[resolvedTrack.id] else s.playingSourceTile,
                isExternalStageDriven = true,
                isPlaying = snap.isPlaying ?: s.isPlaying,
                durationMs = nextDur,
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
        subsonicConnectJob?.cancel()
        subsonicConnectJob = scope.launch {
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

    // --- YouTube Music Guest Mode, fnOS FnMusic & LX Music Custom Script Configuration ---

    fun setYtmGuestEnabled(enabled: Boolean) {
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putBoolean("ytm_guest_enabled", enabled)
            ?.apply()
        _state.update { it.copy(ytmGuestEnabled = enabled) }
        if (enabled && sourceRegistry?.getRunState(MusicSourceType.YOUTUBE_MUSIC) != SourceRunState.ENABLED) {
            sourceRegistry?.setRunState(MusicSourceType.YOUTUBE_MUSIC, SourceRunState.ENABLED)
            syncRegistryStateToUi()
        }
        showTransientBanner(if (enabled) "YouTube Music 访客直听已开启" else "YouTube Music 访客直听已关闭")
        if (_state.value.currentSource == MusicSourceType.YOUTUBE_MUSIC) {
            loadExploreWall(MusicSourceType.YOUTUBE_MUSIC, _state.value.exploreCategory)
        }
    }

    fun updateFnMusicConfig(serverUrl: String, username: String, password: String) {
        _state.update {
            it.copy(
                fnMusicConfig = it.fnMusicConfig.copy(
                    serverUrl = serverUrl.trim(),
                    username = username.trim(),
                    password = password,
                ),
            )
        }
    }

    fun connectFnMusic(serverUrl: String, username: String, password: String) {
        val ctx = appContext ?: return
        val cleanServer = serverUrl.trim()
        val cleanUser = username.trim()
        _state.update {
            it.copy(
                fnMusicConfig = it.fnMusicConfig.copy(
                    serverUrl = cleanServer,
                    username = cleanUser,
                    password = password,
                    statusMessage = "正在连接飞牛音乐…",
                ),
            )
        }
        fnConnectJob?.cancel()
        fnConnectJob = scope.launch {
            val res = fnMusicClient.login(ctx, cleanServer, cleanUser, password)
            res.onSuccess { cfg ->
                sourceRegistry?.setRunState(MusicSourceType.FN_MUSIC, SourceRunState.ENABLED)
                syncRegistryStateToUi()
                _state.update { it.copy(fnMusicConfig = cfg) }
                showTransientBanner("飞牛音乐已连接：${cfg.nickname.ifBlank { cfg.username }}")
                if (_state.value.currentSource == MusicSourceType.FN_MUSIC) {
                    loadExploreWall(MusicSourceType.FN_MUSIC, _state.value.exploreCategory)
                }
            }.onFailure { err ->
                val msg = err.message?.takeIf { it.isNotBlank() } ?: "飞牛音乐连接失败"
                _state.update {
                    it.copy(
                        fnMusicConfig = it.fnMusicConfig.copy(
                            connected = false,
                            statusMessage = "连接失败：$msg",
                        ),
                    )
                }
                showTransientBanner("飞牛音乐登录失败：$msg")
            }
        }
    }

    fun disconnectFnMusic() {
        val ctx = appContext ?: return
        fnConnectJob?.cancel()
        fnConnectJob = null
        val prevCfg = _state.value.fnMusicConfig
        fnMusicTracks = emptyList()
        scope.launch {
            fnMusicClient.logout(ctx, prevCfg)
            val resetCfg = fnMusicClient.loadSavedConfig(ctx)
            _state.update { s ->
                s.copy(
                    fnMusicConfig = resetCfg,
                    tracks = if (s.currentSource == MusicSourceType.FN_MUSIC) emptyList() else s.tracks,
                )
            }
            showTransientBanner("已断开飞牛音乐连接")
            if (_state.value.currentSource == MusicSourceType.FN_MUSIC) {
                loadExploreWall(MusicSourceType.FN_MUSIC, _state.value.exploreCategory)
            }
        }
    }

    private suspend fun importAndValidateLxScript(
        ctx: Context,
        rawText: String,
        fileName: String,
    ): Result<Pair<LxMusicScriptRecord, LxMusicConfig>> = runCatching {
        val code = LxMusicScriptStore.normalizeLxScript(rawText)
        LxMusicScriptStore.validateLxScript(code).getOrThrow()

        val cleanFileName = fileName.trim().ifBlank { "custom.js" }.take(120)
        val fallbackName = cleanFileName.substringBeforeLast('.').ifBlank { "LX Script" }
        val header = LxMusicScriptStore.parseLxHeader(code, fallbackName)
        val existingScripts = withContext(Dispatchers.IO) { lxScriptStore.loadConfig(ctx).scripts }
        val reuseId = existingScripts.firstOrNull { existing ->
            !cleanFileName.equals("custom.js", ignoreCase = true) &&
                existing.fileName.equals(cleanFileName, ignoreCase = true) &&
                existing.name.equals(header.name, ignoreCase = true)
        }?.id ?: java.util.UUID.randomUUID().toString()

        val provisional = LxMusicScriptRecord(
            id = reuseId,
            name = header.name,
            version = header.version.ifBlank { "1.0.0" },
            author = header.author,
            description = header.description,
            homepage = header.homepage,
            fileName = cleanFileName,
        )

        val declaredSources = lxSandbox.validateAndLoadScript(ctx, code, provisional).getOrThrow()
        val finalRecord = LxMusicScriptStore.buildScriptRecord(
            code = code,
            fileName = cleanFileName,
            declaredSources = declaredSources,
            id = provisional.id,
        )
        val platformActions = declaredSources.mapValues { (_, pair) -> pair.first }
        val savedCfg = withContext(Dispatchers.IO) {
            lxScriptStore.saveScript(ctx, finalRecord, code, platformActions)
        }
        finalRecord to savedCfg
    }

    fun importLxScriptFromText(rawText: String, fileName: String = "custom.js") {
        val ctx = appContext ?: return
        if (rawText.isBlank()) {
            val msg = "LX 音源脚本内容不能为空"
            _state.update { it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = msg)) }
            showTransientBanner(msg)
            return
        }
        scope.launch {
            _state.update {
                it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = "正在沙盒校验 LX 音源脚本…"))
            }
            val res = importAndValidateLxScript(ctx, rawText, fileName)
            res.onSuccess { (record, savedCfg) ->
                sourceRegistry?.setRunState(MusicSourceType.LX_MUSIC, SourceRunState.ENABLED)
                syncRegistryStateToUi()
                _state.update { it.copy(lxMusicConfig = savedCfg) }
                val platformsText = record.supportedPlatforms
                    .joinToString("/") { LxMusicScriptStore.platformShortName(it) }
                showTransientBanner("已导入 LX 音源「${record.name}」（$platformsText）")
                if (_state.value.currentSource == MusicSourceType.LX_MUSIC) {
                    loadExploreWall(MusicSourceType.LX_MUSIC, _state.value.exploreCategory)
                }
            }.onFailure { err ->
                val msg = err.message?.takeIf { it.isNotBlank() } ?: "LX 脚本校验失败"
                _state.update {
                    it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = "导入失败：$msg"))
                }
                showTransientBanner("LX 脚本导入失败：$msg")
            }
        }
    }

    fun importLxScriptFromUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            val msg = "请输入 LX 音源脚本链接"
            _state.update { it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = msg)) }
            showTransientBanner(msg)
            return
        }
        scope.launch {
            _state.update {
                it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = "正在下载 LX 音源脚本…"))
            }
            val dlRes = lxScriptStore.downloadScriptFromUrl(trimmed)
            dlRes.onSuccess { (fileName, rawText) ->
                importLxScriptFromText(rawText, fileName)
            }.onFailure { err ->
                val msg = err.message?.takeIf { it.isNotBlank() } ?: "下载脚本失败"
                _state.update {
                    it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = "下载失败：$msg"))
                }
                showTransientBanner("LX 脚本下载失败：$msg")
            }
        }
    }

    fun scanExternalLxScripts() {
        val ctx = appContext ?: return
        scope.launch {
            _state.update {
                it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = "正在扫描外部 LX 脚本目录…"))
            }
            val files = withContext(Dispatchers.IO) { lxScriptStore.scanExternalScriptsDir() }
            if (files.isEmpty()) {
                val msg = "未在 ${LxMusicScriptStore.EXTERNAL_SCRIPTS_DIR} 找到 .js/.json 音源脚本"
                _state.update { it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = msg)) }
                showTransientBanner(msg)
                return@launch
            }
            var okCount = 0
            var failCount = 0
            var lastError: String? = null
            var latestCfg = _state.value.lxMusicConfig
            for (file in files) {
                val raw = withContext(Dispatchers.IO) {
                    runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                }
                if (raw.isNullOrBlank()) {
                    failCount++
                    lastError = "${file.name} 内容为空"
                    continue
                }
                val res = importAndValidateLxScript(ctx, raw, file.name)
                res.onSuccess { (_, cfg) ->
                    okCount++
                    latestCfg = cfg
                }.onFailure { err ->
                    failCount++
                    lastError = "${file.name}: ${err.message ?: "校验失败"}"
                }
            }
            if (okCount > 0) {
                sourceRegistry?.setRunState(MusicSourceType.LX_MUSIC, SourceRunState.ENABLED)
                syncRegistryStateToUi()
                val summary = if (failCount > 0) {
                    "已导入 $okCount 个 LX 脚本（$failCount 个失败）"
                } else {
                    "已导入 $okCount 个 LX 音源脚本"
                }
                _state.update {
                    it.copy(
                        lxMusicConfig = latestCfg.copy(
                            statusMessage = if (failCount > 0) "${latestCfg.statusMessage} · $failCount 个失败" else latestCfg.statusMessage,
                        ),
                    )
                }
                showTransientBanner(summary)
                if (_state.value.currentSource == MusicSourceType.LX_MUSIC) {
                    loadExploreWall(MusicSourceType.LX_MUSIC, _state.value.exploreCategory)
                }
            } else {
                val msg = "扫描到 ${files.size} 个文件但全部校验失败：${lastError ?: "非有效 LX 脚本"}"
                _state.update { it.copy(lxMusicConfig = it.lxMusicConfig.copy(statusMessage = msg)) }
                showTransientBanner(msg)
            }
        }
    }

    fun selectLxScript(scriptId: String) {
        val ctx = appContext ?: return
        val updated = lxScriptStore.selectScript(ctx, scriptId)
        lxSandbox.reset()
        _state.update { it.copy(lxMusicConfig = updated) }
        val activeName = updated.activeScript?.name ?: scriptId
        showTransientBanner("已切换 LX 音源：$activeName")
        if (_state.value.currentSource == MusicSourceType.LX_MUSIC) {
            loadExploreWall(MusicSourceType.LX_MUSIC, _state.value.exploreCategory)
        }
    }

    fun setLxActivePlatform(platform: String) {
        val ctx = appContext ?: return
        val updated = lxScriptStore.setActivePlatform(ctx, platform)
        _state.update { it.copy(lxMusicConfig = updated) }
        showTransientBanner("LX 曲库平台：${LxMusicScriptStore.platformDisplayName(updated.activePlatform)}")
        if (_state.value.currentSource == MusicSourceType.LX_MUSIC) {
            loadExploreWall(MusicSourceType.LX_MUSIC, _state.value.exploreCategory)
        }
    }

    fun removeLxScript(scriptId: String) {
        val ctx = appContext ?: return
        val updated = lxScriptStore.removeScript(ctx, scriptId)
        lxSandbox.reset()
        if (!updated.connected) {
            lxMusicTracks = emptyList()
        }
        _state.update { s ->
            s.copy(
                lxMusicConfig = updated,
                tracks = if (!updated.connected && s.currentSource == MusicSourceType.LX_MUSIC) emptyList() else s.tracks,
            )
        }
        showTransientBanner("已移除 LX 音源脚本")
        if (_state.value.currentSource == MusicSourceType.LX_MUSIC) {
            loadExploreWall(MusicSourceType.LX_MUSIC, _state.value.exploreCategory)
        }
    }

    fun refreshLocalMusic(silent: Boolean = false) {
        val ctx = appContext ?: return
        localScanJob?.cancel()
        localScanJob = scope.launch {
            val found = LocalDeviceMusicScanner.scan(ctx)
            localTracks = found
            var wasLocalView = false
            _state.update { s ->
                val isLocalView = s.currentSource == MusicSourceType.LOCAL_DEVICE &&
                    s.exploreCategory !in listOf(ExploreCategory.LIKED, ExploreCategory.RECENT)
                wasLocalView = isLocalView
                recomputeStatusBanner(
                    s.copy(
                        tracks = if (s.currentSource == MusicSourceType.LOCAL_DEVICE) found else s.tracks,
                        exploreTiles = if (isLocalView) buildFallbackTilesFromTracks(MusicSourceType.LOCAL_DEVICE, found) else s.exploreTiles,
                        isLoadingExplore = if (isLocalView) false else s.isLoadingExplore,
                        exploreEmptyNotice = if (isLocalView) {
                            if (found.isEmpty()) EMPTY_BANNER_LOCAL else null
                        } else {
                            s.exploreEmptyNotice
                        },
                    ),
                )
            }
            if (!silent && (!wasLocalView || found.isNotEmpty())) {
                showTransientBanner("已扫描头显本地曲目 ${found.size} 首")
            }
            // Background online cover matching for coverless local tracks (capped at 12 per scan)
            val needCovers = found.filter { it.coverUrl.isNullOrBlank() }.take(12)
            for (item in needCovers) {
                val matched = resolveOnlineCoverForLocalTrack(ctx, item)
                if (!matched.isNullOrBlank()) {
                    applyResolvedLocalCover(item.id, matched)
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
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_CHROME_THEME_MODE, mode.id)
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
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SHOW_TRANSLATION, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showTranslation = enabled)) }
        showTransientBanner(if (enabled) "歌词中文译文：已显示" else "歌词中文译文：已隐藏")
    }

    fun setShowPhonetic(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SHOW_PHONETIC, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showPhonetic = enabled)) }
        showTransientBanner(if (enabled) "歌词音译/罗马音：已显示" else "歌词音译/罗马音：已隐藏")
    }

    fun setShowHarmonySubtitle(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SHOW_HARMONY_SUBTITLE, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showHarmonySubtitle = enabled)) }
        showTransientBanner(if (enabled) "顶部伴唱/和声字幕：已显示" else "顶部伴唱/和声字幕：已隐藏")
    }

    fun setShowNowPlayingCard(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SHOW_NOW_PLAYING_CARD, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showNowPlayingCard = enabled)) }
        showTransientBanner(if (enabled) "切歌报幕卡片：已开启" else "切歌报幕卡片：已关闭")
    }

    fun setHandwritingEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_HANDWRITING_ENABLED, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(handwritingEnabled = enabled)) }
        showTransientBanner(if (enabled) "汉字笔顺手写生成：已开启" else "汉字笔顺手写生成：已关闭")
    }

    fun setMirrorLayoutEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_MIRROR_LAYOUT_ENABLED, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(mirrorLayoutEnabled = enabled)) }
        showTransientBanner(if (enabled) "左右镜像构图：已开启" else "左右镜像构图：已恢复默认")
    }

    fun setPendoloHubView(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_PENDOLO_HUB_VIEW, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(pendoloHubView = enabled)) }
        showTransientBanner(if (enabled) "时计轮轴俯视视角：已开启" else "时计轮轴俯视视角：已关闭")
    }

    fun setFilmPostProcessEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_FILM_POST_PROCESS, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(filmPostProcessEnabled = enabled)) }
        showTransientBanner(if (enabled) "胶片颗粒与转场后处理：已开启" else "胶片颗粒与转场后处理：已关闭")
    }

    fun setMetaphorNegative(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_METAPHOR_NEGATIVE, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(metaphorNegative = enabled)) }
        showTransientBanner(if (enabled) "隐喻胶片负片：已开启" else "隐喻胶片正片：已切换")
    }

    fun setMachiScene(preset: MachiScenePreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_MACHI_SCENE, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiScene = preset)) }
        showTransientBanner("町景街区：${preset.displayName}")
    }

    fun setMachiWeather(preset: MachiWeatherPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_MACHI_WEATHER, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiWeather = preset)) }
        showTransientBanner("町景天气：${preset.displayName}")
    }

    fun setNebbiaScene(preset: NebbiaScenePreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_NEBBIA_SCENE, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nebbiaScene = preset)) }
        showTransientBanner("雾笺玻璃景致：${preset.displayName}")
    }

    fun setTuneScene(preset: TuneScenePreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_TUNE_SCENE, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(tuneScene = preset)) }
        showTransientBanner("调谐远景：${preset.displayName}")
    }

    fun setTuneCharacter(preset: TuneCharacterPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_TUNE_CHARACTER, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(tuneCharacter = preset)) }
        showTransientBanner("调谐律动角色：${preset.displayName}")
    }

    fun setTiltColorPreset(preset: TiltColorPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_TILT_COLOR, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(tiltColorPreset = preset)) }
        showTransientBanner("倾诉撞色：${preset.displayName}")
    }

    fun setHanabiColorPreset(preset: HanabiColorPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_HANABI_COLOR, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(hanabiColorPreset = preset)) }
        showTransientBanner("花火配色：${preset.displayName}")
    }

    fun setMonetPortraitStyle(style: MonetPortraitStyle) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_MONET_PORTRAIT_STYLE, style.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetPortraitStyle = style)) }
        showTransientBanner("莫奈肖像画框：${style.displayName}")
    }

    fun setStageFollowsChromeTheme(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_STAGE_FOLLOWS_CHROME_THEME, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(stageFollowsChromeTheme = enabled)) }
        showTransientBanner(if (enabled) "舞台配色跟随外观：已开启" else "舞台配色跟随外观：已关闭（固定深色舞台）")
    }

    fun setNomandOriginalColors(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_NOMAND_ORIGINAL_COLORS, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nomandOriginalColors = enabled)) }
        showTransientBanner(if (enabled) "漫游保留封面原色：已开启" else "漫游保留封面原色：已关闭")
    }

    fun setSoraBlank(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SORA_BLANK, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(soraBlank = enabled)) }
        showTransientBanner(if (enabled) "空·纯静背景：已开启" else "空·纯静背景：已关闭")
    }

    fun setBackgroundOverlayEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_BG_READABILITY_OVERLAY_ENABLED, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(backgroundOverlayEnabled = enabled)) }
        showTransientBanner(if (enabled) "可读性叠色：已开启" else "可读性叠色：已关闭")
    }

    fun setBackgroundOverlayOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        VisualConfigPrefsStore.putFloat(appContext, VisualConfigPrefsStore.KEY_BG_READABILITY_OVERLAY_OPACITY, clamped)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(backgroundOverlayOpacity = clamped)) }
    }

    fun setLyricFontStyle(style: LyricFontStyle) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_LYRIC_FONT_STYLE, style.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(lyricFontStyle = style)) }
        showTransientBanner("歌词字体风格：${style.displayName}")
    }

    fun setAnimationIntensity(intensity: LyricAnimationIntensity) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_ANIMATION_INTENSITY, intensity.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(animationIntensity = intensity)) }
        showTransientBanner("动画律动强度：${intensity.displayName}")
    }

    fun setLumiereTrailsEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_LUMIERE_TRAILS, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(lumiereTrailsEnabled = enabled)) }
    }

    fun setLumiereColorMix(preset: LumiereColorMixPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_LUMIERE_COLOR_MIX, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(lumiereColorMix = preset)) }
        showTransientBanner("绘光混色：${preset.displayName}")
    }

    fun setCappellaAvatarSource(source: CappellaAvatarSource) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_CAPPELLA_AVATAR, source.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(cappellaAvatarSource = source)) }
        showTransientBanner("群唱头像来源：${source.displayName}")
    }

    fun setCappellaShowEmoji(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_CAPPELLA_EMOJI, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(cappellaShowEmoji = enabled)) }
    }

    fun setMachiTimeOfDay(preset: MachiTimePreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_MACHI_TIME, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiTimeOfDay = preset)) }
        showTransientBanner("町景时段：${preset.displayName}")
    }

    fun setMachiMotionEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_MACHI_MOTION, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(machiMotionEnabled = enabled)) }
    }

    fun setNebbiaAppear(preset: NebbiaAppearPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_NEBBIA_APPEAR, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nebbiaAppear = preset)) }
        showTransientBanner("雾笺出现方式：${preset.displayName}")
    }

    fun setNebbiaFade(preset: NebbiaFadePreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_NEBBIA_FADE, preset.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(nebbiaFade = preset)) }
        showTransientBanner("雾笺消散方式：${preset.displayName}")
    }

    fun setMetaphorFlipPaperInk(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_METAPHOR_FLIP_PAPER_INK, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(metaphorFlipPaperInk = enabled)) }
    }

    fun setMetaphorTransitionsEnabled(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_METAPHOR_TRANSITIONS, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(metaphorTransitionsEnabled = enabled)) }
    }

    fun setTemperaColorMode(mode: TemperaColorMode) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_TEMPERA_COLOR, mode.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(temperaColorMode = mode)) }
        showTransientBanner("凝彩色彩模式：${mode.displayName}")
    }

    fun setTemperaWholeLine(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_TEMPERA_WHOLE_LINE, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(temperaWholeLine = enabled)) }
    }

    fun setFumeTrackingMode(mode: FumeTrackingMode) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_FUME_TRACKING, mode.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(fumeTrackingMode = mode)) }
        showTransientBanner("浮名镜头追焦：${mode.displayName}")
    }

    fun setFumeShowPrintMarks(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_FUME_PRINT_MARKS, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(fumeShowPrintMarks = enabled)) }
    }

    fun setCladdaghShowAxisLine(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_CLADDAGH_AXIS_LINE, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(claddaghShowAxisLine = enabled)) }
    }

    fun setClassicWordRotation(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_CLASSIC_WORD_ROTATION, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(classicWordRotation = enabled)) }
    }

    fun setPartitaShowGuideLines(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_PARTITA_GUIDE_LINES, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(partitaShowGuideLines = enabled)) }
    }

    fun setSonnetShowGuide(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SONNET_GUIDE, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(sonnetShowGuide = enabled)) }
    }

    fun setMonetShowPortrait(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_MONET_SHOW_PORTRAIT, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetShowPortrait = enabled)) }
    }

    fun setMonetAudioVis(preset: MonetAudioVisPreset) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_MONET_AUDIO_VIS, preset.id)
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
        val liveAdjustedPos = (_telemetry.value.positionMs - _state.value.visualConfig.lyricOffsetMs).coerceAtLeast(0L)
        val resolvedActive = LyricParser.resolveActiveState(sanitized, liveAdjustedPos)
        _telemetry.value = _telemetry.value.copy(activeLyric = resolvedActive)
        _state.update {
            it.copy(
                parsedLyrics = sanitized,
                isPureMusicTrack = pureMusic,
                lyricFormatLabel = if (pureMusic) "纯音乐" else formatLabel,
                activeLyric = resolvedActive,
            )
        }
        bumpClockSyncEpoch()
        syncAiThemeForCurrentTrack(triggerAutoIfEligible = true)
    }

    fun setFilterLyricCredits(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_FILTER_LYRIC_CREDITS, enabled)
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
                allowBodian = canUseSourceForRescueOrMatching(MusicSourceType.BODIAN_MUSIC),
                allowNetEase = canUseSourceForRescueOrMatching(MusicSourceType.NETEASE_CLOUD) ||
                    track?.sourceType == MusicSourceType.NETEASE_CLOUD,
                allowAmll = true,
                allowLrcLib = true,
                preferredTrack = track,
            )
            _state.update {
                it.copy(
                    isSearchingLyrics = false,
                    lyricCandidates = found,
                )
            }
            showTransientBanner(
                if (found.isEmpty()) "未找到「$effectiveQuery」的候选歌词" else "找到 ${found.size} 个歌词候选版本",
            )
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
        fun canSearchArtistOn(src: MusicSourceType): Boolean {
            val desc = FoliaSourcePluginRegistry.descriptorFor(src)
            if (!desc.supportsArtistSearch) return false
            return when (src) {
                MusicSourceType.FN_MUSIC,
                MusicSourceType.LX_MUSIC -> FoliaSourcePluginRegistry.isSourceReady(src, s)
                MusicSourceType.YOUTUBE_MUSIC ->
                    sourceRegistry?.getRunState(src) == SourceRunState.ENABLED
                else -> canUseSourceForRescueOrMatching(src)
            }
        }
        val targetSource = preferredSource
            ?: s.currentTrack?.sourceType?.takeIf(::canSearchArtistOn)
            ?: s.currentSource.takeIf(::canSearchArtistOn)
            ?: MusicSourceType.KUGOU_MUSIC

        val originLabel = if (s.surfaceMode == StudioSurfaceMode.ORIGINAL_PLAYER_STAGE) "播放页" else "书库"
        val fallbackCover = s.currentTrack?.takeIf {
            it.artist.contains(rawArtist, ignoreCase = true)
        }?.coverUrl
        val fallbackAccent = s.currentTrack?.paletteHint?.accentHex ?: 0xFF5F5F62L

        val placeholder = ArtistProfileData(
            artistName = rawArtist,
            sourceType = targetSource,
            avatarUrl = fallbackCover,
            originLabel = originLabel,
            accentColorHex = fallbackAccent,
        )

        expandedTileJob?.cancel()
        artistProfileJob?.cancel()
        _state.update {
            it.copy(
                surfaceMode = StudioSurfaceMode.SPATIAL_EXPLORE_WALL,
                expandedTile = null,
                expandedTileTracks = emptyList(),
                isLoadingExpandedTile = false,
                activeArtistProfile = placeholder,
                isLoadingArtistProfile = true,
                artistAlbumFilterQuery = "",
                artistShowingAllSongs = false,
            )
        }
        artistProfileJob = scope.launch {
            val profile = ArtistProfileFetcher.fetchProfile(
                context = ctx,
                artistName = rawArtist,
                sourceType = targetSource,
                originLabel = originLabel,
                fallbackCoverUrl = fallbackCover,
                fallbackAccentHex = fallbackAccent,
                netEaseClient = netEaseClient,
                ytmClient = ytmClient,
                fnMusicClient = fnMusicClient,
                fnMusicConfig = _state.value.fnMusicConfig,
                lxCatalogClient = lxCatalogClient,
                lxMusicConfig = _state.value.lxMusicConfig,
                localTracks = localTracks,
                allowKuGouMetadataEnrich = canUseSourceForRescueOrMatching(MusicSourceType.KUGOU_MUSIC),
            )
            var applied = false
            _state.update { cur ->
                val active = cur.activeArtistProfile
                if (active != null && active.artistName == rawArtist && active.sourceType == targetSource) {
                    applied = true
                    cur.copy(
                        activeArtistProfile = profile,
                        isLoadingArtistProfile = false,
                    )
                } else {
                    cur
                }
            }
            if (applied && profile.topSongs.isEmpty() && profile.albums.isEmpty()) {
                showTransientBanner("未检索到「$rawArtist」的相关作品")
            }
        }
    }

    fun closeArtistProfile() {
        artistProfileJob?.cancel()
        artistProfileJob = null
        val prevOrigin = _state.value.activeArtistProfile?.originLabel
        _state.update {
            it.copy(
                activeArtistProfile = null,
                isLoadingArtistProfile = false,
                artistAlbumFilterQuery = "",
                artistShowingAllSongs = false,
                surfaceMode = if (prevOrigin == "播放页" && it.currentTrack != null) {
                    StudioSurfaceMode.ORIGINAL_PLAYER_STAGE
                } else {
                    it.surfaceMode
                },
            )
        }
    }

    fun refreshArtistProfile() {
        val active = _state.value.activeArtistProfile ?: return
        openArtistHotSongs(artistName = active.artistName, preferredSource = active.sourceType)
    }

    fun toggleArtistAllSongs() {
        _state.update {
            if (it.activeArtistProfile == null) it
            else it.copy(artistShowingAllSongs = !it.artistShowingAllSongs)
        }
    }

    fun updateArtistAlbumFilter(query: String) {
        _state.update {
            if (it.activeArtistProfile == null) it
            else it.copy(artistAlbumFilterQuery = query)
        }
    }

    fun playArtistTopSongs(shuffle: Boolean = false, morphToStage: Boolean = false) {
        val s = _state.value
        val profile = s.activeArtistProfile ?: return
        val list = if (s.artistShowingAllSongs) {
            profile.allSongs.ifEmpty { profile.topSongs }
        } else {
            profile.topSongs.ifEmpty { profile.allSongs }
        }
        if (list.isEmpty()) {
            showTransientBanner("暂无可播放曲目")
            return
        }
        if (shuffle) {
            _state.update { it.copy(playbackOrderMode = PlaybackOrderMode.SHUFFLE) }
        }
        syncActiveQueue(list)
        val first = if (shuffle) list.random() else list.first()
        playTrack(first, autoStart = true, morphToStage = morphToStage)
    }

    fun enqueueArtistTopSongs() {
        val s = _state.value
        val profile = s.activeArtistProfile ?: return
        val list = if (s.artistShowingAllSongs) {
            profile.allSongs.ifEmpty { profile.topSongs }
        } else {
            profile.topSongs.ifEmpty { profile.allSongs }
        }
        if (list.isEmpty()) {
            showTransientBanner("暂无可加入队列的曲目")
            return
        }
        appendTracksToQueue(list, "${profile.artistName} 热门歌曲")
    }

    fun playTrackInArtistProfile(track: TrackItem) {
        val s = _state.value
        val profile = s.activeArtistProfile
        val list = if (profile != null) {
            if (s.artistShowingAllSongs) profile.allSongs.ifEmpty { profile.topSongs }
            else profile.topSongs.ifEmpty { profile.allSongs }
        } else {
            emptyList()
        }
        if (list.isNotEmpty()) {
            syncActiveQueue(list)
        }
        playTrack(track, autoStart = true, morphToStage = true)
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
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.LIKED)) {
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
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.LIKED)) {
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
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.LIKED)) {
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
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.LIKED)) {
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
            if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.LIKED)) {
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
                if (_state.value.exploreCategory in listOf(ExploreCategory.MY_PLAYLISTS, ExploreCategory.LIKED)) {
                    refreshExploreWall()
                }
                val msg = "已恢复：收藏 ${summary.likedCount} 首 · 自建歌单 ${summary.customPlaylistCount} 个"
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
                foliumModSurfaceOverrides = store.getSurfaceOverrides(),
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

    fun setFoliumModSurfaceOverride(modId: String, override: FoliumModSurfaceOverride) {
        val store = visualModStore ?: return
        store.setSurfaceOverride(modId, override)
        val modName = _state.value.installedVisualMods.firstOrNull { it.id == modId }?.name ?: modId
        _state.update { it.copy(foliumModSurfaceOverrides = store.getSurfaceOverrides()) }
        showTransientBanner("模组图层策略（$modName）：${override.shortLabel}")
    }

    fun cycleFoliumModSurfaceOverride(modId: String) {
        val cur = _state.value.foliumModSurfaceOverrides[modId] ?: FoliumModSurfaceOverride.AUTO
        setFoliumModSurfaceOverride(modId, cur.cycleNext())
    }

    fun updateFoliumRegistrySnapshot(rawJson: String) {
        val snapshot = FoliumVisualModStore.parseRegistrySnapshotJson(rawJson)
        scope.launch {
            var clearedViz = false
            var clearedBg = false
            _state.update { s ->
                val activeVizValid = s.activeModVisualizerId == null ||
                    snapshot.visualizers.any { it.fullId == s.activeModVisualizerId }
                val activeBgValid = s.activeModBackgroundId == null ||
                    snapshot.backgrounds.any { it.fullId == s.activeModBackgroundId }
                clearedViz = !activeVizValid
                clearedBg = !activeBgValid
                val updatedMods = s.installedVisualMods.map { mod ->
                    mod.copy(errorMessage = snapshot.modErrors[mod.id])
                }
                s.copy(
                    foliumRegistry = snapshot,
                    installedVisualMods = updatedMods,
                    activeModVisualizerId = if (activeVizValid) s.activeModVisualizerId else null,
                    activeModBackgroundId = if (activeBgValid) s.activeModBackgroundId else null,
                )
            }
            if (clearedViz || clearedBg) {
                appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()?.apply {
                    if (clearedViz) remove("active_mod_visualizer_id")
                    if (clearedBg) remove("active_mod_background_id")
                }?.apply()
            }
        }
    }

    private var lastOptimizedModPerfMode: FoliumModPerformanceMode = FoliumModPerformanceMode.BALANCED

    fun setFoliumModPerformanceMode(mode: FoliumModPerformanceMode) {
        if (mode.isOptimized) {
            lastOptimizedModPerfMode = mode
        }
        appContext?.getSharedPreferences("folia_spatial_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putString("folium_mod_perf_mode", mode.id)
            ?.apply {
                if (mode.isOptimized) {
                    putString("folium_mod_perf_last_optimized", mode.id)
                }
            }
            ?.apply()
        _state.update { it.copy(foliumModPerformanceMode = mode) }
        showTransientBanner(
            if (mode.isOptimized) {
                "社区模组性能优化：${mode.displayName}"
            } else {
                "社区模组性能优化：已关闭（原生 2.0×）"
            },
        )
    }

    fun setOptimizeCommunityModPerformance(enabled: Boolean) {
        val target = if (enabled) {
            lastOptimizedModPerfMode.takeIf { it.isOptimized } ?: FoliumModPerformanceMode.BALANCED
        } else {
            FoliumModPerformanceMode.NATIVE
        }
        setFoliumModPerformanceMode(target)
    }

    fun buildFoliumModsBootstrapJson(): String {
        val s = _state.value
        val store = visualModStore ?: return """{"enabled":false,"mods":[],"params":{}}"""
        return store.buildBootstrapJson(
            visualModsEnabled = s.visualModsEnabled,
            activeModVizId = s.activeModVisualizerId,
            activeModBgId = s.activeModBackgroundId,
            perfMode = s.foliumModPerformanceMode,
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
        FoliaHttpClients.newClient(
            connectTimeoutSec = 5L,
            readTimeoutSec = 6L,
            callTimeoutSec = 8L,
            followRedirects = true,
        )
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

    internal fun installMarketModByIdAndSelect(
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
        // Session-only toggle: cold starts always default to 有限墙模式 OFF.
        _state.update { it.copy(bravaisFiniteWallMode = enabled) }
        showTransientBanner(if (enabled) "有限墙模式：已开启" else "有限墙模式：已关闭")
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

    private fun syncAudioFxPlaybackRuntime() {
        val s = _state.value
        val playing = s.isPlaying && usingPreparedMediaPlayer && mediaPlayer != null
        val effectiveVol = if (s.isMuted) 0f else s.appVolume.coerceIn(0f, 1f)
        audioFxController.updatePlaybackContext(isPlaying = playing, effectiveVolume = effectiveVol)

        val wow = if (s.audioEqState.enabled) s.audioEqState.effects.wow.coerceIn(0f, 1f) else 0f
        if (playing && wow > 0.01f) {
            if (wowFlutterJob?.isActive != true) {
                wowFlutterJob = tickerScope.launch {
                    val startNs = System.nanoTime()
                    while (isActive) {
                        val cur = _state.value
                        val mp = mediaPlayer
                        val activeWow = if (cur.audioEqState.enabled) cur.audioEqState.effects.wow.coerceIn(0f, 1f) else 0f
                        if (!cur.isPlaying || !usingPreparedMediaPlayer || mp == null || activeWow <= 0.01f) {
                            break
                        }
                        val tSec = (System.nanoTime() - startNs) / 1_000_000_000.0
                        val slowWow = kotlin.math.sin(tSec * 2.0 * kotlin.math.PI * 0.58)
                        val fastFlutter = kotlin.math.sin(tSec * 2.0 * kotlin.math.PI * 5.60) * 0.28
                        val pitchDelta = ((slowWow + fastFlutter) * 0.024 * activeWow).toFloat()
                        val targetPitch = (1.0f + pitchDelta).coerceIn(0.92f, 1.08f)
                        val targetSpeed = cur.playbackSpeed.coerceIn(0.5f, 2.0f)
                        runCatching {
                            if (mediaPlayer === mp && usingPreparedMediaPlayer) {
                                mp.playbackParams = mp.playbackParams.setSpeed(targetSpeed).setPitch(targetPitch)
                            }
                        }
                        delay(60L)
                    }
                    // Restore neutral pitch cleanly on exit
                    val mp = mediaPlayer
                    if (mp != null && usingPreparedMediaPlayer) {
                        runCatching {
                            mp.playbackParams = mp.playbackParams
                                .setSpeed(_state.value.playbackSpeed.coerceIn(0.5f, 2.0f))
                                .setPitch(1.0f)
                        }
                    }
                }
            }
        } else {
            wowFlutterJob?.cancel()
            wowFlutterJob = null
            val mp = mediaPlayer
            if (mp != null && usingPreparedMediaPlayer) {
                runCatching {
                    val curParams = mp.playbackParams
                    if (kotlin.math.abs(curParams.pitch - 1.0f) > 0.002f) {
                        mp.playbackParams = curParams
                            .setSpeed(s.playbackSpeed.coerceIn(0.5f, 2.0f))
                            .setPitch(1.0f)
                    }
                }
            }
        }
    }

    private fun applyAndPersistEq(next: AudioEqState) {
        _state.update { it.copy(audioEqState = next) }
        AudioEqPrefsStore.save(appContext, next)
        audioFxController.apply(next)
        syncAudioFxPlaybackRuntime()
    }

    private fun commitManualEqEdit(
        cur: AudioEqState,
        nextBands: List<Float>,
        nextEffects: AudioEffectChainParams,
    ) {
        val targetPreset = if (cur.preset.isCustomSlot) cur.preset else AudioEqPreset.CUSTOM_1
        val slotIdx = targetPreset.customSlotIndex.coerceIn(0, 1)
        val slots = List(2) { idx ->
            if (idx == slotIdx) {
                AudioEqCustomSlot(bandGainsDb = nextBands, effects = nextEffects)
            } else {
                cur.customSlots.getOrElse(idx) { AudioEqCustomSlot() }
            }
        }
        applyAndPersistEq(
            cur.copy(
                enabled = true,
                preset = targetPreset,
                bandGainsDb = nextBands,
                effects = nextEffects,
                customSlots = slots,
            ),
        )
    }

    fun setAudioEqEnabled(enabled: Boolean) {
        applyAndPersistEq(_state.value.audioEqState.copy(enabled = enabled))
    }

    fun selectAudioEqPreset(preset: AudioEqPreset) {
        val cur = _state.value.audioEqState
        val next = if (preset.isCustomSlot) {
            val slot = cur.customSlots.getOrElse(preset.customSlotIndex.coerceIn(0, 1)) { AudioEqCustomSlot() }
            cur.copy(
                enabled = true,
                preset = preset,
                bandGainsDb = slot.bandGainsDb,
                effects = slot.effects.sanitized(),
            )
        } else {
            cur.copy(
                enabled = true,
                preset = preset,
                bandGainsDb = preset.bandGainsDb,
                effects = preset.effects.sanitized(),
            )
        }
        applyAndPersistEq(next)
    }

    fun setAudioEqBandGain(bandIndex: Int, gainDb: Float) {
        val cur = _state.value.audioEqState
        if (bandIndex !in EQ_BAND_FREQUENCIES_HZ.indices) return
        val nextBands = cur.normalizedBands().toMutableList()
        nextBands[bandIndex] = ((gainDb.coerceIn(-12f, 12f) * 2f).roundToInt() / 2f)
        commitManualEqEdit(cur, nextBands, cur.effects.sanitized())
    }

    fun setAudioEffectParam(param: AudioEffectParamId, value: Float) {
        val cur = _state.value.audioEqState
        val nextEffects = cur.effects.sanitized().withParam(param, value)
        commitManualEqEdit(cur, cur.normalizedBands(), nextEffects)
    }

    fun resetActiveAudioEqSlot() {
        val cur = _state.value.audioEqState
        val flatBands = AudioEqPreset.FLAT.bandGainsDb
        val flatEffects = AudioEffectChainParams.NEUTRAL
        if (cur.preset.isCustomSlot) {
            val slotIdx = cur.preset.customSlotIndex.coerceIn(0, 1)
            val nextSlots = List(2) { idx ->
                if (idx == slotIdx) AudioEqCustomSlot(flatBands, flatEffects)
                else cur.customSlots.getOrElse(idx) { AudioEqCustomSlot() }
            }
            applyAndPersistEq(
                cur.copy(
                    bandGainsDb = flatBands,
                    effects = flatEffects,
                    customSlots = nextSlots,
                ),
            )
        } else {
            applyAndPersistEq(
                cur.copy(
                    preset = AudioEqPreset.FLAT,
                    bandGainsDb = flatBands,
                    effects = flatEffects,
                ),
            )
        }
    }

    fun setMonetDescriptionMode(mode: MonetDescriptionMode) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_MONET_DESC_MODE, mode.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(monetDescriptionMode = mode)) }
    }

    fun setShowSongNoteOnMonet(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_SHOW_SONG_NOTE_ON_MONET, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(showSongNoteOnMonet = enabled)) }
    }

    fun setStageSceneMode(mode: FoliaStageSceneMode) {
        VisualConfigPrefsStore.putString(appContext, VisualConfigPrefsStore.KEY_STAGE_SCENE_MODE, mode.id)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(stageSceneMode = mode)) }
        showTransientBanner("场景：${mode.displayName}")
    }

    fun setSceneBeatReactive(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_STAGE_SCENE_BEAT_REACTIVE, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(sceneBeatReactive = enabled)) }
    }

    fun setScenePulseIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        VisualConfigPrefsStore.putFloat(appContext, VisualConfigPrefsStore.KEY_STAGE_SCENE_PULSE_INTENSITY, clamped)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(scenePulseIntensity = clamped)) }
    }

    fun setSceneBorderGlow(enabled: Boolean) {
        VisualConfigPrefsStore.putBoolean(appContext, VisualConfigPrefsStore.KEY_STAGE_SCENE_BORDER_GLOW, enabled)
        _state.update { it.copy(visualConfig = it.visualConfig.copy(sceneBorderGlow = enabled)) }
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
