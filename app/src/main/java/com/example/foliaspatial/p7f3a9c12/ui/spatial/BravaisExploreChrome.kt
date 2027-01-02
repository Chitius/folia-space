package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.AddSourcePlusGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.DirectionalChevronGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsGearGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SpatialEdgeFadeGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SpatialFiniteWallGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SpatialPosterFocusTintGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ThemeSunMoonGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import kotlinx.coroutines.flow.StateFlow

private val TopBarShape = CircleShape

private fun ExploreCategory.shortTabLabel(): String = when (this) {
    ExploreCategory.RECOMMEND -> "推荐"
    ExploreCategory.TOPLIST -> "榜单"
    ExploreCategory.DAILY_30 -> "每日"
    ExploreCategory.LIKED -> "喜欢"
    ExploreCategory.RECENT -> "最近"
    ExploreCategory.MY_PLAYLISTS -> "我的"
    ExploreCategory.PERSONAL_FM -> "漫游"
}

internal fun lerpBravaisChromeZ(flatDp: Float, domeDp: Float, strength: Float): Float {
    val s = strength.coerceIn(0f, 1f)
    return flatDp + (domeDp - flatDp) * s
}

/**
 * Returns ONLY the logged-in / ready music sources for the Home top bar (matching Desktop Folia):
 * `LOCAL_DEVICE` is always ready; online/bridge/Subsonic sources appear once logged in / configured.
 */
internal fun filterTopBarVisibleSources(
    enabledSources: List<MusicSourceType>,
    qqLoggedIn: Boolean,
    kugouLoggedIn: Boolean,
    neteaseLoggedIn: Boolean,
    subsonicReady: Boolean,
    bridgeConnected: Boolean,
    bodianLoggedIn: Boolean = false,
    ytmReady: Boolean = false,
    fnMusicConnected: Boolean = false,
    lxMusicReady: Boolean = false,
): List<MusicSourceType> {
    val candidates = enabledSources.ifEmpty { listOf(MusicSourceType.LOCAL_DEVICE) }
    val ready = candidates.filter { src ->
        when (src) {
            MusicSourceType.LOCAL_DEVICE -> true
            MusicSourceType.QQ_MUSIC -> qqLoggedIn
            MusicSourceType.KUGOU_MUSIC -> kugouLoggedIn
            MusicSourceType.BODIAN_MUSIC -> bodianLoggedIn
            MusicSourceType.YOUTUBE_MUSIC -> ytmReady
            MusicSourceType.NETEASE_CLOUD -> neteaseLoggedIn
            MusicSourceType.NAVIDROME_SUBSONIC -> subsonicReady
            MusicSourceType.FN_MUSIC -> fnMusicConnected
            MusicSourceType.LX_MUSIC -> lxMusicReady
            MusicSourceType.PC_FOLIA_STAGE -> bridgeConnected
            MusicSourceType.DEMO_SHOWCASE -> false
        }
    }
    return ready.ifEmpty { listOf(MusicSourceType.LOCAL_DEVICE) }
}

internal fun formatTrackTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}

@Composable
internal fun SpatialIconToggleCircle(
    enabled: Boolean,
    onToggle: () -> Unit,
    size: Dp = 34.dp,
    hoverGroup: SpatialHoverEffectGroup? = null,
    modifier: Modifier = Modifier,
    content: @Composable (tint: Color, active: Boolean) -> Unit,
) {
    val tint = if (enabled) GlassCyanInk else GlassInkSecondary
    SpatialHoverBackingBox(
        onClick = onToggle,
        active = enabled,
        activeFill = GlassCyanFill,
        hoverGroup = hoverGroup,
        modifier = modifier.size(size),
    ) {
        content(tint, enabled)
    }
}

