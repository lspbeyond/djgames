package com.gamecollection.template

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

/**
 * 模板游戏插件
 * 这是一个游戏模板，可以作为新游戏开发的起点
 * 
 * 开发新游戏时：
 * 1. 复制此模板到新的模块
 * 2. 修改GameInfo注解中的游戏信息
 * 3. 实现具体的游戏逻辑
 * 4. 创建自定义的游戏视图和控制器
 */
@GameInfo(
    name = "模板游戏",
    description = "这是一个游戏开发模板，展示了如何创建新的游戏插件",
    version = "1.0.0",
    author = "游戏框架",
    categories = ["模板"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class TemplateGamePlugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "template_game",
            name = "模板游戏",
            description = "这是一个游戏开发模板，展示了如何创建新的游戏插件",
            author = "游戏框架",
            version = "1.0.0",
            categories = listOf("模板"),
            iconResId = 0,
            screenshotResIds = emptyList(),
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.EASY,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.template",
            fragmentClassName = "com.gamecollection.template.TemplateGameFragment"
        )
    }
    
    override fun createGameFragment(): TemplateGameFragment {
        return TemplateGameFragment()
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