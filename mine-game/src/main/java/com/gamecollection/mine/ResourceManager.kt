package com.gamecollection.mine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect

/**
 * 游戏资源管理器
 */
class ResourceManager(private val context: Context) {
    // 游戏状态表情
    val smileBitmap by lazy { loadBitmap("smile") }
    val coolBitmap by lazy { loadBitmap("cool") }
    val cryBitmap by lazy { loadBitmap("cry") }
    
    // 游戏框架
    val frameBitmap by lazy { loadBitmap("frame") }
    
    // 数字精灵图
    val numberSprite by lazy { loadBitmap("number") }
    
    // 格子状态
    val coverBitmap by lazy { loadBitmap("cover") }
    val blankBitmap by lazy { loadBitmap("blank") }
    val flagBitmap by lazy { loadBitmap("flag") }
    val redBombBitmap by lazy { loadBitmap("red_bomb") }
    val blackBombBitmap by lazy { loadBitmap("black_bomb") }
    
    // 数字图片 1-8
    val numberBitmaps by lazy {
        Array(8) { index ->
            loadBitmap("cell_${index + 1}")
        }
    }

    /**
     * 从数字精灵图中获取单个数字的位图
     * number.png的数字顺序是1,2,3,4,5,6,7,8,9,0
     * @param number 0-9的数字
     * @return 对应数字的位图
     */
    fun getDigitBitmap(number: Int): Bitmap? {
        if (number !in 0..9) return null
        val sprite = numberSprite ?: return null
        
        val digitWidth = sprite.width / 10
        val digitHeight = sprite.height
        
        // 将数字映射到正确的索引位置
        // number.png顺序：1,2,3,4,5,6,7,8,9,0
        // 索引位置：      0,1,2,3,4,5,6,7,8,9
        val index = if (number == 0) 9 else number - 1
        
        val result = Bitmap.createBitmap(digitWidth, digitHeight, Bitmap.Config.ARGB_8888)
        val sourceRect = Rect(index * digitWidth, 0, (index + 1) * digitWidth, digitHeight)
        val destRect = Rect(0, 0, digitWidth, digitHeight)
        
        result.copyPixels(sprite, sourceRect, destRect)
        return result
    }

    private fun loadBitmap(name: String): Bitmap? {
        val resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        return if (resId != 0) BitmapFactory.decodeResource(context.resources, resId) else null
    }

    private fun Bitmap.copyPixels(source: Bitmap, sourceRect: Rect, destRect: Rect) {
        android.graphics.Canvas(this).drawBitmap(source, sourceRect, destRect, null)
    }
}
