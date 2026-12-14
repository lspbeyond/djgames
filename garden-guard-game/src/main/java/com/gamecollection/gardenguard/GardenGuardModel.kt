package com.gamecollection.gardenguard

import kotlin.math.abs

class GardenGuardModel {

    data class Point(val row: Int, val col: Int)
    data class Tower(val slot: Int, val level: Int, val cooldown: Int = 0)
    data class Enemy(val id: Int, val pathIndex: Int, val hp: Int, val reward: Int = 8)

    enum class BuildResult {
        BUILT,
        UPGRADED,
        NOT_ENOUGH_COINS,
        INVALID_SLOT,
        WAVE_RUNNING
    }

    val path = listOf(
        Point(2, 0), Point(2, 1), Point(2, 2), Point(3, 2), Point(4, 2),
        Point(4, 3), Point(4, 4), Point(3, 4), Point(2, 4), Point(2, 5),
        Point(2, 6), Point(3, 6), Point(4, 6), Point(4, 7)
    )

    val slots = listOf(
        Point(1, 1), Point(1, 3), Point(1, 5),
        Point(3, 1), Point(5, 3), Point(5, 5), Point(3, 7)
    )

    private val waves = listOf(
        listOf(Enemy(1, 0, 5), Enemy(2, 0, 6), Enemy(3, 0, 7)),
        listOf(Enemy(4, 0, 8), Enemy(5, 0, 8), Enemy(6, 0, 10), Enemy(7, 0, 12)),
        listOf(Enemy(8, 0, 13), Enemy(9, 0, 13), Enemy(10, 0, 16), Enemy(11, 0, 18), Enemy(12, 0, 22))
    )

    val towers = linkedMapOf<Int, Tower>()
    val enemies = mutableListOf<Enemy>()

    var coins = 80
        private set
    var lives = 10
        private set
    var waveIndex = 0
        private set
    var score = 0
        private set
    var completed = false
        private set
    var failed = false
        private set

    private var nextEnemyId = 100

    fun reset() {
        towers.clear()
        enemies.clear()
        coins = 80
        lives = 10
        waveIndex = 0
        score = 0
        completed = false
        failed = false
        nextEnemyId = 100
    }

    fun buildOrUpgrade(slot: Int): BuildResult {
        if (slot !in slots.indices) return BuildResult.INVALID_SLOT
        if (enemies.isNotEmpty()) return BuildResult.WAVE_RUNNING
        val existing = towers[slot]
        val cost = if (existing == null) 30 else 40 + existing.level * 20
        if (coins < cost) return BuildResult.NOT_ENOUGH_COINS
        coins -= cost
        towers[slot] = if (existing == null) Tower(slot, 1) else existing.copy(level = existing.level + 1)
        return if (existing == null) BuildResult.BUILT else BuildResult.UPGRADED
    }

    fun startWave(): Boolean {
        if (failed || completed || enemies.isNotEmpty() || waveIndex >= waves.size) return false
        enemies.addAll(waves[waveIndex].map { it.copy(id = nextEnemyId++) })
        waveIndex++
        return true
    }

    fun tick(): TickResult {
        if (failed || completed) return TickResult.IDLE
        if (enemies.isEmpty()) {
            if (waveIndex >= waves.size) completed = true
            return TickResult.IDLE
        }
        attack()
        moveEnemies()
        if (lives <= 0) failed = true
        if (enemies.isEmpty() && waveIndex >= waves.size && !failed) completed = true
        return when {
            failed -> TickResult.FAILED
            completed -> TickResult.COMPLETED
            else -> TickResult.RUNNING
        }
    }

    fun runUntilWaveEnds(maxTicks: Int = 80): TickResult {
        var result = TickResult.IDLE
        repeat(maxTicks) {
            if (enemies.isEmpty() || failed || completed) return result
            result = tick()
        }
        return result
    }

    private fun attack() {
        val updatedTowers = mutableMapOf<Int, Tower>()
        towers.forEach { (slotIndex, tower) ->
            if (tower.cooldown > 0) {
                updatedTowers[slotIndex] = tower.copy(cooldown = tower.cooldown - 1)
                return@forEach
            }
            val slotPoint = slots[slotIndex]
            val targetIndex = enemies.indices
                .filter { distance(slotPoint, path[enemies[it].pathIndex]) <= towerRange(tower.level) }
                .maxByOrNull { enemies[it].pathIndex }
            if (targetIndex == null) {
                updatedTowers[slotIndex] = tower
                return@forEach
            }
            val target = enemies[targetIndex]
            val newHp = target.hp - towerDamage(tower.level)
            if (newHp <= 0) {
                coins += target.reward
                score += 15
                enemies.removeAt(targetIndex)
            } else {
                enemies[targetIndex] = target.copy(hp = newHp)
            }
            updatedTowers[slotIndex] = tower.copy(cooldown = 1)
        }
        towers.clear()
        towers.putAll(updatedTowers)
    }

    private fun moveEnemies() {
        val survivors = mutableListOf<Enemy>()
        enemies.forEach { enemy ->
            val nextIndex = enemy.pathIndex + 1
            if (nextIndex >= path.size) {
                lives--
            } else {
                survivors.add(enemy.copy(pathIndex = nextIndex))
            }
        }
        enemies.clear()
        enemies.addAll(survivors)
    }

    private fun distance(a: Point, b: Point): Int {
        return abs(a.row - b.row) + abs(a.col - b.col)
    }

    private fun towerRange(level: Int): Int = 2 + level / 2

    private fun towerDamage(level: Int): Int = 3 + level * 2

    enum class TickResult {
        IDLE,
        RUNNING,
        COMPLETED,
        FAILED
    }
}
