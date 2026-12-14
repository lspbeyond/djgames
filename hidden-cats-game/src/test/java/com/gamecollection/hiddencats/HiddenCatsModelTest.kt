package com.gamecollection.hiddencats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenCatsModelTest {
    @Test
    fun tappingCatFindsItAndScores() {
        val model = HiddenCatsModel()
        assertEquals(HiddenCatsModel.Result.FOUND, model.tap(1, 1))
        assertEquals(1, model.foundCount())
        assertTrue(model.score > 0)
    }

    @Test
    fun tappingNearCatReturnsNearWithoutFinding() {
        val model = HiddenCatsModel()
        assertEquals(HiddenCatsModel.Result.NEAR, model.tap(0, 1))
        assertEquals(0, model.foundCount())
        assertEquals(1, model.misses)
    }

    @Test
    fun hintMarksAnUnfoundCatAndUsesHint() {
        val model = HiddenCatsModel()
        assertEquals(HiddenCatsModel.Result.HINTED, model.hint())
        assertEquals(2, model.hints)
        assertEquals(HiddenCatsModel.Cell.MARKED, model.cellAt(1, 1))
    }

    @Test
    fun allCatsFoundCompletesScene() {
        val model = HiddenCatsModel()
        val positions = model.catPositions().toList()
        positions.dropLast(1).forEach { point ->
            assertEquals(HiddenCatsModel.Result.FOUND, model.tap(point.x, point.y))
        }
        val last = positions.last()
        assertEquals(HiddenCatsModel.Result.COMPLETED, model.tap(last.x, last.y))
        assertTrue(model.completed)
        assertEquals(5, model.foundCount())
    }

    @Test
    fun resetClearsProgress() {
        val model = HiddenCatsModel()
        model.tap(1, 1)
        model.hint()
        model.reset()
        assertEquals(0, model.foundCount())
        assertEquals(3, model.hints)
        assertFalse(model.completed)
    }
}
