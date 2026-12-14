package com.gamecollection.sudoku

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class SudokuViewModel : BaseGameViewModel() {

    private val model = SudokuModel()

    private val _title = MutableLiveData<String>()
    val title: LiveData<String> = _title

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _mistakes = MutableLiveData<Int>()
    val mistakes: LiveData<Int> = _mistakes

    private val _filled = MutableLiveData<Int>()
    val filled: LiveData<Int> = _filled

    init {
        sync("选择空格，再点击数字")
    }

    fun getModel(): SudokuModel = model

    fun initializeGame() {
        startGame()
        sync("选择空格，再点击数字")
    }

    fun select(row: Int, col: Int) {
        model.select(row, col)
        sync("候选：${model.candidateValues(row, col).joinToString(" ").ifEmpty { "-" }}")
    }

    fun setNumber(value: Int) {
        if (gameState.value != GameState.PLAYING) return
        val result = model.setSelectedValue(value)
        when (result) {
            SudokuModel.SetResult.PLACED -> sync(if (value == 0) "已清除" else "填入 $value")
            SudokuModel.SetResult.MISTAKE -> sync("这个数字不对，先留着给你观察")
            SudokuModel.SetResult.COMPLETED -> {
                addScore(1000 - model.mistakes * 40)
                sync("完成！")
                endGame()
            }
            SudokuModel.SetResult.IGNORED -> sync("这个格子不能修改")
        }
    }

    override fun restartGame() {
        model.resetCurrentPuzzle()
        super.restartGame()
        sync("本局已重置")
    }

    fun hint() {
        if (model.fillHint()) {
            if (model.completed) {
                sync("完成！")
                endGame()
            } else {
                sync("已填入一个提示")
            }
        } else {
            sync("暂无可提示的格子")
        }
    }

    fun nextPuzzle() {
        model.nextPuzzle()
        startGame()
        sync("新题开始")
    }

    private fun sync(message: String) {
        _title.value = "数独 - ${model.currentPuzzle.name}"
        _message.value = message
        _mistakes.value = model.mistakes
        _filled.value = model.filledCount()
    }
}
