package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.graphics.Color
import com.example.foliaspatial.p7f3a9c12.model.ArtistProfileData
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchDockSide
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchKind
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchPanelState
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.sources.ArtistProfileFetcher
import com.example.foliaspatial.p7f3a9c12.ui.spatial.AlbumWallArtMode
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BRAVAIS_POSTER_SCRAP_COUNT
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BRAVAIS_POSTER_SHAPE_RISE
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisTileBakeSpec
import com.example.foliaspatial.p7f3a9c12.ui.spatial.DEFAULT_ALBUM_POSTER_PALETTE
import com.example.foliaspatial.p7f3a9c12.ui.spatial.DEFAULT_ARTIST_POSTER_PALETTE
import com.example.foliaspatial.p7f3a9c12.ui.spatial.HorizontalFadeSpan
import com.example.foliaspatial.p7f3a9c12.ui.spatial.XrZLayers
import com.example.foliaspatial.p7f3a9c12.ui.spatial.buildHorizontalFadeStopPositions
import com.example.foliaspatial.p7f3a9c12.ui.spatial.buildTileBakeCacheKey
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeAlbumMosaicNormalizedCrop
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeAlbumShardNormalizedCrop
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeFloatingArtistTitleLiftDp
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeFloatingCollectionTitleLiftDp
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computePerspectiveAlignedEdgeX
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computePosterExpandAlpha
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRotatedTileScreenBounds
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeSeamHorizontalPanVerticalCompPx
import com.example.foliaspatial.p7f3a9c12.ui.spatial.estimateAlbumTitleColumns
import com.example.foliaspatial.p7f3a9c12.ui.spatial.estimatePosterNameColumns
import com.example.foliaspatial.p7f3a9c12.ui.spatial.extractAlbumGhostChar
import com.example.foliaspatial.p7f3a9c12.ui.spatial.extractPosterRepresentativeColors
import com.example.foliaspatial.p7f3a9c12.ui.spatial.findAlbumCoverFocalSpots
import com.example.foliaspatial.p7f3a9c12.ui.spatial.hashPosterSeed
import com.example.foliaspatial.p7f3a9c12.ui.spatial.interleaveArtistPosterColors
import com.example.foliaspatial.p7f3a9c12.ui.spatial.rec709Luma255
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveAlbumComposition
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveAlbumWallArtPlan
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveArtistPosterComposition
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveArtistPosterPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveArtistPosterPaletteFromColors
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveArtistPosterPaletteSources
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveBravaisAlbumPaletteFromColors
import com.example.foliaspatial.p7f3a9c12.ui.spatial.risePosterPoints
import com.example.foliaspatial.p7f3a9c12.ui.spatial.scrapWords
import com.example.foliaspatial.p7f3a9c12.ui.spatial.splitHeroWord
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistPosterAndSearchPanelTest {

    @Test
    fun posterCompositionIsStrictlyDeterministicPerArtistKey() {
        val a1 = resolveArtistPosterComposition("artist:KUGOU_MUSIC:星街すいせい")
        val a2 = resolveArtistPosterComposition("artist:KUGOU_MUSIC:星街すいせい")
        val b = resolveArtistPosterComposition("artist:KUGOU_MUSIC:星街すいせい:allSongs")

        assertEquals(a1, a2)
        assertNotEquals(a1, b)
        assertEquals(2, a1.through.size)
        assertEquals(BRAVAIS_POSTER_SCRAP_COUNT, a1.scraps.size)
        assertTrue(
            "Scrap spots must be vertically separated by >= 10%",
            abs(a1.scraps[0].y - a1.scraps[1].y) >= 10f,
        )
        assertEquals(hashPosterSeed("suisei"), hashPosterSeed("suisei"))
        assertNotEquals(hashPosterSeed("suisei"), hashPosterSeed("utada"))
    }

    @Test
    fun risePosterPointsExtendsTopEdgeVerticesWithoutMovingBottomVertices() {
        val poly = listOf(18f to 0f, 100f to 0f, 100f to 58f, 46f to 74f)
        val risen = risePosterPoints(poly, rise = BRAVAIS_POSTER_SHAPE_RISE)
        assertEquals(4, risen.size)
        assertEquals(-BRAVAIS_POSTER_SHAPE_RISE, risen[0].second, 0.001f)
        assertEquals(-BRAVAIS_POSTER_SHAPE_RISE, risen[1].second, 0.001f)
        assertEquals(100f, risen[2].first, 0.001f)
        assertEquals(58f, risen[2].second, 0.001f)
        assertEquals(46f, risen[3].first, 0.001f)
        assertEquals(74f, risen[3].second, 0.001f)
    }

    @Test
    fun splitHeroWordHighlightsLongestWordOnlyWhenMultipleWordsExist() {
        val multi = splitHeroWord("Stellar Stellar")
        assertTrue(multi.any { it.isHero })
        assertEquals("Stellar", multi.first { it.isHero }.text)

        val single = splitHeroWord("ビビデバ")
        assertFalse("Single-word title should not highlight a hero word", single.any { it.isHero })

        val mixed = splitHeroWord("First Love")
        assertEquals("First", mixed.first { it.isHero }.text)
    }

    @Test
    fun scrapWordsDeduplicatesAndFallsBackToFirstTwoChars() {
        val scraps = scrapWords(listOf("ビビデバ", "だって僕は", "Stellar Stellar"))
        assertEquals(2, scraps.size)
        assertEquals("ビビ", scraps[0])
        assertNotEquals(scraps[0].lowercase(), scraps[1].lowercase())
    }

    @Test
    fun nameColumnsAndDefaultPaletteStayWellBounded() {
        assertTrue(estimatePosterNameColumns("星街すいせい") > estimatePosterNameColumns("Ado"))
        assertTrue(estimatePosterNameColumns("A") >= 2f)
        val defaultPalette = resolveArtistPosterPalette(null)
        assertEquals(4, defaultPalette.extrude.size)
    }

    @Test
    fun artistProfileFetcherPrioritizesExactArtistAndDerivesAlbums() {
        val tracks = listOf(
            TrackItem("1", "Cover Song", "Random Singer", "Other Album", 200_000L, sourceType = MusicSourceType.KUGOU_MUSIC),
            TrackItem("2", "ビビデバ", "星街すいせい", "新星目録", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC),
            TrackItem("3", "Stellar Stellar", "星街すいせい", "Still Still Stellar", 300_000L, sourceType = MusicSourceType.KUGOU_MUSIC),
            TrackItem("4", "ムーンライト", "星街すいせい", "新星目録", 210_000L, sourceType = MusicSourceType.KUGOU_MUSIC),
        )
        val prioritized = ArtistProfileFetcher.prioritizeArtistTracks(tracks, "星街すいせい")
        assertEquals("ビビデバ", prioritized.first().title)
        assertEquals("Random Singer", prioritized.last().artist)

        val albums = ArtistProfileFetcher.deriveAlbumsFromTracks(MusicSourceType.KUGOU_MUSIC, prioritized)
        assertTrue(albums.any { it.title == "新星目録" && it.trackCount == 2 })
        assertTrue(albums.any { it.title == "Still Still Stellar" && it.trackCount == 1 })
    }

    @Test
    fun searchPanelDefaultsToClosedRightDockedSongTab() {
        val state = SpatialSearchPanelState()
        assertFalse(state.open)
        assertEquals(SpatialSearchDockSide.RIGHT, state.dockSide)
        assertEquals(SpatialSearchKind.SONG, state.activeKind)
    }

    @Test
    fun posterExpandAlphaFadesInRapidlyAcrossSlitOpening() {
        assertEquals(0f, computePosterExpandAlpha(0f, 468f), 0.001f)
        assertEquals(0f, computePosterExpandAlpha(90f, 468f), 0.001f)
        val mid = computePosterExpandAlpha(234f, 468f)
        assertTrue("50% open slit should be well into fade-in ($mid)", mid in 0.45f..0.60f)
        assertEquals(1f, computePosterExpandAlpha(380f, 468f), 0.001f)
        assertEquals(1f, computePosterExpandAlpha(468f, 468f), 0.001f)
    }

    @Test
    fun seamHorizontalPanVerticalCompCancelsScreenYDriftForCollectionAndArtistTilts() {
        val pivotX = 880f
        val pivotY = 510f
        val seamW = 468f
        val seamH = 800f
        for (tiltDeg in floatArrayOf(-4f, -10f)) {
            val baseBounds = computeRotatedTileScreenBounds(
                tileLeft = pivotX - seamW * 0.5f,
                tileTop = pivotY - seamH * 0.5f,
                tileWidth = seamW,
                tileHeight = seamH,
                pivotX = pivotX,
                pivotY = pivotY,
                tiltDeg = tiltDeg,
            )
            for (panX in floatArrayOf(-450f, -220f, 260f, 520f)) {
                val yComp = computeSeamHorizontalPanVerticalCompPx(panX, tiltDeg)
                val pannedBounds = computeRotatedTileScreenBounds(
                    tileLeft = pivotX - seamW * 0.5f + panX,
                    tileTop = pivotY - seamH * 0.5f + yComp,
                    tileWidth = seamW,
                    tileHeight = seamH,
                    pivotX = pivotX,
                    pivotY = pivotY,
                    tiltDeg = tiltDeg,
                )
                assertEquals(
                    "Screen minY must remain invariant under horizontal panX=$panX at tilt=$tiltDeg",
                    baseBounds.minY,
                    pannedBounds.minY,
                    0.05f,
                )
                assertEquals(
                    "Screen maxY must remain invariant under horizontal panX=$panX at tilt=$tiltDeg",
                    baseBounds.maxY,
                    pannedBounds.maxY,
                    0.05f,
                )
            }
        }
    }

    @Test
    fun floatingSeamTitlesRespectStrictXrZOrderAndSmoothLiftCurves() {
        assertTrue(XrZLayers.WALL_COLLECTION_SPINE < XrZLayers.WALL_SEAM_BUTTONS)
        assertTrue(XrZLayers.WALL_SEAM_BUTTONS < XrZLayers.WALL_COLLECTION_TITLE)
        assertTrue(XrZLayers.WALL_SEAM_BUTTONS < XrZLayers.WALL_ARTIST_HERO_WORD)
        assertTrue(XrZLayers.WALL_COLLECTION_TITLE < XrZLayers.WALL_ARTIST_TITLE)
        assertTrue(XrZLayers.WALL_ARTIST_HERO_WORD < XrZLayers.WALL_ARTIST_TITLE)
        assertTrue(XrZLayers.WALL_ARTIST_TITLE < XrZLayers.WALL_EXPANDED_CARD_MAX)
        assertTrue(XrZLayers.WALL_EXPANDED_CARD_MAX < XrZLayers.WALL_CHROME_BARS)

        assertEquals(0f, computeFloatingArtistTitleLiftDp(openWidthDp = 0f, fullWidthDp = 468f), 0.001f)
        assertEquals(0f, computeFloatingArtistTitleLiftDp(openWidthDp = 280f, fullWidthDp = 468f), 0.001f)
        val midArtistLift = computeFloatingArtistTitleLiftDp(openWidthDp = 374.4f, fullWidthDp = 468f)
        assertTrue("80% open should be smoothly lifting ($midArtistLift)", midArtistLift in 6.5f..7.5f)
        assertEquals(14f, computeFloatingArtistTitleLiftDp(openWidthDp = 468f, fullWidthDp = 468f), 0.001f)

        assertEquals(11f, computeFloatingCollectionTitleLiftDp(absFlipRotYDeg = 0f, isCollapsed = false), 0.001f)
        assertEquals(6f, computeFloatingCollectionTitleLiftDp(absFlipRotYDeg = 0f, isCollapsed = true), 0.001f)
        assertEquals(2.75f, computeFloatingCollectionTitleLiftDp(absFlipRotYDeg = 60f, isCollapsed = false), 0.05f)
        assertEquals(0f, computeFloatingCollectionTitleLiftDp(absFlipRotYDeg = 90f, isCollapsed = false), 0.001f)

        // Perspective edge alignment keeps lifted (+21.5dp) elements visually flush with wall borders (4dp)
        val wallRight = 1360f
        val pivotX = 690f
        assertEquals(wallRight, computePerspectiveAlignedEdgeX(wallRight, pivotX, XrZLayers.WALL_BASE), 0.001f)
        val alignedRight = computePerspectiveAlignedEdgeX(wallRight, pivotX, XrZLayers.WALL_ARTIST_TITLE)
        assertTrue("Lifted element must inset right cut slightly ($alignedRight < $wallRight)", alignedRight in 1345f..1356f)
        val alignedLeft = computePerspectiveAlignedEdgeX(20f, pivotX, XrZLayers.WALL_ARTIST_TITLE)
        assertTrue("Lifted element must inset left cut slightly ($alignedLeft > 20f)", alignedLeft in 24f..35f)

        // Hard-edge CLASSIC_RECT (fadeWidthPx == 0) emits tight 1px step pair right across wall edge
        val classicCrossing = HorizontalFadeSpan(
            minScreenX = 1200f,
            maxScreenX = 1520f,
            startX = 0f,
            startY = 0f,
            endX = 320f,
            endY = 0f,
            edgeLeftPx = 20f,
            edgeRightPx = 1360f,
            fadeWidthPx = 0f,
            needsMask = true,
            isCompletelyOut = false,
        )
        val stops = buildHorizontalFadeStopPositions(classicCrossing)
        val uCut = (1360f - 1200f) / 320f // 0.50
        assertTrue("Must contain stop just inside edge (< 0.50)", stops.any { it in (uCut - 0.01f)..(uCut - 0.0005f) })
        assertTrue("Must contain stop just outside edge (> 0.50)", stops.any { it in (uCut + 0.0005f)..(uCut + 0.01f) })
    }

    @Test
    fun temperaThreeCoverInterleavedPaletteMatchesUpstreamRampAndWallTintCacheKey() {
        // 1) Source prioritization: topSongs first, deduplicated, topped up by albums to max 3
        val profile = ArtistProfileData(
            artistName = "星街すいせい",
            sourceType = MusicSourceType.KUGOU_MUSIC,
            avatarUrl = "https://img.example/avatar.jpg",
            topSongs = listOf(
                TrackItem("s1", "A", "星街すいせい", "Al1", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/song1.jpg"),
                TrackItem("s2", "B", "星街すいせい", "Al1", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/song1.jpg"),
                TrackItem("s3", "C", "星街すいせい", "Al2", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/song2.jpg"),
            ),
            albums = listOf(
                PlaylistTile("a1", MusicSourceType.KUGOU_MUSIC, "Al3", "", coverUrl = "https://img.example/album3.jpg"),
                PlaylistTile("a2", MusicSourceType.KUGOU_MUSIC, "Al4", "", coverUrl = "https://img.example/album4.jpg"),
            ),
        )
        assertEquals(
            listOf("https://img.example/song1.jpg", "https://img.example/song2.jpg", "https://img.example/album3.jpg"),
            resolveArtistPosterPaletteSources(profile, maxCount = 3),
        )

        // 2) Interleaving order: [c0_0, c1_0, c2_0, c0_1, c1_1, c2_1]
        val cA = Color(0xFF1D4ED8)
        val cB = Color(0xFF06B6D4)
        val cC = Color(0xFFE11D48)
        val cD = Color(0xFFF59E0B)
        assertEquals(
            listOf(cA, cC, cB, cD),
            interleaveArtistPosterColors(listOf(listOf(cA, cB), listOf(cC, cD))),
        )

        // 3) Per-cover representative color extraction distinguishes crimson & emerald pixels cleanly
        val splitPixels = IntArray(64) { idx -> if (idx < 36) 0xFFD9264E.toInt() else 0xFF18A96B.toInt() }
        val extracted = extractPosterRepresentativeColors(splitPixels)
        assertEquals(2, extracted.size)
        assertTrue("Primary hue should stay reddish", extracted[0].red > extracted[0].green + 0.35f)
        assertTrue("Secondary hue should stay greenish", extracted[1].green > extracted[1].red + 0.25f)

        // 4) Tempera gradient produces unmistakably distinct palettes across cobalt vs crimson artists
        //    while maintaining strict monotonic Rec.709 luminance calibration (ghost < ground < wallTint)
        val cobalt = resolveArtistPosterPaletteFromColors(listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFF6366F1)))
        val crimson = resolveArtistPosterPaletteFromColors(listOf(Color(0xFFDC2626), Color(0xFFF97316), Color(0xFFBE123C)))
        assertEquals(DEFAULT_ARTIST_POSTER_PALETTE, resolveArtistPosterPaletteFromColors(listOf(Color.Red)))
        assertTrue("Cobalt artist ground must read cooler than crimson", cobalt.ground.blue > crimson.ground.blue + 0.08f)
        assertTrue("Crimson artist ground must read warmer than cobalt", crimson.ground.red > cobalt.ground.red + 0.08f)
        assertTrue(rec709Luma255(cobalt.ghost) < rec709Luma255(cobalt.ground))
        assertTrue(rec709Luma255(cobalt.ground) < rec709Luma255(cobalt.wallTint))
        assertTrue(rec709Luma255(crimson.ghost) < rec709Luma255(crimson.ground))
        assertTrue(rec709Luma255(crimson.ground) < rec709Luma255(crimson.wallTint))

        // 5) Tile cache key distinguishes artist wall tint cleanly without changing non-artist keys
        val baseSpec = BravaisTileBakeSpec(
            itemId = "artist_alb_1",
            cols = 4,
            rows = 4,
            innerWidthPx = 200,
            innerHeightPx = 200,
            density = 2f,
            fontScale = 1f,
            title = "Still Still Stellar",
            subtitle = "星街すいせい",
            badgeText = "专辑",
            showSubtitle = true,
            isHero = true,
            textPaddingDp = 11f,
            titleSp = 15f,
            titleLineHeightSp = 18f,
            subtitleSp = 11f,
            accentColorHex = 0xFF38BDF8,
            normalizedCoverUrl = "https://img.example/stellar.jpg",
            isCurrentTrack = false,
        )
        val untintedKey = buildTileBakeCacheKey(baseSpec)
        val tintedKey = buildTileBakeCacheKey(baseSpec.copy(artistWallTintArgb = 0xFF4F8CC9.toInt()))
        assertFalse(untintedKey.contains("|awt="))
        assertTrue(tintedKey.contains("|awt="))
        assertNotEquals(untintedKey, tintedKey)
    }

    @Test
    fun albumPosterCompositionPaletteMosaicAndShardMatchUpstreamSpec() {
        // 1) Deterministic 13-draw album composition with valid upstream ranges
        val comp1 = resolveAlbumComposition("kg_album_12345")
        val comp2 = resolveAlbumComposition("kg_album_12345")
        val compOther = resolveAlbumComposition("kg_album_99999")
        assertEquals(comp1, comp2)
        assertNotEquals(comp1, compOther)
        assertTrue(abs(comp1.coverDeg) in 2.5f..6.0f)
        assertTrue(comp1.tapeX in 28f..58f)
        assertTrue(comp1.tapeDeg in -5f..5f)
        assertTrue(comp1.underlinePct in 38f..62f)
        assertTrue(comp1.heroXEm in 0.04f..0.12f)
        assertTrue(comp1.heroYEm in 0.12f..0.22f)
        assertTrue(abs(comp1.heroDeg) in 2f..7f)
        assertTrue(
            (comp1.dividerLeft in 44f..50f && comp1.dividerRight in 56f..62f) ||
                (comp1.dividerLeft in 56f..62f && comp1.dividerRight in 44f..50f),
        )

        // 2) Title column estimation & ghost watermark char
        assertTrue(estimateAlbumTitleColumns("Still Still Stellar") >= 4f)
        assertEquals("r", extractAlbumGhostChar("Still Still Stellar"))
        assertEquals("録", extractAlbumGhostChar("新星目録"))

        // 3) Album Tempera palette: warm light paper, deep block, contrasting vibrant accent
        assertEquals(DEFAULT_ALBUM_POSTER_PALETTE, resolveBravaisAlbumPaletteFromColors(listOf(Color.Blue)))
        val pal = resolveBravaisAlbumPaletteFromColors(
            listOf(Color(0xFF1D4ED8), Color(0xFFF43F5E), Color(0xFF0EA5E9), Color(0xFFFACC15)),
        )
        assertTrue("Album paper must stay bright warm cream", rec709Luma255(pal.paper) > 215f)
        assertTrue("Album lower block must stay deep for cream text contrast", rec709Luma255(pal.block) < 85f)
        assertTrue("Album title must be much brighter than block", rec709Luma255(pal.title) > rec709Luma255(pal.block) + 120f)
        assertEquals(4, pal.extrude.size)

        // 4) Album wall art plan: single-cover -> MOSAIC, multi-cover -> SHARD on repeated/coverless tracks
        val albumTile = PlaylistTile(
            id = "kg_album_shinsei",
            sourceType = MusicSourceType.KUGOU_MUSIC,
            title = "新星目録",
            subtitle = "2025",
            coverUrl = "https://img.example/shinsei.jpg",
            isAlbum = true,
            albumArtist = "星街すいせい",
            releaseYear = "2025",
        )
        assertTrue(albumTile.isAlbumCollection())
        val singleCoverTracks = listOf(
            TrackItem("t1", "ビビデバ", "星街すいせい", "新星目録", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/shinsei.jpg"),
            TrackItem("t2", "ムーンライト", "星街すいせい", "新星目録", 200_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/shinsei.jpg"),
        )
        val mosaicPlan = resolveAlbumWallArtPlan(albumTile, singleCoverTracks)
        assertEquals(AlbumWallArtMode.MOSAIC, mosaicPlan.mode)
        assertEquals("https://img.example/shinsei.jpg", mosaicPlan.mosaicCoverUrl)

        val multiCoverTracks = listOf(
            TrackItem("t1", "A", "Artist", "Comp", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/c1.jpg"),
            TrackItem("t2", "B", "Artist", "Comp", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/c2.jpg"),
            TrackItem("t3", "C", "Artist", "Comp", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = "https://img.example/c1.jpg"),
            TrackItem("t4", "D", "Artist", "Comp", 180_000L, sourceType = MusicSourceType.KUGOU_MUSIC, coverUrl = null),
        )
        val shardPlan = resolveAlbumWallArtPlan(albumTile, multiCoverTracks)
        assertEquals(AlbumWallArtMode.SHARD, shardPlan.mode)
        assertEquals(setOf(2, 3), shardPlan.shardTrackIndices)

        // 5) Mosaic normalized crop stays strictly inside [0,1]x[0,1] and preserves contiguous adjacency
        val leftCrop = computeAlbumMosaicNormalizedCrop(cellX = 0f, cellY = 0f, cellCols = 6f, cellRows = 4f)
        val rightCrop = computeAlbumMosaicNormalizedCrop(cellX = 6f, cellY = 0f, cellCols = 6f, cellRows = 4f)
        assertTrue(leftCrop.u0 in 0f..0.02f && rightCrop.u1 in 0.98f..1f)
        assertTrue("Adjacent block halves must align cleanly", leftCrop.u1 <= rightCrop.u0 + 0.02f)
        assertTrue("Vertically centered square mosaic crops top/bottom symmetrically", leftCrop.v0 > 0.10f)

        // 6) Shard focal spots & zoomed crop stay within [0,1] with zoom >= 2x
        val edgePixels = IntArray(40 * 40) { i ->
            val x = i % 40
            if (x in 15..25) 0xFFFFFFFF.toInt() else 0xFF101010.toInt()
        }
        val spots = findAlbumCoverFocalSpots(edgePixels, 40)
        assertTrue(spots.isNotEmpty())
        val shardCrop = computeAlbumShardNormalizedCrop("track_1", 200f, 200f, spots)
        assertTrue(shardCrop.u0 >= 0f && shardCrop.u1 <= 1f && shardCrop.v0 >= 0f && shardCrop.v1 <= 1f)
        assertTrue("Shard must zoom >= 2x (span <= 0.50)", (shardCrop.u1 - shardCrop.u0) <= 0.51f)
    }
}
