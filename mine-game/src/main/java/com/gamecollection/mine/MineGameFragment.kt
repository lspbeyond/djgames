package com.gamecollection.mine

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.mine.R

/**
 * 扫雷游戏Fragment
 * 集成所有UI组件并处理用户交互
 */
class MineGameFragment : BaseGameFragment() {
    
    private lateinit var viewModel: MineGameViewModel
    
    // UI组件
    private lateinit var digitMineCount: DigitSpriteView
    private lateinit var digitTimer: DigitSpriteView
    private lateinit var btnRestart: ImageButton
    private lateinit var mineGameView: MineGameView
    private lateinit var spinnerDifficulty: Spinner
    private lateinit var btnShovelMode: ImageButton
    private lateinit var btnFlagMode: ImageButton
    private lateinit var flagModeOverlay: View
    
    // 资源管理器
    private lateinit var resourceManager: ResourceManager
    
    // 避免初始化时触发Spinner监听器
    private var isSpinnerInitialized = false
    
    // 插旗模式状态
    private var isFlagMode = false
    
    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_mine_game, container, false)
    }
    
    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        super.setupGameView(view, savedInstanceState)
        
        // 初始化ViewModel
        viewModel = ViewModelProvider(this)[MineGameViewModel::class.java]
        
        // 初始化UI组件
        initViews(view)
        
        // 设置监听器
        setupListeners()
        
        // 观察ViewModel数据
        observeViewModel()
        
        // 初始化游戏视图
        setupGameViewInternal()
    }
    
    /**
     * 初始化UI组件
     */
    private fun initViews(view: View) {
        // 初始化资源管理器
        resourceManager = ResourceManager(requireContext())
        
        // 初始化数字显示组件
        digitMineCount = view.findViewById(R.id.digitMineCount)
        digitTimer = view.findViewById(R.id.digitTimer)
        digitMineCount.setResourceManager(resourceManager)
        digitTimer.setResourceManager(resourceManager)
        digitMineCount.setNumber(0)
        digitTimer.setNumber(0)
        
        // 初始化其他UI组件
        btnRestart = view.findViewById(R.id.btnRestart)
        mineGameView = view.findViewById(R.id.mineGameView)
        mineGameView.setResourceManager(resourceManager)
        spinnerDifficulty = view.findViewById(R.id.spinnerDifficulty)
        btnShovelMode = view.findViewById(R.id.btnShovelMode)
        btnFlagMode = view.findViewById(R.id.btnFlagMode)
        flagModeOverlay = view.findViewById(R.id.flagModeOverlay)
        
        // 设置初始状态：铲子按钮凹陷（选中），插旗按钮凸起（未选中）
        btnShovelMode.isSelected = true
        btnFlagMode.isSelected = false
        isFlagMode = false
        
        // 设置Spinner适配器
        setupDifficultySpinner()
    }
    
    /**
     * 设置难度选择下拉框
     */
    private fun setupDifficultySpinner() {
        val adapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.difficulty_levels,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerDifficulty.adapter = adapter
        
        // 设置默认选择为初级
        spinnerDifficulty.setSelection(0)
    }
    
    /**
     * 设置监听器
     */
    private fun setupListeners() {
        // 重新开始按钮
        btnRestart.setOnClickListener {
            viewModel.restartGame()
        }
        
        // 难度选择下拉框
        spinnerDifficulty.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // 避免初始化时触发
                if (!isSpinnerInitialized) {
                    isSpinnerInitialized = true
                    return
                }
                
                val difficulty = when (position) {
                    0 -> Difficulty.BEGINNER
                    1 -> Difficulty.INTERMEDIATE
                    2 -> Difficulty.EXPERT
                    else -> Difficulty.BEGINNER
                }
                viewModel.changeDifficulty(difficulty)
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {
                // 不需要处理
            }
        }
        
        // 铲子模式按钮
        btnShovelMode.setOnClickListener {
            setDigMode()
        }
        
        // 插旗模式按钮
        btnFlagMode.setOnClickListener {
            setFlagMode()
        }
        
        // 游戏视图点击监听
        mineGameView.setOnCellClickListener { row, col ->
            handleCellClick(row, col)
        }
        
        // 游戏视图双击监听
        mineGameView.setOnCellDoubleClickListener { row, col ->
            viewModel.onCellDoubleClick(row, col)
        }
        
        // 游戏视图空白区域点击监听
        mineGameView.setOnEmptyAreaClickListener {
            // 如果当前是插旗模式，退出插旗模式
            if (isFlagMode) {
                setDigMode()
            }
        }
    }
    
    /**
     * 观察ViewModel数据变化
     */
    private fun observeViewModel() {
        // 剩余地雷数
        viewModel.remainingMines.observe(viewLifecycleOwner) { count ->
            digitMineCount.setNumber(count.coerceAtLeast(0))
        }
        
        // 游戏时间
        viewModel.gameTime.observe(viewLifecycleOwner) { time ->
            digitTimer.setNumber(time.coerceIn(0, 999))
        }
        
        // 网格更新
        viewModel.gridUpdate.observe(viewLifecycleOwner) {
            mineGameView.setGameModel(viewModel.getGameModel())
        }
        
        // 游戏结果消息
        viewModel.gameMessage.observe(viewLifecycleOwner) { message ->
            if (message.isNotEmpty()) {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
        
        // 游戏状态
        viewModel.gameState.observe(viewLifecycleOwner) { state ->
            val drawable = when (state) {
                GameState.PLAYING -> resourceManager.smileBitmap
                GameState.WON -> resourceManager.coolBitmap
                GameState.LOST -> resourceManager.cryBitmap
                null -> resourceManager.smileBitmap // 默认状态
            }
            btnRestart.setImageBitmap(drawable)
        }
    }
    
    /**
     * 设置游戏视图内部逻辑
     */
    private fun setupGameViewInternal() {
        mineGameView.setGameModel(viewModel.getGameModel())
        
        // 设置当前难度下拉框状态
        updateDifficultySpinner(viewModel.getCurrentDifficulty())
    }
    
    /**
     * 处理游戏网格点击
     */
    private fun handleCellClick(row: Int, col: Int) {
        val cell = viewModel.getGameModel().getCell(row, col) ?: return
        
        if (isFlagMode) {
            // 插旗模式下的处理
            if (cell.state == CellState.HIDDEN) {
                // 未挖开的格子：切换旗子状态
                viewModel.toggleFlag(row, col)
            } else {
                // 已挖开的格子：退出插旗模式，进入挖雷模式
                setDigMode()
            }
        } else {
            // 挖雷模式：只处理未挖开的格子
            if (cell.state == CellState.HIDDEN || cell.state == CellState.FLAGGED) {
                viewModel.onCellClick(row, col)
            }
        }
    }
    
    /**
     * 设置为挖雷模式
     */
    private fun setDigMode() {
        if (!isFlagMode) return // 如果已经是挖雷模式，不需要切换
        
        isFlagMode = false
        btnShovelMode.isSelected = true
        btnFlagMode.isSelected = false
        updateOverlayVisibility()
    }
    
    /**
     * 设置为插旗模式
     */
    private fun setFlagMode() {
        if (isFlagMode) return // 如果已经是插旗模式，不需要切换
        
        isFlagMode = true
        btnShovelMode.isSelected = false
        btnFlagMode.isSelected = true
        updateOverlayVisibility()
    }
    
    /**
     * 更新蒙层显示状态
     */
    private fun updateOverlayVisibility() {
        flagModeOverlay.visibility = if (isFlagMode) View.VISIBLE else View.GONE
    }
    
    /**
     * 更新难度下拉框状态
     */
    private fun updateDifficultySpinner(currentDifficulty: Difficulty) {
        val position = when (currentDifficulty) {
            Difficulty.BEGINNER -> 0
            Difficulty.INTERMEDIATE -> 1
            Difficulty.EXPERT -> 2
        }
        // 临时设置标志防止触发监听器
        val wasInitialized = isSpinnerInitialized
        isSpinnerInitialized = false
        spinnerDifficulty.setSelection(position)
        isSpinnerInitialized = wasInitialized
    }
    
    /**
     * 格式化数字显示（三位数字，不足补零）
     */
    private fun formatNumber(number: Int): String {
        return String.format("%03d", number.coerceIn(0, 999))
    }
    
    companion object {
        private const val SMILE = "smile"
        private const val COOL = "cool"
        private const val CRY = "cry"
    }
}
