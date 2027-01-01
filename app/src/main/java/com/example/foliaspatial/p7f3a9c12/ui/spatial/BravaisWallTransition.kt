package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-JVM Desktop `folia-major` Bravais wall transition specifications:
 * - Enter/Exit Collection & Category Switch: 2-phase `rotateY` flip (`150ms` out + `210ms` in,
 *   midpoint swap at `90°`, staggered `18ms/cell` capped at `420ms`).
 * - Music Source Switch: diagonal `Lift Wave` (`outDelay = 340 - stagger` bottom-right first,
 *   `280ms` lift-up & scale `0.88` fade-out, `inDelay = 620 + stagger` top-left first,
 *   `420ms` drop-in with slight spring overshoot `1.04`).
 */
internal const val FLIP_OUT_MS = 150f
internal const val FLIP_IN_MS = 210f
internal const val FLIP_TOTAL_MS = FLIP_OUT_MS + FLIP_IN_MS // 360ms
internal const val FLIP_STAGGER_MS_PER_CELL = 18f
internal const val FLIP_MAX_DELAY_MS = 420f
internal const val FLIP_MAX_TOTAL_MS = FLIP_MAX_DELAY_MS + FLIP_TOTAL_MS // 780ms
internal const val FLIP_EDGE_CUTOFF_DEG = 88.5f

internal const val WALL_WAVE_STAGGER_MS_PER_CELL = 30f
internal const val WALL_WAVE_MAX_DELAY_MS = 340f
internal const val WALL_WAVE_OUT_MS = 280f
internal const val WALL_WAVE_IN_MS = 420f
internal const val WALL_WAVE_EXIT_TOTAL_MS = WALL_WAVE_MAX_DELAY_MS + WALL_WAVE_OUT_MS // 620ms
internal const val WALL_WAVE_TOTAL_MS = WALL_WAVE_EXIT_TOTAL_MS + WALL_WAVE_MAX_DELAY_MS + WALL_WAVE_IN_MS // 1380ms
internal const val WALL_WAVE_LIFT_DP = 48f
internal const val WALL_WAVE_MIN_SCALE = 0.88f

internal const val STAGE_RETURN_LIFT_DP = 90f
internal const val STAGE_RETURN_IN_MS = WALL_WAVE_IN_MS // 420ms
internal const val STAGE_RETURN_MAX_DELAY_MS = WALL_WAVE_MAX_DELAY_MS // 340ms
internal const val STAGE_RETURN_TOTAL_MS = STAGE_RETURN_MAX_DELAY_MS + STAGE_RETURN_IN_MS // 760ms

internal const val COLD_LAUNCH_LIFT_DP = WALL_WAVE_LIFT_DP // 48dp (exact source-switch lift)
internal const val COLD_LAUNCH_IN_MS = WALL_WAVE_IN_MS // 420ms
internal const val COLD_LAUNCH_MAX_DELAY_MS = WALL_WAVE_MAX_DELAY_MS // 340ms
internal const val COLD_LAUNCH_TOTAL_MS = COLD_LAUNCH_MAX_DELAY_MS + COLD_LAUNCH_IN_MS // 760ms

internal enum class BravaisWallTransitionKind {
    NONE,
    FLIP_ENTER_COLLECTION,
    FLIP_EXIT_COLLECTION,
    FLIP_CATEGORY,
    LIFT_WAVE_SOURCE,
    STAGE_RETURN_LIFT_IN,
    COLD_LAUNCH_LIFT_IN,
}

internal data class BravaisTileTransitionEval(
    val visible: Boolean,
    val isIncoming: Boolean,
    val angleYDeg: Float = 0f,
    val scale: Float = 1f,
    val offsetYPx: Float = 0f,
    val alpha: Float = 1f,
    val edgeShadeAlpha: Float = 0f,
)

/**
 * Zero-copy reference snapshot of the outgoing Bravais wall state captured right before
 * switching into/out of a collection, category, or music source.
 */
