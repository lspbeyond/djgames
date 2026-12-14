package com.gamecollection.clockworkcity

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "机械谜城",
    description = "原创机械城点触解谜游戏，收集零件、修复机关、启动钟塔",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["益智", "解谜"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class ClockworkCityPlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "clockwork_city",
            name = "机械谜城",
            description = "原创机械城点触解谜游戏。探索巷口、工坊与钟塔，收集道具并按正确顺序启动机关。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("益智", "解谜"),
            iconResId = R.drawable.ic_clockwork_city,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.clockworkcity",
            fragmentClassName = "com.gamecollection.clockworkcity.ClockworkCityFragment"
        )
    }

    override fun createGameFragment(): ClockworkCityFragment {
        return ClockworkCityFragment()
    }
}
