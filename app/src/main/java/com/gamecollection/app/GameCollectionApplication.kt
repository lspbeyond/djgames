package com.gamecollection.app

import android.app.Application
import com.gamecollection.app.data.repository.GameRepository
import com.gamecollection.framework.manager.GameManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 游戏集合应用的Application类
 * 负责应用的全局初始化
 */
class GameCollectionApplication : Application() {
    
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    override fun onCreate() {
        super.onCreate()
        
        // 初始化游戏管理器
        GameManager.getInstance().initialize(this)
        
        // 注册内置游戏
        registerBuiltInGames()
        
        // 初始化数据库
        initializeDatabase()
    }
    
    /**
     * 注册内置游戏
     */
    private fun registerBuiltInGames() {
        val gameManager = GameManager.getInstance()
        
        // 注册模板游戏
        try {
            val templateGamePlugin = com.gamecollection.template.TemplateGamePlugin()
            gameManager.registerGame(templateGamePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 注册跳一跳游戏
        try {
            val jumpGamePlugin = com.gamecollection.jump.JumpGamePlugin()
            gameManager.registerGame(jumpGamePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 注册2048游戏
        try {
            val game2048Plugin = com.gamecollection.game2048.Game2048Plugin()
            gameManager.registerGame(game2048Plugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 注册Flappy Bird游戏
        try {
            val flappyBirdPlugin = com.gamecollection.flappybird.FlappyBirdPlugin()
            gameManager.registerGame(flappyBirdPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 注册围住神经猫游戏
        try {
            val catGamePlugin = com.gamecollection.catgame.CatGamePlugin()
            gameManager.registerGame(catGamePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 注册掼蛋游戏
        try {
            val flingEggsGamePlugin = com.gamecollection.flingeggs.FlingEggsGamePlugin()
            gameManager.registerGame(flingEggsGamePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 注册扫雷游戏
        try {
            val mineGamePlugin = com.gamecollection.mine.MineGamePlugin()
            gameManager.registerGame(mineGamePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册等距视错觉解谜游戏
        try {
            val illusionValleyPlugin = com.gamecollection.illusionvalley.IllusionValleyPlugin()
            gameManager.registerGame(illusionValleyPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册双角色等距视错觉解谜游戏
        try {
            val duoIllusionPlugin = com.gamecollection.duoillusion.DuoIllusionPlugin()
            gameManager.registerGame(duoIllusionPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册数独游戏
        try {
            val sudokuPlugin = com.gamecollection.sudoku.SudokuPlugin()
            gameManager.registerGame(sudokuPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册机械点触解谜游戏
        try {
            val clockworkCityPlugin = com.gamecollection.clockworkcity.ClockworkCityPlugin()
            gameManager.registerGame(clockworkCityPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册连线消除游戏
        try {
            val linkMatchPlugin = com.gamecollection.linkmatch.LinkMatchPlugin()
            gameManager.registerGame(linkMatchPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册塔防游戏
        try {
            val gardenGuardPlugin = com.gamecollection.gardenguard.GardenGuardPlugin()
            gameManager.registerGame(gardenGuardPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册单屏关卡冒险游戏
        try {
            val eggAdventurePlugin = com.gamecollection.eggadventure.EggAdventurePlugin()
            gameManager.registerGame(eggAdventurePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册滑沙跑酷游戏
        try {
            val sandOdysseyPlugin = com.gamecollection.sandodyssey.SandOdysseyPlugin()
            gameManager.registerGame(sandOdysseyPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册物理攀爬游戏
        try {
            val peakClimbPlugin = com.gamecollection.peakclimb.PeakClimbPlugin()
            gameManager.registerGame(peakClimbPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册节奏滚动闯关游戏
        try {
            val rollingLanePlugin = com.gamecollection.rollinglane.RollingLanePlugin()
            gameManager.registerGame(rollingLanePlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册农场经营游戏
        try {
            val farmTownPlugin = com.gamecollection.farmtown.FarmTownPlugin()
            gameManager.registerGame(farmTownPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册隐藏物品找猫游戏
        try {
            val hiddenCatsPlugin = com.gamecollection.hiddencats.HiddenCatsPlugin()
            gameManager.registerGame(hiddenCatsPlugin)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册天天爱消除
        try {
            gameManager.registerGame(com.gamecollection.matchthree.MatchThreePlugin())
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 注册天天酷跑
        try {
            gameManager.registerGame(com.gamecollection.runner.RunnerPlugin())
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // 这里可以注册其他内置游戏
        // gameManager.registerGame(Snake2DGamePlugin())
    }
    
    /**
     * 初始化数据库
     */
    private fun initializeDatabase() {
        applicationScope.launch {
            try {
                val repository = GameRepository(this@GameCollectionApplication)
                repository.initializeData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    override fun onTerminate() {
        super.onTerminate()
        // 清理游戏管理器资源
        GameManager.getInstance().cleanup()
    }
} 
