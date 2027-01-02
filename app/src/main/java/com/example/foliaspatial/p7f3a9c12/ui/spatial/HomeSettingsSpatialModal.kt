package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.AiProviderPreset
import com.example.foliaspatial.p7f3a9c12.model.AiProviderProtocol
import com.example.foliaspatial.p7f3a9c12.model.AiThemeGenerationStatus
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.DEFAULT_BRAVAIS_BACKDROP_OPACITY
import com.example.foliaspatial.p7f3a9c12.model.DEFAULT_BRAVAIS_TILE_SCALE
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModSurfaceOverride
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.MAX_BRAVAIS_TILE_SCALE
import com.example.foliaspatial.p7f3a9c12.model.MAX_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MIN_BRAVAIS_TILE_SCALE
import com.example.foliaspatial.p7f3a9c12.model.MIN_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PLAYBACK_SPEED_PRESETS
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.SourceEntryUiState
import com.example.foliaspatial.p7f3a9c12.model.SourceRunState
import com.example.foliaspatial.p7f3a9c12.model.SourceTier
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import com.example.foliaspatial.p7f3a9c12.ui.components.GitHubMarkGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsAboutInfoTabGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsAiThemeTabGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsModMarketTabGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsMusicSourcesTabGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsSelfHostScriptTabGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsVisualsPlaybackTabGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.VolumeSpeakerGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.abs
import kotlin.math.roundToInt

private var pendingHomeSettingsTab: Int? = null

internal fun requestHomeSettingsTab(tabIndex: Int) {
    pendingHomeSettingsTab = tabIndex.coerceIn(0, 5)
}

/**
 * Refined two-column spatial Settings window (visionOS / Porcelain & Smoked-Obsidian tonal surfaces).
 * Uses opaque solid tonal surfaces (zero `backgroundMaterial` / full-screen scrim) to prevent
 * PICO OS 6 PXR-HWUI flicker while eliminating nested hard borders and multi-color box clutter.
 * 100% SpatialUI-only (zero Material imports; zero `enabled = false` on Switch/Slider).
 */
