package com.gamecollection.runner

import kotlin.math.abs
import kotlin.random.Random

class RunnerModel(private val random: Random = Random.Default) {
    enum class State { READY, RUNNING, PAUSED, GAME_OVER }
    data class Obstacle(var lane: Int, var distance: Float, val kind: Kind) { enum class Kind { ROCK, COIN, STAR } }
    var state = State.READY; private set
    var lane = 1; private set
    var vertical = 0f; private set
    var verticalVelocity = 0f; private set
    var distance = 0f; private set
    var score = 0; private set
    var coins = 0; private set
    val obstacles = mutableListOf<Obstacle>()
    private var spawnDistance = 420f
    fun reset() { state = State.READY; lane = 1; vertical = 0f; verticalVelocity = 0f; distance = 0f; score = 0; coins = 0; spawnDistance = 420f; obstacles.clear(); repeat(7) { spawnDistance += 500f; obstacles += obstacleAt(spawnDistance) } }
    fun start() { if (state == State.READY) state = State.RUNNING }
    fun pause() { if (state == State.RUNNING) state = State.PAUSED }
    fun resume() { if (state == State.PAUSED) state = State.RUNNING }
    fun moveLeft() { if (state == State.RUNNING) lane = (lane - 1).coerceAtLeast(0) }
    fun moveRight() { if (state == State.RUNNING) lane = (lane + 1).coerceAtMost(2) }
    fun jump() { if (state == State.READY) start(); if (state == State.RUNNING && vertical == 0f) verticalVelocity = 720f }
    fun update(dt: Float) { if (state != State.RUNNING) return; val speed = 285f + score * 2f; distance += speed * dt; score = (distance / 100f).toInt(); vertical += verticalVelocity * dt; verticalVelocity -= 1800f * dt; if (vertical <= 0f) { vertical = 0f; verticalVelocity = 0f }; obstacles.forEach { it.distance -= speed * dt }; val passed = obstacles.filter { it.distance < -80f }; passed.forEach { obstacles.remove(it); spawnDistance += 360f + random.nextInt(100); obstacles += obstacleAt(spawnDistance) }; val hit = obstacles.firstOrNull { abs(it.distance) < 36f && it.lane == lane && vertical < 58f }; if (hit != null) { if (hit.kind == Obstacle.Kind.COIN || hit.kind == Obstacle.Kind.STAR) { coins += if (hit.kind == Obstacle.Kind.STAR) 5 else 1; obstacles.remove(hit) } else state = State.GAME_OVER } }
    private fun obstacleAt(d: Float): Obstacle { val kind = if (random.nextInt(5) == 0) Obstacle.Kind.COIN else if (random.nextInt(12) == 0) Obstacle.Kind.STAR else Obstacle.Kind.ROCK; return Obstacle(random.nextInt(3), d, kind) }
}
