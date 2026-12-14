package com.gamecollection.gardenguard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class GardenGuardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var model: GardenGuardModel? = null
    private var listener: OnSlotClickListener? = null
    private val slotBounds = mutableMapOf<Int, RectF>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    private var cellSize = 0f
    private var left = 0f
    private var top = 0f

    fun setModel(model: GardenGuardModel) {
        this.model = model
        invalidate()
    }

    fun setOnSlotClickListener(listener: OnSlotClickListener) {
        this.listener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val slot = slotBounds.entries.firstOrNull { it.value.contains(event.x, event.y) }?.key ?: return true
        listener?.onSlotClicked(slot)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = model ?: return
        canvas.drawColor(Color.rgb(232, 245, 216))
        setupGrid()
        drawGrid(canvas)
        drawPath(canvas, current)
        drawSlots(canvas, current)
        drawEnemies(canvas, current)
        drawCarrot(canvas)
    }

    private fun setupGrid() {
        cellSize = min(width / 8.8f, height / 7.1f)
        left = (width - cellSize * 8) / 2f
        top = (height - cellSize * 6) / 2f
    }

    private fun drawGrid(canvas: Canvas) {
        paint.color = Color.rgb(208, 229, 190)
        for (r in 0..5) {
            for (c in 0..7) {
                canvas.drawRect(left + c * cellSize, top + r * cellSize, left + (c + 1) * cellSize, top + (r + 1) * cellSize, paint)
            }
        }
    }

    private fun drawPath(canvas: Canvas, model: GardenGuardModel) {
        paint.color = Color.rgb(187, 148, 91)
        paint.strokeWidth = cellSize * 0.46f
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until model.path.lastIndex) {
            val a = center(model.path[i])
            val b = center(model.path[i + 1])
            canvas.drawLine(a.first, a.second, b.first, b.second, paint)
        }
    }

    private fun drawSlots(canvas: Canvas, model: GardenGuardModel) {
        slotBounds.clear()
        model.slots.forEachIndexed { index, point ->
            val center = center(point)
            val rect = RectF(center.first - cellSize * 0.36f, center.second - cellSize * 0.36f, center.first + cellSize * 0.36f, center.second + cellSize * 0.36f)
            slotBounds[index] = rect
            val tower = model.towers[index]
            paint.color = if (tower == null) Color.argb(150, 255, 255, 255) else Color.rgb(47, 111, 115)
            canvas.drawRoundRect(rect, 12f, 12f, paint)
            textPaint.textSize = cellSize * 0.34f
            textPaint.color = if (tower == null) Color.rgb(84, 91, 98) else Color.WHITE
            canvas.drawText(tower?.level?.toString() ?: "+", rect.centerX(), rect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
        }
    }

    private fun drawEnemies(canvas: Canvas, model: GardenGuardModel) {
        model.enemies.forEach {
            val center = center(model.path[it.pathIndex])
            paint.color = Color.rgb(170, 72, 57)
            canvas.drawCircle(center.first, center.second, cellSize * 0.23f, paint)
            textPaint.textSize = cellSize * 0.22f
            textPaint.color = Color.WHITE
            canvas.drawText(it.hp.toString(), center.first, center.second - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
        }
    }

    private fun drawCarrot(canvas: Canvas) {
        val end = center(GardenGuardModel.Point(4, 7))
        paint.color = Color.rgb(242, 140, 40)
        canvas.drawOval(end.first - cellSize * 0.25f, end.second - cellSize * 0.32f, end.first + cellSize * 0.25f, end.second + cellSize * 0.32f, paint)
        paint.color = Color.rgb(76, 175, 80)
        canvas.drawCircle(end.first, end.second - cellSize * 0.38f, cellSize * 0.16f, paint)
    }

    private fun center(point: GardenGuardModel.Point): Pair<Float, Float> {
        return left + point.col * cellSize + cellSize / 2f to top + point.row * cellSize + cellSize / 2f
    }

    fun interface OnSlotClickListener {
        fun onSlotClicked(slot: Int)
    }
}
