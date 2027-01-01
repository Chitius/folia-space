package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-JVM port of upstream `folia-major` `blockTemplates.ts`, `blockReflows.ts`,
 * and `wallReflowMotion.ts`:
 * - Exact 4 × 12 base 12×8 Mondrian templates + 4 reflections (`identity`, `flipX`, `flipY`, `flipX+flipY`) = 16 orientations.
 * - Exact 4 × 12 × 12 `BLOCK_REFLOWS` exact-cover tables (slot expands in-place to `6×6` while the 11 neighbors re-gear with zero gaps/overlaps).
 * - Exact `WALL_REFLOW_SPRING` (`stiffness = 300, damping = 34`, settle `649ms`, pre-sampled zero-overshoot monotonic curve).
 * - Zero-allocation [BravaisBlockReflowController] supporting mid-flight interruption and simultaneous cross-block collapse.
 */
internal const val BRAVAIS_BLOCK_COLS = 12
internal const val BRAVAIS_BLOCK_ROWS = 8
internal const val BRAVAIS_SLOTS_PER_BLOCK = 12
internal const val BRAVAIS_BASE_TEMPLATE_COUNT = 4
internal const val BRAVAIS_REFLECTION_COUNT = 4
internal const val BRAVAIS_ORIENTATION_COUNT = BRAVAIS_BASE_TEMPLATE_COUNT * BRAVAIS_REFLECTION_COUNT // 16
internal const val BRAVAIS_EXPANDED_COLS = 6
internal const val BRAVAIS_EXPANDED_ROWS = 6

internal const val WALL_REFLOW_STIFFNESS = 300f
internal const val WALL_REFLOW_DAMPING = 34f
internal const val BRAVAIS_REFLOW_MS = 649f
internal const val WALL_REFLOW_CONTROLS_DELAY_MS = 140L
internal const val WALL_REFLOW_CONTROLS_DURATION_MS = 240L
internal const val WALL_REFLOW_CONTROLS_RISE_DP = 12f
internal const val WALL_REFLOW_DWELL_MS = 480L
internal const val WALL_REFLOW_HOVER_EXIT_GRACE_MS = 180L
internal const val WALL_REFLOW_EXIT_HYSTERESIS_MS = 240L

// Experimental 6×6 top-left-first magnetic 3D peel-up & reverse collapse constants.
// Hinged near the bottom-right corner (0.92, 0.92) so the bottom-right NEVER shrinks inward
// behind the wall plane while the top-left corner lifts cleanly forward toward the viewer first!
internal const val BRAVAIS_MAGNETIC_LIFT_Z_DP = 22f
internal const val BRAVAIS_MAGNETIC_PEEL_MAX_TILT_DEG = 3.8f
internal const val BRAVAIS_MAGNETIC_COLLAPSE_MAX_TILT_DEG = 3.0f
internal const val BRAVAIS_MAGNETIC_PEEL_DURATION_MS = 450f
internal const val BRAVAIS_MAGNETIC_PEEL_PIVOT_X = 0.92f
internal const val BRAVAIS_MAGNETIC_PEEL_PIVOT_Y = 0.92f

/**
 * Per-frame 3D magnetic peel pose for the single lifted `6×6` focus poster.
 *
 * Android `android.graphics.Camera` conventions:
 * - Negative [rotationXDeg] brings the TOP edge closer toward the viewer.
 * - Positive [rotationYDeg] brings the LEFT edge closer toward the viewer.
 * Hinged near the bottom-right corner ([pivotX] = 0.92, [pivotY] = 0.92), the bottom-right stays
 * rock-steady at its live reflow coordinate (zero inward shrinking!) while the top-left corner
 * peels cleanly forward onto the near stereo plane first, followed smoothly by the rest of the card.
 */
internal data class BravaisMagneticPeelPose(
    val zLiftDp: Float,
    val rotationXDeg: Float,
    val rotationYDeg: Float,
    val peelFactor: Float,
    val shadowFactor: Float,
    val pivotX: Float = BRAVAIS_MAGNETIC_PEEL_PIVOT_X,
    val pivotY: Float = BRAVAIS_MAGNETIC_PEEL_PIVOT_Y,
)

private fun magneticSmoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Deterministic pure-JVM evaluator for the `6×6` top-left corner magnetic 3D lift & reverse collapse.
 * Zero allocations; smooth even on mid-flight interruption via [startLiftRatio].
 */
internal fun computeExpandedMagneticPeelPose(
    elapsedMs: Float,
    isCollapsing: Boolean,
    startLiftRatio: Float = if (isCollapsing) 1f else 0f,
): BravaisMagneticPeelPose {
    val safeElapsed = elapsedMs.coerceAtLeast(0f)
    val startLift = startLiftRatio.coerceIn(0f, 1f)
    val spring = sampleWallReflowCurve(safeElapsed)
    val tPeel = (safeElapsed / BRAVAIS_MAGNETIC_PEEL_DURATION_MS).coerceIn(0f, 1f)

    return if (!isCollapsing) {
        val liftProgress = magneticSmoothstep(0.0f, 0.86f, spring)
        val liftRatio = (startLift + (1f - startLift) * liftProgress).coerceIn(0f, 1f)
        val travelScale = (1f - startLift).coerceIn(0.25f, 1f)
        val peelEnv = if (tPeel <= 0f || tPeel >= 1f) {
            0f
        } else {
            val uAttack = tPeel.toDouble().pow(0.62)
            sin(PI * uAttack).toFloat().coerceIn(0f, 1f) * travelScale
        }
        BravaisMagneticPeelPose(
            zLiftDp = BRAVAIS_MAGNETIC_LIFT_Z_DP * liftRatio,
            rotationXDeg = -BRAVAIS_MAGNETIC_PEEL_MAX_TILT_DEG * peelEnv,
            rotationYDeg = BRAVAIS_MAGNETIC_PEEL_MAX_TILT_DEG * peelEnv,
            peelFactor = peelEnv,
            shadowFactor = liftRatio,
        )
    } else {
        val dropProgress = magneticSmoothstep(0.06f, 0.96f, spring)
        val liftRatio = (startLift * (1f - dropProgress)).coerceIn(0f, 1f)
        val peelEnv = if (tPeel <= 0f || tPeel >= 1f || startLift <= 0.001f) {
            0f
        } else {
            val uRelease = tPeel.toDouble().pow(0.76)
            sin(PI * uRelease).toFloat().coerceIn(0f, 1f) * startLift
        }
        BravaisMagneticPeelPose(
            zLiftDp = BRAVAIS_MAGNETIC_LIFT_Z_DP * liftRatio,
            rotationXDeg = -BRAVAIS_MAGNETIC_COLLAPSE_MAX_TILT_DEG * peelEnv,
            rotationYDeg = BRAVAIS_MAGNETIC_COLLAPSE_MAX_TILT_DEG * peelEnv,
            peelFactor = peelEnv,
            shadowFactor = liftRatio,
        )
    }
}

