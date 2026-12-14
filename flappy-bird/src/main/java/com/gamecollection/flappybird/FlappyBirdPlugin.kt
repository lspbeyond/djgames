package com.gamecollection.flappybird

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.annotation.ScreenOrientation
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

/**
 * Flappy Bird游戏插件
 * 集成Flappy Bird游戏到游戏框架
 */
@GameInfo(
    name = "Flappy Bird",
    description = "点击屏幕控制小鸟飞行，避开管道障碍物！经典的飞行避障游戏",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["热门", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34,
    screenOrientation = ScreenOrientation.LANDSCAPE
)
class FlappyBirdPlugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "flappy_bird",
            name = "Flappy Bird",
            description = "点击屏幕控制小鸟飞行，避开管道障碍物！经典的飞行避障游戏，随着分数增加难度会逐渐提升。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("热门", "休闲"),
            iconResId = R.drawable.ic_flappy_bird,
            screenshotResIds = emptyList(),
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.flappybird",
            fragmentClassName = "com.gamecollection.flappybird.FlappyBirdFragment"
        )
    }
    
    override fun createGameFragment(): FlappyBirdFragment {
        return FlappyBirdFragment()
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