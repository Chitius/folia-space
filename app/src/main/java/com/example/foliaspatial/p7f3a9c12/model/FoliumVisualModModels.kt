package com.example.foliaspatial.p7f3a9c12.model

data class FoliumModManifest(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val foliumVersion: Int = 1,
    val clientEntry: String,
    val previewPath: String? = null,
    val hasMainEntry: Boolean = false,
    val enabled: Boolean = true,
    val isBundledSample: Boolean = false,
    val errorMessage: String? = null,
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