@Composable
internal fun FloatingBravaisTopBar(
    visibleSources: List<MusicSourceType>,
    currentSource: MusicSourceType,
    currentCategory: ExploreCategory,
    finiteWallEnabled: Boolean,
    posterTintEnabled: Boolean,
    fadeEnabled: Boolean,
    showTooltips: Boolean = true,
    searchQuery: String,
    showWebLogin: Boolean,
    accountLoggedIn: Boolean,
    accountNickname: String,
    accountAvatarUrl: String? = null,
    onSelectSource: (MusicSourceType) -> Unit,
    onOpenSourceSettings: () -> Unit,
    onSelectCategory: (ExploreCategory) -> Unit,
    onToggleFiniteWall: () -> Unit,
    onTogglePosterTint: () -> Unit,
    onToggleFade: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenSearchPanel: () -> Unit = onSearchSubmit,
    searchPanelOpen: Boolean = false,
    onOpenWebLogin: () -> Unit,
    onRefreshExplore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val loginLabel = if (accountLoggedIn && accountNickname.isNotBlank()) {
        accountNickname
    } else {
        "登录"
    }

    val addSourceHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val finiteWallHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val posterTintHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val fadeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val themeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val settingsHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    var topBarRootLeftPx by remember { mutableFloatStateOf(0f) }
    var addSourceCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var finiteWallCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var posterTintCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var fadeCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var themeCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var settingsCenterXPx by remember { mutableFloatStateOf(Float.NaN) }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            topBarRootLeftPx = coords.positionInRoot().x
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .liquidGlassBubble(shape = TopBarShape)
                .padding(horizontal = 13.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Folia Space 3D logo + logged-in/ready source selector tabs + `+` ("添加更多音源") button.
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = currentFoliaLogoResId()),
                    contentDescription = "Folia Space",
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .then(
                            if (!chrome.isDark) {
                                Modifier.border(0.5.dp, chrome.cardBorder, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                )
                Spacer(modifier = Modifier.width(6.dp))
                visibleSources.forEach { source ->
                    MinimalTopBarTab(
                        label = source.shortLabel,
                        selected = currentSource == source,
                        accentColor = GlassInkPrimary,
                        onClick = { onSelectSource(source) },
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                SpatialHoverBackingBox(
                    onClick = onOpenSourceSettings,
                    hoverGroup = addSourceHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    modifier = Modifier
                        .size(28.dp)
                        .onGloballyPositioned { coords ->
                            addSourceCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                        },
                ) {
                    AddSourcePlusGlyph(
                        tint = GlassInkSecondary,
                        size = 13.dp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(GlassDivider),
            )

            // Center: Category tabs (推荐 / 榜单 / 每日 / 喜欢 / 最近 / 我的 / 漫游).
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExploreCategory.entries.forEach { category ->
                    MinimalTopBarTab(
                        label = category.shortTabLabel(),
                        selected = currentCategory == category,
                        accentColor = GlassCyanInk,
                        onClick = { onSelectCategory(category) },
                    )
                }
            }

            // Right: Wall toggles (有限墙模式 · 海报聚焦叠色 · 边缘渐隐) + SearchField + Web Login + Refresh + Theme + Settings.
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpatialIconToggleCircle(
                    enabled = finiteWallEnabled,
                    onToggle = onToggleFiniteWall,
                    size = 34.dp,
                    hoverGroup = finiteWallHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        finiteWallCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
                ) { tint, active ->
                    SpatialFiniteWallGlyph(tint = tint, size = 16.5.dp, active = active)
                }
                SpatialIconToggleCircle(
                    enabled = posterTintEnabled,
                    onToggle = onTogglePosterTint,
                    size = 34.dp,
                    hoverGroup = posterTintHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        posterTintCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
                ) { tint, active ->
                    SpatialPosterFocusTintGlyph(tint = tint, size = 16.dp, active = active)
                }
                SpatialIconToggleCircle(
                    enabled = fadeEnabled,
                    onToggle = onToggleFade,
                    size = 34.dp,
                    hoverGroup = fadeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        fadeCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
                ) { tint, active ->
                    SpatialEdgeFadeGlyph(tint = tint, size = 18.dp, active = active)
                }

                CompactTopBarSearchPill(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    onSearchSubmit = onSearchSubmit,
                    onOpenSearchPanel = onOpenSearchPanel,
                    panelOpen = searchPanelOpen,
                    modifier = Modifier.width(124.dp),
                )

                if (showWebLogin) {
                    SpatialHoverBackingRow(
                        onClick = onOpenWebLogin,
                        active = false,
                        contentPadding = if (accountLoggedIn) {
                            PaddingValues(start = 6.dp, end = 10.dp)
                        } else {
                            PaddingValues(horizontal = 10.dp)
                        },
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .widthIn(min = 50.dp, max = 132.dp)
                            .height(34.dp),
                    ) {
                        if (accountLoggedIn) {
                            val avatarUrl = accountAvatarUrl?.trim()?.takeIf { it.isNotEmpty() }
                            if (avatarUrl != null) {
                                SpatialCoverImage(
                                    url = avatarUrl,
                                    accentColorHex = 0xFF38BDF8,
                                    cornerRadius = 9.dp,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .border(0.65.dp, GlassCyanBorder, CircleShape),
                                )
                            } else {
                                val initial = loginLabel.firstOrNull()?.uppercase() ?: "U"
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(GlassCyanFill)
                                        .border(0.65.dp, GlassCyanBorder, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = initial,
                                        style = PicoTheme.typography.bodyTiny.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = GlassCyanInk,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Text(
                            text = loginLabel,
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (accountLoggedIn) GlassInkPrimary else GlassCyanInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                SpatialHoverBackingRow(
                    onClick = onRefreshExplore,
                    contentPadding = PaddingValues(horizontal = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.height(34.dp),
                ) {
                    Text(
                        text = "↻ 换一批",
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = GlassInkPrimary,
                        maxLines = 1,
                    )
                }

                SpatialHoverBackingBox(
                    onClick = { SpatialPlayerRepository.toggleChromeThemeMode() },
                    hoverGroup = themeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    modifier = Modifier
                        .size(34.dp)
                        .onGloballyPositioned { coords ->
                            themeCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                        },
                ) {
                    ThemeSunMoonGlyph(
                        isDark = chrome.isDark,
                        tint = GlassInkPrimary,
                        size = 15.5.dp,
                    )
                }

                SpatialHoverBackingBox(
                    onClick = onOpenSettings,
                    hoverGroup = settingsHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    modifier = Modifier
                        .size(34.dp)
                        .onGloballyPositioned { coords ->
                            settingsCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                        },
                ) {
                    SettingsGearGlyph(tint = GlassInkPrimary, size = 16.dp)
                }
            }
        }

        if (showTooltips) {
            if (!addSourceCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "添加更多音源",
                    group = addSourceHoverGroup,
                    anchorCenterXPx = addSourceCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!finiteWallCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "有限墙模式",
                    group = finiteWallHoverGroup,
                    anchorCenterXPx = finiteWallCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!posterTintCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "海报聚焦叠色",
                    group = posterTintHoverGroup,
                    anchorCenterXPx = posterTintCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!fadeCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "边缘渐隐",
                    group = fadeHoverGroup,
                    anchorCenterXPx = fadeCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!themeCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = if (chrome.isDark) "浅色主题" else "深色主题",
                    group = themeHoverGroup,
                    anchorCenterXPx = themeCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!settingsCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "设置",
                    group = settingsHoverGroup,
                    anchorCenterXPx = settingsCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
        }
    }
}

/**
 * Compact 34.dp-tall pill search input aligned 1:1 in height with all sibling top-bar buttons
 * (SpatialUI's default SearchField enforces a 48.dp minimum height).
 */
@Composable
private fun CompactTopBarSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenSearchPanel: () -> Unit = onSearchSubmit,
    panelOpen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (isFocused || panelOpen) GlassCyanFill else GlassInputBg)
            .border(
                width = if (isFocused || panelOpen) 0.85.dp else 0.dp,
                color = if (isFocused || panelOpen) GlassCyanBorder else Color.Transparent,
                shape = CircleShape,
            )
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .spatialHoverEffect()
                .clickable(onClick = onOpenSearchPanel),
            contentAlignment = Alignment.Center,
        ) {
            SearchMagnifierGlyph(
                tint = if (isFocused || panelOpen) GlassCyanInk else GlassInkSecondary,
                size = 13.5.dp,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = PicoTheme.typography.bodySmall.copy(
                color = GlassInkPrimary,
                fontSize = 12.sp,
            ),
            cursorBrush = SolidColor(GlassCyanInk),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isFocused = it.isFocused },
        )
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(GlassChipFill, CircleShape)
                    .spatialHoverEffect()
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✕",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                    color = GlassInkSecondary,
                )
            }
        }
    }
}

@Composable
private fun MinimalTopBarTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) GlassChipActiveFill else Color.Transparent, CircleShape)
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) GlassInkPrimary else GlassInkSecondary,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .width(if (selected) 16.dp else 0.dp)
                .height(1.5.dp)
                .background(if (selected) accentColor else Color.Transparent),
        )
    }
}

