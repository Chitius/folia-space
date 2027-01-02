package com.example.foliaspatial.p7f3a9c12.model

enum class MusicSourceType(val displayName: String, val shortLabel: String) {
    QQ_MUSIC("QQ 音乐", "QQ音乐"),
    KUGOU_MUSIC("酷狗音乐", "酷狗"),
    BODIAN_MUSIC("波点音乐", "波点"),
    YOUTUBE_MUSIC("YouTube Music", "YTM"),
    LOCAL_DEVICE("头显本地音乐", "本地"),
    DEMO_SHOWCASE("内置逐字精选", "精选"),
    NAVIDROME_SUBSONIC("Navidrome 自托管", "NAS"),
    FN_MUSIC("飞牛音乐 fnOS", "飞牛"),
    LX_MUSIC("LX 洛雪音源", "洛雪"),
    PC_FOLIA_STAGE("PC Folia 联动", "PC联动"),
    NETEASE_CLOUD("网易云音乐", "网易云"),
}

enum class SourceTier(val badgeLabel: String) {
    CORE_HOST("核心内置"),
    BUILTIN_MOD("内置音源"),
    EXTERNAL_PLUGIN("第三方模组"),
}

enum class SourceRunState(val shortLabel: String, val description: String) {
    ENABLED("启用", "显示在顶栏并支持浏览、搜索与播放"),
    MATCHING_ONLY("仅匹配", "不在顶栏显示，仅用于匿名歌词与信息匹配"),
    DISABLED("停用", "完全停用，不发起该平台请求；队列中已有曲目保留"),
}

data class SourceEntryUiState(
    val source: MusicSourceType,
    val tier: SourceTier,
    val runState: SourceRunState,
    val installed: Boolean = true,
    val keepForMatching: Boolean = false,
    val pluginId: String? = null,
    val subtitle: String = "",
)

data class CustomSourcePluginSummary(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val apiBase: String,
    val enabled: Boolean = true,
)

enum class OnlineAudioQuality(val id: String, val displayName: String, val shortLabel: String) {
    STANDARD("standard", "标准 128k", "标准"),
    EXHIGH("exhigh", "极高 320k", "极高"),
    LOSSLESS("lossless", "无损 FLAC", "无损");

    companion object {
        fun fromId(id: String?): OnlineAudioQuality =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EXHIGH
    }
}

enum class ChromeThemeMode(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String,
) {
    LIGHT_PEARL("light", "浅色", "浅色", "通透浅色液态玻璃"),
    OBSIDIAN_DARK("dark", "深色", "深色", "沉稳烟熏黑曜面板");

    fun resolveIsDark(isStageOrCompanion: Boolean = false): Boolean = this == OBSIDIAN_DARK

    fun next(): ChromeThemeMode = if (this == LIGHT_PEARL) OBSIDIAN_DARK else LIGHT_PEARL

    companion object {
        fun fromId(id: String?): ChromeThemeMode =
            if (id.equals("dark", ignoreCase = true)) OBSIDIAN_DARK else LIGHT_PEARL
    }
}

data class LyricCandidate(
    val id: String,
    val providerLabel: String,
    val formatLabel: String,
    val title: String,
    val artist: String,
    val durationMs: Long = 0L,
    val isWordByWord: Boolean = false,
    val hasTranslation: Boolean = false,
    val hasPhonetic: Boolean = false,
    val rawLyrics: String,
    val previewSnippet: String = "",
)

data class BoundLyricRecord(
    val trackId: String,
    val providerLabel: String,
    val formatLabel: String,
    val rawLyrics: String,
    val boundAtMs: Long = System.currentTimeMillis(),
)

data class CustomUserPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val accentColorHex: Long = 0xFF70D6FF,
    val tracks: List<TrackItem> = emptyList(),
) {
    fun toPlaylistTile(): PlaylistTile =
        PlaylistTile(
            id = "custom_pl_$id",
            sourceType = tracks.firstOrNull()?.sourceType ?: MusicSourceType.LOCAL_DEVICE,
            title = "★ $name",
            subtitle = "自建混编歌单 · ${tracks.size} 首",
            coverUrl = tracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
            trackCount = tracks.size,
            accentColorHex = accentColorHex,
            isFeaturedFrontLayer = true,
            preloadedTracks = tracks,
        )
}

data class BackupImportSummary(
    val likedCount: Int,
    val customPlaylistCount: Int,
    val offsetCount: Int,
    val boundLyricCount: Int,
    val songNoteCount: Int = 0,
)

enum class StudioSurfaceMode {
    SPATIAL_EXPLORE_WALL,
    ORIGINAL_PLAYER_STAGE,
}

enum class BravaisDisplayMode(val displayName: String, val shortLabel: String) {
    FEATHERED_BORDERLESS("渐隐", "渐隐"),
    CLASSIC_RECT("平铺", "平铺"),
}

enum class PlaybackOrderMode(val displayName: String, val shortLabel: String) {
    SEQUENTIAL("顺序播放", "顺序"),
    SHUFFLE("随机播放", "随机"),
    REPEAT_ONE("单曲循环", "单曲");

    fun next(): PlaybackOrderMode = when (this) {
        SEQUENTIAL -> SHUFFLE
        SHUFFLE -> REPEAT_ONE
        REPEAT_ONE -> SEQUENTIAL
    }
}

data class PlaybackTelemetry(
    val positionMs: Long = 0L,
    val durationMs: Long = 48_000L,
    val beatEnergy: Float = 0f,
    val spectrum: List<Float> = List(16) { 0.1f },
    val audioFft: AudioFftSnapshot = AudioFftSnapshot(),
    val activeLyric: ActiveLyricState = ActiveLyricState(),
)

