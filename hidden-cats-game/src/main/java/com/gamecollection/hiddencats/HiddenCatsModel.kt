package com.gamecollection.hiddencats

import kotlin.math.abs

class HiddenCatsModel {
    enum class Cell { EMPTY, PROP, CAT, FOUND, MARKED }
    enum class Result { FOUND, NEAR, MISS, ALREADY, HINTED, COMPLETED, NO_HINTS }
    data class Point(val x: Int, val y: Int)
    data class Snapshot(val found: Int, val total: Int, val misses: Int, val hints: Int, val score: Int, val completed: Boolean)

    val width = 8
    val height = 6
    private val cats = setOf(Point(1, 1), Point(5, 0), Point(6, 3), Point(2, 4), Point(4, 5))
    private val props = setOf(Point(0, 0), Point(3, 1), Point(7, 1), Point(1, 3), Point(5, 4), Point(7, 5))
    private val foundCats = mutableSetOf<Point>()
    private val marked = mutableSetOf<Point>()
    var misses = 0
        private set
    var hints = 3
        private set
    var score = 0
        private set
    var completed = false
        private set

    fun reset() {
        foundCats.clear()
        marked.clear()
        misses = 0
        hints = 3
        score = 0
        completed = false
    }

    fun tap(x: Int, y: Int): Result {
        if (x !in 0 until width || y !in 0 until height) return Result.MISS
        val point = Point(x, y)
        if (point in foundCats) return Result.ALREADY
        if (point in cats) {
            foundCats.add(point)
            marked.remove(point)
            score += 100 - misses.coerceAtMost(30)
            if (foundCats.size == cats.size) {
                completed = true
                score += 250 + hints * 30
                return Result.COMPLETED
            }
            return Result.FOUND
        }
        misses += 1
        score = (score - 5).coerceAtLeast(0)
        return if (isNearCat(point)) Result.NEAR else Result.MISS
    }

    fun hint(): Result {
        if (hints <= 0) return Result.NO_HINTS
        val target = cats.firstOrNull { it !in foundCats } ?: return Result.COMPLETED
        hints -= 1
        marked.add(target)
        score = (score - 15).coerceAtLeast(0)
        return Result.HINTED
    }

    fun cellAt(x: Int, y: Int): Cell {
        val point = Point(x, y)
        return when {
            point in foundCats -> Cell.FOUND
            point in marked -> Cell.MARKED
            point in props -> Cell.PROP
            else -> Cell.EMPTY
        }
    }

    fun catPositions(): Set<Point> = cats
    fun foundCount(): Int = foundCats.size
    fun snapshot(): Snapshot = Snapshot(foundCats.size, cats.size, misses, hints, score, completed)

    private fun isNearCat(point: Point): Boolean {
        return cats.any { cat -> cat !in foundCats && abs(cat.x - point.x) <= 1 && abs(cat.y - point.y) <= 1 }
    }
}
