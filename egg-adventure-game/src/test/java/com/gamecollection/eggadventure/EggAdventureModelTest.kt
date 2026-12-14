package com.gamecollection.eggadventure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EggAdventureModelTest {

    @Test
    fun firstLevelCollectsKeyBeforeDoorCompletion() {
        val model = EggAdventureModel()

        repeat(2) { model.perform(EggAdventureModel.Action.RIGHT) }
        assertTrue(model.hasKey)
        repeat(3) { model.perform(EggAdventureModel.Action.RIGHT) }

        assertTrue(model.completed)
    }

    @Test
    fun buttonOpensBridgeAndAllowsSecondLevelCompletion() {
        val model = EggAdventureModel()
        solveFirst(model)
        model.nextLevel()

        repeat(2) { model.perform(EggAdventureModel.Action.RIGHT) }
        assertEquals(EggAdventureModel.Tile.BUTTON, model.tileAt(model.player.row, model.player.col))
        model.perform(EggAdventureModel.Action.USE)
        assertTrue(model.bridgeOpen)
        repeat(3) { model.perform(EggAdventureModel.Action.RIGHT) }

        assertTrue(model.completed)
    }

    @Test
    fun spikeFailsUnlessJumpedOver() {
        val model = EggAdventureModel()
        solveFirst(model)
        model.nextLevel()
        solveSecond(model)
        model.nextLevel()

        repeat(2) { model.perform(EggAdventureModel.Action.RIGHT) }
        assertTrue(model.failed)

        model.resetCurrentLevel()
        model.perform(EggAdventureModel.Action.RIGHT)
        model.perform(EggAdventureModel.Action.JUMP)
        model.perform(EggAdventureModel.Action.RIGHT)
        model.perform(EggAdventureModel.Action.RIGHT)

        assertTrue(model.completed)
        assertTrue(model.isLastLevelComplete())
    }

    private fun solveFirst(model: EggAdventureModel) {
        repeat(2) { model.perform(EggAdventureModel.Action.RIGHT) }
        repeat(3) { model.perform(EggAdventureModel.Action.RIGHT) }
    }

    private fun solveSecond(model: EggAdventureModel) {
        repeat(2) { model.perform(EggAdventureModel.Action.RIGHT) }
        model.perform(EggAdventureModel.Action.USE)
        repeat(3) { model.perform(EggAdventureModel.Action.RIGHT) }
    }
}