enum class ExploreCategory(val displayName: String) {
    RECOMMEND("推荐星墙"),
    TOPLIST("热歌榜单"),
    DAILY_30("每日推荐"),
    LIKED("我喜欢"),
    RECENT("最近播放"),
    MY_PLAYLISTS("我的歌单"),
    PERSONAL_FM("私人漫游"),
}

enum class SpatialSearchKind(val indexLabel: String, val displayLabel: String) {
    SONG("01", "单曲"),
    ALBUM("02", "专辑"),
    PLAYLIST("03", "歌单"),
}

enum class SpatialSearchDockSide {
    RIGHT,
    LEFT,
}

data class SpatialSearchPanelState(
    val open: Boolean = false,
    val dockSide: SpatialSearchDockSide = SpatialSearchDockSide.RIGHT,
    val query: String = "",
    val submittedQuery: String = "",
    val activeSource: MusicSourceType = MusicSourceType.KUGOU_MUSIC,
    val activeKind: SpatialSearchKind = SpatialSearchKind.SONG,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val songs: List<TrackItem> = emptyList(),
    val albums: List<PlaylistTile> = emptyList(),
    val playlists: List<PlaylistTile> = emptyList(),
    val totalCount: Int? = null,
    val hasMore: Boolean = false,
    val page: Int = 1,
    val recentQueries: List<String> = emptyList(),
)

data class ArtistProfileData(
    val artistName: String,
    val artistId: String = "",
    val sourceType: MusicSourceType,
    val avatarUrl: String? = null,
    val description: String = "",
    val aliases: List<String> = emptyList(),
    val trackCount: Int = 0,
    val albumCount: Int = 0,
    val topSongs: List<TrackItem> = emptyList(),
    val albums: List<PlaylistTile> = emptyList(),
    val allSongs: List<TrackItem> = emptyList(),
    val originLabel: String = "书库",
    val accentColorHex: Long = 0xFF5F5F62,
)

data class PlaylistTile(
    val id: String,
    val sourceType: MusicSourceType,
    val title: String,
    val subtitle: String,
    val coverUrl: String?,
    val localCoverPath: String? = null,
    val trackCount: Int = 0,
    val playCount: Long = 0L,
    val accentColorHex: Long = 0xFF70D6FF,
    val isFeaturedFrontLayer: Boolean = false,
    val isToplist: Boolean = false,
    val isAlbum: Boolean = false,
    val albumArtist: String = "",
    val releaseYear: String = "",
    val preloadedTracks: List<TrackItem> = emptyList(),
) {
    fun isAlbumCollection(): Boolean =
        isAlbum ||
            id.startsWith("kg_album_") ||
            id.startsWith("qq_album_") ||
            id.startsWith("ncm_album_") ||
            id.startsWith("artist_album_") ||
            id.startsWith("album_") ||
            id.startsWith("fn_album_") ||
            id.startsWith("ytm_album_")
}

enum class QrLoginPlatform(val displayName: String) {
    QQ("QQ 音乐"),
    KUGOU("酷狗音乐"),
    BODIAN("波点音乐"),
    YOUTUBE_MUSIC("YouTube Music"),
    NETEASE("网易云音乐"),
}

data class OnlineAccountSession(
    val platform: QrLoginPlatform,
    val loggedIn: Boolean = false,
    val userId: String = "",
    val nickname: String = "游客模式（点击网页登录）",
    val avatarUrl: String? = null,
)

data class QrLoginUiState(
    val visible: Boolean = false,
    val platform: QrLoginPlatform = QrLoginPlatform.QQ,
    val qrKeyOrSig: String = "",
    val qrPngBytes: ByteArray? = null,
    val statusText: String = "请使用网页登录自动提取 Cookie",
    val isPolling: Boolean = false,
)

data class ToastNotice(
    val id: Long,
    val message: String,
    val durationMs: Long = 3200L,
)

sealed interface PlaybackNotice {
    val message: String
    val authRequired: Boolean get() = false

    data class Loading(override val message: String) : PlaybackNotice
    data class TrialPreview(
        val source: MusicSourceType,
        override val message: String,
    ) : PlaybackNotice {
        override val authRequired: Boolean = true
    }

    data class Error(
        override val message: String,
        val source: MusicSourceType? = null,
        override val authRequired: Boolean = false,
    ) : PlaybackNotice
}

/**
 * Built-in visualizer modes powered directly by the embedded folia-major (v0.8.4) Web core.
 * Excludes "diorama" per user preference.
 */
