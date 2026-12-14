package com.gamecollection.app.ui

import android.app.Application
import androidx.lifecycle.*
import com.gamecollection.app.data.database.CategoryEntity
import com.gamecollection.app.data.database.GameEntity
import com.gamecollection.app.data.repository.GameRepository
import kotlinx.coroutines.launch

/**
 * 主界面ViewModel
 * 管理分类和游戏数据
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = GameRepository(application)
    
    // 所有分类
    val categories: LiveData<List<CategoryEntity>> = repository.getAllCategories().asLiveData()
    
    // 当前选中的分类ID
    private val _selectedCategoryId = MutableLiveData<String>()
    val selectedCategoryId: LiveData<String> = _selectedCategoryId
    
    // 当前分类下的游戏列表
    val currentGames: LiveData<List<GameEntity>> = selectedCategoryId.switchMap { categoryId ->
        if (categoryId.isNotEmpty()) {
            repository.getGamesByCategory(categoryId).asLiveData()
        } else {
            repository.getAllGames().asLiveData()
        }
    }
    
    // 加载状态
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    // 错误消息
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    init {
        // 默认选择第一个分类（热门）
        _selectedCategoryId.value = "hot"
    }
    
    /**
     * 初始化数据
     */
    fun initializeData() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.initializeData()
            } catch (e: Exception) {
                _errorMessage.value = "初始化数据失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 选择分类
     */
    fun selectCategory(categoryId: String) {
        _selectedCategoryId.value = categoryId
    }
    
    /**
     * 刷新游戏统计信息
     */
    fun refreshGameStats() {
        // 这里可以添加刷新统计信息的逻辑
        viewModelScope.launch {
            try {
                // 可以在这里更新游戏的统计信息
            } catch (e: Exception) {
                _errorMessage.value = "刷新统计信息失败: ${e.message}"
            }
        }
    }
    
    /**
     * 更新游戏收藏状态
     */
    fun toggleFavorite(gameId: String, isFavorite: Boolean) {
        viewModelScope.launch {
            try {
                repository.updateFavoriteStatus(gameId, isFavorite)
            } catch (e: Exception) {
                _errorMessage.value = "更新收藏状态失败: ${e.message}"
            }
        }
    }
    
    /**
     * 更新游戏统计
     */
    fun updateGameStats(gameId: String, playTime: Long) {
        viewModelScope.launch {
            try {
                repository.updatePlayStats(gameId, playTime)
            } catch (e: Exception) {
                _errorMessage.value = "更新游戏统计失败: ${e.message}"
            }
        }
    }
    
    /**
     * 清除错误消息
     */
    fun clearError() {
        _errorMessage.value = ""
    }
}

/**
 * MainViewModel的工厂类
 */
class MainViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 