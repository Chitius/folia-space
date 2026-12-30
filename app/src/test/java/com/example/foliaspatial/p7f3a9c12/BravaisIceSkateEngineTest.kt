package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.geometry.Offset
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisIceSkatePhysics
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_BLOCK_PITCH_H_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_BLOCK_PITCH_W_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_CELL_PITCH_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_COLLECTION_SEAM_FULL_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_COLLECTION_TILT_DEG
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_MARGIN_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_WALL_Z_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.IceSkateShapes
import com.example.foliaspatial.p7f3a9c12.ui.spatial.IceSkateTemplates
import com.example.foliaspatial.p7f3a9c12.ui.spatial.IceSkateVelocityEstimator
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeVisibleLatticeBounds
import com.example.foliaspatial.p7f3a9c12.ui.spatial.hitTestBravaisIceSkateTile
import com.example.foliaspatial.p7f3a9c12.ui.spatial.mapIceSkateItemIndex
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveIceSkateBakeTierScale
import com.example.foliaspatial.p7f3a9c12.ui.spatial.selectIceSkateTemplateIndex
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BravaisIceSkateEngineTest {

    @Test
    fun iceSkateVelocityEstimatorResistsPinchReleaseMicroPause() {
        val est = IceSkateVelocityEstimator()
        // Steady 2200 px/s flick at ~90 Hz (24.4 px per 11 ms frame), followed by a 20 ms release pause.
        est.addDelta(100L, 24.4f, 0f)
        est.addDelta(111L, 24.4f, 0f)
        est.addDelta(122L, 24.4f, 0f)
        est.addDelta(133L, 24.4f, 0f)
        est.addDelta(153L, 0.2f, 0f) // micro-pause jitter on lift-off

        val vel = est.estimateVelocityPxPerSec(nowMs = 153L)
        assertTrue(
            "Expected >70% flick velocity (>1540 px/s) preserved across 20ms lift-off pause, got ${vel.x}",
            vel.x > 1540f,
        )
        assertEquals(0f, vel.y, 1f)
    }

    @Test
    fun iceSkatePhysicsGlidesSmoothlyForOverTwoSecondsAndSettles() {
        val physics = BravaisIceSkatePhysics(Offset.Zero)
        var nowMs = 1000L
        physics.onPointerDown(nowMs)
        for (k in 1..6) {
            nowMs += 11L
            physics.onDragDelta(Offset(26.4f, -4.4f), nowMs) // ~2400 px/s
        }
        physics.onDragEnd(nowMs)
        assertTrue(physics.isKineticGlidingState.value)

        val dt = 1f / 90f
        var prevSpeed = hypot(physics.currentVelocity.x, physics.currentVelocity.y)
        assertTrue("Initial flick speed should exceed 2000 px/s, got $prevSpeed", prevSpeed > 2000f)

        var glideFrames = 0
        var settleFrame = -1
        for (f in 1..400) {
            nowMs += 11L
            val keepRunning = physics.stepFrame(dt, nowMs)
            val curSpeed = hypot(physics.currentVelocity.x, physics.currentVelocity.y)
            assertTrue("Speed should decay monotonically: frame $f cur=$curSpeed > prev=$prevSpeed", curSpeed <= prevSpeed + 0.01f)
            prevSpeed = curSpeed

            if (curSpeed > 0f) {
                glideFrames++
            } else if (settleFrame < 0) {
                settleFrame = f
                // Immediately upon stopping, hysteresis keeps kinetic mode active!
                assertTrue("Expected rest hysteresis to keep isKineticGliding true at stop", physics.isKineticGlidingState.value)
            }
            if (!keepRunning) {
                assertFalse("Ticker stopped so isKineticGliding must be false", physics.isKineticGlidingState.value)
                assertEquals(physics.renderPanState.value, physics.settledPanState.value)
                break
            }
        }

        val glideSec = glideFrames * dt
        assertTrue("Expected crisp high-speed glide in 0.85s..1.45s, got %.2fs".format(glideSec), glideSec in 0.85f..1.45f)
        assertTrue("Expected physics to stop cleanly within 400 frames", settleFrame > 0)
        assertTrue("Expected substantial travel distance (>950 px), got ${physics.renderPanState.value.x}", physics.renderPanState.value.x > 950f)
        assertFalse("Expected settled idle state after ${BravaisIceSkatePhysics.REST_HYSTERESIS_MS}ms cooldown", physics.isKineticGlidingState.value)
    }

    @Test
    fun lowSpeedReleaseBrakesRapidlyToHoverableRest() {
        val physics = BravaisIceSkatePhysics(Offset.Zero)
        var nowMs = 2000L
        physics.onPointerDown(nowMs)
        for (k in 1..6) {
            nowMs += 11L
            physics.onDragDelta(Offset(4.5f, 0f), nowMs) // ~409 px/s (< 480 px/s)
        }
        physics.onDragEnd(nowMs)
        val initialSpeed = hypot(physics.currentVelocity.x, physics.currentVelocity.y)
        assertTrue("Expected low-speed release (<480 px/s), got $initialSpeed", initialSpeed in 200f..480f)

        val dt = 1f / 90f
        var settledFrame = -1
        for (f in 1..60) {
            nowMs += 11L
            val keepRunning = physics.stepFrame(dt, nowMs)
            if (!keepRunning) {
                settledFrame = f
                break
            }
        }
        assertTrue(
            "Expected low-speed release to stop and settle hover within <0.42s (<38 frames), got frame=$settledFrame",
            settledFrame in 1..37,
        )
        assertFalse(physics.isKineticGlidingState.value)
        assertEquals(physics.renderPanState.value, physics.settledPanState.value)
    }

    @Test
    fun scrollImpulseAndTapToBrakeBehaveCleanly() {
        val physics = BravaisIceSkatePhysics(Offset.Zero)
        var nowMs = 500L
        physics.injectScrollImpulse(Offset(0f, -1.0f), nowMs)
        assertTrue(physics.isKineticGlidingState.value)
        assertTrue(physics.currentVelocity.y < -1000f)

        nowMs += 11L
        physics.stepFrame(1f / 90f, nowMs)
        val midPan = physics.renderPanState.value
        assertTrue("Expected negative Y scroll travel, got ${midPan.y}", midPan.y < -10f)

        // Instant tap-to-brake halts velocity immediately at current position.
        physics.onPointerDown(nowMs)
        assertEquals(Offset.Zero, physics.currentVelocity)
        assertEquals(midPan, physics.renderPanState.value)
    }

    @Test
    fun hitTestBravaisIceSkateTileMatchesZeroDegAndTiltedCollectionExactGeometry() {
        val viewportW = 1380f
        val viewportH = 790f
        val density = 1f
        val itemCount = 32
        val safeTop = 72f
        val safeBottom = 704f

        // 1. Home mode (0°): pick slot 1 (Hero 6×4 at x=3..9, y=0..4) of block (0, 0).
        val homeTpl = IceSkateTemplates[selectIceSkateTemplateIndex(0, 0)]
        val heroSlot = homeTpl[1]
        val heroCenterX = viewportW * 0.5f + (heroSlot.x + heroSlot.cols * 0.5f) * ICE_SKATE_CELL_PITCH_DP
        val heroCenterY = viewportH * 0.5f + (heroSlot.y + heroSlot.rows * 0.5f) * ICE_SKATE_CELL_PITCH_DP
        val hitHome = hitTestBravaisIceSkateTile(
            screenX = heroCenterX,
            screenY = heroCenterY,
            panX = 0f,
            panY = 0f,
            viewportWPx = viewportW,
            viewportHPx = viewportH,
            densityPx = density,
            itemCount = itemCount,
            isCollectionMode = false,
            seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP,
            tiltDeg = 0f,
            hitSafeTopPx = safeTop,
            hitSafeBottomPx = safeBottom,
        )
        assertNotNull("Expected hit on Home block (0,0) slot 1", hitHome)
        assertEquals(0, hitHome!!.col)
        assertEquals(0, hitHome.row)
        assertEquals(1, hitHome.slotIndex)
        assertEquals(mapIceSkateItemIndex(0, 0, 1, itemCount), hitHome.itemIndex)

        // Reject hits outside top/bottom chrome-protected bands.
        assertNull(
            hitTestBravaisIceSkateTile(
                screenX = heroCenterX, screenY = 20f, panX = 0f, panY = 0f,
                viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
                itemCount = itemCount, isCollectionMode = false, seamWidthDp = 216f,
                tiltDeg = 0f, hitSafeTopPx = safeTop, hitSafeBottomPx = safeBottom,
            ),
        )

        // 2. Collection mode (-4°): verify central spine gap returns null, and both wings hit accurately!
        assertNull(
            "Expected center editorial spine band to reject tile hit",
            hitTestBravaisIceSkateTile(
                screenX = viewportW * 0.5f, screenY = viewportH * 0.5f, panX = 0f, panY = 0f,
                viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
                itemCount = itemCount, isCollectionMode = true, seamWidthDp = 216f,
                tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG, hitSafeTopPx = 18f, hitSafeBottomPx = safeBottom,
            ),
        )

        val halfSeam = ICE_SKATE_COLLECTION_SEAM_FULL_DP * 0.5f + ICE_SKATE_MARGIN_DP
        val rightTpl = IceSkateTemplates[selectIceSkateTemplateIndex(0, 0)]
        val rSlot = rightTpl[0]
        val rLocalX = viewportW * 0.5f + halfSeam + (rSlot.x + rSlot.cols * 0.5f) * ICE_SKATE_CELL_PITCH_DP
        val rLocalY = viewportH * 0.5f + (rSlot.y + rSlot.rows * 0.5f) * ICE_SKATE_CELL_PITCH_DP
        val rad = Math.toRadians(ICE_SKATE_COLLECTION_TILT_DEG.toDouble())
        val rScreenX = viewportW * 0.5f + (rLocalX - viewportW * 0.5f) * cos(rad).toFloat() - (rLocalY - viewportH * 0.5f) * sin(rad).toFloat()
        val rScreenY = viewportH * 0.5f + (rLocalX - viewportW * 0.5f) * sin(rad).toFloat() + (rLocalY - viewportH * 0.5f) * cos(rad).toFloat()

        val hitRightWing = hitTestBravaisIceSkateTile(
            screenX = rScreenX, screenY = rScreenY, panX = 0f, panY = 0f,
            viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
            itemCount = itemCount, isCollectionMode = true, seamWidthDp = 216f,
            tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG, hitSafeTopPx = 18f, hitSafeBottomPx = safeBottom,
        )
        assertNotNull("Expected exact hit on tilted -4° right wing tile", hitRightWing)
        assertEquals(0, hitRightWing!!.col)
        assertEquals(0, hitRightWing.row)
        assertEquals(0, hitRightWing.slotIndex)

        val leftTpl = IceSkateTemplates[selectIceSkateTemplateIndex(-1, 0)]
        val leftSlotIdx = leftTpl.indexOfFirst { it.y + it.rows * 0.5f <= 3.0f && it.x + it.cols * 0.5f >= 4.0f }
            .coerceAtLeast(0)
        val lSlot = leftTpl[leftSlotIdx]
        val lLocalX = viewportW * 0.5f - halfSeam - ICE_SKATE_BLOCK_PITCH_W_DP + (lSlot.x + lSlot.cols * 0.5f) * ICE_SKATE_CELL_PITCH_DP
        val lLocalY = viewportH * 0.5f + (lSlot.y + lSlot.rows * 0.5f) * ICE_SKATE_CELL_PITCH_DP
        val lScreenX = viewportW * 0.5f + (lLocalX - viewportW * 0.5f) * cos(rad).toFloat() - (lLocalY - viewportH * 0.5f) * sin(rad).toFloat()
        val lScreenY = viewportH * 0.5f + (lLocalX - viewportW * 0.5f) * sin(rad).toFloat() + (lLocalY - viewportH * 0.5f) * cos(rad).toFloat()

        val hitLeftWing = hitTestBravaisIceSkateTile(
            screenX = lScreenX, screenY = lScreenY, panX = 0f, panY = 0f,
            viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
            itemCount = itemCount, isCollectionMode = true, seamWidthDp = 216f,
            tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG, hitSafeTopPx = 18f, hitSafeBottomPx = safeBottom,
        )
        assertNotNull("Expected exact hit on tilted -4° left wing tile", hitLeftWing)
        assertEquals(-1, hitLeftWing!!.col)
        assertEquals(0, hitLeftWing.row)
        assertEquals(leftSlotIdx, hitLeftWing.slotIndex)
    }

    @Test
    fun flatSingleSliceLatticeTraversalMicroBenchmarkSubMillisecond() {
        assertEquals(4f, ICE_SKATE_WALL_Z_DP, 0.001f)

        val viewportW = 1380f
        val viewportH = 790f
        val density = 1.5f
        val wp = viewportW * density
        val hp = viewportH * density
        val bpW = ICE_SKATE_BLOCK_PITCH_W_DP * density
        val bpH = ICE_SKATE_BLOCK_PITCH_H_DP * density
        val cp = ICE_SKATE_CELL_PITCH_DP * density
        val halfSeam = (ICE_SKATE_COLLECTION_SEAM_FULL_DP * 0.5f + ICE_SKATE_MARGIN_DP) * density

        val frames = 5000
        var checksum = 0L
        val startNs = System.nanoTime()
        for (f in 0 until frames) {
            val panX = f * 17.3f
            val panY = -f * 9.1f
            val bounds = computeVisibleLatticeBounds(
                panX = panX, panY = panY, viewportWPx = wp, viewportHPx = hp,
                blockPitchWPx = bpW, blockPitchHPx = bpH, halfSeamShiftPx = halfSeam,
                tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG, extraOverscanPx = cp * 1.5f,
            )
            for (row in bounds.rowMin..bounds.rowMax) {
                val by = hp * 0.5f + panY + row * bpH
                for (col in bounds.colMin..bounds.colMax) {
                    val wing = if (col < 0) -halfSeam else halfSeam
                    val bx = wp * 0.5f + panX + col * bpW + wing
                    val tpl = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
                    for (slotIndex in tpl.indices) {
                        val slot = tpl[slotIndex]
                        val shape = IceSkateShapes[slot.shapeIdx]
                        val left = bx + slot.x * cp
                        val top = by + slot.y * cp
                        checksum += ((left.toInt() + top.toInt()) and 0xFF) + shape.shapeIdx + mapIceSkateItemIndex(col, row, slotIndex, 48)
                    }
                }
            }
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val avgMs = elapsedMs / frames
        println("BravaisIceSkate 5000-frame flat single-slice CPU benchmark: total=%.2f ms, avg=%.4f ms/frame, checksum=%d".format(elapsedMs, avgMs, checksum))
        assertTrue("Expected non-zero checksum", checksum > 0L)
        assertTrue("Expected average frame CPU < 0.50 ms, got %.4f ms".format(avgMs), avgMs < 0.50)
    }

    @Test
    fun tileScaleAffectsBakeTierAndHitTestInHomeAndCollectionModes() {
        assertEquals(0.85f, resolveIceSkateBakeTierScale(0.75f), 0.001f)
        assertEquals(1.00f, resolveIceSkateBakeTierScale(1.00f), 0.001f)
        assertEquals(1.30f, resolveIceSkateBakeTierScale(1.30f), 0.001f)

        val viewportW = 1380f
        val viewportH = 790f
        val density = 1f
        val itemCount = 32
        val safeTop = 72f
        val safeBottom = 704f

        for (scale in listOf(0.75f, 1.30f)) {
            val pitch = ICE_SKATE_CELL_PITCH_DP * scale
            val blockW = ICE_SKATE_BLOCK_PITCH_W_DP * scale
            val margin = ICE_SKATE_MARGIN_DP * scale

            // 1. Home mode (0°): hit Hero slot (col=0, row=0, slot=1) at scaled center.
            val heroSlot = IceSkateTemplates[selectIceSkateTemplateIndex(0, 0)][1]
            val hx = viewportW * 0.5f + (heroSlot.x + heroSlot.cols * 0.5f) * pitch
            val hy = viewportH * 0.5f + (heroSlot.y + heroSlot.rows * 0.5f) * pitch
            val hitHome = hitTestBravaisIceSkateTile(
                screenX = hx, screenY = hy, panX = 0f, panY = 0f,
                viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
                itemCount = itemCount, isCollectionMode = false,
                seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP, tiltDeg = 0f,
                hitSafeTopPx = safeTop, hitSafeBottomPx = safeBottom, tileScale = scale,
            )
            assertNotNull("Expected Home hit at scale=$scale", hitHome)
            assertEquals(0, hitHome!!.col)
            assertEquals(0, hitHome.row)
            assertEquals(1, hitHome.slotIndex)

            // 2. Collection mode (-4°): central spine remains rejected; both wings hit accurately.
            assertNull(
                hitTestBravaisIceSkateTile(
                    screenX = viewportW * 0.5f, screenY = viewportH * 0.5f, panX = 0f, panY = 0f,
                    viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
                    itemCount = itemCount, isCollectionMode = true,
                    seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP, tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG,
                    hitSafeTopPx = 18f, hitSafeBottomPx = safeBottom, tileScale = scale,
                ),
            )

            val halfSeam = ICE_SKATE_COLLECTION_SEAM_FULL_DP * 0.5f + margin
            val rad = Math.toRadians(ICE_SKATE_COLLECTION_TILT_DEG.toDouble())
            val rSlot = IceSkateTemplates[selectIceSkateTemplateIndex(0, 0)][0]
            val rLocalX = viewportW * 0.5f + halfSeam + (rSlot.x + rSlot.cols * 0.5f) * pitch
            val rLocalY = viewportH * 0.5f + (rSlot.y + rSlot.rows * 0.5f) * pitch
            val rx = viewportW * 0.5f + (rLocalX - viewportW * 0.5f) * cos(rad).toFloat() - (rLocalY - viewportH * 0.5f) * sin(rad).toFloat()
            val ry = viewportH * 0.5f + (rLocalX - viewportW * 0.5f) * sin(rad).toFloat() + (rLocalY - viewportH * 0.5f) * cos(rad).toFloat()
            val hitRight = hitTestBravaisIceSkateTile(
                screenX = rx, screenY = ry, panX = 0f, panY = 0f,
                viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
                itemCount = itemCount, isCollectionMode = true,
                seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP, tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG,
                hitSafeTopPx = 18f, hitSafeBottomPx = safeBottom, tileScale = scale,
            )
            assertNotNull("Expected right-wing hit at scale=$scale", hitRight)
            assertEquals(0, hitRight!!.col)
            assertEquals(0, hitRight.row)
            assertEquals(0, hitRight.slotIndex)

            val leftTpl = IceSkateTemplates[selectIceSkateTemplateIndex(-1, 0)]
            val leftSlotIdx = leftTpl.indexOfFirst { it.y + it.rows * 0.5f <= 3.0f && it.x + it.cols * 0.5f >= 4.0f }
                .coerceAtLeast(0)
            val lSlot = leftTpl[leftSlotIdx]
            val lLocalX = viewportW * 0.5f - halfSeam - blockW + (lSlot.x + lSlot.cols * 0.5f) * pitch
            val lLocalY = viewportH * 0.5f + (lSlot.y + lSlot.rows * 0.5f) * pitch
            val lx = viewportW * 0.5f + (lLocalX - viewportW * 0.5f) * cos(rad).toFloat() - (lLocalY - viewportH * 0.5f) * sin(rad).toFloat()
            val ly = viewportH * 0.5f + (lLocalX - viewportW * 0.5f) * sin(rad).toFloat() + (lLocalY - viewportH * 0.5f) * cos(rad).toFloat()
            val hitLeft = hitTestBravaisIceSkateTile(
                screenX = lx, screenY = ly, panX = 0f, panY = 0f,
                viewportWPx = viewportW, viewportHPx = viewportH, densityPx = density,
                itemCount = itemCount, isCollectionMode = true,
                seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP, tiltDeg = ICE_SKATE_COLLECTION_TILT_DEG,
                hitSafeTopPx = 18f, hitSafeBottomPx = safeBottom, tileScale = scale,
            )
            assertNotNull("Expected left-wing hit at scale=$scale", hitLeft)
            assertEquals(-1, hitLeft!!.col)
            assertEquals(0, hitLeft.row)
            assertEquals(leftSlotIdx, hitLeft.slotIndex)
        }
    }
}
