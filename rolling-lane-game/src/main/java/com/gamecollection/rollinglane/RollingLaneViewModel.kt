package com.gamecollection.rollinglane

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class RollingLaneViewModel : BaseGameViewModel() {
    private val model = RollingLaneModel()
    private val _snapshot = MutableLiveData<RollingLaneModel.Snapshot>()
    val snapshot: LiveData<RollingLaneModel.Snapshot> = _snapshot
    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    init { sync("左右换道，遇到断层先跳跃") }
    fun getModel(): RollingLaneModel = model
    fun initializeGame() { startGame(); sync("左右换道，遇到断层先跳跃") }
    fun left() = act(RollingLaneModel.Action.LEFT)
    fun right() = act(RollingLaneModel.Action.RIGHT)
    fun jump() = act(RollingLaneModel.Action.JUMP)
    fun roll() = act(RollingLaneModel.Action.ROLL)

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync("重新出发")
    }

    private fun act(action: RollingLaneModel.Action) {
        if (gameState.value != GameState.PLAYING) return
        when (model.move(action)) {
            RollingLaneModel.Result.MOVED -> sync("稳稳向前")
            RollingLaneModel.Result.BLOCKED -> sync("跑道边缘")
            RollingLaneModel.Result.JUMP_READY -> sync("起跳准备")
            RollingLaneModel.Result.COLLECTED -> sync("收集宝石")
            RollingLaneModel.Result.CRASHED -> {
                sync("撞上障碍")
                endGame()
            }
            RollingLaneModel.Result.FELL -> {
                sync("掉出跑道")
                endGame()
            }
            RollingLaneModel.Result.COMPLETED -> {
                updateScore(model.score)
                sync("抵达终点")
                endGame()
            }
        }
    }

    private fun sync(message: String) {
        _message.value = message
        _snapshot.value = model.snapshot()
    }
}
