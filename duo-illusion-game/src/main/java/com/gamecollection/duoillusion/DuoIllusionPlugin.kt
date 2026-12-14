package com.gamecollection.duoillusion

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "双影幻境",
    description = "原创双角色等距视错觉解谜游戏，两名旅人互相触发机关走出回廊",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["益智", "解谜"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class DuoIllusionPlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "duo_illusion",
            name = "双影幻境",
            description = "原创双角色等距视错觉解谜游戏。切换两名角色、压住机关、旋转视角，让彼此抵达终点。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("益智", "解谜"),
            iconResId = R.drawable.ic_duo_illusion,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.duoillusion",
            fragmentClassName = "com.gamecollection.duoillusion.DuoIllusionFragment"
        )
    }

    override fun createGameFragment(): DuoIllusionFragment {
        return DuoIllusionFragment()
    }
}