enum class FoliaVisualizerMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val supportsSpatialLayerSplit: Boolean = true,
    val clipsToShapedCanvasInStereo: Boolean = false,
) {
    TUNE("tune", "调谐", "复古像素字符画场景与节拍小人陪伴", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    SONNET("sonnet", "商籁", "短线边框与镂空巨字轮番铺开如翻动诗稿", supportsSpatialLayerSplit = true, clipsToShapedCanvasInStereo = true),
    TEMPERA("tempera", "凝彩", "成片色块与细密网点重组，字压色块翻出反色", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    LUMIERE("lumiere", "绘光", "体积光穿过烟雾与浮尘，逐词照亮蚀刻", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    HANABI("hanabi", "花火", "夜空烟火绽放与星屑光晕", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    MACHI("machi", "町景", "霓虹雨夜街景与景深运镜", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    NEBBIA("nebbia", "雾笺", "细雨薄雾与手写笔触流动", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    METAPHOR("metaphor", "隐喻", "意象剪影与网点胶片质感", supportsSpatialLayerSplit = false, clipsToShapedCanvasInStereo = true),
    CLASSIC("classic", "流光", "单行大字居中，逐字旋转点亮并随呼吸轻浮", supportsSpatialLayerSplit = true),
    CADENZA("cadenza", "心象", "整句拆成单字散落画面，如脑海浮起的碎片", supportsSpatialLayerSplit = true),
    PARTITA("partita", "云阶", "阶梯乐章式语义错落排版", supportsSpatialLayerSplit = true),
    FUME("fume", "浮名", "错落衬线排版与四角星线框", supportsSpatialLayerSplit = true, clipsToShapedCanvasInStereo = true),
    TILT("tilt", "倾诉", "斜向张力构图与双色分割", supportsSpatialLayerSplit = true),
    CLADDAGH("claddagh", "回环", "倾斜椭圆双轨韵律环绕", supportsSpatialLayerSplit = true),
    MONET("monet", "莫奈", "印象派柔焦肖像与呼吸涟漪", supportsSpatialLayerSplit = true),
    PENDOLO("pendolo", "时计", "精密机械星盘与弧线歌词", supportsSpatialLayerSplit = true),
    CAPPELLA("cappella", "群唱", "气泡对唱流与角色头像", supportsSpatialLayerSplit = true),
    STILL("still", "静止", "单行歌词静置中央，极简低负载构图", supportsSpatialLayerSplit = true);

    val supportsCompanionWindow: Boolean
        get() = this != MACHI && this != NEBBIA

    fun usesNativeFluidBackdrop(nebbiaScene: NebbiaScenePreset = NebbiaScenePreset.NIGHT): Boolean = when (this) {
        HANABI, STILL, METAPHOR, MACHI, TUNE, TEMPERA -> false
        NEBBIA -> nebbiaScene == NebbiaScenePreset.BACKDROP
        else -> true
    }

    /**
     * Modes that own an exclusive non-fluid background rendered natively on Plane 0 (`z = 0dp`)
     * so stereo ON and OFF share 100% identical background pixels while keeping Web transparent.
     */
    fun usesDedicatedStagePlane0Backdrop(): Boolean =
        this == HANABI || this == STILL

    companion object {
        fun fromId(id: String?): FoliaVisualizerMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LUMIERE
    }
}

enum class VisualizerStageSurface {
    MAIN_STAGE,
    COMPANION,
}

data class VisualizerSurfaceSyncDecision(
    val targetBuiltInMode: FoliaVisualizerMode,
    val targetModVisualizerId: String?,
    val fallbackNotice: String?,
)

/**
 * Pure deterministic visualizer compatibility resolver when transitioning between
 * Main Lyric Stage and transparent borderless Companion Lyrics.
 * Preserves the exact active style (built-in or community mod) whenever supported,
 * and falls back cleanly with a user-facing banner notice when incompatible.
 */
fun resolveVisualizerForSurface(
    targetSurface: VisualizerStageSurface,
    currentBuiltInMode: FoliaVisualizerMode,
    visualModsEnabled: Boolean,
    activeModVisualizerId: String?,
    registeredVisualizers: List<FoliumRegisteredVisualizer>,
    installedVisualMods: List<FoliumModManifest>,
    surfaceOverrides: Map<String, FoliumModSurfaceOverride>,
    lastCompanionCompatibleMode: FoliaVisualizerMode = FoliaVisualizerMode.LUMIERE,
): VisualizerSurfaceSyncDecision {
    val safeFallbackBuiltIn = when {
        currentBuiltInMode.supportsCompanionWindow -> currentBuiltInMode
        lastCompanionCompatibleMode.supportsCompanionWindow -> lastCompanionCompatibleMode
        else -> FoliaVisualizerMode.LUMIERE
    }
    if (targetSurface == VisualizerStageSurface.MAIN_STAGE) {
        return VisualizerSurfaceSyncDecision(
            targetBuiltInMode = currentBuiltInMode,
            targetModVisualizerId = if (visualModsEnabled) activeModVisualizerId else null,
            fallbackNotice = null,
        )
    }

    val cleanModId = if (visualModsEnabled) activeModVisualizerId?.trim()?.takeIf { it.isNotEmpty() } else null
    if (cleanModId != null) {
        val regViz = registeredVisualizers.firstOrNull { it.fullId == cleanModId }
        val modId = regViz?.modId ?: cleanModId.removePrefix("mod:").substringBefore(':')
        val manifest = installedVisualMods.firstOrNull { it.id == modId }
        val meta = manifest?.foliaSpace ?: regViz?.foliaSpace
        val override = surfaceOverrides[modId] ?: FoliumModSurfaceOverride.AUTO
        val allowedInCompanion = FoliumSpatialCapabilityResolver.supportsCompanion(
            registeredHostBackground = regViz?.hostBackground ?: true,
            meta = meta,
            override = override,
        )
        return if (allowedInCompanion) {
            VisualizerSurfaceSyncDecision(
                targetBuiltInMode = safeFallbackBuiltIn,
                targetModVisualizerId = cleanModId,
                fallbackNotice = null,
            )
        } else {
            val label = regViz?.label?.takeIf { it.isNotBlank() }
                ?: manifest?.name?.takeIf { it.isNotBlank() }
                ?: modId
            VisualizerSurfaceSyncDecision(
                targetBuiltInMode = safeFallbackBuiltIn,
                targetModVisualizerId = null,
                fallbackNotice = "$label 样式不兼容当前舞台，已切换为 ${safeFallbackBuiltIn.displayName}",
            )
        }
    }

    return if (currentBuiltInMode.supportsCompanionWindow) {
        VisualizerSurfaceSyncDecision(
            targetBuiltInMode = currentBuiltInMode,
            targetModVisualizerId = null,
            fallbackNotice = null,
        )
    } else {
        VisualizerSurfaceSyncDecision(
            targetBuiltInMode = safeFallbackBuiltIn,
            targetModVisualizerId = null,
            fallbackNotice = "${currentBuiltInMode.displayName} 样式不兼容当前舞台，已切换为 ${safeFallbackBuiltIn.displayName}",
        )
    }
}

enum class FoliaBackgroundMode(
    val id: String,
    val displayName: String,
) {
    COMMON("common", "通用"),
    MONET("monet", "莫奈"),
    NOMAND("nomand", "漫游"),
    LATENT("latent", "隐现"),
    SORA("sora", "空");

    companion object {
        fun fromId(id: String?): FoliaBackgroundMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LATENT
    }
}

enum class LatentDisplayMode(
    val id: String,
    val displayName: String,
) {
    DITHERING("dithering", "像素"),
    MESH("mesh", "流体"),
    BOTH("both", "混合");

    companion object {
        fun fromId(id: String?): LatentDisplayMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BOTH
    }
}

enum class MachiScenePreset(val id: String, val displayName: String) {
    AUTO("auto", "自动"),
    KONBINI("konbini", "便利店"),
    STATION("station", "加油站"),
    KOWLOON("kowloon", "城寨酒吧");

    companion object {
        fun fromId(id: String?): MachiScenePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

enum class MachiTimePreset(val id: String, val displayName: String) {
    AUTO("auto", "自动"),
    DAY("day", "白天"),
    DUSK("dusk", "黄昏"),
    NIGHT("night", "夜间");

    companion object {
        fun fromId(id: String?): MachiTimePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

enum class MachiWeatherPreset(val id: String, val displayName: String) {
    AUTO("auto", "自动"),
    RAIN("rain", "雨夜"),
    SNOW("snow", "落雪"),
    CLEAR("clear", "晴朗"),
    FOG("fog", "薄雾");

    companion object {
        fun fromId(id: String?): MachiWeatherPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: RAIN
    }
}

enum class NebbiaScenePreset(
    val id: String,
    val displayName: String,
    val glassMode: String,
) {
    NIGHT("night", "夜街细雨", "rain"),
    SNOW_NIGHT("snowNight", "雪夜路灯", "snow"),
    AQUARIUM("aquarium", "深海水母", "dew"),
    BACKDROP("backdrop", "透出流体", "rain");

    companion object {
        fun fromId(id: String?): NebbiaScenePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NIGHT
    }
}

enum class NebbiaAppearPreset(val id: String, val displayName: String) {
    AUTO("auto", "手指书写"),
    BREATH("breath", "哈气书写"),
    FADE("fade", "渐显");

    companion object {
        fun fromId(id: String?): NebbiaAppearPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

enum class NebbiaFadePreset(val id: String, val displayName: String) {
    FOG("fog", "慢慢起雾"),
    WIPE("wipe", "手指抹除");

    companion object {
        fun fromId(id: String?): NebbiaFadePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FOG
    }
}

enum class TuneScenePreset(val id: String, val displayName: String) {
    AUTO("auto", "自动"),
    FLIGHT("flight", "飞行"),
    HILLS("hills", "山丘"),
    ROOM("room", "屋里"),
    SNOW("snow", "雪地");

    companion object {
        fun fromId(id: String?): TuneScenePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

enum class TuneCharacterPreset(val id: String, val displayName: String) {
    ORIGINAL("original", "原版"),
    FOLIA("folia", "Folia"),
    CHATGPT("chatgpt", "ChatGPT"),
    CLAUDE("claude", "Claude"),
    DEEPSEEK("deepseek", "DeepSeek"),
    GEMINI("gemini", "Gemini"),
    KIMI("kimi", "Kimi"),
    GLM("glm", "GLM");

    companion object {
        fun fromId(id: String?): TuneCharacterPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FOLIA
    }
}

enum class TiltColorPreset(val id: String, val displayName: String) {
    DEFAULT("default", "双色 1"),
    SWAP("swap", "双色 2"),
    ACCENT_ALL("accentAll", "全强调"),
    PRIMARY_ALL("primaryAll", "全主色");

    companion object {
        fun fromId(id: String?): TiltColorPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class LyricFontStyle(val id: String, val displayName: String) {
    SERIF("serif", "衬线"),
    SANS("sans", "无衬线"),
    MONO("mono", "等宽");

    companion object {
        fun fromId(id: String?): LyricFontStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SERIF
    }
}

enum class LyricAnimationIntensity(val id: String, val displayName: String) {
    CALM("calm", "平静"),
    NORMAL("normal", "标准"),
    CHAOTIC("chaotic", "混乱");

    companion object {
        fun fromId(id: String?): LyricAnimationIntensity =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

enum class LumiereColorMixPreset(
    val id: String,
    val displayName: String,
    val mixRatio: Float,
) {
    CHAMPAGNE("champagne", "香槟金", 0.15f),
    BALANCED("balanced", "均衡", 0.50f),
    COVER("cover", "封面色", 0.85f);

    companion object {
        fun fromId(id: String?): LumiereColorMixPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BALANCED
    }
}

enum class CappellaAvatarSource(val id: String, val displayName: String) {
    COVER("cover", "专辑封面"),
    BUILTIN("builtin", "内置角色"),
    SOLID("solid", "纯色徽章");

    companion object {
        fun fromId(id: String?): CappellaAvatarSource =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: COVER
    }
}

enum class TemperaColorMode(val id: String, val displayName: String) {
    DUO("duo", "主题双色"),
    MONO("mono", "黑白灰"),
    GRADIENT("gradient", "封面渐变");

    companion object {
        fun fromId(id: String?): TemperaColorMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DUO
    }
}

enum class FumeTrackingMode(val id: String, val displayName: String) {
    SMOOTH("smooth", "平滑"),
    SNAP("snap", "定格");

    companion object {
        fun fromId(id: String?): FumeTrackingMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SMOOTH
    }
}

enum class MonetAudioVisPreset(val id: String, val displayName: String) {
    OFF("off", "关闭"),
    BARS("bars", "柱状"),
    LINE("line", "线条");

    companion object {
        fun fromId(id: String?): MonetAudioVisPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OFF
    }
}

enum class HanabiColorPreset(val id: String, val displayName: String) {
    MIXED("mixed", "混合"),
    VIVID("vivid", "绚彩"),
    THEME("theme", "主题色");

    companion object {
        fun fromId(id: String?): HanabiColorPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MIXED
    }
}

enum class MonetPortraitStyle(val id: String, val displayName: String) {
    GALLERY_RECT("rectangular", "竖幅画廊框"),
    SQUARE("square", "圆角方画");

    companion object {
        fun fromId(id: String?): MonetPortraitStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GALLERY_RECT
    }
}

data class AudioFftSnapshot(
    val audioPower255: Float = 18f,
    val bass255: Float = 18f,
    val lowMid255: Float = 14f,
    val mid255: Float = 14f,
    val vocal255: Float = 16f,
    val treble255: Float = 10f,
    val spectrum64: List<Int> = List(64) { 12 },
    val sourceLabel: String = "FFT 就绪",
)

enum class ThemePaletteId(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val deepBgHex: Long,
    val webBgHex: String,
    val webPrimaryHex: String,
    val webAccentHex: String,
    val webSecondaryHex: String,
    val lightBgHex: Long,
    val lightPrimaryHex: Long,
    val lightSecondaryHex: Long,
    val lightAccentHex: Long,
    val lightWebBgHex: String,
    val lightWebPrimaryHex: String,
    val lightWebAccentHex: String,
    val lightWebSecondaryHex: String,
) {
    FOLIA_DEFAULT(
        displayName = "原版默认",
        primaryHex = 0xFFF4F4F5,
        secondaryHex = 0xFF71717A,
        accentHex = 0xFFF4F4F5,
        deepBgHex = 0xFF09090B,
        webBgHex = "#09090b",
        webPrimaryHex = "#f4f4f5",
        webAccentHex = "#f4f4f5",
        webSecondaryHex = "#71717a",
        lightBgHex = 0xFFF5F5F4,
        lightPrimaryHex = 0xFF1C1917,
        lightSecondaryHex = 0xFF44403C,
        lightAccentHex = 0xFFEA580C,
        lightWebBgHex = "#f5f5f4",
        lightWebPrimaryHex = "#1c1917",
        lightWebAccentHex = "#ea580c",
        lightWebSecondaryHex = "#44403c",
    ),
    FOLIA_NOIR(
        displayName = "墨黑暖金",
        primaryHex = 0xFFE4E4E7,
        secondaryHex = 0xFF71717A,
        accentHex = 0xFFF5B841,
        deepBgHex = 0xFF09090B,
        webBgHex = "#09090b",
        webPrimaryHex = "#e4e4e7",
        webAccentHex = "#f5b841",
        webSecondaryHex = "#60a5fa",
        lightBgHex = 0xFFF6F2EA,
        lightPrimaryHex = 0xFF1C1917,
        lightSecondaryHex = 0xFF57534E,
        lightAccentHex = 0xFFB45309,
        lightWebBgHex = "#f6f2ea",
        lightWebPrimaryHex = "#1c1917",
        lightWebAccentHex = "#b45309",
        lightWebSecondaryHex = "#57534e",
    ),
    AURORA(
        displayName = "流光冰蓝",
        primaryHex = 0xFFE8F1FF,
        secondaryHex = 0xFF6BA8FF,
        accentHex = 0xFF70D6FF,
        deepBgHex = 0xFF070B14,
        webBgHex = "#070b14",
        webPrimaryHex = "#e8f1ff",
        webAccentHex = "#70d6ff",
        webSecondaryHex = "#818cf8",
        lightBgHex = 0xFFF2F6FC,
        lightPrimaryHex = 0xFF0F172A,
        lightSecondaryHex = 0xFF475569,
        lightAccentHex = 0xFF0284C7,
        lightWebBgHex = "#f2f6fc",
        lightWebPrimaryHex = "#0f172a",
        lightWebAccentHex = "#0284c7",
        lightWebSecondaryHex = "#475569",
    ),
    TWILIGHT(
        displayName = "暮光琥珀",
        primaryHex = 0xFFF8EFE4,
        secondaryHex = 0xFFD97757,
        accentHex = 0xFFFFBA6B,
        deepBgHex = 0xFF0F0B0D,
        webBgHex = "#0f0b0d",
        webPrimaryHex = "#f8efe4",
        webAccentHex = "#ffba6b",
        webSecondaryHex = "#d97757",
        lightBgHex = 0xFFFAF3EC,
        lightPrimaryHex = 0xFF291811,
        lightSecondaryHex = 0xFF6B4E40,
        lightAccentHex = 0xFFC2410C,
        lightWebBgHex = "#faf3ec",
        lightWebPrimaryHex = "#291811",
        lightWebAccentHex = "#c2410c",
        lightWebSecondaryHex = "#6b4e40",
    ),
    SAKURA(
        displayName = "绯樱雾影",
        primaryHex = 0xFFF9EEF4,
        secondaryHex = 0xFFD884B0,
        accentHex = 0xFFFF9EC4,
        deepBgHex = 0xFF0E0910,
        webBgHex = "#0e0910",
        webPrimaryHex = "#f9eef4",
        webAccentHex = "#ff9ec4",
        webSecondaryHex = "#a78bfa",
        lightBgHex = 0xFFFBF3F7,
        lightPrimaryHex = 0xFF2B1622,
        lightSecondaryHex = 0xFF6E4B5E,
        lightAccentHex = 0xFFBE185D,
        lightWebBgHex = "#fbf3f7",
        lightWebPrimaryHex = "#2b1622",
        lightWebAccentHex = "#be185d",
        lightWebSecondaryHex = "#6e4b5e",
    ),
    EMERALD(
        displayName = "深海青岚",
        primaryHex = 0xFFE6F6F2,
        secondaryHex = 0xFF4CA89B,
        accentHex = 0xFF5EEAD4,
        deepBgHex = 0xFF060E0F,
        webBgHex = "#060e0f",
        webPrimaryHex = "#e6f6f2",
        webAccentHex = "#5eead4",
        webSecondaryHex = "#60a5fa",
        lightBgHex = 0xFFF0F8F6,
        lightPrimaryHex = 0xFF0D2422,
        lightSecondaryHex = 0xFF3E615E,
        lightAccentHex = 0xFF0F766E,
        lightWebBgHex = "#f0f8f6",
        lightWebPrimaryHex = "#0d2422",
        lightWebAccentHex = "#0f766e",
        lightWebSecondaryHex = "#3e615e",
    ),
}

data class LyricSyllable(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)

data class LyricLine(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val syllables: List<LyricSyllable>,
    val backingText: String? = null,
    val translation: String? = null,
    val phonetic: String? = null,
    val isInstrumental: Boolean = false,
    val backingSyllables: List<LyricSyllable> = emptyList(),
    val agentId: String? = null,
    val isSyntheticSyllables: Boolean = false,
) {
    val hasAuthenticWordTimings: Boolean
        get() = !isSyntheticSyllables && syllables.isNotEmpty()
}

data class ActiveLyricState(
    val activeLineIndex: Int = -1,
    val lineProgress: Float = 0f,
    val activeSyllableIndex: Int = -1,
    val syllableProgress: Float = 0f,
)

data class TrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sourceType: MusicSourceType,
    val sourceRef: String = id,
    val providerLabel: String = sourceType.shortLabel,
    val audioPath: String? = null,
    val audioUrl: String? = null,
    val coverUrl: String? = null,
    val lyricFormatHint: String? = null,
    val rawLyrics: String? = null,
    val paletteHint: ThemePaletteId = ThemePaletteId.AURORA,
    val bpm: Int = 92,
    val httpHeaders: Map<String, String> = emptyMap(),
    val numericSongId: Long = 0L,
    val mediaMid: String? = null,
)

const val MIN_STAGE_Z_DEPTH_DP = 12f
const val MAX_STAGE_Z_DEPTH_DP = 38f
const val DEFAULT_STAGE_Z_DEPTH_DP = 24f

data class SpatialVisualConfig(
    val chromeThemeMode: ChromeThemeMode = ChromeThemeMode.LIGHT_PEARL,
    val stageFollowsChromeTheme: Boolean = true,
    val visualizerMode: FoliaVisualizerMode = FoliaVisualizerMode.LUMIERE,
    val backgroundMode: FoliaBackgroundMode = FoliaBackgroundMode.LATENT,
    val latentDisplayMode: LatentDisplayMode = LatentDisplayMode.BOTH,
    val nomandEffectMode: NomandEffectMode = NomandEffectMode.DITHERING,
    val nomandOriginalColors: Boolean = false,
    val soraBlank: Boolean = false,
    val backgroundOverlayEnabled: Boolean = true,
    val backgroundOverlayOpacity: Float = 0.35f,
    val palette: ThemePaletteId = ThemePaletteId.AURORA,
    val lyricFontStyle: LyricFontStyle = LyricFontStyle.SERIF,
    val animationIntensity: LyricAnimationIntensity = LyricAnimationIntensity.NORMAL,
    val backgroundVibrancy: Float = 0.78f,
    val spatialLayeredStage: Boolean = true,
    val zDepthDp: Float = DEFAULT_STAGE_Z_DEPTH_DP,
    val blurInactiveLines: Boolean = true,
    val showTranslation: Boolean = true,
    val showPhonetic: Boolean = true,
    val showHarmonySubtitle: Boolean = true,
    val showNowPlayingCard: Boolean = true,
    val filterLyricCredits: Boolean = true,
    val lyricsFontScale: Float = 1.0f,
    val lyricOffsetMs: Long = 0L,
    val useCoverThemeColors: Boolean = true,
    val randomVisualizerPerSong: Boolean = false,
    val handwritingEnabled: Boolean = false,
    val mirrorLayoutEnabled: Boolean = false,
    val pendoloHubView: Boolean = false,
    val filmPostProcessEnabled: Boolean = false,
    val metaphorNegative: Boolean = true,
    val metaphorFlipPaperInk: Boolean = false,
    val metaphorTransitionsEnabled: Boolean = true,
    val machiScene: MachiScenePreset = MachiScenePreset.AUTO,
    val machiTimeOfDay: MachiTimePreset = MachiTimePreset.AUTO,
    val machiWeather: MachiWeatherPreset = MachiWeatherPreset.RAIN,
    val machiMotionEnabled: Boolean = true,
    val nebbiaScene: NebbiaScenePreset = NebbiaScenePreset.NIGHT,
    val nebbiaAppear: NebbiaAppearPreset = NebbiaAppearPreset.AUTO,
    val nebbiaFade: NebbiaFadePreset = NebbiaFadePreset.FOG,
    val tuneScene: TuneScenePreset = TuneScenePreset.AUTO,
    val tuneCharacter: TuneCharacterPreset = TuneCharacterPreset.FOLIA,
    val tiltColorPreset: TiltColorPreset = TiltColorPreset.DEFAULT,
    val hanabiColorPreset: HanabiColorPreset = HanabiColorPreset.MIXED,
    val lumiereTrailsEnabled: Boolean = true,
    val lumiereColorMix: LumiereColorMixPreset = LumiereColorMixPreset.BALANCED,
    val cappellaAvatarSource: CappellaAvatarSource = CappellaAvatarSource.COVER,
    val cappellaShowEmoji: Boolean = true,
    val temperaColorMode: TemperaColorMode = TemperaColorMode.DUO,
    val temperaWholeLine: Boolean = false,
    val fumeTrackingMode: FumeTrackingMode = FumeTrackingMode.SMOOTH,
    val fumeShowPrintMarks: Boolean = true,
    val claddaghShowAxisLine: Boolean = true,
    val classicWordRotation: Boolean = true,
    val partitaShowGuideLines: Boolean = true,
    val sonnetShowGuide: Boolean = false,
    val monetPortraitStyle: MonetPortraitStyle = MonetPortraitStyle.GALLERY_RECT,
    val monetShowPortrait: Boolean = true,
    val monetAudioVis: MonetAudioVisPreset = MonetAudioVisPreset.OFF,
    val monetDescriptionMode: MonetDescriptionMode = MonetDescriptionMode.AUTO,
    val showSongNoteOnMonet: Boolean = false,
    val stageSceneMode: FoliaStageSceneMode = FoliaStageSceneMode.NONE,
    val sceneBeatReactive: Boolean = false,
    val scenePulseIntensity: Float = 0.68f,
    val sceneBorderGlow: Boolean = false,
) {
    fun isSpatialSplitEffective(
        hasActiveModViz: Boolean = false,
        activeModVizAllowsHostBg: Boolean = true,
        hasActiveModBg: Boolean = false,
    ): Boolean {
        if (!spatialLayeredStage || hasActiveModBg) return false
        if (hasActiveModViz) return activeModVizAllowsHostBg
        return visualizerMode.supportsSpatialLayerSplit &&
            !(visualizerMode == FoliaVisualizerMode.PENDOLO && pendoloHubView)
    }

    fun resolveStageDaylight(): Boolean =
        stageFollowsChromeTheme &&
            !chromeThemeMode.resolveIsDark(isStageOrCompanion = true) &&
            visualizerMode != FoliaVisualizerMode.LUMIERE &&
            visualizerMode != FoliaVisualizerMode.HANABI

    fun usesAutoComputedTypography(): Boolean =
        visualizerMode == FoliaVisualizerMode.SONNET ||
            visualizerMode == FoliaVisualizerMode.TEMPERA ||
            visualizerMode == FoliaVisualizerMode.LUMIERE ||
            visualizerMode == FoliaVisualizerMode.HANABI ||
            visualizerMode == FoliaVisualizerMode.MACHI ||
            visualizerMode == FoliaVisualizerMode.METAPHOR
}

data class StageConnectionState(
    val baseUrl: String = "http://127.0.0.1:32107",
    val token: String = "",
    val connected: Boolean = false,
    val wsConnected: Boolean = false,
    val statusMessage: String = "未连接（USB 直连用 127.0.0.1:32107，填入电脑端 Stage Token 即可）",
    val remoteProvider: String = "qq",
)

data class SubsonicConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val connected: Boolean = false,
    val statusMessage: String = "未配置 Navidrome / Subsonic 服务器",
)

data class FnMusicConfig(
    val serverUrl: String = "",
    val resolvedBaseUrl: String = "",
    val username: String = "",
    val password: String = "",
    val token: String = "",
    val deviceId: String = "",
    val userId: String = "",
    val nickname: String = "",
    val connected: Boolean = false,
    val statusMessage: String = "未配置飞牛音乐（支持局域网 IP:5666 或纯 FN ID 中继）",
)

data class LxMusicScriptRecord(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val author: String = "",
    val description: String = "",
    val homepage: String = "",
    val fileName: String = "",
    val supportedPlatforms: List<String> = emptyList(),
    val platformQualities: Map<String, List<String>> = emptyMap(),
    val importedAtMs: Long = 0L,
)

data class LxMusicConfig(
    val scripts: List<LxMusicScriptRecord> = emptyList(),
    val activeScriptId: String? = null,
    val activePlatform: String = "kw",
    val connected: Boolean = false,
    val statusMessage: String = "未导入 LX 洛雪自定义音源脚本（支持粘贴、URL 或扫描 Music/FoliaSpace/lx_scripts）",
) {
    val activeScript: LxMusicScriptRecord?
        get() = scripts.firstOrNull { it.id == activeScriptId } ?: scripts.firstOrNull()
}

const val MIN_BRAVAIS_TILE_SCALE = 0.70f
const val MAX_BRAVAIS_TILE_SCALE = 1.40f
const val DEFAULT_BRAVAIS_TILE_SCALE = 1.00f
const val DEFAULT_BRAVAIS_BACKDROP_OPACITY = 0.58f

data class PlayerUiState(
    val currentSource: MusicSourceType = MusicSourceType.QQ_MUSIC,
    val enabledSources: List<MusicSourceType> = listOf(
        MusicSourceType.QQ_MUSIC,
        MusicSourceType.KUGOU_MUSIC,
        MusicSourceType.LOCAL_DEVICE,
    ),
    val sourceEntries: List<SourceEntryUiState> = emptyList(),
    val customPlugins: List<CustomSourcePluginSummary> = emptyList(),
    val communityModsEnabled: Boolean = false,
    val anonymousLyricFallbackEnabled: Boolean = true,
    val surfaceMode: StudioSurfaceMode = StudioSurfaceMode.SPATIAL_EXPLORE_WALL,
    val bravaisDisplayMode: BravaisDisplayMode = BravaisDisplayMode.CLASSIC_RECT,
    val bravaisPosterTintEnabled: Boolean = true,
    val bravaisBackdropOpacity: Float = DEFAULT_BRAVAIS_BACKDROP_OPACITY,
    val bravaisTileScale: Float = DEFAULT_BRAVAIS_TILE_SCALE,
    val playbackOrderMode: PlaybackOrderMode = PlaybackOrderMode.SEQUENTIAL,
    val queueTracks: List<TrackItem> = emptyList(),
    val exploreCategory: ExploreCategory = ExploreCategory.RECOMMEND,
    val exploreTiles: List<PlaylistTile> = emptyList(),
    val isLoadingExplore: Boolean = false,
    val expandedTile: PlaylistTile? = null,
    val expandedTileTracks: List<TrackItem> = emptyList(),
    val isLoadingExpandedTile: Boolean = false,
    val activeArtistProfile: ArtistProfileData? = null,
    val isLoadingArtistProfile: Boolean = false,
    val artistAlbumFilterQuery: String = "",
    val artistShowingAllSongs: Boolean = false,
    val searchPanel: SpatialSearchPanelState = SpatialSearchPanelState(),
    val playingSourceTile: PlaylistTile? = null,
    val customPlaylists: List<CustomUserPlaylist> = emptyList(),
    val likedTracks: List<TrackItem> = emptyList(),
    val likedTrackIds: Set<String> = emptySet(),
    val recentTracks: List<TrackItem> = emptyList(),
    val lyricSearchQuery: String = "",
    val isSearchingLyrics: Boolean = false,
    val lyricCandidates: List<LyricCandidate> = emptyList(),
    val hasBoundCustomLyric: Boolean = false,
    val lastBackupStatus: String? = null,
    val neteaseAccount: OnlineAccountSession = OnlineAccountSession(QrLoginPlatform.NETEASE),
    val qqAccount: OnlineAccountSession = OnlineAccountSession(QrLoginPlatform.QQ),
    val kugouAccount: OnlineAccountSession = OnlineAccountSession(QrLoginPlatform.KUGOU),
    val bodianAccount: OnlineAccountSession = OnlineAccountSession(QrLoginPlatform.BODIAN),
    val youtubeMusicAccount: OnlineAccountSession = OnlineAccountSession(QrLoginPlatform.YOUTUBE_MUSIC),
    val ytmGuestEnabled: Boolean = false,
    val qrLoginState: QrLoginUiState = QrLoginUiState(),
    val tracks: List<TrackItem> = emptyList(),
    val searchResults: List<TrackItem> = emptyList(),
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val currentTrack: TrackItem? = null,
    val parsedLyrics: List<LyricLine> = emptyList(),
    val isPureMusicTrack: Boolean = false,
    val lyricFormatLabel: String = "TTML",
    val activeLyric: ActiveLyricState = ActiveLyricState(),
    val isPlaying: Boolean = false,
    val durationMs: Long = 48_000L,
    val audioFft: AudioFftSnapshot = AudioFftSnapshot(),
    val visualConfig: SpatialVisualConfig = SpatialVisualConfig(),
    val stageState: StageConnectionState = StageConnectionState(),
    val subsonicConfig: SubsonicConfig = SubsonicConfig(),
    val fnMusicConfig: FnMusicConfig = FnMusicConfig(),
    val lxMusicConfig: LxMusicConfig = LxMusicConfig(),
    val appVolume: Float = 1.0f,
    val isMuted: Boolean = false,
    val audioQuality: OnlineAudioQuality = OnlineAudioQuality.EXHIGH,
    val currentAudioSpec: AudioStreamSpec? = null,
    val sleepTimerRemainingMin: Int? = null,
    val statusBanner: String? = null,
    val transientToast: ToastNotice? = null,
    val playbackNotice: PlaybackNotice? = null,
    val exploreEmptyNotice: String? = null,
    val isExternalStageDriven: Boolean = false,
    val isAudioBuffering: Boolean = false,
    val isTrialPreview: Boolean = false,
    val aiThemeSettings: AiThemeSettings = AiThemeSettings(),
    val activeSongAiTheme: AiDualTheme? = null,
    val aiThemeActiveForCurrentTrack: Boolean = false,
    val aiThemeStatus: AiThemeGenerationStatus = AiThemeGenerationStatus.IDLE,
    val aiThemeStatusMessage: String? = null,
    val aiThemeCacheCount: Int = 0,
    val visualModsEnabled: Boolean = false,
    val installedVisualMods: List<FoliumModManifest> = emptyList(),
    val foliumRegistry: FoliumRegistrySnapshot = FoliumRegistrySnapshot(),
    val foliumMarketState: FoliumMarketState = FoliumMarketState(),
    val activeModVisualizerId: String? = null,
    val activeModBackgroundId: String? = null,
    val foliumModParams: Map<String, Map<String, String>> = emptyMap(),
    val foliumModSurfaceOverrides: Map<String, FoliumModSurfaceOverride> = emptyMap(),
    val foliumModPerformanceMode: FoliumModPerformanceMode = FoliumModPerformanceMode.BALANCED,
    val bravaisFiniteWallMode: Boolean = false,
    val playbackFadeEnabled: Boolean = true,
    val shuffleRoundNoRepeat: Boolean = true,
    val autoSkipUnplayable: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val sleepStopAfterCurrent: Boolean = false,
    val audioEqState: AudioEqState = AudioEqState(),
    val songNotes: Map<String, SongNoteRecord> = emptyMap(),
)
