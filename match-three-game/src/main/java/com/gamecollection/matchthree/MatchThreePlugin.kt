package com.gamecollection.matchthree

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(name = "天天爱消除", description = "交换相邻萌宠，连续消除方块并挑战连击", author = "游戏集合", version = "1.0.0", categories = ["益智", "消除"], minSdkVersion = 24, targetSdkVersion = 34)
class MatchThreePlugin : GamePlugin {
    override fun getGameMetadata() = GameMetadata(id = "match_three", name = "天天爱消除", description = "交换相邻萌宠，连续消除方块并挑战连击", version = "1.0.0", author = "游戏集合", iconResId = R.drawable.match_pet, categories = listOf("益智", "消除"), difficulty = GameMetadata.Difficulty.EASY, packageName = "com.gamecollection.matchthree", fragmentClassName = "com.gamecollection.matchthree.MatchThreeFragment")
    override fun createGameFragment() = MatchThreeFragment()
}
