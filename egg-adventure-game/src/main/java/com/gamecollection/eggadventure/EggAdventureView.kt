package com.gamecollection.eggadventure

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class EggAdventureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var model: EggAdventureModel? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    private var cellSize = 0f
    private var left = 0f
    private var top = 0f

    fun setModel(model: EggAdventureModel) {
        this.model = model
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = model ?: return
        canvas.drawColor(Color.rgb(248, 241, 218))
        setupGrid()
        drawWorld(canvas, current)
        drawPlayer(canvas, current)
        if (current.completed) drawBanner(canvas, "通关")
        if (current.failed) drawBanner(canvas, "失败")
    }

    private fun setupGrid() {
        cellSize = min(width / 8.8f, height / 6.8f)
        left = (width - cellSize * EggAdventureModel.WIDTH) / 2f
        top = (height - cellSize * EggAdventureModel.HEIGHT) / 2f
    }

    private fun drawWorld(canvas: Canvas, model: EggAdventureModel) {
        for (row in 0 until EggAdventureModel.HEIGHT) {
            for (col in 0 until EggAdventureModel.WIDTH) {
                val rect = rect(row, col)
                when (model.tileAt(row, col)) {
                    EggAdventureModel.Tile.GROUND -> {
                        paint.color = Color.rgb(125, 90, 58)
                        canvas.drawRoundRect(rect, 8f, 8f, paint)
                    }
                    EggAdventureModel.Tile.KEY -> {
                        paint.color = Color.rgb(242, 184, 91)
                        canvas.drawCircle(rect.centerX(), rect.centerY(), cellSize * 0.18f, paint)
                    }
                    EggAdventureModel.Tile.DOOR -> {
                        paint.color = Color.rgb(82, 91, 96)
                        canvas.drawRoundRect(rect, 10f, 10f, paint)
                        paint.color = Color.rgb(242, 184, 91)
                        canvas.drawCircle(rect.centerX() + cellSize * 0.16f, rect.centerY(), cellSize * 0.04f, paint)
                    }
                    EggAdventureModel.Tile.BUTTON -> {
                        paint.color = Color.rgb(47, 111, 115)
                        canvas.drawOval(rect.left + 8f, rect.centerY(), rect.right - 8f, rect.bottom - 8f, paint)
                    }
                    EggAdventureModel.Tile.BRIDGE -> {
                        paint.color = Color.rgb(180, 132, 74)
                        canvas.drawRect(rect.left, rect.centerY(), rect.right, rect.bottom, paint)
                    }
                    EggAdventureModel.Tile.SPIKE -> {
                        paint.color = Color.rgb(226, 93, 72)
                        val path = android.graphics.Path()
                        path.moveTo(rect.centerX(), rect.top + 8f)
                        path.lineTo(rect.right - 8f, rect.bottom - 8f)
                        path.lineTo(rect.left + 8f, rect.bottom - 8f)
                        path.close()
                        canvas.drawPath(path, paint)
                    }
                    EggAdventureModel.Tile.EMPTY -> Unit
                }
            }
        }
    }

    private fun drawPlayer(canvas: Canvas, model: EggAdventureModel) {
        val rect = rect(model.player.row, model.player.col)
        paint.color = Color.rgb(255, 247, 221)
        canvas.drawOval(rect.left + 8f, rect.top + 5f, rect.right - 8f, rect.bottom - 5f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.rgb(61, 43, 31)
        canvas.drawOval(rect.left + 8f, rect.top + 5f, rect.right - 8f, rect.bottom - 5f, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawBanner(canvas: Canvas, text: String) {
        paint.color = Color.argb(210, 255, 250, 232)
        canvas.drawRoundRect(width * 0.18f, height * 0.36f, width * 0.82f, height * 0.50f, 22f, 22f, paint)
        textPaint.textSize = 36f
        textPaint.color = Color.rgb(61, 43, 31)
        canvas.drawText(text, width / 2f, height * 0.44f, textPaint)
    }

    private fun rect(row: Int, col: Int): RectF {
        return RectF(left + col * cellSize + 3f, top + row * cellSize + 3f, left + (col + 1) * cellSize - 3f, top + (row + 1) * cellSize - 3f)
    }
}
