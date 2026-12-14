package com.gamecollection.flappybird

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import com.gamecollection.framework.base.BaseGameFragment

/**
 * Flappy Bird游戏Fragment
 * 管理UI界面和用户交互
 */
class FlappyBirdFragment : BaseGameFragment() {
    
    private val flappyViewModel: FlappyBirdViewModel by viewModels()
    
    // UI组件
    private lateinit var gameView: FlappyBirdView
    private lateinit var tvScore: TextView
    private lateinit var tvBestScore: TextView
    private lateinit var btnPause: Button
    private lateinit var btnRestart: Button
    private lateinit var btnSoundToggle: Button
    private lateinit var controlPanel: LinearLayout
    private lateinit var scorePanel: LinearLayout
    
    // 音效管理器
    private lateinit var soundManager: SoundManager
    
    // SharedPreferences for storing best score
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "FlappyBirdPrefs"
    private val BEST_SCORE_KEY = "best_score"
    private val SOUND_ENABLED_KEY = "sound_enabled"

    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_flappy_bird, container, false)
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        super.setupGameView(view, savedInstanceState)
        
        initViews(view)
        initSoundManager()
        initSharedPreferences()
        setupObservers()
        setupListeners()
        
        // 加载保存的设置
        loadSettings()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews(view: View) {
        gameView = view.findViewById(R.id.game_view)
        tvScore = view.findViewById(R.id.tv_score)
        tvBestScore = view.findViewById(R.id.tv_best_score)
        btnPause = view.findViewById(R.id.btn_pause)
        btnRestart = view.findViewById(R.id.btn_restart)
        btnSoundToggle = view.findViewById(R.id.btn_sound_toggle)
        controlPanel = view.findViewById(R.id.control_panel)
        scorePanel = view.findViewById(R.id.score_panel)
        
        // 设置游戏视图
        gameView.setGameModel(flappyViewModel.getGameModel())
        gameView.setGameCallback(gameCallback)
    }

    /**
     * 初始化音效管理器
     */
    private fun initSoundManager() {
        soundManager = SoundManager(requireContext())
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
        flappyViewModel.score.observe(viewLifecycleOwner, Observer { score ->
            tvScore.text = score.toString()
        })
        
        // 观察最高分变化
        flappyViewModel.bestScore.observe(viewLifecycleOwner, Observer { bestScore ->
            tvBestScore.text = bestScore.toString()
            saveBestScore(bestScore)
        })
        
        // 观察游戏状态变化
        flappyViewModel.flappyGameState.observe(viewLifecycleOwner, Observer { state ->
            updateGameState(state)
        })
    }

    /**
     * 设置监听器
     */
    private fun setupListeners() {
        // 暂停按钮
        btnPause.setOnClickListener {
            val currentState = flappyViewModel.getGameModel().getGameState()
            if (currentState == FlappyBirdModel.GameState.PLAYING) {
                flappyViewModel.pauseGame()
                btnPause.text = "继续"
            } else if (currentState == FlappyBirdModel.GameState.PAUSED) {
                flappyViewModel.resumeGame()
                btnPause.text = "暂停"
            }
        }
        
        // 重新开始按钮
        btnRestart.setOnClickListener {
            flappyViewModel.restart()
            btnPause.text = "暂停"
        }
        
        // 音效开关按钮
        btnSoundToggle.setOnClickListener {
            val enabled = !soundManager.isEnabled()
            soundManager.setEnabled(enabled)
            updateSoundToggleButton()
            saveSoundSetting(enabled)
        }
    }

    /**
     * 游戏回调
     */
    private val gameCallback = object : FlappyBirdView.GameCallback {
        override fun onScoreChanged(score: Int) {
            flappyViewModel.syncGameState()
        }

        override fun onGameStateChanged(state: FlappyBirdModel.GameState) {
            flappyViewModel.syncGameState()
        }

        override fun onPlaySound(soundType: SoundManager.SoundType) {
            soundManager.playSound(soundType)
        }
    }

    /**
     * 更新游戏状态UI
     */
    private fun updateGameState(state: FlappyBirdModel.GameState) {
        when (state) {
            FlappyBirdModel.GameState.READY -> {
                controlPanel.visibility = View.GONE
                scorePanel.visibility = View.GONE
                btnPause.text = "暂停"
            }
            FlappyBirdModel.GameState.PLAYING -> {
                controlPanel.visibility = View.VISIBLE
                scorePanel.visibility = View.VISIBLE
                btnPause.text = "暂停"
            }
            FlappyBirdModel.GameState.PAUSED -> {
                btnPause.text = "继续"
            }
            FlappyBirdModel.GameState.GAME_OVER -> {
                btnPause.text = "暂停"
            }
        }
    }

    /**
     * 更新音效开关按钮
     */
    private fun updateSoundToggleButton() {
        btnSoundToggle.text = if (soundManager.isEnabled()) "音效:开" else "音效:关"
    }

    /**
     * 加载设置
     */
    private fun loadSettings() {
        val savedBestScore = sharedPreferences.getInt(BEST_SCORE_KEY, 0)
        flappyViewModel.setBestScore(savedBestScore)
        
        val soundEnabled = sharedPreferences.getBoolean(SOUND_ENABLED_KEY, true)
        soundManager.setEnabled(soundEnabled)
        updateSoundToggleButton()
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
     * 保存音效设置
     */
    private fun saveSoundSetting(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(SOUND_ENABLED_KEY, enabled)
            .apply()
    }

    override fun onResume() {
        super.onResume()
        // 游戏视图会自动处理恢复
    }

    override fun onPause() {
        super.onPause()
        // 自动暂停游戏
        if (flappyViewModel.getGameModel().getGameState() == FlappyBirdModel.GameState.PLAYING) {
            flappyViewModel.pauseGame()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
    }
} 
