package com.gamecollection.sandodyssey

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "沙丘远行",
    description = "原创滑沙跑酷小游戏，跳跃翻转并收集星光",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["动作", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class SandOdysseyPlugin : GamePlugin {
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "sand_odyssey",
            name = "沙丘远行",
            description = "原创滑沙跑酷小游戏。顺坡加速、跳跃、翻转、收集星光并安全抵达绿洲。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("动作", "休闲"),
            iconResId = R.drawable.ic_sand_odyssey,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.sandodyssey",
            fragmentClassName = "com.gamecollection.sandodyssey.SandOdysseyFragment"
        )
    }

    override fun createGameFragment(): SandOdysseyFragment = SandOdysseyFragment()
}
