package com.gamecollection.flingeggs

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.Spinner
import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.base.BaseGameViewModel

class FlingEggsGameFragment : BaseGameFragment() {
    private lateinit var guanDanView: FlingEggsGameView
    private lateinit var gameContainer: FrameLayout
    private lateinit var groupingModeSpinner: Spinner
    private var updatingGroupingMode = false
    private val viewModel: FlingEggsGameViewModel
        get() = gameViewModel as FlingEggsGameViewModel

    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        guanDanView = FlingEggsGameView(requireContext())
        gameContainer = FrameLayout(requireContext())
        gameContainer.addView(
            guanDanView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        groupingModeSpinner = Spinner(requireContext(), Spinner.MODE_DROPDOWN).apply {
            val modes = HandArrangementMode.values().map { it.label }
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, modes).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            setSelection(HandArrangementMode.SMART.ordinal, false)
            minimumHeight = dp(48)
            backgroundTintList = ColorStateList.valueOf(Color.rgb(237, 179, 65))
            contentDescription = "手牌整理方式"
        }
        gameContainer.addView(
            groupingModeSpinner,
            FrameLayout.LayoutParams(dp(128), dp(48), Gravity.TOP or Gravity.START)
        )
        gameContainer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val bounds = guanDanView.groupingSelectorBounds()
            val params = groupingModeSpinner.layoutParams as FrameLayout.LayoutParams
            val left = bounds.left.toInt()
            val top = bounds.top.toInt()
            val width = bounds.width().toInt()
            val height = bounds.height().toInt()
            if (params.leftMargin != left || params.topMargin != top || params.width != width || params.height != height) {
                params.gravity = Gravity.TOP or Gravity.START
                params.leftMargin = left
                params.topMargin = top
                params.width = width
                params.height = height
                groupingModeSpinner.layoutParams = params
            }
        }
        return gameContainer
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        guanDanView.onCardTap = viewModel::toggleCard
        guanDanView.onPlayTap = viewModel::playSelected
        guanDanView.onPassTap = viewModel::pass
        guanDanView.onHintTap = viewModel::hint
        guanDanView.onHintDismiss = viewModel::dismissHint
        guanDanView.onRoundSummaryDismiss = viewModel::dismissRoundSummary
        guanDanView.onAutoHintToggle = viewModel::setAutoHintEnabled
        guanDanView.onHintLinkTap = { url ->
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }
        guanDanView.onCardMove = viewModel::moveCard
        guanDanView.onNewRoundTap = viewModel::newRound
        groupingModeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, item: View?, position: Int, id: Long) {
                if (!updatingGroupingMode) {
                    HandArrangementMode.values().getOrNull(position)?.let(viewModel::setHandArrangementMode)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        viewModel.snapshot.observe(viewLifecycleOwner) { state ->
            guanDanView.render(state)
            groupingModeSpinner.isEnabled = !state.gameOver
            if (groupingModeSpinner.selectedItemPosition != state.handArrangementMode.ordinal) {
                updatingGroupingMode = true
                groupingModeSpinner.setSelection(state.handArrangementMode.ordinal, false)
                updatingGroupingMode = false
            }
        }
    }

    override fun initializeGame() {
        viewModel.startGame()
    }

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return FlingEggsGameViewModel::class.java
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
