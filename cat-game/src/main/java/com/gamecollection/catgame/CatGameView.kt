package com.gamecollection.catgame

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.*

/**
 * 围住神经猫游戏视图
 * 负责六边形网格的渲染和用户交互
 */
class CatGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // 游戏模型
    private var gameModel: CatGameModel? = null
    
    // 游戏回调
    private var gameCallback: GameCallback? = null
    
    // 绘制相关
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // 六边形计算参数
    private var hexRadius = 30f
    private var hexWidth = 0f
    private var hexHeight = 0f
    private var offsetX = 0f
    private var offsetY = 0f
    
    // 动画相关
    private var catAnimationOffset = 0f
    private var animationTime = 0L
    private var currentFrame = 0
    private var lastFrameTime = 0L
    private val frameInterval = 100L // 每帧间隔100毫秒
    
    // 按钮相关
    private var startButtonRect = RectF()
    private var replayButtonRect = RectF()
    
    // 神经猫动画位图
    private var catDanceBitmap: Bitmap? = null
    private var catCatchedBitmap: Bitmap? = null
    
    // 颜色定义
    private val emptyColor = Color.parseColor("#D3D3D3") // 淡灰色 - 无障碍节点
    private val emptyBorderColor = Color.parseColor("#A9A9A9") // 深灰色边框
    private val blockedColor = Color.parseColor("#FF835D") // 新的障碍格子颜色
    private val blockedBorderColor = Color.parseColor("#E0634A") // 深一点的边框颜色
    private val hintColor = Color.parseColor("#FFF3E0") // 提示颜色保持不变
    private val hintBorderColor = Color.parseColor("#FF9800") // 提示边框保持不变
    private val catColor = Color.parseColor("#FFA726")
    private val backgroundGradientStart = Color.parseColor("#E8F5E8")
    private val backgroundGradientEnd = Color.parseColor("#C8E6C9")

    interface GameCallback {
        fun onCellClicked(x: Int, y: Int)
        fun onGameStateChanged(state: CatGameModel.GameState)
        fun onStartGame()
        fun onRestartGame()
    }

    init {
        setupPaint()
        calculateHexParameters()
        loadCatBitmaps()
    }

    private fun setupPaint() {
        paint.apply {
            style = Paint.Style.FILL
        }
        
        textPaint.apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    /**
     * 计算六边形网格参数
     */
    private fun calculateHexParameters() {
        hexWidth = hexRadius * 2
        hexHeight = hexRadius * sqrt(3f)
    }
    
    /**
     * 加载神经猫动画位图
     */
    private fun loadCatBitmaps() {
        try {
            catDanceBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.cat_dance)
            catCatchedBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.cat_catched)
        } catch (e: Exception) {
            catDanceBitmap = null
            catCatchedBitmap = null
        }
    }

    fun setGameModel(model: CatGameModel) {
        gameModel = model
        calculateGridLayout()
        invalidate()
    }

    fun setGameCallback(callback: GameCallback) {
        gameCallback = callback
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateGridLayout()
    }

    /**
     * 计算网格布局
     */
    private fun calculateGridLayout() {
        val model = gameModel ?: return
        val boardSize = model.getBoardSize()
        
        // 使用屏幕宽度的95%作为棋盘宽度
        val targetBoardWidth = width * 0.95f
        val availableHeight = height - paddingTop - paddingBottom - 200
        
        // 对于圆形网格，我们需要确保圆形之间有足够的间距
        // 圆形间距应该是直径的1.1倍以避免重叠
        val spacing = 2.2f // 圆形直径的1.1倍作为间距
        
        // 根据目标宽度计算hexRadius
        val hexRadiusFromWidth = targetBoardWidth / (boardSize * spacing + spacing * 0.5f)
        val hexRadiusFromHeight = availableHeight / (boardSize * spacing * 0.866f + 2f)
        
        hexRadius = max(15f, min(hexRadiusFromWidth, hexRadiusFromHeight))
        calculateHexParameters()
        
        // 计算六边形网格偏移量以居中显示
        // 考虑奇数行的偏移，网格宽度需要额外的0.5个间距
        val gridWidth = (boardSize - 1) * hexRadius * spacing + hexRadius * 2 + hexRadius * spacing * 0.5f
        val gridHeight = (boardSize - 1) * hexRadius * spacing * 0.866f + hexRadius * 2
        
        offsetX = (width - gridWidth) / 2f
        // 调整游戏网格位置，避开顶部信息区域
        offsetY = (height - gridHeight) / 2f + 50f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        drawBackground(canvas)
        drawGrid(canvas)
        drawCat(canvas)
        drawGameInfo(canvas)
    }

    /**
     * 绘制背景
     */
    private fun drawBackground(canvas: Canvas) {
        // 绘制背景图片
        val backgroundDrawable = ContextCompat.getDrawable(context, R.drawable.bg_image)
        backgroundDrawable?.let { drawable ->
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
        }
    }
    


    /**
     * 绘制圆形网格
     */
    private fun drawGrid(canvas: Canvas) {
        val model = gameModel ?: return
        val board = model.getBoard()
        val boardSize = model.getBoardSize()
        val hintPositions = model.getHintPositions()
        
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                // 使用统一的位置计算方法
                val (centerX, centerY) = getCellCenter(row, col)
                
                when {
                    hintPositions.contains(Pair(row, col)) -> {
                        drawCircle(canvas, centerX, centerY, hintColor, hintBorderColor)
                        drawHintIcon(canvas, centerX, centerY)
                    }
                    board[row][col] == CatGameModel.CellState.BLOCKED -> {
                        drawCircle(canvas, centerX, centerY, blockedColor, blockedBorderColor)
                    }
                    board[row][col] == CatGameModel.CellState.EMPTY -> {
                        drawCircle(canvas, centerX, centerY, emptyColor, emptyBorderColor)
                    }
                    board[row][col] == CatGameModel.CellState.CAT -> {
                        drawCircle(canvas, centerX, centerY, emptyColor, emptyBorderColor)
                        // 猫在单独的方法中绘制
                    }
                }
            }
        }
    }

    /**
     * 绘制圆形
     */
    private fun drawCircle(canvas: Canvas, centerX: Float, centerY: Float, fillColor: Int, borderColor: Int) {
        // 绘制填充
        paint.color = fillColor
        paint.style = Paint.Style.FILL
        canvas.drawCircle(centerX, centerY, hexRadius, paint)
        
        // 绘制边框
        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawCircle(centerX, centerY, hexRadius, paint)
    }



    /**
     * 绘制提示图标
     */
    private fun drawHintIcon(canvas: Canvas, centerX: Float, centerY: Float) {
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        
        val size = hexRadius * 0.2f
        
        // 绘制感叹号主体
        canvas.drawRect(
            centerX - size * 0.3f, centerY - size,
            centerX + size * 0.3f, centerY + size * 0.2f,
            paint
        )
        
        // 绘制感叹号点
        canvas.drawCircle(centerX, centerY + size * 0.7f, size * 0.3f, paint)
    }

    /**
     * 计算格子的中心位置
     */
    private fun getCellCenter(row: Int, col: Int): Pair<Float, Float> {
        val spacing = hexRadius * 2.2f
        // 六边形网格布局：奇数行向右偏移半个间距（蜂窝状布局）
        val hexOffsetX = if (row % 2 == 1) spacing * 0.5f else 0f
        val centerX = offsetX + col * spacing + hexRadius + hexOffsetX
        val centerY = offsetY + row * spacing * 0.866f + hexRadius // 0.866 = sin(60°)
        return Pair(centerX, centerY)
    }

    /**
     * 绘制神经猫
     */
    private fun drawCat(canvas: Canvas) {
        val model = gameModel ?: return
        val catPosition = model.getCatPosition()
        
        // 使用与网格完全相同的位置计算
        val (centerX, centerY) = getCellCenter(catPosition.first, catPosition.second)
        
        // 添加动画效果
        updateCatAnimation()
        val animatedY = centerY + catAnimationOffset
        
        // 调整Y坐标，让神经猫的双脚对准圆形网格中心
        val catSize = hexRadius * 4.5f // 与drawCatSprite中的size保持一致
        val feetOffset = 12f // 增加向下偏移量，让神经猫进一步下移
        val adjustedY = animatedY - catSize / 2 + feetOffset // 向上移动半个精灵高度，再向下调整让双脚对准网格中心
        
        drawCatSprite(canvas, centerX, adjustedY)
    }

    /**
     * 获取当前动画的帧数
     */
    private fun getCurrentFrameCount(): Int {
        val model = gameModel ?: return 16
        return when (model.getGameState()) {
            CatGameModel.GameState.PLAYER_WIN -> 15 // cat_catched.png有15帧
            else -> 16 // cat_dance.png有16帧
        }
    }

    /**
     * 更新猫的动画
     */
    private fun updateCatAnimation() {
        val model = gameModel ?: return
        val gameState = model.getGameState()
        
        // 在游戏准备、进行中、被围住时播放动画
        val shouldAnimate = when (gameState) {
            CatGameModel.GameState.READY -> true
            CatGameModel.GameState.PLAYING -> true
            CatGameModel.GameState.PLAYER_WIN -> true // 被围住时播放cat_catched动画
            CatGameModel.GameState.CAT_WIN -> false
            else -> true // 默认播放动画
        }
        
        if (!shouldAnimate) {
            return
        }
        
        val currentTime = System.currentTimeMillis()
        
        // 初始化时间
        if (lastFrameTime == 0L) {
            lastFrameTime = currentTime
        }
        
        // 检查是否需要切换到下一帧
        if (currentTime - lastFrameTime >= frameInterval) {
            val frameCount = getCurrentFrameCount()
            currentFrame = (currentFrame + 1) % frameCount
            lastFrameTime = currentTime
        }
        
        // 保持原有的上下浮动效果
        if (animationTime == 0L) animationTime = currentTime
        val elapsed = (currentTime - animationTime) / 1000f
        catAnimationOffset = sin(elapsed * 4f) * 3f // 上下浮动动画
        
        invalidate() // 继续动画
    }

    /**
     * 绘制猫精灵
     */
    private fun drawCatSprite(canvas: Canvas, centerX: Float, centerY: Float) {
        val model = gameModel ?: return
        val gameState = model.getGameState()
        
        // 根据游戏状态选择对应的位图
        val bitmap = when (gameState) {
            CatGameModel.GameState.PLAYER_WIN -> catCatchedBitmap // 被围住时使用cat_catched
            else -> catDanceBitmap // 其他状态使用cat_dance
        }
        
        if (bitmap != null && !bitmap.isRecycled) {
            // 使用预加载的位图
            val intrinsicWidth = bitmap.width
            val intrinsicHeight = bitmap.height
            
            // 根据位图类型设置帧布局
            val framesPerRow = 4
            val framesPerCol = 4
            val frameWidth = intrinsicWidth / framesPerRow
            val frameHeight = intrinsicHeight / framesPerCol
            
            // 计算当前帧在网格中的位置
            val frameRow = currentFrame / framesPerRow
            val frameCol = currentFrame % framesPerRow
            
            // 计算源矩形（从原图中截取的区域）
            val srcLeft = frameCol * frameWidth
            val srcTop = frameRow * frameHeight
            val srcRight = srcLeft + frameWidth
            val srcBottom = srcTop + frameHeight
            val srcRect = Rect(srcLeft, srcTop, srcRight, srcBottom)
            
            // 计算目标矩形（在canvas上绘制的区域）- 放大3倍
            val size = (hexRadius * 4.5f).toInt() // 原来是1.5f，现在改为4.5f (1.5 * 3)
            val destRect = Rect(
                (centerX - size / 2).toInt(),
                (centerY - size / 2).toInt(),
                (centerX + size / 2).toInt(),
                (centerY + size / 2).toInt()
            )
            
            // 创建一个新的Paint对象用于绘制位图
            val bitmapPaint = Paint().apply {
                isAntiAlias = true
                isFilterBitmap = true
                isDither = true
            }
            
            // 绘制当前帧
            canvas.drawBitmap(bitmap, srcRect, destRect, bitmapPaint)
        } else {
            // 如果位图加载失败，回退到使用原始的cat_sprite - 同样放大3倍
            val catDrawable = ContextCompat.getDrawable(context, R.drawable.cat_sprite)
            catDrawable?.let { drawable ->
                val size = (hexRadius * 4.5f).toInt() // 与动画帧保持一致的大小
                drawable.setBounds(
                    (centerX - size / 2).toInt(),
                    (centerY - size / 2).toInt(),
                    (centerX + size / 2).toInt(),
                    (centerY + size / 2).toInt()
                )
                drawable.draw(canvas)
            }
        }
    }

    /**
     * 绘制游戏信息
     */
    private fun drawGameInfo(canvas: Canvas) {
        val model = gameModel ?: return
        val gameState = model.getGameState()
        
        when (gameState) {
            CatGameModel.GameState.READY -> {
                drawStartButton(canvas)
            }
            CatGameModel.GameState.PLAYER_WIN -> {
                val moves = model.getPlayerMoves()
                drawSuccessUI(canvas, moves)
            }
            CatGameModel.GameState.CAT_WIN -> {
                drawFailedUI(canvas)
            }
            else -> {}
        }
    }
    
    /**
     * 绘制开始按钮
     */
    private fun drawStartButton(canvas: Canvas) {
        val startDrawable = ContextCompat.getDrawable(context, R.drawable.start)
        startDrawable?.let { drawable ->
            val centerX = width / 2f
            val centerY = height / 2f + 300f
            
            // 获取图片原始尺寸
            val intrinsicWidth = drawable.intrinsicWidth.toFloat()
            val intrinsicHeight = drawable.intrinsicHeight.toFloat()
            
            // 设置目标高度，保持原始宽高比
            val targetHeight = 200f
            val targetWidth = (intrinsicWidth / intrinsicHeight) * targetHeight
            
            startButtonRect.set(
                centerX - targetWidth / 2,
                centerY - targetHeight / 2,
                centerX + targetWidth / 2,
                centerY + targetHeight / 2
            )
            
            drawable.setBounds(
                startButtonRect.left.toInt(),
                startButtonRect.top.toInt(),
                startButtonRect.right.toInt(),
                startButtonRect.bottom.toInt()
            )
            drawable.draw(canvas)
        }
    }
    
    /**
     * 绘制成功UI
     */
    private fun drawSuccessUI(canvas: Canvas, moves: Int) {
        val centerX = width / 2f
        
        // replay按钮贴近屏幕底部
        val replayY = height - 80f // 距离底部80像素
        
        // success图片位置：在replay按钮上方，留出足够间距
        val successY = replayY - 350f // replay按钮上方200像素
        
        // 绘制成功图片
        val successDrawable = ContextCompat.getDrawable(context, R.drawable.success)
        successDrawable?.let { drawable ->
            // 获取图片原始尺寸
            val intrinsicWidth = drawable.intrinsicWidth.toFloat()
            val intrinsicHeight = drawable.intrinsicHeight.toFloat()
            
            // 设置宽度为屏幕宽度的2/3，保持原始宽高比
            val targetWidth = width * 2f / 3f
            val targetHeight = (intrinsicHeight / intrinsicWidth) * targetWidth
            
            drawable.setBounds(
                (centerX - targetWidth / 2).toInt(),
                (successY - targetHeight / 2).toInt(),
                (centerX + targetWidth / 2).toInt(),
                (successY + targetHeight / 2).toInt()
            )
            drawable.draw(canvas)
        }
        
        // 绘制文字：在success图片下方
        textPaint.color = Color.BLACK // 修改为黑色字体
        textPaint.textSize = 48f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "恭喜！你用${moves}步抓住了神经猫",
            centerX,
            successY + 100, // 在success图片下方
            textPaint
        )
        
        // 绘制重新开始按钮：贴近屏幕底部
        drawReplayButton(canvas, replayY)
    }
    
    /**
     * 绘制失败UI
     */
    private fun drawFailedUI(canvas: Canvas) {
        val centerX = width / 2f
        
        // replay按钮贴近屏幕底部
        val replayY = height - 80f // 距离底部80像素
        
        // failed图片位置：在replay按钮上方，留出足够间距避免重叠
        val failedY = replayY - 350f // replay按钮上方250像素，增加间距
        
        // 绘制失败图片
        val failedDrawable = ContextCompat.getDrawable(context, R.drawable.failed)
        failedDrawable?.let { drawable ->
            // 获取图片原始尺寸
            val intrinsicWidth = drawable.intrinsicWidth.toFloat()
            val intrinsicHeight = drawable.intrinsicHeight.toFloat()
            
            // 设置宽度为屏幕宽度的2/3，保持原始宽高比
            val targetWidth = width * 2f / 3f
            val targetHeight = (intrinsicHeight / intrinsicWidth) * targetWidth
            
            drawable.setBounds(
                (centerX - targetWidth / 2).toInt(),
                (failedY - targetHeight / 2).toInt(),
                (centerX + targetWidth / 2).toInt(),
                (failedY + targetHeight / 2).toInt()
            )
            drawable.draw(canvas)
        }
        
        // 绘制重新开始按钮：贴近屏幕底部
        drawReplayButton(canvas, replayY)
    }
    
    /**
     * 绘制重新开始按钮
     */
    private fun drawReplayButton(canvas: Canvas, yPosition: Float) {
        val replayDrawable = ContextCompat.getDrawable(context, R.drawable.replay)
        replayDrawable?.let { drawable ->
            val centerX = width / 2f
            
            // 获取图片原始尺寸
            val intrinsicWidth = drawable.intrinsicWidth.toFloat()
            val intrinsicHeight = drawable.intrinsicHeight.toFloat()
            
            // 设置目标高度，保持原始宽高比
            val targetHeight = 150f
            val targetWidth = (intrinsicWidth / intrinsicHeight) * targetHeight
            
            replayButtonRect.set(
                centerX - targetWidth / 2,
                yPosition - targetHeight / 2,
                centerX + targetWidth / 2,
                yPosition + targetHeight / 2
            )
            
            drawable.setBounds(
                replayButtonRect.left.toInt(),
                replayButtonRect.top.toInt(),
                replayButtonRect.right.toInt(),
                replayButtonRect.bottom.toInt()
            )
            drawable.draw(canvas)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val model = gameModel ?: return false
            val touchX = event.x
            val touchY = event.y
            
            // 检查按钮点击
            val gameState = model.getGameState()
            when (gameState) {
                CatGameModel.GameState.READY -> {
                    if (startButtonRect.contains(touchX, touchY)) {
                        gameCallback?.onStartGame()
                        return true
                    }
                }
                CatGameModel.GameState.PLAYER_WIN, CatGameModel.GameState.CAT_WIN -> {
                    if (replayButtonRect.contains(touchX, touchY)) {
                        gameCallback?.onRestartGame()
                        return true
                    }
                }
                CatGameModel.GameState.PLAYING -> {
                    // 游戏进行中时处理网格点击
                    val gridPos = pixelToGrid(touchX, touchY)
                    if (gridPos != null) {
                        gameCallback?.onCellClicked(gridPos.first, gridPos.second)
                        return true
                    }
                }
                else -> {}
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * 将像素坐标转换为网格坐标
     */
    private fun pixelToGrid(pixelX: Float, pixelY: Float): Pair<Int, Int>? {
        val model = gameModel ?: return null
        val boardSize = model.getBoardSize()
        
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                // 使用统一的位置计算方法
                val (centerX, centerY) = getCellCenter(row, col)
                
                val distance = sqrt((pixelX - centerX).pow(2) + (pixelY - centerY).pow(2))
                if (distance <= hexRadius) {
                    return Pair(row, col)
                }
            }
        }
        
        return null
    }

    /**
     * 更新视图
     */
    fun updateView() {
        invalidate()
    }
} 