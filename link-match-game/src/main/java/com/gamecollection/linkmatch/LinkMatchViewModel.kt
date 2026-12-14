package com.gamecollection.linkmatch

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class LinkMatchViewModel : BaseGameViewModel() {

    private val model = LinkMatchModel()

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _pairs = MutableLiveData<Int>()
    val pairs: LiveData<Int> = _pairs

    init {
        sync("点击两个相同图案，路径最多转两次")
    }

    fun getModel(): LinkMatchModel = model

    fun initializeGame() {
        startGame()
        sync("点击两个相同图案，路径最多转两次")
    }

    fun select(row: Int, col: Int) {
        if (gameState.value != GameState.PLAYING) return
        val result = model.select(row, col)
        when (result) {
            LinkMatchModel.MatchResult.SELECTED -> sync("已选中，继续找相同图案")
            LinkMatchModel.MatchResult.CLEARED -> {
                addScore(10)
                sync("消除成功")
            }
            LinkMatchModel.MatchResult.BLOCKED -> sync("路径被挡住了")
            LinkMatchModel.MatchResult.MISMATCH -> sync("图案不同")
            LinkMatchModel.MatchResult.COMPLETED -> {
                addScore(100)
                sync("全部消除完成")
                endGame()
            }
            LinkMatchModel.MatchResult.IGNORED -> sync("请选择有图案的格子")
        }
    }

    fun hint() {
        val pair = model.hintPair()
        if (pair == null) {
            sync("没有可连接的对子，试试重排")
        } else {
            model.select(pair.first.row, pair.first.col)
            sync("提示：第 ${pair.first.row + 1} 行 ${pair.first.col + 1} 列")
        }
    }

    fun shuffle() {
        model.shuffleRemaining()
        sync("剩余图案已重排")
    }

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync("新一局开始")
    }

    private fun sync(message: String) {
        _message.value = message
        _pairs.value = model.clearedPairs
    }
}