internal data class BravaisCellSlot(
    val x: Int,
    val y: Int,
    val cols: Int,
    val rows: Int,
)

private fun s(x: Int, y: Int, cols: Int, rows: Int): BravaisCellSlot = BravaisCellSlot(x, y, cols, rows)

/** Verbatim 4 × 12 base templates from upstream `src/components/wall/blockTemplates.ts`. */
internal val BRAVAIS_BASE_TEMPLATES: Array<Array<BravaisCellSlot>> = arrayOf(
    // Variant 0
    arrayOf(
        s(0, 0, 3, 2), s(3, 0, 6, 4), s(9, 0, 3, 2),
        s(0, 2, 3, 2), s(9, 2, 3, 4), s(0, 4, 4, 4),
        s(4, 4, 2, 2), s(6, 4, 3, 2), s(4, 6, 2, 2),
        s(6, 6, 2, 2), s(8, 6, 2, 2), s(10, 6, 2, 2),
    ),
    // Variant 1
    arrayOf(
        s(0, 0, 2, 3), s(2, 0, 2, 3), s(4, 0, 2, 3),
        s(6, 0, 6, 4), s(0, 3, 6, 2), s(6, 4, 2, 4),
        s(8, 4, 2, 4), s(10, 4, 2, 2), s(0, 5, 2, 3),
        s(2, 5, 2, 3), s(4, 5, 2, 3), s(10, 6, 2, 2),
    ),
    // Variant 2
    arrayOf(
        s(0, 0, 6, 4), s(6, 0, 6, 3), s(6, 3, 4, 3),
        s(10, 3, 2, 2), s(0, 4, 4, 2), s(4, 4, 2, 2),
        s(10, 5, 2, 3), s(0, 6, 2, 2), s(2, 6, 2, 2),
        s(4, 6, 2, 2), s(6, 6, 2, 2), s(8, 6, 2, 2),
    ),
    // Variant 3
    arrayOf(
        s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 4, 3),
        s(8, 0, 2, 4), s(10, 0, 2, 4), s(0, 2, 2, 3),
        s(2, 2, 2, 2), s(4, 3, 4, 3), s(2, 4, 2, 2),
        s(8, 4, 4, 4), s(0, 5, 2, 3), s(2, 6, 6, 2),
    ),
)

/**
 * Verbatim `BLOCK_REFLOWS[4][12][12]` from upstream `src/components/wall/blockReflows.ts`.
 * Indexed by `[baseTemplateIdx][expandedSlotIdx][originalSlotIdx]`.
 */
