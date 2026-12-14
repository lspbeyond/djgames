package com.gamecollection.sandodyssey

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class SandOdysseyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private var snapshot = SandOdysseyModel().snapshot()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    fun setSnapshot(snapshot: SandOdysseyModel.Snapshot) {
        this.snapshot = snapshot
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, height.toFloat(), Color.rgb(247, 210, 142), Color.rgb(244, 167, 80), android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.color = Color.rgb(219, 151, 67)
        val ground = height * 0.68f
        val path = android.graphics.Path().apply {
            moveTo(0f, ground)
            cubicTo(width * 0.25f, ground - 100f, width * 0.5f, ground + 70f, width.toFloat(), ground - 50f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        canvas.drawPath(path, paint)
        val riderX = width * 0.35f
        val riderY = ground - snapshot.altitude * 5f
        canvas.save()
        canvas.rotate(snapshot.rotation.toFloat(), riderX, riderY)
        paint.color = Color.rgb(47, 79, 95)
        canvas.drawCircle(riderX, riderY - 22f, 18f, paint)
        canvas.drawRoundRect(riderX - 46f, riderY + 12f, riderX + 52f, riderY + 23f, 10f, 10f, paint)
        canvas.restore()
        textPaint.textSize = 32f
        textPaint.color = Color.rgb(47, 79, 95)
        canvas.drawText("距离 ${snapshot.distance}/${SandOdysseyModel.FINISH_DISTANCE}  星光 ${snapshot.coins}", width / 2f, 50f, textPaint)
    }
}
