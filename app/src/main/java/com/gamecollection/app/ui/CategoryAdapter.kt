package com.gamecollection.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.gamecollection.app.R
import com.gamecollection.app.data.database.CategoryEntity
import com.gamecollection.app.databinding.ItemCategoryBinding

/**
 * 分类列表适配器
 */
class CategoryAdapter(
    private val onCategoryClick: (CategoryEntity) -> Unit
) : ListAdapter<CategoryEntity, CategoryAdapter.CategoryViewHolder>(CategoryDiffCallback()) {
    
    private var selectedCategoryId: String = ""
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoryViewHolder(binding, onCategoryClick)
    }
    
    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = getItem(position)
        holder.bind(category, category.categoryId == selectedCategoryId)
    }
    
    /**
     * 更新选中的分类
     */
    fun updateSelectedCategory(categoryId: String) {
        val oldSelectedId = selectedCategoryId
        selectedCategoryId = categoryId
        
        // 刷新旧的和新的选中项
        currentList.forEachIndexed { index, category ->
            if (category.categoryId == oldSelectedId || category.categoryId == categoryId) {
                notifyItemChanged(index)
            }
        }
    }
    
    class CategoryViewHolder(
        private val binding: ItemCategoryBinding,
        private val onCategoryClick: (CategoryEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(category: CategoryEntity, isSelected: Boolean) {
            binding.apply {
                textViewCategoryName.text = category.name
                
                // 设置选中状态的背景色
                if (isSelected) {
                    root.setBackgroundColor(
                        ContextCompat.getColor(root.context, R.color.category_selected_background)
                    )
                    textViewCategoryName.setTextColor(
                        ContextCompat.getColor(root.context, R.color.category_selected_text)
                    )
                } else {
                    root.setBackgroundColor(
                        ContextCompat.getColor(root.context, R.color.category_normal_background)
                    )
                    textViewCategoryName.setTextColor(
                        ContextCompat.getColor(root.context, R.color.category_normal_text)
                    )
                }
                
                root.setOnClickListener {
                    onCategoryClick(category)
                }
            }
        }
    }
}

/**
 * 分类数据差异比较器
 */
class CategoryDiffCallback : DiffUtil.ItemCallback<CategoryEntity>() {
    override fun areItemsTheSame(oldItem: CategoryEntity, newItem: CategoryEntity): Boolean {
        return oldItem.categoryId == newItem.categoryId
    }
    
    override fun areContentsTheSame(oldItem: CategoryEntity, newItem: CategoryEntity): Boolean {
        return oldItem == newItem
    }
} 