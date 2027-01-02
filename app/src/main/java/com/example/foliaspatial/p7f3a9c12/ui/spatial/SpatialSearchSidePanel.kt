package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchDockSide
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchKind
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchPanelState
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.components.AddSourcePlusGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.CloseCrossGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.DirectionalChevronGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SimpleChevronRightGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

private val SearchPanelShape = RoundedCornerShape(22.dp)
private val SearchRowShape = RoundedCornerShape(12.dp)
private val SearchBadgeShape = RoundedCornerShape(4.dp)

/**
 * Self-contained, persistent Spatial Search Side Panel floating beside the Bravais poster wall.
 *
 * Design invariants:
 * - Lives alongside the poster wall (dockable Right or Left) without clobbering wall `exploreTiles`.
 * - NEVER auto-closes on outside clicks, wall panning, track playback, or category switches;
 *   closes ONLY when the user explicitly clicks its manual close `✕` button.
 * - Combines PICO OS 6 Liquid Glass framing with crisp editorial typography (`■ 01 单曲 / 02 专辑 / 03 歌单`),
 *   subtle Suprematist geometric backdrop cues, tabular track indices (`Inter + tnum`), clickable artist
 *   links (opening the Artist Poster View), and one-tap enqueue / pagination.
 */
@Composable
internal fun SpatialSearchSidePanel(
    panelState: SpatialSearchPanelState,
    availableSources: List<MusicSourceType>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSelectSource: (MusicSourceType) -> Unit,
    onSelectKind: (SpatialSearchKind) -> Unit,
    onPlayTrack: (TrackItem) -> Unit,
    onEnqueueTrack: (TrackItem) -> Unit,
    onOpenArtist: (String, MusicSourceType) -> Unit,
    onOpenCollection: (PlaylistTile) -> Unit,
    onLoadMore: () -> Unit,
    onToggleDockSide: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val isDark = chrome.isDark
    val inkPrimary = GlassInkPrimary
    val inkSecondary = GlassInkSecondary
    val dividerColor = GlassDivider
    val accentColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)

    // Subtle Suprematist backdrop angle shifts gently by active kind & source index
    val sourceIdx = availableSources.indexOf(panelState.activeSource).coerceAtLeast(0)
    val kindIdx = panelState.activeKind.ordinal
    val targetAngle = -22f + kindIdx * 16f + (sourceIdx % 5) * 7f
    val geoAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(durationMillis = 480),
        label = "searchGeoAngle",
    )

    val busyTransition = rememberInfiniteTransition(label = "searchBusyPulse")
    val busyAlpha by busyTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "searchBusyAlpha",
    )

    val kinds = remember(panelState.activeSource) {
        when (panelState.activeSource) {
            MusicSourceType.LOCAL_DEVICE,
            MusicSourceType.DEMO_SHOWCASE,
            MusicSourceType.PC_FOLIA_STAGE,
            MusicSourceType.NAVIDROME_SUBSONIC,
            MusicSourceType.FN_MUSIC -> listOf(SpatialSearchKind.SONG, SpatialSearchKind.ALBUM)
            else -> listOf(SpatialSearchKind.SONG, SpatialSearchKind.ALBUM, SpatialSearchKind.PLAYLIST)
        }
    }
    val effectiveKind = if (panelState.activeKind in kinds) panelState.activeKind else SpatialSearchKind.SONG

    val activeCount = when (effectiveKind) {
        SpatialSearchKind.SONG -> panelState.songs.size
        SpatialSearchKind.ALBUM -> panelState.albums.size
        SpatialSearchKind.PLAYLIST -> panelState.playlists.size
    }

    var isInputFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .width(420.dp)
            .fillMaxHeight()
            .liquidGlassBubble(shape = SearchPanelShape, denser = true)
            .clip(SearchPanelShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (!change.isConsumed) change.consume()
                        }
                    }
                }
            }
            .drawBehind {
                // Subtle Suprematist geometric backdrop: diagonal hairline + soft anchor disk + small square
                val lineColor = if (isDark) Color.White.copy(alpha = 0.055f) else Color.Black.copy(alpha = 0.055f)
                val fillDisk = if (isDark) Color.White.copy(alpha = 0.032f) else Color.Black.copy(alpha = 0.030f)
                val accentMark = accentColor.copy(alpha = if (isDark) 0.09f else 0.08f)

                rotate(degrees = geoAngle, pivot = Offset(size.width * 0.78f, size.height * 0.24f)) {
                    drawLine(
                        color = lineColor,
                        start = Offset(-size.width * 0.2f, size.height * 0.24f),
                        end = Offset(size.width * 1.25f, size.height * 0.24f),
                        strokeWidth = 1.2f,
                    )
                    drawRect(
                        color = accentMark,
                        topLeft = Offset(size.width * 0.74f, size.height * 0.16f),
                        size = Size(54.dp.toPx(), 10.dp.toPx()),
                    )
                }
                drawCircle(
                    color = fillDisk,
                    radius = 74.dp.toPx(),
                    center = Offset(
                        x = if (kindIdx == 1) size.width * 0.88f else size.width * 0.08f,
                        y = size.height * (0.76f - kindIdx * 0.08f),
                    ),
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Editorial Search Header: [■] input underline + Dock Flip + Manual Close [✕]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Editorial search input with solid square mark and crisp bottom hairline
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(
                                    color = if (panelState.isSearching) {
                                        accentColor.copy(alpha = busyAlpha)
                                    } else {
                                        inkPrimary
                                    },
                                ),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (panelState.query.isEmpty()) {
                                Text(
                                    text = "搜索${panelState.activeSource.shortLabel}歌曲、歌手或专辑…",
                                    style = PicoTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                    color = inkSecondary.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = panelState.query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = PicoTheme.typography.bodyMedium.copy(
                                    color = inkPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                cursorBrush = SolidColor(accentColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isInputFocused = it.isFocused },
                            )
                        }
                        if (panelState.query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(GlassChipFill, CircleShape)
                                    .spatialHoverEffect()
                                    .clickable { onQueryChange("") },
                                contentAlignment = Alignment.Center,
                            ) {
                                CloseCrossGlyph(tint = inkSecondary, size = 9.dp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isInputFocused) GlassCyanFill else GlassChipFill)
                                .spatialHoverEffect()
                                .clickable(onClick = onSubmit),
                            contentAlignment = Alignment.Center,
                        ) {
                            SearchMagnifierGlyph(
                                tint = if (isInputFocused) GlassCyanInk else inkPrimary,
                                size = 13.dp,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(if (isInputFocused) accentColor else inkPrimary.copy(alpha = 0.45f)),
                    )
                }

                // Dock left / right flip button (so panel stays comfortably beside wall or effects drawer)
                val pointLeft = panelState.dockSide == SpatialSearchDockSide.RIGHT
                SpatialDwellTooltipAnchor(
                    label = if (pointLeft) "停靠到左侧" else "停靠到右侧",
                    showTooltip = true,
                ) { triggerMod ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(GlassChipFill)
                            .border(1.dp, GlassChipBorder, RoundedCornerShape(8.dp))
                            .then(triggerMod)
                            .spatialHoverEffect()
                            .clickable(onClick = onToggleDockSide),
                        contentAlignment = Alignment.Center,
                    ) {
                        DirectionalChevronGlyph(
                            pointLeft = pointLeft,
                            tint = inkSecondary,
                            size = 12.dp,
                        )
                    }
                }

                // Dedicated sharp-framed manual close button (ONLY way to dismiss Search Panel)
                SpatialDwellTooltipAnchor(
                    label = "关闭搜索面板",
                    showTooltip = true,
                ) { triggerMod ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(GlassChipFill)
                            .border(1.dp, inkPrimary.copy(alpha = 0.36f), RoundedCornerShape(8.dp))
                            .then(triggerMod)
                            .spatialHoverEffect()
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseCrossGlyph(tint = inkPrimary, size = 12.dp)
                    }
                }
            }

            // 2. Source Switcher Strip (with sliding editorial underline)
            if (availableSources.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    availableSources.forEach { src ->
                        val selected = src == panelState.activeSource
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .spatialHoverEffect()
                                .clickable { onSelectSource(src) }
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = src.shortLabel,
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) inkPrimary else inkSecondary,
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 24.dp else 0.dp)
                                    .height(2.dp)
                                    .background(if (selected) inkPrimary else Color.Transparent),
                            )
                        }
                    }
                }
            }

            // 3. Numbered Editorial Kind Tabs: [■ 01 单曲]  [02 专辑]  [03 歌单] + Count Meta
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    kinds.forEach { kind ->
                        val selected = kind == effectiveKind
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .spatialHoverEffect()
                                .clickable { onSelectKind(kind) }
                                .padding(horizontal = 3.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(inkPrimary),
                                )
                            }
                            Text(
                                text = kind.indexLabel,
                                style = PicoTheme.typography.bodyTiny
                                    .copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    .merge(FoliaTabularNumeralStyle),
                                color = if (selected) inkPrimary.copy(alpha = 0.78f) else inkSecondary.copy(alpha = 0.55f),
                            )
                            Text(
                                text = kind.displayLabel,
                                style = PicoTheme.typography.titleSmall.copy(
                                    fontSize = if (selected) 18.sp else 16.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                ),
                                color = if (selected) inkPrimary else inkSecondary.copy(alpha = 0.62f),
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (panelState.submittedQuery.isNotBlank() && !panelState.isSearching) {
                    val totalHint = panelState.totalCount?.takeIf { it >= activeCount && effectiveKind == SpatialSearchKind.SONG }
                    val countText = if (totalHint != null) {
                        "${panelState.activeSource.shortLabel} · 共 $totalHint 条"
                    } else {
                        "${panelState.activeSource.shortLabel} · $activeCount 条"
                    }
                    Text(
                        text = countText,
                        style = PicoTheme.typography.bodyTiny
                            .copy(fontSize = 10.5.sp)
                            .merge(FoliaTabularNumeralStyle),
                        color = inkSecondary,
                        maxLines = 1,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(dividerColor),
            )

            // 4. Body: Loading / Error / Idle Recent Chips / Numbered Results List
            when {
                panelState.isSearching && activeCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(accentColor.copy(alpha = busyAlpha)),
                            )
                            Text(
                                text = "正在检索 ${panelState.activeSource.shortLabel}「${panelState.submittedQuery.ifBlank { panelState.query }}」…",
                                style = PicoTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        }
                    }
                }

                !panelState.errorMessage.isNullOrBlank() && activeCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = panelState.errorMessage,
                                style = PicoTheme.typography.bodySmall,
                                color = GlassErrorInk,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GlassChipFill)
                                    .border(1.dp, GlassChipBorder, RoundedCornerShape(8.dp))
                                    .spatialHoverEffect()
                                    .clickable(onClick = onSubmit)
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "重试搜索",
                                    style = PicoTheme.typography.labelSmall,
                                    color = inkPrimary,
                                )
                            }
                        }
                    }
                }

                panelState.submittedQuery.isBlank() && activeCount == 0 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (panelState.recentQueries.isNotEmpty()) "最近搜索" else "快捷探索",
                            style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = inkSecondary,
                        )
                        val chips = panelState.recentQueries.ifEmpty {
                            listOf("星街すいせい", "宇多田光 First Love", "王菲 红豆", "YOASOBI")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            chips.take(8).forEachIndexed { idx, term ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SearchRowShape)
                                        .background(GlassCardFill)
                                        .border(1.dp, GlassCardBorder, SearchRowShape)
                                        .spatialHoverEffect()
                                        .clickable {
                                            onQueryChange(term)
                                            onSubmit()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "%02d".format(idx + 1),
                                        style = PicoTheme.typography.bodyTiny
                                            .copy(fontSize = 10.5.sp)
                                            .merge(FoliaTabularNumeralStyle),
                                        color = inkSecondary.copy(alpha = 0.65f),
                                    )
                                    Text(
                                        text = term,
                                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SimpleChevronRightGlyph(tint = inkSecondary, size = 12.dp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "面板独立悬浮于唱片墙旁，切换页面或播放歌曲时保持开启，点击右上角 ✕ 手动关闭。",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp, lineHeight = 15.sp),
                            color = inkSecondary.copy(alpha = 0.7f),
                        )
                    }
                }

                activeCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "在 ${panelState.activeSource.shortLabel} 未找到「${panelState.submittedQuery}」相关的${effectiveKind.displayLabel}",
                            style = PicoTheme.typography.bodySmall,
                            color = inkSecondary,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        when (effectiveKind) {
                            SpatialSearchKind.SONG -> {
                                itemsIndexed(
                                    items = panelState.songs,
                                    key = { idx, t -> "sp_song_${idx}_${t.id}" },
                                ) { idx, track ->
                                    val isCurrent = track.id == currentTrackId
                                    SearchPanelSongRow(
                                        index = idx + 1,
                                        track = track,
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && isPlaying,
                                        onPlay = { onPlayTrack(track) },
                                        onEnqueue = { onEnqueueTrack(track) },
                                        onOpenArtist = {
                                            val primaryArtist = track.artist.trim()
                                            if (primaryArtist.isNotBlank() && primaryArtist != "未知艺人") {
                                                onOpenArtist(primaryArtist, track.sourceType)
                                            }
                                        },
                                    )
                                }
                            }

                            SpatialSearchKind.ALBUM -> {
                                itemsIndexed(
                                    items = panelState.albums,
                                    key = { idx, a -> "sp_alb_${idx}_${a.id}" },
                                ) { idx, album ->
                                    SearchPanelCollectionRow(
                                        index = idx + 1,
                                        tile = album,
                                        kindBadge = "专辑",
                                        onOpen = { onOpenCollection(album) },
                                    )
                                }
                            }

                            SpatialSearchKind.PLAYLIST -> {
                                itemsIndexed(
                                    items = panelState.playlists,
                                    key = { idx, p -> "sp_pl_${idx}_${p.id}" },
                                ) { idx, pl ->
                                    SearchPanelCollectionRow(
                                        index = idx + 1,
                                        tile = pl,
                                        kindBadge = "歌单",
                                        onOpen = { onOpenCollection(pl) },
                                    )
                                }
                            }
                        }

                        if (effectiveKind == SpatialSearchKind.SONG && (panelState.hasMore || panelState.isLoadingMore)) {
                            item(key = "sp_load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(SearchBadgeShape)
                                            .background(GlassChipFill)
                                            .border(1.dp, inkPrimary.copy(alpha = 0.42f), SearchBadgeShape)
                                            .spatialHoverEffect()
                                            .clickable(enabled = !panelState.isLoadingMore, onClick = onLoadMore)
                                            .padding(horizontal = 18.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(if (panelState.isLoadingMore) accentColor else inkPrimary),
                                        )
                                        Text(
                                            text = if (panelState.isLoadingMore) "加载中…" else "加载更多",
                                            style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = inkPrimary,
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
}

@Composable
private fun SearchPanelSongRow(
    index: Int,
    track: TrackItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
    onOpenArtist: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SearchRowShape)
            .background(if (isCurrent) GlassCyanFill else Color.Transparent, SearchRowShape)
            .spatialHoverEffect()
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "%02d".format(index),
            style = PicoTheme.typography.bodyTiny
                .copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                )
                .merge(FoliaTabularNumeralStyle),
            color = if (isCurrent) GlassCyanInk else GlassInkSecondary.copy(alpha = 0.65f),
            modifier = Modifier.width(20.dp),
        )
        SpatialCoverImage(
            url = track.coverUrl,
            accentColorHex = track.paletteHint.accentHex,
            contentDescription = track.title,
            cornerRadius = 7.dp,
            modifier = Modifier.size(40.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = if (isPlaying) "♪ ${track.title}" else track.title,
                style = PicoTheme.typography.labelSmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (isCurrent) GlassCyanInk else GlassInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = track.artist.ifBlank { "未知艺人" },
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenArtist),
                )
                if (track.album.isNotBlank()) {
                    Text(
                        text = "/ ${track.album}",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
        Text(
            text = formatTrackTime(track.durationMs),
            style = PicoTheme.typography.bodyTiny
                .copy(fontSize = 10.5.sp)
                .merge(FoliaTabularNumeralStyle),
            color = GlassInkSecondary.copy(alpha = 0.78f),
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(GlassChipFill, CircleShape)
                .spatialHoverEffect()
                .clickable(onClick = onEnqueue),
            contentAlignment = Alignment.Center,
        ) {
            AddSourcePlusGlyph(tint = GlassInkPrimary, size = 11.dp)
        }
    }
}

