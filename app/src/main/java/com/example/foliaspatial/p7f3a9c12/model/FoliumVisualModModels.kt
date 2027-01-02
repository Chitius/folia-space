package com.example.foliaspatial.p7f3a9c12.model

enum class FoliumSpatialMode(
    val id: String,
    val displayName: String,
    val shortBadge: String,
) {
    TRANSPARENT_LAYER(
        id = "transparent-layer",
        displayName = "透明立体层",
        shortBadge = "透明立体",
    ),
    OPAQUE_STAGE(
        id = "opaque-stage",
        displayName = "全屏独享舞台",
        shortBadge = "全屏独享",
    ),
    DUAL_PLANE(
        id = "dual-plane",
        displayName = "双平面景深",
        shortBadge = "双层景深",
    ),
    VOLUMETRIC_3D(
        id = "volumetric-3d",
        displayName = "原生 3D 舞台",
        shortBadge = "3D 舞台",
    ),
    ;

    companion object {
        fun fromId(raw: String?): FoliumSpatialMode? {
            val clean = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            return entries.firstOrNull { it.id == clean }
        }
    }
}

enum class FoliumModSurfaceOverride(
    val id: String,
    val displayName: String,
    val shortLabel: String,
) {
    AUTO(
        id = "auto",
        displayName = "自动判定",
        shortLabel = "自动",
    ),
    FORCE_TRANSPARENT(
        id = "transparent",
        displayName = "强制透明词效（开启立体与悬浮）",
        shortLabel = "强制透明",
    ),
    FORCE_OPAQUE(
        id = "opaque",
        displayName = "强制全屏独享（关闭立体与悬浮）",
        shortLabel = "强制不透明",
    ),
    ;

    fun cycleNext(): FoliumModSurfaceOverride = when (this) {
        AUTO -> FORCE_TRANSPARENT
        FORCE_TRANSPARENT -> FORCE_OPAQUE
        FORCE_OPAQUE -> AUTO
    }

    companion object {
        fun fromId(raw: String?): FoliumModSurfaceOverride =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

/**
 * Backward-compatible optional `foliaSpace` extension block in `mod.json` (and optional `catalog.json` items).
 * Upstream Desktop Folia ignores unknown top-level keys in `mod.json`, so one `.zip` runs on both platforms.
 */
data class FoliumPicoSpatialMeta(
    val specVersion: Int = 1,
    val picoOptimized: Boolean = false,
    val spatialMode: FoliumSpatialMode? = null,
    val companionSupported: Boolean? = null,
    val recommendedPerfTier: String? = null,
    val maxDpr: Float? = null,
    val safeMarginPct: Int? = null,
    val sceneAsset: String? = null,
)

object FoliumSpatialCapabilityResolver {
    /**
     * Resolves whether a community visualizer allows the host's Plane 0 fluid backdrop / XR stereo split.
     * Precedence: User manual override > mod.json `foliaSpace.spatialMode` > runtime `hostLayers.background` > default true.
     */
    fun allowsHostBackground(
        registeredHostBackground: Boolean,
        meta: FoliumPicoSpatialMeta?,
        override: FoliumModSurfaceOverride = FoliumModSurfaceOverride.AUTO,
    ): Boolean = when (override) {
        FoliumModSurfaceOverride.FORCE_TRANSPARENT -> true
        FoliumModSurfaceOverride.FORCE_OPAQUE -> false
        FoliumModSurfaceOverride.AUTO -> when (meta?.spatialMode) {
            FoliumSpatialMode.TRANSPARENT_LAYER,
            FoliumSpatialMode.DUAL_PLANE,
            -> true
            FoliumSpatialMode.OPAQUE_STAGE,
            FoliumSpatialMode.VOLUMETRIC_3D,
            -> false
            null -> registeredHostBackground
        }
    }

    /**
     * Resolves whether a community visualizer can run in the borderless transparent Companion Lyrics window.
     * Precedence: User manual override > mod.json `foliaSpace.companionSupported` > `allowsHostBackground`.
     */
    fun supportsCompanion(
        registeredHostBackground: Boolean,
        meta: FoliumPicoSpatialMeta?,
        override: FoliumModSurfaceOverride = FoliumModSurfaceOverride.AUTO,
    ): Boolean = when (override) {
        FoliumModSurfaceOverride.FORCE_TRANSPARENT -> true
        FoliumModSurfaceOverride.FORCE_OPAQUE -> false
        FoliumModSurfaceOverride.AUTO ->
            meta?.companionSupported ?: allowsHostBackground(registeredHostBackground, meta, FoliumModSurfaceOverride.AUTO)
    }

    /**
     * Clamps the active user performance-tier DPR against the mod's optional `foliaSpace.maxDpr` ceiling.
     */
    fun effectiveDpr(
        userTierDpr: Float,
        meta: FoliumPicoSpatialMeta?,
    ): Float {
        val cap = meta?.maxDpr?.coerceIn(0.5f, 2.0f) ?: return userTierDpr
        return minOf(userTierDpr, cap)
    }
}

data class FoliumModManifest(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val foliumVersion: Int = 1,
    val clientEntry: String,
    val previewPath: String? = null,
    val enabled: Boolean = true,
    val isBundledSample: Boolean = false,
    val errorMessage: String? = null,
    val foliaSpace: FoliumPicoSpatialMeta? = null,
)

enum class FoliumSettingType {
    NUMBER,
    BOOLEAN,
    SELECT,
    COLOR,
    STRING,
}

data class FoliumSettingOption(
    val value: String,
    val label: String,
)

data class FoliumSettingField(
    val key: String,
    val type: FoliumSettingType,
    val label: String,
    val description: String = "",
    val min: Float = 0f,
    val max: Float = 1f,
    val step: Float = 0.05f,
    val defaultValue: String = "",
    val options: List<FoliumSettingOption> = emptyList(),
)

data class FoliumRegisteredVisualizer(
    val fullId: String,
    val modId: String,
    val localId: String,
    val label: String,
    val order: Int = 500,
    val hostBackground: Boolean = true,
    val previewUrl: String? = null,
    val settings: List<FoliumSettingField> = emptyList(),
    val foliaSpace: FoliumPicoSpatialMeta? = null,
)

data class FoliumRegisteredBackground(
    val fullId: String,
    val modId: String,
    val localId: String,
    val label: String,
    val order: Int = 500,
    val settings: List<FoliumSettingField> = emptyList(),
)

data class FoliumRegisteredStageLayer(
    val fullId: String,
    val modId: String,
    val localId: String,
    val slot: String,
    val order: Int = 500,
)

data class FoliumRegisteredTuning(
    val fullId: String,
    val modId: String,
    val localId: String,
    val target: String,
    val label: String,
    val settings: List<FoliumSettingField> = emptyList(),
)

data class FoliumRegistrySnapshot(
    val visualizers: List<FoliumRegisteredVisualizer> = emptyList(),
    val backgrounds: List<FoliumRegisteredBackground> = emptyList(),
    val stageLayers: List<FoliumRegisteredStageLayer> = emptyList(),
    val tunings: List<FoliumRegisteredTuning> = emptyList(),
    val modErrors: Map<String, String> = emptyMap(),
)

enum class FoliumCompatibilityLevel {
    COMPATIBLE,
    EXPERIMENTAL,
    INCOMPATIBLE,
}

enum class FoliumMarketFilter(
    val id: String,
    val displayName: String,
) {
    COMPATIBLE("compatible", "仅看兼容"),
    VISUALIZER("visualizer", "歌词样式"),
    BACKGROUND("background", "动态背景"),
    ALL("all", "全部"),
}

data class FoliumCompatibilityReport(
    val level: FoliumCompatibilityLevel,
    val reason: String,
)

data class FoliumMarketModItem(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val origin: String,
    val channel: String,
    val category: String,
    val hasMain: Boolean,
    val hasClient: Boolean,
    val permissions: List<String> = emptyList(),
    val depends: List<String> = emptyList(),
    val downloadUrl: String? = null,
    val downloadSizeBytes: Long = 0L,
    val downloadSha256: String? = null,
    val previewUrl: String? = null,
    val keyLabel: String? = null,
    val compatibility: FoliumCompatibilityReport,
    val foliaSpace: FoliumPicoSpatialMeta? = null,
)

data class FoliumMarketState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedMs: Long = 0L,
    val items: List<FoliumMarketModItem> = emptyList(),
    val installingIds: Set<String> = emptySet(),
    val filter: FoliumMarketFilter = FoliumMarketFilter.COMPATIBLE,
    val searchQuery: String = "",
)

/**
 * Render performance profile applied ONLY while a community Folium visual mod
 * (visualizer or background) is actively mounted on the stage.
 * Built-in visualizers always retain full native 2.0x DPR.
 */
enum class FoliumModPerformanceMode(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val dprScale: Float,
    val renderQuality: String,
    val maxFps: Int,
    val shadowBlurScale: Float,
    val disableWebGlAntialias: Boolean,
    val simplifyCssFilters: Boolean,
    val summary: String,
) {
    PERFORMANCE(
        id = "performance",
        displayName = "流畅 (0.55×)",
        shortLabel = "流畅",
        dprScale = 0.55f,
        renderQuality = "low",
        maxFps = 30,
        shadowBlurScale = 0.25f,
        disableWebGlAntialias = true,
        simplifyCssFilters = true,
        summary = "0.55× 分辨率 + 关闭 MSAA / 精简模糊 + 30fps，显著降低 GPU 负载",
    ),
    BALANCED(
        id = "balanced",
        displayName = "均衡 (0.9×)",
        shortLabel = "均衡",
        dprScale = 0.90f,
        renderQuality = "balanced",
        maxFps = 45,
        shadowBlurScale = 0.55f,
        disableWebGlAntialias = true,
        simplifyCssFilters = false,
        summary = "推荐：0.9× 清晰度 + 关闭离屏 MSAA + 45fps (90Hz 整除稳帧)",
    ),
    CRISP(
        id = "crisp",
        displayName = "高清 (1.35×)",
        shortLabel = "高清",
        dprScale = 1.35f,
        renderQuality = "balanced",
        maxFps = 60,
        shadowBlurScale = 0.85f,
        disableWebGlAntialias = false,
        simplifyCssFilters = false,
        summary = "1.35× 高清渲染 + 60fps，兼顾精细度与流畅度",
    ),
    NATIVE(
        id = "native",
        displayName = "原画 (2.0×)",
        shortLabel = "原画",
        dprScale = 2.0f,
        renderQuality = "high",
        maxFps = 0,
        shadowBlurScale = 1.0f,
        disableWebGlAntialias = false,
        simplifyCssFilters = false,
        summary = "未启用优化：原生 2.0× 满分辨率与全特效（重型模组易卡顿）",
    ),
    ;

    val isOptimized: Boolean
        get() = this != NATIVE

    fun cycleQuick(): FoliumModPerformanceMode = when (this) {
        BALANCED -> PERFORMANCE
        PERFORMANCE -> CRISP
        CRISP -> NATIVE
        NATIVE -> BALANCED
    }

    companion object {
        val optimizedTiers: List<FoliumModPerformanceMode> = listOf(PERFORMANCE, BALANCED, CRISP)

        fun fromId(raw: String?): FoliumModPerformanceMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}
