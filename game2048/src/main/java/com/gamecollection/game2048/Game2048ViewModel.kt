package com.gamecollection.game2048

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel

/**
 * 2048游戏ViewModel
 * 管理游戏状态和业务逻辑
 */
class Game2048ViewModel : BaseGameViewModel() {
    
    // 游戏模型
    private val gameModel = Game2048Model()
    
    // 最高分
    private val _bestScore = MutableLiveData<Int>()
    val bestScore: LiveData<Int> = _bestScore
    
    // 2048游戏状态
    private val _game2048State = MutableLiveData<Game2048Model.GameState>()
    val game2048State: LiveData<Game2048Model.GameState> = _game2048State
    
    // 网格数据
    private val _gridData = MutableLiveData<Array<IntArray>>()
    val gridData: LiveData<Array<IntArray>> = _gridData

    init {
        startNewGame()
    }

    /**
     * 开始新游戏
     */
    fun startNewGame() {
        gameModel.initGame()
        updateObservables()
    }

    /**
     * 执行移动操作
     */
    fun move(direction: Game2048Model.Direction) {
        if (gameModel.move(direction)) {
            updateObservables()
        }
    }

    /**
     * 重新开始游戏
     */
    fun restart() {
        gameModel.restart()
        updateObservables()
    }

    /**
     * 继续游戏（达到2048后）
     */
    fun continueGame() {
        gameModel.continueGame()
        updateObservables()
    }

    /**
     * 获取游戏模型
     */
    fun getGameModel(): Game2048Model = gameModel

    /**
     * 设置最高分
     */
    fun setBestScore(score: Int) {
        gameModel.setBestScore(score)
        _bestScore.value = gameModel.getBestScore()
    }

    /**
     * 更新所有观察者数据
     */
    private fun updateObservables() {
        updateScore(gameModel.getScore())
        _bestScore.value = gameModel.getBestScore()
        _game2048State.value = gameModel.getGameState()
        _gridData.value = gameModel.getGrid()
    }
} 