package com.gamecollection.flappybird

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

/** Pixel-art game surface backed by the supplied Flappy Bird sprite sheet. */
class FlappyBirdView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {
    private var gameModel: FlappyBirdModel? = null
    private var gameCallback: GameCallback? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bg = BitmapFactory.decodeResource(resources, R.drawable.bg)
    private val birdSheet = BitmapFactory.decodeResource(resources, R.drawable.bird)
    private val pipe = BitmapFactory.decodeResource(resources, R.drawable.pipe)
    private val logo = BitmapFactory.decodeResource(resources, R.drawable.main)
    private val ready = BitmapFactory.decodeResource(resources, R.drawable.ready)
    private val tap = BitmapFactory.decodeResource(resources, R.drawable.tap)
    private val gameOver = BitmapFactory.decodeResource(resources, R.drawable.gameover)
    private val scorePanel = BitmapFactory.decodeResource(resources, R.drawable.score)
    private val start = BitmapFactory.decodeResource(resources, R.drawable.start)
    private var gameThread: GameThread? = null
    private var lastFrameTime = 0L
    private var backgroundX = 0f
    private var birdFrame = 0
    private var animationTime = 0f

    interface GameCallback {
        fun onScoreChanged(score: Int)
        fun onGameStateChanged(state: FlappyBirdModel.GameState)
        fun onPlaySound(soundType: SoundManager.SoundType)
    }

    init { holder.addCallback(this); isFocusable = true; paint.textAlign = Paint.Align.CENTER }
    fun setGameModel(model: FlappyBirdModel) { gameModel = model }
    fun setGameCallback(callback: GameCallback) { gameCallback = callback }

