package com.gamecollection.duoillusion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuoIllusionModelTest {

    @Test
    fun firstLevelNeedsGuideSwitchForSparkRoute() {
        val model = DuoIllusionModel()

        model.selectActor(DuoIllusionModel.Actor.SPARK)
        model.moveSelectedTo(6)
        assertFalse(model.canMove(6, 7))

        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        model.moveSelectedTo(1)
        model.moveSelectedTo(2)

        assertTrue(model.canMove(6, 7))
    }

    @Test
    fun allLevelsHaveSolvableRoutes() {
        val model = DuoIllusionModel()

        solveFirst(model)
        assertTrue(model.nextLevel())

        solveSecond(model)
        assertTrue(model.nextLevel())

        solveThird(model)
        assertTrue(model.isLastLevelComplete())
    }

    private fun solveFirst(model: DuoIllusionModel) {
        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        model.moveSelectedTo(1)
        model.moveSelectedTo(2)

        model.selectActor(DuoIllusionModel.Actor.SPARK)
        model.moveSelectedTo(6)
        model.moveSelectedTo(7)
        model.moveSelectedTo(4)

        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        model.moveSelectedTo(3)
        assertEquals(DuoIllusionModel.MoveResult.COMPLETED, model.moveSelectedTo(8))
    }

    private fun solveSecond(model: DuoIllusionModel) {
        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        model.moveSelectedTo(1)
        model.moveSelectedTo(2)
        model.rotateWorld()

        model.selectActor(DuoIllusionModel.Actor.SPARK)
        model.moveSelectedTo(5)
        model.moveSelectedTo(6)
        model.moveSelectedTo(7)
        model.moveSelectedTo(8)

        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        assertEquals(DuoIllusionModel.MoveResult.COMPLETED, model.moveSelectedTo(3))
    }

    private fun solveThird(model: DuoIllusionModel) {
        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        model.moveSelectedTo(1)
        model.moveSelectedTo(2)

        model.selectActor(DuoIllusionModel.Actor.SPARK)
        model.moveSelectedTo(5)
        model.moveSelectedTo(6)
        model.moveSelectedTo(7)
        repeat(2) { model.rotateWorld() }
        model.moveSelectedTo(8)
        model.moveSelectedTo(9)

        model.selectActor(DuoIllusionModel.Actor.GUIDE)
        assertEquals(DuoIllusionModel.MoveResult.COMPLETED, model.moveSelectedTo(3))
    }
}
