package com.gamecollection.eggadventure

class EggAdventureModel {

    data class Pos(val row: Int, val col: Int)

    enum class Tile {
        EMPTY,
        GROUND,
        KEY,
        DOOR,
        BUTTON,
        BRIDGE,
        SPIKE
    }

    enum class Action {
        LEFT,
        RIGHT,
        JUMP,
        USE
    }

    enum class StepResult {
        MOVED,
        COLLECTED_KEY,
        BUTTON_ON,
        COMPLETED,
        FAILED,
        BLOCKED
    }

    data class Level(
        val title: String,
        val rows: List<String>,
        val start: Pos
    )

    private val levels = listOf(
        Level(
            "钥匙在门前",
            listOf(
                "........",
                "........",
                "........",
                "..K..D..",
                "########",
                "########"
            ),
            Pos(3, 0)
        ),
        Level(
            "按钮会铺桥",
            listOf(
                "........",
                "........",
                "........",
                "..B..D..",
                "###..###",
                "########"
            ),
            Pos(3, 0)
        ),
        Level(
            "跳过尖刺",
            listOf(
                "........",
                "........",
                "...K....",
                "..^..D..",
                "########",
                "########"
            ),
            Pos(3, 0)
        )
    )

    private val tiles = Array(HEIGHT) { Array(WIDTH) { Tile.EMPTY } }

    var levelIndex = 0
        private set
    var player = levels.first().start
        private set
    var hasKey = false
        private set
    var bridgeOpen = false
        private set
    var completed = false
        private set
    var failed = false
        private set
    var moves = 0
        private set

    val currentLevel: Level
        get() = levels[levelIndex]
    val levelCount: Int
        get() = levels.size

    init {
        loadLevel(0)
    }

    fun tileAt(row: Int, col: Int): Tile {
        if (row !in 0 until HEIGHT || col !in 0 until WIDTH) return Tile.GROUND
        return tiles[row][col]
    }

    fun perform(action: Action): StepResult {
        if (completed || failed) return StepResult.BLOCKED
        moves++
        val result = when (action) {
            Action.LEFT -> moveBy(0, -1)
            Action.RIGHT -> moveBy(0, 1)
            Action.JUMP -> jump()
            Action.USE -> use()
        }
        return if (result == StepResult.BLOCKED) result else settle(result)
    }

    fun nextLevel(): Boolean {
        if (!completed || levelIndex >= levels.lastIndex) return false
        loadLevel(levelIndex + 1)
        return true
    }

    fun resetCurrentLevel() {
        loadLevel(levelIndex)
    }

    fun isLastLevelComplete(): Boolean {
        return completed && levelIndex == levels.lastIndex
    }

    private fun moveBy(dr: Int, dc: Int): StepResult {
        val target = Pos(player.row + dr, player.col + dc)
        if (!canEnter(target)) return StepResult.BLOCKED
        player = target
        return resolveTile()
    }

    private fun jump(): StepResult {
        val target = Pos(player.row - 1, player.col + 2)
        if (!canEnter(target)) return StepResult.BLOCKED
        player = target
        return resolveTile()
    }

    private fun use(): StepResult {
        val tile = tileAt(player.row, player.col)
        return if (tile == Tile.BUTTON) {
            bridgeOpen = true
            for (col in 3..4) {
                tiles[4][col] = Tile.BRIDGE
            }
            StepResult.BUTTON_ON
        } else {
            StepResult.BLOCKED
        }
    }

    private fun settle(previous: StepResult): StepResult {
        while (player.row + 1 < HEIGHT && canFallInto(Pos(player.row + 1, player.col))) {
            player = Pos(player.row + 1, player.col)
            val tileResult = resolveTile()
            if (tileResult == StepResult.FAILED || tileResult == StepResult.COMPLETED || tileResult == StepResult.COLLECTED_KEY) {
                return tileResult
            }
        }
        return previous
    }

    private fun resolveTile(): StepResult {
        return when (tileAt(player.row, player.col)) {
            Tile.KEY -> {
                hasKey = true
                tiles[player.row][player.col] = Tile.EMPTY
                StepResult.COLLECTED_KEY
            }
            Tile.DOOR -> {
                if (hasKey || bridgeOpen) {
                    completed = true
                    StepResult.COMPLETED
                } else {
                    StepResult.BLOCKED
                }
            }
            Tile.SPIKE -> {
                failed = true
                StepResult.FAILED
            }
            Tile.BUTTON -> StepResult.MOVED
            Tile.EMPTY, Tile.BRIDGE, Tile.GROUND -> StepResult.MOVED
        }
    }

    private fun canEnter(pos: Pos): Boolean {
        if (pos.row !in 0 until HEIGHT || pos.col !in 0 until WIDTH) return false
        val tile = tileAt(pos.row, pos.col)
        return tile != Tile.GROUND && tile != Tile.BRIDGE
    }

    private fun canFallInto(pos: Pos): Boolean {
        val tile = tileAt(pos.row, pos.col)
        return tile == Tile.EMPTY || tile == Tile.KEY || tile == Tile.DOOR || tile == Tile.SPIKE || tile == Tile.BUTTON
    }

    private fun loadLevel(index: Int) {
        levelIndex = index
        val level = levels[index]
        for (row in 0 until HEIGHT) {
            for (col in 0 until WIDTH) {
                tiles[row][col] = when (level.rows[row][col]) {
                    '#' -> Tile.GROUND
                    'K' -> Tile.KEY
                    'D' -> Tile.DOOR
                    'B' -> Tile.BUTTON
                    '^' -> Tile.SPIKE
                    else -> Tile.EMPTY
                }
            }
        }
        player = level.start
        hasKey = false
        bridgeOpen = false
        completed = false
        failed = false
        moves = 0
    }

    companion object {
        const val WIDTH = 8
        const val HEIGHT = 6
    }
}
