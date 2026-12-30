package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.geometry.Offset
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisIceSkatePhysics
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_BLOCK_COLS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_BLOCK_ROWS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.IceSkatePanBounds
import com.example.foliaspatial.p7f3a9c12.ui.spatial.IceSkateTemplates
import com.example.foliaspatial.p7f3a9c12.ui.spatial.buildFiniteWallPlan
import com.example.foliaspatial.p7f3a9c12.ui.spatial.findInfiniteWallLocatePanPx
import com.example.foliaspatial.p7f3a9c12.ui.spatial.selectIceSkateTemplateIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FiniteWallLayoutTest {

    @Test
    fun buildFiniteWallPlan_hasZeroDuplicatesAcrossCountsAndModes() {
        val counts = listOf(0, 1, 7, 12, 25, 50)
        for (isCollection in listOf(false, true)) {
            for (count in counts) {
                val plan = buildFiniteWallPlan(count, isCollection)
                assertEquals(count, plan.itemCount)
                assertEquals(isCollection, plan.isCollectionMode)
                assertEquals(count, plan.slotToItemIndex.size)

                // Verify every index 0 until count appears exactly once.
                val seen = BooleanArray(count)
                for (itemIdx in plan.slotToItemIndex.values) {
                    assertTrue(
                        "Index $itemIdx out of range for count=$count",
                        itemIdx in 0 until count,
                    )
                    assertTrue(
                        "Duplicate index $itemIdx for count=$count collection=$isCollection",
                        !seen[itemIdx],
                    )
                    seen[itemIdx] = true
                }
                for (i in 0 until count) {
                    assertTrue("Missing index $i for count=$count collection=$isCollection", seen[i])
                }

                // Double-check resolveItemIndex returns -1 on far gray filler slots.
                assertEquals(-1, plan.resolveItemIndex(100, 100, 0))
                assertEquals(-1, plan.resolveItemIndex(-100, -100, 0))

                // Verify pan bounds always satisfy min <= max.
                val cellPitch = 55.8f
                val bounds = plan.computePanBoundsPx(
                    cellPitchPx = cellPitch,
                    blockPitchWPx = cellPitch * ICE_SKATE_BLOCK_COLS,
                    blockPitchHPx = cellPitch * ICE_SKATE_BLOCK_ROWS,
                    viewportWPx = 1380f,
                    viewportHPx = 790f,
                    halfSeamShiftPx = if (isCollection) 110f else 0f,
                )
                assertTrue(
                    "Invalid X bounds for count=$count collection=$isCollection: $bounds",
                    bounds.minX <= bounds.maxX,
                )
                assertTrue(
                    "Invalid Y bounds for count=$count collection=$isCollection: $bounds",
                    bounds.minY <= bounds.maxY,
                )
            }
        }
    }

    @Test
    fun buildFiniteWallPlan_matchesTemplateSlotTraversalWithZeroDuplicates() {
        val plan = buildFiniteWallPlan(25, isCollectionMode = false)
        val countsByItem = IntArray(25)
        for (row in -4..4) {
            for (col in -4..4) {
                val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
                for (slotIndex in template.indices) {
                    val idx = plan.resolveItemIndex(col, row, slotIndex)
                    if (idx >= 0) {
                        countsByItem[idx]++
                    }
                }
            }
        }
        for (i in countsByItem.indices) {
            assertEquals("Item $i must appear exactly once", 1, countsByItem[i])
        }
    }

    @Test
    fun computeFillerShadeFactor_strictlyDecreasesWithDistance() {
        val plan = buildFiniteWallPlan(12, isCollectionMode = false)
        val insideShade = plan.computeFillerShadeFactor(
            cellX = (plan.contentMinXCell + plan.contentMaxXCell) * 0.5f,
            cellY = (plan.contentMinYCell + plan.contentMaxYCell) * 0.5f,
        )
        assertEquals(1.0f, insideShade, 1e-4f)

        val d2 = plan.computeFillerShadeFactor(plan.contentMaxXCell + 2f, 0f)
        val d6 = plan.computeFillerShadeFactor(plan.contentMaxXCell + 6f, 0f)
        val d14 = plan.computeFillerShadeFactor(plan.contentMaxXCell + 14f, 0f)
        val d30 = plan.computeFillerShadeFactor(plan.contentMaxXCell + 30f, 0f)

        assertTrue("Expected inside > d2 ($insideShade vs $d2)", insideShade > d2)
        assertTrue("Expected d2 > d6 ($d2 vs $d6)", d2 > d6)
        assertTrue("Expected d6 > d14 ($d6 vs $d14)", d6 > d14)
        assertTrue("Expected d14 > d30 ($d14 vs $d30)", d14 > d30)
        assertTrue("Expected minimum shade >= 0.08f ($d30)", d30 >= 0.08f)
    }

    @Test
    fun computeLocatePanPx_validForAllItemsAndNullOutOfRange() {
        val cellPitch = 55.8f
        val halfSeam = 110f
        for (isCollection in listOf(false, true)) {
            val plan = buildFiniteWallPlan(25, isCollectionMode = isCollection)
            assertNull(plan.computeLocatePanPx(-1, cellPitch, halfSeam))
            assertNull(plan.computeLocatePanPx(25, cellPitch, halfSeam))
            for (i in 0 until 25) {
                val pan = plan.computeLocatePanPx(i, cellPitch, halfSeam)
                assertNotNull("Expected locate pan for item $i (collection=$isCollection)", pan)
                pan!!
                val cx = plan.itemCenterCellX[i]
                val cy = plan.itemCenterCellY[i]
                val wingShift = if (!isCollection) 0f else if (cx < 0f) -halfSeam else halfSeam
                assertEquals(0f, pan.x + cx * cellPitch + wingShift, 1e-3f)
                assertEquals(0f, pan.y + cy * cellPitch, 1e-3f)
            }
        }
    }

    @Test
    fun findInfiniteWallLocatePanPx_returnsValidOffsets() {
        val cellPitch = 55.8f
        val blockW = cellPitch * ICE_SKATE_BLOCK_COLS
        val blockH = cellPitch * ICE_SKATE_BLOCK_ROWS
        val homePan = findInfiniteWallLocatePanPx(
            itemIndex = 3,
            itemCount = 20,
            isCollectionMode = false,
            cellPitchPx = cellPitch,
            blockPitchWPx = blockW,
            blockPitchHPx = blockH,
            halfSeamShiftPx = 0f,
        )
        assertNotNull(homePan)

        val colPan = findInfiniteWallLocatePanPx(
            itemIndex = 5,
            itemCount = 20,
            isCollectionMode = true,
            cellPitchPx = cellPitch,
            blockPitchWPx = blockW,
            blockPitchHPx = blockH,
            halfSeamShiftPx = 110f,
        )
        assertNotNull(colPan)

        assertNull(
            findInfiniteWallLocatePanPx(
                itemIndex = -1,
                itemCount = 20,
                isCollectionMode = false,
                cellPitchPx = cellPitch,
                blockPitchWPx = blockW,
                blockPitchHPx = blockH,
                halfSeamShiftPx = 0f,
            ),
        )
        assertNull(
            findInfiniteWallLocatePanPx(
                itemIndex = 20,
                itemCount = 20,
                isCollectionMode = false,
                cellPitchPx = cellPitch,
                blockPitchWPx = blockW,
                blockPitchHPx = blockH,
                halfSeamShiftPx = 0f,
            ),
        )
    }

    @Test
    fun iceSkatePhysics_clampsAnimateToSnapToAndFlingInsidePanBounds() {
        val bounds = IceSkatePanBounds(minX = -200f, maxX = 200f, minY = -150f, maxY = 150f)
        val physics = BravaisIceSkatePhysics(Offset.Zero).apply {
            panBounds = bounds
        }

        // snapTo clamps immediately
        physics.snapTo(Offset(999f, -999f))
        assertEquals(200f, physics.renderPanState.value.x, 1e-3f)
        assertEquals(-150f, physics.renderPanState.value.y, 1e-3f)

        // animateTo clamps target
        physics.animateTo(Offset(-800f, 700f), durationMs = 120L)
        var tMs = 0L
        repeat(20) {
            tMs += 16L
            physics.stepFrame(0.016f, tMs)
        }
        assertEquals(-200f, physics.renderPanState.value.x, 1e-2f)
        assertEquals(150f, physics.renderPanState.value.y, 1e-2f)

        // Strong fling smoothly damps and settles back inside bounds
        physics.snapTo(Offset.Zero, nowMs = tMs)
        physics.injectScrollImpulse(Offset(3f, -3f), nowMs = tMs)
        repeat(180) {
            tMs += 16L
            physics.stepFrame(0.016f, tMs)
        }
        val settled = physics.renderPanState.value
        assertTrue(
            "Expected X settled inside bounds [${bounds.minX}, ${bounds.maxX}], got ${settled.x}",
            settled.x in (bounds.minX - 1f)..(bounds.maxX + 1f),
        )
        assertTrue(
            "Expected Y settled inside bounds [${bounds.minY}, ${bounds.maxY}], got ${settled.y}",
            settled.y in (bounds.minY - 1f)..(bounds.maxY + 1f),
        )
        assertTrue("Velocity should settle near zero", abs(physics.currentVelocity.x) < 60f)
    }
}
