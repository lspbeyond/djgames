package com.gamecollection.template

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.core.content.ContextCompat

/**
 * 模板游戏View
 * 实现MVC架构中的View角色，负责游戏的渲染和用户交互
 */
class TemplateGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {
    
    // 渲染相关
    private var renderThread: RenderThread? = null
    private var isRendering = false
    
    // 游戏模型
    private var gameModel: TemplateGameModel? = null
    
    // 绘制相关
    private val paint = Paint().apply {
        isAntiAlias = true
    }
    
    // 颜色
    private val backgroundColor = Color.BLACK
    private val playerColor = Color.BLUE
    private val textColor = Color.WHITE
    
    // 交互监听器
    private var gameInteractionListener: OnGameInteractionListener? = null
    
    init {
        holder.addCallback(this)
        setWillNotDraw(false)
    }
    
    /**
     * 设置游戏模型
     */
    fun setGameModel(model: TemplateGameModel) {
        this.gameModel = model
    }
    
    /**
     * 设置游戏交互监听器
     */
    fun setOnGameInteractionListener(listener: OnGameInteractionListener) {
        this.gameInteractionListener = listener
    }
    
    /**
     * 开始渲染
     */
    fun startRendering() {
        if (!isRendering) {
            isRendering = true
            renderThread = RenderThread()
            renderThread?.start()
        }
    }
    
    /**
     * 暂停渲染
     */
    fun pauseRendering() {
        isRendering = false
    }
    
    /**
     * 恢复渲染
     */
    fun resumeRendering() {
        if (!isRendering && renderThread != null) {
            isRendering = true
        }
    }
    
    /**
     * 停止渲染
     */
    fun stopRendering() {
        isRendering = false
        renderThread?.interrupt()
        renderThread = null
    }
    
    /**
     * 清理资源
     */
    fun cleanup() {
        stopRendering()
        gameModel = null
        gameInteractionListener = null
    }
    
    /**
     * 处理触摸事件
     */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                gameInteractionListener?.onGameTouch(event.x, event.y)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
    
    /**
     * 绘制游戏内容
     */
    private fun drawGame(canvas: Canvas) {
        // 清空画布
        canvas.drawColor(backgroundColor)
        
        val model = gameModel ?: return
        
        // 绘制背景
        drawBackground(canvas)
        
        // 绘制游戏对象
        drawGameObjects(canvas, model)
        
        // 绘制UI元素
        drawUI(canvas, model)
        
        // 绘制调试信息（如果启用）
        drawDebugInfo(canvas, model)
    }
    
    /**
     * 绘制背景
     */
    private fun drawBackground(canvas: Canvas) {
        // 绘制简单的网格背景
        paint.color = Color.GRAY
        paint.strokeWidth = 1f
        paint.style = Paint.Style.STROKE
        
        val gridSize = 50f
        for (x in 0 until width step gridSize.toInt()) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), paint)
        }
        for (y in 0 until height step gridSize.toInt()) {
            canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), paint)
        }
    }
    
    /**
     * 绘制游戏对象
     */
    private fun drawGameObjects(canvas: Canvas, model: TemplateGameModel) {
        // 绘制玩家
        paint.color = playerColor
        paint.style = Paint.Style.FILL
        
        val playerX = model.getPlayerX()
        val playerY = model.getPlayerY()
        val playerSize = 30f
        
        canvas.drawCircle(playerX, playerY, playerSize, paint)
        
        // 在这里可以绘制其他游戏对象
        // 例如：敌人、道具、子弹等
    }
    
    /**
     * 绘制UI元素
     */
    private fun drawUI(canvas: Canvas, model: TemplateGameModel) {
        paint.color = textColor
        paint.textSize = 40f
        paint.style = Paint.Style.FILL
        
        // 绘制分数
        canvas.drawText("分数: ${model.getScore()}", 50f, 100f, paint)
        
        // 绘制等级
        canvas.drawText("等级: ${model.getLevel()}", 50f, 150f, paint)
        
        // 绘制生命值
        canvas.drawText("生命: ${model.getLives()}", 50f, 200f, paint)
        
        // 绘制游戏状态
        if (model.isGameOver()) {
            paint.textSize = 60f
            paint.color = Color.RED
            canvas.drawText("游戏结束", width / 2f - 120f, height / 2f, paint)
        } else if (model.isPaused()) {
            paint.textSize = 60f
            paint.color = Color.YELLOW
            canvas.drawText("暂停", width / 2f - 60f, height / 2f, paint)
        }
    }
    
    /**
     * 绘制调试信息
     */
    private fun drawDebugInfo(canvas: Canvas, model: TemplateGameModel) {
        // 只在调试模式下绘制
        if (true) { // BuildConfig.DEBUG
            paint.color = Color.GREEN
            paint.textSize = 24f
            
            var y = height - 150f
            canvas.drawText("玩家坐标: (${model.getPlayerX().toInt()}, ${model.getPlayerY().toInt()})", 50f, y, paint)
            
            y += 30f
            canvas.drawText("FPS: ${getFPS()}", 50f, y, paint)
            
            y += 30f
            canvas.drawText("运行时间: ${model.getElapsedTime() / 1000}s", 50f, y, paint)
        }
    }
    
    /**
     * 获取FPS（简单计算）
     */
    private fun getFPS(): Int {
        // 这里可以实现更精确的FPS计算
        return 60 // 假设值
    }
    
    // SurfaceHolder.Callback 实现
    override fun surfaceCreated(holder: SurfaceHolder) {
        // Surface 创建时调用
    }
    
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        // Surface 大小改变时调用
    }
    
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // Surface 销毁时调用
        stopRendering()
    }
    
    /**
     * 渲染线程
     */
    private inner class RenderThread : Thread() {
        override fun run() {
            while (isRendering && !isInterrupted) {
                try {
                    val canvas = holder.lockCanvas()
                    if (canvas != null) {
                        drawGame(canvas)
                        holder.unlockCanvasAndPost(canvas)
                    }
                    
                    // 控制帧率（16ms ≈ 60FPS）
                    sleep(16)
                } catch (e: InterruptedException) {
                    break
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
    
    /**
     * 游戏交互监听器接口
     */
    interface OnGameInteractionListener {
        /**
         * 游戏触摸事件
         */
        fun onGameTouch(x: Float, y: Float)
        
        /**
         * 游戏动作事件
         */
        fun onGameAction(action: String)
    }
} 