@Composable
internal fun QuickSearchHitsStrip(
    results: List<TrackItem>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayTrack: (TrackItem) -> Unit,
    onClearSearch: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .liquidGlassBubble(shape = CircleShape)
                .spatialHoverEffect()
                .clickable(onClick = onClearSearch)
                .padding(start = 14.dp, end = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "单曲命中 · ${results.size}",
                    style = PicoTheme.typography.labelSmall
                        .copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassAmberInk,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(GlassChipFill, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✕",
                        style = PicoTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = GlassInkPrimary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        results.take(18).forEach { track ->
            val isCurrent = track.id == currentTrackId
            Row(
                modifier = Modifier
                    .widthIn(min = 186.dp, max = 250.dp)
                    .height(48.dp)
                    .liquidGlassBubble(shape = CircleShape)
                    .then(
                        if (isCurrent) Modifier.background(GlassAmberFill, CircleShape)
                        else Modifier,
                    )
                    .spatialHoverEffect()
                    .clickable { onPlayTrack(track) }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpatialCoverImage(
                    url = track.coverUrl,
                    accentColorHex = track.paletteHint.accentHex,
                    contentDescription = track.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(34.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = if (isCurrent && isPlaying) "♪ ${track.title}" else track.title,
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isCurrent) GlassAmberInk else GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatTrackTime(track.durationMs),
                    style = PicoTheme.typography.bodyTiny
                        .copy(fontSize = 10.sp)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassInkSecondary,
                )
            }
        }
        }
    }
}

