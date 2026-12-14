package com.gamecollection.flingeggs

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.gamecollection.framework.base.BaseGameViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FlingEggsGameViewModel : BaseGameViewModel() {
    private val engine = GuanDanGameEngine()
    private var botTurnJob: Job? = null
    private var delayedAutoHintJob: Job? = null
    private var lastObservedCurrentPlayer: Int? = null

    private val _snapshot = MutableLiveData<GameSnapshot>()
    val snapshot: LiveData<GameSnapshot> = _snapshot

    init {
        engine.startNewGame()
        publish()
    }

    override fun startGame() {
        super.startGame()
        botTurnJob?.cancel()
        delayedAutoHintJob?.cancel()
        lastObservedCurrentPlayer = null
        engine.startNewGame()
        publish()
        scheduleBotTurns()
    }

    override fun restartGame() {
        super.restartGame()
        botTurnJob?.cancel()
        delayedAutoHintJob?.cancel()
        lastObservedCurrentPlayer = null
        engine.startNewGame()
        publish()
        scheduleBotTurns()
    }

    fun newRound() {
        botTurnJob?.cancel()
        delayedAutoHintJob?.cancel()
        lastObservedCurrentPlayer = null
        engine.startNewGame()
        publish()
        scheduleBotTurns()
    }

    fun setDifficulty(difficulty: BotDifficulty) {
        engine.setDifficulty(difficulty)
        publish()
        scheduleBotTurns()
    }

    fun toggleCard(cardId: Int) {
        engine.toggleCard(cardId)
        publish()
    }

    fun clearSelection() {
        engine.clearSelection()
        publish()
    }

    fun playSelected() {
        if (engine.humanPlaySelected()) {
            publish()
            scheduleBotTurns()
        } else {
            publish()
        }
    }

    fun pass() {
        if (engine.humanPass()) {
            publish()
            scheduleBotTurns()
        } else {
            publish()
        }
    }

    fun hint() {
        engine.requestHint()
        publish()
    }

    fun dismissHint() {
        engine.dismissHintPopup()
        publish()
    }

    fun dismissRoundSummary() {
        engine.dismissRoundSummary()
        publish()
    }

    fun setAutoHintEnabled(enabled: Boolean) {
        if (!enabled) delayedAutoHintJob?.cancel()
        engine.setAutoHintEnabled(enabled)
        publish()
    }

    fun groupHand() {
        engine.groupHumanHand()
        publish()
    }

    fun sortHandByPower() {
        engine.sortHumanHandByPower()
        publish()
    }

    fun setHandArrangementMode(mode: HandArrangementMode) {
        engine.setHandArrangementMode(mode)
        publish()
    }

    fun moveCard(draggedCardId: Int, targetCardId: Int) {
        engine.moveHumanCard(draggedCardId, targetCardId)
        publish()
    }

    private fun scheduleBotTurns() {
        botTurnJob?.cancel()
        if (!engine.isBotTurn()) return
        botTurnJob = viewModelScope.launch {
            while (engine.isBotTurn()) {
                engine.playCurrentBotTurn()
                publish()
                if (engine.isBotTurn()) delay(3000L)
            }
        }
    }

    private fun publish() {
        val state = engine.snapshot()
        val previousPlayer = lastObservedCurrentPlayer
        delayedAutoHintJob?.cancel()
        lastObservedCurrentPlayer = state.currentPlayer
        _snapshot.value = state
        if (state.currentPlayer == 0 && state.autoHintEnabled && !state.gameOver && !state.hintPopupVisible) {
            if (previousPlayer == null) {
                engine.requestHint()
                _snapshot.value = engine.snapshot()
            } else if (previousPlayer != 0 && previousPlayer == 3) {
                delayedAutoHintJob = viewModelScope.launch {
                    delay(2_000L)
                    val latest = engine.snapshot()
                    if (latest.currentPlayer == 0 && latest.autoHintEnabled && !latest.gameOver && !latest.hintPopupVisible) {
                        engine.requestHint()
                        publish()
                    }
                }
            } else if (previousPlayer != 0) {
                engine.requestHint()
                _snapshot.value = engine.snapshot()
            }
        }
        updateScore(state.players[0].finishedOrder?.let { 30 - it * 5 } ?: (27 - state.players[0].hand.size))
        if (state.gameOver) endGame()
    }
}
