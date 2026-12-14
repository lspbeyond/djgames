package com.gamecollection.runner

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.random.Random

class RunnerModelTest {
    @Test fun resetStartsReady() { val game = RunnerModel(Random(1)); game.reset(); assertEquals(RunnerModel.State.READY, game.state); assertEquals(1, game.lane) }
    @Test fun jumpLeavesGround() { val game = RunnerModel(Random(1)); game.reset(); game.jump(); game.update(.1f); assertTrue(game.vertical > 0f) }
}
