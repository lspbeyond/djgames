package com.gamecollection.catgame

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * 围住神经猫游戏数据模型
 * 实现六边形网格、路径算法和游戏逻辑
 */
class CatGameModel {
    companion object {
        // 偏移式六边形网格：偶数行的6个方向
        val HEX_DIRECTIONS_EVEN = arrayOf(
            Pair(0, 1),   // 右
            Pair(-1, 0),  // 右上
            Pair(-1, -1), // 左上
            Pair(0, -1),  // 左
            Pair(1, -1),  // 左下
            Pair(1, 0)    // 右下
        )
        
        // 偏移式六边形网格：奇数行的6个方向
        val HEX_DIRECTIONS_ODD = arrayOf(
            Pair(0, 1),   // 右
            Pair(-1, 1),  // 右上
            Pair(-1, 0),  // 左上
            Pair(0, -1),  // 左
            Pair(1, 0),   // 左下
            Pair(1, 1)    // 右下
        )
        
        // 根据行数获取对应的方向数组
        fun getHexDirections(row: Int): Array<Pair<Int, Int>> {
            return if (row % 2 == 0) HEX_DIRECTIONS_EVEN else HEX_DIRECTIONS_ODD
        }
    }

    // 游戏难度枚举
    enum class Difficulty(val boardSize: Int, val preBlockedCount: Int, val catMoveDelay: Long) {
        EASY(7, 8, 800),     // 7x7格子，8个预设障碍，800ms移动间隔
        MEDIUM(9, 12, 600),  // 9x9格子，12个预设障碍，600ms移动间隔
        HARD(11, 16, 400)    // 11x11格子，16个预设障碍，400ms移动间隔
    }

    // 游戏状态枚举
    enum class GameState {
        READY,        // 准备开始
        PLAYING,      // 游戏中
        PAUSED,       // 暂停
        PLAYER_WIN,   // 玩家获胜（围住了猫）
        CAT_WIN       // 猫获胜（逃到边界）
    }

    // 格子状态枚举
    enum class CellState {
        EMPTY,      // 空格子
        BLOCKED,    // 被阻挡
        CAT,        // 猫的位置
        HINT        // 提示格子
    }

    // 游戏状态
    private var gameState = GameState.READY
    private var difficulty = Difficulty.MEDIUM
    
    // 游戏板
    private var boardSize = difficulty.boardSize
    private lateinit var board: Array<Array<CellState>>
    
    // 猫的位置
    private var catPosition = Pair(0, 0)
    
    // 猫的移动历史（防止来回移动）
    private val catMoveHistory = mutableListOf<Pair<Int, Int>>()
    private val maxHistorySize = 4 // 记录最近4步移动
    
    // 游戏统计
    private var playerMoves = 0
    private var minMovesRecord = Int.MAX_VALUE
    private var catMoveDelay = difficulty.catMoveDelay
    
    // 历史记录（用于撤销/重做）
    private val moveHistory = mutableListOf<GameMove>()
    private var currentMoveIndex = -1
    
    // 提示系统
    private var hintPositions = mutableSetOf<Pair<Int, Int>>()

    /**
     * 游戏移动记录
     */
    data class GameMove(
        val playerMove: Pair<Int, Int>?,
        val catOldPosition: Pair<Int, Int>,
        val catNewPosition: Pair<Int, Int>,
        val boardState: Array<Array<CellState>>
    ) {
        fun deepCopyBoard(): Array<Array<CellState>> {
            return Array(boardState.size) { i ->
                Array(boardState[i].size) { j ->
                    boardState[i][j]
                }
            }
        }
    }

    /**
     * 初始化游戏
     */
    fun initGame(difficulty: Difficulty = Difficulty.MEDIUM) {
        this.difficulty = difficulty
        this.boardSize = difficulty.boardSize
        this.catMoveDelay = difficulty.catMoveDelay
        
        resetGame()
    }

    /**
     * 重置游戏
     */
    fun resetGame() {
        gameState = GameState.READY
        playerMoves = 0
        moveHistory.clear()
        currentMoveIndex = -1
        hintPositions.clear()
        catMoveHistory.clear()
        
        // 初始化棋盘
        board = Array(boardSize) { Array(boardSize) { CellState.EMPTY } }
        
        // 放置猫在中心位置
        catPosition = Pair(boardSize / 2, boardSize / 2)
        board[catPosition.first][catPosition.second] = CellState.CAT
        
        // 随机放置预设障碍物
        placeRandomBlocks()
    }

