package com.gamecollection.gardenguard

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "萝卜守卫战",
    description = "原创塔防小游戏，建造炮塔守住终点萝卜",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["策略", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class GardenGuardPlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "garden_guard",
            name = "萝卜守卫战",
            description = "原创塔防小游戏。点击空位建造或升级炮塔，开启波次，阻止怪物走到萝卜旁。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("策略", "休闲"),
            iconResId = R.drawable.ic_garden_guard,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.gardenguard",
            fragmentClassName = "com.gamecollection.gardenguard.GardenGuardFragment"
        )
    }

    override fun createGameFragment(): GardenGuardFragment {
        return GardenGuardFragment()
    }
}
