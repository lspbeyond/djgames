package com.gamecollection.catgame

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel

/**
 * 围住神经猫游戏ViewModel
 * 管理游戏状态和业务逻辑
 */
class CatGameViewModel : BaseGameViewModel() {
    
    // 游戏模型
    private val gameModel = CatGameModel()
    
    // 最少步数记录
    private val _minMoves = MutableLiveData<Int>()
    val minMoves: LiveData<Int> = _minMoves
    
    // 猫游戏状态
    private val _catGameState = MutableLiveData<CatGameModel.GameState>()
    val catGameState: LiveData<CatGameModel.GameState> = _catGameState
    

    
    // 步数
    private val _playerMoves = MutableLiveData<Int>()
    val playerMoves: LiveData<Int> = _playerMoves
    
    // 撤销/重做状态
    private val _canUndo = MutableLiveData<Boolean>()
    val canUndo: LiveData<Boolean> = _canUndo
    
    private val _canRedo = MutableLiveData<Boolean>()
    val canRedo: LiveData<Boolean> = _canRedo
    
    // 提示状态
    private val _hasHint = MutableLiveData<Boolean>()
    val hasHint: LiveData<Boolean> = _hasHint

    init {
        startNewGame()
    }

    /**
     * 开始新游戏
     */
    fun startNewGame() {
        gameModel.initGame(CatGameModel.Difficulty.MEDIUM) // 固定使用中等难度
        updateObservables()
    }

    /**
     * 开始游戏
     */
    override fun startGame() {
        gameModel.startGame()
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
        gameModel.startGame() // 直接开始游戏，不显示start按钮
        updateObservables()
    }

    /**
     * 放置障碍物
     */
    fun placeBlock(x: Int, y: Int): Boolean {
        if (gameModel.getGameState() == CatGameModel.GameState.READY) {
            gameModel.startGame()
        }
        
        val success = gameModel.placeBlock(x, y)
        updateObservables()
        return success
    }

    /**
     * 撤销操作
     */
    fun undo(): Boolean {
        val success = gameModel.undo()
        updateObservables()
        return success
    }

    /**
     * 重做操作
     */
    fun redo(): Boolean {
        val success = gameModel.redo()
        updateObservables()
        return success
    }

    /**
     * 获取提示
     */
    fun getHint(): Boolean {
        val success = gameModel.getHint()
        updateObservables()
        return success
    }

    /**
     * 清除提示
     */
    fun clearHint() {
        // 提示会在下一步操作时自动清除
        updateObservables()
    }



    /**
     * 获取游戏模型
     */
    fun getGameModel(): CatGameModel = gameModel

    /**
     * 设置最少步数记录
     */
    fun setMinMovesRecord(moves: Int) {
        gameModel.setMinMovesRecord(moves)
        _minMoves.value = gameModel.getMinMovesRecord()
    }

    /**
     * 更新所有观察者数据
     */
    private fun updateObservables() {
        updateScore(gameModel.getPlayerMoves())
        _minMoves.value = gameModel.getMinMovesRecord()
        _catGameState.value = gameModel.getGameState()
        _playerMoves.value = gameModel.getPlayerMoves()
        _canUndo.value = gameModel.canUndo()
        _canRedo.value = gameModel.canRedo()
        _hasHint.value = gameModel.getHintPositions().isNotEmpty()
    }
} 