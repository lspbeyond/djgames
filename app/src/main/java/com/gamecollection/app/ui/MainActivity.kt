package com.gamecollection.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.gamecollection.app.databinding.ActivityMainBinding

/**
 * 主Activity
 * 显示游戏大厅界面，包含左侧分类列表和右侧游戏网格
 */
class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var gameGridAdapter: GameGridAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViewModel()
        setupRecyclerViews()
        setupObservers()
        setupUI()
        
        // 初始化数据
        viewModel.initializeData()
    }
    
    /**
     * 设置ViewModel
     */
    private fun setupViewModel() {
        val factory = MainViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]
    }
    
    /**
     * 设置RecyclerViews
     */
    private fun setupRecyclerViews() {
        // 设置分类列表
        categoryAdapter = CategoryAdapter { category ->
            viewModel.selectCategory(category.categoryId)
        }
        
        binding.recyclerViewCategories.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = categoryAdapter
        }
        
        // 设置游戏网格
        gameGridAdapter = GameGridAdapter { game ->
            // 启动游戏
            val intent = Intent(this, GameContainerActivity::class.java).apply {
                putExtra(GameContainerActivity.EXTRA_GAME_ID, game.gameId)
            }
            startActivity(intent)
        }
        
        binding.recyclerViewGames.apply {
            layoutManager = GridLayoutManager(this@MainActivity, 3)
            adapter = gameGridAdapter
        }
    }
    
    /**
     * 设置观察者
     */
    private fun setupObservers() {
        // 观察分类列表
        viewModel.categories.observe(this) { categories ->
            categoryAdapter.submitList(categories)
        }
        
        // 观察当前选中的分类
        viewModel.selectedCategoryId.observe(this) { selectedId ->
            categoryAdapter.updateSelectedCategory(selectedId)
        }
        
        // 观察当前分类下的游戏列表
        viewModel.currentGames.observe(this) { games ->
            gameGridAdapter.submitList(games)
            
            // 更新空状态显示
            updateEmptyState(games.isEmpty())
        }
        
        // 观察加载状态
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) {
                android.view.View.VISIBLE
            } else {
                android.view.View.GONE
            }
        }
        
        // 观察错误消息
        viewModel.errorMessage.observe(this) { errorMessage ->
            if (errorMessage.isNotEmpty()) {
                android.widget.Toast.makeText(this, errorMessage, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    
    /**
     * 设置UI
     */
    private fun setupUI() {
        // 设置工具栏
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "大简离线小游戏集合"
    }
    
    /**
     * 更新空状态显示
     */
    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            binding.layoutEmpty.visibility = android.view.View.VISIBLE
            binding.recyclerViewGames.visibility = android.view.View.GONE
        } else {
            binding.layoutEmpty.visibility = android.view.View.GONE
            binding.recyclerViewGames.visibility = android.view.View.VISIBLE
        }
    }
    
    override fun onResume() {
        super.onResume()
        // 刷新游戏统计信息
        viewModel.refreshGameStats()
    }
} 