internal val BLOCK_REFLOWS: Array<Array<Array<BravaisCellSlot>>> = arrayOf(
    // Variant 0
    arrayOf(
        // Expand slot 0
        arrayOf(
            s(0, 0, 6, 6), s(6, 0, 4, 4), s(10, 0, 2, 2), s(2, 6, 2, 2),
            s(10, 2, 2, 4), s(0, 6, 2, 2), s(4, 6, 2, 2), s(6, 4, 2, 2),
            s(6, 6, 2, 2), s(8, 6, 2, 2), s(8, 4, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 1
        arrayOf(
            s(0, 0, 3, 2), s(3, 0, 6, 6), s(9, 0, 3, 2), s(0, 2, 3, 2),
            s(9, 2, 3, 2), s(0, 4, 3, 2), s(3, 6, 3, 2), s(6, 6, 2, 2),
            s(0, 6, 3, 2), s(8, 6, 2, 2), s(10, 6, 2, 2), s(9, 4, 3, 2),
        ),
        // Expand slot 2
        arrayOf(
            s(0, 0, 3, 2), s(3, 0, 3, 4), s(6, 0, 6, 6), s(0, 2, 3, 2),
            s(10, 6, 2, 2), s(0, 4, 2, 4), s(4, 4, 2, 2), s(6, 6, 2, 2),
            s(4, 6, 2, 2), s(8, 6, 2, 2), s(2, 6, 2, 2), s(2, 4, 2, 2),
        ),
        // Expand slot 3
        arrayOf(
            s(2, 0, 2, 2), s(4, 0, 6, 2), s(8, 2, 2, 2), s(0, 2, 6, 6),
            s(10, 0, 2, 6), s(0, 0, 2, 2), s(6, 2, 2, 2), s(6, 4, 2, 2),
            s(6, 6, 2, 2), s(8, 6, 2, 2), s(8, 4, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 4
        arrayOf(
            s(0, 0, 3, 2), s(3, 0, 4, 2), s(10, 0, 2, 2), s(0, 2, 2, 3),
            s(6, 2, 6, 6), s(0, 5, 2, 3), s(2, 4, 2, 2), s(4, 4, 2, 2),
            s(4, 6, 2, 2), s(2, 6, 2, 2), s(7, 0, 3, 2), s(2, 2, 4, 2),
        ),
        // Expand slot 5
        arrayOf(
            s(0, 0, 3, 2), s(5, 0, 4, 2), s(9, 0, 3, 2), s(3, 0, 2, 2),
            s(8, 2, 4, 2), s(0, 2, 6, 6), s(6, 2, 2, 2), s(6, 4, 2, 2),
            s(6, 6, 2, 2), s(8, 4, 2, 4), s(10, 6, 2, 2), s(10, 4, 2, 2),
        ),
        // Expand slot 6
        arrayOf(
            s(0, 0, 4, 2), s(4, 0, 3, 2), s(9, 0, 3, 2), s(0, 2, 2, 3),
            s(10, 2, 2, 2), s(0, 5, 2, 3), s(4, 2, 6, 6), s(10, 4, 2, 2),
            s(2, 6, 2, 2), s(10, 6, 2, 2), s(7, 0, 2, 2), s(2, 2, 2, 4),
        ),
        // Expand slot 7
        arrayOf(
            s(0, 0, 4, 2), s(4, 0, 4, 2), s(8, 0, 2, 2), s(0, 2, 2, 3),
            s(10, 0, 2, 2), s(0, 5, 2, 3), s(4, 4, 2, 2), s(6, 2, 6, 6),
            s(4, 6, 2, 2), s(2, 6, 2, 2), s(2, 4, 2, 2), s(2, 2, 4, 2),
        ),
        // Expand slot 8
        arrayOf(
            s(0, 0, 4, 2), s(4, 0, 3, 2), s(9, 0, 3, 2), s(0, 2, 2, 3),
            s(10, 2, 2, 2), s(0, 5, 2, 3), s(2, 2, 2, 4), s(10, 4, 2, 2),
            s(4, 2, 6, 6), s(2, 6, 2, 2), s(10, 6, 2, 2), s(7, 0, 2, 2),
        ),
        // Expand slot 9
        arrayOf(
            s(0, 0, 4, 2), s(4, 0, 4, 2), s(8, 0, 2, 2), s(0, 2, 2, 3),
            s(10, 0, 2, 2), s(0, 5, 2, 3), s(2, 4, 2, 2), s(4, 4, 2, 2),
            s(4, 6, 2, 2), s(6, 2, 6, 6), s(2, 6, 2, 2), s(2, 2, 4, 2),
        ),
        // Expand slot 10
        arrayOf(
            s(0, 0, 4, 2), s(4, 0, 4, 2), s(8, 0, 2, 2), s(0, 2, 2, 3),
            s(10, 0, 2, 2), s(0, 5, 2, 3), s(2, 4, 2, 2), s(4, 4, 2, 2),
            s(4, 6, 2, 2), s(2, 6, 2, 2), s(6, 2, 6, 6), s(2, 2, 4, 2),
        ),
        // Expand slot 11
        arrayOf(
            s(0, 0, 4, 2), s(4, 0, 4, 2), s(8, 0, 2, 2), s(0, 2, 2, 3),
            s(10, 0, 2, 2), s(0, 5, 2, 3), s(2, 4, 2, 2), s(4, 4, 2, 2),
            s(4, 6, 2, 2), s(2, 6, 2, 2), s(2, 2, 4, 2), s(6, 2, 6, 6),
        ),
    ),
    // Variant 1
    arrayOf(
        // Expand slot 0
        arrayOf(
            s(0, 0, 6, 6), s(6, 0, 2, 2), s(6, 2, 2, 2), s(8, 0, 4, 4),
            s(2, 6, 2, 2), s(6, 4, 2, 4), s(8, 4, 2, 2), s(10, 4, 2, 2),
            s(0, 6, 2, 2), s(4, 6, 2, 2), s(8, 6, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 1
        arrayOf(
            s(0, 0, 2, 3), s(2, 0, 6, 6), s(8, 2, 4, 2), s(8, 0, 4, 2),
            s(0, 3, 2, 2), s(6, 6, 2, 2), s(8, 4, 2, 4), s(10, 4, 2, 2),
            s(0, 5, 2, 3), s(2, 6, 2, 2), s(4, 6, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 2
        arrayOf(
            s(0, 0, 2, 3), s(2, 0, 2, 3), s(4, 0, 6, 6), s(10, 0, 2, 4),
            s(0, 3, 4, 2), s(6, 6, 2, 2), s(8, 6, 2, 2), s(10, 4, 2, 2),
            s(0, 5, 2, 3), s(2, 5, 2, 3), s(4, 6, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 3
        arrayOf(
            s(0, 0, 2, 3), s(2, 0, 2, 3), s(4, 0, 2, 4), s(6, 0, 6, 6),
            s(0, 3, 4, 2), s(6, 6, 2, 2), s(8, 6, 2, 2), s(10, 6, 2, 2),
            s(0, 5, 2, 3), s(2, 5, 2, 3), s(4, 6, 2, 2), s(4, 4, 2, 2),
        ),
        // Expand slot 4
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 4, 2), s(8, 0, 4, 4),
            s(0, 2, 6, 6), s(6, 4, 2, 2), s(8, 4, 2, 2), s(10, 4, 2, 2),
            s(6, 6, 2, 2), s(6, 2, 2, 2), s(8, 6, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 5
        arrayOf(
            s(0, 0, 2, 4), s(2, 0, 2, 3), s(4, 0, 4, 2), s(8, 0, 2, 2),
            s(2, 3, 2, 2), s(6, 2, 6, 6), s(4, 4, 2, 2), s(10, 0, 2, 2),
            s(0, 4, 2, 4), s(2, 5, 2, 3), s(4, 6, 2, 2), s(4, 2, 2, 2),
        ),
        // Expand slot 6
        arrayOf(
            s(0, 0, 2, 4), s(2, 0, 2, 3), s(4, 0, 4, 2), s(8, 0, 2, 2),
            s(2, 3, 2, 2), s(4, 4, 2, 2), s(6, 2, 6, 6), s(10, 0, 2, 2),
            s(0, 4, 2, 4), s(2, 5, 2, 3), s(4, 6, 2, 2), s(4, 2, 2, 2),
        ),
        // Expand slot 7
        arrayOf(
            s(0, 0, 2, 4), s(2, 0, 2, 3), s(4, 0, 4, 2), s(8, 0, 2, 2),
            s(2, 3, 2, 2), s(4, 4, 2, 2), s(4, 6, 2, 2), s(6, 2, 6, 6),
            s(0, 4, 2, 4), s(2, 5, 2, 3), s(4, 2, 2, 2), s(10, 0, 2, 2),
        ),
        // Expand slot 8
        arrayOf(
            s(0, 0, 2, 2), s(4, 0, 2, 2), s(6, 0, 2, 3), s(8, 0, 4, 4),
            s(2, 0, 2, 2), s(6, 6, 2, 2), s(8, 4, 2, 2), s(10, 4, 2, 2),
            s(0, 2, 6, 6), s(6, 3, 2, 3), s(8, 6, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 9
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 4, 2), s(8, 0, 4, 4),
            s(0, 2, 2, 2), s(8, 4, 2, 2), s(8, 6, 2, 2), s(10, 4, 2, 2),
            s(0, 6, 2, 2), s(2, 2, 6, 6), s(0, 4, 2, 2), s(10, 6, 2, 2),
        ),
        // Expand slot 10
        arrayOf(
            s(0, 0, 2, 3), s(2, 0, 2, 4), s(4, 0, 4, 2), s(8, 0, 4, 2),
            s(0, 3, 2, 3), s(2, 4, 2, 2), s(10, 4, 2, 2), s(10, 2, 2, 2),
            s(0, 6, 2, 2), s(2, 6, 2, 2), s(4, 2, 6, 6), s(10, 6, 2, 2),
        ),
        // Expand slot 11
        arrayOf(
            s(0, 0, 2, 4), s(2, 0, 2, 3), s(4, 0, 4, 2), s(8, 0, 2, 2),
            s(2, 3, 2, 2), s(4, 4, 2, 2), s(4, 6, 2, 2), s(10, 0, 2, 2),
            s(0, 4, 2, 4), s(2, 5, 2, 3), s(4, 2, 2, 2), s(6, 2, 6, 6),
        ),
    ),
    // Variant 2
    arrayOf(
        // Expand slot 0
        arrayOf(
            s(0, 0, 6, 6), s(6, 0, 6, 2), s(8, 2, 2, 4), s(10, 2, 2, 3),
            s(0, 6, 2, 2), s(6, 4, 2, 2), s(10, 5, 2, 3), s(2, 6, 2, 2),
            s(4, 6, 2, 2), s(6, 6, 2, 2), s(8, 6, 2, 2), s(6, 2, 2, 2),
        ),
        // Expand slot 1
        arrayOf(
            s(0, 0, 4, 4), s(6, 0, 6, 6), s(6, 6, 2, 2), s(8, 6, 2, 2),
            s(0, 4, 2, 2), s(4, 4, 2, 2), s(10, 6, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 6, 2, 2), s(2, 4, 2, 2), s(4, 0, 2, 4),
        ),
        // Expand slot 2
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(6, 2, 6, 6), s(6, 0, 2, 2),
            s(0, 4, 2, 2), s(4, 4, 2, 2), s(10, 0, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 6, 2, 2), s(2, 4, 2, 2), s(4, 0, 2, 4),
        ),
        // Expand slot 3
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(4, 4, 2, 2), s(6, 2, 6, 6),
            s(0, 4, 2, 2), s(4, 2, 2, 2), s(10, 0, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 6, 2, 2), s(2, 4, 2, 2), s(4, 0, 4, 2),
        ),
        // Expand slot 4
        arrayOf(
            s(2, 0, 4, 2), s(6, 0, 6, 2), s(6, 4, 2, 2), s(10, 4, 2, 2),
            s(0, 2, 6, 6), s(6, 2, 2, 2), s(10, 6, 2, 2), s(0, 0, 2, 2),
            s(6, 6, 2, 2), s(8, 6, 2, 2), s(8, 4, 2, 2), s(8, 2, 4, 2),
        ),
        // Expand slot 5
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(10, 4, 2, 2), s(10, 2, 2, 2),
            s(0, 4, 2, 2), s(4, 2, 6, 6), s(10, 6, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(2, 4, 2, 2), s(4, 0, 4, 2), s(10, 0, 2, 2),
        ),
        // Expand slot 6
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(4, 4, 2, 2), s(10, 0, 2, 2),
            s(0, 4, 2, 2), s(4, 2, 2, 2), s(6, 2, 6, 6), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 6, 2, 2), s(2, 4, 2, 2), s(4, 0, 4, 2),
        ),
        // Expand slot 7
        arrayOf(
            s(0, 0, 4, 2), s(6, 0, 6, 2), s(6, 4, 2, 2), s(10, 2, 2, 3),
            s(4, 0, 2, 2), s(6, 2, 2, 2), s(10, 5, 2, 3), s(0, 2, 6, 6),
            s(6, 6, 2, 2), s(8, 6, 2, 2), s(8, 4, 2, 2), s(8, 2, 2, 2),
        ),
        // Expand slot 8
        arrayOf(
            s(0, 0, 6, 2), s(6, 0, 6, 2), s(8, 4, 2, 2), s(10, 2, 2, 2),
            s(0, 4, 2, 2), s(0, 2, 2, 2), s(10, 6, 2, 2), s(0, 6, 2, 2),
            s(2, 2, 6, 6), s(8, 6, 2, 2), s(8, 2, 2, 2), s(10, 4, 2, 2),
        ),
        // Expand slot 9
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(10, 4, 2, 2), s(10, 2, 2, 2),
            s(0, 4, 2, 2), s(2, 4, 2, 2), s(10, 6, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 2, 6, 6), s(4, 0, 4, 2), s(10, 0, 2, 2),
        ),
        // Expand slot 10
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(4, 4, 2, 2), s(6, 0, 2, 2),
            s(0, 4, 2, 2), s(2, 4, 2, 2), s(10, 0, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 6, 2, 2), s(6, 2, 6, 6), s(4, 0, 2, 4),
        ),
        // Expand slot 11
        arrayOf(
            s(0, 0, 4, 4), s(8, 0, 2, 2), s(4, 4, 2, 2), s(4, 0, 4, 2),
            s(0, 4, 2, 2), s(4, 2, 2, 2), s(10, 0, 2, 2), s(0, 6, 2, 2),
            s(2, 6, 2, 2), s(4, 6, 2, 2), s(2, 4, 2, 2), s(6, 2, 6, 6),
        ),
    ),
    // Variant 3
    arrayOf(
        // Expand slot 0
        arrayOf(
            s(0, 0, 6, 6), s(6, 2, 2, 2), s(6, 0, 2, 2), s(8, 0, 2, 6),
            s(10, 0, 2, 2), s(0, 6, 2, 2), s(6, 6, 2, 2), s(6, 4, 2, 2),
            s(8, 6, 2, 2), s(10, 2, 2, 6), s(2, 6, 2, 2), s(4, 6, 2, 2),
        ),
        // Expand slot 1
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 6, 6), s(8, 0, 2, 3), s(8, 3, 2, 3),
            s(10, 0, 2, 4), s(0, 2, 2, 2), s(6, 6, 2, 2), s(4, 6, 2, 2),
            s(8, 6, 2, 2), s(10, 4, 2, 4), s(0, 4, 2, 4), s(2, 6, 2, 2),
        ),
        // Expand slot 2
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 3), s(4, 0, 6, 6), s(10, 0, 2, 2),
            s(10, 2, 2, 3), s(0, 2, 2, 2), s(2, 3, 2, 2), s(4, 6, 6, 2),
            s(0, 4, 2, 2), s(10, 5, 2, 3), s(0, 6, 2, 2), s(2, 5, 2, 3),
        ),
        // Expand slot 3
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 2, 4), s(6, 0, 6, 6),
            s(7, 6, 2, 2), s(0, 2, 2, 4), s(2, 2, 2, 2), s(4, 4, 2, 2),
            s(2, 4, 2, 4), s(9, 6, 3, 2), s(0, 6, 2, 2), s(4, 6, 3, 2),
        ),
        // Expand slot 4
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 2, 4), s(7, 6, 2, 2),
            s(6, 0, 6, 6), s(0, 2, 2, 4), s(2, 2, 2, 2), s(4, 4, 2, 2),
            s(2, 4, 2, 4), s(9, 6, 3, 2), s(0, 6, 2, 2), s(4, 6, 3, 2),
        ),
        // Expand slot 5
        arrayOf(
            s(3, 0, 2, 2), s(6, 2, 2, 2), s(5, 0, 2, 2), s(8, 2, 2, 3),
            s(9, 0, 3, 2), s(0, 2, 6, 6), s(7, 0, 2, 2), s(6, 4, 2, 2),
            s(8, 5, 2, 3), s(10, 2, 2, 6), s(0, 0, 3, 2), s(6, 6, 2, 2),
        ),
        // Expand slot 6
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 6, 2), s(8, 2, 2, 2),
            s(10, 0, 2, 3), s(0, 2, 2, 3), s(2, 2, 6, 6), s(8, 4, 2, 2),
            s(10, 3, 2, 2), s(10, 5, 2, 3), s(0, 5, 2, 3), s(8, 6, 2, 2),
        ),
        // Expand slot 7
        arrayOf(
            s(0, 0, 2, 3), s(2, 0, 2, 2), s(4, 0, 3, 2), s(7, 0, 3, 2),
            s(10, 0, 2, 6), s(0, 3, 2, 2), s(2, 2, 2, 2), s(4, 2, 6, 6),
            s(2, 4, 2, 2), s(10, 6, 2, 2), s(0, 5, 2, 3), s(2, 6, 2, 2),
        ),
        // Expand slot 8
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 2, 2), s(4, 0, 6, 2), s(8, 2, 2, 2),
            s(10, 0, 2, 3), s(0, 2, 2, 3), s(10, 3, 2, 2), s(8, 4, 2, 2),
            s(2, 2, 6, 6), s(10, 5, 2, 3), s(0, 5, 2, 3), s(8, 6, 2, 2),
        ),
        // Expand slot 9
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 3, 2), s(5, 0, 3, 2), s(8, 0, 2, 2),
            s(10, 0, 2, 2), s(0, 2, 2, 3), s(2, 2, 2, 2), s(4, 2, 2, 6),
            s(2, 4, 2, 2), s(6, 2, 6, 6), s(0, 5, 2, 3), s(2, 6, 2, 2),
        ),
        // Expand slot 10
        arrayOf(
            s(2, 0, 3, 2), s(6, 2, 2, 2), s(5, 0, 3, 2), s(8, 0, 4, 3),
            s(10, 3, 2, 2), s(0, 0, 2, 2), s(8, 3, 2, 3), s(6, 4, 2, 2),
            s(8, 6, 2, 2), s(10, 5, 2, 3), s(0, 2, 6, 6), s(6, 6, 2, 2),
        ),
        // Expand slot 11
        arrayOf(
            s(0, 0, 2, 2), s(2, 0, 4, 2), s(6, 0, 2, 2), s(8, 0, 2, 4),
            s(10, 0, 2, 3), s(0, 2, 2, 2), s(0, 4, 2, 2), s(8, 4, 2, 2),
            s(10, 3, 2, 3), s(8, 6, 4, 2), s(0, 6, 2, 2), s(2, 2, 6, 6),
        ),
    ),
)

