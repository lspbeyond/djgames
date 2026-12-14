package com.gamecollection.jump

import kotlin.math.*
import kotlin.random.Random

/**
 * 跳一跳游戏数据模型
 * 处理游戏逻辑、物理模拟和状态管理
 */
class JumpGameModel {
    
    // 游戏状态
    enum class GameState {
        READY,      // 准备状态 
        CHARGING,   // 蓄力状态
        JUMPING,    // 跳跃状态
        LANDED,     // 着陆状态
        GAME_OVER   // 游戏结束
    }
    
    // 方块类型
    enum class BlockType {
        NORMAL,     // 普通方块
        TARGET,     // 目标方块
        SPECIAL     // 特殊方块
    }
    
    // 游戏配置
    companion object {
        const val GRAVITY = 0.5f
        const val JUMP_POWER_MULTIPLIER = 0.25f  // 增加跳跃倍数
        const val MIN_JUMP_POWER = 2f
        const val MAX_JUMP_POWER = 25f  // 增加最大跳跃力度，让它能跳到屏幕边缘
        const val BLOCK_SIZE = 200f
        const val BLOCK_HEIGHT = 80f
        const val MIN_DISTANCE = 200f
        const val MAX_DISTANCE = 800f  // 增加最大距离以适应更远的跳跃
    }
    
    // 3D位置类
    data class Position3D(
        var x: Float = 0f,
        var y: Float = 0f,
        var z: Float = 0f
    )
    
    // 方块类
    data class Block(
        val position: Position3D,
        val type: BlockType = BlockType.NORMAL,
        val color: BlockColor = BlockColor.GRAY,
        val size: Float = BLOCK_SIZE
    )
    
    // 方块颜色
    enum class BlockColor {
        GRAY, GREEN, YELLOW, BLUE, RED, PURPLE
    }
    
    // 游戏状态
    private var gameState = GameState.READY
    private var score = 0
    private var isGameOver = false
    private var lastError = ""
    
    // 角色状态
    private val playerPosition = Position3D(0f, BLOCK_HEIGHT, 0f)
    private val playerVelocity = Position3D()
    private var jumpPower = 0f
    private var isOnGround = true
    
    // 方块列表
    private val blocks = mutableListOf<Block>()
    private var currentBlockIndex = 0
    
    // 摄像机位置
    private val cameraPosition = Position3D()
    private val cameraTarget = Position3D()
    
    init {
        initialize()
    }
    
    /**
     * 初始化游戏
     */
    fun initialize() {
        // 重置游戏状态
        gameState = GameState.READY
        score = 0
        isGameOver = false
        lastError = ""
        jumpPower = 0f
        isOnGround = true
        currentBlockIndex = 0
        
        // 重置角色位置
        playerPosition.apply {
            x = -300f  // 与第一个立方体的X坐标一致
            y = BLOCK_HEIGHT
            z = 0f     // 与第一个立方体的Z坐标一致
        }
        playerVelocity.apply {
            x = 0f
            y = 0f
            z = 0f
        }
        
        // 初始化方块
        blocks.clear()
        generateInitialBlocks()
        
        // 初始化摄像机
        updateCamera()
    }
    
    /**
     * 生成初始方块
     */
    private fun generateInitialBlocks() {
        // 第一个立方体 - 小人所在，位于屏幕左半区域
        blocks.add(Block(
            Position3D(-300f, 0f, 0f),  // 左半区位置
            BlockType.NORMAL,
            BlockColor.GRAY
        ))
        
        // 第二个立方体 - 在第一个立方体的右上45度角方向
        val distance = 800f  // 合适的跳跃距离
        val angle = PI.toFloat() / 4  // 右上45度角 (45°)
        val newX = -300f + distance * cos(angle)  // 从第一个立方体开始计算
        val newZ = 0f + distance * sin(angle)     // Z轴偏移形成45度角
        
        blocks.add(Block(
            Position3D(newX, 0f, newZ),
            BlockType.TARGET,  // 目标方块，带高亮边框
            BlockColor.GREEN
        ))
        
        // 只显示这两个立方体，后续方块在游戏进行中动态生成
    }
    
    /**
     * 获取随机方块颜色
     */
    private fun getRandomBlockColor(): BlockColor {
        return BlockColor.values()[Random.nextInt(BlockColor.values().size)]
    }
    
    /**
     * 开始蓄力
     */
    fun startCharging() {
        if (gameState == GameState.READY && isOnGround) {
            gameState = GameState.CHARGING
            jumpPower = 0f
        }
    }
    
    /**
     * 增加蓄力（3秒钟达到最大蓄力）
     */
    fun addChargePower(deltaTime: Float) {
        if (gameState == GameState.CHARGING) {
            // 3秒钟从0到1，所以每秒增加1/3，每毫秒增加1/3000
            jumpPower += deltaTime / 3000f
            jumpPower = jumpPower.coerceAtMost(1f)
        }
    }
    
