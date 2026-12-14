package com.gamecollection.linkmatch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class LinkMatchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var model: LinkMatchModel? = null
    private var listener: OnTileClickListener? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    private val boardRect = RectF()
    private var cellSize = 0f
    private val palette = intArrayOf(
        Color.rgb(231, 111, 81),
        Color.rgb(244, 162, 97),
        Color.rgb(233, 196, 106),
        Color.rgb(42, 157, 143),
        Color.rgb(38, 70, 83),
        Color.rgb(109, 104, 117),
        Color.rgb(181, 131, 141),
        Color.rgb(83, 144, 217),
        Color.rgb(128, 185, 24),
        Color.rgb(255, 183, 3),
        Color.rgb(142, 202, 230),
        Color.rgb(188, 108, 37)
    )

    fun setModel(model: LinkMatchModel) {
        this.model = model
        invalidate()
    }

    fun setOnTileClickListener(listener: OnTileClickListener) {
        this.listener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP || !boardRect.contains(event.x, event.y)) return true
        val col = ((event.x - boardRect.left) / cellSize).toInt().coerceIn(0, LinkMatchModel.WIDTH - 1)
        val row = ((event.y - boardRect.top) / cellSize).toInt().coerceIn(0, LinkMatchModel.HEIGHT - 1)
        listener?.onTileClicked(row, col)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = model ?: return
        canvas.drawColor(Color.rgb(243, 247, 232))
        setupBoard(current)
        drawTiles(canvas, current)
        drawPath(canvas, current)
    }

    private fun setupBoard(model: LinkMatchModel) {
        val maxWidth = width * 0.94f
        val maxHeight = height * 0.88f
        cellSize = min(maxWidth / model.width, maxHeight / model.height)
        val boardWidth = cellSize * model.width
        val boardHeight = cellSize * model.height
        boardRect.set((width - boardWidth) / 2f, (height - boardHeight) / 2f, (width + boardWidth) / 2f, (height + boardHeight) / 2f)
    }

    private fun drawTiles(canvas: Canvas, model: LinkMatchModel) {
        for (row in 0 until model.height) {
            for (col in 0 until model.width) {
                val value = model.valueAt(row, col)
                val left = boardRect.left + col * cellSize
                val top = boardRect.top + row * cellSize
                val rect = RectF(left + 5f, top + 5f, left + cellSize - 5f, top + cellSize - 5f)
                paint.color = Color.rgb(255, 252, 240)
                canvas.drawRoundRect(rect, 12f, 12f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = if (model.selected == LinkMatchModel.Cell(row, col)) 5f else 2f
                paint.color = if (model.selected == LinkMatchModel.Cell(row, col)) Color.rgb(231, 111, 81) else Color.rgb(126, 137, 128)
                canvas.drawRoundRect(rect, 12f, 12f, paint)
                paint.style = Paint.Style.FILL
                if (value != 0) {
                    paint.color = palette[(value - 1) % palette.size]
                    canvas.drawCircle(rect.centerX(), rect.centerY(), cellSize * 0.22f, paint)
                    textPaint.textSize = cellSize * 0.34f
                    textPaint.color = Color.WHITE
                    val baseline = rect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f
                    canvas.drawText(value.toString(), rect.centerX(), baseline, textPaint)
                }
            }
        }
    }

    private fun drawPath(canvas: Canvas, model: LinkMatchModel) {
        val path = model.lastPath ?: return
        if (path.points.size < 2) return
        paint.color = Color.rgb(226, 93, 72)
        paint.strokeWidth = 7f
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until path.points.lastIndex) {
            val a = centerOf(path.points[i])
            val b = centerOf(path.points[i + 1])
            canvas.drawLine(a.first, a.second, b.first, b.second, paint)
        }
    }

    private fun centerOf(cell: LinkMatchModel.Cell): Pair<Float, Float> {
        return boardRect.left + cell.col * cellSize + cellSize / 2f to
            boardRect.top + cell.row * cellSize + cellSize / 2f
    }

    fun interface OnTileClickListener {
        fun onTileClicked(row: Int, col: Int)
    }
}