private fun reflectSlots(slots: Array<BravaisCellSlot>, reflectionIdx: Int): Array<BravaisCellSlot> {
    val doFlipX = (reflectionIdx and 1) != 0
    val doFlipY = (reflectionIdx and 2) != 0
    if (!doFlipX && !doFlipY) return slots
    return Array(slots.size) { i ->
        val slot = slots[i]
        BravaisCellSlot(
            x = if (doFlipX) BRAVAIS_BLOCK_COLS - slot.x - slot.cols else slot.x,
            y = if (doFlipY) BRAVAIS_BLOCK_ROWS - slot.y - slot.rows else slot.y,
            cols = slot.cols,
            rows = slot.rows,
        )
    }
}

/** 16 oriented resting templates (`4 base × 4 reflections`), preserving exact slot indices. */
internal val ORIENTED_BASE_TEMPLATES: Array<Array<BravaisCellSlot>> = Array(BRAVAIS_ORIENTATION_COUNT) { orientIdx ->
    val baseIdx = orientIdx / BRAVAIS_REFLECTION_COUNT
    val reflIdx = orientIdx % BRAVAIS_REFLECTION_COUNT
    reflectSlots(BRAVAIS_BASE_TEMPLATES[baseIdx], reflIdx)
}

/** 16 × 12 × 12 oriented reflow layouts (`ORIENTED_REFLOWS[orientation][expandedSlot][slotIdx]`). */
internal val ORIENTED_REFLOWS: Array<Array<Array<BravaisCellSlot>>> = Array(BRAVAIS_ORIENTATION_COUNT) { orientIdx ->
    val baseIdx = orientIdx / BRAVAIS_REFLECTION_COUNT
    val reflIdx = orientIdx % BRAVAIS_REFLECTION_COUNT
    val basePerSlot = BLOCK_REFLOWS[baseIdx]
    Array(BRAVAIS_SLOTS_PER_BLOCK) { expandedSlot ->
        reflectSlots(basePerSlot[expandedSlot], reflIdx)
    }
}

