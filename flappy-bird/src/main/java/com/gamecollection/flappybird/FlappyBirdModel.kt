package com.gamecollection.flappybird

import kotlin.math.max
import kotlin.random.Random

/**
 * Flappy Bird游戏数据模型 
 * 管理游戏状态、物理引擎和碰撞检测
 */
class FlappyBirdModel {
    companion object {
        // 游戏常量 - 针对横屏优化
        const val GRAVITY = 0.6f           // 重力加速度（横屏时稍微减小）
        const val JUMP_VELOCITY = -10f     // 跳跃速度（横屏时稍微减小）
        const val PIPE_WIDTH = 60f          // 管道宽度（横屏时稍微减小）
        const val PIPE_GAP_BASE = 200f      // 基础管道间隙（初始时更大）
        const val PIPE_GAP_MIN = 140f       // 最小管道间隙
        const val PIPE_SPEED_BASE = 4f      // 基础管道移动速度（降低初始速度）
        const val BIRD_SIZE = 35f           // 小鸟大小（横屏时稍微减小）
        const val GROUND_HEIGHT = 80f       // 地面高度（横屏时减小）
        const val PIPE_SPAWN_DISTANCE_BASE = 450f // 基础管道生成距离（初始时更远）
        const val PIPE_SPAWN_DISTANCE_MIN = 300f  // 最小管道生成距离
    }

    // 游戏状态枚举
    enum class GameState {
        READY,      // 准备开始
        PLAYING,    // 游戏中
        PAUSED,     // 暂停
        GAME_OVER   // 游戏结束
    }

    // 小鸟类
    data class Bird(
        var x: Float,
        var y: Float,
        var velocityY: Float = 0f,
        var rotation: Float = 0f
    )

    // 管道类
    data class Pipe(
        var x: Float,
        val topHeight: Float,
        val bottomY: Float,
        var passed: Boolean = false
    )

    // 游戏状态
    private var gameState = GameState.READY
    
    // 小鸟
    private var bird = Bird(100f, 300f)
    
    // 管道列表
    private val pipes = mutableListOf<Pipe>()
    
    // 游戏参数
    private var score = 0
    private var bestScore = 0
    private var gameSpeed = PIPE_SPEED_BASE
    private var screenWidth = 800f
    private var screenHeight = 600f
    private var gameTime = 0L
    
    // 动态难度参数
    private var currentPipeGap = PIPE_GAP_BASE
    private var currentSpawnDistance = PIPE_SPAWN_DISTANCE_BASE
    
    // 物理参数
    private var gravity = GRAVITY
    private var jumpVelocity = JUMP_VELOCITY

    /**
     * 初始化游戏
     */
    fun initGame(screenWidth: Float, screenHeight: Float) {
        this.screenWidth = screenWidth
        this.screenHeight = screenHeight
        resetGame()
    }

    /**
     * 重置游戏
     */
    fun resetGame() {
        gameState = GameState.READY
        // 横屏模式下小鸟初始位置调整
        bird = Bird(screenWidth * 0.2f, screenHeight * 0.5f)
        pipes.clear()
        score = 0
        gameSpeed = PIPE_SPEED_BASE
        gameTime = 0L
        
        // 重置难度参数
        currentPipeGap = PIPE_GAP_BASE
        currentSpawnDistance = PIPE_SPAWN_DISTANCE_BASE
        
        // 生成初始管道
        generateInitialPipes()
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
     * 小鸟跳跃
     */
    fun birdJump() {
        when (gameState) {
            GameState.READY -> {
                startGame()
                bird.velocityY = jumpVelocity
            }
            GameState.PLAYING -> {
                bird.velocityY = jumpVelocity
            }
            GameState.GAME_OVER -> {
                // 游戏结束时点击重新开始
                resetGame()
            }
            else -> {}
        }
    }

    /**
     * 更新游戏状态
     */
    fun update(deltaTime: Float) {
        if (gameState != GameState.PLAYING) return
        
        gameTime += deltaTime.toLong()
        
        // 更新小鸟物理
        updateBird(deltaTime)
        
        // 更新管道
        updatePipes(deltaTime)
        
        // 检查碰撞
        checkCollisions()
        
        // 更新游戏速度（难度递增）
        updateGameSpeed()
        
        // 生成新管道
        spawnPipes()
    }

    /**
     * 更新小鸟物理
     */
    private fun updateBird(deltaTime: Float) {
        // 应用重力
        bird.velocityY += gravity
        
        // 更新位置
        bird.y += bird.velocityY
        
        // 限制最大下降速度
        bird.velocityY = bird.velocityY.coerceAtMost(15f)
        
        // 更新旋转角度
        bird.rotation = (bird.velocityY * 3f).coerceIn(-30f, 90f)
        
        // 检查是否撞击地面或天花板
        if (bird.y <= 0 || bird.y >= screenHeight - GROUND_HEIGHT - BIRD_SIZE) {
            gameOver()
        }
    }

    /**
     * 更新管道
     */
    private fun updatePipes(deltaTime: Float) {
        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val pipe = iterator.next()
            
            // 移动管道
            pipe.x -= gameSpeed
            
            // 检查是否通过管道
            if (!pipe.passed && pipe.x + PIPE_WIDTH < bird.x) {
                pipe.passed = true
                score++
            }
            
            // 移除屏幕外的管道
            if (pipe.x + PIPE_WIDTH < 0) {
                iterator.remove()
            }
        }
    }

