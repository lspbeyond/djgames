package com.gamecollection.game2048

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.min

/**
 * 2048游戏视图
 * 负责绘制游戏界面和处理触摸事件
 */
class Game2048View @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // 游戏模型
    private var gameModel: Game2048Model? = null
    
    // 手势监听器
    private var onSwipeListener: ((Game2048Model.Direction) -> Unit)? = null
    
    // 绘制相关
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // 尺寸参数
    private var cellSize = 0f
    private var gridSpacing = 0f
    private var cornerRadius = 0f
    private var textSize = 0f
    
    // 颜色配置
    private val backgroundColor = Color.parseColor("#BBADA0")
    private val emptyCellColor = Color.parseColor("#CDC1B4")
    
    // 数字方块颜色映射
    private val tileColors = mapOf(
        2 to Color.parseColor("#EEE4DA"),
        4 to Color.parseColor("#EDE0C8"),
        8 to Color.parseColor("#F2B179"),
        16 to Color.parseColor("#F59563"),
        32 to Color.parseColor("#F67C5F"),
        64 to Color.parseColor("#F65E3B"),
        128 to Color.parseColor("#EDCF72"),
        256 to Color.parseColor("#EDCC61"),
        512 to Color.parseColor("#EDC850"),
        1024 to Color.parseColor("#EDC53F"),
        2048 to Color.parseColor("#EDC22E")
    )
    
    // 文字颜色映射
    private val textColors = mapOf(
        2 to Color.parseColor("#776E65"),
        4 to Color.parseColor("#776E65"),
        8 to Color.WHITE,
        16 to Color.WHITE,
        32 to Color.WHITE,
        64 to Color.WHITE,
        128 to Color.WHITE,
        256 to Color.WHITE,
        512 to Color.WHITE,
        1024 to Color.WHITE,
        2048 to Color.WHITE
    )
    
    // 手势检测 - 降低阈值使滑动更敏感
    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        private val SWIPE_THRESHOLD = 50 // 降低距离阈值
        private val SWIPE_VELOCITY_THRESHOLD = 50 // 降低速度阈值

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float
        ): Boolean {
            if (e1 == null) return false
            
            val diffY = e2.y - e1.y
            val diffX = e2.x - e1.x
            
            if (abs(diffX) > abs(diffY)) {
                if (abs(diffX) > SWIPE_THRESHOLD && abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffX > 0) {
                        onSwipeListener?.invoke(Game2048Model.Direction.RIGHT)
                    } else {
                        onSwipeListener?.invoke(Game2048Model.Direction.LEFT)
                    }
                    return true
                }
            } else {
                if (abs(diffY) > SWIPE_THRESHOLD && abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffY > 0) {
                        onSwipeListener?.invoke(Game2048Model.Direction.DOWN)
                    } else {
                        onSwipeListener?.invoke(Game2048Model.Direction.UP)
                    }
                    return true
                }
            }
            return false
        }

        // 添加onDown方法确保手势检测器能正常工作
        override fun onDown(e: MotionEvent): Boolean {
            return true
        }

        // 添加简单的滑动检测作为备用方案
        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            return true
        }
    })

    init {
        setupPaints()
        // 确保视图能接收触摸事件
        isClickable = true
        isFocusable = true
        isFocusableInTouchMode = true
    }

    /**
     * 设置画笔
     */
    private fun setupPaints() {
        gridPaint.apply {
            style = Paint.Style.FILL
            color = backgroundColor
        }
        
        tilePaint.apply {
            style = Paint.Style.FILL
        }
        
        textPaint.apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        
        backgroundPaint.apply {
            style = Paint.Style.FILL
            color = backgroundColor
        }
    }

    /**
     * 设置游戏模型
     */
    fun setGameModel(model: Game2048Model) {
        gameModel = model
        invalidate()
    }

    /**
     * 设置滑动监听器
     */
    fun setOnSwipeListener(listener: (Game2048Model.Direction) -> Unit) {
        onSwipeListener = listener
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        
        val size = min(w, h)
        gridSpacing = size * 0.02f
        cellSize = (size - gridSpacing * 5) / 4f
        cornerRadius = cellSize * 0.1f
        textSize = cellSize * 0.3f
        
        textPaint.textSize = textSize
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // 绘制背景
        canvas.drawColor(Color.parseColor("#FAF8EF"))
        
        val model = gameModel ?: return
        
        // 绘制网格背景
        drawGridBackground(canvas)
        
        // 绘制数字方块
        drawTiles(canvas, model.getGrid())
    }

    /**
     * 绘制网格背景
     */
    private fun drawGridBackground(canvas: Canvas) {
        val startX = gridSpacing
        val startY = gridSpacing
        
        // 绘制整个网格背景
        val gridRect = RectF(
            startX,
            startY,
            startX + cellSize * 4 + gridSpacing * 3,
            startY + cellSize * 4 + gridSpacing * 3
        )
        canvas.drawRoundRect(gridRect, cornerRadius, cornerRadius, gridPaint)
        
        // 绘制空单元格
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                val left = startX + col * (cellSize + gridSpacing)
                val top = startY + row * (cellSize + gridSpacing)
                val rect = RectF(left, top, left + cellSize, top + cellSize)
                
                tilePaint.color = emptyCellColor
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, tilePaint)
            }
        }
    }

    /**
     * 绘制数字方块
     */
    private fun drawTiles(canvas: Canvas, grid: Array<IntArray>) {
        val startX = gridSpacing
        val startY = gridSpacing
        
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                val value = grid[row][col]
                if (value != 0) {
                    val left = startX + col * (cellSize + gridSpacing)
                    val top = startY + row * (cellSize + gridSpacing)
                    val rect = RectF(left, top, left + cellSize, top + cellSize)
                    
                    // 绘制方块背景
                    tilePaint.color = getTileColor(value)
                    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, tilePaint)
                    
                    // 绘制数字
                    textPaint.color = getTextColor(value)
                    textPaint.textSize = getTextSize(value)
                    
                    val centerX = left + cellSize / 2
                    val centerY = top + cellSize / 2 - (textPaint.descent() + textPaint.ascent()) / 2
                    
                    canvas.drawText(value.toString(), centerX, centerY, textPaint)
                }
            }
        }
    }

    /**
     * 获取方块颜色
     */
    private fun getTileColor(value: Int): Int {
        return tileColors[value] ?: Color.parseColor("#3C3A32")
    }

    /**
     * 获取文字颜色
     */
    private fun getTextColor(value: Int): Int {
        return textColors[value] ?: Color.WHITE
    }

    /**
     * 根据数字大小调整文字尺寸
     */
    private fun getTextSize(value: Int): Float {
        return when {
            value < 100 -> textSize
            value < 1000 -> textSize * 0.8f
            value < 10000 -> textSize * 0.65f
            else -> textSize * 0.5f
        }
    }

    // 触摸事件的额外处理变量
    private var startX = 0f
    private var startY = 0f
    private var isMoving = false
    
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // 首先尝试使用手势检测器
        val gestureResult = gestureDetector.onTouchEvent(event)
        
        // 只有当手势检测器没有处理时，才使用简单的触摸检测作为备用方案
        if (!gestureResult) {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x
                    startY = event.y
                    isMoving = false
                    return true
                }
                
                            MotionEvent.ACTION_MOVE -> {
                if (!isMoving) {
                    val deltaX = event.x - startX
                    val deltaY = event.y - startY
                    // 滑动距离必须大于一个方块的大小才触发
                    val minDistance = if (cellSize > 0) cellSize else 50f
                    
                    if (abs(deltaX) > minDistance || abs(deltaY) > minDistance) {
                            isMoving = true
                            
                            if (abs(deltaX) > abs(deltaY)) {
                                // 水平滑动
                                if (deltaX > 0) {
                                    onSwipeListener?.invoke(Game2048Model.Direction.RIGHT)
                                } else {
                                    onSwipeListener?.invoke(Game2048Model.Direction.LEFT)
                                }
                            } else {
                                // 垂直滑动
                                if (deltaY > 0) {
                                    onSwipeListener?.invoke(Game2048Model.Direction.DOWN)
                                } else {
                                    onSwipeListener?.invoke(Game2048Model.Direction.UP)
                                }
                            }
                            return true
                        }
                    }
                    return true
                }
                
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isMoving = false
                    return true
                }
            }
        }
        
        return gestureResult || super.onTouchEvent(event)
    }
} 