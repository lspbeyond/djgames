package com.gamecollection.catgame

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import com.gamecollection.framework.base.BaseGameFragment

/**
 * 围住神经猫游戏Fragment
 * 管理UI界面和用户交互
 */
class CatGameFragment : BaseGameFragment() {
    
    private val catViewModel: CatGameViewModel by viewModels()
    
    // UI组件
    private lateinit var gameView: CatGameView
    private lateinit var tvMoves: TextView
    private lateinit var tvMinMoves: TextView
    
    // SharedPreferences for storing records
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "CatGamePrefs"
    private val MIN_MOVES_KEY_PREFIX = "min_moves_"

    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_cat_game, container, false)
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        super.setupGameView(view, savedInstanceState)
        
        initViews(view)
        initSharedPreferences()
        setupObservers()
        setupListeners()
        
        // 加载保存的记录
        loadRecords()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews(view: View) {
        gameView = view.findViewById(R.id.game_view)
        tvMoves = view.findViewById(R.id.tv_moves)
        tvMinMoves = view.findViewById(R.id.tv_min_moves)
        
        // 设置游戏视图
        gameView.setGameModel(catViewModel.getGameModel())
        gameView.setGameCallback(gameCallback)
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
        // 观察步数变化
        catViewModel.playerMoves.observe(viewLifecycleOwner, Observer { moves ->
            tvMoves.text = "步数: $moves"
        })
        
        // 观察最少步数变化
        catViewModel.minMoves.observe(viewLifecycleOwner, Observer { minMoves ->
            tvMinMoves.text = if (minMoves > 0) "最少: $minMoves" else "最少: -"
            saveRecord(CatGameModel.Difficulty.MEDIUM, minMoves)
        })
        
        // 观察游戏状态变化
        catViewModel.catGameState.observe(viewLifecycleOwner, Observer { state ->
            updateGameState(state)
            gameView.updateView()
        })
        

    }

    /**
     * 设置监听器
     */
    private fun setupListeners() {
        // 所有按钮已移除，暂时保留空方法
    }

    /**
     * 游戏回调
     */
    private val gameCallback = object : CatGameView.GameCallback {
        override fun onCellClicked(x: Int, y: Int) {
            catViewModel.placeBlock(x, y)
            gameView.updateView()
        }

        override fun onGameStateChanged(state: CatGameModel.GameState) {
            // 游戏状态变化已通过LiveData处理
        }
        
        override fun onStartGame() {
            catViewModel.startGame()
            gameView.updateView()
        }
        
        override fun onRestartGame() {
            catViewModel.restart()
            gameView.updateView()
        }
    }

    /**
     * 更新游戏状态UI
     */
    private fun updateGameState(state: CatGameModel.GameState) {
        when (state) {
            CatGameModel.GameState.PLAYER_WIN -> {
                val moves = catViewModel.getGameModel().getPlayerMoves()
                val minMoves = catViewModel.getGameModel().getMinMovesRecord()
                
                // 立即保存新的最小记录（使用固定中等难度）
                saveRecord(CatGameModel.Difficulty.MEDIUM, minMoves)
                
                Toast.makeText(
                    requireContext(), 
                    "恭喜！用 $moves 步围住了神经猫！", 
                    Toast.LENGTH_LONG
                ).show()
            }
            CatGameModel.GameState.CAT_WIN -> {
                Toast.makeText(
                    requireContext(), 
                    "神经猫逃脱了！再试一次吧", 
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> {
                // 其他状态不需要特殊处理
            }
        }
    }

    /**
     * 加载记录
     */
    private fun loadRecords() {
        val difficulty = CatGameModel.Difficulty.MEDIUM // 使用固定的中等难度
        val key = MIN_MOVES_KEY_PREFIX + difficulty.name
        val savedMinMoves = sharedPreferences.getInt(key, 0)
        catViewModel.setMinMovesRecord(savedMinMoves)
    }

    /**
     * 保存记录
     */
    private fun saveRecord(difficulty: CatGameModel.Difficulty, minMoves: Int) {
        if (minMoves > 0) {
            val key = MIN_MOVES_KEY_PREFIX + difficulty.name
            sharedPreferences.edit()
                .putInt(key, minMoves)
                .apply()
        }
    }

    override fun onResume() {
        super.onResume()
        // 游戏视图会自动处理恢复
    }

    override fun onPause() {
        super.onPause()
        // 游戏暂停功能已移除
    }
} 