package com.gamecollection.rollinglane

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.max
import kotlin.math.min

class RollingLaneView(context: Context) : View(context) {
    private var model: RollingLaneModel? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    fun setModel(model: RollingLaneModel) {
        this.model = model
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val game = model ?: return
        canvas.drawColor(Color.rgb(17, 25, 37))
        val centerX = width / 2f
        val horizonY = height * 0.14f
        val bottomY = height * 0.92f
        val rowsVisible = 8
        val laneWidthNear = width * 0.15f
        val laneWidthFar = width * 0.035f

        for (offset in rowsVisible downTo 0) {
            val stepIndex = game.step + offset
            if (stepIndex !in game.track.indices) continue
            val depth0 = offset.toFloat() / (rowsVisible + 1)
            val depth1 = (offset + 1).toFloat() / (rowsVisible + 1)
            val y0 = lerp(bottomY, horizonY, depth0)
            val y1 = lerp(bottomY, horizonY, depth1)
            val width0 = lerp(laneWidthNear, laneWidthFar, depth0)
            val width1 = lerp(laneWidthNear, laneWidthFar, depth1)
            val alpha = (255 - offset * 18).coerceIn(80, 255)

            for (lane in 0 until game.laneCount) {
                val tile = game.tileAt(stepIndex, lane)
                val x0 = centerX + (lane - 2.5f) * width0
                val x1 = centerX + (lane - 1.5f) * width0
                val x2 = centerX + (lane - 1.5f) * width1
                val x3 = centerX + (lane - 2.5f) * width1
                drawTile(canvas, tile, x0, y0, x1, x2, y1, x3, alpha)
            }
        }

        val ballY = bottomY - height * 0.09f
        val ballX = centerX + (game.lane - 2f) * laneWidthNear
        paint.color = if (game.failed) Color.rgb(220, 86, 79) else Color.rgb(82, 173, 255)
        paint.setShadowLayer(18f, 0f, 0f, Color.argb(150, 82, 173, 255))
        canvas.drawCircle(ballX, ballY, max(22f, width * 0.055f), paint)
        paint.clearShadowLayer()

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = max(28f, width * 0.05f)
        paint.color = Color.WHITE
        val flag = if (game.jumpReady) "跳跃已准备" else "保持节奏"
        canvas.drawText(flag, centerX, height * 0.07f, paint)
    }

    private fun drawTile(
        canvas: Canvas,
        tile: RollingLaneModel.Tile,
        x0: Float,
        y0: Float,
        x1: Float,
        x2: Float,
        y1: Float,
        x3: Float,
        alpha: Int
    ) {
        path.reset()
        path.moveTo(x0, y0)
        path.lineTo(x1, y0)
        path.lineTo(x2, y1)
        path.lineTo(x3, y1)
        path.close()
        paint.style = Paint.Style.FILL
        paint.color = when (tile) {
            RollingLaneModel.Tile.ROAD -> Color.argb(alpha, 58, 86, 123)
            RollingLaneModel.Tile.OBSTACLE -> Color.argb(alpha, 194, 69, 84)
            RollingLaneModel.Tile.GAP -> Color.argb(alpha, 7, 12, 20)
            RollingLaneModel.Tile.GEM -> Color.argb(alpha, 56, 141, 150)
            RollingLaneModel.Tile.GOAL -> Color.argb(alpha, 210, 174, 72)
        }
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.argb(min(180, alpha), 180, 205, 230)
        canvas.drawPath(path, paint)

        if (tile == RollingLaneModel.Tile.GEM) {
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(111, 232, 224)
            canvas.drawCircle((x0 + x1 + x2 + x3) / 4f, (y0 + y0 + y1 + y1) / 4f, max(7f, (x1 - x0) * 0.18f), paint)
        }
    }

    private fun lerp(start: Float, end: Float, amount: Float): Float = start + (end - start) * amount
}