    /**
     * 随机放置预设障碍物
     */
    private fun placeRandomBlocks() {
        val blocksToPlace = difficulty.preBlockedCount
        var placedBlocks = 0
        
        while (placedBlocks < blocksToPlace) {
            val x = Random.nextInt(boardSize)
            val y = Random.nextInt(boardSize)
            
            // 不能放在猫的位置，也不能放在已有障碍的位置
            if (board[x][y] == CellState.EMPTY && Pair(x, y) != catPosition) {
                // 确保放置障碍后猫仍有路径到边界
                board[x][y] = CellState.BLOCKED
                if (canCatReachBoundary()) {
                    placedBlocks++
                } else {
                    board[x][y] = CellState.EMPTY // 回退
                }
            }
        }
    }

    /**
     * 开始游戏
     */
    fun startGame() {
        if (gameState == GameState.READY) {
            gameState = GameState.PLAYING
        }
    }

    /**
     * 暂停游戏
     */
    fun pauseGame() {
        if (gameState == GameState.PLAYING) {
            gameState = GameState.PAUSED
        }
    }

    /**
     * 恢复游戏
     */
    fun resumeGame() {
        if (gameState == GameState.PAUSED) {
            gameState = GameState.PLAYING
        }
    }

    /**
     * 玩家放置障碍物
     */
    fun placeBlock(x: Int, y: Int): Boolean {
        if (gameState != GameState.PLAYING) return false
        if (!isValidPosition(x, y)) return false
        if (board[x][y] != CellState.EMPTY) return false
        
        // 尝试放置障碍
        board[x][y] = CellState.BLOCKED
        
        // 检查猫是否还能到达边界
        if (!canCatReachBoundary()) {
            // 猫被围住了，玩家获胜
            playerMoves++ // 先增加步数，包含当前这步
            gameState = GameState.PLAYER_WIN
            // 更新最小步数记录（如果是首次获胜或步数更少）
            if (minMovesRecord == Int.MAX_VALUE || playerMoves < minMovesRecord) {
                minMovesRecord = playerMoves
            }
            return true
        }
        
        // 记录移动历史
        val oldCatPosition = catPosition
        
        // 猫移动
        val newCatPosition = findBestCatMove()
        moveCat(newCatPosition)
        
        // 检查猫是否逃脱
        if (isCatAtBoundary()) {
            gameState = GameState.CAT_WIN
        }
        
        // 保存移动记录
        val move = GameMove(
            Pair(x, y),
            oldCatPosition,
            catPosition,
            deepCopyBoard()
        )
        
        // 清除之后的历史记录（如果有的话）
        while (moveHistory.size > currentMoveIndex + 1) {
            moveHistory.removeAt(moveHistory.lastIndex)
        }
        
        moveHistory.add(move)
        currentMoveIndex++
        
        // 只有在游戏继续时才增加步数（获胜时已经在上面增加了）
        if (gameState == GameState.PLAYING) {
            playerMoves++
        }
        clearHints()
        
        return true
    }

    /**
     * 深拷贝棋盘
     */
    private fun deepCopyBoard(): Array<Array<CellState>> {
        return Array(boardSize) { i ->
            Array(boardSize) { j ->
                board[i][j]
            }
        }
    }

    /**
     * 移动猫到新位置
     */
    private fun moveCat(newPosition: Pair<Int, Int>) {
        board[catPosition.first][catPosition.second] = CellState.EMPTY
        
        // 记录移动历史
        catMoveHistory.add(catPosition)
        if (catMoveHistory.size > maxHistorySize) {
            catMoveHistory.removeAt(0)
        }
        
        catPosition = newPosition
        board[catPosition.first][catPosition.second] = CellState.CAT
    }

    /**
     * 找到猫的最佳移动位置
     */
    private fun findBestCatMove(): Pair<Int, Int> {
        val validMoves = getValidCatMoves()
        if (validMoves.isEmpty()) return catPosition
        
        // 使用智能评分系统选择最佳移动
        return validMoves.maxByOrNull { move ->
            calculateMoveScore(move)
        } ?: catPosition
    }
    
