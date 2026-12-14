package com.gamecollection.hiddencats

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class HiddenCatsView(context: Context) : View(context) {
    private var model: HiddenCatsModel? = null
    private var listener: ((Int, Int) -> Unit)? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    fun setModel(model: HiddenCatsModel) {
        this.model = model
        invalidate()
    }

    fun setOnCellTap(listener: (Int, Int) -> Unit) {
        this.listener = listener
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scene = model ?: return
        canvas.drawColor(Color.rgb(234, 221, 189))
        val cell = min(width / (scene.width + 0.6f), height / (scene.height + 0.8f))
        val left = (width - cell * scene.width) / 2f
        val top = (height - cell * scene.height) / 2f

        for (row in 0 until scene.height) {
            for (col in 0 until scene.width) {
                val x0 = left + col * cell
                val y0 = top + row * cell
                rect.set(x0 + 4f, y0 + 4f, x0 + cell - 4f, y0 + cell - 4f)
                paint.style = Paint.Style.FILL
                paint.color = if ((row + col) % 2 == 0) Color.rgb(220, 202, 161) else Color.rgb(198, 183, 146)
                canvas.drawRoundRect(rect, 6f, 6f, paint)
                drawContent(canvas, scene.cellAt(col, row), x0 + cell / 2f, y0 + cell / 2f, cell)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val scene = model ?: return true
        val cell = min(width / (scene.width + 0.6f), height / (scene.height + 0.8f))
        val left = (width - cell * scene.width) / 2f
        val top = (height - cell * scene.height) / 2f
        val col = ((event.x - left) / cell).toInt()
        val row = ((event.y - top) / cell).toInt()
        if (col in 0 until scene.width && row in 0 until scene.height) {
            listener?.invoke(col, row)
        }
        return true
    }

    private fun drawContent(canvas: Canvas, cell: HiddenCatsModel.Cell, cx: Float, cy: Float, size: Float) {
        paint.style = Paint.Style.FILL
        when (cell) {
            HiddenCatsModel.Cell.EMPTY -> {
                paint.color = Color.rgb(146, 113, 83)
                canvas.drawCircle(cx, cy, size * 0.05f, paint)
            }
            HiddenCatsModel.Cell.PROP -> {
                paint.color = Color.rgb(100, 132, 117)
                rect.set(cx - size * 0.2f, cy - size * 0.18f, cx + size * 0.2f, cy + size * 0.18f)
                canvas.drawRoundRect(rect, 7f, 7f, paint)
            }
            HiddenCatsModel.Cell.CAT -> {
                paint.color = Color.rgb(88, 78, 67)
                canvas.drawCircle(cx, cy, size * 0.11f, paint)
            }
            HiddenCatsModel.Cell.FOUND -> {
                paint.color = Color.rgb(60, 62, 70)
                canvas.drawCircle(cx, cy, size * 0.2f, paint)
                paint.color = Color.rgb(248, 232, 187)
                canvas.drawCircle(cx - size * 0.07f, cy - size * 0.02f, size * 0.035f, paint)
                canvas.drawCircle(cx + size * 0.07f, cy - size * 0.02f, size * 0.035f, paint)
            }
            HiddenCatsModel.Cell.MARKED -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = Color.rgb(196, 87, 70)
                canvas.drawCircle(cx, cy, size * 0.28f, paint)
            }
        }
    }
}
