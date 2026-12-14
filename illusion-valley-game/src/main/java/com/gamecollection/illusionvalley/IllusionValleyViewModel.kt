package com.gamecollection.illusionvalley

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class IllusionValleyViewModel : BaseGameViewModel() {

    private val model = IllusionValleyModel()

    private val _levelTitle = MutableLiveData<String>()
    val levelTitle: LiveData<String> = _levelTitle

    private val _levelSubtitle = MutableLiveData<String>()
    val levelSubtitle: LiveData<String> = _levelSubtitle

    private val _rotation = MutableLiveData<Int>()
    val rotation: LiveData<Int> = _rotation

    private val _moves = MutableLiveData<Int>()
    val moves: LiveData<Int> = _moves

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    init {
        syncState("点击相邻石台前进")
    }

    fun getModel(): IllusionValleyModel = model

    fun initializeGame() {
        startGame()
        syncState("点击相邻石台前进")
    }

    override fun startGame() {
        super.startGame()
        syncState("点击相邻石台前进")
    }

    override fun restartGame() {
        model.resetCurrentLevel()
        super.restartGame()
        syncState("本关已重置")
    }

    fun rotateWorld() {
        if (gameState.value != GameState.PLAYING) return
        model.rotateWorld()
        syncState("视角 ${model.rotation + 1}/4")
    }

    fun moveTo(nodeId: Int) {
        if (gameState.value != GameState.PLAYING) return
        val result = model.moveTo(nodeId)
        when (result) {
            IllusionValleyModel.MoveResult.MOVED -> syncState("继续寻找相接的路")
            IllusionValleyModel.MoveResult.BLOCKED -> syncState("这条路还没有在视线里接上")
            IllusionValleyModel.MoveResult.COMPLETED -> {
                addScore(100 - model.moves.coerceAtMost(80))
                if (model.isLastLevelComplete()) {
                    syncState("所有幻境已走通")
                    endGame()
                } else {
                    syncState("本关完成，进入下一座塔")
                }
            }
            IllusionValleyModel.MoveResult.IGNORED -> syncState(_message.value ?: "")
        }
    }

    fun goToNextLevel() {
        if (model.nextLevel()) {
            startGame()
            syncState("新的回廊正在展开")
        }
    }

    fun isLevelComplete(): Boolean = model.completed

    private fun syncState(message: String) {
        _levelTitle.value = "${model.currentLevel.title} ${model.levelIndex + 1}/${model.levelCount}"
        _levelSubtitle.value = model.currentLevel.subtitle
        _rotation.value = model.rotation
        _moves.value = model.moves
        _message.value = message
    }
}
