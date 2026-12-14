package com.gamecollection.framework.base

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/**
 * 游戏ViewModel基类
 * 提供游戏状态管理和数据处理的基础功能
 */
open class BaseGameViewModel : ViewModel() {
    
    // 游戏状态
    private val _gameState = MutableLiveData<GameState>()
    val gameState: LiveData<GameState> = _gameState
    
    // 游戏分数
    private val _score = MutableLiveData<Int>()
    val score: LiveData<Int> = _score
    
    // 最高分数
    private val _highScore = MutableLiveData<Int>()
    val highScore: LiveData<Int> = _highScore
    
    // 游戏时间（秒）
    private val _gameTime = MutableLiveData<Long>()
    val gameTime: LiveData<Long> = _gameTime
    
    // 错误消息
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    init {
        _gameState.value = GameState.READY
        _score.value = 0
        _highScore.value = 0
        _gameTime.value = 0L
    }
    
    /**
     * 开始游戏
     */
    open fun startGame() {
        _gameState.value = GameState.PLAYING
        _score.value = 0
        _gameTime.value = 0L
    }
    
    /**
     * 暂停游戏
     */
    open fun pauseGame() {
        if (_gameState.value == GameState.PLAYING) {
            _gameState.value = GameState.PAUSED
        }
    }
    
    /**
     * 恢复游戏
     */
    open fun resumeGame() {
        if (_gameState.value == GameState.PAUSED) {
            _gameState.value = GameState.PLAYING
        }
    }
    
    /**
     * 结束游戏
     */
    open fun endGame() {
        _gameState.value = GameState.GAME_OVER
        updateHighScore()
    }
    
    /**
     * 重新开始游戏
     */
    open fun restartGame() {
        startGame()
    }
    
    /**
     * 更新分数
     */
    protected fun updateScore(newScore: Int) {
        _score.value = newScore
    }
    
    /**
     * 增加分数
     */
    protected fun addScore(points: Int) {
        _score.value = (_score.value ?: 0) + points
    }
    
    /**
     * 更新游戏时间
     */
    protected fun updateGameTime(time: Long) {
        _gameTime.value = time
    }
    
    /**
     * 显示错误消息
     */
    protected fun showError(message: String) {
        _errorMessage.value = message
    }
    
    /**
     * 更新最高分数
     */
    private fun updateHighScore() {
        val currentScore = _score.value ?: 0
        val currentHighScore = _highScore.value ?: 0
        if (currentScore > currentHighScore) {
            _highScore.value = currentScore
            // 这里可以保存到SharedPreferences或数据库
            saveHighScore(currentScore)
        }
    }
    
    /**
     * 保存最高分数
     * 子类可以重写此方法来自定义保存逻辑
     */
    protected open fun saveHighScore(score: Int) {
        // 默认实现为空，子类可以重写
    }
    
    /**
     * 加载最高分数
     * 子类可以重写此方法来自定义加载逻辑
     */
    protected open fun loadHighScore(): Int {
        // 默认返回0，子类可以重写
        return 0
    }
    
    /**
     * 执行异步操作
     */
    protected fun executeAsync(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: Exception) {
                showError(e.message ?: "Unknown error occurred")
            }
        }
    }
}

/**
 * 游戏状态枚举
 */
enum class GameState {
    /** 准备状态 */
    READY,
    /** 游戏中 */
    PLAYING,
    /** 暂停状态 */
    PAUSED,
    /** 游戏结束 */
    GAME_OVER
} 