package com.gamecollection.duoillusion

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
import kotlin.math.max

class DuoIllusionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var model: DuoIllusionModel? = null
    private var listener: OnNodeClickListener? = null
    private val nodeBounds = mutableMapOf<Int, RectF>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(43, 48, 58)
        textAlign = Paint.Align.CENTER
        textSize = 34f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }

    fun setModel(model: DuoIllusionModel) {
        this.model = model
        invalidate()
    }

    fun setOnNodeClickListener(listener: OnNodeClickListener) {
        this.listener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val nodeId = nodeBounds.entries.firstOrNull { it.value.contains(event.x, event.y) }?.key ?: return true
        listener?.onNodeClicked(nodeId)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = model ?: return
        drawBackground(canvas)
        nodeBounds.clear()
        current.openBridges().forEach { drawBridge(canvas, current, it) }
        current.currentLevel.nodes
            .sortedWith(compareBy<DuoIllusionModel.Node> { it.gridX + it.gridY }.thenBy { it.height })
            .forEach { drawNode(canvas, it) }
        drawActor(canvas, current, DuoIllusionModel.Actor.GUIDE)
        drawActor(canvas, current, DuoIllusionModel.Actor.SPARK)
        if (current.completed) {
            drawCompleted(canvas, current.isLastLevelComplete())
        }
    }

    private fun drawBackground(canvas: Canvas) {
        paint.shader = android.graphics.LinearGradient(
            0f,
            0f,
            0f,
            height.toFloat(),
            Color.rgb(237, 246, 239),
            Color.rgb(246, 226, 206),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    private fun drawBridge(canvas: Canvas, model: DuoIllusionModel, bridge: DuoIllusionModel.Bridge) {
        val start = project(model.nodeById(bridge.a))
        val end = project(model.nodeById(bridge.b))
        paint.color = when (bridge.requirement) {
            DuoIllusionModel.Requirement.NONE -> Color.rgb(91, 124, 153)
            DuoIllusionModel.Requirement.GUIDE_SWITCH -> Color.rgb(217, 93, 89)
            DuoIllusionModel.Requirement.SPARK_SWITCH -> Color.rgb(88, 160, 128)
            DuoIllusionModel.Requirement.BOTH_SWITCHES -> Color.rgb(124, 94, 173)
        }
        paint.strokeWidth = tileSize() * 0.2f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
        paint.color = Color.argb(110, 255, 255, 255)
        paint.strokeWidth = tileSize() * 0.055f
        canvas.drawLine(start.x, start.y - 3f, end.x, end.y - 3f, paint)
    }

    private fun drawNode(canvas: Canvas, node: DuoIllusionModel.Node) {
        val center = project(node)
        val size = tileSize()
        val depth = size * (0.32f + node.height * 0.07f)
        val top = diamond(center.x, center.y, size)
        val side = Path()

        side.moveTo(center.x - size, center.y)
        side.lineTo(center.x, center.y + size * 0.52f)
        side.lineTo(center.x, center.y + size * 0.52f + depth)
        side.lineTo(center.x - size, center.y + depth)
        side.close()
        paint.color = Color.rgb(204, 112, 94)
        canvas.drawPath(side, paint)

        side.reset()
        side.moveTo(center.x + size, center.y)
        side.lineTo(center.x, center.y + size * 0.52f)
        side.lineTo(center.x, center.y + size * 0.52f + depth)
        side.lineTo(center.x + size, center.y + depth)
        side.close()
        paint.color = Color.rgb(238, 179, 95)
        canvas.drawPath(side, paint)

        paint.color = when (node.kind) {
            DuoIllusionModel.NodeKind.SWITCH_GUIDE -> Color.rgb(232, 129, 119)
            DuoIllusionModel.NodeKind.SWITCH_SPARK -> Color.rgb(113, 180, 143)
            DuoIllusionModel.NodeKind.GOAL_GUIDE -> Color.rgb(96, 119, 163)
            DuoIllusionModel.NodeKind.GOAL_SPARK -> Color.rgb(128, 91, 163)
            DuoIllusionModel.NodeKind.START_GUIDE,
            DuoIllusionModel.NodeKind.START_SPARK,
            DuoIllusionModel.NodeKind.NORMAL -> Color.rgb(247, 237, 211)
        }
        canvas.drawPath(top, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.argb(105, 45, 52, 58)
        canvas.drawPath(top, paint)
        paint.style = Paint.Style.FILL

        if (node.kind == DuoIllusionModel.NodeKind.SWITCH_GUIDE || node.kind == DuoIllusionModel.NodeKind.SWITCH_SPARK) {
            paint.color = Color.rgb(45, 52, 58)
            canvas.drawCircle(center.x, center.y, size * 0.16f, paint)
        }
        nodeBounds[node.id] = RectF(center.x - size, center.y - size * 0.7f, center.x + size, center.y + size * 0.9f)
    }

    private fun drawActor(canvas: Canvas, model: DuoIllusionModel, actor: DuoIllusionModel.Actor) {
        val center = project(model.nodeById(model.actorNode(actor)))
        val size = tileSize()
        val selected = model.selectedActor == actor
        paint.color = if (actor == DuoIllusionModel.Actor.GUIDE) Color.rgb(255, 250, 237) else Color.rgb(41, 50, 65)
        canvas.drawCircle(center.x, center.y - size * 0.56f, size * if (selected) 0.25f else 0.21f, paint)
        paint.color = if (actor == DuoIllusionModel.Actor.GUIDE) Color.rgb(43, 48, 58) else Color.rgb(255, 246, 210)
        canvas.drawOval(center.x - size * 0.14f, center.y - size * 0.45f, center.x + size * 0.14f, center.y - size * 0.12f, paint)
        if (selected) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = Color.rgb(49, 118, 122)
            canvas.drawCircle(center.x, center.y - size * 0.48f, size * 0.34f, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawCompleted(canvas: Canvas, allDone: Boolean) {
        paint.color = Color.argb(180, 255, 250, 238)
        canvas.drawRoundRect(width * 0.12f, height * 0.36f, width * 0.88f, height * 0.51f, 22f, 22f, paint)
        canvas.drawText(if (allDone) "双影旅程完成" else "本关完成", width / 2f, height * 0.445f, textPaint)
    }

    private fun project(node: DuoIllusionModel.Node): PointF {
        val size = tileSize()
        val centerX = width / 2f
        val centerY = height * 0.32f
        return PointF(
            centerX + (node.gridX - node.gridY) * size * 0.82f,
            centerY + (node.gridX + node.gridY) * size * 0.42f - node.height * size * 0.42f
        )
    }

    private fun tileSize(): Float = max(40f, width / 13.5f)

    private fun diamond(cx: Float, cy: Float, size: Float): Path {
        return Path().apply {
            moveTo(cx, cy - size * 0.54f)
            lineTo(cx + size, cy)
            lineTo(cx, cy + size * 0.54f)
            lineTo(cx - size, cy)
            close()
        }
    }

    fun interface OnNodeClickListener {
        fun onNodeClicked(nodeId: Int)
    }
}
