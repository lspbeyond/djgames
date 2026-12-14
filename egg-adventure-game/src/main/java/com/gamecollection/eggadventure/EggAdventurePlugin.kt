package com.gamecollection.eggadventure

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "茶蛋奇遇",
    description = "原创单屏关卡解谜冒险，移动、跳跃、找钥匙、按按钮过关",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["冒险", "益智"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class EggAdventurePlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "egg_adventure",
            name = "茶蛋奇遇",
            description = "原创单屏关卡解谜冒险。控制小蛋移动跳跃，收集钥匙、触发按钮、避开尖刺并抵达门口。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("冒险", "益智"),
            iconResId = R.drawable.ic_egg_adventure,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.eggadventure",
            fragmentClassName = "com.gamecollection.eggadventure.EggAdventureFragment"
        )
    }

    override fun createGameFragment(): EggAdventureFragment {
        return EggAdventureFragment()
    }
}
