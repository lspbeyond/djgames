package com.gamecollection.framework.game

/**
 * 游戏配置类
 * 用于配置游戏的各种参数和行为
 */
data class GameConfig(
    /** 是否保持屏幕常亮 */
    val keepScreenOn: Boolean = true,
    
    /** 是否隐藏状态栏 */
    val hideStatusBar: Boolean = false,
    
    /** 是否隐藏导航栏 */
    val hideNavigationBar: Boolean = false,
    
    /** 是否启用沉浸式模式 */
    val immersiveMode: Boolean = false,
    
    /** 屏幕方向 */
    val orientation: ScreenOrientation = ScreenOrientation.PORTRAIT,
    
    /** 是否允许后台运行 */
    val allowBackgroundExecution: Boolean = false,
    
    /** 是否启用音效 */
    val soundEnabled: Boolean = true,
    
    /** 是否启用震动 */
    val vibrationEnabled: Boolean = true,
    
    /** 游戏帧率（FPS） */
    val targetFps: Int = 60,
    
    /** 是否启用调试模式 */
    val debugMode: Boolean = false
)

/**
 * 屏幕方向枚举
 */
enum class ScreenOrientation {
    /** 竖屏 */
    PORTRAIT,
    /** 横屏 */
    LANDSCAPE,
    /** 自动旋转 */
    AUTO
} 