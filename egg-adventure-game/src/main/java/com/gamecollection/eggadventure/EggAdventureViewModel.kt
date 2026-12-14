package com.gamecollection.eggadventure

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class EggAdventureViewModel : BaseGameViewModel() {

    private val model = EggAdventureModel()

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _levelTitle = MutableLiveData<String>()
    val levelTitle: LiveData<String> = _levelTitle

    private val _moves = MutableLiveData<Int>()
    val moves: LiveData<Int> = _moves

    init {
        sync("移动、跳跃，找到通关办法")
    }

    fun getModel(): EggAdventureModel = model

    fun initializeGame() {
        startGame()
        sync("移动、跳跃，找到通关办法")
    }

    fun perform(action: EggAdventureModel.Action) {
        if (gameState.value != GameState.PLAYING) return
        when (model.perform(action)) {
            EggAdventureModel.StepResult.MOVED -> sync("继续探索")
            EggAdventureModel.StepResult.COLLECTED_KEY -> sync("拿到钥匙")
            EggAdventureModel.StepResult.BUTTON_ON -> sync("桥出现了")
            EggAdventureModel.StepResult.COMPLETED -> {
                addScore(120 - model.moves.coerceAtMost(80))
                if (model.isLastLevelComplete()) {
                    sync("全部关卡完成")
                    endGame()
                } else {
                    sync("通关！进入下一关")
                }
            }
            EggAdventureModel.StepResult.FAILED -> {
                sync("碰到尖刺，重来吧")
                endGame()
            }
            EggAdventureModel.StepResult.BLOCKED -> sync("走不通")
        }
    }

    fun nextLevel() {
        if (model.nextLevel()) {
            startGame()
            sync("新关卡开始")
        }
    }

    override fun restartGame() {
        model.resetCurrentLevel()
        super.restartGame()
        sync("本关重置")
    }

    fun isLevelComplete(): Boolean = model.completed

    private fun sync(message: String) {
        _message.value = message
        _levelTitle.value = "${model.currentLevel.title} ${model.levelIndex + 1}/${model.levelCount}"
        _moves.value = model.moves
    }
}