/**
 * Exact integer coordinate hash matching upstream `blockTemplates.ts` `mixBlockCoords`
 * so the reflected tiling field never settles into a visible grid period.
 */
internal fun mixBravaisBlockCoords(blockColumn: Int, blockRow: Int): Int {
    var value = (blockColumn * 0x9e3779b1.toInt()) xor (blockRow * 0x85ebca6b.toInt())
    value = (value xor (value ushr 15)) * 0x2c1b3c6d
    value = value xor (value ushr 12)
    return value
}

/**
 * Resolves a block's orientation in `0 until 16`:
 * - Template steps linearly `(col + row * 2) mod 4` so orthogonal neighbors never share a template.
 * - Reflection `(identity / flipX / flipY / flipXY)` comes from [mixBravaisBlockCoords].
 * - At `(0, 0)`, returns `0` (Variant 0 identity).
 */
internal fun getBravaisBlockOrientation(blockColumn: Int, blockRow: Int): Int {
    val raw = (blockColumn + blockRow * 2) % BRAVAIS_BASE_TEMPLATE_COUNT
    val template = if (raw < 0) raw + BRAVAIS_BASE_TEMPLATE_COUNT else raw
    val reflection = mixBravaisBlockCoords(blockColumn, blockRow) and 3
    return template * BRAVAIS_REFLECTION_COUNT + reflection
}