@Composable
private fun SearchPanelCollectionRow(
    index: Int,
    tile: PlaylistTile,
    kindBadge: String,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SearchRowShape)
            .spatialHoverEffect()
            .clickable(onClick = onOpen)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "%02d".format(index),
            style = PicoTheme.typography.bodyTiny
                .copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                .merge(FoliaTabularNumeralStyle),
            color = GlassInkSecondary.copy(alpha = 0.65f),
            modifier = Modifier.width(20.dp),
        )
        SpatialCoverImage(
            url = tile.coverUrl,
            accentColorHex = tile.accentColorHex,
            contentDescription = tile.title,
            cornerRadius = 8.dp,
            modifier = Modifier.size(44.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = tile.title,
                style = PicoTheme.typography.labelSmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = GlassInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildString {
                append(kindBadge)
                if (tile.trackCount > 0) append(" · ${tile.trackCount} 首")
                if (tile.subtitle.isNotBlank()) append(" · ${tile.subtitle}")
            }
            Text(
                text = meta,
                style = PicoTheme.typography.bodyTiny
                    .copy(fontSize = 10.5.sp)
                    .merge(FoliaTabularNumeralStyle),
                color = GlassInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SimpleChevronRightGlyph(tint = GlassInkSecondary, size = 12.dp)
    }
}
