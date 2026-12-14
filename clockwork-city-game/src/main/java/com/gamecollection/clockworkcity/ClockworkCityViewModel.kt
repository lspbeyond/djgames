package com.gamecollection.clockworkcity

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class ClockworkCityViewModel : BaseGameViewModel() {

    private val model = ClockworkCityModel()

    private val _state = MutableLiveData<ClockworkCityModel.State>()
    val state: LiveData<ClockworkCityModel.State> = _state

    init {
        sync()
    }

    fun getModel(): ClockworkCityModel = model

    fun initializeGame() {
        startGame()
        sync()
    }

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync()
    }

    fun interact(hotspot: ClockworkCityModel.Hotspot) {
        if (gameState.value != GameState.PLAYING) return
        model.interact(hotspot)
        if (model.completed) {
            addScore(800 - model.moves.coerceAtMost(100) * 4)
            endGame()
        }
        sync()
    }

    fun pressPanel(value: Int) {
        if (gameState.value != GameState.PLAYING) return
        model.pressPanelButton(value)
        if (model.completed) {
            addScore(800 - model.moves.coerceAtMost(100) * 4)
            endGame()
        }
        sync()
    }

    private fun sync() {
        _state.value = model.state()
    }
}
