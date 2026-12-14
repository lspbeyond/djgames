package com.gamecollection.framework.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.game.GameConfig

/**
 * 游戏Fragment基类
 * 提供游戏的基础功能和生命周期管理
 */
abstract class BaseGameFragment : Fragment() {
    
    protected lateinit var gameViewModel: BaseGameViewModel
    private var _gameConfig: GameConfig = GameConfig()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gameViewModel = ViewModelProvider(this)[getViewModelClass()]
        _gameConfig = getGameConfig()
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return createGameView(inflater, container, savedInstanceState)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupGameView(view, savedInstanceState)
        initializeGame()
    }
    
    override fun onResume() {
        super.onResume()
        resumeGame()
        applyGameConfig()
    }
    
    override fun onPause() {
        super.onPause()
        pauseGame()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cleanupGame()
    }
    
    /**
     * 创建游戏视图
     * 子类需要实现此方法来创建游戏的UI视图
     */
    protected abstract fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View
    
    /**
     * 设置游戏视图
     * 在视图创建后调用，可以在此处设置视图的初始状态
     */
    protected open fun setupGameView(view: View, savedInstanceState: Bundle?) {}
    
    /**
     * 初始化游戏
     * 在Fragment完全创建后调用
     */
    protected open fun initializeGame() {}
    
    /**
     * 恢复游戏
     * 在Fragment进入前台时调用
     */
    protected open fun resumeGame() {}
    
    /**
     * 暂停游戏
     * 在Fragment进入后台时调用
     */
    protected open fun pauseGame() {}
    
    /**
     * 清理游戏资源
     * 在Fragment销毁时调用
     */
    protected open fun cleanupGame() {}
    
    /**
     * 获取ViewModel类
     * 子类可以重写此方法返回自定义的ViewModel
     */
    protected open fun getViewModelClass(): Class<out BaseGameViewModel> {
        return BaseGameViewModel::class.java
    }
    
    /**
     * 获取游戏配置
     * 子类可以重写此方法返回自定义的游戏配置
     */
    protected open fun getGameConfig(): GameConfig {
        return GameConfig()
    }
    
    /**
     * 应用游戏配置
     * 根据游戏配置设置Activity的显示状态
     */
    private fun applyGameConfig() {
        activity?.window?.let { window ->
            // 保持屏幕常亮
            if (_gameConfig.keepScreenOn) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            
            // 处理沉浸式模式
            if (_gameConfig.immersiveMode) {
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
            }
        }
    }
} 