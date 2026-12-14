package com.gamecollection.sudoku

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class SudokuView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var model: SudokuModel? = null
    private var listener: OnCellSelectedListener? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 42f
    }
    private val boardRect = RectF()
    private var cellSize = 0f

    fun setModel(model: SudokuModel) {
        this.model = model
        invalidate()
    }

    fun setOnCellSelectedListener(listener: OnCellSelectedListener) {
        this.listener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP || !boardRect.contains(event.x, event.y)) return true
        val col = ((event.x - boardRect.left) / cellSize).toInt().coerceIn(0, 8)
        val row = ((event.y - boardRect.top) / cellSize).toInt().coerceIn(0, 8)
        listener?.onCellSelected(row, col)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sudoku = model ?: return
        canvas.drawColor(Color.rgb(248, 244, 234))
        setupBoard()
        drawCells(canvas, sudoku)
        drawGrid(canvas)
        drawNumbers(canvas, sudoku)
    }

    private fun setupBoard() {
        val boardSize = min(width * 0.92f, height * 0.92f)
        val left = (width - boardSize) / 2f
        val top = (height - boardSize) / 2f
        boardRect.set(left, top, left + boardSize, top + boardSize)
        cellSize = boardSize / 9f
    }

    private fun drawCells(canvas: Canvas, sudoku: SudokuModel) {
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawRoundRect(boardRect, 10f, 10f, paint)
        for (row in 0..8) {
            for (col in 0..8) {
                val sameRowOrCol = row == sudoku.selectedRow || col == sudoku.selectedCol
                val selected = row == sudoku.selectedRow && col == sudoku.selectedCol
                paint.color = when {
                    selected -> Color.rgb(199, 229, 226)
                    sudoku.isWrong(row, col) -> Color.rgb(255, 218, 214)
                    sameRowOrCol -> Color.rgb(235, 242, 241)
                    else -> Color.TRANSPARENT
                }
                if (paint.color != Color.TRANSPARENT) {
                    val left = boardRect.left + col * cellSize
                    val top = boardRect.top + row * cellSize
                    canvas.drawRect(left, top, left + cellSize, top + cellSize, paint)
                }
            }
        }
    }

    private fun drawGrid(canvas: Canvas) {
        paint.style = Paint.Style.STROKE
        for (i in 0..9) {
            paint.color = if (i % 3 == 0) Color.rgb(38, 50, 56) else Color.rgb(160, 170, 176)
            paint.strokeWidth = if (i % 3 == 0) 4f else 1.5f
            val offset = i * cellSize
            canvas.drawLine(boardRect.left + offset, boardRect.top, boardRect.left + offset, boardRect.bottom, paint)
            canvas.drawLine(boardRect.left, boardRect.top + offset, boardRect.right, boardRect.top + offset, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawNumbers(canvas: Canvas, sudoku: SudokuModel) {
        textPaint.textSize = cellSize * 0.56f
        val baselineOffset = (textPaint.descent() + textPaint.ascent()) / 2f
        for (row in 0..8) {
            for (col in 0..8) {
                val value = sudoku.valueAt(row, col)
                if (value == 0) continue
                textPaint.color = when {
                    sudoku.isWrong(row, col) -> Color.rgb(200, 61, 51)
                    sudoku.isFixed(row, col) -> Color.rgb(38, 50, 56)
                    else -> Color.rgb(47, 111, 115)
                }
                canvas.drawText(
                    value.toString(),
                    boardRect.left + col * cellSize + cellSize / 2f,
                    boardRect.top + row * cellSize + cellSize / 2f - baselineOffset,
                    textPaint
                )
            }
        }
    }

    fun interface OnCellSelectedListener {
        fun onCellSelected(row: Int, col: Int)
    }
}