internal fun getBravaisBlockTemplate(blockColumn: Int, blockRow: Int): Array<BravaisCellSlot> =
    ORIENTED_BASE_TEMPLATES[getBravaisBlockOrientation(blockColumn, blockRow)]

internal fun getBravaisBlockReflow(
    blockColumn: Int,
    blockRow: Int,
    expandedSlot: Int,
): Array<BravaisCellSlot>? {
    if (expandedSlot !in 0 until BRAVAIS_SLOTS_PER_BLOCK) return null
    return ORIENTED_REFLOWS[getBravaisBlockOrientation(blockColumn, blockRow)][expandedSlot]
}

// Pre-sampled normalized `WALL_REFLOW_SPRING` curve (mass = 1, stiffness = 300, damping = 34, settle = 649ms).
// Damping ratio zeta = 34 / (2*sqrt(300)) ≈ 0.9815 -> first velocity zero at pi/sqrt(11) ≈ 947ms > 649ms,
// guaranteeing strictly monotonic convergence from 0f to 1f with zero overshoot over [0..649ms].
private const val REFLOW_CURVE_SAMPLES = 164

private val WALL_REFLOW_CURVE_LUT: FloatArray = run {
    val alpha = WALL_REFLOW_DAMPING * 0.5 // 17.0
    val omegaD = sqrt(WALL_REFLOW_STIFFNESS.toDouble() - alpha * alpha) // sqrt(11) ≈ 3.3166248
    val ratio = alpha / omegaD
    val rawLastT = BRAVAIS_REFLOW_MS / 1000.0
    val rawEnd = 1.0 - exp(-alpha * rawLastT) * (cos(omegaD * rawLastT) + ratio * sin(omegaD * rawLastT))
    val invEnd = if (rawEnd > 1e-6) 1.0 / rawEnd else 1.0
    FloatArray(REFLOW_CURVE_SAMPLES) { idx ->
        when (idx) {
            0 -> 0f
            REFLOW_CURVE_SAMPLES - 1 -> 1f
            else -> {
                val tSec = (BRAVAIS_REFLOW_MS * idx.toDouble() / (REFLOW_CURVE_SAMPLES - 1).toDouble()) / 1000.0
                val raw = 1.0 - exp(-alpha * tSec) * (cos(omegaD * tSec) + ratio * sin(omegaD * tSec))
                (raw * invEnd).toFloat().coerceIn(0f, 1f)
            }
        }
    }
}

/**
 * Samples the precomputed `WALL_REFLOW_SPRING` (`stiffness = 300, damping = 34`, `649ms`)
 * normalized progress in `[0f..1f]`. Strictly monotonic, zero overshoot, zero allocations.
 */
internal fun sampleWallReflowCurve(elapsedMs: Float): Float {
    if (elapsedMs <= 0f) return 0f
    if (elapsedMs >= BRAVAIS_REFLOW_MS) return 1f
    val pos = (elapsedMs / BRAVAIS_REFLOW_MS) * (REFLOW_CURVE_SAMPLES - 1)
    val idx = pos.toInt().coerceIn(0, REFLOW_CURVE_SAMPLES - 2)
    val frac = pos - idx
    val a = WALL_REFLOW_CURVE_LUT[idx]
    val b = WALL_REFLOW_CURVE_LUT[idx + 1]
    return a + (b - a) * frac
}

/**
 * Compose-facing metadata for the single currently expanded `6×6` card (drives the
 * lightweight A+B quick-action overlay & one-shot crisp `6×6`/`2×6` texture bake).
 */
@Stable
internal data class ExpandedReflowTarget(
    val blockCol: Int,
    val blockRow: Int,
    val slotIndex: Int,
    val itemIndex: Int,
    val orientation: Int,
    val expandedSinceMs: Long,
)

/**
 * Reusable zero-allocation animation channel for a single `12×8` block's 12 slots.
 * Supports smooth mid-flight interruption by capturing live interpolated coordinates into `from*`.
 */
internal class ReflowBlockChannel {
    var active: Boolean = false
    var blockCol: Int = 0
    var blockRow: Int = 0
    var orientation: Int = 0
    var targetExpandedSlot: Int = -1 // -1 = collapsing back to rest, 0..11 = expanded slot
    var lastExpandedSlot: Int = -1
    var lastExpandedItemIndex: Int = -1
    var peelStartLiftRatio: Float = 0f
    var startMs: Long = 0L

