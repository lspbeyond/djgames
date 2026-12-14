package com.gamecollection.runner

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel

class RunnerViewModel : BaseGameViewModel() {
    val model = RunnerModel(); private val _score = MutableLiveData(0); val points: LiveData<Int> = _score; private val _coins = MutableLiveData(0); val coins: LiveData<Int> = _coins; private val _state = MutableLiveData(RunnerModel.State.READY); val state: LiveData<RunnerModel.State> = _state
    fun sync() { _score.value = model.score; _coins.value = model.coins; _state.value = model.state }
    fun left() { model.moveLeft(); sync() }; fun right() { model.moveRight(); sync() }; fun jump() { model.jump(); sync() }; fun restart() { model.reset(); sync() }
    init { model.reset(); sync() }
}
