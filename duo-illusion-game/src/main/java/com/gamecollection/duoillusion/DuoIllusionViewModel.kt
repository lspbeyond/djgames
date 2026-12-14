package com.gamecollection.duoillusion

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class DuoIllusionViewModel : BaseGameViewModel() {

    private val model = DuoIllusionModel()

    private val _title = MutableLiveData<String>()
    val title: LiveData<String> = _title

    private val _subtitle = MutableLiveData<String>()
    val subtitle: LiveData<String> = _subtitle

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _moves = MutableLiveData<Int>()
    val moves: LiveData<Int> = _moves

    private val _selectedActor = MutableLiveData<DuoIllusionModel.Actor>()
    val selectedActor: LiveData<DuoIllusionModel.Actor> = _selectedActor

    private val _rotation = MutableLiveData<Int>()
    val rotation: LiveData<Int> = _rotation

    init {
        sync("选择角色，点击相邻石台移动")
    }

    fun getModel(): DuoIllusionModel = model

    fun initializeGame() {
        startGame()
        sync("选择角色，点击相邻石台移动")
    }

    override fun restartGame() {
        model.resetCurrentLevel()
        super.restartGame()
        sync("本关已重置")
    }

    fun selectActor(actor: DuoIllusionModel.Actor) {
        model.selectActor(actor)
        sync(if (actor == DuoIllusionModel.Actor.GUIDE) "已选择白袍旅人" else "已选择小光影")
    }

    fun rotateWorld() {
        if (gameState.value != GameState.PLAYING) return
        model.rotateWorld()
        sync("视角 ${model.rotation + 1}/4")
    }

    fun moveTo(nodeId: Int) {
        if (gameState.value != GameState.PLAYING) return
        when (model.moveSelectedTo(nodeId)) {
            DuoIllusionModel.MoveResult.MOVED -> sync("两个人要互相照应")
            DuoIllusionModel.MoveResult.BLOCKED -> sync("这条路还没被机关或视角接上")
            DuoIllusionModel.MoveResult.COMPLETED -> {
                addScore(120 - model.moves.coerceAtMost(90))
                if (model.isLastLevelComplete()) {
                    sync("双影旅程完成")
                    endGame()
                } else {
                    sync("本关完成，继续前进")
                }
            }
            DuoIllusionModel.MoveResult.IGNORED -> sync(_message.value ?: "")
        }
    }

    fun goToNextLevel() {
        if (model.nextLevel()) {
            startGame()
            sync("新的双人回廊展开")
        }
    }

    fun isLevelComplete(): Boolean = model.completed

    private fun sync(message: String) {
        _title.value = "${model.currentLevel.title} ${model.levelIndex + 1}/${model.levelCount}"
        _subtitle.value = model.currentLevel.subtitle
        _message.value = message
        _moves.value = model.moves
        _selectedActor.value = model.selectedActor
        _rotation.value = model.rotation
    }
}
