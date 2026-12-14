package com.gamecollection.illusionvalley

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max

class IllusionValleyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var model: IllusionValleyModel? = null
    private var listener: OnNodeClickListener? = null
    private val nodeBounds = mutableMapOf<Int, RectF>()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(52, 58, 64)
        textAlign = Paint.Align.CENTER
        textSize = 34f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    private val path = Path()

    fun setModel(model: IllusionValleyModel) {
        this.model = model
        invalidate()
    }

    fun setOnNodeClickListener(listener: OnNodeClickListener) {
        this.listener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val tappedId = nodeBounds.entries
            .firstOrNull { it.value.contains(event.x, event.y) }
            ?.key
            ?: return true
        listener?.onNodeClicked(tappedId)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = model ?: return
        drawBackground(canvas)
        nodeBounds.clear()

        current.openBridges().forEach { bridge ->
            drawBridge(canvas, current, bridge)
        }

        current.currentLevel.nodes
            .sortedWith(compareBy<IllusionValleyModel.Node> { it.gridY + it.gridX }.thenBy { it.height })
            .forEach { node ->
                drawNode(canvas, current, node)
            }

        drawPlayer(canvas, current)
        if (current.completed) {
            drawCompletedOverlay(canvas, current.isLastLevelComplete())
        }
    }

    private fun drawBackground(canvas: Canvas) {
        canvas.drawColor(Color.rgb(248, 241, 226))
        paint.shader = android.graphics.LinearGradient(
            0f,
            0f,
            0f,
            height.toFloat(),
            Color.rgb(248, 241, 226),
            Color.rgb(215, 231, 224),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    private fun drawBridge(canvas: Canvas, model: IllusionValleyModel, bridge: IllusionValleyModel.Bridge) {
        val start = project(model.nodeById(bridge.a))
        val end = project(model.nodeById(bridge.b))
        paint.color = if (bridge.illusionOnly) Color.rgb(232, 111, 81) else Color.rgb(75, 123, 126)
        paint.strokeWidth = tileSize() * 0.22f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
        paint.color = Color.argb(95, 255, 255, 255)
        paint.strokeWidth = tileSize() * 0.07f
        canvas.drawLine(start.x, start.y - 3f, end.x, end.y - 3f, paint)
    }

    private fun drawNode(canvas: Canvas, model: IllusionValleyModel, node: IllusionValleyModel.Node) {
        val center = project(node)
        val size = tileSize()
        val top = diamond(center.x, center.y, size)
        val depth = size * (0.34f + node.height * 0.06f)

        path.reset()
        path.moveTo(center.x - size, center.y)
        path.lineTo(center.x, center.y + size * 0.52f)
        path.lineTo(center.x, center.y + size * 0.52f + depth)
        path.lineTo(center.x - size, center.y + depth)
        path.close()
        paint.color = Color.rgb(196, 92, 83)
        canvas.drawPath(path, paint)

        path.reset()
        path.moveTo(center.x + size, center.y)
        path.lineTo(center.x, center.y + size * 0.52f)
        path.lineTo(center.x, center.y + size * 0.52f + depth)
        path.lineTo(center.x + size, center.y + depth)
        path.close()
        paint.color = Color.rgb(229, 158, 80)
        canvas.drawPath(path, paint)

        paint.color = when (node.kind) {
            IllusionValleyModel.NodeKind.START -> Color.rgb(89, 150, 132)
            IllusionValleyModel.NodeKind.SWITCH -> Color.rgb(238, 184, 89)
            IllusionValleyModel.NodeKind.GOAL -> Color.rgb(87, 105, 153)
            IllusionValleyModel.NodeKind.NORMAL -> Color.rgb(244, 232, 202)
        }
        canvas.drawPath(top, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.argb(120, 58, 58, 58)
        canvas.drawPath(top, paint)
        paint.style = Paint.Style.FILL

        if (node.kind == IllusionValleyModel.NodeKind.SWITCH) {
            paint.color = Color.rgb(66, 75, 84)
            canvas.drawCircle(center.x, center.y, size * 0.18f, paint)
        } else if (node.kind == IllusionValleyModel.NodeKind.GOAL) {
            paint.color = Color.WHITE
            canvas.drawCircle(center.x, center.y, size * 0.22f, paint)
        }

        nodeBounds[node.id] = RectF(center.x - size, center.y - size * 0.7f, center.x + size, center.y + size * 0.9f)
    }

    private fun drawPlayer(canvas: Canvas, model: IllusionValleyModel) {
        val center = project(model.nodeById(model.playerNodeId))
        val size = tileSize()
        paint.color = Color.rgb(48, 52, 63)
        canvas.drawOval(
            center.x - size * 0.16f,
            center.y - size * 0.68f,
            center.x + size * 0.16f,
            center.y - size * 0.22f,
            paint
        )
        paint.color = Color.rgb(255, 250, 232)
        canvas.drawCircle(center.x, center.y - size * 0.74f, size * 0.18f, paint)
    }

    private fun drawCompletedOverlay(canvas: Canvas, allDone: Boolean) {
        paint.color = Color.argb(175, 255, 250, 238)
        canvas.drawRoundRect(
            width * 0.14f,
            height * 0.35f,
            width * 0.86f,
            height * 0.51f,
            22f,
            22f,
            paint
        )
        canvas.drawText(if (allDone) "幻境全部走通" else "本关完成", width / 2f, height * 0.445f, textPaint)
    }

    private fun project(node: IllusionValleyModel.Node): PointF {
        val size = tileSize()
        val centerX = width / 2f
        val centerY = height * 0.36f
        val x = centerX + (node.gridX - node.gridY) * size * 0.88f
        val y = centerY + (node.gridX + node.gridY) * size * 0.43f - node.height * size * 0.42f
        return PointF(x, y)
    }

    private fun tileSize(): Float {
        return max(42f, width / 12.5f)
    }

    private fun diamond(cx: Float, cy: Float, size: Float): Path {
        val p = Path()
        p.moveTo(cx, cy - size * 0.54f)
        p.lineTo(cx + size, cy)
        p.lineTo(cx, cy + size * 0.54f)
        p.lineTo(cx - size, cy)
        p.close()
        return p
    }

    fun interface OnNodeClickListener {
        fun onNodeClicked(nodeId: Int)
    }
}
