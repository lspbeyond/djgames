package com.gamecollection.matchthree

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel

class MatchThreeViewModel : BaseGameViewModel() {
    val model = MatchThreeModel()
    private val _score = MutableLiveData(0); val points: LiveData<Int> = _score
    private val _moves = MutableLiveData(MatchThreeModel.MAX_MOVES); val moves: LiveData<Int> = _moves
    private val _message = MutableLiveData("点击相邻方块交换，三个相同即可消除"); val message: LiveData<String> = _message
    fun tap(row: Int, col: Int): MatchThreeModel.Result { val result = model.select(row, col); _score.value = model.score; _moves.value = model.moves; _message.value = when (result) { MatchThreeModel.Result.CLEARED -> "消除成功  连击 x${model.combo}"; MatchThreeModel.Result.NO_MATCH -> "需要三个相同方块连成一线"; MatchThreeModel.Result.GAME_OVER -> "本局结束，点击重开再来一局"; MatchThreeModel.Result.COMPLETED -> "太棒了！达成目标分数"; else -> "选择相邻方块" }; return result }
    fun restart() { model.reset(); _score.value = 0; _moves.value = MatchThreeModel.MAX_MOVES; _message.value = "点击相邻方块交换，三个相同即可消除" }
}
