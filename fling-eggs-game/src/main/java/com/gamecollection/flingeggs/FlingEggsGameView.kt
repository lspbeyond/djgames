package com.gamecollection.flingeggs

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.Shader
import android.text.TextPaint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

class FlingEggsGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    var onCardTap: ((Int) -> Unit)? = null
    var onPlayTap: (() -> Unit)? = null
    var onPassTap: (() -> Unit)? = null
    var onHintTap: (() -> Unit)? = null
    var onNewRoundTap: (() -> Unit)? = null
    var onCardMove: ((Int, Int) -> Unit)? = null
    var onHintDismiss: (() -> Unit)? = null
    var onRoundSummaryDismiss: (() -> Unit)? = null
    var onAutoHintToggle: ((Boolean) -> Unit)? = null
    var onHintLinkTap: ((String) -> Unit)? = null

    private var snapshot: GameSnapshot? = null
    private val cardBounds = mutableMapOf<Int, RectF>()
    private val buttonBounds = mutableMapOf<String, RectF>()
    private val popupOverlayBounds = RectF()
    private val popupContentViewport = RectF()
    private var popupTouchKey: String? = null
    private var popupGestureActive = false
    private var popupGestureStartY = 0f
    private var popupGestureLastY = 0f
    private var popupGestureMoved = false
    private var popupScrollY = 0f
    private var maxPopupScrollY = 0f
    private var showNewRoundConfirmation = false
    private var confirmationTouchKey: String? = null
    private var roundSummaryTouchActive = false

    private sealed interface HintContentItem {
        data class Text(val key: String, val text: String, val baseline: Float, val paint: TextPaint) : HintContentItem
        data class Cards(
            val cards: List<GuanDanCard>,
            val top: Float,
            val columns: Int,
            val cardWidth: Float,
            val cardHeight: Float,
            val gap: Float
        ) : HintContentItem
        data class Link(val index: Int, val bounds: RectF) : HintContentItem
    }
    private var pressedCardId: Int? = null
    private var draggedCardId: Int? = null
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var dragX = 0f
    private var dragY = 0f

    private val density = resources.displayMetrics.density
    private val tablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(21, 100, 62) }
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 9, 52, 34) }
    private val softPanelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(140, 255, 255, 255) }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 246, 238) }
    private val selectedCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 242, 177) }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 14f * density
    }
    private val darkTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(36, 43, 39)
        textSize = 14f * density
        textAlign = Paint.Align.CENTER
    }
    private val redTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(190, 35, 35)
        textSize = 14f * density
        textAlign = Paint.Align.CENTER
    }
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 18f * density
        isFakeBoldText = true
    }

    fun render(state: GameSnapshot) {
        if (snapshot?.hint != state.hint) popupScrollY = 0f
        snapshot = state
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val state = snapshot ?: return drawEmpty(canvas)
        cardBounds.clear()
        buttonBounds.clear()

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tablePaint)
        drawHeader(canvas, state)
        drawOpponents(canvas, state)
        drawCenter(canvas, state)
        drawHumanHand(canvas, state)
        drawControls(canvas, state)
        drawDraggedCard(canvas, state)
        drawAnnouncementOverlay(canvas, state)
        if (state.hintPopupVisible && state.hint != null) drawHintPopup(canvas, state)
        if (state.roundSummaryVisible) state.roundSummary?.let { drawRoundSummary(canvas, state, it) }
        if (showNewRoundConfirmation) drawNewRoundConfirmation(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        if (snapshot?.roundSummaryVisible == true) {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    roundSummaryTouchActive = true
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    val shouldDismiss = roundSummaryTouchActive &&
                        buttonBounds["round_summary_dismiss"]?.contains(x, y) == true
                    roundSummaryTouchActive = false
                    if (shouldDismiss) onRoundSummaryDismiss?.invoke()
                    return true
                }
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_CANCEL -> return true
            }
        }
        if (showNewRoundConfirmation) {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    confirmationTouchKey = when {
                        buttonBounds["new_round_cancel"]?.contains(x, y) == true -> "new_round_cancel"
                        buttonBounds["new_round_confirm"]?.contains(x, y) == true -> "new_round_confirm"
                        else -> null
                    }
                    return true
                }
                MotionEvent.ACTION_MOVE -> return true
                MotionEvent.ACTION_UP -> {
                    val key = confirmationTouchKey
                    confirmationTouchKey = null
                    val tapped = when {
                        buttonBounds["new_round_cancel"]?.contains(x, y) == true -> "new_round_cancel"
                        buttonBounds["new_round_confirm"]?.contains(x, y) == true -> "new_round_confirm"
                        else -> null
                    }
                    if (key != null && key == tapped) {
                        when (key) {
                            "new_round_cancel" -> {
                                showNewRoundConfirmation = false
                                invalidate()
                            }
                            "new_round_confirm" -> {
                                showNewRoundConfirmation = false
                                onNewRoundTap?.invoke()
                            }
                        }
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    confirmationTouchKey = null
                    return true
                }
            }
        }
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (snapshot?.hintPopupVisible == true && popupOverlayBounds.contains(x, y)) {
                    popupGestureActive = true
                    popupGestureStartY = y
                    popupGestureLastY = y
                    popupGestureMoved = false
                    popupTouchKey = buttonBounds.entries.firstOrNull { it.value.contains(x, y) }?.key
                    return true
                }
                val card = cardBounds.entries.lastOrNull { it.value.contains(x, y) }
                if (card != null) {
                    pressedCardId = card.key
                    dragStartX = x
                    dragStartY = y
                    dragX = x
                    dragY = y
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (popupGestureActive) {
                    val deltaY = y - popupGestureLastY
                    if (kotlin.math.abs(y - popupGestureStartY) > 5f * density && popupContentViewport.contains(x, popupGestureStartY)) {
                        popupGestureMoved = true
                        popupTouchKey = null
                        popupScrollY = (popupScrollY - deltaY).coerceIn(0f, maxPopupScrollY)
                        popupGestureLastY = y
                        invalidate()
                    }
                    return true
                }
                pressedCardId?.let { cardId ->
                    dragX = x
                    dragY = y
                    val threshold = 8f * density
                    if (draggedCardId == null &&
                        (kotlin.math.abs(x - dragStartX) > threshold || kotlin.math.abs(y - dragStartY) > threshold)
                    ) {
                        draggedCardId = cardId
                    }
                    if (draggedCardId != null) invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (popupGestureActive) {
                    val key = popupTouchKey
                    popupTouchKey = null
                    popupGestureActive = false
                    val tapped = buttonBounds.entries.firstOrNull { it.value.contains(x, y) }?.key
                    if (!popupGestureMoved && snapshot?.hintPopupVisible == true && popupOverlayBounds.contains(x, y) && key != null && key == tapped) {
                        when (key) {
                            "popup_close" -> onHintDismiss?.invoke()
                            "auto_hint" -> onAutoHintToggle?.invoke(snapshot?.autoHintEnabled != true)
                            else -> if (key.startsWith("hint_link_")) {
                                val index = key.substringAfterLast('_').toIntOrNull()
                                index?.let { snapshot?.hint?.references?.getOrNull(it)?.url }
                                    ?.let { onHintLinkTap?.invoke(it) }
                            }
                        }
                    }
                    return true
                }
                val dragged = draggedCardId
                val pressed = pressedCardId
                pressedCardId = null
                draggedCardId = null
                invalidate()
                if (dragged != null) {
                    val target = cardBounds.entries.lastOrNull { it.key != dragged && it.value.contains(x, y) }
                    if (target != null) {
                        onCardMove?.invoke(dragged, target.key)
                    }
                    return true
                }
                if (pressed != null) {
                    onCardTap?.invoke(pressed)
                    return true
                }
                buttonBounds.entries.firstOrNull { it.value.contains(x, y) }?.let {
                    when (it.key) {
                        "hint" -> onHintTap?.invoke()
                        "new" -> {
                            showNewRoundConfirmation = true
                            invalidate()
                        }
                        "play" -> onPlayTap?.invoke()
                        "pass" -> onPassTap?.invoke()
                    }
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedCardId = null
                draggedCardId = null
                popupTouchKey = null
                popupGestureActive = false
                popupGestureMoved = false
                invalidate()
                return true
            }
        }
        return true
    }

    private fun drawEmpty(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tablePaint)
        titlePaint.textAlign = Paint.Align.CENTER
        canvas.drawText("掼蛋", width / 2f, height / 2f, titlePaint)
    }

    private fun drawHeader(canvas: Canvas, state: GameSnapshot) {
        val pad = 14f * density
        titlePaint.textSize = 24f * density
        titlePaint.textAlign = Paint.Align.LEFT
        canvas.drawText("掼蛋", pad, 35f * density, titlePaint)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 15f * density
        fun levelText(team: Int, label: String): String {
            val current = state.currentLevelTeam == team
            val marker = if (current) "（本局）" else ""
            return "${label}级牌 ${state.teamLevels[team].label}$marker"
        }
        canvas.drawText("${levelText(0, "本方")}  |  ${levelText(1, "对方")}", pad, 62f * density, textPaint)

        val newRoundWidth = 62f * density
        val itemHeight = 32f * density
        val newRoundRect = RectF(width - pad - newRoundWidth, 12f * density, width - pad, 12f * density + itemHeight)
        drawButton(canvas, "new", newRoundRect, "新局", enabled = true, textSizeSp = 17f)
    }

    private fun drawOpponents(canvas: Canvas, state: GameSnapshot) {
        val top = 72f * density
        val playerBox = RectF(12f * density, top, width - 12f * density, top + 76f * density)
        drawPlayerPanel(canvas, playerBox, state.players[2], state.currentPlayer == 2, horizontal = true)

        val sideTop = 158f * density
        val sideBottom = height - 292f * density
        drawPlayerPanel(
            canvas,
            RectF(width - 98f * density, sideTop, width - 10f * density, sideBottom),
            state.players[1],
            state.currentPlayer == 1,
            horizontal = false
        )
        drawPlayerPanel(
            canvas,
            RectF(10f * density, sideTop, 98f * density, sideBottom),
            state.players[3],
            state.currentPlayer == 3,
            horizontal = false
        )
    }

    private fun drawPlayerPanel(canvas: Canvas, rect: RectF, player: PlayerState, active: Boolean, horizontal: Boolean) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (active) Color.argb(230, 238, 180, 62) else Color.argb(130, 0, 0, 0)
        }
        canvas.drawRoundRect(rect, 10f * density, 10f * density, paint)
        canvas.drawRoundRect(rect, 10f * density, 10f * density, linePaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 13f * density
        val status = player.finishedOrder?.let { "第${it}名" } ?: "${player.hand.size}张"
        if (horizontal) {
            canvas.drawText("${player.name}  $status", rect.centerX(), rect.top + 31f * density, textPaint)
            drawTinyBacks(canvas, player.hand.size, rect.left + 16f * density, rect.bottom - 36f * density, horizontal = true)
        } else {
            canvas.drawText(player.name, rect.centerX(), rect.top + 25f * density, textPaint)
            canvas.drawText(status, rect.centerX(), rect.top + 47f * density, textPaint)
            drawTinyBacks(canvas, min(player.hand.size, 12), rect.centerX() - 10f * density, rect.top + 62f * density, horizontal = false)
        }
    }

    private fun drawTinyBacks(canvas: Canvas, count: Int, startX: Float, startY: Float, horizontal: Boolean) {
        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(178, 45, 47) }
        repeat(min(count, 18)) { index ->
            val x = if (horizontal) startX + index * 13f * density else startX
            val y = if (horizontal) startY else startY + index * 11f * density
            val rect = RectF(x, y, x + 22f * density, y + 30f * density)
            canvas.drawRoundRect(rect, 4f * density, 4f * density, backPaint)
            canvas.drawRoundRect(rect, 4f * density, 4f * density, linePaint)
        }
    }

    private fun drawCenter(canvas: Canvas, state: GameSnapshot) {
        val rect = RectF(110f * density, 160f * density, width - 110f * density, height - 308f * density)
        canvas.drawRoundRect(rect, 12f * density, 12f * density, panelPaint)
        canvas.drawRoundRect(rect, 12f * density, 12f * density, linePaint)

        val trick = state.currentTrick
        if (trick == null) {
            titlePaint.textAlign = Paint.Align.CENTER
            titlePaint.textSize = 20f * density
            canvas.drawText("等待领出", rect.centerX(), rect.centerY() - 8f * density, titlePaint)
        } else {
            drawPlayedCardsGrid(canvas, trick.cards, state.levelRank, rect)
            state.trickLeader?.let { drawTrickSourceArrow(canvas, rect, it) }
            textPaint.textSize = 14f * density
            textPaint.isFakeBoldText = true
            textPaint.color = Color.rgb(255, 226, 112)
            canvas.drawText("${state.players[state.trickLeader ?: 0].name}：${trick.description}", rect.centerX(), rect.bottom - 18f * density, textPaint)
            textPaint.isFakeBoldText = false
            textPaint.color = Color.WHITE
        }

    }

    private fun drawTrickSourceArrow(canvas: Canvas, table: RectF, playerIndex: Int) {
        val start: Pair<Float, Float>
        val end: Pair<Float, Float>
        when (playerIndex) {
            2 -> {
                start = table.centerX() to table.top - 8f * density
                end = table.centerX() to table.top + 26f * density
            }
            0 -> {
                val x = table.centerX()
                // Keep the arrow inside the table so it does not collide with the hand panel.
                start = x to table.bottom - 4f * density
                end = x to table.bottom - 34f * density
            }
            1 -> {
                val y = table.centerY()
                // Seat 1 is the lower robot on the right after the counterclockwise layout swap.
                start = table.right - 4f * density to y
                end = table.right - 34f * density to y
            }
            3 -> {
                val y = table.centerY()
                // Seat 3 is the upper robot on the left after the counterclockwise layout swap.
                start = table.left + 4f * density to y
                end = table.left + 34f * density to y
            }
            else -> return
        }

        val dx = end.first - start.first
        val dy = end.second - start.second
        val length = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
        val unitX = dx / length
        val unitY = dy / length
        val headLength = 10f * density
        val headHalfWidth = 7f * density
        val baseX = end.first - unitX * headLength
        val baseY = end.second - unitY * headLength
        val perpendicularX = -unitY
        val perpendicularY = unitX
        val arrowHead = Path().apply {
            moveTo(end.first, end.second)
            lineTo(baseX + perpendicularX * headHalfWidth, baseY + perpendicularY * headHalfWidth)
            lineTo(baseX - perpendicularX * headHalfWidth, baseY - perpendicularY * headHalfWidth)
            close()
        }
        val darkOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 67, 54)
            style = Paint.Style.STROKE
            strokeWidth = 8f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val goldArrow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 215, 64)
            style = Paint.Style.STROKE
            strokeWidth = 4.5f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawLine(start.first, start.second, baseX, baseY, darkOutline)
        canvas.drawLine(start.first, start.second, baseX, baseY, goldArrow)
        darkOutline.style = Paint.Style.STROKE
        canvas.drawPath(arrowHead, darkOutline)
        val headFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 215, 64) }
        canvas.drawPath(arrowHead, headFill)
        darkOutline.strokeWidth = 2f * density
        canvas.drawPath(arrowHead, darkOutline)
    }

    private fun drawHumanHand(canvas: Canvas, state: GameSnapshot) {
        val rect = RectF(10f * density, height - 286f * density, width - 10f * density, height - 88f * density)
        canvas.drawRoundRect(rect, 12f * density, 12f * density, panelPaint)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 13f * density
        val order = state.players[0].finishedOrder?.let { "第${it}名走完" } ?: "${state.players[0].hand.size}张"
        canvas.drawText("您的手牌  $order", rect.left + 10f * density, rect.top + 20f * density, textPaint)
        drawCardsGrid(canvas, state.players[0].hand, state, rect)
    }

    private fun drawCardsGrid(
        canvas: Canvas,
        cards: List<GuanDanCard>,
        state: GameSnapshot,
        container: RectF
    ) {
        if (cards.isEmpty()) return
        val gap = 4f * density
        val horizontalPadding = 10f * density
        val top = container.top + 34f * density
        val availableWidth = container.width() - horizontalPadding * 2
        val targetRows = when {
            cards.size <= 10 -> 1
            cards.size <= 20 -> 2
            else -> 3
        }
        val columns = max(1, (cards.size + targetRows - 1) / targetRows)
        val rowGap = 7f * density
        val availableCardHeight = (container.bottom - top - 8f * density).coerceAtLeast(targetRows * 16f * density)
        val maxCardHeight = (availableCardHeight - rowGap * (targetRows - 1)) / targetRows
        val cardWidth = min(
            min(44f * density, (availableWidth - gap * (columns - 1)) / columns),
            maxCardHeight / 1.4f
        )
        val cardHeight = cardWidth * 1.4f

        cards.forEachIndexed { index, card ->
            val row = index / columns
            val column = index % columns
            val selected = card.id in state.selectedCardIds
            val left = container.left + horizontalPadding + column * (cardWidth + gap)
            val selectedLift = if (selected) 9f * density else 0f
            val cardTop = top + row * (cardHeight + rowGap) - selectedLift
            val rect = RectF(left, cardTop, left + cardWidth, cardTop + cardHeight)
            cardBounds[card.id] = rect
            drawCard(canvas, rect, card, state.levelRank, selected)
        }
    }

    private fun drawPlayedCardsGrid(
        canvas: Canvas,
        cards: List<GuanDanCard>,
        levelRank: Rank,
        container: RectF
    ) {
        if (cards.isEmpty()) return
        val gap = 6f * density
        val maxCardWidth = 44f * density
        val minCardWidth = 30f * density
        val availableWidth = container.width() - 28f * density
        val columns = min(cards.size, max(1, (availableWidth / (minCardWidth + gap)).toInt()))
        val cardWidth = min(maxCardWidth, (availableWidth - gap * (columns - 1)) / columns)
        val cardHeight = cardWidth * 1.4f
        val rows = (cards.size + columns - 1) / columns
        val totalHeight = rows * cardHeight + (rows - 1) * gap
        val startX = container.centerX() - (columns * cardWidth + (columns - 1) * gap) / 2f
        val startY = container.centerY() - totalHeight / 2f - 8f * density

        cards.forEachIndexed { index, card ->
            val row = index / columns
            val column = index % columns
            val left = startX + column * (cardWidth + gap)
            val top = startY + row * (cardHeight + gap)
            drawCard(canvas, RectF(left, top, left + cardWidth, top + cardHeight), card, levelRank, selected = false)
        }
    }

    private fun drawCardsRow(
        canvas: Canvas,
        cards: List<GuanDanCard>,
        state: GameSnapshot,
        startX: Float,
        y: Float,
        selectable: Boolean,
        maxWidth: Float
    ) {
        if (cards.isEmpty()) return
        val cardWidth = 44f * density
        val cardHeight = 62f * density
        val overlapStep = if (cards.size <= 1) cardWidth + 5f * density else min(36f * density, (maxWidth - cardWidth) / (cards.size - 1))
        cards.forEachIndexed { index, card ->
            val selected = card.id in state.selectedCardIds
            val top = y - if (selected && selectable) 13f * density else 0f
            val rect = RectF(startX + index * overlapStep, top, startX + index * overlapStep + cardWidth, top + cardHeight)
            if (selectable) cardBounds[card.id] = rect
            drawCard(canvas, rect, card, state.levelRank, selected)
        }
    }

    private fun drawCard(canvas: Canvas, rect: RectF, card: GuanDanCard, levelRank: Rank, selected: Boolean) {
        canvas.drawRoundRect(rect, 7f * density, 7f * density, if (selected) selectedCardPaint else cardPaint)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (selected) Color.rgb(236, 158, 30) else Color.argb(140, 0, 0, 0)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
        }
        canvas.drawRoundRect(rect, 7f * density, 7f * density, border)
        val paint = if (card.suit == Suit.HEART || card.suit == Suit.DIAMOND || card.isWild(levelRank)) redTextPaint else darkTextPaint
        val label = card.shortName(levelRank)
        // 提示文字也使用深色画笔，绘制牌面时恢复居中对齐。
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = (if (card.isJoker()) 11f else 15f) * density
        val availableWidth = (rect.width() - 4f * density).coerceAtLeast(1f)
        val labelWidth = paint.measureText(label)
        if (labelWidth > availableWidth) {
            paint.textSize *= availableWidth / labelWidth
        }
        val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(label, rect.centerX(), baseline, paint)
    }

    private fun drawControls(canvas: Canvas, state: GameSnapshot) {
        val top = height - 72f * density
        val pad = 10f * density
        val gap = 8f * density
        val selectorWidth = min(128f * density, width * 0.34f)
        val smallWidth = (width - pad * 2f - gap * 3f - selectorWidth) / 3f
        val hintLeft = pad
        val selectorLeft = hintLeft + smallWidth + gap
        val playLeft = selectorLeft + selectorWidth + gap
        val passLeft = playLeft + smallWidth + gap
        val buttonHeight = 48f * density
        drawButton(canvas, "hint", RectF(hintLeft, top, hintLeft + smallWidth, top + buttonHeight), "提示", enabled = state.currentPlayer == 0 && !state.gameOver, textSizeSp = 13f)
        drawButton(canvas, "play", RectF(playLeft, top, playLeft + smallWidth, top + buttonHeight), "出牌", enabled = state.currentPlayer == 0 && !state.gameOver, textSizeSp = 14f)
        drawButton(canvas, "pass", RectF(passLeft, top, passLeft + smallWidth, top + buttonHeight), "不出", enabled = state.currentPlayer == 0 && !state.gameOver, textSizeSp = 14f)
    }

    fun groupingSelectorBounds(): RectF {
        val pad = 10f * density
        val gap = 8f * density
        val selectorWidth = min(128f * density, width * 0.34f)
        val smallWidth = (width - pad * 2f - gap * 3f - selectorWidth) / 3f
        val left = pad + smallWidth + gap
        val top = height - 72f * density
        return RectF(left, top, left + selectorWidth, top + 48f * density)
    }

    private fun drawButton(canvas: Canvas, key: String, rect: RectF, label: String, enabled: Boolean, textSizeSp: Float = 16f) {
        buttonBounds[key] = rect
        if (key == "new") {
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.textSize = textSizeSp * density
            textPaint.color = Color.rgb(255, 232, 164)
            textPaint.isFakeBoldText = true
            textPaint.isUnderlineText = true
            canvas.drawText(label, rect.right, rect.centerY() + 6f * density, textPaint)
            textPaint.isUnderlineText = false
            textPaint.isFakeBoldText = false
            textPaint.color = Color.WHITE
            return
        }
        if (key == "hint") {
            val gradient = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(Color.rgb(94, 74, 226), Color.rgb(37, 151, 220)),
                null, Shader.TileMode.CLAMP
            )
            val smartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = gradient
                alpha = if (enabled) 255 else 120
            }
            canvas.drawRoundRect(rect, 12f * density, 12f * density, smartPaint)
            smartPaint.shader = null
            smartPaint.style = Paint.Style.STROKE
            smartPaint.strokeWidth = 1.2f * density
            smartPaint.color = Color.argb(150, 255, 255, 255)
            canvas.drawRoundRect(rect, 12f * density, 12f * density, smartPaint)
            drawSparkle(canvas, rect.left + 18f * density, rect.centerY(), 7f * density, Color.WHITE)
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = textSizeSp * density
            textPaint.isFakeBoldText = true
            canvas.drawText(label, rect.left + 29f * density, rect.centerY() + 5f * density, textPaint)
            textPaint.isFakeBoldText = false
            return
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (enabled) Color.rgb(237, 179, 65) else Color.argb(110, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, 10f * density, 10f * density, paint)
        darkTextPaint.textAlign = Paint.Align.CENTER
        darkTextPaint.textSize = textSizeSp * density
        canvas.drawText(label, rect.centerX(), rect.centerY() + 6f * density, darkTextPaint)
    }

    private fun drawRoundSummary(canvas: Canvas, state: GameSnapshot, summary: GameRoundSummary) {
        val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 0, 0, 0) }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dim)

        val panelWidth = min(width - 28f * density, 390f * density).coerceAtLeast(240f * density)
        val panelHeight = min(height - 40f * density, 430f * density).coerceAtLeast(320f * density)
        val panel = RectF(
            width / 2f - panelWidth / 2f,
            height / 2f - panelHeight / 2f,
            width / 2f + panelWidth / 2f,
            height / 2f + panelHeight / 2f
        )
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 68, 45) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(247, 203, 91)
            style = Paint.Style.STROKE
            strokeWidth = 2f * density
        }
        canvas.drawRoundRect(panel, 20f * density, 20f * density, fill)
        canvas.drawRoundRect(panel, 20f * density, 20f * density, border)

        titlePaint.textAlign = Paint.Align.CENTER
        titlePaint.textSize = 21f * density
        titlePaint.color = Color.WHITE
        canvas.drawText("本局名次", panel.centerX(), panel.top + 38f * density, titlePaint)

        fun drawSeat(playerIndex: Int, centerX: Float, nameBaseline: Float) {
            val player = state.players[playerIndex]
            val place = summary.placements.indexOf(playerIndex).let { if (it >= 0) it + 1 else player.finishedOrder ?: 4 }
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 14f * density
            textPaint.isFakeBoldText = true
            canvas.drawText(player.name, centerX, nameBaseline, textPaint)
            textPaint.isFakeBoldText = false
            textPaint.textSize = 13f * density
            textPaint.color = Color.rgb(255, 223, 139)
            canvas.drawText("第${place}名", centerX, nameBaseline + 21f * density, textPaint)
            textPaint.color = Color.WHITE
        }

        drawSeat(2, panel.centerX(), panel.top + 78f * density)
        drawSeat(3, panel.left + 56f * density, panel.top + panelHeight * 0.48f)
        drawSeat(1, panel.right - 56f * density, panel.top + panelHeight * 0.48f)
        drawSeat(0, panel.centerX(), panel.bottom - 90f * density)

        val winnerLabel = if (summary.winnerTeam == 0) "本方" else "对方"
        titlePaint.textSize = 15f * density
        titlePaint.color = Color.rgb(255, 223, 139)
        canvas.drawText(
            "${winnerLabel}级牌 ${summary.previousLevel.label} → ${summary.upgradedLevel.label}",
            panel.centerX(), panel.top + panelHeight * 0.48f + 2f * density, titlePaint
        )
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 13f * density
        textPaint.color = Color.WHITE
        val resultText = if (summary.matchWon) "打A成功" else "升${summary.levelStep}级，下局打${winnerLabel}级牌"
        canvas.drawText(resultText, panel.centerX(), panel.top + panelHeight * 0.48f + 24f * density, textPaint)

        val buttonWidth = min(150f * density, panelWidth - 48f * density)
        val buttonRect = RectF(
            panel.centerX() - buttonWidth / 2f,
            panel.bottom - 58f * density,
            panel.centerX() + buttonWidth / 2f,
            panel.bottom - 16f * density
        )
        drawButton(canvas, "round_summary_dismiss", buttonRect, "知道了", enabled = true, textSizeSp = 16f)
        titlePaint.color = Color.WHITE
    }

    private fun drawHintPopup(canvas: Canvas, state: GameSnapshot) {
        val handTop = height - 286f * density
        popupOverlayBounds.set(0f, 0f, width.toFloat(), handTop)
        // The game header is covered by the hint popup, so its hidden new-game link is inactive here.
        buttonBounds.remove("new")
        val rect = RectF(12f * density, 0f, width - 12f * density, handTop - 8f * density)
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(100, 0, 0, 0) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(246, 249, 255) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(132, 149, 245)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * density
        }
        canvas.drawRoundRect(RectF(rect.left, rect.top + 4f * density, rect.right, rect.bottom + 4f * density), 16f * density, 16f * density, shadow)
        canvas.drawRoundRect(rect, 16f * density, 16f * density, fill)
        canvas.drawRoundRect(rect, 16f * density, 16f * density, border)

        titlePaint.textAlign = Paint.Align.LEFT
        titlePaint.textSize = 18f * density
        titlePaint.color = Color.rgb(39, 52, 94)
        canvas.drawText("智能出牌提示", rect.left + 16f * density, rect.top + 27f * density, titlePaint)
        titlePaint.color = Color.WHITE

        val close = RectF(rect.right - 30f * density, rect.top + 7f * density, rect.right - 6f * density, rect.top + 31f * density)
        buttonBounds["popup_close"] = close
        val closePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(104, 117, 151) }
        canvas.drawCircle(close.centerX(), close.centerY(), 10f * density, closePaint)
        closePaint.color = Color.WHITE
        closePaint.strokeWidth = 1.6f * density
        closePaint.style = Paint.Style.STROKE
        canvas.drawLine(close.centerX() - 3f * density, close.centerY() - 3f * density, close.centerX() + 3f * density, close.centerY() + 3f * density, closePaint)
        canvas.drawLine(close.centerX() + 3f * density, close.centerY() - 3f * density, close.centerX() - 3f * density, close.centerY() + 3f * density, closePaint)

        // Keep a clear gap between the shorter switch hit target and the close button.
        val toggle = RectF(rect.right - 88f * density, rect.top + 11f * density, rect.right - 50f * density, rect.top + 31f * density)
        val toggleHit = RectF(rect.right - 158f * density, rect.top + 6f * density, rect.right - 40f * density, rect.top + 36f * density)
        buttonBounds["auto_hint"] = toggleHit
        darkTextPaint.textAlign = Paint.Align.RIGHT
        darkTextPaint.textSize = 15f * density
        darkTextPaint.color = Color.rgb(62, 72, 103)
        canvas.drawText("自动提示", toggle.left - 9f * density, toggle.centerY() + 5f * density, darkTextPaint)
        drawKnifeSwitch(canvas, toggle, state.autoHintEnabled)

        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(224, 229, 242) }
        canvas.drawLine(rect.left + 12f * density, rect.top + 36f * density, rect.right - 12f * density, rect.top + 36f * density, divider)

        val hint = state.hint ?: return
        popupContentViewport.set(rect.left + 6f * density, rect.top + 40f * density, rect.right - 6f * density, rect.bottom - 8f * density)
        val contentX = popupContentViewport.left + 10f * density
        val contentWidth = popupContentViewport.width() - 20f * density
        val textLeft = contentX
        val decisionTextSize = 16f * density
        val bodyTextSize = 16f * density
        val linkTextSize = 14.5f * density
        val bodyLineHeight = 23f * density
        val linkLineHeight = 21f * density
        val contentTop = popupContentViewport.top + 12f * density
        val layout = mutableListOf<HintContentItem>()
        var contentY = contentTop

        val headingPaint = TextPaint(darkTextPaint).apply {
            textAlign = Paint.Align.LEFT
            textSize = decisionTextSize
            color = Color.rgb(56, 66, 105)
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(darkTextPaint).apply {
            textAlign = Paint.Align.LEFT
            textSize = bodyTextSize
            color = Color.rgb(63, 72, 94)
            isFakeBoldText = false
        }
        val linkPaint = TextPaint(darkTextPaint).apply {
            textAlign = Paint.Align.LEFT
            textSize = linkTextSize
            color = Color.rgb(44, 94, 190)
            isFakeBoldText = false
        }

        layout += HintContentItem.Text("建议", "建议出牌", contentY + 18f * density, headingPaint)
        contentY += 30f * density
        if (hint.play == null) {
            layout += HintContentItem.Text("decision", "不出", contentY + 19f * density, bodyPaint)
            contentY += 34f * density
        } else {
            val cards = hint.suggestedCards
            val cardGap = 5f * density
            val cardMinWidth = 43f * density
            val columns = min(cards.size.coerceAtLeast(1), max(1, ((contentWidth + cardGap) / (cardMinWidth + cardGap)).toInt()))
            val cardWidth = min(54f * density, (contentWidth - cardGap * (columns - 1)) / columns)
            val cardHeight = cardWidth * 1.4f
            val rows = (cards.size + columns - 1) / columns
            layout += HintContentItem.Cards(cards, contentY, columns, cardWidth, cardHeight, cardGap)
            contentY += rows * cardHeight + max(1, rows - 1) * cardGap + 12f * density
        }

        layout += HintContentItem.Text("analysis_title", "决策分析", contentY + 18f * density, headingPaint)
        contentY += 29f * density
        val analysisLines = wrapAllTextLines(hint.analysis, bodyPaint, contentWidth)
        analysisLines.forEach { line ->
            layout += HintContentItem.Text("analysis", line, contentY + bodyTextSize, bodyPaint)
            contentY += bodyLineHeight
        }
        contentY += 10f * density

        if (hint.references.isNotEmpty()) {
            layout += HintContentItem.Text("references_title", "技巧出处（点击打开原文）", contentY + 18f * density, headingPaint)
            contentY += 29f * density
            hint.references.forEachIndexed { index, reference ->
                val techniqueLines = wrapAllTextLines("• ${reference.technique}", bodyPaint, contentWidth)
                techniqueLines.forEach { line ->
                    layout += HintContentItem.Text("reference_technique_$index", line, contentY + bodyTextSize, bodyPaint)
                    contentY += bodyLineHeight
                }
                val articleLines = wrapAllTextLines("↗ ${reference.articleTitle}", linkPaint, contentWidth)
                val linkTop = contentY
                articleLines.forEach { line ->
                    layout += HintContentItem.Text("reference_link_$index", line, contentY + linkTextSize, linkPaint)
                    contentY += linkLineHeight
                }
                layout += HintContentItem.Link(index, RectF(textLeft - 4f * density, linkTop, popupContentViewport.right - 5f * density, contentY))
                contentY += 12f * density
            }
        }

        if (hint.playerInsights.isNotEmpty()) {
            hint.playerInsights.forEachIndexed { index, insight ->
                val heading = "${insight.seatLabel}${insight.remainingCards}牌"
                layout += HintContentItem.Text("opponent_${index}_heading", heading, contentY + 18f * density, headingPaint)
                contentY += 27f * density
                val details = listOf(
                    "喜欢牌型倾向：${insight.likedTypes}",
                    "讨厌牌型倾向：${insight.dislikedTypes}",
                    "推测手里牌型组合：${insight.estimatedHand}"
                )
                details.forEachIndexed { detailIndex, detail ->
                    wrapAllTextLines(detail, bodyPaint, contentWidth).forEach { line ->
                        layout += HintContentItem.Text("opponent_${index}_detail_$detailIndex", line, contentY + bodyTextSize, bodyPaint)
                        contentY += bodyLineHeight
                    }
                }
                contentY += 9f * density
            }
        }

        val totalContentHeight = contentY - contentTop
        maxPopupScrollY = (totalContentHeight - popupContentViewport.height() + 12f * density).coerceAtLeast(0f)
        popupScrollY = popupScrollY.coerceIn(0f, maxPopupScrollY)
        canvas.save()
        canvas.clipRect(popupContentViewport)
        layout.forEach { item ->
            when (item) {
                is HintContentItem.Text -> {
                    val baseline = item.baseline - popupScrollY
                    canvas.drawText(item.text, textLeft, baseline, item.paint)
                }
                is HintContentItem.Cards -> item.cards.forEachIndexed { index, card ->
                    val row = index / item.columns
                    val column = index % item.columns
                    val left = textLeft + column * (item.cardWidth + item.gap)
                    val top = item.top + row * (item.cardHeight + item.gap) - popupScrollY
                    drawCard(canvas, RectF(left, top, left + item.cardWidth, top + item.cardHeight), card, state.levelRank, selected = false)
                }
                is HintContentItem.Link -> {
                    val visibleTop = max(item.bounds.top - popupScrollY, popupContentViewport.top)
                    val visibleBottom = min(item.bounds.bottom - popupScrollY, popupContentViewport.bottom)
                    if (visibleTop < visibleBottom) {
                        buttonBounds["hint_link_${item.index}"] = RectF(item.bounds.left, visibleTop, item.bounds.right, visibleBottom)
                    }
                }
            }
        }
        canvas.restore()
        if (maxPopupScrollY > 0f) {
            val trackTop = popupContentViewport.top + 5f * density
            val trackBottom = popupContentViewport.bottom - 5f * density
            val track = RectF(rect.right - 7f * density, trackTop, rect.right - 4f * density, trackBottom)
            val scrollTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(221, 227, 242) }
            val scrollThumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(126, 145, 210) }
            canvas.drawRoundRect(track, 2f * density, 2f * density, scrollTrackPaint)
            val thumbHeight = max(28f * density, track.height() * popupContentViewport.height() / (popupContentViewport.height() + maxPopupScrollY))
            val thumbTop = track.top + (track.height() - thumbHeight) * (popupScrollY / maxPopupScrollY)
            canvas.drawRoundRect(RectF(track.left, thumbTop, track.right, thumbTop + thumbHeight), 2f * density, 2f * density, scrollThumbPaint)
        }
        darkTextPaint.color = Color.rgb(36, 43, 39)
    }

    private fun drawNewRoundConfirmation(canvas: Canvas) {
        val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(155, 0, 0, 0) }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dim)
        val boxWidth = min(width - 40f * density, 360f * density)
        val boxHeight = 178f * density
        val rect = RectF(
            width / 2f - boxWidth / 2f,
            height / 2f - boxHeight / 2f,
            width / 2f + boxWidth / 2f,
            height / 2f + boxHeight / 2f
        )
        val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 250, 255) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(132, 149, 245)
            style = Paint.Style.STROKE
            strokeWidth = 2f * density
        }
        canvas.drawRoundRect(rect, 18f * density, 18f * density, panel)
        canvas.drawRoundRect(rect, 18f * density, 18f * density, border)
        titlePaint.textAlign = Paint.Align.CENTER
        titlePaint.textSize = 21f * density
        titlePaint.color = Color.rgb(39, 52, 94)
        canvas.drawText("确认新局", rect.centerX(), rect.top + 40f * density, titlePaint)
        titlePaint.color = Color.WHITE
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 16f * density
        textPaint.color = Color.rgb(62, 72, 94)
        drawWrappedText(
            canvas,
            "确定结束当前牌局后，开新局吗？",
            rect.left + 18f * density,
            rect.top + 78f * density,
            rect.width() - 36f * density,
            textPaint,
            22f * density,
            maxLines = 2
        )
        textPaint.color = Color.WHITE
        val buttonTop = rect.bottom - 58f * density
        val buttonHeight = 42f * density
        val buttonWidth = (rect.width() - 54f * density) / 2f
        drawButton(
            canvas,
            "new_round_cancel",
            RectF(rect.left + 18f * density, buttonTop, rect.left + 18f * density + buttonWidth, buttonTop + buttonHeight),
            "取消",
            enabled = true,
            textSizeSp = 16f
        )
        drawButton(
            canvas,
            "new_round_confirm",
            RectF(rect.right - 18f * density - buttonWidth, buttonTop, rect.right - 18f * density, buttonTop + buttonHeight),
            "确定",
            enabled = true,
            textSizeSp = 16f
        )
    }

    private fun drawKnifeSwitch(canvas: Canvas, rect: RectF, enabled: Boolean) {
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (enabled) Color.rgb(67, 190, 139) else Color.rgb(185, 192, 207)
        }
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, track)
        val pivotX = if (enabled) rect.right - 8f * density else rect.left + 8f * density
        val pivotY = rect.centerY()
        val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(pivotX, pivotY, 7f * density, knob)
    }

    private fun drawSparkle(canvas: Canvas, centerX: Float, centerY: Float, radius: Float, color: Int) {
        val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * density
            strokeCap = Paint.Cap.ROUND
        }
        val path = Path().apply {
            moveTo(centerX, centerY - radius)
            cubicTo(centerX - radius * .22f, centerY - radius * .22f, centerX - radius * .22f, centerY - radius * .22f, centerX - radius, centerY)
            cubicTo(centerX - radius * .22f, centerY + radius * .22f, centerX - radius * .22f, centerY + radius * .22f, centerX, centerY + radius)
            cubicTo(centerX + radius * .22f, centerY + radius * .22f, centerX + radius * .22f, centerY + radius * .22f, centerX + radius, centerY)
            cubicTo(centerX + radius * .22f, centerY - radius * .22f, centerX + radius * .22f, centerY - radius * .22f, centerX, centerY - radius)
        }
        canvas.drawPath(path, sparklePaint)
        canvas.drawLine(centerX, centerY - radius * .45f, centerX, centerY + radius * .45f, sparklePaint)
        canvas.drawLine(centerX - radius * .45f, centerY, centerX + radius * .45f, centerY, sparklePaint)
        val smallX = centerX + radius * 1.2f
        val smallY = centerY - radius * .8f
        canvas.drawLine(smallX, smallY - radius * .35f, smallX, smallY + radius * .35f, sparklePaint)
        canvas.drawLine(smallX - radius * .35f, smallY, smallX + radius * .35f, smallY, sparklePaint)
    }

    private fun wrapAllTextLines(text: String, paint: TextPaint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        var line = ""
        for (char in text) {
            if (paint.measureText(line + char) > maxWidth && line.isNotEmpty()) {
                result += line
                line = char.toString()
            } else line += char
        }
        if (line.isNotEmpty()) result += line
        return result
    }

    private fun drawDraggedCard(canvas: Canvas, state: GameSnapshot) {
        val cardId = draggedCardId ?: return
        val card = state.players[0].hand.firstOrNull { it.id == cardId } ?: return
        val width = 44f * density
        val height = width * 1.4f
        val rect = RectF(dragX - width / 2f, dragY - height / 2f, dragX + width / 2f, dragY + height / 2f)
        drawCard(canvas, rect, card, state.levelRank, selected = true)
    }

    private fun drawAnnouncementOverlay(canvas: Canvas, state: GameSnapshot) {
        val isOpening = state.finishedOrder.isEmpty() &&
            state.currentTrick == null &&
            state.passCount == 0 &&
            (state.message.contains("新局") || state.message.contains("进贡") || state.message.contains("抗贡"))
        val isEnding = state.gameOver && state.message.contains("本局结束")
        if (!isOpening && !isEnding) return

        val boxWidth = min(width - 36f * density, 330f * density)
        val boxHeight = if (isEnding) 96f * density else 84f * density
        val rect = RectF(
            width / 2f - boxWidth / 2f,
            height / 2f - boxHeight / 2f,
            width / 2f + boxWidth / 2f,
            height / 2f + boxHeight / 2f
        )
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(238, 24, 69, 43) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(247, 203, 91)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * density
        }
        canvas.drawRoundRect(rect, 12f * density, 12f * density, fill)
        canvas.drawRoundRect(rect, 12f * density, 12f * density, border)

        titlePaint.textAlign = Paint.Align.CENTER
        titlePaint.textSize = 20f * density
        canvas.drawText(if (isEnding) "本局结束" else "新局开始", rect.centerX(), rect.top + 30f * density, titlePaint)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 13f * density
        drawWrappedText(canvas, state.message, rect.left + 14f * density, rect.top + 55f * density, rect.width() - 28f * density, textPaint, 17f * density, maxLines = 2)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint,
        lineHeight: Float,
        maxLines: Int
    ) {
        var line = ""
        var currentY = y
        var lines = 0
        for (char in text) {
            val candidate = line + char
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, currentY, paint)
                currentY += lineHeight
                lines++
                line = char.toString()
                if (lines >= maxLines - 1) break
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty() && lines < maxLines) canvas.drawText(line, x, currentY, paint)
    }
}
