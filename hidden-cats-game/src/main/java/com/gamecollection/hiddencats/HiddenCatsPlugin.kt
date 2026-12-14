package com.gamecollection.hiddencats

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(name = "寻猫图鉴", description = "原创隐藏物品小游戏，在小镇画面中找出所有猫影", author = "游戏集合", version = "1.0.0", categories = ["益智", "休闲"], minSdkVersion = 24, targetSdkVersion = 34)
class HiddenCatsPlugin : GamePlugin {
    override fun getGameMetadata(): GameMetadata = GameMetadata(
        id = "hidden_cats",
        name = "寻猫图鉴",
        description = "原创隐藏物品小游戏。观察小镇场景，点出藏起来的猫影，少误点拿高分。",
        author = "游戏集合",
        version = "1.0.0",
        categories = listOf("益智", "休闲"),
        iconResId = R.drawable.ic_hidden_cats,
        minPlayers = 1,
        maxPlayers = 1,
        difficulty = GameMetadata.Difficulty.EASY,
        estimatedPlayTime = GameMetadata.PlayTime.SHORT,
        packageName = "com.gamecollection.hiddencats",
        fragmentClassName = "com.gamecollection.hiddencats.HiddenCatsFragment"
    )

    override fun createGameFragment(): HiddenCatsFragment = HiddenCatsFragment()
}
