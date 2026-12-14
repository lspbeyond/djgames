package com.gamecollection.illusionvalley

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IllusionValleyModelTest {

    @Test
    fun firstLevelRequiresRotationForIllusionBridge() {
        val model = IllusionValleyModel()

        assertEquals(IllusionValleyModel.MoveResult.MOVED, model.moveTo(1))
        assertEquals(IllusionValleyModel.MoveResult.MOVED, model.moveTo(2))
        assertFalse(model.canMove(2, 3))

        model.rotateWorld()

        assertTrue(model.canMove(2, 3))
        assertEquals(IllusionValleyModel.MoveResult.MOVED, model.moveTo(3))
        assertEquals(IllusionValleyModel.MoveResult.COMPLETED, model.moveTo(4))
    }

    @Test
    fun allLevelsHaveASolvableRoute() {
        val model = IllusionValleyModel()

        solveFirst(model)
        assertTrue(model.nextLevel())

        solveSecond(model)
        assertTrue(model.nextLevel())

        solveThird(model)
        assertTrue(model.isLastLevelComplete())
    }

    private fun solveFirst(model: IllusionValleyModel) {
        model.moveTo(1)
        model.moveTo(2)
        model.rotateWorld()
        model.moveTo(3)
        assertEquals(IllusionValleyModel.MoveResult.COMPLETED, model.moveTo(4))
    }

    private fun solveSecond(model: IllusionValleyModel) {
        model.moveTo(1)
        repeat(2) { model.rotateWorld() }
        model.moveTo(2)
        model.moveTo(3)
        model.moveTo(4)
        repeat(2) { model.rotateWorld() }
        assertEquals(IllusionValleyModel.MoveResult.COMPLETED, model.moveTo(5))
    }

    private fun solveThird(model: IllusionValleyModel) {
        model.moveTo(1)
        model.moveTo(2)
        repeat(3) { model.rotateWorld() }
        model.moveTo(3)
        model.moveTo(4)
        repeat(2) { model.rotateWorld() }
        model.moveTo(5)
        assertEquals(IllusionValleyModel.MoveResult.COMPLETED, model.moveTo(6))
    }
}
