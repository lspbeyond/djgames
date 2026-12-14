package com.gamecollection.template

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.gamecollection.framework.base.BaseGameViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 模板游戏ViewModel
 * 实现MVC架构中的Controller角色，负责协调Model和View
 */
class TemplateGameViewModel : BaseGameViewModel() {
    
    private val gameModel = TemplateGameModel()
    private var gameLoopJob: Job? = null
    
    // 游戏特定的状态
    private val _gameLevel = MutableLiveData<Int>()
    val gameLevel: LiveData<Int> = _gameLevel
    
    private val _lives = MutableLiveData<Int>()
    val lives: LiveData<Int> = _lives
    
    init {
        _gameLevel.value = 1
        _lives.value = 3
    }
    
    /**
     * 获取游戏模型
     */
    fun getGameModel(): TemplateGameModel {
        return gameModel
    }
    
    /**
     * 初始化游戏
     */
    fun initializeGame() {
        gameModel.initialize()
        _gameLevel.value = 1
        _lives.value = 3
        updateScore(0)
    }
    
    /**
     * 开始游戏
     */
    override fun startGame() {
        super.startGame()
        gameModel.start()
        startGameLoop()
    }
    
    /**
     * 暂停游戏
     */
    override fun pauseGame() {
        super.pauseGame()
        gameModel.pause()
        stopGameLoop()
    }
    
    /**
     * 恢复游戏
     */
    override fun resumeGame() {
        super.resumeGame()
        gameModel.resume()
        startGameLoop()
    }
    
    /**
     * 结束游戏
     */
    override fun endGame() {
        super.endGame()
        gameModel.stop()
        stopGameLoop()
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
     * 处理触摸事件
     */
    fun handleTouch(x: Float, y: Float) {
        if (gameState.value == com.gamecollection.framework.base.GameState.PLAYING) {
            gameModel.handleTouch(x, y)
            checkGameEvents()
        }
    }
    
    /**
     * 处理游戏动作
     */
    fun handleAction(action: String) {
        if (gameState.value == com.gamecollection.framework.base.GameState.PLAYING) {
            when (action) {
                "move_left" -> gameModel.moveLeft()
                "move_right" -> gameModel.moveRight()
                "move_up" -> gameModel.moveUp()
                "move_down" -> gameModel.moveDown()
                "action" -> gameModel.performAction()
                else -> gameModel.handleCustomAction(action)
            }
            checkGameEvents()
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
                
                // 更新游戏逻辑
                gameModel.update(deltaTime)
                
                // 检查游戏事件
                checkGameEvents()
                
                // 更新游戏时间
                updateGameTime(gameModel.getElapsedTime() / 1000)
                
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
        
        // 检查生命值变化
        if (gameModel.getLives() != _lives.value) {
            _lives.value = gameModel.getLives()
        }
        
        // 检查等级变化
        if (gameModel.getLevel() != _gameLevel.value) {
            _gameLevel.value = gameModel.getLevel()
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
            "level" to (_gameLevel.value ?: 1),
            "lives" to (_lives.value ?: 0),
            "time" to (gameTime.value ?: 0L),
            "highScore" to (highScore.value ?: 0)
        )
    }
    
    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        gameModel.cleanup()
    }
} 