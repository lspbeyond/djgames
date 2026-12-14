package com.gamecollection.template

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.base.BaseGameViewModel
import com.gamecollection.template.databinding.FragmentTemplateGameBinding

/**
 * 模板游戏Fragment
 * 实现了MVC架构的游戏界面
 * 
 * MVC架构说明：
 * - Model: TemplateGameModel 负责游戏数据和业务逻辑
 * - View: TemplateGameView 负责游戏画面渲染
 * - Controller: TemplateGameFragment 负责用户交互和协调Model与View
 */
class TemplateGameFragment : BaseGameFragment() {
    
    private var _binding: FragmentTemplateGameBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var templateViewModel: TemplateGameViewModel
    private lateinit var gameView: TemplateGameView
    
    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return TemplateGameViewModel::class.java
    }
    
    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTemplateGameBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        super.setupGameView(view, savedInstanceState)
        
        templateViewModel = gameViewModel as TemplateGameViewModel
        gameView = binding.gameView
        
        setupUI()
        observeViewModel()
    }
    
    /**
     * 设置UI组件
     */
    private fun setupUI() {
        // 设置游戏视图
        gameView.setGameModel(templateViewModel.getGameModel())
        
        // 设置按钮点击事件
        binding.btnStart.setOnClickListener {
            templateViewModel.startGame()
        }
        
        binding.btnPause.setOnClickListener {
            templateViewModel.pauseGame()
        }
        
        binding.btnRestart.setOnClickListener {
            templateViewModel.restartGame()
        }
        
        // 设置游戏视图的触摸事件
        gameView.setOnGameInteractionListener(object : TemplateGameView.OnGameInteractionListener {
            override fun onGameTouch(x: Float, y: Float) {
                templateViewModel.handleTouch(x, y)
            }
            
            override fun onGameAction(action: String) {
                templateViewModel.handleAction(action)
            }
        })
    }
    
    /**
     * 观察ViewModel的数据变化
     */
    private fun observeViewModel() {
        // 观察游戏状态
        templateViewModel.gameState.observe(viewLifecycleOwner) { state ->
            updateUIForGameState(state)
        }
        
        // 观察分数变化
        templateViewModel.score.observe(viewLifecycleOwner) { score ->
            binding.tvScore.text = "分数: $score"
        }
        
        // 观察最高分
        templateViewModel.highScore.observe(viewLifecycleOwner) { highScore ->
            binding.tvHighScore.text = "最高分: $highScore"
        }
        
        // 观察游戏时间
        templateViewModel.gameTime.observe(viewLifecycleOwner) { time ->
            binding.tvTime.text = "时间: ${time}s"
        }
        
        // 观察错误消息
        templateViewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (message.isNotEmpty()) {
                // 显示错误消息
                showErrorMessage(message)
            }
        }
    }
    
    /**
     * 根据游戏状态更新UI
     */
    private fun updateUIForGameState(state: com.gamecollection.framework.base.GameState) {
        when (state) {
            com.gamecollection.framework.base.GameState.READY -> {
                binding.btnStart.isEnabled = true
                binding.btnPause.isEnabled = false
                binding.btnRestart.isEnabled = false
                binding.tvStatus.text = "准备开始"
            }
            com.gamecollection.framework.base.GameState.PLAYING -> {
                binding.btnStart.isEnabled = false
                binding.btnPause.isEnabled = true
                binding.btnRestart.isEnabled = true
                binding.tvStatus.text = "游戏中"
                gameView.startRendering()
            }
            com.gamecollection.framework.base.GameState.PAUSED -> {
                binding.btnStart.isEnabled = true
                binding.btnPause.isEnabled = false
                binding.btnRestart.isEnabled = true
                binding.tvStatus.text = "已暂停"
                gameView.pauseRendering()
            }
            com.gamecollection.framework.base.GameState.GAME_OVER -> {
                binding.btnStart.isEnabled = true
                binding.btnPause.isEnabled = false
                binding.btnRestart.isEnabled = true
                binding.tvStatus.text = "游戏结束"
                gameView.stopRendering()
            }
        }
    }
    
    /**
     * 显示错误消息
     */
    private fun showErrorMessage(message: String) {
        // 这里可以使用Toast、Snackbar或者自定义对话框
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }
    
    override fun initializeGame() {
        super.initializeGame()
        // 初始化游戏特定的设置
        templateViewModel.initializeGame()
    }
    
    override fun resumeGame() {
        super.resumeGame()
        gameView.resumeRendering()
    }
    
    override fun pauseGame() {
        super.pauseGame()
        gameView.pauseRendering()
    }
    
    override fun cleanupGame() {
        super.cleanupGame()
        gameView.cleanup()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 