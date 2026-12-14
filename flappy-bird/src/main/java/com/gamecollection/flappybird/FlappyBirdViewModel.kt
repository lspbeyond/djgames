package com.gamecollection.flappybird

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel

/**
 * Flappy Bird游戏ViewModel
 * 管理游戏状态和业务逻辑
 */
class FlappyBirdViewModel : BaseGameViewModel() {
    
    // 游戏模型
    private val gameModel = FlappyBirdModel()
    
    // 最高分
    private val _bestScore = MutableLiveData<Int>()
    val bestScore: LiveData<Int> = _bestScore
    
    // Flappy Bird游戏状态
    private val _flappyGameState = MutableLiveData<FlappyBirdModel.GameState>()
    val flappyGameState: LiveData<FlappyBirdModel.GameState> = _flappyGameState
    
    // 游戏速度
    private val _gameSpeed = MutableLiveData<Float>()
    val gameSpeed: LiveData<Float> = _gameSpeed

    init {
        startNewGame()
    }

    /**
     * 开始新游戏
     */
    fun startNewGame() {
        gameModel.resetGame()
        updateObservables()
    }

    /**
     * 小鸟跳跃
     */
    fun birdJump() {
        gameModel.birdJump()
        updateObservables()
    }

    /**
     * 暂停游戏
     */
    override fun pauseGame() {
        gameModel.pauseGame()
        updateObservables()
    }

    /**
     * 恢复游戏
     */
    override fun resumeGame() {
        gameModel.resumeGame()
        updateObservables()
    }

    /**
     * 重新开始游戏
     */
    fun restart() {
        gameModel.resetGame()
        updateObservables()
    }

    /**
     * 获取游戏模型
     */
    fun getGameModel(): FlappyBirdModel = gameModel

    /**
     * 设置最高分
     */
    fun setBestScore(score: Int) {
        gameModel.setBestScore(score)
        _bestScore.value = gameModel.getBestScore()
    }

    /** Synchronises UI state after the SurfaceView advances the game model. */
    fun syncGameState() {
        updateObservables()
    }

    /**
     * 更新所有观察者数据
     */
    private fun updateObservables() {
        updateScore(gameModel.getScore())
        _bestScore.value = gameModel.getBestScore()
        _flappyGameState.value = gameModel.getGameState()
        _gameSpeed.value = gameModel.getGameSpeed()
    }
} 
