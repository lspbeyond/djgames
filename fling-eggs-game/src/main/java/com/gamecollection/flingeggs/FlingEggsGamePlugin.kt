package com.gamecollection.flingeggs

import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

class FlingEggsGamePlugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "guandan",
            name = "掼蛋",
            description = "经典的掼蛋游戏，4人2V2对战",
            version = "1.0.0",
            author = "Game Collection",
            categories = listOf("卡牌游戏"),
            iconResId = R.drawable.ic_fling_eggs_game,
            minPlayers = 4,
            maxPlayers = 4,
            estimatedPlayTime = GameMetadata.PlayTime.MEDIUM,
            difficulty = GameMetadata.Difficulty.MEDIUM
        )
    }
    
    override fun createGameFragment(): BaseGameFragment {
        return FlingEggsGameFragment()
    }
    
    override fun isGameAvailable(): Boolean = true
    
    override fun getRequiredPermissions(): List<String> = emptyList()
}
