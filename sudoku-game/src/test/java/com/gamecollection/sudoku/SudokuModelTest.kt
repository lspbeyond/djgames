package com.gamecollection.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuModelTest {

    @Test
    fun fixedCellsCannotBeChanged() {
        val model = SudokuModel()

        model.select(0, 0)

        assertTrue(model.isFixed(0, 0))
        assertEquals(SudokuModel.SetResult.IGNORED, model.setSelectedValue(9))
        assertEquals(5, model.valueAt(0, 0))
    }

    @Test
    fun wrongNumberIncrementsMistakes() {
        val model = SudokuModel()

        model.select(0, 2)

        assertEquals(SudokuModel.SetResult.MISTAKE, model.setSelectedValue(9))
        assertTrue(model.isWrong(0, 2))
        assertEquals(1, model.mistakes)
    }

    @Test
    fun puzzleCanBeSolvedFromSolution() {
        val model = SudokuModel()
        val solution = model.currentPuzzle.solution

        for (row in 0..8) {
            for (col in 0..8) {
                if (!model.isFixed(row, col)) {
                    model.select(row, col)
                    model.setSelectedValue(solution[row * 9 + col])
                }
            }
        }

        assertTrue(model.completed)
        assertTrue(model.isSolved())
    }

    @Test
    fun candidateValuesRespectRowColumnAndBox() {
        val model = SudokuModel()

        val candidates = model.candidateValues(0, 2)

        assertTrue(4 in candidates)
        assertFalse(5 in candidates)
        assertFalse(3 in candidates)
    }
}
