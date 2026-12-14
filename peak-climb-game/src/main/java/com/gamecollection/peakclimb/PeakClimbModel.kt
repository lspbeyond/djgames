package com.gamecollection.peakclimb

import kotlin.math.abs

class PeakClimbModel {
    data class Anchor(val height: Int, val x: Int)
    data class Snapshot(val height: Int, val energy: Int, val anchorIndex: Int, val score: Int, val completed: Boolean, val failed: Boolean)
    enum class Result { CHARGING, HOOKED, LAUNCHED, SLIPPED, COMPLETED, FAILED }

    val anchors = listOf(
        Anchor(0, 0), Anchor(18, 1), Anchor(34, -1), Anchor(52, 2),
        Anchor(69, 0), Anchor(86, -2), Anchor(104, 1), Anchor(125, 0)
    )

    var height = 0
        private set
    var energy = 0
        private set
    var anchorIndex = 0
        private set
    var score = 0
        private set
    var completed = false
        private set
    var failed = false
        private set

    fun reset() {
        height = 0
        energy = 0
        anchorIndex = 0
        score = 0
        completed = false
        failed = false
    }

    fun charge(): Result {
        if (completed || failed) return Result.FAILED
        energy = (energy + 12).coerceAtMost(60)
        return Result.CHARGING
    }

    fun hook(targetIndex: Int): Result {
        if (targetIndex !in anchors.indices || completed || failed) return Result.FAILED
        val target = anchors[targetIndex]
        val current = anchors[anchorIndex]
        val reach = 12 + energy / 2
        val distance = abs(target.height - current.height) + abs(target.x - current.x) * 4
        if (target.height <= current.height || distance > reach) {
            slip()
            return if (failed) Result.FAILED else Result.SLIPPED
        }
        anchorIndex = targetIndex
        height = target.height
        score += 30 + energy
        energy = 0
        if (anchorIndex == anchors.lastIndex) {
            completed = true
            score += 200
            return Result.COMPLETED
        }
        return Result.HOOKED
    }

    fun launch(): Result {
        val next = anchorIndex + 1
        return if (next < anchors.size) hook(next) else Result.COMPLETED
    }

    private fun slip() {
        energy = 0
        if (anchorIndex == 0) {
            failed = true
        } else {
            anchorIndex--
            height = anchors[anchorIndex].height
        }
    }

    fun snapshot(): Snapshot = Snapshot(height, energy, anchorIndex, score, completed, failed)
}