/**
 * Independent floating status popup toast bubble hovering above popovers & bottom capsule.
 */
@Composable
internal fun BravaisStatusToastBanner(
    banner: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .liquidGlassBubble(shape = CircleShape, denser = true)
            .padding(horizontal = 16.dp, vertical = 5.dp),
    ) {
        Text(
            text = banner,
            style = PicoTheme.typography.bodyTiny.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = GlassInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Bottom Light Liquid Glass chrome row hosting:
 * - Collection mode left-flank icon-only Back circle (`返回书库`)
 * - Center [FloatingNowPlayingCapsule]
 * - Home mode right-flank icon-only `效果` circle
 * - Collection mode right-flank floating bar (`设置 · 效果 · 有限墙模式 · 海报聚焦叠色 · 边缘渐隐`)
 */
@Composable
internal fun BravaisBottomChromeRow(
    isCollectionMode: Boolean,
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackCoverUrl: String?,
    accentHex: Long,
    isPlaying: Boolean,
    isLiked: Boolean,
    isMuted: Boolean,
    appVolume: Float,
    playbackOrderMode: PlaybackOrderMode,
    queueCount: Int,
    queueOpen: Boolean,
    playlistPickerOpen: Boolean,
    effectsPanelOpen: Boolean,
    settingsModalOpen: Boolean,
    qrLoginVisible: Boolean,
    finiteWallEnabled: Boolean,
    posterTintEnabled: Boolean,
    fadeEnabled: Boolean,
    activeLyricSnippet: String?,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    onCloseExpandedTile: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlaylistPicker: () -> Unit,
    onOpenArtistHotSongs: () -> Unit,
    onToggleMute: () -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onToggleQueuePopover: () -> Unit,
    onLocatePlaying: () -> Unit,
    onEnterCompanion: () -> Unit,
    onEnterPlayerStage: () -> Unit,
    onToggleEffectsPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFiniteWall: () -> Unit,
    onTogglePosterTint: () -> Unit,
    onToggleDisplayMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Collection mode: icon-only Back circle flanks LEFT of bottom Now-Playing capsule.
            AnimatedVisibility(
                visible = isCollectionMode,
                enter = fadeIn(animationSpec = composeTween(180)),
                exit = fadeOut(animationSpec = composeTween(140)),
            ) {
                val colBackHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                var backBoxRootLeftPx by remember { mutableFloatStateOf(0f) }
                var backBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        backBoxRootLeftPx = coords.positionInRoot().x
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .liquidGlassNavBubble(shape = CircleShape)
                            .spatialHoverEffectGroup(
                                colBackHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            )
                            .spatialHoverEffect()
                            .clickable(onClick = onCloseExpandedTile)
                            .onGloballyPositioned { coords ->
                                backBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        DirectionalChevronGlyph(pointLeft = true, tint = GlassNavInk, size = 18.dp)
                    }
                    if (!queueOpen && !playlistPickerOpen && !settingsModalOpen && !qrLoginVisible && !backBtnCenterXPx.isNaN()) {
                        SpatialDwellTooltipPill(
                            label = "返回书库",
                            group = colBackHoverGroup,
                            anchorCenterXPx = backBtnCenterXPx - backBoxRootLeftPx,
                            topOffsetDp = (-43).dp,
                        )
                    }
                }
            }

            FloatingNowPlayingCapsule(
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                trackAlbum = trackAlbum,
                trackCoverUrl = trackCoverUrl,
                accentHex = accentHex,
                isPlaying = isPlaying,
                isLiked = isLiked,
                isMuted = isMuted,
                appVolume = appVolume,
                playbackOrderMode = playbackOrderMode,
                queueCount = queueCount,
                queueOpen = queueOpen,
                playlistPickerOpen = playlistPickerOpen,
                activeLyricSnippet = activeLyricSnippet,
                telemetryFlow = telemetryFlow,
                onTogglePlayPause = onTogglePlayPause,
                onPrevTrack = onPrevTrack,
                onNextTrack = onNextTrack,
                onToggleLike = onToggleLike,
                onTogglePlaylistPicker = onTogglePlaylistPicker,
                onOpenArtistHotSongs = onOpenArtistHotSongs,
                onToggleMute = onToggleMute,
                onCyclePlaybackOrder = onCyclePlaybackOrder,
                onToggleQueuePopover = onToggleQueuePopover,
                onLocatePlaying = onLocatePlaying,
                onEnterCompanion = onEnterCompanion,
                onEnterPlayerStage = onEnterPlayerStage,
            )

            // Home mode: standalone icon-only `效果` bubble flanks RIGHT of bottom Now-Playing capsule.
            AnimatedVisibility(
                visible = !isCollectionMode,
                enter = fadeIn(animationSpec = composeTween(180)),
                exit = fadeOut(animationSpec = composeTween(140)),
            ) {
                val homeEffectHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                var homeEffectRootLeftPx by remember { mutableFloatStateOf(0f) }
                var homeEffectCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        homeEffectRootLeftPx = coords.positionInRoot().x
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .liquidGlassBubble(shape = CircleShape)
                            .then(
                                if (effectsPanelOpen) {
                                    Modifier.background(GlassCyanFill, CircleShape)
                                } else {
                                    Modifier
                                },
                            )
                            .spatialHoverEffectGroup(
                                homeEffectHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            )
                            .spatialHoverEffect()
                            .clickable(onClick = onToggleEffectsPanel)
                            .onGloballyPositioned { coords ->
                                homeEffectCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        StyleListMenuGlyph(
                            tint = if (effectsPanelOpen) GlassCyanInk else GlassInkPrimary,
                            size = 16.5.dp,
                        )
                    }
                    if (!queueOpen && !playlistPickerOpen && !effectsPanelOpen && !settingsModalOpen && !qrLoginVisible && !homeEffectCenterXPx.isNaN()) {
                        SpatialDwellTooltipPill(
                            label = "效果",
                            group = homeEffectHoverGroup,
                            anchorCenterXPx = homeEffectCenterXPx - homeEffectRootLeftPx,
                            topOffsetDp = (-43).dp,
                        )
                    }
                }
            }

            // Collection mode: icon-only `设置 · 效果 · 有限墙模式 · 海报聚焦叠色 · 边缘渐隐` bubble flanks RIGHT of bottom Now-Playing capsule.
            AnimatedVisibility(
                visible = isCollectionMode,
                enter = fadeIn(animationSpec = composeTween(180)),
                exit = fadeOut(animationSpec = composeTween(140)),
            ) {
                val colSettingsHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val colEffectHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val colFiniteWallHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val colPosterTintHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val colFadeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                var flankRootLeftPx by remember { mutableFloatStateOf(0f) }
                var colSettingsCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var colEffectCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var colFiniteWallCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var colPosterTintCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var colFadeCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        flankRootLeftPx = coords.positionInRoot().x
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .liquidGlassBubble(shape = CircleShape)
                            .padding(horizontal = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpatialHoverBackingBox(
                            onClick = onOpenSettings,
                            active = settingsModalOpen,
                            activeFill = GlassCyanFill,
                            hoverGroup = colSettingsHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            modifier = Modifier
                                .size(34.dp)
                                .onGloballyPositioned { coords ->
                                    colSettingsCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                },
                        ) {
                            SettingsGearGlyph(
                                tint = if (settingsModalOpen) GlassCyanInk else GlassInkPrimary,
                                size = 15.5.dp,
                            )
                        }
                        SpatialIconToggleCircle(
                            enabled = effectsPanelOpen,
                            onToggle = onToggleEffectsPanel,
                            size = 34.dp,
                            hoverGroup = colEffectHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            modifier = Modifier.onGloballyPositioned { coords ->
                                colEffectCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                            },
                        ) { tint, _ ->
                            StyleListMenuGlyph(tint = tint, size = 15.dp)
                        }
                        SpatialIconToggleCircle(
                            enabled = finiteWallEnabled,
                            onToggle = onToggleFiniteWall,
                            size = 34.dp,
                            hoverGroup = colFiniteWallHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            modifier = Modifier.onGloballyPositioned { coords ->
                                colFiniteWallCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                            },
                        ) { tint, active ->
                            SpatialFiniteWallGlyph(tint = tint, size = 16.5.dp, active = active)
                        }
                        SpatialIconToggleCircle(
                            enabled = posterTintEnabled,
                            onToggle = onTogglePosterTint,
                            size = 34.dp,
                            hoverGroup = colPosterTintHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            modifier = Modifier.onGloballyPositioned { coords ->
                                colPosterTintCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                            },
                        ) { tint, active ->
                            SpatialPosterFocusTintGlyph(tint = tint, size = 16.dp, active = active)
                        }
                        SpatialIconToggleCircle(
                            enabled = fadeEnabled,
                            onToggle = onToggleDisplayMode,
                            size = 34.dp,
                            hoverGroup = colFadeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                            modifier = Modifier.onGloballyPositioned { coords ->
                                colFadeCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                            },
                        ) { tint, active ->
                            SpatialEdgeFadeGlyph(tint = tint, size = 18.dp, active = active)
                        }
                    }
                    if (!queueOpen && !playlistPickerOpen && !effectsPanelOpen && !settingsModalOpen && !qrLoginVisible) {
                        if (!colSettingsCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "设置",
                                group = colSettingsHoverGroup,
                                anchorCenterXPx = colSettingsCenterXPx - flankRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!colEffectCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "效果",
                                group = colEffectHoverGroup,
                                anchorCenterXPx = colEffectCenterXPx - flankRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!colFiniteWallCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "有限墙模式",
                                group = colFiniteWallHoverGroup,
                                anchorCenterXPx = colFiniteWallCenterXPx - flankRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!colPosterTintCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "海报聚焦叠色",
                                group = colPosterTintHoverGroup,
                                anchorCenterXPx = colPosterTintCenterXPx - flankRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!colFadeCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "边缘渐隐",
                                group = colFadeHoverGroup,
                                anchorCenterXPx = colFadeCenterXPx - flankRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Isolated thin progress scrubber delegating to the unified [FoliaProgressScrubber].
 */
@Composable
internal fun CapsuleMiniProgressBar(
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    FoliaProgressScrubber(
        telemetryFlow = telemetryFlow,
        onSeekTo = { SpatialPlayerRepository.seekTo(it) },
        modifier = modifier,
        compact = true,
        dragAccentColor = accentColor,
    )
}

/**
 * Explore/Collection bottom Now-Playing capsule delegating to the unified [FoliaNowPlayingCapsule]
 * shared across Poster Wall, Lyrics Stage, and Companion Floating Lyrics.
 */
@Composable
internal fun FloatingNowPlayingCapsule(
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackCoverUrl: String?,
    accentHex: Long,
    isPlaying: Boolean,
    isLiked: Boolean,
    isMuted: Boolean,
    appVolume: Float,
    playbackOrderMode: PlaybackOrderMode,
    queueCount: Int,
    queueOpen: Boolean,
    playlistPickerOpen: Boolean,
    activeLyricSnippet: String?,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    onTogglePlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlaylistPicker: () -> Unit,
    onOpenArtistHotSongs: () -> Unit,
    onToggleMute: () -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onToggleQueuePopover: () -> Unit,
    onLocatePlaying: () -> Unit = {},
    onEnterCompanion: () -> Unit,
    onEnterPlayerStage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FoliaNowPlayingCapsule(
        trackTitle = trackTitle,
        trackArtist = trackArtist,
        trackCoverUrl = trackCoverUrl,
        accentHex = accentHex,
        isPlaying = isPlaying,
        isLiked = isLiked,
        isMuted = isMuted,
        appVolume = appVolume,
        playbackOrderMode = playbackOrderMode,
        telemetryFlow = telemetryFlow,
        onCoverClick = onEnterPlayerStage,
        onTogglePlayPause = onTogglePlayPause,
        onPrevTrack = onPrevTrack,
        onNextTrack = onNextTrack,
        onToggleLike = onToggleLike,
        onToggleMute = onToggleMute,
        onVolumeChange = { SpatialPlayerRepository.setAppVolume(it) },
        onCyclePlaybackOrder = onCyclePlaybackOrder,
        modifier = modifier,
        capsuleModifier = Modifier.width(838.dp),
        trackAlbum = trackAlbum,
        activeLyricSnippet = activeLyricSnippet,
        showLiveLyricRow = true,
        emptySubtitle = "轻触封面进入歌词页 · 拖拽自由漫游",
        compactProgress = true,
        thumbSize = 44.dp,
        horizontalSpacing = 9.dp,
        showSectionDivider = true,
        showPopovers = !queueOpen && !playlistPickerOpen,
        onInfoClick = onEnterPlayerStage,
        onArtistClick = onOpenArtistHotSongs,
        onSeekTo = { SpatialPlayerRepository.seekTo(it) },
        playlistPickerOpen = playlistPickerOpen,
        onTogglePlaylistPicker = onTogglePlaylistPicker,
        queueCount = queueCount,
        queueOpen = queueOpen,
        onToggleQueuePopover = onToggleQueuePopover,
        onLocatePlaying = onLocatePlaying,
        companionActive = false,
        onCompanionAction = onEnterCompanion,
    )
}
