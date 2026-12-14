package com.gamecollection.app.ui

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.gamecollection.app.databinding.ActivityGameContainerBinding
import com.gamecollection.framework.annotation.ScreenOrientation
import com.gamecollection.framework.manager.GameManager

/**
 * 游戏容器Activity
 * 用于运行具体的游戏，提供统一的游戏运行环境
 */
class GameContainerActivity : AppCompatActivity() {
    
    companion object {
        const val EXTRA_GAME_ID = "extra_game_id"
    }
    
    private lateinit var binding: ActivityGameContainerBinding
    private var gameId: String? = null
    private var gameFragment: Fragment? = null
    private var startTime: Long = 0L
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameContainerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // 获取游戏ID
        gameId = intent.getStringExtra(EXTRA_GAME_ID)
        
        if (gameId != null) {
            setupGame(gameId!!)
        } else {
            // 错误处理：没有提供游戏ID
            finish()
        }
    }
    
    /**
     * 设置游戏
     */
    private fun setupGame(gameId: String) {
        val gameManager = GameManager.getInstance()
        val gamePlugin = gameManager.getGamePlugin(gameId)
        val gameMetadata = gameManager.getGameMetadata(gameId)
        
        if (gamePlugin == null || gameMetadata == null) {
            // 游戏不存在或未注册
            showError("游戏未找到或未正确注册")
            return
        }
        
        // 检查游戏是否支持当前设备
        if (!gameManager.isGameSupported(this, gameId)) {
            showError("当前设备不支持此游戏")
            return
        }
        
        // 根据游戏配置设置屏幕方向
        setGameScreenOrientation(gameManager.getGameScreenOrientation(gameId))
        
        try {
            // 创建游戏Fragment
            gameFragment = gamePlugin.createGameFragment()
            
            // 设置工具栏
            setupToolbar(gameMetadata.name)
            
            // 加载游戏Fragment
            supportFragmentManager.beginTransaction()
                .replace(binding.fragmentContainer.id, gameFragment!!)
                .commit()
            
            // 记录开始时间
            startTime = System.currentTimeMillis()
            
            // 更新游戏统计
            gameMetadata.updatePlayStats(0)
            
        } catch (e: Exception) {
            e.printStackTrace()
            showError("游戏启动失败：${e.message}")
        }
    }
    
    /**
     * 设置工具栏
     */
    private fun setupToolbar(gameTitle: String) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = gameTitle
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
        
        binding.toolbar.setNavigationOnClickListener {
            handleBackPress()
        }
        
        // 设置返回按钮处理器
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackPress()
            }
        })
    }
    
    /**
     * 设置游戏屏幕方向
     */
    private fun setGameScreenOrientation(orientation: ScreenOrientation) {
        requestedOrientation = when (orientation) {
            ScreenOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            ScreenOrientation.SENSOR -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
    }
    
    /**
     * 显示错误消息
     */
    private fun showError(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
        finish()
    }
    
    private fun handleBackPress() {
        // 确认退出游戏
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("退出游戏")
            .setMessage("确定要退出当前游戏吗？")
            .setPositiveButton("确定") { _, _ ->
                finishGame()
                finish()
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    override fun onPause() {
        super.onPause()
        // 游戏进入后台时暂停
        // 注意：这里不直接操作游戏，而是让Fragment自己处理
    }
    
    override fun onResume() {
        super.onResume()
        // 游戏回到前台时恢复
        // 注意：这里不直接操作游戏，而是让Fragment自己处理
    }
    
    override fun onDestroy() {
        super.onDestroy()
        finishGame()
    }
    
    /**
     * 结束游戏
     */
    private fun finishGame() {
        val gameId = this.gameId ?: return
        val gameManager = GameManager.getInstance()
        val gamePlugin = gameManager.getGamePlugin(gameId)
        val gameMetadata = gameManager.getGameMetadata(gameId)
        
        // 计算游戏时长
        val playDuration = System.currentTimeMillis() - startTime
        
        // 更新游戏统计
        gameMetadata?.updatePlayStats(playDuration)
        
        // 清理游戏资源
        gamePlugin?.onGameUninstalled()
    }
} 