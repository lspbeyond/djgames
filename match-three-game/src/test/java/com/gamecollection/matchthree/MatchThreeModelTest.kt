package com.gamecollection.matchthree

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.random.Random

class MatchThreeModelTest {
    @Test fun boardHasNoInitialMatches() { assertTrue(MatchThreeModel(Random(7)).findMatches().isEmpty()) }
    @Test fun resetRestoresMoves() { val game = MatchThreeModel(Random(2)); game.reset(); assertEquals(MatchThreeModel.MAX_MOVES, game.moves) }
}
