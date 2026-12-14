package com.gamecollection.sudoku

class SudokuModel {

    data class Puzzle(
        val givens: IntArray,
        val solution: IntArray,
        val name: String
    ) {
        init {
            require(givens.size == CELL_COUNT)
            require(solution.size == CELL_COUNT)
        }
    }

    private val puzzles = listOf(
        Puzzle(
            givens = intArrayOf(
                5, 3, 0, 0, 7, 0, 0, 0, 0,
                6, 0, 0, 1, 9, 5, 0, 0, 0,
                0, 9, 8, 0, 0, 0, 0, 6, 0,
                8, 0, 0, 0, 6, 0, 0, 0, 3,
                4, 0, 0, 8, 0, 3, 0, 0, 1,
                7, 0, 0, 0, 2, 0, 0, 0, 6,
                0, 6, 0, 0, 0, 0, 2, 8, 0,
                0, 0, 0, 4, 1, 9, 0, 0, 5,
                0, 0, 0, 0, 8, 0, 0, 7, 9
            ),
            solution = intArrayOf(
                5, 3, 4, 6, 7, 8, 9, 1, 2,
                6, 7, 2, 1, 9, 5, 3, 4, 8,
                1, 9, 8, 3, 4, 2, 5, 6, 7,
                8, 5, 9, 7, 6, 1, 4, 2, 3,
                4, 2, 6, 8, 5, 3, 7, 9, 1,
                7, 1, 3, 9, 2, 4, 8, 5, 6,
                9, 6, 1, 5, 3, 7, 2, 8, 4,
                2, 8, 7, 4, 1, 9, 6, 3, 5,
                3, 4, 5, 2, 8, 6, 1, 7, 9
            ),
            name = "经典入门"
        ),
        Puzzle(
            givens = intArrayOf(
                0, 0, 0, 2, 6, 0, 7, 0, 1,
                6, 8, 0, 0, 7, 0, 0, 9, 0,
                1, 9, 0, 0, 0, 4, 5, 0, 0,
                8, 2, 0, 1, 0, 0, 0, 4, 0,
                0, 0, 4, 6, 0, 2, 9, 0, 0,
                0, 5, 0, 0, 0, 3, 0, 2, 8,
                0, 0, 9, 3, 0, 0, 0, 7, 4,
                0, 4, 0, 0, 5, 0, 0, 3, 6,
                7, 0, 3, 0, 1, 8, 0, 0, 0
            ),
            solution = intArrayOf(
                4, 3, 5, 2, 6, 9, 7, 8, 1,
                6, 8, 2, 5, 7, 1, 4, 9, 3,
                1, 9, 7, 8, 3, 4, 5, 6, 2,
                8, 2, 6, 1, 9, 5, 3, 4, 7,
                3, 7, 4, 6, 8, 2, 9, 1, 5,
                9, 5, 1, 7, 4, 3, 6, 2, 8,
                5, 1, 9, 3, 2, 6, 8, 7, 4,
                2, 4, 8, 9, 5, 7, 1, 3, 6,
                7, 6, 3, 4, 1, 8, 2, 5, 9
            ),
            name = "湖畔中级"
        )
    )

    var puzzleIndex = 0
        private set
    var selectedRow = 0
        private set
    var selectedCol = 0
        private set
    var mistakes = 0
        private set
    var completed = false
        private set

    private val cells = IntArray(CELL_COUNT)
    private val fixed = BooleanArray(CELL_COUNT)

    val currentPuzzle: Puzzle
        get() = puzzles[puzzleIndex]

    init {
        loadPuzzle(0)
    }

    fun select(row: Int, col: Int): Boolean {
        if (row !in 0..8 || col !in 0..8) return false
        selectedRow = row
        selectedCol = col
        return true
    }

    fun valueAt(row: Int, col: Int): Int = cells[index(row, col)]

    fun isFixed(row: Int, col: Int): Boolean = fixed[index(row, col)]

    fun isWrong(row: Int, col: Int): Boolean {
        val value = valueAt(row, col)
        return value != 0 && value != currentPuzzle.solution[index(row, col)]
    }

    fun setSelectedValue(value: Int): SetResult {
        if (value !in 0..9) return SetResult.IGNORED
        val index = index(selectedRow, selectedCol)
        if (fixed[index] || completed) return SetResult.IGNORED
        cells[index] = value
        if (value != 0 && value != currentPuzzle.solution[index]) {
            mistakes++
            return SetResult.MISTAKE
        }
        completed = isSolved()
        return if (completed) SetResult.COMPLETED else SetResult.PLACED
    }

    fun fillHint(): Boolean {
        if (completed) return false
        val emptyIndex = cells.indices.firstOrNull { cells[it] == 0 } ?: return false
        cells[emptyIndex] = currentPuzzle.solution[emptyIndex]
        completed = isSolved()
        return true
    }

    fun resetCurrentPuzzle() {
        loadPuzzle(puzzleIndex)
    }

    fun nextPuzzle() {
        loadPuzzle((puzzleIndex + 1) % puzzles.size)
    }

    fun candidateValues(row: Int, col: Int): Set<Int> {
        if (valueAt(row, col) != 0) return emptySet()
        return (1..9).filter { canPlace(row, col, it) }.toSet()
    }

    fun isSolved(): Boolean {
        return cells.contentEquals(currentPuzzle.solution)
    }

    fun filledCount(): Int = cells.count { it != 0 }

    private fun loadPuzzle(index: Int) {
        puzzleIndex = index
        currentPuzzle.givens.copyInto(cells)
        currentPuzzle.givens.forEachIndexed { cellIndex, value -> fixed[cellIndex] = value != 0 }
        selectedRow = 0
        selectedCol = 0
        mistakes = 0
        completed = false
    }

    private fun canPlace(row: Int, col: Int, value: Int): Boolean {
        for (i in 0 until 9) {
            if (cells[index(row, i)] == value) return false
            if (cells[index(i, col)] == value) return false
        }
        val startRow = row / 3 * 3
        val startCol = col / 3 * 3
        for (r in startRow until startRow + 3) {
            for (c in startCol until startCol + 3) {
                if (cells[index(r, c)] == value) return false
            }
        }
        return true
    }

    private fun index(row: Int, col: Int): Int = row * 9 + col

    enum class SetResult {
        PLACED,
        MISTAKE,
        COMPLETED,
        IGNORED
    }

    companion object {
        const val CELL_COUNT = 81
    }
}
