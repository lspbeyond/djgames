package com.gamecollection.app.data.database

import androidx.room.*

/**
 * 游戏实体
 */
@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey
    val gameId: String,
    val name: String,
    val description: String,
    val version: String,
    val author: String,
    val iconRes: Int,
    val packageName: String? = null,
    val isBuiltIn: Boolean = true,
    val installTime: Long = System.currentTimeMillis(),
    val lastPlayTime: Long = 0L,
    val playCount: Int = 0,
    val totalPlayTime: Long = 0L,
    val highScore: Int = 0,
    val isFavorite: Boolean = false,
    val rating: Float = 0f,
    val fileSize: Long = 0L,
    val minApiLevel: Int = 24,
    val supportMultiplayer: Boolean = false
)

/**
 * 分类实体
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val categoryId: String,
    val name: String,
    val order: Int = 0,
    val iconRes: Int = 0,
    val isDefault: Boolean = false
)

/**
 * 游戏-分类关联表（多对多关系）
 */
@Entity(
    tableName = "game_category_cross_ref",
    primaryKeys = ["gameId", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["gameId"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["categoryId"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["gameId"])
    ]
)
data class GameCategoryCrossRef(
    val gameId: String,
    val categoryId: String
)

/**
 * 游戏和分类的关联数据
 */
data class GameWithCategories(
    @Embedded val game: GameEntity,
    @Relation(
        parentColumn = "gameId",
        entityColumn = "categoryId",
        associateBy = Junction(GameCategoryCrossRef::class)
    )
    val categories: List<CategoryEntity>
)

/**
 * 分类和游戏的关联数据
 */
data class CategoryWithGames(
    @Embedded val category: CategoryEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "gameId",
        associateBy = Junction(GameCategoryCrossRef::class)
    )
    val games: List<GameEntity>
) 