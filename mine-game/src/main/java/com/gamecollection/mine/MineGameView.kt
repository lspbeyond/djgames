package com.gamecollection.mine

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import android.graphics.BitmapFactory

/**
 * 扫雷游戏自定义视图
 * 负责绘制游戏网格和处理用户交互
 */
class MineGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // 绘制相关
    private var cellSize = 30f.dpToPx() // 格子大小，动态计算
    private val borderWidth = 2f.dpToPx() // 边框宽度
    private val maxCellSize = 40f.dpToPx() // 最大格子大小
    private val minCellSize = 15f.dpToPx() // 最小格子大小
    
    // 画笔
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // 资源管理器
    private var resourceManager: ResourceManager? = null
    
    fun setResourceManager(manager: ResourceManager) {
        this.resourceManager = manager
        invalidate()
    }
    
    // 游戏数据
    private var gameModel: MineGameModel? = null
    private var onCellClickListener: ((row: Int, col: Int) -> Unit)? = null
    private var onCellDoubleClickListener: ((row: Int, col: Int) -> Unit)? = null
    private var onEmptyAreaClickListener: (() -> Unit)? = null
    
    // 双击检测相关
    private var lastClickTime = 0L
    private var lastClickRow = -1
    private var lastClickCol = -1
    private val doubleClickTimeThreshold = 300L // 300ms内的连续点击算作双击
    
    // 数字颜色（按照经典扫雷配色）
    private val numberColors = arrayOf(
        Color.BLUE,      // 1 - 蓝色
        Color.GREEN,     // 2 - 绿色  
        Color.RED,       // 3 - 红色
        Color.parseColor("#000080"), // 4 - 深蓝色
        Color.parseColor("#800000"), // 5 - 棕色
        Color.CYAN,      // 6 - 青色
        Color.BLACK,     // 7 - 黑色
        Color.GRAY       // 8 - 灰色
    )
    
    init {
        setupPaints()
    }
    
    /**
     * 初始化画笔
     */
    private fun setupPaints() {
        // 边框画笔
        borderPaint.apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = borderWidth
        }
        
        // 文字画笔
        textPaint.apply {
            textSize = cellSize * 0.6f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        
        // 背景画笔
        backgroundPaint.apply {
            style = Paint.Style.FILL
        }
    }
    
    /**
     * 设置游戏模型
     */
    fun setGameModel(model: MineGameModel) {
        this.gameModel = model
        calculateCellSize()
        requestLayout()
        invalidate()
    }
    
    /**
     * 根据屏幕大小和游戏网格大小计算格子大小
     */
    private fun calculateCellSize() {
        val model = gameModel ?: return
        
        // 获取可用的屏幕尺寸
        val displayMetrics = context.resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val screenHeight = displayMetrics.heightPixels
        
        // 预留一些边距（考虑frame边框、工具栏、信息栏等）
        val availableWidth = screenWidth - 40f.dpToPx()
        val availableHeight = screenHeight - 300f.dpToPx()
        
        // 根据网格大小计算合适的格子大小
        val cellSizeByWidth = (availableWidth - borderWidth * (model.width + 1)) / model.width
        val cellSizeByHeight = (availableHeight - borderWidth * (model.height + 1)) / model.height
        
        // 选择较小的尺寸以确保完整显示
        cellSize = minOf(cellSizeByWidth, cellSizeByHeight)
        
        // 限制在最小和最大值之间
        cellSize = cellSize.coerceIn(minCellSize, maxCellSize)
        
        // 更新文字大小
        textPaint.textSize = cellSize * 0.6f
    }
    
    /**
     * 设置格子点击监听器
     */
    fun setOnCellClickListener(listener: (row: Int, col: Int) -> Unit) {
        this.onCellClickListener = listener
    }
    
    /**
     * 设置格子双击监听器
     */
    fun setOnCellDoubleClickListener(listener: (row: Int, col: Int) -> Unit) {
        this.onCellDoubleClickListener = listener
    }
    
    /**
     * 设置空白区域点击监听器
     */
    fun setOnEmptyAreaClickListener(listener: () -> Unit) {
        this.onEmptyAreaClickListener = listener
    }
    
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val model = gameModel
        if (model == null) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        
        val gameHeight = (model.height * cellSize + borderWidth * (model.height + 1)).toInt()
        
        // 获取父容器的宽度
        val parentWidth = MeasureSpec.getSize(widthMeasureSpec)
        
        // 使用父容器宽度，但游戏内容居中显示
        setMeasuredDimension(parentWidth, gameHeight)
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val model = gameModel ?: return
        
        // 绘制背景
        canvas.drawColor(Color.parseColor("#C0C0C0"))
        
        // 计算游戏网格的实际宽度和居中偏移
        val gameWidth = model.width * cellSize + borderWidth * (model.width + 1)
        val offsetX = (width - gameWidth) / 2f
        
        // 保存画布状态并平移
        canvas.save()
        canvas.translate(offsetX, 0f)
        
        // 绘制网格
        for (row in 0 until model.height) {
            for (col in 0 until model.width) {
                drawCell(canvas, row, col, model.getCell(row, col))
            }
        }
        
        // 绘制边框
        drawBorders(canvas, model.width, model.height)
        
        // 恢复画布状态
        canvas.restore()
    }
    
    /**
     * 绘制单个格子
     */
    private fun drawCell(canvas: Canvas, row: Int, col: Int, cell: Cell?) {
        if (cell == null) return
        
        val left = col * cellSize + borderWidth * (col + 1)
        val top = row * cellSize + borderWidth * (row + 1)
        val right = left + cellSize
        val bottom = top + cellSize
        
        // 目标绘制区域
        val rect = RectF(left, top, right, bottom)
        
        val manager = resourceManager ?: return
        
        // 背景：优先绘制未翻开覆盖图
        when (cell.state) {
            CellState.HIDDEN -> {
                manager.coverBitmap?.let { drawBitmapFit(canvas, it, rect) }
            }
            CellState.FLAGGED -> {
                manager.coverBitmap?.let { drawBitmapFit(canvas, it, rect) }
                manager.flagBitmap?.let { drawBitmapFit(canvas, it, rect) }
            }
            CellState.REVEALED -> {
                if (cell.isMine) {
                    val bombBmp = if (cell.exploded) manager.redBombBitmap else manager.blackBombBitmap
                    bombBmp?.let { drawBitmapFit(canvas, it, rect) }
                } else {
                    if (cell.adjacentMines == 0) {
                        manager.blankBitmap?.let { drawBitmapFit(canvas, it, rect) }
                    } else {
                        manager.numberBitmaps.getOrNull(cell.adjacentMines - 1)?.let {
                            drawBitmapFit(canvas, it, rect)
                        }
                    }
                }
            }
        }
        
        // 绘制格子边框（3D效果）
        draw3DBorder(canvas, left, top, right, bottom, cell.state == CellState.REVEALED)
        
        // 绘制格子内容
        // 其他内容已在上方通过位图绘制
    }
    
    /**
     * 绘制3D边框效果
     */
    private fun draw3DBorder(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, pressed: Boolean) {
        val borderPaint = Paint()
        borderPaint.strokeWidth = 2f
        
        if (pressed) {
            // 按下效果：深色在上方和左侧
            borderPaint.color = Color.parseColor("#808080")
            canvas.drawLine(left, top, right, top, borderPaint) // 上边
            canvas.drawLine(left, top, left, bottom, borderPaint) // 左边
            
            borderPaint.color = Color.parseColor("#E0E0E0")
            canvas.drawLine(right, top, right, bottom, borderPaint) // 右边
            canvas.drawLine(left, bottom, right, bottom, borderPaint) // 下边
        } else {
            // 正常效果：浅色在上方和左侧
            borderPaint.color = Color.parseColor("#E0E0E0")
            canvas.drawLine(left, top, right, top, borderPaint) // 上边
            canvas.drawLine(left, top, left, bottom, borderPaint) // 左边
            
            borderPaint.color = Color.parseColor("#808080")
            canvas.drawLine(right, top, right, bottom, borderPaint) // 右边
            canvas.drawLine(left, bottom, right, bottom, borderPaint) // 下边
        }
    }
    
    /**
     * 绘制网格边框
     */
    private fun drawBorders(canvas: Canvas, width: Int, height: Int) {
        // 垂直线
        for (i in 0..width) {
            val x = i * cellSize + borderWidth * (i + 1) - borderWidth / 2
            canvas.drawLine(x, 0f, x, height * cellSize + borderWidth * (height + 1), borderPaint)
        }
        
        // 水平线
        for (i in 0..height) {
            val y = i * cellSize + borderWidth * (i + 1) - borderWidth / 2
            canvas.drawLine(0f, y, width * cellSize + borderWidth * (width + 1), y, borderPaint)
        }
    }
    
    private fun drawBitmapFit(canvas: Canvas, bitmap: Bitmap, rectF: RectF) {
        val src = Rect(0, 0, bitmap.width, bitmap.height)
        val dst = RectF(rectF)
        canvas.drawBitmap(bitmap, src, dst, null)
    }
    
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val model = gameModel ?: return false
            
            // 计算居中偏移
            val gameWidth = model.width * cellSize + borderWidth * (model.width + 1)
            val offsetX = (width - gameWidth) / 2f
            
            // 调整触摸坐标
            val adjustedX = event.x - offsetX
            val col = ((adjustedX - borderWidth) / (cellSize + borderWidth)).toInt()
            val row = ((event.y - borderWidth) / (cellSize + borderWidth)).toInt()
            
            if (row in 0 until model.height && col in 0 until model.width) {
                val currentTime = System.currentTimeMillis()
                
                // 检查是否为双击
                if (row == lastClickRow && col == lastClickCol && 
                    currentTime - lastClickTime <= doubleClickTimeThreshold) {
                    
                    // 双击事件
                    val cell = model.getCell(row, col)
                    if (cell?.state == CellState.REVEALED && !cell.isMine && cell.adjacentMines > 0) {
                        onCellDoubleClickListener?.invoke(row, col)
                    }
                } else {
                    // 单击事件
                    onCellClickListener?.invoke(row, col)
                }
                
                // 记录本次点击
                lastClickTime = currentTime
                lastClickRow = row
                lastClickCol = col
                
                return true
            } else {
                // 点击了游戏区域但不在格子上
                onEmptyAreaClickListener?.invoke()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
    
    /**
     * 扩展函数：dp转px
     */
    private fun Float.dpToPx(): Float {
        return this * context.resources.displayMetrics.density
    }
}
