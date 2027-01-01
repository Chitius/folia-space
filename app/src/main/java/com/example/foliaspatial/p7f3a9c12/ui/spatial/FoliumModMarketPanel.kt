package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.FoliumCompatibilityLevel
import com.example.foliaspatial.p7f3a9c12.model.FoliumMarketFilter
import com.example.foliaspatial.p7f3a9c12.model.FoliumMarketModItem
import com.example.foliaspatial.p7f3a9c12.model.FoliumModManifest
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

@Composable
internal fun SettingsFoliumMarketTab(state: PlayerUiState) {
    val chrome = LocalFoliaChromePalette.current
    val market = state.foliumMarketState
    val installedById = remember(state.installedVisualMods) {
        state.installedVisualMods.associateBy { it.id.lowercase() }
    }

    val compatibleCount = remember(market.items) {
        market.items.count { it.compatibility.level != FoliumCompatibilityLevel.INCOMPATIBLE }
    }
    val incompatibleCount = remember(market.items) {
        market.items.count { it.compatibility.level == FoliumCompatibilityLevel.INCOMPATIBLE }
    }

    val filteredItems = remember(market.items, market.filter, market.searchQuery) {
        val q = market.searchQuery.trim().lowercase()
        market.items.filter { item ->
            val passFilter = when (market.filter) {
                FoliumMarketFilter.COMPATIBLE ->
                    item.compatibility.level != FoliumCompatibilityLevel.INCOMPATIBLE
                FoliumMarketFilter.VISUALIZER ->
                    item.compatibility.level != FoliumCompatibilityLevel.INCOMPATIBLE &&
                        item.category == "visualizer"
                FoliumMarketFilter.BACKGROUND ->
                    item.compatibility.level != FoliumCompatibilityLevel.INCOMPATIBLE &&
                        item.category == "background"
                FoliumMarketFilter.ALL -> true
            }
            if (!passFilter) return@filter false
            if (q.isEmpty()) return@filter true
            item.name.lowercase().contains(q) ||
                item.id.lowercase().contains(q) ||
                item.author.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
        }
    }

    // 1. Search & refresh bar
    PanelGroupCard(useModalTokens = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(chrome.modalSubtleFill, CircleShape)
                    .border(0.6.dp, chrome.modalSectionBorder, CircleShape)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchMagnifierGlyph(tint = GlassInkSecondary, size = 13.dp)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (market.searchQuery.isEmpty()) {
                        Text(
                            text = "搜索模组名、ID 或作者…",
                            style = PicoTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = GlassInkSecondary.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = market.searchQuery,
                        onValueChange = { SpatialPlayerRepository.setFoliumMarketSearchQuery(it) },
                        singleLine = true,
                        textStyle = PicoTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            color = GlassInkPrimary,
                        ),
                        cursorBrush = SolidColor(GlassCyanInk),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            PanelTonalPill(
                label = if (market.isLoading) "加载中…" else "刷新市场",
                selected = false,
                onClick = {
                    if (!market.isLoading) {
                        SpatialPlayerRepository.refreshFoliumMarketCatalog(forceNetwork = true)
                    }
                },
                useModalTokens = true,
                height = 30.dp,
            )
        }

        // Filter chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FoliumMarketFilter.entries.forEach { f ->
                PanelTonalPill(
                    label = f.displayName,
                    selected = market.filter == f,
                    onClick = { SpatialPlayerRepository.setFoliumMarketFilter(f) },
                    useModalTokens = true,
                    height = 26.dp,
                )
            }
        }

        // Summary / status line
        val summaryText = when {
            market.isLoading && market.items.isEmpty() -> "正在连接官方社区市场 folium-compound…"
            market.items.isNotEmpty() ->
                "官方社区市场 · 共 ${market.items.size} 个 · 兼容 $compatibleCount · 不兼容 $incompatibleCount"
            else -> "官方社区市场 folium-compound（纯前端模组自动校验 SHA-256）"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = summaryText,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (filteredItems.size != market.items.size && market.items.isNotEmpty()) {
                Text(
                    text = "显示 ${filteredItems.size} 项",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                    color = GlassCyanInk,
                )
            }
        }

        if (!market.errorMessage.isNullOrBlank()) {
            Text(
                text = "拉取失败：${market.errorMessage}",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                color = GlassErrorInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    // 2. Mod list
    if (market.items.isEmpty() && !market.isLoading) {
        PanelGroupCard(useModalTokens = true) {
            Text(
                text = if (market.errorMessage.isNullOrBlank()) {
                    "暂无市场数据，点击「刷新市场」获取官方社区模组清单。"
                } else {
                    "无法加载社区模组清单，请检查头显网络连接后重试。"
                },
                style = PicoTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = GlassInkSecondary,
            )
        }
        return
    }

    if (filteredItems.isEmpty() && market.items.isNotEmpty()) {
        PanelGroupCard(useModalTokens = true) {
            Text(
                text = "当前筛选下没有匹配的模组，请尝试切换分类或清空搜索词。",
                style = PicoTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = GlassInkSecondary,
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        filteredItems.take(60).forEach { item ->
            FoliumMarketModCard(
                item = item,
                installed = installedById[item.id.lowercase()],
                isInstalling = market.installingIds.contains(item.id),
            )
        }
        if (filteredItems.size > 60) {
            Text(
                text = "仅显示前 60 项，请输入关键词缩小范围（共 ${filteredItems.size} 项匹配）。",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun FoliumMarketModCard(
    item: FoliumMarketModItem,
    installed: FoliumModManifest?,
    isInstalling: Boolean,
) {
    val chrome = LocalFoliaChromePalette.current
    val cardShape = RoundedCornerShape(14.dp)
    val accentHex = when (item.compatibility.level) {
        FoliumCompatibilityLevel.COMPATIBLE -> 0xFF38BDF8L
        FoliumCompatibilityLevel.EXPERIMENTAL -> 0xFFF59E0BL
        FoliumCompatibilityLevel.INCOMPATIBLE -> 0xFF64748BL
    }
    val hasUpdate = installed != null && installed.version != item.version &&
        item.compatibility.level != FoliumCompatibilityLevel.INCOMPATIBLE

    val originLabel = when (item.origin) {
        "official" -> "官方认证"
        "community" -> "社区认证"
        "beta" -> "先行测试"
        else -> "社区"
    }
    val originBg = when (item.origin) {
        "official" -> Color(0x2838BDF8)
        "beta" -> Color(0x28F59E0B)
        else -> chrome.modalSubtleFill
    }
    val originInk = when (item.origin) {
        "official" -> GlassCyanInk
        "beta" -> if (chrome.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
        else -> GlassInkSecondary
    }

    val compatLabel = when (item.compatibility.level) {
        FoliumCompatibilityLevel.COMPATIBLE -> "可安装"
        FoliumCompatibilityLevel.EXPERIMENTAL -> "实验性"
        FoliumCompatibilityLevel.INCOMPATIBLE -> "不兼容"
    }
    val compatBg = when (item.compatibility.level) {
        FoliumCompatibilityLevel.COMPATIBLE -> Color(0x2222C55E)
        FoliumCompatibilityLevel.EXPERIMENTAL -> Color(0x28F59E0B)
        FoliumCompatibilityLevel.INCOMPATIBLE -> chrome.modalRoseFill
    }
    val compatInk = when (item.compatibility.level) {
        FoliumCompatibilityLevel.COMPATIBLE -> if (chrome.isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
        FoliumCompatibilityLevel.EXPERIMENTAL -> if (chrome.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
        FoliumCompatibilityLevel.INCOMPATIBLE -> GlassErrorInk
    }

    val sizeLabel = if (item.downloadSizeBytes > 0L) {
        val kb = item.downloadSizeBytes / 1024f
        if (kb >= 1024f) "%.1f MB".format(kb / 1024f) else "${kb.toInt().coerceAtLeast(1)} KB"
    } else {
        ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(chrome.modalSectionFill, cardShape)
            .border(0.65.dp, chrome.modalSectionBorder, cardShape)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 16:9 preview thumbnail
        SpatialCoverImage(
            url = item.previewUrl,
            accentColorHex = accentHex,
            contentDescription = item.name,
            cornerRadius = 9.dp,
            modifier = Modifier
                .width(104.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(0.5.dp, chrome.modalSectionBorder, RoundedCornerShape(9.dp)),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.name,
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (item.compatibility.level == FoliumCompatibilityLevel.INCOMPATIBLE) {
                        GlassInkSecondary
                    } else {
                        GlassInkPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "v${item.version}",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                )
                MarketMiniBadge(text = originLabel, bg = originBg, ink = originInk)
                if (item.foliaSpace?.picoOptimized == true) {
                    MarketMiniBadge(
                        text = "PICO",
                        bg = Color(0x3038BDF8),
                        ink = GlassCyanInk,
                    )
                }
                MarketMiniBadge(text = compatLabel, bg = compatBg, ink = compatInk)
            }

            if (item.description.isNotBlank()) {
                Text(
                    text = item.description.replace('\n', ' '),
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                    color = GlassInkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Explicit reason or runtime error line
            when {
                installed != null && !installed.errorMessage.isNullOrBlank() -> {
                    Text(
                        text = "运行异常：${installed.errorMessage}",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                        color = GlassErrorInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                item.compatibility.level == FoliumCompatibilityLevel.INCOMPATIBLE -> {
                    Text(
                        text = "原因：${item.compatibility.reason}",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                        color = GlassErrorInk.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                item.compatibility.level == FoliumCompatibilityLevel.EXPERIMENTAL -> {
                    Text(
                        text = item.compatibility.reason,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                        color = compatInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                else -> {
                    val metaLine = buildList {
                        add(item.author)
                        if (item.category.isNotBlank()) add(item.category)
                        item.foliaSpace?.spatialMode?.let { add(it.shortBadge) }
                        if (sizeLabel.isNotEmpty()) add(sizeLabel)
                    }.joinToString(" · ")
                    Text(
                        text = metaLine,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                        color = GlassInkSecondary.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Right action column
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            when {
                item.compatibility.level == FoliumCompatibilityLevel.INCOMPATIBLE -> {
                    Box(
                        modifier = Modifier
                            .height(27.dp)
                            .clip(CircleShape)
                            .background(chrome.modalSubtleFill, CircleShape)
                            .border(0.6.dp, chrome.modalSectionBorder, CircleShape)
                            .spatialHoverEffect()
                            .clickable { SpatialPlayerRepository.installFoliumMarketMod(item) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "不兼容",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                            color = GlassInkSecondary,
                        )
                    }
                }
                isInstalling -> {
                    Box(
                        modifier = Modifier
                            .height(27.dp)
                            .clip(CircleShape)
                            .background(chrome.modalSubtleFill, CircleShape)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "安装中…",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                            color = GlassCyanInk,
                        )
                    }
                }
                installed == null || hasUpdate -> {
                    PanelTonalPill(
                        label = if (hasUpdate) "更新" else "安装",
                        selected = true,
                        onClick = { SpatialPlayerRepository.installFoliumMarketMod(item) },
                        useModalTokens = true,
                        height = 27.dp,
                    )
                }
                else -> {
                    MarketMiniBadge(
                        text = "已安装",
                        bg = Color(0x2222C55E),
                        ink = if (chrome.isDark) Color(0xFF86EFAC) else Color(0xFF15803D),
                    )
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .clip(CircleShape)
                            .background(chrome.modalRoseFill, CircleShape)
                            .spatialHoverEffect()
                            .clickable { SpatialPlayerRepository.uninstallVisualMod(installed.id) }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "卸载",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = GlassErrorInk,
                        )
                    }
                }
            }
            if (sizeLabel.isNotEmpty() && installed == null && !isInstalling &&
                item.compatibility.level != FoliumCompatibilityLevel.INCOMPATIBLE
            ) {
                Text(
                    text = sizeLabel,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.sp),
                    color = GlassInkSecondary.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun MarketMiniBadge(
    text: String,
    bg: Color,
    ink: Color,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg, CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
        )
    }
}
