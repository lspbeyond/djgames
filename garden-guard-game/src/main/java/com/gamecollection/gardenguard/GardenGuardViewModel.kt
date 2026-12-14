package com.gamecollection.gardenguard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.framework.base.GameState

class GardenGuardViewModel : BaseGameViewModel() {

    private val model = GardenGuardModel()

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _snapshot = MutableLiveData<GardenGuardModel>()
    val snapshot: LiveData<GardenGuardModel> = _snapshot

    init {
        sync("建造炮塔，守住萝卜")
    }

    fun getModel(): GardenGuardModel = model

    fun initializeGame() {
        startGame()
        sync("建造炮塔，守住萝卜")
    }

    fun build(slot: Int) {
        if (gameState.value != GameState.PLAYING) return
        val message = when (model.buildOrUpgrade(slot)) {
            GardenGuardModel.BuildResult.BUILT -> "炮塔建好了"
            GardenGuardModel.BuildResult.UPGRADED -> "炮塔升级"
            GardenGuardModel.BuildResult.NOT_ENOUGH_COINS -> "金币不够"
            GardenGuardModel.BuildResult.INVALID_SLOT -> "这里不能建塔"
            GardenGuardModel.BuildResult.WAVE_RUNNING -> "波次进行中，稍后建塔"
        }
        sync(message)
    }

    fun startWave() {
        if (gameState.value != GameState.PLAYING) return
        sync(if (model.startWave()) "怪物来了" else "不能开始波次")
    }

    fun tick() {
        if (gameState.value != GameState.PLAYING) return
        when (model.tick()) {
            GardenGuardModel.TickResult.IDLE -> sync("等待下一波")
            GardenGuardModel.TickResult.RUNNING -> sync("战斗中")
            GardenGuardModel.TickResult.COMPLETED -> {
                updateScore(model.score + model.lives * 30 + model.coins)
                sync("萝卜守住了")
                endGame()
            }
            GardenGuardModel.TickResult.FAILED -> {
                sync("萝卜被吃掉了")
                endGame()
            }
        }
    }

    override fun restartGame() {
        model.reset()
        super.restartGame()
        sync("新一局开始")
    }

    private fun sync(message: String) {
        _message.value = message
        _snapshot.value = model
    }
}