    val fromX = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)
    val fromY = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)
    val fromCols = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)
    val fromRows = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)

    val toX = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)
    val toY = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)
    val toCols = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)
    val toRows = FloatArray(BRAVAIS_SLOTS_PER_BLOCK)

    fun progress(nowMs: Long): Float {
        if (!active) return 1f
        val elapsed = (nowMs - startMs).coerceAtLeast(0L).toFloat()
        return sampleWallReflowCurve(elapsed)
    }

    fun isFlightComplete(nowMs: Long): Boolean =
        !active || (nowMs - startMs).coerceAtLeast(0L).toFloat() >= BRAVAIS_REFLOW_MS

    /**
     * Writes the live interpolated `(x, y, cols, rows)` in block-cell units into [out4]
     * with zero heap allocations.
     */
    fun sampleSlotCellRect(slotIndex: Int, nowMs: Long, out4: FloatArray) {
        val p = progress(nowMs)
        out4[0] = fromX[slotIndex] + (toX[slotIndex] - fromX[slotIndex]) * p
        out4[1] = fromY[slotIndex] + (toY[slotIndex] - fromY[slotIndex]) * p
        out4[2] = fromCols[slotIndex] + (toCols[slotIndex] - fromCols[slotIndex]) * p
        out4[3] = fromRows[slotIndex] + (toRows[slotIndex] - fromRows[slotIndex]) * p
    }

    fun sampleMagneticPose(nowMs: Long): BravaisMagneticPeelPose {
        if (!active || (targetExpandedSlot < 0 && lastExpandedSlot < 0)) {
            return BravaisMagneticPeelPose(
                zLiftDp = 0f,
                rotationXDeg = 0f,
                rotationYDeg = 0f,
                peelFactor = 0f,
                shadowFactor = 0f,
            )
        }
        val elapsed = (nowMs - startMs).coerceAtLeast(0L).toFloat()
        return computeExpandedMagneticPeelPose(
            elapsedMs = elapsed,
            isCollapsing = targetExpandedSlot < 0,
            startLiftRatio = peelStartLiftRatio,
        )
    }

    internal fun snapshotCurrentIntoFrom(nowMs: Long) {
        val p = progress(nowMs)
        for (i in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            fromX[i] = fromX[i] + (toX[i] - fromX[i]) * p
            fromY[i] = fromY[i] + (toY[i] - fromY[i]) * p
            fromCols[i] = fromCols[i] + (toCols[i] - fromCols[i]) * p
            fromRows[i] = fromRows[i] + (toRows[i] - fromRows[i]) * p
        }
    }

    internal fun loadFrom(slots: Array<BravaisCellSlot>) {
        for (i in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            val slot = slots[i]
            fromX[i] = slot.x.toFloat()
            fromY[i] = slot.y.toFloat()
            fromCols[i] = slot.cols.toFloat()
            fromRows[i] = slot.rows.toFloat()
        }
    }

    internal fun loadTo(slots: Array<BravaisCellSlot>) {
        for (i in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            val slot = slots[i]
            toX[i] = slot.x.toFloat()
            toY[i] = slot.y.toFloat()
            toCols[i] = slot.cols.toFloat()
            toRows[i] = slot.rows.toFloat()
        }
    }

    internal fun copyCurrentAsCollapsingFrom(other: ReflowBlockChannel, nowMs: Long) {
        val p = other.progress(nowMs)
        active = true
        blockCol = other.blockCol
        blockRow = other.blockRow
        orientation = other.orientation
        targetExpandedSlot = -1
        lastExpandedSlot = if (other.targetExpandedSlot >= 0) other.targetExpandedSlot else other.lastExpandedSlot
        lastExpandedItemIndex = other.lastExpandedItemIndex
        peelStartLiftRatio = (other.sampleMagneticPose(nowMs).zLiftDp / BRAVAIS_MAGNETIC_LIFT_Z_DP).coerceIn(0f, 1f)
        startMs = nowMs
        val rest = ORIENTED_BASE_TEMPLATES[orientation]
        for (i in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            fromX[i] = other.fromX[i] + (other.toX[i] - other.fromX[i]) * p
            fromY[i] = other.fromY[i] + (other.toY[i] - other.fromY[i]) * p
            fromCols[i] = other.fromCols[i] + (other.toCols[i] - other.fromCols[i]) * p
            fromRows[i] = other.fromRows[i] + (other.toRows[i] - other.fromRows[i]) * p
            val r = rest[i]
            toX[i] = r.x.toFloat()
            toY[i] = r.y.toFloat()
            toCols[i] = r.cols.toFloat()
            toRows[i] = r.rows.toFloat()
        }
    }

    internal fun copyLiveInto(dst: ReflowBlockChannel, nowMs: Long) {
        val p = progress(nowMs)
        dst.active = true
        dst.blockCol = blockCol
        dst.blockRow = blockRow
        dst.orientation = orientation
        for (i in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            dst.fromX[i] = fromX[i] + (toX[i] - fromX[i]) * p
            dst.fromY[i] = fromY[i] + (toY[i] - fromY[i]) * p
            dst.fromCols[i] = fromCols[i] + (toCols[i] - fromCols[i]) * p
            dst.fromRows[i] = fromRows[i] + (toRows[i] - fromRows[i]) * p
        }
    }

    internal fun clear() {
        active = false
        targetExpandedSlot = -1
        lastExpandedSlot = -1
        lastExpandedItemIndex = -1
        peelStartLiftRatio = 0f
    }
}

/**
 * Zero-recomposition Bravais block reflow state controller.
 *
 * - Hot-path `drawBehind` reads [frameTickMsState] + [findActiveChannel] with 0 allocations.
 * - [isAnimatingState] drives a `withFrameNanos` ticker strictly while springs are in flight (0 idle CPU).
 * - Supports simultaneous collapse of a previous block ([retiring]) when switching hover directly to another block ([primary]).
 * - Supports seamless mid-flight interruption by capturing live interpolated rects as the new starting geometry.
 */
@Stable
internal class BravaisBlockReflowController {
    val primary = ReflowBlockChannel()
    val retiring = ReflowBlockChannel()

    val frameTickMsState: MutableLongState = mutableLongStateOf(0L)
    val isAnimatingState: MutableState<Boolean> = mutableStateOf(false)
    val expandedBlockState: MutableState<ExpandedReflowTarget?> = mutableStateOf(null)

    /**
     * Tracks the single hero card across BOTH expand/settled AND reverse-collapse flight so
     * [BravaisExpandedMagneticCardLayer] remains smoothly mounted until landing flush on the wall.
     */
    val activeMagneticCardState: MutableState<ExpandedReflowTarget?> = mutableStateOf(null)

    private val scratchSwap = ReflowBlockChannel()

    fun samplePrimaryMagneticLiftDp(nowMs: Long): Float {
        if (!primary.active) return 0f
        return primary.sampleMagneticPose(nowMs).zLiftDp
    }

    fun hasAnyReflowBlock(): Boolean = primary.active || retiring.active

    fun findActiveChannel(blockCol: Int, blockRow: Int): ReflowBlockChannel? {
        if (primary.active && primary.blockCol == blockCol && primary.blockRow == blockRow) {
            return primary
        }
        if (retiring.active && retiring.blockCol == blockCol && retiring.blockRow == blockRow) {
            return retiring
        }
        return null
    }

