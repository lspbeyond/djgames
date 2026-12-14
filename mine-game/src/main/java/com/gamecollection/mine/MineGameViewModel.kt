package com.gamecollection.mine

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 扫雷游戏ViewModel
 * 负责管理游戏逻辑和状态
 */
class MineGameViewModel : ViewModel() {
    
    // 游戏模型
    private val gameModel = MineGameModel()
    
    // 当前难度
    private var currentDifficulty = Difficulty.BEGINNER
    
    // 游戏状态
    private val _gameState = MutableLiveData<GameState>()
    val gameState: LiveData<GameState> = _gameState
    
    // 剩余地雷数
    private val _remainingMines = MutableLiveData<Int>()
    val remainingMines: LiveData<Int> = _remainingMines
    
    // 游戏时间
    private val _gameTime = MutableLiveData<Int>()
    val gameTime: LiveData<Int> = _gameTime
    
    // 游戏网格更新
    private val _gridUpdate = MutableLiveData<Unit>()
    val gridUpdate: LiveData<Unit> = _gridUpdate
    
    // 游戏结果消息
    private val _gameMessage = MutableLiveData<String>()
    val gameMessage: LiveData<String> = _gameMessage
    
    // 计时器相关
    private var gameTimer: Job? = null
    private var gameStartTime = 0L
    private var isGameStarted = false
    
    init {
        initGame(currentDifficulty)
    }
    
    /**
     * 获取游戏模型
     */
    fun getGameModel(): MineGameModel = gameModel
    
    /**
     * 初始化游戏
     */
    fun initGame(difficulty: Difficulty) {
        currentDifficulty = difficulty
        gameModel.initGame(difficulty)
        
        _gameState.value = GameState.PLAYING
        _remainingMines.value = difficulty.mines
        _gameTime.value = 0
        _gridUpdate.value = Unit
        
        // 重置计时器
        stopTimer()
        isGameStarted = false
    }
    
    /**
     * 处理格子点击
     */
    fun onCellClick(row: Int, col: Int) {
        if (gameModel.gameState != GameState.PLAYING) return
        
        val cell = gameModel.getCell(row, col) ?: return
        
        // 如果是第一次点击，生成地雷并开始计时
        if (!isGameStarted) {
            gameModel.generateMines(row, col)
            startTimer()
            isGameStarted = true
        }
        
        // 如果格子已被揭开或标记，不做处理
        if (cell.state != CellState.HIDDEN) return
        
        // 翻开格子
        gameModel.revealCell(row, col)
        
        // 更新UI
        updateGameState()
        _gridUpdate.value = Unit
        
        // 检查游戏结果
        when (gameModel.gameState) {
            GameState.WON -> {
                stopTimer()
                _gameMessage.value = "恭喜！你赢了！用时${_gameTime.value}秒"
            }
            GameState.LOST -> {
                stopTimer()
                _gameMessage.value = "游戏结束！踩到地雷了"
            }
            GameState.PLAYING -> {
                // 游戏继续
            }
        }
    }
    
    /**
     * 切换旗子
     */
    fun toggleFlag(row: Int, col: Int) {
        if (gameModel.gameState != GameState.PLAYING) return
        
        gameModel.toggleFlag(row, col)
        updateGameState()
        _gridUpdate.value = Unit
    }
    
    /**
     * 重新开始游戏
     */
    fun restartGame() {
        initGame(currentDifficulty)
    }
    
    /**
     * 改变游戏难度
     */
    fun changeDifficulty(difficulty: Difficulty) {
        if (difficulty != currentDifficulty) {
            initGame(difficulty)
        }
    }
    
    /**
     * 快捷挖雷：双击已挖开的数字格子
     */
    fun onCellDoubleClick(row: Int, col: Int) {
        if (gameModel.gameState != GameState.PLAYING) return
        
        val success = gameModel.quickReveal(row, col)
        if (success) {
            // 更新UI
            updateGameState()
            _gridUpdate.value = Unit
            
            // 检查游戏结果
            when (gameModel.gameState) {
                GameState.WON -> {
                    stopTimer()
                    _gameMessage.value = "恭喜！你赢了！用时${_gameTime.value}秒"
                }
                GameState.LOST -> {
                    stopTimer()
                    _gameMessage.value = "游戏结束！插旗有误，挖到地雷了"
                }
                GameState.PLAYING -> {
                    // 游戏继续
                }
            }
        }
    }
    
    /**
     * 更新游戏状态
     */
    private fun updateGameState() {
        _gameState.value = gameModel.gameState
        _remainingMines.value = gameModel.getRemainingMines()
    }
    
    /**
     * 开始计时
     */
    private fun startTimer() {
        gameStartTime = System.currentTimeMillis()
        gameTimer = viewModelScope.launch {
            while (gameModel.gameState == GameState.PLAYING) {
                val elapsed = ((System.currentTimeMillis() - gameStartTime) / 1000).toInt()
                _gameTime.postValue(elapsed.coerceAtMost(999)) // 最大999秒
                delay(1000)
            }
        }
    }
    
    /**
     * 停止计时
     */
    private fun stopTimer() {
        gameTimer?.cancel()
        gameTimer = null
    }
    
    /**
     * 获取当前难度
     */
    fun getCurrentDifficulty(): Difficulty = currentDifficulty
    
    /**
     * 清理资源
     */
    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