@Composable
internal fun HomeSettingsSpatialModal(
    state: PlayerUiState,
    onOpenQrLogin: (QrLoginPlatform) -> Unit,
    onResetWallPan: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    var activeTab by remember {
        val initial = pendingHomeSettingsTab?.also { pendingHomeSettingsTab = null } ?: 0
        mutableIntStateOf(initial)
    } // 0: 音源与模组, 1: 界面与播放, 2: AI 主题, 3: 自托管与脚本, 4: 关于与致谢, 5: 模组市场
    val cardShape = RoundedCornerShape(26.dp)
    val navItems = remember {
        listOf(
            0 to "音源与模组",
            5 to "模组市场",
            1 to "界面与播放",
            2 to "AI 主题",
            3 to "自托管与脚本",
            4 to "关于与致谢",
        )
    }

    LaunchedEffect(Unit) {
        LaunchModeBus.commands.collect { cmd ->
            when (cmd) {
                "settings_tab_0" -> activeTab = 0
                "settings_tab_1", "settings_tab_visuals" -> activeTab = 1
                "settings_tab_2", "settings_tab_ai" -> activeTab = 2
                "settings_tab_3" -> activeTab = 3
                "settings_tab_4", "settings_about" -> activeTab = 4
                "settings_tab_5", "settings_tab_market" -> activeTab = 5
            }
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == 5 &&
            state.foliumMarketState.items.isEmpty() &&
            !state.foliumMarketState.isLoading
        ) {
            SpatialPlayerRepository.refreshFoliumMarketCatalog(forceNetwork = false)
        }
    }

    Row(
        modifier = modifier
            .width(748.dp)
            .height(608.dp)
            .clip(cardShape)
            .background(chrome.modalCardBrush, cardShape)
            .border(if (chrome.isDark) 0.6.dp else 0.85.dp, chrome.modalCardBorderBrush, cardShape)
            .xrConsumePanelBackgroundTap(),
    ) {
        // Left Sidebar Navigation Rail
        Column(
            modifier = Modifier
                .width(178.dp)
                .fillMaxHeight()
                .background(chrome.modalSubtleFill.copy(alpha = if (chrome.isDark) 0.72f else 0.68f))
                .zOffset { 2.dp.toPx() }
                .padding(horizontal = 12.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Brand title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(currentFoliaLogoResId()),
                    contentDescription = "Folia Space",
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .then(
                            if (!chrome.isDark) {
                                Modifier.border(0.5.dp, chrome.modalSectionBorder, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "设置",
                        style = PicoTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = "Folia Space",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                        color = GlassInkSecondary,
                    )
                }
            }

            // Vertical tab list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val activeNavBorder = if (chrome.isDark) Color(0x14FFFFFF) else Color(0x287890B0)
                navItems.forEach { (tabId, label) ->
                    val sel = activeTab == tabId
                    val navShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(navShape)
                            .background(if (sel) chrome.modalSectionFill else Color.Transparent, navShape)
                            .then(
                                if (sel) Modifier.border(0.6.dp, activeNavBorder, navShape) else Modifier,
                            )
                            .spatialHoverEffect()
                            .clickable { activeTab = tabId }
                            .padding(horizontal = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val iconTint = if (sel) GlassCyanInk else GlassInkSecondary
                        when (tabId) {
                            0 -> SettingsMusicSourcesTabGlyph(tint = iconTint, size = 15.dp)
                            5 -> SettingsModMarketTabGlyph(tint = iconTint, size = 15.dp)
                            1 -> SettingsVisualsPlaybackTabGlyph(tint = iconTint, size = 15.dp)
                            2 -> SettingsAiThemeTabGlyph(tint = iconTint, size = 15.dp)
                            3 -> SettingsSelfHostScriptTabGlyph(tint = iconTint, size = 15.dp)
                            else -> SettingsAboutInfoTabGlyph(tint = iconTint, size = 15.dp)
                        }
                        Text(
                            text = label,
                            style = PicoTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (sel) GlassInkPrimary else GlassInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Quiet version caption at sidebar footer
            Text(
                text = "V0.2.1 · AGPL-3.0",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                    .merge(FoliaTabularNumeralStyle),
                color = GlassInkSecondary.copy(alpha = 0.72f),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        // Whisper vertical hairline separating sidebar and detail pane
        Box(
            modifier = Modifier
                .width(0.65.dp)
                .fillMaxHeight()
                .background(chrome.modalSectionBorder),
        )

        // Right Detail Pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Detail header with active section title & subtle close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zOffset { 2.dp.toPx() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = navItems.firstOrNull { it.first == activeTab }?.second ?: "设置",
                    style = PicoTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassInkPrimary,
                )

                SpatialHoverBackingBox(
                    onClick = onDismiss,
                    active = true,
                    activeFill = chrome.modalSubtleFill.copy(alpha = 0.85f),
                    modifier = Modifier.height(30.dp),
                ) {
                    Text(
                        text = "完成",
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                        modifier = Modifier.padding(horizontal = 13.dp),
                    )
                }
            }

            // Scrollable detail body elevated 2dp above opaque card plane to prevent Switch/Slider Z-fighting
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .zOffset { 2.dp.toPx() }
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (activeTab) {
                    0 -> SettingsSourcesAndModsTab(
                        state = state,
                        onOpenQrLogin = onOpenQrLogin,
                        onResetWallPan = onResetWallPan,
                        onOpenMarketTab = { activeTab = 5 },
                        onOpenBridgeTab = { activeTab = 3 },
                    )
                    5 -> SettingsFoliumMarketTab(state = state)
                    1 -> SettingsVisualsAndPlaybackTab(
                        state = state,
                        onOpenFullAudioFx = {
                            onDismiss()
                            LaunchModeBus.dispatch("audio_fx_open")
                        },
                    )
                    2 -> SettingsAiThemeTab(state = state)
                    3 -> SettingsBridgeTab(state = state)
                    else -> SettingsAboutAndCreditsTab()
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SettingsSourcesAndModsTab(
    state: PlayerUiState,
    onOpenQrLogin: (QrLoginPlatform) -> Unit,
    onResetWallPan: () -> Unit,
    onOpenMarketTab: () -> Unit = {},
    onOpenBridgeTab: () -> Unit = {},
) {
    val chrome = LocalFoliaChromePalette.current
    val entries = state.sourceEntries
    val builtInEntries = remember(entries) {
        if (entries.isNotEmpty()) {
            entries.filter { it.tier != SourceTier.EXTERNAL_PLUGIN }
        } else {
            listOf(
                MusicSourceType.QQ_MUSIC,
                MusicSourceType.KUGOU_MUSIC,
                MusicSourceType.BODIAN_MUSIC,
                MusicSourceType.YOUTUBE_MUSIC,
                MusicSourceType.LOCAL_DEVICE,
                MusicSourceType.FN_MUSIC,
                MusicSourceType.LX_MUSIC,
                MusicSourceType.NAVIDROME_SUBSONIC,
                MusicSourceType.PC_FOLIA_STAGE,
            ).map { src ->
                val d = FoliaSourcePluginRegistry.descriptorFor(src)
                SourceEntryUiState(
                    source = src,
                    tier = d.tier,
                    runState = d.defaultRunState,
                    keepForMatching = d.supportsMatchingMode,
                    subtitle = d.subtitle,
                )
            }
        }
    }
    val neteaseEntry = remember(entries, state.communityModsEnabled) {
        entries.firstOrNull { it.source == MusicSourceType.NETEASE_CLOUD }
            ?: FoliaSourcePluginRegistry.descriptorFor(MusicSourceType.NETEASE_CLOUD).let { d ->
                SourceEntryUiState(
                    source = MusicSourceType.NETEASE_CLOUD,
                    tier = d.tier,
                    runState = d.defaultRunState,
                    installed = false,
                    pluginId = d.pluginId,
                    subtitle = d.subtitle,
                )
            }
    }

    // 1. Built-in sources inside one clean grouped tonal card separated by whisper inset dividers
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "内置音源与核心曲库")
        PanelGroupCard(
            useModalTokens = true,
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            builtInEntries.forEachIndexed { idx, entry ->
                if (idx > 0) PanelInsetDivider()
                SourceManagementRowItem(
                    entry = entry,
                    isActiveSource = state.currentSource == entry.source,
                    state = state,
                    onOpenQrLogin = onOpenQrLogin,
                    onOpenBridgeTab = onOpenBridgeTab,
                )
            }
        }
    }

    // 2. Online quality & anonymous lyric fallback
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "在线音质与歌词保底")
        PanelGroupCard(useModalTokens = true) {
            PanelSegmentedControl(
                labels = OnlineAudioQuality.entries.map { it.displayName },
                selectedIndex = OnlineAudioQuality.entries.indexOf(state.audioQuality).coerceAtLeast(0),
                onSelect = { idx -> SpatialPlayerRepository.setAudioQuality(OnlineAudioQuality.entries[idx]) },
                useModalTokens = true,
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "匿名跨源逐字歌词补齐",
                subtitle = "缺失逐字词时通过 AMLLDB (TTML)、LRCLIB 及允许匹配的音源自动补齐",
                checked = state.anonymousLyricFallbackEnabled,
                onCheckedChange = { SpatialPlayerRepository.setAnonymousLyricFallbackEnabled(it) },
            )
        }
    }

    // 3. Community Source Mods (Folium)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "社区音源模组 (FOLIUM)")
        PanelGroupCard(useModalTokens = true) {
            GlassSwitchRow(
                title = "启用社区音源模组",
                subtitle = "默认中立关闭；开启后可按需挂载或卸载社区音源插件",
                checked = state.communityModsEnabled,
                onCheckedChange = { SpatialPlayerRepository.setCommunityModsEnabled(it) },
            )

            if (state.communityModsEnabled) {
                PanelInsetDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "网易云音乐",
                                    style = PicoTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassInkPrimary,
                                )
                                Text(
                                    text = "folium-netease",
                                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                                    color = GlassInkSecondary,
                                )
                            }
                            Text(
                                text = if (state.neteaseAccount.loggedIn) {
                                    "已登录：${state.neteaseAccount.nickname}"
                                } else {
                                    neteaseEntry.subtitle
                                },
                                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                                color = if (state.neteaseAccount.loggedIn) GlassSuccessInk else GlassInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!neteaseEntry.installed) {
                            PanelTonalPill(
                                label = "挂载模组",
                                selected = true,
                                onClick = { SpatialPlayerRepository.installNetEasePlugin() },
                                useModalTokens = true,
                                height = 28.dp,
                            )
                        }
                    }

                    if (neteaseEntry.installed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(
                                    SourceRunState.ENABLED,
                                    SourceRunState.MATCHING_ONLY,
                                    SourceRunState.DISABLED,
                                ).forEach { st ->
                                    PanelTonalPill(
                                        label = st.shortLabel,
                                        selected = neteaseEntry.runState == st,
                                        onClick = { SpatialPlayerRepository.setSourceRunState(MusicSourceType.NETEASE_CLOUD, st) },
                                        useModalTokens = true,
                                        height = 26.dp,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PanelTonalPill(
                                    label = if (state.neteaseAccount.loggedIn) "切换账号" else "网页登录",
                                    selected = !state.neteaseAccount.loggedIn,
                                    onClick = { onOpenQrLogin(QrLoginPlatform.NETEASE) },
                                    useModalTokens = true,
                                    height = 26.dp,
                                )
                                Box(
                                    modifier = Modifier
                                        .height(26.dp)
                                        .clip(CircleShape)
                                        .background(chrome.modalRoseFill, CircleShape)
                                        .spatialHoverEffect()
                                        .clickable { SpatialPlayerRepository.uninstallNetEasePlugin() }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "卸载",
                                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                                        color = GlassErrorInk,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PanelInsetDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "本地自定义模组清单 (.json) · 已导入 ${state.customPlugins.size} 个",
                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = "扫描 Download/FoliaSpace/plugins 目录下的音源清单",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                    )
                }
                PanelTonalPill(
                    label = "扫描导入",
                    selected = false,
                    onClick = { SpatialPlayerRepository.importLocalSourcePlugins() },
                    useModalTokens = true,
                    height = 28.dp,
                )
            }
        }
    }

    // 3.5 Tier 2 Pure-Frontend Stage Visual Mods (Folium)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "舞台视觉模组 (FOLIUM · 纯前端)")
        PanelGroupCard(useModalTokens = true) {
            GlassSwitchRow(
                title = "启用舞台视觉模组",
                subtitle = "支持纯前端词效 / 背景 / 叠加层扩展，不运行桌面 Node 代码",
                checked = state.visualModsEnabled,
                onCheckedChange = { SpatialPlayerRepository.setVisualModsEnabled(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "为社区模组优化性能",
                subtitle = state.foliumModPerformanceMode.summary,
                checked = state.foliumModPerformanceMode.isOptimized,
                onCheckedChange = { SpatialPlayerRepository.setOptimizeCommunityModPerformance(it) },
            )
            if (state.foliumModPerformanceMode.isOptimized) {
                val tiers = FoliumModPerformanceMode.optimizedTiers
                PanelSegmentedControl(
                    labels = tiers.map { it.displayName },
                    selectedIndex = tiers.indexOf(state.foliumModPerformanceMode).coerceAtLeast(0),
                    onSelect = { idx ->
                        tiers.getOrNull(idx)?.let { SpatialPlayerRepository.setFoliumModPerformanceMode(it) }
                    },
                    useModalTokens = true,
                    height = 28.dp,
                )
            }
            PanelInsetDivider()
            PanelTonalPill(
                label = "逛社区模组市场（folium-compound）→",
                selected = true,
                onClick = onOpenMarketTab,
                useModalTokens = true,
                height = 30.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelTonalPill(
                    label = "安装官方样例包 (3)",
                    selected = false,
                    onClick = { SpatialPlayerRepository.installBuiltInFoliumSamples() },
                    useModalTokens = true,
                    height = 29.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = "扫描本地 .zip",
                    selected = false,
                    onClick = { SpatialPlayerRepository.scanAndImportLocalVisualMods() },
                    useModalTokens = true,
                    height = 29.dp,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "导入目录：Download/FoliaSpace/mods（支持 .zip 或包含 mod.json 的文件夹）",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary,
            )

            if (state.installedVisualMods.isNotEmpty()) {
                PanelInsetDivider()
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    state.installedVisualMods.forEach { mod ->
                        val vizCount = state.foliumRegistry.visualizers.count { it.modId == mod.id }
                        val bgCount = state.foliumRegistry.backgrounds.count { it.modId == mod.id }
                        val layerCount = state.foliumRegistry.stageLayers.count { it.modId == mod.id }
                        val tuningCount = state.foliumRegistry.tunings.count { it.modId == mod.id }
                        val fsMeta = mod.foliaSpace
                        val surfaceOverride = state.foliumModSurfaceOverrides[mod.id] ?: FoliumModSurfaceOverride.AUTO
                        val statusText = when {
                            !mod.errorMessage.isNullOrBlank() -> "加载出错：${mod.errorMessage}"
                            !state.visualModsEnabled -> "总开关已关闭"
                            !mod.enabled -> "已停用"
                            vizCount + bgCount + layerCount + tuningCount > 0 ->
                                buildList {
                                    if (vizCount > 0) add("词效 $vizCount")
                                    if (bgCount > 0) add("背景 $bgCount")
                                    if (layerCount > 0) add("叠加层 $layerCount")
                                    if (tuningCount > 0) add("调参 $tuningCount")
                                    fsMeta?.maxDpr?.let { add("DPR ≤ ${"%.2g".format(it)}×") }
                                }.joinToString(" · ")
                            else -> buildList {
                                add("已启用（进入歌词舞台后生效）")
                                fsMeta?.maxDpr?.let { add("DPR ≤ ${"%.2g".format(it)}×") }
                            }.joinToString(" · ")
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = mod.name,
                                            style = PicoTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = GlassInkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Text(
                                            text = "v${mod.version}",
                                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp)
                                                .merge(FoliaTabularNumeralStyle),
                                            color = GlassInkSecondary,
                                            maxLines = 1,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(chrome.modalSubtleFill, CircleShape)
                                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                                        ) {
                                            Text(
                                                text = "社区",
                                                style = PicoTheme.typography.bodyTiny.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = GlassInkSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                        if (fsMeta?.picoOptimized == true) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color(0x2838BDF8), CircleShape)
                                                    .border(0.55.dp, Color(0x5538BDF8), CircleShape)
                                                    .padding(horizontal = 5.5.dp, vertical = 1.5.dp),
                                            ) {
                                                Text(
                                                    text = "PICO",
                                                    style = PicoTheme.typography.bodyTiny.copy(
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = GlassCyanInk,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        fsMeta?.spatialMode?.let { sMode ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(chrome.modalSubtleFill, CircleShape)
                                                    .padding(horizontal = 6.dp, vertical = 1.5.dp),
                                            ) {
                                                Text(
                                                    text = sMode.shortBadge,
                                                    style = PicoTheme.typography.bodyTiny.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Medium,
                                                    ),
                                                    color = GlassInkSecondary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = statusText,
                                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                                            .merge(FoliaTabularNumeralStyle),
                                        color = if (!mod.errorMessage.isNullOrBlank()) GlassErrorInk else GlassInkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Switch(
                                        checked = mod.enabled,
                                        onCheckedChange = { SpatialPlayerRepository.setVisualModEnabled(mod.id, it) },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(26.dp)
                                            .clip(CircleShape)
                                            .background(chrome.modalRoseFill, CircleShape)
                                            .spatialHoverEffect()
                                            .clickable { SpatialPlayerRepository.uninstallVisualMod(mod.id) }
                                            .padding(horizontal = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "卸载",
                                            style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                                            color = GlassErrorInk,
                                        )
                                    }
                                }
                            }
                            if (mod.enabled && bgCount == 0 && layerCount == 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "图层覆写：",
                                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                                        color = GlassInkSecondary,
                                    )
                                    PanelTonalPill(
                                        label = surfaceOverride.shortLabel,
                                        selected = surfaceOverride != FoliumModSurfaceOverride.AUTO,
                                        onClick = { SpatialPlayerRepository.cycleFoliumModSurfaceOverride(mod.id) },
                                        useModalTokens = true,
                                        height = 22.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 4. Wall pan reset
    PanelGroupCard(useModalTokens = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "海报墙视图复位",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = "将无限海报墙平移偏移归零并回到中心原点",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = GlassInkSecondary,
                )
            }
            PanelTonalPill(
                label = "重置位置",
                selected = false,
                onClick = onResetWallPan,
                useModalTokens = true,
                height = 28.dp,
            )
        }
    }
}

@Composable
private fun SourceManagementRowItem(
    entry: SourceEntryUiState,
    isActiveSource: Boolean,
    state: PlayerUiState,
    onOpenQrLogin: (QrLoginPlatform) -> Unit,
    onOpenBridgeTab: () -> Unit,
) {
    val src = entry.source
    val descriptor = FoliaSourcePluginRegistry.descriptorFor(src)
    val supportsMatchingMode = descriptor.supportsMatchingMode
    val loginPlatform: QrLoginPlatform? = descriptor.loginPlatform
    val account = FoliaSourcePluginRegistry.accountFor(src, state)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = src.displayName,
                        style = PicoTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = entry.tier.badgeLabel,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                        color = GlassInkSecondary,
                    )
                    if (isActiveSource) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(GlassCyanDot),
                        )
                        Text(
                            text = "当前",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = GlassCyanInk,
                        )
                    }
                }
                val detail = when {
                    src == MusicSourceType.BODIAN_MUSIC ->
                        if (state.bodianAccount.loggedIn) {
                            "已登录：${state.bodianAccount.nickname}"
                        } else {
                            "未登录（点击扫码登录，支持 FLAC 与逐字 lrcx）"
                        }
                    src == MusicSourceType.YOUTUBE_MUSIC ->
                        when {
                            state.youtubeMusicAccount.loggedIn -> "已登录：${state.youtubeMusicAccount.nickname}"
                            state.ytmGuestEnabled -> "访客直听已开启（已显示在主页顶栏）"
                            else -> "未登录（可开启访客直听或导入 Cookie）"
                        }
                    src == MusicSourceType.FN_MUSIC ->
                        if (state.fnMusicConfig.connected) {
                            "已连接 · ${state.fnMusicConfig.nickname.ifBlank { state.fnMusicConfig.username }}"
                        } else {
                            "未配置（前往「自托管与脚本」登录飞牛 NAS）"
                        }
                    src == MusicSourceType.LX_MUSIC ->
                        if (state.lxMusicConfig.connected) {
                            "已加载：${state.lxMusicConfig.activeScript?.name ?: "脚本"} (${state.lxMusicConfig.activePlatform.uppercase()})"
                        } else {
                            "未导入脚本（前往「自托管与脚本」导入 LX JS 音源）"
                        }
                    account != null && account.loggedIn -> "已登录：${account.nickname}"
                    src == MusicSourceType.NAVIDROME_SUBSONIC && state.subsonicConfig.connected -> state.subsonicConfig.statusMessage
                    src == MusicSourceType.PC_FOLIA_STAGE && state.stageState.connected -> state.stageState.statusMessage
                    else -> entry.subtitle
                }
                val isPositiveDetail = (account?.loggedIn == true) ||
                    (src == MusicSourceType.YOUTUBE_MUSIC && state.ytmGuestEnabled) ||
                    (src == MusicSourceType.FN_MUSIC && state.fnMusicConfig.connected) ||
                    (src == MusicSourceType.LX_MUSIC && state.lxMusicConfig.connected) ||
                    (src == MusicSourceType.NAVIDROME_SUBSONIC && state.subsonicConfig.connected) ||
                    (src == MusicSourceType.PC_FOLIA_STAGE && state.stageState.connected)
                Text(
                    text = detail,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = if (isPositiveDetail) GlassSuccessInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (entry.runState == SourceRunState.ENABLED && !isActiveSource) {
                PanelTonalPill(
                    label = "切换",
                    selected = false,
                    onClick = { SpatialPlayerRepository.selectSource(src) },
                    useModalTokens = true,
                    height = 26.dp,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val statesToOffer = if (supportsMatchingMode) {
                listOf(SourceRunState.ENABLED, SourceRunState.MATCHING_ONLY, SourceRunState.DISABLED)
            } else {
                listOf(SourceRunState.ENABLED, SourceRunState.DISABLED)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                statesToOffer.forEach { st ->
                    PanelTonalPill(
                        label = st.shortLabel,
                        selected = entry.runState == st,
                        onClick = { SpatialPlayerRepository.setSourceRunState(src, st) },
                        useModalTokens = true,
                        height = 26.dp,
                    )
                }
            }

            if (loginPlatform != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val loggedIn = account?.loggedIn == true
                    if (src == MusicSourceType.YOUTUBE_MUSIC) {
                        PanelTonalPill(
                            label = if (state.ytmGuestEnabled) "访客直听: 开" else "开启访客直听",
                            selected = state.ytmGuestEnabled,
                            onClick = { SpatialPlayerRepository.setYtmGuestEnabled(!state.ytmGuestEnabled) },
                            useModalTokens = true,
                            height = 26.dp,
                        )
                    }
                    val loginActionLabel = when {
                        loggedIn -> "切换账号"
                        src == MusicSourceType.YOUTUBE_MUSIC -> "网页 / Cookie 登录"
                        src == MusicSourceType.BODIAN_MUSIC -> "扫码登录"
                        else -> "网页登录"
                    }
                    PanelTonalPill(
                        label = loginActionLabel,
                        selected = !loggedIn && !(src == MusicSourceType.YOUTUBE_MUSIC && state.ytmGuestEnabled),
                        onClick = { onOpenQrLogin(loginPlatform) },
                        useModalTokens = true,
                        height = 26.dp,
                    )
                    PanelTonalPill(
                        label = "清除数据",
                        selected = false,
                        onClick = { SpatialPlayerRepository.clearSourceData(src) },
                        useModalTokens = true,
                        height = 26.dp,
                    )
                }
            } else if (src == MusicSourceType.FN_MUSIC || src == MusicSourceType.LX_MUSIC) {
                val isConnected = when (src) {
                    MusicSourceType.FN_MUSIC -> state.fnMusicConfig.connected
                    MusicSourceType.LX_MUSIC -> state.lxMusicConfig.connected
                    else -> false
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PanelTonalPill(
                        label = "去配置",
                        selected = !isConnected,
                        onClick = onOpenBridgeTab,
                        useModalTokens = true,
                        height = 26.dp,
                    )
                    if (isConnected) {
                        PanelTonalPill(
                            label = "断开 / 清除",
                            selected = false,
                            onClick = {
                                if (src == MusicSourceType.FN_MUSIC) {
                                    SpatialPlayerRepository.disconnectFnMusic()
                                } else {
                                    SpatialPlayerRepository.clearSourceData(src)
                                }
                            },
                            useModalTokens = true,
                            height = 26.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsVisualsAndPlaybackTab(
    state: PlayerUiState,
    onOpenFullAudioFx: () -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val cfg = state.visualConfig
    val fadeEnabled = state.bravaisDisplayMode.name == "FEATHERED_BORDERLESS"

    // 1. Appearance & Default Dynamic Background (with 16:9 visual thumbnails!)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "外观与动态背景", trailing = cfg.chromeThemeMode.description)
        PanelGroupCard(useModalTokens = true) {
            PanelSegmentedControl(
                labels = ChromeThemeMode.entries.map { it.displayName },
                selectedIndex = ChromeThemeMode.entries.indexOf(cfg.chromeThemeMode).coerceAtLeast(0),
                onSelect = { idx -> SpatialPlayerRepository.setChromeThemeMode(ChromeThemeMode.entries[idx]) },
                useModalTokens = true,
            )

            PanelInsetDivider()

            GlassSwitchRow(
                title = "舞台配色跟随外观",
                subtitle = "浅色外观下同步切换浅色舞台（绘光 / 花火固定暗场）",
                checked = cfg.stageFollowsChromeTheme,
                onCheckedChange = { SpatialPlayerRepository.setStageFollowsChromeTheme(it) },
            )

            PanelInsetDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "默认动态背景",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = cfg.backgroundMode.displayName,
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                FoliaBackgroundMode.entries.forEach { bg ->
                    val sel = cfg.backgroundMode == bg
                    val cardShape = RoundedCornerShape(11.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(cardShape)
                            .background(if (sel) chrome.modalCyanFill.copy(alpha = 0.72f) else chrome.modalSubtleFill, cardShape)
                            .border(
                                width = if (sel) 1.25.dp else 0.5.dp,
                                color = if (sel) GlassCyanDot else chrome.modalSectionBorder,
                                shape = cardShape,
                            )
                            .spatialHoverEffect()
                            .clickable { SpatialPlayerRepository.setBackgroundMode(bg) }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StylePreviewThumbnail(
                            assetKey = backgroundPreviewAssetKey(bg),
                            contentDescription = bg.displayName,
                            cornerRadius = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
                        )
                        Text(
                            text = bg.displayName,
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (sel) GlassCyanInk else GlassInkSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (cfg.backgroundMode == FoliaBackgroundMode.LATENT) {
                PanelSegmentedControl(
                    labels = LatentDisplayMode.entries.map { it.displayName },
                    selectedIndex = LatentDisplayMode.entries.indexOf(cfg.latentDisplayMode).coerceAtLeast(0),
                    onSelect = { idx -> SpatialPlayerRepository.setLatentDisplayMode(LatentDisplayMode.entries[idx]) },
                    useModalTokens = true,
                    height = 29.dp,
                )
            } else if (cfg.backgroundMode == FoliaBackgroundMode.NOMAND) {
                PanelSegmentedControl(
                    labels = NomandEffectMode.entries.map { it.displayName },
                    selectedIndex = NomandEffectMode.entries.indexOf(cfg.nomandEffectMode).coerceAtLeast(0),
                    onSelect = { idx -> SpatialPlayerRepository.setNomandEffectMode(NomandEffectMode.entries[idx]) },
                    useModalTokens = true,
                    height = 29.dp,
                )
            }
        }
    }

    // 2. Bravais Poster Wall & Scale
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "空间海报墙")
        PanelGroupCard(useModalTokens = true) {
            GlassSwitchRow(
                title = "海报聚焦叠色",
                checked = state.bravaisPosterTintEnabled,
                onCheckedChange = { SpatialPlayerRepository.toggleBravaisPosterTint() },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "边缘渐隐",
                checked = fadeEnabled,
                onCheckedChange = { SpatialPlayerRepository.toggleBravaisDisplayMode() },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "有限墙模式",
                subtitle = "不重复平铺海报，外围填充越远越暗的灰块并限制滑动范围",
                checked = state.bravaisFiniteWallMode,
                onCheckedChange = { SpatialPlayerRepository.setBravaisFiniteWallMode(it) },
            )
            PanelInsetDivider()
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "海报整体大小",
                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        color = GlassInkPrimary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (abs(state.bravaisTileScale - DEFAULT_BRAVAIS_TILE_SCALE) > 0.01f) {
                            Text(
                                text = "重置",
                                style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                                color = GlassCyanInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { SpatialPlayerRepository.setBravaisTileScale(DEFAULT_BRAVAIS_TILE_SCALE) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = "${(state.bravaisTileScale * 100).roundToInt()}%",
                            style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                                .merge(FoliaTabularNumeralStyle),
                            color = GlassCyanInk,
                        )
                    }
                }
                val scalePresets = remember { listOf(0.80f to "80%", 0.90f to "90%", 1.00f to "100%", 1.15f to "115%", 1.30f to "130%") }
                val activePresetIdx = scalePresets.indexOfFirst { abs(state.bravaisTileScale - it.first) < 0.025f }
                PanelSegmentedControl(
                    labels = scalePresets.map { it.second },
                    selectedIndex = activePresetIdx,
                    onSelect = { idx -> SpatialPlayerRepository.setBravaisTileScale(scalePresets[idx].first) },
                    useModalTokens = true,
                    height = 29.dp,
                )
                Slider(
                    value = state.bravaisTileScale.coerceIn(MIN_BRAVAIS_TILE_SCALE, MAX_BRAVAIS_TILE_SCALE),
                    onValueChange = { SpatialPlayerRepository.setBravaisTileScale(it) },
                    valueRange = MIN_BRAVAIS_TILE_SCALE..MAX_BRAVAIS_TILE_SCALE,
                    colors = foliaSliderColors(),
                )
            }
            PanelInsetDivider()
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "海报墙底色不透明度",
                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        color = GlassInkPrimary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (abs(state.bravaisBackdropOpacity - DEFAULT_BRAVAIS_BACKDROP_OPACITY) > 0.01f) {
                            Text(
                                text = "重置",
                                style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                                color = GlassCyanInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { SpatialPlayerRepository.setBravaisBackdropOpacity(DEFAULT_BRAVAIS_BACKDROP_OPACITY) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = "${(state.bravaisBackdropOpacity * 100).roundToInt()}%",
                            style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                                .merge(FoliaTabularNumeralStyle),
                            color = GlassCyanInk,
                        )
                    }
                }
                Slider(
                    value = state.bravaisBackdropOpacity.coerceIn(0f, 1f),
                    onValueChange = { SpatialPlayerRepository.setBravaisBackdropOpacity(it) },
                    valueRange = 0f..1f,
                    colors = foliaSliderColors(),
                )
            }
            PanelInsetDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "播放顺序",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(chrome.modalChipFill, CircleShape)
                        .spatialHoverEffect()
                        .clickable { SpatialPlayerRepository.cyclePlaybackOrderMode() }
                        .padding(horizontal = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaybackOrderGlyph(mode = state.playbackOrderMode, tint = GlassInkPrimary, size = 13.dp)
                    Text(
                        text = state.playbackOrderMode.displayName,
                        style = PicoTheme.typography.labelSmall,
                        color = GlassInkPrimary,
                    )
                }
            }
        }
    }

    // 3. Volume & Sleep Timer
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "音量与定时")
        PanelGroupCard(useModalTokens = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VolumeSpeakerGlyph(
                        muted = state.isMuted,
                        level = state.appVolume,
                        tint = if (state.isMuted) GlassErrorInk else GlassInkPrimary,
                        size = 15.dp,
                    )
                    Text(
                        text = if (state.isMuted) "应用音量（已静音）" else "应用音量 · ${(state.appVolume * 100).roundToInt()}%",
                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(if (state.isMuted) chrome.modalRoseFill else chrome.modalChipFill, CircleShape)
                        .spatialHoverEffect()
                        .clickable { SpatialPlayerRepository.toggleMute() }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (state.isMuted) "取消静音" else "静音",
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state.isMuted) GlassErrorInk else GlassInkPrimary,
                    )
                }
            }
            Slider(
                value = state.appVolume.coerceIn(0f, 1f),
                onValueChange = { SpatialPlayerRepository.setAppVolume(it) },
                valueRange = 0f..1f,
                colors = foliaSliderColors(),
            )

            PanelInsetDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "睡眠定时",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = when {
                        state.sleepStopAfterCurrent -> "播完当前曲暂停"
                        state.sleepTimerRemainingMin != null -> "剩余 ${state.sleepTimerRemainingMin} 分钟暂停"
                        else -> "未开启"
                    },
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = if (state.sleepStopAfterCurrent || state.sleepTimerRemainingMin != null) GlassCyanInk else GlassInkSecondary,
                )
            }
            val sleepPresets = remember { listOf(-1 to "播完此曲", null to "关闭", 15 to "15分", 30 to "30分", 60 to "60分") }
            val sleepSelIdx = when {
                state.sleepStopAfterCurrent -> 0
                state.sleepTimerRemainingMin == null -> 1
                else -> sleepPresets.indexOfFirst { it.first == state.sleepTimerRemainingMin }.coerceAtLeast(1)
            }
            PanelSegmentedControl(
                labels = sleepPresets.map { it.second },
                selectedIndex = sleepSelIdx,
                onSelect = { idx ->
                    val chosen = sleepPresets[idx].first
                    if (chosen == -1) {
                        SpatialPlayerRepository.setSleepTimerStopAfterCurrent(true)
                    } else {
                        SpatialPlayerRepository.setSleepTimerStopAfterCurrent(false)
                        SpatialPlayerRepository.setSleepTimerMinutes(chosen)
                    }
                },
                useModalTokens = true,
                height = 29.dp,
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "暂停 / 恢复淡入淡出",
                subtitle = "消除暂停与继续时的瞬间截断感",
                checked = state.playbackFadeEnabled,
                onCheckedChange = { SpatialPlayerRepository.setPlaybackFadeEnabled(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "随机一轮不重复",
                subtitle = "洗完当前整轮歌单后再重新洗牌",
                checked = state.shuffleRoundNoRepeat,
                onCheckedChange = { SpatialPlayerRepository.setShuffleRoundNoRepeat(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "无法播放自动跳过",
                subtitle = "遇到 VIP 受限或失效音源时自动切下一首",
                checked = state.autoSkipUnplayable,
                onCheckedChange = { SpatialPlayerRepository.setAutoSkipUnplayable(it) },
            )
            PanelInsetDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "播放倍速",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = "%.2gx".format(state.playbackSpeed),
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassCyanInk,
                )
            }
            val speedIdx = PLAYBACK_SPEED_PRESETS.indexOfFirst { abs(state.playbackSpeed - it) < 0.02f }.coerceAtLeast(1)
            PanelSegmentedControl(
                labels = PLAYBACK_SPEED_PRESETS.map { "%.2gx".format(it) },
                selectedIndex = speedIdx,
                onSelect = { idx -> SpatialPlayerRepository.setPlaybackSpeed(PLAYBACK_SPEED_PRESETS[idx]) },
                useModalTokens = true,
                height = 29.dp,
            )
        }
    }

    // 3.5 Native Audio Equalizer & FX
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "音频效果器 (10 段 EQ 与效果链)")
        AudioEqualizerControlBlock(
            eqState = state.audioEqState,
            useModalTokens = true,
            onToggleEnabled = { SpatialPlayerRepository.setAudioEqEnabled(it) },
            onSelectPreset = { SpatialPlayerRepository.selectAudioEqPreset(it) },
            onOpenFullProcessor = onOpenFullAudioFx,
        )
    }

    // 4. Lyrics, Subtitles & Stage Stereo Depth
    val splitSupported = cfg.visualizerMode.supportsSpatialLayerSplit
    val depthInt = cfg.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "歌词舞台与字幕")
        PanelGroupCard(useModalTokens = true) {
            GlassSwitchRow(
                title = "显示中文译文",
                checked = cfg.showTranslation,
                onCheckedChange = { SpatialPlayerRepository.setShowTranslation(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "显示音译 / 罗马音",
                checked = cfg.showPhonetic,
                onCheckedChange = { SpatialPlayerRepository.setShowPhonetic(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "顶部伴唱与和声字幕",
                subtitle = "独立展示括号伴唱与 TTML 背景人声逐字扫光",
                checked = cfg.showHarmonySubtitle,
                onCheckedChange = { SpatialPlayerRepository.setShowHarmonySubtitle(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "切歌报幕卡片",
                subtitle = "切歌时在舞台角落轻盈浮现封面与曲目信息",
                checked = cfg.showNowPlayingCard,
                onCheckedChange = { SpatialPlayerRepository.setShowNowPlayingCard(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "净化首尾作词作曲杂讯",
                subtitle = "自动剔除开头与结尾的作词、作曲、编曲等制作人员行",
                checked = cfg.filterLyricCredits,
                onCheckedChange = { SpatialPlayerRepository.setFilterLyricCredits(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "自动跟随封面配色",
                subtitle = "从专辑封面提取高亮主题色同步注入歌词引擎",
                checked = cfg.useCoverThemeColors,
                onCheckedChange = { SpatialPlayerRepository.setUseCoverThemeColors(it) },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "每首切换随机词效",
                subtitle = "切歌时在 18 套 Folia 视觉引擎间自动轮换",
                checked = cfg.randomVisualizerPerSong,
                onCheckedChange = { SpatialPlayerRepository.setRandomVisualizerPerSong(it) },
            )
            PanelInsetDivider()
            if (splitSupported) {
                GlassSwitchRow(
                    title = "立体效果 (XR 景深)",
                    subtitle = "控制支持分层引擎的歌词与背景前后视差",
                    checked = cfg.spatialLayeredStage,
                    onCheckedChange = { SpatialPlayerRepository.setSpatialLayeredStage(it) },
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("层间景深跨度", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                    Text(
                        "${depthInt} dp",
                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassCyanInk,
                    )
                }
                Slider(
                    value = cfg.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP),
                    onValueChange = { SpatialPlayerRepository.setSpatialStageZDepthDp(it) },
                    valueRange = MIN_STAGE_Z_DEPTH_DP..MAX_STAGE_Z_DEPTH_DP,
                    colors = foliaSliderColors(),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "立体效果 (XR 景深)",
                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = "当前「${cfg.visualizerMode.displayName}」为一体全屏样式，不支持立体分层",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                    )
                }
            }
            PanelInsetDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("歌词字号缩放", style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium), color = GlassInkPrimary)
                Text(
                    "${(cfg.lyricsFontScale * 100).toInt()}%",
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassCyanInk,
                )
            }
            Slider(
                value = cfg.lyricsFontScale,
                onValueChange = { v -> SpatialPlayerRepository.updateVisualConfig { it.copy(lyricsFontScale = v) } },
                valueRange = 0.7f..1.45f,
                colors = foliaSliderColors(),
            )
            PanelInsetDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("单曲歌词时间轴微调", style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium), color = GlassInkPrimary)
                Text(
                    if (cfg.lyricOffsetMs > 0) "+%.1fs".format(cfg.lyricOffsetMs / 1000.0)
                    else "%.1fs".format(cfg.lyricOffsetMs / 1000.0),
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassCyanInk,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "-0.5s" to { SpatialPlayerRepository.adjustLyricOffset(-500L) },
                    "-0.2s" to { SpatialPlayerRepository.adjustLyricOffset(-200L) },
                    "0.0s" to { SpatialPlayerRepository.resetLyricOffset() },
                    "+0.2s" to { SpatialPlayerRepository.adjustLyricOffset(200L) },
                    "+0.5s" to { SpatialPlayerRepository.adjustLyricOffset(500L) },
                ).forEach { (label, action) ->
                    PanelTonalPill(
                        label = label,
                        selected = false,
                        onClick = action,
                        useModalTokens = true,
                        height = 28.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // 5. Library Backup
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "曲库与歌单备份")
        PanelGroupCard(useModalTokens = true) {
            Text(
                text = "导出路径：Download/FoliaSpace/library-backup.json",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                color = GlassInkSecondary,
            )
            val backupStatus = state.lastBackupStatus
            if (!backupStatus.isNullOrBlank()) {
                Text(
                    text = backupStatus,
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                    color = if (backupStatus.contains("失败") || backupStatus.contains("错误")) {
                        GlassErrorInk
                    } else {
                        GlassSuccessInk
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelTonalPill(
                    label = "导出 JSON 备份",
                    selected = true,
                    onClick = { SpatialPlayerRepository.exportLibraryBackupToDownloads() },
                    useModalTokens = true,
                    height = 32.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = "从备份恢复",
                    selected = false,
                    onClick = { SpatialPlayerRepository.importLibraryBackupFromDownloads() },
                    useModalTokens = true,
                    height = 32.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun lxPlatformShortLabel(platform: String): String = when (platform.lowercase()) {
    "kw" -> "酷我"
    "kg" -> "酷狗"
    "tx" -> "QQ"
    "wy" -> "网易云"
    else -> platform.uppercase()
}

@Composable
private fun SettingsBridgeTab(state: PlayerUiState) {
    val chrome = LocalFoliaChromePalette.current
    val st = state.stageState
    var stageUrl by remember(st.baseUrl) { mutableStateOf(st.baseUrl) }
    var stageToken by remember(st.token) { mutableStateOf(st.token) }
    var subUrl by remember(state.subsonicConfig.serverUrl) { mutableStateOf(state.subsonicConfig.serverUrl) }
    var subUser by remember(state.subsonicConfig.username) { mutableStateOf(state.subsonicConfig.username) }
    var subPass by remember(state.subsonicConfig.password) { mutableStateOf(state.subsonicConfig.password) }
    val fn = state.fnMusicConfig
    var fnServer by remember(fn.serverUrl) { mutableStateOf(fn.serverUrl) }
    var fnUser by remember(fn.username) { mutableStateOf(fn.username) }
    var fnPass by remember(fn.password) { mutableStateOf(fn.password) }
    val lx = state.lxMusicConfig
    var lxInput by remember { mutableStateOf("") }
    val context = LocalContext.current
    val inputColors = modalLiquidGlassInputColors()
    val inputTextStyle = PicoTheme.typography.bodySmall.copy(color = GlassInkPrimary)

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "PC FOLIA STAGE 联动 (:32107)")
        PanelGroupCard(useModalTokens = true) {
            TextField(
                value = stageUrl,
                onValueChange = { stageUrl = it },
                textStyle = inputTextStyle,
                colors = inputColors,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("http://127.0.0.1:32107", color = GlassInkSecondary) },
            )
            TextField(
                value = stageToken,
                onValueChange = { stageToken = it },
                textStyle = inputTextStyle,
                colors = inputColors,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("粘贴电脑端 Stage Bearer Token", color = GlassInkSecondary) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelTonalPill(
                    label = "粘贴 Token",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) stageToken = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
                PanelTonalPill(
                    label = "测试并连接",
                    selected = true,
                    onClick = {
                        SpatialPlayerRepository.updateStageConfig(stageUrl, stageToken, st.remoteProvider)
                        SpatialPlayerRepository.connectToFoliaStage()
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
                if (st.connected || st.wsConnected) {
                    PanelTonalPill(
                        label = "断开",
                        selected = false,
                        onClick = { SpatialPlayerRepository.disconnectFoliaStage() },
                        useModalTokens = true,
                        height = 30.dp,
                    )
                }
            }
            Text(
                text = st.statusMessage,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                color = if (st.wsConnected) GlassSuccessInk else GlassInkSecondary,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "NAVIDROME / SUBSONIC 自托管")
        PanelGroupCard(useModalTokens = true) {
            TextField(
                value = subUrl,
                onValueChange = { subUrl = it },
                textStyle = inputTextStyle,
                colors = inputColors,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("http://your-nas:4533", color = GlassInkSecondary) },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = subUser,
                    onValueChange = { subUser = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("用户名", color = GlassInkSecondary) },
                )
                TextField(
                    value = subPass,
                    onValueChange = { subPass = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("密码", color = GlassInkSecondary) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.subsonicConfig.statusMessage,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = if (state.subsonicConfig.connected) GlassSuccessInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
                PanelTonalPill(
                    label = "保存并连接",
                    selected = true,
                    onClick = {
                        SpatialPlayerRepository.updateSubsonicConfig(subUrl, subUser, subPass)
                        SpatialPlayerRepository.connectSubsonic()
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "飞牛音乐 fnOS (FnMusic)")
        PanelGroupCard(useModalTokens = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = fnServer,
                    onValueChange = { fnServer = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("如 192.168.1.10:5666 或纯 FN ID", color = GlassInkSecondary) },
                )
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) fnServer = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = fnUser,
                    onValueChange = { fnUser = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("飞牛音乐账号", color = GlassInkSecondary) },
                )
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) fnUser = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = fnPass,
                    onValueChange = { fnPass = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("密码（本地 SHA-256 摘要，不落明文）", color = GlassInkSecondary) },
                )
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) fnPass = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PanelTonalPill(
                    label = "登录并连接",
                    selected = true,
                    onClick = {
                        SpatialPlayerRepository.connectFnMusic(fnServer.trim(), fnUser.trim(), fnPass)
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
                if (fn.connected) {
                    PanelTonalPill(
                        label = "退出登录",
                        selected = false,
                        onClick = { SpatialPlayerRepository.disconnectFnMusic() },
                        useModalTokens = true,
                        height = 30.dp,
                    )
                }
            }
            val fnStatusCaption = if (
                fn.connected &&
                fn.resolvedBaseUrl.isNotBlank() &&
                !fn.statusMessage.contains(fn.resolvedBaseUrl, ignoreCase = true)
            ) {
                "${fn.statusMessage} · ${fn.resolvedBaseUrl}"
            } else {
                fn.statusMessage
            }
            Text(
                text = fnStatusCaption,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                color = if (fn.connected) GlassSuccessInk else GlassInkSecondary,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "LX 洛雪自定义音源 (LX Music)")
        PanelGroupCard(useModalTokens = true) {
            TextField(
                value = lxInput,
                onValueChange = { lxInput = it },
                textStyle = inputTextStyle,
                colors = inputColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                placeholder = { Text("粘贴 LX JS 脚本全文，或输入 https://...js 脚本直链", color = GlassInkSecondary) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) lxInput = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
                PanelTonalPill(
                    label = "导入脚本",
                    selected = true,
                    onClick = {
                        val trimmed = lxInput.trim()
                        if (trimmed.isBlank()) {
                            SpatialPlayerRepository.showTransientBanner("请先粘贴 LX JS 脚本全文或输入 https://...js 脚本直链")
                        } else if (
                            !trimmed.contains('\n') &&
                            !trimmed.contains('\r') &&
                            (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true))
                        ) {
                            SpatialPlayerRepository.importLxScriptFromUrl(trimmed)
                            lxInput = ""
                        } else {
                            SpatialPlayerRepository.importLxScriptFromText(trimmed)
                            lxInput = ""
                        }
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
                PanelTonalPill(
                    label = "扫描本地目录",
                    selected = false,
                    onClick = { SpatialPlayerRepository.scanExternalLxScripts() },
                    useModalTokens = true,
                    height = 30.dp,
                )
                if (lxInput.isNotEmpty()) {
                    PanelTonalPill(
                        label = "清空",
                        selected = false,
                        onClick = { lxInput = "" },
                        useModalTokens = true,
                        height = 30.dp,
                    )
                }
            }

            if (lx.scripts.isNotEmpty()) {
                val activeScript = lx.activeScript
                val activePlatforms = activeScript?.supportedPlatforms.orEmpty()
                if (activePlatforms.isNotEmpty()) {
                    PanelInsetDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "当前平台",
                            style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            color = GlassInkPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            activePlatforms.forEach { p ->
                                PanelTonalPill(
                                    label = lxPlatformShortLabel(p),
                                    selected = lx.activePlatform.equals(p, ignoreCase = true),
                                    onClick = { SpatialPlayerRepository.setLxActivePlatform(p) },
                                    useModalTokens = true,
                                    height = 26.dp,
                                )
                            }
                        }
                    }
                }

                PanelInsetDivider()
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    lx.scripts.forEach { rec ->
                        val isSelectedScript = rec.id == activeScript?.id
                        val platformsTag = rec.supportedPlatforms.joinToString(" / ") { lxPlatformShortLabel(it) }
                        val metaLine = listOfNotNull(
                            rec.author.takeIf { it.isNotBlank() },
                            platformsTag.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = rec.name,
                                        style = PicoTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = GlassInkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (rec.version.isNotBlank()) {
                                        Text(
                                            text = "v${rec.version}",
                                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp)
                                                .merge(FoliaTabularNumeralStyle),
                                            color = GlassInkSecondary,
                                        )
                                    }
                                }
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                                        color = GlassInkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PanelTonalPill(
                                    label = if (isSelectedScript) "使用中" else "启用",
                                    selected = isSelectedScript,
                                    onClick = { SpatialPlayerRepository.selectLxScript(rec.id) },
                                    useModalTokens = true,
                                    height = 26.dp,
                                )
                                Box(
                                    modifier = Modifier
                                        .height(26.dp)
                                        .clip(CircleShape)
                                        .background(chrome.modalRoseFill, CircleShape)
                                        .spatialHoverEffect()
                                        .clickable { SpatialPlayerRepository.removeLxScript(rec.id) }
                                        .padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "删除",
                                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                                        color = GlassErrorInk,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = lx.statusMessage,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                color = if (lx.connected) GlassSuccessInk else GlassInkSecondary,
            )
        }
    }
}

private const val FOLIA_SPACE_GITHUB_URL = "https://github.com/Chitius/folia-space"

@Composable
private fun SettingsAboutAndCreditsTab() {
    val chrome = LocalFoliaChromePalette.current
    val context = LocalContext.current

    // 1. Clean understated brand card with synced circular launcher icon & GitHub icon link
    PanelGroupCard(useModalTokens = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(currentFoliaLogoResId()),
                contentDescription = "Folia Space",
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .then(
                        if (!chrome.isDark) {
                            Modifier.border(0.6.dp, chrome.modalSectionBorder, CircleShape)
                        } else {
                            Modifier
                        },
                    ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Folia Space",
                        style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = "V0.2.1",
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassCyanInk,
                    )
                }
                Text(
                    text = "PICO OS 6 空间音乐与歌词应用",
                    style = PicoTheme.typography.bodySmall,
                    color = GlassInkSecondary,
                )
            }
            SpatialHoverBackingBox(
                onClick = {
                    val launched = runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(FOLIA_SPACE_GITHUB_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        true
                    }.getOrDefault(false)
                    if (!launched) {
                        writeClipboardPlainText(context, "Folia Space GitHub", FOLIA_SPACE_GITHUB_URL)
                        SpatialPlayerRepository.showTransientBanner("未检测到浏览器，已复制 GitHub 仓库链接")
                    }
                },
                active = true,
                activeFill = chrome.modalSubtleFill,
                activeBorder = chrome.modalSectionBorder,
                modifier = Modifier.size(34.dp),
            ) {
                GitHubMarkGlyph(tint = GlassInkPrimary, size = 17.dp)
            }
        }
    }

    // 2. Concise, balanced upstream credits
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "上游项目与致谢")
        PanelGroupCard(useModalTokens = true, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Folia (folia-major)",
                style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
            )
            Text(
                text = "本项目基于桌面端开源项目 Folia 进行空间适配，感谢发起人 @chthollyphile 及全体上游社区贡献者的开源工作。",
                style = PicoTheme.typography.bodyTiny,
                color = GlassInkSecondary,
            )
            Text(
                text = "github.com/chthollyphile/folia-major",
                style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                color = GlassCyanInk,
            )
        }
    }

    // 3. Open-source license & components
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "开源许可与致谢组件", trailing = "GNU AGPL-3.0")
        PanelGroupCard(useModalTokens = true, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "遵循上游协议，Folia Space 采用 GNU AGPL-3.0 开源许可。",
                style = PicoTheme.typography.bodyTiny,
                color = GlassInkSecondary,
            )
            PanelInsetDivider()
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                    "AMLL TTML Database",
                    "LRCLIB",
                    "Fusion Pixel Font",
                    "PixiJS & Three.js",
                    "PICO Spatial SDK",
                ).forEach { name ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(GlassCyanDot),
                        )
                        Text(
                            text = name,
                            style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                            color = GlassInkPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAiThemeTab(state: PlayerUiState) {
    val context = LocalContext.current
    val settings = state.aiThemeSettings
    var apiUrl by remember(settings.apiUrl) { mutableStateOf(settings.apiUrl) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var model by remember(settings.model) { mutableStateOf(settings.model) }
    val isBusy = state.aiThemeStatus == AiThemeGenerationStatus.GENERATING ||
        state.aiThemeStatus == AiThemeGenerationStatus.TESTING_CONNECTION
    val isError = state.aiThemeStatus == AiThemeGenerationStatus.ERROR

    val inputColors = modalLiquidGlassInputColors()
    val inputTextStyle = PicoTheme.typography.bodySmall.copy(color = GlassInkPrimary)

    // 1. Provider Preset & Connection
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "模型服务商与连接")
        PanelGroupCard(useModalTokens = true) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "常用预设",
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                    color = GlassInkSecondary,
                )
                AiProviderPreset.entries.chunked(4).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = settings.presetId == preset.id
                            PanelTonalPill(
                                label = preset.displayName,
                                selected = selected,
                                onClick = {
                                    SpatialPlayerRepository.applyAiProviderPreset(preset)
                                    if (preset != AiProviderPreset.CUSTOM) {
                                        apiUrl = preset.baseUrl
                                        model = preset.defaultModel
                                    }
                                },
                                useModalTokens = true,
                                height = 28.dp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(4 - rowPresets.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            PanelInsetDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "接口协议",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = settings.protocol.displayName,
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                )
            }
            PanelSegmentedControl(
                labels = AiProviderProtocol.entries.map { it.displayName },
                selectedIndex = AiProviderProtocol.entries.indexOf(settings.protocol).coerceAtLeast(0),
                onSelect = { idx ->
                    val nextProto = AiProviderProtocol.entries[idx]
                    SpatialPlayerRepository.updateAiThemeSettings { cur ->
                        cur.copy(
                            protocol = nextProto,
                            presetId = if (cur.protocol == nextProto) cur.presetId else AiProviderPreset.CUSTOM.id,
                            apiUrl = if (cur.apiUrl.isBlank() || cur.protocol != nextProto) nextProto.defaultBaseUrl else cur.apiUrl,
                            model = if (cur.model.isBlank() || cur.protocol != nextProto) nextProto.defaultModel else cur.model,
                        )
                    }
                },
                useModalTokens = true,
                height = 29.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Base URL（如 https://api.deepseek.com/v1）", color = GlassInkSecondary) },
                )
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) apiUrl = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("API Key（串流时可直接粘贴电脑剪贴板）", color = GlassInkSecondary) },
                )
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) apiKey = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
                if (apiKey.isNotEmpty()) {
                    PanelTonalPill(
                        label = "清空",
                        selected = false,
                        onClick = { apiKey = "" },
                        useModalTokens = true,
                        height = 30.dp,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = model,
                    onValueChange = { model = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("模型名称（如 deepseek-chat / gpt-4o-mini）", color = GlassInkSecondary) },
                )
                PanelTonalPill(
                    label = "粘贴",
                    selected = false,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isNotEmpty()) model = clip
                    },
                    useModalTokens = true,
                    height = 30.dp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelTonalPill(
                    label = "保存配置",
                    selected = false,
                    onClick = {
                        SpatialPlayerRepository.updateAiThemeSettings {
                            it.copy(
                                apiUrl = apiUrl.trim(),
                                apiKey = apiKey.trim(),
                                model = model.trim(),
                            )
                        }
                        SpatialPlayerRepository.showTransientBanner("已保存 AI 主题配置")
                    },
                    useModalTokens = true,
                    height = 31.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = if (state.aiThemeStatus == AiThemeGenerationStatus.TESTING_CONNECTION) "测试中…" else "测试连接",
                    selected = true,
                    onClick = {
                        if (isBusy) return@PanelTonalPill
                        SpatialPlayerRepository.updateAiThemeSettings {
                            it.copy(
                                apiUrl = apiUrl.trim(),
                                apiKey = apiKey.trim(),
                                model = model.trim(),
                            )
                        }
                        SpatialPlayerRepository.testAiConnection()
                    },
                    useModalTokens = true,
                    height = 31.dp,
                    modifier = Modifier.weight(1f),
                )
            }

            val statusMsg = state.aiThemeStatusMessage
            if (!statusMsg.isNullOrBlank()) {
                Text(
                    text = statusMsg,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = if (isError) GlassErrorInk else GlassSuccessInk,
                )
            }
        }
    }

    // 2. Auto-Generation & Cache
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "自动生成与缓存")
        PanelGroupCard(useModalTokens = true) {
            GlassSwitchRow(
                title = "切歌时自动生成 AI 主题",
                subtitle = "仅在已配置 API Key 且该曲未缓存时触发",
                checked = settings.autoGenerateOnTrackChange,
                onCheckedChange = { checked ->
                    SpatialPlayerRepository.updateAiThemeSettings { it.copy(autoGenerateOnTrackChange = checked) }
                },
            )
            PanelInsetDivider()
            GlassSwitchRow(
                title = "优先使用已缓存 AI 主题",
                subtitle = "切歌命中本地缓存时自动应用该曲 AI 配色",
                checked = settings.preferCachedAiTheme,
                onCheckedChange = { checked ->
                    SpatialPlayerRepository.updateAiThemeSettings { it.copy(preferCachedAiTheme = checked) }
                },
            )
            PanelInsetDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "已缓存 ${state.aiThemeCacheCount} 首单曲主题",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassInkSecondary,
                )
                PanelTonalPill(
                    label = "清空缓存",
                    selected = false,
                    onClick = { SpatialPlayerRepository.clearAllAiThemeCache() },
                    useModalTokens = true,
                    height = 28.dp,
                )
            }
        }
    }

    // 3. Zero-Key Clipboard Workflow (leverages PICO OS 6 PC-shared clipboard)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PanelSectionEyebrow(text = "免 Key 剪贴板工作流")
        PanelGroupCard(useModalTokens = true) {
            Text(
                text = "无需填写 API Key：复制当前歌曲提示词发给任意网页 AI，复制返回的 JSON 即可一键导入。",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                color = GlassInkSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelTonalPill(
                    label = "复制本曲 Prompt",
                    selected = false,
                    onClick = {
                        val prompt = SpatialPlayerRepository.buildCurrentTrackAiPrompt()
                        if (prompt.isNullOrBlank()) {
                            SpatialPlayerRepository.showTransientBanner("当前暂无曲目，无法生成提示词")
                        } else if (writeClipboardPlainText(context, "Folia AI Theme Prompt", prompt)) {
                            SpatialPlayerRepository.showTransientBanner("已复制本曲 Prompt")
                        }
                    },
                    useModalTokens = true,
                    height = 30.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = "粘贴 JSON 导入",
                    selected = true,
                    onClick = {
                        val clip = readClipboardPlainText(context)
                        if (clip.isBlank()) {
                            SpatialPlayerRepository.showTransientBanner("剪贴板为空，请先复制 AI 返回的主题 JSON")
                        } else {
                            SpatialPlayerRepository.importAiThemeJsonForCurrentTrack(clip)
                        }
                    },
                    useModalTokens = true,
                    height = 30.dp,
                    modifier = Modifier.weight(1f),
                )
            }
            if (state.activeSongAiTheme != null) {
                PanelTonalPill(
                    label = "复制当前主题 JSON",
                    selected = false,
                    onClick = {
                        val json = SpatialPlayerRepository.exportCurrentAiThemeJson()
                        if (!json.isNullOrBlank() && writeClipboardPlainText(context, "Folia AI Theme JSON", json)) {
                            SpatialPlayerRepository.showTransientBanner("已复制当前歌曲主题 JSON")
                        }
                    },
                    useModalTokens = true,
                    height = 28.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