    /**
     * Expands `(blockCol, blockRow, slotIndex)` to `6×6` while smoothly re-gearing the
     * other 11 slots in that block (and simultaneously collapsing any previous block).
     */
    fun expand(
        blockCol: Int,
        blockRow: Int,
        slotIndex: Int,
        itemIndex: Int,
        nowMs: Long,
    ) {
        if (slotIndex !in 0 until BRAVAIS_SLOTS_PER_BLOCK) return
        val orientation = getBravaisBlockOrientation(blockCol, blockRow)
        val targetLayout = ORIENTED_REFLOWS[orientation][slotIndex]

        when {
            primary.active && primary.blockCol == blockCol && primary.blockRow == blockRow -> {
                if (primary.targetExpandedSlot == slotIndex) {
                    // Already expanding or settled on this exact slot.
                    val cur = expandedBlockState.value
                    if (cur == null || cur.itemIndex != itemIndex) {
                        expandedBlockState.value = ExpandedReflowTarget(
                            blockCol = blockCol,
                            blockRow = blockRow,
                            slotIndex = slotIndex,
                            itemIndex = itemIndex,
                            orientation = orientation,
                            expandedSinceMs = cur?.expandedSinceMs ?: nowMs,
                        )
                    }
                    return
                }
                // Same block: interrupt live mid-flight rects smoothly with zero jump.
                val liveLiftRatio = if (primary.lastExpandedSlot == slotIndex) {
                    (primary.sampleMagneticPose(nowMs).zLiftDp / BRAVAIS_MAGNETIC_LIFT_Z_DP).coerceIn(0f, 1f)
                } else {
                    0f
                }
                primary.snapshotCurrentIntoFrom(nowMs)
                primary.loadTo(targetLayout)
                primary.targetExpandedSlot = slotIndex
                primary.lastExpandedSlot = slotIndex
                primary.lastExpandedItemIndex = itemIndex
                primary.peelStartLiftRatio = liveLiftRatio
                primary.startMs = nowMs
            }

            retiring.active && retiring.blockCol == blockCol && retiring.blockRow == blockRow -> {
                // Re-expanding the block currently collapsing in `retiring`: swap seamlessly!
                val retiringLift = if (retiring.lastExpandedSlot == slotIndex) {
                    (retiring.sampleMagneticPose(nowMs).zLiftDp / BRAVAIS_MAGNETIC_LIFT_Z_DP).coerceIn(0f, 1f)
                } else {
                    0f
                }
                retiring.copyLiveInto(scratchSwap, nowMs)
                if (primary.active) {
                    retiring.copyCurrentAsCollapsingFrom(primary, nowMs)
                } else {
                    retiring.clear()
                }
                primary.active = true
                primary.blockCol = blockCol
                primary.blockRow = blockRow
                primary.orientation = orientation
                primary.targetExpandedSlot = slotIndex
                primary.lastExpandedSlot = slotIndex
                primary.lastExpandedItemIndex = itemIndex
                primary.peelStartLiftRatio = retiringLift
                primary.startMs = nowMs
                for (i in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
                    primary.fromX[i] = scratchSwap.fromX[i]
                    primary.fromY[i] = scratchSwap.fromY[i]
                    primary.fromCols[i] = scratchSwap.fromCols[i]
                    primary.fromRows[i] = scratchSwap.fromRows[i]
                }
                primary.loadTo(targetLayout)
            }

            else -> {
                // New block: hand off any previous active block into `retiring` to collapse simultaneously.
                if (primary.active) {
                    retiring.copyCurrentAsCollapsingFrom(primary, nowMs)
                }
                primary.active = true
                primary.blockCol = blockCol
                primary.blockRow = blockRow
                primary.orientation = orientation
                primary.targetExpandedSlot = slotIndex
                primary.lastExpandedSlot = slotIndex
                primary.lastExpandedItemIndex = itemIndex
                primary.peelStartLiftRatio = 0f
                primary.startMs = nowMs
                primary.loadFrom(ORIENTED_BASE_TEMPLATES[orientation])
                primary.loadTo(targetLayout)
            }
        }

        val targetInfo = ExpandedReflowTarget(
            blockCol = blockCol,
            blockRow = blockRow,
            slotIndex = slotIndex,
            itemIndex = itemIndex,
            orientation = orientation,
            expandedSinceMs = nowMs,
        )
        expandedBlockState.value = targetInfo
        activeMagneticCardState.value = targetInfo
        frameTickMsState.longValue = nowMs
        isAnimatingState.value = true
    }

    /**
     * Smoothly collapses the currently expanded block back to its resting template using
     * its live interpolated rects (never jumps mid-flight).
     */
    fun collapse(nowMs: Long) {
        if (primary.active && primary.targetExpandedSlot >= 0) {
            val liveLiftRatio = (primary.sampleMagneticPose(nowMs).zLiftDp / BRAVAIS_MAGNETIC_LIFT_Z_DP).coerceIn(0f, 1f)
            val prevSlot = primary.targetExpandedSlot
            primary.snapshotCurrentIntoFrom(nowMs)
            primary.loadTo(ORIENTED_BASE_TEMPLATES[primary.orientation])
            primary.targetExpandedSlot = -1
            primary.lastExpandedSlot = prevSlot
            primary.peelStartLiftRatio = liveLiftRatio
            primary.startMs = nowMs
            frameTickMsState.longValue = nowMs
            isAnimatingState.value = true
        }
        if (expandedBlockState.value != null) {
            expandedBlockState.value = null
        }
    }

    /**
     * Immediately resets all reflow state (used on wall transitions, source/category switch, or stage return).
     */
    fun collapseImmediate() {
        primary.clear()
        retiring.clear()
        if (expandedBlockState.value != null) {
            expandedBlockState.value = null
        }
        if (activeMagneticCardState.value != null) {
            activeMagneticCardState.value = null
        }
        isAnimatingState.value = false
    }

    /**
     * Advances animations to [nowMs]. Returns `true` while any spring is still in flight;
     * stops automatically (`false`) once settled so idle CPU usage is 0%.
     */
    fun stepFrame(nowMs: Long): Boolean {
        frameTickMsState.longValue = nowMs
        if (retiring.active && retiring.isFlightComplete(nowMs)) {
            retiring.clear()
        }
        if (primary.active && primary.isFlightComplete(nowMs) && primary.targetExpandedSlot < 0) {
            primary.clear()
            if (activeMagneticCardState.value != null) {
                activeMagneticCardState.value = null
            }
        }
        val stillInFlight =
            (primary.active && !primary.isFlightComplete(nowMs)) ||
                (retiring.active && !retiring.isFlightComplete(nowMs))
        if (!stillInFlight && isAnimatingState.value) {
            isAnimatingState.value = false
        }
        return stillInFlight
    }
}
