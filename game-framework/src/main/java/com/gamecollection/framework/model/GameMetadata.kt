package com.gamecollection.framework.model

/**
 * 游戏元数据模型
 * 用于存储游戏的基本信息
 */
data class GameMetadata(
    /** 游戏唯一标识符 */
    val id: String,
    
    /** 游戏名称 */
    val name: String,
    
    /** 游戏描述 */
    val description: String = "",
    
    /** 游戏版本 */
    val version: String = "1.0.0",
    
    /** 游戏作者 */
    val author: String = "",
    
    /** 游戏图标资源ID */
    val iconResId: Int = 0,
    
    /** 游戏截图资源ID列表 */
    val screenshotResIds: List<Int> = emptyList(),
    
    /** 游戏分类列表 */
    val categories: List<String> = listOf("休闲"),
    
    /** 最小玩家数 */
    val minPlayers: Int = 1,
    
    /** 最大玩家数 */
    val maxPlayers: Int = 1,
    
    /** 游戏难度 */
    val difficulty: Difficulty = Difficulty.EASY,
    
    /** 预估游玩时长 */
    val estimatedPlayTime: PlayTime = PlayTime.SHORT,
    
    /** 游戏包名 */
    val packageName: String = "",
    
    /** Fragment类名 */
    val fragmentClassName: String = "",
    
    /** 最小支持的API版本 */
    val minApiLevel: Int = 24,
    
    /** 游戏安装时间 */
    val installTime: Long = System.currentTimeMillis(),
    
    /** 游戏最后启动时间 */
    var lastPlayTime: Long = 0L,
    
    /** 游戏启动次数 */
    var playCount: Int = 0,
    
    /** 游戏总游玩时长（毫秒） */
    var totalPlayTime: Long = 0L,
    
    /** 最高分数 */
    var highScore: Int = 0,
    
    /** 是否收藏 */
    var isFavorite: Boolean = false,
    
    /** 游戏评分（1-5星） */
    var rating: Float = 0f,
    
    /** 游戏文件大小（字节） */
    val fileSize: Long = 0L,
    
    /** 是否为内置游戏 */
    val isBuiltIn: Boolean = true
) {
    /**
     * 格式化游戏大小
     */
    fun getFormattedSize(): String {
        return when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> "${fileSize / 1024} KB"
            fileSize < 1024 * 1024 * 1024 -> "${fileSize / (1024 * 1024)} MB"
            else -> "${fileSize / (1024 * 1024 * 1024)} GB"
        }
    }
    
    /**
     * 格式化游玩时长
     */
    fun getFormattedPlayTime(): String {
        val totalSeconds = totalPlayTime / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        
        return when {
            hours > 0 -> "${hours}小时${minutes}分钟"
            minutes > 0 -> "${minutes}分钟"
            else -> "少于1分钟"
        }
    }
    
    /**
     * 更新游戏统计信息
     */
    fun updatePlayStats(playDuration: Long) {
        lastPlayTime = System.currentTimeMillis()
        playCount++
        totalPlayTime += playDuration
    }
    
    /**
     * 游戏难度枚举
     */
    enum class Difficulty {
        EASY,    // 简单
        MEDIUM,  // 中等
        HARD     // 困难
    }
    
    /**
     * 游戏时长枚举
     */
    enum class PlayTime {
        SHORT,   // 短（< 10分钟）
        MEDIUM,  // 中（10-30分钟）
        LONG     // 长（> 30分钟）
    }
} 