package com.gamecollection.farmtown

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.min

class FarmTownView(context: Context) : View(context) {
    private var model: FarmTownModel? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    fun setModel(model: FarmTownModel) {
        this.model = model
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val farm = model ?: return
        canvas.drawColor(Color.rgb(29, 50, 45))
        val cell = min(width / (farm.width + 1f), height / (farm.height + 1.8f))
        val left = (width - cell * farm.width) / 2f
        val top = cell * 0.65f
        paint.style = Paint.Style.FILL

        for (row in 0 until farm.height) {
            for (col in 0 until farm.width) {
                val plot = farm.plotAt(col, row)
                val x0 = left + col * cell
                val y0 = top + row * cell
                rect.set(x0 + 5f, y0 + 5f, x0 + cell - 5f, y0 + cell - 5f)
                paint.color = when (plot.state) {
                    FarmTownModel.PlotState.GRASS -> Color.rgb(68, 132, 74)
                    FarmTownModel.PlotState.TILLED -> Color.rgb(118, 81, 50)
                    FarmTownModel.PlotState.SEEDED -> Color.rgb(92, 91, 50)
                    FarmTownModel.PlotState.WATERED -> Color.rgb(76, 96, 97)
                    FarmTownModel.PlotState.READY -> Color.rgb(218, 179, 72)
                }
                canvas.drawRoundRect(rect, 8f, 8f, paint)
                if (plot.state == FarmTownModel.PlotState.SEEDED || plot.state == FarmTownModel.PlotState.WATERED || plot.state == FarmTownModel.PlotState.READY) {
                    paint.color = if (plot.state == FarmTownModel.PlotState.READY) Color.rgb(255, 230, 120) else Color.rgb(126, 207, 105)
                    canvas.drawCircle(x0 + cell / 2f, y0 + cell / 2f, cell * 0.16f + plot.growth * 5f, paint)
                }
            }
        }

        paint.color = Color.rgb(48, 65, 82)
        val px = left + farm.x * cell + cell / 2f
        val py = top + farm.y * cell + cell / 2f
        canvas.drawCircle(px, py, cell * 0.22f, paint)
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = cell * 0.22f
        canvas.drawText("农", px, py + cell * 0.08f, paint)
    }
}
