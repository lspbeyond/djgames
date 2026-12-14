package com.gamecollection.app.data.repository

import android.content.Context
import com.gamecollection.app.data.database.*
import com.gamecollection.framework.manager.GameManager
import com.gamecollection.framework.model.GameMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 游戏数据仓库
 * 统一管理游戏和分类数据
 */
class GameRepository(context: Context) {
    
    private val database = GameDatabase.getDatabase(context)
    private val gameDao = database.gameDao()
    private val categoryDao = database.categoryDao()
    private val gameManager = GameManager.getInstance()
    
    // 分类相关方法
    fun getAllCategories(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    
    fun getCategoriesWithGames(): Flow<List<CategoryWithGames>> = categoryDao.getCategoriesWithGames()
    
    suspend fun getCategoryWithGames(categoryId: String): CategoryWithGames? = 
        categoryDao.getCategoryWithGames(categoryId)
    
    // 游戏相关方法
    fun getAllGames(): Flow<List<GameEntity>> = gameDao.getAllGames()
    
    fun getGamesByCategory(categoryId: String): Flow<List<GameEntity>> {
        return categoryDao.getCategoriesWithGames().map { categoriesWithGames ->
            categoriesWithGames.find { it.category.categoryId == categoryId }?.games ?: emptyList()
        }
    }
    
    fun getFavoriteGames(): Flow<List<GameEntity>> = gameDao.getFavoriteGames()
    
    fun getPopularGames(limit: Int = 10): Flow<List<GameEntity>> = gameDao.getPopularGames(limit)
    
    fun getRecentGames(limit: Int = 10): Flow<List<GameEntity>> = gameDao.getRecentGames(limit)
    
    fun searchGames(query: String): Flow<List<GameEntity>> = gameDao.searchGames(query)
    
    suspend fun getGameById(gameId: String): GameEntity? = gameDao.getGameById(gameId)
    
    // 数据更新方法
    suspend fun updatePlayStats(gameId: String, playTime: Long) {
        gameDao.updatePlayStats(gameId, playTime)
    }
    
    suspend fun updateHighScore(gameId: String, score: Int) {
        gameDao.updateHighScore(gameId, score)
    }
    
    suspend fun updateFavoriteStatus(gameId: String, isFavorite: Boolean) {
        gameDao.updateFavoriteStatus(gameId, isFavorite)
    }
    
    // 初始化数据
    suspend fun initializeData() {
        // 检查是否已经初始化
        val categories = categoryDao.getAllCategories().first()
        if (categories.isEmpty()) {
            initializeDefaultCategories()
        }
        
        // 同步游戏管理器中的游戏数据
        syncGamesFromManager()
    }
    
    /**
     * 初始化默认分类
     */
    private suspend fun initializeDefaultCategories() {
        val defaultCategories = listOf(
            CategoryEntity(
                categoryId = "hot",
                name = "热门",
                order = 0,
                isDefault = true
            ),
            CategoryEntity(
                categoryId = "casual",
                name = "休闲",
                order = 1
            ),
            CategoryEntity(
                categoryId = "puzzle",
                name = "益智",
                order = 2
            ),
            CategoryEntity(
                categoryId = "card",
                name = "棋牌",
                order = 3
            ),
            CategoryEntity(
                categoryId = "adventure",
                name = "闯关",
                order = 4
            ),
            CategoryEntity(
                categoryId = "action",
                name = "动作",
                order = 5
            ),
            CategoryEntity(
                categoryId = "sports",
                name = "体育",
                order = 6
            ),
            CategoryEntity(
                categoryId = "shooting",
                name = "射击",
                order = 7
            ),
            CategoryEntity(
                categoryId = "adventure_rpg",
                name = "冒险",
                order = 8
            ),
            CategoryEntity(
                categoryId = "strategy",
                name = "策略",
                order = 9
            ),
            CategoryEntity(
                categoryId = "girls",
                name = "女生",
                order = 10
            ),
            CategoryEntity(
                categoryId = "children",
                name = "儿童",
                order = 11
            )
        )
        
        categoryDao.insertCategories(defaultCategories)
    }
    
    /**
     * 从游戏管理器同步游戏数据
     */
    private suspend fun syncGamesFromManager() {
        val gameMetadataList = gameManager.getAllGames()
        val gameEntities = gameMetadataList.map { metadata ->
            convertMetadataToEntity(metadata)
        }
        
        if (gameEntities.isNotEmpty()) {
            gameDao.insertGames(gameEntities)
            
            // 为每个游戏分配默认分类
            assignDefaultCategories(gameEntities)
        }
    }
    
    /**
     * 将GameMetadata转换为GameEntity
     */
    private fun convertMetadataToEntity(metadata: GameMetadata): GameEntity {
        return GameEntity(
            gameId = metadata.id,
            name = metadata.name,
            description = metadata.description,
            version = metadata.version,
            author = metadata.author,
            iconRes = metadata.iconResId,
            packageName = metadata.packageName,
            isBuiltIn = metadata.isBuiltIn,
            installTime = metadata.installTime,
            lastPlayTime = metadata.lastPlayTime,
            playCount = metadata.playCount,
            totalPlayTime = metadata.totalPlayTime,
            highScore = metadata.highScore,
            isFavorite = metadata.isFavorite,
            rating = metadata.rating,
            fileSize = metadata.fileSize,
            minApiLevel = metadata.minApiLevel,
            supportMultiplayer = metadata.maxPlayers > 1
        )
    }
    
    /**
     * 为游戏分配默认分类
     */
    private suspend fun assignDefaultCategories(games: List<GameEntity>) {
        val crossRefs = mutableListOf<GameCategoryCrossRef>()
        
        games.forEach { game ->
            // 所有游戏都加入"热门"分类
            crossRefs.add(GameCategoryCrossRef(game.gameId, "hot"))
            
            // 根据游戏类别分配到相应分类
            val categoryId = when (game.name) {
                "模板游戏" -> "casual"
                "2048" -> "puzzle"
                "Flappy Bird" -> "casual"
                "围住神经猫" -> "casual"
                "扫雷" -> "casual"
                "贪吃蛇" -> "casual"
                "掼蛋" -> "card"
                "等距幻境" -> "puzzle"
                "双影幻境" -> "puzzle"
                "数独" -> "puzzle"
                "机械谜城" -> "puzzle"
                "连连看达人" -> "puzzle"
                "萝卜守卫战" -> "strategy"
                "茶蛋奇遇" -> "adventure_rpg"
                "沙丘远行" -> "action"
                "壶中登峰" -> "action"
                "滚动天路" -> "action"
                "星田小镇" -> "adventure_rpg"
                "寻猫图鉴" -> "puzzle"
                else -> getCategoryByGameName(game.name, game.description)
            }
            
            if (categoryId != "hot") {
                crossRefs.add(GameCategoryCrossRef(game.gameId, categoryId))
            }
        }
        
        categoryDao.insertGameCategoryRefs(crossRefs)
    }
    
    /**
     * 根据游戏名称和描述推断分类
     */
    private fun getCategoryByGameName(name: String, description: String): String {
        val text = (name + description).lowercase()
        
        return when {
            text.contains("益智") || text.contains("puzzle") || text.contains("数字") -> "puzzle"
            text.contains("卡牌") || text.contains("棋牌") || text.contains("麻将") -> "card"
            text.contains("动作") || text.contains("格斗") -> "action"
            text.contains("射击") || text.contains("射击") -> "shooting"
            text.contains("体育") || text.contains("足球") || text.contains("篮球") -> "sports"
            text.contains("策略") || text.contains("战略") -> "strategy"
            text.contains("冒险") || text.contains("RPG") -> "adventure_rpg"
            text.contains("女生") || text.contains("换装") || text.contains("化妆") -> "girls"
            text.contains("儿童") || text.contains("幼儿") || text.contains("宝宝") -> "children"
            else -> "casual"
        }
    }
    
    /**
     * 添加游戏到分类
     */
    suspend fun addGameToCategory(gameId: String, categoryId: String) {
        categoryDao.insertGameCategoryRef(GameCategoryCrossRef(gameId, categoryId))
    }
    
    /**
     * 从分类中移除游戏
     */
    suspend fun removeGameFromCategory(gameId: String, categoryId: String) {
        categoryDao.deleteGameCategoryRef(GameCategoryCrossRef(gameId, categoryId))
    }
} 
