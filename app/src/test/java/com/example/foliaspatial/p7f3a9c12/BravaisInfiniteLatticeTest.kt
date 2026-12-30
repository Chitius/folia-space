package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisShapePool
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CollectionSeamCollapsedWidth
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CollectionSeamFullWidth
import com.example.foliaspatial.p7f3a9c12.ui.spatial.extractPrimaryAuthSignature
import com.example.foliaspatial.p7f3a9c12.ui.spatial.shouldAutoSubmitExtractedCookie
import com.example.foliaspatial.p7f3a9c12.ui.spatial.OffscreenSpineSide
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisTileBakeSpec
import com.example.foliaspatial.p7f3a9c12.ui.spatial.VerticalTitleSegment
import com.example.foliaspatial.p7f3a9c12.ui.spatial.VisibleTileCandidate
import com.example.foliaspatial.p7f3a9c12.ui.spatial.buildHorizontalFadeStopPositions
import com.example.foliaspatial.p7f3a9c12.ui.spatial.buildTileBakeCacheKey
import com.example.foliaspatial.p7f3a9c12.ui.spatial.buildVerticalFadeStopPositions
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeCollectionSpineVerticalAlpha
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeFeatheredTileAlpha
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeHorizontalEdgeFadeAlpha
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computePreReservedHoverScale
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRadialConvexDomeZ
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRotatedTileScreenBounds
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileHorizontalFadeSpan
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileMinInsetPx
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileVerticalFadeSpan
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeUniformPopScale
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeVerticalEdgeFadeAlpha
import com.example.foliaspatial.p7f3a9c12.ui.spatial.formatCollectionTrackBadge
import com.example.foliaspatial.p7f3a9c12.ui.spatial.mapToroidalItemIndex
import com.example.foliaspatial.p7f3a9c12.ui.spatial.posMod
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveEdgeFadeMode
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveOffscreenSpineSide
import com.example.foliaspatial.p7f3a9c12.ui.spatial.selectBlockTemplateIndex
import com.example.foliaspatial.p7f3a9c12.ui.spatial.tokenizeVerticalEditorialTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BravaisInfiniteLatticeTest {

    @Test
    fun loginCookieBaselineGuardAndCollapsedSpineMetricsWork() {
        val oldSig = extractPrimaryAuthSignature(
            QrLoginPlatform.NETEASE,
            mapOf("MUSIC_U" to "12345678901234567890"),
            isReady = true,
        )
        val sameSig = extractPrimaryAuthSignature(
            QrLoginPlatform.NETEASE,
            mapOf("MUSIC_U" to "12345678901234567890"),
            isReady = true,
        )
        val newSig = extractPrimaryAuthSignature(
            QrLoginPlatform.NETEASE,
            mapOf("MUSIC_U" to "abcdefabcdefabcdefab"),
            isReady = true,
        )
        assertEquals(false, shouldAutoSubmitExtractedCookie(true, sameSig, oldSig))
        assertEquals(true, shouldAutoSubmitExtractedCookie(true, newSig, oldSig))
        assertEquals(true, shouldAutoSubmitExtractedCookie(true, newSig, ""))
        assertEquals(false, shouldAutoSubmitExtractedCookie(false, "", ""))

        assertEquals(216f, CollectionSeamFullWidth.value, 0.01f)
        assertEquals(52f, CollectionSeamCollapsedWidth.value, 0.01f)
        assertEquals(-82f, (CollectionSeamCollapsedWidth.value - CollectionSeamFullWidth.value) * 0.5f, 0.01f)
    }

    @Test
    fun posModAlwaysReturnsNonNegativeInRange() {
        for (v in -100..100) {
            val r = posMod(v, 4)
            assertTrue("posMod($v, 4) = $r out of range", r in 0 until 4)
            val r2 = posMod(v, 24)
            assertTrue("posMod($v, 24) = $r2 out of range", r2 in 0 until 24)
        }
        assertEquals(0, posMod(-5, 0))
    }

    @Test
    fun selectBlockTemplateIndexDiffersAcrossImmediateNeighbors() {
        for (row in -5..5) {
            for (col in -5..5) {
                val here = selectBlockTemplateIndex(col, row, 4)
                val right = selectBlockTemplateIndex(col + 1, row, 4)
                val down = selectBlockTemplateIndex(col, row + 1, 4)
                assertNotEquals("Horizontal neighbors ($col,$row) share template $here", here, right)
                assertNotEquals("Vertical neighbors ($col,$row) share template $here", here, down)
            }
        }
    }

    @Test
    fun mapToroidalItemIndexCoversEveryItemWithoutOutOfBounds() {
        assertEquals(-1, mapToroidalItemIndex(0, 0, 0, 0))
        val itemCount = 29
        val seen = mutableSetOf<Int>()
        for (row in -3..3) {
            for (col in -3..3) {
                for (slot in 0 until 12) {
                    val idx = mapToroidalItemIndex(col, row, slot, itemCount)
                    assertTrue("Index $idx out of bounds for count=$itemCount", idx in 0 until itemCount)
                    seen.add(idx)
                }
            }
        }
        assertEquals("Expected all $itemCount items covered across lattice", itemCount, seen.size)
    }

    @Test
    fun formatCollectionTrackBadgePadsCorrectly() {
        assertEquals("01", formatCollectionTrackBadge(0, 29))
        assertEquals("09", formatCollectionTrackBadge(8, 29))
        assertEquals("29", formatCollectionTrackBadge(28, 29))
        assertEquals("001", formatCollectionTrackBadge(0, 120))
        assertEquals("100", formatCollectionTrackBadge(99, 120))
    }

    @Test
    fun tokenizeVerticalEditorialTitleKeepsCjkUprightAndRotatesAsciiRuns() {
        val segments = tokenizeVerticalEditorialTitle("每日推荐2019-03-20 今天的纯音很好听")
        assertEquals(VerticalTitleSegment.UprightChar("每"), segments[0])
        assertEquals(VerticalTitleSegment.UprightChar("日"), segments[1])
        assertEquals(VerticalTitleSegment.UprightChar("推"), segments[2])
        assertEquals(VerticalTitleSegment.UprightChar("荐"), segments[3])
        assertEquals(VerticalTitleSegment.RotatedRun("2019-03-20"), segments[4])
        assertEquals(VerticalTitleSegment.UprightChar("今"), segments[5])
        assertEquals(VerticalTitleSegment.UprightChar("听"), segments.last())
    }

    @Test
    fun computeUniformPopScaleBoundsPerEdgeOverhangBelowGap() {
        val smallTileDp = 140f
        val heroTileDp = 440f
        val smallScale = computeUniformPopScale(smallTileDp, overhangTotalDp = 11f)
        val heroScale = computeUniformPopScale(heroTileDp, overhangTotalDp = 11f)
        val smallPerSide = (smallTileDp * (smallScale - 1f)) / 2f
        val heroPerSide = (heroTileDp * (heroScale - 1f)) / 2f
        assertTrue("small per-side overhang $smallPerSide exceeds 8dp gap", smallPerSide < 8f)
        assertTrue("hero per-side overhang $heroPerSide exceeds 8dp gap", heroPerSide < 8f)
        assertTrue("small tile should expand more proportionally than hero", smallScale > heroScale)
    }

    @Test
    fun preReservedHoverScaleStaysStrictlyInsideZeroGapOuterSlot() {
        val margin = 4f
        val guard = 0.45f
        val allExtentsDp = listOf(2, 3, 4, 6).map { cells ->
            val outer = cells * 74f
            outer - margin * 2f to outer
        }
        for ((inner, outer) in allExtentsDp) {
            val scale = computePreReservedHoverScale(inner, marginPerSideDp = margin, guardDp = guard)
            val expanded = inner * scale
            assertTrue("Expected expansion > inner ($expanded vs $inner)", expanded > inner)
            assertTrue("Expected expansion strictly < outer ($expanded vs $outer)", expanded < outer)
            val clearancePerSide = (outer - expanded) / 2f
            assertEquals(guard, clearancePerSide, 0.01f)
        }
    }

    @Test
    fun toroidal4x4BlockRecyclingHasZeroCollisionsAndMatchingTemplates() {
        for (baseRow in listOf(-6, -1, 0, 5)) {
            for (baseCol in listOf(-10, -2, 0, 7)) {
                val keys = mutableSetOf<Pair<Int, Int>>()
                for (r in baseRow until baseRow + 4) {
                    for (c in baseCol until baseCol + 4) {
                        val mc = posMod(c, 4)
                        val mr = posMod(r, 4)
                        assertTrue("Duplicate toroidal key ($mc, $mr) in 4x4 window", keys.add(mc to mr))
                        assertEquals(
                            "Template mismatch for ($c,$r) vs ($mc,$mr)",
                            selectBlockTemplateIndex(c, r, 4),
                            selectBlockTemplateIndex(mc, mr, 4),
                        )
                    }
                }
                assertEquals(16, keys.size)
            }
        }
    }

    @Test
    fun featheredBoundaryMathCullsTruncatedTilesAndFadesEdgesSmoothly() {
        val safeL = 18f
        val safeT = 76f
        val safeR = 1742f
        val safeB = 928f
        val feather = 136f

        // Centered tile: fully opaque 1.0f
        val centerInset = computeTileMinInsetPx(
            tileLeftPx = 600f, tileTopPx = 350f, tileWidthPx = 220f, tileHeightPx = 180f,
            safeLeftPx = safeL, safeTopPx = safeT, safeRightPx = safeR, safeBottomPx = safeB,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        assertTrue("Expected positive center inset >= feather, got $centerInset", centerInset >= feather)
        assertEquals(1f, computeFeatheredTileAlpha(centerInset, feather), 0.0001f)

        // Near-edge tile: strictly between minVisibleAlpha and 1.0f, monotonic as inset grows
        val nearInsetA = computeTileMinInsetPx(
            tileLeftPx = 30f, tileTopPx = 350f, tileWidthPx = 140f, tileHeightPx = 140f,
            safeLeftPx = safeL, safeTopPx = safeT, safeRightPx = safeR, safeBottomPx = safeB,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        val nearInsetB = computeTileMinInsetPx(
            tileLeftPx = 90f, tileTopPx = 350f, tileWidthPx = 140f, tileHeightPx = 140f,
            safeLeftPx = safeL, safeTopPx = safeT, safeRightPx = safeR, safeBottomPx = safeB,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        val alphaA = computeFeatheredTileAlpha(nearInsetA, feather)
        val alphaB = computeFeatheredTileAlpha(nearInsetB, feather)
        assertTrue("alphaA ($alphaA) should be semi-transparent", alphaA > 0.16f && alphaA < 1f)
        assertTrue("alphaB ($alphaB) should be brighter than alphaA ($alphaA)", alphaB > alphaA)

        // Straddling left edge: negative inset -> culled (0f)
        val cutInset = computeTileMinInsetPx(
            tileLeftPx = 10f, tileTopPx = 350f, tileWidthPx = 140f, tileHeightPx = 140f,
            safeLeftPx = safeL, safeTopPx = safeT, safeRightPx = safeR, safeBottomPx = safeB,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        assertTrue("Straddling tile should have negative inset, got $cutInset", cutInset < 0f)
        assertEquals(0f, computeFeatheredTileAlpha(cutInset, feather), 0.0001f)

        // Horizontal-only 渐隐: a center tile straddling safeTop stays fully visible (alpha = 1.0f)
        val topStraddleHorizontalInset = computeTileMinInsetPx(
            tileLeftPx = 600f, tileTopPx = 20f, tileWidthPx = 220f, tileHeightPx = 180f,
            safeLeftPx = safeL, safeTopPx = safeT, safeRightPx = safeR, safeBottomPx = safeB,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f, horizontalOnly = true,
        )
        assertTrue("Top-straddling center tile must stay uncut in horizontal-only mode ($topStraddleHorizontalInset)", topStraddleHorizontalInset >= feather)
        assertEquals(1f, computeFeatheredTileAlpha(topStraddleHorizontalInset, feather), 0.0001f)

        // Tilted -4° tile close to top safe edge gets culled ONLY when horizontalOnly = false
        val tiltedInset = computeTileMinInsetPx(
            tileLeftPx = 1500f, tileTopPx = 80f, tileWidthPx = 180f, tileHeightPx = 140f,
            safeLeftPx = safeL, safeTopPx = safeT, safeRightPx = safeR, safeBottomPx = safeB,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = -4f, horizontalOnly = false,
        )
        assertTrue("Rotated -4 deg top-right corner should cross safeTop ($tiltedInset)", tiltedInset < 0f)
    }

    @Test
    fun extremeHorizontalPanIndicesRemainValid() {
        for (col in listOf(-50_000, -1000, -50, 0, 50, 1000, 50_000)) {
            val tpl = selectBlockTemplateIndex(col, 0, 4)
            assertTrue("template index $tpl invalid for col=$col", tpl in 0 until 4)
            val idx = mapToroidalItemIndex(col, 0, 5, 29)
            assertTrue("item index $idx invalid for col=$col", idx in 0 until 29)
        }
    }

    @Test
    fun playbackOrderModeCyclesThroughAllThreeStates() {
        assertEquals(PlaybackOrderMode.SHUFFLE, PlaybackOrderMode.SEQUENTIAL.next())
        assertEquals(PlaybackOrderMode.REPEAT_ONE, PlaybackOrderMode.SHUFFLE.next())
        assertEquals(PlaybackOrderMode.SEQUENTIAL, PlaybackOrderMode.REPEAT_ONE.next())
    }

    @Test
    fun radialConvexDomePeaksAtCenterTapersMonotonicallyAndNeverGoesNegative() {
        val cx = 880f
        val cy = 510f
        val rx = 1760f * 0.42f
        val ry = 852f * 0.52f

        val centerZ = computeRadialConvexDomeZ(cx, cy, cx, cy, rx, ry)
        assertEquals(68f, centerZ, 0.01f)

        val midZ = computeRadialConvexDomeZ(1100f, cy, cx, cy, rx, ry)
        assertTrue("midZ ($midZ) should be strictly between 0 and 68", midZ > 0f && midZ < 68f)

        val outerZ = computeRadialConvexDomeZ(1700f, cy, cx, cy, rx, ry)
        assertTrue("outerZ ($outerZ) should be >= 0 and < midZ ($midZ)", outerZ >= 0f && outerZ < midZ)

        val farZ = computeRadialConvexDomeZ(-5000f, cy, cx, cy, rx, ry)
        assertEquals("far off-screen tile must settle to 0f", 0f, farZ, 0.0001f)

        // Symmetry across ±dx and ±dy for 0° home wall
        assertEquals(
            computeRadialConvexDomeZ(cx + 220f, cy, cx, cy, rx, ry),
            computeRadialConvexDomeZ(cx - 220f, cy, cx, cy, rx, ry),
            0.0001f,
        )
        assertEquals(
            computeRadialConvexDomeZ(cx, cy + 160f, cx, cy, rx, ry),
            computeRadialConvexDomeZ(cx, cy - 160f, cx, cy, rx, ry),
            0.0001f,
        )

        // Rotated -4° pivot center remains at full peak 68f
        val tiltedCenterZ = computeRadialConvexDomeZ(cx, cy, cx, cy, rx, ry, pivotXPx = cx, pivotYPx = cy, tiltDeg = -4f)
        assertEquals(68f, tiltedCenterZ, 0.01f)
    }

    @Test
    fun horizontalPerPixelEdgeFadeGradientWorksWithoutCullingBoundaryTiles() {
        val edgeL = 16f
        val edgeR = 1744f
        val fadeW = 240f

        assertEquals(0f, computeHorizontalEdgeFadeAlpha(0f, edgeL, edgeR, fadeW), 0.0001f)
        assertEquals(0f, computeHorizontalEdgeFadeAlpha(edgeL, edgeL, edgeR, fadeW), 0.0001f)
        assertEquals(1f, computeHorizontalEdgeFadeAlpha(edgeL + fadeW, edgeL, edgeR, fadeW), 0.0001f)
        assertEquals(1f, computeHorizontalEdgeFadeAlpha(880f, edgeL, edgeR, fadeW), 0.0001f)
        assertEquals(0f, computeHorizontalEdgeFadeAlpha(edgeR, edgeL, edgeR, fadeW), 0.0001f)
        assertEquals(0f, computeHorizontalEdgeFadeAlpha(1900f, edgeL, edgeR, fadeW), 0.0001f)

        val a1 = computeHorizontalEdgeFadeAlpha(edgeL + 60f, edgeL, edgeR, fadeW)
        val a2 = computeHorizontalEdgeFadeAlpha(edgeL + 120f, edgeL, edgeR, fadeW)
        val a3 = computeHorizontalEdgeFadeAlpha(edgeL + 180f, edgeL, edgeR, fadeW)
        assertTrue("Expected smooth monotonic rise across left fade zone", a1 > 0f && a1 < a2 && a2 < a3 && a3 < 1f)
        // Symmetric across right fade zone
        assertEquals(a1, computeHorizontalEdgeFadeAlpha(edgeR - 60f, edgeL, edgeR, fadeW), 0.0001f)
        assertEquals(a2, computeHorizontalEdgeFadeAlpha(edgeR - 120f, edgeL, edgeR, fadeW), 0.0001f)

        // Center tile needs no mask and is visible
        val centerSpan = computeTileHorizontalFadeSpan(
            tileLeftPx = 600f, tileTopPx = 100f, tileWidthPx = 300f, tileHeightPx = 220f,
            edgeLeftPx = edgeL, edgeRightPx = edgeR, fadeWidthPx = fadeW,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        assertEquals(false, centerSpan.needsMask)
        assertEquals(false, centerSpan.isCompletelyOut)

        // Wide tile straddling left boundary is NOT hidden; gets exact local gradient span
        val leftStraddle = computeTileHorizontalFadeSpan(
            tileLeftPx = -100f, tileTopPx = 200f, tileWidthPx = 440f, tileHeightPx = 300f,
            edgeLeftPx = edgeL, edgeRightPx = edgeR, fadeWidthPx = fadeW,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        assertEquals(true, leftStraddle.needsMask)
        assertEquals(false, leftStraddle.isCompletelyOut)
        assertEquals(0f, leftStraddle.startX, 0.01f)
        assertEquals(440f, leftStraddle.endX, 0.01f)

        // Tile straddling right boundary is NOT hidden
        val rightStraddle = computeTileHorizontalFadeSpan(
            tileLeftPx = 1520f, tileTopPx = 200f, tileWidthPx = 340f, tileHeightPx = 260f,
            edgeLeftPx = edgeL, edgeRightPx = edgeR, fadeWidthPx = fadeW,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        assertEquals(true, rightStraddle.needsMask)
        assertEquals(false, rightStraddle.isCompletelyOut)

        // Tile completely off-screen left/right is marked out
        val farLeft = computeTileHorizontalFadeSpan(
            tileLeftPx = -400f, tileTopPx = 200f, tileWidthPx = 200f, tileHeightPx = 200f,
            edgeLeftPx = edgeL, edgeRightPx = edgeR, fadeWidthPx = fadeW,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = 0f,
        )
        assertEquals(true, farLeft.isCompletelyOut)

        // Tilted -4° tile gradient vector aligns strictly with screen-horizontal axis (cos(-4°), -sin(-4°))
        val tiltedSpan = computeTileHorizontalFadeSpan(
            tileLeftPx = 1500f, tileTopPx = 200f, tileWidthPx = 240f, tileHeightPx = 200f,
            edgeLeftPx = edgeL, edgeRightPx = edgeR, fadeWidthPx = fadeW,
            pivotXPx = 880f, pivotYPx = 510f, tiltDeg = -4f,
        )
        assertEquals(true, tiltedSpan.needsMask)
        val vx = tiltedSpan.endX - tiltedSpan.startX
        val vy = tiltedSpan.endY - tiltedSpan.startY
        val expectedRad = Math.toRadians(-4.0)
        val len = kotlin.math.hypot(vx.toDouble(), vy.toDouble())
        assertEquals(kotlin.math.cos(expectedRad), vx / len, 0.001)
        assertEquals(-kotlin.math.sin(expectedRad), vy / len, 0.001)

        // Exact fade-boundary stop pinning ensures wide & narrow tiles match pixel-for-pixel at edgeLeft + fadeW
        val expectedBoundaryU = ((edgeL + fadeW) - leftStraddle.minScreenX) / (leftStraddle.maxScreenX - leftStraddle.minScreenX)
        val pinnedStops = buildHorizontalFadeStopPositions(leftStraddle)
        assertTrue(
            "Expected pinned boundary stop $expectedBoundaryU inside ${pinnedStops.contentToString()}",
            pinnedStops.any { kotlin.math.abs(it - expectedBoundaryU) < 0.0006f },
        )
    }

    @Test
    fun collectionSpineAlwaysOnVerticalFadeFadesTopAndBottomSmoothly() {
        val visTop = 444f
        val visBottom = 1448f
        val topFade = 116f
        val bottomFade = 128f

        assertEquals(0f, computeCollectionSpineVerticalAlpha(400f, visTop, visBottom, topFade, bottomFade), 0.0001f)
        assertEquals(0f, computeCollectionSpineVerticalAlpha(visTop, visTop, visBottom, topFade, bottomFade), 0.0001f)
        val topMid = computeCollectionSpineVerticalAlpha(visTop + topFade * 0.5f, visTop, visBottom, topFade, bottomFade)
        assertEquals(0.5f, topMid, 0.01f)
        assertEquals(1f, computeCollectionSpineVerticalAlpha(visTop + topFade, visTop, visBottom, topFade, bottomFade), 0.0001f)
        assertEquals(1f, computeCollectionSpineVerticalAlpha(900f, visTop, visBottom, topFade, bottomFade), 0.0001f)
        assertEquals(1f, computeCollectionSpineVerticalAlpha(visBottom - bottomFade, visTop, visBottom, topFade, bottomFade), 0.0001f)
        val bottomMid = computeCollectionSpineVerticalAlpha(visBottom - bottomFade * 0.5f, visTop, visBottom, topFade, bottomFade)
        assertEquals(0.5f, bottomMid, 0.01f)
        assertEquals(0f, computeCollectionSpineVerticalAlpha(visBottom, visTop, visBottom, topFade, bottomFade), 0.0001f)
        assertEquals(0f, computeCollectionSpineVerticalAlpha(1600f, visTop, visBottom, topFade, bottomFade), 0.0001f)
    }

    @Test
    fun bravaisShapePoolPreservesIdsAndBoundsCapacityAcross120PanSteps() {
        val pool = BravaisShapePool()
        val shapes = intArrayOf((2 shl 8) or 2, (3 shl 8) or 2, (4 shl 8) or 3, (6 shl 8) or 4)
        var prevAssign = emptyMap<Long, Pair<Int, Int>>()

        for (step in 0 until 120) {
            val baseCol = step / 4
            val candidates = mutableListOf<VisibleTileCandidate>()
            for (r in 0 until 2) {
                for (c in baseCol until baseCol + 3) {
                    for (slot in 0 until 7) {
                        val uid = (c.toLong() shl 20) or (r.toLong() shl 8) or slot.toLong()
                        val sk = shapes[(c + r + slot) % shapes.size]
                        candidates.add(VisibleTileCandidate(uid, sk, c, r, slot))
                    }
                }
            }
            val ids = pool.assign(candidates)
            assertEquals(candidates.size, ids.size)

            val usedKeys = mutableSetOf<Pair<Int, Int>>()
            val nextAssign = mutableMapOf<Long, Pair<Int, Int>>()
            for (i in candidates.indices) {
                val cand = candidates[i]
                val key = cand.shapeKey to ids[i]
                assertTrue("Duplicate pool key $key at step=$step", usedKeys.add(key))
                prevAssign[cand.cellUid]?.let { prevKey ->
                    assertEquals("Surviving cell ${cand.cellUid} changed pool key at step=$step", prevKey, key)
                }
                nextAssign[cand.cellUid] = key
            }
            prevAssign = nextAssign
            assertTrue("Pool capacity grew unbounded: ${pool.totalCapacity()}", pool.totalCapacity() <= 64)
        }
    }

    @Test
    fun tileBakeCacheKeyDistinguishesItemSizeHighlightAndCover() {
        val base = BravaisTileBakeSpec(
            itemId = "item-1",
            cols = 3,
            rows = 2,
            innerWidthPx = 420,
            innerHeightPx = 280,
            density = 2f,
            fontScale = 1f,
            title = "One Last Kiss",
            subtitle = "宇多田光",
            badgeText = "歌单 · 12",
            showSubtitle = true,
            isHero = false,
            textPaddingDp = 13f,
            titleSp = 13.5f,
            titleLineHeightSp = 16f,
            subtitleSp = 10f,
            accentColorHex = 0xFF70D6FF,
            normalizedCoverUrl = "https://p1.music.126.net/a.jpg?param=384y384",
            isCurrentTrack = false,
            isPinned = false,
        )
        val baseKey = buildTileBakeCacheKey(base)
        assertEquals(baseKey, buildTileBakeCacheKey(base.copy()))
        assertTrue(baseKey != buildTileBakeCacheKey(base.copy(itemId = "item-2")))
        assertTrue(baseKey != buildTileBakeCacheKey(base.copy(cols = 6, rows = 4)))
        assertTrue(baseKey != buildTileBakeCacheKey(base.copy(isCurrentTrack = true)))
        assertTrue(baseKey != buildTileBakeCacheKey(base.copy(isPinned = true)))
        assertTrue(baseKey != buildTileBakeCacheKey(base.copy(normalizedCoverUrl = "https://p1.music.126.net/b.jpg?param=384y384")))
    }

    @Test
    fun edgeFadeModeAlwaysUsesPerPixelDstInOnBoundaryTiles() {
        val out = resolveEdgeFadeMode(needsMask = true, isCompletelyOut = true)
        assertEquals(false, out.useOffscreenDstIn)
        assertEquals(0f, out.layerAlpha, 0.0001f)

        val interior = resolveEdgeFadeMode(needsMask = false, isCompletelyOut = false)
        assertEquals(false, interior.useOffscreenDstIn)
        assertEquals(1f, interior.layerAlpha, 0.0001f)

        val edge = resolveEdgeFadeMode(needsMask = true, isCompletelyOut = false)
        assertEquals(true, edge.useOffscreenDstIn)
        assertEquals(1f, edge.layerAlpha, 0.0001f)
    }

    @Test
    fun bravaisShapePoolStaysBoundedAcrossTwenty148dpPanSteps() {
        val pool = BravaisShapePool()
        val shapes = intArrayOf((2 shl 8) or 2, (3 shl 8) or 2, (4 shl 8) or 3, (6 shl 8) or 4)
        for (step in 0 until 20) {
            val panColShift = (step * 148) / 888
            val candidates = mutableListOf<VisibleTileCandidate>()
            for (r in 0 until 2) {
                for (c in panColShift until panColShift + 3) {
                    for (slot in 0 until 8) {
                        val uid = (c.toLong() shl 20) or (r.toLong() shl 8) or slot.toLong()
                        candidates.add(VisibleTileCandidate(uid, shapes[(c + r + slot) % shapes.size], c, r, slot))
                    }
                }
            }
            pool.assign(candidates)
            assertTrue("Expected active pool < 64, got ${pool.activeCount()}", pool.activeCount() < 64)
        }
    }

    @Test
    fun narrowVerticalEdgeFadeWorksInHomeAndTiltedCollectionModes() {
        val edgeTop = 78f
        val edgeBottom = 696f
        val fadeH = 42f

        assertEquals(0f, computeVerticalEdgeFadeAlpha(40f, edgeTop, edgeBottom, fadeH), 0.0001f)
        assertEquals(0f, computeVerticalEdgeFadeAlpha(edgeTop, edgeTop, edgeBottom, fadeH), 0.0001f)
        val topMid = computeVerticalEdgeFadeAlpha(edgeTop + fadeH * 0.5f, edgeTop, edgeBottom, fadeH)
        assertEquals(0.5f, topMid, 0.01f)
        assertEquals(1f, computeVerticalEdgeFadeAlpha(edgeTop + fadeH, edgeTop, edgeBottom, fadeH), 0.0001f)
        assertEquals(1f, computeVerticalEdgeFadeAlpha(380f, edgeTop, edgeBottom, fadeH), 0.0001f)
        assertEquals(1f, computeVerticalEdgeFadeAlpha(edgeBottom - fadeH, edgeTop, edgeBottom, fadeH), 0.0001f)
        val botMid = computeVerticalEdgeFadeAlpha(edgeBottom - fadeH * 0.5f, edgeTop, edgeBottom, fadeH)
        assertEquals(0.5f, botMid, 0.01f)
        assertEquals(0f, computeVerticalEdgeFadeAlpha(edgeBottom, edgeTop, edgeBottom, fadeH), 0.0001f)

        val interiorSpan = computeTileVerticalFadeSpan(
            tileLeftPx = 400f, tileTopPx = 220f, tileWidthPx = 240f, tileHeightPx = 180f,
            edgeTopPx = edgeTop, edgeBottomPx = edgeBottom, fadeHeightPx = fadeH,
            pivotXPx = 690f, pivotYPx = 395f, tiltDeg = 0f,
        )
        assertEquals(false, interiorSpan.needsMask)
        assertEquals(false, interiorSpan.isCompletelyOut)

        val topStraddle = computeTileVerticalFadeSpan(
            tileLeftPx = 400f, tileTopPx = 60f, tileWidthPx = 240f, tileHeightPx = 140f,
            edgeTopPx = edgeTop, edgeBottomPx = edgeBottom, fadeHeightPx = fadeH,
            pivotXPx = 690f, pivotYPx = 395f, tiltDeg = 0f,
        )
        assertEquals(true, topStraddle.needsMask)
        assertEquals(false, topStraddle.isCompletelyOut)
        val expectedStop = ((edgeTop + fadeH) - topStraddle.minScreenY) / (topStraddle.maxScreenY - topStraddle.minScreenY)
        val vStops = buildVerticalFadeStopPositions(topStraddle)
        assertTrue(vStops.any { kotlin.math.abs(it - expectedStop) < 0.0006f })

        val tiltedTop = computeTileVerticalFadeSpan(
            tileLeftPx = 400f, tileTopPx = 60f, tileWidthPx = 240f, tileHeightPx = 140f,
            edgeTopPx = edgeTop, edgeBottomPx = edgeBottom, fadeHeightPx = fadeH,
            pivotXPx = 690f, pivotYPx = 395f, tiltDeg = -4f,
        )
        assertEquals(true, tiltedTop.needsMask)
        val vx = tiltedTop.endX - tiltedTop.startX
        val vy = tiltedTop.endY - tiltedTop.startY
        val len = kotlin.math.hypot(vx.toDouble(), vy.toDouble())
        val rad = Math.toRadians(-4.0)
        assertEquals(kotlin.math.sin(rad), vx / len, 0.001)
        assertEquals(kotlin.math.cos(rad), vy / len, 0.001)
    }

    @Test
    fun rotatedCollectionTileBoundsKeepTopRightAndBottomLeftInsideFadeAndCullGates() {
        val pivotX = 690f
        val pivotY = 395f
        val safeTop = 18f
        val safeBottom = 700f

        // Far-right tile whose unrotated top looks comfortably inside (safeTop + 68 = 86),
        // yet under -4° tilt lifts up into the narrow top fade band (< safeTop + 44 = 62)!
        val topRight = computeRotatedTileScreenBounds(
            tileLeft = 1220f,
            tileTop = safeTop + 68f,
            tileWidth = 180f,
            tileHeight = 120f,
            pivotX = pivotX,
            pivotY = pivotY,
            tiltDeg = -4f,
        )
        assertTrue(
            "Expected rotated topRight.minY (${topRight.minY}) < ${safeTop + 44f}",
            topRight.minY < safeTop + 44f,
        )

        // Far-left bottom tile that drops lower under -4° tilt remains visible while any corner overlaps
        val bottomLeft = computeRotatedTileScreenBounds(
            tileLeft = 0f,
            tileTop = safeBottom - 160f,
            tileWidth = 180f,
            tileHeight = 120f,
            pivotX = pivotX,
            pivotY = pivotY,
            tiltDeg = -4f,
        )
        assertTrue("Expected rotated bottomLeft.maxY (${bottomLeft.maxY}) > ${safeBottom - 44f}", bottomLeft.maxY > safeBottom - 44f)
        assertTrue("Expected rotated bottomLeft.minY (${bottomLeft.minY}) < $safeBottom", bottomLeft.minY < safeBottom)
    }

    @Test
    fun tiltedBottomRightAndTopLeftTilesReachHorizontalSafeEdgesWithoutDiagonalCutoff() {
        val pivotX = 690f
        val pivotY = 395f
        val safeTop = 18f
        val safeBottom = 700f
        val rad = Math.toRadians(-4.0)

        // Bottom-right tile matching tiles 06/07/08 in collection view: extends past safeBottom (700f).
        val featheredSpan = computeTileVerticalFadeSpan(
            tileLeftPx = 1150f,
            tileTopPx = 643f,
            tileWidthPx = 180f,
            tileHeightPx = 124f,
            edgeTopPx = safeTop + 2f,
            edgeBottomPx = safeBottom - 2f,
            fadeHeightPx = 42f,
            pivotXPx = pivotX,
            pivotYPx = pivotY,
            tiltDeg = -4f,
        )
        assertTrue("Expected bottom-right tile maxScreenY (${featheredSpan.maxScreenY}) > $safeBottom", featheredSpan.maxScreenY > safeBottom)
        assertEquals(true, featheredSpan.needsMask)
        assertEquals(false, featheredSpan.isCompletelyOut)
        run {
            val vx = featheredSpan.endX - featheredSpan.startX
            val vy = featheredSpan.endY - featheredSpan.startY
            val len = kotlin.math.hypot(vx.toDouble(), vy.toDouble())
            assertEquals(kotlin.math.sin(rad), vx / len, 0.001)
            assertEquals(kotlin.math.cos(rad), vy / len, 0.001)
        }

        // Same bottom-right tile in CLASSIC_RECT (平铺) gets crisp 1.5dp 0° horizontal screen clip.
        val classicSpan = computeTileVerticalFadeSpan(
            tileLeftPx = 1150f,
            tileTopPx = 643f,
            tileWidthPx = 180f,
            tileHeightPx = 124f,
            edgeTopPx = safeTop,
            edgeBottomPx = safeBottom,
            fadeHeightPx = 1.5f,
            pivotXPx = pivotX,
            pivotYPx = pivotY,
            tiltDeg = -4f,
        )
        assertTrue("Expected classic bottom-right tile maxScreenY (${classicSpan.maxScreenY}) > $safeBottom", classicSpan.maxScreenY > safeBottom)
        assertEquals(true, classicSpan.needsMask)
        assertEquals(false, classicSpan.isCompletelyOut)
        run {
            val vx = classicSpan.endX - classicSpan.startX
            val vy = classicSpan.endY - classicSpan.startY
            val len = kotlin.math.hypot(vx.toDouble(), vy.toDouble())
            assertEquals(kotlin.math.sin(rad), vx / len, 0.001)
            assertEquals(kotlin.math.cos(rad), vy / len, 0.001)
        }
    }

    @Test
    fun offscreenSpineQuickNavSideAndTallVerticalSmoothstepStopsWork() {
        val viewportW = 1380f
        val seamW = 216f
        val edgeTrigger = 56f
        val pivotX = 690f
        val pivotY = 395f

        assertEquals(
            OffscreenSpineSide.NONE,
            resolveOffscreenSpineSide(
                seamLeftPx = pivotX - seamW / 2f,
                seamTopPx = 18f,
                seamWidthPx = seamW,
                seamHeightPx = 682f,
                viewportWidthPx = viewportW,
                edgeTriggerPx = edgeTrigger,
                pivotXPx = pivotX,
                pivotYPx = pivotY,
                tiltDeg = -4f,
            ),
        )
        assertEquals(
            OffscreenSpineSide.LEFT,
            resolveOffscreenSpineSide(
                seamLeftPx = -420f,
                seamTopPx = 18f,
                seamWidthPx = seamW,
                seamHeightPx = 682f,
                viewportWidthPx = viewportW,
                edgeTriggerPx = edgeTrigger,
                pivotXPx = pivotX,
                pivotYPx = pivotY,
                tiltDeg = -4f,
            ),
        )
        assertEquals(
            OffscreenSpineSide.RIGHT,
            resolveOffscreenSpineSide(
                seamLeftPx = 1480f,
                seamTopPx = 18f,
                seamWidthPx = seamW,
                seamHeightPx = 682f,
                viewportWidthPx = viewportW,
                edgeTriggerPx = edgeTrigger,
                pivotXPx = pivotX,
                pivotYPx = pivotY,
                tiltDeg = -4f,
            ),
        )

        // Tall 1670px vertical spine span retains intermediate smoothstep stops inside both 42px edge bands.
        val tallSpan = computeTileVerticalFadeSpan(
            tileLeftPx = pivotX - seamW / 2f,
            tileTopPx = -440f,
            tileWidthPx = seamW,
            tileHeightPx = 1670f,
            edgeTopPx = 20f,
            edgeBottomPx = 698f,
            fadeHeightPx = 42f,
            pivotXPx = pivotX,
            pivotYPx = pivotY,
            tiltDeg = -4f,
        )
        val stops = buildVerticalFadeStopPositions(tallSpan)
        val range = tallSpan.maxScreenY - tallSpan.minScreenY
        val expectedTopMid = (20f + 21f - tallSpan.minScreenY) / range
        val expectedBotMid = (698f - 21f - tallSpan.minScreenY) / range
        assertTrue("Expected top smoothstep midpoint stop $expectedTopMid", stops.any { kotlin.math.abs(it - expectedTopMid) < 0.0006f })
        assertTrue("Expected bottom smoothstep midpoint stop $expectedBotMid", stops.any { kotlin.math.abs(it - expectedBotMid) < 0.0006f })
    }

    @Test
    fun radialDarkRippleEntrancePropagatesCenterToEdgeAndSettlesCleanly() {
        // Before start (t = 0): all tiles invisible at z = 0
        for (r in listOf(0f, 0.45f, 1.0f)) {
            val u0 = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileRippleLocalU(0f, r)
            assertEquals(0f, u0, 0.0001f)
            assertEquals(0f, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileAlpha(u0), 0.0001f)
            assertEquals(0f, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileZOffsetPx(u0, 60f, 36f), 0.0001f)
        }

        // Mid-wave (t = 0.35): center tile (r = 0) is well ahead of mid ring (r = 0.5), while outer edge (r = 1.0) hasn't started yet
        val uCenter = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileRippleLocalU(0.35f, 0f)
        val uMid = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileRippleLocalU(0.35f, 0.5f)
        val uOuter = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileRippleLocalU(0.35f, 1.0f)
        assertTrue("Center should lead mid ring ($uCenter vs $uMid)", uCenter > uMid && uMid > 0f)
        assertEquals(0f, uOuter, 0.0001f)

        // Darkness veil monotonically lifts from dark (0.90) to clear (0.0)
        val veilEarly = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileDarknessVeil(0.20f)
        val veilMid = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileDarknessVeil(0.55f)
        val veilDone = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileDarknessVeil(1.0f)
        assertTrue("Darkness veil should lift smoothly ($veilEarly -> $veilMid -> $veilDone)", veilEarly > veilMid && veilMid > veilDone)
        assertEquals(0f, veilDone, 0.0001f)

        // 3D wave crest rises above resting plane mid-wave and stays strictly >= 0
        val restingZ = 50f
        val crestPeakZ = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileZOffsetPx(0.55f, restingZ, 36f)
        assertTrue("Expected wave crest overshoot above resting Z ($crestPeakZ > $restingZ)", crestPeakZ > restingZ)

        // At completion (t = 1.0): even extreme corner tiles (r = 1.25) are 100% settled with zero residual veil/sheen
        for (r in listOf(0f, 0.5f, 1.0f, 1.25f)) {
            val u1 = com.example.foliaspatial.p7f3a9c12.ui.spatial.computeTileRippleLocalU(1f, r)
            assertEquals(1f, u1, 0.0001f)
            assertEquals(1f, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileAlpha(u1), 0.0001f)
            assertEquals(1f, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileScale(u1), 0.0001f)
            assertEquals(0f, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileDarknessVeil(u1), 0.0001f)
            assertEquals(0f, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileCrestSheen(u1), 0.0001f)
            assertEquals(restingZ, com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRippleTileZOffsetPx(u1, restingZ, 56f), 0.0001f)
        }
    }

    @Test
    fun portalOuterHaloPeaksAtSillDecaysMonotonicallyAndZerosPastMaxExtent() {
        val glowW = 9.5f
        val maxExt = 36f
        val aNeg = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(-1f, glowW, maxExt)
        val a0 = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(0f, glowW, maxExt)
        val aEarly = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(6f, glowW, maxExt)
        val aMid = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(12f, glowW, maxExt)
        val aNearEnd = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(28f, glowW, maxExt)
        val aEnd = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(36f, glowW, maxExt)
        val aFar = com.example.foliaspatial.p7f3a9c12.ui.spatial.computePortalOuterHaloAlpha(48f, glowW, maxExt)

        assertEquals(0f, aNeg, 0.0001f)
        assertEquals(0.36f, a0, 0.001f)
        assertTrue("Expected rapid early decay ($aEarly < ${a0 * 0.42f})", aEarly < a0 * 0.42f)
        assertTrue("Expected monotonic decay ($a0 > $aEarly > $aMid > $aNearEnd > 0)", a0 > aEarly && aEarly > aMid && aMid > aNearEnd && aNearEnd > 0f)
        assertEquals(0f, aEnd, 0.0001f)
        assertEquals(0f, aFar, 0.0001f)
    }
}
