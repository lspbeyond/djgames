package com.gamecollection.game2048

import kotlin.random.Random

/**
 * 2048游戏数据模型
 * 管理游戏状态、逻辑和数据
 */
class Game2048Model {
    companion object {
        const val GRID_SIZE = 4
        const val INITIAL_TILE_COUNT = 2
        val TILE_VALUES = intArrayOf(2, 4)
        val TILE_PROBABILITIES = floatArrayOf(0.9f, 0.1f) // 90% chance for 2, 10% for 4
    }

    // 游戏状态枚举
    enum class GameState {
        READY,      // 准备开始
        PLAYING,    // 游戏中
        WON,        // 获胜（达到2048）
        LOST,       // 失败（无法移动）
        GAME_OVER   // 游戏结束
    }

    // 移动方向枚举
    enum class Direction {
        UP, DOWN, LEFT, RIGHT
    }

    // 4x4网格，0表示空格
    private var grid = Array(GRID_SIZE) { IntArray(GRID_SIZE) }
    
    // 游戏状态
    private var gameState = GameState.READY
    
    // 分数
    private var score = 0
    private var bestScore = 0
    
    // 是否已经达到2048
    private var hasWon = false

    /**
     * 初始化游戏
     */
    fun initGame() {
        grid = Array(GRID_SIZE) { IntArray(GRID_SIZE) }
        score = 0
        gameState = GameState.PLAYING
        hasWon = false
        
        // 添加初始方块
        repeat(INITIAL_TILE_COUNT) {
            addRandomTile()
        }
    }

    /**
     * 获取网格数据
     */
    fun getGrid(): Array<IntArray> = grid

    /**
     * 获取当前分数
     */
    fun getScore(): Int = score

    /**
     * 获取最高分
     */
    fun getBestScore(): Int = bestScore

    /**
     * 设置最高分
     */
    fun setBestScore(score: Int) {
        bestScore = maxOf(bestScore, score)
    }

    /**
     * 获取游戏状态
     */
    fun getGameState(): GameState = gameState

    /**
     * 执行移动操作
     */
    fun move(direction: Direction): Boolean {
        if (gameState != GameState.PLAYING) return false

        val originalGrid = grid.map { it.clone() }.toTypedArray()
        var moved = false

        when (direction) {
            Direction.LEFT -> moved = moveLeft()
            Direction.RIGHT -> moved = moveRight()
            Direction.UP -> moved = moveUp()
            Direction.DOWN -> moved = moveDown()
        }

        if (moved) {
            addRandomTile()
            updateGameState()
        }

        return moved
    }

    /**
     * 向左移动
     */
    private fun moveLeft(): Boolean {
        var moved = false
        
        for (row in 0 until GRID_SIZE) {
            val line = grid[row].clone()
            val newLine = moveLine(line)
            
            if (!line.contentEquals(newLine)) {
                moved = true
                grid[row] = newLine
            }
        }
        
        return moved
    }

    /**
     * 向右移动
     */
    private fun moveRight(): Boolean {
        var moved = false
        
        for (row in 0 until GRID_SIZE) {
            val line = grid[row].reversedArray()
            val newLine = moveLine(line).reversedArray()
            
            if (!grid[row].contentEquals(newLine)) {
                moved = true
                grid[row] = newLine
            }
        }
        
        return moved
    }

    /**
     * 向上移动 
     */
    private fun moveUp(): Boolean {
        var moved = false
        
        for (col in 0 until GRID_SIZE) {
            val line = IntArray(GRID_SIZE) { grid[it][col] }
            val newLine = moveLine(line)
            
            if (!line.contentEquals(newLine)) {
                moved = true
                for (row in 0 until GRID_SIZE) {
                    grid[row][col] = newLine[row]
                }
            }
        }
        
        return moved
    }

    /**
     * 向下移动
     */
    private fun moveDown(): Boolean {
        var moved = false
        
        for (col in 0 until GRID_SIZE) {
            val line = IntArray(GRID_SIZE) { grid[GRID_SIZE - 1 - it][col] }
            val newLine = moveLine(line)
            
            if (!line.contentEquals(newLine)) {
                moved = true
                for (row in 0 until GRID_SIZE) {
                    grid[GRID_SIZE - 1 - row][col] = newLine[row]
                }
            }
        }
        
        return moved
    }

    /**
     * 移动一行/列的逻辑
     */
    private fun moveLine(line: IntArray): IntArray {
        val result = IntArray(GRID_SIZE)
        var position = 0
        
        // 先移动所有非零元素到左侧
        for (value in line) {
            if (value != 0) {
                result[position++] = value
            }
        }
        
        // 合并相同的相邻元素
        position = 0
        while (position < GRID_SIZE - 1) {
            if (result[position] != 0 && result[position] == result[position + 1]) {
                result[position] *= 2
                score += result[position]
                result[position + 1] = 0
                position += 2
            } else {
                position++
            }
        }
        
        // 再次移动元素到左侧
        val finalResult = IntArray(GRID_SIZE)
        position = 0
        for (value in result) {
            if (value != 0) {
                finalResult[position++] = value
            }
        }
        
        return finalResult
    }

    /**
     * 添加随机方块
     */
    private fun addRandomTile() {
        val emptyCells = mutableListOf<Pair<Int, Int>>()
        
        for (row in 0 until GRID_SIZE) {
            for (col in 0 until GRID_SIZE) {
                if (grid[row][col] == 0) {
                    emptyCells.add(Pair(row, col))
                }
            }
        }
        
        if (emptyCells.isNotEmpty()) {
            val randomCell = emptyCells[Random.nextInt(emptyCells.size)]
            val value = if (Random.nextFloat() < TILE_PROBABILITIES[0]) TILE_VALUES[0] else TILE_VALUES[1]
            grid[randomCell.first][randomCell.second] = value
        }
    }

    /**
     * 更新游戏状态
     */
    private fun updateGameState() {
        // 检查是否达到2048
        if (!hasWon) {
            for (row in 0 until GRID_SIZE) {
                for (col in 0 until GRID_SIZE) {
                    if (grid[row][col] == 2048) {
                        hasWon = true
                        gameState = GameState.WON
                        return
                    }
                }
            }
        }
        
        // 检查是否还能移动
        if (!canMove()) {
            gameState = GameState.LOST
            setBestScore(score)
        }
    }

    /**
     * 检查是否还能移动
     */
    private fun canMove(): Boolean {
        // 检查是否有空格
        for (row in 0 until GRID_SIZE) {
            for (col in 0 until GRID_SIZE) {
                if (grid[row][col] == 0) {
                    return true
                }
            }
        }
        
        // 检查是否有相邻相同的方块
        for (row in 0 until GRID_SIZE) {
            for (col in 0 until GRID_SIZE) {
                val value = grid[row][col]
                if ((row < GRID_SIZE - 1 && grid[row + 1][col] == value) ||
                    (col < GRID_SIZE - 1 && grid[row][col + 1] == value)) {
                    return true
                }
            }
        }
        
        return false
    }

    /**
     * 重新开始游戏
     */
    fun restart() {
        initGame()
    }

    /**
     * 继续游戏（在达到2048后）
     */
    fun continueGame() {
        if (gameState == GameState.WON) {
            gameState = GameState.PLAYING
        }
    }
} 