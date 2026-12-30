package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.audio.SpatialAudioFxController
import com.example.foliaspatial.p7f3a9c12.player.ShuffleRoundPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AudioFxAndShuffleTest {

    @Test
    fun interpolateBandGainMb_exactFiveBandMatch() {
        val canonical = listOf(-4, 0, 3, 6, -2)
        val actual = (0 until 5).map { idx ->
            SpatialAudioFxController.interpolateBandGainMb(
                canonical5Db = canonical,
                targetBandIndex = idx,
                targetBandCount = 5,
                minMb = -1500,
                maxMb = 1500,
            ).toInt()
        }
        assertEquals(listOf(-400, 0, 300, 600, -200), actual)
    }

    @Test
    fun interpolateBandGainMb_tenBandSmoothInterpolation() {
        val canonical = listOf(0, 9, 0, -9, 9)
        val tenBands = (0 until 10).map { idx ->
            SpatialAudioFxController.interpolateBandGainMb(
                canonical5Db = canonical,
                targetBandIndex = idx,
                targetBandCount = 10,
                minMb = -1500,
                maxMb = 1500,
            ).toInt()
        }
        // Endpoints match canonical first/last band exactly.
        assertEquals(0, tenBands.first())
        assertEquals(900, tenBands.last())
        // Position 1 => 4/9 between 0dB and 9dB => 400mB; position 2 => 8/9 => 800mB.
        assertEquals(400, tenBands[1])
        assertEquals(800, tenBands[2])
        // Position 3 => 12/9 = 1 + 1/3 between 9dB and 0dB => 600mB.
        assertEquals(600, tenBands[3])
        // Position 6 => 24/9 = 2 + 2/3 between 0dB and -9dB => -600mB.
        assertEquals(-600, tenBands[6])
        // Position 8 => 32/9 = 3 + 5/9 between -9dB and 9dB => +100mB.
        assertEquals(100, tenBands[8])
    }

    @Test
    fun interpolateBandGainMb_clampsToHardwareBounds() {
        val extreme = listOf(-25, -12, 0, 12, 30)
        assertEquals(
            (-1000).toShort(),
            SpatialAudioFxController.interpolateBandGainMb(extreme, 0, 5, -1000, 900),
        )
        assertEquals(
            900.toShort(),
            SpatialAudioFxController.interpolateBandGainMb(extreme, 4, 5, -1000, 900),
        )
        // Reversed bounds are handled defensively.
        assertEquals(
            900.toShort(),
            SpatialAudioFxController.interpolateBandGainMb(extreme, 4, 5, 900, -1000),
        )
    }

    @Test
    fun interpolateBandGainMb_emptyAndDegenerateInputsSafe() {
        assertEquals(
            0.toShort(),
            SpatialAudioFxController.interpolateBandGainMb(emptyList(), 0, 5, -1500, 1500),
        )
        assertEquals(
            100.toShort(),
            SpatialAudioFxController.interpolateBandGainMb(emptyList(), 0, 5, 100, 500),
        )
        assertEquals(
            0.toShort(),
            SpatialAudioFxController.interpolateBandGainMb(listOf(1, 2, 3, 4, 5), 0, 0, -1500, 1500),
        )
        assertEquals(
            300.toShort(),
            SpatialAudioFxController.interpolateBandGainMb(listOf(1, 2, 3, 4, 5), 0, 1, -1500, 1500),
        )
    }

    @Test
    fun shuffleRoundPlanner_handlesEdgeCases() {
        val planner = ShuffleRoundPlanner()
        val rng = Random(42)
        assertEquals(-1, planner.nextIndex(emptyList(), 0, roundNoRepeat = true, random = rng))
        assertEquals(-1, planner.nextIndex(emptyList(), -1, roundNoRepeat = false, random = rng))
        assertEquals(0, planner.nextIndex(listOf("only"), 0, roundNoRepeat = true, random = rng))
        assertEquals(0, planner.nextIndex(listOf("only"), 0, roundNoRepeat = false, random = rng))
    }

    @Test
    fun shuffleRoundPlanner_fullPermutationWithoutRepeatsAndNoConsecutiveBoundaryRepeat() {
        val tracks = (0 until 8).map { "t$it" }
        val planner = ShuffleRoundPlanner()
        val rng = Random(2026)

        var current = 0
        val round1 = mutableListOf(tracks[current])
        repeat(tracks.size - 1) {
            val next = planner.nextIndex(tracks, current, roundNoRepeat = true, random = rng)
            assertTrue("Index out of range: $next", next in tracks.indices)
            assertNotEquals("Immediate repeat at round 1 step", current, next)
            current = next
            round1.add(tracks[current])
        }

        assertEquals("Round 1 must visit all 8 tracks", 8, round1.size)
        assertEquals("Round 1 must contain zero duplicates", 8, round1.toSet().size)
        assertEquals(tracks.toSet(), round1.toSet())

        // Crossing into round 2 must never repeat the track that just finished round 1.
        val lastRound1 = current
        val firstRound2 = planner.nextIndex(tracks, lastRound1, roundNoRepeat = true, random = rng)
        assertTrue(firstRound2 in tracks.indices)
        assertNotEquals("Boundary consecutive duplicate detected", lastRound1, firstRound2)

        // Verify multiple subsequent transitions also never produce consecutive duplicates.
        current = firstRound2
        repeat(40) {
            val next = planner.nextIndex(tracks, current, roundNoRepeat = true, random = rng)
            assertTrue(next in tracks.indices)
            assertNotEquals("Consecutive duplicate at transition $it", current, next)
            current = next
        }
    }

    @Test
    fun shuffleRoundPlanner_poolChangeResetsRoundSafely() {
        val poolA = listOf("a1", "a2", "a3", "a4")
        val poolB = listOf("b1", "b2", "b3", "b4", "b5")
        val planner = ShuffleRoundPlanner()
        val rng = Random(99)

        // Partially consume pool A.
        var current = 0
        current = planner.nextIndex(poolA, current, roundNoRepeat = true, random = rng)
        current = planner.nextIndex(poolA, current, roundNoRepeat = true, random = rng)

        // Switch to pool B starting at index 2.
        current = 2
        val poolBSeen = mutableListOf(poolB[current])
        repeat(poolB.size - 1) {
            val next = planner.nextIndex(poolB, current, roundNoRepeat = true, random = rng)
            assertTrue(next in poolB.indices)
            assertNotEquals(current, next)
            current = next
            poolBSeen.add(poolB[current])
        }

        assertEquals("New pool must complete a full unique round", poolB.toSet(), poolBSeen.toSet())

        // Reset explicitly and verify fresh unique round again.
        planner.reset()
        current = 0
        val afterReset = mutableListOf(poolA[current])
        repeat(poolA.size - 1) {
            val next = planner.nextIndex(poolA, current, roundNoRepeat = true, random = rng)
            assertNotEquals(current, next)
            current = next
            afterReset.add(poolA[current])
        }
        assertEquals(poolA.toSet(), afterReset.toSet())
    }

    @Test
    fun shuffleRoundPlanner_standardModeAvoidsSameTrackRepeat() {
        val tracks = listOf("x0", "x1", "x2", "x3", "x4")
        val planner = ShuffleRoundPlanner()
        val rng = Random(7)

        var current = 1
        repeat(100) {
            val next = planner.nextIndex(tracks, current, roundNoRepeat = false, random = rng)
            assertTrue(next in tracks.indices)
            assertNotEquals("Same-track repeat in standard shuffle at step $it", current, next)
            current = next
        }
    }
}