@Stable
internal class BravaisWallTransitionSnapshot(
    val items: List<BravaisIceSkateItem>,
    val fastTable: BravaisFastTileTable,
    val pan: Offset,
    val isCollectionMode: Boolean,
    val seamWidthDp: Float,
    val tiltDeg: Float,
    val finiteWallPlan: FiniteWallPlan?,
    val tileScale: Float,
    val isDaylight: Boolean,
)

@Stable
internal class BravaisWallTransitionController {
    val isActiveState: MutableState<Boolean> = mutableStateOf(false)
    val elapsedMsState: MutableFloatState = mutableFloatStateOf(0f)

    @Volatile
    var kind: BravaisWallTransitionKind = BravaisWallTransitionKind.NONE

    @Volatile
    var snapshot: BravaisWallTransitionSnapshot? = null

    @Volatile
    var originScreenPx: Offset = Offset.Zero

    @Volatile
    var radialFlip: Boolean = true

    fun begin(
        kind: BravaisWallTransitionKind,
        snapshot: BravaisWallTransitionSnapshot? = null,
        originScreenPx: Offset = Offset.Zero,
        radialFlip: Boolean = true,
    ) {
        this.kind = kind
        this.snapshot = snapshot
        this.originScreenPx = originScreenPx
        this.radialFlip = radialFlip
        elapsedMsState.floatValue = 0f
        isActiveState.value = true
    }

    fun beginColdLaunchHold() {
        begin(
            kind = BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN,
            snapshot = null,
            originScreenPx = Offset.Zero,
            radialFlip = false,
        )
    }

    fun launchColdLaunchWave() {
        begin(
            kind = BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN,
            snapshot = null,
            originScreenPx = Offset.Zero,
            radialFlip = false,
        )
    }

    fun finish() {
        isActiveState.value = false
        elapsedMsState.floatValue = 0f
        kind = BravaisWallTransitionKind.NONE
        snapshot = null
    }
}

private fun cubicBezierCoord(t: Float, p1: Float, p2: Float): Float {
    val u = 1f - t
    return 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t
}

private fun cubicBezierDeriv(t: Float, p1: Float, p2: Float): Float {
    val u = 1f - t
    return 3f * u * u * p1 + 6f * u * t * (p2 - p1) + 3f * t * t * (1f - p2)
}

/**
 * Pure-JVM CSS `cubic-bezier(x1, y1, x2, y2)` evaluator supporting overshoot (`y2 > 1f`).
 */
internal fun solveCubicBezierY(x: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val target = x.coerceIn(0f, 1f)
    if (target <= 0f) return 0f
    if (target >= 1f) return 1f
    var t = target
    for (i in 0 until 6) {
        val cx = cubicBezierCoord(t, x1, x2) - target
        val dx = cubicBezierDeriv(t, x1, x2)
        if (abs(cx) < 1e-5f || abs(dx) < 1e-6f) break
        t = (t - cx / dx).coerceIn(0f, 1f)
    }
    return cubicBezierCoord(t, y1, y2)
}

internal fun easeFlipOut(t: Float): Float = solveCubicBezierY(t, 0.55f, 0f, 0.9f, 0.45f)
internal fun easeFlipIn(t: Float): Float = solveCubicBezierY(t, 0.2f, 0.7f, 0.25f, 1f)
internal fun easeLiftOut(t: Float): Float = solveCubicBezierY(t, 0.4f, 0f, 1f, 1f)
internal fun easeLiftIn(t: Float): Float = solveCubicBezierY(t, 0.2f, 0.9f, 0.3f, 1.04f)

/**
 * Evaluates a single tile's 2-phase `rotateY` flip state matching upstream `flipPlan.ts` & `BravaisTile.tsx`:
 * - Outgoing face (`isIncoming = false`): `0° -> ±90°` over `150ms`
 * - Midpoint swap at `90°` (culled beyond `±88.5°`)
 * - Incoming face (`isIncoming = true`): `∓90° -> 0°` over `210ms`
 */
