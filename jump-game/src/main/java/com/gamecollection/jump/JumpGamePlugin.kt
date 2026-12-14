package com.gamecollection.jump

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

/**
 * 跳一跳游戏插件
 */
@GameInfo(
    name = "跳一跳",
    description = "通过长按屏幕并释放控制小人向前跳，跳到下一个方块上为成功",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["热门", "休闲"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class JumpGamePlugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "jump_game",
            name = "跳一跳",
            description = "通过长按屏幕并释放控制小人向前跳，跳到下一个方块上为成功，同时显示一个新的方块；未跳到方块上为失败，游戏结束。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("热门", "休闲"),
            iconResId = com.gamecollection.jump.R.drawable.ic_jump_game,
            screenshotResIds = emptyList(), // 将在后面添加截图资源
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.EASY,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.jump",
            fragmentClassName = "com.gamecollection.jump.JumpGameFragment"
        )
    }
    
    override fun createGameFragment(): JumpGameFragment {
        return JumpGameFragment()
    }
    
    override fun isGameAvailable(): Boolean {
        return true
    }
    
    override fun getRequiredPermissions(): List<String> {
        return emptyList() // 跳一跳游戏不需要特殊权限
    }
    
    override fun onGameInstalled() {
        // 游戏安装完成后的回调
    }
    
    override fun onGameUninstalled() {
        // 游戏卸载后的回调
    }
} 