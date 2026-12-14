package com.gamecollection.sandodyssey

import kotlin.math.roundToInt

class SandOdysseyModel {

    enum class Result { RUNNING, SCORED_TRICK, COLLECTED, FAILED, COMPLETED }

    data class Snapshot(
        val distance: Int,
        val speed: Int,
        val altitude: Int,
        val rotation: Int,
        val score: Int,
        val coins: Int,
        val completed: Boolean,
        val failed: Boolean
    )

    var distance = 0f
        private set
    var speed = 6f
        private set
    var altitude = 0f
        private set
    var verticalSpeed = 0f
        private set
    var rotation = 0f
        private set
    var score = 0
        private set
    var coins = 0
        private set
    var failed = false
        private set
    var completed = false
        private set

    private val coinMarks = mutableSetOf(30, 75, 130)
    private var holdingFlip = false

    fun reset() {
        distance = 0f
        speed = 6f
        altitude = 0f
        verticalSpeed = 0f
        rotation = 0f
        score = 0
        coins = 0
        failed = false
        completed = false
        coinMarks.clear()
        coinMarks.addAll(listOf(30, 75, 130))
        holdingFlip = false
    }

    fun jump(): Boolean {
        if (failed || completed || altitude > 0f) return false
        verticalSpeed = 8.5f
        altitude = 0.1f
        return true
    }

    fun holdFlip(active: Boolean) {
        holdingFlip = active
    }

    fun tick(): Result {
        if (failed) return Result.FAILED
        if (completed) return Result.COMPLETED

        val slope = slopeAt(distance)
        speed = (speed + slope * 0.18f).coerceIn(3f, 16f)
        distance += speed

        if (altitude > 0f || verticalSpeed > 0f) {
            altitude += verticalSpeed
            verticalSpeed -= 1.05f
            if (holdingFlip) rotation += 52f
            if (altitude <= 0f) {
                altitude = 0f
                return land()
            }
        } else {
            rotation = 0f
        }

        coinMarks.firstOrNull { distance >= it }?.let {
            coinMarks.remove(it)
            coins++
            score += 25
            return Result.COLLECTED
        }

        if (distance >= FINISH_DISTANCE) {
            completed = true
            score += 200
            return Result.COMPLETED
        }
        return Result.RUNNING
    }

    fun snapshot(): Snapshot {
        return Snapshot(
            distance.roundToInt(),
            speed.roundToInt(),
            altitude.roundToInt(),
            rotation.roundToInt(),
            score,
            coins,
            completed,
            failed
        )
    }

    private fun land(): Result {
        val normalized = ((rotation % 360f) + 360f) % 360f
        val clean = normalized < 45f || normalized > 315f
        if (!clean) {
            failed = true
            return Result.FAILED
        }
        if (rotation >= 320f) {
            score += 100
            rotation = 0f
            return Result.SCORED_TRICK
        }
        rotation = 0f
        return Result.RUNNING
    }

    private fun slopeAt(x: Float): Float {
        return when ((x / 40).toInt() % 4) {
            0 -> 1.2f
            1 -> 0.4f
            2 -> -0.8f
            else -> 1.0f
        }
    }

    companion object {
        const val FINISH_DISTANCE = 180
    }
}
