package com.gamecollection.framework.annotation

/**
 * 游戏信息注解
 * 用于标记游戏插件的元数据信息
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class GameInfo(
    /** 游戏名称 */
    val name: String,
    /** 游戏描述 */
    val description: String = "",
    /** 游戏版本 */
    val version: String = "1.0.0",
    /** 游戏作者 */
    val author: String = "",
    /** 游戏分类列表 */
    val categories: Array<String> = ["休闲"],
    /** 最小支持的SDK版本 */
    val minSdkVersion: Int = 24,
    /** 目标SDK版本 */
    val targetSdkVersion: Int = 34,
    /** 屏幕方向 */
    val screenOrientation: ScreenOrientation = ScreenOrientation.PORTRAIT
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
    SENSOR
} 