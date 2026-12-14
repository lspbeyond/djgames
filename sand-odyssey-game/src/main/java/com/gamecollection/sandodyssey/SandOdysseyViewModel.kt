package com.gamecollection.sandodyssey

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class SandOdysseyViewModel : BaseGameViewModel() {
    private val model = SandOdysseyModel()
    private val _snapshot = MutableLiveData<SandOdysseyModel.Snapshot>()
    val snapshot: LiveData<SandOdysseyModel.Snapshot> = _snapshot
    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    init { sync("滑下沙丘，收集星光") }

    fun getModel(): SandOdysseyModel = model

    fun initializeGame() {
        startGame()
        sync("滑下沙丘，收集星光")
    }

    fun jump() {
        sync(if (model.jump()) "起跳" else "现在不能跳")
    }

    fun flip(active: Boolean) {
        model.holdFlip(active)
        sync(if (active) "翻转中" else "调整落地")
    }

    fun tick() {
        if (gameState.value != GameState.PLAYING) return
        when (model.tick()) {
            SandOdysseyModel.Result.RUNNING -> sync("顺坡加速")
            SandOdysseyModel.Result.SCORED_TRICK -> sync("完美翻转")
            SandOdysseyModel.Result.COLLECTED -> sync("收集星光")
            SandOdysseyModel.Result.FAILED -> {
                sync("落地失衡")
                endGame()
            }
            SandOdysseyModel.Result.COMPLETED -> {
                updateScore(model.score + model.coins * 20)
                sync("抵达绿洲")
                endGame()
            }
        }
    }

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync("重新出发")
    }

    private fun sync(message: String) {
        _message.value = message
        _snapshot.value = model.snapshot()
    }
}
