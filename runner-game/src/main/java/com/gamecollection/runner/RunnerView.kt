package com.gamecollection.runner

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.max

class RunnerView(context: Context) : View(context) {
    private var model: RunnerModel? = null; private var action: ((RunnerAction) -> Unit)? = null; private var scroll = 0f
    enum class RunnerAction { LEFT, RIGHT, JUMP, START }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val bg = BitmapFactory.decodeResource(resources, R.drawable.runner_bg); private val character = BitmapFactory.decodeResource(resources, R.drawable.runner_character); private val items = BitmapFactory.decodeResource(resources, R.drawable.runner_items)
    private val ticker = object : Runnable { override fun run() { model?.update(1f / 60f); invalidate(); postDelayed(this, 16L) } }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); post(ticker) }
    override fun onDetachedFromWindow() { removeCallbacks(ticker); super.onDetachedFromWindow() }
    fun setModel(value: RunnerModel) { model = value; invalidate() }; fun setActionListener(listener: (RunnerAction) -> Unit) { action = listener }
    override fun onTouchEvent(event: MotionEvent): Boolean { if (event.action != MotionEvent.ACTION_UP) return true; val game = model ?: return true; if (game.state == RunnerModel.State.READY || game.state == RunnerModel.State.GAME_OVER) { action?.invoke(RunnerAction.START); return true }; if (event.x < width / 3f) action?.invoke(RunnerAction.LEFT) else if (event.x > width * 2 / 3f) action?.invoke(RunnerAction.RIGHT) else action?.invoke(RunnerAction.JUMP); return true }
    override fun onDraw(canvas: Canvas) { val game = model ?: return; scroll = (scroll + 2f) % width; canvas.drawBitmap(bg, null, RectF(-scroll, 0f, width - scroll, height.toFloat()), paint); canvas.drawBitmap(bg, null, RectF(width - scroll, 0f, width * 2f - scroll, height.toFloat()), paint); val ground = height * .78f; paint.color = 0xff3c7c49.toInt(); canvas.drawRect(0f, ground, width.toFloat(), height.toFloat(), paint); for (item in game.obstacles) { if (item.distance < width + 100) drawObstacle(canvas, item, ground) }; val x = width * (.25f + game.lane * .25f); val y = ground - 78f - game.vertical * .12f; canvas.drawBitmap(character, null, RectF(x - 45, y - 45, x + 45, y + 45), paint); text.color = Color.WHITE; text.textSize = 23f; text.setShadowLayer(4f, 2f, 2f, Color.BLACK); canvas.drawText("距离 ${game.score}   金币 ${game.coins}", width / 2f, 38f, text); text.clearShadowLayer(); if (game.state == RunnerModel.State.READY || game.state == RunnerModel.State.GAME_OVER) { paint.color = 0x88000000.toInt(); canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint); text.textSize = 32f; text.color = Color.WHITE; canvas.drawText(if (game.state == RunnerModel.State.READY) "天天酷跑" else "游戏结束", width / 2f, height * .36f, text); text.textSize = 19f; canvas.drawText("点击开始，左右分屏换道，中间跳跃", width / 2f, height * .46f, text) } }
    private fun drawObstacle(canvas: Canvas, item: RunnerModel.Obstacle, ground: Float) { val x = width * (.25f + item.lane * .25f); when (item.kind) { RunnerModel.Obstacle.Kind.ROCK -> { paint.color = 0xff4a3e4f.toInt(); canvas.drawRoundRect(RectF(x - 28, ground - 45, x + 28, ground), 12f, 12f, paint); paint.color = 0xffd2b3cf.toInt(); canvas.drawCircle(x - 10, ground - 28, 5f, paint); canvas.drawCircle(x + 10, ground - 28, 5f, paint) }; RunnerModel.Obstacle.Kind.COIN -> { canvas.drawBitmap(items, null, RectF(x - 22, ground - 100, x + 22, ground - 56), paint) }; RunnerModel.Obstacle.Kind.STAR -> { paint.color = 0xffffd447.toInt(); canvas.drawCircle(x, ground - 90, 24f, paint) } } }
}
