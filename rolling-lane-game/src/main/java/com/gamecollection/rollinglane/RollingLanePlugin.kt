package com.gamecollection.rollinglane

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(name = "滚动天路", description = "原创节奏滚动小游戏，换道、跳跃、躲开断层与障碍", author = "游戏集合", version = "1.0.0", categories = ["动作", "节奏"], minSdkVersion = 24, targetSdkVersion = 34)
class RollingLanePlugin : GamePlugin {
    override fun getGameMetadata(): GameMetadata = GameMetadata(
        id = "rolling_lane",
        name = "滚动天路",
        description = "原创节奏滚动小游戏。控制小球换道与跳跃，穿过悬空跑道并收集宝石。",
        author = "游戏集合",
        version = "1.0.0",
        categories = listOf("动作", "节奏"),
        iconResId = R.drawable.ic_rolling_lane,
        minPlayers = 1,
        maxPlayers = 1,
        difficulty = GameMetadata.Difficulty.MEDIUM,
        estimatedPlayTime = GameMetadata.PlayTime.SHORT,
        packageName = "com.gamecollection.rollinglane",
        fragmentClassName = "com.gamecollection.rollinglane.RollingLaneFragment"
    )

    override fun createGameFragment(): RollingLaneFragment = RollingLaneFragment()
}
