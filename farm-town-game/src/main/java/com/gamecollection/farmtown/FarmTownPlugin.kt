package com.gamecollection.farmtown

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(name = "星田小镇", description = "原创农场经营小游戏，耕作、种植、浇水、收获", author = "游戏集合", version = "1.0.0", categories = ["经营", "休闲"], minSdkVersion = 24, targetSdkVersion = 34)
class FarmTownPlugin : GamePlugin {
    override fun getGameMetadata(): GameMetadata = GameMetadata(
        id = "farm_town",
        name = "星田小镇",
        description = "原创农场经营小游戏。规划体力，种下作物，隔天浇水成长，收获金币建设小镇。",
        author = "游戏集合",
        version = "1.0.0",
        categories = listOf("经营", "休闲"),
        iconResId = R.drawable.ic_farm_town,
        minPlayers = 1,
        maxPlayers = 1,
        difficulty = GameMetadata.Difficulty.MEDIUM,
        estimatedPlayTime = GameMetadata.PlayTime.SHORT,
        packageName = "com.gamecollection.farmtown",
        fragmentClassName = "com.gamecollection.farmtown.FarmTownFragment"
    )

    override fun createGameFragment(): FarmTownFragment = FarmTownFragment()
}