internal fun computeFlipTilePhase(
    elapsedMs: Float,
    tileCenterX: Float,
    tileCenterY: Float,
    originX: Float,
    originY: Float,
    pitchPx: Float,
    radialMode: Boolean,
): BravaisTileTransitionEval {
    val safePitch = max(1f, pitchPx)
    val dist = if (radialMode) {
        hypot(tileCenterX - originX, tileCenterY - originY)
    } else {
        abs(tileCenterX - originX)
    }
    val delayMs = min(FLIP_MAX_DELAY_MS, (dist / safePitch) * FLIP_STAGGER_MS_PER_CELL)
    val dir = if (tileCenterX < originX) -1f else 1f
    val localMs = elapsedMs - delayMs

    return when {
        localMs <= 0f -> BravaisTileTransitionEval(
            visible = true,
            isIncoming = false,
            angleYDeg = 0f,
            edgeShadeAlpha = 0f,
        )
        localMs < FLIP_OUT_MS -> {
            val u = (localMs / FLIP_OUT_MS).coerceIn(0f, 1f)
            val eased = easeFlipOut(u)
            val deg = 90f * dir * eased
            if (abs(deg) > FLIP_EDGE_CUTOFF_DEG) {
                BravaisTileTransitionEval(visible = false, isIncoming = false, angleYDeg = deg)
            } else {
                BravaisTileTransitionEval(
                    visible = true,
                    isIncoming = false,
                    angleYDeg = deg,
                    edgeShadeAlpha = (eased * 0.22f).coerceIn(0f, 0.22f),
                )
            }
        }
        localMs < FLIP_TOTAL_MS -> {
            val u = ((localMs - FLIP_OUT_MS) / FLIP_IN_MS).coerceIn(0f, 1f)
            val eased = easeFlipIn(u)
            val deg = -90f * dir * (1f - eased)
            if (abs(deg) > FLIP_EDGE_CUTOFF_DEG) {
                BravaisTileTransitionEval(visible = false, isIncoming = true, angleYDeg = deg)
            } else {
                BravaisTileTransitionEval(
                    visible = true,
                    isIncoming = true,
                    angleYDeg = deg,
                    edgeShadeAlpha = ((1f - eased) * 0.22f).coerceIn(0f, 0.22f),
                )
            }
        }
        else -> BravaisTileTransitionEval(
            visible = true,
            isIncoming = true,
            angleYDeg = 0f,
            edgeShadeAlpha = 0f,
        )
    }
}

/**
 * Evaluates a single tile's diagonal `Lift Wave` state matching upstream `bravaisWallWave.ts`:
 * - Exit sweeps **bottom-right -> top-left** (`outDelay = 340 - stagger`)
 * - All exiting tiles finish by `620ms`
 * - Enter sweeps **top-left -> bottom-right** (`inDelay = 620 + stagger`) with subtle `1.04` overshoot
 */
