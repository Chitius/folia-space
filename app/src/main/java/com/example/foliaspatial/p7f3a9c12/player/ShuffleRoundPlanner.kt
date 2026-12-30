package com.example.foliaspatial.p7f3a9c12.player

import kotlin.random.Random

/**
 * Pure Kotlin stateful shuffle planner supporting round-based no-repeat permutations.
 * Tracks played track IDs within the active pool signature so each round visits every
 * track once without immediate consecutive duplicates across round boundaries.
 */
class ShuffleRoundPlanner {

    private val playedInRound: LinkedHashSet<String> = linkedSetOf()
    private var poolSignature: Set<String> = emptySet()

    fun nextIndex(
        trackIds: List<String>,
        currentIndex: Int,
        roundNoRepeat: Boolean,
        random: Random = Random.Default,
    ): Int {
        if (trackIds.isEmpty()) return -1
        if (trackIds.size == 1) return 0

        if (!roundNoRepeat) {
            val candidates = trackIds.indices.filter { it != currentIndex }
            return candidates[random.nextInt(candidates.size)]
        }

        val currentPool = trackIds.toSet()
        val currentId = trackIds.getOrNull(currentIndex)
        if (currentPool != poolSignature) {
            playedInRound.clear()
            poolSignature = currentPool
        }
        if (currentId != null) {
            playedInRound.add(currentId)
        }

        var candidates = trackIds.indices.filter { idx ->
            idx != currentIndex && trackIds[idx] !in playedInRound
        }
        if (candidates.isEmpty()) {
            playedInRound.clear()
            if (currentId != null) {
                playedInRound.add(currentId)
            }
            candidates = trackIds.indices.filter { idx ->
                idx != currentIndex && trackIds[idx] !in playedInRound
            }
            if (candidates.isEmpty()) {
                candidates = trackIds.indices.filter { it != currentIndex }
            }
        }

        val chosenIndex = candidates[random.nextInt(candidates.size)]
        playedInRound.add(trackIds[chosenIndex])
        return chosenIndex
    }

    fun reset() {
        playedInRound.clear()
        poolSignature = emptySet()
    }
}
