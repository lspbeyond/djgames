package com.gamecollection.catgame

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

/**
 * 围住神经猫游戏插件
 * 集成围住神经猫游戏到游戏框架
 */
@GameInfo(
    name = "围住神经猫",
    description = "策略益智游戏，通过放置障碍物围住神经猫，挑战你的逻辑思维！",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["热门", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class CatGamePlugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "cat_game",
            name = "围住神经猫",
            description = "策略益智游戏！通过放置障碍物围住神经猫，阻止它逃到边界。支持多种难度，提供提示功能，挑战你的逻辑思维和策略规划能力！",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("热门", "休闲"),
            iconResId = R.drawable.ic_cat_game,
            screenshotResIds = emptyList(),
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.catgame",
            fragmentClassName = "com.gamecollection.catgame.CatGameFragment"
        )
    }
    
    override fun createGameFragment(): CatGameFragment {
        return CatGameFragment()
    }
    
    override fun isGameAvailable(): Boolean {
        return true
    }
    
    override fun getRequiredPermissions(): List<String> {
        return emptyList()
    }
    
    override fun onGameInstalled() {
        // 游戏安装完成后的回调
    }
    
    override fun onGameUninstalled() {
        // 游戏卸载后的回调
    }
} 