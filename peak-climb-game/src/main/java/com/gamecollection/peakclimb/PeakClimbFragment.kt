package com.gamecollection.peakclimb

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.base.BaseGameViewModel

class PeakClimbFragment : BaseGameFragment() {
    private lateinit var viewModel: PeakClimbViewModel
    private lateinit var gameView: PeakClimbView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView
    override fun getViewModelClass(): Class<out BaseGameViewModel> = PeakClimbViewModel::class.java
    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply { text = "壶中登峰"; gravity = Gravity.CENTER; textSize = 21f; setPadding(16,18,16,8) }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            gameView = PeakClimbView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            messageView = TextView(context).apply { gravity = Gravity.CENTER; textSize = 15f }
            statusView = TextView(context).apply { gravity = Gravity.CENTER; textSize = 13f }
            addView(messageView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(statusView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(12,8,12,18)
                addButton(context, "蓄力") { viewModel.charge(); gameView.invalidate() }
                addButton(context, "抓取") { viewModel.launch(); gameView.invalidate() }
                addButton(context, "重开") { viewModel.restartGame(); gameView.invalidate() }
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }
    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[PeakClimbViewModel::class.java]
        gameView.setModel(viewModel.getModel())
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.snapshot.observe(viewLifecycleOwner) { statusView.text = "高度：${it.height}  分数：${viewModel.score.value ?: it.score}"; gameView.invalidate() }
    }
    override fun initializeGame() = viewModel.initializeGame()
    private fun LinearLayout.addButton(context: android.content.Context, label: String, action: () -> Unit) {
        addView(Button(context).apply { text = label; setOnClickListener { action() } }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }
}
