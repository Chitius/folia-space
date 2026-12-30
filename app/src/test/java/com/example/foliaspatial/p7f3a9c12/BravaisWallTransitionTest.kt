package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.ui.spatial.FLIP_OUT_MS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.FLIP_TOTAL_MS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_WAVE_EXIT_TOTAL_MS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_WAVE_MAX_DELAY_MS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_WAVE_MIN_SCALE
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_WAVE_OUT_MS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeFlipTilePhase
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeLiftWaveTilePhase
import com.example.foliaspatial.p7f3a9c12.ui.spatial.easeLiftIn
import com.example.foliaspatial.p7f3a9c12.ui.spatial.solveCubicBezierY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BravaisWallTransitionTest {

    @Test
    fun solveCubicBezierY_endpointsAndOvershoot() {
        assertEquals(0f, solveCubicBezierY(0f, 0.2f, 0.9f, 0.3f, 1.04f), 1e-4f)
        assertEquals(1f, solveCubicBezierY(1f, 0.2f, 0.9f, 0.3f, 1.04f), 1e-4f)
        // Spring overshoot curve `(0.2, 0.9, 0.3, 1.04)` slightly exceeds 1.0 near 0.6..0.8
        val midHigh = (5..9).maxOf { i -> easeLiftIn(i * 0.1f) }
        assertTrue("Expected spring overshoot > 1.0, got $midHigh", midHigh > 1.0f)
    }

    @Test
    fun computeFlipTilePhase_swapsAt90DegAndStaggersRadially() {
        val pitch = 100f
        // Tile right at origin starts immediately
        val p0 = computeFlipTilePhase(0f, 500f, 300f, 500f, 300f, pitch, radialMode = true)
        assertTrue(p0.visible)
        assertFalse(p0.isIncoming)
        assertEquals(0f, p0.angleYDeg, 0.01f)

        // Right before midpoint -> outgoing turning positive
        val pOut = computeFlipTilePhase(FLIP_OUT_MS - 20f, 500f, 300f, 500f, 300f, pitch, radialMode = true)
        assertFalse(pOut.isIncoming)
        assertTrue("Expected outgoing angle > 0, got ${pOut.angleYDeg}", pOut.angleYDeg > 20f)

        // Right after midpoint -> incoming turning from -90 toward 0
        val pIn = computeFlipTilePhase(FLIP_OUT_MS + 20f, 500f, 300f, 500f, 300f, pitch, radialMode = true)
        assertTrue(pIn.isIncoming)
        assertTrue("Expected incoming angle < 0, got ${pIn.angleYDeg}", pIn.angleYDeg < -20f)

        // Completed flip settles to incoming 0 deg
        val pDone = computeFlipTilePhase(FLIP_TOTAL_MS + 10f, 500f, 300f, 500f, 300f, pitch, radialMode = true)
        assertTrue(pDone.visible)
        assertTrue(pDone.isIncoming)
        assertEquals(0f, pDone.angleYDeg, 0.01f)

        // Tile to the LEFT of origin turns opposite direction (-90 / +90)
        val pLeft = computeFlipTilePhase(100f, 300f, 300f, 500f, 300f, pitch, radialMode = true)
        assertTrue("Left tile should wait by radial delay (~36ms) and rotate negative, got ${pLeft.angleYDeg}", pLeft.angleYDeg < 0f)
    }

    @Test
    fun computeLiftWaveTilePhase_exitsBottomRightFirstAndEntersTopLeftFirst() {
        val pitch = 100f
        val lift = 48f

        // Bottom-right tile (far Manhattan distance) begins exiting at t=10ms while top-left stays settled
        val brExit = computeLiftWaveTilePhase(120f, 1200f, 800f, 0f, 0f, pitch, lift)
        val tlHold = computeLiftWaveTilePhase(120f, 0f, 0f, 0f, 0f, pitch, lift)
        assertFalse(brExit.isIncoming)
        assertTrue("Bottom-right should lift upward, got ${brExit.offsetYPx}", brExit.offsetYPx < -5f)
        assertTrue("Bottom-right should shrink below 1.0, got ${brExit.scale}", brExit.scale < 0.99f)
        assertEquals("Top-left should still be stationary at t=120ms", 0f, tlHold.offsetYPx, 0.01f)
        assertEquals(1f, tlHold.alpha, 0.01f)

        // At 620ms, ALL exiting tiles are finished; top-left is the first to begin entering
        val tlAt620 = computeLiftWaveTilePhase(WALL_WAVE_EXIT_TOTAL_MS + 10f, 0f, 0f, 0f, 0f, pitch, lift)
        val brAt620 = computeLiftWaveTilePhase(WALL_WAVE_EXIT_TOTAL_MS + 10f, 1200f, 800f, 0f, 0f, pitch, lift)
        assertTrue(tlAt620.isIncoming)
        assertTrue(tlAt620.visible)
        assertFalse("Bottom-right should still be hidden waiting for enter stagger", brAt620.visible)

        // Verify top-left started exiting last (at 340ms) and stays hidden after exit finished (620ms)
        val tlMidExit = computeLiftWaveTilePhase(WALL_WAVE_MAX_DELAY_MS + WALL_WAVE_OUT_MS * 0.5f, 0f, 0f, 0f, 0f, pitch, lift)
        assertFalse(tlMidExit.isIncoming)
        assertTrue(tlMidExit.scale in WALL_WAVE_MIN_SCALE..1f)
    }
}
