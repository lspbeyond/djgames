package com.gamecollection.app.data.database

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context

/**
 * 游戏数据库
 * 使用Room框架管理SQLite数据库
 */
@Database(
    entities = [
        GameEntity::class,
        CategoryEntity::class,
        GameCategoryCrossRef::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class GameDatabase : RoomDatabase() {
    
    abstract fun gameDao(): GameDao
    abstract fun categoryDao(): CategoryDao
    
    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null
        
        // 数据库迁移：从版本1到版本2
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 添加索引到game_category_cross_ref表
                db.execSQL("CREATE INDEX IF NOT EXISTS index_game_category_cross_ref_categoryId ON game_category_cross_ref (categoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_game_category_cross_ref_gameId ON game_category_cross_ref (gameId)")
            }
        }
        
        fun getDatabase(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "game_database"
                ).addMigrations(MIGRATION_1_2)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
} 