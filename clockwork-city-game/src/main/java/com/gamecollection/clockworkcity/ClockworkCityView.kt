package com.gamecollection.clockworkcity

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class ClockworkCityView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var state: ClockworkCityModel.State? = null
    private var listener: OnHotspotClickListener? = null
    private val hotspots = mutableMapOf<ClockworkCityModel.Hotspot, RectF>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 30f
        color = Color.rgb(38, 50, 56)
    }

    fun setState(state: ClockworkCityModel.State) {
        this.state = state
        invalidate()
    }

    fun setOnHotspotClickListener(listener: OnHotspotClickListener) {
        this.listener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val hotspot = hotspots.entries.firstOrNull { it.value.contains(event.x, event.y) }?.key ?: return true
        listener?.onHotspotClicked(hotspot)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = state ?: return
        hotspots.clear()
        drawBackground(canvas, current.room)
        when (current.room) {
            ClockworkCityModel.Room.ALLEY -> drawAlley(canvas, current)
            ClockworkCityModel.Room.WORKSHOP -> drawWorkshop(canvas, current)
            ClockworkCityModel.Room.TOWER -> drawTower(canvas, current)
        }
        drawInventory(canvas, current)
        if (current.completed) drawCompletion(canvas)
    }

    private fun drawBackground(canvas: Canvas, room: ClockworkCityModel.Room) {
        val top = when (room) {
            ClockworkCityModel.Room.ALLEY -> Color.rgb(225, 213, 194)
            ClockworkCityModel.Room.WORKSHOP -> Color.rgb(210, 201, 188)
            ClockworkCityModel.Room.TOWER -> Color.rgb(211, 225, 226)
        }
        val bottom = when (room) {
            ClockworkCityModel.Room.ALLEY -> Color.rgb(155, 123, 88)
            ClockworkCityModel.Room.WORKSHOP -> Color.rgb(97, 89, 82)
            ClockworkCityModel.Room.TOWER -> Color.rgb(82, 108, 124)
        }
        paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, height.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    private fun drawAlley(canvas: Canvas, state: ClockworkCityModel.State) {
        drawFactory(canvas, width * 0.18f, height * 0.28f, width * 0.45f, height * 0.72f)
        drawFactory(canvas, width * 0.56f, height * 0.18f, width * 0.86f, height * 0.72f)
        addHotspot(canvas, ClockworkCityModel.Hotspot.CRANK_BOX, width * 0.16f, height * 0.70f, width * 0.36f, height * 0.84f, if (ClockworkCityModel.Item.CRANK in state.inventory) "空箱" else "零件箱")
        addHotspot(canvas, ClockworkCityModel.Hotspot.WORKSHOP_DOOR, width * 0.55f, height * 0.48f, width * 0.82f, height * 0.82f, "工坊门")
    }

    private fun drawWorkshop(canvas: Canvas, state: ClockworkCityModel.State) {
        drawGear(canvas, width * 0.28f, height * 0.42f, 74f, Color.rgb(201, 141, 78))
        drawGear(canvas, width * 0.62f, height * 0.34f, 56f, Color.rgb(82, 91, 96))
        addHotspot(canvas, ClockworkCityModel.Hotspot.GEAR_PILE, width * 0.10f, height * 0.54f, width * 0.36f, height * 0.78f, if (ClockworkCityModel.Item.GEAR in state.inventory) "齿轮堆" else "齿轮")
        addHotspot(canvas, ClockworkCityModel.Hotspot.OIL_CAN, width * 0.38f, height * 0.62f, width * 0.58f, height * 0.82f, if (ClockworkCityModel.Item.OIL in state.inventory) "空油壶" else "机油")
        addHotspot(canvas, ClockworkCityModel.Hotspot.DARK_SHELF, width * 0.62f, height * 0.54f, width * 0.88f, height * 0.78f, if (ClockworkCityModel.Item.LAMP in state.inventory) "暗格" else "卡住的架子")
        addHotspot(canvas, ClockworkCityModel.Hotspot.LIFT_ENGINE, width * 0.16f, height * 0.18f, width * 0.42f, height * 0.38f, if (state.liftRepaired) "升降机已修" else "升降机")
        addHotspot(canvas, ClockworkCityModel.Hotspot.TOWER_LIFT, width * 0.58f, height * 0.18f, width * 0.88f, height * 0.40f, "去钟塔")
        addHotspot(canvas, ClockworkCityModel.Hotspot.BACK, width * 0.04f, height * 0.84f, width * 0.24f, height * 0.96f, "返回")
    }

    private fun drawTower(canvas: Canvas, state: ClockworkCityModel.State) {
        drawGear(canvas, width * 0.50f, height * 0.25f, 110f, Color.rgb(73, 91, 104))
        addHotspot(canvas, ClockworkCityModel.Hotspot.LAMP_SOCKET, width * 0.16f, height * 0.20f, width * 0.42f, height * 0.42f, if (state.lampInstalled) "灯已亮" else "灯座")
        addHotspot(canvas, ClockworkCityModel.Hotspot.CONTROL_PANEL, width * 0.46f, height * 0.52f, width * 0.86f, height * 0.80f, "控制台 ${state.panelProgress.joinToString("-")}")
        addHotspot(canvas, ClockworkCityModel.Hotspot.BACK, width * 0.04f, height * 0.84f, width * 0.24f, height * 0.96f, "返回")
    }

    private fun drawInventory(canvas: Canvas, state: ClockworkCityModel.State) {
        paint.color = Color.argb(190, 255, 248, 230)
        canvas.drawRoundRect(20f, 18f, width - 20f, 86f, 18f, 18f, paint)
        val items = if (state.inventory.isEmpty()) "背包：空" else "背包：" + state.inventory.joinToString(" / ") { it.label }
        textPaint.textSize = 26f
        textPaint.color = Color.rgb(38, 50, 56)
        canvas.drawText(items, width / 2f, 62f, textPaint)
    }

    private fun drawCompletion(canvas: Canvas) {
        paint.color = Color.argb(210, 255, 250, 232)
        canvas.drawRoundRect(width * 0.12f, height * 0.38f, width * 0.88f, height * 0.52f, 24f, 24f, paint)
        textPaint.textSize = 34f
        textPaint.color = Color.rgb(38, 50, 56)
        canvas.drawText("机械城重新亮起", width / 2f, height * 0.46f, textPaint)
    }

    private fun drawFactory(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        paint.color = Color.rgb(78, 89, 96)
        canvas.drawRect(left, top, right, bottom, paint)
        paint.color = Color.rgb(108, 72, 50)
        canvas.drawRect(left + 16f, top - 60f, left + 52f, top, paint)
        paint.color = Color.rgb(246, 186, 88)
        canvas.drawCircle((left + right) / 2f, top + 80f, 26f, paint)
    }

    private fun drawGear(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        paint.color = color
        canvas.drawCircle(cx, cy, radius, paint)
        paint.color = Color.rgb(236, 226, 204)
        canvas.drawCircle(cx, cy, radius * 0.45f, paint)
    }

    private fun addHotspot(canvas: Canvas, hotspot: ClockworkCityModel.Hotspot, left: Float, top: Float, right: Float, bottom: Float, label: String) {
        val rect = RectF(left, top, right, bottom)
        hotspots[hotspot] = rect
        paint.color = Color.argb(165, 255, 248, 230)
        canvas.drawRoundRect(rect, 18f, 18f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.rgb(96, 75, 62)
        canvas.drawRoundRect(rect, 18f, 18f, paint)
        paint.style = Paint.Style.FILL
        textPaint.textSize = 24f
        textPaint.color = Color.rgb(38, 50, 56)
        canvas.drawText(label, rect.centerX(), rect.centerY() + 8f, textPaint)
    }

    fun interface OnHotspotClickListener {
        fun onHotspotClicked(hotspot: ClockworkCityModel.Hotspot)
    }
}
