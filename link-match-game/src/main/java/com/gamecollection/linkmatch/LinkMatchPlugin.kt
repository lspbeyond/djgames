package com.gamecollection.linkmatch

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "连连看达人",
    description = "经典连线消除游戏，相同图案之间最多两次转弯即可消除",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["益智", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class LinkMatchPlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "link_match",
            name = "连连看达人",
            description = "经典连线消除游戏。选择两个相同图案，如果路径不穿过其他图案且最多转两次，就能消除。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("益智", "休闲"),
            iconResId = R.drawable.ic_link_match,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.linkmatch",
            fragmentClassName = "com.gamecollection.linkmatch.LinkMatchFragment"
        )
    }

    override fun createGameFragment(): LinkMatchFragment {
        return LinkMatchFragment()
    }
}
