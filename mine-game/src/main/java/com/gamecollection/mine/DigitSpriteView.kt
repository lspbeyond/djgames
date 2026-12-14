package com.gamecollection.mine

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * 数字显示视图
 * 用于显示游戏中的数字（如剩余地雷数、时间等）
 */
class DigitSpriteView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var resourceManager: ResourceManager? = null
    private var number: Int = 0
    private var digitCount: Int = 3  // 默认显示3位数字

    fun setResourceManager(manager: ResourceManager) {
        this.resourceManager = manager
        invalidate()
    }

    fun setNumber(value: Int) {
        this.number = value.coerceIn(0, 999)  // 限制在0-999之间
        invalidate()
    }

    fun setDigitCount(count: Int) {
        this.digitCount = count.coerceIn(1, 3)  // 限制在1-3之间
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val sprite = resourceManager?.numberSprite
        if (sprite == null) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }

        val digitWidth = sprite.width / 10
        val digitHeight = sprite.height
        val totalWidth = digitWidth * digitCount
        
        setMeasuredDimension(totalWidth, digitHeight)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val manager = resourceManager ?: return
        val sprite = manager.numberSprite ?: return
        
        val digitWidth = sprite.width / 10
        val digitHeight = sprite.height
        
        // 将数字转换为字符串，并用0填充到指定位数
        val numStr = number.toString().padStart(digitCount, '0')
        
        // 绘制每一位数字
        numStr.forEachIndexed { index, digit ->
            val num = digit.toString().toInt()
            manager.getDigitBitmap(num)?.let { digitBitmap ->
                val left = index * digitWidth.toFloat()
                val rect = RectF(left, 0f, left + digitWidth, digitHeight.toFloat())
                canvas.drawBitmap(digitBitmap, null, rect, null)
            }
        }
    }
}