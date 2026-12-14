package com.gamecollection.hiddencats

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class HiddenCatsViewModel : BaseGameViewModel() {
    private val model = HiddenCatsModel()
    private val _snapshot = MutableLiveData<HiddenCatsModel.Snapshot>()
    val snapshot: LiveData<HiddenCatsModel.Snapshot> = _snapshot
    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    init { sync("在小镇场景里找出所有猫影") }
    fun getModel(): HiddenCatsModel = model
    fun initializeGame() { startGame(); sync("在小镇场景里找出所有猫影") }

    fun tapCell(x: Int, y: Int) {
        if (gameState.value != GameState.PLAYING) return
        when (model.tap(x, y)) {
            HiddenCatsModel.Result.FOUND -> sync("找到一只")
            HiddenCatsModel.Result.NEAR -> sync("很近了")
            HiddenCatsModel.Result.MISS -> sync("这里没有")
            HiddenCatsModel.Result.ALREADY -> sync("这只已经记录")
            HiddenCatsModel.Result.HINTED -> sync("提示已标记")
            HiddenCatsModel.Result.NO_HINTS -> sync("提示用完了")
            HiddenCatsModel.Result.COMPLETED -> {
                updateScore(model.score)
                sync("全部找到")
                endGame()
            }
        }
    }

    fun hint() {
        if (gameState.value != GameState.PLAYING) return
        when (model.hint()) {
            HiddenCatsModel.Result.HINTED -> sync("提示已标记")
            HiddenCatsModel.Result.NO_HINTS -> sync("提示用完了")
            HiddenCatsModel.Result.COMPLETED -> sync("已经找齐")
            else -> sync("继续寻找")
        }
    }

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync("重新观察")
    }

    private fun sync(message: String) {
        _message.value = message
        _snapshot.value = model.snapshot()
    }
}
