package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BravaisBlockReflowsTest {

    private fun assertExact96CellCover(
        slots: Array<BravaisCellSlot>,
        expandedSlot: Int?,
        contextLabel: String,
    ) {
        assertEquals("$contextLabel: expected 12 slots", BRAVAIS_SLOTS_PER_BLOCK, slots.size)
        val grid = IntArray(BRAVAIS_BLOCK_COLS * BRAVAIS_BLOCK_ROWS) { -1 }
        var totalArea = 0

        for (slotIdx in slots.indices) {
            val slot = slots[slotIdx]
            assertTrue(
                "$contextLabel slot $slotIdx out of X bounds: $slot",
                slot.x >= 0 && slot.cols > 0 && slot.x + slot.cols <= BRAVAIS_BLOCK_COLS,
            )
            assertTrue(
                "$contextLabel slot $slotIdx out of Y bounds: $slot",
                slot.y >= 0 && slot.rows > 0 && slot.y + slot.rows <= BRAVAIS_BLOCK_ROWS,
            )
            assertTrue(
                "$contextLabel slot $slotIdx shape ${slot.cols}x${slot.rows} missing from IceSkateShapes",
                findIceSkateShapeIndex(slot.cols, slot.rows) >= 0,
            )
            if (expandedSlot != null && slotIdx == expandedSlot) {
                assertEquals("$contextLabel expanded slot $slotIdx cols", BRAVAIS_EXPANDED_COLS, slot.cols)
                assertEquals("$contextLabel expanded slot $slotIdx rows", BRAVAIS_EXPANDED_ROWS, slot.rows)
            }
            for (dy in 0 until slot.rows) {
                for (dx in 0 until slot.cols) {
                    val cellIdx = (slot.y + dy) * BRAVAIS_BLOCK_COLS + (slot.x + dx)
                    assertEquals(
                        "$contextLabel overlap at (${slot.x + dx}, ${slot.y + dy}) between slot ${grid[cellIdx]} and $slotIdx",
                        -1,
                        grid[cellIdx],
                    )
                    grid[cellIdx] = slotIdx
                    totalArea++
                }
            }
        }
        assertEquals("$contextLabel: expected exact 96-cell cover", 96, totalArea)
        for (i in grid.indices) {
            assertTrue("$contextLabel: uncovered gap at cell index $i", grid[i] >= 0)
        }
    }

    @Test
    fun all48BlockReflowLayoutsAreExact96CellCoversWith6x6ExpandedSlot() {
        assertEquals(BRAVAIS_BASE_TEMPLATE_COUNT, BRAVAIS_BASE_TEMPLATES.size)
        assertEquals(BRAVAIS_BASE_TEMPLATE_COUNT, BLOCK_REFLOWS.size)
        assertEquals(13, IceSkateShapes.size)
        assertTrue("6×6 shape must be indexed", findIceSkateShapeIndex(6, 6) >= 0)
        assertTrue("2×6 shape must be indexed", findIceSkateShapeIndex(2, 6) >= 0)

        for (tIdx in 0 until BRAVAIS_BASE_TEMPLATE_COUNT) {
            assertExact96CellCover(
                slots = BRAVAIS_BASE_TEMPLATES[tIdx],
                expandedSlot = null,
                contextLabel = "BASE_TEMPLATE[$tIdx]",
            )
            val perSlot = BLOCK_REFLOWS[tIdx]
            assertEquals("Variant $tIdx must have 12 reflow tables", BRAVAIS_SLOTS_PER_BLOCK, perSlot.size)
            for (expSlot in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
                assertExact96CellCover(
                    slots = perSlot[expSlot],
                    expandedSlot = expSlot,
                    contextLabel = "BLOCK_REFLOWS[$tIdx][$expSlot]",
                )
            }
        }
    }

    @Test
    fun all16OrientedReflectionsPreserveExactCoverAndIceSkateTemplateAlignment() {
        assertEquals(BRAVAIS_ORIENTATION_COUNT, ORIENTED_BASE_TEMPLATES.size)
        assertEquals(BRAVAIS_ORIENTATION_COUNT, ORIENTED_REFLOWS.size)
        assertEquals(BRAVAIS_ORIENTATION_COUNT, IceSkateTemplates.size)

        // Block (0, 0) must resolve to orientation 0 (Variant 0 identity).
        assertEquals(0, getBravaisBlockOrientation(0, 0))
        assertEquals(0, selectIceSkateTemplateIndex(0, 0))

        for (orientIdx in 0 until BRAVAIS_ORIENTATION_COUNT) {
            val baseSlots = ORIENTED_BASE_TEMPLATES[orientIdx]
            val canvasSlots = IceSkateTemplates[orientIdx]
            assertExact96CellCover(baseSlots, expandedSlot = null, contextLabel = "ORIENTED_BASE[$orientIdx]")
            assertEquals("Slot count mismatch at orient $orientIdx", baseSlots.size, canvasSlots.size)

            for (sIdx in baseSlots.indices) {
                val b = baseSlots[sIdx]
                val c = canvasSlots[sIdx]
                assertEquals("Orient $orientIdx slot $sIdx x mismatch", b.x, c.x)
                assertEquals("Orient $orientIdx slot $sIdx y mismatch", b.y, c.y)
                assertEquals("Orient $orientIdx slot $sIdx cols mismatch", b.cols, c.cols)
                assertEquals("Orient $orientIdx slot $sIdx rows mismatch", b.rows, c.rows)
                assertEquals(
                    "Orient $orientIdx slot $sIdx shapeIdx mismatch",
                    findIceSkateShapeIndex(b.cols, b.rows),
                    c.shapeIdx,
                )
            }

            for (expSlot in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
                assertExact96CellCover(
                    slots = ORIENTED_REFLOWS[orientIdx][expSlot],
                    expandedSlot = expSlot,
                    contextLabel = "ORIENTED_REFLOWS[$orientIdx][$expSlot]",
                )
            }
        }

        // Verify coordinate hash maps all blocks into 0..15 and matches IceSkateTemplates selection.
        for (row in -6..6) {
            for (col in -6..6) {
                val orient = getBravaisBlockOrientation(col, row)
                assertTrue("Orientation out of range: $orient", orient in 0 until BRAVAIS_ORIENTATION_COUNT)
                assertEquals(orient, selectIceSkateTemplateIndex(col, row))
                assertNotNull(getBravaisBlockReflow(col, row, 5))
            }
        }
    }

    @Test
    fun sampleWallReflowCurveIsStrictlyMonotonicZeroOvershootAndMatchesSettleDuration() {
        assertEquals(0f, sampleWallReflowCurve(-10f), 1e-6f)
        assertEquals(0f, sampleWallReflowCurve(0f), 1e-6f)
        assertEquals(1f, sampleWallReflowCurve(BRAVAIS_REFLOW_MS), 1e-6f)
        assertEquals(1f, sampleWallReflowCurve(BRAVAIS_REFLOW_MS + 250f), 1e-6f)

        var prev = 0f
        for (ms in 1..649) {
            val v = sampleWallReflowCurve(ms.toFloat())
            assertTrue("Expected monotonic curve at ${ms}ms: $v < $prev", v >= prev)
            assertTrue("Expected zero overshoot (<= 1.001f) at ${ms}ms, got $v", v <= 1.001f)
            if (ms in 10..400) {
                assertTrue("Expected strictly increasing progress during active flight at ${ms}ms", v > prev)
            }
            prev = v
        }
        // Spring (k=300, d=34) reaches >80% by ~180ms and >98% by ~380ms.
        assertTrue("Expected brisk initial launch > 0.75 at 180ms", sampleWallReflowCurve(180f) > 0.75f)
        assertTrue("Expected near-settled > 0.97 at 380ms", sampleWallReflowCurve(380f) > 0.97f)
    }

    @Test
    fun reflowControllerSupportsMidFlightInterruptionCrossBlockSwitchAndHitTestPriority() {
        val controller = BravaisBlockReflowController()
        val rect4 = FloatArray(4)

        // Expand slot 6 (small 2×2 in block (0,0)) -> 6×6
        controller.expand(blockCol = 0, blockRow = 0, slotIndex = 6, itemIndex = 10, nowMs = 1000L)
        assertTrue(controller.isAnimatingState.value)
        assertTrue(controller.primary.active)
        assertEquals(6, controller.primary.targetExpandedSlot)

        // Sample mid-flight at +120ms, then interrupt by collapsing: starting rect must match live rect (zero jump!)
        controller.stepFrame(1120L)
        controller.primary.sampleSlotCellRect(6, 1120L, rect4)
        val midX = rect4[0]
        val midCols = rect4[2]
        assertTrue("Expected intermediate width between 2 and 6, got $midCols", midCols > 2.2f && midCols < 5.9f)

        controller.collapse(nowMs = 1120L)
        controller.primary.sampleSlotCellRect(6, 1120L, rect4)
        assertEquals("Mid-flight collapse must start seamlessly at live X", midX, rect4[0], 1e-4f)
        assertEquals("Mid-flight collapse must start seamlessly at live cols", midCols, rect4[2], 1e-4f)

        // Expand block (0,0) slot 1 then switch directly to block (1,0) slot 0 -> simultaneous retiring + primary!
        controller.expand(blockCol = 0, blockRow = 0, slotIndex = 1, itemIndex = 2, nowMs = 2000L)
        controller.stepFrame(2400L)
        controller.expand(blockCol = 1, blockRow = 0, slotIndex = 0, itemIndex = 7, nowMs = 2400L)
        assertTrue("Previous block should move to retiring channel", controller.retiring.active)
        assertEquals(0, controller.retiring.blockCol)
        assertEquals(-1, controller.retiring.targetExpandedSlot)
        assertTrue("New block should be active in primary channel", controller.primary.active)
        assertEquals(1, controller.primary.blockCol)
        assertEquals(0, controller.primary.targetExpandedSlot)

        // After 650ms, retiring completes & clears while primary stays settled in expanded 6×6 state.
        val stillRunning = controller.stepFrame(2400L + 655L)
        assertFalse("Animation ticker should stop once settled", stillRunning)
        assertFalse("Retiring channel should be cleared after collapse", controller.retiring.active)
        assertTrue("Primary channel must stay active holding settled 6×6 layout", controller.primary.active)
        controller.primary.sampleSlotCellRect(0, 3100L, rect4)
        assertEquals(6f, rect4[2], 1e-4f)
        assertEquals(6f, rect4[3], 1e-4f)

        // Verify hitTestBravaisIceSkateTile hits the expanded 6×6 region cleanly!
        val orient10 = getBravaisBlockOrientation(1, 0)
        val exp6x6 = ORIENTED_REFLOWS[orient10][0][0]
        val localRect = computeBravaisSlotLocalRectPx(
            blockCol = 1,
            blockRow = 0,
            cellX = exp6x6.x.toFloat(),
            cellY = exp6x6.y.toFloat(),
            cellCols = exp6x6.cols.toFloat(),
            cellRows = exp6x6.rows.toFloat(),
            panX = 0f,
            panY = 0f,
            viewportWPx = 1760f,
            viewportHPx = 1020f,
            densityPx = 1f,
            isCollectionMode = false,
            seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP,
            tileScale = 1f,
        )
        val hit = hitTestBravaisIceSkateTile(
            screenX = localRect.left + localRect.width * 0.5f,
            screenY = localRect.top + localRect.height * 0.5f,
            panX = 0f,
            panY = 0f,
            viewportWPx = 1760f,
            viewportHPx = 1020f,
            densityPx = 1f,
            itemCount = 32,
            isCollectionMode = false,
            seamWidthDp = ICE_SKATE_COLLECTION_SEAM_FULL_DP,
            tiltDeg = 0f,
            hitSafeTopPx = 0f,
            hitSafeBottomPx = 1020f,
            reflowController = controller,
            reflowNowMs = 3100L,
        )
        assertNotNull("Expected hit on expanded 6×6 card in block (1,0)", hit)
        assertEquals(1, hit!!.col)
        assertEquals(0, hit.row)
        assertEquals(0, hit.slotIndex)
    }

    @Test
    fun stageReturnLiftIn_topLeftStartsAt0msOvershootsAround300msSettlesAt420msAndBottomRightLags340ms() {
        val pitch = 60f
        val liftPx = STAGE_RETURN_LIFT_DP // density=1, scale=1 => 90px

        // Top-left tile (dx = 0, dy = 0): delay = 0ms
        val tlAt0 = computeStageReturnLiftInTilePhase(0f, 0f, 0f, 0f, 0f, pitch, liftPx)
        assertFalse("Top-left tile should be invisible at t=0ms", tlAt0.visible)
        assertEquals(0f, tlAt0.alpha, 1e-4f)
        assertEquals(WALL_WAVE_MIN_SCALE, tlAt0.scale, 1e-4f)
        assertEquals(-liftPx, tlAt0.offsetYPx, 1e-4f)

        val tlAt12 = computeStageReturnLiftInTilePhase(12f, 0f, 0f, 0f, 0f, pitch, liftPx)
        assertTrue("Top-left tile should start immediately with 0ms delay", tlAt12.visible)
        assertTrue("Top-left tile should be incoming", tlAt12.isIncoming)
        assertTrue("Top-left tile should have lifted partway from -90px", tlAt12.offsetYPx > -liftPx)

        // Around t ~ 300ms (u ~ 0.714), cubic-bezier(0.2, 0.9, 0.3, 1.04) exhibits subtle overshoot (> 1.0 scale, > 0 offsetY)
        val tlAt300 = computeStageReturnLiftInTilePhase(300f, 0f, 0f, 0f, 0f, pitch, liftPx)
        assertTrue("Expected subtle scale overshoot > 1.0 around 300ms, got ${tlAt300.scale}", tlAt300.scale > 1.0f)
        assertTrue("Expected subtle offsetY overshoot > 0 around 300ms, got ${tlAt300.offsetYPx}", tlAt300.offsetYPx > 0f)

        // Settles cleanly at 420ms
        val tlAt420 = computeStageReturnLiftInTilePhase(STAGE_RETURN_IN_MS, 0f, 0f, 0f, 0f, pitch, liftPx)
        assertTrue(tlAt420.visible)
        assertEquals(1f, tlAt420.scale, 1e-4f)
        assertEquals(0f, tlAt420.offsetYPx, 1e-4f)
        assertEquals(1f, tlAt420.alpha, 1e-4f)

        // Far bottom-right tile (Manhattan distance >= 12 cells => delay capped at 340ms)
        val brAt339 = computeStageReturnLiftInTilePhase(339f, 900f, 600f, 0f, 0f, pitch, liftPx)
        assertFalse("Bottom-right tile should still wait up to 340ms lag", brAt339.visible)

        val brAt355 = computeStageReturnLiftInTilePhase(355f, 900f, 600f, 0f, 0f, pitch, liftPx)
        assertTrue("Bottom-right tile should begin lifting in right after 340ms", brAt355.visible)
        assertTrue("Bottom-right tile should still be below scale 1.0 at 355ms", brAt355.scale < 1.0f)

        // All tiles settled at 760ms (340 + 420)
        assertEquals(760f, STAGE_RETURN_TOTAL_MS, 1e-4f)
        val brAt760 = computeStageReturnLiftInTilePhase(STAGE_RETURN_TOTAL_MS, 900f, 600f, 0f, 0f, pitch, liftPx)
        assertTrue(brAt760.visible)
        assertEquals(1f, brAt760.scale, 1e-4f)
        assertEquals(0f, brAt760.offsetYPx, 1e-4f)
        assertEquals(1f, brAt760.alpha, 1e-4f)
    }

    @Test
    fun expandedMagneticPeelPoseLiftsFromTopLeftSettlesFlushAndReversesSmoothlyOnCollapse() {
        // Expand start: flat at wall plane (z = 0, 0 deg tilt)
        val exp0 = computeExpandedMagneticPeelPose(0f, isCollapsing = false)
        assertEquals(0f, exp0.zLiftDp, 1e-4f)
        assertEquals(0f, exp0.rotationXDeg, 1e-4f)
        assertEquals(0f, exp0.rotationYDeg, 1e-4f)
        assertEquals(0f, exp0.peelFactor, 1e-4f)
        assertEquals(0f, exp0.shadowFactor, 1e-4f)

        // Expand peak (~145ms): hinged near bottom-right (zero inward shrinking!) while top-left leads forward
        val expPeak = computeExpandedMagneticPeelPose(145f, isCollapsing = false)
        assertTrue("Expected bottom-right hinge pivot >= 0.85 so bottom-right never shrinks inward", expPeak.pivotX >= 0.85f && expPeak.pivotY >= 0.85f)
        assertTrue("Expected brisk Z lift > 14dp at 145ms, got ${expPeak.zLiftDp}", expPeak.zLiftDp > 14f)
        assertTrue("Expected negative rotationX (top closer) at peel peak, got ${expPeak.rotationXDeg}", expPeak.rotationXDeg < -3.0f)
        assertTrue("Expected positive rotationY (left closer) at peel peak, got ${expPeak.rotationYDeg}", expPeak.rotationYDeg > 3.0f)

        // Expand settled (450ms+): snapped flush at full Z lift with zero tilt
        val expSettled = computeExpandedMagneticPeelPose(BRAVAIS_MAGNETIC_PEEL_DURATION_MS, isCollapsing = false)
        assertEquals(BRAVAIS_MAGNETIC_LIFT_Z_DP, expSettled.zLiftDp, 0.05f)
        assertEquals(0f, expSettled.rotationXDeg, 1e-4f)
        assertEquals(0f, expSettled.rotationYDeg, 1e-4f)
        assertEquals(1f, expSettled.shadowFactor, 0.01f)

        // Collapse start (0ms): begins at full lifted Z with zero jump
        val col0 = computeExpandedMagneticPeelPose(0f, isCollapsing = true)
        assertEquals(BRAVAIS_MAGNETIC_LIFT_Z_DP, col0.zLiftDp, 1e-4f)
        assertEquals(0f, col0.rotationXDeg, 1e-4f)
        assertEquals(0f, col0.rotationYDeg, 1e-4f)

        // Collapse mid-flight (~180ms): reverse peel with same bottom-right hinge, reverse sheen
        val colMid = computeExpandedMagneticPeelPose(180f, isCollapsing = true)
        assertTrue("Expected Z lift dropping below 12dp by 180ms, got ${colMid.zLiftDp}", colMid.zLiftDp in 0.5f..12f)
        assertTrue("Expected negative rotationX during reverse collapse peel, got ${colMid.rotationXDeg}", colMid.rotationXDeg < -2.2f)
        assertTrue("Expected positive rotationY during reverse collapse peel, got ${colMid.rotationYDeg}", colMid.rotationYDeg > 2.2f)

        // Collapse settled (649ms): lands cleanly flush back at z = 0dp, 0 deg tilt
        val colEnd = computeExpandedMagneticPeelPose(BRAVAIS_REFLOW_MS, isCollapsing = true)
        assertEquals(0f, colEnd.zLiftDp, 1e-4f)
        assertEquals(0f, colEnd.rotationXDeg, 1e-4f)
        assertEquals(0f, colEnd.rotationYDeg, 1e-4f)
        assertEquals(0f, colEnd.shadowFactor, 1e-4f)

        // Mid-flight interruption continuity: collapsing at 50% lift starts cleanly from 50% Z with zero jump!
        val controller = BravaisBlockReflowController()
        controller.expand(blockCol = 0, blockRow = 0, slotIndex = 1, itemIndex = 3, nowMs = 1000L)
        assertNotNull(controller.activeMagneticCardState.value)
        controller.stepFrame(1080L)
        val liftBeforeInterrupt = controller.samplePrimaryMagneticLiftDp(1080L)
        assertTrue("Expected partial Z lift at 80ms", liftBeforeInterrupt in 2f..21f)

        controller.collapse(nowMs = 1080L)
        assertEquals(
            "Mid-flight collapse must keep exact live Z lift with zero jump",
            liftBeforeInterrupt,
            controller.samplePrimaryMagneticLiftDp(1080L),
            0.05f,
        )
        assertNotNull("Magnetic 3D overlay must stay mounted during reverse collapse flight", controller.activeMagneticCardState.value)
        assertEquals(null, controller.expandedBlockState.value)

        // Settling collapse clears activeMagneticCardState to 0 idle SpaceRenderNodes!
        controller.stepFrame(1080L + 660L)
        assertEquals(null, controller.activeMagneticCardState.value)
        assertEquals(0f, controller.samplePrimaryMagneticLiftDp(1080L + 660L), 1e-4f)
    }
}
