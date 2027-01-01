package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.CustomUserPlaylist
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.FolderPlusGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.launch

private val QueuePopoverShape = RoundedCornerShape(18.dp)

/**
 * Floating liquid-glass queue popover aligned above the bottom capsule,
 * featuring live in-queue search filtering, locate-current, artist hot songs, and save-to-playlist.
 */
@Composable
internal fun PlaybackQueuePopover(
    queueTracks: List<TrackItem>,
    currentTrackId: String?,
    playbackOrderMode: PlaybackOrderMode,
    onCycleOrder: () -> Unit,
    onPlayTrack: (TrackItem) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDismiss: () -> Unit,
    onPlayNextTrack: (TrackItem) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onOpenArtistHotSongs: (() -> Unit)? = { SpatialPlayerRepository.openArtistHotSongs() },
    onAddToCustomPlaylist: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var queueFilterQuery by remember { mutableStateOf("") }
    var filterFocused by remember { mutableStateOf(false) }

    val trimmedFilter = queueFilterQuery.trim()
    val filteredTracks = remember(queueTracks, trimmedFilter) {
        if (trimmedFilter.isEmpty()) {
            queueTracks
        } else {
            queueTracks.filter { track ->
                track.title.contains(trimmedFilter, ignoreCase = true) ||
                    track.artist.contains(trimmedFilter, ignoreCase = true) ||
                    track.album.contains(trimmedFilter, ignoreCase = true)
            }
        }
    }
    val activeIdx = remember(queueTracks, currentTrackId) {
        queueTracks.indexOfFirst { it.id == currentTrackId }
    }

    LaunchedEffect(currentTrackId, queueTracks.size) {
        if (queueFilterQuery.isBlank() && activeIdx >= 0) {
            runCatching { listState.scrollToItem((activeIdx - 1).coerceAtLeast(0)) }
        }
    }

    Column(
        modifier = Modifier
            .width(464.dp)
            .heightIn(min = 176.dp, max = 408.dp)
            .liquidGlassBubble(shape = QueuePopoverShape, cornerRadiusDp = 18.dp, denser = true)
            .xrConsumePanelBackgroundTap()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (trimmedFilter.isEmpty()) {
                    "播放队列 · ${queueTracks.size} 首"
                } else {
                    "播放队列 · ${filteredTracks.size}/${queueTracks.size}"
                },
                style = PicoTheme.typography.labelLarge
                    .copy(fontWeight = FontWeight.SemiBold)
                    .merge(FoliaTabularNumeralStyle),
                color = GlassInkPrimary,
                maxLines = 1,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenArtistHotSongs != null && currentTrackId != null) {
                    Text(
                        text = "歌手热歌",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassAmberInk,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GlassAmberFill)
                            .border(0.75.dp, GlassAmberBorder, CircleShape)
                            .spatialHoverEffect()
                            .clickable(onClick = onOpenArtistHotSongs)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (onAddToCustomPlaylist != null && currentTrackId != null) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GlassCyanFill)
                            .border(0.75.dp, GlassCyanBorder, CircleShape)
                            .spatialHoverEffect()
                            .clickable(onClick = onAddToCustomPlaylist)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FolderPlusGlyph(tint = GlassCyanInk, size = 11.dp)
                        Text(
                            text = "存入歌单",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = GlassCyanInk,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GlassChipFill)
                        .border(0.75.dp, GlassChipBorder, CircleShape)
                        .clickable(onClick = onCycleOrder)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaybackOrderGlyph(mode = playbackOrderMode, tint = GlassInkPrimary, size = 12.dp)
                    Text(
                        text = playbackOrderMode.shortLabel,
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkPrimary,
                    )
                }
                if (queueTracks.isNotEmpty()) {
                    Text(
                        text = "清空",
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFFDC2626),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x1EDC2626))
                            .border(0.75.dp, Color(0x52DC2626), CircleShape)
                            .clickable(onClick = onClearQueue)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "收起",
                    style = PicoTheme.typography.labelSmall,
                    color = GlassInkSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                )
            }
        }

        // Compact 30.dp live in-queue search filter bar + "定位当前" action
        if (queueTracks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(if (filterFocused) GlassChipActiveFill else GlassInputBg)
                    .border(
                        width = 1.dp,
                        color = if (filterFocused) GlassCyanBorder else GlassChipBorder,
                        shape = CircleShape,
                    )
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchMagnifierGlyph(
                    tint = if (filterFocused) GlassCyanInk else GlassInkSecondary,
                    size = 12.5.dp,
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (queueFilterQuery.isEmpty()) {
                        Text(
                            text = "过滤队列歌曲 / 歌手…",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = queueFilterQuery,
                        onValueChange = { queueFilterQuery = it },
                        singleLine = true,
                        textStyle = PicoTheme.typography.bodyTiny.copy(
                            color = GlassInkPrimary,
                            fontSize = 11.5.sp,
                        ),
                        cursorBrush = SolidColor(GlassCyanInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { filterFocused = it.isFocused },
                    )
                }
                if (queueFilterQuery.isNotEmpty()) {
                    Text(
                        text = "✕",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { queueFilterQuery = "" }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                } else if (activeIdx >= 0) {
                    Text(
                        text = "定位当前",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassCyanInk,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    runCatching { listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0)) }
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
        }

        if (queueTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "队列为空，点击歌单中的「+ 加入播放队列」开始编排",
                    style = PicoTheme.typography.bodySmall,
                    color = GlassInkSecondary,
                )
            }
        } else if (filteredTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "队列中无匹配「$trimmedFilter」· 点击清除过滤",
                    style = PicoTheme.typography.bodySmall,
                    color = GlassAmberInk,
                    modifier = Modifier.clickable { queueFilterQuery = "" },
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(filteredTracks, key = { "${it.sourceType}_${it.id}" }) { track ->
                    val isCurrent = track.id == currentTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) GlassChipActiveFill else GlassCardFill)
                            .border(
                                0.75.dp,
                                if (isCurrent) GlassAmberBorder else GlassCardBorder,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onPlayTrack(track) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpatialCoverImage(
                            url = track.coverUrl,
                            accentColorHex = track.paletteHint.accentHex,
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = if (isCurrent) "♪ ${track.title}" else track.title,
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) GlassAmberInk else GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${track.artist} · ${track.providerLabel}",
                                style = PicoTheme.typography.bodyTiny,
                                color = GlassInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!isCurrent) {
                            Text(
                                text = "下一首",
                                style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                                color = GlassCyanInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(GlassCyanFill)
                                    .border(0.6.dp, GlassCyanBorder, CircleShape)
                                    .clickable { onPlayNextTrack(track) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "✕",
                            style = PicoTheme.typography.bodyTiny,
                            color = GlassInkSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onRemoveTrack(track.id) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom Cross-Source Playlists Picker & Creator Popover (`自建歌单`).
 */
@Composable
internal fun CustomPlaylistPickerPopover(
    customPlaylists: List<CustomUserPlaylist>,
    currentTrack: TrackItem?,
    onCreatePlaylist: (String, TrackItem?) -> Unit,
    onAddTrackToPlaylist: (String, TrackItem) -> Unit,
    onOpenPlaylistTile: (CustomUserPlaylist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var inputFocused by remember { mutableStateOf(false) }
    var emptyNameWarning by remember { mutableStateOf(false) }
    val popoverShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .width(436.dp)
            .heightIn(min = 172.dp, max = 392.dp)
            .liquidGlassBubble(shape = popoverShape, cornerRadiusDp = 20.dp, denser = true)
            .xrConsumePanelBackgroundTap()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header: title + current track subtitle + ✕ close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FolderPlusGlyph(tint = GlassCyanInk, size = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "加入自建跨源歌单",
                    style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassInkPrimary,
                    maxLines = 1,
                )
                Text(
                    text = currentTrack?.let { "当前曲目：${it.title} · ${it.artist}" }
                        ?: "创建或管理 QQ / 酷狗 / 本地跨源混编歌单",
                    style = PicoTheme.typography.bodyTiny,
                    color = GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(GlassChipFill)
                    .border(0.8.dp, GlassChipBorder, CircleShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✕",
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassInkSecondary,
                )
            }
        }

        // Create new custom playlist row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(if (inputFocused) GlassChipActiveFill else GlassInputBg)
                    .border(
                        width = 1.dp,
                        color = if (inputFocused) GlassCyanBorder else GlassChipBorder,
                        shape = CircleShape,
                    )
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (newName.isEmpty()) {
                        Text(
                            text = "输入新歌单名…",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.5.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = newName,
                        onValueChange = {
                            newName = it
                            if (emptyNameWarning && it.isNotBlank()) emptyNameWarning = false
                        },
                        singleLine = true,
                        textStyle = PicoTheme.typography.bodySmall.copy(
                            color = GlassInkPrimary,
                            fontSize = 12.sp,
                        ),
                        cursorBrush = SolidColor(GlassCyanInk),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val trimmed = newName.trim()
                                if (trimmed.isEmpty()) {
                                    emptyNameWarning = true
                                } else {
                                    emptyNameWarning = false
                                    onCreatePlaylist(trimmed, currentTrack)
                                    newName = ""
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { inputFocused = it.isFocused },
                    )
                }
                if (newName.isNotEmpty()) {
                    Text(
                        text = "✕",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                        color = GlassInkSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { newName = "" }
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(GlassCyanFill)
                    .border(1.dp, GlassCyanBorder, CircleShape)
                    .spatialHoverEffect()
                    .clickable {
                        val trimmed = newName.trim()
                        if (trimmed.isEmpty()) {
                            emptyNameWarning = true
                        } else {
                            emptyNameWarning = false
                            onCreatePlaylist(trimmed, currentTrack)
                            newName = ""
                        }
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (currentTrack != null) "+ 新建并加入" else "+ 新建歌单",
                    style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                    maxLines = 1,
                )
            }
        }
        if (emptyNameWarning) {
            Text(
                text = "请先输入新歌单名称",
                style = PicoTheme.typography.bodyTiny.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = GlassAmberInk,
                modifier = Modifier.padding(start = 6.dp),
            )
        }

        // Existing custom playlists list
        if (customPlaylists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "暂无自建歌单，输入名称即可将跨音源心头好混编入同一张歌单",
                    style = PicoTheme.typography.bodyTiny,
                    color = GlassInkSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(customPlaylists, key = { it.id }) { pl ->
                    val containsCurrent = currentTrack != null && pl.tracks.any { it.id == currentTrack.id }
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (containsCurrent) GlassAmberFill else GlassCardFill)
                            .border(
                                width = 0.8.dp,
                                color = if (containsCurrent) GlassAmberBorder else GlassCardBorder,
                                shape = rowShape,
                            )
                            .spatialHoverEffect()
                            .clickable {
                                if (currentTrack != null && !containsCurrent) {
                                    onAddTrackToPlaylist(pl.id, currentTrack)
                                } else {
                                    onOpenPlaylistTile(pl)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpatialCoverImage(
                            url = pl.tracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
                            accentColorHex = pl.accentColorHex,
                            cornerRadius = 7.dp,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = "★ ${pl.name}",
                                style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${pl.tracks.size} 首跨源曲目",
                                style = PicoTheme.typography.bodyTiny.merge(FoliaTabularNumeralStyle),
                                color = GlassInkSecondary,
                                maxLines = 1,
                            )
                        }
                        if (currentTrack != null) {
                            if (containsCurrent) {
                                Text(
                                    text = "✓ 已包含",
                                    style = PicoTheme.typography.bodyTiny.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassAmberInk,
                                )
                            } else {
                                Text(
                                    text = "+ 加入",
                                    style = PicoTheme.typography.bodyTiny.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassCyanInk,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(GlassCyanFill)
                                        .border(0.6.dp, GlassCyanBorder, CircleShape)
                                        .clickable { onAddTrackToPlaylist(pl.id, currentTrack) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = "展开 ↗",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = GlassInkPrimary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassChipFill)
                                .border(0.6.dp, GlassChipBorder, CircleShape)
                                .clickable { onOpenPlaylistTile(pl) }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                        Text(
                            text = "✕",
                            style = PicoTheme.typography.bodyTiny,
                            color = GlassInkSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onDeletePlaylist(pl.id) }
                                .padding(horizontal = 5.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