    /**
     * 计算移动的综合评分
     */
    private fun calculateMoveScore(move: Pair<Int, Int>): Double {
        var score = 0.0
        
        // 1. 到边界的距离（越近边界分数越高）
        val boundaryDistance = distanceToBoundary(move)
        score += (boardSize - boundaryDistance) * 10.0
        
        // 2. 到最近出口的真实路径距离（使用BFS）
        val pathToBoundary = findPathToBoundary(move)
        if (pathToBoundary != null) {
            // 路径越短分数越高
            score += (boardSize * 2 - pathToBoundary.size) * 20.0
        } else {
            // 如果没有路径，大幅降低分数
            score -= 1000.0
        }
        
        // 3. 避免重复访问最近的位置（防止来回移动）
        val recentVisitPenalty = when {
            catMoveHistory.contains(move) -> {
                val lastIndex = catMoveHistory.lastIndexOf(move)
                val recency = catMoveHistory.size - lastIndex
                50.0 / recency // 越近期访问过，惩罚越大
            }
            else -> 0.0
        }
        score -= recentVisitPenalty
        
        // 4. 探索奖励：优先选择没有访问过的位置
        if (!catMoveHistory.contains(move)) {
            score += 15.0
        }
        
        // 5. 自由度评分：周围可移动位置越多越好
        val freedom = countFreeNeighbors(move)
        score += freedom * 5.0
        
        return score
    }
    
    /**
     * 计算位置周围的自由邻居数量
     */
    private fun countFreeNeighbors(position: Pair<Int, Int>): Int {
        val directions = getHexDirections(position.first)
        var count = 0
        
        for (direction in directions) {
            val newX = position.first + direction.first
            val newY = position.second + direction.second
            
            if (isValidPosition(newX, newY) && board[newX][newY] == CellState.EMPTY) {
                count++
            }
        }
        
        return count
    }

    /**
     * 获取猫的有效移动位置
     */
    private fun getValidCatMoves(): List<Pair<Int, Int>> {
        val validMoves = mutableListOf<Pair<Int, Int>>()
        
        val directions = getHexDirections(catPosition.first)
        for (direction in directions) {
            val newX = catPosition.first + direction.first
            val newY = catPosition.second + direction.second
            
            if (isValidPosition(newX, newY) && board[newX][newY] == CellState.EMPTY) {
                validMoves.add(Pair(newX, newY))
            }
        }
        
        return validMoves
    }

    /**
     * 计算位置到边界的距离
     */
    private fun distanceToBoundary(position: Pair<Int, Int>): Int {
        val x = position.first
        val y = position.second
        
        return min(
            min(x, boardSize - 1 - x),
            min(y, boardSize - 1 - y)
        )
    }

    /**
     * 检查猫是否能到达边界
     */
    private fun canCatReachBoundary(): Boolean {
        return findPathToBoundary(catPosition) != null
    }

    /**
     * 使用BFS寻找到边界的路径
     */
    private fun findPathToBoundary(start: Pair<Int, Int>): List<Pair<Int, Int>>? {
        val queue = mutableListOf<Pair<Int, Int>>()
        val visited = mutableSetOf<Pair<Int, Int>>()
        val parent = mutableMapOf<Pair<Int, Int>, Pair<Int, Int>?>()
        
        queue.add(start)
        visited.add(start)
        parent[start] = null
        
        while (queue.isNotEmpty()) {
            val current = queue.removeAt(0)
            
            // 检查是否到达边界
            if (isAtBoundary(current)) {
                // 重建路径
                val path = mutableListOf<Pair<Int, Int>>()
                var node: Pair<Int, Int>? = current
                while (node != null) {
                    path.add(0, node)
                    node = parent[node]
                }
                return path
            }
            
            // 探索邻居
            val directions = getHexDirections(current.first)
            for (direction in directions) {
                val newX = current.first + direction.first
                val newY = current.second + direction.second
                val neighbor = Pair(newX, newY)
                
                if (isValidPosition(newX, newY) && 
                    !visited.contains(neighbor) && 
                    (board[newX][newY] == CellState.EMPTY || neighbor == start)) {
                    
                    queue.add(neighbor)
                    visited.add(neighbor)
                    parent[neighbor] = current
                }
            }
        }
        
        return null
    }

