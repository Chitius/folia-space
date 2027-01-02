package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.FloatingLyricsGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.FolderPlusGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.HeartGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.InwardCrosshairGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlayPauseGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.QueueListGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SkipGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.flow.StateFlow

private val CapsuleThumbShape = RoundedCornerShape(12.dp)

/**
 * Isolated thin interactive progress scrubber consuming high-frequency [telemetryFlow]
 * so 20 Hz playback ticks only recompose this bar instead of the enclosing capsule or wall.
 * Applies [FoliaTabularNumeralStyle] (`tnum`) to timestamps so playback clocks never jitter.
 */
@Composable
internal fun FoliaProgressScrubber(
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    dragAccentColor: Color = GlassCyanDot,
) {
    val telemetry by telemetryFlow.collectAsState()
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)
    val dur = telemetry.durationMs.coerceAtLeast(1000L)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val liveFraction = (telemetry.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
    val shownFraction = dragFraction ?: liveFraction
    val shownPosMs = dragFraction?.let { (it * dur).toLong() } ?: telemetry.positionMs

    val touchHeight = if (compact) 12.dp else 14.dp
    val trackHeight = if (compact) 3.dp else 3.5.dp
    val horizontalGap = if (compact) 6.dp else 8.dp
    val baseTimeStyle = if (compact) {
        PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp)
    } else {
        PicoTheme.typography.bodyTiny
    }
    val timeStyle = baseTimeStyle.merge(FoliaTabularNumeralStyle)
    val activeFillColor = if (dragFraction != null) {
        dragAccentColor
    } else {
        GlassInkPrimary.copy(alpha = if (compact) 0.82f else 0.86f)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatMediaDurationMs(shownPosMs),
            style = timeStyle,
            color = GlassInkSecondary,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(touchHeight)
                .pointerInput(dur) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestOnSeekTo((f * dur).toLong())
                    }
                }
                .pointerInput(dur) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            dragFraction = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            dragFraction?.let { f ->
                                latestOnSeekTo((f * dur).toLong())
                            }
                            dragFraction = null
                        },
                        onDragCancel = {
                            dragFraction = null
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(GlassDivider),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = shownFraction)
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(activeFillColor),
            )
        }
        Text(
            text = formatMediaDurationMs(dur),
            style = timeStyle,
            color = GlassInkSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Unified Liquid Glass bottom Now-Playing capsule supporting all three Folia Space surfaces:
 * - **Home / Collection Wall**: wide capsule with artist hot-songs link, Scheme A live lyric row,
 *   custom playlist picker button, queue counter, locate-playing button, and floating-lyrics launch.
 * - **Lyrics Stage**: focused stage capsule with full-height progress scrubber and floating-lyrics launch.
 * - **Companion Floating Lyrics**: adaptive-width capsule with Scheme A live lyric row, queue popover,
 *   and active floating-lyrics toggle returning to Lyrics Stage.
 *
 * Uses [SpatialVolumeSpeakerButton] + unclipped sibling [SpatialHoverVolumePopover] (white fill &
 * white knob in Dark mode) and compositor-native [SpatialDwellTooltipPill]s outside the capsule clip.
 */
@Composable
internal fun FoliaNowPlayingCapsule(
    trackTitle: String,
    trackArtist: String,
    trackCoverUrl: String?,
    accentHex: Long,
    isPlaying: Boolean,
    isLiked: Boolean,
    isMuted: Boolean,
    appVolume: Float,
    playbackOrderMode: PlaybackOrderMode,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    onCoverClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    modifier: Modifier = Modifier,
    capsuleModifier: Modifier = Modifier,
    trackAlbum: String = "",
    activeLyricSnippet: String? = null,
    showLiveLyricRow: Boolean = false,
    emptySubtitle: String = "轻触封面进入歌词页",
    compactProgress: Boolean = showLiveLyricRow,
    thumbSize: Dp = 42.dp,
    contentPadding: PaddingValues = PaddingValues(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
    horizontalSpacing: Dp = 10.dp,
    showSectionDivider: Boolean = false,
    showPopovers: Boolean = true,
    onInfoClick: () -> Unit = onCoverClick,
    onArtistClick: (() -> Unit)? = null,
    onSeekTo: (Long) -> Unit = { SpatialPlayerRepository.seekTo(it) },
    playlistPickerOpen: Boolean = false,
    onTogglePlaylistPicker: (() -> Unit)? = null,
    queueCount: Int = 0,
    queueOpen: Boolean = false,
    onToggleQueuePopover: (() -> Unit)? = null,
    onLocatePlaying: (() -> Unit)? = null,
    companionActive: Boolean = false,
    companionTooltip: String = if (companionActive) "返回歌词页" else "悬浮歌词",
    onCompanionAction: (() -> Unit)? = null,
    trailingExtraAction: (@Composable RowScope.() -> Unit)? = null,
) {
    val accentColor = Color(accentHex)
    val orderAnchor = rememberSpatialDwellAnchor()
    val volumeAnchor = rememberSpatialVolumePopoverAnchor()
    val locateAnchor = rememberSpatialDwellAnchor()
    val companionAnchor = rememberSpatialDwellAnchor()
    var boxRootLeftPx by remember { mutableFloatStateOf(0f) }

    val skipGlyphSize = if (compactProgress && thumbSize < 44.dp) 12.dp else if (compactProgress) 13.dp else 14.dp
    val playGlyphSize = if (compactProgress && thumbSize < 44.dp) 14.dp else 15.dp
    val heartGlyphSize = if (compactProgress && thumbSize < 44.dp) 13.dp else 14.dp
    val queueGlyphSize = if (thumbSize >= 44.dp) 14.dp else 13.dp
    val queueHorizontalPad = if (thumbSize >= 44.dp) 10.dp else 9.dp
    val queueTextGap = if (thumbSize >= 44.dp) 5.dp else 4.dp
    val scrubberDragAccent = if (compactProgress) accentColor.copy(alpha = 0.94f) else GlassCyanDot

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            boxRootLeftPx = coords.positionInRoot().x
        },
    ) {
        Row(
            modifier = capsuleModifier
                .liquidGlassBubble(shape = CircleShape)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpatialCoverImage(
                url = trackCoverUrl,
                accentColorHex = accentHex,
                contentDescription = trackTitle,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .size(thumbSize)
                    .clip(CapsuleThumbShape)
                    .border(0.5.dp, GlassCardBorder, CapsuleThumbShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onCoverClick),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (showLiveLyricRow) 1.dp else 2.dp),
            ) {
                when {
                    onArtistClick != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = trackTitle,
                                style = PicoTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clickable(onClick = onInfoClick),
                            )
                            if (trackArtist.isNotBlank()) {
                                Text(
                                    text = "$trackArtist ↗",
                                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                                    color = GlassInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = if (showLiveLyricRow) 210.dp else 132.dp)
                                        .clip(CircleShape)
                                        .spatialHoverEffect()
                                        .clickable(onClick = onArtistClick)
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    showLiveLyricRow -> {
                        Row(
                            modifier = Modifier.clickable(onClick = onInfoClick),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = trackTitle,
                                style = PicoTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (trackArtist.isNotBlank()) {
                                Text(
                                    text = trackArtist,
                                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                                    color = GlassInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onInfoClick),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = trackTitle,
                                style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (trackArtist.isNotBlank()) {
                                Text(
                                    text = trackArtist,
                                    style = PicoTheme.typography.bodyTiny,
                                    color = GlassInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (showLiveLyricRow) {
                    val subtitleSize = if (thumbSize >= 44.dp) 10.5.sp else 10.sp
                    if (!activeLyricSnippet.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onInfoClick),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(GlassCyanDot),
                            )
                            Text(
                                text = activeLyricSnippet,
                                style = PicoTheme.typography.bodyTiny.copy(
                                    fontSize = subtitleSize,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = GlassLyricLiveInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = trackAlbum.ifBlank { emptySubtitle },
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = subtitleSize),
                            color = GlassInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onInfoClick),
                        )
                    }
                }

                FoliaProgressScrubber(
                    telemetryFlow = telemetryFlow,
                    onSeekTo = onSeekTo,
                    compact = compactProgress,
                    dragAccentColor = scrubberDragAccent,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpatialHoverBackingBox(
                    onClick = onPrevTrack,
                    modifier = Modifier.size(34.dp),
                ) {
                    SkipGlyph(forward = false, tint = GlassInkPrimary, size = skipGlyphSize)
                }

                SpatialPlayPauseCircleButton(
                    onClick = onTogglePlayPause,
                    size = 38.dp,
                ) {
                    PlayPauseGlyph(
                        isPlaying = isPlaying,
                        tint = GlassPlayButtonIcon,
                        size = playGlyphSize,
                    )
                }

                SpatialHoverBackingBox(
                    onClick = onNextTrack,
                    modifier = Modifier.size(34.dp),
                ) {
                    SkipGlyph(forward = true, tint = GlassInkPrimary, size = skipGlyphSize)
                }
            }

            SpatialHoverBackingBox(
                onClick = onToggleLike,
                active = isLiked,
                activeFill = GlassLikeInk.copy(alpha = 0.18f),
                modifier = Modifier.size(34.dp),
            ) {
                HeartGlyph(
                    filled = isLiked,
                    tint = if (isLiked) GlassLikeInk else GlassInkPrimary,
                    size = heartGlyphSize,
                )
            }

            if (onTogglePlaylistPicker != null) {
                SpatialHoverBackingBox(
                    onClick = onTogglePlaylistPicker,
                    active = playlistPickerOpen,
                    activeFill = GlassCyanFill,
                    modifier = Modifier.size(34.dp),
                ) {
                    FolderPlusGlyph(
                        tint = if (playlistPickerOpen) GlassCyanInk else GlassInkPrimary,
                        size = 14.dp,
                    )
                }
            }

            SpatialVolumeSpeakerButton(
                volume = appVolume,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onVolumeChange = onVolumeChange,
                popoverAnchor = volumeAnchor,
            )

            if (showSectionDivider) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(GlassDivider),
                )
            }

            SpatialHoverBackingBox(
                onClick = onCyclePlaybackOrder,
                hoverGroup = orderAnchor.triggerBehavior(),
                modifier = Modifier
                    .size(34.dp)
                    .then(orderAnchor.trackPositionModifier()),
            ) {
                PlaybackOrderGlyph(
                    mode = playbackOrderMode,
                    tint = GlassInkPrimary,
                    size = 14.dp,
                )
            }

            if (onToggleQueuePopover != null) {
                SpatialHoverBackingRow(
                    onClick = onToggleQueuePopover,
                    active = queueOpen,
                    activeFill = GlassChipActiveFill,
                    contentPadding = PaddingValues(horizontal = queueHorizontalPad),
                    horizontalArrangement = Arrangement.spacedBy(queueTextGap),
                    modifier = Modifier.height(34.dp),
                ) {
                    QueueListGlyph(tint = GlassInkPrimary, size = queueGlyphSize)
                    Text(
                        text = "$queueCount",
                        style = PicoTheme.typography.labelSmall.copy(fontSize = 11.5.sp)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkSecondary,
                        maxLines = 1,
                    )
                }
            }

            if (onLocatePlaying != null) {
                SpatialHoverBackingBox(
                    onClick = onLocatePlaying,
                    hoverGroup = locateAnchor.triggerBehavior(),
                    modifier = Modifier
                        .size(34.dp)
                        .then(locateAnchor.trackPositionModifier()),
                ) {
                    InwardCrosshairGlyph(tint = GlassInkPrimary, size = 14.dp)
                }
            }

            if (onCompanionAction != null) {
                SpatialHoverBackingBox(
                    onClick = onCompanionAction,
                    active = companionActive,
                    activeFill = GlassCyanFill,
                    hoverGroup = companionAnchor.triggerBehavior(),
                    modifier = Modifier
                        .size(34.dp)
                        .then(companionAnchor.trackPositionModifier()),
                ) {
                    FloatingLyricsGlyph(
                        tint = if (companionActive) GlassCyanInk else GlassNavInk,
                        size = 15.dp,
                    )
                }
            }

            if (trailingExtraAction != null) {
                trailingExtraAction()
            }
        }

        if (showPopovers && orderAnchor.isMeasured) {
            SpatialDwellTooltipPill(
                label = playbackOrderMode.displayName,
                group = orderAnchor.group,
                anchorCenterXPx = orderAnchor.relativeCenterXPx(boxRootLeftPx),
            )
        }
        if (showPopovers && onLocatePlaying != null && locateAnchor.isMeasured) {
            SpatialDwellTooltipPill(
                label = "定位当前曲",
                group = locateAnchor.group,
                anchorCenterXPx = locateAnchor.relativeCenterXPx(boxRootLeftPx),
            )
        }
        if (showPopovers && onCompanionAction != null && companionAnchor.isMeasured) {
            SpatialDwellTooltipPill(
                label = companionTooltip,
                group = companionAnchor.group,
                anchorCenterXPx = companionAnchor.relativeCenterXPx(boxRootLeftPx),
            )
        }
        if (showPopovers && volumeAnchor.isMeasured) {
            SpatialHoverVolumePopover(
                volume = appVolume,
                isMuted = isMuted,
                anchorState = volumeAnchor,
                hostRootLeftPx = boxRootLeftPx,
                onVolumeChange = onVolumeChange,
            )
        }
    }
}