    override fun surfaceCreated(holder: SurfaceHolder) { startGameThread() }
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        gameModel?.initGame(width.toFloat(), height.toFloat())
    }
    override fun surfaceDestroyed(holder: SurfaceHolder) { stopGameThread() }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return true
        val model = gameModel ?: return true
        val previous = model.getGameState()
        model.birdJump()
        when (previous) {
            FlappyBirdModel.GameState.READY -> gameCallback?.onPlaySound(SoundManager.SoundType.GAME_START)
            FlappyBirdModel.GameState.PLAYING -> gameCallback?.onPlaySound(SoundManager.SoundType.JUMP)
            FlappyBirdModel.GameState.GAME_OVER -> gameCallback?.onPlaySound(SoundManager.SoundType.GAME_START)
            else -> Unit
        }
        return true
    }

    private fun startGameThread() { stopGameThread(); gameThread = GameThread().also { it.start() } }
    private fun stopGameThread() {
        gameThread?.let { it.running = false; it.interrupt(); try { it.join(500) } catch (_: InterruptedException) { Thread.currentThread().interrupt() } }
        gameThread = null
    }
    private inner class GameThread : Thread() {
        var running = true
        override fun run() {
            lastFrameTime = System.nanoTime()
            while (running && !isInterrupted) {
                val now = System.nanoTime(); val dt = ((now - lastFrameTime) / 1_000_000_000f).coerceAtMost(0.05f); lastFrameTime = now
                if (!holder.surface.isValid) break
                update(dt); draw()
                try { sleep(16) } catch (_: InterruptedException) { break }
            }
        }
    }

    private fun update(dt: Float) {
        val model = gameModel ?: return
        val oldScore = model.getScore(); val oldState = model.getGameState()
        model.update(dt)
        if (model.getScore() > oldScore) { gameCallback?.onScoreChanged(model.getScore()); gameCallback?.onPlaySound(SoundManager.SoundType.SCORE) }
        if (model.getGameState() != oldState) {
            gameCallback?.onGameStateChanged(model.getGameState())
            if (model.getGameState() == FlappyBirdModel.GameState.GAME_OVER) {
                gameCallback?.onPlaySound(SoundManager.SoundType.HIT); gameCallback?.onPlaySound(SoundManager.SoundType.GAME_OVER)
            }
        }
        animationTime += dt
        if (animationTime > 0.11f) { animationTime = 0f; birdFrame = (birdFrame + 1) % 4 }
        backgroundX = (backgroundX - model.getGameSpeed() * 12f * dt) % width
    }

    private fun draw() {
        if (!holder.surface.isValid) return
        val canvas = holder.lockCanvas() ?: return
        try {
            drawBackground(canvas); drawPipes(canvas); drawBird(canvas); drawUI(canvas)
        } finally { holder.unlockCanvasAndPost(canvas) }
    }

    private fun drawBackground(canvas: Canvas) {
        val dst = RectF(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat())
        canvas.drawBitmap(bg, null, dst, paint)
        // A second copy gives the sky a subtle parallax motion on wide screens.
        if (canvas.width > bg.width) canvas.drawBitmap(bg, null, RectF(backgroundX + canvas.width, 0f, backgroundX + canvas.width * 2f, canvas.height.toFloat()), paint)
    }

    private fun drawPipes(canvas: Canvas) {
        val model = gameModel ?: return; val ground = canvas.height - FlappyBirdModel.GROUND_HEIGHT
        for (p in model.getPipes()) {
            val x = p.x; val w = FlappyBirdModel.PIPE_WIDTH
            canvas.drawBitmap(pipe, null, RectF(x, p.bottomY, x + w, ground.toFloat()), paint)
            canvas.save()
            val topRect = RectF(x, p.topHeight - pipe.height.toFloat(), x + w, p.topHeight)
            canvas.rotate(180f, topRect.centerX(), topRect.centerY())
            canvas.drawBitmap(pipe, null, topRect, paint)
            canvas.restore()
        }
    }

    private fun drawBird(canvas: Canvas) {
        val b = gameModel?.getBird() ?: return; val frameW = birdSheet.width / 4
        canvas.save(); canvas.translate(b.x + FlappyBirdModel.BIRD_SIZE / 2f, b.y + FlappyBirdModel.BIRD_SIZE / 2f); canvas.rotate(b.rotation)
        canvas.drawBitmap(birdSheet, Rect(birdFrame * frameW, 0, (birdFrame + 1) * frameW, birdSheet.height), RectF(-24f, -18f, 24f, 18f), paint); canvas.restore()
    }

    private fun drawUI(canvas: Canvas) {
        val model = gameModel ?: return
        when (model.getGameState()) {
            FlappyBirdModel.GameState.READY -> { drawCentered(canvas, logo, 0.13f); drawCentered(canvas, ready, 0.40f); drawCentered(canvas, tap, 0.68f) }
            FlappyBirdModel.GameState.PLAYING -> drawScore(canvas, model.getScore())
            FlappyBirdModel.GameState.PAUSED -> { drawDim(canvas); drawCentered(canvas, tap, 0.45f) }
            FlappyBirdModel.GameState.GAME_OVER -> { drawDim(canvas); drawCentered(canvas, gameOver, 0.24f); drawCentered(canvas, scorePanel, 0.48f); drawCentered(canvas, start, 0.76f) }
        }
    }

    private fun drawCentered(canvas: Canvas, bitmap: Bitmap, topRatio: Float) {
        val maxW = canvas.width * 0.78f; val scale = (maxW / bitmap.width).coerceAtMost((canvas.height * 0.30f) / bitmap.height)
        val w = bitmap.width * scale; val h = bitmap.height * scale; val top = canvas.height * topRatio
        canvas.drawBitmap(bitmap, null, RectF((canvas.width - w) / 2f, top, (canvas.width + w) / 2f, top + h), paint)
    }
    private fun drawDim(canvas: Canvas) { paint.color = 0x66000000; canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), paint) }
    private fun drawScore(canvas: Canvas, score: Int) {
        paint.typeface = Typeface.DEFAULT_BOLD; paint.textSize = 54f; paint.color = Color.WHITE; paint.setShadowLayer(4f, 2f, 3f, Color.BLACK); canvas.drawText(score.toString(), canvas.width / 2f, 72f, paint); paint.clearShadowLayer()
    }
}
