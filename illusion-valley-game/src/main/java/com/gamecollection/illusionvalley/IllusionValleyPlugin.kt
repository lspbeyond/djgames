package com.gamecollection.illusionvalley

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "等距幻境",
    description = "原创等距视错觉益智解谜游戏，旋转视角连接看似不可能的道路",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["益智", "解谜"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class IllusionValleyPlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "illusion_valley",
            name = "等距幻境",
            description = "原创等距视错觉益智解谜游戏。点击石台移动，旋转视角，让看似不可能的道路在视觉上相接。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("益智", "解谜"),
            iconResId = R.drawable.ic_illusion_valley,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.illusionvalley",
            fragmentClassName = "com.gamecollection.illusionvalley.IllusionValleyFragment"
        )
    }

    override fun createGameFragment(): IllusionValleyFragment {
        return IllusionValleyFragment()
    }
}
