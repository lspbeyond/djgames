package com.gamecollection.linkmatch

import java.util.ArrayDeque

class LinkMatchModel(
    initialGrid: IntArray = DEFAULT_GRID.copyOf(),
    val width: Int = WIDTH,
    val height: Int = HEIGHT
) {

    data class Cell(val row: Int, val col: Int)
    data class LinkPath(val points: List<Cell>, val turns: Int)

    enum class MatchResult {
        SELECTED,
        CLEARED,
        BLOCKED,
        MISMATCH,
        COMPLETED,
        IGNORED
    }

    private data class Step(
        val row: Int,
        val col: Int,
        val dir: Int,
        val turns: Int,
        val path: List<Cell>
    )

    private val grid = initialGrid.copyOf()

    var selected: Cell? = null
        private set
    var score = 0
        private set
    var clearedPairs = 0
        private set
    var completed = false
        private set
    var lastPath: LinkPath? = null
        private set

    init {
        require(grid.size == width * height)
    }

    fun valueAt(row: Int, col: Int): Int = grid[index(row, col)]

    fun isEmpty(row: Int, col: Int): Boolean = valueAt(row, col) == 0

    fun select(row: Int, col: Int): MatchResult {
        if (row !in 0 until height || col !in 0 until width || completed) return MatchResult.IGNORED
        if (isEmpty(row, col)) {
            selected = null
            lastPath = null
            return MatchResult.IGNORED
        }

        val current = Cell(row, col)
        val previous = selected
        if (previous == null || previous == current) {
            selected = current
            lastPath = null
            return MatchResult.SELECTED
        }

        val result = tryMatch(previous, current)
        selected = if (result == MatchResult.CLEARED || result == MatchResult.COMPLETED) null else current
        return result
    }

    fun tryMatch(first: Cell, second: Cell): MatchResult {
        if (first == second) return MatchResult.IGNORED
        val firstValue = valueAt(first.row, first.col)
        val secondValue = valueAt(second.row, second.col)
        if (firstValue == 0 || secondValue == 0) return MatchResult.IGNORED
        if (firstValue != secondValue) {
            lastPath = null
            return MatchResult.MISMATCH
        }
        val path = findPath(first, second) ?: run {
            lastPath = null
            return MatchResult.BLOCKED
        }
        grid[index(first.row, first.col)] = 0
        grid[index(second.row, second.col)] = 0
        clearedPairs++
        score += 20 + (2 - path.turns).coerceAtLeast(0) * 5
        lastPath = path
        completed = grid.all { it == 0 }
        return if (completed) MatchResult.COMPLETED else MatchResult.CLEARED
    }

    fun findPath(first: Cell, second: Cell): LinkPath? {
        if (first == second) return null
        if (valueAt(first.row, first.col) == 0 || valueAt(second.row, second.col) == 0) return null
        val queue = ArrayDeque<Step>()
        val bestTurns = mutableMapOf<Triple<Int, Int, Int>, Int>()
        val directions = intArrayOf(-1, 0, 1, 0, -1)

        for (dir in 0..3) {
            val nr = first.row + directions[dir]
            val nc = first.col + directions[dir + 1]
            if (canPass(nr, nc, second)) {
                val step = Step(nr, nc, dir, 0, listOf(first, Cell(nr, nc)))
                queue.add(step)
                bestTurns[Triple(nr, nc, dir)] = 0
            }
        }

        while (queue.isNotEmpty()) {
            val step = queue.removeFirst()
            if (step.row == second.row && step.col == second.col) {
                return LinkPath(compactPath(step.path), step.turns)
            }
            for (nextDir in 0..3) {
                val nextTurns = step.turns + if (nextDir == step.dir) 0 else 1
                if (nextTurns > 2) continue
                val nr = step.row + directions[nextDir]
                val nc = step.col + directions[nextDir + 1]
                if (!canPass(nr, nc, second)) continue
                val key = Triple(nr, nc, nextDir)
                if ((bestTurns[key] ?: Int.MAX_VALUE) <= nextTurns) continue
                bestTurns[key] = nextTurns
                queue.add(Step(nr, nc, nextDir, nextTurns, step.path + Cell(nr, nc)))
            }
        }
        return null
    }

    fun hintPair(): Pair<Cell, Cell>? {
        val cells = mutableListOf<Cell>()
        for (row in 0 until height) {
            for (col in 0 until width) {
                if (!isEmpty(row, col)) cells.add(Cell(row, col))
            }
        }
        for (i in 0 until cells.lastIndex) {
            for (j in i + 1 until cells.size) {
                if (valueAt(cells[i].row, cells[i].col) == valueAt(cells[j].row, cells[j].col) &&
                    findPath(cells[i], cells[j]) != null
                ) {
                    return cells[i] to cells[j]
                }
            }
        }
        return null
    }

    fun shuffleRemaining() {
        val positions = mutableListOf<Int>()
        val values = mutableListOf<Int>()
        grid.forEachIndexed { index, value ->
            if (value != 0) {
                positions.add(index)
                values.add(value)
            }
        }
        values.reverse()
        positions.forEachIndexed { i, position -> grid[position] = values[i] }
        selected = null
        lastPath = null
    }

    fun reset() {
        DEFAULT_GRID.copyInto(grid)
        selected = null
        score = 0
        clearedPairs = 0
        completed = false
        lastPath = null
    }

    private fun canPass(row: Int, col: Int, target: Cell): Boolean {
        if (row == target.row && col == target.col) return true
        if (row !in -1..height || col !in -1..width) return false
        if (row !in 0 until height || col !in 0 until width) return true
        return isEmpty(row, col)
    }

    private fun compactPath(path: List<Cell>): List<Cell> {
        if (path.size <= 2) return path
        val compact = mutableListOf(path.first())
        for (i in 1 until path.lastIndex) {
            val prev = path[i - 1]
            val cur = path[i]
            val next = path[i + 1]
            val sameLine = (prev.row == cur.row && cur.row == next.row) ||
                (prev.col == cur.col && cur.col == next.col)
            if (!sameLine) compact.add(cur)
        }
        compact.add(path.last())
        return compact
    }

    fun index(row: Int, col: Int): Int = row * width + col

    companion object {
        const val WIDTH = 8
        const val HEIGHT = 6

        val DEFAULT_GRID = intArrayOf(
            1, 1, 2, 2, 3, 3, 4, 4,
            5, 5, 6, 6, 7, 7, 8, 8,
            9, 9, 10, 10, 11, 11, 12, 12,
            12, 12, 11, 11, 10, 10, 9, 9,
            8, 8, 7, 7, 6, 6, 5, 5,
            4, 4, 3, 3, 2, 2, 1, 1
        )
    }
}
