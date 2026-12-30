package com.example.foliaspatial.p7f3a9c12.model

enum class AiProviderProtocol(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
) {
    OPENAI_COMPATIBLE("openai", "OpenAI 兼容", "https://api.openai.com/v1", "gpt-4o-mini"),
    GEMINI("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta", "gemini-2.5-flash"),
    ANTHROPIC("anthropic", "Anthropic Claude", "https://api.anthropic.com/v1", "claude-sonnet-4-5");

    companion object {
        fun fromId(id: String?): AiProviderProtocol =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OPENAI_COMPATIBLE
    }
}

enum class AiProviderPreset(
    val id: String,
    val displayName: String,
    val protocol: AiProviderProtocol,
    val baseUrl: String,
    val defaultModel: String,
) {
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        baseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        baseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
    ),
    GEMINI(
        id = "gemini",
        displayName = "Gemini",
        protocol = AiProviderProtocol.GEMINI,
        baseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash",
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Claude",
        protocol = AiProviderProtocol.ANTHROPIC,
        baseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-sonnet-4-5",
    ),
    QWEN(
        id = "qwen",
        displayName = "千问",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-plus",
    ),
    SILICONFLOW(
        id = "siliconflow",
        displayName = "硅基流动",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        baseUrl = "https://api.siliconflow.cn/v1",
        defaultModel = "Qwen/Qwen2.5-7B-Instruct",
    ),
    CUSTOM(
        id = "custom",
        displayName = "自定义",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        baseUrl = "",
        defaultModel = "",
    );

    companion object {
        fun fromId(id: String?): AiProviderPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEEPSEEK
    }
}

data class AiThemeSettings(
    val protocol: AiProviderProtocol = AiProviderProtocol.OPENAI_COMPATIBLE,
    val presetId: String = AiProviderPreset.DEEPSEEK.id,
    val apiUrl: String = AiProviderPreset.DEEPSEEK.baseUrl,
    val apiKey: String = "",
    val model: String = AiProviderPreset.DEEPSEEK.defaultModel,
    val autoGenerateOnTrackChange: Boolean = false,
    val preferCachedAiTheme: Boolean = true,
)

data class AiWordColor(
    val word: String,
    val color: String,
)

data class AiSongThemeVariant(
    val name: String,
    val description: String = "",
    val backgroundColor: String,
    val primaryColor: String,
    val accentColor: String,
    val secondaryColor: String,
    val wordColors: List<AiWordColor> = emptyList(),
    val lyricsIcons: List<String> = emptyList(),
    val provider: String = "AI",
)

data class AiDualTheme(
    val light: AiSongThemeVariant,
    val dark: AiSongThemeVariant,
    val generatedAtMs: Long = System.currentTimeMillis(),
)

enum class AiThemeGenerationStatus {
    IDLE,
    GENERATING,
    TESTING_CONNECTION,
    ERROR,
}