    /**
     * 检查位置是否在边界
     */
    private fun isAtBoundary(position: Pair<Int, Int>): Boolean {
        val x = position.first
        val y = position.second
        return x == 0 || x == boardSize - 1 || y == 0 || y == boardSize - 1
    }

    /**
     * 检查猫是否在边界
     */
    private fun isCatAtBoundary(): Boolean {
        return isAtBoundary(catPosition)
    }

    /**
     * 检查位置是否有效
     */
    private fun isValidPosition(x: Int, y: Int): Boolean {
        return x in 0 until boardSize && y in 0 until boardSize
    }

    /**
     * 撤销操作
     */
    fun undo(): Boolean {
        if (currentMoveIndex < 0) return false
        
        currentMoveIndex--
        if (currentMoveIndex >= 0) {
            val move = moveHistory[currentMoveIndex]
            // 恢复棋盘状态
            board = move.deepCopyBoard()
            catPosition = move.catOldPosition
        } else {
            // 回到初始状态
            resetGame()
            return true
        }
        
        if (playerMoves > 0) playerMoves--
        gameState = GameState.PLAYING
        clearHints()
        
        return true
    }

    /**
     * 重做操作
     */
    fun redo(): Boolean {
        if (currentMoveIndex >= moveHistory.size - 1) return false
        
        currentMoveIndex++
        val move = moveHistory[currentMoveIndex]
        
        // 重新应用移动
        board = move.deepCopyBoard()
        catPosition = move.catNewPosition
        playerMoves++
        
        // 检查游戏状态
        if (!canCatReachBoundary()) {
            gameState = GameState.PLAYER_WIN
        } else if (isCatAtBoundary()) {
            gameState = GameState.CAT_WIN
        } else {
            gameState = GameState.PLAYING
        }
        
        clearHints()
        return true
    }

    /**
     * 获取提示
     */
    fun getHint(): Boolean {
        if (gameState != GameState.PLAYING) return false
        
        clearHints()
        
        // 寻找能够缩小猫的逃脱路径的位置
        val hintPosition = findBestHintPosition()
        if (hintPosition != null) {
            hintPositions.add(hintPosition)
            return true
        }
        
        return false
    }

    /**
     * 寻找最佳提示位置
     */
    private fun findBestHintPosition(): Pair<Int, Int>? {
        val emptyCells = mutableListOf<Pair<Int, Int>>()
        
        // 收集所有空格子
        for (x in 0 until boardSize) {
            for (y in 0 until boardSize) {
                if (board[x][y] == CellState.EMPTY) {
                    emptyCells.add(Pair(x, y))
                }
            }
        }
        
        // 找到放置后能最大限度限制猫移动的位置
        return emptyCells.minByOrNull { position ->
            // 临时放置障碍
            board[position.first][position.second] = CellState.BLOCKED
            
            val pathLength = findPathToBoundary(catPosition)?.size ?: Int.MAX_VALUE
            
            // 移除临时障碍
            board[position.first][position.second] = CellState.EMPTY
            
            pathLength
        }
    }

    /**
     * 清除提示
     */
    private fun clearHints() {
        hintPositions.clear()
    }

    /**
     * 设置最小步数记录
     */
    fun setMinMovesRecord(moves: Int) {
        if (moves > 0) { // 只有正数才是有效记录
            minMovesRecord = moves
        }
    }

    // Getter 方法
    fun getGameState(): GameState = gameState
    fun getDifficulty(): Difficulty = difficulty
    fun getBoardSize(): Int = boardSize
    fun getBoard(): Array<Array<CellState>> = board
    fun getCatPosition(): Pair<Int, Int> = catPosition
    fun getPlayerMoves(): Int = playerMoves
    fun getMinMovesRecord(): Int = if (minMovesRecord == Int.MAX_VALUE) 0 else minMovesRecord
    fun getHintPositions(): Set<Pair<Int, Int>> = hintPositions
    fun canUndo(): Boolean = currentMoveIndex >= 0
    fun canRedo(): Boolean = currentMoveIndex < moveHistory.size - 1
    fun getCatMoveDelay(): Long = catMoveDelay
} 