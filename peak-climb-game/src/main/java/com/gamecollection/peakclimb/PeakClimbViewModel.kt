package com.gamecollection.peakclimb

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class PeakClimbViewModel : BaseGameViewModel() {
    private val model = PeakClimbModel()
    private val _snapshot = MutableLiveData<PeakClimbModel.Snapshot>()
    val snapshot: LiveData<PeakClimbModel.Snapshot> = _snapshot
    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    init { sync("蓄力后抓住更高的锚点") }
    fun getModel(): PeakClimbModel = model
    fun initializeGame() { startGame(); sync("蓄力后抓住更高的锚点") }
    fun charge() { model.charge(); sync("蓄力 ${model.energy}") }
    fun launch() {
        if (gameState.value != GameState.PLAYING) return
        when (model.launch()) {
            PeakClimbModel.Result.HOOKED -> sync("抓稳了")
            PeakClimbModel.Result.SLIPPED -> sync("滑下去了")
            PeakClimbModel.Result.COMPLETED -> { updateScore(model.score); sync("登顶成功"); endGame() }
            PeakClimbModel.Result.FAILED -> { sync("摔到底了"); endGame() }
            else -> sync("继续")
        }
    }
    override fun restartGame() { model.reset(); super.restartGame(); sync("重新攀爬") }
    private fun sync(message: String) { _message.value = message; _snapshot.value = model.snapshot() }
}
