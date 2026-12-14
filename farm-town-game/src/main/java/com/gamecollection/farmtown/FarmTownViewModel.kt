package com.gamecollection.farmtown

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class FarmTownViewModel : BaseGameViewModel() {
    private val model = FarmTownModel()
    private val _snapshot = MutableLiveData<FarmTownModel.Snapshot>()
    val snapshot: LiveData<FarmTownModel.Snapshot> = _snapshot
    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    init { sync("耕地、播种、浇水，睡一觉等作物成熟") }
    fun getModel(): FarmTownModel = model
    fun initializeGame() { startGame(); sync("耕地、播种、浇水，睡一觉等作物成熟") }
    fun up() = act { model.move(FarmTownModel.Direction.UP) }
    fun down() = act { model.move(FarmTownModel.Direction.DOWN) }
    fun left() = act { model.move(FarmTownModel.Direction.LEFT) }
    fun right() = act { model.move(FarmTownModel.Direction.RIGHT) }
    fun till() = act { model.till() }
    fun plant() = act { model.plant() }
    fun water() = act { model.water() }
    fun harvest() = act { model.harvest() }
    fun buySeed() = act { model.buySeed() }
    fun sleep() = act { model.sleep() }

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync("新的一季开始")
    }

    private fun act(action: () -> FarmTownModel.Result) {
        if (gameState.value != GameState.PLAYING) return
        when (action()) {
            FarmTownModel.Result.MOVED -> sync("走到新的田块")
            FarmTownModel.Result.BLOCKED -> sync("已经到农场边缘")
            FarmTownModel.Result.TILLED -> sync("翻好一块地")
            FarmTownModel.Result.PLANTED -> sync("种子埋好了")
            FarmTownModel.Result.WATERED -> sync("浇过水了")
            FarmTownModel.Result.HARVESTED -> sync("收获卖出")
            FarmTownModel.Result.BOUGHT -> sync("买了一包种子")
            FarmTownModel.Result.SLEPT -> sync("新的一天")
            FarmTownModel.Result.NO_ENERGY -> sync("体力用完了，睡觉恢复")
            FarmTownModel.Result.INVALID -> sync("这块地现在不能这样做")
            FarmTownModel.Result.COMPLETED -> {
                updateScore(model.gold)
                sync("农场目标达成")
                endGame()
            }
        }
    }

    private fun sync(message: String) {
        _message.value = message
        _snapshot.value = model.snapshot()
    }
}
