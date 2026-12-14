package com.gamecollection.jump

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.gamecollection.framework.base.BaseGameViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 跳一跳游戏ViewModel
 * 实现MVC架构中的Controller角色，负责协调Model和View
 */
class JumpGameViewModel : BaseGameViewModel() {
    
    private val gameModel = JumpGameModel()
    private var gameLoopJob: Job? = null
    
    // 游戏特定的状态
    private val _jumpPower = MutableLiveData<Float>()
    val jumpPower: LiveData<Float> = _jumpPower
    
    private val _jumpGameState = MutableLiveData<JumpGameModel.GameState>()
    val jumpGameState: LiveData<JumpGameModel.GameState> = _jumpGameState
    
    // 触控状态
    private var isCharging = false
    private var chargingStartTime = 0L
    
    init {
        _jumpPower.value = 0f
        _jumpGameState.value = JumpGameModel.GameState.READY
    }
    
    /**
     * 获取游戏模型
     */
    fun getGameModel(): JumpGameModel {
        return gameModel
    }
    
    /**
     * 初始化游戏
     */
    fun initializeGame() {
        gameModel.initialize()
        updateScore(0)
        _jumpPower.value = 0f
        _jumpGameState.value = gameModel.getGameState()
    }
    
    /**
     * 开始游戏
     */
    override fun startGame() {
        super.startGame()
        gameModel.initialize()
        startGameLoop()
        _jumpGameState.value = gameModel.getGameState()
    }
    
    /**
     * 暂停游戏
     */
    override fun pauseGame() {
        super.pauseGame()
        stopGameLoop()
    }
    
    /**
     * 恢复游戏
     */
    override fun resumeGame() {
        super.resumeGame()
        startGameLoop()
    }
    
    /**
     * 结束游戏
     */
    override fun endGame() {
        super.endGame()
        stopGameLoop()
        _jumpGameState.value = JumpGameModel.GameState.GAME_OVER
    }
    
    /**
     * 重新开始游戏
     */
    override fun restartGame() {
        gameModel.reset()
        initializeGame()
        startGame()
    }
    
    /**
     * 处理触摸按下事件
     */
    fun handleTouchDown(x: Float, y: Float) {
        if (gameState.value == com.gamecollection.framework.base.GameState.PLAYING) {
            when (gameModel.getGameState()) {
                JumpGameModel.GameState.READY -> {
                    // 开始蓄力
                    gameModel.startCharging()
                    isCharging = true
                    chargingStartTime = System.currentTimeMillis()
                    _jumpGameState.value = gameModel.getGameState()
                }
                JumpGameModel.GameState.GAME_OVER -> {
                    // 重新开始游戏
                    restartGame()
                }
                else -> { /* 其他状态不处理按下 */ }
            }
        }
    }
    
    /**
     * 处理触摸释放事件
     */
    fun handleTouchUp(x: Float, y: Float) {
        if (gameState.value == com.gamecollection.framework.base.GameState.PLAYING) {
            if (isCharging && gameModel.getGameState() == JumpGameModel.GameState.CHARGING) {
                // 执行跳跃
                gameModel.jump()
                isCharging = false
                _jumpPower.value = 0f
                _jumpGameState.value = gameModel.getGameState()
            }
        }
    }
    
    /**
     * 处理触摸取消事件
     */
    fun handleTouchCancel() {
        if (isCharging) {
            isCharging = false
            _jumpPower.value = 0f
        }
    }
    
    /**
     * 开始游戏循环
     */
    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTime = System.currentTimeMillis()
            
            while (isActive && gameState.value == com.gamecollection.framework.base.GameState.PLAYING) {
                val currentTime = System.currentTimeMillis()
                val deltaTime = currentTime - lastTime
                lastTime = currentTime
                
                // 更新蓄力
                if (isCharging && gameModel.getGameState() == JumpGameModel.GameState.CHARGING) {
                    gameModel.addChargePower(deltaTime.toFloat())
                    _jumpPower.value = gameModel.getJumpPower()
                }
                
                // 更新游戏逻辑
                gameModel.update(deltaTime.toFloat())
                
                // 检查游戏事件
                checkGameEvents()
                
                // 更新游戏时间
                updateGameTime(gameModel.getScore().toLong())
                
                // 控制帧率（16ms ≈ 60FPS）
                delay(16)
            }
        }
    }
    
    /**
     * 停止游戏循环
     */
    private fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }
    
    /**
     * 检查游戏事件
     */
    private fun checkGameEvents() {
        // 检查分数变化
        if (gameModel.getScore() != score.value) {
            updateScore(gameModel.getScore())
        }
        
        // 检查游戏状态变化
        if (gameModel.getGameState() != _jumpGameState.value) {
            _jumpGameState.value = gameModel.getGameState()
        }
        
        // 检查游戏结束条件
        if (gameModel.isGameOver()) {
            endGame()
        }
        
        // 检查错误
        val error = gameModel.getLastError()
        if (error.isNotEmpty()) {
            showError(error)
            gameModel.clearError()
        }
    }
    
    /**
     * 获取游戏统计信息
     */
    fun getGameStats(): Map<String, Any> {
        return mapOf(
            "score" to (score.value ?: 0),
            "jumpPower" to (_jumpPower.value ?: 0f),
            "jumpGameState" to (_jumpGameState.value ?: JumpGameModel.GameState.READY),
            "playerPosition" to gameModel.getPlayerPosition(),
            "blocksCount" to gameModel.getBlocks().size
        )
    }
    
    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        gameModel.cleanup()
    }
} 