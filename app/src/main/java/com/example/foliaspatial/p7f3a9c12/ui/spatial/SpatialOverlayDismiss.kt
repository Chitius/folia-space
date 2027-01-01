package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

/**
 * XR-tolerant click-outside dismissal catcher with generous `28.dp` hand-pinch drift budget.
 * Never paints a dark scrim or hardware material (avoids PICO OS 6 PXR-HWUI flicker).
 * Designed for root ancestor containers on PICO OS 6 (where `SpatialHitPathBuilder.buildFullPath`
 * walks ancestors of drawn `SpaceRenderNode`s rather than empty sibling `Box`es):
 * runs on bottom-up `PointerEventPass.Main`, so taps handled by any interactive child or absorbed
 * by a floating panel's [xrConsumePanelBackgroundTap] arrive already consumed and never dismiss.
 */
internal fun Modifier.xrOutsideDismissTap(
    enabled: Boolean = true,
    onDismiss: () -> Unit,
): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    this.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        val maxDriftPx = 28.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.isConsumed) return@awaitEachGesture
            val downId = down.id
            val startPos = down.position
            var drifted = false
            var upCleanly = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == downId } ?: break
                if ((change.position - startPos).getDistance() > maxDriftPx) {
                    drifted = true
                }
                if (!change.pressed) {
                    if (!drifted && !change.isConsumed && change.changedToUp()) {
                        change.consume()
                        upCleanly = true
                    }
                    break
                }
                if (change.isConsumed) {
                    drifted = true
                }
            }
            if (upCleanly) {
                focusManager.clearFocus(force = true)
                latestOnDismiss()
            }
        }
    }
}

/**
 * Absorbs bare taps on a floating panel/modal's non-interactive background or padding so they
 * never fall through to an outside-dismiss catcher behind or wrapping the panel, without stealing
 * clicks or drags from child buttons, sliders, switches, text fields, or scrollable lists.
 */
internal fun Modifier.xrConsumePanelBackgroundTap(): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val downId = down.id
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == downId } ?: break
            if (!change.pressed) {
                if (!change.isConsumed) {
                    change.consume()
                }
                break
            }
        }
    }
}

/**
 * Top-down `PointerEventPass.Initial` bounding-rect modal outside-dismiss shield for XR hosts.
 * When [enabled] is true and [panelBoundsInRoot] provides the active modal's root bounds,
 * any tap outside the inflated modal bounds (`+10.dp` XR tolerance) is immediately stolen and
 * consumed before underlying buttons/tiles/chrome can handle it, invoking [onDismiss] upon a
 * clean release within the `28.dp` hand-pinch drift budget.
 */
internal fun Modifier.xrModalBoundsOutsideShield(
    panelBoundsInRoot: () -> Rect?,
    enabled: Boolean,
    onDismiss: () -> Unit,
): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val latestBoundsProvider by rememberUpdatedState(panelBoundsInRoot)
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    var hostPosInRoot by remember { mutableStateOf(Offset.Zero) }

    this
        .onGloballyPositioned { coords ->
            hostPosInRoot = coords.positionInRoot()
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            val maxDriftPx = 28.dp.toPx()
            val hitPadPx = 10.dp.toPx()
            awaitPointerEventScope {
                while (true) {
                    val first = awaitPointerEvent(PointerEventPass.Initial)
                    val down = first.changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                    val rawBounds = latestBoundsProvider() ?: continue
                    val localBounds = rawBounds
                        .translate(-hostPosInRoot.x, -hostPosInRoot.y)
                        .inflate(hitPadPx)
                    if (localBounds.contains(down.position)) continue
                    val downId = down.id
                    val startPos = down.position
                    down.consume()
                    var drifted = false
                    var releasedCleanly = false
                    while (true) {
                        val nextEv = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = nextEv.changes.firstOrNull { it.id == downId } ?: break
                        ch.consume()
                        val dist = (ch.position - startPos).getDistance()
                        if (dist > maxDriftPx) drifted = true
                        if (!ch.pressed) {
                            releasedCleanly = !drifted
                            break
                        }
                    }
                    if (releasedCleanly) {
                        focusManager.clearFocus(force = true)
                        latestOnDismiss()
                    }
                }
            }
        }
}
