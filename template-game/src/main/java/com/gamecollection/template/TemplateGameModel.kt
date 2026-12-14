package com.gamecollection.template

/**
 * 模板游戏Model
 * 实现MVC架构中的Model角色，负责游戏的数据和业务逻辑
 */
class TemplateGameModel {
    
    // 游戏状态
    private var isInitialized = false
    private var isRunning = false
    private var isPaused = false
    private var isGameOver = false
    
    // 游戏数据
    private var score = 0
    private var level = 1
    private var lives = 3
    private var startTime = 0L
    private var pausedTime = 0L
    private var totalPausedTime = 0L
    
    // 游戏对象 - 这里使用简单的示例
    private var playerX = 0f
    private var playerY = 0f
    private var playerSpeed = 5f
    
    // 错误信息
    private var lastError = ""
    
    // 游戏配置
    private val maxLives = 3
    private val scorePerLevel = 1000
    
    /**
     * 初始化游戏
     */
    fun initialize() {
        score = 0
        level = 1
        lives = maxLives
        playerX = 0f
        playerY = 0f
        isGameOver = false
        lastError = ""
        isInitialized = true
    }
    
    /**
     * 开始游戏
     */
    fun start() {
        if (!isInitialized) {
            initialize()
        }
        isRunning = true
        isPaused = false
        startTime = System.currentTimeMillis()
        totalPausedTime = 0L
    }
    
    /**
     * 暂停游戏
     */
    fun pause() {
        if (isRunning && !isPaused) {
            isPaused = true
            pausedTime = System.currentTimeMillis()
        }
    }
    
    /**
     * 恢复游戏
     */
    fun resume() {
        if (isRunning && isPaused) {
            isPaused = false
            totalPausedTime += System.currentTimeMillis() - pausedTime
        }
    }
    
    /**
     * 停止游戏
     */
    fun stop() {
        isRunning = false
        isPaused = false
    }
    
    /**
     * 重置游戏
     */
    fun reset() {
        stop()
        initialize()
    }
    
    /**
     * 更新游戏逻辑
     * @param deltaTime 时间差（毫秒）
     */
    fun update(deltaTime: Long) {
        if (!isRunning || isPaused || isGameOver) {
            return
        }
        
        // 更新游戏逻辑
        updateGameLogic(deltaTime)
        
        // 检查等级提升
        checkLevelUp()
        
        // 检查游戏结束条件
        checkGameOver()
    }
    
    /**
     * 更新具体的游戏逻辑
     */
    private fun updateGameLogic(deltaTime: Long) {
        // 这里实现具体的游戏逻辑
        // 例如：移动游戏对象、检测碰撞、更新分数等
        
        // 示例：随机增加分数（实际游戏中应该根据具体逻辑）
        if (System.currentTimeMillis() % 1000 < deltaTime) {
            addScore(10)
        }
    }
    
    /**
     * 处理触摸事件
     */
    fun handleTouch(x: Float, y: Float) {
        if (!isRunning || isPaused || isGameOver) {
            return
        }
        
        // 这里实现触摸逻辑
        // 例如：移动玩家到触摸位置
        playerX = x
        playerY = y
        
        // 示例：触摸时增加分数
        addScore(5)
    }
    
    /**
     * 移动操作
     */
    fun moveLeft() {
        if (canMove()) {
            playerX -= playerSpeed
            if (playerX < 0) playerX = 0f
        }
    }
    
    fun moveRight() {
        if (canMove()) {
            playerX += playerSpeed
            // 这里应该检查边界，实际游戏中需要获取屏幕宽度
        }
    }
    
    fun moveUp() {
        if (canMove()) {
            playerY -= playerSpeed
            if (playerY < 0) playerY = 0f
        }
    }
    
    fun moveDown() {
        if (canMove()) {
            playerY += playerSpeed
            // 这里应该检查边界，实际游戏中需要获取屏幕高度
        }
    }
    
    /**
     * 执行游戏动作
     */
    fun performAction() {
        if (canMove()) {
            // 实现具体的游戏动作
            // 例如：发射子弹、跳跃等
            addScore(20)
        }
    }
    
    /**
     * 处理自定义动作
     */
    fun handleCustomAction(action: String) {
        if (!canMove()) return
        
        when (action) {
            "power_up" -> {
                // 使用道具
                addScore(100)
            }
            "special_attack" -> {
                // 特殊攻击
                addScore(50)
            }
            else -> {
                // 未知动作
                lastError = "未知动作: $action"
            }
        }
    }
    
    /**
     * 检查是否可以移动
     */
    private fun canMove(): Boolean {
        return isRunning && !isPaused && !isGameOver
    }
    
    /**
     * 增加分数
     */
    private fun addScore(points: Int) {
        score += points
    }
    
    /**
     * 减少生命值
     */
    private fun loseLife() {
        lives--
        if (lives < 0) {
            lives = 0
        }
    }
    
    /**
     * 检查等级提升
     */
    private fun checkLevelUp() {
        val newLevel = (score / scorePerLevel) + 1
        if (newLevel > level) {
            level = newLevel
            // 可以在这里调整游戏难度
            playerSpeed += 0.5f
        }
    }
    
    /**
     * 检查游戏结束条件
     */
    private fun checkGameOver() {
        if (lives <= 0) {
            isGameOver = true
        }
    }
    
    /**
     * 清理资源
     */
    fun cleanup() {
        // 清理游戏资源
        // 例如：释放音效、清理缓存等
    }
    
    // Getter方法
    fun getScore(): Int = score
    fun getLevel(): Int = level
    fun getLives(): Int = lives
    fun getPlayerX(): Float = playerX
    fun getPlayerY(): Float = playerY
    fun getPlayerSpeed(): Float = playerSpeed
    fun isGameOver(): Boolean = isGameOver
    fun isRunning(): Boolean = isRunning
    fun isPaused(): Boolean = isPaused
    fun getLastError(): String = lastError
    
    /**
     * 清除错误信息
     */
    fun clearError() {
        lastError = ""
    }
    
    /**
     * 获取游戏运行时间（毫秒）
     */
    fun getElapsedTime(): Long {
        return if (isRunning) {
            val currentTime = System.currentTimeMillis()
            val elapsedTime = currentTime - startTime - totalPausedTime
            if (isPaused) {
                elapsedTime - (currentTime - pausedTime)
            } else {
                elapsedTime
            }
        } else {
            0L
        }
    }
    
    /**
     * 获取游戏状态快照
     */
    fun getGameState(): Map<String, Any> {
        return mapOf(
            "score" to score,
            "level" to level,
            "lives" to lives,
            "playerX" to playerX,
            "playerY" to playerY,
            "isGameOver" to isGameOver,
            "isRunning" to isRunning,
            "isPaused" to isPaused,
            "elapsedTime" to getElapsedTime()
        )
    }
} 