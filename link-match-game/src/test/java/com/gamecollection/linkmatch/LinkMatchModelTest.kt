package com.gamecollection.linkmatch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkMatchModelTest {

    @Test
    fun adjacentSameTilesCanBeCleared() {
        val model = LinkMatchModel()

        assertEquals(LinkMatchModel.MatchResult.CLEARED, model.tryMatch(LinkMatchModel.Cell(0, 0), LinkMatchModel.Cell(0, 1)))
        assertEquals(0, model.valueAt(0, 0))
        assertEquals(0, model.valueAt(0, 1))
    }

    @Test
    fun mismatchedTilesAreRejected() {
        val model = LinkMatchModel()

        assertEquals(LinkMatchModel.MatchResult.MISMATCH, model.tryMatch(LinkMatchModel.Cell(0, 0), LinkMatchModel.Cell(0, 2)))
    }

    @Test
    fun twoTurnPathCanUseOuterBorder() {
        val grid = IntArray(LinkMatchModel.WIDTH * LinkMatchModel.HEIGHT)
        grid[0] = 1
        grid[LinkMatchModel.WIDTH - 1] = 1
        for (col in 1 until LinkMatchModel.WIDTH - 1) {
            grid[col] = 2
        }
        val model = LinkMatchModel(grid)

        val path = model.findPath(LinkMatchModel.Cell(0, 0), LinkMatchModel.Cell(0, LinkMatchModel.WIDTH - 1))

        assertNotNull(path)
        assertTrue(path!!.turns <= 2)
    }

    @Test
    fun blockedWhenMoreThanTwoTurnsRequired() {
        val grid = IntArray(LinkMatchModel.WIDTH * LinkMatchModel.HEIGHT)
        grid[modelIndex(1, 1)] = 1
        grid[modelIndex(1, 5)] = 1
        grid[modelIndex(1, 2)] = 2
        grid[modelIndex(0, 1)] = 2
        grid[modelIndex(2, 1)] = 2
        grid[modelIndex(0, 5)] = 2
        grid[modelIndex(2, 5)] = 2
        grid[modelIndex(1, 4)] = 2
        val model = LinkMatchModel(grid)

        assertNull(model.findPath(LinkMatchModel.Cell(1, 1), LinkMatchModel.Cell(1, 5)))
    }

    @Test
    fun defaultBoardCanBeCompletelySolved() {
        val model = LinkMatchModel()

        for (row in 0 until model.height) {
            var col = 0
            while (col < model.width) {
                val result = model.tryMatch(LinkMatchModel.Cell(row, col), LinkMatchModel.Cell(row, col + 1))
                if (row == model.height - 1 && col == model.width - 2) {
                    assertEquals(LinkMatchModel.MatchResult.COMPLETED, result)
                } else {
                    assertEquals(LinkMatchModel.MatchResult.CLEARED, result)
                }
                col += 2
            }
        }

        assertTrue(model.completed)
        assertEquals(24, model.clearedPairs)
    }

    private fun modelIndex(row: Int, col: Int): Int {
        return row * LinkMatchModel.WIDTH + col
    }
}
