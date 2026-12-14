package com.gamecollection.rollinglane

class RollingLaneModel {
    enum class Tile { ROAD, OBSTACLE, GAP, GEM, GOAL }
    enum class Action { LEFT, RIGHT, JUMP, ROLL }
    enum class Result { MOVED, BLOCKED, JUMP_READY, COLLECTED, CRASHED, FELL, COMPLETED }
    data class Snapshot(
        val lane: Int,
        val step: Int,
        val score: Int,
        val gems: Int,
        val jumpReady: Boolean,
        val completed: Boolean,
        val failed: Boolean
    )

    val laneCount = 5
    val startLane = 2
    val track: List<IntArray> = listOf(
        row(),
        row(1 to Tile.GEM),
        row(3 to Tile.OBSTACLE),
        row(2 to Tile.GAP),
        row(0 to Tile.OBSTACLE, 4 to Tile.GEM),
        row(1 to Tile.GAP, 3 to Tile.OBSTACLE),
        row(2 to Tile.GEM),
        row(0 to Tile.GAP, 4 to Tile.OBSTACLE),
        row(1 to Tile.OBSTACLE, 3 to Tile.GEM),
        row(2 to Tile.GAP),
        row(0 to Tile.GEM, 4 to Tile.GEM),
        row(2 to Tile.GOAL)
    )

    var lane = startLane
        private set
    var step = 0
        private set
    var score = 0
        private set
    var gems = 0
        private set
    var jumpReady = false
        private set
    var completed = false
        private set
    var failed = false
        private set

    fun reset() {
        lane = startLane
        step = 0
        score = 0
        gems = 0
        jumpReady = false
        completed = false
        failed = false
    }

    fun move(action: Action): Result {
        if (completed || failed) return Result.BLOCKED
        return when (action) {
            Action.LEFT -> shift(-1)
            Action.RIGHT -> shift(1)
            Action.JUMP -> {
                jumpReady = true
                Result.JUMP_READY
            }
            Action.ROLL -> advance()
        }
    }

    fun tileAt(stepIndex: Int, laneIndex: Int): Tile {
        if (stepIndex !in track.indices || laneIndex !in 0 until laneCount) return Tile.GAP
        return Tile.entries[track[stepIndex][laneIndex]]
    }

    fun snapshot(): Snapshot = Snapshot(lane, step, score, gems, jumpReady, completed, failed)

    private fun shift(delta: Int): Result {
        val nextLane = lane + delta
        if (nextLane !in 0 until laneCount) return Result.BLOCKED
        lane = nextLane
        return Result.MOVED
    }

    private fun advance(): Result {
        val nextStep = step + 1
        if (nextStep >= track.size) {
            completed = true
            score += 120
            return Result.COMPLETED
        }

        step = nextStep
        score += 10
        return when (tileAt(step, lane)) {
            Tile.ROAD -> {
                jumpReady = false
                Result.MOVED
            }
            Tile.GEM -> {
                gems += 1
                score += 40
                track[step][lane] = Tile.ROAD.ordinal
                jumpReady = false
                Result.COLLECTED
            }
            Tile.OBSTACLE -> {
                failed = true
                jumpReady = false
                Result.CRASHED
            }
            Tile.GAP -> {
                if (jumpReady) {
                    score += 20
                    jumpReady = false
                    Result.MOVED
                } else {
                    failed = true
                    Result.FELL
                }
            }
            Tile.GOAL -> {
                completed = true
                score += 150 + gems * 20
                jumpReady = false
                Result.COMPLETED
            }
        }
    }

    private fun row(vararg specials: Pair<Int, Tile>): IntArray {
        val row = IntArray(laneCount) { Tile.ROAD.ordinal }
        specials.forEach { (laneIndex, tile) ->
            row[laneIndex] = tile.ordinal
        }
        return row
    }
}
