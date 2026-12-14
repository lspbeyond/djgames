package com.gamecollection.app.ui

import android.graphics.Outline
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.gamecollection.app.R
import com.gamecollection.app.data.database.GameEntity
import com.gamecollection.app.databinding.ItemGameGridBinding

/**
 * 游戏网格适配器
 */
class GameGridAdapter(
    private val onGameClick: (GameEntity) -> Unit
) : ListAdapter<GameEntity, GameGridAdapter.GameViewHolder>(GameDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GameViewHolder {
        val binding = ItemGameGridBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GameViewHolder(binding, onGameClick)
    }
    
    override fun onBindViewHolder(holder: GameViewHolder, position: Int) {
        val game = getItem(position)
        holder.bind(game)
    }
    
    class GameViewHolder(
        private val binding: ItemGameGridBinding,
        private val onGameClick: (GameEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        
        /**
         * 为ImageView应用圆角效果
         */
        private fun applyRoundedCorners(imageView: ImageView, radiusDp: Float) {
            val radiusPx = radiusDp * imageView.context.resources.displayMetrics.density
            imageView.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                }
            }
            imageView.clipToOutline = true
        }
        
        fun bind(game: GameEntity) {
            binding.apply {
                textViewGameName.text = game.name
                
                // 设置游戏图标
                if (game.iconRes != 0) {
                    imageViewGameIcon.setImageResource(game.iconRes)
                } else {
                    // 使用默认图标
                    imageViewGameIcon.setImageResource(R.drawable.ic_default_game)
                }
                
                // 为特定游戏的PNG图片应用圆角效果，其他游戏使用背景
                when (game.gameId) {
                    "flappy_bird", "game2048", "guandan" -> {
                        // 移除背景，直接对PNG图片应用圆角效果
                        imageViewGameIcon.background = null
                        applyRoundedCorners(imageViewGameIcon, 16f)
                    }
                    "cat_game" -> {
                        // 围住神经猫应用圆角效果，使用原有图标
                        imageViewGameIcon.background = null
                        applyRoundedCorners(imageViewGameIcon, 16f)
                    }
                    "mine_sweeper" -> {
                        // 扫雷游戏应用圆角效果，使用PNG图标
                        imageViewGameIcon.background = null
                        applyRoundedCorners(imageViewGameIcon, 16f)
                    }
                    else -> {
                        // 其他游戏使用圆角背景
                        imageViewGameIcon.background = ContextCompat.getDrawable(
                            root.context,
                            R.drawable.bg_game_icon
                        )
                    }
                }
                
                root.setOnClickListener {
                    onGameClick(game)
                }
            }
        }
    }
}

/**
 * 游戏数据差异比较器
 */
class GameDiffCallback : DiffUtil.ItemCallback<GameEntity>() {
    override fun areItemsTheSame(oldItem: GameEntity, newItem: GameEntity): Boolean {
        return oldItem.gameId == newItem.gameId
    }
    
    override fun areContentsTheSame(oldItem: GameEntity, newItem: GameEntity): Boolean {
        return oldItem == newItem
    }
} 