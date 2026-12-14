package com.gamecollection.farmtown

class FarmTownModel {
    enum class PlotState { GRASS, TILLED, SEEDED, WATERED, READY }
    enum class Direction { UP, DOWN, LEFT, RIGHT }
    enum class Result { MOVED, BLOCKED, TILLED, PLANTED, WATERED, HARVESTED, BOUGHT, SLEPT, COMPLETED, NO_ENERGY, INVALID }
    data class Plot(var state: PlotState = PlotState.GRASS, var growth: Int = 0)
    data class Snapshot(
        val x: Int,
        val y: Int,
        val day: Int,
        val energy: Int,
        val gold: Int,
        val seeds: Int,
        val harvests: Int,
        val completed: Boolean
    )

    val width = 6
    val height = 5
    val plots: List<MutableList<Plot>> = List(height) { MutableList(width) { Plot() } }
    val targetGold = 110
    var x = 2
        private set
    var y = 2
        private set
    var day = 1
        private set
    var energy = 10
        private set
    var gold = 30
        private set
    var seeds = 3
        private set
    var harvests = 0
        private set
    var completed = false
        private set

    fun reset() {
        plots.forEach { row -> row.forEach { it.state = PlotState.GRASS; it.growth = 0 } }
        x = 2
        y = 2
        day = 1
        energy = 10
        gold = 30
        seeds = 3
        harvests = 0
        completed = false
    }

    fun move(direction: Direction): Result {
        val nextX = when (direction) {
            Direction.LEFT -> x - 1
            Direction.RIGHT -> x + 1
            else -> x
        }
        val nextY = when (direction) {
            Direction.UP -> y - 1
            Direction.DOWN -> y + 1
            else -> y
        }
        if (nextX !in 0 until width || nextY !in 0 until height) return Result.BLOCKED
        x = nextX
        y = nextY
        return Result.MOVED
    }

    fun till(): Result {
        if (!spendEnergy()) return Result.NO_ENERGY
        val plot = currentPlot()
        if (plot.state != PlotState.GRASS) return Result.INVALID
        plot.state = PlotState.TILLED
        return Result.TILLED
    }

    fun plant(): Result {
        if (!spendEnergy()) return Result.NO_ENERGY
        val plot = currentPlot()
        if (plot.state != PlotState.TILLED || seeds <= 0) return Result.INVALID
        seeds -= 1
        plot.state = PlotState.SEEDED
        plot.growth = 0
        return Result.PLANTED
    }

    fun water(): Result {
        if (!spendEnergy()) return Result.NO_ENERGY
        val plot = currentPlot()
        if (plot.state != PlotState.SEEDED) return Result.INVALID
        plot.state = PlotState.WATERED
        return Result.WATERED
    }

    fun harvest(): Result {
        if (!spendEnergy()) return Result.NO_ENERGY
        val plot = currentPlot()
        if (plot.state != PlotState.READY) return Result.INVALID
        plot.state = PlotState.GRASS
        plot.growth = 0
        harvests += 1
        gold += 28
        if (gold >= targetGold) {
            completed = true
            return Result.COMPLETED
        }
        return Result.HARVESTED
    }

    fun buySeed(): Result {
        if (gold < 10) return Result.INVALID
        gold -= 10
        seeds += 1
        return Result.BOUGHT
    }

    fun sleep(): Result {
        day += 1
        energy = 10
        plots.forEach { row ->
            row.forEach { plot ->
                if (plot.state == PlotState.WATERED) {
                    plot.growth += 1
                    plot.state = if (plot.growth >= 2) PlotState.READY else PlotState.SEEDED
                }
            }
        }
        return Result.SLEPT
    }

    fun plotAt(plotX: Int, plotY: Int): Plot = plots[plotY][plotX]
    fun currentPlot(): Plot = plotAt(x, y)
    fun snapshot(): Snapshot = Snapshot(x, y, day, energy, gold, seeds, harvests, completed)

    private fun spendEnergy(): Boolean {
        if (completed || energy <= 0) return false
        energy -= 1
        return true
    }
}
