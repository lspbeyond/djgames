package com.gamecollection.game2048

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

/**
 * 2048游戏插件
 * 集成2048游戏到游戏框架
 */
@GameInfo(
    name = "2048",
    description = "合并相同数字，达到2048！经典的数字拼图游戏",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["益智", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class Game2048Plugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "game2048",
            name = "2048",
            description = "合并相同数字，达到2048！经典的数字拼图游戏",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("益智", "休闲"),
            iconResId = R.drawable.ic_game2048,
            screenshotResIds = emptyList(),
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.MEDIUM,
            packageName = "com.gamecollection.game2048",
            fragmentClassName = "com.gamecollection.game2048.Game2048Fragment"
        )
    }
    
    override fun createGameFragment(): Game2048Fragment {
        return Game2048Fragment()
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