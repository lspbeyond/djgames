package com.gamecollection.framework.game

import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.model.GameMetadata

/**
 * 游戏插件接口
 * 所有游戏都必须实现此接口才能被框架识别和加载
 */
interface GamePlugin {
    
    /**
     * 获取游戏元数据
     * @return 游戏元数据
     */
    fun getGameMetadata(): GameMetadata
    
    /**
     * 创建游戏Fragment
     * @return 游戏Fragment实例
     */
    fun createGameFragment(): BaseGameFragment
    
    /**
     * 是否可用
     * @return true表示可用，false表示不可用
     */
    fun isGameAvailable(): Boolean = true
    
    /**
     * 获取所需权限
     * @return 权限列表
     */
    fun getRequiredPermissions(): List<String> = emptyList()
    
    /**
     * 游戏安装完成回调
     */
    fun onGameInstalled() {}
    
    /**
     * 游戏卸载回调
     */
    fun onGameUninstalled() {}
} 