    /**
     * 执行跳跃
     */
    fun jump() {
        if (gameState == GameState.CHARGING && isOnGround) {
            val actualJumpPower = MIN_JUMP_POWER + jumpPower * (MAX_JUMP_POWER - MIN_JUMP_POWER)
            
            // 计算跳跃方向（向下一个方块）
            val targetBlock = getTargetBlock()
            if (targetBlock != null) {
                val dx = targetBlock.position.x - playerPosition.x
                val dz = targetBlock.position.z - playerPosition.z
                val distance = sqrt(dx * dx + dz * dz)
                
                if (distance > 0) {
                    playerVelocity.x = (dx / distance) * actualJumpPower * JUMP_POWER_MULTIPLIER
                    playerVelocity.z = (dz / distance) * actualJumpPower * JUMP_POWER_MULTIPLIER
                }
            } else {
                // 默认向前跳
                playerVelocity.x = actualJumpPower * JUMP_POWER_MULTIPLIER
                playerVelocity.z = 0f
            }
            
            playerVelocity.y = actualJumpPower * 0.3f
            
            gameState = GameState.JUMPING
            isOnGround = false
            jumpPower = 0f
        }
    }
    
    /**
     * 获取目标方块
     */
    private fun getTargetBlock(): Block? {
        return if (currentBlockIndex + 1 < blocks.size) {
            blocks[currentBlockIndex + 1]
        } else null
    }
    
    /**
     * 更新游戏状态
     */
    fun update(deltaTime: Float) {
        when (gameState) {
            GameState.JUMPING -> updateJumping(deltaTime)
            GameState.LANDED -> checkLanding()
            else -> { /* 其他状态不需要更新 */ }
        }
        
        updateCamera()
    }
    
    /**
     * 更新跳跃状态
     */
    private fun updateJumping(deltaTime: Float) {
        // 应用重力
        playerVelocity.y -= GRAVITY * deltaTime
        
        // 更新位置
        playerPosition.x += playerVelocity.x * deltaTime
        playerPosition.y += playerVelocity.y * deltaTime
        playerPosition.z += playerVelocity.z * deltaTime
        
        // 检查着陆
        if (playerPosition.y <= BLOCK_HEIGHT) {
            playerPosition.y = BLOCK_HEIGHT
            playerVelocity.y = 0f
            isOnGround = true
            gameState = GameState.LANDED
        }
    }
    
    /**
     * 检查着陆结果
     */
    private fun checkLanding() {
        val landedBlock = findLandedBlock()
        
        if (landedBlock != null) {
            // 成功着陆
            score++
            currentBlockIndex++
            gameState = GameState.READY
            
            // 生成新方块
            generateNextBlock()
            
            // 更新目标方块
            updateTargetBlock()
        } else {
            // 着陆失败
            gameState = GameState.GAME_OVER
            isGameOver = true
        }
    }
    
    /**
     * 查找着陆的方块
     */
    private fun findLandedBlock(): Block? {
        for (block in blocks) {
            val dx = playerPosition.x - block.position.x
            val dz = playerPosition.z - block.position.z
            val distance = sqrt(dx * dx + dz * dz)
            
            if (distance <= block.size / 2) {
                return block
            }
        }
        return null
    }
    
    /**
     * 生成下一个方块
     */
    private fun generateNextBlock() {
        if (blocks.isNotEmpty()) {
            val lastBlock = blocks.last()
            val distance = Random.nextFloat() * (MAX_DISTANCE - MIN_DISTANCE) + MIN_DISTANCE
            // 只在左上45度或右上45度方向生成方块
            val angle = if (Random.nextBoolean()) {
                PI.toFloat() / 4 // 右上45度 (45°)
            } else {
                3 * PI.toFloat() / 4 // 左上45度 (135°)
            }
            
            val newX = lastBlock.position.x + distance * cos(angle)
            val newZ = lastBlock.position.z + distance * sin(angle)
            
            val color = getRandomBlockColor()
            
            blocks.add(Block(
                Position3D(newX, 0f, newZ),
                BlockType.NORMAL,
                color
            ))
        }
    }
    
    /**
     * 更新目标方块类型
     */
    private fun updateTargetBlock() {
        // 将所有方块设为普通类型
        blocks.forEach { it.type == BlockType.NORMAL }
        
        // 设置下一个方块为目标
        if (currentBlockIndex + 1 < blocks.size) {
            val targetBlock = blocks[currentBlockIndex + 1]
            // 注意：这里需要创建新的Block对象，因为data class是不可变的
            val updatedBlock = targetBlock.copy(type = BlockType.TARGET)
            blocks[currentBlockIndex + 1] = updatedBlock
        }
    }
    
    /**
     * 更新摄像机位置
     */
    private fun updateCamera() {
        // 简化摄像机设置，确保能看到游戏元素
        cameraPosition.x = 0f
        cameraPosition.y = 0f
        cameraPosition.z = 0f
        
        // 摄像机目标点
        cameraTarget.x = playerPosition.x
        cameraTarget.y = playerPosition.y
        cameraTarget.z = playerPosition.z
    }
    
    // Getter方法
    fun getGameState() = gameState
    fun getScore() = score
    fun isGameOver() = isGameOver
    fun getLastError() = lastError
    fun getPlayerPosition() = playerPosition.copy()
    fun getBlocks() = blocks.toList()
    fun getCurrentBlockIndex() = currentBlockIndex
    fun getJumpPower() = jumpPower
    fun getCameraPosition() = cameraPosition.copy()
    fun getCameraTarget() = cameraTarget.copy()
    
    /**
     * 清理资源
     */
    fun cleanup() {
        blocks.clear()
    }
    
    /**
     * 重置游戏
     */
    fun reset() {
        initialize()
    }
    
    /**
     * 清除错误信息
     */
    fun clearError() {
        lastError = ""
    }
} 