internal fun computeLiftWaveTilePhase(
    elapsedMs: Float,
    tileLeftPx: Float,
    tileTopPx: Float,
    viewportLeftPx: Float,
    viewportTopPx: Float,
    pitchPx: Float,
    liftPx: Float,
): BravaisTileTransitionEval {
    val safePitch = max(1f, pitchPx)
    val steps = max(0f, tileLeftPx - viewportLeftPx) + max(0f, tileTopPx - viewportTopPx)
    val staggerMs = min(WALL_WAVE_MAX_DELAY_MS, (steps / safePitch) * WALL_WAVE_STAGGER_MS_PER_CELL)
    val outDelayMs = WALL_WAVE_MAX_DELAY_MS - staggerMs
    val outEndMs = outDelayMs + WALL_WAVE_OUT_MS
    val inDelayMs = WALL_WAVE_EXIT_TOTAL_MS + staggerMs
    val inEndMs = inDelayMs + WALL_WAVE_IN_MS

    return when {
        elapsedMs <= outDelayMs -> BravaisTileTransitionEval(
            visible = true,
            isIncoming = false,
            scale = 1f,
            offsetYPx = 0f,
            alpha = 1f,
        )
        elapsedMs < outEndMs -> {
            val u = ((elapsedMs - outDelayMs) / WALL_WAVE_OUT_MS).coerceIn(0f, 1f)
            val eased = easeLiftOut(u)
            val alpha = (1f - eased).coerceIn(0f, 1f)
            BravaisTileTransitionEval(
                visible = alpha > 0.01f,
                isIncoming = false,
                scale = 1f - (1f - WALL_WAVE_MIN_SCALE) * eased,
                offsetYPx = -liftPx * eased,
                alpha = alpha,
            )
        }
        elapsedMs < inDelayMs -> BravaisTileTransitionEval(
            visible = false,
            isIncoming = true,
            alpha = 0f,
        )
        elapsedMs < inEndMs -> {
            val u = ((elapsedMs - inDelayMs) / WALL_WAVE_IN_MS).coerceIn(0f, 1f)
            val eased = easeLiftIn(u) // slight overshoot up to ~1.04
            val alpha = u.coerceIn(0f, 1f).let { it * (2f - it) } // smooth ease-out fade-in
            BravaisTileTransitionEval(
                visible = alpha > 0.01f,
                isIncoming = true,
                scale = WALL_WAVE_MIN_SCALE + (1f - WALL_WAVE_MIN_SCALE) * eased,
                offsetYPx = -liftPx * (1f - eased),
                alpha = alpha,
            )
        }
        else -> BravaisTileTransitionEval(
            visible = true,
            isIncoming = true,
            scale = 1f,
            offsetYPx = 0f,
            alpha = 1f,
        )
    }
}

/**
 * Evaluates a single tile's enter-only top-left diagonal lift wave when returning from
 * Lyric Stage -> Bravais Wall (matching upstream `bravaisWallWave.ts` / `PosterWall.tsx`):
 * - Every visible tile enters from `translateY(-90.dp * tileScale)`, `scale(0.88)`, `opacity(0)` to settled
 *   over `420ms` using `cubic-bezier(0.2, 0.9, 0.3, 1.04)` (subtle overshoot near `t ~ 300ms`).
 * - Staggered by top-left Manhattan cell distance `min(340ms, (max(0, dx) + max(0, dy)) / pitch * 30ms)`
 *   for a total maximum wave duration of `760ms`. Outgoing pass is skipped.
 */
internal fun computeStageReturnLiftInTilePhase(
    elapsedMs: Float,
    tileLeftPx: Float,
    tileTopPx: Float,
    viewportLeftPx: Float,
    viewportTopPx: Float,
    pitchPx: Float,
    liftPx: Float,
): BravaisTileTransitionEval {
    val safePitch = max(1f, pitchPx)
    val steps = max(0f, tileLeftPx - viewportLeftPx) + max(0f, tileTopPx - viewportTopPx)
    val delayMs = min(STAGE_RETURN_MAX_DELAY_MS, (steps / safePitch) * WALL_WAVE_STAGGER_MS_PER_CELL)
    val localMs = elapsedMs - delayMs

    return when {
        localMs <= 0f -> BravaisTileTransitionEval(
            visible = false,
            isIncoming = true,
            scale = WALL_WAVE_MIN_SCALE,
            offsetYPx = -liftPx,
            alpha = 0f,
        )
        localMs < STAGE_RETURN_IN_MS -> {
            val u = (localMs / STAGE_RETURN_IN_MS).coerceIn(0f, 1f)
            val eased = easeLiftIn(u)
            val alpha = (u * (2f - u)).coerceIn(0f, 1f)
            BravaisTileTransitionEval(
                visible = alpha > 0.01f,
                isIncoming = true,
                scale = WALL_WAVE_MIN_SCALE + (1f - WALL_WAVE_MIN_SCALE) * eased,
                offsetYPx = -liftPx * (1f - eased),
                alpha = alpha,
            )
        }
        else -> BravaisTileTransitionEval(
            visible = true,
            isIncoming = true,
            scale = 1f,
            offsetYPx = 0f,
            alpha = 1f,
        )
    }
}
