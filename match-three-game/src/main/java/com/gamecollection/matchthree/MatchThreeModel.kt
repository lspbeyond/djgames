package com.gamecollection.matchthree

import kotlin.random.Random

class MatchThreeModel(private val random: Random = Random.Default) {
    enum class Result { SWAPPED, NO_MATCH, CLEARED, GAME_OVER, COMPLETED }
    companion object { const val SIZE = 8; const val COLORS = 6; const val MAX_MOVES = 30 }
    private val board = Array(SIZE) { IntArray(SIZE) }
    var score = 0; private set
    var moves = MAX_MOVES; private set
    var combo = 0; private set
    var gameOver = false; private set
    var won = false; private set
    var selected: Cell? = null; private set
    data class Cell(val row: Int, val col: Int)

    init { reset() }
    fun reset() { score = 0; moves = MAX_MOVES; combo = 0; gameOver = false; won = false; selected = null; fillBoard() }
    fun valueAt(row: Int, col: Int): Int = board[row][col]
    fun select(row: Int, col: Int): Result {
        if (gameOver || row !in 0 until SIZE || col !in 0 until SIZE) return Result.GAME_OVER
        val cell = Cell(row, col); val first = selected
        if (first == null) { selected = cell; return Result.SWAPPED }
        selected = null
        if (kotlin.math.abs(first.row - row) + kotlin.math.abs(first.col - col) != 1) { selected = cell; return Result.NO_MATCH }
        swap(first, cell)
        val matches = findMatches()
        if (matches.isEmpty()) { swap(first, cell); combo = 0; return Result.NO_MATCH }
        moves--; var chain = 0
        while (true) {
            val current = findMatches(); if (current.isEmpty()) break
            chain++; combo = chain; current.forEach { board[it.row][it.col] = 0 }
            score += current.size * 10 * chain
            collapse()
        }
        if (moves <= 0) { gameOver = true; won = score >= 1000; return if (won) Result.COMPLETED else Result.GAME_OVER }
        return Result.CLEARED
    }
    fun findMatches(): Set<Cell> {
        val found = linkedSetOf<Cell>()
        for (r in 0 until SIZE) { var start = 0; while (start < SIZE) { val value = board[r][start]; var end = start + 1; while (end < SIZE && value != 0 && board[r][end] == value) end++; if (value != 0 && end - start >= 3) for (c in start until end) found += Cell(r, c); start = end } }
        for (c in 0 until SIZE) { var start = 0; while (start < SIZE) { val value = board[start][c]; var end = start + 1; while (end < SIZE && value != 0 && board[end][c] == value) end++; if (value != 0 && end - start >= 3) for (r in start until end) found += Cell(r, c); start = end } }
        return found
    }
    private fun fillBoard() { for (r in 0 until SIZE) for (c in 0 until SIZE) { var v: Int; do { v = random.nextInt(1, COLORS + 1); board[r][c] = v } while (findMatches().contains(Cell(r, c))) } }
    private fun swap(a: Cell, b: Cell) { val t = board[a.row][a.col]; board[a.row][a.col] = board[b.row][b.col]; board[b.row][b.col] = t }
    private fun collapse() { for (c in 0 until SIZE) { val values = (SIZE - 1 downTo 0).mapNotNull { r -> board[r][c].takeIf { it != 0 } }.toMutableList(); for (r in SIZE - 1 downTo 0) board[r][c] = if (values.isNotEmpty()) values.removeAt(0) else random.nextInt(1, COLORS + 1) } }
}
