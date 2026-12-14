package com.gamecollection.matchthree

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class MatchThreeView(context: Context) : View(context) {
    private var model: MatchThreeModel? = null; private var tap: ((Int, Int) -> Unit)? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG); private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val colors = intArrayOf(0xffff6b6b.toInt(), 0xffffc857.toInt(), 0xff54c6eb.toInt(), 0xff8ed16f.toInt(), 0xffaa7bc3.toInt(), 0xffff8fab.toInt())
    private val bg = BitmapFactory.decodeResource(resources, R.drawable.match_bg); private val pet = BitmapFactory.decodeResource(resources, R.drawable.match_pet)
    private val board = RectF(); private var cell = 0f
    fun setModel(value: MatchThreeModel) { model = value; invalidate() }; fun setOnTileTap(listener: (Int, Int) -> Unit) { tap = listener }
    override fun onTouchEvent(event: MotionEvent): Boolean { if (event.action != MotionEvent.ACTION_UP || !board.contains(event.x, event.y)) return true; tap?.invoke(((event.y - board.top) / cell).toInt(), ((event.x - board.left) / cell).toInt()); invalidate(); return true }
    override fun onDraw(canvas: Canvas) { val game = model ?: return; canvas.drawBitmap(bg, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), paint); cell = min(width * .90f / MatchThreeModel.SIZE, height * .64f / MatchThreeModel.SIZE); board.set((width - cell * MatchThreeModel.SIZE) / 2f, height * .24f, (width + cell * MatchThreeModel.SIZE) / 2f, height * .24f + cell * MatchThreeModel.SIZE); paint.color = 0xddffffff.toInt(); canvas.drawRoundRect(board, 24f, 24f, paint); for (r in 0 until MatchThreeModel.SIZE) for (c in 0 until MatchThreeModel.SIZE) drawTile(canvas, game, r, c); game.selected?.let { paint.style = Paint.Style.STROKE; paint.strokeWidth = 5f; paint.color = Color.WHITE; canvas.drawRoundRect(RectF(board.left + it.col * cell + 3, board.top + it.row * cell + 3, board.left + (it.col + 1) * cell - 3, board.top + (it.row + 1) * cell - 3), 16f, 16f, paint); paint.style = Paint.Style.FILL }; canvas.drawBitmap(pet, null, RectF(width * .06f, height * .06f, width * .25f, height * .20f), paint) }
    private fun drawTile(canvas: Canvas, game: MatchThreeModel, r: Int, c: Int) { val rect = RectF(board.left + c * cell + 6, board.top + r * cell + 6, board.left + (c + 1) * cell - 6, board.top + (r + 1) * cell - 6); paint.color = colors[game.valueAt(r, c) - 1]; canvas.drawRoundRect(rect, 18f, 18f, paint); paint.color = 0x55ffffff; canvas.drawCircle(rect.left + rect.width() * .32f, rect.top + rect.height() * .28f, rect.width() * .13f, paint); paint.color = 0x33000000; canvas.drawCircle(rect.centerX(), rect.centerY() + rect.height() * .08f, rect.width() * .22f, paint) }
}
