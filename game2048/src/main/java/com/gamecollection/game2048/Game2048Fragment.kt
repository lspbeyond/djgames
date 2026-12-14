package com.gamecollection.game2048

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import com.gamecollection.framework.base.BaseGameFragment

/**
 * 2048游戏Fragment
 * 管理UI界面和用户交互
 */
class Game2048Fragment : BaseGameFragment() {
    
    private val game2048ViewModel: Game2048ViewModel by viewModels()
    
    // UI组件
    private lateinit var gameView: Game2048View
    private lateinit var tvScore: TextView
    private lateinit var tvBestScore: TextView
    private lateinit var tvGameStatus: TextView
    private lateinit var btnRestart: Button
    private lateinit var btnContinue: Button
    
    // SharedPreferences for storing best score
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "Game2048Prefs"
    private val BEST_SCORE_KEY = "best_score"

    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_game2048, container, false)
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        super.setupGameView(view, savedInstanceState)
        
        initViews(view)
        initSharedPreferences()
        setupObservers()
        setupListeners()
        
        // 加载保存的最高分
        loadBestScore()
        
        // 确保游戏开始
        game2048ViewModel.startNewGame()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews(view: View) {
        gameView = view.findViewById(R.id.game_view)
        tvScore = view.findViewById(R.id.tv_score)
        tvBestScore = view.findViewById(R.id.tv_best_score)
        tvGameStatus = view.findViewById(R.id.tv_game_status)
        btnRestart = view.findViewById(R.id.btn_restart)
        btnContinue = view.findViewById(R.id.btn_continue)
        
        // 设置游戏视图
        gameView.setGameModel(game2048ViewModel.getGameModel())
    }

    /**
     * 初始化SharedPreferences
     */
    private fun initSharedPreferences() {
        sharedPreferences = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * 设置观察者
     */
    private fun setupObservers() {
        // 观察分数变化
        game2048ViewModel.score.observe(viewLifecycleOwner, Observer { score ->
            tvScore.text = score.toString()
        })
        
        // 观察最高分变化
        game2048ViewModel.bestScore.observe(viewLifecycleOwner, Observer { bestScore ->
            tvBestScore.text = bestScore.toString()
            saveBestScore(bestScore)
        })
        
        // 观察游戏状态变化
        game2048ViewModel.game2048State.observe(viewLifecycleOwner, Observer { state ->
            updateGameStatus(state)
        })
        
        // 观察网格数据变化
        game2048ViewModel.gridData.observe(viewLifecycleOwner, Observer { gridData ->
            gameView.invalidate() // 重新绘制游戏视图
        })
    }

    /**
     * 设置监听器
     */
    private fun setupListeners() {
        // 游戏视图滑动监听
        gameView.setOnSwipeListener { direction ->
            game2048ViewModel.move(direction)
        }
        
        // 重新开始按钮
        btnRestart.setOnClickListener {
            game2048ViewModel.restart()
        }
        
        // 继续游戏按钮
        btnContinue.setOnClickListener {
            game2048ViewModel.continueGame()
        }
    }

    /**
     * 更新游戏状态显示
     */
    private fun updateGameStatus(state: Game2048Model.GameState) {
        when (state) {
            Game2048Model.GameState.READY -> {
                tvGameStatus.text = "滑动屏幕开始游戏"
                tvGameStatus.visibility = View.VISIBLE
                btnContinue.visibility = View.GONE
            }
            Game2048Model.GameState.PLAYING -> {
                tvGameStatus.text = "滑动屏幕移动方块"
                tvGameStatus.visibility = View.VISIBLE
                btnContinue.visibility = View.GONE
            }
            Game2048Model.GameState.WON -> {
                tvGameStatus.text = "恭喜！你达到了2048！"
                tvGameStatus.visibility = View.VISIBLE
                btnContinue.visibility = View.VISIBLE
            }
            Game2048Model.GameState.LOST -> {
                tvGameStatus.text = "游戏结束！没有可移动的方块了"
                tvGameStatus.visibility = View.VISIBLE
                btnContinue.visibility = View.GONE
                showGameOverDialog()
            }
            Game2048Model.GameState.GAME_OVER -> {
                tvGameStatus.text = "游戏结束"
                tvGameStatus.visibility = View.VISIBLE
                btnContinue.visibility = View.GONE
            }
        }
    }

    /**
     * 加载保存的最高分
     */
    private fun loadBestScore() {
        val savedBestScore = sharedPreferences.getInt(BEST_SCORE_KEY, 0)
        game2048ViewModel.setBestScore(savedBestScore)
    }

    /**
     * 保存最高分
     */
    private fun saveBestScore(bestScore: Int) {
        sharedPreferences.edit()
            .putInt(BEST_SCORE_KEY, bestScore)
            .apply()
    }

    /**
     * 显示游戏结束弹窗
     */
    private fun showGameOverDialog() {
        val currentScore = game2048ViewModel.score.value ?: 0
        val bestScore = game2048ViewModel.bestScore.value ?: 0
        
        val message = if (currentScore >= bestScore) {
            "恭喜！创造了新纪录！\n\n当前分数：$currentScore\n最高分：$bestScore\n\n无法再滑动，游戏结束。"
        } else {
            "游戏结束！\n\n当前分数：$currentScore\n最高分：$bestScore\n\n无法再滑动，游戏结束。"
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("游戏结束")
            .setMessage(message)
            .setPositiveButton("重新开始") { _, _ ->
                game2048ViewModel.restart()
            }
            .setNegativeButton("返回") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }

    override fun onResume() {
        super.onResume()
        // 重新绘制游戏视图
        gameView.invalidate()
    }
} 