    /**
     * 碰撞检测
     */
    private fun checkCollisions() {
        val birdLeft = bird.x
        val birdRight = bird.x + BIRD_SIZE
        val birdTop = bird.y
        val birdBottom = bird.y + BIRD_SIZE
        
        for (pipe in pipes) {
            val pipeLeft = pipe.x
            val pipeRight = pipe.x + PIPE_WIDTH
            
            // 检查X轴重叠
            if (birdRight > pipeLeft && birdLeft < pipeRight) {
                // 检查Y轴碰撞
                if (birdTop < pipe.topHeight || birdBottom > pipe.bottomY) {
                    gameOver()
                    return
                }
            }
        }
    }

    /**
     * 更新游戏速度（难度递增）
     */
    private fun updateGameSpeed() {
        // 每3分增加0.3的速度，更平缓的难度增长
        val speedIncrease = (score / 3) * 0.3f
        gameSpeed = PIPE_SPEED_BASE + speedIncrease
        
        // 每5分减少管道间隙，但有最小值限制
        val gapDecrease = (score / 5) * 10f
        currentPipeGap = (PIPE_GAP_BASE - gapDecrease).coerceAtLeast(PIPE_GAP_MIN)
        
        // 每4分减少管道间距，但有最小值限制
        val distanceDecrease = (score / 4) * 25f
        currentSpawnDistance = (PIPE_SPAWN_DISTANCE_BASE - distanceDecrease).coerceAtLeast(PIPE_SPAWN_DISTANCE_MIN)
    }

    /**
     * 生成新管道
     */
    private fun spawnPipes() {
        if (pipes.isEmpty() || pipes.last().x < screenWidth - currentSpawnDistance) {
            generatePipe()
        }
    }

    /**
     * 生成初始管道
     */
    private fun generateInitialPipes() {
        // 第一个管道出现得更早，在屏幕右边60%位置
        val firstPipeX = screenWidth * 0.6f
        val firstPipe = createPipe(firstPipeX)
        pipes.add(firstPipe)
        
        // 后续管道按间距生成
        for (i in 1..2) {
            val x = firstPipeX + i * currentSpawnDistance
            val pipe = createPipe(x)
            pipes.add(pipe)
        }
    }

    /**
     * 生成单个管道
     */
    private fun generatePipe() {
        val x = if (pipes.isNotEmpty()) {
            pipes.last().x + currentSpawnDistance
        } else {
            screenWidth
        }
        
        val pipe = createPipe(x)
        pipes.add(pipe)
    }

    /**
     * 创建管道
     */
    private fun createPipe(x: Float): Pipe {
        // 横屏模式下调整管道的高度范围，使用动态间隙
        val minTopHeight = 60f
        val maxTopHeight = screenHeight - GROUND_HEIGHT - currentPipeGap - 60f
        val topHeight = Random.nextFloat() * (maxTopHeight - minTopHeight) + minTopHeight
        val bottomY = topHeight + currentPipeGap
        
        return Pipe(x, topHeight, bottomY)
    }

    /**
     * 游戏结束
     */
    private fun gameOver() {
        gameState = GameState.GAME_OVER
        if (score > bestScore) {
            bestScore = score
        }
    }

    /**
     * 设置最高分
     */
    fun setBestScore(score: Int) {
        bestScore = max(bestScore, score)
    }

    // Getter 方法
    fun getGameState(): GameState = gameState
    fun getBird(): Bird = bird
    fun getPipes(): List<Pipe> = pipes
    fun getScore(): Int = score
    fun getBestScore(): Int = bestScore
    fun getGameSpeed(): Float = gameSpeed
    fun getScreenWidth(): Float = screenWidth
    fun getScreenHeight(): Float = screenHeight
} 