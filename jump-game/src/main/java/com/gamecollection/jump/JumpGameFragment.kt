package com.gamecollection.jump

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.gamecollection.framework.base.BaseGameFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 跳一跳游戏Fragment
 * 处理触控输入和UI交互
 */
class JumpGameFragment : BaseGameFragment() {
    
    private lateinit var viewModel: JumpGameViewModel
    private lateinit var gameView: JumpGameView
    
    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // 创建游戏视图
        gameView = JumpGameView(requireContext())
        
        // 设置触摸监听器
        setupTouchListener()
        
        return gameView
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // 初始化ViewModel
        viewModel = ViewModelProvider(this)[JumpGameViewModel::class.java]
        
        // 设置游戏模型
        gameView.setGameModel(viewModel.getGameModel())
        
        // 观察游戏状态
        observeGameState()
        
        // 初始化游戏
        viewModel.initializeGame()
        
        // 启动渲染循环
        startRenderLoop()
    }
    
    /**
     * 设置触摸监听器
     */
    private fun setupTouchListener() {
        gameView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    viewModel.handleTouchDown(event.x, event.y)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    viewModel.handleTouchUp(event.x, event.y)
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    viewModel.handleTouchCancel()
                    true
                }
                else -> false
            }
        }
    }
    
    /**
     * 观察游戏状态
     */
    private fun observeGameState() {
        // 观察分数变化
        viewModel.score.observe(viewLifecycleOwner) { score ->
            // 分数变化在gameView中直接显示
        }
        
        // 观察游戏状态变化
        viewModel.jumpGameState.observe(viewLifecycleOwner) { state ->
            // 游戏状态变化在gameView中直接显示
        }
        
        // 观察跳跃力度变化
        viewModel.jumpPower.observe(viewLifecycleOwner) { power ->
            // 跳跃力度变化在gameView中直接显示
        }
        
        // 观察错误消息
        viewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (message.isNotEmpty()) {
                // 可以在这里显示错误提示
            }
        }
    }
    
    /**
     * 启动渲染循环
     */
    private fun startRenderLoop() {
        lifecycleScope.launch {
            while (true) {
                // 刷新视图
                gameView.invalidate()
                
                // 控制渲染帧率（约60FPS）
                delay(16)
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        // 启动游戏
        viewModel.startGame()
    }
    
    override fun onPause() {
        super.onPause()
        // 暂停游戏
        viewModel.pauseGame()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        // 结束游戏
        viewModel.endGame()
    }
    
    /**
     * 获取游戏统计信息
     */
    fun getGameStats(): Map<String, Any> {
        return viewModel.getGameStats()
    }
    
    /**
     * 重新开始游戏
     */
    fun restartGame() {
        viewModel.restartGame()
    }
    
    /**
     * 暂停游戏
     */
    override fun pauseGame() {
        viewModel.pauseGame()
    }
    
    /**
     * 恢复游戏
     */
    override fun resumeGame() {
        viewModel.resumeGame()
    }
} 