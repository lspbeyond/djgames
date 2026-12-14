package com.gamecollection.jump

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

/**
 * 跳一跳游戏视图
 * 负责3D等距视角渲染
 */
class JumpGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    
    // 渲染相关
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // 等距投影参数 - 调整为45度角，使立方体对角朝前
    private val isometricAngle = 35f // 等距角度，适合45度立方体
    private val scaleX = 0.82f // cos(35°) ≈ 0.819
    private val scaleY = 0.57f   // sin(35°) ≈ 0.574
    
    // 视图参数
    private var centerX = 0f
    private var centerY = 0f
    private var scale = 1f
    private var blockSize = 100f
    
    // 游戏数据
    private var gameModel: JumpGameModel? = null
    
    // 颜色配置
    private val blockColors = mapOf(
        JumpGameModel.BlockColor.GRAY to Color.parseColor("#CCCCCC"),
        JumpGameModel.BlockColor.GREEN to Color.parseColor("#4CAF50"),
        JumpGameModel.BlockColor.YELLOW to Color.parseColor("#FFC107"),
        JumpGameModel.BlockColor.BLUE to Color.parseColor("#2196F3"),
        JumpGameModel.BlockColor.RED to Color.parseColor("#F44336"),
        JumpGameModel.BlockColor.PURPLE to Color.parseColor("#9C27B0")
    )
    
    private val playerColor = Color.parseColor("#3F51B5")
    private val shadowColor = Color.parseColor("#33000000")
    private val backgroundColor = Color.parseColor("#E3F2FD")
    
    init {
        setupPaints()
    }
    
    /**
     * 设置画笔
     */
    private fun setupPaints() {
        paint.style = Paint.Style.FILL
        
        shadowPaint.apply {
            style = Paint.Style.FILL
            color = shadowColor
        }
        
        textPaint.apply {
            color = Color.BLACK
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
    }
    
    /**
     * 设置游戏模型
     */
    fun setGameModel(model: JumpGameModel) {
        gameModel = model
        invalidate()
    }
    
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f  // 保持在屏幕中心，后续在worldToScreen中进行调整
        scale = 1f  // 固定比例
        // 计算方块尺寸为屏幕宽度的1/3，使其为原来的两倍大小
        blockSize = w / 3f
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // 绘制背景
        canvas.drawColor(backgroundColor)
        
        val model = gameModel ?: return
        
        // 获取摄像机位置
        val cameraPos = model.getCameraPosition()
        
        // 绘制所有方块
        val blocks = model.getBlocks()
        for (block in blocks) {
            drawBlock(canvas, block, cameraPos)
        }
        
        // 绘制角色
        drawPlayer(canvas, model.getPlayerPosition(), cameraPos)
        
        // 绘制UI
        drawUI(canvas, model)
    }
    
    /**
     * 绘制方块
     */
    private fun drawBlock(canvas: Canvas, block: JumpGameModel.Block, cameraPos: JumpGameModel.Position3D) {
        val blockPos = block.position
        
        // 转换为屏幕坐标
        val screenPos = worldToScreen(blockPos, cameraPos)
        
        // 获取方块颜色
        val color = blockColors[block.color] ?: Color.GRAY
        paint.color = color
        
        // 计算方块大小（屏幕宽度的1/3）
        val size = blockSize
        val height = blockSize * 0.4f
        
        // 绘制方块阴影
        drawBlockShadow(canvas, screenPos.x, screenPos.y + height, size)
        
        // 绘制方块主体
        drawBlock3D(canvas, screenPos.x, screenPos.y, size, height, color, block.type)
    }
    
    /**
     * 绘制3D方块（菱形朝前，棱边对屏幕）
     */
    private fun drawBlock3D(canvas: Canvas, x: Float, y: Float, size: Float, height: Float, color: Int, type: JumpGameModel.BlockType) {
        val halfSize = size / 2
        
        // 立方体旋转45度，使其菱形朝向屏幕正面（棱边朝前）
        // 顶点计算：上、右、下、左四个点形成菱形
        val top = PointF(x, y - halfSize * scaleY)
        val right = PointF(x + halfSize * scaleX, y)
        val bottom = PointF(x, y + halfSize * scaleY)
        val left = PointF(x - halfSize * scaleX, y)
        
        // 立方体的深度偏移，使其更立体
        val depthOffset = height * 0.5f
        
        // 绘制底面（地面接触部分）- 菱形
        paint.color = adjustBrightness(color, 0.6f)
        val bottomPath = Path().apply {
            moveTo(top.x, top.y)
            lineTo(right.x, right.y)
            lineTo(bottom.x, bottom.y)
            lineTo(left.x, left.y)
            close()
        }
        canvas.drawPath(bottomPath, paint)
        
        // 左侧面（较暗）
        paint.color = adjustBrightness(color, 0.7f)
        val leftPath = Path().apply {
            moveTo(top.x, top.y - height)
            lineTo(left.x, left.y - height)
            lineTo(left.x, left.y)
            lineTo(top.x, top.y)
            close()
        }
        canvas.drawPath(leftPath, paint)
        
        // 右侧面（中等亮度）
        paint.color = adjustBrightness(color, 0.85f)
        val rightPath = Path().apply {
            moveTo(top.x, top.y - height)
            lineTo(right.x, right.y - height)
            lineTo(right.x, right.y)
            lineTo(top.x, top.y)
            close()
        }
        canvas.drawPath(rightPath, paint)
        
        // 顶面（最亮）- 菱形
        paint.color = adjustBrightness(color, 1.15f)
        val topPath = Path().apply {
            moveTo(top.x, top.y - height)
            lineTo(right.x, right.y - height)
            lineTo(bottom.x, bottom.y - height)
            lineTo(left.x, left.y - height)
            close()
        }
        canvas.drawPath(topPath, paint)
        
        // 绘制边框线条增强立体感
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = adjustBrightness(color, 0.5f)
        
        // 绘制立方体的边线
        canvas.drawLine(top.x, top.y - height, top.x, top.y, paint)
        canvas.drawLine(right.x, right.y - height, right.x, right.y, paint)
        canvas.drawLine(bottom.x, bottom.y - height, bottom.x, bottom.y, paint)
        canvas.drawLine(left.x, left.y - height, left.x, left.y, paint)
        
        paint.style = Paint.Style.FILL
        
        // 如果是目标方块，绘制高亮边框
        if (type == JumpGameModel.BlockType.TARGET) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 6f
            paint.color = Color.YELLOW
            canvas.drawPath(topPath, paint)
            paint.style = Paint.Style.FILL
        }
    }
    
    /**
     * 绘制方块阴影（摄像机在右上方，阴影在左侧地面）
     */
    private fun drawBlockShadow(canvas: Canvas, x: Float, y: Float, size: Float) {
        val halfSize = size / 2
        
        // 阴影偏移，让阴影显示在立方体左边（水平投射）
        val shadowOffsetX = -halfSize * scaleX * 1f  // 阴影向左偏移更多
        val shadowOffsetY = -halfSize * scaleY * 1.5f  // 阴影向上偏移，使其水平对齐到立方体中间高度
        
        // 创建菱形阴影，与立方体底面相似但投射到左边
        val shadowPath = Path().apply {
            // 菱形阴影的四个顶点
            val shadowTop = PointF(x + shadowOffsetX, y - halfSize * scaleY + shadowOffsetY)
            val shadowRight = PointF(x + halfSize * scaleX + shadowOffsetX, y + shadowOffsetY)
            val shadowBottom = PointF(x + shadowOffsetX, y + halfSize * scaleY + shadowOffsetY)
            val shadowLeft = PointF(x - halfSize * scaleX + shadowOffsetX, y + shadowOffsetY)
            
            moveTo(shadowTop.x, shadowTop.y)
            lineTo(shadowRight.x, shadowRight.y)
            lineTo(shadowBottom.x, shadowBottom.y)
            lineTo(shadowLeft.x, shadowLeft.y)
            close()
        }
        
        canvas.drawPath(shadowPath, shadowPaint)
    }
    
    /**
     * 绘制角色
     */
    private fun drawPlayer(canvas: Canvas, playerPos: JumpGameModel.Position3D, cameraPos: JumpGameModel.Position3D) {
        val screenPos = worldToScreen(playerPos, cameraPos)
        val model = gameModel
        
        // 绘制角色阴影（摄像机在右上方，阴影在左侧水平投射）
        val shadowY = worldToScreen(JumpGameModel.Position3D(playerPos.x, JumpGameModel.BLOCK_HEIGHT, playerPos.z), cameraPos).y
        val shadowOffsetX = -blockSize * scaleX * 0.5f  // 阴影向左偏移
        val shadowOffsetY = -blockSize * scaleY * 0.3f  // 阴影向上偏移，与方块阴影高度一致
        canvas.drawCircle(screenPos.x + shadowOffsetX, shadowY + shadowOffsetY, 25f, shadowPaint)
        
        // 根据游戏状态调整角色大小和高度
        paint.color = playerColor
        // 小人高度是方块高度的1.2倍
        val blockHeight = blockSize * 0.4f  // 方块实际高度
        val baseSize = blockSize * 0.3f     // 小人大小相对于方块大小
        val baseHeight = 1.2f               // 高度比例（相对于方块）
        
        if (model != null && model.getGameState() == JumpGameModel.GameState.CHARGING) {
            // 蓄力时缩短高度，蓄力越久缩得越短
            val jumpPower = model.getJumpPower()
            val heightScale = 1f - (jumpPower / 100f) * 0.6f // 最多缩短60%
            drawPlayer3D(canvas, screenPos.x, screenPos.y, baseSize, baseHeight * heightScale)
        } else {
            // 正常状态
            drawPlayer3D(canvas, screenPos.x, screenPos.y, baseSize, baseHeight)
        }
    }
    
    /**
     * 绘制3D角色
     */
    private fun drawPlayer3D(canvas: Canvas, x: Float, y: Float, size: Float, heightScale: Float = 1f) {
        val halfSize = size / 2
        // 小人高度 = 方块高度 * 1.2 * 高度缩放
        val blockHeight = blockSize * 0.4f
        val height = blockHeight * 1.2f * heightScale
        val headRadius = halfSize * 0.6f
        
        // 绘制身体底部（较暗的圆形底座）
        paint.color = adjustBrightness(playerColor, 0.7f)
        canvas.drawCircle(x, y, halfSize * 0.8f, paint)
        
        // 绘制身体主体（立体圆锥）
        paint.color = adjustBrightness(playerColor, 0.9f)
        val bodyPath = Path().apply {
            moveTo(x, y - height)
            lineTo(x - halfSize, y)
            lineTo(x + halfSize, y)
            close()
        }
        canvas.drawPath(bodyPath, paint)
        
        // 绘制身体侧面高光
        paint.color = adjustBrightness(playerColor, 1.1f)
        val highlightPath = Path().apply {
            moveTo(x, y - height)
            lineTo(x - halfSize * 0.3f, y - height * 0.3f)
            lineTo(x - halfSize, y)
            lineTo(x - halfSize * 0.7f, y)
            close()
        }
        canvas.drawPath(highlightPath, paint)
        
        // 绘制头部（立体球形效果）
        // 头部阴影
        paint.color = adjustBrightness(playerColor, 0.8f)
        canvas.drawCircle(x + 2f, y - height - headRadius + 2f, headRadius, paint)
        
        // 头部主体
        paint.color = playerColor
        canvas.drawCircle(x, y - height - headRadius, headRadius, paint)
        
        // 头部高光
        paint.color = adjustBrightness(playerColor, 1.3f)
        canvas.drawCircle(x - headRadius * 0.3f, y - height - headRadius - headRadius * 0.3f, headRadius * 0.3f, paint)
        
        // 绘制简单的眼睛
        paint.color = Color.WHITE
        val eyeSize = headRadius * 0.15f
        canvas.drawCircle(x - headRadius * 0.3f, y - height - headRadius * 1.1f, eyeSize, paint)
        canvas.drawCircle(x + headRadius * 0.3f, y - height - headRadius * 1.1f, eyeSize, paint)
        
        paint.color = Color.BLACK
        canvas.drawCircle(x - headRadius * 0.3f, y - height - headRadius * 1.1f, eyeSize * 0.5f, paint)
        canvas.drawCircle(x + headRadius * 0.3f, y - height - headRadius * 1.1f, eyeSize * 0.5f, paint)
    }
    
    /**
     * 绘制UI元素
     */
    private fun drawUI(canvas: Canvas, model: JumpGameModel) {
        // 绘制分数
        textPaint.textSize = 48f
        canvas.drawText("分数: ${model.getScore()}", centerX, 80f, textPaint)
        
        // 绘制蓄力指示器
        if (model.getGameState() == JumpGameModel.GameState.CHARGING) {
            drawPowerIndicator(canvas, model.getJumpPower())
        }
        
        // 绘制游戏状态提示
        when (model.getGameState()) {
            JumpGameModel.GameState.READY -> {
                textPaint.textSize = 32f
                canvas.drawText("长按屏幕并释放", centerX, 200f, textPaint)
                canvas.drawText("控制🙋‍♂️向前跳", centerX, 240f, textPaint)
            }
            JumpGameModel.GameState.GAME_OVER -> {
                textPaint.textSize = 64f
                paint.color = Color.parseColor("#44FF0000")
                canvas.drawRect(0f, centerY - 100f, width.toFloat(), centerY + 100f, paint)
                
                textPaint.color = Color.WHITE
                canvas.drawText("游戏结束", centerX, centerY - 20f, textPaint)
                textPaint.textSize = 32f
                canvas.drawText("点击重新开始", centerX, centerY + 40f, textPaint)
                textPaint.color = Color.BLACK
            }
            else -> { /* 其他状态不显示额外UI */ }
        }
    }
    
    /**
     * 绘制蓄力指示器
     */
    private fun drawPowerIndicator(canvas: Canvas, power: Float) {
        val barWidth = 200f
        val barHeight = 20f
        val barX = centerX - barWidth / 2
        val barY = height - 150f
        
        // 绘制背景
        paint.color = Color.GRAY
        canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint)
        
        // 绘制蓄力条
        val powerWidth = barWidth * power
        val powerColor = when {
            power < 0.3f -> Color.GREEN
            power < 0.7f -> Color.YELLOW
            else -> Color.RED
        }
        paint.color = powerColor
        canvas.drawRect(barX, barY, barX + powerWidth, barY + barHeight, paint)
        
        // 绘制边框
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.BLACK
        canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint)
        paint.style = Paint.Style.FILL
    }
    
    /**
     * 世界坐标转屏幕坐标
     */
    private fun worldToScreen(worldPos: JumpGameModel.Position3D, cameraPos: JumpGameModel.Position3D): PointF {
        // 精确的坐标转换，确保立方体显示在正确位置
        // 第一个立方体(x=-600f, z=0f)映射到屏幕左半区 (屏幕宽度的1/4位置)
        // 第二个立方体映射到第一个立方体的右上45度角
        val screenX = centerX + worldPos.x * 0.4f - worldPos.z * 0.3f
        
        // Y坐标映射：保持合理的垂直位置
        // 基准高度设为屏幕中心稍下方，确保立方体在可视区域内
        val baseHeight = height * 0.6f  // 屏幕60%高度作为基准
        val screenY = baseHeight - worldPos.z * 0.2f - worldPos.y * scale
        
        return PointF(screenX, screenY)
    }
    
    /**
     * 绘制测试元素
     */
    private fun drawTestElements(canvas: Canvas) {
        val model = gameModel ?: return
        
        // 绘制屏幕中心十字线
        paint.color = Color.RED
        paint.strokeWidth = 2f
        canvas.drawLine(centerX - 50f, centerY, centerX + 50f, centerY, paint)
        canvas.drawLine(centerX, centerY - 50f, centerX, centerY + 50f, paint)
        
        // 绘制原点方块 (0,0,0)
        paint.color = Color.GREEN
        canvas.drawRect(centerX - 25f, centerY - 25f, centerX + 25f, centerY + 25f, paint)
        
        // 尝试在实际游戏坐标位置绘制方块
        val blocks = model.getBlocks()
        paint.color = Color.MAGENTA
        for ((index, block) in blocks.withIndex()) {
            if (index > 2) break // 只显示前3个方块
            val screenPos = worldToScreen(block.position, model.getCameraPosition())
            canvas.drawCircle(screenPos.x, screenPos.y, 15f, paint)
            
            // 显示坐标
            textPaint.textSize = 16f
            canvas.drawText("(${block.position.x.toInt()},${block.position.z.toInt()})", 
                screenPos.x - 30f, screenPos.y - 20f, textPaint)
        }
        
        // 绘制玩家位置
        val playerPos = model.getPlayerPosition()
        val playerScreen = worldToScreen(playerPos, model.getCameraPosition())
        paint.color = Color.CYAN
        canvas.drawCircle(playerScreen.x, playerScreen.y, 20f, paint)
        
        paint.style = Paint.Style.FILL
    }
    
    /**
     * 调整颜色亮度
     */
    private fun adjustBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
} 