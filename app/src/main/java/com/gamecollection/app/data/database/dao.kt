package com.gamecollection.app.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * 游戏数据访问对象
 */
@Dao
interface GameDao {
    
    @Query("SELECT * FROM games ORDER BY name ASC")
    fun getAllGames(): Flow<List<GameEntity>>
    
    @Query("SELECT * FROM games WHERE gameId = :gameId")
    suspend fun getGameById(gameId: String): GameEntity?
    
    @Query("SELECT * FROM games WHERE isFavorite = 1 ORDER BY lastPlayTime DESC")
    fun getFavoriteGames(): Flow<List<GameEntity>>
    
    @Query("SELECT * FROM games ORDER BY playCount DESC LIMIT :limit")
    fun getPopularGames(limit: Int = 10): Flow<List<GameEntity>>
    
    @Query("SELECT * FROM games ORDER BY lastPlayTime DESC LIMIT :limit")
    fun getRecentGames(limit: Int = 10): Flow<List<GameEntity>>
    
    @Query("SELECT * FROM games WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    fun searchGames(query: String): Flow<List<GameEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGames(games: List<GameEntity>)
    
    @Update
    suspend fun updateGame(game: GameEntity)
    
    @Delete
    suspend fun deleteGame(game: GameEntity)
    
    @Query("UPDATE games SET playCount = playCount + 1, lastPlayTime = :playTime WHERE gameId = :gameId")
    suspend fun updatePlayStats(gameId: String, playTime: Long)
    
    @Query("UPDATE games SET highScore = :score WHERE gameId = :gameId AND highScore < :score")
    suspend fun updateHighScore(gameId: String, score: Int)
    
    @Query("UPDATE games SET isFavorite = :isFavorite WHERE gameId = :gameId")
    suspend fun updateFavoriteStatus(gameId: String, isFavorite: Boolean)
}

/**
 * 分类数据访问对象
 */
@Dao
interface CategoryDao {
    
    @Query("SELECT * FROM categories ORDER BY `order` ASC, name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>
    
    @Query("SELECT * FROM categories WHERE categoryId = :categoryId")
    suspend fun getCategoryById(categoryId: String): CategoryEntity?
    
    @Transaction
    @Query("SELECT * FROM categories ORDER BY `order` ASC, name ASC")
    fun getCategoriesWithGames(): Flow<List<CategoryWithGames>>
    
    @Transaction
    @Query("SELECT * FROM categories WHERE categoryId = :categoryId")
    suspend fun getCategoryWithGames(categoryId: String): CategoryWithGames?
    
    @Transaction
    @Query("SELECT * FROM games WHERE gameId = :gameId")
    suspend fun getGameWithCategories(gameId: String): GameWithCategories?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)
    
    @Update
    suspend fun updateCategory(category: CategoryEntity)
    
    @Delete
    suspend fun deleteCategory(category: CategoryEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameCategoryRef(crossRef: GameCategoryCrossRef)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameCategoryRefs(crossRefs: List<GameCategoryCrossRef>)
    
    @Delete
    suspend fun deleteGameCategoryRef(crossRef: GameCategoryCrossRef)
    
    @Query("DELETE FROM game_category_cross_ref WHERE gameId = :gameId")
    suspend fun deleteGameFromAllCategories(gameId: String)
    
    @Query("DELETE FROM game_category_cross_ref WHERE categoryId = :categoryId")
    suspend fun deleteAllGamesFromCategory(categoryId: String)
} 