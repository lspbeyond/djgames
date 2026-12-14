package com.gamecollection.framework.manager

import android.content.Context
import android.content.pm.PackageManager
import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.annotation.ScreenOrientation
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata
import java.util.concurrent.ConcurrentHashMap

/**
 * 游戏管理器
 * 负责游戏插件的发现、加载和管理
 */
class GameManager private constructor() {
    
    companion object {
        @Volatile
        private var INSTANCE: GameManager? = null
        
        fun getInstance(): GameManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GameManager().also { INSTANCE = it }
            }
        }
    }
    
    private val gamePlugins = ConcurrentHashMap<String, GamePlugin>()
    private val gameMetadata = ConcurrentHashMap<String, GameMetadata>()
    
    /**
     * 初始化游戏管理器
     * @param context 上下文
     */
    fun initialize(context: Context) {
        discoverGames(context)
    }
    
    /**
     * 发现并加载游戏插件
     * @param context 上下文
     */
    private fun discoverGames(context: Context) {
        try {
            // 获取所有已安装的包
            val packageManager = context.packageManager
            val packages = packageManager.getInstalledPackages(PackageManager.GET_META_DATA)
            
            for (packageInfo in packages) {
                // 检查是否是游戏包
                if (isGamePackage(packageInfo.packageName)) {
                    loadGameFromPackage(context, packageInfo.packageName)
                }
            }
            
            // 加载内置游戏
            loadBuiltInGames(context)
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * 判断是否是游戏包
     * @param packageName 包名
     * @return 是否是游戏包
     */
    private fun isGamePackage(packageName: String): Boolean {
        // 检查包名是否符合游戏插件的命名规范
        return packageName.contains(".game.") || packageName.endsWith(".game")
    }
    
    /**
     * 从包中加载游戏
     * @param context 上下文
     * @param packageName 包名
     */
    private fun loadGameFromPackage(context: Context, packageName: String) {
        try {
            val packageContext = context.createPackageContext(packageName, Context.CONTEXT_INCLUDE_CODE)
            val classLoader = packageContext.classLoader
            
            // 尝试加载游戏插件类
            val gamePluginClassName = "$packageName.GamePluginImpl"
            val gamePluginClass = Class.forName(gamePluginClassName, true, classLoader)
            
            if (GamePlugin::class.java.isAssignableFrom(gamePluginClass)) {
                val gamePlugin = gamePluginClass.getDeclaredConstructor().newInstance() as GamePlugin
                registerGame(gamePlugin)
            }
        } catch (e: Exception) {
            // 加载失败，可能不是有效的游戏插件
            e.printStackTrace()
        }
    }
    
    /**
     * 加载内置游戏
     * @param context 上下文
     */
    private fun loadBuiltInGames(context: Context) {
        // 通过反射扫描当前应用中的游戏插件
        // 这里可以根据实际需要扩展
    }
    
    /**
     * 注册游戏插件
     * @param gamePlugin 游戏插件
     */
    fun registerGame(gamePlugin: GamePlugin) {
        val metadata = gamePlugin.getGameMetadata()
        gamePlugins[metadata.id] = gamePlugin
        gameMetadata[metadata.id] = metadata
    }
    
    /**
     * 取消注册游戏插件
     * @param gameId 游戏ID
     */
    fun unregisterGame(gameId: String) {
        gamePlugins.remove(gameId)?.onGameUninstalled()
        gameMetadata.remove(gameId)
    }
    
    /**
     * 获取游戏插件
     * @param gameId 游戏ID
     * @return 游戏插件，如果不存在返回null
     */
    fun getGamePlugin(gameId: String): GamePlugin? {
        return gamePlugins[gameId]
    }
    
    /**
     * 获取游戏元数据
     * @param gameId 游戏ID
     * @return 游戏元数据，如果不存在返回null
     */
    fun getGameMetadata(gameId: String): GameMetadata? {
        return gameMetadata[gameId]
    }
    
    /**
     * 获取所有已注册的游戏
     * @return 游戏元数据列表
     */
    fun getAllGames(): List<GameMetadata> {
        return gameMetadata.values.toList()
    }
    
    /**
     * 根据分类获取游戏
     * @param category 分类名称
     * @return 游戏元数据列表
     */
    fun getGamesByCategory(category: String): List<GameMetadata> {
        return gameMetadata.values.filter { it.categories.contains(category) }
    }
    
    /**
     * 搜索游戏
     * @param query 搜索关键词
     * @return 游戏元数据列表
     */
    fun searchGames(query: String): List<GameMetadata> {
        return gameMetadata.values.filter { 
            it.name.contains(query, ignoreCase = true) || 
            it.description.contains(query, ignoreCase = true) ||
            it.author.contains(query, ignoreCase = true)
        }
    }
    
    /**
     * 检查游戏是否支持当前设备
     * @param context 上下文
     * @param gameId 游戏ID
     * @return 是否支持
     */
    fun isGameSupported(context: Context, gameId: String): Boolean {
        val gamePlugin = getGamePlugin(gameId) ?: return false
        return gamePlugin.isGameAvailable()
    }
    
    /**
     * 获取游戏的屏幕方向配置
     * @param gameId 游戏ID
     * @return 屏幕方向，如果游戏不存在返回默认的PORTRAIT
     */
    fun getGameScreenOrientation(gameId: String): ScreenOrientation {
        val gamePlugin = getGamePlugin(gameId) ?: return ScreenOrientation.PORTRAIT
        val gameInfo = gamePlugin.javaClass.getAnnotation(GameInfo::class.java)
        return gameInfo?.screenOrientation ?: ScreenOrientation.PORTRAIT
    }
    
    /**
     * 清理所有游戏资源
     */
    fun cleanup() {
        gamePlugins.values.forEach { it.onGameUninstalled() }
        gamePlugins.clear()
        gameMetadata.clear()
    }
} 