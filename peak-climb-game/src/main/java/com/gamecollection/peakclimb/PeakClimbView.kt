package com.gamecollection.peakclimb

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class PeakClimbView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) : View(context, attrs, defStyleAttr) {
    private var model: PeakClimbModel? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    fun setModel(model: PeakClimbModel) { this.model = model; invalidate() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val m = model ?: return
        canvas.drawColor(Color.rgb(234, 243, 246))
        paint.color = Color.rgb(141, 122, 104)
        val mountain = android.graphics.Path().apply {
            moveTo(0f, height.toFloat())
            lineTo(width * 0.35f, height * 0.20f)
            lineTo(width * 0.62f, height * 0.55f)
            lineTo(width.toFloat(), height * 0.10f)
            lineTo(width.toFloat(), height.toFloat())
            close()
        }
        canvas.drawPath(mountain, paint)
        val baseY = height * 0.86f
        val scale = height * 0.006f
        m.anchors.forEachIndexed { i, a ->
            val x = width / 2f + a.x * width * 0.12f
            val y = baseY - a.height * scale
            paint.color = if (i <= m.snapshot().anchorIndex) Color.rgb(226, 93, 72) else Color.rgb(255, 247, 221)
            canvas.drawCircle(x, y, 14f, paint)
        }
        val a = m.anchors[m.snapshot().anchorIndex]
        val x = width / 2f + a.x * width * 0.12f
        val y = baseY - a.height * scale
        paint.color = Color.rgb(47, 49, 54)
        canvas.drawCircle(x, y + 28f, 22f, paint)
        textPaint.textSize = 32f
        textPaint.color = Color.rgb(47, 49, 54)
        canvas.drawText("高度 ${m.height}/125  蓄力 ${m.energy}", width / 2f, 50f, textPaint)
    }
}
